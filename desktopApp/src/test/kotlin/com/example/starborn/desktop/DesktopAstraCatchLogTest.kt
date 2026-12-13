package com.example.starborn.desktop

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.starborn.desktop.ui.*
import com.example.starborn.domain.session.AstraTravel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.async
import kotlinx.coroutines.CoroutineStart
import com.example.starborn.domain.session.ArcadeCabinetProgress
import com.example.starborn.feature.exploration.viewmodel.ExplorationEvent
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*
import java.nio.file.Files

class DesktopAstraCatchLogTest {
    @get:Rule val compose = createComposeRule()

    @Test fun recreationLaunchesTheSelectedRestoredCabinetAndKeepsProgress() = runBlocking {
        val directory = Files.createTempDirectory("starborn-recreation").toFile()
        val services = DesktopAppServices(directory)
        try {
            check(services.startDebugScenario("tut_npc_dialogue"))
            val progress = mapOf("canopy_hopper" to ArcadeCabinetProgress(discovered = true, repaired = true, installed = true, highScore = 15000))
            services.sessionStore.restore(services.sessionStore.state.value.copy(
                worldId = AstraTravel.WORLD_ID, hubId = AstraTravel.HUB_ID, roomId = "astra_simulation_deck",
                arcadeProgress = progress))
            val current = withTimeout(15000) { services.exploration.uiState.first {
                it.currentRoom?.id == "astra_simulation_deck" && it.actions.any { a -> a.name == "arcade cabinets" }
            } }
            val console = current.actions.single { it.name == "arcade cabinets" }
            val films = current.actions.single { it.name == "Great Frontier VHS" }
            compose.setContent { DesktopStarbornTheme {
                val state by services.exploration.uiState.collectAsState()
                DesktopRuntimeOverlays(services, services.exploration, state)
            } }
            compose.runOnIdle { services.exploration.onActionSelected(console) }
            compose.onNodeWithText("Canopy Hopper").assertIsDisplayed()
            compose.onNodeWithText("Great Frontier films").assertDoesNotExist()
            compose.onNodeWithText("Deep Mine Asteroid Drill").assertDoesNotExist()
            compose.runOnIdle { services.exploration.openRecreationArcade("deep_mine_asteroid_drill") }
            assertTrue(services.exploration.uiState.value.isAstraRecreationVisible)
            val launched = async(start = CoroutineStart.UNDISPATCHED) {
                withTimeout(5000) { services.exploration.events.first { it is ExplorationEvent.OpenArcade } }
            }
            compose.onNodeWithText("Canopy Hopper").performClick()
            assertEquals("canopy_hopper", (launched.await() as ExplorationEvent.OpenArcade).cabinetId)
            assertEquals(progress, services.sessionStore.state.value.arcadeProgress)
            assertFalse(services.exploration.uiState.value.isAstraRecreationVisible)
            compose.runOnIdle { services.exploration.onActionSelected(films) }
            compose.waitForIdle()
            assertTrue(services.exploration.uiState.value.isTapeDeckVisible)
            assertFalse(services.exploration.uiState.value.isAstraRecreationVisible)
            compose.runOnIdle {
                services.exploration.playTapeTrack("vhs_tape_01", "gf_01_unpayable_debt")
                services.exploration.dismissTapeDeck()
            }
            assertNull(services.exploration.uiState.value.playingTapeId)
            assertFalse(services.exploration.uiState.value.isTapeDeckVisible)
        } finally { services.close(); directory.deleteRecursively() }
    }

