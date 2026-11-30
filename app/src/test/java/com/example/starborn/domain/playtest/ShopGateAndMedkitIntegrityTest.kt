package com.example.starborn.domain.playtest

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.data.assets.ShopAssetDataSource
import com.example.starborn.domain.model.Item
import com.example.starborn.feature.shop.ShopController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShopGateAndMedkitIntegrityTest {
    private val reader = AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance)

    @Test
    fun shopsHaveNoDuplicateMedkitsNoMarketFocusingLensAndHumanReadableGateLabels() {
        val shops = ShopAssetDataSource(reader)
            .loadShops()
            .associateBy { it.id }

        shops.forEach { (shopId, shop) ->
            assertFalse("$shopId should not sell deprecated medkit_i", "medkit_i" in shop.sells.items)
            shop.sells.gates.forEach { (itemId, gate) ->
                gate.milestones.forEach { ms ->
                    val label = ShopController.formatShopMilestoneLabel(ms)
                    assertNotNull("Shop $shopId item $itemId uses unmapped milestone $ms", label)
                    assertFalse("Gate label must not expose raw ms_ id: $label", label!!.contains("ms_", ignoreCase = true))
                }
            }
        }

        val general = shops.getValue("general_store")
        assertTrue("general_store should sell medkit", "medkit" in general.sells.items)
        assertFalse("general_store should not sell focusing_lens", "focusing_lens" in general.sells.items)
        assertTrue("general_store should not lock starter supplies", general.sells.gates.isEmpty())
    }

    @Test
    fun healingConsumableDescriptionsDoNotHardcodeDriftProneHpNumbers() {
        val items = reader.readList<Item>("items.json").associateBy { it.id }
        assertEquals("Medkit", items.getValue("medkit").name)
        assertEquals("Medkit+", items.getValue("medkit_plus").name)
        assertEquals(95, items.getValue("medkit").effect?.restoreHp)
        assertEquals(260, items.getValue("medkit_plus").effect?.restoreHp)
        assertEquals(55, items.getValue("ration_pack").effect?.restoreHp)

        val hpRegex = Regex("\\b\\d+\\s*HP\\b", RegexOption.IGNORE_CASE)
        items.values.forEach { item ->
            if (item.effect?.restoreHp != null) {
                assertFalse(
                    "Healing item ${item.id} should rely on live effect stats instead of hardcoded HP prose: ${item.description}",
                    hpRegex.containsMatchIn(item.description.orEmpty())
                )
            }
        }
    }
}
