package com.incrio.app.domain

import java.time.Instant
import java.time.ZoneId

/**
 * Pure calendar-day rule for Daily vs Frequency trackers.
 * Evaluated strictly on user actions with no background alarms or polling.
 */
object DailyModePolicy {

    fun localDateString(
        epochMs: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        return Instant.ofEpochMilli(epochMs).atZone(zoneId).toLocalDate().toString()
    }

    fun canIncrement(
        mode: CountingMode,
        lastIncrementLocalDate: String?,
        todayLocalDate: String
    ): Boolean {
        return when (mode) {
            CountingMode.FREQUENCY -> true
            CountingMode.DAILY -> lastIncrementLocalDate != todayLocalDate
        }
    }
}
