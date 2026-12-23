package com.lagradost.quicknovel.exportqa

import com.lagradost.quicknovel.epub.export.EpubExportResult
import com.lagradost.quicknovel.epub.export.validateEpubArchive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class InvalidArchiveValidatorTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun anExportedBookHasNoViolationBeforeItIsDamaged() {
        assertEquals(emptyList<String>(), validateEpubArchive(exportedBook("control")))
    }

    @Test
    fun mimetypeWrittenLastIsReportedByItsPosition() {
        val saved = exportedBook("mimetype-last")
        val damaged = File(folder.newFolder("damaged-last"), "mimetype-last.epub")

        writeArchiveEntries(
            damaged,
            readArchiveEntries(saved).let { entries ->
                entries.filterNot { it.name == "mimetype" } + entries.filter { it.name == "mimetype" }
            },
        )

        assertEquals(
            listOf("the first entry is 'META-INF/container.xml', not 'mimetype'"),
            validateEpubArchive(damaged),
        )
    }

    @Test
    fun deflatedMimetypeIsReportedAsCompressed() {
        val saved = exportedBook("mimetype-deflated")
        val damaged = File(folder.newFolder("damaged-deflated"), "mimetype-deflated.epub")

        writeArchiveEntries(
            damaged,
            readArchiveEntries(saved).map { entry ->
                if (entry.name == "mimetype") ArchiveEntry(entry.name, false, entry.bytes) else entry
            },
        )

        assertEquals(listOf("the 'mimetype' entry is compressed"), validateEpubArchive(damaged))
    }

    @Test
    fun packageDocumentWithoutALanguageIsReported() {
        val saved = exportedBook("missing-language")
        val damaged = File(folder.newFolder("damaged-language"), "missing-language.epub")
        val packagePath = EpubArchive(saved).use { it.packagePath() }

        writeArchiveEntries(
            damaged,
            readArchiveEntries(saved).map { entry ->
                if (entry.name != packagePath) {
                    entry
                } else {
                    val withoutLanguage = entry.bytes.toString(Charsets.UTF_8)
                        .replace(Regex("<dc:language>[^<]*</dc:language>"), "")
                    ArchiveEntry(entry.name, entry.stored, withoutLanguage.toByteArray(Charsets.UTF_8))
                }
            },
        )

        assertEquals(listOf("the package document declares no dc:language"), validateEpubArchive(damaged))
    }

    @Test
    fun aZipThatIsNotAnEpubIsReportedAsUnreadable() {
        val notAnArchive = File(folder.newFolder("not-a-zip"), "book.epub").apply {
            writeBytes("this is not a zip container".toByteArray(Charsets.UTF_8))
        }

        assertEquals(listOf("the archive is not a readable zip container"), validateEpubArchive(notAnArchive))
    }

    private fun exportedBook(caseName: String): File {
        val book = BookOnDisk(folder.newFolder(caseName))
        book.chapter(0, "Arrival")
        book.chapter(1, "The Long Stair")
        book.chapter(2, "What the Clock Knew")
        val result = book.export(book.source(cover = book.cover()))

        assertTrue("the control export saves: $result", result is EpubExportResult.Saved)
        return book.savedFile
    }
}
