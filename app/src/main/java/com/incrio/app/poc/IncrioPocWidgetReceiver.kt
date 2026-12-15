package com.incrio.app.poc

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.incrio.app.IncrioApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Widget receiver managing per-widget cleanup when instances are removed.
 */
class IncrioPocWidgetReceiver : GlanceAppWidgetReceiver() {

    override val glanceAppWidget: GlanceAppWidget = IncrioPocWidget()

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        // super.onDeleted already acquires goAsync(); avoid a second goAsync() call
        // which returns null on Android and would throw NPE on finish().
        super.onDeleted(context, appWidgetIds)
        val scope = (context.applicationContext as? IncrioApplication)?.applicationScope
            ?: CoroutineScope(Dispatchers.IO)
        scope.launch {
            PocCounterStore.getInstance(context).removeWidgets(appWidgetIds)
        }
    }
}
