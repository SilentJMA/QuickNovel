package com.lagradost.quicknovel.ui.reader

import android.content.Context
import android.graphics.Path
import android.graphics.RectF
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import com.lagradost.quicknovel.ChapterLoadSpanned
import com.lagradost.quicknovel.ChapterOverscrollSpanned
import com.lagradost.quicknovel.ChapterStartSpanned
import com.lagradost.quicknovel.FailedSpanned
import com.lagradost.quicknovel.LoadingSpanned
import com.lagradost.quicknovel.SpanDisplay
import com.lagradost.quicknovel.TextSpan
import com.lagradost.quicknovel.ui.ScrollIndex
import com.lagradost.quicknovel.ui.TextVisualLine
import io.noties.markwon.image.AsyncDrawableSpan

/** A single visual line of a page, in chapter character offsets and page pixels. */
internal data class ReaderLine(
    val chapter: Int,
    val innerIndex: Int,
    val startChar: Int,
    val endChar: Int,
    val top: Int,
    val bottom: Int,
)

internal sealed interface ReaderNotice {
    data class Loading(val message: String) : ReaderNotice
    data class Failed(val message: String, val chapter: Int, val retryable: Boolean) : ReaderNotice
    data class ChapterLink(val message: String, val chapter: Int) : ReaderNotice
}

/**
 * A picture a page draws: the box it occupies in page pixels, and [source], the image name the
 * book loads it from again. The box comes from the layout the page draws, so it names the pixels
 * the picture actually covers and not the line it sits on.
 */
internal data class ReaderImage(
    val source: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
)

/** The picture whose box holds the point [x], [y] in page pixels, or null on bare text. */
internal fun imageHit(images: List<ReaderImage>, x: Float, y: Float): ReaderImage? =
    images.firstOrNull { x >= it.left && x <= it.right && y >= it.top && y <= it.bottom }

internal class ReaderPage(
    val chapter: Int,
    val startChar: Int,
    val endChar: Int,
    val title: StaticLayout?,
    val body: StaticLayout?,
    val notice: ReaderNotice?,
    private val titleGap: Int,
    private val innerIndexFor: (Int) -> Int,
    val images: List<ReaderImage> = emptyList(),
) {
    val isNotice: Boolean get() = body == null && title == null

    val titleHeight: Int get() = title?.let { it.height + titleGap } ?: 0

    /** The height the page draws into, which is what decides whether a window fills the screen. */
    val heightPx: Int get() = lines.lastOrNull()?.bottom ?: titleHeight

    val innerIndex: Int get() = innerIndexFor(startChar)

    val identity: Long get() = chapter.toLong() * 1_000_000L + startChar

    val lines: List<ReaderLine> by lazy {
        val layout = body ?: return@lazy emptyList()
        val titleOffset = titleHeight
        (0 until layout.lineCount).map { line ->
            val lineStart = startChar + layout.getLineStart(line)
            ReaderLine(
                chapter = chapter,
                innerIndex = innerIndexFor(lineStart),
                startChar = lineStart,
                endChar = startChar + layout.getLineEnd(line),
                top = titleOffset + layout.getLineTop(line),
                bottom = titleOffset + layout.getLineBottom(line),
            )
        }
    }

    /** The first line the reader can see whole, used to persist the position. */
    fun firstLine(): TextVisualLine {
        val line = lines.firstOrNull()
        return TextVisualLine(
            startChar = line?.startChar ?: startChar,
            endChar = line?.endChar ?: (startChar + 1),
            index = chapter,
            innerIndex = line?.innerIndex ?: innerIndex,
            top = line?.top ?: 0,
            bottom = line?.bottom ?: 0,
        )
    }

    fun lastLine(): TextVisualLine {
        val line = lines.lastOrNull()
        return TextVisualLine(
            startChar = line?.startChar ?: startChar,
            endChar = line?.endChar ?: (startChar + 1),
            index = chapter,
            innerIndex = line?.innerIndex ?: innerIndex,
            top = line?.top ?: 0,
            bottom = line?.bottom ?: 0,
        )
    }

    fun scrollIndex(): ScrollIndex = ScrollIndex(chapter, innerIndex, startChar)

    /** Chapter characters [from] until [until] as page-local text offsets, or null when off page. */
    private fun localRange(from: Int, until: Int): IntRange? {
        val layout = body ?: return null
        val start = maxOf(from, startChar) - startChar
        val end = minOf(until, startChar + layout.text.length) - startChar
        if (start >= end || start < 0 || end <= 0) return null
        return start until end
    }

    /** The highlighted area of [from] until [until] in page coordinates. */
    fun selectionPath(from: Int, until: Int): Path? {
        val layout = body ?: return null
        val range = localRange(from, until) ?: return null
        val path = Path()
        layout.getSelectionPath(range.first, range.last + 1, path)
        if (path.isEmpty) return null
        path.offset(0f, titleHeight.toFloat())
        return path
    }

    fun selectionBounds(from: Int, until: Int): RectF? {
        val path = selectionPath(from, until) ?: return null
        val bounds = RectF()
        path.computeBounds(bounds, true)
        return bounds
    }

    /** The picture under the page point [x], [y], or null where the page draws text. */
    fun imageAt(x: Float, y: Float): ReaderImage? = imageHit(images, x, y)

}

