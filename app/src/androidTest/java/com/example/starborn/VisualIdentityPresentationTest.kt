package com.example.starborn

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.viewModelScope
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.example.starborn.data.local.UserSettings
import com.example.starborn.di.AppServices
import com.example.starborn.feature.combat.ui.CombatScreen
import com.example.starborn.feature.combat.viewmodel.CombatViewModel
import com.example.starborn.feature.combat.viewmodel.CombatViewModelFactory
import com.example.starborn.feature.exploration.ui.ExplorationScreen
import com.example.starborn.feature.exploration.viewmodel.ExplorationViewModel
import com.example.starborn.feature.exploration.viewmodel.ExplorationViewModelFactory
import com.example.starborn.feature.exploration.ui.CinematicOverlay
import com.example.starborn.feature.mainmenu.MainMenuViewModel
import com.example.starborn.feature.mainmenu.ui.MainMenuScreen
import com.example.starborn.ui.theme.StarbornTheme
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.File

class VisualIdentityPresentationTest {
    @get:Rule val compose = createComposeRule()
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var services: AppServices

    @Before fun setup() {
        services = compose.runOnUiThread { AppServices(IsolatedProgressionContext(context), true) }
    }

    @After fun release() { compose.runOnUiThread { services.release() } }

    @Test fun portraitTitleKeepsActionsBelowTheDockedAstra() {
        val vm = compose.runOnUiThread { MainMenuViewModel(services) }
        try {
            compose.setContent { StarbornTheme {
                MainMenuScreen(vm, services.audioCuePlayer, services.audioRouter, UserSettings(),
                    onMusicVolumeChange = {}, onSfxVolumeChange = {}, onVoiceVolumeChange = {},
                    onToggleTutorials = {}, onToggleVignette = {}, onStartGame = {}, onStartHub = {},
                    onSlotLoaded = {}, showScenarioControls = false)
            } }
            compose.mainClock.advanceTimeBy(12_000)
            val title = compose.onRoot().fetchSemanticsNode().boundsInRoot
            val first = compose.onNodeWithText("New Game").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            assertTrue("The primary action should leave the center of the dock clear", first.top > title.top + title.height * .55f)
            compose.onNodeWithContentDescription("Settings").assertIsDisplayed()
            capture("title")
        } finally { compose.runOnUiThread { vm.viewModelScope.cancel() } }
    }

    @Test fun completedDinerSaveRevealsMasterProtocolOnFreshTitle() {
        val isolated = IsolatedProgressionContext(context)
        val slot = File(isolated.filesDir, "datastore/game_session_slot1.pb")
        slot.parentFile!!.mkdirs()
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().context.assets
            .open("source198/game_session_slot7.pb").use { input ->
                slot.outputStream().use { input.copyTo(it) }
            }
        val vm = compose.runOnUiThread {
            services.release()
            services = AppServices(isolated)
            MainMenuViewModel(services)
        }
        try {
            compose.waitUntil(15_000) { vm.newGamePlusUnlocked.value }
            compose.setContent { StarbornTheme {
                MainMenuScreen(vm, services.audioCuePlayer, services.audioRouter, UserSettings(),
                    onMusicVolumeChange = {}, onSfxVolumeChange = {}, onVoiceVolumeChange = {},
                    onToggleTutorials = {}, onToggleVignette = {}, onStartGame = {}, onStartHub = {},
                    onSlotLoaded = {}, showScenarioControls = false)
            } }
            compose.mainClock.advanceTimeBy(12_000)
            compose.onNodeWithText("Master Protocol available in New Game+").assertIsDisplayed()
            compose.onNodeWithTag("title-new-game").assertIsDisplayed()
            capture("title-complete")
        } finally { compose.runOnUiThread { vm.viewModelScope.cancel() } }
    }

