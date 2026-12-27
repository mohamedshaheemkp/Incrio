package com.incrio.app.widget

/**
 * Pure timing evaluator for widget double-tap detection.
 *
 * No UI update should be dispatched on Tap 1 so launchers do not replace the
 * RemoteViews hierarchy while Tap 2 is in flight.
 */
class DoubleTapDetector(
    val windowMs: Long = DEFAULT_WINDOW_MS
) {
    init {
        require(windowMs > 0L) { "Double-tap window must be positive." }
    }

    data class TapEvaluation(
        val triggered: Boolean,
        val nextLastTapElapsedMs: Long?
    )

    fun evaluateTap(
        lastTapElapsedMs: Long?,
        currentElapsedMs: Long
    ): TapEvaluation {
        if (lastTapElapsedMs == null) {
            return TapEvaluation(
                triggered = false,
                nextLastTapElapsedMs = currentElapsedMs
            )
        }

        val deltaMs = currentElapsedMs - lastTapElapsedMs
        // Negative delta indicates a device reboot reset SystemClock.elapsedRealtime().
        if (deltaMs < 0L || deltaMs > windowMs) {
            return TapEvaluation(
                triggered = false,
                nextLastTapElapsedMs = currentElapsedMs
            )
        }

        return TapEvaluation(
            triggered = true,
            nextLastTapElapsedMs = null
        )
    }

    companion object {
        const val DEFAULT_WINDOW_MS: Long = 450L
    }
}
