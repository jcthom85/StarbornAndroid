package com.example.starborn.domain.crafting

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.data.assets.CraftingRecipeSource
import com.example.starborn.data.assets.WorldAssetDataSource
import com.example.starborn.domain.combat.*
import com.example.starborn.domain.inventory.*
import com.example.starborn.domain.model.*
import com.example.starborn.domain.session.GameSessionStore
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class CookingRefinementTest {
    private val reader = AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance)
    private val assets = WorldAssetDataSource(reader)
    private val items = reader.readList<Item>("items.json").associateBy { it.id }
    private val recipes = reader.readList<CookingRecipe>("recipes_cooking.json")
    private val tinkering = reader.readList<TinkeringRecipe>("recipes_tinkering.json")
    private val store = GameSessionStore().apply { setPlayer("nova"); setPartyMembers(listOf("nova")) }
    private val inventory = InventoryService(object : ItemCatalog {
        override fun load() {}
        override fun findItem(idOrAlias: String) = items[idOrAlias]
    }).apply { loadItems() }
    private val crafting = CraftingService(object : CraftingRecipeSource {
        override fun loadCookingRecipes() = recipes
        override fun loadTinkeringRecipes() = tinkering
    }, inventory, store)
    private val characters = assets.loadCharacters().associateBy { it.id }
    private val use = ItemUseController(inventory, crafting, store,
        skillNodesProvider = { assets.loadSkillNodes() }, charactersProvider = { characters })

    @Test fun combatOnlyClassificationMatchesFieldUseWithoutBlockingMealsOrMedicine() = runTest {
        val coffee = items.getValue("black_coffee")
        assertTrue(FieldItemRules.isCombatOnly(coffee, crafting.isPreparedMeal(coffee.id)))
        inventory.addItem(coffee.id, 2)
        val failed = use.useItem(coffee.id)
        assertTrue(failed is ItemUseController.Result.Failure)
        assertEquals(2, inventory.snapshot()[coffee.id])
        assertFalse(FieldItemRules.isCombatOnly(items.getValue("glowfish_broth"), true))
        assertFalse(FieldItemRules.isCombatOnly(items.getValue("medkit_i"), false))
    }

    @Test fun mealComparisonIncludesBonusesLostWhenReplacingAndDoesNotAlterTheMeal() {
        val current = MealRules.buff(items.getValue("glowfish_broth"), "nova").copy(remainingEncounters = 1)
        val proposed = MealRules.buff(items.getValue("ration_pack"), "nova")
        val comparison = MealRules.comparison(current, proposed)
        assertTrue(comparison.contains("Accuracy -5%"))
        assertFalse(comparison.contains("Focus +3"))
        assertTrue(comparison.contains("3 battles"))
        assertEquals(1, current.remainingEncounters)
    }

    @Test fun modComparisonUsesRealSlotsAndShowsTradeoffs() {
        store.setPartyMembers(listOf("nova", "zeke"))
        store.setMilestone("ms_w1_mq01_complete")
        inventory.addItem("nova_laser_blaster")
        inventory.addItem("zeke_shock_fists")
        store.setInventory(inventory.snapshot())
        store.setEquippedWeapon("nova", "nova_laser_blaster")
        store.setEquippedWeapon("zeke", "zeke_shock_fists")
        inventory.addItem("power_lens_mk_i")
        store.setInventory(inventory.snapshot())
        assertEquals(ModEquipResult.Success, store.tryEquipMod(ModLocation("nova", "weapon_mod1"), items.getValue("power_lens_mk_i")))
        val comparisons = crafting.equipmentComparison("ergonomic_grip")
        val nova = comparisons.single { it.target.key == "nova:weapon_mod1" }
        assertEquals("power_lens_mk_i", nova.equippedItemId)
        assertEquals(mapOf("focus" to -2), nova.statDeltas)
        assertEquals(1.6, nova.rateDeltas.getValue("Accuracy").delta, 0.001)
        assertEquals(1.7, nova.rateDeltas.getValue("Crit").delta, 0.001)
        assertNull(comparisons.single { it.target.key == "zeke:weapon_mod1" }.equippedItemId)
        assertNotNull(comparisons.single { it.target.key == "nova:armor_mod1" }.blockedReason)
    }

    @Test fun trailMixKeepsItsAbilityAndRestoredHealthDoesNotExceedTheNewCeiling() = runTest {
        val snack = items.getValue("mineral_trail_mix")
        assertEquals(40, snack.equipment!!.hpBonus)
        val effect = requireNotNull(snack.effect)
        assertEquals(6, effect.singleBuff!!.value)
        assertEquals(2, effect.singleBuff!!.duration)
        assertEquals(5, effect.cooldown)
        inventory.addItem(snack.id)
        inventory.addItem("glowfish_broth")
        use.useItem("glowfish_broth")
        store.decrementMealBuffEncounter()
        store.setEquippedItem("snack", snack.id, "nova")
        store.configureRestoredHpCeilings { state -> characters.mapValues { (_, player) ->
            PartyHealth.maxHp(player, state, items::get, assets.loadSkillNodes()) }
        }
        val saved = store.state.value.copy(partyMemberHp = mapOf("nova" to 240))
        store.restore(saved)
        assertEquals(160, store.state.value.partyMemberHp["nova"])
        assertEquals(saved.inventory, store.state.value.inventory)
        assertEquals(2, store.state.value.activeMealBuff!!.remainingEncounters)
        store.restore(saved.copy(partyMemberHp = mapOf("nova" to 50)))
        assertEquals(50, store.state.value.partyMemberHp["nova"])
    }

    @Test fun cookAndEatChecksReplacementBeforeSpendingIngredients() = runTest {
        inventory.addItem("glowfish_broth")
        use.useItem("glowfish_broth")
        val recipe = recipes.single { it.id == "provision_spiced_ration_cache" }
        recipe.ingredients.forEach { (id, amount) -> inventory.addItem(id, amount * 2) }
        val before = inventory.snapshot()
        val active = store.state.value.activeMealBuff
        assertTrue(use.cookAndEat(recipe.id, "nova", batch = 2) is ItemUseController.Result.Failure)
        assertEquals(before, inventory.snapshot())
        assertEquals(active, store.state.value.activeMealBuff)
        assertTrue(use.cookAndEat(recipe.id, "nova", batch = 2, replaceMeal = true) is ItemUseController.Result.Success)
        assertTrue(inventory.snapshot().getValue("ration_pack") in 3..5)
        recipe.ingredients.keys.forEach { assertFalse(inventory.hasItem(it)) }
        assertEquals("nova", store.state.value.activeMealBuff!!.chefId)
        assertEquals(3, store.state.value.activeMealBuff!!.remainingEncounters)
    }

    @Test fun cookAndEatRejectsSnacksWithoutSpendingMaterials() = runTest {
        val recipe = recipes.single { it.id == "snack_mineral_trail_mix" }
        inventory.restore(recipe.ingredients)
        val before = inventory.snapshot()
        assertTrue(use.cookAndEat(recipe.id, "nova") is ItemUseController.Result.Failure)
        assertEquals(before, inventory.snapshot())
    }

    @Test fun replacementNeedsConfirmationAndDoesNotSpendFoodOnCancel() = runTest {
        inventory.addItem("glowfish_broth", 2)
        assertTrue(use.useItem("glowfish_broth") is ItemUseController.Result.Success)
        val active = store.state.value.activeMealBuff
        assertTrue(use.useItem("glowfish_broth") is ItemUseController.Result.Failure)
        assertEquals(1, inventory.snapshot()["glowfish_broth"])
        assertEquals(active, store.state.value.activeMealBuff)
        assertTrue(use.useItem("glowfish_broth", replaceMeal = true) is ItemUseController.Result.Success)
        assertFalse(inventory.hasItem("glowfish_broth"))
        assertEquals(3, store.state.value.activeMealBuff!!.remainingEncounters)
    }

    @Test fun snacksAndStimulantsCannotConsumeOrOverwriteMealsFromInventory() = runTest {
        inventory.addItem("glowfish_broth")
        use.useItem("glowfish_broth")
        val active = store.state.value.activeMealBuff
        listOf("mineral_trail_mix", "adrenaline").forEach { id ->
            inventory.addItem(id)
            assertTrue(use.useItem(id) is ItemUseController.Result.Failure)
            assertEquals(1, inventory.snapshot()[id])
            assertEquals(active, store.state.value.activeMealBuff)
        }
        assertNull(inventory.useItem("mineral_trail_mix"))
    }

    @Test fun percentageBonusesAndServingPerksUseCombatUnits() {
        val orion = MealRules.buff(items.getValue("celestial_fillet"), "orion")
        assertEquals(12, orion.focusBonus)
        assertEquals(12.0, orion.critBonus, 0.0)
        assertEquals(5, MealRules.buff(items.getValue("glowfish_broth"), "nova").accuracyBonus)
        assertEquals(3, MealRules.buff(items.getValue("ration_pack"), "nova").focusBonus)
        assertEquals(10, MealRules.buff(items.getValue("ration_pack"), "gh0st").statusResistBonus)
    }

    @Test fun healingHonorsEquipmentCeilingAndNeverLowersHp() = runTest {
        inventory.addItem("nova_helioguard_plate")
        store.setInventory(inventory.snapshot())
        store.setEquippedArmor("nova", "nova_helioguard_plate")
        val ceiling = PartyHealth.maxHp(characters.getValue("nova"), store.state.value, items::get, assets.loadSkillNodes())
        store.setPartyMemberHp("nova", ceiling - 5)
        inventory.addItem("medkit_i", 2)
        assertTrue(use.useItem("medkit_i", "nova") is ItemUseController.Result.Success)
        assertEquals(ceiling, store.state.value.partyMemberHp["nova"])
        store.setPartyMemberHp("nova", ceiling + 20)
        use.useItem("medkit_i", "nova")
        assertEquals(ceiling + 20, store.state.value.partyMemberHp["nova"])
    }

    @Test fun regionalDiscoveryPersistsAndSnackCraftingDoesNotDuplicateOwnedAbility() {
        val recipe = recipes.single { it.id == "snack_mineral_trail_mix" }
        inventory.restore(recipe.ingredients)
        assertFalse(crafting.canCook(recipe))
        store.setRoomState(recipe.discoveryRoom!!, "cooking_discovered", true)
        assertTrue(crafting.canCook(recipe))
        assertTrue(crafting.cookMeal(recipe.id) is CraftingOutcome.Success)
        assertEquals(1, inventory.snapshot()[recipe.result])
        inventory.restore(inventory.snapshot() + recipe.ingredients)
        val before = inventory.snapshot()
        assertTrue(crafting.cookMeal(recipe.id) is CraftingOutcome.Failure)
        assertEquals(before, inventory.snapshot())
        assertFalse(crafting.canCook(recipe, 2))
    }

    @Test fun spicedRationsHaveCorrectBaseYieldAndBatchCosts() {
        val recipe = recipes.single { it.id == "provision_spiced_ration_cache" }
        inventory.restore(recipe.ingredients.mapValues { it.value * 3 })
        assertEquals(2, recipe.resultQuantity)
        val outcome = crafting.cookMeal(recipe.id, batch = 3) as CraftingOutcome.Success
        assertEquals(inventory.snapshot().getValue("ration_pack"), outcome.producedQuantity)
        assertTrue(inventory.snapshot().getValue("ration_pack") in 6..9)
        recipe.ingredients.keys.forEach { assertFalse(inventory.hasItem(it)) }
    }

    @Test fun regionalAlternativesStayHiddenUntilDiscoveredAndKeepTheirOwnCost() {
        val primary = recipes.single { it.id == "provision_tideglass_delight" }
        val fanfin = recipes.single { it.id == "provision_tideglass_delight_fanfin" }
        fun find(query: String) = crafting.knownCookingDishes("meal", query, inventory::itemDisplayName)
        fanfin.ingredients.forEach { (id, count) -> inventory.addItem(id, count) }
        assertTrue(find("Tideglass").isEmpty())
        assertTrue(find("Canopy Fanfin").isEmpty())

        crafting.recordCookingStationVisit(requireNotNull(fanfin.discoveryRoom))
        val dish = find("Tideglass").single()
        assertEquals("Tideglass Skewer", dish.title)
        assertEquals(listOf(primary, fanfin), dish.recipes)
        assertEquals(dish, find("Canopy Fanfin").single())
        assertEquals(fanfin, dish.chooseRecipe(null, 1, crafting::canCook))
        assertEquals(primary, dish.chooseRecipe(primary.id, 1, crafting::canCook))
        assertTrue(crafting.cookMeal(primary.id) is CraftingOutcome.Failure)
        assertTrue(inventory.hasItem("canopy_fanfin"))
        val outcome = crafting.cookMeal(fanfin.id) as CraftingOutcome.Success
        assertEquals(primary.result, outcome.itemId)
        assertEquals(outcome.producedQuantity, inventory.snapshot()[primary.result])
        assertFalse(inventory.hasItem("canopy_fanfin"))
        assertEquals(6, MealRules.buff(items.getValue(primary.result), null).accuracyBonus)
    }

    private fun actor(id: String, side: CombatSide, resistance: Int = 0) = Combatant(
        id, id, side, StatBlock(200, 10, 5, 5, 5, 5, 5, statusResistance = resistance))

    @Test fun combatMealAppliesHealingAndBuffWithoutWellFed() {
        val engine = CombatEngine()
        val base = engine.beginEncounter(CombatSetup(listOf(actor("nova", CombatSide.PLAYER)), listOf(actor("enemy", CombatSide.ENEMY))))
        val wounded = base.copy(combatants = base.combatants + ("nova" to base.combatants.getValue("nova").copy(hp = 10)))
        inventory.addItem("glowfish_broth")
        val processor = CombatActionProcessor(engine = engine, statusRegistry = StatusRegistry(), skillLookup = { null }, consumeItem = inventory::useItem)
        val result = processor.execute(wounded, CombatAction.ItemUse("nova", "glowfish_broth", "nova")) { CombatReward() }
        assertEquals(150, result.combatants.getValue("nova").hp)
        assertTrue(result.combatants.getValue("nova").buffs.any { it.effect.stat == "accuracy" && it.effect.value == 5 })
        assertNull(store.state.value.activeMealBuff)
        assertFalse(inventory.hasItem("glowfish_broth"))
    }

    @Test fun statusResistanceProtectsAgainstHostileEffectsButNotFriendlyEffects() {
        val engine = CombatEngine()
        val base = engine.beginEncounter(CombatSetup(listOf(actor("nova", CombatSide.PLAYER, 100)), listOf(actor("enemy", CombatSide.ENEMY))))
        assertTrue(engine.applyStatus(base, "nova", "stun", 2, sourceId = "enemy").combatants.getValue("nova").statusEffects.isEmpty())
        assertTrue(engine.applyStatus(base, "nova", "guard", 2, sourceId = "nova").combatants.getValue("nova").statusEffects.any { it.id == "guard" })
    }

    @Test fun salvageProtectsQuestToolsAndEquippedModsAndUsesExplicitReturns() {
        assertTrue(crafting.salvageFor("functional_cryo_inductor").isEmpty())
        assertTrue(crafting.salvageFor("thermal_cutter").isEmpty())
        assertEquals(mapOf("scrap_metal" to 1), crafting.salvageFor("salvage_lure"))
        store.setEquippedItem("weapon_mod1", "power_lens_mk_i", "nova")
        inventory.addItem("power_lens_mk_i")
        assertTrue(crafting.salvageFor("power_lens_mk_i").isEmpty())
        assertEquals(0, crafting.availableForCraft("power_lens_mk_i"))
    }

    @Test fun cookAndEatRoutesSingleTargetHealToMostInjuredPartyMemberAndRationSoupHealsAll() = runTest {
        store.setPartyMembers(listOf("nova", "zeke"))
        val novaMax = PartyHealth.maxHp(characters.getValue("nova"), store.state.value, items::get, assets.loadSkillNodes())
        val zekeMax = PartyHealth.maxHp(characters.getValue("zeke"), store.state.value, items::get, assets.loadSkillNodes())
        store.setPartyMemberHp("nova", novaMax)
        store.setPartyMemberHp("zeke", 25)

        // Single-target meal (Glowfish Broth: 140 HP) heals injured Zeke rather than full-HP Nova
        inventory.restore(mapOf("raw_glowfish" to 2, "herb" to 1))
        val cooked = use.cookAndEat("provision_glowfish_broth", "nova")
        assertTrue(cooked is ItemUseController.Result.Success)
        assertEquals(novaMax, store.state.value.partyMemberHp["nova"])
        assertEquals(minOf(zekeMax, 25 + 140), store.state.value.partyMemberHp["zeke"])

        // Ration Soup heals the entire party (90 HP each) and grants DEF +3 Well-Fed
        store.setPartyMemberHp("nova", 30)
        store.setPartyMemberHp("zeke", 20)
        inventory.restore(mapOf("ration_pack" to 1, "herb" to 1))
        val soup = use.cookAndEat("provision_ration_soup", "nova", replaceMeal = true)
        assertTrue(soup is ItemUseController.Result.Success)
        assertEquals(minOf(novaMax, 30 + 90), store.state.value.partyMemberHp["nova"])
        assertEquals(minOf(zekeMax, 20 + 90), store.state.value.partyMemberHp["zeke"])
        assertEquals(3, store.state.value.activeMealBuff?.defenseBonus)
    }

    @Test fun galleyMasteryUnlocksAtSixHearthsAndLateWorldSnacksDiscoverCleanly() {
        assertEquals(15, crafting.masterworkPercent())
        val lateSnacks = listOf(
            "snack_rattle_pepper" to "foundry_obsidian_shelf_scale_02",
            "snack_mindfruit_slice" to "orbital_customs_lounge",
            "snack_stellar_scone" to "deep_anchor_chamber_scale_04"
        )
        for ((recipeId, roomId) in lateSnacks) {
            val recipe = recipes.single { it.id == recipeId }
            inventory.restore(recipe.ingredients)
            assertFalse("$recipeId should require hearth discovery", crafting.canCook(recipe))
            val notices = crafting.recordCookingStationVisit(roomId)
            assertTrue(crafting.canCook(recipe))
            assertTrue(crafting.cookMeal(recipeId) is CraftingOutcome.Success)
            assertTrue(items.getValue(recipe.result).unsellable)
            if (roomId == "foundry_obsidian_shelf_scale_02") {
                assertTrue(notices.any { it.contains("Regional Recipe Discovered") })
                assertTrue(CraftingService.FIRST_SPECIALTY_MILESTONE in store.state.value.completedMilestones)
            }
        }
        listOf("pit_kitchen", "astra_common_room", "sector9_stream_falls").forEach {
            crafting.recordCookingStationVisit(it)
        }
        assertEquals(6, crafting.discoveredHearthCount())
        assertTrue(crafting.isSeasonedGalleyUnlocked())
        assertEquals(25, crafting.masterworkPercent())
        assertTrue(CraftingService.SEASONED_GALLEY_MILESTONE in store.state.value.completedMilestones)

        // Verify Well-Fed expiry notice fires on 3rd battle completion
        store.applyMealBuff(MealRules.buff(items.getValue("glowfish_broth"), "nova"))
        assertNull(store.consumeExpiredMealNotice())
        store.decrementMealBuffEncounter()
        store.decrementMealBuffEncounter()
        assertNull(store.consumeExpiredMealNotice())
        store.decrementMealBuffEncounter()
        assertEquals("Glowfish Broth", store.consumeExpiredMealNotice())
        assertNull(store.consumeExpiredMealNotice())
    }
}
