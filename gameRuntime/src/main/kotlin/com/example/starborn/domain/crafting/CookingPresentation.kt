package com.example.starborn.domain.crafting

import com.example.starborn.domain.model.CookingRecipe
import com.example.starborn.domain.model.Item

data class CookingDish(val title: String, val recipes: List<CookingRecipe>) {
    val result: String get() = recipes.first().result
    val category: String get() = recipes.first().category

    fun chooseRecipe(preferredId: String?, batch: Int, canCook: (CookingRecipe, Int) -> Boolean): CookingRecipe =
        recipes.firstOrNull { it.id == preferredId }
            ?: recipes.firstOrNull { canCook(it, batch) }
            ?: recipes.first()
}

fun CraftingService.knownCookingDishes(
    category: String,
    query: String,
    itemName: (String) -> String
): List<CookingDish> {
    val search = query.trim()
    return cookingRecipes.filter { it.category == category && isRecipeDiscovered(it) }
        .groupBy { it.result }
        .map { (result, recipes) ->
            val title = if (result == "ration_pack") itemName(result) else recipes.first().name
            CookingDish(title, recipes)
        }
        .filter { dish ->
            dish.title.contains(search, ignoreCase = true) ||
                dish.recipes.any { recipe ->
                    recipe.name.contains(search, ignoreCase = true) ||
                        recipe.ingredients.keys.any { itemName(it).contains(search, ignoreCase = true) }
                }
        }
        .sortedWith(compareByDescending<CookingDish> { dish -> dish.recipes.any { canCook(it) } }
            .thenByDescending { dish -> dish.recipes.any(::isRecipeRelevant) })
}

fun CookingDish.ingredientOptionLabel(recipe: CookingRecipe, itemName: (String) -> String): String {
    if (result == "ration_pack") return recipe.name
    val common = recipes.map { it.ingredients.keys }.reduce { first, second -> first intersect second }
    val distinct = recipe.ingredients.keys - common
    return distinct.joinToString { itemName(it) }.ifBlank { recipe.name }
}

fun cookingDishBenefit(item: Item?, category: String): String {
    val effect = item?.effect ?: return "No listed effect"
    val recovery = effect.restoreHp?.takeIf { it > 0 }?.let {
        val target = if (effect.target in listOf("party", "all_allies")) " to all allies" else ""
        "Restores ${it} HP$target"
    }
    val buffs = (effect.buffs.orEmpty() + listOfNotNull(effect.singleBuff))
        .joinToString(" · ") { MealRules.bonusLabel(it.stat, it.value) }
    val role = when (item.id) {
        "raw_glowfish", "glowfish_broth", "tideglass_delight" -> "Steadier aim"
        "ration_soup", "stellarium_eel_skewer", "mineral_trail_mix" -> "Brace for damage"
        "spicy_ramen", "orbital_glimmer_tonic", "chronos_stew", "pulse_citrus" -> "Act sooner"
        "foundry_smoked_brisket", "rattle_pepper" -> "Hit harder"
        "resonance_carp_stew", "celestial_fillet" -> "Boost skill power"
        "comet_gummies" -> "Set up weapon crits"
        else -> null
    }
    val effectSummary = if (category == "snack") listOfNotNull(buffs.takeIf { it.isNotEmpty() }, recovery).joinToString(" · ")
    else buffs.ifBlank { recovery.orEmpty() }
    return listOfNotNull(role, effectSummary.takeIf { it.isNotBlank() }).joinToString(" · ")
        .ifBlank { "Well-Fed party meal" }
}
