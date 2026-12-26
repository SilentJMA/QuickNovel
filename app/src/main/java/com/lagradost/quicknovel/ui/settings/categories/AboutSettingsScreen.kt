package com.lagradost.quicknovel.ui.settings.categories

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.lagradost.quicknovel.BuildConfig
import com.lagradost.quicknovel.R
import com.lagradost.quicknovel.update.buildLabel
import com.lagradost.quicknovel.util.AppUtils.openInBrowser
import com.mihon.presentation.settings.Preference
import com.mihon.presentation.settings.SearchableSettings
import kotlinx.collections.immutable.persistentListOf

private const val PROJECT_URL = "https://github.com/SilentJMA/QuickNovel"

object AboutSettingsScreen : SearchableSettings {
    @Composable
    override fun getTitleRes(): String = stringResource(R.string.settings_category_about)

    @Composable
    override fun getPreferences(): List<Preference> = persistentListOf(
        Preference.PreferenceGroup(
            title = stringResource(R.string.info),
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.InfoPreference(
                    buildLabel(BuildConfig.UPDATE_TAG, BuildConfig.VERSION_NAME)
                ),
                Preference.PreferenceItem.TextPreference(
                    icon = painterResource(R.drawable.ic_github_logo),
                    title = "Github",
                    subtitle = "https://github.com/SilentJMA/QuickNovel",
                    onClick = {
                        openInBrowser(PROJECT_URL)
                    }
                ),
            )
        ),
    )
}
