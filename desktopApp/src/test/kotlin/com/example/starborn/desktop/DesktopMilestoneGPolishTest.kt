package com.example.starborn.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAwtImage
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.example.starborn.desktop.ui.*
import com.example.starborn.domain.dialogue.DialogueService
import com.example.starborn.domain.model.DialogueLine
import com.example.starborn.domain.model.DialogueOption
import com.example.starborn.feature.exploration.viewmodel.*
import com.example.starborn.ui.events.QuestBannerType
import com.example.starborn.ui.events.QuestObjectiveRole
import com.example.starborn.ui.events.QuestObjectiveStatus
import com.example.starborn.ui.events.QuestPresentationState
import com.example.starborn.ui.events.UiEvent
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.nio.file.Files
import javax.imageio.ImageIO

class DesktopMilestoneGPolishTest {
    @get:Rule
    val compose = createComposeRule()

    private val reportDir = File("build/reports/milestone-g").apply { mkdirs() }

    @Test fun continueArrowKeepsDialogueInPlaceAfterReveal() {
        val text = "Take the yellow rail west from Pit Landing. Mind the loader blocking my shutter."
        val dialogue = DialogueUi(DialogueLine("stable-reveal", "Jed", text), null, null)
        var finished = false
        var request by mutableIntStateOf(0)
        fun layout(): Pair<androidx.compose.ui.geometry.Rect, TextLayoutResult> {
            val node = compose.onNodeWithText(text, useUnmergedTree = true)
            val results = mutableListOf<TextLayoutResult>()
            node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
            return node.fetchSemanticsNode().boundsInRoot to results.single()
        }
        compose.mainClock.autoAdvance = false
        val dir = Files.createTempDirectory("starborn-dialogue-wrap-").toFile()
        val services = DesktopAppServices(dir, RecordingAudioDriver())
        try {
            compose.setContent {
                DesktopStarbornTheme(services) {
                    Box(Modifier.size(500.dp, 420.dp), contentAlignment = Alignment.BottomCenter) {
                        DesktopAuthoredDialogueOverlay(services, dialogue, emptyList(), {}, {}, {},
                            onRevealFinished = { finished = true }, revealAllRequest = request)
                    }
                }
            }
            compose.mainClock.advanceTimeBy(300)
            val (before, partial) = layout()
            compose.runOnIdle { assertFalse(finished); request++ }
            compose.mainClock.advanceTimeBy(100)
            val (after, complete) = layout()
            compose.runOnIdle { assertTrue(finished) }
            assertTrue(complete.lineCount > 1)
            assertEquals(partial.layoutInput.constraints.maxWidth, complete.layoutInput.constraints.maxWidth)
            assertEquals(before, after)
            assertEquals(partial.lineCount, complete.lineCount)
            for (i in 0 until complete.lineCount) assertEquals(partial.getLineEnd(i), complete.getLineEnd(i))
        } finally {
            services.close()
            dir.deleteRecursively()
        }
    }

