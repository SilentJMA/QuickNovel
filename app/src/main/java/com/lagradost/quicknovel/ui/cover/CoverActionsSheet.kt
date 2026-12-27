package com.lagradost.quicknovel.ui.cover

import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.lagradost.quicknovel.R
import com.lagradost.quicknovel.cover.CoverRejection
import com.lagradost.quicknovel.cover.CoverSaveResult
import com.lagradost.quicknovel.cover.CustomCover
import com.lagradost.quicknovel.cover.MAX_COVER_BYTES
import com.lagradost.quicknovel.downloader.BookState
import com.lagradost.quicknovel.ui.ReadType
import com.lagradost.quicknovel.ui.result.ResultScreen.IconTextButton2
import com.lagradost.quicknovel.ui.result.ResultViewModel2
import com.mihon.material.padding
import kotlinx.coroutines.launch

class CoverEditorActions(
    val available: Boolean,
    val hasCustomCover: Boolean,
    val pickImage: () -> Unit,
    val restoreOriginal: () -> Unit,
)

@Composable
fun CoverEditor(
    bookId: Int?,
    content: @Composable (CoverEditorActions) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var rejection by remember { mutableStateOf<CoverRejection?>(null) }

    val editableBookId = bookId?.takeIf(::isInLibrary)
    val coverRevision = editableBookId?.let { id -> CustomCover.version(context, id) } ?: 0L
    val hasCustomCover = remember(editableBookId, coverRevision) {
        editableBookId != null && CustomCover.exists(context, editableBookId)
    }
    val pickCover = rememberCoverPicker(editableBookId) { reason -> rejection = reason }

    rejection?.let { reason ->
        CoverRejectionDialog(reason = reason, onDismiss = { rejection = null })
    }

    content(
        CoverEditorActions(
            available = editableBookId != null,
            hasCustomCover = hasCustomCover,
            pickImage = pickCover,
            restoreOriginal = {
                if (editableBookId != null) {
                    scope.launch { CustomCover.clear(context, editableBookId) }
                }
            },
        )
    )
}

internal fun isInLibrary(bookId: Int): Boolean =
    BookState.downloadStatus(bookId) != null ||
        ResultViewModel2.getBookmarkState(bookId) != ReadType.NONE

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoverOptionsSheet(
    hasCustomCover: Boolean,
    onDismiss: () -> Unit,
    onChooseCover: () -> Unit,
    onRestoreOriginal: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = MaterialTheme.padding.medium,
                vertical = MaterialTheme.padding.small,
            )
        ) {
            Text(
                text = stringResource(R.string.cover_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(
                    horizontal = MaterialTheme.padding.small,
                    vertical = MaterialTheme.padding.small,
                ),
            )
            IconTextButton2(
                onClick = onChooseCover,
                icon = painterResource(R.drawable.preview_24px),
                text = stringResource(R.string.cover_choose),
            )
            if (hasCustomCover) {
                IconTextButton2(
                    onClick = onRestoreOriginal,
                    icon = painterResource(R.drawable.restore_page_24px),
                    text = stringResource(R.string.cover_restore),
                )
            }
        }
    }
}

@Composable
private fun CoverRejectionDialog(
    reason: CoverRejection,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        containerColor = MaterialTheme.colorScheme.background,
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.cover_title)) },
        text = { Text(text = rejectionMessage(reason)) },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.ok))
            }
        },
    )
}

@Composable
private fun rejectionMessage(reason: CoverRejection): String {
    val context = LocalContext.current
    return when (reason) {
        CoverRejection.NotAnImage -> stringResource(R.string.cover_rejected_not_an_image)
        CoverRejection.TooLarge -> stringResource(
            R.string.cover_rejected_too_large,
            Formatter.formatShortFileSize(context, MAX_COVER_BYTES.toLong()),
        )
        CoverRejection.Unreadable -> stringResource(R.string.cover_rejected_unreadable)
    }
}

@Composable
private fun rememberCoverPicker(
    bookId: Int?,
    onRejected: (CoverRejection) -> Unit,
): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null || bookId == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = CustomCover.set(context, bookId, uri)
            if (result is CoverSaveResult.Rejected) onRejected(result.reason)
        }
    }

    return {
        launcher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }
}
