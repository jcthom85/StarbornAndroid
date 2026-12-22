package com.example.starborn.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.starborn.domain.environment.EnvironmentalGeometry
import kotlinx.coroutines.delay

/** Lanterns fixed to the two galleries, independent of the red runway lights. */
@Composable
fun AnsweringLamps(
    milestones: Set<String>,
    seen: Boolean,
    reducedMotion: Boolean,
    markSeen: () -> Unit,
    geometry: (Float, Float) -> EnvironmentalGeometry
) {
    if ("ms_w1_warden_defeated" !in milestones || "ms_w1_mq04_complete" !in milestones) return
    var count by remember { mutableIntStateOf(if (seen || reducedMotion) 4 else 1) }
    LaunchedEffect(reducedMotion) {
        if (seen) return@LaunchedEffect
        markSeen()
        if (!reducedMotion) {
            delay(650)
            count = 2
            delay(550)
        }
        count = 4
    }
    Canvas(Modifier.fillMaxSize().semantics {
        contentDescription = "Three workers on the galleries answer Jed’s lamp."
    }) {
        val art = geometry(size.width, size.height)
        val unit = (art.imageHeight * .004f).coerceAtLeast(2f)
        fun lamp(x: Float, y: Float) {
            // On tall screens the crop can cut through the lantern at the far end of the rail.
            val margin = minOf(4f * unit, size.width / 4f)
            val point = Offset(art.x(x, "scene").coerceIn(margin, size.width - margin), art.y(y, "scene"))
            val glow = unit * 7f
            drawCircle(Brush.radialGradient(
                listOf(Color(0xffffce68), Color(0x88ffaf36), Color.Transparent),
                center = point, radius = glow
            ), glow, point)
            drawCircle(Color(0xff342017), unit * 1.55f, point)
            drawCircle(Color(0xffffb936), unit * 1.16f, point)
            drawCircle(Color(0xfffffee2), unit * .80f, point)
        }
        lamp(.57f, .52f)
        if (count >= 2) lamp(.18f, .40f)
        if (count == 4) {
            lamp(.83f, .39f)
            lamp(.89f, .41f)
        }
    }
}
