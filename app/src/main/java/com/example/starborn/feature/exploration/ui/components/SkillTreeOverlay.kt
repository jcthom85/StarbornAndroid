package com.example.starborn.feature.exploration.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.starborn.R
import com.example.starborn.data.local.Theme
import com.example.starborn.feature.exploration.ui.menu.FieldMenuDesign
import com.example.starborn.feature.exploration.ui.menu.LocalFieldMenuHighContrast
import com.example.starborn.feature.exploration.ui.menu.LocalFieldMenuLargeTargets
import com.example.starborn.feature.exploration.viewmodel.SkillNodeCategory
import com.example.starborn.feature.exploration.viewmodel.SkillTreeBranchUi
import com.example.starborn.feature.exploration.viewmodel.SkillTreeNodeUi
import com.example.starborn.feature.exploration.viewmodel.SkillTreeOverlayUi
import com.example.starborn.ui.background.rememberAssetPainter
import com.example.starborn.ui.theme.themeColor
import java.util.Locale

private data class SkillTreePalette(
    val signature: Color,
    val signatureGlow: Color,
    val cardTop: Color,
    val cardBottom: Color
)

@Composable
private fun rememberSkillTreePalette(characterId: String, fallbackAccent: Color): SkillTreePalette {
    val highContrast = LocalFieldMenuHighContrast.current
    return remember(characterId, fallbackAccent, highContrast) {
        val signature = when (characterId.trim().lowercase(Locale.ROOT)) {
            "nova" -> Color(0xFF67E8F9)
            "zeke" -> Color(0xFFFBBF24)
            "orion" -> Color(0xFF34D399)
            "gh0st", "ghost" -> Color(0xFFC084FC)
            else -> fallbackAccent
        }
        SkillTreePalette(
            signature = signature,
            signatureGlow = signature.copy(alpha = if (highContrast) 0.28f else 0.18f),
            cardTop = if (highContrast) Color(0xFF101C2C) else Color(0xF0101B2A),
            cardBottom = if (highContrast) Color(0xFF0A131E) else Color(0xF508101A)
        )
    }
}

@Composable
fun SkillTreeOverlay(
    overlay: SkillTreeOverlayUi,
    theme: Theme?,
    onClose: () -> Unit,
    onUnlockSkill: (String) -> Unit,
    onResetBuild: () -> Unit = {}
) {
    val accentColor = themeColor(theme?.accent, Color(0xFF7BE4FF))
    val borderColor = themeColor(theme?.border, Color.White.copy(alpha = 0.65f))
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xE603070D))
                .padding(horizontal = 14.dp, vertical = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                shape = RoundedCornerShape(18.dp),
                color = FieldMenuDesign.shell,
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
                shadowElevation = 18.dp
            ) {
                SkillTreeContent(
                    overlay = overlay,
                    accentColor = accentColor,
                    borderColor = borderColor,
                    onClose = onClose,
                    onUnlockSkill = onUnlockSkill,
                    onResetBuild = onResetBuild,
                    showClose = true,
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp)
                )
            }
        }
    }
}

