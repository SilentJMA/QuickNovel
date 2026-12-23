package com.lagradost.quicknovel.epub.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Document
import org.xml.sax.InputSource
import java.io.ByteArrayInputStream
import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory

class ChapterXhtmlTest {
    @Test
    fun documentIsOneXhtmlBody() {
        val document = parse(chapterXhtml("Chapter 1", "<p>Hello</p>"))

        assertEquals(1, document.getElementsByTagNameNS("*", "body").length)
        assertEquals("Hello", document.getElementsByTagNameNS("*", "p").item(0).textContent)
    }

    @Test
    fun declarationAndDoctypeAreTheXhtmlShape() {
        val xhtml = chapterXhtml("Chapter 1", "<p>Hello</p>")

        assertTrue(xhtml.startsWith("<?xml version='1.0' encoding='utf-8'?>"))
        assertTrue(xhtml.contains("<!DOCTYPE html PUBLIC \"-//W3C//DTD XHTML 1.1//EN\""))
        assertTrue(xhtml.contains("xmlns=\"http://www.w3.org/1999/xhtml\""))
        assertTrue(xhtml.contains("xmlns:epub=\"http://www.idpf.org/2007/ops\""))
    }

    @Test
    fun titleComesFromTheChapterTitle() {
        val document = parse(chapterXhtml("Chapter 1", "<p>Hello</p>"))

        assertEquals("Chapter 1", document.getElementsByTagNameNS("*", "title").item(0).textContent)
    }

    @Test
    fun titleTextIsEscapedIntoWellFormedXml() {
        val document = parse(chapterXhtml("A & B <c>", "<p>Hello</p>"))

        assertEquals("A & B <c>", document.getElementsByTagNameNS("*", "title").item(0).textContent)
    }

    @Test
    fun nestedBodyIsUnwrappedIntoTheSingleBody() {
        val document = parse(
            chapterXhtml("Chapter 1", "<html><body><p>Only once</p></body></html>"),
        )

        assertEquals(1, document.getElementsByTagNameNS("*", "body").length)
        assertEquals(1, document.getElementsByTagNameNS("*", "p").length)
    }

    @Test
    fun entitiesAndVoidElementsStayWellFormed() {
        val document = parse(chapterXhtml("Chapter 1", "<p>a&nbsp;b<br>c</p>"))

        assertEquals(1, document.getElementsByTagNameNS("*", "br").length)
        assertTrue(document.getElementsByTagNameNS("*", "p").item(0).textContent.contains('\u00a0'))
    }

    @Test
    fun emptyBodyIsStillASingleBody() {
        val document = parse(chapterXhtml("Chapter 1", ""))

        assertEquals(1, document.getElementsByTagNameNS("*", "body").length)
    }

    private fun parse(xhtml: String): Document {
        val factory = DocumentBuilderFactory.newInstance()
        factory.isNamespaceAware = true
        val builder = factory.newDocumentBuilder()
        builder.setEntityResolver { _, _ -> InputSource(StringReader("")) }
        return builder.parse(ByteArrayInputStream(xhtml.toByteArray(Charsets.UTF_8)))
    }
}
