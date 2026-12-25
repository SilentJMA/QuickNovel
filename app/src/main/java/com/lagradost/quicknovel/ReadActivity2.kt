package com.lagradost.quicknovel

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.ColorStateList
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.speech.tts.Voice
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.slider.Slider
import com.jaredrummler.android.colorpicker.ColorPickerDialog
import com.jaredrummler.android.colorpicker.ColorPickerDialogListener
import com.lagradost.cloudstream4.AppSettings
import com.lagradost.cloudstream4.compose.CloudStreamThemeAppSettings
import com.lagradost.quicknovel.CommonActivity.showToast
import com.lagradost.quicknovel.DataStore.getKey
import com.lagradost.quicknovel.ReadActivityViewModel.MLSettings.Companion.AUTO_LANG
import com.lagradost.quicknovel.TTSNotifications.TTS_NOTIFICATION_ID
import com.lagradost.quicknovel.databinding.ColorRoundCheckmarkBinding
import com.lagradost.quicknovel.databinding.ReadBottomSettingsBinding
import com.lagradost.quicknovel.mvvm.observe
import com.lagradost.quicknovel.ui.ChapterSheet
import com.lagradost.quicknovel.ui.OrientationType
import com.lagradost.quicknovel.ui.ReadingType
import com.lagradost.quicknovel.ui.reader.ReaderRoute
import com.lagradost.quicknovel.util.Coroutines.ioSafe
import com.lagradost.quicknovel.util.SingleSelectionHelper.showDialog
import com.lagradost.quicknovel.util.SubtitleHelper
import com.lagradost.quicknovel.util.UIHelper.colorFromAttribute
import com.lagradost.quicknovel.util.UIHelper.popupMenu
import com.lagradost.quicknovel.util.UIHelper.systemFonts
import com.lagradost.quicknovel.util.translation.models.TranslatorAgents
import kotlinx.coroutines.flow.MutableSharedFlow
import java.lang.ref.WeakReference
import java.util.Locale
import kotlin.math.roundToInt

class ReadActivity2 : AppCompatActivity(), ColorPickerDialogListener {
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

