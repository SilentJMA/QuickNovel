package com.lagradost.quicknovel.downloader

import java.io.File
import java.io.IOException

/**
 * Moves everything in [from] into [to] and drops the source, so a book that changed id is not
 * kept on disk twice. A file the destination already has is kept as it is, the same way the books
 * themselves are never overwritten by an older copy.
 *
 * Returns false, leaving [from] untouched, when [to] is the same directory or sits inside it, and
 * when the files could not all be copied. A [from] that does not exist counts as moved.
 * */
fun moveDirectory(from: File, to: File): Boolean {
    if (from == to || to.path.startsWith(from.path + File.separator)) return false
    if (!from.exists()) return true

    try {
        for (file in from.walkTopDown().filter { it.isFile }) {
            val target = File(to, file.relativeTo(from).path)
            if (target.exists()) continue
            target.parentFile?.mkdirs()
            file.copyTo(target, overwrite = false)
        }
    } catch (_: IOException) {
        /** Keep the original when the copy stopped halfway. */
        return false
    }

    from.deleteRecursively()
    return true
}
