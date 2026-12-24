package com.example.starborn.domain.crafting

import com.example.starborn.data.assets.CraftingRecipeSource
import com.example.starborn.domain.inventory.InventoryService
import com.example.starborn.domain.inventory.ItemCatalog
import com.example.starborn.domain.model.CookingRecipe
import com.example.starborn.domain.model.Item
import com.example.starborn.domain.model.TinkeringRecipe
import com.example.starborn.domain.session.GameSessionStore
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CraftingServiceTest {

    private lateinit var craftingService: CraftingService
    private lateinit var sessionStore: GameSessionStore

    @Before
    fun setup() {
        val inventoryService = InventoryService(EmptyItemCatalog()).apply { loadItems() }
        sessionStore = GameSessionStore()
        val recipeSource = EmptyRecipeSource()
        craftingService = CraftingService(recipeSource, inventoryService, sessionStore)
    }

    @Test fun ingredientAliasesCannotSpendTheSameStockTwice() {
        val inventory = InventoryService(TestItemCatalog(listOf(item("herb", "Green Herb")))).apply {
            loadItems()
            addItem("herb", 1)
        }
        assertFalse(inventory.consumeItems(mapOf("herb" to 1, "Green Herb" to 1)))
        assertEquals(mapOf("herb" to 1), inventory.snapshot())
        assertFalse(inventory.consumeItems(mapOf("herb" to -1)))
        assertEquals(mapOf("herb" to 1), inventory.snapshot())
        inventory.addItem("herb", 1)
        assertTrue(inventory.consumeItems(mapOf("herb" to 1, "Green Herb" to 1)))
        assertTrue(inventory.snapshot().isEmpty())
    }

    @Test fun oversizedAndInvalidCookingBatchesLeaveInventoryUnchanged() {
        val inventory = InventoryService(TestItemCatalog(listOf(item("herb", "Herb"), item("soup", "Soup")))).apply {
            loadItems()
            addItem("herb", 2)
        }
        val recipe = CookingRecipe(id = "soup", name = "Soup", ingredients = mapOf("herb" to 2), result = "soup")
        val service = CraftingService(TestRecipeSource(cooking = listOf(recipe)), inventory, sessionStore)
        listOf(0, -1, Int.MAX_VALUE).forEach { batch ->
            assertFalse(service.canCook(recipe, batch))
            assertTrue(service.cookMeal("soup", batch = batch) is CraftingOutcome.Failure)
            assertEquals(mapOf("herb" to 2), inventory.snapshot())
        }
    }

    @Test
    fun learnSchematicPersistsToSessionStore() {
        val learned = craftingService.learnSchematic("mod_power_lens_1")

        assertTrue(learned)
        assertTrue(craftingService.isSchematicLearned("mod_power_lens_1"))
        assertTrue("mod_power_lens_1" in sessionStore.state.value.learnedSchematics)
    }

    @Test
    fun learnSchematicReturnsFalseWhenAlreadyKnown() {
        val first = craftingService.learnSchematic("mod_power_lens_1")
        val second = craftingService.learnSchematic("mod_power_lens_1")

        assertTrue(first)
        assertFalse(second)
    }

    @Test
    fun isSchematicLearnedReflectsExistingSessionState() {
        sessionStore.learnSchematic("mod_insulated_lining_1")

        assertTrue(craftingService.isSchematicLearned("mod_insulated_lining_1"))
    }

    @Test
    fun craftProvisionConsumesIngredientsAndAddsResult() {
        val catalog = TestItemCatalog(
            listOf(
                item(id = "raw_glowfish", name = "Raw Glowfish"),
                item(id = "herb", name = "Herb"),
                item(id = "glowfish_broth", name = "Glowfish Broth")
            )
        )
        val inventory = InventoryService(catalog).apply {
            loadItems()
            addItem("Raw Glowfish", 2)
            addItem("Herb", 1)
        }
        val recipes = TestRecipeSource(
            tinkering = listOf(
                TinkeringRecipe(
                    id = "provision_glowfish_broth",
                    name = "Glowfish Broth",
                    description = null,
                    category = "provision",
                    method = "field_cook",
                    ingredients = mapOf("Raw Glowfish" to 2, "Herb" to 1),
                    result = "Glowfish Broth"
                )
            )
        )
        val service = CraftingService(recipes, inventory, GameSessionStore())

        val outcome = service.craftTinkering("provision_glowfish_broth")

        assertTrue(outcome is CraftingOutcome.Success)
        assertEquals("glowfish_broth", outcome.itemId)
        assertTrue(inventory.hasItem("Glowfish Broth"))
        assertFalse(inventory.hasItem("Raw Glowfish"))
    }

    @Test
    fun craftProvisionFailsWithoutConsumingWhenMissingIngredients() {
        val catalog = TestItemCatalog(
            listOf(
                item(id = "raw_glowfish", name = "Raw Glowfish"),
                item(id = "herb", name = "Herb"),
                item(id = "glowfish_broth", name = "Glowfish Broth")
            )
        )
        val inventory = InventoryService(catalog).apply {
            loadItems()
            addItem("Herb", 1)
        }
        val recipes = TestRecipeSource(
            tinkering = listOf(
                TinkeringRecipe(
                    id = "provision_glowfish_broth",
                    name = "Glowfish Broth",
                    description = null,
                    category = "provision",
                    method = "field_cook",
                    ingredients = mapOf("Raw Glowfish" to 2, "Herb" to 1),
                    result = "Glowfish Broth"
                )
            )
        )
        val service = CraftingService(recipes, inventory, GameSessionStore())

        val outcome = service.craftTinkering("provision_glowfish_broth")

        assertTrue(outcome is CraftingOutcome.Failure)
        assertFalse(inventory.hasItem("Glowfish Broth"))
        assertTrue(inventory.hasItem("Herb"))
    }

    @Test
    fun craftGearModConsumesComponentsAndGrantsResult() {
        val catalog = TestItemCatalog(
            listOf(
                item(id = "focusing_lens", name = "Focusing Lens", type = "component"),
                item(id = "wiring_bundle", name = "Wiring Bundle", type = "component"),
                item(id = "power_lens_mk_i", name = "Power Lens Mk. I", type = "gear")
            )
        )
        val inventory = InventoryService(catalog).apply {
            loadItems()
            addItem("Focusing Lens", 1)
            addItem("Wiring Bundle", 1)
        }
        val recipes = TestRecipeSource(
            tinkering = listOf(
                TinkeringRecipe(
                    id = "mod_power_lens_1",
                    name = "Power Lens Mk. I",
                    description = null,
                    category = "gear",
                    method = "mod",
                    ingredients = mapOf("Focusing Lens" to 1, "Wiring Bundle" to 1),
                    result = "Power Lens Mk. I"
                )
            )
        )
        val service = CraftingService(recipes, inventory, GameSessionStore())

        val outcome = service.craftTinkering("mod_power_lens_1")

        assertTrue(outcome is CraftingOutcome.Success)
        assertEquals("power_lens_mk_i", outcome.itemId)
        assertTrue(inventory.hasItem("Power Lens Mk. I"))
        assertFalse(inventory.hasItem("Focusing Lens"))
        assertFalse(inventory.hasItem("Wiring Bundle"))
    }

    @Test
    fun toolRequirementChecksLiveStockByIdNameAndAliasWithoutConsumingTheTool() {
        val tool = item("rod_01", "Field Rod").copy(aliases = listOf("Basic Lure"))
        val inventory = InventoryService(TestItemCatalog(listOf(tool, item("wire", "Wire"), item("hook", "Hook"))))
        inventory.loadItems()
        val recipe = TinkeringRecipe(
            id = "hook", name = "Hook", category = "gear", method = "mod",
            ingredients = mapOf("wire" to 1), result = "hook", tools = listOf("basic_lure")
        )
        val service = CraftingService(TestRecipeSource(tinkering = listOf(recipe)), inventory, sessionStore)
        inventory.addItem("wire")
        assertFalse(service.canCraft(recipe))
        inventory.addItem(tool.id)
        for (key in listOf("ROD 01", "field-rod", "basic_lure")) {
            assertTrue(key, service.canCraft(recipe.copy(tools = listOf(key))))
        }
        assertFalse(service.canCraft(recipe.copy(tools = listOf("basic_lure", "pliers"))))
        assertFalse(service.canCraft(recipe.copy(tools = listOf(" "))))
        inventory.removeItem(tool.id)
        assertFalse(service.canCraft(recipe))
        inventory.addItem(tool.id)
        assertTrue(service.craftTinkering(recipe.id) is CraftingOutcome.Success)
        assertEquals(mapOf(tool.id to 1, "hook" to 1), inventory.snapshot())
    }

    @Test
    fun craftRecipeWithoutToolsStillSucceeds() {
        val catalog = TestItemCatalog(
            listOf(
                item(id = "scrap_metal", name = "Scrap Metal", type = "component"),
                item(id = "armor_plating_mk_i", name = "Armor Plating Mk. I", type = "component")
            )
        )
        val inventory = InventoryService(catalog).apply {
            loadItems()
            addItem("Scrap Metal", 1)
        }
        val recipes = TestRecipeSource(
            tinkering = listOf(
                TinkeringRecipe(
                    id = "mod_armor_plating_1",
                    name = "Armor Plating Mk. I",
                    description = null,
                    category = "gear",
                    method = "mod",
                    ingredients = mapOf("Scrap Metal" to 1),
                    result = "Armor Plating Mk. I"
                )
            )
        )
        val service = CraftingService(recipes, inventory, GameSessionStore())

        val outcome = service.craftTinkering("mod_armor_plating_1")

        assertTrue(outcome is CraftingOutcome.Success)
        assertEquals("armor_plating_mk_i", outcome.itemId)
        assertTrue(inventory.hasItem("Armor Plating Mk. I"))
        assertFalse(inventory.hasItem("Scrap Metal"))
    }

    @Test
    fun craftTinkeringAddsResultAndConsumesParts() {
        val catalog = TestItemCatalog(
            listOf(
                item(id = "broken_projector", name = "Broken Projector", type = "misc"),
                item(id = "circuit_board", name = "Circuit Board", type = "component"),
                item(
                    id = "repaired_projector",
                    name = "Repaired Projector",
                    type = "misc",
                    categoryOverride = "supplies"
                )
            )
        )
        val inventory = InventoryService(catalog).apply {
            loadItems()
            addItem("Broken Projector", 1)
            addItem("Circuit Board", 1)
        }
        val recipes = TestRecipeSource(
            tinkering = listOf(
                TinkeringRecipe(
                    id = "repaired_projector",
                    name = "Repaired Projector",
                    description = null,
                    base = "Broken Projector",
                    components = listOf("Circuit Board"),
                    result = "Repaired Projector",
                    successMessage = "Fixed it."
                )
            )
        )
        val service = CraftingService(recipes, inventory, GameSessionStore())

        val outcome = service.craftTinkering("repaired_projector")

        assertTrue(outcome is CraftingOutcome.Success)
        assertEquals("repaired_projector", outcome.itemId)
        assertTrue(inventory.hasItem("repaired_projector"))
        assertFalse(inventory.hasItem("Broken Projector"))
        assertFalse(inventory.hasItem("Circuit Board"))
    }

    @Test
    fun cookMeal_consumes_ingredients_and_adds_meal() {
        val inventory = InventoryService(
            TestItemCatalog(
                listOf(
                    item("ration_pack", "Ration Pack"),
                    item("herb", "Herb"),
                    item("ration_soup", "Ration Soup", type = "consumable")
                )
            )
        ).apply {
            loadItems()
            addItem("ration_pack", 1)
            addItem("herb", 1)
        }
        val recipes = TestRecipeSource(
            cooking = listOf(
                CookingRecipe(
                    id = "provision_ration_soup",
                    name = "Ration Soup",
                    ingredients = mapOf("ration_pack" to 1, "herb" to 1),
                    result = "ration_soup",
                    successMessage = "Simmered Ration Soup."
                )
            )
        )
        val service = CraftingService(recipes, inventory, GameSessionStore())

        assertTrue(service.canCook(recipes.loadCookingRecipes().first()))
        val outcome = service.cookMeal("provision_ration_soup")

        assertTrue(outcome is CraftingOutcome.Success)
        assertEquals("ration_soup", (outcome as CraftingOutcome.Success).itemId)
        assertTrue(inventory.hasItem("ration_soup"))
        assertFalse(inventory.hasItem("ration_pack"))
        assertFalse(inventory.hasItem("herb"))
    }

    @Test
    fun batchCookingConsumesScaledIngredientsAndMultipliesYield() {
        val catalog = TestItemCatalog(
            listOf(
                item(id = "ration_pack", name = "Ration Pack"),
                item(id = "herb", name = "Herb"),
                item(id = "ration_soup", name = "Ration Soup")
            )
        )
        val inventory = InventoryService(catalog).apply {
            loadItems()
            addItem("ration_pack", 5)
            addItem("herb", 5)
        }
        val recipes = TestRecipeSource(
            cooking = listOf(
                CookingRecipe(
                    id = "provision_ration_soup",
                    name = "Ration Soup",
                    ingredients = mapOf("ration_pack" to 1, "herb" to 1),
                    result = "ration_soup",
                    resultQuantity = 1,
                    successMessage = "Simmered Ration Soup."
                )
            )
        )
        val service = CraftingService(recipes, inventory, GameSessionStore())

        assertTrue(service.canCook(recipes.loadCookingRecipes().first(), batch = 3))
        val outcome = service.cookMeal("provision_ration_soup", batch = 3)

        assertTrue(outcome is CraftingOutcome.Success)
        // Each of the three batch units has its own bonus-portion chance.
        val soupCount = inventory.snapshot()["ration_soup"] ?: 0
        assertTrue("Expected at least 3 soups, got $soupCount", soupCount >= 3)
        // Ingredients remaining: 5 - 3 = 2
        assertEquals(2, inventory.snapshot()["ration_pack"])
        assertEquals(2, inventory.snapshot()["herb"])
    }

    @Test
    fun cookingStoresServingPreferenceWithoutGrantingAnUneatenMealBuff() {
        val catalog = TestItemCatalog(
            listOf(
                item(id = "ration_pack", name = "Ration Pack"),
                item(id = "herb", name = "Herb"),
                item(id = "ration_soup", name = "Ration Soup")
            )
        )
        val inventory = InventoryService(catalog).apply {
            loadItems()
            addItem("ration_pack", 1)
            addItem("herb", 1)
        }
        val recipes = TestRecipeSource(
            cooking = listOf(
                CookingRecipe(
                    id = "provision_ration_soup",
                    name = "Ration Soup",
                    ingredients = mapOf("ration_pack" to 1, "herb" to 1),
                    result = "ration_soup"
                )
            )
        )
        val store = GameSessionStore()
        val service = CraftingService(recipes, inventory, store)

        service.cookMeal("provision_ration_soup", chefId = "nova")

        val activeBuff = store.state.value.activeMealBuff
        org.junit.Assert.assertNull(activeBuff)
        assertEquals("nova", store.state.value.mealChefId)
    }

    @Test
    fun ownedSchematicBlueprintUnlocksCraftAndConsumesBlueprintOnCraft() {
        val catalog = TestItemCatalog(
            listOf(
                item(id = "herb", name = "Herb", type = "ingredient"),
                item(id = "wiring_bundle", name = "Wiring Bundle", type = "component"),
                item(id = "source_resin", name = "Source Resin", type = "mod"),
                Item(
                    id = "schematic_source_resin",
                    name = "Schematic: Source Resin",
                    type = "schematic",
                    unsellable = true,
                    effect = com.example.starborn.domain.model.ItemEffect(learnSchematic = "mod_source_resin")
                )
            )
        )
        val inventory = InventoryService(catalog).apply {
            loadItems()
            addItem("herb", 2)
            addItem("wiring_bundle", 1)
        }
        val recipe = TinkeringRecipe(
            id = "mod_source_resin",
            name = "Source Resin",
            category = "gear",
            method = "mod",
            base = "herb",
            components = listOf("wiring_bundle"),
            ingredients = mapOf("herb" to 2, "wiring_bundle" to 1),
            result = "source_resin",
            requiresSchematic = true
        )
        val store = GameSessionStore()
        val service = CraftingService(TestRecipeSource(tinkering = listOf(recipe)), inventory, store)

        assertFalse(service.isSchematicLearned("mod_source_resin"))
        assertFalse(service.canCraft(recipe))

        inventory.addItem("schematic_source_resin", 1)
        assertTrue(service.isSchematicLearned("mod_source_resin"))
        assertTrue(service.canCraft(recipe))

        val outcome = service.craftTinkering("mod_source_resin")
        assertTrue(outcome is CraftingOutcome.Success)
        assertTrue(inventory.hasItem("source_resin"))
        assertFalse("Blueprint should be consumed once crafted", inventory.hasItem("schematic_source_resin"))
        assertTrue("mod_source_resin" in store.state.value.learnedSchematics)
    }

    @Test
    fun batchTinkeringAppliesOnlyToConsumableGadgets() {
        val catalog = TestItemCatalog(
            listOf(
                item(id = "battery", name = "Battery", type = "component"),
                item(id = "scrap_metal", name = "Scrap Metal", type = "component"),
                item(id = "pulse_grenade", name = "Pulse Grenade", type = "consumable"),
                Item(
                    id = "armor_plating_mk_i",
                    name = "Armor Plating Mk. I",
                    type = "mod",
                    equipment = com.example.starborn.domain.model.Equipment(slot = "mod", statMods = mapOf("defense" to 3))
                )
            )
        )
        val inventory = InventoryService(catalog).apply {
            loadItems()
            addItem("battery", 3)
            addItem("scrap_metal", 6)
        }
        val grenadeRecipe = TinkeringRecipe(
            id = "gadget_pulse_grenade",
            name = "Pulse Grenade",
            category = "gear",
            method = "gadget",
            base = "battery",
            components = listOf("scrap_metal"),
            ingredients = mapOf("battery" to 1, "scrap_metal" to 1),
            result = "pulse_grenade"
        )
        val modRecipe = TinkeringRecipe(
            id = "mod_armor_plating_1",
            name = "Armor Plating Mk. I",
            category = "gear",
            method = "mod",
            base = "scrap_metal",
            ingredients = mapOf("scrap_metal" to 2),
            result = "armor_plating_mk_i"
        )
        val service = CraftingService(TestRecipeSource(tinkering = listOf(grenadeRecipe, modRecipe)), inventory, GameSessionStore())

        assertTrue(service.isBatchableTinkering(grenadeRecipe))
        assertFalse(service.isBatchableTinkering(modRecipe))
        assertTrue(service.canCraft(grenadeRecipe, batch = 3))
        assertFalse(service.canCraft(grenadeRecipe, batch = 5))
        assertFalse(service.canCraft(modRecipe, batch = 2))
        assertTrue(service.craftTinkering("mod_armor_plating_1", batch = 2) is CraftingOutcome.Failure)

        val batchOutcome = service.craftTinkering("gadget_pulse_grenade", batch = 3)
        assertTrue(batchOutcome is CraftingOutcome.Success)
        assertEquals(3, inventory.snapshot()["pulse_grenade"])
        assertFalse(inventory.hasItem("battery"))
        assertEquals(3, inventory.snapshot()["scrap_metal"])
    }

    @Test
    fun catalogEquipmentSalvageProtectsLegendariesAndNeverCreatesArbitrage() {
        val reader = com.example.starborn.data.assets.AssetJsonReader(
            com.example.starborn.core.platform.DesktopAssetProvider(),
            com.example.starborn.core.MoshiProvider.instance
        )
        val itemsList = reader.readList<Item>("items.json")
        val recipesList = reader.readList<TinkeringRecipe>("recipes_tinkering.json")
        val catalog = TestItemCatalog(itemsList).apply { load() }
        val inventory = InventoryService(catalog).apply { loadItems() }
        val store = GameSessionStore()
        val service = CraftingService(TestRecipeSource(tinkering = recipesList), inventory, store)

        // Check unique workbench combinations across all recipes
        val signatures = mutableMapOf<Pair<String, Set<String>>, String>()
        recipesList.filter { !it.base.isNullOrBlank() }.forEach { recipe ->
            val comps = service.ingredientsFor(recipe).keys.filterNot { it.equals(recipe.base, ignoreCase = true) }.toSet()
            val sig = recipe.base!!.lowercase() to comps.map { it.lowercase() }.toSet()
            org.junit.Assert.assertNull("Duplicate workbench signature for ${recipe.id} and ${signatures[sig]}", signatures.put(sig, recipe.id))
        }

        // Legendary weapons cannot be scrapped
        inventory.addItem("nova_shift_breaker", 1)
        store.setInventory(inventory.snapshot())
        assertTrue(service.salvageFor("nova_shift_breaker").isEmpty())

        // Standard unequipped gear yields tier-scaled salvage strictly cheaper than purchase basis
        itemsList.filter { it.equipment != null && !it.unsellable && !it.rarity.equals("legendary", true) }.forEach { gear ->
            inventory.addItem(gear.id, 1)
            store.setInventory(inventory.snapshot())
            val salvage = service.salvageFor(gear.id)
            if (salvage.isNotEmpty()) {
                val salvageFaceValue = salvage.entries.sumOf { (partId, qty) ->
                    (catalog.findItem(partId)?.value ?: 0) * qty
                }
                val gearBasis = minOf(gear.value, gear.buyPrice ?: gear.value)
                if (gearBasis >= 90) {
                    assertTrue(
                        "Salvage face value ($salvageFaceValue) must stay below gear basis ($gearBasis) for ${gear.id}",
                        salvageFaceValue < gearBasis
                    )
                }
            }
        }
    }
}

