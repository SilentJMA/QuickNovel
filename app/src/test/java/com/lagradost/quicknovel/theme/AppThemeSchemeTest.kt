package com.lagradost.quicknovel.theme

import androidx.compose.ui.graphics.Color
import com.lagradost.cloudstream4.theme.AppTheme
import com.lagradost.cloudstream4.theme.paletteScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Test

class AppThemeSchemeTest {

    private data class PaletteExpectation(
        val theme: AppTheme,
        val darkPrimary: Long,
        val darkBackground: Long,
        val lightPrimary: Long,
        val lightBackground: Long,
    )

    private val referencePalettes = listOf(
        PaletteExpectation(AppTheme.DEFAULT, 0xFFB0C6FF, 0xFF1B1B1F, 0xFF0058CA, 0xFFFEFBFF),
        PaletteExpectation(AppTheme.CATPPUCCIN, 0xFFCBA6F7, 0xFF181825, 0xFF8839EF, 0xFFE6E9EF),
        PaletteExpectation(AppTheme.GREEN_APPLE, 0xFF7ADB8F, 0xFF0F1510, 0xFF005927, 0xFFF6FBF2),
        PaletteExpectation(AppTheme.LAVENDER, 0xFFA177FF, 0xFF111129, 0xFF6D41C8, 0xFFEDE2FF),
        PaletteExpectation(AppTheme.MIDNIGHT_DUSK, 0xFFF02475, 0xFF16151D, 0xFFBB0054, 0xFFFFFBFF),
        PaletteExpectation(AppTheme.NORD, 0xFF88C0D0, 0xFF2E3440, 0xFF5E81AC, 0xFFECEFF4),
        PaletteExpectation(AppTheme.STRAWBERRY_DAIQUIRI, 0xFFFFB2B8, 0xFF201A1A, 0xFFA10833, 0xFFFAFAFA),
        PaletteExpectation(AppTheme.TAKO, 0xFFF3B375, 0xFF21212E, 0xFF66577E, 0xFFF7F5FF),
        PaletteExpectation(AppTheme.TEAL_TURQUOISE, 0xFF40E0D0, 0xFF202125, 0xFF008080, 0xFFFAFAFA),
        PaletteExpectation(AppTheme.TIDAL_WAVE, 0xFF5ED4FC, 0xFF001C3B, 0xFF006780, 0xFFFDFBFF),
        PaletteExpectation(AppTheme.YIN_YANG, 0xFFFFFFFF, 0xFF1E1E1E, 0xFF000000, 0xFFFDFDFD),
        PaletteExpectation(AppTheme.YOTSUBA, 0xFFFFB59D, 0xFF211A18, 0xFFAE3200, 0xFFFCFCFC),
        PaletteExpectation(AppTheme.TOKYO_NIGHT, 0xFF82AAFF, 0xFF222436, 0xFF2E7DE9, 0xFFE1E2E7),
        PaletteExpectation(AppTheme.MONOCHROME, 0xFFFFFFFF, 0xFF000000, 0xFF000000, 0xFFFFFFFF),
    )

    @Test
    fun fromPrefValueRoundTripsAllFifteenThemes() {
        assertEquals(15, AppTheme.entries.size)
        for (theme in AppTheme.entries) {
            assertEquals(theme, AppTheme.fromPrefValue(theme.prefValue))
        }
    }

    @Test
    fun fromPrefValueFallsBackToDefault() {
        for (raw in listOf(null, "", "Default", "tokyo_night ", "monet2", "unknown")) {
            assertEquals("raw=$raw", AppTheme.DEFAULT, AppTheme.fromPrefValue(raw))
        }
    }

    @Test
    fun selectableWithDynamicColorReturnsAllThemesInReferenceOrder() {
        val selectable = AppTheme.selectable(dynamicColorAvailable = true)

        assertEquals(15, selectable.size)
        assertEquals(AppTheme.entries, selectable)
    }

