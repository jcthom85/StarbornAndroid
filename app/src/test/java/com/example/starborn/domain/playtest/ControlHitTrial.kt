package com.example.starborn.domain.playtest

import com.example.starborn.domain.combat.*
import org.mockito.AdditionalAnswers
import org.mockito.kotlin.*

/** Retain the 4n comparison labels and use the unwrapped playable engine for MATCH_ROLLS.
 * Only the archived rules and the skipped-draw experiment need test doubles now. */
internal enum class ControlHitTrial {
    CONTROL, REQUIRE_HIT, MATCH_ROLLS;

    fun wrap(engine: CombatEngine, registry: StatusRegistry): CombatEngine {
        if (this == MATCH_ROLLS) return engine
        val proxy = mock<CombatEngine>(stubOnly = true, defaultAnswer = AdditionalAnswers.delegatesTo(engine))
        doAnswer { call ->
            val state = call.getArgument<CombatState>(0)
            val target = call.getArgument<String>(1)
            val status = call.getArgument<String>(2)
            val source = call.getArgument<String?>(5)
            val effect = registry.definition(status)
            val hard = effect?.id == "silence" || !effect?.skipReason.isNullOrBlank()
            val exclude = hard && missed(state, source, target)
            if (hard) check(exclude == call.getArgument<Boolean>(7)) { "Skill miss disagrees with damage log" }
            if (exclude && this == REQUIRE_HIT) state else {
                engine.applyStatus(state, target, status, call.getArgument(3),
                    call.getArgument(4), source, call.getArgument(6), skillMissed = false)
            }
        }.whenever(proxy).applyStatus(any(), any(), any(), any(), any(), anyOrNull(), anyOrNull(), any())
        return proxy
    }

    private fun missed(state: CombatState, source: String?, target: String): Boolean {
        val at = state.log.indexOfLast { it is CombatLogEntry.ActionQueued }
        if (at < 0) return false
        val action = (state.log[at] as CombatLogEntry.ActionQueued).action as? CombatAction.SkillUse ?: return false
        if (source != null && action.actorId != source) return false
        val caster = state.combatants.getValue(action.actorId)
        val victim = state.combatants.getValue(target)
        if ((caster.combatant.side == CombatSide.ENEMY) == (victim.combatant.side == CombatSide.ENEMY)) return false
        var miss = false
        for (index in at + 1 until state.log.size) {
            val hit = state.log[index] as? CombatLogEntry.Damage ?: continue
            if (hit.sourceId != action.actorId || hit.targetId != target || hit.isReflected) continue
            if (hit.element != "miss") return false
            miss = true
        }
        return miss
    }
}
