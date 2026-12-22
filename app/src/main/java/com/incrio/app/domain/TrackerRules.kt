package com.incrio.app.domain

import kotlin.math.max

/**
 * Pure domain state transitions for tracker counters and history deltas.
 */
object TrackerRules {

    const val DEFAULT_TRACKER_NAME = "FOCUS"
    const val DEFAULT_THEME_ID = "obsidian_chalk"

    data class IncrementOutcome(
        val applied: Boolean,
        val newCount: Int,
        val newLastIncrementLocalDate: String?
    )

    data class MutationOutcome(
        val applied: Boolean,
        val newCount: Int,
        val delta: Int,
        val newLastIncrementLocalDate: String?
    )

    fun sanitizeName(raw: String): String {
        return raw.trim().ifEmpty { DEFAULT_TRACKER_NAME }
    }

    fun applyIncrement(
        currentCount: Int,
        mode: CountingMode,
        lastIncrementLocalDate: String?,
        todayLocalDate: String
    ): IncrementOutcome {
        if (!DailyModePolicy.canIncrement(mode, lastIncrementLocalDate, todayLocalDate)) {
            return IncrementOutcome(
                applied = false,
                newCount = currentCount,
                newLastIncrementLocalDate = lastIncrementLocalDate
            )
        }
        return IncrementOutcome(
            applied = true,
            newCount = max(0, currentCount) + 1,
            newLastIncrementLocalDate = todayLocalDate
        )
    }

    fun applyUndo(
        currentCount: Int,
        mode: CountingMode,
        lastIncrementLocalDate: String?,
        todayLocalDate: String,
        previousActiveIncrementDate: String?
    ): MutationOutcome {
        if (currentCount <= 0) {
            return MutationOutcome(
                applied = false,
                newCount = 0,
                delta = 0,
                newLastIncrementLocalDate = lastIncrementLocalDate
            )
        }
        val nextCount = currentCount - 1
        val nextDailyDate = if (mode == CountingMode.DAILY && lastIncrementLocalDate == todayLocalDate) {
            previousActiveIncrementDate
        } else {
            lastIncrementLocalDate
        }
        return MutationOutcome(
            applied = true,
            newCount = nextCount,
            delta = -1,
            newLastIncrementLocalDate = nextDailyDate
        )
    }

    fun applyReset(
        currentCount: Int,
        lastIncrementLocalDate: String?
    ): MutationOutcome {
        if (currentCount == 0 && lastIncrementLocalDate == null) {
            return MutationOutcome(
                applied = false,
                newCount = 0,
                delta = 0,
                newLastIncrementLocalDate = null
            )
        }
        val safeCurrent = max(0, currentCount)
        return MutationOutcome(
            applied = true,
            newCount = 0,
            delta = -safeCurrent,
            newLastIncrementLocalDate = null
        )
    }

    fun applyManualEdit(
        currentCount: Int,
        requestedCount: Int,
        lastIncrementLocalDate: String?
    ): MutationOutcome {
        val safeNew = max(0, requestedCount)
        val safeCurrent = max(0, currentCount)
        if (safeNew == safeCurrent) {
            return MutationOutcome(
                applied = false,
                newCount = safeCurrent,
                delta = 0,
                newLastIncrementLocalDate = lastIncrementLocalDate
            )
        }
        return MutationOutcome(
            applied = true,
            newCount = safeNew,
            delta = safeNew - safeCurrent,
            newLastIncrementLocalDate = lastIncrementLocalDate
        )
    }
}
