package com.incrio.app.poc

import android.content.Context
import android.os.SystemClock
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.ActionCallback

/**
 * Evaluates widget taps per appWidgetId and refreshes only the tapped widget
 * when a double-tap is confirmed.
 */
class PocIncrementAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val nowElapsedMs = SystemClock.elapsedRealtime()
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(glanceId)
        val outcome = PocCounterStore.getInstance(context).handleTap(
            appWidgetId = appWidgetId,
            currentElapsedMs = nowElapsedMs
        )

        if (outcome.triggered) {
            IncrioPocWidget().update(context, glanceId)
        }
    }
}
