package com.example.starborn

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.viewModelScope
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.example.starborn.core.MoshiProvider
import com.example.starborn.di.AppServices
import com.example.starborn.domain.combat.CombatEngine
import com.example.starborn.domain.combat.SeededCombatRandom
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


class MomentumShieldInstrumentedTest {
    @get:Rule val compose = createComposeRule()

    @Test fun blockedAttackFundsTheTrainingKick() = play(post = false)
    @Test fun securityPostAllowsAFreeChoiceAndOneHandedCancel() = play(post = true)

    @Test fun scoutedRouteAlsoSupportsVoluntaryKick() = play(post = true, scouted = true)

    private fun play(post: Boolean, scouted: Boolean = false) {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val enemy = "acoustic_bulwark"
        val clock = AtomicLong(10000)
        val services = compose.runOnUiThread { AppServices(IsolatedProgressionContext(base), isTestSession = true) }
        val staged = File(base.filesDir, "$enemy-$scouted.json")
        val state = if (post && staged.isFile) {
            val earned = requireNotNull(MoshiProvider.instance.adapter(GameSessionState::class.java).fromJson(staged.readText()))
            assertEquals(scouted, "ms_w1_mq01_loader_inspected" in earned.completedMilestones)
            val storage = com.example.starborn.domain.session.GameSessionPersistence(File(base.cacheDir, "post-$scouted"))
            kotlinx.coroutines.runBlocking {
                storage.writeQuickSave(earned)
                requireNotNull(storage.readQuickSave()).also {
                    assertEquals(earned.roomId, it.roomId)
                    assertEquals(earned.unlockedSkills, it.unlockedSkills)
                }
            }
        } else GameSessionState(
            worldId = "world_1", hubId = "hub_1_homestead",
            roomId = if (post) "admin_security" else "workshop_dock",
            playerId = "nova", partyMembers = if (post) listOf("nova", "zeke") else listOf("nova"),
            activeQuests = setOf("w1_sq03"), unlockedSkills = setOf("nova_arc_tether", "nova_hydraulic_kick")
        )
        val vm = compose.runOnUiThread {
            services.itemRepository.load()
            services.sessionStore.restore(state)
            services.inventoryService.restore(state.inventory)
            CombatViewModel(
                services.worldDataSource, CombatEngine(statusRegistry = services.statusRegistry, random = kotlin.random.Random(17)),
                services.statusRegistry, services.sessionStore, services.inventoryService, services.itemRepository,
                services.levelingManager, services.progressionData, services.audioRouter, services.themeRepository,
                services.environmentThemeManager, services.encounterCoordinator, listOf(enemy),
                tutorialsEnabled = true, elapsedRealtime = clock::get, random = SeededCombatRandom(17)
            )
        }
        try {
            compose.mainClock.autoAdvance = false
            compose.setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides if (post) Density(density.density, 1.35f) else density) {
                    StarbornTheme {
                        CombatScreen(rememberNavController(), vm, services.audioCuePlayer,
                            suppressFlashes = true, suppressScreenshake = true, highContrastMode = post,
                            largeTouchTargets = post, showCombatActionText = true, showPlaytestControls = false,
                            oneHandedTargeting = true)
                    }
                }
            }
            fun waitFor(condition: () -> Boolean) {
                compose.waitUntil(12_000) {
                    compose.mainClock.advanceTimeBy(100)
                    if (vm.buildHint.value != null) compose.runOnUiThread { vm.dismissBuildHint() }
                    if (condition()) true else { clock.addAndGet(50); false }
                }
                compose.mainClock.advanceTimeBy(350)
            }
            fun capture(name: String) {
                compose.mainClock.advanceTimeBy(350)
                compose.waitForIdle()
                val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
                File(base.getExternalFilesDir(null), "shield-$post-$scouted-$name.png").outputStream().use {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
            }
            fun tap(tag: String) {
                compose.onNodeWithTag(tag, useUnmergedTree = true).assertIsDisplayed().performClick()
                compose.mainClock.advanceTimeBy(350)
            }
            fun button(text: String) {
                waitFor { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
                compose.onNodeWithText(text).performClick()
                compose.mainClock.advanceTimeBy(350)
            }
            fun target() = tap(if (post) "combat-confirm-enemy-target" else "combat-enemy-$enemy")
            fun ready() {
                waitFor { vm.atbMeters.value["nova"] == 1f && vm.lungeActorId.value == null }
                tap("combat-ready-nova")
            }
            fun shields() = vm.combatState!!.combatants.getValue(enemy).statusEffects.map { it.id }.toSet()
            fun aimKick() {
                tap("combat-command-abilities")
                compose.onNodeWithContentDescription("Use Hydraulic Kick").performScrollTo().performClick()
                compose.mainClock.advanceTimeBy(350)
            }
            waitFor { vm.combatTutorial.value != null }
            capture("brief")
            button(if (post) "Engage" else "Start Training")
            if (post) assertNull(vm.combatTutorial.value)
            ready()
            assertEquals(0, vm.runtime.momentumFor("nova"))
            val kick = vm.skillsForPlayer("nova").single { it.id == "nova_hydraulic_kick" }
            assertEquals("Need 1 more Momentum", vm.runtime.skillUnavailableReason("nova", kick))
            tap("combat-command-attack")
            target()
            if (!post) {
                waitFor { compose.onAllNodesWithText("Break The Guard").fetchSemanticsNodes().isNotEmpty() }
                capture("blocked")
                button("Break The Guard")
            }
            ready()
            assertEquals(1, vm.runtime.momentumFor("nova"))
            if (post) assertTrue(shields().containsAll(setOf("guard", "shield")))
            else assertTrue("invulnerable" in shields())
            aimKick()
            capture("target")
            if (post) {
                compose.onNodeWithText("Spend 1 Momentum", useUnmergedTree = true).assertIsDisplayed()
                compose.onNodeWithContentDescription("Cancel target selection").performClick()
                compose.mainClock.advanceTimeBy(350)
                assertEquals(1, vm.runtime.momentumFor("nova"))
                aimKick()
            }
            target()
            assertEquals(0, vm.runtime.momentumFor("nova"))
            assertTrue(shields().intersect(setOf("guard", "shield", "invulnerable")).isEmpty())
            if (!post) button("Finish The Fight")
            capture("stripped")
            assertNull(vm.combatTutorial.value)
        } finally {
            compose.runOnUiThread { vm.runtime.close(); vm.viewModelScope.cancel(); services.release() }
        }
    }
}
