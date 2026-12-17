package com.example.starborn

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.AndroidAssetProvider
import com.example.starborn.data.assets.*
import com.example.starborn.data.repository.ShopRepository
import com.example.starborn.domain.crafting.CraftingService
import com.example.starborn.domain.crafting.IngredientSourceLookup
import com.example.starborn.domain.inventory.InventoryService
import com.example.starborn.domain.inventory.ItemCatalog
import com.example.starborn.domain.model.Item
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.domain.session.GameSessionStore
import com.example.starborn.feature.crafting.CraftingViewModel
import com.example.starborn.feature.crafting.ui.CookingScreen
import com.example.starborn.feature.exploration.ui.menu.FieldMenuDesign
import com.example.starborn.feature.exploration.ui.menu.LocalModernFieldMenu
import com.example.starborn.feature.exploration.ui.tabs.TinkerTabContent
import com.example.starborn.ui.theme.StarbornTheme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class IngredientSourcesInstrumentedTest {
    @get:Rule val compose = createComposeRule()

    @Test fun cookingShowsOneSourceAndKeepsOtherWatersBehindMore() {
        val fixture = Fixture(mapOf("raw_glowfish" to 1, "herb" to 1))
        val highContrast = mutableStateOf(false)
        compose.setContent {
            StarbornTheme {
                CookingScreen(fixture.crafting, fixture.inventory, "Campfire", {}, highContrastMode = highContrast.value)
            }
        }
        val dish = "cooking-select-glowfish_broth"
        compose.onNodeWithTag("cooking-recipes").performScrollToNode(hasTestTag(dish))
        compose.onNodeWithTag(dish).performClick()
        compose.onNodeWithText("Canopy Tide Pools").assertDoesNotExist()
        compose.onNodeWithTag("ingredient-source-Herb").assertDoesNotExist()
        compose.onNodeWithTag("ingredient-source-Raw Glowfish").performScrollTo().performClick()
        compose.onNodeWithText("Canopy Tide Pools").assertIsDisplayed()
        compose.onNodeWithText("Colony Drain Pool").assertDoesNotExist()
        capture("cooking-ingredient-source.png")
        compose.onNodeWithTag("ingredient-more-Raw Glowfish").performClick()
        compose.onNodeWithTag("ingredient-sources").assertIsDisplayed()
        compose.onNodeWithText("Colony Drain Pool").assertIsDisplayed()
        capture("cooking-ingredient-sources-dialog.png", compose.onNodeWithTag("ingredient-sources"))
        compose.onNodeWithContentDescription("Close sources").performClick()
        compose.onNodeWithTag("ingredient-source-Raw Glowfish").performClick()
        compose.onNodeWithText("Canopy Tide Pools").assertDoesNotExist()
        compose.runOnIdle { highContrast.value = true }
        compose.onNodeWithTag("ingredient-source-Raw Glowfish").performClick()
        compose.onNodeWithText("Canopy Tide Pools").assertIsDisplayed()
        capture("cooking-ingredient-source-high-contrast.png")
    }

    @Test fun tinkerShowsHintsInTheCurrentMenuAtLargeTextSize() {
        val recipe = "craft_nova_caliper_carbine"
        val grenade = "gadget_pulse_grenade"
        val fixture = Fixture(mapOf("battery" to 2, "scrap_metal" to 2, "wiring_bundle" to 2))
        fixture.crafting.learnSchematic(recipe)
        fixture.crafting.learnSchematic(grenade)
        val viewModel = CraftingViewModel(fixture.crafting, fixture.inventory, fixture.store)
        try {
            compose.setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalModernFieldMenu provides true, LocalDensity provides Density(density.density, 1.3f)) {
                    StarbornTheme {
                        Column(Modifier.fillMaxSize().background(FieldMenuDesign.shell)
                            .verticalScroll(rememberScrollState()).padding(12.dp)) {
                            TinkerTabContent(viewModel, FieldMenuDesign.cyan, FieldMenuDesign.border)
                        }
                    }
                }
            }
            compose.onNodeWithTag("tinker-mode-quick-craft").performScrollTo().performClick()
            val plate = "tinker-job-source-$recipe-Composite Plate"
            compose.onNodeWithTag(plate).performScrollTo().performClick()
            compose.onNodeWithTag("ingredient-sources").assertIsDisplayed()
            compose.onNodeWithText("Zenith Automated Commissary").assertIsDisplayed()
            compose.onNodeWithText("The Void").assertIsDisplayed()
            compose.onNodeWithContentDescription("Close sources").performClick()

            compose.onNodeWithTag("tinker-job-quantity-$grenade").performScrollTo().performClick()
            compose.onNodeWithTag("tinker-job-quantity-$grenade-2").performClick()
            compose.onNodeWithTag("tinker-job-craft-$grenade").performScrollTo().performClick()
            compose.onNodeWithTag("tinkering-result").assertIsDisplayed()
            compose.runOnIdle { assertEquals(2, fixture.inventory.snapshot()["pulse_grenade"]) }
            compose.onNodeWithText("Done").performClick()

            compose.onNodeWithText("Schematics").performScrollTo().performClick()
            compose.onNodeWithText("Search schematics…").performTextInput("Caliper")
            compose.onNodeWithText("Assemble Caliper Carbine", substring = true).performClick()
            compose.onNodeWithTag("tinker-job-craft-$recipe").assertDoesNotExist()
            compose.onNodeWithTag("ingredient-source-Wiring Bundle").performScrollTo().performClick()
            compose.onNodeWithText("Canopy Tide Pools").assertIsDisplayed()
            compose.onNodeWithText("Colony Drain Pool").assertDoesNotExist()
            capture("tinker-ingredient-source-large-text.png")
            compose.onNodeWithTag("ingredient-more-Wiring Bundle").performClick()
            compose.onNodeWithText("Colony Drain Pool").assertIsDisplayed()
            compose.onNodeWithContentDescription("Close sources").performClick()

            compose.onNodeWithTag("ingredient-source-Composite Plate").performScrollTo().performClick()
            compose.onNodeWithText("Zenith Automated Commissary").assertIsDisplayed()
            compose.onNodeWithText("Canopy Tide Pools").assertDoesNotExist()
            compose.onNodeWithTag("ingredient-more-Composite Plate").assertDoesNotExist()
            compose.onNodeWithText("Open in Workbench").performScrollTo().performClick()
            compose.onNodeWithTag("tinker-job-craft-$recipe").assertIsNotEnabled()
            compose.onNodeWithTag("tinker-job-$grenade").assertDoesNotExist()
            compose.onNodeWithTag("tinker-job-source-$recipe-Wiring Bundle").performScrollTo().performClick()
            compose.onNodeWithText("Canopy Tide Pools").assertIsDisplayed()
            compose.onNodeWithText("Sector 9").assertDoesNotExist()
            compose.onNodeWithText("Colony Drain Pool").assertIsDisplayed()
            compose.onNodeWithText("The Mines").assertIsDisplayed()
            capture("tinker-workbench-sources-large-text.png", compose.onNodeWithTag("ingredient-sources"))
            compose.onNodeWithContentDescription("Close sources").performClick()
            compose.onNodeWithText("Load assembly").performScrollTo().performClick()
            compose.onNodeWithText("Synthesis Bench", ignoreCase = true).performScrollTo().assertIsDisplayed()
        } finally {
            viewModel.runtime.close()
        }
    }

    private fun capture(name: String, node: SemanticsNodeInteraction = compose.onRoot()) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        File(context.getExternalFilesDir(null), name).outputStream().use {
            node.captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private class Fixture(stock: Map<String, Int>) {
        private val reader = AssetJsonReader(
            AndroidAssetProvider(InstrumentationRegistry.getInstrumentation().targetContext), MoshiProvider.instance
        )
        private val items = object : ItemCatalog {
            private val byId = reader.readList<Item>("items.json").associateBy { it.id }
            override fun load() = Unit
            override fun findItem(idOrAlias: String) = byId[idOrAlias]
        }
        val inventory = InventoryService(items).apply { loadItems(); restore(stock) }
        val store = GameSessionStore().apply {
            val catches = mapOf("caught:raw_glowfish" to true, "caught:wiring_bundle" to true)
            restore(GameSessionState(
                playerId = "nova", partyMembers = listOf("nova"), worldId = "world_2",
                inventory = stock, completedQuests = setOf("w4_mq20"),
                completedMilestones = setOf("ms_w2_mq05_complete"),
                roomStates = mapOf(
                    "fishing_journal:sector9_stream" to catches,
                    "fishing_journal:colony_pit_drain" to catches,
                    "orbital_customs_lounge" to mapOf("ingredient_shop:orbital_dispensary" to true)
                )
            ))
        }
        private val shops = ShopRepository(ShopAssetDataSource(reader)).apply { load() }
        val crafting = CraftingService(CraftingAssetDataSource(reader), inventory, store,
            ingredientSources = IngredientSourceLookup(WorldAssetDataSource(reader), FishingAssetDataSource(reader), shops, items))
    }
}
