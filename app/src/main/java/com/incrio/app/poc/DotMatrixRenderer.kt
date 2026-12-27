package com.incrio.app.poc

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint

/**
 * Renders dot-matrix numerals into a tight-fit ARGB_8888 Bitmap for RemoteViews.
 * Uses a small bounded LRU cache so multiple widgets and SizeMode.Responsive
 * buckets reuse existing Bitmaps without redundant Canvas draws.
 */
object DotMatrixRenderer {

    private const val MAX_CACHED_BITMAPS = 4

    private data class CacheKey(
        val text: String,
        val dotColor: Int,
        val maxWidthPx: Int,
        val maxHeightPx: Int,
        val fillRatioHundredths: Int
    )

    private val cache = object : LinkedHashMap<CacheKey, Bitmap>(MAX_CACHED_BITMAPS, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<CacheKey, Bitmap>?): Boolean {
            return size > MAX_CACHED_BITMAPS
        }
    }

    @Synchronized
    fun renderCounter(
        value: Int,
        dotColor: Int,
        maxWidthPx: Int = 420,
        maxHeightPx: Int = 140,
        minDigits: Int = 3,
        dotFillRatio: Float = DotMatrixGlyphs.DOT_FILL_RATIO
    ): Bitmap {
        val text = DotMatrixGlyphs.formatCounter(value = value, minDigits = minDigits)
        val clampedRatio = dotFillRatio.coerceIn(0.4f, 0.96f)
        val key = CacheKey(text, dotColor, maxWidthPx, maxHeightPx, (clampedRatio * 100f).toInt())
        val existing = cache[key]
        if (existing != null && !existing.isRecycled) {
            return existing
        }

        val spec = DotMatrixGlyphs.computeLayout(
            text = text,
            maxWidthPx = maxWidthPx,
            maxHeightPx = maxHeightPx
        )

        val bitmap = Bitmap.createBitmap(
            spec.bitmapWidthPx,
            spec.bitmapHeightPx,
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = dotColor
            style = Paint.Style.FILL
        }

        val cell = spec.cellSizePx
        val radius = (cell * clampedRatio) / 2f
        val strideCols = DotMatrixGlyphs.COLS + DotMatrixGlyphs.DIGIT_GAP_COLS

        spec.text.forEachIndexed { digitIndex, char ->
            val glyph = DotMatrixGlyphs.glyphFor(char)
            val digitStartCol = digitIndex * strideCols
            for (row in 0 until DotMatrixGlyphs.ROWS) {
                val rowMask = glyph[row]
                for (col in 0 until DotMatrixGlyphs.COLS) {
                    val bitMask = 1 shl (DotMatrixGlyphs.COLS - 1 - col)
                    if ((rowMask and bitMask) != 0) {
                        val cx = (digitStartCol + col + 0.5f) * cell
                        val cy = (row + 0.5f) * cell
                        canvas.drawCircle(cx, cy, radius, paint)
                    }
                }
            }
        }

        cache[key] = bitmap
        return bitmap
    }
}
