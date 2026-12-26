package com.lagradost.quicknovel.ui.settings.search

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.lagradost.quicknovel.R
import com.lagradost.quicknovel.ui.settings.SettingsCatalog
import com.lagradost.quicknovel.ui.settings.SettingsCategory
import com.mihon.material.AppBar
import com.mihon.material.Scaffold
import com.mihon.presentation.settings.Preference
import com.mihon.presentation.settings.SearchableSettings
import com.mihon.presentation.settings.widget.PrefsHorizontalPadding
import com.mihon.presentation.settings.widget.TextPreferenceWidget

@Composable
fun SettingsSearchScreen(
    onNavigateUp: () -> Unit,
    onOpenCategory: (SettingsCategory) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr

    val entries = rememberSettingsSearchEntries()
    val matches = remember(query, entries, isLtr) {
        matchSettings(query, entries, isLtr)
    }

    Scaffold(
        topBar = {
            Column {
                AppBar(
                    titleContent = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(focusRequester),
                                singleLine = true,
                                textStyle = LocalTextStyle.current.merge(
                                    MaterialTheme.typography.bodyLarge.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = { keyboardController?.hide() },
                                ),
                                decorationBox = { innerTextField ->
                                    if (query.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.settings_search_hint),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    innerTextField()
                                },
                            )
                            if (query.isNotEmpty()) {
                                Spacer(modifier = Modifier.width(8.dp))
                                IconButton(onClick = { query = "" }) {
                                    Icon(
                                        painter = painterResource(R.drawable.close_24px),
                                        contentDescription = stringResource(
                                            R.string.settings_search_clear
                                        ),
                                    )
                                }
                            }
                        }
                    },
                    navigateUp = onNavigateUp,
                )
                HorizontalDivider()
            }
        },
    ) { contentPadding ->
        SettingsSearchResults(
            query = query,
            matches = matches,
            onOpenCategory = { category, highlightKey ->
                keyboardController?.hide()
                SearchableSettings.highlightKey = highlightKey
                onOpenCategory(category)
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
        )
    }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }
}

@Composable
private fun SettingsSearchResults(
    query: String,
    matches: List<SettingsSearchMatch>,
    onOpenCategory: (SettingsCategory, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (query.isBlank()) return

    if (matches.isEmpty()) {
        Text(
            text = stringResource(R.string.settings_search_no_results),
            modifier = modifier.padding(
                horizontal = PrefsHorizontalPadding,
                vertical = 24.dp,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }

    LazyColumn(modifier = modifier) {
        items(matches) { match ->
            TextPreferenceWidget(
                title = match.title,
                subtitle = match.breadcrumb,
                onPreferenceClick = { onOpenCategory(match.category, match.highlightKey) },
            )
        }
    }
}

@Composable
private fun rememberSettingsSearchEntries(): List<SettingsSearchEntry> {
    val entries = SettingsCatalog.categories.map { category ->
        val screen = SettingsCatalog.screen(category)
        val categoryTitle = screen.getTitleRes()
        val preferences = screen.getPreferences()
        preferences.flatMap { preference ->
            when (preference) {
                is Preference.PreferenceGroup ->
                    preference.searchEntries(category, categoryTitle, preference.title)

                is Preference.PreferenceItem<*, *> ->
                    listOfNotNull(preference.toSearchEntry(category, categoryTitle, null))
            }
        }
    }
    return entries.flatten()
}

private fun Preference.PreferenceGroup.searchEntries(
    category: SettingsCategory,
    categoryTitle: String,
    groupTitle: String,
): List<SettingsSearchEntry> {
    if (!enabled) return emptyList()
    return preferenceItems.mapNotNull { item ->
        item.toSearchEntry(category, categoryTitle, groupTitle)
    }
}

private fun Preference.PreferenceItem<*, *>.toSearchEntry(
    category: SettingsCategory,
    categoryTitle: String,
    groupTitle: String?,
): SettingsSearchEntry? {
    if (!enabled || this is Preference.PreferenceItem.InfoPreference) return null
    if (title.isBlank()) return null
    return SettingsSearchEntry(
        title = title,
        subtitle = subtitle,
        category = category,
        categoryTitle = categoryTitle,
        groupTitle = groupTitle,
    )
}
