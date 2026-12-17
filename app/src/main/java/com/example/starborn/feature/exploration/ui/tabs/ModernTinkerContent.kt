package com.example.starborn.feature.exploration.ui.tabs

import com.example.starborn.ui.crafting.TinkeringIngredientRows

import com.example.starborn.feature.crafting.tinkeringActionLabel
import com.example.starborn.feature.crafting.scrapSummary
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.feature.crafting.*
import com.example.starborn.feature.crafting.ui.ModComparisonPanel
import com.example.starborn.feature.exploration.ui.components.rememberItemIconPainter
import com.example.starborn.feature.exploration.ui.menu.FieldMenuDesign
import com.example.starborn.feature.exploration.ui.menu.LocalFieldMenuHighContrast
import com.example.starborn.feature.exploration.ui.menu.LocalFieldMenuLargeTargets
import com.example.starborn.ui.components.StarbornDialog
import com.example.starborn.ui.components.StarbornDialogActionRow
import com.example.starborn.ui.components.StarbornDialogTone

@Composable
private fun secondaryText() = if (LocalFieldMenuHighContrast.current) FieldMenuDesign.text else FieldMenuDesign.textMuted

@Composable
private fun actionHeight() = if (LocalFieldMenuLargeTargets.current) 56.dp else 48.dp

