package com.example.starborn.feature.exploration.ui.tabs

import com.example.starborn.ui.crafting.TinkeringIngredientRows

import com.example.starborn.ui.tinkering.TinkeringBuildReveal
import com.example.starborn.ui.tinkering.TinkeringJobs
import com.example.starborn.ui.components.maestroTag

import com.example.starborn.feature.crafting.ui.ModComparisonPanel

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.*
import androidx.compose.ui.zIndex
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.feature.exploration.ui.menu.LocalModernFieldMenu
import com.example.starborn.feature.exploration.ui.menu.FieldMenuDesign
import com.example.starborn.R
import com.example.starborn.domain.crafting.CraftingOutcome
import com.example.starborn.feature.crafting.CraftingViewModel
import com.example.starborn.feature.crafting.TinkeringBenchState
import com.example.starborn.feature.crafting.TinkeringFilter
import com.example.starborn.feature.crafting.TinkeringItemChoice
import com.example.starborn.feature.crafting.TinkeringRecipeUi
import com.example.starborn.feature.crafting.TinkeringRequirementStatus
import com.example.starborn.feature.crafting.TinkeringTutorialStep
import com.example.starborn.feature.crafting.matchesTinkeringFilter
import com.example.starborn.feature.exploration.ui.menu.LocalFieldMenuLargeTargets
import com.example.starborn.feature.exploration.ui.menu.LocalFieldMenuHighContrast
import com.example.starborn.feature.exploration.ui.MenuSectionCard
import com.example.starborn.feature.exploration.ui.components.rememberItemIconPainter
import kotlinx.coroutines.flow.collect

enum class TinkerTabMode { WORKBENCH, SCHEMATICS, SCRAP, GUIDE }
enum class ActiveBenchSlot { BASE, COMPONENT_1, COMPONENT_2 }

