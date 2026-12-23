package com.lagradost.quicknovel.epub.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class EpubArchiveValidatorTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun conformantArchiveHasNoViolation() {
        val violations = validate(write(entries()))

        assertTrue(violations.toString(), violations.isEmpty())
    }

    @Test
    fun mimetypeMustBeTheFirstEntry() {
        assertSingleViolation(validate(write(entries(), mimetypeFirst = false)), "first entry")
    }

    @Test
    fun mimetypeMustBeStored() {
        assertSingleViolation(validate(write(entries(), storeMimetype = false)), "compressed")
    }

    @Test
    fun mimetypeMustCarryTheEpubMediaType() {
        val entries = entries().apply { this["mimetype"] = "application/zip".toByteArray() }

        assertSingleViolation(validate(write(entries)), "application/epub+zip")
    }

    @Test
    fun containerIsRequired() {
        assertSingleViolation(validate(write(entries(withContainer = false))), "META-INF/container.xml")
    }

    @Test
    fun containerMustPointAtAnExistingPackage() {
        val entries = entries().apply {
            this["META-INF/container.xml"] = container("OEBPS/absent.opf").toByteArray()
        }

        assertSingleViolation(validate(write(entries)), "OEBPS/absent.opf")
    }

    @Test
    fun packageMustDeclareLanguage() {
        val packageDocument = conformantPackage.replace("    <dc:language>en</dc:language>\n", "")

        assertSingleViolation(validate(write(entries(packageDocument = packageDocument))), "dc:language")
    }

    @Test
    fun spineDocumentMustBeWellFormed() {
        val entries = entries().apply {
            this["OEBPS/chapter0.html"] =
                "<html xmlns=\"http://www.w3.org/1999/xhtml\">\u0001</html>".toByteArray()
        }

        assertSingleViolation(validate(write(entries)), "not well-formed XML")
    }

    @Test
    fun spineMustHoldAtLeastOneItemref() {
        val packageDocument = conformantPackage.replace(
            "    <itemref idref=\"chapter0\"/>\n",
            "",
        )

        assertSingleViolation(validate(write(entries(packageDocument = packageDocument))), "no itemref")
    }

    @Test
    fun packageMustDeclareVersionTwo() {
        val packageDocument = conformantPackage.replace("version=\"2.0\"", "version=\"3.0\"")

        assertSingleViolation(validate(write(entries(packageDocument = packageDocument))), "version")
    }

    @Test
    fun uniqueIdentifierMustResolve() {
        val packageDocument = conformantPackage.replace("unique-identifier=\"BookId\"", "unique-identifier=\"Other\"")

        assertSingleViolation(validate(write(entries(packageDocument = packageDocument))), "unique-identifier")
    }

    @Test
    fun spineIdrefMustBeInTheManifest() {
        val packageDocument = conformantPackage.replace("idref=\"chapter0\"", "idref=\"chapter9\"")

        assertSingleViolation(validate(write(entries(packageDocument = packageDocument))), "chapter9")
    }

    @Test
    fun manifestHrefMustBeInTheArchive() {
        assertSingleViolation(validate(write(entries(withStylesheet = false))), "style.css")
    }

    @Test
    fun manifestMustDeclareAnNcxItem() {
        val packageDocument = conformantPackage.replace(
            "    <item id=\"ncx\" href=\"toc.ncx\" media-type=\"application/x-dtbncx+xml\"/>\n",
            "",
        )

        assertSingleViolation(validate(write(entries(packageDocument = packageDocument))), "NCX")
    }

    @Test
    fun spineMustReferenceTheNcx() {
        val packageDocument = conformantPackage.replace("<spine toc=\"ncx\">", "<spine>")

        assertSingleViolation(validate(write(entries(packageDocument = packageDocument))), "toc")
    }

    @Test
    fun spineItemMustBeXhtml() {
        val packageDocument = conformantPackage.replace(
            "    <item id=\"chapter0\" href=\"chapter0.html\" media-type=\"application/xhtml+xml\"/>",
            "    <item id=\"chapter0\" href=\"chapter0.html\" media-type=\"text/html\"/>",
        )

        assertSingleViolation(validate(write(entries(packageDocument = packageDocument))), "XHTML")
    }

    @Test
    fun coverMetaMustResolveToItsItem() {
        val packageDocument = conformantPackage.replace("content=\"cover-image\"", "content=\"cover-absent\"")

        assertSingleViolation(validate(write(entries(packageDocument = packageDocument))), "cover-absent")
    }

    @Test
    fun coverItemMustBeAnImage() {
        val packageDocument = conformantPackage.replace(
            "    <item id=\"cover-image\" href=\"cover.jpg\" media-type=\"image/jpeg\"/>",
            "    <item id=\"cover-image\" href=\"cover.jpg\" media-type=\"text/css\"/>",
        )

        assertSingleViolation(validate(write(entries(packageDocument = packageDocument))), "not an image")
    }

    @Test
    fun fileThatIsNotAZipIsOneViolation() {
        val file = File(folder.root, "book.epub").apply { writeText("definitely not a zip") }

        assertSingleViolation(validate(file), "zip")
    }

    private fun validate(file: File): List<String> = validateEpubArchive(file)

    private fun assertSingleViolation(violations: List<String>, fragment: String) {
        assertEquals(violations.toString(), 1, violations.size)
        assertTrue(violations.toString(), violations.single().contains(fragment))
    }

    private fun entries(
        packageDocument: String = conformantPackage,
        withContainer: Boolean = true,
        withStylesheet: Boolean = true,
    ): LinkedHashMap<String, ByteArray> {
        val entries = linkedMapOf<String, ByteArray>(
            "mimetype" to "application/epub+zip".toByteArray(),
            "OEBPS/content.opf" to packageDocument.toByteArray(),
            "OEBPS/toc.ncx" to "<ncx xmlns=\"http://www.daisy.org/z3986/2005/ncx/\"/>".toByteArray(),
            "OEBPS/chapter0.html" to "<html xmlns=\"http://www.w3.org/1999/xhtml\"/>".toByteArray(),
            "OEBPS/cover.jpg" to byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte()),
        )
        if (withContainer) entries["META-INF/container.xml"] = container("OEBPS/content.opf").toByteArray()
        if (withStylesheet) entries["OEBPS/style.css"] = "body { margin: 0; }".toByteArray()
        return entries
    }

    private fun write(
        entries: Map<String, ByteArray>,
        mimetypeFirst: Boolean = true,
        storeMimetype: Boolean = true,
    ): File {
        val file = File(folder.root, "book.epub")
        ZipOutputStream(file.outputStream()).use { zip ->
            val mimetype = entries.entries.single { it.key == "mimetype" }
            val others = entries.entries.filter { it.key != "mimetype" }
            val ordered = if (mimetypeFirst) listOf(mimetype) + others else others + mimetype
            for ((path, bytes) in ordered) {
                val entry = ZipEntry(path)
                if (path == "mimetype" && storeMimetype) {
                    entry.method = ZipEntry.STORED
                    entry.size = bytes.size.toLong()
                    entry.crc = CRC32().apply { update(bytes) }.value
                }
                zip.putNextEntry(entry)
                zip.write(bytes)
                zip.closeEntry()
            }
        }
        return file
    }

    private fun container(packagePath: String): String = """<?xml version="1.0"?>
        |<container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
        |  <rootfiles>
        |    <rootfile full-path="$packagePath" media-type="application/oebps-package+xml"/>
        |  </rootfiles>
        |</container>
    """.trimMargin()

    private val conformantPackage: String = """<?xml version="1.0" encoding="utf-8"?>
        |<package xmlns="http://www.idpf.org/2007/opf" version="2.0" unique-identifier="BookId">
        |  <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
        |    <dc:title>Title</dc:title>
        |    <dc:identifier id="BookId">urn:uuid:00000000-0000-5000-8000-000000000000</dc:identifier>
        |    <dc:language>en</dc:language>
        |    <meta name="cover" content="cover-image"/>
        |  </metadata>
        |  <manifest>
        |    <item id="ncx" href="toc.ncx" media-type="application/x-dtbncx+xml"/>
        |    <item id="chapter0" href="chapter0.html" media-type="application/xhtml+xml"/>
        |    <item id="cover-image" href="cover.jpg" media-type="image/jpeg"/>
        |    <item id="style" href="style.css" media-type="text/css"/>
        |  </manifest>
        |  <spine toc="ncx">
        |    <itemref idref="chapter0"/>
        |  </spine>
        |</package>
    """.trimMargin()
}
