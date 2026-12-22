package com.incrio.app.ui.theme

import android.animation.ValueAnimator
import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset

/**
 * Fluid motion physics inspired by Material 3 emphasized curves and iOS spring transitions.
 * Automatically collapses to instant updates when reduced motion / animator scale 0 is active.
 */
internal object IncrioMotion {
    const val INSTANT_MS = 0
    const val NAV_MS = 300
    const val FADE_MS = 220
    const val PILL_MS = 240
    const val COUNTER_MS = 180
    const val PRESS_SCALE = 0.97f

    val emphasizedDecel = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    fun durationMs(baseMs: Int, reducedMotion: Boolean): Int {
        return if (reducedMotion) INSTANT_MS else baseMs
    }

    fun fadeSpec(reducedMotion: Boolean): FiniteAnimationSpec<Float> =
        tween(durationMillis = durationMs(FADE_MS, reducedMotion), easing = emphasizedDecel)

    fun navOffsetSpec(reducedMotion: Boolean): FiniteAnimationSpec<IntOffset> =
        if (reducedMotion) tween(INSTANT_MS)
        else tween(durationMillis = NAV_MS, easing = emphasizedDecel)

    fun pressScaleSpec(reducedMotion: Boolean): FiniteAnimationSpec<Float> =
        if (reducedMotion) tween(INSTANT_MS)
        else spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium)

    fun pillSpringSpec(reducedMotion: Boolean): FiniteAnimationSpec<Float> =
        if (reducedMotion) tween(INSTANT_MS)
        else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 420f)

    fun counterPopSpec(reducedMotion: Boolean): FiniteAnimationSpec<Float> =
        if (reducedMotion) tween(INSTANT_MS)
        else spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow)

    fun isSystemReducedMotion(context: Context): Boolean {
        if (!ValueAnimator.areAnimatorsEnabled()) return true
        val scale = try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        } catch (_: SecurityException) {
            1f
        }
        return scale <= 0f
    }

    @Composable
    fun rememberReducedMotion(): Boolean {
        val context = LocalContext.current
        return remember(context) { isSystemReducedMotion(context) }
    }
}
