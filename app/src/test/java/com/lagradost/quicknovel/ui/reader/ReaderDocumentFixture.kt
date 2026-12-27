package com.lagradost.quicknovel.ui.reader

/** One page as the paginator hands it to the reader: chapter, first and last chapter character. */
internal data class PageSpan(val chapter: Int, val startChar: Int, val endChar: Int)

internal fun readerPage(span: PageSpan, innerIndex: Int = 0): ReaderPage = ReaderPage(
    chapter = span.chapter,
    startChar = span.startChar,
    endChar = span.endChar,
    title = null,
    body = null,
    notice = null,
    titleGap = 0,
    innerIndexFor = { innerIndex },
)

internal fun readerDocument(vararg spans: PageSpan): ReaderDocument =
    ReaderDocument(spans.map { readerPage(it) })

/** A page that holds a notice instead of chapter text, as a loading or failed chapter draws it. */
internal fun readerNoticePage(chapter: Int, startChar: Int = 0): ReaderPage = ReaderPage(
    chapter = chapter,
    startChar = startChar,
    endChar = startChar,
    title = null,
    body = null,
    notice = ReaderNotice.Loading("loading"),
    titleGap = 0,
    innerIndexFor = { 0 },
)

internal fun chapterPages(text: String, perPage: Int, chapter: Int = 0): ReaderDocument {
    val spans = (0 until text.length step perPage).map { start ->
        PageSpan(chapter, start, minOf(start + perPage, text.length))
    }
    return ReaderDocument(spans.map { readerPage(it) })
}
