package com.incrio.app.poc

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

internal enum class WidgetBucket {
    Small,
    Medium,
    Large
}

internal enum class CheckPlacement {
    None,
    ModeRow,
    LabelRow,
    Standalone
}

internal data class WidgetLayoutSpec(
    val bucket: WidgetBucket,
    val paddingDp: Dp,
    val showActivityLabel: Boolean,
    val showModeRow: Boolean,
    val checkPlacement: CheckPlacement,
    val counterHeightDp: Dp,
    val useTextFallback: Boolean,
    val fallbackText: String,
    val fallbackFontSp: Float,
    val gapDp: Dp
)

/**
 * Pure sizing and legibility model for responsive Glance widgets.
 * Mirrors design/color-foundations/widget-model.js: drops optional text before
 * the completion check or count, and falls back to single-line text below 4 dp pitch.
 */
internal object WidgetLayoutPolicy {

    private const val MIN_MATRIX_HEIGHT_DP = 21f
    private const val MIN_DOT_PITCH_DP = 4f
    private const val CHECK_ICON_DP = 16f

    fun compute(
        size: DpSize,
        count: Int,
        showLabel: Boolean,
        isDoneToday: Boolean,
        fontScale: Float = 1f
    ): WidgetLayoutSpec {
        val safeWidth = max(40f, size.width.value)
        val safeHeight = max(40f, size.height.value)
        val safeScale = max(1f, fontScale)

        val bucket = when {
            safeWidth >= 160f && safeHeight >= 160f -> WidgetBucket.Large
            safeWidth < 130f && safeHeight < 130f -> WidgetBucket.Small
            else -> WidgetBucket.Medium
        }

        val pad = when {
            safeWidth < 80f || safeHeight < 80f -> 8f
            bucket == WidgetBucket.Large -> 16f
            else -> 12f
        }
        val gap = if (safeWidth < 80f || safeHeight < 80f) 4f else 8f

        val innerWidth = max(16f, safeWidth - 2f * pad)
        val innerHeight = max(16f, safeHeight - 2f * pad)
        val lineHeight = 16f * safeScale

        var label = showLabel && bucket != WidgetBucket.Small
        var mode = bucket == WidgetBucket.Large && showLabel

        fun availableCounterHeight(withLabel: Boolean, withMode: Boolean): Float {
            var occupied = 0f
            if (withLabel) occupied += lineHeight + gap
            if (withMode) occupied += lineHeight + gap
            if (isDoneToday && !withLabel && !withMode) {
                occupied += CHECK_ICON_DP + gap
            }
            return innerHeight - occupied
        }

        if (availableCounterHeight(label, mode) < MIN_MATRIX_HEIGHT_DP && mode) {
            mode = false
        }
        if (availableCounterHeight(label, mode) < MIN_MATRIX_HEIGHT_DP && label) {
            label = false
        }

        var checkPlacement = when {
            !isDoneToday -> CheckPlacement.None
            mode -> CheckPlacement.ModeRow
            label -> CheckPlacement.LabelRow
            else -> CheckPlacement.Standalone
        }

        var counterHeight = availableCounterHeight(label, mode)
        if (checkPlacement == CheckPlacement.Standalone && counterHeight < MIN_MATRIX_HEIGHT_DP) {
            if (innerHeight - (14f + 4f) >= MIN_MATRIX_HEIGHT_DP) {
                counterHeight = innerHeight - (14f + 4f)
            } else {
                checkPlacement = CheckPlacement.None
                counterHeight = innerHeight
            }
        }
        counterHeight = max(14f, counterHeight)

        val formattedDigits = DotMatrixGlyphs.formatCounter(count)
        val cols = formattedDigits.length * DotMatrixGlyphs.COLS +
            (formattedDigits.length - 1) * DotMatrixGlyphs.DIGIT_GAP_COLS
        val pitchDp = floor(min(innerWidth / cols.toFloat(), counterHeight / DotMatrixGlyphs.ROWS.toFloat()))
        val useFallback = pitchDp < MIN_DOT_PITCH_DP

        val rawText = max(0, count).toString()
        val baseFallback = if (bucket == WidgetBucket.Small) 32f else 22f
        val fontSp = min(
            baseFallback * safeScale,
            min(
                floor(innerWidth / (rawText.length * 0.68f)),
                floor(counterHeight / 1.25f)
            )
        ).coerceAtLeast(10f)

        return WidgetLayoutSpec(
            bucket = bucket,
            paddingDp = pad.dp,
            showActivityLabel = label,
            showModeRow = mode,
            checkPlacement = checkPlacement,
            counterHeightDp = counterHeight.dp,
            useTextFallback = useFallback,
            fallbackText = rawText,
            fallbackFontSp = fontSp,
            gapDp = gap.dp
        )
    }
}
