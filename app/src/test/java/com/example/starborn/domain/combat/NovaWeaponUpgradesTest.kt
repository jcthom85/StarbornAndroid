package com.example.starborn.domain.combat

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.data.assets.WorldAssetDataSource
import com.example.starborn.domain.leveling.CrewBuildPrototype
import org.junit.Assert.*
import org.junit.Test

class NovaWeaponUpgradesTest {
    private val assets = WorldAssetDataSource(AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance))
    private val skills = assets.loadSkills(1).associateBy { it.id }
    private val registry = StatusRegistry(assets.loadStatuses())
    private val engine = CombatEngine(statusRegistry = registry)
    private fun processor(miss: Boolean = false) = CombatActionProcessor(engine, registry, skills::get,
        random = object : CombatRandom {
            override fun nextDouble(from: Double, until: Double) = if (miss) until - .001 else from
            override fun nextInt(from: Int, until: Int) = from
        })

    private fun start(style: WeaponAttack = WeaponAttack.SingleTarget(), payload: String? = null,
                      upgrades: Set<String> = NovaWeaponUpgrades.ids, resistance: Int = 0): CombatState {
        val stats = StatBlock(5000, 60, 10, 20, 30, 5, 12, stability = 1000)
        val weapon = CombatWeapon("test", "Test", "gun", style, statusOnHit = payload, statusChance = 100.0)
        return engine.beginEncounter(CombatSetup(
            listOf(Combatant("nova", "Nova", CombatSide.PLAYER, stats, weapon = weapon, talents = upgrades),
                Combatant("zeke", "Zeke", CombatSide.PLAYER, stats)),
            listOf("a", "b").map { Combatant(it, it, CombatSide.ENEMY, stats.copy(statusResistance = resistance)) }
        ))
    }

    private fun CombatState.unit(id: String) = combatants.getValue(id)
    private fun CombatState.update(id: String, transform: (CombatantState) -> CombatantState) =
        copy(combatants = combatants + (id to transform(unit(id))))
    private fun CombatState.shoot(id: String = "a", miss: Boolean = false) =
        processor(miss).execute(this, CombatAction.BasicAttack("nova", id)) { CombatReward() }
    private fun CombatState.burns(id: String) = unit(id).statusEffects.filter { it.id == "meltdown" }
    private fun CombatState.triggers(label: String) =
        log.filterIsInstance<CombatLogEntry.PassiveTriggered>().count { it.label == label }

    private val lens = setOf(NovaWeaponUpgrades.SCAN)
    private fun CombatState.scans() = log.filterIsInstance<CombatLogEntry.PassiveTriggered>()
        .filter { it.scanResults.isNotEmpty() }

    @Test fun lensRevealsBothTiersOnResistanceAndDoesNotRetry() {
        val ready = start(upgrades = lens, resistance = 100).withPips("nova", 3).update("a") {
            it.copy(combatant = it.combatant.copy(resistances = ResistanceProfile(shock = -100, source = -50, acid = 50)))
        }
        val hit = ready.shoot()
        assertEquals(setOf("shock", "source"), hit.scans().single().scanResults.getValue("a"))
        assertFalse(hit.scans().single().detail.contains("Discord"))
        assertTrue(hit.unit("a").statusEffects.none { it.id == "weak" })
        assertEquals(3, hit.unit("nova").momentum)
        val again = hit.update("a") { it.copy(combatant = it.combatant.copy(stats = it.combatant.stats.copy(statusResistance = 0))) }.shoot()
        assertTrue(again.unit("a").statusEffects.none { it.id == "weak" })
        assertEquals(1, again.scans().size)
    }

    @Test fun lensRequiresOwnedDamagingBasicAndWaitsForDischarge() {
        assertTrue(start().shoot().scans().isEmpty())
        val ready = start(upgrades = lens)
        assertFalse(ready.shoot(miss = true).unit("a").scannedByLens)
        assertFalse(ready.update("a") { it.copy(combatant = it.combatant.copy(
            resistances = ResistanceProfile(physical = 100))) }.shoot().unit("a").scannedByLens)
        val zeke = processor().execute(ready, CombatAction.BasicAttack("zeke", "a")) { CombatReward() }
        assertFalse(zeke.unit("a").scannedByLens)
        val charging = start(WeaponAttack.ChargedSplash(), upgrades = NovaWeaponUpgrades.basicPassives).shoot()
        assertTrue(charging.scans().isEmpty())
        val fired = charging.shoot()
        assertEquals(setOf("a", "b"), fired.scans().single().scanResults.keys)
        assertTrue(fired.scans().single().detail.endsWith("Discord ×2"))
        assertEquals(1, fired.triggers("Plasma Burst"))
        assertEquals(2, fired.unit("nova").momentum)
    }

    @Test fun lensRefreshesDiscordWithoutStackingAndReadsTheActiveFrequency() {
        val ready = start(upgrades = lens).update("a") {
            it.copy(statusEffects = listOf(StatusEffect("weak", 1), StatusEffect("ring_frequency_shock", 3)))
        }
        val hit = ready.shoot()
        assertEquals(setOf("burn"), hit.scans().single().scanResults.getValue("a"))
        val discord = hit.unit("a").statusEffects.single { it.id == "weak" }
        assertEquals(1, discord.stacks)
        assertEquals(2, discord.remainingTurns)
    }

    @Test fun spreadScansEachInstanceIncludingKillsAndFreshReplacements() {
        val initial = start(WeaponAttack.AllEnemies(), upgrades = lens)
        val fired = initial.update("a") { it.copy(hp = 1, combatant = it.combatant.copy(
            resistances = ResistanceProfile(freeze = -100))) }.shoot()
        val results = fired.scans().single().scanResults
        assertEquals(setOf("freeze"), results.getValue("a"))
        assertTrue(results.getValue("b").isEmpty())
        assertFalse(fired.unit("a").isAlive)
        assertTrue(fired.unit("a").statusEffects.none { it.id == "weak" })
        assertEquals(2, fired.unit("b").statusEffects.single { it.id == "weak" }.remainingTurns)
        val next = fired.update("a") { initial.unit("a") }.shoot()
        assertEquals(setOf("a"), next.scans().last().scanResults.keys)
        assertEquals(2, next.scans().size)
        assertEquals("No weaknesses · Discord", next.scans().last().detail)
        assertEquals(1, next.unit("b").statusEffects.single { it.id == "weak" }.stacks)
    }

    @Test fun retiredCommandsCannotConsumeTheTurnOrCancelACharge() {
        val state = start(WeaponAttack.ChargedSplash()).shoot().withPips("nova", 3)
        assertNotNull(state.unit("nova").weaponCharge)
        for (id in NovaWeaponUpgrades.basicPassives) {
            val skill = skills.getValue(id)
            assertEquals("passive", skill.type)
            assertEquals(0, skill.basePower)
            val stale = CombatActionProcessor(engine, registry, { skill.copy(type = "active", basePower = 90) })
            for (p in listOf(processor(), stale)) {
                assertSame(state, p.execute(state, CombatAction.SkillUse("nova", id, listOf("a"))) { CombatReward() })
            }
        }
        val fired = state.withPips("nova", 0).shoot("b")
        assertEquals(2, fired.unit("nova").momentum)
        assertEquals(1, fired.burns("b").size)
        assertTrue(fired.burns("a").isEmpty())
    }

    @Test fun spreadUsesOneTargetEvenWhenTwoOpeningsPayOut() {
        val initial = start(WeaponAttack.AllEnemies())
        val marked = listOf("a", "b").fold(initial) { state, id ->
            state.update(id) { it.copy(statusEffects = listOf(StatusEffect(CrewBuildPrototype.OPENING_STATUS, 2, sourceId = "zeke"))) }
        }
        for (pips in 0..3) {
            val after = marked.withPips("nova", pips).shoot("b")
            assertEquals(minOf(pips + 2, 3), after.unit("nova").momentum)
            assertEquals(2, after.triggers("Crew Combo"))
            assertEquals(if (pips < 2) 1 else 0, after.burns("b").size)
            assertTrue(after.burns("a").isEmpty())
        }
        val lethal = marked.update("b") { it.copy(hp = 1) }.shoot("b")
        assertEquals(1, lethal.burns("a").size)
        assertTrue(lethal.burns("b").isEmpty())
    }

    @Test fun onlyAnEligibleCrossingStartsRecharge() {
        val missed = start().withPips("nova", 1).shoot(miss = true)
        assertEquals(2, missed.unit("nova").momentum)
        val weapon = start(payload = "burn").withPips("nova", 1).shoot()
        assertEquals(1, weapon.burns("a").single().stacks)
        for (result in listOf(missed, start().shoot(), start(resistance = 100).withPips("nova", 1).shoot(),
            start(upgrades = emptySet()).withPips("nova", 1).shoot(), weapon)) {
            assertEquals(0, result.triggers("Plasma Burst"))
            assertEquals(0, result.unit("nova").plasmaRecharge)
            if (result !== weapon) assertTrue(result.burns("a").isEmpty())
        }
    }

    @Test fun meltdownUsesExistingBossCapAndTwoFullPersonalTurns() {
        var state = start().withPips("nova", 1).shoot()
        assertEquals(3, state.burns("a").single().remainingTurns)
        val hp = state.unit("a").hp
        repeat(3) { state = engine.tickEndOfTurn(state, "a") }
        assertEquals(hp - 3 * 120, state.unit("a").hp)
        assertEquals(2, state.unit("nova").plasmaRecharge)
        for (remaining in listOf(1, 0)) {
            state = state.withPips("nova", 1).shoot("b")
            assertEquals(remaining, state.unit("nova").plasmaRecharge)
            assertTrue(state.burns("b").isEmpty())
        }
        state = state.withPips("nova", 1).shoot("b")
        assertEquals(2, state.triggers("Plasma Burst"))
        assertEquals(1, state.burns("b").size)
    }

    @Test fun rendUsesPreHitVulnerabilityForHpOnlyAndEachSpreadTargetIndependently() {
        for (status in listOf("stagger", "staggered", "stun", "broken", "freeze")) {
            fun attack(ids: Set<String>) = start(WeaponAttack.AllEnemies(), upgrades = ids).update("a") {
                if (status == "broken") it.copy(breakTurns = 1)
                else it.copy(statusEffects = listOf(StatusEffect(status, 1)))
            }.shoot()
            val plain = attack(emptySet())
            val rend = attack(setOf(NovaWeaponUpgrades.REND))
            val eligible = status != "freeze"
            assertEquals(eligible, rend.unit("a").hp < plain.unit("a").hp)
            assertEquals(plain.unit("a").stability, rend.unit("a").stability)
            assertEquals(plain.unit("b"), rend.unit("b"))
            assertEquals(if (eligible) 1 else 0, rend.triggers("Rend Round"))
            assertFalse(rend.unit("a").statusEffects.any { it.id == "bleed" })
        }
        val broken = start(payload = "stagger").update("a") { it.copy(stability = 1) }.shoot()
        assertTrue(broken.unit("a").breakTurns > 0)
        assertEquals(0, broken.triggers("Rend Round"))
        val skill = CombatAction.SkillUse("nova", "nova_arc_tether", listOf("a"))
        val cast = processor().execute(broken, skill) { CombatReward() }
        assertNotSame(broken, cast)
        assertEquals(0, cast.triggers("Rend Round"))
    }
}
