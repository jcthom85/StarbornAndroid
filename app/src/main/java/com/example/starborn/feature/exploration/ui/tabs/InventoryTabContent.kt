package com.example.starborn.feature.exploration.ui.tabs

import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Science
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.R
import com.example.starborn.domain.inventory.ModSlotComparison
import com.example.starborn.domain.inventory.GearRules
import com.example.starborn.domain.model.Equipment
import com.example.starborn.domain.model.Item
import com.example.starborn.domain.model.ItemEffect
import com.example.starborn.feature.exploration.ui.menu.LocalFieldMenuLargeTargets
import com.example.starborn.feature.exploration.ui.menu.LocalFieldMenuHighContrast
import com.example.starborn.feature.exploration.ui.menu.LocalFieldMenuReducedMotion
import com.example.starborn.feature.exploration.ui.menu.FieldMenuDesign
import com.example.starborn.feature.exploration.ui.menu.LocalModernFieldMenu
import com.example.starborn.feature.exploration.ui.MenuSectionCard
import com.example.starborn.feature.exploration.ui.components.ModernGearPicker
import com.example.starborn.feature.exploration.ui.components.EquipmentComparison
import com.example.starborn.feature.exploration.ui.components.GearSelectionDialog
import com.example.starborn.feature.exploration.ui.components.previewItemIconRes
import com.example.starborn.feature.exploration.ui.components.rememberItemIconPainter
import com.example.starborn.feature.exploration.viewmodel.InventoryPreviewItemUi
import com.example.starborn.feature.exploration.viewmodel.PartyMemberStatusUi
import com.example.starborn.ui.background.rememberAssetPainter
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.util.Locale
import kotlin.math.roundToInt

private enum class InventoryCarouselPage { SUPPLIES, GEAR, KEY_ITEMS }

private enum class SuppliesFilter(val label: String) {
    ALL("All"),
    FOOD("Food"),
    FIELD("Field"),
    CRAFT("Craft")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InventoryTabContent(
    inventoryItems: List<InventoryPreviewItemUi>,
    equippedItems: Map<String, String>,
    completedMilestones: Set<String>,
    equippedWeapons: Map<String, String>,
    equippedArmors: Map<String, String>,
    partyMembers: List<PartyMemberStatusUi>,
    accentColor: Color,
    borderColor: Color,
    onEquipItem: (String, String?, String) -> Unit,
    onEquipMod: (String, String?, String) -> Unit,
    onEquipWeapon: (String, String?) -> Unit,
    resolveWeaponItem: (String) -> Item?,
    onEquipArmor: (String, String?) -> Unit,
    resolveArmorItem: (String) -> Item?,
    onUseConsumable: (InventoryPreviewItemUi) -> Unit,
    onShowItemDetails: (InventoryPreviewItemUi) -> Unit,
    creditsLabel: String,
    compareMod: ((String) -> List<ModSlotComparison>)? = null,
    weaponLoadoutEffects: ((String, String) -> List<String>)? = null,
    isGearTutorialActive: Boolean = false
) {
    var page by rememberSaveable {
        mutableStateOf(if (isGearTutorialActive) InventoryCarouselPage.GEAR else InventoryCarouselPage.SUPPLIES)
    }
    val modernMenu = LocalModernFieldMenu.current
    var retainTutorialGear by rememberSaveable { mutableStateOf(isGearTutorialActive) }
    LaunchedEffect(isGearTutorialActive) {
        if (isGearTutorialActive) retainTutorialGear = true
    }
    var suppliesFilter by rememberSaveable { mutableStateOf(SuppliesFilter.ALL) }
    val rawSupplies = remember(inventoryItems, modernMenu) {
        inventoryItems.filterNot { it.isKeyItem() || (modernMenu && (it.equipment != null || it.type.lowercase(Locale.ROOT) in setOf("weapon", "armor", "gear", "mod"))) }
    }
    val supplies = remember(rawSupplies, suppliesFilter) {
        when (suppliesFilter) {
            SuppliesFilter.ALL -> rawSupplies
            SuppliesFilter.FOOD -> rawSupplies.filter {
                com.example.starborn.domain.model.classifySupplyCategory(it.id, it.type) ==
                    com.example.starborn.domain.model.SupplyCategory.FOOD
            }
            SuppliesFilter.FIELD -> rawSupplies.filter {
                com.example.starborn.domain.model.classifySupplyCategory(it.id, it.type) ==
                    com.example.starborn.domain.model.SupplyCategory.FIELD
            }
            SuppliesFilter.CRAFT -> rawSupplies.filter {
                com.example.starborn.domain.model.classifySupplyCategory(it.id, it.type) ==
                    com.example.starborn.domain.model.SupplyCategory.CRAFT
            }
        }
    }
    val keyItems = remember(inventoryItems) { inventoryItems.filter { it.isKeyItem() } }
    MenuSectionCard(
        title = "Inventory Overview",
        accentColor = accentColor,
        borderColor = borderColor
    ) {
        InventoryCarouselToggle(
            current = page,
            onSelect = { page = it },
            accentColor = accentColor,
            borderColor = borderColor,
            isGearTutorialActive = isGearTutorialActive,
            showTutorialGear = retainTutorialGear
        )
        Spacer(modifier = Modifier.height(12.dp))
        when (page) {
            InventoryCarouselPage.SUPPLIES -> {
                val filterContent: @Composable () -> Unit = {
                    SuppliesFilter.entries.forEach { filterOption ->
                        val isSelected = suppliesFilter == filterOption
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) accentColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f),
                            border = BorderStroke(1.dp, if (isSelected) accentColor else borderColor.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { suppliesFilter = filterOption }
                        ) {
                            Text(
                                text = filterOption.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = if (LocalModernFieldMenu.current) 12.sp else 10.sp
                                ),
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.heightIn(min = if (LocalModernFieldMenu.current) 44.dp else 0.dp)
                                    .padding(horizontal = if (LocalModernFieldMenu.current) 10.dp else 8.dp, vertical = if (LocalModernFieldMenu.current) 8.dp else 4.dp)
                            )
                        }
                    }
                }
                if (LocalModernFieldMenu.current) {
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 8.dp).selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SuppliesFilter.entries.forEach { filter ->
                            val selected = suppliesFilter == filter
                            val tint = if (selected) FieldMenuDesign.gold else FieldMenuDesign.textMuted
                            val icon = when (filter) {
                                SuppliesFilter.ALL -> Icons.Default.Backpack
                                SuppliesFilter.FOOD -> Icons.Default.Restaurant
                                SuppliesFilter.FIELD -> Icons.Default.Science
                                SuppliesFilter.CRAFT -> Icons.Default.Settings
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .selectable(
                                        selected = selected,
                                        role = Role.Tab,
                                        onClick = { suppliesFilter = filter }
                                    ),
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) FieldMenuDesign.primaryActionFill else FieldMenuDesign.panel,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) FieldMenuDesign.gold.copy(alpha = 0.7f) else FieldMenuDesign.subtleBorder
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .heightIn(min = 50.dp)
                                        .padding(horizontal = 4.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = filter.label,
                                        color = if (selected) FieldMenuDesign.text else tint,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)) { filterContent() }
                }
                InventoryItemsPreview(
                    items = supplies,
                    accentColor = accentColor,
                    borderColor = borderColor,
                    emptyMessage = "No supplies found in this category.",
                    onItemClick = onUseConsumable,
                    onShowDetails = onShowItemDetails
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (!modernMenu) Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val compactCredits = remember(creditsLabel) {
                        val clean = creditsLabel.replace(Regex("\\s*credits", RegexOption.IGNORE_CASE), "").trim()
                        "$clean ¢"
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = compactCredits,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFFFC857),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
            InventoryCarouselPage.GEAR -> InventoryEquipmentPreview(
                inventoryItems = inventoryItems,
                equippedItems = equippedItems,
                completedMilestones = completedMilestones,
                equippedWeapons = equippedWeapons,
                equippedArmors = equippedArmors,
                partyMembers = partyMembers,
                borderColor = borderColor,
                accentColor = accentColor,
                onEquipItem = onEquipItem,
                onEquipMod = onEquipMod,
                onEquipWeapon = onEquipWeapon,
                resolveWeaponItem = resolveWeaponItem,
                onEquipArmor = onEquipArmor,
                resolveArmorItem = resolveArmorItem,
                compareMod = compareMod,
                weaponLoadoutEffects = weaponLoadoutEffects,
                isGearTutorialActive = isGearTutorialActive
            )
            InventoryCarouselPage.KEY_ITEMS -> InventoryItemsPreview(
                items = keyItems,
                accentColor = accentColor,
                borderColor = borderColor,
                emptyMessage = "No key items collected yet.",
                onShowDetails = onShowItemDetails
            )
        }
    }
}

