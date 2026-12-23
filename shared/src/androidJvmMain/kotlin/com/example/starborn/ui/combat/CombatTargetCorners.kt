package com.example.starborn.ui.combat

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

val CombatActorCyan = Color(0xFF63E6FF)
val CombatTargetGold = Color(0xFFFFC857)
val CombatAllyTargetMint = Color(0xFF75E6D4)

@Composable
fun CombatTargetCorners(modifier: Modifier = Modifier, color: Color = CombatTargetGold) {
    Canvas(modifier.semantics { contentDescription = "Selected target" }) {
        val weight = minOf(2.8.dp.toPx(), size.minDimension * .048f)
        val backWeight = weight + 2.2.dp.toPx()
        val pad = weight + 1.dp.toPx()
        val length = minOf(15.dp.toPx(), size.minDimension * .18f)
        val backing = Color(0xCC04070D)
        for (right in listOf(false, true)) {
            for (bottom in listOf(false, true)) {
                val x = if (right) size.width - pad else pad
                val y = if (bottom) size.height - pad else pad
                val corner = Offset(x, y)
                val hEnd = Offset(x + if (right) -length else length, y)
                val vEnd = Offset(x, y + if (bottom) -length else length)
                drawLine(backing, corner, hEnd, backWeight, cap = StrokeCap.Round)
                drawLine(backing, corner, vEnd, backWeight, cap = StrokeCap.Round)
                drawLine(color, corner, hEnd, weight, cap = StrokeCap.Round)
                drawLine(color, corner, vEnd, weight, cap = StrokeCap.Round)
            }
        }
        val tickLen = minOf(6.dp.toPx(), size.minDimension * .07f)
        val midX = size.width * 0.5f
        val midY = size.height * 0.5f
        drawLine(backing, Offset(pad, midY), Offset(pad + tickLen, midY), backWeight * 0.78f, cap = StrokeCap.Round)
        drawLine(backing, Offset(size.width - pad, midY), Offset(size.width - pad - tickLen, midY), backWeight * 0.78f, cap = StrokeCap.Round)
        drawLine(color.copy(alpha = 0.86f), Offset(pad, midY), Offset(pad + tickLen, midY), weight * 0.72f, cap = StrokeCap.Round)
        drawLine(color.copy(alpha = 0.86f), Offset(size.width - pad, midY), Offset(size.width - pad - tickLen, midY), weight * 0.72f, cap = StrokeCap.Round)
        drawLine(backing, Offset(midX, pad), Offset(midX, pad + tickLen), backWeight * 0.78f, cap = StrokeCap.Round)
        drawLine(color.copy(alpha = 0.86f), Offset(midX, pad), Offset(midX, pad + tickLen), weight * 0.72f, cap = StrokeCap.Round)
    }
}
