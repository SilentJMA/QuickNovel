package com.lagradost.quicknovel.ui.export

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.lagradost.quicknovel.epub.export.EpubExportResult
import com.lagradost.quicknovel.epub.export.EpubExportSource
import com.lagradost.quicknovel.epub.export.exportBook
import com.lagradost.quicknovel.epub.export.exportSourceOf
import com.lagradost.quicknovel.epub.export.suggestedExportFileName
import com.lagradost.quicknovel.ui.common.ImmutableSearchResponse
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

private const val EPUB_MIME_TYPE = "application/epub+zip"
private const val UNREPORTED_FAILURE = "the export did not complete"

@Composable
fun EpubExportAction(
    response: ImmutableSearchResponse,
    modifier: Modifier = Modifier,
    onFinished: (EpubExportResult) -> Unit = {},
) {
    val activity = LocalActivity.current
    if (response.downloadState == null || activity == null) return

    ExportableBookAction(
        response = response,
        activity = activity,
        modifier = modifier,
        onFinished = onFinished,
    )
}

@Composable
private fun ExportableBookAction(
    response: ImmutableSearchResponse,
    activity: Activity,
    modifier: Modifier,
    onFinished: (EpubExportResult) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember(response.id) { mutableStateOf<EpubExportState>(EpubExportState.Idle) }
    var chosenSource by remember(response.id) { mutableStateOf<EpubExportSource?>(null) }

    fun report(result: EpubExportResult) {
        onFinished(result)
        state = EpubExportState.Reported(result)
    }

    val chooseDestination = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(EPUB_MIME_TYPE),
    ) { destination ->
        val source = chosenSource
        chosenSource = null
        if (destination == null || source == null) {
            state = EpubExportState.Idle
        } else {
            scope.launch {
                report(exported(activity, source, destination))
            }
        }
    }

    EpubExportButton(
        modifier = modifier,
        working = state == EpubExportState.Working,
        onClick = {
            if (state != EpubExportState.Working) {
                state = EpubExportState.Working
                val source = runCatching { exportSourceOf(context, response) }.getOrNull()
                if (source == null) {
                    report(EpubExportResult.Failed(UNREPORTED_FAILURE))
                } else {
                    chosenSource = source
                    chooseDestination.launch(suggestedExportFileName(source))
                }
            }
        },
    )

    val reported = state as? EpubExportState.Reported
    if (reported != null) {
        EpubExportReport(
            result = reported.result,
            onDismiss = { state = EpubExportState.Idle },
        )
    }
}

private suspend fun exported(
    activity: Activity,
    source: EpubExportSource,
    destination: Uri,
): EpubExportResult = try {
    exportBook(activity, source, destination)
} catch (cancellation: CancellationException) {
    throw cancellation
} catch (error: Exception) {
    EpubExportResult.Failed(error.message ?: UNREPORTED_FAILURE)
}
