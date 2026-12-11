package com.example.starborn.feature.combat.presentation

import com.example.starborn.domain.combat.CombatSide
import com.example.starborn.domain.combat.CombatState
import com.example.starborn.domain.combat.EnemyPreparation

data class IncomingThreatUi(
    val sourceId: String,
    val sourceName: String,
    val actionLabel: String,
    val targetSummary: String?,
    val extraThreatCount: Int = 0
) {
    fun compactLine(): String = buildString {
        append(sourceName)
        append(" · ")
        append(actionLabel)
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
