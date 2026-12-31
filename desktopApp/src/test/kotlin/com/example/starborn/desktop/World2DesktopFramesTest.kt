package com.example.starborn.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.starborn.World2Frames
import com.example.starborn.desktop.ui.*
import com.example.starborn.feature.combat.viewmodel.CombatController
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import java.io.File
import java.nio.file.Files
import javax.imageio.ImageIO

@OptIn(ExperimentalTestApi::class)
class World2DesktopFramesTest {
    private lateinit var compose: ComposeUiTest
    private val dir = Files.createTempDirectory("w2-frames").toFile()
    private val services = DesktopAppServices(dir, RecordingAudioDriver())
    private var width by mutableIntStateOf(768)
    private var scale by mutableFloatStateOf(1f)

    private fun frames(block: () -> Unit) = runDesktopComposeUiTest(width = 1280, height = 720) {
        compose = this
        runBlocking { services.userSettingsStore.setTutorialsEnabled(false) }
        compose.runOnUiThread {
            assertTrue(services.startDebugScenario("tut_npc_dialogue"))
            services.sessionStore.restore(services.sessionStore.state.value.copy(
                worldId = "world_2", hubId = "hub_3_sector9", roomId = "sector9_canopy",
                partyMembers = World2Frames.crew, progressionPrototypeVersion = 1,
                unlockedSkills = setOf("orion_stasis_stitch", "nova_link")
            ))
        }
        block()
    }
    @After fun close() { services.close(); dir.deleteRecursively() }

    private fun frame(content: @Composable () -> Unit) {
        compose.setContent {
            DesktopStarbornTheme(services) {
                CompositionLocalProvider(LocalDensity provides Density(1f, scale), LocalDesktopForeground provides false) {
                    Box(Modifier.requiredSize(width.dp, 720.dp).testTag("viewport").background(Color(0xFF101B2B)),
                        contentAlignment = Alignment.BottomCenter) { content() }
                }
            }
        }
    }

    private fun capture(name: String) {
        val folder = File("build/reports/world2-g/$width-$scale").apply { mkdirs() }
        ImageIO.write(compose.onNodeWithTag("viewport").captureToImage().toAwtImage(), "png", File(folder, "$name.png"))
    }

    @Test fun story() = frames {
        compose.waitUntil(timeoutMillis = 15000) { !services.exploration.uiState.value.isLoading }
        val scenes = compose.runOnUiThread { World2Frames.scenes(services.exploration, services.dialogueDataSource.loadDialogue()) }
        var ui by mutableStateOf(scenes.values.first().first())
        frame {
            com.example.starborn.ui.cinematic.StoryDialogue(ui, Modifier, loadArt = { path ->
                rememberDesktopAssetPainter(path, services.assetProvider) as? DesktopBitmapPainter
            }) { staged, card ->
                DesktopAuthoredDialogueOverlay(services, staged, emptyList(), {}, {}, {}, revealAllRequest = 1,
                    modifier = card.padding(32.dp).widthIn(max = 960.dp).fillMaxWidth())
            }
        }
        for (w in listOf(768, 1280)) for (font in listOf(1f, 1.35f)) {
            compose.runOnIdle { width = w; scale = font }
            scenes.forEach { (id, scene) ->
                var top: Float? = null
                scene.forEach lineFrame@{ line ->
                    compose.runOnIdle { ui = line }
                    compose.mainClock.advanceTimeBy(600)
                    if (id == World2Frames.illustrated) {
                        compose.waitUntil(timeoutMillis = 10000) { compose.onAllNodesWithTag("w1_order_v1").fetchSemanticsNodes().isNotEmpty() }
                        compose.onNodeWithTag("dialogue-active-portrait", true).assertDoesNotExist()
                        compose.onNodeWithTag("dialogue-listener-portrait", true).assertDoesNotExist()
                        compose.onNodeWithTag("w1_order_v1").assertIsDisplayed()
                        capture("dialogue-$id")
                        return@lineFrame
                    }
                    val active = compose.onNodeWithTag("dialogue-active-portrait", true).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                    val listener = compose.onNodeWithTag("dialogue-listener-portrait", true)
                    if (line.counterpartPortrait != null) {
                        assertFalse(active.overlaps(listener.assertIsDisplayed().fetchSemanticsNode().boundsInRoot))
                    } else listener.assertDoesNotExist()
                    assertEquals(line.speakerOnRight, active.center.x > compose.onNodeWithTag("viewport").fetchSemanticsNode().boundsInRoot.center.x)
                    compose.onNodeWithText(line.line.text, useUnmergedTree = true).assertIsDisplayed()
                    capture("dialogue-${line.line.id}")
                    assertEquals(id, top ?: active.top, active.top, 2f)
                    top = active.top
                }
            }
        }
    }

