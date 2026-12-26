package com.lagradost.quicknovel.ui.settings.categories

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.lagradost.cloudstream4.rememberAppSettings
import com.lagradost.quicknovel.FileHelper
import com.lagradost.quicknovel.R
import com.lagradost.quicknovel.downloader.BookLimiter
import com.lagradost.quicknovel.ui.settings.getFilePreference
import com.mihon.common.preference.AndroidPreferenceStore
import com.mihon.presentation.settings.Preference
import com.mihon.presentation.settings.SearchableSettings
import kotlinx.collections.immutable.persistentListOf

object DownloadsSettingsScreen : SearchableSettings {
    @Composable
    override fun getTitleRes(): String = stringResource(R.string.settings_category_downloads)

    @Composable
    override fun getPreferences(): List<Preference> {
        val store = AndroidPreferenceStore(LocalContext.current)
        val settings = rememberAppSettings()

        val downloads =
            getFilePreference(FileHelper.epub, store, stringResource(R.string.download_path_pref))

        return persistentListOf(
            Preference.PreferenceGroup(
                title = stringResource(R.string.download),
                preferenceItems = persistentListOf(
                    downloads,
                    Preference.PreferenceItem.SwitchPreference(
                        icon = painterResource(R.drawable.baseline_save_as_24),
                        title = stringResource(R.string.epub_name_chapter_and_source),
                        subtitle = stringResource(R.string.epub_name_chapter_and_source_desc),
                        preference = settings.reader.epubNameWithChapterAndSource,
                    ),
                    Preference.PreferenceItem.SliderPreference(
                        preference = settings.downloads.maxConcurrentDownloads,
                        title = stringResource(R.string.max_concurrent_downloads),
                        icon = painterResource(R.drawable.arrow_or_edge),
                        valueRange = 1..30,
                        onValueChanged = { newCapacity ->
                            BookLimiter.changeCapacity(newCapacity)
                            return@SliderPreference true
                        }
                    )
                )
            ),
        )
    }
}
