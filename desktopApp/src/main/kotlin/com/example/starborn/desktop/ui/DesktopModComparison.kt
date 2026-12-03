package com.example.starborn.desktop.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.example.starborn.domain.inventory.ModSlotComparison

@Composable
internal fun DesktopModComparison(comparisons: List<ModSlotComparison>) {
    if (comparisons.isEmpty()) return
    var selectedKey by rememberSaveable { mutableStateOf<String?>(null) }
    var expanded by remember { mutableStateOf(false) }
    val selected = comparisons.firstOrNull { it.target.key == selectedKey && it.blockedReason == null }
        ?: comparisons.firstOrNull { it.blockedReason == null }
    Text("Compare destination", style = MaterialTheme.typography.titleSmall)
    if (selected == null) {
        Text("Unlock a modification slot and equip its weapon or armor first.")
        return
    }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.testTag("mod-comparison-target")) { Text(selected.target.label) }
        DropdownMenu(expanded, { expanded = false }) {
            comparisons.forEach { comparison ->
                DropdownMenuItem(text = { Text(comparison.target.label + (comparison.blockedReason?.let { " - $it" } ?: "")) },
                    enabled = comparison.blockedReason == null,
                    onClick = { selectedKey = comparison.target.key; expanded = false })
            }
        }
    }
    Text("Replacing: ${selected.equippedItemName ?: "Empty slot"}")
    selected.movingFrom?.let { Text("Moves the existing copy from ${it.label}.") }
    DesktopModCombatChanges(selected)
}

@Composable
internal fun DesktopModCombatChanges(selected: ModSlotComparison) {
    selected.blockedReason?.let { Text(it); return }
    val changes = selected.statChanges.joinToString(" · ") { it.first }
    if (changes.isNotBlank()) Text(changes)
    if (changes.isBlank() && !selected.accuracyCapped && selected.effectLines.isEmpty()) Text("No combat stat change")
    if (selected.accuracyCapped) Text("Accuracy stays at 100% before enemy evasion")
    selected.effectLines.forEach { Text(it) }
    selected.overrideNote?.let { Text(it, color = com.example.starborn.feature.exploration.ui.menu.FieldMenuDesign.gold) }
}
