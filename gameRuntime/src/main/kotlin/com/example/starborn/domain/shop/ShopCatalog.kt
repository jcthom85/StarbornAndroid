package com.example.starborn.domain.shop

import com.example.starborn.domain.model.ShopDefinition
import com.example.starborn.domain.inventory.ItemCatalog
import com.example.starborn.domain.model.Item
import com.example.starborn.domain.model.ShopGate

/**
 * Minimal abstraction for accessing shop definitions. Keeping the contract small
 * lets view models operate on fake catalogs during tests without the Android
 * asset stack.
 */
interface ShopCatalog {
    fun shopById(id: String?): ShopDefinition?
    fun allShops(): Collection<ShopDefinition>
}

internal fun shopStockGate(shop: ShopDefinition, item: Item, catalog: ItemCatalog): ShopGate? =
    shop.sells.gates[item.id] ?: shop.sells.gates[item.name]
    ?: shop.sells.gates.entries.firstOrNull { catalog.findItem(it.key)?.id == item.id }?.value

