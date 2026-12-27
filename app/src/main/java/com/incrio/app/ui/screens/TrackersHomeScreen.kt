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
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.incrio.app.R
import com.incrio.app.data.local.BoundWidgetRow
import com.incrio.app.data.local.TrackerEntity
import com.incrio.app.domain.CountingMode
import com.incrio.app.domain.DailyModePolicy
import com.incrio.app.domain.TrackerValidation
import com.incrio.app.ui.components.IncrioBrandMark
import com.incrio.app.ui.components.IncrioBrandVariant
import com.incrio.app.ui.components.IncrioCard
import com.incrio.app.ui.components.IncrioCircleIconButton
import com.incrio.app.ui.components.IncrioDialog
import com.incrio.app.ui.components.IncrioDotMatrixCounter
import com.incrio.app.ui.components.IncrioErrorMessage
import com.incrio.app.ui.components.IncrioPrimaryButton
import com.incrio.app.ui.components.IncrioSecondaryButton
import com.incrio.app.ui.components.IncrioSegmentedControl
import com.incrio.app.ui.components.IncrioStatusBadge
import com.incrio.app.ui.components.IncrioTertiaryButton
import com.incrio.app.ui.components.IncrioTextField
import com.incrio.app.ui.theme.IncrioMotion
import com.incrio.app.ui.theme.Layout
import com.incrio.app.ui.theme.LocalIncrioColors

@Composable
internal fun TrackersHomeScreen(
    activeWidgets: List<BoundWidgetRow>,
    unpinnedTrackers: List<TrackerEntity>,
    hasLoadedWidgets: Boolean,
    todayLocalDate: String,
    onOpenTracker: (trackerId: Long, appWidgetId: Int?) -> Unit,
    onCreateTracker: suspend (String, CountingMode) -> String?,
    onPinNewWidget: () -> Unit,
    onSync: () -> Unit,
    onOpenPinHelp: () -> Unit,
    onOpenAppearanceSettings: () -> Unit
) {
    val colors = LocalIncrioColors.current
    val fontScale = LocalDensity.current.fontScale
    val reducedMotion = IncrioMotion.rememberReducedMotion()
    val scope = rememberCoroutineScope()
    val syncRotation = remember { Animatable(0f) }
    var showCreateDialog by remember { mutableStateOf(false) }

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
                        onClick = {
                            if (!reducedMotion) {
                                scope.launch {
                                    syncRotation.snapTo(0f)
                                    syncRotation.animateTo(
                                        targetValue = 360f,
                                        animationSpec = tween(520, easing = IncrioMotion.emphasizedDecel)
                                    )
                                }
                            }
                            onSync()
                        },
                        modifier = Modifier.graphicsLayer { rotationZ = syncRotation.value }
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

                activeWidgets.isEmpty() && unpinnedTrackers.isEmpty() -> {
                    EmptyTrackersView(
                        onPinNewWidget = onPinNewWidget,
                        onCreateTracker = { showCreateDialog = true },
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
                        itemsIndexed(activeWidgets, key = { _, it -> "w_${it.appWidgetId}" }) { index, row ->
                            val reducedMotion = IncrioMotion.rememberReducedMotion()
                            val reveal = remember(row.appWidgetId) { Animatable(if (reducedMotion) 1f else 0f) }
                            LaunchedEffect(row.appWidgetId, reducedMotion) {
                                if (!reducedMotion) {
                                    delay((index.coerceAtMost(6) * IncrioMotion.STAGGER_STEP_MS).toLong())
                                    reveal.animateTo(1f, IncrioMotion.entranceSpringSpec(false))
                                }
                            }
                            TrackerSummaryCard(
                                name = row.trackerName,
                                mode = row.mode,
                                count = row.count,
                                lastIncrementLocalDate = row.lastIncrementLocalDate,
                                todayLocalDate = todayLocalDate,
                                onClick = { onOpenTracker(row.trackerId, row.appWidgetId) },
                                modifier = Modifier.graphicsLayer {
                                    alpha = reveal.value
                                    translationY = (1f - reveal.value) * 28f
                                }
                            )
                        }

                        if (unpinnedTrackers.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Text(
                                    text = "UNPINNED",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textTertiary,
                                    modifier = Modifier.padding(
                                        start = Layout.Space.xs,
                                        top = if (activeWidgets.isNotEmpty()) Layout.Space.md else 0.dp
                                    )
                                )
                            }
                            itemsIndexed(unpinnedTrackers, key = { _, it -> "t_${it.id}" }) { index, tracker ->
                                val reducedMotion = IncrioMotion.rememberReducedMotion()
                                val reveal = remember(tracker.id) { Animatable(if (reducedMotion) 1f else 0f) }
                                LaunchedEffect(tracker.id, reducedMotion) {
                                    if (!reducedMotion) {
                                        delay((index.coerceAtMost(6) * IncrioMotion.STAGGER_STEP_MS).toLong())
                                        reveal.animateTo(1f, IncrioMotion.entranceSpringSpec(false))
                                    }
                                }
                                TrackerSummaryCard(
                                    name = tracker.name,
                                    mode = tracker.mode,
                                    count = tracker.count,
                                    lastIncrementLocalDate = tracker.lastIncrementLocalDate,
                                    todayLocalDate = todayLocalDate,
                                    onClick = { onOpenTracker(tracker.id, null) },
                                    modifier = Modifier.graphicsLayer {
                                        alpha = reveal.value
                                        translationY = (1f - reveal.value) * 28f
                                    }
                                )
                            }
                        }

                        item(span = { GridItemSpan(maxLineSpan) }) {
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
                                        text = "New tracker",
                                        leadingIconRes = R.drawable.ic_add,
                                        onClick = { showCreateDialog = true }
                                    )
                                    IncrioSecondaryButton(
                                        text = "Pin widget",
                                        leadingIconRes = R.drawable.ic_widgets,
                                        onClick = onPinNewWidget
                                    )
                                }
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

    if (showCreateDialog) {
        CreateTrackerDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = onCreateTracker,
            onCreated = { showCreateDialog = false }
        )
    }
}

