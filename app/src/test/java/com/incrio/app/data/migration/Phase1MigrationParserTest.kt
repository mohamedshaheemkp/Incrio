package com.incrio.app.data.migration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase1MigrationParserTest {

    @Test
    fun parse_extractsValidWidgetsAndIgnoresPreviewIdZero() {
        val entries: Map<String, Any?> = mapOf(
            "w_0_count" to 99,
            "w_44_count" to 14,
            "w_44_label" to "  Workout ",
            "w_44_show_label" to false,
            "w_45_count" to -3,
            "w_45_label" to "   ",
            "unrelated_key" to "ignored"
        )

        val records = Phase1MigrationParser.parse(entries)

        assertEquals(2, records.size)
        assertEquals(44, records[0].appWidgetId)
        assertEquals(14, records[0].count)
        assertEquals("Workout", records[0].label)
        assertFalse(records[0].showLabel)

        assertEquals(45, records[1].appWidgetId)
        assertEquals(0, records[1].count)
        assertEquals("FOCUS", records[1].label)
        assertTrue(records[1].showLabel)
    }
}
