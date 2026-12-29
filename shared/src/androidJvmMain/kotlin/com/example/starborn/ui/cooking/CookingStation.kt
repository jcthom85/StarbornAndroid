package com.example.starborn.ui.cooking

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.starborn.domain.crafting.*
import com.example.starborn.domain.inventory.InventoryService
import com.example.starborn.domain.inventory.ItemUseController
import com.example.starborn.domain.model.CookingRecipe
import com.example.starborn.domain.session.ActiveMealBuff
import com.example.starborn.ui.crafting.IngredientRequirementRow
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class PlatedDish(
    val title: String,
    val itemId: String,
    val packed: Int,
    val served: Boolean,
    val snack: Boolean,
    val meal: ActiveMealBuff?
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CookingStation(
    crafting: CraftingService,
    inventory: InventoryService,
    source: String?,
    onBack: () -> Unit,
    onPlayAudio: (String) -> Unit,
    onCookAndEat: (suspend (String, String?, Int, Boolean) -> ItemUseController.Result)?,
    highContrast: Boolean,
    largeTouchTargets: Boolean,
    desktop: Boolean,
    characterName: (String) -> String,
    itemArt: @Composable (String, Modifier) -> Unit,
    modifier: Modifier = Modifier,
    chefArt: @Composable (String, Modifier) -> Unit = { _, _ -> },
    handleBack: @Composable (Boolean, () -> Unit) -> Unit = { _, _ -> }
) {
    val inventoryState by inventory.state.collectAsState()
    val session by crafting.sessionState.collectAsState()
    val scope = rememberCoroutineScope()
    val focus = remember { FocusRequester() }
    val actionHeight = if (largeTouchTargets) 54.dp else 48.dp
    val colors = if (highContrast) CookingColors.HighContrast else CookingColors.Warm
    var category by rememberSaveable { mutableStateOf("meal") }
    var query by rememberSaveable { mutableStateOf("") }
    var readyOnly by rememberSaveable { mutableStateOf(false) }
    var selectedDishId by rememberSaveable { mutableStateOf<String?>(null) }
    var compactDetail by rememberSaveable { mutableStateOf(false) }
    var preferredRecipes by rememberSaveable { mutableStateOf(mapOf<String, String>()) }
    var batches by rememberSaveable { mutableStateOf(mapOf<String, Int>()) }
    var searchFocused by remember { mutableStateOf(false) }
    var showChefs by rememberSaveable { mutableStateOf(false) }
    var preparing by remember { mutableStateOf(false) }
    var confirming by remember { mutableStateOf<(() -> Unit)?>(null) }
    var comparison by remember { mutableStateOf<String?>(null) }
    var plated by remember { mutableStateOf<PlatedDish?>(null, neverEqualPolicy()) }
    var servingNumber by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }

    val chefs = crafting.availableChefs()
    val chef = session.mealChefId.takeIf { it in chefs } ?: chefs.firstOrNull()
    val knownDishes = remember(crafting, inventory, inventoryState, session, category, query) {
        crafting.knownCookingDishes(category, query, inventory::itemDisplayName)
    }
    val dishes = if (readyOnly) knownDishes.filter { dish -> dish.recipes.any { crafting.canCook(it) } } else knownDishes
    val selectedDish = knownDishes.firstOrNull { it.result == selectedDishId } ?: dishes.firstOrNull()

    fun select(dish: CookingDish, open: Boolean = true) {
        selectedDishId = dish.result
        compactDetail = open
        error = null
        plated = null
    }

    fun changeCategory(value: String) {
        category = value
        selectedDishId = null
        compactDetail = false
        error = null
        plated = null
    }

    fun batchFor(dish: CookingDish): Int =
        if (dish.category == "snack") 1 else batches[dish.result] ?: 1

    fun recipeFor(dish: CookingDish): CookingRecipe =
        dish.chooseRecipe(preferredRecipes[dish.result], batchFor(dish), crafting::canCook)

    fun reveal(dish: CookingDish, quantity: Int, served: Boolean) {
        error = null
        selectedDishId = dish.result
        compactDetail = true
        plated = PlatedDish(dish.title, dish.result, quantity - if (served) 1 else 0, served,
            dish.category == "snack", if (served) crafting.sessionState.value.activeMealBuff else null)
        servingNumber++
        onPlayAudio("cooking_sizzle")
    }

    fun fail(message: String?) {
        plated = null
        error = message ?: "Couldn't prepare that dish."
        onPlayAudio("error")
    }

    fun cook(dish: CookingDish, eat: Boolean = false) {
        if (preparing || confirming != null) return
        val recipe = recipeFor(dish)
        val batch = batchFor(dish)
        if (!crafting.canCook(recipe, batch)) return
        if (!eat) {
            when (val result = crafting.cookMeal(recipe.id, chef, batch)) {
                is CraftingOutcome.Success -> reveal(dish, result.producedQuantity ?: recipe.resultQuantity * batch, false)
                is CraftingOutcome.Failure -> fail(result.message)
            }
            return
        }
        val cookAndEat = onCookAndEat ?: return
        fun serve(replace: Boolean) {
            preparing = true
            scope.launch {
                try {
                    when (val result = cookAndEat(recipe.id, chef, batch, replace)) {
                        is ItemUseController.Result.Success ->
                            reveal(dish, result.cookedQuantity ?: recipe.resultQuantity * batch, true)
                        is ItemUseController.Result.Failure -> fail(result.message)
                    }
                } finally {
                    preparing = false
                }
            }
        }
        if (session.activeMealBuff == null) serve(false) else {
            comparison = crafting.mealComparison(recipe)
            confirming = { serve(true) }
        }
    }

    fun back() {
        if (compactDetail) {
            compactDetail = false
        } else {
            onBack()
        }
    }

    handleBack(compactDetail && !desktop) { back() }

    if (showChefs) {
        CookingChefPickerDialog(
            chefs = chefs,
            selectedChef = chef,
            characterName = characterName,
            chefArt = chefArt,
            actionHeight = actionHeight,
            colors = colors,
            onSelect = { id -> crafting.selectChef(id); showChefs = false },
            onDismiss = { showChefs = false }
        )
    }

    confirming?.let { confirm ->
        CookingReplaceMealDialog(
            comparisonText = comparison,
            actionHeight = actionHeight,
            colors = colors,
            onConfirm = { confirming = null; confirm() },
            onDismiss = { confirming = null }
        )
    }

    plated?.let { dish ->
        key(servingNumber) {
            CookingRevealDialog(
                dish = dish,
                colors = colors,
                actionHeight = actionHeight,
                itemArt = itemArt,
                onDismiss = { plated = null; error = null }
            )
        }
    }

    BoxWithConstraints(
        modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(colors.backgroundTop, colors.background))
        )
    ) {
        val wide = desktop && maxWidth >= 900.dp
        val showDetail = wide || compactDetail
        val keyboard = if (desktop) Modifier
            .focusRequester(focus)
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown || searchFocused || confirming != null || showChefs) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.C, Key.Enter -> selectedDish?.let { cook(it); true } ?: false
                    Key.E, Key.Two -> selectedDish?.takeIf { it.category == "meal" }?.let { cook(it, eat = true); true } ?: false
                    Key.Q, Key.LeftBracket, Key.RightBracket -> {
                        changeCategory(if (category == "meal") "snack" else "meal")
                        true
                    }
                    Key.DirectionUp, Key.DirectionDown -> {
                        if (dishes.isEmpty()) false else {
                            val step = if (event.key == Key.DirectionDown) 1 else -1
                            val current = dishes.indexOf(selectedDish).coerceAtLeast(0)
                            select(dishes[(current + step + dishes.size) % dishes.size], compactDetail)
                            true
                        }
                    }
                    Key.DirectionLeft, Key.DirectionRight -> {
                        if (chefs.isEmpty() || category != "meal") false else {
                            val step = if (event.key == Key.DirectionRight) 1 else -1
                            val current = chefs.indexOf(chef).coerceAtLeast(0)
                            crafting.selectChef(chefs[(current + step + chefs.size) % chefs.size])
                            true
                        }
                    }
                    Key.Escape -> { if (wide) onBack() else back(); true }
                    else -> false
                }
            }.focusable() else Modifier
        Column(
            Modifier.fillMaxSize().then(keyboard).safeDrawingPadding().imePadding().padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (desktop) LaunchedEffect(focus) { focus.requestFocus() }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { if (wide) onBack() else back() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack,
                        if (compactDetail && !wide) "Back to dishes" else "Back to exploration", tint = colors.text)
                }
                Text(source ?: "Cooking", color = colors.ember, style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (category == "meal" && chef != null) {
                    OutlinedButton(
                        onClick = { showChefs = true },
                        modifier = Modifier.heightIn(min = actionHeight),
                        border = BorderStroke(1.dp, colors.controlBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.text)
                    ) {
                        chefArt(chef, Modifier.size(28.dp).testTag("cooking-chef-portrait-$chef"))
                        Text("Chef · ${characterName(chef)}", color = colors.text)
                    }
                }
            }
            if (category == "meal") {
                val meal = session.activeMealBuff
                Text(
                    if (meal == null) "Eat before battle for a party bonus."
                    else "${meal.recipeName} · ${battleCount(meal.remainingEncounters)} left",
                    modifier = Modifier.padding(horizontal = 8.dp),
                    color = colors.muted, style = MaterialTheme.typography.bodyMedium
                )
            }
            Row(
                Modifier.weight(1f).fillMaxWidth().then(if (wide) Modifier.testTag("station-side-by-side-panes") else Modifier),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (wide || !showDetail) {
                    Column(
                        Modifier.weight(if (wide) 0.82f else 1f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CookingChip(category == "meal", { changeCategory("meal") }, { Text("Meals") },
                                modifier = Modifier.heightIn(min = actionHeight), colors = colors)
                            CookingChip(category == "snack", { changeCategory("snack") }, { Text("Combat Snacks") },
                                modifier = Modifier.heightIn(min = actionHeight), colors = colors)
                        }
                        if (category == "snack") {
                            Text("Equip once. Reuse the ability in combat.", color = colors.muted, style = MaterialTheme.typography.bodySmall)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(query, { query = it }, Modifier.weight(1f)
                                .onFocusChanged { searchFocused = it.hasFocus },
                                singleLine = true, label = { Text("Find a dish") },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = colors.text, unfocusedTextColor = colors.text,
                                    focusedLabelColor = colors.ember, unfocusedLabelColor = colors.muted,
                                    focusedBorderColor = colors.ember, unfocusedBorderColor = colors.controlBorder,
                                    focusedContainerColor = colors.panel, unfocusedContainerColor = colors.panel,
                                    cursorColor = colors.ember,
                                    selectionColors = TextSelectionColors(colors.ember, colors.selected)
                                ))
                            CookingChip(readyOnly, { readyOnly = !readyOnly }, { Text("Ready") },
                                modifier = Modifier.heightIn(min = actionHeight), colors = colors)
                        }
                        LazyColumn(Modifier.weight(1f).fillMaxWidth().testTag("cooking-recipes"),
                            verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (dishes.isEmpty()) item {
                                Text(
                                    when {
                                        query.isNotBlank() -> "No known dishes match that search."
                                        readyOnly -> "Nothing ready yet. Clear the Ready filter to browse your dishes."
                                        else -> "Discover combat snacks as you visit cookfires."
                                    },
                                    color = colors.muted, modifier = Modifier.padding(10.dp)
                                )
                            }
                            items(dishes, key = { it.result }) { dish ->
                                val ready = dish.recipes.any { crafting.canCook(it) }
                                val owned = dish.category == "snack" && inventory.hasItem(dish.result)
                                val active = wide && selectedDish?.result == dish.result
                                Surface(
                                    onClick = { select(dish, !wide); if (desktop) focus.requestFocus() },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) colors.selected else colors.panel,
                                    border = BorderStroke(1.dp, if (active) colors.ember else colors.border),
                                    modifier = Modifier.fillMaxWidth().testTag("cooking-select-${dish.result}")
                                ) {
                                    Row(Modifier.padding(8.dp).heightIn(min = actionHeight), verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        itemArt(dish.result, Modifier.size(52.dp))
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(dish.title, color = colors.text, fontWeight = FontWeight.Bold)
                                            Text(cookingDishBenefit(inventory.itemDetail(dish.result), dish.category),
                                                color = colors.muted, style = MaterialTheme.typography.bodySmall)
                                        }
                                        Text(
                                            if (owned) "Owned" else if (ready) "Ready" else "Missing",
                                            color = if (ready) colors.ready else colors.muted,
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(end = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (showDetail) {
                    selectedDish?.let { dish ->
                        key(dish.result) {
                            val recipe = recipeFor(dish)
                            val batch = batchFor(dish)
                            CookingDishPane(
                                dish, recipe, batch, crafting, inventory, actionHeight, colors,
                                preparing, plated?.takeIf { it.itemId == dish.result }, servingNumber, error, itemArt,
                                modifier = Modifier.weight(1f).fillMaxHeight()
                                    .testTag(if (wide) "cooking-recipe-details" else "cooking-compact-detail"),
                                allowEating = onCookAndEat != null,
                                onRecipe = { preferredRecipes = preferredRecipes + (dish.result to it); error = null },
                                onBatch = { batches = batches + (dish.result to it); error = null },
                                onCook = { cook(dish) }, onCookAndEat = { cook(dish, eat = true) },
                                onDismissResult = { plated = null; error = null }
                            )
                        }
                    } ?: Text("Choose a known dish.", color = colors.muted, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CookingDishPane(
    dish: CookingDish,
    recipe: CookingRecipe,
    batch: Int,
    crafting: CraftingService,
    inventory: InventoryService,
    actionHeight: androidx.compose.ui.unit.Dp,
    colors: CookingColors,
    preparing: Boolean,
    plated: PlatedDish?,
    servingNumber: Int,
    error: String?,
    itemArt: @Composable (String, Modifier) -> Unit,
    modifier: Modifier,
    allowEating: Boolean,
    onRecipe: (String) -> Unit,
    onBatch: (Int) -> Unit,
    onCook: () -> Unit,
    onCookAndEat: () -> Unit,
    onDismissResult: () -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var expandedIngredient by rememberSaveable(recipe.id) { mutableStateOf<String?>(null) }
    val snack = dish.category == "snack"
    val ready = crafting.canCook(recipe, batch)
    val canCook = ready && !preparing
    val owned = snack && inventory.hasItem(dish.result)
    val portions = recipe.resultQuantity * batch
    Surface(modifier, shape = RoundedCornerShape(16.dp), color = colors.panel, border = BorderStroke(1.dp, colors.border)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        Modifier.size(88.dp).background(Brush.radialGradient(listOf(colors.glow, Color.Transparent))),
                        contentAlignment = Alignment.Center
                    ) {
                        itemArt(dish.result, Modifier.fillMaxSize().testTag("cooking-detail-icon-${dish.result}"))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(dish.title, color = colors.text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(cookingDishBenefit(inventory.itemDetail(dish.result), dish.category), color = colors.ember)
                        Text(if (snack) "Reusable combat ability" else "Eat for a ${MealRules.BATTLES}-battle party bonus",
                            color = colors.muted, style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (dish.recipes.size > 1) {
                    Text("Choose ingredients", color = colors.text, style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        dish.recipes.forEach { option ->
                            val label = dish.ingredientOptionLabel(option, inventory::itemDisplayName)
                            val optionReady = crafting.canCook(option, batch)
                            CookingChip(
                                selected = recipe.id == option.id,
                                onClick = { onRecipe(option.id) },
                                label = { Text(if (optionReady) "$label ✓" else label) },
                                modifier = Modifier.heightIn(min = actionHeight).testTag("cooking-option-${option.id}"),
                                colors = colors
                            )
                        }
                    }
                }
                Text("Ingredients", color = colors.text, style = MaterialTheme.typography.titleSmall)
                recipe.ingredients.forEach { (id, quantity) ->
                    val have = crafting.availableForCraft(id)
                    val need = quantity * batch
                    key(id) {
                        IngredientRequirementRow(
                            label = inventory.itemDisplayName(id),
                            available = have,
                            required = need,
                            sources = if (have < need) crafting.knownIngredientSources(id) else emptyList(),
                            expanded = expandedIngredient == id,
                            onToggle = { expandedIngredient = id.takeUnless { expandedIngredient == it } },
                            accent = colors.ember,
                            colors = colors.ingredients,
                            art = { itemArt(id, Modifier.size(30.dp).testTag("cooking-ingredient-icon-$id")) }
                        )
                    }
                }
                if (!snack) {
                    Text("Batches · $portions ${if (portions == 1) "portion" else "portions"}",
                        color = colors.text, style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (1..5).forEach { amount ->
                            CookingChip(batch == amount, { onBatch(amount) }, { Text("×$amount") },
                                modifier = Modifier.heightIn(min = actionHeight), colors = colors)
                        }
                    }
                }
                TextButton(onClick = { expanded = !expanded }) {
                    Text(if (expanded) "Hide details" else "Recipe details", color = colors.ember)
                }
                if (expanded) {
                    recipe.description?.let { Text(it, color = colors.muted) }
                    Text(crafting.mealEffects(recipe), color = colors.text, style = MaterialTheme.typography.bodySmall)
                    if (!snack) {
                        crafting.mealComparison(recipe)?.let { Text(it, color = colors.muted, style = MaterialTheme.typography.bodySmall) }
                        Text("Bonus portion chance · ${crafting.masterworkPercent()}% per batch",
                            color = colors.muted, style = MaterialTheme.typography.bodySmall)
                        Text(
                            if (crafting.isSeasonedGalleyUnlocked()) "Seasoned Galley"
                            else "Seasoned Galley · ${crafting.discoveredHearthCount()}/${CraftingService.SEASONED_GALLEY_HEARTHS} hearths",
                            color = colors.muted, style = MaterialTheme.typography.bodySmall
                        )
                    }
                    crafting.sharedIngredientNotes(recipe).forEach {
                        Text(it, color = colors.muted, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (error != null) Text(error, color = colors.missing, style = MaterialTheme.typography.bodySmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onCook, enabled = canCook, modifier = Modifier.heightIn(min = actionHeight).testTag("cook-${recipe.id}"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.action, contentColor = colors.actionText,
                        disabledContainerColor = colors.disabled, disabledContentColor = colors.disabledText
                    )
                ) {
                    Text(
                        when {
                            owned -> "Already owned"
                            snack -> "Make snack"
                            portions > 1 -> "Cook ×$portions"
                            else -> "Cook"
                        }
                    )
                }
                if (!snack && allowEating) OutlinedButton(
                    onCookAndEat, enabled = canCook, modifier = Modifier.heightIn(min = actionHeight),
                    border = BorderStroke(1.dp, if (canCook) colors.controlBorder else colors.border),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.text, disabledContentColor = colors.disabledText)
                ) {
                    Text("Cook & eat")
                }
            }
        }
    }
}

private val HearthGold = Color(0xFFF7D488)
private val HearthAmber = Color(0xFFFFA84C)
private val HearthCream = Color(0xFFFDF3D7)
private val HearthMint = Color(0xFF72E8B2)

@Composable
private fun HearthModalContainer(
    accent: Color,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        shadowElevation = 20.dp,
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.52f)),
        modifier = modifier.widthIn(max = 440.dp).fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xF81E1519),
                            Color(0xFA110D13),
                            Color(0xFC0A080E)
                        )
                    )
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, accent, HearthGold, accent, Color.Transparent)
                        )
                    )
            )
            content()
        }
    }
}

