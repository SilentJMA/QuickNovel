package com.lagradost.cloudstream4.theme

import android.content.SharedPreferences
import com.mihon.common.preference.PreferenceStore

object ThemePrefKeys {
    const val MODE = "theme_mode_key"
    const val THEME = "app_theme_key"
    const val AMOLED = "theme_amoled_key"
    const val LEGACY_THEME = "theme_key"
    const val LEGACY_COLOR = "primary_color_key"
}

data class AppThemeState(
    val mode: AppThemeMode,
    val theme: AppTheme,
    val amoled: Boolean,
)

fun legacyThemeState(themeKey: String?, primaryColorKey: String?): AppThemeState {
    val derived = when (themeKey) {
        "Light" -> AppThemeState(AppThemeMode.LIGHT, AppTheme.DEFAULT, false)
        "Black" -> AppThemeState(AppThemeMode.DARK, AppTheme.DEFAULT, false)
        "Amoled", "AmoledLight" -> AppThemeState(AppThemeMode.DARK, AppTheme.DEFAULT, true)
        "Monet" -> AppThemeState(AppThemeMode.DARK, AppTheme.MONET, false)
        "Dracula", "SilentBlue" -> AppThemeState(AppThemeMode.DARK, AppTheme.DEFAULT, false)
        "Lavender" -> AppThemeState(AppThemeMode.LIGHT, AppTheme.LAVENDER, false)
        else -> AppThemeState(AppThemeMode.SYSTEM, AppTheme.DEFAULT, false)
    }
    val theme = when (primaryColorKey) {
        "GreenApple" -> AppTheme.GREEN_APPLE
        "Lavender" -> AppTheme.LAVENDER
        "Monet", "Monet2" -> AppTheme.MONET
        else -> derived.theme
    }
    return derived.copy(theme = theme)
}

fun migrateThemePreferences(preferences: PreferenceStore) {
    val stored = preferences.getAll()
    if (stored.containsKey(ThemePrefKeys.MODE) ||
        stored.containsKey(ThemePrefKeys.THEME) ||
        stored.containsKey(ThemePrefKeys.AMOLED)
    ) {
        return
    }
    val state = legacyThemeState(
        themeKey = stored[ThemePrefKeys.LEGACY_THEME] as? String,
        primaryColorKey = stored[ThemePrefKeys.LEGACY_COLOR] as? String,
    )
    preferences.getString(ThemePrefKeys.MODE, AppThemeMode.SYSTEM.prefValue).set(state.mode.prefValue)
    preferences.getString(ThemePrefKeys.THEME, AppTheme.DEFAULT.prefValue).set(state.theme.prefValue)
    preferences.getBoolean(ThemePrefKeys.AMOLED, false).set(state.amoled)
}

fun readThemeState(sharedPreferences: SharedPreferences): AppThemeState {
    val hasNewKeys = sharedPreferences.contains(ThemePrefKeys.MODE) ||
        sharedPreferences.contains(ThemePrefKeys.THEME) ||
        sharedPreferences.contains(ThemePrefKeys.AMOLED)
    if (hasNewKeys) {
        return AppThemeState(
            mode = parseThemeMode(sharedPreferences.getString(ThemePrefKeys.MODE, null)),
            theme = AppTheme.fromPrefValue(sharedPreferences.getString(ThemePrefKeys.THEME, null)),
            amoled = sharedPreferences.getBoolean(ThemePrefKeys.AMOLED, false),
        )
    }
    return legacyThemeState(
        themeKey = sharedPreferences.getString(ThemePrefKeys.LEGACY_THEME, null),
        primaryColorKey = sharedPreferences.getString(ThemePrefKeys.LEGACY_COLOR, null),
    )
}
