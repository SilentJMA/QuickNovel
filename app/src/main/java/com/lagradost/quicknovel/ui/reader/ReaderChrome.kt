package com.lagradost.quicknovel.ui.reader

import android.speech.tts.Voice
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.util.Locale

internal enum class ReaderPanel { None, Settings, Chapters, Font, Rotation, Color }

internal enum class ReaderSettingsTab { Display, Translation, Voice, Text }

internal enum class ReaderColorTarget { Background, Text }

internal data class ReaderVoice(val label: String, val voice: Voice?)

internal sealed interface ReaderPicker {
    data class Languages(val locales: List<Locale?>, val selected: Int) : ReaderPicker
    data class Voices(val choices: List<ReaderVoice>, val selected: Int) : ReaderPicker
    data class SleepTimer(val selected: Int) : ReaderPicker
    data class ReadingTypes(val selected: Int) : ReaderPicker
    data class ReadingModes(val selected: Int) : ReaderPicker
    data class TranslateFrom(val entries: List<Pair<String, String>>, val selected: Int) : ReaderPicker
    data class TranslateTo(val entries: List<Pair<String, String>>, val selected: Int) : ReaderPicker
}

internal class ReaderChrome {
    var panel by mutableStateOf(ReaderPanel.None)
        private set
    var tab by mutableStateOf(ReaderSettingsTab.Display)
        private set
    var picker by mutableStateOf<ReaderPicker?>(null)
        private set
    var colorTarget by mutableStateOf<ReaderColorTarget?>(null)
        private set
    var fonts by mutableStateOf<List<File?>>(emptyList())
        private set
    var selectedFont by mutableStateOf(0)
        private set

    fun show(panel: ReaderPanel) {
        if (panel == ReaderPanel.Settings) tab = ReaderSettingsTab.Display
        this.panel = panel
    }

    fun selectTab(tab: ReaderSettingsTab) {
        this.tab = tab
    }

    fun ask(picker: ReaderPicker) {
        this.picker = picker
    }

    fun answer() {
        picker = null
    }

    fun chooseColorTarget(target: ReaderColorTarget) {
        colorTarget = target
    }

    fun offerFonts(fonts: List<File?>, selected: Int) {
        this.fonts = fonts
        selectedFont = selected
    }

    fun dismiss() {
        panel = ReaderPanel.None
        picker = null
        colorTarget = null
    }
}
