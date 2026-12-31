package com.lagradost.quicknovel.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lagradost.cloudstream4.compose.RoundedShape
import com.lagradost.quicknovel.R
import com.lagradost.quicknovel.ui.ReadingType
import com.mihon.material.LabeledCheckbox
import com.mihon.material.padding
import kotlin.math.roundToInt

internal data class ReaderSettingsValues(
    val tab: ReaderSettingsTab,
    val textSize: Int,
    val horizontalPadding: Int,
    val verticalPadding: Int,
    val paragraphSpacing: Float,
    val ttsSpeed: Float,
    val ttsPitch: Float,
    val fontLabel: String,
    val readerType: ReadingType,
    val readingMode: ReaderReadingMode,
    val palette: List<Pair<Int, Int>>,
    val savedBackground: Int,
    val savedText: Int,
    val scrollWithVolume: Boolean,
    val lockTts: Boolean,
    val showClock: Boolean,
    val showBattery: Boolean,
    val showDivider: Boolean,
    val bionicReading: Boolean,
    val selectableText: Boolean,
    val keepScreenActive: Boolean,
    val authorNotes: Boolean,
    val canReload: Boolean,
    val onlineTranslation: Boolean,
    val translationTitle: String,
    val translateFrom: String,
    val translateTo: String,
)

internal data class ReaderSettingsActions(
    val onTextSize: (Int) -> Unit,
    val onHorizontalPadding: (Int) -> Unit,
    val onVerticalPadding: (Int) -> Unit,
    val onParagraphSpacing: (Float) -> Unit,
    val onTtsSpeed: (Float) -> Unit,
    val onTtsPitch: (Float) -> Unit,
    val onResetTextSize: () -> Unit,
    val onResetHorizontalPadding: () -> Unit,
    val onResetVerticalPadding: () -> Unit,
    val onResetParagraphSpacing: () -> Unit,
    val onResetTtsSpeed: () -> Unit,
    val onResetTtsPitch: () -> Unit,
    val onResetFont: () -> Unit,
    val onResetReaderType: () -> Unit,
    val onPickFont: () -> Unit,
    val onPickReaderType: () -> Unit,
    val onPickReadingMode: () -> Unit,
    val onScrollWithVolume: (Boolean) -> Unit,
    val onLockTts: (Boolean) -> Unit,
    val onShowClock: (Boolean) -> Unit,
    val onShowBattery: (Boolean) -> Unit,
    val onShowDivider: (Boolean) -> Unit,
    val onBionicReading: (Boolean) -> Unit,
    val onSelectableText: (Boolean) -> Unit,
    val onKeepScreenActive: (Boolean) -> Unit,
    val onAuthorNotes: (Boolean) -> Unit,
    val onReloadChapter: () -> Unit,
    val onOnlineTranslation: (Boolean) -> Unit,
    val onPickTranslateFrom: () -> Unit,
    val onPickTranslateTo: () -> Unit,
    val onApplyTranslation: () -> Unit,
    val onPickLanguage: () -> Unit,
    val onPickVoice: () -> Unit,
    val onResetLanguage: () -> Unit,
    val onResetVoice: () -> Unit,
    val onPickSleepTimer: () -> Unit,
    val onColorPreset: (background: Int, text: Int) -> Unit,
    val onChooseColor: () -> Unit,
)

