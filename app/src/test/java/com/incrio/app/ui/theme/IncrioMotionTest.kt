package com.incrio.app.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IncrioMotionTest {

    @Test
    fun durationMs_collapsesToInstantUnderReducedMotion() {
        assertEquals(0, IncrioMotion.INSTANT_MS)
        assertEquals(IncrioMotion.NAV_MS, IncrioMotion.durationMs(IncrioMotion.NAV_MS, reducedMotion = false))
        assertEquals(0, IncrioMotion.durationMs(IncrioMotion.NAV_MS, reducedMotion = true))
        assertEquals(0, IncrioMotion.durationMs(IncrioMotion.FADE_MS, reducedMotion = true))
    }

    @Test
    fun emphasizedDecel_matchesBoundaryAndFastOutCurve() {
        assertEquals(0f, IncrioMotion.emphasizedDecel.transform(0f), 0.0001f)
        assertEquals(1f, IncrioMotion.emphasizedDecel.transform(1f), 0.0001f)
        assertTrue(IncrioMotion.emphasizedDecel.transform(0.2f) > 0.4f)
    }
}
