package com.example.starborn.domain.inventory

import com.example.starborn.domain.crafting.CraftingService
import com.example.starborn.domain.model.Player
import com.example.starborn.domain.session.GameSessionStore
import com.example.starborn.domain.combat.PartyHealth
import com.example.starborn.domain.crafting.MealRules
import com.example.starborn.domain.model.SkillTreeNode
import java.util.Locale

class ItemUseController(
    private val inventoryService: InventoryService,
    private val craftingService: CraftingService,
    private val sessionStore: GameSessionStore,
    private val skillNodesProvider: () -> Map<String, SkillTreeNode> = { emptyMap() },
    private val charactersProvider: () -> Map<String, Player>
) {

    sealed interface Result {
        data class Success(val result: ItemUseResult, val message: String, val cookedQuantity: Int? = null) : Result
        data class Failure(val message: String) : Result
    }

    /** Confirm meal replacement before spending ingredients; consume exactly one cooked portion. */
    suspend fun cookAndEat(recipeId: String, chefId: String?, batch: Int = 1, replaceMeal: Boolean = false): Result {
        val recipe = craftingService.cookingRecipes.firstOrNull { it.id == recipeId }
            ?: return Result.Failure("Unknown recipe.")
        if (recipe.category != "meal") return Result.Failure("Snacks must be equipped from Items.")
        if (sessionStore.state.value.activeMealBuff != null && !replaceMeal) {
            return Result.Failure("Eating this replaces your active meal. Confirm replacement first.")
        }
        val outcome = craftingService.cookMeal(recipeId, chefId, batch)
        if (outcome !is com.example.starborn.domain.crafting.CraftingOutcome.Success) {
            return Result.Failure(outcome.message ?: "Unable to cook this meal.")
        }
        return when (val used = useItem(outcome.itemId, replaceMeal = replaceMeal)) {
            is Result.Success -> Result.Success(
                used.result, "${used.message} Any extra portions stay in inventory.", outcome.producedQuantity
            )
            is Result.Failure -> Result.Failure("Meal cooked and kept in inventory. ${used.message}")
        }
    }

    suspend fun useItem(itemId: String, targetId: String? = null, replaceMeal: Boolean = false): Result {
        val item = inventoryService.itemDetail(itemId)
        val effect = item?.effect
        if (item == null || effect == null) {
            return Result.Failure("Item can't be used right now.")
        }
        val isMeal = craftingService.isPreparedMeal(item.id)
        if (item.type.equals("snack", true) || item.equipment?.slot?.equals("snack", true) == true) {
            return Result.Failure("Equip ${item.name} as a snack to use its cooldown ability in combat.")
        }
        if (FieldItemRules.isCombatOnly(effect, isMeal)) {
            return Result.Failure("${item.name} can only be used during combat.")
        }
        if (isMeal && sessionStore.state.value.activeMealBuff != null && !replaceMeal) {
            return Result.Failure("Eating this replaces your active meal. Confirm replacement first.")
        }
        val characters = charactersProvider()
        val sessionState = sessionStore.state.value
        val party = sessionState.partyMembers.ifEmpty {
            listOfNotNull(sessionState.playerId ?: characters.keys.firstOrNull())
        }
        if (party.isEmpty()) {
            return Result.Failure("No party members available.")
        }
        val targetMode = effect.target?.lowercase(Locale.getDefault()) ?: "any"
        val resolvedTargets = when (targetMode) {
            "party", "all_allies" -> party
            else -> {
                val mostInjured = if ((effect.restoreHp ?: 0) > 0) {
                    party.minByOrNull { id ->
                        val maxHp = maxHpFor(id, characters)?.coerceAtLeast(1) ?: return@minByOrNull 1.0
                        (sessionState.partyMemberHp[id] ?: maxHp).toDouble() / maxHp.toDouble()
                    }
                } else null
                val fallbackTarget = targetId
                    ?: mostInjured
                    ?: party.firstOrNull()
                    ?: sessionState.playerId
                    ?: characters.keys.firstOrNull()
                listOfNotNull(fallbackTarget).filter { party.contains(it) }
            }
        }
        if (resolvedTargets.isEmpty()) {
            return Result.Failure("Select a valid target.")
        }
        if (effect.cleanses.isNotEmpty() && resolvedTargets.none { id ->
                val maxHp = maxHpFor(id, characters) ?: return@none false
                (sessionState.partyMemberHp[id] ?: maxHp) < maxHp
            }) {
            return Result.Failure("The selected character is already at full HP.")
        }
        val result = inventoryService.useItem(itemId)
            ?: return Result.Failure("You don't have that item.")
        val message = when (result) {
            is ItemUseResult.None -> "Used ${result.item.name}."
            is ItemUseResult.Restore -> {
                if (isMeal) applyMealBuff(result.item)
                applyRestoration(resolvedTargets, result, characters)
                val label = formatTargetLabel(resolvedTargets, characters)
                val sentences = mutableListOf<String>()
                if (result.hp > 0) {
                    sentences += "$label recovered ${result.hp} HP."
                }
                if (isMeal) {
                    val activeMeal = sessionStore.state.value.activeMealBuff
                    val summary = activeMeal?.let { MealRules.summary(it) }
                        ?.takeIf { it != "No stat bonus" }
                        ?: result.buffs.joinToString(" · ") { MealRules.bonusLabel(it.stat, it.value) }
                            .takeIf { it.isNotBlank() }
                    val battles = activeMeal?.remainingEncounters ?: MealRules.BATTLES
                    sentences += if (summary != null) {
                        "Party Well-Fed ($battles battles): $summary."
                    } else {
                        "Party Well-Fed for $battles battles."
                    }
                }
                if (sentences.isEmpty()) "Used ${result.item.name}."
                else sentences.joinToString(" ")
            }
            is ItemUseResult.Damage -> "${result.item.name} can't be used outside combat."
            is ItemUseResult.Buff -> {
                applyMealBuff(result.item)
                val activeMeal = sessionStore.state.value.activeMealBuff
                val summary = activeMeal?.let { MealRules.summary(it) }
                    ?.takeIf { it != "No stat bonus" }
                    ?: result.buffs.joinToString(" · ") { MealRules.bonusLabel(it.stat, it.value) }
                val battles = activeMeal?.remainingEncounters ?: MealRules.BATTLES
                if (summary.isNotBlank()) {
                    "Party Well-Fed ($battles battles): $summary."
                } else {
                    "Party Well-Fed for $battles battles."
                }
            }
            is ItemUseResult.LearnSchematic -> {
                val learned = craftingService.learnSchematic(result.schematicId)
                if (learned) {
                    "Learned schematic ${result.schematicId}."
                } else {
                    "You already know schematic ${result.schematicId}."
                }
            }
        }
        sessionStore.setInventory(inventoryService.snapshot())
        return Result.Success(result, message)
    }

    private fun applyMealBuff(item: com.example.starborn.domain.model.Item) {
        val chefs = craftingService.availableChefs()
        val chef = sessionStore.state.value.mealChefId.takeIf { it in chefs } ?: chefs.firstOrNull()
        sessionStore.applyMealBuff(MealRules.buff(item, chef))
    }

    private fun applyRestoration(
        targets: List<String>,
        result: ItemUseResult.Restore,
        characters: Map<String, Player>
    ) {
        val state = sessionStore.state.value
        targets.forEach { targetId ->
            if (result.hp > 0) {
                val maxHp = maxHpFor(targetId, characters)
                if (maxHp != null) {
                    val current = state.partyMemberHp[targetId] ?: maxHp
                    val updated = (current.toLong() + result.hp).coerceAtMost(maxOf(current, maxHp).toLong()).toInt()
                    sessionStore.setPartyMemberHp(targetId, updated)
                }
            }
        }
    }

    private fun maxHpFor(id: String, characters: Map<String, Player>): Int? {
        val character = characters[id] ?: return null
        return PartyHealth.maxHp(character, sessionStore.state.value, inventoryService::catalogItem, skillNodesProvider())
    }

    private fun formatTargetLabel(targets: List<String>, characters: Map<String, Player>): String {
        val labels = targets.map { id ->
            characters[id]?.name?.takeIf { it.isNotBlank() }
                ?: id.replaceFirstChar { it.titlecase(Locale.ROOT) }
        }
        return when (labels.size) {
            0 -> ""
            1 -> labels.first()
            2 -> labels.joinToString(" and ")
            else -> labels.dropLast(1).joinToString(", ") + " and ${labels.last()}"
        }
    }
}
