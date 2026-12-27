package com.lagradost.quicknovel.providers

import com.lagradost.quicknovel.DownloadLink
import com.lagradost.quicknovel.ErrorLoadingException
import com.lagradost.quicknovel.HeadMainPageResponse
import com.lagradost.quicknovel.LoadResponse
import com.lagradost.quicknovel.MainAPI
import com.lagradost.quicknovel.R
import com.lagradost.quicknovel.SearchResponse
import com.lagradost.quicknovel.newEpubResponse
import com.lagradost.quicknovel.newSearchResponse
import com.lagradost.quicknovel.setStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.net.URI
import java.text.Normalizer

data class HassenoBlogBook(
    val title: String,
    val chapter: String,
    val updated: String,
    val tier: String,
    val type: String,
    val status: String,
    val novelUpdatesUrl: String,
    val driveId: String,
) {
    val viewUrl: String get() = "https://drive.google.com/file/d/$driveId/view"
    val downloadUrl: String get() = HassenoBlogCatalog.downloadUrl(driveId)
    val genres: List<String> get() = listOfNotNull(type.takeIf { it.isNotBlank() })
}

object HassenoBlogCatalog {
    const val CATALOG_URL =
        "https://docs.google.com/spreadsheets/d/e/2PACX-1vTElnmVU5DmFWRdgMYly-sQHxDQLmHXr-nX4GV2JNFArsVWJEvkG1R1IJ-5HGYfj3to92XM_La4E01q/pub?gid=1205536055&single=true&output=csv"

    const val PAGE_SIZE = 50

    private const val TITLE = 1
    private const val CHAPTER = 2
    private const val UPDATED = 3
    private const val TIER = 4
    private const val TYPE = 7
    private const val STATUS = 8
    private const val DOWNLOAD = 9
    private const val NOVEL_UPDATES = 13

    private val DRIVE_PATH_ID = Regex("/d/([A-Za-z0-9_-]+)")
    private val DRIVE_QUERY_ID = Regex("[?&]id=([A-Za-z0-9_-]+)")

    val mainCategories: List<Pair<String, String>> = listOf(
        "All" to "",
        "Completed" to "Completed",
        "Ongoing" to "Ongoing",
        "Hiatus" to "Hiatus",
    )

    val types: List<Pair<String, String>> = listOf(
        "Web Novel (CN)",
        "Web Novel (KR)",
        "Web Novel (JP)",
        "Light Novel (CN)",
        "Light Novel (JP)",
        "Published Novel (CN)",
        "Published Novel (KR)",
        "Original",
    ).map { it to it }

    fun parseBooks(csv: String): List<HassenoBlogBook> =
        parseRows(csv.removePrefix("\uFEFF"))
            .drop(1)
            .mapNotNull { row ->
                val download = row.getOrNull(DOWNLOAD).orEmpty().trim()
                val title = row.getOrNull(TITLE).orEmpty().trim()
                if (title.isBlank()) return@mapNotNull null
                val driveId = extractDriveId(download) ?: return@mapNotNull null
                HassenoBlogBook(
                    title = title,
                    chapter = row.getOrNull(CHAPTER).orEmpty().trim(),
                    updated = row.getOrNull(UPDATED).orEmpty().trim(),
                    tier = row.getOrNull(TIER).orEmpty().trim(),
                    type = row.getOrNull(TYPE).orEmpty().trim(),
                    status = row.getOrNull(STATUS).orEmpty().trim(),
                    novelUpdatesUrl = row.getOrNull(NOVEL_UPDATES).orEmpty().trim(),
                    driveId = driveId,
                )
            }

    fun parseRows(csv: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var quoted = false
        var index = 0
        while (index < csv.length) {
            val char = csv[index]
            if (quoted) {
                if (char == '"') {
                    if (index + 1 < csv.length && csv[index + 1] == '"') {
                        field.append('"')
                        index++
                    } else {
                        quoted = false
                    }
                } else {
                    field.append(char)
                }
            } else when (char) {
                '"' -> quoted = true
                ',' -> {
                    row.add(field.toString())
                    field.setLength(0)
                }
                '\n' -> {
                    row.add(field.toString())
                    field.setLength(0)
                    rows.add(row)
                    row = mutableListOf()
                }
                '\r' -> Unit
                else -> field.append(char)
            }
            index++
        }
        if (field.isNotEmpty() || row.isNotEmpty()) {
            row.add(field.toString())
            rows.add(row)
        }
        return rows
    }

    fun extractDriveId(url: String): String? {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return null
        val host = runCatching { URI(trimmed).host }.getOrNull() ?: return null
        if (!host.equals("drive.google.com", ignoreCase = true) &&
            !host.equals("drive.usercontent.google.com", ignoreCase = true)
        ) return null
        return DRIVE_PATH_ID.find(trimmed)?.groupValues?.getOrNull(1)
            ?: DRIVE_QUERY_ID.find(trimmed)?.groupValues?.getOrNull(1)
    }

    fun downloadUrl(driveId: String): String =
        "https://drive.usercontent.google.com/download?id=$driveId&export=download&confirm=t"

    fun search(books: List<HassenoBlogBook>, query: String): List<HassenoBlogBook> {
        val tokens = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return emptyList()
        val normalizedTokens = tokens.map { normalize(it) }
        return books.filter { book ->
            val haystack = normalize("${book.title} ${book.type} ${book.status}")
            normalizedTokens.all { haystack.contains(it) }
        }
    }

