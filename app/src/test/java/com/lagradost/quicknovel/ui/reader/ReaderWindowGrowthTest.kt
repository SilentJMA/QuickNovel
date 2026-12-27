package com.lagradost.quicknovel.ui.reader

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** When a window that ends on screen still needs chapters behind it. */
class ReaderWindowGrowthTest {

    private val screen = 2400

    @Test
    fun aShortWindowThatEndsOnScreen_needsMoreChapters() {
        assertTrue(
            contentFitsScreen(
                lastVisible = 2,
                lastIndex = 2,
                contentHeightPx = 900,
                viewportHeightPx = screen,
            )
        )
    }

    @Test
    fun aWindowThatFillsTheScreen_keepsItsChapters() {
        assertFalse(
            contentFitsScreen(
                lastVisible = 2,
                lastIndex = 2,
                contentHeightPx = screen,
                viewportHeightPx = screen,
            )
        )
        assertFalse(
            contentFitsScreen(
                lastVisible = 2,
                lastIndex = 2,
                contentHeightPx = 9_000,
                viewportHeightPx = screen,
            )
        )
    }

    @Test
    fun aWindowWhoseEndIsStillBelowTheScreen_keepsItsChapters() {
        assertFalse(
            contentFitsScreen(
                lastVisible = 1,
                lastIndex = 2,
                contentHeightPx = 900,
                viewportHeightPx = screen,
            )
        )
    }

    @Test
    fun anIndexPastTheWindow_stillCountsAsItsEnd() {
        assertTrue(
            contentFitsScreen(
                lastVisible = 9,
                lastIndex = 2,
                contentHeightPx = 900,
                viewportHeightPx = screen,
            )
        )
    }

    @Test
    fun aDocumentWithoutPages_asksForNothing() {
        assertFalse(
            contentFitsScreen(
                lastVisible = 0,
                lastIndex = -1,
                contentHeightPx = 0,
                viewportHeightPx = screen,
            )
        )
    }
}
