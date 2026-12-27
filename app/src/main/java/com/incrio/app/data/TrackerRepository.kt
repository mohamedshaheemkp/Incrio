package com.incrio.app.data

import android.content.Context
import androidx.room.withTransaction
import com.incrio.app.data.local.ActivityEventEntity
import com.incrio.app.data.local.BoundWidgetRow
import com.incrio.app.data.local.IncrioDatabase
import com.incrio.app.data.local.TrackerEntity
import com.incrio.app.data.local.WidgetBindingEntity
import com.incrio.app.data.migration.Phase1DataMigrator
import com.incrio.app.data.prefs.AppPreferencesStore
import com.incrio.app.domain.CountingMode
import com.incrio.app.domain.DailyModePolicy
import com.incrio.app.domain.EventType
import com.incrio.app.domain.TrackerRules
import com.incrio.app.poc.DoubleTapDetector
import com.incrio.app.widget.WidgetThemePresets
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.ZoneId
import java.util.concurrent.ConcurrentHashMap

data class TapActionResult(
    val incremented: Boolean,
    val widgetState: BoundWidgetRow?
)

data class TrackerMutationResult(
    val applied: Boolean,
    val affectedWidgetIds: List<Int>
)

/**
 * Single concrete repository backed by Room (trackers, activity history, widget bindings)
 * and AppPreferencesStore (app-level preferences only).
 */
