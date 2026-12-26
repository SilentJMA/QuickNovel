package com.lagradost.quicknovel.ui.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.lagradost.quicknovel.R
import com.lagradost.quicknovel.ui.navigation.MainRoutes
import com.lagradost.quicknovel.ui.settings.categories.AboutSettingsScreen
import com.lagradost.quicknovel.ui.settings.categories.AdvancedSettingsScreen
import com.lagradost.quicknovel.ui.settings.categories.AppearanceSettingsScreen
import com.lagradost.quicknovel.ui.settings.categories.DownloadsSettingsScreen
import com.lagradost.quicknovel.ui.settings.categories.GeneralSettingsScreen
import com.lagradost.quicknovel.ui.settings.categories.NetworkSettingsScreen
import com.lagradost.quicknovel.ui.settings.categories.ReaderSettingsScreen
import com.mihon.presentation.settings.SearchableSettings

enum class SettingsCategory(
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    @DrawableRes val iconRes: Int,
    val route: String,
) {
    APPEARANCE(
        R.string.settings_category_appearance,
        R.string.settings_category_appearance_summary,
        R.drawable.palette_24px,
        MainRoutes.SETTINGS_APPEARANCE,
    ),
    GENERAL(
        R.string.settings_category_general,
        R.string.settings_category_general_summary,
        R.drawable.ic_outline_settings_24,
        MainRoutes.SETTINGS_GENERAL,
    ),
    READER(
        R.string.settings_category_reader,
        R.string.settings_category_reader_summary,
        R.drawable.ic_baseline_menu_book_24,
        MainRoutes.SETTINGS_READER,
    ),
    DOWNLOADS(
        R.string.settings_category_downloads,
        R.string.settings_category_downloads_summary,
        R.drawable.mobile_arrow_down_24px,
        MainRoutes.SETTINGS_DOWNLOADS,
    ),
    NETWORK(
        R.string.settings_category_network,
        R.string.settings_category_network_summary,
        R.drawable.ic_baseline_cloud_24,
        MainRoutes.SETTINGS_NETWORK,
    ),
    ADVANCED(
        R.string.settings_category_advanced,
        R.string.settings_category_advanced_summary,
        R.drawable.ic_baseline_tune_24,
        MainRoutes.SETTINGS_ADVANCED,
    ),
    ABOUT(
        R.string.settings_category_about,
        R.string.settings_category_about_summary,
        R.drawable.info_24px,
        MainRoutes.SETTINGS_ABOUT,
    ),
}

object SettingsCatalog {
    val categories: List<SettingsCategory> = SettingsCategory.entries

    fun screen(category: SettingsCategory): SearchableSettings = when (category) {
        SettingsCategory.APPEARANCE -> AppearanceSettingsScreen
        SettingsCategory.GENERAL -> GeneralSettingsScreen
        SettingsCategory.READER -> ReaderSettingsScreen
        SettingsCategory.DOWNLOADS -> DownloadsSettingsScreen
        SettingsCategory.NETWORK -> NetworkSettingsScreen
        SettingsCategory.ADVANCED -> AdvancedSettingsScreen
        SettingsCategory.ABOUT -> AboutSettingsScreen
    }
}
