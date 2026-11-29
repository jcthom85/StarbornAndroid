package com.example.starborn.domain.crafting

import com.example.starborn.core.MoshiProvider
import com.example.starborn.data.assets.CraftingRecipeSource
import com.example.starborn.data.assets.FishingAssetDataSource
import com.example.starborn.domain.fishing.*
import com.example.starborn.domain.inventory.*
import com.example.starborn.domain.model.*
import com.example.starborn.domain.session.GameSessionStore
import com.example.starborn.feature.crafting.CraftingViewModel
import com.example.starborn.feature.fishing.viewmodel.FishingViewModel
import com.squareup.moshi.Types
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import java.io.File
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class ProvisionIntegrationTest {
    private val assets = listOf(File("app/src/main/assets"), File("src/main/assets")).first { it.isDirectory }
    private inline fun <reified T> list(name: String): List<T> = MoshiProvider.instance.adapter<List<T>>(
        Types.newParameterizedType(List::class.java, T::class.java)).fromJson(File(assets,name).readText()).orEmpty()
    private val items by lazy { list<Item>("items.json").associateBy { it.id } }
    private val cooking by lazy { list<CookingRecipe>("recipes_cooking.json") }
    private val tinkering by lazy { list<TinkeringRecipe>("recipes_tinkering.json") }
    private val fishing by lazy { MoshiProvider.instance.adapter(FishingData::class.java)
        .fromJson(File(assets,"recipes_fishing.json").readText())!! }
    private val dispatcher = StandardTestDispatcher()
    private lateinit var inventory: InventoryService
    private lateinit var store: GameSessionStore
    private lateinit var crafting: CraftingService
    private lateinit var source: FishingAssetDataSource

    @Before fun setup() {
        Dispatchers.setMain(dispatcher)
        inventory = InventoryService(object: ItemCatalog {
            override fun load() {}
            override fun findItem(idOrAlias: String) = items[idOrAlias]
        }).apply { loadItems() }
        store = GameSessionStore().apply { setPartyMembers(listOf("nova")); setPlayer("nova") }
        crafting = CraftingService(object: CraftingRecipeSource {
            override fun loadCookingRecipes() = cooking
            override fun loadTinkeringRecipes() = tinkering
        }, inventory, store)
        source = mockk { every { loadFishingData() } returns fishing }
    }
    @After fun cleanup() { Dispatchers.resetMain() }

    @Test fun repeatedFishingKeepsEveryCatchBeforeReturning() {
        val service = FishingService(source, inventory, sessionStore = store, craftingService = crafting)
        val vm = FishingViewModel(service, "sector9_stream")
        val emit = com.example.starborn.feature.fishing.viewmodel.FishingController::class.java.getDeclaredMethod("emitResult", FishingResult::class.java,
            com.example.starborn.domain.fishing.MinigameResult::class.java).apply { isAccessible = true }
        repeat(3) {
            emit.invoke(vm.runtime, FishingResult("raw_glowfish",1,"Caught"), com.example.starborn.domain.fishing.MinigameResult.SUCCESS)
            assertTrue(vm.uiState.value.lastCatchResult!!.secured)
            assertTrue(vm.uiState.value.lastCatchResult!!.uses.any { it.contains("Broth") })
            vm.resetFishing()
        }
        assertEquals(3, inventory.snapshot()["raw_glowfish"])
        assertEquals(inventory.snapshot(), store.state.value.inventory)
        val secured = service.secureCatch(FishingResult("raw_glowfish",1,"Caught"))
        service.secureCatch(secured)
        assertEquals(4, inventory.snapshot()["raw_glowfish"])
    }

    @Test fun everyAuthoredRecipeCanLoadRefreshAndCraftFromBench() {
        tinkering.forEach { recipe ->
            crafting.learnSchematic(recipe.id)
            inventory.restore(crafting.ingredientsFor(recipe) + recipe.tools.associateWith { 1 })
            assertTrue("${recipe.id} has an invalid base", recipe.base in crafting.ingredientsFor(recipe))
            val vm = CraftingViewModel(crafting, inventory, store)
            vm.autoFill(recipe.id)
            dispatcher.scheduler.runCurrent()
            assertEquals(recipe.id, vm.uiState.value.bench.preview?.recipeId)
            assertTrue("${recipe.id} should be craftable", vm.uiState.value.bench.canCraftSelection)
            vm.craftFromBench()
            dispatcher.scheduler.runCurrent()
            assertTrue("${recipe.id} output missing", inventory.hasItem(recipe.result))
        }
    }

    @Test fun fieldRecoveryHealsWhileCombatOnlyAntidoteStaysInInventory() = runTest {
        val nova = list<Player>("characters.json").single { it.id == "nova" }
        val use = ItemUseController(inventory, crafting, store) { mapOf(nova.id to nova) }
        inventory.restore(mapOf("herbal_poultice" to 1, "burn_salve" to 1, "antidote_flask" to 1))
        assertTrue(use.useItem("antidote_flask") is ItemUseController.Result.Failure)
        assertTrue(use.useItem("herbal_poultice") is ItemUseController.Result.Failure)
        assertEquals(1, inventory.snapshot()["antidote_flask"])
        assertEquals(1, inventory.snapshot()["herbal_poultice"])

        store.setPartyMemberHp(nova.id, 1)
        assertTrue(use.useItem("herbal_poultice") is ItemUseController.Result.Success)
        assertEquals(81, store.state.value.partyMemberHp[nova.id])
        assertTrue(use.useItem("burn_salve") is ItemUseController.Result.Success)
        assertEquals(120, store.state.value.partyMemberHp[nova.id])
        assertFalse(inventory.hasItem("herbal_poultice"))
        assertFalse(inventory.hasItem("burn_salve"))
    }

    @Test fun caughtFishCanBecomeAMealWhoseEffectsAndChefApplyOnlyWhenEaten() = runTest {
        inventory.restore(mapOf("raw_glowfish" to 2,"herb" to 1))
        assertTrue(crafting.cookMeal("provision_glowfish_broth","nova") is CraftingOutcome.Success)
        assertNull(store.state.value.activeMealBuff)
        val use = ItemUseController(inventory, crafting, store) { emptyMap() }
        assertTrue(use.useItem("glowfish_broth") is ItemUseController.Result.Success)
        val buff = store.state.value.activeMealBuff!!
        assertEquals(5, buff.accuracyBonus)
        assertEquals(3, buff.focusBonus)
        assertEquals("nova", buff.chefId)
        assertEquals(3, buff.remainingEncounters)
        repeat(3) { store.decrementMealBuffEncounter() }
        assertNull(store.state.value.activeMealBuff)
    }

    @Test fun allAuthoredFoodStatsSurviveConsumptionAndMealsReplaceRatherThanStack() = runTest {
        val use = ItemUseController(inventory, crafting, store) { emptyMap() }
        cooking.filter { it.category == "meal" }.forEach { recipe ->
            inventory.addItem(recipe.result)
            assertNotNull("${recipe.result} needs an effect", items.getValue(recipe.result).effect)
            assertTrue(use.useItem(recipe.result, replaceMeal = true) is ItemUseController.Result.Success)
            val buff = store.state.value.activeMealBuff!!
            assertEquals(recipe.result, buff.recipeId)
            items.getValue(recipe.result).effect!!.buffs.orEmpty().forEach { effect ->
                val actual = when(effect.stat) {
                    "accuracy" -> buff.accuracyBonus
                    "evasion" -> buff.evasionBonus
                    "strength" -> buff.strengthBonus
                    "defense" -> buff.defenseBonus
                    "agility" -> buff.agilityBonus
                    "luck" -> buff.luckBonus
                    "focus" -> buff.focusBonus - 3
                    "speed" -> buff.speedBonus
                    "crit" -> buff.critBonus.toInt()
                    "resist" -> buff.statusResistBonus
                    else -> error("Unsupported food stat ${effect.stat}")
                }
                assertEquals("${recipe.result}: ${effect.stat}", effect.value, actual)
            }
        }
    }

    @Test fun unrecruitedChefCannotGrantPerksOrSpendIngredients() {
        inventory.restore(mapOf("raw_glowfish" to 2,"herb" to 1))
        val before = inventory.snapshot()
        assertTrue(crafting.cookMeal("provision_glowfish_broth","orion") is CraftingOutcome.Failure)
        assertEquals(before, inventory.snapshot())
        assertNull(store.state.value.activeMealBuff)
    }

    @Test fun salvageIsOptionalAndEveryCatchHasARealItem() {
        val materialIds = setOf("scrap_metal","wiring_bundle","circuit_board","nano_filament")
        fishing.zones.forEach { (zone, catches) ->
            catches.forEach { assertTrue("$zone: ${it.itemId}", it.itemId in items) }
            assertTrue(catches.any { it.itemId in materialIds })
            assertTrue(catches.filter { it.itemId in materialIds }.sumOf { it.weight } < catches.sumOf { it.weight } / 5)
        }
        assertTrue(fishing.lures.any { it.id == "bioluminescent_lure" })
        assertTrue(fishing.lures.any { it.id == "salvage_lure" })
    }

    @Test fun salvageLureAndZoneBonusChangeActualCatchOdds() {
        val zone = fishing.zones.getValue("colony_pit_drain").let { FishingZone("colony_pit_drain","Drain",it) }
        fun catches(lure: FishingLure): Int {
            val service = FishingService(source,inventory,Random(42))
            return (1..5000).count { service.prepareEncounter(zone,fishing.rods.first(),lure)!!.catch.itemId in setOf("scrap_metal","wiring_bundle") }
        }
        val lure = fishing.lures.first { it.id == "salvage_lure" }
        assertTrue(catches(lure) > catches(lure.copy(zoneBonuses = emptyMap())))
        assertTrue(catches(lure) > catches(fishing.lures.first { it.id == "basic_lure" }))
    }

    @Test fun triadSynergySpoilerFreeHintsSalvesAndMasterMachinistWorkTogether() {
        // 1. Spoiler-free catch hints before & after discovering regional hearths
        val earlyEelUses = crafting.usesFor("stellarium_eel").joinToString("\n")
        assertTrue(earlyEelUses.contains("Stellarium Eel Skewer"))
        assertFalse("Undiscovered W6 Source Astral Feast must not spoil early", earlyEelUses.contains("Source Astral Feast"))
        assertTrue(earlyEelUses.contains("undiscovered"))
        crafting.recordCookingStationVisit("source_campfire")
        val lateEelUses = crafting.usesFor("stellarium_eel").joinToString("\n")
        assertTrue(lateEelUses.contains("Source Astral Feast"))

        // 2. Reciprocal Tinkering -> Cooking shared ingredient warnings
        val stabilizer = tinkering.single { it.id == "mod_phase_scale_stabilizer" }
        val cookingWarnings = crafting.sharedCookingNotes(stabilizer)
        assertTrue(cookingWarnings.any { it.contains("Void Ray") && it.contains("Celestial Fillet") })
        assertTrue(cookingWarnings.any { it.contains("Chronos Guppy") && it.contains("Chronos Stew") })

        // 3. Fish-to-Tinkering batchable field salves (Herbal Poultice & Burn Salve)
        val poultice = tinkering.single { it.id == "gadget_herbal_poultice" }
        val salve = tinkering.single { it.id == "gadget_burn_salve" }
        assertTrue(crafting.isBatchableTinkering(poultice))
        assertTrue(crafting.isBatchableTinkering(salve))
        inventory.restore(mapOf("raw_glowfish" to 2, "herb" to 3, "resonance_carp" to 1, "scrap_metal" to 1))
        assertTrue(crafting.craftTinkering("gadget_herbal_poultice", batch = 2) is CraftingOutcome.Success)
        assertTrue(crafting.craftTinkering("gadget_burn_salve", batch = 1) is CraftingOutcome.Success)
        assertEquals(2, inventory.snapshot()["herbal_poultice"])
        assertEquals(1, inventory.snapshot()["burn_salve"])

        // 4. Master Machinist milestone & +1 Scrap Metal bonus on Tier 2+ gear
        inventory.addItem("nova_starline_jacket", 1)
        store.setInventory(inventory.snapshot())
        val baseScrap = crafting.salvageFor("nova_starline_jacket")["scrap_metal"] ?: 0
        tinkering.take(CraftingService.MASTER_MACHINIST_SCHEMATICS).forEach { crafting.learnSchematic(it.id) }
        assertTrue(CraftingService.FIELD_TECH_MILESTONE in store.state.value.completedMilestones)
        assertTrue(CraftingService.MASTER_MACHINIST_MILESTONE in store.state.value.completedMilestones)
        assertTrue(crafting.isMasterMachinistUnlocked())
        val boostedScrap = crafting.salvageFor("nova_starline_jacket")["scrap_metal"] ?: 0
        assertEquals(baseScrap + 1, boostedScrap)

        // 5. CraftingController exposes Provision Guide & Mastery counts cleanly
        val vm = CraftingViewModel(crafting, inventory, store)
        dispatcher.scheduler.runCurrent()
        assertTrue(vm.uiState.value.isMasterMachinistUnlocked)
        assertTrue(vm.uiState.value.provisionGuide.isNotEmpty())
    }
}
