package com.lagradost.quicknovel.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.RowScope
import androidx.core.content.ContextCompat
import com.lagradost.cloudstream4.rememberAppSettings
import com.lagradost.quicknovel.CommonActivity.activity
import com.lagradost.quicknovel.R
import com.lagradost.quicknovel.compose.LaunchedEffectSkipFirst
import com.mihon.common.preference.AndroidPreferenceStore
import com.mihon.presentation.settings.PreferenceScaffold
import com.mihon.presentation.settings.collectAsState

@Composable
fun SettingsCategoryDestination(
    category: SettingsCategory,
    onNavigateUp: () -> Unit,
) {
    val screen = SettingsCatalog.screen(category)

    when (category) {
        SettingsCategory.GENERAL -> RecreateOnLocaleChange()
        SettingsCategory.NETWORK -> RequestLocalNetworkWhenMissing()
        else -> Unit
    }

    PreferenceScaffold(
        title = screen.getTitleRes(),
        actions = { screen.run { AppBarAction() } },
        onBackPressed = onNavigateUp,
        itemsProvider = { screen.getPreferences() },
    )
}

@Composable
private fun RecreateOnLocaleChange() {
    val store = AndroidPreferenceStore(LocalContext.current)
    val locale by store.getString(stringResource(R.string.locale_key), "en").collectAsState()

    LaunchedEffectSkipFirst(locale) { activity?.recreate() }
}

@Composable
private fun RequestLocalNetworkWhenMissing() {
    val context = LocalContext.current
    val settings = rememberAppSettings()

    // Android 17 gates app access to local network addresses behind a runtime permission, and
    // FlareSolverr is usually configured with a LAN address.
    val requestLocalNetwork =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    val localNetworkMissing = Build.VERSION.SDK_INT >= 37 &&
            settings.cloudflare.enabled.get() &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_LOCAL_NETWORK
            ) != PackageManager.PERMISSION_GRANTED

    LaunchedEffect(localNetworkMissing) {
        if (localNetworkMissing) {
            requestLocalNetwork.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
        }
    }
}
