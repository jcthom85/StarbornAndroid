package com.example.starborn.domain.fishing

import com.example.starborn.core.MoshiProvider
import com.example.starborn.data.assets.FishingAssetDataSource
import com.example.starborn.data.assets.CraftingRecipeSource
import com.example.starborn.domain.crafting.CraftingOutcome
import com.example.starborn.domain.crafting.CraftingService
import com.example.starborn.domain.inventory.InventoryService
import com.example.starborn.domain.inventory.ItemCatalog
import com.example.starborn.domain.model.Item
import com.example.starborn.domain.model.CookingRecipe
import com.example.starborn.domain.model.TinkeringRecipe
import com.example.starborn.domain.session.GameSessionStore
import com.example.starborn.feature.fishing.viewmodel.FishingState
import com.example.starborn.feature.fishing.viewmodel.FishingViewModel
import com.squareup.moshi.Types
import io.mockk.every
import io.mockk.mockk
import java.io.File
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*

@OptIn(ExperimentalCoroutinesApi::class)
class FishingRefinementTest {
    private val assets = listOf(File("app/src/main/assets"), File("src/main/assets")).first { it.isDirectory }
    private val data = MoshiProvider.instance.adapter(FishingData::class.java)
        .fromJson(File(assets, "recipes_fishing.json").readText())!!
    private val items = MoshiProvider.instance.adapter<List<Item>>(Types.newParameterizedType(List::class.java, Item::class.java))
        .fromJson(File(assets, "items.json").readText())!!.associateBy { it.id }
    private val dispatcher = StandardTestDispatcher()
    private lateinit var inventory: InventoryService
    private lateinit var store: GameSessionStore
    private lateinit var service: FishingService

    @Before fun setup() {
        Dispatchers.setMain(dispatcher)
        inventory = InventoryService(object : ItemCatalog {
            override fun load() {}
            override fun findItem(idOrAlias: String) = items[idOrAlias]
        }).apply { loadItems(); addItem("wooden_rod"); addItem("basic_lure") }
        store = GameSessionStore()
        val source = mockk<FishingAssetDataSource> { every { loadFishingData() } returns data }
        service = FishingService(source, inventory, object : Random() { override fun nextBits(bitCount: Int) = 0 }, store)
    }
    @After fun cleanup() { Dispatchers.resetMain() }

    @Test fun cleanCatchBonusPersistsAcrossOrdinaryCatchesWatersAndSpeciesAndCannotRepeat() {
        fun caught(id: String, zone: String, clean: Boolean = true) = service.secureCatch(
            FishingResult(id, 1, "Caught", zoneId = zone, cleanCatch = clean))
        val first = caught("raw_glowfish", "sector9_stream")
        assertEquals(1, first.cleanCatchProgress)
        caught("raw_glowfish", "sector9_stream", clean = false)
        service.secureCatch(FishingResult("raw_glowfish", 0, "Lost", zoneId = "sector9_stream", cleanCatch = true))
        assertEquals(1, store.state.value.fishingCleanCatchProgress)
        val zone = data.zones.entries.first { it.key != "sector9_stream" && it.value.any { fish -> fish.isNativeFish() } }
        caught(zone.value.first { it.isNativeFish() }.itemId, zone.key)
        val saved = store.state.value
        store.restore(saved)
        assertEquals(2, store.state.value.fishingCleanCatchProgress)
        val bonus = caught("resonance_carp", "sector9_stream")
        assertEquals(2, bonus.quantity)
        assertEquals(1, bonus.masteryBonusQuantity)
        assertEquals(0, bonus.cleanCatchProgress)
        val before = inventory.snapshot()
        service.secureCatch(bonus)
        assertEquals(before, inventory.snapshot())
        assertEquals(0, store.state.value.fishingCleanCatchProgress)
    }

    @Test fun salvageAndInvalidWatersCannotEarnCleanProgress() {
        val (zone, salvage) = data.zones.entries.firstNotNullOf { (zone, fish) ->
            fish.firstOrNull { !it.isNativeFish() }?.let { zone to it }
        }
        val result = service.secureCatch(FishingResult(salvage.itemId, 1, "Salvage", zoneId = zone, cleanCatch = true))
        assertEquals(0, store.state.value.fishingCleanCatchProgress)
        assertNull(result.cleanCatchProgress)
        service.secureCatch(FishingResult("raw_glowfish", 1, "Caught", zoneId = "missing", cleanCatch = true))
        assertEquals(0, store.state.value.fishingCleanCatchProgress)
    }

