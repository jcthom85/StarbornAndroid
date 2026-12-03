package com.example.starborn.domain.combat

import com.example.starborn.domain.leveling.CrewBuildPrototype
import com.example.starborn.domain.leveling.LevelStatGrowth
import com.example.starborn.domain.model.Item
import com.example.starborn.domain.model.Player
import com.example.starborn.domain.model.SkillTreeNode
import com.example.starborn.domain.session.ActiveMealBuff
import com.example.starborn.domain.session.GameSessionState
import java.util.Locale
import kotlin.math.roundToInt

/** The party stats used to start combat and to project a change of equipment. */
object PartyCombatStats {
    fun resolve(
        player: Player,
        session: GameSessionState,
        item: (String) -> Item?,
        nodes: Map<String, SkillTreeNode>,
        mealBuff: ActiveMealBuff? = session.activeMealBuff
    ): StatBlock = with(player) {
        val normalizedId = id.trim().lowercase(Locale.getDefault())
        val resolvedLevel = session.partyMemberLevels[normalizedId]
            ?: session.partyMemberLevels[id]
            ?: session.playerLevel.takeIf { normalizedId == session.playerId?.trim()?.lowercase(Locale.getDefault()) }
            ?: level
        val levelGrowth = LevelStatGrowth.forLevel(normalizedId, resolvedLevel)
        val bonuses = equipmentBonuses(id, session, item, nodes)
        val adjustedStrength = (strength + levelGrowth.strength + bonuses.strength + (mealBuff?.strengthBonus ?: 0)).coerceAtLeast(0)
        val adjustedVitality = (vitality + levelGrowth.vitality + bonuses.vitality).coerceAtLeast(0)
        val adjustedAgility = (agility + levelGrowth.agility + bonuses.agility + (mealBuff?.agilityBonus ?: 0)).coerceAtLeast(0)
        val adjustedFocus = (focus + levelGrowth.focus + bonuses.focus + (mealBuff?.focusBonus ?: 0)).coerceAtLeast(0)
        val adjustedLuck = (luck + bonuses.luck + (mealBuff?.luckBonus ?: 0)).coerceAtLeast(0)
        val mealSpeedBonus = mealBuff?.speedBonus ?: 0
        val adjustedSpeed = CombatFormulas.speed(bonuses.speed + mealSpeedBonus, adjustedAgility).roundToInt().coerceAtLeast(0)
        val mealCritBonus = mealBuff?.critBonus ?: 0.0
        val mealStabilityBonus = mealBuff?.stabilityBonus ?: 0
        val mealResistBonus = mealBuff?.statusResistBonus ?: 0
        StatBlock(
            maxHp = PartyHealth.maxHp(this, session, item, nodes),
            strength = adjustedStrength,
            vitality = adjustedVitality,
            agility = adjustedAgility,
            focus = adjustedFocus,
            luck = adjustedLuck,
            speed = adjustedSpeed,
            stability = 100 + bonuses.stability + mealStabilityBonus,
            accuracyBonus = bonuses.accuracyBonus + (mealBuff?.accuracyBonus ?: 0).toDouble(),
            evasionBonus = bonuses.evasionBonus + (mealBuff?.evasionBonus ?: 0).toDouble(),
            critBonus = bonuses.critBonus + mealCritBonus,
            flatDamageReduction = bonuses.flatDamageReduction + (mealBuff?.defenseBonus ?: 0),
            statusResistance = mealResistBonus + if (CrewBuildPrototype.isEnabled(session)) CombatFormulas.generalResistance(adjustedFocus) else 0
        )
    }

    private data class EquipmentBonuses(
        val strength: Int = 0,
        val vitality: Int = 0,
        val agility: Int = 0,
        val focus: Int = 0,
        val luck: Int = 0,
        val speed: Int = 0,
        val stability: Int = 0,
        val accuracyBonus: Double = 0.0,
        val evasionBonus: Double = 0.0,
        val critBonus: Double = 0.0,
        val flatDamageReduction: Int = 0
    )

