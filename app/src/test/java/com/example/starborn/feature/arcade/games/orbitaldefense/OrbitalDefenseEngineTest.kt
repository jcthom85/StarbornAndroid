package com.example.starborn.feature.arcade.games.orbitaldefense

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OrbitalDefenseEngineTest {
    @Test
    fun fixedStepSimulation_isDeterministic() {
        val a = OrbitalDefenseEngine(42)
        val b = OrbitalDefenseEngine(42)
        val input = OrbitalDefenseInput(moveRight = true, fire = true)

        repeat(60) { a.advance(1f / 60f, input) }
        repeat(30) { b.advance(1f / 30f, input) }

        val snapA = a.snapshot()
        val snapB = b.snapshot()
        assertEquals(snapA.playerX, snapB.playerX, 0.001f)
        assertEquals(snapA.score, snapB.score)
        assertEquals(snapA.projectiles.size, snapB.projectiles.size)
    }

    @Test
    fun firingProjectiles_createsBullets() {
        val engine = OrbitalDefenseEngine(7)
        engine.advance(1f / 60f, OrbitalDefenseInput(fire = true))
        assertTrue(engine.snapshot().projectiles.isNotEmpty())
    }

    @Test
    fun reset_restoresFreshDefenseSector() {
        val engine = OrbitalDefenseEngine(7)
        repeat(60) { engine.advance(1f / 60f, OrbitalDefenseInput(moveLeft = true, fire = true)) }
        engine.reset()
        val snap = engine.snapshot()
        assertFalse(snap.gameOver)
        assertEquals(3, snap.lives)
        assertEquals(0, snap.score)
        assertEquals(1, snap.multiplier)
        assertEquals(1, snap.empBombs)
        assertEquals(18, snap.enemies.size)
    }

    @Test
    fun thirdSectorIntroducesDreadnoughtWithReadableSalvosAndReturnsToFormation() {
        val engine = OrbitalDefenseEngine(7)
        val completeWave = OrbitalDefenseEngine::class.java.getDeclaredMethod("completeWave").apply { isAccessible = true }
        completeWave.invoke(engine)
        assertEquals(18, engine.snapshot().enemies.size)
        completeWave.invoke(engine)
        val arrival = engine.snapshot()
        assertEquals(3, arrival.round)
        assertEquals("DREADNOUGHT INCOMING", arrival.message)
        assertEquals(EnemyType.DREADNOUGHT, arrival.enemies.single().type)
        repeat(110) { engine.advance(OrbitalDefenseEngine.STEP, OrbitalDefenseInput()) }
        assertTrue(engine.snapshot().dreadnoughtCharging)
        assertTrue(engine.snapshot().projectiles.none { !it.isPlayer })
        repeat(15) { engine.advance(OrbitalDefenseEngine.STEP, OrbitalDefenseInput()) }
        val salvo = engine.snapshot()
        assertEquals(EnemyFlightState.GRID, salvo.enemies.single().flightState)
        assertEquals(3, salvo.projectiles.count { !it.isPlayer })
        engine.advance(OrbitalDefenseEngine.STEP, OrbitalDefenseInput(triggerEmp = true))
        assertTrue(engine.snapshot().projectiles.none { !it.isPlayer })
        completeWave.invoke(engine)
        assertEquals(4, engine.snapshot().round)
        assertEquals(18, engine.snapshot().enemies.size)
    }

    @Test
    fun hitPlayer_grantsRecoveryInvulnerabilityFrames() {
        val engine = OrbitalDefenseEngine(7)
        val hit = OrbitalDefenseEngine::class.java.getDeclaredMethod("hitPlayer", String::class.java).apply {
            isAccessible = true
        }
        hit.invoke(engine, "FIRST HIT")
        assertEquals(2, engine.snapshot().lives)
        assertTrue(engine.snapshot().playerInvulnSeconds > 0.5f)
        // Overlapping hit on the very next frame must be absorbed by recovery i-frames
        hit.invoke(engine, "OVERLAPPING HIT")
        assertEquals(2, engine.snapshot().lives)
    }
}
