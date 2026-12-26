package com.lagradost.quicknovel.ui.reader

import com.lagradost.quicknovel.ui.ScrollIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderReadingModeTest {

    @Test
    fun defaultsToPageMode() {
        assertEquals(ReaderReadingMode.PAGE, ReaderReadingMode.fromPref(null))
        assertEquals(ReaderReadingMode.PAGE, ReaderReadingMode.fromPref(0))
    }

    @Test
    fun prefValuesAreStableAndRoundTrip() {
        assertEquals(0, ReaderReadingMode.PAGE.prefValue)
        assertEquals(1, ReaderReadingMode.SCROLL.prefValue)
        for (mode in ReaderReadingMode.entries) {
            assertEquals(mode, ReaderReadingMode.fromPref(mode.prefValue))
        }
    }

    @Test
    fun unknownPrefValuesFallBackToPageMode() {
        for (value in listOf(-1, 2, 99, Int.MIN_VALUE, Int.MAX_VALUE)) {
            assertEquals("pref $value", ReaderReadingMode.PAGE, ReaderReadingMode.fromPref(value))
        }
    }

    @Test
    fun modesHaveDistinctLabelResources() {
        val labels = ReaderReadingMode.entries.map { it.labelRes }
        assertEquals(labels.size, labels.toSet().size)
        assertTrue(labels.none { it == 0 })
        assertNotEquals(ReaderReadingMode.PAGE.labelRes, ReaderReadingMode.SCROLL.labelRes)
    }

    @Test
    fun pageAnchorsRoundTripThroughScrollItemLookup() {
        val document = readerDocument(
            PageSpan(0, 0, 80),
            PageSpan(0, 80, 160),
            PageSpan(1, 0, 90),
        )
        for (index in document.pages.indices) {
            val page = document.pages[index]
            assertEquals(index, document.indexOfPage(page.scrollIndex()))
        }
    }

    @Test
    fun scrollAnchorInsideAPageResolvesToThatPage() {
        val document = readerDocument(PageSpan(0, 0, 100), PageSpan(0, 100, 200))
        assertEquals(1, document.indexOfPage(ScrollIndex(0, 0, 150)))
    }
}
