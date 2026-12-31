package com.example.starborn.desktop

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.*
import com.example.starborn.desktop.ui.DesktopCombatContent
import com.example.starborn.desktop.ui.DesktopStarbornTheme
import com.example.starborn.desktop.ui.LocalDesktopForeground
import com.example.starborn.domain.combat.NovaWeaponUpgrades
import com.example.starborn.domain.leveling.ExplorationXpAwarder
import com.example.starborn.domain.leveling.NovaBuildPrototype as Nova
import com.example.starborn.domain.session.*
import com.example.starborn.feature.combat.viewmodel.CombatController
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import javax.imageio.ImageIO

/** Phase 4t. Only read copies of checkpoints staged under the test build directory. */
@OptIn(ExperimentalTestApi::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class NovaKitDesktopTest {
    private val inputs = File("build/reports/nova-kit-input")
    private val output = File("build/reports/nova-kit").apply { mkdirs() }
    private val echo = listOf("nova_blast_wave", "nova_link", "source_art_scan", "source_art_construct",
        "source_art_stasis", "source_art_tune_world")
    private val passives = NovaWeaponUpgrades.combatPassives
    private val branches = listOf(listOf(Nova.GROUNDED, Nova.VENT, Nova.BREAKER), listOf(Nova.STEPS, Nova.SCATTER))
    private val extras = setOf("nova_pulse_grenade", "scrap_shot", "nova_cheap_shot", "slide_kick")

    private fun review(block: DesktopAppServices.(File) -> Unit) {
        val dir = Files.createTempDirectory("nova-kit-").toFile()
        val services = DesktopAppServices(dir, RecordingAudioDriver())
        try {
            assertTrue(services.startNewGame())
            services.block(dir)
        } finally { services.close(); dir.deleteRecursively() }
    }

    private fun DesktopAppServices.battle(scope: TestScope = TestScope()): CombatController {
        return CombatController(worldDataSource, combatEngine, statusRegistry, sessionStore, inventoryService,
            itemRepository, levelingManager, progressionData, audioRouter, themeRepository, environmentThemeManager,
            encounterCoordinator, listOf("distorted_sentinel"), tutorialsEnabled = false, parentScope = scope,
            elapsedRealtime = { scope.testScheduler.currentTime })
            .also { scope.testScheduler.runCurrent() }
    }

    private fun copyOf(label: String, slot: Int = 1): GameSessionState {
        val folder = File(inputs, label)
        assumeTrue("Stage the 4t checkpoint copies first", File(folder, "game_session_slot$slot.pb").exists())
        return requireNotNull(runBlocking { GameSessionPersistence(folder).readSlot(slot) })
    }

    @Test fun levelJumpAndCatalog() = review {
        val log = File(output, "catalog.txt")
        val level12 = levelingManager.levelBounds(12).first
        ExplorationXpAwarder(sessionStore, levelingManager, progressionData).award(level12)
        val jumped = sessionStore.state.value
        val starts = GameBootstrap.startingSkills(listOf("nova"), worldDataSource.loadCharacters(), progressionData, 12)
        log.writeText("XP jump ${jumped.playerLevel} ${jumped.unlockedSkills} bootstrap=$starts\n")
        assertEquals(12, jumped.playerLevel)
        assertTrue(jumped.unlockedSkills.containsAll(setOf("nova_smoke_bomb","nova_plasma_burst","nova_rend_round")))
        assertTrue(echo.none { it in jumped.unlockedSkills || it in starts })
        assertTrue(startNewGame(debugFullInventory = true))
        val all = battle()
        try {
            val skills = all.skillsForPlayer("nova").map { it.id }
            log.appendText("Debug unlock all ${skills.size} $skills\n")
            assertTrue(skills.none { it in passives })
        } finally { all.close() }
    }

    @Test fun copyReloadAndBranches() = review { dir ->
        val log = File(output, "matrix.txt").apply { writeText("") }
        val saves = DesktopSaveManager(File(dir,"copies"))
        fun reload(label: String, original: GameSessionState): GameSessionState {
            assertTrue(saves.saveGame(1, original))
            val once = requireNotNull(saves.loadGame(1))
            assertTrue(saves.saveGame(1, once))
            val twice = requireNotNull(saves.loadGame(1))
            val arts = twice.unlockedSkills.intersect(echo.toSet())
            log.appendText("$label ${original.roomId} version=${original.progressionPrototypeVersion} " +
                "ap=${original.playerAp}->${once.playerAp}->${twice.playerAp} stable=${once == twice} " +
                "level=${twice.playerLevel} arts=$arts extra=${twice.unlockedSkills.intersect(extras)} " +
                "missing=${(original.unlockedSkills.intersect(passives + echo)) - twice.unlockedSkills}\n")
            assertEquals(label, once.playerAp, twice.playerAp)
            assertEquals(label, once.purchasedSkillNodes, twice.purchasedSkillNodes)
            assertEquals(label, once.unlockedSkills, twice.unlockedSkills)
            assertTrue(label, twice.unlockedSkills.containsAll(original.unlockedSkills.intersect(passives + echo)))
            return twice
        }
        for ((label, count) in listOf("opening196" to 6, "spire198" to 3, "source198" to 7, "hank" to 1)) {
            for (n in 1..count) reload("$label-$n", copyOf(label,n))
        }
        for (label in listOf("nova_blast_wave","nova_smoke_bomb","bridge","beast","nova_link","installed",
            "source_art_scan","nova_plasma_burst","source_art_construct","source_art_stasis","nova_rend_round",
            "before-reunion","reunion-finished","focus-available","correct-phrase","postgame")) {
            val state = reload(label, copyOf(label))
            if (label in echo) assertTrue(label in state.unlockedSkills)
            assertEquals(label, label == "postgame", echo.last() in state.unlockedSkills)
        }
        for (label in listOf("focus-available","postgame")) {
            val source = copyOf(label)
            for (mask in 0..3) {
                sessionStore.restore(source)
                assertTrue(sessionStore.resetPrototypeBuild("nova"))
                val free = sessionStore.state.value
                val nodes = branches.filterIndexed { i, _ -> mask and (1 shl i) != 0 }.flatten()
                for (id in nodes) {
                    assertTrue(sessionStore.purchasePrototypeNode(id))
                    assertFalse(sessionStore.purchasePrototypeNode(id))
                }
                val bought = sessionStore.state.value
                val cost = nodes.sumOf { Nova.nodes.getValue(it).costAp }
                assertEquals(free.playerAp - cost, bought.playerAp)
                assertEquals(source.unlockedSkills, bought.unlockedSkills)
                val loaded = reload("$label-$mask", bought)
                sessionStore.restore(loaded)
                val controller = battle()
                try {
                    val commands = controller.skillsForPlayer("nova").map { it.id }
                    val owned = controller.combatState!!.combatants.getValue("nova").combatant.talents.intersect(passives)
                    log.appendText("commands $label mask=$mask cost=$cost count=${commands.size} $commands passives=$owned\n")
                    assertEquals(passives, owned)
                    assertEquals((if (label == "postgame") 7 else 6) + mask.countOneBits(), commands.size)
                    assertEquals(commands.distinct(), commands)
                    assertTrue(commands.none { it in passives || it in extras })
                    assertEquals(Nova.BREAKER in nodes, Nova.BREAKER_SKILL in commands)
                    assertEquals(Nova.SCATTER in nodes, Nova.SCATTER_SKILL in commands)
                } finally { controller.close() }
                if (mask == 3) {
                    runBlocking { GameSessionPersistence(File(output, "both")).writeSlot(if (label=="postgame") 2 else 1, loaded) }
                }
            }
        }
        val full = copyOf("postgame")
        sessionStore.restore(reload("legacy-extra", full.copy(progressionPrototypeVersion=0, unlockedSkills=full.unlockedSkills+extras)))
        val controller = battle()
        try { log.appendText("legacy-extra commands=${controller.skillsForPlayer("nova").map { it.id }}\n") }
        finally { controller.close() }
    }

    @Test fun postgameDetailsAndDrawer() = review {
        val profile = copyOf("both", 2)
        assertTrue(saveManager.saveGame(1, profile))
        assertTrue(loadSlot(1))
        runBlocking { withTimeout(20000) { exploration.uiState.first { !it.isLoading && it.partyStatus.members.isNotEmpty() } } }
        val services = this
        val scope = TestScope()
        val controller = battle(scope)
        try {
            val list = controller.skillsForPlayer("nova")
            assertEquals(9, list.size)
            exploration.openPartyMemberDetails("nova")
            val details = runBlocking {
                withTimeout(10000) { exploration.uiState.first { it.partyMemberDetails != null }.partyMemberDetails!! }
            }
            val log = File(output, "details.txt")
            log.writeText("Details=${details.unlockedSkills}\nPassives=${details.attackUpgrades}\n" +
                "Commands=${list.map { it.name }}\nMissing=${list.map { it.name } - details.unlockedSkills.toSet()}\n")
            assertEquals(5, details.attackUpgrades.size)
            assertTrue(details.unlockedSkills.containsAll(list.map { it.name }))
            for (name in listOf("Arc Tether", "Hydraulic Kick", "Breaker Bolt", "Scatter Charge")) {
                assertEquals(name, "1 Momentum min", details.skillMinimums[name])
            }
            // Wait for the actual queue. A manually filled queue can leave activeTurnIndex stale.
            controller.onScreenReady()
            for (tick in 0 until 800) {
                scope.testScheduler.advanceTimeBy(50)
                scope.testScheduler.runCurrent()
                if (controller.lungeActorId.value != null) controller.onLungeFinished(controller.lungeToken.value)
                if (controller.missLungeActorId.value != null) controller.onMissLungeFinished(controller.missLungeToken.value)
                if (controller.buildHint.value != null) controller.dismissBuildHint()
                controller.selectReadyPlayer("nova")
                if (controller.awaitingAction.value == "nova") break
                if (controller.awaitingAction.value != null) controller.guard()
            }
            assertEquals("nova", controller.awaitingAction.value)
            assertEquals(list, controller.activePlayerSkills())
            controller.setBackgroundPaused(true)
            runDesktopComposeUiTest(width = 1280, height = 720) {
                setContent {
                    DesktopStarbornTheme(services) {
                        CompositionLocalProvider(LocalDesktopForeground provides false) {
                            DesktopCombatContent(services, listOf("distorted_sentinel"), {}, {}, {}, controller)
                        }
                    }
                }
                waitUntil(timeoutMillis = 15000) { onAllNodesWithTag("combat-action-skills").fetchSemanticsNodes().isNotEmpty() }
                mainClock.autoAdvance = false
                mainClock.advanceTimeBy(600)
                onNodeWithTag("combat-action-skills").assertIsEnabled()
                    .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
                mainClock.advanceTimeBy(500)
                val roots = onAllNodes(isRoot())
                File(output, "menu.txt").writeText(roots.fetchSemanticsNodes().indices.joinToString("\n") { roots[it].printToString() })
                val menu = onNode(hasScrollToIndexAction() and hasAnyDescendant(
                    hasText("Cooldowns count this character's turns.")))
                val scroller = menu.fetchSemanticsNode().id
                for ((i, skill) in list.withIndex()) {
                    onNode(SemanticsMatcher("ability list") { it.id == scroller }).performScrollToIndex(i + 1)
                    mainClock.advanceTimeBy(350)
                    val row = onNodeWithTag("combat-skill-${skill.id}").assertIsDisplayed()
                    val reason = controller.skillUnavailableReason("nova", skill)
                    if (reason == null) row.assertIsEnabled() else row.assertIsNotEnabled()
                    log.appendText("row=${i+1} ${skill.name} blocked=$reason\n")
                    if (i == 0 || i == list.lastIndex) {
                        ImageIO.write(onAllNodes(isRoot())[0].captureToImage().toAwtImage(), "png", File(output, "desktop-$i.png"))
                    }
                }
            }
        } finally { controller.close() }
    }
}