internal class ReaderDocument(
    val pages: List<ReaderPage>,
) {
    val isEmpty: Boolean get() = pages.isEmpty()

    fun indexOfPage(chapter: Int, char: Int): Int? {
        val containing = pages.indexOfLast { it.chapter == chapter && it.startChar <= char }
        if (containing >= 0) return containing
        val sameChapter = pages.indexOfFirst { it.chapter == chapter }
        if (sameChapter >= 0) return sameChapter
        return null
    }

    fun indexOfPage(scroll: ScrollIndex?): Int {
        scroll?.let { indexOfPage(it.index, it.char) }?.let { return it }
        return 0
    }

    /**
     * The page index this document must show so the reader keeps the page it was reading, given
     * the index [current] the pager held for the document it replaced.
     *
     * Rebuilding the window re-paginates every chapter in it, so a stored index stops naming the
     * page being read as soon as a chapter leaves the front of the window. [anchor] names the page
     * by chapter and character and survives that rebuild; an anchor this window does not hold, and
     * no anchor at all, leave the pager where it is.
     */
    fun pageForAnchor(anchor: ScrollIndex?, current: Int): Int {
        val page = anchor?.let { indexOfPage(it.index, it.char) } ?: current
        return page.coerceIn(0, maxOf(pages.lastIndex, 0))
    }

    /**
     * Whether the reader must ask for more chapters: the window ends on screen and does not fill
     * it, so neither swiping nor tapping has anywhere to go. A window that already covers the
     * screen keeps its chapters, however many pages that takes.
     */
    fun needsMoreChapters(lastVisible: Int, viewportHeightPx: Int): Boolean =
        contentFitsScreen(
            lastVisible = lastVisible,
            lastIndex = pages.lastIndex,
            contentHeightPx = pages.sumOf { it.heightPx },
            viewportHeightPx = viewportHeightPx,
        )

    companion object {
        val Empty = ReaderDocument(emptyList())
    }
}

/** A page as the visual lines of its chapter it holds; [endLine] is exclusive. */
internal data class ReaderLinePage(val firstLine: Int, val endLine: Int)

/**
 * Whether a window that ends on screen draws less content than one screen holds, so reading on
 * needs more chapters rather than another swipe or tap. A window with no pages or whose end is
 * still below the screen needs nothing.
 */
internal fun contentFitsScreen(
    lastVisible: Int,
    lastIndex: Int,
    contentHeightPx: Int,
    viewportHeightPx: Int,
): Boolean = lastIndex >= 0 && lastVisible >= lastIndex && contentHeightPx < viewportHeightPx

/** Screen room the text has to stay out of, such as the display cutout, in pixels. */
internal data class ReaderInsets(
    val left: Int = 0,
    val top: Int = 0,
    val right: Int = 0,
    val bottom: Int = 0,
)

/** The area a page is measured for: the container without the reader padding and [insets]. */
internal data class ReaderViewport(val widthPx: Int, val heightPx: Int)

internal fun readerViewport(
    widthPx: Int,
    heightPx: Int,
    horizontalPaddingPx: Int,
    verticalPaddingPx: Int,
    insets: ReaderInsets,
): ReaderViewport = ReaderViewport(
    widthPx = (widthPx - 2 * horizontalPaddingPx - insets.left - insets.right).coerceAtLeast(1),
    heightPx = (heightPx - 2 * verticalPaddingPx - insets.top - insets.bottom).coerceAtLeast(1),
)

