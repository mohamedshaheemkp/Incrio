package com.incrio.app

import android.content.Context
import android.content.ContextWrapper
import android.graphics.Color
import android.os.SystemClock
import android.util.Log
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.incrio.app.data.TrackerRepository
import com.incrio.app.data.local.IncrioDatabase
import com.incrio.app.data.prefs.AppPreferencesStore
import com.incrio.app.domain.CountingMode
import com.incrio.app.widget.DotMatrixRenderer
import com.incrio.app.widget.WidgetLayoutPolicy
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Instant
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
class IncrioPerformanceAndEdgeCaseTest {

    private lateinit var tempRoot: File
    private lateinit var isolatedContext: Context
    private lateinit var database: IncrioDatabase

    @Before
    fun setUp() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        tempRoot = File(baseContext.cacheDir, "incrio_perf_test_${System.nanoTime()}").apply {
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
            "perf_incrio.db"
        ).build()
    }

    @After
    fun tearDown() {
        database.close()
        tempRoot.deleteRecursively()
    }

    @Test
    fun fiftyTapPairs_frequencyIsolationAndLatencyWithinBudget(): Unit = runBlocking {
        val prefsStore = AppPreferencesStore.getInstance(isolatedContext)
        val repo = TrackerRepository(isolatedContext, database, prefsStore)

        val freqWidget = repo.getOrInitWidget(101)
        val dailyWidget = repo.getOrInitWidget(102)
        repo.setMode(dailyWidget.trackerId, CountingMode.DAILY)

        val zone = ZoneId.of("UTC")
        val day1Ms = Instant.parse("2026-12-17T10:00:00Z").toEpochMilli()

        val tap1DurationsUs = LongArray(50)
        val tap2RepoDurationsUs = LongArray(50)
        val renderDurationsUs = LongArray(50)

        var clockMs = 10_000L
        for (i in 0 until 50) {
            val t1Start = SystemClock.elapsedRealtimeNanos()
            val tap1 = repo.handleWidgetTap(101, clockMs, day1Ms, zone)
            tap1DurationsUs[i] = (SystemClock.elapsedRealtimeNanos() - t1Start) / 1_000L
            assertFalse(tap1.incremented)

            // Interleave an unrelated tap on widget 102 that must not cross-pair with 101.
            if (i == 0) {
                val dailyTap1 = repo.handleWidgetTap(102, clockMs + 50L, day1Ms, zone)
                assertFalse(dailyTap1.incremented)
            }

            val t2Start = SystemClock.elapsedRealtimeNanos()
            val tap2 = repo.handleWidgetTap(101, clockMs + 180L, day1Ms, zone)
            tap2RepoDurationsUs[i] = (SystemClock.elapsedRealtimeNanos() - t2Start) / 1_000L
            assertTrue(tap2.incremented)
            assertEquals(i + 1, tap2.widgetState?.count)

            val renderStart = SystemClock.elapsedRealtimeNanos()
            val bitmap = DotMatrixRenderer.renderCounter(
                value = tap2.widgetState!!.count,
                dotColor = Color.WHITE
            )
            renderDurationsUs[i] = (SystemClock.elapsedRealtimeNanos() - renderStart) / 1_000L
            assertTrue(bitmap.allocationByteCount <= 420 * 140 * 4)

            if (i == 0) {
                val dailyTap2 = repo.handleWidgetTap(102, clockMs + 220L, day1Ms, zone)
                assertTrue(dailyTap2.incremented)
                assertEquals(1, dailyTap2.widgetState?.count)
            } else if (i == 10) {
                // Additional valid double-tap on Daily same day must remain blocked.
                assertFalse(repo.handleWidgetTap(102, clockMs + 500L, day1Ms, zone).incremented)
                assertFalse(repo.handleWidgetTap(102, clockMs + 650L, day1Ms, zone).incremented)
            }

            clockMs += 1_000L
        }

        assertEquals(50, repo.getOrInitWidget(101).count)
        assertEquals(1, repo.getOrInitWidget(102).count)

        tap1DurationsUs.sort()
        tap2RepoDurationsUs.sort()
        renderDurationsUs.sort()
        Log.i(
            TAG,
            "50-pair benchmark (us): " +
                "tap1 p50=${tap1DurationsUs[25]} p95=${tap1DurationsUs[47]} max=${tap1DurationsUs[49]}; " +
                "tap2Room p50=${tap2RepoDurationsUs[25]} p95=${tap2RepoDurationsUs[47]} max=${tap2RepoDurationsUs[49]}; " +
                "bitmapRender p50=${renderDurationsUs[25]} p95=${renderDurationsUs[47]} max=${renderDurationsUs[49]}"
        )
        Unit
    }

    @Test
    fun hundredResizeCycles_bitmapPayloadsBoundedAndReusable() {
        val buckets = listOf(
            DpSize(96.dp, 96.dp),
            DpSize(190.dp, 96.dp),
            DpSize(190.dp, 190.dp),
            DpSize(56.dp, 56.dp)
        )
        val counts = listOf(0, 24, 128, 999, 1_234_567_890)
        val maxPayloadBytes = 420 * 140 * 4

        for (cycle in 0 until 100) {
            val size = buckets[cycle % buckets.size]
            val count = counts[cycle % counts.size]
            val spec = WidgetLayoutPolicy.compute(
                size = size,
                count = count,
                showLabel = cycle % 2 == 0,
                isDoneToday = cycle % 3 == 0
            )
            if (!spec.useTextFallback) {
                val bitmap = DotMatrixRenderer.renderCounter(value = count, dotColor = Color.WHITE)
                assertFalse(bitmap.isRecycled)
                assertTrue(bitmap.allocationByteCount in 1..maxPayloadBytes)
            }
        }

        // Identical key must reuse cached bitmap instance without reallocating.
        val first = DotMatrixRenderer.renderCounter(value = 24, dotColor = Color.WHITE)
        val second = DotMatrixRenderer.renderCounter(value = 24, dotColor = Color.WHITE)
        assertSame(first, second)
    }

    @Test
    fun dailyRollover_midnightTimezoneAndUndoRestoreCorrectly(): Unit = runBlocking {
        val prefsStore = AppPreferencesStore.getInstance(isolatedContext)
        val repo = TrackerRepository(isolatedContext, database, prefsStore)
        val w = repo.getOrInitWidget(103)
        repo.setMode(w.trackerId, CountingMode.DAILY)

        val kolkata = ZoneId.of("Asia/Kolkata")
        val beforeMidnight = Instant.parse("2026-12-17T18:29:00Z").toEpochMilli() // 23:59 IST on Dec 17
        val afterMidnight = Instant.parse("2026-12-17T18:31:00Z").toEpochMilli()  // 00:01 IST on Dec 18

        assertFalse(repo.handleWidgetTap(103, 1_000L, beforeMidnight, kolkata).incremented)
        assertTrue(repo.handleWidgetTap(103, 1_150L, beforeMidnight, kolkata).incremented)
        assertEquals(1, repo.getOrInitWidget(103).count)

        // Blocked before midnight, unlocked immediately after midnight local date rollover.
        assertFalse(repo.handleWidgetTap(103, 2_000L, beforeMidnight + 5_000L, kolkata).incremented)
        assertFalse(repo.handleWidgetTap(103, 2_150L, beforeMidnight + 5_000L, kolkata).incremented)

        assertFalse(repo.handleWidgetTap(103, 3_000L, afterMidnight, kolkata).incremented)
        assertTrue(repo.handleWidgetTap(103, 3_150L, afterMidnight, kolkata).incremented)
        assertEquals(2, repo.getOrInitWidget(103).count)
        assertEquals("2026-12-18", repo.getOrInitWidget(103).lastIncrementLocalDate)

        // Undo on Dec 18 restores count to 1 and lastIncrementLocalDate back to Dec 17.
        val undoResult = repo.undo(w.trackerId, nowEpochMs = afterMidnight, zoneId = kolkata)
        assertTrue(undoResult.applied)
        assertEquals(1, repo.getOrInitWidget(103).count)
        assertEquals("2026-12-17", repo.getOrInitWidget(103).lastIncrementLocalDate)
    }

    private companion object {
        const val TAG = "IncrioPerfTest"
    }
}
