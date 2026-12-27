package com.incrio.app.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.incrio.app.IncrioApplication
import com.incrio.app.data.TrackerRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Production widget receiver handling per-widget binding cleanup when instances are removed.
 * Tracker data and activity history remain preserved in Room.
 */
class IncrioWidgetReceiver : GlanceAppWidgetReceiver() {

    override val glanceAppWidget: GlanceAppWidget = IncrioWidget()

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        val scope = (context.applicationContext as? IncrioApplication)?.applicationScope
            ?: CoroutineScope(Dispatchers.IO)
        scope.launch {
            TrackerRepository.getInstance(context).unbindWidgets(appWidgetIds)
        }
    }
}
