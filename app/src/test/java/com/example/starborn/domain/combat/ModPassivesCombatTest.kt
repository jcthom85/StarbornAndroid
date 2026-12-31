package com.example.starborn.domain.combat

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.data.assets.WorldAssetDataSource
import com.example.starborn.domain.leveling.CrewBuildPrototype as Crew
import com.example.starborn.domain.leveling.NovaBuildPrototype as Nova
import org.junit.Assert.*
import org.junit.Test

class ModPassivesCombatTest {
    private val assets = WorldAssetDataSource(AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance))
    private val status = StatusRegistry(assets.loadStatuses())
    private val engine = CombatEngine(statusRegistry = status)
    private val skills = assets.loadSkills(Crew.VERSION).associateBy { it.id }

    @Test fun cryoBypassKeepsOnlyEligibleSkillHitsPhysicalPerTarget() {
        val nova = fighter("nova", passive = ModPassives.CRYO_BYPASS, element = "shock")
        val start = encounter(nova).update("a") { copy(statusEffects = listOf(StatusEffect("brittle", 2))) }
        val spread = use(start.withPips("nova", 1), CombatAction.SkillUse("nova", Nova.SCATTER_SKILL, listOf("a", "b")))
        val damage = spread.log.filterIsInstance<CombatLogEntry.Damage>()
        assertEquals(listOf("physical", "shock"), damage.map { it.element })
        assertEquals(1.5, damage.first().amount.toDouble() / damage.last().amount, 0.02)
        assertEquals("shock", use(start, CombatAction.BasicAttack("nova", "a")).lastHit().element)
        assertEquals("freeze", use(start.withPips("nova", 1), CombatAction.SkillUse("nova", "nova_cryo_vent", listOf("a"))).lastHit().element)
    }

    @Test fun gravitonCapsTheFirstGuardedHitAndSpendsItOnceOnPhysical() {
        val zeke = fighter("zeke", passive = ModPassives.GRAVITON_MATRIX)
        val start = encounter(zeke)
        val enemyAttack = CombatAction.BasicAttack("a", "zeke")
        val attack = CombatAction.BasicAttack("zeke", "a")
        assertTrue(use(start, enemyAttack).passives().isEmpty())
        val guarded = use(use(start, CombatAction.Defend("zeke")), enemyAttack)
        assertEquals(50, ModPassives.storedGuardDamage(guarded.combatants.getValue("zeke")))
        val energy = use(guarded, CombatAction.SkillUse("zeke", "zeke_overload_fists", listOf("b")))
        assertEquals(50, ModPassives.storedGuardDamage(energy.combatants.getValue("zeke")))

        val beforeHit = energy.combatants.getValue("a").stability
        val ordinary = energy.update("zeke") { copy(talentTriggers = emptyMap()) }
        val ordinaryHit = use(ordinary, attack)
        val spent = use(energy, attack)
        assertEquals(ordinaryHit.lastHit().amount, spent.lastHit().amount)
        assertEquals(
            50, (beforeHit - spent.combatants.getValue("a").stability) -
                (beforeHit - ordinaryHit.combatants.getValue("a").stability)
        )
        val secondGuard = use(use(spent, CombatAction.Defend("zeke")), enemyAttack)
        val again = use(secondGuard, attack)
        assertEquals(0, ModPassives.storedGuardDamage(again.combatants.getValue("zeke")))
        assertEquals(2, again.passives().count { it.label == ModPassives.GRAVITON_MATRIX })
        assertTrue(encounter(zeke).passives().isEmpty())
    }

    @Test fun astralWeaveRewardsTheShieldRecipientOnceAndOnlyWhenItMitigates() {
        val orion = fighter("orion", passive = ModPassives.ASTRAL_WEAVE)
        val zeke = fighter("zeke")
        val start = encounter(orion, zeke).update("zeke") { copy(momentum = 2) }
        val patch = CombatAction.SkillUse("orion", Crew.PATCH_SKILL, listOf("zeke"))
        val enemyAttack = CombatAction.BasicAttack("a", "zeke")
        val shielded = use(start, patch)
        assertEquals(2, shielded.combatants.getValue("zeke").momentum)
        assertEquals("orion", shielded.combatants.getValue("zeke").statusEffects.single { it.id == "shield" }.sourceId)
        val missed = use(shielded, enemyAttack, hitRoll = 99.9)
        assertEquals(2, missed.combatants.getValue("zeke").momentum)
        val hit = use(use(shielded, enemyAttack), enemyAttack)
        assertEquals(3, hit.combatants.getValue("zeke").momentum)
        assertEquals(1, hit.passives().count { it.label == ModPassives.ASTRAL_WEAVE })
        val afterSpending = use(hit, CombatAction.SkillUse("zeke", "zeke_shatter_blow", listOf("b")))
        assertEquals(0, afterSpending.combatants.getValue("zeke").momentum)
        val anotherHit = use(afterSpending, enemyAttack)
        assertEquals(0, anotherHit.combatants.getValue("zeke").momentum)
        assertEquals(1, anotherHit.passives().count { it.label == ModPassives.ASTRAL_WEAVE })

        val selfShielded = use(start, patch.copy(targetIds = listOf("orion")))
        assertTrue(use(selfShielded, enemyAttack.copy(targetId = "orion")).passives().isEmpty())
        val capped = shielded.update("zeke") { copy(momentum = 3) }
        assertTrue(use(capped, enemyAttack).passives().isEmpty())
    }

    @Test fun astralWeaveRechargesOnTheShieldCastersTurns() {
        val orion = fighter("orion", passive = ModPassives.ASTRAL_WEAVE)
        val zeke = fighter("zeke")
        val shielded = engine.applyStatus(encounter(orion, zeke), "zeke", "shield", 2, sourceId = "orion")
        val attack = CombatAction.BasicAttack("a", "zeke")
        val triggered = use(shielded, attack)
        val stillCooling = engine.tickEndOfTurn(engine.tickEndOfTurn(triggered, "orion"), "orion")
        assertEquals(1, use(stillCooling, attack).passives().count { it.label == ModPassives.ASTRAL_WEAVE })
        val ready = engine.tickEndOfTurn(stillCooling, "orion")
        assertEquals(2, use(ready, attack).passives().count { it.label == ModPassives.ASTRAL_WEAVE })
    }

    @Test fun bracingHalvesDirectHpDamageWithoutChangingStabilityDamage() {
        val start = encounter(fighter("nova"))
        val slam = CombatAction.SkillUse("a", "molten_slam", listOf("nova"))
        val normal = use(start, slam)
        val braced = use(start, slam.copy(braced = true))
        assertTrue(normal.lastHit().amount > 1)
        assertEquals(normal.lastHit().amount / 2, braced.lastHit().amount)
        assertEquals(normal.combatants.getValue("nova").stability, braced.combatants.getValue("nova").stability)
    }

    @Test fun ordinaryShieldRefreshRecordsItsActualCaster() {
        val orion = fighter("orion", passive = ModPassives.ASTRAL_WEAVE)
        val zeke = fighter("zeke")
        val legacy = engine.applyStatus(encounter(orion, zeke), "zeke", "shield", 2, sourceId = "orion")
        assertEquals("orion", legacy.combatants.getValue("zeke").statusEffects.single().sourceId)
        val refreshed = engine.applyStatus(legacy, "zeke", "shield", 2, sourceId = "zeke")
        assertEquals("zeke", refreshed.combatants.getValue("zeke").statusEffects.single().sourceId)
        assertTrue(use(refreshed, CombatAction.BasicAttack("a", "zeke")).passives().isEmpty())
    }

    @Test fun lifelineAdvancesOneWoundedAllyOnceWithoutSpendingTheAstralShieldReward() {
        val equipped = fighter("orion", passive = ModPassives.ASTRAL_WEAVE)
        val orion = equipped.copy(weapon = equipped.weapon!!.copy(name = "Lifeline Focus", passiveId = "lifeline_focus"))
        val start = encounter(orion, fighter("zeke")).update("zeke") { copy(hp = 1250) }
        val patch = CombatAction.SkillUse("orion", Crew.PATCH_SKILL, listOf("zeke"))
        assertTrue(use(start, patch).passives().isEmpty())
        val wounded = start.update("zeke") { copy(hp = 1249) }
        val shielded = use(wounded, patch)
        assertEquals(TurnGaugeGain("zeke", .20f), shielded.passives().single().turnGaugeGain)
        assertTrue(shielded.combatants.getValue("zeke").hp > 1250)
        assertEquals(0, shielded.combatants.getValue("zeke").momentum)

        val hit = use(shielded, CombatAction.BasicAttack("a", "zeke"))
        assertEquals(1, hit.combatants.getValue("zeke").momentum)
        val woundedAgain = hit.update("zeke") { copy(hp = 1000) }.update("orion") { copy(activeCooldowns = emptyMap()) }
        assertEquals(1, use(woundedAgain, patch).passives().count { it.turnGaugeGain != null })

        val injuredOrion = wounded.update("orion") { copy(hp = 1000) }
        assertTrue(use(injuredOrion, patch.copy(targetIds = listOf("orion"))).passives().isEmpty())
        assertTrue(use(wounded, patch.copy(targetIds = listOf("a"))).passives().isEmpty())
        assertTrue(use(wounded.update("orion") { copy(statusEffects = listOf(StatusEffect("stun", 2))) }, patch)
            .passives().isEmpty())
    }

    @Test fun catalyticTriggerTicksExistingEffectsWithoutStabilityDurationOrRepeat() {
        val gh0st = fighter("gh0st", passive = ModPassives.CATALYTIC_TRIGGER)
        val dots = listOf("meltdown", "bleed", "erosion", "regen").map { StatusEffect(it, 3) }
        val start = encounter(gh0st).update("gh0st") { copy(momentum = 3) }.update("a") { copy(statusEffects = dots) }
        val headshot = CombatAction.SkillUse("gh0st", "gh0st_headshot", listOf("a"))
        val shot = use(start, headshot)
        val control = use(start.update("gh0st") { copy(combatant = combatant.copy(modPassives = emptyMap())) }, headshot)
        assertEquals(4, shot.log.filterIsInstance<CombatLogEntry.Damage>().size)
        assertTrue(control.combatants.getValue("a").hp > shot.combatants.getValue("a").hp)
        assertEquals(control.combatants.getValue("a").stability, shot.combatants.getValue("a").stability)
        assertEquals(
            dots,
            shot.combatants.getValue("a").statusEffects.filterNot { it.id == com.example.starborn.domain.leveling.CrewBuildPrototype.OPENING_STATUS }
        )
        val nextShot = use(shot.update("gh0st") { copy(momentum = 3, activeCooldowns = emptyMap()) }, headshot)
        assertEquals(1, nextShot.passives().count { it.label == ModPassives.CATALYTIC_TRIGGER })
        assertEquals(5, nextShot.log.filterIsInstance<CombatLogEntry.Damage>().size)
        val ready = engine.tickEndOfTurn(nextShot, "gh0st")
            .update("gh0st") { copy(momentum = 3, activeCooldowns = emptyMap()) }
        assertEquals(2, use(ready, headshot).passives().count { it.label == ModPassives.CATALYTIC_TRIGGER })
        assertTrue(use(start, headshot, hitRoll = 99.9).passives().isEmpty())
    }

    private fun fighter(id: String, passive: String? = null, element: String? = null) = Combatant(
        id, id, CombatSide.PLAYER, StatBlock(2500, 35, 12, 20, 0, 0, 20),
        weapon = CombatWeapon("test_weapon", "Test Weapon", "pistol", WeaponAttack.SingleTarget(element = element)),
        modPassives = passive?.let { mapOf(it to it) }.orEmpty()
    )

    private fun encounter(vararg party: Combatant): CombatState = engine.beginEncounter(
        CombatSetup(party.toList(), listOf("a", "b").map {
            Combatant(it, it, CombatSide.ENEMY, StatBlock(3000, 100, 0, 15, 0, 0, 15, stability = 1000))
        })
    )

    private fun use(state: CombatState, action: CombatAction, hitRoll: Double = 10.0): CombatState {
        var first = true
        val fixed = object : CombatRandom {
            override fun nextInt(from: Int, until: Int) = from
            override fun nextDouble(from: Double, until: Double): Double {
                val roll = if (first && (action is CombatAction.BasicAttack ||
                        action is CombatAction.SkillUse && action.skillId == "gh0st_headshot")) hitRoll else 90.0
                first = false
                return roll
            }
        }
        return CombatActionProcessor(engine, status, skills::get, random = fixed,
            explicitStatusSkillIds = setOf(Crew.PATCH_SKILL, "nova_cryo_vent"))
            .execute(state, action) { CombatReward() }
    }

    private fun CombatState.update(id: String, change: CombatantState.() -> CombatantState): CombatState =
        copy(combatants = combatants + (id to combatants.getValue(id).change()))

    private fun CombatState.passives() = log.filterIsInstance<CombatLogEntry.PassiveTriggered>()
    private fun CombatState.lastHit() = log.filterIsInstance<CombatLogEntry.Damage>().last()
}