    @Test
    fun dialogueFourTierHierarchyLocksSceneModeAndPositionsSpeakersCleanly() {
        val dir = Files.createTempDirectory("starborn-milestone-g-dialogue-").toFile()
        val services = DesktopAppServices(dir, RecordingAudioDriver())
        try {
            // 1. Verify DialogueService graph reachability & hub detection
            val intimateLines = listOf(
                DialogueLine("jed_1", "Jed", "Get that eighth star working yet?", next = "nova_2"),
                DialogueLine("nova_2", "Nova", "Seven’s a constellation.", next = "jed_3"),
                DialogueLine("jed_3", "Jed", "Seven’s a wiring problem.")
            )
            val fourCrewLines = listOf(
                DialogueLine("c1", "Orion", "The outer array isn't dormant.", next = "c2"),
                DialogueLine("c2", "Nova", "Same harmonic we quieted under the Pit.", next = "c3"),
                DialogueLine("c3", "Gh0st", "Zeke's old Compliance codes just tripped three deck sensors.", next = "c4"),
                DialogueLine("c4", "Zeke", "Hold on—I can still override the local relay.")
            )
            val hubLines = listOf(
                DialogueLine(
                    "pam_default_talk",
                    "Pam",
                    "Sit and eat before you fall over, Nova.",
                    options = listOf(DialogueOption("rooster", "Is that a ceramic rooster?", next = "pam_rooster"))
                ),
                DialogueLine("pam_rooster", "Pam", "Older than the Pit.", next = "pam_default_talk")
            )
            val svc = DialogueService(intimateLines + fourCrewLines + hubLines, { true }, {})
            val sIntimate = requireNotNull(svc.startDialogueAt("jed_1"))
            val sFourCrew = requireNotNull(svc.startDialogueAt("c1"))
            val sHub = requireNotNull(svc.startDialogueAt("pam_default_talk"))
            assertEquals(3, sIntimate.reachableLines.size)
            assertFalse(sIntimate.hasHubOrPuzzleLoop)
            assertEquals(4, sFourCrew.reachableLines.size)
            assertFalse(sFourCrew.hasHubOrPuzzleLoop)
            assertTrue(sHub.hasHubOrPuzzleLoop)

            // 2. Render Intimate 1-on-1 vs. 4-Character Crew vs. Radio on Desktop
            var activeUi by mutableStateOf(
                DialogueUi(
                    line = intimateLines[1],
                    portrait = "images/characters/emotes/nova_idle.png",
                    voiceCue = null,
                    sceneMode = DialogueSceneMode.INTIMATE_DUAL,
                    speakerOnRight = true,
                    counterpartSpeaker = "Jed",
                    counterpartPortrait = "images/characters/emotes/jed_happy.png",
                    counterpartOnRight = false,
                    skipTypewriter = true
                )
            )
            compose.setContent {
                DesktopStarbornTheme(services) {
                    Box(
                        Modifier
                            .size(1280.dp, 720.dp)
                            .background(Color(0xFF0A0F18)),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        DesktopAuthoredDialogueOverlay(
                            services = services,
                            dialogue = activeUi,
                            choices = emptyList(),
                            onAdvance = {},
                            onChoice = {},
                            onPlayVoice = {},
                            revealAllRequest = 1
                        )
                    }
                }
            }
            compose.waitForIdle()

            // Intimate 1-on-1: both active (Nova right) and dimmed listener (Jed left) render simultaneously
            val activeNova = compose.onNodeWithTag("dialogue-active-portrait", useUnmergedTree = true).assertExists().fetchSemanticsNode().boundsInRoot
            val listenerJed = compose.onNodeWithTag("dialogue-listener-portrait", useUnmergedTree = true).assertExists().fetchSemanticsNode().boundsInRoot
            assertTrue("Nova active portrait anchored right ($activeNova vs $listenerJed)", activeNova.left > listenerJed.right)
            compose.onNodeWithText("Nova").assertIsDisplayed()
            ImageIO.write(compose.onRoot().captureToImage().asAwtImage(), "png", File(reportDir, "dialogue-intimate-dual.png"))

            // 4-Character Group Story: single active speaker only (no listener portrait), Gh0st anchored left
            compose.runOnIdle {
                activeUi = DialogueUi(
                    line = fourCrewLines[2],
                    portrait = "images/characters/emotes/gh0st_confident.png",
                    voiceCue = null,
                    sceneMode = DialogueSceneMode.STORY_SINGLE,
                    speakerOnRight = false,
                    skipTypewriter = true
                )
            }
            compose.waitForIdle()
            compose.onNodeWithTag("dialogue-listener-portrait", useUnmergedTree = true).assertDoesNotExist()
            val activeGhost = compose.onNodeWithTag("dialogue-active-portrait", useUnmergedTree = true).assertExists().fetchSemanticsNode().boundsInRoot
            assertTrue("Group counterpart speaker anchored left ($activeGhost)", activeGhost.left < 240f)
            compose.onNodeWithText("Gh0st").assertIsDisplayed()
            ImageIO.write(compose.onRoot().captureToImage().asAwtImage(), "png", File(reportDir, "dialogue-four-crew-single.png"))

            // Radio transmission: renders ▸ RADIO monospace eyebrow alongside speaker name
            compose.runOnIdle {
                activeUi = DialogueUi(
                    line = DialogueLine("w1_comms_exit_jed", "Jed", "Hold the line, kid."),
                    portrait = "images/npcs/comms_radio.png",
                    voiceCue = null,
                    isRadioTransmission = true,
                    skipTypewriter = true
                )
            }
            compose.waitForIdle()
            compose.onNodeWithText("▸ RADIO", useUnmergedTree = true).assertIsDisplayed()
            compose.onNodeWithText("Jed", useUnmergedTree = true).assertIsDisplayed()
        } finally {
            services.close()
            dir.deleteRecursively()
        }
    }

