package com.example.starborn.feature.arcade.games.slagcatcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SlagCatcherEngineTest {
    @Test
    fun fixedStepSimulation_isDeterministic() {
        val a = SlagCatcherEngine(42)
        val b = SlagCatcherEngine(42)
        val input = SlagCatcherInput(moveRight = true)

        repeat(60) { a.advance(1f / 60f, input) }
        repeat(30) { b.advance(1f / 30f, input) }

        val snapA = a.snapshot()
        val snapB = b.snapshot()
        assertEquals(snapA.paddleX, snapB.paddleX, 0.001f)
        assertEquals(snapA.score, snapB.score)
        assertEquals(snapA.buckets, snapB.buckets)
    }

    @Test
    fun directTouchInput_steersPaddle_andKeyboardOverridesWhenCleared() {
        val engine = SlagCatcherEngine(7)
        engine.advance(1f / 60f, SlagCatcherInput(paddleTargetX = 0.2f))
        val afterTouch = engine.snapshot().paddleX
        assertTrue(afterTouch < 0.5f)

        engine.advance(1f / 60f, SlagCatcherInput(paddleTargetX = null, moveRight = true))
        assertTrue(engine.snapshot().paddleX > afterTouch)
    }

    @Test
    fun catchImpact_tracksTheActualContactAndExpires() {
        val engine = SlagCatcherEngine(7)
        val step = SlagCatcherEngine.STEP
        val idle = SlagCatcherInput()
        while (engine.snapshot().fallingItems.isEmpty()) engine.advance(step, idle)
        val item = engine.snapshot().fallingItems.first()
        val intercept = SlagCatcherInput(paddleTargetX = item.x)
        repeat(180) {
            if (engine.snapshot().impacts.isEmpty()) engine.advance(step, intercept)
        }
        val impact = engine.snapshot().impacts.single()
        assertEquals(item.type, impact.type)
        assertEquals(item.x, impact.x, 0.001f)
        repeat(24) { engine.advance(step, idle) }
        assertTrue(engine.snapshot().impacts.isEmpty())
    }

    @Test
    fun reset_restoresFreshShift() {
        val engine = SlagCatcherEngine(7)
        repeat(60) { engine.advance(1f / 60f, SlagCatcherInput(moveLeft = true)) }
        engine.reset()
        val snap = engine.snapshot()
        assertFalse(snap.gameOver)
        assertEquals(3, snap.buckets)
        assertEquals(0, snap.score)
        assertEquals(1, snap.multiplier)
        assertEquals(0.5f, snap.paddleX, 0.001f)
        assertEquals(0f, snap.heat, 0.001f)
    }
}
