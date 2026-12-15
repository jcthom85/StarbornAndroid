package com.example.starborn.feature.combat.ui.animations

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val LUNGE_FORWARD_MS = 110
private const val LUNGE_RETURN_MS = 160
private const val CAST_PEAK_HOLD_MS = 50

enum class CombatSide {
    PLAYER,
    ENEMY
}

enum class LungeAxis {
    X, Y
}

@Composable
fun Lungeable(
    modifier: Modifier = Modifier,
    side: CombatSide,
    triggerToken: Any?,
    distance: Dp = 24.dp,
    axis: LungeAxis = LungeAxis.X,
    directionSign: Float = 1f,
    holdAtPeak: Boolean = false,
    onFinished: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val offset = remember { Animatable(0f) }
    val density = LocalDensity.current
    val base = if (side == CombatSide.PLAYER) -1f else +1f
    val signedDirection = base * directionSign
    val resolvedDistance = distance

    LaunchedEffect(triggerToken) {
        if (triggerToken != null) {
            offset.snapTo(0f)
            val travel = with(density) { resolvedDistance.toPx() }
            if (travel == 0f) {
                onFinished?.invoke()
                return@LaunchedEffect
            }
            val delta = travel * signedDirection
            if (holdAtPeak) {
                offset.animateTo(
                    targetValue = 0f,
                    animationSpec = keyframes {
                        durationMillis = LUNGE_FORWARD_MS + LUNGE_RETURN_MS
                        0f at 0 using FastOutLinearInEasing
                        delta at LUNGE_FORWARD_MS
                        delta at (LUNGE_FORWARD_MS + CAST_PEAK_HOLD_MS) using LinearOutSlowInEasing
                    }
                )
            } else {
                offset.animateTo(
                    targetValue = delta,
                    animationSpec = tween(durationMillis = LUNGE_FORWARD_MS, easing = FastOutLinearInEasing)
                )
                offset.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = LUNGE_RETURN_MS, easing = LinearOutSlowInEasing)
                )
            }
            onFinished?.invoke()
        }
    }

    val translation = if (axis == LungeAxis.X) {
        offset.value to 0f
    } else {
        0f to offset.value
    }

    Box(modifier = modifier.graphicsLayer { translationX = translation.first; translationY = translation.second }) {
        content()
    }
}
