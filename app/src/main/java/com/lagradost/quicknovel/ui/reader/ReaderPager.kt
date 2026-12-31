package com.lagradost.quicknovel.ui.reader

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Composable
internal fun ReaderPager(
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
    val endReached by rememberUpdatedState(onEndReached)
    val report: (Int) -> Unit = { page ->
        currentDocument.pages.getOrNull(page)?.let { shown ->
            onPosition(shown, page, currentDocument.pages.size)
            if (currentDocument.endedAt(page)) endReached()
        }
    }
    val initialPage = place.anchor?.let { document.indexOfPage(it) }?.coerceIn(0, pageCount - 1) ?: 0
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { pageCount })
    val density = LocalDensity.current
    val horizontal = with(density) { style.horizontalPaddingPx.toDp() }
    val start = with(density) { (style.horizontalPaddingPx + insets.left).toDp() }
    val top = with(density) { (style.verticalPaddingPx + insets.top).toDp() }
    val end = with(density) { (style.horizontalPaddingPx + insets.right).toDp() }
    val bottom = with(density) { (style.verticalPaddingPx + insets.bottom).toDp() }
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val scope = rememberCoroutineScope()

    LaunchedEffect(document, place.anchor?.index, place.anchor?.char, place.seek?.index, place.seek?.char) {
        val target = place.pageFor(document, pagerState.currentPage)
        if (pagerState.currentPage != target) {
            pagerState.scrollToPage(target)
        }
        report(pagerState.currentPage)
        if (place.carriesSeek(document)) onSeekApplied()
    }

    val spokenChar = speech?.sentence?.first
    val spokenChapter = speech?.chapter
    LaunchedEffect(document, spokenChapter, spokenChar) {
        if (spokenChar == null || spokenChapter == null) return@LaunchedEffect
        val target = document.indexOfPage(spokenChapter, spokenChar)
        if (target != null && target != pagerState.currentPage) {
            pagerState.animateScrollToPage(target)
        }
    }

    LaunchedEffect(pageTurns, pagerState, pageCount) {
        pageTurns.collect { delta ->
            if (pagerState.isScrollInProgress) return@collect
            val target = (pagerState.currentPage + delta).coerceIn(0, pageCount - 1)
            if (target != pagerState.currentPage) pagerState.animateScrollToPage(target)
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage to pagerState.isScrollInProgress }
            .collect { (page, scrolling) ->
                if (scrolling) return@collect
                report(page)
            }
    }

    val turnPage: (Int) -> Unit = { delta ->
        if (!pagerState.isScrollInProgress) {
            val target = (pagerState.currentPage + delta).coerceIn(0, pageCount - 1)
            if (target != pagerState.currentPage) {
                scope.launch { pagerState.animateScrollToPage(target) }
            } else if (turnRequestsMore(delta, pagerState.currentPage, pageCount - 1)) {
                endReached()
            }
        }
    }

    val lockNow by rememberUpdatedState(lockScroll)
    val tapNow by rememberUpdatedState(onTapText)

    Box(
        modifier
            .fillMaxSize()
            .pointerInput(isRtl, pageCount) {
                detectTapGestures { offset ->
                    if (lockNow) {
                        tapNow()
                    } else {
                        when (readerTapZone(offset.x, size.width.toFloat(), isRtl)) {
                            ReaderTapZone.PREVIOUS -> turnPage(-1)
                            ReaderTapZone.CHROME -> tapNow()
                            ReaderTapZone.NEXT -> turnPage(1)
                        }
                    }
                }
            }
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize().padding(start = start, top = top, end = end, bottom = bottom),
            userScrollEnabled = !lockScroll,
            key = { document.pages[it].identity },
            pageSpacing = horizontal,
        ) { page ->
            ReaderPageView(
                page = document.pages[page],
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
