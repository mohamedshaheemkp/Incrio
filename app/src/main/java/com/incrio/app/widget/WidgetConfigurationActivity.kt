package com.incrio.app.widget

import android.app.Activity
import android.app.UiModeManager
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetManager
import com.incrio.app.R
import com.incrio.app.data.TrackerRepository
import com.incrio.app.data.local.TrackerEntity
import com.incrio.app.data.prefs.AppPreferencesStore
import com.incrio.app.domain.CountingMode
import com.incrio.app.domain.DailyModePolicy
import com.incrio.app.domain.TrackerRules
import com.incrio.app.domain.TrackerValidation
import com.incrio.app.ui.components.IncrioCircleIconButton
import com.incrio.app.ui.components.IncrioDotMatrixCounter
import com.incrio.app.ui.components.IncrioGroupDivider
import com.incrio.app.ui.components.IncrioGroupedCard
import com.incrio.app.ui.components.IncrioPrimaryButton
import com.incrio.app.ui.components.IncrioSegmentedControl
import com.incrio.app.ui.components.IncrioSwitchRow
import com.incrio.app.ui.components.IncrioTextField
import com.incrio.app.ui.components.WidgetThemeSwatchRow
import com.incrio.app.ui.theme.AppearancePolicy
import com.incrio.app.ui.theme.IncrioMotion
import com.incrio.app.ui.theme.IncrioTheme
import com.incrio.app.ui.theme.Layout
import com.incrio.app.ui.theme.LocalIncrioColors
import com.incrio.app.ui.theme.isSystemIncreasedContrast
import com.incrio.app.ui.theme.palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

private enum class SourceOption(val label: String) {
    New("New tracker"),
    Existing("Existing")
}

/**
 * APPWIDGET_CONFIGURE activity for placing or reconfiguring an Incrio widget.
 * Defaults immediately to RESULT_CANCELED so backing out creates zero orphan Room rows.
 */
class WidgetConfigurationActivity : ComponentActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        val cancelResult = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        setResult(Activity.RESULT_CANCELED, cancelResult)

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            super.onCreate(savedInstanceState)
            finish()
            return
        }

        val repository = TrackerRepository.getInstance(applicationContext)
        val prefsStore = AppPreferencesStore.getInstance(applicationContext)
        val initialPrefs = runBlocking(Dispatchers.IO) { prefsStore.currentPreferences() }
        val systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val systemContrast = if (Build.VERSION.SDK_INT >= 34) {
            (getSystemService(UiModeManager::class.java)?.contrast ?: 0f) > 0f
        } else {
            false
        }
        val initialAppearance = AppearancePolicy.resolve(
            themePreference = initialPrefs.themePreference,
            contrastPreference = initialPrefs.contrastPreference,
            systemDark = systemDark,
            systemContrast = systemContrast
        )
        val barStyle = if (initialAppearance.dark) {
            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        } else {
            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
        window.setBackgroundDrawable(
            ColorDrawable(palette(initialAppearance.dark, initialAppearance.contrast).surfaceCanvas.toArgb())
        )

        super.onCreate(savedInstanceState)

        setContent {
            val prefs by prefsStore.preferences.collectAsState(initial = initialPrefs)
            val currentSystemDark = isSystemInDarkTheme()
            val currentSystemContrast = isSystemIncreasedContrast()
            val resolvedAppearance = AppearancePolicy.resolve(
                themePreference = prefs.themePreference,
                contrastPreference = prefs.contrastPreference,
                systemDark = currentSystemDark,
                systemContrast = currentSystemContrast
            )

            IncrioTheme(
                themePreference = prefs.themePreference,
                contrastPreference = prefs.contrastPreference,
                systemDark = currentSystemDark,
                systemContrast = currentSystemContrast
            ) {
                WidgetConfigScreen(
                    appWidgetId = appWidgetId,
                    repository = repository,
                    contrast = resolvedAppearance.contrast,
                    onCancel = { finish() },
                    onConfirmed = {
                        val okResult = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                        setResult(Activity.RESULT_OK, okResult)
                        finish()
                    }
                )
            }
        }
    }
}

