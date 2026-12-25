package com.lagradost.quicknovel.reader.tts

import com.lagradost.quicknovel.TTSHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the character offsets the reader uses to paint the spoken sentence and the spoken word
 * onto the chapter text. The Compose reader maps these ranges onto its annotated text, so a
 * change here is a change of the highlight contract, not a refactor.
 */
class TtsSpanOffsetCharacterizationTest {

    private fun lines(text: String): List<TTSHelper.TTSLine> = TTSHelper.ttsParseText(text, 0)

    @Test
    fun everyLineCoversItsOwnTextInTheChapter() {
        val text = "He ran fast. She walked slowly. They stopped."
        for (line in lines(text)) {
            val covered = text.substring(line.startChar, line.endChar)
            assertEquals(
                "line '${line.speakOutMsg}' must keep the length of the chapter range",
                line.speakOutMsg.length,
                covered.length
            )
            line.speakOutMsg.forEachIndexed { offset, char ->
                if (char != ' ') {
                    assertEquals(
                        "character $offset of '${line.speakOutMsg}' must come from the chapter text",
                        char,
                        covered[offset]
                    )
                }
            }
        }
    }

    @Test
    fun linesAdvanceThroughTheChapterWithoutOverlap() {
        val text = "He ran fast. She walked slowly. They stopped."
        val spans = lines(text).sortedBy { it.startChar }
        assertEquals(3, spans.size)
        spans.zipWithNext { earlier, later ->
            assertTrue(
                "line at ${later.startChar} must start after ${earlier.endChar}",
                later.startChar >= earlier.endChar
            )
        }
    }

    @Test
    fun spokenWordMapsBackToTheChapterRange() {
        val text = "He ran fast. She walked slowly."
        val line = lines(text).first { it.speakOutMsg.contains("walked") }
        val start = line.speakOutMsg.indexOf("walked")
        val range = line.wordRange(start, start + "walked".length)
        assertTrue("a word inside the line must map to a chapter range", range != null)
        assertEquals("walked", text.substring(range!!.first, range.last + 1))
    }

    @Test
    fun ellipsisAndReplacementCharactersKeepTheOffsetsAligned() {
        val text = "Wait... then «Quoted» — [bracketed]"
        val spans = lines(text)
        assertTrue("the sentence must be spoken", spans.isNotEmpty())
        for (line in spans) {
            val covered = text.substring(line.startChar, line.endChar)
            assertEquals(line.speakOutMsg.length, covered.length)
            line.speakOutMsg.forEachIndexed { offset, char ->
                if (char != ' ') assertEquals(char, covered[offset])
            }
        }
    }

    @Test
    fun wordRangeRejectsOffsetsOutsideTheLine() {
        val line = lines("One two.").single()
        assertEquals(null, line.wordRange(-1, 2))
        assertEquals(null, line.wordRange(2, 2))
        assertEquals(null, line.wordRange(0, line.speakOutMsg.length + 1))
    }
}
