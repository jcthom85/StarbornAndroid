package com.example.starborn.feature.shop

import com.example.starborn.domain.inventory.InventoryService
import com.example.starborn.domain.inventory.ItemCatalog
import com.example.starborn.domain.model.Item
import com.example.starborn.domain.model.ShopBuys
import com.example.starborn.domain.model.ShopDefinition
import com.example.starborn.domain.model.ShopPricing
import com.example.starborn.domain.model.ShopSells
import com.example.starborn.domain.model.ShopGate
import com.example.starborn.domain.session.GameSessionStore
import com.example.starborn.domain.shop.ShopCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ShopViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var itemCatalog: FakeItemCatalog
    private lateinit var inventoryService: InventoryService
    private lateinit var sessionStore: GameSessionStore
    private lateinit var viewModel: ShopViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(dispatcher)

        val items = mapOf(
            MEDKIT_ID to Item(
                id = MEDKIT_ID,
                name = "Field Medkit",
                aliases = listOf("medkit"),
                type = "consumable",
                value = 120,
                buyPrice = 150,
                description = "Restores a decent chunk of HP."
            ),
            SCRAP_ID to Item(
                id = SCRAP_ID,
                name = "Scrap Bundle",
                aliases = emptyList(),
                type = "junk",
                value = 40,
                buyPrice = 50,
                description = "A bundle of spare parts."
            ),
            RELIC_ID to Item(
                id = RELIC_ID,
                name = "Family Keepsake",
                aliases = emptyList(),
                type = "quest",
                value = 0,
                description = "Too sentimental to pawn.",
                unsellable = true
            )
        )

        itemCatalog = FakeItemCatalog(items)
        inventoryService = InventoryService(itemCatalog).apply { loadItems() }
        sessionStore = GameSessionStore()

        val shop = ShopDefinition(
            id = "mechanic",
            name = "Mechanic's Wares",
            portrait = null,
            pricing = ShopPricing(buyMarkdown = 0.35, sellMarkup = 1.0),
            sells = ShopSells(items = listOf(MEDKIT_ID, SCRAP_ID)),
            buys = ShopBuys(acceptTypes = listOf("consumable", "junk"))
        )
        val shopCatalog: ShopCatalog = FakeShopCatalog(mapOf(shop.id to shop))

        sessionStore.addCredits(500)

        viewModel = ShopViewModel(
            shopId = shop.id,
            shopCatalog = shopCatalog,
            itemCatalog = itemCatalog,
            inventoryService = inventoryService,
            sessionStore = sessionStore
        )

        dispatcher.scheduler.advanceUntilIdle()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun buyItemConsumesCreditsAndAddsInventory() = runTest(dispatcher) {
        assertTrue(viewModel.buyItem(MEDKIT_ID, 2))
        advanceUntilIdle()

        assertEquals(200, sessionStore.state.value.playerCredits)
        assertTrue(inventoryService.hasItem(MEDKIT_ID, 2))
    }

    @Test
    fun sellItemRestoresCreditsAndRemovesInventory() = runTest(dispatcher) {
        inventoryService.addItem(SCRAP_ID, 3)
        advanceUntilIdle()

        viewModel.sellItem(SCRAP_ID, 2)
        advanceUntilIdle()

        // Sell price uses buyMarkdown (0.35) applied to value 50 → 18 credits each (rounded).
        assertEquals(536, sessionStore.state.value.playerCredits)
        assertTrue(inventoryService.hasItem(SCRAP_ID, 1))
    }

    @Test
    fun sellItemHonorsUnsellableFlag() = runTest(dispatcher) {
        inventoryService.addItem(RELIC_ID, 1)
        advanceUntilIdle()

        val messageDeferred = async { viewModel.messages.first() }
        viewModel.sellItem(RELIC_ID, 1)
        advanceUntilIdle()

        assertEquals("Cannot sell this item.", messageDeferred.await())
        assertTrue(inventoryService.hasItem(RELIC_ID, 1))
    }

    @Test fun unstockedCatalogItemCannotBePurchased() = runTest(dispatcher) {
        assertFalse(viewModel.buyItem(RELIC_ID, 1))
        assertEquals(500, sessionStore.state.value.playerCredits)
        assertTrue(inventoryService.snapshot().isEmpty())
    }

    @Test fun overflowingPurchaseDoesNotGrantFreeItems() = runTest(dispatcher) {
        assertFalse(viewModel.buyItem(MEDKIT_ID, Int.MAX_VALUE))
        assertEquals(500, sessionStore.state.value.playerCredits)
        assertTrue(inventoryService.snapshot().isEmpty())
    }

    @Test fun repeatedSalesWithoutCollectorUpdatesCannotPayTwice() = runTest(dispatcher) {
        inventoryService.addItem(SCRAP_ID, 1)
        advanceUntilIdle()
        viewModel.sellItem(SCRAP_ID, 1)
        viewModel.sellItem(SCRAP_ID, 1)
        assertEquals(518, sessionStore.state.value.playerCredits)
        assertTrue(inventoryService.snapshot().isEmpty())
        assertEquals(inventoryService.snapshot(), sessionStore.state.value.inventory)
    }

    @Test fun purchaseByAliasImmediatelyPersistsInventory() = runTest(dispatcher) {
        viewModel.buyItem("medkit", 1)
        assertEquals(mapOf(MEDKIT_ID to 1), sessionStore.state.value.inventory)
        assertEquals(350, sessionStore.state.value.playerCredits)
    }

    @Test fun saleCannotOverflowCreditBalanceOrConsumeStock() = runTest(dispatcher) {
        inventoryService.addItem(SCRAP_ID, 1)
        sessionStore.addCredits(Int.MAX_VALUE - 500)
        viewModel.sellItem(SCRAP_ID, 1)
        assertEquals(Int.MAX_VALUE, sessionStore.state.value.playerCredits)
        assertEquals(1, inventoryService.snapshot()[SCRAP_ID])
    }

    @Test fun aliasGateUsesCurrentMilestonesWithoutWaitingForCollectors() = runTest(dispatcher) {
        val shop = ShopDefinition(id = "gated", name = "Gated", sells = ShopSells(
            items = listOf("medkit"), gates = mapOf("medkit" to ShopGate(listOf("ready")))))
        val vm = ShopViewModel(shop.id, FakeShopCatalog(mapOf(shop.id to shop)), itemCatalog,
            inventoryService, sessionStore)
        assertTrue(vm.uiState.value.itemsForSale.single().locked)
        vm.buyItem(MEDKIT_ID, 1)
        assertEquals(500, sessionStore.state.value.playerCredits)
        sessionStore.setMilestone("ready")
        vm.buyItem(MEDKIT_ID, 1)
        assertEquals(350, sessionStore.state.value.playerCredits)
        assertEquals(mapOf(MEDKIT_ID to 1), inventoryService.snapshot())
    }

    @Test fun explicitResaleValueDoesNotChangePurchasePrice() = runTest(dispatcher) {
        val item = Item(id = "crafted", name = "Crafted", type = "component", value = 300,
            buyPrice = 600, resaleValue = 80)
        val catalog = FakeItemCatalog(mapOf(item.id to item))
        val inventory = InventoryService(catalog).apply { loadItems(); addItem(item.id, 1) }
        val shop = ShopDefinition(id = "resale", name = "Resale",
            pricing = ShopPricing(buyMarkdown = 0.5, sellMarkup = 1.2),
            sells = ShopSells(items = listOf(item.id)))
        val vm = ShopViewModel(shop.id, FakeShopCatalog(mapOf(shop.id to shop)), catalog, inventory, sessionStore)
        assertEquals(720, vm.uiState.value.itemsForSale.single().price)
        assertEquals(40, vm.uiState.value.sellInventory.single().price)
        vm.sellItem(item.id, 1)
        assertEquals(540, sessionStore.state.value.playerCredits)
        assertTrue(inventory.snapshot().isEmpty())
    }

    @Test fun tokenCurrencyShopConsumesTokensAndBlocksSales() = runTest(dispatcher) {
        val tokenItem = Item(id = "item_arcade_token", name = "Arcade Token", type = "key_item", value = 0, unsellable = true)
        val prizeItem = Item(id = "relic_retro_overclock", name = "Retro Overclock Core", type = "accessory", value = 500, buyPrice = 1000)
        val catalog = FakeItemCatalog(mapOf(tokenItem.id to tokenItem, prizeItem.id to prizeItem))
        val inventory = InventoryService(catalog).apply {
            loadItems()
            addItem(tokenItem.id, 20)
        }
        val shop = ShopDefinition(
            id = "arcade_prize_shop",
            name = "Arcade Prize Dispenser",
            currencyItemId = tokenItem.id,
            currencyLabel = "Tokens",
            sells = ShopSells(
                items = listOf(prizeItem.id),
                itemPrices = mapOf(prizeItem.id to 15)
            ),
            buys = ShopBuys(acceptTypes = emptyList())
        )
        val vm = ShopViewModel(shop.id, FakeShopCatalog(mapOf(shop.id to shop)), catalog, inventory, sessionStore)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isTokenCurrency)
        assertEquals("Tokens", vm.uiState.value.currencyLabel)
        assertEquals(20, vm.uiState.value.credits)
        assertEquals(false, vm.uiState.value.allowSell)
        assertEquals(15, vm.uiState.value.itemsForSale.single().price)
        assertEquals(1, vm.uiState.value.itemsForSale.single().maxQuantity)

        val messageDeferred = async { vm.messages.first() }
        vm.buyItem(prizeItem.id, 1)
        advanceUntilIdle()

        assertEquals("Redeemed Retro Overclock Core for 15 tokens.", messageDeferred.await())
        assertEquals(5, inventory.snapshot()[tokenItem.id])
        assertEquals(1, inventory.snapshot()[prizeItem.id])
        assertEquals(500, sessionStore.state.value.playerCredits)

        // Second purchase should fail for insufficient tokens
        vm.buyItem(prizeItem.id, 1)
        advanceUntilIdle()
        assertEquals(5, inventory.snapshot()[tokenItem.id])
        assertEquals(1, inventory.snapshot()[prizeItem.id])
    }

    @Test
    fun gearItemsExposeCategoryIconsUpgradeDiffsAndOneTapEquip() = runTest(dispatcher) {
        val basicJacket = Item(
            id = "basic_jacket",
            name = "Workwear Jacket",
            type = "armor",
            value = 40,
            buyPrice = 60,
            equipment = com.example.starborn.domain.model.Equipment(slot = "armor", defense = 2)
        )
        val plating = Item(
            id = "armor_plating_mk_i",
            name = "Armor Plating Mk I",
            type = "armor",
            value = 100,
            buyPrice = 140,
            equipment = com.example.starborn.domain.model.Equipment(
                slot = "armor",
                defense = 6,
                passiveText = "+10% Shock Resistance"
            )
        )
        val meshMod = Item(
            id = "ablative_mesh",
            name = "Ablative Mesh",
            type = "mod",
            value = 90,
            buyPrice = 115,
            equipment = com.example.starborn.domain.model.Equipment(slot = "armor_mod1", defense = 2)
        )
        val catalog = FakeItemCatalog(
            mapOf(
                basicJacket.id to basicJacket,
                plating.id to plating,
                meshMod.id to meshMod
            )
        )
        val inventory = InventoryService(catalog).apply {
            loadItems()
            addItem(basicJacket.id, 1)
        }
        val store = GameSessionStore().apply {
            addCredits(400)
            setPartyMembers(listOf("nova", "zeke"))
            setInventory(inventory.snapshot())
            setEquippedArmor("nova", basicJacket.id)
        }
        val shop = ShopDefinition(
            id = "jeds_stock",
            name = "Jed's Spare Stock",
            portrait = "images/npcs/jed_portrait_v2.webp",
            sells = ShopSells(items = listOf(plating.id, meshMod.id)),
            buys = ShopBuys(acceptTypes = listOf("armor", "mod"))
        )
        val vm = ShopViewModel(shop.id, FakeShopCatalog(mapOf(shop.id to shop)), catalog, inventory, store)
        advanceUntilIdle()

        val platingUi = vm.uiState.value.itemsForSale.first { it.id == plating.id }
        assertEquals(ShopItemCategory.GEAR, platingUi.category)
        assertEquals(false, platingUi.stackable)
        assertEquals("images/items/armor_plating_mk_i.webp", platingUi.iconPath)
        assertEquals(0, platingUi.ownedCount)
        assertTrue(platingUi.upgradeChips.any { it.isUpgrade && it.label.contains("DEF +4") })
        assertEquals("nova", platingUi.recommendedEquipCharacterId)

        val modUi = vm.uiState.value.itemsForSale.first { it.id == meshMod.id }
        assertEquals(ShopItemCategory.MODS, modUi.category)
        assertEquals(false, modUi.stackable)

        val sellJacket = vm.uiState.value.sellInventory.first { it.id == basicJacket.id }
        assertEquals(false, sellJacket.canSell)
        assertEquals("Nova", sellJacket.equippedBy)

        assertTrue(vm.buyItem(plating.id, 1))
        assertFalse(vm.equipPurchasedItem(plating.id, "orion"))
        advanceUntilIdle()
        assertTrue(vm.equipPurchasedItem(plating.id, "nova"))
        advanceUntilIdle()

        assertEquals(plating.id, store.state.value.equippedArmors["nova"])
        val refreshedPlating = vm.uiState.value.itemsForSale.first { it.id == plating.id }
        assertEquals(1, refreshedPlating.ownedCount)
        assertTrue(refreshedPlating.upgradeChips.any { it.label == "Equipped · Nova" })
    }

    @Test
    fun sidegradeGearOffersEquipWithoutUpgradeHighlightAndPreservesReflectiveSellMethod() = runTest(dispatcher) {
        val currentArmor = Item(
            id = "current_armor",
            name = "Current Coat",
            type = "armor",
            value = 100,
            buyPrice = 120,
            equipment = com.example.starborn.domain.model.Equipment(
                slot = "armor",
                defense = 6,
                passiveText = "+10% Shock Resistance"
            )
        )
        val sidegradeArmor = Item(
            id = "sidegrade_armor",
            name = "Thermal Coat",
            type = "armor",
            value = 100,
            buyPrice = 130,
            equipment = com.example.starborn.domain.model.Equipment(
                slot = "armor",
                defense = 5,
                hpBonus = 15,
                passiveText = "+15% Burn Resistance"
            )
        )
        val catalog = FakeItemCatalog(mapOf(currentArmor.id to currentArmor, sidegradeArmor.id to sidegradeArmor))
        val inventory = InventoryService(catalog).apply {
            loadItems()
            addItem(currentArmor.id, 1)
        }
        val store = GameSessionStore().apply {
            addCredits(500)
            setPartyMembers(listOf("nova"))
            setInventory(inventory.snapshot())
            setEquippedArmor("nova", currentArmor.id)
        }
        val shop = ShopDefinition(
            id = "sidegrade_shop",
            name = "Sidegrade Stock",
            sells = ShopSells(items = listOf(sidegradeArmor.id)),
            buys = ShopBuys(acceptTypes = listOf("armor"))
        )
        val vm = ShopViewModel(shop.id, FakeShopCatalog(mapOf(shop.id to shop)), catalog, inventory, store)
        advanceUntilIdle()

        val ui = vm.uiState.value.itemsForSale.single()
        assertEquals("nova", ui.recommendedEquipCharacterId)
        assertFalse(ui.recommendedEquipIsUpgrade)

        val sellMethod = ShopController::class.java.getDeclaredMethod(
            "buildSellItems",
            ShopDefinition::class.java,
            List::class.java
        ).apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val sellList = sellMethod.invoke(vm.runtime, shop, inventory.state.value) as List<SellItemUi>
        assertEquals(1, sellList.size)
        assertFalse(sellList.single().canSell)
    }

    private class FakeItemCatalog(
        private val items: Map<String, Item>
    ) : ItemCatalog {
        override fun load() = Unit

        override fun findItem(idOrAlias: String): Item? {
            items[idOrAlias]?.let { return it }
            val normalized = idOrAlias.lowercase()
            return items.values.firstOrNull { item ->
                item.id.equals(normalized, ignoreCase = true) ||
                    item.name.equals(idOrAlias, ignoreCase = true) ||
                    item.aliases.any { it.equals(idOrAlias, ignoreCase = true) }
            }
        }
    }

    private class FakeShopCatalog(
        private val shops: Map<String, ShopDefinition>
    ) : ShopCatalog {
        override fun shopById(id: String?): ShopDefinition? = shops[id]
        override fun allShops(): Collection<ShopDefinition> = shops.values
    }

    companion object {
        private const val MEDKIT_ID = "medkit_basic"
        private const val SCRAP_ID = "scrap_bundle"
        private const val RELIC_ID = "family_relic"
    }
}
