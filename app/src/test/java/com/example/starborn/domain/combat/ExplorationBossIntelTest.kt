package com.example.starborn.domain.combat

import com.example.starborn.domain.leveling.CrewBuildPrototype as Crew
import com.example.starborn.domain.model.*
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
    fun world1LoaderRelayScoutingExposesLoaderTrimsStabilityAndGrantsMomentum() {
        val start = initialState(
            listOf(hero("nova", "Nova"), hero("jed", "Jed")),
            listOf(enemy("faulted_loader", "Faulted Loader", stability = 120))
        )
        assertNull(ExplorationBossIntel.apply(start, emptySet()))

        val applied = ExplorationBossIntel.apply(start, setOf("ms_w1_mq01_loader_inspected"))
        assertNotNull(applied)
        val loader = applied!!.state.combatants.getValue("faulted_loader")
        val nova = applied.state.combatants.getValue("nova")
        assertEquals(90, loader.stability)
        assertTrue(loader.statusEffects.any { it.id == "exposed" && it.remainingTurns == 2 })
        assertEquals(1, nova.momentum)
        assertEquals("SCOUTED: SPLIT RELAY STRIP", applied.bannerPrimary)
    }

    @Test
    fun world1WardenIntelOpensBattleAndVentsBrittleOnBarrierStripAndOverclock() {
        val start = initialState(
            listOf(hero("nova", "Nova"), hero("zeke", "Zeke")),
            listOf(enemy("the_iron_warden", "The Iron Warden", stability = 100))
        )
        assertNull(ExplorationBossIntel.apply(start, emptySet()))

        val applied = ExplorationBossIntel.apply(start, setOf("ms_w1_warden_vent_intel"))
        assertNotNull(applied)
        val openedWarden = applied!!.state.combatants.getValue("the_iron_warden")
        assertEquals(85, openedWarden.stability)
        assertEquals("SCOUTED: RIOT-FRAME THERMAL VENTS", applied.bannerPrimary)
        assertEquals("ZEKE", applied.accentKey)
        assertTrue(openedWarden.statusEffects.any { it.id == Crew.OPENING_STATUS && it.sourceId == "zeke" })

        // Simulate Riot Shield active in previous state, then stripped in current state
        val guarded = applied.state.copy(
            combatants = applied.state.combatants + (
                "the_iron_warden" to openedWarden.copy(
                    statusEffects = listOf(StatusEffect("guard", 2), StatusEffect("shield", 2))
                )
            )
        )
        val stripped = guarded.copy(
            combatants = guarded.combatants + (
                "the_iron_warden" to openedWarden.copy(statusEffects = emptyList())
            )
        )
        val reconciledStrip = ExplorationBossIntel.reconcile(
            state = stripped,
            previous = guarded,
            enteredPhases = emptySet(),
            interruptedPreparations = emptyList()
        )
        val strippedWarden = reconciledStrip.combatants.getValue("the_iron_warden")
        assertTrue(strippedWarden.statusEffects.any { it.id == "brittle" && it.remainingTurns == 2 })
        assertTrue(strippedWarden.statusEffects.any { it.id == Crew.OPENING_STATUS && it.remainingTurns == 2 })

        // Simulate Emergency Overclock phase entry
        val phaseEntry = applied.state.copy(
            combatants = applied.state.combatants + (
                "the_iron_warden" to openedWarden.copy(statusEffects = emptyList())
            )
        )
        val reconciledPhase = ExplorationBossIntel.reconcile(
            state = phaseEntry,
            previous = applied.state,
            enteredPhases = setOf("the_iron_warden"),
            interruptedPreparations = emptyList()
        )
        val phaseWarden = reconciledPhase.combatants.getValue("the_iron_warden")
        assertTrue(phaseWarden.statusEffects.any { it.id == "brittle" && it.remainingTurns == 2 })
        assertTrue(phaseWarden.statusEffects.any { it.id == Crew.OPENING_STATUS && it.remainingTurns == 2 })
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

    @Test
    fun recurringBossIntelCounterplayFiresAcrossPhasesTelegraphsBreaksAndInterrupts() {
        val registry = StatusRegistry(listOf(StatusDefinition("jammed", blockSkills = true)))

        // 1. World 2 Beast: windup lunge and <50% HP Frenzy each re-expose a Crew Opening
        val beastDef = Enemy(
            id = "the_beast", name = "The Source Beast", hp = 1000, strength = 35, vitality = 15,
            agility = 20, focus = 20, luck = 10, speed = 12, xpReward = 0, creditReward = 0, drops = emptyList(),
            authored = AuthoredEnemyPattern(
                phase = AuthoredEnemyPhase(hpBelow = 0.5, name = "Frenzy", openingSkill = "beast_frenzy_roar", cycle = listOf("beast_frenzy_claw"))
            )
        )
        val w2Start = ExplorationBossIntel.apply(
            initialState(listOf(hero("nova", "Nova"), hero("orion", "Orion")), listOf(enemy("the_beast", "The Source Beast"))),
            setOf("ms_w2_beast_tell_studied")
        )!!.state.let { s ->
            // Clear initial opening so we observe recurring re-application
            val cleared = s.combatants.getValue("the_beast").copy(statusEffects = emptyList())
            s.copy(combatants = s.combatants + ("the_beast" to cleared))
        }
        val windingUp = w2Start.copy(
            authored = w2Start.authored.copy(
                preparations = mapOf("the_beast" to EnemyPreparation("the_beast", "the_beast", "beast_hunt_claw", listOf("nova"), "Prey marked"))
            )
        )
        val afterWindup = AuthoredEncounterRules.reconcile(windingUp, mapOf("the_beast" to beastDef), registry, w2Start)
        assertTrue(afterWindup.combatants.getValue("the_beast").statusEffects.any { it.id == Crew.OPENING_STATUS && it.sourceId == "orion" })

        assertEquals(110, afterWindup.combatants.getValue("the_beast").stability)
        val repeat = AuthoredEncounterRules.reconcile(afterWindup, mapOf("the_beast" to beastDef), registry, w2Start)
        assertEquals(110, repeat.combatants.getValue("the_beast").stability)
        assertEquals(1, repeat.log.filterIsInstance<CombatLogEntry.PassiveTriggered>().count { it.label == "Metallic hesitation" })

        val preFrenzy = afterWindup.let { s ->
            val lowBeast = s.combatants.getValue("the_beast").copy(hp = 400, statusEffects = emptyList())
            s.copy(combatants = s.combatants + ("the_beast" to lowBeast))
        }
        val afterFrenzy = AuthoredEncounterRules.reconcile(preFrenzy, mapOf("the_beast" to beastDef), registry, afterWindup)
        assertTrue(afterFrenzy.combatants.getValue("the_beast").statusEffects.any { it.id == Crew.OPENING_STATUS })

        // 2. World 3 Administrator: newly deployed Interdictor & <35% HP Emergency Mode enter exposed
        val adminDef = Enemy(
            id = "administrator_boss", name = "Administrator", hp = 1000, strength = 35, vitality = 15,
            agility = 20, focus = 20, luck = 10, speed = 12, xpReward = 0, creditReward = 0, drops = emptyList(),
            authored = AuthoredEnemyPattern(
                phase = AuthoredEnemyPhase(hpBelow = 0.35, name = "Emergency Mode", openingSkill = "spire_open_vents", cycle = listOf("spire_emergency_lattice"))
            )
        )
        val w3Start = ExplorationBossIntel.apply(
            initialState(listOf(hero("nova", "Nova"), hero("gh0st", "Gh0st")), listOf(enemy("administrator_boss", "Administrator"))),
            setOf("ms_w3_prototype_bias_scanned")
        )!!.state
        val drone = enemy("administrator_interdictor#reserve1@administrator_boss", "Interdictor")
        val withDrone = w3Start.copy(
            combatants = w3Start.combatants + (drone.id to CombatantState(drone, drone.stats.maxHp, drone.stats.stability))
        )
        val afterDrone = AuthoredEncounterRules.reconcile(withDrone, mapOf("administrator_boss" to adminDef), registry, w3Start)
        val droneStatuses = afterDrone.combatants.getValue(drone.id).statusEffects.map { it.id }
        assertTrue("weak" in droneStatuses && Crew.OPENING_STATUS in droneStatuses)

        val lowAdmin = afterDrone.copy(
            combatants = afterDrone.combatants + (
                "administrator_boss" to afterDrone.combatants.getValue("administrator_boss").copy(hp = 300, statusEffects = emptyList())
            )
        )
        val afterEmergency = AuthoredEncounterRules.reconcile(lowAdmin, mapOf("administrator_boss" to adminDef), registry, afterDrone)
        assertTrue(afterEmergency.combatants.getValue("administrator_boss").statusEffects.any { it.id == Crew.OPENING_STATUS })
        assertEquals(2, afterEmergency.combatants.getValue("gh0st").momentum)

        // 3. World 4 Titan Walker: breaking a subsystem vents Brittle & Opening onto main chassis
        val titanDef = Enemy(
            id = "titan_walker_boss", name = "Titan Walker", hp = 1000, strength = 35, vitality = 15,
            agility = 20, focus = 20, luck = 10, speed = 12, xpReward = 0, creditReward = 0, drops = emptyList(),
            authored = AuthoredEnemyPattern(
                phase = AuthoredEnemyPhase(hpBelow = 0.4, name = "Emergency Power", openingSkill = "foundry_titan_cooling", cycle = listOf("foundry_titan_cut"))
            )
        )
        val w4Start = ExplorationBossIntel.apply(
            initialState(
                listOf(hero("nova", "Nova"), hero("zeke", "Zeke")),
                listOf(enemy("titan_walker_boss", "Titan Walker"), enemy("titan_anchor_cannon", "Anchor Cannon"))
            ),
            setOf("ms_w4_hazards_mapped")
        )!!.state
        val cannonBroken = w4Start.copy(
            combatants = w4Start.combatants + (
                "titan_anchor_cannon" to w4Start.combatants.getValue("titan_anchor_cannon").copy(breakTurns = 1)
            )
        )
        val afterBreak = AuthoredEncounterRules.reconcile(cannonBroken, mapOf("titan_walker_boss" to titanDef), registry, w4Start)
        val titanStatuses = afterBreak.combatants.getValue("titan_walker_boss").statusEffects.map { it.id }
        assertTrue("brittle" in titanStatuses && Crew.OPENING_STATUS in titanStatuses)

        // 4. World 5 Compliance Avatar: interrupting linked execution rebounds Shield to crew & Opening on Avatar
        val avatarDef = Enemy(
            id = "compliance_avatar", name = "Compliance Avatar", hp = 1000, strength = 35, vitality = 15,
            agility = 20, focus = 20, luck = 10, speed = 12, xpReward = 0, creditReward = 0, drops = emptyList(),
            authored = AuthoredEnemyPattern(
                interruptOnDamage = setOf("ring_joint_execution")
            )
        )
        val w5Start = ExplorationBossIntel.apply(
            initialState(
                listOf(hero("nova", "Nova"), hero("zeke", "Zeke")),
                listOf(enemy("compliance_avatar", "Compliance Avatar"), enemy("directive_conductor", "Directive Conductor"))
            ),
            setOf("ms_w5_backup_recovered")
        )!!.state.let { s ->
            // Strip Round-1 shields and place Avatar in a linked execution windup sourced from Conductor
            val stripped = s.combatants.mapValues { (_, c) ->
                if (c.combatant.side == CombatSide.PLAYER) c.copy(statusEffects = emptyList()) else c
            }
            s.copy(
                combatants = stripped,
                authored = s.authored.copy(
                    preparations = mapOf(
                        "compliance_avatar" to EnemyPreparation(
                            "compliance_avatar", "directive_conductor", "ring_joint_execution", listOf("nova"), "Joint Execution"
                        )
                    )
                )
            )
        }
        val conductorDamaged = w5Start.copy(
            combatants = w5Start.combatants + (
                "directive_conductor" to w5Start.combatants.getValue("directive_conductor").copy(hp = 800)
            )
        )
        val afterInterrupt = AuthoredEncounterRules.reconcile(conductorDamaged, mapOf("compliance_avatar" to avatarDef), registry, w5Start)
        assertTrue(afterInterrupt.combatants.getValue("compliance_avatar").statusEffects.any { it.id == Crew.OPENING_STATUS })
        assertTrue(afterInterrupt.combatants.getValue("nova").statusEffects.any { it.id == "shield" })
        assertTrue(afterInterrupt.combatants.getValue("zeke").statusEffects.any { it.id == "shield" })
    }
}
