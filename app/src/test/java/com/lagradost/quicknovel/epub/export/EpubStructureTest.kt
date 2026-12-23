package com.lagradost.quicknovel.epub.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.w3c.dom.Document
import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileNotFoundException
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import javax.xml.parsers.DocumentBuilderFactory

private const val OPF_PATH = "OEBPS/content.opf"
private const val NCX_HREF = "toc.ncx"
private const val DC_NAMESPACE = "http://purl.org/dc/elements/1.1/"
private const val OPF_NAMESPACE = "http://www.idpf.org/2007/opf"
private const val COVER_ID = "cover-image"
private const val EPUB_MIME_ENTRY = "mimetype"

private val chapterTitles = listOf("Arrival", "The Long Stair", "What the Clock Knew")

class EpubStructureTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val fixture: ExportFixture by lazy { ExportFixture(folder.newFolder("fixture")) }

    @Test
    fun mimetypeIsTheFirstEntryAndStored() {
        val destination = saveEverything()

        ZipFile(destination).use { archive ->
            val first = archive.entries().nextElement()
            assertEquals(EPUB_MIME_ENTRY, first.name)
            assertEquals(ZipEntry.STORED, first.method)
            assertEquals("application/epub+zip", archive.read(EPUB_MIME_ENTRY))
        }
    }

    @Test
    fun archiveIsAConformantEpubContainer() {
        val violations = validateEpubArchive(saveEverything())

        assertTrue(violations.toString(), violations.isEmpty())
    }

    @Test
    fun packageDocumentDescribesTheBook() {
        val packageDocument = packageDocumentOf(saveEverything(withCover = true))

        assertEquals("2.0", packageDocument.documentElement.getAttribute("version"))
        assertEquals(FIXTURE_TITLE, packageDocument.dublinCore("title"))
        assertEquals(FIXTURE_AUTHOR, packageDocument.dublinCore("creator").trim())
        assertEquals(FIXTURE_SYNOPSIS_PLAIN, packageDocument.dublinCore("description"))
        assertEquals(
            exportIdentifier(FIXTURE_API, FIXTURE_TITLE, FIXTURE_AUTHOR),
            packageDocument.dublinCore("identifier"),
        )
        assertTrue(packageDocument.dublinCore("language").isNotBlank())
    }

    @Test
    fun coverMetaPointsAtTheEmbeddedImage() {
        val destination = saveEverything(withCover = true)
        val packageDocument = packageDocumentOf(destination)
        val coverReference = packageDocument.opfElements("meta")
            .first { it.getAttribute("name") == "cover" }
            .getAttribute("content")
        val coverItem = packageDocument.manifestItems().first { it.getAttribute("id") == coverReference }

        assertEquals(COVER_ID, coverReference)
        assertTrue(coverItem.getAttribute("media-type"), coverItem.getAttribute("media-type").startsWith("image/"))
        assertTrue(coverItem.getAttribute("href"), "OEBPS/${coverItem.getAttribute("href")}" in leafNames(destination))
    }

    @Test
    fun spineHoldsTheChaptersInReadingOrder() {
        assertEquals(chapterTitles, recoveredTitles(saveEverything()))
    }

    @Test
    fun manifestReferencesOnlyEntriesTheArchiveHolds() {
        val destination = saveEverything(withCover = true)
        val leafs = leafNames(destination)

        for (item in packageDocumentOf(destination).manifestItems()) {
            assertTrue(item.getAttribute("href"), "OEBPS/${item.getAttribute("href")}" in leafs)
        }
        assertTrue("OEBPS/$NCX_HREF" in leafs)
    }

    @Test
    fun bookWithoutAuthorOrCoverStaysConformant() {
        val source = threeChapters().copy(author = null, synopsis = null)
        val destination = File(folder.newFolder("bare"), "book.epub")

        val result = exportSelection(
            cacheDir = fixture.cacheDir,
            source = source,
            fileName = destination.name,
            openDestination = { destination.outputStream() },
        )

        assertTrue(result is EpubExportResult.Saved)
        assertTrue(validateEpubArchive(destination).isEmpty())
        assertTrue(packageDocumentOf(destination).opfElements("meta").none { it.getAttribute("name") == "cover" })
    }

    @Test
    fun partialSelectionSavesTheChaptersItHas() {
        fixture.chapter(0, "Arrival")
        fixture.chapter(1, "The Long Stair")
        fixture.chapter(3, "Dust")
        val destination = File(folder.newFolder("partial"), "book.epub")

        val result = exportSelection(
            cacheDir = fixture.cacheDir,
            source = fixture.source(),
            fileName = destination.name,
            openDestination = { destination.outputStream() },
        )

        assertEquals(EpubExportResult.Saved("book.epub", writtenChapters = 2, totalChapters = 4), result)
        assertEquals(listOf("Arrival", "The Long Stair"), recoveredTitles(destination))
        assertTrue(destination.length() > 0)
        assertEquals(emptyList<String>(), fixture.cacheEntries())
    }

    @Test
    fun emptySelectionWritesNothing() {
        val destination = File(folder.newFolder("empty"), "book.epub")
        var opened = false

        val result = exportSelection(
            cacheDir = fixture.cacheDir,
            source = fixture.source(),
            openDestination = {
                opened = true
                destination.outputStream()
            },
        )

        assertEquals(EpubExportResult.NothingToExport, result)
        assertFalse(opened)
        assertFalse(destination.exists())
        assertEquals(emptyList<String>(), fixture.cacheEntries())
    }

    @Test
    fun destinationThatCannotBeOpenedFails() {
        val destination = File(folder.newFolder("locked"), "book.epub")

        val result = exportSelection(
            cacheDir = fixture.cacheDir,
            source = threeChapters(),
            openDestination = { null },
        )

        assertFailed(result)
        assertFalse(destination.exists())
        assertEquals(emptyList<String>(), fixture.cacheEntries())
    }

    @Test
    fun destinationThatThrowsOnOpenFails() {
        val result = exportSelection(
            cacheDir = fixture.cacheDir,
            source = threeChapters(),
            openDestination = { throw FileNotFoundException("no permission") },
        )

        assertTrue((result as EpubExportResult.Failed).reason.contains("no permission"))
        assertEquals(emptyList<String>(), fixture.cacheEntries())
    }

    @Test
    fun validationFailureIsReportedBeforeTheDestinationIsOpened() {
        val destination = File(folder.newFolder("corrupt"), "book.epub").apply {
            writeBytes("keep me".toByteArray())
        }
        var opened = false

        val result = exportSelection(
            cacheDir = fixture.cacheDir,
            source = threeChapters(),
            compile = { _, _, out -> out.write("this is not a zip".toByteArray()) },
            openDestination = {
                opened = true
                destination.outputStream()
            },
        )

        assertFailed(result)
        val failure = result as EpubExportResult.Failed
        assertTrue(failure.reason.contains("not a readable zip container"))
        assertEquals(EpubExportFailure.ArchiveInvalid, failure.cause)
        assertFalse("the destination is never opened for an invalid archive", opened)
        assertEquals("keep me", destination.readText())
        assertEquals(emptyList<String>(), fixture.cacheEntries())
    }

    @Test
    fun knownChapterCountDrivesTheReportedTotal() {
        repeat(5) { index -> fixture.chapter(index, "Chapter $index") }
        val destination = File(folder.newFolder("known-total"), "book.epub")

        val result = exportSelection(
            cacheDir = fixture.cacheDir,
            source = fixture.source(knownChapterCount = 500),
            fileName = destination.name,
            openDestination = { destination.outputStream() },
        )

        assertEquals(EpubExportResult.Saved("book.epub", writtenChapters = 5, totalChapters = 500), result)
    }

    @Test
    fun coverThatIsNotAnImageIsNotEmbedded() {
        val destination = File(folder.newFolder("text-cover"), "book.epub")
        val cover = File(fixture.bookDir, "poster.jpg").apply {
            writeBytes("<html><body>Not found</body></html>".toByteArray())
        }

        val result = exportSelection(
            cacheDir = fixture.cacheDir,
            source = threeChapters().copy(coverFile = cover),
            fileName = destination.name,
            openDestination = { destination.outputStream() },
        )

        assertTrue(result is EpubExportResult.Saved)
        assertTrue(validateEpubArchive(destination).isEmpty())
        val packageDocument = packageDocumentOf(destination)
        assertTrue(packageDocument.opfElements("meta").none { it.getAttribute("name") == "cover" })
        assertTrue(packageDocument.manifestItems().none { it.getAttribute("id") == COVER_ID })
    }

    @Test
    fun failedExportLeavesTheDownloadedChaptersInPlace() {
        val source = threeChapters()
        val before = source.chaptersDir.listFiles().orEmpty().associate { it.name to it.readText() }

        exportSelection(
            cacheDir = fixture.cacheDir,
            source = source,
            compile = { _, _, out -> out.write("broken".toByteArray()) },
            openDestination = { null },
        )

        assertEquals(before, source.chaptersDir.listFiles().orEmpty().associate { it.name to it.readText() })
    }

    @Test
    fun chaptersAppearFromTheOffsetOnly() {
        fixture.chapter(0, "Before The Offset")
        fixture.chapter(2, "Arrival")
        fixture.chapter(3, "The Long Stair")
        val destination = File(folder.newFolder("offset"), "book.epub")

        exportSelection(
            cacheDir = fixture.cacheDir,
            source = fixture.source(offset = 2),
            openDestination = { destination.outputStream() },
        )

        assertEquals(listOf("Arrival", "The Long Stair"), recoveredTitles(destination))
    }

    private fun threeChapters(): EpubExportSource {
        chapterTitles.forEachIndexed { index, title -> fixture.chapter(index, title) }
        return fixture.source()
    }

    private fun saveEverything(withCover: Boolean = false): File {
        val source = threeChapters()
        val destination = File(folder.newFolder("saved"), "book.epub")
        val result = exportSelection(
            cacheDir = fixture.cacheDir,
            source = if (withCover) source.copy(coverFile = fixture.cover()) else source,
            fileName = destination.name,
            openDestination = { destination.outputStream() },
        )

        assertEquals(EpubExportResult.Saved(destination.name, chapterTitles.size, chapterTitles.size), result)
        return destination
    }

    private fun assertFailed(result: EpubExportResult) {
        assertTrue(result.toString(), result is EpubExportResult.Failed)
        assertTrue((result as EpubExportResult.Failed).reason.isNotBlank())
    }

    private fun recoveredTitles(archiveFile: File): List<String> {
        val packageDocument = packageDocumentOf(archiveFile)
        val manifest = packageDocument.manifestItems().associateBy { it.getAttribute("id") }
        ZipFile(archiveFile).use { archive ->
            return packageDocument.opfElements("itemref").map { reference ->
                val href = manifest.getValue(reference.getAttribute("idref")).getAttribute("href")
                Regex("<title>(.*?)</title>").find(archive.read("OEBPS/$href"))?.groupValues?.get(1).orEmpty()
            }
        }
    }

    private fun packageDocumentOf(archiveFile: File): Document {
        val xml = ZipFile(archiveFile).use { archive -> archive.read(OPF_PATH) }
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        return factory.newDocumentBuilder().parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))
    }

    private fun leafNames(archiveFile: File): Set<String> = ZipFile(archiveFile).use { archive ->
        archive.entries().toList().map { it.name }.toSet()
    }

    private fun Document.dublinCore(localName: String): String {
        val nodes = getElementsByTagNameNS(DC_NAMESPACE, localName)
        assertTrue("no dc:$localName in the package document", nodes.length > 0)
        return nodes.item(0).textContent
    }

    private fun Document.manifestItems(): List<Element> = opfElements("item")

    private fun Document.opfElements(localName: String): List<Element> {
        val nodes = getElementsByTagNameNS(OPF_NAMESPACE, localName)
        return (0 until nodes.length).map { nodes.item(it) as Element }
    }

    private fun ZipFile.read(path: String): String {
        val entry: ZipEntry = entries().toList().firstOrNull { it.name == path }
            ?: throw AssertionError("the archive holds no '$path' entry")
        return getInputStream(entry).use { it.readBytes().toString(Charsets.UTF_8) }
    }
}
