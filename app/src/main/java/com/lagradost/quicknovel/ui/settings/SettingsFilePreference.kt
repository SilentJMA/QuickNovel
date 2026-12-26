package com.lagradost.quicknovel.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.lagradost.quicknovel.CommonActivity.showToast
import com.lagradost.quicknovel.FileStorage
import com.lagradost.quicknovel.R
import com.lagradost.quicknovel.mvvm.logError
import com.mihon.common.preference.AndroidPreferenceStore
import com.mihon.presentation.settings.Preference
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toPersistentMap

@Composable
fun getFilePreference(
    storage: FileStorage,
    store: AndroidPreferenceStore,
    name: String,
): Preference.PreferenceItem.ListPreference<String> {
    val context = LocalContext.current
    val pathStore = storage.toPreference(context, store)

    val pathPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            // It lies, it can be null if file manager quits.
            if (uri == null) return@rememberLauncherForActivityResult
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or
                            Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            } catch (t: Throwable) {
                // remote shit can throw
                logError(t)
            }
            storage.setLocation(context, uri)
        }
    return Preference.PreferenceItem.ListPreference(
        title = name,
        icon = painterResource(R.drawable.folder_24px),
        preference = pathStore,
        subtitleProvider = { _, _ ->
            storage.getVisualLocation(context)
        },
        entries =
            persistentMapOf(
                storage.defaultLocation to storage.defaultLocation,
                "Custom" to stringResource(R.string.select_location)
            ).toPersistentMap(),
        onValueChanged = { value ->
            when (value) {
                "Custom" -> {
                    try {
                        pathPicker.launch(Uri.EMPTY)
                    } catch (t: Throwable) {
                        logError(t)
                        showToast(t.toString())
                    }
                }

                else -> storage.setLocation(context, null)
            }
            return@ListPreference false
        }
    )
}
