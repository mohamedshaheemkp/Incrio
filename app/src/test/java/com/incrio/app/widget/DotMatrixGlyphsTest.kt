package com.incrio.app.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DotMatrixGlyphsTest {

    @Test
    fun formatCounter_padsThreeDigitsAndExpandsAbove999() {
        assertEquals("000", DotMatrixGlyphs.formatCounter(0))
        assertEquals("024", DotMatrixGlyphs.formatCounter(24))
        assertEquals("999", DotMatrixGlyphs.formatCounter(999))
        assertEquals("1000", DotMatrixGlyphs.formatCounter(1000))
        assertEquals("000", DotMatrixGlyphs.formatCounter(-5))
    }

    @Test
    fun allDigitsHaveSevenRowsWithinFiveBitMask() {
        for (digit in '0'..'9') {
            val rows = DotMatrixGlyphs.glyphFor(digit)
            assertEquals(DotMatrixGlyphs.ROWS, rows.size)
            assertTrue(rows.all { it in 0..0b11111 })
        }
    }

    @Test
    fun computeLayout_staysTightlyBoundedForAndroid17BitmapCap() {
        val threeDigitSpec = DotMatrixGlyphs.computeLayout(text = "024")
        val fourDigitSpec = DotMatrixGlyphs.computeLayout(text = "1024")

        assertTrue(threeDigitSpec.bitmapWidthPx <= 420)
        assertTrue(threeDigitSpec.bitmapHeightPx <= 140)
        assertTrue(fourDigitSpec.bitmapWidthPx <= 420)
        assertTrue(fourDigitSpec.bitmapHeightPx <= 140)

        // Even on a compact 720x1280 display (6 * w * h = 5,529,600 bytes),
        // a tight numeral bitmap remains well under 5% of the IPC budget.
        assertTrue(threeDigitSpec.estimatedArgb8888Bytes < 250_000L)
        assertTrue(fourDigitSpec.estimatedArgb8888Bytes < 250_000L)
    }

    @Test
    fun computeLayout_handlesFiveDigitsWithoutExceedingBounds() {
        val fiveDigitSpec = DotMatrixGlyphs.computeLayout(text = "12345")

        assertTrue(fiveDigitSpec.bitmapWidthPx <= 420)
        assertTrue(fiveDigitSpec.bitmapHeightPx <= 140)
        assertTrue(fiveDigitSpec.cellSizePx >= 2f)
        assertTrue(fiveDigitSpec.estimatedArgb8888Bytes < 250_000L)
    }
}