val LocalTinkeringMusicSession = staticCompositionLocalOf<(() -> (() -> Unit))?> { null }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TinkerTabContent(
    craftingViewModel: CraftingViewModel,
    accentColor: Color,
    borderColor: Color,
    onTutorialStepChanged: ((TinkeringTutorialStep) -> Unit)? = null,
    onPlayAudio: (String) -> Unit = {},
    fishingJournal: List<com.example.starborn.domain.fishing.FishingJournalEntry> = emptyList(),
    onCrafted: (CraftingOutcome.Success) -> Unit = {}
) {
    val state by craftingViewModel.uiState.collectAsState()
    var mode by rememberSaveable { mutableStateOf(TinkerTabMode.WORKBENCH) }
    var manual by rememberSaveable { mutableStateOf(false) }
    var focusedRecipeId by rememberSaveable { mutableStateOf<String?>(null) }
    var activeSlot by remember { mutableStateOf(ActiveBenchSlot.BASE) }
    val shownTutorialSteps = remember { mutableSetOf<TinkeringTutorialStep>() }
    val musicSession = LocalTinkeringMusicSession.current
    val latestOnCrafted by rememberUpdatedState(onCrafted)
    val controls = remember { BringIntoViewRequester() }
    LaunchedEffect(mode, manual, focusedRecipeId) {
        withFrameNanos { }
        controls.bringIntoView()
    }

    DisposableEffect(musicSession) {
        val restore = musicSession?.invoke()
        onDispose { restore?.invoke() }
    }

    LaunchedEffect(state.bench.mainItemId, state.bench.componentIds) {
        if (state.bench.mainItemId == null && state.bench.componentIds.none { it.isNotBlank() }) {
            activeSlot = ActiveBenchSlot.BASE
        }
    }

    LaunchedEffect(state.isTutorialActive, state.tutorialStep) {
        if (state.isTutorialActive) {
            val step = state.tutorialStep
            if (step != null && !shownTutorialSteps.contains(step)) {
                shownTutorialSteps.add(step)
                onTutorialStepChanged?.invoke(step)
            }
        }
    }

    LaunchedEffect(craftingViewModel) {
        craftingViewModel.craftResults.collect {
            onPlayAudio("tinkering_ratchet")
            latestOnCrafted(it)
        }
    }
    LaunchedEffect(craftingViewModel) {
        craftingViewModel.messages.collect { message ->
            when {
                message.startsWith("Scrapped ") -> onPlayAudio("tinkering_wrench")
                message.startsWith("Learned ") -> onPlayAudio("confirm")
                message.startsWith("Unknown ") ||
                    message.startsWith("Learn the ") ||
                    message.startsWith("Find the ") ||
                    message.startsWith("Missing ") ||
                    message.startsWith("Unable ") ||
                    message.startsWith("Select ") ||
                    message.startsWith("No craftable") ||
                    message.startsWith("This item cannot") ||
                    message.startsWith("You don't have") ||
                    message.startsWith("There is no room") -> onPlayAudio("error")
            }
        }
    }

    MenuSectionCard(
        title = "Tinkering",
        accentColor = accentColor,
        borderColor = borderColor
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Mode Sub-Tab Toggles
            TinkerModeToggle(
                current = mode,
                onSelect = { mode = it },
                accentColor = accentColor,
                borderColor = borderColor,
                modifier = Modifier.bringIntoViewRequester(controls)
            )
            if (state.totalSchematicCount > 0 && mode == TinkerTabMode.SCHEMATICS) {
                Text(
                    text = if (state.isMasterMachinistUnlocked) {
                        "Master Machinist (${state.learnedSchematicCount}/${state.totalSchematicCount} schematics) · +25% Gadget Masterwork · +1 Scrap"
                    } else {
                        "Schematics Learned: ${state.learnedSchematicCount}/${state.totalSchematicCount} · Master Machinist at ${com.example.starborn.domain.crafting.CraftingService.MASTER_MACHINIST_SCHEMATICS}"
                    },
                    color = if (state.isMasterMachinistUnlocked) FieldMenuDesign.mint else FieldMenuDesign.textMuted,
                    style = MaterialTheme.typography.labelSmall
                )
            }

            state.finishedBuild?.let { build ->
                TinkeringBuildReveal(build, craftingViewModel.runtime::dismissBuild, craftingViewModel.runtime::equipBuiltMod, onPlayAudio) { id, artModifier ->
                    Image(rememberItemIconPainter(id, fallbackType = "component"), null, artModifier)
                }
            }
            state.lastMessage?.takeIf { state.finishedBuild == null }?.let { message ->
                Surface(color = FieldMenuDesign.elevatedPanel, shape = RoundedCornerShape(12.dp)) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(message, Modifier.weight(1f).maestroTag("crafting-feedback").semantics { liveRegion = LiveRegionMode.Polite },
                            color = FieldMenuDesign.text, style = MaterialTheme.typography.bodySmall)
                        IconButton(onClick = craftingViewModel::dismissFeedback) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss crafting message", tint = FieldMenuDesign.textMuted)
                        }
                    }
                }
            }
            if (state.schematicChoices.isNotEmpty() && mode == TinkerTabMode.WORKBENCH && !state.isTutorialActive) {
                TextButton(
                    onClick = { mode = TinkerTabMode.SCHEMATICS },
                    modifier = Modifier.heightIn(min = if (LocalFieldMenuLargeTargets.current) 56.dp else 48.dp)
                ) { Text("Learn schematics · ${state.schematicChoices.size}", color = FieldMenuDesign.cyan) }
            }
            if (state.schematicChoices.isNotEmpty() && mode == TinkerTabMode.SCHEMATICS) {
                Surface(color = FieldMenuDesign.elevatedPanel, shape = RoundedCornerShape(12.dp)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Found schematics", color = FieldMenuDesign.text, style = MaterialTheme.typography.titleSmall)
                        Text("Learn a schematic to unlock its recipe. This consumes the blueprint, not its crafting materials.",
                            color = if (LocalFieldMenuHighContrast.current) FieldMenuDesign.text else FieldMenuDesign.textMuted,
                            style = MaterialTheme.typography.bodySmall)
                        state.schematicChoices.forEach { item ->
                            OutlinedButton(onClick = { craftingViewModel.learnFoundSchematic(item.id) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = if (LocalFieldMenuLargeTargets.current) 56.dp else 48.dp)) {
                                Text("Learn ${item.name.removePrefix("Schematic: ")}")
                            }
                        }
                    }
                }
            }
            if (state.isLoading) {
                Text("Loading schematics…", color = FieldMenuDesign.textMuted)
            } else when (mode) {
                TinkerTabMode.WORKBENCH -> {
                    TinkeringJobs(
                        state = state,
                        manual = manual,
                        onToggleManual = { manual = !manual },
                        onCraft = craftingViewModel::craft,
                        focusedRecipeId = focusedRecipeId,
                        onClearFocus = { focusedRecipeId = null },
                        onLoadAssembly = { recipeId ->
                            craftingViewModel.autoFill(recipeId)
                            activeSlot = ActiveBenchSlot.BASE
                            manual = true
                        },
                        largeTouchTargets = LocalFieldMenuLargeTargets.current,
                        highContrast = LocalFieldMenuHighContrast.current,
                        compare = { ModComparisonPanel(it) }
                    ) { id, artModifier ->
                        Image(rememberItemIconPainter(id, fallbackType = "component"), null, artModifier)
                    }
                    if (manual || state.isTutorialActive) WorkbenchTerminalView(
                        bench = state.bench,
                        inventory = state.inventory,
                        learnedRecipes = state.learnedRecipes,
                        baseItemIds = state.baseItemIds,
                        componentOptions = state.componentOptions,
                        activeSlot = activeSlot,
                        accentColor = accentColor,
                        borderColor = borderColor,
                        tutorialStep = if (state.isTutorialActive) state.tutorialStep else null,
                        onSelectSlot = { activeSlot = it },
                        onClearSlot = { slot ->
                            when (slot) {
                                ActiveBenchSlot.BASE -> craftingViewModel.selectMain(null)
                                ActiveBenchSlot.COMPONENT_1 -> craftingViewModel.selectComponent(0, null)
                                ActiveBenchSlot.COMPONENT_2 -> craftingViewModel.selectComponent(1, null)
                            }
                        },
                        onClearBench = {
                            craftingViewModel.clearBench()
                            activeSlot = ActiveBenchSlot.BASE
                        },
                        onItemTapped = { itemId ->
                            if (state.isTutorialActive) {
                                if (itemId == "cryo_inductor") {
                                    craftingViewModel.selectMain(itemId)
                                    activeSlot = ActiveBenchSlot.COMPONENT_1
                                } else if (itemId == "scrap_metal") {
                                    craftingViewModel.selectComponent(0, itemId)
                                    activeSlot = ActiveBenchSlot.BASE
                                } else {
                                    when (activeSlot) {
                                        ActiveBenchSlot.BASE -> craftingViewModel.selectMain(itemId)
                                        ActiveBenchSlot.COMPONENT_1 -> craftingViewModel.selectComponent(0, itemId)
                                        ActiveBenchSlot.COMPONENT_2 -> craftingViewModel.selectComponent(1, itemId)
                                    }
                                }
                            } else {
                                when (activeSlot) {
                                    ActiveBenchSlot.BASE -> {
                                        craftingViewModel.selectMain(itemId)
                                        if (state.bench.componentIds.getOrNull(0).isNullOrBlank()) {
                                            activeSlot = ActiveBenchSlot.COMPONENT_1
                                        } else if (state.bench.componentIds.getOrNull(1).isNullOrBlank()) {
                                            activeSlot = ActiveBenchSlot.COMPONENT_2
                                        }
                                    }
                                    ActiveBenchSlot.COMPONENT_1 -> {
                                        craftingViewModel.selectComponent(0, itemId)
                                        if (state.bench.componentIds.getOrNull(1).isNullOrBlank()) {
                                            activeSlot = ActiveBenchSlot.COMPONENT_2
                                        }
                                    }
                                    ActiveBenchSlot.COMPONENT_2 -> {
                                        craftingViewModel.selectComponent(1, itemId)
                                    }
                                }
                            }
                        },
                        onAssemble = {
                            craftingViewModel.craftFromBench()
                        },
                        onAssembleBatch = { batch ->
                            craftingViewModel.craftFromBench(batch)
                        },
                        onAutoFillRecipe = { recipeId ->
                            craftingViewModel.autoFill(recipeId)
                            activeSlot = ActiveBenchSlot.BASE
                        }
                    )
                }
                TinkerTabMode.SCHEMATICS -> {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TinkeringFilter.entries.forEach { filter ->
                            FilterChip(
                                selected = state.filter == filter,
                                onClick = { craftingViewModel.setFilter(filter) },
                                label = { Text(when (filter) {
                                    TinkeringFilter.ALL -> "All"
                                    TinkeringFilter.REPAIR -> "Repairs"
                                    TinkeringFilter.GEAR -> "Gear & mods"
                                }) },
                                modifier = Modifier.heightIn(min = if (LocalFieldMenuLargeTargets.current) 56.dp else 48.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    labelColor = FieldMenuDesign.text,
                                    selectedLabelColor = FieldMenuDesign.cyan,
                                    selectedContainerColor = FieldMenuDesign.cyan.copy(alpha = 0.14f)
                                )
                            )
                        }
                    }
                    SchematicsCatalogPanel(
                        recipes = state.learnedRecipes.filter { it.matchesTinkeringFilter(state.filter) },
                        lockedRecipes = state.lockedRecipes.filter { it.matchesTinkeringFilter(state.filter) },
                        accentColor = accentColor,
                        borderColor = borderColor,
                        onOpenWorkbench = { recipeId ->
                            craftingViewModel.markSchematicViewed(recipeId)
                            focusedRecipeId = recipeId
                            manual = false
                            mode = TinkerTabMode.WORKBENCH
                        },
                        onViewed = craftingViewModel::markSchematicViewed
                    )
                }
                TinkerTabMode.SCRAP -> {
                    ScrapListPanel(
                        scrapChoices = state.scrapChoices,
                        accentColor = accentColor,
                        borderColor = borderColor,
                        onScrapItem = { itemId ->
                            craftingViewModel.scrap(itemId)
                        }
                    )
                }
                TinkerTabMode.GUIDE -> {
                    ModernFieldGuidePanel(
                        state = state,
                        fishingJournal = fishingJournal
                    )
                }
            }
        }
    }
}

