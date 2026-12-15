package com.incrio.app.poc

import android.content.Context
import android.os.SystemClock
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.ActionCallback
import com.incrio.app.data.TrackerRepository

/**
 * Evaluates widget taps per appWidgetId and refreshes only the affected widget
 * when a double-tap triggers an increment.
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

        if (result.incremented) {
            IncrioPocWidget().update(context, glanceId)
        }
    }
}
