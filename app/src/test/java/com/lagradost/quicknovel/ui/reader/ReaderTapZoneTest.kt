package com.lagradost.quicknovel.ui.reader

import org.junit.Assert.assertEquals
import org.junit.Test

class ReaderTapZoneTest {

    @Test
    fun ltrSplitsTheSurfaceIntoThreeEqualZones() {
        assertEquals(ReaderTapZone.PREVIOUS, readerTapZone(0f, 300f, false))
        assertEquals(ReaderTapZone.PREVIOUS, readerTapZone(99.9f, 300f, false))
        assertEquals(ReaderTapZone.CHROME, readerTapZone(100f, 300f, false))
        assertEquals(ReaderTapZone.CHROME, readerTapZone(199.9f, 300f, false))
        assertEquals(ReaderTapZone.NEXT, readerTapZone(200f, 300f, false))
        assertEquals(ReaderTapZone.NEXT, readerTapZone(300f, 300f, false))
    }

    @Test
    fun rtlMirrorsTheOuterZones() {
        assertEquals(ReaderTapZone.NEXT, readerTapZone(0f, 300f, true))
        assertEquals(ReaderTapZone.NEXT, readerTapZone(99.9f, 300f, true))
        assertEquals(ReaderTapZone.CHROME, readerTapZone(100f, 300f, true))
        assertEquals(ReaderTapZone.CHROME, readerTapZone(199.9f, 300f, true))
        assertEquals(ReaderTapZone.PREVIOUS, readerTapZone(200f, 300f, true))
        assertEquals(ReaderTapZone.PREVIOUS, readerTapZone(300f, 300f, true))
    }

    @Test
    fun exactBoundariesBelongToTheLaterZone() {
        assertEquals(ReaderTapZone.CHROME, readerTapZone(100f, 300f, false))
        assertEquals(ReaderTapZone.NEXT, readerTapZone(200f, 300f, false))
        assertEquals(ReaderTapZone.CHROME, readerTapZone(100f, 300f, true))
        assertEquals(ReaderTapZone.PREVIOUS, readerTapZone(200f, 300f, true))
    }

    @Test
    fun zonesScaleWithTheReaderWidth() {
        assertEquals(ReaderTapZone.PREVIOUS, readerTapZone(359f, 1080f, false))
        assertEquals(ReaderTapZone.CHROME, readerTapZone(360f, 1080f, false))
        assertEquals(ReaderTapZone.CHROME, readerTapZone(719f, 1080f, false))
        assertEquals(ReaderTapZone.NEXT, readerTapZone(720f, 1080f, false))
        assertEquals(ReaderTapZone.NEXT, readerTapZone(0f, 1080f, true))
        assertEquals(ReaderTapZone.CHROME, readerTapZone(360f, 1080f, true))
        assertEquals(ReaderTapZone.CHROME, readerTapZone(719f, 1080f, true))
        assertEquals(ReaderTapZone.PREVIOUS, readerTapZone(720f, 1080f, true))
    }

    @Test
    fun nonPositiveOrNonFiniteWidthFallsBackToChrome() {
        val widths = listOf(0f, -1f, -300f, Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)
        val taps = listOf(0f, 50f, 300f, Float.NaN)
        for (width in widths) {
            for (x in taps) {
                assertEquals("x=$x width=$width", ReaderTapZone.CHROME, readerTapZone(x, width, false))
                assertEquals("x=$x width=$width rtl", ReaderTapZone.CHROME, readerTapZone(x, width, true))
            }
        }
    }

    @Test
    fun nonFiniteTapXOnAValidWidthFallsBackToChrome() {
        for (x in listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)) {
            assertEquals(ReaderTapZone.CHROME, readerTapZone(x, 300f, false))
            assertEquals(ReaderTapZone.CHROME, readerTapZone(x, 300f, true))
        }
    }

    @Test
    fun outOfRangeTapXClampsToTheEdgeZone() {
        assertEquals(ReaderTapZone.PREVIOUS, readerTapZone(-40f, 300f, false))
        assertEquals(ReaderTapZone.NEXT, readerTapZone(640f, 300f, false))
        assertEquals(ReaderTapZone.NEXT, readerTapZone(-40f, 300f, true))
        assertEquals(ReaderTapZone.PREVIOUS, readerTapZone(640f, 300f, true))
    }
}
