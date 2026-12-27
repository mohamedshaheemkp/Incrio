package com.incrio.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Neutral minimalist color system (Light, OLED Dark, and Increased Contrast variants).
 * Accent green is intentionally restrained to completion feedback only.
 */
@Immutable
internal data class IncrioColors(
    val surfaceCanvas: Color,
    val surfaceCard: Color,
    val surfaceSubtle: Color,
    val surfacePressed: Color,
    val surfaceSelected: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val borderHairline: Color,
    val borderControl: Color,
    val borderFocus: Color,
    val actionPrimary: Color,
    val actionPressed: Color,
    val actionOnPrimary: Color,
    val actionDisabled: Color,
    val actionOnDisabled: Color,
    val statusDone: Color,
    val statusDoneSurface: Color,
    val statusError: Color,
    val brandGlow: Color,
    val widgetSurface: Color,
    val widgetCount: Color,
    val widgetLabel: Color,
    val widgetBorder: Color,
)

internal val lightPalette = IncrioColors(
    surfaceCanvas = Color(0xFFF5F5F7),
    surfaceCard = Color(0xFFFFFFFF),
    surfaceSubtle = Color(0xFFEAEAEF),
    surfacePressed = Color(0xFFDFDFE6),
    surfaceSelected = Color(0xFFFFFFFF),
    textPrimary = Color(0xFF0B0B0D),
    textSecondary = Color(0xFF5A5A62),
    textTertiary = Color(0xFF6E6E77),
    borderHairline = Color(0xFFE5E5EA),
    borderControl = Color(0xFF8E8E96),
    borderFocus = Color(0xFF111113),
    actionPrimary = Color(0xFF111113),
    actionPressed = Color(0xFF2C2C30),
    actionOnPrimary = Color(0xFFFFFFFF),
    actionDisabled = Color(0xFFE5E5EA),
    actionOnDisabled = Color(0xFF6E6E77),
    statusDone = Color(0xFF16793B),
    statusDoneSurface = Color(0xFFE7F5EC),
    statusError = Color(0xFFC42B27),
    brandGlow = Color(0xFF7FD9B0),
    widgetSurface = Color(0xFF111113),
    widgetCount = Color(0xFFF5F5F7),
    widgetLabel = Color(0xFF9E9EA6),
    widgetBorder = Color(0xFF26262B),
)

internal val darkPalette = IncrioColors(
    surfaceCanvas = Color(0xFF000000),
    surfaceCard = Color(0xFF111113),
    surfaceSubtle = Color(0xFF1C1C1F),
    surfacePressed = Color(0xFF26262B),
    surfaceSelected = Color(0xFF2A2A2F),
    textPrimary = Color(0xFFF5F5F7),
    textSecondary = Color(0xFFA0A0A8),
    textTertiary = Color(0xFF85858E),
    borderHairline = Color(0xFF232327),
    borderControl = Color(0xFF686872),
    borderFocus = Color(0xFFF5F5F7),
    actionPrimary = Color(0xFFF5F5F7),
    actionPressed = Color(0xFFDCDCE2),
    actionOnPrimary = Color(0xFF0B0B0D),
    actionDisabled = Color(0xFF232327),
    actionOnDisabled = Color(0xFF8A8A92),
    statusDone = Color(0xFF34C759),
    statusDoneSurface = Color(0xFF122819),
    statusError = Color(0xFFFF6961),
    brandGlow = Color(0xFFA8F0CE),
    widgetSurface = Color(0xFF111113),
    widgetCount = Color(0xFFF5F5F7),
    widgetLabel = Color(0xFF9E9EA6),
    widgetBorder = Color(0xFF2A2A2F),
)

