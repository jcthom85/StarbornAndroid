package com.example.starborn.feature.combat.presentation

import com.example.starborn.domain.session.GameSessionState

const val DEFEAT_TUTORIAL_MILESTONE = "ms_tutorial_encounter_defeat"

fun GameSessionState.silenceRetryCheckpoint(enemyIds: List<String>): GameSessionState? =
    battleCheckpoint?.takeIf { "ascended_god" in enemyIds }

data class CombatDefeatPresentation(val recovery: String, val continueLabel: String, val tip: String?)

fun combatDefeatPresentation(
    session: GameSessionState,
    enemyIds: List<String>,
    demoMode: Boolean,
    tutorialsEnabled: Boolean = true
): CombatDefeatPresentation {
    val returnsToCheckpoint = !demoMode && session.silenceRetryCheckpoint(enemyIds) != null
    val recovery = when {
        demoMode -> "The expedition ends here."
        returnsToCheckpoint -> "Health and supplies return to where they were before the fight. Challenge the Silence again when you’re ready."
        session.roomId == "astra_simulation_deck" -> "The simulation is over. Return to the deck to regroup."
        else -> "The crew falls back to regroup and recover partial health. No progress is lost."
    }
    val showTip = tutorialsEnabled && !demoMode && session.roomId != "astra_simulation_deck" &&
        DEFEAT_TUTORIAL_MILESTONE !in session.completedMilestones
    return CombatDefeatPresentation(
        recovery = recovery,
        continueLabel = if (returnsToCheckpoint) "Return to checkpoint" else "Regroup",
        tip = if (showTip) "Before trying again, check your gear and supplies. Guard, Snacks, and elemental weaknesses can turn a fight." else null
    )
}
