package com.example.starborn.feature.combat.ui.components

import com.example.starborn.feature.combat.presentation.IncomingThreatUi
import com.example.starborn.feature.combat.presentation.EncounterPhaseUi
import com.example.starborn.feature.combat.presentation.EnemyChargeUi
import com.example.starborn.ui.combat.EnemyChargeReadout
import com.example.starborn.ui.combat.PhaseStatusCard
import com.example.starborn.ui.dialogs.IncomingThreatStrip

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.R
import com.example.starborn.data.local.Theme
import com.example.starborn.domain.combat.AffinityTier
import com.example.starborn.domain.combat.CombatantState
import com.example.starborn.shared.combat.ElementGlyph
import com.example.starborn.shared.combat.combatAffinityColor
import com.example.starborn.shared.combat.combatElementColor
import com.example.starborn.domain.model.Enemy
import com.example.starborn.feature.combat.presentation.KnownAffinityUi
import com.example.starborn.feature.combat.ui.CombatNameFont
import com.example.starborn.feature.combat.ui.titleCaseName
import com.example.starborn.ui.background.rememberAssetPainter
import com.example.starborn.feature.enemy.EnemyPresentationTier
import com.example.starborn.feature.enemy.enemyPresentationTier
import com.example.starborn.ui.combat.BossGold
import com.example.starborn.ui.combat.EliteAmber
import com.example.starborn.ui.combat.EnemyTierBadge
import com.example.starborn.ui.theme.themeColor
import java.util.Locale

