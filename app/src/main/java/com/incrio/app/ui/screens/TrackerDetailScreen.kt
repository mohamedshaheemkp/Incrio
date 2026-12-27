package com.incrio.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.incrio.app.R
import com.incrio.app.data.local.ActivityEventEntity
import com.incrio.app.data.local.BoundWidgetRow
import com.incrio.app.domain.CountingMode
import com.incrio.app.domain.DailyModePolicy
import com.incrio.app.domain.EventType
import com.incrio.app.ui.components.IncrioCard
import com.incrio.app.ui.components.IncrioCircleIconButton
import com.incrio.app.ui.components.IncrioConfirmDialog
import com.incrio.app.ui.components.IncrioDialog
import com.incrio.app.ui.components.IncrioDotMatrixCounter
import com.incrio.app.ui.components.IncrioErrorMessage
import com.incrio.app.ui.components.IncrioGroupDivider
import com.incrio.app.ui.components.IncrioGroupedCard
import com.incrio.app.ui.components.IncrioInfoRow
import com.incrio.app.ui.components.IncrioNavRow
import com.incrio.app.ui.components.IncrioPrimaryButton
import com.incrio.app.ui.components.IncrioSecondaryButton
import com.incrio.app.ui.components.IncrioSegmentedControl
import com.incrio.app.ui.components.IncrioStatusBadge
import com.incrio.app.ui.components.IncrioTextField
import com.incrio.app.ui.theme.IncrioMotion
import com.incrio.app.ui.theme.Layout
import com.incrio.app.ui.theme.LocalIncrioColors
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@Composable
internal fun TrackerDetailScreen(
    row: BoundWidgetRow,
    recentEvents: List<ActivityEventEntity>,
    todayLocalDate: String,
    onBack: () -> Unit,
    onIncrement: () -> Unit,
    onUndo: () -> Unit,
    onReset: () -> Unit,
    onChangeMode: (CountingMode) -> Unit,
    onSaveEdit: suspend (String, CountingMode) -> String?,
    onOpenWidgetSettings: () -> Unit
) {
    val colors = LocalIncrioColors.current
    val bottomInsets = WindowInsets.navigationBars.union(WindowInsets.ime).asPaddingValues()
    val isDoneToday = row.mode == CountingMode.DAILY &&
        !DailyModePolicy.canIncrement(row.mode, row.lastIncrementLocalDate, todayLocalDate)
    val canIncrement = !isDoneToday
    val canReset = row.count > 0 || row.lastIncrementLocalDate != null

    var menuExpanded by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IncrioCircleIconButton(
                    iconRes = R.drawable.ic_arrow_back,
                    contentDescription = "Back",
                    onClick = onBack
                )
                Text(
                    text = row.trackerName,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = Layout.Space.sm)
                )
                Box {
                    IncrioCircleIconButton(
                        iconRes = R.drawable.ic_more_vert,
                        contentDescription = "More actions for ${row.trackerName}",
                        onClick = { menuExpanded = true }
                    )
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = colors.surfaceCard
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit tracker", color = colors.textPrimary) },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_edit),
                                    contentDescription = null,
                                    tint = colors.textSecondary
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                showEditDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "Reset count",
                                    color = if (canReset) colors.statusError else colors.actionOnDisabled
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_restart_alt),
                                    contentDescription = null,
                                    tint = if (canReset) colors.statusError else colors.actionOnDisabled
                                )
                            },
                            enabled = canReset,
                            onClick = {
                                menuExpanded = false
                                showResetDialog = true
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(Layout.Space.md))

            val reducedMotion = IncrioMotion.rememberReducedMotion()
            val pulse = IncrioMotion.rememberAmbientPulse(reducedMotion)
            val tapFlash = remember { Animatable(0f) }
            val isDark = colors.surfaceCanvas.luminance() < 0.25f

            LaunchedEffect(row.count) {
                if (!reducedMotion && row.count > 0) {
                    tapFlash.snapTo(1f)
                    tapFlash.animateTo(0f, tween(520, easing = IncrioMotion.emphasizedDecel))
                }
            }

            val haloAlpha = (if (isDark) 0.08f + pulse * 0.05f else 0.04f + pulse * 0.03f) + tapFlash.value * 0.14f

            IncrioCard(
                modifier = Modifier.fillMaxWidth(),
                padding = Layout.Space.xl,
                cornerRadius = Layout.Radius.sheet
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    IncrioStatusBadge(
                        label = when {
                            isDoneToday -> "Done today"
                            row.mode == CountingMode.DAILY -> "Daily · Ready"
                            else -> "Frequency"
                        },
                        done = isDoneToday
                    )

                    Spacer(modifier = Modifier.height(Layout.Space.md))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(Layout.Radius.card))
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        colors.brandGlow.copy(alpha = haloAlpha),
                                        Color.Transparent
                                    )
                                )
                            )
                            .padding(vertical = Layout.Space.md),
                        contentAlignment = Alignment.Center
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            IncrioDotMatrixCounter(
                                count = row.count,
                                dotColor = colors.textPrimary,
                                maxHeight = 76.dp,
                                minPitch = 4.dp,
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(Layout.Space.xs))

                    Text(
                        text = if (row.mode == CountingMode.DAILY) "DAYS COMPLETED" else "TIMES LOGGED",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = colors.textTertiary
                    )

                    Spacer(modifier = Modifier.height(Layout.Space.lg))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Layout.Space.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IncrioPrimaryButton(
                            text = if (isDoneToday) "Done" else "Add count",
                            leadingIconRes = if (isDoneToday) R.drawable.ic_check else R.drawable.ic_add,
                            enabled = canIncrement,
                            onClick = onIncrement
                        )
                        IncrioSecondaryButton(
                            text = "Undo",
                            leadingIconRes = R.drawable.ic_undo,
                            enabled = row.count > 0,
                            onClick = onUndo
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(Layout.Space.md))

            IncrioSegmentedControl(
                options = listOf(
                    CountingMode.DAILY to "Daily",
                    CountingMode.FREQUENCY to "Frequency"
                ),
                selected = row.mode,
                onSelect = onChangeMode
            )

            Spacer(modifier = Modifier.height(Layout.Space.md))

            IncrioGroupedCard(modifier = Modifier.fillMaxWidth()) {
                IncrioNavRow(
                    label = "Widget appearance",
                    value = if (row.showLabel) "Label on" else "Label off",
                    iconRes = R.drawable.ic_widgets,
                    onClick = onOpenWidgetSettings
                )
                IncrioGroupDivider(startInset = 52.dp)
                IncrioNavRow(
                    label = "Rename & mode",
                    iconRes = R.drawable.ic_edit,
                    onClick = { showEditDialog = true }
                )
            }

            Spacer(modifier = Modifier.height(Layout.Space.xl))

            Text(
                text = "RECENT",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textTertiary,
                modifier = Modifier.padding(start = Layout.Space.xs)
            )

            Spacer(modifier = Modifier.height(Layout.Space.xs))

            IncrioGroupedCard(modifier = Modifier.fillMaxWidth()) {
                if (recentEvents.isEmpty()) {
                    IncrioInfoRow(label = "No activity yet", value = "—")
                } else {
                    recentEvents.take(10).forEachIndexed { index, event ->
                        val deltaLabel = when (event.type) {
                            EventType.INCREMENT -> "+1"
                            EventType.UNDO -> "${event.delta}"
                            EventType.RESET -> "Reset"
                            EventType.MANUAL_EDIT -> "→ ${event.valueAfter}"
                        }
                        IncrioInfoRow(
                            label = formatEventTime(event.occurredAtEpochMs),
                            value = deltaLabel
                        )
                        if (index < recentEvents.take(10).lastIndex) {
                            IncrioGroupDivider()
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        EditTrackerDialog(
            row = row,
            onDismiss = { showEditDialog = false },
            onSave = onSaveEdit,
            onSaved = { showEditDialog = false }
        )
    }

    if (showResetDialog) {
        IncrioConfirmDialog(
            onDismissRequest = { showResetDialog = false },
            title = "Reset ${row.trackerName}?",
            message = "The count returns to zero. Your tracker stays on your home screen.",
            confirmText = "Reset",
            destructiveConfirm = true,
            onConfirm = {
                showResetDialog = false
                onReset()
            }
        )
    }
}

private fun formatEventTime(epochMs: Long): String {
    return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
        .format(Date(epochMs))
}

@Composable
private fun EditTrackerDialog(
    row: BoundWidgetRow,
    onDismiss: () -> Unit,
    onSave: suspend (String, CountingMode) -> String?,
    onSaved: () -> Unit
) {
    val colors = LocalIncrioColors.current
    val scope = rememberCoroutineScope()
    val nameFocusRequester = remember { FocusRequester() }
    var draftName by remember(row.trackerId) { mutableStateOf(row.trackerName.take(16)) }
    var draftMode by remember(row.trackerId) { mutableStateOf(row.mode) }
    var nameError by remember(row.trackerId) { mutableStateOf<String?>(null) }
    var saveError by remember(row.trackerId) { mutableStateOf<String?>(null) }
    var saving by remember(row.trackerId) { mutableStateOf(false) }

    IncrioDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = "Edit tracker",
        confirmText = if (saveError != null) "Try again" else "Save",
        confirmEnabled = !saving,
        onConfirm = {
            val trimmed = draftName.trim()
            if (trimmed.isEmpty()) {
                nameError = "Enter a tracker name."
                nameFocusRequester.requestFocus()
                return@IncrioDialog
            }
            if (trimmed.length > 16) {
                nameError = "Use up to 16 characters."
                nameFocusRequester.requestFocus()
                return@IncrioDialog
            }
            saveError = null
            saving = true
            scope.launch {
                val err = onSave(trimmed, draftMode)
                saving = false
                if (err != null) saveError = err else onSaved()
            }
        }
    ) {
        IncrioTextField(
            value = draftName,
            onValueChange = {
                draftName = it.take(16)
                nameError = null
                saveError = null
            },
            label = "Name",
            supportingText = nameError ?: "Up to 16 characters. Also used as the widget label.",
            isError = nameError != null,
            enabled = !saving,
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
        Spacer(modifier = Modifier.height(Layout.Space.xxs))
        Text(
            text = if (draftMode == CountingMode.DAILY) {
                "Counts once per calendar day."
            } else {
                "Counts every time you tap."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary
        )

        saveError?.let { error ->
            Spacer(modifier = Modifier.height(Layout.Space.sm))
            IncrioErrorMessage(message = error)
        }
    }
}
