package com.incrio.app.ui.screens

import androidx.compose.ui.unit.dp
import com.incrio.app.ui.theme.Layout
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeLayoutPolicyTest {

    @Test
    fun compactWidth_usesSingleColumnAndCompactSpacing() {
        val spec = HomeLayoutPolicy.computeGridSpec(availableWidth = 390.dp)
        assertEquals(1, spec.columns)
        assertEquals(Layout.Grid.compactMargin, spec.horizontalMargin)
        assertEquals(Layout.Grid.compactGap, spec.gap)
    }

    @Test
    fun mediumWidth_usesTwoColumnsWhenCardsFitMinimumWidth() {
        val spec = HomeLayoutPolicy.computeGridSpec(availableWidth = 600.dp)
        assertEquals(2, spec.columns)
        assertEquals(Layout.Grid.mediumMargin, spec.horizontalMargin)
        assertEquals(Layout.Grid.mediumGap, spec.gap)
    }

    @Test
    fun expandedWidth_usesThreeColumnsAndCapsGridAt1200Dp() {
        val spec = HomeLayoutPolicy.computeGridSpec(availableWidth = 1400.dp)
        assertEquals(3, spec.columns)
        assertEquals(Layout.Grid.expandedMargin, spec.horizontalMargin)
        assertEquals(Layout.Grid.expandedGap, spec.gap)
        assertEquals(Layout.Grid.maxWidth, spec.containerMaxWidth)
    }

    @Test
    fun largeFontScale_collapsesGridToSingleColumn() {
        val spec = HomeLayoutPolicy.computeGridSpec(availableWidth = 960.dp, fontScale = 2.0f)
        assertEquals(1, spec.columns)
    }

    @Test
    fun navigationDepth_supportsPinnedAndUnpinnedTrackerDetails() {
        assertEquals(0, IncrioDestination.Home.depth)
        assertEquals(1, IncrioDestination.TrackerDetail(trackerId = 7L, appWidgetId = null).depth)
        assertEquals(1, IncrioDestination.TrackerDetail(trackerId = 7L, appWidgetId = 42).depth)
        assertEquals(2, IncrioDestination.WidgetSettings(appWidgetId = 42).depth)
        assertEquals(2, IncrioDestination.PinHelp(pinSupported = true).depth)
        assertEquals(1, IncrioDestination.AppearanceSettings.depth)
    }
}
