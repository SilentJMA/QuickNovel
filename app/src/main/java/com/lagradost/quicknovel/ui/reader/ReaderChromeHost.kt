package com.lagradost.quicknovel.ui.reader

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.lagradost.cloudstream4.AppSettings
import com.lagradost.quicknovel.CommonActivity
import com.lagradost.quicknovel.DEF_FONT_SIZE
import com.lagradost.quicknovel.DEF_HORIZONTAL_PAD
import com.lagradost.quicknovel.DEF_VERTICAL_PAD
import com.lagradost.quicknovel.R
import com.lagradost.quicknovel.ReadActivityViewModel
import com.lagradost.quicknovel.downloader.BookReader
import com.lagradost.quicknovel.reader.chapters.ChapterFilter
import com.lagradost.quicknovel.reader.chapters.ChapterQuery
import com.lagradost.quicknovel.ui.ReadingType
import com.lagradost.quicknovel.util.UIHelper.parseFontFileName
import com.lagradost.quicknovel.util.UIHelper.systemFonts
import com.lagradost.quicknovel.util.translation.models.TranslatorAgents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private const val SLEEP_TIMER_STEP_MS = 60_000L
private const val DEF_PARAGRAPH_SPACING = 7.5f

@Composable
internal fun ReaderChromeHost(chrome: ReaderChrome, viewModel: ReadActivityViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val defaultLabel = stringResource(R.string.default_text)

    val textSizeLive by viewModel.textSizeLive.observeState()
    val paddingHorizontalLive by viewModel.paddingHorizontalLive.observeState()
    val paddingVerticalLive by viewModel.paddingVerticalLive.observeState()
    val paragraphSpacingLive by viewModel.textVerticalPaddingLive.observeState()
    val fontLive by viewModel.textFontLive.observeState()
    val bionicLive by viewModel.bionicReadingLive.observeState()
    val selectableLive by viewModel.isTextSelectableLive.observeState()
    val screenAwakeLive by viewModel.screenAwakeLive.observeState()
    val showClockLive by viewModel.showTimeLive.observeState()
    val showBatteryLive by viewModel.showBatteryLive.observeState()
    val showDividerLive by viewModel.showDividerLive.observeState()
    val backgroundLive by viewModel.backgroundColorLive.observeState()
    val textColorLive by viewModel.textColorLive.observeState()
    val translateFromLive by viewModel.mlFromLanguageLive.observeState()
    val translateToLive by viewModel.mlToLanguageLive.observeState()
    val translationAgentLive by viewModel.mlTranslationAgentLive.observeState()
    val sleepTimerLive by viewModel.ttsTimerLive.observeState()
    val orientationLive by viewModel.orientationLive.observeState()
    val readingModeLive by viewModel.readingModeLive.observeState()
    val chapterRows by viewModel.chapterRows.observeState()

    val textSize = mirrored(textSizeLive, viewModel.textSize)
    val paddingHorizontal = mirrored(paddingHorizontalLive, viewModel.paddingHorizontal)
    val paddingVertical = mirrored(paddingVerticalLive, viewModel.paddingVertical)
    val paragraphSpacing = mirrored(paragraphSpacingLive, viewModel.textVerticalPadding)
    val ttsSpeed = remember { mutableStateOf(viewModel.ttsSpeed) }
    val ttsPitch = remember { mutableStateOf(viewModel.ttsPitch) }
    val scrollWithVolume = remember { mutableStateOf(viewModel.scrollWithVolume) }
    val lockTts = remember { mutableStateOf(viewModel.ttsLock) }
    val readerType = remember { mutableStateOf(viewModel.readerType) }
    val readingMode = remember { mutableStateOf(viewModel.readingMode) }
    LaunchedEffect(readingModeLive) {
        readingModeLive?.let { readingMode.value = ReaderReadingMode.fromPref(it) }
    }
    val authorNotes = remember {
        mutableStateOf(AppSettings(context.applicationContext).reader.authorNotes.get())
    }
    val font = mirrored(fontLive, viewModel.textFont)

    var filter by remember { mutableStateOf(ChapterFilter.All) }
    var query by remember { mutableStateOf("") }
    var askDownload by remember { mutableStateOf(false) }

    LaunchedEffect(chrome.panel) {
        if (chrome.panel != ReaderPanel.Chapters) return@LaunchedEffect
        filter = ChapterFilter.All
        query = ""
        viewModel.setChapterFilter(ChapterQuery(filters = setOf(ChapterFilter.All), text = ""))
    }

    val palette = remember(context) {
        val backgrounds = context.resources.getIntArray(R.array.readerBgColors)
        val textColors = context.resources.getIntArray(R.array.readerTextColors)
        backgrounds.toList().zip(textColors.toList())
    }

    val values = ReaderSettingsValues(
        tab = chrome.tab,
        textSize = textSize.value,
        horizontalPadding = paddingHorizontal.value,
        verticalPadding = paddingVertical.value,
        paragraphSpacing = paragraphSpacing.value,
        ttsSpeed = ttsSpeed.value,
        ttsPitch = ttsPitch.value,
        fontLabel = font.value.takeIf { it.isNotBlank() }?.let { parseFontFileName(it) }.orEmpty(),
        readerType = readerType.value,
        readingMode = readingMode.value,
        palette = palette,
        savedBackground = backgroundLive ?: viewModel.backgroundColor,
        savedText = textColorLive ?: viewModel.textColor,
        scrollWithVolume = scrollWithVolume.value,
        lockTts = lockTts.value,
        showClock = showClockLive ?: viewModel.showTime,
        showBattery = showBatteryLive ?: viewModel.showBattery,
        showDivider = showDividerLive ?: viewModel.showDivider,
        bionicReading = bionicLive ?: viewModel.bionicReading,
        selectableText = selectableLive ?: viewModel.isTextSelectable,
        keepScreenActive = screenAwakeLive ?: viewModel.screenAwake,
        authorNotes = authorNotes.value,
        canReload = viewModel.canReload(),
        onlineTranslation = (translationAgentLive ?: viewModel.mlTranslationAgent) != TranslatorAgents.OFFLINE.name,
        translationTitle = translationTitle(viewModel),
        translateFrom = ReadActivityViewModel.MLSettings.fromShortToDisplay(
            translateFromLive ?: viewModel.mlFromLanguage
        ),
        translateTo = ReadActivityViewModel.MLSettings.fromShortToDisplay(
            translateToLive ?: viewModel.mlToLanguage
        ),
    )

    val actions = ReaderSettingsActions(
        onTextSize = { textSize.value = it; viewModel.textSize = it },
        onHorizontalPadding = { paddingHorizontal.value = it; viewModel.paddingHorizontal = it },
        onVerticalPadding = { paddingVertical.value = it; viewModel.paddingVertical = it },
        onParagraphSpacing = { paragraphSpacing.value = it; viewModel.textVerticalPadding = it },
        onTtsSpeed = { ttsSpeed.value = it; viewModel.ttsSpeed = it },
        onTtsPitch = { ttsPitch.value = it; viewModel.ttsPitch = it },
        onResetTextSize = { textSize.value = DEF_FONT_SIZE; viewModel.textSize = DEF_FONT_SIZE },
        onResetHorizontalPadding = {
            paddingHorizontal.value = DEF_HORIZONTAL_PAD
            viewModel.paddingHorizontal = DEF_HORIZONTAL_PAD
        },
        onResetVerticalPadding = {
            paddingVertical.value = DEF_VERTICAL_PAD
            viewModel.paddingVertical = DEF_VERTICAL_PAD
        },
        onResetParagraphSpacing = {
            paragraphSpacing.value = DEF_PARAGRAPH_SPACING
            viewModel.textVerticalPadding = DEF_PARAGRAPH_SPACING
        },
        onResetTtsSpeed = { ttsSpeed.value = 1f; viewModel.ttsSpeed = 1f },
        onResetTtsPitch = { ttsPitch.value = 1f; viewModel.ttsPitch = 1f },
        onResetFont = { font.value = ""; viewModel.textFont = "" },
        onResetReaderType = { readerType.value = ReadingType.DEFAULT; viewModel.readerType = ReadingType.DEFAULT },
        onPickFont = {
            val items = listOf<File?>(null) + systemFonts.toList()
            val selected = items.indexOfFirst { it?.name == font.value }
            chrome.offerFonts(items, selected.coerceAtLeast(0))
            chrome.show(ReaderPanel.Font)
        },
        onPickReaderType = {
            chrome.ask(ReaderPicker.ReadingTypes(ReadingType.entries.indexOf(readerType.value)))
        },
        onPickReadingMode = {
            chrome.ask(ReaderPicker.ReadingModes(ReaderReadingMode.entries.indexOf(readingMode.value)))
        },
        onScrollWithVolume = { scrollWithVolume.value = it; viewModel.scrollWithVolume = it },
        onLockTts = { lockTts.value = it; viewModel.ttsLock = it },
        onShowClock = { viewModel.showTime = it },
        onShowBattery = { viewModel.showBattery = it },
        onShowDivider = { viewModel.showDivider = it },
        onBionicReading = { viewModel.bionicReading = it },
        onSelectableText = { viewModel.isTextSelectable = it },
        onKeepScreenActive = { viewModel.screenAwake = it },
        onAuthorNotes = {
            authorNotes.value = it
            AppSettings(context.applicationContext).reader.authorNotes.set(it)
            viewModel.refreshChapters()
        },
        onReloadChapter = {
            CommonActivity.showToast(context.getString(R.string.reload_chapter_format, ""))
            viewModel.reloadChapter()
        },
        onOnlineTranslation = { online ->
            viewModel.mlTranslationAgent = if (online) {
                TranslatorAgents.ONLINE.name
            } else {
                TranslatorAgents.OFFLINE.name
            }
            if (!online && viewModel.mlFromLanguage == ReadActivityViewModel.MLSettings.AUTO_LANG) {
                viewModel.mlFromLanguage = "en"
            }
        },
        onPickTranslateFrom = {
            val online = values.onlineTranslation
            val entries = if (online) {
                ReadActivityViewModel.MLSettings.mapOnlineList
            } else {
                ReadActivityViewModel.MLSettings.mapList
            }
            chrome.ask(
                ReaderPicker.TranslateFrom(
                    entries = entries,
                    selected = entries.indexOfFirst { it.first == viewModel.mlFromLanguage },
                )
            )
        },
        onPickTranslateTo = {
            val entries = ReadActivityViewModel.MLSettings.mapList
            chrome.ask(
                ReaderPicker.TranslateTo(
                    entries = entries,
                    selected = entries.indexOfFirst { it.first == viewModel.mlToLanguage },
                )
            )
        },
        onApplyTranslation = {
            scope.launch(Dispatchers.IO) {
                try {
                    if (viewModel.requireMLDownload()) {
                        withContext(Dispatchers.Main) { askDownload = true }
                    } else {
                        viewModel.applyMLSettings(false)
                        withContext(Dispatchers.Main) { chrome.dismiss() }
                    }
                } catch (t: Throwable) {
                    CommonActivity.showToast(t.message ?: t.toString())
                }
            }
        },
        onPickLanguage = {
            scope.launch {
                val tts = withContext(Dispatchers.IO) {
                    runCatching { viewModel.ttsSession?.requireTTS() }.getOrNull()
                } ?: return@launch
                val locales = mutableListOf<Locale?>(null).apply {
                    addAll(tts.availableLanguages?.filterNotNull() ?: emptySet())
                }
                val selected = locales.indexOf(tts.voice?.locale)
                chrome.ask(ReaderPicker.Languages(locales, selected.coerceAtLeast(0)))
            }
        },
        onPickVoice = {
            scope.launch {
                val tts = withContext(Dispatchers.IO) {
                    runCatching { viewModel.ttsSession?.requireTTS() }.getOrNull()
                } ?: return@launch
                val matchAgainst = runCatching { tts.voice?.locale }.getOrNull()
                val choices = mutableListOf(ReaderVoice(defaultLabel, null))
                choices.addAll(
                    tts.voices
                        .filterNotNull()
                        .filter { it.locale == matchAgainst }
                        .sortedBy { it.name }
                        .map { voice ->
                            ReaderVoice(
                                label = voice.name + if (voice.isNetworkConnectionRequired) " (☁)" else "",
                                voice = voice,
                            )
                        }
                )
                val selected = choices.indexOfFirst { it.voice == tts.voice }
                chrome.ask(ReaderPicker.Voices(choices, selected.coerceAtLeast(0)))
            }
        },
        onResetLanguage = { viewModel.setTTSLanguage(null) },
        onResetVoice = { viewModel.setTTSVoice(null) },
        onPickSleepTimer = {
            val minutes = ((sleepTimerLive ?: viewModel.ttsTimer) / SLEEP_TIMER_STEP_MS).toInt()
            chrome.ask(ReaderPicker.SleepTimer(minutes.coerceIn(0, MAX_SLEEP_TIMER_MINUTES)))
        },
        onColorPreset = { background, text ->
            viewModel.backgroundColor = background
            viewModel.textColor = text
        },
        onChooseColor = { chrome.show(ReaderPanel.Color) },
    )

    val chapterUi = ReaderChapterUi(
        rows = chapterRows.orEmpty(),
        offset = viewModel.chapterOffset,
        currentIndex = viewModel.currentChapterIndex,
        filter = filter,
        query = query,
    )
    val chapterActions = ReaderChapterActions(
        onFilter = {
            filter = it
            viewModel.setChapterFilter(ChapterQuery(filters = setOf(it), text = query))
        },
        onQuery = {
            query = it
            viewModel.setChapterFilter(ChapterQuery(filters = setOf(filter), text = it))
        },
        onOpen = { row ->
            viewModel.seekToChapter(row.index - viewModel.chapterOffset)
            chrome.dismiss()
        },
        onBookmark = { row -> viewModel.toggleChapterBookmark(row.index - viewModel.chapterOffset) },
        onRead = { row -> viewModel.setChapterRead(row.index - viewModel.chapterOffset, !row.read) },
        onExport = {
            val bookId = viewModel.book.id
            scope.launch { BookReader.exportEpub(bookId) }
            chrome.dismiss()
        },
    )

    when (chrome.panel) {
        ReaderPanel.None -> Unit

        ReaderPanel.Settings -> ReaderSettingsSheet(
            values = values,
            actions = actions,
            onTab = chrome::selectTab,
            onDismiss = chrome::dismiss,
        )

        ReaderPanel.Chapters -> ReaderChapterSheet(
            ui = chapterUi,
            actions = chapterActions,
            onDismiss = chrome::dismiss,
        )

        ReaderPanel.Font -> ReaderFontDialog(
            fonts = chrome.fonts,
            selected = chrome.selectedFont,
            onPick = { index ->
                val file = chrome.fonts.getOrNull(index)
                font.value = file?.name.orEmpty()
                viewModel.textFont = file?.name.orEmpty()
                chrome.dismiss()
            },
            onDismiss = chrome::dismiss,
        )

        ReaderPanel.Rotation -> ReaderRotationDialog(
            current = orientationLive ?: viewModel.orientation,
            onPick = { type ->
                viewModel.orientation = type.prefValue
                chrome.dismiss()
            },
            onDismiss = chrome::dismiss,
        )

        ReaderPanel.Color -> {
            val target = chrome.colorTarget
            if (target == null) {
                ReaderColorTargetDialog(
                    onPick = chrome::chooseColorTarget,
                    onDismiss = chrome::dismiss,
                )
            } else {
                ReaderColorDialog(
                    target = target,
                    current = when (target) {
                        ReaderColorTarget.Background -> backgroundLive ?: viewModel.backgroundColor
                        ReaderColorTarget.Text -> textColorLive ?: viewModel.textColor
                    },
                    onPick = { picked ->
                        when (target) {
                            ReaderColorTarget.Background -> viewModel.backgroundColor = picked
                            ReaderColorTarget.Text -> viewModel.textColor = picked
                        }
                        chrome.dismiss()
                    },
                    onDismiss = chrome::dismiss,
                )
            }
        }
    }

    if (askDownload) {
        ReaderDownloadTranslationDialog(
            onConfirm = {
                askDownload = false
                viewModel.applyMLSettings(true)
                chrome.dismiss()
            },
            onDismiss = { askDownload = false },
        )
    }

    chrome.picker?.let { picker ->
        ReaderPickerDialog(
            picker = picker,
            onPick = { index ->
                answerPicker(viewModel, picker, index)
                chrome.answer()
            },
            onDismiss = chrome::answer,
        )
    }
}

