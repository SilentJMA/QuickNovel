package com.lagradost.quicknovel.exportqa

import com.lagradost.quicknovel.epub.export.EpubExportResult
import com.lagradost.quicknovel.epub.export.EpubExportSource
import com.lagradost.quicknovel.epub.export.exportSelection
import me.ag2s.epublib.domain.EpubBook
import me.ag2s.epublib.epub.EpubReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.w3c.dom.Document
import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.io.Closeable
import java.io.File
import java.security.MessageDigest
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import javax.xml.parsers.DocumentBuilderFactory

internal const val QA_API = "export-qa"
internal const val QA_TITLE = "The Clockwork Garden"
internal const val QA_AUTHOR = "Ada Verne"
internal const val QA_SYNOPSIS = "<p>Gardens that keep their own time.</p>"
internal const val QA_BOOK_ID = 42
internal const val QA_EPUB_MEDIA_TYPE = "application/epub+zip"

internal val qaCoverBytes: ByteArray = byteArrayOf(
    0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0x00, 0x10, 0x4A, 0x46, 0x49, 0x46,
)

internal class BookOnDisk(root: File) {
    val chaptersDir: File = File(root, "book").apply { mkdirs() }
    val coverDir: File = File(root, "cover").apply { mkdirs() }
    val cacheDir: File = File(root, "cache").apply { mkdirs() }
    val savedFile: File = File(root, "saved.epub")

    fun chapter(index: Int, title: String, body: String = "<p>Text of $title.</p>"): File =
        File(chaptersDir, "$index.txt").apply { writeText("$title\n$body") }

    fun chapterWithoutNewline(index: Int, title: String): File =
        File(chaptersDir, "$index.txt").apply { writeText(title) }

    fun chapterFile(name: String, title: String, body: String = "<p>Text of $title.</p>"): File =
        File(chaptersDir, "$name.txt").apply { writeText("$title\n$body") }

    fun cover(name: String = "poster.jpg", bytes: ByteArray = qaCoverBytes): File =
        File(coverDir, name).apply { writeBytes(bytes) }

    fun source(
        offset: Int = 0,
        cover: File? = null,
        title: String = QA_TITLE,
        author: String? = QA_AUTHOR,
    ): EpubExportSource = EpubExportSource(
        bookId = QA_BOOK_ID,
        apiName = QA_API,
        title = title,
        author = author,
        synopsis = QA_SYNOPSIS,
        chaptersDir = chaptersDir,
        coverFile = cover,
        offset = offset,
    )

    fun cacheEntries(): List<String> = cacheDir.listFiles().orEmpty().map { it.name }.sorted()

    fun inputDigests(cover: File? = null): Map<String, String> {
        val files = chaptersDir.listFiles().orEmpty().toMutableList()
        if (cover != null && cover.isFile) files += cover
        return files.sortedBy { it.absolutePath }.associate { file ->
            file.name to MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { byte ->
                "%02x".format(byte)
            }
        }
    }

    fun export(
        source: EpubExportSource = source(),
        fileName: String = "qa-export.epub",
        destination: File = savedFile,
    ): EpubExportResult {
        val before = inputDigests(source.coverFile)
        assertEquals("the cache directory starts empty", emptyList<String>(), cacheEntries())
        val result = exportSelection(
            cacheDir = cacheDir,
            source = source,
            fileName = fileName,
            openDestination = { destination.outputStream() },
        )
        assertEquals("export must leave every chapter and cover file byte-identical", before, inputDigests(source.coverFile))
        assertEquals("export must leave no temp file in the cache directory", emptyList<String>(), cacheEntries())
        return result
    }
}

internal class EpubArchive(val file: File) : Closeable {
    private val zip = ZipFile(file)

    val entries: List<ZipEntry> = zip.entries().toList()
    val paths: List<String> = entries.map { it.name }

    val firstEntry: ZipEntry
        get() = entries.firstOrNull() ?: throw AssertionError("the archive holds no entry at all")

    fun bytes(path: String): ByteArray = zip.getInputStream(entry(path)).use { it.readBytes() }

