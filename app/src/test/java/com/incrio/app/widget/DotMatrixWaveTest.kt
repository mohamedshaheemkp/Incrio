package com.incrio.app.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DotMatrixWaveTest {

    @Test
    fun changedDigits_singleIncrementOnlyMarksOnesDigit() {
        val changed = DotMatrixWave.changedDigits("024", "025")
        assertEquals(3, changed.size)
        assertFalse(changed[0])
        assertFalse(changed[1])
        assertTrue(changed[2])
    }

    @Test
    fun changedDigits_carryMarksTensAndOnesDigits() {
        val changed = DotMatrixWave.changedDigits("029", "030")
        assertFalse(changed[0])
        assertTrue(changed[1])
        assertTrue(changed[2])
    }

    @Test
    fun sampleGrid_restEndpointsMatchExactSocketAndActiveDots() {
        val start = DotMatrixWave.sampleGrid("024", "025", progress = 0f, isLightSurface = false)
        val end = DotMatrixWave.sampleGrid("024", "025", progress = 1f, isLightSurface = false)

        // All dots start and end untinted.
        assertTrue(start.dots.all { it.tint == 0f })
        assertTrue(end.dots.all { it.tint == 0f })

        // Unlit sockets sit at SOCKET_ALPHA_DARK and SOCKET_RADIUS_RATIO.
        val socketDots = end.dots.filter { it.alpha < 0.2f }
        assertTrue(socketDots.isNotEmpty())
        assertTrue(socketDots.all { it.alpha == DotMatrixWave.SOCKET_ALPHA_DARK })
        assertTrue(socketDots.all { it.radiusRatio == DotMatrixWave.SOCKET_RADIUS_RATIO })

        // Active dots sit near full opacity.
        val litDots = end.dots.filter { it.alpha > 0.9f }
        assertTrue(litDots.isNotEmpty())
    }

    @Test
    fun sampleGrid_midWaveOnlyTintsChangedDigit() {
        val frame = DotMatrixWave.sampleGrid("024", "025", progress = 0.5f)
        val stride = DotMatrixGlyphs.COLS + DotMatrixGlyphs.DIGIT_GAP_COLS
        val unchangedDots = frame.dots.filter { it.col < stride * 2 }
        val changedDots = frame.dots.filter { it.col >= stride * 2 }

        assertTrue(unchangedDots.all { it.tint == 0f })
        assertTrue(changedDots.any { it.tint > 0.3f })
    }

    @Test
    fun sampleGrid_diagonalWaveLeadsTopLeftBeforeBottomRight() {
        // Pick a digit where both top-left and bottom-right transition off -> on (or compare tint at early progress).
        val frame = DotMatrixWave.sampleGrid("000", "008", progress = 0.25f)
        val onesStart = (DotMatrixGlyphs.COLS + DotMatrixGlyphs.DIGIT_GAP_COLS) * 2
        val topLeft = frame.dots.first { it.col == onesStart + 1 && it.row == 0 }
        val bottomRight = frame.dots.first { it.col == onesStart + 3 && it.row == 6 }

        assertTrue(
            "Expected top-left (${topLeft.tint}) to lead bottom-right (${bottomRight.tint})",
            topLeft.tint > bottomRight.tint
        )
    }

    @Test
    fun mixArgb_interpolatesEndpointsAndMidpoint() {
        val black = 0xFF000000.toInt()
        val white = 0xFFFFFFFF.toInt()

        assertEquals(black, DotMatrixWave.mixArgb(black, white, 0f))
        assertEquals(white, DotMatrixWave.mixArgb(black, white, 1f))
        assertEquals(0xFF808080.toInt(), DotMatrixWave.mixArgb(black, white, 0.5f))
    }
}
