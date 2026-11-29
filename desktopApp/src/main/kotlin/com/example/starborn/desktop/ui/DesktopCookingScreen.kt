package com.example.starborn.desktop.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollbarStyle
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.starborn.desktop.DesktopAppServices
import com.example.starborn.desktop.hasCue
import com.example.starborn.domain.crafting.CraftingOutcome
import com.example.starborn.domain.crafting.CraftingService
import com.example.starborn.domain.crafting.MealRules
import com.example.starborn.domain.inventory.InventoryService
import com.example.starborn.domain.inventory.ItemUseController
import com.example.starborn.domain.model.CookingRecipe
import com.example.starborn.feature.exploration.ui.menu.FieldMenuDesign
import kotlinx.coroutines.launch

private fun formatDesktopChefName(raw: String, resolver: (String) -> String): String {
    val resolved = resolver(raw)
    if (!resolved.equals(raw, ignoreCase = false)) return resolved
    return when (raw.lowercase()) {
        "gh0st" -> "Gh0st"
        else -> raw.replaceFirstChar { it.uppercase() }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DesktopCookingScreen(
    craftingService: CraftingService,
    inventoryService: InventoryService,
    source: String?,
    onBack: () -> Unit,
    onPlayAudio: (String) -> Unit = {},
    onCookAndEat: (suspend (String, String?, Int, Boolean) -> ItemUseController.Result)? = null,
    modifier: Modifier = Modifier,
    highContrastMode: Boolean = false,
    largeTouchTargets: Boolean = false,
    characterName: (String) -> String = { it },
    services: DesktopAppServices? = null
) {
    val inventory by inventoryService.state.collectAsState()
    val session by craftingService.sessionState.collectAsState()
    val scope = rememberCoroutineScope()
    var category by rememberSaveable { mutableStateOf("meal") }
    var query by rememberSaveable { mutableStateOf("") }
    var readyOnly by rememberSaveable { mutableStateOf(false) }
    var showAllRecipes by rememberSaveable { mutableStateOf(false) }
    var feedback by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingMeal by remember { mutableStateOf<(() -> Unit)?>(null) }
    var preparing by remember { mutableStateOf(false) }
    DisposableEffect(services) {
        val music = if (services != null && services.audioDriver.hasCue("music_cooking_kitchen")) {
            services.audioRouter.temporaryMusic("music_cooking_kitchen").also {
                services.audioDriver.executeAll(it.enter)
            }
        } else null
        onDispose {
            music?.let { services?.audioDriver?.executeAll(it.restore()) }
        }
    }
    val popupSettings = LocalExplorationSettings.current.copy(
        highContrastMode = highContrastMode,
        largeTouchTargets = largeTouchTargets
    )
    val chefs = craftingService.availableChefs()
    val selectedChef = session.mealChefId.takeIf { it in chefs } ?: chefs.firstOrNull()
    val text = FieldMenuDesign.text
    val muted = if (highContrastMode) text else FieldMenuDesign.textMuted
    val orange = FieldMenuDesign.ember
    val actionHeight = if (largeTouchTargets) 56.dp else 48.dp
    val allCategoryRecipes = remember(inventory, session, category, query, readyOnly) {
        craftingService.cookingRecipes.filter {
            it.category == category && it.name.contains(query.trim(), true) && (!readyOnly || craftingService.canCook(it))
        }.sortedWith(
            compareByDescending<CookingRecipe> { craftingService.canCook(it) }
                .thenByDescending { craftingService.isRecipeRelevant(it) }
        )
    }
    val recipes = remember(allCategoryRecipes, query, showAllRecipes, readyOnly) {
        if (query.isNotBlank() || showAllRecipes || readyOnly) {
            allCategoryRecipes
        } else {
            val relevant = allCategoryRecipes.filter { craftingService.isRecipeRelevant(it) }
            relevant.ifEmpty { allCategoryRecipes }
        }
    }
    val hiddenCount = (allCategoryRecipes.size - recipes.size).coerceAtLeast(0)

    var selectedRecipeId by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedRecipe = recipes.firstOrNull { it.id == selectedRecipeId } ?: recipes.firstOrNull()
    LaunchedEffect(selectedRecipe?.id) {
        if (selectedRecipeId == null) selectedRecipeId = selectedRecipe?.id
    }
    var batchAmounts by rememberSaveable { mutableStateOf(mapOf<String, Int>()) }

    CompositionLocalProvider(LocalExplorationSettings provides popupSettings) {
        pendingMeal?.let { action ->
            val comparison = selectedRecipe?.let { craftingService.mealComparison(it) }
            val promptBody = listOfNotNull(
                "Cook and eat one portion. This replaces your current meal bonus; extra portions stay in inventory.",
                comparison
            ).joinToString("\n\n")
            DesktopExplorationModal(
                promptBody,
                { pendingMeal = null },
                title = "Replace your active meal?"
            ) {
                Row(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { pendingMeal = null }) { Text("Cancel") }
                    Button(onClick = { pendingMeal = null; action() }) { Text("Replace meal") }
                }
            }
        }
        feedback?.let { message ->
            DesktopExplorationModal(
                message,
                { feedback = null },
                title = source ?: "Cooking",
                eyebrow = "At the cookfire"
            ) {
                TextButton(
                    onClick = { feedback = null },
                    modifier = Modifier.heightIn(min = if (largeTouchTargets) 56.dp else 48.dp)
                ) { Text("Done") }
            }
        }
    }

    @Composable
    fun RecipeDetails(recipe: CookingRecipe) {
        val batch = batchAmounts[recipe.id] ?: 1
        val snack = recipe.category == "snack"
        val discovered = craftingService.isRecipeDiscovered(recipe)
        val owned = snack && inventory.any { it.item.id == recipe.result && it.quantity > 0 }
        val resultItem = remember(recipe.result, inventory) { inventoryService.itemDetail(recipe.result) }
        CookingPanel(highContrastMode, accent = orange) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (services != null && discovered) {
                    DesktopMenuItemArt(
                        services = services,
                        item = resultItem,
                        modifier = Modifier.size(52.dp).testTag("cooking-detail-icon-${recipe.id}"),
                        slot = recipe.category
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(recipe.name, color = text, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(
                        if (snack) "Combat Snack Ability" else "Well-Fed Party Meal",
                        color = orange,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
            if (!discovered) {
                Text("Recipe undiscovered", color = orange, style = MaterialTheme.typography.labelLarge)
                Text(recipe.discoveryHint ?: "Find its cooking station.", color = muted, style = MaterialTheme.typography.bodySmall)
            } else {
                recipe.description?.let { Text(it, color = muted, style = MaterialTheme.typography.bodySmall) }
                Text(craftingService.mealEffects(recipe), color = orange, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium))
                if (session.activeMealBuff != null) craftingService.mealComparison(recipe)?.let { Text(it, color = text, style = MaterialTheme.typography.bodySmall) }
                Text(
                    if (snack) "Creates one equippable snack"
                    else "Yield: ${recipe.resultQuantity * batch} portions · ${craftingService.masterworkPercent()}% bonus-portion chance per batch unit",
                    color = muted,
                    style = MaterialTheme.typography.labelMedium
                )
                if (!snack) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1, 2, 3, 5).forEach { amount ->
                            OutlinedButton(
                                onClick = { batchAmounts = batchAmounts + (recipe.id to amount) },
                                modifier = Modifier.desktopPointerHover().heightIn(min = actionHeight),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (batch == amount) FieldMenuDesign.cookingActionFill else Color.Transparent
                                ),
                                border = BorderStroke(1.dp, if (batch == amount) orange else muted)
                            ) { Text("×$amount", color = text) }
                        }
                    }
                }
                Text("Ingredients consumed", color = text, style = MaterialTheme.typography.labelLarge)
                recipe.ingredients.forEach { (id, quantity) ->
                    val required = quantity * if (snack) 1 else batch
                    val available = craftingService.availableForCraft(id)
                    val ingItem = inventoryService.itemDetail(id)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (services != null) {
                            DesktopMenuItemArt(
                                services = services,
                                item = ingItem,
                                modifier = Modifier.size(28.dp).testTag("cooking-ingredient-icon-$id"),
                                slot = "ingredient"
                            )
                        }
                        Text(
                            "${inventoryService.itemDisplayName(id)} · $available/$required",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (available >= required) muted else Color(0xFFFFAA90)
                        )
                    }
                }
                craftingService.sharedIngredientNotes(recipe).forEach { note ->
                    Text(note, color = muted, style = MaterialTheme.typography.labelMedium)
                }
                val canCook = craftingService.canCook(recipe, if (snack) 1 else batch)
                if (!snack && onCookAndEat != null) {
                    fun prepare(replace: Boolean) {
                        preparing = true
                        scope.launch {
                            try {
                                val result = onCookAndEat(recipe.id, selectedChef, batch, replace)
                                val message = when (result) {
                                    is ItemUseController.Result.Success -> {
                                        onPlayAudio("cooking_sizzle")
                                        result.message
                                    }
                                    is ItemUseController.Result.Failure -> {
                                        onPlayAudio("error")
                                        result.message
                                    }
                                }
                                feedback = message
                            } finally { preparing = false }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            if (session.activeMealBuff != null) pendingMeal = { prepare(true) }
                            else prepare(false)
                        },
                        enabled = canCook && !preparing,
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = FieldMenuDesign.cookingActionFill, contentColor = text),
                        border = BorderStroke(1.dp, if (canCook) orange.copy(alpha = 0.65f) else muted.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth().desktopPointerHover(canCook && !preparing).heightIn(min = actionHeight)
                    ) {
                        Text("Cook and eat one portion")
                    }
                }
                Button(
                    onClick = {
                        val outcome = craftingService.cookMeal(recipe.id, selectedChef, if (snack) 1 else batch)
                        feedback = outcome.message
                        onPlayAudio(if (outcome is CraftingOutcome.Success) "cooking_sizzle" else "error")
                    },
                    enabled = canCook && !preparing,
                    modifier = Modifier.testTag("cook-${recipe.id}").fillMaxWidth().desktopPointerHover(canCook).heightIn(min = actionHeight),
                    colors = ButtonDefaults.buttonColors(containerColor = orange, contentColor = FieldMenuDesign.shell)
                ) {
                    Text(
                        if (owned) "Already owned · equip from Items"
                        else if (snack) "Craft snack"
                        else "Cook ${recipe.resultQuantity * batch} portions",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    @Composable
    fun RecipeBrowser(paneModifier: Modifier, expanded: Boolean) {
        val browserState = rememberLazyListState()
        Box(paneModifier) {
            LazyColumn(
                state = browserState,
                modifier = Modifier.fillMaxSize().padding(end = 10.dp).testTag("cooking-recipe-browser"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack, modifier = Modifier.size(actionHeight).desktopPointerHover()) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back to exploration", tint = text)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(source ?: "Cooking", color = orange, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                            val masteryBadge = if (craftingService.isSeasonedGalleyUnlocked()) {
                                "Seasoned Galley (25% Masterwork)"
                            } else {
                                "Hearths ${craftingService.discoveredHearthCount()}/${CraftingService.SEASONED_GALLEY_HEARTHS}"
                            }
                            Text("$masteryBadge · [C] Cook · [E] Cook & Eat", color = muted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                item {
                    CookingPanel(highContrastMode, accent = orange) {
                        Text("Current meal", color = text, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        session.activeMealBuff?.let { meal ->
                            Text("${meal.recipeName} · ${meal.remainingEncounters} battles left", color = orange, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                            Text(MealRules.summary(meal), color = muted, style = MaterialTheme.typography.bodySmall)
                        } ?: Text(
                            if (onCookAndEat != null) "No active meal. Cook and eat now, or use a prepared portion from Items before combat."
                            else "No active meal. Eat a prepared portion from Items before combat.",
                            color = muted,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text("One party meal at a time. A new meal replaces the previous bonus. Victories and escapes spend one battle.", color = muted, style = MaterialTheme.typography.bodySmall)
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("meal" to "Meals", "snack" to "Snacks").forEach { (id, label) ->
                            OutlinedButton(
                                onClick = { category = id },
                                modifier = Modifier.weight(1f).desktopPointerHover().heightIn(min = actionHeight),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (category == id) FieldMenuDesign.cookingActionFill else Color.Transparent,
                                    contentColor = if (category == id) orange else muted
                                ),
                                border = BorderStroke(1.dp, if (category == id) orange else muted)
                            ) { Text(label, fontWeight = if (category == id) FontWeight.Bold else FontWeight.Normal) }
                        }
                    }
                }
                if (category == "meal") item {
                    CookingPanel(highContrastMode, accent = orange) {
                        Text("Serving companion", color = text, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text(
                            "This companion adds a party bonus when you eat a meal before combat. Cook stores portions; Cook and eat activates the meal and keeps any extra portions.",
                            color = muted,
                            style = MaterialTheme.typography.bodySmall
                        )
                        chefs.chunked(2).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                row.forEach { id ->
                                    val active = selectedChef == id
                                    OutlinedButton(
                                        onClick = { craftingService.selectChef(id) },
                                        modifier = Modifier.weight(1f).desktopPointerHover().heightIn(min = actionHeight),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = if (active) FieldMenuDesign.cookingActionFill else Color.Transparent
                                        ),
                                        border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) orange else muted)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            if (services != null) {
                                                val happyPath = "images/characters/emotes/${id}_happy.png"
                                                val fallbackPath = "images/characters/${id}_portrait.png"
                                                val portraitPath = if (hasDesktopAsset(happyPath, services.assetProvider)) happyPath else fallbackPath
                                                Box(
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(Color(0xFF0C121A))
                                                        .border(1.dp, if (active) orange.copy(alpha = 0.7f) else muted.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                                        .testTag("cooking-chef-portrait-$id")
                                                ) {
                                                    Image(
                                                        painter = rememberDesktopAssetPainter(portraitPath, services.assetProvider),
                                                        contentDescription = null,
                                                        modifier = Modifier.matchParentSize(),
                                                        contentScale = ContentScale.Crop
                                                    )
                                                }
                                            }
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                                                Text(formatDesktopChefName(id, characterName), color = if (active) orange else text, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                                                Text(MealRules.chefDescription(id), color = if (active) text else muted, style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                } else item {
                    Text(
                        "Craft one to obtain an equippable snack. Its combat ability uses a cooldown and does not consume portions. Already-owned snacks do not need to be crafted again.",
                        color = muted,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                item {
                    OutlinedTextField(query, { query = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Find a recipe") })
                    Row(Modifier.fillMaxWidth().heightIn(min = actionHeight), verticalAlignment = Alignment.CenterVertically) {
                        Text("Can cook", Modifier.weight(1f), color = text, style = MaterialTheme.typography.bodySmall)
                        Switch(readyOnly, { readyOnly = it })
                    }
                }
                if (recipes.isEmpty()) item {
                    Text("No recipes match. Try another category, search, or filter.", color = muted, style = MaterialTheme.typography.bodySmall)
                }
                items(recipes, key = { it.id }) { recipe ->
                    if (expanded) RecipeDetails(recipe) else {
                        val discovered = craftingService.isRecipeDiscovered(recipe)
                        val resultItem = inventoryService.itemDetail(recipe.result)
                        val snack = recipe.category == "snack"
                        val owned = snack && inventory.any { it.item.id == recipe.result && it.quantity > 0 }
                        val canCookRow = craftingService.canCook(recipe)
                        val missingCount = recipe.ingredients.count { (id, qty) -> craftingService.availableForCraft(id) < qty }
                        val badgeLabel = when {
                            !discovered -> "LOCKED"
                            owned -> "OWNED"
                            canCookRow -> "READY"
                            else -> "MISSING ${missingCount.coerceAtLeast(1)}"
                        }
                        val badgeColor = when {
                            !discovered -> FieldMenuDesign.gold
                            owned -> FieldMenuDesign.cyan
                            canCookRow -> FieldMenuDesign.mint
                            else -> FieldMenuDesign.coral
                        }
                        Surface(
                            onClick = { selectedRecipeId = recipe.id },
                            modifier = Modifier.fillMaxWidth().desktopPointerHover().testTag("cooking-select-${recipe.id}"),
                            color = if (selectedRecipe?.id == recipe.id) FieldMenuDesign.cookingActionFill else FieldMenuDesign.panel,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                if (selectedRecipe?.id == recipe.id) 1.4.dp else 1.dp,
                                when {
                                    selectedRecipe?.id == recipe.id -> orange
                                    canCookRow -> FieldMenuDesign.mint.copy(alpha = 0.45f)
                                    else -> FieldMenuDesign.border
                                }
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (services != null && discovered) {
                                        DesktopMenuItemArt(
                                            services = services,
                                            item = resultItem,
                                            modifier = Modifier.size(42.dp).testTag("cooking-recipe-icon-${recipe.id}"),
                                            slot = recipe.category
                                        )
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                recipe.name,
                                                color = text,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                modifier = Modifier.weight(1f, fill = false),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = badgeColor.copy(alpha = 0.15f),
                                                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.55f))
                                            ) {
                                                Text(
                                                    badgeLabel,
                                                    color = badgeColor,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            when {
                                                !discovered -> recipe.discoveryHint ?: "Undiscovered"
                                                owned -> "Already owned - equip from Items"
                                                canCookRow -> "Ready for one batch"
                                                else -> "Missing ingredients"
                                            },
                                            color = if (canCookRow) orange else muted,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                        if (discovered) {
                                            val summary = if (recipe.category == "meal" && resultItem != null)
                                                MealRules.summary(MealRules.buff(resultItem, selectedChef)) else recipe.description.orEmpty()
                                            Text(summary, color = muted, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                                if (discovered) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        recipe.ingredients.forEach { (id, quantity) ->
                                            val avail = craftingService.availableForCraft(id)
                                            val enough = avail >= quantity
                                            val chipColor = if (enough) FieldMenuDesign.mint else FieldMenuDesign.coral
                                            Surface(
                                                color = FieldMenuDesign.deepCard,
                                                shape = RoundedCornerShape(6.dp),
                                                border = BorderStroke(1.dp, chipColor.copy(alpha = if (enough) 0.35f else 0.65f))
                                            ) {
                                                Text(
                                                    "${inventoryService.itemDisplayName(id)} $avail/$quantity" + if (enough) " ✓" else "",
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (enough) text else FieldMenuDesign.coral
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (query.isBlank() && !readyOnly && (hiddenCount > 0 || showAllRecipes)) {
                    item {
                        OutlinedButton(
                            onClick = { showAllRecipes = !showAllRecipes },
                            modifier = Modifier.fillMaxWidth().desktopPointerHover().heightIn(min = actionHeight),
                            border = BorderStroke(1.dp, muted)
                        ) {
                            Text(
                                text = if (showAllRecipes) "Show relevant recipes only"
                                else "Show all ${allCategoryRecipes.size} recipes ($hiddenCount more from other sectors & waters)",
                                color = text
                            )
                        }
                    }
                }
            }
            VerticalScrollbar(
                adapter = rememberScrollbarAdapter(browserState),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(6.dp),
                style = ScrollbarStyle(16.dp, 5.dp, RoundedCornerShape(3.dp), 150, orange.copy(alpha = 0.28f), orange.copy(alpha = 0.72f))
            )
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize().onKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown || event.isAltPressed || event.isCtrlPressed || event.isMetaPressed) {
                false
            } else when (event.key) {
                Key.LeftBracket, Key.RightBracket, Key.Q -> {
                    category = if (category == "meal") "snack" else "meal"
                    selectedRecipeId = null
                    true
                }
                Key.DirectionLeft, Key.DirectionRight -> {
                    if (chefs.isNotEmpty() && category == "meal") {
                        val step = if (event.key == Key.DirectionLeft) -1 else 1
                        val cur = chefs.indexOf(selectedChef).coerceAtLeast(0)
                        craftingService.selectChef(chefs[(cur + step + chefs.size) % chefs.size])
                        true
                    } else false
                }
                Key.DirectionUp, Key.DirectionDown -> {
                    if (recipes.isNotEmpty()) {
                        val step = if (event.key == Key.DirectionUp) -1 else 1
                        val cur = recipes.indexOfFirst { it.id == selectedRecipe?.id }.coerceAtLeast(0)
                        selectedRecipeId = recipes[(cur + step + recipes.size) % recipes.size].id
                        true
                    } else false
                }
                Key.C, Key.Enter -> {
                    when {
                        pendingMeal != null -> {
                            val confirm = pendingMeal
                            pendingMeal = null
                            confirm?.invoke()
                            true
                        }
                        feedback != null -> {
                            feedback = null
                            true
                        }
                        else -> {
                            val target = selectedRecipe
                            if (!preparing && target != null) {
                                val batch = if (target.category == "snack") 1 else (batchAmounts[target.id] ?: 1)
                                if (craftingService.canCook(target, batch)) {
                                    val outcome = craftingService.cookMeal(target.id, selectedChef, batch)
                                    feedback = outcome.message
                                    onPlayAudio(if (outcome is CraftingOutcome.Success) "cooking_sizzle" else "error")
                                    true
                                } else false
                            } else false
                        }
                    }
                }
                Key.E, Key.Two -> {
                    val target = selectedRecipe
                    if (pendingMeal == null && feedback == null && !preparing && target != null &&
                        target.category == "meal" && onCookAndEat != null
                    ) {
                        val batch = batchAmounts[target.id] ?: 1
                        if (craftingService.canCook(target, batch)) {
                            fun prepareShortcut(replace: Boolean) {
                                preparing = true
                                scope.launch {
                                    try {
                                        val result = onCookAndEat(target.id, selectedChef, batch, replace)
                                        feedback = when (result) {
                                            is ItemUseController.Result.Success -> {
                                                onPlayAudio("cooking_sizzle")
                                                result.message
                                            }
                                            is ItemUseController.Result.Failure -> {
                                                onPlayAudio("error")
                                                result.message
                                            }
                                        }
                                    } finally { preparing = false }
                                }
                            }
                            if (session.activeMealBuff != null) pendingMeal = { prepareShortcut(true) }
                            else prepareShortcut(false)
                            true
                        } else false
                    } else false
                }
                Key.Escape -> {
                    when {
                        pendingMeal != null -> pendingMeal = null
                        feedback != null -> feedback = null
                        else -> onBack()
                    }
                    true
                }
                else -> false
            }
        },
        containerColor = FieldMenuDesign.shell,
        snackbarHost = {}
    ) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding)) {
            if (maxWidth >= 900.dp) {
                val detailState = rememberLazyListState()
                DesktopStationPanes(
                    Modifier.padding(16.dp),
                    primary = { paneModifier -> RecipeBrowser(paneModifier, expanded = false) },
                    detail = { paneModifier ->
                        Box(paneModifier) {
                            LazyColumn(
                                state = detailState,
                                modifier = Modifier.fillMaxSize().padding(end = 10.dp).testTag("cooking-recipe-details"),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                selectedRecipe?.let { recipe -> item(key = recipe.id) { RecipeDetails(recipe) } }
                                    ?: item { Text("Choose a recipe from the list.", color = muted) }
                            }
                            VerticalScrollbar(
                                adapter = rememberScrollbarAdapter(detailState),
                                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(6.dp),
                                style = ScrollbarStyle(16.dp, 5.dp, RoundedCornerShape(3.dp), 150, orange.copy(alpha = 0.28f), orange.copy(alpha = 0.72f))
                            )
                        }
                    }
                )
            } else RecipeBrowser(Modifier.fillMaxSize(), expanded = true)
        }
    }
}

@Composable
private fun CookingPanel(highContrast: Boolean, accent: Color, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        Modifier.fillMaxWidth(),
        color = FieldMenuDesign.panel,
        shape = RoundedCornerShape(12.dp),
        border = if (highContrast) BorderStroke(1.dp, FieldMenuDesign.border) else BorderStroke(1.dp, accent.copy(alpha = 0.22f))
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}
