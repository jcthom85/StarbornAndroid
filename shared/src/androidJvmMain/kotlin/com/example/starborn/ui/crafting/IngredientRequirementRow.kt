package com.example.starborn.ui.crafting

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Phishing
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.starborn.domain.crafting.IngredientSource
import com.example.starborn.feature.crafting.TinkeringRequirementStatus
import com.example.starborn.feature.exploration.ui.menu.FieldMenuDesign as Palette

data class IngredientRowColors(
    val text: Color,
    val muted: Color,
    val ready: Color,
    val missing: Color,
    val hint: Color,
    val panel: Color,
    val border: Color
) {
    companion object {
        val Field = IngredientRowColors(Palette.text, Palette.textMuted, Palette.mint, Palette.coral,
            Palette.elevatedPanel, Palette.panel, Palette.subtleBorder)
    }
}

@Composable
fun IngredientRequirementRow(
    label: String,
    available: Int,
    required: Int,
    sources: List<IngredientSource>,
    expanded: Boolean,
    onToggle: () -> Unit,
    accent: Color,
    colors: IngredientRowColors = IngredientRowColors.Field,
    art: (@Composable () -> Unit)? = null
) {
    val missing = available < required
    val hasHint = missing && sources.isNotEmpty()
    var showAll by remember { mutableStateOf(false) }
    val target = if (hasHint) {
        Modifier.heightIn(min = 48.dp)
            .testTag("ingredient-source-$label")
            .clickable(
                role = Role.Button,
                onClickLabel = if (expanded) "Hide source for $label" else "Show source for $label",
                onClick = onToggle
            )
            .semantics { stateDescription = if (expanded) "Expanded" else "Collapsed" }
    } else Modifier

    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().then(target), horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            art?.invoke()
            Text(label, Modifier.weight(1f), color = colors.text)
            if (hasHint) Icon(Icons.Outlined.Place, null, Modifier.size(19.dp), tint = accent)
            Text("$available / $required", color = if (missing) colors.missing else colors.ready)
        }
        if (hasHint && expanded) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(start = if (art != null) 38.dp else 0.dp),
                shape = RoundedCornerShape(8.dp),
                color = colors.hint
            ) {
                Row(Modifier.padding(start = 10.dp, end = 6.dp).heightIn(min = 36.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    SourceIcon(sources.first(), accent)
                    SourceName(sources.first(), accent, colors.muted, Modifier.weight(1f).padding(vertical = 6.dp))
                    if (sources.size > 1) {
                        TextButton(
                            onClick = { showAll = true },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("ingredient-more-$label"),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            colors = ButtonDefaults.textButtonColors(contentColor = accent)
                        ) {
                            Text("${sources.size - 1} more", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
    if (showAll && hasHint && expanded) {
        IngredientSourcesDialog(label, sources, accent, colors) { showAll = false }
    }
    LaunchedEffect(hasHint, expanded) {
        if (!hasHint || !expanded) showAll = false
    }
}

@Composable
fun TinkeringIngredientRows(requirements: List<TinkeringRequirementStatus>, accent: Color = Palette.gold) {
    var expanded by rememberSaveable { mutableStateOf<String?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        requirements.forEach { requirement ->
            key(requirement.label) {
                IngredientRequirementRow(
                    requirement.label, requirement.available, requirement.required, requirement.sources,
                    expanded == requirement.label,
                    { expanded = requirement.label.takeUnless { expanded == it } },
                    accent
                )
            }
        }
    }
}

@Composable
internal fun IngredientSourcesDialog(
    ingredient: String,
    sources: List<IngredientSource>,
    accent: Color,
    colors: IngredientRowColors = IngredientRowColors.Field,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            Modifier.widthIn(max = 420.dp).fillMaxWidth().testTag("ingredient-sources"),
            shape = RoundedCornerShape(16.dp),
            color = colors.panel,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(ingredient, Modifier.weight(1f), color = colors.text, style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, "Close sources", tint = colors.muted) }
                }
                Column(Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState())) {
                    if (sources.isEmpty()) {
                        Text("No known sources yet.", color = colors.text, style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(vertical = 6.dp))
                    }
                    sources.forEach { source ->
                        Row(Modifier.fillMaxWidth().heightIn(min = 36.dp).padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SourceIcon(source, accent)
                            SourceName(source, colors.text, colors.muted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SourceName(source: IngredientSource, text: Color, muted: Color, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(source.name, color = text, style = MaterialTheme.typography.bodyMedium)
        source.offWorldTitle?.let { title ->
            Text(title, color = muted, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun SourceIcon(source: IngredientSource, accent: Color) {
    val icon = when (source.kind) {
        IngredientSource.Kind.FISHING -> Icons.Filled.Phishing
        IngredientSource.Kind.SHOP -> Icons.Filled.ShoppingCart
    }
    Icon(icon, null, Modifier.size(15.dp), tint = accent)
}
