package com.example.starborn.domain.playtest

import com.example.starborn.domain.combat.*
import com.example.starborn.feature.combat.viewmodel.CombatController
import com.example.starborn.feature.combat.viewmodel.TargetRequirement

/** Only intervenes after the normal healing priorities. No future turns, hidden grace or rolls inform targeting. */
internal class StasisTrial(val plan: String, private val threats: Set<String>) {
    companion object {
        const val STASIS = "source_art_stasis"
        const val BLAST = "nova_blast_wave"
        val plans = listOf("normal", "first", "save", "stasis", "blast", "save-warning", "warning", "wave-warning")
    }

    private val turns = mutableListOf<Map<String, Any>>()
    private var done = false
    private var cursor = -1
    private var victim = ""
    private val cast = mutableMapOf<String, Any>()

    fun choose(vm: CombatController, state: CombatState, basicTarget: String): Boolean {
        val nova = state.combatants.getValue("nova")
        val skills = vm.skillsForPlayer("nova")
        val anchor = skills.single { it.id == STASIS }
        val wave = skills.single { it.id == BLAST }
        check(vm.targetRequirementFor(anchor) == TargetRequirement.ENEMY)
        check(vm.targetRequirementFor(wave) == TargetRequirement.NONE)
        val enemies = state.combatants.values.filter { it.isAlive && it.combatant.side == CombatSide.ENEMY }
        val warnings = state.authored.preparations.values.filter { it.skillId in threats }
        val ready = vm.canUseSkill("nova", anchor)
        turns += mapOf("at" to state.log.size, "bank" to nova.momentum,
            "reason" to (vm.skillUnavailableReason("nova", anchor) ?: "ready"),
            "warnings" to warnings.map { it.skillId }, "wave" to vm.canUseSkill("nova", wave))
        if (plan == "normal" || done) return false
        val waitForWarning = plan.endsWith("warning")
        if (nova.momentum < 2 || (waitForWarning && warnings.isEmpty())) {
            if (plan == "first") return false
            vm.playerAttack(basicTarget)
            return true
        }
        if (!ready || !vm.canUseSkill("nova", wave)) return false
        done = true
        if (plan == "save" || plan == "save-warning") return false

        // Same decision for both two-pip skills. Focus the first visible damaging windup,
        // otherwise the strongest living opponent, as in the original multi-target policy.
        victim = warnings.firstOrNull()?.actorId ?: enemies.maxBy { it.combatant.stats.strength }.combatant.id
        val target = state.combatants.getValue(victim)
        val single = plan != "blast" && plan != "wave-warning"
        val skill = if (single) anchor else wave
        check(vm.useSkill(skill, if (single) listOf(victim) else null))
        val result = requireNotNull(vm.combatState)
        val entries = result.log.drop(state.log.size)
        val action = entries.filterIsInstance<CombatLogEntry.ActionQueued>().single { it.actorId == "nova" }
            .action as CombatAction.SkillUse
        check(action.skillId == skill.id)
        check(action.targetIds.toSet() == if (single) setOf(victim) else enemies.map { it.combatant.id }.toSet())
        cursor = result.log.size
        val enemy = result.combatants.getValue(victim)
        val hits = entries.filterIsInstance<CombatLogEntry.Damage>().filter { it.sourceId == "nova" }
        cast["pendingAfter"] = victim in result.authored.preparations
        cast["phaseChange"] = result.authored.phases[victim] != state.authored.phases[victim]
        cast["recoveryAfter"] = victim in result.authored.recovery
        cast.putAll(mapOf("at" to state.log.size, "target" to victim, "targets" to action.targetIds,
            "prefix" to state.log.filterIsInstance<CombatLogEntry.ActionQueued>().count {
                state.combatants[it.actorId]?.combatant?.side == CombatSide.PLAYER },
            "element" to hits.firstOrNull { it.targetId == victim }?.element.orEmpty(),
            "enemyCount" to enemies.size, "turn" to turns.size,
            "immune" to hits.any { it.targetId == victim && it.isImmune },
            "bank" to nova.momentum, "after" to result.combatants.getValue("nova").momentum,
            "skill" to skill.id, "warnings" to warnings.map { it.skillId },
            "before" to target.statusEffects.map { it.id }, "grace" to target.ccGraceTurns,
            "resistance" to target.combatant.stats.statusResistance, "boss" to target.combatant.ccRecoveryGrace,
            "recovering" to (victim in state.authored.recovery), "breakBefore" to target.breakTurns,
            "breakAfter" to enemy.breakTurns, "dead" to !enemy.isAlive,
            "damage" to hits.sumOf { it.amount }, "focused" to hits.filter { it.targetId == victim }.sumOf { it.amount },
            "applied" to entries.filterIsInstance<CombatLogEntry.StatusApplied>().filter { it.targetId == victim }.map { it.statusId },
            "skips" to entries.filterIsInstance<CombatLogEntry.TurnSkipped>().map { it.reason }))
        return true
    }

    fun report(state: CombatState): Map<String, Any> {
        if (cursor >= 0) {
            cast["later"] = state.log.drop(cursor).mapNotNull {
                when {
                    it is CombatLogEntry.ActionQueued && it.actorId == victim -> "acted"
                    it is CombatLogEntry.TurnSkipped && it.actorId == victim -> it.reason
                    it is CombatLogEntry.StatusExpired && it.targetId == victim -> "end " + it.statusId
                    it is CombatLogEntry.Damage && it.targetId == victim && it.targetDefeated -> "KO"
                    else -> null
                }
            }.take(10)
        }
        val choices = turns.map { turn ->
            val command = state.log.asSequence().drop(turn.getValue("at") as Int)
                .firstOrNull { (it is CombatLogEntry.ActionQueued && it.actorId == "nova") ||
                    (it is CombatLogEntry.TurnSkipped && it.actorId == "nova") }
            val action = (command as? CombatLogEntry.ActionQueued)?.action
            turn + ("choice" to when (action) {
                is CombatAction.SkillUse -> action.skillId
                is CombatAction.BasicAttack -> "basic"
                else -> "skip"
            })
        }
        val repairs = state.log.filterIsInstance<CombatLogEntry.Heal>().filter { it.targetId == "hk_droid" }
        return mapOf("plan" to plan, "decisions" to choices, "cast" to cast,
            "repairs" to repairs.size, "repairedHp" to repairs.sumOf { it.amount })
    }
}
