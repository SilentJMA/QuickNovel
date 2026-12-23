package com.lagradost.quicknovel.epub.export

import java.io.File

internal const val FIXTURE_API = "fixture"
internal const val FIXTURE_TITLE = "The Clockwork Garden"
internal const val FIXTURE_AUTHOR = "Ada Verne"
internal const val FIXTURE_SYNOPSIS = "<p>Gardens that keep their own time.</p>"
internal const val FIXTURE_SYNOPSIS_PLAIN = "Gardens that keep their own time."
internal const val FIXTURE_BOOK_ID = 42

internal val coverBytes = byteArrayOf(
    0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0x00, 0x10, 0x4A, 0x46, 0x49, 0x46,
)

internal class ExportFixture(root: File) {
    val bookDir: File = File(root, "chapters").apply { mkdirs() }
    val cacheDir: File = File(root, "cache").apply { mkdirs() }

    fun chapter(index: Int, title: String): File =
        File(bookDir, "$index.txt").apply { writeText("$title\n<p>Text of $title.</p>") }

    fun cover(): File = File(bookDir, "poster.jpg").apply { writeBytes(coverBytes) }

    fun source(
        offset: Int = 0,
        coverFile: File? = null,
        knownChapterCount: Int? = null,
    ): EpubExportSource = EpubExportSource(
        bookId = FIXTURE_BOOK_ID,
        apiName = FIXTURE_API,
        title = FIXTURE_TITLE,
        author = FIXTURE_AUTHOR,
        synopsis = FIXTURE_SYNOPSIS,
        chaptersDir = bookDir,
        coverFile = coverFile,
        offset = offset,
        knownChapterCount = knownChapterCount,
    )

    fun cacheEntries(): List<String> = cacheDir.listFiles().orEmpty().map { it.name }
}
