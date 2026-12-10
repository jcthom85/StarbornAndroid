package com.example.starborn

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.example.starborn.di.AppServices
import com.example.starborn.feature.exploration.ui.ExplorationScreen
import com.example.starborn.feature.exploration.viewmodel.ExplorationViewModel
import com.example.starborn.feature.exploration.viewmodel.ExplorationViewModelFactory
import com.example.starborn.ui.theme.StarbornTheme
import com.example.starborn.domain.model.GenericAction
import com.example.starborn.domain.session.AstraTravel
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.feature.exploration.presentation.resolveRoomBackground
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

class AstraWindshieldGameplayTest {
    @get:Rule val compose = createComposeRule()

    @Test fun boardingTransitReloadAndScriptedBridgeArt() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val services = compose.runOnUiThread { AppServices(IsolatedProgressionContext(context), true) }
        lateinit var vm: ExplorationViewModel
        try {
            runBlocking { services.userSettingsStore.setTutorialsEnabled(false) }
            compose.runOnUiThread {
                services.sessionStore.restore(GameSessionState(
                    worldId = "world_2", hubId = "hub_4_facility", roomId = "sector9_hangar_bay",
                    playerId = "nova", partyMembers = listOf("nova", "zeke", "gh0st", "orion"),
                    activeQuests = setOf("w2_mq05"), trackedQuestId = "w2_mq05",
                    questTasksCompleted = mapOf("w2_mq05" to setOf("reboot_bridge_relic")),
                    completedMilestones = setOf("ms_w2_astra_inspected", "ms_w2_bridge_installed")
                ))

                vm = ExplorationViewModelFactory(services).create(ExplorationViewModel::class.java)
            }
            val runtime = vm.runtime
            compose.mainClock.autoAdvance = false
            compose.setContent {
                StarbornTheme {
                    ExplorationScreen(vm, services.audioCuePlayer, services.uiEventBus, services.questPresentations, isTestSession = true)
                }
            }
            val output = File(context.getExternalFilesDir(null), "astra-window-gameplay").apply { mkdirs() }
            fun capture(name: String) {
                val frames = if (name == "03-in-transit") 5 else 12
                repeat(frames) {
                    compose.mainClock.advanceTimeBy(180)
                    android.os.SystemClock.sleep(55)
                }
                instrumentation.waitForIdleSync()
                val image = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
                File(output, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
                image.recycle()
            }
            fun awaitRoom(id: String) = compose.waitUntil(15_000) { runtime.uiState.value.currentRoom?.id == id }
            fun awaitArt(file: String) = compose.waitUntil(15_000) {
                resolveRoomBackground(runtime.uiState.value)?.endsWith("/$file") == true
            }
            fun action(event: String) = instrumentation.runOnMainSync {
                val action = runtime.uiState.value.actions.filterIsInstance<GenericAction>().single { it.actionEvent == event }
                runtime.onActionSelected(action)
            }

            awaitRoom("sector9_hangar_bay")
            action("w2_mq05_launch")
            awaitRoom("astra_cargo_bay")
            instrumentation.runOnMainSync { runtime.dismissNarration(); runtime.dismissPrompt(runtime.uiState.value.prompt?.id) }
            instrumentation.runOnMainSync { runtime.travel("east") }
            awaitRoom("astra_common_room")
            awaitArt("common_room_privacy.webp")
            capture("01-common-room")
            instrumentation.runOnMainSync { runtime.travel("north") }
            awaitRoom("astra_bridge")
            awaitArt("bridge_sector9.webp")
            assertEquals("sector9_hangar_bay", services.sessionStore.state.value.astraReturnRoomId)
            capture("02-boarded-sector9")
            assertTrue(runBlocking { runtime.saveGame(1) })

            instrumentation.runOnMainSync { services.sessionStore.setMilestone("ms_w2_mq05_complete") }
            val mines = AstraTravel.destinations.first()
            instrumentation.runOnMainSync { runtime.travelToWorldFromAstra(mines.worldId, mines.hubId, mines.roomId, mines.nodeId) }
            awaitArt("bridge_flight.webp")
            capture("03-in-transit")
            awaitArt("bridge_shutters.webp")
            assertEquals(mines.hubId, services.sessionStore.state.value.astraReturnHubId)
            instrumentation.runOnMainSync { runtime.dismissAstraNavConsole() }
            capture("04-regional-dock")

            instrumentation.runOnMainSync { runtime.loadGame(1) }
            compose.mainClock.advanceTimeBy(1_000)
            awaitArt("bridge_sector9.webp")
            assertEquals("sector9_hangar_bay", services.sessionStore.state.value.astraReturnRoomId)
            capture("05-reloaded-sector9")

            action("astra_nav_console")
            compose.waitUntil(10_000) { runtime.uiState.value.dialogueChoices.any { it.id == "depart" } }
            instrumentation.runOnMainSync { runtime.onDialogueChoiceSelected("depart") }
            compose.waitUntil(10_000) { runtime.uiState.value.cinematic?.sceneId == "scene_w2_astra_departure" }
            instrumentation.runOnMainSync { runtime.skipCinematic() }
            awaitArt("w2_astra_bridge_override_v1.webp")
            capture("06-guidance-override")
            action("w2_mq05_read_guidance")
            awaitArt("w2_astra_bridge_crew_v1.png")
            capture("07-scripted-route")
        } finally {
            compose.runOnUiThread { runCatching { vm.runtime.close() }; services.release() }
        }
    }
}
