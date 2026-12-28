package com.example.starborn.domain.quest

import com.example.starborn.domain.model.Room
import com.example.starborn.feature.exploration.viewmodel.MapNodeExitUi
import java.util.Locale

/**
 * Resolves the target room ID on the current area map for the active tracked objective.
 * Combines explicit World 1 main-path mappings with title matching across all worlds,
 * and falls back to the area gateway room when the objective lies in another node.
 */
object ObjectiveDestinationResolver {
    private val explicitTaskRooms: Map<Pair<String, String>, String> = mapOf(
        // World 1 — Wake Up Call (w1_mq01)
        ("w1_mq01" to "turn_on_bunk_light") to "pit_nova_bunk",
        ("w1_mq01" to "inspect_safety_fault") to "pit_nova_bunk",
        ("w1_mq01" to "leave_sleeping_level") to "pit_shaft",
        ("w1_mq01" to "find_jed") to "pit_jed_bunk",
        ("w1_mq01" to "talk_to_jed") to "pit_jed_bunk",
        ("w1_mq01" to "equip_starter_gear") to "pit_jed_bunk",
        ("w1_mq01" to "reach_workshop") to "workshop_floor",
        ("w1_mq01" to "inspect_loader_relay") to "workshop_yard",
        ("w1_mq01" to "clear_faulted_loader") to "workshop_yard",
        ("w1_mq01" to "use_tinkering_table") to "workshop_floor",
        ("w1_mq01" to "patch_flux_liner") to "workshop_floor",
        ("w1_mq01" to "confirm_governor_bypass") to "workshop_floor",
        ("w1_mq01" to "test_cutter") to "workshop_floor",
        // World 1 — Shift Clearance (w1_mq02)
        ("w1_mq02" to "approach_admin_gate") to "checkpoint_bay",
        ("w1_mq02" to "request_clearance") to "checkpoint_bay",
        ("w1_mq02" to "meet_zeke") to "checkpoint_booth",
        ("w1_mq02" to "spoof_liability_form") to "checkpoint_booth",
        ("w1_mq02" to "receive_mine_access_badge") to "checkpoint_booth",
        // World 1 — The Echo (w1_mq03)
        ("w1_mq03" to "enter_logistics_sector") to "admin_lobby",
        ("w1_mq03" to "talk_to_bogs") to "admin_lobby",
        ("w1_mq03" to "use_deep_elevator") to "admin_elevator",
        ("w1_mq03" to "restore_deep_mine_power") to "mine_junction",
        ("w1_mq03" to "clear_first_mine_encounter") to "mine_conveyor",
        ("w1_mq03" to "break_riot_guard") to "mine_checkpoint",
        ("w1_mq03" to "reach_architect_threshold") to "mine_threshold",
        ("w1_mq03" to "reach_echo_chamber") to "echo_heart",
        ("w1_mq03" to "touch_tuning_fork") to "echo_heart",
        ("w1_mq03" to "survive_source_sync") to "echo_heart",
        // World 1 — Security Post & Escape (w1_sq03, w1_mq04, w1_mq05)
        ("w1_sq03" to "break_training_shield") to "admin_security",
        ("w1_mq04" to "reach_pod_bay") to "launch_bay",
        ("w1_mq04" to "defeat_iron_warden") to "launch_bay",
        ("w1_mq05" to "splice_launch_chime") to "launch_pod",
        ("w1_mq05" to "launch_escape_pod") to "launch_pod"
    )

    fun resolveRoomId(
        questId: String?,
        taskId: String?,
        objectiveText: String?,
        stageDescription: String?,
        roomsInContext: List<Room>,
        allRoomsById: Map<String, Room>,
        nodeIdByRoomId: Map<String, String>,
        nodeExitsForRoom: (Room) -> List<MapNodeExitUi>
    ): String? {
        if (questId.isNullOrBlank()) return null
        val contextIds = roomsInContext.map { it.id }.toSet()

        // 1. Explicit authored task-to-room mapping.
        val explicitRoomId = taskId?.let { explicitTaskRooms[questId to it] }
        if (explicitRoomId != null) {
            if (explicitRoomId in contextIds) return explicitRoomId
            return resolveGatewayRoomId(explicitRoomId, roomsInContext, nodeIdByRoomId, nodeExitsForRoom)
        }

        // 2. Match room titles mentioned in the current objective text or stage description.
        val candidateTexts = listOfNotNull(
            objectiveText?.takeIf { it.isNotBlank() },
            stageDescription?.takeIf { it.isNotBlank() }
        )
        if (candidateTexts.isEmpty()) return null

        val localMatch = matchRoomByTitle(candidateTexts, roomsInContext)
        if (localMatch != null) return localMatch

        val globalMatch = matchRoomByTitle(candidateTexts, allRoomsById.values)
        if (globalMatch != null) {
            return resolveGatewayRoomId(globalMatch, roomsInContext, nodeIdByRoomId, nodeExitsForRoom)
        }
        return null
    }

    private fun resolveGatewayRoomId(
        targetRoomId: String,
        roomsInContext: List<Room>,
        nodeIdByRoomId: Map<String, String>,
        nodeExitsForRoom: (Room) -> List<MapNodeExitUi>
    ): String? {
        val targetNodeId = nodeIdByRoomId[targetRoomId] ?: return null
        return roomsInContext.firstOrNull { room ->
            nodeExitsForRoom(room).any { it.destinationNodeId == targetNodeId }
        }?.id
    }

    private fun matchRoomByTitle(texts: List<String>, candidates: Collection<Room>): String? {
        val sortedRooms = candidates
            .filter { it.title.length >= 4 }
            .sortedByDescending { it.title.length }
        for (text in texts) {
            val normalizedText = normalize(text)
            for (room in sortedRooms) {
                val title = normalize(room.title)
                if (title.length < 4) continue
                val regex = Regex("(^|[^a-z0-9])${Regex.escape(title)}([^a-z0-9]|$)")
                if (regex.containsMatchIn(normalizedText)) {
                    return room.id
                }
            }
        }
        return null
    }

    private fun normalize(raw: String): String =
        raw.lowercase(Locale.ROOT).replace('’', '\'')
}
