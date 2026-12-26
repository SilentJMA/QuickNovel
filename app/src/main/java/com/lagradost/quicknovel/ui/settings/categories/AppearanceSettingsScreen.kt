package com.lagradost.quicknovel.ui.settings.categories

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import com.lagradost.cloudstream4.rememberAppSettings
import com.lagradost.cloudstream4.theme.AppTheme
import com.lagradost.cloudstream4.theme.AppThemeMode
import com.lagradost.cloudstream4.theme.parseThemeMode
import com.lagradost.quicknovel.R
import com.lagradost.quicknovel.ui.settings.ThemeSection
import com.mihon.presentation.settings.Preference
import com.mihon.presentation.settings.SearchableSettings
import com.mihon.presentation.settings.collectAsState
import kotlinx.collections.immutable.persistentListOf

object AppearanceSettingsScreen : SearchableSettings {
    @Composable
    override fun getTitleRes(): String = stringResource(R.string.settings_category_appearance)

    @Composable
    override fun getPreferences(): List<Preference> {
        val settings = rememberAppSettings()
        val themeMode by settings.ui.themeMode.collectAsState()
        val appTheme by settings.ui.appTheme.collectAsState()
        val themeAmoled by settings.ui.themeAmoled.collectAsState()
        val mode = parseThemeMode(themeMode)
        val theme = AppTheme.fromPrefValue(appTheme)

        return persistentListOf(
            Preference.PreferenceGroup(
                title = stringResource(R.string.theme),
                preferenceItems = listOfNotNull<Preference.PreferenceItem<out Any?, out Any?>>(
                    Preference.PreferenceItem.CustomPreference(
                        title = stringResource(R.string.theme),
                    ) {
                        ThemeSection(
                            mode = mode,
                            theme = theme,
                            amoled = themeAmoled,
                            onModeChange = { settings.ui.themeMode.set(it.prefValue) },
                            onThemeChange = { settings.ui.appTheme.set(it.prefValue) },
                        )
                    },
                    if (mode != AppThemeMode.LIGHT) {
                        Preference.PreferenceItem.SwitchPreference(
                            title = stringResource(R.string.theme_pure_black),
                            preference = settings.ui.themeAmoled,
                        )
                    } else {
                        null
                    },
                )
            ),
        )
    }
}