    @Test
    fun selectableWithoutDynamicColorOmitsMonet() {
        val selectable = AppTheme.selectable(dynamicColorAvailable = false)

        assertEquals(14, selectable.size)
        assertFalse(selectable.contains(AppTheme.MONET))
        assertEquals(AppTheme.entries.filter { it != AppTheme.MONET }, selectable)
    }

    @Test
    fun palettePrimaryAndBackgroundMatchTheReferenceValues() {
        for (expected in referencePalettes) {
            val label = expected.theme.prefValue
            val dark = paletteScheme(expected.theme, isDark = true, amoled = false)
            val light = paletteScheme(expected.theme, isDark = false, amoled = false)

            assertEquals("$label dark primary", Color(expected.darkPrimary), dark.primary)
            assertEquals("$label dark background", Color(expected.darkBackground), dark.background)
            assertEquals("$label light primary", Color(expected.lightPrimary), light.primary)
            assertEquals("$label light background", Color(expected.lightBackground), light.background)
        }
    }

    @Test
    fun amoledDarkSchemesUsePureBlackSurfacesAndReferenceContainers() {
        for (expected in referencePalettes) {
            val label = expected.theme.prefValue
            val scheme = paletteScheme(expected.theme, isDark = true, amoled = true)

            assertEquals("$label background", Color.Black, scheme.background)
            assertEquals("$label surface", Color.Black, scheme.surface)
            assertEquals("$label onBackground", Color.White, scheme.onBackground)
            assertEquals("$label surfaceVariant", Color(0xFF0C0C0C), scheme.surfaceVariant)
            assertEquals("$label surfaceContainer", Color(0xFF0C0C0C), scheme.surfaceContainer)
            assertEquals("$label surfaceContainerLow", Color(0xFF0C0C0C), scheme.surfaceContainerLow)
            assertEquals("$label surfaceContainerLowest", Color(0xFF0C0C0C), scheme.surfaceContainerLowest)
            assertEquals("$label surfaceContainerHigh", Color(0xFF131313), scheme.surfaceContainerHigh)
            assertEquals("$label surfaceContainerHighest", Color(0xFF1B1B1B), scheme.surfaceContainerHighest)
        }
    }

    @Test
    fun amoledHasNoEffectOnLightSchemes() {
        for (expected in referencePalettes) {
            val label = expected.theme.prefValue
            val scheme = paletteScheme(expected.theme, isDark = false, amoled = true)

            assertEquals("$label light primary", Color(expected.lightPrimary), scheme.primary)
            assertEquals("$label light background", Color(expected.lightBackground), scheme.background)
        }
    }

    @Test
    fun monetResolvesToTheDefaultPalette() {
        assertEquals(
            Color(0xFFB0C6FF),
            paletteScheme(AppTheme.MONET, isDark = true, amoled = false).primary,
        )
        assertEquals(
            Color(0xFF1B1B1F),
            paletteScheme(AppTheme.MONET, isDark = true, amoled = false).background,
        )
        assertEquals(
            Color(0xFF0058CA),
            paletteScheme(AppTheme.MONET, isDark = false, amoled = false).primary,
        )
    }

    @Test
    fun monetAmoledKeepsTheDefaultContainerTones() {
        val scheme = paletteScheme(AppTheme.MONET, isDark = true, amoled = true)

        assertEquals(Color.Black, scheme.background)
        assertEquals(Color.Black, scheme.surface)
        assertEquals(Color.White, scheme.onBackground)
        assertEquals(Color(0xFF211F26), scheme.surfaceContainer)
        assertEquals(Color(0xFF292730), scheme.surfaceContainerHigh)
        assertEquals(Color(0xFF302E38), scheme.surfaceContainerHighest)
        assertNotEquals(Color(0xFF0C0C0C), scheme.surfaceContainer)
        assertNotEquals(Color(0xFF131313), scheme.surfaceContainerHigh)
        assertNotEquals(Color(0xFF1B1B1B), scheme.surfaceContainerHighest)
    }
}
