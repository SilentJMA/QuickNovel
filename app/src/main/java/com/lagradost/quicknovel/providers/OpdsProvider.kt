package com.lagradost.quicknovel.providers

import com.lagradost.quicknovel.DownloadLink
import com.lagradost.quicknovel.EpubResponse
import com.lagradost.quicknovel.ErrorLoadingException
import com.lagradost.quicknovel.HeadMainPageResponse
import com.lagradost.quicknovel.LoadResponse
import com.lagradost.quicknovel.MainAPI
import com.lagradost.quicknovel.R
import com.lagradost.quicknovel.SearchResponse
import com.lagradost.quicknovel.newEpubResponse
import com.lagradost.quicknovel.newSearchResponse
import com.lagradost.quicknovel.opds.OpdsCatalog
import com.lagradost.quicknovel.opds.OpdsEntry
import com.lagradost.quicknovel.opds.OpdsFeed
import com.lagradost.quicknovel.opds.OpdsFeedParser
import com.lagradost.quicknovel.opds.OpdsLibrary

/**
 * Browses one OPDS catalog. The catalog tree is walked by the OPDS screen; this class
 * turns a single entry into the EPUB import the rest of the app already understands.
 * */
class OpdsProvider(val catalog: OpdsCatalog) : MainAPI() {
    override val name = catalog.name
    override val mainUrl = catalog.url
    override val lang = catalog.lang
    override val hasMainPage = true
    override val iconId = R.drawable.book_2_24px

    @Volatile
    private var searchTemplate: String? = catalog.searchTemplate

    @Volatile
    private var searchTemplateResolved: Boolean = catalog.searchTemplate != null

    suspend fun feed(url: String = mainUrl): OpdsFeed =
        OpdsFeedParser.parse(app.get(url).text, url)

    /** Flat list of the root feed, only used when something asks for a main page. */
    override suspend fun loadMainPage(
        page: Int,
        mainCategory: String?,
        orderBy: String?,
        tag: String?,
    ): HeadMainPageResponse {
        val url = mainCategory ?: mainUrl
        return HeadMainPageResponse(url, books(feed(url)))
    }

    /** Feed of a search in this catalog, null when it declares no OpenSearch template. */
    suspend fun searchFeed(query: String): OpdsFeed? {
        val template = searchTemplate ?: resolveSearchTemplate() ?: return null
        return feed(OpdsFeedParser.searchUrl(template, query))
    }

    override suspend fun search(query: String): List<SearchResponse>? =
        searchFeed(query)?.let { feed -> books(feed) } ?: emptyList()

    override suspend fun load(url: String): LoadResponse? {
        val saved = OpdsLibrary.find(url)
        val seen = OpdsFeedParser.cached(url) ?: saved?.entry
        if (seen != null && seen.isDownloadable) return toEpubResponse(seen, saved?.related.orEmpty())
        // A section entry only points at the page the downloads live on.
        return toEpubResponse(resolveEntry(seen?.sectionUrl ?: url))
    }

    fun books(feed: OpdsFeed): List<SearchResponse> = feed.entries.map { it.asSearchResponse() }

    /** [siblings] are the other books of the feed, shown on the page as related. */
    suspend fun toEpubResponse(
        entry: OpdsEntry,
        siblings: List<OpdsEntry> = emptyList(),
    ): EpubResponse = newEpubResponse(
        name = entry.title,
        url = entry.id,
        links = entry.acquisitions.map { DownloadLink(it.url, it.label ?: EPUB) },
        fix = false,
    ) {
        author = entry.author
        posterUrl = entry.coverUrl?.takeIf { it.startsWith("http") }
        synopsis = entry.summary
        related = siblings.filter { it.isDownloadable && it.id != entry.id }
            .take(RELATED_LIMIT).map { it.asSearchResponse() }
    }

    private fun OpdsEntry.asSearchResponse(): SearchResponse =
        newSearchResponse(name = title, url = id, fix = false) {
            posterUrl = coverUrl?.takeIf { it.startsWith("http") }
            synopsis = summary
        }

    private suspend fun resolveEntry(url: String): OpdsEntry {
        val entry = feed(url).entries.firstOrNull { it.isDownloadable }
            ?: throw ErrorLoadingException("No EPUB download found")
        return entry
    }

    /** Follows the feed's OpenSearch description when the catalog did not spell out a template. */
    private suspend fun resolveSearchTemplate(): String? {
        if (searchTemplateResolved) return searchTemplate
        searchTemplateResolved = true
        val description = try {
            feed().searchUrl
        } catch (t: Throwable) {
            null
        } ?: return null

        if (description.contains("{searchTerms}")) {
            searchTemplate = description
            return description
        }

        searchTemplate = try {
            OpdsFeedParser.parseSearchTemplate(app.get(description).text)
        } catch (t: Throwable) {
            null
        }
        return searchTemplate
    }

    companion object {
        private const val EPUB = "EPUB"

        /** Enough to fill the related row without dragging the whole feed along. */
        private const val RELATED_LIMIT = 12
    }
}
