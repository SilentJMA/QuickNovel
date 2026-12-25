package com.lagradost.quicknovel.epub.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EpubExportNameTest {
    @Test
    fun everyReservedCharacterBecomesOneSpace() {
        assertEquals("a b c d e f g h i j k l m n.epub", exportFileName("a|b\\c?d*e<f\"g:h>i+j[k]l/m'n", null, 1))
    }

    @Test
    fun longTitleIsCappedAtOneHundredCodePoints() {
        val name = exportFileName("x".repeat(300), "Author", 5)
        val stem = name.removeSuffix(".epub")

        assertEquals(100, stem.codePointCount(0, stem.length))
        assertTrue(name.endsWith(".epub"))
    }

    @Test
    fun longTitleOfAstralCharactersIsNotSplit() {
        val stem = exportFileName("📚".repeat(150), null, 5).removeSuffix(".epub")

        assertEquals(100, stem.codePointCount(0, stem.length))
        assertEquals(stem, String(stem.toByteArray(Charsets.UTF_8), Charsets.UTF_8))
    }

    @Test
    fun blankAuthorLeavesTheTitleAlone() {
        assertEquals("Dune.epub", exportFileName("Dune", null, 1))
        assertEquals("Dune.epub", exportFileName("Dune", "", 1))
        assertEquals("Dune.epub", exportFileName("Dune", "   ", 1))
    }

    @Test
    fun authorJoinsTheTitleWithAHyphen() {
        assertEquals("Dune - Frank Herbert.epub", exportFileName("Dune", "Frank Herbert", 1))
    }

    @Test
    fun blankTitleFallsBackToTheId() {
        assertEquals("42.epub", exportFileName("   ", null, 42))
        assertEquals("42 - Frank Herbert.epub", exportFileName("|", "Frank Herbert", 42))
    }

    @Test
    fun existingEpubSuffixIsNotDoubled() {
        assertEquals("Dune.epub", exportFileName("Dune.epub", null, 1))
        assertEquals("Dune.epub", exportFileName("Dune.EPUB", null, 1))

        val withAuthor = exportFileName("Dune.epub", "Frank Herbert", 1)

        assertTrue(withAuthor.endsWith(".epub"))
        assertFalse(withAuthor.endsWith(".epub.epub"))
    }

    @Test
    fun onlyReservedCharactersFallsBackToTheId() {
        assertEquals("7.epub", exportFileName("|\\?*<:\"+[]/'", null, 7))
    }

    @Test
    fun chapterAndSourceJoinTheTitle() {
        assertEquals(
            "Solo Leveling - 300 - NovelFull.epub",
            chapterSourceExportFileName("Solo Leveling", 300, "NovelFull", 1),
        )
        assertEquals(
            "Solo Leveling - 300 - NovelFull",
            chapterSourceExportFileStem("Solo Leveling", 300, "NovelFull", 1),
        )
    }

    @Test
    fun anUnknownChapterOrSourceIsLeftOut() {
        assertEquals("Solo Leveling - NovelFull.epub", chapterSourceExportFileName("Solo Leveling", null, "NovelFull", 1))
        assertEquals("Solo Leveling - NovelFull.epub", chapterSourceExportFileName("Solo Leveling", 0, "NovelFull", 1))
        assertEquals("Solo Leveling - 300.epub", chapterSourceExportFileName("Solo Leveling", 300, null, 1))
        assertEquals("Solo Leveling - 300.epub", chapterSourceExportFileName("Solo Leveling", 300, "  ", 1))
        assertEquals("Solo Leveling.epub", chapterSourceExportFileName("Solo Leveling", null, null, 1))
    }

    @Test
    fun theSourceIsSanitizedLikeTheTitle() {
        assertEquals(
            "Dune - 12 - A B C.epub",
            chapterSourceExportFileName("Dune", 12, "A|B/C", 1),
        )
    }

    @Test
    fun theTitleGivesUpTheRoomTheChapterAndSourceNeed() {
        val name = chapterSourceExportFileName("x".repeat(300), 300, "NovelFull", 5)

        assertTrue(name, name.endsWith(" - 300 - NovelFull.epub"))
        assertEquals("x".repeat(100 - " - 300 - NovelFull".length), name.removeSuffix(" - 300 - NovelFull.epub"))
    }

    @Test
    fun anEmptyTitleFallsBackToTheIdAndKeepsTheChapterAndSource() {
        assertEquals("42 - 300 - NovelFull.epub", chapterSourceExportFileName("|", 300, "NovelFull", 42))
        assertEquals("42 - 300 - NovelFull.epub", chapterSourceExportFileName("   ", 300, "NovelFull", 42))
        assertEquals("42 - NovelFull.epub", chapterSourceExportFileName("", null, "NovelFull", 42))
    }

    @Test
    fun anEpubSuffixOnTheTitleIsNotDoubled() {
        assertEquals("Dune - 300 - NovelFull.epub", chapterSourceExportFileName("Dune.epub", 300, "NovelFull", 1))
        assertEquals("Dune - 300 - NovelFull.epub", chapterSourceExportFileName("Dune.EPUB", 300, "NovelFull", 1))
    }

    @Test
    fun everyChapterAndSourceNameEndsInOneEpubAndCarriesNoSeparator() {
        val names = listOf(
            chapterSourceExportFileName("../../etc/passwd", 12, "a/b\\c", 1),
            chapterSourceExportFileName("x".repeat(300), 123456, "y".repeat(300), 1),
            chapterSourceExportFileName("Dune.epub", 1, "NovelFull.epub", 1),
            chapterSourceExportFileName("", null, null, 9),
        )

        for (name in names) {
            assertFalse(name, name.contains('/'))
            assertFalse(name, name.contains('\\'))
            assertTrue(name, name.endsWith(".epub"))
            assertFalse(name, name.endsWith(".epub.epub"))
            assertTrue(name, name.length > ".epub".length)
        }
    }

    @Test
    fun everyNameEndsInOneEpubAndCarriesNoSeparator() {
        val names = listOf(
            exportFileName("../../etc/passwd", null, 1),
            exportFileName("a/b\\c", "d/e", 1),
            exportFileName("x".repeat(300), "y".repeat(300), 1),
            exportFileName("Dune.epub", null, 1),
            exportFileName("", "", 9),
        )

        for (name in names) {
            assertFalse(name, name.contains('/'))
            assertFalse(name, name.contains('\\'))
            assertTrue(name, name.endsWith(".epub"))
            assertFalse(name, name.endsWith(".epub.epub"))
            assertTrue(name, name.length > ".epub".length)
        }
    }
}
