package com.lagradost.quicknovel.ui.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The share of the book the status line and the progress bar show. */
class ReaderProgressTest {

    @Test
    fun theFirstOfEightPages_isZero() {
        assertEquals(0f, progressOf(0, 8), 0.0001f)
    }

    @Test
    fun theLastPage_isFull() {
        assertEquals(1f, progressOf(8, 8), 0.0001f)
    }

    @Test
    fun aPageInTheMiddle_isTheShareOfPagesBehindIt() {
        assertEquals(0.5f, progressOf(4, 8), 0.0001f)
    }

    @Test
    fun aDocumentWithNoPages_reportsNoProgress() {
        assertEquals(0f, progressOf(0, 0), 0.0001f)
        assertEquals(0f, progressOf(3, 0), 0.0001f)
        assertEquals(0f, progressOf(1, -4), 0.0001f)
    }

    @Test
    fun aPageIndexOutsideTheDocument_staysBetweenZeroAndOne() {
        assertEquals(0f, progressOf(-3, 10), 0.0001f)
        assertEquals(1f, progressOf(40, 10), 0.0001f)
    }

    @Test
    fun progressNeverFallsAsThePageIndexGrows() {
        var previous = -1f
        for (index in 0..20) {
            val progress = progressOf(index, 20)
            assertTrue("progress fell at page $index", progress >= previous)
            previous = progress
        }
    }
}
