package com.lagradost.quicknovel.exportqa

import com.lagradost.quicknovel.epub.export.EpubExportResult
import com.lagradost.quicknovel.epub.export.exportSelection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class EmptyBookExportTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun emptyChapterDirectoryWritesNoFile() {
        val book = BookOnDisk(folder.newFolder("empty-dir"))

        val result = book.export()

        assertEquals(EpubExportResult.NothingToExport, result)
        assertFalse("no destination file is created", book.savedFile.exists())
    }

    @Test
    fun missingChapterDirectoryWritesNoFile() {
        val book = BookOnDisk(folder.newFolder("missing-dir"))
        val source = book.source().copy(chaptersDir = File(folder.root, "not-created"))

        val result = book.export(source)

        assertEquals(EpubExportResult.NothingToExport, result)
        assertFalse("no destination file is created", book.savedFile.exists())
        assertFalse("the export does not create the missing chapter directory", File(folder.root, "not-created").exists())
    }

    @Test
    fun directoryWithoutNumberedChapterFilesWritesNoFile() {
        val book = BookOnDisk(folder.newFolder("unnumbered"))
        book.chapterFile("chapter-one", "Unnumbered")
        book.cover()

        val result = book.export(book.source(cover = File(book.coverDir, "poster.jpg")))

        assertEquals(EpubExportResult.NothingToExport, result)
        assertFalse("no destination file is created", book.savedFile.exists())
    }

    @Test
    fun destinationThatCannotBeOpenedFailsWithoutLeavingATempFile() {
        val book = BookOnDisk(folder.newFolder("closed-destination"))
        book.chapter(0, "Only")
        val before = book.inputDigests()

        val result = exportSelection(
            cacheDir = book.cacheDir,
            source = book.source(),
            fileName = "qa-export.epub",
            openDestination = { null },
        )

        assertEquals(EpubExportResult.Failed("the chosen destination could not be opened"), result)
        assertEquals("the chapters stay byte-identical", before, book.inputDigests())
        assertEquals("no temp file survives a failed save", emptyList<String>(), book.cacheEntries())
        assertFalse("no destination file is created", book.savedFile.exists())
    }
}
