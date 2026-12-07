package com.example.starborn.domain.crafting

import com.example.starborn.data.assets.CraftingRecipeSource
import com.example.starborn.domain.combat.CombatElements
import com.example.starborn.domain.combat.CombatFormulas
import com.example.starborn.domain.combat.PartyCombatStats
import com.example.starborn.domain.combat.StatBlock
import com.example.starborn.domain.combat.StatusRegistry
import com.example.starborn.domain.inventory.*
import com.example.starborn.domain.session.GameSessionStore
import com.example.starborn.domain.model.CookingRecipe
import com.example.starborn.domain.model.Item
import com.example.starborn.domain.model.Player
import com.example.starborn.domain.model.SkillTreeNode
import com.example.starborn.domain.model.TinkeringRecipe
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

class CraftingService(
    private val craftingDataSource: CraftingRecipeSource,
    private val inventoryService: InventoryService,
    private val sessionStore: GameSessionStore,
    private val characters: () -> Map<String, Player> = { emptyMap() },
    private val skillNodes: (Int) -> Map<String, SkillTreeNode> = { emptyMap() },
    private val statuses: StatusRegistry = StatusRegistry(),
    private val ingredientSources: IngredientSourceLookup? = null
) {
    companion object {
        const val FIRST_SPECIALTY_MILESTONE = "ms_cooking_first_specialty"
        const val SEASONED_GALLEY_MILESTONE = "ms_cooking_seasoned_galley"
        const val SEASONED_GALLEY_HEARTHS = 6
        const val FIELD_TECH_MILESTONE = "ms_tinkering_field_tech"
        const val MASTER_MACHINIST_MILESTONE = "ms_tinkering_master_machinist"
        const val FIELD_TECH_SCHEMATICS = 5
        const val MASTER_MACHINIST_SCHEMATICS = 12
    }

    val tinkeringRecipes: List<TinkeringRecipe> by lazy { craftingDataSource.loadTinkeringRecipes() }
    val cookingRecipes: List<CookingRecipe> by lazy { craftingDataSource.loadCookingRecipes() }

    private val cachedSkillNodes = ConcurrentHashMap<Int, Map<String, SkillTreeNode>>()

    val sessionState get() = sessionStore.state
    fun knownIngredientSources(itemId: String): List<IngredientSource> =
        ingredientSources?.knownSources(itemId, sessionStore.state.value).orEmpty()

    fun availableChefs(): List<String> = sessionStore.state.value.let { state ->
        state.partyMembers.ifEmpty { listOf(state.playerId ?: "nova") }
            .filter { it in setOf("nova", "zeke", "gh0st", "orion") }
    }
    fun selectChef(id: String) = sessionStore.selectMealChef(id)
    fun isPreparedMeal(itemId: String): Boolean = cookingRecipes.any { it.category == "meal" && it.result == itemId }

    fun discoveredHearthCount(): Int =
        sessionStore.state.value.roomStates.count { (_, flags) -> flags["cooking_discovered"] == true }

    fun isSeasonedGalleyUnlocked(): Boolean =
        SEASONED_GALLEY_MILESTONE in sessionStore.state.value.completedMilestones ||
            discoveredHearthCount() >= SEASONED_GALLEY_HEARTHS

    fun masterworkChance(): Double = if (isSeasonedGalleyUnlocked()) 0.25 else 0.15

    fun masterworkPercent(): Int = if (isSeasonedGalleyUnlocked()) 25 else 15

    fun learnedSchematicCount(): Int = tinkeringRecipes.count { isSchematicLearned(it.id) }

    fun isMasterMachinistUnlocked(): Boolean =
        MASTER_MACHINIST_MILESTONE in sessionStore.state.value.completedMilestones ||
            learnedSchematicCount() >= MASTER_MACHINIST_SCHEMATICS

    fun evaluateTinkeringMilestones(): List<String> {
        val count = learnedSchematicCount()
        val notices = mutableListOf<String>()
        if (count >= FIELD_TECH_SCHEMATICS && FIELD_TECH_MILESTONE !in sessionStore.state.value.completedMilestones) {
            sessionStore.setMilestone(FIELD_TECH_MILESTONE)
            notices += "Field Technologist unlocked ($count schematics learned)!"
        }
        if (count >= MASTER_MACHINIST_SCHEMATICS && MASTER_MACHINIST_MILESTONE !in sessionStore.state.value.completedMilestones) {
            sessionStore.setMilestone(MASTER_MACHINIST_MILESTONE)
            notices += "Master Machinist unlocked: +25% Gadget Masterwork & +1 Scrap Metal on Tier 2+ salvage!"
        }
        return notices
    }

    fun recordCookingStationVisit(roomId: String): List<String> {
        if (roomId.isBlank()) return emptyList()
        sessionStore.setRoomState(roomId, "cooking_discovered", true)
        val notices = mutableListOf<String>()
        val completed = sessionStore.state.value.completedMilestones
        val unlockedRecipes = cookingRecipes.filter { it.discoveryRoom == roomId }
        if (unlockedRecipes.isNotEmpty() && FIRST_SPECIALTY_MILESTONE !in completed) {
            sessionStore.setMilestone(FIRST_SPECIALTY_MILESTONE)
            notices += "Galley: Regional Recipe Discovered (${unlockedRecipes.joinToString { it.name }})"
        }
        if (discoveredHearthCount() >= SEASONED_GALLEY_HEARTHS &&
            SEASONED_GALLEY_MILESTONE !in sessionStore.state.value.completedMilestones
        ) {
            sessionStore.setMilestone(SEASONED_GALLEY_MILESTONE)
            notices += "Seasoned Galley unlocked: Masterwork extra-portion chance increased to 25%!"
        }
        return notices
    }

    fun isRecipeDiscovered(recipe: CookingRecipe): Boolean = recipe.discoveryRoom == null ||
        sessionStore.state.value.roomId == recipe.discoveryRoom ||
        sessionStore.state.value.roomStates[recipe.discoveryRoom]?.get("cooking_discovered") == true

    fun isRecipeRelevant(recipe: CookingRecipe): Boolean {
        if (recipe.id in setOf("provision_ration_soup", "provision_field_ration_press", "provision_spiced_ration_cache")) return true
        if (canCook(recipe)) return true
        if (inventoryService.hasItem(recipe.result)) return true
        if (recipe.discoveryRoom != null) return isRecipeDiscovered(recipe)
        val commonStaples = setOf("herb", "ration_pack")
        val keyIngredients = (recipe.ingredients.keys - commonStaples).ifEmpty { recipe.ingredients.keys }
        return keyIngredients.any { availableForCraft(it) > 0 || inventoryService.hasItem(it) }
    }

    fun mealComparison(recipe: CookingRecipe): String? {
        if (recipe.category != "meal" || !isRecipeDiscovered(recipe)) return null
        val item = inventoryService.catalogItem(recipe.result) ?: return null
        val state = sessionStore.state.value
        val chefs = availableChefs()
        val chef = state.mealChefId.takeIf { it in chefs } ?: chefs.firstOrNull()
        return MealRules.comparison(state.activeMealBuff, MealRules.buff(item, chef))
    }

    fun weaponLoadoutEffects(owner: String, weaponId: String): List<String> {
        val state = sessionStore.state.value
        val catalog = inventoryService::catalogItem
        val ownerId = owner.trim().lowercase()
        val weapons = state.equippedWeapons + (ownerId to weaponId)
        val candidate = ModEquipmentRules.equippedWeapon(ownerId, weapons, catalog) ?: return emptyList()
        val current = ModEquipmentRules.equippedWeapon(ownerId, state.equippedWeapons, catalog)
        val before = ModEquipmentRules.weaponEffects(current, ownerId, state.equippedItems, catalog)
        val after = ModEquipmentRules.weaponEffects(candidate, ownerId, state.equippedItems, catalog)
        return weaponEffectLines(before, after)
    }

    fun equipmentComparison(resultId: String): List<ModSlotComparison> {
        val item = inventoryService.catalogItem(resultId) ?: return emptyList()
        val equipment = item.equipment?.takeIf { it.slot == "mod" } ?: return emptyList()
        val state = sessionStore.state.value
        val catalog = inventoryService::catalogItem
        val nodes = cachedSkillNodes.computeIfAbsent(state.progressionPrototypeVersion, skillNodes)
        val definitions = characters()
        val sources = ModEquipmentRules.locations(state, item.id)
        return state.partyMembers.ifEmpty { listOfNotNull(state.playerId) }.flatMap { owner ->
            val player = definitions[owner] ?: Player(owner, owner, 1, 0, 1, 0, 0, 0, 0, 0, emptyList(), "")
            val weapon = ModEquipmentRules.equippedWeapon(owner, state.equippedWeapons, catalog)
            val before = PartyCombatStats.resolve(player, state, catalog, nodes)
            val beforeEffects = ModEquipmentRules.weaponEffects(weapon, owner, state.equippedItems, catalog)
            ModEquipmentRules.slots.map { slot ->
                val target = ModLocation(owner, slot)
                val previousId = PartyCombatStats.equippedItemId(state.equippedItems, owner, slot)
                val previous = previousId?.let(catalog)
                val blocked = ModEquipmentRules.blockedReason(state, target, item)
                val movingFrom = sources.firstOrNull {
                    it.characterId.equals(owner, true) && it.key != target.key
                }.takeIf { blocked == null && previousId != item.id }
                val projected = if (blocked != null || previousId == item.id) state else state.copy(
                    equippedItems = (state.equippedItems - listOfNotNull(movingFrom?.key)) + (target.key to item.id)
                )
                val after = PartyCombatStats.resolve(player, projected, catalog, nodes)
                val rateDeltas = combatRateDeltas(before, after)
                val afterEffects = ModEquipmentRules.weaponEffects(weapon, owner, projected.equippedItems, catalog)
                val isWeaponSlot = blocked == null && slot in ModEquipmentRules.weaponSlots
                val weaponChanged = beforeEffects != afterEffects
                val effectLines = buildList {
                    if (isWeaponSlot || weaponChanged) addAll(weaponEffectLines(beforeEffects, afterEffects))
                    if (blocked == null) {
                        previous?.equipment?.passiveText?.takeIf { previousId != item.id }?.let { add("Loses ${previous.name} · $it") }
                        equipment.passiveText?.let { add("${item.name} · $it") }
                    }
                }
                val overrideNotes = if (isWeaponSlot) buildList {
                    val elementSource = afterEffects.element?.source
                    if (!equipment.attackElement.isNullOrBlank() && elementSource != null && elementSource.slot != slot) {
                        add("${elementSource.name} takes priority for weapon damage.")
                    }
                    val statusSource = afterEffects.status?.source
                    if (!equipment.statusOnHit.isNullOrBlank() && statusSource != null && statusSource.slot != slot) {
                        add("${statusSource.name} takes priority for on-hit effects.")
                    }
                } else emptyList()
                ModSlotComparison(
                    target = target,
                    equippedItemId = previousId,
                    equippedItemName = previous?.name,
                    statDeltas = combatStatDeltas(before, after),
                    blockedReason = blocked,
                    movingFrom = movingFrom,
                    rateDeltas = rateDeltas,
                    effectLines = effectLines,
                    overrideNote = overrideNotes.takeIf { it.isNotEmpty() }?.joinToString(" "),
                    accuracyCapped = after.accuracyBonus > before.accuracyBonus && "Accuracy" !in rateDeltas &&
                        CombatFormulas.accuracyRating(after.focus, after.accuracyBonus) == 100.0
                )
            }
        }
    }

    private fun weaponEffectLines(before: WeaponEffects, after: WeaponEffects): List<String> {
        fun statusName(id: String): String = statuses.definition(id)?.let { it.displayName ?: it.name }
            ?: CombatElements.label(id)
        fun change(old: String, new: String): String = if (old == new) new else "$old → $new"

        return buildList {
            add("Weapon damage · ${change(before.elementLabel(), after.elementLabel())}")
            if (before.status != null || after.status != null) {
                add("On hit · ${change(before.statusLabel(::statusName), after.statusLabel(::statusName))}")
            }
        }
    }

    private fun combatStatDeltas(before: StatBlock, after: StatBlock): Map<String, Int> = mapOf(
        "max_hp" to after.maxHp - before.maxHp,
        "flat_defense" to after.flatDamageReduction - before.flatDamageReduction,
        "stability" to after.stability - before.stability,
        "strength" to after.strength - before.strength,
        "vitality" to after.vitality - before.vitality,
        "agility" to after.agility - before.agility,
        "focus" to after.focus - before.focus,
        "luck" to after.luck - before.luck,
        "speed" to after.speed - before.speed,
        "status_resist" to after.statusResistance - before.statusResistance
    ).filterValues { it != 0 }

    private fun combatRateDeltas(before: StatBlock, after: StatBlock): Map<String, ModRateChange> = mapOf(
        "Accuracy" to ModRateChange(
            CombatFormulas.accuracyRating(before.focus, before.accuracyBonus),
            CombatFormulas.accuracyRating(after.focus, after.accuracyBonus)
        ),
        "Crit" to ModRateChange(
            CombatFormulas.critRating(before.focus, before.luck, before.critBonus),
            CombatFormulas.critRating(after.focus, after.luck, after.critBonus)
        ),
        "Evasion" to ModRateChange(
            CombatFormulas.evasionRating(before.agility, before.evasionBonus),
            CombatFormulas.evasionRating(after.agility, after.evasionBonus)
        )
    ).filterValues { abs(it.delta) >= 0.005 }

    fun copySummary(itemId: String): String {
        val owned = inventoryService.snapshot()[itemId] ?: 0
        val equipped = ModEquipmentRules.locations(sessionStore.state.value, itemId).size
        return "Owned: $owned - Equipped: $equipped - Available: ${(owned - equipped).coerceAtLeast(0)}"
    }

    fun mealEffects(recipe: CookingRecipe): String {
        val item = inventoryService.catalogItem(recipe.result) ?: return "Unknown result"
        val effect = item.effect ?: return "No effect"
        if (recipe.category == "snack") {
            val effects = effect.buffs.orEmpty() + listOfNotNull(effect.singleBuff)
            val activeParts = buildList {
                effect.restoreHp?.takeIf { it > 0 }?.let { add("Restores $it HP") }
                effects.forEach { add("${MealRules.bonusLabel(it.stat, it.value)} for ${it.duration ?: 1} turns") }
            }
            val active = activeParts.joinToString(" · ").ifBlank { "No active effect" }
            val passive = item.equipment?.statMods.orEmpty().entries.joinToString { MealRules.bonusLabel(it.key, it.value) }
            return listOfNotNull("Equip in a party member's snack slot.",
                passive.takeIf { it.isNotBlank() }?.let { "While equipped: $it" },
                item.equipment?.hpBonus?.let { "While equipped: Max HP +$it" },
                "Ability: $active", "Target: ${effect.target ?: "self"} · Cooldown: ${effect.cooldown ?: 5} turns.",
                "Using the ability spends this character's action; the snack is not consumed.",
                when (item.id) {
                    "comet_gummies" -> "Best before basic weapon attacks. Weapon accuracy and crit bonuses do not change skills' own crit rules."
                    "pulse_citrus" -> "Best early in a longer fight, when the faster upcoming turns can repay the action spent."
                    "mineral_trail_mix" -> "Use before heavy incoming damage. Its equipped HP bonus applies without using the ability."
                    "rattle_pepper" -> "Best on physical strikers to boost Strength while topping off self HP."
                    "mindfruit_slice" -> "Boosts Focus for skills along with accuracy and weapon crit while stabilizing HP."
                    "stellar_scone" -> "High passive Max HP plus a reliable emergency self-heal every 5 turns."
                    else -> null
                }).joinToString("\n")
        }
        val scope = if (effect.target in listOf("party", "all_allies")) "all allies" else "one ally"
        val chefs = availableChefs()
        val chef = sessionStore.state.value.mealChefId.takeIf { it in chefs } ?: chefs.firstOrNull()
        val serving = MealRules.buff(item, chef)
        val combatBuffs = (effect.buffs.orEmpty() + listOfNotNull(effect.singleBuff)).joinToString(" · ") {
            "${MealRules.bonusLabel(it.stat, it.value)} (${it.duration ?: 1} turns)"
        }
        return listOfNotNull(effect.restoreHp?.let { "Restores $it HP to $scope." },
            "Eat before combat: party Well-Fed for 3 completed battles, including escapes.",
            MealRules.summary(serving),
            if (serving.accuracyBonus > 0) "Accuracy caps at 100%; this bonus can also offset accuracy penalties." else null,
            chef?.let { "Serving companion: $it (${MealRules.chefDescription(it)})." },
            combatBuffs.takeIf { it.isNotBlank() }?.let { "Use in combat: $it to $scope; no Well-Fed or companion bonus." }
        ).joinToString("\n")
    }

    fun usesFor(itemId: String, includeUndiscovered: Boolean = true): List<String> = buildList {
        val matchingMeals = cookingRecipes.filter { itemId in it.ingredients }
        val knownMeals = matchingMeals.filter { isRecipeDiscovered(it) }.map { it.name }
        val hiddenMeals = if (includeUndiscovered) matchingMeals.size - knownMeals.size else 0
        if (knownMeals.isNotEmpty() || hiddenMeals > 0) {
            val shown = knownMeals.take(3).joinToString()
            val overflow = (knownMeals.size - 3).coerceAtLeast(0)
            val moreSuffix = if (overflow > 0) " and more" else ""
            val hiddenSuffix = if (hiddenMeals > 0) {
                val label = "+$hiddenMeals undiscovered"
                if (shown.isNotEmpty()) " ($label)" else label
            } else ""
            add("Cooking: $shown$moreSuffix$hiddenSuffix")
        }
        val matchingGear = tinkeringRecipes.filter { itemId in ingredientsFor(it) || itemId in it.tools }
        val knownGear = matchingGear.filter { !it.requiresSchematic || isSchematicLearned(it.id) }.map { it.name }
        val hiddenGear = if (includeUndiscovered) matchingGear.size - knownGear.size else 0
        if (knownGear.isNotEmpty() || hiddenGear > 0) {
            val shown = knownGear.take(3).joinToString()
            val overflow = (knownGear.size - 3).coerceAtLeast(0)
            val moreSuffix = if (overflow > 0) " and more" else ""
            val hiddenSuffix = if (hiddenGear > 0) {
                val label = "+$hiddenGear undiscovered"
                if (shown.isNotEmpty()) " ($label)" else label
            } else ""
            add("Tinkering: $shown$moreSuffix$hiddenSuffix")
        }
        val rawSalvage = rawSalvageReturns[itemId].orEmpty().filterValues { it > 0 }
        if (rawSalvage.isNotEmpty()) {
            val parts = rawSalvage.entries.joinToString { (partId, qty) -> "$qty × ${inventoryService.itemDisplayName(partId)}" }
            add("Scrap at Tinker station: yields $parts.")
        }
        cookingRecipes.filter { recipe ->
            itemId in recipe.ingredients && isRecipeDiscovered(recipe) &&
                !(recipe.category == "snack" && inventoryService.hasItem(recipe.result))
        }.mapNotNull { recipe ->
            val remaining = (recipe.ingredients.getValue(itemId) - availableForCraft(itemId)).coerceAtLeast(0)
            when {
                remaining > 0 -> "${recipe.name}: need $remaining more ${inventoryService.itemDisplayName(itemId)}."
                canCook(recipe) -> "${recipe.name}: ingredients ready. Prepare at a cooking station."
                else -> null
            }
        }.take(2).forEach { add(it) }
    }

    fun sharedIngredientNotes(recipe: CookingRecipe): List<String> = recipe.ingredients.keys.mapNotNull { id ->
        val names = tinkeringRecipes.filter { isSchematicLearned(it.id) && id in ingredientsFor(it) }.map { it.name }
        if (names.isEmpty()) null else "${inventoryService.itemDisplayName(id)} is also used in ${names.joinToString()}."
    }

    fun sharedCookingNotes(recipe: TinkeringRecipe): List<String> = ingredientsFor(recipe).keys.mapNotNull { id ->
        val names = cookingRecipes.filter {
            isRecipeDiscovered(it) && id in it.ingredients &&
                !(it.category == "snack" && inventoryService.hasItem(it.result))
        }.map { it.name }
        if (names.isEmpty()) null else {
            val shown = names.take(3).joinToString()
            val suffix = if (names.size > 3) " and ${names.size - 3} more" else ""
            "${inventoryService.itemDisplayName(id)} is also used in Cooking ($shown$suffix)."
        }
    }

    fun canCook(recipe: CookingRecipe, batch: Int = 1): Boolean {
        if (batch !in 1..5 || recipe.resultQuantity <= 0 || recipe.ingredients.isEmpty() || recipe.ingredients.values.any { it <= 0 }) return false
        if (!isRecipeDiscovered(recipe)) return false
        val item = inventoryService.catalogItem(recipe.result) ?: return false
        val snack = recipe.category == "snack"
        if (snack && (batch != 1 || inventoryService.hasItem(item.id))) return false
        val maxYield = recipe.resultQuantity.toLong() * batch + if (snack) 0 else batch
        if (maxYield + (inventoryService.snapshot()[item.id] ?: 0) > Int.MAX_VALUE) return false
        return recipe.ingredients.all { (id, count) -> availableForCraft(id).toLong() >= count.toLong() * batch }
    }

    fun cookMeal(recipeId: String, chefId: String? = null, batch: Int = 1): CraftingOutcome {
        val recipe = cookingRecipes.find { it.id == recipeId } ?: return CraftingOutcome.Failure("Unknown recipe")
        if (batch <= 0) return CraftingOutcome.Failure("Invalid batch size")
        if (chefId != null && chefId !in availableChefs()) return CraftingOutcome.Failure("That companion is not available.")
        if (!isRecipeDiscovered(recipe)) return CraftingOutcome.Failure(recipe.discoveryHint ?: "Discover this recipe at its cooking station.")
        if (!canCook(recipe, batch)) return CraftingOutcome.Failure("Missing ingredients, unavailable capacity, or snack already owned.")
        val scaledIngredients = recipe.ingredients.mapValues { it.value * batch }
        if (!inventoryService.consumeItems(scaledIngredients)) return CraftingOutcome.Failure("Unable to consume ingredients")
        val snack = recipe.category == "snack"
        if (!snack && chefId != null) sessionStore.selectMealChef(chefId)
        // One independent bonus-portion roll per recipe batch unit (15% base, 25% with Seasoned Galley).
        val chance = masterworkChance()
        val extra = if (snack) 0 else (1..batch).count { Math.random() < chance }
        val total = recipe.resultQuantity * batch + extra
        inventoryService.addItem(recipe.result, total)
        sessionStore.setInventory(inventoryService.snapshot())
        val bonus = if (extra > 0) " Masterwork: +$extra extra portion${if (extra == 1) "" else "s"}." else ""
        val instruction = if (snack) " Equip it in a snack slot to use its cooldown ability." else " Eat from inventory to activate Well-Fed."
        return CraftingOutcome.Success(
            recipe.result, "${recipe.successMessage ?: "Prepared ${recipe.name}"} (x$total)$bonus$instruction",
            producedQuantity = total
        )
    }

    fun isBatchableTinkering(recipe: TinkeringRecipe): Boolean {
        val item = inventoryService.catalogItem(recipe.result) ?: return false
        return item.equipment == null && item.type.equals("consumable", ignoreCase = true)
    }

    fun canCraft(recipe: TinkeringRecipe, batch: Int = 1): Boolean {
        if (batch !in 1..5) return false
        if (batch > 1 && !isBatchableTinkering(recipe)) return false
        if (recipe.requiresSchematic && !isSchematicLearned(recipe.id)) return false
        val result = inventoryService.catalogItem(recipe.result) ?: return false
        val totalYield = recipe.resultQuantity.toLong() * batch
        if (recipe.resultQuantity <= 0 ||
            (inventoryService.snapshot()[result.id] ?: 0).toLong() + totalYield > Int.MAX_VALUE) return false
        val requirements = ingredientsFor(recipe)
        if (requirements.isEmpty()) return false
        val inventoryCounts = inventoryTokenCounts()
        val hasIngredients = requirements.all { (id, needed) -> availableForCraft(id).toLong() >= needed.toLong() * batch }
        if (!hasIngredients) return false
        return recipe.tools.all { tool ->
            val normalizedTool = normalizeToken(tool)
            normalizedTool.isNotBlank() && (inventoryCounts[normalizedTool] ?: 0) >= 1
        }
    }

    private fun normalizeToken(raw: String): String =
        raw.trim().lowercase().replace("[^a-z0-9]+".toRegex(), "")

    private fun inventoryTokenCounts(): Map<String, Int> {
        val inventoryCounts = mutableMapOf<String, Int>()
        inventoryService.state.value.forEach { entry ->
            val tokens = buildList {
                add(normalizeToken(entry.item.id))
                add(normalizeToken(entry.item.name))
                entry.item.aliases.forEach { add(normalizeToken(it)) }
            }.distinct()
            tokens.forEach { key ->
                inventoryCounts[key] = inventoryCounts.getOrDefault(key, 0) + entry.quantity
            }
        }
        return inventoryCounts
    }

    private fun matchingSchematicItemId(schematicId: String): String? {
        if (schematicId.isBlank()) return null
        return inventoryService.state.value.firstOrNull { entry ->
            entry.quantity > 0 && entry.item.effect?.learnSchematic.equals(schematicId, ignoreCase = true)
        }?.item?.id
    }

    fun learnSchematic(schematicId: String): Boolean {
        if (schematicId.isBlank()) return false
        if (schematicId in sessionStore.state.value.learnedSchematics) return false
        sessionStore.learnSchematic(schematicId)
        evaluateTinkeringMilestones()
        return true
    }

    fun isSchematicLearned(schematicId: String): Boolean =
        schematicId.isNotBlank() && (
            schematicId in sessionStore.state.value.learnedSchematics ||
                matchingSchematicItemId(schematicId) != null
            )

    fun craftTinkering(recipeId: String, batch: Int = 1): CraftingOutcome {
        val recipe = tinkeringRecipes.find { it.id == recipeId } ?: return CraftingOutcome.Failure("Unknown recipe")
        if (batch !in 1..5) return CraftingOutcome.Failure("Invalid batch size")
        if (batch > 1 && !isBatchableTinkering(recipe)) {
            return CraftingOutcome.Failure("${recipe.name} must be crafted one at a time.")
        }
        if (recipe.requiresSchematic && !isSchematicLearned(recipe.id)) {
            return CraftingOutcome.Failure("Find the ${recipe.name} schematic first.")
        }
        if (!canCraft(recipe, batch)) return CraftingOutcome.Failure("Missing components or tools")
        val requirements = ingredientsFor(recipe).mapValues { it.value * batch }
        if (!inventoryService.consumeItems(requirements)) return CraftingOutcome.Failure("Unable to consume components")
        sessionStore.learnSchematic(recipe.id)
        matchingSchematicItemId(recipe.id)?.let { blueprintId ->
            inventoryService.removeItem(blueprintId, 1)
        }
        val milestoneNotices = evaluateTinkeringMilestones()
        val extra = if (isBatchableTinkering(recipe) && isMasterMachinistUnlocked()) {
            (1..batch).count { Math.random() < 0.25 }
        } else 0
        val totalProduced = recipe.resultQuantity * batch + extra
        val addedId = addCraftedItem(recipe, batch, extra)
        // Keep session inventory in sync for downstream screens (inventory, save).
        sessionStore.setInventory(inventoryService.snapshot())
        val suffix = if (batch > 1 || extra > 0) " (x$totalProduced)" else ""
        val bonusNote = if (extra > 0) " Masterwork: +$extra extra." else ""
        val milestoneSuffix = if (milestoneNotices.isNotEmpty()) " ${milestoneNotices.joinToString(" ")}" else ""
        val message = recipe.successMessage ?: "Crafted ${recipe.name}"
        return CraftingOutcome.Success(addedId, "$message$suffix$bonusNote$milestoneSuffix", producedQuantity = totalProduced)
    }

    private val rawSalvageReturns: Map<String, Map<String, Int>> = mapOf(
        "armor_plate" to mapOf("scrap_metal" to 2, "ballistic_weave" to 1),
        "battery_pack" to mapOf("wiring_bundle" to 1),
        "power_cell" to mapOf("wiring_bundle" to 1, "scrap_metal" to 1),
        "old_boot" to mapOf("scrap_metal" to 1)
    )

    private fun derivedEquipmentSalvage(item: Item): Map<String, Int> {
        if (item.rarity?.equals("legendary", ignoreCase = true) == true) return emptyMap()
        val slot = (item.equipment?.slot ?: item.type).trim().lowercase()
        val category = when {
            slot == "weapon" || slot.startsWith("weapon_") -> "weapon"
            slot == "armor" || slot.startsWith("armor_") -> "armor"
            slot == "mod" -> "mod"
            slot == "accessory" -> "accessory"
            else -> return emptyMap()
        }
        val basis = minOf(item.value, item.buyPrice ?: item.value)
        if (basis <= 0) return emptyMap()
        val baseSalvage = when {
            basis < 90 -> mapOf("scrap_metal" to 1)
            basis < 220 -> when (category) {
                "armor" -> mapOf("ballistic_weave" to 1, "scrap_metal" to 1)
                else -> mapOf("scrap_metal" to 1, "wiring_bundle" to 1)
            }
            basis < 400 -> when (category) {
                "weapon" -> mapOf("circuit_board" to 1, "wiring_bundle" to 1)
                "armor" -> mapOf("ballistic_weave" to 1, "wiring_bundle" to 1)
                else -> mapOf("circuit_board" to 1, "scrap_metal" to 1)
            }
            else -> when (category) {
                "weapon" -> mapOf("nano_filament" to 1, "circuit_board" to 1)
                "armor" -> mapOf("nano_filament" to 1, "ballistic_weave" to 1)
                else -> mapOf("nano_filament" to 1, "wiring_bundle" to 1)
            }
        }
        return if (basis >= 90 && isMasterMachinistUnlocked()) {
            baseSalvage + ("scrap_metal" to ((baseSalvage["scrap_metal"] ?: 0) + 1))
        } else {
            baseSalvage
        }
    }

    fun salvageFor(itemId: String): Map<String, Int> {
        val item = inventoryService.catalogItem(itemId) ?: return emptyMap()
        val session = sessionStore.state.value
        val recipeSalvage = tinkeringRecipes.firstOrNull { it.result == item.id }?.salvage.orEmpty()
        val isCraftedTackle = (item.type.equals("fishing_rod", true) || item.type.equals("fishing_lure", true)) && recipeSalvage.isNotEmpty()
        if ((!isCraftedTackle && item.unsellable) || item.type.equals("quest", true) ||
            ((item.id in session.equippedItems.values || item.id in session.equippedWeapons.values || item.id in session.equippedArmors.values) && availableForCraft(item.id) <= 0)) return emptyMap()
        val salvage = recipeSalvage
            .ifEmpty { rawSalvageReturns[item.id].orEmpty() }
            .ifEmpty { derivedEquipmentSalvage(item) }
            .filterValues { it > 0 }
        if (salvage.isEmpty() || salvage.keys.any { inventoryService.catalogItem(it) == null }) return emptyMap()
        return salvage
    }

    fun isTinkeringDiscoveryRelevant(recipe: TinkeringRecipe): Boolean {
        if (recipe.requiresSchematic) return false
        val base = recipe.base?.takeIf { it.isNotBlank() } ?: return false
        return availableForCraft(base) > 0
    }

    fun availableForCraft(itemId: String): Int {
        val item = inventoryService.catalogItem(itemId) ?: return 0
        val session = sessionStore.state.value
        val equipped = session.equippedItems.values + session.equippedWeapons.values + session.equippedArmors.values
        return ((inventoryService.snapshot()[item.id] ?: 0) - equipped.count { it == item.id }).coerceAtLeast(0)
    }

    fun resultSummary(recipe: TinkeringRecipe): String {
        val item = inventoryService.catalogItem(recipe.result) ?: return "Unknown result"
        val eq = item.equipment
        val damageLine = if (eq?.damageMin != null && eq.damageMax != null && eq.damageMax > 0) {
            "Damage: ${eq.damageMin}–${eq.damageMax}"
        } else null
        val hpLine = eq?.hpBonus?.takeIf { it != 0 }?.let { "Max HP +$it" }
        val stats = listOfNotNull(
            hpLine,
            eq?.statMods.orEmpty().entries.joinToString(" · ") { (stat, value) ->
                MealRules.bonusLabel(stat, value)
            }.takeIf { it.isNotBlank() }
        ).joinToString(" · ").takeIf { it.isNotBlank() }
        val element = eq?.attackElement?.takeIf { it.isNotBlank() }?.let { "Attack element: $it" }
        val status = eq?.statusOnHit?.takeIf { it.isNotBlank() }?.let { statusId ->
            val pct = eq.statusChance?.toInt()?.let { " ($it%)" }.orEmpty()
            "On-hit status: $statusId$pct"
        }
        return listOfNotNull(
            recipe.description?.takeIf { recipe.category == "repair" },
            item.description,
            damageLine,
            stats,
            element,
            status,
            if (eq?.slot == "mod") "Equip in an unlocked weapon or armor modification slot." else null,
            if (eq?.slot == "mod") copySummary(item.id) else null,
            "Produces ${recipe.resultQuantity} item${if (recipe.resultQuantity == 1) "" else "s"}."
        ).joinToString("\n")
    }

    fun ingredientsFor(recipe: TinkeringRecipe): Map<String, Int> {
        if (recipe.ingredients.isNotEmpty()) {
            return recipe.ingredients
                .filterKeys { it.isNotBlank() }
                .mapValues { (_, qty) -> qty.coerceAtLeast(1) }
        }
        val requirements = mutableMapOf<String, Int>()
        recipe.base?.takeIf { it.isNotBlank() }?.let { base ->
            requirements[base] = requirements.getOrDefault(base, 0) + 1
        }
        recipe.components.forEach { component ->
            if (component.isNotBlank()) {
                requirements[component] = requirements.getOrDefault(component, 0) + 1
            }
        }
        return requirements
    }

    private fun addCraftedItem(recipe: TinkeringRecipe, batch: Int = 1, extra: Int = 0): String {
        // canCraft validates the catalog result and capacity before materials are consumed.
        val result = checkNotNull(inventoryService.catalogItem(recipe.result))
        inventoryService.addItem(result.id, recipe.resultQuantity * batch + extra)
        return result.id
    }

}

sealed interface CraftingOutcome {
    val itemId: String?
    val message: String?
    val audioCue: String?
    val fxId: String?

    data class Success(
        override val itemId: String,
        override val message: String?,
        override val audioCue: String? = null,
        override val fxId: String? = null,
        val producedQuantity: Int? = null
    ) : CraftingOutcome
    data class Failure(
        override val message: String,
        override val audioCue: String? = null,
        override val fxId: String? = null
    ) : CraftingOutcome {
        override val itemId: String? = null
    }
}
