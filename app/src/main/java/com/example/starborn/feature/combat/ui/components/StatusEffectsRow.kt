package com.example.starborn.feature.combat.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.starborn.domain.combat.ActiveBuff
import com.example.starborn.domain.combat.CombatClarity
import com.example.starborn.domain.combat.CombatClarity.ringStatusLabel
import com.example.starborn.domain.combat.StatusEffect
import com.example.starborn.feature.combat.ui.CombatNameFont
import com.example.starborn.feature.combat.ui.titleCaseName
import java.util.Locale
import kotlin.math.abs

data class StatusChip(
    val icon: ImageVector,
    val tint: Color,
    val turns: Int,
    val value: Int? = null,
    val description: String = "",
    val percent: Boolean = false,
    val statusId: String? = null,
    val title: String = description,
    val detail: String? = null
)

@Composable
fun EnemyStatusRail(
    statuses: List<StatusEffect>,
    buffs: List<ActiveBuff>,
    modifier: Modifier = Modifier,
    maxVisible: Int = 3,
    coveredStatusIds: Set<String> = emptySet()
) {
    val namedStatus = statuses.firstOrNull { ringStatusLabel(it.id) != null }
        ?: statuses.firstOrNull { namedEnemyStatus(it.id) != null }
    val namedLabel = namedStatus?.let { namedEnemyStatus(it.id) }
    val entries = statusChipsFor(statuses.filterNot { it == namedStatus || it.id in coveredStatusIds }, buffs)
    if (entries.isEmpty() && namedLabel == null) return
    val visible = entries.take(maxVisible.coerceAtLeast(1))
    val overflow = entries.size - visible.size
    Surface(
        color = Color(0xFF070A10).copy(alpha = 0.74f),
        contentColor = Color.White,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
        modifier = modifier
            .semantics { contentDescription = (listOfNotNull(namedLabel) + entries.map { it.description }).joinToString("; ") }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            namedLabel?.let {
                val frequencyColor = namedStatus?.id?.let(::frequencyShiftColor)
                if (frequencyColor != null && namedStatus != null) {
                    FrequencyBadge(
                        statusId = namedStatus.id,
                        modifier = Modifier
                            .padding(start = 2.dp)
                            .size(14.dp)
                            .testTag("frequency-wave-${namedStatus.id}")
                    )
                }
                Text(
                    it,
                    Modifier.padding(horizontal = if (frequencyColor != null) 2.dp else 4.dp),
                    color = frequencyColor ?: Color(0xFFFFC46B),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp
                    ),
                    maxLines = 1
                )
            }
            visible.forEach { chip ->
                EnemyStatusPip(chip)
            }
            if (overflow > 0) {
                Surface(
                    color = Color.White.copy(alpha = 0.14f),
                    contentColor = Color.White,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)),
                    modifier = Modifier.height(22.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "+$overflow",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                lineHeight = 12.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

private fun namedEnemyStatus(id: String): String? = when (id) {
    "radiators_exposed" -> "Vents exposed"
    "sector9_root_shelter" -> "Root Shelter"
    else -> ringStatusLabel(id)
}

@Composable
fun EnemyStatusPip(chip: StatusChip) {
    Box(modifier = Modifier.size(width = 32.dp, height = 24.dp).semantics { contentDescription = chip.description }) {
        Surface(
            color = chip.tint.copy(alpha = 0.88f),
            contentColor = Color.White,
            shape = CircleShape,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
            modifier = Modifier.size(width = 29.dp, height = 24.dp).align(Alignment.CenterStart)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = chip.icon,
                    contentDescription = null,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
        Surface(
            color = Color(0xFF05070B).copy(alpha = 0.96f),
            contentColor = Color.White,
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.32f)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 3.dp, y = 3.dp)
                .defaultMinSize(minWidth = 15.dp, minHeight = 15.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = visibleEffectLabel(chip),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 3.dp)
                )
            }
        }
    }
}