@Composable
private fun InventoryCarouselToggle(
    current: InventoryCarouselPage,
    onSelect: (InventoryCarouselPage) -> Unit,
    accentColor: Color,
    borderColor: Color,
    isGearTutorialActive: Boolean = false,
    showTutorialGear: Boolean = isGearTutorialActive
) {
    val largeText = LocalDensity.current.fontScale >= 1.5f
    val scrollState = rememberScrollState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(BorderStroke(1.dp, borderColor.copy(alpha = 0.4f)), RoundedCornerShape(50.dp))
            .padding(6.dp)
            .then(if (largeText) Modifier.horizontalScroll(scrollState) else Modifier),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        InventoryCarouselButton(
            label = "Supplies",
            selected = current == InventoryCarouselPage.SUPPLIES,
            onClick = { onSelect(InventoryCarouselPage.SUPPLIES) },
            accentColor = accentColor,
            modifier = if (largeText) Modifier.padding(horizontal = 10.dp) else Modifier.weight(1f)
        )
        if (!LocalModernFieldMenu.current || showTutorialGear) InventoryCarouselButton(
            label = "Gear",
            selected = current == InventoryCarouselPage.GEAR,
            isTutorialBeacon = isGearTutorialActive && current != InventoryCarouselPage.GEAR,
            onClick = { onSelect(InventoryCarouselPage.GEAR) },
            accentColor = accentColor,
            modifier = if (largeText) Modifier.padding(horizontal = 10.dp) else Modifier.weight(1f)
        )
        InventoryCarouselButton(
            label = "Key Items",
            selected = current == InventoryCarouselPage.KEY_ITEMS,
            onClick = { onSelect(InventoryCarouselPage.KEY_ITEMS) },
            accentColor = accentColor,
            modifier = if (largeText) Modifier.padding(horizontal = 10.dp) else Modifier.weight(1f)
        )
    }
}

@Composable
private fun InventoryCarouselButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    accentColor: Color,
    isTutorialBeacon: Boolean = false,
    modifier: Modifier = Modifier
) {
    val background = when {
        selected -> accentColor.copy(alpha = 0.2f)
        isTutorialBeacon -> Color(0xFFFFC857).copy(alpha = 0.18f)
        else -> Color.Transparent
    }
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(40.dp))
            .clickable { onClick() },
        color = background,
        shape = RoundedCornerShape(40.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (isTutorialBeacon) {
                    Text(
                        text = "●",
                        color = Color(0xFFFFC857),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = when {
                        selected -> Color.White
                        isTutorialBeacon -> Color(0xFFFFC857)
                        else -> Color.White.copy(alpha = 0.8f)
                    }
                )
            }
        }
    }
}

