package com.incrio.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import kotlinx.coroutines.delay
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
import com.incrio.app.ui.components.IncrioBrandMark
import com.incrio.app.ui.components.IncrioBrandVariant
import com.incrio.app.ui.components.IncrioCard
import com.incrio.app.ui.components.IncrioCircleIconButton
import com.incrio.app.ui.components.IncrioDotMatrixCounter
import com.incrio.app.ui.components.IncrioPrimaryButton
import com.incrio.app.ui.components.IncrioSecondaryButton
import com.incrio.app.ui.components.IncrioStatusBadge
import com.incrio.app.ui.components.IncrioTertiaryButton
import com.incrio.app.ui.theme.IncrioMotion
import com.incrio.app.ui.theme.Layout
import com.incrio.app.ui.theme.LocalIncrioColors

@Composable
internal fun TrackersHomeScreen(
    activeWidgets: List<BoundWidgetRow>,
    hasLoadedWidgets: Boolean,
    todayLocalDate: String,
    onOpenTracker: (Int) -> Unit,
    onPinNewWidget: () -> Unit,
    onSync: () -> Unit,
    onOpenPinHelp: () -> Unit,
    onOpenAppearanceSettings: () -> Unit
) {
    val colors = LocalIncrioColors.current
    val fontScale = LocalDensity.current.fontScale

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        val gridSpec = remember(maxWidth, fontScale) {
            HomeLayoutPolicy.computeGridSpec(maxWidth, fontScale)
        }
        val bottomInsets = WindowInsets.navigationBars.union(WindowInsets.ime).asPaddingValues()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = gridSpec.containerMaxWidth)
                .padding(horizontal = gridSpec.horizontalMargin)
        ) {
            Spacer(modifier = Modifier.height(Layout.Space.xs))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IncrioBrandMark(
                    variant = IncrioBrandVariant.Lockup,
                    contentDescription = "Incrio"
                )

                Row(horizontalArrangement = Arrangement.spacedBy(Layout.Space.xxs)) {
                    IncrioCircleIconButton(
                        iconRes = R.drawable.ic_sync,
                        contentDescription = "Sync widgets",
                        onClick = onSync
                    )
                    IncrioCircleIconButton(
                        iconRes = R.drawable.ic_settings,
                        contentDescription = "Appearance settings",
                        onClick = onOpenAppearanceSettings
                    )
                    IncrioCircleIconButton(
                        iconRes = R.drawable.ic_add,
                        contentDescription = "Pin new widget",
                        onClick = onPinNewWidget,
                        primary = true
                    )
                }
            }

            when {
                !hasLoadedWidgets -> {
                    Spacer(modifier = Modifier.fillMaxSize())
                }

                activeWidgets.isEmpty() -> {
                    EmptyTrackersView(
                        onPinNewWidget = onPinNewWidget,
                        onOpenPinHelp = onOpenPinHelp,
                        bottomPadding = bottomInsets.calculateBottomPadding() + Layout.Space.xl
                    )
                }

                else -> {
                    Spacer(modifier = Modifier.height(Layout.Space.md))
                    Text(
                        text = "Trackers",
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(Layout.Space.md))

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(gridSpec.columns),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            bottom = bottomInsets.calculateBottomPadding() + Layout.Space.xl
                        ),
                        horizontalArrangement = Arrangement.spacedBy(gridSpec.gap),
                        verticalArrangement = Arrangement.spacedBy(gridSpec.gap)
                    ) {
                        itemsIndexed(activeWidgets, key = { _, it -> it.appWidgetId }) { index, row ->
                            val reducedMotion = IncrioMotion.rememberReducedMotion()
                            val reveal = remember(row.appWidgetId) { Animatable(if (reducedMotion) 1f else 0f) }
                            LaunchedEffect(row.appWidgetId, reducedMotion) {
                                if (!reducedMotion) {
                                    delay((index.coerceAtMost(6) * IncrioMotion.STAGGER_STEP_MS).toLong())
                                    reveal.animateTo(1f, IncrioMotion.entranceSpringSpec(false))
                                }
                            }
                            TrackerSummaryCard(
                                row = row,
                                todayLocalDate = todayLocalDate,
                                onClick = { onOpenTracker(row.appWidgetId) },
                                modifier = Modifier.graphicsLayer {
                                    alpha = reveal.value
                                    translationY = (1f - reveal.value) * 28f
                                }
                            )
                        }
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = Layout.Space.md),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(Layout.Space.sm)
                            ) {
                                Text(
                                    text = "Double-tap any home-screen widget to count.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textTertiary,
                                    textAlign = TextAlign.Center
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(Layout.Space.xs)) {
                                    IncrioSecondaryButton(
                                        text = "Pin widget",
                                        leadingIconRes = R.drawable.ic_widgets,
                                        onClick = onPinNewWidget
                                    )
                                    IncrioTertiaryButton(
                                        text = "How to pin",
                                        onClick = onOpenPinHelp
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

@Composable
private fun TrackerSummaryCard(
    row: BoundWidgetRow,
    todayLocalDate: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalIncrioColors.current
    val isDoneToday = row.mode == CountingMode.DAILY &&
        !DailyModePolicy.canIncrement(row.mode, row.lastIncrementLocalDate, todayLocalDate)

    IncrioCard(
        modifier = modifier.fillMaxWidth(),
        padding = Layout.Space.lg,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.trackerName,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (row.mode == CountingMode.DAILY) "Daily" else "Frequency",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }

            if (isDoneToday) {
                IncrioStatusBadge(label = "Done", done = true)
            } else {
                Icon(
                    painter = painterResource(id = R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = colors.textTertiary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(Layout.Space.md))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                IncrioDotMatrixCounter(
                    count = row.count,
                    dotColor = colors.textPrimary,
                    maxHeight = 40.dp,
                    minPitch = 3.dp,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = if (row.mode == CountingMode.DAILY) "days" else "times",
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                color = colors.textTertiary
            )
        }
    }
}

@Composable
private fun EmptyTrackersView(
    onPinNewWidget: () -> Unit,
    onOpenPinHelp: () -> Unit,
    bottomPadding: androidx.compose.ui.unit.Dp
) {
    val colors = LocalIncrioColors.current
    val reducedMotion = IncrioMotion.rememberReducedMotion()
    val pulse = IncrioMotion.rememberAmbientPulse(reducedMotion)
    val glowAlpha = if (colors.surfaceCanvas.luminance() < 0.25f) {
        0.10f + pulse * 0.08f
    } else {
        0.06f + pulse * 0.05f
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 64.dp, bottom = bottomPadding),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(184.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(colors.brandGlow.copy(alpha = glowAlpha), Color.Transparent)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.size(136.dp),
                color = colors.widgetSurface,
                shape = RoundedCornerShape(30.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        IncrioDotMatrixCounter(
                            count = 0,
                            dotColor = colors.widgetCount,
                            maxHeight = 36.dp,
                            minPitch = 3.dp,
                            contentAlignment = Alignment.Center
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(Layout.Space.xl))

        Text(
            text = "Quietly track what matters.",
            style = MaterialTheme.typography.headlineMedium,
            color = colors.textPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(Layout.Space.xs))

        Text(
            text = "Pin a widget to your home screen, then double-tap it to count habits or moments.",
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 300.dp)
        )

        Spacer(modifier = Modifier.height(Layout.Space.xl))

        IncrioPrimaryButton(
            text = "Pin first widget",
            leadingIconRes = R.drawable.ic_add,
            onClick = onPinNewWidget
        )

        Spacer(modifier = Modifier.height(Layout.Space.xs))

        IncrioTertiaryButton(
            text = "How to add a widget",
            onClick = onOpenPinHelp
        )
    }
}
