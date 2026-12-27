package com.incrio.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.incrio.app.ui.theme.IncrioMotion
import com.incrio.app.ui.theme.Layout
import com.incrio.app.ui.theme.LocalIncrioColors

internal enum class IncrioButtonStyle {
    Primary,
    Secondary,
    Tertiary,
    Destructive
}

/**
 * Capsule pill button with spring press physics and crisp neutral hierarchy.
 */
@Composable
internal fun IncrioButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: IncrioButtonStyle = IncrioButtonStyle.Primary,
    enabled: Boolean = true,
    @DrawableRes leadingIconRes: Int? = null,
    hapticOnClick: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    val colors = LocalIncrioColors.current
    val haptic = LocalHapticFeedback.current
    val reducedMotion = IncrioMotion.rememberReducedMotion()
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !reducedMotion) IncrioMotion.PRESS_SCALE else 1f,
        animationSpec = IncrioMotion.pressScaleSpec(reducedMotion),
        label = "btnScale"
    )
    val targetContainer = when {
        !enabled -> colors.actionDisabled
        style == IncrioButtonStyle.Primary -> if (pressed) colors.actionPressed else colors.actionPrimary
        style == IncrioButtonStyle.Secondary -> if (pressed) colors.surfacePressed else colors.surfaceSubtle
        style == IncrioButtonStyle.Destructive -> if (pressed) colors.statusError else Color.Transparent
        else -> if (pressed) colors.surfaceSubtle else Color.Transparent
    }
    val targetContent = when {
        !enabled -> colors.actionOnDisabled
        style == IncrioButtonStyle.Primary -> colors.actionOnPrimary
        style == IncrioButtonStyle.Destructive -> if (pressed) colors.surfaceCard else colors.statusError
        else -> colors.textPrimary
    }
    val containerColor by animateColorAsState(
        targetValue = targetContainer,
        animationSpec = tween(IncrioMotion.durationMs(120, reducedMotion)),
        label = "btnBg"
    )
    val contentColor by animateColorAsState(
        targetValue = targetContent,
        animationSpec = tween(IncrioMotion.durationMs(120, reducedMotion)),
        label = "btnFg"
    )
    val border = when {
        !enabled -> null
        style == IncrioButtonStyle.Destructive -> BorderStroke(Layout.Stroke.hairline, colors.statusError)
        else -> null
    }

    Button(
        onClick = {
            if (hapticOnClick) {
                IncrioMotion.performTick(haptic)
            }
            onClick()
        },
        enabled = enabled,
        shape = CircleShape,
        border = border,
        interactionSource = interactionSource,
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = colors.actionDisabled,
            disabledContentColor = colors.actionOnDisabled
        ),
        contentPadding = PaddingValues(horizontal = Layout.Space.lg, vertical = Layout.Space.sm),
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .defaultMinSize(minWidth = Layout.Touch.minimum, minHeight = Layout.Touch.minimum)
            .incrioFocusRing(Layout.Radius.pill)
    ) {
        if (leadingIconRes != null) {
            Icon(
                painter = painterResource(id = leadingIconRes),
                contentDescription = null,
                modifier = Modifier.size(Layout.Icon.small)
            )
            Spacer(modifier = Modifier.width(Layout.Space.xs))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun IncrioPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    @DrawableRes leadingIconRes: Int? = null,
    hapticOnClick: Boolean = true
) = IncrioButton(text, onClick, modifier, IncrioButtonStyle.Primary, enabled, leadingIconRes, hapticOnClick)

@Composable
internal fun IncrioSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    @DrawableRes leadingIconRes: Int? = null
) = IncrioButton(text, onClick, modifier, IncrioButtonStyle.Secondary, enabled, leadingIconRes)

@Composable
internal fun IncrioTertiaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    @DrawableRes leadingIconRes: Int? = null
) = IncrioButton(text, onClick, modifier, IncrioButtonStyle.Tertiary, enabled, leadingIconRes)

@Composable
internal fun IncrioDestructiveButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) = IncrioButton(text, onClick, modifier, IncrioButtonStyle.Destructive, enabled)

/**
 * Circular icon action button (48x48 dp hit target) with subtle spring press feedback.
 */
@Composable
internal fun IncrioCircleIconButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    subtle: Boolean = true,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    val colors = LocalIncrioColors.current
    val haptic = LocalHapticFeedback.current
    val reducedMotion = IncrioMotion.rememberReducedMotion()
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !reducedMotion) IncrioMotion.ICON_PRESS_SCALE else 1f,
        animationSpec = IncrioMotion.pressScaleSpec(reducedMotion),
        label = "iconBtnScale"
    )
    val containerColor = when {
        !enabled -> colors.actionDisabled
        primary -> if (pressed) colors.actionPressed else colors.actionPrimary
        pressed -> colors.surfacePressed
        subtle -> colors.surfaceCard
        else -> Color.Transparent
    }
    val tint = when {
        !enabled -> colors.actionOnDisabled
        primary -> colors.actionOnPrimary
        else -> colors.textPrimary
    }
    val border = if (!primary && subtle && enabled) {
        BorderStroke(Layout.Stroke.hairline, colors.borderHairline)
    } else {
        null
    }

    Box(
        modifier = modifier
            .size(Layout.Touch.minimum)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
            enabled = enabled,
            shape = CircleShape,
            color = containerColor,
            border = border,
            interactionSource = interactionSource,
            modifier = Modifier
                .size(40.dp)
                .incrioFocusRing(Layout.Radius.pill)
                .semantics { role = Role.Button }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(Layout.Icon.standard)
                )
            }
        }
    }
}
