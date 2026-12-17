package com.example.starborn

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.AndroidAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.data.assets.CraftingAssetDataSource
import com.example.starborn.data.assets.WorldAssetDataSource
import com.example.starborn.domain.combat.StatusRegistry
import com.example.starborn.domain.crafting.CraftingService
import com.example.starborn.domain.inventory.InventoryService
import com.example.starborn.domain.inventory.ItemCatalog
import com.example.starborn.domain.model.Item
import com.example.starborn.domain.prompt.UIPromptManager
import com.example.starborn.domain.session.GameSessionStore
import com.example.starborn.feature.crafting.CraftingViewModel
import com.example.starborn.feature.crafting.ui.TinkeringRoute
import com.example.starborn.ui.theme.StarbornTheme
import java.io.File
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class TinkeringWorkbenchInstrumentedTest {
    @get:Rule val compose = createComposeRule()

    @Test fun cryoRepairGripEquipAndSpareLureSalvage() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val reader = AssetJsonReader(AndroidAssetProvider(context), MoshiProvider.instance)
        val items = reader.readList<Item>("items.json").associateBy { it.id }
        val inventory = InventoryService(object : ItemCatalog {
            override fun load() = Unit
            override fun findItem(idOrAlias: String) = items[idOrAlias]
        }).apply {
            loadItems()
            addItem("cryo_inductor")
            addItem("ballistic_weave")
            addItem("scrap_metal", 3)
            addItem("salvage_lure", 2)
            addItem("nova_laser_blaster")
        }
        val store = GameSessionStore().apply {
            setPlayer("nova")
            setPartyMembers(listOf("nova"))
            setMilestone("ms_w1_mq01_workshop_briefed")
            setInventory(inventory.snapshot())
            assertTrue(setEquippedWeapon("nova", "nova_laser_blaster"))
        }
        val assets = WorldAssetDataSource(reader)
        val service = CraftingService(CraftingAssetDataSource(reader), inventory, store,
            { assets.loadCharacters().associateBy { it.id } }, assets::loadSkillNodes, StatusRegistry(assets.loadStatuses()))
        service.learnSchematic("mod_ergonomic_grip_1")
        val viewModel = CraftingViewModel(service, inventory, store)
        val prompts = UIPromptManager()
        fun capture(name: String, node: SemanticsNodeInteraction = compose.onRoot()) {
            File(context.getExternalFilesDir(null), name).outputStream().use {
                node.captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        }
        try {
            compose.setContent {
                StarbornTheme {
                    TinkeringRoute(
                        viewModel, {}, { outcome ->
                            if (outcome.itemId == "functional_cryo_inductor") {
                                store.setMilestone("ms_w1_mq01_cryo_repaired")
                                store.setMilestone("ms_w1_mq01_complete")
                            }
                        }, {}, "jeds_bench", promptManager = prompts,
                        highContrastMode = false, largeTouchTargets = true
                    )
                }
            }
            compose.onNodeWithText("Base item", ignoreCase = true).performScrollTo().performClick()
            compose.onNodeWithText(items.getValue("cryo_inductor").name).performClick()
            compose.onNodeWithText("Component 1", ignoreCase = true).performScrollTo().performClick()
            compose.onNodeWithText("Scrap Metal").performClick()
            compose.onNodeWithText("Repair Cryo-Inductor").performScrollTo().assertIsEnabled().performClick()
            compose.onNodeWithTag("tinkering-result").assertIsDisplayed()
            compose.onNodeWithText("Coil repaired").assertIsDisplayed()
            compose.onNodeWithText("Functional Cryo-Inductor").assertIsDisplayed()
            compose.onNodeWithText("Cryo Vent applies Brittle", substring = true).assertDoesNotExist()
            compose.runOnIdle { store.unlockSkill("nova_cryo_vent") }
            compose.onNodeWithText("Cryo Vent applies Brittle", substring = true).assertIsDisplayed()
            assertTrue(inventory.hasItem("functional_cryo_inductor"))
            assertEquals(2, inventory.snapshot()["scrap_metal"])
            compose.onNodeWithText("Done").performClick()

            compose.onNodeWithTag("tinker-mode-quick-craft").performScrollTo().performClick()
            val grip = compose.onNodeWithTag("tinker-job-craft-mod_ergonomic_grip_1")
            grip.performScrollTo().assertIsEnabled()
            capture("tinkering-jobs-android.png")
            grip.performClick()
            compose.waitUntil(5_000) { inventory.hasItem("ergonomic_grip") }
            compose.onNodeWithText("Compare & equip").performClick()
            val resultDialog = hasAnyAncestor(hasTestTag("tinkering-result"))
            compose.onNode(hasText("Accuracy 96.2% → 98.2%", substring = true) and resultDialog).assertExists()
            compose.onNode(hasText("Crit 6.6% → 8.6%", substring = true) and resultDialog).assertExists()
            compose.onNode(hasText("Weapon damage · Physical") and resultDialog).assertExists()
            capture("tinkering-mod-comparison-android.png", compose.onNodeWithTag("tinkering-result"))
            compose.onNode(hasText("Nova · Weapon mod 1") and resultDialog and hasClickAction())
                .performScrollTo().performClick()
            assertEquals("ergonomic_grip", store.state.value.equippedItems["nova:weapon_mod1"])
            assertFalse(inventory.hasItem("scrap_metal"))

            compose.onNodeWithText("Scrap").performScrollTo().performClick()
            val scrap = compose.onAllNodesWithText("Scrap one", ignoreCase = true).onFirst()
            scrap.performScrollTo().performClick()
            compose.onNodeWithText("Keep item", ignoreCase = true).performClick()
            assertEquals(2, inventory.snapshot()["salvage_lure"])
            scrap.performClick()
            compose.onAllNodesWithText("Scrap one", ignoreCase = true).onLast().performClick()
            compose.onNodeWithText("Last spare", substring = true).assertExists()
            assertEquals(1, inventory.snapshot()["salvage_lure"])
            assertEquals(1, inventory.snapshot()["scrap_metal"])
        } finally {
            viewModel.runtime.close()
        }
    }
}
