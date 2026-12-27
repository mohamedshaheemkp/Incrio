package com.incrio.app.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DoubleTapDetectorTest {

    private val detector = DoubleTapDetector(windowMs = 450L)

    @Test
    fun firstTap_armsWithoutTriggering() {
        val result = detector.evaluateTap(lastTapElapsedMs = null, currentElapsedMs = 1_000L)

        assertFalse(result.triggered)
        assertEquals(1_000L, result.nextLastTapElapsedMs)
    }

    @Test
    fun secondTapWithinWindow_triggersAndClearsState() {
        val first = detector.evaluateTap(lastTapElapsedMs = null, currentElapsedMs = 1_000L)
        val second = detector.evaluateTap(
            lastTapElapsedMs = first.nextLastTapElapsedMs,
            currentElapsedMs = 1_320L
        )

        assertTrue(second.triggered)
        assertNull(second.nextLastTapElapsedMs)
    }

    @Test
    fun secondTapAtExactWindowBoundary_triggers() {
        val result = detector.evaluateTap(lastTapElapsedMs = 1_000L, currentElapsedMs = 1_450L)

        assertTrue(result.triggered)
        assertNull(result.nextLastTapElapsedMs)
    }

    @Test
    fun secondTapAfterWindow_doesNotTriggerAndReArms() {
        val result = detector.evaluateTap(lastTapElapsedMs = 1_000L, currentElapsedMs = 1_451L)

        assertFalse(result.triggered)
        assertEquals(1_451L, result.nextLastTapElapsedMs)
    }

    @Test
    fun tripleTapBurst_triggersOnceThenReArms() {
        val t1 = detector.evaluateTap(null, 1_000L)
        val t2 = detector.evaluateTap(t1.nextLastTapElapsedMs, 1_200L)
        val t3 = detector.evaluateTap(t2.nextLastTapElapsedMs, 1_350L)

        assertFalse(t1.triggered)
        assertTrue(t2.triggered)
        assertFalse(t3.triggered)
        assertEquals(1_350L, t3.nextLastTapElapsedMs)
    }

    @Test
    fun negativeDeltaAfterReboot_doesNotTriggerAndReArms() {
        val result = detector.evaluateTap(lastTapElapsedMs = 95_000L, currentElapsedMs = 120L)

        assertFalse(result.triggered)
        assertEquals(120L, result.nextLastTapElapsedMs)
    }
}
