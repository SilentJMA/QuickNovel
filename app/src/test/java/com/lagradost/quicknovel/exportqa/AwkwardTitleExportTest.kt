package com.lagradost.quicknovel.exportqa

import com.lagradost.quicknovel.epub.export.EpubExportResult
import com.lagradost.quicknovel.epub.export.exportFileName
import com.lagradost.quicknovel.epub.export.exportIdentifier
import com.lagradost.quicknovel.epub.export.validateEpubArchive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.w3c.dom.Element

private const val RESERVED_TITLE = "A|B\\C?D*E<F\"G:H>I+J[K]L/M'N&O"
private const val COMBINING_TITLE = "Cafe\u0301 \u0421\u043B\u043E\u0432\u043E \u4E16\u754C"
private val reservedFileNameCharacters = listOf('|', '\\', '?', '*', '<', '>', ':', '+', '[', ']', '/', '\'')

class AwkwardTitleExportTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun titleWithEveryReservedCharacterNamesAReadableFile() {
        val book = BookOnDisk(folder.newFolder("reserved-title"))
        book.chapter(0, "Arrival")

        val fileName = exportFileName(RESERVED_TITLE, QA_AUTHOR, QA_BOOK_ID)
        val result = book.export(book.source(title = RESERVED_TITLE), fileName = fileName)

        assertEquals(EpubExportResult.Saved(fileName, 1, 1), result)
        assertTrue("the name ends with the epub extension", fileName.endsWith(".epub"))
        reservedFileNameCharacters.forEach { character ->
            assertFalse("the name holds no reserved character '$character': $fileName", character in fileName)
        }
        EpubArchive(book.savedFile).use { archive ->
            assertEquals(RESERVED_TITLE, archive.metadataText("title"))
            assertEquals(RESERVED_TITLE, archive.readBook().metadata.firstTitle.trim())
            assertTrue(
                "the package document escapes the angle bracket from the title",
                "&lt;F" in archive.text("OEBPS/content.opf"),
            )
            assertEquals(emptyList<String>(), validateEpubArchive(book.savedFile))
        }
    }

    @Test
    fun threeHundredCharacterTitleIsShortenedForTheFileAndKeptWholeInsideTheBook() {
        val book = BookOnDisk(folder.newFolder("long-title"))
        book.chapter(0, "Arrival")
        val title = "T".repeat(300)

        val fileName = exportFileName(title, null, QA_BOOK_ID)
        val result = book.export(book.source(title = title, author = null), fileName = fileName)

        assertEquals(EpubExportResult.Saved(fileName, 1, 1), result)
        assertEquals("T".repeat(100) + ".epub", fileName)
        EpubArchive(book.savedFile).use { archive ->
            assertEquals(title, archive.metadataText("title"))
            assertEquals(title, archive.readBook().metadata.firstTitle.trim())
        }
    }

    @Test
    fun emptyAuthorLeavesNoCreatorAndNoAuthorInTheName() {
        val book = BookOnDisk(folder.newFolder("empty-author"))
        book.chapter(0, "Arrival")

        val fileName = exportFileName(QA_TITLE, "", QA_BOOK_ID)
        val result = book.export(book.source(author = ""), fileName = fileName)

        assertEquals(EpubExportResult.Saved("$QA_TITLE.epub", 1, 1), result)
        EpubArchive(book.savedFile).use { archive ->
            assertEquals(emptyList<Element>(), archive.metadata("creator"))
            assertEquals(
                emptyList<String>(),
                archive.readBook().metadata.authors.map { "${it.firstname} ${it.lastname}".trim() },
            )
            assertEquals(emptyList<String>(), validateEpubArchive(book.savedFile))
        }
    }

    @Test
    fun nonAsciiTitleWithCombiningMarksSurvivesTheRoundTrip() {
        val book = BookOnDisk(folder.newFolder("combining-title"))
        book.chapter(0, "Arrival")

        val fileName = exportFileName(COMBINING_TITLE, null, QA_BOOK_ID)
        val result = book.export(book.source(title = COMBINING_TITLE, author = null), fileName = fileName)

        assertEquals(EpubExportResult.Saved("$COMBINING_TITLE.epub", 1, 1), result)
        EpubArchive(book.savedFile).use { archive ->
            assertEquals(COMBINING_TITLE, archive.metadataText("title"))
            assertEquals(COMBINING_TITLE, archive.readBook().metadata.firstTitle.trim())
            assertTrue("the combining mark is kept as written", "e\u0301" in archive.metadataText("title").orEmpty())
        }
    }

    @Test
    fun identifierFollowsTheTitleAndTreatsAnAbsentAuthorAsEmpty() {
        val reserved = exportIdentifier(QA_API, RESERVED_TITLE, null)

        assertEquals(reserved, exportIdentifier(QA_API, RESERVED_TITLE, ""))
        assertTrue("distinct titles give distinct identifiers", reserved != exportIdentifier(QA_API, COMBINING_TITLE, null))
        assertTrue(
            "the identifier is a UUID of version 5",
            reserved.matches(Regex("[0-9a-f]{8}-[0-9a-f]{4}-5[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}")),
        )
    }

    @Test
    fun chapterTitleWithMarkupCharactersSurvivesTheNcxRoundTrip() {
        val book = BookOnDisk(folder.newFolder("markup-title"))
        val title = "Tea & Crumpets <Not a Tag>"
        book.chapter(0, title)
        book.chapter(1, "After")

        val result = book.export()

        assertTrue(result.toString(), result is EpubExportResult.Saved)
        EpubArchive(book.savedFile).use { archive ->
            assertEquals(listOf(title, "After"), archive.readBook().tableOfContents.tocReferences.map { it.title })
            val ncx = archive.text("OEBPS/toc.ncx")
            assertTrue("the NCX escapes the ampersand", "Tea &amp; Crumpets" in ncx)
            assertTrue("the NCX escapes the angle brackets", "&lt;Not a Tag&gt;" in ncx)
        }
    }
}
