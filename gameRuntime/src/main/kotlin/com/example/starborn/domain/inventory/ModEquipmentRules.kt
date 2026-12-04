package com.example.starborn.domain.inventory

import com.example.starborn.domain.combat.CombatElements
import com.example.starborn.domain.combat.PartyCombatStats
import com.example.starborn.domain.crafting.MealRules
import com.example.starborn.domain.model.Equipment
import com.example.starborn.domain.model.Item
import com.example.starborn.domain.session.GameSessionState

data class ModLocation(val characterId: String, val slotId: String) {
    val key get() = "${characterId.lowercase()}:${slotId.lowercase()}"
    val label: String
        get() {
            val owner = if (characterId.equals("gh0st", true)) "GH0ST" else characterId.replaceFirstChar { it.uppercase() }
            val slot = slotId.replace("_mod", " mod ").replaceFirstChar { it.uppercase() }
            return "$owner · $slot"
        }
}
data class ModTransferRequest(val target: ModLocation, val itemId: String, val sources: List<ModLocation>)

sealed interface ModEquipResult {
    data object Success : ModEquipResult
    data class Rejected(val message: String) : ModEquipResult
    data class TransferRequired(val sources: List<ModLocation>) : ModEquipResult
}

private fun percentNumber(value: Double): String =
    java.math.BigDecimal.valueOf(value).setScale(2, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

data class ModRateChange(val before: Double, val after: Double) {
    val delta get() = after - before
    fun label(name: String) = "$name ${percentNumber(before)}% → ${percentNumber(after)}%"
}

data class ModSlotComparison(
    val target: ModLocation,
    val equippedItemId: String?,
    val equippedItemName: String?,
    val statDeltas: Map<String, Int>,
    val blockedReason: String?,
    val movingFrom: ModLocation? = null,
    val rateDeltas: Map<String, ModRateChange> = emptyMap(),
    val effectLines: List<String> = emptyList(),
    val overrideNote: String? = null,
    val accuracyCapped: Boolean = false
) {
    val statChanges: List<Pair<String, Boolean>>
        get() = statDeltas.map { (stat, delta) ->
            val label = when (stat) {
                "flat_defense" -> "Flat Defense ${if (delta > 0) "+" else ""}$delta"
                "max_hp" -> "Max HP ${if (delta > 0) "+" else ""}$delta"
                else -> MealRules.bonusLabel(stat, delta)
            }
            label to (delta > 0)
        } + rateDeltas.map { (name, rate) -> rate.label(name) to (rate.delta > 0) }
}

data class WeaponEffectSource(val itemId: String, val name: String, val slot: String?)

data class WeaponElementEffect(val id: String, val source: WeaponEffectSource)

data class WeaponStatusEffect(val id: String, val chance: Double, val source: WeaponEffectSource)

data class WeaponEffects(
    val element: WeaponElementEffect? = null,
    val status: WeaponStatusEffect? = null
) {
    fun elementLabel(): String {
        val kind = CombatElements.label(CombatElements.normalize(element?.id) ?: CombatElements.PHYSICAL)
        return element?.let { "$kind · ${it.source.name}" } ?: kind
    }

    fun statusLabel(statusName: (String) -> String): String =
        status?.let { "${statusName(it.id)} ${percentNumber(it.chance)}% · ${it.source.name}" } ?: "None"
}

object ModEquipmentRules {
    val slots = listOf("weapon_mod1", "weapon_mod2", "armor_mod1", "armor_mod2")
    private val explicitWeaponOnlyModIds = setOf(
        "ergonomic_grip",
        "cryo_bypass",
        "catalytic_trigger",
        "thermite_core_mod",
        "magma_induction_core_mod"
    )
    private val explicitArmorOnlyModIds = setOf(
        "relic_mod_thermal_aegis",
        "relic_mod_graviton_matrix",
        "adaptive_padding",
        "astral_weave_mod"
    )

    fun isWeaponOnlyMod(itemId: String, equipment: Equipment?): Boolean {
        val id = itemId.trim().lowercase()
        if (id in explicitWeaponOnlyModIds) return true
        val eq = equipment ?: return false
        return !eq.attackElement.isNullOrBlank() || !eq.statusOnHit.isNullOrBlank()
    }

    fun isArmorOnlyMod(itemId: String, equipment: Equipment?): Boolean {
        val id = itemId.trim().lowercase()
        if (id in explicitArmorOnlyModIds) return true
        val eq = equipment ?: return false
        return (eq.statMods?.get("defense") ?: 0) > 0
    }

    fun isWeaponOnlyMod(item: Item): Boolean = isWeaponOnlyMod(item.id, item.equipment)

    fun isArmorOnlyMod(item: Item): Boolean = isArmorOnlyMod(item.id, item.equipment)

    fun slotCompatibilityError(slotId: String, itemId: String, equipment: Equipment?): String? {
        val slot = slotId.trim().lowercase()
        return when {
            slot.startsWith("weapon_") && isArmorOnlyMod(itemId, equipment) ->
                "Armor plating and defensive mods can only be installed in armor mod slots."
            slot.startsWith("armor_") && isWeaponOnlyMod(itemId, equipment) ->
                "Weapon payload and strike mods can only be installed in weapon mod slots."
            else -> null
        }
    }

    fun slotCompatibilityError(slotId: String, item: Item): String? =
        slotCompatibilityError(slotId, item.id, item.equipment)

    fun locations(state: GameSessionState, itemId: String): List<ModLocation> = state.equippedItems.mapNotNull { (key, value) ->
        val slot = key.substringAfter(':')
        if (':' in key && slot in slots && value.equals(itemId, true)) ModLocation(key.substringBefore(':'), slot) else null
    }

    fun blockedReason(state: GameSessionState, target: ModLocation, item: Item? = null): String? {
        val owner = target.characterId.lowercase()
        val slot = target.slotId.lowercase()
        val party = state.partyMembers.ifEmpty { listOfNotNull(state.playerId) }
        return when {
            slot !in slots -> "Choose a weapon or armor modification slot."
            owner !in party.map { it.lowercase() } || owner == "ollie" -> "That character cannot equip this mod."
            !GearRules.isModSlotUnlocked(slot, state.completedMilestones) -> GearRules.modSlotUnlockHint(slot)
            slot.startsWith("weapon_") && state.equippedWeapons[owner].isNullOrBlank() -> "Equip a weapon first."
            slot.startsWith("armor_") && state.equippedArmors[owner].isNullOrBlank() -> "Equip armor first."
            item != null -> slotCompatibilityError(slot, item)
            else -> null
        }
    }

    fun equip(state: GameSessionState, target: ModLocation, item: Item?, source: ModLocation?): Pair<GameSessionState, ModEquipResult> {
        if (target.slotId.lowercase() !in slots) return state to ModEquipResult.Rejected("Invalid mod slot.")
        if (item == null) return state.copy(equippedItems = state.equippedItems - target.key) to ModEquipResult.Success
        blockedReason(state, target)?.let { return state to ModEquipResult.Rejected(it) }
        if (item.equipment?.slot?.equals("mod", true) != true && !item.type.equals("mod", true))
            return state to ModEquipResult.Rejected("This item is not a mod.")
        slotCompatibilityError(target.slotId, item)?.let { return state to ModEquipResult.Rejected(it) }
        val owned = state.inventory[item.id] ?: 0
        if (owned <= 0) return state to ModEquipResult.Rejected("You don't own this mod.")
        val assigned = locations(state, item.id)
        if (assigned.size > owned) return state to ModEquipResult.Rejected("Equipped copies exceed ownership. Unequip a copy first.")
        if (state.equippedItems[target.key] == item.id) return state to ModEquipResult.Success
        val sameOwner = assigned.filter { it.characterId.equals(target.characterId, true) }
        if (source == null && sameOwner.isNotEmpty()) return state to ModEquipResult.TransferRequired(sameOwner)
        if (source == null && assigned.size >= owned) return state to ModEquipResult.TransferRequired(assigned)
        if (source != null && assigned.none { it.key == source.key })
            return state to ModEquipResult.Rejected("That copy is no longer equipped there.")
        if (source != null && sameOwner.any { it.key != source.key })
            return state to ModEquipResult.Rejected("A character can use only one copy of each mod type.")
        val updated = state.equippedItems.toMutableMap()
        source?.let { updated.remove(it.key) }
        updated[target.key] = item.id
        return state.copy(equippedItems = updated) to ModEquipResult.Success
    }

    val weaponSlots = slots.take(2)

    fun equippedWeapon(owner: String, weapons: Map<String, String>, catalog: (String) -> Item?): Item? {
        val ownerId = owner.trim().lowercase()
        val weapon = weapons[ownerId]?.trim()?.takeIf(String::isNotBlank)?.let(catalog) ?: return null
        val equipment = weapon.equipment ?: return null
        if (!equipment.slot.equals("weapon", ignoreCase = true)) return null
        val weaponType = equipment.weaponType?.trim()?.lowercase() ?: weapon.type.trim().lowercase()
        return weapon.takeIf { GearRules.allowedWeaponTypeFor(ownerId)?.let { it == weaponType } ?: true }
    }

    private fun normalizedEffect(effect: String?): String? =
        effect?.trim()?.lowercase()?.takeIf(String::isNotBlank)

    private fun elementSource(elements: List<String?>): Int =
        elements.indexOfFirst { normalizedEffect(it) != null }

    private fun statusSource(statuses: List<Pair<String?, Double?>>): Int {
        if (normalizedEffect(statuses.firstOrNull()?.first) != null) return 0
        return statuses.indices.drop(1).filter { normalizedEffect(statuses[it].first) != null }
            .maxByOrNull { statuses[it].second ?: 100.0 } ?: -1
    }

    fun resolveAttackElement(weaponElement: String?, modElements: List<String?>): String? {
        val elements = listOf(weaponElement) + modElements
        return normalizedEffect(elements.getOrNull(elementSource(elements)))
    }

    fun resolveStatusOnHit(weaponStatus: String?, modStatuses: List<Pair<String?, Double?>>): String? {
        val statuses = listOf(weaponStatus to null) + modStatuses
        return normalizedEffect(statuses.getOrNull(statusSource(statuses))?.first)
    }

    fun weaponEffects(
        weapon: Item?,
        owner: String,
        equippedItems: Map<String, String>,
        catalog: (String) -> Item?
    ): WeaponEffects {
        if (weapon == null) return WeaponEffects()
        val items = listOf(weapon) + weaponSlots.map { slot ->
            PartyCombatStats.equippedItemId(equippedItems, owner, slot)?.let(catalog)
        }
        fun source(index: Int) = requireNotNull(items[index]).let {
            WeaponEffectSource(it.id, it.name, weaponSlots.getOrNull(index - 1))
        }
        val elements = items.map { it?.equipment?.attackElement }
        val statuses = items.map { it?.equipment?.let { eq -> eq.statusOnHit to eq.statusChance } ?: (null to null) }
        val elementIndex = elementSource(elements)
        val statusIndex = statusSource(statuses)
        val element = normalizedEffect(elements.getOrNull(elementIndex))?.let {
            WeaponElementEffect(it, source(elementIndex))
        }
        val status = statuses.getOrNull(statusIndex)?.let { (id, chance) ->
            WeaponStatusEffect(requireNotNull(normalizedEffect(id)), chance ?: 100.0, source(statusIndex))
        }
        return WeaponEffects(element, status)
    }

    fun reconcile(state: GameSessionState, original: GameSessionState): GameSessionState {
        val party = state.partyMembers.ifEmpty { listOfNotNull(state.playerId) }.map { it.lowercase() }
        val bindings = state.equippedItems.filterKeys { it.substringAfter(':') in slots }
            .entries.sortedWith(compareBy<Map.Entry<String, String>>(
                { if (original.equippedItems.containsKey(it.key)) 0 else 1 },
                { party.indexOf(it.key.substringBefore(':')).let { n -> if (n < 0) Int.MAX_VALUE else n } },
                { slots.indexOf(it.key.substringAfter(':')) }))
        val updated = state.equippedItems.filterKeys { it.substringAfter(':') !in slots && it.substringAfter(':') != "mod" }.toMutableMap()
        val counts = mutableMapOf<String, Int>()
        val ownerTypes = mutableSetOf<Pair<String, String>>()
        for ((key, id) in bindings) {
            val target = ModLocation(key.substringBefore(':'), key.substringAfter(':'))
            if (blockedReason(state, target) != null || (counts[id] ?: 0) >= (state.inventory[id] ?: 0) ||
                !ownerTypes.add(target.characterId to id)) continue
            updated[key] = id
            counts[id] = (counts[id] ?: 0) + 1
        }
        return state.copy(equippedItems = updated)
    }
}
