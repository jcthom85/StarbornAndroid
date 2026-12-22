package com.example.starborn

import android.content.Context
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.example.starborn.di.AppServices
import com.example.starborn.domain.prompt.TutorialPrompt
import com.example.starborn.domain.tutorial.TutorialEntry
import com.example.starborn.feature.exploration.ui.*
import com.example.starborn.feature.exploration.ui.hud.DirectionIndicatorsOverlay
import com.example.starborn.feature.exploration.viewmodel.*
import com.example.starborn.ui.theme.StarbornTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class ExplorationNavigationInstrumentedTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun administratorCentersAboveItsEscortAndEitherSpriteStartsTheirSharedParty() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val services = compose.runOnUiThread {
            AppServices(IsolatedProgressionContext(context), isTestSession = true)
        }
        lateinit var vm: ExplorationViewModel
        var opponents by mutableStateOf<List<String>>(emptyList())
        var hubReturns = 0
        try {
            runBlocking {
                services.userSettingsStore.setTutorialsEnabled(false)
                services.userSettingsStore.setEnvironmentalEffectsQuality(
                    com.example.starborn.data.local.EnvironmentalEffectsQuality.OFF
                )
            }
            compose.runOnUiThread {
                assertTrue(services.debugScenarioError, services.startDebugScenario("w3_lockdown_escape"))
                services.clearDebugBootstrap()
                services.sessionStore.restore(services.sessionStore.state.value.copy(
                    roomId = "spire_landing_pad_roof",
                    roomStates = services.sessionStore.state.value.roomStates +
                        ("spire_landing_pad_roof" to mapOf("encounter_cleared:aero_drone|heavy_mech" to true))
                ))
                vm = ExplorationViewModelFactory(services).create(ExplorationViewModel::class.java)
            }
            compose.waitUntil(15_000) {
                vm.uiState.value.currentRoom?.id == "spire_landing_pad_roof" && !vm.uiState.value.isLoading
            }
            compose.runOnUiThread {
                services.tutorialManager.cancelAllScheduled()
                services.promptManager.discardMatching { true }
            }
            compose.setContent {
                StarbornTheme {
                    ExplorationScreen(
                        vm, services.audioCuePlayer, services.uiEventBus, services.questPresentations,
                        modifier = Modifier.testTag("administrator-exploration-room"),
                        onEnemySelected = { enemies, _ -> opponents = enemies },
                        onReturnToHub = { hubReturns++ },
                        isTestSession = true
                    )
                }
            }
            val boss = compose.onNodeWithTag("engage-administrator_boss")
            compose.runOnUiThread {
                vm.dismissNarration()
                vm.dismissEventAnnouncement()
            }
            compose.waitForIdle()
            val escort = compose.onNodeWithTag("engage-aero_drone")
            val bounds = boss.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            val drone = escort.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            val room = compose.onNodeWithTag("administrator-exploration-room").fetchSemanticsNode().boundsInRoot
            assertEquals(room.center.x, bounds.center.x, 2f)
            assertTrue(drone.center.x > bounds.center.x)
            assertTrue(drone.width < bounds.width * .6f)
            compose.onNodeWithContentDescription("Upper City map").assertIsDisplayed()
                .performTouchInput { click() }
            compose.runOnIdle {
                assertEquals("The map control must win taps where the boss overlaps it", 1, hubReturns)
                assertTrue(opponents.isEmpty())
            }
            val screenshot = java.io.File(compose.activity.getExternalFilesDir(null), "administrator-exploration.png")
            val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
            screenshot.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
            escort.performClick()
            compose.waitUntil(5_000) { opponents.isNotEmpty() }
            assertEquals(listOf("administrator_boss", "aero_drone"), opponents)
        } finally {
            compose.runOnUiThread { runCatching { vm.runtime.close() }; services.release() }
        }
    }

    @Test fun titanFillsTheCenterOfExplorationAndStartsTheSameEncounter() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val services = compose.runOnUiThread {
            AppServices(IsolatedProgressionContext(context), isTestSession = true)
        }
        lateinit var vm: ExplorationViewModel
        var opponents by mutableStateOf<List<String>>(emptyList())
        try {
            runBlocking {
                services.userSettingsStore.setTutorialsEnabled(false)
                services.userSettingsStore.setEnvironmentalEffectsQuality(
                    com.example.starborn.data.local.EnvironmentalEffectsQuality.OFF
                )
            }
            compose.runOnUiThread {
                assertTrue(services.debugScenarioError, services.startDebugScenario("boss_titan_walker"))
                services.clearDebugBootstrap()
                vm = ExplorationViewModelFactory(services).create(ExplorationViewModel::class.java)
            }
            compose.waitUntil(15_000) {
                vm.uiState.value.currentRoom?.id == "foundry_titan_dock" && !vm.uiState.value.isLoading
            }
            compose.runOnUiThread {
                services.tutorialManager.cancelAllScheduled()
                services.promptManager.discardMatching { true }
            }
            compose.setContent {
                StarbornTheme {
                    ExplorationScreen(
                        vm, services.audioCuePlayer, services.uiEventBus, services.questPresentations,
                        modifier = Modifier.testTag("titan-exploration-room"),
                        onEnemySelected = { enemies, _ -> opponents = enemies },
                        isTestSession = true
                    )
                }
            }
            val titan = compose.onNodeWithTag("engage-titan_walker_boss")
            val bounds = titan.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            val room = compose.onNodeWithTag("titan-exploration-room").fetchSemanticsNode().boundsInRoot
            assertEquals(room.center.x, bounds.center.x, 2f)
            assertTrue("Titan should occupy most of the room width", bounds.width >= room.width * 0.62f)
            val screenshot = java.io.File(compose.activity.getExternalFilesDir(null), "titan-exploration.png")
            val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
            screenshot.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
            titan.performClick()
            compose.waitUntil(5_000) { opponents.isNotEmpty() }
            assertEquals(listOf("titan_walker_boss"), opponents)
        } finally {
            compose.runOnUiThread { runCatching { vm.runtime.close() }; services.release() }
        }
    }

    @Test fun elaraPillOpensTheReunionBesideTheHunterKiller() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val services = compose.runOnUiThread {
            AppServices(IsolatedProgressionContext(context), isTestSession = true)
        }
        lateinit var vm: ExplorationViewModel
        try {
            runBlocking {
                services.userSettingsStore.setTutorialsEnabled(false)
                services.userSettingsStore.setEnvironmentalEffectsQuality(
                    com.example.starborn.data.local.EnvironmentalEffectsQuality.OFF
                )
            }
            compose.runOnUiThread {
                assertTrue(services.debugScenarioError, services.startDebugScenario("w5_anchor_chamber"))
                services.clearDebugBootstrap()
                services.sessionStore.setQuestTaskCompleted("w5_mq24", "enter_chamber", true)
                vm = ExplorationViewModelFactory(services).create(ExplorationViewModel::class.java)
            }
            compose.waitUntil(15_000) {
                vm.uiState.value.currentRoom?.id == "deep_anchor_chamber" && !vm.uiState.value.isLoading
            }
            compose.setContent {
                StarbornTheme {
                    ExplorationScreen(
                        vm, services.audioCuePlayer, services.uiEventBus, services.questPresentations,
                        isTestSession = true
                    )
                }
            }
            compose.runOnUiThread {
                services.tutorialManager.cancelAllScheduled()
                services.promptManager.discardMatching { true }
                vm.dismissNarration()
                vm.dismissEventAnnouncement()
            }
            compose.onNodeWithTag("engage-hk_droid").assertIsDisplayed()
            compose.onNodeWithTag("npc-elara").assertIsDisplayed().performTouchInput { click() }
            compose.waitUntil(5_000) {
                vm.uiState.value.activeDialogue?.line?.id == "elara_w5_mq24_reunion"
            }
        } finally {
            compose.runOnUiThread { runCatching { vm.runtime.close() }; services.release() }
        }
    }

    @Test fun spirePatrolShowsCountdownBeforeStartingCombat() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val services = compose.runOnUiThread {
            AppServices(IsolatedProgressionContext(context), isTestSession = true)
        }
        lateinit var vm: ExplorationViewModel
        var opponents by mutableStateOf<List<String>>(emptyList())
        try {
            runBlocking {
                services.userSettingsStore.setTutorialsEnabled(false)
                services.userSettingsStore.setEnvironmentalEffectsQuality(
                    com.example.starborn.data.local.EnvironmentalEffectsQuality.OFF
                )
            }
            compose.runOnUiThread {
                assertTrue(services.startDebugScenario("tut_npc_dialogue"))
                services.clearDebugBootstrap()
                services.sessionStore.restore(services.sessionStore.state.value.copy(
                    worldId = "world_3",
                    hubId = "hub_6_upper_city",
                    roomId = "spire_landing_pad_scale_03",
                    activeQuests = emptySet(),
                    completedQuests = emptySet(),
                    completedMilestones = emptySet(),
                    pendingBattleJson = ""
                ))
                vm = ExplorationViewModelFactory(services).create(ExplorationViewModel::class.java)
            }
            compose.waitUntil(15_000) {
                vm.uiState.value.currentRoom?.id == "spire_landing_pad_scale_03" &&
                    !vm.uiState.value.isLoading
            }
            compose.runOnUiThread {
                services.tutorialManager.cancelAllScheduled()
                services.promptManager.discardMatching { true }
            }
            compose.setContent {
                StarbornTheme {
                    ExplorationScreen(
                        vm, services.audioCuePlayer, services.uiEventBus, services.questPresentations,
                        onEnemySelected = { enemies, _ -> opponents = enemies },
                        isTestSession = true
                    )
                }
            }
            compose.waitUntil(5_000) {
                compose.onAllNodesWithTag("patrol-warning").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithTag("patrol-warning").assertIsDisplayed()
            compose.runOnIdle {
                assertTrue(opponents.isEmpty())
                assertTrue(services.sessionStore.state.value.pendingBattleJson.isBlank())
            }
            compose.waitUntil(20_000) { opponents.isNotEmpty() }
            compose.runOnIdle {
                assertEquals(listOf("corporate_assassin"), opponents)
                assertTrue(services.sessionStore.state.value.pendingBattleJson.isNotBlank())
            }
        } finally {
            compose.runOnUiThread { runCatching { vm.runtime.close() }; services.release() }
        }
    }

    @Test fun worldOneUnavailableActionShowsItsHintOnScreen() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val services = compose.runOnUiThread { AppServices(IsolatedProgressionContext(context), isTestSession = true) }
        lateinit var vm: ExplorationViewModel
        try {
            runBlocking { services.userSettingsStore.setTutorialsEnabled(false) }
            compose.runOnUiThread {
                services.sessionStore.restore(com.example.starborn.domain.session.GameSessionState(
                    worldId = "world_1", hubId = "hub_1_homestead", roomId = "workshop_dock",
                    playerId = "nova", partyMembers = listOf("nova")
                ))
                vm = ExplorationViewModelFactory(services).create(ExplorationViewModel::class.java)
            }
            compose.waitUntil(15_000) { vm.uiState.value.currentRoom?.id == "workshop_dock" }
            compose.setContent {
                StarbornTheme {
                    ExplorationScreen(vm, services.audioCuePlayer, services.uiEventBus, services.questPresentations, isTestSession = true)
                }
            }
            compose.runOnIdle {
                vm.onActionSelected(vm.uiState.value.actions.single { it.name == "loader" })
            }
            val hint = "Speak to Foreman Boggs about certification before practicing with the loader."
            compose.waitUntil(5_000) {
                compose.onAllNodesWithText(hint, substring = true).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText(hint, substring = true).assertIsDisplayed()
        } finally {
            compose.runOnUiThread { runCatching { vm.runtime.close() }; services.release() }
        }
    }

    @Test fun hardwareMovementWorksWithWasdAndArrowsAfterClosingAnInspection() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val services = compose.runOnUiThread { AppServices(IsolatedProgressionContext(context), isTestSession = true) }
        lateinit var vm: ExplorationViewModel
        try {
            runBlocking {
                services.userSettingsStore.setTutorialsEnabled(false)
                services.userSettingsStore.setEnvironmentalEffectsQuality(com.example.starborn.data.local.EnvironmentalEffectsQuality.OFF)
            }
            compose.runOnUiThread {
                assertTrue(services.startDebugScenario("tut_npc_dialogue"))
                services.clearDebugBootstrap()
                services.sessionStore.restore(services.sessionStore.state.value.copy(
                    worldId = "world_3", hubId = "hub_6_upper_city", roomId = "spire_laundry_service",
                    activeQuests = emptySet(), completedQuests = setOf("w3_mq12"),
                    completedMilestones = setOf("ms_w3_mq12_complete"), questTasksCompleted = emptyMap()
                ))
                vm = ExplorationViewModelFactory(services).create(ExplorationViewModel::class.java)
            }
            compose.waitUntil(15_000) { vm.uiState.value.currentRoom?.id == "spire_laundry_service" && !vm.uiState.value.isLoading }
            compose.runOnUiThread {
                services.tutorialManager.cancelAllScheduled()
                services.promptManager.discardMatching { true }
            }
            compose.mainClock.autoAdvance = false
            compose.setContent {
                StarbornTheme {
                    ExplorationScreen(vm, services.audioCuePlayer, services.uiEventBus, services.questPresentations, isTestSession = true)
                }
            }
            compose.mainClock.advanceTimeBy(2_000)
            compose.waitForIdle()
            val instrumentation = InstrumentationRegistry.getInstrumentation()
            fun key(code: Int) = instrumentation.sendKeyDownUpSync(code)
            fun move(code: Int, expected: String) {
                key(code)
                compose.waitUntil(5_000) { vm.uiState.value.currentRoom?.id == expected }
                compose.mainClock.advanceTimeBy(2_000)
                compose.waitForIdle()
            }
            compose.runOnUiThread { vm.showInspection("Read this before moving.") }
            compose.waitUntil(5_000) { vm.uiState.value.narrationPrompt?.message == "Read this before moving." }
            compose.mainClock.advanceTimeBy(100)
            compose.waitForIdle()
            key(KeyEvent.KEYCODE_W)
            assertEquals("spire_laundry_service", vm.uiState.value.currentRoom?.id)
            key(KeyEvent.KEYCODE_ENTER)
            compose.waitUntil(5_000) { vm.uiState.value.narrationPrompt == null }
            compose.mainClock.advanceTimeBy(100)
            compose.waitForIdle()
            move(KeyEvent.KEYCODE_W, "spire_staff_checkpoint")
            move(KeyEvent.KEYCODE_DPAD_DOWN, "spire_laundry_service")
            move(KeyEvent.KEYCODE_D, "spire_prism_gallery")
            move(KeyEvent.KEYCODE_DPAD_LEFT, "spire_laundry_service")
            move(KeyEvent.KEYCODE_S, "spire_uniform_sorting")
            move(KeyEvent.KEYCODE_DPAD_UP, "spire_laundry_service")
            move(KeyEvent.KEYCODE_A, "spire_laundry_scale_01")
            move(KeyEvent.KEYCODE_DPAD_RIGHT, "spire_laundry_service")
        } finally {
            compose.runOnUiThread { runCatching { vm.runtime.close() }; services.release() }
        }
    }

    @Test fun upperNoticeKeepsMenuStableAndSouthExitClearAtBothPortraitHeights() {
        var height by mutableStateOf(720)
        var showNotice by mutableStateOf(false)
        var menu=0;var south=0
        compose.setContent { MaterialTheme {
            CompositionLocalProvider(LocalDensity provides Density(1f)) {
                Box(Modifier.size(360.dp,height.dp).testTag("viewport")) {
                    ExplorationBottomControls(
                        onOpenMenu = { menu++ },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                    if (showNotice) {
                        Box(Modifier.align(Alignment.TopCenter).padding(top = 104.dp)
                            .fillMaxWidth().height(58.dp).testTag("notice"))
                    }
                    DirectionIndicatorsOverlay(mapOf("south" to DirectionIndicatorUi("south",DirectionIndicatorStatus.EXPLORED)),
                        {south++},Modifier.fillMaxSize().navigationBarsPadding().padding(12.dp),
                        bottomClearance = ExplorationControlSpacing.southExitBottomClearance)
                }
            }
        } }
        listOf(640,720).forEach { h ->
            compose.runOnIdle { height = h; showNotice = false }
            val button=compose.onNodeWithTag("exploration-menu-button").fetchSemanticsNode().boundsInRoot
            val arrow=compose.onNodeWithContentDescription("Travel south").fetchSemanticsNode().boundsInRoot
            compose.runOnIdle { showNotice = true }
            val menuWithNotice = compose.onNodeWithTag("exploration-menu-button").fetchSemanticsNode().boundsInRoot
            val notice = compose.onNodeWithTag("notice").fetchSemanticsNode().boundsInRoot
            assertEquals(button.center.x, menuWithNotice.center.x, 1f)
            // The upper overlay leaves the south exit and centered menu fixed.
            assertTrue("Notice must clear south exit", notice.bottom < arrow.top)
            assertTrue("Notice must clear Menu", notice.bottom < menuWithNotice.top)
            assertEquals(button.center.y, menuWithNotice.center.y, 1f)
            assertTrue("South target must be above Menu",arrow.bottom<button.top)
            assertTrue(button.height>=48f && arrow.height>=48f && arrow.width>=48f)
            compose.onNodeWithTag("exploration-menu-button").performClick()
            compose.onNodeWithContentDescription("Travel south").performClick()
        }
        compose.runOnIdle {assertEquals(2,menu);assertEquals(2,south)}
    }

    @Test fun systemBackClosesInformationAndMenuBeforeLeavingAnEligibleRoom() {
        val context=ApplicationProvider.getApplicationContext<Context>()
        lateinit var services:AppServices
        lateinit var vm:ExplorationViewModel
        var exits=0
        compose.runOnUiThread {services=AppServices(IsolatedProgressionContext(context),isTestSession=true)}
        try {
            runBlocking {kotlinx.coroutines.delay(1000);services.userSettingsStore.setTutorialsEnabled(false)}
            compose.runOnUiThread {
                assertTrue(services.startDebugScenario("tut_npc_dialogue"))
                services.clearDebugBootstrap()
                services.sessionStore.restore(services.sessionStore.state.value.copy(
                    worldId="world_1",hubId="hub_1_homestead",roomId="pit_L1_landing",
                    completedMilestones=setOf("ms_w1_mq01_jed_talked")))
                vm=ExplorationViewModelFactory(services).create(ExplorationViewModel::class.java)
            }
            compose.waitUntil(15000) {vm.uiState.value.currentRoom?.id=="pit_L1_landing" && !vm.uiState.value.isLoading}
            compose.runOnUiThread {services.tutorialManager.cancelAllScheduled();services.promptManager.discardMatching {true}}
            compose.setContent {StarbornTheme {ExplorationScreen(vm,services.audioCuePlayer,services.uiEventBus,services.questPresentations,onReturnToHub={exits++},isTestSession=true)}}
            // Finish the entry title before testing Back at the room root.
            compose.waitUntil(10000) {vm.uiState.value.canReturnToHub}
            compose.mainClock.advanceTimeBy(1500)
            compose.onNodeWithTag("exploration-menu-button").assertIsDisplayed()
            compose.onAllNodesWithText("OVERWORLD MAP").assertCountEquals(1)
            compose.onAllNodesWithText("OVERWORLD",substring=false).assertCountEquals(0)
            compose.runOnUiThread {vm.openMenuOverlay()}
            compose.waitUntil(5000) {vm.uiState.value.isMenuOverlayVisible}
            compose.runOnUiThread {compose.activity.onBackPressedDispatcher.onBackPressed()}
            compose.waitUntil(5000) {!vm.uiState.value.isMenuOverlayVisible}
            compose.runOnIdle {assertEquals(0,exits)}
            compose.runOnUiThread {services.promptManager.enqueue(TutorialPrompt(TutorialEntry("back-test","test","Read before leaving")))}
            compose.waitUntil(5000) {vm.uiState.value.prompt!=null}
            compose.runOnUiThread {compose.activity.onBackPressedDispatcher.onBackPressed()}
            compose.waitUntil(5000) {vm.uiState.value.prompt==null}
            compose.runOnIdle {assertEquals(0,exits)}
            compose.runOnUiThread {compose.activity.onBackPressedDispatcher.onBackPressed()}
            compose.waitUntil(5000) {exits==1}
        } finally {compose.runOnUiThread {runCatching {vm.runtime.close()};services.release()}}
    }
}
