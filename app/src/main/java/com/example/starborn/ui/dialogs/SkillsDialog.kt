package com.example.starborn.ui.dialogs

import com.example.starborn.domain.combat.SkillEconomy
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.starborn.R
import com.example.starborn.data.local.Theme
import com.example.starborn.domain.combat.CombatElements
import com.example.starborn.domain.combat.CombatClarity
import com.example.starborn.domain.model.Player
import com.example.starborn.domain.model.Skill
import com.example.starborn.feature.combat.presentation.IncomingThreatUi
import com.example.starborn.ui.combat.EncounterThreatCard
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.starborn.feature.combat.presentation.abilityCompactPowerLabel
import com.example.starborn.feature.combat.presentation.abilityPowerLabel
import com.example.starborn.feature.combat.presentation.isHealingSkill
import com.example.starborn.feature.combat.presentation.isPureSupportSkill
import com.example.starborn.feature.combat.presentation.weaknessLabel
import com.example.starborn.feature.combat.ui.CombatNameFont
import com.example.starborn.feature.combat.ui.components.CombatDrawerCloseButton
import com.example.starborn.feature.combat.ui.components.CombatDrawerUseButton
import com.example.starborn.feature.combat.ui.components.carbonTacticalChrome
import com.example.starborn.feature.combat.ui.components.colorForStatus
import com.example.starborn.feature.combat.ui.components.combatCarbonPanelColor
import com.example.starborn.feature.combat.ui.components.combatSignatureColor
import com.example.starborn.feature.combat.ui.components.weaknessTintColor
import com.example.starborn.shared.combat.ElementGlyph
import com.example.starborn.feature.combat.ui.titleCaseName
import com.example.starborn.feature.combat.viewmodel.CombatViewModel
import com.example.starborn.feature.combat.viewmodel.TargetRequirement
import com.example.starborn.ui.background.rememberAssetPainter
import com.example.starborn.ui.components.maestroTag
import com.example.starborn.ui.theme.themeColor
import java.util.Locale


