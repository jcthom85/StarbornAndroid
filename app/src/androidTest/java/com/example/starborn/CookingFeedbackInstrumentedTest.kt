package com.example.starborn

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.AndroidAssetProvider
import com.example.starborn.data.assets.*
import com.example.starborn.domain.crafting.CraftingService
import com.example.starborn.domain.inventory.*
import com.example.starborn.domain.model.Item
import com.example.starborn.domain.session.*
import com.example.starborn.feature.crafting.ui.CookingScreen
import com.example.starborn.ui.theme.StarbornTheme
import java.io.File
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class CookingFeedbackInstrumentedTest {
    @get:Rule val rule = createComposeRule()

    @Test fun cookingFarDownTheListShowsTheStandardResultWithoutScrollingBack() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val reader = AssetJsonReader(AndroidAssetProvider(context), MoshiProvider.instance)
        val items = reader.readList<Item>("items.json").associateBy { it.id }
        val source = CraftingAssetDataSource(reader)
        val meals = source.loadCookingRecipes().filter { it.category == "meal" }.sortedBy { it.name }
        val inventory = InventoryService(object : ItemCatalog {
            override fun load() = Unit
            override fun findItem(idOrAlias: String) = items[idOrAlias]
        }).apply {
            loadItems()
            meals.flatMap { it.ingredients.keys }.distinct().forEach { addItem(it, 100) }
        }
        val session = GameSessionStore().apply { restore(GameSessionState(
            playerId = "nova", partyMembers = listOf("nova"),
            roomStates = meals.mapNotNull { it.discoveryRoom }.associateWith { mapOf("cooking_discovered" to true) }
        )) }
        val service = CraftingService(source, inventory, session)
        val recipe = meals.last()
        val before = inventory.snapshot()[recipe.result] ?: 0
        rule.setContent { StarbornTheme { CookingScreen(service, inventory, "Campfire", {}) } }
        val dish = "cooking-select-${recipe.result}"
        rule.onNodeWithTag("cooking-recipes").performScrollToNode(hasTestTag(dish))
        capture("cooking-list-android.png")
        rule.onNodeWithTag(dish).performClick()
        rule.onNodeWithTag("cooking-option-${recipe.id}").performScrollTo().performClick()
        val cook = rule.onNodeWithTag("cook-${recipe.id}").assertIsEnabled()
        capture("cooking-ready-android.png")
        cook.performClick()
        rule.onNodeWithTag("cooking-result").assertIsDisplayed()
        rule.onNodeWithText("Packed for later").assertIsDisplayed()
        capture("cooking-result-android.png")
        rule.onNodeWithText("Done").assertIsDisplayed().performClick()
        rule.onNodeWithTag("cooking-result").assertDoesNotExist()
        assertTrue((inventory.snapshot()[recipe.result] ?: 0) > before)
    }

    private fun capture(name: String) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        File(context.getExternalFilesDir(null), name).outputStream().use {
            rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
