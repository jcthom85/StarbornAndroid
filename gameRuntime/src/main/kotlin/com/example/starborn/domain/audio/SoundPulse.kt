package com.example.starborn.domain.audio

/** Physical timings travel with the committed sound event, even when the user mutes it. */
data class PulseBeat(val atMs: Int, val lengthMs: Int, val phone: Float, val low: Float, val high: Float)

enum class SoundPulse(vararg val beats: PulseBeat) {
    MARK(PulseBeat(0, 125, .52f, .22f, .44f)),
    BRASS(PulseBeat(0, 24, .55f, .04f, .52f), PulseBeat(155, 18, .32f, .03f, .30f)),
    FRENZY(PulseBeat(0, 48, .32f, .16f, .25f), PulseBeat(145, 48, .46f, .28f, .36f),
        PulseBeat(245, 48, .64f, .44f, .49f)),
    CLAW(PulseBeat(0, 62, .46f, .20f, .38f), PulseBeat(180, 62, .46f, .20f, .38f)),
    POUNCE(PulseBeat(0, 100, .68f, .52f, .22f)),
    LINK(PulseBeat(0, 35, .28f, .08f, .22f), PulseBeat(155, 65, .48f, .24f, .34f)),
    LATCH(PulseBeat(0, 20, .68f, .05f, .45f), PulseBeat(45, 55, .82f, .46f, .18f)),
    BUFFET(PulseBeat(0, 140, .26f, .20f, .12f)),
    TOUCHDOWN(PulseBeat(0, 95, .50f, .42f, .22f)),
    MEMORY(PulseBeat(0, 18, .22f, .04f, .15f)),
    PRESSURE(PulseBeat(0, 46, .42f, .24f, .18f)),
    RETURN(PulseBeat(0, 64, .32f, .12f, .26f)),
    WHEEL(PulseBeat(0, 28, .22f, .06f, .16f), PulseBeat(140, 32, .32f, .10f, .22f),
        PulseBeat(320, 40, .42f, .15f, .28f), PulseBeat(590, 58, .55f, .32f, .23f))
}

/** Independent sidechains. A new hit must not release an older, deeper warning. */
class DuckEnvelope {
    private data class Window(val start: Long, val command: AudioCommand.TransientDuck)
    private val windows = mutableListOf<Window>()
    fun add(now: Long, command: AudioCommand.TransientDuck) {
        windows.add(Window(now, command))
    }
    val active get() = windows.isNotEmpty()
    fun clear() = windows.clear()

    fun gain(now: Long): Float {
        var result = 1f
        val it = windows.iterator()
        while (it.hasNext()) {
            val (start, cmd) = it.next()
            val t = (now - start).coerceAtLeast(0L)
            val release = t - cmd.attackMs - cmd.holdMs
            val depth = 1f - cmd.duckGain.coerceIn(0f, 1f)
            val gain = when {
                t < cmd.attackMs -> 1f - depth * t / cmd.attackMs
                release < 0 -> 1f - depth
                release < cmd.releaseMs -> 1f - depth * (1f - release.toFloat() / cmd.releaseMs)
                else -> { it.remove(); 1f }
            }
            result = minOf(result, gain)
        }
        return result
    }
}
