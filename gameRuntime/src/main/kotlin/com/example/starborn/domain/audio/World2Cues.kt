package com.example.starborn.domain.audio

import com.example.starborn.domain.audio.AudioCueType.*
import kotlinx.coroutines.delay

/** Offsets are relative to an accepted action, never to time spent reading a prompt. */
object World2Cues {
    data class Beat(val ms: Long, val command: AudioCommand)

    fun sound(id: String, gain: Float, pulse: SoundPulse? = null, type: AudioCueType = UI) =
        AudioCommand.Play(type, id, gain = gain, fadeMs = 0L, pulse = pulse)

    fun dip(music: Float, bed: Float?, attack: Long, hold: Long, release: Long) = buildList {
        add(AudioCommand.TransientDuck(MUSIC, music, attack, release, hold))
        if (bed != null) add(AudioCommand.TransientDuck(AMBIENT, bed, attack, release, hold))
    }

    private const val FORK = "amb_w1_fork_87khz_lock"
    private const val LOCK = "sfx_w1_chime_harmonic_lock"
    private const val GATE = "sfx_w2_chime_gate"

    // Play the brief Fork sample as a one-shot, independent of the room loop.
    val gate = listOf(
        Beat(0, sound(FORK, .30f, SoundPulse.MEMORY)),
        Beat(260, sound(LOCK, .25f)),
        Beat(570, AudioCommand.Stop(UI, FORK, 80)),
        Beat(570, AudioCommand.Stop(UI, LOCK, 80)),
        Beat(680, sound(GATE, .68f, SoundPulse.LATCH))
    )

    private fun motif(id: String, gain: Float, touch: SoundPulse, length: Long, start: Long) = listOf(
        Beat(start, sound(id, gain, touch)),
        Beat(start + length - 40, AudioCommand.Stop(UI, id, 40))
    )

    private val memory = motif(FORK, .34f, SoundPulse.MEMORY, 320, 0)
    private fun pressure(start: Long, gain: Float = .20f) = motif(LOCK, gain, SoundPulse.PRESSURE, 310, start)
    private fun answer(start: Long, gain: Float = .38f, length: Long = 1200) =
        motif(GATE, gain, SoundPulse.RETURN, length, start)

    fun motifFor(milestone: String): List<Beat> = when (milestone) {
        "ms_w2_murals_read" -> memory + pressure(440) + answer(880)
        "ms_w2_sq04_complete" -> memory + pressure(440) + answer(880, .38f, 1595)
        "ms_w2_crystal_west_seated" -> memory
        "ms_w2_crystal_east_seated" -> pressure(0)
        "ms_w2_crystal_north_seated" -> answer(0)
        "ms_w2_source_horn_stabilized" -> pressure(0, .16f)
        "ms_w2_source_cup_grounded" -> answer(0, .26f)
        "ms_w2_source_breakers_starved" -> listOf(Beat(0, sound("sfx_tinkering_ratchet", .34f)))
        else -> emptyList()
    }

    fun boarding(cue: String): List<AudioCommand> =
        if (cue == "sfx_w2_astra_launch") dip(.78f, .75f, 80, 650, 480) +
            sound("sfx_door_airlock_close", .50f)
        else listOf(sound(cue, .52f))

    fun wheel(open: Boolean): List<Beat> = if (open) listOf(
        Beat(0, sound("sfx_tinkering_ratchet", .42f, SoundPulse.WHEEL)),
        Beat(590, sound("sfx_door_airlock_close", .34f))
    ) else listOf(
        Beat(0, sound("sfx_door_airlock_close", .34f, SoundPulse.LATCH)),
        Beat(390, AudioCommand.Stop(UI, "sfx_door_airlock_close", 90))
    )

    val unseal = listOf(
        Beat(0, AudioCommand.Duck(AMBIENT, 0f, 90)),
        Beat(0, sound("sfx_w2_stasis_release", .35f)),
        Beat(540, AudioCommand.Stop(UI, "sfx_w2_stasis_release", 120)),
        Beat(960, sound("sfx_w2_orion_first_breath", .88f)),
        Beat(3430, AudioCommand.Restore(AMBIENT, 850))
    )

    suspend fun perform(beats: List<Beat>, emit: (List<AudioCommand>) -> Unit) {
        var clock = 0L
        val active = mutableSetOf<AudioCommand.Play>()
        try {
            for ((time, group) in beats.groupBy { it.ms }) {
                delay(time - clock)
                clock = time
                val commands = group.map { it.command }
                commands.forEach { cmd ->
                    if (cmd is AudioCommand.Play) active += cmd
                    if (cmd is AudioCommand.Stop) active.removeAll { it.type == cmd.type && it.cueId == cmd.cueId }
                }
                emit(commands)
            }
        } catch (cancel: kotlinx.coroutines.CancellationException) {
            emit(active.map { AudioCommand.Stop(it.type, it.cueId, 65) })
            throw cancel
        }
    }
}
