package com.lagradost.cloudstream4.compose

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import com.lagradost.cloudstream4.rememberAppSettings
import com.lagradost.cloudstream4.theme.AppTheme
import com.lagradost.cloudstream4.theme.CloudStreamTheme
import com.lagradost.cloudstream4.theme.parseThemeMode
import com.mihon.presentation.LocalBackPress
import com.mihon.presentation.settings.collectAsState

@Composable
fun CloudStreamThemeAppSettings(content: @Composable () -> Unit) {
    val settings = rememberAppSettings()
    val themeMode by settings.ui.themeMode.collectAsState()
    val appTheme by settings.ui.appTheme.collectAsState()
    val themeAmoled by settings.ui.themeAmoled.collectAsState()

    CloudStreamTheme(
        mode = parseThemeMode(themeMode),
        theme = AppTheme.fromPrefValue(appTheme),
        amoled = themeAmoled,
    ) {
        val backDispatcher = checkNotNull(LocalOnBackPressedDispatcherOwner.current) {
            "No OnBackPressedDispatcherOwner was provided via LocalOnBackPressedDispatcherOwner"
        }.onBackPressedDispatcher

        CompositionLocalProvider(
            LocalBackPress provides backDispatcher::onBackPressed,
        ) {
            content()
        }
    }
}
