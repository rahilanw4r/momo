package io.github.rahilanw4r.momo.core.designsystem.theme

import android.provider.Settings
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Central motion tokens and reusable animation specs for Momo.
 * Respects system animator duration scale so reduced-motion settings are honored.
 */
object MomoMotion {
    const val SHORT_MS = 120
    const val FAST_MS = 140
    const val MEDIUM_MS = 240
    const val STANDARD_MS = 240
    const val LONG_MS = 360
    const val EMPHASIZED_MS = 360
    const val SCREEN_MS = 300
    const val TRANSFORM_TO_ACTIVE_MS = 600
    const val TRANSFORM_TO_COZY_MS = 360

    val standardEasing: Easing = FastOutSlowInEasing

    fun <T> fastTween() = tween<T>(durationMillis = FAST_MS, easing = standardEasing)
    fun <T> standardTween() = tween<T>(durationMillis = STANDARD_MS, easing = standardEasing)
    fun <T> emphasizedTween() = tween<T>(durationMillis = EMPHASIZED_MS, easing = standardEasing)

    fun <T> springSnappy() = spring<T>(
        dampingRatio = 0.72f,
        stiffness = Spring.StiffnessMedium,
    )

    fun <T> springGentle() = spring<T>(
        dampingRatio = 0.82f,
        stiffness = Spring.StiffnessMediumLow,
    )

    fun screenEnter() = fadeIn(tween(SCREEN_MS, easing = standardEasing)) +
        slideInHorizontally(tween(SCREEN_MS, easing = standardEasing)) { fullWidth -> fullWidth / 16 }

    fun screenExit() = fadeOut(tween(FAST_MS, easing = standardEasing))

    fun screenPopEnter() = fadeIn(tween(SCREEN_MS, easing = standardEasing)) +
        slideInHorizontally(tween(SCREEN_MS, easing = standardEasing)) { fullWidth -> -fullWidth / 16 }

    fun screenPopExit() = fadeOut(tween(FAST_MS, easing = standardEasing)) +
        slideOutHorizontally(tween(SCREEN_MS, easing = standardEasing)) { fullWidth -> fullWidth / 16 }

    fun tabContentTransform(): ContentTransform =
        fadeIn(tween(STANDARD_MS, easing = standardEasing)) togetherWith
            fadeOut(tween(FAST_MS, easing = standardEasing))
}

/**
 * Returns true when the user has disabled or zeroed out system animator duration scale.
 */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            )
            scale == 0f
        }.getOrDefault(false)
    }
}
