package com.example.starborn

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import org.junit.Assert.assertEquals
import com.example.starborn.domain.session.GameSessionPersistence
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

    @Test fun capturesPlayableCutterBreaker() = withLiveBreaker {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val output = File(context.getExternalFilesDir(null), "cinematic-art").apply { mkdirs() }
        val image = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        File(output, "cutter-breaker-hold.png").outputStream().use {
            image.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        image.recycle()

        val lever = compose.onNodeWithContentDescription("Red lever. Cut bench power")
        lever.performTouchInput { swipeDown(startY = height * .2f, endY = height * .47f) }
        compose.mainClock.advanceTimeBy(300)
        compose.waitForIdle()
        lever.assertIsDisplayed().performTouchInput { swipeDown(startY = height * .15f, endY = height * 1.15f) }
    }

    @Test fun tappingThePaintedGripCutsPower() = withLiveBreaker {
        compose.onNodeWithContentDescription("Red lever. Cut bench power").performTouchInput {
            click(percentOffset(.68f, .2f))
        }
    }

    @Test fun benchPowerButtonWorksWithReducedEffects() = withLiveBreaker(reduced = true) {
        compose.onNodeWithText("Cut bench power").performClick()
    }

    private fun withLiveBreaker(reduced: Boolean = false, interact: () -> Unit) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = IsolatedProgressionContext(ApplicationProvider.getApplicationContext<Context>())
        val directory = File(context.filesDir, "datastore").apply { mkdirs() }
        val slot = "game_session_slot6.pb"
        instrumentation.context.assets.open("opening196/$slot").use { source ->
            File(directory, slot).outputStream().use { source.copyTo(it) }
        }
        val saved = requireNotNull(runBlocking { GameSessionPersistence(directory).readSlot(6) })
        val services = compose.runOnUiThread { AppServices(context, true) }
        lateinit var vm: ExplorationViewModel
        try {
            runBlocking {
                services.userSettingsStore.setTutorialsEnabled(false)
                services.userSettingsStore.setScreenshakeDisabled(reduced)
                services.userSettingsStore.setFlashesDisabled(reduced)
            }
            compose.runOnUiThread {
                services.sessionStore.restore(saved)
                vm = ExplorationViewModelFactory(services).create(ExplorationViewModel::class.java)
            }
            compose.waitUntil(15_000) {
                val ui = vm.uiState.value
                resolveRoomBackground(ui.currentRoom, ui.roomState, ui.completedMilestones)
                    ?.endsWith("w1_cutter_surge_arc_v1_workshop.webp") == true
            }
            // This is a live room with continuous environmental animation.
            compose.mainClock.autoAdvance = false
            compose.setContent {
                StarbornTheme {
                    ExplorationScreen(vm, services.audioCuePlayer, services.uiEventBus, services.questPresentations, isTestSession = true)
                }
            }
            compose.mainClock.advanceTimeBy(1_500)
            compose.waitForIdle()
            instrumentation.waitForIdleSync()
            compose.onNodeWithText("Nova! The red lever!").assertIsDisplayed()
            compose.onNodeWithText("Pull down or tap").assertDoesNotExist()
            compose.onNodeWithText("Cut bench power").assertIsDisplayed().assertHasClickAction()
            compose.onNodeWithContentDescription("Red lever. Cut bench power").assertIsDisplayed().assertHasClickAction()
            interact()
            compose.mainClock.advanceTimeBy(300)
            compose.waitUntil(5_000) { vm.uiState.value.cinematic?.sceneId == "scene_cutter_surge" }
        } finally {
            compose.runOnUiThread { runCatching { vm.runtime.close() }; services.release() }
        }
    }

    @Test fun stasisSealAndReleaseUseOppositeGestures() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = ApplicationProvider.getApplicationContext<Context>()
        lateinit var services: AppServices
        instrumentation.runOnMainSync { services = AppServices(IsolatedProgressionContext(context), true) }
        try {
            val frames = listOf("intro_prologue" to 5, "scene_w2_orion_awakening" to 1).map { (id, index) ->
                CinematicPlaybackManager.toUiState(
                    CinematicPlaybackState(requireNotNull(services.cinematicService.scene(id)), index),
                    resolveEmotePortrait = { _, _ -> null }, resolvePortraitKey = { null }
                )
            }
            val index = mutableStateOf(0)
            var advances = 0
            compose.mainClock.autoAdvance = false
            compose.setContent {
                StarbornTheme {
                    key(index.value) {
                        CinematicOverlay(frames[index.value], { advances++ }, disableFlashes = true, disableScreenshake = true)
                    }
                }
            }
            val folder = File(context.getExternalFilesDir(null), "cinematic-art").apply { mkdirs() }
            for (i in frames.indices) {
                compose.runOnIdle { index.value = i }
                compose.mainClock.advanceTimeBy(1600)
                compose.waitForIdle()
                instrumentation.waitForIdleSync()
                val image = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
                File(folder, "latch-$i.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
                image.recycle()
                compose.onRoot().performTouchInput { if (i == 0) swipeUp() else swipeDown() }
                compose.mainClock.advanceTimeBy(2000)
                compose.runOnIdle { assertEquals(i, advances) }
                compose.onRoot().performTouchInput { if (i == 0) swipeDown() else swipeUp() }
                compose.mainClock.advanceTimeBy(2500)
                compose.runOnIdle { assertEquals(i + 1, advances) }
            }
        } finally { instrumentation.runOnMainSync { services.release() } }
    }

    @Test fun capturesAuthoredStillsInPortrait() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = ApplicationProvider.getApplicationContext<Context>()
        lateinit var services: AppServices
        instrumentation.runOnMainSync { services = AppServices(IsolatedProgressionContext(context), true) }
        try {
            val frames = listOf(
                "scene_relic_sync" to 1, "scene_w4_rylos_spared" to 1, "scene_w5_anchor_stasis" to 2,
                "scene_w6_final_note" to 9, "scene_w6_final_note" to 10, "scene_w6_final_note" to 11,
                "scene_cutter_sweep" to 0, "scene_cutter_sweep" to 1, "scene_cutter_surge" to 1,
                "scene_w6_epilogue_credits" to 9, "scene_w6_epilogue_credits" to 15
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
                    // Retain the outgoing panel for the dissolve within a scene, as in play.
                    key(frame.value.sceneId) {
                        CinematicOverlay(frame.value, {}, disableFlashes = true)
                    }
                }
            }
            for (state in frames) {
                compose.runOnIdle { frame.value = state }
                // Allow layout and draw between clock advances. A single jump can
                // capture the outgoing image while the next panel is still decoding.
                repeat(5) {
                    compose.mainClock.advanceTimeBy(240)
                    compose.waitForIdle()
                }
                val image = compose.onRoot().captureToImage().asAndroidBitmap()
                File(output, "${state.sceneId}-${state.stepIndex}.png").outputStream().use {
                    image.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
                if (state.sceneId == "scene_w6_final_note" && state.stepIndex >= 10) {
                    // Look across the frame for Zeke’s blue sleeve. The prior shot
                    // shows the gold corridor and the clasped hands.
                    val crewVisible = (1..19).any { x ->
                        (8..12).any { y ->
                            val pixel = image.getPixel(image.width * x / 20, image.height * y / 20)
                            android.graphics.Color.blue(pixel) > android.graphics.Color.red(pixel) + 45
                        }
                    }
                    check(crewVisible) { "Missing crossing image at step ${state.stepIndex}" }
                }
                image.recycle()
            }
        } finally {
            instrumentation.runOnMainSync { services.release() }
        }
    }
}
