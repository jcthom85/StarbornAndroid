package com.example.starborn.ui.cinematic

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.painter.Painter
import com.example.starborn.domain.audio.AudioCommand
import com.example.starborn.domain.audio.AudioCueType
import com.example.starborn.feature.exploration.viewmodel.CinematicUiState
import kotlin.math.sin

private const val HARMONY_RECEIVER_REPLY = "harmony_receiver_reply"
internal val panelCinematicEffects = setOf(HARMONY_RECEIVER_REPLY, "bunk_projector", "shield_stars")

@Composable
fun rememberCinematicPanelPainter(
    painter: Painter,
    state: CinematicUiState,
    progress: Float,
    suppressFlashes: Boolean,
    wideStasisArtwork: Boolean = false
): Painter {
    val effect = state.step.vfx.firstOrNull { it in panelCinematicEffects } ?: return painter
    if (effect == HARMONY_RECEIVER_REPLY && suppressFlashes) return painter
    val duration = (state.step.durationSeconds ?: 3.5).toFloat()
    val currentProgress = rememberUpdatedState(if (suppressFlashes) 1f else progress)
    return remember(painter, effect, duration, wideStasisArtwork) {
        CinematicPanelPainter(painter, effect, duration) { currentProgress.value }
    }
}

private class CinematicPanelPainter(
    private val artwork: Painter,
    private val effect: String,
    private val duration: Float,
    private val progress: () -> Float
) : Painter() {
    override val intrinsicSize get() = artwork.intrinsicSize

    override fun DrawScope.onDraw() {
        if (effect == "shield_stars") {
            // The title artwork includes a planet. Keep the horizon out of the pod's view.
            scale(1.33f, pivot = Offset(size.width * .5f, 0f)) {
                with(artwork) { draw(size) }
            }
        } else {
            with(artwork) { draw(size) }
        }
        val time = progress()
        when (effect) {
            HARMONY_RECEIVER_REPLY -> receiverReply(time * duration)
            "bunk_projector" -> drawNovaStars(time * duration, projected = true)
            "shield_stars" -> drawNovaStars(time * duration, projected = false)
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
}

@Composable
fun StasisSealAmbience(
    state: CinematicUiState,
    activeAmbientCue: String?,
    execute: (AudioCommand) -> Unit
) {
    val sealed = state.sceneId == "intro_prologue" && activeAmbientCue == "amb_intro_containment_pressure" &&
        (state.step.audioCue == "sfx_intro_stasis_lock" || state.step.audioCue == "sfx_intro_beast_strike" ||
            state.step.imagePath?.contains("stasis_stillness") == true)
    val send = rememberUpdatedState(execute)
    DisposableEffect(sealed) {
        if (sealed) send.value(AudioCommand.Duck(AudioCueType.AMBIENT, gain = 0.52f, fadeMs = 650L))
        onDispose {
            if (sealed) send.value(AudioCommand.Restore(AudioCueType.AMBIENT, fadeMs = 180L))
        }
    }
}
