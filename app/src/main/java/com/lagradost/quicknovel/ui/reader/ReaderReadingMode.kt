package com.lagradost.quicknovel.ui.reader

import androidx.annotation.StringRes
import com.lagradost.quicknovel.R

internal enum class ReaderReadingMode(val prefValue: Int, @StringRes val labelRes: Int) {
    PAGE(0, R.string.reading_mode_page),
    SCROLL(1, R.string.reading_mode_scroll),
    ;

    companion object {
        fun fromPref(value: Int?): ReaderReadingMode =
            entries.firstOrNull { it.prefValue == value } ?: PAGE
    }
}
