package com.incrio.app.widget

import android.app.UiModeManager
import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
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
import androidx.glance.layout.ContentScale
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
import com.incrio.app.poc.CheckPlacement
import com.incrio.app.poc.DotMatrixGlyphs
import com.incrio.app.poc.DotMatrixRenderer
import com.incrio.app.poc.WidgetLayoutPolicy
import com.incrio.app.poc.WidgetLayoutSpec
import com.incrio.app.ui.theme.AppearancePolicy
import com.incrio.app.ui.theme.Layout
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * Lightweight per-widget pulse token tracker for subtle LED-like feedback on confirmed double-taps.
 * Ensures rapid taps never let a stale settle frame override a newer increment.
 */
internal object WidgetPulseState {
    const val PULSE_DURATION_MS = 150L
    const val PULSE_DOT_FILL_RATIO = 0.85f
    val PULSE_COLOR_DARK = Color(0xFFC8FBE3)
    val PULSE_COLOR_LIGHT = Color(0xFF16793B)

    private val sequence = AtomicLong(0L)
    private val activeTokens = ConcurrentHashMap<Int, Long>()

    fun startPulse(appWidgetId: Int): Long {
        val token = sequence.incrementAndGet()
        activeTokens[appWidgetId] = token
        return token
    }

    fun finishPulse(appWidgetId: Int, token: Long): Boolean {
        return activeTokens.remove(appWidgetId, token)
    }

    fun isPulsing(appWidgetId: Int): Boolean = activeTokens.containsKey(appWidgetId)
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
        val presetPalette = WidgetThemePresets.resolve(
            themeId = row.themeId,
            contrast = resolvedContrast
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

        val isPulsing = WidgetPulseState.isPulsing(row.appWidgetId)
        val bitmapProvider = if (spec.useTextFallback) {
            null
        } else {
            val digitMaskBitmap = DotMatrixRenderer.renderCounter(
                value = row.count,
                dotColor = AndroidColor.WHITE,
                dotFillRatio = if (isPulsing) WidgetPulseState.PULSE_DOT_FILL_RATIO else DotMatrixGlyphs.DOT_FILL_RATIO
            )
            ImageProvider(digitMaskBitmap)
        }

        val isLightSurface = presetPalette.id == WidgetThemePresets.PAPER_ID
        val countProvider = if (isPulsing) {
            val pulseColor = if (isLightSurface) WidgetPulseState.PULSE_COLOR_LIGHT else WidgetPulseState.PULSE_COLOR_DARK
            ColorProvider(day = pulseColor, night = pulseColor)
        } else {
            ColorProvider(day = presetPalette.count, night = presetPalette.count)
        }

        WidgetContent(
            row = row,
            spec = spec,
            isDoneToday = isDoneToday,
            bitmapProvider = bitmapProvider,
            surfaceColor = ColorProvider(day = presetPalette.surface, night = presetPalette.surface),
            labelColor = ColorProvider(day = presetPalette.label, night = presetPalette.label),
            doneColor = ColorProvider(day = presetPalette.doneAccent, night = presetPalette.doneAccent),
            counterColor = countProvider
        )
    }

    @Composable
    private fun WidgetContent(
        row: BoundWidgetRow,
        spec: WidgetLayoutSpec,
        isDoneToday: Boolean,
        bitmapProvider: ImageProvider?,
        surfaceColor: GlanceColorProvider,
        labelColor: GlanceColorProvider,
        doneColor: GlanceColorProvider,
        counterColor: GlanceColorProvider
    ) {
        val displayLabel = row.trackerName.uppercase()
        val modeText = when {
            isDoneToday -> "DONE TODAY"
            row.mode == CountingMode.DAILY -> "DAILY"
            else -> "FREQUENCY"
        }
        val statusColor = if (isDoneToday) doneColor else labelColor
        val description = buildString {
            append(displayLabel)
            append(", ")
            append(if (row.mode == CountingMode.DAILY) "Daily" else "Frequency")
            append(", count ")
            append(row.count)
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

                if (spec.useTextFallback || bitmapProvider == null) {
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
                    Image(
                        provider = bitmapProvider,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        colorFilter = ColorFilter.tint(counterColor),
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
