package com.lagradost.quicknovel.ui.settings.search

import com.lagradost.quicknovel.ui.settings.SettingsCategory

data class SettingsSearchEntry(
    val title: String,
    val subtitle: String?,
    val category: SettingsCategory,
    val categoryTitle: String,
    val groupTitle: String?,
)

data class SettingsSearchMatch(
    val title: String,
    val breadcrumb: String,
    val category: SettingsCategory,
    val highlightKey: String,
)

const val SETTINGS_SEARCH_LIMIT = 10

private const val BREADCRUMB_SEPARATOR = " > "
private const val BREADCRUMB_SEPARATOR_RTL = " < "

fun matchSettings(
    query: String,
    entries: List<SettingsSearchEntry>,
    isLtr: Boolean,
    limit: Int = SETTINGS_SEARCH_LIMIT,
): List<SettingsSearchMatch> {
    val needle = query.trim()
    if (needle.isEmpty() || limit <= 0) return emptyList()

    return entries.asSequence()
        .filter { entry -> entry.matches(needle) }
        .take(limit)
        .map { entry ->
            SettingsSearchMatch(
                title = entry.title,
                breadcrumb = entry.breadcrumb(isLtr),
                category = entry.category,
                highlightKey = entry.title,
            )
        }
        .toList()
}

private fun SettingsSearchEntry.matches(needle: String): Boolean =
    title.contains(needle, ignoreCase = true) ||
            subtitle?.contains(needle, ignoreCase = true) == true

private fun SettingsSearchEntry.breadcrumb(isLtr: Boolean): String {
    val group = groupTitle ?: return categoryTitle
    val separator = if (isLtr) BREADCRUMB_SEPARATOR else BREADCRUMB_SEPARATOR_RTL
    return if (isLtr) {
        "$categoryTitle$separator$group"
    } else {
        "$group$separator$categoryTitle"
    }
}
