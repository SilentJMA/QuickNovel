package com.lagradost.quicknovel.ui.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GridTitleTest {

    @Test
    fun blankName_drawsNoLabel() {
        assertNull(gridTitle(""))
        assertNull(gridTitle(null))
    }

    @Test
    fun whitespaceOnlyName_drawsNoLabel() {
        assertNull(gridTitle(" "))
        assertNull(gridTitle("   \n\t  "))
    }

    @Test
    fun normalName_isTheLabel() {
        assertEquals(
            "Magic Academy's Genius Blinker",
            gridTitle("  Magic Academy's Genius Blinker\n"),
        )
        assertEquals(
            "Magic Academy's Genius Blinker",
            gridTitle("Magic\tAcademy's  Genius\nBlinker"),
        )
    }

    @Test
    fun longName_comesBackWhole() {
        val long =
            "The Genius Blinker of the Magic Academy Who Returned After a Thousand Years to Rule"

        assertEquals(long, gridTitle(long))
        assertEquals(long, gridTitle("  $long  "))
    }
}
