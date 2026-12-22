package com.incrio.app.poc

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.incrio.app.IncrioApplication
import com.incrio.app.data.TrackerRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Widget receiver managing per-widget binding cleanup when instances are removed.
 */
class IncrioPocWidgetReceiver : GlanceAppWidgetReceiver() {

    override val glanceAppWidget: GlanceAppWidget = IncrioPocWidget()

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        val scope = (context.applicationContext as? IncrioApplication)?.applicationScope
            ?: CoroutineScope(Dispatchers.IO)
        scope.launch {
            TrackerRepository.getInstance(context).unbindWidgets(appWidgetIds)
        }
    }
}
