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
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.feature.exploration.presentation.resolveRoomBackground
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import java.io.File

class World2RoomArtGameplayTest {
    @get:Rule val compose = createComposeRule()

    @Test fun worldTwoReplacementRoomsRenderInExploration() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val services = compose.runOnUiThread { AppServices(IsolatedProgressionContext(context), true) }
        lateinit var vm: ExplorationViewModel
        try {
            runBlocking { services.userSettingsStore.setTutorialsEnabled(false) }
            compose.runOnUiThread {
                services.sessionStore.restore(GameSessionState(
                    worldId = "world_2", hubId = "hub_3_sector9", roomId = "sector9_crash_site",
                    playerId = "nova", partyMembers = listOf("nova", "zeke"),
                    completedMilestones = setOf("ms_w1_mq05_complete", "ms_w2_mq01_complete")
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
            val output = File(context.getExternalFilesDir(null), "world2-room-art-gameplay").apply { mkdirs() }
            fun capture(name: String) {
                repeat(12) {
                    compose.mainClock.advanceTimeBy(180)
                    android.os.SystemClock.sleep(55)
                }
                instrumentation.waitForIdleSync()
                val image = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
                File(output, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
                image.recycle()
            }
            fun awaitArt(room: String, file: String) = compose.waitUntil(15_000) {
                val ui = runtime.uiState.value
                ui.currentRoom?.id == room && resolveRoomBackground(ui)?.endsWith("/$file") == true
            }

            awaitArt("sector9_crash_site", "crash_site.webp")
            capture("01-crash-site")
            instrumentation.runOnMainSync { runtime.travel("north") }
            awaitArt("sector9_pod_interior", "pod_interior_revised.webp")
            capture("02-pod-interior")
            instrumentation.runOnMainSync { runtime.travel("south") }
            awaitArt("sector9_crash_site", "crash_site.webp")
            instrumentation.runOnMainSync { services.sessionStore.setRoom("sector9_landing_drop") }
            awaitArt("sector9_landing_drop", "landing_drop_revised.webp")
            capture("03-landing-drop")
            instrumentation.runOnMainSync { services.sessionStore.setRoom("sector9_beach_cave") }
            awaitArt("sector9_beach_cave", "beach_cave_revised.webp")
            capture("04-beach-cave")

            val remainingRooms = mapOf(
                "sector9_landing_perimeter" to "landing_perimeter_revised.webp",
                "sector9_stream_wetlands" to "stream_wetlands_revised.webp",
                "sector9_stream_falls" to "stream_falls_revised.webp",
                "sector9_beach_grotto" to "beach_grotto_revised.webp",
                "sector9_canopy" to "resonant_canopy_revised.webp",
                "sector9_wilds_nest" to "wilds_nest_revised.webp",
                "sector9_ridge_plateau" to "ridge_plateau_revised.webp",
                "sector9_archive_secret_stash" to "archive_secret_stash_revised.webp",
                "sector9_vents_gantry" to "vents_gantry_revised.webp",
                "sector9_gate_emitter_left" to "gate_emitter_left_revised.webp",
                "sector9_gate_emitter_right" to "gate_emitter_right_revised.webp",
            )
            for ((room, art) in remainingRooms) {
                instrumentation.runOnMainSync { services.sessionStore.setRoom(room) }
                awaitArt(room, art)
                capture(room)
            }
        } finally {
            compose.runOnUiThread { runCatching { vm.runtime.close() }; services.release() }
        }
    }
}
