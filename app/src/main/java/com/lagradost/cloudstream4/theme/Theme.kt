package com.lagradost.cloudstream4.theme

import androidx.compose.animation.core.InfiniteTransition
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

internal val LocalSharedInfiniteTransition = staticCompositionLocalOf<InfiniteTransition> { throw NotImplementedError() }

@Composable
fun appThemeScheme(theme: AppTheme, mode: AppThemeMode, amoled: Boolean): ColorScheme {
    val isDark = resolveIsDark(mode, isSystemInDarkTheme())
    val context = LocalContext.current
    return remember(theme, isDark, amoled, context) {
        if (theme == AppTheme.MONET) {
            dynamicThemeScheme(context, isDark, amoled)
        } else {
            paletteScheme(theme, isDark, amoled)
        }
    }
}

/**
 * Global synchronized animation, so many items in e.g. a LazyList can animate at the same time,
 * even if they appeared at different times
 * */
@Composable
@ReadOnlyComposable
fun MaterialTheme.infiniteSharedTransition() = LocalSharedInfiniteTransition.current

@Composable
fun CloudStreamPreviewTheme(
    theme: AppTheme = AppTheme.DEFAULT,
    amoled: Boolean = false,
    mode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    CloudStreamTheme(mode = mode, theme = theme, amoled = amoled, content = content)
}

@Composable
fun CloudStreamTheme(
    mode: AppThemeMode = AppThemeMode.SYSTEM,
    theme: AppTheme = AppTheme.DEFAULT,
    amoled: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = appThemeScheme(theme, mode, amoled)
    val globalTransition = rememberInfiniteTransition(label = "GlobalSharedTransition")
    CompositionLocalProvider(LocalSharedInfiniteTransition provides globalTransition) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content,
            typography = AppFont.typography
        )
    }
}