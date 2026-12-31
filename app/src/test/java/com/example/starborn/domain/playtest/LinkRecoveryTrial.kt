package com.example.starborn.domain.playtest

import com.example.starborn.domain.combat.*

/** Observe the existing Link and hypothetical capped restoration without changing either combatant. */
internal class LinkRecoveryTrial {
    val protection = if (System.getenv("CREW_BALANCE_LINK_PROTECTION") == "1") LinkProtectionTrace() else null
    private val triggers = mutableListOf<Map<String, Any>>()

    fun observe(before: CombatState, after: CombatState, actorId: String, index: Int) {
        protection?.decision(before, after, actorId)
        if (actorId == "nova") return
        val actor = before.combatants.getValue(actorId)
        // A skill can replace a mark during resolution. Read ownership from the pre-hit target,
        // but require a real follow-up event. Count a spread consuming several marks only once.
        val targets = after.log.drop(before.log.size).filterIsInstance<CombatLogEntry.PassiveTriggered>()
            .filter { it.actorId == actorId }.mapNotNull { it.openingFollowUpTargetId }
            .filter { TalentEffects.activeOpeningSourceId(actor, before.combatants.getValue(it)) == "nova" }
        if (targets.isEmpty()) return
        check(targets.distinct().size == targets.size)
        val granted = after.log.drop(before.log.size).filterIsInstance<CombatLogEntry.PassiveTriggered>().count { it.linkGranted }
        val live = after.outcome == null && after.combatants.getValue("nova").isAlive && after.combatants.getValue(actorId).isAlive
        check(granted == if (live) 1 else 0)
        if (live) check(after.combatants.getValue("nova").linkProtected && after.combatants.getValue(actorId).linkProtected)
        fun snapshot(state: CombatState) = listOf("nova", actorId).associateWith { id ->
            val unit = state.combatants.getValue(id)
            mapOf("alive" to unit.isAlive, "missing" to (unit.combatant.stats.stability - unit.stability),
                "broken" to (unit.breakTurns > 0), "missingHp" to (unit.combatant.stats.maxHp - unit.hp))
        }
        triggers += mapOf("index" to index, "actor" to actorId, "targets" to targets,
            "before" to snapshot(before), "after" to snapshot(after), "terminal" to (after.outcome != null))
    }

    companion object {
        fun reductions(end: CombatState) = end.log.mapIndexedNotNull { at, entry ->
            val hit = entry as? CombatLogEntry.Damage ?: return@mapIndexedNotNull null
            if (hit.linkDamagePrevented == 0) return@mapIndexedNotNull null
            mapOf("at" to at, "target" to hit.targetId, "amount" to hit.amount,
                "raw" to hit.amount + hit.linkDamagePrevented)
        }
    }

    fun results(end: CombatState, crew: List<String>): Map<String, Any> {
        val heals = end.log.filterIsInstance<CombatLogEntry.Heal>().filter { it.targetId in crew }
        return mapOf("skipLink" to true, "triggers" to triggers,
            "healsBySource" to heals.groupBy { it.sourceId }.mapValues { (_, events) -> events.sumOf { it.amount } })
    }
}