/**
 * Groups [lineCount] visual lines into pages no taller than [heightPx], measuring each line
 * through [lineHeight]. [titleHeightPx] is the room the chapter title takes on the first page.
 * A page always takes at least one line, so a line taller than the page still lands on one.
 */
internal fun splitPageLines(
    lineCount: Int,
    heightPx: Int,
    titleHeightPx: Int,
    lineHeight: (Int) -> Int,
): List<ReaderLinePage> {
    val pages = ArrayList<ReaderLinePage>()
    var line = 0
    while (line < lineCount) {
        var used = if (pages.isEmpty()) titleHeightPx else 0
        var end = line
        while (end < lineCount) {
            val next = lineHeight(end)
            if (end > line && used + next > heightPx) break
            used += next
            end++
        }
        pages.add(ReaderLinePage(firstLine = line, endLine = end))
        line = end
    }
    return pages
}

/** Turns the view model's span stream into pages measured for one screen size and text style. */
internal object ReaderPaginator {
    private const val TITLE_SIZE_FACTOR = 1.15f

    fun paginate(
        items: List<SpanDisplay>,
        style: ReaderStyle,
        widthPx: Int,
        heightPx: Int,
        context: Context,
    ): ReaderDocument {
        if (widthPx <= 0 || heightPx <= 0) return ReaderDocument.Empty

        val paint = style.textPaint()
        val titlePaint = TextPaint(paint).apply {
            isFakeBoldText = true
            textSize = style.textSizePx * TITLE_SIZE_FACTOR
        }
        val pages = ArrayList<ReaderPage>()

        var title: String? = null
        var spans = ArrayList<TextSpan>()
        var chapter = -1

        fun flushChapter() {
            if (chapter < 0) return
            pages.addAll(
                chapterPages(
                    chapter = chapter,
                    title = title,
                    spans = spans,
                    paint = paint,
                    titlePaint = titlePaint,
                    widthPx = widthPx,
                    heightPx = heightPx,
                    bionicReading = style.bionicReading,
                    lineSpacingPx = style.lineSpacingPx,
                )
            )
            spans = ArrayList()
            title = null
        }

        for (item in items) {
            when (item) {
                is ChapterStartSpanned -> {
                    flushChapter()
                    chapter = item.index
                    title = item.name.asStringNull(context)
                }

                is TextSpan -> {
                    if (item.index != chapter) {
                        flushChapter()
                        chapter = item.index
                    }
                    spans.add(item)
                }

                is LoadingSpanned -> {
                    flushChapter()
                    pages.dropTitlePlaceholder(item.index)
                    pages.add(noticePage(item.index, ReaderNotice.Loading(item.text.asString(context))))
                }

                is FailedSpanned -> {
                    flushChapter()
                    pages.dropTitlePlaceholder(item.index)
                    pages.add(
                        noticePage(
                            item.index,
                            ReaderNotice.Failed(
                                message = item.reason.asString(context),
                                chapter = item.index,
                                retryable = item.cause != null,
                            )
                        )
                    )
                }

                is ChapterLoadSpanned -> {
                    flushChapter()
                    pages.add(
                        noticePage(
                            item.loadIndex,
                            ReaderNotice.ChapterLink(item.name.asString(context), item.loadIndex)
                        )
                    )
                }

                is ChapterOverscrollSpanned -> flushChapter()
            }
        }
        flushChapter()

        return if (pages.isEmpty()) ReaderDocument.Empty else ReaderDocument(pages)
    }

