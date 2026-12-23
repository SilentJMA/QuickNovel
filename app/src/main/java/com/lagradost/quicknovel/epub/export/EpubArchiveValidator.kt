package com.lagradost.quicknovel.epub.export

import org.w3c.dom.Document
import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.io.StringReader
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import javax.xml.parsers.DocumentBuilderFactory

private const val MIMETYPE_PATH = "mimetype"
private const val EPUB_MEDIA_TYPE = "application/epub+zip"
private const val CONTAINER_PATH = "META-INF/container.xml"
private const val PACKAGE_VERSION = "2.0"
private const val NCX_MEDIA_TYPE = "application/x-dtbncx+xml"
private const val XHTML_MEDIA_TYPE = "application/xhtml+xml"
private const val IMAGE_MEDIA_TYPE_PREFIX = "image/"
private const val COVER_META_NAME = "cover"

// OCF 3.3: 'mimetype' is the first entry, stored uncompressed, and holds exactly 'application/epub+zip'.
fun validateEpubArchive(file: File): List<String> {
    val archive = try {
        ZipFile(file)
    } catch (_: IOException) {
        return listOf("the archive is not a readable zip container")
    }
    return archive.use { EpubArchive(it).violations() }
}

private class EpubArchive(private val archive: ZipFile) {
    private val entries: List<ZipEntry> = archive.entries().toList()
    private val paths: Set<String> = entries.mapTo(mutableSetOf()) { it.name }

    fun violations(): List<String> {
        val violations = mutableListOf<String>()
        checkMimetype(violations)
        val packagePath = containerPackagePath(violations)
        if (packagePath != null) checkPackageDocument(packagePath, violations)
        return violations
    }

    private fun checkMimetype(violations: MutableList<String>) {
        val first = entries.firstOrNull()
        if (first == null) {
            violations += "the archive holds no entry at all"
            return
        }
        if (first.name != MIMETYPE_PATH) {
            violations += "the first entry is '${first.name}', not '$MIMETYPE_PATH'"
        }
        val mimetype = entry(MIMETYPE_PATH)
        if (mimetype == null) {
            violations += "the archive holds no '$MIMETYPE_PATH' entry"
            return
        }
        if (mimetype.method != ZipEntry.STORED) {
            violations += "the '$MIMETYPE_PATH' entry is compressed"
        }
        val content = read(mimetype)?.toString(Charsets.UTF_8)
        if (content != EPUB_MEDIA_TYPE) {
            violations += "the '$MIMETYPE_PATH' entry does not hold '$EPUB_MEDIA_TYPE'"
        }
    }

    private fun containerPackagePath(violations: MutableList<String>): String? {
        val container = entry(CONTAINER_PATH)
        if (container == null) {
            violations += "'$CONTAINER_PATH' is missing"
            return null
        }
        val document = parse(container) ?: run {
            violations += "'$CONTAINER_PATH' is not well-formed XML"
            return null
        }
        val rootfile = findByLocalName(document, "rootfile").firstOrNull()
        if (rootfile == null) {
            violations += "'$CONTAINER_PATH' declares no rootfile"
            return null
        }
        val packagePath = rootfile.getAttribute("full-path")
        if (packagePath.isBlank()) {
            violations += "'$CONTAINER_PATH' declares no rootfile full-path"
            return null
        }
        if (packagePath !in paths) {
            violations += "'$CONTAINER_PATH' points at '$packagePath', which the archive does not hold"
            return null
        }
        return packagePath
    }

    private fun checkPackageDocument(packagePath: String, violations: MutableList<String>) {
        val packageEntry = entry(packagePath)
        val document = packageEntry?.let { parse(it) }
        if (document == null) {
            violations += "the package document '$packagePath' is not well-formed XML"
            return
        }
        val packageElement = document.documentElement
        if (packageElement.localName != "package") {
            violations += "the package document root is '${packageElement.nodeName}', not 'package'"
            return
        }
        val version = packageElement.getAttribute("version")
        if (version != PACKAGE_VERSION) {
            violations += "the package document declares version '$version', not '$PACKAGE_VERSION'"
        }

        val metadata = children(packageElement, "metadata")
        val items = children(packageElement, "manifest").flatMap { children(it, "item") }
        val spine = children(packageElement, "spine").firstOrNull()

        checkMetadata(packageElement, metadata, violations)
        checkManifestHrefs(packagePath, items, violations)
        checkSpine(packagePath, spine, items, violations)
        checkNcx(spine, items, violations)
        checkCover(metadata, items, violations)
    }

    private fun checkMetadata(
        packageElement: Element,
        metadata: List<Element>,
        violations: MutableList<String>,
    ) {
        val identifiers = metadata.flatMap { children(it, "identifier") }
        if (metadata.flatMap { children(it, "title") }.none { it.textContent.isNotBlank() }) {
            violations += "the package document declares no dc:title"
        }
        if (identifiers.none { it.textContent.isNotBlank() }) {
            violations += "the package document declares no dc:identifier"
        }
        if (metadata.flatMap { children(it, "language") }.none { it.textContent.isNotBlank() }) {
            violations += "the package document declares no dc:language"
        }
        val uniqueIdentifier = packageElement.getAttribute("unique-identifier")
        if (uniqueIdentifier.isBlank()) {
            violations += "the package document declares no unique-identifier"
        } else if (identifiers.none { it.getAttribute("id") == uniqueIdentifier }) {
            violations += "the unique-identifier '$uniqueIdentifier' resolves to no dc:identifier"
        }
    }