@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SkillsDialog(
    player: Player,
    skills: List<Skill>,
    viewModel: CombatViewModel,
    onDismiss: () -> Unit,
    onSkillSelected: (Skill) -> Unit,
    allowedSkillIds: Set<String>? = null,
    highlightedSkillId: String? = null,
    theme: Theme? = null,
    highContrastMode: Boolean = false,
    inlineDrawer: Boolean = false,
    maxDrawerHeight: Dp = 420.dp,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val actorSignature = combatSignatureColor(player.id)
    val accent = actorSignature
    val border = actorSignature
    val panel = combatCarbonPanelColor(theme?.bg?.let { themeColor(it, Color(0xFF0A1120)) })
    val momentum = viewModel.momentumFor(player.id)
    val (infusedElement, infusedStatus) = viewModel.weaponInfusionFor(player.id)
    var detailSkill by remember(player.id) { mutableStateOf<Skill?>(null) }
    val useCompactRows = inlineDrawer
    val battle by viewModel.state.collectAsState()

    val drawerBody: @Composable ColumnScope.() -> Unit = {
        val activeDetail = detailSkill
        if (inlineDrawer && activeDetail != null) {
            InlineAbilityDetailsBody(
                skill = activeDetail,
                protectionHint = viewModel.runtime.controlProtectionHint(activeDetail, battle),
                targetRequirement = viewModel.targetRequirementFor(activeDetail),
                cooldownRemaining = viewModel.skillCooldownRemaining(player.id, activeDetail.id),
                momentum = momentum,
                infusedElement = infusedElement,
                infusedStatus = infusedStatus,
                brittleEnemy = viewModel.hasBrittleEnemy(),
                cryoBypass = viewModel.hasCryoBypass(player.id),
                accent = accent,
                border = border,
                highContrastMode = highContrastMode,
                onBack = { detailSkill = null }
            )
        } else {
            if (useCompactRows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val portraitPainter = rememberAssetPainter(
                        player.miniIconPath,
                        painterResource(R.drawable.main_menu_background)
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF151C28),
                        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.72f)),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Image(
                            painter = portraitPainter,
                            contentDescription = titleCaseName(player.name),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(2.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        Text(
                            text = "ABILITIES",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = CombatNameFont,
                                fontSize = 9.5.sp,
                                lineHeight = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp
                            ),
                            color = accent.copy(alpha = 0.92f),
                            maxLines = 1
                        )
                        Text(
                            text = titleCaseName(player.name),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = CombatNameFont,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    MomentumGaugePill(
                        momentum = momentum,
                        borderColor = accent
                    )
                    CombatDrawerCloseButton(
                        label = "Close",
                        accent = accent,
                        onClick = onDismiss,
                        minHeight = 36.dp,
                        modifier = Modifier.maestroTag("combat-abilities-close")
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.5.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.85f),
                                    accent.copy(alpha = 0.25f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                if (momentum > 0) {
                    InlineOverchargeStrip(
                        momentum = momentum,
                        accent = accent
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val portraitPainter = rememberAssetPainter(
                        player.miniIconPath,
                        painterResource(R.drawable.main_menu_background)
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF151C28),
                        border = BorderStroke(1.dp, border.copy(alpha = 0.45f)),
                        modifier = Modifier.size(if (inlineDrawer) 40.dp else 44.dp)
                    ) {
                        Image(
                            painter = portraitPainter,
                            contentDescription = titleCaseName(player.name),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(3.dp)
                                .clip(RoundedCornerShape(9.dp))
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = "${titleCaseName(player.name).uppercase(Locale.getDefault())} · READY",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = CombatNameFont,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp
                            ),
                            color = accent.copy(alpha = 0.90f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Abilities",
                            style = (if (inlineDrawer) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall).copy(
                                fontFamily = CombatNameFont,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    MomentumGaugePill(
                        momentum = momentum,
                        borderColor = border
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.82f),
                                    border.copy(alpha = 0.28f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                OverchargeStrip(
                    momentum = momentum,
                    border = border
                )
            }

            if (infusedElement != null || infusedStatus != null) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Weapon",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFF9FB4C4),
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    infusedElement?.let { elem ->
                        AbilitySpecChip(
                            text = weaknessLabel(elem),
                            tint = weaknessTintColor(elem),
                            elementGlyph = elem
                        )
                    }
                    infusedStatus?.let { status ->
                        AbilitySpecChip(
                            text = "On hit · $status",
                            tint = accent
                        )
                    }

                }
            }

            if (skills.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.05f),
                    border = BorderStroke(1.dp, border.copy(alpha = 0.24f))
                ) {
                    Text(
                        text = "No abilities available.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp)
                    )
                }
            } else {
                val techniques = remember(skills) {
                    skills.filterNot { it.type.equals("source_art", ignoreCase = true) }
                }
                val sourceArts = remember(skills) {
                    skills.filter { it.type.equals("source_art", ignoreCase = true) }
                }
                val showGroupHeaders = techniques.isNotEmpty() && sourceArts.isNotEmpty()
                val renderSkillRow: @Composable (Skill) -> Unit = { skill ->
                    val allowedByGuide = allowedSkillIds == null || skill.id in allowedSkillIds
                    val unavailableReason = if (!allowedByGuide) {
                        "Follow the tutorial's highlighted ability"
                    } else {
                        viewModel.skillUnavailableReason(player.id, skill)
                    }
                    val canUse = unavailableReason == null
                    val cooldown = viewModel.skillCooldownRemaining(player.id, skill.id)
                    val highlighted = skill.id == highlightedSkillId
                    val scopeLabel = viewModel.skillTargetScopeLabel(skill)
                    val tacticalHint = viewModel.tacticalHintForSkill(player.id, skill)
                    val protection = viewModel.runtime.controlProtectionHint(skill, battle)
                    if (useCompactRows) {
                        CompactAbilityRow(
                            protectionHint = protection,
                            actorName = titleCaseName(player.name),
                            skill = skill,
                            cooldownRemaining = cooldown,
                            canUse = canUse,
                            unavailableReason = unavailableReason,
                            highlighted = highlighted,
                            momentum = momentum,
                            infusedElement = infusedElement,
                            tacticalHint = tacticalHint,
                            accent = accent,
                            border = border,
                            highContrastMode = highContrastMode,
                            targetScopeLabel = scopeLabel,
                            onDetails = { detailSkill = skill },
                            onUse = { onSkillSelected(skill) }
                        )
                    } else {
                        AbilityRow(
                            skill = skill,
                            cooldownRemaining = cooldown,
                            canUse = canUse,
                            unavailableReason = unavailableReason,
                            highlighted = highlighted,
                            momentum = momentum,
                            infusedElement = infusedElement,
                            brittleEnemy = viewModel.hasBrittleEnemy(),
                            cryoBypass = viewModel.hasCryoBypass(player.id),
                            tacticalHint = listOfNotNull(protection, tacticalHint).joinToString("\n").ifEmpty { null },
                            accent = accent,
                            border = border,
                            highContrastMode = highContrastMode,
                            onDetails = { detailSkill = skill },
                            onUse = { onSkillSelected(skill) },
                            targetScopeLabel = scopeLabel
                        )
                    }
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = if (inlineDrawer) maxDrawerHeight else 430.dp),
                    verticalArrangement = Arrangement.spacedBy(if (useCompactRows) 5.dp else 9.dp)
                ) {
                    if (showGroupHeaders) {
                        item(key = "section_techniques") {
                            AbilitySectionHeader(
                                title = "TECHNIQUES",
                                accent = accent
                            )
                        }
                    }
                    items(techniques, key = { it.id }) { skill ->
                        renderSkillRow(skill)
                    }
                    if (showGroupHeaders) {
                        item(key = "section_source_arts") {
                            AbilitySectionHeader(
                                title = "SOURCE ARTS",
                                accent = Color(0xFF9BE7FF),
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                    items(sourceArts, key = { it.id }) { skill ->
                        renderSkillRow(skill)
                    }
                }
            }

            if (!useCompactRows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (skills.isEmpty()) "" else "${skills.size} ${if (skills.size == 1) "ability" else "abilities"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF93A7B6)
                    )
                    DialogTacticalButton(
                        label = "Close",
                        icon = Icons.Filled.Close,
                        accent = accent,
                        border = border,
                        onClick = onDismiss,
                        modifier = Modifier.maestroTag("combat-abilities-close")
                    )
                }
            }
        }
    }

    if (inlineDrawer) {
        CombatInlineDrawerFrame(
            accent = accent,
            border = border,
            panel = panel,
            highContrastMode = highContrastMode,
            maxHeight = maxDrawerHeight,
            modifier = modifier,
            content = drawerBody
        )
    } else {
        CombatDialogFrame(
            onDismiss = onDismiss,
            accent = accent,
            border = border,
            panel = panel,
            highContrastMode = highContrastMode,
            content = drawerBody
        )

        detailSkill?.let { skill ->
            AbilityDetailsDialog(
                skill = skill,
                targetRequirement = viewModel.targetRequirementFor(skill),
                cooldownRemaining = viewModel.skillCooldownRemaining(player.id, skill.id),
                momentum = momentum,
                infusedElement = infusedElement,
                infusedStatus = infusedStatus,
                brittleEnemy = viewModel.hasBrittleEnemy(),
                cryoBypass = viewModel.hasCryoBypass(player.id),
                accent = accent,
                border = border,
                panel = panel,
                highContrastMode = highContrastMode,
                onDismiss = { detailSkill = null }
            )
        }
    }
}

@Composable
internal fun CombatInlineDrawerFrame(
    accent: Color,
    border: Color,
    panel: Color,
    highContrastMode: Boolean,
    maxHeight: Dp,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 12.dp, bottomEnd = 12.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .heightIn(max = maxHeight)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = shape,
            color = panel.copy(alpha = if (highContrastMode) 0.99f else 0.96f),
            border = BorderStroke(
                width = 1.25.dp,
                color = border.copy(alpha = if (highContrastMode) 0.88f else 0.62f)
            ),
            shadowElevation = 18.dp,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(accent.copy(alpha = 0.14f), Color(0x00070D19))
                        )
                    )
                    .carbonTacticalChrome(
                        accent = accent,
                        cornerLength = 9.dp,
                        inset = 4.dp,
                        strokeWidth = 1.4.dp,
                        topRimAlpha = 0.88f,
                        bracketAlpha = 0.78f
                    )
                    .padding(start = 14.dp, top = 11.dp, end = 14.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun CombatDialogFrame(
    onDismiss: () -> Unit,
    accent: Color,
    border: Color,
    panel: Color,
    highContrastMode: Boolean,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 520.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = panel.copy(alpha = if (highContrastMode) 0.99f else 0.96f),
                border = BorderStroke(
                    width = 1.25.dp,
                    color = border.copy(alpha = if (highContrastMode) 0.85f else 0.62f)
                ),
                shadowElevation = 18.dp,
                tonalElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(accent.copy(alpha = 0.14f), Color.Transparent)
                            )
                        )
                        .carbonTacticalChrome(
                            accent = accent,
                            cornerLength = 10.dp,
                            inset = 4.dp,
                            strokeWidth = 1.5.dp,
                            topRimAlpha = 0.88f,
                            bracketAlpha = 0.78f
                        )
                        .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content
                )
            }
        }
    }
}

