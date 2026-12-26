package com.lagradost.quicknovel.ui.reader

internal enum class ReaderTapZone { PREVIOUS, CHROME, NEXT }

internal fun readerTapZone(x: Float, width: Float, isRtl: Boolean): ReaderTapZone {
    if (!width.isFinite() || width <= 0f || !x.isFinite()) return ReaderTapZone.CHROME
    val clamped = x.coerceIn(0f, width)
    val third = width / 3f
    val band = when {
        clamped < third -> 0
        clamped < third * 2f -> 1
        else -> 2
    }
    return when {
        band == 1 -> ReaderTapZone.CHROME
        isRtl -> if (band == 0) ReaderTapZone.NEXT else ReaderTapZone.PREVIOUS
        else -> if (band == 0) ReaderTapZone.PREVIOUS else ReaderTapZone.NEXT
    }
}
