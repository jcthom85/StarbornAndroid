package com.example.starborn

import android.content.Context
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.example.starborn.di.AppServices
import com.example.starborn.domain.model.GenericAction
import com.example.starborn.domain.session.GameSessionPersistence
import com.example.starborn.feature.exploration.ui.hud.DirectionIndicatorsOverlay
import com.example.starborn.feature.exploration.viewmodel.*
import com.example.starborn.ui.ShiftSupplies
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

class OpeningRevisionInstrumentedTest {
    @get:Rule val compose = createComposeRule()

    @Test fun shiftStripWaitsForDialogueThenOpensInventoryOnce() {
        val strip = mutableStateOf<String?>("Cryo-Inductor ×1 · Scrap Metal ×2 · Ration Pack ×1")
        var opens = 0
        val ready = mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setContent { ShiftSupplies(strip.value, true, ready.value, { strip.value = null }, { opens++ }) }
        compose.mainClock.advanceTimeBy(9_000)
        compose.onNodeWithText("Scrap Metal ×2", substring = true).assertDoesNotExist()
        ready.value = true
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithText("Scrap Metal ×2", substring = true).assertIsDisplayed().performClick()
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Scrap Metal ×2", substring = true).assertDoesNotExist()
        assertEquals(1, opens)
    }

    @Test fun hintAndFullDirectionsRemainOptional() {
        val showAlways = mutableStateOf(false)
        val phase = mutableStateOf("bunk")
        compose.setContent {
            com.example.starborn.ui.ObjectiveHelp(
                "Clue for ${phase.value}", "Route for ${phase.value}", showAlways.value, { showAlways.value = it }
            )
        }
        compose.onNodeWithText("Route for bunk").assertDoesNotExist()
        compose.onNodeWithText("Hint").performClick()
        compose.onNodeWithText("Clue for bunk").assertIsDisplayed()
        compose.onNodeWithText("Route for bunk").assertDoesNotExist()
        compose.onNodeWithText("Show directions").performClick()
        compose.onNodeWithText("Route for bunk").assertIsDisplayed()
        compose.onNodeWithText("Always show directions").performClick()
        compose.runOnIdle { phase.value = "shaft" }
        compose.onNodeWithText("Route for shaft").assertIsDisplayed()
        compose.onNodeWithText("Use hints instead").performClick()
        compose.onNodeWithText("Route for shaft").assertDoesNotExist()
        compose.onNodeWithText("Hint").assertIsDisplayed()
    }

    @Test fun quickQuestDrawerKeepsOptionalHintControlsInTheJournal() {
        val context = IsolatedProgressionContext(ApplicationProvider.getApplicationContext<Context>())
        val services = compose.runOnUiThread { AppServices(context, isTestSession = true) }
        val vm = compose.runOnUiThread {
            assertTrue(services.startDebugScenario("campaign_w1_mq01"))
            ExplorationViewModelFactory(services).create(ExplorationViewModel::class.java).also {
                it.runtime.setFullDirections(false)
            }
        }
        try {
            compose.waitUntil(12_000) { !vm.uiState.value.isLoading && !vm.uiState.value.settings.fullDirections }
            val quest = QuestSummaryUi(
                id = "w1_mq01", title = "Wake Up Call", summary = "",
                stageTitle = null, stageDescription = null, objectives = emptyList(),
                completed = false, stageIndex = 0, totalStages = 1,
                currentObjective = "Turn on the bunk light.",
                objectiveItems = listOf(QuestObjectiveUi("turn_on_bunk_light", "Turn on the bunk light.", false))
            )
            compose.setContent {
                androidx.compose.runtime.CompositionLocalProvider(
                    com.example.starborn.feature.exploration.ui.LocalOpeningController provides vm.runtime
                ) {
                    com.example.starborn.feature.exploration.ui.QuickQuestPeekOverlay(
                        visible = true, trackedQuest = quest, activeQuests = listOf(quest),
                        palette = com.example.starborn.ui.overlay.QuestHudPalette(
                            androidx.compose.ui.graphics.Color.Cyan, androidx.compose.ui.graphics.Color.Black,
                            androidx.compose.ui.graphics.Color.Cyan
                        ),
                        reducedMotion = true, onDismiss = {}, onTrackQuest = {},
                        onOpenFullJournal = {}, onOpenQuestDetails = {}
                    )
                }
            }
            compose.onNodeWithText("CURRENT OBJECTIVE").assertIsDisplayed()
            compose.onNodeWithText("Hint").assertDoesNotExist()
            compose.onNodeWithText("Show directions").assertDoesNotExist()
            compose.onNodeWithText("Tap the bunk light in the room description.").assertDoesNotExist()
            compose.runOnUiThread { vm.runtime.setFullDirections(true) }
            compose.waitUntil(5_000) { vm.uiState.value.settings.fullDirections }
            compose.onNodeWithText("Tap the bunk light in the room description.").assertIsDisplayed()
            compose.onNodeWithText("Use hints instead").assertDoesNotExist()
        } finally {
            compose.runOnUiThread {
                vm.runtime.close(); vm.viewModelScope.cancel()
                services.release()
            }
        }
    }

