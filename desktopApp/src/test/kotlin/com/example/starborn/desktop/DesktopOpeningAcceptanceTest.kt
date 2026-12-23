package com.example.starborn.desktop

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.asAwtImage
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.input.key.Key
import com.example.starborn.desktop.ui.DesktopExplorationScreen
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.nio.file.Files
import java.io.File
import javax.imageio.ImageIO

class DesktopOpeningAcceptanceTest {
    @get:Rule val compose = createComposeRule()

    @Test @OptIn(ExperimentalTestApi::class) fun openingActionsDriveAuthoredProgressionAndPersistInventory() {
        val directory = Files.createTempDirectory("starborn-opening-").toFile()
        val services = DesktopAppServices(directory, RecordingAudioDriver())
        try {
            assertTrue(services.startNewGame())
            assertEquals(mapOf("mining_pistol" to 1, "nova_flux_liner" to 1), services.sessionStore.state.value.inventory)
            assertEquals("mining_pistol", services.sessionStore.state.value.equippedWeapons["nova"])
            assertEquals("nova_flux_liner", services.sessionStore.state.value.equippedArmors["nova"])
            // This is an interaction test, not real-time prologue playback. Prevent the software
            // renderer from auto-advancing the full illustrated sequence before setContent returns.
            compose.mainClock.autoAdvance = false
            compose.setContent { com.example.starborn.desktop.ui.DesktopStarbornTheme { DesktopExplorationScreen(services, {}, {}, {}, {}, {}, {}) } }
            compose.waitUntil(20_000) { !services.exploration.uiState.value.isLoading }
            clearPresentations(services)
            compose.mainClock.autoAdvance = true
            compose.onNodeWithContentDescription("Try the star projector").assertDoesNotExist()
            compose.onNodeWithContentDescription("bunk light", useUnmergedTree = true).performClick()
            compose.waitUntil(5_000) { services.sessionStore.state.value.roomStates["pit_nova_bunk"]?.get("light_on") == true }
            clearPresentations(services)
            val beforeProjector = services.sessionStore.state.value
            // Keep the text alternative, but use a real pointer event on the artwork.
            compose.onAllNodesWithContentDescription("star projector", useUnmergedTree = true)[0].assertExists()
            compose.onNodeWithContentDescription("Try the star projector").performMouseInput { click() }
            compose.waitUntil(5_000) { services.exploration.uiState.value.cinematic?.sceneId == "scene_w1_projector" }
            compose.waitUntil(5_000) { compose.onAllNodesWithText("Seven stars", substring = true).fetchSemanticsNodes().isNotEmpty() }
            val folder = File("build/reports/desktop/screenshots").apply { mkdirs() }
            ImageIO.write(compose.onRoot().captureToImage().asAwtImage(), "png", File(folder, "nova-projector.png"))
            clearPresentations(services)
            val afterProjector = services.sessionStore.state.value
            assertTrue("ms_w1_projector_seen" in afterProjector.completedMilestones)
            assertEquals(beforeProjector.inventory, afterProjector.inventory)
            assertEquals(beforeProjector.questTasksCompleted, afterProjector.questTasksCompleted)
            // The same scene remains reachable through the keyboard chooser after inspection.
            compose.onRoot().performKeyInput { pressKey(Key.Q) }
            compose.onNodeWithText("Room interactions").assertIsDisplayed()
            val slot = services.exploration.uiState.value.actions.indexOfFirst { it.name == "star projector" }
            val numbers = listOf(Key.One, Key.Two, Key.Three, Key.Four, Key.Five, Key.Six, Key.Seven, Key.Eight, Key.Nine)
            compose.onNodeWithTag("room-interaction-$slot").performKeyInput { pressKey(numbers[slot]) }
            compose.waitUntil(5_000) { services.exploration.uiState.value.cinematic?.sceneId == "scene_w1_projector" }
            clearPresentations(services)
            // Optional cargo-netting keepsake inspection is visible once lit, yet not required to exit.
            assertTrue(compose.onAllNodesWithContentDescription("cargo netting", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
            compose.onAllNodesWithContentDescription("door control panel", useUnmergedTree = true)[0].performClick()
            compose.waitUntil(5_000) { services.sessionStore.state.value.roomStates["pit_nova_bunk"]?.get("conduit_isolated") == true }
            clearPresentations(services)
            compose.onNodeWithTag("travel-west").performClick()
            val debugFolder = File("build/reports/desktop/screenshots").apply { mkdirs() }
            ImageIO.write(compose.onRoot().captureToImage().asAwtImage(), "png", File(debugFolder, "opening-exit-check.png"))
            compose.waitUntil(5_000) {
                compose.mainClock.advanceTimeBy(250)
                services.sessionStore.state.value.roomId == "pit_L2_corridor"
            }
            assertTrue("Authored quest progress must be recorded", services.sessionStore.state.value.completedMilestones.contains("ms_w1_mq01_safety_fault_inspected"))
            clearPresentations(services)
            services.inventoryService.addItem("medkit", 3)
            services.inventoryService.removeItem("medkit", 1)
            compose.onRoot().performKeyInput { pressKey(Key.F5) }
            compose.waitUntil(5_000) { services.saveManager.hasSave(-1) }
            assertEquals(2, services.saveManager.loadGame(-1)?.inventory?.get("medkit"))
            assertTrue(services.saveManager.saveGame(1, services.sessionStore.state.value))
            assertEquals(2, services.saveManager.loadGame(1)?.inventory?.get("medkit"))
            val screenshots = File("build/reports/desktop/screenshots").apply { mkdirs() }
            ImageIO.write(compose.onRoot().captureToImage().asAwtImage(), "png", File(screenshots, "opening-pod-row.png"))
        } finally { services.close(); directory.deleteRecursively() }
    }

    private fun clearPresentations(services: DesktopAppServices) {
        repeat(60) {
            compose.runOnIdle {
                val runtime = services.exploration
                val state = runtime.uiState.value
                when {
                    state.cinematic != null -> runtime.skipCinematic()
                    state.fadeOverlay != null -> runtime.onFadeOverlayFinished(state.fadeOverlay!!.id)
                    state.eventAnnouncement != null -> runtime.dismissEventAnnouncement()
                    state.narrationPrompt != null -> runtime.dismissNarration()
                    state.prompt != null -> runtime.dismissPrompt()
                }
            }
            compose.waitForIdle()
            val state = services.exploration.uiState.value
            if (state.cinematic == null && state.eventAnnouncement == null && state.narrationPrompt == null && state.prompt == null && !state.forceBlackScreen) return
            compose.mainClock.advanceTimeBy(250)
            Thread.sleep(50)
        }
        val state = services.exploration.uiState.value
        error("Opening presentations did not finish: cinematic=${state.cinematic?.sceneId}, fade=${state.fadeOverlay}, black=${state.forceBlackScreen}, narration=${state.narrationPrompt}, prompt=${state.prompt?.id}")
    }
}
