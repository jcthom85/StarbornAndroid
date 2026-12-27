package com.example.starborn.feature.arcade.games.deepmine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class DeepMineEngineTest {
    @Test
    fun fixedStepSimulation_isDeterministicAcrossRenderCadences() {
        val a = DeepMineEngine(42)
        val b = DeepMineEngine(42)
        val input = DeepMineInput(right = true, boost = true)

        repeat(60) { a.advance(1f / 60f, input) }
        repeat(30) { b.advance(1f / 30f, input) }

        val first = a.snapshot()
        val second = b.snapshot()
        assertEquals(first.shipX, second.shipX, .001f)
        assertEquals(first.shipY, second.shipY, .001f)
        assertEquals(first.fuel, second.fuel, .001f)
        assertEquals(first.score, second.score)
    }

    @Test
    fun uncontrolledProbe_eventuallyCrashes() {
        val engine = DeepMineEngine(7)
        repeat(600) { engine.advance(1f / 60f, DeepMineInput()) }
        assertTrue(engine.snapshot().gameOver)
    }

    @Test
    fun reset_restoresFreshRun_andRandomizeSeedVariesPadLayout() {
        val engine = DeepMineEngine(7)
        val initialPadX = engine.snapshot().pad.x
        repeat(600) { engine.advance(1f / 60f, DeepMineInput()) }
        engine.reset()
        val deterministic = engine.snapshot()
        assertFalse(deterministic.gameOver)
        assertEquals(100f, deterministic.fuel, 0f)
        assertEquals(0, deterministic.score)
        assertEquals(1, deterministic.multiplier)
        assertEquals(initialPadX, deterministic.pad.x, 0.001f)

        engine.reset(randomizeSeed = true)
        assertNotEquals(initialPadX, engine.snapshot().pad.x, 0.01f)
    }

    @Test
    fun fissurePads_spawnNonOverlappingOnBothSidesOfCavern() {
        val engine = DeepMineEngine(19)
        val createPads = DeepMineEngine::class.java.getDeclaredMethod("createPads", Int::class.javaPrimitiveType).apply {
            isAccessible = true
        }
        var fissureCount = 0
        for (depthIdx in 1..12) {
            @Suppress("UNCHECKED_CAST")
            val pads = createPads.invoke(engine, depthIdx) as List<DeepMinePad>
            if (pads.size == 2) {
                fissureCount++
                val p0 = pads[0]
                val p1 = pads[1]
                val separated = (p0.x + p0.width <= p1.x) || (p1.x + p1.width <= p0.x)
                assertTrue("Primary and fissure pads must never overlap ($p0 vs $p1)", separated)
            }
        }
        assertTrue("Expected optional fissure veins across depths 1..12 (got $fissureCount)", fissureCount >= 8)
    }

    @Test
    fun pickSlagSpawnX_avoidsSpawningDirectlyOverLandedProbe() {
        val engine = DeepMineEngine(42)
        val pick = DeepMineEngine::class.java.getDeclaredMethod("pickSlagSpawnX", Boolean::class.javaPrimitiveType).apply {
            isAccessible = true
        }
        repeat(30) {
            val spawnedX = pick.invoke(engine, true) as Float
            assertTrue("Slag spawned unfairly over landed probe at 160f (x=$spawnedX)", abs(spawnedX - 160f) >= 36f)
        }
    }
}