@Composable
private fun TrackerSummaryCard(
    name: String,
    mode: CountingMode,
    count: Int,
    lastIncrementLocalDate: String?,
    todayLocalDate: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalIncrioColors.current
    val isDoneToday = mode == CountingMode.DAILY &&
        !DailyModePolicy.canIncrement(mode, lastIncrementLocalDate, todayLocalDate)
    val a11yDescription = buildString {
        append(name)
        append(", ")
        append(if (mode == CountingMode.DAILY) "Daily" else "Frequency")
        append(", count ")
        append(count)
        if (isDoneToday) append(", done today")
    }

    IncrioCard(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { contentDescription = a11yDescription },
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
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (mode == CountingMode.DAILY) "Daily" else "Frequency",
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
                    count = count,
                    dotColor = colors.textPrimary,
                    maxHeight = 40.dp,
                    minPitch = 3.dp,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = if (mode == CountingMode.DAILY) "days" else "times",
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                color = colors.textTertiary
            )
        }
    }
}

@Composable
private fun EmptyTrackersView(
    onPinNewWidget: () -> Unit,
    onCreateTracker: () -> Unit,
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

        IncrioSecondaryButton(
            text = "Create tracker",
            onClick = onCreateTracker
        )

        Spacer(modifier = Modifier.height(Layout.Space.xxs))

        IncrioTertiaryButton(
            text = "How to add a widget",
            onClick = onOpenPinHelp
        )
    }
}

@Composable
private fun CreateTrackerDialog(
    onDismiss: () -> Unit,
    onCreate: suspend (String, CountingMode) -> String?,
    onCreated: () -> Unit
) {
    val colors = LocalIncrioColors.current
    val scope = rememberCoroutineScope()
    val nameFocusRequester = remember { FocusRequester() }
    var draftName by remember { mutableStateOf("") }
    var draftMode by remember { mutableStateOf(CountingMode.FREQUENCY) }
    var nameError by remember { mutableStateOf<String?>(null) }
    var saveError by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    IncrioDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = "New tracker",
        confirmText = if (saveError != null) "Try again" else "Create",
        confirmEnabled = !saving,
        onConfirm = {
            val validationError = TrackerValidation.validateName(draftName)
            if (validationError != null) {
                nameError = validationError
                nameFocusRequester.requestFocus()
                return@IncrioDialog
            }
            saveError = null
            saving = true
            scope.launch {
                val err = onCreate(draftName.trim(), draftMode)
                saving = false
                if (err != null) saveError = err else onCreated()
            }
        }
    ) {
        IncrioTextField(
            value = draftName,
            onValueChange = {
                draftName = it.take(TrackerValidation.MAX_NAME_LENGTH)
                nameError = null
                saveError = null
            },
            label = "Name",
            supportingText = nameError ?: "Up to ${TrackerValidation.MAX_NAME_LENGTH} characters.",
            isError = nameError != null,
            enabled = !saving,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            fieldModifier = Modifier.focusRequester(nameFocusRequester)
        )

        Spacer(modifier = Modifier.height(Layout.Space.md))

        Text(
            text = "MODE",
            style = MaterialTheme.typography.labelMedium,
            color = colors.textSecondary
        )
        Spacer(modifier = Modifier.height(Layout.Space.xs))
        IncrioSegmentedControl(
            options = listOf(
                CountingMode.DAILY to "Daily",
                CountingMode.FREQUENCY to "Frequency"
            ),
            selected = draftMode,
            onSelect = {
                draftMode = it
                saveError = null
            },
            enabled = !saving
        )

        saveError?.let { error ->
            Spacer(modifier = Modifier.height(Layout.Space.sm))
            IncrioErrorMessage(message = error)
        }
    }
}
