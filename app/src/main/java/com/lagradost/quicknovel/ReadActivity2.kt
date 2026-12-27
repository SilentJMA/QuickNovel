package com.lagradost.quicknovel

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationManagerCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.lagradost.cloudstream4.compose.CloudStreamThemeAppSettings
import com.lagradost.quicknovel.TTSNotifications.TTS_NOTIFICATION_ID
import com.lagradost.quicknovel.mvvm.observe
import com.lagradost.quicknovel.ui.OrientationType
import com.lagradost.quicknovel.ui.reader.ReaderRoute
import kotlinx.coroutines.flow.MutableSharedFlow
import java.lang.ref.WeakReference

class ReadActivity2 : AppCompatActivity() {
    companion object {
        private var _readActivity: WeakReference<ReadActivity2>? = null
        var readActivity
            get() = _readActivity?.get()
            private set(value) {
                _readActivity = WeakReference(value)
            }
    }

    private val viewModel: ReadActivityViewModel by viewModels()
    private val pendingPageTurns = MutableSharedFlow<Int>(extraBufferCapacity = 4)
    private var batteryPercent by mutableStateOf<Int?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        CommonActivity.loadThemes(this)
        super.onCreate(savedInstanceState)
        readActivity = this
        WindowCompat.setDecorFitsSystemWindows(window, false)
        applyDisplayCutoutMode()

        registerBattery()
        showSystemUI()

        viewModel.init(intent, this)
        applyScreenAwake(viewModel.screenAwake)

        setContent {
            CloudStreamThemeAppSettings {
                ReaderRoute(
                    viewModel = viewModel,
                    batteryPercent = batteryPercent,
                    pageTurns = pendingPageTurns,
                    onBack = { kill() },
                )
            }
        }

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() = kill()
            },
        )

        observe(viewModel.bottomVisibility) { visible ->
            if (visible) showSystemUI() else hideSystemUI()
        }

        observe(viewModel.screenAwakeLive) { awake -> applyScreenAwake(awake) }

        observe(viewModel.orientationLive) { position ->
            requestedOrientation = OrientationType.fromSpinner(position).flag
        }
    }

    override fun onResume() {
        viewModel.resumedApp()
        super.onResume()
    }

    override fun onPause() {
        viewModel.leftApp()
        super.onPause()
    }

    override fun onDestroy() {
        viewModel.stopTTS()
        runCatching { unregisterReceiver(mBatInfoReceiver) }
        super.onDestroy()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode != KeyEvent.KEYCODE_VOLUME_DOWN && keyCode != KeyEvent.KEYCODE_VOLUME_UP) {
            return super.onKeyDown(keyCode, event)
        }

        if (viewModel.bottomVisibility.isInitialized && viewModel.bottomVisibility.value == true) {
            return false
        }

        when (keyCode) {
            KeyEvent.KEYCODE_VOLUME_DOWN -> {
                if (viewModel.isTTSRunning()) {
                    viewModel.forwardsTTS()
                    return true
                }
                if (viewModel.scrollWithVolume) {
                    pendingPageTurns.tryEmit(1)
                    return true
                }
            }

            KeyEvent.KEYCODE_VOLUME_UP -> {
                if (viewModel.isTTSRunning()) {
                    viewModel.backwardsTTS()
                    return true
                }
                if (viewModel.scrollWithVolume) {
                    pendingPageTurns.tryEmit(-1)
                    return true
                }
            }
        }

        return super.onKeyDown(keyCode, event)
    }

    fun parseAction(input: TTSHelper.TTSActionType): Boolean {
        return viewModel.parseAction(input)
    }

    private fun kill() {
        with(NotificationManagerCompat.from(this)) {
            cancel(TTS_NOTIFICATION_ID)
        }
        finish()
    }

    private fun applyScreenAwake(awake: Boolean) {
        if (awake) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    private fun hideSystemUI() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).let { controller ->
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    private fun applyDisplayCutoutMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
    }

    private fun showSystemUI() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView)
            .show(WindowInsetsCompat.Type.systemBars())
    }

    val mBatInfoReceiver: BroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctxt: Context?, intent: Intent) {
            val level: Int = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale: Int = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            if (scale <= 0) return
            batteryPercent = level * 100 / scale
        }
    }

    private fun registerBattery() {
        registerReceiver(mBatInfoReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }
}
