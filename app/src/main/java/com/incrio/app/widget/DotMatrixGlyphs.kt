package com.incrio.app.widget

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * Pure 5x7 dot-matrix glyph definitions and tight-fit bitmap layout calculator.
 * Separated from Android Canvas so layout math and memory budgets stay JVM-testable.
 */
object DotMatrixGlyphs {

    const val COLS: Int = 5
    const val ROWS: Int = 7
    const val DIGIT_GAP_COLS: Int = 2
    const val DOT_FILL_RATIO: Float = 0.76f

    private val DIGITS: Map<Char, IntArray> = mapOf(
        '0' to intArrayOf(
            0b01110,
            0b10001,
            0b10001,
            0b10001,
            0b10001,
            0b10001,
            0b01110
        ),
        '1' to intArrayOf(
            0b00100,
            0b01100,
            0b00100,
            0b00100,
            0b00100,
            0b00100,
            0b01110
        ),
        '2' to intArrayOf(
            0b01110,
            0b10001,
            0b00001,
            0b00110,
            0b01000,
            0b10000,
            0b11111
        ),
        '3' to intArrayOf(
            0b01110,
            0b10001,
            0b00001,
            0b00110,
            0b00001,
            0b10001,
            0b01110
        ),
        '4' to intArrayOf(
            0b00010,
            0b00110,
            0b01010,
            0b10010,
            0b11111,
            0b00010,
            0b00010
        ),
        '5' to intArrayOf(
            0b11111,
            0b10000,
            0b11110,
            0b00001,
            0b00001,
            0b10001,
            0b01110
        ),
        '6' to intArrayOf(
            0b01110,
            0b10000,
            0b10000,
            0b11110,
            0b10001,
            0b10001,
            0b01110
        ),
        '7' to intArrayOf(
            0b11111,
            0b00001,
            0b00010,
            0b00100,
            0b01000,
            0b01000,
            0b01000
        ),
        '8' to intArrayOf(
            0b01110,
            0b10001,
            0b10001,
            0b01110,
            0b10001,
            0b10001,
            0b01110
        ),
        '9' to intArrayOf(
            0b01110,
            0b10001,
            0b10001,
            0b01111,
            0b00001,
            0b00001,
            0b01110
        )
    )

    fun glyphFor(char: Char): IntArray = DIGITS[char] ?: DIGITS.getValue('0')

    fun formatCounter(value: Int, minDigits: Int = 3): String {
        val safeValue = max(0, value)
        return safeValue.toString().padStart(minDigits, '0')
    }

    data class LayoutSpec(
        val text: String,
        val bitmapWidthPx: Int,
        val bitmapHeightPx: Int,
        val cellSizePx: Float,
        val dotRadiusPx: Float
    ) {
        val estimatedArgb8888Bytes: Long
            get() = bitmapWidthPx.toLong() * bitmapHeightPx.toLong() * 4L
    }

    /**
     * Computes a tight-fit bitmap layout within [maxWidthPx] x [maxHeightPx].
     */
    fun computeLayout(
        text: String,
        maxWidthPx: Int = 420,
        maxHeightPx: Int = 140
    ): LayoutSpec {
        require(text.isNotEmpty()) { "Counter text must not be empty." }
        require(maxWidthPx > 0 && maxHeightPx > 0) { "Bounds must be positive." }

        val totalCols = text.length * COLS + (text.length - 1) * DIGIT_GAP_COLS
        val rawCell = min(
            maxWidthPx.toFloat() / totalCols.toFloat(),
            maxHeightPx.toFloat() / ROWS.toFloat()
        )
        val cellSizePx = max(2f, floor(rawCell))
        val widthPx = max(1, (totalCols * cellSizePx).toInt())
        val heightPx = max(1, (ROWS * cellSizePx).toInt())
        val dotRadiusPx = (cellSizePx * DOT_FILL_RATIO) / 2f

        return LayoutSpec(
            text = text,
            bitmapWidthPx = widthPx,
            bitmapHeightPx = heightPx,
            cellSizePx = cellSizePx,
            dotRadiusPx = dotRadiusPx
        )
    }
}
