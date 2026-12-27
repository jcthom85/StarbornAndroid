package com.example.starborn.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAwtImage
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.desktop.ui.*
import com.example.starborn.domain.audio.AudioCommand
import com.example.starborn.domain.audio.AudioCueType
import com.example.starborn.feature.exploration.presentation.AstraCatalog
import com.example.starborn.feature.exploration.presentation.GreatFrontierPlaybackMode
import com.example.starborn.feature.exploration.viewmodel.ExplorationUiState
import com.example.starborn.feature.exploration.viewmodel.InventoryPreviewItemUi
import com.example.starborn.ui.vhs.GreatFrontierCrtMonitor
import com.example.starborn.ui.vhs.GreatFrontierScreeningDeckSurface
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.awt.image.BufferedImage
import java.io.File
import java.nio.file.Files
import javax.imageio.ImageIO

class DesktopAstraCatalogPresentationTest {
    @get:Rule val compose = createComposeRule()

    @Test fun simulationsDisplayOriginalTitlesDescriptionsAndFinalProgram() {
        val directory = Files.createTempDirectory("starborn-simulation-catalog-").toFile()
        val services = DesktopAppServices(directory)
        try {
            compose.setContent { DesktopStarbornTheme {
                DesktopRuntimeOverlays(services, services.exploration, ExplorationUiState(isSimulationDeckVisible = true, availableSimulations = AstraCatalog.simulations))
            } }
            val first = AstraCatalog.simulations.first()
            compose.onNodeWithText(first.title).assertExists()
            compose.onNodeWithText(first.description).assertExists()
            capture("simulation-original-catalog.png")
            val last = AstraCatalog.simulations.last()
            compose.onNode(hasScrollAction()).performScrollToNode(hasText(last.title))
            compose.onNodeWithText(last.title).assertExists()
            compose.onNodeWithText(last.description).assertExists()
        } finally { services.close(); directory.deleteRecursively() }
    }

    @Test fun unrecoveredTapesRemainMysteriousWithoutSpoilersAndRackIsUnCrushed() {
        val directory = Files.createTempDirectory("starborn-film-catalog-").toFile()
        val services = DesktopAppServices(directory)
        try {
            compose.setContent { DesktopStarbornTheme {
                DesktopRuntimeOverlays(services, services.exploration, ExplorationUiState(isTapeDeckVisible = true))
            } }
            compose.waitForIdle()
            compose.onNodeWithText("THE GREAT FRONTIER // FILM ARCHIVE").assertIsDisplayed()
            compose.onNodeWithText("0/10 REELS").assertIsDisplayed()

            // Unfound tapes stay mysterious: titles and pickup locations are never spoiled
            val firstFilm = AstraCatalog.filmPresentations.getValue("vhs_tape_01")
            compose.onNodeWithText(firstFilm.displayTitle).assertDoesNotExist()
            compose.onNodeWithText("Mining Pit - Supply Stash").assertDoesNotExist()
            compose.onNodeWithText(requireNotNull(services.itemRepository.findItem("vhs_tape_01")?.description)).assertDoesNotExist()
            compose.onAllNodesWithText("[Unrecovered Cassette]").onFirst().assertIsDisplayed()

            // Clicking a locked slot inspects it cleanly in Liner Notes without spoiling title/location
            compose.onNodeWithTag("vhs-rack-slot-vhs_tape_02").performClick()
            compose.onNodeWithText("REEL 02 // UNRECOVERED CASSETTE").assertIsDisplayed()
            compose.onNodeWithText(AstraCatalog.filmPresentations.getValue("vhs_tape_02").displayTitle).assertDoesNotExist()

            // Desktop 2-column booth leaves the cassette rack spacious (no vertical crush)
            val rackBounds = compose.onNodeWithTag("great-frontier-cassette-rack").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            assertTrue("Desktop cassette rack must have generous height (was ${rackBounds.height})", rackBounds.height >= 360f)

            capture("films-original-catalog.png")

            compose.onNodeWithTag("great-frontier-cassette-rack")
                .performScrollToNode(hasTestTag("vhs-rack-slot-vhs_tape_10"))
            compose.onNodeWithTag("vhs-rack-slot-vhs_tape_10").assertIsDisplayed()
        } finally { services.close(); directory.deleteRecursively() }
    }

