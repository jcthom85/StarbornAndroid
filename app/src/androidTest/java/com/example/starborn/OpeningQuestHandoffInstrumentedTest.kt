package com.example.starborn

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import com.example.starborn.di.AppServices
import com.example.starborn.feature.exploration.ui.ExplorationScreen
import com.example.starborn.feature.exploration.viewmodel.ExplorationViewModel
import com.example.starborn.feature.exploration.viewmodel.ExplorationViewModelFactory
import com.example.starborn.ui.events.QuestBannerType
import com.example.starborn.ui.events.QuestObjectiveRole
import com.example.starborn.ui.events.QuestObjectiveStatus
import com.example.starborn.ui.events.QuestPresentationState
import com.example.starborn.ui.events.UiEvent
import com.example.starborn.ui.overlay.FieldQuestNotice
import com.example.starborn.ui.overlay.QuestHudPalette
import com.example.starborn.ui.theme.StarbornTheme
import java.io.File
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class OpeningQuestHandoffInstrumentedTest {
    @get:Rule val compose = createComposeRule()
    private lateinit var vm: ExplorationViewModel

    @Test fun shiftClearanceClosesWithACompactNoticeAfterZekesHandoff() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val services = compose.runOnUiThread { AppServices(IsolatedProgressionContext(context), isTestSession = true) }
        try {
            runBlocking { services.userSettingsStore.setTutorialsEnabled(false) }
            compose.runOnUiThread {
                // The earned MQ02 checkpoint has already received the workshop payout.
                // Start at the live switch so this test exercises the real grant.
                assertTrue(services.startDebugScenario(com.example.starborn.debug.DebugSetpieceScenarios.CUTTER))
                services.sessionStore.setMilestone("ms_w1_mq01_cutter_under_load")
                vm = ExplorationViewModelFactory(services).create(ExplorationViewModel::class.java)
            }
            val runtime = vm.runtime
            compose.mainClock.autoAdvance = false
            compose.setContent {
                StarbornTheme {
                    ExplorationScreen(vm, services.audioCuePlayer, services.uiEventBus,
                        services.questPresentations, isTestSession = true)
                }
            }
            fun awaitRoom(room: String) = compose.waitUntil(12_000) {
                compose.mainClock.advanceTimeBy(80)
                val state = vm.uiState.value
                state.currentRoom?.id == room && !state.isLoading && state.roomTransition?.scriptedStyle == null
            }
            fun talk(name: String) {
                if (vm.uiState.value.activeDialogue == null) {
                    compose.runOnUiThread { runtime.onNpcInteraction(name) }
                }
                compose.waitUntil(5_000) { vm.uiState.value.activeDialogue != null }
                repeat(20) {
                    val state = vm.uiState.value
                    if (state.activeDialogue == null) return
                    compose.runOnUiThread {
                        val choice = state.dialogueChoices.firstOrNull()
                        if (choice == null) runtime.advanceDialogue() else runtime.onDialogueChoiceSelected(choice.id)
                    }
                    compose.mainClock.advanceTimeByFrame()
                }
                error("Dialogue did not finish for $name")
            }

            awaitRoom("workshop_floor")
            compose.runOnUiThread {
                runtime.onActionSelected(vm.uiState.value.actions.filterIsInstance<com.example.starborn.domain.model.GenericAction>()
                    .single { it.actionEvent == "w1_mq01_cut_test_power" })
            }
            compose.waitUntil(8_000) { vm.uiState.value.cinematic?.sceneId == "scene_cutter_surge" }
            compose.runOnUiThread { runtime.skipCinematic() }
            compose.waitUntil(8_000) { vm.uiState.value.activeDialogue != null }
            talk("Jed")
            assertTrue("w1_mq01" in services.sessionStore.state.value.completedQuests)
            assertTrue("w1_mq02" in services.sessionStore.state.value.activeQuests)
            // The entire payout should be visible here, before stepping outside.
            val payouts = mutableListOf<Pair<String?, Int>>()
            compose.waitUntil(20_000) {
                compose.mainClock.advanceTimeBy(120)
                val prompt = vm.uiState.value.prompt
                val pickup = compose.onAllNodesWithTag("item-granted-continue").fetchSemanticsNodes()
                val clearance = compose.onAllNodesWithTag("quest-continue-new-w1_mq02").fetchSemanticsNodes()
                when {
                    clearance.isNotEmpty() -> compose.onNodeWithTag("quest-continue-new-w1_mq02").performClick()
                    prompt is com.example.starborn.domain.prompt.ItemGrantedPrompt && pickup.isNotEmpty() -> {
                        compose.mainClock.advanceTimeBy(500)
                        payouts.add(prompt.itemId to prompt.quantity)
                        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
                        File(context.cacheDir, "workshop-${prompt.itemId}.png").outputStream().use {
                            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                        }
                        compose.onNodeWithTag("item-granted-continue").performClick()
                    }
                    vm.uiState.value.levelUpPrompt != null -> compose.runOnUiThread { vm.dismissLevelUpPrompt() }
                    vm.uiState.value.narrationPrompt != null -> compose.runOnUiThread { vm.dismissNarration() }
                    prompt != null && prompt !is com.example.starborn.domain.prompt.ItemGrantedPrompt ->
                        compose.runOnUiThread { vm.dismissPrompt(prompt.id) }
                }
                payouts.size >= 3
            }
            assertEquals(listOf("currency_credits" to 1, "ration_pack" to 2, "medkit" to 1), payouts)
            fun walk(direction: String, destination: String) {
                compose.runOnUiThread { runtime.travel(direction) }
                awaitRoom(destination)
                // Ordinary travel retains its transition metadata after the 240 ms animation.
                compose.mainClock.advanceTimeBy(400)
            }
            walk("south", "workshop_yard")
            walk("west", "checkpoint_queue")
            walk("north", "checkpoint_bay")
            talk("Guard Hank")
            assertTrue("ms_w1_mq02_hank_denied" in services.sessionStore.state.value.completedMilestones)
            compose.waitUntil(15_000) {
                compose.mainClock.advanceTimeBy(100)
                // The quest handoff can still be pending on direct navigation.
                val shiftContinue = compose.onAllNodesWithTag("quest-continue-new-w1_mq02").fetchSemanticsNodes()
                when {
                    shiftContinue.isNotEmpty() -> compose.onNodeWithTag("quest-continue-new-w1_mq02").performClick()
                    vm.uiState.value.prompt != null -> compose.runOnUiThread { vm.dismissPrompt(vm.uiState.value.prompt?.id) }
                    vm.uiState.value.levelUpPrompt != null -> compose.runOnUiThread { vm.dismissLevelUpPrompt() }
                    vm.uiState.value.narrationPrompt != null -> compose.runOnUiThread { vm.dismissNarration() }
                }
                compose.onAllNodesWithText("Show Hank your badge in the Search Bay.").fetchSemanticsNodes().isNotEmpty() &&
                    compose.onAllNodesWithText("Next: Talk to Zeke in Zeke's Booth, east of the Search Bay.").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("Show Hank your badge in the Search Bay.").assertIsDisplayed()
            compose.onNodeWithText("Next: Talk to Zeke in Zeke's Booth, east of the Search Bay.").assertIsDisplayed()
            compose.mainClock.advanceTimeBy(300)
            val notice = compose.onNodeWithTag("exploration-quest-notice").assertIsDisplayed()
            val header = compose.onNodeWithTag("exploration-room-header").assertIsDisplayed()
            val description = compose.onNodeWithTag("exploration-room-description").assertIsDisplayed()
            val noticeBounds = notice.fetchSemanticsNode().boundsInRoot
            val headerBounds = header.fetchSemanticsNode().boundsInRoot
            val descriptionBounds = description.fetchSemanticsNode().boundsInRoot
            assertTrue("Quest notice should sit at the top over the room header",
                noticeBounds.top < headerBounds.bottom)
            assertTrue("Quest notice should start above the room description",
                noticeBounds.top < descriptionBounds.top)
            fun capture(name: String) {
                val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
                File(context.cacheDir, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
            capture("quest-hud-banner.png")
            val menuBounds = compose.onNodeWithTag("exploration-menu-button").fetchSemanticsNode().boundsInRoot
            val questButton = compose.onNodeWithTag("exploration-quest-peek-button").assertIsDisplayed()
            compose.onNodeWithTag("exploration-quest-unread", useUnmergedTree = true).assertExists()
            notice.performClick()
            compose.mainClock.advanceTimeBy(250)
            compose.onNodeWithTag("exploration-quest-drawer").assertIsDisplayed()
            compose.onNodeWithText("CURRENT OBJECTIVE").assertIsDisplayed()
            compose.onNodeWithText("Talk to Zeke in Zeke's Booth, east of the Search Bay.").assertIsDisplayed()
            capture("quest-hud-drawer.png")
            compose.onNodeWithContentDescription("Close Quest Peek").performClick()
            compose.mainClock.advanceTimeBy(250)
            assertEquals(menuBounds, compose.onNodeWithTag("exploration-menu-button").fetchSemanticsNode().boundsInRoot)
            questButton.assertIsDisplayed().performClick()
            compose.mainClock.advanceTimeBy(250)
            compose.onNodeWithTag("exploration-quest-drawer").assertIsDisplayed()
            compose.onNodeWithContentDescription("Close Quest Peek").performClick()
            compose.mainClock.advanceTimeBy(250)
            walk("east", "checkpoint_booth")
            talk("Zeke")
            compose.waitUntil(8_000) {
                "w1_mq02" in services.sessionStore.state.value.completedQuests &&
                    "w1_mq03" in services.sessionStore.state.value.activeQuests &&
                    services.questPresentations.updates.any { it.questId == "w1_mq02" && it.type == QuestBannerType.COMPLETED }
            }
            assertEquals("w1_mq03", services.sessionStore.state.value.trackedQuestId)
            assertTrue(services.inventoryService.hasItem("mine_access_badge"))
            assertFalse(services.questPresentations.important.any {
                it is com.example.starborn.ui.events.QuestPresentationState.Important.Detail && it.event.questId == "w1_mq02"
            })

            // Leave the real quest queue intact. Acknowledge reward prompts and the next quest's card.
            var echoCardSeen = false
            compose.waitUntil(15_000) {
                compose.mainClock.advanceTimeBy(100)
                val echoContinue = compose.onAllNodesWithTag("quest-continue-new-w1_mq03").fetchSemanticsNodes()
                when {
                    echoContinue.isNotEmpty() -> {
                        echoCardSeen = true
                        compose.onNodeWithTag("quest-continue-new-w1_mq03").performClick()
                    }
                    vm.uiState.value.prompt != null -> compose.runOnUiThread {
                        vm.dismissPrompt(vm.uiState.value.prompt?.id)
                    }
                    vm.uiState.value.levelUpPrompt != null -> compose.runOnUiThread { vm.dismissLevelUpPrompt() }
                    vm.uiState.value.narrationPrompt != null -> compose.runOnUiThread { vm.dismissNarration() }
                }
                compose.onAllNodesWithText("Quest completed").fetchSemanticsNodes().size == 1
            }
            assertTrue("The Echo should retain its full New Quest card", echoCardSeen)
            compose.onNodeWithText("Quest completed").assertIsDisplayed()
            compose.onNodeWithText("Shift Clearance").assertIsDisplayed()
            compose.mainClock.advanceTimeBy(250)
            compose.onRoot().captureToImage().asAndroidBitmap().let { bitmap ->
                File(context.cacheDir, "shift-clearance-completed.png").outputStream().use {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
            }
            compose.mainClock.advanceTimeBy(5_000)
            compose.onNodeWithText("Quest completed").assertDoesNotExist()
        } finally {
            compose.runOnUiThread {
                if (::vm.isInitialized) {
                    vm.runtime.close()
                    vm.viewModelScope.cancel()
                }
                services.release()
            }
        }
    }

    @Test fun fieldQuestNoticeSwipesLeftRightUpAndKeepsUnreadBadge() {
        val state = QuestPresentationState(showCompactCompletions = true)
        fun push(id: String, title: String, objective: String) = state.accept(
            UiEvent.ShowQuestBanner(
                questId = id,
                questTitle = title,
                type = QuestBannerType.PROGRESS,
                objectives = listOf(
                    QuestObjectiveStatus(
                        id = "${id}_obj",
                        text = objective,
                        completed = false,
                        role = QuestObjectiveRole.NEXT
                    )
                )
            ),
            now = 1_000L + state.updates.size * 500L
        )
        push("q1", "First Quest", "Check the console.")
        push("q2", "Second Quest", "Meet Zeke at the gate.")
        push("q3", "Third Quest", "Reach the launch bay.")
        var openedJournalId: String? = null
        compose.setContent {
            StarbornTheme {
                Box(Modifier.size(360.dp, 640.dp)) {
                    FieldQuestNotice(
                        state = state,
                        palette = QuestHudPalette(
                            Color(0xFF80E0FF),
                            Color(0xFF070E18),
                            Color(0xFF80E0FF)
                        ),
                        reducedMotion = true,
                        showPulse = false,
                        onObjectiveChecked = {},
                        onOpenJournal = { openedJournalId = it },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 8.dp, start = 16.dp, end = 16.dp)
                    )
                }
            }
        }
        compose.onNodeWithText("Check the console.").assertIsDisplayed()
        assertEquals(3, state.unreadQuestCount)

        // Exceed touch slop on dense screens while staying below the dismissal threshold.
        compose.onNodeWithTag("exploration-quest-notice").performTouchInput {
            swipeRight(startX = centerX, endX = centerX + 24.dp.toPx(), durationMillis = 180)
        }
        compose.waitForIdle()
        compose.onNodeWithText("Check the console.").assertIsDisplayed()

        // Swipe left dismisses q1 without opening journal or clearing unread count.
        compose.onNodeWithTag("exploration-quest-notice").performTouchInput { swipeLeft() }
        compose.waitForIdle()
        assertNull(openedJournalId)
        assertEquals(3, state.unreadQuestCount)
        compose.onNodeWithText("Meet Zeke at the gate.").assertIsDisplayed()

        // Swipe up dismisses q2 and reveals q3.
        compose.onNodeWithTag("exploration-quest-notice").performTouchInput {
            swipeUp(startY = bottom - 4f, endY = top - 80f, durationMillis = 150)
        }
        compose.waitForIdle()
        assertNull(openedJournalId)
        assertEquals(3, state.unreadQuestCount)
        compose.onNodeWithText("Reach the launch bay.").assertIsDisplayed()

        // Swipe right dismisses q3 cleanly.
        compose.onNodeWithTag("exploration-quest-notice").performTouchInput { swipeRight() }
        compose.waitForIdle()
        assertNull(openedJournalId)
        assertEquals(3, state.unreadQuestCount)
        compose.onAllNodesWithTag("exploration-quest-notice").assertCountEquals(0)
    }
}
