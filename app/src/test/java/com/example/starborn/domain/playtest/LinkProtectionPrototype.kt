package com.example.starborn.domain.playtest

import com.example.starborn.domain.combat.*
import org.mockito.AdditionalAnswers
import org.mockito.kotlin.*

/** Test-only interception at the HP commit, after defenses and before KO and outcome checks.
 * Each fight owns its own windows. Nothing is attached to save data or production statuses. */
internal class LinkProtectionPrototype {
    private val pending = mutableMapOf<String, Int>()
    private var cursor = 0
    private val hits = mutableListOf<Map<String, Any>>()

    private fun expire(state: CombatState) {
        for (i in cursor until state.log.size) when (val event = state.log[i]) {
            is CombatLogEntry.ActionQueued -> pending.remove(event.actorId)
            is CombatLogEntry.TurnSkipped -> pending.remove(event.actorId)
            is CombatLogEntry.Damage -> if (event.targetDefeated) pending.remove(event.targetId)
            else -> Unit
        }
        cursor = state.log.size
    }

    fun grant(after: CombatState, partner: String, index: Int) {
        expire(after)
        if (after.outcome != null || partner == "nova" ||
            after.combatants["nova"]?.isAlive != true || after.combatants[partner]?.isAlive != true) return
        pending.putIfAbsent("nova", index)
        pending.putIfAbsent(partner, index)
    }

    fun wrap(engine: CombatEngine): CombatEngine {
        val wrapper = mock<CombatEngine>(stubOnly = true, defaultAnswer = AdditionalAnswers.delegatesTo(engine))
        doAnswer { call ->
            val state = call.getArgument<CombatState>(0)
            val attacker = call.getArgument<String>(1)
            val target = call.getArgument<String>(2)
            val raw = call.getArgument<Int>(3)
            val reflected = call.getArgument<Boolean>(11)
            val unit = state.combatants[target]
            var amount = raw
            if (raw > 0 && !reflected && unit?.isAlive == true &&
                state.combatants[attacker]?.combatant?.side == CombatSide.ENEMY &&
                unit.combatant.side == CombatSide.PLAYER) {
                expire(state)
                pending.remove(target)?.let { index ->
                    amount -= (raw + 2) / 5 // nearest whole point to 20%, once per recipient
                    hits += mapOf("trigger" to index, "at" to state.log.size, "target" to target,
                        "hp" to unit.hp, "raw" to raw, "amount" to amount)
                }
            }
            // Preserve the original Stability input even when the engine would derive it from HP.
            engine.applyDamage(state, attacker, target, amount, call.getArgument(4), call.getArgument(5),
                call.getArgument(6), call.getArgument(7), call.getArgument<Int?>(8) ?: raw,
                call.getArgument(9), call.getArgument(10), reflected, call.getArgument(12), call.getArgument(13))
        }.whenever(wrapper).applyDamage(any(), any(), any(), any(), anyOrNull(), any(), any(), any(),
            anyOrNull(), any(), any(), any(), any(), any())
        return wrapper
    }

    fun results() = hits.toList()
}