class TrackerRepository internal constructor(
    private val context: Context,
    private val database: IncrioDatabase = IncrioDatabase.getInstance(context),
    private val prefsStore: AppPreferencesStore = AppPreferencesStore.getInstance(context)
) {
    private val trackerDao = database.trackerDao()
    private val eventDao = database.activityEventDao()
    private val bindingDao = database.widgetBindingDao()

    private val initMutex = Mutex()
    private val tapMutex = Mutex()
    private val lastTapElapsedMs = ConcurrentHashMap<Int, Long>()
    private val widgetFlows = ConcurrentHashMap<Int, MutableStateFlow<BoundWidgetRow>>()

    @Volatile
    private var ready = false

    @Volatile
    private var doubleTapDetector = DoubleTapDetector()

    val boundWidgets: Flow<List<BoundWidgetRow>> = bindingDao.observeAllBoundWidgets()
    val allTrackers: Flow<List<TrackerEntity>> = trackerDao.observeAll()

    fun observeRecentEvents(trackerId: Long, limit: Int = 50): Flow<List<ActivityEventEntity>> {
        return eventDao.observeRecentForTracker(trackerId, limit)
    }

    fun flowForWidget(appWidgetId: Int): Flow<BoundWidgetRow> {
        return widgetFlows.getOrPut(appWidgetId) {
            MutableStateFlow(defaultRow(appWidgetId))
        }.asStateFlow()
    }

    suspend fun ensureReady() {
        if (ready) return
        initMutex.withLock {
            if (ready) return
            Phase1DataMigrator.migrateIfNeeded(context, database)
            doubleTapDetector = DoubleTapDetector(prefsStore.currentDoubleTapWindowMs())
            ready = true
        }
    }

    suspend fun getBoundWidgetOrNull(appWidgetId: Int): BoundWidgetRow? {
        if (appWidgetId <= 0) return null
        ensureReady()
        val existing = bindingDao.getBoundWidget(appWidgetId) ?: return null
        publishWidget(existing)
        return existing
    }

    suspend fun getWidgetIdsForTracker(trackerId: Long): List<Int> {
        ensureReady()
        return bindingDao.getWidgetIdsForTracker(trackerId)
    }

    suspend fun configureWidget(
        appWidgetId: Int,
        existingTrackerId: Long?,
        newTrackerName: String,
        newTrackerMode: CountingMode,
        themeId: String,
        showLabel: Boolean,
        nowEpochMs: Long = System.currentTimeMillis()
    ): BoundWidgetRow? {
        if (appWidgetId <= 0) return null
        ensureReady()
        val normalizedTheme = WidgetThemePresets.normalizeId(themeId)
        val sanitizedName = TrackerRules.sanitizeName(newTrackerName)
        val configured = database.withTransaction {
            val tracker = if (existingTrackerId != null) {
                trackerDao.getById(existingTrackerId)
            } else {
                val createdId = trackerDao.insert(
                    TrackerEntity(
                        name = sanitizedName,
                        mode = newTrackerMode,
                        count = 0,
                        lastIncrementLocalDate = null,
                        createdAtEpochMs = nowEpochMs,
                        updatedAtEpochMs = nowEpochMs,
                        sortOrder = trackerDao.nextSortOrder()
                    )
                )
                trackerDao.getById(createdId)
            } ?: return@withTransaction null

            bindingDao.upsert(
                WidgetBindingEntity(
                    appWidgetId = appWidgetId,
                    trackerId = tracker.id,
                    themeId = normalizedTheme,
                    showLabel = showLabel,
                    createdAtEpochMs = nowEpochMs
                )
            )
            BoundWidgetRow(
                appWidgetId = appWidgetId,
                trackerId = tracker.id,
                trackerName = tracker.name,
                mode = tracker.mode,
                count = tracker.count,
                lastIncrementLocalDate = tracker.lastIncrementLocalDate,
                themeId = normalizedTheme,
                showLabel = showLabel
            )
        } ?: return null
        publishWidget(configured)
        return configured
    }

    suspend fun setWidgetTheme(appWidgetId: Int, themeId: String): BoundWidgetRow? {
        if (appWidgetId <= 0) return null
        ensureReady()
        val normalizedTheme = WidgetThemePresets.normalizeId(themeId)
        val updated = database.withTransaction {
            val current = bindingDao.getBoundWidget(appWidgetId) ?: return@withTransaction null
            if (current.themeId == normalizedTheme) return@withTransaction current
            bindingDao.updateThemeId(appWidgetId, normalizedTheme)
            current.copy(themeId = normalizedTheme)
        } ?: return null
        publishWidget(updated)
        return updated
    }

    suspend fun getOrInitWidget(appWidgetId: Int): BoundWidgetRow {
        if (appWidgetId <= 0) return defaultRow(appWidgetId)
        ensureReady()
        val existing = bindingDao.getBoundWidget(appWidgetId)
        if (existing != null) {
            publishWidget(existing)
            return existing
        }

        val created = database.withTransaction {
            bindingDao.getBoundWidget(appWidgetId) ?: getOrInitWidgetInTx(appWidgetId, System.currentTimeMillis())
        }
        publishWidget(created)
        return created
    }

    suspend fun syncPlacedWidgets(activeWidgetIds: List<Int>) {
        ensureReady()
        activeWidgetIds.filter { it > 0 }.forEach { id ->
            if (bindingDao.getByWidgetId(id) == null) {
                getOrInitWidget(id)
            }
        }
    }

    suspend fun handleWidgetTap(
        appWidgetId: Int,
        currentElapsedMs: Long,
        nowEpochMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): TapActionResult {
        ensureReady()
        val triggered = tapMutex.withLock {
            val eval = doubleTapDetector.evaluateTap(lastTapElapsedMs[appWidgetId], currentElapsedMs)
            if (eval.nextLastTapElapsedMs != null) {
                lastTapElapsedMs[appWidgetId] = eval.nextLastTapElapsedMs
            } else {
                lastTapElapsedMs.remove(appWidgetId)
            }
            eval.triggered
        }
        if (!triggered) {
            return TapActionResult(incremented = false, widgetState = null)
        }

        val today = DailyModePolicy.localDateString(nowEpochMs, zoneId)
        val cached = widgetFlows[appWidgetId]?.value
        if (cached != null) {
            val preview = TrackerRules.applyIncrement(
                currentCount = cached.count,
                mode = cached.mode,
                lastIncrementLocalDate = cached.lastIncrementLocalDate,
                todayLocalDate = today
            )
            if (!preview.applied) {
                return TapActionResult(incremented = false, widgetState = cached)
            }
            // Emit immediately for active Glance sessions while Room commits below.
            publishWidget(
                cached.copy(
                    count = preview.newCount,
                    lastIncrementLocalDate = preview.newLastIncrementLocalDate
                )
            )
        }

        val persisted = database.withTransaction {
            val bound = bindingDao.getBoundWidget(appWidgetId) ?: getOrInitWidgetInTx(appWidgetId, nowEpochMs)
            val tracker = trackerDao.getById(bound.trackerId) ?: return@withTransaction null
            val outcome = TrackerRules.applyIncrement(
                currentCount = tracker.count,
                mode = tracker.mode,
                lastIncrementLocalDate = tracker.lastIncrementLocalDate,
                todayLocalDate = today
            )
            if (!outcome.applied) {
                return@withTransaction bound to false
            }
            trackerDao.update(
                tracker.copy(
                    count = outcome.newCount,
                    lastIncrementLocalDate = outcome.newLastIncrementLocalDate,
                    updatedAtEpochMs = nowEpochMs
                )
            )
            eventDao.insert(
                ActivityEventEntity(
                    trackerId = tracker.id,
                    type = EventType.INCREMENT,
                    delta = 1,
                    valueAfter = outcome.newCount,
                    localDate = today,
                    zoneId = zoneId.id,
                    occurredAtEpochMs = nowEpochMs,
                    sourceWidgetId = appWidgetId
                )
            )
            bound.copy(
                count = outcome.newCount,
                lastIncrementLocalDate = outcome.newLastIncrementLocalDate
            ) to true
        } ?: return TapActionResult(incremented = false, widgetState = null)

        val (row, applied) = persisted
        publishTrackerRow(row)
        return TapActionResult(incremented = applied, widgetState = row)
    }

    suspend fun incrementTracker(
        trackerId: Long,
        nowEpochMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): TrackerMutationResult {
        ensureReady()
        val today = DailyModePolicy.localDateString(nowEpochMs, zoneId)
        val result = database.withTransaction {
            val tracker = trackerDao.getById(trackerId) ?: return@withTransaction null
            val outcome = TrackerRules.applyIncrement(
                currentCount = tracker.count,
                mode = tracker.mode,
                lastIncrementLocalDate = tracker.lastIncrementLocalDate,
                todayLocalDate = today
            )
            if (!outcome.applied) {
                return@withTransaction TrackerMutationResult(applied = false, affectedWidgetIds = emptyList())
            }
            trackerDao.update(
                tracker.copy(
                    count = outcome.newCount,
                    lastIncrementLocalDate = outcome.newLastIncrementLocalDate,
                    updatedAtEpochMs = nowEpochMs
                )
            )
            eventDao.insert(
                ActivityEventEntity(
                    trackerId = trackerId,
                    type = EventType.INCREMENT,
                    delta = 1,
                    valueAfter = outcome.newCount,
                    localDate = today,
                    zoneId = zoneId.id,
                    occurredAtEpochMs = nowEpochMs
                )
            )
            val widgetIds = bindingDao.getWidgetIdsForTracker(trackerId)
            widgetIds.forEach { wid ->
                bindingDao.getBoundWidget(wid)?.let { publishWidget(it) }
            }
            TrackerMutationResult(applied = true, affectedWidgetIds = widgetIds)
        }
        return result ?: TrackerMutationResult(applied = false, affectedWidgetIds = emptyList())
    }

    suspend fun undo(
        trackerId: Long,
        nowEpochMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): TrackerMutationResult {
        ensureReady()
        val today = DailyModePolicy.localDateString(nowEpochMs, zoneId)
        val result = database.withTransaction {
            val tracker = trackerDao.getById(trackerId) ?: return@withTransaction null
            val previousDate = if (tracker.mode == CountingMode.DAILY && tracker.lastIncrementLocalDate == today) {
                eventDao.getLatestIncrementDateExcluding(trackerId, today)
            } else {
                tracker.lastIncrementLocalDate
            }
            val outcome = TrackerRules.applyUndo(
                currentCount = tracker.count,
                mode = tracker.mode,
                lastIncrementLocalDate = tracker.lastIncrementLocalDate,
                todayLocalDate = today,
                previousActiveIncrementDate = previousDate
            )
            if (!outcome.applied) {
                return@withTransaction TrackerMutationResult(applied = false, affectedWidgetIds = emptyList())
            }
            trackerDao.update(
                tracker.copy(
                    count = outcome.newCount,
                    lastIncrementLocalDate = outcome.newLastIncrementLocalDate,
                    updatedAtEpochMs = nowEpochMs
                )
            )
            eventDao.insert(
                ActivityEventEntity(
                    trackerId = trackerId,
                    type = EventType.UNDO,
                    delta = outcome.delta,
                    valueAfter = outcome.newCount,
                    localDate = today,
                    zoneId = zoneId.id,
                    occurredAtEpochMs = nowEpochMs
                )
            )
            val widgetIds = bindingDao.getWidgetIdsForTracker(trackerId)
            widgetIds.forEach { wid ->
                bindingDao.getBoundWidget(wid)?.let { publishWidget(it) }
            }
            TrackerMutationResult(applied = true, affectedWidgetIds = widgetIds)
        }
        return result ?: TrackerMutationResult(applied = false, affectedWidgetIds = emptyList())
    }

    suspend fun reset(
        trackerId: Long,
        nowEpochMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): TrackerMutationResult {
        ensureReady()
        val today = DailyModePolicy.localDateString(nowEpochMs, zoneId)
        val result = database.withTransaction {
            val tracker = trackerDao.getById(trackerId) ?: return@withTransaction null
            val outcome = TrackerRules.applyReset(
                currentCount = tracker.count,
                lastIncrementLocalDate = tracker.lastIncrementLocalDate
            )
            if (!outcome.applied) {
                return@withTransaction TrackerMutationResult(applied = false, affectedWidgetIds = emptyList())
            }
            trackerDao.update(
                tracker.copy(
                    count = 0,
                    lastIncrementLocalDate = null,
                    updatedAtEpochMs = nowEpochMs
                )
            )
            eventDao.insert(
                ActivityEventEntity(
                    trackerId = trackerId,
                    type = EventType.RESET,
                    delta = outcome.delta,
                    valueAfter = 0,
                    localDate = today,
                    zoneId = zoneId.id,
                    occurredAtEpochMs = nowEpochMs
                )
            )
            val widgetIds = bindingDao.getWidgetIdsForTracker(trackerId)
            widgetIds.forEach { wid ->
                lastTapElapsedMs.remove(wid)
                bindingDao.getBoundWidget(wid)?.let { publishWidget(it) }
            }
            TrackerMutationResult(applied = true, affectedWidgetIds = widgetIds)
        }
        return result ?: TrackerMutationResult(applied = false, affectedWidgetIds = emptyList())
    }

    suspend fun manualEdit(
        trackerId: Long,
        newCount: Int,
        nowEpochMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): TrackerMutationResult {
        ensureReady()
        val today = DailyModePolicy.localDateString(nowEpochMs, zoneId)
        val result = database.withTransaction {
            val tracker = trackerDao.getById(trackerId) ?: return@withTransaction null
            val outcome = TrackerRules.applyManualEdit(
                currentCount = tracker.count,
                requestedCount = newCount,
                lastIncrementLocalDate = tracker.lastIncrementLocalDate
            )
            if (!outcome.applied) {
                return@withTransaction TrackerMutationResult(applied = false, affectedWidgetIds = emptyList())
            }
            trackerDao.update(
                tracker.copy(
                    count = outcome.newCount,
                    updatedAtEpochMs = nowEpochMs
                )
            )
            eventDao.insert(
                ActivityEventEntity(
                    trackerId = trackerId,
                    type = EventType.MANUAL_EDIT,
                    delta = outcome.delta,
                    valueAfter = outcome.newCount,
                    localDate = today,
                    zoneId = zoneId.id,
                    occurredAtEpochMs = nowEpochMs
                )
            )
            val widgetIds = bindingDao.getWidgetIdsForTracker(trackerId)
            widgetIds.forEach { wid ->
                bindingDao.getBoundWidget(wid)?.let { publishWidget(it) }
            }
            TrackerMutationResult(applied = true, affectedWidgetIds = widgetIds)
        }
        return result ?: TrackerMutationResult(applied = false, affectedWidgetIds = emptyList())
    }

    suspend fun createTracker(
        name: String,
        mode: CountingMode,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Long {
        ensureReady()
        val sanitized = TrackerRules.sanitizeName(name)
        return database.withTransaction {
            trackerDao.insert(
                TrackerEntity(
                    name = sanitized,
                    mode = mode,
                    count = 0,
                    lastIncrementLocalDate = null,
                    createdAtEpochMs = nowEpochMs,
                    updatedAtEpochMs = nowEpochMs,
                    sortOrder = trackerDao.nextSortOrder()
                )
            )
        }
    }

    suspend fun deleteTracker(trackerId: Long): TrackerMutationResult {
        ensureReady()
        return database.withTransaction {
            val tracker = trackerDao.getById(trackerId)
                ?: return@withTransaction TrackerMutationResult(applied = false, affectedWidgetIds = emptyList())
            val widgetIds = bindingDao.getWidgetIdsForTracker(tracker.id)
            widgetIds.forEach { wid ->
                lastTapElapsedMs.remove(wid)
                widgetFlows.remove(wid)
            }
            // ForeignKey.CASCADE removes linked widget_bindings and activity_events.
            trackerDao.deleteById(tracker.id)
            TrackerMutationResult(applied = true, affectedWidgetIds = widgetIds)
        }
    }

    suspend fun renameTracker(trackerId: Long, newName: String): TrackerMutationResult {
        ensureReady()
        val sanitized = TrackerRules.sanitizeName(newName)
        val result = database.withTransaction {
            val tracker = trackerDao.getById(trackerId) ?: return@withTransaction null
            if (tracker.name == sanitized) {
                return@withTransaction TrackerMutationResult(applied = false, affectedWidgetIds = emptyList())
            }
            trackerDao.update(
                tracker.copy(
                    name = sanitized,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
            val widgetIds = bindingDao.getWidgetIdsForTracker(trackerId)
            widgetIds.forEach { wid ->
                bindingDao.getBoundWidget(wid)?.let { publishWidget(it) }
            }
            TrackerMutationResult(applied = true, affectedWidgetIds = widgetIds)
        }
        return result ?: TrackerMutationResult(applied = false, affectedWidgetIds = emptyList())
    }

    suspend fun setMode(trackerId: Long, mode: CountingMode): TrackerMutationResult {
        ensureReady()
        val result = database.withTransaction {
            val tracker = trackerDao.getById(trackerId) ?: return@withTransaction null
            if (tracker.mode == mode) {
                return@withTransaction TrackerMutationResult(applied = false, affectedWidgetIds = emptyList())
            }
            trackerDao.update(
                tracker.copy(
                    mode = mode,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
            val widgetIds = bindingDao.getWidgetIdsForTracker(trackerId)
            widgetIds.forEach { wid ->
                bindingDao.getBoundWidget(wid)?.let { publishWidget(it) }
            }
            TrackerMutationResult(applied = true, affectedWidgetIds = widgetIds)
        }
        return result ?: TrackerMutationResult(applied = false, affectedWidgetIds = emptyList())
    }

    suspend fun toggleWidgetLabel(appWidgetId: Int): BoundWidgetRow? {
        if (appWidgetId <= 0) return null
        ensureReady()
        val updated = database.withTransaction {
            val current = bindingDao.getBoundWidget(appWidgetId) ?: return@withTransaction null
            val nextShow = !current.showLabel
            bindingDao.updateShowLabel(appWidgetId, nextShow)
            current.copy(showLabel = nextShow)
        } ?: return null
        publishWidget(updated)
        return updated
    }

    suspend fun unbindWidgets(appWidgetIds: IntArray) {
        val valid = appWidgetIds.filter { it > 0 }
        if (valid.isEmpty()) return
        ensureReady()
        valid.forEach { id ->
            lastTapElapsedMs.remove(id)
            widgetFlows.remove(id)
        }
        bindingDao.deleteByWidgetIds(valid)
    }

    private suspend fun getOrInitWidgetInTx(appWidgetId: Int, nowMs: Long): BoundWidgetRow {
        val trackerId = trackerDao.insert(
            TrackerEntity(
                name = TrackerRules.DEFAULT_TRACKER_NAME,
                mode = CountingMode.FREQUENCY,
                count = 0,
                lastIncrementLocalDate = null,
                createdAtEpochMs = nowMs,
                updatedAtEpochMs = nowMs,
                sortOrder = trackerDao.nextSortOrder()
            )
        )
        bindingDao.upsert(
            WidgetBindingEntity(
                appWidgetId = appWidgetId,
                trackerId = trackerId,
                themeId = TrackerRules.DEFAULT_THEME_ID,
                showLabel = true,
                createdAtEpochMs = nowMs
            )
        )
        return BoundWidgetRow(
            appWidgetId = appWidgetId,
            trackerId = trackerId,
            trackerName = TrackerRules.DEFAULT_TRACKER_NAME,
            mode = CountingMode.FREQUENCY,
            count = 0,
            lastIncrementLocalDate = null,
            themeId = TrackerRules.DEFAULT_THEME_ID,
            showLabel = true
        )
    }

    private suspend fun publishTrackerRow(updated: BoundWidgetRow) {
        publishWidget(updated)
        val siblings = bindingDao.getWidgetIdsForTracker(updated.trackerId)
        siblings.filter { it != updated.appWidgetId }.forEach { wid ->
            bindingDao.getBoundWidget(wid)?.let { publishWidget(it) }
        }
    }

    private fun publishWidget(row: BoundWidgetRow) {
        val flow = widgetFlows.getOrPut(row.appWidgetId) { MutableStateFlow(row) }
        flow.value = row
    }

    private fun defaultRow(appWidgetId: Int) = BoundWidgetRow(
        appWidgetId = appWidgetId,
        trackerId = 0L,
        trackerName = TrackerRules.DEFAULT_TRACKER_NAME,
        mode = CountingMode.FREQUENCY,
        count = 0,
        lastIncrementLocalDate = null,
        themeId = TrackerRules.DEFAULT_THEME_ID,
        showLabel = true
    )

    companion object {
        @Volatile
        private var instance: TrackerRepository? = null

        fun getInstance(context: Context): TrackerRepository {
            return instance ?: synchronized(this) {
                instance ?: TrackerRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
