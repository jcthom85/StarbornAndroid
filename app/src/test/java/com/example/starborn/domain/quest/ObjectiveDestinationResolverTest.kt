package com.example.starborn.domain.quest

import com.example.starborn.domain.model.Room
import com.example.starborn.feature.exploration.viewmodel.MapNodeExitUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ObjectiveDestinationResolverTest {
    private fun testRoom(id: String, title: String) = Room(
        id = id,
        env = "mine",
        title = title,
        backgroundImage = "",
        description = "",
        npcs = emptyList(),
        items = emptyList(),
        enemies = emptyList(),
        connections = emptyMap(),
        pos = listOf(0, 0),
        state = emptyMap(),
        actions = emptyList()
    )

    private val workshopFloor = testRoom("workshop_floor", "Jed's Shutter")
    private val workshopYard = testRoom("workshop_yard", "Scrap Yard")
    private val checkpointBay = testRoom("checkpoint_bay", "Search Bay")
    private val securityPost = testRoom("admin_security", "Security Post")
    private val canopyBridge = testRoom("w2_canopy_bridge", "Canopy Bridge")

    @Test
    fun resolvesExplicitWorld1TaskToCurrentAreaRoom() {
        val resolved = ObjectiveDestinationResolver.resolveRoomId(
            questId = "w1_mq01",
            taskId = "patch_flux_liner",
            objectiveText = "Ground the Flux Liner's copper strap to the workshop floor bus.",
            stageDescription = null,
            roomsInContext = listOf(workshopYard, workshopFloor),
            allRoomsById = mapOf(workshopYard.id to workshopYard, workshopFloor.id to workshopFloor),
            nodeIdByRoomId = mapOf(workshopYard.id to "node_workshop", workshopFloor.id to "node_workshop"),
            nodeExitsForRoom = { emptyList() }
        )
        assertEquals("workshop_floor", resolved)
    }

    @Test
    fun fallsBackToGatewayRoomWhenExplicitTargetIsInAnotherNode() {
        val resolved = ObjectiveDestinationResolver.resolveRoomId(
            questId = "w1_mq02",
            taskId = "approach_admin_gate",
            objectiveText = "South to the Scrap Yard, then west to the Shift Queue.",
            stageDescription = null,
            roomsInContext = listOf(workshopYard, workshopFloor),
            allRoomsById = mapOf(
                workshopYard.id to workshopYard,
                workshopFloor.id to workshopFloor,
                checkpointBay.id to checkpointBay
            ),
            nodeIdByRoomId = mapOf(
                workshopYard.id to "node_workshop",
                workshopFloor.id to "node_workshop",
                checkpointBay.id to "node_checkpoint"
            ),
            nodeExitsForRoom = { room ->
                if (room.id == "workshop_yard") {
                    listOf(MapNodeExitUi("west", "node_checkpoint", "Transit Checkpoint"))
                } else emptyList()
            }
        )
        assertEquals("workshop_yard", resolved)
    }

    @Test
    fun matchesRoomTitleAutomaticallyForLaterWorldQuests() {
        val resolved = ObjectiveDestinationResolver.resolveRoomId(
            questId = "w2_mq02",
            taskId = "cross_canopy",
            objectiveText = "Cross Canopy Bridge before the storm breaks.",
            stageDescription = null,
            roomsInContext = listOf(securityPost, canopyBridge),
            allRoomsById = mapOf(securityPost.id to securityPost, canopyBridge.id to canopyBridge),
            nodeIdByRoomId = mapOf(securityPost.id to "node_admin", canopyBridge.id to "node_canopy"),
            nodeExitsForRoom = { emptyList() }
        )
        assertEquals("w2_canopy_bridge", resolved)
    }

    @Test
    fun returnsNullWhenNoQuestIsTracked() {
        val resolved = ObjectiveDestinationResolver.resolveRoomId(
            questId = null,
            taskId = null,
            objectiveText = null,
            stageDescription = null,
            roomsInContext = listOf(workshopFloor),
            allRoomsById = mapOf(workshopFloor.id to workshopFloor),
            nodeIdByRoomId = emptyMap(),
            nodeExitsForRoom = { emptyList() }
        )
        assertNull(resolved)
    }
}
