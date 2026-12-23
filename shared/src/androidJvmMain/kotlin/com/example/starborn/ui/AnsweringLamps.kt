package com.example.starborn.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.domain.environment.EnvironmentalGeometry
import kotlinx.coroutines.delay

private fun hasWitnesses(milestones: Set<String>) =
    "ms_w1_warden_defeated" in milestones && "ms_w1_mq04_complete" in milestones

private fun rollDescription(restored: Boolean) =
    if (restored) " The first lights a strip marked 4-C." else ""

/** One unobstructed view before the exploration HUD returns. Only mount in the visible, unblocked bay. */
@Composable
fun AnsweringLampReveal(
    milestones: Set<String>,
    seen: Boolean,
    reducedMotion: Boolean,
    markSeen: () -> Unit,
    modifier: Modifier = Modifier,
    gestures: Modifier = Modifier,
    onStageAudio: (Int) -> Unit = {},
    loadArt: @Composable (String) -> Painter?
) {
    if (!hasWitnesses(milestones)) return
    // The save flag changes as soon as the first frame is ready. Don't cancel that frame's sequence.
    var showing by remember { mutableStateOf(!seen) }
    DisposableEffect(Unit) {
        if (showing) onStageAudio(0)
        onDispose { onStageAudio(3) }
    }
    if (!showing) return
    val restored = "ms_w1_roll_restored" in milestones
    val text = rememberTextMeasurer()
    BoxWithConstraints(modifier.fillMaxSize()) {
        val wide = maxWidth > maxHeight
        val path = if (wide) "images/desktop/cinematics/w1_answering_lamps_v1.webp"
            else "images/cinematics/w1_answering_lamps_v1.webp"
        val art = loadArt(path)
        if (art == null) {
            // Cover the room description while decoding. Don't lose the reveal to a slow 4K load.
            var loading by remember { mutableStateOf(true) }
            LaunchedEffect(Unit) {
                delay(1500)
                loading = false
            }
            if (loading) Box(Modifier.fillMaxSize().background(Color.Black).then(gestures)
                .pointerInput(Unit) { detectTapGestures {
                    markSeen()
                    onStageAudio(3)
                    showing = false
                } })
            return@BoxWithConstraints
        }
        var replies by remember { mutableIntStateOf(if (reducedMotion) 3 else 0) }
        LaunchedEffect(reducedMotion) {
            if (!seen) markSeen()
            if (!reducedMotion) {
                delay(650)
                replies = 1
                onStageAudio(1)
                delay(550)
                replies = 3
                onStageAudio(2)
            } else {
                replies = 3
                onStageAudio(1)
            }
            delay(if (reducedMotion) 2400 else 1400)
            onStageAudio(3)
            showing = false
        }
        fun finish() {
            onStageAudio(3)
            showing = false
        }
        Canvas(Modifier.fillMaxSize().background(Color.Black).then(gestures).pointerInput(Unit) {
            detectTapGestures { finish() }
        }.semantics {
            liveRegion = LiveRegionMode.Polite
            contentDescription = "Zeke lifts Jed’s lamp. One worker answers on the left, then two on the right." +
                rollDescription(restored)
            onClick("Return to the Pod Bay") { finish(); true }
        }) {
            val source = art.intrinsicSize
            val ratio = size.width / size.height
            // Cover common screens. Fit extreme shapes rather than cropping out a worker.
            val crop = if (wide) ratio in 1.25f..2.15f else ratio in 0.44f..0.65f
            val frame = EnvironmentalGeometry.fit(size.width, size.height, source.width, source.height, crop)
            translate(frame.imageX, frame.imageY) {
                with(art) { draw(Size(frame.imageWidth, frame.imageHeight)) }
            }
            // Lanterns and people are inked into the plate. Add light only at the three glass centers.
            fun illuminate(x: Float, y: Float): Offset {
                val center = Offset(frame.x(x, "scene"), frame.y(y, "scene"))
                val radius = frame.imageWidth * if (wide) .041f else .075f
                drawCircle(Brush.radialGradient(
                    0f to Color(0xFFFFFFEF), .1f to Color(0xFFFFFFEC), .16f to Color(0xFFFFE387),
                    .23f to Color(0xC2FEAC3A), .41f to Color(0x61FF961D), 1f to Color.Transparent,
                    center = center, radius = radius
                ), radius, center, blendMode = BlendMode.Screen)
                return center
            }
            if (replies >= 1) {
                val first = if (wide) illuminate(.2985f, .2155f) else illuminate(.242f, .208f)
                if (restored) drawRollStrip(first, frame.imageHeight * .031f, text)
            }
            if (replies == 3) {
                if (wide) {
                    illuminate(.6135f, .224f)
                    illuminate(.7105f, .1998f)
                } else {
                    illuminate(.5885f, .2185f)
                    illuminate(.766f, .2005f)
                }
            }
        }
    }
}

