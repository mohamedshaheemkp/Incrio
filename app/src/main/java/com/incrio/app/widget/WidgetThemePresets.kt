package com.incrio.app.widget

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.incrio.app.domain.TrackerRules

@Immutable
internal data class WidgetThemePalette(
    val id: String,
    val surface: Color,
    val count: Color,
    val label: Color,
    val border: Color,
    val doneAccent: Color
)

@Immutable
internal data class WidgetThemePreset(
    val id: String,
    val displayName: String,
    val standard: WidgetThemePalette,
    val highContrast: WidgetThemePalette
)

/**
 * Per-widget monochromatic color presets with optional WCAG AAA high-contrast variants.
 * Green is reserved strictly for the Daily completion indicator.
 */
internal object WidgetThemePresets {
    const val OBSIDIAN_ID = TrackerRules.DEFAULT_THEME_ID
    const val VOID_ID = "pure_void"
    const val PAPER_ID = "paper_ink"
    const val SLATE_ID = "slate_mist"

    val all: List<WidgetThemePreset> = listOf(
        WidgetThemePreset(
            id = OBSIDIAN_ID,
            displayName = "Obsidian",
            standard = WidgetThemePalette(
                id = OBSIDIAN_ID,
                surface = Color(0xFF111113),
                count = Color(0xFFF5F5F7),
                label = Color(0xFF9E9EA6),
                border = Color(0xFF2A2A2F),
                doneAccent = Color(0xFF34C759)
            ),
            highContrast = WidgetThemePalette(
                id = OBSIDIAN_ID,
                surface = Color(0xFF000000),
                count = Color(0xFFFFFFFF),
                label = Color(0xFFE5E5EA),
                border = Color(0xFF5C5C64),
                doneAccent = Color(0xFF5CE07D)
            )
        ),
        WidgetThemePreset(
            id = VOID_ID,
            displayName = "Void",
            standard = WidgetThemePalette(
                id = VOID_ID,
                surface = Color(0xFF000000),
                count = Color(0xFFFFFFFF),
                label = Color(0xFF8E8E96),
                border = Color(0xFF232327),
                doneAccent = Color(0xFF34C759)
            ),
            highContrast = WidgetThemePalette(
                id = VOID_ID,
                surface = Color(0xFF000000),
                count = Color(0xFFFFFFFF),
                label = Color(0xFFE5E5EA),
                border = Color(0xFF686872),
                doneAccent = Color(0xFF5CE07D)
            )
        ),
        WidgetThemePreset(
            id = PAPER_ID,
            displayName = "Paper",
            standard = WidgetThemePalette(
                id = PAPER_ID,
                surface = Color(0xFFF5F5F7),
                count = Color(0xFF0B0B0D),
                label = Color(0xFF5A5A62),
                border = Color(0xFFDCDCE2),
                doneAccent = Color(0xFF16793B)
            ),
            highContrast = WidgetThemePalette(
                id = PAPER_ID,
                surface = Color(0xFFFFFFFF),
                count = Color(0xFF000000),
                label = Color(0xFF2C2C30),
                border = Color(0xFF4A4A52),
                doneAccent = Color(0xFF074F23)
            )
        ),
        WidgetThemePreset(
            id = SLATE_ID,
            displayName = "Slate",
            standard = WidgetThemePalette(
                id = SLATE_ID,
                surface = Color(0xFF1C1E22),
                count = Color(0xFFECEEF2),
                label = Color(0xFF9AA1AD),
                border = Color(0xFF32363E),
                doneAccent = Color(0xFF5CE07D)
            ),
            highContrast = WidgetThemePalette(
                id = SLATE_ID,
                surface = Color(0xFF111317),
                count = Color(0xFFFFFFFF),
                label = Color(0xFFE4E7EC),
                border = Color(0xFF666D78),
                doneAccent = Color(0xFF6CEB8B)
            )
        )
    )

    private val byId: Map<String, WidgetThemePreset> = all.associateBy { it.id }

    fun normalizeId(rawId: String?): String {
        return if (rawId != null && byId.containsKey(rawId)) rawId else OBSIDIAN_ID
    }

    fun presetFor(themeId: String?): WidgetThemePreset {
        return byId[normalizeId(themeId)] ?: all.first()
    }

    fun resolve(themeId: String?, contrast: Boolean): WidgetThemePalette {
        val preset = presetFor(themeId)
        return if (contrast) preset.highContrast else preset.standard
    }
}
