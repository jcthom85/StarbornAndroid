package com.example.starborn.feature.exploration.ui.tabs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.domain.crafting.CraftingOutcome
import com.example.starborn.feature.crafting.CraftingViewModel
import com.example.starborn.feature.crafting.TinkeringFilter
import com.example.starborn.feature.crafting.TinkeringTutorialStep
import com.example.starborn.feature.crafting.matchesTinkeringFilter
import com.example.starborn.feature.crafting.ui.ModComparisonPanel
import com.example.starborn.feature.exploration.ui.MenuSectionCard
import com.example.starborn.feature.exploration.ui.components.rememberItemIconPainter
import com.example.starborn.feature.exploration.ui.menu.FieldMenuDesign
import com.example.starborn.feature.exploration.ui.menu.LocalFieldMenuHighContrast
import com.example.starborn.feature.exploration.ui.menu.LocalFieldMenuLargeTargets
import com.example.starborn.ui.components.maestroTag
import com.example.starborn.ui.tinkering.TinkeringBuildReveal
import com.example.starborn.ui.tinkering.TinkeringJobs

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
                        Text(
                            message,
                            Modifier
                                .weight(1f)
                                .maestroTag("crafting-feedback")
                                .semantics { liveRegion = LiveRegionMode.Polite },
                            color = FieldMenuDesign.text,
                            style = MaterialTheme.typography.bodySmall
                        )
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
                        Text(
                            "Learn a schematic to unlock its recipe. This consumes the blueprint, not its crafting materials.",
                            color = if (LocalFieldMenuHighContrast.current) FieldMenuDesign.text else FieldMenuDesign.textMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                        state.schematicChoices.forEach { item ->
                            OutlinedButton(
                                onClick = { craftingViewModel.learnFoundSchematic(item.id) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = if (LocalFieldMenuLargeTargets.current) 56.dp else 48.dp)
                            ) {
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
                        onSelectFilter = craftingViewModel::setFilter,
                        largeTouchTargets = LocalFieldMenuLargeTargets.current,
                        highContrast = LocalFieldMenuHighContrast.current,
                        compare = { ModComparisonPanel(it) }
                    ) { id, artModifier ->
                        Image(rememberItemIconPainter(id, fallbackType = "component"), null, artModifier)
                    }
                    if (manual || state.isTutorialActive) {
                        ModernTinkerWorkbench(
                            bench = state.bench,
                            inventory = state.inventory,
                            recipes = state.learnedRecipes,
                            baseItemIds = state.baseItemIds,
                            componentOptions = state.componentOptions,
                            activeSlot = activeSlot,
                            accent = accentColor,
                            tutorialStep = if (state.isTutorialActive) state.tutorialStep else null,
                            onSelectSlot = { activeSlot = it },
                            onClearSlot = { slot ->
                                when (slot) {
                                    ActiveBenchSlot.BASE -> craftingViewModel.selectMain(null)
                                    ActiveBenchSlot.COMPONENT_1 -> craftingViewModel.selectComponent(0, null)
                                    ActiveBenchSlot.COMPONENT_2 -> craftingViewModel.selectComponent(1, null)
                                }
                            },
                            onClear = {
                                craftingViewModel.clearBench()
                                activeSlot = ActiveBenchSlot.BASE
                            },
                            onItem = { itemId ->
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
                            onCraft = { craftingViewModel.craftFromBench() },
                            onLoad = { recipeId ->
                                craftingViewModel.autoFill(recipeId)
                                activeSlot = ActiveBenchSlot.BASE
                            },
                            onCraftBatch = { batch -> craftingViewModel.craftFromBench(batch) }
                        )
                    }
                }
                TinkerTabMode.SCHEMATICS -> {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TinkeringFilter.entries.forEach { filter ->
                            FilterChip(
                                selected = state.filter == filter,
                                onClick = { craftingViewModel.setFilter(filter) },
                                label = {
                                    Text(
                                        when (filter) {
                                            TinkeringFilter.ALL -> "All"
                                            TinkeringFilter.REPAIR -> "Repairs"
                                            TinkeringFilter.GEAR -> "Gear & mods"
                                        }
                                    )
                                },
                                modifier = Modifier.heightIn(min = if (LocalFieldMenuLargeTargets.current) 56.dp else 48.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    labelColor = FieldMenuDesign.text,
                                    selectedLabelColor = FieldMenuDesign.cyan,
                                    selectedContainerColor = FieldMenuDesign.cyan.copy(alpha = 0.14f)
                                )
                            )
                        }
                    }
                    ModernTinkerSchematics(
                        recipes = state.learnedRecipes.filter { it.matchesTinkeringFilter(state.filter) },
                        unknown = state.lockedRecipes.filter { it.matchesTinkeringFilter(state.filter) },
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
                    ModernTinkerScrap(
                        items = state.scrapChoices,
                        onScrap = { itemId -> craftingViewModel.scrap(itemId) }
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
            .heightIn(min = if (LocalFieldMenuLargeTargets.current) 56.dp else 48.dp),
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
fun TinkeringTutorialOverlay(
    step: TinkeringTutorialStep,
    accentColor: Color = Color(0xFF7BE8FF),
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth().widthIn(max = 560.dp),
        shape = RoundedCornerShape(12.dp),
        color = FieldMenuDesign.panel,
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
