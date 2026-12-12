package com.hannah.eaglyric.ui.theme

import android.animation.ValueAnimator
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Shared motion tokens and directional transitions across EagLyric.
 * Uses a single smooth ease-out deceleration curve for entrances and glides,
 * and respects system reduced-motion preferences.
 */
object EaglyricMotion {
    const val MICRO_MS = 140
    const val SMALL_MS = 200
    const val PAGE_ENTER_MS = 360
    const val PAGE_EXIT_MS = 320
    const val THEME_REVEAL_MS = 780

    /** Immediate first-frame response with a long, velvety settle. */
    val GlideOutEasing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)

    /** Smooth perceptual expansion curve for the corner theme wave. */
    val ThemeWaveEasing = CubicBezierEasing(0.24f, 0.08f, 0.24f, 1.0f)

    fun forwardEnter(reducedMotion: Boolean): EnterTransition {
        if (reducedMotion) {
            return fadeIn(animationSpec = tween(MICRO_MS))
        }
        return slideInHorizontally(
            animationSpec = tween(durationMillis = PAGE_ENTER_MS, easing = GlideOutEasing),
            initialOffsetX = { fullWidth -> (fullWidth * 0.26f).toInt() }
        ) + fadeIn(
            animationSpec = tween(durationMillis = 250, easing = LinearOutSlowInEasing)
        )
    }

    fun forwardExit(reducedMotion: Boolean): ExitTransition {
        if (reducedMotion) {
            return fadeOut(animationSpec = tween(MICRO_MS))
        }
        return slideOutHorizontally(
            animationSpec = tween(durationMillis = PAGE_EXIT_MS, easing = GlideOutEasing),
            targetOffsetX = { fullWidth -> -(fullWidth * 0.22f).toInt() }
        ) + fadeOut(
            animationSpec = tween(durationMillis = 210)
        )
    }

    fun backwardEnter(reducedMotion: Boolean): EnterTransition {
        if (reducedMotion) {
            return fadeIn(animationSpec = tween(MICRO_MS))
        }
        return slideInHorizontally(
            animationSpec = tween(durationMillis = PAGE_ENTER_MS, easing = GlideOutEasing),
            initialOffsetX = { fullWidth -> -(fullWidth * 0.22f).toInt() }
        ) + fadeIn(
            animationSpec = tween(durationMillis = 250, easing = LinearOutSlowInEasing)
        )
    }

    fun backwardExit(reducedMotion: Boolean): ExitTransition {
        if (reducedMotion) {
            return fadeOut(animationSpec = tween(MICRO_MS))
        }
        return slideOutHorizontally(
            animationSpec = tween(durationMillis = PAGE_EXIT_MS, easing = GlideOutEasing),
            targetOffsetX = { fullWidth -> (fullWidth * 0.26f).toInt() }
        ) + fadeOut(
            animationSpec = tween(durationMillis = 210)
        )
    }
}

/**
 * Observes Android's system animator scale (`Settings.Global.ANIMATOR_DURATION_SCALE`)
 * so users who request reduced motion receive gentle opacity cross-fades instead of spatial sweeps.
 */
@Composable
fun rememberReducedMotion(): Boolean {
    val lifecycleOwner = LocalLifecycleOwner.current
    var reducedMotion by remember {
        mutableStateOf(!ValueAnimator.areAnimatorsEnabled())
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                reducedMotion = !ValueAnimator.areAnimatorsEnabled()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    return reducedMotion
}

enum class WindowWidthSize {
    COMPACT,
    MEDIUM,
    EXPANDED
}

@Composable
fun rememberWindowWidthSize(): WindowWidthSize {
    val widthDp = LocalConfiguration.current.screenWidthDp
    return when {
        widthDp < 600 -> WindowWidthSize.COMPACT
        widthDp < 840 -> WindowWidthSize.MEDIUM
        else -> WindowWidthSize.EXPANDED
    }
}

@Preview(name = "Phone", device = Devices.PHONE, showBackground = true)
@Preview(name = "Foldable", device = Devices.FOLDABLE, showBackground = true)
@Preview(name = "Tablet", device = Devices.TABLET, showBackground = true)
@Preview(name = "Desktop", device = Devices.DESKTOP, showBackground = true)
annotation class FormFactorPreviews
