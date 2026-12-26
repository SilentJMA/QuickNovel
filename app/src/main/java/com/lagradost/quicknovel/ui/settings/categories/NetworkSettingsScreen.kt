package com.lagradost.quicknovel.ui.settings.categories

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.lagradost.cloudstream4.rememberAppSettings
import com.lagradost.quicknovel.R
import com.lagradost.quicknovel.network.CloudflareSettings
import com.mihon.presentation.settings.Preference
import com.mihon.presentation.settings.SearchableSettings
import kotlinx.collections.immutable.persistentListOf

object NetworkSettingsScreen : SearchableSettings {
    @Composable
    override fun getTitleRes(): String = stringResource(R.string.settings_category_network)

    @Composable
    override fun getPreferences(): List<Preference> {
        val settings = rememberAppSettings()

        val requestLocalNetwork =
            rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

        return persistentListOf(
            Preference.PreferenceGroup(
                title = stringResource(R.string.cloudflare_settings),
                preferenceItems = persistentListOf(
                    Preference.PreferenceItem.SwitchPreference(
                        icon = painterResource(R.drawable.ic_baseline_cloud_24),
                        title = stringResource(R.string.cloudflare_enabled),
                        subtitle = stringResource(R.string.cloudflare_enabled_desc),
                        preference = settings.cloudflare.enabled,
                        onValueChanged = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= 37) {
                                requestLocalNetwork.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
                            }
                            true
                        },
                    ),
                    Preference.PreferenceItem.EditTextPreference(
                        preference = settings.cloudflare.url,
                        title = stringResource(R.string.flare_solverr_url),
                    ),
                    Preference.PreferenceItem.SliderPreference(
                        preference = settings.cloudflare.timeoutSeconds,
                        title = stringResource(R.string.flare_solverr_timeout),
                        subtitle = stringResource(R.string.flare_solverr_timeout_desc),
                        icon = painterResource(R.drawable.ic_baseline_tune_24),
                        valueRange = 0..CloudflareSettings.MAX_TIMEOUT_SECONDS,
                    ),
                    Preference.PreferenceItem.EditTextPreference(
                        preference = settings.cloudflare.sessionName,
                        title = stringResource(R.string.flare_solverr_session_name),
                    ),
                    Preference.PreferenceItem.SliderPreference(
                        preference = settings.cloudflare.sessionTtlMinutes,
                        title = stringResource(R.string.flare_solverr_session_ttl),
                        subtitle = stringResource(R.string.flare_solverr_session_ttl_desc),
                        icon = painterResource(R.drawable.ic_baseline_autorenew_24),
                        valueRange = 0..CloudflareSettings.MAX_SESSION_TTL_MINUTES,
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        icon = painterResource(R.drawable.ic_baseline_public_24),
                        title = stringResource(R.string.flare_solverr_response_fallback),
                        subtitle = stringResource(R.string.flare_solverr_response_fallback_desc),
                        preference = settings.cloudflare.responseFallback,
                    ),
                )
            ),
        )
    }
}
