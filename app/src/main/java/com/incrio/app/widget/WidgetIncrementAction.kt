package com.incrio.app.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.ActionCallback
import com.incrio.app.R
import com.incrio.app.data.TrackerRepository
import com.incrio.app.data.prefs.AppPreferencesStore
import com.incrio.app.domain.CountingMode
import com.incrio.app.domain.DailyModePolicy
import com.incrio.app.ui.theme.IncrioMotion
import kotlinx.coroutines.delay

/**
 * Evaluates widget taps per appWidgetId and plays a smooth diagonal dot-matrix wave
 * on confirmed double-taps using partial RemoteViews updates to avoid full Glance rebuilds.
 */
class WidgetIncrementAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val nowElapsedMs = SystemClock.elapsedRealtime()
        val glanceManager = GlanceAppWidgetManager(context)
        val appWidgetId = glanceManager.getAppWidgetId(glanceId)
        val repository = TrackerRepository.getInstance(context)
        val result = repository.handleWidgetTap(
            appWidgetId = appWidgetId,
            currentElapsedMs = nowElapsedMs
        )

        if (!result.incremented) return
        val row = result.widgetState ?: return

        val widget = IncrioWidget()
        val siblingWidgetIds = repository.getWidgetIdsForTracker(row.trackerId)
            .filter { it != appWidgetId }

        if (IncrioMotion.isSystemReducedMotion(context)) {
            widget.update(context, glanceId)
            siblingWidgetIds.forEach { wid ->
                runCatching { glanceManager.getGlanceIdBy(wid) }.getOrNull()?.let { widget.update(context, it) }
            }
            return
        }

        val oldCount = result.previousCount ?: (row.count - 1).coerceAtLeast(0)
        val todayLocalDate = DailyModePolicy.localDateString(System.currentTimeMillis())
        val isDoneAccent = row.mode == CountingMode.DAILY &&
            !DailyModePolicy.canIncrement(row.mode, row.lastIncrementLocalDate, todayLocalDate)

        val prefs = AppPreferencesStore.getInstance(context).currentPreferences()
        val palette = WidgetWaveState.resolvePalette(context, row.themeId, prefs)
        val isLightSurface = palette.id == WidgetThemePresets.PAPER_ID
        val baseColor = palette.count.toArgb()
        val crestColor = when {
            isDoneAccent -> palette.doneAccent
            isLightSurface -> WidgetWaveState.CREST_COLOR_LIGHT
            else -> WidgetWaveState.CREST_COLOR_DARK
        }.toArgb()

        val appWidgetManager = AppWidgetManager.getInstance(context)
        val token = WidgetWaveState.startWave(
            appWidgetId = appWidgetId,
            oldCount = oldCount,
            newCount = row.count,
            isDoneAccent = isDoneAccent
        )

        // Update sibling widgets immediately so multi-widget bindings stay in sync.
        siblingWidgetIds.forEach { wid ->
            runCatching { glanceManager.getGlanceIdBy(wid) }.getOrNull()?.let { widget.update(context, it) }
        }

        // Push compact intermediate wave frames directly into the counter ImageView slot.
        // Works across all responsive buckets (1x1, 2x1, 2x2, 4x2) without full Glance rebuilds.
        for (step in 1 until DotMatrixWave.WIDGET_STEPS) {
            val progress = step.toFloat() / DotMatrixWave.WIDGET_STEPS.toFloat()
            if (!WidgetWaveState.updateProgress(appWidgetId, token, progress)) {
                return
            }
            val bitmap = DotMatrixRenderer.renderWaveFrame(
                oldValue = oldCount,
                newValue = row.count,
                progress = progress,
                baseColor = baseColor,
                crestColor = crestColor,
                isDoneAccent = isDoneAccent
            )
            val partial = RemoteViews(context.packageName, R.layout.widget_counter_slot).apply {
                setImageViewBitmap(R.id.widget_counter_image, bitmap)
            }
            runCatching {
                appWidgetManager.partiallyUpdateAppWidget(appWidgetId, partial)
            }
            delay(DotMatrixWave.WIDGET_FRAME_DELAY_MS)
        }

        if (WidgetWaveState.finishWave(appWidgetId, token)) {
            widget.update(context, glanceId)
        }
    }
}
