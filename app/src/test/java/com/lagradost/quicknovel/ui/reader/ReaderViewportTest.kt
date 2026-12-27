package com.lagradost.quicknovel.ui.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** How much of the screen is left for a page once the reader padding and the cutout are removed. */
class ReaderViewportTest {

    @Test
    fun noCutout_leavesTheContainerMinusThePadding() {
        val viewport = readerViewport(
            widthPx = 1080,
            heightPx = 2400,
            horizontalPaddingPx = 52,
            verticalPaddingPx = 0,
            insets = ReaderInsets(),
        )

        assertEquals(ReaderViewport(976, 2400), viewport)
    }

    @Test
    fun aTopCutoutShrinksThePageHeight() {
        val viewport = readerViewport(
            widthPx = 1080,
            heightPx = 2400,
            horizontalPaddingPx = 52,
            verticalPaddingPx = 0,
            insets = ReaderInsets(top = 128),
        )

        assertEquals(2272, viewport.heightPx)
    }

    @Test
    fun sideCutoutsShrinkThePageWidth() {
        val viewport = readerViewport(
            widthPx = 2400,
            heightPx = 1080,
            horizontalPaddingPx = 52,
            verticalPaddingPx = 0,
            insets = ReaderInsets(left = 120, right = 61),
        )

        assertEquals(2400 - 104 - 181, viewport.widthPx)
    }

    @Test
    fun theCutoutAndThePaddingAreBothRemoved() {
        val viewport = readerViewport(
            widthPx = 1080,
            heightPx = 2400,
            horizontalPaddingPx = 20,
            verticalPaddingPx = 21,
            insets = ReaderInsets(left = 8, top = 128, right = 8, bottom = 24),
        )

        assertEquals(1080 - 40 - 16, viewport.widthPx)
        assertEquals(2400 - 42 - 152, viewport.heightPx)
    }

    @Test
    fun aViewportThatWouldVanish_keepsOnePixel() {
        val viewport = readerViewport(
            widthPx = 100,
            heightPx = 100,
            horizontalPaddingPx = 80,
            verticalPaddingPx = 80,
            insets = ReaderInsets(left = 40, top = 40, right = 40, bottom = 40),
        )

        assertEquals(ReaderViewport(1, 1), viewport)
    }

    @Test
    fun pagesStayInsideTheAreaLeftByTheCutout() {
        val viewport = readerViewport(
            widthPx = 1080,
            heightPx = 2400,
            horizontalPaddingPx = 52,
            verticalPaddingPx = 0,
            insets = ReaderInsets(top = 128),
        )

        val pages = splitPageLines(
            lineCount = 200,
            heightPx = viewport.heightPx,
            titleHeightPx = 0,
            lineHeight = { 60 },
        )

        assertEquals(ReaderLinePage(0, 37), pages.first())
        for (page in pages) {
            assertTrue((page.endLine - page.firstLine) * 60 <= viewport.heightPx)
        }
    }
}
