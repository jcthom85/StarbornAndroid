package com.example.starborn.desktop.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.desktop.DesktopAppServices
import com.example.starborn.domain.combat.ActiveBuff
import com.example.starborn.domain.combat.CombatClarity
import com.example.starborn.domain.combat.StatusEffect
import com.example.starborn.shared.combat.FrequencyWaveformGlyph
import com.example.starborn.shared.combat.combatStatusColor
import com.example.starborn.shared.combat.combatStatusIcon
import com.example.starborn.shared.combat.combatStatusIsDebuff
import com.example.starborn.shared.combat.combatStatusSummary
import com.example.starborn.shared.combat.frequencyShiftColor

internal data class StatusEffectInfo(
    val title: String,
    val summary: String,
    val isDebuff: Boolean,
    val accent: Color,
    val icon: ImageVector
)

internal fun describeStatus(id: String, services: DesktopAppServices): StatusEffectInfo {
    val definition = services.statusRegistry.definition(id)
    val baseName = CombatClarity.ringStatusLabel(id)
        ?: definition?.displayName?.takeIf { it.isNotBlank() }
        ?: definition?.name?.takeIf { it.isNotBlank() }
        ?: CombatClarity.statusName(id)

    val canonicalSummary = combatStatusSummary(id)
    val summaryText = canonicalSummary ?: buildString {
        definition?.skipReason?.let { append("Action skipped: $it. ") }
        definition?.incomingMultiplier?.let {
            if (it > 1.0) append("+${((it - 1.0) * 100).toInt()}% incoming damage. ")
            else if (it < 1.0) append("-${((1.0 - it) * 100).toInt()}% incoming damage. ")
        }
        definition?.outgoingMultiplier?.let {
            if (it > 1.0) append("+${((it - 1.0) * 100).toInt()}% outgoing damage. ")
            else if (it < 1.0) append("-${((1.0 - it) * 100).toInt()}% outgoing damage. ")
        }
        if (definition?.blockSkills == true) append("Abilities blocked. ")
        definition?.tick?.let { append("Inflicts ${it.mode} effect per turn. ") }
        if (isEmpty()) append("Active combat status modifying battle efficiency.")
    }.trim()

    val isDebuff = if (canonicalSummary != null) {
        combatStatusIsDebuff(id)
    } else {
        definition?.skipReason != null ||
            (definition?.incomingMultiplier ?: 1.0) > 1.0 ||
            definition?.blockSkills == true ||
            (definition?.tick?.mode in setOf("burn", "damage", "erosion", "bleed"))
    }

    return StatusEffectInfo(
        title = baseName,
        summary = summaryText,
        isDebuff = isDebuff,
        accent = combatStatusColor(id),
        icon = combatStatusIcon(id)
    )
}

internal data class BuffInfo(
    val title: String,
    val summary: String,
    val isDebuff: Boolean,
    val accent: Color
)

internal fun describeBuff(buff: ActiveBuff, services: DesktopAppServices): BuffInfo {
    val statName = services.contentName(buff.effect.stat).replace('_', ' ').uppercase()
    val isPositive = buff.effect.value >= 0
    val formattedValue = if (isPositive) "+${buff.effect.value}" else "${buff.effect.value}"
    val sign = if (isPositive) "boosted" else "reduced"
    return BuffInfo(
        title = "$statName $formattedValue",
        summary = "Combat $statName is $sign by $formattedValue for the duration of this effect.",
        isDebuff = !isPositive,
        accent = if (isPositive) Color(0xFF7FE8A8) else Color(0xFFFF8A80)
    )
}

/** Rich desktop status badge with icon, name, turns indicator, and hover tooltip. */
@Composable
internal fun DesktopCombatStatusChip(
    status: StatusEffect,
    services: DesktopAppServices,
    modifier: Modifier = Modifier
) {
    val info = describeStatus(status.id, services)
    val tooltipText = "${info.title.uppercase()} [${if (info.isDebuff) "DEBUFF" else "BUFF"}]\n" +
        "Duration: ${CombatClarity.turns(status.remainingTurns)}" +
        (if (status.stacks > 1) " • ${status.stacks} stacks" else "") + "\n\n" +
        info.summary

    val freqColor = frequencyShiftColor(status.id)
    val stackSuffix = if (status.stacks > 1) " ×${status.stacks}" else ""

    DesktopTooltip(text = tooltipText, accent = info.accent) {
        Surface(
            modifier = modifier.desktopPointerHover(),
            shape = RoundedCornerShape(4.dp),
            color = Color(0xF008131C),
            border = BorderStroke(1.dp, info.accent.copy(alpha = 0.65f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (freqColor != null) {
                    FrequencyWaveformGlyph(
                        statusId = status.id,
                        color = freqColor,
                        modifier = Modifier.size(width = 12.dp, height = 10.dp)
                    )
                } else {
                    Icon(
                        imageVector = info.icon,
                        contentDescription = null,
                        tint = info.accent,
                        modifier = Modifier.size(11.dp)
                    )
                }
                Text(
                    text = "${info.title}$stackSuffix ${status.remainingTurns}t",
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = LocalStarbornFonts.current.orbitron,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Rich desktop buff badge with stat modifier and hover tooltip. */
@Composable
internal fun DesktopCombatBuffChip(
    buff: ActiveBuff,
    services: DesktopAppServices,
    modifier: Modifier = Modifier
) {
    val info = describeBuff(buff, services)
    val tooltipText = CombatClarity.buffLabel(buff)

    DesktopTooltip(text = tooltipText, accent = info.accent) {
        Surface(
            modifier = modifier.desktopPointerHover(),
            shape = RoundedCornerShape(4.dp),
            color = Color(0xF008131C),
            border = BorderStroke(1.dp, info.accent.copy(alpha = 0.65f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = if (info.isDebuff) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                    contentDescription = null,
                    tint = info.accent,
                    modifier = Modifier.size(11.dp)
                )
                Text(
                    text = CombatClarity.compactBuffAmount(buff),
                    modifier = Modifier.weight(1f, fill = false),
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = LocalStarbornFonts.current.orbitron,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${buff.remainingTurns.coerceAtLeast(0)}t",
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = LocalStarbornFonts.current.orbitron
                )
            }
        }
    }
}
