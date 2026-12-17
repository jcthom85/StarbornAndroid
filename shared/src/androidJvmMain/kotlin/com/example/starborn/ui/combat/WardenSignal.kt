package com.example.starborn.ui.combat

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/** Small mechanical diagrams inside the combat notice, also legible at rest. */
@Composable
fun WardenSignal(vent: Boolean, reducedMotion: Boolean) {
    val reveal = remember(vent, reducedMotion) { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(reveal) {
        if (!reducedMotion) reveal.animateTo(1f, tween(480))
    }
    Canvas(Modifier.size(32.dp).testTag(if (vent) "warden-vent" else "warden-wedge")) {
        val p = reveal.value
        val unit = size.width / 32
        fun point(x: Float, y: Float) = Offset(x * unit, y * unit)
        val steel = Color(0xFFB1C9DD)
        if (vent) {
            for (x in listOf(7f, 16f, 25f)) {
                val tip = x + (x - 16f) * .36f * p
                val y = 14f - (if (x == 16f) 12f else 8f) * p
                drawLine(Color(0xFF65E8FF), point(x, 17f), point(tip, y), 2.5f * unit, StrokeCap.Round)
            }
            for (y in listOf(20f, 24f, 28f)) {
                drawLine(steel, point(5f, y), point(27f, y), 2f * unit, StrokeCap.Round)
            }
        } else {
            for (side in listOf(-1, 1)) {
                val seam = 16f + side * (1 + 3 * p)
                val plate = Path().apply {
                    moveTo(seam * unit, 4f * unit)
                    lineTo((16f + side * 13) * unit, 7f * unit)
                    lineTo((16f + side * 12) * unit, 19f * unit)
                    lineTo(seam * unit, 29f * unit)
                    close()
                }
                drawPath(plate, steel, style = Stroke(1.8f * unit))
            }
            drawPath(Path().apply {
                moveTo(12f * unit, 2f * unit)
                lineTo(20f * unit, 2f * unit)
                lineTo(16f * unit, (8f + p * 15f) * unit)
                close()
            }, Color(0xFFFFC467))
        }
    }
}
