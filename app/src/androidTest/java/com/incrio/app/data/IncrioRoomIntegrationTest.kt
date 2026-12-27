package com.incrio.app.data

import android.content.Context
import android.content.ContextWrapper
import android.os.SystemClock
import android.util.Log
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.incrio.app.data.local.IncrioDatabase
import com.incrio.app.data.local.TrackerEntity
import com.incrio.app.data.migration.Phase1DataMigrator
import com.incrio.app.data.prefs.AppPreferencesStore
import com.incrio.app.domain.CountingMode
import com.incrio.app.domain.EventType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
class IncrioRoomIntegrationTest {

    private lateinit var baseContext: Context
    private lateinit var tempRoot: File
    private lateinit var isolatedContext: Context
    private lateinit var database: IncrioDatabase

    @Before
    fun setUp() {
        baseContext = ApplicationProvider.getApplicationContext()
        tempRoot = File(baseContext.cacheDir, "incrio_room_test_${System.nanoTime()}").apply {
            mkdirs()
        }
        isolatedContext = object : ContextWrapper(baseContext) {
            override fun getFilesDir(): File = File(tempRoot, "files").apply { mkdirs() }
            override fun getDatabasePath(name: String): File =
                File(tempRoot, "databases/$name").apply { parentFile?.mkdirs() }
        }
        database = Room.databaseBuilder(
            isolatedContext,
            IncrioDatabase::class.java,
            "test_incrio.db"
        ).build()
    }

    @After
    fun tearDown() {
        database.close()
        tempRoot.deleteRecursively()
    }

    @Test
    fun phase1Migration_transfersLegacyDataAndDeletesLegacyFile() = runBlocking {
        val legacyDir = File(isolatedContext.filesDir, "datastore").apply { mkdirs() }
        val legacyFile = File(legacyDir, "incrio_poc.preferences_pb")
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val legacyStore = PreferenceDataStoreFactory.create(scope = scope) { legacyFile }
            legacyStore.edit { prefs ->
                prefs[intPreferencesKey("w_44_count")] = 14
                prefs[stringPreferencesKey("w_44_label")] = "Workout"
                prefs[booleanPreferencesKey("w_44_show_label")] = false
                prefs[intPreferencesKey("w_0_count")] = 99
            }
        } finally {
            scope.coroutineContext[Job]?.cancelAndJoin()
        }

        assertTrue(legacyFile.exists())
        Phase1DataMigrator.migrateIfNeeded(isolatedContext, database)

        assertFalse(legacyFile.exists())
        val bound44 = database.widgetBindingDao().getBoundWidget(44)
        assertNotNull(bound44)
        assertEquals("Workout", bound44?.trackerName)
        assertEquals(14, bound44?.count)
        assertFalse(bound44?.showLabel ?: true)
        assertNull(database.widgetBindingDao().getBoundWidget(0))

