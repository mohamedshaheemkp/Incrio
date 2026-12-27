package com.incrio.app.widget

import android.content.Context
import android.os.SystemClock
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.ActionCallback
import com.incrio.app.data.TrackerRepository
import com.incrio.app.ui.theme.IncrioMotion
import kotlinx.coroutines.delay

/**
 * Evaluates widget taps per appWidgetId and refreshes only the affected widget(s)
 * with a subtle LED-like dot pulse + settle on confirmed double-taps.
 */
class WidgetIncrementAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val nowElapsedMs = SystemClock.elapsedRealtime()
        val manager = GlanceAppWidgetManager(context)
        val appWidgetId = manager.getAppWidgetId(glanceId)
        val repository = TrackerRepository.getInstance(context)
        val result = repository.handleWidgetTap(
            appWidgetId = appWidgetId,
            currentElapsedMs = nowElapsedMs
        )

        if (!result.incremented) return

        val widget = IncrioWidget()
        val siblingWidgetIds = result.widgetState?.let { row ->
            repository.getWidgetIdsForTracker(row.trackerId).filter { it != appWidgetId }
        }.orEmpty()

        if (IncrioMotion.isSystemReducedMotion(context)) {
            widget.update(context, glanceId)
            siblingWidgetIds.forEach { wid ->
                runCatching { manager.getGlanceIdBy(wid) }.getOrNull()?.let { widget.update(context, it) }
            }
            return
        }

        val token = WidgetPulseState.startPulse(appWidgetId)
        widget.update(context, glanceId)
        siblingWidgetIds.forEach { wid ->
            runCatching { manager.getGlanceIdBy(wid) }.getOrNull()?.let { widget.update(context, it) }
        }
        delay(WidgetPulseState.PULSE_DURATION_MS)
        if (WidgetPulseState.finishPulse(appWidgetId, token)) {
            widget.update(context, glanceId)
        }
    }
}
