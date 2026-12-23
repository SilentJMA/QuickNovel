package com.lagradost.quicknovel.epub.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class EpubMetadataTest {
    @Test
    fun identifierIsStableForTheSameBook() {
        assertEquals(
            exportIdentifier("Api", "Title", "Author"),
            exportIdentifier("Api", "Title", "Author"),
        )
    }

    @Test
    fun identifierIsANameBasedUuid() {
        assertTrue(
            exportIdentifier("Api", "Title", "Author")
                .matches(Regex("[0-9a-f]{8}-[0-9a-f]{4}-5[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}")),
        )
    }

    @Test
    fun identifierChangesWithEveryInput() {
        val identifier = exportIdentifier("Api", "Title", "Author")

        assertNotEquals(identifier, exportIdentifier("Other", "Title", "Author"))
        assertNotEquals(identifier, exportIdentifier("Api", "Other", "Author"))
        assertNotEquals(identifier, exportIdentifier("Api", "Title", "Other"))
    }

    @Test
    fun absentAuthorNamesTheSameBookAsAnEmptyOne() {
        assertEquals(exportIdentifier("Api", "Title", null), exportIdentifier("Api", "Title", ""))
    }

    @Test
    fun descriptionIsPlainText() {
        val description = epubMetadataOf(source(synopsis = "<p>Hello&nbsp;<b>world</b></p>")).description

        assertTrue(description!!.contains("Hello"))
        assertTrue(description.contains("world"))
        assertFalse(description.contains('<'))
        assertFalse(description.contains('&'))
    }

    @Test
    fun blankSynopsisYieldsNoDescription() {
        assertNull(epubMetadataOf(source(synopsis = null)).description)
        assertNull(epubMetadataOf(source(synopsis = "  <p></p> ")).description)
    }

    @Test
    fun blankAuthorIsDropped() {
        assertNull(epubMetadataOf(source(author = "   ")).author)
        assertEquals("Author", epubMetadataOf(source(author = "Author")).author)
    }

    @Test
    fun languageIsATwoOrThreeLetterCode() {
        assertTrue(epubMetadataOf(source()).language.matches(Regex("[a-z]{2,3}|und")))
    }

    @Test
    fun metadataCarriesTitleIdentifierAndCover() {
        val exportSource = source()
        val metadata = epubMetadataOf(exportSource)

        assertEquals("Title", metadata.title)
        assertEquals(exportIdentifier(exportSource.apiName, exportSource.title, exportSource.author), metadata.identifier)
        assertEquals(exportSource.coverFile, metadata.coverFile)
    }

    private fun source(
        author: String? = "Author",
        synopsis: String? = null,
    ): EpubExportSource = EpubExportSource(
        bookId = 1,
        apiName = "Api",
        title = "Title",
        author = author,
        synopsis = synopsis,
        chaptersDir = File("unused"),
        coverFile = File("cover.jpg"),
        offset = 0,
    )
}