@Composable
fun TutorialGuideArrow(
    isVertical: Boolean = true,
    color: Color = Color(0xFFFFC857)
) {
    val transition = rememberInfiniteTransition(label = "arrow_bounce")
    val offset by transition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "offset"
    )
    Text(
        text = if (isVertical) "▲" else "►",
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
        color = color,
        modifier = Modifier.offset(
            x = if (!isVertical) offset.dp else 0.dp,
            y = if (isVertical) offset.dp else 0.dp
        )
    )
}

@Composable
fun TutorialSparkleCanvas(
    modifier: Modifier = Modifier,
    particleCount: Int = 6,
    color: Color = Color(0xFFFFC857)
) {
    val transition = rememberInfiniteTransition(label = "sparkles")
    val time by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "time"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height
        for (i in 0 until particleCount) {
            val phase = (time + i.toFloat() / particleCount) % 1f
            val x = (Math.sin(phase * Math.PI * 2 + i * 1.7).toFloat() * 0.35f + 0.5f) * width
            val y = (1f - phase) * height
            val alpha = (Math.sin(phase * Math.PI).toFloat()).coerceIn(0f, 1f)
            val radius = 2.dp.toPx() * (1f - phase * 0.4f)
            drawCircle(
                color = color.copy(alpha = alpha * 0.85f),
                radius = radius,
                center = Offset(x, y)
            )
        }
    }
}

