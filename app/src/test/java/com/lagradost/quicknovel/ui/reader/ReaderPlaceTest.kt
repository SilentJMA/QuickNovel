package com.lagradost.quicknovel.ui.reader

import com.lagradost.quicknovel.ui.ScrollIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Which page the reader shows while a chapter jump waits for its window, and what a position
 * report from the window being replaced may do to that jump.
 */
class ReaderPlaceTest {

    /** The window the reader holds while it reads chapter 1: chapters 0 and 1, four pages. */
    private val window = readerDocument(
        PageSpan(0, 0, 100),
        PageSpan(0, 100, 200),
        PageSpan(1, 0, 120),
        PageSpan(1, 120, 240),
    )

    /** The window the same reader holds after jumping to chapter 12: chapters 11 to 14. */
    private val jumped = readerDocument(
        PageSpan(11, 0, 90),
        PageSpan(11, 90, 180),
        PageSpan(12, 0, 70),
        PageSpan(12, 70, 140),
        PageSpan(13, 0, 60),
        PageSpan(13, 60, 120),
        PageSpan(14, 0, 50),
    )

    private val reading = ScrollIndex(index = 1, innerIndex = 0, char = 120)
    private val chapterTwelve = ScrollIndex(index = 12, innerIndex = 0, char = 0)

    @Test
    fun aPositionReportKeepsAJumpThatHasNotBeenShown() {
        val place = ReaderPlace(anchor = reading)
            .requested(chapterTwelve)
            .reported(reading)

        assertEquals(chapterTwelve, place.seek)
    }

    @Test
    fun aJumpOutsideTheWindowLeavesThePageWhereItIs() {
        val place = ReaderPlace(anchor = reading).requested(chapterTwelve)

        assertEquals(3, place.pageFor(window, current = 3))
    }

    @Test
    fun aJumpLandsOnItsChaptersFirstPageOnceTheWindowCarriesIt() {
        val place = ReaderPlace(anchor = reading).requested(chapterTwelve)

        assertEquals(2, place.pageFor(jumped, current = 3))
        assertEquals(jumped.pages[2].identity, jumped.pages[place.pageFor(jumped, current = 3)].identity)
    }

    @Test
    fun aJumpIsSettledOnlyByAWindowThatCarriesItsChapter() {
        val place = ReaderPlace(anchor = reading).requested(chapterTwelve)

        assertFalse(place.carriesSeek(window))
        assertTrue(place.carriesSeek(jumped))
        assertFalse(place.applied().carriesSeek(jumped))
        assertNull(place.applied().seek)
    }

    @Test
    fun onceTheJumpIsShownTheAnchorNamesIt() {
        val place = ReaderPlace(anchor = reading)
            .requested(chapterTwelve)
            .reported(jumped.pages[2].scrollIndex())
            .applied()

        assertNull(place.seek)
        assertEquals(2, place.pageFor(jumped, current = 2))
    }

    @Test
    fun aSecondJumpReplacesOneThatHasNotBeenShown() {
        val place = ReaderPlace(anchor = reading)
            .requested(chapterTwelve)
            .requested(ScrollIndex(index = 40, innerIndex = 0, char = 0))

        assertEquals(ScrollIndex(index = 40, innerIndex = 0, char = 0), place.seek)
    }

    @Test
    fun aReportFromTheWindowBeingLeftIsStaleWhileAJumpWaits() {
        val place = ReaderPlace(anchor = reading).requested(chapterTwelve)

        assertTrue(place.isStaleReport(chapter = reading.index))
        assertFalse(place.isStaleReport(chapter = chapterTwelve.index))
    }

    @Test
    fun withoutAJumpNoReportIsStale() {
        assertFalse(ReaderPlace(anchor = reading).isStaleReport(chapter = 7))
        assertFalse(ReaderPlace().isStaleReport(chapter = 7))
    }

    @Test
    fun withoutAJumpTheAnchorKeepsItsPage() {
        val place = ReaderPlace(anchor = reading)

        assertEquals(3, place.pageFor(window, current = 0))
        assertEquals(0, place.pageFor(jumped, current = 0))
    }

    @Test
    fun anEmptyPlaceKeepsThePageThePagerAlreadyShows() {
        val place = ReaderPlace()

        assertEquals(2, place.pageFor(window, current = 2))
        assertNull(place.anchor)
        assertNull(place.seek)
    }
}
