package com.lagradost.quicknovel.ui.settings.search

import com.lagradost.quicknovel.ui.settings.SettingsCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsSearchTest {
    private fun entry(
        title: String,
        subtitle: String? = null,
        category: SettingsCategory = SettingsCategory.NETWORK,
        group: String? = "Cloudflare",
    ) = SettingsSearchEntry(
        title = title,
        subtitle = subtitle,
        category = category,
        categoryTitle = category.name.lowercase().replaceFirstChar { it.uppercase() },
        groupTitle = group,
    )

    private val flare = entry("FlareSolverr URL", "Server address used by the Cloudflare solver")

    @Test
    fun blankAndWhitespaceQueriesReturnNothing() {
        val entries = listOf(flare)
        assertTrue(matchSettings("", entries, isLtr = true).isEmpty())
        assertTrue(matchSettings("   ", entries, isLtr = true).isEmpty())
        assertTrue(matchSettings("\t\n ", entries, isLtr = true).isEmpty())
    }

    @Test
    fun nonPositiveLimitReturnsNothing() {
        val entries = listOf(flare)
        assertTrue(matchSettings("flare", entries, isLtr = true, limit = 0).isEmpty())
        assertTrue(matchSettings("flare", entries, isLtr = true, limit = -3).isEmpty())
    }

    @Test
    fun theQueryIsTrimmedBeforeMatching() {
        val matches = matchSettings("  flare  ", listOf(flare), isLtr = true)
        assertEquals(listOf("FlareSolverr URL"), matches.map { it.title })
    }

    @Test
    fun titleMatchingIgnoresCase() {
        for (query in listOf("flare", "FLARE", "FlArE")) {
            val matches = matchSettings(query, listOf(flare), isLtr = true)
            assertEquals("query $query", listOf("FlareSolverr URL"), matches.map { it.title })
        }
    }

    @Test
    fun subtitleMatchingFindsTheEntry() {
        val matches = matchSettings("cloudflare solver", listOf(flare), isLtr = true)
        assertEquals(listOf("FlareSolverr URL"), matches.map { it.title })
    }

    @Test
    fun entriesWithoutAMatchAreExcluded() {
        val entries = listOf(flare, entry("Timeout", "Seconds before the solver gives up"))
        assertEquals(
            listOf("FlareSolverr URL"),
            matchSettings("cloudflare solver", entries, isLtr = true).map { it.title },
        )
        assertTrue(matchSettings("zebra", entries, isLtr = true).isEmpty())
    }

    @Test
    fun inputOrderIsPreserved() {
        val entries = listOf(
            entry("Pure black", category = SettingsCategory.APPEARANCE, group = "Theme"),
            entry("System default", category = SettingsCategory.APPEARANCE, group = "Theme"),
            entry("Dark theme", category = SettingsCategory.APPEARANCE, group = "Theme"),
        )
        assertEquals(
            listOf("Pure black", "System default", "Dark theme"),
            matchSettings("e", entries, isLtr = true).map { it.title },
        )
    }

    @Test
    fun matchesAreCappedAtTheLimit() {
        val entries = (1..12).map { entry("Setting $it", category = SettingsCategory.ADVANCED, group = "App") }
        val capped = matchSettings("setting", entries, isLtr = true)
        assertEquals(SETTINGS_SEARCH_LIMIT, capped.size)
        assertEquals(10, capped.size)
        assertEquals(entries.take(10).map { it.title }, capped.map { it.title })
    }

    @Test
    fun breadcrumbReadsCategoryThenGroupWhenLtr() {
        assertEquals("Network > Cloudflare", matchSettings("flare", listOf(flare), isLtr = true).single().breadcrumb)
    }

    @Test
    fun breadcrumbReadsGroupThenCategoryWhenRtl() {
        assertEquals("Cloudflare < Network", matchSettings("flare", listOf(flare), isLtr = false).single().breadcrumb)
    }

    @Test
    fun rootItemBreadcrumbIsTheCategoryTitleOnly() {
        val root = entry("Search settings", category = SettingsCategory.GENERAL, group = null)
        assertEquals("General", matchSettings("search", listOf(root), isLtr = true).single().breadcrumb)
        assertEquals("General", matchSettings("search", listOf(root), isLtr = false).single().breadcrumb)
    }

    @Test
    fun theCategoryOfAMatchIsTheOwningCategory() {
        val general = entry("Rating Format", category = SettingsCategory.GENERAL, group = "General")
        assertEquals(SettingsCategory.GENERAL, matchSettings("rating", listOf(general), isLtr = true).single().category)
    }

    @Test
    fun highlightKeyIsTheItemTitle() {
        assertEquals("FlareSolverr URL", matchSettings("flare", listOf(flare), isLtr = true).single().highlightKey)
    }
}
