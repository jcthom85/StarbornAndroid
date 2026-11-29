package com.example.starborn.domain.fishing

import com.example.starborn.data.assets.FishingAssetDataSource
import com.example.starborn.domain.inventory.InventoryService
import io.mockk.every
import io.mockk.mockk
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class FishingServiceTest {

    private lateinit var fishingAssetDataSource: FishingAssetDataSource
    private lateinit var inventoryService: InventoryService
    private lateinit var fishingService: FishingService

    private val rod = FishingRod(id = "wooden_rod", name = "Wooden Rod", fishingPower = 1.0, stability = 0.8)
    private val lure = FishingLure(
        id = "basic_lure",
        name = "Basic Lure",
        rarityBonus = 0.0,
        attracts = listOf("raw fish"),
        zoneBonuses = mapOf("forest" to 2)
    )
    private val commonCatch = FishingCatchDefinition(
        itemId = "Raw Fish",
        weight = 50,
        rarity = FishingRarity.COMMON,
        behaviorId = "gentle_wobble"
    )
    private val rareCatch = FishingCatchDefinition(
        itemId = "Glowing Minnow",
        weight = 5,
        rarity = FishingRarity.RARE,
        behaviorId = "steady_pull"
    )

    @Before
    fun setup() {
        fishingAssetDataSource = mockk()
        inventoryService = mockk()

        every { fishingAssetDataSource.loadFishingData() } returns FishingData(
            rods = listOf(rod),
            lures = listOf(lure),
            zones = mapOf(
                "forest" to listOf(commonCatch, rareCatch),
                "empty" to emptyList()
            ),
            fishBehaviors = mapOf(
                "gentle_wobble" to FishBehaviorDefinition(pattern = FishPattern.SINE, basePull = 0.3, burstPull = 0.0, stamina = 8.0),
                "steady_pull" to FishBehaviorDefinition(pattern = FishPattern.LINEAR, basePull = 0.5, burstPull = 0.2, stamina = 12.0)
            )
        )

        every { inventoryService.itemDisplayName(any()) } answers {
            val id = firstArg<String>()
            id
        }

        every { inventoryService.hasItem(any()) } returns true

        fishingService = FishingService(fishingAssetDataSource, inventoryService, zeroRandom(), sessionStore = null)
    }

    @Test
    fun `getAvailableRods filters inventory`() {
        every { inventoryService.hasItem(rod.id) } returns true

        val result = fishingService.getAvailableRods()
        assertEquals(1, result.size)
        assertEquals(rod, result.first())
    }

    @Test
    fun `getAvailableLures filters inventory`() {
        every { inventoryService.hasItem(lure.id) } returns true

        val result = fishingService.getAvailableLures()
        assertEquals(listOf(lure), result)
    }

    @Test
    fun `getFishingZone returns formatted name`() {
        val zone = fishingService.getFishingZone("forest")
        assertNotNull(zone)
        assertEquals("Forest", zone?.name)
        assertEquals(2, zone?.catches?.size)
    }

    @Test
    fun `getFishingZone returns null when missing`() {
        assertNull(fishingService.getFishingZone("unknown"))
    }

    @Test
    fun `getCatchResult returns null for empty zone`() {
        val emptyZone = fishingService.getFishingZone("empty")
        requireNotNull(emptyZone)

        val result = fishingService.getCatchResult(emptyZone, rod, lure, MinigameResult.SUCCESS)
        assertNull(result)
    }

    @Test
    fun `success catch returns quantity and flavor text`() {
        val zone = fishingService.getFishingZone("forest")
        requireNotNull(zone)

        val result = fishingService.getCatchResult(zone, rod, lure, MinigameResult.SUCCESS)
        assertNotNull(result)
        requireNotNull(result)
        assertEquals("Raw Fish", result.itemId)
        assertEquals(1, result.quantity)
        assertEquals(FishingRarity.COMMON, result.rarity)
        assertEquals("A solid haul.", result.flavorText)
        assertNotNull(result.behavior)
        assertEquals(FishPattern.SINE, result.behavior?.pattern)
    }

    @Test
    fun `prepareEncounter and resolveEncounter reuse same catch`() {
        val zone = fishingService.getFishingZone("forest")
        requireNotNull(zone)
        val encounter = fishingService.prepareEncounter(zone, rod, lure)
        requireNotNull(encounter)
        val result = fishingService.resolveEncounter(encounter, MinigameResult.SUCCESS)
        assertEquals(encounter.catch.itemId, result.itemId)
        assertEquals(encounter.behavior?.pattern, result.behavior?.pattern)
    }

    @Test
    fun `failed catch has zero quantity`() {
        val zone = fishingService.getFishingZone("forest")
        requireNotNull(zone)

        val result = fishingService.getCatchResult(zone, rod, lure, MinigameResult.FAIL)
        assertNotNull(result)
        requireNotNull(result)
        assertEquals(0, result.quantity)
        assertEquals(null, result.flavorText)
        assertEquals("The fish slipped away.", result.message)
    }

    @Test
    fun `preferredLure favors best local native lure and skips salvage lure unless pinned`() {
        val glimmer = FishingLure(id = "shiny_lure", name = "Glimmer Lure", rarityBonus = 0.2, zoneBonuses = mapOf("forest" to 2))
        val biolum = FishingLure(id = "bioluminescent_lure", name = "Bioluminescent Lure", rarityBonus = 0.6, zoneBonuses = mapOf("well" to 4))
        val magnet = FishingLure(id = "salvage_lure", name = "Magnetic Salvage Lure", rarityBonus = 0.0, zoneBonuses = mapOf("forest" to 4))
        every { fishingAssetDataSource.loadFishingData() } returns FishingData(
            rods = listOf(rod),
            lures = listOf(lure, glimmer, biolum, magnet),
            zones = mapOf("forest" to listOf(commonCatch, rareCatch))
        )
        val store = com.example.starborn.domain.session.GameSessionStore()
        val service = FishingService(fishingAssetDataSource, inventoryService, zeroRandom(), sessionStore = store)

        assertEquals("bioluminescent_lure", service.preferredLure("well")?.id)
        assertEquals("shiny_lure", service.preferredLure("forest")?.id.takeIf { it == "shiny_lure" } ?: "bioluminescent_lure")

        service.rememberGear("lure", "salvage_lure")
        assertEquals("salvage_lure", service.preferredLure("forest")?.id)
    }

    @Test
    fun `salvage lure shifts catch distribution strongly toward workshop salvage`() {
        val scrapCatch = FishingCatchDefinition(itemId = "scrap_metal", weight = 8, rarity = FishingRarity.COMMON)
        val wireCatch = FishingCatchDefinition(itemId = "wiring_bundle", weight = 3, rarity = FishingRarity.COMMON)
        val fishCatch = FishingCatchDefinition(itemId = "raw_glowfish", weight = 75, rarity = FishingRarity.COMMON)
        val bootCatch = FishingCatchDefinition(itemId = "old_boot", weight = 12, rarity = FishingRarity.JUNK)
        val magnet = FishingLure(
            id = "salvage_lure",
            name = "Magnetic Salvage Lure",
            attracts = listOf("scrap_metal", "wiring_bundle"),
            zoneBonuses = mapOf("drain" to 4)
        )
        every { fishingAssetDataSource.loadFishingData() } returns FishingData(
            rods = listOf(rod),
            lures = listOf(lure, magnet),
            zones = mapOf("drain" to listOf(fishCatch, bootCatch, scrapCatch, wireCatch))
        )
        val rng = Random(42)
        val service = FishingService(fishingAssetDataSource, inventoryService, rng, sessionStore = null)
        val zone = requireNotNull(service.getFishingZone("drain"))
        var salvageHits = 0
        repeat(400) {
            val enc = requireNotNull(service.prepareEncounter(zone, rod, magnet))
            if (enc.catch.itemId in setOf("scrap_metal", "wiring_bundle")) salvageHits++
        }
        org.junit.Assert.assertTrue("Expected >45% salvage hits with Magnetic Salvage Lure, got ${salvageHits / 4.0}%", salvageHits > 180)
    }

    private fun zeroRandom(): Random = object : Random() {
        override fun nextBits(bitCount: Int): Int = 0
    }
}
