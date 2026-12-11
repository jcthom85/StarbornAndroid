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

class DesktopWorld2RoomArtGameplayTest {
    @get:Rule val compose = createComposeRule()

    @OptIn(ExperimentalTestApi::class)
    @Test fun worldTwoReplacementRoomsRenderInExploration() {
        val directory = Files.createTempDirectory("starborn-world2-room-art-").toFile()
        val services = DesktopAppServices(directory)
        try {
            runBlocking { services.userSettingsStore.setTutorialsEnabled(false) }
            services.sessionStore.restore(GameSessionState(
                worldId = "world_2", hubId = "hub_3_sector9", roomId = "sector9_crash_site",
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
            val output = File("build/reports/desktop/world2-room-art-gameplay").apply { mkdirs() }
            fun capture(name: String) {
                var frame = compose.onRoot().captureToImage().asAwtImage()
                compose.waitUntil(5_000) {
                    frame = compose.onRoot().captureToImage().asAwtImage()
                    val art = frame.getRGB(frame.width / 2 - 24, frame.height / 3, 48, 24, null, 0, 48)
                    art.toSet().size > 45
                }
                ImageIO.write(frame, "png", File(output, "$name.png"))
            }
            fun awaitArt(room: String, path: String) = compose.waitUntil(15_000) {
                val ui = runtime.uiState.value
                ui.currentRoom?.id == room && resolveRoomBackground(ui) == path
            }

            awaitArt("sector9_crash_site", "images/rooms/world_2/upgraded/crash_site.webp")
            capture("01-crash-site")
            compose.runOnIdle { runtime.travel("north") }
            awaitArt("sector9_pod_interior", "images/rooms/world_2/upgraded/pod_interior.webp")
            capture("02-pod-interior")
            compose.runOnIdle { runtime.travel("south") }
            awaitArt("sector9_crash_site", "images/rooms/world_2/upgraded/crash_site.webp")
            compose.runOnIdle { services.sessionStore.setRoom("sector9_landing_drop") }
            awaitArt("sector9_landing_drop", "images/rooms/world_2/landing_drop_revised.webp")
            capture("03-landing-drop")
            compose.runOnIdle { services.sessionStore.setRoom("sector9_beach_cave") }
            awaitArt("sector9_beach_cave", "images/rooms/world_2/upgraded/beach_cave.webp")
            capture("04-beach-cave")

            val remainingRooms = mapOf(
                "sector9_landing_perimeter" to "images/rooms/world_2/landing_perimeter_revised.webp",
                "sector9_stream_wetlands" to "images/rooms/world_2/upgraded/stream_wetlands.webp",
                "sector9_stream_falls" to "images/rooms/world_2/upgraded/stream_falls.webp",
                "sector9_beach_grotto" to "images/rooms/world_2/upgraded/beach_grotto.webp",
                "sector9_canopy" to "images/rooms/world_2/upgraded/resonant_canopy.webp",
                "sector9_wilds_nest" to "images/rooms/world_2/upgraded/wilds_nest.webp",
                "sector9_ridge_plateau" to "images/rooms/world_2/upgraded/ridge_plateau.webp",
                "sector9_archive_secret_stash" to "images/rooms/world_2/upgraded/archive_secret_stash.webp",
                "sector9_vents_gantry" to "images/rooms/world_2/upgraded/vents_gantry.webp",
                "sector9_gate_emitter_left" to "images/rooms/world_2/upgraded/gate_emitter_left.webp",
                "sector9_gate_emitter_right" to "images/rooms/world_2/upgraded/gate_emitter_right.webp",
            )
            for ((room, art) in remainingRooms) {
                compose.runOnIdle { services.sessionStore.setRoom(room) }
                awaitArt(room, art)
                capture(room)
            }
        } finally {
            services.close()
            directory.deleteRecursively()
        }
    }
}
