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

class World3RoomArtGameplayTest {
    @get:Rule val compose = createComposeRule()

    @Test fun worldThreeRoomArtRendersInExploration() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val services = compose.runOnUiThread { AppServices(IsolatedProgressionContext(context), true) }
        lateinit var vm: ExplorationViewModel
        try {
            runBlocking { services.userSettingsStore.setTutorialsEnabled(false) }
            compose.runOnUiThread {
                services.sessionStore.restore(GameSessionState(
                    worldId = "world_3", hubId = "hub_4_spire", roomId = "spire_sewers_landing",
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
            val output = File(context.getExternalFilesDir(null), "world3-room-art-gameplay").apply { mkdirs() }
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

            val spire = services.worldDataSource.loadRooms().filter { it.backgroundImage?.contains("/world_3/") == true }
            check(spire.size == 70)
            for (room in spire) {
                val options = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.assets.open(checkNotNull(room.backgroundImage)).use { android.graphics.BitmapFactory.decodeStream(it, null, options) }
                check(options.outWidth == 1215 && options.outHeight == 2160) { room.id }
            }
            awaitArt("spire_sewers_landing", "spire_sewers_landing.webp")
            for (id in listOf(
                "spire_sewers_passage",
                "spire_vent_output",
                "spire_safehouse_roof",
                "spire_backstreet_clinic",
                "spire_vent_output_scale_02",
                "spire_vent_output_scale_03",
                "spire_the_static_scale_02",
                "spire_sewers_scale_03",
                "spire_transit_plaza_scale_03",
                "spire_laundry_scale_03",
                "spire_skypark_scale_03",
                "spire_exec_lounge_scale_02",
                "spire_exec_lounge_scale_04",
                "spire_exec_lounge_scale_05",
                "spire_landing_pad_scale_01",
                "spire_landing_pad_scale_04",
                "spire_vip_private_booth",
            )) {
                instrumentation.runOnMainSync { services.sessionStore.setRoom(id) }
                val expected = checkNotNull(spire.single { it.id == id }.backgroundImage).substringAfterLast('/')
                awaitArt(id, expected)
                capture(id)
            }
        } finally {
            compose.runOnUiThread { runCatching { vm.runtime.close() }; services.release() }
        }
    }
}
