package com.example.starborn.ui.tinkering

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.launch
import com.example.starborn.domain.inventory.ModEquipResult
import com.example.starborn.domain.inventory.ModLocation
import com.example.starborn.domain.inventory.ModSlotComparison
import com.example.starborn.feature.crafting.*
import com.example.starborn.feature.exploration.ui.menu.FieldMenuDesign as Palette
import com.example.starborn.ui.crafting.IngredientSourcesDialog

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TinkeringJobs(
    state: TinkeringUiState,
    manual: Boolean,
    onToggleManual: () -> Unit,
    onCraft: (String, Int) -> Unit,
    focusedRecipeId: String?,
    onClearFocus: () -> Unit,
    onLoadAssembly: (String) -> Unit,
    onSelectFilter: ((TinkeringFilter) -> Unit)? = null,
    largeTouchTargets: Boolean = false,
    highContrast: Boolean = false,
    showManualToggle: Boolean = true,
    compare: @Composable (List<ModSlotComparison>) -> Unit,
    itemArt: @Composable (String, Modifier) -> Unit
) {
    if (state.isTutorialActive) return
    val touchHeight = if (largeTouchTargets) 56.dp else 44.dp
    if (manual) {
        if (showManualToggle) {
            TextButton(onToggleManual, Modifier.heightIn(min = touchHeight)) {
                Text("Quick Craft", color = Palette.gold)
            }
        }
        return
    }

    val jobs = remember(state.learnedRecipes, state.lockedRecipes, state.inventory, state.filter) { state.workbenchJobs() }
    val allJobs = remember(state.learnedRecipes, state.lockedRecipes, state.inventory) {
        state.copy(filter = TinkeringFilter.ALL).workbenchJobs()
    }
    val hasRepairs = remember(allJobs) { allJobs.any { it.category == "repair" } }
    val hasGear = remember(allJobs) { allJobs.any { it.category != "repair" } }
    val readyCount = jobs.count { it.canCraft }
    var onlyCraftable by rememberSaveable { mutableStateOf(false) }
    val focused = state.learnedRecipes.firstOrNull { it.id == focusedRecipeId }
    val visible = when {
        focused != null -> listOf(focused)
        onlyCraftable -> jobs.filter { it.canCraft }
        else -> jobs
    }
    val muted = if (highContrast) Palette.text else Palette.textMuted
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (focused != null) {
            TextButton(onClearFocus, Modifier.heightIn(min = touchHeight)) {
                Text("Back to builds", color = Palette.cyan)
            }
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                val allLabel = when (state.filter) {
                    TinkeringFilter.ALL -> "All builds"
                    TinkeringFilter.REPAIR -> "All repairs"
                    TinkeringFilter.GEAR -> "All gear & mods"
                }
                BuildFilter(allLabel, !onlyCraftable, touchHeight) { onlyCraftable = false }
                BuildFilter("Craftable now · $readyCount", onlyCraftable, touchHeight) { onlyCraftable = true }
                if (showManualToggle) {
                    TextButton(
                        onToggleManual,
                        modifier = Modifier.heightIn(min = touchHeight),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Text("Assemble", color = Palette.cyan, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            if (onSelectFilter != null && ((hasRepairs && hasGear) || state.filter != TinkeringFilter.ALL)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    TinkeringFilter.entries.forEach { category ->
                        val selected = state.filter == category
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectFilter(category) },
                            label = {
                                Text(
                                    text = when (category) {
                                        TinkeringFilter.ALL -> "All types"
                                        TinkeringFilter.REPAIR -> "Repairs"
                                        TinkeringFilter.GEAR -> "Gear & mods"
                                    },
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            modifier = Modifier
                                .heightIn(min = if (largeTouchTargets) 44.dp else 36.dp)
                                .testTag("tinker-filter-${category.name.lowercase()}"),
                            shape = RoundedCornerShape(999.dp),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = Palette.subtleBorder,
                                selectedBorderColor = Palette.gold.copy(alpha = 0.72f)
                            ),
                            colors = FilterChipDefaults.filterChipColors(
                                labelColor = muted,
                                selectedLabelColor = Palette.gold,
                                selectedContainerColor = Palette.gold.copy(alpha = 0.14f)
                            )
                        )
                    }
                }
            }
        }
        if (visible.isEmpty()) {
            Text(
                if (onlyCraftable) "You don’t have parts for any builds yet."
                else "Learn a schematic or find a repairable item to start building.",
                color = muted,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        }
        visible.forEach { job ->
            key(job.id) {
                WorkbenchBuildCard(
                    job = job,
                    onCraft = { quantity -> onCraft(job.id, quantity) },
                    onLoadAssembly = if (job.id == focused?.id) ({ onLoadAssembly(job.id) }) else null,
                    touchHeight = touchHeight,
                    highContrast = highContrast,
                    compare = compare,
                    itemArt = itemArt
                )
            }
        }
    }
}

@Composable
private fun BuildFilter(
    label: String,
    selected: Boolean,
    height: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) Palette.cyan.copy(alpha = 0.18f) else Color(0xD10A121E),
        border = BorderStroke(
            1.dp,
            if (selected) Palette.cyan.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.14f)
        ),
        modifier = Modifier.heightIn(min = if (height > 48.dp) 48.dp else 36.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                color = if (selected) Color(0xFFFDF3D7) else Palette.textMuted,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                )
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkbenchBuildCard(
    job: TinkeringRecipeUi,
    onCraft: (Int) -> Unit,
    onLoadAssembly: (() -> Unit)?,
    touchHeight: androidx.compose.ui.unit.Dp,
    highContrast: Boolean,
    compare: @Composable (List<ModSlotComparison>) -> Unit,
    itemArt: @Composable (String, Modifier) -> Unit
) {
    var showComparison by rememberSaveable { mutableStateOf(false) }
    var sourceLabel by rememberSaveable { mutableStateOf<String?>(null) }
    var quantity by rememberSaveable { mutableIntStateOf(1) }
    val effectiveQuantity = quantity.coerceAtMost(maxOf(1, job.maxCraftableBatch))
    LaunchedEffect(effectiveQuantity) { quantity = effectiveQuantity }
    val missingPart = job.ingredients.firstOrNull { it.label == sourceLabel && it.available < it.required }
    LaunchedEffect(missingPart) {
        if (missingPart == null) sourceLabel = null
    }
    if (missingPart != null) {
        IngredientSourcesDialog(
            ingredient = missingPart.label.removePrefix("Tool: "),
            sources = missingPart.sources,
            accent = Palette.gold,
            onDismiss = { sourceLabel = null }
        )
    }
    val firstDestination = job.equipmentComparison.firstOrNull { it.blockedReason == null }
    val statusColor = if (job.canCraft) Palette.mint else Palette.gold
    val muted = if (highContrast) Palette.text else Palette.textMuted
    val summary = tinkeringEffectSummary(job).lineSequence().firstOrNull { it.isNotBlank() }
        ?: job.description?.lineSequence()?.firstOrNull { it.isNotBlank() }
    val craftAction: @Composable () -> Unit = {
        Button(
            onClick = { onCraft(effectiveQuantity) },
            enabled = job.canCraft,
            modifier = Modifier.heightIn(min = touchHeight).testTag("tinker-job-craft-${job.id}"),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(
                1.dp,
                if (job.canCraft) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.12f)
            ),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Transparent,
                contentColor = Color(0xFF161005),
                disabledContainerColor = Color.Transparent,
                disabledContentColor = Palette.textMuted.copy(alpha = 0.55f)
            ),
            contentPadding = PaddingValues(0.dp)
        ) {
            Box(
                modifier = Modifier
                    .heightIn(min = touchHeight)
                    .background(
                        if (job.canCraft) {
                            Brush.verticalGradient(listOf(Color(0xFFF3CB78), Color(0xFFDDA543)))
                        } else {
                            Brush.verticalGradient(listOf(Color(0xFF1C293B), Color(0xFF131D2B)))
                        }
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tinkeringActionLabel(job.category, job.method, job.resultId, effectiveQuantity),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                )
            }
        }
    }
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("tinker-job-${job.id}"),
        color = if (highContrast) Color.Black else Color.Transparent,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (job.canCraft) Palette.mint.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.14f))
    ) {
        BoxWithConstraints {
            val actionBesideArt = maxWidth >= 540.dp
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (highContrast) {
                            Brush.verticalGradient(listOf(Color.Black, Color.Black))
                        } else {
                            Brush.verticalGradient(listOf(Color(0xF00D1829), Color(0xF5070E18)))
                        }
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, statusColor, Color.Transparent)
                            )
                        )
                )
                Column(
                    Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF070F1B),
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.34f)),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(
                                Modifier.background(
                                    Brush.radialGradient(listOf(statusColor.copy(alpha = 0.18f), Color.Transparent))
                                ),
                                contentAlignment = Alignment.Center
                            ) { itemArt(job.resultId, Modifier.size(44.dp)) }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = job.name,
                                color = Color(0xFFFDF3D7),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.5.sp)
                            )
                            summary?.let {
                                Text(
                                    text = it,
                                    color = muted,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp
                                    ),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (actionBesideArt) craftAction()
                    }

                if (job.ingredients.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        job.ingredients.forEach { req ->
                            val tool = req.label.startsWith("Tool: ")
                            val name = req.label.removePrefix("Tool: ")
                            val required = if (tool) req.required else req.required * effectiveQuantity
                            if (req.available >= required) {
                                BuildTag(if (tool) "$name · tool" else "$name ×$required", muted)
                            } else {
                                MissingPartTag(job.id, req, required, touchHeight) { sourceLabel = req.label }
                            }
                        }
                    }
                }
                if (!job.canCraft && (job.requiresSchematic && !job.learned ||
                        job.ingredients.none { it.available < it.required })
                ) {
                    Text(tinkeringAvailability(job), color = Palette.gold, style = MaterialTheme.typography.bodySmall)
                }

                if (firstDestination != null && !showComparison) {
                    val changes = firstDestination.statChanges
                    val inlineChanges = changes.take(2)
                    val effect = firstDestination.effectLines.firstOrNull()
                    if (inlineChanges.isNotEmpty() || effect != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(firstDestination.target.label, color = muted, style = MaterialTheme.typography.labelSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                inlineChanges.forEach { (label, gain) ->
                                    BuildTag(label, if (gain) Palette.mint else Palette.coral)
                                }
                                if (inlineChanges.isEmpty() && effect != null) BuildTag(effect, Palette.cyan)
                            }
                        }
                    }
                }
                if (showComparison) compare(job.equipmentComparison)

                if (!actionBesideArt || job.equipmentComparison.isNotEmpty() ||
                    onLoadAssembly != null || job.maxCraftableBatch > 1
                ) FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    if (onLoadAssembly != null) {
                        TextButton(onLoadAssembly, Modifier.heightIn(min = touchHeight)) {
                            Text("Load assembly", color = Palette.cyan)
                        }
                    }
                    if (job.equipmentComparison.isNotEmpty()) {
                        TextButton(
                            onClick = { showComparison = !showComparison },
                            modifier = Modifier.heightIn(min = touchHeight).testTag("tinker-job-compare-${job.id}")
                        ) { Text(if (showComparison) "Hide comparison" else "Compare slots", color = Palette.cyan) }
                    }
                    if (job.maxCraftableBatch > 1) {
                        BuildQuantity(job.id, effectiveQuantity, job.maxCraftableBatch, touchHeight) { quantity = it }
                    }
                    if (!actionBesideArt) craftAction()
                }
                }
            }
        }
    }
}

