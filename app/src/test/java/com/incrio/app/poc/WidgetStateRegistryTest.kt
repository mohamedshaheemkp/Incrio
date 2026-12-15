package com.incrio.app.poc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetStateRegistryTest {

    @Test
    fun ensureWidget_initializesNewWidgetAtZero() {
        val registry = WidgetStateRegistry()

        val state = registry.ensureWidget(appWidgetId = 44)

        assertEquals(44, state.appWidgetId)
        assertEquals(0, state.count)
        assertEquals(WidgetInstanceState.DEFAULT_LABEL, state.label)
        assertTrue(state.showLabel)
    }

    @Test
    fun doubleTapOnOneWidget_doesNotAffectOtherWidgets() {
        val registry = WidgetStateRegistry(DoubleTapDetector(windowMs = 450L))
        registry.ensureWidget(44)
        registry.ensureWidget(45)

        val tap1 = registry.handleTap(appWidgetId = 44, currentElapsedMs = 1_000L)
        val tap2 = registry.handleTap(appWidgetId = 44, currentElapsedMs = 1_180L)

        assertFalse(tap1.triggered)
        assertTrue(tap2.triggered)
        assertEquals(1, registry.ensureWidget(44).count)
        assertEquals(0, registry.ensureWidget(45).count)
    }

    @Test
    fun alternatingSingleTapsAcrossWidgets_doNotTriggerDoubleTap() {
        val registry = WidgetStateRegistry(DoubleTapDetector(windowMs = 450L))

        val tapA = registry.handleTap(appWidgetId = 44, currentElapsedMs = 1_000L)
        val tapB = registry.handleTap(appWidgetId = 45, currentElapsedMs = 1_120L)

        assertFalse(tapA.triggered)
        assertFalse(tapB.triggered)
        assertEquals(0, registry.ensureWidget(44).count)
        assertEquals(0, registry.ensureWidget(45).count)

        val confirmB = registry.handleTap(appWidgetId = 45, currentElapsedMs = 1_260L)
        assertTrue(confirmB.triggered)
        assertEquals(0, registry.ensureWidget(44).count)
        assertEquals(1, registry.ensureWidget(45).count)
    }

    @Test
    fun labelAndResetMutations_areIsolatedPerWidget() {
        val registry = WidgetStateRegistry()
        registry.handleTap(44, 1_000L)
        registry.handleTap(44, 1_150L)
        registry.handleTap(45, 2_000L)
        registry.handleTap(45, 2_150L)

        registry.updateLabel(44, "  Reading  ")
        registry.toggleLabel(44)
        registry.resetCount(45)

        val w44 = registry.ensureWidget(44)
        val w45 = registry.ensureWidget(45)

        assertEquals(1, w44.count)
        assertEquals("Reading", w44.label)
        assertFalse(w44.showLabel)

        assertEquals(0, w45.count)
        assertEquals(WidgetInstanceState.DEFAULT_LABEL, w45.label)
        assertTrue(w45.showLabel)
    }

    @Test
    fun blankLabel_fallsBackToDefaultLabel() {
        val registry = WidgetStateRegistry()

        val updated = registry.updateLabel(44, "   ")

        assertEquals(WidgetInstanceState.DEFAULT_LABEL, updated.label)
    }

    @Test
    fun removeWidgets_clearsRemovedStateAndTapHistoryOnly() {
        val registry = WidgetStateRegistry()
        registry.handleTap(44, 1_000L)
        registry.handleTap(44, 1_100L)
        registry.handleTap(44, 2_000L) // armed tap on 44
        registry.handleTap(45, 2_050L)
        registry.handleTap(45, 2_150L)

        val removed = registry.removeWidgets(intArrayOf(44))

        assertEquals(listOf(44), removed)
        assertNull(registry.snapshot()[44])
        assertEquals(1, registry.snapshot()[45]?.count)

        // Re-adding 44 starts cleanly at 0 and does not pair with pre-removal tap.
        val afterReAdd = registry.handleTap(44, 2_180L)
        assertFalse(afterReAdd.triggered)
        assertEquals(0, afterReAdd.state.count)
    }

    @Test
    fun hydrate_restoresPersistedWidgetsIndependently() {
        val registry = WidgetStateRegistry()
        registry.hydrate(
            listOf(
                WidgetInstanceState(appWidgetId = 44, count = 12, label = "WORKOUT", showLabel = true),
                WidgetInstanceState(appWidgetId = 45, count = 3, label = "CODING", showLabel = false)
            )
        )

        val snapshot = registry.snapshot()
        assertEquals(12, snapshot[44]?.count)
        assertEquals("WORKOUT", snapshot[44]?.label)
        assertTrue(snapshot[44]?.showLabel == true)

        assertEquals(3, snapshot[45]?.count)
        assertEquals("CODING", snapshot[45]?.label)
        assertFalse(snapshot[45]?.showLabel == true)
    }
}
