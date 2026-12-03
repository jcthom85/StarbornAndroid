package com.example.starborn.feature.exploration.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.starborn.domain.inventory.ModSlotComparison
import com.example.starborn.feature.crafting.ui.ModCombatChanges
import com.example.starborn.domain.model.itemIconAssetPath
import com.example.starborn.feature.exploration.ui.menu.LocalModernFieldMenu
import com.example.starborn.feature.exploration.ui.menu.FieldMenuDesign
import com.example.starborn.R
import com.example.starborn.feature.exploration.viewmodel.InventoryPreviewItemUi
import com.example.starborn.ui.background.rememberAssetPainter
import java.util.Locale

@Composable
fun GearSelectionDialog(
    characterName: String,
    slotLabel: String,
    options: List<InventoryPreviewItemUi>,
    equippedId: String?,
    accentColor: Color,
    borderColor: Color,
    onSelect: (String?) -> Unit,
    onUnequip: () -> Unit,
    onDismiss: () -> Unit,
    compareMod: ((String) -> ModSlotComparison?)? = null
) {
    if (LocalModernFieldMenu.current) {
        ModernGearPicker(characterName, slotLabel, options, equippedId, onSelect, onDismiss, onUnequip, compareMod)
        return
    }
    val equippedNormalized = remember(equippedId) { equippedId?.lowercase(Locale.getDefault()).orEmpty() }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            color = if (LocalModernFieldMenu.current) FieldMenuDesign.shell else Color(0xFF071018),
            border = BorderStroke(1.dp, borderColor.copy(alpha = if (LocalModernFieldMenu.current) 0.16f else 0.65f)),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "$slotLabel Loadout",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = characterName.uppercase(Locale.getDefault()),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accentColor.copy(alpha = 0.8f)
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(if (LocalModernFieldMenu.current) 48.dp else 28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Unequip Button Row
                if (equippedId != null && equippedId.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "CURRENTLY EQUIPPED",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = Color.White.copy(alpha = 0.6f)
                        )
                        OutlinedButton(
                            onClick = { onUnequip() },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, Color(0xFFFF6B6B).copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF6B6B)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Unequip",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }

                if (options.isEmpty()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF040A10).copy(alpha = 0.4f),
                        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.15f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "No compatible $slotLabel found in inventory.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.6f)
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 440.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(options, key = { it.id }) { option ->
                            val normalizedId = option.id.lowercase(Locale.getDefault())
                            val isEquipped = normalizedId == equippedNormalized
                            val shape = RoundedCornerShape(12.dp)
                            val iconPainter = rememberItemIconPainter(option.id, option.type)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(shape)
                                    .clickable { onSelect(option.id) },
                                shape = shape,
                                color = if (LocalModernFieldMenu.current) { if (isEquipped) FieldMenuDesign.elevatedPanel else FieldMenuDesign.panel } else if (isEquipped) accentColor.copy(alpha = 0.15f) else Color(0xFF0A1624).copy(alpha = 0.7f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isEquipped) Color(0xFFFFC857) else if (LocalModernFieldMenu.current) Color.White.copy(alpha = 0.10f) else borderColor.copy(alpha = 0.35f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Image(
                                        painter = iconPainter,
                                        contentDescription = null,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = option.name,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White
                                            )
                                            if (option.quantity > 1) {
                                                Text(
                                                    text = "x${option.quantity}",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = accentColor
                                                )
                                            }
                                        }
                                        Text(
                                            text = option.type.uppercase(Locale.getDefault()),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                            color = accentColor.copy(alpha = 0.75f)
                                        )
                                        val comparison = compareMod?.invoke(option.id)
                                        if (comparison != null) {
                                            ModCombatChanges(comparison, showNoChange = !isEquipped)
                                        } else if (!isEquipped) {
                                            val current = options.firstOrNull { it.id.equals(equippedId, true) }
                                            EquipmentComparison(option.equipment, current?.equipment,
                                                current?.name ?: equippedId?.takeIf { it.isNotBlank() })
                                        }
                                        option.equipment?.passiveText?.takeIf { it.isNotBlank() }?.let { passive ->
                                            Text(
                                                text = "★ PASSIVE: $passive",
                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                                color = Color(0xFFFFC857),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        itemDetailSummary(option)?.let { effect ->
                                            Text(
                                                text = effect,
                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                                                color = Color.White.copy(alpha = 0.7f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (!isEquipped && equippedNormalized.isNotBlank()) {
                                            val currentEquipped = remember(equippedNormalized, options) {
                                                options.firstOrNull { it.id.lowercase(Locale.getDefault()) == equippedNormalized }
                                            }
                                            val diffs = remember(option, currentEquipped) {
                                                computeStatDiffs(option, currentEquipped)
                                            }
                                            if (diffs.isNotEmpty()) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    modifier = Modifier.padding(top = 2.dp)
                                                ) {
                                                    diffs.take(3).forEach { diff ->
                                                        val isPositive = diff.delta > 0
                                                        val diffColor = if (isPositive) Color(0xFF4EFA9E) else Color(0xFFFF6B6B)
                                                        val diffText = if (isPositive) "+${diff.delta} ${diff.label} ▲" else "${diff.delta} ${diff.label} ▼"
                                                        Surface(
                                                            shape = RoundedCornerShape(4.dp),
                                                            color = diffColor.copy(alpha = 0.15f),
                                                            border = BorderStroke(0.5.dp, diffColor.copy(alpha = 0.5f))
                                                        ) {
                                                            Text(
                                                                text = diffText,
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    fontSize = 9.sp,
                                                                    fontWeight = FontWeight.Bold
                                                                ),
                                                                color = diffColor,
                                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (isEquipped) {
                                        Surface(
                                            color = Color(0xFFFFC857).copy(alpha = 0.2f),
                                            border = BorderStroke(1.dp, Color(0xFFFFC857).copy(alpha = 0.6f)),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = "EQUIPPED",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.sp),
                                                color = Color(0xFFFFC857),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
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

private data class StatDiffUi(
    val label: String,
    val delta: Int
)

private fun computeStatDiffs(
    candidate: InventoryPreviewItemUi,
    equipped: InventoryPreviewItemUi?
): List<StatDiffUi> {
    if (equipped == null) return emptyList()
    val diffs = mutableListOf<StatDiffUi>()
    
    val candDmg = candidate.equipment?.damageMax ?: candidate.equipment?.damageMin
    val eqDmg = equipped.equipment?.damageMax ?: equipped.equipment?.damageMin
    if (candDmg != null && eqDmg != null) {
        val diff = candDmg - eqDmg
        if (diff != 0) diffs += StatDiffUi("DMG", diff)
    }
    
    val candDef = candidate.equipment?.defense
    val eqDef = equipped.equipment?.defense
    if (candDef != null && eqDef != null) {
        val diff = candDef - eqDef
        if (diff != 0) diffs += StatDiffUi("DEF", diff)
    }

    val candHp = candidate.equipment?.hpBonus
    val eqHp = equipped.equipment?.hpBonus
    if (candHp != null && eqHp != null) {
        val diff = candHp - eqHp
        if (diff != 0) diffs += StatDiffUi("HP", diff)
    }

    val candMods = candidate.equipment?.statMods ?: emptyMap()
    val eqMods = equipped.equipment?.statMods ?: emptyMap()
    val allKeys = (candMods.keys + eqMods.keys).distinct()
    allKeys.forEach { key ->
        val diff = candMods.getOrDefault(key, 0) - eqMods.getOrDefault(key, 0)
        if (diff != 0) diffs += StatDiffUi(key.uppercase(Locale.getDefault()), diff)
    }
    return diffs
}

@Composable
fun rememberItemIconPainter(
    itemId: String?,
    fallbackType: String? = null,
    @DrawableRes fallbackRes: Int? = null,
    explicitIconPath: String? = null
): Painter {
    val assetPath = remember(itemId, explicitIconPath) {
        explicitIconPath?.trim()?.takeIf { it.isNotEmpty() } ?: itemIconAssetPath(itemId)
    }
    val resolvedFallback = remember(itemId, fallbackType, fallbackRes) {
        fallbackRes ?: previewItemIconRes(fallbackType ?: itemId)
    }
    return rememberAssetPainter(
        imagePath = assetPath,
        fallback = painterResource(resolvedFallback)
    )
}

@DrawableRes
fun previewItemIconRes(type: String?): Int {
    val normalized = type?.lowercase(Locale.getDefault()) ?: return R.drawable.item_icon_generic
    return when {
        normalized.contains("food") || normalized == "snack" -> R.drawable.item_icon_food
        normalized in setOf("consumable", "medicine", "tonic", "drink") -> R.drawable.item_icon_consumable
        normalized.contains("fish") -> R.drawable.item_icon_fish
        normalized.contains("fishing") -> R.drawable.item_icon_fishing
        normalized.contains("lure") -> R.drawable.item_icon_lure
        normalized.contains("ingredient") ||
            normalized.contains("material") -> R.drawable.item_icon_ingredient
        normalized.contains("component") ||
            normalized.contains("resource") ||
            normalized.contains("part") ||
            normalized.contains("scrap") ||
            normalized.contains("inductor") ||
            normalized.contains("coil") ||
            normalized.contains("wire") ||
            normalized.contains("cell") ||
            normalized.contains("plate") ||
            normalized.contains("core") ||
            normalized.contains("lens") ||
            normalized.contains("chip") ||
            normalized.contains("schematic") -> R.drawable.item_icon_material
        normalized.contains("armor") || normalized.contains("vest") || normalized.contains("coat") -> R.drawable.item_icon_armor
        normalized.contains("accessory") || normalized.contains("charm") || normalized.contains("ring") || normalized.contains("badge") -> R.drawable.item_icon_accessory
        normalized.contains("weapon") ||
            normalized.contains("gear") ||
            normalized.contains("sword") ||
            normalized.contains("blade") ||
            normalized.contains("gun") ||
            normalized.contains("pistol") ||
            normalized.contains("rifle") ||
            normalized.contains("blaster") ||
            normalized.contains("glove") ||
            normalized.contains("gauntlet") ||
            normalized.contains("fist") ||
            normalized.contains("projector") ||
            normalized.contains("wrench") ||
            normalized.contains("spanner") ||
            normalized.contains("emitter") -> R.drawable.item_icon_sword
        normalized.contains("mod") -> R.drawable.item_icon_material
        else -> R.drawable.item_icon_generic
    }
}

private fun itemDetailSummary(option: InventoryPreviewItemUi): String? {
    val eff = option.effect
    if (eff != null) {
        val parts = mutableListOf<String>()
        eff.restoreHp?.let { parts.add("Restores $it HP") }
        eff.amount?.let { parts.add("Amount: $it") }
        eff.damage?.let { parts.add("Deals $it DMG") }
        eff.singleBuff?.let { parts.add("+${it.value} ${it.stat.uppercase(Locale.getDefault())}") }
        eff.buffs?.forEach { parts.add("+${it.value} ${it.stat.uppercase(Locale.getDefault())}") }
        if (parts.isNotEmpty()) return parts.joinToString(" • ")
    }
    val eq = option.equipment
    if (eq != null) {
        val parts = mutableListOf<String>()
        eq.defense?.let { parts.add("DEF ${if (it >= 0) "+$it" else "$it"}") }
        eq.hpBonus?.let { parts.add("HP ${if (it >= 0) "+$it" else "$it"}") }
        eq.statMods?.forEach { (k, v) -> parts.add("${k.uppercase(Locale.getDefault())} ${if (v >= 0) "+$v" else "$v"}") }
        if (parts.isNotEmpty()) return parts.joinToString(" • ")
    }
    return null
}
