package com.lagradost.quicknovel.ui.export

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.lagradost.quicknovel.R
import com.lagradost.quicknovel.epub.export.EpubExportFailure
import com.lagradost.quicknovel.epub.export.EpubExportResult

@Composable
fun EpubExportReport(
    result: EpubExportResult,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        containerColor = MaterialTheme.colorScheme.background,
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.export_epub)) },
        text = { Text(text = reportMessage(result)) },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.ok))
            }
        },
    )
}

@Composable
private fun reportMessage(result: EpubExportResult): String = when (result) {
    is EpubExportResult.Saved -> if (result.writtenChapters < result.totalChapters) {
        stringResource(
            R.string.export_epub_partial,
            result.fileName,
            result.writtenChapters,
            result.totalChapters,
        )
    } else {
        stringResource(R.string.export_epub_saved, result.fileName, result.writtenChapters)
    }

    is EpubExportResult.Failed -> stringResource(
        when (result.cause) {
            EpubExportFailure.ArchiveInvalid -> R.string.export_epub_failed_archive
            EpubExportFailure.DestinationUnavailable -> R.string.export_epub_failed_destination
            EpubExportFailure.WriteFailed -> R.string.export_epub_failed_write
            EpubExportFailure.Unknown -> R.string.export_epub_failed
        }
    )

    EpubExportResult.NothingToExport -> stringResource(R.string.export_epub_nothing)
}
