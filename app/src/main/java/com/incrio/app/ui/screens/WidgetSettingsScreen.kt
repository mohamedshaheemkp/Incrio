package com.incrio.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.incrio.app.R
import com.incrio.app.data.local.BoundWidgetRow
import com.incrio.app.domain.CountingMode
import com.incrio.app.domain.DailyModePolicy
import com.incrio.app.ui.components.IncrioCircleIconButton
import com.incrio.app.ui.components.IncrioDotMatrixCounter
import com.incrio.app.ui.components.IncrioGroupDivider
import com.incrio.app.ui.components.IncrioGroupedCard
import com.incrio.app.ui.components.IncrioNavRow
import com.incrio.app.ui.components.IncrioSegmentedControl
import com.incrio.app.ui.components.IncrioSwitchRow
import com.incrio.app.ui.components.WidgetThemeSwatchRow
import com.incrio.app.ui.theme.IncrioMotion
import com.incrio.app.ui.theme.Layout
import com.incrio.app.ui.theme.LocalIncrioColors
import com.incrio.app.widget.WidgetThemePresets

private enum class PreviewBucket(val shortLabel: String, val widthDp: Int, val heightDp: Int) {
    Small("Small", 96, 96),
    Medium("Medium", 190, 96),
    Large("Large", 190, 190)
}

@Composable
internal fun WidgetSettingsScreen(
    row: BoundWidgetRow,
    contrast: Boolean,
    todayLocalDate: String,
    onBack: () -> Unit,
    onSelectTheme: (String) -> Unit,
    onToggleLabel: () -> Unit,
    onOpenPinHelp: () -> Unit
) {
    val colors = LocalIncrioColors.current
    var previewBucket by remember { mutableStateOf(PreviewBucket.Large) }
    val bottomInsets = WindowInsets.navigationBars.union(WindowInsets.ime).asPaddingValues()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = Layout.Size.readingMax)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Layout.Grid.compactMargin)
                .padding(bottom = bottomInsets.calculateBottomPadding() + Layout.Space.xl)
        ) {
            Spacer(modifier = Modifier.height(Layout.Space.xs))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Layout.Space.xs)
            ) {
                IncrioCircleIconButton(
                    iconRes = R.drawable.ic_arrow_back,
                    contentDescription = "Back",
                    onClick = onBack
                )
                Text(
                    text = "Widget",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
            }

            Spacer(modifier = Modifier.height(Layout.Space.md))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = colors.surfaceSubtle,
                shape = RoundedCornerShape(Layout.Radius.sheet)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .padding(Layout.Space.xl),
                    contentAlignment = Alignment.Center
                ) {
                    WidgetTilePreview(
                        row = row,
                        contrast = contrast,
                        bucket = previewBucket,
                        isDoneToday = row.mode == CountingMode.DAILY &&
                            !DailyModePolicy.canIncrement(row.mode, row.lastIncrementLocalDate, todayLocalDate)
                    )
                }
            }

            Spacer(modifier = Modifier.height(Layout.Space.lg))

            Text(
                text = "COLOR PRESET",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textTertiary,
                modifier = Modifier.padding(start = Layout.Space.xs)
            )
            Spacer(modifier = Modifier.height(Layout.Space.xs))
            WidgetThemeSwatchRow(
                selectedThemeId = row.themeId,
                contrast = contrast,
                onSelectTheme = onSelectTheme
            )

            Spacer(modifier = Modifier.height(Layout.Space.lg))

            Text(
                text = "PREVIEW SIZE",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textTertiary,
                modifier = Modifier.padding(start = Layout.Space.xs)
            )
            Spacer(modifier = Modifier.height(Layout.Space.xs))
            IncrioSegmentedControl(
                options = PreviewBucket.entries.map { it to it.shortLabel },
                selected = previewBucket,
                onSelect = { previewBucket = it }
            )

            Spacer(modifier = Modifier.height(Layout.Space.lg))

            IncrioGroupedCard(modifier = Modifier.fillMaxWidth()) {
                IncrioSwitchRow(
                    label = "Show label",
                    supportingText = if (previewBucket == PreviewBucket.Small) {
                        "Compact 1×1 hides the label to preserve legibility."
                    } else {
                        "Uses your tracker name on the widget."
                    },
                    checked = row.showLabel,
                    onCheckedChange = { checked ->
                        if (checked != row.showLabel) onToggleLabel()
                    }
                )
                IncrioGroupDivider()
                IncrioNavRow(
                    label = "How to add another widget",
                    iconRes = R.drawable.ic_widgets,
                    onClick = onOpenPinHelp
                )
            }

            Spacer(modifier = Modifier.height(Layout.Space.md))

            Text(
                text = "Long-press a placed widget on your home screen anytime to resize it.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Layout.Space.md)
            )
        }
    }
}

