package com.example.starborn

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.example.starborn.di.AppServices
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.feature.exploration.presentation.resolveRoomBackground
import com.example.starborn.feature.exploration.ui.ExplorationScreen
import com.example.starborn.feature.exploration.viewmodel.ExplorationViewModel
import com.example.starborn.feature.exploration.viewmodel.ExplorationViewModelFactory
import com.example.starborn.ui.theme.StarbornTheme
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import java.io.File

class World4RoomArtGameplayTest {
    @get:Rule val compose = createComposeRule()

    @Test fun worldFourAndWorldOneFixRoomArtRendersInExploration() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val services = compose.runOnUiThread { AppServices(IsolatedProgressionContext(context), true) }
        lateinit var vm: ExplorationViewModel
        try {
            runBlocking { services.userSettingsStore.setTutorialsEnabled(false) }
            compose.runOnUiThread {
                services.sessionStore.restore(
                    GameSessionState(
                        worldId = "world_4",
                        hubId = "hub_5_foundry",
                        roomId = "foundry_slag_landing",
                        playerId = "nova",
                        partyMembers = listOf("nova", "zeke", "orion", "gh0st"),
                        completedMilestones = setOf("ms_w1_mq05_complete", "ms_w2_mq01_complete", "ms_w3_mq05_complete")
                    )
                )
                vm = ExplorationViewModelFactory(services).create(ExplorationViewModel::class.java)
            }
            val runtime = vm.runtime
            compose.mainClock.autoAdvance = false
            compose.setContent {
                StarbornTheme {
                    ExplorationScreen(
                        vm,
                        services.audioCuePlayer,
                        services.uiEventBus,
                        services.questPresentations,
                        isTestSession = true
                    )
                }
            }
            val output = File(context.getExternalFilesDir(null), "world4-room-art-gameplay").apply { mkdirs() }
            fun capture(name: String) {
                repeat(10) {
                    compose.mainClock.advanceTimeBy(180)
                    android.os.SystemClock.sleep(50)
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

            val allRooms = services.worldDataSource.loadRooms()
            val foundry = allRooms.filter { it.backgroundImage?.contains("/world_4/") == true }
            check(foundry.size == 62) { "Expected 62 Foundry rooms, found ${foundry.size}" }
            val fixedW1 = allRooms.filter { it.id in setOf("pit_kitchen", "echo_heart") }
            check(fixedW1.size == 2) { "Expected pit_kitchen and echo_heart" }
            for (room in foundry + fixedW1) {
                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.assets.open(checkNotNull(room.backgroundImage)).use { BitmapFactory.decodeStream(it, null, options) }
                check(options.outWidth == 1215 && options.outHeight == 2160) {
                    "${room.id} expected 1215x2160, got ${options.outWidth}x${options.outHeight}"
                }
            }

            awaitArt("foundry_slag_landing", "foundry_slag_landing.webp")
            capture("foundry_slag_landing")
            for (id in listOf(
                "foundry_cooling_springs",
                "foundry_lava_tube_bypass",
                "foundry_cooling_springs_scale_final",
                "foundry_pipe_gallery",
                "foundry_crucible_arena"
            )) {
                instrumentation.runOnMainSync { services.sessionStore.setRoom(id) }
                val expected = checkNotNull(foundry.single { it.id == id }.backgroundImage).substringAfterLast('/')
                awaitArt(id, expected)
                capture(id)
            }
            for (id in listOf("pit_kitchen", "echo_heart")) {
                instrumentation.runOnMainSync {
                    services.sessionStore.restore(
                        services.sessionStore.state.value.copy(
                            worldId = "world_1",
                            hubId = "hub_1_homestead",
                            roomId = id
                        )
                    )
                }
                val expected = checkNotNull(fixedW1.single { it.id == id }.backgroundImage).substringAfterLast('/')
                awaitArt(id, expected)
                capture(id)
            }
        } finally {
            compose.runOnUiThread { runCatching { vm.runtime.close() }; services.release() }
        }
    }
}
