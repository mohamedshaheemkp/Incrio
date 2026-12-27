package com.incrio.app.poc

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
 * Evaluates widget taps per appWidgetId and refreshes only the affected widget
 * with a subtle LED-like mint dot pulse + settle on confirmed double-taps.
 */
class PocIncrementAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val nowElapsedMs = SystemClock.elapsedRealtime()
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(glanceId)
        val result = TrackerRepository.getInstance(context).handleWidgetTap(
            appWidgetId = appWidgetId,
            currentElapsedMs = nowElapsedMs
        )

        if (!result.incremented) return

        val widget = IncrioPocWidget()
        if (IncrioMotion.isSystemReducedMotion(context)) {
            widget.update(context, glanceId)
            return
        }

        val token = WidgetPulseState.startPulse(appWidgetId)
        widget.update(context, glanceId)
        delay(WidgetPulseState.PULSE_DURATION_MS)
        if (WidgetPulseState.finishPulse(appWidgetId, token)) {
            widget.update(context, glanceId)
        }
    }
}
