package com.lagradost.quicknovel.epub.export

import java.io.File

data class EpubExportSource(
    val bookId: Int,
    val apiName: String,
    val title: String,
    val author: String?,
    val synopsis: String?,
    val chaptersDir: File,
    val coverFile: File?,
    val offset: Int,
    val knownChapterCount: Int? = null,
)

data class EpubChapterRef(val index: Int, val title: String, val bodyHtml: String)

sealed interface EpubChapterSelection {
    val chapters: List<EpubChapterRef>

    data class Ready(override val chapters: List<EpubChapterRef>) : EpubChapterSelection

    data class Partial(
        override val chapters: List<EpubChapterRef>,
        val missingIndexes: List<Int>,
        val totalChapters: Int,
    ) : EpubChapterSelection

    data object NoChapters : EpubChapterSelection {
        override val chapters: List<EpubChapterRef> = emptyList()
    }
}
