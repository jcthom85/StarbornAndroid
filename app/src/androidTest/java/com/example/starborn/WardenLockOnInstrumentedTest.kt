package com.example.starborn

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.viewModelScope
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.example.starborn.core.MoshiProvider
import com.example.starborn.di.AppServices
import com.example.starborn.domain.combat.CombatEngine
import com.example.starborn.domain.combat.CombatLogEntry
import com.example.starborn.domain.combat.SeededCombatRandom
import com.example.starborn.domain.combat.WardenLockOn
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.feature.combat.ui.CombatScreen
import com.example.starborn.feature.combat.viewmodel.CombatViewModel
import com.example.starborn.ui.theme.StarbornTheme
import java.io.File
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.cancel
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class WardenLockOnInstrumentedTest {
    @get:Rule val compose = createComposeRule()

    @Test fun scoutedCrewStopsBurst() = play(vent = true)
    @Test fun unscoutedCrewWedgesShield() = play(vent = false)

    @Test fun compactWarningSurvivesLargerText() = play(vent = false, compact = true)

    private fun play(vent: Boolean, compact: Boolean = false) {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val checkpoint = requireNotNull(MoshiProvider.instance.adapter(GameSessionState::class.java)
            .fromJson(base.assets.open("playtest/world1/world1_w1_mq05.json").bufferedReader().use { it.readText() }))
        val intel = "ms_w1_warden_vent_intel"
        val enemy = "the_iron_warden"
        val clock = AtomicLong(10000)
        lateinit var services: AppServices
        lateinit var vm: CombatViewModel
        compose.runOnUiThread {
            services = AppServices(IsolatedProgressionContext(base))
            services.itemRepository.load()
            services.restoreDebugCheckpoint(checkpoint.copy(roomId = "launch_bay", completedMilestones =
                if (vent) checkpoint.completedMilestones + intel else checkpoint.completedMilestones - intel))
            vm = CombatViewModel(
                services.worldDataSource, CombatEngine(statusRegistry = services.statusRegistry, random = kotlin.random.Random(17)),
                services.statusRegistry, services.sessionStore, services.inventoryService, services.itemRepository,
                services.levelingManager, services.progressionData, services.audioRouter, services.themeRepository,
                services.environmentThemeManager, services.encounterCoordinator, listOf(enemy),
                tutorialsEnabled = false, elapsedRealtime = clock::get, random = SeededCombatRandom(17)
            )
        }
        try {
            compose.waitUntil(15_000) { vm.combatState != null }
            compose.mainClock.autoAdvance = false
            compose.setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides if (compact) Density(density.density, 1.3f) else density) {
                    StarbornTheme {
                        Box(if (compact) Modifier.heightIn(max = 610.dp) else Modifier) {
                            CombatScreen(rememberNavController(), vm, services.audioCuePlayer,
                                suppressFlashes = vent, suppressScreenshake = vent,
                                highContrastMode = false, largeTouchTargets = compact, showCombatActionText = true)
                        }
                    }
                }
            }
            fun advanceUntil(condition: () -> Boolean) {
                compose.waitUntil(15_000) {
                    compose.mainClock.advanceTimeBy(64)
                    if (vm.buildHint.value != null) compose.runOnUiThread { vm.dismissBuildHint() }
                    condition()
                }
                compose.mainClock.advanceTimeBy(160)
            }
            fun capture(name: String) {
                val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
                val prefix = if (compact) "warden-compact" else "warden"
                File(base.getExternalFilesDir(null), "$prefix-$name.png").outputStream().use {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
            }
            // Advance ATB to the choice, then leave the simulation clock still while tapping.
            advanceUntil {
                val ready = listOf("nova", "zeke").all { vm.atbMeters.value[it] == 1f }
                if (!ready) clock.addAndGet(25)
                ready
            }
            assertTrue(WardenLockOn.active(vm.combatState!!, enemy))
            val stage = compose.onNodeWithTag("combat-enemies")
            val bounds = stage.fetchSemanticsNode().boundsInRoot
            compose.onNodeWithTag("combat-preparation-$enemy").assertIsDisplayed()
            if (compact) {
                val label = compose.onNodeWithTag("combat-target-${vm.enemies.single().name}", useUnmergedTree = true)
                    .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                assertTrue("Boss readout should stay readable at large text", label.width > with(compose.density) { 128.dp.toPx() })
            }
            val intelLabel = compose.onNodeWithText("Vents scouted", substring = true, useUnmergedTree = true)
            if (vent) intelLabel.assertIsDisplayed() else intelLabel.assertDoesNotExist()
            compose.onNodeWithText("Shatter Blow → Arc Tether", substring = true, useUnmergedTree = true)
                .assertIsDisplayed()
            capture(if (vent) "scouted" else "unscouted")
            fun choose(actor: String, skill: String) {
                compose.onNodeWithTag("combat-ready-$actor").performClick()
                compose.mainClock.advanceTimeBy(300)
                compose.onNodeWithTag("combat-command-abilities").performClick()
                compose.mainClock.advanceTimeBy(300)
                compose.onNodeWithContentDescription("Use $skill").performScrollTo().performClick()
                compose.mainClock.advanceTimeBy(250)
                compose.onNodeWithTag("warden-hold-art", useUnmergedTree = true).assertDoesNotExist()
                compose.onNodeWithTag("combat-target-${vm.enemies.single().name}", useUnmergedTree = true).performClick()
            }
            fun shatter() = choose("zeke", "Shatter Blow")
            fun tether() = choose("nova", "Arc Tether")
            if (vent) shatter() else tether()
            val response = if (vent) "Arc Tether" else "Shatter Blow"
            advanceUntil {
                compose.onAllNodesWithText(response, substring = true, useUnmergedTree = true)
                    .fetchSemanticsNodes().isNotEmpty() && vm.lungeActorId.value == null
            }
            assertEquals(bounds, stage.fetchSemanticsNode().boundsInRoot)
            if (vent) {
                advanceUntil { compose.onAllNodesWithTag("warden-hold-art", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
                compose.onNodeWithTag("warden-hold-art", useUnmergedTree = true).assertIsDisplayed()
            } else compose.onNodeWithTag("warden-hold-art", useUnmergedTree = true).assertDoesNotExist()
            capture(if (vent) "seam" else "relay")
            if (vent) tether() else shatter()
            val signal = if (vent) "warden-vent" else "warden-wedge"
            // On short screens the target warning keeps the one available notice slot until the shot.
            val notice = if (compact) hasText("Discord cuts damage", substring = true) else hasTestTag(signal)
            advanceUntil { compose.onAllNodes(notice, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
            compose.mainClock.advanceTimeBy(320)
            compose.onNode(notice, useUnmergedTree = true).assertIsDisplayed()
            assertEquals(!vent, vm.combatState!!.authored.preparations.containsKey(enemy))
            assertEquals(if (vent) null else enemy, vm.combatState!!.authored.wedgedShield)
            compose.onNodeWithTag("warden-hold-art", useUnmergedTree = true).assertDoesNotExist()
            capture(if (vent) "vent" else "wedge")
            if (!vent) {
                advanceUntil {
                    val fired = vm.combatState!!.log.filterIsInstance<CombatLogEntry.PassiveTriggered>()
                        .any { it.label == WardenLockOn.GAP }
                    if (!fired || vm.atbMeters.value["nova"] != 1f) {
                        clock.addAndGet(50)
                        false
                    } else true
                }
                capture("gap")
                assertEquals(enemy, vm.combatState!!.authored.wedgedShield)
                compose.onNodeWithTag("combat-ready-nova").performClick()
                compose.mainClock.advanceTimeBy(300)
                compose.onNodeWithTag("combat-command-attack").performClick()
                compose.mainClock.advanceTimeBy(250)
                compose.onNodeWithTag("warden-hold-art", useUnmergedTree = true).assertDoesNotExist()
                compose.onNodeWithTag("combat-target-${vm.enemies.single().name}", useUnmergedTree = true).performClick()
                advanceUntil { vm.combatState!!.authored.wedgedShield == null }
                assertTrue(vm.combatState!!.combatants.getValue(enemy).statusEffects.any { it.id == "shield" })
            }
        } finally {
            compose.runOnUiThread {
                vm.runtime.close()
                vm.viewModelScope.cancel()
                services.release()
            }
        }
    }
}
