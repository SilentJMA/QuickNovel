package com.lagradost.quicknovel.cover

import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The byte rules of [intakeDecision] and [sniffCoverFormat], driven only by fixtures that are
 * byte-for-byte what an image encoder writes, plus the boundary at [MAX_COVER_BYTES].
 */
class CoverIntakeTest {

    private val png = decoded(PNG_1x1)
    private val jpeg = decoded(JPEG_1x1)
    private val gif = decoded(GIF_1x1)
    private val webp = decoded(WEBP_1x1)
    private val wav = decoded(WAV_PCM)

    @Test
    fun everyAcceptedFormatIsSniffedFromItsOwnMagicBytes() {
        assertSame(CoverFormat.Png, sniffCoverFormat(png))
        assertSame(CoverFormat.Jpeg, sniffCoverFormat(jpeg))
        assertSame(CoverFormat.Gif, sniffCoverFormat(gif))
        assertSame(CoverFormat.Webp, sniffCoverFormat(webp))
    }

    @Test
    fun aGifUnderAPngNameIsStillGif() {
        val gifBytesUnderAPngName = gif

        assertSame(CoverFormat.Gif, sniffCoverFormat(gifBytesUnderAPngName))
        assertNotEquals(CoverFormat.Png, sniffCoverFormat(gifBytesUnderAPngName))
        assertNull(intakeDecision(gifBytesUnderAPngName))
        assertTrue(coverFileName(7).endsWith(".img"))
    }

    @Test
    fun bothGifVersionsAreAccepted() {
        assertSame(CoverFormat.Gif, sniffCoverFormat(decoded(GIF_87A_1x1)))
        assertSame(CoverFormat.Gif, sniffCoverFormat(gif))
    }

    @Test
    fun aRiffContainerThatIsNotWebpIsNotAnImage() {
        assertTrue(wav.size > 12)
        assertEquals("RIFF", String(wav.copyOfRange(0, 4), Charsets.US_ASCII))
        assertEquals("WAVE", String(wav.copyOfRange(8, 12), Charsets.US_ASCII))
        assertNull(sniffCoverFormat(wav))
        assertSame(CoverRejection.NotAnImage, intakeDecision(wav))
    }

    @Test
    fun textIsNotAnImage() {
        val text = "not an image, just a sentence about a cover\n".toByteArray()

        assertNull(sniffCoverFormat(text))
        assertSame(CoverRejection.NotAnImage, intakeDecision(text))
    }

    @Test
    fun noBytesIsNotAnImage() {
        val empty = ByteArray(0)

        assertNull(sniffCoverFormat(empty))
        assertSame(CoverRejection.NotAnImage, intakeDecision(empty))
    }

    @Test
    fun aPrefixShorterThanItsMagicIsNotAnImage() {
        assertNull(sniffCoverFormat(png.copyOfRange(0, pngMagicLength - 1)))
        assertNull(sniffCoverFormat(jpeg.copyOfRange(0, 2)))
        assertNull(sniffCoverFormat(webp.copyOfRange(0, 11)))
    }

    @Test
    fun theSizeCapIsEightMebibytes() {
        assertEquals(8 * 1024 * 1024, MAX_COVER_BYTES)
    }

    @Test
    fun oneByteOverTheCapIsTooLarge() {
        val over = padded(png, MAX_COVER_BYTES + 1)

        assertSame(CoverRejection.TooLarge, intakeDecision(over))
        assertSame(CoverFormat.Png, sniffCoverFormat(over))
    }

    @Test
    fun exactlyTheCapIsAccepted() {
        val largest = padded(png, MAX_COVER_BYTES)
        val justUnder = padded(webp, MAX_COVER_BYTES - 1)

        assertEquals(MAX_COVER_BYTES, largest.size)
        assertNull(intakeDecision(largest))
        assertNull(intakeDecision(justUnder))
    }

    @Test
    fun theSizeIsDecidedBeforeTheFormat() {
        val oversizedText = padded("not an image".toByteArray(), MAX_COVER_BYTES + 1)
        val oversizedZeros = ByteArray(MAX_COVER_BYTES + 1)

        assertNull(sniffCoverFormat(oversizedText))
        assertSame(CoverRejection.TooLarge, intakeDecision(oversizedText))
        assertSame(CoverRejection.TooLarge, intakeDecision(oversizedZeros))
    }

    @Test
    fun intakeNeverReportsUnreadable() {
        val cases = listOf(png, jpeg, gif, webp, wav, ByteArray(0), padded(png, MAX_COVER_BYTES + 1))

        for (bytes in cases) {
            assertNotEquals(CoverRejection.Unreadable, intakeDecision(bytes))
        }
    }

