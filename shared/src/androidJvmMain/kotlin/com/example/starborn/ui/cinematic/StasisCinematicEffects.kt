package com.example.starborn.ui.cinematic

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import com.example.starborn.domain.audio.AudioCommand
import com.example.starborn.domain.audio.AudioCueType
import com.example.starborn.feature.exploration.viewmodel.CinematicUiState
import kotlin.math.sin

private const val STASIS_CORRIDOR_SHADOW = "stasis_corridor_shadow"
private const val HARMONY_RECEIVER_REPLY = "harmony_receiver_reply"
internal val panelCinematicEffects = setOf(STASIS_CORRIDOR_SHADOW, HARMONY_RECEIVER_REPLY)

@Composable
fun rememberCinematicPanelPainter(
    painter: Painter,
    state: CinematicUiState,
    progress: Float,
    suppressFlashes: Boolean,
    stasisFramingWidth: Float = 1f
): Painter {
    val effect = state.step.vfx.firstOrNull { it in panelCinematicEffects } ?: return painter
    if (effect == HARMONY_RECEIVER_REPLY && suppressFlashes) return painter
    val duration = (state.step.durationSeconds ?: 3.5).toFloat()
    val currentProgress = rememberUpdatedState(progress)
    return remember(painter, effect, duration, stasisFramingWidth) {
        CinematicPanelPainter(painter, effect, duration, stasisFramingWidth) { currentProgress.value }
    }
}

private class CinematicPanelPainter(
    private val artwork: Painter,
    private val effect: String,
    private val duration: Float,
    private val stasisFramingWidth: Float,
    private val progress: () -> Float
) : Painter() {
    override val intrinsicSize get() = artwork.intrinsicSize

    override fun DrawScope.onDraw() {
        with(artwork) { draw(size) }
        val time = progress()
        when (effect) {
            STASIS_CORRIDOR_SHADOW -> {
                // Follow the painted highlights even when a tall phone crops out the lamp.
                shade(0.88f, 0.58f, 0.30f, 0.55f, time, startsAt = 0.40f)
                shade(0.65f, 0.57f, 0.25f, 0.65f, time, startsAt = 0.48f)
                shade(0.48f, 0.79f, 0.20f, 0.48f, time, startsAt = 0.54f)
            }
            HARMONY_RECEIVER_REPLY -> receiverReply(time * duration)
        }
    }

    private fun DrawScope.receiverReply(elapsedSeconds: Float) {
        // Match the two transients in sfx_w1_resonance_pair, at 40 and 360 ms.
        val intensity = maxOf(receiverPulse(elapsedSeconds - 0.04f), receiverPulse(elapsedSeconds - 0.36f))
        if (intensity <= 0f) return
        drawRect(
            brush = Brush.radialGradient(
                listOf(Color(0xFFFF895F), Color(0xFFEA322A).copy(alpha = 0.35f), Color.Transparent),
                center = Offset(size.width * 0.673f, size.height * 0.292f),
                radius = size.width * 0.15f
            ),
            alpha = 0.68f * intensity
        )
    }

    private fun receiverPulse(elapsedSeconds: Float): Float =
        sin((elapsedSeconds / 0.24f).coerceIn(0f, 1f) * Math.PI).toFloat().coerceAtLeast(0f)

    private fun DrawScope.shade(
        x: Float, y: Float, radius: Float, opacity: Float, progress: Float, startsAt: Float
    ) {
        val strength = FastOutSlowInEasing.transform(((progress - startsAt) / 0.24f).coerceIn(0f, 1f))
        if (strength <= 0f) return
        drawRect(
            brush = Brush.radialGradient(
                0f to Color.Black,
                0.30f to Color.Black,
                1f to Color.Transparent,
                center = Offset(size.width * (0.5f + (x - 0.5f) * stasisFramingWidth), size.height * y),
                radius = size.width * radius * stasisFramingWidth
            ),
            alpha = strength * opacity
        )
    }
}

@Composable
fun StasisSealAmbience(
    state: CinematicUiState,
    activeAmbientCue: String?,
    execute: (AudioCommand) -> Unit
) {
    val sealed = state.sceneId == "intro_prologue" && activeAmbientCue == "amb_intro_containment_pressure" &&
        (state.step.audioCue == "sfx_intro_stasis_lock" || state.step.audioCue == "sfx_intro_beast_strike" ||
            STASIS_CORRIDOR_SHADOW in state.step.vfx)
    val send = rememberUpdatedState(execute)
    DisposableEffect(sealed) {
        if (sealed) send.value(AudioCommand.Duck(AudioCueType.AMBIENT, gain = 0.52f, fadeMs = 650L))
        onDispose {
            if (sealed) send.value(AudioCommand.Restore(AudioCueType.AMBIENT, fadeMs = 180L))
        }
    }
}