    @Test
    @OptIn(ExperimentalTestApi::class)
    fun narrowCombatTargetingCollapsesCommandDrawerAndClearsEnemySprites() {
        val dir = Files.createTempDirectory("starborn-milestone-g-targeting-").toFile()
        val services = DesktopAppServices(dir, RecordingAudioDriver())
        try {
            assertTrue(services.startNewGame())
            compose.setContent {
                DesktopStarbornTheme(services) {
                    CompositionLocalProvider(LocalDesktopForeground provides true) {
                        Box(Modifier.size(480.dp, 768.dp)) {
                            DesktopCombatScreen(
                                services = services,
                                enemyIds = listOf("faulted_loader", "resonance_buoy"),
                                onVictory = {},
                                onDefeat = {},
                                onFlee = {}
                            )
                        }
                    }
                }
            }
            compose.waitUntil(12_000) {
                compose.onAllNodesWithTag("combat-action-attack").fetchSemanticsNodes().any {
                    !it.config.contains(androidx.compose.ui.semantics.SemanticsProperties.Disabled)
                }
            }
            compose.onNodeWithTag("combat-action-attack").performClick()
            compose.waitForIdle()

            // During narrow targeting, the 280dp side command drawer collapses and the compact top targeting bar takes over
            compose.onNodeWithTag("combat-action-attack").assertDoesNotExist()
            val topBar = compose.onNodeWithTag("combat-compact-targeting-bar").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            compose.onNodeWithTag("combat-selected-target").assertIsDisplayed()
            val loaderSprite = compose.onNodeWithTag("combat-sprite-faulted_loader", useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            assertTrue("Top targeting bar clears enemy formation ($topBar vs $loaderSprite)", topBar.bottom <= loaderSprite.bottom)
            ImageIO.write(compose.onRoot().captureToImage().asAwtImage(), "png", File(reportDir, "narrow-combat-targeting-collapsed.png"))

            // Cancel targeting restores the command drawer cleanly
            compose.onRoot().performKeyInput { pressKey(Key.Escape) }
            compose.waitForIdle()
            compose.onNodeWithTag("combat-compact-targeting-bar").assertDoesNotExist()
            compose.onNodeWithTag("combat-action-attack").assertIsDisplayed()
        } finally {
            services.close()
            dir.deleteRecursively()
        }
    }

    @Test
    fun singleRoomMinimapStaysFullSizeAndCenteredQuestBannerClearsPanels() {
        val dir = Files.createTempDirectory("starborn-milestone-g-exploration-").toFile()
        val services = DesktopAppServices(dir, RecordingAudioDriver())
        val presentations = QuestPresentationState()
        try {
            assertTrue(services.startNewGame())
            val room = services.roomDefinitions.getValue("pit_nova_bunk")
            val singleCell = MinimapUiState(
                listOf(
                    MinimapCellUi(
                        roomId = "pit_nova_bunk",
                        offsetX = 0,
                        offsetY = 0,
                        gridX = 0,
                        gridY = 0,
                        visited = true,
                        discovered = true,
                        isCurrent = true,
                        hasEnemies = false,
                        blockedDirections = emptySet(),
                        connections = emptyMap(),
                        title = "Nova's Bunk"
                    )
                )
            )
            val multiCell = MinimapUiState(
                singleCell.cells + MinimapCellUi(
                    roomId = "pit_L2_corridor",
                    offsetX = -1,
                    offsetY = 0,
                    gridX = -1,
                    gridY = 0,
                    visited = false,
                    discovered = true,
                    isCurrent = false,
                    hasEnemies = false,
                    blockedDirections = emptySet(),
                    connections = mapOf("east" to "pit_nova_bunk"),
                    title = "Pod Row"
                )
            )
            var currentMap by mutableStateOf(singleCell)
            val layout = portraitBackdropLayout(Size(1280f, 720f), Size(1088f, 1920f))

            compose.mainClock.autoAdvance = false
            compose.setContent {
                DesktopStarbornTheme(services) {
                    DesktopExplorationTheme(services) {
                        Box(Modifier.size(1280.dp, 720.dp).testTag("exploration-stage")) {
                            DesktopPortraitBackdrop(rememberDesktopAssetPainter(room.backgroundImage, services.assetProvider), room.title) { hudLayout ->
                                DesktopExplorationPanels(
                                    services = services,
                                    ui = ExplorationUiState(
                                        currentRoom = room,
                                        minimap = currentMap,
                                        questLogActive = listOf(
                                            QuestSummaryUi("w1_mq01", "Wake Up Call", "Get ready for shift.", "Find Jed", null, listOf("Check the bunk"), false, 0, 1)
                                        ),
                                        trackedQuestId = "w1_mq01"
                                    ),
                                    layout = hudLayout,
                                    description = room.description,
                                    plan = null,
                                    isDark = false,
                                    blocked = false
                                ) {}
                            }
                            DesktopQuestPresentation(
                                services = services,
                                state = presentations,
                                sceneBlocked = false,
                                maxBannerWidth = (layout.center.width.dp - 24.dp).coerceIn(280.dp, 520.dp),
                                topPadding = 20.dp
                            ) {}
                        }
                    }
                }
            }
            compose.runOnIdle {
                presentations.accept(
                    UiEvent.ShowQuestBanner(
                        QuestBannerType.PROGRESS,
                        "w1_mq01",
                        "Wake Up Call",
                        listOf(
                            QuestObjectiveStatus("equip_starter_gear", "Equip your starter gear", true, QuestObjectiveRole.JUST_COMPLETED),
                            QuestObjectiveStatus("reach_workshop", "Meet Jed at the workshop", false, QuestObjectiveRole.NEXT)
                        )
                    )
                )
            }
            compose.mainClock.advanceTimeBy(300)

            compose.onNodeWithContentDescription("Area minimap. Open full map").assertExists()
            val initialHeight = compose.onNodeWithTag("hud-minimap").fetchSemanticsNode().boundsInRoot.height
            assertTrue("Single room should show the map canvas", initialHeight >= 164f)

            // Quest Updated banner fits cleanly inside the center art column without overlapping narrative or minimap
            val narrative = compose.onNodeWithTag("exploration-narrative").fetchSemanticsNode().boundsInRoot
            val status = compose.onNodeWithTag("exploration-status").fetchSemanticsNode().boundsInRoot
            val questTitle = compose.onNodeWithText("Quest Updated").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            assertTrue("Quest notice clears left narrative panel (${questTitle.left} > ${narrative.right})", questTitle.left > narrative.right)
            assertTrue("Quest notice clears right status panel (${questTitle.right} < ${status.left})", questTitle.right < status.left)
            ImageIO.write(compose.onRoot().captureToImage().asAwtImage(), "png", File(reportDir, "exploration-minimap-and-quest-clearance.png"))

            // Discovery changes the route without moving the HUD
            compose.runOnIdle { currentMap = multiCell }
            compose.mainClock.advanceTimeBy(200)
            val fullHeight = compose.onNodeWithTag("hud-minimap").fetchSemanticsNode().boundsInRoot.height
            assertEquals(initialHeight, fullHeight, 0.5f)
        } finally {
            services.close()
            dir.deleteRecursively()
        }
    }

    @Test
    fun nearbyThreatDirectionMarkerRemainsClickableOnDesktop() {
        val moves = mutableListOf<String>()
        compose.setContent {
            com.example.starborn.desktop.ui.DesktopDirectionMarker(
                direction = "north",
                status = com.example.starborn.feature.exploration.viewmodel.DirectionIndicatorStatus.NEARBY_THREAT,
                blocked = false,
                animate = false,
                onTravel = { moves += it }
            )
        }
        compose.onNodeWithTag("travel-north").performClick()
        compose.runOnIdle { assertEquals(listOf("north"), moves) }
    }
}
