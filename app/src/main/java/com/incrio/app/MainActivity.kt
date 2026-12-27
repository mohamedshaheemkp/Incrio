package com.incrio.app

import android.app.PendingIntent
import android.app.UiModeManager
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.core.content.ContextCompat
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.incrio.app.data.TrackerRepository
import com.incrio.app.data.local.BoundWidgetRow
import com.incrio.app.data.local.TrackerEntity
import com.incrio.app.data.prefs.AppPreferences
import com.incrio.app.data.prefs.AppPreferencesStore
import com.incrio.app.data.prefs.ContrastPreference
import com.incrio.app.data.prefs.ThemePreference
import com.incrio.app.domain.DailyModePolicy
import com.incrio.app.widget.IncrioWidget
import com.incrio.app.widget.IncrioWidgetReceiver
import com.incrio.app.ui.components.IncrioSnackbarHost
import com.incrio.app.ui.screens.AppearanceSettingsScreen
import com.incrio.app.ui.screens.IncrioDestination
import com.incrio.app.ui.screens.PinHelpScreen
import com.incrio.app.ui.screens.TrackerDetailScreen
import com.incrio.app.ui.screens.TrackersHomeScreen
import com.incrio.app.ui.screens.WidgetSettingsScreen
import com.incrio.app.ui.theme.AppearancePolicy
import com.incrio.app.ui.theme.IncrioMotion
import com.incrio.app.ui.theme.IncrioTheme
import com.incrio.app.ui.theme.LocalIncrioColors
import com.incrio.app.ui.theme.ResolvedAppearance
import com.incrio.app.ui.theme.isSystemIncreasedContrast
import com.incrio.app.ui.theme.palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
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
        applySystemBars(initialAppearance)
        window.setBackgroundDrawable(
            ColorDrawable(palette(initialAppearance.dark, initialAppearance.contrast).surfaceCanvas.toArgb())
        )

        super.onCreate(savedInstanceState)

        setContent {
            val boundWidgets by repository.boundWidgets.collectAsState(initial = emptyList())
            val allTrackers by repository.allTrackers.collectAsState(initial = emptyList())
            val prefs by prefsStore.preferences.collectAsState(initial = initialPrefs)
            val currentSystemDark = isSystemInDarkTheme()
            val currentSystemContrast = isSystemIncreasedContrast()
            val resolvedAppearance = AppearancePolicy.resolve(
                themePreference = prefs.themePreference,
                contrastPreference = prefs.contrastPreference,
                systemDark = currentSystemDark,
                systemContrast = currentSystemContrast
            )

            DisposableEffect(resolvedAppearance) {
                applySystemBars(resolvedAppearance)
                window.setBackgroundDrawable(
                    ColorDrawable(
                        palette(resolvedAppearance.dark, resolvedAppearance.contrast).surfaceCanvas.toArgb()
                    )
                )
                onDispose {}
            }

            IncrioTheme(
                themePreference = prefs.themePreference,
                contrastPreference = prefs.contrastPreference,
                systemDark = currentSystemDark,
                systemContrast = currentSystemContrast
            ) {
                IncrioAppRoot(
                    repository = repository,
                    prefsStore = prefsStore,
                    prefs = prefs,
                    systemDark = currentSystemDark,
                    systemContrast = currentSystemContrast,
                    resolvedAppearance = resolvedAppearance,
                    boundWidgets = boundWidgets,
                    allTrackers = allTrackers
                )
            }
        }
    }

    private fun applySystemBars(appearance: ResolvedAppearance) {
        val barStyle = if (appearance.dark) {
            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        } else {
            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
    }
}

