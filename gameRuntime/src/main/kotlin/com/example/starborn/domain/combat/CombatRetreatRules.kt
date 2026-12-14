package com.example.starborn.domain.combat

import com.example.starborn.domain.model.Enemy
import java.util.Locale

data class CombatRetreatPolicy(
    val allowed: Boolean,
    val requiresConfirmation: Boolean,
    val label: String,
    val confirmTitle: String,
    val confirmMessage: String,
    val tooltipDescription: String,
    val tooltipDetails: String,
    val unavailableReason: String? = null,
    val isSimulation: Boolean = false,
    val canTriggerFromPauseAnytime: Boolean = false
)

/**
 * Shared deterministic retreat policy for Android and Desktop combat.
 *
 * Player-friendly philosophy:
 * - No random escape-failure RNG.
 * - Tactical withdrawal is allowed on standard, elite, patrol, arena, and boss encounters
 *   with a confirmation step so stray taps or hotkeys never abort a fight by mistake.
 * - Blocked only during combat training and the final point-of-no-return climax (The Silence).
 * - Astra Simulation Deck uses a clean "End Simulation" exit available anytime from Pause
 *   without touching real party vitals, inventory supplies, or meal buffs.
 */
object CombatRetreatRules {
    const val SIMULATION_DECK_ROOM_ID: String = "astra_simulation_deck"
    const val CRUCIBLE_ARENA_ROOM_ID: String = "foundry_crucible_arena"
    const val FINAL_CLIMAX_ENEMY_ID: String = "ascended_god"

    private val BOSS_TIERS: Set<String> = setOf("boss", "miniboss")

    fun evaluate(
        roomId: String?,
        enemyIds: List<String>,
        enemies: List<Enemy>,
        tutorialAllowsRetreat: Boolean
    ): CombatRetreatPolicy {
        if (!tutorialAllowsRetreat) {
            return CombatRetreatPolicy(
                allowed = false,
                requiresConfirmation = false,
                label = "Retreat",
                confirmTitle = "Retreat from Battle?",
                confirmMessage = "",
                tooltipDescription = "Disengage from combat.",
                tooltipDetails = "Unavailable during combat training.",
                unavailableReason = "Retreat is unavailable during combat training."
            )
        }

        if (roomId == SIMULATION_DECK_ROOM_ID) {
            return CombatRetreatPolicy(
                allowed = true,
                requiresConfirmation = true,
                label = "End Simulation",
                confirmTitle = "End Simulation?",
                confirmMessage = "Exit the VR simulation now? Real crew HP, supplies, and meal buffs are unaffected.",
                tooltipDescription = "Exit the Astra VR simulation immediately.",
                tooltipDetails = "Real crew vitals, supplies, and meal buffs remain untouched.",
                isSimulation = true,
                canTriggerFromPauseAnytime = true
            )
        }

        val isFinalClimax = enemyIds.any { it.equals(FINAL_CLIMAX_ENEMY_ID, ignoreCase = true) }
        if (isFinalClimax) {
            return CombatRetreatPolicy(
                allowed = false,
                requiresConfirmation = false,
                label = "Retreat",
                confirmTitle = "Retreat from Battle?",
                confirmMessage = "",
                tooltipDescription = "Disengage from combat.",
                tooltipDetails = "No withdrawal from The Silence.",
                unavailableReason = "There is no turning back from The Silence."
            )
        }

        val isCrucible = roomId == CRUCIBLE_ARENA_ROOM_ID
        val isBossEncounter = enemies.any { enemy ->
            enemy.tier.trim().lowercase(Locale.US) in BOSS_TIERS
        }

        if (isCrucible) {
            return CombatRetreatPolicy(
                allowed = true,
                requiresConfirmation = true,
                label = "Retreat",
                confirmTitle = "Withdraw from the Crucible?",
                confirmMessage = "Step out of the arena now? Current round progress will reset, and spent supplies stay consumed.",
                tooltipDescription = "Withdraw from the Crucible arena on an ally's turn.",
                tooltipDetails = "Guaranteed exit. Current round progress resets and spent supplies stay consumed."
            )
        }

        if (isBossEncounter) {
            return CombatRetreatPolicy(
                allowed = true,
                requiresConfirmation = true,
                label = "Retreat",
                confirmTitle = "Withdraw from Boss Battle?",
                confirmMessage = "Disengage to regroup and adjust gear or supplies? Boss progress will reset, and spent supplies stay consumed.",
                tooltipDescription = "Withdraw from this boss encounter on an ally's turn to regroup.",
                tooltipDetails = "Guaranteed exit. Boss HP resets and spent supplies stay consumed."
            )
        }

        return CombatRetreatPolicy(
            allowed = true,
            requiresConfirmation = true,
            label = "Retreat",
            confirmTitle = "Retreat from Battle?",
            confirmMessage = "Disengage from combat now? Your crew keeps its current HP and spent supplies, and nearby patrols hold back briefly so you can reposition.",
            tooltipDescription = "Disengage from combat on an ally's turn.",
            tooltipDetails = "Guaranteed exit. Nearby patrols hold back briefly so you can reposition."
        )
    }
}
