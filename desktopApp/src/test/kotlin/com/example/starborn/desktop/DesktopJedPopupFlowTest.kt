package com.example.starborn.desktop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAwtImage
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.example.starborn.desktop.ui.*
import com.example.starborn.debug.DebugSetpieceScenarios
import com.example.starborn.domain.audio.AudioCommand
import com.example.starborn.domain.model.GenericAction
import com.example.starborn.feature.exploration.presentation.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.nio.file.Files
import javax.imageio.ImageIO

@OptIn(ExperimentalTestApi::class)
class DesktopJedPopupFlowTest {
    @get:Rule val compose = createComposeRule()

    @Test fun jedBunkWorkshopRepairAndQuestHandoffKeepOneForegroundAtATime() {
        val directory = Files.createTempDirectory("starborn-jed-popups-").toFile()
        val s = DesktopAppServices(directory, RecordingAudioDriver())
        try {
            runBlocking { s.userSettingsStore.setTutorialsEnabled(true) }
            assertTrue(s.startDebugScenario("tut_npc_dialogue"))
            val base = s.sessionStore.state.value
            s.sessionStore.restore(base.copy(roomId = "pit_jed_bunk", activeQuests = setOf("w1_mq01"),
                trackedQuestId = "w1_mq01", completedQuests = emptySet(),
                completedMilestones = setOf("ms_w1_mq01_safety_fault_inspected"), completedEvents = emptySet(),
                questStageById = mapOf("w1_mq01" to "report_to_jed"),
                questTasksCompleted = mapOf("w1_mq01" to setOf("turn_on_bunk_light", "inspect_safety_fault", "leave_sleeping_level", "find_jed")),
                inventory = mapOf("mining_pistol" to 1, "nova_flux_liner" to 1),
                unlockedWeapons = setOf("mining_pistol"), unlockedArmors = setOf("nova_flux_liner"),
                equippedWeapons = mapOf("nova" to "mining_pistol"), equippedArmors = mapOf("nova" to "nova_flux_liner"),
                tutorialCompleted = emptySet(), tutorialSeen = emptySet()))
            s.inventoryService.restore(mapOf("mining_pistol" to 1, "nova_flux_liner" to 1))
            val runtime = s.exploration
            compose.waitUntil(10000) { runtime.uiState.value.currentRoom?.id == "pit_jed_bunk" && !runtime.uiState.value.isLoading }
            s.questPresentations.clear()
            s.promptManager.discardMatching { true }
            var fieldKitOpen by mutableStateOf(false)
            compose.setContent { DesktopStarbornTheme(s) {
                Box(Modifier.size(1280.dp, 800.dp)) {
                    if (fieldKitOpen) DesktopFieldKitScreen(s) { fieldKitOpen = false }
                    else DesktopExplorationScreen(s, {}, {}, { fieldKitOpen = true }, {}, {}, {})
                }
            } }
            fun capture(name: String) {
                val file = File("build/reports/jed-popup-flow/$name.png").apply { parentFile.mkdirs() }
                ImageIO.write(compose.onRoot().captureToImage().asAwtImage(), "png", file)
            }
            fun dialogue(expected: String, useKeyboard: Boolean = false) {
                compose.waitUntil(5000) { runtime.uiState.value.activeDialogue?.line?.id == expected }
                assertEquals(ExplorationNotice.NONE, explorationNotice(runtime.uiState.value))
                capture(expected)
                var lines = 0
                while (runtime.uiState.value.activeDialogue != null && lines++ < 20) {
                    assertEquals(ExplorationNotice.NONE, explorationNotice(runtime.uiState.value))
                    val choices = runtime.uiState.value.dialogueChoices
                    if (useKeyboard) {
                        val current = runtime.uiState.value.activeDialogue?.line?.id
                        val key = if (choices.isNotEmpty()) Key.One else Key.Enter
                        compose.waitUntil(5_000) {
                            if (runtime.uiState.value.activeDialogue?.line?.id == current) {
                                compose.onRoot().performKeyInput { pressKey(key) }
                            }
                            runtime.uiState.value.activeDialogue?.line?.id != current
                        }
                    } else if (choices.isNotEmpty()) {
                        compose.runOnIdle { runtime.onDialogueChoiceSelected(choices.first().id) }
                    } else {
                        compose.runOnIdle { runtime.advanceDialogue() }
                    }
                }
                assertTrue("Dialogue must finish", lines < 20)
            }
            // Acknowledge notices one at a time; never discard the rewards or tutorials under test.
            fun notices() {
                var steps = 0
                while (steps++ < 50) {
                    compose.waitForIdle()
                    val ui = runtime.uiState.value
                    when {
                        ui.activeDialogue != null -> error("Unexpected conversation ${ui.activeDialogue?.line?.id}")
                        ui.levelUpPrompt != null -> compose.runOnIdle { runtime.dismissLevelUpPrompt() }
                        ui.narrationPrompt != null -> compose.runOnIdle { runtime.dismissNarration() }
                        ui.eventAnnouncement != null -> compose.runOnIdle { runtime.dismissEventAnnouncement() }
                        ui.prompt != null -> compose.runOnIdle { runtime.dismissPrompt(ui.prompt?.id) }
                        s.questPresentations.important.isNotEmpty() -> compose.runOnIdle { s.questPresentations.dismissImportant() }
                        else -> return
                    }
                }
                error("Notices did not drain")
            }
            compose.runOnIdle { runtime.onNpcInteraction("jed") }
            dialogue("jed_w1_mq01_intro_1")
            assertTrue("ms_w1_mq01_jed_talked" in s.sessionStore.state.value.completedMilestones)
            val pistolId = s.itemRepository.findItem("mining_pistol")!!.id
            assertTrue("Starter pistol must be owned: ${s.sessionStore.state.value.unlockedWeapons}",
                pistolId in s.sessionStore.state.value.unlockedWeapons || s.inventoryService.hasItem(pistolId, 1))
            assertEquals(1, s.inventoryService.snapshot()["cryo_inductor"])
            assertEquals(2, s.inventoryService.snapshot()["scrap_metal"])
            capture("starter-kit-notices")
            notices()
            s.sessionStore.setMilestone("ms_w1_mq01_loader_cleared")
            s.sessionStore.setRoom("workshop_floor")
            compose.waitUntil(10000) { runtime.uiState.value.currentRoom?.id == "workshop_floor" }
            dialogue("jed_w1_mq01_workshop_brief_1")
            compose.waitUntil(5000) { runtime.uiState.value.isTinkeringTutorialActive }
            notices()
            compose.onNodeWithContentDescription("repair bench", ignoreCase = true, useUnmergedTree = true)
                .performMouseInput { click() }
            compose.waitUntil(5000) { fieldKitOpen }
            assertNull(runtime.uiState.value.activeDialogue)
            compose.onNodeWithTag("tinker-build").assertIsEnabled().performMouseInput { click() }
            compose.onNodeWithTag("tinkering-result").assertIsDisplayed()
            assertNull(runtime.uiState.value.activeDialogue)
            compose.onNodeWithText("Done").performMouseInput { click() }
            compose.waitUntil(5000) { !fieldKitOpen }
            dialogue("jed_w1_mq01_repair_done_1", useKeyboard = true)
            assertTrue("ms_w1_mq01_test_briefed" in s.sessionStore.state.value.completedMilestones)
            notices()
            fun action(event: String) {
                compose.runOnIdle {
                    val action = runtime.uiState.value.actions.filterIsInstance<GenericAction>().single { it.actionEvent == event }
                    runtime.onActionSelected(action)
                }
                compose.waitForIdle()
            }
            action("w1_mq01_cutter_surge")
            compose.waitUntil(5000) { runtime.uiState.value.activeDialogue?.line?.id == "w1_workshop_governor_choice" }
            compose.onNodeWithContentDescription("Factory limit. 88 percent of quota. 12 percent short.").assertIsDisplayed()
            capture("governor-forecast")
            // Hold the illustrated scene on screen while checking foreground ownership.
            compose.mainClock.autoAdvance = false
            compose.runOnIdle { runtime.onDialogueChoiceSelected("push_past_limit") }
            compose.mainClock.advanceTimeByFrame()
            compose.waitUntil(5000) { runtime.uiState.value.cinematic?.sceneId == "scene_cutter_sweep" }
            assertFalse("ms_w1_mq01_cutter_under_load" in s.sessionStore.state.value.completedMilestones)
            compose.mainClock.advanceTimeByFrame()
            compose.waitUntil(5000) {
                (s.audioDriver as RecordingAudioDriver).commands.any {
                    it is AudioCommand.Play && it.cueId == "sfx_w1_cutter_pass"
                }
            }
            compose.onNodeWithContentDescription("Skip cinematic").performSemanticsAction(SemanticsActions.OnClick)
            compose.mainClock.advanceTimeBy(180)
            assertEquals("scene_cutter_sweep", runtime.uiState.value.cinematic?.sceneId)
            compose.mainClock.autoAdvance = true
            compose.waitUntil(5000) {
                runtime.uiState.value.cinematic == null &&
                    runtime.uiState.value.actions.filterIsInstance<GenericAction>().any { it.actionEvent == "w1_mq01_cut_test_power" }
            }
            capture("cutter-breaker-hold")
            compose.mainClock.autoAdvance = false
            compose.onNodeWithContentDescription("Red lever. Cut bench power").performMouseInput { click() }
            compose.waitUntil(5000) { runtime.uiState.value.cinematic != null }
            compose.mainClock.advanceTimeByFrame()
            assertEquals(ExplorationNotice.NONE, explorationNotice(runtime.uiState.value))
            capture("cutter-surge")
            compose.runOnIdle { runtime.skipCinematic() }
            compose.mainClock.autoAdvance = true
            dialogue("jed_w1_mq02_handoff_1")
            assertTrue("w1_mq01" in s.sessionStore.state.value.completedQuests)
            assertTrue("w1_mq02" in s.sessionStore.state.value.activeQuests)
            assertEquals("w1_mq02", s.sessionStore.state.value.trackedQuestId)
            notices()
            assertNull(runtime.uiState.value.activeDialogue)
            assertNull(runtime.uiState.value.cinematic)
            assertFalse("Dismissing tutorials must not open menus", runtime.uiState.value.isMenuOverlayVisible)
            assertNull(runtime.uiState.value.skillTreeOverlay)
            assertTrue("All quest cards must be acknowledged", s.questPresentations.important.isEmpty())
            assertTrue("Completed quest must not replay old objective banners",
                s.questPresentations.updates.none { it.questId == "w1_mq01" })
            capture("after-wake-up-call")
        } finally { s.close(); directory.deleteRecursively() }
    }