    fun text(path: String): String = bytes(path).toString(Charsets.UTF_8)

    fun entry(path: String): ZipEntry =
        zip.getEntry(path) ?: throw AssertionError("the archive holds no '$path' entry; it holds $paths")

    fun packagePath(): String {
        val rootfile = parse(text("META-INF/container.xml")).getElementsByTagNameNS("*", "rootfile").item(0)
        assertTrue("META-INF/container.xml declares no rootfile", rootfile is Element)
        return (rootfile as Element).getAttribute("full-path")
    }

    fun packageDocument(): Document = parse(text(packagePath()))

    fun packageElement(): Element = packageDocument().documentElement

    fun packageVersion(): String = packageElement().getAttribute("version")

    fun uniqueIdentifier(): String = packageElement().getAttribute("unique-identifier")

    fun metadata(localName: String): List<Element> =
        descendants("metadata").flatMap { children(it, localName) }

    fun metadataText(localName: String): String? = metadata(localName).firstOrNull()?.textContent?.trim()

    fun manifestItems(): List<Element> = descendants("manifest").flatMap { children(it, "item") }

    fun manifestItem(id: String): Element =
        manifestItems().firstOrNull { it.getAttribute("id") == id }
            ?: throw AssertionError("the manifest declares no item with id '$id'")

    fun spineIdrefs(): List<String> =
        descendants("spine").flatMap { children(it, "itemref") }.map { it.getAttribute("idref") }

    fun spineTocId(): String? = descendants("spine").firstOrNull()?.getAttribute("toc")

    fun spineHrefs(): List<String> = spineIdrefs().map { idref -> manifestHref(idref) }

    fun manifestHref(id: String): String {
        val base = packagePath().substringBeforeLast('/', "")
        val href = manifestItem(id).getAttribute("href")
        return if (base.isEmpty()) href else "$base/$href"
    }

    fun coverMetaId(): String? =
        metadata("meta").firstOrNull { it.getAttribute("name") == "cover" }?.getAttribute("content")

    fun readBook(): EpubBook = file.inputStream().use { stream -> EpubReader().readEpub(stream) }

    private fun descendants(localName: String): List<Element> {
        val nodes = packageElement().getElementsByTagNameNS("*", localName)
        return (0 until nodes.length).mapNotNull { nodes.item(it) as? Element }
    }

    private fun children(parent: Element, localName: String): List<Element> {
        val nodes = parent.childNodes
        return (0 until nodes.length).mapNotNull { position ->
            (nodes.item(position) as? Element)?.takeIf { it.localName == localName }
        }
    }

    private fun parse(xml: String): Document = try {
        val factory = DocumentBuilderFactory.newInstance()
        factory.isNamespaceAware = true
        factory.newDocumentBuilder().parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))
    } catch (error: Exception) {
        throw AssertionError("the archive holds XML that does not parse: ${error.message}")
    }

    override fun close() {
        zip.close()
    }
}

internal class ArchiveEntry(val name: String, val stored: Boolean, val bytes: ByteArray)

internal fun readArchiveEntries(file: File): List<ArchiveEntry> = ZipFile(file).use { zip ->
    zip.entries().toList().map { entry ->
        ArchiveEntry(entry.name, entry.method == ZipEntry.STORED, zip.getInputStream(entry).readBytes())
    }
}

internal fun writeArchiveEntries(file: File, entries: List<ArchiveEntry>) {
    ZipOutputStream(file.outputStream()).use { out ->
        for (entry in entries) {
            val zipEntry = ZipEntry(entry.name)
            if (entry.stored) {
                // A STORED entry carries no compressor state, so the header must declare size and CRC up front.
                zipEntry.method = ZipEntry.STORED
                zipEntry.size = entry.bytes.size.toLong()
                zipEntry.compressedSize = entry.bytes.size.toLong()
                zipEntry.crc = CRC32().apply { update(entry.bytes) }.value
            }
            out.putNextEntry(zipEntry)
            out.write(entry.bytes)
            out.closeEntry()
        }
    }
}

internal fun sha256(file: File): String =
    MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }
