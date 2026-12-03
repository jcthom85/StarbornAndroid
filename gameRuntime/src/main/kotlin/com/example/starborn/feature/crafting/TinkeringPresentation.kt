package com.example.starborn.feature.crafting

fun tinkeringAvailability(recipe: TinkeringRecipeUi): String {
    if (!recipe.learned && recipe.requiresSchematic) return "Learn this schematic before building."
    val missing = recipe.ingredients.filter { it.available < it.required }
    return if (missing.isEmpty()) {
        if (recipe.canCraft) "Ready" else "Check the workbench requirements."
    } else "Missing: " + missing.joinToString(", ") {
        "${it.label.removePrefix("Tool: ")} ×${it.required - it.available}"
    }
}

/** Keep ownership and assembly notes available in details, rather than above every materials list. */
fun tinkeringEffectSummary(recipe: TinkeringRecipeUi): String = recipe.resultSummary.lineSequence()
    .filterNot { it.startsWith("Owned:") || it.startsWith("Equip in an unlocked") }
    .joinToString("\n")

fun tinkeringActionLabel(category: String?, method: String?, resultId: String?, batch: Int = 1): String {
    val action = when {
        resultId == "functional_cryo_inductor" -> "Repair Cryo-Inductor"
        resultId == "thermal_cutter" && category == "repair" -> "Repair Thermal Cutter"
        category == "repair" -> "Repair"
        method == "mod" -> "Craft mod"
        else -> "Craft"
    }
    return if (batch > 1) "$action ×$batch" else action
}

fun TinkeringUiState.workbenchJobs(): List<TinkeringRecipeUi> =
    (learnedRecipes + lockedRecipes.filter { it.category == "repair" && (it.isRelevantDiscovery || it.canCraft) })
        .filter {
            when (filter) {
                TinkeringFilter.ALL -> true
                TinkeringFilter.REPAIR -> it.category == "repair"
                TinkeringFilter.GEAR -> it.category != "repair"
            }
        }
        .filter { it.canCraft || it.category == "repair" && it.isRelevantDiscovery }
        .sortedWith(compareByDescending<TinkeringRecipeUi> { it.category == "repair" }.thenByDescending { it.canCraft })
        .take(3)

fun TinkeringItemChoice.scrapSummary(): String =
    if (spareQuantity == 1) "Last spare" else "$spareQuantity spares"
