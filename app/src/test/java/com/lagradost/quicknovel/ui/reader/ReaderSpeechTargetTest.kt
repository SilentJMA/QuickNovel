package com.lagradost.quicknovel.ui.reader

import com.lagradost.quicknovel.TTSHelper
import com.lagradost.quicknovel.ui.ScrollIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The reader turns to the page that holds the sentence being spoken and paints that sentence and
 * the word inside it, both taken from the chapter range the engine reports.
 */
class ReaderSpeechTargetTest {

    private val chapterText = "The lamp burned low over the table while the rain kept on in the " +
        "yard. She read the letter twice, then set it down and looked at the window. Nothing in " +
        "the room had changed since the morning, and yet all of it felt older. By nine the storm " +
        "had passed and only the dripping of the gutter remained. He came in without knocking, " +
        "shook the water off his coat, and sat down. They talked until the fire was nothing but " +
        "red lines in the ash."

    private val lines get() = TTSHelper.ttsParseText(chapterText, 0)

    private fun pageHolding(document: ReaderDocument, chapter: Int, char: Int): ReaderPage {
        val index = document.indexOfPage(chapter, char)
        assertNotNull("no page holds chapter $chapter char $char", index)
        return document.pages[index!!]
    }

    @Test
    fun theSpokenText_parsesIntoLinesThatCarryChapterOffsets() {
        assertTrue(lines.isNotEmpty())
        for (line in lines) {
            assertEquals(0, line.index)
            assertTrue("$line", line.startChar >= 0)
            assertTrue("$line", line.endChar > line.startChar)
            assertTrue("$line", line.endChar <= chapterText.length)
        }
    }

    @Test
    fun spokenSentence_startsOnThePageThatHoldsItsFirstCharacter() {
        val document = chapterPages(chapterText, perPage = 120)

        for (line in lines) {
            val page = pageHolding(document, line.index, line.startChar)

            assertTrue(
                "sentence at ${line.startChar} painted on ${page.startChar}..${page.endChar}",
                page.startChar <= line.startChar && line.startChar < page.endChar,
            )
        }
    }

    @Test
    fun aPageBoundaryInsideASentence_doesNotMoveTheReaderPastTheSentenceStart() {
        var crossing = 0

        for (perPage in listOf(40, 60, 80, 120, 160)) {
            val document = chapterPages(chapterText, perPage)
            for (line in lines) {
                val startPage = document.indexOfPage(line.index, line.startChar)
                val boundary = document.pages.indexOfFirst {
                    it.chapter == line.index &&
                        it.startChar in (line.startChar + 1)..line.endChar
                }
                if (boundary < 0) continue

                crossing++
                assertTrue(
                    "perPage $perPage, sentence ${line.startChar}..${line.endChar}: " +
                        "start page $startPage but boundary page $boundary",
                    boundary > startPage!!,
                )
            }
        }

        assertTrue("no page size split a sentence across two pages", crossing > 0)
    }

    @Test
    fun everySpokenWord_paintsInsideItsSentenceAndNeverBeforeItsFirstPage() {
        val document = chapterPages(chapterText, perPage = 120)
        var words = 0

        for (line in lines) {
            val sentencePage = pageHolding(document, line.index, line.startChar)
            var start = 0
            while (start < line.speakOutMsg.length) {
                if (line.speakOutMsg[start].isWhitespace()) {
                    start++
                    continue
                }
                var end = start
                while (end < line.speakOutMsg.length && !line.speakOutMsg[end].isWhitespace()) end++
                val word = line.wordRange(start, end)
                assertNotNull("no range for word $start..$end of $line", word)
                words++

                assertTrue(
                    "word $word outside sentence ${line.startChar}..${line.endChar}",
                    word!!.first >= line.startChar && word.last < line.endChar,
                )
                val wordPage = document.indexOfPage(line.index, word.first)
                assertNotNull("no page paints word $word", wordPage)
                assertTrue(
                    "word $word painted on page ${document.pages[wordPage!!].startChar}, " +
                        "before its sentence page ${sentencePage.startChar}",
                    document.pages[wordPage].startChar >= sentencePage.startChar,
                )
                start = end
            }
        }

        assertTrue("only $words words were checked", words > 40)
    }

    @Test
    fun aSentenceInAChapterThatIsNotPaginated_movesNowhere() {
        val document = chapterPages(chapterText, perPage = 120)
        val otherChapter = TTSHelper.TTSLine(
            speakOutMsg = "the next chapter",
            startChar = 3,
            endChar = 19,
            index = 4,
        )

        assertNull(document.indexOfPage(otherChapter.index, otherChapter.startChar))
        assertEquals(0, document.indexOfPage(ScrollIndex(index = 4, innerIndex = 0, char = 3)))
    }

    @Test
    fun theVeryEndOfTheChapter_staysOnItsLastPage() {
        val document = chapterPages(chapterText, perPage = 120)
        val lastChar = chapterText.length - 1

        val page = pageHolding(document, 0, lastChar)

        assertEquals(document.pages.last().startChar, page.startChar)
        assertEquals(chapterText.length, page.endChar)
    }
}
