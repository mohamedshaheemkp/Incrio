package com.incrio.app.poc

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

private val Context.pocDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "incrio_poc",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

/**
 * Per-widget DataStore-backed store.
 *
 * - Tap 1 stores its timestamp in memory (zero disk reads/writes).
 * - Tap 2 and settings updates emit immediately to the affected widget's
 *   MutableStateFlow before persisting to DataStore.
 */
class PocCounterStore private constructor(
    private val context: Context
) {
    private val mutex = Mutex()
    private val registry = WidgetStateRegistry()
    private val widgetFlows = ConcurrentHashMap<Int, MutableStateFlow<WidgetInstanceState>>()
    private val allWidgetsFlow = MutableStateFlow<Map<Int, WidgetInstanceState>>(emptyMap())

    @Volatile
    private var hydrated = false

    val widgetsState: StateFlow<Map<Int, WidgetInstanceState>> = allWidgetsFlow.asStateFlow()

    suspend fun ensureHydrated() {
        if (hydrated) return
        mutex.withLock {
            if (hydrated) return
            val prefs = context.pocDataStore.data
                .catch { error ->
                    if (error is IOException) {
                        Log.e(TAG, "Failed reading DataStore preferences", error)
                        emit(emptyPreferences())
                    } else {
                        throw error
                    }
                }
                .first()
            val loaded = parseWidgets(prefs)
            registry.hydrate(loaded)
            loaded.forEach { state ->
                widgetFlows[state.appWidgetId] = MutableStateFlow(state)
            }
            allWidgetsFlow.value = registry.snapshot()
            hydrated = true
        }
    }

    suspend fun getOrInitWidget(appWidgetId: Int): WidgetInstanceState {
        if (appWidgetId <= 0) return WidgetInstanceState(appWidgetId = appWidgetId)
        ensureHydrated()
        var needsPersist = false
        val state = mutex.withLock {
            val existed = widgetFlows.containsKey(appWidgetId)
            val current = registry.ensureWidget(appWidgetId)
            if (!existed) {
                needsPersist = true
                publishLocked(current)
            }
            current
        }
        if (needsPersist) {
            persistWidget(state)
        }
        return state
    }

    fun flowForWidget(appWidgetId: Int): Flow<WidgetInstanceState> {
        return widgetFlows.getOrPut(appWidgetId) {
            MutableStateFlow(WidgetInstanceState(appWidgetId = appWidgetId))
        }.asStateFlow()
    }

    suspend fun syncPlacedWidgets(activeWidgetIds: List<Int>) {
        ensureHydrated()
        val validIds = activeWidgetIds.filter { it > 0 }
        val newlyInitialized = ArrayList<WidgetInstanceState>()
        mutex.withLock {
            validIds.forEach { id ->
                if (!widgetFlows.containsKey(id)) {
                    val initialized = registry.ensureWidget(id)
                    publishLocked(initialized)
                    newlyInitialized.add(initialized)
                }
            }
        }
        if (newlyInitialized.isNotEmpty()) {
            safeEdit("syncPlacedWidgets") { prefs ->
                newlyInitialized.forEach { writeWidgetPrefs(prefs, it) }
            }
        }
    }

    suspend fun handleTap(appWidgetId: Int, currentElapsedMs: Long): WidgetTapOutcome {
        ensureHydrated()
        val outcome = mutex.withLock {
            val result = registry.handleTap(appWidgetId, currentElapsedMs)
            if (result.triggered) {
                publishLocked(result.state)
            }
            result
        }
        if (outcome.triggered && appWidgetId > 0) {
            persistWidget(outcome.state)
        }
        return outcome
    }

    suspend fun resetCount(appWidgetId: Int): WidgetInstanceState {
        ensureHydrated()
        val updated = mutex.withLock {
            registry.resetCount(appWidgetId).also { publishLocked(it) }
        }
        if (appWidgetId > 0) {
            persistWidget(updated)
        }
        return updated
    }

    suspend fun toggleLabel(appWidgetId: Int): WidgetInstanceState {
        ensureHydrated()
        val updated = mutex.withLock {
            registry.toggleLabel(appWidgetId).also { publishLocked(it) }
        }
        if (appWidgetId > 0) {
            persistWidget(updated)
        }
        return updated
    }

    suspend fun updateLabel(appWidgetId: Int, label: String): WidgetInstanceState {
        ensureHydrated()
        val updated = mutex.withLock {
            registry.updateLabel(appWidgetId, label).also { publishLocked(it) }
        }
        if (appWidgetId > 0) {
            persistWidget(updated)
        }
        return updated
    }

    suspend fun removeWidgets(appWidgetIds: IntArray) {
        if (appWidgetIds.isEmpty()) return
        ensureHydrated()
        mutex.withLock {
            registry.removeWidgets(appWidgetIds)
            appWidgetIds.forEach { widgetFlows.remove(it) }
            allWidgetsFlow.value = registry.snapshot()
        }
        safeEdit("removeWidgets") { prefs ->
            appWidgetIds.forEach { id ->
                prefs.remove(countKey(id))
                prefs.remove(labelKey(id))
                prefs.remove(showLabelKey(id))
            }
        }
    }

    private fun publishLocked(state: WidgetInstanceState) {
        val flow = widgetFlows.getOrPut(state.appWidgetId) { MutableStateFlow(state) }
        flow.value = state
        allWidgetsFlow.value = registry.snapshot()
    }

    private suspend fun persistWidget(state: WidgetInstanceState) {
        safeEdit("persistWidget(${state.appWidgetId})") { prefs ->
            writeWidgetPrefs(prefs, state)
        }
    }

    private suspend fun safeEdit(
        operation: String,
        block: (MutablePreferences) -> Unit
    ) {
        try {
            context.pocDataStore.edit(block)
        } catch (error: IOException) {
            Log.e(TAG, "DataStore write failed during $operation", error)
        }
    }

    private fun writeWidgetPrefs(
        prefs: MutablePreferences,
        state: WidgetInstanceState
    ) {
        prefs[countKey(state.appWidgetId)] = state.count
        prefs[labelKey(state.appWidgetId)] = state.label
        prefs[showLabelKey(state.appWidgetId)] = state.showLabel
    }

    private fun parseWidgets(prefs: Preferences): List<WidgetInstanceState> {
        val ids = LinkedHashSet<Int>()
        prefs.asMap().keys.forEach { key ->
            val match = WIDGET_KEY_REGEX.matchEntire(key.name)
            if (match != null) {
                match.groupValues[1].toIntOrNull()?.takeIf { it > 0 }?.let { ids.add(it) }
            }
        }
        return ids.map { id ->
            WidgetInstanceState(
                appWidgetId = id,
                count = prefs[countKey(id)] ?: 0,
                label = prefs[labelKey(id)] ?: WidgetInstanceState.DEFAULT_LABEL,
                showLabel = prefs[showLabelKey(id)] ?: true
            )
        }
    }

    private fun countKey(appWidgetId: Int) = intPreferencesKey("w_${appWidgetId}_count")
    private fun labelKey(appWidgetId: Int) = stringPreferencesKey("w_${appWidgetId}_label")
    private fun showLabelKey(appWidgetId: Int) = booleanPreferencesKey("w_${appWidgetId}_show_label")

    companion object {
        private const val TAG = "IncrioPoc"
        private val WIDGET_KEY_REGEX = Regex("^w_(\\d+)_(?:count|label|show_label)$")

        @Volatile
        private var instance: PocCounterStore? = null

        fun getInstance(context: Context): PocCounterStore {
            return instance ?: synchronized(this) {
                instance ?: PocCounterStore(context.applicationContext).also { instance = it }
            }
        }
    }
}