    @Test fun sideControlsCenterBetweenNorthAndSouthAndShaftLampDescribesJed() {
        val top = mutableStateOf(120.dp)
        val moves = mutableListOf<String>()
        compose.mainClock.autoAdvance = false
        compose.setContent {
            DirectionIndicatorsOverlay(
                mapOf(
                    "north" to DirectionIndicatorUi("north", DirectionIndicatorStatus.LOCKED),
                    "south" to DirectionIndicatorUi("south", DirectionIndicatorStatus.EXPLORED),
                    "west" to DirectionIndicatorUi("west", DirectionIndicatorStatus.EXPLORED),
                    "east" to DirectionIndicatorUi("east", DirectionIndicatorStatus.NEARBY_THREAT)
                ),
                { moves += it }, Modifier.fillMaxSize(), topClearance = top.value, showWestLamp = true
            )
        }
        fun centerY(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.center.y
        fun assertCentered() {
            val midpoint = (centerY("travel-locked-north") + centerY("travel-south")) / 2
            assertEquals(midpoint, centerY("travel-west"), 1f)
            assertEquals(midpoint, centerY("travel-threat-east"), 1f)
        }
        assertCentered()
        top.value = 212.dp
        compose.mainClock.advanceTimeBy(100)
        assertCentered()
        compose.onNodeWithContentDescription("Jed’s lamp", substring = true).performClick()
        assertEquals(listOf("west"), moves)
    }

    // Unmodified production-format saves earned on 1.3.196 by LegalRouteCampaignRunnerTest.
    @Test fun legacyOpeningSlotsPreserveInventoryAndRevealPowerOnlyUnderLoad() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = IsolatedProgressionContext(ApplicationProvider.getApplicationContext<Context>())
        val directory = File(context.filesDir, "datastore").apply { mkdirs() }
        val disk = GameSessionPersistence(directory)
        lateinit var services: AppServices
        instrumentation.runOnMainSync { services = AppServices(context) }
        try {
            for (slot in listOf(1, 2, 3, 4, 5, 6, 1)) {
                val name = "game_session_slot$slot.pb"
                instrumentation.context.assets.open("opening196/$name").use { source ->
                    File(directory, name).outputStream().use { source.copyTo(it) }
                }
                val old = requireNotNull(runBlocking { disk.readSlot(slot) })
                runBlocking(Dispatchers.Main) { assertTrue(services.loadSlot(slot)) }
                lateinit var vm: ExplorationViewModel
                instrumentation.runOnMainSync {
                    vm = ExplorationViewModelFactory(services).create(ExplorationViewModel::class.java)
                }
                try {
                    compose.waitUntil(12_000) {
                        val ui = vm.uiState.value
                        !ui.isLoading && ui.currentRoom?.id == old.roomId && ui.questLogActive.any { it.id == "w1_mq01" }
                    }
                    val state = services.sessionStore.state.value
                    assertEquals("tasks at slot $slot", old.questTasksCompleted["w1_mq01"], state.questTasksCompleted["w1_mq01"])
                    for (item in listOf("cryo_inductor", "scrap_metal", "ration_pack", "functional_cryo_inductor")) {
                        assertEquals("$item at slot $slot", old.inventory[item], services.inventoryService.snapshot()[item])
                    }
                    compose.runOnUiThread { vm.runtime.openQuestDetails("w1_mq01") }
                    compose.waitUntil(5_000) { vm.uiState.value.questDetail?.id == "w1_mq01" }
                    val ui = vm.uiState.value
                    val quest = ui.questLogActive.single { it.id == "w1_mq01" }
                    val detail = requireNotNull(ui.questDetail)
                    val texts = quest.objectives + detail.objectives.map { it.text } +
                        detail.stages.flatMap { it.objectives }.map { it.text }
                    assertFalse(texts.any { it.contains("surge", true) })
                    assertEquals(slot == 6, texts.contains("Cut the power."))
                    assertEquals(slot == 6, quest.currentObjective == "Cut the power.")
                    assertEquals(slot == 6, ui.actions.any { (it as? GenericAction)?.actionEvent == "w1_mq01_cut_test_power" })
                    if (slot == 1) {
                        assertEquals(listOf("reach_workshop"), quest.objectiveItems.filterNot { it.completed }.map { it.id })
                        assertEquals("Get to Jed’s bench beyond the Scrap Yard.", quest.cardHeading)
                        assertNull(quest.cardDescription)
                        assertTrue(quest.cardItems.isEmpty())
                    }
                    if (slot <= 3) assertFalse(texts.any { it.contains("governor", true) })
                    if (slot == 5) assertTrue("ms_w1_factory_sweep_seen" in state.completedMilestones)
                } finally {
                    instrumentation.runOnMainSync { vm.runtime.close(); vm.viewModelScope.cancel() }
                }
            }
        } finally { instrumentation.runOnMainSync { services.release() } }
    }
}
