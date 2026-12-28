package com.lagradost.quicknovel.providers

import com.lagradost.quicknovel.HeadMainPageResponse
import com.lagradost.quicknovel.LoadResponse
import com.lagradost.quicknovel.MainAPI
import com.lagradost.quicknovel.Score
import com.lagradost.quicknovel.SearchResponse
import com.lagradost.quicknovel.newChapterData
import com.lagradost.quicknovel.newSearchResponse
import com.lagradost.quicknovel.newStreamResponse
import com.lagradost.quicknovel.setStatus
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import java.net.URLEncoder

/**
 * The site is a client-rendered shell, so every field the app shows comes from its own JSON API.
 * This object is the whole mapping from that payload to the app's vocabulary: it reads strings and
 * builds plain data classes, which is what lets the mapping run in a host test with no device.
 */
object JadescrollsCatalog {
    const val SITE = "https://jadescrolls.com"
    const val API = "https://api.jadescrolls.com/api"

    data class SearchHit(
        val title: String,
        val url: String,
        val poster: String?,
    )

    data class NovelDetail(
        val id: String,
        val title: String,
        val slug: String,
        val poster: String?,
        val author: String?,
        val synopsis: String?,
        val genres: List<String>,
        val status: String?,
        val rating: Double?,
        val views: Int?,
    )

    data class ChapterRef(
        val id: String,
        val number: Int,
        val name: String,
    )

    data class ChapterPage(
        val page: Int,
        val totalPages: Int,
        val chapters: List<ChapterRef>,
    )

    data class ChapterIds(
        val novelId: String,
        val chapterId: String,
    )

    fun novelUrl(slug: String): String = "$SITE/novel/$slug"

    fun chapterUrl(novelId: String, chapterId: String): String = "$SITE/chapter/$novelId/$chapterId"

    fun slugFromUrl(url: String): String? =
        url.substringBefore('?')
            .trimEnd('/')
            .substringAfterLast("/novel/", "")
            .substringBefore('/')
            .trim()
            .ifBlank { null }

    fun chapterIdsFromUrl(url: String): ChapterIds? {
        val segments = url.substringBefore('?')
            .trimEnd('/')
            .substringAfterLast("/chapter/", "")
            .split('/')
        if (segments.size != 2) return null
        val novelId = segments[0].trim()
        val chapterId = segments[1].trim()
        if (novelId.isBlank() || chapterId.isBlank()) return null
        return ChapterIds(novelId = novelId, chapterId = chapterId)
    }

    fun parseSearch(json: String): List<SearchHit> =
        hits(JSONObject(json).optJSONArray("novels"))

    fun parseList(json: String): List<SearchHit> =
        hits(JSONObject(json).optJSONArray("data"))

    fun parseDetail(json: String): NovelDetail? {
        val root = JSONObject(json)
        val id = root.optString("id").trim()
        val title = root.optString("title").trim()
        if (id.isBlank() || title.isBlank()) return null
        val metadata = root.optJSONObject("metadata")
        val rating = metadata?.optDouble("average_rating") ?: Double.NaN
        return NovelDetail(
            id = id,
            title = title,
            slug = root.optString("slug").trim(),
            poster = root.optString("cover_image").trim().ifBlank { null },
            author = root.optString("author_name").trim().ifBlank { null },
            synopsis = root.optString("synopsis").trim().ifBlank { null },
            genres = (names(root.optJSONArray("genres")) + names(root.optJSONArray("sub_genres")))
                .distinct(),
            status = releaseStatus(metadata?.optString("release_status")),
            rating = rating.takeIf { it.isFinite() && it > 0.0 },
            views = root.optInt("total_views").takeIf { root.has("total_views") && it > 0 },
        )
    }

    fun parseChapters(json: String): ChapterPage {
        val root = JSONObject(json)
        val meta = root.optJSONObject("meta")
        val entries = root.optJSONArray("data") ?: JSONArray()
        // A chapter the reader cannot open without payment is dropped here, before any chapter
        // object exists for it.
        val chapters = (0 until entries.length())
            .mapNotNull { index -> entries.optJSONObject(index) }
            .filter { it.optString("type") == "FREE" }
            .mapNotNull { entry -> chapterRef(entry) }
        return ChapterPage(
            page = meta?.optInt("page") ?: 1,
            totalPages = (meta?.optInt("total_pages") ?: 1).coerceAtLeast(1),
            chapters = chapters,
        )
    }

    /**
     * The body is handed over only when the response itself says the chapter is free, so a stored
     * URL that stops being free upstream reads as nothing instead of paid text.
     */
    fun parseChapterContent(json: String): String? {
        val root = JSONObject(json)
        if (root.optString("type") != "FREE") return null
        return root.optString("content").trim().ifBlank { null }
    }

    /** The API lists chapters newest first; the reader walks them oldest first. */
    fun readable(page: ChapterPage): List<ChapterRef> = page.chapters.sortedBy { it.number }

    fun readable(pages: List<ChapterPage>): List<ChapterRef> =
        pages.flatMap { it.chapters }.sortedBy { it.number }

