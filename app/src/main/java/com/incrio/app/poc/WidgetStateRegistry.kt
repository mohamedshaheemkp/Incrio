package com.incrio.app.poc

/**
 * Pure-Kotlin per-widget state and double-tap registry.
 * Keeps counter state, labels, settings, and tap timestamps strictly isolated
 * per appWidgetId so unit tests can verify isolation without Android dependencies.
 */
data class WidgetInstanceState(
    val appWidgetId: Int,
    val count: Int = 0,
    val label: String = DEFAULT_LABEL,
    val showLabel: Boolean = true
) {
    companion object {
        const val DEFAULT_LABEL = "FOCUS"
    }
}

data class WidgetTapOutcome(
    val state: WidgetInstanceState,
    val triggered: Boolean,
    val deltaMs: Long?
)

class WidgetStateRegistry(
    private val detector: DoubleTapDetector = DoubleTapDetector()
) {
    private val states = LinkedHashMap<Int, WidgetInstanceState>()
    private val lastTapElapsedMs = HashMap<Int, Long>()

    fun hydrate(initialWidgets: Collection<WidgetInstanceState>) {
        states.clear()
        lastTapElapsedMs.clear()
        initialWidgets.forEach { states[it.appWidgetId] = it }
    }

    fun ensureWidget(appWidgetId: Int): WidgetInstanceState {
        return states.getOrPut(appWidgetId) { WidgetInstanceState(appWidgetId = appWidgetId) }
    }

    fun snapshot(): Map<Int, WidgetInstanceState> = LinkedHashMap(states)

    fun handleTap(appWidgetId: Int, currentElapsedMs: Long): WidgetTapOutcome {
        val current = ensureWidget(appWidgetId)
        val previousTap = lastTapElapsedMs[appWidgetId]
        val deltaMs = previousTap?.let { currentElapsedMs - it }
        val evaluation = detector.evaluateTap(
            lastTapElapsedMs = previousTap,
            currentElapsedMs = currentElapsedMs
        )

        if (evaluation.nextLastTapElapsedMs != null) {
            lastTapElapsedMs[appWidgetId] = evaluation.nextLastTapElapsedMs
        } else {
            lastTapElapsedMs.remove(appWidgetId)
        }

        val updated = if (evaluation.triggered) {
            current.copy(count = current.count + 1).also { states[appWidgetId] = it }
        } else {
            current
        }

        return WidgetTapOutcome(
            state = updated,
            triggered = evaluation.triggered,
            deltaMs = deltaMs
        )
    }

    fun resetCount(appWidgetId: Int): WidgetInstanceState {
        lastTapElapsedMs.remove(appWidgetId)
        return ensureWidget(appWidgetId).copy(count = 0).also { states[appWidgetId] = it }
    }

    fun toggleLabel(appWidgetId: Int): WidgetInstanceState {
        val current = ensureWidget(appWidgetId)
        return current.copy(showLabel = !current.showLabel).also { states[appWidgetId] = it }
    }

    fun updateLabel(appWidgetId: Int, label: String): WidgetInstanceState {
        val sanitized = label.trim().ifEmpty { WidgetInstanceState.DEFAULT_LABEL }
        return ensureWidget(appWidgetId).copy(label = sanitized).also { states[appWidgetId] = it }
    }

    fun removeWidgets(appWidgetIds: IntArray): List<Int> {
        val removed = ArrayList<Int>(appWidgetIds.size)
        appWidgetIds.forEach { id ->
            lastTapElapsedMs.remove(id)
            if (states.remove(id) != null) {
                removed.add(id)
            }
        }
        return removed
    }
}