@Composable
private fun TinkerModeToggle(
    current: TinkerTabMode,
    onSelect: (TinkerTabMode) -> Unit,
    accentColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(FieldMenuDesign.deepCard)
            .border(1.dp, borderColor.copy(alpha = 0.40f), RoundedCornerShape(10.dp))
            .padding(4.dp)
    ) {
        val scrollTabs = maxWidth < 312.dp || LocalDensity.current.fontScale >= 1.25f
        val tabs = listOf(
            TinkerTabMode.WORKBENCH to "Workbench",
            TinkerTabMode.SCHEMATICS to "Schematics",
            TinkerTabMode.SCRAP to "Scrap",
            TinkerTabMode.GUIDE to "Guide"
        )
        Row(
            modifier = if (scrollTabs) Modifier.horizontalScroll(rememberScrollState()) else Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tabs.forEach { (mode, title) ->
                val fills = if (mode == TinkerTabMode.WORKBENCH || mode == TinkerTabMode.SCHEMATICS) 1.32f else 1f
                TinkerModeButton(
                    label = title,
                    selected = current == mode,
                    accentColor = accentColor,
                    onClick = { onSelect(mode) },
                    modifier = if (scrollTabs) Modifier.widthIn(min = 62.dp) else Modifier.weight(fills)
                )
            }
        }
    }
}

