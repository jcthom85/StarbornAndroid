package com.example.starborn.domain.combat

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.data.assets.WorldAssetDataSource
import org.junit.Assert.*
import org.junit.Test

class SmokeGuardTest {
    private val assets = WorldAssetDataSource(AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance))
    private val registry = StatusRegistry(assets.loadStatuses())
    private val engine = CombatEngine(statusRegistry = registry)
    private val stats = StatBlock(5000, 30, 10, 20, 30, 5, 12, stability = 1000)
    private val guard = CombatAction.Defend("nova")
    private val bomb = CombatAction.SkillUse("nova", NovaWeaponUpgrades.SMOKE, listOf("nova"))
    private val tide = CombatAction.SkillUse("silent_shore_wraith", "source_tide", listOf("nova"))
    private val skills = assets.loadSkills(1).associateBy { it.id }
    private fun processor(roll: Double = 50.0): CombatActionProcessor {
        return CombatActionProcessor(engine, registry,
            skills::get, prototypeMode = true, explicitStatusSkillIds = skills.keys, random = object : CombatRandom {
                override fun nextDouble(from: Double, until: Double) = roll.coerceIn(from, until - 0.0001)
                override fun nextInt(from: Int, until: Int) = from
            })
    }

    private fun start(accessory: String? = null, owned: Boolean = true) = engine.beginEncounter(CombatSetup(
        listOf(Combatant("nova", "Nova", CombatSide.PLAYER, stats, accessoryPassiveId = accessory,
            talents = if (owned) setOf(NovaWeaponUpgrades.SMOKE) else emptySet()),
            Combatant("zeke", "Zeke", CombatSide.PLAYER, stats)),
        listOf(Combatant("silent_shore_wraith", "Wraith", CombatSide.ENEMY, stats))))
    private fun CombatActionProcessor.act(state: CombatState, command: CombatAction) =
        execute(state, command) { CombatReward() }
    private fun CombatState.nova() = combatants.getValue("nova")
    private fun CombatState.evasion() = nova().buffs.singleOrNull { it.effect.stat == "evasion" }
    private fun CombatState.duration(id: String) = nova().statusEffects.singleOrNull { it.id == id }?.remainingTurns

    @Test fun retainedUnlockImprovesOnlyNovasOwnGuard() {
        val before = start().withPips("nova", 2)
        val upgraded = processor()
        val skill = skills.getValue(NovaWeaponUpgrades.SMOKE)
        assertEquals("passive", skill.type)
        assertEquals("Smoke Bomb · Guard upgrade", NovaWeaponUpgrades.unlockName(skill.id, skill.name))
        assertFalse(SkillEconomy.classified(skill.id))
        assertSame(before, upgraded.act(before, bomb))
        val ordinary = upgraded.act(start(owned = false), guard)
        assertEquals(2, ordinary.duration("guard"))
        assertNull(ordinary.evasion())
        for (action in listOf(CombatAction.Defend("zeke"),
            CombatAction.SkillUse("nova", SkillEconomy.CONSTRUCT, listOf("nova", "zeke")))) {
            val after = upgraded.act(before, action)
            assertTrue(after.combatants.values.none { unit -> unit.buffs.any { it.effect.stat == "evasion" } })
            assertNull(after.evasion())
            assertTrue(after.log.filterIsInstance<CombatLogEntry.ActionQueued>().any { it.action == action })
        }
        for (bank in 0..3) {
            val ready = before.withPips("nova", bank)
            val next = upgraded.act(ready, guard)
            assertEquals(bank, next.nova().momentum)
            assertFalse(NovaWeaponUpgrades.SMOKE in next.nova().activeCooldowns)
            assertNull(next.duration("shield"))
            assertEquals(2, next.duration("guard"))
            assertEquals(15, next.evasion()?.effect?.value)
            assertEquals(2, next.evasion()?.remainingTurns)
            assertEquals(20, next.nova().buffs.single { it.effect.stat == "defense" }.effect.value)
        }
    }

    @Test fun personalTurnsRefreshWithoutStackingOrGrantingGenericMomentum() {
        val upgraded = processor()
        var state = start(AccessoryPassives.ATB_HEADSTART_EVASION)
        assertEquals(10, state.evasion()?.effect?.value)
        repeat(5) {
            state = upgraded.act(state, guard)
            assertEquals(15, state.evasion()?.effect?.value)
            assertEquals(2, state.evasion()?.remainingTurns)
            assertEquals(0, state.nova().momentum)
        }
        state = engine.tickEndOfTurn(state, "zeke")
        assertEquals(2, state.evasion()?.remainingTurns)
        state = engine.tickEndOfTurn(state, "nova")
        assertEquals(1, state.evasion()?.remainingTurns)
        state = engine.tickEndOfTurn(state, "nova")
        assertNull(state.evasion())
        assertNull(state.duration("guard"))
        val bracelet = start(AccessoryPassives.GUARD_SHIELD_MOMENTUM)
        assertEquals(1, upgraded.act(bracelet, guard).nova().momentum)
        assertEquals(1, processor().act(start(AccessoryPassives.GUARD_SHIELD_MOMENTUM, owned = false), guard).nova().momentum)
    }

    @Test fun repeatGuardDoesNotGrantTheOldShield() {
        val proc = processor()
        val repeated = proc.act(proc.act(start(), guard), guard)
        assertNull(repeated.duration("shield"))
        assertEquals(2, repeated.duration("guard"))
        val hit = proc.act(repeated, tide).log.filterIsInstance<CombatLogEntry.Damage>().single()
        assertEquals(8, hit.amount)
    }

    @Test fun silenceAllowsGuardAndTheFirstEvadedTideCannotRefreshIt() {
        fun silenced(owned: Boolean) = engine.applyStatus(start(owned = owned), "nova", "silence", 2, sourceId = tide.actorId)
        val before = silenced(true)
        val proc = processor(roll = 82.0)
        assertSame(before, proc.act(before, bomb))
        val ordinary = proc.act(proc.act(silenced(false), guard), tide)
        val trial = proc.act(proc.act(before, guard), tide)
        assertTrue(ordinary.nova().hp < before.nova().hp)
        assertEquals(2, ordinary.duration("silence"))
        assertEquals(1, trial.duration("silence"))
        assertEquals("miss", trial.log.filterIsInstance<CombatLogEntry.Damage>().single().element)
        assertEquals(before.nova().hp, trial.nova().hp)
    }
}
