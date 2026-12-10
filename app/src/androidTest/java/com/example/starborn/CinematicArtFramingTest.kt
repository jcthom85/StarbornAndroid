package com.example.starborn

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.feature.exploration.presentation.resolveRoomBackground
import com.example.starborn.feature.exploration.ui.ExplorationScreen
import com.example.starborn.feature.exploration.viewmodel.ExplorationViewModel
import com.example.starborn.feature.exploration.viewmodel.ExplorationViewModelFactory
import kotlinx.coroutines.runBlocking
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.example.starborn.di.AppServices
import com.example.starborn.domain.cinematic.CinematicPlaybackState
import com.example.starborn.feature.exploration.ui.CinematicOverlay
import com.example.starborn.feature.exploration.viewmodel.helpers.CinematicPlaybackManager
import com.example.starborn.ui.theme.StarbornTheme
import org.junit.Rule
import org.junit.Test
import java.io.File

class CinematicArtFramingTest {
    @get:Rule val compose = createComposeRule()

    @Test fun capturesPlayableCutterBreaker() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val services = compose.runOnUiThread { AppServices(IsolatedProgressionContext(context), true) }
        lateinit var vm: ExplorationViewModel
        try {
            runBlocking { services.userSettingsStore.setTutorialsEnabled(false) }
            compose.runOnUiThread {
                services.sessionStore.restore(GameSessionState(
                    worldId = "world_1", hubId = "hub_1_homestead", roomId = "workshop_floor",
                    playerId = "nova", partyMembers = listOf("nova"), activeQuests = setOf("w1_mq01"),
                    questStageById = mapOf("w1_mq01" to "test_cutter"),
                    completedMilestones = setOf("ms_w1_mq01_cutter_under_load", "ms_w1_mq01_loader_cleared")
                ))
                vm = ExplorationViewModelFactory(services).create(ExplorationViewModel::class.java)
            }
            compose.waitUntil(15_000) {
                val ui = vm.uiState.value
                resolveRoomBackground(ui.currentRoom, ui.roomState, ui.completedMilestones)
                    ?.endsWith("w1_cutter_surge_arc_v1_workshop.webp") == true
            }
            compose.setContent {
                StarbornTheme {
                    ExplorationScreen(vm, services.audioCuePlayer, services.uiEventBus, services.questPresentations, isTestSession = true)
                }
            }
            compose.waitForIdle()
            instrumentation.waitForIdleSync()
            val output = File(context.getExternalFilesDir(null), "cinematic-art").apply { mkdirs() }
            val image = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
            File(output, "cutter-breaker-hold.png").outputStream().use {
                image.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            image.recycle()
        } finally {
            compose.runOnUiThread { runCatching { vm.runtime.close() }; services.release() }
        }
    }

    @Test fun capturesAuthoredStillsInPortrait() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = ApplicationProvider.getApplicationContext<Context>()
        lateinit var services: AppServices
        instrumentation.runOnMainSync { services = AppServices(IsolatedProgressionContext(context), true) }
        try {
            val frames = listOf(
                "scene_relic_sync" to 1, "scene_w4_rylos_spared" to 1, "scene_w5_anchor_stasis" to 2,
                "scene_w6_final_note" to 9, "scene_w6_final_note" to 10,
                "scene_cutter_sweep" to 0, "scene_cutter_sweep" to 1, "scene_cutter_surge" to 1
            ).map { (id, index) ->
                val scene = requireNotNull(services.cinematicService.scene(id))
                CinematicPlaybackManager.toUiState(
                    CinematicPlaybackState(scene, index),
                    resolveEmotePortrait = { _, _ -> null },
                    resolvePortraitKey = { null }
                )
            }
            val frame = mutableStateOf(frames.first())
            val output = File(context.getExternalFilesDir(null), "cinematic-art").apply { mkdirs() }
            compose.mainClock.autoAdvance = false
            compose.setContent {
                StarbornTheme {
                    key(frame.value.sceneId, frame.value.stepIndex) {
                        CinematicOverlay(frame.value, {}, disableFlashes = true)
                    }
                }
            }
            for (state in frames) {
                compose.runOnIdle { frame.value = state }
                compose.mainClock.advanceTimeByFrame()
                compose.mainClock.advanceTimeBy(1450)
                compose.waitForIdle()
                instrumentation.waitForIdleSync()
                val image = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
                File(output, "${state.sceneId}-${state.stepIndex}.png").outputStream().use {
                    image.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
                image.recycle()
            }
        } finally {
            instrumentation.runOnMainSync { services.release() }
        }
    }
}
