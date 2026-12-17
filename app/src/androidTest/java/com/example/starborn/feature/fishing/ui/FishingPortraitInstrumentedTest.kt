package com.example.starborn.feature.fishing.ui

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.AndroidAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.data.assets.FishingAssetDataSource
import com.example.starborn.domain.fishing.*
import com.example.starborn.domain.inventory.*
import com.example.starborn.domain.model.Item
import com.example.starborn.domain.session.GameSessionStore
import com.example.starborn.feature.fishing.viewmodel.*
import com.example.starborn.ServiceReviewTheme
import com.example.starborn.ui.fishing.fishingFishSpritePath
import com.example.starborn.ui.fishing.fishingWaterBackdropPath
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class FishingPortraitInstrumentedTest {
    @get:Rule val rule = createComposeRule()
    @Test fun firstCatchUsesSwipeAndReelControlsAndSecuresInventoryOnce() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val reader = AssetJsonReader(AndroidAssetProvider(context), MoshiProvider.instance)
        val items = reader.readList<Item>("items.json").associateBy { it.id }
        val inventory = InventoryService(object : ItemCatalog {
            override fun load() = Unit
            override fun findItem(idOrAlias: String) = items[idOrAlias]
        }).apply { loadItems(); addItem("wooden_rod"); addItem("basic_lure") }
        val service = FishingService(FishingAssetDataSource(reader), inventory, object : Random() {
            override fun nextBits(bitCount: Int) = 0
            override fun nextDouble(until: Double) = until * 0.99
        }, GameSessionStore())
        val vm = FishingViewModel(service, "sector9_stream", Random(1))
        val deliveries = AtomicInteger()
        try {
            rule.setContent { ServiceReviewTheme { FishingScreen(vm, {}, {}, highContrastMode = false,
                largeTouchTargets = false, disableHaptics = true, onCatchResult = { deliveries.incrementAndGet() }) } }
            rule.onNodeWithText("Waters:").assertDoesNotExist()
            rule.onNodeWithText("Cast Line").assertIsDisplayed().performClick()
            rule.waitUntil(10_000) { vm.uiState.value.fishingState == FishingState.HOOKSET }
            rule.onNodeWithText("Set hook").assertIsDisplayed()
            rule.onNodeWithTag("fishing-portrait-scene").performTouchInput { swipeUp() }
            rule.waitUntil(5_000) { vm.uiState.value.fishingState == FishingState.READY }
            rule.onNodeWithText("I'm ready — start reeling").assertIsDisplayed().performClick()
            assertEquals("canopy_fanfin", vm.uiState.value.reelState?.fishItemId)
            val sceneAssets = listOf(fishingFishSpritePath("canopy_fanfin"), fishingWaterBackdropPath("sector9_stream"))
            sceneAssets.forEach { path -> context.assets.open(requireNotNull(path)).close() }
            val screenshot = File(context.getExternalFilesDir(null), "fishing-portrait-android.png")
            screenshot.outputStream().use { rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
            val deadline = System.currentTimeMillis() + 60_000
            var held = false
            var capturedWake = false
            while (vm.uiState.value.fishingState == FishingState.REELING && System.currentTimeMillis() < deadline) {
                val reel = requireNotNull(vm.uiState.value.reelState)
                val shouldHold = reel.phase !in setOf(FishingFightPhase.WARNING, FishingFightPhase.SURGE) && reel.tension < .65f
                if (shouldHold != held) {
                    rule.onNodeWithTag("fishing-reel-control").performTouchInput { if (shouldHold) down(center) else up() }
                    held = shouldHold
                }
                if (!capturedWake && reel.phase == FishingFightPhase.WARNING) {
                    File(context.getExternalFilesDir(null), "fishing-wake-android.png").outputStream().use {
                        rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
                    }
                    capturedWake = true
                }
                Thread.sleep(120)
            }
            rule.waitUntil(5_000) { vm.uiState.value.fishingState == FishingState.RESULT }
            if (held) rule.onRoot().performTouchInput { up() }
            rule.onNodeWithText("Details ›").assertIsDisplayed()
            rule.onNodeWithText("1 × Canopy Fanfin", substring = true).assertIsDisplayed()
            val resultScreenshot = File(context.getExternalFilesDir(null), "fishing-catch-android.png")
            resultScreenshot.outputStream().use {
                rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            assertTrue(requireNotNull(vm.uiState.value.lastCatchResult).secured)
            assertTrue(inventory.snapshot().getOrDefault("canopy_fanfin", 0) > 0)
            rule.waitUntil(5_000) { deliveries.get() == 1 }
            val secured = inventory.snapshot()
            rule.onNodeWithText("Change gear").assertIsDisplayed().performClick()
            rule.waitUntil(5_000) { vm.uiState.value.fishingState == FishingState.SETUP }
            rule.onNodeWithContentDescription("Catch Log").performClick()
            rule.onNodeWithText("Catch Log · 1/12 species · 1/6 waters").assertIsDisplayed()
            rule.onNodeWithText("Canopy Fanfin ·", substring = true).assertExists()
            rule.onNodeWithText("Salvage here · Old Boot", substring = true).performScrollTo().assertIsDisplayed()
            assertEquals(secured, inventory.snapshot())
            assertEquals(1, deliveries.get())
        } finally { vm.runtime.close() }
    }
}
