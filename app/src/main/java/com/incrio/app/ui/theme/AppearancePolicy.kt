package com.incrio.app.ui.theme

import com.incrio.app.data.prefs.ContrastPreference
import com.incrio.app.data.prefs.ThemePreference

internal data class ResolvedAppearance(
    val dark: Boolean,
    val contrast: Boolean
)

/**
 * Pure appearance resolver combining persisted user preferences with Android system
 * dark mode and API 34+ contrast state.
 */
internal object AppearancePolicy {

    fun resolve(
        themePreference: ThemePreference,
        contrastPreference: ContrastPreference,
        systemDark: Boolean,
        systemContrast: Boolean
    ): ResolvedAppearance {
        val dark = when (themePreference) {
            ThemePreference.SYSTEM -> systemDark
            ThemePreference.LIGHT -> false
            ThemePreference.DARK -> true
        }
        val contrast = when (contrastPreference) {
            ContrastPreference.SYSTEM -> systemContrast
            ContrastPreference.STANDARD -> false
            ContrastPreference.INCREASED -> true
        }
        return ResolvedAppearance(dark = dark, contrast = contrast)
    }

    fun shouldRefreshWidgets(
        previous: ResolvedAppearance,
        next: ResolvedAppearance,
        hasPlacedWidgets: Boolean
    ): Boolean = hasPlacedWidgets && previous != next
}