@Composable
private fun WidgetTilePreview(
    row: BoundWidgetRow,
    contrast: Boolean,
    bucket: PreviewBucket,
    isDoneToday: Boolean
) {
    val presetPalette = WidgetThemePresets.resolve(row.themeId, contrast)
    val reducedMotion = IncrioMotion.rememberReducedMotion()
    val targetPadding = if (bucket == PreviewBucket.Large) Layout.Widget.squarePadding else Layout.Widget.compactPadding
    val showName = row.showLabel && bucket != PreviewBucket.Small
    val showStatus = bucket == PreviewBucket.Large && row.showLabel

    val previewWidth by animateDpAsState(
        targetValue = bucket.widthDp.dp,
        animationSpec = IncrioMotion.sizeDpSpec(reducedMotion),
        label = "previewWidth"
    )
    val previewHeight by animateDpAsState(
        targetValue = bucket.heightDp.dp,
        animationSpec = IncrioMotion.sizeDpSpec(reducedMotion),
        label = "previewHeight"
    )
    val previewPadding by animateDpAsState(
        targetValue = targetPadding,
        animationSpec = IncrioMotion.sizeDpSpec(reducedMotion),
        label = "previewPadding"
    )
    val surfaceColor by animateColorAsState(
        targetValue = presetPalette.surface,
        animationSpec = IncrioMotion.colorSpec(reducedMotion),
        label = "previewSurface"
    )
    val borderColor by animateColorAsState(
        targetValue = presetPalette.border,
        animationSpec = IncrioMotion.colorSpec(reducedMotion),
        label = "previewBorder"
    )
    val countColor by animateColorAsState(
        targetValue = presetPalette.count,
        animationSpec = IncrioMotion.colorSpec(reducedMotion),
        label = "previewCount"
    )
    val labelColor by animateColorAsState(
        targetValue = presetPalette.label,
        animationSpec = IncrioMotion.colorSpec(reducedMotion),
        label = "previewLabel"
    )
    val doneColor by animateColorAsState(
        targetValue = presetPalette.doneAccent,
        animationSpec = IncrioMotion.colorSpec(reducedMotion),
        label = "previewDone"
    )
    val counterHeight by animateDpAsState(
        targetValue = if (bucket == PreviewBucket.Large) 52.dp else 36.dp,
        animationSpec = IncrioMotion.sizeDpSpec(reducedMotion),
        label = "previewCounterHeight"
    )
    val visDur = IncrioMotion.durationMs(180, reducedMotion)

    Surface(
        modifier = Modifier.size(width = previewWidth, height = previewHeight),
        color = surfaceColor,
        shape = RoundedCornerShape(Layout.Widget.fallbackRadius),
        border = BorderStroke(Layout.Stroke.hairline, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(previewPadding),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedVisibility(
                visible = showName,
                enter = fadeIn(tween(visDur)) + expandVertically(tween(visDur)),
                exit = fadeOut(tween(visDur / 2)) + shrinkVertically(tween(visDur))
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = row.trackerName.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = labelColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(Layout.Widget.labelGap))
                }
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                IncrioDotMatrixCounter(
                    count = row.count,
                    dotColor = countColor,
                    maxHeight = counterHeight,
                    minPitch = 3.dp,
                    isDoneAccent = isDoneToday,
                    contentAlignment = Alignment.Center
                )
            }

            AnimatedVisibility(
                visible = showStatus,
                enter = fadeIn(tween(visDur)) + expandVertically(tween(visDur)),
                exit = fadeOut(tween(visDur / 2)) + shrinkVertically(tween(visDur))
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(modifier = Modifier.height(Layout.Widget.labelGap))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (isDoneToday) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_check),
                                contentDescription = null,
                                tint = doneColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(Layout.Space.xxs))
                        }
                        Text(
                            text = when {
                                isDoneToday -> "DONE TODAY"
                                row.mode == CountingMode.DAILY -> "DAILY"
                                else -> "FREQUENCY"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isDoneToday) doneColor else labelColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
