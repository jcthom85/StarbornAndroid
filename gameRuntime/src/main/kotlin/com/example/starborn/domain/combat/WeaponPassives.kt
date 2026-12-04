package com.example.starborn.domain.combat

import com.example.starborn.domain.leveling.CrewBuildPrototype

internal object WeaponPassives {
    private const val LIFELINE_FOCUS = "lifeline_focus"
    private const val LIFELINE_GAUGE_GAIN = 0.20f

    fun afterAction(before: CombatState, after: CombatState, action: CombatAction): CombatState {
        if (after.outcome != null || action !is CombatAction.SkillUse || action.skillId != CrewBuildPrototype.PATCH_SKILL) {
            return after
        }
        val actorId = action.actorId
        val actor = after.combatants[actorId]?.takeIf { it.isAlive && actorId == "orion" } ?: return after
        val weapon = actor.combatant.weapon ?: return after
        if (weapon.passiveId != LIFELINE_FOCUS || LIFELINE_FOCUS in actor.talentTriggers) return after
        val targetId = action.targetIds.singleOrNull()?.takeUnless { it == actorId } ?: return after
        val target = before.combatants[targetId] ?: return after
        if (!target.isAlive || target.combatant.side != actor.combatant.side ||
            target.hp.toLong() * 2 >= target.combatant.stats.maxHp) return after
        val currentTarget = after.combatants[targetId]?.takeIf { it.isAlive } ?: return after
        val shieldApplied = after.log.drop(before.log.size).any {
            it is CombatLogEntry.StatusApplied && it.targetId == targetId && it.statusId == "shield"
        }
        if (!shieldApplied || currentTarget.statusEffects.none { it.id == "shield" && it.sourceId == actorId }) {
            return after
        }
        val spent = actor.copy(talentTriggers = actor.talentTriggers + (LIFELINE_FOCUS to 1))
        return after.copy(
            combatants = after.combatants + (actorId to spent),
            log = after.log + CombatLogEntry.PassiveTriggered(
                after.round, actorId, weapon.name, "${target.combatant.name} gains 20% turn gauge",
                TurnGaugeGain(targetId, LIFELINE_GAUGE_GAIN)
            )
        )
    }
}
