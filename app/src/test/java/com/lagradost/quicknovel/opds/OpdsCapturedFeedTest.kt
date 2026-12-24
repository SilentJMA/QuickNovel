package com.lagradost.quicknovel.opds

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Parser checks against feeds captured from the shipped catalogs, so the shapes the
 * browser relies on stay covered as the services change.
 * */
class OpdsCapturedFeedTest {
    private fun fixture(name: String): String =
        OpdsCapturedFeedTest::class.java.getResourceAsStream("/opds/$name")!!
            .bufferedReader().readText()

    @Test
    fun `gutenberg start page only offers sections`() {
        val feed = OpdsFeedParser.parse(fixture("gutenberg-root.xml"), "https://www.gutenberg.org/ebooks.opds/")

        assertEquals("Project Gutenberg", feed.title)
        assertEquals(listOf("Popular", "Latest", "Random"), feed.entries.map { it.title })
        assertTrue(feed.entries.all { it.sectionUrl != null && !it.isDownloadable })
        assertNull(feed.nextUrl)
    }

    @Test
    fun `gutenberg book list pages through subsections`() {
        val feed = OpdsFeedParser.parse(fixture("gutenberg-search.xml"), GUTENBERG_SEARCH)

        assertEquals(25, feed.entries.size)
        assertTrue(feed.entries.all { it.sectionUrl?.endsWith(".opds") == true })
        assertTrue(feed.entries.all { it.coverUrl?.startsWith("data:image/png;base64,") == true })
        assertEquals(
            "https://www.gutenberg.org/ebooks/search.opds/?sort_order=downloads&start_index=26",
            feed.nextUrl
        )
    }

    @Test
    fun `gutenberg book page lists every epub flavour`() {
        val feed = OpdsFeedParser.parse(fixture("gutenberg-book.xml"), "https://www.gutenberg.org/ebooks/1342.opds")

        assertEquals(2, feed.entries.size)
        assertTrue(feed.entries.all { it.isDownloadable })
        assertEquals(
            "https://www.gutenberg.org/cache/epub/1342/pg1342.cover.medium.jpg",
            feed.entries.first().coverUrl
        )
        assertEquals("Austen, Jane", feed.entries.first().author)
        assertEquals(
            setOf(
                "https://www.gutenberg.org/ebooks/1342.epub.noimages",
                "https://www.gutenberg.org/ebooks/1342.epub3.images",
                "https://www.gutenberg.org/ebooks/1342.epub.images",
            ),
            feed.entries.flatMap { entry -> entry.acquisitions.map { it.url } }.toSet()
        )
    }

    @Test
    fun `wolne lektury root is a navigation feed with a search description`() {
        val feed = OpdsFeedParser.parse(fixture("wolne-root.xml"), "https://wolnelektury.pl/opds/")

        assertEquals("Wolne Lektury", feed.title)
        assertEquals(5, feed.entries.size)
        assertTrue(feed.entries.none { it.isDownloadable })
        assertEquals("http://wolnelektury.pl/static/opensearch.xml", feed.searchUrl)
    }

    @Test
    fun `wolne lektury genres all lead somewhere`() {
        val feed = OpdsFeedParser.parse(fixture("wolne-genres.xml"), "https://wolnelektury.pl/opds/genre/")

        assertTrue(feed.entries.size > 50)
        assertTrue(feed.entries.all { it.sectionUrl?.startsWith("https://wolnelektury.pl/opds/genre/") == true })
    }

    @Test
    fun `wolne lektury books expose their epub link`() {
        val feed = OpdsFeedParser.parse(
            fixture("wolne-books.xml"),
            "https://wolnelektury.pl/opds/genre/powiesc-grozy/"
        )

        assertEquals(4, feed.entries.size)
        assertTrue(feed.entries.all { it.isDownloadable })
        assertTrue(feed.entries.all { entry -> entry.acquisitions.size == 1 })
        assertEquals(
            "http://wolnelektury.pl/media/book/epub/krol-zamczyska.epub",
            feed.entries.first().acquisitions.single().url
        )
        assertEquals("Seweryn Goszczyński", feed.entries.first().author)
    }

    @Test
    fun `gutenberg search results list the matching books`() {
        val feed = OpdsFeedParser.parse(
            fixture("gutenberg-query.xml"),
            "https://www.gutenberg.org/ebooks/search.opds/?query=dickens"
        )

        assertEquals("Books: dickens", feed.title)
        assertEquals(27, feed.entries.size)
        assertTrue(feed.entries.any { it.title == "David Copperfield" })
        assertTrue(feed.entries.all { it.sectionUrl != null })
        assertEquals(
            "https://www.gutenberg.org/ebooks/search.opds/?query=dickens&start_index=26",
            feed.nextUrl
        )
    }

    @Test
    fun `wolne lektury search answers with downloadable books`() {
        val feed = OpdsFeedParser.parse(
            fixture("wolne-search.xml"),
            "https://wolnelektury.pl/opds/search/?q=lalka"
        )

        assertEquals("Wyniki wyszukiwania", feed.title)
        assertEquals(5, feed.entries.size)
        assertTrue(feed.entries.all { it.isDownloadable })
        assertEquals("Lalka", feed.entries[1].title)
    }

    companion object {
        private const val GUTENBERG_SEARCH =
            "https://www.gutenberg.org/ebooks/search.opds/?sort_order=downloads"
    }
}
