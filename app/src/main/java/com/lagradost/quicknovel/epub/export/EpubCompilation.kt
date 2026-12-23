package com.lagradost.quicknovel.epub.export

import me.ag2s.epublib.domain.Author
import me.ag2s.epublib.domain.EpubBook
import me.ag2s.epublib.domain.Identifier
import me.ag2s.epublib.domain.MediaTypes
import me.ag2s.epublib.domain.Resource
import me.ag2s.epublib.epub.EpubWriter
import java.io.File
import java.io.OutputStream
import java.util.Locale

private const val STYLE_ID = "style"
private const val STYLE_HREF = "style.css"
private const val COVER_ID = "cover-image"
private const val COVER_STEM = "cover"
private const val DEFAULT_COVER_EXTENSION = "jpg"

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
    metadata.coverFile?.takeIf { it.isFile }?.let { book.coverImage = coverResource(it) }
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

private fun coverResource(file: File): Resource {
    val extension = file.extension.lowercase(Locale.ROOT).ifEmpty { DEFAULT_COVER_EXTENSION }
    val href = "$COVER_STEM.$extension"
    return Resource(
        COVER_ID,
        file.readBytes(),
        href,
        MediaTypes.determineMediaType(href) ?: MediaTypes.JPG,
    )
}
