package com.lagradost.quicknovel.epub.export

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class EpubExportPreparationTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val fixture: ExportFixture by lazy { ExportFixture(folder.newFolder("prepared")) }

    @Test
    fun preparedArchiveIsValidatedAndLeftInTheCache() {
        fixture.chapter(0, "Arrival")
        fixture.chapter(1, "The Long Stair")

        val prepared = prepare(fixture.source())

        assertTrue(prepared.toString(), prepared is EpubExportPreparation.Ready)
        val ready = prepared as EpubExportPreparation.Ready
        assertTrue("the archive sits in the cache directory", ready.file.parentFile == fixture.cacheDir)
        assertTrue("the archive is a cache temp file", ready.file.name.startsWith("temp"))
        assertTrue(validateEpubArchive(ready.file).isEmpty())
        assertEquals("$FIXTURE_TITLE - $FIXTURE_AUTHOR.epub", ready.fileName)
        assertEquals(2, ready.writtenChapters)
        assertEquals(2, ready.totalChapters)
    }

    @Test
    fun preparationReportsTheKnownChapterCount() {
        fixture.chapter(0, "Arrival")

        val ready = prepare(fixture.source(knownChapterCount = 500)) as EpubExportPreparation.Ready

        assertEquals(1, ready.writtenChapters)
        assertEquals(500, ready.totalChapters)
    }

    @Test
    fun askedForItTheNameCarriesTheLastChapterAndTheSource() {
        fixture.chapter(0, "Arrival")
        fixture.chapter(1, "The Long Stair")

        val ready = prepare(fixture.source(), nameWithChapterAndSource = true) as EpubExportPreparation.Ready

        assertEquals("$FIXTURE_TITLE - 2 - $FIXTURE_API.epub", ready.fileName)
    }

    @Test
    fun theChapterInTheNameCountsFromTheOffset() {
        fixture.chapter(10, "Arrival")
        fixture.chapter(11, "The Long Stair")

        val ready = prepare(
            fixture.source(offset = 10),
            nameWithChapterAndSource = true,
        ) as EpubExportPreparation.Ready

        assertEquals("$FIXTURE_TITLE - 12 - $FIXTURE_API.epub", ready.fileName)
    }

    @Test
    fun theChapterInTheNameIsTheLastOneWrittenBeforeAHole() {
        fixture.chapter(0, "Arrival")
        fixture.chapter(2, "The Long Stair")

        val ready = prepare(fixture.source(), nameWithChapterAndSource = true) as EpubExportPreparation.Ready

        assertEquals(1, ready.writtenChapters)
        assertEquals("$FIXTURE_TITLE - 1 - $FIXTURE_API.epub", ready.fileName)
    }

    @Test
    fun discardedPreparationLeavesNoFileBehind() {
        fixture.chapter(0, "Arrival")
        val ready = prepare(fixture.source()) as EpubExportPreparation.Ready

        discardExport(ready)

        assertTrue(ready.file.exists().not())
        assertEquals(emptyList<String>(), fixture.cacheEntries())
    }

    @Test
    fun preparationWithoutChaptersWritesNothing() {
        val prepared = prepare(fixture.source())

        assertEquals(EpubExportPreparation.NothingToExport, prepared)
        assertEquals(emptyList<String>(), fixture.cacheEntries())
    }

    @Test
    fun preparationFailureNamesTheInvalidArchiveCause() {
        fixture.chapter(0, "Arrival")
        val destination = File(folder.newFolder("invalid"), "book.epub")

        val result = exportSelection(
            cacheDir = fixture.cacheDir,
            source = fixture.source(),
            compile = { _, _, out -> out.write("this is not a zip".toByteArray()) },
            openDestination = { destination.outputStream() },
        )

        assertEquals(EpubExportFailure.ArchiveInvalid, (result as EpubExportResult.Failed).cause)
        assertEquals(emptyList<String>(), fixture.cacheEntries())
    }

    private fun prepare(
        source: EpubExportSource,
        nameWithChapterAndSource: Boolean = false,
    ): EpubExportPreparation =
        runBlocking { prepareExport(fixture.cacheDir, source, nameWithChapterAndSource) }
}
