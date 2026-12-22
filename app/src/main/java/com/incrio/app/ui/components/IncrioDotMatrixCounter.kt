package com.incrio.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.incrio.app.poc.DotMatrixGlyphs
import com.incrio.app.ui.theme.IncrioMotion

/**
 * Renders a non-negative integer using the shared 5x7 DotMatrixGlyphs masks in Compose Canvas,
 * with a subtle fluid tick animation when the count changes (disabled under reduced motion).
 */
@Composable
internal fun IncrioDotMatrixCounter(
    count: Int,
    dotColor: Color,
    modifier: Modifier = Modifier,
    maxHeight: Dp = 56.dp,
    minPitch: Dp = 3.dp,
    minDigits: Int = 3,
    contentAlignment: Alignment = Alignment.CenterStart
) {
    val reducedMotion = IncrioMotion.rememberReducedMotion()
    val popScale = remember { Animatable(1f) }
    val safeCount = count.coerceAtLeast(0)

    LaunchedEffect(safeCount, reducedMotion) {
        if (!reducedMotion) {
            popScale.snapTo(1.06f)
            popScale.animateTo(1f, IncrioMotion.counterPopSpec(false))
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .graphicsLayer {
                scaleX = popScale.value
                scaleY = popScale.value
            }
            .semantics { contentDescription = "Count $safeCount" },
        contentAlignment = contentAlignment
    ) {
        AnimatedContent(
            targetState = safeCount,
            transitionSpec = {
                val dur = IncrioMotion.durationMs(IncrioMotion.COUNTER_MS, reducedMotion)
                if (dur == 0) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else {
                    val dir = if (targetState >= initialState) 1 else -1
                    (fadeIn(tween(dur)) + slideInVertically(tween(dur)) { dir * it / 5 }) togetherWith
                        (fadeOut(tween(dur / 2)) + slideOutVertically(tween(dur)) { -dir * it / 5 })
                }
            },
            label = "dotCounter"
        ) { displayedCount ->
            val formatted = DotMatrixGlyphs.formatCounter(value = displayedCount, minDigits = minDigits)
            val totalCols = formatted.length * DotMatrixGlyphs.COLS +
                (formatted.length - 1) * DotMatrixGlyphs.DIGIT_GAP_COLS

            val pitchByWidth = if (maxWidth.value.isFinite()) maxWidth / totalCols else maxHeight / DotMatrixGlyphs.ROWS
            val pitchByHeight = maxHeight / DotMatrixGlyphs.ROWS
            val pitch = min(pitchByWidth, pitchByHeight)

            if (pitch < minPitch) {
                Text(
                    text = displayedCount.toString(),
                    style = MaterialTheme.typography.displayLarge,
                    color = dotColor,
                    maxLines = 1
                )
            } else {
                val canvasWidth = pitch * totalCols
                val canvasHeight = pitch * DotMatrixGlyphs.ROWS
                val strideCols = DotMatrixGlyphs.COLS + DotMatrixGlyphs.DIGIT_GAP_COLS

                Canvas(
                    modifier = Modifier
                        .width(canvasWidth)
                        .height(canvasHeight)
                ) {
                    val cellPx = pitch.toPx()
                    val radiusPx = (cellPx * DotMatrixGlyphs.DOT_FILL_RATIO) / 2f

                    formatted.forEachIndexed { digitIndex, char ->
                        val glyph = DotMatrixGlyphs.glyphFor(char)
                        val startCol = digitIndex * strideCols
                        for (row in 0 until DotMatrixGlyphs.ROWS) {
                            val rowMask = glyph[row]
                            for (col in 0 until DotMatrixGlyphs.COLS) {
                                val bitMask = 1 shl (DotMatrixGlyphs.COLS - 1 - col)
                                if ((rowMask and bitMask) != 0) {
                                    drawCircle(
                                        color = dotColor,
                                        radius = radiusPx,
                                        center = Offset(
                                            x = (startCol + col + 0.5f) * cellPx,
                                            y = (row + 0.5f) * cellPx
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
