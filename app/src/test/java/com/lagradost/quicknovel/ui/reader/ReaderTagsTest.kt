package com.lagradost.quicknovel.ui.reader

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The names the reader publishes as test tags. The device smoke reads [ReaderTags.PAGE] and
 * [ReaderTags.TOOLBAR] out of the running app, so a rename has to fail here first rather than
 * only on a device.
 */
class ReaderTagsTest {

    @Test
    fun thePublishedTags_keepTheirNames() {
        assertEquals("reader.page", ReaderTags.PAGE)
        assertEquals("reader.toolbar", ReaderTags.TOOLBAR)
        assertEquals("tts.sentence", ReaderTags.SENTENCE)
        assertEquals("tts.word", ReaderTags.WORD)
        assertEquals("reader.settings.mode", ReaderTags.SETTINGS_MODE)
        assertEquals("reader.divider", ReaderTags.DIVIDER)
    }

    @Test
    fun everyTag_isFoundExactlyOnce() {
        val tags = listOf(
            ReaderTags.PAGE,
            ReaderTags.TOOLBAR,
            ReaderTags.SENTENCE,
            ReaderTags.WORD,
            ReaderTags.SETTINGS_MODE,
            ReaderTags.DIVIDER,
        )

        assertEquals(tags.size, tags.toSet().size)
    }
}