    @Test fun formation() = frames {
        val scope = TestScope()
        fun newBattle() = with(services) {
            CombatController(worldDataSource, combatEngine, statusRegistry, sessionStore, inventoryService,
                itemRepository, levelingManager, progressionData, audioRouter, themeRepository, environmentThemeManager,
                encounterCoordinator, World2Frames.enemies, tutorialsEnabled = false, parentScope = scope).also {
                scope.testScheduler.runCurrent()
                World2Frames.stage(it)
            }
        }
        var runtime by mutableStateOf(newBattle())
        frame {
            key(runtime) {
                DesktopCombatContent(services, World2Frames.enemies, {}, {}, {}, runtime)
            }
        }
        try {
            for (w in listOf(768, 1280)) for (font in listOf(1f, 1.35f)) {
                compose.runOnIdle { width = w; scale = font }
                compose.waitUntil(timeoutMillis = 15000) { compose.onAllNodesWithTag("combat-action-attack").fetchSemanticsNodes().isNotEmpty() }
                compose.mainClock.advanceTimeBy(500)
                capture("formation")
                val cards = World2Frames.crew.map {
                    compose.onNodeWithTag("combat-figure-$it", true).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                }
                assertTrue(cards.zipWithNext().none { (a,b) -> a.overlaps(b) })
                compose.onNodeWithTag("combat-action-attack").performClick()
                capture("attack")
                val compact = compose.onNodeWithTag("combat-compact-targeting-bar")
                if (w < 840) compact.assertIsDisplayed() else compact.assertDoesNotExist()
                for (enemy in World2Frames.enemies) {
                    compose.onNodeWithTag("combat-sprite-$enemy", true).assertIsDisplayed()
                }
                compose.onRoot().performKeyInput { pressKey(Key.Escape) }
                fun skill(id: String) {
                    compose.onNodeWithTag("combat-action-skills").performClick()
                    compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("combat-skill-$id"))
                    compose.onNodeWithTag("combat-skill-$id").performScrollTo().performClick()
                    scope.testScheduler.runCurrent()
                }
                skill("orion_stasis_stitch")
                compose.onNodeWithTag("combat-selected-target").assertIsDisplayed()
                capture("patch")
                fun hp(id: String) = runtime.combatState!!.combatants.getValue(id).hp
                val zeke = hp("zeke")
                compose.onNodeWithTag("combat-figure-zeke", true).performClick()
                scope.testScheduler.runCurrent()
                assertTrue(hp("zeke") > zeke)
                compose.runOnIdle { runtime.selectReadyPlayer("nova") }
                compose.runOnIdle {
                    assertTrue("nova_link" in runtime.combatState!!.combatants.getValue("nova").combatant.talents)
                    assertTrue(runtime.skillsForPlayer("nova").none { it.id == "nova_link" })
                }
                capture("passive-link")
                if (w != 1280 || font != 1.35f) compose.runOnIdle { runtime.close(); runtime = newBattle() }
            }
        } finally { runtime.close() }
    }
}
