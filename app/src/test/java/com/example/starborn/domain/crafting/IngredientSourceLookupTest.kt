package com.example.starborn.domain.crafting

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.data.assets.FishingAssetDataSource
import com.example.starborn.data.assets.ShopAssetDataSource
import com.example.starborn.data.assets.WorldAssetDataSource
import com.example.starborn.data.repository.ShopRepository
import com.example.starborn.domain.fishing.FishingResult
import com.example.starborn.domain.fishing.FishingService
import com.example.starborn.domain.inventory.InventoryService
import com.example.starborn.domain.inventory.ItemCatalog
import com.example.starborn.domain.model.Item
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.domain.session.GameSessionStore
import com.example.starborn.feature.shop.ShopController
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class IngredientSourceLookupTest {
    private val reader = AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance)
    private val fishing = FishingAssetDataSource(reader)
    private val shops = ShopRepository(ShopAssetDataSource(reader)).apply { load() }
    private val items = object : ItemCatalog {
        private val byId = reader.readList<Item>("items.json").associateBy { it.id }
        override fun load() = Unit
        override fun findItem(idOrAlias: String) = byId[idOrAlias]
    }
    private val inventory = InventoryService(items).apply { loadItems() }
    private val lookup = IngredientSourceLookup(WorldAssetDataSource(reader), fishing, shops, items)

    @Test fun showsOnlyRecordedReachableWatersAndRanksCurrentWorldFirst() {
        val store = GameSessionStore().apply { restore(GameSessionState(
            worldId = "world_2",
            completedQuests = setOf("w1_mq05"),
            roomStates = mapOf(
                "fishing_journal:sector9_stream" to mapOf("caught:raw_glowfish" to true),
                "fishing_journal:colony_pit_drain" to mapOf("caught:raw_glowfish" to true, "caught:canopy_fanfin" to true),
                "fishing_journal:foundry_cooling_runoff" to mapOf("caught:raw_glowfish" to true)
            )
        )) }
        assertEquals(listOf("Canopy Tide Pools"),
            lookup.knownSources("raw_glowfish", store.state.value).map { it.name })
        assertTrue(lookup.knownSources("canopy_fanfin", store.state.value).isEmpty())
        val afterBoarding = store.state.value.copy(completedMilestones = setOf("ms_w2_mq05_complete"))
        assertEquals(listOf("Canopy Tide Pools", "Colony Drain Pool"),
            lookup.knownSources("raw_glowfish", afterBoarding).map { it.name })
        assertEquals(listOf(null, "The Mines"), lookup.knownSources("raw_glowfish", afterBoarding).map { it.offWorldTitle })
        val inSpire = afterBoarding.copy(
            worldId = "world_3",
            roomStates = afterBoarding.roomStates + ("fishing_journal:spire_runoff" to mapOf("caught:raw_glowfish" to true))
        )
        assertEquals(listOf("Neon Runoff Pool", "Canopy Tide Pools", "Colony Drain Pool"),
            lookup.knownSources("raw_glowfish", inSpire).map { it.name })
    }

    @Test fun securesSalvageAsASourceWithoutAddingAFishToTheJournal() {
        val store = GameSessionStore().apply { restore(GameSessionState(worldId = "world_2")) }
        val service = FishingService(fishing, inventory, sessionStore = store)
        val caught = FishingResult("wiring_bundle", 1, "Recovered", zoneId = "sector9_stream")
        service.secureCatch(caught.copy(quantity = 0))
        assertTrue(lookup.knownSources("wiring_bundle", store.state.value).isEmpty())
        service.secureCatch(caught)
        assertEquals(listOf("Canopy Tide Pools"), lookup.knownSources("wiring_bundle", store.state.value).map { it.name })
        assertTrue(service.getJournal().flatMap { it.species }.none { it.caught })
    }

    @Test fun merchantHintsRequireAnOpenedStorefrontAndUnlockedFixedStock() = runTest {
        val store = GameSessionStore().apply { restore(GameSessionState(
            worldId = "world_5", roomId = "orbital_customs_lounge"
        )) }
        assertTrue(lookup.knownSources("composite_plate", store.state.value).isEmpty())
        ShopController("orbital_dispensary", shops, items, inventory, store, this).use { shop ->
            assertTrue(shop.uiState.value.itemsForSale.any { it.id == "composite_plate" && !it.locked })
            assertEquals(listOf("Zenith Automated Commissary"),
                lookup.knownSources("composite_plate", store.state.value).map { it.name })
            val elsewhere = store.state.value.copy(worldId = "world_2",
                completedQuests = setOf("w4_mq20"), completedMilestones = setOf("ms_w2_mq05_complete"))
            assertEquals("The Void", lookup.knownSources("composite_plate", elsewhere).single().offWorldTitle)
            assertTrue(lookup.knownSources("orion_lifeline_focus", store.state.value).isEmpty())
            store.setMilestone("ms_w5_mq21_complete")
            assertEquals(listOf("Zenith Automated Commissary"),
                lookup.knownSources("orion_lifeline_focus", store.state.value).map { it.name })
        }
    }
}
