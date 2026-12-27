package com.incrio.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackerValidationTest {

    @Test
    fun validateName_rejectsBlankAndOverLimitAndAcceptsValidNames() {
        assertNotNull(TrackerValidation.validateName(""))
        assertNotNull(TrackerValidation.validateName("   "))
        assertNotNull(TrackerValidation.validateName("A".repeat(TrackerValidation.MAX_NAME_LENGTH + 1)))
        assertNull(TrackerValidation.validateName("Workout"))
        assertNull(TrackerValidation.validateName("  Reading  "))
        assertNull(TrackerValidation.validateName("A".repeat(TrackerValidation.MAX_NAME_LENGTH)))
    }

    @Test
    fun parseManualCount_parsesNonNegativeIntegersAndRejectsInvalidInput() {
        assertEquals(0, TrackerValidation.parseManualCount("0").getOrThrow())
        assertEquals(42, TrackerValidation.parseManualCount(" 42 ").getOrThrow())
        assertEquals(TrackerValidation.MAX_COUNT, TrackerValidation.parseManualCount(TrackerValidation.MAX_COUNT.toString()).getOrThrow())
        assertTrue(TrackerValidation.parseManualCount("").isFailure)
        assertTrue(TrackerValidation.parseManualCount("-1").isFailure)
        assertTrue(TrackerValidation.parseManualCount("12.5").isFailure)
        assertTrue(TrackerValidation.parseManualCount("abc").isFailure)
        assertTrue(TrackerValidation.parseManualCount((TrackerValidation.MAX_COUNT + 1).toString()).isFailure)
    }
}