@Composable
private fun DialogTacticalButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    border: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    CombatDrawerCloseButton(
        label = label,
        accent = accent,
        icon = icon,
        minHeight = 40.dp,
        onClick = onClick,
        modifier = modifier
    )
}

@Composable
private fun InlineOverchargeStrip(
    momentum: Int,
    accent: Color
) {
    val isMax = momentum >= 3
    val stripColor = if (isMax) Color(0xFFFFD67B) else accent
    val text = when (momentum) {
        1 -> "⚡ OVERCHARGE 1/3 · +25% attack power"
        2 -> "⚡ OVERCHARGE 2/3 · +50% attack power · -1 Turn CD"
        else -> "⚡ MAX · +80% attack · -1 CD · Crit on hit"
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isMax) Color(0xFF3E2A0B).copy(alpha = 0.88f) else stripColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, stripColor.copy(alpha = if (isMax) 0.86f else 0.56f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = CombatNameFont,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp
            ),
            color = if (isMax) Color(0xFFFFF4CC) else Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.5.dp)
        )
    }
}

@Composable
private fun MomentumGaugePill(
    momentum: Int,
    borderColor: Color
) {
    val clamped = momentum.coerceIn(0, 3)
    val gaugeTint = when {
        clamped >= 3 -> Color(0xFFFFD67B)
        clamped > 0 -> borderColor
        else -> Color(0xFF7B93A8)
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF101824),
        border = BorderStroke(
            1.dp,
            if (clamped > 0) gaugeTint.copy(alpha = 0.72f) else borderColor.copy(alpha = 0.34f)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = if (clamped >= 3) "⚡ MAX" else "⚡ $clamped/3",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (clamped > 0) gaugeTint else Color(0xFFA7BCCB)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(3) { index ->
                    Box(
                        modifier = Modifier
                            .width(12.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (index < clamped) gaugeTint else Color.White.copy(alpha = 0.14f)
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun OverchargeStrip(
    momentum: Int,
    border: Color
) {
    if (momentum > 0) {
        val (bannerBg, overchargeText) = when (momentum) {
            1 -> Color(0xFF00E5FF).copy(alpha = 0.18f) to "⚡ OVERCHARGE: +25% attack power"
            2 -> Color(0xFF00E5FF).copy(alpha = 0.22f) to "⚡ OVERCHARGE: +50% attack power + 1-Turn CD Refund"
            3 -> Color(0xFFFFD700).copy(alpha = 0.22f) to "⚡ MAX · +80% attack · -1 CD · Crit on hit"
            else -> Color.Transparent to ""
        }
        val stripBorder = if (momentum >= 3) Color(0xFFFFD700) else Color(0xFF00E5FF)
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = bannerBg,
            border = BorderStroke(1.dp, stripBorder.copy(alpha = 0.72f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = overchargeText,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
            )
        }
    } else {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = Color(0xFF101924),
            border = BorderStroke(1.dp, border.copy(alpha = 0.24f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "⚡ Basic attacks build Momentum to Overcharge abilities (up to 3 stacks)",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFB5C7D4),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
            )
        }
    }
}

@Composable
internal fun IncomingThreatStrip(threats: List<IncomingThreatUi>, onInspect: ((String) -> Unit)? = null) {
    if (threats.isEmpty()) return
    Column(
        Modifier.fillMaxWidth().heightIn(max = 126.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        threats.forEach { threat ->
            EncounterThreatCard(threat, onInspect, Modifier.fillMaxWidth(), detailed = true)
        }
    }
}

@Composable
private fun CompactAbilityRow(
    protectionHint: String?,
    actorName: String,
    skill: Skill,
    cooldownRemaining: Int,
    canUse: Boolean,
    unavailableReason: String?,
    highlighted: Boolean,
    momentum: Int,
    infusedElement: String?,
    tacticalHint: String? = null,
    accent: Color,
    border: Color,
    highContrastMode: Boolean,
    targetScopeLabel: String?,
    onDetails: () -> Unit,
    onUse: () -> Unit
) {
    val visuals = remember(skill, infusedElement) { abilityCardVisuals(skill, infusedElement) }
    val scopeText = targetScopeLabel ?: inferTargetScopeFallback(skill, visuals)
    val payment = SkillEconomy.resolve(skill, momentum)
    val scalesWithOvercharge = payment.powerTier > 0
    val maxOvercharged = canUse && scalesWithOvercharge && momentum >= 3
    val overchargeHighlight = if (momentum >= 3) Color(0xFFFFD67B) else accent
    val statusPreview = remember(skill, visuals) {
        val statusNames = skill.statusApplications.orEmpty()
            .mapNotNull { raw -> raw.takeIf { it.isNotBlank() }?.let(CombatClarity::statusName) }
            .distinct()
            .filterNot { name -> name.equals(visuals.primaryLabel, ignoreCase = true) }
            .take(1)
        buildList {
            if (visuals.breaksGuard) add("Guard Break")
            addAll(statusNames)
        }.joinToString(" · ")
    }
    val effectiveCooldown = payment.cooldown
    val cooldownTag = when {
        !canUse || skill.cooldown <= 0 -> null
        effectiveCooldown < skill.cooldown -> "${effectiveCooldown}-turn CD"
        else -> "${skill.cooldown}-turn CD"
    }
    val overchargePill = when {
        !canUse || !scalesWithOvercharge -> null
        payment.criticalOnHit -> "+80% CRIT"
        momentum >= 3 -> "+80%"
        momentum == 2 -> "+50%"
        else -> "+25%"
    }
    val subtitleText = buildString {
        append(scopeText)
        if (statusPreview.isNotEmpty()) {
            append(" · ")
            append(statusPreview)
        }
        if (visuals.primaryLabel.isNotBlank() &&
            !statusPreview.contains(visuals.primaryLabel, ignoreCase = true)
        ) {
            append(" · ")
            append(visuals.primaryLabel)
        }
        val costText = unavailableReason?.takeUnless { it == "On cooldown" } ?: payment.preview
        if (costText.isNotBlank()) {
            append(" · ")
            append(costText)
        }
    }
    val stackForLargeText = LocalDensity.current.fontScale >= 1.3f
    val statusText = when {
        canUse -> "Use"
        cooldownRemaining > 0 -> if (cooldownRemaining == 1) "1 turn" else "$cooldownRemaining turns"
        else -> "Locked"
    }
    val rowAccessibility = buildString {
        append("$actorName, ${skill.name}, $subtitleText, ")
        if (canUse) append("ready to use")
        else append(unavailableReason ?: statusText)
        protectionHint?.let { append(". $it") }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .maestroTag("combat-ability-row-${skill.id}"),
        shape = RoundedCornerShape(10.dp),
        color = when {
            highlighted -> accent.copy(alpha = 0.18f)
            maxOvercharged -> Color(0xFF1F180D).copy(alpha = 0.94f)
            canUse -> Color(0xFF0E1726).copy(alpha = if (highContrastMode) 0.97f else 0.92f)
            else -> Color(0xFF0A101A).copy(alpha = 0.82f)
        },
        border = BorderStroke(
            width = if (highlighted || maxOvercharged || (canUse && tacticalHint != null)) 1.35.dp else 1.dp,
            color = when {
                highlighted -> accent
                !canUse -> Color.White.copy(alpha = 0.14f)
                maxOvercharged -> Color(0xFFFFD67B).copy(alpha = 0.78f)
                tacticalHint != null -> Color(0xFFFFD48B).copy(alpha = 0.72f)
                scalesWithOvercharge -> overchargeHighlight.copy(alpha = 0.56f)
                else -> visuals.tint.copy(alpha = 0.36f)
            }
        )
    ) {
        val rowChrome = if (highlighted || maxOvercharged) {
            Modifier.carbonTacticalChrome(
                accent = if (maxOvercharged) Color(0xFFFFD67B) else accent,
                topRimAlpha = 0.72f,
                bracketAlpha = 0f
            )
        } else Modifier
        if (stackForLargeText) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(rowChrome)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onDetails)
                        .semantics(mergeDescendants = true) { contentDescription = "$rowAccessibility. Tap for details." },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (visuals.elementKey != null) {
                        ElementGlyph(
                            element = visuals.elementKey,
                            tint = if (canUse) visuals.tint else visuals.tint.copy(alpha = 0.42f),
                            modifier = Modifier.size(12.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (canUse) visuals.tint else visuals.tint.copy(alpha = 0.42f))
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = skill.name,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = CombatNameFont,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (canUse) Color.White else Color.White.copy(alpha = 0.64f)
                        )
                        Text(
                            text = subtitleText + (cooldownTag?.let { " · $it" } ?: ""),
                            style = MaterialTheme.typography.labelSmall,
                            color = visuals.tint.copy(alpha = if (canUse) 0.9f else 0.55f)
                        )
                        protectionHint?.let { ControlProtectionText(it) }
                        if (tacticalHint != null) {
                            Text(
                                text = tacticalHint,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFFFFD48B).copy(alpha = if (canUse) 0.96f else 0.60f)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    CompactAbilityActionButton(
                        protectionHint = protectionHint,
                        skillName = skill.name,
                        statusText = statusText,
                        canUse = canUse,
                        accent = if (scalesWithOvercharge) overchargeHighlight else visuals.tint,
                        highlighted = highlighted || scalesWithOvercharge,
                        maxOvercharge = maxOvercharged,
                        onUse = onUse,
                        onDetails = onDetails
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(rowChrome)
                    .heightIn(min = 50.dp)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onDetails)
                        .semantics(mergeDescendants = true) { contentDescription = "$rowAccessibility. Tap for details." },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (visuals.elementKey != null) {
                        ElementGlyph(
                            element = visuals.elementKey,
                            tint = if (canUse) visuals.tint else visuals.tint.copy(alpha = 0.42f),
                            modifier = Modifier.size(13.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (canUse) visuals.tint else visuals.tint.copy(alpha = 0.42f))
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = skill.name,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = CombatNameFont,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (canUse) Color.White else Color.White.copy(alpha = 0.64f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (overchargePill != null) {
                                Text(
                                    text = overchargePill,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = CombatNameFont,
                                        fontSize = 9.5.sp,
                                        lineHeight = 11.sp,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = if (maxOvercharged) Color(0xFF140D04) else Color.White,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (maxOvercharged) Color(0xFFFFD67B) else overchargeHighlight.copy(alpha = 0.34f))
                                        .padding(horizontal = 4.dp, vertical = 1.dp),
                                    maxLines = 1
                                )
                            } else if (cooldownTag != null) {
                                Text(
                                    text = cooldownTag,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        lineHeight = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = Color(0xFFAABCCF),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .padding(horizontal = 4.dp, vertical = 1.dp),
                                    maxLines = 1
                                )
                            }
                        }
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.labelSmall,
                            color = visuals.tint.copy(alpha = if (canUse) 0.9f else 0.55f),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        protectionHint?.let { ControlProtectionText(it) }
                        if (tacticalHint != null) {
                            Text(
                                text = tacticalHint,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFFFFD48B).copy(alpha = if (canUse) 0.96f else 0.60f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                CompactAbilityActionButton(
                    protectionHint = protectionHint,
                    skillName = skill.name,
                    statusText = statusText,
                    canUse = canUse,
                    accent = if (scalesWithOvercharge) overchargeHighlight else visuals.tint,
                    highlighted = highlighted || scalesWithOvercharge,
                    maxOvercharge = maxOvercharged,
                    onUse = onUse,
                    onDetails = onDetails
                )
            }
        }
    }
}

@Composable
private fun ControlProtectionText(text: String) {
    Text(text, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFFFFD48B))
}

@Composable
private fun CompactAbilityActionButton(
    protectionHint: String?,
    skillName: String,
    statusText: String,
    canUse: Boolean,
    accent: Color,
    highlighted: Boolean,
    maxOvercharge: Boolean,
    onUse: () -> Unit,
    onDetails: () -> Unit
) {
    CombatDrawerUseButton(
        label = statusText,
        enabled = canUse,
        accent = accent,
        highlighted = highlighted,
        maxOvercharge = maxOvercharge,
        onClick = onUse,
        onDisabledClick = onDetails,
        minHeight = 38.dp,
        minWidth = 68.dp,
        modifier = Modifier.semantics {
            protectionHint?.let { stateDescription = it }
            contentDescription = if (canUse) "Use $skillName" else "$skillName unavailable: $statusText. Tap for details."
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AbilityRow(
    skill: Skill,
    cooldownRemaining: Int,
    canUse: Boolean,
    unavailableReason: String?,
    highlighted: Boolean,
    momentum: Int = 0,
    infusedElement: String? = null,
    brittleEnemy: Boolean = false,
    cryoBypass: Boolean = false,
    tacticalHint: String? = null,
    accent: Color,
    border: Color,
    highContrastMode: Boolean,
    onDetails: () -> Unit,
    onUse: () -> Unit,
    targetScopeLabel: String? = null
) {
    val visuals = remember(skill, infusedElement) { abilityCardVisuals(skill, infusedElement) }
    val stackActions = LocalDensity.current.fontScale >= 1.3f
    val payment = SkillEconomy.resolve(skill, momentum)
    val scalesWithOvercharge = payment.powerTier > 0
    val overchargeHighlight = if (momentum >= 3) Color(0xFFFFD700) else Color(0xFF00E5FF)
    val cardColor = when {
        highlighted -> accent.copy(alpha = 0.16f)
        canUse -> Color(0xFF0D1622).copy(alpha = if (highContrastMode) 0.96f else 0.90f)
        else -> Color(0xFF0A1018).copy(alpha = 0.84f)
    }
    val cardBorder = when {
        highlighted -> accent
        !canUse -> Color.White.copy(alpha = 0.14f)
        scalesWithOvercharge -> overchargeHighlight.copy(alpha = 0.56f)
        else -> visuals.tint.copy(alpha = 0.38f)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = cardColor,
        border = BorderStroke(if (highlighted) 1.5.dp else 1.dp, cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (visuals.elementKey != null) {
                    ElementGlyph(
                        element = visuals.elementKey,
                        tint = if (canUse) visuals.tint else visuals.tint.copy(alpha = 0.42f),
                        modifier = Modifier.size(13.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (canUse) visuals.tint else visuals.tint.copy(alpha = 0.42f)
                            )
                    )
                }
                Text(
                    text = skill.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = CombatNameFont,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (canUse) Color.White else Color.White.copy(alpha = 0.62f),
                    modifier = Modifier.weight(1f)
                )
                val badgeLabel = when {
                    visuals.isSourceArt -> "${visuals.primaryLabel.uppercase(Locale.getDefault())} · ART"
                    else -> visuals.primaryLabel.uppercase(Locale.getDefault())
                }
                AbilitySpecChip(
                    text = badgeLabel,
                    tint = visuals.tint,
                    muted = !canUse,
                    elementGlyph = visuals.elementKey
                )
            }

            val powerChip = remember(skill, momentum) {
                abilityCompactPowerLabel(skill, momentum)
            }
            val scopeText = targetScopeLabel ?: inferTargetScopeFallback(skill, visuals)
            val statusPreviews = remember(skill, visuals) {
                skill.statusApplications.orEmpty()
                    .mapNotNull { raw ->
                        raw.takeIf { it.isNotBlank() }?.let { it to CombatClarity.statusName(it) }
                    }
                    .distinctBy { it.second }
                    .filterNot { (_, name) -> name.equals(visuals.primaryLabel, ignoreCase = true) }
                    .take(2)
            }
            val brittleHint = listOfNotNull(tacticalHint, CombatElements.brittleHint(skill, infusedElement, brittleEnemy, cryoBypass))
                .joinToString(" · ")
                .takeIf { it.isNotBlank() }
            val metaParts = buildList {
                if (payment.preview != unavailableReason) add(payment.preview)
                add(abilityCooldownLabel(skill.cooldown, cooldownRemaining, payment.powerTier))
                if (CombatElements.inheritsWeaponElement(skill, infusedElement)) add("Weapon element")
                skill.scaling?.takeIf { it.isNotBlank() }?.let { add("${it.toDisplayLabel()} scaling") }
                skill.usesPerBattle?.let { uses -> add("$uses/battle") }
            }

            if (stackActions) {
                AbilityDetailsBlock(
                    skill = skill,
                    description = CombatElements.skillDescription(skill, infusedElement),
                    visuals = visuals,
                    powerChip = powerChip,
                    scopeText = scopeText,
                    statusPreviews = statusPreviews,
                    brittleHint = brittleHint,
                    metaParts = metaParts,
                    cooldownRemaining = cooldownRemaining,
                    unavailableReason = unavailableReason,
                    canUse = canUse,
                    momentum = payment.powerTier
                )
                AbilityRowActions(
                    skillName = skill.name,
                    cooldownRemaining = cooldownRemaining,
                    canUse = canUse,
                    overcharged = canUse && scalesWithOvercharge,
                    maxOvercharged = canUse && scalesWithOvercharge && momentum >= 3,
                    elementTint = visuals.tint,
                    accent = accent,
                    border = border,
                    stackedFooter = true,
                    onDetails = onDetails,
                    onUse = onUse
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    AbilityDetailsBlock(
                        skill = skill,
                        description = CombatElements.skillDescription(skill, infusedElement),
                        visuals = visuals,
                        powerChip = powerChip,
                        scopeText = scopeText,
                        statusPreviews = statusPreviews,
                        brittleHint = brittleHint,
                        metaParts = metaParts,
                        cooldownRemaining = cooldownRemaining,
                        unavailableReason = unavailableReason,
                        canUse = canUse,
                        momentum = payment.powerTier,
                        modifier = Modifier.weight(1f)
                    )
                    AbilityRowActions(
                        skillName = skill.name,
                        cooldownRemaining = cooldownRemaining,
                        canUse = canUse,
                        overcharged = canUse && scalesWithOvercharge,
                        maxOvercharged = canUse && scalesWithOvercharge && momentum >= 3,
                        elementTint = visuals.tint,
                        accent = accent,
                        border = border,
                        stackedFooter = false,
                        onDetails = onDetails,
                        onUse = onUse
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AbilityDetailsBlock(
    skill: Skill,
    description: String,
    visuals: AbilityCardVisuals,
    powerChip: String?,
    scopeText: String,
    statusPreviews: List<Pair<String, String>>,
    brittleHint: String?,
    metaParts: List<String>,
    cooldownRemaining: Int,
    unavailableReason: String?,
    canUse: Boolean,
    momentum: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        if (description.isNotBlank()) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = if (canUse) Color(0xFFC7D5E0) else Color(0xFF8393A0),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (powerChip != null) {
                val chipTint = when {
                    !canUse -> Color(0xFF8A9BA8)
                    momentum >= 3 && skill.basePower > 0 && !visuals.isNonHealSupport -> Color(0xFFFFD700)
                    momentum > 0 && skill.basePower > 0 && !visuals.isNonHealSupport -> Color(0xFF00E5FF)
                    visuals.isHeal -> Color(0xFF81C784)
                    else -> visuals.tint
                }
                AbilitySpecChip(text = powerChip, tint = chipTint, muted = !canUse)
            }
            AbilitySpecChip(
                text = scopeText,
                tint = Color(0xFF9CC2DA),
                muted = !canUse
            )
            if (visuals.breaksGuard) {
                AbilitySpecChip(
                    text = "Guard Break",
                    tint = Color(0xFFFFB74D),
                    muted = !canUse
                )
            }
            statusPreviews.forEach { (statusId, statusName) ->
                AbilitySpecChip(
                    text = statusName,
                    tint = colorForStatus(statusId),
                    muted = !canUse
                )
            }
        }
        brittleHint?.let {
            Text(it, style = MaterialTheme.typography.labelSmall, color = Color(0xFFE0CBFF))
        }
        Text(
            text = metaParts.joinToString(" · "),
            style = MaterialTheme.typography.labelSmall,
            color = if (cooldownRemaining > 0) Color(0xFFFFC857) else Color(0xFF9CB2C2)
        )
        unavailableReason?.let { reason ->
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFFFFC857).copy(alpha = 0.12f),
                border = BorderStroke(1.dp, Color(0xFFFFC857).copy(alpha = 0.42f))
            ) {
                Text(
                    text = reason,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color(0xFFFFD57E),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AbilityRowActions(
    skillName: String,
    cooldownRemaining: Int,
    canUse: Boolean,
    overcharged: Boolean,
    maxOvercharged: Boolean,
    elementTint: Color,
    accent: Color,
    border: Color,
    stackedFooter: Boolean,
    onDetails: () -> Unit,
    onUse: () -> Unit
) {
    val useContainer = when {
        !canUse -> Color(0xFF141820)
        maxOvercharged -> Color(0xFF2B2310)
        overcharged -> Color(0xFF122838)
        else -> Color(0xFF1E2534)
    }
    val useContent = when {
        !canUse && cooldownRemaining > 0 -> Color(0xFFFFC857).copy(alpha = 0.88f)
        !canUse -> Color.White.copy(alpha = 0.42f)
        maxOvercharged -> Color(0xFFFFF3C4)
        else -> Color.White
    }
    val useBorderColor = when {
        !canUse -> Color.White.copy(alpha = 0.14f)
        maxOvercharged -> Color(0xFFFFD700)
        overcharged -> Color(0xFF00E5FF)
        else -> elementTint.copy(alpha = 0.78f)
    }

    @Composable
    fun DetailsAction(modifier: Modifier = Modifier) {
        TextButton(
            onClick = onDetails,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.textButtonColors(
                containerColor = Color(0xFF141D2A),
                contentColor = Color(0xFFD6E6F2)
            ),
            border = BorderStroke(1.dp, border.copy(alpha = 0.36f)),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
            modifier = modifier
                .heightIn(min = if (stackedFooter) 48.dp else 40.dp)
                .semantics { contentDescription = "Details for $skillName" }
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = "Details",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                maxLines = 1
            )
        }
    }

    @Composable
    fun UseAction(modifier: Modifier = Modifier) {
        Button(
            onClick = onUse,
            enabled = canUse,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(if (maxOvercharged) 1.5.dp else 1.1.dp, useBorderColor),
            colors = ButtonDefaults.buttonColors(
                containerColor = useContainer,
                contentColor = useContent,
                disabledContainerColor = useContainer,
                disabledContentColor = useContent
            ),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            modifier = modifier
                .heightIn(min = 42.dp)
                .widthIn(min = 88.dp)
                .maestroTag("combat-skill-$skillName")
        ) {
            Text(
                text = if (cooldownRemaining > 0) cooldownRemaining.toString() else "Use",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = CombatNameFont,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
    }

    if (stackedFooter) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DetailsAction()
            UseAction()
        }
    } else {
        Column(
            modifier = Modifier.width(IntrinsicSize.Max),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.End
        ) {
            UseAction(modifier = Modifier.fillMaxWidth())
            DetailsAction(modifier = Modifier.fillMaxWidth())
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.InlineAbilityDetailsBody(
    protectionHint: String?,
    skill: Skill,
    targetRequirement: TargetRequirement,
    cooldownRemaining: Int,
    momentum: Int = 0,
    infusedElement: String? = null,
    infusedStatus: String? = null,
    brittleEnemy: Boolean = false,
    cryoBypass: Boolean = false,
    accent: Color,
    border: Color,
    highContrastMode: Boolean,
    onBack: () -> Unit
) {
    val visuals = remember(skill, infusedElement) { abilityCardVisuals(skill, infusedElement) }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        val eyebrow = if (visuals.isSourceArt) {
            "${visuals.primaryLabel.uppercase(Locale.getDefault())} · SOURCE ART"
        } else {
            visuals.primaryLabel.uppercase(Locale.getDefault())
        }
        Text(
            text = eyebrow,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = CombatNameFont,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp
            ),
            color = visuals.tint
        )
        Text(
            text = skill.name,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = CombatNameFont,
                fontWeight = FontWeight.Bold
            ),
            color = Color.White
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(2.dp)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        visuals.tint.copy(alpha = 0.82f),
                        border.copy(alpha = 0.28f),
                        Color.Transparent
                    )
                )
            )
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f, fill = false),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (protectionHint != null) item { ControlProtectionText(protectionHint) }
        item {
            Text(
                text = CombatElements.skillDescription(skill, infusedElement).ifBlank { "No description available." },
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White
            )
        }
        val payment = SkillEconomy.resolve(skill, momentum)
        if (payment.powerTier > 0) {
            item {
                val bonusText = payment.bonusLabel
                val overchargeBorder = if (momentum >= 3) Color(0xFFFFD700) else Color(0xFF00E5FF)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = overchargeBorder.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, overchargeBorder.copy(alpha = 0.65f))
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "⚡ Overcharge Active (Level $momentum)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = overchargeBorder
                        )
                        Text(
                            text = bonusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White
                        )
                    }
                }
            }
        }
        val damageLabel = CombatElements.skillLabel(skill, infusedElement)
        if (damageLabel != null) {
            item {
                val details = listOfNotNull(
                    damageLabel,
                    infusedStatus?.let { "Weapon on hit · $it" },
                    CombatElements.brittleHint(skill, infusedElement, brittleEnemy, cryoBypass)
                )
                AbilityDetailSection("Damage", details, visuals.tint)
            }
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = Color.White.copy(alpha = if (highContrastMode) 0.10f else 0.06f),
                border = BorderStroke(1.dp, border.copy(alpha = 0.34f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AbilityDetailLine(
                        "Type",
                        if (isSourceArtSkill(skill)) "Source Art" else skill.type.toDisplayLabel()
                    )
                    AbilityDetailLine("Momentum", payment.preview)
                    AbilityDetailLine("Power", abilityPowerLabel(skill, momentum))
                    AbilityDetailLine("Target selection", abilityTargetLabel(targetRequirement))
                    AbilityDetailLine(
                        "Scaling",
                        skill.scaling?.toDisplayLabel() ?: "None"
                    )
                    AbilityDetailLine(
                        "Cooldown",
                        abilityCooldownLabel(skill.cooldown, cooldownRemaining, payment.powerTier)
                    )
                    skill.usesPerBattle?.let { uses ->
                        AbilityDetailLine("Battle limit", "$uses use${if (uses == 1) "" else "s"}")
                    }
                }
            }
        }
        if (!skill.statusApplications.isNullOrEmpty()) {
            item {
                AbilityDetailSection(
                    title = "Applies",
                    values = skill.statusApplications.orEmpty().map(CombatClarity::statusName),
                    tint = Color(0xFFB39DDB)
                )
            }
        }
        if (!skill.combatTags.isNullOrEmpty()) {
            item {
                AbilityDetailSection(
                    title = "Combat traits",
                    values = skill.combatTags.orEmpty().map { it.toDisplayLabel() },
                    tint = accent
                )
            }
        }
        if (!skill.conditions.isNullOrEmpty()) {
            item {
                AbilityDetailSection(
                    title = "Requirements",
                    values = skill.conditions.orEmpty().map { it.toDisplayLabel() },
                    tint = Color(0xFFFFC857)
                )
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        DialogTacticalButton(
            label = "Back to Abilities",
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            accent = accent,
            border = border,
            onClick = onBack
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AbilityDetailsDialog(
    skill: Skill,
    targetRequirement: TargetRequirement,
    cooldownRemaining: Int,
    momentum: Int = 0,
    infusedElement: String? = null,
    infusedStatus: String? = null,
    brittleEnemy: Boolean = false,
    cryoBypass: Boolean = false,
    accent: Color,
    border: Color,
    panel: Color,
    highContrastMode: Boolean,
    onDismiss: () -> Unit
) {
    val visuals = remember(skill, infusedElement) { abilityCardVisuals(skill, infusedElement) }
    CombatDialogFrame(
        onDismiss = onDismiss,
        accent = accent,
        border = border,
        panel = panel,
        highContrastMode = highContrastMode
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            val eyebrow = if (visuals.isSourceArt) {
                "${visuals.primaryLabel.uppercase(Locale.getDefault())} · SOURCE ART"
            } else {
                visuals.primaryLabel.uppercase(Locale.getDefault())
            }
            Text(
                text = eyebrow,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = CombatNameFont,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp
                ),
                color = visuals.tint
            )
            Text(
                text = skill.name,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = CombatNameFont,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            visuals.tint.copy(alpha = 0.82f),
                            border.copy(alpha = 0.28f),
                            Color.Transparent
                        )
                    )
                )
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .heightIn(max = 440.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = CombatElements.skillDescription(skill, infusedElement).ifBlank { "No description available." },
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White
                )
            }
            val payment = SkillEconomy.resolve(skill, momentum)
            if (payment.powerTier > 0) {
                item {
                    val bonusText = payment.bonusLabel
                    val overchargeBorder = if (momentum >= 3) Color(0xFFFFD700) else Color(0xFF00E5FF)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = overchargeBorder.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, overchargeBorder.copy(alpha = 0.65f))
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "⚡ Overcharge Active (Level $momentum)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = overchargeBorder
                            )
                            Text(
                                text = bonusText,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }
            val damageLabel = CombatElements.skillLabel(skill, infusedElement)
            if (damageLabel != null) {
                item {
                    val details = listOfNotNull(
                        damageLabel,
                        infusedStatus?.let { "Weapon on hit · $it" },
                        CombatElements.brittleHint(skill, infusedElement, brittleEnemy, cryoBypass)
                    )
                    AbilityDetailSection("Damage", details, visuals.tint)
                }
            }
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = if (highContrastMode) 0.10f else 0.06f),
                    border = BorderStroke(1.dp, border.copy(alpha = 0.34f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AbilityDetailLine(
                            "Type",
                            if (isSourceArtSkill(skill)) "Source Art" else skill.type.toDisplayLabel()
                        )
                        AbilityDetailLine("Momentum", payment.preview)
                        AbilityDetailLine("Power", abilityPowerLabel(skill, momentum))
                        AbilityDetailLine("Target selection", abilityTargetLabel(targetRequirement))
                        AbilityDetailLine(
                            "Effect strength",
                            "Results depend on your stats, bonuses, and the target's defenses."
                        )
                        AbilityDetailLine(
                            "Scaling",
                            skill.scaling?.toDisplayLabel() ?: "None"
                        )
                        AbilityDetailLine(
                            "Cooldown",
                            abilityCooldownLabel(skill.cooldown, cooldownRemaining, payment.powerTier)
                        )
                        skill.usesPerBattle?.let { uses ->
                            AbilityDetailLine("Battle limit", "$uses use${if (uses == 1) "" else "s"}")
                        }
                    }
                }
            }
            if (!skill.statusApplications.isNullOrEmpty()) {
                item {
                    AbilityDetailSection(
                        title = "Applies",
                        values = skill.statusApplications.orEmpty().map(CombatClarity::statusName),
                        tint = Color(0xFFB39DDB)
                    )
                }
            }
            if (!skill.combatTags.isNullOrEmpty()) {
                item {
                    AbilityDetailSection(
                        title = "Combat traits",
                        values = skill.combatTags.orEmpty().map { it.toDisplayLabel() },
                        tint = accent
                    )
                }
            }
            if (!skill.conditions.isNullOrEmpty()) {
                item {
                    AbilityDetailSection(
                        title = "Requirements",
                        values = skill.conditions.orEmpty().map { it.toDisplayLabel() },
                        tint = Color(0xFFFFC857)
                    )
                }
            }
            item {
                HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = CombatClarity.SKILL_GUIDANCE,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF9EB2C0)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            DialogTacticalButton(
                label = "Back to Abilities",
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                accent = accent,
                border = border,
                onClick = onDismiss
            )
        }
    }
}

@Composable
private fun AbilityDetailLine(label: String, value: String) {
    if (LocalDensity.current.fontScale >= 1.5f) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.62f))
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = Color.White
            )
        }
        return
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.62f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = Color.White,
            modifier = Modifier.padding(start = 16.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AbilityDetailSection(title: String, values: List<String>, tint: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = tint
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            values.forEach { label ->
                AbilitySpecChip(text = label, tint = tint)
            }
        }
    }
}

@Composable
private fun AbilitySpecChip(
    text: String,
    tint: Color,
    muted: Boolean = false,
    elementGlyph: String? = null
) {
    val effectiveTint = if (muted) tint.copy(alpha = 0.55f) else tint
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = effectiveTint.copy(alpha = if (muted) 0.08f else 0.14f),
        border = BorderStroke(1.dp, effectiveTint.copy(alpha = if (muted) 0.24f else 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (elementGlyph != null) {
                ElementGlyph(
                    element = elementGlyph,
                    tint = if (muted) effectiveTint.copy(alpha = 0.7f) else effectiveTint,
                    modifier = Modifier.size(11.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (muted) Color.White.copy(alpha = 0.56f) else effectiveTint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class AbilityCardVisuals(
    val primaryLabel: String,
    val tint: Color,
    val isHeal: Boolean,
    val isSourceArt: Boolean,
    val isAoE: Boolean,
    val breaksGuard: Boolean,
    val isNonHealSupport: Boolean,
    val elementKey: String? = null
)

private val RELIC_SOURCE_ART_IDS = setOf(
    "nova_blast_wave",
    "source_art_construct",
    "source_art_stasis",
    "source_art_tune_world"
)

private fun isSourceArtSkill(skill: Skill): Boolean =
    skill.type.equals("source_art", ignoreCase = true) || skill.id in RELIC_SOURCE_ART_IDS

private fun abilityCardVisuals(skill: Skill, weaponElement: String?): AbilityCardVisuals {
    val tags = skill.combatTags.orEmpty().map { it.trim().lowercase(Locale.getDefault()) }
    val isSourceArt = isSourceArtSkill(skill)
    val isHeal = isHealingSkill(skill)
    val isNonHealSupport = isPureSupportSkill(skill)
    val isAoE = "aoe" in tags || "burst" in tags || "multi" in tags
    val breaksGuard = "guard_break" in tags
    val elementTag = CombatElements.forSkill(skill, weaponElement)
        .takeIf { CombatElements.skillLabel(skill, weaponElement) != null }
    val (label, tint, elementKey) = when {
        elementTag != null -> Triple(weaknessLabel(elementTag), weaknessTintColor(elementTag), elementTag)
        isHeal -> Triple("Heal", Color(0xFF7FE8A8), null)
        "debuff" in tags && skill.basePower <= 0 -> Triple("Debuff", Color(0xFFFFAB91), null)
        isNonHealSupport -> Triple("Support", Color(0xFF64B5F6), null)
        isSourceArt -> Triple("Source", weaknessTintColor("source"), "source")
        else -> Triple("Physical", weaknessTintColor("physical"), CombatElements.PHYSICAL)
    }
    return AbilityCardVisuals(
        primaryLabel = label,
        tint = tint,
        isHeal = isHeal,
        isSourceArt = isSourceArt,
        isAoE = isAoE,
        breaksGuard = breaksGuard,
        isNonHealSupport = isNonHealSupport,
        elementKey = elementKey
    )
}

private fun inferTargetScopeFallback(skill: Skill, visuals: AbilityCardVisuals): String =
    when (skill.targeting?.trim()?.lowercase(Locale.getDefault())) {
        "all_enemies" -> "All enemies"
        "all_allies" -> "All allies"
        "self" -> "Self"
        "single_enemy" -> "One enemy"
        else -> when {
            visuals.isHeal && visuals.isAoE -> "All allies"
            visuals.isHeal || visuals.isNonHealSupport -> "Self"
            visuals.isAoE -> "All enemies"
            else -> "One enemy"
        }
    }

private fun String.toDisplayLabel(): String =
    trim()
        .replace('_', ' ')
        .split(' ')
        .filter { it.isNotBlank() }
        .joinToString(" ") { word ->
            word.replaceFirstChar { char ->
                if (char.isLowerCase()) char.titlecase(Locale.getDefault()) else char.toString()
            }
        }

@Composable
private fun AbilitySectionHeader(
    title: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = CombatNameFont,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                fontSize = 10.sp
            ),
            color = accent.copy(alpha = 0.88f),
            maxLines = 1,
            softWrap = false
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(accent.copy(alpha = 0.42f), Color.Transparent)
                    )
                )
        )
    }
}