    @Test fun galleryUsesTheAuthoredAstraDeparture() {
        val vm = compose.runOnUiThread { MainMenuViewModel(services) }
        try {
            val scene = requireNotNull(services.cinematicService.scene("scene_w2_astra_departure"))
            val index = scene.steps.indexOfFirst { it.imagePath?.endsWith("w2_astra_bridge_crew_v1.png") == true }
            assertTrue(index >= 0)
            val state = vm.buildScreeningCinematicState(scene, index)
            compose.mainClock.autoAdvance = false
            compose.setContent { StarbornTheme {
                CinematicOverlay(state, onAdvance = {}, disableFlashes = true, modifier = Modifier.fillMaxSize())
            } }
            compose.mainClock.advanceTimeBy(700)
            compose.onNodeWithText(state.step.text).assertIsDisplayed()
            capture("crew-left")
            compose.mainClock.advanceTimeBy(1_800)
            capture("crew")
            compose.mainClock.advanceTimeBy(2_100)
            capture("crew-end")
        } finally { compose.runOnUiThread { vm.viewModelScope.cancel() } }
    }

    @Test fun galleryShowsTheExplorableGlade() {
        kotlinx.coroutines.runBlocking {
            services.userSettingsStore.setTutorialsEnabled(false)
        }
        compose.mainClock.autoAdvance = false
        val vm = compose.runOnUiThread {
            assertTrue(services.startDebugScenario("w2_crash_start"))
            services.clearDebugBootstrap()
            services.sessionStore.setRoom("sector9_landing_glade")
            ExplorationViewModelFactory(services).create(ExplorationViewModel::class.java)
        }
        try {
            compose.waitUntil(15_000) { vm.uiState.value.currentRoom?.id == "sector9_landing_glade" && !vm.uiState.value.isLoading }
            compose.runOnIdle {
                services.tutorialManager.cancelAllScheduled()
                services.promptManager.discardMatching { true }
                vm.dismissNarration()
                vm.dismissEventAnnouncement()
            }
            compose.setContent { StarbornTheme {
                ExplorationScreen(vm, services.audioCuePlayer, services.uiEventBus, services.questPresentations)
            } }
            compose.mainClock.advanceTimeBy(4_000)
            compose.onNodeWithText("Overgrown Glade", ignoreCase = true).assertIsDisplayed()
            capture("exploration")
        } finally {
            compose.runOnUiThread { vm.runtime.close(); vm.viewModelScope.cancel() }
        }
    }

    @Test fun goldTargetFollowsTheSelectedEnemy() {
        val vm = compose.runOnUiThread {
            assertTrue(services.startDebugScenario("burgfest_boss"))
            services.sessionStore.restore(services.sessionStore.state.value.copy(
                worldId = "world_1", hubId = "hub_1_homestead", roomId = "mine_alpha"
            ))
            CombatViewModelFactory(services, listOf("echo_borer", "echo_borer"), false)
                .create(CombatViewModel::class.java).apply { setBackgroundPaused(true) }
        }
        try {
            compose.setContent { StarbornTheme {
                CombatScreen(rememberNavController(), vm, services.audioCuePlayer, suppressFlashes = true,
                    suppressScreenshake = true, highContrastMode = false, largeTouchTargets = false,
                    showCombatActionText = true, overlayPaused = true, showPlaytestControls = false)
            } }
            compose.waitUntil(10_000) { vm.enemyCombatantIds.size == 2 }
            val target = compose.onNodeWithContentDescription("Selected target", useUnmergedTree = true)
            val centers = vm.enemyCombatantIds.map { id ->
                compose.runOnIdle { vm.focusEnemyTarget(id) }
                val bounds = target.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                bounds.center.x
            }
            assertTrue("Focus should move to the other enemy", centers.distinct().size == 2)
            capture("combat")
        } finally { compose.runOnUiThread { vm.viewModelScope.cancel() } }
    }

    private fun capture(name: String) {
        val output = androidx.test.platform.app.InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")
        val folder = File(output?.let(::File) ?: context.getExternalFilesDir(null), "identity-review").apply { mkdirs() }
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        File(folder, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