    private fun hits(array: JSONArray?): List<SearchHit> {
        if (array == null) return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val title = item.optString("title").trim()
            val slug = item.optString("slug").trim()
            if (title.isBlank() || slug.isBlank()) return@mapNotNull null
            SearchHit(
                title = title,
                url = novelUrl(slug),
                poster = item.optString("cover_image").trim().ifBlank { null },
            )
        }
    }

    private fun chapterRef(entry: JSONObject): ChapterRef? {
        val id = entry.optString("id").trim()
        if (id.isBlank()) return null
        val number = entry.optInt("chapter_number")
        val title = entry.optString("title").trim()
        return ChapterRef(
            id = id,
            number = number,
            name = chapterName(number, title),
        )
    }

    /**
     * The payload names a chapter either descriptively ("Dark Mage War (8)") or with its own number
     * ("Episode 18"), and never says which. A title that already names the number is left alone;
     * anything else gets the number in front, since the reader's list is a flat run of names.
     */
    private fun chapterName(number: Int, title: String): String = when {
        title.isBlank() -> "Chapter $number"
        number <= 0 -> title
        namesItsNumber(number, title) -> title
        else -> "Chapter $number: $title"
    }

    private fun namesItsNumber(number: Int, title: String): Boolean =
        Regex("(?<!\\d)0*$number(?!\\d)").containsMatchIn(title)

    private fun names(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            array.optJSONObject(index)?.optString("name")?.trim()?.ifBlank { null }
        }
    }

    private fun releaseStatus(raw: String?): String? = when (raw?.trim()?.uppercase()) {
        "ONGOING" -> "Ongoing"
        "COMPLETED" -> "Completed"
        "CANCELLED" -> "Dropped"
        else -> null
    }
}

object JadescrollsProvider : MainAPI() {
    private const val CHAPTER_PAGE_SIZE = 200
    private const val MAX_CHAPTER_PAGES = 40
    private const val SEARCH_LIMIT = 40
    private const val LIST_PAGE_SIZE = 20

    override val name = "JadeScrolls"
    override val mainUrl = JadescrollsCatalog.SITE
    override val lang = "en"
    override val hasMainPage = true

    override val mainCategories = listOf("Latest" to "")

    private fun encode(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    private fun searchUrl(query: String): String =
        "${JadescrollsCatalog.API}/public/search?query=${encode(query)}&page=1&limit=$SEARCH_LIMIT"

    private fun listUrl(page: Int): String =
        "${JadescrollsCatalog.API}/novels/list?page=$page&limit=$LIST_PAGE_SIZE"

    private fun detailUrl(slug: String): String =
        "${JadescrollsCatalog.API}/novels?slug=${encode(slug)}"

    private fun chapterListUrl(novelId: String, page: Int): String =
        "${JadescrollsCatalog.API}/novels-chapter/$novelId/chapters/list" +
            "?page=$page&limit=$CHAPTER_PAGE_SIZE"

    private fun chapterBodyUrl(ids: JadescrollsCatalog.ChapterIds): String =
        "${JadescrollsCatalog.API}/novels-chapter/${ids.novelId}/chapters/${ids.chapterId}"

    private fun responses(hits: List<JadescrollsCatalog.SearchHit>): List<SearchResponse> =
        hits.map { hit ->
            newSearchResponse(name = hit.title, url = hit.url) {
                posterUrl = hit.poster
            }
        }

    override suspend fun search(query: String): List<SearchResponse> {
        // The search endpoint refuses a raw space, so the query goes out percent-encoded.
        val body = app.get(searchUrl(query)).text
        return responses(JadescrollsCatalog.parseSearch(body))
    }

    override suspend fun loadMainPage(
        page: Int,
        mainCategory: String?,
        orderBy: String?,
        tag: String?,
    ): HeadMainPageResponse {
        val url = listUrl(page)
        val body = app.get(url).text
        return HeadMainPageResponse(url, responses(JadescrollsCatalog.parseList(body)))
    }

    override suspend fun load(url: String): LoadResponse? {
        val slug = JadescrollsCatalog.slugFromUrl(url) ?: return null
        val detail = JadescrollsCatalog.parseDetail(app.get(detailUrl(slug)).text) ?: return null

        val chapters = JadescrollsCatalog.readable(chapterPages(detail.id)).map { chapter ->
            newChapterData(
                name = chapter.name,
                url = JadescrollsCatalog.chapterUrl(detail.id, chapter.id),
                fix = false,
            )
        }

        return newStreamResponse(detail.title, url, chapters) {
            posterUrl = detail.poster
            author = detail.author
            synopsis = detail.synopsis?.let { Jsoup.parse(it).text() }
            genre = detail.genres
            setStatus(detail.status)
            score = Score.from5(detail.rating)
            views = detail.views
        }
    }

    override suspend fun loadHtml(url: String): String? {
        val ids = JadescrollsCatalog.chapterIdsFromUrl(url) ?: return null
        val body = app.get(chapterBodyUrl(ids)).text
        return JadescrollsCatalog.parseChapterContent(body)
    }

    private suspend fun chapterPages(novelId: String): List<JadescrollsCatalog.ChapterPage> {
        val pages = mutableListOf(
            JadescrollsCatalog.parseChapters(app.get(chapterListUrl(novelId, 1)).text)
        )
        val totalPages = pages.first().totalPages.coerceAtMost(MAX_CHAPTER_PAGES)
        var page = 2
        while (page <= totalPages) {
            pages += JadescrollsCatalog.parseChapters(app.get(chapterListUrl(novelId, page)).text)
            page += 1
        }
        return pages
    }
}
