package com.lagradost.quicknovel.ui.reader

import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.flow.Flow

@Composable
internal fun ReaderScroll(
    document: ReaderDocument,
    style: ReaderStyle,
    speech: ReaderSpeech?,
    search: List<ReaderSearchMark>,
    place: ReaderPlace,
    lockScroll: Boolean,
    pageTurns: Flow<Int>,
    insets: ReaderInsets,
    modifier: Modifier = Modifier,
    onPosition: (page: ReaderPage, index: Int, count: Int) -> Unit,
    onEndReached: () -> Unit,
    onSeekApplied: () -> Unit,
    onTapText: () -> Unit,
    onNotice: (ReaderNotice) -> Unit,
    onImageTap: (String) -> Unit,
) {
    val pageCount = document.pages.size
    if (pageCount == 0) return

    val currentDocument by rememberUpdatedState(document)
    val density = LocalDensity.current
    val start = with(density) { (style.horizontalPaddingPx + insets.left).toDp() }
    val top = with(density) { (style.verticalPaddingPx + insets.top).toDp() }
    val end = with(density) { (style.horizontalPaddingPx + insets.right).toDp() }
    val bottom = with(density) { (style.verticalPaddingPx + insets.bottom).toDp() }
    val initialPage = place.anchor?.let { document.indexOfPage(it) }?.coerceIn(0, pageCount - 1) ?: 0
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialPage)
    val lockScrollNow by rememberUpdatedState(lockScroll)
    val onTapNow by rememberUpdatedState(onTapText)
    val endReached by rememberUpdatedState(onEndReached)
    val report: (Int, Boolean) -> Unit = { index, canScroll ->
        currentDocument.pages.getOrNull(index)?.let { shown ->
            onPosition(shown, index, currentDocument.pages.size)
            val measured = listState.layoutInfo.visibleItemsInfo.isNotEmpty()
            if (scrollRequestsMore(measured, canScroll)) endReached()
        }
    }

    LaunchedEffect(document, place.anchor?.index, place.anchor?.char, place.seek?.index, place.seek?.char) {
        val target = place.pageFor(document, listState.firstVisibleItemIndex)
        if (listState.firstVisibleItemIndex != target) {
            listState.scrollToItem(target)
        }
        report(listState.firstVisibleItemIndex, listState.canScrollForward)
        if (place.carriesSeek(document)) onSeekApplied()
    }

    val spokenChar = speech?.sentence?.first
    val spokenChapter = speech?.chapter
    LaunchedEffect(document, spokenChapter, spokenChar) {
        if (spokenChar == null || spokenChapter == null) return@LaunchedEffect
        val target = document.indexOfPage(spokenChapter, spokenChar) ?: return@LaunchedEffect
        listState.animateScrollToItem(target)
    }

    LaunchedEffect(pageTurns, listState, document) {
        pageTurns.collect { delta ->
            if (delta == 0 || lockScrollNow) return@collect
            val viewport = listState.layoutInfo.viewportSize.height.toFloat()
            if (viewport > 0f) listState.animateScrollBy(delta * viewport)
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow {
            Triple(
                listState.firstVisibleItemIndex,
                listState.isScrollInProgress,
                listState.canScrollForward,
            )
        }.collect { (index, scrolling, canScroll) ->
            if (scrolling) return@collect
            report(index, canScroll)
        }
    }

    Box(
        modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { onTapNow() }
            }
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = start, top = top, end = end, bottom = bottom),
            userScrollEnabled = !lockScroll,
        ) {
            items(document.pages, key = { it.identity }) { page ->
                ReaderPageView(
                    page = page,
                    style = style,
                    speech = speech,
                    search = search,
                    onTapAction = onTapText,
                    onNotice = onNotice,
                    onImageTap = onImageTap,
                )
            }
        }
    }
}