internal val lightContrastPalette = IncrioColors(
    surfaceCanvas = Color(0xFFFFFFFF),
    surfaceCard = Color(0xFFF5F5F7),
    surfaceSubtle = Color(0xFFE5E5EA),
    surfacePressed = Color(0xFFD6D6DC),
    surfaceSelected = Color(0xFFFFFFFF),
    textPrimary = Color(0xFF000000),
    textSecondary = Color(0xFF2C2C30),
    textTertiary = Color(0xFF3A3A40),
    borderHairline = Color(0xFFB5B5BC),
    borderControl = Color(0xFF4A4A52),
    borderFocus = Color(0xFF000000),
    actionPrimary = Color(0xFF000000),
    actionPressed = Color(0xFF222226),
    actionOnPrimary = Color(0xFFFFFFFF),
    actionDisabled = Color(0xFFE5E5EA),
    actionOnDisabled = Color(0xFF3A3A40),
    statusDone = Color(0xFF074F23),
    statusDoneSurface = Color(0xFFD9F2E2),
    statusError = Color(0xFF9E1C1A),
    brandGlow = Color(0xFF56B589),
    widgetSurface = Color(0xFF0B0B0D),
    widgetCount = Color(0xFFFFFFFF),
    widgetLabel = Color(0xFFE5E5EA),
    widgetBorder = Color(0xFF3A3A40),
)

internal val darkContrastPalette = IncrioColors(
    surfaceCanvas = Color(0xFF000000),
    surfaceCard = Color(0xFF111113),
    surfaceSubtle = Color(0xFF222226),
    surfacePressed = Color(0xFF303036),
    surfaceSelected = Color(0xFF34343B),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFE5E5EA),
    textTertiary = Color(0xFFC7C7CE),
    borderHairline = Color(0xFF55555D),
    borderControl = Color(0xFFB0B0B8),
    borderFocus = Color(0xFFFFFFFF),
    actionPrimary = Color(0xFFFFFFFF),
    actionPressed = Color(0xFFE5E5EA),
    actionOnPrimary = Color(0xFF000000),
    actionDisabled = Color(0xFF222226),
    actionOnDisabled = Color(0xFFD1D1D6),
    statusDone = Color(0xFF5CE07D),
    statusDoneSurface = Color(0xFF10331C),
    statusError = Color(0xFFFF8F8A),
    brandGlow = Color(0xFFBDF7DB),
    widgetSurface = Color(0xFF0B0B0D),
    widgetCount = Color(0xFFFFFFFF),
    widgetLabel = Color(0xFFE5E5EA),
    widgetBorder = Color(0xFF5C5C64),
)

internal object Layout {
    object Space {
        val xxs = 4.dp
        val xs = 8.dp
        val sm = 12.dp
        val md = 16.dp
        val lg = 20.dp
        val xl = 24.dp
        val xxl = 32.dp
    }

    object Size {
        val fieldMin = 52.dp
        val readingMax = 640.dp
        val cardMin = 240.dp
    }

    object Grid {
        val compactMargin = 20.dp
        val compactGap = 12.dp
        val mediumMargin = 24.dp
        val mediumGap = 16.dp
        val expandedMargin = 32.dp
        val expandedGap = 20.dp
        val maxWidth = 1200.dp
        val mediumStart = 600.dp
        val expandedStart = 840.dp
    }

    object Radius {
        val small = 10.dp
        val control = 14.dp
        val card = 22.dp
        val sheet = 28.dp
        val pill = 999.dp
    }

    object Stroke {
        val hairline = 1.dp
        val focus = 2.5.dp
        val gap = 3.dp
    }

    object Icon {
        val inline = 16.dp
        val small = 20.dp
        val standard = 22.dp
        val feature = 28.dp
    }

    object Touch {
        val minimum = 48.dp
        val gap = 8.dp
    }

    object Widget {
        val short = 96.dp
        val long = 190.dp
        val compactPadding = 12.dp
        val squarePadding = 16.dp
        val labelGap = 8.dp
        val fallbackRadius = 24.dp
    }
}

internal object Type {
    val screen = interStyle(32, 38, 600, -0.03f)
    val title = interStyle(20, 26, 600, -0.015f)
    val cardTitle = interStyle(18, 24, 600, -0.01f)
    val body = interStyle(15, 22, 400, 0f)
    val action = interStyle(15, 20, 600, -0.005f)
    val supporting = interStyle(13, 18, 400, 0f)
    val sectionLabel = interStyle(12, 16, 600, 0.05f)
    val widgetLabel = interStyle(11, 14, 600, 0.06f)
}
