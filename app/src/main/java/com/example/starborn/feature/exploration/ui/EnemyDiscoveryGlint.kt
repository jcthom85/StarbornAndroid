package com.example.starborn.feature.exploration.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import kotlin.math.sin

@Composable
internal fun Modifier.enemyDiscoveryGlint(
    instanceKey: String,
    ready: Boolean,
    reduceMotion: Boolean
): Modifier {
    val progress = remember(instanceKey) { Animatable(1f) }
    var appeared by remember(instanceKey) { mutableStateOf(false) }
    LaunchedEffect(instanceKey, ready, reduceMotion) {
        if (!ready || reduceMotion) {
            progress.snapTo(1f)
        }
        if (ready && !appeared) {
            appeared = true
            if (!reduceMotion) {
                progress.snapTo(0f)
                progress.animateTo(1f, tween(440, easing = LinearEasing))
            }
        }
    }

    return drawWithCache {
        val bounds = Rect(Offset.Zero, size)
        val spriteLayer = Paint()
        val highlightLayer = Paint().apply { blendMode = BlendMode.SrcAtop }
        val cutoutLayer = Paint().apply { blendMode = BlendMode.DstOut }
        val edgeWidth = 1.5.dp.toPx()
        val radius = size.minDimension * 0.30f
        onDrawWithContent {
            val sweep = progress.value
            if (!ready || reduceMotion || sweep <= 0f || sweep >= 1f || radius <= 0f) {
                drawContent()
                return@onDrawWithContent
            }
            val opacity = sin(sweep * Math.PI).toFloat() * 0.58f
            val highlight = Brush.radialGradient(
                colors = listOf(Color(0xFFDAF5FF).copy(alpha = opacity), Color(0x00DAF5FF)),
                center = Offset(size.width * 0.66f, size.height * (0.25f + 0.53f * sweep)),
                radius = radius
            )
            drawIntoCanvas { canvas ->
                canvas.saveLayer(bounds, spriteLayer)
                drawContent()
                // Cut away a shifted copy of the sprite, leaving its right-facing edges.
                canvas.saveLayer(bounds, highlightLayer)
                drawRect(highlight)
                canvas.saveLayer(bounds, cutoutLayer)
                translate(left = -edgeWidth) { this@onDrawWithContent.drawContent() }
                canvas.restore()
                canvas.restore()
                canvas.restore()
            }
        }
    }
}
