package com.lagradost.quicknovel.epub.export

private const val MAX_STEM_CODE_POINTS = 100
private const val EPUB_EXTENSION = ".epub"

private val reservedFileNameCharacters =
    charArrayOf('|', '\\', '?', '*', '<', '"', ':', '>', '+', '[', ']', '/', '\'')

private val whitespaceRuns = Regex("\\s+")
private val epubSuffix = Regex("\\.epub$", RegexOption.IGNORE_CASE)

fun exportFileName(title: String, author: String?, fallbackId: Int): String {
    val fallback = fallbackId.toString()
    val titlePart = sanitizeFileNamePart(title).ifBlank { fallback }
    val authorPart = sanitizeFileNamePart(author.orEmpty())
    val stem = if (authorPart.isBlank()) titlePart else "$titlePart - $authorPart"
    val withoutSuffix = epubSuffix.replace(shorten(stem, MAX_STEM_CODE_POINTS), "").trim()
    return withoutSuffix.ifBlank { fallback } + EPUB_EXTENSION
}

private fun sanitizeFileNamePart(value: String): String {
    val replaced = buildString(value.length) {
        for (character in value) {
            append(if (character in reservedFileNameCharacters) ' ' else character)
        }
    }
    return whitespaceRuns.replace(replaced, " ").trim()
}

private fun shorten(value: String, limit: Int): String =
    if (value.codePointCount(0, value.length) <= limit) {
        value
    } else {
        value.substring(0, value.offsetByCodePoints(0, limit)).trim()
    }
