package com.example.starborn.ui.combat

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.starborn.domain.combat.CombatLogEntry
import com.example.starborn.domain.combat.CombatState
import com.example.starborn.domain.combat.WardenLockOn

/** One insert for the first handoff. Never consume input or reserve layout space. */
@Composable
fun WardenHoldInsert(
    state: CombatState?,
    wide: Boolean,
    modifier: Modifier,
    loadArt: @Composable (String) -> Painter?
) {
    if (state == null || state.authored.preparations.keys.none { WardenLockOn.zekeHoldingSeam(state, it) }) return
    if (state.log.count { it is CombatLogEntry.PassiveTriggered && it.label == WardenLockOn.HOLD } != 1) return
    val folder = if (wide) "images/desktop/cinematics" else "images/cinematics"
    val painter = loadArt("$folder/w1_hold_v3.webp") ?: return
    val shape = RoundedCornerShape(8.dp)
    Image(painter, "Zeke braces the shield seam for Nova.",
        modifier.aspectRatio(if (wide) 16f / 9f else 544f / 960f)
            .clip(shape).border(1.dp, Color(0xFFFFC266), shape).testTag("warden-hold-art"))
}
