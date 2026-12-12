package com.example.starborn.desktop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAwtImage
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.example.starborn.desktop.ui.DesktopExplorationScreen
import com.example.starborn.desktop.ui.DesktopStarbornTheme
import java.nio.file.Files
import javax.imageio.ImageIO
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.feature.exploration.presentation.resolveRoomBackground
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import java.io.File

class DesktopWorld3RoomArtGameplayTest {
    @get:Rule val compose = createComposeRule()

    @OptIn(ExperimentalTestApi::class)
    @Test fun worldThreeRoomArtRendersInExploration() {
        val directory = Files.createTempDirectory("starborn-world3-room-art-").toFile()
        val services = DesktopAppServices(directory)
        try {
            runBlocking { services.userSettingsStore.setTutorialsEnabled(false) }
            services.sessionStore.restore(GameSessionState(
                worldId = "world_3", hubId = "hub_4_spire", roomId = "spire_sewers_landing",
                playerId = "nova", partyMembers = listOf("nova", "zeke"),
                completedMilestones = setOf("ms_w1_mq05_complete", "ms_w2_mq01_complete")
            ))

            val runtime = services.exploration
            compose.setContent {
                DesktopStarbornTheme(services) {
                    Box(Modifier.requiredSize(960.dp, 540.dp)) {
                        DesktopExplorationScreen(services, {}, {}, {}, {}, {}, {})
                    }
                }
            }
            val output = File("build/reports/desktop/world3-room-art-gameplay").apply { mkdirs() }
            fun capture(name: String) {
                var frame = compose.onRoot().captureToImage().asAwtImage()
                compose.waitUntil(5_000) {
                    frame = compose.onRoot().captureToImage().asAwtImage()
                    val art = frame.getRGB(frame.width / 2 - 24, frame.height / 3, 48, 24, null, 0, 48)
                    art.toSet().size > 45
                }
                ImageIO.write(frame, "png", File(output, "$name.png"))
            }
            fun awaitArt(room: String, file: String) = compose.waitUntil(15_000) {
                val ui = runtime.uiState.value
                ui.currentRoom?.id == room && resolveRoomBackground(ui)?.endsWith("/$file") == true
            }

            val spire = services.worldDataSource.loadRooms().filter { it.backgroundImage?.contains("/world_3/") == true }
            check(spire.size == 70)
            for (room in spire) {
                val path = checkNotNull(room.backgroundImage).replace("images/rooms/", "images/desktop/rooms/")
                val image = checkNotNull(services.assetProvider.open(path)).use { androidx.compose.ui.res.loadImageBitmap(it) }
                check(image.width == 3840 && image.height == 2160) { room.id }
            }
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
                compose.runOnIdle { services.sessionStore.setRoom(id) }
                val expected = checkNotNull(spire.single { it.id == id }.backgroundImage).substringAfterLast('/')
                awaitArt(id, expected)
                capture(id)
            }
        } finally {
            services.close()
            directory.deleteRecursively()
        }
    }
}