    private fun checkManifestHrefs(packagePath: String, items: List<Element>, violations: MutableList<String>) {
        val base = packagePath.substringBeforeLast('/', "")
        for (item in items) {
            val href = item.getAttribute("href")
            val reference = href.substringBefore('#')
            if (reference.isBlank()) continue
            val path = resolveEntryPath(base, reference)
            if (path !in paths) {
                violations += "the manifest href '$href' is not in the archive"
            }
        }
    }

    private fun checkSpine(
        packagePath: String,
        spine: Element?,
        items: List<Element>,
        violations: MutableList<String>,
    ) {
        if (spine == null) {
            violations += "the package document declares no spine"
            return
        }
        val itemrefs = children(spine, "itemref")
        if (itemrefs.isEmpty()) {
            violations += "the spine declares no itemref"
            return
        }
        val itemsById = items.associateBy { it.getAttribute("id") }
        val base = packagePath.substringBeforeLast('/', "")
        var resolvedXhtml = 0
        for (itemref in itemrefs) {
            val idref = itemref.getAttribute("idref")
            if (idref.isBlank()) continue
            val item = itemsById[idref]
            if (item == null) {
                violations += "the spine itemref '$idref' is not declared in the manifest"
            } else if (item.getAttribute("media-type") != XHTML_MEDIA_TYPE) {
                violations += "the spine itemref '$idref' is not an XHTML document"
            } else {
                resolvedXhtml++
                checkSpineDocument(base, item.getAttribute("href"), violations)
            }
        }
        val xhtmlItems = items.count { it.getAttribute("media-type") == XHTML_MEDIA_TYPE }
        if (resolvedXhtml == itemrefs.size && itemrefs.size > xhtmlItems) {
            violations += "the spine holds ${itemrefs.size} itemrefs but the manifest declares only $xhtmlItems XHTML document(s)"
        }
    }

    private fun checkSpineDocument(base: String, href: String, violations: MutableList<String>) {
        val reference = href.substringBefore('#')
        if (reference.isBlank()) return
        val path = resolveEntryPath(base, reference)
        val entry = entry(path)
        if (entry == null) {
            violations += "the spine document '$href' is not in the archive"
            return
        }
        if (parse(entry) == null) {
            violations += "the spine document '$href' is not well-formed XML"
        }
    }

    private fun resolveEntryPath(base: String, reference: String): String = when {
        reference.startsWith('/') -> reference.substring(1)
        base.isEmpty() -> reference
        else -> "$base/$reference"
    }

    private fun checkNcx(spine: Element?, items: List<Element>, violations: MutableList<String>) {
        val itemsById = items.associateBy { it.getAttribute("id") }
        if (items.none { it.getAttribute("media-type") == NCX_MEDIA_TYPE }) {
            violations += "the manifest declares no NCX item"
            return
        }
        val toc = spine?.getAttribute("toc").orEmpty()
        if (toc.isBlank()) {
            violations += "the spine references no NCX item through toc"
            return
        }
        if (itemsById[toc]?.getAttribute("media-type") != NCX_MEDIA_TYPE) {
            violations += "the spine toc '$toc' references no NCX item"
        }
    }

    private fun checkCover(metadata: List<Element>, items: List<Element>, violations: MutableList<String>) {
        val coverId = metadata.flatMap { children(it, "meta") }
            .firstOrNull { it.getAttribute("name") == COVER_META_NAME }
            ?.getAttribute("content")
            .orEmpty()
        if (coverId.isBlank()) return
        val coverItem = items.firstOrNull { it.getAttribute("id") == coverId }
        if (coverItem == null) {
            violations += "the cover meta '$coverId' is not declared in the manifest"
        } else if (!coverItem.getAttribute("media-type").startsWith(IMAGE_MEDIA_TYPE_PREFIX)) {
            violations += "the cover item '$coverId' is not an image"
        }
    }

    private fun entry(path: String): ZipEntry? = entries.firstOrNull { it.name == path }

    private fun read(entry: ZipEntry): ByteArray? = try {
        archive.getInputStream(entry).use { it.readBytes() }
    } catch (_: IOException) {
        null
    }

    private fun parse(entry: ZipEntry): Document? {
        val bytes = read(entry) ?: return null
        return try {
            val factory = DocumentBuilderFactory.newInstance()
            factory.isNamespaceAware = true
            factory.newDocumentBuilder().let { builder ->
                builder.setEntityResolver { _, _ -> InputSource(StringReader("")) }
                builder.parse(ByteArrayInputStream(bytes))
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun children(parent: Element, localName: String): List<Element> {
        val nodes = parent.childNodes
        return (0 until nodes.length).mapNotNull { position ->
            (nodes.item(position) as? Element)?.takeIf { it.localName == localName }
        }
    }

    private fun findByLocalName(document: Document, localName: String): List<Element> {
        val nodes = document.getElementsByTagNameNS("*", localName)
        return (0 until nodes.length).mapNotNull { nodes.item(it) as? Element }
    }
}