    @Test fun seededRhythmsKeepEveryRodCatchableAndWarningsReadable() {
        for (seed in 0..49) for (rod in data.rods) for ((id, behavior) in data.fishBehaviors) {
            val fight = FishingFight(behavior, rod, random = Random(seed))
            var warningTicks = 0
            repeat(150) {
                val previous = fight.phase
                fight.tick(fight.phase !in setOf(FishingFightPhase.WARNING, FishingFightPhase.SURGE) && fight.tension < .65f)
                if (fight.phase == FishingFightPhase.WARNING) warningTicks++
                if (previous == FishingFightPhase.WARNING && fight.phase == FishingFightPhase.SURGE) {
                    assertTrue("$seed / $id warning too short", warningTicks * FishingFight.TICK_MS >= 840)
                    warningTicks = 0
                }
            }
            assertTrue("$seed / ${rod.id} / $id must be catchable", fight.successful && fight.elapsedMs <= 15_000)
            assertTrue("$seed / ${rod.id} / $id must reward attentive play", fight.perfect)
        }
    }

    @Test fun rareRhythmsVaryBetweenSeedsButReplayExactlyAndCommonRhythmsStayFixed() {
        fun trace(id: String, seed: Int): List<Pair<Long, FishingFightPhase>> {
            val fight = FishingFight(data.fishBehaviors.getValue(id), data.rods.first(), random = Random(seed))
            return List(100) {
                fight.tick(fight.phase !in setOf(FishingFightPhase.WARNING, FishingFightPhase.SURGE) && fight.tension < .65f)
                fight.elapsedMs to fight.phase
            }
        }
        assertEquals(trace("ether_teleport", 7), trace("ether_teleport", 7))
        assertNotEquals(trace("ether_teleport", 7), trace("ether_teleport", 8))
        assertEquals(trace("gentle_wobble", 7), trace("gentle_wobble", 8))
        assertEquals(trace("steady_pull", 7), trace("steady_pull", 8))
    }

    @Test fun everyAuthoredRodCanLandEveryBehaviorByReadingTheFish() {
        for (rod in data.rods) for ((id, behavior) in data.fishBehaviors) {
            val fight = FishingFight(behavior, rod)
            repeat(150) {
                val hold = fight.phase !in setOf(FishingFightPhase.WARNING, FishingFightPhase.SURGE) && fight.tension < 0.65f
                fight.tick(hold)
            }
            assertTrue("${rod.id} / $id must be catchable within 15 seconds", fight.successful && fight.elapsedMs <= 15_000)
            assertTrue("${rod.id} / $id must reward reading surges", fight.perfect)
            assertTrue("${rod.id} / $id should contain a fight", fight.elapsedMs >= 5_000)
        }
    }

    @Test fun strongestRodStillRequiresGivingSlack() {
        val fight = FishingFight(data.fishBehaviors.getValue("ether_teleport"), data.rods.last())
        repeat(300) { fight.tick(true) }
        assertTrue("Continuous holding must snap the line, even with the strongest rod", fight.failed)
        assertFalse(fight.successful)
    }

    @Test fun releasingDuringSurgeProtectsProgressAndRecoversTension() {
        val fight = FishingFight(data.fishBehaviors.getValue("ether_teleport"), data.rods.first())
        while (fight.phase != FishingFightPhase.SURGE && !fight.failed) {
            fight.tick(fight.phase != FishingFightPhase.WARNING && fight.tension < 0.65f)
        }
        val progress = fight.progress
        val tension = fight.tension
        fight.tick(false)
        assertTrue(progress - fight.progress < 0.002f)
        assertTrue(fight.tension <= tension)
    }

    @Test fun noInputEventuallyLosesTheFish() {
        val fight = FishingFight(data.fishBehaviors.getValue("gentle_wobble"), data.rods.first())
        repeat(500) { fight.tick(false) }
        assertTrue(fight.failed)
    }

    @Test fun rewardsAndRecordsArePerCatchAndDoNotRepeat() {
        fun clean(id: String) = service.secureCatch(FishingResult(id, 1, "Caught", zoneId = "sector9_stream", cleanCatch = true))
        val first = clean("raw_glowfish")
        assertEquals(1, inventory.snapshot()["shiny_lure"])
        service.secureCatch(first)
        clean("raw_glowfish")
        clean("resonance_carp")
        clean("chime_minnow")
        assertEquals(1, inventory.snapshot()["shiny_lure"])
        assertEquals(1, inventory.snapshot()["mystery_lure"])
        inventory.removeItem("raw_glowfish", 2)
        assertTrue(service.getJournal().first { it.zoneId == "sector9_stream" }.species.first { it.itemId == "raw_glowfish" }.clean)
        val saved = store.state.value
        store.restore(saved)
        assertEquals(3, service.getJournal().first { it.zoneId == "sector9_stream" }.species.count { it.caught })
    }

