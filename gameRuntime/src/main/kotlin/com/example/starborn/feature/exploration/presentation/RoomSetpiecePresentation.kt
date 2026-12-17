package com.example.starborn.feature.exploration.presentation

import com.example.starborn.domain.model.GenericAction
import com.example.starborn.domain.model.RoomAction
import com.example.starborn.feature.exploration.viewmodel.ExplorationUiState

data class RoomSetpiecePresentation(
    val caption: String,
    val actions: List<RoomAction>,
    val speaker: String? = null
)

// Show the actual lever in its safe position while Jed points it out.
// Dialogue owns all input here. The live hotspot is only on the later arc image.
internal fun ExplorationUiState.previewingFactorySweep(): Boolean {
    if (currentRoom?.id != "workshop_floor" || "ms_w1_mq01_cutter_under_load" in completedMilestones) return false
    val line = activeDialogue?.line?.id ?: return false
    return line.startsWith("w1_workshop_factory_sweep_") ||
        (line == "w1_workshop_governor_choice" && "ms_w1_factory_sweep_seen" in completedMilestones)
}

fun roomSetpiecePresentation(state: ExplorationUiState): RoomSetpiecePresentation? {
    if (state.previewingFactorySweep()) return RoomSetpiecePresentation("", emptyList())
    val milestones = state.completedMilestones
    val caption: String
    var speaker: String? = null
    val actionIds: Set<String>
    when (state.currentRoom?.id) {
        "astra_bridge" -> {
            if ("ms_w2_astra_departure_in_flight" !in milestones) return null
            if ("ms_w2_astra_departure_route_ready" in milestones) {
                caption = if ("w2_mq05_read_guidance" in state.completedEvents)
                    "Dominion traffic control is forcing the climb. Zeke switches to manual. A service lane opens below the streetlights."
                else "Zeke holds the helm on manual. A service lane opens below the streetlights."
                actionIds = setOf("w2_mq05_commit_descent")
            } else {
                caption = "The guidance lamp turns red. Zeke fights the yoke as the Astra pitches toward the scanners."
                actionIds = setOf("w2_mq05_read_guidance", "w2_mq05_ask_orion_route")
            }
        }
        "workshop_floor" -> {
            if ("ms_w1_mq01_cutter_under_load" !in milestones) return null
            speaker = "Jed"
            caption = "Nova! The red lever!"
            actionIds = setOf("w1_mq01_cut_test_power")
        }
        else -> return null
    }
    return RoomSetpiecePresentation(
        caption, state.actions.filter { (it as? GenericAction)?.actionEvent in actionIds }, speaker
    )
}
