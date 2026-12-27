package com.example.starborn.feature.arcade.games.canopyhopper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class CanopyHopperEngineTest {
    @Test
    fun fixedStepSimulation_isDeterministicAcrossCadences() {
        val a = CanopyHopperEngine(42)
        val b = CanopyHopperEngine(42)
        val input = CanopyHopperInput(up = true, hop = true)

        repeat(60) { a.advance(1f / 60f, input) }
        repeat(30) { b.advance(1f / 30f, input) }

        val snapA = a.snapshot()
        val snapB = b.snapshot()
        assertEquals(snapA.hopperGridX, snapB.hopperGridX)
        assertEquals(snapA.hopperGridY, snapB.hopperGridY)
        assertEquals(snapA.score, snapB.score)
    }

    @Test
    fun forwardHop_increasesScore() {
        val engine = CanopyHopperEngine(7)
        val initialScore = engine.snapshot().score
        engine.advance(1f / 60f, CanopyHopperInput(up = true))
        assertTrue(engine.snapshot().score > initialScore)
        assertEquals(7, engine.snapshot().hopperGridY)
    }

    @Test
    fun reset_restoresFreshRun() {
        val engine = CanopyHopperEngine(7)
        repeat(60) { engine.advance(1f / 60f, CanopyHopperInput(up = true)) }
        engine.reset()
        val snap = engine.snapshot()
        assertFalse(snap.gameOver)
        assertEquals(3, snap.lives)
        assertEquals(0, snap.score)
        assertEquals(1, snap.multiplier)
        assertEquals(8, snap.hopperGridY)
        assertEquals(4, snap.hopperGridX)
    }

    @Test
    fun riverLogRiding_carriesHopperHorizontallyWithCurrent() {
        val engine = CanopyHopperEngine(42)
        // Find a non-eel log in Lane 3 and place the hopper directly onto it via private fields to test pure river drift
        val targetLog = engine.snapshot().platforms.first { it.lane == 3 && !it.isEel }
        val logCenter = (targetLog.x + targetLog.width * 0.5f).coerceIn(40f, 280f)
        CanopyHopperEngine::class.java.getDeclaredField("platforms").apply { isAccessible = true }.let { field ->
            @Suppress("UNCHECKED_CAST")
            val list = field.get(engine) as MutableList<CanopyPlatform>
            val idx = list.indexOfFirst { it.id == targetLog.id }
            list[idx] = list[idx].copy(x = logCenter - targetLog.width * 0.5f)
        }
        CanopyHopperEngine::class.java.getDeclaredField("gridY").apply { isAccessible = true }.setInt(engine, 3)
        CanopyHopperEngine::class.java.getDeclaredField("prevGridY").apply { isAccessible = true }.setInt(engine, 3)
        CanopyHopperEngine::class.java.getDeclaredField("pixelX").apply { isAccessible = true }.setFloat(engine, logCenter)
        CanopyHopperEngine::class.java.getDeclaredField("hopStartX").apply { isAccessible = true }.setFloat(engine, logCenter)
        CanopyHopperEngine::class.java.getDeclaredField("hopTargetX").apply { isAccessible = true }.setFloat(engine, logCenter)

        val beforeX = engine.snapshot().hopperPixelX
        repeat(30) { engine.advance(1f / 60f, CanopyHopperInput()) }
        val after = engine.snapshot()
        assertEquals("Hopper should still be alive riding the Lane-3 log", 3, after.lives)
        assertTrue(
            "Hopper must drift horizontally with the river log (before=$beforeX, after=${after.hopperPixelX})",
            abs(after.hopperPixelX - beforeX) > 10f
        )
    }
}
