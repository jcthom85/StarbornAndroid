package com.example.starborn.desktop.ui

import com.example.starborn.ui.tinkering.TinkeringBuildReveal
import com.example.starborn.ui.tinkering.TinkeringJobs
import com.example.starborn.ui.crafting.TinkeringIngredientRows
import androidx.compose.foundation.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.starborn.data.local.UserSettings
import com.example.starborn.desktop.DesktopAppServices
import com.example.starborn.desktop.hasCue
import com.example.starborn.feature.crafting.*
import com.example.starborn.feature.exploration.ui.menu.FieldMenuDesign

@Composable
fun DesktopTinkeringContent(services: DesktopAppServices, onRepairFinished: () -> Unit = {}) {
    val scope = rememberCoroutineScope()
    val catalog = remember(services) { services.itemRepository.allItems().associateBy { it.id } }
    val runtime = remember(services) { CraftingController(services.craftingService, services.inventoryService, services.sessionStore, scope) }
    val state by runtime.uiState.collectAsState()
    val settings by services.userSettingsStore.settings.collectAsState(initial = UserSettings())
    LaunchedEffect(runtime, settings.tutorialsEnabled) {
        runtime.setTutorialsEnabled(settings.tutorialsEnabled)
    }
    val resultFocus = remember { BringIntoViewRequester() }
    var detailSize by remember { mutableStateOf(IntSize.Zero) }
    var page by rememberSaveable { mutableStateOf("Workbench") }
    var manual by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(runtime) {
        services.pendingBenchRecipe?.let {
            services.pendingBenchRecipe = null
            page = "Workbench"
            manual = true
            runtime.autoFill(it)
        }
    }
    var socket by rememberSaveable { mutableIntStateOf(-1) }
    var query by rememberSaveable { mutableStateOf("") }
    var scrapId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingScrap by remember { mutableStateOf<TinkeringItemChoice?>(null) }
    var recipeId by rememberSaveable { mutableStateOf<String?>(null) }
    var focusedRecipeId by rememberSaveable { mutableStateOf<String?>(null) }
    var showAllClues by rememberSaveable { mutableStateOf(false) }
    var deferredCraftItemId by remember { mutableStateOf<String?>(null) }
    val returnToWorkshop by rememberUpdatedState(onRepairFinished)
    LaunchedEffect(runtime) { runtime.craftResults.collect {
        services.audioDriver.executeAll(services.audioRouter.commandsForUi("tinkering_ratchet"))
        val itemId = it.itemId
        if (itemId.equals("functional_cryo_inductor", ignoreCase = true) &&
            runtime.uiState.value.finishedBuild?.itemId.equals(itemId, ignoreCase = true)
        ) {
            deferredCraftItemId = itemId
        } else {
            services.exploration.onTinkeringCrafted(itemId)
        }
    } }
    LaunchedEffect(runtime) { runtime.buildDismissed.collect { dismissedId ->
        if (deferredCraftItemId.equals(dismissedId, ignoreCase = true)) {
            deferredCraftItemId = null
            returnToWorkshop()
            services.exploration.onTinkeringCrafted(dismissedId)
        }
    } }
    DisposableEffect(Unit) {
        onDispose {
            deferredCraftItemId?.let { pendingId ->
                deferredCraftItemId = null
                services.exploration.onTinkeringCrafted(pendingId)
            }
        }
    }
    LaunchedEffect(runtime) { runtime.messages.collect { message ->
        val cue = when {
            message.startsWith("Scrapped ") -> "tinkering_wrench"
            message.startsWith("Learned ") -> "confirm"
            message.startsWith("Unknown ") ||
                message.startsWith("Learn the ") ||
                message.startsWith("Find the ") ||
                message.startsWith("Missing ") ||
                message.startsWith("Unable ") ||
                message.startsWith("Select ") ||
                message.startsWith("No craftable") ||
                message.startsWith("This item cannot") ||
                message.startsWith("You don't have") ||
                message.startsWith("There is no room") -> "error"
            else -> null
        }
        if (cue != null) services.audioDriver.executeAll(services.audioRouter.commandsForUi(cue))
    } }
    state.finishedBuild?.let { build ->
        TinkeringBuildReveal(build, runtime::dismissBuild, runtime::equipBuiltMod,
            { cue -> services.audioDriver.executeAll(services.audioRouter.commandsForUi(cue)) }) { id, artModifier ->
            DesktopMenuItemArt(services, catalog[id], artModifier)
        }
    }
    pendingScrap?.let { selection ->
        val item = state.scrapChoices.firstOrNull { it.id == selection.id }
        if (item == null) {
            LaunchedEffect(selection.id) { pendingScrap = null }
        } else DesktopConsoleModal(
            eyebrow = "Workbench Salvage",
            title = "Scrap ${item.name}?",
            onDismiss = { pendingScrap = null },
            accent = FieldMenuDesign.cyan,
            maxWidth = 460.dp,
            footer = {
                TextButton(onClick = { pendingScrap = null }, modifier = Modifier.desktopPointerHover()) { Text("Cancel") }
                Button(onClick = { pendingScrap = null; runtime.scrap(item.id) }, modifier = Modifier.desktopPointerHover()) { Text("Scrap one") }
            }
        ) {
            Text("${item.scrapSummary()} · Recover:", color = FieldMenuDesign.textMuted)
            item.salvage.forEach { line -> Text(line, color = FieldMenuDesign.gold) }
        }
    }
    LaunchedEffect(state.tutorialStep) {
        state.tutorialStep?.let { step ->
            services.exploration.onTinkerTutorialStep(step)
            page = "Workbench"
            socket = when (step) {
                TinkeringTutorialStep.SLOT_BASE -> -1
                TinkeringTutorialStep.SLOT_COMPONENT -> 0
                else -> 0
            }
        }
    }
    LaunchedEffect(state.tutorialStep, state.bench.preview?.recipeId, detailSize) {
        if (state.tutorialStep == TinkeringTutorialStep.SYNTHESIZE && state.bench.preview != null) {
            withFrameNanos { }; withFrameNanos { }
            resultFocus.bringIntoView()
        }
    }
    DisposableEffect(runtime) {
        val music = if (services.audioDriver.hasCue("music_tinkering_focus")) {
            services.audioRouter.temporaryMusic("music_tinkering_focus").also {
                services.audioDriver.executeAll(it.enter)
            }
        } else null
        onDispose {
            music?.let { services.audioDriver.executeAll(it.restore()) }
            runtime.close()
            services.exploration.onTinkeringClosed()
        }
    }
    val pages = listOf("Workbench", "Schematics", "Scrap", "Guide")
    var guideSection by rememberSaveable { mutableStateOf("provisions") }
    var selectedProvisionId by rememberSaveable { mutableStateOf<String?>(null) }
    var highlightedBenchPartId by rememberSaveable(socket, query) { mutableStateOf<String?>(null) }
    val activeBenchOptions = if (socket == -1) state.baseItemIds else state.componentOptions[state.bench.mainItemId].orEmpty()
    val activeBenchMaterials = state.inventory.filter { it.quantity > 0 && it.id in activeBenchOptions && it.name.contains(query, true) }
    val matchingLocked = state.lockedRecipes.filter { it.matchesTinkeringFilter(state.filter) && it.name.contains(query, true) }
    val relevantLocked = matchingLocked.filter { it.isRelevantDiscovery }
    val visibleLocked = if (query.isNotBlank() || showAllClues || relevantLocked.isEmpty()) matchingLocked else relevantLocked
    val visibleSchematics = state.learnedRecipes
        .filter { it.matchesTinkeringFilter(state.filter) && it.name.contains(query, true) }
        .sortedBy { it.name } + visibleLocked
    val selectedSchematic = visibleSchematics.firstOrNull { it.id == recipeId } ?: visibleSchematics.firstOrNull()

    fun openWorkbench(recipe: TinkeringRecipeUi) {
        runtime.markSchematicViewed(recipe.id)
        focusedRecipeId = recipe.id
        manual = false
        query = ""
        page = "Workbench"
    }

    Column(
        Modifier.fillMaxSize().onKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown || event.isAltPressed || event.isCtrlPressed || event.isMetaPressed) {
                false
            } else when (event.key) {
                Key.LeftBracket -> {
                    val idx = pages.indexOf(page).coerceAtLeast(0)
                    page = pages[(idx - 1 + pages.size) % pages.size]
                    query = ""
                    true
                }
                Key.RightBracket -> {
                    val idx = pages.indexOf(page).coerceAtLeast(0)
                    page = pages[(idx + 1) % pages.size]
                    query = ""
                    true
                }
                Key.DirectionLeft, Key.DirectionRight -> {
                    val step = if (event.key == Key.DirectionLeft) -1 else 1
                    when (page) {
                        "Workbench" -> if (manual || state.isTutorialActive) {
                            val sockets = if (state.tutorialStep != null) listOf(-1, 0) else listOf(-1, 0, 1)
                            val cur = sockets.indexOf(socket).coerceAtLeast(0)
                            socket = sockets[(cur + step + sockets.size) % sockets.size]
                            true
                        } else false
                        "Guide" -> {
                            guideSection = if (guideSection == "provisions") "catches" else "provisions"
                            true
                        }
                        else -> false
                    }
                }
                Key.DirectionUp, Key.DirectionDown -> {
                    val step = if (event.key == Key.DirectionUp) -1 else 1
                    when (page) {
                        "Workbench" -> if ((manual || state.isTutorialActive) && activeBenchMaterials.isNotEmpty()) {
                            val cur = activeBenchMaterials.indexOfFirst { it.id == highlightedBenchPartId }.coerceAtLeast(0)
                            highlightedBenchPartId = activeBenchMaterials[(cur + step + activeBenchMaterials.size) % activeBenchMaterials.size].id
                            true
                        } else false
                        "Scrap" -> if (state.scrapChoices.isNotEmpty()) {
                            val cur = state.scrapChoices.indexOfFirst { it.id == scrapId }.coerceAtLeast(0)
                            scrapId = state.scrapChoices[(cur + step + state.scrapChoices.size) % state.scrapChoices.size].id
                            true
                        } else false
                        "Schematics" -> {
                            if (visibleSchematics.isNotEmpty()) {
                                val current = visibleSchematics.indexOfFirst { it.id == selectedSchematic?.id }.coerceAtLeast(0)
                                recipeId = visibleSchematics[(current + step + visibleSchematics.size) % visibleSchematics.size].id
                                true
                            } else false
                        }
                        "Guide" -> if (guideSection == "provisions" && state.provisionGuide.isNotEmpty()) {
                            val cur = state.provisionGuide.indexOfFirst { it.id == selectedProvisionId }.coerceAtLeast(0)
                            selectedProvisionId = state.provisionGuide[(cur + step + state.provisionGuide.size) % state.provisionGuide.size].id
                            true
                        } else false
                        else -> false
                    }
                }
                Key.One -> {
                    if (page == "Workbench" && (manual || state.isTutorialActive) && state.bench.canCraftSelection) {
                        runtime.craftFromBench(1)
                        true
                    } else false
                }
                Key.Enter -> {
                    when {
                        pendingScrap != null -> {
                            val target = pendingScrap
                            pendingScrap = null
                            if (target != null) runtime.scrap(target.id)
                            true
                        }
                        page == "Workbench" && (manual || state.isTutorialActive) -> {
                            val chosen = activeBenchMaterials.firstOrNull { it.id == highlightedBenchPartId }
                                ?: activeBenchMaterials.firstOrNull()
                            if (chosen != null) {
                                if (socket == -1) {
                                    runtime.selectMain(chosen.id)
                                    socket = 0
                                } else {
                                    runtime.selectComponent(socket, chosen.id)
                                }
                                true
                            } else if (state.bench.canCraftSelection) {
                                runtime.craftFromBench(1)
                                true
                            } else false
                        }
                        page == "Schematics" -> {
                            val target = selectedSchematic
                            if (target?.learned == true) {
                                openWorkbench(target)
                                true
                            } else false
                        }
                        page == "Scrap" -> {
                            val target = state.scrapChoices.firstOrNull { it.id == scrapId } ?: state.scrapChoices.firstOrNull()
                            if (target != null) {
                                pendingScrap = target
                                true
                            } else false
                        }
                        else -> false
                    }
                }
                else -> false
            }
        },
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            pages.forEach { tab ->
                val selected = page == tab
                FilterChip(
                    selected = selected,
                    onClick = { page = tab; query = "" },
                    modifier = Modifier.desktopPointerHover(),
                    label = { Text(tab) },
                    colors = FilterChipDefaults.filterChipColors(
                        labelColor = FieldMenuDesign.textMuted,
                        selectedLabelColor = FieldMenuDesign.text,
                        selectedContainerColor = FieldMenuDesign.cyan.copy(alpha = 0.16f)
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = FieldMenuDesign.subtleBorder,
                        selectedBorderColor = FieldMenuDesign.cyan.copy(alpha = 0.65f)
                    )
                )
            }
            if (state.totalSchematicCount > 0 && page != "Guide") {
                Spacer(Modifier.weight(1f))
                Text(
                    text = if (state.isMasterMachinistUnlocked) {
                        "Master Machinist (${state.learnedSchematicCount}/${state.totalSchematicCount}) · +25% Gadget Masterwork · +1 Scrap"
                    } else {
                        "Schematics: ${state.learnedSchematicCount}/${state.totalSchematicCount}"
                    },
                    color = if (state.isMasterMachinistUnlocked) FieldMenuDesign.mint else FieldMenuDesign.textMuted,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
        state.lastMessage?.let { Text(it, color = FieldMenuDesign.cyan) }
        state.tutorialStep?.takeUnless { state.bench.prefilled }?.let { step ->
            Surface(color = FieldMenuDesign.panel, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, FieldMenuDesign.cyan.copy(alpha = .6f))) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Tutorial", color = FieldMenuDesign.cyan, style = MaterialTheme.typography.labelMedium)
                        Text(if (step == TinkeringTutorialStep.COMPLETE) "Complete" else "Step ${step.ordinal + 1} of 3", style = MaterialTheme.typography.labelSmall, color = FieldMenuDesign.textMuted)
                    }
                    if (step == TinkeringTutorialStep.SLOT_BASE) Text("Repair the Cryo-Inductor", style = MaterialTheme.typography.titleSmall)
                    Text(tinkeringTutorialInstruction(step), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        when (page) {
            "Workbench" -> {
                if (!state.isTutorialActive && focusedRecipeId == null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = manual,
                            onClick = { manual = true },
                            modifier = Modifier.testTag("tinker-mode-assemble").desktopPointerHover(),
                            label = { Text("Assemble") },
                            colors = FilterChipDefaults.filterChipColors(
                                labelColor = FieldMenuDesign.textMuted,
                                selectedLabelColor = FieldMenuDesign.text,
                                selectedContainerColor = FieldMenuDesign.cyan.copy(alpha = 0.16f)
                            )
                        )
                        val craftableCount = remember(state.learnedRecipes, state.lockedRecipes, state.inventory, state.filter) {
                            state.workbenchJobs().count { it.canCraft }
                        }
                        FilterChip(
                            selected = !manual,
                            onClick = { manual = false; query = "" },
                            modifier = Modifier.testTag("tinker-mode-quick-craft").desktopPointerHover(),
                            label = { Text(if (craftableCount > 0) "Quick Craft · $craftableCount" else "Quick Craft") },
                            colors = FilterChipDefaults.filterChipColors(
                                labelColor = FieldMenuDesign.textMuted,
                                selectedLabelColor = FieldMenuDesign.text,
                                selectedContainerColor = FieldMenuDesign.gold.copy(alpha = 0.16f)
                            )
                        )
                    }
                }
                if (!manual && !state.isTutorialActive) {
                    DesktopMenuScrollPane(Modifier.weight(1f).fillMaxWidth()) {
                        TinkeringJobs(
                            state = state,
                            manual = false,
                            onToggleManual = { manual = true },
                            onCraft = runtime::craft,
                            focusedRecipeId = focusedRecipeId,
                            onClearFocus = { focusedRecipeId = null },
                            onLoadAssembly = { id ->
                                runtime.autoFill(id)
                                socket = -1
                                query = ""
                                manual = true
                            },
                            onSelectFilter = runtime::setFilter,
                            largeTouchTargets = settings.largeTouchTargets,
                            highContrast = settings.highContrastMode,
                            showManualToggle = false,
                            itemArt = { id, artModifier -> DesktopMenuItemArt(services, catalog[id], artModifier) },
                            compare = { DesktopModComparison(it) }
                        )
                    }
                } else {
                    DesktopStationPanes(Modifier.weight(1f), stackBelow = 500.dp, primary = { paneModifier ->
                Column(paneModifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(if (socket == -1) "Base items" else "Compatible components", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text("Find a part") }, singleLine = true)
                    val options = if (socket == -1) state.baseItemIds else state.componentOptions[state.bench.mainItemId].orEmpty()
                    val materials = state.inventory.filter { it.quantity > 0 && it.id in options && it.name.contains(query, true) }
                    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (materials.isEmpty()) item { Text(if (socket != -1 && state.bench.mainItemId == null) "Choose a base item first." else "No matching materials in your inventory. Check Schematics for requirements.", color = FieldMenuDesign.textMuted) }
                        items(materials, key = { it.id }) { item ->
                            val isHighlighted = item.id == (highlightedBenchPartId ?: materials.firstOrNull()?.id)
                            OutlinedButton(
                                onClick = {
                                    highlightedBenchPartId = item.id
                                    if (socket == -1) runtime.selectMain(item.id) else runtime.selectComponent(socket, item.id)
                                },
                                border = BorderStroke(
                                    width = if (isHighlighted) 1.5.dp else 1.dp,
                                    color = if (isHighlighted) FieldMenuDesign.cyan else FieldMenuDesign.border
                                ),
                                modifier = Modifier.fillMaxWidth().desktopPointerHover()
                            ) {
                                DesktopMenuItemArt(services, catalog[item.id], Modifier.size(40.dp))
                                Text(item.name, Modifier.weight(1f).padding(start = 10.dp)); Text("x${item.quantity}")
                            }
                        }
                    }
                }
            }, detail = { paneModifier ->
                Column(paneModifier.fillMaxHeight().onSizeChanged { detailSize = it }, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    var benchBatch by rememberSaveable(state.bench.preview?.recipeId) { mutableIntStateOf(1) }
                    val benchMaterials = state.bench.requirements.filterNot { it.label.startsWith("Tool: ") }
                    fun canAffordBenchBatch(n: Int): Boolean = state.bench.canCraftSelection && benchMaterials.all { it.available >= it.required * n }
                    if (benchBatch > 1 && !canAffordBenchBatch(benchBatch)) benchBatch = 1
                    val effectiveBenchBatch = if (state.bench.preview?.isBatchable == true) benchBatch else 1
                    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    DesktopMenuSection("Assembly")
                    Text("Base item + compatible components -> Result", style = MaterialTheme.typography.bodySmall, color = FieldMenuDesign.textMuted)
                    (-1..if (state.tutorialStep != null) 0 else 1).forEach { target ->
                        if (target >= 0) Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            HorizontalDivider(Modifier.weight(1f), color = FieldMenuDesign.cyan.copy(alpha = .16f))
                            Text("+", color = FieldMenuDesign.cyan)
                            HorizontalDivider(Modifier.weight(1f), color = FieldMenuDesign.cyan.copy(alpha = .16f))
                        }
                        val guidedSocket = state.tutorialStep == TinkeringTutorialStep.SLOT_BASE && target == -1 || state.tutorialStep == TinkeringTutorialStep.SLOT_COMPONENT && target == 0
                        val name = if (target == -1) state.bench.mainItemName else state.bench.componentNames.getOrNull(target)
                        Surface(onClick = { socket = target }, color = FieldMenuDesign.panel, shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.desktopPointerHover(),
                            border = BorderStroke(1.dp, if (guidedSocket) FieldMenuDesign.gold else if (socket == target && state.tutorialStep != TinkeringTutorialStep.SYNTHESIZE) FieldMenuDesign.cyan else FieldMenuDesign.cyan.copy(alpha = .18f))) {
                            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                val itemId = if (target == -1) state.bench.mainItemId else state.bench.componentIds.getOrNull(target)
                                DesktopMenuItemArt(services, catalog[itemId], Modifier.size(56.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(if (target == -1) "Base item" else "Component ${target + 1}", color = if (socket == target) FieldMenuDesign.gold else FieldMenuDesign.textMuted)
                                    Text(name?.takeIf { it.isNotBlank() } ?: "Choose a part")
                                }
                                if (!name.isNullOrBlank()) TextButton(onClick = { if (target == -1) runtime.selectMain(null) else runtime.selectComponent(target, null) }, modifier = Modifier.desktopPointerHover()) { Text("Remove") }
                            }
                        }
                    }
                    state.bench.preview?.let { preview ->
                        DesktopMenuCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Column(Modifier.bringIntoViewRequester(resultFocus).testTag("tinker-tutorial-result"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Result", color = FieldMenuDesign.cyan, style = MaterialTheme.typography.labelSmall)
                                    Text(preview.name, style = MaterialTheme.typography.titleLarge, color = FieldMenuDesign.gold)
                                    Text(preview.resultSummary)
                                }
                                if (preview.isBatchable) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                        Text("Batch:", style = MaterialTheme.typography.labelMedium, color = FieldMenuDesign.textMuted)
                                        listOf(1, 2, 3, 5).forEach { count ->
                                            val enabled = count == 1 || canAffordBenchBatch(count)
                                            FilterChip(
                                                selected = effectiveBenchBatch == count,
                                                onClick = { benchBatch = count },
                                                enabled = enabled,
                                                modifier = Modifier.desktopPointerHover(enabled),
                                                label = { Text("×$count") }
                                            )
                                        }
                                    }
                                }
                                preview.sharedCookingNotes.forEach { note ->
                                    Text(note, color = FieldMenuDesign.ember, style = MaterialTheme.typography.labelMedium)
                                }
                                DesktopModComparison(preview.equipmentComparison)
                            }
                        }
                        if (preview.requiresSchematic && !preview.learned) Text(preview.discoveryHint ?: "Find this schematic before building.")
                    }
                    if (!state.bench.canCraftSelection && state.bench.preview == null) {
                        Text(if (state.bench.mainItemId == null) "Choose a base item to start." else "Add compatible components to discover a result.", color = FieldMenuDesign.gold)
                    }
                    state.bench.requirements.forEach { req ->
                        val scaled = if (req.label.startsWith("Tool: ")) req.required else req.required * effectiveBenchBatch
                        Text("${req.label}: ${req.available} / $scaled")
                    }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val canBuild = state.bench.canCraftSelection && canAffordBenchBatch(effectiveBenchBatch)
                        Button(onClick = { runtime.craftFromBench(effectiveBenchBatch) }, enabled = canBuild, modifier = Modifier.testTag("tinker-build").desktopPointerHover(canBuild),
                            border = if (state.tutorialStep == TinkeringTutorialStep.SYNTHESIZE) BorderStroke(2.dp, FieldMenuDesign.cyan) else null) {
                            val preview = state.bench.preview
                            Text(tinkeringActionLabel(preview?.category, preview?.method, preview?.resultId, effectiveBenchBatch))
                        }
                        TextButton(onClick = runtime::clearBench, modifier = Modifier.desktopPointerHover()) { Text("Clear") }
                    }
                }
            })
                }
            }
            "Schematics" -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    TinkeringFilter.entries.forEach { category ->
                        val selected = state.filter == category
                        FilterChip(
                            selected = selected,
                            onClick = { runtime.setFilter(category) },
                            modifier = Modifier.desktopPointerHover(),
                            label = {
                                Text(
                                    when (category) {
                                        TinkeringFilter.ALL -> "All"
                                        TinkeringFilter.REPAIR -> "Repairs"
                                        TinkeringFilter.GEAR -> "Gear & mods"
                                    }
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                labelColor = FieldMenuDesign.textMuted,
                                selectedLabelColor = FieldMenuDesign.gold,
                                selectedContainerColor = FieldMenuDesign.gold.copy(alpha = 0.14f)
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = FieldMenuDesign.subtleBorder,
                                selectedBorderColor = FieldMenuDesign.gold.copy(alpha = 0.65f)
                            )
                        )
                    }
                }
                OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text("Find a schematic") }, singleLine = true)
                val hiddenClueCount = matchingLocked.size - visibleLocked.size
                val selected = selectedSchematic
                LaunchedEffect(selected?.id) { selected?.takeIf { it.learned }?.let { runtime.markSchematicViewed(it.id) } }
                DesktopStationPanes(Modifier.weight(1f), stackBelow = 500.dp, primary = { paneModifier ->
                    LazyColumn(paneModifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.schematicChoices, key = { "found-${it.id}" }) { item -> OutlinedButton(onClick = { runtime.learnFoundSchematic(item.id) }) { Text("Learn ${item.name}") } }
                        if (visibleSchematics.isEmpty()) item { Text("No matching schematics.") }
                        items(visibleSchematics, key = { it.id }) { recipe ->
                            Surface(onClick = { recipeId = recipe.id }, color = if (recipe.id == selected?.id) FieldMenuDesign.elevatedPanel else FieldMenuDesign.panel, shape = RoundedCornerShape(4.dp)) {
                                Column(Modifier.fillMaxWidth().padding(14.dp)) { Text(recipe.name); Text(if (recipe.learned) "Learned" else "Undiscovered", color = FieldMenuDesign.textMuted) }
                            }
                        }
                        if (query.isBlank() && (hiddenClueCount > 0 || (showAllClues && relevantLocked.isNotEmpty() && relevantLocked.size < matchingLocked.size))) {
                            item(key = "toggle-clues") {
                                OutlinedButton(onClick = { showAllClues = !showAllClues }, modifier = Modifier.fillMaxWidth()) {
                                    Text(if (showAllClues) "Show only clues for owned base parts (${relevantLocked.size})"
                                        else "Show all ${matchingLocked.size} discovery clues (+$hiddenClueCount locked)")
                                }
                            }
                        }
                    }
                }, detail = { paneModifier ->
                    selected?.let { recipe -> Column(paneModifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        DesktopMenuSection(recipe.name)
                        if (recipe.learned) {
                            DesktopMenuItemArt(services, catalog[recipe.resultId], Modifier.size(48.dp))
                            Text(tinkeringEffectSummary(recipe))
                            Text("Materials · owned / required", style = MaterialTheme.typography.titleSmall)
                            TinkeringIngredientRows(recipe.ingredients)
                            recipe.sharedCookingNotes.forEach { note ->
                                Text(note, color = FieldMenuDesign.ember, style = MaterialTheme.typography.labelMedium)
                            }
                            var notes by remember(recipe.id) { mutableStateOf(false) }
                            TextButton(onClick = { notes = !notes }) { Text(if (notes) "Hide assembly notes" else "Assembly notes") }
                            if (notes) recipe.description?.let { Text(it) }
                            OutlinedButton(onClick = { openWorkbench(recipe) }) {
                                Text("Open in Workbench")
                            }
                        } else Text(recipe.discoveryHint ?: "Find its schematic")
                    } }
                })
            }
            "Scrap" -> {
                val selected = state.scrapChoices.firstOrNull { it.id == scrapId } ?: state.scrapChoices.firstOrNull()
                DesktopStationPanes(Modifier.weight(1f), stackBelow = 500.dp, primary = { paneModifier ->
                    LazyColumn(paneModifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (state.scrapChoices.isEmpty()) item { Text("No equipment available to scrap.", color = FieldMenuDesign.textMuted) }
                        items(state.scrapChoices, key = { it.id }) { item ->
                            Surface(onClick = { scrapId = item.id }, modifier = Modifier.fillMaxWidth(), color = if (selected?.id == item.id) FieldMenuDesign.elevatedPanel else FieldMenuDesign.panel,
                                shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, if (selected?.id == item.id) FieldMenuDesign.gold else FieldMenuDesign.border)) {
                                Row(Modifier.padding(14.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    DesktopMenuItemArt(services, catalog[item.id], Modifier.size(48.dp))
                                    Text(item.name, Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }, detail = { paneModifier ->
                    selected?.let { item -> DesktopMenuCard(paneModifier.fillMaxHeight()) {
                        Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            DesktopMenuSection(item.name)
                            Text(item.scrapSummary(), color = FieldMenuDesign.textMuted, style = MaterialTheme.typography.labelSmall)
                            Text(services.craftingService.copySummary(item.id), style = MaterialTheme.typography.labelSmall)
                            DesktopMenuScrollPane(Modifier.weight(1f).fillMaxWidth()) {
                                DesktopMenuItemArt(services, catalog[item.id], Modifier.size(64.dp))
                                catalog[item.id]?.description?.let { Text(it) }
                            }
                            HorizontalDivider()
                            Text("Salvage", color = FieldMenuDesign.cyan, style = MaterialTheme.typography.titleMedium)
                            item.salvage.forEach { Text(it) }
                            Button(onClick = { pendingScrap = item }, modifier = Modifier.fillMaxWidth()) { Text("Scrap") }
                        }
                    } }
                })
            }
            else -> {
                val journal = remember(state.learnedSchematicCount, state.inventory, state.provisionGuide) {
                    services.fishingService.getJournal()
                }
                val allSpecies = journal.flatMap { it.species }.distinctBy { it.itemId }
                val caughtSpecies = allSpecies.count { it.caught }
                val cleanWaters = journal.count { zone -> zone.species.any { it.clean } }
                val selectedProvision = state.provisionGuide.firstOrNull { it.id == selectedProvisionId } ?: state.provisionGuide.firstOrNull()

                DesktopStationPanes(Modifier.weight(1f), stackBelow = 500.dp, primary = { paneModifier ->
                    LazyColumn(paneModifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item(key = "triad-mastery") {
                            Surface(color = FieldMenuDesign.panel, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, FieldMenuDesign.cyan.copy(alpha = 0.4f))) {
                                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Frontier Mastery", color = FieldMenuDesign.cyan, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        if (state.isMasterMachinistUnlocked) "Tinkering: Master Machinist (${state.learnedSchematicCount}/${state.totalSchematicCount} · +25% Gadget Masterwork · +1 Scrap)"
                                        else "Tinkering: ${state.learnedSchematicCount}/${state.totalSchematicCount} schematics (Master Machinist at ${com.example.starborn.domain.crafting.CraftingService.MASTER_MACHINIST_SCHEMATICS})",
                                        color = if (state.isMasterMachinistUnlocked) FieldMenuDesign.mint else FieldMenuDesign.text,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        if (state.isSeasonedGalleyUnlocked) "Cooking: Seasoned Galley (${state.discoveredHearths} hearths · 25% Masterwork portions)"
                                        else "Cooking: ${state.discoveredHearths}/${com.example.starborn.domain.crafting.CraftingService.SEASONED_GALLEY_HEARTHS} hearths (Seasoned Galley at ${com.example.starborn.domain.crafting.CraftingService.SEASONED_GALLEY_HEARTHS})",
                                        color = if (state.isSeasonedGalleyUnlocked) FieldMenuDesign.ember else FieldMenuDesign.text,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        "Fishing: $caughtSpecies/${allSpecies.size} native species · $cleanWaters/${journal.size} clean waters",
                                        color = FieldMenuDesign.gold,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    state.activeMealSummary?.let { active ->
                                        Text("Active Well-Fed: $active", color = FieldMenuDesign.ember, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                        item(key = "guide-toggle") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("provisions" to "Provisions (${state.provisionGuide.size})", "fishing" to "Catch Log").forEach { (id, label) ->
                                    FilterChip(
                                        selected = guideSection == id,
                                        onClick = { guideSection = id },
                                        modifier = Modifier.desktopPointerHover(),
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }
                        if (guideSection == "provisions") {
                            items(state.provisionGuide, key = { it.id }) { entry ->
                                val badge = when {
                                    entry.snackOwned -> "OWNED"
                                    entry.canCook -> "READY"
                                    else -> "MISSING"
                                }
                                val badgeColor = when {
                                    entry.snackOwned -> FieldMenuDesign.cyan
                                    entry.canCook -> FieldMenuDesign.mint
                                    else -> FieldMenuDesign.coral
                                }
                                Surface(
                                    onClick = { selectedProvisionId = entry.id },
                                    modifier = Modifier.fillMaxWidth().desktopPointerHover(),
                                    color = if (selectedProvision?.id == entry.id) FieldMenuDesign.elevatedPanel else FieldMenuDesign.panel,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, if (selectedProvision?.id == entry.id) FieldMenuDesign.ember else FieldMenuDesign.border)
                                ) {
                                    Row(Modifier.padding(12.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        DesktopMenuItemArt(services, catalog[entry.resultId], Modifier.size(38.dp), slot = entry.category)
                                        Column(Modifier.weight(1f)) {
                                            Text(entry.name, color = FieldMenuDesign.text, style = MaterialTheme.typography.titleSmall)
                                            Text(if (entry.category == "snack") "Combat Snack" else "Party Meal", color = FieldMenuDesign.textMuted, style = MaterialTheme.typography.labelSmall)
                                        }
                                        Text(badge, color = badgeColor, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            if (state.undiscoveredProvisionCount > 0) {
                                item(key = "hidden-provisions") {
                                    Text("+${state.undiscoveredProvisionCount} regional specialties remain undiscovered at frontier hearths.", color = FieldMenuDesign.gold, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        } else {
                            items(journal, key = { it.zoneId }) { zone ->
                                Surface(color = FieldMenuDesign.panel, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, FieldMenuDesign.border)) {
                                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(zone.name, color = FieldMenuDesign.text, style = MaterialTheme.typography.titleSmall)
                                        zone.species.forEach { sp ->
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(if (sp.caught) sp.name else "???", color = if (sp.caught) FieldMenuDesign.text else FieldMenuDesign.textMuted, style = MaterialTheme.typography.bodySmall)
                                                Text(
                                                    when { sp.clean -> "CLEAN ✓"; sp.caught -> "CAUGHT"; else -> "Unrecorded" },
                                                    color = when { sp.clean -> FieldMenuDesign.mint; sp.caught -> FieldMenuDesign.cyan; else -> FieldMenuDesign.textMuted },
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }, detail = { paneModifier ->
                    DesktopMenuCard(paneModifier.fillMaxHeight()) {
                        Column(Modifier.fillMaxSize().padding(20.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (guideSection == "provisions" && selectedProvision != null) {
                                DesktopMenuSection(selectedProvision.name)
                                Text(selectedProvision.effectHeadline, color = FieldMenuDesign.ember)
                                Text("Ingredients · owned / required", style = MaterialTheme.typography.titleSmall)
                                selectedProvision.ingredients.forEach { req ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(req.label)
                                        Text("${req.available} / ${req.required}", color = if (req.available >= req.required) FieldMenuDesign.mint else FieldMenuDesign.coral)
                                    }
                                }
                                Text("Visit any cooking hearth to prepare meals or craft snacks.", color = FieldMenuDesign.textMuted, style = MaterialTheme.typography.bodySmall)
                            } else {
                                DesktopMenuSection("Angler Collection Goals")
                                Text("• First Clean Native Catch: Glimmer Lure", color = FieldMenuDesign.text)
                                Text("• 3 Clean Native Species: Ghost-Signal Lure", color = FieldMenuDesign.text)
                                Text("• Clean Catch in All 6 Waters: Clean-Water Angler (+1 fish every 2 clean catches)", color = FieldMenuDesign.mint)
                                Text("• All 7 Native Species Recorded: Angler's Field Medallion (Exotic Crew Accessory)", color = FieldMenuDesign.gold)
                            }
                        }
                    }
                })
            }
        }

    }
}
