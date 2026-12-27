package com.incrio.app.widget

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider as GlanceColorProvider
import com.incrio.app.R
import com.incrio.app.data.TrackerRepository
import com.incrio.app.data.local.BoundWidgetRow
import com.incrio.app.data.prefs.AppPreferences
import com.incrio.app.data.prefs.AppPreferencesStore
import com.incrio.app.domain.CountingMode
import com.incrio.app.domain.DailyModePolicy
import com.incrio.app.domain.TrackerRules
import com.incrio.app.ui.theme.AppearancePolicy
import com.incrio.app.ui.theme.Layout
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * Lightweight per-widget wave state tracker for diagonal dot-matrix sweep transitions.
 * Ensures rapid double-taps immediately supersede stale frames and active Glance sessions
 * never overwrite an in-progress wave with a resting bitmap mid-animation.
 */
internal object WidgetWaveState {
    val CREST_COLOR_DARK = Color(0xFFC8FBE3)
    val CREST_COLOR_LIGHT = Color(0xFF16793B)

    data class ActiveWave(
        val token: Long,
        val oldCount: Int,
        val newCount: Int,
        val progress: Float,
        val isDoneAccent: Boolean
    )

    private val sequence = AtomicLong(0L)
    private val activeWaves = ConcurrentHashMap<Int, ActiveWave>()

    fun startWave(
        appWidgetId: Int,
        oldCount: Int,
        newCount: Int,
        isDoneAccent: Boolean
    ): Long {
        val token = sequence.incrementAndGet()
        activeWaves[appWidgetId] = ActiveWave(
            token = token,
            oldCount = oldCount,
            newCount = newCount,
            progress = 0f,
            isDoneAccent = isDoneAccent
        )
        return token
    }

    fun updateProgress(appWidgetId: Int, token: Long, progress: Float): Boolean {
        val current = activeWaves[appWidgetId] ?: return false
        if (current.token != token) return false
        return activeWaves.replace(appWidgetId, current, current.copy(progress = progress))
    }

    fun finishWave(appWidgetId: Int, token: Long): Boolean {
        val current = activeWaves[appWidgetId] ?: return false
        if (current.token != token) return false
        return activeWaves.remove(appWidgetId, current)
    }

    fun currentWave(appWidgetId: Int): ActiveWave? = activeWaves[appWidgetId]

    fun resolvePalette(
        context: Context,
        themeId: String?,
        prefs: AppPreferences
    ): WidgetThemePalette {
        val systemContrast = if (Build.VERSION.SDK_INT >= 34) {
            (context.getSystemService(UiModeManager::class.java)?.contrast ?: 0f) > 0f
        } else {
            false
        }
        val resolvedContrast = AppearancePolicy.resolve(
            themePreference = prefs.themePreference,
            contrastPreference = prefs.contrastPreference,
            systemDark = true,
            systemContrast = systemContrast
        ).contrast
        return WidgetThemePresets.resolve(themeId = themeId, contrast = resolvedContrast)
    }
}

/**
 * Production home-screen Glance widget backed by Room via TrackerRepository.
 * Read-only in provideGlance so canceling APPWIDGET_CONFIGURE leaves zero orphan DB rows.
 */
class IncrioWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(
            COMPACT_SIZE,
            WIDE_SIZE,
            SQUARE_SIZE,
            BANNER_SIZE
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefsStore = AppPreferencesStore.getInstance(context)
        val initialPrefs = prefsStore.currentPreferences()
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)

        if (appWidgetId <= 0) {
            val previewRow = previewRow(appWidgetId = 0)
            provideContent {
                val prefs by prefsStore.preferences.collectAsState(initial = initialPrefs)
                RenderWidget(row = previewRow, prefs = prefs)
            }
            return
        }

        val repository = TrackerRepository.getInstance(context)
        val initialRow = repository.getBoundWidgetOrNull(appWidgetId) ?: previewRow(appWidgetId)

        provideContent {
            val widgetRow by repository.flowForWidget(appWidgetId).collectAsState(initial = initialRow)
            val prefs by prefsStore.preferences.collectAsState(initial = initialPrefs)
            RenderWidget(row = widgetRow, prefs = prefs)
        }
    }

    @Composable
    private fun RenderWidget(
        row: BoundWidgetRow,
        prefs: AppPreferences
    ) {
        val context = LocalContext.current
        val size = LocalSize.current
        val config = context.resources.configuration
        val presetPalette = WidgetWaveState.resolvePalette(
            context = context,
            themeId = row.themeId,
            prefs = prefs
        )

        val todayLocalDate = DailyModePolicy.localDateString(System.currentTimeMillis())
        val isDoneToday = row.mode == CountingMode.DAILY &&
            !DailyModePolicy.canIncrement(row.mode, row.lastIncrementLocalDate, todayLocalDate)

        val spec = WidgetLayoutPolicy.compute(
            size = size,
            count = row.count,
            showLabel = row.showLabel,
            isDoneToday = isDoneToday,
            fontScale = config.fontScale
        )

        val isLightSurface = presetPalette.id == WidgetThemePresets.PAPER_ID
        val activeWave = WidgetWaveState.currentWave(row.appWidgetId)
        val counterRemoteViews = if (spec.useTextFallback) {
            null
        } else {
            val bitmap = if (activeWave != null) {
                val crestColor = when {
                    activeWave.isDoneAccent -> presetPalette.doneAccent
                    isLightSurface -> WidgetWaveState.CREST_COLOR_LIGHT
                    else -> WidgetWaveState.CREST_COLOR_DARK
                }
                DotMatrixRenderer.renderWaveFrame(
                    oldValue = activeWave.oldCount,
                    newValue = activeWave.newCount,
                    progress = activeWave.progress,
                    baseColor = presetPalette.count.toArgb(),
                    crestColor = crestColor.toArgb(),
                    isLightSurface = isLightSurface,
                    isDoneAccent = activeWave.isDoneAccent
                )
            } else {
                DotMatrixRenderer.renderCounter(
                    value = row.count,
                    dotColor = presetPalette.count.toArgb(),
                    showSocketBed = true,
                    isLightSurface = isLightSurface
                )
            }
            RemoteViews(context.packageName, R.layout.widget_counter_slot).apply {
                setImageViewBitmap(R.id.widget_counter_image, bitmap)
            }
        }

        WidgetContent(
            spec = spec,
            displayLabel = row.trackerName.uppercase(),
            mode = row.mode,
            count = row.count,
            isDoneToday = isDoneToday,
            counterRemoteViews = counterRemoteViews,
            surfaceColor = ColorProvider(day = presetPalette.surface, night = presetPalette.surface),
            labelColor = ColorProvider(day = presetPalette.label, night = presetPalette.label),
            doneColor = ColorProvider(day = presetPalette.doneAccent, night = presetPalette.doneAccent),
            counterColor = ColorProvider(day = presetPalette.count, night = presetPalette.count)
        )
    }

    @Composable
    private fun WidgetContent(
        spec: WidgetLayoutSpec,
        displayLabel: String,
        mode: CountingMode,
        count: Int,
        isDoneToday: Boolean,
        counterRemoteViews: RemoteViews?,
        surfaceColor: GlanceColorProvider,
        labelColor: GlanceColorProvider,
        doneColor: GlanceColorProvider,
        counterColor: GlanceColorProvider
    ) {
        val modeText = when {
            isDoneToday -> "DONE TODAY"
            mode == CountingMode.DAILY -> "DAILY"
            else -> "FREQUENCY"
        }
        val statusColor = if (isDoneToday) doneColor else labelColor
        val description = buildString {
            append(displayLabel)
            append(", ")
            append(if (mode == CountingMode.DAILY) "Daily" else "Frequency")
            append(", count ")
            append(count)
            if (isDoneToday) {
                append(", done today.")
            } else {
                append(". Double tap to increment.")
            }
        }

        val cornerModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            GlanceModifier.cornerRadius(android.R.dimen.system_app_widget_background_radius)
        } else {
            GlanceModifier.cornerRadius(Layout.Widget.fallbackRadius)
        }

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .background(surfaceColor)
                .then(cornerModifier)
                .semantics { contentDescription = description }
                .clickable(actionRunCallback<WidgetIncrementAction>())
                .padding(spec.paddingDp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (spec.showActivityLabel) {
                    val checkOnLabel = spec.checkPlacement == CheckPlacement.LabelRow
                    CaptionRow(
                        text = displayLabel,
                        withCheck = checkOnLabel,
                        textColor = labelColor,
                        checkColor = doneColor
                    )
                    Spacer(modifier = GlanceModifier.height(spec.gapDp))
                }

                if (spec.useTextFallback || counterRemoteViews == null) {
                    Text(
                        text = spec.fallbackText,
                        style = TextStyle(
                            color = counterColor,
                            fontSize = spec.fallbackFontSp.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        ),
                        maxLines = 1
                    )
                } else {
                    AndroidRemoteViews(
                        remoteViews = counterRemoteViews,
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .height(spec.counterHeightDp)
                    )
                }

                if (spec.showModeRow) {
                    Spacer(modifier = GlanceModifier.height(spec.gapDp))
                    CaptionRow(
                        text = modeText,
                        withCheck = spec.checkPlacement == CheckPlacement.ModeRow,
                        textColor = statusColor,
                        checkColor = doneColor
                    )
                } else if (spec.checkPlacement == CheckPlacement.Standalone) {
                    Spacer(modifier = GlanceModifier.height(spec.gapDp))
                    Image(
                        provider = ImageProvider(R.drawable.ic_check),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(doneColor),
                        modifier = GlanceModifier.size(Layout.Icon.inline)
                    )
                }
            }
        }
    }

    @Composable
    private fun CaptionRow(
        text: String,
        withCheck: Boolean,
        textColor: GlanceColorProvider,
        checkColor: GlanceColorProvider
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (withCheck) {
                Image(
                    provider = ImageProvider(R.drawable.ic_check),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(checkColor),
                    modifier = GlanceModifier.size(Layout.Icon.inline)
                )
                Spacer(modifier = GlanceModifier.width(Layout.Space.xxs))
            }
            Text(
                text = text,
                style = TextStyle(
                    color = textColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                ),
                maxLines = 1
            )
        }
    }

    private fun previewRow(appWidgetId: Int) = BoundWidgetRow(
        appWidgetId = appWidgetId,
        trackerId = 0L,
        trackerName = TrackerRules.DEFAULT_TRACKER_NAME,
        mode = CountingMode.FREQUENCY,
        count = 0,
        lastIncrementLocalDate = null,
        themeId = TrackerRules.DEFAULT_THEME_ID,
        showLabel = true
    )

    private companion object {
        val COMPACT_SIZE = DpSize(Layout.Widget.short, Layout.Widget.short)
        val WIDE_SIZE = DpSize(Layout.Widget.long, Layout.Widget.short)
        val SQUARE_SIZE = DpSize(Layout.Widget.long, Layout.Widget.long)
        val BANNER_SIZE = DpSize(310.dp, 110.dp)
    }
}
