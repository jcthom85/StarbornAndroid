package com.example.starborn.ui.tinkering

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.starborn.domain.inventory.ModEquipResult
import com.example.starborn.domain.inventory.ModLocation
import com.example.starborn.domain.inventory.ModSlotComparison
import com.example.starborn.feature.crafting.*
import com.example.starborn.feature.exploration.ui.menu.FieldMenuDesign as Palette

@Composable
fun TinkeringJobs(
    state: TinkeringUiState,
    manual: Boolean,
    onToggleManual: () -> Unit,
    onSchematics: () -> Unit,
    onCraft: (String) -> Unit,
    compare: @Composable (List<ModSlotComparison>) -> Unit = {},
    itemArt: @Composable (String, Modifier) -> Unit
) {
    if (state.isTutorialActive) return
    if (manual) {
        TextButton(onToggleManual, Modifier.heightIn(min = 48.dp)) { Text("Back to jobs", color = Palette.cyan) }
        return
    }
    val jobs = state.workbenchJobs()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Workbench jobs", color = Palette.text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (jobs.isEmpty()) {
            Text("Known builds that are ready will appear here. Check Schematics for required parts.",
                color = Palette.textMuted, style = MaterialTheme.typography.bodyMedium)
        }
        jobs.forEach { job ->
            var showComparison by remember(job.id) { mutableStateOf(false) }
            Surface(
                modifier = Modifier.fillMaxWidth().testTag("tinker-job-${job.id}"),
                color = Palette.panel,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Palette.subtleBorder)
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        itemArt(job.resultId, Modifier.size(52.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(job.name, color = Palette.text, style = MaterialTheme.typography.titleMedium)
                            val detail = (job.description ?: job.resultSummary).lineSequence().firstOrNull().orEmpty()
                            if (detail.isNotBlank()) Text(detail, color = Palette.textMuted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    val parts = job.ingredients.filterNot { it.label.startsWith("Tool: ") }
                    val tools = job.ingredients.filter { it.label.startsWith("Tool: ") }
                    Text(parts.joinToString(" · ") { "${it.label} ×${it.required}" }, color = Palette.text, style = MaterialTheme.typography.bodySmall)
                    if (tools.isNotEmpty()) {
                        Text("Reusable tool · " + tools.joinToString { it.label.removePrefix("Tool: ") },
                            color = Palette.textMuted, style = MaterialTheme.typography.bodySmall)
                    }
                    if (!job.canCraft) Text(tinkeringAvailability(job), color = Palette.coral, style = MaterialTheme.typography.bodySmall)
                    if (job.equipmentComparison.isNotEmpty()) {
                        TextButton(onClick = { showComparison = !showComparison }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(if (showComparison) "Hide comparison" else "Compare equipment", color = Palette.cyan)
                        }
                        if (showComparison) compare(job.equipmentComparison)
                    }
                    Button(
                        onClick = { onCraft(job.id) },
                        enabled = job.canCraft,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("tinker-job-craft-${job.id}"),
                        colors = ButtonDefaults.buttonColors(containerColor = Palette.gold, contentColor = Palette.shell)
                    ) {
                        Text(tinkeringActionLabel(job.category, job.method, job.resultId))
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onSchematics, Modifier.weight(1f).heightIn(min = 48.dp)) {
                Text("Browse schematics", color = Palette.text)
            }
            OutlinedButton(onToggleManual, Modifier.weight(1f).heightIn(min = 48.dp)) {
                Text("Manual assembly", color = Palette.text)
            }
        }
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
    var lit by remember { mutableStateOf(false) }
    val light by animateFloatAsState(if (lit) 0.25f else 0.04f, tween(360), label = "workbenchLight")
    LaunchedEffect(build.itemId) { lit = true }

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
            shape = RoundedCornerShape(16.dp),
            color = Palette.panel,
            border = BorderStroke(1.dp, Palette.cyan),
            modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth().testTag("tinkering-result")
        ) {
            Column(
                Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!comparing) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(Modifier.size(86.dp).background(Brush.radialGradient(listOf(Palette.cyan.copy(alpha = light), Palette.panel)))) {
                            itemArt(build.itemId, Modifier.fillMaxSize())
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Build complete", color = Palette.cyan, style = MaterialTheme.typography.labelLarge)
                            Text(build.name + if (build.quantity > 1) " ×${build.quantity}" else "",
                                color = Palette.text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                    build.detail?.let { Text(it, color = Palette.textMuted, style = MaterialTheme.typography.bodyMedium) }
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
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = ::back, modifier = Modifier.heightIn(min = 48.dp).testTag("tinkering-result-continue")) {
                        Text(if (comparing) "Back" else "Done", color = Palette.cyan)
                    }
                    if (!comparing && choices.isNotEmpty()) {
                        Button(onClick = { comparing = true }, modifier = Modifier.heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Palette.gold, contentColor = Palette.shell)) {
                            Text("Compare & equip")
                        }
                    }
                }
            }
        }
    }
}
