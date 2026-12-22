package com.example.starborn.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp

/** A forecast on the cutter console. It never debits the player's credits. */
@Composable
fun CutterQuota(lineId: String, reduceMotion: Boolean) {
    val sweep = lineId == "w1_workshop_factory_sweep_readout"
    if (!sweep && lineId != "w1_workshop_governor_choice") return

    val fraction = 0.88f
    val animate = sweep && !reduceMotion
    val progress = remember(animate) { Animatable(if (animate) 0f else fraction) }
    LaunchedEffect(animate) {
        if (animate) progress.animateTo(fraction, tween(600))
    }
    val amber = Color(0xFFFFCE86)
    Column(
        Modifier.fillMaxWidth().clearAndSetSemantics {
            contentDescription = "Factory limit. 88 percent of quota. 12 percent short."
        },
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text("Factory limit · 88% of quota", color = amber, style = MaterialTheme.typography.labelLarge)
        Canvas(Modifier.fillMaxWidth().height(12.dp)) {
            val inset = 2.dp.toPx()
            val goal = size.width - inset
            val limit = goal * fraction
            drawRect(Color(0xFF364752), topLeft = Offset(0f, inset), size = Size(goal, size.height - 2 * inset))
            drawRect(amber, topLeft = Offset(0f, inset), size = Size(goal * progress.value, size.height - 2 * inset))
            clipRect(limit, inset, goal, size.height - inset) {
                var x = limit - size.height
                while (x < goal) {
                    drawLine(amber, Offset(x, size.height), Offset(x + size.height, 0f), 1.dp.toPx())
                    x += 5.dp.toPx()
                }
            }
            drawLine(Color.White, Offset(goal, 0f), Offset(goal, size.height), inset)
        }
    }
}
