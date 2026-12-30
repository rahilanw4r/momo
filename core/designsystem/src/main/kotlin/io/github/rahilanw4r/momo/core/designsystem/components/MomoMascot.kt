package io.github.rahilanw4r.momo.core.designsystem.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.rahilanw4r.momo.core.designsystem.R
import io.github.rahilanw4r.momo.core.designsystem.theme.MascotDisplayTeal
import io.github.rahilanw4r.momo.core.designsystem.theme.MomoMotion
import io.github.rahilanw4r.momo.core.designsystem.theme.MomoTheme
import io.github.rahilanw4r.momo.core.designsystem.theme.rememberReducedMotion
import io.github.rahilanw4r.momo.core.model.MascotForm
import io.github.rahilanw4r.momo.core.model.MascotState
import kotlin.math.sin

/**
 * Animated Momo mascot backed by the generated brand VectorDrawables (light + night).
 *
 * Character motion is intentionally restrained and tied to persisted [MascotState]:
 * - IDLE / PAUSED: gentle breathing
 * - LISTENING / WORKING / THINKING / WAITING_FOR_APPROVAL: subtle floating + soft halo pulse
 * - HAPPY / COMPLETED: one-shot celebratory bounce
 * - COZY -> ACTIVE transition: brief rising steam wisps
 * - Respects system reduced-motion settings automatically.
 */
