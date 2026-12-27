package com.incrio.app.ui.theme

import android.animation.ValueAnimator
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset

/**
 * iOS-inspired fluid motion physics (Apple-calibrated cubic curve + damped springs).
 * Collapses cleanly to 0 ms when reduced motion / animator duration scale 0 is active.
 */
internal object IncrioMotion {
    const val INSTANT_MS = 0
    const val NAV_MS = 320
    const val FADE_MS = 260
    const val COLOR_MS = 240
    const val PILL_MS = 260
    const val COUNTER_MS = 220
    const val STAGGER_STEP_MS = 45
    const val PRESS_SCALE = 0.965f
    const val ICON_PRESS_SCALE = 0.88f

    /** Signature iOS sheet/navigation glide curve: swift launch, velvety deceleration. */
    val emphasizedDecel = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

    fun durationMs(baseMs: Int, reducedMotion: Boolean): Int =
        if (reducedMotion) INSTANT_MS else baseMs

    fun fadeSpec(reducedMotion: Boolean): FiniteAnimationSpec<Float> =
        tween(durationMillis = durationMs(FADE_MS, reducedMotion), easing = emphasizedDecel)

    fun navOffsetSpec(reducedMotion: Boolean): FiniteAnimationSpec<IntOffset> =
        if (reducedMotion) tween(INSTANT_MS)
        else tween(durationMillis = NAV_MS, easing = emphasizedDecel)

    fun navAlphaSpec(reducedMotion: Boolean): FiniteAnimationSpec<Float> =
        if (reducedMotion) tween(INSTANT_MS)
        else tween(durationMillis = NAV_MS, easing = emphasizedDecel)

    fun pressScaleSpec(reducedMotion: Boolean): FiniteAnimationSpec<Float> =
        if (reducedMotion) tween(INSTANT_MS)
        else spring(dampingRatio = 0.62f, stiffness = 480f)

    fun pillSpringSpec(reducedMotion: Boolean): FiniteAnimationSpec<Float> =
        if (reducedMotion) tween(INSTANT_MS)
        else spring(dampingRatio = 0.82f, stiffness = 460f)

    fun counterPopSpec(reducedMotion: Boolean): FiniteAnimationSpec<Float> =
        if (reducedMotion) tween(INSTANT_MS)
        else spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow)

    fun entranceSpringSpec(reducedMotion: Boolean): FiniteAnimationSpec<Float> =
        if (reducedMotion) tween(INSTANT_MS)
        else spring(dampingRatio = 0.78f, stiffness = 360f)

    fun colorSpec(reducedMotion: Boolean): FiniteAnimationSpec<Color> =
        tween(durationMillis = durationMs(COLOR_MS, reducedMotion), easing = emphasizedDecel)

    fun sizeDpSpec(reducedMotion: Boolean): FiniteAnimationSpec<Dp> =
        if (reducedMotion) tween(INSTANT_MS)
        else spring(dampingRatio = 0.80f, stiffness = 380f)

    /** Subtle selection tick for switches, segments, swatches, and navigation rows. */
    fun performTick(haptic: HapticFeedback) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    /** Crisp confirmation pulse for meaningful state commits (+1, Daily Done). */
    fun performConfirm(view: View) {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        }
        view.performHapticFeedback(constant)
    }

    /** Calm ambient breathing factor (0..1) for subtle hardware-like backlit accents. */
    @Composable
    fun rememberAmbientPulse(reducedMotion: Boolean): Float {
        if (reducedMotion) return 0.5f
        val transition = rememberInfiniteTransition(label = "ambientPulse")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulseAlpha"
        )
        return value
    }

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
