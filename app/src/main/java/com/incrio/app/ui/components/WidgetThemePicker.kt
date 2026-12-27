package com.incrio.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.incrio.app.R
import com.incrio.app.ui.theme.IncrioMotion
import com.incrio.app.ui.theme.Layout
import com.incrio.app.ui.theme.LocalIncrioColors
import com.incrio.app.widget.WidgetThemePresets

/**
 * Calm horizontal selector for per-widget color presets with spring press & check transitions.
 */
@Composable
internal fun WidgetThemeSwatchRow(
    selectedThemeId: String,
    contrast: Boolean,
    onSelectTheme: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalIncrioColors.current
    val haptic = LocalHapticFeedback.current
    val reducedMotion = IncrioMotion.rememberReducedMotion()
    val normalizedSelected = WidgetThemePresets.normalizeId(selectedThemeId)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Layout.Space.xs)
    ) {
        WidgetThemePresets.all.forEach { preset ->
            val isSelected = preset.id == normalizedSelected
            val swatchPalette = if (contrast) preset.highContrast else preset.standard
            val interactionSource = remember { MutableInteractionSource() }
            val pressed by interactionSource.collectIsPressedAsState()

            val scale by animateFloatAsState(
                targetValue = if (pressed && !reducedMotion) IncrioMotion.PRESS_SCALE else 1f,
                animationSpec = IncrioMotion.pressScaleSpec(reducedMotion),
                label = "presetScale"
            )
            val borderColor by animateColorAsState(
                targetValue = if (isSelected) colors.borderFocus else colors.borderHairline,
                animationSpec = tween(IncrioMotion.durationMs(180, reducedMotion)),
                label = "presetBorder"
            )
            val borderWidth by animateDpAsState(
                targetValue = if (isSelected) 2.dp else Layout.Stroke.hairline,
                animationSpec = IncrioMotion.sizeDpSpec(reducedMotion),
                label = "presetStroke"
            )
            val textColor by animateColorAsState(
                targetValue = if (isSelected) colors.textPrimary else colors.textSecondary,
                animationSpec = tween(IncrioMotion.durationMs(160, reducedMotion)),
                label = "presetInk"
            )

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(RoundedCornerShape(Layout.Radius.control))
                    .selectable(
                        selected = isSelected,
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.RadioButton,
                        onClick = {
                            if (!isSelected) {
                                IncrioMotion.performTick(haptic)
                                onSelectTheme(preset.id)
                            }
                        }
                    ),
                color = if (pressed) colors.surfaceSubtle else colors.surfaceCard,
                shape = RoundedCornerShape(Layout.Radius.control),
                border = BorderStroke(borderWidth, borderColor)
            ) {
                Column(
                    modifier = Modifier.padding(vertical = Layout.Space.sm, horizontal = Layout.Space.xs),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        modifier = Modifier.size(32.dp),
                        shape = CircleShape,
                        color = swatchPalette.surface,
                        border = BorderStroke(Layout.Stroke.hairline, swatchPalette.border)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            AnimatedContent(
                                targetState = isSelected,
                                transitionSpec = {
                                    val dur = IncrioMotion.durationMs(180, reducedMotion)
                                    (fadeIn(tween(dur)) + scaleIn(tween(dur), initialScale = 0.6f)) togetherWith
                                        (fadeOut(tween(dur / 2)) + scaleOut(tween(dur / 2), targetScale = 0.6f))
                                },
                                label = "swatchMark"
                            ) { active ->
                                if (active) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_check),
                                        contentDescription = null,
                                        tint = swatchPalette.count,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(swatchPalette.count)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(Layout.Space.xs))
                    Text(
                        text = preset.displayName,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
