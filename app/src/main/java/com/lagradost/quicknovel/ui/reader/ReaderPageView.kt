package com.lagradost.quicknovel.ui.reader

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lagradost.quicknovel.R
import kotlin.math.roundToInt

internal object ReaderTags {
    const val PAGE = "reader.page"
    const val TOOLBAR = "reader.toolbar"
    const val SENTENCE = "tts.sentence"
    const val WORD = "tts.word"
    const val SETTINGS_MODE = "reader.settings.mode"
    const val IMAGE_PREVIEW = "reader.image.preview"
    const val DIVIDER = "reader.divider"
}

/** The sentence being spoken and, inside it, the word the engine is on. */
internal data class ReaderSpeech(
    val chapter: Int,
    val sentence: IntRange?,
    val word: IntRange?,
)

internal data class ReaderSearchMark(
    val chapter: Int,
    val start: Int,
    val end: Int,
    val active: Boolean,
)

@Composable
internal fun ReaderPageView(
    page: ReaderPage,
    style: ReaderStyle,
    speech: ReaderSpeech?,
    search: List<ReaderSearchMark>,
    modifier: Modifier = Modifier,
    onTapAction: (() -> Unit)?,
    onNotice: (ReaderNotice) -> Unit,
    onImageTap: ((String) -> Unit)? = null,
) {
    Box(modifier = modifier.clipToBounds().testTag(ReaderTags.PAGE)) {
        if (page.isNotice) {
            ReaderNoticePage(page.notice, style, onTapAction, onNotice)
        } else {
            ReaderTextPage(page, style, speech, search, onTapAction, onImageTap)
        }
    }
}

@Composable
private fun ReaderNoticePage(
    notice: ReaderNotice?,
    style: ReaderStyle,
    onTapAction: (() -> Unit)?,
    onNotice: (ReaderNotice) -> Unit,
) {
    val currentOnTapAction by rememberUpdatedState(onTapAction)
    Box(
        Modifier
            .fillMaxSize()
            .semantics {
                if (currentOnTapAction != null) onClick {
                    currentOnTapAction?.invoke()
                    true
                }
            }
    ) {
        ReaderNoticeView(notice, style, onNotice)
    }
}

@Composable
private fun ReaderTextPage(
    page: ReaderPage,
    style: ReaderStyle,
    speech: ReaderSpeech?,
    search: List<ReaderSearchMark>,
    onTapAction: (() -> Unit)?,
    onImageTap: ((String) -> Unit)?,
) {
    val sentenceColor = Color(style.textColor).copy(alpha = 0.24f)
    val wordColor = Color(style.textColor).copy(alpha = 0.5f)
    val searchColor = Color(style.textColor).copy(alpha = 0.2f)
    val activeSearchColor = Color(style.textColor).copy(alpha = 0.42f)

    val onThisChapter = speech?.takeIf { it.chapter == page.chapter }
    val sentenceBounds = onThisChapter?.sentence?.let { page.selectionBounds(it.first, it.last + 1) }
    val wordBounds = onThisChapter?.word?.let { page.selectionBounds(it.first, it.last + 1) }
    val marks = search.filter { it.chapter == page.chapter }
    val pageText = page.body?.text?.toString().orEmpty()
    val currentOnTapAction by rememberUpdatedState(onTapAction)
    val currentOnImageTap by rememberUpdatedState(onImageTap)

    Box(
        Modifier
            .fillMaxWidth()
            .pointerInput(page.identity) {
                if (currentOnImageTap == null) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    val up = waitForUpOrCancellation() ?: return@awaitEachGesture
                    val image = page.imageAt(up.position.x, up.position.y)
                        ?: return@awaitEachGesture
                    // Only the tap on a picture is taken: every other tap stays the reader's, so
                    // page turns and the chrome keep working on bare text.
                    up.consume()
                    currentOnImageTap?.invoke(image.source)
                }
            }
            .semantics(mergeDescendants = true) {
                text = AnnotatedString(pageText)
                if (currentOnTapAction != null) onClick {
                    currentOnTapAction?.invoke()
                    true
                }
            }
    ) {
        Canvas(Modifier.fillMaxWidth().pageSize(page)) {
            for (mark in marks) {
                page.selectionPath(mark.start, mark.end)?.let { path ->
                    drawPath(
                        path.asComposePath(),
                        if (mark.active) activeSearchColor else searchColor
                    )
                }
            }
            onThisChapter?.sentence?.let { range ->
                page.selectionPath(range.first, range.last + 1)?.let { path ->
                    drawPath(path.asComposePath(), sentenceColor)
                }
            }
            onThisChapter?.word?.let { range ->
                page.selectionPath(range.first, range.last + 1)?.let { path ->
                    drawPath(path.asComposePath(), wordColor)
                }
            }
            drawIntoCanvas { canvas ->
                page.title?.draw(canvas.nativeCanvas)
                page.body?.let { body ->
                    canvas.nativeCanvas.save()
                    canvas.nativeCanvas.translate(0f, page.titleHeight.toFloat())
                    body.draw(canvas.nativeCanvas)
                    canvas.nativeCanvas.restore()
                }
            }
        }
        sentenceBounds?.let { bounds ->
            Box(
                Modifier
                    .testTag(ReaderTags.SENTENCE)
                    .offset { IntOffset(bounds.left.roundToInt(), bounds.top.roundToInt()) }
                    .size(1.dp)
            )
        }
        wordBounds?.let { bounds ->
            Box(
                Modifier
                    .testTag(ReaderTags.WORD)
                    .offset { IntOffset(bounds.left.roundToInt(), bounds.top.roundToInt()) }
                    .size(1.dp)
            )
        }
    }
}

/** Lays the page out at the size its measured content needs, so no line is clipped. */
private fun Modifier.pageSize(page: ReaderPage): Modifier = layout { measurable, constraints ->
    val wanted = page.lines.lastOrNull()?.bottom ?: page.titleHeight
    val height = wanted.coerceIn(constraints.minHeight, constraints.maxHeight)
    val placeable = measurable.measure(
        constraints.copy(minHeight = height, maxHeight = height)
    )
    layout(placeable.width, height) {
        placeable.place(0, 0)
    }
}

@Composable
private fun ReaderNoticeView(
    notice: ReaderNotice?,
    style: ReaderStyle,
    onNotice: (ReaderNotice) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        when (notice) {
            is ReaderNotice.Loading -> {
                CircularProgressIndicator(
                    color = Color(style.textColor),
                    modifier = Modifier.size(36.dp),
                )
                Text(
                    text = notice.message,
                    color = Color(style.textColor),
                    fontSize = style.textSizePx.sp,
                )
            }

            is ReaderNotice.Failed -> {
                Text(
                    text = notice.message,
                    color = Color(style.textColor),
                    fontSize = style.textSizePx.sp,
                )
                if (notice.retryable) {
                    Button(onClick = { onNotice(notice) }) {
                        Text(text = stringResource(R.string.reload_chapter))
                    }
                }
            }

            is ReaderNotice.ChapterLink -> {
                Button(onClick = { onNotice(notice) }) {
                    Text(text = notice.message)
                }
            }

            null -> Text(text = "", color = Color(style.textColor), fontSize = style.textSizePx.sp)
        }
    }
}
