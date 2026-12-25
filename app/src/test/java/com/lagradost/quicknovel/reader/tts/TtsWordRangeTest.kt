package com.lagradost.quicknovel.reader.tts

import com.lagradost.quicknovel.TTSHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Where in the chapter a word the engine is speaking has to be painted. */
class TtsWordRangeTest {

    /**
     * Every word the engine is given has to resolve to the very same word in the chapter text,
     * otherwise the reader would highlight the wrong place.
     */
    private fun assertWordsResolve(text: String) {
        val lines = TTSHelper.ttsParseText(text, 0)
        assertTrue("no lines in $text", lines.isNotEmpty())
        for (line in lines) {
            val spoken = line.speakOutMsg
            var index = 0
            while (index < spoken.length) {
                if (spoken[index].isWhitespace()) {
                    index++
                    continue
                }
                var end = index
                while (end < spoken.length && !spoken[end].isWhitespace()) end++
                val word = spoken.substring(index, end)
                val range = line.wordRange(index, end)
                assertNotNull("no range for $word in $text", range)
                assertEquals("$word in $text", word, text.substring(range!!.first, range.last + 1))
                index = end
            }
        }
    }

    @Test
    fun wordsOfAPlainSentence_resolve() {
        assertWordsResolve("He ran down the road and never looked back.")
    }

    @Test
    fun wordsAfterNumbers_resolve() {
        assertWordsResolve("He sold 28.000 copies in 3.5 days.")
    }

    @Test
    fun wordsAfterAbbreviations_resolve() {
        assertWordsResolve("On 12.03.1998 Dr. A. Weber met Mrs. Jones at 5 p.m.")
    }

    @Test
    fun wordsAfterAnEllipsis_resolve() {
        assertWordsResolve("I don't know... what happened?")
    }

    @Test
    fun wordsAfterReplacedCharacters_resolve() {
        assertWordsResolve("«Well — that's fine», she said.")
    }

    @Test
    fun wordsOfInitials_resolve() {
        assertWordsResolve("J. R. R. Tolkien wrote it.")
    }

    @Test
    fun spokenTextKeepsTheLengthOfTheChapterText() {
        val text = "He sold 28.000 copies... Dr. A. Weber left at 5 p.m. «Fine», she said."
        val lines = TTSHelper.ttsParseText(text, 0)
        assertTrue(lines.isNotEmpty())
        for (line in lines) {
            assertEquals(line.speakOutMsg.length, line.endChar - line.startChar)
        }
    }

    @Test
    fun wholeSpokenLine_isTheWholeChapterLine() {
        val text = "He ran."
        val line = TTSHelper.ttsParseText(text, 0).single()
        assertEquals(line.startChar until line.endChar, line.wordRange(0, line.speakOutMsg.length))
    }

    @Test
    fun rangeOutsideTheSpokenText_isIgnored() {
        val line = TTSHelper.ttsParseText("He ran.", 0).single()
        assertNull(line.wordRange(-1, 2))
        assertNull(line.wordRange(3, 3))
        assertNull(line.wordRange(2, 1))
        assertNull(line.wordRange(0, line.speakOutMsg.length + 1))
    }
}
