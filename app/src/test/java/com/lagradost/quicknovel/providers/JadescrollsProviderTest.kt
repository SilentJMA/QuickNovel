package com.lagradost.quicknovel.providers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JadescrollsProviderTest {
    private val novelId = "67acde7751eef3dc4df02282"

    private val searchJson = """
        {
          "novels": [
            {
              "id": "67acde7751eef3dc4df02282",
              "title": "Magic Academy's Genius Blinker",
              "slug": "magic-academys-genius-blinker",
              "cover_image": "https://images.jadescrolls.com/novels/1768571696382-9dde2dfc.webp",
              "content_rating": "EVERYONE",
              "type": "TRANSLATED"
            },
            {
              "id": "c0880cd0-d6a9-4545-8080-f29a1e751c67",
              "title": "Magic Academy's Receptionist",
              "slug": "magic-academys-receptionist",
              "cover_image": null,
              "content_rating": "EVERYONE",
              "type": "ORIGINAL"
            }
          ],
          "genres": [],
          "authors": []
        }
    """.trimIndent()

    private val listJson = """
        {
          "data": [
            {
              "id": "e69a912e-ab9e-49a5-b341-58c2de78b066",
              "title": "The Terminally Ill Duke Becomes Obsessive Every Night",
              "slug": "the-terminally-ill-duke-becomes-obsessive-every-night",
              "cover_image": "https://images.jadescrolls.com/novels/1798273941178-7042c25a",
              "chapters_count": 122,
              "metadata": {"average_rating": 0, "release_status": "ONGOING"}
            }
          ],
          "meta": {"total": 233, "page": 1, "limit": 3, "total_pages": 78}
        }
    """.trimIndent()

    private val detailJson = """
        {
          "id": "67acde7751eef3dc4df02282",
          "title": "Magic Academy's Genius Blinker",
          "slug": "magic-academys-genius-blinker",
          "synopsis": "<p>A character with extreme difficulty</p><p><br></p>",
          "author_name": "Eunmilhi",
          "translator_name": "Zenith",
          "cover_image": "https://images.jadescrolls.com/novels/1768571696382-9dde2dfc.webp",
          "chapters_count": 552,
          "metadata": {
            "average_rating": 4.448228882833788,
            "language": "Korean",
            "status": "ACTIVE",
            "content_rating": "EVERYONE",
            "type": "TRANSLATED",
            "release_status": "COMPLETED"
          },
          "genres": [{"id": "c8b536fa", "name": "Fantasy", "image": null}],
          "sub_genres": [
            {"id": "34e5c717", "name": "Action", "image": null},
            {"id": "8071a9d5", "name": "Fantasy", "image": null}
          ],
          "total_views": 552111
        }
    """.trimIndent()

    private val chaptersJson = """
        {
          "data": [
            {
              "id": "6891f42590b5088c5e06f253",
              "title": "An Epilogue for the Epilogue",
              "chapter_number": 552,
              "status": "PUBLISHED",
              "type": "PREMIUM",
              "min_tier_no": 8,
              "coin_value": 25
            },
            {
              "id": "6872dbe2f000e93621acb2c7",
              "title": "The Progenitor Mage's Fragment (1)",
              "chapter_number": 505,
              "status": "PUBLISHED",
              "type": "FREE",
              "min_tier_no": null,
              "coin_value": null
            },
            {
              "id": "6872db6ff000e93621acadcf",
              "title": "Dark Mage War (8)",
              "chapter_number": 504,
              "status": "PUBLISHED",
              "type": "FREE"
            },
            {
              "id": "6872db000000000000000001",
              "title": "",
              "chapter_number": 503,
              "status": "PUBLISHED",
              "type": "FREE"
            },
            {
              "id": "6872db000000000000000002",
              "chapter_number": 502,
              "status": "PUBLISHED"
            }
          ],
          "meta": {
            "total": 552,
            "page": 1,
            "limit": 200,
            "total_pages": 1,
            "novel": {"id": "67acde7751eef3dc4df02282", "slug": "magic-academys-genius-blinker"}
          }
        }
    """.trimIndent()

    private val firstPageJson = """
        {
          "data": [
            {"id": "ch4", "title": "Four", "chapter_number": 4, "type": "PREMIUM"},
            {"id": "ch3", "title": "Three", "chapter_number": 3, "type": "FREE"}
          ],
          "meta": {"total": 4, "page": 1, "limit": 2, "total_pages": 2}
        }
    """.trimIndent()

    private val lastPageJson = """
        {
          "data": [
            {"id": "ch2", "title": "Two", "chapter_number": 2, "type": "FREE"},
            {"id": "ch1", "title": "One", "chapter_number": 1, "type": "FREE"}
          ],
          "meta": {"total": 4, "page": 2, "limit": 2, "total_pages": 2}
        }
    """.trimIndent()

    // ------------------------------------------------------------------ search and list

    @Test
    fun searchReadsEveryHitFromTheNovelsArray() {
        val hits = JadescrollsCatalog.parseSearch(searchJson)

        assertEquals(2, hits.size)
        assertEquals("Magic Academy's Genius Blinker", hits[0].title)
        assertEquals(
            "https://jadescrolls.com/novel/magic-academys-genius-blinker",
            hits[0].url
        )
        assertEquals(
            "https://images.jadescrolls.com/novels/1768571696382-9dde2dfc.webp",
            hits[0].poster
        )
        assertEquals("magic-academys-receptionist", hits[1].url.substringAfterLast('/'))
        assertNull(hits[1].poster)
    }

    @Test
    fun searchSkipsHitsWithoutTitleOrSlug() {
        val json = """
            {"novels": [
              {"title": "No slug here", "cover_image": null},
              {"slug": "no-title-here", "cover_image": null},
              {"title": "Kept", "slug": "kept", "cover_image": null}
            ]}
        """.trimIndent()

        val hits = JadescrollsCatalog.parseSearch(json)

        assertEquals(listOf("Kept"), hits.map { it.title })
    }

    @Test
    fun searchAnswersWithAnEmptyListWhenNothingMatches() {
        assertEquals(emptyList<JadescrollsCatalog.SearchHit>(), JadescrollsCatalog.parseSearch("""{"novels":[],"genres":[],"authors":[]}"""))
        assertEquals(emptyList<JadescrollsCatalog.SearchHit>(), JadescrollsCatalog.parseSearch("""{"error":{"statusCode":500}}"""))
    }

    @Test
    fun listReadsTheDataArrayAndLeavesTheMetaAlone() {
        val hits = JadescrollsCatalog.parseList(listJson)

        assertEquals(1, hits.size)
        assertEquals(
            "https://jadescrolls.com/novel/the-terminally-ill-duke-becomes-obsessive-every-night",
            hits[0].url
        )
        assertEquals(
            "The Terminally Ill Duke Becomes Obsessive Every Night",
            hits[0].title
        )
    }

    // -------------------------------------------------------------------- novel detail

    @Test
    fun detailReadsTheFieldsTheNovelPageShows() {
        val detail = JadescrollsCatalog.parseDetail(detailJson)!!

        assertEquals(novelId, detail.id)
        assertEquals("Magic Academy's Genius Blinker", detail.title)
        assertEquals("magic-academys-genius-blinker", detail.slug)
        assertEquals("Eunmilhi", detail.author)
        assertEquals(
            "https://images.jadescrolls.com/novels/1768571696382-9dde2dfc.webp",
            detail.poster
        )
        assertTrue(detail.synopsis!!.startsWith("<p>A character with extreme difficulty"))
        assertEquals(listOf("Fantasy", "Action"), detail.genres)
        assertEquals("Completed", detail.status)
        assertEquals(4.448228882833788, detail.rating!!, 1e-12)
        assertEquals(552111, detail.views)
    }

    @Test
    fun detailMapsTheUpstreamStatusWordsOntoTheAppOnes() {
        fun statusOf(raw: String): String? = JadescrollsCatalog.parseDetail(
            """{"id":"x","title":"T","metadata":{"release_status":"$raw"}}"""
        )!!.status

        assertEquals("Ongoing", statusOf("ONGOING"))
        assertEquals("Completed", statusOf("COMPLETED"))
        assertEquals("Dropped", statusOf("CANCELLED"))
        assertNull(statusOf("COMINGSOON"))
    }

    @Test
    fun detailLeavesUnratedNovelsWithoutAScore() {
        val detail = JadescrollsCatalog.parseDetail(
            """{"id":"x","title":"T","metadata":{"average_rating":0,"release_status":"ONGOING"}}"""
        )!!

        assertNull(detail.rating)
        assertNull(detail.views)
        assertEquals(emptyList<String>(), detail.genres)
    }

    @Test
    fun detailIsNullWhenThePayloadCarriesNoNovel() {
        assertNull(JadescrollsCatalog.parseDetail("""{"error":{"statusCode":404,"message":"Novel not found"}}"""))
    }

    // --------------------------------------------------------------- chapter list

    @Test
    fun chaptersKeepOnlyFreeEntries() {
        val page = JadescrollsCatalog.parseChapters(chaptersJson)

        assertEquals(1, page.totalPages)
        assertEquals(
            listOf("6872dbe2f000e93621acb2c7", "6872db6ff000e93621acadcf", "6872db000000000000000001"),
            page.chapters.map { it.id }
        )
        assertTrue(page.chapters.none { it.id == "6891f42590b5088c5e06f253" })
        assertTrue(page.chapters.none { it.name.contains("Epilogue") })
        assertEquals(listOf(505, 504, 503), page.chapters.map { it.number })
    }

    @Test
    fun chapterNamesCarryTheChapterNumberInFrontOfTheTitle() {
        val page = JadescrollsCatalog.parseChapters(chaptersJson)

        assertEquals(
            listOf(
                "Chapter 505: The Progenitor Mage's Fragment (1)",
                "Chapter 504: Dark Mage War (8)",
                "Chapter 503",
            ),
            page.chapters.map { it.name },
        )
    }

    @Test
    fun chaptersFallBackToTheChapterNumberWhenTheTitleIsBlank() {
        val page = JadescrollsCatalog.parseChapters(chaptersJson)

        assertEquals("Chapter 503", page.chapters.last().name)
        assertEquals("Chapter 504: Dark Mage War (8)", page.chapters[1].name)
    }

    @Test
    fun aChapterWithoutANumberKeepsItsTitleAlone() {
        val json = """
            {"data": [{"id": "prologue", "title": "Prologue", "type": "FREE"}]}
        """.trimIndent()

        assertEquals("Prologue", JadescrollsCatalog.parseChapters(json).chapters.single().name)
    }

    @Test
    fun aTitleThatAlreadyNamesItsNumberIsNotPrefixedTwice() {
        val json = """
            {"data": [
              {"id": "a", "title": "Episode 18", "chapter_number": 18, "type": "FREE"},
              {"id": "b", "title": "TIDK 30", "chapter_number": 30, "type": "FREE"},
              {"id": "c", "title": "TIDK 01", "chapter_number": 1, "type": "FREE"},
              {"id": "d", "title": "Beat 5 (2)", "chapter_number": 5, "type": "FREE"},
              {"id": "e", "title": "The 100th Day", "chapter_number": 1, "type": "FREE"},
              {"id": "f", "title": "Magic Survival (4)", "chapter_number": 152, "type": "FREE"}
            ]}
        """.trimIndent()

        assertEquals(
            listOf(
                "Episode 18",
                "TIDK 30",
                "TIDK 01",
                "Beat 5 (2)",
                "Chapter 1: The 100th Day",
                "Chapter 152: Magic Survival (4)",
            ),
            JadescrollsCatalog.parseChapters(json).chapters.map { it.name },
        )
    }

    @Test
    fun chaptersDropEntriesWithoutAFreeType() {
        val onlyLocked = """
            {"data": [{"id": "p1", "title": "Tail", "chapter_number": 552, "type": "PREMIUM"}],
             "meta": {"total": 1, "page": 1, "limit": 200, "total_pages": 1}}
        """.trimIndent()
        val untagged = """
            {"data": [{"id": "u1", "title": "Unknown", "chapter_number": 7}],
             "meta": {"total": 1, "page": 1, "limit": 200, "total_pages": 1}}
        """.trimIndent()

        assertEquals(emptyList<JadescrollsCatalog.ChapterRef>(), JadescrollsCatalog.parseChapters(onlyLocked).chapters)
        assertEquals(emptyList<JadescrollsCatalog.ChapterRef>(), JadescrollsCatalog.parseChapters(untagged).chapters)
    }

    @Test
    fun readableOrdersThePageAscending() {
        val page = JadescrollsCatalog.parseChapters(chaptersJson)

        assertEquals(listOf(503, 504, 505), JadescrollsCatalog.readable(page).map { it.number })
    }

    @Test
    fun pagingFollowsTheResponseTotalPagesAndSortsAfterwards() {
        val first = JadescrollsCatalog.parseChapters(firstPageJson)
        val last = JadescrollsCatalog.parseChapters(lastPageJson)
        val pages = listOf(first, last).take(first.totalPages)

        assertEquals(2, first.totalPages)
        assertEquals(1, first.page)
        assertEquals(2, last.page)
        assertEquals(
            listOf(1, 2, 3),
            JadescrollsCatalog.readable(pages).map { it.number }
        )
        assertEquals(
            listOf("Chapter 1: One", "Chapter 2: Two", "Chapter 3: Three"),
            JadescrollsCatalog.readable(pages).map { it.name }
        )
    }

    @Test
    fun anUnpagedResponseStopsTheLoopAfterOneRequest() {
        val page = JadescrollsCatalog.parseChapters("""{"data":[]}""")

        assertEquals(1, page.totalPages)
        assertEquals(emptyList<JadescrollsCatalog.ChapterRef>(), JadescrollsCatalog.readable(page))
    }

    // -------------------------------------------------------------------- chapter text

    @Test
    fun chapterContentIsTheHtmlBody() {
        val json = """
            {
              "id": "67adadeb79abc55e921b0e63",
              "title": "Prologue",
              "chapter_number": 1,
              "type": "FREE",
              "content": "<p>After a game has been out for around ten years</p><p>Second paragraph</p>"
            }
        """.trimIndent()

        val content = JadescrollsCatalog.parseChapterContent(json)!!

        assertTrue(content.startsWith("<p>After a game has been out"))
        assertTrue(content.endsWith("Second paragraph</p>"))
    }

    @Test
    fun chapterContentIsNullWhenTheBodyIsMissing() {
        assertNull(JadescrollsCatalog.parseChapterContent("""{"id":"x","type":"FREE","content":""}"""))
        assertNull(JadescrollsCatalog.parseChapterContent("""{"id":"x","type":"FREE"}"""))
    }

    @Test
    fun chapterContentIsNullWhenTheBodyIsPaidEvenThoughItCarriesText() {
        val paid = """
            {
              "id": "6891f42590b5088c5e06f253",
              "title": "An Epilogue for the Epilogue",
              "chapter_number": 552,
              "type": "PREMIUM",
              "content": "<p>Text that must never reach the reader</p>"
            }
        """.trimIndent()
        val nullType = """
            {"id": "x", "type": null, "content": "<p>Text</p>"}
        """.trimIndent()

        assertNull(JadescrollsCatalog.parseChapterContent(paid))
        assertNull(JadescrollsCatalog.parseChapterContent(nullType))
    }

    @Test
    fun chapterContentNeedsTheExactFreeType() {
        val untagged = """{"id":"x","content":"<p>Text</p>"}"""
        val lowercase = """{"id":"x","type":"free","content":"<p>Text</p>"}"""
        val unexpected = """{"id":"x","type":"TRIAL","content":"<p>Text</p>"}"""

        assertNull(JadescrollsCatalog.parseChapterContent(untagged))
        assertNull(JadescrollsCatalog.parseChapterContent(lowercase))
        assertNull(JadescrollsCatalog.parseChapterContent(unexpected))
    }

    // ------------------------------------------------------------------ url identity

    @Test
    fun chapterUrlsCarryBothIds() {
        val url = JadescrollsCatalog.chapterUrl(novelId, "67adadeb79abc55e921b0e63")

        assertEquals("https://jadescrolls.com/chapter/$novelId/67adadeb79abc55e921b0e63", url)
        assertEquals(
            JadescrollsCatalog.ChapterIds(novelId, "67adadeb79abc55e921b0e63"),
            JadescrollsCatalog.chapterIdsFromUrl(url)
        )
    }

    @Test
    fun novelUrlsCarryTheSlugAndNothingElse() {
        assertEquals(
            "https://jadescrolls.com/novel/magic-academys-genius-blinker",
            JadescrollsCatalog.novelUrl("magic-academys-genius-blinker")
        )
        assertEquals(
            "magic-academys-genius-blinker",
            JadescrollsCatalog.slugFromUrl("https://jadescrolls.com/novel/magic-academys-genius-blinker/")
        )
        assertNull(JadescrollsCatalog.slugFromUrl("https://jadescrolls.com"))
        assertNull(JadescrollsCatalog.slugFromUrl("https://jadescrolls.com/search"))
    }

    @Test
    fun aNovelUrlIsNotAChapterUrl() {
        assertNull(
            JadescrollsCatalog.chapterIdsFromUrl(
                "https://jadescrolls.com/novel/magic-academys-genius-blinker"
            )
        )
    }
}
