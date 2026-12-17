package com.example.starborn

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.example.starborn.di.AppServices
import com.example.starborn.feature.crafting.*
import com.example.starborn.feature.exploration.ui.ExplorationScreen
import com.example.starborn.feature.exploration.ui.menu.*
import com.example.starborn.feature.exploration.ui.tabs.*
import com.example.starborn.feature.exploration.viewmodel.*
import com.example.starborn.ui.theme.StarbornTheme
import com.example.starborn.feature.mainmenu.BurgQuestDemo
import kotlinx.coroutines.cancel
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import java.io.File

/** Disposable phone renders, including enlarged text and the guided repair result. */
class MobileFieldMenuReviewTest {
    @get:Rule val compose = createComposeRule()
    private fun capture(name: String) {
        if (!compose.mainClock.autoAdvance) compose.mainClock.advanceTimeBy(550)
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val directory = File(context.getExternalFilesDir(null), "mobile-menu-review").apply { mkdirs() }
        val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        File(directory, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }

    private fun reviewExploration(startRoom: String? = null, manualClock: Boolean = false, review: (AppServices, ExplorationViewModel, (Float) -> Unit) -> Unit) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = ApplicationProvider.getApplicationContext<Context>()
        lateinit var services: AppServices
        lateinit var vm: ExplorationViewModel
        lateinit var crafting: CraftingViewModel
        var scale by mutableStateOf(1f)
        instrumentation.runOnMainSync { services = AppServices(IsolatedProgressionContext(context), true) }
        SystemClock.sleep(1000)
        instrumentation.runOnMainSync {
            assertTrue(services.startDebugScenario("campaign_w1_mq02"))
            if (startRoom != null) {
                services.sessionStore.restore(services.sessionStore.state.value.copy(
                    worldId = "world_astra", hubId = "hub_astra", roomId = startRoom))
            }
            services.tutorialManager.cancelAllScheduled()
            services.promptManager.dismissCurrent()
            vm = ExplorationViewModelFactory(services).create(ExplorationViewModel::class.java)
            crafting = CraftingViewModel(services.craftingService, services.inventoryService, services.sessionStore)
        }
        if (manualClock) compose.mainClock.autoAdvance = false
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
                StarbornTheme { ExplorationScreen(vm, services.audioCuePlayer, services.uiEventBus, services.questPresentations, craftingViewModel = crafting) }
            }
        }
        try {
            review(services, vm) { scale = it }
        } finally {
            instrumentation.runOnMainSync { crafting.runtime.close(); crafting.viewModelScope.cancel(); vm.viewModelScope.cancel(); services.release() }
        }
    }

    @Test fun menuPagesAtNormalAndLargeText() = reviewExploration(manualClock = true) { services, vm, setScale ->
        // The live exploration scene can continue recomposing before the first menu opens.
        compose.waitUntil(15_000) { !vm.uiState.value.isLoading && vm.uiState.value.currentRoom != null }
        compose.mainClock.advanceTimeBy(1500)
        for (font in listOf(1f, 1.3f)) {
            compose.runOnIdle { setScale(font); vm.openMenuOverlay(MenuTab.STATS) }
            for (tab in listOf(MenuTab.STATS, MenuTab.INVENTORY, MenuTab.FIELD_KIT, MenuTab.JOURNAL, MenuTab.MAP, MenuTab.SETTINGS)) {
                compose.runOnIdle { vm.selectMenuTab(tab) }
                compose.mainClock.advanceTimeBy(250)
                capture("${font}-${tab.name}")
            }
        }
        compose.runOnIdle {
            services.sessionStore.setPartyMembers(BurgQuestDemo.party.take(2))
            vm.selectMenuTab(MenuTab.STATS)
        }
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(750)
        compose.onNodeWithText("Abilities").performScrollTo().performClick()
        compose.mainClock.advanceTimeBy(650)
        compose.onNodeWithText("Zeke").performClick()
        compose.waitUntil(5000) { vm.uiState.value.skillTreeOverlay?.characterId == "zeke" }
        capture("1.3-skills-zeke")
        compose.onNodeWithText("Back to Party").performClick()
        compose.mainClock.advanceTimeBy(650)
        compose.onNodeWithText("Attributes").performScrollTo().performClick()
        compose.mainClock.advanceTimeBy(650)
        compose.onNodeWithText("Nova").performClick()
        compose.waitUntil(5000) { vm.uiState.value.partyMemberDetails?.id == "nova" }
        assertEquals("nova", vm.uiState.value.partyMemberDetails?.id)
        capture("1.3-attributes-nova")
    }

    @Test fun tinkeringMenuFiltersBuildsAndShowsModChangesBeforeCrafting() = reviewExploration { services, vm, setScale ->
        val ready = listOf("gear_salvage_lure", "mod_ergonomic_grip_1", "mod_armor_plating_1", "gadget_pulse_grenade")
        val missing = "mod_cryo_bypass"
        compose.runOnIdle {
            services.inventoryService.restore(mapOf(
                "basic_lure" to 1, "ballistic_weave" to 1, "scrap_metal" to 6,
                "wiring_bundle" to 2, "battery" to 1, "nova_laser_blaster" to 1
            ))
            services.sessionStore.setMilestone("ms_w1_mq01_cryo_repaired")
            services.sessionStore.setMilestone("ms_w1_mq01_complete")
            services.sessionStore.setPartyMembers(listOf("nova"))
            services.sessionStore.setInventory(services.inventoryService.snapshot())
            assertTrue(services.sessionStore.setEquippedWeapon("nova", "nova_laser_blaster"))
            (ready + missing).forEach(services.craftingService::learnSchematic)
            vm.openMenuOverlay(MenuTab.STATS)
        }
        compose.onNodeWithText("Tinker").performClick()
        compose.onNodeWithTag("tinker-mode-quick-craft").performClick()
        compose.onNodeWithTag("tinker-job-craft-$missing").assertIsNotEnabled()
        compose.onNodeWithText("Craftable now", substring = true).assertIsDisplayed().performClick()
        compose.onNodeWithTag("tinker-job-$missing").assertDoesNotExist()
        ready.forEach { id -> compose.onNodeWithTag("tinker-job-craft-$id").assertIsEnabled() }
        capture("tinkering-menu-builds")

        val grip = "mod_ergonomic_grip_1"
        compose.onNodeWithTag("tinker-job-$grip").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Accuracy 96.2% → 98.2%").assertIsDisplayed()
        capture("tinkering-menu-inline-comparison")
        compose.onNodeWithTag("tinker-job-compare-$grip").performScrollTo().performClick()
        compose.onNodeWithTag("mod-comparison-target").performScrollTo().assertIsDisplayed()

        compose.runOnIdle { setScale(1.3f) }
        compose.onNodeWithTag("tinker-job-craft-$grip").performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithTag("tinkering-result").assertIsDisplayed()
        assertEquals(1, services.inventoryService.snapshot()["ergonomic_grip"])
        // The platform dialog window fades in independently of the Compose clock.
        SystemClock.sleep(450)
        capture("tinkering-menu-result-large-text")
    }

    @Test fun astraRecordsAndCrewPickerAtLargeText() = reviewExploration("astra_cargo_bay") { services, vm, setScale ->
        compose.runOnIdle { setScale(1.3f) }
        compose.waitUntil(10000) { vm.uiState.value.actions.any { it.name == "cargo records" } }
        compose.runOnIdle { vm.runtime.onActionSelected(vm.uiState.value.actions.single { it.name == "cargo records" }) }
        compose.onNodeWithText("Cargo Records").assertIsDisplayed()
        compose.onNodeWithText("Catch Log").performClick()
        compose.onNodeWithText("Astra Catch Log").assertIsDisplayed()
        capture("1.3-astra-catch-log")
        compose.onNodeWithText("Relics").performClick()
        compose.onNodeWithText("Relic Array").assertIsDisplayed()
        capture("1.3-astra-relic-array")
        compose.onNodeWithText("Close").performClick()
        compose.onNodeWithText("Astra Catch Log").assertDoesNotExist()
        for ((room, action, title) in listOf(
            Triple("astra_cargo_bay", "cargo records", "Cargo Records"),
            Triple("astra_quarters", "crew downtime", "Check on the crew"))) {
            compose.runOnIdle { services.sessionStore.setRoom(room) }
            compose.waitUntil(10000) { vm.uiState.value.currentRoom?.id == room && vm.uiState.value.actions.any { it.name == action } }
            compose.runOnIdle { vm.runtime.onActionSelected(vm.uiState.value.actions.single { it.name == action }) }
            compose.onNodeWithText(title).assertIsDisplayed()
            capture("1.3-astra-${action.replace(' ', '-')}")
            compose.onNodeWithText("Close").performClick()
            compose.onNodeWithText(title).assertDoesNotExist()
        }

    }

    @Test fun revisitingARoomKeepsItsInlineActionVisibleAndTappable() = reviewExploration("astra_cargo_bay") { services, vm, setScale ->
        compose.waitUntil(10_000) {
            vm.uiState.value.currentRoom?.id == "astra_cargo_bay" &&
                vm.uiState.value.actions.any { it.name == "cargo records" }
        }
        val records = compose.onAllNodesWithTag("room-action-cargo records").filter(hasClickAction()).onFirst()
        records.assertIsDisplayed()
        capture("room-text-default")

        compose.runOnIdle { services.sessionStore.setRoom("astra_common_room") }
        compose.waitUntil(10_000) { vm.uiState.value.currentRoom?.id == "astra_common_room" }
        compose.runOnIdle { services.sessionStore.setRoom("astra_cargo_bay") }
        compose.waitUntil(10_000) { vm.uiState.value.currentRoom?.id == "astra_cargo_bay" }
        compose.runOnIdle { setScale(1.3f) }
        compose.onNodeWithText("THE ASTRA").assertIsDisplayed()
        compose.onNodeWithText("Astra Cargo Bay").assertIsDisplayed()
        capture("room-text-large")
        records.assertIsDisplayed().performClick()
        compose.onNodeWithText("Cargo Records").assertIsDisplayed()
    }

    @Test fun astraRoomLinksOpenTheArcadeAndFilmDeckDirectly() = reviewExploration("astra_simulation_deck") { services, vm, _ ->
        compose.runOnIdle {
            val state = services.sessionStore.state.value
            val cabinets = com.example.starborn.feature.exploration.presentation.AstraCatalog.arcades
            services.sessionStore.restore(state.copy(arcadeProgress = cabinets.associate {
                it.id to com.example.starborn.domain.session.ArcadeCabinetProgress(discovered = true, repaired = true, installed = true)
            }))
        }
        val arcade = compose.onAllNodesWithContentDescription("arcade cabinets").onFirst()
        val films = compose.onAllNodesWithContentDescription("Great Frontier VHS").onFirst()
        arcade.assertIsDisplayed().performClick()
        compose.onNodeWithText("Arcade Cabinets").assertIsDisplayed()
        compose.onNodeWithText("Deep Mine Asteroid Drill").assertIsDisplayed()
        assertTrue(!vm.uiState.value.isTapeDeckVisible)
        SystemClock.sleep(350)
        capture("astra-arcade-cabinets")
        compose.onNodeWithText("Close").performClick()
        films.assertIsDisplayed().performClick()
        compose.waitUntil(5000) { vm.uiState.value.isTapeDeckVisible }
        compose.onNodeWithText("THE GREAT FRONTIER // FILM ARCHIVE").assertIsDisplayed()
        assertTrue(!vm.uiState.value.isAstraRecreationVisible)
        SystemClock.sleep(350)
        capture("astra-great-frontier-vhs")
    }

    @Test fun repairGuideAndResultRemainReachableWithLargeText() {
        var step by mutableStateOf(TinkeringTutorialStep.SLOT_BASE)
        var prefilled by mutableStateOf(false)
        var scale by mutableStateOf(1f)
        val accent = Color(0xFF75DCE8)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
                StarbornTheme {
                    ModernFieldMenu(MenuTab.FIELD_KIT, null, PartyStatusUi(), null, "125 credits",
                        scroll = rememberScrollState(), tinkerTutorial = true, gearTutorial = false, roomAccent = accent,
                        onSelectTab = {}, onSelectMember = {}, onBack = {}, onSave = {}, onClose = {}) {
                        val ready = step == TinkeringTutorialStep.SYNTHESIZE
                        ModernTinkerWorkbench(
                            bench = TinkeringBenchState(
                                mainItemId = if (step != TinkeringTutorialStep.SLOT_BASE) "cryo_inductor" else null,
                                mainItemName = if (step != TinkeringTutorialStep.SLOT_BASE) "Cryo-Inductor" else null,
                                componentNames = if (ready) listOf("Scrap Metal") else emptyList(),
                                preview = if (ready) TinkeringPreview("repair", "Functional Cryo-Inductor", null, "repair", null,
                                    "functional_cryo_inductor", true, "Restores the cold loop and unlocks Cryo Vent.") else null,
                                canCraftSelection = ready, prefilled = prefilled),
                            inventory = listOf(TinkeringItemChoice("cryo_inductor", "Cryo-Inductor", null, 1),
                                TinkeringItemChoice("scrap_metal", "Scrap Metal", null, 4)),
                            recipes = emptyList(), baseItemIds = setOf("cryo_inductor"),
                            componentOptions = mapOf("cryo_inductor" to setOf("scrap_metal")),
                            activeSlot = if (step == TinkeringTutorialStep.SLOT_BASE) ActiveBenchSlot.BASE else ActiveBenchSlot.COMPONENT_1,
                            accent = accent, tutorialStep = step, onSelectSlot = {}, onClearSlot = {},
                            onClear = {}, onItem = {}, onCraft = {}, onLoad = {})
                    }
                }
            }
        }
        for (font in listOf(1f, 1.3f)) {
            compose.runOnIdle { scale = font }
            for (current in listOf(TinkeringTutorialStep.SLOT_BASE, TinkeringTutorialStep.SLOT_COMPONENT, TinkeringTutorialStep.SYNTHESIZE)) {
                compose.runOnIdle { step = current }
                compose.onAllNodesWithText("Tutorial").assertCountEquals(1)
                compose.onNodeWithText("Component 2").assertDoesNotExist()
                if (current == TinkeringTutorialStep.SYNTHESIZE) {
                    compose.onNodeWithText("Functional Cryo-Inductor").assertIsDisplayed()
                    compose.onNodeWithText("Repair Cryo-Inductor")
                        .performScrollTo().assertIsDisplayed().assertIsEnabled()
                }
                capture("${font}-repair-${current.name}")
            }
            compose.runOnIdle { prefilled = true }
            compose.onAllNodesWithText("Tutorial").assertCountEquals(0)
            compose.onNodeWithText("Repair Cryo-Inductor").performScrollTo().assertIsDisplayed().assertIsEnabled()
            compose.runOnIdle { prefilled = false }
        }
    }
}