/** Show effect glyphs at roster scale, with the complete list available on tap. */
@Composable
internal fun CrewStatusIndicators(
    statuses: List<StatusEffect>,
    buffs: List<ActiveBuff>,
    onInspect: () -> Unit,
    modifier: Modifier = Modifier,
    coveredStatusIds: Set<String> = emptySet()
) {
    val allEntries = remember(statuses, buffs) { statusChipsFor(statuses, buffs) }
    if (allEntries.isEmpty()) return
    val entries = remember(allEntries, coveredStatusIds) {
        allEntries.filterNot { it.statusId?.let(coveredStatusIds::contains) == true }
    }
    val iconSize = 22.dp
    val gap = 3.dp
    val fontScale = LocalDensity.current.fontScale
    val counterWidth = maxOf(iconSize, (8 * (allEntries.size.toString().length + 1) * fontScale).dp)
    BoxWithConstraints(
        modifier.fillMaxWidth().heightIn(min = 28.dp)
            .clickable(role = Role.Button, onClickLabel = "Inspect active effects", onClick = onInspect)
            .semantics(mergeDescendants = true) {
                contentDescription = allEntries.joinToString(". ") { it.description }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val availableWidth = maxWidth
        val visibleCount = (minOf(2, entries.size) downTo 1).firstOrNull { count ->
            val overflowWidth = if (count < allEntries.size) counterWidth + gap else 0.dp
            iconSize * count + gap * (count - 1) + overflowWidth <= availableWidth
        } ?: 0
        Row(horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
            if (entries.isEmpty()) {
                val effect = allEntries.minBy { it.turns }
                val count = allEntries.size - 1
                val overflowWidth = if (count > 0) counterWidth + gap else 0.dp
                if (availableWidth >= iconSize + overflowWidth) {
                    CrewEffectPill(
                        modifier = Modifier.width(iconSize).testTag("crew-status-details"),
                        accent = effect.tint,
                        horizontalPadding = 0.dp
                    ) {
                        StatusDetailIcon(effect, effect.tint, 14.dp)
                    }
                    if (count > 0) CrewEffectOverflow(count, counterWidth)
                } else {
                    CrewEffectOverflow(allEntries.size, minOf(counterWidth, availableWidth))
                }
            } else {
                entries.take(visibleCount).forEach { effect ->
                    CrewEffectPill(
                        modifier = Modifier.width(iconSize).testTag("crew-status-icon"),
                        accent = effect.tint,
                        horizontalPadding = 0.dp
                    ) {
                        StatusDetailIcon(effect, effect.tint, 14.dp)
                    }
                }
                val hiddenCount = allEntries.size - visibleCount
                if (hiddenCount > 0) CrewEffectOverflow(hiddenCount, minOf(counterWidth, availableWidth))
            }
        }
    }
}

@Composable
private fun CrewEffectOverflow(count: Int, width: Dp) {
    CrewEffectPill(
        modifier = Modifier.widthIn(min = width).testTag("crew-status-overflow"),
        accent = CombatMuted,
        horizontalPadding = 2.dp
    ) {
        CrewEffectPillText("+$count", CombatMuted)
    }
}

@Composable
private fun CrewEffectPill(
    modifier: Modifier,
    accent: Color,
    horizontalPadding: Dp = 4.dp,
    content: @Composable RowScope.() -> Unit
) {
    Surface(
        modifier = modifier.heightIn(min = 21.dp),
        shape = RoundedCornerShape(6.dp),
        color = CombatMidnight,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.52f))
    ) {
        Row(
            Modifier.padding(horizontal = horizontalPadding, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
private fun CrewEffectPillText(text: String, color: Color) {
    Text(
        text, color = color, maxLines = 1,
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 10.sp, lineHeight = 11.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"
        )
    )
}

fun statusChipsFor(statuses: List<StatusEffect>, buffs: List<ActiveBuff>): List<StatusChip> =
    buildList {
        statuses.forEach { statusEffect ->
            val summary = statusEffectSummary(statusEffect.id)
            val name = namedEnemyStatus(statusEffect.id) ?: CombatClarity.statusName(statusEffect.id)
            val baseLabel = "$name: ${CombatClarity.turns(statusEffect.remainingTurns)} left"
            add(
                StatusChip(
                    icon = iconForStatus(statusEffect.id),
                    tint = colorForStatus(statusEffect.id),
                    turns = statusEffect.remainingTurns,
                    description = if (summary != null) "$baseLabel — $summary" else baseLabel,
                    statusId = statusEffect.id,
                    title = name,
                    detail = summary
                )
            )
        }
        buffs.forEach { buff ->
            val isPositive = buff.effect.value >= 0
            val stat = buff.effect.stat.lowercase(Locale.getDefault())
            add(
                StatusChip(
                    icon = iconForStat(stat),
                    tint = if (isPositive) Color(0xFF4CAF50) else Color(0xFFFF5252),
                    turns = buff.remainingTurns,
                    value = buff.effect.value,
                    description = CombatClarity.buffLabel(buff),
                    title = CombatClarity.buffAmount(buff),
                    percent = stat in setOf("accuracy", "acc", "evasion", "eva", "crit", "crit_rate", "crit_chance", "status_resist", "resist")
                )
            )
        }
    }

private fun statusEffectSummary(statusId: String): String? =
    com.example.starborn.shared.combat.combatStatusSummary(statusId)

fun statusChipLabel(chip: StatusChip): String {
    val value = chip.value
    return if (value != null) {
        val magnitude = abs(value)
        val sign = when {
            value > 0 -> "+"
            value < 0 -> "-"
            else -> ""
        }
        if (magnitude > 9) "${sign}9+" else "$sign$magnitude"
    } else {
        val turns = chip.turns.coerceAtLeast(0)
        if (turns > 9) "9+" else turns.toString()
    }
}

fun iconForStatus(statusId: String): ImageVector =
    com.example.starborn.shared.combat.combatStatusIcon(statusId)

fun iconForStat(stat: String): ImageVector =
    com.example.starborn.shared.combat.combatStatIcon(stat)

fun colorForStatus(statusId: String): Color =
    com.example.starborn.shared.combat.combatStatusColor(statusId)

@Composable
fun ShieldFieldOverlay(
    modifier: Modifier = Modifier,
    color: Color = Color(0xFF42A5F5)
) {
    val transition = rememberInfiniteTransition(label = "shield_field")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1150, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shield_pulse"
    )
    val sweep by transition.animateFloat(
        initialValue = -1.25f,
        targetValue = -1.25f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 2600
                -1.25f at 0
                -1.25f at 340
                2.25f at 1880
                2.25f at 2600
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "shield_sweep"
    )
    Canvas(modifier = modifier) {
        if (size.minDimension <= 0f) return@Canvas
        val maskBlend = BlendMode.SrcAtop
        val intensity = 0.65f + 0.35f * pulse
        val center = Offset(size.width * 0.5f, size.height * 0.35f)
        val radius = size.maxDimension * 0.9f
        val base = Brush.radialGradient(
            colors = listOf(
                color.copy(alpha = 0.20f * intensity),
                color.copy(alpha = 0.10f * intensity),
                Color.Transparent
            ),
            center = center,
            radius = radius
        )
        drawRect(brush = base, blendMode = maskBlend)

        val bandWidth = size.minDimension * 0.55f
        val x = size.width * sweep
        val shimmer = Brush.linearGradient(
            colors = listOf(
                Color.Transparent,
                Color.White.copy(alpha = 0.08f + 0.10f * pulse),
                Color.Transparent
            ),
            start = Offset(x - bandWidth, 0f),
            end = Offset(x + bandWidth, size.height)
        )
        drawRect(brush = shimmer, blendMode = maskBlend)
    }
}

@Composable
fun BrokenFieldOverlay(modifier: Modifier = Modifier, color: Color = Color(0xFFB388FF)) {
    // The painted conditions and the Break badge already identify the target.
    // Keep the dazed stars and light without scoring the entire figure in white.
    com.example.starborn.shared.combat.StabilityBrokenField(
        modifier, color, flashesDisabled = LocalCombatFlashesDisabled.current, showFracture = false
    )
}

private fun visibleEffectLabel(chip: StatusChip): String = chip.value?.let {
    "${if (it >= 0) "+" else ""}$it${if (chip.percent) "%" else ""} · ${chip.turns.coerceAtLeast(0)}t"
} ?: "${chip.turns.coerceAtLeast(0)}t"

@Composable
internal fun StatusDetailsDialog(
    name: String,
    entries: List<StatusChip>,
    portraitPath: String? = null,
    accent: Color = CombatSky,
    highContrastMode: Boolean = false,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp).widthIn(max = 440.dp)
                .fillMaxWidth().testTag("combat-status-details"),
            shape = RoundedCornerShape(20.dp),
            color = CombatMidnight,
            border = BorderStroke(1.dp, accent.copy(alpha = if (highContrastMode) 0.8f else 0.46f)),
            shadowElevation = 16.dp
        ) {
            Column(Modifier.background(Brush.verticalGradient(CombatIndigo))) {
                Box(
                    Modifier.fillMaxWidth().height(2.dp)
                        .background(Brush.horizontalGradient(listOf(Color.Transparent, accent, Color.Transparent)))
                )
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        portraitPath?.let { CombatBust(it, accent, Modifier.size(42.dp)) }
                        Column {
                            Text(
                                "Active effects",
                                modifier = Modifier.semantics { heading() },
                                color = CombatCream,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = CombatNameFont, fontWeight = FontWeight.Bold
                                )
                            )
                            Text(titleCaseName(name), color = CombatMuted, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Column(
                        Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = 340.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (entries.isEmpty()) {
                            Text("No active effects.", color = CombatMuted, style = MaterialTheme.typography.bodyMedium)
                        }
                        entries.forEach { effect ->
                            Surface(
                                color = Color.White.copy(alpha = 0.04f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, effect.tint.copy(alpha = 0.32f))
                            ) {
                                Row(
                                    Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    StatusDetailIcon(effect, effect.tint)
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            effect.title, color = Color.White,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                        effect.detail?.let {
                                            Text(it, color = CombatMuted, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    val turns = effect.turns.coerceAtLeast(0)
                                    Text(
                                        "$turns ${if (turns == 1) "turn" else "turns"}",
                                        modifier = Modifier.semantics { contentDescription = CombatClarity.turns(turns) + " left" },
                                        color = effect.tint,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = CombatNameFont, fontFeatureSettings = "tnum"
                                        )
                                    )
                                }
                            }
                        }
                    }
                    CombatOutcomeButton(
                        "Close", gradient = listOf(accent.copy(alpha = 0.22f), accent.copy(alpha = 0.10f)),
                        textColor = CombatCream, borderColor = accent.copy(alpha = 0.44f),
                        onClick = onDismiss, modifier = Modifier.testTag("combat-status-close")
                    )
                }
            }
        }
    }
}

