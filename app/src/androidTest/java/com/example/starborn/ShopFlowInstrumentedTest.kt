package com.example.starborn

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import java.io.File
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import com.example.starborn.di.AppServices
import com.example.starborn.feature.shop.ShopViewModel
import com.example.starborn.feature.shop.ui.ShopRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class ShopFlowInstrumentedTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun buysSuppliesInBulkEquipsAnAccessoryAndProtectsItFromSale() {
        val context = IsolatedProgressionContext(ApplicationProvider.getApplicationContext<Context>())
        val models = ViewModelStore()
        lateinit var services: AppServices
        lateinit var viewModel: ShopViewModel
        compose.runOnUiThread {
            services = AppServices(context, true)
            services.sessionStore.setPartyMembers(listOf("nova"))
            services.sessionStore.addCredits(5_000)
            viewModel = ShopViewModel(
                "upper_city_lounge",
                services.shopRepository,
                services.itemRepository,
                services.inventoryService,
                services.sessionStore
            )
            models.put("shop", viewModel)
        }

        try {
            compose.setContent {
                ServiceReviewTheme {
                    ShopRoute(viewModel, {}, false, false, services.voiceoverController)
                }
            }
            compose.onNodeWithContentDescription("Dialogue Popup").assertIsDisplayed()

            val screenshot = compose.onRoot().captureToImage().asAndroidBitmap()
            File(context.getExternalFilesDir(null), "upper-city-shop.png").outputStream().use {
                screenshot.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            val list = compose.onNodeWithTag("shop-buy-list")
            val medkit = viewModel.uiState.value.itemsForSale.first { it.id == "medkit" }
            compose.onNodeWithText("Supplies").performClick()
            list.performScrollToKey(medkit.id)
            compose.onNodeWithContentDescription("Buy multiple ${medkit.name}").performClick()
            compose.onNodeWithText("Buy ×2 · ◈ ${medkit.price * 2}").performClick()
            compose.runOnIdle { assertEquals(2, services.inventoryService.snapshot()[medkit.id]) }

            val sight = viewModel.uiState.value.itemsForSale.first { it.id == "precision_sight" }
            compose.onNodeWithText("Gear").performScrollTo().performClick()
            list.performScrollToKey(sight.id)
            compose.onNodeWithContentDescription("Buy ${sight.name} for ${sight.price}").performClick()
            compose.onNodeWithText("Equip on Nova").assertIsDisplayed().performClick()
            compose.runOnIdle {
                assertEquals(sight.id, services.sessionStore.state.value.equippedItems["nova:accessory"])
            }

            compose.onNodeWithText("Sell", ignoreCase = true).performClick()
            val sellList = compose.onNodeWithTag("shop-sell-list")
            sellList.performScrollToKey(sight.id)
            compose.onNodeWithText("Equipped · Nova").assertIsDisplayed()
            compose.onNodeWithText("Supplies").performClick()
            sellList.performScrollToKey(medkit.id)
            compose.onNodeWithContentDescription("Sell multiple ${medkit.name}").performClick()
            compose.onNodeWithText("Sell ×2", substring = true).performClick()
            compose.runOnIdle {
                assertNull(services.inventoryService.snapshot()[medkit.id])
                assertEquals(1, services.inventoryService.snapshot()[sight.id])
            }
        } finally {
            compose.runOnUiThread {
                models.clear()
                services.release()
            }
        }
    }
}
