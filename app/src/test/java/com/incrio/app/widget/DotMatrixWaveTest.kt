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
    fun sampleGrid_omitsEmptySpaceDotsAtRestAndDuringWave() {
        val start = DotMatrixWave.sampleGrid("024", "025", progress = 0f)
        val mid = DotMatrixWave.sampleGrid("024", "025", progress = 0.5f)
        val end = DotMatrixWave.sampleGrid("024", "025", progress = 1f)

        // All dots start and end untinted and fully opaque (no faint socket bed).
        assertTrue(start.dots.all { it.tint == 0f && it.alpha == 1f })
        assertTrue(end.dots.all { it.tint == 0f && it.alpha == 1f })

        // Verify a cell that is off in both '4' and '5' is never emitted even mid-wave.
        val onesStart = (DotMatrixGlyphs.COLS + DotMatrixGlyphs.DIGIT_GAP_COLS) * 2
        val alwaysEmptyPresent = mid.dots.any { it.col == onesStart + 1 && it.row == 5 }
        assertFalse(alwaysEmptyPresent)
        assertTrue(end.dots.size < 3 * DotMatrixGlyphs.ROWS * DotMatrixGlyphs.COLS)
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
