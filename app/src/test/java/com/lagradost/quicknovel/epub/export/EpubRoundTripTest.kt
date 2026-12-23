package com.lagradost.quicknovel.epub.export

import me.ag2s.epublib.domain.EpubBook
import me.ag2s.epublib.epub.EpubReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

private val readTitles = listOf("Arrival", "The Long Stair", "What the Clock Knew")

class EpubRoundTripTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val fixture: ExportFixture by lazy { ExportFixture(folder.newFolder("roundtrip")) }

    @Test
    fun readerRecoversTheSpineCount() {
        val book = readBack(exportCompleteBook())

        assertEquals(readTitles.size, book.spine.spineReferences.size)
    }

    @Test
    fun readerRecoversTheChapterTitles() {
        val book = readBack(exportCompleteBook())

        assertEquals(readTitles, book.tableOfContents.tocReferences.map { it.title })
    }

    @Test
    fun readerRecoversTheHrefsInReadingOrder() {
        val book = readBack(exportCompleteBook())

        val hrefs = book.spine.spineReferences.map { it.resource.href }

        assertEquals(
            listOf("OEBPS/chapter0.html", "OEBPS/chapter1.html", "OEBPS/chapter2.html"),
            hrefs,
        )
    }

    @Test
    fun readerRecoversTheChapterText() {
        val book = readBack(exportCompleteBook())

        val texts = book.spine.spineReferences.map {
            it.resource.data.toString(Charsets.UTF_8)
        }

        texts.forEachIndexed { index, text ->
            assertTrue(text, text.contains("<title>${readTitles[index]}</title>"))
            assertTrue(text, text.contains("Text of ${readTitles[index]}"))
        }
    }

    @Test
    fun readerRecoversAPartialExport() {
        fixture.chapter(0, "Arrival")
        fixture.chapter(1, "The Long Stair")
        fixture.chapter(3, "Dust")
        val destination = File(folder.newFolder("partial"), "book.epub")
        val result = exportSelection(
            cacheDir = fixture.cacheDir,
            source = fixture.source(),
            openDestination = { destination.outputStream() },
        )

        val book = readBack(destination)

        assertTrue(result is EpubExportResult.Saved)
        assertEquals(listOf("Arrival", "The Long Stair"), book.tableOfContents.tocReferences.map { it.title })
        assertEquals(2, book.spine.spineReferences.size)
    }

    private fun exportCompleteBook(): File {
        readTitles.forEachIndexed { index, title -> fixture.chapter(index, title) }
        val destination = File(folder.newFolder("saved"), "book.epub")
        val result = exportSelection(
            cacheDir = fixture.cacheDir,
            source = fixture.source(coverFile = fixture.cover()),
            openDestination = { destination.outputStream() },
        )

        assertTrue(result.toString(), result is EpubExportResult.Saved)
        assertEquals(emptyList<String>(), fixture.cacheEntries())
        return destination
    }

    private fun readBack(archiveFile: File): EpubBook =
        archiveFile.inputStream().use { stream -> EpubReader().readEpub(stream) }
}