@Composable
private fun TinkerModeButton(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .heightIn(min = if (LocalModernFieldMenu.current) { if (LocalFieldMenuLargeTargets.current) 56.dp else 48.dp } else 34.dp),
        shape = RoundedCornerShape(6.dp),
        color = if (selected) accentColor.copy(alpha = 0.25f) else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, accentColor) else null
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 12.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = if (selected) Color.White else Color.White.copy(alpha = 0.8f),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WorkbenchTerminalView(
    bench: TinkeringBenchState,
    inventory: List<TinkeringItemChoice>,
    learnedRecipes: List<TinkeringRecipeUi>,
    baseItemIds: Set<String>,
    componentOptions: Map<String, Set<String>>,
    activeSlot: ActiveBenchSlot,
    accentColor: Color,
    borderColor: Color,
    tutorialStep: TinkeringTutorialStep?,
    onSelectSlot: (ActiveBenchSlot) -> Unit,
    onClearSlot: (ActiveBenchSlot) -> Unit,
    onClearBench: () -> Unit,
    onItemTapped: (String) -> Unit,
    onAssemble: () -> Unit,
    onAutoFillRecipe: (String) -> Unit,
    onAssembleBatch: ((Int) -> Unit)? = null
) {
    if (LocalModernFieldMenu.current) {
        ModernTinkerWorkbench(bench, inventory, learnedRecipes, baseItemIds, componentOptions,
            activeSlot, accentColor, tutorialStep, onSelectSlot, onClearSlot, onClearBench,
            onItemTapped, onAssemble, onAutoFillRecipe, onAssembleBatch)
        return
    }
    val preview = bench.preview
    val hasItems = bench.mainItemId != null || bench.componentIds.any { it.isNotBlank() }

    val isBaseTutorialTarget = tutorialStep == TinkeringTutorialStep.SLOT_BASE
    val isCompTutorialTarget = tutorialStep == TinkeringTutorialStep.SLOT_COMPONENT
    val isSynthTutorialTarget = tutorialStep == TinkeringTutorialStep.SYNTHESIZE

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // TOP CHAMBER: Interactive Sockets + Reaction Result
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF061018).copy(alpha = 0.75f),
            border = BorderStroke(1.dp, borderColor.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header & Clear
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SYNTHESIS CHAMBER",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                        color = accentColor
                    )
                    if (hasItems) {
                        Surface(
                            onClick = onClearBench,
                            shape = RoundedCornerShape(6.dp),
                            color = Color.Black.copy(alpha = 0.3f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
                        ) {
                            Row(
                                modifier = Modifier.heightIn(min = if (LocalModernFieldMenu.current) 48.dp else 0.dp).padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Clear",
                                    tint = Color.White.copy(alpha = 0.7f),
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Clear",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = Color.White.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                }

                // 3 Illuminated Sockets connected by Energy Nodes
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Socket 1: Base Item
                    BenchSocket(
                        label = "BASE ITEM",
                        itemName = bench.mainItemName,
                        itemId = bench.mainItemId,
                        isActive = activeSlot == ActiveBenchSlot.BASE,
                        isTutorialHighlighted = isBaseTutorialTarget,
                        accentColor = accentColor,
                        borderColor = borderColor,
                        onClick = { onSelectSlot(ActiveBenchSlot.BASE) },
                        onUnslot = { onClearSlot(ActiveBenchSlot.BASE) },
                        modifier = Modifier.weight(1f)
                    )

                    // Energy Bridge 1
                    EnergyConnectorNode(accentColor = accentColor)

                    // Socket 2: Component 1
                    BenchSocket(
                        label = "PART A",
                        itemName = bench.componentNames.getOrNull(0)?.takeIf { it.isNotBlank() },
                        itemId = bench.componentIds.getOrNull(0)?.takeIf { it.isNotBlank() },
                        isActive = activeSlot == ActiveBenchSlot.COMPONENT_1,
                        isTutorialHighlighted = isCompTutorialTarget,
                        accentColor = accentColor,
                        borderColor = borderColor,
                        onClick = { onSelectSlot(ActiveBenchSlot.COMPONENT_1) },
                        onUnslot = { onClearSlot(ActiveBenchSlot.COMPONENT_1) },
                        modifier = Modifier.weight(1f)
                    )

                    // Energy Bridge 2
                    EnergyConnectorNode(accentColor = accentColor)

                    // Socket 3: Component 2
                    BenchSocket(
                        label = "PART B",
                        itemName = bench.componentNames.getOrNull(1)?.takeIf { it.isNotBlank() },
                        itemId = bench.componentIds.getOrNull(1)?.takeIf { it.isNotBlank() },
                        isActive = activeSlot == ActiveBenchSlot.COMPONENT_2,
                        isTutorialHighlighted = false,
                        accentColor = accentColor,
                        borderColor = borderColor,
                        onClick = { onSelectSlot(ActiveBenchSlot.COMPONENT_2) },
                        onUnslot = { onClearSlot(ActiveBenchSlot.COMPONENT_2) },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Holographic Reaction Readout
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = if (preview != null) accentColor.copy(alpha = 0.12f) else Color(0xFF03070C).copy(alpha = 0.6f),
                    border = BorderStroke(
                        if (isSynthTutorialTarget) 1.5.dp else 1.dp,
                        if (isSynthTutorialTarget) Color(0xFFFFC857) else if (preview != null) Color(0xFFFFC857).copy(alpha = 0.6f) else borderColor.copy(alpha = 0.2f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (preview != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (preview.learned) "BLUEPRINT: ${preview.name}" else "★ DISCOVERY: ${preview.name}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (preview.learned) Color.White else Color(0xFFFFC857)
                                    )
                                    ModComparisonPanel(preview.equipmentComparison)
                                    preview.description?.takeIf { it.isNotBlank() }?.let { desc ->
                                        Text(
                                            text = desc,
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                            color = Color.White.copy(alpha = 0.8f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(contentAlignment = Alignment.Center) {
                                    if (isSynthTutorialTarget) {
                                        TutorialSparkleCanvas(
                                            modifier = Modifier.matchParentSize(),
                                            particleCount = 5
                                        )
                                    }
                                    Button(
                                        onClick = onAssemble,
                                        enabled = bench.canCraftSelection,
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFFFFC857),
                                            contentColor = Color.Black,
                                            disabledContainerColor = Color.White.copy(alpha = 0.08f),
                                            disabledContentColor = Color.White.copy(alpha = 0.3f)
                                        ),
                                        border = if (isSynthTutorialTarget) BorderStroke(1.5.dp, Color.White) else null,
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp)
                                    ) {
                                        if (isSynthTutorialTarget) {
                                            TutorialGuideArrow(isVertical = false, color = Color.Black)
                                            Spacer(modifier = Modifier.width(4.dp))
                                        }
                                        Icon(
                                            imageVector = Icons.Filled.Build,
                                            contentDescription = null,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "SYNTHESIZE",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                            }
                            if (bench.requirements.any { it.available < it.required && it.sources.isNotEmpty() }) {
                                TinkeringIngredientRows(bench.requirements)
                            } else if (bench.requirements.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    bench.requirements.forEach { req ->
                                        RequirementChip(req = req, accentColor = accentColor)
                                    }
                                }
                            }
                        } else if (hasItems) {
                            Text(
                                text = "⚡ No reaction detected between current parts. Experiment with other components!",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = Color.White.copy(alpha = 0.7f)
                            )
                        } else {
                            Text(
                                text = "Select a socket above, then tap materials in your tray below to synthesize items.",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = Color.White.copy(alpha = 0.55f)
                            )
                        }
                    }
                }
            }
        }

        // BOTTOM TRAY: Materials Pallet
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "AVAILABLE MATERIALS & PARTS",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White.copy(alpha = 0.7f)
                )
                Text(
                    text = "Tap item to slot",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = if (LocalModernFieldMenu.current) 12.sp else 10.sp),
                    color = accentColor.copy(alpha = 0.7f)
                )
            }

            val availableItems = remember(inventory) { inventory.filter { it.quantity > 0 } }
            if (availableItems.isEmpty()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF040A10).copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, borderColor.copy(alpha = 0.15f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "No compatible materials found in inventory.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.5f)
                        )
                    }
                }
            } else {
                TinkerTray(availableItems) { item ->
                        val isItemTutorialTarget = (isBaseTutorialTarget && item.id == "cryo_inductor") ||
                            (isCompTutorialTarget && item.id == "scrap_metal")
                        InventoryMaterialChip(
                            item = item,
                            accentColor = accentColor,
                            borderColor = borderColor,
                            isTutorialTarget = isItemTutorialTarget,
                            onClick = { onItemTapped(item.id) }
                        )

                }
            }
        }

        // Quick Load Known Schematics Bar
        if (learnedRecipes.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF061018).copy(alpha = 0.5f),
                border = BorderStroke(1.dp, borderColor.copy(alpha = 0.2f))
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "QUICK LOAD BLUEPRINTS",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = if (LocalModernFieldMenu.current) 12.sp else 10.sp, fontWeight = FontWeight.Bold),
                        color = Color.White.copy(alpha = 0.6f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        learnedRecipes.take(3).forEach { recipe ->
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { onAutoFillRecipe(recipe.id) },
                                shape = RoundedCornerShape(6.dp),
                                color = Color.Black.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.3f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = recipe.name,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = if (LocalModernFieldMenu.current) 12.sp else 10.sp, fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Load →",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = if (LocalModernFieldMenu.current) 11.sp else 9.sp),
                                        color = accentColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BenchSocket(
    label: String,
    itemName: String?,
    itemId: String?,
    isActive: Boolean,
    isTutorialHighlighted: Boolean,
    accentColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    onUnslot: () -> Unit,
    modifier: Modifier = Modifier
) {
    val filled = !itemName.isNullOrBlank()
    val pulseTransition = rememberInfiniteTransition(label = "socket_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    val snapAnim = remember(itemId) { Animatable(if (!itemId.isNullOrBlank()) 1.12f else 1.0f) }
    val flareAnim = remember(itemId) { Animatable(if (!itemId.isNullOrBlank()) 1.0f else 0f) }
    LaunchedEffect(itemId) {
        if (!itemId.isNullOrBlank()) {
            snapAnim.snapTo(1.14f)
            snapAnim.animateTo(1.0f, tween(durationMillis = 220, easing = EaseOutBack))
        }
    }
    LaunchedEffect(itemId) {
        if (!itemId.isNullOrBlank()) {
            flareAnim.snapTo(1.0f)
            flareAnim.animateTo(0f, tween(durationMillis = 360, easing = FastOutSlowInEasing))
        }
    }

    val socketBorderColor = when {
        isTutorialHighlighted -> Color(0xFFFFC857).copy(alpha = pulseAlpha)
        isActive -> Color(0xFFFFC857)
        filled -> accentColor.copy(alpha = 0.7f)
        else -> borderColor.copy(alpha = 0.3f)
    }
    val background = when {
        isTutorialHighlighted -> Color(0xFFFFC857).copy(alpha = 0.18f)
        isActive -> Color(0xFFFFC857).copy(alpha = 0.12f)
        filled -> accentColor.copy(alpha = 0.12f)
        else -> Color.Black.copy(alpha = 0.4f)
    }

    Box(
        modifier = modifier.graphicsLayer {
            scaleX = snapAnim.value
            scaleY = snapAnim.value
        }
    ) {
        if (flareAnim.value > 0f) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawRoundRect(
                    color = accentColor.copy(alpha = 0.65f * flareAnim.value),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx() * flareAnim.value)
                )
            }
        }
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { onClick() }
                .height(84.dp),
            shape = RoundedCornerShape(10.dp),
            color = background,
            border = BorderStroke(if (isActive || isTutorialHighlighted) 1.5.dp else 1.dp, socketBorderColor)
        ) {
            Column(
                modifier = Modifier.padding(6.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (isActive || isTutorialHighlighted) Color(0xFFFFC857) else accentColor.copy(alpha = 0.8f)
                    )
                    if (filled) {
                        IconButton(
                            onClick = onUnslot,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Remove",
                                tint = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }

                if (filled) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Image(
                            painter = rememberItemIconPainter(itemId, fallbackType = itemId ?: "component"),
                            contentDescription = itemName,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = itemName ?: "",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            tint = if (isActive || isTutorialHighlighted) Color(0xFFFFC857).copy(alpha = 0.9f) else Color.White.copy(alpha = 0.35f),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isTutorialHighlighted) "TARGET" else if (isActive) "SELECTING" else "EMPTY",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = if (LocalModernFieldMenu.current) 11.sp else 9.sp, fontWeight = FontWeight.Bold),
                            color = if (isActive || isTutorialHighlighted) Color(0xFFFFC857) else Color.White.copy(alpha = 0.35f)
                        )
                    }
                }
            }
        }

        if (isTutorialHighlighted) {
            TutorialSparkleCanvas(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(10.dp)),
                particleCount = 4
            )
        }
    }
}

