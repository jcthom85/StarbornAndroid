package com.example.starborn

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.View
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.example.starborn.di.AppServices
import com.example.starborn.navigation.NavigationDestination
import com.example.starborn.navigation.NavigationHost
import com.example.starborn.ui.theme.StarbornTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

class AstraArcadeNavigationTest {
    @get:Rule val compose = createComposeRule()

    @Test fun showcaseCabinetsLaunchOnFirstTap() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val base = ApplicationProvider.getApplicationContext<Context>()
        val evidence = File(base.getExternalFilesDir(null), "astra-arcade-test").apply { mkdirs() }
        lateinit var services: AppServices
        lateinit var nav: NavHostController
        lateinit var hostView: View
        instrumentation.runOnMainSync { services = AppServices(IsolatedProgressionContext(base), true) }
        try {
            SystemClock.sleep(1000)
            instrumentation.runOnMainSync {
                assertTrue(services.startDebugScenario("burgfest_astra"))
                services.sessionStore.setRoom("astra_simulation_deck")
                val state = services.sessionStore.state.value
                val games = com.example.starborn.feature.exploration.presentation.AstraCatalog.arcades
                services.sessionStore.restore(state.copy(
                    arcadeProgress = games.associate { it.id to com.example.starborn.domain.session.ArcadeCabinetProgress(discovered = true, repaired = true, installed = true) },
                    completedMilestones = state.completedMilestones + setOf(
                        "ms_arcade_deep_mine_install_seen", "ms_arcade_canopy_hopper_install_seen",
                        "ms_arcade_spire_infiltrator_install_seen", "ms_arcade_slag_catcher_install_seen",
                        "ms_arcade_orbital_defense_install_seen", "ms_arcade_harmonic_pulse_install_seen")))
            }
            compose.mainClock.autoAdvance = false
            compose.setContent {
                StarbornTheme {
                    hostView = LocalView.current
                    nav = rememberNavController()
                    NavigationHost(navController = nav, providedServices = services,
                        initialDestination = NavigationDestination.Exploration.route)
                }
            }
            compose.mainClock.advanceTimeBy(3000)
            instrumentation.runOnMainSync { services.sessionStore.setRoom("astra_simulation_deck") }
            val cabinets = listOf(
                "Deep Mine Asteroid Drill" to "deep_mine_asteroid_drill",
                "Canopy Hopper" to "canopy_hopper",
                "Spire Infiltrator" to "spire_infiltrator",
                "Slag Catcher" to "slag_catcher",
                "Orbital Defense 2000" to "orbital_defense",
                "Harmonic Pulse" to "harmonic_pulse")
            lateinit var exploration: com.example.starborn.feature.exploration.viewmodel.ExplorationViewModel
            cabinets.forEach { (title, id) ->
                compose.mainClock.advanceTimeBy(1500)
                instrumentation.runOnMainSync {
                    exploration = androidx.lifecycle.ViewModelProvider(nav.getBackStackEntry(NavigationDestination.Exploration.route),
                        com.example.starborn.feature.exploration.viewmodel.ExplorationViewModelFactory(services))
                        .get(com.example.starborn.feature.exploration.viewmodel.ExplorationViewModel::class.java)
                }
                compose.waitUntil(10_000) {
                    compose.mainClock.advanceTimeBy(100)
                    exploration.uiState.value.actions.any { it.name == "arcade cabinets" }
                }
                instrumentation.runOnMainSync {
                    exploration.runtime.onActionSelected(exploration.uiState.value.actions.single { it.name == "arcade cabinets" })
                }
                compose.mainClock.advanceTimeBy(500)

                compose.waitUntil(30_000) {
                    compose.onAllNodesWithText("Arcade Cabinets").fetchSemanticsNodes().isNotEmpty()
                }
                compose.runOnIdle { assertFalse("The cabinet list should follow Android's timeout", hostView.keepScreenOn) }
                val cabinet = compose.onNodeWithText(title)
                if (!cabinet.isDisplayed()) {
                    compose.onNode(hasScrollAction() and hasAnyAncestor(isDialog()))
                        .performTouchInput { swipeUp() }
                    compose.mainClock.advanceTimeBy(800)
                }
                cabinet.assertIsDisplayed().performClick()
                // Arcade engines animate continuously; they are not Compose-idle screens.
                compose.mainClock.autoAdvance = false
                compose.mainClock.advanceTimeBy(1000)
                compose.waitForIdle()
                compose.runOnIdle { assertFalse("The arcade brief should follow Android's timeout", hostView.keepScreenOn) }
                SystemClock.sleep(1000)
                val screenshot = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
                File(evidence, "$id.png").outputStream().use {
                    screenshot.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
                screenshot.recycle()
                val startAction = when (id) {
                    "canopy_hopper" -> "START RUN"
                    "spire_infiltrator" -> "START INFILTRATION"
                    "slag_catcher" -> "START SHIFT"
                    "harmonic_pulse" -> "START RESONANCE"
                    else -> null
                }
                if (startAction != null) {
                    compose.onNodeWithText(startAction).performClick()
                    compose.mainClock.advanceTimeBy(1650)
                    compose.onNodeWithText(startAction).assertDoesNotExist()
                    compose.waitForIdle()
                    compose.runOnIdle { assertTrue("Running arcades should keep the screen awake", hostView.keepScreenOn) }
                    SystemClock.sleep(250)
                    val gameplay = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
                    File(evidence, "$id-gameplay.png").outputStream().use {
                        gameplay.compress(Bitmap.CompressFormat.PNG, 100, it)
                    }
                    gameplay.recycle()
                    if (id == "canopy_hopper") {
                        compose.onNodeWithText("PAUSE").performClick()
                        compose.mainClock.advanceTimeBy(300)
                        compose.runOnIdle { assertFalse("Pausing should release the display", hostView.keepScreenOn) }
                        compose.onNodeWithText("RESUME").performClick()
                        compose.mainClock.advanceTimeBy(300)
                        compose.runOnIdle { assertTrue("Resuming should keep the display awake again", hostView.keepScreenOn) }
                    }
                }
                instrumentation.runOnMainSync {
                    assertEquals(title, NavigationDestination.Arcade.route, nav.currentDestination?.route)
                    assertEquals(id, nav.currentBackStackEntry?.arguments?.getString("cabinetId"))
                    android.util.Log.i("AstraArcadeTest", "PASS first tap: $id")
                    assertTrue(nav.popBackStack())
                }
                compose.mainClock.advanceTimeBy(1500)
                compose.waitForIdle()
            }
            compose.runOnIdle {
                assertTrue("Exploration should keep the display awake", hostView.keepScreenOn)
                exploration.openMenuOverlay(showTutorial = false)
            }
            compose.mainClock.advanceTimeBy(500)
            compose.runOnIdle {
                assertFalse("The field menu should follow Android's timeout", hostView.keepScreenOn)
                exploration.closeMenuOverlay()
                exploration.runtime.onActionSelected(exploration.uiState.value.actions.single { it.name == "Great Frontier VHS" })
            }
            compose.mainClock.advanceTimeBy(500)
            compose.runOnIdle {
                assertTrue(exploration.uiState.value.isTapeDeckVisible)
                assertFalse("The idle film shelf should follow Android's timeout", hostView.keepScreenOn)
                exploration.playTapeTrack("vhs_tape_01", "gf_01_unpayable_debt")
            }
            compose.mainClock.advanceTimeBy(500)
            compose.runOnIdle {
                assertTrue("VHS playback should keep the display awake", hostView.keepScreenOn)
                exploration.stopTapeTrack()
            }
            compose.mainClock.advanceTimeBy(500)
            compose.runOnIdle { assertFalse("Ejecting should release the display", hostView.keepScreenOn) }
        } finally {
            instrumentation.runOnMainSync { services.release() }
        }
    }
}
