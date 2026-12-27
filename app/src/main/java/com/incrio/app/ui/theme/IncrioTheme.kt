package com.incrio.app.ui.theme

import android.app.UiModeManager
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.incrio.app.R
import com.incrio.app.data.prefs.ContrastPreference
import com.incrio.app.data.prefs.ThemePreference

@OptIn(ExperimentalTextApi::class)
private fun inter(weight: FontWeight) = Font(
    R.font.inter_variable,
    weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight))
)

private val interFamily = FontFamily(
    inter(FontWeight.Normal),
    inter(FontWeight.Medium),
    inter(FontWeight.SemiBold),
    inter(FontWeight.Bold)
)

internal fun interStyle(size: Int, line: Int, weight: Int, tracking: Float) = TextStyle(
    fontFamily = interFamily,
    fontWeight = FontWeight(weight),
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.em
)

internal val incrioTypography by lazy {
    Typography(
        displayLarge = Type.screen,
        displayMedium = Type.screen,
        displaySmall = Type.screen,
        headlineLarge = Type.screen,
        headlineMedium = Type.title,
        headlineSmall = Type.cardTitle,
        titleLarge = Type.title,
        titleMedium = Type.cardTitle,
        titleSmall = Type.action,
        bodyLarge = Type.body,
        bodyMedium = Type.supporting,
        bodySmall = Type.supporting,
        labelLarge = Type.action,
        labelMedium = Type.sectionLabel,
        labelSmall = Type.widgetLabel
    )
}

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(Layout.Radius.small),
    small = RoundedCornerShape(Layout.Radius.small),
    medium = RoundedCornerShape(Layout.Radius.control),
    large = RoundedCornerShape(Layout.Radius.card),
    extraLarge = RoundedCornerShape(Layout.Radius.sheet)
)

internal val LocalIncrioColors = staticCompositionLocalOf { lightPalette }

internal fun palette(dark: Boolean, contrast: Boolean): IncrioColors = when {
    dark && contrast -> darkContrastPalette
    dark -> darkPalette
    contrast -> lightContrastPalette
    else -> lightPalette
}

internal fun IncrioColors.materialScheme(dark: Boolean) =
    (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = actionPrimary,
        onPrimary = actionOnPrimary,
        primaryContainer = surfaceSubtle,
        onPrimaryContainer = textPrimary,
        secondary = textPrimary,
        onSecondary = actionOnPrimary,
        secondaryContainer = surfaceSubtle,
        onSecondaryContainer = textPrimary,
        background = surfaceCanvas,
        onBackground = textPrimary,
        surface = surfaceCard,
        onSurface = textPrimary,
        surfaceVariant = surfaceSubtle,
        onSurfaceVariant = textSecondary,
        surfaceContainerLowest = surfaceCanvas,
        surfaceContainerLow = surfaceCard,
        surfaceContainer = surfaceCard,
        surfaceContainerHigh = surfaceSubtle,
        surfaceContainerHighest = surfacePressed,
        inverseSurface = textPrimary,
        inverseOnSurface = surfaceCanvas,
        error = statusError,
        onError = actionOnPrimary,
        errorContainer = surfaceSubtle,
        onErrorContainer = statusError,
        outline = borderControl,
        outlineVariant = borderHairline,
        scrim = darkContrastPalette.surfaceCanvas
    )

@Composable
internal fun isSystemIncreasedContrast(): Boolean {
    if (Build.VERSION.SDK_INT < 34) return false
    val context = LocalContext.current
    val manager = remember(context) { context.getSystemService(UiModeManager::class.java) } ?: return false
    var enabled by remember(manager) { mutableStateOf(manager.contrast > 0f) }
    DisposableEffect(manager) {
        val listener = UiModeManager.ContrastChangeListener { enabled = it > 0f }
        manager.addContrastChangeListener(context.mainExecutor, listener)
        onDispose { manager.removeContrastChangeListener(listener) }
    }
    return enabled
}

@Composable
internal fun IncrioTheme(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    contrastPreference: ContrastPreference = ContrastPreference.SYSTEM,
    systemDark: Boolean = isSystemInDarkTheme(),
    systemContrast: Boolean = isSystemIncreasedContrast(),
    content: @Composable () -> Unit
) {
    val resolved = AppearancePolicy.resolve(
        themePreference = themePreference,
        contrastPreference = contrastPreference,
        systemDark = systemDark,
        systemContrast = systemContrast
    )
    val target = palette(resolved.dark, resolved.contrast)
    val reducedMotion = IncrioMotion.rememberReducedMotion()
    val colorSpec = tween<androidx.compose.ui.graphics.Color>(
        durationMillis = IncrioMotion.durationMs(IncrioMotion.COLOR_MS, reducedMotion),
        easing = IncrioMotion.emphasizedDecel
    )
    val colors = IncrioColors(
        surfaceCanvas = animateColorAsState(target.surfaceCanvas, colorSpec, label = "canvas").value,
        surfaceCard = animateColorAsState(target.surfaceCard, colorSpec, label = "card").value,
        surfaceSubtle = animateColorAsState(target.surfaceSubtle, colorSpec, label = "subtle").value,
        surfacePressed = animateColorAsState(target.surfacePressed, colorSpec, label = "pressed").value,
        surfaceSelected = animateColorAsState(target.surfaceSelected, colorSpec, label = "selected").value,
        textPrimary = animateColorAsState(target.textPrimary, colorSpec, label = "textPrimary").value,
        textSecondary = animateColorAsState(target.textSecondary, colorSpec, label = "textSecondary").value,
        textTertiary = animateColorAsState(target.textTertiary, colorSpec, label = "textTertiary").value,
        borderHairline = animateColorAsState(target.borderHairline, colorSpec, label = "hairline").value,
        borderControl = animateColorAsState(target.borderControl, colorSpec, label = "control").value,
        borderFocus = animateColorAsState(target.borderFocus, colorSpec, label = "focus").value,
        actionPrimary = animateColorAsState(target.actionPrimary, colorSpec, label = "actionPrimary").value,
        actionPressed = animateColorAsState(target.actionPressed, colorSpec, label = "actionPressed").value,
        actionOnPrimary = animateColorAsState(target.actionOnPrimary, colorSpec, label = "actionOnPrimary").value,
        actionDisabled = target.actionDisabled,
        actionOnDisabled = target.actionOnDisabled,
        statusDone = animateColorAsState(target.statusDone, colorSpec, label = "statusDone").value,
        statusDoneSurface = animateColorAsState(target.statusDoneSurface, colorSpec, label = "statusDoneSurface").value,
        statusError = animateColorAsState(target.statusError, colorSpec, label = "statusError").value,
        brandGlow = animateColorAsState(target.brandGlow, colorSpec, label = "brandGlow").value,
        widgetSurface = animateColorAsState(target.widgetSurface, colorSpec, label = "widgetSurface").value,
        widgetCount = animateColorAsState(target.widgetCount, colorSpec, label = "widgetCount").value,
        widgetLabel = animateColorAsState(target.widgetLabel, colorSpec, label = "widgetLabel").value,
        widgetBorder = animateColorAsState(target.widgetBorder, colorSpec, label = "widgetBorder").value
    )
    val scheme = remember(colors, resolved.dark) { colors.materialScheme(resolved.dark) }
    CompositionLocalProvider(LocalIncrioColors provides colors) {
        MaterialTheme(
            colorScheme = scheme,
            typography = incrioTypography,
            shapes = shapes,
            content = content
        )
    }
}
