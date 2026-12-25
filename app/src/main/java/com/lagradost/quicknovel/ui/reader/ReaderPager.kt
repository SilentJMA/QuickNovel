package com.lagradost.quicknovel.ui.reader

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import com.lagradost.quicknovel.ui.ScrollIndex
import kotlinx.coroutines.flow.Flow

@Composable
internal fun ReaderPager(
    document: ReaderDocument,
    style: ReaderStyle,
    speech: ReaderSpeech?,
    search: List<ReaderSearchMark>,
    anchor: ScrollIndex?,
    lockScroll: Boolean,
    pageTurns: Flow<Int>,
    modifier: Modifier = Modifier,
    onPosition: (page: ReaderPage, index: Int, count: Int) -> Unit,
    onTapText: () -> Unit,
    onNotice: (ReaderNotice) -> Unit,
) {
    val pageCount = document.pages.size
    if (pageCount == 0) return

    val pagerState = rememberPagerState(pageCount = { pageCount })
    val density = LocalDensity.current
    val horizontal = with(density) { style.horizontalPaddingPx.toDp() }
    val vertical = with(density) { style.verticalPaddingPx.toDp() }

    LaunchedEffect(document, anchor?.index, anchor?.char) {
        if (anchor == null) return@LaunchedEffect
        val target = document.indexOfPage(anchor).coerceIn(0, pageCount - 1)
        if (pagerState.currentPage != target) {
            pagerState.scrollToPage(target)
        }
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

    LaunchedEffect(pagerState, document) {
        snapshotFlow { pagerState.currentPage to pagerState.isScrollInProgress }
            .collect { (page, scrolling) ->
                if (scrolling) return@collect
                document.pages.getOrNull(page)?.let { onPosition(it, page, pageCount) }
            }
    }

    Box(modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize().padding(horizontal = horizontal, vertical = vertical),
            userScrollEnabled = !lockScroll,
            key = { document.pages[it].identity },
            pageSpacing = horizontal,
        ) { page ->
            ReaderPageView(
                page = document.pages[page],
                style = style,
                speech = speech,
                search = search,
                onTapText = onTapText,
                onNotice = onNotice,
            )
        }
    }
}
