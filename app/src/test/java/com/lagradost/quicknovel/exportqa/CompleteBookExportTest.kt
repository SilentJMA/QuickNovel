package com.lagradost.quicknovel.exportqa

import com.lagradost.quicknovel.epub.export.EpubExportResult
import com.lagradost.quicknovel.epub.export.EpubExportSource
import com.lagradost.quicknovel.epub.export.epubMetadataOf
import com.lagradost.quicknovel.epub.export.exportIdentifier
import com.lagradost.quicknovel.epub.export.validateEpubArchive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.util.zip.ZipEntry

private val completeTitles = listOf("Arrival", "The Long Stair", "What the Clock Knew")

class CompleteBookExportTest {
    @get:Rule
    val folder = TemporaryFolder()

    private lateinit var book: BookOnDisk
    private lateinit var source: EpubExportSource
    private lateinit var result: EpubExportResult
    private lateinit var archive: EpubArchive

    @Before
    fun exportTheCompleteBook() {
        book = BookOnDisk(folder.newFolder("complete"))
        completeTitles.forEachIndexed { index, title -> book.chapter(index, title) }
        source = book.source(cover = book.cover())
        result = book.export(source)
        archive = EpubArchive(book.savedFile)
    }

    @After
    fun closeArchive() {
        archive.close()
    }

    @Test
    fun aCoveredThreeChapterBookSavesEveryChapter() {
        assertEquals(EpubExportResult.Saved("qa-export.epub", 3, 3), result)
        assertTrue("the saved file exists", book.savedFile.isFile)
    }

    @Test
    fun theValidatorFindsNoViolationInTheSavedFile() {
        assertEquals(emptyList<String>(), validateEpubArchive(book.savedFile))
    }

    @Test
    fun mimetypeIsTheFirstEntryAndStored() {
        assertEquals("mimetype", archive.firstEntry.name)
        assertEquals(ZipEntry.STORED, archive.firstEntry.method)
        assertEquals(QA_EPUB_MEDIA_TYPE, archive.text("mimetype"))
    }

    @Test
    fun containerNamesThePackageDocumentTheArchiveHolds() {
        assertEquals("OEBPS/content.opf", archive.packagePath())
        assertTrue("the package document is in the archive", archive.packagePath() in archive.paths)
        assertEquals("2.0", archive.packageVersion())
    }

    @Test
    fun packageDocumentCarriesIdentifierTitleLanguageAndAuthor() {
        assertEquals(QA_TITLE, archive.metadataText("title"))
        assertEquals(exportIdentifier(QA_API, QA_TITLE, QA_AUTHOR), archive.metadataText("identifier"))
        assertEquals(epubMetadataOf(source).language, archive.metadataText("language"))
        assertTrue(
            "the language is a short ISO 639 code, not a blank",
            archive.metadataText("language").orEmpty().matches(Regex("[a-z]{2,3}")),
        )
        assertEquals(listOf(QA_AUTHOR), archive.metadata("creator").map { it.textContent.trim() })
    }

    @Test
    fun uniqueIdentifierResolvesToAVersionFiveUuid() {
        val value = archive.metadata("identifier")
            .firstOrNull { it.getAttribute("id") == archive.uniqueIdentifier() }
            ?.textContent
            ?.trim()
            .orEmpty()

        assertTrue(
            "the unique-identifier names a declared UUID of version 5, not '$value'",
            value.matches(Regex("[0-9a-f]{8}-[0-9a-f]{4}-5[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}")),
        )
    }

    @Test
    fun manifestDeclaresTheNcxAndTheSpineReferencesIt() {
        val ncx = archive.manifestItems().single { it.getAttribute("media-type") == "application/x-dtbncx+xml" }

        assertEquals("toc.ncx", ncx.getAttribute("href"))
        assertTrue("the NCX is in the archive", archive.manifestHref(ncx.getAttribute("id")) in archive.paths)
        assertEquals(ncx.getAttribute("id"), archive.spineTocId())
        assertTrue(
            "the NCX names every chapter",
            completeTitles.all { title -> title in archive.text("OEBPS/toc.ncx") },
        )
    }

    @Test
    fun coverMetaResolvesToAnImageItemTheArchiveHolds() {
        assertNotNull("the package declares a cover meta", archive.coverMetaId())
        val item = archive.manifestItem(archive.coverMetaId().orEmpty())

        assertTrue("the cover item is an image", item.getAttribute("media-type").startsWith("image/"))
        assertEquals("cover.jpg", item.getAttribute("href"))
        assertTrue("the cover bytes are in the archive", archive.manifestHref(item.getAttribute("id")) in archive.paths)
    }

    @Test
    fun spineFollowsChapterOrder() {
        assertEquals(listOf("chapter0", "chapter1", "chapter2"), archive.spineIdrefs())
        assertEquals(
            listOf("OEBPS/chapter0.html", "OEBPS/chapter1.html", "OEBPS/chapter2.html"),
            archive.spineHrefs(),
        )
    }

    @Test
    fun readerRecoversTheTitlesInReadingOrder() {
        val epub = archive.readBook()

        assertEquals("2.0", epub.version)
        assertEquals(completeTitles, epub.tableOfContents.tocReferences.map { it.title })
        assertEquals(completeTitles.size, epub.spine.spineReferences.size)
    }

    @Test
    fun readerRecoversTheMetadataAndTheCoverImage() {
        val epub = archive.readBook()

        assertEquals(QA_TITLE, epub.metadata.firstTitle.trim())
        assertEquals(listOf(QA_AUTHOR), epub.metadata.authors.map { "${it.firstname} ${it.lastname}".trim() })
        assertEquals(archive.metadataText("language"), epub.metadata.language)
        assertNotNull("the reader recovers a cover image", epub.coverImage)
        assertEquals("image/jpeg", epub.coverImage?.mediaType?.name)
    }

    @Test
    fun readerSeesEachChapterAsItsOwnXhtmlDocument() {
        val epub = archive.readBook()

        val documents = epub.spine.spineReferences.map { reference -> reference.resource.data.toString(Charsets.UTF_8) }
        documents.forEachIndexed { index, document ->
            val title = completeTitles[index]
            assertTrue("chapter $index is XHTML", document.startsWith("<?xml") && document.contains("xmlns=\"http://www.w3.org/1999/xhtml\""))
            assertTrue("chapter $index carries its own title", document.contains("<title>$title</title>"))
            assertTrue("chapter $index carries its own body", document.contains("Text of $title."))
        }
    }
}
