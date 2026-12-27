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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.starborn.desktop.ui.DesktopArcadeScreen
import com.example.starborn.desktop.ui.DesktopRuntimeOverlays
import com.example.starborn.desktop.ui.DesktopStarbornTheme
import com.example.starborn.desktop.ui.arcade.*
import com.example.starborn.domain.session.ArcadeCabinetProgress
import com.example.starborn.feature.arcade.domain.ArcadeIds
import com.example.starborn.feature.exploration.presentation.AstraArcadeStatusUi
import com.example.starborn.feature.exploration.presentation.AstraCatalog
import com.example.starborn.feature.exploration.viewmodel.ExplorationUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

class DesktopArcadeSnapshotTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun captureDesktopArcadeLoungePhonePortraitAndAllSixCabinetsContactSheet() {
        val tempSaveDir = File(System.getProperty("java.io.tmpdir"), "starborn_arcade_snap_${System.currentTimeMillis()}")
        tempSaveDir.mkdirs()
        val screenshotDir = File("build/reports/desktop/screenshots").apply { mkdirs() }

        try {
            val services = DesktopAppServices(saveDirectory = tempSaveDir)
            services.startNewGame()
            services.inventoryService.addItem(ArcadeIds.TOKEN_ITEM_ID, 24)
            services.sessionStore.restore(
                services.sessionStore.state.value.copy(
                    worldId = "world_astra",
                    hubId = "hub_ship_astra",
                    roomId = "astra_simulation_deck",
                    inventory = services.inventoryService.snapshot(),
                    arcadeProgress = mapOf(
                        ArcadeIds.DEEP_MINE to ArcadeCabinetProgress(
                            discovered = true,
                            repaired = true,
                            installed = true,
                            highScore = 18_450,
                            claimedTiers = setOf("BRONZE", "SILVER"),
                            playCount = 4
                        ),
                        ArcadeIds.CANOPY_HOPPER to ArcadeCabinetProgress(
                            discovered = true,
                            repaired = true,
                            installed = true,
                            highScore = 27_300,
                            claimedTiers = setOf("BRONZE", "SILVER", "GOLD"),
                            playCount = 6
                        ),
                        ArcadeIds.SPIRE_INFILTRATOR to ArcadeCabinetProgress(
                            discovered = true,
                            repaired = true,
                            installed = true,
                            highScore = 9_200,
                            claimedTiers = setOf("BRONZE"),
                            playCount = 2
                        ),
                        ArcadeIds.SLAG_CATCHER to ArcadeCabinetProgress(
                            discovered = true,
                            repaired = false,
                            installed = false
                        )
                    )
                )
            )

            composeTestRule.mainClock.autoAdvance = false

            // 1. Desktop 2-Column Arcade Lounge Parlor (mixed restored, discovered-needs-repair, and mysterious undiscovered bays)
            composeTestRule.setContent {
                DesktopStarbornTheme(services) {
                    Box(Modifier.size(1024.dp, 768.dp)) {
                        DesktopArcadeScreen(
                            services = services,
                            onClose = {}
                        )
                    }
                }
            }
            composeTestRule.mainClock.advanceTimeBy(800)
            // Undiscovered bays 05 & 06 stay mysterious without spoiling titles
            composeTestRule.onNodeWithText("Orbital Defense 2000").assertDoesNotExist()
            composeTestRule.onNodeWithText("Harmonic Pulse").assertDoesNotExist()
            composeTestRule.onNodeWithText("Cabinet 05 — Undiscovered").assertIsDisplayed()
            composeTestRule.onNodeWithText("Arcade Prize Dispenser").assertIsDisplayed()
            ImageIO.write(
                composeTestRule.onRoot().captureToImage().toAwtImage(),
                "png",
                File(screenshotDir, "arcade-lounge-desktop-mixed.png")
            )

            // 2. Narrow Phone Portrait (392x752 fits inside 768px Skiko test root) at 100% and 135% System Font Scale
            val mixedEntries = AstraCatalog.arcades.map { def ->
                val prog = services.arcadeService.progress(def.id)
                AstraArcadeStatusUi(
                    id = def.id,
                    title = def.title,
                    worldHint = def.worldHint,
                    discovered = prog.discovered,
                    installed = prog.installed,
                    highScore = prog.highScore,
                    claimedTiers = prog.claimedTiers,
                    playCount = prog.playCount
                )
            }
            for ((scale, suffix) in listOf(1.0f to "100", 1.35f to "135")) {
                composeTestRule.setContent {
                    val base = LocalDensity.current
                    CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale = scale)) {
                        DesktopStarbornTheme(services) {
                            Box(Modifier.size(392.dp, 752.dp)) {
                                com.example.starborn.ui.arcade.AstraArcadeLoungeSurface(
                                    games = mixedEntries,
                                    tokenBalance = 24,
                                    prizesAvailable = true,
                                    backdropPainter = com.example.starborn.desktop.ui.rememberDesktopAssetPainter(
                                        "images/rooms/astra/common_room_arcade_v1.webp",
                                        services.assetProvider
                                    ),
                                    dispenserPainter = com.example.starborn.desktop.ui.rememberDesktopAssetPainter(
                                        "images/npcs/arcade_prize_dispenser_portrait_v2.webp",
                                        services.assetProvider
                                    ),
                                    isFullScreenParlor = true,
                                    onLaunchCabinet = {},
                                    onOpenPrizes = {},
                                    onClose = {},
                                    testTag = "phone-arcade-lounge-$suffix"
                                )
                            }
                        }
                    }
                }
                composeTestRule.mainClock.advanceTimeBy(800)
                composeTestRule.onNodeWithText("Arcade Cabinets").assertIsDisplayed()
                composeTestRule.onNodeWithText("Deep Mine Asteroid Drill").assertIsDisplayed()
                ImageIO.write(
                    composeTestRule.onNodeWithTag("phone-arcade-lounge-$suffix").captureToImage().toAwtImage(),
                    "png",
                    File(screenshotDir, "arcade-lounge-phone-portrait-$suffix.png")
                )
            }

            // 3. Render All 6 Playable Arcade Cabinets in Active Gameplay into a 3x2 Visual Contact Sheet!
            val cabinetRuns: List<Triple<String, String, Long>> = listOf(
                Triple(ArcadeIds.DEEP_MINE, "START RUN", 1_600L),
                Triple(ArcadeIds.CANOPY_HOPPER, "START RUN", 1_800L),
                Triple(ArcadeIds.SPIRE_INFILTRATOR, "START INFILTRATION", 1_800L),
                Triple(ArcadeIds.SLAG_CATCHER, "START SHIFT", 3_400L),
                Triple(ArcadeIds.ORBITAL_DEFENSE, "ENGAGE ENEMY FLEET", 1_750L),
                Triple(ArcadeIds.HARMONIC_PULSE, "START RESONANCE", 1_650L)
            )
            val cabinetImages = mutableListOf<BufferedImage>()

            for ((cabinetId, startLabel, simMs) in cabinetRuns) {
                composeTestRule.setContent {
                    DesktopStarbornTheme(services) {
                        Box(
                            Modifier
                                .size(440.dp, 740.dp)
                                .background(Color(0xFF05080D))
                                .testTag("cabinet-capture-$cabinetId")
                        ) {
                            when (cabinetId) {
                                ArcadeIds.DEEP_MINE -> DeepMineArcadeScreen(services.arcadeService, {}, false, false, {})
                                ArcadeIds.CANOPY_HOPPER -> CanopyHopperArcadeScreen(services.arcadeService, {}, false, false, {})
                                ArcadeIds.SPIRE_INFILTRATOR -> SpireInfiltratorArcadeScreen(services.arcadeService, {}, false, false, {})
                                ArcadeIds.SLAG_CATCHER -> SlagCatcherArcadeScreen(services.arcadeService, {}, false, false, {})
                                ArcadeIds.ORBITAL_DEFENSE -> OrbitalDefenseArcadeScreen(services.arcadeService, {}, false, false, {})
                                else -> HarmonicPulseArcadeScreen(services.arcadeService, {}, false, false, {})
                            }
                        }
                    }
                }
                // Let async Dispatchers.IO backdrop decode settle
                Thread.sleep(160)
                composeTestRule.mainClock.advanceTimeBy(250)
                // Every Desktop cabinet now exposes both PAUSE and LEAVE CABINET!
                composeTestRule.onAllNodesWithText("LEAVE CABINET").onFirst().assertExists()
                composeTestRule.onNodeWithText("PAUSE").assertExists()

                // Dismiss tutorial & advance into live gameplay
                composeTestRule.onNodeWithText(startLabel).performClick()
                var elapsed = 0L
                while (elapsed < simMs) {
                    composeTestRule.mainClock.advanceTimeBy(32)
                    elapsed += 32L
                }
                val img = composeTestRule.onNodeWithTag("cabinet-capture-$cabinetId").captureToImage().toAwtImage()
                ImageIO.write(img, "png", File(screenshotDir, "arcade-gameplay-$cabinetId.png"))
                cabinetImages += img
            }

            assertEquals(6, cabinetImages.size)
            val cw = cabinetImages.first().width
            val ch = cabinetImages.first().height
            val pad = 12
            val sheetW = pad + 3 * (cw + pad)
            val sheetH = pad + 2 * (ch + pad)
            val sheet = BufferedImage(sheetW, sheetH, BufferedImage.TYPE_INT_RGB)
            val g = sheet.createGraphics()
            g.color = java.awt.Color(6, 9, 14)
            g.fillRect(0, 0, sheetW, sheetH)
            cabinetImages.forEachIndexed { idx, img ->
                val col = idx % 3
                val row = idx / 3
                g.drawImage(img, pad + col * (cw + pad), pad + row * (ch + pad), null)
            }
            g.dispose()
            ImageIO.write(sheet, "png", File(screenshotDir, "arcade-all-6-cabinets-sheet.png"))
        } finally {
            tempSaveDir.deleteRecursively()
        }
    }

    @Test
    fun arcadeDirectoryKeepsUndiscoveredCabinetsMysteriousAndUpdatesThroughDiscoveryAndRepair() {
        val tempSaveDir = File(System.getProperty("java.io.tmpdir"), "starborn_arcade_test_${System.currentTimeMillis()}")
        tempSaveDir.mkdirs()

        try {
            val services = DesktopAppServices(saveDirectory = tempSaveDir)
            services.startNewGame()

            composeTestRule.setContent {
                DesktopStarbornTheme(services) {
                    Box(Modifier.size(1024.dp, 768.dp)) {
                        DesktopArcadeScreen(
                            services = services,
                            onClose = {}
                        )
                    }
                }
            }

            composeTestRule.onNodeWithText("ASTRA RECREATION LOUNGE").assertExists()
            composeTestRule.onNodeWithText("CABINET DIRECTORY").assertExists()

            composeTestRule.onNodeWithTag("cabinet-card-deep_mine_asteroid_drill").assertExists()
            composeTestRule.onNodeWithTag("cabinet-card-canopy_hopper").assertExists()
            composeTestRule.onNodeWithTag("cabinet-card-spire_infiltrator").assertExists()
            composeTestRule.onNodeWithTag("cabinet-card-slag_catcher").assertExists()
            composeTestRule.onNodeWithTag("cabinet-card-orbital_defense").assertExists()
            composeTestRule.onNodeWithTag("cabinet-card-harmonic_pulse").assertExists()

            // Before discovery, Canopy Hopper remains mysterious without spoiling title or logic board
            composeTestRule.onNodeWithTag("cabinet-card-canopy_hopper").performClick()
            composeTestRule.onNodeWithText("Bioluminescent Swamp Crosser", substring = true).assertDoesNotExist()
            composeTestRule.onAllNodesWithText("World 2 · Sector 9 Canopy", substring = true).onFirst().assertExists()

            // Once logic board is discovered, title, subtitle, and required repair part appear
            services.sessionStore.updateArcadeProgress(ArcadeIds.CANOPY_HOPPER) {
                it.copy(discovered = true)
            }
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithText("Bioluminescent Swamp Crosser", substring = true).assertExists()
            composeTestRule.onAllNodesWithText("Sector-9 Optic Board", substring = true).onFirst().assertExists()

            // Once repaired, launch button and high score activate
            services.sessionStore.updateArcadeProgress(ArcadeIds.CANOPY_HOPPER) {
                it.copy(discovered = true, repaired = true, highScore = 14_200)
            }
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("launch-cabinet-button").assertExists()
            composeTestRule.onNodeWithText("INSERT TOKEN & LAUNCH RUN", substring = true).assertExists()
            composeTestRule.onAllNodesWithText("14,200", substring = true).onFirst().assertExists()
        } finally {
            tempSaveDir.deleteRecursively()
        }
    }
}
