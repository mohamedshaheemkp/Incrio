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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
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
                    boundWidgets = boundWidgets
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
    boundWidgets: List<BoundWidgetRow>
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
        AnimatedContent(
            targetState = currentDestination,
            transitionSpec = {
                val forward = targetState.depth >= initialState.depth
                val offsetSpec = IncrioMotion.navOffsetSpec(reducedMotion)
                val fadeSpec = IncrioMotion.fadeSpec(reducedMotion)
                val slideIn = slideInHorizontally(offsetSpec) { width ->
                    if (forward) width else -width / 4
                } + fadeIn(fadeSpec, initialAlpha = if (forward) 0.96f else 0.72f)
                val slideOut = slideOutHorizontally(offsetSpec) { width ->
                    if (forward) -width / 4 else width
                } + fadeOut(fadeSpec, targetAlpha = if (forward) 0.72f else 0.96f)
                slideIn togetherWith slideOut
            },
            label = "navigation",
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) { destination ->
            when (destination) {
                IncrioDestination.Home -> {
                    TrackersHomeScreen(
                        activeWidgets = activeWidgets,
                        hasLoadedWidgets = hasLoadedWidgets,
                        todayLocalDate = todayLocalDate,
                        onOpenTracker = { appWidgetId ->
                            pushDestination(IncrioDestination.TrackerDetail(appWidgetId))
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
                    val targetRow = activeWidgets.firstOrNull { it.appWidgetId == destination.appWidgetId }
                    if (targetRow == null) {
                        LaunchedEffect(destination.appWidgetId) { popDestination() }
                    } else {
                        val events by remember(targetRow.trackerId) {
                            repository.observeRecentEvents(targetRow.trackerId, limit = 15)
                        }.collectAsState(initial = emptyList())

                        TrackerDetailScreen(
                            row = targetRow,
                            recentEvents = events,
                            todayLocalDate = todayLocalDate,
                            onBack = ::popDestination,
                            onIncrement = {
                                scope.launch {
                                    val result = repository.incrementTracker(targetRow.trackerId)
                                    if (result.applied) updateAffectedWidgets(result.affectedWidgetIds)
                                }
                            },
                            onUndo = {
                                scope.launch {
                                    val result = repository.undo(targetRow.trackerId)
                                    if (result.applied) updateAffectedWidgets(result.affectedWidgetIds)
                                }
                            },
                            onReset = {
                                scope.launch {
                                    val result = repository.reset(targetRow.trackerId)
                                    if (result.applied) {
                                        updateAffectedWidgets(result.affectedWidgetIds)
                                        showFeedback("${targetRow.trackerName} reset.")
                                    }
                                }
                            },
                            onChangeMode = { mode ->
                                scope.launch {
                                    val result = repository.setMode(targetRow.trackerId, mode)
                                    if (result.applied) updateAffectedWidgets(result.affectedWidgetIds)
                                }
                            },
                            onSaveEdit = { newName, newMode ->
                                try {
                                    val renamed = repository.renameTracker(targetRow.trackerId, newName)
                                    val modeChanged = repository.setMode(targetRow.trackerId, newMode)
                                    updateAffectedWidgets((renamed.affectedWidgetIds + modeChanged.affectedWidgetIds).distinct())
                                    showFeedback("Saved.")
                                    null
                                } catch (_: Exception) {
                                    "Couldn’t save changes. Try again."
                                }
                            },
                            onOpenWidgetSettings = {
                                pushDestination(IncrioDestination.WidgetSettings(targetRow.appWidgetId))
                            }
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

private const val PIN_REQUEST_CODE = 1001