internal val ReaderSettingsTab.titleRes: Int
    get() = when (this) {
        ReaderSettingsTab.Display -> R.string.read_display_settings
        ReaderSettingsTab.Translation -> R.string.tab_translation
        ReaderSettingsTab.Voice -> R.string.tts_voice
        ReaderSettingsTab.Text -> R.string.read_text_size
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReaderSettingsSheet(
    values: ReaderSettingsValues,
    actions: ReaderSettingsActions,
    onTab: (ReaderSettingsTab) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        onDismissRequest = onDismiss,
        dragHandle = {},
        shape = RectangleShape,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .semantics { testTagsAsResourceId = true }
        ) {
            SecondaryScrollableTabRow(
                selectedTabIndex = values.tab.ordinal,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.onBackground,
                edgePadding = 0.dp,
            ) {
                ReaderSettingsTab.entries.forEach { tab ->
                    Tab(
                        selected = tab == values.tab,
                        onClick = { onTab(tab) },
                        text = {
                            Text(
                                text = stringResource(tab.titleRes),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        horizontal = MaterialTheme.padding.medium,
                        vertical = MaterialTheme.padding.small,
                    ),
            ) {
                when (values.tab) {
                    ReaderSettingsTab.Display -> ReaderDisplaySettings(values, actions)
                    ReaderSettingsTab.Translation -> ReaderTranslationSettings(values, actions)
                    ReaderSettingsTab.Voice -> ReaderVoiceSettings(values, actions)
                    ReaderSettingsTab.Text -> ReaderTextSettings(values, actions)
                }
            }
        }
    }
}

@Composable
private fun ReaderDisplaySettings(values: ReaderSettingsValues, actions: ReaderSettingsActions) {
    if (values.canReload) {
        ReaderValueButton(value = stringResource(R.string.reload_chapter), onClick = actions.onReloadChapter)
    }
    ReaderCheck(stringResource(R.string.scroll_with_volume_keys), values.scrollWithVolume, actions.onScrollWithVolume)
    ReaderCheck(stringResource(R.string.lock_tts), values.lockTts, actions.onLockTts)
    ReaderCheck(stringResource(R.string.show_time), values.showClock, actions.onShowClock)
    ReaderCheck(stringResource(R.string.show_battery), values.showBattery, actions.onShowBattery)
    ReaderCheck(stringResource(R.string.show_reading_progress), values.showDivider, actions.onShowDivider)
    ReaderCheck(stringResource(R.string.bionic_reading), values.bionicReading, actions.onBionicReading)
    ReaderCheck(stringResource(R.string.selectable_text), values.selectableText, actions.onSelectableText)
    ReaderCheck(stringResource(R.string.keep_screen_active), values.keepScreenActive, actions.onKeepScreenActive)
    ReaderCheck(stringResource(R.string.show_authors_notes), values.authorNotes, actions.onAuthorNotes)
    ReaderLabel(stringResource(R.string.reading_mode))
    ReaderValueButton(
        value = stringResource(values.readingMode.labelRes),
        onClick = actions.onPickReadingMode,
        modifier = Modifier.testTag(ReaderTags.SETTINGS_MODE),
    )
    ReaderLabel(stringResource(R.string.scroll_type))
    ReaderValueButton(
        value = stringResource(values.readerType.stringRes),
        onClick = actions.onPickReaderType,
        onReset = actions.onResetReaderType,
    )
}

@Composable
private fun ReaderTranslationSettings(values: ReaderSettingsValues, actions: ReaderSettingsActions) {
    Text(
        text = values.translationTitle,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = MaterialTheme.padding.small),
    )
    ReaderLabel(stringResource(R.string.translate_from))
    ReaderValueButton(values.translateFrom, actions.onPickTranslateFrom)
    ReaderLabel(stringResource(R.string.translate_to))
    ReaderValueButton(values.translateTo, actions.onPickTranslateTo)
    ReaderValueButton(stringResource(R.string.sort_apply), actions.onApplyTranslation)
    ReaderCheck(stringResource(R.string.online_translate), values.onlineTranslation, actions.onOnlineTranslation)
}

@Composable
private fun ReaderVoiceSettings(values: ReaderSettingsValues, actions: ReaderSettingsActions) {
    ReaderValueButton(
        value = stringResource(R.string.tts_locale),
        onClick = actions.onPickLanguage,
        onReset = actions.onResetLanguage,
    )
    ReaderValueButton(
        value = stringResource(R.string.tts_voice),
        onClick = actions.onPickVoice,
        onReset = actions.onResetVoice,
    )
    ReaderValueButton(stringResource(R.string.sleep_timer), actions.onPickSleepTimer)
    ReaderSlider(
        label = stringResource(R.string.tts_speed),
        value = values.ttsSpeed,
        range = 0.1f..7f,
        step = 0.1f,
        onChange = actions.onTtsSpeed,
        onReset = actions.onResetTtsSpeed,
    )
    ReaderSlider(
        label = stringResource(R.string.tts_pitch),
        value = values.ttsPitch,
        range = 0.1f..3f,
        step = 0.1f,
        onChange = actions.onTtsPitch,
        onReset = actions.onResetTtsPitch,
    )
}

@Composable
private fun ReaderTextSettings(values: ReaderSettingsValues, actions: ReaderSettingsActions) {
    ReaderLabel(stringResource(R.string.reader_font))
    ReaderValueButton(
        value = values.fontLabel.ifBlank { stringResource(R.string.default_text) },
        onClick = actions.onPickFont,
        onReset = actions.onResetFont,
    )
    ReaderSlider(
        label = stringResource(R.string.text_size),
        value = values.textSize.toFloat(),
        range = 10f..30f,
        step = 1f,
        onChange = { actions.onTextSize(it.roundToInt()) },
        onReset = actions.onResetTextSize,
    )
    ReaderSlider(
        label = stringResource(R.string.text_padding),
        value = values.horizontalPadding.toFloat(),
        range = 0f..50f,
        step = 1f,
        onChange = { actions.onHorizontalPadding(it.roundToInt()) },
        onReset = actions.onResetHorizontalPadding,
    )
    ReaderSlider(
        label = stringResource(R.string.text_padding_top),
        value = values.verticalPadding.toFloat(),
        range = 0f..50f,
        step = 1f,
        onChange = { actions.onVerticalPadding(it.roundToInt()) },
        onReset = actions.onResetVerticalPadding,
    )
    ReaderSlider(
        label = stringResource(R.string.paragraph_spacing),
        value = values.paragraphSpacing,
        range = 0f..30f,
        step = 0.5f,
        onChange = actions.onParagraphSpacing,
        onReset = actions.onResetParagraphSpacing,
    )
    ReaderLabel(stringResource(R.string.read_color))
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = MaterialTheme.padding.small),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        values.palette.forEach { (background, text) ->
            ReaderColorSwatch(
                background = background,
                selected = background == values.savedBackground && text == values.savedText,
                onClick = { actions.onColorPreset(background, text) },
            )
        }
        ReaderCustomColorSwatch(actions.onChooseColor)
    }
}

