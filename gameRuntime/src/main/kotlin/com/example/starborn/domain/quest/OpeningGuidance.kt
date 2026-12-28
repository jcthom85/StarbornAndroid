package com.example.starborn.domain.quest

import com.example.starborn.domain.model.QuestStage
import com.example.starborn.domain.model.QuestTask

private const val UNDER_LOAD = "ms_w1_mq01_cutter_under_load"
private const val LOADER_CLEARED = "ms_w1_mq01_loader_cleared"

// Re-evaluate on travel, including after a detour or reload. History keeps the authored text.
fun nextObjectiveText(questId: String, taskId: String, roomId: String?, fallback: String): String =
    when {
        questId == "w1_mq02" && roomId != null -> clearanceDirection(taskId, roomId) ?: fallback
        questId == "w1_mq01" && roomId != null -> openingRouteDirection(taskId, emptySet(), roomId) ?: fallback
        else -> fallback
    }

private fun openingRouteDirection(taskId: String, milestones: Set<String>, roomId: String?): String? = when (taskId) {
    "leave_sleeping_level" -> when (roomId) {
        "pit_L2_corridor" -> "Go south from Pod Row to the Lift Shaft."
        "pit_nova_bunk" -> "Leave the bunk west, then go south from Pod Row to the Lift Shaft."
        else -> null
    }
    "find_jed" -> when (roomId) {
        "pit_jed_bunk" -> "Talk to Jed in his bunk."
        "pit_shaft" -> "Go west from the Lift Shaft to Jed’s bunk."
        else -> "Find Jed in his bunk, west of the Lift Shaft."
    }
    "reach_workshop" -> when (roomId) {
        "workshop_yard" -> if (LOADER_CLEARED in milestones) {
            "Go north through Jed’s shutter to the workshop."
        } else {
            "Clear the faulted loader, then go north to Jed’s workshop."
        }
        "pit_shaft" -> "Go south to Pit Landing, west to the Scrap Yard, then north to Jed’s workshop."
        "pit_L1_landing" -> "Go west to the Scrap Yard, then north past the loader to Jed’s workshop."
        "pit_jed_bunk" -> "Leave Jed’s bunk east, go south from the Lift Shaft, west at Pit Landing, then north to Jed’s workshop."
        else -> "Get to Jed’s bench beyond the Scrap Yard."
    }
    else -> null
}

private fun clearanceDirection(taskId: String, roomId: String): String? = when (taskId) {
    "approach_admin_gate", "request_clearance" -> when (roomId) {
        "workshop_floor" -> "South to the Scrap Yard, then west to the Shift Queue."
        "workshop_loft" -> "East to Jed’s Shutter, then south to the Scrap Yard."
        "workshop_office" -> "South through Jed’s Shutter to the Scrap Yard."
        "workshop_shed" -> "West to Jed’s Shutter, then south to the Scrap Yard."
        "pit_L1_landing" -> "West through the Scrap Yard to the Shift Queue."
        "trade_strip" -> "West to the Upper Gantry, then north to the Scrap Yard."
        "trade_gantry" -> "North to the Scrap Yard, then west to the Shift Queue."
        "workshop_yard" -> "West to the Shift Queue, then north to Hank in the Search Bay."
        "checkpoint_queue" -> "Go north to show Hank your badge in the Search Bay."
        "checkpoint_bay" -> "Show Hank your badge in the Search Bay."
        "checkpoint_booth" -> "West to Hank in the Search Bay."
        else -> "Find the Scrap Yard. The Shift Queue is west of the yard."
    }
    "meet_zeke" -> when (roomId) {
        "checkpoint_bay" -> "Talk to Zeke in Zeke's Booth, east of the Search Bay."
        "checkpoint_booth" -> "Talk to Zeke about your badge."
        "checkpoint_queue" -> "North to the Search Bay, then east to Zeke’s Booth."
        else -> null
    }
    else -> null
}

// Presentation only. The runtime still advances stages against every authored task.
fun QuestStage?.visibleTasks(
    questId: String,
    done: Set<String>,
    milestones: Set<String>,
    finished: Boolean,
    roomId: String?
): List<QuestTask> {
    val all = this?.tasks.orEmpty()
    if (finished) return all
    fun complete(task: QuestTask) = task.done || task.id in done
    if (questId == "w1_mq02") {
        val current = all.firstOrNull { !it.optional && !complete(it) } ?: return all
        val direction = nextObjectiveText(questId, current.id, roomId, current.text)
        return all.map { if (it.id == current.id) it.copy(text = direction) else it }
    }
    if (questId != "w1_mq01") return all
    val next = all.firstOrNull { !it.optional && !complete(it) }?.id
    val showLoader = (next == "reach_workshop" && roomId == "workshop_yard") ||
        next == "inspect_loader_relay" || next == "clear_faulted_loader"
    return all.filter {
        it.optional || complete(it) || it.id == next ||
            (showLoader && (it.id == "inspect_loader_relay" || it.id == "clear_faulted_loader"))
    }.map { task ->
        if (complete(task)) return@map task
        val intention = when (task.id) {
            "turn_on_bunk_light" -> "Turn on the bunk light."
            "inspect_safety_fault" -> "Inspect the door control panel to get the bunk door open."
            "leave_sleeping_level", "find_jed", "reach_workshop" ->
                openingRouteDirection(task.id, milestones, roomId) ?: task.text
            "inspect_loader_relay" -> "Read the diagnostic strip or go straight into the fight."
            "use_tinkering_table" -> "Repair the Cryo-Inductor at Jed’s bench or via Tinker in the menu."
            "patch_flux_liner" -> "Ground the Flux Liner’s copper strap to the workshop floor bus."
            "confirm_governor_bypass" -> "Test the cutter under load."
            "test_cutter" -> if (UNDER_LOAD in milestones) "Cut the power." else "Test the cutter under load."
            else -> task.text
        }
        task.copy(text = intention)
    }
}
