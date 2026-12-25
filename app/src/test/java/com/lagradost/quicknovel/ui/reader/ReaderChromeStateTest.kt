package com.lagradost.quicknovel.ui.reader

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The state the reader toolbar and its sheets are drawn from. */
class ReaderChromeStateTest {

    private fun chrome(): ReaderChrome = ReaderChrome()

    @Test
    fun aFreshReader_hasNoPanelOpen() {
        val chrome = chrome()

        assertEquals(ReaderPanel.None, chrome.panel)
        assertEquals(ReaderSettingsTab.Display, chrome.tab)
        assertNull(chrome.picker)
        assertNull(chrome.colorTarget)
        assertTrue(chrome.fonts.isEmpty())
    }

    @Test
    fun openingSettings_startsOnTheDisplayTab() {
        val chrome = chrome()
        chrome.selectTab(ReaderSettingsTab.Voice)

        chrome.show(ReaderPanel.Settings)

        assertEquals(ReaderPanel.Settings, chrome.panel)
        assertEquals(ReaderSettingsTab.Display, chrome.tab)
    }

    @Test
    fun openingAnotherPanel_keepsTheChosenSettingsTab() {
        val chrome = chrome()
        chrome.show(ReaderPanel.Settings)
        chrome.selectTab(ReaderSettingsTab.Text)

        chrome.show(ReaderPanel.Chapters)

        assertEquals(ReaderPanel.Chapters, chrome.panel)
        assertEquals(ReaderSettingsTab.Text, chrome.tab)
    }

    @Test
    fun aPickerOpensOverThePanelAndClosesAlone() {
        val chrome = chrome()
        chrome.show(ReaderPanel.Settings)
        val picker = ReaderPicker.SleepTimer(selected = 2)

        chrome.ask(picker)
        assertEquals(picker, chrome.picker)

        chrome.answer()
        assertNull(chrome.picker)
        assertEquals(ReaderPanel.Settings, chrome.panel)
    }

    @Test
    fun choosingAColourTarget_recordsWhichHalfOfThePreviewIsPicked() {
        val chrome = chrome()

        chrome.chooseColorTarget(ReaderColorTarget.Background)
        assertEquals(ReaderColorTarget.Background, chrome.colorTarget)

        chrome.chooseColorTarget(ReaderColorTarget.Text)
        assertEquals(ReaderColorTarget.Text, chrome.colorTarget)
    }

    @Test
    fun dismissing_closesThePanelThePickerAndTheColourTarget() {
        val chrome = chrome()
        chrome.show(ReaderPanel.Settings)
        chrome.ask(ReaderPicker.Languages(locales = listOf(null), selected = 0))
        chrome.chooseColorTarget(ReaderColorTarget.Text)

        chrome.dismiss()

        assertEquals(ReaderPanel.None, chrome.panel)
        assertNull(chrome.picker)
        assertNull(chrome.colorTarget)
    }

    @Test
    fun dismissing_keepsTheFontsTheSheetAlreadyLoaded() {
        val chrome = chrome()
        val offered = listOf(File("serif.ttf"), null, File("slab.ttf"))
        chrome.offerFonts(offered, selected = 2)

        chrome.dismiss()

        assertEquals(offered, chrome.fonts)
        assertEquals(2, chrome.selectedFont)
    }
}
