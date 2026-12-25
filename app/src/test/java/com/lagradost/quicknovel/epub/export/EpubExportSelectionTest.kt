package com.lagradost.quicknovel.epub.export

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class EpubExportSelectionTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun completeBookIsReadyInAscendingOrder() {
        val directory = chaptersFolder()
        for (index in 0..4) {
            writeChapter(directory, index)
        }

        val selection = selectExportChapters(source(directory))

        val ready = selection as EpubChapterSelection.Ready
        assertEquals(listOf(0, 1, 2, 3, 4), ready.chapters.map { it.index })
        assertEquals(List(5) { "Chapter $it" }, ready.chapters.map { it.title })
        assertEquals("<p>Body 0</p>", ready.chapters.first().bodyHtml)
    }

    @Test
    fun leadingZeroAndForeignNamesAreIgnored() {
        val directory = chaptersFolder()
        writeChapter(directory, 0)
        writeChapter(directory, 1)
        File(directory, "01.txt").writeText("Duplicate index\n<p>Body</p>")
        File(directory, "notes.txt").writeText("Not a chapter\n<p>Body</p>")
        File(directory, "pdf_chapter_0_3.txt").writeText("Pdf chapter\n<p>Body</p>")

        val selection = selectExportChapters(source(directory)) as EpubChapterSelection.Ready

        assertEquals(listOf("Chapter 0", "Chapter 1"), selection.chapters.map { it.title })
    }

    @Test
    fun holeEndsTheRunAndIsReported() {
        val directory = chaptersFolder()
        for (index in listOf(0, 1, 2, 5)) {
            writeChapter(directory, index)
        }

        val selection = selectExportChapters(source(directory)) as EpubChapterSelection.Partial

        assertEquals(listOf(0, 1, 2), selection.chapters.map { it.index })
        assertEquals(listOf(3, 4, 5), selection.missingIndexes)
        assertEquals(6, selection.totalChapters)
    }

    @Test
    fun offsetStartsTheRunAndSkipsEverythingBelowIt() {
        val directory = chaptersFolder()
        for (index in 0..9) {
            writeChapter(directory, index)
        }

        val selection = selectExportChapters(source(directory, offset = 5)) as EpubChapterSelection.Ready

        assertEquals((5..9).toList(), selection.chapters.map { it.index })
    }

    @Test
    fun offsetCountsTheTailFromTheOffset() {
        val directory = chaptersFolder()
        for (index in listOf(5, 6, 8)) {
            writeChapter(directory, index)
        }

        val selection = selectExportChapters(source(directory, offset = 5)) as EpubChapterSelection.Partial

        assertEquals(listOf(5, 6), selection.chapters.map { it.index })
        assertEquals(listOf(7, 8), selection.missingIndexes)
        assertEquals(4, selection.totalChapters)
    }

    @Test
    fun chaptersBelowTheOffsetOnlyYieldNoChapters() {
        val directory = chaptersFolder()
        for (index in 0..3) {
            writeChapter(directory, index)
        }

        assertTrue(selectExportChapters(source(directory, offset = 10)) is EpubChapterSelection.NoChapters)
    }

    @Test
    fun absentDirectoryYieldsNoChapters() {
        assertTrue(selectExportChapters(source(File(folder.root, "absent"))) is EpubChapterSelection.NoChapters)
    }

    @Test
    fun chapterWithoutTitleLineEndsTheRunAndIsUntouched() {
        val directory = chaptersFolder()
        writeChapter(directory, 0)
        writeChapter(directory, 1)
        val broken = File(directory, "2.txt").apply { writeText("<p>No title line</p>") }
        writeChapter(directory, 3)
        val bytesBefore = broken.readBytes()

        val selection = selectExportChapters(source(directory)) as EpubChapterSelection.Partial

        assertEquals(listOf(0, 1), selection.chapters.map { it.index })
        assertEquals(listOf(2, 3), selection.missingIndexes)
        assertTrue(broken.exists())
        assertArrayEquals(bytesBefore, broken.readBytes())
    }

    @Test
    fun unreadableChapterEndsTheRunAndIsUntouched() {
        val directory = chaptersFolder()
        writeChapter(directory, 0)
        writeChapter(directory, 1)
        val unreadable = writeChapter(directory, 2)
        writeChapter(directory, 3)
        assumeTrue(unreadable.setReadable(false))
        assumeTrue(!unreadable.canRead())
        try {
            val selection = selectExportChapters(source(directory)) as EpubChapterSelection.Partial

            assertEquals(listOf(0, 1), selection.chapters.map { it.index })
            assertEquals(listOf(2, 3), selection.missingIndexes)
            assertTrue(unreadable.exists())
        } finally {
            unreadable.setReadable(true)
        }
    }

    @Test
    fun directoryNamedLikeAChapterIsAHole() {
        val directory = chaptersFolder()
        writeChapter(directory, 0)
        assertTrue(File(directory, "1.txt").mkdirs())
        writeChapter(directory, 2)

        val selection = selectExportChapters(source(directory)) as EpubChapterSelection.Partial

        assertEquals(listOf(0), selection.chapters.map { it.index })
        assertEquals(listOf(1, 2), selection.missingIndexes)
        assertEquals(3, selection.totalChapters)
    }

    @Test
    fun titleLineAloneStillYieldsTheChapter() {
        val directory = chaptersFolder()
        File(directory, "0.txt").writeText("Chapter 0\n")

        val selection = selectExportChapters(source(directory)) as EpubChapterSelection.Ready

        assertEquals("Chapter 0", selection.chapters.single().title)
        assertEquals("", selection.chapters.single().bodyHtml)
    }

    @Test
    fun theContiguousCountStopsAtTheFirstHole() {
        val directory = chaptersFolder()
        for (index in listOf(0, 1, 2, 5)) {
            writeChapter(directory, index)
        }
        assertTrue(File(directory, "3.txt").mkdirs())

        assertEquals(3, contiguousChapterCount(directory, 0))
        assertEquals(1, contiguousChapterCount(directory, 5))
        assertEquals(0, contiguousChapterCount(directory, 9))
        assertEquals(0, contiguousChapterCount(File(folder.root, "absent"), 0))
    }

    @Test
    fun theContiguousCountDoesNotReadTheChapters() {
        val directory = chaptersFolder()
        writeChapter(directory, 0)
        writeChapter(directory, 1)
        File(directory, "2.txt").writeText("No title line")

        assertEquals(3, contiguousChapterCount(directory, 0))
        assertEquals(2, (selectExportChapters(source(directory)) as EpubChapterSelection.Partial).chapters.size)
    }

    private fun chaptersFolder(): File = folder.newFolder("chapters")

    private fun writeChapter(
        directory: File,
        index: Int,
        title: String = "Chapter $index",
        body: String = "<p>Body $index</p>",
    ): File = File(directory, "$index.txt").apply { writeText("$title\n$body") }

    private fun source(directory: File, offset: Int = 0): EpubExportSource = EpubExportSource(
        bookId = 7,
        apiName = "TestApi",
        title = "Book",
        author = "Author",
        synopsis = "<p>Synopsis</p>",
        chaptersDir = directory,
        coverFile = null,
        offset = offset,
    )
}
