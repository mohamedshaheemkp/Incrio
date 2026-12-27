package com.incrio.app.widget

import androidx.compose.ui.graphics.Color
import com.incrio.app.domain.TrackerRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class WidgetThemePresetsTest {

    @Test
    fun presets_haveUniqueIdsAndDefaultMatchesTrackerRules() {
        val ids = WidgetThemePresets.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(ids.contains(TrackerRules.DEFAULT_THEME_ID))
        assertEquals(TrackerRules.DEFAULT_THEME_ID, WidgetThemePresets.normalizeId(null))
        assertEquals(TrackerRules.DEFAULT_THEME_ID, WidgetThemePresets.normalizeId("unknown_preset"))
        assertEquals(WidgetThemePresets.PAPER_ID, WidgetThemePresets.normalizeId(WidgetThemePresets.PAPER_ID))
    }

    @Test
    fun standardPresets_meetWcagAaContrast() {
        WidgetThemePresets.all.forEach { preset ->
            val p = WidgetThemePresets.resolve(preset.id, contrast = false)
            assertMinContrast(p.count, p.surface, 7.0, "${preset.id} count on surface")
            assertMinContrast(p.label, p.surface, 4.5, "${preset.id} label on surface")
            assertMinContrast(p.doneAccent, p.surface, 4.5, "${preset.id} doneAccent on surface")
        }
    }

    @Test
    fun highContrastPresets_meetWcagAaaContrast() {
        WidgetThemePresets.all.forEach { preset ->
            val p = WidgetThemePresets.resolve(preset.id, contrast = true)
            assertMinContrast(p.count, p.surface, 7.0, "${preset.id} HC count on surface")
            assertMinContrast(p.label, p.surface, 7.0, "${preset.id} HC label on surface")
            assertMinContrast(p.doneAccent, p.surface, 7.0, "${preset.id} HC doneAccent on surface")
        }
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
