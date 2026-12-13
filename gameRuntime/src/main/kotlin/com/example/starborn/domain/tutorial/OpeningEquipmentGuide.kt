package com.example.starborn.domain.tutorial

import com.example.starborn.domain.inventory.GearRules
import com.example.starborn.domain.model.Item
import com.example.starborn.domain.session.GameSessionState
import java.util.Locale

/**
 * Nova starts equipped with her Mining Pistol and Flux Liner.
 * The equipment tutorial waits until the first time the player acquires a new piece of
 * equippable gear (Weapon, Armor, Accessory, or Mod), then introduces all four gear types once.
 */
object OpeningEquipmentGuide {
    const val MANUAL_KIT = "ms_w1_manual_starter_equipment"
    const val OFFER = "opening_gear_offer"
    const val TUTORIAL = "gear_equip_basics"

    private val STARTER_GEAR_IDS = setOf("mining_pistol", "nova_flux_liner")
    private val EQUIP_GEAR_SLOTS = setOf("weapon", "armor", "accessory", "mod")

    fun shouldAutoEquip(state: GameSessionState, owner: String, itemId: String): Boolean = true

    fun hasKit(state: GameSessionState): Boolean =
        "ms_w1_mq01_jed_talked" in state.completedMilestones &&
            state.inventory.getOrDefault("mining_pistol", 0) > 0 &&
            state.inventory.getOrDefault("nova_flux_liner", 0) > 0

    fun isEquipped(state: GameSessionState): Boolean =
        !state.equippedWeapons["nova"].isNullOrBlank() && !state.equippedArmors["nova"].isNullOrBlank()

    fun isEquippableGear(item: Item?): Boolean {
        if (item == null) return false
        val id = item.id.trim().lowercase(Locale.ROOT)
        if (id in STARTER_GEAR_IDS) return false
        val slot = item.equipment?.slot?.trim()?.lowercase(Locale.ROOT)
        if (slot in EQUIP_GEAR_SLOTS) return true
        val type = item.type.trim().lowercase(Locale.ROOT)
        return type in EQUIP_GEAR_SLOTS ||
            type.startsWith("armor_") ||
            GearRules.isWeaponType(type)
    }

    fun firstUnequippedGearId(state: GameSessionState, lookup: (String) -> Item?): String? {
        val equipped = (
            state.equippedWeapons.values +
                state.equippedArmors.values +
                state.equippedItems.values
            ).map { it.trim().lowercase(Locale.ROOT) }.toSet()
        return state.inventory.entries.firstOrNull { (id, qty) ->
            qty > 0 &&
                id.trim().lowercase(Locale.ROOT) !in equipped &&
                isEquippableGear(lookup(id))
        }?.key
    }

    fun needsGuidance(state: GameSessionState): Boolean =
        hasKit(state) && TUTORIAL !in state.tutorialCompleted && !isEquipped(state)

    fun firstGearMessage(itemName: String, destination: String): String =
        "You found $itemName! Open $destination to equip new gear.\n\n" +
            "• Weapon — sets attack power and damage range\n" +
            "• Armor — boosts defense and max HP\n" +
            "• Accessory — grants passive combat perks and stat bonuses\n" +
            "• Mod — slots extra upgrades onto equipped gear"

    fun instruction(state: GameSessionState): String = instruction(!state.equippedWeapons["nova"].isNullOrBlank())

    fun instruction(hasWeapon: Boolean): String = if (!hasWeapon)
        "Select Weapon, Armor, Accessory, or Mod slots under Equipment to update Nova’s loadout."
    else "Select Armor, Accessory, or Mod slots under Equipment to update Nova’s loadout."
}