@Composable
private fun MissingPartTag(
    recipeId: String,
    part: TinkeringRequirementStatus,
    required: Int,
    touchHeight: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    val name = part.label.removePrefix("Tool: ")
    val color = Palette.coral
    Surface(
        onClick = onClick,
        modifier = Modifier.heightIn(min = touchHeight)
            .testTag("tinker-job-source-$recipeId-$name")
            .semantics { contentDescription = "$name, ${part.available} of $required. Show sources." },
        color = color.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.Place, null, Modifier.size(16.dp), tint = color)
            Text("$name ${part.available}/$required", color = color, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun BuildQuantity(
    recipeId: String,
    quantity: Int,
    maxQuantity: Int,
    touchHeight: androidx.compose.ui.unit.Dp,
    onSelect: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.heightIn(min = touchHeight).testTag("tinker-job-quantity-$recipeId")
        ) { Text("Quantity ×$quantity", color = Palette.text) }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            (1..maxQuantity).forEach { count ->
                DropdownMenuItem(
                    text = { Text("×$count") },
                    onClick = { onSelect(count); expanded = false },
                    modifier = Modifier.testTag("tinker-job-quantity-$recipeId-$count")
                )
            }
        }
    }
}

@Composable
private fun BuildTag(label: String, tint: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = tint.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.24f)),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            label, color = tint, style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TinkeringBuildReveal(
    build: TinkeringBuildUi,
    onDismiss: () -> Unit,
    equip: (ModLocation, ModLocation?) -> ModEquipResult,
    onPlayAudio: (String) -> Unit,
    itemArt: @Composable (String, Modifier) -> Unit
) {
    var comparing by remember(build.itemId) { mutableStateOf(false) }
    var transfer by remember(build.itemId) { mutableStateOf<Pair<ModLocation, List<ModLocation>>?>(null) }
    var equipError by remember(build.itemId) { mutableStateOf<String?>(null) }
    val choices = build.comparisons.filter { it.blockedReason == null && it.equippedItemId != build.itemId }
    val isCryoRepair = build.itemId == "functional_cryo_inductor"
    val heroAccent = if (isCryoRepair) Color(0xFF63E6FF) else Palette.gold
    val heroSecondary = if (isCryoRepair) Color(0xFFB5F4FF) else Palette.cyan

    fun tryEquip(target: ModLocation, source: ModLocation? = null) {
        when (val result = equip(target, source)) {
            ModEquipResult.Success -> {
                onPlayAudio("equip_item")
                onDismiss()
            }
            is ModEquipResult.Rejected -> {
                transfer = null
                equipError = result.message
                onPlayAudio("error")
            }
            is ModEquipResult.TransferRequired -> transfer = target to result.sources
        }
    }

    fun back() {
        when {
            transfer != null -> transfer = null
            comparing -> comparing = false
            else -> onDismiss()
        }
    }

    Dialog(onDismissRequest = ::back) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.Transparent,
            shadowElevation = 20.dp,
            border = BorderStroke(1.2.dp, heroAccent.copy(alpha = 0.52f)),
            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth().testTag("tinkering-result")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xF80F1E34),
                                Color(0xFA091222),
                                Color(0xFC060C16)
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
                                listOf(Color.Transparent, heroAccent, heroSecondary, heroAccent, Color.Transparent)
                            )
                        )
                )
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 540.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    horizontalAlignment = if (comparing) Alignment.Start else Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                if (!comparing) {
                    // Centered eyebrow badge
                    Surface(
                        shape = CircleShape,
                        color = heroAccent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, heroAccent.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = if (isCryoRepair) "Coil repaired" else "Build complete",
                            color = heroSecondary,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            ),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                        )
                    }

                    // Magical animated hero item pedestal
                    MagicalBuildHeroPedestal(
                        itemId = build.itemId,
                        primaryAccent = heroAccent,
                        secondaryAccent = heroSecondary,
                        itemArt = itemArt
                    )

                    // Centered hero title
                    Text(
                        text = build.name + if (build.quantity > 1) " ×${build.quantity}" else "",
                        color = Color(0xFFFDF3D7),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            letterSpacing = 0.4.sp
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (isCryoRepair && build.cryoVentUnlocked) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF0A1D2E).copy(alpha = 0.86f),
                            border = BorderStroke(1.dp, Color(0xFF63E6FF).copy(alpha = 0.42f))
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
                                                listOf(Color.Transparent, Color(0xFF63E6FF), Palette.mint, Color.Transparent)
                                            )
                                        )
                                )
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = "✦ NEW SKILL · CRYO VENT",
                                        color = Color(0xFF7BE4FF),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.6.sp
                                        ),
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Cryo Vent applies Brittle. Follow up with a physical hit for 50% more damage.",
                                        color = Color(0xFFDCEEFB),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 13.5.sp,
                                            lineHeight = 19.sp
                                        ),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else if (!isCryoRepair) {
                        build.detail?.takeIf { it.isNotBlank() }?.let { detail ->
                            Text(
                                text = detail,
                                color = Palette.textMuted,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp
                                ),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                } else {
                    Text("Equip ${build.name}", color = Palette.text, style = MaterialTheme.typography.titleLarge)
                    val move = transfer
                    if (move == null) {
                        choices.forEach { option ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedButton(
                                    onClick = { tryEquip(option.target) },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) { Text(option.target.label, color = Palette.text) }
                                val details = MaterialTheme.typography.bodySmall
                                Text(option.equippedItemName?.let { "Replaces $it" } ?: "Empty slot",
                                    color = Palette.textMuted, style = details)
                                option.movingFrom?.let { Text("Moves from ${it.label}", color = Palette.gold, style = details) }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    option.statChanges.forEach { (label, gain) ->
                                        Text(label, color = if (gain) Palette.mint else Palette.coral, style = details)
                                    }
                                }
                                if (option.accuracyCapped) Text("Accuracy stays at 100% before enemy evasion",
                                    color = Palette.textMuted, style = details)
                                option.effectLines.forEach { Text(it, color = Palette.cyan, style = details) }
                                option.overrideNote?.let { Text(it, color = Palette.textMuted, style = details) }
                            }
                        }
                    } else {
                        Text("Move an equipped copy to ${move.first.label}?", color = Palette.textMuted)
                        move.second.forEach { source ->
                            OutlinedButton(onClick = { tryEquip(move.first, source) }, modifier = Modifier.fillMaxWidth()) {
                                Text("Move from ${source.label}", color = Palette.text)
                            }
                        }
                    }
                    equipError?.let { Text(it, color = Palette.coral) }
                }

                Spacer(Modifier.height(2.dp))
                if (!comparing && choices.isEmpty()) {
                    val ctaTop = if (isCryoRepair) Color(0xFF8BE8FF) else Color(0xFFF7D488)
                    val ctaBottom = if (isCryoRepair) Color(0xFF47BBE8) else Color(0xFFD4983A)
                    val ctaText = if (isCryoRepair) Color(0xFF04141F) else Color(0xFF191206)
                    Surface(
                        onClick = ::back,
                        shape = RoundedCornerShape(13.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("tinkering-result-continue")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.verticalGradient(listOf(ctaTop, ctaBottom)))
                                .padding(vertical = 13.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Done",
                                color = ctaText,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp
                                )
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = ::back,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, heroAccent.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("tinkering-result-continue")
                        ) {
                            Text(if (comparing) "Back" else "Done", color = heroSecondary, fontWeight = FontWeight.SemiBold)
                        }
                        if (!comparing && choices.isNotEmpty()) {
                            Button(
                                onClick = { comparing = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1.35f).heightIn(min = 48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Palette.gold, contentColor = Palette.shell)
                            ) {
                                Text("Compare & equip", fontWeight = FontWeight.Bold)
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
private fun MagicalBuildHeroPedestal(
    itemId: String,
    primaryAccent: Color,
    secondaryAccent: Color,
    itemArt: @Composable (String, Modifier) -> Unit
) {
    val popScale = remember(itemId) { Animatable(0.68f) }
    val burstProgress = remember(itemId) { Animatable(0f) }
    LaunchedEffect(itemId) {
        launch {
            popScale.animateTo(
                1f,
                spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow)
            )
        }
        launch {
            burstProgress.animateTo(1f, tween(560, easing = FastOutSlowInEasing))
        }
    }

    val infinite = rememberInfiniteTransition(label = "buildRevealMagic")
    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(16000, easing = LinearEasing)),
        label = "orbitAngle"
    )
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing)),
        label = "magicPhase"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "auraPulse"
    )
    val density = LocalDensity.current
    val bobPx = with(density) { (sin(phase * 2f * PI.toFloat()) * 4.dp.toPx()) }

    Box(
        modifier = Modifier.size(164.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            val maxR = size.minDimension * 0.5f

            // 1. Soft breathing magical ambient aura
            val glowR = maxR * 0.96f * pulse
            drawCircle(
                brush = Brush.radialGradient(
                    0f to secondaryAccent.copy(alpha = 0.34f),
                    0.42f to primaryAccent.copy(alpha = 0.20f),
                    0.78f to primaryAccent.copy(alpha = 0.05f),
                    1f to Color.Transparent,
                    center = center,
                    radius = glowR.coerceAtLeast(1f)
                ),
                radius = glowR,
                center = center
            )

            // 2. Rotating tapered starburst light rays
            val rayCount = 8
            val rayBaseRad = orbitAngle * (PI.toFloat() / 180f)
            for (i in 0 until rayCount) {
                val angle = rayBaseRad + i * (2f * PI.toFloat() / rayCount)
                val halfSpread = if (i % 2 == 0) 0.11f else 0.07f
                val innerR = maxR * 0.18f
                val outerR = maxR * (if (i % 2 == 0) 0.92f else 0.72f) * (0.94f + 0.06f * pulse)
                val rayPath = Path().apply {
                    moveTo(center.x + cos(angle - halfSpread) * innerR, center.y + sin(angle - halfSpread) * innerR)
                    lineTo(center.x + cos(angle) * outerR, center.y + sin(angle) * outerR)
                    lineTo(center.x + cos(angle + halfSpread) * innerR, center.y + sin(angle + halfSpread) * innerR)
                    close()
                }
                drawPath(
                    path = rayPath,
                    brush = Brush.radialGradient(
                        0f to secondaryAccent.copy(alpha = if (i % 2 == 0) 0.26f else 0.16f),
                        0.75f to primaryAccent.copy(alpha = 0.07f),
                        1f to Color.Transparent,
                        center = center,
                        radius = outerR.coerceAtLeast(1f)
                    )
                )
            }

            // 3. Dual concentric holographic orbital rings
            val outerRingR = maxR * 0.76f
            drawCircle(
                color = primaryAccent.copy(alpha = 0.28f),
                radius = outerRingR,
                center = center,
                style = Stroke(
                    width = 1.3.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f), orbitAngle * 0.85f)
                )
            )
            val innerRingR = maxR * 0.59f
            drawCircle(
                color = secondaryAccent.copy(alpha = 0.36f),
                radius = innerRingR,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
            // Small luminous orbital node dots riding the outer ring
            for (dotIdx in 0..2) {
                val a = rayBaseRad * 1.4f + dotIdx * (2f * PI.toFloat() / 3f)
                val p = Offset(center.x + cos(a) * outerRingR, center.y + sin(a) * outerRingR)
                drawCircle(color = secondaryAccent.copy(alpha = 0.9f), radius = 2.4.dp.toPx(), center = p)
                drawCircle(color = primaryAccent.copy(alpha = 0.32f), radius = 6.dp.toPx(), center = p)
            }

            // 4. Deep dark circular emblem disc so the item silhouette pops sharply
            val discR = maxR * 0.56f
            drawCircle(
                brush = Brush.radialGradient(
                    0f to Color(0xFF12273D).copy(alpha = 0.90f),
                    0.78f to Color(0xFF07111F).copy(alpha = 0.94f),
                    1f to Color(0xFF040A14).copy(alpha = 0.60f),
                    center = center,
                    radius = discR.coerceAtLeast(1f)
                ),
                radius = discR,
                center = center
            )

            // 5. Rising twinkling star-diamond motes around the item
            val moteCount = 10
            for (i in 0 until moteCount) {
                val t = (phase + i * 0.137f) % 1f
                val lifeAlpha = sin(t * PI.toFloat()).coerceIn(0f, 1f)
                val spreadX = ((i * 37 % 100) / 100f - 0.5f) * size.width * 0.78f
                val driftX = sin((t * 2f + i) * PI.toFloat()) * 4.dp.toPx()
                val mx = center.x + spreadX + driftX
                val my = center.y + maxR * 0.58f - t * maxR * 1.24f
                val r = (if (i % 3 == 0) 3.8.dp else 2.5.dp).toPx() * (0.65f + 0.35f * lifeAlpha)
                val moteColor = if (i % 2 == 0) secondaryAccent else primaryAccent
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
                drawPath(star, color = moteColor.copy(alpha = 0.88f * lifeAlpha))
            }

            // 6. One-shot entrance shockwave ring
            val bp = burstProgress.value
            if (bp in 0.01f..0.99f) {
                val waveR = maxR * (0.34f + 0.64f * bp)
                val waveAlpha = (1f - bp) * (1f - bp) * 0.78f
                drawCircle(
                    color = secondaryAccent.copy(alpha = waveAlpha),
                    radius = waveR,
                    center = center,
                    style = Stroke(width = (3.dp * (1f - bp * 0.65f)).toPx(), cap = StrokeCap.Round)
                )
            }
        }

        // Floating item artwork with entrance pop and gentle levitation
        Box(
            modifier = Modifier
                .size(92.dp)
                .graphicsLayer {
                    scaleX = popScale.value
                    scaleY = popScale.value
                    translationY = bobPx
                },
            contentAlignment = Alignment.Center
        ) {
            itemArt(itemId, Modifier.fillMaxSize())
        }
    }
}
