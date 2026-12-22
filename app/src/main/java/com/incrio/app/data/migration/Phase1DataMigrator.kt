package com.incrio.app.data.migration

import android.content.Context
import android.util.Log
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import androidx.room.withTransaction
import com.incrio.app.data.local.ActivityEventEntity
import com.incrio.app.data.local.IncrioDatabase
import com.incrio.app.data.local.TrackerEntity
import com.incrio.app.data.local.WidgetBindingEntity
import com.incrio.app.domain.CountingMode
import com.incrio.app.domain.DailyModePolicy
import com.incrio.app.domain.EventType
import com.incrio.app.domain.TrackerRules
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import java.io.File
import java.time.ZoneId
import kotlin.math.max

data class LegacyWidgetRecord(
    val appWidgetId: Int,
    val count: Int,
    val label: String,
    val showLabel: Boolean
)

/**
 * Pure parser for legacy Phase 1 DataStore keys (`w_<id>_count|label|show_label`).
 */
object Phase1MigrationParser {
    private val KEY_REGEX = Regex("^w_(\\d+)_(count|label|show_label)$")

    fun parse(rawEntries: Map<String, Any?>): List<LegacyWidgetRecord> {
        val ids = LinkedHashSet<Int>()
        rawEntries.keys.forEach { key ->
            val match = KEY_REGEX.matchEntire(key)
            if (match != null) {
                match.groupValues[1].toIntOrNull()?.takeIf { it > 0 }?.let { ids.add(it) }
            }
        }
        return ids.sorted().map { id ->
            val rawCount = (rawEntries["w_${id}_count"] as? Number)?.toInt() ?: 0
            val rawLabel = rawEntries["w_${id}_label"] as? String ?: TrackerRules.DEFAULT_TRACKER_NAME
            val rawShowLabel = rawEntries["w_${id}_show_label"] as? Boolean ?: true
            LegacyWidgetRecord(
                appWidgetId = id,
                count = max(0, rawCount),
                label = TrackerRules.sanitizeName(rawLabel),
                showLabel = rawShowLabel
            )
        }
    }
}

/**
 * One-time migrator moving Phase 1 `incrio_poc` widget data into Room
 * and removing the legacy DataStore file to avoid duplicate persistent state.
 */
object Phase1DataMigrator {
    private const val TAG = "IncrioMigration"
    private const val LEGACY_FILE_NAME = "incrio_poc.preferences_pb"

    suspend fun migrateIfNeeded(context: Context, database: IncrioDatabase) {
        val legacyFile = File(context.filesDir, "datastore/$LEGACY_FILE_NAME")
        if (!legacyFile.exists()) return

        val tempScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val legacyStore = PreferenceDataStoreFactory.create(
                corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
                scope = tempScope,
                produceFile = { legacyFile }
            )
            val prefs = legacyStore.data.first()
            val rawMap = prefs.asMap().entries.associate { (key, value) -> key.name to value }
            val records = Phase1MigrationParser.parse(rawMap)

            if (records.isNotEmpty()) {
                val nowMs = System.currentTimeMillis()
                val zone = ZoneId.systemDefault()
                val today = DailyModePolicy.localDateString(nowMs, zone)

                database.withTransaction {
                    val trackerDao = database.trackerDao()
                    val bindingDao = database.widgetBindingDao()
                    val eventDao = database.activityEventDao()
                    var nextOrder = trackerDao.nextSortOrder()

                    records.forEach { record ->
                        if (bindingDao.getByWidgetId(record.appWidgetId) == null) {
                            val trackerId = trackerDao.insert(
                                TrackerEntity(
                                    name = record.label,
                                    mode = CountingMode.FREQUENCY,
                                    count = record.count,
                                    lastIncrementLocalDate = null,
                                    createdAtEpochMs = nowMs,
                                    updatedAtEpochMs = nowMs,
                                    sortOrder = nextOrder++
                                )
                            )
                            bindingDao.upsert(
                                WidgetBindingEntity(
                                    appWidgetId = record.appWidgetId,
                                    trackerId = trackerId,
                                    themeId = TrackerRules.DEFAULT_THEME_ID,
                                    showLabel = record.showLabel,
                                    createdAtEpochMs = nowMs
                                )
                            )
                            if (record.count > 0) {
                                eventDao.insert(
                                    ActivityEventEntity(
                                        trackerId = trackerId,
                                        type = EventType.MANUAL_EDIT,
                                        delta = record.count,
                                        valueAfter = record.count,
                                        localDate = today,
                                        zoneId = zone.id,
                                        occurredAtEpochMs = nowMs,
                                        sourceWidgetId = record.appWidgetId
                                    )
                                )
                            }
                        }
                    }
                }
            }

            if (!legacyFile.delete()) {
                Log.w(TAG, "Legacy DataStore file could not be deleted cleanly")
            }
        } catch (error: Exception) {
            Log.e(TAG, "Phase 1 to Room migration failed", error)
        } finally {
            tempScope.coroutineContext[Job]?.cancelAndJoin()
        }
    }
}
