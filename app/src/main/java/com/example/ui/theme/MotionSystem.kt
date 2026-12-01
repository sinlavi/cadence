package com.example.ui.theme

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import kotlin.math.roundToInt

enum class MotionTier {
    FULL,
    LITE,
    REDUCED
}

/**
 * Telegram X-inspired motion system:
 * - Fast, tight deceleration curves (`DecelCurve`) so UI responds instantaneously
 * - Interruptible critically-damped / crisp springs for interactive gestures
 * - Zero heavy blurs, zero long stalls, and immediate fallback on LiteSpeed / Battery Saver / Reduced Motion
 */
object CadenceMotion {
    val DecelCurve = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val StandardCurve = FastOutSlowInEasing

    const val TAB_INDICATOR_MS = 185
    const val TAB_CONTENT_IN_MS = 145
    const val TAB_CONTENT_OUT_MS = 110
    const val NAV_FORWARD_MS = 175
    const val NAV_BACK_MS = 155
    const val NAV_TOP_IN_MS = 95
    const val NAV_TOP_OUT_MS = 75
    const val MICRO_INTERACTION_MS = 120
    const val ARTWORK_CROSSFADE_MS = 180

    fun <T> crispSpring(): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    fun <T> interactiveSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.88f,
        stiffness = 620f
    )

    fun <T> pressTween(instant: Boolean = false): TweenSpec<T> =
        tween(durationMillis = if (instant) 0 else 90, easing = DecelCurve)

    fun <T> tabTween(instant: Boolean = false): TweenSpec<T> =
        tween(durationMillis = if (instant) 0 else TAB_INDICATOR_MS, easing = DecelCurve)

    fun <T> microSpec(tier: MotionTier): androidx.compose.animation.core.FiniteAnimationSpec<T> =
        when (tier) {
            MotionTier.REDUCED -> snap()
            MotionTier.LITE -> tween(durationMillis = 80, easing = StandardCurve)
            MotionTier.FULL -> tween(durationMillis = MICRO_INTERACTION_MS, easing = DecelCurve)
        }

    fun navTopEnter(tier: MotionTier): EnterTransition = when (tier) {
        MotionTier.REDUCED, MotionTier.LITE -> EnterTransition.None
        MotionTier.FULL -> fadeIn(animationSpec = tween(NAV_TOP_IN_MS, easing = StandardCurve))
    }

    fun navTopExit(tier: MotionTier): ExitTransition = when (tier) {
        MotionTier.REDUCED, MotionTier.LITE -> ExitTransition.None
        MotionTier.FULL -> fadeOut(animationSpec = tween(NAV_TOP_OUT_MS, easing = StandardCurve))
    }

    fun navPushEnter(tier: MotionTier): EnterTransition = when (tier) {
        MotionTier.REDUCED, MotionTier.LITE -> EnterTransition.None
        MotionTier.FULL -> slideInHorizontally(animationSpec = tween(NAV_FORWARD_MS, easing = DecelCurve)) {
            (it * 0.20f).roundToInt()
        } + fadeIn(animationSpec = tween(135, easing = StandardCurve))
    }

    fun navPushExit(tier: MotionTier): ExitTransition = when (tier) {
        MotionTier.REDUCED, MotionTier.LITE -> ExitTransition.None
        MotionTier.FULL -> slideOutHorizontally(animationSpec = tween(NAV_FORWARD_MS, easing = DecelCurve)) {
            -(it * 0.07f).roundToInt()
        } + fadeOut(animationSpec = tween(115, easing = StandardCurve))
    }

    fun navPopEnter(tier: MotionTier): EnterTransition = when (tier) {
        MotionTier.REDUCED, MotionTier.LITE -> EnterTransition.None
        MotionTier.FULL -> slideInHorizontally(animationSpec = tween(NAV_BACK_MS, easing = DecelCurve)) {
            -(it * 0.07f).roundToInt()
        } + fadeIn(animationSpec = tween(130, easing = StandardCurve))
    }

    fun navPopExit(tier: MotionTier): ExitTransition = when (tier) {
        MotionTier.REDUCED, MotionTier.LITE -> ExitTransition.None
        MotionTier.FULL -> slideOutHorizontally(animationSpec = tween(NAV_BACK_MS, easing = DecelCurve)) {
            (it * 0.20f).roundToInt()
        } + fadeOut(animationSpec = tween(115, easing = StandardCurve))
    }

    fun artworkCrossfadeIn(tier: MotionTier): EnterTransition = when (tier) {
        MotionTier.REDUCED -> EnterTransition.None
        MotionTier.LITE -> fadeIn(animationSpec = tween(100, easing = StandardCurve))
        MotionTier.FULL -> fadeIn(animationSpec = tween(ARTWORK_CROSSFADE_MS, easing = DecelCurve)) +
            scaleIn(initialScale = 0.96f, animationSpec = tween(ARTWORK_CROSSFADE_MS, easing = DecelCurve))
    }

    fun artworkCrossfadeOut(tier: MotionTier): ExitTransition = when (tier) {
        MotionTier.REDUCED -> ExitTransition.None
        MotionTier.LITE -> fadeOut(animationSpec = tween(80, easing = StandardCurve))
        MotionTier.FULL -> fadeOut(animationSpec = tween(135, easing = StandardCurve)) +
            scaleOut(targetScale = 1.02f, animationSpec = tween(135, easing = StandardCurve))
    }
}
