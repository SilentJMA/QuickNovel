package com.lagradost.quicknovel.theme

import com.lagradost.cloudstream4.theme.AppTheme
import com.lagradost.cloudstream4.theme.AppThemeMode
import com.lagradost.cloudstream4.theme.AppThemeState
import com.lagradost.cloudstream4.theme.ThemePrefKeys
import com.lagradost.cloudstream4.theme.legacyThemeState
import com.lagradost.cloudstream4.theme.migrateThemePreferences
import com.mihon.common.preference.PreferenceData
import com.mihon.common.preference.PreferenceStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeMigrationTest {

    private class MapPreferenceStore(initial: Map<String, Any> = emptyMap()) : PreferenceStore {
        private val values = LinkedHashMap<String, Any>(initial)

        override fun getAll(): Map<String, *> = LinkedHashMap(values)

        override fun getString(key: String, defaultValue: String): PreferenceData<String> =
            StoredPreference(key, defaultValue)

        override fun getBoolean(key: String, defaultValue: Boolean): PreferenceData<Boolean> =
            StoredPreference(key, defaultValue)

        override fun getLong(key: String, defaultValue: Long): PreferenceData<Long> =
            unsupported("getLong")

        override fun getInt(key: String, defaultValue: Int): PreferenceData<Int> =
            unsupported("getInt")

        override fun getFloat(key: String, defaultValue: Float): PreferenceData<Float> =
            unsupported("getFloat")

        override fun getStringSet(
            key: String,
            defaultValue: Set<String>,
        ): PreferenceData<Set<String>> = unsupported("getStringSet")

        override fun <T> getObjectFromString(
            key: String,
            defaultValue: T,
            serializer: (T) -> String,
            deserializer: (String) -> T,
        ): PreferenceData<T> = unsupported("getObjectFromString")

        override fun <T> getObjectFromInt(
            key: String,
            defaultValue: T,
            serializer: (T) -> Int,
            deserializer: (Int) -> T,
        ): PreferenceData<T> = unsupported("getObjectFromInt")

        override fun <T> getObjectSetFromStringSet(
            key: String,
            defaultValue: Set<T>,
            serializer: (T) -> String,
            deserializer: (String) -> T?,
        ): PreferenceData<Set<T>> = unsupported("getObjectSetFromStringSet")

        private fun <T> unsupported(method: String): PreferenceData<T> =
            throw UnsupportedOperationException("MapPreferenceStore.$method is not needed by the theme tests")

        private inner class StoredPreference<T>(
            private val key: String,
            private val default: T,
        ) : PreferenceData<T> {
            @Suppress("UNCHECKED_CAST")
            override fun get(): T = values[key] as? T ?: default

            override fun set(value: T) {
                values[key] = value as Any
            }

            override fun key(): String = key

            override fun isSet(): Boolean = values.containsKey(key)

            override fun delete() {
                values.remove(key)
            }

            override fun defaultValue(): T = default

            override fun changes(): Flow<T> = flow { emit(get()) }

            override fun stateIn(scope: CoroutineScope): StateFlow<T> =
                changes().stateIn(scope, SharingStarted.Eagerly, get())
        }
    }

    @Test
    fun legacyThemeValuesFollowTheCharterTable() {
        val cases = listOf<Pair<String?, AppThemeState>>(
            "Light" to AppThemeState(AppThemeMode.LIGHT, AppTheme.DEFAULT, false),
            "Black" to AppThemeState(AppThemeMode.DARK, AppTheme.DEFAULT, false),
            "Amoled" to AppThemeState(AppThemeMode.DARK, AppTheme.DEFAULT, true),
            "AmoledLight" to AppThemeState(AppThemeMode.DARK, AppTheme.DEFAULT, true),
            "Monet" to AppThemeState(AppThemeMode.DARK, AppTheme.MONET, false),
            "Dracula" to AppThemeState(AppThemeMode.DARK, AppTheme.DEFAULT, false),
            "SilentBlue" to AppThemeState(AppThemeMode.DARK, AppTheme.DEFAULT, false),
            "Lavender" to AppThemeState(AppThemeMode.LIGHT, AppTheme.LAVENDER, false),
            "System" to AppThemeState(AppThemeMode.SYSTEM, AppTheme.DEFAULT, false),
            null to AppThemeState(AppThemeMode.SYSTEM, AppTheme.DEFAULT, false),
            "Sepia" to AppThemeState(AppThemeMode.SYSTEM, AppTheme.DEFAULT, false),
        )
        for ((themeKey, expected) in cases) {
            assertEquals("theme=$themeKey", expected, legacyThemeState(themeKey, null))
        }
    }

    @Test
    fun primaryColorOverridesTheDerivedPalette() {
        val overrides = listOf(
            "GreenApple" to AppTheme.GREEN_APPLE,
            "Lavender" to AppTheme.LAVENDER,
            "Monet" to AppTheme.MONET,
            "Monet2" to AppTheme.MONET,
            "Crimson" to AppTheme.DEFAULT,
        )
        for ((colorKey, palette) in overrides) {
            assertEquals("color=$colorKey", palette, legacyThemeState("Black", colorKey).theme)
        }
        assertEquals(
            AppThemeState(AppThemeMode.SYSTEM, AppTheme.GREEN_APPLE, false),
            legacyThemeState(null, "GreenApple"),
        )
        assertEquals(
            AppThemeState(AppThemeMode.LIGHT, AppTheme.LAVENDER, false),
            legacyThemeState("Lavender", "Crimson"),
        )
    }

    @Test
    fun migrationWritesTheNewKeysAndKeepsTheLegacyKeys() {
        val store = MapPreferenceStore(
            mapOf(
                ThemePrefKeys.LEGACY_THEME to "Amoled",
                ThemePrefKeys.LEGACY_COLOR to "GreenApple",
            ),
        )

        migrateThemePreferences(store)

        assertEquals("dark", store.getString(ThemePrefKeys.MODE, "").get())
        assertEquals("green_apple", store.getString(ThemePrefKeys.THEME, "").get())
        assertTrue(store.getBoolean(ThemePrefKeys.AMOLED, false).get())
        assertEquals("Amoled", store.getString(ThemePrefKeys.LEGACY_THEME, "").get())
        assertEquals("GreenApple", store.getString(ThemePrefKeys.LEGACY_COLOR, "").get())
    }

    @Test
    fun aSecondMigrationDoesNotOverwriteAChangedNewKey() {
        val store = MapPreferenceStore(mapOf(ThemePrefKeys.LEGACY_THEME to "Black"))
        migrateThemePreferences(store)
        assertEquals("dark", store.getString(ThemePrefKeys.MODE, "").get())

        store.getString(ThemePrefKeys.THEME, AppTheme.DEFAULT.prefValue).set(AppTheme.NORD.prefValue)
        migrateThemePreferences(store)

        assertEquals("nord", store.getString(ThemePrefKeys.THEME, "").get())
        assertEquals("dark", store.getString(ThemePrefKeys.MODE, "").get())
        assertFalse(store.getBoolean(ThemePrefKeys.AMOLED, false).get())
    }

    @Test
    fun aStoreWithAnyNewKeyIsNotMigrated() {
        val newKeys = listOf(ThemePrefKeys.MODE, ThemePrefKeys.THEME, ThemePrefKeys.AMOLED)
        for (guard in newKeys) {
            val initial = mapOf(
                guard to (if (guard == ThemePrefKeys.AMOLED) true else "light"),
                ThemePrefKeys.LEGACY_THEME to "Amoled",
            )
            val store = MapPreferenceStore(initial)

            migrateThemePreferences(store)

            val present = store.getAll().keys.intersect(newKeys.toSet())
            assertEquals("guard=$guard", setOf(guard), present)
        }
    }

    @Test
    fun migrationWithoutLegacyValuesWritesTheDefaults() {
        val store = MapPreferenceStore()

        migrateThemePreferences(store)

        assertEquals("system", store.getString(ThemePrefKeys.MODE, "").get())
        assertEquals("default", store.getString(ThemePrefKeys.THEME, "").get())
        assertFalse(store.getBoolean(ThemePrefKeys.AMOLED, false).get())
        assertEquals(
            setOf(ThemePrefKeys.MODE, ThemePrefKeys.THEME, ThemePrefKeys.AMOLED),
            store.getAll().keys,
        )
    }
}
