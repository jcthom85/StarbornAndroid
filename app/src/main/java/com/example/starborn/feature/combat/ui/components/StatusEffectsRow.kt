package com.example.starborn.feature.combat.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.domain.combat.ActiveBuff
import com.example.starborn.domain.combat.CombatClarity
import com.example.starborn.domain.combat.CombatClarity.ringStatusLabel
import com.example.starborn.domain.combat.StatusEffect
import com.example.starborn.domain.leveling.CrewBuildPrototype
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.cos

data class StatusChip(
    val icon: ImageVector,
    val tint: Color,
    val turns: Int,
    val value: Int? = null,
    val description: String = "",
    val percent: Boolean = false,
    val statusId: String? = null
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
                    FrequencyWaveformGlyph(
                        statusId = namedStatus.id,
                        color = frequencyColor,
                        modifier = Modifier
                            .padding(start = 2.dp)
                            .size(width = 12.dp, height = 10.dp)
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

/** Show complete icons in the roster and leave names, strength and duration to inspection. */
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
    val entries = remember(statuses, buffs, coveredStatusIds) {
        statusChipsFor(statuses.filterNot { it.id in coveredStatusIds }, buffs)
    }
    val iconSize = 22.dp
    val gap = 3.dp
    val counterWidth = maxOf(iconSize, (8 * (entries.size.toString().length + 1) * LocalDensity.current.fontScale).dp)
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .heightIn(min = 28.dp)
            .clickable(role = Role.Button, onClickLabel = "Inspect active effects", onClick = onInspect)
            .semantics(mergeDescendants = true) {
                contentDescription = allEntries.joinToString(". ") { it.description }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val availableWidth = maxWidth
        val visibleCount = (minOf(2, entries.size) downTo 1).firstOrNull { count ->
            val overflowWidth = if (count < entries.size) counterWidth + gap else 0.dp
            iconSize * count + gap * (count - 1) + overflowWidth <= availableWidth
        } ?: 0
        val hiddenCount = entries.size - visibleCount
        Row(horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
            if (entries.isEmpty()) {
                Icon(
                    Icons.Rounded.Info, contentDescription = null,
                    tint = Color(0xFFBCC7D6), modifier = Modifier.size(16.dp).testTag("crew-status-details")
                )
            }
            entries.take(visibleCount).forEach { effect ->
                Surface(
                    modifier = Modifier.size(iconSize).testTag("crew-status-icon"),
                    shape = RoundedCornerShape(6.dp),
                    color = effect.tint.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, effect.tint.copy(alpha = 0.78f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        val delta = effect.value
                        if (delta != null) {
                            Icon(
                                effect.icon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier
                                    .size(12.dp)
                                    .align(Alignment.CenterStart)
                                    .padding(start = 1.dp)
                            )
                            Icon(
                                imageVector = if (delta >= 0) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = effect.tint,
                                modifier = Modifier
                                    .size(11.dp)
                                    .align(if (delta >= 0) Alignment.TopEnd else Alignment.BottomEnd)
                            )
                        } else {
                            Icon(effect.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
            if (hiddenCount > 0) {
                Surface(
                    modifier = Modifier.widthIn(min = minOf(counterWidth, availableWidth)).testTag("crew-status-overflow"),
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFF1D2938),
                    border = BorderStroke(1.dp, Color(0xFF526376))
                ) {
                    Text(
                        "+$hiddenCount",
                        modifier = Modifier.padding(horizontal = 2.dp, vertical = 1.dp),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 12.sp, fontWeight = FontWeight.Bold),
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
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
                    statusId = statusEffect.id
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
                    description = com.example.starborn.domain.combat.CombatClarity.buffLabel(buff),
                    percent = stat in setOf("accuracy", "acc", "evasion", "eva", "crit", "crit_rate", "crit_chance", "status_resist", "resist")
                )
            )
        }
    }

private fun statusEffectSummary(statusId: String): String? =
    when (statusId.lowercase(Locale.getDefault())) {
        "burn", "meltdown" -> "Deals fire damage at the end of each turn"
        "short", "shock", "shocked" -> "Skips the next action"
        "static" -> "Deals electric damage and slows turn recovery"
        "freeze", "frozen" -> "Immobilizes target until thawed or struck"
        "wet", "water" -> "Increases vulnerability to Shock and Freeze"
        "acid", "erosion", "corrode", "corrosion" -> "Deals acid damage at the end of each turn"
        "poison" -> "Deals damage over time"
        "bleed", "bleeding" -> "Deals physical damage at the end of each turn"
        "stun", "stagger" -> "Skips the next turn"
        "blind", "dazzled" -> "Reduces attack accuracy"
        "confuse", "confused" -> "Reduces attack accuracy and outgoing damage"
        "shield", "guard", "defend", "sector9_carapace", "sector9_root_shelter",
        "spire_shelter", "foundry_titan_barrier", "ring_command_ward", "source_echo_shelter" -> "Reduces incoming damage"
        "braced" -> "Raises defense and prevents stagger"
        "invulnerable", "riot_shield" -> "Prevents incoming damage"
        "weak", "discord", "ring_capture_drag" -> "Reduces outgoing damage"
        "brittle" -> "Increases physical damage taken"
        "marked", "target_lock" -> "Next attack is a guaranteed critical hit"
        CrewBuildPrototype.OPENING_STATUS -> "The next damaging attack from another crew member gets bonus damage"
        "exposed", "radiators_exposed", "sector9_exposed", "spire_exposed",
        "ring_link_exposed", "source_exposed", "foundry_opening",
        "ring_gravity_tether", "ring_detention_mark", "source_review_mark",
        "foundry_magnetic_mark" -> "Increases damage taken from attacks"
        "ring_guard" -> "Returns some damage from single-target energy attacks"
        "ring_frequency_shock" -> "Weak to Burn, resists Shock"
        "ring_frequency_burn" -> "Weak to Shock, resists Burn"
        "regen", "heal", CrewBuildPrototype.AFTERCARE_STATUS, "aftercare" -> "Restores HP at the end of each turn"
        "jammed", "silence" -> "Prevents skill and tech ability usage"
        "overdrive", "ring_alignment" -> "Increases outgoing damage"
        "charged" -> "Telegraphing a powerful attack"
        else -> null
    }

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

fun iconForStatus(statusId: String): ImageVector {
    when (CombatConditionArt.forStatus(statusId)) {
        CombatConditionArt.BRITTLE -> return Icons.Rounded.BrokenImage
        CombatConditionArt.EXPOSED -> return Icons.Rounded.RemoveRedEye
        CombatConditionArt.MARKED -> return Icons.Rounded.GpsFixed
        CombatConditionArt.TETHERED -> return Icons.Rounded.Link
        CombatConditionArt.DISCORD -> return Icons.Rounded.TrendingDown
        CombatConditionArt.BLIND -> return Icons.Rounded.VisibilityOff
        CombatConditionArt.CONFUSED -> return Icons.Rounded.CallSplit
        CombatConditionArt.OVERDRIVE -> return Icons.Rounded.KeyboardDoubleArrowUp
        CombatConditionArt.EROSION -> return Icons.Rounded.Science
        CombatConditionArt.BLEED -> return Icons.Rounded.WaterDrop
        CombatConditionArt.REGEN, CombatConditionArt.AFTERCARE -> return Icons.Rounded.Add
        else -> Unit
    }
    return when (statusId.lowercase(Locale.getDefault())) {
        "burn", "meltdown" -> Icons.Rounded.Whatshot
        "short", "shock", "shocked", "static" -> Icons.Rounded.Bolt
        "freeze", "frozen" -> Icons.Rounded.AcUnit
        "wet", "water" -> Icons.Rounded.WaterDrop
        "acid", "poison", "erosion", "corrode", "corrosion" -> Icons.Rounded.Science
        "bleed", "bleeding" -> Icons.Rounded.WaterDrop
        "stun", "stagger" -> Icons.Rounded.Star
        "blind", "dazzled" -> Icons.Rounded.VisibilityOff
        "confuse", "confused" -> Icons.Rounded.CallSplit
        "shield", "guard", "defend" -> Icons.Rounded.Shield
        "braced" -> Icons.Rounded.VerticalAlignBottom
        "invulnerable", "riot_shield" -> Icons.Rounded.Lock
        "ring_guard" -> Icons.Rounded.Undo
        "ring_frequency_shock", "ring_frequency_burn" -> Icons.Rounded.GraphicEq
        "weak", "discord", "ring_capture_drag" -> Icons.Rounded.TrendingDown
        CrewBuildPrototype.OPENING_STATUS -> Icons.Rounded.KeyboardDoubleArrowRight
        "heal" -> Icons.Rounded.AutoAwesome
        "jammed" -> Icons.Rounded.Block
        "silence" -> Icons.Rounded.VolumeOff
        "overdrive", "ring_alignment" -> Icons.Rounded.KeyboardDoubleArrowUp
        "charged" -> Icons.Rounded.Warning
        else -> Icons.Rounded.Warning
    }
}

fun iconForStat(stat: String): ImageVector = when (stat.lowercase(Locale.ROOT)) {
    "strength", "str", "atk" -> Icons.Rounded.FlashOn
    "defense", "def", "vitality", "vit" -> Icons.Rounded.Shield
    "speed", "spd", "agility", "agi" -> Icons.Rounded.Speed
    "focus", "foc", "int", "psi" -> Icons.Rounded.Bolt
    "accuracy", "acc" -> Icons.Rounded.GpsFixed
    "evasion", "eva" -> Icons.Rounded.DirectionsRun
    "crit", "crit_rate", "crit_chance" -> Icons.Rounded.Star
    "resist", "status_resist", "stability" -> Icons.Rounded.Security
    "hp", "max_hp" -> Icons.Rounded.Favorite
    "luck", "lck" -> Icons.Rounded.AutoAwesome
    else -> Icons.Rounded.Tune
}

fun colorForStatus(statusId: String): Color {
    CombatConditionArt.forStatus(statusId)?.let { return it.accent }
    frequencyShiftColor(statusId)?.let { return it }
    return when (statusId.lowercase(Locale.getDefault())) {
        "burn", "meltdown" -> Color(0xFFFF5722)
        "shock", "static" -> Color(0xFFFFC107)
        "overdrive", "ring_alignment" -> Color(0xFFFFCE78)
        "charged" -> Color(0xFFFFB74D)
        "freeze", "frozen" -> Color(0xFF03A9F4)
        "acid", "poison", "erosion", "corrode", "corrosion" -> Color(0xFFC4DD69)
        "bleed", "bleeding" -> Color(0xFFEF6D89)
        "stun", "stagger" -> Color(0xFF9C27B0)
        "blind", "dazzled" -> Color(0xFF607D8B)
        "shield", "guard", "invulnerable" -> Color(0xFF4CAF50)
        "weak" -> Color(0xFF795548)
        CrewBuildPrototype.OPENING_STATUS -> CrewOpeningRose
        else -> Color(0xFF9E9E9E)
    }
}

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
    com.example.starborn.shared.combat.StabilityBrokenField(modifier, color)
}

private fun visibleEffectLabel(chip: StatusChip): String = chip.value?.let {
    "${if (it >= 0) "+" else ""}$it${if (chip.percent) "%" else ""} · ${chip.turns.coerceAtLeast(0)}t"
} ?: "${chip.turns.coerceAtLeast(0)}t"

@Composable
internal fun StatusDetailsDialog(name: String, entries: List<StatusChip>, onDismiss: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text("$name · Active effects") },
        text = {
            Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                entries.forEach { effect ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                        StatusDetailIcon(effect, tint = effect.tint)
                        Text(effect.description, modifier = Modifier.weight(1f))
                    }
                }
            }
        }, confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } })
}