    @Test fun screeningBoothRendersCustomCassettesAppalachianScenesTheaterAndPhonePortrait() {
        val directory = Files.createTempDirectory("starborn-vhs-screening-").toFile()
        val recordingAudio = RecordingAudioDriver()
        val services = DesktopAppServices(directory, audioDriverOverride = recordingAudio)
        try {
            // Verify controller audio ducking & playback mode progression (SINGLE, MARATHON, LOOP)
            compose.runOnIdle {
                services.sessionStore.restore(
                    services.sessionStore.state.value.copy(
                        worldId = "world_astra",
                        hubId = "hub_ship_astra",
                        roomId = "astra_simulation_deck",
                        inventory = mapOf("vhs_tape_04" to 1, "vhs_tape_05" to 1)
                    )
                )
                services.exploration.setExplorationVisible(true)
            }
            compose.waitForIdle()
            recordingAudio.commands.clear()
            compose.runOnIdle {
                services.exploration.playTapeTrack("vhs_tape_04", "gf_04_the_road_at_night")
            }
            compose.waitForIdle()
            assertEquals("vhs_tape_04", services.exploration.uiState.value.playingTapeId)
            assertTrue("vhs_tape_04" in services.exploration.uiState.value.screenedTapeIds)
            assertTrue(
                "Playing a VHS tape must duck room ambience to silence (0f) and play non-looping track (got ${recordingAudio.commands})",
                recordingAudio.commands.any { it is AudioCommand.Duck && it.type == AudioCueType.AMBIENT && it.gain == 0f } &&
                    recordingAudio.commands.any { it is AudioCommand.Play && it.cueId == "gf_04_the_road_at_night" && !it.loop }
            )

            // Pause restores ambience; resume re-ducks ambience to silence
            recordingAudio.commands.clear()
            compose.runOnIdle { services.exploration.setTapePaused(true) }
            compose.waitUntil(2_000) {
                recordingAudio.commands.any { it is AudioCommand.Restore && it.type == AudioCueType.AMBIENT }
            }
            assertTrue(services.exploration.uiState.value.isTapePaused)
            recordingAudio.commands.clear()
            compose.runOnIdle { services.exploration.setTapePaused(false) }
            compose.waitUntil(2_000) {
                recordingAudio.commands.any { it is AudioCommand.Duck && it.type == AudioCueType.AMBIENT && it.gain == 0f }
            }
            assertFalse(services.exploration.uiState.value.isTapePaused)

            // MARATHON mode advances to the next recovered reel, then auto-ejects after the final recovered reel
            compose.runOnIdle {
                services.exploration.setTapePlaybackMode(GreatFrontierPlaybackMode.MARATHON)
                services.exploration.onTapeTrackEnded("vhs_tape_04")
            }
            compose.waitForIdle()
            assertEquals("vhs_tape_05", services.exploration.uiState.value.playingTapeId)
            compose.runOnIdle { services.exploration.onTapeTrackEnded("vhs_tape_05") }
            compose.waitForIdle()
            assertNull("MARATHON should auto-eject after the last recovered reel finishes", services.exploration.uiState.value.playingTapeId)

            // SINGLE mode auto-ejects when the story finishes
            compose.runOnIdle {
                services.exploration.setTapePlaybackMode(GreatFrontierPlaybackMode.SINGLE)
                services.exploration.playTapeTrack("vhs_tape_05", "gf_05_the_black_city")
            }
            compose.waitForIdle()
            compose.runOnIdle { services.exploration.onTapeTrackEnded("vhs_tape_05") }
            compose.waitForIdle()
            assertNull(services.exploration.uiState.value.playingTapeId)

            // Visual Verification 1: Desktop 2-column Booth (mid-campaign 5/10 recovered, screening Film 04: The Road at Night)
            val partialOwned = setOf("vhs_tape_01", "vhs_tape_02", "vhs_tape_03", "vhs_tape_04", "vhs_tape_05")
            val partialInventory = partialOwned.map { id ->
                InventoryPreviewItemUi(id = id, name = id, quantity = 1, type = "key_item")
            }

            compose.mainClock.autoAdvance = false
            val overlayState = ExplorationUiState(
                isTapeDeckVisible = true,
                inventoryPreview = partialInventory,
                screenedTapeIds = setOf("vhs_tape_01", "vhs_tape_03", "vhs_tape_04"),
                playingTapeId = "vhs_tape_04",
                tapePlaybackMode = GreatFrontierPlaybackMode.SINGLE
            )
            compose.setContent {
                DesktopStarbornTheme {
                    DesktopRuntimeOverlays(services, services.exploration, overlayState)
                }
            }
            // Advance past tracking boot + 4.5s opening title slate so the Appalachian mountain highway picture is completely clear
            compose.mainClock.advanceTimeBy(6_200)
            compose.onNodeWithText("5/10 REELS").assertIsDisplayed()
            compose.onNodeWithText("DECK ACTIVE · REEL 04 · SP").assertIsDisplayed()
            compose.onNodeWithText("REEL 04 · The Road at Night").assertIsDisplayed()
            capture("vhs-desktop-booth-road-at-night.png")

            // Visual Verification 1B: Desktop Booth screening Film 08: The End of the Beginning (Blue Ridge sunset + cassette showcase)
            val reel08Owned = setOf("vhs_tape_01", "vhs_tape_04", "vhs_tape_05", "vhs_tape_07", "vhs_tape_08")
            val reel08State = ExplorationUiState(
                isTapeDeckVisible = true,
                inventoryPreview = reel08Owned.map { id -> InventoryPreviewItemUi(id = id, name = id, quantity = 1, type = "key_item") },
                screenedTapeIds = reel08Owned,
                playingTapeId = "vhs_tape_08",
                tapePlaybackMode = GreatFrontierPlaybackMode.SINGLE
            )
            compose.setContent {
                DesktopStarbornTheme {
                    DesktopRuntimeOverlays(services, services.exploration, reel08State)
                }
            }
            compose.mainClock.advanceTimeBy(6_200)
            compose.onNodeWithText("REEL 08 · The End of the Beginning").assertIsDisplayed()
            capture("vhs-desktop-booth-end-of-beginning.png")

            // Verify drag-to-scrub on progress scrubber updates playback position smoothly
            val scrubbedTargets = mutableListOf<Long>()
            compose.setContent {
                DesktopStarbornTheme {
                    Box(Modifier.size(640.dp, 520.dp)) {
                        GreatFrontierCrtMonitor(
                            playingTapeId = "vhs_tape_04",
                            positionMs = 30_000L,
                            durationMs = 240_000L,
                            onTogglePause = {},
                            onSeekTo = { scrubbedTargets += it },
                            onEject = {}
                        )
                    }
                }
            }
            compose.mainClock.advanceTimeBy(1_500)
            compose.onNodeWithTag("vhs-progress-scrubber").performTouchInput {
                down(Offset(width * 0.20f, height * 0.5f))
                moveTo(Offset(width * 0.75f, height * 0.5f))
                up()
            }
            assertTrue("Drag-to-scrub must emit seek positions across drag (got $scrubbedTargets)", scrubbedTargets.size >= 2 && scrubbedTargets.last() > 140_000L)

            // Visual Verification 2: Complete 10/10 Archive + Frameless Theater Mode with Auto-Hiding Chrome on Film 05: The Black City
            compose.setContent {
                DesktopStarbornTheme {
                    Box(Modifier.size(1024.dp, 768.dp)) {
                        GreatFrontierScreeningDeckSurface(
                            ownedTapeIds = AstraCatalog.films.map { it.first }.toSet(),
                            screenedTapeIds = AstraCatalog.films.map { it.first }.toSet(),
                            isCollectionComplete = true,
                            playingTapeId = "vhs_tape_05",
                            isPaused = false,
                            playbackMode = GreatFrontierPlaybackMode.MARATHON,
                            isTheaterMode = true,
                            cassettePainterFor = { path -> rememberDesktopAssetPainter(path, services.assetProvider) },
                            onPlayTrack = { _, _ -> },
                            onSetPaused = {},
                            onCyclePlaybackMode = {},
                            onStepAdjacentTape = {},
                            onTrackEnded = {},
                            onStopTrack = {},
                            onDismiss = {}
                        )
                    }
                }
            }
            compose.mainClock.advanceTimeBy(6_200)
            compose.onNodeWithText("10/10 REELS").assertIsDisplayed()
            compose.onNodeWithText("BOOTH").assertIsDisplayed()
            captureRoot("vhs-theater-black-city.png")

            // After idle timeout, Theater Mode chrome fades out into pure frameless dark cinema
            compose.mainClock.advanceTimeBy(3_000)
            compose.onNodeWithText("BOOTH").assertDoesNotExist()
            captureRoot("vhs-theater-black-city-immersed.png")

            // Tapping the CRT screen wakes the floating Theater controls immediately
            compose.onNodeWithTag("great-frontier-crt-screen").performClick()
            compose.mainClock.advanceTimeBy(350)
            compose.onNodeWithText("BOOTH").assertIsDisplayed()

            // Visual Verification 3: Narrow Phone Portrait (392x752) at 100% and 135% System Font Scale
            val film02 = AstraCatalog.filmPresentations.getValue("vhs_tape_02")
            for ((scale, suffix) in listOf(1.0f to "100", 1.35f to "135")) {
                compose.setContent {
                    val base = LocalDensity.current
                    CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale = scale)) {
                        DesktopStarbornTheme {
                            Box(Modifier.size(392.dp, 752.dp)) {
                                GreatFrontierScreeningDeckSurface(
                                    ownedTapeIds = partialOwned,
                                    screenedTapeIds = setOf("vhs_tape_01", "vhs_tape_02"),
                                    isCollectionComplete = false,
                                    playingTapeId = "vhs_tape_02",
                                    isPaused = false,
                                    playbackMode = GreatFrontierPlaybackMode.SINGLE,
                                    isTheaterMode = false,
                                    cassettePainterFor = { path -> rememberDesktopAssetPainter(path, services.assetProvider) },
                                    onPlayTrack = { _, _ -> },
                                    onSetPaused = {},
                                    onCyclePlaybackMode = {},
                                    onStepAdjacentTape = {},
                                    onTrackEnded = {},
                                    onStopTrack = {},
                                    onDismiss = {},
                                    testTag = "phone-vhs-deck-$suffix"
                                )
                            }
                        }
                    }
                }
                compose.mainClock.advanceTimeBy(6_200)
                compose.onNodeWithText("THE GREAT FRONTIER // FILM ARCHIVE").assertIsDisplayed()
                compose.onNodeWithText(film02.settingLine).assertIsDisplayed()
                val phoneRack = compose.onNodeWithTag("great-frontier-cassette-rack").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                val minRackHeight = if (scale > 1.2f) 250f else 280f
                assertTrue("Phone portrait cassette rack at ${scale}x must remain spacious (height=${phoneRack.height})", phoneRack.height >= minRackHeight)
                ImageIO.write(
                    compose.onNodeWithTag("phone-vhs-deck-$suffix").captureToImage().asAwtImage(),
                    "png",
                    File(File("build/reports/desktop/screenshots").apply { mkdirs() }, "vhs-phone-portrait-$suffix.png")
                )
            }

