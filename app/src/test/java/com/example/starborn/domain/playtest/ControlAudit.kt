package com.example.starborn.domain.playtest

import com.example.starborn.domain.combat.*
import com.example.starborn.feature.combat.presentation.skillTacticalHint
import com.example.starborn.feature.combat.viewmodel.CombatController

/** Read-only observation. Sample at the existing command boundary and resolve before the next tick. */
internal class ControlAudit(private val registry: StatusRegistry) {
    private val rows = mutableListOf<Map<String, Any>>()
    private var pending: Pair<CombatState, String>? = null

    private fun control(id: String): String? = registry.definition(id)?.takeIf {
        !it.skipReason.isNullOrBlank() || it.id == "silence"
    }?.id

    fun begin(state: CombatState, actor: String) {
        check(pending == null)
        pending = state to actor
    }

    fun resolve(vm: CombatController) {
        val (before, actor) = pending ?: return
        pending = null
        val after = requireNotNull(vm.combatState)
        val entries = after.log.drop(before.log.size)
        val action = entries.filterIsInstance<CombatLogEntry.ActionQueued>().firstOrNull { it.actorId == actor }
            ?.action as? CombatAction.SkillUse ?: return
        val skill = vm.skillsForPlayer(actor).single { it.id == action.skillId }
        val requested = skill.statusApplications.orEmpty().mapNotNull(::control).distinct()
        if (requested.isEmpty()) return
        for (id in action.targetIds) {
            val target = before.combatants.getValue(id)
            if (target.combatant.side != CombatSide.ENEMY) continue
            val end = after.combatants.getValue(id)
            val hit = entries.filterIsInstance<CombatLogEntry.Damage>().firstOrNull {
                it.sourceId == actor && it.targetId == id && !it.isReflected
            }
            val applied = entries.filterIsInstance<CombatLogEntry.StatusApplied>()
                .filter { it.targetId == id }.mapNotNull { control(it.statusId) }
            val current = target.statusEffects.map { it.id }
            rows += mapOf("at" to before.log.size, "end" to after.log.size, "actor" to actor,
                "skill" to action.skillId, "target" to id, "requested" to requested,
                "applied" to applied, "before" to current, "grace" to target.ccGraceTurns,
                "broken" to target.breakTurns, "recovering" to (id in before.authored.recovery),
                "pending" to (id in before.authored.preparations), "dead" to !end.isAlive,
                "recoveringAfter" to (id in after.authored.recovery),
                "protection" to vm.controlProtectionHint(skill, before, id).orEmpty(),
                "drawerProtection" to vm.controlProtectionHint(skill, before).orEmpty(),
                "hint" to skillTacticalHint(before, actor, action.skillId, id).orEmpty(),
                "spent" to (hit?.momentumSpent ?: 0), "damage" to (hit?.amount ?: 0),
                "element" to hit?.element.orEmpty(), "immune" to (hit?.isImmune == true),
                "cooldown" to (after.combatants.getValue(actor).activeCooldowns[action.skillId] ?: 0))
        }
    }

    fun results(vm: CombatController): List<Map<String, Any>> {
        resolve(vm)
        val log = requireNotNull(vm.combatState).log
        return rows.map { row ->
            val victim = row["target"]
            // A phase message and the interrupt announcement do not represent spent turns.
            // Keep the observed order through expiry or KO. Never infer an extra lost turn.
            val events = log.asSequence().drop(row.getValue("end") as Int).mapNotNull { e ->
                when {
                    e is CombatLogEntry.Damage && e.targetId == victim && e.targetDefeated -> "KO"
                    e is CombatLogEntry.TurnSkipped && e.actorId == victim -> e.reason
                    e is CombatLogEntry.ActionQueued && e.actorId == victim -> "action"
                    e is CombatLogEntry.StatusExpired && e.targetId == victim && control(e.statusId) != null ->
                        "expired " + e.statusId
                    e is CombatLogEntry.StatusApplied && e.targetId == victim && control(e.statusId) != null ->
                        "applied " + e.statusId
                    else -> null
                }
            }.take(8).toList()
            // On the optional Droid, distinguish an immediate repair from one much later.
            // Record real actions after the cast, independent of how many skips intervene.
            val observed = row + ("events" to events)
            if (victim != "hk_droid") return@map observed
            val replies = log.drop(row.getValue("end") as Int)
                .filterIsInstance<CombatLogEntry.ActionQueued>().filter { it.actorId == victim }
                .map { (it.action as? CombatAction.SkillUse)?.skillId ?: "other" }
            observed + ("replies" to replies)
        }
    }
}