    private var _imageHolder: WeakReference<LinearLayout>? = null
    var imageHolder
        get() = _imageHolder?.get()
        set(value) {
            _imageHolder = WeakReference(value)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        CommonActivity.loadThemes(this)
        super.onCreate(savedInstanceState)
        readActivity = this
        WindowCompat.setDecorFitsSystemWindows(window, false)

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
                    onSettings = { showSettings() },
                    onChapters = { showChapters() },
                    onRotate = { showOrientationDialog() },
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

    override fun onColorSelected(dialog: Int, color: Int) {
        when (dialog) {
            0 -> viewModel.backgroundColor = color
            1 -> viewModel.textColor = color
        }
    }

    override fun onDialogDismissed(dialog: Int) {
        updateImages()
    }

    private fun updateImages() {
        val bgColors = resources.getIntArray(R.array.readerBgColors)
        val textColors = resources.getIntArray(R.array.readerTextColors)
        val color = viewModel.backgroundColor
        val colorPrimary = colorFromAttribute(R.attr.colorPrimary)
        val colorPrim = ColorStateList.valueOf(colorPrimary)
        val colorTrans = ColorStateList.valueOf(android.graphics.Color.TRANSPARENT)
        var foundCurrentColor = false
        val fullAlpha = 200
        val fadedAlpha = 50

        for ((index, imgHolder) in imageHolder?.children?.withIndex() ?: return) {
            val img = imgHolder.findViewById<ImageView>(R.id.image1) ?: return

            if (index == bgColors.size) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    img.foregroundTintList = colorPrim
                    img.foreground = ContextCompat.getDrawable(
                        this,
                        if (foundCurrentColor) R.drawable.ic_baseline_add_24 else R.drawable.ic_baseline_check_24
                    )
                }
                img.imageAlpha = if (foundCurrentColor) fadedAlpha else fullAlpha
                img.backgroundTintList =
                    ColorStateList.valueOf(if (foundCurrentColor) android.graphics.Color.parseColor("#161616") else color)
                continue
            }

            if (color == bgColors[index] && viewModel.textColor == textColors[index]) {
                foundCurrentColor = true
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    img.foregroundTintList = colorPrim
                }
                img.imageAlpha = fullAlpha
            } else {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    img.foregroundTintList = colorTrans
                }
                img.imageAlpha = fadedAlpha
            }
        }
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

    private fun showChapters() {
        if (supportFragmentManager.findFragmentByTag(ChapterSheet.TAG) == null) {
            ChapterSheet().show(supportFragmentManager, ChapterSheet.TAG)
        }
    }

    private fun showOrientationDialog() {
        val current = viewModel.orientation
        AlertDialog.Builder(this, R.style.AlertDialogCustom)
            .setTitle(R.string.read_action_screen_rotation)
            .setSingleChoiceItems(
                OrientationType.entries.map { getString(it.stringRes) }.toTypedArray(),
                OrientationType.entries.indexOfFirst { it.prefValue == current }
            ) { dialog, which ->
                viewModel.orientation = OrientationType.entries[which].prefValue
                dialog.dismiss()
            }
            .show()
    }

    private fun showFonts() {
        val builder =
            AlertDialog.Builder(this, R.style.AlertDialogCustom).setView(R.layout.font_bottom_sheet)

        val dialog = builder.create()
        dialog.show()

        val res = dialog.findViewById<RecyclerView>(R.id.sort_click)!!

        val fonts = systemFonts
        val items = listOf(FontFile(null)) + fonts.map { FontFile(it) }

        val currentName = getKey(EPUB_FONT) ?: ""
        val storingIndex = items.indexOfFirst { (it.file?.name ?: "") == currentName }

        val adapter = FontAdapter(this, storingIndex) { file ->
            viewModel.textFont = file.file?.name ?: ""
            dialog.dismiss()
        }
        res.adapter = adapter
        adapter.submitIncomparableList(items)
        res.scrollToPosition(storingIndex)
    }

    fun Slider.setValueRounded(value: Float) {
        this.value = (value.coerceIn(this.valueFrom, this.valueTo) / this.stepSize).roundToInt()
            .toFloat() * this.stepSize
    }

    private fun showSettings() {
        val bottomSheetDialog = BottomSheetDialog(this)

        val binding = ReadBottomSettingsBinding.inflate(layoutInflater, null, false)
        bottomSheetDialog.setContentView(binding.root)

        val tabsToViews = listOf(
            R.string.read_display_settings to binding.tabSettingsContainer,
            R.string.tab_translation to binding.tabTranslationContainer,
            R.string.tts_voice to binding.tabVoiceContainer,
            R.string.read_text_size to binding.tabTextContainer,
        )
        tabsToViews.forEachIndexed { index, (resId, view) ->
            binding.readSettingsTabs.addTab(binding.readSettingsTabs.newTab().setText(resId))
            view.isVisible = index == 0
        }

        binding.readSettingsTabs.addOnTabSelectedListener(object :
            com.google.android.material.tabs.TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: com.google.android.material.tabs.TabLayout.Tab) {
                tabsToViews.forEachIndexed { index, (_, view) ->
                    view.isVisible = index == tab.position
                }
            }

            override fun onTabUnselected(tab: com.google.android.material.tabs.TabLayout.Tab) {}
            override fun onTabReselected(tab: com.google.android.material.tabs.TabLayout.Tab) {}
        })

        binding.readReadingType.setText(viewModel.readerType.stringRes)
        binding.readReadingType.setOnLongClickListener {
            it.popupMenu(items = listOf(1 to R.string.reset_value), selectedItemId = null) {
                if (itemId == 1) {
                    binding.readReadingType.setText(ReadingType.DEFAULT.stringRes)
                    viewModel.readerType = ReadingType.DEFAULT
                }
            }
            return@setOnLongClickListener true
        }
        binding.readReadingType.setOnClickListener {
            it.popupMenu(
                items = ReadingType.entries.map { v -> v.prefValue to v.stringRes },
                selectedItemId = viewModel.readerType.prefValue
            ) {
                val set = ReadingType.fromSpinner(itemId)
                binding.readReadingType.setText(set.stringRes)
                viewModel.readerType = set
            }
        }

        binding.readSettingsTextSizeText.setOnClickListener {
            it.popupMenu(items = listOf(1 to R.string.reset_value), selectedItemId = null) {
                if (itemId == 1) {
                    viewModel.textSize = DEF_FONT_SIZE
                    binding.readSettingsTextSize.setValueRounded(DEF_FONT_SIZE.toFloat())
                }
            }
        }

        binding.readSettingsTextSize.apply {
            valueTo = 30.0f
            valueFrom = 10.0f
            setValueRounded(viewModel.textSize.toFloat())
            addOnChangeListener { _, value, _ ->
                viewModel.textSize = value.roundToInt()
            }
        }

        binding.readSettingsTtsPitchText.setOnClickListener {
            it.popupMenu(items = listOf(1 to R.string.reset_value), selectedItemId = null) {
                if (itemId == 1) {
                    viewModel.ttsPitch = 1.0f
                    binding.readSettingsTtsPitch.setValueRounded(viewModel.ttsPitch)
                }
            }
        }

        binding.readSettingsTtsSpeedText.setOnClickListener {
            it.popupMenu(items = listOf(1 to R.string.reset_value), selectedItemId = null) {
                if (itemId == 1) {
                    viewModel.ttsSpeed = 1.0f
                    binding.readSettingsTtsSpeed.setValueRounded(viewModel.ttsSpeed)
                }
            }
        }

        binding.readSettingsTextVerticalPaddingText.setOnClickListener {
            it.popupMenu(items = listOf(1 to R.string.reset_value), selectedItemId = null) {
                if (itemId == 1) {
                    viewModel.textVerticalPadding = 7.5f
                    binding.readSettingsTextVerticalPadding.setValueRounded(viewModel.textVerticalPadding)
                }
            }
        }

        binding.readSettingsTtsPitch.apply {
            setValueRounded(viewModel.ttsPitch)
            addOnChangeListener { _, value, _ ->
                viewModel.ttsPitch = value
            }
        }

        binding.readSettingsTtsSpeed.apply {
            setValueRounded(viewModel.ttsSpeed)
            addOnChangeListener { _, value, _ ->
                viewModel.ttsSpeed = value
            }
        }

        binding.readSettingsTextPaddingText.setOnClickListener {
            it.popupMenu(items = listOf(1 to R.string.reset_value), selectedItemId = null) {
                if (itemId == 1) {
                    viewModel.paddingHorizontal = DEF_HORIZONTAL_PAD
                    binding.readSettingsTextPadding.setValueRounded(DEF_HORIZONTAL_PAD.toFloat())
                }
            }
        }

        binding.readSettingsTextPaddingTextTop.setOnClickListener {
            it.popupMenu(items = listOf(1 to R.string.reset_value), selectedItemId = null) {
                if (itemId == 1) {
                    viewModel.paddingVertical = DEF_VERTICAL_PAD
                    binding.readSettingsTextPaddingTop.setValueRounded(DEF_VERTICAL_PAD.toFloat())
                }
            }
        }

        binding.readSettingsTextPadding.apply {
            valueTo = 50.0f
            setValueRounded(viewModel.paddingHorizontal.toFloat())
            addOnChangeListener { _, value, _ ->
                viewModel.paddingHorizontal = value.roundToInt()
            }
        }

        binding.readSettingsTextPaddingTop.apply {
            valueTo = 50.0f
            setValueRounded(viewModel.paddingVertical.toFloat())
            addOnChangeListener { _, value, _ ->
                viewModel.paddingVertical = value.roundToInt()
            }
        }

        binding.readSettingsTextVerticalPadding.apply {
            setValueRounded(viewModel.textVerticalPadding)
            addOnChangeListener { _, value, _ ->
                viewModel.textVerticalPadding = value
            }
        }

        binding.readShowFonts.apply {
            setOnClickListener {
                showFonts()
            }
        }

        binding.readSettingsTextFontText.setOnClickListener {
            it.popupMenu(items = listOf(1 to R.string.reset_value), selectedItemId = null) {
                if (itemId == 1) {
                    viewModel.textFont = ""
                }
            }
        }

        binding.readMlTo.setOnClickListener { view ->
            val context = view.context
            val items = ReadActivityViewModel.MLSettings.mapList

            context.showDialog(
                items.map { (key, value) ->
                    "${SubtitleHelper.getFlagFromIso(key)} $value"
                },
                items.map { it.first }.indexOf(viewModel.mlToLanguage),
                context.getString(R.string.translate_to), false, {}
            ) { index ->
                viewModel.mlToLanguage = items[index].first
                binding.readMlTo.text =
                    ReadActivityViewModel.MLSettings.fromShortToDisplay(viewModel.mlToLanguage)
            }
        }

        binding.readOnlineTranslationSwitch.isChecked =
            viewModel.currentAgent != TranslatorAgents.OFFLINE
        binding.readOnlineTranslationSwitch.setOnCheckedChangeListener { _, isChecked ->
            viewModel.mlTranslationAgent = if (isChecked) TranslatorAgents.ONLINE.name
            else TranslatorAgents.OFFLINE.name

            if (!isChecked && viewModel.mlFromLanguage == AUTO_LANG) {
                viewModel.mlFromLanguage = "en"
                binding.readMlFrom.text = ReadActivityViewModel.MLSettings.fromShortToDisplay("en")
            }
        }

        binding.readMlFrom.setOnClickListener { view ->
            val context = view.context
            val items = if (viewModel.currentAgent != TranslatorAgents.OFFLINE) {
                ReadActivityViewModel.MLSettings.mapOnlineList
            } else {
                ReadActivityViewModel.MLSettings.mapList
            }

            context.showDialog(
                items.map { (key, value) ->
                    "${SubtitleHelper.getFlagFromIso(key)} $value"
                },
                items.map { item -> item.first }.indexOf(viewModel.mlFromLanguage),
                context.getString(R.string.translate_from), false, {}
            ) { index ->
                viewModel.mlFromLanguage = items[index].first
                binding.readMlFrom.text =
                    ReadActivityViewModel.MLSettings.fromShortToDisplay(viewModel.mlFromLanguage)
            }
        }

        binding.readApplyTranslation.setOnClickListener { view ->
            ioSafe {
                try {
                    if (!viewModel.requireMLDownload()) {
                        viewModel.applyMLSettings(false)
                        runOnUiThread { bottomSheetDialog.dismiss() }
                    } else {
                        runOnUiThread {
                            AlertDialog.Builder(view.context, R.style.AlertDialogCustom)
                                .setTitle(R.string.download_ml)
                                .setMessage(R.string.download_ml_long)
                                .setPositiveButton(R.string.download) { _, _ ->
                                    viewModel.applyMLSettings(true)
                                    bottomSheetDialog.dismiss()
                                }
                                .setNegativeButton(R.string.cancel, null)
                                .show()
                        }
                    }
                } catch (t: Throwable) {
                    showToast(t.message ?: t.toString())
                }
            }
        }

        binding.readMlTo.text =
            ReadActivityViewModel.MLSettings.fromShortToDisplay(viewModel.mlToLanguage)
        binding.readMlFrom.text =
            ReadActivityViewModel.MLSettings.fromShortToDisplay(viewModel.mlFromLanguage)

        val mlSettings = viewModel.mlSettings
        if (mlSettings.isInvalid()) {
            binding.readMlTitle.setText(R.string.google_translate)
        } else {
            binding.readMlTitle.text =
                "${binding.readMlTitle.context.getString(R.string.google_translate)} (${mlSettings.fromDisplay} -> ${mlSettings.toDisplay})"
        }

        binding.readLanguage.setOnClickListener { _ ->
            ioSafe {
                val tts = viewModel.ttsSession?.requireTTS() ?: return@ioSafe

                runOnUiThread {
                    val languages = mutableListOf<Locale?>(null).apply {
                        addAll(tts.availableLanguages?.filterNotNull() ?: emptySet())
                    }
                    val ctx = binding.readLanguage.context ?: return@runOnUiThread
                    ctx.showDialog(
                        languages.map {
                            it?.displayName ?: ctx.getString(R.string.default_text)
                        },
                        languages.indexOf(tts.voice?.locale),
                        ctx.getString(R.string.tts_locale), false, {}
                    ) { index ->
                        viewModel.setTTSLanguage(languages.getOrNull(index))
                    }
                }
            }
        }

        binding.readLanguage.setOnLongClickListener {
            it.popupMenu(items = listOf(1 to R.string.reset_value), selectedItemId = null) {
                if (itemId == 1) {
                    viewModel.setTTSLanguage(null)
                }
            }
            return@setOnLongClickListener true
        }

        binding.readVoice.setOnLongClickListener {
            it.popupMenu(items = listOf(1 to R.string.reset_value), selectedItemId = null) {
                if (itemId == 1) {
                    viewModel.setTTSVoice(null)
                }
            }
            return@setOnLongClickListener true
        }

        binding.readSleepTimer.setOnClickListener { view ->
            val context = view.context
            val items = mutableListOf(context.getString(R.string.default_text) to 0L)
            for (i in 1L..120L) {
                items.add(
                    context.getString(R.string.sleep_format).format(i.toInt()) to (i * 60000L)
                )
            }

            context.showDialog(
                items.map { it.first },
                items.map { it.second }.indexOf(viewModel.ttsTimer),
                context.getString(R.string.sleep_timer), false, {}
            ) { index ->
                viewModel.ttsTimer = items[index].second
            }
        }

        binding.readVoice.setOnClickListener {
            ioSafe {
                val tts = viewModel.ttsSession?.requireTTS() ?: return@ioSafe

                runOnUiThread {
                    val matchAgainst = tts.voice.locale
                    val ctx = binding.readLanguage.context ?: return@runOnUiThread
                    val voices =
                        mutableListOf<Pair<String, Voice?>>(ctx.getString(R.string.default_text) to null).apply {
                            val voices = tts.voices
                                .filter { it != null && it.locale == matchAgainst }
                                .map {
                                    ("${it.name} ${if (it.isNetworkConnectionRequired) "(☁)" else ""}") to it
                                }
                            addAll(voices.sortedBy { (name, _) -> name })
                        }

                    ctx.showDialog(
                        voices.map { it.first },
                        voices.map { it.second }.indexOf(tts.voice),
                        ctx.getString(R.string.tts_locale), false, {}
                    ) { index ->
                        viewModel.setTTSVoice(voices.getOrNull(index)?.second)
                    }
                }
            }
        }

        binding.apply {
            hardResetStream.isVisible = viewModel.canReload()
            hardResetStream.setOnClickListener {
                showToast(getString(R.string.reload_chapter_format).format(""))
                viewModel.reloadChapter()
            }

            readSettingsScrollVol.isChecked = viewModel.scrollWithVolume
            readSettingsScrollVol.setOnCheckedChangeListener { _, isChecked ->
                viewModel.scrollWithVolume = isChecked
            }

            val settings = AppSettings(this@ReadActivity2)

            readSettingsAuthorNotes.isChecked = settings.reader.authorNotes.get()
            readSettingsAuthorNotes.setOnCheckedChangeListener { _, isChecked ->
                settings.reader.authorNotes.set(isChecked)
                viewModel.refreshChapters()
            }

            readSettingsShowBionic.isChecked = viewModel.bionicReading
            readSettingsShowBionic.setOnCheckedChangeListener { _, isChecked ->
                viewModel.bionicReading = isChecked
            }

            readSettingsIsTextSelectable.isChecked = viewModel.isTextSelectable
            readSettingsIsTextSelectable.setOnCheckedChangeListener { _, isChecked ->
                viewModel.isTextSelectable = isChecked
            }

            readSettingsLockTts.isChecked = viewModel.ttsLock
            readSettingsLockTts.setOnCheckedChangeListener { _, isChecked ->
                viewModel.ttsLock = isChecked
            }

            readSettingsShowTime.isChecked = viewModel.showTime
            readSettingsShowTime.setOnCheckedChangeListener { _, isChecked ->
                viewModel.showTime = isChecked
            }

            readSettingsShowBattery.isChecked = viewModel.showBattery
            readSettingsShowBattery.setOnCheckedChangeListener { _, isChecked ->
                viewModel.showBattery = isChecked
            }

            readSettingsKeepScreenActive.isChecked = viewModel.screenAwake
            readSettingsKeepScreenActive.setOnCheckedChangeListener { _, isChecked ->
                viewModel.screenAwake = isChecked
            }
        }

        val bgColors = resources.getIntArray(R.array.readerBgColors)
        val textColors = resources.getIntArray(R.array.readerTextColors)

        imageHolder = binding.readSettingsColors
        for ((newBgColor, newTextColor) in bgColors zip textColors) {
            ColorRoundCheckmarkBinding.inflate(
                layoutInflater,
                binding.readSettingsColors,
                true
            ).image1.apply {
                backgroundTintList = ColorStateList.valueOf(newBgColor)
                setOnClickListener {
                    viewModel.backgroundColor = newBgColor
                    viewModel.textColor = newTextColor
                    updateImages()
                }
            }
        }

        ColorRoundCheckmarkBinding.inflate(
            layoutInflater,
            binding.readSettingsColors,
            true
        ).image1.apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                foreground = ContextCompat.getDrawable(this.context, R.drawable.ic_baseline_add_24)
            }

            setOnClickListener {
                val builder: AlertDialog.Builder = AlertDialog.Builder(this.context)
                builder.setTitle(getString(R.string.reading_color))

                val colorChoices = arrayOf(
                    getString(R.string.background_color),
                    getString(R.string.text_color)
                )

                builder.setPositiveButton(R.string.ok) { dialog, _ ->
                    dialog.dismiss()
                    updateImages()
                }

                builder.setItems(colorChoices) { _, which ->
                    ColorPickerDialog.newBuilder()
                        .setDialogId(which)
                        .setColor(
                            when (which) {
                                0 -> viewModel.backgroundColor
                                1 -> viewModel.textColor
                                else -> 0
                            }
                        )
                        .show(readActivity ?: return@setItems)
                }

                builder.show()
                updateImages()
            }
        }
        updateImages()

        bottomSheetDialog.show()
    }
}
