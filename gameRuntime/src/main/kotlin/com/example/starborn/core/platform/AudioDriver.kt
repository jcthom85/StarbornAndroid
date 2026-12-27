package com.example.starborn.core.platform

import com.example.starborn.domain.audio.AudioCommand
import com.example.starborn.domain.audio.AudioCueType

data class MusicTransportSnapshot(
    val cueId: String,
    val positionMs: Long,
    val durationMs: Long? = null,
    val isPlaying: Boolean = false,
    val isPaused: Boolean = false,
    val isEnded: Boolean = false,
    val outputLevel: Float? = null
)

/**
 * Cross-platform audio playback engine interface.
 */
interface AudioDriver {
    fun execute(command: AudioCommand)

    fun executeAll(commands: List<AudioCommand>) {
        commands.forEach(::execute)
    }

    fun setUserGain(type: AudioCueType, gain: Float)

    /** Clear session-only music positions when loading a save or starting a new game. */
    fun resetMusicPlayback() {}

    /** Snapshot active music stream state for synced UI transports (e.g., VHS screening deck). */
    fun musicTransportSnapshot(expectedCueId: String? = null): MusicTransportSnapshot? = null

    /** Pause or resume the active music stream without losing playback position. */
    fun setMusicPaused(paused: Boolean, expectedCueId: String? = null) {}

    /** Seek the active music stream to an absolute millisecond offset. */
    fun seekMusicTo(positionMs: Long, expectedCueId: String? = null) {}

    fun release()
}
