package com.incrio.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class TrackerRulesTest {

    @Test
    fun dailyMode_allowsFirstIncrementTodayAndBlocksSecond() {
        val first = TrackerRules.applyIncrement(
            currentCount = 0,
            mode = CountingMode.DAILY,
            lastIncrementLocalDate = null,
            todayLocalDate = "2026-12-15"
        )
        assertTrue(first.applied)
        assertEquals(1, first.newCount)
        assertEquals("2026-12-15", first.newLastIncrementLocalDate)

        val secondSameDay = TrackerRules.applyIncrement(
            currentCount = first.newCount,
            mode = CountingMode.DAILY,
            lastIncrementLocalDate = first.newLastIncrementLocalDate,
            todayLocalDate = "2026-12-15"
        )
        assertFalse(secondSameDay.applied)
        assertEquals(1, secondSameDay.newCount)

        val nextDay = TrackerRules.applyIncrement(
            currentCount = first.newCount,
            mode = CountingMode.DAILY,
            lastIncrementLocalDate = first.newLastIncrementLocalDate,
            todayLocalDate = "2026-12-16"
        )
        assertTrue(nextDay.applied)
        assertEquals(2, nextDay.newCount)
        assertEquals("2026-12-16", nextDay.newLastIncrementLocalDate)
    }

    @Test
    fun frequencyMode_allowsUnlimitedSameDayIncrements() {
        val first = TrackerRules.applyIncrement(0, CountingMode.FREQUENCY, "2026-12-15", "2026-12-15")
        val second = TrackerRules.applyIncrement(first.newCount, CountingMode.FREQUENCY, "2026-12-15", "2026-12-15")

        assertTrue(first.applied)
        assertTrue(second.applied)
        assertEquals(2, second.newCount)
    }

    @Test
    fun undo_decrementsSafelyAndRevertsDailyLockForToday() {
        val undoToday = TrackerRules.applyUndo(
            currentCount = 3,
            mode = CountingMode.DAILY,
            lastIncrementLocalDate = "2026-12-15",
            todayLocalDate = "2026-12-15",
            previousActiveIncrementDate = "2026-12-14"
        )
        assertTrue(undoToday.applied)
        assertEquals(2, undoToday.newCount)
        assertEquals(-1, undoToday.delta)
        assertEquals("2026-12-14", undoToday.newLastIncrementLocalDate)

        val atZero = TrackerRules.applyUndo(0, CountingMode.FREQUENCY, null, "2026-12-15", null)
        assertFalse(atZero.applied)
        assertEquals(0, atZero.newCount)
    }

    @Test
    fun reset_zeroesCountAndClearsDailyDate() {
        val reset = TrackerRules.applyReset(currentCount = 7, lastIncrementLocalDate = "2026-12-15")
        assertTrue(reset.applied)
        assertEquals(0, reset.newCount)
        assertEquals(-7, reset.delta)
        assertNull(reset.newLastIncrementLocalDate)

        val alreadyZero = TrackerRules.applyReset(0, null)
        assertFalse(alreadyZero.applied)
    }

    @Test
    fun manualEdit_clampsNonNegativeAndComputesDelta() {
        val editUp = TrackerRules.applyManualEdit(currentCount = 4, requestedCount = 10, lastIncrementLocalDate = null)
        assertTrue(editUp.applied)
        assertEquals(10, editUp.newCount)
        assertEquals(6, editUp.delta)

        val negativeClamp = TrackerRules.applyManualEdit(currentCount = 4, requestedCount = -3, lastIncrementLocalDate = null)
        assertTrue(negativeClamp.applied)
        assertEquals(0, negativeClamp.newCount)
        assertEquals(-4, negativeClamp.delta)

        val noChange = TrackerRules.applyManualEdit(currentCount = 4, requestedCount = 4, lastIncrementLocalDate = null)
        assertFalse(noChange.applied)
    }

    @Test
    fun localDateString_respectsTimezoneBoundary() {
        // 2026-12-15T20:00:00Z is Dec 16 in Asia/Karachi (+05:00) and Dec 15 in UTC
        val epochMs = 1797364800000L
        assertEquals("2026-12-15", DailyModePolicy.localDateString(epochMs, ZoneId.of("UTC")))
        assertEquals("2026-12-16", DailyModePolicy.localDateString(epochMs, ZoneId.of("Asia/Karachi")))
    }
}
