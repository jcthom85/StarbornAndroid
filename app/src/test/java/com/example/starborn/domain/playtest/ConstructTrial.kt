package com.example.starborn.domain.playtest

import com.example.starborn.domain.combat.*
import com.example.starborn.feature.combat.viewmodel.CombatController

/** Replace at most one Nova command. Observe the first live damaging warning, never the future turn order. */
internal class ConstructTrial(private val plan: String, private val attacks: Set<String>) {
    private val record = linkedMapOf<String, Any>("plan" to plan)
    private var pending = emptyList<EnemyPreparation>()
    private var cursor = -1
    private var recipients = emptySet<String>()

    fun tryCast(vm: CombatController, state: CombatState, actor: String): Boolean {
        if (actor != "nova" || cursor >= 0) return false
        val warnings = state.authored.preparations.values.filter { it.skillId in attacks }
        if (warnings.isEmpty()) return false
        val skill = vm.skillsForPlayer(actor).single { it.id == "source_art_construct" }
        val nova = state.combatants.getValue(actor)
        record.putIfAbsent("firstBank", nova.momentum)
        if (plan == "normal" || plan == "save" || !vm.canUseSkill(actor, skill)) return false
        if (plan != "first" && nova.momentum == 0) return false
        check(vm.useSkill(skill))
        pending = warnings
        val after = requireNotNull(vm.combatState)
        cursor = after.log.size
        val party = state.combatants.filterValues { it.isAlive && it.combatant.side == CombatSide.PLAYER }
        recipients = party.keys
        val applied = after.log.drop(state.log.size).filterIsInstance<CombatLogEntry.StatusApplied>()
            .filter { it.statusId == "guard" }.map { it.targetId }
        check(applied.sorted() == party.keys.sorted())
        record["bank"] = nova.momentum
        record["spent"] = nova.momentum - after.combatants.getValue(actor).momentum
        record["warnings"] = warnings.map { it.skillId }
        record["hp"] = party.mapValues { (id, unit) -> after.combatants.getValue(id).hp - unit.hp }
        record["stability"] = party.mapValues { (id, unit) -> after.combatants.getValue(id).stability - unit.stability }
        record["missing"] = party.mapValues { (_, unit) -> unit.combatant.stats.stability - unit.stability }
        record["alreadyGuarded"] = party.filterValues { unit -> unit.statusEffects.any { it.id == "guard" } }.keys
        return true
    }

    fun results(end: CombatState): Map<String, Any> {
        if (cursor < 0) return record
        // Only attribute the original warning, never a later repeat of the same enemy skill.
        val waiting = pending.associateBy { it.actorId }.toMutableMap()
        val active = recipients.toMutableSet()
        val hits = mutableListOf<Map<String, Any>>()
        var warnedActor: String? = null
        for (entry in end.log.drop(cursor)) when (entry) {
            is CombatLogEntry.ActionQueued -> {
                val warning = waiting.remove(entry.actorId)
                warnedActor = warning?.takeIf { (entry.action as? CombatAction.SkillUse)?.skillId == it.skillId }?.actorId
            }
            is CombatLogEntry.TurnSkipped -> waiting.remove(entry.actorId)
            is CombatLogEntry.StatusExpired -> if (entry.statusId == "guard") active.remove(entry.targetId)
            is CombatLogEntry.StatusApplied -> if (entry.statusId == "guard") active.remove(entry.targetId)
            is CombatLogEntry.Damage -> if (entry.targetId in recipients && !entry.isReflected &&
                end.combatants[entry.sourceId]?.combatant?.side == CombatSide.ENEMY &&
                (entry.amount > 0 || entry.guardDamagePrevented > 0)) {
                val warned = warnedActor == entry.sourceId
                if (warned || entry.targetId in active) {
                    hits += mapOf("target" to entry.targetId, "source" to entry.sourceId, "warned" to warned,
                        "damage" to entry.amount, "prevented" to if (entry.targetId in active) entry.guardDamagePrevented else 0)
                }
            }
            else -> Unit
        }
        record["hits"] = hits
        return record
    }
}
