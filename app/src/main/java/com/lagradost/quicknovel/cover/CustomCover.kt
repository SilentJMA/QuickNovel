package com.lagradost.quicknovel.cover

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.mutableStateMapOf
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface CoverSaveResult {
    data object Saved : CoverSaveResult
    data class Rejected(val reason: CoverRejection) : CoverSaveResult
}

object CustomCover {
    private const val COVER_DIRECTORY = "custom_covers"
    private const val TEMP_SUFFIX = ".tmp"
    private const val READ_CHUNK_BYTES = 8 * 1024

    private val revisions = mutableStateMapOf<Int, Long>()
    private val writeLock = Any()

    fun file(context: Context, bookId: Int): File =
        File(File(context.filesDir, COVER_DIRECTORY), coverFileName(bookId))

    fun existingFile(context: Context, bookId: Int?): File? {
        val id = bookId ?: return null
        return file(context, id).takeIf { it.isFile && it.length() > 0 }
    }

    fun exists(context: Context, bookId: Int?): Boolean = existingFile(context, bookId) != null

    fun version(context: Context, bookId: Int): Long =
        revisions[bookId] ?: file(context, bookId).lastModified()

    suspend fun set(context: Context, bookId: Int, source: Uri): CoverSaveResult =
        withContext(Dispatchers.IO) {
            val bytes = readSource(context, source)
                ?: return@withContext CoverSaveResult.Rejected(CoverRejection.Unreadable)
            val rejection = intakeDecision(bytes)
            if (rejection == null) {
                store(context, bookId, bytes)
            } else {
                CoverSaveResult.Rejected(rejection)
            }
        }

    suspend fun clear(context: Context, bookId: Int) {
        withContext(Dispatchers.IO) {
            synchronized(writeLock) {
                file(context, bookId).delete()
                revisions[bookId] = 0L
            }
        }
    }

    private fun store(context: Context, bookId: Int, bytes: ByteArray): CoverSaveResult =
        synchronized(writeLock) {
            val destination = file(context, bookId)
            val previous = revisions[bookId] ?: destination.lastModified()
            if (writeAtomically(destination, bytes)) {
                revisions[bookId] = maxOf(previous + 1, destination.lastModified())
                CoverSaveResult.Saved
            } else {
                CoverSaveResult.Rejected(CoverRejection.Unreadable)
            }
        }

    private fun writeAtomically(destination: File, bytes: ByteArray): Boolean {
        val directory = destination.parentFile ?: return false
        if (!directory.isDirectory && !directory.mkdirs()) return false
        deleteStrayTemporaries(directory)
        val temporary = temporaryIn(destination, directory)
        if (temporary == null || !writeAndSync(temporary, bytes)) {
            temporary?.delete()
            return false
        }
        // rename(2) replaces an existing target atomically on Android; java.nio.file.Files needs API 26.
        if (temporary.renameTo(destination)) return true
        temporary.delete()
        return false
    }

    private fun deleteStrayTemporaries(directory: File) {
        directory.listFiles()
            ?.filter { entry -> entry.isFile && entry.name.endsWith(TEMP_SUFFIX) }
            ?.forEach { entry -> entry.delete() }
    }

    private fun temporaryIn(destination: File, directory: File): File? =
        try {
            File.createTempFile("${destination.name}-", TEMP_SUFFIX, directory)
        } catch (error: IOException) {
            null
        }

    private fun writeAndSync(file: File, bytes: ByteArray): Boolean =
        try {
            FileOutputStream(file).use { output ->
                output.write(bytes)
                output.flush()
                output.fd.sync()
            }
            true
        } catch (error: IOException) {
            false
        }

    private fun readSource(context: Context, source: Uri): ByteArray? =
        try {
            context.contentResolver.openInputStream(source)?.use(::readBounded)
        } catch (error: IOException) {
            null
        } catch (error: RuntimeException) {
            null
        }

    private fun readBounded(stream: InputStream): ByteArray {
        val collected = ByteArrayOutputStream()
        val chunk = ByteArray(READ_CHUNK_BYTES)
        while (collected.size() <= MAX_COVER_BYTES) {
            val read = stream.read(chunk)
            if (read <= 0) break
            collected.write(chunk, 0, read)
        }
        return collected.toByteArray()
    }
}
