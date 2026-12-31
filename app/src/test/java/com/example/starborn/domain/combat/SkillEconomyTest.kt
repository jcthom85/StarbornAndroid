package com.example.starborn.domain.combat

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.data.assets.WorldAssetDataSource
import com.example.starborn.domain.leveling.CrewBuildPrototype as Crew
import com.example.starborn.domain.session.GameSessionState
import org.junit.Assert.*
import org.junit.Test

internal fun CombatState.withPips(id: String, pips: Int) =
    copy(combatants = combatants + (id to combatants.getValue(id).copy(momentum = pips)))

class SkillEconomyTest {
    private val assets = WorldAssetDataSource(AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance))
    private val registry = StatusRegistry(assets.loadStatuses())
    private val engine = CombatEngine(statusRegistry = registry)
    private val skills = assets.loadSkills(1).map { Crew.tune(it, GameSessionState(progressionPrototypeVersion = 1)) }
        .associateBy { it.id }
    private val processor = CombatActionProcessor(engine, registry, skills::get, forcePhysicalHit = { _, _ -> true },
        explicitStatusSkillIds = skills.keys, random = object : CombatRandom {
            override fun nextDouble(from: Double, until: Double) = from
            override fun nextInt(from: Int, until: Int) = from
        })
    private val stats = StatBlock(5000, 30, 10, 20, 30, 5, 12, stability = 1000)
    private fun start(owner: String = "nova", weapon: CombatWeapon? = null) = engine.beginEncounter(CombatSetup(
        listOf(Combatant(owner, owner, CombatSide.PLAYER, stats, weapon = weapon),
            Combatant("zeke", "Zeke", CombatSide.PLAYER, stats)),
        listOf("a", "b").map { Combatant(it, it, CombatSide.ENEMY, stats) }
    ))

    @Test fun novaStartersRequireOneAndSpendTheWholeBankOnCommit() {
        for (id in listOf("nova_arc_tether", "nova_hydraulic_kick")) {
            val skill = skills.getValue(id)
            val action = CombatAction.SkillUse("nova", id, listOf("a"))
            assertEquals("1 Momentum min", SkillEconomy.minimumLabel(skill))
            for (bank in 0..3) {
                val state = start().withPips("nova", bank)
                val result = processor.execute(state, action) { CombatReward() }
                if (bank == 0) {
                    assertSame(state, result)
                    assertNull(SkillEconomy.targetSpend(skill, bank))
                } else {
                    assertEquals("Spend $bank Momentum", SkillEconomy.targetSpend(skill, bank))
                    assertEquals(bank, result.log.filterIsInstance<CombatLogEntry.Damage>().single().momentumSpent)
                    assertEquals(0, result.combatants.getValue("nova").momentum)
                }
            }
        }
    }

    @Test fun catalogAndTierCoverage() {
        val playable = skills.values.filter { it.character in setOf("nova", "orion", "gh0st", "zeke") && it.type != "passive" }
        assertTrue(playable.size >= 30)
        for (skill in playable) {
            assertTrue(skill.id, SkillEconomy.classified(skill.id))
            for (bank in 0..3) {
                val d = SkillEconomy.resolve(skill, bank)
                assertEquals(d.rule.minimum > bank, d.unavailable != null)
                assertEquals(bank, d.spent + d.remaining)
                if (d.unavailable != null) assertEquals(0, d.spent)
                if (d.rule.spend == SkillEconomy.Spend.KEEP) assertEquals(bank, d.remaining)
                assertEquals((skill.cooldown - if (d.powerTier >= 2) 1 else 0).coerceAtLeast(0), d.cooldown)
            }
        }
    }

    @Test fun attackPreviewMatchesEveryBankAndInvalidRequestsKeepCharge() {
        val skill = skills.getValue("nova_cryo_vent")
        val state = start()
        val actor = state.combatants.getValue("nova").copy(weaponCharge = WeaponChargeState("launcher", 1))
        val charging = state.copy(combatants = state.combatants + ("nova" to actor))
        val vent = CombatAction.SkillUse("nova", skill.id, listOf("a"))
        assertSame(charging, processor.execute(charging, vent) { CombatReward() })
        for (bank in 1..3) {
            val ready = charging.withPips("nova", bank)
            for (targets in listOf(emptyList(), listOf("zeke"), listOf("missing"), listOf("a", "a"))) {
                assertSame(ready, processor.execute(ready, vent.copy(targetIds = targets)) { CombatReward() })
            }
            val result = processor.execute(ready, vent) { CombatReward() }
            val d = SkillEconomy.resolve(skill, bank)
            val hit = result.log.filterIsInstance<CombatLogEntry.Damage>().single()
            assertEquals(bank, hit.momentumSpent)
            if (bank == 3) assertTrue(hit.critical)
            val after = result.combatants.getValue("nova")
            assertEquals(d.remaining, after.momentum)
            assertEquals(d.cooldown, after.activeCooldowns[skill.id])
            assertNull(after.weaponCharge)
            assertSame(result, processor.execute(result, vent) { CombatReward() })
        }
    }

    @Test fun pulseCostsOneAndFieldPatchKeepsTheBank() {
        for (bank in 0..3) {
            val state = start("orion").withPips("orion", bank)
            val pulse = CombatAction.SkillUse("orion", "orion_disruption_pulse", listOf("a", "b"))
            val after = processor.execute(state, pulse) { CombatReward() }
            if (bank == 0) assertSame(state, after) else {
                val actor = after.combatants.getValue("orion")
                assertEquals(bank - 1, actor.momentum)
                assertEquals(3, actor.activeCooldowns[pulse.skillId])
            }
            val patch = CombatAction.SkillUse("orion", Crew.PATCH_SKILL, listOf("zeke"))
            val patched = processor.execute(state, patch) { CombatReward() }
            assertEquals(bank, patched.combatants.getValue("orion").momentum)
            assertEquals(3, patched.combatants.getValue("orion").activeCooldowns[patch.skillId])
        }
    }

    @Test fun linkCannotBeCastEvenFromAnOldCommandOrDefinition() {
        val id = NovaWeaponUpgrades.LINK
        val link = skills.getValue(id)
        assertEquals("passive", link.type)
        assertFalse(SkillEconomy.classified(id))
        val stale = CombatActionProcessor(engine, registry, { link.copy(type = "active",
            basePower = 145, targeting = "all_allies", combatTags = listOf("heal", "aoe")) })
        for (bank in 0..3) {
            val state = start().withPips("nova", bank)
            val cast = CombatAction.SkillUse("nova", id, listOf("nova", "zeke"))
            assertSame(state, processor.execute(state, cast) { CombatReward() })
            assertSame(state, stale.execute(state, cast) { CombatReward() })
        }
    }

    @Test fun constructCostsOneAndGuardsLivingPartyUntilEachNextTurn() {
        val id = "source_art_construct"
        val cast = CombatAction.SkillUse("nova", id, listOf("nova", "zeke"))
        val initial = start()
        val wounded = initial.copy(combatants = initial.combatants.mapValues { (key, actor) ->
            actor.copy(hp = 100, stability = if (key == "zeke") 995 else 940)
        })
        assertSame(wounded, processor.execute(wounded, cast) { CombatReward() })
        for (bank in 1..3) {
            val ready = wounded.withPips("nova", bank)
            val payment = SkillEconomy.resolve(skills.getValue(id), bank)
            assertEquals("Spend 1 · Keep ${bank - 1}", payment.preview)
            assertEquals(0, payment.powerTier)
            assertFalse(payment.criticalOnHit)
            for (targets in listOf(listOf("nova"), listOf("nova", "a"), listOf("nova", "nova"))) {
                assertSame(ready, processor.execute(ready, cast.copy(targetIds = targets)) { CombatReward() })
            }
            val after = processor.execute(ready, cast) { CombatReward() }
            val nova = after.combatants.getValue("nova")
            assertEquals(bank - 1, nova.momentum)
            assertEquals(3, nova.activeCooldowns[id])
            assertSame(after, processor.execute(after, cast) { CombatReward() })
            assertEquals(955, nova.stability)
            assertEquals(1000, after.combatants.getValue("zeke").stability)
            assertEquals(ready.combatants.getValue("a"), after.combatants.getValue("a"))
            assertTrue(after.log.none { it is CombatLogEntry.Heal || it is CombatLogEntry.Damage })
            for (target in cast.targetIds) {
                assertEquals(100, after.combatants.getValue(target).hp)
                assertEquals(1, after.combatants.getValue(target).statusEffects.single { it.id == "guard" }.remainingTurns)
            }
            val hit = processor.execute(after, CombatAction.BasicAttack("a", "nova")) { CombatReward() }
            assertTrue(hit.log.filterIsInstance<CombatLogEntry.Damage>().single().guardDamagePrevented > 0)
            assertEquals(nova.stability, hit.combatants.getValue("nova").stability)
            val expired = processor.execute(hit, CombatAction.BasicAttack("zeke", "a")) { CombatReward() }
            assertTrue(expired.combatants.getValue("zeke").statusEffects.none { it.id == "guard" })
            assertTrue(expired.combatants.getValue("nova").statusEffects.any { it.id == "guard" })
        }
    }

    @Test fun constructPreservesLongerGuardAndCapsFullStability() {
        val ready = engine.applyStatus(start().withPips("nova", 1), "zeke", "guard", 2)
        val result = processor.execute(ready, CombatAction.SkillUse("nova", "source_art_construct",
            listOf("nova", "zeke"))) { CombatReward() }
        val guard = result.combatants.getValue("zeke").statusEffects.single { it.id == "guard" }
        assertEquals(2, guard.remainingTurns)
        assertEquals(1, guard.stacks)
        assertEquals(1000, result.combatants.getValue("nova").stability)
    }

    @Test fun spreadPaysOnceAcrossTwoMarksAndRespectsCap() {
        val s = start(weapon = CombatWeapon("spread", "Spread", "gun", WeaponAttack.AllEnemies()))
        val marked = s.copy(combatants = s.combatants.mapValues { (_, actor) ->
            if (actor.combatant.side == CombatSide.ENEMY) actor.copy(statusEffects =
                listOf(StatusEffect(Crew.OPENING_STATUS, 2, sourceId = "zeke"))) else actor
        })
        for (bank in 0..3) {
            val after = processor.execute(marked.withPips("nova", bank), CombatAction.BasicAttack("nova", "a")) { CombatReward() }
            val marks = after.log.filterIsInstance<CombatLogEntry.PassiveTriggered>().filter { it.openingFollowUpTargetId != null }
            assertEquals(2, marks.size)
            assertEquals(if (bank < 2) 1 else 0, marks.count { "+1 Momentum" in it.detail })
            assertEquals(minOf(3, bank + 2), after.combatants.getValue("nova").momentum)
        }
    }

    @Test fun missesStillBuildAndSpendButDoNotConsumeTheOpening() {
        val miss = CombatActionProcessor(engine, registry, skills::get, random = object : CombatRandom {
            override fun nextDouble(from: Double, until: Double) = until - 0.001
            override fun nextInt(from: Int, until: Int) = from
        })
        val s = start("gh0st")
        val target = s.combatants.getValue("a").copy(statusEffects = listOf(StatusEffect(Crew.OPENING_STATUS, 2, sourceId = "zeke")))
        val initial = s.copy(combatants = s.combatants + ("a" to target))
        val basic = miss.execute(initial, CombatAction.BasicAttack("gh0st", "a")) { CombatReward() }
        val skill = miss.execute(initial.withPips("gh0st", 3), CombatAction.SkillUse("gh0st", "gh0st_headshot", listOf("a"))) { CombatReward() }
        for (after in listOf(basic, skill)) {
            val log = after.log.filterIsInstance<CombatLogEntry.Damage>().single()
            assertEquals("miss", log.element)
            assertEquals(if (after === basic) 0 else 3, log.momentumSpent)
            assertEquals(if (after === basic) 1 else 0, after.combatants.getValue("gh0st").momentum)
            assertTrue(after.combatants.getValue("a").statusEffects.any { it.id == Crew.OPENING_STATUS })
        }
    }

    @Test fun blockedUnownedAndSpentUsesCannotCommit() {
        val s = start().withPips("nova", 1)
        val actor = s.combatants.getValue("nova")
        val jammed = s.copy(combatants = s.combatants + ("nova" to actor.copy(statusEffects = listOf(StatusEffect("silence", 2)))))
        val vent = CombatAction.SkillUse("nova", "nova_cryo_vent", listOf("a"))
        assertSame(jammed, processor.execute(jammed, vent) { CombatReward() })
        val locked = CombatActionProcessor(engine, registry, skills::get, ownsSkill = { _, _ -> false })
        assertSame(s, locked.execute(s, vent) { CombatReward() })
        val once = skills.getValue(vent.skillId).copy(usesPerBattle = 1, cooldown = 0)
        val limited = CombatActionProcessor(engine, registry, { once })
        val spent = limited.execute(s, vent) { CombatReward() }.withPips("nova", 1)
        assertTrue(spent.log.any { it is CombatLogEntry.ActionQueued })
        assertSame(spent, limited.execute(spent, vent) { CombatReward() })
    }

    @Test fun commandPreviewsRespectCapacityAndSupportEffects() {
        val s = start(weapon = CombatWeapon("rocket", "Launcher", "gun", WeaponAttack.ChargedSplash(1, 1.6, 0.5)))
        val actor = s.combatants.getValue("nova")
        val charged = actor.copy(weaponCharge = WeaponChargeState("rocket", 1))
        assertEquals("Charge", SkillEconomy.attackLabel(actor))
        assertEquals("Fire +2", SkillEconomy.attackLabel(charged))
        assertEquals("Fire +1", SkillEconomy.attackLabel(charged.copy(momentum = 2)))
        assertEquals("Fire", SkillEconomy.attackLabel(charged.copy(momentum = 3)))
        assertEquals("Need 1 more Momentum", SkillEconomy.resolve(skills.getValue("nova_blast_wave"), 1).preview)
        assertEquals("Spend 1 · Keep 2", SkillEconomy.resolve(skills.getValue("orion_disruption_pulse"), 3).preview)
        assertEquals("", SkillEconomy.resolve(skills.getValue(Crew.PATCH_SKILL), 3).bonusLabel)
    }
}
