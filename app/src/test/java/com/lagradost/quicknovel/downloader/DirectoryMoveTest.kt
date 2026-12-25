package com.lagradost.quicknovel.downloader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DirectoryMoveTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun filesAreMovedAndTheSourceIsGone() {
        val from = folder.newFolder("old")
        val to = File(folder.root, "new")
        File(from, "local_epub.epub").writeText("book")
        File(from, "poster.jpg").writeBytes(byteArrayOf(1, 2, 3))

        assertTrue(moveDirectory(from = from, to = to))

        assertEquals("book", File(to, "local_epub.epub").readText())
        assertEquals(3, File(to, "poster.jpg").length().toInt())
        assertFalse("the book is not left behind", from.exists())
    }

    @Test
    fun nestedFilesAreMovedToo() {
        val from = folder.newFolder("old")
        val to = File(folder.root, "new")
        File(from, "chapter").mkdirs()
        File(File(from, "chapter"), "1.txt").writeText("text")

        assertTrue(moveDirectory(from = from, to = to))

        assertEquals("text", File(File(to, "chapter"), "1.txt").readText())
        assertFalse(from.exists())
    }

    @Test
    fun aFileAlreadyInTheDestinationIsKept() {
        val from = folder.newFolder("old")
        val to = folder.newFolder("new")
        File(from, "local_epub.epub").writeText("old book")
        File(to, "local_epub.epub").writeText("new book")

        assertTrue(moveDirectory(from = from, to = to))

        assertEquals("the destination wins", "new book", File(to, "local_epub.epub").readText())
        assertFalse(from.exists())
    }

    @Test
    fun aMissingSourceHasNothingToMove() {
        val from = File(folder.root, "never-downloaded")
        val to = File(folder.root, "new")

        assertTrue(moveDirectory(from = from, to = to))

        assertFalse("no empty directory is created", to.exists())
    }

    @Test
    fun theSameDirectoryIsLeftAlone() {
        val from = folder.newFolder("book")
        File(from, "local_epub.epub").writeText("book")

        assertFalse(moveDirectory(from = from, to = from))

        assertEquals("book", File(from, "local_epub.epub").readText())
    }

    @Test
    fun aDestinationInsideTheSourceIsLeftAlone() {
        val from = folder.newFolder("book")
        val to = File(from, "author/book")
        File(from, "local_epub.epub").writeText("book")

        assertFalse(moveDirectory(from = from, to = to))

        assertEquals("book", File(from, "local_epub.epub").readText())
    }
}
