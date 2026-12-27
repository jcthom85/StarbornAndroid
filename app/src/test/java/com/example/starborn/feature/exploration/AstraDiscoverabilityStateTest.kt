package com.example.starborn.feature.exploration

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.data.assets.WorldAssetDataSource
import com.example.starborn.debug.DebugSetpieceScenarios
import com.example.starborn.domain.model.Room
import com.example.starborn.domain.model.GameEvent
import com.example.starborn.domain.event.EventManager
import com.example.starborn.domain.event.EventPayload
import com.example.starborn.domain.event.EventHooks
import com.example.starborn.domain.session.GameSessionStore
import com.example.starborn.domain.session.AstraTravel
import com.example.starborn.domain.session.migrateOpeningNarrativeState
import com.example.starborn.feature.exploration.presentation.resolveRoomDescription
import com.example.starborn.feature.exploration.presentation.resolveRoomBackground
import com.example.starborn.feature.exploration.viewmodel.ExplorationUiState
import com.example.starborn.feature.exploration.presentation.AstraCatalog
import com.example.starborn.feature.exploration.viewmodel.narrativeActionVisible
import org.junit.Assert.*
import org.junit.Test

class AstraDiscoverabilityStateTest {
    @Test fun bridgeWindowsFollowBerthAndFlightWithoutCoveringScriptedArt() {
        val assets = DesktopAssetProvider()
        val rooms = AssetJsonReader(assets, MoshiProvider.instance).readList<Room>("rooms.json")
        val bridge = rooms.single { it.id == "astra_bridge" }
        val view = ExplorationUiState(currentRoom = bridge)
        val cases = listOf(
            view to "bridge_shutters",
            view.copy(astraBerthRoomId = "sector9_crash_site") to "bridge_shutters",
            view.copy(astraBerthRoomId = "sector9_hangar_bay") to "bridge_sector9",
            view.copy(astraBerthRoomId = "orbital_executive_dock") to "bridge_orbital",
            view.copy(astraBerthRoomId = "sector9_hangar_bay", astraTransitTitle = "The Spire") to "bridge_flight",
            view.copy(currentRoom = rooms.single { it.id == "astra_common_room" }) to "upgraded/common_room"
        )
        for ((state, file) in cases) {
            val portrait = "images/rooms/astra/$file.webp"
            assertEquals(portrait, resolveRoomBackground(state))
            assertTrue(assets.exists(portrait))
            assertTrue(assets.exists("images/desktop/rooms/astra/$file.webp"))
        }
        val departing = view.copy(completedMilestones = setOf("ms_w2_astra_departure_in_flight"))
        assertEquals("images/cinematics/w2_astra_bridge_override_v1.webp", resolveRoomBackground(departing))
        assertEquals("images/cinematics/w2_astra_bridge_crew_v1.png",
            resolveRoomBackground(departing.copy(completedMilestones = departing.completedMilestones +
                "ms_w2_astra_departure_route_ready")))
    }

