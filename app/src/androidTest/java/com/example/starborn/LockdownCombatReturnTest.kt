package com.example.starborn

import android.content.Context
import android.os.SystemClock
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.example.starborn.core.MoshiProvider
import com.example.starborn.di.AppServices
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.feature.combat.viewmodel.CombatViewModel
import com.example.starborn.feature.exploration.viewmodel.ExplorationViewModel
import com.example.starborn.navigation.CampaignNavigationHost
import com.example.starborn.navigation.NavigationDestination
import com.example.starborn.ui.theme.StarbornTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class LockdownCombatReturnTest {
    @get:Rule val compose = createComposeRule()

    @Test fun sweepAmbushAndLiftVictoryClearBothRooms() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val services = compose.runOnUiThread { AppServices(IsolatedProgressionContext(context), isTestSession = true) }
        val checkpoint = requireNotNull(MoshiProvider.instance.adapter(GameSessionState::class.java)
            .fromJson(context.assets.open("playtest/world1/world1_w1_mq04.json").bufferedReader().use { it.readText() }))
        lateinit var nav: NavHostController
        val field = NavigationDestination.Exploration.route
        val battle = NavigationDestination.Combat.route
        val sweep = "w1_launch_access_sweep"
        try {
            runBlocking { services.userSettingsStore.setTutorialsEnabled(false) }
            compose.runOnUiThread {
                services.restoreDebugCheckpoint(checkpoint.copy(roomId = "launch_access",
                    completedEvents = checkpoint.completedEvents + "w1_mq04_launch_access_pressure" + "w1_mq04_lift_pressure"))
            }
            compose.mainClock.autoAdvance = false
            compose.setContent {
                nav = rememberNavController()
                StarbornTheme { CampaignNavigationHost(navController = nav, providedServices = services, initialDestination = field) }
            }
            fun waitForScreen(route: String) = compose.waitUntil(30_000) {
                compose.mainClock.advanceTimeBy(100)
                compose.runOnUiThread { nav.currentDestination?.route == route }
            }
            waitForScreen(field)
            compose.mainClock.advanceTimeBy(500)
            val vm = compose.runOnUiThread {
                ViewModelProvider(nav.getBackStackEntry(field))[ExplorationViewModel::class.java]
            }
            fun waitForEnemy(id: String) {
                compose.waitUntil(10_000) {
                    compose.mainClock.advanceTimeBy(100)
                    compose.onAllNodesWithTag("engage-$id").fetchSemanticsNodes().isNotEmpty()
                }
            }
            fun win(room: String, party: String?) {
                waitForScreen(battle)
                compose.mainClock.advanceTimeBy(1200)
                val combat = compose.runOnUiThread {
                    ViewModelProvider(nav.getBackStackEntry(battle))[CombatViewModel::class.java]
                }
                compose.waitUntil(15_000) { combat.combatState != null }
                assertEquals(room, combat.encounterRoomId)
                assertEquals(party, combat.encounterSourcePartyId)
                compose.runOnUiThread { combat.instaWinBattle() }
                assertNotNull(combat.combatState?.outcome)
                fun button() = compose.onAllNodesWithTag("combat-spoils-continue")
                compose.waitUntil(20_000) { compose.mainClock.advanceTimeBy(100); button().fetchSemanticsNodes().isNotEmpty() }
                button()[0].performClick()
                compose.mainClock.advanceTimeBy(100)
                if (button().fetchSemanticsNodes().isNotEmpty()) button()[0].performClick()
                waitForScreen(field)
                compose.waitUntil(8_000) { compose.mainClock.advanceTimeBy(100); services.sessionStore.state.value.pendingBattleJson.isBlank() }
                val ui = vm.uiState.value
                assertEquals(room, ui.currentRoom?.id)
                assertEquals(emptyList<String>(), ui.enemies)
                assertTrue(ui.visualEnemyParties.toString(), ui.visualEnemyParties.isEmpty())
                assertNull(ui.enemyAggression)
                compose.mainClock.advanceTimeBy(1_200)
                combat.encounterEnemyIds.forEach { id ->
                    compose.onNodeWithTag("engage-$id").assertDoesNotExist()
                }
            }
            waitForEnemy("echo_borer")
            compose.waitUntil(20_000) { compose.mainClock.advanceTimeBy(100); vm.uiState.value.enemyAggression?.partyId == sweep }
            win("launch_access", sweep)
            assertEquals(true, services.sessionStore.state.value.enemyPartyStates[sweep]?.defeated)
            // The aggression ticker uses real time, independently of Compose animations.
            val deadline = SystemClock.elapsedRealtime() + 6_000
            compose.waitUntil(12_000) {
                compose.mainClock.advanceTimeBy(100)
                assertTrue(services.sessionStore.state.value.pendingBattleJson.isBlank())
                assertNull(vm.uiState.value.enemyAggression)
                SystemClock.elapsedRealtime() >= deadline
            }
            compose.runOnUiThread {
                assertEquals(field, nav.currentDestination?.route)
                vm.runtime.travel("north")
            }
            compose.waitUntil(10_000) { compose.mainClock.advanceTimeBy(100); vm.uiState.value.currentRoom?.id == "launch_lift" }
            waitForEnemy("acoustic_bulwark")
            compose.mainClock.advanceTimeBy(1_200)
            compose.onNodeWithTag("engage-acoustic_bulwark").performClick()
            win("launch_lift", null)
            assertTrue("clear_escape_gauntlet" in services.sessionStore.state.value.questTasksCompleted["w1_mq04"].orEmpty())
            compose.runOnUiThread {
                vm.engageEnemy("acoustic_bulwark")
                assertTrue(services.sessionStore.state.value.pendingBattleJson.isBlank())
                vm.runtime.travel("south")
            }
            compose.waitUntil(10_000) { compose.mainClock.advanceTimeBy(100); vm.uiState.value.currentRoom?.id == "launch_access" }
            assertTrue(vm.uiState.value.visualEnemyParties.isEmpty())
            assertTrue(vm.uiState.value.enemies.isEmpty())
            assertNull(vm.uiState.value.enemyAggression)
        } finally {
            compose.runOnUiThread { services.release() }
        }
    }
}
