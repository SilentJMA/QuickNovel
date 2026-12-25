package com.lagradost.quicknovel.ui.export

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.lagradost.cloudstream4.rememberAppSettings
import com.lagradost.quicknovel.epub.export.EpubExportFailure
import com.lagradost.quicknovel.epub.export.EpubExportPreparation
import com.lagradost.quicknovel.epub.export.EpubExportResult
import com.lagradost.quicknovel.epub.export.EpubExportSource
import com.lagradost.quicknovel.epub.export.commitExport
import com.lagradost.quicknovel.epub.export.discardExport
import com.lagradost.quicknovel.epub.export.exportSourceOf
import com.lagradost.quicknovel.epub.export.prepareExport
import com.lagradost.quicknovel.ui.common.ImmutableSearchResponse
import kotlinx.coroutines.launch
import java.io.File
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
    val settings = rememberAppSettings()
    val scope = rememberCoroutineScope()
    var state by remember(response.id) { mutableStateOf<EpubExportState>(EpubExportState.Idle) }
    val pending = remember(response.id) { PendingExport() }

    DisposableEffect(pending) {
        onDispose { pending.take()?.let(::discardExport) }
    }

    fun report(result: EpubExportResult) {
        onFinished(result)
        state = EpubExportState.Reported(result)
    }

    val chooseDestination = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(EPUB_MIME_TYPE),
    ) { destination ->
        val prepared = pending.take()
        when {
            destination == null -> {
                prepared?.let(::discardExport)
                state = EpubExportState.Idle
            }

            prepared == null -> state = EpubExportState.Idle

            else -> scope.launch {
                report(committed(activity, prepared, destination))
            }
        }
    }

    EpubExportButton(
        modifier = modifier,
        working = state == EpubExportState.Working,
        onClick = {
            if (state != EpubExportState.Working) {
                state = EpubExportState.Working
                scope.launch {
                    val source = runCatching { exportSourceOf(context, response) }.getOrNull()
                    if (source == null) {
                        report(EpubExportResult.Failed(UNREPORTED_FAILURE))
                        return@launch
                    }
                    when (val outcome = preparedArchive(
                        activity.cacheDir,
                        source,
                        settings.reader.epubNameWithChapterAndSource.get(),
                    )) {
                        is EpubExportPreparation.Ready -> {
                            pending.hold(outcome)
                            runCatching { chooseDestination.launch(outcome.fileName) }
                                .onFailure {
                                    pending.take()?.let(::discardExport)
                                    report(
                                        EpubExportResult.Failed(
                                            UNREPORTED_FAILURE,
                                            EpubExportFailure.DestinationUnavailable,
                                        )
                                    )
                                }
                        }

                        is EpubExportPreparation.Failed -> report(
                            EpubExportResult.Failed(outcome.reason, outcome.cause)
                        )

                        EpubExportPreparation.NothingToExport -> report(
                            EpubExportResult.NothingToExport
                        )
                    }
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

private class PendingExport {
    private var prepared: EpubExportPreparation.Ready? = null

    fun hold(value: EpubExportPreparation.Ready) {
        prepared = value
    }

    fun take(): EpubExportPreparation.Ready? {
        val value = prepared
        prepared = null
        return value
    }
}

private suspend fun preparedArchive(
    cacheDir: File,
    source: EpubExportSource,
    nameWithChapterAndSource: Boolean,
): EpubExportPreparation = try {
    prepareExport(cacheDir, source, nameWithChapterAndSource)
} catch (cancellation: CancellationException) {
    throw cancellation
} catch (error: Exception) {
    EpubExportPreparation.Failed(error.message ?: UNREPORTED_FAILURE)
}

private suspend fun committed(
    activity: Activity,
    prepared: EpubExportPreparation.Ready,
    destination: Uri,
): EpubExportResult = try {
    commitExport(activity, prepared, destination)
} catch (cancellation: CancellationException) {
    throw cancellation
} catch (error: Exception) {
    EpubExportResult.Failed(error.message ?: UNREPORTED_FAILURE)
}
