package com.lagradost.quicknovel.ui.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Where the reader breaks a chapter into pages. The lines are measured elsewhere, so these
 * tests hand the splitter fixed line heights and read back the line ranges it chose.
 */
class ReaderPaginatorSplitTest {

    private fun uniform(height: Int): (Int) -> Int = { height }

    @Test
    fun aChapterShorterThanOnePage_isOnePage() {
        val pages = splitPageLines(
            lineCount = 3,
            heightPx = 100,
            titleHeightPx = 0,
            lineHeight = uniform(30),
        )

        assertEquals(listOf(ReaderLinePage(0, 3)), pages)
    }

    @Test
    fun aParagraphStraddlingAPageBreak_isSplitAtTheLastLineThatFits() {
        val pages = splitPageLines(
            lineCount = 10,
            heightPx = 100,
            titleHeightPx = 0,
            lineHeight = uniform(25),
        )

        assertEquals(
            listOf(
                ReaderLinePage(0, 4),
                ReaderLinePage(4, 8),
                ReaderLinePage(8, 10),
            ),
            pages,
        )
    }

    @Test
    fun aTitleTallerThanThePage_stillLeavesTheFirstLineOnTheFirstPage() {
        val pages = splitPageLines(
            lineCount = 3,
            heightPx = 100,
            titleHeightPx = 150,
            lineHeight = uniform(20),
        )

        assertEquals(listOf(ReaderLinePage(0, 1), ReaderLinePage(1, 3)), pages)
    }

    @Test
    fun aPageWithNoHeight_holdsOneLineEach() {
        val pages = splitPageLines(
            lineCount = 4,
            heightPx = 0,
            titleHeightPx = 0,
            lineHeight = uniform(20),
        )

        assertEquals(
            listOf(
                ReaderLinePage(0, 1),
                ReaderLinePage(1, 2),
                ReaderLinePage(2, 3),
                ReaderLinePage(3, 4),
            ),
            pages,
        )
    }

    @Test
    fun aLineTallerThanThePage_keepsThatPageToOneLine() {
        val heights = listOf(10, 10, 90, 10, 10, 10)
        val pages = splitPageLines(
            lineCount = heights.size,
            heightPx = 100,
            titleHeightPx = 0,
            lineHeight = { heights[it] },
        )

        assertEquals(
            listOf(
                ReaderLinePage(0, 2),
                ReaderLinePage(2, 4),
                ReaderLinePage(4, 6),
            ),
            pages,
        )
    }

    @Test
    fun aChapterWithNoLines_hasNoPages() {
        assertTrue(
            splitPageLines(
                lineCount = 0,
                heightPx = 100,
                titleHeightPx = 0,
                lineHeight = uniform(20),
            ).isEmpty()
        )
    }

    @Test
    fun everyLineLandsOnExactlyOnePage() {
        val pages = splitPageLines(
            lineCount = 37,
            heightPx = 83,
            titleHeightPx = 21,
            lineHeight = { index -> 18 + (index % 3) * 4 },
        )

        var expected = 0
        for (page in pages) {
            assertEquals(expected, page.firstLine)
            assertTrue(page.endLine > page.firstLine)
            expected = page.endLine
        }
        assertEquals(37, expected)
    }

    @Test
    fun noPageGrowsTallerThanThePageItWasGiven() {
        val heights = (0 until 20).map { 12 + (it % 4) * 7 }
        val pages = splitPageLines(
            lineCount = heights.size,
            heightPx = 100,
            titleHeightPx = 15,
            lineHeight = { heights[it] },
        )

        for ((index, page) in pages.withIndex()) {
            val used = heights.subList(page.firstLine, page.endLine).sum() +
                if (index == 0) 15 else 0
            assertTrue("page $index used $used", used <= 100)
        }
    }

    @Test
    fun theTitleMakesTheFirstPageHoldFewerLinesThanTheOthers() {
        val heights = uniform(30)
        val without = splitPageLines(9, 100, 0, heights)
        val with = splitPageLines(9, 100, 50, heights)

        assertEquals(3, without.first().endLine)
        assertEquals(1, with.first().endLine)
        assertTrue(with.size > without.size)
    }
}
