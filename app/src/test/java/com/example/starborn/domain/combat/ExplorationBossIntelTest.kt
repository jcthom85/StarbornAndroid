package com.example.starborn.domain.combat

import com.example.starborn.domain.leveling.CrewBuildPrototype as Crew
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExplorationBossIntelTest {

    private fun hero(id: String, name: String): Combatant =
        Combatant(id, name, CombatSide.PLAYER, StatBlock(400, 30, 15, 18, 25, 10, 12, stability = 100))

    private fun enemy(id: String, name: String, stability: Int = 200): Combatant =
        Combatant(id, name, CombatSide.ENEMY, StatBlock(1000, 35, 15, 20, 20, 10, 12, stability = stability))

    private fun initialState(players: List<Combatant>, enemies: List<Combatant>): CombatState =
        CombatEngine().beginEncounter(CombatSetup(players, enemies))

    @Test
    fun noIntelAppliesWhenOptionalMilestonesAreAbsent() {
        val state = initialState(listOf(hero("nova", "Nova"), hero("orion", "Orion")), listOf(enemy("the_beast", "The Source Beast")))
        assertNull(ExplorationBossIntel.apply(state, emptySet()))
    }

    @Test
    fun world2BeastIntelAppliesCrewOpeningAndTrimsStability() {
        val state = initialState(
            listOf(hero("nova", "Nova"), hero("orion", "Orion")),
            listOf(enemy("the_beast", "The Source Beast", stability = 200))
        )
        val result = ExplorationBossIntel.apply(state, setOf("ms_w2_beast_tell_studied"))
        assertNotNull(result)
        val beast = result!!.state.combatants.getValue("the_beast")
        assertEquals(160, beast.stability)
        val mark = beast.statusEffects.firstOrNull { it.id == Crew.OPENING_STATUS }
        assertNotNull("Source Beast should open with crew_opening", mark)
        assertEquals("orion", mark!!.sourceId)
        assertEquals("SCOUTED: PREDATOR TELL", result.bannerPrimary)
    }

    @Test
    fun world3AdministratorIntelReportsDiscordAndGrantsCrewMomentum() {
        val state = initialState(
            listOf(hero("nova", "Nova"), hero("gh0st", "Gh0st")),
            listOf(enemy("administrator_boss", "Administrator", stability = 240))
        )
        val result = ExplorationBossIntel.apply(state, setOf("ms_w3_prototype_bias_scanned"))
        assertNotNull(result)
        val admin = result!!.state.combatants.getValue("administrator_boss")
        assertEquals(180, admin.stability)
        assertTrue(admin.statusEffects.any { it.id == "weak" && it.remainingTurns == 2 })
        val status = CombatClarity.statusName("weak")
        assertTrue(result.bannerSecondary.contains(status))
        assertTrue(result.state.log.filterIsInstance<CombatLogEntry.PassiveTriggered>().single().detail.contains(status))
        assertEquals(1, result.state.combatants.getValue("nova").momentum)
        assertEquals(1, result.state.combatants.getValue("gh0st").momentum)
        assertEquals("INTEL: DRONE GEOMETRY", result.bannerPrimary)
    }

    @Test
    fun world4TitanIntelShortsShieldProjectorAndDestabilizesSubsystems() {
        val state = initialState(
            listOf(hero("nova", "Nova"), hero("zeke", "Zeke")),
            listOf(
                enemy("titan_walker_boss", "Titan Walker", stability = 400),
                enemy("titan_shield_projector", "Shield Projector", stability = 200),
                enemy("titan_anchor_cannon", "Anchor Cannon", stability = 200)
            )
        )
        val result = ExplorationBossIntel.apply(state, setOf("ms_w4_hazards_mapped"))
        assertNotNull(result)
        val shield = result!!.state.combatants.getValue("titan_shield_projector")
        val cannon = result.state.combatants.getValue("titan_anchor_cannon")
        assertEquals(setOf(shield.combatant.id), result.state.authored.shortOnFirstUse)
        assertEquals(150, shield.stability)
        assertEquals(150, cannon.stability)
        assertEquals("INTEL: THERMAL CADENCE", result.bannerPrimary)
    }

    @Test
    fun world5ComplianceIntelJamsConductorAndShieldsCrew() {
        val state = initialState(
            listOf(hero("nova", "Nova"), hero("zeke", "Zeke"), hero("orion", "Orion"), hero("gh0st", "Gh0st")),
            listOf(
                enemy("compliance_avatar", "Compliance Avatar", stability = 300),
                enemy("directive_conductor", "Directive Conductor", stability = 200)
            )
        )
        val result = ExplorationBossIntel.apply(state, setOf("ms_w5_backup_recovered"))
        assertNotNull(result)
        val conductor = result!!.state.combatants.getValue("directive_conductor")
        assertTrue(conductor.statusEffects.any { it.id == "jammed" && it.remainingTurns == 2 })
        assertEquals(150, conductor.stability)
        listOf("nova", "zeke", "orion", "gh0st").forEach { id ->
            assertTrue("$id should start Shielded", result.state.combatants.getValue(id).statusEffects.any { it.id == "shield" })
        }
        assertEquals("INTEL: PURGED CHECKSUM", result.bannerPrimary)
    }
}