        val events = database.activityEventDao().observeRecentForTracker(bound44!!.trackerId).first()
        assertEquals(1, events.size)
        assertEquals(EventType.MANUAL_EDIT, events.first().type)
        assertEquals(14, events.first().valueAfter)
    }

    @Test
    fun atomicTransaction_rollsBackOnFailure() = runBlocking {
        val now = 1_797_300_000_000L
        val trackerId = database.trackerDao().insert(
            TrackerEntity(
                name = "Atomic",
                mode = CountingMode.FREQUENCY,
                count = 2,
                lastIncrementLocalDate = null,
                createdAtEpochMs = now,
                updatedAtEpochMs = now
            )
        )

        var caught = false
        try {
            database.withTransaction {
                val current = database.trackerDao().getById(trackerId)!!
                database.trackerDao().update(current.copy(count = 99))
                error("Simulated transaction failure")
            }
        } catch (_: IllegalStateException) {
            caught = true
        }

        assertTrue(caught)
        assertEquals(2, database.trackerDao().getById(trackerId)?.count)
    }

    @Test
    fun repositoryPersistenceAndWidgetIsolation_surviveDatabaseReopen() = runBlocking {
        val prefsStore = AppPreferencesStore.getInstance(isolatedContext)
        val repo = TrackerRepository(isolatedContext, database, prefsStore)

        val w44 = repo.getOrInitWidget(44)
        val w45 = repo.getOrInitWidget(45)
        assertEquals(0, w44.count)
        assertEquals(0, w45.count)

        val zone = ZoneId.of("UTC")
        val day1Ms = 1_797_292_800_000L // 2026-12-15T00:00:00Z
        repo.setMode(w45.trackerId, CountingMode.DAILY)

        // Tap 1 & Tap 2 on widget 44 (FREQUENCY)
        val tap1Start = SystemClock.elapsedRealtime()
        assertFalse(repo.handleWidgetTap(44, 1_000L, day1Ms, zone).incremented)
        val tap1Ms = SystemClock.elapsedRealtime() - tap1Start

        val tap2Start = SystemClock.elapsedRealtime()
        val inc44 = repo.handleWidgetTap(44, 1_180L, day1Ms, zone)
        val tap2Ms = SystemClock.elapsedRealtime() - tap2Start
        assertTrue(inc44.incremented)
        assertEquals(1, inc44.widgetState?.count)
        Log.i("IncrioRoomTest", "tap1Ms=$tap1Ms tap2RoomTxMs=$tap2Ms")

        // Widget 45 stays isolated at 0; double-tap increments once in DAILY mode
        assertEquals(0, repo.getOrInitWidget(45).count)
        assertFalse(repo.handleWidgetTap(45, 2_000L, day1Ms, zone).incremented)
        assertTrue(repo.handleWidgetTap(45, 2_150L, day1Ms, zone).incremented)
        assertFalse(repo.handleWidgetTap(45, 3_000L, day1Ms, zone).incremented)
        assertFalse(repo.handleWidgetTap(45, 3_150L, day1Ms, zone).incremented)
        assertEquals(1, repo.getOrInitWidget(45).count)

        // Close and reopen Room database on disk to verify durable persistence
        database.close()
        database = Room.databaseBuilder(
            isolatedContext,
            IncrioDatabase::class.java,
            "test_incrio.db"
        ).build()
        val reopenedRepo = TrackerRepository(isolatedContext, database, prefsStore)

        val persisted44 = reopenedRepo.getOrInitWidget(44)
        val persisted45 = reopenedRepo.getOrInitWidget(45)
        assertEquals(1, persisted44.count)
        assertEquals(1, persisted45.count)
        assertEquals(CountingMode.DAILY, persisted45.mode)

        // Unbinding widget 44 removes binding without deleting tracker or activity history
        reopenedRepo.unbindWidgets(intArrayOf(44))
        assertNull(database.widgetBindingDao().getByWidgetId(44))
        assertEquals(1, database.trackerDao().getById(persisted44.trackerId)?.count)
        assertEquals(
            1,
            database.activityEventDao().observeRecentForTracker(persisted44.trackerId).first().size
        )
    }

    @Test
    fun phase3And4_configureThemeCreateManualEditAndDeleteTracker() = runBlocking {
        val prefsStore = AppPreferencesStore.getInstance(isolatedContext)
        val repo = TrackerRepository(isolatedContext, database, prefsStore)
        val zone = ZoneId.of("UTC")
        val day1Ms = 1_797_292_800_000L

        // Invalid widget ID leaves zero orphan rows.
        assertNull(
            repo.configureWidget(
                appWidgetId = 0,
                existingTrackerId = null,
                newTrackerName = "Ghost",
                newTrackerMode = CountingMode.FREQUENCY,
                themeId = "paper_ink",
                showLabel = true
            )
        )
        assertTrue(repo.allTrackers.first().isEmpty())

        // Configure widget 201 with new tracker + Paper preset.
        val configured = repo.configureWidget(
            appWidgetId = 201,
            existingTrackerId = null,
            newTrackerName = "Reading",
            newTrackerMode = CountingMode.DAILY,
            themeId = "paper_ink",
            showLabel = false,
            nowEpochMs = day1Ms
        )
        assertNotNull(configured)
        assertEquals("Reading", configured?.trackerName)
        assertEquals("paper_ink", configured?.themeId)
        assertFalse(configured?.showLabel ?: true)

        // Update theme preset independently.
        val rethemed = repo.setWidgetTheme(201, "slate_mist")
        assertEquals("slate_mist", rethemed?.themeId)
        assertEquals("slate_mist", repo.getBoundWidgetOrNull(201)?.themeId)

        // Unknown theme falls back to default preset.
        val fallback = repo.setWidgetTheme(201, "nonexistent")
        assertEquals("obsidian_chalk", fallback?.themeId)

        // Standalone tracker creation + manual edit logged in history.
        val standaloneId = repo.createTracker("Walk", CountingMode.FREQUENCY, nowEpochMs = day1Ms)
        val edited = repo.manualEdit(standaloneId, 12, nowEpochMs = day1Ms, zoneId = zone)
        assertTrue(edited.applied)
        assertEquals(12, database.trackerDao().getById(standaloneId)?.count)
        val walkEvents = repo.observeRecentEvents(standaloneId).first()
        assertEquals(1, walkEvents.size)
        assertEquals(EventType.MANUAL_EDIT, walkEvents.first().type)
        assertEquals(12, walkEvents.first().valueAfter)

        // Deleting a bound tracker cascades its binding and history and reports affected widget IDs.
        val readingId = configured!!.trackerId
        val deleted = repo.deleteTracker(readingId)
        assertTrue(deleted.applied)
        assertEquals(listOf(201), deleted.affectedWidgetIds)
        assertNull(repo.getBoundWidgetOrNull(201))
        assertNull(database.trackerDao().getById(readingId))
        assertTrue(repo.observeRecentEvents(readingId).first().isEmpty())
    }
}
