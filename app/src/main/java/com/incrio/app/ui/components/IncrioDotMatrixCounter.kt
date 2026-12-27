package com.incrio.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.incrio.app.ui.theme.IncrioMotion
import com.incrio.app.ui.theme.LocalIncrioColors
import com.incrio.app.widget.DotMatrixGlyphs
import com.incrio.app.widget.DotMatrixWave

/**
 * Renders a non-negative integer using the shared 5x7 dot-matrix grid with a permanent
 * faint socket bed and a smooth 60/120 fps diagonal phosphor wave on changed digits.
 * Collapses cleanly to an instant swap when reduced motion is active.
 */
@Composable
internal fun IncrioDotMatrixCounter(
    count: Int,
    dotColor: Color,
    modifier: Modifier = Modifier,
    maxHeight: Dp = 56.dp,
    minPitch: Dp = 3.dp,
    minDigits: Int = 3,
    contentAlignment: Alignment = Alignment.CenterStart,
    isDoneAccent: Boolean = false,
    crestColor: Color? = null
) {
    val reducedMotion = IncrioMotion.rememberReducedMotion()
    val colors = LocalIncrioColors.current
    val safeCount = count.coerceAtLeast(0)

    var previousCount by remember { mutableIntStateOf(safeCount) }
    val progress = remember { Animatable(1f) }

    LaunchedEffect(safeCount, reducedMotion) {
        if (safeCount == previousCount) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        if (reducedMotion) {
            previousCount = safeCount
            progress.snapTo(1f)
        } else {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = DotMatrixWave.DURATION_MS.toInt(),
                    easing = LinearEasing
                )
            )
            previousCount = safeCount
        }
    }

    val isLightSurface = dotColor.luminance() < 0.3f
    val resolvedCrest = crestColor ?: if (isDoneAccent) {
        colors.statusDone
    } else if (isLightSurface) {
        colors.statusDone
    } else {
        Color(0xFFC8FBE3)
    }

    BoxWithConstraints(
        modifier = modifier.semantics { contentDescription = "Count $safeCount" },
        contentAlignment = contentAlignment
    ) {
        val oldText = DotMatrixGlyphs.formatCounter(value = previousCount, minDigits = minDigits)
        val newText = DotMatrixGlyphs.formatCounter(value = safeCount, minDigits = minDigits)
        val displayLen = maxOf(oldText.length, newText.length)
        val totalCols = displayLen * DotMatrixGlyphs.COLS + (displayLen - 1) * DotMatrixGlyphs.DIGIT_GAP_COLS

        val pitchByWidth = if (maxWidth.value.isFinite()) maxWidth / totalCols else maxHeight / DotMatrixGlyphs.ROWS
        val pitchByHeight = maxHeight / DotMatrixGlyphs.ROWS
        val pitch = min(pitchByWidth, pitchByHeight)

        if (pitch < minPitch) {
            Text(
                text = safeCount.toString(),
                style = MaterialTheme.typography.displayLarge,
                color = dotColor,
                maxLines = 1
            )
        } else {
            val canvasWidth = pitch * totalCols
            val canvasHeight = pitch * DotMatrixGlyphs.ROWS
            val baseArgb = dotColor.toArgb()
            val crestArgb = resolvedCrest.toArgb()

            Canvas(
                modifier = Modifier
                    .width(canvasWidth)
                    .height(canvasHeight)
            ) {
                val cellPx = pitch.toPx()
                val frame = DotMatrixWave.sampleGrid(
                    oldText = oldText.padStart(displayLen, '0'),
                    newText = newText.padStart(displayLen, '0'),
                    progress = progress.value,
                    isLightSurface = isLightSurface,
                    isDoneAccent = isDoneAccent
                )

                for (dot in frame.dots) {
                    if (dot.alpha <= 0.005f) continue
                    val mixedColor = Color(DotMatrixWave.mixArgb(baseArgb, crestArgb, dot.tint))
                    drawCircle(
                        color = mixedColor.copy(alpha = dot.alpha),
                        radius = (cellPx * dot.radiusRatio) / 2f,
                        center = Offset(
                            x = (dot.col + 0.5f) * cellPx,
                            y = (dot.row + 0.5f) * cellPx
                        )
                    )
                }
            }
        }
    }
}