@Composable
fun SkillTreeContent(
    overlay: SkillTreeOverlayUi,
    accentColor: Color,
    borderColor: Color,
    onClose: () -> Unit = {},
    onUnlockSkill: (String) -> Unit,
    showClose: Boolean = false,
    modifier: Modifier = Modifier,
    onResetBuild: () -> Unit = {}
) {
    val palette = rememberSkillTreePalette(overlay.characterId, accentColor)
    val highContrast = LocalFieldMenuHighContrast.current
    val largeTargets = LocalFieldMenuLargeTargets.current
    val mutedText = if (highContrast) FieldMenuDesign.text else FieldMenuDesign.textMuted

    var confirmRespec by rememberSaveable(overlay.characterId) { mutableStateOf(false) }
    if (confirmRespec) {
        AlertDialog(
            onDismissRequest = { confirmRespec = false },
            containerColor = FieldMenuDesign.panel,
            titleContentColor = FieldMenuDesign.text,
            textContentColor = mutedText,
            title = { Text("Respec ${overlay.characterName}?", fontWeight = FontWeight.Bold) },
            text = { Text("Refund ${overlay.respecRefund} AP and clear this character's build choices.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmRespec = false
                    onResetBuild()
                }) {
                    Text("Respec Character", color = palette.signature, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmRespec = false }) {
                    Text("Cancel", color = mutedText)
                }
            }
        )
    }

    val portraitPainter = rememberAssetPainter(
        imagePath = overlay.portraitPath,
        fallback = painterResource(R.drawable.inventory_icon)
    )
    var selectedBranchIndex by rememberSaveable(overlay.characterId) { mutableIntStateOf(0) }
    if (overlay.branches.isNotEmpty()) {
        selectedBranchIndex = selectedBranchIndex.coerceIn(0, overlay.branches.lastIndex)
    } else if (selectedBranchIndex != 0) {
        selectedBranchIndex = 0
    }
    val selectedBranch = overlay.branches.getOrNull(selectedBranchIndex)
    val defaultNodeId = remember(selectedBranch) {
        selectedBranch?.nodes
            ?.sortedWith(compareBy({ it.row }, { it.column }))
            ?.firstOrNull { it.status.canPurchase }?.id
            ?: selectedBranch?.nodes?.minWithOrNull(compareBy({ it.row }, { it.column }))?.id
    }
    var selectedNodeId by rememberSaveable(overlay.characterId, selectedBranchIndex) {
        mutableStateOf(defaultNodeId)
    }
    val selectedNode = selectedBranch?.nodes?.firstOrNull { it.id == selectedNodeId }
        ?: selectedBranch?.nodes?.firstOrNull { it.id == defaultNodeId }
        ?: selectedBranch?.nodes?.firstOrNull()

    val totalNodes = remember(overlay.branches) { overlay.branches.sumOf { it.nodes.size } }
    val totalUnlocked = remember(overlay.branches) {
        overlay.branches.sumOf { branch -> branch.nodes.count { it.status.unlocked } }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Character-Signature Hero Header & AP Ledger
        Surface(
            color = Color.Transparent,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, palette.signature.copy(alpha = if (highContrast) 0.72f else 0.42f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(palette.signatureGlow, palette.cardBottom)
                        )
                    )
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF060C14))
                            .border(1.5.dp, palette.signature.copy(alpha = 0.78f), RoundedCornerShape(14.dp))
                    ) {
                        Image(
                            painter = portraitPainter,
                            contentDescription = overlay.characterName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${overlay.characterName} · Skills",
                                color = FieldMenuDesign.text,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (totalNodes > 0) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = palette.signature.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, palette.signature.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = "$totalUnlocked/$totalNodes",
                                        color = palette.signature,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val hasAp = overlay.availableAp > 0
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (hasAp) FieldMenuDesign.gold.copy(alpha = 0.18f) else FieldMenuDesign.deepCard,
                                border = BorderStroke(
                                    1.dp,
                                    if (hasAp) FieldMenuDesign.gold.copy(alpha = 0.78f) else FieldMenuDesign.subtleBorder
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Bolt,
                                        contentDescription = null,
                                        tint = if (hasAp) FieldMenuDesign.gold else mutedText,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Available: ${overlay.availableAp} AP",
                                        color = if (hasAp) FieldMenuDesign.gold else mutedText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold)
                                    )
                                }
                            }
                        }
                    }
                    if (showClose) {
                        Surface(
                            onClick = onClose,
                            shape = CircleShape,
                            color = Color(0xCC0A1320),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                            modifier = Modifier
                                .size(if (largeTargets) 44.dp else 36.dp)
                                .semantics { contentDescription = "Close Skills" }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                if (overlay.respecRefund > 0) {
                    OutlinedButton(
                        onClick = { confirmRespec = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = if (largeTargets) 48.dp else 40.dp),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.signature),
                        border = BorderStroke(1.dp, palette.signature.copy(alpha = 0.45f))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Respec Character · Refund ${overlay.respecRefund} AP",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        // 2. Tutorial Guide Banner (if active)
        overlay.tutorialGuide?.let { guide ->
            Surface(
                color = FieldMenuDesign.panel,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, FieldMenuDesign.cyan),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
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
                        Text(
                            "[Field] Tutorial",
                            color = FieldMenuDesign.cyan,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    Text(guide, color = FieldMenuDesign.text, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // 3. Branch Selector Tabs with Progress Pips + Unlockable Dot
        SkillTreeBranchTabs(
            branches = overlay.branches,
            selectedIndex = selectedBranchIndex,
            palette = palette,
            borderColor = borderColor,
            onSelect = { selectedBranchIndex = it }
        )

        // 4. Constellation Progression Spine
        if (selectedBranch != null && selectedBranch.nodes.isNotEmpty()) {
            ConstellationBranchView(
                branch = selectedBranch,
                palette = palette,
                selectedNodeId = selectedNode?.id,
                onSelectNode = { node -> selectedNodeId = node.id },
                onUnlock = onUnlockSkill
            )
        } else {
            Text(
                text = "No skills available for this branch yet.",
                color = mutedText,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun SkillTreeBranchTabs(
    branches: List<SkillTreeBranchUi>,
    selectedIndex: Int,
    palette: SkillTreePalette,
    borderColor: Color,
    onSelect: (Int) -> Unit
) {
    val highContrast = LocalFieldMenuHighContrast.current
    val largeTargets = LocalFieldMenuLargeTargets.current
    if (branches.isEmpty()) {
        Text(
            text = "No skill data available.",
            color = if (highContrast) FieldMenuDesign.text else FieldMenuDesign.textMuted,
            style = MaterialTheme.typography.bodySmall
        )
        return
    }
    val useEqualWidth = branches.size <= 2
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (useEqualWidth) Modifier else Modifier.horizontalScroll(rememberScrollState())),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        branches.forEachIndexed { index, branch ->
            val selected = index == selectedIndex
            val unlockedCount = branch.nodes.count { it.status.unlocked }
            val hasPurchasable = branch.nodes.any { it.status.canPurchase }
            val ordered = remember(branch.nodes) {
                branch.nodes.sortedWith(compareBy({ it.row }, { it.column }))
            }
            Surface(
                onClick = { onSelect(index) },
                modifier = Modifier
                    .then(if (useEqualWidth) Modifier.weight(1f) else Modifier)
                    .heightIn(min = if (largeTargets) 54.dp else 46.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = when {
                        selected -> palette.signature
                        hasPurchasable -> FieldMenuDesign.gold.copy(alpha = 0.55f)
                        else -> borderColor.copy(alpha = 0.22f)
                    }
                ),
                color = if (selected) palette.signature.copy(alpha = 0.14f) else FieldMenuDesign.panel
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = branch.title,
                                color = if (selected) FieldMenuDesign.text else FieldMenuDesign.textMuted,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (hasPurchasable) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(FieldMenuDesign.gold)
                                )
                            }
                        }
                        if (branch.nodes.isNotEmpty()) {
                            Text(
                                text = "$unlockedCount/${branch.nodes.size}",
                                color = if (selected) palette.signature else FieldMenuDesign.textMuted,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold)
                            )
                        }
                    }
                    if (ordered.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ordered.take(8).forEach { node ->
                                val pipColor = when {
                                    node.status.unlocked -> palette.signature
                                    node.status.canPurchase -> FieldMenuDesign.gold
                                    else -> Color.White.copy(alpha = 0.16f)
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(pipColor)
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
private fun ConstellationBranchView(
    branch: SkillTreeBranchUi,
    palette: SkillTreePalette,
    selectedNodeId: String?,
    onSelectNode: (SkillTreeNodeUi) -> Unit,
    onUnlock: (String) -> Unit
) {
    val groupedByTier = remember(branch.nodes) {
        branch.nodes.sortedWith(compareBy({ it.row }, { it.column })).groupBy { it.row }
    }
    val isLinearTrack = remember(groupedByTier) { groupedByTier.values.all { it.size == 1 } }
    val pulseTransition = rememberInfiniteTransition(label = "skill_ready_pulse")
    val readyPulse by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ready_pulse"
    )

    if (isLinearTrack) {
        val orderedNodes = remember(groupedByTier) { groupedByTier.values.map { it.first() } }
        Column(modifier = Modifier.fillMaxWidth()) {
            orderedNodes.forEachIndexed { index, node ->
                val prev = orderedNodes.getOrNull(index - 1)
                val next = orderedNodes.getOrNull(index + 1)
                ConstellationTrackRow(
                    node = node,
                    palette = palette,
                    selected = node.id == selectedNodeId,
                    readyPulse = readyPulse,
                    hasTopConnector = prev != null,
                    topConnectorColor = when {
                        prev == null -> Color.Transparent
                        prev.status.unlocked && node.status.unlocked -> palette.signature.copy(alpha = 0.85f)
                        prev.status.unlocked && node.status.canPurchase -> FieldMenuDesign.gold.copy(alpha = 0.72f * readyPulse)
                        prev.status.unlocked -> palette.signature.copy(alpha = 0.35f)
                        else -> Color.White.copy(alpha = 0.14f)
                    },
                    hasBottomConnector = next != null,
                    bottomConnectorColor = when {
                        next == null -> Color.Transparent
                        node.status.unlocked && next.status.unlocked -> palette.signature.copy(alpha = 0.85f)
                        node.status.unlocked && next.status.canPurchase -> FieldMenuDesign.gold.copy(alpha = 0.72f * readyPulse)
                        node.status.unlocked -> palette.signature.copy(alpha = 0.35f)
                        else -> Color.White.copy(alpha = 0.14f)
                    },
                    onSelect = { onSelectNode(node) },
                    onUnlock = onUnlock
                )
            }
        }
    } else {
        // Multi-column legacy JSON skill trees: crisp tier headers + constellation node cards
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            groupedByTier.entries.forEachIndexed { tierIdx, (tierRow, tierNodes) ->
                if (tierIdx > 0) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(10.dp)
                                .background(palette.signature.copy(alpha = 0.35f))
                        )
                    }
                }
                val tierReqAp = tierNodes.firstOrNull()?.status?.requiredApForTier ?: 0
                val tierUnlocked = tierNodes.any { it.status.meetsTierRequirement || it.status.unlocked }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TIER ${tierRow + 1}",
                        color = FieldMenuDesign.gold,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        )
                    )
                    if (tierReqAp > 0 && !tierUnlocked) {
                        Text(
                            text = "Requires $tierReqAp AP in tree",
                            color = FieldMenuDesign.coral,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                tierNodes.forEach { node ->
                    ConstellationNodeCard(
                        node = node,
                        palette = palette,
                        selected = node.id == selectedNodeId,
                        readyPulse = readyPulse,
                        showCategoryMedallion = true,
                        onSelect = { onSelectNode(node) },
                        onUnlock = onUnlock
                    )
                }
            }
        }
    }
}

@Composable
private fun ConstellationTrackRow(
    node: SkillTreeNodeUi,
    palette: SkillTreePalette,
    selected: Boolean,
    readyPulse: Float,
    hasTopConnector: Boolean,
    topConnectorColor: Color,
    hasBottomConnector: Boolean,
    bottomConnectorColor: Color,
    onSelect: () -> Unit,
    onUnlock: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        // Left Constellation Spine Rail + Medallion
        Box(
            modifier = Modifier
                .width(38.dp)
                .fillMaxHeight(),
            contentAlignment = Alignment.TopCenter
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val centerX = size.width / 2f
                val nodeCenterY = 30.dp.toPx()
                val strokeWidth = 2.5.dp.toPx()
                if (hasTopConnector) {
                    drawLine(
                        color = topConnectorColor,
                        start = Offset(centerX, 0f),
                        end = Offset(centerX, nodeCenterY),
                        strokeWidth = strokeWidth,
                        cap = StrokeCap.Round
                    )
                }
                if (hasBottomConnector) {
                    drawLine(
                        color = bottomConnectorColor,
                        start = Offset(centerX, nodeCenterY),
                        end = Offset(centerX, size.height),
                        strokeWidth = strokeWidth,
                        cap = StrokeCap.Round
                    )
                }
            }
            Box(
                modifier = Modifier
                    .padding(top = 12.dp)
                    .size(36.dp),
                contentAlignment = Alignment.Center
            ) {
                NodeMedallion(
                    node = node,
                    palette = palette,
                    selected = selected,
                    readyPulse = readyPulse
                )
            }
        }

        // Right Node Card with bottom spacing
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (hasBottomConnector) 10.dp else 0.dp)
        ) {
            ConstellationNodeCard(
                node = node,
                palette = palette,
                selected = selected,
                readyPulse = readyPulse,
                showCategoryMedallion = false,
                onSelect = onSelect,
                onUnlock = onUnlock
            )
        }
    }
}

