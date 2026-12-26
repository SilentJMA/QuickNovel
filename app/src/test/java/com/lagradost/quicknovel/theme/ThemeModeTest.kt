package com.lagradost.quicknovel.theme

import com.lagradost.cloudstream4.theme.AppThemeMode
import com.lagradost.cloudstream4.theme.parseThemeMode
import com.lagradost.cloudstream4.theme.resolveIsDark
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeModeTest {

    @Test
    fun parseThemeModeMapsEveryPrefValue() {
        assertEquals(AppThemeMode.SYSTEM, parseThemeMode("system"))
        assertEquals(AppThemeMode.LIGHT, parseThemeMode("light"))
        assertEquals(AppThemeMode.DARK, parseThemeMode("dark"))
    }

    @Test
    fun parseThemeModeFallsBackToSystem() {
        for (raw in listOf(null, "", "LIGHT", "System", " dark", "dark ", "amoled")) {
            assertEquals("raw=$raw", AppThemeMode.SYSTEM, parseThemeMode(raw))
        }
    }

    @Test
    fun prefValuesAreStable() {
        assertEquals("system", AppThemeMode.SYSTEM.prefValue)
        assertEquals("light", AppThemeMode.LIGHT.prefValue)
        assertEquals("dark", AppThemeMode.DARK.prefValue)
        for (mode in AppThemeMode.entries) {
            assertEquals(mode, parseThemeMode(mode.prefValue))
        }
    }

    @Test
    fun systemModeFollowsTheSystemBoolean() {
        assertTrue(resolveIsDark(AppThemeMode.SYSTEM, systemDark = true))
        assertFalse(resolveIsDark(AppThemeMode.SYSTEM, systemDark = false))
    }

    @Test
    fun lightModeIsAlwaysLight() {
        assertFalse(resolveIsDark(AppThemeMode.LIGHT, systemDark = true))
        assertFalse(resolveIsDark(AppThemeMode.LIGHT, systemDark = false))
    }

    @Test
    fun darkModeIsAlwaysDark() {
        assertTrue(resolveIsDark(AppThemeMode.DARK, systemDark = true))
        assertTrue(resolveIsDark(AppThemeMode.DARK, systemDark = false))
    }
}
