package com.example.starborn

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.graphics.asAndroidBitmap
import com.example.starborn.domain.environment.EnvironmentalGeometry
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
import com.example.starborn.feature.entitlement.AccessOverride
import com.example.starborn.feature.entitlement.DemoEndUnlockOverlay
import com.example.starborn.feature.entitlement.FullGameEntitlementUiState
import com.example.starborn.feature.exploration.ui.ExplorationScreen
import com.example.starborn.feature.exploration.viewmodel.ExplorationViewModel
import com.example.starborn.feature.exploration.viewmodel.ExplorationViewModelFactory
import com.example.starborn.ui.theme.StarbornTheme
import kotlinx.coroutines.CompletableDeferred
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

    @Test fun litBunkProjectorBesideRestRemainsTouchableWithLargeText() =
        checkBunk(travel = false, fontScale = 1.35f)

    private fun checkBunk(travel: Boolean, fontScale: Float? = null) {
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
            compose.setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale ?: density.fontScale)) {
                    StarbornTheme {
                        ExplorationScreen(vm, services.audioCuePlayer, services.uiEventBus, services.questPresentations, isTestSession = true)
                    }
                }
            }
            val label = "Try the star projector"
            compose.waitUntil(15_000) {
                compose.mainClock.advanceTimeBy(150)
                compose.onAllNodesWithContentDescription(label).fetchSemanticsNodes().isNotEmpty()
            }
            compose.mainClock.advanceTimeBy(1200)
            compose.onNodeWithTag("area-minimap", useUnmergedTree = true).assertIsDisplayed()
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
            capture(if (fontScale == null) "lit-bunk" else "lit-bunk-large")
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
            compose.waitUntil(5000) {
                compose.mainClock.advanceTimeBy(60)
                compose.onAllNodesWithText("Seven stars", substring = true).fetchSemanticsNodes().isNotEmpty()
            }
            compose.mainClock.advanceTimeBy(1900)
            captureStory("w1-projector")
            assertTrue("ms_w1_projector_seen" in services.sessionStore.state.value.completedMilestones)
        } finally {
            compose.runOnUiThread { vm.runtime.close(); vm.viewModelScope.cancel(); services.release() }
        }
    }

    private fun captureStory(name: String) {
        compose.mainClock.advanceTimeByFrame()
        val frame = compose.onRoot().captureToImage().asAndroidBitmap()
        File(app.cacheDir, "$name.png").outputStream().use { frame.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun disposalOrderShowsZekeBetweenTheFormAndTheChoice() {
        val services = compose.runOnUiThread { AppServices(IsolatedProgressionContext(app), isTestSession = true) }
        runBlocking { services.userSettingsStore.setTutorialsEnabled(false) }
        val vm = compose.runOnUiThread {
            services.sessionStore.restore(GameSessionState(
                worldId = "world_1", hubId = "hub_1_homestead", roomId = "checkpoint_booth",
                playerId = "nova", partyMembers = listOf("nova"), activeQuests = setOf("w1_mq02"),
                trackedQuestId = "w1_mq02", completedMilestones = setOf("ms_w1_mq02_hank_denied")
            ))
            ExplorationViewModelFactory(services).create(ExplorationViewModel::class.java)
        }
        try {
            compose.waitUntil(30_000) { vm.uiState.value.currentRoom?.id == "checkpoint_booth" && !vm.uiState.value.isLoading }
            compose.mainClock.autoAdvance = false
            compose.setContent { StarbornTheme {
                ExplorationScreen(vm, services.audioCuePlayer, services.uiEventBus, services.questPresentations, isTestSession = true)
            } }
            compose.mainClock.advanceTimeBy(800)
            compose.runOnUiThread { vm.runtime.onNpcInteraction("Zeke") }
            compose.waitUntil(5_000) { vm.uiState.value.activeDialogue != null }
            fun nextLine() {
                compose.runOnUiThread { vm.runtime.advanceDialogue() }
                compose.mainClock.advanceTimeBy(200)
            }
            repeat(4) { nextLine() }
            assertEquals("zeke_w1_disposal_form", vm.uiState.value.activeDialogue?.line?.id)
            compose.onNodeWithTag("w1_order_v1").assertDoesNotExist()
            nextLine()
            compose.waitUntil(5000) {
                compose.mainClock.advanceTimeBy(80)
                compose.onAllNodesWithTag("w1_order_v1").fetchSemanticsNodes().isNotEmpty()
            }
            compose.mainClock.advanceTimeBy(3000)
            captureStory("w1-order")
            repeat(2) { nextLine(); compose.onNodeWithTag("w1_order_v1").assertIsDisplayed() }
            nextLine()
            compose.onNodeWithTag("w1_order_v1").assertDoesNotExist()
            assertEquals(3, vm.uiState.value.dialogueChoices.count { it.id.startsWith("zeke_w1_mq02_choose_") })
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
                    if (state.activeDialogue?.line?.id == "jed_w1_mq01_intro_5") {
                        compose.waitUntil(5000) {
                            compose.mainClock.advanceTimeBy(100)
                            compose.onAllNodesWithTag("w1_breakfast_v1").fetchSemanticsNodes().isNotEmpty()
                        }
                        compose.mainClock.advanceTimeBy(6000)
                        assertEquals(3, state.dialogueChoices.count { it.id.startsWith("jed_opt_") })
                        captureStory("w1-breakfast")
                    }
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

    @Test fun lostShiftCinematicReturnsWithRewardsWhileTheBenchIsObserving() {
        val services = compose.runOnUiThread { AppServices(IsolatedProgressionContext(app), isTestSession = true) }
        val save = requireNotNull(services.worldDataSource.loadWorld1Checkpoint("w1_sq05"))
        runBlocking { services.userSettingsStore.setTutorialsEnabled(false) }
        val vm = compose.runOnUiThread {
            services.restoreDebugCheckpoint(save)
            ExplorationViewModelFactory(services).create(ExplorationViewModel::class.java)
        }
        val bench = compose.runOnUiThread {
            com.example.starborn.feature.crafting.CraftingController(
                services.craftingService, services.inventoryService, services.sessionStore, vm.viewModelScope
            )
        }
        try {
            compose.waitUntil(20_000) { vm.uiState.value.actions.any { it.name == "crew datapad" } }
            compose.runOnUiThread {
                vm.onActionSelected(vm.uiState.value.actions.single { it.name == "crew datapad" })
            }
            compose.waitUntil(10_000) { vm.uiState.value.cinematic?.sceneId == "scene_sq05_datapad" }
            val before = services.sessionStore.state.value
            val elapsed = compose.runOnUiThread {
                kotlin.system.measureTimeMillis { vm.skipCinematic() }
            }
            android.util.Log.i("LostShiftCheck", "skip and reward callback took $elapsed ms")
            compose.waitUntil(10_000) {
                "w1_sq05" in services.sessionStore.state.value.completedQuests &&
                    vm.uiState.value.actions.any { it.name == "Restore the roll" }
            }
            val after = services.sessionStore.state.value
            assertEquals(before.playerXp + 120, after.playerXp)
            for (item in listOf("crew_datapad", "recoil_dampener")) {
                assertEquals(before.inventory.getOrDefault(item, 0) + 1, after.inventory[item])
            }
            assertTrue(bench.uiState.value.totalSchematicCount > 0)
        } finally {
            compose.runOnUiThread { bench.close(); vm.runtime.close(); vm.viewModelScope.cancel(); services.release() }
        }
    }

    @Test fun redAlertLockerGrantsItsSuppliesFromTheEnlargedRoomText() {
        val services = compose.runOnUiThread { AppServices(IsolatedProgressionContext(app), isTestSession = true) }
        val alert = requireNotNull(services.worldDataSource.loadWorld1Checkpoint("w1_mq04"))
        runBlocking { services.userSettingsStore.setTutorialsEnabled(false) }
        val vm = compose.runOnUiThread {
            services.restoreDebugCheckpoint(alert.copy(roomId = "launch_fuel"))
            ExplorationViewModelFactory(services).create(ExplorationViewModel::class.java)
        }
        try {
            compose.mainClock.autoAdvance = false
            compose.setContent {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.35f)) {
                    StarbornTheme {
                        ExplorationScreen(vm, services.audioCuePlayer, services.uiEventBus, services.questPresentations, isTestSession = true)
                    }
                }
            }
            val tag = "room-action-emergency flight locker"
            compose.waitUntil(20_000) {
                compose.mainClock.advanceTimeBy(150)
                compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
            }
            compose.mainClock.advanceTimeBy(1200)
            val before = services.inventoryService.snapshot()
            compose.onNodeWithTag(tag).performScrollTo().assertIsEnabled().assertIsDisplayed()
            capture("red-alert-locker-large")
            compose.onNodeWithTag(tag).performTouchInput { click() }
            compose.waitUntil(8_000) {
                compose.mainClock.advanceTimeBy(150)
                "ms_w1_launch_fuel_looted" in services.sessionStore.state.value.completedMilestones
            }
            val after = services.inventoryService.snapshot()
            assertEquals(before.getOrDefault("medkit", 0) + 2, after["medkit"])
            assertEquals(before.getOrDefault("pulse_grenade", 0) + 1, after["pulse_grenade"])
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

    @Test fun swipeIntoPodDuringLampReveal() = checkGallery(restored = false, leaveImmediately = true)

    private fun checkGallery(restored: Boolean, leaveImmediately: Boolean = false) {
        val services = compose.runOnUiThread { AppServices(IsolatedProgressionContext(app), isTestSession = true) }
        val arrival = launchCheckpoint()
        runBlocking {
            services.userSettingsStore.setTutorialsEnabled(false)
            services.userSettingsStore.setFlashesDisabled(restored)
        }
        val vm = compose.runOnUiThread {
            services.restoreDebugCheckpoint(arrival.copy(roomId = "launch_bay",
                completedMilestones = (arrival.completedMilestones - "ms_w1_roll_restored") +
                    "ms_w1_warden_defeated" + if (restored) setOf("ms_w1_roll_restored") else emptySet(),
                roomStates = arrival.roomStates + ("launch_bay" to mapOf(
                    "encounter_cleared:the_iron_warden" to true, "warden_defeated" to true))))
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
            val scene = compose.onNodeWithContentDescription("Zeke lifts Jed’s lamp.", substring = true)
            scene.assertIsDisplayed()
            if (leaveImmediately) {
                scene.performTouchInput { swipeUp() }
                compose.waitUntil(10_000) {
                    compose.mainClock.advanceTimeBy(100)
                    vm.uiState.value.currentRoom?.id == "launch_pod"
                }
                scene.assertDoesNotExist()
                assertEquals(true, services.sessionStore.state.value.roomStates["launch_bay"]?.get("lamps_answered"))
                return
            }
            fun checkLights(name: String, expected: Int) {
                compose.mainClock.advanceTimeByFrame()
                val frame = scene.captureToImage().asAndroidBitmap()
                File(app.cacheDir, "$name.png").outputStream().use {
                    frame.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
                val w = frame.width.toFloat()
                val h = frame.height.toFloat()
                val art = EnvironmentalGeometry.fit(w, h, 1088f, 1920f, crop = w / h in 0.44f..0.65f)
                listOf(.242f to .208f, .5885f to .2185f, .766f to .2005f).forEachIndexed { i, (x, y) ->
                    val pixel = frame.getPixel(art.x(x, "scene").toInt(), art.y(y, "scene").toInt())
                    assertEquals("$name lantern $i", i < expected,
                        android.graphics.Color.red(pixel) > 200 && android.graphics.Color.green(pixel) > 160)
                }
            }
            if (restored) {
                checkLights("lamps-reduced-roll", 3)
                scene.performClick()
                compose.mainClock.advanceTimeBy(100)
            } else {
                checkLights("lamps-raised", 0)
                compose.mainClock.advanceTimeBy(750)
                checkLights("lamps-first", 1)
                compose.mainClock.advanceTimeBy(600)
                checkLights("lamps-all", 3)
                compose.mainClock.advanceTimeBy(1600)
            }
            scene.assertDoesNotExist()
            val label = "Three workers on the galleries answer Jed’s lamp." +
                if (restored) " The first lights a strip marked 4-C." else ""
            compose.onNodeWithContentDescription(label).assertIsDisplayed()
            val chip = compose.onNodeWithContentDescription("Talk to Zeke", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            val screen = compose.onRoot().fetchSemanticsNode().boundsInRoot
            assertTrue("Leave the gallery lights uncovered", chip.left > screen.width * .20f && chip.right < screen.width * .80f)
            compose.mainClock.advanceTimeByFrame()
            compose.onRoot().captureToImage().asAndroidBitmap().let { frame ->
                val file = if (restored) "answering-lamps-roll" else "answering-lamps"
                File(app.cacheDir, "$file.png").outputStream().use { frame.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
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

    @Test fun demoWaitsForTheWriteAndCanRetryWithoutLeavingTheWreck() {
        val write = CompletableDeferred<Boolean>()
        var attempts = 0
        compose.setContent { StarbornTheme {
            DemoEndUnlockOverlay(
                entitlement = FullGameEntitlementUiState(),
                isEndOfDemo = true,
                onUnlockClick = {}, onRestoreClick = {}, onRedeemCodeClick = {}, onSecondaryExit = {},
                saveBeforeUnlock = { if (++attempts == 1) write.await() else true }
            )
        } }
        val offer = compose.onNodeWithTag("demo-unlock-buy-button")
        offer.assertDoesNotExist()
        write.complete(false)
        compose.onNodeWithTag("demo-save-retry").assertIsDisplayed()
        offer.assertDoesNotExist()
        compose.onNodeWithTag("demo-save-retry").performClick()
        offer.assertExists()
        compose.runOnIdle { assertEquals(2, attempts) }
    }

    @Test fun pendingLaunchResumesIntoTheCampaignAndOpensWorldTwoOnce() = resumeLaunch(false)

    @Test fun demoSavesTheWreckBeforeUnlockAndContinuesWithoutRepeatingLaunch() = resumeLaunch(true)

    private fun resumeLaunch(forceDemo: Boolean) {
        val services = compose.runOnUiThread { AppServices(IsolatedProgressionContext(app)) }
        val arrival = launchCheckpoint()
        val pending = arrival.copy(roomId = "launch_pod",
            completedMilestones = arrival.completedMilestones + setOf("ms_w1_warden_defeated", "ms_w1_chime_spliced"),
            questStageById = arrival.questStageById + ("w1_mq05" to "launch_pod"),
            pendingEventCinematics = setOf("scene_launch_crash"),
            completedEvents = arrival.completedEvents + "w1_mq05_use_nav_console")
        try {
            val access = services.fullGameEntitlementManager
            if (forceDemo) {
                compose.runOnUiThread { access.setDebugOverride(AccessOverride.FORCE_DEMO) }
                compose.waitUntil(10_000) { access.uiState.value.effectiveOverride == AccessOverride.FORCE_DEMO }
            }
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
            compose.onNodeWithTag("demo-end-unlock-overlay").assertDoesNotExist()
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
            if (forceDemo) {
                compose.waitUntil(15_000) {
                    compose.mainClock.advanceTimeBy(100)
                    compose.onAllNodesWithTag("demo-unlock-exit-button").fetchSemanticsNodes().isNotEmpty()
                }
                val saved = runBlocking { requireNotNull(services.autosaveState()) }
                assertEquals(crash.roomId, saved.roomId)
                assertEquals(crash.playerXp, saved.playerXp)
                assertEquals(crash.inventory, saved.inventory)
                assertEquals("w2_mq01", saved.trackedQuestId)
                assertTrue(saved.pendingEventCinematics.isEmpty())
                compose.runOnUiThread { access.setDebugOverride(AccessOverride.FORCE_FULL) }
                compose.waitUntil(10_000) {
                    compose.mainClock.advanceTimeBy(100)
                    compose.onAllNodesWithTag("demo-end-unlock-overlay").fetchSemanticsNodes().isEmpty()
                }
                assertEquals("sector9_crash_site", services.sessionStore.state.value.roomId)
                assertEquals(crash.inventory, services.sessionStore.state.value.inventory)
            }
            compose.runOnUiThread { services.cinematicCoordinator.skip() }
            assertEquals(crash.playerXp, services.sessionStore.state.value.playerXp)
        } finally {
            compose.runOnUiThread { services.release() }
        }
    }

    @Test fun echoHeartNorthExitRemainsAccessibleAboveTuningForkHotspot() {
        val services = compose.runOnUiThread { AppServices(IsolatedProgressionContext(app), isTestSession = true) }
        runBlocking { services.userSettingsStore.setTutorialsEnabled(false) }
        val vm = compose.runOnUiThread {
            services.sessionStore.restore(GameSessionState(
                worldId = "world_1", hubId = "hub_1_homestead", roomId = "echo_heart",
                playerId = "nova", partyMembers = listOf("nova", "zeke"),
                activeQuests = setOf("w1_mq04"), trackedQuestId = "w1_mq04",
                completedQuests = setOf("w1_mq01", "w1_mq02", "w1_mq03"),
                completedMilestones = setOf("ms_w1_mq03_echo_marked", "ms_w1_mq03_liner_ground_spent", "ms_w1_mq03_complete"),
                roomStates = mapOf("echo_heart" to mapOf("relic_synced" to true))
            ))
            ExplorationViewModelFactory(services).create(ExplorationViewModel::class.java)
        }
        try {
            compose.waitUntil(30_000) { vm.uiState.value.currentRoom?.id == "echo_heart" && !vm.uiState.value.isLoading }
            compose.mainClock.autoAdvance = false
            compose.setContent { StarbornTheme {
                ExplorationScreen(vm, services.audioCuePlayer, services.uiEventBus, services.questPresentations, isTestSession = true)
            } }
            compose.waitUntil(10_000) {
                compose.mainClock.advanceTimeBy(150)
                compose.onAllNodesWithTag("travel-north").fetchSemanticsNodes().isNotEmpty() &&
                    compose.onAllNodesWithContentDescription("Inspect the tuning fork").fetchSemanticsNodes().isNotEmpty()
            }
            compose.mainClock.advanceTimeBy(500)
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()
            fun hasVisibleResourceId(node: android.view.accessibility.AccessibilityNodeInfo?, id: String): Boolean {
                if (node == null) return false
                if (node.viewIdResourceName == id && node.isVisibleToUser) return true
                for (i in 0 until node.childCount) {
                    if (hasVisibleResourceId(node.getChild(i), id)) return true
                }
                return false
            }
            val root = InstrumentationRegistry.getInstrumentation().uiAutomation.rootInActiveWindow
            assertTrue("Expected travel-north to remain visible to Android accessibility above tuning fork hotspot",
                hasVisibleResourceId(root, "travel-north"))
            compose.onNodeWithTag("travel-north").performClick()
            compose.waitUntil(10_000) {
                compose.mainClock.advanceTimeBy(200)
                vm.uiState.value.currentRoom?.id == "echo_exit"
            }
        } finally {
            compose.runOnUiThread { vm.runtime.close(); vm.viewModelScope.cancel(); services.release() }
        }
    }
}
