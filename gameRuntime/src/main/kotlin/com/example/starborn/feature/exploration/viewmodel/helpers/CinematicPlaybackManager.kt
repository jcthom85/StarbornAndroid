package com.example.starborn.feature.exploration.viewmodel.helpers

import com.example.starborn.domain.cinematic.CinematicInteraction
import com.example.starborn.domain.cinematic.CinematicInteractionKind
import com.example.starborn.domain.cinematic.CinematicPlaybackState
import com.example.starborn.domain.cinematic.CinematicStepType
import com.example.starborn.feature.exploration.viewmodel.CinematicStepUi
import com.example.starborn.feature.exploration.viewmodel.CinematicUiState
import java.util.Locale

object CinematicPlaybackManager {
    fun scrubDescription(text: String?, tokens: List<String>): String? {
        if (text.isNullOrBlank()) return null
        val source = requireNotNull(text)
        var updated = source
        tokens.forEach { token ->
            if (token.isNotBlank()) {
                updated = updated.replace(token, " ")
            }
        }
        val normalized = updated
            .replace(Regex("\\s{2,}"), " ")
            .replace(" ,", ",")
            .replace(" .", ".")
            .trim()
        val original = source.trim()
        return if (normalized.isEmpty() || normalized == original) null else normalized
    }

    fun toUiState(
        playback: CinematicPlaybackState,
        resolveEmotePortrait: (String, String?) -> String?,
        resolvePortraitKey: (String) -> String?,
        hasMailSlip: Boolean = false,
        sawFactorySweep: Boolean = true
    ): CinematicUiState {
        val steps = playback.scene.steps
        if (steps.isEmpty()) {
            return CinematicUiState(
                sceneId = playback.scene.id,
                title = playback.scene.title,
                backdrop = playback.scene.backdrop,
                presentation = playback.scene.presentation,
                ambientCue = playback.scene.ambientCue,
                skippable = playback.scene.skippable,
                fadeOnExit = playback.scene.fadeOnExit,
                preloadImages = playback.scene.steps.mapNotNull { it.imagePath }.distinct(),
                stepIndex = 0,
                stepCount = 0,
                step = CinematicStepUi(
                    type = CinematicStepType.NARRATION,
                    speaker = null,
                    text = "",
                    portrait = null
                )
            )
        }
        val safeIndex = playback.stepIndex.coerceIn(0, steps.lastIndex)
        // Keep the recorded traveler and the final reply identical on both routes.
        val original = steps[safeIndex]
        val step = if (playback.scene.id == "scene_cutter_sweep" && safeIndex == 0 && !sawFactorySweep) {
            original.copy(
                text = "Jed  “You’ve done this before.”\nNova  “Every shift.”",
                captionStyle = com.example.starborn.domain.cinematic.CinematicCaptionStyle.NARRATION
            )
        } else if (hasMailSlip && playback.scene.id == "scene_w6_receiver_home") {
            when (safeIndex) {
                0 -> original.copy(interaction = CinematicInteraction(
                    kind = CinematicInteractionKind.SLIDE_ALIGN,
                    prompt = "SLIDE TO TUNE · 87 kHz",
                    accentHex = "#FFC857"
                ))
                1 -> original.copy(text = "[Nova holds the dial at 87 kHz.] This is Elara calling 04-B. Can you hear me?")
                else -> original
            }
        } else original
        val portrait = step.portrait ?: step.speaker?.let { speaker ->
            resolveEmotePortrait(speaker, step.emote) ?: resolvePortraitKey(speaker)
        }
        val stepUi = CinematicStepUi(
            type = step.type,
            speaker = step.speaker,
            text = step.text,
            portrait = portrait,
            durationSeconds = step.durationSeconds,
            imagePath = step.imagePath,
            cameraMotion = step.cameraMotion,
            cameraStartScale = step.cameraStartScale,
            cameraEndScale = step.cameraEndScale,
            cameraStartX = step.cameraStartX,
            cameraEndX = step.cameraEndX,
            cameraStartY = step.cameraStartY,
            cameraEndY = step.cameraEndY,
            transition = step.transition,
            audioCue = step.audioCue,
            voiceCue = step.voiceCue,
            musicCue = step.musicCue,
            fadeOutSeconds = step.fadeOutSeconds,
            captionStyle = step.captionStyle,
            advanceMode = step.advanceMode,
            vfx = step.vfx,
            interaction = step.interaction,
            musicGain = step.musicGain
        )
        return CinematicUiState(
            sceneId = playback.scene.id,
            title = playback.scene.title,
            backdrop = playback.scene.backdrop,
            presentation = playback.scene.presentation,
            ambientCue = playback.scene.ambientCue,
            skippable = playback.scene.skippable,
            fadeOnExit = playback.scene.fadeOnExit,
            preloadImages = playback.scene.steps.mapNotNull { it.imagePath }.distinct(),
            stepIndex = safeIndex,
            stepCount = steps.size,
            step = stepUi
        )
    }
}