@Composable
private fun IncrioAppRoot(
    repository: TrackerRepository,
    prefsStore: AppPreferencesStore,
    prefs: AppPreferences,
    systemDark: Boolean,
    systemContrast: Boolean,
    resolvedAppearance: ResolvedAppearance,
    boundWidgets: List<BoundWidgetRow>,
    allTrackers: List<TrackerEntity>
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val prefsMutex = remember { Mutex() }
    val reducedMotion = IncrioMotion.rememberReducedMotion()

    var glanceIdsByWidgetId by remember { mutableStateOf<Map<Int, GlanceId>>(emptyMap()) }
    var hasLoadedWidgets by remember { mutableStateOf(false) }
    var todayLocalDate by remember { mutableStateOf(DailyModePolicy.localDateString(System.currentTimeMillis())) }
    var lastWidgetAppearance by remember { mutableStateOf(resolvedAppearance) }
    var widgetRefreshJob by remember { mutableStateOf<Job?>(null) }
    val backStack = remember { mutableStateListOf<IncrioDestination>(IncrioDestination.Home) }
    val currentDestination = backStack.lastOrNull() ?: IncrioDestination.Home

    fun showFeedback(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message = message, duration = SnackbarDuration.Short)
        }
    }

    fun pushDestination(destination: IncrioDestination) {
        if (backStack.lastOrNull() != destination) {
            backStack.add(destination)
        }
    }

    fun popDestination() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    BackHandler(enabled = backStack.size > 1) { popDestination() }

    suspend fun refreshPlacedWidgets() {
        val manager = GlanceAppWidgetManager(context)
        val glanceIds = manager.getGlanceIds(IncrioWidget::class.java)
        val mapped = LinkedHashMap<Int, GlanceId>(glanceIds.size)
        glanceIds.forEach { glanceId ->
            val appWidgetId = manager.getAppWidgetId(glanceId)
            if (appWidgetId > 0) mapped[appWidgetId] = glanceId
        }
        glanceIdsByWidgetId = mapped
        repository.ensureReady()
        todayLocalDate = DailyModePolicy.localDateString(System.currentTimeMillis())
        hasLoadedWidgets = true
    }

    suspend fun updateAffectedWidgets(widgetIds: List<Int>) {
        val widget = IncrioWidget()
        widgetIds.forEach { wid ->
            glanceIdsByWidgetId[wid]?.let { widget.update(context, it) }
        }
    }

    fun updateAppearancePreferences(
        nextTheme: ThemePreference = prefs.themePreference,
        nextContrast: ContrastPreference = prefs.contrastPreference
    ) {
        if (nextTheme == prefs.themePreference && nextContrast == prefs.contrastPreference) return

        val persistJob = scope.launch {
            prefsMutex.withLock {
                if (nextTheme != prefs.themePreference) prefsStore.setThemePreference(nextTheme)
                if (nextContrast != prefs.contrastPreference) prefsStore.setContrastPreference(nextContrast)
            }
        }

        widgetRefreshJob?.cancel()
        widgetRefreshJob = scope.launch {
            persistJob.join()
            delay(120L)
            val targetAppearance = AppearancePolicy.resolve(
                themePreference = nextTheme,
                contrastPreference = nextContrast,
                systemDark = systemDark,
                systemContrast = systemContrast
            )
            if (AppearancePolicy.shouldRefreshWidgets(lastWidgetAppearance, targetAppearance, glanceIdsByWidgetId.isNotEmpty())) {
                updateAffectedWidgets(glanceIdsByWidgetId.keys.toList())
            }
            lastWidgetAppearance = targetAppearance
        }
    }

    val pinConfirmedAction = remember(context) { "${context.packageName}.ACTION_WIDGET_PINNED" }

    DisposableEffect(context, pinConfirmedAction) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                scope.launch {
                    refreshPlacedWidgets()
                    showFeedback("Widget added.")
                }
            }
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(pinConfirmedAction),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose { context.unregisterReceiver(receiver) }
    }

    fun requestPinWidget() {
        scope.launch {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            if (!appWidgetManager.isRequestPinAppWidgetSupported) {
                pushDestination(IncrioDestination.PinHelp(pinSupported = false))
                return@launch
            }
            val callback = PendingIntent.getBroadcast(
                context,
                PIN_REQUEST_CODE,
                Intent(pinConfirmedAction).setPackage(context.packageName),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val submitted = GlanceAppWidgetManager(context).requestPinGlanceAppWidget(
                receiver = IncrioWidgetReceiver::class.java,
                preview = IncrioWidget(),
                successCallback = callback
            )
            if (!submitted) {
                showFeedback("Add Incrio from your home screen Widgets picker.")
            }
        }
    }

    LaunchedEffect(Unit) { refreshPlacedWidgets() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch { refreshPlacedWidgets() }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val activeWidgets = remember(glanceIdsByWidgetId, boundWidgets) {
        val byId = boundWidgets.associateBy { it.appWidgetId }
        glanceIdsByWidgetId.keys.sorted().mapNotNull { byId[it] }
    }
    val unpinnedTrackers = remember(allTrackers, activeWidgets) {
        val activeTrackerIds = activeWidgets.map { it.trackerId }.toSet()
        allTrackers.filter { it.id !in activeTrackerIds }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            IncrioSnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
            )
        }
    ) { innerPadding ->
        val canvasColor = LocalIncrioColors.current.surfaceCanvas
        AnimatedContent(
            targetState = currentDestination,
            transitionSpec = {
                val forward = targetState.depth >= initialState.depth
                val offsetSpec = IncrioMotion.navOffsetSpec(reducedMotion)
                val alphaSpec = IncrioMotion.navAlphaSpec(reducedMotion)
                val enter = if (forward) {
                    slideInHorizontally(offsetSpec) { width -> width }
                } else {
                    slideInHorizontally(offsetSpec) { width -> -width / 4 } +
                        fadeIn(alphaSpec, initialAlpha = 0.86f)
                }
                val exit = if (forward) {
                    slideOutHorizontally(offsetSpec) { width -> -width / 4 } +
                        fadeOut(alphaSpec, targetAlpha = 0.86f)
                } else {
                    slideOutHorizontally(offsetSpec) { width -> width }
                }
                (enter togetherWith exit)
                    .apply { targetContentZIndex = if (forward) 1f else -1f }
                    .using(SizeTransform(clip = false))
            },
            label = "navigation",
            modifier = Modifier
                .fillMaxSize()
                .background(canvasColor)
                .padding(innerPadding)
        ) { destination ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(canvasColor)
            ) {
            when (destination) {
                IncrioDestination.Home -> {
                    TrackersHomeScreen(
                        activeWidgets = activeWidgets,
                        unpinnedTrackers = unpinnedTrackers,
                        hasLoadedWidgets = hasLoadedWidgets,
                        todayLocalDate = todayLocalDate,
                        onOpenTracker = { trackerId, appWidgetId ->
                            pushDestination(IncrioDestination.TrackerDetail(trackerId, appWidgetId))
                        },
                        onCreateTracker = { name, mode ->
                            try {
                                repository.createTracker(name, mode)
                                showFeedback("Created $name.")
                                null
                            } catch (_: Exception) {
                                "Couldn’t create tracker. Try again."
                            }
                        },
                        onPinNewWidget = ::requestPinWidget,
                        onSync = {
                            scope.launch {
                                refreshPlacedWidgets()
                                showFeedback("Synced ${glanceIdsByWidgetId.size} widget(s).")
                            }
                        },
                        onOpenPinHelp = {
                            val pinSupported = AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported
                            pushDestination(IncrioDestination.PinHelp(pinSupported = pinSupported))
                        },
                        onOpenAppearanceSettings = {
                            pushDestination(IncrioDestination.AppearanceSettings)
                        }
                    )
                }

                is IncrioDestination.TrackerDetail -> {
                    val tracker = allTrackers.firstOrNull { it.id == destination.trackerId }
                    val boundWidget = destination.appWidgetId?.let { wid ->
                        activeWidgets.firstOrNull { it.appWidgetId == wid }
                    } ?: activeWidgets.firstOrNull { it.trackerId == destination.trackerId }

                    if (tracker == null) {
                        LaunchedEffect(destination.trackerId) { popDestination() }
                    } else {
                        val events by remember(tracker.id) {
                            repository.observeRecentEvents(tracker.id, limit = 15)
                        }.collectAsState(initial = emptyList())

                        TrackerDetailScreen(
                            tracker = tracker,
                            boundWidget = boundWidget,
                            recentEvents = events,
                            todayLocalDate = todayLocalDate,
                            onBack = ::popDestination,
                            onIncrement = {
                                scope.launch {
                                    val result = repository.incrementTracker(tracker.id)
                                    if (result.applied) updateAffectedWidgets(result.affectedWidgetIds)
                                }
                            },
                            onUndo = {
                                scope.launch {
                                    val result = repository.undo(tracker.id)
                                    if (result.applied) updateAffectedWidgets(result.affectedWidgetIds)
                                }
                            },
                            onReset = {
                                scope.launch {
                                    val result = repository.reset(tracker.id)
                                    if (result.applied) {
                                        updateAffectedWidgets(result.affectedWidgetIds)
                                        showFeedback("${tracker.name} reset.")
                                    }
                                }
                            },
                            onChangeMode = { mode ->
                                scope.launch {
                                    val result = repository.setMode(tracker.id, mode)
                                    if (result.applied) updateAffectedWidgets(result.affectedWidgetIds)
                                }
                            },
                            onSaveEdit = { newName, newMode, newCount ->
                                try {
                                    val renamed = repository.renameTracker(tracker.id, newName)
                                    val modeChanged = repository.setMode(tracker.id, newMode)
                                    val countEdited = repository.manualEdit(tracker.id, newCount)
                                    val affected = (
                                        renamed.affectedWidgetIds +
                                            modeChanged.affectedWidgetIds +
                                            countEdited.affectedWidgetIds
                                        ).distinct()
                                    updateAffectedWidgets(affected)
                                    showFeedback("Saved.")
                                    null
                                } catch (_: Exception) {
                                    "Couldn’t save changes. Try again."
                                }
                            },
                            onDeleteTracker = {
                                scope.launch {
                                    val deleted = repository.deleteTracker(tracker.id)
                                    if (deleted.applied) {
                                        updateAffectedWidgets(deleted.affectedWidgetIds)
                                        showFeedback("${tracker.name} deleted.")
                                        popDestination()
                                    }
                                }
                            },
                            onOpenWidgetSettings = boundWidget?.let { widget ->
                                { pushDestination(IncrioDestination.WidgetSettings(widget.appWidgetId)) }
                            },
                            onPinWidget = ::requestPinWidget
                        )
                    }
                }

                is IncrioDestination.WidgetSettings -> {
                    val targetRow = activeWidgets.firstOrNull { it.appWidgetId == destination.appWidgetId }
                    if (targetRow == null) {
                        LaunchedEffect(destination.appWidgetId) { popDestination() }
                    } else {
                        WidgetSettingsScreen(
                            row = targetRow,
                            contrast = resolvedAppearance.contrast,
                            todayLocalDate = todayLocalDate,
                            onBack = ::popDestination,
                            onSelectTheme = { themeId ->
                                scope.launch {
                                    val updated = repository.setWidgetTheme(targetRow.appWidgetId, themeId)
                                    if (updated != null) {
                                        updateAffectedWidgets(listOf(targetRow.appWidgetId))
                                    }
                                }
                            },
                            onToggleLabel = {
                                scope.launch {
                                    val updated = repository.toggleWidgetLabel(targetRow.appWidgetId)
                                    if (updated != null) {
                                        updateAffectedWidgets(listOf(targetRow.appWidgetId))
                                    }
                                }
                            },
                            onOpenPinHelp = {
                                val pinSupported = AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported
                                pushDestination(IncrioDestination.PinHelp(pinSupported = pinSupported))
                            }
                        )
                    }
                }

                is IncrioDestination.PinHelp -> {
                    PinHelpScreen(
                        pinSupported = destination.pinSupported,
                        onBack = ::popDestination,
                        onRequestPin = ::requestPinWidget
                    )
                }

                IncrioDestination.AppearanceSettings -> {
                    AppearanceSettingsScreen(
                        themePreference = prefs.themePreference,
                        contrastPreference = prefs.contrastPreference,
                        onSelectTheme = { updateAppearancePreferences(nextTheme = it) },
                        onSelectContrast = { updateAppearancePreferences(nextContrast = it) },
                        onBack = ::popDestination
                    )
                }
            }
            }
        }
    }
}

private const val PIN_REQUEST_CODE = 1001
