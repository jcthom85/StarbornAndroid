package com.example.starborn.domain.audio

sealed interface AudioCommand {
    val type: AudioCueType

    data class Play(
        override val type: AudioCueType,
        val cueId: String,
        val loop: Boolean = false,
        val fadeMs: Long = DEFAULT_FADE_MS,
        val gain: Float = 1f,
        val triggerHaptic: Boolean = false,
        val pitch: Float = 1f,
        val pan: Float = 0f,
        val restartFromBeginning: Boolean = false,
        val loopStartMs: Long? = null,
        val loopEndMs: Long? = null,
        val managedBed: Boolean = false,
        val retarget: Boolean = false,
        val pulse: SoundPulse? = null
    ) : AudioCommand

    data class Stop(
        override val type: AudioCueType,
        val cueId: String,
        val fadeMs: Long = DEFAULT_FADE_MS
    ) : AudioCommand

    data class Duck(
        override val type: AudioCueType,
        val gain: Float,
        val fadeMs: Long = DEFAULT_FADE_MS,
        // Cinematic shot gains can specify a level relative to the source file.
        val absoluteLevel: Boolean = false
    ) : AudioCommand

    data class Restore(
        override val type: AudioCueType,
        val fadeMs: Long = DEFAULT_FADE_MS
    ) : AudioCommand

    /**
     * Orthogonal short-lived sidechain impact dip (e.g., on critical hits, stability shatters,
     * and boss slams) that punches transients through the soundtrack and springs back automatically
     * without mutating persistent cinematic/voiceover duck state.
     */
    data class TransientDuck(
        override val type: AudioCueType = AudioCueType.MUSIC,
        val duckGain: Float = 0.64f,
        val attackMs: Long = 16L,
        val releaseMs: Long = 200L,
        val holdMs: Long = 0L
    ) : AudioCommand

    /**
     * Real-time analog low-pass filter muffling on streaming buses (0f = open 20kHz,
     * 1f = warm ~880Hz muffled menu/stasis/low-HP state).
     */
    data class SetMuffle(
        override val type: AudioCueType = AudioCueType.MUSIC,
        val amount: Float,
        val fadeMs: Long = 220L
    ) : AudioCommand

    companion object {
        private const val DEFAULT_FADE_MS = 400L
    }
}
