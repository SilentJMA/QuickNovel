package com.lagradost.quicknovel.ui.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Which picture a tap opens. A page reports the box its layout drew for each image, in page pixels,
 * so a tap inside that box opens the picture and a tap on the text around it stays the reader's.
 */
class ReaderImageTest {

    private val picture = ReaderImage(
        source = "OEBPS/Images/plate-1.jpg",
        left = 40f,
        top = 120f,
        right = 640f,
        bottom = 900f,
    )

    /** A second, smaller picture lower down the same page, clear of the first. */
    private val footer = ReaderImage(
        source = "OEBPS/Images/plate-2.jpg",
        left = 40f,
        top = 1000f,
        right = 320f,
        bottom = 1100f,
    )

    @Test
    fun aTapInsideThePictureOpensIt() {
        assertEquals(picture, imageHit(listOf(picture, footer), 300f, 400f))
    }

    @Test
    fun aTapOnTheEdgeOfThePictureOpensIt() {
        assertEquals(picture, imageHit(listOf(picture), 40f, 120f))
        assertEquals(picture, imageHit(listOf(picture), 640f, 900f))
    }

    @Test
    fun aTapOnTheTextAroundThePictureOpensNothing() {
        assertNull(imageHit(listOf(picture, footer), 300f, 950f))
        assertNull(imageHit(listOf(picture), 700f, 400f))
    }

    @Test
    fun aPageWithoutPicturesOpensNothing() {
        assertNull(imageHit(emptyList(), 300f, 400f))
    }

    @Test
    fun theFirstPictureUnderTheTapWinsWhenBoxesMeet() {
        val overlap = footer.copy(top = 800f)
        assertEquals(picture, imageHit(listOf(picture, overlap), 300f, 850f))
    }

    @Test
    fun aPageAnswersForThePicturesItWasGiven() {
        val page = ReaderPage(
            chapter = 3,
            startChar = 0,
            endChar = 400,
            title = null,
            body = null,
            notice = null,
            titleGap = 0,
            innerIndexFor = { 0 },
            images = listOf(picture, footer),
        )

        assertEquals(picture, page.imageAt(300f, 400f))
        assertNull(page.imageAt(300f, 960f))
    }

    @Test
    fun aPageBuiltWithoutPicturesReportsNone() {
        val page = readerPage(PageSpan(0, 0, 100))

        assertTrue(page.images.isEmpty())
        assertNull(page.imageAt(10f, 10f))
    }
}