@Composable
private fun InventoryItemsPreview(
    items: List<InventoryPreviewItemUi>,
    accentColor: Color,
    borderColor: Color,
    emptyMessage: String,
    onItemClick: ((InventoryPreviewItemUi) -> Unit)? = null,
    onShowDetails: (InventoryPreviewItemUi) -> Unit
) {
    if (items.isEmpty()) {
        Text(
            text = emptyMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.85f)
        )
        return
    }
    val itemRow: @Composable (InventoryPreviewItemUi) -> Unit = { item ->
            val modernMenuRow = LocalModernFieldMenu.current
            val isUsable = onItemClick != null && item.effect != null && !item.combatOnly
            val shape = RoundedCornerShape(18.dp)
            val iconPainter = rememberItemIconPainter(item.id, item.type)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(if (isUsable) Color.White.copy(alpha = 0.05f) else Color.Transparent)
                    .border(BorderStroke(1.dp, borderColor.copy(alpha = 0.35f)), shape)
                    .clickable(enabled = isUsable || modernMenuRow) {
                        if (modernMenuRow) onShowDetails(item) else onItemClick?.invoke(item)
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = iconPainter,
                        contentDescription = null,
                        modifier = Modifier
                            .size(28.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = (if (item.combatOnly) "Combat Consumable" else item.type.readableInventoryLabel()),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = if (isUsable) 0.7f else 0.5f)
                            )
                            if (item.isCombatSnack()) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = Color(0xFFFF9800).copy(alpha = 0.25f),
                                    border = BorderStroke(0.5.dp, Color(0xFFFFB74D))
                                ) {
                                    Text(
                                        text = item.effect?.cooldown?.takeIf { it > 0 }?.let { "Cooldown: ${it}T" } ?: "Snack",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                        color = Color(0xFFFFCC80),
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            } else if (item.isCookedMeal()) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = Color(0xFF4CAF50).copy(alpha = 0.25f),
                                    border = BorderStroke(0.5.dp, Color(0xFF81C784))
                                ) {
                                    Text(
                                        text = "Meal",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                        color = Color(0xFFA5D6A7),
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "x${item.quantity}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    IconButton(
                        onClick = { onShowDetails(item) },
                        modifier = Modifier.size(if (modernMenuRow) 48.dp else 36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "Item details",
                            tint = accentColor.copy(alpha = 0.94f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
    }
    if (LocalModernFieldMenu.current) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items.forEach { item -> key(item.id) { itemRow(item) } }
        }
    } else {
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 6.dp)) {
            items(items, key = { it.id }) { itemRow(it) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InventoryItemDetailsContent(
    item: InventoryPreviewItemUi,
    accentColor: Color,
    borderColor: Color,
    onUse: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalFieldMenuReducedMotion.current
    val highContrast = LocalFieldMenuHighContrast.current
    val stageTint = remember(item.id, item.type, item.equipment) {
        when {
            item.equipment != null || item.type.equals("weapon", true) ||
                item.type.equals("armor", true) || item.type.equals("accessory", true) -> FieldMenuDesign.gold
            item.isCombatSnack() || item.isCookedMeal() || item.type.equals("medicine", true) ||
                item.type.equals("consumable", true) -> FieldMenuDesign.mint
            item.isCraftingComponent() || item.isIngredientOrFish() -> FieldMenuDesign.ember
            else -> FieldMenuDesign.cyan
        }
    }
    var scanNonce by remember(item.id) { mutableIntStateOf(0) }
    val entryScale = remember(item.id) { Animatable(if (reducedMotion) 1f else 0.82f) }
    val scanSweep = remember(item.id) { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(item.id, scanNonce, reducedMotion) {
        if (reducedMotion) {
            entryScale.snapTo(1f)
            scanSweep.snapTo(1f)
            return@LaunchedEffect
        }
        if (scanNonce > 0) {
            entryScale.snapTo(1.08f)
        }
        entryScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)
        )
    }
    LaunchedEffect(item.id, scanNonce, reducedMotion) {
        if (reducedMotion) return@LaunchedEffect
        scanSweep.snapTo(0f)
        scanSweep.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 580, easing = LinearEasing)
        )
    }

    val floatPhase = if (reducedMotion) {
        0f
    } else {
        val infinite = rememberInfiniteTransition(label = "specimenFloat")
        infinite.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "specimenFloatPhase"
        ).value
    }

    val categoryLabel = (if (item.combatOnly) "Combat Consumable" else item.type.readableInventoryLabel())
        .uppercase(Locale.getDefault())

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = if (LocalModernFieldMenu.current) FieldMenuDesign.panel else Color(0xF0061018),
        border = BorderStroke(
            1.dp,
            if (highContrast) Color.White
            else if (LocalModernFieldMenu.current) stageTint.copy(alpha = 0.28f)
            else accentColor.copy(alpha = 0.48f)
        ),
        shadowElevation = if (LocalModernFieldMenu.current) 0.dp else 16.dp
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(
                            stageTint.copy(alpha = if (highContrast) 0f else 0.12f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.12f)
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Holographic Specimen Bay — large bespoke icon showcase with zero-G float & tap-to-rescan
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (highContrast) Color.Black else FieldMenuDesign.deepCard)
                    .border(
                        width = 1.dp,
                        color = if (highContrast) Color.White else stageTint.copy(alpha = 0.34f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { scanNonce += 1 }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Subtle tactical grid
                    if (!highContrast) {
                        val gridStep = 22.dp.toPx()
                        val gridColor = stageTint.copy(alpha = 0.06f)
                        var gx = gridStep
                        while (gx < size.width) {
                            drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), 1.dp.toPx())
                            gx += gridStep
                        }
                        var gy = gridStep
                        while (gy < size.height) {
                            drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), 1.dp.toPx())
                            gy += gridStep
                        }
                    }

                    // Radial specimen halo
                    val center = Offset(size.width / 2f, size.height * 0.47f)
                    if (!highContrast) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    stageTint.copy(alpha = 0.26f),
                                    stageTint.copy(alpha = 0.08f),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = size.minDimension * 0.62f
                            ),
                            radius = size.minDimension * 0.62f,
                            center = center
                        )
                    }

                    // Breathing ground contact pedestal glow (inversely linked to float height)
                    val glowScale = 1f - (floatPhase * 0.08f)
                    val glowAlpha = 0.24f - (floatPhase * 0.06f)
                    val ovalW = 92.dp.toPx() * glowScale
                    val ovalH = 14.dp.toPx() * glowScale
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                stageTint.copy(alpha = glowAlpha),
                                Color.Transparent
                            ),
                            center = Offset(size.width / 2f, size.height - 20.dp.toPx()),
                            radius = ovalW * 0.6f
                        ),
                        topLeft = Offset(size.width / 2f - ovalW / 2f, size.height - 20.dp.toPx() - ovalH / 2f),
                        size = Size(ovalW, ovalH)
                    )

                    // Precision corner HUD brackets
                    val pad = 10.dp.toPx()
                    val arm = 12.dp.toPx()
                    val stroke = 1.5.dp.toPx()
                    val bracketColor = stageTint.copy(alpha = 0.62f)
                    // Top-left
                    drawLine(bracketColor, Offset(pad, pad), Offset(pad + arm, pad), stroke)
                    drawLine(bracketColor, Offset(pad, pad), Offset(pad, pad + arm), stroke)
                    // Top-right
                    drawLine(bracketColor, Offset(size.width - pad, pad), Offset(size.width - pad - arm, pad), stroke)
                    drawLine(bracketColor, Offset(size.width - pad, pad), Offset(size.width - pad, pad + arm), stroke)
                    // Bottom-left
                    drawLine(bracketColor, Offset(pad, size.height - pad), Offset(pad + arm, size.height - pad), stroke)
                    drawLine(bracketColor, Offset(pad, size.height - pad), Offset(pad, size.height - pad - arm), stroke)
                    // Bottom-right
                    drawLine(bracketColor, Offset(size.width - pad, size.height - pad), Offset(size.width - pad - arm, size.height - pad), stroke)
                    drawLine(bracketColor, Offset(size.width - pad, size.height - pad), Offset(size.width - pad, size.height - pad - arm), stroke)
                }

                // Floating large bespoke icon
                val floatDp = floatPhase * 5.5f
                Image(
                    painter = rememberItemIconPainter(item.id, item.type),
                    contentDescription = item.name,
                    modifier = Modifier
                        .size(116.dp)
                        .graphicsLayer {
                            translationY = floatDp.dp.toPx()
                            val s = entryScale.value * (1f + floatPhase * 0.014f)
                            scaleX = s
                            scaleY = s
                        }
                )

                // Single-pass holographic scanline sweep on open / tap
                val sweep = scanSweep.value
                if (sweep in 0.001f..0.999f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val y = size.height * sweep
                        val trailHeight = 28.dp.toPx()
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.Transparent, stageTint.copy(alpha = 0.22f)),
                                startY = (y - trailHeight).coerceAtLeast(0f),
                                endY = y
                            ),
                            topLeft = Offset(0f, (y - trailHeight).coerceAtLeast(0f)),
                            size = Size(size.width, trailHeight.coerceAtMost(y))
                        )
                        drawLine(
                            color = stageTint.copy(alpha = 0.85f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.6.dp.toPx()
                        )
                    }
                }

                // Top-right quantity badge inside the bay
                if (item.quantity > 0) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(14.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = FieldMenuDesign.panel.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, stageTint.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "×${item.quantity}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = stageTint,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Title & category pill
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = stageTint.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, stageTint.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = categoryLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp
                            ),
                            color = stageTint,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (item.isCookedMeal()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFF4CAF50).copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, Color(0xFF81C784).copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = "MEAL",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp
                                ),
                                color = Color(0xFFA5D6A7),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    } else if (item.isCombatSnack()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFFF9800).copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, Color(0xFFFFB74D).copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = "SNACK",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp
                                ),
                                color = Color(0xFFFFCC80),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = item.description?.takeIf { it.isNotBlank() } ?: "No field description is available for this item.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.84f)
            )

            item.equipment?.let { gear ->
                gear.passiveText?.takeIf { it.isNotBlank() }?.let { passive ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = FieldMenuDesign.gold.copy(alpha = 0.13f),
                        border = BorderStroke(1.dp, FieldMenuDesign.gold.copy(alpha = 0.50f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "★ PASSIVE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                ),
                                color = FieldMenuDesign.gold
                            )
                            Text(
                                text = passive,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.94f)
                            )
                        }
                    }
                }
                val gearRows = buildList {
                    gear.damageMin?.let { add("Damage" to "$it–${gear.damageMax ?: it}") }
                    gear.defense?.let { add("Defense" to "+$it") }
                    gear.hpBonus?.let { add("HP Bonus" to "+$it") }
                    gear.attackElement?.let { add("Element" to it.readableInventoryLabel()) }
                    gear.accuracy?.let { add("Accuracy" to "${if (it > 0) "+" else ""}${it.roundToInt()}") }
                    gear.critRate?.let {
                        val pct = if (kotlin.math.abs(it) <= 1.0) (it * 100).roundToInt() else it.roundToInt()
                        add("Crit Rate" to "+$pct%")
                    }
                    gear.statMods?.forEach { (stat, value) ->
                        add(com.example.starborn.feature.exploration.ui.components.equipmentLabel(stat) to "${if (value > 0) "+" else ""}$value")
                    }
                }
                if (gearRows.isNotEmpty()) {
                    HorizontalDivider(color = borderColor.copy(alpha = 0.24f))
                    Text(
                        text = "SPECIFICATIONS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                        color = stageTint
                    )
                    gearRows.forEach { (label, value) ->
                        PreviewDetailRow(label, value, stageTint)
                    }
                }
            }

            item.effect?.let { effect ->
                HorizontalDivider(color = borderColor.copy(alpha = 0.24f))
                Text(
                    text = "EFFECTS",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                    color = stageTint
                )
                previewEffectRows(effect).forEach { (label, value) ->
                    PreviewDetailRow(label, value, stageTint)
                }
            }

            if (onUse != null || item.combatOnly) Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                val canUseNow = onUse != null && !item.combatOnly
                Button(
                    onClick = { onUse?.invoke() },
                    enabled = canUseNow,
                    modifier = Modifier.fillMaxWidth().heightIn(min = if (LocalFieldMenuLargeTargets.current) 56.dp else 48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.5.dp,
                        if (canUseNow) FieldMenuDesign.gold else FieldMenuDesign.subtleBorder
                    ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FieldMenuDesign.primaryActionFill,
                        contentColor = FieldMenuDesign.text,
                        disabledContainerColor = Color.White.copy(alpha = 0.09f),
                        disabledContentColor = Color.White.copy(alpha = 0.38f)
                    )
                ) {
                    Text(
                        text = if (item.combatOnly) "Combat only" else "Use Item",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewDetailRow(label: String, value: String, accentColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(label, modifier = Modifier.weight(0.4f), style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.62f))
        Text(
            value,
            modifier = Modifier.weight(0.6f),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = accentColor,
            textAlign = TextAlign.End
        )
    }
}

