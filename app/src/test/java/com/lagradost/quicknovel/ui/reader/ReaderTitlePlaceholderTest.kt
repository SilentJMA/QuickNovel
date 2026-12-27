package com.lagradost.quicknovel.ui.reader

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * A chapter without text draws one page: its title, or the notice that replaces it once loading
 * starts. Both pages would name the same chapter and first character, and the reader spells that
 * as two list items under one key.
 */
class ReaderTitlePlaceholderTest {

    @Test
    fun aNoticeTakesThePlaceOfTheChaptersTitlePage() {
        val pages = mutableListOf(readerPage(PageSpan(0, 0, 10)), readerPage(PageSpan(1, 0, 0)))

        pages.dropTitlePlaceholder(1)

        assertEquals(listOf(0), pages.map { it.chapter })
    }

    @Test
    fun aNoticeForAnEarlierChapter_keepsEveryLaterPage() {
        val pages = mutableListOf(readerPage(PageSpan(0, 0, 0)), readerPage(PageSpan(1, 0, 10)))

        pages.dropTitlePlaceholder(0)

        assertEquals(listOf(0, 1), pages.map { it.chapter })
    }

    @Test
    fun aPageWhoseTextHasStarted_isNotAPlaceholder() {
        val pages = mutableListOf(readerPage(PageSpan(0, 0, 10)), readerPage(PageSpan(1, 40, 90)))

        pages.dropTitlePlaceholder(1)

        assertEquals(listOf(0, 1), pages.map { it.chapter })
    }

    @Test
    fun aNoticeNeverRemovesAnEarlierNotice() {
        val pages = mutableListOf(readerNoticePage(1))

        pages.dropTitlePlaceholder(1)

        assertEquals(1, pages.size)
    }

    @Test
    fun anEmptyPageListStaysEmpty() {
        val pages = mutableListOf<ReaderPage>()

        pages.dropTitlePlaceholder(3)

        assertEquals(0, pages.size)
    }
}
