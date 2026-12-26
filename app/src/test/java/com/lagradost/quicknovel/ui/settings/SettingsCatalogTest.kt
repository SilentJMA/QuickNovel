package com.lagradost.quicknovel.ui.settings

import com.lagradost.quicknovel.ui.navigation.MainRoutes
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsCatalogTest {
    private val pinnedOrder = listOf(
        SettingsCategory.APPEARANCE,
        SettingsCategory.GENERAL,
        SettingsCategory.READER,
        SettingsCategory.DOWNLOADS,
        SettingsCategory.NETWORK,
        SettingsCategory.ADVANCED,
        SettingsCategory.ABOUT,
    )

    private val pinnedRoutes = listOf(
        "settings/appearance",
        "settings/general",
        "settings/reader",
        "settings/downloads",
        "settings/network",
        "settings/advanced",
        "settings/about",
    )

    private val pinnedConstants = listOf(
        MainRoutes.SETTINGS_APPEARANCE,
        MainRoutes.SETTINGS_GENERAL,
        MainRoutes.SETTINGS_READER,
        MainRoutes.SETTINGS_DOWNLOADS,
        MainRoutes.SETTINGS_NETWORK,
        MainRoutes.SETTINGS_ADVANCED,
        MainRoutes.SETTINGS_ABOUT,
    )

    @Test
    fun entriesFollowThePinnedOrder() {
        assertEquals(pinnedOrder, SettingsCategory.entries.toList())
    }

    @Test
    fun catalogCategoriesMatchTheEnumOrder() {
        assertEquals(pinnedOrder, SettingsCatalog.categories)
    }

    @Test
    fun everyCategoryResolvesItsTitleSubtitleAndIcon() {
        val names = symbolNames()
        for (category in SettingsCategory.entries) {
            assertResolves(names, category, ResourceKind.STRING, category.titleRes)
            assertResolves(names, category, ResourceKind.STRING, category.subtitleRes)
            assertResolves(names, category, ResourceKind.DRAWABLE, category.iconRes)
        }
    }

    @Test
    fun everyCategoryHasDistinctTitleSubtitleAndIcon() {
        val names = symbolNames()
        val titles = SettingsCategory.entries.map { resolve(names, ResourceKind.STRING, it.titleRes) }
        val subtitles = SettingsCategory.entries.map { resolve(names, ResourceKind.STRING, it.subtitleRes) }
        val icons = SettingsCategory.entries.map { resolve(names, ResourceKind.DRAWABLE, it.iconRes) }
        assertEquals(titles.size, titles.distinct().size)
        assertEquals(subtitles.size, subtitles.distinct().size)
        assertEquals(icons.size, icons.distinct().size)
    }

    @Test
    fun everyCategoryRouteMatchesThePinnedLiteralAndConstant() {
        for (index in pinnedOrder.indices) {
            val category = pinnedOrder[index]
            assertEquals(pinnedRoutes[index], category.route)
            assertEquals(pinnedConstants[index], category.route)
        }
    }

    @Test
    fun theSearchRouteIsRegisteredAlongsideTheCategories() {
        assertEquals("settings/search", MainRoutes.SETTINGS_SEARCH)
        assertTrue(pinnedRoutes.none { it == MainRoutes.SETTINGS_SEARCH })
    }

    private enum class ResourceKind(val prefix: String) {
        STRING("string"),
        DRAWABLE("drawable"),
    }

    private fun symbolNames(): Map<Pair<String, Int>, String> {
        val table = LinkedHashMap<Pair<String, Int>, String>()
        val candidates = listOf(
            File("build/intermediates/runtime_symbol_list/debug/processDebugResources/R.txt"),
            File("app/build/intermediates/runtime_symbol_list/debug/processDebugResources/R.txt"),
        )
        val file = candidates.firstOrNull { it.isFile }
        checkNotNull(file) { "R.txt not found in ${candidates.map { it.absolutePath }}" }
        for (line in file.readLines()) {
            val parts = line.split(' ')
            if (parts.size != 4) continue
            val id = parts[3].removePrefix("0x").toLongOrNull(16) ?: continue
            table[parts[1] to id.toInt()] = parts[2]
        }
        return table
    }

    private fun resolve(names: Map<Pair<String, Int>, String>, kind: ResourceKind, id: Int): String =
        names[kind.prefix to id] ?: "unresolved:${kind.prefix}:$id"

    private fun assertResolves(
        names: Map<Pair<String, Int>, String>,
        category: SettingsCategory,
        kind: ResourceKind,
        id: Int,
    ) {
        val name = names[kind.prefix to id]
        assertTrue("$category has no resolvable ${kind.prefix} resource for id $id", name != null)
    }
}