@Composable
private fun NodeMedallion(
    node: SkillTreeNodeUi,
    palette: SkillTreePalette,
    selected: Boolean,
    readyPulse: Float
) {
    val unlocked = node.status.unlocked
    val canPurchase = node.status.canPurchase
    val rimColor = when {
        unlocked -> palette.signature
        canPurchase -> FieldMenuDesign.gold.copy(alpha = 0.65f + 0.35f * readyPulse)
        selected -> palette.signature.copy(alpha = 0.65f)
        else -> Color.White.copy(alpha = 0.22f)
    }
    val fillColor = when {
        unlocked -> palette.signature.copy(alpha = 0.24f)
        canPurchase -> FieldMenuDesign.gold.copy(alpha = 0.16f * readyPulse)
        else -> Color(0xFF070E18)
    }
    val icon = when {
        unlocked -> Icons.Filled.Check
        !canPurchase -> Icons.Filled.Lock
        node.category == SkillNodeCategory.KEYSTONE -> Icons.Filled.Bolt
        node.category == SkillNodeCategory.PERK -> Icons.Filled.AutoAwesome
        else -> Icons.AutoMirrored.Filled.TrendingUp
    }
    val iconTint = when {
        unlocked -> palette.signature
        canPurchase -> FieldMenuDesign.gold
        else -> Color.White.copy(alpha = 0.36f)
    }

    Surface(
        shape = CircleShape,
        color = fillColor,
        border = BorderStroke(if (unlocked || canPurchase || selected) 1.75.dp else 1.dp, rimColor),
        shadowElevation = if (unlocked || canPurchase) 4.dp else 0.dp,
        modifier = Modifier.size(34.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConstellationNodeCard(
    node: SkillTreeNodeUi,
    palette: SkillTreePalette,
    selected: Boolean,
    readyPulse: Float,
    showCategoryMedallion: Boolean,
    onSelect: () -> Unit,
    onUnlock: (String) -> Unit
) {
    val highContrast = LocalFieldMenuHighContrast.current
    val mutedText = if (highContrast) FieldMenuDesign.text else FieldMenuDesign.textMuted
    val unlocked = node.status.unlocked
    val canPurchase = node.status.canPurchase
    val isKeystone = node.category == SkillNodeCategory.KEYSTONE

    val categoryLabel = when {
        node.activeCombatSkill != null -> "ACTIVE SKILL"
        isKeystone -> "KEYSTONE"
        node.category == SkillNodeCategory.PERK -> "PERK"
        else -> "STAT BOOST"
    }
    val categoryColor = when {
        isKeystone || node.activeCombatSkill != null -> FieldMenuDesign.gold
        node.category == SkillNodeCategory.PERK -> palette.signature
        else -> Color(0xFF8DD7BD)
    }
    val statusLabel = when {
        unlocked -> "Learned"
        canPurchase -> "${node.costAp} AP"
        else -> "Locked · ${node.costAp} AP"
    }
    val statusColor = when {
        unlocked -> FieldMenuDesign.mint
        canPurchase -> FieldMenuDesign.gold
        else -> mutedText
    }

    val borderColor = when {
        selected -> FieldMenuDesign.gold
        unlocked -> palette.signature.copy(alpha = 0.58f)
        canPurchase -> FieldMenuDesign.gold.copy(alpha = 0.55f + 0.35f * readyPulse)
        highContrast -> Color.White.copy(alpha = 0.55f)
        else -> Color.White.copy(alpha = 0.12f)
    }
    val cardBrush = when {
        selected -> Brush.verticalGradient(listOf(Color(0xF5152438), Color(0xF50B1422)))
        unlocked -> Brush.horizontalGradient(listOf(palette.signature.copy(alpha = 0.14f), palette.cardBottom))
        canPurchase -> Brush.horizontalGradient(listOf(FieldMenuDesign.gold.copy(alpha = 0.10f), palette.cardBottom))
        else -> Brush.verticalGradient(listOf(palette.cardTop.copy(alpha = 0.72f), palette.cardBottom.copy(alpha = 0.84f)))
    }

    Surface(
        onClick = onSelect,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { this.selected = selected },
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        border = BorderStroke(if (selected || canPurchase) 1.5.dp else 1.dp, borderColor),
        shadowElevation = if (selected || canPurchase) 4.dp else 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBrush)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showCategoryMedallion) {
                    NodeMedallion(
                        node = node,
                        palette = palette,
                        selected = selected,
                        readyPulse = readyPulse
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = categoryLabel,
                        color = if (unlocked || canPurchase || selected) categoryColor else categoryColor.copy(alpha = 0.65f),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        )
                    )
                    Text(
                        text = node.name,
                        color = if (unlocked || canPurchase || selected) FieldMenuDesign.text else mutedText,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = statusColor.copy(alpha = if (unlocked || canPurchase) 0.16f else 0.08f),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = if (unlocked || canPurchase) 0.58f else 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (unlocked) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(12.dp)
                            )
                        } else if (canPurchase) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Text(
                            text = statusLabel,
                            color = statusColor,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        )
                    }
                }
            }

            // Collapsed 2-line preview so players can scan effects without opening every card
            if (!selected) {
                node.description?.takeIf { it.isNotBlank() }?.let { desc ->
                    Text(
                        text = desc,
                        color = mutedText,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.5.sp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                node.activeCombatSkill?.let { active ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (active.basePower > 0) {
                            SkillStatPill("Power ${active.basePower}", palette.signature)
                        }
                        if (active.cooldown > 0) {
                            SkillStatPill("${active.cooldown}T CD", FieldMenuDesign.gold)
                        }
                    }
                }
            }

            // Expanded inline detail + Unlock CTA
            AnimatedVisibility(
                visible = selected,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                    SkillNodeDetailsBody(
                        node = node,
                        palette = palette,
                        onUnlock = onUnlock
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkillNodeDetailsBody(
    node: SkillTreeNodeUi,
    palette: SkillTreePalette,
    onUnlock: (String) -> Unit
) {
    val highContrast = LocalFieldMenuHighContrast.current
    val largeTargets = LocalFieldMenuLargeTargets.current
    val mutedText = if (highContrast) FieldMenuDesign.text else FieldMenuDesign.textMuted

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = node.description ?: "Unique ability upgrade.",
            color = FieldMenuDesign.text,
            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp)
        )

        node.activeCombatSkill?.let { active ->
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (active.basePower > 0) {
                    SkillStatPill("Power ${active.basePower}", palette.signature)
                }
                if (active.cooldown > 0) {
                    SkillStatPill("Cooldown ${active.cooldown}T", FieldMenuDesign.gold)
                }
                active.scaling?.takeIf { it.isNotBlank() }?.let { scaling ->
                    SkillStatPill(
                        "Scales: ${scaling.replaceFirstChar { it.uppercase(Locale.ROOT) }}",
                        Color(0xFF93C5FD)
                    )
                }
                active.targeting?.takeIf { it.isNotBlank() }?.let { target ->
                    SkillStatPill(
                        target.replace('_', ' ').replaceFirstChar { it.uppercase(Locale.ROOT) },
                        mutedText
                    )
                }
                active.statusApplications.forEach { status ->
                    SkillStatPill(
                        status.replace('_', ' ').replaceFirstChar { it.uppercase(Locale.ROOT) },
                        FieldMenuDesign.coral
                    )
                }
            }
        }

        if (!node.status.unlocked) {
            if (!node.status.meetsTierRequirement) {
                Text(
                    text = "Invest ${node.status.requiredApForTier} AP in this tree to unlock this tier.",
                    color = FieldMenuDesign.gold,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                )
            }
            if (node.requirements.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    node.requirements.forEach { req ->
                        val met = req.id !in node.status.unmetRequirements
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (met) Icons.Filled.CheckCircle else Icons.Filled.Lock,
                                contentDescription = null,
                                tint = if (met) FieldMenuDesign.mint else FieldMenuDesign.coral,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (met) req.label else "Requires: ${req.label}",
                                color = if (met) mutedText else FieldMenuDesign.coral,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (met) FontWeight.Normal else FontWeight.SemiBold
                                )
                            )
                        }
                    }
                }
            }
            Button(
                onClick = { onUnlock(node.id) },
                enabled = node.status.canPurchase,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (largeTargets) 54.dp else 46.dp),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    width = 1.5.dp,
                    color = if (node.status.canPurchase) FieldMenuDesign.gold else Color.White.copy(alpha = 0.14f)
                ),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FieldMenuDesign.gold,
                    contentColor = Color(0xFF140D04),
                    disabledContainerColor = FieldMenuDesign.deepCard,
                    disabledContentColor = mutedText
                )
            ) {
                Icon(
                    imageVector = if (node.status.canPurchase) Icons.Filled.Bolt else Icons.Filled.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = when {
                        node.status.canPurchase -> "Unlock (${node.costAp} AP)"
                        !node.status.hasEnoughAp -> "Need ${node.costAp} AP"
                        else -> "Locked"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                )
            }
        }
    }
}

@Composable
private fun SkillStatPill(label: String, tint: Color) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = tint.copy(alpha = 0.12f),
        border = BorderStroke(0.9.dp, tint.copy(alpha = 0.42f))
    ) {
        Text(
            text = label,
            color = tint,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            ),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp)
        )
    }
}