    @Test
    fun theFileNameIsTheBookIdWithImgSuffix() {
        assertEquals("478725863.img", coverFileName(478725863))
        assertEquals("0.img", coverFileName(0))
        assertEquals("-1642186966.img", coverFileName(-1642186966))
    }

    @Test
    fun theFileNameIsOnePathSegment() {
        for (bookId in listOf(Int.MIN_VALUE, -1, 0, 1, Int.MAX_VALUE)) {
            val name = coverFileName(bookId)

            assertTrue(bookId.toString(), name.startsWith("$bookId.img"))
            assertTrue(bookId.toString(), !name.contains('/'))
            assertTrue(bookId.toString(), !name.contains('\\'))
            assertTrue(bookId.toString(), !name.contains(".."))
            assertTrue(bookId.toString(), !name.contains(':'))
        }
    }

    @Test
    fun twoBookIdsNeverShareAFileName() {
        assertNotEquals(coverFileName(1), coverFileName(11))
        assertNotEquals(coverFileName(11), coverFileName(111))
    }

    private fun decoded(base64: String): ByteArray = Base64.getDecoder().decode(base64)

    /** The fixture with trailing zero bytes, so a real signature sits on an exact byte count. */
    private fun padded(bytes: ByteArray, size: Int): ByteArray {
        val result = ByteArray(size)
        bytes.copyInto(result, endIndex = minOf(bytes.size, size))
        return result
    }

    private companion object {
        const val pngMagicLength = 8

        /** Complete 1x1 files as an encoder emits them, so the fixtures cannot drift from real bytes. */
        const val PNG_1x1 =
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAIAAACQd1PeAAAADElEQVR4nGM4IWcDAALUASNyYth2" +
                "AAAAAElFTkSuQmCC"

        const val JPEG_1x1 =
            "/9j/4AAQSkZJRgABAQAAAQABAAD/2wBDAAgGBgcGBQgHBwcJCQgKDBQNDAsLDBkSEw8UHRofHh0a" +
                "HBwgJC4nICIsIxwcKDcpLDAxNDQ0Hyc5PTgyPC4zNDL/2wBDAQkJCQwLDBgNDRgyIRwhMjIyMjIy" +
                "MjIyMjIyMjIyMjIyMjIyMjIyMjIyMjIyMjIyMjIyMjIyMjIyMjIyMjIyMjL/wAARCAABAAEDASIA" +
                "AhEBAxEB/8QAHwAAAQUBAQEBAQEAAAAAAAAAAAECAwQFBgcICQoL/8QAtRAAAgEDAwIEAwUFBAQA" +
                "AAF9AQIDAAQRBRIhMUEGE1FhByJxFDKBkaEII0KxwRVS0fAkM2JyggkKFhcYGRolJicoKSo0NTY3" +
                "ODk6Q0RFRkdISUpTVFVWV1hZWmNkZWZnaGlqc3R1dnd4eXqDhIWGh4iJipKTlJWWl5iZmqKjpKWm" +
                "p6ipqrKztLW2t7i5usLDxMXGx8jJytLT1NXW19jZ2uHi4+Tl5ufo6erx8vP09fb3+Pn6/8QAHwEA" +
                "AwEBAQEBAQEBAQAAAAAAAAECAwQFBgcICQoL/8QAtREAAgECBAQDBAcFBAQAAQJ3AAECAxEEBSEx" +
                "BhJBUQdhcRMiMoEIFEKRobHBCSMzUvAVYnLRChYkNOEl8RcYGRomJygpKjU2Nzg5OkNERUZHSElK" +
                "U1RVVldYWVpjZGVmZ2hpanN0dXZ3eHl6goOEhYaHiImKkpOUlZaXmJmaoqOkpaanqKmqsrO0tba3" +
                "uLm6wsPExcbHyMnK0tPU1dbX2Nna4uPk5ebn6Onq8vP09fb3+Pn6/9oADAMBAAIRAxEAPwDk6KKK" +
                "4z9KP//Z"

        const val GIF_1x1 = "R0lGODlhAQABAIEAAMgePAAAAAAAAAAAACwAAAAAAQABAAAIBAABBAQAOw=="

        const val GIF_87A_1x1 = "R0lGODdhAQABAIEAAMgePAAAAAAAAAAAACwAAAAAAQABAAAIBAABBAQAOw=="

        const val WEBP_1x1 =
            "UklGRjgAAABXRUJQVlA4ICwAAACQAQCdASoBAAEAAUAmJaACdLoAA5gA/vD6K67xaUa/+8Z//cZ/" +
                "/cZ/7uAAAA=="

        const val WAV_PCM = "UklGRiYAAABXQVZFZm10IBAAAAABAAEAQB8AAEAfAAABAAgAZGF0YQIAAACAgA=="
    }
}
