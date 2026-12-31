package com.example.starborn.desktop

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.*
import com.example.starborn.World2Frames
import com.example.starborn.desktop.ui.DesktopCombatContent
import com.example.starborn.desktop.ui.DesktopStarbornTheme
import com.example.starborn.desktop.ui.LocalDesktopForeground
import com.example.starborn.feature.combat.viewmodel.CombatController
import kotlinx.coroutines.test.TestScope
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.nio.file.Files
import javax.imageio.ImageIO

@OptIn(ExperimentalTestApi::class)
class TuneWorldDesktopTest {
    @Test fun choirOnlyAppearsOnCommittedCast() = runDesktopComposeUiTest(width = 1280, height = 720) {
        val folder = Files.createTempDirectory("tune-world-desktop").toFile()
        val services = DesktopAppServices(folder, RecordingAudioDriver())
        val scope = TestScope()
        val enemy = listOf("distorted_sentinel")
        var controller: CombatController? = null
        try {
            val runtime = with(services) {
                startNewGame()
                // Presentation fixture. Solo Nova still carries the four voices.
                sessionStore.restore(sessionStore.state.value.copy(
                    unlockedSkills = setOf("source_art_tune_world"), partyMembers = listOf("nova"),
                    progressionPrototypeVersion = 1))
                CombatController(worldDataSource, combatEngine, statusRegistry, sessionStore, inventoryService,
                    itemRepository, levelingManager, progressionData, audioRouter, themeRepository, environmentThemeManager,
                    encounterCoordinator, enemy, tutorialsEnabled = false, parentScope = scope)
            }
            controller = runtime
            scope.testScheduler.runCurrent()
            World2Frames.stage(runtime, active = "nova")
            repeat(3) {
                runtime.playerAttack(runtime.enemyCombatantIds.first())
                World2Frames.stage(runtime, active = "nova")
            }
            assertEquals(3, runtime.momentumFor("nova"))
            setContent {
                DesktopStarbornTheme(services) {
                    CompositionLocalProvider(LocalDesktopForeground provides false) {
                        DesktopCombatContent(services, enemy, {}, {}, {}, runtime)
                    }
                }
            }
            waitUntil(timeoutMillis = 15000) { onAllNodesWithTag("combat-action-skills").fetchSemanticsNodes().isNotEmpty() }
            mainClock.autoAdvance = false
            onNodeWithTag("combat-action-skills").performClick()
            mainClock.advanceTimeBy(400)
            onNodeWithText("FOUR VOICES").assertDoesNotExist()
            val output = File("build/reports/tune-world-desktop").apply { mkdirs() }
            val use = onNodeWithTag("combat-skill-source_art_tune_world")
            val index = runtime.activePlayerSkills().indexOfFirst { it.id == "source_art_tune_world" }
            onNode(hasScrollToIndexAction() and hasAnyDescendant(hasTestTag("combat-skill-source_art_tune_world")))
                .performScrollToIndex(index + 1)
            mainClock.advanceTimeBy(400)
            use.assertIsDisplayed().assertIsEnabled().performClick()
            mainClock.advanceTimeBy(250)
            ImageIO.write(onAllNodes(isRoot())[0].captureToImage().toAwtImage(), "png", File(output, "cast.png"))
            assertEquals(0, runtime.momentumFor("nova"))
            onNodeWithText("FOUR VOICES").assertIsDisplayed()
            onNodeWithText("TUNE WORLD").assertIsDisplayed()
            onNodeWithContentDescription("Orion, Gh0st, Nova and Zeke in harmony").assertIsDisplayed()
            mainClock.advanceTimeBy(400)
            onNodeWithText("FOUR VOICES").assertDoesNotExist()
        } finally {
            controller?.close()
            services.close()
            folder.deleteRecursively()
        }
    }
}
