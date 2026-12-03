package com.example.starborn.data.assets

import com.example.starborn.domain.cinematic.CinematicScene
import com.example.starborn.domain.cinematic.CinematicBackdrop
import com.example.starborn.domain.cinematic.CinematicStep
import com.example.starborn.domain.cinematic.CinematicStepType
import com.example.starborn.domain.cinematic.CinematicAdvanceMode
import com.example.starborn.domain.cinematic.CinematicCameraMotion
import com.example.starborn.domain.cinematic.CinematicCaptionStyle
import com.example.starborn.domain.cinematic.CinematicInteraction
import com.example.starborn.domain.cinematic.CinematicInteractionEffect
import com.example.starborn.domain.cinematic.CinematicInteractionKind
import com.example.starborn.domain.cinematic.CinematicPresentation
import com.example.starborn.domain.cinematic.CinematicTransition
import com.example.starborn.domain.cinematic.parseCinematicVfxTags
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

class CinematicAssetDataSource(
    private val reader: AssetJsonReader,
    private val moshi: Moshi
) {
    fun loadScenes(): List<CinematicScene> {
        val type = Types.newParameterizedType(
            List::class.java,
            CinematicSceneAsset::class.java
        )
        val assets = reader.read<List<CinematicSceneAsset>>("cinematics.json", type) ?: emptyList()
        return assets.map(::toDomainScene)
    }

    private fun toDomainScene(asset: CinematicSceneAsset): CinematicScene {
        return CinematicScene(
            id = asset.id.orEmpty(),
            title = asset.title,
            backdrop = CinematicBackdrop.fromRaw(asset.backdrop),
            presentation = CinematicPresentation.fromRaw(asset.presentation),
            ambientCue = asset.ambientCue,
            skippable = asset.skippable ?: false,
            fadeOnExit = asset.fadeOnExit ?: false,
            fadeMusicOnExit = asset.fadeMusicOnExit ?: false,
            steps = asset.steps.orEmpty()
                .mapNotNull { step -> toDomainStep(step) }
        )
    }

    private fun toDomainStep(step: CinematicStepAsset?): CinematicStep? {
        if (step == null) return null
        val text = step.text ?: step.line ?: return null
        val type = CinematicStepType.fromRaw(step.type)
        return CinematicStep(
            type = type,
            speaker = step.speaker,
            text = text,
            portrait = step.portrait,
            durationSeconds = step.durationSeconds,
            emote = step.emote,
            imagePath = step.imagePath,
            cameraMotion = CinematicCameraMotion.fromRaw(step.cameraMotion),
            cameraStartScale = step.cameraStartScale,
            cameraEndScale = step.cameraEndScale,
            cameraStartX = step.cameraStartX,
            cameraEndX = step.cameraEndX,
            cameraStartY = step.cameraStartY,
            cameraEndY = step.cameraEndY,
            transition = CinematicTransition.fromRaw(step.transition),
            audioCue = step.audioCue,
            voiceCue = step.voiceCue,
            musicCue = step.musicCue,
            musicGain = step.musicGain,
            musicFadeOutMs = step.musicFadeOutMs,
            fadeOutSeconds = step.fadeOutSeconds,
            captionStyle = CinematicCaptionStyle.fromRaw(step.captionStyle, type),
            advanceMode = CinematicAdvanceMode.fromRaw(step.advanceMode),
            vfx = parseCinematicVfxTags(step.vfx),
            interaction = step.interaction?.let(::toDomainInteraction)
        )
    }

    private fun toDomainInteraction(asset: CinematicInteractionAsset): CinematicInteraction? {
        val prompt = asset.prompt?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return CinematicInteraction(
            kind = CinematicInteractionKind.fromRaw(asset.kind),
            prompt = prompt,
            holdSeconds = (asset.holdSeconds ?: 1.35).coerceIn(0.35, 5.0),
            anchorX = (asset.anchorX ?: 0.50).coerceIn(0.10, 0.90),
            anchorY = (asset.anchorY ?: 0.72).coerceIn(0.15, 0.90),
            accentHex = asset.accentHex?.trim()?.takeIf { it.isNotEmpty() },
            effectStyle = CinematicInteractionEffect.fromRaw(asset.effectStyle),
            startAudioCue = asset.startAudioCue?.trim()?.takeIf { it.isNotEmpty() },
            completeAudioCue = asset.completeAudioCue?.trim()?.takeIf { it.isNotEmpty() },
            duckMusicOnHold = asset.duckMusicOnHold ?: false
        )
    }
}

data class CinematicSceneAsset(
    val id: String? = null,
    val title: String? = null,
    val backdrop: String? = null,
    val presentation: String? = null,
    @Json(name = "ambient_cue") val ambientCue: String? = null,
    val skippable: Boolean? = null,
    @Json(name = "fade_on_exit") val fadeOnExit: Boolean? = null,
    @Json(name = "fade_music_on_exit") val fadeMusicOnExit: Boolean? = null,
    val steps: List<CinematicStepAsset>? = null
)

data class CinematicStepAsset(
    val type: String? = null,
    val speaker: String? = null,
    val text: String? = null,
    val line: String? = null,
    val portrait: String? = null,
    @Json(name = "duration_seconds") val durationSeconds: Double? = null,
    val emote: String? = null,
    @Json(name = "image") val imagePath: String? = null,
    @Json(name = "camera_motion") val cameraMotion: String? = null,
    @Json(name = "camera_start_scale") val cameraStartScale: Double? = null,
    @Json(name = "camera_end_scale") val cameraEndScale: Double? = null,
    @Json(name = "camera_start_x") val cameraStartX: Double? = null,
    @Json(name = "camera_end_x") val cameraEndX: Double? = null,
    @Json(name = "camera_start_y") val cameraStartY: Double? = null,
    @Json(name = "camera_end_y") val cameraEndY: Double? = null,
    val transition: String? = null,
    @Json(name = "audio_cue") val audioCue: String? = null,
    @Json(name = "voice_cue") val voiceCue: String? = null,
    @Json(name = "music_cue") val musicCue: String? = null,
    @Json(name = "music_gain") val musicGain: Float? = null,
    @Json(name = "music_fade_out_ms") val musicFadeOutMs: Long? = null,
    @Json(name = "fade_out_seconds") val fadeOutSeconds: Double? = null,
    @Json(name = "caption_style") val captionStyle: String? = null,
    @Json(name = "advance_mode") val advanceMode: String? = null,
    val vfx: String? = null,
    val interaction: CinematicInteractionAsset? = null
)

data class CinematicInteractionAsset(
    val kind: String? = null,
    val prompt: String? = null,
    @Json(name = "hold_seconds") val holdSeconds: Double? = null,
    @Json(name = "anchor_x") val anchorX: Double? = null,
    @Json(name = "anchor_y") val anchorY: Double? = null,
    @Json(name = "accent_hex") val accentHex: String? = null,
    @Json(name = "effect_style") val effectStyle: String? = null,
    @Json(name = "start_audio_cue") val startAudioCue: String? = null,
    @Json(name = "complete_audio_cue") val completeAudioCue: String? = null,
    @Json(name = "duck_music_on_hold") val duckMusicOnHold: Boolean? = null
)
