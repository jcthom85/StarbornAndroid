package com.example.starborn.domain.combat

import com.example.starborn.domain.leveling.CrewBuildPrototype

/** The two orders trade safety for an attack through the riot shield.
 * Only the Launch Bay duo's shielded preparation enables these rules. */
object WardenLockOn {
    const val VENT = "Vents discharged"
    const val WEDGE = "Shield wedged"
    const val GAP = "Shield gap"
    const val TETHER = "nova_arc_tether"
    const val SHATTER = "zeke_shatter_blow"

    fun isSignal(label: String) = label == VENT || label == WEDGE || label == GAP

    fun active(state: CombatState, id: String): Boolean {
        val lock = state.authored.preparations[id] ?: return false
        if (!lock.shieldLock || lock.skillId != "triple_burst" || lock.sourceId != id ||
            id.substringBefore('#') != "the_iron_warden" || state.outcome != null ||
            id in state.authored.phases || state.authored.wedgedShield == id) return false
        val warden = state.combatants[id] ?: return false
        return warden.isAlive && warden.statusEffects.any { it.id == "shield" } &&
            state.combatants["nova"]?.isAlive == true && state.combatants["zeke"]?.isAlive == true
    }

    fun resolve(before: CombatState, after: CombatState, action: CombatAction): CombatState {
        val wedge = before.authored.wedgedShield
        if (wedge == null && before.authored.preparations.values.none { it.shieldLock }) return after
        val actor = before.combatants[action.actorId] ?: return after
        // Give Nova a chance to spend the gap before the timed shield expires.
        // The burst has already resolved, including any knockout.
        if (action.actorId == wedge && action is CombatAction.SkillUse && action.skillId == "triple_burst" &&
            after.outcome == null && after.combatants["nova"]?.isAlive == true &&
            after.combatants[wedge]?.statusEffects?.any { it.id == "shield" } == true) {
            return after.copy(log = after.log + CombatLogEntry.PassiveTriggered(
                after.round, "nova", GAP, "Next hit bypasses shield",
                turnGaugeGain = TurnGaugeGain("nova", .45f)
            ))
        }
        if (actor.combatant.side != CombatSide.PLAYER) return after
        val hits = after.log.drop(before.log.size).filterIsInstance<CombatLogEntry.Damage>()
            .filter { it.sourceId == action.actorId && it.amount > 0 }
        if (wedge != null && hits.any { it.targetId == wedge }) {
            return after.copy(authored = after.authored.copy(wedgedShield = null))
        }
        if (action !is CombatAction.SkillUse) return after
        val id = action.targetIds.singleOrNull() ?: return after
        if (!active(before, id) || hits.none { it.targetId == id }) return after
        val warden = after.combatants[id]?.takeIf { it.isAlive } ?: return after
        val source = TalentEffects.activeOpeningSourceId(actor, before.combatants.getValue(id))
        val lock = before.authored.preparations.getValue(id)
        return when {
            action.actorId == "nova" && action.skillId == TETHER && source == "zeke" -> {
                // Spend the replacement mark too. The safe route leaves the barrier up.
                val closed = warden.copy(statusEffects = warden.statusEffects.filterNot {
                    it.id == CrewBuildPrototype.OPENING_STATUS
                })
                after.copy(
                    combatants = after.combatants + (id to closed),
                    authored = after.authored.copy(
                        preparations = after.authored.preparations - id,
                        recovery = after.authored.recovery + id
                    ),
                    log = after.log + CombatLogEntry.TurnSkipped(after.round, id, "${lock.label} interrupted") +
                        CombatLogEntry.PassiveTriggered(after.round, action.actorId, VENT, "Burst stopped · Seam closed")
                )
            }
            action.actorId == "zeke" && action.skillId == SHATTER && source == "nova" &&
                warden.breakTurns == 0 && warden.statusEffects.any { it.id == "weak" } -> {
                // Shatter Blow's existing Discord weakens the burst. No extra damage bonus.
                after.copy(
                    authored = after.authored.copy(wedgedShield = id),
                    log = after.log + CombatLogEntry.PassiveTriggered(
                        after.round, action.actorId, WEDGE, "One strike through the shield"
                    )
                )
            }
            else -> after
        }
    }
}
