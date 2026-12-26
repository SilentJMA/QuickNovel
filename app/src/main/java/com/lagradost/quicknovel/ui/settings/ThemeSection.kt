package com.lagradost.quicknovel.ui.settings

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MultiChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lagradost.cloudstream4.theme.AppTheme
import com.lagradost.cloudstream4.theme.AppThemeMode
import com.lagradost.cloudstream4.theme.CloudStreamPreviewTheme
import com.lagradost.quicknovel.R
import com.mihon.material.padding
import com.mihon.presentation.secondaryItemAlpha
import com.mihon.presentation.settings.widget.PrefsHorizontalPadding

@Composable
fun ThemeSection(
    mode: AppThemeMode,
    theme: AppTheme,
    amoled: Boolean,
    onModeChange: (AppThemeMode) -> Unit,
    onThemeChange: (AppTheme) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small)) {
        ThemeModeSelector(mode = mode, onModeChange = onModeChange)
        AppThemeSelector(mode = mode, theme = theme, amoled = amoled, onThemeChange = onThemeChange)
    }
}

@Composable
fun ThemeModeSelector(mode: AppThemeMode, onModeChange: (AppThemeMode) -> Unit) {
    MultiChoiceSegmentedButtonRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PrefsHorizontalPadding),
    ) {
        AppThemeMode.entries.forEachIndexed { index, item ->
            SegmentedButton(
                checked = mode == item,
                onCheckedChange = { onModeChange(item) },
                shape = SegmentedButtonDefaults.itemShape(index, AppThemeMode.entries.size),
                modifier = Modifier.testTag("theme.mode." + item.prefValue),
            ) {
                Text(item.label())
            }
        }
    }
}

@Composable
fun AppThemeSelector(
    mode: AppThemeMode,
    theme: AppTheme,
    amoled: Boolean,
    onThemeChange: (AppTheme) -> Unit,
) {
    val themes = AppTheme.selectable(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
    LazyRow(
        contentPadding = PaddingValues(horizontal = PrefsHorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        items(items = themes, key = { it.prefValue }) { item ->
            Column(modifier = Modifier.width(114.dp).padding(top = 8.dp)) {
                AppThemePreviewCard(
                    mode = mode,
                    theme = item,
                    amoled = amoled,
                    selected = theme == item,
                    onClick = { onThemeChange(item) },
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = item.label(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .secondaryItemAlpha(),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    minLines = 2,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
fun AppThemePreviewCard(
    mode: AppThemeMode,
    theme: AppTheme,
    amoled: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val label = theme.label()
    val description = if (selected) stringResource(R.string.theme_selected, label) else label
    CloudStreamPreviewTheme(theme = theme, amoled = amoled, mode = mode) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(9f / 16f)
                .border(
                    width = 4.dp,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        DividerDefaults.color
                    },
                    shape = RoundedCornerShape(17.dp),
                )
                .padding(4.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(MaterialTheme.colorScheme.background)
                .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
                .semantics {
                    contentDescription = description
                }
                .testTag("theme.palette." + theme.prefValue),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight(0.8f)
                        .weight(0.7f)
                        .padding(end = 4.dp)
                        .background(
                            color = MaterialTheme.colorScheme.onSurface,
                            shape = MaterialTheme.shapes.small,
                        ),
                )

                Box(
                    modifier = Modifier.weight(0.3f),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    if (selected) {
                        Icon(
                            painter = painterResource(R.drawable.check_24px),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .padding(start = 8.dp, top = 2.dp)
                    .background(
                        color = DividerDefaults.color,
                        shape = MaterialTheme.shapes.small,
                    )
                    .fillMaxWidth(0.5f)
                    .aspectRatio(0.66f),
            ) {
                Row(
                    modifier = Modifier
                        .padding(4.dp)
                        .size(width = 24.dp, height = 16.dp)
                        .clip(RoundedCornerShape(5.dp)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(12.dp)
                            .background(MaterialTheme.colorScheme.tertiary),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(12.dp)
                            .background(MaterialTheme.colorScheme.secondary),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                    Row(
                        modifier = Modifier
                            .height(32.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(17.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = CircleShape,
                                ),
                        )
                        Box(
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .alpha(0.6f)
                                .height(17.dp)
                                .weight(1f)
                                .background(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    shape = MaterialTheme.shapes.small,
                                ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppTheme.label(): String = stringResource(
    when (this) {
        AppTheme.DEFAULT -> R.string.theme_default
        AppTheme.MONET -> R.string.theme_monet
        AppTheme.CATPPUCCIN -> R.string.theme_catppuccin
        AppTheme.GREEN_APPLE -> R.string.theme_green_apple
        AppTheme.LAVENDER -> R.string.theme_lavender
        AppTheme.MIDNIGHT_DUSK -> R.string.theme_midnight_dusk
        AppTheme.NORD -> R.string.theme_nord
        AppTheme.STRAWBERRY_DAIQUIRI -> R.string.theme_strawberry_daiquiri
        AppTheme.TAKO -> R.string.theme_tako
        AppTheme.TEAL_TURQUOISE -> R.string.theme_teal_turquoise
        AppTheme.TIDAL_WAVE -> R.string.theme_tidal_wave
        AppTheme.YIN_YANG -> R.string.theme_yin_yang
        AppTheme.YOTSUBA -> R.string.theme_yotsuba
        AppTheme.TOKYO_NIGHT -> R.string.theme_tokyo_night
        AppTheme.MONOCHROME -> R.string.theme_monochrome
    }
)

@Composable
fun AppThemeMode.label(): String = stringResource(
    when (this) {
        AppThemeMode.SYSTEM -> R.string.theme_system
        AppThemeMode.LIGHT -> R.string.theme_light
        AppThemeMode.DARK -> R.string.theme_dark
    }
)