    @Test fun repeatedSpeciesAcrossWatersDoesNotCountAsThreeCleanSpecies() {
        for (zone in listOf("sector9_stream", "spire_runoff", "colony_pit_drain")) {
            service.secureCatch(FishingResult("raw_glowfish", 1, "Caught", zoneId = zone, cleanCatch = true))
        }
        assertFalse("ms_fishing_clean_collection" in store.state.value.completedMilestones)
    }

    @Test fun masterAnglerRequiresNativeFishInAllSixZones() {
        for ((id, catches) in data.zones) {
            catches.firstOrNull { !it.isNativeFish() }?.let {
                service.secureCatch(FishingResult(it.itemId, 1, "Salvage", zoneId = id, cleanCatch = true))
            }
        }
        assertFalse("ms_master_angler" in store.state.value.completedMilestones)
        data.zones.entries.forEachIndexed { index, (id, catches) ->
            service.secureCatch(FishingResult(catches.first { it.isNativeFish() }.itemId, 1, "Caught", zoneId = id))
            assertEquals(index == 5, "ms_master_angler" in store.state.value.completedMilestones)
        }
        assertEquals(1, inventory.snapshot()["six_water_lure"])
    }

    @Test fun invalidZoneCannotCreateJournalProgress() {
        service.secureCatch(FishingResult("raw_glowfish", 1, "Caught", zoneId = "missing", cleanCatch = true))
        assertTrue(service.getJournal().all { it.species.none { species -> species.caught } })
    }

    @Test fun fieldMedallionAndExpandedCatchLogHaveSeparateGoals() {
        val nativeCatches = data.zones.flatMap { (zone, catches) ->
            catches.filter { it.isNativeFish() }.map { it.itemId to zone }
        }.distinctBy { it.first }
        assertEquals(12, nativeCatches.size)
        val (original, added) = nativeCatches.partition { (id, _) -> id in anglerFieldMedallionSpecies }
        assertEquals(5, added.size)

        fun secure(catch: Pair<String, String>) =
            service.secureCatch(FishingResult(catch.first, 1, "Caught", zoneId = catch.second))

        // Carry over a save that is one species away from the original award.
        original.dropLast(1).forEach { (id, zone) ->
            store.setRoomState("fishing_journal:$zone", "caught:$id", true)
        }
        secure(original.last())
        assertEquals(1, inventory.snapshot()["angler_field_medallion"])
        assertFalse("ms_fishing_complete_catch_log" in store.state.value.completedMilestones)

        added.dropLast(1).forEach(::secure)
        assertTrue(secure(added.last()).rewards.any { it.startsWith("Catch Log complete") })
        assertTrue("ms_fishing_complete_catch_log" in store.state.value.completedMilestones)
        assertTrue(secure(added.last()).rewards.none { it.startsWith("Catch Log complete") })
        assertEquals(1, inventory.snapshot()["angler_field_medallion"])
    }

    @Test fun eachSignatureFishCanBeCookedAtItsRecipeStation() {
        val recipes = MoshiProvider.instance
            .adapter<List<CookingRecipe>>(Types.newParameterizedType(List::class.java, CookingRecipe::class.java))
            .fromJson(File(assets, "recipes_cooking.json").readText()).orEmpty()
        val crafting = CraftingService(object : CraftingRecipeSource {
            override fun loadCookingRecipes() = recipes
            override fun loadTinkeringRecipes() = emptyList<TinkeringRecipe>()
        }, inventory, store)
        val signatureFish = data.zones.values.flatten().filter { it.isNativeFish() }
            .map { it.itemId }.toSet() - anglerFieldMedallionSpecies
        assertTrue(signatureFish.all { crafting.usesFor(it, includeUndiscovered = false).isEmpty() })

        for (fish in signatureFish) {
            val recipe = recipes.single { fish in it.ingredients }
            crafting.recordCookingStationVisit(requireNotNull(recipe.discoveryRoom))
            recipe.ingredients.forEach { (ingredient, count) -> inventory.addItem(ingredient, count) }
            assertTrue(crafting.usesFor(fish, includeUndiscovered = false).any { it.contains(recipe.name) })
            assertTrue(crafting.cookMeal(recipe.id) is CraftingOutcome.Success)
            assertFalse(inventory.hasItem(fish))
            assertTrue(inventory.hasItem(recipe.result))
        }
    }