    fun filter(books: List<HassenoBlogBook>, status: String? = null, type: String? = null): List<HassenoBlogBook> =
        books.filter { book ->
            (status.isNullOrBlank() || status.equals("All", ignoreCase = true) ||
                book.status.equals(status, ignoreCase = true)) &&
                (type.isNullOrBlank() || book.type.equals(type, ignoreCase = true))
        }

    fun page(books: List<HassenoBlogBook>, page: Int): List<HassenoBlogBook> {
        if (page < 1) return emptyList()
        val from = (page - 1) * PAGE_SIZE
        if (from >= books.size) return emptyList()
        return books.subList(from, minOf(from + PAGE_SIZE, books.size))
    }

    fun describe(book: HassenoBlogBook): String? {
        val lines = buildList {
            if (book.chapter.isNotBlank()) add("Chapters: ${escapeHtml(book.chapter)}")
            if (book.updated.isNotBlank()) add("Updated: ${escapeHtml(book.updated)}")
            if (book.type.isNotBlank()) add("Type: ${escapeHtml(book.type)}")
            if (book.status.isNotBlank()) add("Status: ${escapeHtml(book.status)}")
            if (book.tier.isNotBlank()) add("Tier: ${escapeHtml(book.tier)}")
            if (book.novelUpdatesUrl.startsWith("http")) {
                add("""<a href="${escapeHtml(book.novelUpdatesUrl)}">NovelUpdates</a>""")
            }
        }
        return lines.takeIf { it.isNotEmpty() }?.joinToString("<br>")
    }

    private fun escapeHtml(value: String): String =
        value.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")

    private fun normalize(value: String): String =
        Normalizer.normalize(value.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
}

object HassenoBlogProvider : MainAPI() {
    override val name = "Hasseno's Blog"
    override val mainUrl = "https://www.hassenoblog.com"
    override val lang = "en"
    override val hasMainPage = true
    override val iconId = R.drawable.book_2_24px
    override val mainCategories = HassenoBlogCatalog.mainCategories
    override val tags = HassenoBlogCatalog.types

    @Volatile
    private var cachedBooks: List<HassenoBlogBook>? = null

    @Volatile
    private var cachedAt = 0L

    private val catalogMutex = Mutex()

    private suspend fun catalogBooks(forceRefresh: Boolean = false): List<HassenoBlogBook> {
        val cached = cachedBooks
        if (!forceRefresh && cached != null && System.currentTimeMillis() - cachedAt < CACHE_TTL_MS) {
            return cached
        }
        return catalogMutex.withLock {
            val current = cachedBooks
            if (!forceRefresh && current != null && System.currentTimeMillis() - cachedAt < CACHE_TTL_MS) {
                return@withLock current
            }
            val parsed = HassenoBlogCatalog.parseBooks(app.get(HassenoBlogCatalog.CATALOG_URL).text)
            if (parsed.isEmpty()) throw ErrorLoadingException("Hasseno's Blog catalog has no free EPUBs")
            cachedBooks = parsed
            cachedAt = System.currentTimeMillis()
            parsed
        }
    }

    override suspend fun loadMainPage(
        page: Int,
        mainCategory: String?,
        orderBy: String?,
        tag: String?,
    ): HeadMainPageResponse {
        val filtered = HassenoBlogCatalog.filter(catalogBooks(), status = mainCategory, type = tag)
        val books = HassenoBlogCatalog.page(filtered, page)
        return HeadMainPageResponse("$mainUrl/list", books.map { it.toSearchResponse() })
    }

    override suspend fun search(query: String): List<SearchResponse> =
        HassenoBlogCatalog.search(catalogBooks(), query).map { it.toSearchResponse() }

    override suspend fun load(url: String): LoadResponse? {
        val driveId = HassenoBlogCatalog.extractDriveId(url)
            ?: throw ErrorLoadingException("Unsupported Hasseno's Blog link")
        val books = try {
            catalogBooks()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
        val book = books.firstOrNull { it.driveId == driveId }
        val link = DownloadLink(
            url = HassenoBlogCatalog.downloadUrl(driveId),
            name = EPUB,
        )
        val relatedBooks = books.filter { it.driveId != driveId }.take(RELATED_LIMIT)
        return newEpubResponse(
            name = book?.title ?: FALLBACK_TITLE,
            url = book?.viewUrl ?: url,
            links = listOf(link),
            fix = false,
        ) {
            synopsis = book?.let { HassenoBlogCatalog.describe(it) }
            genre = book?.genres
            setStatus(book?.status)
            related = relatedBooks.map { it.toSearchResponse() }
        }
    }

    private fun HassenoBlogBook.toSearchResponse(): SearchResponse =
        this@HassenoBlogProvider.newSearchResponse(name = title, url = viewUrl, fix = false) {
            latestChapter = chapter.takeIf { it.isNotBlank() }
            synopsis = HassenoBlogCatalog.describe(this@toSearchResponse)
            genre = this@toSearchResponse.genres
        }

    private const val EPUB = "EPUB"
    private const val FALLBACK_TITLE = "Hasseno's Blog EPUB"
    private const val RELATED_LIMIT = 12
    private const val CACHE_TTL_MS = 10 * 60 * 1000L
}