@Composable
internal fun StatusDetailIcon(effect: StatusChip, tint: Color, sizeDp: androidx.compose.ui.unit.Dp = 20.dp) {
    val freqId = effect.statusId?.takeIf { frequencyShiftColor(it) != null }
    if (freqId != null) {
        FrequencyWaveformGlyph(freqId, tint, Modifier.size(sizeDp))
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

private fun frequencyShiftColor(statusId: String): Color? = when (statusId.lowercase(Locale.ROOT)) {
    "ring_frequency_shock" -> Color(0xFFFFB766)
    "ring_frequency_burn" -> Color(0xFF82C4FF)
    else -> null
}

@Composable
internal fun FrequencyWaveformGlyph(statusId: String, color: Color, modifier: Modifier = Modifier) {
    val isAmber = statusId.equals("ring_frequency_shock", ignoreCase = true)
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val midY = h * .5f
        val amp = h * .34f
        val path = Path().apply {
            if (isAmber) {
                // Sharp angular high-frequency waveform for Amber (Weak to Burn / Resist Shock).
                moveTo(w * .05f, midY)
                lineTo(w * .24f, midY - amp)
                lineTo(w * .43f, midY + amp)
                lineTo(w * .62f, midY - amp)
                lineTo(w * .81f, midY + amp)
                lineTo(w * .95f, midY)
            } else {
                // Smooth rounded sine-like waveform for Blue (Weak to Shock / Resist Burn).
                moveTo(w * .05f, midY)
                cubicTo(w * .22f, midY - amp * 1.45f, w * .38f, midY - amp * 1.45f, w * .50f, midY)
                cubicTo(w * .62f, midY + amp * 1.45f, w * .78f, midY + amp * 1.45f, w * .95f, midY)
            }
        }
        drawPath(
            path,
            color,
            style = Stroke(width = (size.minDimension * .18f).coerceAtLeast(1.5f), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
