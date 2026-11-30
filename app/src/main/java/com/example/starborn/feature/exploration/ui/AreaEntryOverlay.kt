package com.example.starborn.feature.exploration.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.starborn.feature.exploration.viewmodel.AreaEntryUi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun AreaEntryOverlay(
    entry: AreaEntryUi,
    accentColor: Color = Color(0xFF63E6FF),
    reducedMotion: Boolean = false,
    onFinished: () -> Unit
) {
    val veilAlpha = remember(entry.id) { Animatable(0f) }
    val titleProgress = remember(entry.id) { Animatable(0f) }
    val beamProgress = remember(entry.id) { Animatable(0f) }
    val detailAlpha = remember(entry.id) { Animatable(0f) }
    val exitLift = remember(entry.id) { Animatable(0f) }
    var skipRequested by remember(entry.id) { mutableStateOf(false) }
    var canSkip by remember(entry.id) { mutableStateOf(false) }
    val finish by rememberUpdatedState(onFinished)
    val density = LocalDensity.current

    val primaryAccent = if (entry.firstVisit) Color(0xFFFFCA6B) else accentColor
    val secondaryGlow = if (entry.firstVisit) Color(0xFF63E6FF) else accentColor

    BackHandler {}

    LaunchedEffect(entry.id) {
        if (reducedMotion) {
            veilAlpha.animateTo(1f, tween(140))
            titleProgress.snapTo(1f)
            beamProgress.snapTo(1f)
            detailAlpha.snapTo(1f)
            delay(if (entry.firstVisit) 900L else 550L)
            veilAlpha.animateTo(0f, tween(280))
            finish()
            return@LaunchedEffect
        }

        // Phase 1: Smooth atmospheric curtain-in (no jarring black snap)
        veilAlpha.animateTo(1f, tween(200, easing = FastOutSlowInEasing))

        // Phase 2: Choreographed title glide, expanding horizon beam, and flavor text
        val titleJob = launch {
            titleProgress.animateTo(1f, tween(340, easing = LinearOutSlowInEasing))
        }
        val beamJob = launch {
            delay(60L)
            beamProgress.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        }
        val detailJob = launch {
            delay(150L)
            detailAlpha.animateTo(1f, tween(300, easing = FastOutSlowInEasing))
        }
        titleJob.join()
        beamJob.join()
        detailJob.join()

        canSkip = !entry.firstVisit
        val holdMs = if (entry.firstVisit) 980L else 560L
        val stepMs = 40L
        var elapsed = 0L
        while (elapsed < holdMs && !skipRequested) {
            delay(stepMs)
            elapsed += stepMs
        }

        // Phase 3: Gentle upward release of title + smooth curtain part
        launch {
            exitLift.animateTo(1f, tween(320, easing = FastOutLinearInEasing))
        }
        launch {
            titleProgress.animateTo(0f, tween(280, easing = FastOutLinearInEasing))
        }
        launch {
            detailAlpha.animateTo(0f, tween(220, easing = FastOutLinearInEasing))
        }
        delay(90L)
        veilAlpha.animateTo(0f, tween(460, easing = FastOutSlowInEasing))
        finish()
    }

    val slideInPx = with(density) { 14.dp.toPx() }
    val slideOutPx = with(density) { -10.dp.toPx() }
    val regionLabel = entry.region?.trim()?.takeIf { it.isNotEmpty() && !it.equals(entry.title, ignoreCase = true) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(150f)
            .graphicsLayer { alpha = veilAlpha.value }
            .background(Color(0xFF030712).copy(alpha = 0.94f))
            .pointerInput(entry.id) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false).consume()
                    if (canSkip) {
                        skipRequested = true
                    }
                    do {
                        val event = awaitPointerEvent()
                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Atmospheric radial glow & subtle horizon wash
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.48f)
            val glowRadius = size.minDimension * (0.58f + 0.12f * beamProgress.value)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryAccent.copy(alpha = (if (entry.firstVisit) 0.16f else 0.11f) * beamProgress.value),
                        secondaryGlow.copy(alpha = 0.04f * beamProgress.value),
                        Color.Transparent
                    ),
                    center = center,
                    radius = glowRadius.coerceAtLeast(1f)
                ),
                radius = glowRadius,
                center = center
            )
            // Soft horizontal atmospheric band behind the title
            val bandHalfHeight = size.height * 0.14f
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        primaryAccent.copy(alpha = 0.045f * titleProgress.value),
                        Color.Transparent
                    ),
                    startY = center.y - bandHalfHeight,
                    endY = center.y + bandHalfHeight
                )
            )
        }

        Column(
            modifier = Modifier
                .padding(horizontal = 32.dp)
                .widthIn(max = 520.dp)
                .graphicsLayer {
                    val tp = titleProgress.value
                    val lift = exitLift.value
                    alpha = tp
                    translationY = slideInPx * (1f - tp) + slideOutPx * lift
                    val s = if (reducedMotion) 1f else 0.96f + 0.04f * tp + 0.015f * lift
                    scaleX = s
                    scaleY = s
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (entry.firstVisit || regionLabel != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (entry.firstVisit) {
                        Text(
                            text = "✦ NEW AREA DISCOVERED",
                            color = primaryAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.6.sp,
                            textAlign = TextAlign.Center
                        )
                    } else if (regionLabel != null) {
                        Text(
                            text = regionLabel.uppercase(),
                            color = primaryAccent.copy(alpha = 0.85f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 2.4.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Text(
                text = entry.title,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 30.sp,
                letterSpacing = 0.8.sp,
                lineHeight = 36.sp,
                textAlign = TextAlign.Center
            )

            // Expanding tapered horizon beam with center star-diamond
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .height(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val p = beamProgress.value.coerceIn(0f, 1f)
                    if (p > 0.01f) {
                        val cy = size.height * 0.5f
                        val halfSpan = (size.width * 0.5f) * p
                        val left = size.width * 0.5f - halfSpan
                        val right = size.width * 0.5f + halfSpan
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    primaryAccent.copy(alpha = 0.85f),
                                    Color.White.copy(alpha = 0.95f),
                                    primaryAccent.copy(alpha = 0.85f),
                                    Color.Transparent
                                ),
                                startX = left,
                                endX = right
                            ),
                            start = Offset(left, cy),
                            end = Offset(right, cy),
                            strokeWidth = 2.dp.toPx()
                        )
                        val r = 4.dp.toPx() * p
                        val cx = size.width * 0.5f
                        val diamond = Path().apply {
                            moveTo(cx, cy - r)
                            lineTo(cx + r, cy)
                            lineTo(cx, cy + r)
                            lineTo(cx - r, cy)
                            close()
                        }
                        drawPath(diamond, color = Color.White.copy(alpha = 0.95f * p))
                    }
                }
            }

            if (entry.firstVisit && regionLabel != null) {
                Text(
                    text = regionLabel.uppercase(),
                    color = Color.White.copy(alpha = 0.62f * detailAlpha.value),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 2.sp,
                    textAlign = TextAlign.Center
                )
            }

            entry.text?.trim()?.takeIf { it.isNotEmpty() }?.let { flavor ->
                Text(
                    text = flavor,
                    color = Color.White.copy(alpha = 0.78f * detailAlpha.value),
                    fontSize = 14.sp,
                    fontStyle = FontStyle.Italic,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}
