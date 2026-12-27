package com.lagradost.quicknovel.epub.export

import android.app.Activity
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.lagradost.quicknovel.cover.CustomCover
import com.lagradost.quicknovel.downloader.BookFileHandle
import com.lagradost.quicknovel.ui.common.ImmutableSearchResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream
import kotlin.coroutines.cancellation.CancellationException

private const val TEMP_FILE_PREFIX = "tempEpubExport"
private const val TEMP_FILE_SUFFIX = ".epub"
private const val COMMIT_OPEN_FAILURE = "the chosen destination could not be opened"
private const val COMMIT_WRITE_FAILURE = "the chosen destination could not be written"

enum class EpubExportFailure {
    ArchiveInvalid,
    DestinationUnavailable,
    WriteFailed,
    Unknown,
}

sealed interface EpubExportResult {
    data class Saved(
        val fileName: String,
        val writtenChapters: Int,
        val totalChapters: Int,
    ) : EpubExportResult

    data class Failed(
        val reason: String,
        val cause: EpubExportFailure = EpubExportFailure.Unknown,
    ) : EpubExportResult

    data object NothingToExport : EpubExportResult
}

sealed interface EpubExportPreparation {
    data class Ready(
        val file: File,
        val fileName: String,
        val writtenChapters: Int,
        val totalChapters: Int,
    ) : EpubExportPreparation

    data class Failed(
        val reason: String,
        val cause: EpubExportFailure = EpubExportFailure.Unknown,
    ) : EpubExportPreparation

    data object NothingToExport : EpubExportPreparation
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
        coverFile = CustomCover.existingFile(context, response.id)
            ?: handle.posterFile().takeIf { it.isFile },
        offset = response.downloadState?.downloadOffset ?: 0,
        knownChapterCount = response.chapters,
    )
}

fun suggestedExportFileName(source: EpubExportSource): String =
    exportFileName(source.title, source.author, source.bookId)

suspend fun prepareExport(
    cacheDir: File,
    source: EpubExportSource,
    nameWithChapterAndSource: Boolean = false,
): EpubExportPreparation =
    withContext(Dispatchers.IO) {
        prepareSelection(
            cacheDir = cacheDir,
            source = source,
            fileNameOf = { selection ->
                if (nameWithChapterAndSource) {
                    chapterSourceExportFileName(
                        title = source.title,
                        lastChapter = source.offset + selection.chapters.size,
                        sourceName = source.apiName,
                        fallbackId = source.bookId,
                    )
                } else {
                    suggestedExportFileName(source)
                }
            },
            compile = ::compileEpub,
        )
    }

suspend fun commitExport(
    activity: Activity,
    prepared: EpubExportPreparation.Ready,
    destination: Uri,
): EpubExportResult {
    return try {
        val target = try {
            withContext(Dispatchers.IO) { activity.contentResolver.openOutputStream(destination) }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            return failCommit(activity, destination, COMMIT_OPEN_FAILURE, error.message, EpubExportFailure.DestinationUnavailable)
        } ?: return failCommit(activity, destination, COMMIT_OPEN_FAILURE, null, EpubExportFailure.DestinationUnavailable)

        try {
            withContext(Dispatchers.IO + NonCancellable) {
                target.use { out -> prepared.file.inputStream().use { source -> source.copyTo(out) } }
            }
            val fileName = displayNameOf(activity, destination) ?: prepared.fileName
            EpubExportResult.Saved(fileName, prepared.writtenChapters, prepared.totalChapters)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            failCommit(activity, destination, COMMIT_WRITE_FAILURE, error.message, EpubExportFailure.WriteFailed)
        }
    } finally {
        discardExport(prepared)
    }
}

fun discardExport(prepared: EpubExportPreparation.Ready) {
    discardTempFile(prepared.file)
}

