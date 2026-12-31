package com.example.starborn.domain.playtest

import com.example.starborn.domain.combat.*

/** Read-only chronology for the Link comparison. Index into the original log so a grant can
 * start after the consuming action, including its own end-of-turn effects. */
internal class LinkProtectionTrace {
    private val turns = mutableListOf<Map<String, Any>>()

    private var last: CombatState? = null
    private val defenses = mutableMapOf<Int, Map<String, Any>>()

    // Some party shields are installed without a StatusApplied log entry. Sample live state
    // immediately before the enemy action, including the source of the current shield.
    fun sample(state: CombatState) {
        val prior = last
        last = state
        if (prior == null || prior.log.size == state.log.size) return
        for (i in prior.log.size until state.log.size) {
            val hit = state.log[i] as? CombatLogEntry.Damage ?: continue
            val unit = prior.combatants[hit.targetId] ?: continue
            if (unit.combatant.side != CombatSide.PLAYER || hit.isReflected ||
                prior.combatants[hit.sourceId]?.combatant?.side != CombatSide.ENEMY || hit.amount <= 0) continue
            val active = unit.statusEffects
            defenses[i] = mapOf("shield" to (active.find { it.id == "shield" }?.sourceId ?: ""),
                "guarded" to active.any { it.id == "guard" }, "braced" to active.any { it.id == "braced" })
        }
    }

    fun decision(before: CombatState, after: CombatState, actor: String) {
        sample(after)
        val crew = before.combatants.filterValues { it.combatant.side == CombatSide.PLAYER }
        val index = before.log.size
        val entry = after.log.subList(index, after.log.size).filterIsInstance<CombatLogEntry.ActionQueued>()
            .single { it.actorId == actor }
        turns += mapOf(
            "start" to index, "end" to after.log.size,
            "itemTarget" to ((entry.action as? CombatAction.ItemUse)?.targetId ?: ""),
            "hp" to crew.mapValues { it.value.hp }
        )
    }

    fun results(end: CombatState, crew: List<String>): Map<String, Any> {
        val enemies = end.combatants.filterValues { it.combatant.side == CombatSide.ENEMY }.keys
        val events = mutableListOf<Map<String, Any>>()
        var skill = ""
        end.log.forEachIndexed { i, e ->
            fun record(kind: String, id: String, vararg data: Pair<String, Any>) {
                if (id in crew) events += mapOf("at" to i, "kind" to kind, "target" to id, *data)
            }
            when (e) {
                is CombatLogEntry.ActionQueued -> {
                    skill = (e.action as? CombatAction.SkillUse)?.skillId.orEmpty()
                    record("turn", e.actorId)
                }
                is CombatLogEntry.TurnSkipped -> record("skip", e.actorId, "reason" to e.reason)
                is CombatLogEntry.Damage -> if (e.amount > 0 || e.guardDamagePrevented > 0)
                    record("damage", e.targetId, "source" to e.sourceId, "amount" to e.amount,
                        "direct" to (e.sourceId in enemies && !e.isReflected), "skill" to skill,
                        "guard" to e.guardDamagePrevented, "brace" to e.braceDamagePrevented,
                        "defenses" to defenses[i].orEmpty())
                is CombatLogEntry.Heal -> record("heal", e.targetId, "amount" to e.amount, "source" to e.sourceId)
                else -> Unit
            }
        }
        return mapOf("turns" to turns, "events" to events,
            "maxHp" to crew.associateWith { end.combatants.getValue(it).combatant.stats.maxHp })
    }
}