@Composable
private fun TinkerPanel(
    borderColor: Color? = null,
    hairlineTone: StarbornDialogTone? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val highContrast = LocalFieldMenuHighContrast.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = if (highContrast) Color.Black else Color.Transparent,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            borderColor ?: if (highContrast) FieldMenuDesign.border else Color.White.copy(alpha = 0.12f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (highContrast) {
                        androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Black, Color.Black))
                    } else {
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(
                                com.example.starborn.ui.components.StarbornDialogTokens.MidnightTop.copy(alpha = 0.94f),
                                com.example.starborn.ui.components.StarbornDialogTokens.MidnightBottom.copy(alpha = 0.96f)
                            )
                        )
                    }
                )
        ) {
            if (hairlineTone != null) {
                com.example.starborn.ui.components.StarbornDialogHairline(tone = hairlineTone)
            }
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ModernTinkerWorkbench(
    bench: TinkeringBenchState,
    inventory: List<TinkeringItemChoice>,
    recipes: List<TinkeringRecipeUi>,
    baseItemIds: Set<String>,
    componentOptions: Map<String, Set<String>>,
    activeSlot: ActiveBenchSlot,
    accent: Color,
    tutorialStep: TinkeringTutorialStep?,
    onSelectSlot: (ActiveBenchSlot) -> Unit,
    onClearSlot: (ActiveBenchSlot) -> Unit,
    onClear: () -> Unit,
    onItem: (String) -> Unit,
    onCraft: () -> Unit,
    onLoad: (String) -> Unit,
    onCraftBatch: ((Int) -> Unit)? = null
) {
    val resultFocus = remember { BringIntoViewRequester() }
    var pickerOpen by remember(bench.mainItemId, bench.componentIds, bench.preview?.recipeId) {
        mutableStateOf(bench.preview == null)
    }
    LaunchedEffect(tutorialStep, bench.preview?.recipeId) {
        if (tutorialStep == TinkeringTutorialStep.SYNTHESIZE && bench.preview != null) {
            withFrameNanos { }; withFrameNanos { }
            resultFocus.bringIntoView()
        }
    }

    val largeFont = LocalDensity.current.fontScale >= 1.3f

    val partsTray: @Composable () -> Unit = {
        val options = if (activeSlot == ActiveBenchSlot.BASE) baseItemIds else componentOptions[bench.mainItemId].orEmpty()
        val materials = inventory.filter { it.quantity > 0 && it.id in options }
        TinkerPanel(borderColor = com.example.starborn.ui.components.StarbornDialogTokens.Sky.copy(alpha = 0.28f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (activeSlot == ActiveBenchSlot.BASE) "BASE PARTS" else "COMPATIBLE COMPONENTS",
                    color = com.example.starborn.ui.components.StarbornDialogTokens.Sky,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                )
                Text(
                    text = "Tap to slot",
                    color = com.example.starborn.ui.components.StarbornDialogTokens.Muted,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp)
                )
            }
            if (materials.isEmpty()) {
                Text(
                    text = if (bench.mainItemId == null && activeSlot != ActiveBenchSlot.BASE) {
                        "Choose a Base item first."
                    } else if (activeSlot != ActiveBenchSlot.BASE && options.isEmpty() && bench.preview != null) {
                        "No extra components needed — ready to synthesize above."
                    } else {
                        "No compatible parts in your pack. Check Schematics for clues."
                    },
                    color = secondaryText(),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                )
            } else {
                val cols = if (largeFont) 1 else 2
                materials.chunked(cols).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { item ->
                            val isTutItem = (tutorialStep == TinkeringTutorialStep.SLOT_BASE && item.id == "cryo_inductor") ||
                                (tutorialStep == TinkeringTutorialStep.SLOT_COMPONENT && item.id == "scrap_metal")
                            Surface(
                                onClick = { onItem(item.id) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = actionHeight()),
                                color = if (isTutItem) FieldMenuDesign.gold.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.04f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    if (isTutItem) 1.5.dp else 1.dp,
                                    if (isTutItem) FieldMenuDesign.gold else Color.White.copy(alpha = 0.12f)
                                )
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Image(
                                        rememberItemIconPainter(item.id, fallbackType = item.id),
                                        contentDescription = null,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Text(
                                        text = item.name,
                                        modifier = Modifier.weight(1f),
                                        color = if (isTutItem) FieldMenuDesign.gold else com.example.starborn.ui.components.StarbornDialogTokens.Cream,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 12.5.sp,
                                            lineHeight = 15.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = com.example.starborn.ui.components.StarbornDialogTokens.Sky.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, com.example.starborn.ui.components.StarbornDialogTokens.Sky.copy(alpha = 0.42f))
                                    ) {
                                        Text(
                                            text = "×${item.quantity}",
                                            color = com.example.starborn.ui.components.StarbornDialogTokens.Sky,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.5.sp,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                        if (rowItems.size < cols) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Keep the recipe controls and focus behavior, but skip the last-step banner on a filled bench.
        tutorialStep?.takeUnless { bench.prefilled }?.let { step ->
            Surface(
                color = FieldMenuDesign.panel,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, FieldMenuDesign.cyan)
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(FieldMenuDesign.cyan.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    "NEW",
                                    color = FieldMenuDesign.cyan,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            Text("Tutorial", color = accent, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                        Text(
                            if (step == TinkeringTutorialStep.COMPLETE) "Complete" else "Step ${step.ordinal + 1} of 3",
                            color = secondaryText(),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    if (step == TinkeringTutorialStep.SLOT_BASE) {
                        Text(
                            "Repair the Cryo-Inductor",
                            color = FieldMenuDesign.text,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    Text(
                        com.example.starborn.feature.crafting.tinkeringTutorialInstruction(step),
                        style = MaterialTheme.typography.bodySmall,
                        color = FieldMenuDesign.text
                    )
                }
            }
        }

        // 2. Concise single-line bench prompt (when empty and not in tutorial)
        if (tutorialStep == null && bench.mainItemId == null) {
            Text(
                text = "Slot a Base item and components to craft or discover new schematics.",
                color = secondaryText(),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp
                )
            )
        }

        // 3. Synthesis Bench Chamber (Hero Base slot + 2-col Component slots)
        TinkerPanel(
            borderColor = com.example.starborn.ui.components.StarbornDialogTokens.Sky.copy(alpha = 0.36f),
            hairlineTone = StarbornDialogTone.SKY
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "SYNTHESIS BENCH",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp
                    ),
                    color = com.example.starborn.ui.components.StarbornDialogTokens.Sky
                )
                if (bench.mainItemId != null || bench.componentIds.any { it.isNotBlank() }) {
                    Surface(
                        onClick = { pickerOpen = true; onClear() },
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.05f),
                        border = BorderStroke(1.dp, com.example.starborn.ui.components.StarbornDialogTokens.Sky.copy(alpha = 0.38f))
                    ) {
                        Text(
                            text = "Clear",
                            color = com.example.starborn.ui.components.StarbornDialogTokens.Sky,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            ),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            ModernTinkerSocket(
                label = "BASE ITEM",
                name = bench.mainItemName,
                itemId = bench.mainItemId,
                selected = activeSlot == ActiveBenchSlot.BASE && pickerOpen,
                tutorial = tutorialStep == TinkeringTutorialStep.SLOT_BASE,
                accent = accent,
                onSelect = { pickerOpen = true; onSelectSlot(ActiveBenchSlot.BASE) },
                onClear = { pickerOpen = true; onClearSlot(ActiveBenchSlot.BASE) }
            )

            if (tutorialStep != null) {
                ModernTinkerSocket(
                    label = "COMPONENT 1",
                    name = bench.componentNames.getOrNull(0),
                    itemId = bench.componentIds.getOrNull(0),
                    selected = activeSlot == ActiveBenchSlot.COMPONENT_1 && pickerOpen,
                    tutorial = tutorialStep == TinkeringTutorialStep.SLOT_COMPONENT,
                    accent = accent,
                    onSelect = { pickerOpen = true; onSelectSlot(ActiveBenchSlot.COMPONENT_1) },
                    onClear = { pickerOpen = true; onClearSlot(ActiveBenchSlot.COMPONENT_1) }
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ModernTinkerSocket(
                        label = "COMP 1",
                        name = bench.componentNames.getOrNull(0),
                        itemId = bench.componentIds.getOrNull(0),
                        selected = activeSlot == ActiveBenchSlot.COMPONENT_1 && pickerOpen,
                        tutorial = false,
                        accent = accent,
                        compact = true,
                        onSelect = { pickerOpen = true; onSelectSlot(ActiveBenchSlot.COMPONENT_1) },
                        onClear = { pickerOpen = true; onClearSlot(ActiveBenchSlot.COMPONENT_1) },
                        modifier = Modifier.weight(1f)
                    )
                    ModernTinkerSocket(
                        label = "COMP 2",
                        name = bench.componentNames.getOrNull(1),
                        itemId = bench.componentIds.getOrNull(1),
                        selected = activeSlot == ActiveBenchSlot.COMPONENT_2 && pickerOpen,
                        tutorial = false,
                        accent = accent,
                        compact = true,
                        onSelect = { pickerOpen = true; onSelectSlot(ActiveBenchSlot.COMPONENT_2) },
                        onClear = { pickerOpen = true; onClearSlot(ActiveBenchSlot.COMPONENT_2) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. Synthesis Output, Requirements & Comparison Card (Only shown once parts match a blueprint/discovery)
        bench.preview?.let { preview ->
            var selectedBatch by rememberSaveable(preview.recipeId) { mutableIntStateOf(1) }
            val materialsOnly = bench.requirements.filterNot { it.label.startsWith("Tool: ") }
            fun canAffordBatch(n: Int): Boolean = bench.canCraftSelection && materialsOnly.all { it.available >= it.required * n }
            if (selectedBatch > 1 && !canAffordBatch(selectedBatch)) selectedBatch = 1
            val effectiveBatch = if (preview.isBatchable) selectedBatch else 1
            val scaledRequirements = if (effectiveBatch > 1) {
                bench.requirements.map { req ->
                    if (req.label.startsWith("Tool: ")) req else req.copy(required = req.required * effectiveBatch)
                }
            } else bench.requirements
            val actionLabel = tinkeringActionLabel(preview.category, preview.method, preview.resultId, effectiveBatch)
            val missingReqs = scaledRequirements.filter { it.available < it.required }
            TinkerPanel(
                borderColor = if (bench.canCraftSelection) FieldMenuDesign.gold.copy(alpha = 0.55f) else FieldMenuDesign.coral.copy(alpha = 0.55f),
                hairlineTone = if (bench.canCraftSelection) StarbornDialogTone.GOLD else StarbornDialogTone.CORAL
            ) {
                Column(
                    Modifier.bringIntoViewRequester(resultFocus),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = rememberItemIconPainter(preview.resultId, fallbackType = "component"),
                            contentDescription = null,
                            modifier = Modifier.padding(end = 10.dp).size(46.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (preview.learned) "BLUEPRINT OUTPUT" else "★ NEW DISCOVERY",
                                color = if (preview.learned) accent else FieldMenuDesign.gold,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.9.sp
                                )
                            )
                            Text(
                                text = preview.name,
                                color = com.example.starborn.ui.components.StarbornDialogTokens.Cream,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp
                                )
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = (if (bench.canCraftSelection) FieldMenuDesign.mint else FieldMenuDesign.coral).copy(alpha = 0.16f),
                            border = BorderStroke(
                                1.dp,
                                (if (bench.canCraftSelection) FieldMenuDesign.mint else FieldMenuDesign.coral).copy(alpha = 0.6f)
                            )
                        ) {
                            Text(
                                text = if (bench.canCraftSelection) "READY" else "NEED PARTS",
                                color = if (bench.canCraftSelection) FieldMenuDesign.mint else FieldMenuDesign.coral,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = preview.resultSummary,
                        color = secondaryText(),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp
                        )
                    )

                    if (preview.isBatchable) {
                        TinkerBatchRow(
                            selectedBatch = effectiveBatch,
                            canAfford = ::canAffordBatch,
                            onSelect = { selectedBatch = it }
                        )
                    }

                    TinkerRequirements(scaledRequirements)

                    if (preview.requiresSchematic && !preview.learned) {
                        Text(
                            text = preview.discoveryHint ?: "Requires Schematic: Find this blueprint first.",
                            color = FieldMenuDesign.coral,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    } else if (missingReqs.isNotEmpty()) {
                        Text(
                            text = "Missing: " + missingReqs.joinToString(", ") {
                                "${it.label.removePrefix("Tool: ")} ×${it.required - it.available}"
                            },
                            color = FieldMenuDesign.coral,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }

                    if (preview.sharedCookingNotes.isNotEmpty()) {
                        preview.sharedCookingNotes.forEach { note ->
                            Text(
                                text = note,
                                color = FieldMenuDesign.ember,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }

                    ModComparisonPanel(preview.equipmentComparison)

                    com.example.starborn.ui.components.StarbornDialogPrimaryButton(
                        label = actionLabel,
                        onClick = {
                            if (effectiveBatch > 1 && onCraftBatch != null) onCraftBatch(effectiveBatch) else onCraft()
                        },
                        tone = if (tutorialStep == TinkeringTutorialStep.SYNTHESIZE) StarbornDialogTone.SKY else StarbornDialogTone.GOLD,
                        enabled = bench.canCraftSelection && canAffordBatch(effectiveBatch),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = actionHeight())
                    )
                }
            }
        }

        // 5. Contextual Compatible Parts Tray
        if (pickerOpen && tutorialStep != TinkeringTutorialStep.SYNTHESIZE) {
            partsTray()
        }
    }
}

@Composable
private fun ModernTinkerSocket(
    label: String,
    name: String?,
    itemId: String?,
    selected: Boolean,
    tutorial: Boolean,
    accent: Color,
    onSelect: () -> Unit,
    onClear: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val filled = !name.isNullOrBlank()
    Surface(
        onClick = onSelect,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = if (compact) 58.dp else actionHeight()),
        color = when {
            tutorial -> FieldMenuDesign.gold.copy(alpha = 0.14f)
            selected -> accent.copy(alpha = 0.12f)
            filled -> Color.White.copy(alpha = 0.055f)
            else -> Color.White.copy(alpha = 0.03f)
        },
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = if (selected || tutorial) 1.5.dp else 1.dp,
            color = when {
                tutorial -> FieldMenuDesign.gold
                selected -> accent.copy(alpha = 0.78f)
                filled -> com.example.starborn.ui.components.StarbornDialogTokens.Sky.copy(alpha = 0.42f)
                else -> Color.White.copy(alpha = 0.11f)
            }
        )
    ) {
        Row(
            Modifier.padding(horizontal = if (compact) 10.dp else 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (filled && !itemId.isNullOrBlank()) {
                Image(
                    painter = rememberItemIconPainter(itemId, fallbackType = itemId),
                    contentDescription = null,
                    modifier = Modifier.size(if (compact) 24.dp else 28.dp)
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = label,
                    color = when {
                        tutorial -> FieldMenuDesign.gold
                        selected -> com.example.starborn.ui.components.StarbornDialogTokens.Sky
                        else -> secondaryText()
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = name?.takeIf { it.isNotBlank() } ?: if (compact) "+ Add" else "Choose a base part",
                    color = if (filled) com.example.starborn.ui.components.StarbornDialogTokens.Cream else secondaryText(),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = if (compact) 12.5.sp else 13.5.sp,
                        fontWeight = if (filled) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (filled) {
                IconButton(onClick = onClear, modifier = Modifier.size(if (compact) 32.dp else 40.dp)) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Remove $label",
                        tint = secondaryText(),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TinkerRequirements(requirements: List<TinkeringRequirementStatus>) {
    val materials = requirements.filterNot { it.label.startsWith("Tool: ") }
    val tools = requirements.filter { it.label.startsWith("Tool: ") }
    if (materials.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Materials · consumed",
                color = FieldMenuDesign.text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
            )
            if (materials.any { it.available < it.required && it.sources.isNotEmpty() }) {
                TinkeringIngredientRows(materials)
            } else FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                materials.forEach { requirement ->
                    val ok = requirement.available >= requirement.required
                    val chipColor = if (ok) FieldMenuDesign.mint else FieldMenuDesign.coral
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = FieldMenuDesign.deepCard,
                        border = BorderStroke(1.dp, chipColor.copy(alpha = if (ok) 0.45f else 0.7f))
                    ) {
                        Text(
                            text = "${requirement.label} ${requirement.available} / ${requirement.required}" + if (ok) " ✓" else " ✕",
                            color = if (ok) FieldMenuDesign.text else FieldMenuDesign.coral,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
    if (tools.isNotEmpty()) {
        Text(
            text = "Tools · reusable: " + tools.joinToString {
                it.label.removePrefix("Tool: ") + if (it.available < it.required) " (missing)" else " ✓"
            },
            color = if (tools.all { it.available >= it.required }) FieldMenuDesign.cyan else FieldMenuDesign.coral,
            style = MaterialTheme.typography.bodySmall
        )
    }
    Text(
        text = "Equipped items are reserved.",
        color = secondaryText(),
        style = MaterialTheme.typography.labelSmall
    )
}

@Composable
private fun TinkerBatchRow(
    selectedBatch: Int,
    canAfford: (Int) -> Boolean,
    onSelect: (Int) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "Batch:",
            color = secondaryText(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
        )
        listOf(1, 2, 3, 5).forEach { count ->
            val enabled = count == 1 || canAfford(count)
            val active = selectedBatch == count
            Surface(
                onClick = { if (enabled) onSelect(count) },
                enabled = enabled,
                shape = RoundedCornerShape(6.dp),
                color = when {
                    active -> FieldMenuDesign.primaryActionFill
                    enabled -> FieldMenuDesign.deepCard
                    else -> FieldMenuDesign.shell
                },
                border = BorderStroke(
                    1.dp,
                    when {
                        active -> FieldMenuDesign.gold
                        enabled -> FieldMenuDesign.cyan.copy(alpha = 0.45f)
                        else -> FieldMenuDesign.subtleBorder.copy(alpha = 0.35f)
                    }
                )
            ) {
                Text(
                    text = "×$count",
                    color = when {
                        active -> FieldMenuDesign.gold
                        enabled -> FieldMenuDesign.text
                        else -> secondaryText().copy(alpha = 0.45f)
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ModernTinkerSchematics(
    recipes: List<TinkeringRecipeUi>,
    unknown: List<TinkeringRecipeUi>,
    onOpenWorkbench: (String) -> Unit,
    onViewed: (String) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var showDiscoveries by rememberSaveable { mutableStateOf(false) }
    var showAllClues by rememberSaveable { mutableStateOf(false) }
    var selectedRecipeId by rememberSaveable { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(999.dp),
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = com.example.starborn.ui.components.StarbornDialogTokens.Sky,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = if (query.isNotEmpty()) {
                {
                    IconButton(onClick = { query = "" }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear search",
                            tint = FieldMenuDesign.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            } else null,
            placeholder = {
                Text(
                    text = "Search schematics…",
                    color = FieldMenuDesign.textMuted,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color(0xFF0A1422),
                unfocusedContainerColor = Color(0xFF09121F),
                focusedBorderColor = com.example.starborn.ui.components.StarbornDialogTokens.Sky.copy(alpha = 0.70f),
                unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                focusedTextColor = com.example.starborn.ui.components.StarbornDialogTokens.Cream,
                unfocusedTextColor = com.example.starborn.ui.components.StarbornDialogTokens.Cream,
                cursorColor = com.example.starborn.ui.components.StarbornDialogTokens.Sky
            )
        )
        Text(
            text = "LEARNED SCHEMATICS · ${recipes.size}",
            color = com.example.starborn.ui.components.StarbornDialogTokens.Sky,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                fontFeatureSettings = "tnum"
            )
        )
        if (recipes.isEmpty()) {
            Text(
                text = "Discover a schematic at the workbench or loot a blueprint in the field to unlock it here.",
                color = secondaryText(),
                style = MaterialTheme.typography.bodySmall
            )
        }
        val shown = recipes
            .filter { it.name.contains(query.trim(), ignoreCase = true) }
            .sortedBy { it.name }
        if (shown.isEmpty() && recipes.isNotEmpty()) {
            Text(
                text = "No learned schematic matches your search.",
                color = secondaryText(),
                style = MaterialTheme.typography.bodySmall
            )
        }
        shown.forEach { recipe ->
            key(recipe.id) {
                val expanded = selectedRecipeId == recipe.id
                val statusColor = if (recipe.canCraft) FieldMenuDesign.mint else secondaryText()
                TinkerPanel(
                    borderColor = when {
                        expanded -> FieldMenuDesign.gold
                        recipe.canCraft -> FieldMenuDesign.mint.copy(alpha = 0.42f)
                        else -> null
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                selectedRecipeId = if (expanded) null else recipe.id
                                if (!expanded) onViewed(recipe.id)
                            }
                            .heightIn(min = actionHeight())
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = rememberItemIconPainter(recipe.resultId, fallbackType = "component"),
                            contentDescription = null,
                            modifier = Modifier.size(40.dp)
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = recipe.name,
                                    color = com.example.starborn.ui.components.StarbornDialogTokens.Cream,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.5.sp
                                    ),
                                    modifier = Modifier.weight(1f, fill = false),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = tinkeringEffectSummary(recipe),
                                color = secondaryText(),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp
                                ),
                                maxLines = if (expanded) 4 else 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (recipe.isNew) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = FieldMenuDesign.gold.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, FieldMenuDesign.gold.copy(alpha = 0.58f))
                                ) {
                                    Text(
                                        text = "NEW",
                                        color = FieldMenuDesign.gold,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        ),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = statusColor.copy(alpha = if (recipe.canCraft) 0.16f else 0.08f),
                                border = BorderStroke(
                                    1.dp,
                                    statusColor.copy(alpha = if (recipe.canCraft) 0.58f else 0.28f)
                                )
                            ) {
                                Text(
                                    text = if (recipe.canCraft) "READY" else "PARTS",
                                    color = statusColor,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    ),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    if (expanded) {
                        TinkerRequirements(recipe.ingredients)
                        if (recipe.equipmentComparison.isNotEmpty()) {
                            ModComparisonPanel(recipe.equipmentComparison)
                        }
                        recipe.description?.takeIf { it.isNotBlank() }?.let {
                            Text(it, color = secondaryText(), style = MaterialTheme.typography.bodySmall)
                        }
                        recipe.sharedCookingNotes.forEach { note ->
                            Text(note, color = FieldMenuDesign.ember, style = MaterialTheme.typography.labelSmall)
                        }
                        com.example.starborn.ui.components.StarbornDialogPrimaryButton(
                            label = "Open in Workbench",
                            onClick = { onOpenWorkbench(recipe.id) },
                            tone = StarbornDialogTone.SKY,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = actionHeight())
                        )
                    }
                }
            }
        }
        if (unknown.isNotEmpty()) {
            val matchingUnknown = unknown.filter { it.name.contains(query.trim(), ignoreCase = true) }
            val relevantUnknown = matchingUnknown.filter { it.isRelevantDiscovery }
            val visibleUnknown = if (query.isNotBlank() || showAllClues || relevantUnknown.isEmpty()) matchingUnknown else relevantUnknown
            val hiddenClueCount = (matchingUnknown.size - visibleUnknown.size).coerceAtLeast(0)
            com.example.starborn.ui.components.StarbornDialogGhostButton(
                label = if (showDiscoveries) "Hide Discovery Clues" else "Discovery Clues · ${visibleUnknown.size}",
                onClick = { showDiscoveries = !showDiscoveries },
                accentColor = FieldMenuDesign.gold,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = actionHeight())
            )
            if (showDiscoveries) {
                visibleUnknown.forEach { recipe ->
                    TinkerPanel {
                        Text(
                            recipe.name,
                            color = FieldMenuDesign.text,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            if (recipe.requiresSchematic) "Requires a schematic" else "Discover at the workbench",
                            color = FieldMenuDesign.gold,
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            recipe.discoveryHint ?: "Try combining the base item with compatible components.",
                            color = secondaryText(),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                if (query.isBlank() && (hiddenClueCount > 0 || (showAllClues && relevantUnknown.isNotEmpty() && relevantUnknown.size < matchingUnknown.size))) {
                    OutlinedButton(
                        onClick = { showAllClues = !showAllClues },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = actionHeight()),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            if (showAllClues) "Show only clues for owned base parts (${relevantUnknown.size})"
                            else "Show all ${matchingUnknown.size} discovery clues (+$hiddenClueCount locked)"
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ModernTinkerScrap(items: List<TinkeringItemChoice>, onScrap: (String) -> Unit) {
    var pendingId by rememberSaveable { mutableStateOf<String?>(null) }
    val pending = items.firstOrNull { it.id == pendingId }
    pending?.let { item ->
        StarbornDialog(
            onDismissRequest = { pendingId = null },
            title = "Scrap ${item.name}?",
            kicker = "Salvage Confirmation",
            tone = StarbornDialogTone.CORAL,
            bodyText = "${item.scrapSummary()} · Recover:\n${item.salvage.joinToString("\n")}",
            actions = {
                StarbornDialogActionRow(
                    primaryLabel = "Scrap One",
                    onPrimary = { pendingId = null; onScrap(item.id) },
                    tone = StarbornDialogTone.CORAL,
                    dismissLabel = "Keep Item",
                    onDismiss = { pendingId = null }
                )
            }
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TinkerPanel(
            borderColor = com.example.starborn.ui.components.StarbornDialogTokens.Coral.copy(alpha = 0.34f),
            hairlineTone = StarbornDialogTone.CORAL
        ) {
            Text(
                text = "SALVAGE & RECOVERY",
                color = com.example.starborn.ui.components.StarbornDialogTokens.Coral,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp
                )
            )
            Text(
                text = "Break down spare gear for components. Quest tools and equipped gear are protected.",
                color = secondaryText(),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            )
        }
        if (items.isEmpty()) {
            TinkerPanel {
                Text(
                    text = "No scrappable items in your pack.",
                    color = secondaryText(),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp)
                )
            }
        }
        items.forEach { item ->
            key(item.id) {
                TinkerPanel {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = rememberItemIconPainter(item.id, fallbackType = item.id),
                            contentDescription = null,
                            modifier = Modifier.size(32.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                item.name,
                                color = FieldMenuDesign.text,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                "${item.scrapSummary()} · Recover ${item.salvage.joinToString(", ")}",
                                color = FieldMenuDesign.mint,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        OutlinedButton(
                            onClick = { pendingId = item.id },
                            modifier = Modifier.heightIn(min = actionHeight()),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, FieldMenuDesign.coral.copy(alpha = 0.65f))
                        ) {
                            Text("Scrap one", color = FieldMenuDesign.coral, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ModernFieldGuidePanel(
    state: TinkeringUiState,
    fishingJournal: List<com.example.starborn.domain.fishing.FishingJournalEntry>
) {
    var section by rememberSaveable { mutableStateOf("provisions") }
    val allSpecies = fishingJournal.flatMap { it.species }.distinctBy { it.itemId }
    val caughtSpecies = allSpecies.count { it.caught }
    val cleanWaters = fishingJournal.count { zone -> zone.species.any { it.clean } }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Upgraded Frontier Mastery Card with visual progress bars
        val tinkerTarget = com.example.starborn.domain.crafting.CraftingService.MASTER_MACHINIST_SCHEMATICS
        val hearthTarget = com.example.starborn.domain.crafting.CraftingService.SEASONED_GALLEY_HEARTHS
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, com.example.starborn.ui.components.StarbornDialogTokens.Sky.copy(alpha = 0.34f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(
                                com.example.starborn.ui.components.StarbornDialogTokens.MidnightTop.copy(alpha = 0.96f),
                                com.example.starborn.ui.components.StarbornDialogTokens.MidnightBottom.copy(alpha = 0.98f)
                            )
                        )
                    )
            ) {
                com.example.starborn.ui.components.StarbornDialogHairline(tone = StarbornDialogTone.SKY)
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    Text(
                        text = "FRONTIER MASTERY",
                        color = com.example.starborn.ui.components.StarbornDialogTokens.Sky,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                    )
                    MasteryProgressRow(
                        label = if (state.isMasterMachinistUnlocked) "Tinkering · Master Machinist" else "Tinkering Schematics",
                        valueText = "${state.learnedSchematicCount} / ${if (state.isMasterMachinistUnlocked) state.totalSchematicCount.coerceAtLeast(state.learnedSchematicCount) else tinkerTarget}",
                        progress = if (state.isMasterMachinistUnlocked) 1f else (state.learnedSchematicCount.toFloat() / tinkerTarget.coerceAtLeast(1)),
                        accent = if (state.isMasterMachinistUnlocked) com.example.starborn.ui.components.StarbornDialogTokens.Emerald else com.example.starborn.ui.components.StarbornDialogTokens.Sky,
                        perk = if (state.isMasterMachinistUnlocked) "+25% Gadget Masterwork · +1 Scrap" else "Unlock Master Machinist at $tinkerTarget schematics"
                    )
                    MasteryProgressRow(
                        label = if (state.isSeasonedGalleyUnlocked) "Cooking · Seasoned Galley" else "Frontier Hearths",
                        valueText = "${state.discoveredHearths} / $hearthTarget",
                        progress = (state.discoveredHearths.toFloat() / hearthTarget.coerceAtLeast(1)).coerceIn(0f, 1f),
                        accent = com.example.starborn.ui.components.StarbornDialogTokens.Ember,
                        perk = if (state.isSeasonedGalleyUnlocked) "25% Masterwork meal portions" else "Unlock Seasoned Galley at $hearthTarget hearths"
                    )
                    if (fishingJournal.isNotEmpty() && allSpecies.isNotEmpty()) {
                        MasteryProgressRow(
                            label = "Fishing · Native Species",
                            valueText = "$caughtSpecies / ${allSpecies.size}",
                            progress = (caughtSpecies.toFloat() / allSpecies.size.coerceAtLeast(1)).coerceIn(0f, 1f),
                            accent = com.example.starborn.ui.components.StarbornDialogTokens.Gold,
                            perk = "$cleanWaters / ${fishingJournal.size} frontier waters cleared"
                        )
                    }
                    state.activeMealSummary?.let { active ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = com.example.starborn.ui.components.StarbornDialogTokens.Ember.copy(alpha = 0.11f),
                            border = BorderStroke(1.dp, com.example.starborn.ui.components.StarbornDialogTokens.Ember.copy(alpha = 0.34f))
                        ) {
                            Text(
                                text = "Active Well-Fed · $active",
                                color = com.example.starborn.ui.components.StarbornDialogTokens.Cream,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Capsule Sub-Section Toggle (Provisions / Catch Log)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(999.dp),
            color = Color(0xE6060C14),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth().padding(3.dp)
            ) {
                listOf("provisions" to "Provisions (${state.provisionGuide.size})", "fishing" to "Catch Log").forEach { (id, label) ->
                    val active = section == id
                    val pillAccent = if (id == "fishing") FieldMenuDesign.gold else FieldMenuDesign.cyan
                    Surface(
                        onClick = { section = id },
                        shape = RoundedCornerShape(999.dp),
                        color = if (active) pillAccent.copy(alpha = 0.18f) else Color.Transparent,
                        border = if (active) BorderStroke(1.dp, pillAccent.copy(alpha = 0.58f)) else null,
                        modifier = Modifier.weight(1f).heightIn(min = 38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)) {
                            Text(
                                text = label,
                                color = if (active) com.example.starborn.ui.components.StarbornDialogTokens.Cream else secondaryText(),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold)
                            )
                        }
                    }
                }
            }
        }

        if (section == "provisions") {
            Text(
                text = "Read-only field reference for shopping & foraging. Visit a cooking hearth to prepare meals or craft snacks.",
                color = secondaryText(),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp
                )
            )
            state.provisionGuide.forEach { entry ->
                val statusText = when {
                    entry.snackOwned -> "OWNED"
                    entry.canCook -> "READY"
                    else -> "NEED PARTS"
                }
                val statusColor = when {
                    entry.snackOwned -> FieldMenuDesign.cyan
                    entry.canCook -> FieldMenuDesign.mint
                    else -> FieldMenuDesign.coral
                }
                TinkerPanel {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Image(
                            painter = rememberItemIconPainter(entry.resultId, fallbackType = "food"),
                            contentDescription = null,
                            modifier = Modifier.size(32.dp)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = entry.name,
                                color = com.example.starborn.ui.components.StarbornDialogTokens.Cream,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            )
                            Text(
                                text = if (entry.category == "snack") "Combat Snack" else "Party Meal",
                                color = secondaryText(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = statusColor.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f))
                        ) {
                            Text(statusText, color = statusColor, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp), modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                        }
                    }
                    Text(
                        text = entry.effectHeadline,
                        color = FieldMenuDesign.ember,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        entry.ingredients.forEach { req ->
                            val enough = req.available >= req.required
                            val c = if (enough) FieldMenuDesign.mint else FieldMenuDesign.coral
                            Surface(
                                color = FieldMenuDesign.deepCard,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, c.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    "${req.label} ${req.available}/${req.required}" + if (enough) " ✓" else "",
                                    color = if (enough) FieldMenuDesign.text else FieldMenuDesign.coral,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
            if (state.undiscoveredProvisionCount > 0) {
                Text(
                    text = "+${state.undiscoveredProvisionCount} regional specialties remain undiscovered at frontier cooking hearths.",
                    color = FieldMenuDesign.gold,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        } else {
            if (fishingJournal.isEmpty()) {
                TinkerPanel {
                    Text(
                        "Explore frontier waters to begin recording native species.",
                        color = secondaryText(),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            } else {
                fishingJournal.forEach { zone ->
                    val loggedCount = zone.species.count { it.caught }
                    val zonePillColor = when {
                        zone.species.isNotEmpty() && loggedCount >= zone.species.size -> com.example.starborn.ui.components.StarbornDialogTokens.Emerald
                        loggedCount > 0 -> com.example.starborn.ui.components.StarbornDialogTokens.Sky
                        else -> com.example.starborn.ui.components.StarbornDialogTokens.Muted
                    }
                    TinkerPanel(borderColor = com.example.starborn.ui.components.StarbornDialogTokens.Sky.copy(alpha = 0.28f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = zone.name,
                                color = com.example.starborn.ui.components.StarbornDialogTokens.Cream,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = zonePillColor.copy(alpha = if (loggedCount > 0) 0.14f else 0.08f),
                                border = BorderStroke(1.dp, zonePillColor.copy(alpha = if (loggedCount > 0) 0.44f else 0.26f))
                            ) {
                                Text(
                                    text = "$loggedCount / ${zone.species.size} LOGGED",
                                    color = zonePillColor,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            zone.species.forEach { sp ->
                                val badge = when {
                                    sp.clean -> "CLEAN ✓"
                                    sp.caught -> "CAUGHT"
                                    else -> "UNRECORDED"
                                }
                                val badgeColor = when {
                                    sp.clean -> com.example.starborn.ui.components.StarbornDialogTokens.Emerald
                                    sp.caught -> com.example.starborn.ui.components.StarbornDialogTokens.Sky
                                    else -> secondaryText()
                                }
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(11.dp),
                                    color = Color.White.copy(alpha = 0.035f),
                                    border = BorderStroke(1.dp, badgeColor.copy(alpha = if (sp.caught) 0.28f else 0.12f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            modifier = Modifier.size(34.dp),
                                            shape = RoundedCornerShape(9.dp),
                                            color = badgeColor.copy(alpha = 0.13f),
                                            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.34f))
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                if (sp.caught) {
                                                    Image(
                                                        painter = rememberItemIconPainter(sp.itemId, fallbackType = "fish"),
                                                        contentDescription = null,
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                } else {
                                                    Text(
                                                        text = "?",
                                                        color = secondaryText(),
                                                        style = MaterialTheme.typography.titleSmall.copy(
                                                            fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = if (sp.caught) sp.name else "???",
                                            color = if (sp.caught) com.example.starborn.ui.components.StarbornDialogTokens.Cream else secondaryText(),
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = if (sp.caught) FontWeight.SemiBold else FontWeight.Normal
                                            ),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = badgeColor.copy(alpha = 0.15f),
                                            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.48f))
                                        ) {
                                            Text(
                                                text = badge,
                                                color = badgeColor,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp
                                                ),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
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
    }
}

@Composable
private fun MasteryProgressRow(
    label: String,
    valueText: String,
    progress: Float,
    accent: Color,
    perk: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = com.example.starborn.ui.components.StarbornDialogTokens.Cream,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                ),
                modifier = Modifier.weight(1f)
            )
            Text(
                text = valueText,
                color = accent,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                )
            )
        }
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = accent,
            trackColor = Color.Black.copy(alpha = 0.52f),
            gapSize = 0.dp,
            drawStopIndicator = {}
        )
        Text(
            text = perk,
            color = secondaryText(),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp)
        )
    }
}

