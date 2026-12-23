package com.lagradost.quicknovel.epub.export

import me.ag2s.epublib.domain.Author
import me.ag2s.epublib.domain.EpubBook
import me.ag2s.epublib.domain.Identifier
import me.ag2s.epublib.domain.MediaType
import me.ag2s.epublib.domain.MediaTypes
import me.ag2s.epublib.domain.Resource
import me.ag2s.epublib.epub.EpubWriter
import java.io.File
import java.io.OutputStream

private const val STYLE_ID = "style"
private const val STYLE_HREF = "style.css"
private const val COVER_ID = "cover-image"
private const val COVER_STEM = "cover"

private val jpegMagic = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte())
private val pngMagic = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47)
private val gifMagic = byteArrayOf(0x47, 0x49, 0x46)
private val riffMagic = byteArrayOf(0x52, 0x49, 0x46, 0x46)
private val webpMagic = byteArrayOf(0x57, 0x45, 0x42, 0x50)

private class CoverImage(val extension: String, val mediaType: MediaType)

private val stylesheet = """
    body {
      display: block;
      font-size: 1em;
      padding-left: 0;
      padding-right: 0;
      margin: 0 5pt;
    }
    p {
      display: block;
      margin: 1em 0;
    }
    @page {
      margin-bottom: 5pt;
      margin-top: 5pt;
    }
""".trimIndent()

internal fun compileEpub(
    metadata: EpubMetadata,
    selection: EpubChapterSelection,
    out: OutputStream,
) {
    EpubWriter().write(epubBookOf(metadata, selection.chapters), out)
}

private fun epubBookOf(metadata: EpubMetadata, chapters: List<EpubChapterRef>): EpubBook {
    val book = EpubBook()
    book.metadata.apply {
        addTitle(metadata.title)
        metadata.author?.let { addAuthor(Author(it)) }
        metadata.description?.let { addDescription(it) }
        addIdentifier(Identifier(Identifier.Scheme.UUID, metadata.identifier))
        language = metadata.language
    }
    metadata.coverFile?.takeIf { it.isFile }?.let(::coverResource)?.let { book.coverImage = it }
    book.addResource(stylesheetResource())
    chapters.sortedBy { it.index }.forEach { chapter ->
        book.addSection(chapter.title, chapterResource(chapter))
    }
    return book
}

private fun chapterResource(chapter: EpubChapterRef): Resource = Resource(
    "chapter${chapter.index}",
    chapterXhtml(chapter.title, chapter.bodyHtml).toByteArray(Charsets.UTF_8),
    "chapter${chapter.index}.html",
    MediaTypes.XHTML,
)

private fun stylesheetResource(): Resource = Resource(
    STYLE_ID,
    stylesheet.toByteArray(Charsets.UTF_8),
    STYLE_HREF,
    MediaTypes.CSS,
)

private fun coverResource(file: File): Resource? {
    val bytes = file.readBytes()
    val cover = sniffCover(bytes) ?: return null
    return Resource(COVER_ID, bytes, "$COVER_STEM.${cover.extension}", cover.mediaType)
}

private fun sniffCover(bytes: ByteArray): CoverImage? = when {
    bytes.startsWith(jpegMagic) -> CoverImage("jpg", MediaTypes.JPG)
    bytes.startsWith(pngMagic) -> CoverImage("png", MediaTypes.PNG)
    bytes.startsWith(gifMagic) -> CoverImage("gif", MediaTypes.GIF)
    bytes.isWebp() -> CoverImage("webp", MediaTypes.WEBP)
    else -> null
}

private fun ByteArray.isWebp(): Boolean =
    size >= 12 && startsWith(riffMagic) && copyOfRange(8, 12).contentEquals(webpMagic)

private fun ByteArray.startsWith(prefix: ByteArray): Boolean =
    size >= prefix.size && prefix.indices.all { this[it] == prefix[it] }