    @Test fun cutterCommitsWithDownwardMouseDrag() = checkCutterInput {
        val lever = compose.onNodeWithContentDescription("Red lever. Cut bench power")
        lever.performMouseInput {
            moveTo(center)
            press()
            moveTo(center + Offset(0f, -65f), delayMillis = 200)
            release()
        }
        lever.assertIsDisplayed()
        lever.performMouseInput {
            moveTo(center)
            press()
            moveTo(center + Offset(0f, 100f), delayMillis = 250)
            release()
        }
    }

    @Test fun cutterCommitsWithEnter() = checkCutterInput {
        compose.onRoot().performKeyInput { pressKey(Key.Enter) }
    }

    private fun checkCutterInput(activate: () -> Unit) {
        val dir = Files.createTempDirectory("desktop-cutter-input-").toFile()
        val services = DesktopAppServices(dir, RecordingAudioDriver())
        try {
            assertTrue(services.startDebugScenario(DebugSetpieceScenarios.CUTTER))
            services.sessionStore.setMilestone("ms_w1_mq01_cutter_under_load")
            val runtime = services.exploration
            compose.setContent { DesktopStarbornTheme(services) {
                Box(Modifier.size(1100.dp, 700.dp)) {
                    DesktopExplorationScreen(services, {}, {}, {}, {}, {}, {})
                }
            } }
            compose.waitUntil(5_000) {
                compose.onAllNodesWithContentDescription("Red lever. Cut bench power").fetchSemanticsNodes().size == 1
            }
            compose.onNodeWithContentDescription("Red lever. Cut bench power").assertIsDisplayed()
            compose.mainClock.autoAdvance = false
            activate()
            compose.mainClock.advanceTimeByFrame()
            compose.waitUntil(5_000) { runtime.uiState.value.cinematic?.sceneId == "scene_cutter_surge" }
            assertTrue("w1_mq01_cut_test_power" in services.sessionStore.state.value.completedEvents)
        } finally {
            services.close()
            dir.deleteRecursively()
        }
    }
}
