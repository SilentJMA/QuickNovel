package com.lagradost.quicknovel.ui.reader

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The test tags the reader publishes are what integration tests and the device smoke check look
 * for, so their names may not drift with the composables behind them.
 */
class ReaderTagsTest {

    @Test
    fun thePublishedTags_keepTheirNames() {
        assertEquals("reader.page", ReaderTags.PAGE)
        assertEquals("reader.toolbar", ReaderTags.TOOLBAR)
        assertEquals("tts.sentence", ReaderTags.SENTENCE)
        assertEquals("tts.word", ReaderTags.WORD)
    }

    @Test
    fun everyTag_isFoundExactlyOnce() {
        val tags = listOf(ReaderTags.PAGE, ReaderTags.TOOLBAR, ReaderTags.SENTENCE, ReaderTags.WORD)

        assertEquals(tags.size, tags.toSet().size)
    }
}
