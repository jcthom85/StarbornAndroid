package com.example.starborn.feature.combat.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.starborn.feature.combat.ui.CombatNameFont
import com.example.starborn.ui.combat.CombatAllyTargetMint
import com.example.starborn.ui.combat.CombatTargetGold
import com.example.starborn.ui.components.maestroTag

@Composable
internal fun CombatTargetControls(
    targetName: String,
    protectionHint: String? = null,
    ally: Boolean,
    mixedTargets: Boolean,
    hp: Int,
    maxHp: Int,
    position: Int,
    targetCount: Int,
    actionName: String,
    onConfirm: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onCancel: () -> Unit,
    highContrastMode: Boolean,
    modifier: Modifier = Modifier
) {
    val targetKind = if (mixedTargets) "target" else if (ally) "ally" else "enemy"
    val accent = if (ally) CombatAllyTargetMint else CombatTargetGold
    val border = accent.copy(alpha = if (highContrastMode) 0.78f else 0.44f)
    Surface(
        modifier = modifier.maestroTag(if (ally) "combat-ally-target-bar" else "combat-enemy-target-bar"),
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, border),
        shadowElevation = 10.dp
    ) {
        Column(
            Modifier
                .background(Brush.verticalGradient(CombatIndigo))
                .carbonTacticalChrome(
                    accent = accent,
                    cornerLength = 7.dp,
                    inset = 3.5.dp,
                    strokeWidth = 1.3.dp,
                    topRimAlpha = 0.86f,
                    bracketAlpha = 0.72f
                )
        ) {
            Column(Modifier.padding(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(start = 4.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            targetName,
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = CombatNameFont, fontWeight = FontWeight.Bold),
                            color = CombatCream,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "HP $hp/$maxHp" + if (targetCount > 1) "  ·  $position of $targetCount" else "",
                            color = CombatMuted,
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
                        )
                        if (protectionHint != null) {
                            Text(protectionHint, color = accent, style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold)
                        }
                    }
                    IconButton(onClick = onCancel) {
                        Icon(Icons.Default.Close, contentDescription = "Cancel target selection", tint = CombatMuted)
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (targetCount > 1) {
                        OutlinedIconButton(
                            onClick = onPrevious,
                            modifier = Modifier.size(48.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, border)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous $targetKind", tint = accent)
                        }
                    }
                    CombatOutcomeButton(
                        label = actionName,
                        gradient = listOf(lerp(accent, Color.White, 0.18f), lerp(accent, CombatMidnight, 0.22f)),
                        textColor = CombatMidnight,
                        borderColor = accent,
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f)
                            .semantics { protectionHint?.let { stateDescription = it } }
                            .maestroTag(if (ally) "combat-confirm-ally-target" else "combat-confirm-enemy-target"),
                        maxLines = 2
                    )
                    if (targetCount > 1) {
                        OutlinedIconButton(
                            onClick = onNext,
                            modifier = Modifier.size(48.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, border)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next $targetKind", tint = accent)
                        }
                    }
                }
            }
        }
    }
}
