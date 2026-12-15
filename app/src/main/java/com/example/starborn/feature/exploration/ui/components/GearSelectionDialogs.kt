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
    ModernGearPicker(characterName, slotLabel, options, equippedId, onSelect, onDismiss, onUnequip, compareMod)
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