    private fun chapterPages(
        chapter: Int,
        title: String?,
        spans: List<TextSpan>,
        paint: TextPaint,
        titlePaint: TextPaint,
        widthPx: Int,
        heightPx: Int,
        bionicReading: Boolean,
        lineSpacingPx: Float,
    ): List<ReaderPage> {
        val innerIndexOf: (Int) -> Int = { char ->
            spans.lastOrNull { it.start <= char }?.innerIndex ?: 0
        }

        if (spans.isEmpty()) {
            val titleLayout = title?.let { buildLayout(it, titlePaint, widthPx, lineSpacingPx) } ?: return emptyList()
            return listOf(
                ReaderPage(
                    chapter = chapter,
                    startChar = 0,
                    endChar = 0,
                    title = titleLayout,
                    body = null,
                    notice = null,
                    titleGap = paint.textSize.toInt(),
                    innerIndexFor = innerIndexOf,
                )
            )
        }

        val text = chapterText(spans, bionicReading)
        val layout = buildLayout(text, paint, widthPx, lineSpacingPx)
        val titleLayout = title?.let { buildLayout(it, titlePaint, widthPx, lineSpacingPx) }

        val titleSpace = titleLayout?.let { it.height + paint.textSize.toInt() } ?: 0
        return splitPageLines(
            lineCount = layout.lineCount,
            heightPx = heightPx,
            titleHeightPx = titleSpace,
            lineHeight = { line -> layout.getLineBottom(line) - layout.getLineTop(line) },
        ).mapIndexed { index, page ->
            val startChar = layout.getLineStart(page.firstLine)
            val endChar = layout.getLineEnd(page.endLine - 1)
            val pageText = text.subSequence(startChar, endChar)
            val body = buildLayout(pageText, paint, widthPx, lineSpacingPx)
            ReaderPage(
                chapter = chapter,
                startChar = startChar,
                endChar = endChar,
                title = if (index == 0) titleLayout else null,
                body = body,
                notice = null,
                titleGap = paint.textSize.toInt(),
                innerIndexFor = innerIndexOf,
                images = imageBoxes(body, pageText, if (index == 0) titleSpace else 0),
            )
        }
    }

    private fun noticePage(chapter: Int, notice: ReaderNotice): ReaderPage = ReaderPage(
        chapter = chapter,
        startChar = 0,
        endChar = 0,
        title = null,
        body = null,
        notice = notice,
        titleGap = 0,
        innerIndexFor = { 0 },
    )

    private fun chapterText(spans: List<TextSpan>, bionicReading: Boolean): SpannableStringBuilder {
        val builder = SpannableStringBuilder()
        var cursor = 0
        for (span in spans) {
            if (span.start < cursor) continue
            if (span.start > cursor) {
                builder.append("\n".repeat(span.start - cursor))
            }
            builder.append(if (bionicReading) span.bionicText else span.text)
            cursor = span.end
        }
        return builder
    }

    fun buildLayout(
        text: CharSequence,
        paint: TextPaint,
        widthPx: Int,
        lineSpacingPx: Float,
    ): StaticLayout = StaticLayout.Builder
        .obtain(text, 0, text.length, paint, maxOf(widthPx, 1))
        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
        .setLineSpacing(lineSpacingPx, 1f)
        .setIncludePad(false)
        .setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE)
        .setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE)
        .build()

    /**
     * The pictures [layout] draws onto a page that starts [titleHeightPx] below the page top, as
     * the box each one covers. An image span names its own rectangle, so the box is the picture
     * rather than the line it sits on and a tap beside it keeps its usual meaning.
     */
    private fun imageBoxes(
        layout: StaticLayout,
        text: CharSequence,
        titleHeightPx: Int,
    ): List<ReaderImage> {
        val spanned = text as? Spanned ?: return emptyList()
        val path = Path()
        val bounds = RectF()
        return spanned.getSpans(0, spanned.length, AsyncDrawableSpan::class.java).mapNotNull { span ->
            val start = spanned.getSpanStart(span)
            val end = spanned.getSpanEnd(span)
            if (start < 0 || end <= start) return@mapNotNull null
            path.reset()
            layout.getSelectionPath(start, end, path)
            if (path.isEmpty) return@mapNotNull null
            path.computeBounds(bounds, true)
            ReaderImage(
                source = span.drawable.destination,
                left = bounds.left,
                top = bounds.top + titleHeightPx,
                right = bounds.right,
                bottom = bounds.bottom + titleHeightPx,
            )
        }
    }
}

/**
 * Removes the title-only page a chapter shows before its text arrives, so the notice that takes
 * its place does not stack on top of it: both name the same chapter and first character, and the
 * reader would draw two pages under one key.
 */
internal fun MutableList<ReaderPage>.dropTitlePlaceholder(chapter: Int) {
    val last = lastOrNull() ?: return
    if (last.chapter == chapter && last.startChar == 0 && last.body == null && last.notice == null) {
        removeAt(lastIndex)
    }
}
