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

    @Test fun compactScoutedWarningSurvivesLargerText() = play(vent = true, compact = true)

    private fun SemanticsNodeInteraction.assertFits() {
        val layouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        assertIsDisplayed().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult) {
            it(layouts)
        }
        val layout = layouts.single()
        val last = layout.lineCount - 1
        assertFalse("Ellipsized: ${layout.layoutInput.text}", layout.isLineEllipsized(last))
        assertEquals(layout.layoutInput.text.length, layout.getLineEnd(last))
        assertFalse("Clipped: ${layout.layoutInput.text} ${layout.size} ${layout.multiParagraph.height}", layout.didOverflowHeight)
    }

    private fun play(vent: Boolean, compact: Boolean = false) {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val args = androidx.test.platform.app.InstrumentationRegistry.getArguments()
        val large = compact || args.getString("large") == "true"
        val live = args.getString("live") == "true"
        val checkpoint = requireNotNull(MoshiProvider.instance.adapter(GameSessionState::class.java)
            .fromJson(if (args.getString("earned") == "true") File(base.filesDir, "launch5g.json").readText()
                else base.assets.open("playtest/world1/world1_w1_mq05.json").bufferedReader().use { it.readText() }))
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
                tutorialsEnabled = false, elapsedRealtime = { if (live) android.os.SystemClock.elapsedRealtime() else clock.get() }, random = SeededCombatRandom(17)
            )
        }
        try {
            compose.waitUntil(15_000) { vm.combatState != null }
            compose.mainClock.autoAdvance = false
            compose.setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides if (large) Density(density.density, if (compact) 1.3f else 1.35f) else density) {
                    StarbornTheme {
                        Box(if (compact) Modifier.heightIn(max = 610.dp) else Modifier) {
                            CombatScreen(rememberNavController(), vm, services.audioCuePlayer,
                                suppressFlashes = vent, suppressScreenshake = vent,
                                highContrastMode = false, largeTouchTargets = large, showCombatActionText = true)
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
                if (live) return
                compose.mainClock.advanceTimeBy(300)
                compose.waitForIdle()
                val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
                val prefix = if (compact) "warden-compact" else if (large) "warden-large" else "warden"
                File(base.getExternalFilesDir(null), "$prefix-$name.png").outputStream().use {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
            }
            val trace = File(base.getExternalFilesDir(null), "timing-$vent-$compact-$live.txt")
            trace.writeText("")
            fun log(label: String) {
                trace.appendText("$label wall=${android.os.SystemClock.elapsedRealtime()} sim=${clock.get()} " +
                    "bank=${vm.runtime.momentumFor("nova")} meters=${vm.atbMeters.value}\n")
            }
            log("start")
            advanceUntil {
                val ready = vm.atbMeters.value["nova"] == 1f && vm.runtime.firstShieldCue(vm.combatState!!) != null
                if (!ready) clock.addAndGet(40)
                ready
            }
            log("ready")
            compose.onNodeWithText("Nova · Attack to build Momentum", useUnmergedTree = true).assertIsDisplayed()
            capture("build")
            compose.onNodeWithTag("combat-ready-nova").performClick()
            compose.mainClock.advanceTimeBy(300)
            compose.onNodeWithTag("combat-command-attack").performClick()
            compose.mainClock.advanceTimeBy(250)
            log("before-attack")
            compose.onNodeWithTag("combat-target-${vm.enemies.single().name}", useUnmergedTree = true).performClick()
            log("after-attack")
            assertTrue(vm.runtime.momentumFor("nova") >= 1)
            compose.mainClock.advanceTimeBy(240)
            if (!live) {
                compose.onNodeWithText("Save Momentum for Arc Tether", useUnmergedTree = true).assertIsDisplayed()
                capture("banked")
            }
            // With the test clock, advance until both turn gauges and the warning are present.
            advanceUntil {
                val ready = WardenLockOn.active(vm.combatState!!, enemy) &&
                    listOf("nova", "zeke").all { vm.atbMeters.value[it] == 1f }
                if (!ready) clock.addAndGet(25)
                ready
            }
            // Let the old hint leave the animated warning before querying the new card.
            compose.mainClock.advanceTimeBy(400)
            compose.waitForIdle()
            log("paired")
            assertTrue(WardenLockOn.active(vm.combatState!!, enemy))
            val stage = compose.onNodeWithTag("combat-enemies")
            val bounds = stage.fetchSemanticsNode().boundsInRoot
            compose.onNodeWithTag("combat-preparation-$enemy").assertIsDisplayed()
            var readoutWidth = 0f
            if (compact) {
                val label = compose.onNodeWithTag("combat-target-${vm.enemies.single().name}", useUnmergedTree = true)
                    .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                readoutWidth = label.width / compose.density.density
                log("readout=$readoutWidth")
            }
            val intelLabel = compose.onNodeWithText("Vents scouted", substring = true, useUnmergedTree = true)
            if (vent) intelLabel.assertIsDisplayed() else intelLabel.assertDoesNotExist()
            capture(if (vent) "scouted" else "unscouted")
            compose.onNodeWithText("Shatter Blow → Arc Tether stops it\nTether first weakens it",
                useUnmergedTree = true).assertFits()
            if (!live) {
                compose.onNodeWithTag("combat-preparation-$enemy").performTouchInput { longClick() }
                compose.mainClock.advanceTimeBy(500)
                advanceUntil { vm.inspectedEnemyId.value == enemy }
                capture("inspect-$vent")
                val advice = compose.onNodeWithText("The shield grounds Shock.", substring = true, useUnmergedTree = true)
                // A paragraph can exceed the remaining viewport. A bounded gesture avoids
                // repeatedly scrolling to opposite edges on a paused Compose clock.
                compose.onNode(hasScrollAction() and hasAnyDescendant(
                    hasText("The shield grounds Shock.", substring = true)
                ), useUnmergedTree = true).performTouchInput { swipeUp() }
                compose.mainClock.advanceTimeBy(1000)
                advice.assertFits()
                capture("inspect-advice-$vent")
                compose.onNodeWithText("Close", ignoreCase = true).performClick()
                compose.mainClock.advanceTimeBy(500)
            }
            fun choose(actor: String, skill: String) {
                log("select-$actor")
                compose.onNodeWithTag("combat-ready-$actor").performClick()
                compose.mainClock.advanceTimeBy(300)
                compose.onNodeWithTag("combat-command-abilities").performClick()
                compose.mainClock.advanceTimeBy(300)
                compose.onNodeWithContentDescription("Use $skill").performScrollTo().performClick()
                compose.mainClock.advanceTimeBy(250)
                compose.onNodeWithTag("warden-hold-art", useUnmergedTree = true).assertDoesNotExist()
                if (actor == "nova") capture("tether-$vent")
                compose.onNodeWithTag("combat-target-${vm.enemies.single().name}", useUnmergedTree = true).performClick()
                log("commit-$actor")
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
            compose.onNodeWithTag(if (vent) "warden-field-seam" else "warden-field-relay", true).assertIsDisplayed()
            capture(if (vent) "seam" else "relay")
            if (vent) tether() else shatter()
            val signal = if (vent) "warden-vent" else "warden-wedge"
            // On short screens the target warning keeps the one available notice slot until the shot.
            val notice = if (compact && !vent) hasText("Discord cuts damage", substring = true) else hasTestTag(signal)
            advanceUntil { compose.onAllNodes(notice, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
            compose.mainClock.advanceTimeBy(320)
            compose.onNode(notice, useUnmergedTree = true).assertIsDisplayed()
            assertEquals(!vent, vm.combatState!!.authored.preparations.containsKey(enemy))
            assertEquals(if (vent) null else enemy, vm.combatState!!.authored.wedgedShield)
            compose.onNodeWithTag("warden-hold-art", useUnmergedTree = true).assertDoesNotExist()
            compose.onNodeWithTag(if (vent) "warden-field-vent" else "warden-field-wedge", true).assertIsDisplayed()
            capture(if (vent) "vent" else "wedge")
            compose.onNodeWithText(if (vent) "Burst stopped" else "Weaker burst", useUnmergedTree = true).assertFits()
            if (!live) assertEquals(if (vent) 0f else .82f, vm.atbMeters.value.getValue(enemy), .001f)
            log("resolved")
            if (!vent && !live) {
                advanceUntil {
                    val fired = vm.combatState!!.log.filterIsInstance<CombatLogEntry.PassiveTriggered>()
                        .any { it.label == WardenLockOn.GAP }
                    if (!fired || vm.atbMeters.value["nova"] != 1f) {
                        clock.addAndGet(50)
                        false
                    } else true
                }
                compose.onNodeWithTag("warden-field-gap", true).assertIsDisplayed()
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
            if (compact) assertTrue("Boss readout width was $readoutWidth dp", readoutWidth > 128f)
        } finally {
            compose.runOnUiThread {
                vm.runtime.close()
                vm.viewModelScope.cancel()
                services.release()
            }
        }
    }
}
