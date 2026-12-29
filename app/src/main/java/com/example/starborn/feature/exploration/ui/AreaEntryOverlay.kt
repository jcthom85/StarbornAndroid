package com.example.starborn.feature.exploration.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.starborn.feature.exploration.viewmodel.AreaEntryUi
import com.example.starborn.ui.theme.OxaniumFont
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Floating cinematic area title ribbon over the live painted room (no full-screen blackout).
 * First visits show a warm gold discovery header; repeat visits are a sleek, non-blocking whisper.
 */
@Composable
internal fun AreaEntryOverlay(
    entry: AreaEntryUi,
    accentColor: Color = Color(0xFF63E6FF),
    reducedMotion: Boolean = false,
    onFinished: () -> Unit
) {
    val ribbonAlpha = remember(entry.id) { Animatable(0f) }
    val titleProgress = remember(entry.id) { Animatable(0f) }
    val beamProgress = remember(entry.id) { Animatable(0f) }
    val exitLift = remember(entry.id) { Animatable(0f) }
    var skipRequested by remember(entry.id) { mutableStateOf(false) }
    var canSkip by remember(entry.id) { mutableStateOf(false) }
    val finish by rememberUpdatedState(onFinished)
    val density = LocalDensity.current

    val primaryAccent = if (entry.firstVisit) Color(0xFFFFD074) else accentColor

    if (entry.firstVisit) {
        BackHandler {
            if (canSkip) skipRequested = true
        }
    }

    LaunchedEffect(entry.id) {
        if (reducedMotion) {
            ribbonAlpha.animateTo(1f, tween(140))
            titleProgress.snapTo(1f)
            beamProgress.snapTo(1f)
            canSkip = true
            delay(if (entry.firstVisit) 1050L else 850L)
            ribbonAlpha.animateTo(0f, tween(240))
            finish()
            return@LaunchedEffect
        }

        // Phase 1: Soft ribbon wash + gliding title + expanding tapered horizon beam over the live room
        val alphaJob = launch {
            ribbonAlpha.animateTo(1f, tween(260, easing = FastOutSlowInEasing))
        }
        val titleJob = launch {
            titleProgress.animateTo(1f, tween(320, easing = LinearOutSlowInEasing))
        }
        val beamJob = launch {
            delay(60L)
            beamProgress.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        }
        alphaJob.join()
        titleJob.join()
        beamJob.join()

        canSkip = true
        val holdMs = if (entry.firstVisit) 1150L else 900L
        val stepMs = 40L
        var elapsed = 0L
        while (elapsed < holdMs && !skipRequested) {
            delay(stepMs)
            elapsed += stepMs
        }

        // Phase 2: Gentle upward release and smooth dissolve back to pure room art
        val liftJob = launch {
            exitLift.animateTo(1f, tween(360, easing = FastOutLinearInEasing))
        }
        val outJob = launch {
            ribbonAlpha.animateTo(0f, tween(380, easing = FastOutSlowInEasing))
        }
        liftJob.join()
        outJob.join()
        finish()
    }

    val slideInPx = with(density) { 10.dp.toPx() }
    val slideOutPx = with(density) { -12.dp.toPx() }

    val baseModifier = Modifier
        .fillMaxSize()
        .zIndex(150f)
        .let { mod ->
            if (entry.firstVisit) {
                mod.pointerInput(entry.id) {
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
                }
            } else {
                // Repeat visits never swallow taps or swipes.
                mod
            }
        }

    Box(
        modifier = baseModifier,
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = if (entry.firstVisit) 142.dp else 128.dp)
                .graphicsLayer {
                    val tp = titleProgress.value
                    val lift = exitLift.value
                    alpha = ribbonAlpha.value
                    translationY = slideInPx * (1f - tp) + slideOutPx * lift
                    val s = if (reducedMotion) 1f else 0.97f + 0.03f * tp + 0.01f * lift
                    scaleX = s
                    scaleY = s
                },
            contentAlignment = Alignment.Center
        ) {
            // Soft feathered dark horizontal ribbon wash behind the lettering only (zero full-screen blackout)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (entry.firstVisit) 134.dp else 102.dp)
            ) {
                val center = Offset(size.width * 0.5f, size.height * 0.5f)
                val bandAlpha = if (entry.firstVisit) 0.72f else 0.62f
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.28f to Color(0xFF040914).copy(alpha = bandAlpha * 0.72f),
                        0.50f to Color(0xFF040914).copy(alpha = bandAlpha),
                        0.72f to Color(0xFF040914).copy(alpha = bandAlpha * 0.72f),
                        1f to Color.Transparent
                    )
                )
                val glowRadius = (size.width * 0.42f).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryAccent.copy(alpha = (if (entry.firstVisit) 0.16f else 0.10f) * beamProgress.value),
                            Color.Transparent
                        ),
                        center = center,
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = center
                )
            }

            Column(
                modifier = Modifier
                    .padding(horizontal = 28.dp)
                    .widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                if (entry.firstVisit) {
                    Text(
                        text = "NEW AREA",
                        color = primaryAccent,
                        style = TextStyle(
                            fontFamily = OxaniumFont,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 3.sp,
                            shadow = Shadow(
                                color = Color(0xCC000000),
                                offset = Offset(0f, 1.5f),
                                blurRadius = 6f
                            )
                        ),
                        textAlign = TextAlign.Center
                    )
                }

                Text(
                    text = entry.title,
                    color = Color.White,
                    style = TextStyle(
                        fontFamily = OxaniumFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (entry.firstVisit) 28.sp else 23.sp,
                        letterSpacing = 0.8.sp,
                        lineHeight = if (entry.firstVisit) 33.sp else 28.sp,
                        shadow = Shadow(
                            color = Color(0xE0000000),
                            offset = Offset(0f, 2f),
                            blurRadius = 10f
                        )
                    ),
                    textAlign = TextAlign.Center
                )

                // Expanding tapered horizon beam with center star-diamond
                Box(
                    modifier = Modifier
                        .fillMaxWidth(if (entry.firstVisit) 0.68f else 0.54f)
                        .height(12.dp),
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
                                        primaryAccent.copy(alpha = 0.88f),
                                        Color.White.copy(alpha = 0.96f),
                                        primaryAccent.copy(alpha = 0.88f),
                                        Color.Transparent
                                    ),
                                    startX = left,
                                    endX = right
                                ),
                                start = Offset(left, cy),
                                end = Offset(right, cy),
                                strokeWidth = 1.8.dp.toPx()
                            )
                            val r = (if (entry.firstVisit) 4.dp else 3.2.dp).toPx() * p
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
            }
        }
    }
}
