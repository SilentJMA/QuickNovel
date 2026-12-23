package com.lagradost.quicknovel.epub.export

import org.jsoup.Jsoup
import java.io.File
import java.security.MessageDigest
import java.util.Locale

private const val UNDETERMINED_LANGUAGE = "und"
private const val HEX_DIGITS = "0123456789abcdef"
private const val NAMED_UUID_VERSION = '5'

private val shortLanguageCode = Regex("[a-z]{2,3}")

data class EpubMetadata(
    val title: String,
    val author: String?,
    val description: String?,
    val identifier: String,
    val language: String,
    val coverFile: File?,
)

fun epubMetadataOf(source: EpubExportSource): EpubMetadata = EpubMetadata(
    title = source.title,
    author = source.author?.takeIf { it.isNotBlank() },
    description = source.synopsis?.let(::plainText),
    identifier = exportIdentifier(source.apiName, source.title, source.author),
    language = defaultLanguage(),
    coverFile = source.coverFile,
)

fun exportIdentifier(apiName: String, title: String, author: String?): String {
    val name = "$apiName|$title|${author.orEmpty()}"
    val digest = MessageDigest.getInstance("SHA-1").digest(name.toByteArray(Charsets.UTF_8))
    val hex = CharArray(32) { position ->
        val value = digest[position / 2].toInt() and 0xFF
        HEX_DIGITS[if (position % 2 == 0) value shr 4 else value and 0xF]
    }
    hex[12] = NAMED_UUID_VERSION
    hex[16] = HEX_DIGITS[((digest[8].toInt() shr 4) and 0x3) or 0x8]
    return buildString(36) {
        for (position in hex.indices) {
            if (position == 8 || position == 12 || position == 16 || position == 20) append('-')
            append(hex[position])
        }
    }
}

private fun defaultLanguage(): String {
    val language = Locale.getDefault().language
    return if (shortLanguageCode.matches(language)) language else UNDETERMINED_LANGUAGE
}

private fun plainText(html: String): String? = Jsoup.parse(html).text().trim().ifBlank { null }
