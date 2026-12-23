package com.lagradost.quicknovel.exportqa

import com.lagradost.quicknovel.epub.export.EpubExportResult
import com.lagradost.quicknovel.epub.export.validateEpubArchive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PartialAndOffsetExportTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun holeInTheMiddleWritesOnlyTheChaptersBeforeIt() {
        val book = BookOnDisk(folder.newFolder("hole"))
        book.chapter(0, "Arrival")
        book.chapter(1, "The Long Stair")
        book.chapter(3, "Dust")
        book.chapter(4, "Ledger")

        val result = book.export()

        assertEquals(EpubExportResult.Saved("qa-export.epub", 2, 5), result)
        EpubArchive(book.savedFile).use { archive ->
            val titles = archive.readBook().tableOfContents.tocReferences.map { it.title }
            assertEquals(listOf("Arrival", "The Long Stair"), titles)
            assertEquals("Arrival", titles.first())
            assertEquals("The Long Stair", titles.last())
            assertEquals(listOf("OEBPS/chapter0.html", "OEBPS/chapter1.html"), archive.spineHrefs())
            assertFalse("the chapter after the hole is not written", "OEBPS/chapter2.html" in archive.paths)
            assertEquals(emptyList<String>(), validateEpubArchive(book.savedFile))
        }
    }

    @Test
    fun offsetBookStartsAtItsFirstStoredIndex() {
        val book = BookOnDisk(folder.newFolder("offset"))
        listOf("Prologue", "Before", "Cinder", "Ash", "Harbour").forEachIndexed { index, title ->
            book.chapter(index, title)
        }

        val result = book.export(book.source(offset = 2))

        assertEquals(EpubExportResult.Saved("qa-export.epub", 3, 3), result)
        EpubArchive(book.savedFile).use { archive ->
            val titles = archive.readBook().tableOfContents.tocReferences.map { it.title }
            assertEquals(listOf("Cinder", "Ash", "Harbour"), titles)
            assertEquals("Cinder", titles.first())
            assertEquals("Harbour", titles.last())
            assertEquals(listOf("OEBPS/chapter2.html", "OEBPS/chapter3.html", "OEBPS/chapter4.html"), archive.spineHrefs())
            assertFalse("the chapters before the offset are not written", "OEBPS/chapter0.html" in archive.paths)
            assertEquals(emptyList<String>(), validateEpubArchive(book.savedFile))
        }
    }

    @Test
    fun chapterWithoutANewlineEndsTheBookThere() {
        val book = BookOnDisk(folder.newFolder("no-newline"))
        book.chapter(0, "Zero")
        book.chapterWithoutNewline(1, "A title with no body")
        book.chapter(2, "Two")

        val result = book.export()

        assertEquals(EpubExportResult.Saved("qa-export.epub", 1, 3), result)
        EpubArchive(book.savedFile).use { archive ->
            assertEquals(listOf("Zero"), archive.readBook().tableOfContents.tocReferences.map { it.title })
            assertEquals(listOf("OEBPS/chapter0.html"), archive.spineHrefs())
            assertFalse(
                "the chapter that holds no newline is not written",
                "A title with no body" in archive.text("OEBPS/toc.ncx"),
            )
        }
    }

    @Test
    fun leadingZeroChapterNameIsNotCountedAsAChapter() {
        val book = BookOnDisk(folder.newFolder("leading-zero"))
        book.chapter(0, "Zero")
        book.chapterFile("01", "Leading Zero")
        book.chapter(2, "Two")

        val result = book.export()

        assertEquals(EpubExportResult.Saved("qa-export.epub", 1, 3), result)
        EpubArchive(book.savedFile).use { archive ->
            assertEquals(listOf("Zero"), archive.readBook().tableOfContents.tocReferences.map { it.title })
            assertFalse("the leading-zero name is not written", "OEBPS/chapter1.html" in archive.paths)
            assertFalse(
                "the leading-zero chapter is not in the table of contents",
                "Leading Zero" in archive.text("OEBPS/toc.ncx"),
            )
        }
    }
}
