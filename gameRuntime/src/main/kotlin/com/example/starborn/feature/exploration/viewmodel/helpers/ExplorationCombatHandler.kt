package com.example.starborn.feature.exploration.viewmodel.helpers

import com.example.starborn.domain.event.EventManager
import com.example.starborn.domain.event.EventPayload
import com.example.starborn.domain.inventory.InventoryService
import com.example.starborn.domain.session.GameSessionStore
import com.example.starborn.navigation.CombatResultPayload
import com.example.starborn.feature.exploration.viewmodel.ExplorationEvent
import com.example.starborn.domain.movement.EnemyMovementManager
import com.example.starborn.feature.combat.presentation.DEFEAT_TUTORIAL_MILESTONE

class ExplorationCombatHandler(
    private val inventoryService: InventoryService,
    private val sessionStore: GameSessionStore,
    private val eventManager: EventManager,
    private val postStatus: (String) -> Unit,
    private val emitEvent: (ExplorationEvent) -> Unit,
    private val normalizeLootItemId: (String) -> String
) {
    fun processVictory(
        result: CombatResultPayload,
        enemyMovementManager: EnemyMovementManager?,
        onVictoryProcessed: () -> Unit
    ): String {
        result.sourcePartyId?.let { partyId ->
            enemyMovementManager?.markDefeated(partyId)
        }
        val enemyIds = result.enemyIds
        val rewardParts = mutableListOf<String>()
        if (result.rewardXp > 0) rewardParts += "${result.rewardXp} XP"
        if (result.rewardAp > 0) rewardParts += "${result.rewardAp} AP"
        if (result.rewardCredits > 0) rewardParts += "${result.rewardCredits} credits"
        // CombatViewModel has already granted and persisted these drops.
        // The navigation payload describes the reward for presentation only.
        result.rewardItems.forEach { (itemId, quantity) ->
            val qty = quantity.coerceAtLeast(0)
            if (qty <= 0) return@forEach
            val canonicalId = normalizeLootItemId(itemId)
            val name = inventoryService.itemDisplayName(canonicalId)
            rewardParts += "$qty x $name"
            emitEvent(ExplorationEvent.ItemGranted(name, qty))
        }
        if (result.roomId != "astra_simulation_deck") {
            eventManager.handleTrigger(
                type = "encounter_victory",
                payload = EventPayload.EncounterOutcome(
                    enemyIds = enemyIds,
                    outcome = EventPayload.EncounterOutcome.Outcome.VICTORY,
                    roomId = result.roomId
                )
            )
        }
        onVictoryProcessed()
        val expiredMeal = sessionStore.consumeExpiredMealNotice()
        val mealSuffix = expiredMeal?.let { " ($it Well-Fed bonus wore off.)" }.orEmpty()
        val outcomeMessage = if (rewardParts.isNotEmpty()) {
            "Victory reward: ${rewardParts.joinToString(", ")}$mealSuffix"
        } else {
            "Encounter cleared.$mealSuffix"
        }
        postStatus(outcomeMessage)
        emitEvent(
            ExplorationEvent.CombatOutcome(
                outcome = CombatResultPayload.Outcome.VICTORY,
                enemyIds = enemyIds,
                message = outcomeMessage
            )
        )
        return outcomeMessage
    }

    fun processDefeat(enemyIds: List<String>, shownInCombat: Boolean, onDefeatProcessed: () -> Unit) {
        if (sessionStore.state.value.roomId != "astra_simulation_deck") {
            // The combat result already presented the first-loss tip, so the event can skip its cinematic.
            if (shownInCombat) sessionStore.setMilestone(DEFEAT_TUTORIAL_MILESTONE)
            eventManager.handleTrigger(
                type = "encounter_defeat",
                payload = EventPayload.EncounterOutcome(
                    enemyIds = enemyIds,
                    outcome = EventPayload.EncounterOutcome.Outcome.DEFEAT,
                    roomId = sessionStore.state.value.roomId
                )
            )
        }
        val message = "The party collapses in defeat. Regrouped and stabilized."
        if (!shownInCombat) postStatus(message)
        onDefeatProcessed()
        if (!shownInCombat) emitEvent(
            ExplorationEvent.CombatOutcome(
                outcome = CombatResultPayload.Outcome.DEFEAT,
                enemyIds = enemyIds,
                message = message
            )
        )
    }

    fun processRetreat(enemyIds: List<String>, onRetreatProcessed: () -> Unit) {
        val isSimulation = sessionStore.state.value.roomId == "astra_simulation_deck"
        if (!isSimulation) {
            eventManager.handleTrigger(
                type = "encounter_retreat",
                payload = EventPayload.EncounterOutcome(
                    enemyIds = enemyIds,
                    outcome = EventPayload.EncounterOutcome.Outcome.RETREAT,
                    roomId = sessionStore.state.value.roomId
                )
            )
        }
        val expiredMeal = if (isSimulation) null else sessionStore.consumeExpiredMealNotice()
        val mealSuffix = expiredMeal?.let { " ($it Well-Fed bonus wore off.)" }.orEmpty()
        val message = if (isSimulation) {
            "Simulation ended."
        } else {
            "Retreated from combat.$mealSuffix"
        }
        postStatus(message)
        onRetreatProcessed()
        emitEvent(
            ExplorationEvent.CombatOutcome(
                outcome = CombatResultPayload.Outcome.RETREAT,
                enemyIds = enemyIds,
                message = message
            )
        )
    }
}
