package com.example.starborn

import android.content.Context
import android.graphics.Bitmap
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.viewModelScope
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.example.starborn.di.AppServices
import com.example.starborn.core.MoshiProvider
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.feature.combat.ui.CombatScreen
import com.example.starborn.feature.combat.viewmodel.CombatTutorialStep
import com.example.starborn.feature.combat.viewmodel.CombatViewModel
import com.example.starborn.feature.combat.viewmodel.CombatViewModelFactory
import com.example.starborn.ui.theme.StarbornTheme
import kotlinx.coroutines.cancel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class LoaderTutorialInstrumentedTest {
    @get:Rule val compose = createComposeRule()

    @Test fun prybarPinRequiresTheAbilitiesMenuThenAnEnemyTap() = play(scouted = true)
    @Test fun unscoutedLoaderEarnsTetherAfterPin() = play(scouted = false)

    private fun play(scouted: Boolean) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val services = compose.runOnUiThread { AppServices(IsolatedProgressionContext(context), isTestSession = true) }
        val earned = InstrumentationRegistry.getArguments().getString("earnedLoader") == "true"
        val vm = compose.runOnUiThread {
            val snapshot = if (earned) {
                val input = File(context.filesDir, "faulted_loader-$scouted.json")
                requireNotNull(MoshiProvider.instance.adapter(GameSessionState::class.java).fromJson(input.readText()))
            } else GameSessionState(
                worldId = "world_1",
                hubId = "hub_1_homestead",
                roomId = "workshop_yard",
                playerId = "nova",
                partyMembers = listOf("nova"),
                activeQuests = setOf("w1_mq01"),
                progressionPrototypeVersion = com.example.starborn.domain.leveling.CrewBuildPrototype.VERSION,
                unlockedSkills = setOf("nova_arc_tether"),
                completedMilestones = setOf("ms_w1_mq01_jed_talked") +
                    if (scouted) setOf("ms_w1_mq01_loader_inspected") else emptySet()
            )
            services.sessionStore.restore(snapshot)
            services.inventoryService.restore(snapshot.inventory)
            CombatViewModelFactory(services, listOf("faulted_loader")).create(CombatViewModel::class.java)
        }
        try {
            compose.mainClock.autoAdvance = false
            compose.setContent {
                StarbornTheme {
                    CombatScreen(
                        rememberNavController(), vm, services.audioCuePlayer,
                        suppressFlashes = true, suppressScreenshake = true, highContrastMode = false,
                        largeTouchTargets = false, showCombatActionText = true, showPlaytestControls = false,
                        oneHandedTargeting = true
                    )
                }
            }
            compose.waitUntil(12_000) {
                compose.mainClock.advanceTimeBy(100)
                compose.onAllNodesWithText("Engage").fetchSemanticsNodes().isNotEmpty()
            }
            fun capture(name: String) {
                compose.mainClock.advanceTimeBy(300)
                compose.waitForIdle()
                val image = requireNotNull(InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot())
                val prefix = if (earned) "earned" else "loader"
                File(context.cacheDir, "$prefix-$scouted-$name.png").outputStream().use {
                    image.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
                image.recycle()
            }
            compose.onNodeWithText("Break Stability").assertIsDisplayed()
            compose.onNodeWithText(if (scouted) "Shock weakness" else "Inspect the Loader", substring = true).assertIsDisplayed()
            capture("start")
            compose.onNodeWithText("Engage").performSemanticsAction(SemanticsActions.OnClick)
            compose.waitUntil(5_000) {
                compose.mainClock.advanceTimeBy(100)
                compose.onAllNodesWithTag("combat-ready-jed").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithTag("combat-ready-jed").performSemanticsAction(SemanticsActions.OnClick)
            assertEquals(CombatTutorialStep.CHOOSE_JED_SKILLS, vm.combatTutorial.value?.step)
            compose.mainClock.advanceTimeBy(350)
            compose.onNodeWithText("Prybar Pin → Faulted Loader").assertDoesNotExist()
            compose.onNodeWithTag("combat-command-abilities", useUnmergedTree = true)
                .assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
            compose.mainClock.advanceTimeBy(350)
            compose.onNodeWithContentDescription("Use Prybar Pin").assertIsDisplayed()
                .performSemanticsAction(SemanticsActions.OnClick)
            compose.mainClock.advanceTimeBy(250)
            assertEquals(CombatTutorialStep.TARGET_PRYBAR_PIN, vm.combatTutorial.value?.step)
            compose.onNodeWithTag("combat-enemy-target-bar").assertDoesNotExist()
            val startingStability = vm.combatState!!.combatants.getValue("faulted_loader").stability
            compose.onNodeWithTag("combat-enemy-faulted_loader", useUnmergedTree = true).performTouchInput { click() }
            compose.mainClock.advanceTimeBy(250)
            assertNotEquals(CombatTutorialStep.TARGET_PRYBAR_PIN, vm.combatTutorial.value?.step)
            compose.waitUntil(8_000) {
                compose.mainClock.advanceTimeBy(100)
                vm.combatTutorial.value?.step == if (scouted) CombatTutorialStep.SELECT_NOVA_SKILL
                    else CombatTutorialStep.SELECT_NOVA_ATTACK
            }
            val stability = vm.combatState!!.combatants.getValue("faulted_loader").stability
            assertTrue("Pin should reduce Stability without breaking the Loader", stability in 1 until startingStability)
            compose.onNodeWithText("Stability", useUnmergedTree = true).assertIsDisplayed()
            // The state transition can precede the next Compose frame on a paused clock.
            capture("weakness")
            fun bank() = vm.runtime.momentumFor("nova")
            if (!scouted) {
                assertEquals(0, bank())
                compose.onNodeWithTag("combat-ready-nova").performClick()
                compose.mainClock.advanceTimeBy(350)
                val attack = compose.onNodeWithTag("combat-command-attack", useUnmergedTree = true)
                attack.performClick()
                compose.mainClock.advanceTimeBy(300)
                compose.onNodeWithContentDescription("Cancel targeting").performClick()
                compose.mainClock.advanceTimeBy(300)
                assertEquals(0, bank())
                assertEquals(CombatTutorialStep.CHOOSE_ATTACK, vm.combatTutorial.value?.step)
                attack.performClick()
                compose.mainClock.advanceTimeBy(300)
                compose.onNodeWithTag("combat-enemy-faulted_loader", useUnmergedTree = true).performTouchInput { click() }
                compose.waitUntil(8_000) {
                    compose.mainClock.advanceTimeBy(100)
                    compose.onAllNodesWithText("Exploit Weakness").fetchSemanticsNodes().isNotEmpty()
                }
                capture("earned")
                compose.onNodeWithText("Arc Tether needs at least 1 Momentum", substring = true).assertIsDisplayed()
                compose.onNodeWithText("Exploit Weakness").performClick()
                compose.mainClock.advanceTimeBy(350)
            } else {
                compose.onNodeWithText("Scouting gave you 1 Momentum. Tap Nova.").assertIsDisplayed()
            }
            assertEquals(1, bank())
            compose.onNodeWithTag("combat-ready-nova").performClick()
            compose.mainClock.advanceTimeBy(350)
            compose.onNodeWithTag("combat-command-abilities", useUnmergedTree = true).performClick()
            compose.mainClock.advanceTimeBy(350)
            fun aimTether() {
                compose.onNodeWithContentDescription("Use Arc Tether").performScrollTo().performClick()
                compose.mainClock.advanceTimeBy(350)
            }
            capture("abilities")
            aimTether()
            capture("target")
            compose.onNodeWithContentDescription("Cancel targeting").performClick()
            compose.mainClock.advanceTimeBy(350)
            assertEquals(1, bank())
            compose.onNodeWithTag("combat-command-abilities", useUnmergedTree = true).performClick()
            compose.mainClock.advanceTimeBy(350)
            aimTether()
            compose.onNodeWithTag("combat-enemy-faulted_loader", useUnmergedTree = true).performTouchInput { click() }
            compose.waitUntil(8_000) {
                compose.mainClock.advanceTimeBy(100)
                vm.combatTutorial.value == null ||
                    compose.onAllNodesWithText("Take your shot").fetchSemanticsNodes().isNotEmpty()
            }
            assertEquals(0, bank())
            if (!scouted && vm.combatTutorial.value == null) {
                capture("follow-up")
                assertEquals(null, vm.combatState?.outcome)
                assertTrue(vm.combatState!!.combatants.getValue("faulted_loader").stability > 0)
                return
            }
            compose.onNodeWithText("25% more damage", substring = true).assertIsDisplayed()
            capture("broken")
            compose.onNodeWithText("Take your shot").performClick()
            compose.mainClock.advanceTimeBy(300)
            capture("follow-up")
            val bonus = compose.onNodeWithText("Broken +25%", useUnmergedTree = true).assertIsDisplayed()
            val meter = compose.onNodeWithTag("combat-target-Faulted Loader", useUnmergedTree = true).assertIsDisplayed()
            assertTrue("The Loader's meter covers its Break bonus",
                bonus.fetchSemanticsNode().boundsInRoot.bottom <= meter.fetchSemanticsNode().boundsInRoot.top)
            assertEquals(null, vm.combatTutorial.value)
            assertEquals(null, vm.combatState?.outcome)
            if (earned) {
                // The first voluntary Nova command must still work after the guide lets go.
                compose.waitUntil(10_000) {
                    compose.mainClock.advanceTimeBy(100)
                    vm.atbMeters.value["nova"] == 1f && vm.lungeActorId.value == null
                }
                compose.mainClock.advanceTimeBy(300)
                compose.onNodeWithTag("combat-ready-nova").performClick()
                compose.mainClock.advanceTimeBy(350)
                capture("choice")
                compose.onNodeWithTag("combat-command-attack", useUnmergedTree = true).performClick()
                compose.mainClock.advanceTimeBy(350)
                compose.onNodeWithTag("combat-confirm-enemy-target").performClick()
                compose.mainClock.advanceTimeBy(350)
                assertEquals(1, bank())
                capture("banked")
                val tether = vm.skillsForPlayer("nova").single { it.id == "nova_arc_tether" }
                fun readyNova() {
                    compose.waitUntil(15_000) {
                        compose.mainClock.advanceTimeBy(100)
                        vm.atbMeters.value["nova"] == 1f && vm.lungeActorId.value == null
                    }
                    compose.mainClock.advanceTimeBy(300)
                    compose.onNodeWithTag("combat-ready-nova").performClick()
                    compose.mainClock.advanceTimeBy(350)
                }
                readyNova()
                // A pip does not bypass cooldown. Use another Basic if necessary.
                if (vm.runtime.skillUnavailableReason("nova", tether) != null) {
                    compose.onNodeWithTag("combat-command-attack", true).performClick()
                    compose.mainClock.advanceTimeBy(350)
                    compose.onNodeWithTag("combat-confirm-enemy-target").performClick()
                    compose.mainClock.advanceTimeBy(350)
                    readyNova()
                }
                assertEquals(null, vm.runtime.skillUnavailableReason("nova", tether))
                assertEquals(null, vm.combatTutorial.value)
                val saved = bank()
                assertTrue(saved >= 1)
                compose.onNodeWithTag("combat-command-abilities", true).performClick()
                compose.mainClock.advanceTimeBy(350)
                aimTether()
                capture("voluntary")
                compose.onNodeWithContentDescription("Cancel target selection").performClick()
                compose.mainClock.advanceTimeBy(350)
                assertEquals(saved, bank())
                compose.onNodeWithTag("combat-command-abilities", true).performClick()
                compose.mainClock.advanceTimeBy(350)
                aimTether()
                compose.onNodeWithTag("combat-confirm-enemy-target").performClick()
                compose.mainClock.advanceTimeBy(350)
                assertEquals(0, bank())
                capture("spent")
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
