package com.example.starborn.feature.arcade.games.harmonicpulse

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HarmonicPulseEngineTest {
    @Test
    fun fixedStepSimulation_isDeterministic() {
        val a = HarmonicPulseEngine(42)
        val b = HarmonicPulseEngine(42)
        val input = HarmonicPulseInput(tapLane0 = true)

        repeat(60) { a.advance(1f / 60f, input) }
        repeat(30) { b.advance(1f / 30f, input) }

        val snapA = a.snapshot()
        val snapB = b.snapshot()
        assertEquals(snapA.score, snapB.score)
        assertEquals(snapA.harmony, snapB.harmony, 0.001f)
    }

    @Test
    fun queuedTap_waitsForNextSimulationStep() {
        val engine = HarmonicPulseEngine(42)
        val idle = HarmonicPulseInput()
        val step = 1f / 60f
        val strikeY = HarmonicPulseEngine.STRIKE_LINE_Y
        var note = engine.snapshot().notes.firstOrNull { it.y >= strikeY }
        repeat(90) {
            if (note == null) {
                engine.advance(step, idle)
                note = engine.snapshot().notes.firstOrNull { it.y >= strikeY }
            }
        }
        val lane = requireNotNull(note).lane
        engine.queueTap(lane)
        engine.advance(step / 2, idle)
        assertEquals(0, engine.snapshot().combo)
        engine.advance(step / 2, idle)
        assertEquals(HitRating.PERFECT, engine.snapshot().lastRating)
        assertEquals(1, engine.snapshot().combo)
        assertEquals(0f, engine.snapshot().strikeAges[lane], 0.001f)
        assertEquals(1, engine.snapshot().strikeAges.count { it < HarmonicPulseEngine.STRIKE_EFFECT_SECONDS })
        repeat(24) { engine.advance(step, idle) }
        assertEquals(HarmonicPulseEngine.STRIKE_EFFECT_SECONDS, engine.snapshot().strikeAges[lane], 0.001f)
    }

    @Test
    fun reset_restoresFreshTrack() {
        val engine = HarmonicPulseEngine(7)
        repeat(60) { engine.advance(1f / 60f, HarmonicPulseInput(tapLane1 = true)) }
        engine.reset()
        val snap = engine.snapshot()
        assertFalse(snap.gameOver)
        assertEquals(75f, snap.harmony, 0.001f)
        assertEquals(0, snap.score)
        assertEquals(1, snap.multiplier)
        assertEquals(0, snap.combo)
    }

    @Test
    fun audioClockSync_convergesMonotonicallyWithoutBackwardJumps() {
        val engine = HarmonicPulseEngine(42)
        // Simulate an initial Bluetooth/ExoPlayer lead of +140ms during intro and steady playback
        var audioClock = 0.14f
        var previousSongTime = 0f
        repeat(180) {
            audioClock += 1f / 60f
            engine.advance(1f / 60f, HarmonicPulseInput(), audioSongTimeSeconds = audioClock)
            val currentSongTime = engine.snapshot().songTimeSeconds
            assertTrue(
                "Song time must advance monotonically ($currentSongTime < $previousSongTime)",
                currentSongTime >= previousSongTime
            )
            previousSongTime = currentSongTime
        }
        // Within 3 seconds of playback, engine songTime should be phase-locked within < 5ms of audioClock
        assertEquals(audioClock, engine.snapshot().songTimeSeconds, 0.005f)
    }

    @Test
    fun audioClockSync_ignoresStalePreSeekPositionAfterReset() {
        val engine = HarmonicPulseEngine(99)
        // Stale pre-seek 41.8s reported on the first frame after reset must not jump songTime to end of round
        engine.advance(1f / 60f, HarmonicPulseInput(), audioSongTimeSeconds = 41.8f)
        val snap = engine.snapshot()
        assertEquals(1, snap.round)
        assertTrue("Expected songTime near 1/60s, got ${snap.songTimeSeconds}", snap.songTimeSeconds < 0.1f)
    }

    @Test
    fun overdriveExpiry_resetsHarmonyBelowMaxPreventingInfiniteRetrigger() {
        val engine = HarmonicPulseEngine(42)
        // Drive simulation and hit notes squarely on the strike line until Overdrive triggers
        var triggeredOverdrive = false
        for (step in 0 until 2400) {
            val snap = engine.snapshot()
            val readyLanes = snap.notes
                .filter { !it.hit && !it.missed && kotlin.math.abs(it.y - HarmonicPulseEngine.STRIKE_LINE_Y) < 0.03f }
                .map { it.lane }
                .toSet()
            val input = HarmonicPulseInput(
                tapLane0 = 0 in readyLanes,
                tapLane1 = 1 in readyLanes,
                tapLane2 = 2 in readyLanes,
                tapLane3 = 3 in readyLanes
            )
            engine.advance(1f / 60f, input)
            // Release keys on next micro-step edge if needed
            if (readyLanes.isNotEmpty()) {
                engine.advance(0.0001f, HarmonicPulseInput())
            }
            if (engine.snapshot().overdriveSeconds > 0f) {
                triggeredOverdrive = true
                break
            }
        }
        assertTrue("Expected clean hits to trigger Overdrive at 100 harmony", triggeredOverdrive)

        // Advance past the 6.0s Overdrive window without missing (hitting any notes along the way)
        repeat(380) {
            val snap = engine.snapshot()
            val readyLanes = snap.notes
                .filter { !it.hit && !it.missed && kotlin.math.abs(it.y - HarmonicPulseEngine.STRIKE_LINE_Y) < 0.04f }
                .map { it.lane }
                .toSet()
            engine.advance(
                1f / 60f,
                HarmonicPulseInput(
                    tapLane0 = 0 in readyLanes,
                    tapLane1 = 1 in readyLanes,
                    tapLane2 = 2 in readyLanes,
                    tapLane3 = 3 in readyLanes
                )
            )
            if (readyLanes.isNotEmpty()) {
                engine.advance(0.0001f, HarmonicPulseInput())
            }
        }
        val afterExpiry = engine.snapshot()
        assertEquals(0f, afterExpiry.overdriveSeconds, 0.001f)
        assertTrue(
            "Harmony should reset below 100 on Overdrive expiry (got ${afterExpiry.harmony})",
            afterExpiry.harmony <= 75f
        )
    }
}