    @Test fun everyFishingGearHasACampaignSourceOrReachableCraft() {
        val gear = (data.rods.map { it.id } + data.lures.map { it.id }).toSet()
        val reachable = mutableSetOf<String>()
        fun collect(value: Any?) {
            when (value) {
                is String -> if (value in gear) reachable += value
                is Map<*, *> -> value.values.forEach(::collect)
                is List<*> -> value.forEach(::collect)
            }
        }
        for (file in listOf("events.json", "rooms.json", "shops.json")) {
            collect(MoshiProvider.instance.adapter(Any::class.java).fromJson(File(assets, file).readText()))
        }
        // Exclusive achievement gear is supplied by the runtime catch reward path.
        data.zones.forEach { (zoneId, catches) ->
            val native = catches.first { it.isNativeFish() }
            service.secureCatch(FishingResult(native.itemId, 1, "Caught", zoneId = zoneId))
        }
        reachable += service.getAvailableLures().map { it.id }
        val recipes = MoshiProvider.instance.adapter<List<TinkeringRecipe>>(Types.newParameterizedType(List::class.java, TinkeringRecipe::class.java))
            .fromJson(File(assets, "recipes_tinkering.json").readText())!!
        repeat(gear.size) {
            recipes.filter { it.result in gear && (it.ingredients.keys + it.tools).filter { id -> id in gear }.all { id -> id in reachable } }
                .forEach { reachable += it.result }
        }
        assertTrue("Unreachable campaign gear: ${gear - reachable}", reachable.containsAll(gear))
    }

    @Test fun everyZoneUsesAnExistingBackgroundAsset() {
        val worldAssets = listOf(File("world_assets/src/main/assets"), File("../world_assets/src/main/assets")).first { it.isDirectory }
        for (zoneId in data.zones.keys) {
            val zone = service.getFishingZone(zoneId)!!
            assertTrue("$zoneId background is missing", File(worldAssets, zone.backgroundImage!!).isFile)
        }
    }

    @Test fun firstHookPausesForBriefingAndCancelPreservesIt() = runTest(dispatcher) {
        val vm = FishingViewModel(service, "sector9_stream", Random(1))
        runCurrent()
        vm.startFishing()
        advanceTimeBy(3_600); runCurrent()
        assertEquals(FishingState.HOOKSET, vm.uiState.value.fishingState)
        vm.onHookButtonPressed()
        assertEquals(FishingState.READY, vm.uiState.value.fishingState)
        advanceTimeBy(20_000); runCurrent()
        assertEquals(FishingState.READY, vm.uiState.value.fishingState)
        vm.cancelFishing()
        assertFalse(service.hasReelBriefing())
        vm.startFishing(); advanceTimeBy(3_600); runCurrent(); vm.onHookButtonPressed(); vm.beginReeling()
        assertTrue(service.hasReelBriefing())
        vm.cancelFishing()
    }

    @Test fun backgroundPausesHookAndReelTimers() = runTest(dispatcher) {
        service.markReelBriefing()
        val vm = FishingViewModel(service, "sector9_stream", Random(1))
        runCurrent(); vm.startFishing(); advanceTimeBy(3_600); runCurrent()
        vm.setPaused(true)
        val remaining = vm.uiState.value.hookState!!.timeRemainingMs
        advanceTimeBy(5_000); runCurrent()
        assertEquals(remaining, vm.uiState.value.hookState!!.timeRemainingMs)
        vm.setPaused(false); vm.onHookButtonPressed(); vm.onReelPressed()
        advanceTimeBy(240); runCurrent(); vm.setPaused(true)
        val paused = vm.uiState.value.reelState
        advanceTimeBy(5_000); runCurrent()
        assertEquals(paused, vm.uiState.value.reelState)
        vm.cancelFishing()
    }

    @Test fun backgroundPausesWaitingWithoutStartingTheHookWindow() = runTest(dispatcher) {
        val vm = FishingViewModel(service, "sector9_stream", Random(1))
        runCurrent(); vm.startFishing(); vm.setPaused(true)
        val waiting = vm.uiState.value.waitingState
        advanceTimeBy(10_000); runCurrent()
        assertEquals(FishingState.WAITING, vm.uiState.value.fishingState)
        assertEquals(waiting, vm.uiState.value.waitingState)
        vm.cancelFishing()
    }

