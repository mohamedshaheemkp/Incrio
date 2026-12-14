package com.incrio.app

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Baseline JVM unit test verifying Phase 0 test runner configuration.
 */
class BaselineEnvironmentTest {
    @Test
    fun baselineAssertion_passes() {
        assertEquals(4, 2 + 2)
    }
}
