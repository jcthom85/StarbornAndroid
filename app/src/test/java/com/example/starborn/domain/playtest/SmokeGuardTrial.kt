package com.example.starborn.domain.playtest

import com.example.starborn.domain.combat.*
import com.example.starborn.feature.combat.viewmodel.CombatController

/** A defensive opportunity comes after existing recovery priorities. No prediction of future rolls. */
internal class SmokeGuardTrial(val plan: String, private val attacks: Set<String>) {
    companion object {
        val plans = listOf("normal", "upgrade", "upgrade2")
    }
    private val responses = mutableListOf<Map<String, Any>>()
    private var first: Map<String, Any> = emptyMap()

    fun choose(vm: CombatController, state: CombatState): Boolean {
        if (first.isNotEmpty() && (!plan.endsWith("2") || responses.size >= 2)) return false
        val nova = state.combatants.getValue("nova")
        val warnings = state.authored.preparations.values.filter { "nova" in it.targetIds && it.skillId in attacks }
        val silenced = nova.statusEffects.any { it.id == "silence" }
        val wounded = nova.hp * 4 <= nova.combatant.stats.maxHp * 3
        if (first.isEmpty() && !wounded && !silenced && warnings.isEmpty()) return false
        check(NovaWeaponUpgrades.hasSmokeGuard(nova))
        check(vm.skillsForPlayer("nova").none { it.id == NovaWeaponUpgrades.SMOKE })
        if (first.isEmpty()) first = mapOf(
            "at" to state.log.size, "prefix" to state.log.filterIsInstance<CombatLogEntry.ActionQueued>().size,
            "bank" to nova.momentum, "hp" to nova.hp, "wounded" to wounded, "silenced" to silenced,
            "warnings" to warnings.map { it.skillId }, "evasion" to nova.combatant.stats.evasionBonus,
            "status" to nova.statusEffects.map { it.id })
        if (plan == "normal") return false
        vm.guard()
        val after = requireNotNull(vm.combatState)
        val entries = after.log.drop(state.log.size)
        val action = entries.filterIsInstance<CombatLogEntry.ActionQueued>().single { it.actorId == "nova" }.action
        check(action == CombatAction.Defend("nova"))
        val unit = after.combatants.getValue("nova")
        val evasion = unit.buffs.singleOrNull { it.effect.stat == "evasion" }
        check(evasion?.effect?.value == 15 && evasion.remainingTurns == 2)
        check(unit.momentum == nova.momentum)
        responses += mapOf("at" to state.log.size, "end" to after.log.size, "cast" to false,
            "guard" to (unit.statusEffects.find { it.id == "guard" }?.remainingTurns ?: 0),
            "shield" to (unit.statusEffects.find { it.id == "shield" }?.remainingTurns ?: 0),
            "evade" to (evasion?.remainingTurns ?: 0), "cooldown" to unit.activeCooldowns.getOrDefault(NovaWeaponUpgrades.SMOKE, 0))
        return true
    }

    fun report(state: CombatState) = mapOf("plan" to plan, "first" to first, "responses" to responses,
        "heals" to state.log.filterIsInstance<CombatLogEntry.Heal>()
            .filter { state.combatants[it.targetId]?.combatant?.side == CombatSide.PLAYER }
            .groupBy { it.sourceId }.mapValues { (_, hits) -> hits.sumOf { it.amount } })
}
