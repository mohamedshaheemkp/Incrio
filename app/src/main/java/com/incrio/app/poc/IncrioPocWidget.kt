package com.incrio.app.poc

import android.content.Context
import android.graphics.Color as AndroidColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontFamily
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider

/**
 * Multi-instance Phase 1 PoC widget.
 * Observes state scoped strictly to its own appWidgetId so updates on one widget
 * never recompose unrelated widget instances.
 */
class IncrioPocWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(
            COMPACT_SIZE,
            WIDE_SIZE,
            SQUARE_SIZE
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        if (appWidgetId <= 0) {
            // Pin preview uses a non-persisted ID (0); render default state without storing it.
            val previewState = WidgetInstanceState(appWidgetId = 0)
            provideContent {
                RenderWidget(state = previewState)
            }
            return
        }

        val store = PocCounterStore.getInstance(context)
        val initialState = store.getOrInitWidget(appWidgetId)

        provideContent {
            val widgetState by store.flowForWidget(appWidgetId).collectAsState(initial = initialState)
            RenderWidget(state = widgetState)
        }
    }

    @Composable
    private fun RenderWidget(state: WidgetInstanceState) {
        val size = LocalSize.current
        val isCompact = size.width < 130.dp && size.height < 130.dp
        val isSquareLarge = size.height >= 130.dp
        val digitBitmap = DotMatrixRenderer.renderCounter(
            value = state.count,
            dotColor = DOT_COLOR_INT
        )

        PocWidgetContent(
            state = state,
            showLabel = state.showLabel && !isCompact,
            showSubtitle = state.showLabel && isSquareLarge,
            bitmapProvider = ImageProvider(digitBitmap),
            isCompact = isCompact
        )
    }

    @Composable
    private fun PocWidgetContent(
        state: WidgetInstanceState,
        showLabel: Boolean,
        showSubtitle: Boolean,
        bitmapProvider: ImageProvider,
        isCompact: Boolean
    ) {
        val displayLabel = state.label.uppercase()
        val description = "$displayLabel, count ${state.count}. Double tap to increment."
        val paddingDp = if (isCompact) 10.dp else 14.dp

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(BACKGROUND_COLOR))
                .cornerRadius(24.dp)
                .semantics { contentDescription = description }
                .clickable(actionRunCallback<PocIncrementAction>())
                .padding(paddingDp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (showLabel) {
                    Text(
                        text = displayLabel,
                        style = TextStyle(
                            color = ColorProvider(LABEL_COLOR),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            textAlign = TextAlign.Center
                        ),
                        maxLines = 1
                    )
                    Spacer(modifier = GlanceModifier.height(6.dp))
                }

                Image(
                    provider = bitmapProvider,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .height(if (isCompact) 42.dp else 64.dp)
                )

                if (showSubtitle) {
                    Spacer(modifier = GlanceModifier.height(6.dp))
                    Text(
                        text = "TIMES DONE",
                        style = TextStyle(
                            color = ColorProvider(LABEL_COLOR),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            textAlign = TextAlign.Center
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }

    private companion object {
        val COMPACT_SIZE = DpSize(96.dp, 96.dp)
        val WIDE_SIZE = DpSize(190.dp, 96.dp)
        val SQUARE_SIZE = DpSize(190.dp, 190.dp)

        val BACKGROUND_COLOR = Color(0xFF111113)
        val LABEL_COLOR = Color(0xFF9A9AA0)
        const val DOT_COLOR_INT: Int = AndroidColor.WHITE
    }
}
