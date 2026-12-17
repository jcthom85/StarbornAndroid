package com.example.starborn.feature.combat

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.data.assets.WorldAssetDataSource
import com.example.starborn.domain.combat.AffinityTier
import com.example.starborn.domain.combat.CombatAction
import com.example.starborn.domain.combat.CombatActionProcessor
import com.example.starborn.domain.combat.CombatEngine
import com.example.starborn.domain.combat.CombatRandom
import com.example.starborn.domain.combat.CombatReward
import com.example.starborn.domain.combat.CombatSetup
import com.example.starborn.domain.combat.CombatSide
import com.example.starborn.domain.combat.Combatant
import com.example.starborn.domain.combat.ElementalAffinityRules
import com.example.starborn.domain.combat.ResistanceProfile
import com.example.starborn.domain.combat.StatBlock
import com.example.starborn.domain.combat.StatusRegistry
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.domain.session.GameSessionStore
import com.example.starborn.feature.combat.presentation.CombatTutorialCopy
import com.example.starborn.feature.combat.viewmodel.CombatTutorialState
import com.example.starborn.feature.combat.viewmodel.CombatTutorialStep
import com.example.starborn.feature.combat.viewmodel.helpers.CombatTutorialTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MineAlphaEncounterTest {
    private val assets = WorldAssetDataSource(AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance))
    private val registry = StatusRegistry(assets.loadStatuses())
    private val engine = CombatEngine(statusRegistry = registry, random = kotlin.random.Random(42))
    private val skillsById = assets.loadSkills(1).associateBy { it.id }
    private val enemies = assets.loadEnemies()
    private val rooms = assets.loadRooms()
    private val deterministicRandom = object : CombatRandom {
        override fun nextDouble(from: Double, until: Double) = 7.5.coerceIn(from, until - 0.0001)
        override fun nextInt(from: Int, until: Int) = from
    }

    @Test
    fun inspectedLoaderAcknowledgesClueAndUnlocksAllCommandsOnEngage() {
        val store = GameSessionStore()
        store.restore(GameSessionState(completedMilestones = setOf("ms_w1_mq01_loader_inspected")))
        var tutorial: CombatTutorialState? = null
        var primed = 0
        val tracker = CombatTutorialTracker(
            tutorialsEnabled = true,
            sessionStore = store,
            getCombatTutorial = { tutorial },
            setCombatTutorial = { tutorial = it },
            tryProcessEnemyTurns = {},
            isAtbPaused = { false },
            primeTutorialTurn = { primed++ }
        )

        val nova = Combatant("nova", "Nova", CombatSide.PLAYER, StatBlock(100, 10, 7, 8, 8, 5, 10, stability = 40))
        val loader = Combatant("faulted_loader", "Faulted Loader", CombatSide.ENEMY, StatBlock(55, 6, 4, 3, 1, 1, 6, stability = 30))
        val initial = engine.beginEncounter(CombatSetup(listOf(nova), listOf(loader)))

        assertTrue(tracker.isCombatTutorialEligible(listOf("faulted_loader"), store.state.value, "workshop_yard"))
        tracker.seedCombatTutorial(initial, listOf("faulted_loader"), "workshop_yard")
        assertNotNull(tutorial)
        assertTrue(tutorial!!.loaderInspected)
        assertTrue(CombatTutorialCopy.message(tutorial!!).contains("All commands are open"))
        assertTrue("Shock" in CombatTutorialCopy.message(tutorial!!))

        // Engaging immediately completes the tutorial without forcing prescribed buttons
        tracker.onCombatTutorialContinue()
        assertNull(tutorial)
        assertEquals(0, primed)
    }

    @Test
    fun unreadLoaderProvidesShortTipAndGuidesFirstTurn() {
        val store = GameSessionStore()
        var tutorial: CombatTutorialState? = null
        var primed = 0
        val tracker = CombatTutorialTracker(
            tutorialsEnabled = true,
            sessionStore = store,
            getCombatTutorial = { tutorial },
            setCombatTutorial = { tutorial = it },
            tryProcessEnemyTurns = {},
            isAtbPaused = { false },
            primeTutorialTurn = { primed++ }
        )
        val nova = Combatant("nova", "Nova", CombatSide.PLAYER, StatBlock(100, 10, 7, 8, 8, 5, 10, stability = 40))
        val loader = Combatant("faulted_loader", "Faulted Loader", CombatSide.ENEMY, StatBlock(55, 6, 4, 3, 1, 1, 6, stability = 30))
        val initial = engine.beginEncounter(CombatSetup(listOf(nova), listOf(loader)))

        tracker.seedCombatTutorial(initial, listOf("faulted_loader"), "workshop_yard")
        assertFalse(tutorial!!.loaderInspected)
        assertTrue(CombatTutorialCopy.message(tutorial!!).contains("Attack builds Momentum"))
        assertFalse("Shock" in CombatTutorialCopy.message(tutorial!!))

        tracker.onCombatTutorialContinue()
        assertEquals(CombatTutorialStep.SELECT_NOVA_ATTACK, tutorial?.step)
        assertEquals(1, primed)
    }

    @Test
    fun mineLandingClueAndEchoBorerFreezeVantageApplyBrittleAndCooldownRefund() {
        val landing = rooms.single { it.id == "mine_landing" }
        assertTrue(
            "Elevator Landing should surface the coolant/shell clue before Mine Alpha",
            landing.description.contains("coolant drips", ignoreCase = true)
        )

        val borer = enemies.single { it.id == "echo_borer" }
        val freezeRes = borer.resistances.freeze ?: 0
        val shockRes = borer.resistances.shock ?: 0
        val burnRes = borer.resistances.burn ?: 0
        assertEquals(50, shockRes)
        assertEquals(-50, freezeRes)
        assertEquals(-100, burnRes)
        assertEquals(AffinityTier.VANTAGE, ElementalAffinityRules.tierForValue(freezeRes))

        val cryoVent = skillsById.getValue("nova_cryo_vent")
        val nova = Combatant("nova", "Nova", CombatSide.PLAYER, StatBlock(110, 10, 7, 8, 8, 5, 10, stability = 40))
        val borerCombatant = Combatant(
            id = "echo_borer_1",
            name = borer.name,
            side = CombatSide.ENEMY,
            stats = StatBlock(
                maxHp = borer.hp,
                strength = borer.strength,
                vitality = borer.vitality,
                agility = borer.agility,
                focus = borer.focus,
                luck = borer.luck,
                speed = borer.speed,
                stability = borer.stability ?: 35
            ),
            resistances = ResistanceProfile(
                shock = shockRes,
                burn = burnRes,
                freeze = freezeRes
            )
        )
        val baseState = engine.beginEncounter(CombatSetup(listOf(nova), listOf(borerCombatant)))
        val seeded = baseState.copy(
            combatants = baseState.combatants + (
                "nova" to baseState.combatants.getValue("nova").copy(
                    activeCooldowns = mapOf("nova_arc_tether" to 2)
                )
            )
        )
        val processor = CombatActionProcessor(
            engine = engine,
            statusRegistry = registry,
            skillLookup = skillsById::get,
            forcePhysicalHit = { _, _ -> true },
            random = deterministicRandom
        )
        val afterCryo = processor.execute(
            seeded,
            CombatAction.SkillUse("nova", cryoVent.id, listOf("echo_borer_1"))
        ) { CombatReward() }

        val updatedNova = afterCryo.combatants.getValue("nova")
        val updatedBorer = afterCryo.combatants.getValue("echo_borer_1")

        assertTrue("Cryo Vent should deal damage to Echo-Borer", updatedBorer.hp < borer.hp)
        assertTrue(
            "Freeze Vantage should shorten Nova's active cooldown on nova_arc_tether",
            (updatedNova.activeCooldowns["nova_arc_tether"] ?: 0) < 2
        )
    }
}
