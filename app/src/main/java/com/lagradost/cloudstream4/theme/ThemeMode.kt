package com.lagradost.cloudstream4.theme

enum class AppThemeMode(val prefValue: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark"),
}

fun parseThemeMode(raw: String?): AppThemeMode =
    AppThemeMode.entries.firstOrNull { it.prefValue == raw } ?: AppThemeMode.SYSTEM

fun resolveIsDark(mode: AppThemeMode, systemDark: Boolean): Boolean = when (mode) {
    AppThemeMode.SYSTEM -> systemDark
    AppThemeMode.LIGHT -> false
    AppThemeMode.DARK -> true
}
