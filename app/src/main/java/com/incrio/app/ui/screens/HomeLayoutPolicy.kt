package com.incrio.app.ui.screens

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.min
import com.incrio.app.ui.theme.Layout

internal sealed interface IncrioDestination {
    val depth: Int

    data object Home : IncrioDestination {
        override val depth: Int = 0
    }

    data class TrackerDetail(val trackerId: Long, val appWidgetId: Int? = null) : IncrioDestination {
        override val depth: Int = 1
    }

    data class WidgetSettings(val appWidgetId: Int) : IncrioDestination {
        override val depth: Int = 2
    }

    data class PinHelp(val pinSupported: Boolean) : IncrioDestination {
        override val depth: Int = 2
    }

    data object AppearanceSettings : IncrioDestination {
        override val depth: Int = 1
    }
}

internal data class HomeGridSpec(
    val columns: Int,
    val horizontalMargin: Dp,
    val gap: Dp,
    val containerMaxWidth: Dp
)

internal object HomeLayoutPolicy {

    fun computeGridSpec(
        availableWidth: Dp,
        fontScale: Float = 1f
    ): HomeGridSpec {
        val margin: Dp
        val gap: Dp
        val baseColumns: Int

        when {
            availableWidth >= Layout.Grid.expandedStart -> {
                margin = Layout.Grid.expandedMargin
                gap = Layout.Grid.expandedGap
                baseColumns = 3
            }
            availableWidth >= Layout.Grid.mediumStart -> {
                margin = Layout.Grid.mediumMargin
                gap = Layout.Grid.mediumGap
                baseColumns = 2
            }
            else -> {
                margin = Layout.Grid.compactMargin
                gap = Layout.Grid.compactGap
                baseColumns = 1
            }
        }

        val cappedWidth = min(availableWidth, Layout.Grid.maxWidth)
        val innerWidth = (cappedWidth - margin * 2).coerceAtLeast(Layout.Size.cardMin)
        val fontCappedColumns = if (fontScale >= 1.5f) baseColumns.coerceAtMost(1) else baseColumns

        var columns = fontCappedColumns
        while (columns > 1) {
            val cardWidth = (innerWidth - gap * (columns - 1)) / columns
            if (cardWidth >= Layout.Size.cardMin) break
            columns--
        }

        return HomeGridSpec(
            columns = columns,
            horizontalMargin = margin,
            gap = gap,
            containerMaxWidth = Layout.Grid.maxWidth
        )
    }
}