@Composable
fun MomoMascot(
    state: MascotState,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    contentDescription: String? = null,
) {
    val reducedMotion = rememberReducedMotion()
    val attentionColor = MomoTheme.extended.attention
    val haloColor = when (state) {
        MascotState.WORKING, MascotState.LISTENING -> MascotDisplayTeal
        MascotState.THINKING -> MaterialTheme.colorScheme.primary
        MascotState.WAITING_FOR_APPROVAL -> attentionColor
        else -> Color.Transparent
    }

    // Track Cozy -> Active transition to trigger one-shot steam wisps.
    var previousForm by remember { mutableStateOf(state.form) }
    val steamProgress = remember { Animatable(0f) }
    val bounceOffset = remember { Animatable(0f) }

    LaunchedEffect(state, reducedMotion) {
        if (reducedMotion) {
            previousForm = state.form
            steamProgress.snapTo(0f)
            bounceOffset.snapTo(0f)
            return@LaunchedEffect
        }
        if (previousForm == MascotForm.COZY && state.form == MascotForm.ACTIVE) {
            steamProgress.snapTo(0f)
            steamProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = MomoMotion.TRANSFORM_TO_ACTIVE_MS),
            )
            steamProgress.snapTo(0f)
        }
        previousForm = state.form

        if (state == MascotState.HAPPY || state == MascotState.COMPLETED) {
            bounceOffset.snapTo(0f)
            bounceOffset.animateTo(-10f, tween(130, easing = EaseInOutSine))
            bounceOffset.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 420f))
        } else {
            bounceOffset.snapTo(0f)
        }
    }

    val ambient = rememberInfiniteTransition(label = "momo_ambient")
    val phase by if (reducedMotion) {
        remember { mutableStateOf(0f) }
    } else {
        ambient.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when (state) {
                        MascotState.WORKING, MascotState.LISTENING -> 1800
                        MascotState.THINKING -> 2200
                        MascotState.OFFLINE -> 4200
                        else -> 3400
                    },
                    easing = EaseInOutSine,
                ),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "momo_phase",
        )
    }

    val scaleY = when {
        reducedMotion -> 1f
        state == MascotState.IDLE || state == MascotState.PAUSED -> 1f + 0.028f * phase
        state == MascotState.OFFLINE -> 1f + 0.014f * phase
        state == MascotState.WORKING -> 1f + 0.02f * phase
        else -> 1f + 0.016f * phase
    }
    val scaleX = when {
        reducedMotion -> 1f
        state == MascotState.IDLE || state == MascotState.PAUSED -> 1f - 0.014f * phase
        else -> 1f - 0.008f * phase
    }
    val floatY = when {
        reducedMotion -> 0f
        state == MascotState.THINKING -> -5f * phase
        state == MascotState.WORKING -> -3f * phase
        state == MascotState.LISTENING -> -2.5f * phase
        else -> -1.5f * phase
    }
    val tiltDeg = when {
        reducedMotion -> 0f
        state == MascotState.THINKING -> -2.2f + 4.4f * phase
        state == MascotState.CURIOUS -> -3f + 2f * phase
        state == MascotState.CONFUSED -> 2.5f - 5f * phase
        else -> 0f
    }
    val alpha = if (state == MascotState.OFFLINE) 0.85f else 1f
    val showHalo = haloColor != Color.Transparent && size >= 40.dp && !reducedMotion

    val transitionDuration = if (reducedMotion) {
        0
    } else if (state.form == MascotForm.ACTIVE) {
        MomoMotion.TRANSFORM_TO_ACTIVE_MS
    } else {
        MomoMotion.TRANSFORM_TO_COZY_MS
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        if (showHalo) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val baseRadius = this.size.minDimension * 0.42f
                val pulseRadius = baseRadius * (1.0f + 0.10f * phase)
                drawCircle(
                    color = haloColor.copy(alpha = 0.18f * (1f - 0.45f * phase)),
                    radius = pulseRadius,
                )
            }
        }

        AnimatedContent(
            targetState = state,
            transitionSpec = {
                if (reducedMotion) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else {
                    (fadeIn(tween(transitionDuration)) + scaleIn(tween(transitionDuration), initialScale = 0.94f)) togetherWith
                        fadeOut(tween(transitionDuration / 2))
                }
            },
            label = "momo_mascot_expression",
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    this.scaleX = scaleX
                    this.scaleY = scaleY
                    this.translationY = (floatY + bounceOffset.value) * density
                    this.rotationZ = tiltDeg
                    this.alpha = alpha
                },
        ) { targetState ->
            Image(
                painter = painterResource(id = targetState.drawableRes()),
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Brief rising steam wisps when Cozy Momo transforms into Active Momo.
        if (steamProgress.value > 0f && size >= 40.dp && !reducedMotion) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val p = steamProgress.value
                val wispAlpha = (1f - p).coerceIn(0f, 1f) * 0.7f
                val w = this.size.width
                val h = this.size.height
                val stroke = Stroke(width = (w * 0.028f).coerceAtLeast(2f), cap = StrokeCap.Round)
                listOf(0.38f, 0.50f, 0.62f).forEachIndexed { idx, frac ->
                    val startX = w * frac + sin(p * 6f + idx) * (w * 0.02f)
                    val baseY = h * (0.24f - p * 0.16f)
                    drawLine(
                        color = MascotDisplayTeal.copy(alpha = wispAlpha),
                        start = Offset(startX, baseY),
                        end = Offset(startX, baseY - h * 0.08f),
                        strokeWidth = stroke.width,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}

private fun MascotState.drawableRes(): Int = when (this) {
    MascotState.IDLE -> R.drawable.momo_expr_idle
    MascotState.LISTENING -> R.drawable.momo_expr_listening
    MascotState.THINKING -> R.drawable.momo_expr_thinking
    MascotState.HAPPY -> R.drawable.momo_expr_happy
    MascotState.CURIOUS -> R.drawable.momo_expr_curious
    MascotState.CONFUSED -> R.drawable.momo_expr_confused
    MascotState.WAITING_FOR_APPROVAL -> R.drawable.momo_expr_approval
    MascotState.WORKING -> R.drawable.momo_expr_working
    MascotState.PAUSED -> R.drawable.momo_expr_paused
    MascotState.COMPLETED -> R.drawable.momo_expr_completed
    MascotState.ERROR -> R.drawable.momo_expr_error
    MascotState.OFFLINE -> R.drawable.momo_expr_offline
}