@Composable
fun EnemyOverview(
    enemy: Enemy,
    state: CombatantState,
    affinities: List<KnownAffinityUi>,
    inspecting: Boolean,
    canInspect: Boolean,
    onInspect: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF0A0F18).copy(alpha = 0.94f),
        border = BorderStroke(1.dp, Color(0xFF5CCBE8).copy(alpha = 0.45f))
    ) {
        Column(
            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(enemy.name, style = MaterialTheme.typography.titleSmall, color = Color.White)
                if (inspecting) Text("Paused", style = MaterialTheme.typography.labelMedium, color = Color(0xFF7BE4FF))
            }
            Text(
                "HP ${state.hp}/${state.combatant.stats.maxHp}  •  Stability ${if (state.breakTurns > 0) 0 else state.stability}/${state.combatant.stats.stability}",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.85f)
            )
            Text(
                if (affinities.isEmpty()) "No affinities discovered" else
                    affinities.joinToString(" · ") { it.label },
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.85f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onInspect, enabled = canInspect, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Inspect")
                }
                if (inspecting) {
                    TextButton(onClick = onClose, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Close overview")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EnemyInspectionSheet(
    enemy: Enemy,
    state: CombatantState,
    affinities: List<KnownAffinityUi>,
    onClose: () -> Unit,
    theme: Theme? = null,
    highContrastMode: Boolean = false,
    enemyIndex: Int = 0,
    enemyCount: Int = 1,
    onPreviousEnemy: (() -> Unit)? = null,
    onNextEnemy: (() -> Unit)? = null,
    openingSummary: String? = null,
    incomingThreats: List<IncomingThreatUi> = emptyList(),
    onInspectThreat: ((String) -> Unit)? = null,
    phase: EncounterPhaseUi? = null,
    charges: List<EnemyChargeUi> = emptyList(),
    displayName: String = enemy.name,
    modifier: Modifier = Modifier
) {
    val accent = themeColor(theme?.accent, Color(0xFF7BE4FF))
    val border = themeColor(theme?.border, Color(0xFF5CCBE8))
    val panel = themeColor(theme?.bg, Color(0xFF061018))
    val maxHp = state.combatant.stats.maxHp.coerceAtLeast(1)
    val maxStability = state.combatant.stats.stability.coerceAtLeast(1)
    val isBroken = state.breakTurns > 0
    val effects = statusChipsFor(state.statusEffects, state.buffs)
    val tier = if (enemy.authored?.linkedTo == null) enemyPresentationTier(enemy.tier) else EnemyPresentationTier.STANDARD
    val (tierLabel, tierColor) = when (tier) {
        EnemyPresentationTier.BOSS -> "Boss" to BossGold
        EnemyPresentationTier.ELITE -> "Elite" to EliteAmber
        EnemyPresentationTier.STANDARD -> "" to accent
    }
    val spritePath = enemy.portrait?.takeIf { it.isNotBlank() }
        ?: enemy.sprite.firstOrNull()?.takeIf { it.isNotBlank() }
        ?: "images/enemies/${enemy.id}_combat.png"
    val enemyPainter = rememberAssetPainter(spritePath, painterResource(R.drawable.main_menu_background))
    val cardInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to Color.Transparent,
                    0.45f to Color(0xFF02070E).copy(alpha = if (highContrastMode) 0.42f else 0.16f),
                    1.0f to Color(0xFF02070E).copy(alpha = if (highContrastMode) 0.84f else 0.64f)
                )
            )
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = cardInteraction,
                        indication = null,
                        onClick = {}
                    ),
                shape = RoundedCornerShape(16.dp),
                color = panel.copy(alpha = if (highContrastMode) 0.98f else 0.92f),
                border = BorderStroke(1.25.dp, border.copy(alpha = if (highContrastMode) 0.85f else 0.60f)),
                shadowElevation = 12.dp,
                tonalElevation = 6.dp
            ) {
                Column(Modifier.heightIn(max = 440.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(start = 14.dp, top = 16.dp, end = 14.dp, bottom = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IncomingThreatStrip(incomingThreats, onInspectThreat)
                        phase?.let { PhaseStatusCard(it, Modifier.fillMaxWidth()) }
                        if (charges.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                charges.forEach { EnemyChargeReadout(it) }
                            }
                        }
                        // Header: unit thumbnail, classification eyebrow + name, and target cycling.
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                modifier = Modifier.size(46.dp),
                                shape = RoundedCornerShape(11.dp),
                                color = Color(0xFF141C28),
                                border = BorderStroke(1.dp, tierColor.copy(alpha = 0.55f))
                            ) {
                                Image(
                                    painter = enemyPainter,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(4.dp),
                                    contentScale = ContentScale.Fit
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (tierLabel.isNotEmpty() || enemyCount > 1) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        EnemyTierBadge(tier, announceTier = false)
                                        val count = if (enemyCount > 1) "${enemyIndex + 1}/$enemyCount" else ""
                                        Text(
                                            text = listOf(tierLabel, count).filter { it.isNotEmpty() }.joinToString(" · "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tierColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Text(
                                    text = titleCaseName(displayName),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = CombatNameFont,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (enemyCount > 1 && onPreviousEnemy != null && onNextEnemy != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        color = Color(0xFF1E2534),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, border.copy(alpha = 0.45f))
                                    ) {
                                        IconButton(
                                            onClick = onPreviousEnemy,
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ChevronLeft,
                                                contentDescription = "Previous enemy",
                                                tint = accent
                                            )
                                        }
                                    }
                                    Surface(
                                        color = Color(0xFF1E2534),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, border.copy(alpha = 0.45f))
                                    ) {
                                        IconButton(
                                            onClick = onNextEnemy,
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ChevronRight,
                                                contentDescription = "Next enemy",
                                                tint = accent
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            accent.copy(alpha = 0.78f),
                                            border.copy(alpha = 0.28f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )

                        // 2-Column Vitals Telemetry Strip
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = Color(0xFF121A26).copy(alpha = 0.85f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, border.copy(alpha = 0.28f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "HP ${state.hp}/${maxHp}",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = CombatNameFont,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.White
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        StatBar(
                                            current = state.hp,
                                            max = maxHp,
                                            color = Color(0xFFFF5252),
                                            background = Color.Black.copy(alpha = 0.55f),
                                            height = 7.dp,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Stability ${if (isBroken) 0 else state.stability}/$maxStability",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = CombatNameFont,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.White
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        StatBar(
                                            current = if (isBroken) 0 else state.stability,
                                            max = maxStability,
                                            color = if (isBroken) Color(0xFFE57373) else Color(0xFF7E57C2),
                                            background = Color.Black.copy(alpha = 0.55f),
                                            height = 7.dp,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                                if (isBroken) {
                                    Text(
                                        text = "Broken · +25% direct damage until recovery",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color(0xFFFFAB91)
                                    )
                                }
                            }
                        }

                        // Weaknesses & Active Effects Card
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = Color.White.copy(alpha = if (highContrastMode) 0.08f else 0.05f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, border.copy(alpha = 0.25f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Elemental Affinities",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = CombatNameFont,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.5.sp
                                    ),
                                    color = accent.copy(alpha = 0.92f)
                                )
                                if (affinities.isEmpty()) {
                                    Text(
                                        text = "Use elemental attacks or Scan to discover affinities",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFB8C9D4)
                                    )
                                } else {
                                    val groups = listOf(
                                        Triple("Weaknesses (2×)", AffinityTier.WEAKNESS, affinities.filter { it.tier == AffinityTier.WEAKNESS }),
                                        Triple("Vantage (1.5×)", AffinityTier.VANTAGE, affinities.filter { it.tier == AffinityTier.VANTAGE }),
                                        Triple("Resists (0.5×)", AffinityTier.RESIST, affinities.filter { it.tier == AffinityTier.RESIST }),
                                        Triple("Immunities (0×)", AffinityTier.IMMUNE, affinities.filter { it.tier == AffinityTier.IMMUNE }),
                                        Triple("Neutral", AffinityTier.NEUTRAL, affinities.filter { it.tier == AffinityTier.NEUTRAL })
                                    ).filter { it.third.isNotEmpty() }
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        groups.forEach { (heading, tier, items) ->
                                            val tierColor = combatAffinityColor(tier)
                                            Text(
                                                text = heading,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = tierColor
                                            )
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                items.forEach { affinity ->
                                                    val elemColor = weaknessTintColor(affinity.element)
                                                    val pillTint = when (tier) {
                                                        AffinityTier.WEAKNESS, AffinityTier.VANTAGE -> elemColor
                                                        AffinityTier.RESIST -> Color(0xFFCFD8DC)
                                                        AffinityTier.IMMUNE -> Color(0xFFFFCDD2)
                                                        AffinityTier.NEUTRAL -> Color(0xFFD6E0E7)
                                                    }
                                                    val borderTint = when (tier) {
                                                        AffinityTier.WEAKNESS -> elemColor.copy(alpha = 0.65f)
                                                        AffinityTier.VANTAGE -> tierColor.copy(alpha = 0.60f)
                                                        AffinityTier.RESIST -> tierColor.copy(alpha = 0.42f)
                                                        AffinityTier.IMMUNE -> tierColor.copy(alpha = 0.55f)
                                                        AffinityTier.NEUTRAL -> tierColor.copy(alpha = 0.35f)
                                                    }
                                                    val bgTint = when (tier) {
                                                        AffinityTier.WEAKNESS, AffinityTier.VANTAGE -> elemColor.copy(alpha = 0.16f)
                                                        else -> tierColor.copy(alpha = 0.13f)
                                                    }
                                                    Surface(
                                                        color = bgTint,
                                                        shape = RoundedCornerShape(8.dp),
                                                        border = BorderStroke(1.dp, borderTint)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                        ) {
                                                            ElementGlyph(
                                                                element = affinity.element,
                                                                tint = if (tier == AffinityTier.RESIST) elemColor.copy(alpha = 0.72f) else elemColor,
                                                                modifier = Modifier.size(12.dp)
                                                            )
                                                            Text(
                                                                text = affinity.label,
                                                                style = MaterialTheme.typography.labelMedium.copy(
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = pillTint
                                                                )
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

                                if (!openingSummary.isNullOrBlank()) {
                                    Surface(
                                        color = CrewOpeningRose.copy(alpha = .14f),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, CrewOpeningRose.copy(alpha = .48f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = openingSummary,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = CrewOpeningRose,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                        )
                                    }
                                }

                                if (effects.isEmpty()) {
                                    Text(
                                        text = "Active effects: None",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFB8C9D4)
                                    )
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "Active Effects",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = CombatNameFont,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.5.sp
                                            ),
                                            color = accent.copy(alpha = 0.92f)
                                        )
                                        effects.forEach { chip ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    color = chip.tint.copy(alpha = 0.85f),
                                                    contentColor = Color.White,
                                                    shape = CircleShape,
                                                    modifier = Modifier.size(22.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        StatusDetailIcon(chip, tint = Color.White, sizeDp = 15.dp)
                                                    }
                                                }
                                                Text(
                                                    text = chip.description,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = Color.White.copy(alpha = 0.92f),
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        enemy.flavor.takeIf { it.isNotBlank() }?.let { notes ->
                            Text(
                                text = notes,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontStyle = FontStyle.Italic,
                                    lineHeight = 16.sp
                                ),
                                color = Color(0xFFB8C9D4),
                                modifier = Modifier.padding(horizontal = 2.dp)
                            )
                        }
                    }
                    // Keep dismissal in reach even when status effects fill the sheet.
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (enemyCount > 1) "Tap another enemy on field to switch" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.55f),
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            color = Color(0xFF1E2534),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, border.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable(onClick = onClose)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Close",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = CombatNameFont,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                )
                            }
                        }
                    }
                }
            }
            CommandPaletteMarkers(
                color = accent,
                modifier = Modifier.matchParentSize()
            )
        }
    }
}

internal fun weaknessTintColor(element: String): Color =
    combatElementColor(element)