private fun InventoryPreviewItemUi.isKeyItem(): Boolean {
    val normalized = type.lowercase(Locale.getDefault())
    return normalized == "key" || normalized == "key_item" || normalized == "quest"
}

private fun InventoryPreviewItemUi.isCombatSnack(): Boolean {
    val normalizedType = type.lowercase(Locale.getDefault())
    return normalizedType == "snack" || (normalizedType == "consumable" && (id.contains("snack") || id.contains("gummies") || id.contains("crunch") || id.contains("trail_mix")))
}

private fun InventoryPreviewItemUi.isCookedMeal(): Boolean {
    if (isPreparedMeal) return true
    val lowerId = id.lowercase(Locale.getDefault())
    return type.equals("consumable", ignoreCase = true) &&
        (lowerId == "ration_pack" || lowerId.contains("stew") || lowerId.contains("broth") ||
         lowerId.contains("ramen") || lowerId.contains("delight") || lowerId.contains("brisket") ||
         lowerId.contains("feast") || lowerId.contains("fillet") || lowerId.contains("tonic") ||
         lowerId.contains("consomme") || lowerId.contains("skewer") || lowerId.contains("soup"))
}

private fun InventoryPreviewItemUi.isIngredientOrFish(): Boolean {
    val normalizedType = type.lowercase(Locale.getDefault())
    val lowerId = id.lowercase(Locale.getDefault())
    return normalizedType == "ingredient" || lowerId.contains("fish") || lowerId.contains("carp") ||
        lowerId.contains("minnow") || lowerId.contains("eel") || lowerId.contains("tetra") ||
        lowerId.contains("guppy") || lowerId.contains("void_ray") || lowerId.contains("meat") ||
        lowerId.contains("herb") || lowerId.contains("pepper") || lowerId.contains("noodle")
}

private fun InventoryPreviewItemUi.isCraftingComponent(): Boolean {
    val normalizedType = type.lowercase(Locale.getDefault())
    return normalizedType == "component" || normalizedType == "material" || normalizedType == "mod" ||
        normalizedType == "schematic" || normalizedType == "junk" || normalizedType == "misc" ||
        id.contains("scrap") || id.contains("wire") || id.contains("circuit") || id.contains("plate")
}

private fun InventoryPreviewItemUi.isCombatRationOrSnack(): Boolean {
    val normalizedType = type.lowercase(Locale.getDefault())
    return isCombatSnack() || isCookedMeal() || normalizedType == "consumable" || normalizedType == "medicine"
}

private fun previewEffectRows(effect: ItemEffect): List<Pair<String, String>> = buildList {
    effect.type?.takeIf { it.isNotBlank() }?.let { add("Effect Type" to it.readableInventoryLabel()) }
    effect.target?.takeIf { it.isNotBlank() }?.let { add("Target" to it.readableInventoryLabel()) }
    effect.restoreHp?.takeIf { it > 0 }?.let { add("Restore HP" to "+$it") }
    effect.cooldown?.takeIf { it > 0 }?.let { add("Cooldown" to "$it turns") }
    effect.usesPerBattle?.takeIf { it > 0 }?.let { add("Uses per battle" to it.toString()) }
    effect.damage?.takeIf { it > 0 }?.let { add("Damage" to it.toString()) }
    effect.amount?.takeIf { it != 0 }?.let { add("Amount" to it.toString()) }
    effect.status?.takeIf { it.isNotBlank() }?.let { add("Status" to it.readableInventoryLabel()) }
    effect.duration?.takeIf { it > 0 }?.let { add("Duration" to "$it turn${if (it == 1) "" else "s"}") }
    effect.learnSchematic?.takeIf { it.isNotBlank() }?.let { add("Schematic" to it.readableInventoryLabel()) }
    effect.singleBuff?.let { add("Buff" to "${it.stat.readableInventoryLabel()} ${if (it.value >= 0) "+${it.value}" else it.value.toString()}${it.duration?.let { turns -> " ($turns turns)" }.orEmpty()}") }
    effect.buffs?.forEach { buff ->
        add("Buff" to "${buff.stat.readableInventoryLabel()} ${if (buff.value >= 0) "+${buff.value}" else buff.value.toString()}${buff.duration?.let { turns -> " ($turns turns)" }.orEmpty()}")
    }
    if (isEmpty()) add("Effect" to "Usable item")
}

private fun String.readableInventoryLabel(): String =
    replace('_', ' ')
        .replace('-', ' ')
        .trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .joinToString(" ") { token ->
            token.lowercase(Locale.getDefault()).replaceFirstChar { char ->
                if (char.isLowerCase()) char.titlecase(Locale.getDefault()) else char.toString()
            }
        }
        .ifBlank { this }

