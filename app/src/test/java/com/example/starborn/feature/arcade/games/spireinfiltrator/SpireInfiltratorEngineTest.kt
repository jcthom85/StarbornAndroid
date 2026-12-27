package com.example.starborn.feature.arcade.games.spireinfiltrator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class SpireInfiltratorEngineTest {
    @Test
    fun fixedStepSimulation_isDeterministic() {
        val a = SpireInfiltratorEngine(42)
        val b = SpireInfiltratorEngine(42)
        val input = InfiltratorInput(left = true, boost = true)

        repeat(60) { a.advance(1f / 60f, input) }
        repeat(30) { b.advance(1f / 30f, input) }

        val snapA = a.snapshot()
        val snapB = b.snapshot()
        assertEquals(snapA.playerGridX, snapB.playerGridX)
        assertEquals(snapA.playerGridY, snapB.playerGridY)
        assertEquals(snapA.score, snapB.score)
    }

    @Test
    fun movingAndEatingNode_increasesScore_withoutSingleFrameWallTeleport() {
        val engine = SpireInfiltratorEngine(7)
        val initialScore = engine.snapshot().score
        var prevX = engine.snapshot().playerPixelX
        repeat(120) {
            engine.advance(1f / 60f, InfiltratorInput(left = true))
            val curX = engine.snapshot().playerPixelX
            assertTrue(
                "Player must never teleport >4px in a single 60Hz tick when approaching a wall (delta=${abs(curX - prevX)})",
                abs(curX - prevX) < 4f
            )
            prevX = curX
        }
        assertTrue(engine.snapshot().score > initialScore)
    }

    @Test
    fun row7WarpTunnel_wrapsPlayerCleanlyAcrossMainframe() {
        val engine = SpireInfiltratorEngine(7)
        SpireInfiltratorEngine::class.java.getDeclaredField("playerGridX").apply { isAccessible = true }.setInt(engine, 0)
        SpireInfiltratorEngine::class.java.getDeclaredField("playerGridY").apply { isAccessible = true }.setInt(engine, 7)
        SpireInfiltratorEngine::class.java.getDeclaredField("playerPixelX").apply { isAccessible = true }.setFloat(engine, 14f)
        SpireInfiltratorEngine::class.java.getDeclaredField("playerPixelY").apply { isAccessible = true }.setFloat(engine, 7 * 20f + 40f)

        repeat(15) { engine.advance(1f / 60f, InfiltratorInput(left = true)) }
        assertTrue("Expected left warp tunnel to wrap player to right edge (col=${engine.snapshot().playerGridX})", engine.snapshot().playerGridX >= 13)
    }

    @Test
    fun reset_restoresFreshInfiltrationRun() {
        val engine = SpireInfiltratorEngine(7)
        repeat(60) { engine.advance(1f / 60f, InfiltratorInput(up = true)) }
        engine.reset()
        val snap = engine.snapshot()
        assertFalse(snap.gameOver)
        assertEquals(3, snap.lives)
        assertEquals(0, snap.score)
        assertEquals(1, snap.multiplier)
        assertEquals(7, snap.playerGridX)
        assertEquals(11, snap.playerGridY)
    }
}