            // Visual Verification 4: High-Resolution 10-Film Contact Sheet (All 10 Appalachian Sci-Fi CRT Scenes at Mid-Song)
            val allFilmIds = AstraCatalog.films.map { it.first }
            val cellImages = mutableListOf<BufferedImage>()
            for (batch in allFilmIds.chunked(4)) {
                compose.setContent {
                    DesktopStarbornTheme {
                        Column(
                            modifier = Modifier
                                .size(1024.dp, 768.dp)
                                .background(Color(0xFF07090C))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            for (rowIds in batch.chunked(2)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    for (tapeId in rowIds) {
                                        val film = AstraCatalog.filmPresentations.getValue(tapeId)
                                        val midPosMs = (film.durationMs * 0.56f).toLong()
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxSize()
                                                .background(Color(0xFF0C0E12))
                                                .padding(8.dp)
                                                .testTag("contact-cell-$tapeId"),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = "REEL ${film.channelNumber.toString().padStart(2, '0')} · ${film.title}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp
                                                ),
                                                color = Color(film.accentHex)
                                            )
                                            GreatFrontierCrtMonitor(
                                                playingTapeId = tapeId,
                                                positionMs = midPosMs,
                                                durationMs = film.durationMs,
                                                audioLevel = 0.52f,
                                                framelessTheater = true,
                                                theaterControlsVisible = false,
                                                onEject = {},
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                    if (rowIds.size == 1) {
                                        Box(Modifier.weight(1f))
                                    }
                                }
                            }
                            if (batch.size <= 2) {
                                Box(Modifier.weight(1f))
                            }
                        }
                    }
                }
                compose.mainClock.advanceTimeBy(6_200)
                for (tapeId in batch) {
                    cellImages += compose.onNodeWithTag("contact-cell-$tapeId").captureToImage().asAwtImage()
                }
            }

            assertEquals(10, cellImages.size)
            val cellW = cellImages.first().width
            val cellH = cellImages.first().height
            val pad = 10
            val sheetW = pad + 5 * (cellW + pad)
            val sheetH = pad + 2 * (cellH + pad)
            val sheet = BufferedImage(sheetW, sheetH, BufferedImage.TYPE_INT_RGB)
            val g = sheet.createGraphics()
            g.color = java.awt.Color(7, 9, 12)
            g.fillRect(0, 0, sheetW, sheetH)
            cellImages.forEachIndexed { idx, img ->
                val col = idx % 5
                val row = idx / 5
                val x = pad + col * (cellW + pad)
                val y = pad + row * (cellH + pad)
                g.drawImage(img, x, y, null)
            }
            g.dispose()
            val screenshotDir = File("build/reports/desktop/screenshots").apply { mkdirs() }
            ImageIO.write(sheet, "png", File(screenshotDir, "vhs-all-10-scenes-sheet.png"))
        } finally { services.close(); directory.deleteRecursively() }
    }

    @Test fun playSpeedLabelStaysInPlaceWhileThePlayIconBlinks() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            DesktopStarbornTheme {
                GreatFrontierCrtMonitor(
                    playingTapeId = "vhs_tape_01",
                    onEject = {}
                )
            }
        }
        compose.mainClock.advanceTimeBy(1_300)
        val label = compose.onNodeWithText("PLAY  SP")
        val iconVisibleBounds = label.fetchSemanticsNode().boundsInRoot
        compose.mainClock.advanceTimeBy(900)
        assertEquals(iconVisibleBounds, label.fetchSemanticsNode().boundsInRoot)
        compose.onNodeWithText("CC ON").assertDoesNotExist()
        compose.onNodeWithText("OPENING REEL", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Hits a little too close", substring = true).assertDoesNotExist()
        compose.onNodeWithText("EJECT").assertExists()
    }

    private fun capture(name: String) {
        val output = File("build/reports/desktop/screenshots").apply { mkdirs() }
        ImageIO.write(compose.onAllNodes(isRoot()).onLast().captureToImage().asAwtImage(), "png", File(output, name))
    }

    private fun captureRoot(name: String) {
        val output = File("build/reports/desktop/screenshots").apply { mkdirs() }
        ImageIO.write(compose.onRoot().captureToImage().asAwtImage(), "png", File(output, name))
    }
}
