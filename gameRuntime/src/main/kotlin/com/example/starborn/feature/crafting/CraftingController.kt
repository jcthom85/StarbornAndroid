package com.example.starborn.feature.crafting

import com.example.starborn.domain.crafting.CraftingOutcome
import com.example.starborn.domain.crafting.CraftingService
import com.example.starborn.domain.crafting.IngredientSource
import com.example.starborn.domain.crafting.MealRules
import com.example.starborn.domain.inventory.InventoryService
import com.example.starborn.domain.inventory.ModSlotComparison
import com.example.starborn.domain.inventory.ModEquipResult
import com.example.starborn.domain.inventory.ModLocation
import com.example.starborn.domain.model.TinkeringRecipe
import com.example.starborn.domain.session.GameSessionStore
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch



data class ProvisionGuideEntryUi(
    val id: String,
    val name: String,
    val category: String,
    val resultId: String,
    val canCook: Boolean,
    val snackOwned: Boolean,
    val effectHeadline: String,
    val ingredients: List<TinkeringRequirementStatus>
)

data class TinkeringUiState(
    val isLoading: Boolean = true,
    val lastMessage: String? = null,
    val baseItemIds: Set<String> = emptySet(),
    val componentOptions: Map<String, Set<String>> = emptyMap(),
    val schematicChoices: List<TinkeringItemChoice> = emptyList(),
    val filter: TinkeringFilter = TinkeringFilter.ALL,
    val learnedRecipes: List<TinkeringRecipeUi> = emptyList(),
    val lockedRecipes: List<TinkeringRecipeUi> = emptyList(),
    val bench: TinkeringBenchState = TinkeringBenchState(),
    val inventory: List<TinkeringItemChoice> = emptyList(),
    val scrapChoices: List<TinkeringItemChoice> = emptyList(),
    val isTutorialActive: Boolean = false,
    val tutorialStep: TinkeringTutorialStep? = null,
    val learnedSchematicCount: Int = 0,
    val totalSchematicCount: Int = 0,
    val isMasterMachinistUnlocked: Boolean = false,
    val discoveredHearths: Int = 0,
    val isSeasonedGalleyUnlocked: Boolean = false,
    val activeMealSummary: String? = null,
    val provisionGuide: List<ProvisionGuideEntryUi> = emptyList(),
    val undiscoveredProvisionCount: Int = 0,
    val finishedBuild: TinkeringBuildUi? = null
)

data class TinkeringBuildUi(
    val itemId: String,
    val name: String,
    val quantity: Int,
    val detail: String?,
    val comparisons: List<ModSlotComparison>,
    val cryoVentUnlocked: Boolean = false
)

data class TinkeringRecipeUi(
    val id: String,
    val name: String,
    val description: String?,
    val category: String,
    val method: String?,
    val base: String?,
    val components: List<String>,
    val ingredients: List<TinkeringRequirementStatus>,
    val resultId: String,
    val canCraft: Boolean,
    val learned: Boolean,
    val resultSummary: String = "",
    val requiresSchematic: Boolean = false,
    val discoveryHint: String? = null,
    val equipmentComparison: List<ModSlotComparison> = emptyList(),
    val isRelevantDiscovery: Boolean = false,
    val isNew: Boolean = false,
    val sharedCookingNotes: List<String> = emptyList(),
    val maxCraftableBatch: Int = if (canCraft) 1 else 0
)

data class TinkeringBenchState(
    val mainItemId: String? = null,
    val mainItemName: String? = null,
    val componentIds: List<String> = emptyList(),
    val componentNames: List<String> = emptyList(),
    val activeRecipeId: String? = null,
    val preview: TinkeringPreview? = null,
    val requirements: List<TinkeringRequirementStatus> = emptyList(),
    val canCraftSelection: Boolean = false,
    val prefilled: Boolean = false
)

data class TinkeringRequirementStatus(
    val label: String,
    val required: Int,
    val available: Int,
    val sources: List<IngredientSource> = emptyList()
)

