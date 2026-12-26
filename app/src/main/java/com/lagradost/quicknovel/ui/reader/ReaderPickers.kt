package com.lagradost.quicknovel.ui.reader

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lagradost.cloudstream4.compose.ActionDialog
import com.lagradost.cloudstream4.compose.ColorDialog
import com.lagradost.cloudstream4.compose.SingleSelectDialog
import com.lagradost.quicknovel.R
import com.lagradost.quicknovel.ui.OrientationType
import com.lagradost.quicknovel.ui.ReadingType
import com.lagradost.quicknovel.util.SubtitleHelper
import com.lagradost.quicknovel.util.UIHelper.parseFontFileName
import com.mihon.material.padding
import java.io.File

internal const val MAX_SLEEP_TIMER_MINUTES = 120

@Composable
internal fun ReaderPickerDialog(
    picker: ReaderPicker,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    when (picker) {
        is ReaderPicker.Languages -> SingleSelectDialog(
            title = stringResource(R.string.tts_locale),
            entries = picker.locales.map { it?.displayName ?: context.getString(R.string.default_text) },
            selectedIndex = picker.selected,
            dismiss = onDismiss,
            confirm = onPick,
        )

        is ReaderPicker.Voices -> SingleSelectDialog(
            title = stringResource(R.string.tts_voice),
            entries = picker.choices.map { it.label },
            selectedIndex = picker.selected,
            dismiss = onDismiss,
            confirm = onPick,
        )

        is ReaderPicker.SleepTimer -> SingleSelectDialog(
            title = stringResource(R.string.sleep_timer),
            entries = buildList {
                add(context.getString(R.string.default_text))
                for (minutes in 1..MAX_SLEEP_TIMER_MINUTES) {
                    add(context.getString(R.string.sleep_format, minutes))
                }
            },
            selectedIndex = picker.selected,
            dismiss = onDismiss,
            confirm = onPick,
        )

        is ReaderPicker.ReadingTypes -> SingleSelectDialog(
            title = stringResource(R.string.scroll_type),
            entries = ReadingType.entries.map { context.getString(it.stringRes) },
            selectedIndex = picker.selected,
            dismiss = onDismiss,
            confirm = onPick,
        )

        is ReaderPicker.ReadingModes -> SingleSelectDialog(
            title = stringResource(R.string.reading_mode),
            entries = ReaderReadingMode.entries.map { context.getString(it.labelRes) },
            selectedIndex = picker.selected,
            dismiss = onDismiss,
            confirm = onPick,
        )

        is ReaderPicker.TranslateFrom -> SingleSelectDialog(
            title = stringResource(R.string.translate_from),
            entries = picker.entries.map { (key, value) -> "${SubtitleHelper.getFlagFromIso(key)} $value" },
            selectedIndex = picker.selected,
            dismiss = onDismiss,
            confirm = onPick,
        )

        is ReaderPicker.TranslateTo -> SingleSelectDialog(
            title = stringResource(R.string.translate_to),
            entries = picker.entries.map { (key, value) -> "${SubtitleHelper.getFlagFromIso(key)} $value" },
            selectedIndex = picker.selected,
            dismiss = onDismiss,
            confirm = onPick,
        )
    }
}

@Composable
internal fun ReaderRotationDialog(
    current: Int,
    onPick: (OrientationType) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    SingleSelectDialog(
        title = stringResource(R.string.read_action_screen_rotation),
        entries = OrientationType.entries.map { context.getString(it.stringRes) },
        selectedIndex = OrientationType.entries.indexOfFirst { it.prefValue == current },
        dismiss = onDismiss,
        confirm = { index -> onPick(OrientationType.entries[index]) },
    )
}

@Composable
internal fun ReaderColorTargetDialog(onPick: (ReaderColorTarget) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    SingleSelectDialog(
        title = stringResource(R.string.reading_color),
        entries = listOf(
            context.getString(R.string.background_color),
            context.getString(R.string.text_color),
        ),
        selectedIndex = 0,
        dismiss = onDismiss,
        confirm = { index ->
            onPick(if (index == 0) ReaderColorTarget.Background else ReaderColorTarget.Text)
        },
    )
}

@Composable
internal fun ReaderColorDialog(
    target: ReaderColorTarget,
    current: Int,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    ColorDialog(
        title = when (target) {
            ReaderColorTarget.Background -> stringResource(R.string.background_color)
            ReaderColorTarget.Text -> stringResource(R.string.text_color)
        },
        color = Color(current),
        dismiss = onDismiss,
        confirm = { color -> onPick(color.toArgb()) },
    )
}

@Composable
internal fun ReaderDownloadTranslationDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    ActionDialog(
        title = stringResource(R.string.download_ml),
        text = stringResource(R.string.download_ml_long),
        confirmText = stringResource(R.string.download),
        dismissText = stringResource(R.string.cancel),
        dismiss = onDismiss,
        confirm = onConfirm,
    )
}

@Composable
internal fun ReaderFontDialog(
    fonts: List<File?>,
    selected: Int,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val defaultLabel = stringResource(R.string.default_text)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
        text = {
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                itemsIndexed(fonts) { index, file ->
                    val label = file?.let { parseFontFileName(it.name) } ?: defaultLabel
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (index == selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onBackground
                        },
                        fontFamily = file?.typefaceFamily() ?: FontFamily.Default,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(index) }
                            .padding(MaterialTheme.padding.small),
                    )
                }
            }
        },
    )
}

private fun File.typefaceFamily(): FontFamily? = try {
    FontFamily(android.graphics.Typeface.createFromFile(this))
} catch (_: Throwable) {
    null
}
