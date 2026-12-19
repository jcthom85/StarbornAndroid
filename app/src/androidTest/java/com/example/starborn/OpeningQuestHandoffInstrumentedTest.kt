package com.example.starborn

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import com.example.starborn.di.AppServices
import com.example.starborn.feature.exploration.ui.ExplorationScreen
import com.example.starborn.feature.exploration.viewmodel.ExplorationViewModel
import com.example.starborn.feature.exploration.viewmodel.ExplorationViewModelFactory
import com.example.starborn.ui.events.QuestBannerType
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
                assertTrue(services.startDebugScenario("campaign_w1_mq02"))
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
                state.currentRoom?.id == room && !state.isLoading && state.roomTransition == null
            }
            fun talk(name: String) {
                compose.runOnUiThread { runtime.onNpcInteraction(name) }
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
            talk("Jed")
            assertTrue("w1_mq01" in services.sessionStore.state.value.completedQuests)
            assertTrue("w1_mq02" in services.sessionStore.state.value.activeQuests)
            compose.runOnUiThread { services.sessionStore.setRoom("checkpoint_queue") }
            awaitRoom("checkpoint_queue")
            talk("Guard Hank")
            assertTrue("ms_w1_mq02_hank_denied" in services.sessionStore.state.value.completedMilestones)
            compose.waitUntil(15_000) {
                compose.mainClock.advanceTimeBy(100)
                // Jed's preceding reward and quest handoff may still be queued when the
                // test navigates directly to Hank. Acknowledge those as a player would.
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
            compose.runOnUiThread { services.sessionStore.setRoom("checkpoint_booth") }
            awaitRoom("checkpoint_booth")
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
            compose.onRoot().captureToImage().asAndroidBitmap().let { bitmap ->
                File(context.cacheDir, "shift-clearance-completed.png").outputStream().use {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
            }
            compose.mainClock.advanceTimeBy(4_300)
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
}
