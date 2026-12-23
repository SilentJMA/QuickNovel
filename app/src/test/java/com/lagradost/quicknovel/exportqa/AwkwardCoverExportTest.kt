package com.lagradost.quicknovel.exportqa

import com.lagradost.quicknovel.epub.export.EpubExportResult
import com.lagradost.quicknovel.epub.export.validateEpubArchive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class AwkwardCoverExportTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun missingCoverFileExportsAValidBookWithoutACoverMeta() {
        val book = BookOnDisk(folder.newFolder("missing-cover"))
        book.chapter(0, "Arrival")
        val absentCover = File(book.coverDir, "absent.jpg")

        val result = book.export(book.source(cover = absentCover))

        assertEquals(EpubExportResult.Saved("qa-export.epub", 1, 1), result)
        assertFalse("the export does not create a cover file", absentCover.exists())
        EpubArchive(book.savedFile).use { archive ->
            assertNull("no cover meta is declared", archive.coverMetaId())
            assertFalse("no cover item is in the manifest", archive.manifestItems().any { it.getAttribute("id") == "cover-image" })
            assertNull("the reader recovers no cover image", archive.readBook().coverImage)
            assertEquals(emptyList<String>(), validateEpubArchive(book.savedFile))
        }
    }

    @Test
    fun coverFileThatIsNotAnImageNeverReachesTheDestination() {
        val book = BookOnDisk(folder.newFolder("text-cover"))
        book.chapter(0, "Arrival")
        val cover = book.cover("poster.txt", "this file is not an image".toByteArray(Charsets.UTF_8))

        val result = book.export(book.source(cover = cover))

        assertTrue("the export fails instead of saving a broken cover: $result", result is EpubExportResult.Failed)
        val reason = (result as EpubExportResult.Failed).reason
        assertTrue("the failure names the archive as invalid: $reason", reason.contains("not a valid EPUB"))
        assertTrue("the failure names the cover as the defect: $reason", reason.contains("cover"))
        assertFalse("no destination file is created", book.savedFile.exists())
    }

    @Test
    fun coverBytesReachTheReaderUnchanged() {
        val book = BookOnDisk(folder.newFolder("jpg-cover"))
        book.chapter(0, "Arrival")
        val cover = book.cover()

        val result = book.export(book.source(cover = cover))

        assertEquals(EpubExportResult.Saved("qa-export.epub", 1, 1), result)
        EpubArchive(book.savedFile).use { archive ->
            val image = archive.readBook().coverImage
            assertTrue("the reader recovers a cover image", image != null)
            assertEquals("OEBPS/cover.jpg", image?.href)
            assertEquals("image/jpeg", image?.mediaType?.name)
            assertEquals(
                "the cover bytes are the bytes that were written",
                qaCoverBytes.toList(),
                image?.data?.toList(),
            )
        }
    }
}
