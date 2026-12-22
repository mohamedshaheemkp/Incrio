package com.incrio.app.ui.theme

import com.incrio.app.data.prefs.ContrastPreference
import com.incrio.app.data.prefs.ThemePreference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearancePolicyTest {

    @Test
    fun resolve_coversAllNinePreferenceCombinationsAcrossSystemStates() {
        val systemStates = listOf(
            false to false,
            true to false,
            false to true,
            true to true
        )

        for ((systemDark, systemContrast) in systemStates) {
            for (theme in ThemePreference.entries) {
                for (contrast in ContrastPreference.entries) {
                    val expectedDark = when (theme) {
                        ThemePreference.SYSTEM -> systemDark
                        ThemePreference.LIGHT -> false
                        ThemePreference.DARK -> true
                    }
                    val expectedContrast = when (contrast) {
                        ContrastPreference.SYSTEM -> systemContrast
                        ContrastPreference.STANDARD -> false
                        ContrastPreference.INCREASED -> true
                    }

                    val actual = AppearancePolicy.resolve(
                        themePreference = theme,
                        contrastPreference = contrast,
                        systemDark = systemDark,
                        systemContrast = systemContrast
                    )

                    assertEquals(
                        ResolvedAppearance(dark = expectedDark, contrast = expectedContrast),
                        actual
                    )
                }
            }
        }
    }

    @Test
    fun shouldRefreshWidgets_skipsRedrawWhenNoWidgetsPlaced() {
        assertFalse(
            AppearancePolicy.shouldRefreshWidgets(
                previous = ResolvedAppearance(dark = false, contrast = false),
                next = ResolvedAppearance(dark = true, contrast = true),
                hasPlacedWidgets = false
            )
        )
    }

    @Test
    fun shouldRefreshWidgets_skipsRedrawWhenResolvedAppearanceUnchanged() {
        val systemDark = true
        val systemContrast = false

        val previous = AppearancePolicy.resolve(
            themePreference = ThemePreference.SYSTEM,
            contrastPreference = ContrastPreference.SYSTEM,
            systemDark = systemDark,
            systemContrast = systemContrast
        )
        val next = AppearancePolicy.resolve(
            themePreference = ThemePreference.DARK,
            contrastPreference = ContrastPreference.STANDARD,
            systemDark = systemDark,
            systemContrast = systemContrast
        )

        assertFalse(
            AppearancePolicy.shouldRefreshWidgets(
                previous = previous,
                next = next,
                hasPlacedWidgets = true
            )
        )
    }

    @Test
    fun shouldRefreshWidgets_triggersWhenResolvedAppearanceChangesAndWidgetsExist() {
        assertTrue(
            AppearancePolicy.shouldRefreshWidgets(
                previous = ResolvedAppearance(dark = false, contrast = false),
                next = ResolvedAppearance(dark = true, contrast = false),
                hasPlacedWidgets = true
            )
        )
        assertTrue(
            AppearancePolicy.shouldRefreshWidgets(
                previous = ResolvedAppearance(dark = true, contrast = false),
                next = ResolvedAppearance(dark = true, contrast = true),
                hasPlacedWidgets = true
            )
        )
    }
}
