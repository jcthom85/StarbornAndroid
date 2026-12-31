package com.example.starborn.domain.playtest

import com.example.starborn.domain.combat.*
import com.example.starborn.feature.combat.viewmodel.CombatController

/** Phase 5a. Change only Nova's offensive choice at zero. Observe all four heroes. */
internal class AllyOpeningTrial(private val takeOpening: Boolean) {
    private val commands = mutableListOf<Map<String, Any>>()
    private var pending: CrewDecision? = null
    private var opportunity: Map<String, Any> = emptyMap()
    val fights = mutableListOf<List<Map<String, Any>>>()

    fun begin(vm: CombatController, state: CombatState, actor: String) {
        check(pending == null)
        pending = CrewDecision(vm, state, actor, 0)
        opportunity = emptyMap()
    }

    // Called only after healing, support, Guard and the normal target choice.
    fun replaceAttack(state: CombatState, actor: String, target: String, skill: String): Boolean {
        if (actor != "nova") return false
        val unit = state.combatants.getValue(actor)
        if (unit.momentum != 0 || state.authored.preparations.isNotEmpty()) return false
        val source = TalentEffects.activeOpeningSourceId(unit, state.combatants.getValue(target)) ?: return false
        if (state.combatants[source]?.combatant?.side != CombatSide.PLAYER) return false
        opportunity = mapOf("source" to source, "target" to target, "ordinary" to skill)
        return takeOpening
    }

    fun resolve(state: CombatState) {
        val decision = pending ?: return
        pending = null
        val row = decision.resolve(state) ?: return // Forced skip, checked against the final queue below.
        if (opportunity.isNotEmpty()) {
            check(row["before"] == 0 && row["preparing"] == emptyList<String>())
            if (takeOpening) check(row["kind"] == "basic" && row["targets"] == listOf(opportunity["target"]))
            else check(row["skill"] == opportunity["ordinary"])
        }
        commands += row.filterKeys { it in fields } + opportunity
    }

    fun finish(state: CombatState) {
        resolve(state)
        val actors = state.log.filterIsInstance<CombatLogEntry.ActionQueued>()
            .filter { state.combatants[it.actorId]?.combatant?.side == CombatSide.PLAYER }
            .map { it.actorId }
        check(actors == commands.map { it["actor"] }) { "Unobserved command $actors vs ${commands.map { it["actor"] }}" }
        fights.add(commands.toList())
        commands.clear()
    }

    private companion object {
        val fields = setOf("actor", "kind", "skill", "targets", "before", "after", "spent", "loggedSpend",
            "combo", "followUps", "openings", "misses", "damage", "preparing", "interruptions", "available")
    }
}