@Composable
internal fun InventoryEquipmentPreview(
    inventoryItems: List<InventoryPreviewItemUi>,
    equippedItems: Map<String, String>,
    completedMilestones: Set<String>,
    equippedWeapons: Map<String, String>,
    equippedArmors: Map<String, String>,
    partyMembers: List<PartyMemberStatusUi>,
    borderColor: Color,
    accentColor: Color,
    onEquipItem: (String, String?, String) -> Unit,
    onEquipMod: (String, String?, String) -> Unit,
    onEquipWeapon: (String, String?) -> Unit,
    resolveWeaponItem: (String) -> Item?,
    onEquipArmor: (String, String?) -> Unit,
    resolveArmorItem: (String) -> Item?,
    compareMod: ((String) -> List<ModSlotComparison>)? = null,
    weaponLoadoutEffects: ((String, String) -> List<String>)? = null,
    isGearTutorialActive: Boolean = false
) {
    var gearPicker by remember { mutableStateOf<Pair<String, String>?>(null) }
    var modPicker by remember { mutableStateOf<Pair<String, String>?>(null) }
    val itemNames = remember(inventoryItems) {
        inventoryItems.associate { it.id.lowercase(Locale.getDefault()) to it.name }
    }
    val ownedCounts = remember(inventoryItems) { inventoryItems.associate { it.id to it.quantity } }
    val weaponOptionIds = ownedCounts.keys + equippedWeapons.values
    val weaponItems = remember(weaponOptionIds, resolveWeaponItem) {
        weaponOptionIds.mapNotNull { weaponId ->
            resolveWeaponItem(weaponId)
        }.filter { it.equipment?.slot == "weapon" || it.type == "weapon" || GearRules.isWeaponType(it.type) }
            .sortedBy { it.name.lowercase(Locale.getDefault()) }
    }
    val weaponItemById = remember(weaponItems) {
        weaponItems.associateBy { it.id.lowercase(Locale.getDefault()) }
    }
    val weaponOptions = remember(weaponItems) {
        weaponItems.map { item ->
            InventoryPreviewItemUi(
                id = item.id,
                name = item.name,
                quantity = 1,
                type = item.type,
                description = item.description,
                effect = item.effect,
                equipment = item.equipment
            )
        }
    }
    val weaponNames = remember(weaponItems) {
        weaponItems.associate { it.id.lowercase(Locale.getDefault()) to it.name }
    }
    val armorOptionIds = ownedCounts.keys + equippedArmors.values
    val armorItems = remember(armorOptionIds, resolveArmorItem) {
        armorOptionIds.mapNotNull { armorId ->
            resolveArmorItem(armorId)
        }.filter { item ->
            item.equipment?.slot?.equals("armor", true) == true ||
                item.type.equals("armor", ignoreCase = true)
        }.sortedBy { it.name.lowercase(Locale.getDefault()) }
    }
    val armorItemById = remember(armorItems) {
        armorItems.associateBy { it.id.lowercase(Locale.getDefault()) }
    }
    val armorNames = remember(armorItems) {
        armorItems.associate { it.id.lowercase(Locale.getDefault()) to it.name }
    }
    val modOptions = remember(inventoryItems) {
        inventoryItems.filter { it.isModItem() }
    }
    val slots = remember { GearRules.equipSlots }
    if (partyMembers.isEmpty()) {
        Text(
            text = "No party members yet.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.85f)
        )
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (isGearTutorialActive) {
            val weaponEquipped = !equippedWeapons["nova"].isNullOrBlank()
            Surface(
                color = FieldMenuDesign.panel,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, FieldMenuDesign.cyan),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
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
                        Text(
                            text = if (weaponEquipped) "Step 2 of 2" else "Step 1 of 2",
                            color = FieldMenuDesign.textMuted,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Text(
                        text = com.example.starborn.domain.tutorial.OpeningEquipmentGuide.instruction(weaponEquipped),
                        color = FieldMenuDesign.text,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
        partyMembers.forEach { member ->
            val portraitPainter = rememberAssetPainter(member.portraitPath, painterResource(R.drawable.main_menu_background))
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (LocalModernFieldMenu.current) Modifier else Modifier.border(BorderStroke(1.dp, borderColor.copy(alpha = 0.4f)), RoundedCornerShape(18.dp)))
                    .padding(if (LocalModernFieldMenu.current) 0.dp else 12.dp)
            ) {
                if (!LocalModernFieldMenu.current || partyMembers.size > 1) Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = portraitPainter,
                        contentDescription = "${member.name} portrait",
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, borderColor.copy(alpha = 0.6f), RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = member.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                }
                val useTwoColumns = LocalModernFieldMenu.current && LocalDensity.current.fontScale < 1.3f
                val slotColumns = if (useTwoColumns) 2 else 1
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    slots.chunked(slotColumns).forEach { rowSlots ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            rowSlots.forEach { slot ->
                                val normalized = slot.lowercase(Locale.getDefault())
                                val normalizedMemberId = member.id.lowercase(Locale.getDefault())
                                val scopedKey = "$normalizedMemberId:$normalized"
                                val equippedId = when (normalized) {
                                    "weapon" -> equippedWeapons[normalizedMemberId].orEmpty()
                                    "armor" -> equippedArmors[normalizedMemberId].orEmpty()
                                    else -> equippedItems[scopedKey].orEmpty()
                                }
                                val equippedName = when (normalized) {
                                    "weapon" -> weaponNames[equippedId.lowercase(Locale.getDefault())]
                                        ?: equippedId.ifBlank { "No weapon equipped" }
                                    "armor" -> armorNames[equippedId.lowercase(Locale.getDefault())]
                                        ?: equippedId.ifBlank { "No armor equipped" }
                                    else -> itemNames[equippedId.lowercase(Locale.getDefault())]
                                        ?: equippedId.ifBlank { "Unequipped" }
                                }
                                val iconRes = when (normalized) {
                                    "weapon" -> {
                                        val weaponItem = weaponItemById[equippedId.lowercase(Locale.getDefault())]
                                        weaponItem?.let { weaponIconRes(it) }
                                            ?: weaponTypeIconRes(GearRules.allowedWeaponTypeFor(normalizedMemberId))
                                    }
                                    "armor" -> {
                                        val armorItem = armorItemById[equippedId.lowercase(Locale.getDefault())]
                                        armorItem?.let { armorIconRes(it) } ?: slotIconRes(normalized)
                                    }
                                    else -> slotIconRes(normalized)
                                }
                                val modSlots = modSlotsForBaseSlot(normalized)
                                val modNames = modSlots.associateWith { modSlot ->
                                    val modKey = "$normalizedMemberId:$modSlot"
                                    val modId = equippedItems[modKey].orEmpty()
                                    val isUnlocked = GearRules.isModSlotUnlocked(modSlot, completedMilestones)
                                    if (isUnlocked) {
                                        itemNames[modId.lowercase(Locale.getDefault())] ?: modId.ifBlank { "Empty" }
                                    } else {
                                        "Locked"
                                    }
                                }
                                val equippedPassive = if (normalized == "accessory" && equippedId.isNotBlank()) {
                                    inventoryItems.firstOrNull { it.id.equals(equippedId, ignoreCase = true) }?.equipment?.passiveText
                                } else null
                                GearSlotTile(
                                    isTutorialTarget = isGearTutorialActive && normalizedMemberId == "nova" &&
                                        normalized == (if (equippedWeapons["nova"].isNullOrBlank()) "weapon" else "armor"),
                                    slot = normalized,
                                    equippedItemId = equippedId.takeIf { it.isNotBlank() },
                                    equippedName = equippedName,
                                    equippedPassiveText = equippedPassive,
                                    modsLocked = modSlots.isNotEmpty() && equippedId.isBlank(),
                                    modNames = modNames,
                                    completedMilestones = completedMilestones,
                                    iconRes = iconRes,
                                    accentColor = accentColor,
                                    borderColor = borderColor,
                                    onSelectSlot = { gearPicker = member.id to normalized },
                                    onSelectMod = { modSlot ->
                                        modPicker = member.id to modSlot
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowSlots.size < slotColumns) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    val picker = gearPicker
    if (picker != null) {
        val (characterId, slotId) = picker
        val normalizedSlot = slotId.lowercase(Locale.getDefault())
        val options = remember(inventoryItems, weaponOptions, picker) {
            when (normalizedSlot) {
                "weapon" -> filterGearOptionsForPreview(weaponOptions, normalizedSlot, characterId)
                "armor" -> emptyList()
                else -> filterGearOptionsForPreview(inventoryItems, normalizedSlot, characterId)
            }
        }
        val weaponItemsForCharacter = remember(weaponItems, options, picker, equippedWeapons, ownedCounts) {
            if (normalizedSlot != "weapon") emptyList() else {
                val allowedIds = options.map { it.id.lowercase(Locale.getDefault()) }.toSet()
                weaponItems.filter {
                    it.id.lowercase(Locale.getDefault()) in allowedIds &&
                        com.example.starborn.domain.inventory.BaseEquipmentRules.canEquip(
                            ownedCounts[it.id] ?: 0, equippedWeapons, characterId, it.id)
                }
            }
        }
        val normalizedCharacter = characterId.lowercase(Locale.getDefault())
        val armorItemsForCharacter = remember(armorItems, picker, normalizedCharacter, equippedArmors, ownedCounts) {
            if (normalizedSlot != "armor") {
                emptyList()
            } else {
                armorItems.filter { item ->
                    GearRules.matchesSlot(item.equipment, "armor", normalizedCharacter, item.type) &&
                        com.example.starborn.domain.inventory.BaseEquipmentRules.canEquip(
                            ownedCounts[item.id] ?: 0, equippedArmors, normalizedCharacter, item.id)
                }
            }
        }
        val characterName = partyMembers.firstOrNull { it.id == characterId }?.name ?: characterId
        val equippedKey = "$normalizedCharacter:$normalizedSlot"
        val equippedId = when (normalizedSlot) {
            "weapon" -> equippedWeapons[normalizedCharacter].orEmpty()
            "armor" -> equippedArmors[normalizedCharacter].orEmpty()
            else -> equippedItems[equippedKey].orEmpty()
        }
        if (normalizedSlot == "weapon") {
            WeaponSelectionDialog(
                characterName = characterName,
                weapons = weaponItemsForCharacter,
                equippedWeaponId = equippedId,
                weaponEffects = { weaponId -> weaponLoadoutEffects?.invoke(characterId, weaponId).orEmpty() },
                accentColor = accentColor,
                borderColor = borderColor,
                onSelect = { selection ->
                    onEquipWeapon(characterId, selection)
                    gearPicker = null
                },
                onDismiss = { gearPicker = null }
            )
        } else if (normalizedSlot == "armor") {
            ArmorSelectionDialog(
                characterName = characterName,
                armors = armorItemsForCharacter,
                equippedArmorId = equippedId,
                accentColor = accentColor,
                borderColor = borderColor,
                onSelect = { selection ->
                    onEquipArmor(characterId, selection)
                    gearPicker = null
                },
                onDismiss = { gearPicker = null }
            )
        } else {
            GearSelectionDialog(
                characterName = characterName,
                slotLabel = slotLabel(slotId),
                options = options,
                equippedId = equippedId,
                accentColor = accentColor,
                borderColor = borderColor,
                onSelect = { selection ->
                    onEquipItem(normalizedSlot, selection, characterId)
                    gearPicker = null
                },
                onUnequip = {
                    onEquipItem(normalizedSlot, null, characterId)
                    gearPicker = null
                },
                onDismiss = { gearPicker = null }
            )
        }
    }

    val modSelection = modPicker
    if (modSelection != null) {
        val (characterId, slotId) = modSelection
        val normalizedSlot = slotId.lowercase(Locale.getDefault())
        val equippedKey = "${characterId.lowercase(Locale.getDefault())}:$normalizedSlot"
        val equippedId = equippedItems[equippedKey].orEmpty()
        val characterName = partyMembers.firstOrNull { it.id == characterId }?.name ?: characterId
        val compatibleModOptions = modOptions.filter { option ->
            com.example.starborn.domain.inventory.ModEquipmentRules
                .slotCompatibilityError(normalizedSlot, option.id, option.equipment) == null
        }
        GearSelectionDialog(
            characterName = characterName,
            slotLabel = slotLabel(slotId),
            options = compatibleModOptions.map { option ->
                val equippedCount = equippedItems.values.count { it == option.id }
                option.copy(description = "Owned: ${option.quantity} - Equipped: $equippedCount - Available: ${(option.quantity - equippedCount).coerceAtLeast(0)}\n${option.description.orEmpty()}")
            },
            compareMod = { itemId -> compareMod?.invoke(itemId)?.firstOrNull { it.target.key == equippedKey } },
            equippedId = equippedId,
            accentColor = accentColor,
            borderColor = borderColor,
            onSelect = { selection ->
                onEquipMod(normalizedSlot, selection, characterId)
                modPicker = null
            },
            onUnequip = {
                onEquipMod(normalizedSlot, null, characterId)
                modPicker = null
            },
            onDismiss = { modPicker = null }
        )
    }
}

@Composable
private fun GearSlotTile(
    isTutorialTarget: Boolean = false,
    slot: String,
    equippedItemId: String? = null,
    equippedName: String,
    equippedPassiveText: String? = null,
    modsLocked: Boolean,
    modNames: Map<String, String>,
    completedMilestones: Set<String>,
    @DrawableRes iconRes: Int,
    accentColor: Color,
    borderColor: Color,
    onSelectSlot: () -> Unit,
    onSelectMod: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    val background = Color.Black.copy(alpha = 0.2f)
    val emptyModHint = emptyModSlotHint(slot, modNames.isNotEmpty(), modsLocked)
    val minHeight = if (modNames.isEmpty() || emptyModHint != null) 76.dp else 108.dp
    Surface(
        modifier = modifier
            .heightIn(min = minHeight)
            .clip(shape)
            .clickable { onSelectSlot() },
        color = background,
        border = BorderStroke(if (isTutorialTarget) 2.dp else 1.dp,
            if (isTutorialTarget) accentColor else if (LocalModernFieldMenu.current) Color.White.copy(alpha = 0.10f) else borderColor.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = rememberItemIconPainter(equippedItemId, fallbackType = slot, fallbackRes = iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(28.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = slotLabel(slot),
                        style = MaterialTheme.typography.labelLarge,
                        color = accentColor
                    )
                    Text(
                        text = equippedName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (equippedName == "Unequipped" || equippedName == "No weapon equipped") {
                            accentColor.copy(alpha = 0.65f)
                        } else if (equippedName == "No armor equipped") {
                            accentColor.copy(alpha = 0.65f)
                        } else {
                            Color.White
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    equippedPassiveText?.takeIf { it.isNotBlank() }?.let { passive ->
                        Text(
                            text = "★ $passive",
                            style = MaterialTheme.typography.labelSmall,
                            color = FieldMenuDesign.gold.copy(alpha = 0.92f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
            if (emptyModHint != null) {
                Text(
                    text = emptyModHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = accentColor.copy(alpha = 0.7f)
                )
            } else if (modNames.isNotEmpty()) {
                val modSlots = modSlotsForBaseSlot(slot)
                Column(
                    modifier = Modifier
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    modSlots.forEach { modSlot ->
                        val isUnlocked = GearRules.isModSlotUnlocked(modSlot, completedMilestones)
                        val name = modNames[modSlot].orEmpty()
                        val chipEnabled = !modsLocked && isUnlocked
                        ModChip(
                            label = if (modSlot.endsWith("1")) "M1" else "M2",
                            name = name,
                            enabled = chipEnabled,
                            accentColor = accentColor,
                            borderColor = borderColor,
                            onClick = { onSelectMod(modSlot) }
                        )
                    }
                }
                if (modsLocked) {
                    Spacer(modifier = Modifier.height(0.dp))
                } else {
                    val firstLockedModSlot = modSlots.firstOrNull { !GearRules.isModSlotUnlocked(it, completedMilestones) }
                    if (firstLockedModSlot != null) {
                        Text(
                            text = GearRules.modSlotUnlockHint(firstLockedModSlot),
                            style = MaterialTheme.typography.bodySmall,
                            color = accentColor.copy(alpha = 0.7f),
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModChip(
    label: String,
    name: String,
    enabled: Boolean,
    accentColor: Color,
    borderColor: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .heightIn(min = 30.dp)
            .clip(RoundedCornerShape(10.dp))
            .let { base -> if (enabled) base.clickable { onClick() } else base },
        color = Color.Black.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                color = accentColor.copy(alpha = 0.2f),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }
            Text(
                text = name,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@DrawableRes
private fun slotIconRes(slot: String): Int {
    return when (slot.lowercase(Locale.getDefault())) {
        "weapon" -> R.drawable.item_icon_sword
        "armor" -> R.drawable.item_icon_armor
        "accessory" -> R.drawable.item_icon_accessory
        "snack" -> R.drawable.item_icon_food
        else -> R.drawable.item_icon_generic
    }
}

private fun modSlotsForBaseSlot(slot: String): List<String> {
    return when (slot.lowercase(Locale.getDefault())) {
        "weapon" -> listOf("weapon_mod1", "weapon_mod2")
        "armor" -> listOf("armor_mod1", "armor_mod2")
        else -> emptyList()
    }
}

private fun InventoryPreviewItemUi.isModItem(): Boolean {
    val normalizedType = type.lowercase(Locale.getDefault())
    return normalizedType == "mod" || equipment?.slot?.equals("mod", true) == true
}

private fun slotLabel(raw: String): String =
    raw.split('_', ' ')
        .filter { it.isNotBlank() }
        .joinToString(" ") { part ->
            part.replaceFirstChar { c ->
                if (c.isLowerCase()) c.titlecase(Locale.getDefault()) else c.toString()
            }
        }

private fun filterGearOptionsForPreview(
    items: List<InventoryPreviewItemUi>,
    slotId: String,
    characterId: String
): List<InventoryPreviewItemUi> {
    val normalizedSlot = slotId.trim().lowercase(Locale.getDefault())
    return items.mapNotNull { item ->
        val equipment = item.equipment ?: synthesizePreviewEquipment(item) ?: return@mapNotNull null
        if (GearRules.matchesSlot(equipment, normalizedSlot, characterId, item.type)) item else null
    }.sortedBy { it.name.lowercase(Locale.getDefault()) }
}

private fun synthesizePreviewEquipment(item: InventoryPreviewItemUi): Equipment? {
    val normalizedType = item.type.trim().lowercase(Locale.getDefault())
    val slot = when {
        GearRules.equipSlots.contains(normalizedType) -> normalizedType
        GearRules.isWeaponType(normalizedType) -> "weapon"
        else -> null
    } ?: return null
    val weaponType = normalizedType.takeIf { GearRules.isWeaponType(it) }
    return Equipment(slot = slot, weaponType = weaponType)
}

@DrawableRes
private fun weaponIconRes(item: Item): Int {
    val weaponType = item.equipment?.weaponType?.lowercase(Locale.getDefault())
        ?: item.type.lowercase(Locale.getDefault())
    return when {
        weaponType.contains("gun") -> R.drawable.item_icon_gun
        weaponType.contains("glove") -> R.drawable.item_icon_gloves
        weaponType.contains("jewel") || weaponType.contains("pendant") -> R.drawable.item_icon_pendant
        weaponType.contains("sword") || weaponType.contains("blade") -> R.drawable.item_icon_sword
        else -> R.drawable.item_icon_generic
    }
}

@DrawableRes
private fun weaponTypeIconRes(type: String?): Int {
    val normalized = type?.lowercase(Locale.getDefault()) ?: return R.drawable.item_icon_generic
    return when {
        normalized.contains("gun") -> R.drawable.item_icon_gun
        normalized.contains("glove") -> R.drawable.item_icon_gloves
        normalized.contains("jewel") || normalized.contains("pendant") -> R.drawable.item_icon_pendant
        normalized.contains("sword") || normalized.contains("blade") -> R.drawable.item_icon_sword
        else -> R.drawable.item_icon_generic
    }
}

@DrawableRes
private fun armorIconRes(item: Item): Int {
    val name = item.name.lowercase(Locale.getDefault())
    return when {
        name.contains("pendant") -> R.drawable.item_icon_pendant
        name.contains("glove") -> R.drawable.item_icon_gloves
        else -> R.drawable.item_icon_armor
    }
}

private fun weaponAbilityLines(item: Item): List<String> {
    val equipment = item.equipment ?: return listOf("No weapon data available.")
    val lines = mutableListOf<String>()
    equipment.weaponType?.takeIf { it.isNotBlank() }?.let { lines += "Type: ${slotLabel(it)}" }
    val min = equipment.damageMin
    val max = equipment.damageMax
    if (min != null || max != null) {
        val minLabel = min?.toString() ?: "?"
        val maxLabel = max?.toString() ?: "?"
        lines += "Damage: $minLabel-$maxLabel"
    }
    attackStyleLabel(equipment.attackStyle)?.let { lines += "Style: $it" }
    equipment.attackPowerMultiplier?.let { lines += "Power: ${formatMultiplier(it)}" }
    equipment.attackElement?.takeIf { it.isNotBlank() }?.let { lines += "Element: ${slotLabel(it)}" }
    equipment.attackChargeTurns?.takeIf { it > 0 }?.let { turns ->
        lines += "Charge: $turns turn${if (turns == 1) "" else "s"}"
    }
    equipment.attackSplashMultiplier?.let { lines += "Splash: ${formatPercent(it)}" }
    equipment.statusOnHit?.takeIf { it.isNotBlank() }?.let { status ->
        val chance = equipment.statusChance?.takeIf { it > 0 }?.let { " (${formatPercent(it)})" } ?: ""
        lines += "Status: ${slotLabel(status)}$chance"
    }
    equipment.accuracy?.let { lines += "Accuracy: ${formatSignedNumber(it)}" }
    equipment.critRate?.let { lines += "Crit: ${formatPercent(it)}" }
    equipment.statMods?.forEach { (stat, value) ->
        val label = slotLabel(stat)
        val sign = if (value >= 0) "+" else ""
        lines += "$label: $sign$value"
    }
    return lines.ifEmpty { listOf("Standard issue weapon.") }
}

private fun armorAbilityLines(item: Item): List<String> {
    val equipment = item.equipment ?: return listOf("No armor data available.")
    val lines = mutableListOf<String>()
    equipment.defense?.let { lines += "Defense: ${if (it >= 0) "+$it" else it}" }
    equipment.hpBonus?.let { lines += "HP Bonus: ${if (it >= 0) "+$it" else it}" }
    equipment.accuracy?.let { lines += "Accuracy: ${formatSignedNumber(it)}" }
    equipment.critRate?.let { lines += "Crit Rate: ${formatPercent(it)}" }
    equipment.statMods?.forEach { (stat, value) ->
        val label = slotLabel(stat)
        val sign = if (value >= 0) "+" else ""
        lines += "$label: $sign$value"
    }
    return lines.ifEmpty { listOf("Standard issue armor.") }
}

private fun attackStyleLabel(raw: String?): String? {
    val normalized = raw?.trim()?.lowercase(Locale.getDefault()) ?: return null
    return when (normalized) {
        "single" -> "Single Target"
        "all", "all_enemies", "aoe", "spread", "shotgun" -> "Hits all enemies"
        "rocket" -> "Rocket Salvo"
        "charged_splash" -> "Charged Splash"
        else -> null
    }
}

private fun formatMultiplier(value: Double): String {
    val rounded = (value * 10).roundToInt() / 10.0
    val text = if (rounded % 1.0 == 0.0) rounded.toInt().toString() else rounded.toString()
    return "${text}x"
}

private fun formatPercent(value: Double): String {
    val percent = if (value <= 1.0) value * 100 else value
    return "${percent.roundToInt()}%"
}

private fun formatSignedNumber(value: Double): String {
    val rounded = if (value % 1.0 == 0.0) value.toInt().toString()
    else String.format(Locale.getDefault(), "%.1f", value)
    return if (value >= 0) "+$rounded" else rounded
}

@Composable
private fun WeaponSelectionDialog(
    characterName: String,
    weapons: List<Item>,
    equippedWeaponId: String?,
    weaponEffects: (String) -> List<String>,
    accentColor: Color,
    borderColor: Color,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    if (LocalModernFieldMenu.current) {
        ModernGearPicker(characterName, "Weapon", weapons.map {
            InventoryPreviewItemUi(it.id, it.name, 1, it.type, it.description, it.effect, it.equipment)
        }, equippedWeaponId, onSelect, onDismiss, onUnequip = { onSelect(null) }, weaponEffects = weaponEffects)
        return
    }
    val equippedNormalized = remember(equippedWeaponId) { equippedWeaponId?.lowercase(Locale.getDefault()).orEmpty() }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .padding(horizontal = 18.dp),
            color = if (LocalModernFieldMenu.current) FieldMenuDesign.shell else Color(0xFF060C14),
            border = BorderStroke(1.dp, borderColor.copy(alpha = if (LocalModernFieldMenu.current) 0.16f else 0.7f)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = if (LocalModernFieldMenu.current) listOf(FieldMenuDesign.shell, FieldMenuDesign.shell) else listOf(Color(0xFF0A1422), Color(0xFF050A11))
                        )
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Weapon Loadout",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = characterName.uppercase(Locale.getDefault()),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.6f)
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier
                                .size(if (LocalModernFieldMenu.current) 48.dp else 24.dp)
                                .clickable { onDismiss() }
                                .padding(if (LocalModernFieldMenu.current) 12.dp else 0.dp)
                        )
                    }

                    if (weapons.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No compatible weapons available. Unequip a weapon from another character to move it.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color.White.copy(alpha = 0.75f),
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            contentPadding = PaddingValues(bottom = 12.dp)
                        ) {
                            items(weapons, key = { it.id }) { weapon ->
                                val isEquipped = weapon.id.lowercase(Locale.getDefault()) == equippedNormalized
                                WeaponFeatureCard(
                                    weapon = weapon,
                                    currentItem = weapons.firstOrNull { it.id.equals(equippedWeaponId, true) },
                                    isEquipped = isEquipped,
                                    weaponEffects = weaponEffects(weapon.id),
                                    accentColor = accentColor,
                                    borderColor = borderColor,
                                    onSelect = { onSelect(weapon.id.takeUnless { isEquipped }) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArmorSelectionDialog(
    characterName: String,
    armors: List<Item>,
    equippedArmorId: String?,
    accentColor: Color,
    borderColor: Color,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    if (LocalModernFieldMenu.current) {
        ModernGearPicker(characterName, "Armor", armors.map {
            InventoryPreviewItemUi(it.id, it.name, 1, it.type, it.description, it.effect, it.equipment)
        }, equippedArmorId, onSelect, onDismiss, onUnequip = { onSelect(null) })
        return
    }
    val equippedNormalized = remember(equippedArmorId) { equippedArmorId?.lowercase(Locale.getDefault()).orEmpty() }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .padding(horizontal = 18.dp),
            color = if (LocalModernFieldMenu.current) FieldMenuDesign.shell else Color(0xFF060C14),
            border = BorderStroke(1.dp, borderColor.copy(alpha = if (LocalModernFieldMenu.current) 0.16f else 0.7f)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = if (LocalModernFieldMenu.current) listOf(FieldMenuDesign.shell, FieldMenuDesign.shell) else listOf(Color(0xFF0A1422), Color(0xFF050A11))
                        )
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Armor Loadout",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = characterName.uppercase(Locale.getDefault()),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.6f)
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier
                                .size(if (LocalModernFieldMenu.current) 48.dp else 24.dp)
                                .clickable { onDismiss() }
                                .padding(if (LocalModernFieldMenu.current) 12.dp else 0.dp)
                        )
                    }

                    if (armors.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No compatible armor available. Unequip armor from another character to move it.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color.White.copy(alpha = 0.75f),
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            contentPadding = PaddingValues(bottom = 12.dp)
                        ) {
                            items(armors, key = { it.id }) { armor ->
                                val isEquipped = armor.id.lowercase(Locale.getDefault()) == equippedNormalized
                                ArmorFeatureCard(
                                    armor = armor,
                                    currentItem = armors.firstOrNull { it.id.equals(equippedArmorId, true) },
                                    isEquipped = isEquipped,
                                    accentColor = accentColor,
                                    borderColor = borderColor,
                                    onSelect = { onSelect(armor.id.takeUnless { isEquipped }) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeaponFeatureCard(
    weapon: Item,
    currentItem: Item?,
    isEquipped: Boolean,
    weaponEffects: List<String>,
    accentColor: Color,
    borderColor: Color,
    onSelect: () -> Unit
) {
    val iconRes = remember(weapon.id) { weaponIconRes(weapon) }
    val abilities = remember(weapon.id, weaponEffects.isEmpty()) {
        weaponAbilityLines(weapon).filterNot { weaponEffects.isNotEmpty() && (it.startsWith("Element:") || it.startsWith("Status:")) }
    }
    val description = weapon.description?.takeIf { it.isNotBlank() } ?: "No description available."
    val shape = RoundedCornerShape(22.dp)
    val background = if (LocalModernFieldMenu.current) { if (isEquipped) FieldMenuDesign.elevatedPanel else FieldMenuDesign.panel } else if (isEquipped) accentColor.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f)
    val outline = if (LocalModernFieldMenu.current) { if (isEquipped) FieldMenuDesign.gold else Color.White.copy(alpha = 0.10f) } else if (isEquipped) accentColor else borderColor.copy(alpha = 0.6f)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable { onSelect() },
        color = background,
        border = BorderStroke(1.dp, outline),
        shape = shape
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.3f)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = rememberItemIconPainter(weapon.id, weapon.type, fallbackRes = iconRes, explicitIconPath = weapon.icon),
                    contentDescription = null,
                    modifier = Modifier.size(40.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = weapon.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )
                    if (isEquipped) {
                        Surface(
                            color = accentColor.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "UNEQUIP",
                                style = MaterialTheme.typography.labelSmall,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f)
                )
                if (!isEquipped) EquipmentComparison(weapon.equipment, currentItem?.equipment, currentItem?.name)
                weaponEffects.forEach { Text(it, color = accentColor, style = MaterialTheme.typography.labelSmall) }
                HorizontalDivider(color = borderColor.copy(alpha = 0.4f))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Abilities",
                        style = MaterialTheme.typography.labelMedium,
                        color = accentColor
                    )
                    abilities.forEach { line ->
                        Text(
                            text = "• $line",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArmorFeatureCard(
    armor: Item,
    currentItem: Item?,
    isEquipped: Boolean,
    accentColor: Color,
    borderColor: Color,
    onSelect: () -> Unit
) {
    val iconRes = remember(armor.id) { armorIconRes(armor) }
    val abilities = remember(armor.id) { armorAbilityLines(armor) }
    val description = armor.description?.takeIf { it.isNotBlank() } ?: "No description available."
    val shape = RoundedCornerShape(22.dp)
    val background = if (LocalModernFieldMenu.current) { if (isEquipped) FieldMenuDesign.elevatedPanel else FieldMenuDesign.panel } else if (isEquipped) accentColor.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f)
    val outline = if (LocalModernFieldMenu.current) { if (isEquipped) FieldMenuDesign.gold else Color.White.copy(alpha = 0.10f) } else if (isEquipped) accentColor else borderColor.copy(alpha = 0.6f)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable { onSelect() },
        color = background,
        border = BorderStroke(1.dp, outline),
        shape = shape
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.3f)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = rememberItemIconPainter(armor.id, armor.type, fallbackRes = iconRes, explicitIconPath = armor.icon),
                    contentDescription = null,
                    modifier = Modifier.size(40.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = armor.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )
                    if (isEquipped) {
                        Surface(
                            color = accentColor.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "UNEQUIP",
                                style = MaterialTheme.typography.labelSmall,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f)
                )
                if (!isEquipped) EquipmentComparison(armor.equipment, currentItem?.equipment, currentItem?.name)
                HorizontalDivider(color = borderColor.copy(alpha = 0.4f))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Abilities",
                        style = MaterialTheme.typography.labelMedium,
                        color = accentColor
                    )
                    abilities.forEach { line ->
                        Text(
                            text = "• $line",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                }
            }
        }
    }
}
