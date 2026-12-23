package com.lagradost.quicknovel.epub.export

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Entities

fun chapterXhtml(title: String, bodyHtml: String): String =
    """<?xml version='1.0' encoding='utf-8'?>
<!DOCTYPE html PUBLIC "-//W3C//DTD XHTML 1.1//EN" "http://www.w3.org/TR/xhtml11/DTD/xhtml11.dtd">
<html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops">
<head>
    <title>${xhtmlText(title)}</title>
    <link rel="stylesheet" type="text/css" href="style.css"/>
</head>
<body>
    ${xhtmlBody(bodyHtml)}
</body>
</html>"""

private fun xhtmlText(value: String): String = buildString(value.length) {
    for (character in value) {
        when (character) {
            '&' -> append("&amp;")
            '<' -> append("&lt;")
            '>' -> append("&gt;")
            else -> append(character)
        }
    }
}

private fun xhtmlBody(bodyHtml: String): String {
    val document = Jsoup.parseBodyFragment(bodyHtml)
    document.outputSettings()
        .syntax(Document.OutputSettings.Syntax.xml)
        .escapeMode(Entities.EscapeMode.xhtml)
    return document.body().html()
}
