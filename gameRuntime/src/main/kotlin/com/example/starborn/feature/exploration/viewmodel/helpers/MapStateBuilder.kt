package com.example.starborn.feature.exploration.viewmodel.helpers

import com.example.starborn.domain.model.Room
import com.example.starborn.feature.exploration.viewmodel.MinimapCellUi
import com.example.starborn.feature.exploration.viewmodel.MinimapService
import com.example.starborn.feature.exploration.viewmodel.MinimapUiState
import com.example.starborn.feature.exploration.viewmodel.FullMapUiState
import com.example.starborn.feature.exploration.viewmodel.MapNodeExitUi
import com.example.starborn.feature.exploration.viewmodel.MapHubExitUi
import java.util.Locale
import kotlin.math.abs

object MapStateBuilder {
    fun buildMinimapState(
        currentRoom: Room,
        roomsInContext: List<Room>,
        visitedRooms: Set<String>,
        discoveredRooms: Set<String>,
        isRoomDark: (Room) -> Boolean,
        roomHasEnemies: (Room) -> Boolean,
        computeBlockedDirections: (Room) -> Set<String>,
        parseRoomServices: (Room) -> Set<MinimapService>,
        nodeExits: (Room) -> List<MapNodeExitUi> = { emptyList() },
        hubExit: (Room) -> MapHubExitUi? = { null },
        roomHasNearbyPatrol: (Room) -> Boolean = { false },
        roomIsPatrolRoute: (Room) -> Boolean = { false },
        objectiveRoomId: String? = null
    ): MinimapUiState {
        val currentPos = roomPosition(currentRoom)
        val currentBlocked = computeBlockedDirections(currentRoom)
        val openConnections = currentRoom.connections.mapNotNull { (direction, targetId) ->
            val normalized = direction.lowercase(Locale.getDefault())
            val dest = targetId?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            if (normalized in currentBlocked) return@mapNotNull null
            normalized to dest
        }.toMap()

        val positions = roomsInContext.associate { it.id to roomPosition(it) }
        val cells = roomsInContext.mapNotNull { room ->
            val pos = roomPosition(room)
            val dx = pos.first - currentPos.first
            val dy = pos.second - currentPos.second
            if (abs(dx) > 2 || abs(dy) > 2) return@mapNotNull null
            val isPreview = openConnections.values.contains(room.id) &&
                !visitedRooms.contains(room.id) &&
                !discoveredRooms.contains(room.id) &&
                !isRoomDark(room)
            val isVisible = room.id == currentRoom.id ||
                visitedRooms.contains(room.id) ||
                discoveredRooms.contains(room.id) ||
                isPreview
            if (!isVisible) return@mapNotNull null
            val connections = room.connections.mapNotNull { (direction, targetId) ->
                targetId?.let { direction.lowercase(Locale.getDefault()) to it }
            }.toMap()
            val blocked = computeBlockedDirections(room)
            val pathHints = when (room.id) {
                currentRoom.id -> openConnections.keys
                else -> {
                    if (room.id in openConnections.values) {
                        connections.filterValues { it == currentRoom.id }.keys
                    } else emptySet()
                }
            }
            val services = parseRoomServices(room)
            MinimapCellUi(
                roomId = room.id,
                offsetX = dx,
                offsetY = dy,
                gridX = pos.first,
                gridY = pos.second,
                visited = visitedRooms.contains(room.id),
                discovered = discoveredRooms.contains(room.id),
                isCurrent = room.id == currentRoom.id,
                hasEnemies = !isRoomDark(room) && !isPreview && roomHasEnemies(room),
                hasNearbyPatrol = !isRoomDark(room) && !isPreview && roomHasNearbyPatrol(room),
                isPatrolRoute = !isRoomDark(room) && visitedRooms.contains(room.id) && roomIsPatrolRoute(room),
                isObjectiveTarget = objectiveRoomId != null && room.id == objectiveRoomId,
                blockedDirections = blocked,
                connections = connections,
                pathHints = pathHints,
                services = if (!isRoomDark(room) && !isPreview) services else emptySet(),
                isDark = isRoomDark(room),
                isPreview = isPreview,
                nodeExits = if (!isPreview && !isRoomDark(room)) {
                    nodeExits(room).map { it.copy(blocked = it.direction in blocked) }
                } else emptyList(),
                title = if (isRoomDark(room) && !room.revealTitleWhenDark) "Dark room" else if (isPreview) "Unexplored room" else room.title,
                hubExit = if (!isPreview && !isRoomDark(room)) hubExit(room) else null,
                continuationOffsets = if (!isRoomDark(room) && !isPreview) connections.mapNotNull { (direction, id) ->
                    val target = positions[id] ?: return@mapNotNull null
                    val offset = target.first - currentPos.first to target.second - currentPos.second
                    if (abs(offset.first) > 2 || abs(offset.second) > 2) direction to offset else null
                }.toMap() else emptyMap()
            )
        }
        return MinimapUiState(cells = cells)
    }

