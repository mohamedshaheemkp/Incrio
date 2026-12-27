package com.incrio.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.incrio.app.R
import com.incrio.app.ui.theme.IncrioMotion
import com.incrio.app.ui.theme.Layout
import com.incrio.app.ui.theme.LocalIncrioColors

internal enum class IncrioBrandVariant {
    Symbol,
    Lockup
}

/**
 * Draws a keyboard/directional focus ring without shifting layout.
 */
internal fun Modifier.incrioFocusRing(
    cornerRadius: Dp = Layout.Radius.control
): Modifier = composed {
    val inputModeManager = LocalInputModeManager.current
    val focusColor = LocalIncrioColors.current.borderFocus
    var isFocused by remember { mutableStateOf(false) }

    this
        .onFocusChanged { isFocused = it.isFocused }
        .drawBehind {
            if (isFocused && inputModeManager.inputMode == InputMode.Keyboard) {
                val strokePx = Layout.Stroke.focus.toPx()
                val gapPx = Layout.Stroke.gap.toPx()
                val insetOffset = gapPx + strokePx / 2f
                val outerRadiusPx = (cornerRadius + Layout.Stroke.gap + Layout.Stroke.focus / 2f).toPx()
                drawRoundRect(
                    color = focusColor,
                    topLeft = Offset(-insetOffset, -insetOffset),
                    size = Size(size.width + insetOffset * 2f, size.height + insetOffset * 2f),
                    cornerRadius = CornerRadius(outerRadiusPx, outerRadiusPx),
                    style = Stroke(width = strokePx)
                )
            }
        }
}

@Composable
internal fun IncrioBrandMark(
    variant: IncrioBrandVariant,
    modifier: Modifier = Modifier,
    tint: Color = LocalIncrioColors.current.textPrimary,
    contentDescription: String? = null
) {
    when (variant) {
        IncrioBrandVariant.Symbol -> {
            Image(
                painter = painterResource(id = R.drawable.incrio_symbol),
                contentDescription = contentDescription,
                colorFilter = ColorFilter.tint(tint),
                modifier = modifier
            )
        }
        IncrioBrandVariant.Lockup -> {
            Row(
                modifier = modifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.incrio_symbol),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(tint),
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "Incrio.",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-0.025).em
                    ),
                    color = tint
                )
            }
        }
    }
}

/**
 * Minimal flat surface card with optional tactile spring press scale when clickable.
 */
@Composable
internal fun IncrioCard(
    modifier: Modifier = Modifier,
    padding: Dp = Layout.Space.lg,
    cornerRadius: Dp = Layout.Radius.card,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalIncrioColors.current
    val reducedMotion = IncrioMotion.rememberReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && pressed && !reducedMotion) IncrioMotion.PRESS_SCALE else 1f,
        animationSpec = IncrioMotion.pressScaleSpec(reducedMotion),
        label = "cardScale"
    )
    val shape = RoundedCornerShape(cornerRadius)
    val interactiveModifier = if (onClick != null) {
        Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .incrioFocusRing(cornerRadius)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
    } else {
        Modifier
    }

    val isDark = colors.surfaceCanvas.luminance() < 0.25f
    val borderBrush = Brush.verticalGradient(
        colors = if (isDark) {
            listOf(colors.textPrimary.copy(alpha = 0.14f), colors.borderHairline.copy(alpha = 0.65f))
        } else {
            listOf(colors.borderHairline.copy(alpha = 0.5f), colors.borderHairline)
        }
    )

    Surface(
        modifier = modifier.then(interactiveModifier),
        color = if (onClick != null && pressed) colors.surfaceSubtle else colors.surfaceCard,
        shape = shape,
        border = BorderStroke(Layout.Stroke.hairline, borderBrush)
    ) {
        Column(modifier = Modifier.padding(padding), content = content)
    }
}

/**
 * Inset grouped container inspired by iOS Settings lists.
 */
@Composable
internal fun IncrioGroupedCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalIncrioColors.current
    val isDark = colors.surfaceCanvas.luminance() < 0.25f
    val borderBrush = Brush.verticalGradient(
        colors = if (isDark) {
            listOf(colors.textPrimary.copy(alpha = 0.12f), colors.borderHairline.copy(alpha = 0.65f))
        } else {
            listOf(colors.borderHairline.copy(alpha = 0.5f), colors.borderHairline)
        }
    )
    Surface(
        modifier = modifier,
        color = colors.surfaceCard,
        shape = RoundedCornerShape(Layout.Radius.card),
        border = BorderStroke(Layout.Stroke.hairline, borderBrush)
    ) {
        Column(content = content)
    }
}

@Composable
internal fun IncrioGroupDivider(
    startInset: Dp = Layout.Space.lg
) {
    val colors = LocalIncrioColors.current
    HorizontalDivider(
        modifier = Modifier.padding(start = startInset),
        thickness = Layout.Stroke.hairline,
        color = colors.borderHairline
    )
}

@Composable
internal fun IncrioNavRow(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes iconRes: Int? = null,
    value: String? = null,
    destructive: Boolean = false
) {
    val colors = LocalIncrioColors.current
    val haptic = LocalHapticFeedback.current
    val reducedMotion = IncrioMotion.rememberReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val rowBg by animateColorAsState(
        targetValue = if (pressed) colors.surfacePressed else Color.Transparent,
        animationSpec = tween(IncrioMotion.durationMs(120, reducedMotion)),
        label = "navRowBg"
    )
    val chevronOffset by animateDpAsState(
        targetValue = if (pressed && !reducedMotion) 3.dp else 0.dp,
        animationSpec = IncrioMotion.sizeDpSpec(reducedMotion),
        label = "navChevron"
    )
    val ink = if (destructive) colors.statusError else colors.textPrimary

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = Layout.Size.fieldMin)
            .background(rowBg)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    IncrioMotion.performTick(haptic)
                    onClick()
                }
            )
            .padding(horizontal = Layout.Space.lg, vertical = Layout.Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = if (destructive) colors.statusError else colors.textSecondary,
                    modifier = Modifier.size(Layout.Icon.small)
                )
                Spacer(modifier = Modifier.width(Layout.Space.sm))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = ink
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Layout.Space.xxs)
        ) {
            if (!value.isNullOrBlank()) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }
            Icon(
                painter = painterResource(id = R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = colors.textTertiary,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer { translationX = chevronOffset.toPx() }
            )
        }
    }
}

@Composable
internal fun IncrioInfoRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalIncrioColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = Layout.Touch.minimum)
            .padding(horizontal = Layout.Space.lg, vertical = Layout.Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textPrimary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary
        )
    }
}
