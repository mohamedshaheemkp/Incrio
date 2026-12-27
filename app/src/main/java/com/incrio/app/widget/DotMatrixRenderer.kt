package com.incrio.app.widget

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
        dotFillRatio: Float = DotMatrixGlyphs.DOT_FILL_RATIO,
        showSocketBed: Boolean = true,
        isLightSurface: Boolean = false
    ): Bitmap {
        val text = DotMatrixGlyphs.formatCounter(value = value, minDigits = minDigits)
        val clampedRatio = dotFillRatio.coerceIn(0.4f, 0.96f)
        val socketFlag = if (showSocketBed) {
            if (isLightSurface) 2 else 1
        } else {
            0
        }
        val key = CacheKey(text, dotColor, maxWidthPx, maxHeightPx, (clampedRatio * 100f).toInt() * 10 + socketFlag)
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
        val socketRadius = (cell * DotMatrixWave.SOCKET_RADIUS_RATIO) / 2f
        val socketAlpha = ((if (isLightSurface) DotMatrixWave.SOCKET_ALPHA_LIGHT else DotMatrixWave.SOCKET_ALPHA_DARK) * 255f).toInt()
        val baseAlpha = (dotColor ushr 24) and 0xFF
        val strideCols = DotMatrixGlyphs.COLS + DotMatrixGlyphs.DIGIT_GAP_COLS

        spec.text.forEachIndexed { digitIndex, char ->
            val glyph = DotMatrixGlyphs.glyphFor(char)
            val digitStartCol = digitIndex * strideCols
            for (row in 0 until DotMatrixGlyphs.ROWS) {
                val rowMask = glyph[row]
                for (col in 0 until DotMatrixGlyphs.COLS) {
                    val bitMask = 1 shl (DotMatrixGlyphs.COLS - 1 - col)
                    val cx = (digitStartCol + col + 0.5f) * cell
                    val cy = (row + 0.5f) * cell
                    if ((rowMask and bitMask) != 0) {
                        paint.alpha = baseAlpha
                        canvas.drawCircle(cx, cy, radius, paint)
                    } else if (showSocketBed) {
                        paint.alpha = socketAlpha
                        canvas.drawCircle(cx, cy, socketRadius, paint)
                    }
                }
            }
        }

        cache[key] = bitmap
        return bitmap
    }

    /**
     * Renders a single diagonal wave transition frame (uncached so transient frames never evict
     * resting bitmaps from the bounded LRU cache).
     */
    fun renderWaveFrame(
        oldValue: Int,
        newValue: Int,
        progress: Float,
        baseColor: Int,
        crestColor: Int,
        isLightSurface: Boolean = false,
        isDoneAccent: Boolean = false,
        maxWidthPx: Int = 420,
        maxHeightPx: Int = 140,
        minDigits: Int = 3
    ): Bitmap {
        val oldText = DotMatrixGlyphs.formatCounter(value = oldValue, minDigits = minDigits)
        val newText = DotMatrixGlyphs.formatCounter(value = newValue, minDigits = minDigits)
        val targetWidth = maxOf(oldText.length, newText.length)
        val paddedOld = oldText.padStart(targetWidth, '0')
        val paddedNew = newText.padStart(targetWidth, '0')

        val spec = DotMatrixGlyphs.computeLayout(
            text = paddedNew,
            maxWidthPx = maxWidthPx,
            maxHeightPx = maxHeightPx
        )
        val frame = DotMatrixWave.sampleGrid(
            oldText = paddedOld,
            newText = paddedNew,
            progress = progress,
            isLightSurface = isLightSurface,
            isDoneAccent = isDoneAccent
        )

        val bitmap = Bitmap.createBitmap(
            spec.bitmapWidthPx,
            spec.bitmapHeightPx,
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

        val cell = spec.cellSizePx
        for (dot in frame.dots) {
            if (dot.alpha <= 0.005f) continue
            val mixed = DotMatrixWave.mixArgb(baseColor, crestColor, dot.tint)
            paint.color = mixed
            paint.alpha = (dot.alpha * 255f).toInt().coerceIn(0, 255)
            val cx = (dot.col + 0.5f) * cell
            val cy = (dot.row + 0.5f) * cell
            val radius = (cell * dot.radiusRatio) / 2f
            canvas.drawCircle(cx, cy, radius, paint)
        }
        return bitmap
    }
}