data class TinkeringItemChoice(
    val id: String,
    val name: String,
    val description: String?,
    val quantity: Int,
    val salvage: List<String> = emptyList(),
    val spareQuantity: Int = quantity
)

data class TinkeringPreview(
    val recipeId: String,
    val name: String,
    val description: String?,
    val category: String,
    val method: String?,
    val resultId: String,
    val learned: Boolean,
    val resultSummary: String = "",
    val requiresSchematic: Boolean = false,
    val discoveryHint: String? = null,
    val equipmentComparison: List<ModSlotComparison> = emptyList(),
    val isRelevantDiscovery: Boolean = false,
    val isNew: Boolean = false,
    val isBatchable: Boolean = false,
    val sharedCookingNotes: List<String> = emptyList()
)

enum class TinkeringFilter { ALL, REPAIR, GEAR }

class CraftingController(
    private val craftingService: CraftingService,
    private val inventoryService: InventoryService,
    private val sessionStore: GameSessionStore,
    parentScope: kotlinx.coroutines.CoroutineScope
) : AutoCloseable {
    private val ownedJob = kotlinx.coroutines.SupervisorJob(parentScope.coroutineContext[kotlinx.coroutines.Job])
    val viewModelScope = kotlinx.coroutines.CoroutineScope(parentScope.coroutineContext + ownedJob)
    override fun close() { ownedJob.cancel() }


    private val _uiState = MutableStateFlow(TinkeringUiState())
    val uiState: StateFlow<TinkeringUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>()
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _craftResults = MutableSharedFlow<CraftingOutcome.Success>()
    val craftResults: SharedFlow<CraftingOutcome.Success> = _craftResults.asSharedFlow()

    private val _buildDismissed = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val buildDismissed: SharedFlow<String> = _buildDismissed.asSharedFlow()

    private var tutorialsEnabled: Boolean = true

    fun setTutorialsEnabled(enabled: Boolean) {
        if (tutorialsEnabled == enabled) return
        tutorialsEnabled = enabled
        refreshState()
    }

    init {
        refreshState()
        // A single quest reward may emit inventory, XP, party and milestone changes.
        // Let the emitting transaction finish before rebuilding every bench and recipe.
        viewModelScope.launch {
            inventoryService.state.combine(sessionStore.state) { _, _ -> Unit }.collect {
                kotlinx.coroutines.yield()
                refreshState()
            }
        }
    }

    private fun evaluateTutorialStep(bench: TinkeringBenchState): Pair<Boolean, TinkeringTutorialStep?> {
        if (!tutorialsEnabled) return false to null
        if (_uiState.value.finishedBuild?.itemId.equals("functional_cryo_inductor", ignoreCase = true)) {
            return false to null
        }
        val session = sessionStore.state.value
        val isTutorial = "ms_w1_mq01_workshop_briefed" in session.completedMilestones &&
            "ms_w1_mq01_cryo_repaired" !in session.completedMilestones
        val tutStep = if (isTutorial) {
            when {
                bench.mainItemId != "cryo_inductor" -> TinkeringTutorialStep.SLOT_BASE
                !bench.componentIds.contains("scrap_metal") -> TinkeringTutorialStep.SLOT_COMPONENT
                bench.canCraftSelection -> TinkeringTutorialStep.SYNTHESIZE
                else -> null
            }
        } else {
            null
        }
        return isTutorial to tutStep
    }

    private fun refreshState() {
        val learned = mutableListOf<TinkeringRecipeUi>()
        val locked = mutableListOf<TinkeringRecipeUi>()
        craftingService.tinkeringRecipes.forEach { recipe ->
            val learnedFlag = craftingService.isSchematicLearned(recipe.id)
            val ui = recipe.toUi(learnedFlag)
            if (learnedFlag) {
                learned.add(ui)
            } else {
                locked.add(ui)
            }
        }
        val inventoryChoices = inventoryService.state.value.map {
            TinkeringItemChoice(
                id = it.item.id,
                name = it.item.name,
                description = (listOfNotNull(it.item.description) + craftingService.usesFor(it.item.id)).joinToString("\n"),
                quantity = it.quantity,
                spareQuantity = craftingService.availableForCraft(it.item.id),
                salvage = craftingService.salvageFor(it.item.id).map { (id, count) ->
                    "${inventoryService.itemDisplayName(id)} x$count"
                }
            )
        }
        val scrapables = inventoryChoices.filter { it.salvage.isNotEmpty() }
        val accessibleRecipes = craftingService.tinkeringRecipes.filter {
            !it.requiresSchematic || craftingService.isSchematicLearned(it.id)
        }
        val ingredientIds = craftingService.tinkeringRecipes.flatMap { craftingService.ingredientsFor(it).keys }.toSet()
        val currentBench = rebuildBench(_uiState.value.bench)
        val (isTutorial, tutStep) = evaluateTutorialStep(currentBench)
        val session = sessionStore.state.value
        val chefs = craftingService.availableChefs()
        val selectedChef = session.mealChefId.takeIf { it in chefs } ?: chefs.firstOrNull()
        val discoveredCooking = craftingService.cookingRecipes.filter { craftingService.isRecipeDiscovered(it) }
        val hiddenCookingCount = (craftingService.cookingRecipes.size - discoveredCooking.size).coerceAtLeast(0)
        val guideEntries = discoveredCooking
            .sortedWith(
                compareByDescending<com.example.starborn.domain.model.CookingRecipe> { craftingService.canCook(it) }
                    .thenBy { it.category != "meal" }
                    .thenBy { it.name }
            )
            .map { recipe ->
                val snack = recipe.category == "snack"
                val snackOwned = snack && inventoryService.hasItem(recipe.result)
                val item = inventoryService.itemDetail(recipe.result)
                val headline = if (!snack && item != null) {
                    val hpPart = item.effect?.restoreHp?.let { "Restores $it HP · " }.orEmpty()
                    "${hpPart}Well-Fed: ${MealRules.summary(MealRules.buff(item, selectedChef))}"
                } else {
                    craftingService.mealEffects(recipe).lineSequence().drop(1).take(2).joinToString(" · ")
                        .ifBlank { recipe.description.orEmpty() }
                }
                ProvisionGuideEntryUi(
                    id = recipe.id,
                    name = recipe.name,
                    category = recipe.category,
                    resultId = recipe.result,
                    canCook = craftingService.canCook(recipe),
                    snackOwned = snackOwned,
                    effectHeadline = headline,
                    ingredients = recipe.ingredients.map { (ingId, qty) ->
                        TinkeringRequirementStatus(
                            label = inventoryService.itemDetail(ingId)?.name ?: ingId,
                            required = qty,
                            available = craftingService.availableForCraft(ingId)
                        )
                    }
                )
            }
        val activeMealLine = session.activeMealBuff?.takeIf { it.recipeName.isNotBlank() }?.let {
            "${it.recipeName} (${it.remainingEncounters}⚔ left) · ${MealRules.summary(it)}"
        }
        _uiState.update {
            it.copy(
                learnedRecipes = learned,
                lockedRecipes = locked,
                bench = currentBench,
                inventory = inventoryChoices.filter { it.id in ingredientIds },
                schematicChoices = inventoryChoices.filter { choice ->
                    inventoryService.catalogItem(choice.id)?.effect?.learnSchematic?.let {
                        !craftingService.isSchematicLearned(it)
                    } == true
                },
                baseItemIds = accessibleRecipes.mapNotNull { it.base }.toSet(),
                componentOptions = accessibleRecipes.filter { it.base != null }.groupBy { it.base!! }.mapValues { (_, recipes) ->
                    recipes.flatMap { craftingService.ingredientsFor(it).keys.filterNot { id -> id == it.base } }.toSet()
                },
                scrapChoices = scrapables,
                isLoading = false,
                isTutorialActive = isTutorial,
                tutorialStep = tutStep,
                learnedSchematicCount = learned.size,
                totalSchematicCount = craftingService.tinkeringRecipes.size,
                isMasterMachinistUnlocked = craftingService.isMasterMachinistUnlocked(),
                discoveredHearths = craftingService.discoveredHearthCount(),
                isSeasonedGalleyUnlocked = craftingService.isSeasonedGalleyUnlocked(),
                activeMealSummary = activeMealLine,
                provisionGuide = guideEntries,
                undiscoveredProvisionCount = hiddenCookingCount,
                finishedBuild = it.finishedBuild?.let { build ->
                    build.copy(comparisons = craftingService.equipmentComparison(build.itemId),
                        cryoVentUnlocked = "nova_cryo_vent" in sessionStore.state.value.unlockedSkills)
                }
            )
        }
    }

    private suspend fun publishMessage(message: String) {
        _uiState.update { it.copy(lastMessage = message) }
        _messages.emit(message)
    }

    fun dismissFeedback() {
        _uiState.update { it.copy(lastMessage = null) }
    }

    fun dismissBuild() {
        val dismissedItemId = _uiState.value.finishedBuild?.itemId
        _uiState.update { it.copy(finishedBuild = null, lastMessage = null) }
        if (!dismissedItemId.isNullOrBlank()) {
            _buildDismissed.tryEmit(dismissedItemId)
        }
    }

    fun equipBuiltMod(target: ModLocation, source: ModLocation? = null): ModEquipResult {
        val build = _uiState.value.finishedBuild ?: return ModEquipResult.Rejected("There is no completed build to equip.")
        val item = inventoryService.catalogItem(build.itemId) ?: return ModEquipResult.Rejected("Unknown mod.")
        return sessionStore.tryEquipMod(target, item, source)
    }

    fun learnFoundSchematic(itemId: String) {
        val item = inventoryService.catalogItem(itemId) ?: return
        val recipeId = item.effect?.learnSchematic ?: return
        if (craftingService.tinkeringRecipes.none { it.id == recipeId }) return
        if (recipeId in sessionStore.state.value.learnedSchematics || !inventoryService.hasItem(item.id)) return
        if (inventoryService.useItem(item.id) !is com.example.starborn.domain.inventory.ItemUseResult.LearnSchematic) return
        craftingService.learnSchematic(recipeId)
        sessionStore.setInventory(inventoryService.snapshot())
        viewModelScope.launch { publishMessage("Learned ${item.name.removePrefix("Schematic: ")}.") }
        refreshState()
    }

    fun craft(id: String, batch: Int = 1) {
        viewModelScope.launch {
            val outcome = craftingService.craftTinkering(id, batch)
            val message = when (outcome) {
                is CraftingOutcome.Success -> {
                    val recipe = craftingService.tinkeringRecipes.first { it.id == id }
                    val item = inventoryService.itemDetail(outcome.itemId)
                    val displayItem = item?.name ?: recipe.name
                    _uiState.update { current ->
                        current.copy(
                            bench = if (current.bench.activeRecipeId == id) TinkeringBenchState() else current.bench,
                            lastMessage = null,
                            finishedBuild = TinkeringBuildUi(
                                outcome.itemId, displayItem, outcome.producedQuantity ?: recipe.resultQuantity * batch,
                                if (recipe.category == "repair") recipe.description else item?.equipment?.passiveText ?: item?.description,
                                craftingService.equipmentComparison(outcome.itemId)
                            )
                        )
                    }
                    _craftResults.emit(outcome)
                    craftingService.learnSchematic(id)
                    sessionStore.setInventory(inventoryService.snapshot())
                    outcome.message ?: "Crafted $displayItem."
                }
                is CraftingOutcome.Failure -> outcome.message
            }
            publishMessage(message ?: "Crafting complete.")
            refreshState()
        }
    }

    fun craftFromBench(batch: Int = 1) {
        val bench = _uiState.value.bench
        val recipeId = bench.preview?.recipeId ?: bench.activeRecipeId
        if (recipeId == null) {
            viewModelScope.launch { publishMessage("Select an item and components to craft.") }
            return
        }
        craft(recipeId, batch)
    }

    fun markSchematicViewed(recipeId: String) {
        if (craftingService.isSchematicLearned(recipeId)) sessionStore.markSchematicViewed(recipeId)
    }

    fun autoFill(recipeId: String) {
        markSchematicViewed(recipeId)
        val recipe = craftingService.tinkeringRecipes.find { it.id == recipeId } ?: return
        val newBench = benchFromRecipe(recipe)
        val (isTut, step) = evaluateTutorialStep(newBench)
        _uiState.update { it.copy(bench = newBench, isTutorialActive = isTut, tutorialStep = step) }
    }

    fun autoFillBest() {
        val learnedRecipes = craftingService.tinkeringRecipes.filter { craftingService.isSchematicLearned(it.id) }
        val craftable = learnedRecipes.filter { craftingService.canCraft(it) }
        val preferredBase = _uiState.value.bench.mainItemId
        val match = if (preferredBase != null) {
            craftable.firstOrNull { it.base?.equals(preferredBase, ignoreCase = true) == true } ?: craftable.firstOrNull()
        } else {
            craftable.firstOrNull()
        }
        if (match != null) {
            val newBench = benchFromRecipe(match)
            val (isTut, step) = evaluateTutorialStep(newBench)
            _uiState.update { it.copy(bench = newBench, isTutorialActive = isTut, tutorialStep = step) }
        } else {
            viewModelScope.launch {
                publishMessage("No craftable schematics with current supplies.")
            }
        }
    }

    fun clearBench() {
        val emptyBench = TinkeringBenchState()
        val (isTut, step) = evaluateTutorialStep(emptyBench)
        _uiState.update { it.copy(bench = emptyBench, isTutorialActive = isTut, tutorialStep = step) }
    }

    fun setFilter(filter: TinkeringFilter) {
        _uiState.update { it.copy(filter = filter) }
    }

    fun setInitialFilter(filter: TinkeringFilter?) {
        if (filter == null) return
        _uiState.update { it.copy(filter = filter) }
    }

    fun selectMain(itemId: String?) {
        val bench = _uiState.value.bench.copy(
            prefilled = false,
            mainItemId = itemId,
            mainItemName = itemId?.let { inventoryService.itemDetail(it)?.name ?: it }
        )
        val rebuilt = rebuildBench(bench)
        val (isTut, step) = evaluateTutorialStep(rebuilt)
        _uiState.update { it.copy(bench = rebuilt, isTutorialActive = isTut, tutorialStep = step) }
    }

    fun selectComponent(slot: Int, itemId: String?) {
        val components = _uiState.value.bench.componentIds.toMutableList()
        while (components.size < 2) components.add("")
        components[slot] = itemId ?: ""
        val names = components.map { id ->
            id.takeIf { it.isNotBlank() }?.let { inventoryService.itemDetail(it)?.name ?: it } ?: ""
        }
        val bench = _uiState.value.bench.copy(
            prefilled = false,
            componentIds = components.map { it.takeIf { comp -> comp.isNotBlank() } ?: "" },
            componentNames = names
        )
        val rebuilt = rebuildBench(bench)
        val (isTut, step) = evaluateTutorialStep(rebuilt)
        _uiState.update { it.copy(bench = rebuilt, isTutorialActive = isTut, tutorialStep = step) }
    }

    fun scrap(itemId: String) {
        val displayName = inventoryService.itemDetail(itemId)?.name ?: itemId.replace('_', ' ')
        val salvage = craftingService.salvageFor(itemId)
        if (salvage.isEmpty()) {
            viewModelScope.launch { publishMessage("This item cannot be scrapped. Quest tools and equipped gear are protected.") }
            return
        }
        if (!inventoryService.hasItem(itemId, 1)) {
            viewModelScope.launch { publishMessage("You don't have $displayName.") }
            return
        }
        if (salvage.any { (id, count) ->
                (inventoryService.snapshot()[id] ?: 0).toLong() + count > Int.MAX_VALUE
            }) {
            viewModelScope.launch { publishMessage("There is no room for these salvage materials.") }
            return
        }
        val requirements = mapOf(itemId to 1)
        if (!inventoryService.consumeItems(requirements)) {
            viewModelScope.launch { publishMessage("Unable to scrap right now.") }
            return
        }
        salvage.forEach { (item, qty) ->
            inventoryService.addItem(item, qty)
        }
        sessionStore.setInventory(inventoryService.snapshot())
        viewModelScope.launch {
            publishMessage("Scrapped $displayName for parts.")
        }
        refreshState()
    }

    private fun benchFromRecipe(recipe: TinkeringRecipe): TinkeringBenchState {
        val requirements = requirementStatuses(recipe)
        val componentIds = craftingService.ingredientsFor(recipe)
            .keys
            .filterNot { ingredient -> recipe.base?.equals(ingredient, ignoreCase = true) == true }
            .take(2)
            .toList()
        return TinkeringBenchState(
            prefilled = true,
            mainItemId = recipe.base,
            mainItemName = recipe.base?.let { inventoryService.itemDetail(it)?.name ?: it },
            componentIds = componentIds,
            componentNames = componentIds.map { id -> inventoryService.itemDetail(id)?.name ?: id },
            activeRecipeId = recipe.id,
            preview = TinkeringPreview(
                recipeId = recipe.id,
                name = recipe.name,
                description = recipe.description,
                category = recipe.category,
                method = recipe.method,
                resultId = recipe.result,
                learned = craftingService.isSchematicLearned(recipe.id),
                resultSummary = craftingService.resultSummary(recipe),
                equipmentComparison = craftingService.equipmentComparison(recipe.result),
                requiresSchematic = recipe.requiresSchematic,
                discoveryHint = recipe.discoveryHint,
                isBatchable = craftingService.isBatchableTinkering(recipe),
                sharedCookingNotes = craftingService.sharedCookingNotes(recipe)
            ),
            requirements = requirements,
            canCraftSelection = craftingService.canCraft(recipe)
        )
    }

    private fun rebuildBench(current: TinkeringBenchState): TinkeringBenchState {
        val mainId = current.mainItemId?.takeIf { it.isNotBlank() }
        val componentSlots = current.componentIds.take(2)
        val components = componentSlots.filter { it.isNotBlank() }
        val recipe = craftingService.tinkeringRecipes.firstOrNull { it.id == current.activeRecipeId }
            ?.takeIf { loaded ->
                loaded.base == mainId && craftingService.ingredientsFor(loaded).keys
                    .filterNot { it == loaded.base }.take(2).toSet() == components.toSet()
            } ?: findMatchingRecipe(mainId, components)
        val requirements = recipe?.let { requirementStatuses(it) } ?: emptyList()
        val canCraft = recipe?.let { craftingService.canCraft(it) } ?: false
        val preview = recipe?.let {
            TinkeringPreview(
                recipeId = it.id,
                name = it.name,
                description = it.description,
                category = it.category,
                method = it.method,
                resultId = it.result,
                learned = craftingService.isSchematicLearned(it.id),
                resultSummary = craftingService.resultSummary(it),
                equipmentComparison = craftingService.equipmentComparison(it.result),
                requiresSchematic = it.requiresSchematic,
                discoveryHint = it.discoveryHint,
                isBatchable = craftingService.isBatchableTinkering(it),
                sharedCookingNotes = craftingService.sharedCookingNotes(it)
            )
        }
        val componentNames = componentSlots.map { id ->
            if (id.isBlank()) "" else inventoryService.itemDetail(id)?.name ?: id
        }
        return current.copy(
            mainItemId = mainId,
            mainItemName = mainId?.let { inventoryService.itemDetail(it)?.name ?: it },
            componentIds = componentSlots,
            componentNames = componentNames,
            activeRecipeId = recipe?.id,
            preview = preview,
            requirements = requirements,
            canCraftSelection = canCraft
        )
    }

    private fun findMatchingRecipe(mainId: String?, components: List<String>): TinkeringRecipe? {
        if (mainId == null) return null
        val mainKey = normalizeToken(mainId)
        val componentTypes = components.filter { it.isNotBlank() }.map { normalizeToken(it) }.toSet()
        return craftingService.tinkeringRecipes.firstOrNull { recipe ->
            val recipeMain = recipe.base?.let { normalizeToken(it) }
            val recipeComponents = craftingService.ingredientsFor(recipe)
                .filterKeys { ingredient -> recipe.base?.equals(ingredient, ignoreCase = true) != true }
                .mapKeys { (ingredient, _) -> normalizeToken(ingredient) }
            recipeMain == mainKey && componentTypes == recipeComponents.keys
        }
    }

    private fun countsEqual(a: Map<String, Int>, b: Map<String, Int>): Boolean {
        if (a.size != b.size) return false
        return a.all { (k, v) -> b[k] == v }
    }

    private fun normalizeToken(raw: String): String =
        raw.trim().lowercase().replace("[^a-z0-9]+".toRegex(), "")


    private fun requirementStatuses(
        recipe: TinkeringRecipe,
        showSources: Boolean = craftingService.isSchematicLearned(recipe.id)
    ): List<TinkeringRequirementStatus> {
        val ingredientStatuses = craftingService.ingredientsFor(recipe).map { (item, needed) ->
            val available = craftingService.availableForCraft(item)
            TinkeringRequirementStatus(
                label = inventoryService.itemDetail(item)?.name ?: item,
                required = needed,
                available = available,
                sources = if (showSources) craftingService.knownIngredientSources(item) else emptyList()
            )
        }
        val toolStatuses = recipe.tools.filter { it.isNotBlank() }.map { tool ->
            TinkeringRequirementStatus(
                label = "Tool: ${inventoryService.itemDetail(tool)?.name ?: tool}",
                required = 1,
                available = inventoryQuantity(tool).coerceAtMost(1),
                sources = if (showSources) craftingService.knownIngredientSources(tool) else emptyList()
            )
        }
        return ingredientStatuses + toolStatuses
    }

    private fun inventoryQuantity(idOrName: String): Int {
        val normalized = idOrName.trim()
        return inventoryService.state.value.firstOrNull { entry ->
            val idMatches = entry.item.id.equals(normalized, ignoreCase = true)
            val nameMatches = entry.item.name.equals(normalized, ignoreCase = true)
            val aliasMatches = entry.item.aliases.any { it.equals(normalized, ignoreCase = true) }
            idMatches || nameMatches || aliasMatches
        }?.quantity ?: 0
    }

    private fun TinkeringRecipe.toUi(learned: Boolean): TinkeringRecipeUi {
        val isRelevantDiscovery = craftingService.isTinkeringDiscoveryRelevant(this)
        val canCraft = craftingService.canCraft(this)
        val isBatchable = craftingService.isBatchableTinkering(this)
        val maxBatch = when {
            !canCraft -> 0
            isBatchable -> (5 downTo 2).firstOrNull { craftingService.canCraft(this, it) } ?: 1
            else -> 1
        }
        return TinkeringRecipeUi(
            id = id,
            name = name,
            description = (listOfNotNull(description) + craftingService.usesFor(result)).joinToString("\n"),
            category = category,
            method = method,
            base = base,
            components = components,
            ingredients = requirementStatuses(this, showSources = learned || category == "repair" && isRelevantDiscovery),
            resultId = result,
            canCraft = canCraft,
            learned = learned,
            resultSummary = craftingService.resultSummary(this),
            equipmentComparison = craftingService.equipmentComparison(result),
            requiresSchematic = requiresSchematic,
            discoveryHint = discoveryHint,
            isNew = learned && id !in sessionStore.state.value.viewedSchematics,
            isRelevantDiscovery = isRelevantDiscovery,
            sharedCookingNotes = craftingService.sharedCookingNotes(this),
            maxCraftableBatch = maxBatch
        )
    }

}

