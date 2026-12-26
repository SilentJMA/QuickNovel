package com.lagradost.quicknovel.ui.settings

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.lagradost.quicknovel.R
import com.mihon.material.AppBar
import com.mihon.material.Scaffold
import com.mihon.presentation.secondaryItemAlpha
import com.mihon.presentation.settings.widget.PrefsHorizontalPadding
import com.mihon.presentation.settings.widget.TextPreferenceWidget

@Composable
fun SettingsMainScreen(
    onCategoryClick: (SettingsCategory) -> Unit,
    onSearchClick: () -> Unit,
) {
    Scaffold(
        topBar = {
            AppBar(
                title = stringResource(R.string.title_settings),
                actions = {
                    IconButton(onClick = onSearchClick) {
                        Icon(
                            painter = painterResource(R.drawable.ic_search),
                            contentDescription = stringResource(R.string.settings_search),
                        )
                    }
                },
            )
        },
    ) { contentPadding ->
        LazyColumn(contentPadding = contentPadding) {
            items(SettingsCatalog.categories) { category ->
                TextPreferenceWidget(
                    modifier = Modifier.fillMaxWidth(),
                    title = stringResource(category.titleRes),
                    icon = painterResource(category.iconRes),
                    onPreferenceClick = { onCategoryClick(category) },
                    widget = {
                        Icon(
                            painter = painterResource(R.drawable.ic_baseline_arrow_forward_24),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                )
                Text(
                    text = stringResource(category.subtitleRes),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = PrefsHorizontalPadding)
                        .secondaryItemAlpha(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
