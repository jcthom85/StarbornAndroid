package com.example.starborn.domain.playtest

import com.example.starborn.domain.combat.*
import com.example.starborn.feature.combat.viewmodel.CombatController

/** Snapshot before submission. Observe after lunge resolution so spread and multi-hit actions count once. */
internal class CrewDecision(private val vm: CombatController, private val before: CombatState, private val id: String, private val ms: Long) {
    private val known = vm.weaknessKnowledge.value.knownEnemyWeaknesses
    private val skills = vm.skillsForPlayer(id)
    private val reasons = skills.associate { it.id to vm.skillUnavailableReason(id, it) }

    fun resolve(after: CombatState): Map<String, Any>? {
        val entries = after.log.drop(before.log.size)
        val action = entries.filterIsInstance<CombatLogEntry.ActionQueued>().singleOrNull { it.actorId == id }?.action
            ?: return null // Forced skips have no queued command.
        val actor = before.combatants.getValue(id)
        val result = after.combatants.getValue(id)
        val skillId = (action as? CombatAction.SkillUse)?.skillId
        val damage = entries.filterIsInstance<CombatLogEntry.Damage>().filter { it.sourceId == id }
        val healing = entries.filterIsInstance<CombatLogEntry.Heal>().filter { it.sourceId == id }
        val combos = entries.filterIsInstance<CombatLogEntry.PassiveTriggered>()
            .filter { it.actorId == id }.mapNotNull { it.openingFollowUpTargetId }
        val completed = action is CombatAction.BasicAttack && result.weaponCharge == null
        val payment = skills.singleOrNull { it.id == skillId }?.let { SkillEconomy.resolve(it, actor.momentum) }
        val spent = payment?.spent ?: 0
        val basic = if (completed) SkillEconomy.basicGain(actor) else 0
        val combo = if (completed && combos.isNotEmpty()) 1 else 0
        val headroom = SkillEconomy.CAP - actor.momentum + spent
        val enemies = before.combatants.values.filter { it.combatant.side == CombatSide.ENEMY && it.isAlive }
        return linkedMapOf(
            "actor" to id, "ms" to ms,
            "kind" to when (action) {
                is CombatAction.BasicAttack -> "basic"
                is CombatAction.Defend -> "guard"
                is CombatAction.SkillUse -> "skill"
                is CombatAction.ItemUse, is CombatAction.SnackUse -> "item"
                is CombatAction.Flee -> "flee"
            },
            "skill" to skillId.orEmpty(),
            "targets" to when (action) {
                is CombatAction.BasicAttack -> listOf(action.targetId)
                is CombatAction.SkillUse -> action.targetIds
                else -> emptyList()
            },
            "available" to reasons.filterValues { it == null }.keys,
            "blocked" to reasons.filterValues { it != null },
            "preparing" to before.authored.preparations.values.map { it.sourceId },
            "openings" to enemies.filter { TalentEffects.activeOpeningSourceId(actor, it) != null }.map { it.combatant.id },
            "followUps" to combos,
            "before" to actor.momentum, "after" to result.momentum,
            "loggedSpend" to maxOf(damage.maxOfOrNull { it.momentumSpent } ?: 0, healing.maxOfOrNull { it.momentumSpent } ?: 0),
            "spent" to spent, "basic" to minOf(basic, headroom),
            "combo" to minOf(combo, (headroom - basic).coerceAtLeast(0)),
            "overflow" to (basic + combo - headroom).coerceAtLeast(0),
            "charge" to when {
                actor.weaponCharge == null && result.weaponCharge != null -> "start"
                actor.weaponCharge != null && completed -> "release"
                actor.weaponCharge != null && result.weaponCharge == null -> "cancel"
                else -> ""
            },
            "misses" to damage.count { it.element == "miss" },
            "damagedTargets" to damage.filter { it.amount > 0 }.map { it.targetId }.distinct(),
            "interruptions" to entries.filterIsInstance<CombatLogEntry.TurnSkipped>().count { it.reason.endsWith(" interrupted") },
            "damage" to damage.sumOf { it.amount }, "healing" to healing.sumOf { it.amount },
            "enemyStabilityLost" to enemies.sumOf { enemy ->
                val remaining = after.combatants[enemy.combatant.id]?.stability ?: enemy.stability
                (enemy.stability - remaining).coerceAtLeast(0)
            }
        ).apply {
            val scanned = entries.filterIsInstance<CombatLogEntry.PassiveTriggered>().flatMap { it.scanResults.entries }
            if (scanned.isNotEmpty()) {
                put("scans", scanned.associate { (target, elements) ->
                    val type = requireNotNull(vm.enemyTypeId(target))
                    check(vm.weaknessKnowledge.value.knownEnemyWeaknesses[type].orEmpty().containsAll(elements))
                    val direct = damage.filter { vm.enemyTypeId(it.targetId) == type && (it.isWeakness || it.isVantage) }
                        .map { it.element ?: "physical" }
                    target to mapOf("elements" to elements, "extra" to (elements - known[type].orEmpty() - direct),
                        "alive" to after.combatants.getValue(target).isAlive,
                        "discord" to entries.filterIsInstance<CombatLogEntry.StatusApplied>().any {
                            it.targetId == target && it.statusId == "weak"
                        })
                })
            }
            val live = enemies.filter { it.scannedByLens && it.isAlive }
            if (live.isNotEmpty()) {
                put("liveScans", live.map { it.combatant.id })
                put("weakHits", damage.filter { it.amount > 0 && (it.isWeakness || it.isVantage) }
                    .groupBy({ it.targetId }, { it.element ?: "physical" }))
            }
        }
    }
}