private class EmptyItemCatalog : ItemCatalog {
    override fun load() {
        // no-op
    }

    override fun findItem(idOrAlias: String): Item? = null
}

private class EmptyRecipeSource : CraftingRecipeSource {
    override fun loadTinkeringRecipes(): List<TinkeringRecipe> = emptyList()
    override fun loadCookingRecipes(): List<CookingRecipe> = emptyList()
}

private class TestItemCatalog(private val items: List<Item>) : ItemCatalog {
    private val byKey: MutableMap<String, Item> = mutableMapOf()

    override fun load() {
        byKey.clear()
        items.forEach { item ->
            byKey[item.id.lowercase()] = item
            item.aliases.forEach { alias ->
                byKey[alias.lowercase()] = item
            }
            byKey[item.name.lowercase()] = item
        }
    }

    override fun findItem(idOrAlias: String): Item? = byKey[idOrAlias.lowercase()]
}

private class TestRecipeSource(
    private val tinkering: List<TinkeringRecipe> = emptyList(),
    private val cooking: List<CookingRecipe> = emptyList()
) : CraftingRecipeSource {
    override fun loadTinkeringRecipes(): List<TinkeringRecipe> = tinkering
    override fun loadCookingRecipes(): List<CookingRecipe> = cooking
}

private fun item(
    id: String,
    name: String,
    type: String = "ingredient",
    categoryOverride: String? = null
): Item = Item(
    id = id,
    name = name,
    aliases = listOf(name),
    type = type,
    categoryOverride = categoryOverride,
    value = 10
)
