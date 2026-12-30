package io.github.rahilanw4r.momo.core.designsystem.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.rahilanw4r.momo.core.designsystem.R
import io.github.rahilanw4r.momo.core.designsystem.theme.MomoMotion
import io.github.rahilanw4r.momo.core.model.MascotForm
import io.github.rahilanw4r.momo.core.model.MascotState

/**
 * Displays Momo using the generated VectorDrawables from brand/android/res/.
 * Automatically switches between Cozy and Active forms with a lightweight crossfade.
 */
@Composable
fun MomoMascot(
    state: MascotState,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    contentDescription: String? = null,
) {
    val durationMs = if (state.form == MascotForm.ACTIVE) {
        MomoMotion.TRANSFORM_TO_ACTIVE_MS
    } else {
        MomoMotion.TRANSFORM_TO_COZY_MS
    }

    Crossfade(
        targetState = state,
        animationSpec = tween(durationMillis = durationMs),
        label = "momo_mascot_state",
        modifier = modifier.size(size),
    ) { targetState ->
        Image(
            painter = painterResource(id = targetState.drawableRes()),
            contentDescription = contentDescription,
            modifier = Modifier.size(size),
        )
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