private fun answerPicker(viewModel: ReadActivityViewModel, picker: ReaderPicker, index: Int) {
    when (picker) {
        is ReaderPicker.Languages -> viewModel.setTTSLanguage(picker.locales.getOrNull(index))
        is ReaderPicker.Voices -> viewModel.setTTSVoice(picker.choices.getOrNull(index)?.voice)
        is ReaderPicker.SleepTimer -> {
            viewModel.ttsTimer = if (index == 0) 0L else index * SLEEP_TIMER_STEP_MS
        }

        is ReaderPicker.ReadingTypes -> {
            viewModel.readerType = ReadingType.entries.getOrNull(index) ?: ReadingType.DEFAULT
        }

        is ReaderPicker.ReadingModes -> {
            viewModel.readingMode = ReaderReadingMode.entries.getOrNull(index) ?: ReaderReadingMode.PAGE
        }

        is ReaderPicker.TranslateFrom -> {
            picker.entries.getOrNull(index)?.let { viewModel.mlFromLanguage = it.first }
        }

        is ReaderPicker.TranslateTo -> {
            picker.entries.getOrNull(index)?.let { viewModel.mlToLanguage = it.first }
        }
    }
}

@Composable
private fun translationTitle(viewModel: ReadActivityViewModel): String {
    val base = stringResource(R.string.google_translate)
    val settings = viewModel.mlSettings
    return if (settings.isInvalid()) {
        base
    } else {
        "$base (${settings.fromDisplay} -> ${settings.toDisplay})"
    }
}

@Composable
private fun <T : Any> mirrored(live: T?, fallback: T): MutableState<T> {
    val state = remember { mutableStateOf(live ?: fallback) }
    LaunchedEffect(live) {
        if (live != null) state.value = live
    }
    return state
}
