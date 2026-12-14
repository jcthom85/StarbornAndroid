package com.example.starborn.feature.combat.presentation

import com.example.starborn.domain.combat.CombatSide
import com.example.starborn.domain.combat.CombatantState
import com.example.starborn.domain.combat.CombatState
import com.example.starborn.domain.combat.EnemyPreparation
import com.example.starborn.domain.combat.TalentEffects
import com.example.starborn.domain.leveling.CrewBuildPrototype

data class IncomingThreatUi(
    val sourceId: String,
    val sourceName: String,
    val actionLabel: String,
    val targetSummary: String?,
    val extraThreatCount: Int = 0
) {
    fun compactLine(): String = buildString {
        append(sourceName)
        if (targetSummary.isNullOrBlank() && actionLabel.isNotBlank()) {
            append(" · ")
            append(actionLabel)
        }
        if (!targetSummary.isNullOrBlank()) {
            append(" → ")
            append(targetSummary)
        }
        if (extraThreatCount > 0) {
            append(" (+$extraThreatCount)")
        }
    }
}

fun resolveIncomingThreat(state: CombatState?): IncomingThreatUi? {
    if (state == null) return null
    val active = state.authored.preparations.values.filter { prep ->
        val actorAlive = state.combatants[prep.actorId]?.isAlive == true
        val sourceAlive = state.combatants[prep.sourceId]?.isAlive == true
        actorAlive && sourceAlive
    }
    if (active.isEmpty()) return null
    val primary: EnemyPreparation = active.first()
    val sourceName = state.combatants[primary.sourceId]?.combatant?.name
        ?: state.combatants[primary.actorId]?.combatant?.name
        ?: primary.sourceId
    val livingTargets = primary.targetIds.mapNotNull { tid ->
        state.combatants[tid]?.takeIf { it.isAlive }?.combatant?.name
    }.distinct()
    val targetSummary = when {
        livingTargets.isEmpty() -> null
        livingTargets.size == 1 -> livingTargets.single()
        livingTargets.size >= state.combatants.values.count { it.combatant.side == CombatSide.PLAYER && it.isAlive } -> "Party"
        else -> livingTargets.joinToString(", ")
    }
    return IncomingThreatUi(
        sourceId = primary.sourceId,
        sourceName = sourceName,
        actionLabel = primary.label.ifBlank { primary.skillId },
        targetSummary = targetSummary,
        extraThreatCount = (active.size - 1).coerceAtLeast(0)
    )
}

/**
 * R02: Returns a plain-language target cue when [actorId] is an eligible ally who can cash in
 * a crew_opening mark on [targetId], using the exact same eligibility rule as [TalentEffects].
 */
fun openingCueForTarget(state: CombatState?, actorId: String?, targetId: String?): String? {
    if (state == null || actorId.isNullOrBlank() || targetId.isNullOrBlank()) return null
    val actor = state.combatants[actorId]?.takeIf { it.isAlive } ?: return null
    val target = state.combatants[targetId]?.takeIf { it.isAlive } ?: return null
    val sourceId = TalentEffects.activeOpeningSourceId(actor, target) ?: return null
    val sourceName = state.combatants[sourceId]?.combatant?.name ?: return null
    return "${sourceName}’s opening"
}

fun openingEligibleAllies(state: CombatState, target: CombatantState): List<CombatantState> {
    if (!target.isAlive || target.combatant.side != CombatSide.ENEMY) return emptyList()
    if (target.statusEffects.none { it.id == CrewBuildPrototype.OPENING_STATUS }) return emptyList()
    return state.combatants.values.filter { ally ->
        ally.isAlive && TalentEffects.activeOpeningSourceId(ally, target) != null
    }
}

/** R02: Plain-language Inspect summary for an active crew_opening mark on [targetId]. */
fun inspectOpeningSummary(state: CombatState?, targetId: String?): String? {
    if (state == null || targetId.isNullOrBlank()) return null
    val target = state.combatants[targetId]?.takeIf { it.isAlive } ?: return null
    val mark = target.statusEffects.firstOrNull {
        it.id == CrewBuildPrototype.OPENING_STATUS
    } ?: return null
    val sourceName = mark.sourceId?.let { state.combatants[it]?.combatant?.name } ?: "An ally"
    val turns = if (mark.remainingTurns == 1) "1 turn" else "${mark.remainingTurns} turns"
    val names = openingEligibleAllies(state, target).joinToString { it.combatant.name }
    val followUp = if (names.isEmpty()) "No ally can follow up right now."
        else "$names can follow up. The next damaging attack from one of them gets bonus HP and Stability damage, plus +1 Momentum."
    return "$sourceName made an opening ($turns). $followUp"
}
