package com.lagradost.quicknovel.ui.reader

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * When the reader has run out of window. The end of the document is what decides, so a window of
 * tall pages asks for more chapters just like a window of short ones: front matter whose pages
 * fill several screens must not stop the reader at its last page.
 */
class ReaderWindowGrowthTest {

    private val fourPages = readerDocument(
        PageSpan(0, 0, 300),
        PageSpan(0, 300, 600),
        PageSpan(1, 0, 200),
        PageSpan(1, 200, 400),
    )

    @Test
    fun theLastPageOfTheWindow_endsIt() {
        assertTrue(fourPages.endedAt(3))
    }

    @Test
    fun aPageBeforeTheLastOne_doesNotEndIt() {
        assertFalse(fourPages.endedAt(0))
        assertFalse(fourPages.endedAt(2))
    }

    @Test
    fun anIndexPastTheWindow_stillCountsAsItsEnd() {
        assertTrue(fourPages.endedAt(9))
    }

    @Test
    fun aSinglePageWindow_endsOnItsOnlyPage() {
        assertTrue(readerDocument(PageSpan(0, 0, 100)).endedAt(0))
    }

    @Test
    fun aDocumentWithoutPages_asksForNothing() {
        assertFalse(ReaderDocument.Empty.endedAt(0))
        assertFalse(ReaderDocument.Empty.endedAt(-1))
    }

    @Test
    fun aWindowOfTallPages_endsOnItsLastPageToo() {
        val tall = readerDocument(
            PageSpan(0, 0, 4000),
            PageSpan(1, 0, 4000),
        )

        assertTrue(tall.endedAt(1))
        assertFalse(tall.endedAt(0))
    }
}
