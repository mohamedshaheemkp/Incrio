package com.incrio.app.widget

import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Pure dot-matrix diagonal wave sampler shared between home-screen widget bitmaps
 * and the 60/120 fps Compose companion counter. Zero Android dependencies.
 */
object DotMatrixWave {

    const val DURATION_MS: Long = 360L
    const val WIDGET_STEPS: Int = 6
    const val WIDGET_FRAME_DELAY_MS: Long = DURATION_MS / WIDGET_STEPS

    const val SOCKET_ALPHA_DARK: Float = 0.10f
    const val SOCKET_ALPHA_LIGHT: Float = 0.11f
    const val SOCKET_RADIUS_RATIO: Float = 0.36f

    private const val SWEEP_START_SPAN = 0.42f
    private const val SWEEP_DURATION = 0.44f
    private const val CREST_OFFSET = 0.14f
    private const val CREST_WIDTH = 0.22f
    private const val CREST_FALLOFF = 2.2f

    data class DotSample(
        val col: Int,
        val row: Int,
        val alpha: Float,
        val radiusRatio: Float,
        val tint: Float
    )

    data class Frame(
        val totalCols: Int,
        val rows: Int,
        val dots: List<DotSample>
    )

    fun changedDigits(oldText: String, newText: String): BooleanArray {
        val len = max(oldText.length, newText.length)
        val a = oldText.padStart(len, '0')
        val b = newText.padStart(len, '0')
        return BooleanArray(len) { idx -> a[idx] != b[idx] }
    }

    /**
     * Samples the dot matrix along [progress] in [0f..1f]:
     * - Unchanged digits stay locked at full contrast.
     * - Changed digits sweep diagonally (top-left -> bottom-right) with a soft phosphor crest.
     * - Unlit sockets remain faintly visible so the counter reads as physical dot-matrix hardware.
     */
    fun sampleGrid(
        oldText: String,
        newText: String,
        progress: Float,
        isLightSurface: Boolean = false,
        isDoneAccent: Boolean = false
    ): Frame {
        val t = progress.coerceIn(0f, 1f)
        val len = max(oldText.length, newText.length)
        val a = oldText.padStart(len, '0')
        val b = newText.padStart(len, '0')
        val totalCols = len * DotMatrixGlyphs.COLS + (len - 1) * DotMatrixGlyphs.DIGIT_GAP_COLS
        val stride = DotMatrixGlyphs.COLS + DotMatrixGlyphs.DIGIT_GAP_COLS
        val socketAlpha = if (isLightSurface) SOCKET_ALPHA_LIGHT else SOCKET_ALPHA_DARK

        val active = changedDigits(a, b)
        var minActiveCol = totalCols
        var maxActiveCol = 0
        for (d in 0 until len) {
            if (active[d]) {
                minActiveCol = min(minActiveCol, d * stride)
                maxActiveCol = max(maxActiveCol, d * stride + DotMatrixGlyphs.COLS - 1)
            }
        }
        if (minActiveCol > maxActiveCol) {
            minActiveCol = 0
            maxActiveCol = max(1, totalCols - 1)
        }
        val spanCol = max(1, maxActiveCol - minActiveCol).toFloat()
        val rowsMax = max(1, DotMatrixGlyphs.ROWS - 1).toFloat()

        val dots = ArrayList<DotSample>(len * DotMatrixGlyphs.ROWS * DotMatrixGlyphs.COLS)
        for (d in 0 until len) {
            val isActive = active[d]
            val col0 = d * stride
            val oldGlyph = DotMatrixGlyphs.glyphFor(a[d])
            val newGlyph = DotMatrixGlyphs.glyphFor(b[d])

            for (r in 0 until DotMatrixGlyphs.ROWS) {
                val oldMask = oldGlyph[r]
                val newMask = newGlyph[r]
                val ny = r.toFloat() / rowsMax

                for (c in 0 until DotMatrixGlyphs.COLS) {
                    val bit = 1 shl (DotMatrixGlyphs.COLS - 1 - c)
                    val oldOn = (oldMask and bit) != 0
                    val newOn = (newMask and bit) != 0
                    val absCol = col0 + c

                    var intensity = 0f
                    var glow = 0f
                    var wake = 0f

                    if (!isActive || t <= 0f) {
                        intensity = if (oldOn) 1f else 0f
                    } else if (t >= 1f) {
                        intensity = if (newOn) 1f else 0f
                    } else {
                        val nx = ((absCol - minActiveCol).toFloat() / spanCol).coerceIn(0f, 1f)
                        val phase = (nx * 0.58f + ny * 0.42f).coerceIn(0f, 1f)
                        val sweepStart = phase * SWEEP_START_SPAN
                        val localT = easeOutCubic((t - sweepStart) / SWEEP_DURATION)
                        val crestDist = (t - (sweepStart + CREST_OFFSET)) / CREST_WIDTH
                        val crest = exp(-crestDist * crestDist * CREST_FALLOFF)

                        when {
                            oldOn && newOn -> {
                                intensity = 1f
                                glow = crest * 0.55f
                            }
                            !oldOn && newOn -> {
                                intensity = localT
                                glow = crest * 0.95f
                            }
                            oldOn && !newOn -> {
                                intensity = 1f - localT
                                glow = crest * 0.35f
                            }
                            else -> {
                                intensity = 0f
                                wake = crest * 0.45f
                            }
                        }
                    }

                    val alpha = min(1f, max(socketAlpha, intensity * 0.98f + wake * 0.42f))
                    val rawRadius = if (intensity <= 0.01f && wake <= 0.01f) {
                        SOCKET_RADIUS_RATIO
                    } else {
                        0.42f + 0.34f * intensity + 0.14f * wake + 0.12f * glow
                    }
                    val radiusRatio = min(0.92f, rawRadius)
                    val tint = min(1f, glow * if (isDoneAccent) 1.0f else 0.72f)

                    dots.add(
                        DotSample(
                            col = absCol,
                            row = r,
                            alpha = alpha,
                            radiusRatio = radiusRatio,
                            tint = tint
                        )
                    )
                }
            }
        }
        return Frame(totalCols = totalCols, rows = DotMatrixGlyphs.ROWS, dots = dots)
    }

    fun mixArgb(baseArgb: Int, crestArgb: Int, t: Float): Int {
        val k = t.coerceIn(0f, 1f)
        val a0 = (baseArgb ushr 24) and 0xFF
        val r0 = (baseArgb ushr 16) and 0xFF
        val g0 = (baseArgb ushr 8) and 0xFF
        val b0 = baseArgb and 0xFF

        val a1 = (crestArgb ushr 24) and 0xFF
        val r1 = (crestArgb ushr 16) and 0xFF
        val g1 = (crestArgb ushr 8) and 0xFF
        val b1 = crestArgb and 0xFF

        val a = (a0 + (a1 - a0) * k).roundToInt().coerceIn(0, 255)
        val r = (r0 + (r1 - r0) * k).roundToInt().coerceIn(0, 255)
        val g = (g0 + (g1 - g0) * k).roundToInt().coerceIn(0, 255)
        val b = (b0 + (b1 - b0) * k).roundToInt().coerceIn(0, 255)
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun easeOutCubic(x: Float): Float {
        val c = x.coerceIn(0f, 1f)
        return 1f - (1f - c).pow(3)
    }
}
