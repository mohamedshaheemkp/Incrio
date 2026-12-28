package com.incrio.app.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetLayoutPolicyTest {

    @Test
    fun smallBucket_omitsLabelUsesStandaloneCheckAndDotMatrixAboveThreeDpPitch() {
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
        // 72 dp inner width / 19 columns = 3.78 dp >= 3 dp pitch threshold so 1x1 renders animated dot-matrix.
        assertFalse(spec.useTextFallback)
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
    fun widgetWaveState_staleTokenDoesNotOverrideNewerWave() {
        val first = WidgetWaveState.startWave(
            appWidgetId = 9001,
            oldCount = 24,
            newCount = 25,
            isDoneAccent = false
        )
        assertTrue(WidgetWaveState.currentWave(9001) != null)
        assertTrue(WidgetWaveState.updateProgress(9001, first, 0.33f))

        val second = WidgetWaveState.startWave(
            appWidgetId = 9001,
            oldCount = 25,
            newCount = 26,
            isDoneAccent = false
        )
        assertFalse(WidgetWaveState.updateProgress(9001, first, 0.66f))
        assertFalse(WidgetWaveState.finishWave(9001, first))
        assertEquals(26, WidgetWaveState.currentWave(9001)?.newCount)

        assertTrue(WidgetWaveState.finishWave(9001, second))
        assertTrue(WidgetWaveState.currentWave(9001) == null)
    }
}