    @Test fun repeatedRealCastsRecordBeforeReturningToExploration() = runTest(dispatcher) {
        service.markReelBriefing()
        val vm = FishingViewModel(service, "sector9_stream", Random(1))
        runCurrent()
        repeat(3) {
            vm.startFishing(); advanceTimeBy(3_600); runCurrent(); vm.onHookButtonPressed()
            repeat(300) {
                val reel = vm.uiState.value.reelState
                if (reel != null && reel.phase !in setOf(FishingFightPhase.WARNING, FishingFightPhase.SURGE) && reel.tension < 0.65f)
                    vm.onReelPressed() else vm.onReelReleased()
                advanceTimeBy(FishingFight.TICK_MS); runCurrent()
            }
            assertEquals(FishingState.RESULT, vm.uiState.value.fishingState)
            assertTrue(vm.uiState.value.lastCatchResult!!.secured)
            assertTrue(vm.uiState.value.journal.first { it.zoneId == "sector9_stream" }.species.any { it.caught })
            vm.resetFishing()
        }
        assertEquals(4, inventory.snapshot()["raw_glowfish"])
        assertEquals(1, inventory.snapshot()["shiny_lure"])
    }

    @Test fun craftingSalvageLureRetainsTheStarterLure() {
        val recipes = MoshiProvider.instance.adapter<List<TinkeringRecipe>>(Types.newParameterizedType(List::class.java, TinkeringRecipe::class.java))
            .fromJson(File(assets, "recipes_tinkering.json").readText())!!
        val crafting = CraftingService(object : CraftingRecipeSource {
            override fun loadCookingRecipes() = emptyList<com.example.starborn.domain.model.CookingRecipe>()
            override fun loadTinkeringRecipes() = recipes
        }, inventory, store)
        inventory.addItem("scrap_metal", 2); inventory.addItem("wiring_bundle")
        crafting.craftTinkering("gear_salvage_lure")
        assertEquals(1, inventory.snapshot()["basic_lure"])
        assertEquals(1, inventory.snapshot()["salvage_lure"])
    }

    @Test fun cleanWaterAnglerUpgradesMasteryToEveryTwoCleanCatchesAndProtectsTackle() {
        for (rod in data.rods) {
            val item = items.getValue(rod.id)
            assertTrue("${rod.id} must be unsellable", item.unsellable)
            assertEquals("fishing_rod", item.type)
        }
        for (lure in data.lures) {
            val item = items.getValue(lure.id)
            assertTrue("${lure.id} must be unsellable", item.unsellable)
            assertEquals("fishing_lure", item.type)
        }
        val medallion = items.getValue("angler_field_medallion")
        assertTrue(medallion.unsellable)
        assertEquals("accessory", medallion.equipment?.slot)

        inventory.addItem("shiny_lure", 1)
        data.zones.forEach { (zoneId, catches) ->
            val native = catches.first { it.isNativeFish() }
            service.secureCatch(FishingResult(native.itemId, 1, "Caught", zoneId = zoneId, cleanCatch = true))
        }
        assertEquals(1, inventory.snapshot()["shiny_lure"])
        assertTrue("ms_fishing_clean_waters" in store.state.value.completedMilestones)

        val currentProgress = store.state.value.fishingCleanCatchProgress
        val neededForBonus = 2 - currentProgress
        var lastResult: FishingResult? = null
        repeat(neededForBonus) {
            lastResult = service.secureCatch(FishingResult("raw_glowfish", 1, "Caught", zoneId = "sector9_stream", cleanCatch = true))
        }
        assertEquals(2, lastResult!!.cleanCatchThreshold)
        assertEquals(1, lastResult!!.masteryBonusQuantity)
        assertEquals(0, store.state.value.fishingCleanCatchProgress)

        val stepOne = service.secureCatch(FishingResult("raw_glowfish", 1, "Caught", zoneId = "sector9_stream", cleanCatch = true))
        assertEquals(0, stepOne.masteryBonusQuantity)
        assertEquals(1, stepOne.cleanCatchProgress)
        val stepTwo = service.secureCatch(FishingResult("raw_glowfish", 1, "Caught", zoneId = "sector9_stream", cleanCatch = true))
        assertEquals(1, stepTwo.masteryBonusQuantity)
        assertEquals(2, stepTwo.quantity)
        assertEquals(0, stepTwo.cleanCatchProgress)
    }
}