    private fun equipmentBonuses(
        characterId: String,
        state: GameSessionState,
        item: (String) -> Item?,
        skillNodesById: Map<String, SkillTreeNode>
    ): EquipmentBonuses {
        var strength = 0
        var vitality = 0
        var agility = 0
        var focus = 0
        var luck = 0
        var speed = 0
        var stability = 0
        var accuracyBonus = 0.0
        var evasionBonus = 0.0
        var critBonus = 0.0
        var flatDamageReduction = 0

        val unlockedSkills = state.unlockedSkills + state.purchasedSkillNodes.keys
        unlockedSkills.forEach { skillId ->
            if (skillId.startsWith("${characterId}_")) {
                val node = skillNodesById[skillId]
                val effect = node?.effect
                if (effect?.type == "buff") {
                    val value = effect.value ?: 0
                    val buffType = effect.buffType
                    if (buffType != null && value != 0) {
                        when (canonicalModKey(buffType)) {
                            "strength" -> strength += value
                            "vitality" -> vitality += value
                            "agility" -> agility += value
                            "focus" -> focus += value
                            "luck" -> luck += value
                            "speed" -> speed += value
                            "stability" -> stability += value
                            "accuracy" -> accuracyBonus += value
                            "evasion" -> evasionBonus += value
                            "crit_rate" -> critBonus += value
                            "flat_defense" -> flatDamageReduction += value
                        }
                    }
                }
            }
        }

        val baseSlots = listOf("weapon", "armor", "accessory", "snack")
        val weaponId = state.equippedWeapons[characterId.trim().lowercase(Locale.ROOT)]?.trim()?.takeIf(String::isNotBlank)
        val armorId = state.equippedArmors[characterId.trim().lowercase(Locale.ROOT)]?.trim()?.takeIf(String::isNotBlank)
        val hasWeapon = !weaponId.isNullOrBlank()
        val hasArmor = !armorId.isNullOrBlank()
        val modSlots = listOf("weapon_mod1", "weapon_mod2", "armor_mod1", "armor_mod2")
        (baseSlots + modSlots).forEach { slot ->
            if (slot.startsWith("weapon_") && !hasWeapon) return@forEach
            if (slot.startsWith("armor_") && !hasArmor) return@forEach
            val itemId = when (slot) {
                "weapon" -> weaponId
                "armor" -> armorId
                else -> equippedItemId(state.equippedItems, characterId, slot)
            } ?: return@forEach
            val equipment = item(itemId)?.equipment ?: return@forEach
            flatDamageReduction += equipment.defense ?: 0
            accuracyBonus += equipment.accuracy ?: 0.0
            critBonus += equipment.critRate ?: 0.0
            equipment.statMods?.forEach { (stat, value) ->
                when (canonicalModKey(stat)) {
                    "strength" -> strength += value
                    "vitality" -> vitality += value
                    "agility" -> agility += value
                    "focus" -> focus += value
                    "luck" -> luck += value
                    "speed" -> speed += value
                    "stability" -> stability += value
                    "accuracy" -> accuracyBonus += value
                    "evasion" -> evasionBonus += value
                    "crit_rate" -> critBonus += value
                    "flat_defense" -> flatDamageReduction += value
                }
            }
        }

        if (characterId.equals("zeke", ignoreCase = true) &&
            CrewBuildPrototype.ZEKE_UNSHACKLED in state.unlockedSkills) {
            agility += 3
            speed += 2
        }
        if (characterId.equals("gh0st", ignoreCase = true) &&
            CrewBuildPrototype.GH0ST_SOURCE_BALANCE in state.unlockedSkills) {
            flatDamageReduction += 5
        }

        return EquipmentBonuses(
            strength = strength,
            vitality = vitality,
            agility = agility,
            focus = focus,
            luck = luck,
            speed = speed,
            stability = stability,
            accuracyBonus = accuracyBonus,
            evasionBonus = evasionBonus,
            critBonus = critBonus,
            flatDamageReduction = flatDamageReduction
        )
    }

    private fun canonicalModKey(raw: String): String {
        val normalized = raw.trim().lowercase(Locale.getDefault())
        return when (normalized) {
            "str", "atk", "attack" -> "strength"
            "vit" -> "vitality"
            "agi" -> "agility"
            "foc", "int", "psi", "tech" -> "focus"
            "lck" -> "luck"
            "spd" -> "speed"
            "stab", "stability" -> "stability"
            "acc" -> "accuracy"
            "eva" -> "evasion"
            "crit", "crit_chance" -> "crit_rate"
            "def", "defense", "armor", "damage_reduction", "dr" -> "flat_defense"
            else -> normalized
        }
    }

    fun equippedItemId(items: Map<String, String>, characterId: String, slotId: String): String? {
        val slot = slotId.trim().lowercase(Locale.ROOT)
        val key = "${characterId.trim().lowercase(Locale.ROOT)}:$slot"
        return items.entries.firstOrNull { it.key.equals(key, ignoreCase = true) && it.value.isNotBlank() }?.value
            ?: items.entries.firstOrNull { it.key.equals(slot, ignoreCase = true) && it.value.isNotBlank() }?.value
    }
}
