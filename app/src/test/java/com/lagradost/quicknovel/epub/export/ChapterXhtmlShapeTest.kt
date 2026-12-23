package com.lagradost.quicknovel.epub.export

import org.junit.Assert.assertEquals
import org.junit.Test
import org.w3c.dom.Document
import org.xml.sax.InputSource
import java.io.StringReader
import java.io.ByteArrayInputStream
import javax.xml.parsers.DocumentBuilderFactory

class ChapterXhtmlShapeTest {
    @Test
    fun wellFormedBodyIsPinnedExactly() {
        assertEquals(expectedDocument("Chapter 1", "<p>Hello</p>"), chapterXhtml("Chapter 1", "<p>Hello</p>"))
    }

    @Test
    fun entitiesVoidElementsAndAttributesArePinnedExactly() {
        val body = """
            <p>A &amp; B &lt;c&gt;</p>
            <p>x
             <br />
             y</p>
            <p><a href="?q=1&amp;r=2">link</a></p>
        """.trimIndent()
        val input = "<p>A &amp; B &lt;c&gt;</p><p>x<br>y</p><p><a href=\"?q=1&amp;r=2\">link</a></p>"

        assertEquals(expectedDocument("Chapter 2", body), chapterXhtml("Chapter 2", input))
    }

    @Test
    fun xhtmlSerialisedBodyRoundTripsUnchanged() {
        val title = "Chapter 3"
        val first = chapterXhtml(title, "<p>A &amp; B</p><p>c<br>d</p>")

        assertEquals(first, chapterXhtml(title, bodyOf(first)))
    }

    @Test
    fun malformedBodyStillYieldsParseableXml() {
        val document = parse(chapterXhtml("Chapter 4", "<p>a<b>c"))

        val paragraph = document.getElementsByTagNameNS("*", "p").item(0)
        assertEquals("ac", paragraph.textContent)
        assertEquals(1, document.getElementsByTagNameNS("*", "b").length)
    }

    private fun bodyOf(xhtml: String): String = xhtml
        .substringAfter("<body>\n")
        .substringBefore("\n</body>")
        .removePrefix("    ")

    private fun parse(xhtml: String): Document {
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val builder = factory.newDocumentBuilder()
        builder.setEntityResolver { _, _ -> InputSource(StringReader("")) }
        return builder.parse(ByteArrayInputStream(xhtml.toByteArray(Charsets.UTF_8)))
    }

    private fun expectedDocument(title: String, body: String): String = listOf(
        "<?xml version='1.0' encoding='utf-8'?>",
        "<!DOCTYPE html PUBLIC \"-//W3C//DTD XHTML 1.1//EN\" \"http://www.w3.org/TR/xhtml11/DTD/xhtml11.dtd\">",
        "<html xmlns=\"http://www.w3.org/1999/xhtml\" xmlns:epub=\"http://www.idpf.org/2007/ops\">",
        "<head>",
        "    <title>$title</title>",
        "    <link rel=\"stylesheet\" type=\"text/css\" href=\"style.css\"/>",
        "</head>",
        "<body>",
        "    $body",
        "</body>",
        "</html>",
    ).joinToString("\n")
}
