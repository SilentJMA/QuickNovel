package com.lagradost.quicknovel.epub.export

private const val MAX_STEM_CODE_POINTS = 100
private const val EPUB_EXTENSION = ".epub"
private const val PART_SEPARATOR = " - "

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

/**
 * `<title> - <lastChapter> - <sourceName>` without the extension, so a saved book says which
 * chapter it stops at and which provider it came from. A chapter or source that is missing is left
 * out rather than written as an empty part, and the title gives up the room they need.
 */
fun chapterSourceExportFileStem(
    title: String,
    lastChapter: Int?,
    sourceName: String?,
    fallbackId: Int,
): String {
    val fallback = fallbackId.toString()
    val tail = listOfNotNull(
        lastChapter?.takeIf { it > 0 }?.toString(),
        sanitizeFileNamePart(sourceName.orEmpty()).ifBlank { null },
    )
    val room = MAX_STEM_CODE_POINTS - tail.sumOf { it.codePointCount(0, it.length) + PART_SEPARATOR.length }
    val titlePart = shorten(titlePartOf(title, fallback), room.coerceAtLeast(1)).ifBlank { fallback }
    return epubSuffix.replace((listOf(titlePart) + tail).joinToString(PART_SEPARATOR), "").trim()
}

fun chapterSourceExportFileName(
    title: String,
    lastChapter: Int?,
    sourceName: String?,
    fallbackId: Int,
): String = chapterSourceExportFileStem(title, lastChapter, sourceName, fallbackId) + EPUB_EXTENSION

private fun titlePartOf(title: String, fallback: String): String =
    epubSuffix.replace(sanitizeFileNamePart(title), "").trim().ifBlank { fallback }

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
