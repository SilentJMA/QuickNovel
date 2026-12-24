package com.lagradost.quicknovel.opds

import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.parser.Parser
import java.net.URI
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

/** A single download offered by an OPDS entry, e.g. one EPUB flavour. */
data class OpdsAcquisition(
    val url: String,
    val label: String?,
    val type: String?,
)

/**
 * One entry of an OPDS feed. Either a book, when [acquisitions] is not empty, or a
 * section to browse into, when [sectionUrl] is set.
 * */
data class OpdsEntry(
    val id: String,
    val title: String,
    val author: String?,
    val summary: String?,
    val coverUrl: String?,
    val sectionUrl: String?,
    val acquisitions: List<OpdsAcquisition>,
) {
    val isDownloadable: Boolean get() = acquisitions.isNotEmpty()
}

data class OpdsFeed(
    val url: String,
    val title: String,
    val entries: List<OpdsEntry>,
    val nextUrl: String?,
    val searchUrl: String?,
)

/**
 * Reads OPDS 1.x Atom feeds. Only the links that lead somewhere are kept: sections,
 * EPUB acquisitions, covers and paging.
 * */
object OpdsFeedParser {
    private const val REL_ACQUISITION = "http://opds-spec.org/acquisition"
    private const val EPUB_TYPE = "application/epub+zip"

    private val COVER_RELS = listOf(
        "http://opds-spec.org/image",
        "http://opds-spec.org/image/thumbnail",
        "http://opds-spec.org/thumbnail",
        "x-stanza-cover-image",
        "x-stanza-cover-image-thumbnail",
    )

    /**
     * Entries seen this session, keyed by both their id and their section link, so that
     * tapping a book can open its download without fetching the feed again.
     * */
    private val cache = ConcurrentHashMap<String, OpdsEntry>()
    private const val CACHE_LIMIT = 2000

    fun cached(url: String): OpdsEntry? = cache[url]

    fun parse(xml: String, baseUrl: String): OpdsFeed {
        val document = Jsoup.parse(xml, baseUrl, Parser.xmlParser())
        val root = document.selectFirst("feed")
        val feedLinks: List<Element> = root?.children()?.filter { it.tagName() == "link" }
            ?: document.select("link").toList()

        val title = root?.firstChildText("title")?.trim()?.takeIf { it.isNotEmpty() }
            ?: document.selectFirst("title")?.text()?.trim().orEmpty()

        val entries = document.select("entry").mapNotNull { parseEntry(it, baseUrl) }
        entries.forEach(::remember)

        return OpdsFeed(
            url = baseUrl,
            title = title,
            entries = entries,
            nextUrl = feedLinks.firstOrNull { it.attr("rel") == "next" }
                ?.let { resolve(baseUrl, it.attr("href")) },
            searchUrl = feedLinks.firstOrNull { it.attr("rel") == "search" }
                ?.let { resolve(baseUrl, it.attr("href")) },
        )
    }

    /** The OpenSearch template of a description document, `{searchTerms}` left in place. */
    fun parseSearchTemplate(xml: String): String? {
        val document = Jsoup.parse(xml, "", Parser.xmlParser())
        val urls = document.allElements.filter { element ->
            element.tagName().equals("Url", ignoreCase = true) &&
                    element.hasAttr("template") &&
                    element.attr("template").contains("{searchTerms}")
        }
        val atomUrl = urls.firstOrNull { it.attr("type").contains("atom", ignoreCase = true) }
        return (atomUrl ?: urls.firstOrNull())?.attr("template")
    }

    /**
     * Fills [template] with [query]. Parameters the template leaves to the caller, like the
     * optional `author` or `title` of OpenSearch, are dropped instead of being searched for.
     * */
    fun searchUrl(template: String, query: String): String {
        val filled = template.replace("{searchTerms}", URLEncoder.encode(query, "UTF-8"))
        val separator = filled.indexOf('?')
        if (separator < 0) return filled

        val parameters = filled.substring(separator + 1)
            .split('&')
            .filterNot { parameter -> parameter.contains('{') }
            .joinToString("&")
        return if (parameters.isEmpty()) {
            filled.substring(0, separator)
        } else {
            filled.substring(0, separator + 1) + parameters
        }
    }

    private fun remember(entry: OpdsEntry) {
        if (cache.size > CACHE_LIMIT) cache.clear()
        cache[entry.id] = entry
        entry.sectionUrl?.let { cache[it] = entry }
    }

    private fun parseEntry(element: Element, baseUrl: String): OpdsEntry? {
        val title = element.firstChildText("title")?.trim()?.ifEmpty { null } ?: return null
        val links = element.children().filter { it.tagName() == "link" }

        val acquisitions = links.mapNotNull { link ->
            if (!link.attr("rel").startsWith(REL_ACQUISITION)) return@mapNotNull null
            val type = link.attr("type").lowercase()
            val href = link.attr("href").trim()
            val isEpub = type == EPUB_TYPE || (type.isEmpty() && href.contains(".epub", true))
            if (href.isEmpty() || !isEpub) return@mapNotNull null
            OpdsAcquisition(
                url = resolve(baseUrl, href) ?: return@mapNotNull null,
                label = link.attr("title").trim().ifEmpty { null },
                type = link.attr("type").ifEmpty { null },
            )
        }.distinctBy { it.url }

        val section = links.firstOrNull { link ->
            val rel = link.attr("rel")
            val type = link.attr("type")
            (rel == "subsection" || rel == "alternate") &&
                    (type.isEmpty() || type.contains("atom") || type.contains("opds-catalog"))
        }?.let { resolve(baseUrl, it.attr("href")) }

        if (acquisitions.isEmpty() && section == null) return null

        val cover = COVER_RELS.firstNotNullOfOrNull { rel ->
            links.firstOrNull { it.attr("rel") == rel && it.attr("type").startsWith("image/") }
                ?.attr("href")?.trim()?.takeIf { it.isNotEmpty() }
                ?.let { href -> if (href.startsWith("data:")) href else resolve(baseUrl, href) }
        }

        val author = element.child("author")
            ?.children()?.firstOrNull { it.tagName() == "name" }?.text()?.trim()
            ?.takeIf { it.isNotEmpty() }

        val summary = element.firstChildText("content")?.trim()?.takeIf { it.isNotEmpty() }
            ?: element.firstChildText("summary")?.trim()?.takeIf { it.isNotEmpty() }

        val id = element.firstChildText("id")?.trim()?.takeIf { it.isNotEmpty() }
            ?: section ?: acquisitions.first().url

        return OpdsEntry(
            id = id,
            title = title,
            author = author,
            summary = summary,
            coverUrl = cover,
            sectionUrl = section,
            acquisitions = acquisitions,
        )
    }

    private fun Element.firstChildText(tag: String): String? =
        children().firstOrNull { it.tagName() == tag }?.text()

    private fun Element.child(tag: String): Element? =
        children().firstOrNull { it.tagName() == tag }

    /** Absolute [href] against [baseUrl]; null for schemes we cannot open. */
    fun resolve(baseUrl: String, href: String): String? {
        val clean = href.trim()
        if (clean.isEmpty()) return null
        if (clean.startsWith("http://") || clean.startsWith("https://")) return clean
        if (clean.startsWith("data:")) return null
        val base = runCatching { URI(baseUrl) }.getOrNull() ?: return null
        val resolved = runCatching { base.resolve(clean) }.getOrNull() ?: return null
        return when (resolved.scheme?.lowercase()) {
            "http", "https" -> resolved.toString()
            else -> null
        }
    }
}
