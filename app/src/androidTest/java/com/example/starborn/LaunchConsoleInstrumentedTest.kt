package com.example.starborn

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import com.example.starborn.di.AppServices
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.feature.exploration.presentation.buildInlineActionPlan
import com.example.starborn.feature.exploration.ui.hud.RoomDescription
import com.example.starborn.feature.exploration.viewmodel.ExplorationViewModel
import com.example.starborn.feature.exploration.viewmodel.ExplorationViewModelFactory
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class LaunchConsoleInstrumentedTest {
    @get:Rule val compose = createComposeRule()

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
                MaterialTheme { RoomDescription(plan, plan.description, false, Color.White,
                    vm::onActionSelected, {}, {}, Color.Cyan) }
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
            compose.runOnIdle {
                val scene = requireNotNull(services.cinematicCoordinator.state.value).scene
                repeat(scene.steps.size) { vm.advanceCinematic() }
            }
            compose.waitUntil(5000) {
                val session = services.sessionStore.state.value
                session.roomId == "sector9_crash_site" && session.trackedQuestId == "w2_mq01" &&
                    "w1_mq05" in session.completedQuests && "scene_launch_crash" !in session.pendingEventCinematics
            }
        } finally {
            compose.runOnIdle { models.clear(); services.tutorialManager.cancelAllScheduled() }
        }
    }
}