@Composable
private fun EnergyConnectorNode(accentColor: Color) {
    Box(
        modifier = Modifier
            .padding(horizontal = 2.dp)
            .size(12.dp)
            .clip(CircleShape)
            .background(Color(0xFF040A10))
            .border(1.dp, accentColor.copy(alpha = 0.5f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(4.dp)
                .background(accentColor, CircleShape)
        )
    }
}

@Composable
private fun InventoryMaterialChip(
    item: TinkeringItemChoice,
    accentColor: Color,
    borderColor: Color,
    isTutorialTarget: Boolean = false,
    onClick: () -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "chip_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable { onClick() }
                .height(56.dp),
            shape = RoundedCornerShape(8.dp),
            color = if (isTutorialTarget) Color(0xFF0D2535).copy(alpha = 0.95f) else Color(0xFF081420).copy(alpha = 0.8f),
            border = BorderStroke(
                if (isTutorialTarget) 1.5.dp else 1.dp,
                if (isTutorialTarget) Color(0xFFFFC857).copy(alpha = pulseAlpha) else borderColor.copy(alpha = 0.3f)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Image(
                    painter = rememberItemIconPainter(item.id, fallbackType = item.id),
                    contentDescription = item.name,
                    modifier = Modifier.size(24.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                        color = if (isTutorialTarget) Color(0xFFFFC857) else Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.description?.takeIf { it.isNotBlank() } ?: "Component",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = if (LocalModernFieldMenu.current) 11.sp else 9.sp),
                        color = Color.White.copy(alpha = 0.6f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isTutorialTarget) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        TutorialGuideArrow(isVertical = false, color = Color(0xFFFFC857))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFFFFC857).copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, Color(0xFFFFC857))
                        ) {
                            Text(
                                text = "SLOT",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = if (LocalModernFieldMenu.current) 11.sp else 9.sp),
                                color = Color(0xFFFFC857),
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = accentColor.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "x${item.quantity}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = if (LocalModernFieldMenu.current) 12.sp else 10.sp),
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        if (isTutorialTarget) {
            TutorialSparkleCanvas(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(8.dp)),
                particleCount = 4
            )
        }
    }
}

