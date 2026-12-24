package com.lagradost.quicknovel.opds

import com.lagradost.quicknovel.DataStore
import com.lagradost.quicknovel.providers.OpdsProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A book taken out of a catalog has to open from the library long after the feed is gone,
 * so the entry is stored with the book instead of being looked up again.
 * */
class OpdsLibraryTest {
    private fun fixture(name: String): String =
        OpdsLibraryTest::class.java.getResourceAsStream("/opds/$name")!!
            .bufferedReader().readText()

    private fun wolneBooks(): OpdsFeed =
        OpdsFeedParser.parse(fixture("wolne-books.xml"), "https://wolnelektury.pl/opds/")

    private fun saved(id: String) = OpdsSavedBook(
        OpdsEntry(
            id = id,
            title = id,
            author = null,
            summary = null,
            coverUrl = null,
            sectionUrl = null,
            acquisitions = listOf(OpdsAcquisition("$id.epub", "EPUB", "application/epub+zip")),
        )
    )

    @Test
    fun `saving the same book twice keeps one copy`() {
        val merged = OpdsLibrary.merge(listOf(saved("a"), saved("b")), saved("a"))

        assertEquals(listOf("b", "a"), merged.map { it.entry.id })
    }

    @Test
    fun `the store keeps the newest two hundred books`() {
        val books = (1..250).map { saved("book-$it") }
        val merged = books.drop(1).fold(books.take(1)) { acc, book -> OpdsLibrary.merge(acc, book) }

        assertEquals(200, merged.size)
        assertEquals("book-250", merged.last().entry.id)
        assertEquals("book-51", merged.first().entry.id)
    }

    @Test
    fun `a prefixed id still finds its book`() {
        val books = listOf(saved("urn:gutenberg:1342"))

        assertEquals(
            "urn:gutenberg:1342",
            OpdsLibrary.match(books, "https://www.gutenberg.org/urn:gutenberg:1342")?.entry?.id
        )
        assertNull(OpdsLibrary.match(books, "https://wolnelektury.pl/katalog/lektura/krol-zamczyska/"))
    }

    @Test
    fun `stored books survive the json round trip`() {
        val stored = OpdsSavedBookList(
            listOf(OpdsSavedBook(wolneBooks().entries.first(), wolneBooks().entries.drop(1)))
        )

        val json = DataStore.mapper.writeValueAsString(stored)
        val restored = DataStore.mapper.readValue(json, OpdsSavedBookList::class.java)

        assertEquals(stored, restored)
    }

    @Test
    fun `a stored entry opens the book the library kept`() = runBlocking {
        val provider = OpdsProvider(OpdsCatalogs.builtIns.last())
        val feed = wolneBooks()
        val book = provider.toEpubResponse(feed.entries.first(), feed.entries.drop(1))

        // Wolne Lektury points its ids at HTML pages, which is why the feed cannot be revisited.
        assertEquals("https://wolnelektury.pl/katalog/lektura/krol-zamczyska/", book.url)
        assertEquals("Król zamczyska", book.name)
        assertEquals("Seweryn Goszczyński", book.author)
        assertEquals(
            listOf("http://wolnelektury.pl/media/book/epub/krol-zamczyska.epub"),
            book.downloadLinks.map { it.url }
        )
        assertEquals("EPUB", book.downloadLinks.single().name)
        assertTrue(book.posterUrl?.startsWith("http") == true)
        assertNull(book.synopsis)
    }

    @Test
    fun `the page lists the other books of the feed as related`() = runBlocking {
        val provider = OpdsProvider(OpdsCatalogs.builtIns.last())
        val feed = wolneBooks()
        val book = provider.toEpubResponse(feed.entries.first(), feed.entries)

        assertEquals(feed.entries.size - 1, book.related?.size)
        assertTrue(book.related!!.none { it.url == feed.entries.first().id })
        assertEquals(feed.entries[1].id, book.related!!.first().url)
        assertEquals(provider.name, book.related!!.first().apiName)
    }
}
