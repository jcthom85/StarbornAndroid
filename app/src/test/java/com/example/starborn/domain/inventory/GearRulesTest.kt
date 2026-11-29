package com.example.starborn.domain.inventory

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.domain.model.Item
import org.junit.Assert.*
import org.junit.Test

class GearRulesTest {
    private val items = AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance)
        .readList<Item>("items.json").associateBy { it.id }

    @Test fun `generic earned armor fits all party members but not other slots`() {
        val armor = items.getValue("heat_liner")
        for (owner in listOf("nova", "zeke", "orion", "gh0st")) {
            assertTrue(GearRules.matchesSlot(armor.equipment, "armor", owner, armor.type))
            assertFalse(GearRules.matchesSlot(armor.equipment, "weapon", owner, armor.type))
            assertFalse(GearRules.matchesSlot(armor.equipment, "accessory", owner, armor.type))
        }
    }

    @Test fun `character armor remains restricted to its owner`() {
        val armor = items.getValue("nova_flux_liner")
        assertTrue(GearRules.matchesSlot(armor.equipment, "armor", "nova", armor.type))
        assertFalse(GearRules.matchesSlot(armor.equipment, "armor", "orion", armor.type))
        val novaCraftArmor = items.getValue("nova_arc_rig")
        assertTrue(GearRules.matchesSlot(novaCraftArmor.equipment, "armor", "nova", novaCraftArmor.type))
        assertFalse(GearRules.matchesSlot(novaCraftArmor.equipment, "armor", "zeke", novaCraftArmor.type))
        val ghostCraftArmor = items.getValue("gh0st_wraith_shroud")
        assertTrue(GearRules.matchesSlot(ghostCraftArmor.equipment, "armor", "gh0st", ghostCraftArmor.type))
        assertFalse(GearRules.matchesSlot(ghostCraftArmor.equipment, "armor", "nova", ghostCraftArmor.type))
        val boots = items.getValue("grav_boots")
        assertFalse(GearRules.matchesSlot(boots.equipment, "armor", "orion", boots.type))
    }

    @Test fun `mod slots unlock progressively across worlds one through three`() {
        assertFalse(GearRules.isModSlotUnlocked("weapon_mod1", emptySet()))
        assertTrue(GearRules.isModSlotUnlocked("weapon_mod1", setOf("ms_w1_mq01_complete")))
        assertFalse(GearRules.isModSlotUnlocked("armor_mod1", setOf("ms_w1_mq01_complete")))
        assertTrue(GearRules.isModSlotUnlocked("armor_mod1", setOf("ms_w1_mq03_complete")))
        assertFalse(GearRules.isModSlotUnlocked("weapon_mod2", setOf("ms_w1_mq03_complete")))
        assertTrue(GearRules.isModSlotUnlocked("weapon_mod2", setOf("ms_w2_mq03_complete")))
        assertFalse(GearRules.isModSlotUnlocked("armor_mod2", setOf("ms_w2_mq03_complete")))
        assertTrue(GearRules.isModSlotUnlocked("armor_mod2", setOf("ms_w3_mq12_complete")))
    }

    @Test fun `angler field medallion equips as crew accessory for all party members`() {
        val medallion = items.getValue("angler_field_medallion")
        for (owner in listOf("nova", "zeke", "orion", "gh0st")) {
            assertTrue(GearRules.matchesSlot(medallion.equipment, "accessory", owner, medallion.type))
            assertFalse(GearRules.matchesSlot(medallion.equipment, "armor", owner, medallion.type))
        }
    }
}
