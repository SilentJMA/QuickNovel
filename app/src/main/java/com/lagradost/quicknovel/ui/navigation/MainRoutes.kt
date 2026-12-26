package com.lagradost.quicknovel.ui.navigation

import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.lagradost.quicknovel.R

/** Every destination of the app shell, and the routes that name them. */
object MainRoutes {
    const val API_NAME = "apiName"
    const val URL = "url"
    const val MAIN_CATEGORY = "mainCategory"
    const val ORDER_BY = "orderBy"
    const val TAG = "tag"

    const val DOWNLOAD = "download"
    const val UPDATES = "updates"
    const val HISTORY = "history"
    const val SEARCH = "search"
    const val SETTINGS = "settings"
    const val SETTINGS_APPEARANCE = "settings/appearance"
    const val SETTINGS_GENERAL = "settings/general"
    const val SETTINGS_READER = "settings/reader"
    const val SETTINGS_DOWNLOADS = "settings/downloads"
    const val SETTINGS_NETWORK = "settings/network"
    const val SETTINGS_ADVANCED = "settings/advanced"
    const val SETTINGS_ABOUT = "settings/about"
    const val SETTINGS_SEARCH = "settings/search"
    const val HOME = "home"

    const val MAIN_PAGE =
        "mainPage?$API_NAME={$API_NAME}&$MAIN_CATEGORY={$MAIN_CATEGORY}&" +
            "$ORDER_BY={$ORDER_BY}&$TAG={$TAG}"
    const val OPDS = "opds?$API_NAME={$API_NAME}"
    const val RESULT = "result?$URL={$URL}&$API_NAME={$API_NAME}"

    fun mainPage(
        apiName: String,
        mainCategory: Int = 0,
        orderBy: Int = 0,
        tag: Int = 0,
    ): String =
        "mainPage?$API_NAME=${Uri.encode(apiName)}&$MAIN_CATEGORY=$mainCategory&" +
            "$ORDER_BY=$orderBy&$TAG=$tag"

    fun opds(apiName: String): String = "opds?$API_NAME=${Uri.encode(apiName)}"

    fun result(url: String, apiName: String): String =
        "result?$URL=${Uri.encode(url)}&$API_NAME=${Uri.encode(apiName)}"
}

/** The bottom bar, in bar order. */
enum class MainTab(
    val route: String,
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
) {
    Download(
        MainRoutes.DOWNLOAD,
        R.string.title_download,
        R.drawable.ic_baseline_collections_bookmark_24,
    ),
    Updates(
        MainRoutes.UPDATES,
        R.string.title_updates,
        R.drawable.ic_baseline_autorenew_24,
    ),
    History(
        MainRoutes.HISTORY,
        R.string.title_history,
        R.drawable.ic_baseline_history_24,
    ),
    Search(
        MainRoutes.SEARCH,
        R.string.title_search,
        R.drawable.ic_baseline_explore_24,
    ),
    Settings(
        MainRoutes.SETTINGS,
        R.string.title_settings,
        R.drawable.ic_outline_settings_24,
    ),
}

/** Destinations that keep the bottom bar on screen; the rest are full screen. */
val bottomBarRoutes: Set<String> =
    MainTab.values().map { it.route }.toSet() + setOf(MainRoutes.HOME, MainRoutes.MAIN_PAGE)
