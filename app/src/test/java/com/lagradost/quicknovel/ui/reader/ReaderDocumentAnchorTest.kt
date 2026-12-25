package com.lagradost.quicknovel.ui.reader

import com.lagradost.quicknovel.ui.ScrollIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Which page the reader opens for a stored anchor and for a spoken sentence. */
class ReaderDocumentAnchorTest {

    private val twoChapters = readerDocument(
        PageSpan(0, 0, 100),
        PageSpan(0, 100, 200),
        PageSpan(1, 0, 120),
        PageSpan(1, 120, 240),
    )

    @Test
    fun charInsideAPage_opensThatPage() {
        assertEquals(1, twoChapters.indexOfPage(0, 150))
        assertEquals(3, twoChapters.indexOfPage(1, 200))
    }

    @Test
    fun charOnTheFirstCharacterOfAPage_opensThatPage() {
        assertEquals(1, twoChapters.indexOfPage(0, 100))
        assertEquals(2, twoChapters.indexOfPage(1, 0))
    }

    @Test
    fun charPastTheLastPageOfAChapter_staysOnThatChaptersLastPage() {
        assertEquals(1, twoChapters.indexOfPage(0, 500))
        assertEquals(3, twoChapters.indexOfPage(1, 9_999))
    }

    @Test
    fun charBeforeTheFirstPageOfAChapter_opensItsFirstPage() {
        assertEquals(2, twoChapters.indexOfPage(1, -1))
    }

    @Test
    fun chapterThatIsNotPaginated_hasNoPage() {
        assertNull(twoChapters.indexOfPage(7, 0))
    }

    @Test
    fun storedAnchorForAChapterThatIsNotPaginated_opensTheFirstPage() {
        assertEquals(0, twoChapters.indexOfPage(ScrollIndex(index = 7, innerIndex = 0, char = 0)))
    }

    @Test
    fun storedAnchorForAPaginatedChapter_opensThePageThatHoldsIt() {
        assertEquals(3, twoChapters.indexOfPage(ScrollIndex(index = 1, innerIndex = 4, char = 130)))
    }

    @Test
    fun noStoredAnchor_opensTheFirstPage() {
        val anchor: ScrollIndex? = null

        assertEquals(0, twoChapters.indexOfPage(anchor))
    }

    @Test
    fun pageIdentity_isUniqueAcrossChaptersThatStartAtTheSameChar() {
        val identities = twoChapters.pages.map { it.identity }

        assertEquals(identities.size, identities.toSet().size)
    }

    @Test
    fun scrollIndexOfAPage_namesItsChapterAndStartChar() {
        assertEquals(
            ScrollIndex(index = 1, innerIndex = 0, char = 120),
            twoChapters.pages[3].scrollIndex(),
        )
    }

    @Test
    fun pageWithoutDrawnText_reportsThePageStartAsThePositionToRemember() {
        val page = twoChapters.pages[1]

        assertEquals(100, page.firstLine().startChar)
        assertEquals(101, page.firstLine().endChar)
        assertEquals(100, page.lastLine().startChar)
        assertEquals(0, page.firstLine().index)
        assertEquals(0, page.firstLine().top)
    }

    @Test
    fun emptyDocument_hasNoPagesAndOpensTheFirstPage() {
        assertTrue(ReaderDocument.Empty.isEmpty)
        assertNull(ReaderDocument.Empty.indexOfPage(0, 0))
        assertEquals(0, ReaderDocument.Empty.indexOfPage(ScrollIndex(0, 0, 0)))
    }
}
