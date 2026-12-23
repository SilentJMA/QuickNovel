package com.lagradost.quicknovel.epub.export

import android.app.Activity
import android.content.Context
import android.net.Uri
import com.lagradost.quicknovel.downloader.BookFileHandle
import com.lagradost.quicknovel.ui.common.ImmutableSearchResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream
import kotlin.coroutines.cancellation.CancellationException

private const val TEMP_FILE_PREFIX = "tempEpubExport"
private const val TEMP_FILE_SUFFIX = ".epub"

sealed interface EpubExportResult {
    data class Saved(
        val fileName: String,
        val writtenChapters: Int,
        val totalChapters: Int,
    ) : EpubExportResult

    data class Failed(val reason: String) : EpubExportResult

    data object NothingToExport : EpubExportResult
}

fun exportSourceOf(context: Context, response: ImmutableSearchResponse): EpubExportSource {
    val handle = BookFileHandle(
        apiName = response.apiName,
        author = response.author,
        name = response.name,
        fileDir = context.filesDir,
        cacheDir = context.cacheDir,
    )
    return EpubExportSource(
        bookId = response.id ?: handle.id,
        apiName = response.apiName,
        title = response.name,
        author = response.author,
        synopsis = response.synopsis,
        chaptersDir = handle.directoryFile(),
        coverFile = handle.posterFile().takeIf { it.isFile },
        offset = response.downloadState?.downloadOffset ?: 0,
    )
}

fun suggestedExportFileName(source: EpubExportSource): String =
    exportFileName(source.title, source.author, source.bookId)

suspend fun exportBook(
    activity: Activity,
    source: EpubExportSource,
    destination: Uri,
): EpubExportResult = withContext(Dispatchers.IO) {
    exportSelection(
        cacheDir = activity.cacheDir,
        source = source,
        fileName = destinationFileName(destination) ?: suggestedExportFileName(source),
        openDestination = { activity.contentResolver.openOutputStream(destination) },
    )
}

internal fun exportSelection(
    cacheDir: File,
    source: EpubExportSource,
    fileName: String = suggestedExportFileName(source),
    compile: (EpubMetadata, EpubChapterSelection, OutputStream) -> Unit = ::compileEpub,
    openDestination: () -> OutputStream?,
): EpubExportResult {
    val selection = selectExportChapters(source)
    if (selection.chapters.isEmpty()) return EpubExportResult.NothingToExport

    val publication = EpubPublication(
        fileName = fileName,
        writtenChapters = selection.chapters.size,
        totalChapters = selection.totalChapterCount(),
    )
    return try {
        val tempFile = File.createTempFile(TEMP_FILE_PREFIX, TEMP_FILE_SUFFIX, cacheDir)
        try {
            tempFile.outputStream().use { out -> compile(epubMetadataOf(source), selection, out) }
            val violations = validateEpubArchive(tempFile)
            if (violations.isEmpty()) {
                copyToDestination(tempFile, publication, openDestination)
            } else {
                EpubExportResult.Failed("the compiled archive is not a valid EPUB: " + violations.joinToString("; "))
            }
        } finally {
            tempFile.delete()
        }
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (error: Exception) {
        EpubExportResult.Failed(error.message ?: "the export could not be compiled")
    }
}

private fun copyToDestination(
    tempFile: File,
    publication: EpubPublication,
    openDestination: () -> OutputStream?,
): EpubExportResult {
    val destination = try {
        openDestination()
    } catch (error: Exception) {
        return EpubExportResult.Failed("the chosen destination could not be opened: ${error.message}")
    } ?: return EpubExportResult.Failed("the chosen destination could not be opened")

    return try {
        destination.use { target -> tempFile.inputStream().use { it.copyTo(target) } }
        EpubExportResult.Saved(publication.fileName, publication.writtenChapters, publication.totalChapters)
    } catch (error: Exception) {
        EpubExportResult.Failed("the chosen destination could not be written: ${error.message}")
    }
}

private fun destinationFileName(destination: Uri): String? = destination.lastPathSegment
    ?.substringAfterLast('/')
    ?.substringAfterLast(':')
    ?.takeIf { it.isNotBlank() }

private fun EpubChapterSelection.totalChapterCount(): Int = when (this) {
    is EpubChapterSelection.Partial -> totalChapters
    is EpubChapterSelection.Ready -> chapters.size
    EpubChapterSelection.NoChapters -> 0
}

private data class EpubPublication(
    val fileName: String,
    val writtenChapters: Int,
    val totalChapters: Int,
)
