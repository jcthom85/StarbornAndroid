package com.example.starborn

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ApplicationProvider
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import com.example.starborn.di.AppServices
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.feature.exploration.presentation.buildInlineActionPlan
import com.example.starborn.feature.exploration.ui.CinematicOverlayHost
import com.example.starborn.feature.exploration.ui.hud.RoomDescription
import com.example.starborn.feature.exploration.viewmodel.ExplorationViewModel
import com.example.starborn.feature.exploration.viewmodel.ExplorationViewModelFactory
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class LaunchConsoleInstrumentedTest {
    @get:Rule val compose = createComposeRule()

    @Test fun cargoLiftRadioHoldReunitesNovaWithZekeBeforeUnlockingTheCheckpoint() {
        val services = AppServices(IsolatedProgressionContext(ApplicationProvider.getApplicationContext<Context>()))
        val models = ViewModelStore()
        lateinit var vm: ExplorationViewModel
        try {
            compose.runOnIdle {
                assertTrue(services.startDebugScenario("setpiece_lift_separation", allowInGameLaunch = true))
                vm = ViewModelProvider(models, ExplorationViewModelFactory(services))[ExplorationViewModel::class.java]
            }
            compose.waitUntil(30_000) { vm.uiState.value.currentRoom?.id == "launch_lift" }
            assertTrue("north" in vm.uiState.value.blockedDirections)
            compose.runOnIdle { vm.openQuestDetails("w1_mq04") }
            compose.waitUntil(5_000) { vm.uiState.value.questDetail != null }
            val preview = requireNotNull(vm.uiState.value.questDetail)
            assertTrue("Medkit" in preview.rewards)
            assertTrue("2 x Ration Pack" in preview.rewards)
            assertFalse("Jed’s Chime" in preview.rewards)
            compose.runOnIdle {
                vm.closeQuestDetails()
                vm.onNpcInteraction("Jed")
                assertEquals("jed_w1_mq04_sacrifice_1", vm.uiState.value.activeDialogue?.line?.id)
                // Follow the actual breakfast callback and make a farewell choice
                // before expecting the radio. The number of lines varies by route.
                for (step in 1..16) {
                    val state = vm.uiState.value
                    if (state.activeDialogue?.line?.id == "jed_w1_mq04_sacrifice_7") break
                    val choices = state.dialogueChoices
                    if (choices.isEmpty()) vm.advanceDialogue()
                    else vm.onDialogueChoiceSelected(choices.single { it.id == "jed_opt_farewell_return" }.id)
                }
                assertEquals("jed_w1_mq04_sacrifice_7", vm.uiState.value.activeDialogue?.line?.id)
                vm.advanceDialogue()
            }
            compose.setContent {
                MaterialTheme {
                    CinematicOverlayHost(vm.uiState.collectAsState().value.cinematic, vm::advanceCinematic)
                }
            }
            fun assertNoLiftRewards() {
                val prompts = services.promptManager.state.value
                assertTrue((listOfNotNull(prompts.current) + prompts.queue)
                    .none { it is com.example.starborn.domain.prompt.ItemGrantedPrompt })
                assertFalse("ghost_signal_cell" in services.inventoryService.snapshot())
            }
            fun readAndContinue(line: String) {
                compose.waitUntil(30_000) { compose.onAllNodes(hasText(line)).fetchSemanticsNodes().isNotEmpty() }
                assertNoLiftRewards()
                // Typewriter layout exposes the whole string while it is still appearing.
                compose.mainClock.advanceTimeBy(3_000)
                compose.onNodeWithContentDescription("Tap to continue cinematic").performClick()
            }
            val callZeke = "HOLD TO TRANSMIT"
            compose.waitUntil(30_000) { compose.onAllNodesWithContentDescription(callZeke).fetchSemanticsNodes().isNotEmpty() }
            assertFalse("w1_mq05" in services.sessionStore.state.value.activeQuests)
            assertEquals(listOf("nova"), services.sessionStore.state.value.partyMembers)
            assertTrue("north" in vm.uiState.value.blockedDirections)
            assertNoLiftRewards()
            val radio = compose.onNodeWithContentDescription(callZeke)
            radio.performTouchInput { down(center); up() }
            compose.waitForIdle()
            assertEquals(callZeke, vm.uiState.value.cinematic?.step?.interaction?.prompt)
            radio.performTouchInput { down(center) }
            compose.mainClock.advanceTimeBy(1_250)
            compose.onRoot().performTouchInput { up() }
            readAndContinue("I’m here. Look for my light.")
            assertEquals(listOf("nova"), services.sessionStore.state.value.partyMembers)
            readAndContinue("I heard the shutters. I’m sorry, Nova.")
            compose.waitUntil(15_000) { services.sessionStore.state.value.trackedQuestId == "w1_mq05" }
            assertEquals(listOf("nova", "zeke"), services.sessionStore.state.value.partyMembers)
            compose.waitUntil(5_000) { "north" !in vm.uiState.value.blockedDirections }
            assertEquals(1, services.inventoryService.snapshot()["ghost_signal_cell"])
            val prompts = services.promptManager.state.value
            val pickups = (listOfNotNull(prompts.current) + prompts.queue)
                .filterIsInstance<com.example.starborn.domain.prompt.ItemGrantedPrompt>()
            assertEquals(listOf("ghost_signal_cell" to 1, "medkit" to 1, "ration_pack" to 2),
                pickups.map { it.itemId to it.quantity })
            compose.runOnIdle { vm.openQuestDetails("w1_mq04") }
            compose.waitUntil(5_000) { vm.uiState.value.questDetail?.completed == true }
            assertTrue("Jed’s Chime" in requireNotNull(vm.uiState.value.questDetail).rewards)
        } finally {
            compose.runOnIdle { models.clear(); services.tutorialManager.cancelAllScheduled() }
        }
    }

    @Test fun earlyRenderedConsoleTapThenSpliceThenLaunch() {
        val services = AppServices(IsolatedProgressionContext(ApplicationProvider.getApplicationContext<Context>()))
        val models = ViewModelStore()
        lateinit var vm: ExplorationViewModel
        compose.runOnIdle {
            services.sessionStore.restore(GameSessionState(
                worldId = "world_1", hubId = "hub_2_logistics", roomId = "launch_pod",
                playerId = "nova", partyMembers = listOf("nova", "zeke"),
                activeQuests = setOf("w1_mq05"), questStageById = mapOf("w1_mq05" to "launch_pod"),
                completedMilestones = setOf("ms_w1_warden_defeated", "ms_w1_zeke_directed_to_pod"),
                inventory = mapOf("ghost_signal_cell" to 1)
            ))
            services.syncInventoryFromSession()
            vm = ViewModelProvider(models, ExplorationViewModelFactory(services))[ExplorationViewModel::class.java]
        }
        try {
            compose.waitUntil(30000) { vm.uiState.value.actions.any { it.name == "navigation console" } }
            val state = vm.uiState.value
            val room = requireNotNull(state.currentRoom)
            val plan = requireNotNull(buildInlineActionPlan(room.description, state.actions, state.actionHints, room))
            compose.setContent {
                MaterialTheme {
                    val cinematic = vm.uiState.collectAsState().value.cinematic
                    if (cinematic == null) {
                        RoomDescription(plan, plan.description, false, Color.White,
                            vm::onActionSelected, {}, {}, Color.Cyan)
                    } else {
                        CinematicOverlayHost(cinematic, vm::advanceCinematic)
                    }
                }
            }
            compose.onAllNodesWithContentDescription("navigation console")[0].performClick()
            compose.runOnIdle {
                assertFalse("w1_mq05_use_nav_console" in services.sessionStore.state.value.completedEvents)
                vm.onNpcInteraction("Zeke")
                assertEquals("zeke_w1_mq05_pod_core_1", vm.uiState.value.activeDialogue?.line?.id)
                repeat(5) { vm.advanceDialogue() }
                assertEquals("zeke_w1_mq05_pod_core_4", vm.uiState.value.activeDialogue?.line?.id)
                vm.advanceDialogue()
                assertTrue("ms_w1_chime_spliced" in services.sessionStore.state.value.completedMilestones)
                assertEquals(0, services.inventoryService.snapshot()["ghost_signal_cell"] ?: 0)
            }
            compose.onAllNodesWithContentDescription("navigation console")[0].performClick()
            compose.waitUntil(5000) { "scene_launch_crash" in services.sessionStore.state.value.pendingEventCinematics }
            compose.waitUntil(5000) { vm.uiState.value.cinematic?.sceneId == "scene_launch_crash" }
            for (opening in listOf("The capacitors fire.", "I’m pulling left.")) {
                compose.waitUntil(30_000) {
                    compose.onAllNodes(hasText(opening, substring = true)).fetchSemanticsNodes().isNotEmpty()
                }
                compose.mainClock.advanceTimeBy(3_000)
                compose.onNodeWithContentDescription("Tap to continue cinematic").performClick()
            }
            val brace = "HOLD TO BRACE WITH ZEKE"
            compose.waitUntil(30_000) { compose.onAllNodesWithContentDescription(brace).fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithContentDescription(brace).performSemanticsAction(SemanticsActions.OnClick)
            for (i in 1..8) {
                compose.waitForIdle()
                compose.mainClock.advanceTimeBy(1_000)
            }
            assertNull("Launch stopped on step " + vm.uiState.value.cinematic?.stepIndex, vm.uiState.value.cinematic)
            compose.waitUntil(30_000) {
                val session = services.sessionStore.state.value
                session.roomId == "sector9_crash_site" && session.trackedQuestId == "w2_mq01" &&
                    "w1_mq05" in session.completedQuests && "scene_launch_crash" !in session.pendingEventCinematics
            }
            compose.waitUntil(5_000) { vm.uiState.value.currentRoom?.id == "sector9_crash_site" }
            compose.runOnIdle {
                vm.onNpcInteraction("Zeke")
                assertEquals("zeke_w2_crash_1", vm.uiState.value.activeDialogue?.line?.id)
                repeat(3) { vm.advanceDialogue() }
                assertEquals("Nova", vm.uiState.value.activeDialogue?.line?.speaker)
                vm.advanceDialogue()
            }
            compose.waitUntil(5_000) {
                "check_on_zeke" in services.sessionStore.state.value.questTasksCompleted["w2_mq01"].orEmpty()
            }
        } finally {
            compose.runOnIdle { models.clear(); services.tutorialManager.cancelAllScheduled() }
        }
    }
}
