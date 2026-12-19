package com.example.starborn

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import com.example.starborn.di.AppServices
import com.example.starborn.domain.combat.PartyHealth
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.feature.exploration.ui.ExplorationScreen
import com.example.starborn.feature.exploration.viewmodel.ExplorationViewModel
import com.example.starborn.feature.exploration.viewmodel.ExplorationViewModelFactory
import com.example.starborn.ui.theme.StarbornTheme
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.File

@OptIn(ExperimentalTestApi::class)
class RestRecoveryInstrumentedTest {
    @get:Rule val compose = createComposeRule()
    private lateinit var vm: ExplorationViewModel

    @Test
    fun novaRestsInHerBunkAndFadesBackToExploration() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val services = compose.runOnUiThread { AppServices(IsolatedProgressionContext(context), isTestSession = true) }
        try {
            runBlocking {
                services.userSettingsStore.setTutorialsEnabled(false)
                services.userSettingsStore.setScreenshakeDisabled(false)
                services.userSettingsStore.setFlashesDisabled(false)
            }
            compose.runOnUiThread {
                services.sessionStore.restore(
                    GameSessionState(
                        worldId = "world_1",
                        hubId = "hub_1_homestead",
                        roomId = "pit_nova_bunk",
                        playerId = "nova",
                        partyMembers = listOf("nova"),
                        activeQuests = setOf("w1_mq01"),
                        questStageById = mapOf("w1_mq01" to "wake_in_the_pit"),
                        completedMilestones = setOf("ms_w1_mq01_bunk_light_on"),
                        roomStates = mapOf("pit_nova_bunk" to mapOf("light_on" to true, "dark" to false))
                    )
                )
                vm = ExplorationViewModelFactory(services).create(ExplorationViewModel::class.java)
            }
            compose.mainClock.autoAdvance = false
            compose.setContent {
                StarbornTheme {
                    ExplorationScreen(vm, services.audioCuePlayer, services.uiEventBus, services.questPresentations, isTestSession = true)
                }
            }
            compose.waitUntil(15_000) {
                val ui = vm.uiState.value
                ui.currentRoom?.id == "pit_nova_bunk" && !ui.isLoading
            }
            compose.runOnUiThread { services.questPresentations.clear() }
            val nova = services.worldDataSource.loadCharacters().single { it.id == "nova" }
            val maxHp = PartyHealth.maxHp(
                nova, services.sessionStore.state.value, services.inventoryService::catalogItem,
                services.worldDataSource.loadSkillNodes()
            )
            compose.runOnUiThread { services.sessionStore.updatePartyVitals(mapOf("nova" to maxHp - 24)) }
            compose.mainClock.advanceTimeBy(4_000)
            compose.waitUntil(8_000) {
                compose.onAllNodesWithContentDescription("Rest action").fetchSemanticsNodes().size == 1
            }
            compose.onNodeWithContentDescription("Rest action").performClick()
            compose.waitUntil(5_000) {
                compose.mainClock.advanceTimeBy(100)
                compose.onAllNodesWithText("Recovered 24 HP").fetchSemanticsNodes().size == 1
            }
            compose.onNodeWithText("Recovered 24 HP").assertIsDisplayed()
            assertEquals(maxHp, services.sessionStore.state.value.partyMemberHp["nova"])

            compose.mainClock.advanceTimeBy(1_700)
            capture(context, "nova-bunk-rest.png")
            compose.onNodeWithTag("rest-recovery-continue").performClick()
            compose.mainClock.advanceTimeBy(800)
            compose.onNodeWithTag("rest-recovery").assertIsDisplayed()
            compose.onNodeWithText("Rested").assertDoesNotExist()
            capture(context, "nova-bunk-rest-fade.png")
            compose.waitUntil(3_000) {
                compose.mainClock.advanceTimeBy(100)
                compose.onAllNodesWithTag("rest-recovery").fetchSemanticsNodes().isEmpty()
            }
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

    private fun capture(context: Context, filename: String) {
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        File(context.cacheDir, filename).outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
