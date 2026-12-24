package com.mgdevlab.opennutrilens.core.designsystem

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Explicit cubic-bezier control points mirrored 1:1 from `docs/design-system/tokens.json` (`motion`).
 */
@Immutable
data class CubicBezierSpec(
    val a: Float,
    val b: Float,
    val c: Float,
    val d: Float,
) {
    fun toEasing(): Easing = CubicBezierEasing(a, b, c, d)
}

/**
 * Unified motion tokens and reduced-motion-aware animation factories
 * mirrored 1:1 from `docs/design-system/tokens.json` (`motion`).
 */
@Immutable
data class AppMotion(
    val shortMs: Int = 180,
    val mediumMs: Int = 280,
    val emphasisMs: Int = 550,
    val ambientMs: Int = 1200,
    val staggerStepMs: Int = 45,
    val standardEasingSpec: CubicBezierSpec = CubicBezierSpec(0.4f, 0.0f, 0.2f, 1.0f),
    val exitEasingSpec: CubicBezierSpec = CubicBezierSpec(0.4f, 0.0f, 1.0f, 1.0f),
    val slideOffset: Dp = 16.dp,
    val pressScale: Float = 0.97f,
    val reducedMotion: Boolean = false,
) {
    val standardEasing: Easing get() = standardEasingSpec.toEasing()
    val exitEasing: Easing get() = exitEasingSpec.toEasing()

    fun effectiveDurationMs(durationMs: Int): Int =
        if (reducedMotion) 0 else durationMs.coerceAtLeast(0)

    fun staggerDelayMs(index: Int): Int =
        if (reducedMotion) 0 else (index.coerceAtLeast(0) * staggerStepMs)

    fun <T> shortTween(delayMillis: Int = 0): TweenSpec<T> =
        tween(
            durationMillis = effectiveDurationMs(shortMs),
            delayMillis = effectiveDurationMs(delayMillis),
            easing = standardEasing,
        )

    fun <T> mediumTween(delayMillis: Int = 0): TweenSpec<T> =
        tween(
            durationMillis = effectiveDurationMs(mediumMs),
            delayMillis = effectiveDurationMs(delayMillis),
            easing = standardEasing,
        )

    fun <T> emphasisTween(delayMillis: Int = 0): TweenSpec<T> =
        tween(
            durationMillis = effectiveDurationMs(emphasisMs),
            delayMillis = effectiveDurationMs(delayMillis),
            easing = standardEasing,
        )

    fun <T> exitTween(): TweenSpec<T> =
        tween(
            durationMillis = effectiveDurationMs(shortMs),
            easing = exitEasing,
        )

    fun <T> ambientTween(linear: Boolean = false): TweenSpec<T> =
        tween(
            durationMillis = effectiveDurationMs(ambientMs),
            easing = if (linear) LinearEasing else standardEasing,
        )

    fun <T> tactileSpring(): FiniteAnimationSpec<T> =
        if (reducedMotion) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium,
            )
        }

    companion object {
        val Default: AppMotion = AppMotion()

        fun reduced(): AppMotion = AppMotion(
            shortMs = 0,
            mediumMs = 0,
            emphasisMs = 0,
            ambientMs = 0,
            staggerStepMs = 0,
            slideOffset = 0.dp,
            pressScale = 1.0f,
            reducedMotion = true,
        )

        fun forReducedMotion(isReduced: Boolean): AppMotion =
            if (isReduced) reduced() else Default
    }
}

val LocalAppMotion = staticCompositionLocalOf { AppMotion.Default }
