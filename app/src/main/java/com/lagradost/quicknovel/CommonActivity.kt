package com.lagradost.quicknovel

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.annotation.MainThread
import androidx.annotation.StringRes
import androidx.preference.PreferenceManager
import com.lagradost.cloudstream4.theme.AppTheme
import com.lagradost.cloudstream4.theme.readThemeState
import com.lagradost.cloudstream4.theme.resolveIsDark
import com.lagradost.quicknovel.ui.UiText
import com.lagradost.quicknovel.mvvm.logError
import com.lagradost.quicknovel.util.UIHelper.colorFromAttribute
import java.lang.ref.WeakReference
import java.util.Locale

object CommonActivity {
    private var _activity: WeakReference<Activity>? = null
    var activity
        get() = _activity?.get()
        set(value) {
            _activity = WeakReference(value)
        }

    const val TAG = "COMPACT"
    var currentToast: Toast? = null

    fun showToast(@StringRes message: Int, duration: Int? = null) {
        activity?.runOnUiThread { showToast(activity, message, duration) }
    }

    fun showToast(message: String?, duration: Int? = null) {
        activity?.runOnUiThread { showToast(activity, message, duration) }
    }

    fun showToast(message: UiText?, duration: Int? = null) {
        val act = activity ?: return
        if (message == null) return
        act.runOnUiThread {
            showToast(act, message.asString(act), duration)
        }
    }


    /** duration is Toast.LENGTH_SHORT if null*/
    @MainThread
    fun showToast(act: Activity?, @StringRes message: Int, duration: Int? = null) {
        if (act == null) return
        showToast(act, act.getString(message), duration)
    }

    @MainThread
    fun showToast(act: Activity?, message: String?, duration: Int? = null) {
        if (act == null || message == null) {
            Log.w(TAG, "invalid showToast act = $act message = $message")
            return
        }
        Log.i(TAG, "showToast = $message")

        act.runOnUiThread {
            try {
                currentToast?.cancel()
            } catch (e: Exception) {
                logError(e)
            }
            try {
                val toast = Toast.makeText(
                    act.applicationContext,
                    message.trim(),
                    duration ?: Toast.LENGTH_SHORT,
                )
                toast.show()
                currentToast = toast
            } catch (e: Exception) {
                logError(e)
            }
        }
    }
    fun init(act: Activity) {
        this.activity = act

        // Just in case????
        if(BaseApplication.context == null)
            BaseApplication.context = act

        act.updateLocale()
    }

    fun setLocale(context: Context?, languageCode: String?) {
        if (context == null || languageCode == null) return
        val locale = Locale(languageCode)
        val resources: Resources = context.resources
        val config = resources.configuration
        Locale.setDefault(locale)
        config.setLocale(locale)
        config.setLayoutDirection(locale)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N)
            context.createConfigurationContext(config)
        resources.updateConfiguration(config, resources.displayMetrics)
    }

    fun Context?.updateLocale() {
        if (this == null) return
        val settingsManager = PreferenceManager.getDefaultSharedPreferences(this)
        val localeCode = settingsManager.getString(this.getString(R.string.locale_key), null)
        setLocale(this, localeCode)
    }

    fun loadThemes(act: Activity?) {
        if (act == null) return
        val preferences = PreferenceManager.getDefaultSharedPreferences(act)
        val state = readThemeState(preferences)
        val isDark = resolveIsDark(
            state.mode,
            (act.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES,
        )

        val currentTheme = when {
            !isDark -> R.style.LightMode
            state.theme == AppTheme.MONET && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
                R.style.MonetMode

            state.amoled -> R.style.AmoledMode
            else -> R.style.AppTheme
        }

        act.theme.applyStyle(currentTheme, true)
        act.theme.applyStyle(R.style.OverlayPrimaryColorNormal, true)

        act.theme.applyStyle(
            R.style.LoadedStyle,
            true
        ) // THEME IS SET BEFORE VIEW IS CREATED TO APPLY THE THEME TO THE MAIN VIEW


        act.window?.navigationBarColor =
            act.colorFromAttribute(R.attr.primaryGrayBackground)
    }
}