@Composable
private fun HearthPrimaryButton(
    label: String,
    onClick: () -> Unit,
    actionHeight: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(13.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.32f)),
        modifier = modifier.heightIn(min = actionHeight)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(HearthGold, Color(0xFFD99538))))
                .padding(vertical = 13.dp, horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = Color(0xFF1A1106),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            )
        }
    }
}

@Composable
private fun CookingChefPickerDialog(
    chefs: List<String>,
    selectedChef: String?,
    characterName: (String) -> String,
    chefArt: @Composable (String, Modifier) -> Unit,
    actionHeight: androidx.compose.ui.unit.Dp,
    colors: CookingColors,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        HearthModalContainer(accent = colors.ember) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "GALLEY CHEF",
                        color = HearthAmber,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.6.sp
                        )
                    )
                    Text(
                        text = "Who’s cooking?",
                        color = HearthCream,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp
                        )
                    )
                    Text(
                        text = "Each crew member adds a passive bonus to meals.",
                        color = colors.muted,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    chefs.forEach { id ->
                        val active = id == selectedChef
                        Surface(
                            onClick = { onSelect(id) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) Color(0xFF2B1D16).copy(alpha = 0.94f) else Color(0xFF15121B).copy(alpha = 0.88f),
                            border = BorderStroke(
                                width = if (active) 1.5.dp else 1.dp,
                                color = if (active) HearthGold.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.14f)
                            ),
                            modifier = Modifier.fillMaxWidth().heightIn(min = actionHeight)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFF0A0D16),
                                    border = BorderStroke(1.dp, (if (active) HearthGold else HearthAmber).copy(alpha = 0.45f)),
                                    modifier = Modifier.size(52.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(3.dp)) {
                                        chefArt(id, Modifier.fillMaxSize().testTag("cooking-chef-portrait-$id"))
                                    }
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = characterName(id),
                                        color = HearthCream,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = MealRules.chefDescription(id),
                                        color = if (active) HearthGold else colors.muted,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                if (active) {
                                    Surface(
                                        shape = CircleShape,
                                        color = HearthGold.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, HearthGold.copy(alpha = 0.65f))
                                    ) {
                                        Text(
                                            text = "ACTIVE",
                                            color = HearthGold,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
                                                letterSpacing = 1.sp
                                            ),
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HearthAmber.copy(alpha = 0.48f)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = actionHeight)
                ) {
                    Text("Close", color = HearthCream, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun CookingReplaceMealDialog(
    comparisonText: String?,
    actionHeight: androidx.compose.ui.unit.Dp,
    colors: CookingColors,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val lines = remember(comparisonText) {
        comparisonText.orEmpty().lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
    }
    Dialog(onDismissRequest = onDismiss) {
        HearthModalContainer(accent = colors.ember) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "ACTIVE MEAL",
                        color = HearthAmber,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.6.sp
                        )
                    )
                    Text(
                        text = "Replace your active meal?",
                        color = HearthCream,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 21.sp
                        )
                    )
                    Text(
                        text = "Eating now replaces your current Well-Fed bonus.",
                        color = colors.muted,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                if (lines.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF0E0C14).copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, HearthAmber.copy(alpha = 0.34f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            lines.forEachIndexed { index, line ->
                                if (index > 0) {
                                    HorizontalDivider(color = HearthAmber.copy(alpha = 0.22f))
                                }
                                Text(
                                    text = line,
                                    color = if (index == lines.lastIndex && lines.size > 1) HearthMint else HearthCream,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = if (index == lines.lastIndex) FontWeight.SemiBold else FontWeight.Normal,
                                        lineHeight = 19.sp
                                    )
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        modifier = Modifier.weight(1f).heightIn(min = actionHeight)
                    ) {
                        Text("Cancel", color = HearthCream, fontWeight = FontWeight.SemiBold)
                    }
                    HearthPrimaryButton(
                        label = "Replace meal",
                        onClick = onConfirm,
                        actionHeight = actionHeight,
                        modifier = Modifier.weight(1.25f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CookingRevealDialog(
    dish: PlatedDish,
    colors: CookingColors,
    actionHeight: androidx.compose.ui.unit.Dp,
    itemArt: @Composable (String, Modifier) -> Unit,
    onDismiss: () -> Unit
) {
    val quantity = dish.packed + if (dish.served) 1 else 0
    val eyebrow = when {
        dish.snack -> "SNACK CRAFTED"
        dish.served -> "SERVED TO PARTY"
        else -> "MEAL READY"
    }
    val detail = when {
        dish.snack -> "Equip in a Snack slot"
        !dish.served -> "Packed for later"
        dish.packed > 0 -> "1 served · ${dish.packed} packed"
        else -> "Served to the party"
    }

    Dialog(onDismissRequest = onDismiss) {
        HearthModalContainer(
            accent = colors.ember,
            modifier = Modifier.testTag("cooking-result")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 540.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = HearthAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, HearthAmber.copy(alpha = 0.48f))
                ) {
                    Text(
                        text = eyebrow,
                        color = HearthGold,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp
                        ),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }

                HearthDishPedestal(
                    itemId = dish.itemId,
                    showSteam = !dish.snack,
                    itemArt = itemArt
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = dish.title + if (quantity > 1) " ×$quantity" else "",
                        color = HearthCream,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            letterSpacing = 0.3.sp
                        ),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = detail,
                        color = colors.muted,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                }

                dish.meal?.let { activeMeal ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF1E1512).copy(alpha = 0.90f),
                        border = BorderStroke(1.dp, HearthAmber.copy(alpha = 0.42f))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color.Transparent, HearthAmber, HearthGold, Color.Transparent)
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "✦ WELL-FED BONUS · ${battleCount(activeMeal.remainingEncounters).uppercase()}",
                                    color = HearthGold,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.4.sp
                                    ),
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = MealRules.summary(activeMeal),
                                    color = HearthCream,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                        lineHeight = 19.sp
                                    ),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))
                HearthPrimaryButton(
                    label = "Done",
                    onClick = onDismiss,
                    actionHeight = actionHeight,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun HearthDishPedestal(
    itemId: String,
    showSteam: Boolean,
    itemArt: @Composable (String, Modifier) -> Unit
) {
    val popScale = remember(itemId) { Animatable(0.70f) }
    val burstProgress = remember(itemId) { Animatable(0f) }
    LaunchedEffect(itemId) {
        launch {
            popScale.animateTo(
                1f,
                spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow)
            )
        }
        launch {
            burstProgress.animateTo(1f, tween(540, easing = FastOutSlowInEasing))
        }
    }

    val infinite = rememberInfiniteTransition(label = "hearthDishMagic")
    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing)),
        label = "hearthOrbit"
    )
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing)),
        label = "hearthPhase"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            tween(2100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hearthPulse"
    )
    val density = LocalDensity.current
    val bobPx = with(density) { (sin(phase * 2f * PI.toFloat()) * 3.dp.toPx()) }

    Box(
        modifier = Modifier.size(160.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            val maxR = size.minDimension * 0.5f

            // 1. Warm breathing hearth aura
            val glowR = maxR * 0.96f * pulse
            drawCircle(
                brush = Brush.radialGradient(
                    0f to HearthGold.copy(alpha = 0.34f),
                    0.44f to HearthAmber.copy(alpha = 0.20f),
                    0.80f to HearthAmber.copy(alpha = 0.05f),
                    1f to Color.Transparent,
                    center = center,
                    radius = glowR.coerceAtLeast(1f)
                ),
                radius = glowR,
                center = center
            )

            // 2. Soft rotating warm starburst rays
            val rayCount = 8
            val rayBaseRad = orbitAngle * (PI.toFloat() / 180f)
            for (i in 0 until rayCount) {
                val angle = rayBaseRad + i * (2f * PI.toFloat() / rayCount)
                val halfSpread = if (i % 2 == 0) 0.11f else 0.07f
                val innerR = maxR * 0.20f
                val outerR = maxR * (if (i % 2 == 0) 0.90f else 0.70f) * (0.94f + 0.06f * pulse)
                val rayPath = Path().apply {
                    moveTo(center.x + cos(angle - halfSpread) * innerR, center.y + sin(angle - halfSpread) * innerR)
                    lineTo(center.x + cos(angle) * outerR, center.y + sin(angle) * outerR)
                    lineTo(center.x + cos(angle + halfSpread) * innerR, center.y + sin(angle + halfSpread) * innerR)
                    close()
                }
                drawPath(
                    path = rayPath,
                    brush = Brush.radialGradient(
                        0f to HearthGold.copy(alpha = if (i % 2 == 0) 0.24f else 0.15f),
                        0.75f to HearthAmber.copy(alpha = 0.06f),
                        1f to Color.Transparent,
                        center = center,
                        radius = outerR.coerceAtLeast(1f)
                    )
                )
            }

            // 3. Subtle circular ember frame + dark plate disc
            val outerRingR = maxR * 0.74f
            drawCircle(
                color = HearthAmber.copy(alpha = 0.32f),
                radius = outerRingR,
                center = center,
                style = Stroke(
                    width = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 8f), orbitAngle * 0.6f)
                )
            )
            val discR = maxR * 0.56f
            drawCircle(
                brush = Brush.radialGradient(
                    0f to Color(0xFF231816).copy(alpha = 0.92f),
                    0.78f to Color(0xFF100C12).copy(alpha = 0.95f),
                    1f to Color(0xFF0A080D).copy(alpha = 0.65f),
                    center = center,
                    radius = discR.coerceAtLeast(1f)
                ),
                radius = discR,
                center = center
            )
            drawCircle(
                color = HearthGold.copy(alpha = 0.36f),
                radius = discR,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            // 4. Rising warm ember/spice star-motes
            for (i in 0 until 8) {
                val t = (phase + i * 0.143f) % 1f
                val lifeAlpha = sin(t * PI.toFloat()).coerceIn(0f, 1f)
                val spreadX = ((i * 41 % 100) / 100f - 0.5f) * size.width * 0.74f
                val driftX = sin((t * 2f + i) * PI.toFloat()) * 3.5.dp.toPx()
                val mx = center.x + spreadX + driftX
                val my = center.y + maxR * 0.54f - t * maxR * 1.18f
                val r = (if (i % 3 == 0) 3.4.dp else 2.3.dp).toPx() * (0.65f + 0.35f * lifeAlpha)
                val moteColor = if (i % 2 == 0) HearthGold else HearthAmber
                val star = Path().apply {
                    moveTo(mx, my - r)
                    lineTo(mx + r * 0.38f, my - r * 0.38f)
                    lineTo(mx + r, my)
                    lineTo(mx + r * 0.38f, my + r * 0.38f)
                    lineTo(mx, my + r)
                    lineTo(mx - r * 0.38f, my + r * 0.38f)
                    lineTo(mx - r, my)
                    lineTo(mx - r * 0.38f, my - r * 0.38f)
                    close()
                }
                drawPath(star, color = moteColor.copy(alpha = 0.85f * lifeAlpha))
            }

            // 5. One-shot warm entrance shockwave ring
            val bp = burstProgress.value
            if (bp in 0.01f..0.99f) {
                val waveR = maxR * (0.34f + 0.62f * bp)
                val waveAlpha = (1f - bp) * (1f - bp) * 0.74f
                drawCircle(
                    color = HearthGold.copy(alpha = waveAlpha),
                    radius = waveR,
                    center = center,
                    style = Stroke(width = (2.8.dp * (1f - bp * 0.65f)).toPx(), cap = StrokeCap.Round)
                )
            }
        }

        // Floating dish art
        Box(
            modifier = Modifier
                .size(88.dp)
                .graphicsLayer {
                    scaleX = popScale.value
                    scaleY = popScale.value
                    translationY = bobPx
                },
            contentAlignment = Alignment.Center
        ) {
            itemArt(itemId, Modifier.fillMaxSize())
        }

        // Gentle curling warm steam rising above hot meals
        if (showSteam) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width * 0.5f, size.height * 0.5f)
                for (trail in 0..2) {
                    val t = (phase + trail * 0.33f) % 1f
                    val fade = sin(t * PI.toFloat()).coerceIn(0f, 1f) * 0.56f
                    val baseX = center.x + (trail - 1) * 14.dp.toPx()
                    val startY = center.y - 18.dp.toPx() - t * 18.dp.toPx()
                    val hSpan = 26.dp.toPx()
                    val sway = sin((t * 2f + trail) * PI.toFloat()) * 6.dp.toPx()
                    val path = Path().apply {
                        moveTo(baseX, startY)
                        cubicTo(
                            baseX + sway, startY - hSpan * 0.35f,
                            baseX - sway, startY - hSpan * 0.72f,
                            baseX + sway * 0.35f, startY - hSpan
                        )
                    }
                    drawPath(
                        path = path,
                        color = HearthCream.copy(alpha = fade),
                        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
        }
    }
}

@Composable
private fun CookingChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier,
    colors: CookingColors
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier = modifier,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = colors.panel, labelColor = colors.muted,
            selectedContainerColor = colors.selected, selectedLabelColor = colors.text
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true, selected = selected,
            borderColor = colors.controlBorder, selectedBorderColor = colors.ember
        )
    )
}

private fun battleCount(count: Int): String = "$count ${if (count == 1) "battle" else "battles"}"
