package com.lagradost.quicknovel.reader.tts

import com.lagradost.quicknovel.TTSHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Which parts of a chapter the voice reader hands to the engine as one utterance. */
class TtsParseTextTest {

    private fun spoken(text: String): List<String> =
        TTSHelper.ttsParseText(text, 0).map { it.speakOutMsg.trim() }

    @Test
    fun sentenceEnds_stillSplitTheText() {
        assertEquals(
            listOf("He ran.", "She walked."),
            spoken("He ran. She walked.")
        )
    }

    @Test
    fun thousandsSeparator_doesNotSplitTheNumber() {
        assertEquals(
            listOf("He sold 28.000 copies."),
            spoken("He sold 28.000 copies.")
        )
    }

    @Test
    fun decimal_doesNotSplitTheNumber() {
        assertEquals(
            listOf("It cost 1.500 euros and 3.5 cents."),
            spoken("It cost 1.500 euros and 3.5 cents.")
        )
    }

    @Test
    fun titleBeforeName_doesNotEndTheSentence() {
        assertEquals(
            listOf("Dr. Elisabeth arrived with Mr. Smith."),
            spoken("Dr. Elisabeth arrived with Mr. Smith.")
        )
    }

    @Test
    fun titleAtLineStart_doesNotEndTheSentence() {
        assertEquals(
            listOf("The doctor left.", "Dr. Elisabeth stayed."),
            spoken("The doctor left.\nDr. Elisabeth stayed.")
        )
    }

    @Test
    fun initials_doNotEndTheSentence() {
        assertEquals(
            listOf("J. R. R. Tolkien wrote it."),
            spoken("J. R. R. Tolkien wrote it.")
        )
    }

    @Test
    fun dottedAcronyms_doNotEndTheSentence() {
        assertEquals(
            listOf("The U.S. Army moved out."),
            spoken("The U.S. Army moved out.")
        )
    }

    @Test
    fun clockTime_doesNotEndTheSentence() {
        assertEquals(
            listOf("It was 5 p.m. when they left."),
            spoken("It was 5 p.m. when they left.")
        )
    }

    @Test
    fun latinAbbreviation_doesNotEndTheSentence() {
        assertEquals(
            listOf("Fruits, e.g. apples, are good."),
            spoken("Fruits, e.g. apples, are good.")
        )
    }

    @Test
    fun dottedAddress_doesNotEndTheSentence() {
        assertEquals(
            listOf("Go to www.example.com now."),
            spoken("Go to www.example.com now.")
        )
    }

    @Test
    fun ellipsis_isOneEnding() {
        assertEquals(
            listOf("I don't know", "what happened?"),
            spoken("I don't know... what happened?")
        )
    }

    @Test
    fun repeatedQuestionMarks_areOneEnding() {
        assertEquals(
            listOf("Really?!", "Yes."),
            spoken("Really?! Yes.")
        )
    }

    @Test
    fun adjacentAbbreviationsAndNumbers_allKeepTheirSentence() {
        assertEquals(
            listOf(
                "28.000 people came.",
                "Dr. Smith left at 5 p.m.",
                "He never returned.",
            ),
            spoken("28.000 people came. Dr. Smith left at 5 p.m. He never returned.")
        )
    }

    @Test
    fun aStickyParagraph_readsAsWholeSentences() {
        assertEquals(
            listOf(
                "On 12.03.1998 Dr. A. Weber met Mrs. Jones at 5 p.m.",
                "They talked about the U.S. market, e.g. its prices.",
                "Nobody expected it.",
            ),
            spoken(
                "On 12.03.1998 Dr. A. Weber met Mrs. Jones at 5 p.m. " +
                    "They talked about the U.S. market, e.g. its prices. Nobody expected it."
            )
        )
    }

    @Test
    fun numberAfterAWord_doesNotSplitTheLine() {
        assertEquals(
            listOf("See No.5 for details."),
            spoken("See No.5 for details.")
        )
    }

    @Test
    fun germanText_keepsItsTitlesAndTimes() {
        assertEquals(
            listOf("Um 18.30 Uhr kam Dr. Müller aus der Str. 5."),
            spoken("Um 18.30 Uhr kam Dr. Müller aus der Str. 5.")
        )
    }

    @Test
    fun lineBounds_stayInsideTheTextAndInOrder() {
        val text = "Dr. Smith said 28.000 words. Then he left; nobody followed."

        val lines = TTSHelper.ttsParseText(text, 0)

        assertEquals(listOf("Dr. Smith said 28.000 words.", "Then he left;", "nobody followed."),
            lines.map { it.speakOutMsg })
        var previousEnd = 0
        for (line in lines) {
            assertTrue(line.startChar >= previousEnd)
            assertTrue(line.endChar <= text.length)
            assertTrue(line.startChar < line.endChar)
            assertEquals(line.speakOutMsg, text.substring(line.startChar, line.endChar))
            previousEnd = line.endChar
        }
    }
}