@Composable
private fun WidgetConfigScreen(
    appWidgetId: Int,
    repository: TrackerRepository,
    contrast: Boolean,
    onCancel: () -> Unit,
    onConfirmed: () -> Unit
) {
    val colors = LocalIncrioColors.current
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    val existingTrackers by repository.allTrackers.collectAsState(initial = emptyList())
    val todayLocalDate = remember { DailyModePolicy.localDateString(System.currentTimeMillis()) }

    var loadedExisting by remember { mutableStateOf(false) }
    var isReconfiguring by remember { mutableStateOf(false) }
    var sourceOption by remember { mutableStateOf(SourceOption.New) }
    var selectedTrackerId by remember { mutableStateOf<Long?>(null) }
    var newName by remember { mutableStateOf("") }
    var newMode by remember { mutableStateOf(CountingMode.FREQUENCY) }
    var selectedThemeId by remember { mutableStateOf(WidgetThemePresets.OBSIDIAN_ID) }
    var showLabel by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    val reducedMotion = IncrioMotion.rememberReducedMotion()
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(appWidgetId) {
        repository.ensureReady()
        val existingBinding = repository.getBoundWidgetOrNull(appWidgetId)
        if (existingBinding != null) {
            isReconfiguring = true
            sourceOption = SourceOption.Existing
            selectedTrackerId = existingBinding.trackerId
            selectedThemeId = WidgetThemePresets.normalizeId(existingBinding.themeId)
            showLabel = existingBinding.showLabel
        }
        loadedExisting = true
    }

    LaunchedEffect(existingTrackers, sourceOption, selectedTrackerId) {
        if (sourceOption == SourceOption.Existing && selectedTrackerId == null && existingTrackers.isNotEmpty()) {
            selectedTrackerId = existingTrackers.first().id
        }
    }

    val activeExisting: TrackerEntity? = if (sourceOption == SourceOption.Existing) {
        existingTrackers.firstOrNull { it.id == selectedTrackerId } ?: existingTrackers.firstOrNull()
    } else {
        null
    }

    val previewName = when {
        activeExisting != null -> activeExisting.name
        newName.trim().isNotEmpty() -> newName.trim()
        else -> TrackerRules.DEFAULT_TRACKER_NAME
    }
    val previewMode = activeExisting?.mode ?: newMode
    val previewCount = activeExisting?.count ?: 0
    val previewDoneToday = activeExisting != null &&
        activeExisting.mode == CountingMode.DAILY &&
        !DailyModePolicy.canIncrement(activeExisting.mode, activeExisting.lastIncrementLocalDate, todayLocalDate)
    val previewPalette = WidgetThemePresets.resolve(selectedThemeId, contrast)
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
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isReconfiguring) "Edit widget" else "Add widget",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
                IncrioCircleIconButton(
                    iconRes = R.drawable.ic_close,
                    contentDescription = "Cancel",
                    enabled = !isSaving,
                    onClick = onCancel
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
                        .height(228.dp)
                        .padding(Layout.Space.lg),
                    contentAlignment = Alignment.Center
                ) {
                    val animSurface by animateColorAsState(previewPalette.surface, IncrioMotion.colorSpec(reducedMotion), label = "cfgSurface")
                    val animBorder by animateColorAsState(previewPalette.border, IncrioMotion.colorSpec(reducedMotion), label = "cfgBorder")
                    val animCount by animateColorAsState(previewPalette.count, IncrioMotion.colorSpec(reducedMotion), label = "cfgCount")
                    val animLabel by animateColorAsState(previewPalette.label, IncrioMotion.colorSpec(reducedMotion), label = "cfgLabel")
                    val animDone by animateColorAsState(previewPalette.doneAccent, IncrioMotion.colorSpec(reducedMotion), label = "cfgDone")
                    val visDur = IncrioMotion.durationMs(180, reducedMotion)

                    Surface(
                        modifier = Modifier.size(width = 180.dp, height = 180.dp),
                        color = animSurface,
                        shape = RoundedCornerShape(Layout.Widget.fallbackRadius),
                        border = BorderStroke(Layout.Stroke.hairline, animBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(Layout.Widget.squarePadding),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AnimatedVisibility(
                                visible = showLabel,
                                enter = fadeIn(tween(visDur)) + expandVertically(tween(visDur)),
                                exit = fadeOut(tween(visDur / 2)) + shrinkVertically(tween(visDur))
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = previewName.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = animLabel,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(Layout.Widget.labelGap))
                                }
                            }
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                IncrioDotMatrixCounter(
                                    count = previewCount,
                                    dotColor = animCount,
                                    maxHeight = 48.dp,
                                    minPitch = 3.dp,
                                    isDoneAccent = previewDoneToday,
                                    contentAlignment = Alignment.Center
                                )
                            }
                            AnimatedVisibility(
                                visible = showLabel,
                                enter = fadeIn(tween(visDur)) + expandVertically(tween(visDur)),
                                exit = fadeOut(tween(visDur / 2)) + shrinkVertically(tween(visDur))
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Spacer(modifier = Modifier.height(Layout.Widget.labelGap))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        if (previewDoneToday) {
                                            Icon(
                                                painter = painterResource(id = R.drawable.ic_check),
                                                contentDescription = null,
                                                tint = animDone,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(Layout.Space.xxs))
                                        }
                                        Text(
                                            text = when {
                                                previewDoneToday -> "DONE TODAY"
                                                previewMode == CountingMode.DAILY -> "DAILY"
                                                else -> "FREQUENCY"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (previewDoneToday) animDone else animLabel,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(Layout.Space.lg))

            if (existingTrackers.isNotEmpty()) {
                Text(
                    text = "TRACKER",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textTertiary,
                    modifier = Modifier.padding(start = Layout.Space.xs)
                )
                Spacer(modifier = Modifier.height(Layout.Space.xs))
                IncrioSegmentedControl(
                    options = SourceOption.entries.map { it to it.label },
                    selected = sourceOption,
                    enabled = !isSaving,
                    onSelect = { sourceOption = it }
                )
                Spacer(modifier = Modifier.height(Layout.Space.md))
            }

            if (sourceOption == SourceOption.Existing && existingTrackers.isNotEmpty()) {
                IncrioGroupedCard(modifier = Modifier.fillMaxWidth()) {
                    existingTrackers.forEachIndexed { index, tracker ->
                        val isSelected = tracker.id == activeExisting?.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = Layout.Size.fieldMin)
                                .clickable(enabled = !isSaving, role = Role.RadioButton) {
                                    if (!isSelected) {
                                        IncrioMotion.performTick(haptic)
                                        selectedTrackerId = tracker.id
                                    }
                                }
                                .padding(horizontal = Layout.Space.lg, vertical = Layout.Space.sm),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tracker.name,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${if (tracker.mode == CountingMode.DAILY) "Daily" else "Frequency"} · ${tracker.count}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_check),
                                    contentDescription = "Selected",
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(Layout.Icon.small)
                                )
                            }
                        }
                        if (index < existingTrackers.lastIndex) {
                            IncrioGroupDivider()
                        }
                    }
                }
            } else {
                IncrioGroupedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(Layout.Space.lg)) {
                        IncrioTextField(
                            value = newName,
                            onValueChange = { newName = it.take(TrackerValidation.MAX_NAME_LENGTH) },
                            label = "Name",
                            enabled = !isSaving,
                            supportingText = "Up to ${TrackerValidation.MAX_NAME_LENGTH} characters. Defaults to ${TrackerRules.DEFAULT_TRACKER_NAME}.",
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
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
                            selected = newMode,
                            enabled = !isSaving,
                            onSelect = { newMode = it }
                        )
                    }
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
                selectedThemeId = selectedThemeId,
                contrast = contrast,
                onSelectTheme = { if (!isSaving) selectedThemeId = it }
            )

            Spacer(modifier = Modifier.height(Layout.Space.md))

            IncrioGroupedCard(modifier = Modifier.fillMaxWidth()) {
                IncrioSwitchRow(
                    label = "Show label",
                    supportingText = "Displays tracker name and mode on larger sizes.",
                    checked = showLabel,
                    enabled = !isSaving,
                    onCheckedChange = { showLabel = it }
                )
            }

            Spacer(modifier = Modifier.height(Layout.Space.xl))

            IncrioPrimaryButton(
                text = if (isReconfiguring) "Save widget" else "Add widget",
                enabled = loadedExisting && !isSaving,
                onClick = {
                    isSaving = true
                    scope.launch {
                        val saved = repository.configureWidget(
                            appWidgetId = appWidgetId,
                            existingTrackerId = if (sourceOption == SourceOption.Existing) activeExisting?.id else null,
                            newTrackerName = newName,
                            newTrackerMode = newMode,
                            themeId = selectedThemeId,
                            showLabel = showLabel
                        )
                        if (saved != null) {
                            val manager = GlanceAppWidgetManager(context)
                            val glanceId = runCatching { manager.getGlanceIdBy(appWidgetId) }.getOrNull()
                            if (glanceId != null) {
                                IncrioWidget().update(context, glanceId)
                            }
                            onConfirmed()
                        } else {
                            isSaving = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
