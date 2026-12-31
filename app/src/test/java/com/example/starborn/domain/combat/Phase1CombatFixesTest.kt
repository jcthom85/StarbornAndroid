package com.example.starborn.domain.combat

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.data.assets.WorldAssetDataSource
import com.example.starborn.domain.inventory.ItemUseResult
import com.example.starborn.domain.model.BuffEffect
import com.example.starborn.domain.model.Item
import com.example.starborn.domain.model.Skill
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase1CombatFixesTest {
    private val reader = AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance)
    private val assets = WorldAssetDataSource(reader)
    private val registry = StatusRegistry(assets.loadStatuses())
    private val engine = CombatEngine(statusRegistry = registry, random = kotlin.random.Random(7))
    private val itemsById = reader.readList<Item>("items.json").associateBy { it.id }
    private val skillsById = assets.loadSkills().associateBy { it.id }

    private val deterministicRng = object : CombatRandom {
        override fun nextDouble(from: Double, until: Double) = 50.0.coerceIn(from, until - 0.0001)
        override fun nextInt(from: Int, until: Int) = 0
    }

    private fun makeCombatant(
        id: String,
        side: CombatSide,
        resistances: ResistanceProfile = ResistanceProfile(),
        passiveId: String? = null,
        weapon: CombatWeapon? = null
    ) = Combatant(
        id = id,
        name = id,
        side = side,
        stats = StatBlock(
            maxHp = 1000,
            strength = 40,
            vitality = 20,
            agility = 20,
            focus = 30,
            luck = 10,
            speed = 15,
            stability = 120
        ),
        resistances = resistances,
        weapon = weapon,
        accessoryPassiveId = passiveId,
        accessoryName = passiveId
    )

    private fun processor() = CombatActionProcessor(
        engine = engine,
        statusRegistry = registry,
        skillLookup = skillsById::get,
        itemLookup = itemsById::get,
        consumeItem = { itemId ->
            val item = itemsById[itemId]
            val dmg = item?.effect?.damage ?: 0
            if (item != null && dmg > 0) ItemUseResult.Damage(item, dmg) else null
        },
        forcePhysicalHit = { _, _ -> true },
        random = deterministicRng
    )

    @Test
    fun lethalDamageClearsEffectsAndTheSameActionCannotAddNewOnes() {
        val zeke = makeCombatant("zeke", CombatSide.PLAYER)
        val enemy = makeCombatant("enemy", CombatSide.ENEMY)
        val setup = engine.beginEncounter(CombatSetup(listOf(zeke), listOf(enemy)))
        val shielded = engine.applyStatus(setup, "zeke", "shield", 2)
        val eroded = engine.applyStatus(shielded, "zeke", "erosion", 2)
        val prepared = engine.applyBuffs(eroded, "zeke", listOf(BuffEffect("defense", 20, 2)))
        val ready = prepared.copy(combatants = prepared.combatants +
            ("zeke" to prepared.combatants.getValue("zeke").copy(breakTurns = 2, activeCooldowns = mapOf("move" to 2))))
        val defeated = engine.applyDamage(ready, "enemy", "zeke", 1000, "physical")

        val actor = defeated.combatants.getValue("zeke")
        assertFalse(actor.isAlive)
        assertTrue(actor.statusEffects.isEmpty())
        assertTrue(actor.buffs.isEmpty())
        assertEquals(0, actor.breakTurns)
        assertEquals(mapOf("move" to 2), actor.activeCooldowns)
        assertSame(defeated, engine.applyStatus(defeated, "zeke", "short", 2))
        assertSame(defeated, engine.applyBuffs(defeated, "zeke", listOf(BuffEffect("defense", 20, 2))))
        val revived = engine.applyHeal(defeated, "nova", "zeke", 50).combatants.getValue("zeke")
        assertEquals(50, revived.hp)
        assertTrue(revived.statusEffects.isEmpty())
        assertTrue(revived.buffs.isEmpty())
    }

    @Test
    fun lethalStatusTickStopsRemainingTicksIncludingRegeneration() {
        val nova = makeCombatant("nova", CombatSide.PLAYER)
        val enemy = makeCombatant("enemy", CombatSide.ENEMY)
        var state = engine.beginEncounter(CombatSetup(listOf(nova), listOf(enemy)))
        state = engine.applyDamage(state, "enemy", "nova", 990, "physical")
        state = engine.applyStatus(state, "nova", "erosion", 2, potency = 20)
        state = engine.applyStatus(state, "nova", "regen", 2, potency = 80)
        state = engine.applyStatus(state, "nova", "meltdown", 2, potency = 20)

        val after = engine.tickEndOfTurn(state, "nova")
        assertFalse(after.combatants.getValue("nova").isAlive)
        assertTrue(after.combatants.getValue("nova").statusEffects.isEmpty())
        val finalTick = after.log.drop(state.log.size).single() as CombatLogEntry.Damage
        assertEquals("status_erosion", finalTick.sourceId)
        assertTrue(finalTick.targetDefeated)
        assertSame(after, engine.tickEndOfTurn(after, "nova"))
    }

    @Test
    fun exposedStatusesAmplifySkillDamageAcrossWorlds2To4() {
        val attacker = makeCombatant("nova", CombatSide.PLAYER)
        val target = makeCombatant("boss", CombatSide.ENEMY)
        val baseState = engine.beginEncounter(CombatSetup(listOf(attacker), listOf(target))).withPips("nova", 2)
        val baselineDmg = processor().execute(
            baseState,
            CombatAction.SkillUse("nova", "nova_blast_wave", listOf("boss"))
        ) { CombatReward() }.log.filterIsInstance<CombatLogEntry.Damage>().single().amount

        listOf("exposed", "sector9_exposed", "spire_exposed", "radiators_exposed").forEach { statusId ->
            val exposedState = baseState.copy(
                combatants = baseState.combatants + (
                    "boss" to baseState.combatants.getValue("boss").copy(
                        statusEffects = listOf(StatusEffect(statusId, remainingTurns = 2))
                    )
                )
            )
            val exposedDmg = processor().execute(
                exposedState,
                CombatAction.SkillUse("nova", "nova_blast_wave", listOf("boss"))
            ) { CombatReward() }.log.filterIsInstance<CombatLogEntry.Damage>().single().amount
            assertTrue("Expected $statusId ($exposedDmg) > baseline ($baselineDmg)", exposedDmg > baselineDmg)
        }
    }

    @Test
    fun defendResolvesGuardMitigationAndTriggersDefensiveAccessoryPassives() {
        val defender = makeCombatant(
            "zeke",
            CombatSide.PLAYER,
            passiveId = AccessoryPassives.SHIELD_REFLECT_STABILITY
        )
        val enemy = makeCombatant("enemy", CombatSide.ENEMY)
        val unguardedState = engine.beginEncounter(CombatSetup(listOf(defender), listOf(enemy)))
        val guardedState = processor().execute(unguardedState, CombatAction.Defend("zeke")) { CombatReward() }

        val unguardedDmg = processor().execute(
            unguardedState,
            CombatAction.BasicAttack("enemy", "zeke")
        ) { CombatReward() }.log.filterIsInstance<CombatLogEntry.Damage>().single().amount

        val afterGuardedHit = processor().execute(
            guardedState,
            CombatAction.BasicAttack("enemy", "zeke")
        ) { CombatReward() }
        val defendedHit = afterGuardedHit.log.filterIsInstance<CombatLogEntry.Damage>().last()
        val guardedDmg = defendedHit.amount

        assertTrue("Expected Guard to halve incoming damage before flat bonus ($guardedDmg < $unguardedDmg)", guardedDmg <= unguardedDmg / 2)
        assertEquals(unguardedDmg - guardedDmg, defendedHit.guardDamagePrevented)
        assertEquals(0, defendedHit.braceDamagePrevented)
        assertTrue(
            "Expected Reactive Plating stability reflect while defending",
            afterGuardedHit.combatants.getValue("enemy").stability < 120
        )
    }

    @Test
    fun retiredUtilityCommandsCannotSpendATurnOrMomentum() {
        val player = makeCombatant("nova", CombatSide.PLAYER)
        val enemy = makeCombatant("enemy", CombatSide.ENEMY)
        var state = engine.beginEncounter(CombatSetup(listOf(player), listOf(enemy)))
        state = state.copy(
            combatants = state.combatants + ("nova" to state.combatants.getValue("nova").copy(momentum = 3))
        )

        val afterScan = processor().execute(
            state,
            CombatAction.SkillUse("nova", "source_art_scan", listOf("enemy"))
        ) { CombatReward() }
        org.junit.Assert.assertSame(state, afterScan)
        val smoke = processor().execute(state, CombatAction.SkillUse("nova", "nova_smoke_bomb", listOf("nova"))) { CombatReward() }
        org.junit.Assert.assertSame(state, smoke)
        assertEquals(3, smoke.combatants.getValue("nova").momentum)
    }

    @Test
    fun fireElectricCryoSunbeamAndGrenadesResolveToExpectedElements() {
        assertEquals(10.0, itemsById.getValue("relic_mod_biolum_focus").equipment?.critRate ?: 0.0, 0.001)

        val electricWeapon = CombatWeapon(
            itemId = "test_elec",
            name = "Electric Gun",
            weaponType = "pistol",
            minDamage = 10,
            maxDamage = 10,
            attack = WeaponAttack.SingleTarget(1.0, element = "electric")
        )
        val cryoWeapon = CombatWeapon(
            itemId = "test_cryo",
            name = "Cryo Gun",
            weaponType = "pistol",
            minDamage = 10,
            maxDamage = 10,
            attack = WeaponAttack.SingleTarget(1.0, element = "cryo")
        )
        val shockWeakRobot = makeCombatant("robot", CombatSide.ENEMY, resistances = ResistanceProfile(shock = -100, freeze = -100, burn = -100))

        val elecState = engine.beginEncounter(CombatSetup(listOf(makeCombatant("nova", CombatSide.PLAYER, weapon = electricWeapon)), listOf(shockWeakRobot)))
        val elecHit = processor().execute(elecState, CombatAction.BasicAttack("nova", "robot")) { CombatReward() }
            .log.filterIsInstance<CombatLogEntry.Damage>().single()
        assertEquals("shock", elecHit.element)
        assertTrue(elecHit.isWeakness)

        val cryoState = engine.beginEncounter(CombatSetup(listOf(makeCombatant("nova", CombatSide.PLAYER, weapon = cryoWeapon)), listOf(shockWeakRobot)))
        val cryoHit = processor().execute(cryoState, CombatAction.BasicAttack("nova", "robot")) { CombatReward() }
            .log.filterIsInstance<CombatLogEntry.Damage>().single()
        assertEquals("freeze", cryoHit.element)
        assertTrue(cryoHit.isWeakness)

        val orionState = engine.beginEncounter(CombatSetup(listOf(makeCombatant("orion", CombatSide.PLAYER)), listOf(shockWeakRobot)))
        val sunbeamHit = processor().execute(orionState.withPips("orion", 1), CombatAction.SkillUse("orion", "orion_sunbeam", listOf("robot"))) { CombatReward() }
            .log.filterIsInstance<CombatLogEntry.Damage>().single()
        assertEquals("burn", sunbeamHit.element)
        assertTrue(sunbeamHit.isWeakness)

        // Pulse grenade shatters barriers and deals Shock damage
        val shieldedRobot = elecState.copy(
            combatants = elecState.combatants + (
                "robot" to elecState.combatants.getValue("robot").copy(
                    statusEffects = listOf(StatusEffect("invulnerable", 2))
                )
            )
        )
        val afterPulse = processor().execute(
            shieldedRobot,
            CombatAction.ItemUse("nova", "pulse_grenade", "robot")
        ) { CombatReward() }
        val pulseHit = afterPulse.log.filterIsInstance<CombatLogEntry.Damage>().single()
        assertEquals("shock", pulseHit.element)
        assertTrue(pulseHit.amount > 0)
        assertFalse(afterPulse.combatants.getValue("robot").statusEffects.any { it.id == "invulnerable" })
    }
}
