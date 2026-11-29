package com.example.starborn.domain.inventory

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.data.assets.CraftingRecipeSource
import com.example.starborn.domain.crafting.CraftingService
import com.example.starborn.domain.model.*
import com.example.starborn.domain.session.GameSessionStore
import org.junit.Assert.*
import org.junit.Test

class ModEquipmentRulesTest {
    private val reader = AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance)
    private val items = reader.readList<Item>("items.json").associateBy { it.id }
    private val weapons = mapOf("nova_laser_blaster" to 1, "zeke_shock_fists" to 1, "orion_prism_focus" to 1)
    private val store = GameSessionStore().apply {
        setPlayer("nova"); setPartyMembers(listOf("nova", "zeke", "orion"))
        listOf("ms_w1_mq01_complete", "ms_w1_mq03_complete", "ms_w2_mq03_complete", "ms_w3_mq12_complete").forEach(::setMilestone)
        setInventory(weapons + ("power_lens_mk_i" to 2))
        setEquippedWeapon("nova", "nova_laser_blaster")
        setEquippedWeapon("zeke", "zeke_shock_fists")
        setEquippedWeapon("orion", "orion_prism_focus")
    }
    private val lens = items.getValue("power_lens_mk_i")

    @Test fun copiesEquipIndependentlyAndTransferRequiresAnExplicitSource() {
        val nova = ModLocation("nova", "weapon_mod1")
        val zeke = ModLocation("zeke", "weapon_mod1")
        val orion = ModLocation("orion", "weapon_mod1")
        assertEquals(ModEquipResult.Success, store.tryEquipMod(nova, lens))
        assertEquals(ModEquipResult.Success, store.tryEquipMod(zeke, lens))
        val before = store.state.value
        val request = store.tryEquipMod(orion, lens) as ModEquipResult.TransferRequired
        assertEquals(setOf(nova, zeke), request.sources.toSet())
        assertEquals(before, store.state.value)
        assertEquals(ModEquipResult.Success, store.tryEquipMod(orion, lens, zeke))
        assertEquals(lens.id, store.state.value.equippedItems[nova.key])
        assertEquals(lens.id, store.state.value.equippedItems[orion.key])
        assertFalse(store.state.value.equippedItems.containsKey(zeke.key))
        assertEquals(2, store.state.value.inventory[lens.id])
    }

    @Test fun sameCharacterMovesRatherThanStacksAndStaleTransfersDoNotMutate() {
        val source = ModLocation("nova", "weapon_mod1")
        val target = ModLocation("nova", "weapon_mod2")
        store.tryEquipMod(source, lens)
        assertTrue(store.tryEquipMod(target, lens) is ModEquipResult.TransferRequired)
        assertEquals(ModEquipResult.Success, store.tryEquipMod(target, lens, source))
        assertEquals(1, ModEquipmentRules.locations(store.state.value, lens.id).size)
        val before = store.state.value
        assertTrue(store.tryEquipMod(ModLocation("zeke", "weapon_mod1"), lens, source) is ModEquipResult.Rejected)
        assertEquals(before, store.state.value)
    }

    @Test fun invalidLockedAndParentlessDestinationsRejectWithoutMutation() {
        val before = store.state.value
        assertTrue(store.tryEquipMod(ModLocation("nova", "mod"), lens) is ModEquipResult.Rejected)
        assertTrue(store.tryEquipMod(ModLocation("nova", "armor_mod1"), lens) is ModEquipResult.Rejected)
        assertEquals(before, store.state.value)
        store.restore(before.copy(completedMilestones = emptySet()))
        assertTrue(store.tryEquipMod(ModLocation("nova", "weapon_mod1"), lens) is ModEquipResult.Rejected)
    }

    @Test fun restorePreservesQuantitiesAndPrefersExplicitBindingsOverLegacyClones() {
        val raw = store.state.value.copy(inventory = weapons + (lens.id to 1),
            equippedItems = mapOf("weapon_mod1" to lens.id, "nova:weapon_mod2" to lens.id))
        store.restore(raw)
        assertEquals(mapOf("nova:weapon_mod2" to lens.id), store.state.value.equippedItems)
        assertEquals(raw.inventory, store.state.value.inventory)
        assertNotNull(store.takeEquipmentRestoreNotice())
        store.restore(store.state.value)
        assertNull(store.takeEquipmentRestoreNotice())
    }

    @Test fun spareCopiesCanBeCraftedOrScrappedWithoutTouchingAssignedCopies() {
        val inventory = InventoryService(object : ItemCatalog {
            override fun load() {}
            override fun findItem(idOrAlias: String) = items[idOrAlias]
        }).apply { loadItems(); restore(weapons + (lens.id to 2)) }
        val crafting = CraftingService(object : CraftingRecipeSource {
            override fun loadCookingRecipes() = reader.readList<CookingRecipe>("recipes_cooking.json")
            override fun loadTinkeringRecipes() = reader.readList<TinkeringRecipe>("recipes_tinkering.json")
        }, inventory, store)
        store.tryEquipMod(ModLocation("nova", "weapon_mod1"), lens)
        assertEquals(1, crafting.availableForCraft(lens.id))
        assertTrue(crafting.salvageFor(lens.id).isNotEmpty())
        inventory.removeItem(lens.id, 1)
        store.setInventory(inventory.snapshot())
        assertEquals(0, crafting.availableForCraft(lens.id))
        assertTrue(crafting.salvageFor(lens.id).isEmpty())
        assertEquals(lens.id, store.state.value.equippedItems["nova:weapon_mod1"])
    }

    @Test fun weaponElementOverridesModsAndFirstWeaponModOverridesSecond() {
        assertEquals("burn", ModEquipmentRules.resolveAttackElement("burn", listOf("source", "shock")))
        assertEquals("source", ModEquipmentRules.resolveAttackElement(null, listOf("source", "shock")))
        assertEquals("shock", ModEquipmentRules.resolveAttackElement(null, listOf(null, "shock")))
        assertEquals("burn", items.getValue("thermite_core_mod").equipment?.attackElement)
    }

    @Test fun weaponStatusOnHitOverridesModsAndHigherChanceModWins() {
        assertEquals("freeze", ModEquipmentRules.resolveStatusOnHit("freeze", listOf("acid" to 35.0, "bleed" to 40.0)))
        assertEquals("bleed", ModEquipmentRules.resolveStatusOnHit(null, listOf("acid" to 25.0, "bleed" to 35.0)))
        assertEquals("weak", ModEquipmentRules.resolveStatusOnHit(null, listOf("weak" to 30.0, null to null)))
    }

    @Test fun armorModsRejectWeaponSlotsAndWeaponPayloadModsRejectArmorSlots() {
        val armorPlating = items.getValue("armor_plating_mk_i")
        val corrosiveRounds = items.getValue("mod_corrosive_rounds")
        store.restore(store.state.value.copy(
            inventory = weapons + mapOf(
                "nova_flux_liner" to 1,
                armorPlating.id to 1,
                corrosiveRounds.id to 1,
                lens.id to 2
            ),
            equippedArmors = mapOf("nova" to "nova_flux_liner")
        ))
        assertTrue(store.tryEquipMod(ModLocation("nova", "weapon_mod1"), armorPlating) is ModEquipResult.Rejected)
        assertTrue(store.tryEquipMod(ModLocation("nova", "armor_mod1"), corrosiveRounds) is ModEquipResult.Rejected)
        assertEquals(ModEquipResult.Success, store.tryEquipMod(ModLocation("nova", "armor_mod1"), armorPlating))
        assertEquals(ModEquipResult.Success, store.tryEquipMod(ModLocation("nova", "weapon_mod1"), corrosiveRounds))
        assertEquals(ModEquipResult.Success, store.tryEquipMod(ModLocation("nova", "armor_mod2"), lens))
    }
}
