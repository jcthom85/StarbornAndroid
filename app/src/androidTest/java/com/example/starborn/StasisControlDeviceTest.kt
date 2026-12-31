package com.example.starborn

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.viewModelScope
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.example.starborn.di.AppServices
import com.example.starborn.domain.combat.*
import com.example.starborn.feature.combat.ui.CombatScreen
import com.example.starborn.feature.combat.viewmodel.*
import com.example.starborn.ui.theme.StarbornTheme
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import java.io.File

class StasisControlDeviceTest {
    @get:Rule val compose = createComposeRule()
    private val base get() = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var folder: File
    private fun capture(name: String) {
        compose.waitForIdle()
        val picture = compose.onRoot().captureToImage().asAndroidBitmap()
        File(folder.apply { mkdirs() }, "$name.png").outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** Pause the phone layout at the same decision with and without post-control protection. */
    @Test fun inspectStasisBeforeAndDuringBossGrace() = inspect("current")
    @Test fun restoredLegacyStasisStillControls() = inspect("legacy", version = 0)
    @Test fun olderQuickSaveLoadsWithCurrentProtection() = inspect("migrated", version = 0, reload = true)
    @Test fun directTapShowsProtectionBeforeCommit() = inspect("direct", oneHanded = false)
    @Test fun cycleFromBossToUnprotectedEnemy() = inspect("cycle", mixed = true)
    @Test fun waveStillHitsTheWholeGroup() = inspect("wave", mixed = true, wave = true)

    @Test fun evadingWaveShowsMissAndLeavesTheOtherTargetStunned() =
        inspect("evade", mixed = true, wave = true, evade = true)

    @Test fun largerTextKeepsWarningVisible() = inspect("large", scale = 1.5f)

    private fun inspect(name: String, version: Int = 1, oneHanded: Boolean = true, reload: Boolean = false,
                        mixed: Boolean = false, wave: Boolean = false, evade: Boolean = false, scale: Float = 1f) {
        folder = File(base.getExternalFilesDir(null), "control-4l/$name")
        val warning = if (wave) "· Stun blocked" else "Freeze & Stun blocked"
        val partner = "hk_droid"
        val services = compose.runOnUiThread { AppServices(IsolatedProgressionContext(base), true) }
        val boss = "ascended_vale"
        compose.runOnUiThread {
            assertTrue(services.startDebugScenario("crew_build_late"))
            services.sessionStore.restore(services.sessionStore.state.value.copy(
                roomId = "source_center", worldId = "world_6", partyMemberHp = emptyMap(),
                partyMembers = World2Frames.crew, progressionPrototypeVersion = version,
                unlockedSkills = setOf("source_art_stasis", "nova_link") +
                    if (wave) setOf("nova_blast_wave") else emptySet(),
                purchasedSkillNodes = emptyMap()
            ))
        }
        if (reload) runBlocking {
            assertTrue(services.quickSave())
            assertEquals(0, services.quickSaveInfo()?.state?.progressionPrototypeVersion)
            assertTrue(services.loadQuickSave())
            assertEquals(1, services.sessionStore.state.value.progressionPrototypeVersion)
            assertTrue("source_art_stasis" in services.sessionStore.state.value.unlockedSkills)
        }
        val hasProtection = version == 1 || reload
        val vm = compose.runOnUiThread {
            if (evade) CombatViewModel(
                worldAssets = services.worldDataSource,
                combatEngine = services.combatEngine,
                statusRegistry = services.statusRegistry,
                sessionStore = services.sessionStore,
                inventoryService = services.inventoryService,
                itemCatalog = services.itemRepository,
                levelingManager = services.levelingManager,
                progressionData = services.progressionData,
                audioRouter = services.audioRouter,
                themeRepository = services.themeRepository,
                environmentThemeManager = services.environmentThemeManager,
                encounterCoordinator = services.encounterCoordinator,
                enemyIds = listOf(boss, partner),
                tutorialsEnabled = false,
                telemetry = services.playtestTelemetry,
                random = object : CombatRandom {
                    override fun nextDouble(from: Double, until: Double) = until - 0.0001
                    override fun nextInt(from: Int, until: Int) = from
                }
            ) else CombatViewModelFactory(services, if (mixed) listOf(boss, partner) else listOf(boss), false).create(CombatViewModel::class.java)
        }
        try {
            compose.waitUntil(15000) { vm.combatState != null }
            compose.runOnUiThread { World2Frames.stage(vm.runtime, active = "nova") }
            fun stage(grace: Int, forceEvade: Boolean = false) = compose.runOnUiThread {
                val state = requireNotNull(vm.combatState)
                val target = state.combatants.getValue(boss)
                assertTrue(target.combatant.ccRecoveryGrace)
                @Suppress("UNCHECKED_CAST")
                val flow = CombatController::class.java.getDeclaredField("_state").apply { isAccessible = true }
                    .get(vm.runtime) as kotlinx.coroutines.flow.MutableStateFlow<CombatState?>
                flow.value = state.copy(combatants = state.combatants + mapOf(
                    "nova" to state.combatants.getValue("nova").copy(momentum = 2),
                    boss to target.copy(ccGraceTurns = grace, combatant = if (forceEvade)
                        target.combatant.copy(stats = target.combatant.stats.copy(evasionBonus = 90.0))
                    else target.combatant)
                ))
            }
            stage(0)
            compose.setContent {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, scale)) {
                    StarbornTheme {
                        CombatScreen(rememberNavController(), vm, services.audioCuePlayer, suppressFlashes = true,
                            suppressScreenshake = true, highContrastMode = false, largeTouchTargets = false,
                            showCombatActionText = true, overlayPaused = true, oneHandedTargeting = oneHanded)
                    }
                }
            }
            fun record(name: String) {
                compose.mainClock.advanceTimeBy(400)
                capture(name)
                File(folder, "$name.txt").writeText(compose.onRoot(useUnmergedTree = true).printToString())
            }
            compose.mainClock.advanceTimeBy(600)
            compose.onNodeWithTag("combat-command-abilities").performClick()
            compose.mainClock.advanceTimeBy(400)
            val button = compose.onNodeWithContentDescription(if (wave) "Use Blast Wave" else "Use Stasis")
            fun expectWarning(shown: Boolean) {
                val text = compose.onNodeWithText(warning, substring = true, ignoreCase = true, useUnmergedTree = true)
                if (shown) text.assertIsDisplayed() else text.assertDoesNotExist()
            }
            button.performScrollTo().assertIsDisplayed().assertIsEnabled()
            record("available")
            expectWarning(false)
            for (turns in listOf(2, 1, 0, 2)) {
                stage(turns)
                compose.mainClock.advanceTimeBy(300)
                button.performScrollTo().assertIsDisplayed().assertIsEnabled()
                expectWarning(hasProtection && turns > 0)
            }
            record("protected")
            if (hasProtection) {
                val hint = vm.runtime.controlProtectionHint(vm.runtime.skillsForPlayer("nova")
                    .single { it.id == if (wave) "nova_blast_wave" else "source_art_stasis" }, vm.combatState)
                button.assert(SemanticsMatcher.expectValue(
                    androidx.compose.ui.semantics.SemanticsProperties.StateDescription, requireNotNull(hint)))
            }
            if (evade) {
                // Remove grace so an evade is the only reason for missing this target.
                stage(0, forceEvade = true)
                compose.mainClock.advanceTimeBy(300)
                expectWarning(false)
            }
            val before = requireNotNull(vm.combatState)
            // Auto-advancing to idle would skip the entire 720 ms impact bubble.
            if (evade) compose.mainClock.autoAdvance = false
            button.assertIsDisplayed().assertIsEnabled().performClick()
            if (evade) {
                val misses = compose.onAllNodesWithText("MISS!", useUnmergedTree = true)
                compose.waitUntil(5000) {
                    compose.mainClock.advanceTimeByFrame()
                    misses.fetchSemanticsNodes().isNotEmpty()
                }
                compose.mainClock.advanceTimeBy(160)
                misses.onFirst().assertIsDisplayed()
                capture("miss")
                compose.mainClock.autoAdvance = true
            }
            record("selected")
            if (!wave) {
                expectWarning(hasProtection)
                assertEquals(2, vm.combatState!!.combatants.getValue("nova").momentum)
                if (oneHanded) {
                    val confirm = compose.onNodeWithTag("combat-confirm-enemy-target")
                    confirm.assertIsDisplayed().assertHeightIsAtLeast(40.dp)
                    compose.onNodeWithText("Use Stasis", useUnmergedTree = true).assertIsDisplayed()
                    if (mixed) {
                        compose.onNodeWithContentDescription("Next enemy").performClick()
                        record("alternate")
                        expectWarning(false)
                    }
                    confirm.assertIsDisplayed().assertHeightIsAtLeast(40.dp).performTouchInput { click() }
                } else {
                    compose.onNodeWithTag("combat-enemy-$boss", useUnmergedTree = true).performTouchInput { click() }
                }
                record("confirmed")
            }
            val after = requireNotNull(vm.combatState)
            File(folder, "result.txt").writeText(after.log.drop(before.log.size).joinToString("\n"))
            assertEquals(0, after.combatants.getValue("nova").momentum)
            val actions = after.log.drop(before.log.size).filterIsInstance<CombatLogEntry.ActionQueued>()
            val action = actions.single { it.actorId == "nova" }.action as CombatAction.SkillUse
            val expected = when {
                wave -> setOf(boss, partner)
                mixed -> setOf(partner)
                else -> setOf(boss)
            }
            assertEquals(expected, action.targetIds.toSet())
            for (id in expected) {
                val target = after.combatants.getValue(id)
                if (evade && id == boss) {
                    assertEquals(before.combatants.getValue(id).hp, target.hp)
                    assertEquals("miss", after.log.drop(before.log.size).filterIsInstance<CombatLogEntry.Damage>()
                        .single { it.targetId == id }.element)
                } else assertTrue(target.hp < before.combatants.getValue(id).hp)
                val applied = target.statusEffects.map { it.id }.filter { it in setOf("freeze", "stun") }
                assertEquals(when {
                    id == boss && hasProtection -> emptyList()
                    wave -> listOf("stun")
                    else -> listOf("freeze", "stun")
                }, applied)
            }
        } finally {
            compose.runOnUiThread { vm.viewModelScope.cancel(); services.release() }
        }
    }
}