internal fun exportSelection(
    cacheDir: File,
    source: EpubExportSource,
    fileName: String = suggestedExportFileName(source),
    compile: (EpubMetadata, EpubChapterSelection, OutputStream) -> Unit = ::compileEpub,
    openDestination: () -> OutputStream?,
): EpubExportResult = when (val prepared = prepareSelection(cacheDir, source, { fileName }, compile)) {
    EpubExportPreparation.NothingToExport -> EpubExportResult.NothingToExport
    is EpubExportPreparation.Failed -> EpubExportResult.Failed(prepared.reason, prepared.cause)
    is EpubExportPreparation.Ready -> try {
        publish(prepared, openDestination)
    } finally {
        discardExport(prepared)
    }
}

private fun prepareSelection(
    cacheDir: File,
    source: EpubExportSource,
    fileNameOf: (EpubChapterSelection) -> String,
    compile: (EpubMetadata, EpubChapterSelection, OutputStream) -> Unit,
): EpubExportPreparation {
    val selection = selectExportChapters(source)
    if (selection.chapters.isEmpty()) return EpubExportPreparation.NothingToExport

    val tempFile = try {
        File.createTempFile(TEMP_FILE_PREFIX, TEMP_FILE_SUFFIX, cacheDir)
    } catch (error: Exception) {
        return EpubExportPreparation.Failed(error.message ?: "the archive could not be prepared")
    }
    return try {
        tempFile.outputStream().use { out -> compile(epubMetadataOf(source), selection, out) }
        val violations = validateEpubArchive(tempFile)
        if (violations.isEmpty()) {
            EpubExportPreparation.Ready(
                file = tempFile,
                fileName = fileNameOf(selection),
                writtenChapters = selection.chapters.size,
                totalChapters = source.knownChapterCount ?: selection.totalChapterCount(),
            )
        } else {
            discardTempFile(tempFile)
            EpubExportPreparation.Failed(invalidArchiveReason(violations), EpubExportFailure.ArchiveInvalid)
        }
    } catch (error: Exception) {
        discardTempFile(tempFile)
        EpubExportPreparation.Failed(error.message ?: "the archive could not be prepared")
    }
}

private fun publish(
    prepared: EpubExportPreparation.Ready,
    openDestination: () -> OutputStream?,
): EpubExportResult {
    val destination = try {
        openDestination()
    } catch (error: Exception) {
        return EpubExportResult.Failed("the chosen destination could not be opened: ${error.message}")
    } ?: return EpubExportResult.Failed("the chosen destination could not be opened")

    return try {
        destination.use { out -> prepared.file.inputStream().use { source -> source.copyTo(out) } }
        EpubExportResult.Saved(prepared.fileName, prepared.writtenChapters, prepared.totalChapters)
    } catch (error: Exception) {
        EpubExportResult.Failed("the chosen destination could not be written: ${error.message}")
    }
}

private fun failCommit(
    activity: Activity,
    destination: Uri,
    message: String,
    detail: String?,
    cause: EpubExportFailure,
): EpubExportResult {
    deleteDestination(activity, destination)
    val reason = if (detail.isNullOrBlank()) message else "$message: $detail"
    return EpubExportResult.Failed(reason, cause)
}

private fun deleteDestination(activity: Activity, destination: Uri) {
    runCatching { DocumentsContract.deleteDocument(activity.contentResolver, destination) }
}

private fun displayNameOf(activity: Activity, destination: Uri): String? = try {
    activity.contentResolver
        .query(destination, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
        ?.takeIf { it.isNotBlank() }
} catch (error: Exception) {
    null
} ?: destinationFileName(destination)

private fun destinationFileName(destination: Uri): String? = destination.lastPathSegment
    ?.substringAfterLast('/')
    ?.substringAfterLast(':')
    ?.takeIf { it.isNotBlank() }

private fun discardTempFile(tempFile: File) {
    tempFile.delete()
}

private fun invalidArchiveReason(violations: List<String>): String =
    "the compiled archive is not a valid EPUB: " + violations.joinToString("; ")

private fun EpubChapterSelection.totalChapterCount(): Int = when (this) {
    is EpubChapterSelection.Partial -> totalChapters
    is EpubChapterSelection.Ready -> chapters.size
    EpubChapterSelection.NoChapters -> 0
}
