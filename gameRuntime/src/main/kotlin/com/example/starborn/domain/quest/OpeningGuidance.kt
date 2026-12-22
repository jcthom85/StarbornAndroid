package com.example.starborn.domain.quest

import com.example.starborn.domain.model.QuestStage
import com.example.starborn.domain.model.QuestTask

private const val UNDER_LOAD = "ms_w1_mq01_cutter_under_load"

data class ObjectiveHint(val clue: String, val directions: String)

fun openingHint(questId: String, taskId: String?, milestones: Set<String>, roomId: String?): ObjectiveHint? {
    if (questId != "w1_mq01") return null
    return when (taskId) {
        "turn_on_bunk_light" -> ObjectiveHint("Reach above the netting.", "Tap the bunk light in the room description.")
        "inspect_safety_fault" -> ObjectiveHint("Look for scorched wiring.", "Tap the door control panel to isolate the fault.")
        "leave_sleeping_level" -> ObjectiveHint("Follow the sleeping pods to the ladder.", "Leave the bunk west. Go south from Pod Row to the Lift Shaft.")
        "find_jed", "talk_to_jed", "equip_starter_gear" -> ObjectiveHint(
            "Look for Jed’s amber work lamp.", "Go west from the Lift Shaft into Jed’s bunk. Tap Jed and finish the conversation."
        )
        "reach_workshop" -> when (roomId) {
            "workshop_yard" -> if ("ms_w1_mq01_loader_cleared" in milestones) {
                ObjectiveHint("Look for Jed’s shutter.", "Go north through the shutter to the workshop.")
            } else ObjectiveHint(
                "Watch the relay when the arm swings.",
                "Read the strip or engage the loader. Use Jed’s Prybar Pin, then Nova’s Arc Tether. Go north."
            )
            "pit_shaft" -> ObjectiveHint("Follow the yellow handrail.", "Go south to Pit Landing, then west to the Scrap Yard and north to Jed’s workshop.")
            "pit_L1_landing" -> ObjectiveHint("Follow the yellow handrail.", "Go west to the Scrap Yard, then north past the loader.")
            else -> ObjectiveHint(
                "Follow the yellow handrail.", "Leave Jed’s bunk east. Go south from the Lift Shaft, west at Pit Landing, then north past the loader."
            )
        }
        "inspect_loader_relay", "clear_faulted_loader" -> ObjectiveHint(
            "Watch the relay as the arm swings.", "Read the diagnostic strip or engage the loader. Use Jed’s Prybar Pin, then Nova’s Arc Tether."
        )
        "use_tinkering_table", "patch_flux_liner" -> ObjectiveHint(
            "Jed kept the parts together.", "Tap the repair bench, then Repair Cryo-Inductor. You can also use Tinker in the menu."
        )
        "confirm_governor_bypass" -> ObjectiveHint(
            "Compare the factory stop with your quota.", "Tap the mining cutter. The factory sweep is optional. Push past the limit to start the test."
        )
        "test_cutter" -> if (UNDER_LOAD in milestones) {
            ObjectiveHint("Look on the wall between Nova and Jed.", "Tap or pull the red lever, or choose Cut bench power.")
        } else ObjectiveHint("Look at the rig.", "Tap the live cutter test in the workshop.")
        else -> null
    }
}

// Re-evaluate on travel, including after a detour or reload. History keeps the authored text.
fun nextObjectiveText(questId: String, taskId: String, roomId: String?, fallback: String): String =
    if (questId == "w1_mq02" && roomId != null) clearanceDirection(taskId, roomId) ?: fallback else fallback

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
            "inspect_safety_fault" -> "Get the bunk door open."
            "leave_sleeping_level", "find_jed" -> "Find Jed before first cage."
            "reach_workshop" -> "Get to Jed’s bench beyond the Scrap Yard."
            "inspect_loader_relay" -> "Read the diagnostic strip or go straight into the fight."
            "use_tinkering_table" -> "Repair the cutter at Jed’s bench."
            "confirm_governor_bypass" -> "Test the cutter under load."
            "test_cutter" -> if (UNDER_LOAD in milestones) "Cut the power." else "Test the cutter under load."
            else -> task.text
        }
        task.copy(text = intention)
    }
}