private fun DrawScope.drawRollStrip(first: Offset, distance: Float, text: TextMeasurer) {
    val label = text.measure("4-C", TextStyle(color = Color(0xFF3A1D10),
        fontWeight = FontWeight.Bold, fontSize = 11.sp))
    val w = label.size.width + 8.dp.toPx()
    val left = (first.x - w / 2).coerceIn(0f, (size.width - w).coerceAtLeast(0f))
    val origin = Offset(left, first.y + distance)
    drawRect(Color(0xFFFFCC7D), origin, Size(w, label.size.height.toFloat()))
    drawText(label, topLeft = origin + Offset(4.dp.toPx(), 0f))
}

/** Steady lights on the original interactive room artwork, including revisits and older saves. */
@Composable
fun AnsweringLamps(
    milestones: Set<String>,
    geometry: (Float, Float) -> EnvironmentalGeometry
) {
    if (!hasWitnesses(milestones)) return
    val restored = "ms_w1_roll_restored" in milestones
    val text = rememberTextMeasurer()
    Canvas(Modifier.fillMaxSize().semantics {
        contentDescription = "Three workers on the galleries answer Jed’s lamp." +
            rollDescription(restored)
    }) {
        val art = geometry(size.width, size.height)
        val unit = (art.imageHeight * .004f).coerceAtLeast(1.6f)
        val wide = art.imageWidth > art.imageHeight
        // Cool the runway once the Warden is gone. The gallery rail stays visible behind the lamps.
        drawRect(Brush.verticalGradient(
            0f to Color.Transparent, .34f to Color(0x6B030E21),
            .54f to Color(0x7704091A), 1f to Color.Transparent
        ))
        val margin = minOf(10f * unit, size.width / 4f)
        fun light(x: Float, y: Float, side: Int, roomForNext: Float = 0f): Offset {
            val right = (size.width - margin - roomForNext).coerceAtLeast(margin)
            val point = Offset(art.x(x, "scene").coerceIn(margin, right), art.y(y, "scene"))
            val scale = if (side == 0) unit * 1.22f else unit
            val glow = 12f * scale
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFEAA6), Color(0xB8FFAF36), Color.Transparent),
                point, glow), glow, point)
            if (side != 0) galleryWorker(point, side * unit, unit)
            lantern(point, scale)
            return point
        }
        light(if (wide) .54f else .59f, .51f, 0)
        val first = light(if (wide) .36f else .18f, .351f, -1)
        if (restored) drawRollStrip(first, unit * 10.5f, text)
        light(if (wide) .626f else .802f, .35f, 1, roomForNext = 14f * unit)
        light(if (wide) .677f else .896f, .363f, 1)
    }
}

// A hard hat, shoulder and raised arm seen above the rail. Face inward toward Zeke.
private fun DrawScope.galleryWorker(light: Offset, dx: Float, unit: Float) {
    fun at(x: Float, y: Float) = light + Offset(dx * x, unit * y)
    val shadow = Color(0xFF0A0D18)
    val rim = Color(0xFFFFB354)
    drawRoundRect(shadow, at(5f, 5.2f) - Offset(3f * unit, 0f),
        Size(6f * unit, 5.8f * unit), CornerRadius(1.8f * unit))
    drawLine(shadow, at(4f, 6.5f), at(1.8f, 4.8f), 2f * unit, StrokeCap.Round)
    drawLine(shadow, at(1.8f, 4.8f), at(.3f, -1.6f), 1.6f * unit, StrokeCap.Round)
    drawCircle(shadow, 2f * unit, at(5f, 3.8f))
    drawLine(shadow, at(2.4f, 3.2f), at(7f, 3.2f), unit, StrokeCap.Round)
    drawLine(rim, at(2.4f, 2.9f), at(4.7f, 2.9f), .45f * unit)
    drawLine(rim, at(3f, 3.5f), at(3.45f, 4.7f), .52f * unit)
    drawLine(rim, at(2.7f, 5.9f), at(2.3f, 7.8f), .45f * unit)
    drawLine(shadow, at(1f, 10.3f), at(9f, 10.3f), .88f * unit)
}

private fun DrawScope.lantern(center: Offset, unit: Float) {
    fun housing(w: Float, h: Float, tint: Color) {
        val half = Offset(w * unit, h * unit)
        drawRoundRect(tint, center - half, Size(half.x * 2, half.y * 2), CornerRadius(.6f * unit))
    }
    housing(2.2f, 3.4f, Color(0xFF1A1420))
    housing(1.95f, 2.28f, Color(0xFFFFBD42))
    housing(1.42f, 2f, Color(0xFFFFFFEB))
    drawLine(Color(0xFFFFDA8A), center - Offset(1.65f * unit, 3.2f * unit),
        center + Offset(1.65f * unit, -3.2f * unit), unit * .33f)
}
