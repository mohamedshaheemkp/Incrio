package com.incrio.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class IncrioThemeTokensTest {

    @Test
    fun paletteSelection_mapsAllFourAppearanceCombinations() {
        assertEquals(lightPalette, palette(dark = false, contrast = false))
        assertEquals(darkPalette, palette(dark = true, contrast = false))
        assertEquals(lightContrastPalette, palette(dark = false, contrast = true))
        assertEquals(darkContrastPalette, palette(dark = true, contrast = true))
    }

    @Test
    fun materialScheme_mapsSemanticRolesAccurately() {
        listOf(
            false to lightPalette,
            true to darkPalette,
            false to lightContrastPalette,
            true to darkContrastPalette
        ).forEach { (dark, colors) ->
            val scheme = colors.materialScheme(dark)
            assertEquals(colors.surfaceCanvas, scheme.background)
            assertEquals(colors.textPrimary, scheme.onBackground)
            assertEquals(colors.surfaceCard, scheme.surface)
            assertEquals(colors.textPrimary, scheme.onSurface)
            assertEquals(colors.surfaceSubtle, scheme.surfaceVariant)
            assertEquals(colors.textSecondary, scheme.onSurfaceVariant)
            assertEquals(colors.actionPrimary, scheme.primary)
            assertEquals(colors.actionOnPrimary, scheme.onPrimary)
            assertEquals(colors.borderControl, scheme.outline)
            assertEquals(colors.borderHairline, scheme.outlineVariant)
            assertEquals(colors.statusError, scheme.error)
        }
    }

    @Test
    fun standardPalettes_meetWcagAaContrast() {
        listOf(lightPalette, darkPalette).forEach { colors ->
            assertMinContrast(colors.textPrimary, colors.surfaceCanvas, 4.5, "textPrimary on canvas")
            assertMinContrast(colors.textPrimary, colors.surfaceCard, 4.5, "textPrimary on card")
            assertMinContrast(colors.textSecondary, colors.surfaceCanvas, 4.5, "textSecondary on canvas")
            assertMinContrast(colors.textSecondary, colors.surfaceCard, 4.5, "textSecondary on card")
            assertMinContrast(colors.actionOnPrimary, colors.actionPrimary, 4.5, "actionOnPrimary on actionPrimary")
            assertMinContrast(colors.statusError, colors.surfaceCanvas, 4.5, "statusError on canvas")
            assertMinContrast(colors.statusError, colors.surfaceCard, 4.5, "statusError on card")
            assertMinContrast(colors.statusDone, colors.statusDoneSurface, 4.5, "statusDone on statusDoneSurface")
            assertMinContrast(colors.borderControl, colors.surfaceCard, 3.0, "borderControl on card")
            assertMinContrast(colors.widgetCount, colors.widgetSurface, 4.5, "widgetCount on widgetSurface")
            assertMinContrast(colors.widgetLabel, colors.widgetSurface, 4.5, "widgetLabel on widgetSurface")
        }
    }

    @Test
    fun increasedContrastPalettes_meetEnhancedContrastThresholds() {
        listOf(lightContrastPalette, darkContrastPalette).forEach { colors ->
            assertMinContrast(colors.textPrimary, colors.surfaceCanvas, 7.0, "contrast textPrimary on canvas")
            assertMinContrast(colors.textPrimary, colors.surfaceCard, 7.0, "contrast textPrimary on card")
            assertMinContrast(colors.textSecondary, colors.surfaceCanvas, 7.0, "contrast textSecondary on canvas")
            assertMinContrast(colors.textSecondary, colors.surfaceCard, 7.0, "contrast textSecondary on card")
            assertMinContrast(colors.actionOnPrimary, colors.actionPrimary, 7.0, "contrast actionOnPrimary on actionPrimary")
            assertMinContrast(colors.statusError, colors.surfaceCanvas, 7.0, "contrast statusError on canvas")
            assertMinContrast(colors.statusDone, colors.statusDoneSurface, 7.0, "contrast statusDone on statusDoneSurface")
            assertMinContrast(colors.borderControl, colors.surfaceCard, 4.5, "contrast borderControl on card")
            assertMinContrast(colors.widgetCount, colors.widgetSurface, 7.0, "contrast widgetCount on widgetSurface")
            assertMinContrast(colors.widgetLabel, colors.widgetSurface, 7.0, "contrast widgetLabel on widgetSurface")
        }
    }

    @Test
    fun typography_matchesMinimalistScale() {
        assertStyle(Type.screen, 32, 38, 600, -0.03f)
        assertStyle(Type.title, 20, 26, 600, -0.015f)
        assertStyle(Type.cardTitle, 18, 24, 600, -0.01f)
        assertStyle(Type.body, 15, 22, 400, 0f)
        assertStyle(Type.action, 15, 20, 600, -0.005f)
        assertStyle(Type.supporting, 13, 18, 400, 0f)
        assertStyle(Type.widgetLabel, 11, 14, 600, 0.06f)
    }

    @Test
    fun layoutTokens_matchMinimalistMetrics() {
        assertEquals(48.dp, Layout.Touch.minimum)
        assertEquals(14.dp, Layout.Radius.control)
        assertEquals(22.dp, Layout.Radius.card)
        assertEquals(28.dp, Layout.Radius.sheet)
        assertEquals(999.dp, Layout.Radius.pill)
    }

    private fun assertStyle(
        style: androidx.compose.ui.text.TextStyle,
        sizeSp: Int,
        lineHeightSp: Int,
        weight: Int,
        trackingEm: Float
    ) {
        assertEquals(sizeSp.sp, style.fontSize)
        assertEquals(lineHeightSp.sp, style.lineHeight)
        assertEquals(FontWeight(weight), style.fontWeight)
        assertEquals(trackingEm.em, style.letterSpacing)
    }

    private fun assertMinContrast(fg: Color, bg: Color, minRatio: Double, label: String) {
        val ratio = contrastRatio(fg, bg)
        assertTrue("$label contrast $ratio < $minRatio", ratio >= minRatio)
    }

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = relativeLuminance(fg)
        val l2 = relativeLuminance(bg)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    private fun relativeLuminance(c: Color): Double {
        fun lin(channel: Float): Double {
            val v = channel.toDouble()
            return if (v <= 0.04045) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * lin(c.red) + 0.7152 * lin(c.green) + 0.0722 * lin(c.blue)
    }
}
