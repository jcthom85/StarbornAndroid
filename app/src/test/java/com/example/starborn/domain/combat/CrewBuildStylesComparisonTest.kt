package com.example.starborn.domain.combat

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.data.assets.WorldAssetDataSource
import com.example.starborn.domain.leveling.CrewBuildPrototype as Crew
import com.example.starborn.domain.leveling.NovaBuildPrototype as Nova
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.domain.session.GameSessionStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * M01: Proves two distinct, legally obtainable shared-AP crew allocations
 * (Setup & Payoff vs Protection & Sustain) produce distinct opening decisions and tactical outcomes.
 */
class CrewBuildStylesComparisonTest {
    private val assets = WorldAssetDataSource(AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance))
    private val registry = StatusRegistry(assets.loadStatuses())
    private val baseSession = GameSessionState(
        progressionPrototypeVersion = 1,
        partyMembers = listOf("nova", "zeke", "orion", "gh0st"),
        playerAp = 16,
        completedMilestones = setOf("ms_w4_mq20_complete")
    )
    private val skills = assets.loadSkills(1).map { Crew.tune(it, baseSession) }.associateBy { it.id }

    private fun newRandom() = object : CombatRandom {
        override fun nextDouble(from: Double, until: Double) = 7.5.coerceIn(from, until - 0.0001)
        override fun nextInt(from: Int, until: Int) = from
    }

    private fun allocateLegalNodes(nodeIds: List<String>): GameSessionState {
        val store = GameSessionStore().apply { restore(baseSession) }
        nodeIds.forEach { id ->
            assertTrue("Node $id must be legally purchasable within earned AP budget", store.purchasePrototypeNode(id))
        }
        assertTrue(store.state.value.playerAp >= 0)
        return store.state.value
    }

    @Test
    fun setupAndPayoffVersusProtectionAndSustainProduceDistinctLegalDecisions() {
        // 1. Setup & Payoff allocation (12 AP): Zeke Opening branch + Orion Safe Exposure branch
        val setupSession = allocateLegalNodes(
            listOf(
                Crew.TRAINING_SESSION,
                Crew.FAULT_LINE,
                Crew.OPENING,
                Crew.CLEAR_FOCUS,
                Crew.PRISM_LENS,
                Crew.SAFE_EXPOSURE
            )
        )
        val setupZekeTalents = Crew.ownedTalents(setupSession, "zeke")
        val setupOrionTalents = Crew.ownedTalents(setupSession, "orion")
        assertTrue(Crew.OPENING in setupZekeTalents)
        assertTrue(Crew.SAFE_EXPOSURE in setupOrionTalents)

        val setupEngine = CombatEngine(statusRegistry = registry, random = kotlin.random.Random(17))
        val setupProc = CombatActionProcessor(
            engine = setupEngine,
            statusRegistry = registry,
            skillLookup = skills::get,
            forcePhysicalHit = { _, _ -> true },
            random = newRandom(),
            explicitStatusSkillIds = skills.values.filter { it.character != "enemy" }.map { it.id }.toSet(),
            prototypeMode = true
        )
        val bossSetup = Combatant("titan", "Titan Walker", CombatSide.ENEMY, StatBlock(1000, 30, 8, 10, 10, 2, 8, stability = 300))
        val zekeSetup = Combatant("zeke", "Zeke", CombatSide.PLAYER, StatBlock(400, 35, 10, 15, 10, 5, 10, stability = 100), talents = setupZekeTalents)
        val orionSetup = Combatant("orion", "Orion", CombatSide.PLAYER, StatBlock(360, 20, 8, 14, 38, 5, 11, stability = 90), talents = setupOrionTalents)
        val s0 = setupEngine.beginEncounter(CombatSetup(listOf(zekeSetup, orionSetup), listOf(bossSetup)))
        val s1 = setupProc.execute(s0, CombatAction.SkillUse("zeke", "zeke_shatter_blow", listOf("titan"))) { CombatReward() }
        val s2 = setupProc.execute(s1, CombatAction.SkillUse("orion", "orion_prism_lance", listOf("titan"))) { CombatReward() }
        val setupDamageDealt = 1000 - s2.combatants.getValue("titan").hp
        assertTrue("Setup & Payoff team should deal substantial burst damage", setupDamageDealt > 100)

        // 2. Protection & Sustain allocation (16 AP): Zeke Steady Cover branch + Orion Aftercare branch
        val sustainSession = allocateLegalNodes(
            listOf(
                Crew.COVER,
                Crew.REINFORCED_HARNESS,
                Crew.STEADY_COVER,
                Crew.FIELD_RESILIENCE,
                Crew.FIELD_TREATMENT,
                Crew.TRIAGE,
                Crew.AFTERCARE
            )
        )
        val sustainZekeTalents = Crew.ownedTalents(sustainSession, "zeke")
        val sustainOrionTalents = Crew.ownedTalents(sustainSession, "orion")
        assertTrue(Crew.STEADY_COVER in sustainZekeTalents)
        assertTrue(Crew.AFTERCARE in sustainOrionTalents)
        assertFalse(Crew.OPENING in sustainZekeTalents)

        val sustainEngine = CombatEngine(statusRegistry = registry, random = kotlin.random.Random(17))
        val sustainProc = CombatActionProcessor(
            engine = sustainEngine,
            statusRegistry = registry,
            skillLookup = skills::get,
            forcePhysicalHit = { _, _ -> true },
            random = newRandom(),
            explicitStatusSkillIds = skills.values.filter { it.character != "enemy" }.map { it.id }.toSet(),
            prototypeMode = true
        )
        val zekeSustain = Combatant("zeke", "Zeke", CombatSide.PLAYER, StatBlock(400, 35, 10, 15, 10, 5, 10, stability = 100), talents = sustainZekeTalents)
        val orionSustain = Combatant("orion", "Orion", CombatSide.PLAYER, StatBlock(360, 20, 8, 14, 38, 5, 11, stability = 90), talents = sustainOrionTalents)
        val bruised = sustainEngine.beginEncounter(CombatSetup(listOf(zekeSustain, orionSustain), listOf(bossSetup)))
        val damagedAlly = bruised.copy(
            combatants = bruised.combatants + (
                "orion" to bruised.combatants.getValue("orion").copy(hp = 100, stability = 60)
            )
        )
        val afterCover = sustainProc.execute(damagedAlly, CombatAction.SkillUse("zeke", Crew.COVER_SKILL, listOf("orion"))) { CombatReward() }
        val afterTreatment = sustainProc.execute(afterCover, CombatAction.SkillUse("orion", Crew.TREATMENT_SKILL, listOf("orion"))) { CombatReward() }

        val protectedOrion = afterTreatment.combatants.getValue("orion")
        assertNotNull("Protection team shields the threatened ally", protectedOrion.statusEffects.firstOrNull { it.id == "shield" })
        assertNotNull("Sustain team applies Aftercare regen", protectedOrion.statusEffects.firstOrNull { it.id == Crew.AFTERCARE_STATUS })
        assertTrue("Protection team restores ally stability", protectedOrion.stability > 60)
        assertTrue("Sustain team heals ally HP significantly", protectedOrion.hp > 180)
    }
}
