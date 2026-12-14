package com.example.starborn.ui.combat

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

val CombatActorCyan = Color(0xFF63E6FF)
val CombatTargetGold = Color(0xFFFFC857)
val CombatAllyTargetMint = Color(0xFF75E6D4)

@Composable
fun CombatTargetCorners(modifier: Modifier = Modifier, color: Color = CombatTargetGold) {
    Canvas(modifier.semantics { contentDescription = "Selected target" }) {
        val weight = minOf(2.5.dp.toPx(), size.minDimension * .045f)
        val pad = weight
        val length = minOf(13.dp.toPx(), size.minDimension * .16f)
        for (right in listOf(false, true)) {
            for (bottom in listOf(false, true)) {
                val x = if (right) size.width - pad else pad
                val y = if (bottom) size.height - pad else pad
                val corner = Offset(x, y)
                drawLine(color, corner, Offset(x + if (right) -length else length, y), weight)
                drawLine(color, corner, Offset(x, y + if (bottom) -length else length), weight)
            }
        }
    }
}