    @Test fun `Great Frontier playtest opens the equipped Simulation Deck and allows return from every world`() {
        val assets = WorldAssetDataSource(AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance))
        val state = requireNotNull(DebugSetpieceScenarios.checkpoint(DebugSetpieceScenarios.GREAT_FRONTIER_TAPES, assets))
            .migrateOpeningNarrativeState()
        assertEquals("astra_simulation_deck", state.roomId)
        assertTrue(AstraCatalog.films.all { (tapeId) -> state.inventory[tapeId] == 1 })
        assertEquals(AstraCatalog.arcades.map { it.id }.toSet(), state.arcadeProgress.filterValues { it.installed }.keys)
        assertEquals(AstraCatalog.simulations, AstraCatalog.availableSimulations(state))
        assertEquals(AstraTravel.destinations, AstraTravel.availableDestinations(state))
        assertTrue("ms_w3_mq15_complete" in state.completedMilestones)
        assertTrue("ms_game_complete" in state.completedMilestones)
        assertTrue("ms_great_frontier_complete" in state.completedMilestones)
        for (i in 1..10) {
            val ms = "ms_tape_${i.toString().padStart(2, '0')}_found"
            assertTrue("Expected $ms in migrated completionist archive state", ms in state.completedMilestones)
        }
    }

    @Test fun `all ten VHS discovery events set their matching milestones and migration backfills partial and complete archives`() {
        val reader = AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance)
        val eventsById = reader.readList<GameEvent>("events.json").associateBy { it.id }
        val assets = DesktopAssetProvider()

        for (index in 1..10) {
            val num = index.toString().padStart(2, '0')
            val tapeId = "vhs_tape_$num"
            val milestoneId = "ms_tape_${num}_found"
            val event = requireNotNull(eventsById["find_vhs_tape_$num"]) { "Missing find_vhs_tape_$num" }
            val store = GameSessionStore()
            val grantedItems = mutableListOf<String>()
            val manager = EventManager(
                listOf(event),
                store,
                EventHooks(onGiveItem = { itemId, _ -> grantedItems += itemId })
            )
            manager.handleTrigger("player_action", EventPayload.Action("find_vhs_tape_$num"))
            assertEquals(listOf(tapeId), grantedItems)
            assertTrue("Event find_vhs_tape_$num should set $milestoneId", milestoneId in store.state.value.completedMilestones)

            val presentation = requireNotNull(AstraCatalog.filmPresentations[tapeId])
            assertEquals(milestoneId, presentation.milestoneId)
            assertTrue("Cassette art missing: ${presentation.cassetteAssetPath}", assets.exists(presentation.cassetteAssetPath))
            assertTrue("Duration must be > 2m for $tapeId", presentation.durationMs > 120_000L)
            assertFalse("Appalachian setting line must not mention desert: ${presentation.settingLine}",
                presentation.settingLine.contains("desert", ignoreCase = true))
        }

        val partial = com.example.starborn.domain.session.GameSessionState(
            inventory = mapOf("vhs_tape_03" to 1, "vhs_tape_04" to 1)
        ).migrateOpeningNarrativeState()
        assertTrue("ms_tape_03_found" in partial.completedMilestones)
        assertTrue("ms_tape_04_found" in partial.completedMilestones)
        assertFalse("ms_great_frontier_complete" in partial.completedMilestones)

        val full = com.example.starborn.domain.session.GameSessionState(
            inventory = (1..10).associate { "vhs_tape_${it.toString().padStart(2, '0')}" to 1 }
        ).migrateOpeningNarrativeState()
        assertTrue("ms_great_frontier_complete" in full.completedMilestones)
    }

    @Test fun `ship rooms have at most three actions per flight state and deck has distinct arcade and film entrances`() {
        val reader = AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance)
        val rooms = reader.readList<Room>("rooms.json").filter { it.id.startsWith("astra_") }
        assertEquals(5, rooms.size)
        rooms.forEach { room ->
            val dockedActions = room.actions.filterNot { it["show_when_event_available"] == true }
            assertTrue("${room.id} docked: ${dockedActions.size}", dockedActions.size <= 3)
        }
        val bridge = rooms.single { it.id == "astra_bridge" }
        assertEquals(3, bridge.actions.count { it["show_when_event_available"] == true })
        assertTrue(bridge.actions.filterNot { it["show_when_event_available"] == true }
            .all { it["hide_when_milestone"] == "ms_w2_astra_departure_in_flight" })
        val common = rooms.single { it.id == "astra_common_room" }
        assertEquals(setOf("central table", "galley kitchenette"), common.actions.map { it["name"] }.toSet())
        val deck = rooms.single { it.id == "astra_simulation_deck" }
        assertEquals(mapOf("arcade cabinets" to "astra_recreation", "Great Frontier VHS" to "astra_open_tape_deck"),
            deck.actions.filter { it["name"] != "archive console" }.associate { it["name"] to it["action_event"] })
        listOf(emptySet(), setOf("ms_arcade_cabinet_01_repaired"), setOf("ms_all_arcade_cabinets_restored")).forEach { milestones ->
            val description = requireNotNull(resolveRoomDescription(deck, emptyMap(), milestones, false))
            assertTrue(description.contains("[action:arcade cabinets|arcade cabinets]"))
            assertTrue(description.contains("[action:Great Frontier VHS|Great Frontier VHS]"))
        }
        assertFalse(rooms.any { room -> room.actions.any { it["type"] == "arcade" } })
        assertTrue(rooms.single { it.id == "astra_cargo_bay" }.actions.any { it["action_event"] == "astra_cargo_records" })
    }
    @Test fun `common room stays focused across arcade progression and film archive remains repeatable`() {
        val reader = AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance)
        val rooms = reader.readList<Room>("rooms.json")
        val room = rooms.single { it.id == "astra_common_room" }
        val event = reader.readList<GameEvent>("events.json").single { it.id == "astra_open_tape_deck" }
        val keys = (1..6).map { "ms_arcade_cabinet_0${it}_repaired" } + "ms_all_arcade_cabinets_restored"
        val descriptions = mutableSetOf<String>()
        for (mask in 0 until 128) {
            val seed = GameSessionStore().apply {
                keys.filterIndexed { i, _ -> mask and (1 shl i) != 0 }.forEach(::setMilestone)
            }.state.value
            val store = GameSessionStore().apply { restore(seed.migrateOpeningNarrativeState()) }
            val milestones = store.state.value.completedMilestones
            val prose = requireNotNull(resolveRoomDescription(room, emptyMap(), milestones, false))
            descriptions.add(prose)
            room.actions.filter { it["type"] == "generic" }.forEach { action ->
                assertTrue(narrativeActionVisible(action, emptyMap(), emptyMap(), milestones))
                assertTrue("${action["name"]} mask=$mask", prose.contains(action["name"] as String, true))
            }
            var executions = 0
            val manager = EventManager(listOf(event), store, EventHooks(onEventCompleted = { executions++ }))
            manager.handleTrigger("player_action", EventPayload.Action(event.id))
            store.restore(store.state.value.migrateOpeningNarrativeState())
            manager.handleTrigger("player_action", EventPayload.Action(event.id))
            assertEquals("Archive replay mask=$mask", 2, executions)
        }
        assertEquals(1, descriptions.size)
        val cargo = rooms.single { it.id == "astra_cargo_bay" }
        val prose = requireNotNull(resolveRoomDescription(cargo, emptyMap(), emptySet(), false))
        val actions = cargo.actions.map { com.example.starborn.domain.model.GenericAction(it["name"] as String, "generic") }
        val plan = requireNotNull(com.example.starborn.feature.exploration.presentation.buildInlineActionPlan(prose, actions, emptyMap(), cargo))
        assertTrue(plan.description.contains("repair bench"))
        assertFalse(plan.description.contains("[action:"))
        assertEquals(actions.toSet(), plan.segments.mapNotNull {
            (it.target as? com.example.starborn.feature.exploration.presentation.InlineActionTarget.Room)?.action
        }.toSet())
    }
}