    @Test fun cargoTerminalOpensCurrentRecordsAndCanReopen() = runBlocking {
        val directory = Files.createTempDirectory("starborn-catch-log").toFile()
        val services = DesktopAppServices(directory)
        try {
            check(services.startDebugScenario("tut_npc_dialogue"))
            services.sessionStore.restore(services.sessionStore.state.value.copy(
                worldId = AstraTravel.WORLD_ID, hubId = AstraTravel.HUB_ID,
                roomId = AstraTravel.ENTRY_ROOM_ID))
            val ui = withTimeout(15000) { services.exploration.uiState.first { it.actions.any { a -> a.name == "cargo records" } } }
            val terminal = ui.actions.single { it.name == "cargo records" }
            assertTrue(ui.currentRoom!!.description.contains("records terminal"))
            compose.setContent { DesktopStarbornTheme {
                val state by services.exploration.uiState.collectAsState()
                DesktopRuntimeOverlays(services, services.exploration, state)
            } }
            repeat(2) {
                compose.runOnIdle { services.exploration.onActionSelected(terminal) }
                compose.onNodeWithText("Cargo Records").assertIsDisplayed()
                compose.onNodeWithText("Catch Log").performClick()
                compose.onNodeWithText("Astra Catch Log").assertIsDisplayed()
                assertEquals(services.fishingService.getJournal(), services.exploration.uiState.value.fishingJournal)
                compose.onNodeWithText("Relics").performClick()
                compose.onNodeWithText("Relic Array").assertIsDisplayed()
                compose.onNodeWithText("Supplies").performClick()
                compose.onNodeWithText("Cargo Manifest").assertIsDisplayed()
                compose.onNodeWithText("Close").performClick()
                compose.onNodeWithText("Astra Catch Log").assertDoesNotExist()
            }
            val before = services.sessionStore.state.value.pendingBattleJson
            compose.runOnIdle { services.exploration.launchSimulationCombat(listOf("ascended_god")) }
            assertEquals(before, services.sessionStore.state.value.pendingBattleJson)
            for ((room, action, title) in listOf(
                Triple("astra_cargo_bay", "cargo records", "Cargo Records"),
                Triple("astra_quarters", "crew downtime", "Check on the crew"))) {
                services.sessionStore.setRoom(room)
                val current = withTimeout(15000) { services.exploration.uiState.first { it.currentRoom?.id == room && it.actions.any { a -> a.name == action } } }
                compose.runOnIdle { services.exploration.onActionSelected(current.actions.single { it.name == action }) }
                compose.onNodeWithText(title).assertIsDisplayed()
                compose.onNodeWithText("Close").performClick()
                assertNull(services.exploration.uiState.value.astraFacility)
            }
            val runtime = services.exploration
            compose.runOnIdle {
                val state = services.sessionStore.state.value
                services.sessionStore.restore(state.copy(
                    roomId = "astra_common_room",
                    partyMembers = listOf("nova", "zeke", "orion", "gh0st"),
                    completedQuests = setOf("w2_mq05"),
                    completedMilestones = state.completedMilestones + "ms_w2_mq05_complete"
                ))
            }
            val common = withTimeout(10000) { runtime.uiState.first { it.currentRoom?.id == "astra_common_room" } }
            compose.runOnIdle { runtime.onActionSelected(common.actions.single { it.name == "central table" }) }
            assertEquals("Zeke", runtime.uiState.value.activeDialogue?.line?.speaker)
            compose.runOnIdle { runtime.advanceDialogue() }
            assertEquals("Gh0st", runtime.uiState.value.activeDialogue?.line?.speaker)
            compose.runOnIdle { repeat(3) { runtime.advanceDialogue() } }
            assertEquals(true, services.sessionStore.state.value.roomStates["astra_common_room"]?.get("astra_table_2"))
            compose.runOnIdle { runtime.onActionSelected(common.actions.single { it.name == "central table" }) }
            assertEquals("astra_pair_zeke_orion_w2", runtime.uiState.value.activeDialogue?.line?.id)
            compose.runOnIdle { repeat(5) { runtime.advanceDialogue() } }
            assertEquals(true, services.sessionStore.state.value.roomStates["astra_common_room"]?.get("astra_pair_zeke_orion_w2"))
            compose.runOnIdle { runtime.onActionSelected(common.actions.single { it.name == "central table" }) }
            assertEquals("astra_table_between", runtime.uiState.value.activeDialogue?.line?.id)
            compose.runOnIdle {
                runtime.advanceDialogue()
                services.sessionStore.setRoom("astra_quarters")
            }
            val quarters = withTimeout(10000) { runtime.uiState.first { it.currentRoom?.id == "astra_quarters" } }
            fun selectZeke() {
                runtime.onActionSelected(quarters.actions.single { it.name == "crew downtime" })
                runtime.selectAstraFacilityEntry("astra_private_2_zeke")
            }
            compose.runOnIdle { selectZeke() }
            assertEquals("Nova", runtime.uiState.value.activeDialogue?.line?.speaker)
            assertNotEquals(true, services.sessionStore.state.value.roomStates["astra_quarters"]?.get("astra_private_2_zeke"))
            compose.runOnIdle { runtime.advanceDialogue() }
            assertEquals("Zeke", runtime.uiState.value.activeDialogue?.line?.speaker)
            compose.runOnIdle { runtime.advanceDialogue() }
            assertEquals(true, services.sessionStore.state.value.roomStates["astra_quarters"]?.get("astra_private_2_zeke"))

            compose.runOnIdle { services.sessionStore.setRoom("astra_bridge") }
            val bridge = withTimeout(10000) { runtime.uiState.first { it.currentRoom?.id == "astra_bridge" } }
            val chime = bridge.actions.single { it.name == "Chime" }
            compose.runOnIdle { runtime.onActionSelected(chime) }
            assertEquals("astra_chime_listen", runtime.uiState.value.activeDialogue?.line?.id)
            compose.runOnIdle {
                runtime.advanceDialogue()
                services.sessionStore.setMilestone("ms_w6_elara_voice_isolated")
                runtime.onActionSelected(chime)
            }
            assertEquals("astra_chime_elara", runtime.uiState.value.activeDialogue?.line?.id)
        } finally { services.close(); directory.deleteRecursively() }
    }
}
