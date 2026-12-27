package com.incrio.app.poc

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.incrio.app.widget.WidgetPulseState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetLayoutPolicyTest {

    @Test
    fun smallBucket_omitsLabelUsesStandaloneCheckAndTextFallbackBelowFourDpPitch() {
        val spec = WidgetLayoutPolicy.compute(
            size = DpSize(96.dp, 96.dp),
            count = 24,
            showLabel = true,
            isDoneToday = true
        )

        assertEquals(WidgetBucket.Small, spec.bucket)
        assertEquals(12.dp, spec.paddingDp)
        assertFalse(spec.showActivityLabel)
        assertFalse(spec.showModeRow)
        assertEquals(CheckPlacement.Standalone, spec.checkPlacement)
        // 72 dp inner width / 19 columns = 3.78 dp < 4 dp pitch threshold.
        assertTrue(spec.useTextFallback)
        assertEquals("24", spec.fallbackText)
    }

    @Test
    fun mediumBucket_allowsLabelUsesDotMatrixAndPlacesCheckOnLabelRow() {
        val spec = WidgetLayoutPolicy.compute(
            size = DpSize(190.dp, 96.dp),
            count = 128,
            showLabel = true,
            isDoneToday = true
        )

        assertEquals(WidgetBucket.Medium, spec.bucket)
        assertEquals(12.dp, spec.paddingDp)
        assertTrue(spec.showActivityLabel)
        assertFalse(spec.showModeRow)
        assertEquals(CheckPlacement.LabelRow, spec.checkPlacement)
        assertFalse(spec.useTextFallback)
    }

    @Test
    fun largeBucket_showsLabelAndModeAndPlacesCheckOnModeRow() {
        val spec = WidgetLayoutPolicy.compute(
            size = DpSize(190.dp, 190.dp),
            count = 25,
            showLabel = true,
            isDoneToday = true
        )

        assertEquals(WidgetBucket.Large, spec.bucket)
        assertEquals(16.dp, spec.paddingDp)
        assertTrue(spec.showActivityLabel)
        assertTrue(spec.showModeRow)
        assertEquals(CheckPlacement.ModeRow, spec.checkPlacement)
        assertFalse(spec.useTextFallback)
    }

    @Test
    fun tenDigitCount_switchesToSingleLineTextFallbackBelowFourDpPitch() {
        val spec = WidgetLayoutPolicy.compute(
            size = DpSize(190.dp, 190.dp),
            count = 1_234_567_890,
            showLabel = true,
            isDoneToday = false
        )

        assertTrue(spec.useTextFallback)
        assertEquals("1234567890", spec.fallbackText)
        assertTrue(spec.fallbackFontSp >= 10f)
    }

    @Test
    fun minimumResize56Dp_preservesCounterWithoutClipping() {
        val spec = WidgetLayoutPolicy.compute(
            size = DpSize(56.dp, 56.dp),
            count = 42,
            showLabel = true,
            isDoneToday = true
        )

        assertEquals(WidgetBucket.Small, spec.bucket)
        assertFalse(spec.showActivityLabel)
        assertFalse(spec.showModeRow)
        assertTrue(spec.counterHeightDp >= 14.dp)
        assertTrue(spec.useTextFallback)
    }

    @Test
    fun constrainedHeightWithLargeFont_dropsOptionalLabelBeforeCounter() {
        val spec = WidgetLayoutPolicy.compute(
            size = DpSize(190.dp, 80.dp),
            count = 24,
            showLabel = true,
            isDoneToday = false,
            fontScale = 2.0f
        )

        assertFalse(spec.showActivityLabel)
        assertTrue(spec.counterHeightDp >= 21.dp)
    }

    @Test
    fun banner4x2Bucket_allowsLabelUsesDotMatrixAndPlacesCheckOnLabelRow() {
        val spec = WidgetLayoutPolicy.compute(
            size = DpSize(310.dp, 110.dp),
            count = 42,
            showLabel = true,
            isDoneToday = true
        )

        assertEquals(WidgetBucket.Medium, spec.bucket)
        assertTrue(spec.showActivityLabel)
        assertFalse(spec.showModeRow)
        assertEquals(CheckPlacement.LabelRow, spec.checkPlacement)
        assertFalse(spec.useTextFallback)
    }

    @Test
    fun widgetPulseState_staleTokenDoesNotClearNewerPulse() {
        val first = WidgetPulseState.startPulse(appWidgetId = 9001)
        assertTrue(WidgetPulseState.isPulsing(9001))

        val second = WidgetPulseState.startPulse(appWidgetId = 9001)
        assertFalse(WidgetPulseState.finishPulse(9001, first))
        assertTrue(WidgetPulseState.isPulsing(9001))

        assertTrue(WidgetPulseState.finishPulse(9001, second))
        assertFalse(WidgetPulseState.isPulsing(9001))
    }
}
