package com.example.starborn

import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.viewModelScope
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.example.starborn.di.AppServices
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.feature.combat.ui.CombatScreen
import com.example.starborn.feature.combat.viewmodel.CombatTutorialStep
import com.example.starborn.feature.combat.viewmodel.CombatViewModel
import com.example.starborn.feature.combat.viewmodel.CombatViewModelFactory
import com.example.starborn.ui.theme.StarbornTheme
import kotlinx.coroutines.cancel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class LoaderTutorialInstrumentedTest {
    @get:Rule val compose = createComposeRule()

    @Test fun prybarPinRequiresTheAbilitiesMenuThenAnEnemyTap() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val services = compose.runOnUiThread { AppServices(IsolatedProgressionContext(context), isTestSession = true) }
        val vm = compose.runOnUiThread {
            services.sessionStore.restore(GameSessionState(
                worldId = "world_1",
                hubId = "hub_1_homestead",
                roomId = "workshop_yard",
                playerId = "nova",
                partyMembers = listOf("nova"),
                activeQuests = setOf("w1_mq01"),
                completedMilestones = setOf("ms_w1_mq01_jed_talked")
            ))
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
            compose.onNodeWithTag("combat-enemy-faulted_loader", useUnmergedTree = true).performTouchInput { click() }
            compose.mainClock.advanceTimeBy(250)
            assertNotEquals(CombatTutorialStep.TARGET_PRYBAR_PIN, vm.combatTutorial.value?.step)
        } finally {
            compose.runOnUiThread {
                vm.runtime.close()
                vm.viewModelScope.cancel()
                services.release()
            }
        }
    }
}
