package com.example.starborn.domain.cinematic

data class CinematicScene(
    val id: String,
    val title: String? = null,
    val backdrop: CinematicBackdrop = CinematicBackdrop.ROOM,
    val presentation: CinematicPresentation = CinematicPresentation.CARD,
    val ambientCue: String? = null,
    val skippable: Boolean = false,
    val fadeOnExit: Boolean = false,
    val fadeMusicOnExit: Boolean = false,
    val steps: List<CinematicStep> = emptyList()
)

enum class CinematicPresentation {
    CARD,
    ILLUSTRATED;

    companion object {
        fun fromRaw(raw: String?): CinematicPresentation = when (raw?.lowercase()) {
            "illustrated" -> ILLUSTRATED
            else -> CARD
        }
    }
}

enum class CinematicBackdrop {
    ROOM,
    BLACK;

    companion object {
        fun fromRaw(raw: String?): CinematicBackdrop = when (raw?.lowercase()) {
            "black" -> BLACK
            else -> ROOM
        }
    }
}

data class CinematicStep(
    val type: CinematicStepType,
    val speaker: String? = null,
    val text: String,
    val portrait: String? = null,
    val durationSeconds: Double? = null,
    val emote: String? = null,
    val imagePath: String? = null,
    val cameraMotion: CinematicCameraMotion = CinematicCameraMotion.NONE,
    val cameraStartScale: Double? = null,
    val cameraEndScale: Double? = null,
    val cameraStartX: Double? = null,
    val cameraEndX: Double? = null,
    val cameraStartY: Double? = null,
    val cameraEndY: Double? = null,
    val transition: CinematicTransition = CinematicTransition.FADE,
    val audioCue: String? = null,
    val voiceCue: String? = null,
    /**
     * Starts a music track on the music layer for the rest of the scene. Unlike
     * [audioCue] (a one-shot on the UI layer) this is routed through AudioRouter so
     * the track is handed over cleanly when the next room's audio applies.
     */
    val musicCue: String? = null,
    /** Fades the music layer to this level, including when the current cue carries over. */
    val musicGain: Float? = null,
    /** Fade duration for a music stop authored on this shot. */
    val musicFadeOutMs: Long? = null,
    /**
     * Dims this step's frame to black over the final N seconds of its duration.
     * Steps otherwise only fade in, so without this the last step of a scene pops
     * off in a single frame.
     */
    val fadeOutSeconds: Double? = null,
    val captionStyle: CinematicCaptionStyle = CinematicCaptionStyle.NARRATION,
    val advanceMode: CinematicAdvanceMode = CinematicAdvanceMode.DEFAULT,
    val vfx: List<String> = emptyList(),
    val interaction: CinematicInteraction? = null
) {
    fun resolvedAdvanceMode(): CinematicAdvanceMode = when {
        interaction != null -> CinematicAdvanceMode.INTERACT
        advanceMode != CinematicAdvanceMode.DEFAULT -> advanceMode
        else -> CinematicAdvanceMode.AUTO
    }
}

enum class CinematicAdvanceMode {
    DEFAULT,
    AUTO,
    TAP,
    INTERACT;

    companion object {
        fun fromRaw(raw: String?): CinematicAdvanceMode = when (raw?.trim()?.lowercase()) {
            "auto" -> AUTO
            "tap" -> TAP
            "interact", "interactive" -> INTERACT
            else -> DEFAULT
        }
    }
}

enum class CinematicInteractionKind {
    TAP,
    HOLD,
    SWIPE_UP,
    PULL_DOWN,
    SLIDE_ALIGN;

    val isDirectionalDrag: Boolean
        get() = this == SWIPE_UP || this == PULL_DOWN || this == SLIDE_ALIGN

    companion object {
        fun fromRaw(raw: String?): CinematicInteractionKind = when (raw?.trim()?.lowercase()) {
            "tap" -> TAP
            "swipe_up", "slide_up" -> SWIPE_UP
            "pull_down", "swipe_down", "slide_down" -> PULL_DOWN
            "slide_align", "align", "swipe_right" -> SLIDE_ALIGN
            else -> HOLD
        }
    }
}

enum class CinematicInteractionEffect {
    HARMONIC_CHARGE,
    BRASS_CONDUIT,
    CRYO_FROST,
    CRYO_THAW,
    ARC_STEADY,
    BRACE_IMPACT,
    FORGE_STRIKE,
    SOURCE_CHORD;

    companion object {
        fun fromRaw(raw: String?): CinematicInteractionEffect = when (raw?.trim()?.lowercase()) {
            "brass_conduit" -> BRASS_CONDUIT
            "cryo_frost" -> CRYO_FROST
            "cryo_thaw" -> CRYO_THAW
            "arc_steady" -> ARC_STEADY
            "brace_impact" -> BRACE_IMPACT
            "forge_strike" -> FORGE_STRIKE
            "source_chord" -> SOURCE_CHORD
            else -> HARMONIC_CHARGE
        }
    }
}

data class CinematicInteraction(
    val kind: CinematicInteractionKind = CinematicInteractionKind.HOLD,
    val prompt: String,
    val holdSeconds: Double = 1.35,
    val anchorX: Double = 0.50,
    val anchorY: Double = 0.72,
    val accentHex: String? = null,
    val effectStyle: CinematicInteractionEffect = CinematicInteractionEffect.HARMONIC_CHARGE,
    val startAudioCue: String? = null,
    val completeAudioCue: String? = null,
    val duckMusicOnHold: Boolean = false
)

fun parseCinematicVfxTags(raw: String?): List<String> =
    raw?.split(',', ';', '|')
        ?.map { it.trim().lowercase() }
        ?.filter { it.isNotEmpty() }
        ?.distinct()
        ?: emptyList()

enum class CinematicCameraMotion {
    NONE,
    SLOW_PUSH,
    DRIFT_LEFT,
    DRIFT_RIGHT;

    companion object {
        fun fromRaw(raw: String?): CinematicCameraMotion = when (raw?.lowercase()) {
            "slow_push" -> SLOW_PUSH
            "drift_left" -> DRIFT_LEFT
            "drift_right" -> DRIFT_RIGHT
            else -> NONE
        }
    }
}

enum class CinematicTransition {
    FADE,
    CUT;

    companion object {
        fun fromRaw(raw: String?): CinematicTransition = when (raw?.lowercase()) {
            "cut" -> CUT
            else -> FADE
        }
    }
}

enum class CinematicCaptionStyle {
    LOCATION,
    TITLE_PLATE,
    ALERT_STRIP,
    SUBTITLE,
    SYSTEM,
    NARRATION,
    DIALOGUE,
    NONE;

    companion object {
        fun fromRaw(raw: String?, type: CinematicStepType): CinematicCaptionStyle = when (raw?.lowercase()) {
            "location" -> LOCATION
            "title_plate" -> TITLE_PLATE
            "alert_strip" -> ALERT_STRIP
            "subtitle" -> SUBTITLE
            "system" -> SYSTEM
            "dialogue" -> DIALOGUE
            "none" -> NONE
            "narration" -> NARRATION
            else -> if (type == CinematicStepType.DIALOGUE) DIALOGUE else NARRATION
        }
    }
}

enum class CinematicStepType {
    DIALOGUE,
    NARRATION,
    MESSAGE;

    companion object {
        fun fromRaw(raw: String?): CinematicStepType {
            return when (raw?.lowercase()) {
                "dialogue" -> DIALOGUE
                "message" -> MESSAGE
                "narration", "narrate" -> NARRATION
                else -> NARRATION
            }
        }
    }
}