    fun buildFullMapState(
        currentRoom: Room,
        roomsInContext: List<Room>,
        visitedRooms: Set<String>,
        discoveredRooms: Set<String>,
        isRoomDark: (Room) -> Boolean,
        roomHasEnemies: (Room) -> Boolean,
        computeBlockedDirections: (Room) -> Set<String>,
        parseRoomServices: (Room) -> Set<MinimapService>,
        nodeExits: (Room) -> List<MapNodeExitUi> = { emptyList() },
        hubExit: (Room) -> MapHubExitUi? = { null },
        roomHasNearbyPatrol: (Room) -> Boolean = { false },
        roomIsPatrolRoute: (Room) -> Boolean = { false },
        objectiveRoomId: String? = null
    ): FullMapUiState {
        val currentPos = roomPosition(currentRoom)
        val cells = roomsInContext.mapNotNull { room ->
            val isVisible = room.id == currentRoom.id ||
                visitedRooms.contains(room.id) ||
                discoveredRooms.contains(room.id)
            if (!isVisible) return@mapNotNull null
            val pos = roomPosition(room)
            val connections = room.connections.mapNotNull { (direction, targetId) ->
                targetId?.let { direction.lowercase(Locale.getDefault()) to it }
            }.toMap()
            val blocked = computeBlockedDirections(room)
            val services = parseRoomServices(room)
            MinimapCellUi(
                roomId = room.id,
                offsetX = pos.first - currentPos.first,
                offsetY = pos.second - currentPos.second,
                gridX = pos.first,
                gridY = pos.second,
                visited = visitedRooms.contains(room.id),
                discovered = discoveredRooms.contains(room.id),
                isCurrent = room.id == currentRoom.id,
                hasEnemies = !isRoomDark(room) && roomHasEnemies(room),
                hasNearbyPatrol = !isRoomDark(room) && roomHasNearbyPatrol(room),
                isPatrolRoute = !isRoomDark(room) && visitedRooms.contains(room.id) && roomIsPatrolRoute(room),
                isObjectiveTarget = objectiveRoomId != null && room.id == objectiveRoomId,
                blockedDirections = blocked,
                connections = connections,
                services = if (!isRoomDark(room)) services else emptySet(),
                isDark = isRoomDark(room),
                nodeExits = if (!isRoomDark(room)) {
                    nodeExits(room).map { it.copy(blocked = it.direction in blocked) }
                } else emptyList(),
                title = if (isRoomDark(room) && !room.revealTitleWhenDark) "Dark room" else room.title,
                hubExit = if (!isRoomDark(room)) hubExit(room) else null
            )
        }
        return FullMapUiState(cells = cells)
    }

    fun roomPosition(room: Room): Pair<Int, Int> {
        val x = room.pos.getOrNull(0) ?: 0
        val y = room.pos.getOrNull(1) ?: 0
        return Pair(x, y)
    }

    /** Only the same physical connection may share a directional gate. */
    fun reciprocalDirection(source: Room, direction: String, destination: Room): String? {
        val opposite = oppositeDirection(direction) ?: return null
        if (source.connections.entries.none {
                it.key.equals(direction, ignoreCase = true) && it.value == destination.id
            }) return null
        return opposite.takeIf {
            destination.connections.entries.any { (key, target) ->
                key.equals(opposite, ignoreCase = true) && target == source.id
            }
        }
    }

    fun oppositeDirection(direction: String): String? = when (direction.lowercase(Locale.getDefault())) {
        "north" -> "south"
        "south" -> "north"
        "east" -> "west"
        "west" -> "east"
        "northeast" -> "southwest"
        "southwest" -> "northeast"
        "southeast" -> "northwest"
        "northwest" -> "southeast"
        "up" -> "down"
        "down" -> "up"
        else -> null
    }
}