@Composable
private fun ReaderColorSwatch(background: Int, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .background(Color(background), CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.3f), CircleShape)
            .selectable(selected = selected, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(
                painter = painterResource(R.drawable.ic_baseline_check_24),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
            )
        }
    }
}

@Composable
private fun ReaderCustomColorSwatch(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .border(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.3f), CircleShape)
            .selectable(selected = false, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_baseline_add_24),
            contentDescription = stringResource(R.string.reading_color),
            tint = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
private fun ReaderCheck(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    LabeledCheckbox(label = label, checked = checked, onCheckedChange = onChange)
}

@Composable
private fun ReaderLabel(label: String) {
    Text(
        text = label,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = MaterialTheme.padding.small),
    )
}

@Composable
private fun ReaderValueButton(
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onReset: (() -> Unit)? = null,
) {
    var menu by remember { mutableStateOf(false) }
    val resetLabel = stringResource(R.string.reset_value)
    Box(modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = MaterialTheme.padding.extraSmall)
                .heightIn(min = 48.dp)
                .clip(RoundedShape())
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedShape())
                .combinedClickable(
                    onLongClickLabel = if (onReset != null) resetLabel else null,
                    onLongClick = if (onReset != null) ({ menu = true }) else null,
                    onClick = onClick,
                )
                .padding(horizontal = MaterialTheme.padding.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text(resetLabel) },
                onClick = {
                    menu = false
                    onReset?.invoke()
                },
            )
        }
    }
}

@Composable
private fun ReaderSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    step: Float,
    onChange: (Float) -> Unit,
    onReset: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    val resetLabel = stringResource(R.string.reset_value)
    val shown = quantize(value, range, step)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = MaterialTheme.padding.small)
    ) {
        Box {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { menu = true }
                        .padding(vertical = MaterialTheme.padding.extraSmall),
                )
                Text(
                    text = shown.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text(resetLabel) },
                    onClick = {
                        menu = false
                        onReset()
                    },
                )
            }
        }
        Slider(
            value = shown,
            onValueChange = { onChange(quantize(it, range, step)) },
            valueRange = range,
            steps = stepsOf(range, step),
        )
    }
}

private fun quantize(value: Float, range: ClosedFloatingPointRange<Float>, step: Float): Float {
    if (step <= 0f) return value.coerceIn(range)
    val index = ((value - range.start) / step).roundToInt()
    return (range.start + index * step).coerceIn(range)
}

private fun stepsOf(range: ClosedFloatingPointRange<Float>, step: Float): Int {
    if (step <= 0f) return 0
    return (((range.endInclusive - range.start) / step).roundToInt() - 1).coerceAtLeast(0)
}
