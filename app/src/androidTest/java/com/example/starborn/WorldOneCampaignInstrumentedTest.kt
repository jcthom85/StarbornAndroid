package com.example.starborn

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.mutableStateOf
import com.example.starborn.feature.exploration.ui.TuningPuzzleDialog
import com.example.starborn.feature.exploration.viewmodel.TuningPuzzleUi
import com.example.starborn.feature.exploration.viewmodel.TuningSliderUi
import com.example.starborn.shared.puzzle.PuzzleCueKind
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.example.starborn.di.AppServices
import com.example.starborn.domain.prompt.ItemGrantedPrompt
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.feature.exploration.ui.ExplorationScreen
import com.example.starborn.feature.exploration.viewmodel.ExplorationViewModel
import com.example.starborn.feature.exploration.viewmodel.ExplorationViewModelFactory
import com.example.starborn.ui.theme.StarbornTheme
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

class WorldOneCampaignInstrumentedTest {
    @get:Rule val compose = createComposeRule()
    private val app get() = ApplicationProvider.getApplicationContext<Context>()

    private fun capture(name: String) {
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.waitForIdleSync()
        val image = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        File(app.cacheDir, "$name.png").outputStream().use {
            image.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        image.recycle()
    }

    @Test fun forkKeepsTheHintOptionalAndReleasesOnlyWhenTheReturnCancels() {
        val puzzle = mutableStateOf(TuningPuzzleUi(
            id = "w1_echo_counter_tune", title = "Counter-Tune the Fork", presentation = "counter_tune",
            prompt = "Quiet the return.", failureHint = "", successMessage = null,
            sliders = listOf(
                TuningSliderUi("frequency", "Phase Sweep", 40f, 120f, 84f, 87f, 2f, " kHz"),
                TuningSliderUi("coolant", "Cold Loop", 0f, 100f, 64f, 68f, 3f, "%"),
                TuningSliderUi("ground_phase", "Ground Phase", 0f, 360f, 170f, 180f, 6f, "°")
            )
        ))
        val cues = mutableListOf<PuzzleCueKind>()
        var submits = 0
        compose.setContent { StarbornTheme {
            TuningPuzzleDialog(
                puzzle.value, onSliderChange = { id, value ->
                    puzzle.value = puzzle.value.copy(sliders = puzzle.value.sliders.map {
                        if (it.id == id) it.copy(value = value) else it
                    })
                },
                onSubmit = { submits++ }, onDismiss = {}, reducedMotion = true,
                onCue = { kind, _ -> cues += kind }
            )
        } }
        fun tap(tag: String) = compose.onNodeWithTag("counter-tune-$tag").performScrollTo().performClick()
        compose.onNodeWithText("Raise the sweep", substring = true).assertDoesNotExist()
        compose.mainClock.advanceTimeBy(600)
        // The Android dialog window fades in on the real system clock.
        android.os.SystemClock.sleep(350)
        capture("fork-pulse")
        tap("hint")
        compose.onNodeWithText("Raise the sweep", substring = true).assertExists()
        repeat(2) {
            tap("inc")
            tap("advance")
        }
        tap("prev")
        tap("advance")
        compose.onNodeWithTag("counter-tune-advance").assertIsNotEnabled()
        tap("inc")
        compose.onNodeWithText("RETURN · QUIET").performScrollTo().assertIsDisplayed()
        capture("fork-quiet")
        tap("inc")
        compose.runOnIdle { assertEquals(1, cues.count { it == PuzzleCueKind.CANCELLATION }) }
        tap("advance")
        compose.runOnIdle { assertEquals(1, submits) }
    }

    @Test fun touchTheProjectorOnTheLitBunkArt() = checkBunk(travel = false)

    @Test fun swipeAcrossTheProjectorTravelsWithoutInspectingIt() = checkBunk(travel = true)

    private fun checkBunk(travel: Boolean) {
        val services = compose.runOnUiThread { AppServices(IsolatedProgressionContext(app), isTestSession = true) }
        runBlocking { services.userSettingsStore.setTutorialsEnabled(false) }
        val vm = compose.runOnUiThread {
            services.sessionStore.restore(GameSessionState(
                worldId = "world_1", hubId = "hub_1_homestead", roomId = "pit_nova_bunk",
                playerId = "nova", partyMembers = listOf("nova"), activeQuests = setOf("w1_mq01"),
                trackedQuestId = "w1_mq01", completedMilestones = setOf("ms_w1_mq01_bunk_light_on", "ms_w1_mq01_fault_visible"),
                roomStates = mapOf("pit_nova_bunk" to mapOf("dark" to false, "light_on" to true,
                    "fault_visible" to true, "conduit_isolated" to travel)),
                questTasksCompleted = mapOf("w1_mq01" to if (travel) setOf("turn_on_bunk_light", "inspect_safety_fault")
                    else setOf("turn_on_bunk_light"))
            ))
            ExplorationViewModelFactory(services).create(ExplorationViewModel::class.java)
        }
        try {
            compose.mainClock.autoAdvance = false
            compose.setContent { StarbornTheme {
                ExplorationScreen(vm, services.audioCuePlayer, services.uiEventBus, services.questPresentations, isTestSession = true)
            } }
            val label = "Try the star projector"
            compose.waitUntil(15_000) {
                compose.mainClock.advanceTimeBy(150)
                compose.onAllNodesWithContentDescription(label).fetchSemanticsNodes().isNotEmpty()
            }
            compose.mainClock.advanceTimeBy(1200)
            if (travel) {
                val tin = compose.onNodeWithContentDescription(label).fetchSemanticsNode().boundsInRoot.center
                compose.onRoot().performTouchInput { swipe(tin, centerLeft, 400L) }
                compose.waitUntil(10_000) {
                    compose.mainClock.advanceTimeBy(200)
                    vm.uiState.value.currentRoom?.id == "pit_L2_corridor"
                }
                assertFalse("ms_w1_projector_seen" in services.sessionStore.state.value.completedMilestones)
                compose.onNodeWithTag("exploration-room-description").assertIsDisplayed()
                return
            }
            capture("lit-bunk")
            compose.onNodeWithTag("exploration-room-description").assertIsDisplayed()
            compose.onNodeWithContentDescription("View room artwork").performClick()
            compose.mainClock.advanceTimeBy(200)
            compose.onNodeWithTag("exploration-room-description").assertDoesNotExist()
            capture("bunk-art")
            compose.onNodeWithContentDescription("Show room details").performClick()
            compose.mainClock.advanceTimeBy(300)
            compose.onNodeWithTag("exploration-room-description").assertIsDisplayed()
            compose.onNodeWithContentDescription(label).performTouchInput { click() }
            compose.waitUntil(8_000) {
                compose.mainClock.advanceTimeBy(150)
                vm.uiState.value.cinematic?.sceneId == "scene_w1_projector"
            }
            assertTrue("ms_w1_projector_seen" in services.sessionStore.state.value.completedMilestones)
        } finally {
            compose.runOnUiThread { vm.runtime.close(); vm.viewModelScope.cancel(); services.release() }
        }
    }

    @Test fun jedGivesThreeOrdinaryItemCards() {
        val services = compose.runOnUiThread { AppServices(IsolatedProgressionContext(app), isTestSession = true) }
        runBlocking { services.userSettingsStore.setTutorialsEnabled(false) }
        val vm = compose.runOnUiThread {
            services.sessionStore.restore(GameSessionState(
                worldId = "world_1", hubId = "hub_1_homestead", roomId = "pit_jed_bunk",
                playerId = "nova", partyMembers = listOf("nova"), activeQuests = setOf("w1_mq01"),
                trackedQuestId = "w1_mq01", completedMilestones = setOf("ms_w1_mq01_bunk_light_on", "ms_w1_mq01_fault_visible"),
                questTasksCompleted = mapOf("w1_mq01" to setOf("turn_on_bunk_light", "inspect_safety_fault", "leave_sleeping_level"))
            ))
            ExplorationViewModelFactory(services).create(ExplorationViewModel::class.java)
        }
        try {
            compose.waitUntil(30_000) { vm.uiState.value.currentRoom?.id == "pit_jed_bunk" && !vm.uiState.value.isLoading }
            compose.mainClock.autoAdvance = false
            compose.setContent { StarbornTheme {
                ExplorationScreen(vm, services.audioCuePlayer, services.uiEventBus, services.questPresentations, isTestSession = true)
            } }
            compose.mainClock.advanceTimeBy(800)
            compose.runOnUiThread { vm.runtime.onNpcInteraction("Jed") }
            compose.waitUntil(5_000) { vm.uiState.value.activeDialogue != null }
            repeat(16) {
                val state = vm.uiState.value
                if (state.activeDialogue != null) {
                    compose.runOnUiThread {
                        val choice = state.dialogueChoices.firstOrNull()
                        if (choice == null) vm.runtime.advanceDialogue() else vm.runtime.onDialogueChoiceSelected(choice.id)
                    }
                    compose.mainClock.advanceTimeBy(150)
                }
            }
            listOf("cryo_inductor" to 1, "scrap_metal" to 2, "ration_pack" to 1).forEachIndexed { index, expected ->
                compose.waitUntil(8_000) {
                    compose.mainClock.advanceTimeBy(100)
                    (vm.uiState.value.prompt as? ItemGrantedPrompt)?.itemId == expected.first
                }
                val prompt = vm.uiState.value.prompt as ItemGrantedPrompt
                assertEquals(expected.second, prompt.quantity)
                assertEquals(index + 1, prompt.sequenceIndex)
                compose.mainClock.advanceTimeBy(1200)
                compose.onNodeWithTag("item-granted-continue").assertIsDisplayed()
                capture("pickup-$index")
                compose.onNodeWithTag("item-granted-continue").performClick()
            }
            assertTrue(services.promptManager.state.value.queue.none { it is ItemGrantedPrompt })
        } finally {
            compose.runOnUiThread { vm.runtime.close(); vm.viewModelScope.cancel(); services.release() }
        }
    }

    private fun launchCheckpoint(): GameSessionState = requireNotNull(
        com.example.starborn.core.MoshiProvider.instance.adapter(GameSessionState::class.java)
            .fromJson(app.assets.open("playtest/world1/world1_w1_mq05.json").bufferedReader().use { it.readText() })
    )

    @Test fun lampsAnswerOnceAfterVictory() = checkGallery(restored = false)

    @Test fun restoredShiftLightsTheFirstGallery() = checkGallery(restored = true)

    private fun checkGallery(restored: Boolean) {
        val services = compose.runOnUiThread { AppServices(IsolatedProgressionContext(app), isTestSession = true) }
        val arrival = launchCheckpoint()
        runBlocking { services.userSettingsStore.setTutorialsEnabled(false) }
        val vm = compose.runOnUiThread {
            services.restoreDebugCheckpoint(arrival.copy(roomId = "launch_bay",
                completedMilestones = (arrival.completedMilestones - "ms_w1_roll_restored") +
                    "ms_w1_warden_defeated" + if (restored) setOf("ms_w1_roll_restored") else emptySet(),
                roomStates = arrival.roomStates + ("launch_bay" to mapOf("encounter_cleared:the_iron_warden" to true))))
            ExplorationViewModelFactory(services).create(ExplorationViewModel::class.java)
        }
        try {
            compose.mainClock.autoAdvance = false
            compose.setContent { StarbornTheme {
                ExplorationScreen(vm, services.audioCuePlayer, services.uiEventBus, services.questPresentations, isTestSession = true)
            } }
            compose.waitUntil(15_000) {
                compose.mainClock.advanceTimeBy(100)
                services.sessionStore.state.value.roomStates["launch_bay"]?.get("lamps_answered") == true
            }
            compose.mainClock.advanceTimeBy(3000)
            val label = "Three workers on the galleries answer Jed’s lamp." +
                if (restored) " The first lights a strip marked 4-C." else ""
            compose.onNodeWithContentDescription(label).assertIsDisplayed()
            val chip = compose.onNodeWithContentDescription("Talk to Zeke", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            val screen = compose.onRoot().fetchSemanticsNode().boundsInRoot
            assertTrue("Leave the gallery lights uncovered", chip.left > screen.width * .20f && chip.right < screen.width * .80f)
            capture(if (restored) "answering-lamps-roll" else "answering-lamps")
        } finally {
            compose.runOnUiThread { vm.runtime.close(); vm.viewModelScope.cancel(); services.release() }
        }
    }

    @Test fun coldTitleWithOnlyAnAutosaveKeepsTheWreck() {
        val context = IsolatedProgressionContext(app)
        val saves = com.example.starborn.domain.session.GameSessionPersistence(
            File(context.filesDir, "datastore"))
        val wreck = GameSessionState(worldId = "world_2", roomId = "sector9_crash_site",
            activeQuests = setOf("w2_mq01"), partyMembers = listOf("nova", "zeke"), playerXp = 777)
        runBlocking { saves.writeAutosave(wreck) }
        val services = compose.runOnUiThread { AppServices(context) }
        val menu = compose.runOnUiThread { com.example.starborn.feature.mainmenu.MainMenuViewModel(services) }
        try {
            compose.waitUntil(10_000) { menu.slots.value.isNotEmpty() }
            // Exercise the blank migration emission even on devices where startup
            // hydration wins the race against the persistence collector.
            compose.runOnUiThread { services.sessionStore.setMilestone("empty_session_fixture") }
            runBlocking { kotlinx.coroutines.delay(500) }
            assertEquals(wreck.roomId, runBlocking { saves.readAutosave() }?.roomId)
            assertTrue(runBlocking { services.loadAutosave() })
            assertEquals(wreck.roomId, services.sessionStore.state.value.roomId)
            assertEquals(777, services.sessionStore.state.value.playerXp)
        } finally {
            compose.runOnUiThread { menu.viewModelScope.cancel(); services.release() }
        }
    }

    @Test fun pendingLaunchResumesIntoTheCampaignAndOpensWorldTwoOnce() {
        val services = compose.runOnUiThread { AppServices(IsolatedProgressionContext(app)) }
        val arrival = launchCheckpoint()
        val pending = arrival.copy(roomId = "launch_pod",
            completedMilestones = arrival.completedMilestones + setOf("ms_w1_warden_defeated", "ms_w1_chime_spliced"),
            questStageById = arrival.questStageById + ("w1_mq05" to "launch_pod"),
            pendingEventCinematics = setOf("scene_launch_crash"),
            completedEvents = arrival.completedEvents + "w1_mq05_use_nav_console")
        try {
            compose.runOnUiThread { services.restoreDebugCheckpoint(pending) }
            compose.mainClock.autoAdvance = false
            compose.setContent { StarbornTheme {
                com.example.starborn.navigation.CampaignNavigationHost(
                    providedServices = services,
                    initialDestination = com.example.starborn.navigation.NavigationDestination.Exploration.route
                )
            } }
            compose.waitUntil(20_000) {
                compose.mainClock.advanceTimeBy(100)
                services.cinematicCoordinator.state.value?.scene?.id == "scene_launch_crash"
            }
            compose.runOnUiThread { services.cinematicCoordinator.skip() }
            compose.waitUntil(15_000) {
                compose.mainClock.advanceTimeBy(100)
                services.sessionStore.state.value.run { roomId == "sector9_crash_site" && trackedQuestId == "w2_mq01" }
            }
            val crash = services.sessionStore.state.value
            assertEquals("sector9_crash_site", crash.roomId)
            assertTrue("w1_mq05" in crash.completedQuests)
            assertTrue("w2_mq01" in crash.activeQuests)
            assertTrue(crash.pendingEventCinematics.isEmpty())
            assertFalse("check_on_zeke" in crash.questTasksCompleted["w2_mq01"].orEmpty())
            compose.runOnUiThread { services.cinematicCoordinator.skip() }
            assertEquals(crash.playerXp, services.sessionStore.state.value.playerXp)
        } finally {
            compose.runOnUiThread { services.release() }
        }
    }
}