@Composable
internal fun StatusDetailIcon(effect: StatusChip, tint: Color, sizeDp: Dp = 20.dp) {
    val freqId = effect.statusId?.takeIf { frequencyShiftColor(it) != null }
    if (freqId != null) {
        FrequencyBadge(freqId, Modifier.size(sizeDp))
        return
    }
    val delta = effect.value
    Box(Modifier.size(sizeDp), contentAlignment = Alignment.Center) {
        if (delta != null) {
            Icon(
                effect.icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(sizeDp * 0.72f).align(Alignment.CenterStart)
            )
            Icon(
                imageVector = if (delta >= 0) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = tint,
                modifier = Modifier
                    .size(sizeDp * 0.56f)
                    .align(if (delta >= 0) Alignment.TopEnd else Alignment.BottomEnd)
            )
        } else {
            Icon(effect.icon, contentDescription = null, tint = tint, modifier = Modifier.size(sizeDp))
        }
    }
}

private fun frequencyShiftColor(statusId: String): Color? =
    com.example.starborn.shared.combat.frequencyShiftColor(statusId)

// The ID names the resistance. The badge shows what the player should attack with.
internal fun frequencyBadgePath(statusId: String) = when (statusId.lowercase(Locale.ROOT)) {
    "ring_frequency_shock" -> "images/combat/trails/weak_burn.png"
    "ring_frequency_burn" -> "images/combat/trails/weak_shock.png"
    else -> null
}

@Composable
internal fun FrequencyBadge(statusId: String, modifier: Modifier = Modifier) {
    val path = frequencyBadgePath(statusId) ?: return
    val art = AndroidConditionTextureLoader(path) ?: return
    Image(painter = art, contentDescription = null, modifier = modifier)
}