@Composable
private fun SchematicsCatalogPanel(
    recipes: List<TinkeringRecipeUi>,
    lockedRecipes: List<TinkeringRecipeUi>,
    accentColor: Color,
    borderColor: Color,
    onOpenWorkbench: (String) -> Unit,
    onViewed: (String) -> Unit
) {
    if (LocalModernFieldMenu.current) {
        ModernTinkerSchematics(recipes, lockedRecipes, onOpenWorkbench, onViewed)
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "DISCOVERED BLUEPRINTS (${recipes.size})",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White.copy(alpha = 0.7f)
        )

        if (recipes.isEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF040A10).copy(alpha = 0.4f),
                border = BorderStroke(1.dp, borderColor.copy(alpha = 0.15f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "No blueprints discovered yet. Combine parts at the workbench!",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.5f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            TinkerRows(recipes, keyOf = { it.id }) { recipe ->
                    BlueprintRecipeCard(
                        recipe = recipe,
                        accentColor = accentColor,
                        borderColor = borderColor,
                        onOpenWorkbench = { onOpenWorkbench(recipe.id) }
                    )

            }
        }

        if (lockedRecipes.isNotEmpty()) {
            var showLockedRequirements by rememberSaveable { mutableStateOf(false) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "UNKNOWN BLUEPRINTS (${lockedRecipes.size} undiscovered)",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White.copy(alpha = 0.5f)
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (showLockedRequirements) accentColor.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f),
                    border = BorderStroke(0.5.dp, if (showLockedRequirements) accentColor else borderColor.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showLockedRequirements = !showLockedRequirements }
                ) {
                    Text(
                        text = if (showLockedRequirements) "Hide Required Items" else "Preview Required Items",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = if (LocalModernFieldMenu.current) 12.sp else 10.sp, fontWeight = FontWeight.Bold),
                        color = if (showLockedRequirements) accentColor else Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.heightIn(min = if (LocalModernFieldMenu.current) 48.dp else 0.dp).padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            TinkerRows(lockedRecipes, keyOf = { it.id }, classicMaxHeight = 200.dp) { recipe ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (showLockedRequirements) recipe.name else "??? [Encrypted Schematic]",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                                    color = if (showLockedRequirements) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.4f)
                                )
                                Text(
                                    text = if (recipe.requiresSchematic) "SCHEMATIC" else "DISCOVER",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = if (LocalModernFieldMenu.current) 11.sp else 9.sp, fontWeight = FontWeight.Bold),
                                    color = Color(0xFFFF9800).copy(alpha = 0.7f)
                                )
                            }
                            if (showLockedRequirements) {
                                recipe.description?.takeIf { it.isNotBlank() }?.let { desc ->
                                    Text(
                                        text = desc,
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = if (LocalModernFieldMenu.current) 12.sp else 10.sp),
                                        color = Color.White.copy(alpha = 0.5f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    recipe.ingredients.forEach { req ->
                                        RequirementChip(req = req, accentColor = accentColor)
                                    }
                                }
                            }
                        }
                    }

            }
        }
    }
}

@Composable
private fun BlueprintRecipeCard(
    recipe: TinkeringRecipeUi,
    accentColor: Color,
    borderColor: Color,
    onOpenWorkbench: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFF061018).copy(alpha = 0.7f),
        border = BorderStroke(1.dp, if (recipe.canCraft) accentColor.copy(alpha = 0.4f) else borderColor.copy(alpha = 0.15f))
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = recipe.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                    color = if (recipe.canCraft) Color.White else Color.White.copy(alpha = 0.6f)
                )
                recipe.description?.takeIf { it.isNotBlank() }?.let { desc ->
                    Text(
                        text = desc,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = if (LocalModernFieldMenu.current) 12.sp else 10.sp),
                        color = Color.White.copy(alpha = 0.5f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                if (recipe.ingredients.any { it.available < it.required && it.sources.isNotEmpty() }) {
                    TinkeringIngredientRows(recipe.ingredients)
                } else Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    recipe.ingredients.forEach { req ->
                        RequirementChip(req = req, accentColor = accentColor)
                    }
                }
            }
            TextButton(onClick = onOpenWorkbench, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Open in Workbench", color = accentColor)
            }
        }
    }
}

