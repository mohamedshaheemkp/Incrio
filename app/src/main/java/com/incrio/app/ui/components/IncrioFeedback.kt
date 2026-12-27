package com.incrio.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.incrio.app.R
import com.incrio.app.ui.theme.IncrioMotion
import com.incrio.app.ui.theme.Layout
import com.incrio.app.ui.theme.LocalIncrioColors
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * Quiet capsule badge used exclusively for Daily "Done" completion feedback.
 */
@Composable
internal fun IncrioStatusBadge(
    label: String,
    done: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalIncrioColors.current
    val reducedMotion = IncrioMotion.rememberReducedMotion()

    AnimatedContent(
        targetState = Pair(label, done),
        transitionSpec = {
            val dur = IncrioMotion.durationMs(200, reducedMotion)
            (fadeIn(tween(dur)) + scaleIn(tween(dur), initialScale = 0.86f)) togetherWith
                (fadeOut(tween(dur / 2)) + scaleOut(tween(dur / 2), targetScale = 0.92f))
        },
        label = "statusBadge",
        modifier = modifier
    ) { (text, isDone) ->
        val bg = if (isDone) colors.statusDoneSurface else colors.surfaceSubtle
        val ink = if (isDone) colors.statusDone else colors.textSecondary
        Surface(color = bg, shape = CircleShape) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Layout.Space.xxs)
            ) {
                if (isDone) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_check),
                        contentDescription = null,
                        tint = ink,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelMedium,
                    color = ink
                )
            }
        }
    }
}

@Composable
internal fun IncrioErrorMessage(
    message: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalIncrioColors.current
    Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = colors.statusError,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun IncrioDialog(
    onDismissRequest: () -> Unit,
    title: String,
    confirmText: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    dismissText: String = "Cancel",
    destructiveConfirm: Boolean = false,
    confirmEnabled: Boolean = true,
    body: @Composable () -> Unit
) {
    val colors = LocalIncrioColors.current
    val reducedMotion = IncrioMotion.rememberReducedMotion()
    val alpha = remember(reducedMotion) { Animatable(if (reducedMotion) 1f else 0f) }
    val scale = remember(reducedMotion) { Animatable(if (reducedMotion) 1f else 0.94f) }

    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) {
            coroutineScope {
                launch { alpha.animateTo(1f, IncrioMotion.fadeSpec(false)) }
                launch { scale.animateTo(1f, IncrioMotion.counterPopSpec(false)) }
            }
        }
    }

    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .graphicsLayer {
                    this.alpha = alpha.value
                    scaleX = scale.value
                    scaleY = scale.value
                },
            color = colors.surfaceCard,
            shape = RoundedCornerShape(Layout.Radius.sheet),
            border = BorderStroke(Layout.Stroke.hairline, colors.borderHairline)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(Layout.Space.xl)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(Layout.Space.md))
                body()
                Spacer(modifier = Modifier.height(Layout.Space.lg))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Layout.Touch.gap, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(Layout.Touch.gap)
                ) {
                    IncrioTertiaryButton(
                        text = dismissText,
                        onClick = onDismissRequest
                    )
                    if (destructiveConfirm) {
                        IncrioDestructiveButton(
                            text = confirmText,
                            onClick = onConfirm,
                            enabled = confirmEnabled
                        )
                    } else {
                        IncrioPrimaryButton(
                            text = confirmText,
                            onClick = onConfirm,
                            enabled = confirmEnabled
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun IncrioConfirmDialog(
    onDismissRequest: () -> Unit,
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    dismissText: String = "Cancel",
    destructiveConfirm: Boolean = false
) {
    val colors = LocalIncrioColors.current
    IncrioDialog(
        onDismissRequest = onDismissRequest,
        title = title,
        confirmText = confirmText,
        onConfirm = onConfirm,
        dismissText = dismissText,
        destructiveConfirm = destructiveConfirm
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textSecondary
        )
    }
}

@Composable
internal fun IncrioSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    SnackbarHost(
        hostState = hostState,
        modifier = modifier
    ) { data ->
        IncrioSnackbar(data = data)
    }
}

@Composable
private fun IncrioSnackbar(
    data: SnackbarData,
    modifier: Modifier = Modifier
) {
    val colors = LocalIncrioColors.current
    val reducedMotion = IncrioMotion.rememberReducedMotion()
    val alpha = remember(data, reducedMotion) { Animatable(if (reducedMotion) 1f else 0f) }
    val offsetY = remember(data, reducedMotion) { Animatable(if (reducedMotion) 0f else 28f) }

    LaunchedEffect(data, reducedMotion) {
        if (!reducedMotion) {
            coroutineScope {
                launch { alpha.animateTo(1f, IncrioMotion.fadeSpec(false)) }
                launch { offsetY.animateTo(0f, IncrioMotion.entranceSpringSpec(false)) }
            }
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Layout.Space.lg, vertical = Layout.Space.sm)
            .graphicsLayer {
                this.alpha = alpha.value
                translationY = offsetY.value
            },
        color = colors.actionPrimary,
        shape = CircleShape
    ) {
        Row(
            modifier = Modifier.padding(start = Layout.Space.lg, end = Layout.Space.xs, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Layout.Space.xs)
        ) {
            Text(
                text = data.visuals.message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.actionOnPrimary,
                modifier = Modifier
                    .weight(1f)
                    .semantics { liveRegion = LiveRegionMode.Polite }
            )
            IncrioCircleIconButton(
                iconRes = R.drawable.ic_close,
                contentDescription = "Dismiss message",
                onClick = { data.dismiss() },
                primary = true,
                subtle = false
            )
        }
    }
}
