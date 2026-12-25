package com.lagradost.quicknovel.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.res.Resources
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.TransactionTooLargeException
import android.util.Log
import android.widget.Toast.LENGTH_LONG
import androidx.annotation.ColorInt
import androidx.core.content.getSystemService
import com.lagradost.quicknovel.BaseApplication.Companion.context
import com.lagradost.quicknovel.CommonActivity.showToast
import com.lagradost.quicknovel.R
import com.lagradost.quicknovel.ui.UiText
import com.lagradost.quicknovel.ui.txt
import java.io.File
import java.text.CharacterIterator
import java.text.StringCharacterIterator
import kotlin.math.absoluteValue
import kotlin.math.sign

val Int.toPx: Int get() = (this * Resources.getSystem().displayMetrics.density).toInt()
val Float.toPx: Float get() = (this * Resources.getSystem().displayMetrics.density)
val Int.toDp: Int get() = (this / Resources.getSystem().displayMetrics.density).toInt()
val Float.toDp: Float get() = (this / Resources.getSystem().displayMetrics.density)

fun Int.divCeil(other: Int): Int {
    return this.floorDiv(other) + this.rem(other).sign.absoluteValue
}

fun Long.divCeil(other: Long): Long {
    return this.floorDiv(other) + this.rem(other).sign.absoluteValue
}

object UIHelper {
    fun clipboardHelper(label: UiText, text: CharSequence) {
        val ctx = context ?: return
        try {
            ctx.let {
                val clip = ClipData.newPlainText(label.asString(ctx), text)
                val labelSuffix = txt(R.string.toast_copied).asString(ctx)
                ctx.getSystemService<ClipboardManager>()?.setPrimaryClip(clip)

                if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
                    showToast("${label.asString(ctx)} $labelSuffix")
                }
            }
        } catch (t: Throwable) {
            Log.e("ClipboardService", "$t")
            when (t) {
                is SecurityException -> {
                    showToast(R.string.clipboard_permission_error)
                }

                is TransactionTooLargeException -> {
                    showToast(R.string.clipboard_too_large)
                }

                else -> {
                    showToast(R.string.clipboard_unknown_error, LENGTH_LONG)
                }
            }
        }
    }

    fun humanReadableByteCountSI(bytes: Int): String {
        if (-1000 < bytes && bytes < 1000) {
            return "$bytes"
        }
        val ci: CharacterIterator = StringCharacterIterator("kMGTPE")
        var currentBytes = bytes
        while (currentBytes <= -999950 || currentBytes >= 999950) {
            currentBytes /= 1000
            ci.next()
        }
        return String.format("%.1f%c", currentBytes / 1000.0, ci.current()).replace(',', '.')
    }

    fun Context.colorFromAttribute(attribute: Int): Int {
        val attributes = obtainStyledAttributes(intArrayOf(attribute))
        val color = attributes.getColor(0, 0)
        attributes.recycle()
        return color
    }

    val systemFonts: Array<File> by lazy {
        getAllFonts()
    }

    private fun getAllFonts(): Array<File> {
        return try {
            val path = "/system/fonts"
            val file = File(path)
            file.listFiles() ?: emptyArray()
        } catch (t: Throwable) {
            emptyArray()
        }
    }

    fun Context.requestAudioFocus(focusRequest: AudioFocusRequest?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && focusRequest != null) {
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            audioManager.requestAudioFocus(focusRequest)
        } else {
            val audioManager: AudioManager =
                getSystemService(Context.AUDIO_SERVICE) as AudioManager
            audioManager.requestAudioFocus(
                null,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
            )
        }
    }

    fun Context.unRequestAudioFocus(focusRequest: AudioFocusRequest?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && focusRequest != null) {
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            audioManager.abandonAudioFocusRequest(focusRequest)
        }
    }

    fun parseFontFileName(name: String?): String {
        return (if (name.isNullOrEmpty()) "Default" else name)
            .replace('-', ' ')
            .replace(".ttf", "")
            .replace(".ttc", "")
            .replace(".otf", "")
            .replace(".otc", "")
    }
}
