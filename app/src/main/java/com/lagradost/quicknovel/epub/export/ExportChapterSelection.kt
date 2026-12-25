package com.lagradost.quicknovel.epub.export

import java.io.File
import java.io.IOException

private const val CHAPTER_EXTENSION = "txt"

fun selectExportChapters(source: EpubExportSource): EpubChapterSelection {
    val candidates = chapterFiles(source.chaptersDir, source.offset)
    val lastIndex = candidates.lastOrNull()?.first ?: return EpubChapterSelection.NoChapters

    val chapters = mutableListOf<EpubChapterRef>()
    for ((index, file) in chapterRun(candidates, source.offset)) {
        chapters += readChapter(index, file) ?: break
    }

    if (chapters.isEmpty()) return EpubChapterSelection.NoChapters
    val expectedIndex = source.offset + chapters.size
    if (expectedIndex > lastIndex) return EpubChapterSelection.Ready(chapters)
    return EpubChapterSelection.Partial(
        chapters = chapters,
        missingIndexes = (expectedIndex..lastIndex).toList(),
        totalChapters = lastIndex - source.offset + 1,
    )
}

/** The chapters stored from [offset] up to the first gap, counted without reading them. */
fun contiguousChapterCount(directory: File, offset: Int): Int =
    chapterRun(chapterFiles(directory, offset), offset).size

private fun chapterRun(candidates: List<Pair<Int, File>>, offset: Int): List<Pair<Int, File>> {
    val run = mutableListOf<Pair<Int, File>>()
    var expectedIndex = offset
    for (candidate in candidates) {
        if (candidate.first != expectedIndex) break
        run += candidate
        expectedIndex++
    }
    return run
}

private fun chapterFiles(directory: File, offset: Int): List<Pair<Int, File>> =
    directory.listFiles().orEmpty()
        .mapNotNull { file -> chapterIndex(file)?.takeIf { it >= offset }?.let { it to file } }
        .sortedBy { (index, _) -> index }

private fun chapterIndex(file: File): Int? {
    if (!file.isFile || !file.name.endsWith(".$CHAPTER_EXTENSION")) return null
    val name = file.nameWithoutExtension
    if (name.isEmpty() || name.any { !it.isDigit() }) return null
    if (name.length > 1 && name.startsWith('0')) return null
    return name.toIntOrNull()
}

private fun readChapter(index: Int, file: File): EpubChapterRef? {
    val text = try {
        file.readText()
    } catch (_: IOException) {
        return null
    } catch (_: SecurityException) {
        return null
    }
    val titleEnd = text.indexOf('\n')
    if (titleEnd < 0) return null
    return EpubChapterRef(index, text.substring(0, titleEnd), text.substring(titleEnd + 1))
}
