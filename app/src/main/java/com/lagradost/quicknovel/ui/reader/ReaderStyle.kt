package com.lagradost.quicknovel.ui.reader

import android.graphics.Typeface
import android.text.TextPaint
import com.lagradost.quicknovel.util.UIHelper.systemFonts

/** The text metrics the reading surface draws with, one value per stored reader preference. */
data class ReaderStyle(
    val typeface: Typeface,
    val textSizePx: Float,
    val textColor: Int,
    val backgroundColor: Int,
    val bionicReading: Boolean,
    val horizontalPaddingPx: Int,
    val verticalPaddingPx: Int,
    val lineSpacingPx: Float,
) {
    fun textPaint(): TextPaint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply {
        typeface = this@ReaderStyle.typeface
        textSize = this@ReaderStyle.textSizePx
        color = this@ReaderStyle.textColor
    }
}

/** The reader keeps the font as a file name, so an unreadable file falls back to the default face. */
fun readerTypeface(fontName: String): Typeface {
    val file = systemFonts.firstOrNull { it.name == fontName } ?: return Typeface.SANS_SERIF
    return try {
        Typeface.createFromFile(file)
    } catch (_: Throwable) {
        Typeface.SANS_SERIF
    }
}
