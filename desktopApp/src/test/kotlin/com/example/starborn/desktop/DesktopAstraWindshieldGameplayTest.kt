package com.example.starborn.desktop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAwtImage
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.example.starborn.desktop.ui.DesktopExplorationScreen
import com.example.starborn.desktop.ui.DesktopStarbornTheme
import java.nio.file.Files
import javax.imageio.ImageIO
import com.example.starborn.domain.model.GenericAction
import com.example.starborn.domain.session.AstraTravel
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.feature.exploration.presentation.resolveRoomBackground
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

class DesktopAstraWindshieldGameplayTest {
    @get:Rule val compose = createComposeRule()

    @OptIn(ExperimentalTestApi::class)
    @Test fun boardingTransitReloadAndScriptedBridgeArt() {
        val directory = Files.createTempDirectory("starborn-astra-windshield-").toFile()
        val services = DesktopAppServices(directory)
        try {
            runBlocking { services.userSettingsStore.setTutorialsEnabled(false) }
            services.sessionStore.restore(GameSessionState(
                worldId = "world_2", hubId = "hub_4_facility", roomId = "sector9_hangar_bay",
                playerId = "nova", partyMembers = listOf("nova", "zeke", "gh0st", "orion"),
                activeQuests = setOf("w2_mq05"), trackedQuestId = "w2_mq05",
                questTasksCompleted = mapOf("w2_mq05" to setOf("reboot_bridge_relic")),
                completedMilestones = setOf("ms_w2_astra_inspected", "ms_w2_bridge_installed")
            ))

            val runtime = services.exploration
            compose.setContent {
                DesktopStarbornTheme(services) {
                    Box(Modifier.requiredSize(960.dp, 540.dp)) {
                        DesktopExplorationScreen(services, {}, {}, {}, {}, {}, {})
                    }
                }
            }
            val output = File("build/reports/desktop/astra-window-gameplay").apply { mkdirs() }
            fun capture(name: String) {
                var frame = compose.onRoot().captureToImage().asAwtImage()
                compose.waitUntil(5_000) {
                    frame = compose.onRoot().captureToImage().asAwtImage()
                    val art = frame.getRGB(frame.width / 2 - 24, frame.height / 3, 48, 24, null, 0, 48)
                    art.toSet().size > 45
                }
                ImageIO.write(frame, "png", File(output, "$name.png"))
            }
            fun awaitRoom(id: String) = compose.waitUntil(15_000) { runtime.uiState.value.currentRoom?.id == id }
            fun awaitArt(file: String) = compose.waitUntil(15_000) {
                resolveRoomBackground(runtime.uiState.value)?.endsWith("/$file") == true
            }
            fun action(event: String) = compose.runOnIdle {
                val action = runtime.uiState.value.actions.filterIsInstance<GenericAction>().single { it.actionEvent == event }
                runtime.onActionSelected(action)
            }

            awaitRoom("sector9_hangar_bay")
            action("w2_mq05_launch")
            awaitRoom("astra_cargo_bay")
            compose.runOnIdle { runtime.dismissNarration(); runtime.dismissPrompt(runtime.uiState.value.prompt?.id) }
            compose.runOnIdle { runtime.travel("east") }
            awaitRoom("astra_common_room")
            awaitArt("common_room_privacy.webp")
            capture("01-common-room")
            compose.runOnIdle { runtime.travel("north") }
            awaitRoom("astra_bridge")
            awaitArt("bridge_sector9.webp")
            assertEquals("sector9_hangar_bay", services.sessionStore.state.value.astraReturnRoomId)
            capture("02-boarded-sector9")
            assertTrue(runBlocking { runtime.saveGame(1) })

            compose.runOnIdle { services.sessionStore.setMilestone("ms_w2_mq05_complete") }
            val mines = AstraTravel.destinations.first()
            compose.runOnIdle { runtime.travelToWorldFromAstra(mines.worldId, mines.hubId, mines.roomId, mines.nodeId) }
            awaitArt("bridge_flight.webp")
            capture("03-in-transit")
            awaitArt("bridge_shutters.webp")
            assertEquals(mines.hubId, services.sessionStore.state.value.astraReturnHubId)
            compose.runOnIdle { runtime.dismissAstraNavConsole() }
            capture("04-regional-dock")

            compose.runOnIdle { runtime.loadGame(1) }
            awaitArt("bridge_sector9.webp")
            assertEquals("sector9_hangar_bay", services.sessionStore.state.value.astraReturnRoomId)
            capture("05-reloaded-sector9")

            compose.runOnIdle { services.sessionStore.setMilestone("ms_w2_astra_departure_in_flight") }
            awaitArt("w2_astra_bridge_override_v1.webp")
            capture("06-guidance-override")
            compose.runOnIdle { services.sessionStore.setMilestone("ms_w2_astra_departure_route_ready") }
            awaitArt("w2_astra_bridge_crew_v1.png")
            capture("07-scripted-route")
        } finally {
            services.close()
            directory.deleteRecursively()
        }
    }
}