@Composable
private fun ScrapListPanel(
    scrapChoices: List<TinkeringItemChoice>,
    accentColor: Color,
    borderColor: Color,
    onScrapItem: (String) -> Unit
) {
    if (LocalModernFieldMenu.current) {
        ModernTinkerScrap(scrapChoices, onScrapItem)
        return
    }
    val modernScrap = LocalModernFieldMenu.current
    var pendingScrap by remember { mutableStateOf<TinkeringItemChoice?>(null) }
    pendingScrap?.let { item ->
        AlertDialog(onDismissRequest = { pendingScrap = null },
            title = { Text("Scrap ${item.name}?") },
            text = { Text("Consumes one item. You receive:\n${item.salvage.joinToString("\n").ifBlank { "Recipe materials" }}") },
            confirmButton = { TextButton(onClick = {
                pendingScrap = null
                onScrapItem(item.id)
            }) { Text("Scrap one") } },
            dismissButton = { TextButton(onClick = { pendingScrap = null }) { Text("Cancel") } })
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "SALVAGE & DISASSEMBLY",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White.copy(alpha = 0.7f)
        )

        if (scrapChoices.isEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF040A10).copy(alpha = 0.4f),
                border = BorderStroke(1.dp, borderColor.copy(alpha = 0.15f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "No scrapable gear or crafted items currently in inventory.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.5f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            TinkerRows(scrapChoices, keyOf = { it.id }) { item ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF061018).copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.2f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Image(
                                    painter = rememberItemIconPainter(item.id, fallbackType = item.id),
                                    contentDescription = item.name,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = "${item.name} (x${item.quantity})",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                                        color = Color.White
                                    )
                                    Text(
                                        text = item.salvage.joinToString(", ").ifBlank { "Recipe materials" },
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = if (LocalModernFieldMenu.current) 11.sp else 9.sp),
                                        color = Color.White.copy(alpha = 0.5f)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { pendingScrap = item },
                                shape = RoundedCornerShape(6.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFE57373).copy(alpha = 0.8f),
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.heightIn(min = if (LocalModernFieldMenu.current) { if (LocalFieldMenuLargeTargets.current) 56.dp else 48.dp } else 28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = null,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Scrap",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = if (LocalModernFieldMenu.current) 12.sp else 10.sp, fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }

            }
        }
    }
}

@Composable
private fun RequirementChip(
    req: TinkeringRequirementStatus,
    accentColor: Color
) {
    val satisfied = req.available >= req.required
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = if (satisfied) accentColor.copy(alpha = 0.12f) else Color.Red.copy(alpha = 0.12f),
        border = BorderStroke(
            1.dp,
            if (satisfied) accentColor.copy(alpha = 0.4f) else Color.Red.copy(alpha = 0.4f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = if (satisfied) Icons.Filled.Check else Icons.Filled.Close,
                contentDescription = null,
                tint = if (satisfied) accentColor else Color(0xFFEF5350),
                modifier = Modifier.size(9.dp)
            )
            Text(
                text = "${req.label} (${req.available}/${req.required})",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (LocalModernFieldMenu.current) 11.sp else 9.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = if (satisfied) Color.White.copy(alpha = 0.9f) else Color(0xFFEF5350)
            )
        }
    }
}

@Composable
fun TinkeringTutorialOverlay(
    step: TinkeringTutorialStep,
    accentColor: Color = Color(0xFF7BE8FF),
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth().widthIn(max = 560.dp),
        shape = RoundedCornerShape(12.dp), color = FieldMenuDesign.panel,
        border = BorderStroke(1.5.dp, FieldMenuDesign.cyan)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .background(FieldMenuDesign.cyan.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text("NEW", color = FieldMenuDesign.cyan, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                    Text("[Field] Tutorial", color = accentColor, style = MaterialTheme.typography.labelMedium)
                }
                Text(if (step == TinkeringTutorialStep.COMPLETE) "Complete" else "Step ${step.ordinal + 1} of 3", style = MaterialTheme.typography.labelSmall)
            }
            if (step == TinkeringTutorialStep.SLOT_BASE) Text("Repair the Cryo-Inductor", style = MaterialTheme.typography.titleSmall)
            Text(com.example.starborn.feature.crafting.tinkeringTutorialInstruction(step), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun TinkeringTutorialFloatingPopup(
    step: TinkeringTutorialStep,
    accentColor: Color = Color(0xFF7BE8FF),
    modifier: Modifier = Modifier
) {
    TinkeringTutorialOverlay(step = step, accentColor = accentColor, modifier = modifier)
}

@Composable
fun TinkeringTutorialGuideBanner(
    step: TinkeringTutorialStep,
    modifier: Modifier = Modifier
) {
    TinkeringTutorialOverlay(step = step, modifier = modifier)
}

@Composable
private fun <T> TinkerRows(values: List<T>, keyOf: (T) -> String, classicMaxHeight: androidx.compose.ui.unit.Dp = 280.dp, row: @Composable (T) -> Unit) {
    if (LocalModernFieldMenu.current) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            values.forEach { value -> key(keyOf(value)) { row(value) } }
        }
    } else {
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = classicMaxHeight), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(values, key = keyOf) { row(it) }
        }
    }
}

@Composable
private fun TinkerTray(values: List<TinkeringItemChoice>, row: @Composable (TinkeringItemChoice) -> Unit) {
    if (LocalModernFieldMenu.current) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            values.forEach { value -> key(value.id) { row(value) } }
        }
    } else {
        LazyVerticalGrid(columns = GridCells.Fixed(2), modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(values, key = { it.id }) { row(it) }
        }
    }
}
