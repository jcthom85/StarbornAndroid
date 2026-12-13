package com.example.starborn.ui.cinematic

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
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
    wideStasisArtwork: Boolean = false
): Painter {
    val effect = state.step.vfx.firstOrNull { it in panelCinematicEffects } ?: return painter
    if (effect == HARMONY_RECEIVER_REPLY && suppressFlashes) return painter
    val duration = (state.step.durationSeconds ?: 3.5).toFloat()
    val currentProgress = rememberUpdatedState(progress)
    return remember(painter, effect, duration, wideStasisArtwork) {
        CinematicPanelPainter(painter, effect, duration, wideStasisArtwork) { currentProgress.value }
    }
}

private class CinematicPanelPainter(
    private val artwork: Painter,
    private val effect: String,
    private val duration: Float,
    private val wideStasisArtwork: Boolean,
    private val progress: () -> Float
) : Painter() {
    override val intrinsicSize get() = artwork.intrinsicSize

    override fun DrawScope.onDraw() {
        with(artwork) { draw(size) }
        val time = progress()
        when (effect) {
            STASIS_CORRIDOR_SHADOW -> passInFrontOfStasisLamp(time)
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

    private fun DrawScope.passInFrontOfStasisLamp(progress: Float) {
        // A broad looming silhouette sweeps in from the right corridor, eclipsing the amber
        // floor lamp and staying dark right into the cut when the beast slams the pod glass.
        val sweep = FastOutSlowInEasing.transform(((progress - 0.46f) / 0.40f).coerceIn(0f, 1f))
        if (sweep <= 0f) return
        val lampX = if (wideStasisArtwork) 0.703f else 0.775f
        val lampY = if (wideStasisArtwork) 0.54f else 0.535f
        val lampRadius = if (wideStasisArtwork) 0.10f else 0.18f
        val unlitWall = Color(0xFF171520)

        // 1. Broad dark shadow sweeping from right edge inward across the corridor wall.
        val shadowCenterX = size.width * (1.12f - 0.44f * sweep)
        drawRect(
            brush = Brush.radialGradient(
                0f to unlitWall,
                0.52f to unlitWall.copy(alpha = 0.92f),
                1f to Color.Transparent,
                center = Offset(shadowCenterX, size.height * 0.54f),
                radius = size.width * (if (wideStasisArtwork) 0.34f else 0.54f)
            ),
            alpha = (sweep * 1.15f).coerceIn(0f, 0.95f),
            blendMode = BlendMode.Darken
        )

        // 2. Eclipse the amber lamp glow as the shadow reaches it, staying extinguished into the cut.
        val lampEclipse = FastOutSlowInEasing.transform(((progress - 0.54f) / 0.20f).coerceIn(0f, 1f))
        if (lampEclipse > 0f) {
            drawRect(
                brush = Brush.radialGradient(
                    0f to unlitWall,
                    0.45f to unlitWall,
                    1f to unlitWall.copy(alpha = 0f),
                    center = Offset(size.width * lampX, size.height * lampY),
                    radius = size.width * lampRadius
                ),
                alpha = lampEclipse * 0.96f,
                blendMode = BlendMode.Darken
            )
        }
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
