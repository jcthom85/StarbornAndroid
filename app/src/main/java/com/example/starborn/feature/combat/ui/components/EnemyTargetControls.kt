package com.example.starborn.feature.combat.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.starborn.data.local.Theme
import com.example.starborn.feature.combat.ui.CombatNameFont
import com.example.starborn.ui.theme.themeColor
import com.example.starborn.ui.combat.CombatAllyTargetMint

@Composable
internal fun CombatTargetControls(
    targetName: String,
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
    theme: Theme?,
    highContrastMode: Boolean,
    modifier: Modifier = Modifier
) {
    val targetKind = if (mixedTargets) "target" else if (ally) "ally" else "enemy"
    val accent = if (ally) CombatAllyTargetMint else themeColor(theme?.accent, Color(0xFFFFCB64))
    val border = themeColor(theme?.border, accent)
    val panel = themeColor(theme?.bg, Color(0xFF0F1118))
    Surface(
        modifier = modifier.testTag(if (ally) "combat-ally-target-bar" else "combat-enemy-target-bar"),
        shape = RoundedCornerShape(16.dp),
        color = panel.copy(alpha = if (highContrastMode) 0.99f else 0.96f),
        border = BorderStroke(1.dp, border.copy(alpha = 0.72f))
    ) {
        Column(Modifier.padding(start = 10.dp, end = 10.dp, bottom = 8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(start = 4.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        targetName,
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = CombatNameFont),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "HP $hp/$maxHp" + if (targetCount > 1) "  ·  $position of $targetCount" else "",
                        color = Color.White.copy(alpha = 0.76f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                IconButton(onClick = onCancel) {
                    Icon(Icons.Default.Close, contentDescription = "Cancel target selection", tint = Color.White)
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
                        border = BorderStroke(1.dp, border.copy(alpha = 0.55f))
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous $targetKind", tint = accent)
                    }
                }
                Button(
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        .testTag(if (ally) "combat-confirm-ally-target" else "combat-confirm-enemy-target"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF121018))
                ) {
                    Text(actionName, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (targetCount > 1) {
                    OutlinedIconButton(
                        onClick = onNext,
                        modifier = Modifier.size(48.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, border.copy(alpha = 0.55f))
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next $targetKind", tint = accent)
                    }
                }
            }
        }
    }
}
