package com.example.starborn.domain.crafting

import com.example.starborn.data.assets.FishingAssetDataSource
import com.example.starborn.data.assets.WorldAssetDataSource
import com.example.starborn.domain.fishing.fishingJournalKey
import com.example.starborn.domain.fishing.fishingZoneName
import com.example.starborn.domain.inventory.ItemCatalog
import com.example.starborn.domain.session.AstraTravel
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.domain.shop.ShopCatalog
import com.example.starborn.domain.shop.shopStockGate

data class IngredientSource(val name: String, val worldId: String, val kind: Kind, val offWorldTitle: String? = null) {
    enum class Kind { FISHING, SHOP }
}

class IngredientSourceLookup(
    worlds: WorldAssetDataSource,
    fishing: FishingAssetDataSource,
    private val shops: ShopCatalog,
    private val items: ItemCatalog
) {
    private data class Location(val id: String, val roomId: String, val worldId: String)

    private val locations by lazy {
        val hubWorlds = worlds.loadHubs().associate { it.id to it.worldId }
        val roomWorlds = worlds.loadHubNodes().flatMap { node ->
            val world = hubWorlds[node.hubId] ?: return@flatMap emptyList()
            (node.rooms + node.entryRoom).map { it to world }
        }.toMap()
        worlds.loadRooms().flatMap { room ->
            val world = roomWorlds[room.id] ?: return@flatMap emptyList()
            room.actions.mapNotNull { action ->
                val type = action["type"]
                val id = when (type) {
                    "fishing" -> action["zone_id"]
                    "shop" -> action["shop_id"]
                    else -> null
                } as? String ?: return@mapNotNull null
                type to Location(id, room.id, world)
            }
        }
    }
    private val waters by lazy { locations.filter { it.first == "fishing" }.map { it.second }.distinctBy { it.id } }
    private val stores by lazy { locations.filter { it.first == "shop" }.map { it.second } }
    private val catches by lazy { fishing.loadFishingData().zones }
    private val worldTitles by lazy { worlds.loadWorlds().associate { it.id to it.title } }

    fun knownSources(itemId: String, state: GameSessionState): List<IngredientSource> {
        val item = items.findItem(itemId) ?: return emptyList()
        fun source(name: String, worldId: String, kind: IngredientSource.Kind): IngredientSource =
            IngredientSource(name, worldId, kind, worldTitles[worldId].takeIf { worldId != state.worldId })
        val reachable = buildSet {
            state.worldId?.let(::add)
            if (state.worldId == AstraTravel.WORLD_ID || AstraTravel.BOARDING_MILESTONE in state.completedMilestones) {
                add(AstraTravel.WORLD_ID)
                AstraTravel.availableDestinations(state).forEach { add(it.worldId) }
            }
        }
        val sources = buildList {
            for (water in waters) {
                if (water.worldId !in reachable ||
                    state.roomStates[fishingJournalKey(water.id)]?.get("caught:${item.id}") != true ||
                    catches[water.id].orEmpty().none { it.itemId == item.id && it.weight > 0 }) continue
                add(source(fishingZoneName(water.id), water.worldId, IngredientSource.Kind.FISHING))
            }
            for (store in stores) {
                if (store.worldId !in reachable ||
                    state.roomStates[store.roomId]?.get(ingredientShopVisitKey(store.id)) != true) continue
                val shop = shops.shopById(store.id) ?: continue
                if (shop.sells.items.none { items.findItem(it)?.id == item.id } ||
                    shopStockGate(shop, item, items)?.milestones.orEmpty().any { it !in state.completedMilestones }) continue
                add(source(shop.name, store.worldId, IngredientSource.Kind.SHOP))
            }
        }
        return sources.sortedWith(compareBy({ it.worldId != state.worldId }, { it.name }))
            .distinctBy { it.worldId to it.name }
    }
}

internal fun ingredientShopVisitKey(shopId: String) = "ingredient_shop:$shopId"
