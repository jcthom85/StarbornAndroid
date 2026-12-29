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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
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
 * Starborn Architectural Plate area-entry banner floating over a smoothly GPU-blurred room scene.
 * First visits present a warm Starborn gold discovery crest; revisits present a sleek, non-blocking
 * area-accent plate so repeat crossings never freeze player controls.
 */
@Composable
internal fun AreaEntryOverlay(
    entry: AreaEntryUi,
    accentColor: Color = Color(0xFF63E6FF),
    reducedMotion: Boolean = false,
    onBackdropStrengthChanged: (Float) -> Unit = {},
    onFinished: () -> Unit
) {
    val backdropAlpha = remember(entry.id) { Animatable(0f) }
    val plateAlpha = remember(entry.id) { Animatable(0f) }
    val enterProgress = remember(entry.id) { Animatable(0f) }
    val railProgress = remember(entry.id) { Animatable(0f) }
    val exitLift = remember(entry.id) { Animatable(0f) }
    var skipRequested by remember(entry.id) { mutableStateOf(false) }
    var canSkip by remember(entry.id) { mutableStateOf(false) }
    val finish by rememberUpdatedState(onFinished)
    val updateBackdrop by rememberUpdatedState(onBackdropStrengthChanged)
    val density = LocalDensity.current

    val primaryAccent = if (entry.firstVisit) Color(0xFFF2C25C) else accentColor
    val brightAccent = if (entry.firstVisit) Color(0xFFFFF0BE) else lerp(accentColor, Color.White, 0.58f)
    val regionLabel = entry.region
        ?.trim()
        ?.takeIf { it.isNotEmpty() && !it.equals(entry.title.trim(), ignoreCase = true) }

    if (entry.firstVisit) {
        BackHandler {
            if (canSkip) skipRequested = true
        }
    }

    DisposableEffect(entry.id) {
        onDispose {
            updateBackdrop(0f)
        }
    }

    LaunchedEffect(entry.id) {
        if (reducedMotion) {
            val bgJob = launch {
                backdropAlpha.animateTo(1f, tween(160)) {
                    updateBackdrop(value)
                }
            }
            val plJob = launch {
                plateAlpha.animateTo(1f, tween(160))
            }
            enterProgress.snapTo(1f)
            railProgress.snapTo(1f)
            bgJob.join()
            plJob.join()
            canSkip = true
            delay(if (entry.firstVisit) 1150L else 850L)
            val bgOut = launch {
                backdropAlpha.animateTo(0f, tween(240)) {
                    updateBackdrop(value)
                }
            }
            val plOut = launch {
                plateAlpha.animateTo(0f, tween(220))
            }
            bgOut.join()
            plOut.join()
            updateBackdrop(0f)
            finish()
            return@LaunchedEffect
        }

        // Phase 1: Smooth GPU blur + architectural plate glide + luminous rails expanding from crest
        val bgInJob = launch {
            backdropAlpha.animateTo(1f, tween(280, easing = FastOutSlowInEasing)) {
                updateBackdrop(value)
            }
        }
        val plateInJob = launch {
            plateAlpha.animateTo(1f, tween(250, easing = FastOutSlowInEasing))
        }
        val enterJob = launch {
            enterProgress.animateTo(1f, tween(320, easing = LinearOutSlowInEasing))
        }
        val railJob = launch {
            delay(70L)
            railProgress.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        }
        bgInJob.join()
        plateInJob.join()
        enterJob.join()
        railJob.join()

        canSkip = true
        val holdMs = if (entry.firstVisit) 1250L else 900L
        val stepMs = 40L
        var elapsed = 0L
        while (elapsed < holdMs && !skipRequested) {
            delay(stepMs)
            elapsed += stepMs
        }

        // Phase 2: Gentle upward lift + smooth dissolve while room smoothly unblurs underneath
        val liftJob = launch {
            exitLift.animateTo(1f, tween(320, easing = FastOutLinearInEasing))
        }
        val plateOutJob = launch {
            plateAlpha.animateTo(0f, tween(300, easing = FastOutSlowInEasing))
        }
        val bgOutJob = launch {
            backdropAlpha.animateTo(0f, tween(360, easing = FastOutSlowInEasing)) {
                updateBackdrop(value)
            }
        }
        liftJob.join()
        plateOutJob.join()
        bgOutJob.join()
        updateBackdrop(0f)
        finish()
    }

    val slideInPx = with(density) { 12.dp.toPx() }
    val slideOutPx = with(density) { -10.dp.toPx() }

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
                // Repeat visits never intercept taps or movement swipes.
                mod
            }
        }

    Box(
        modifier = baseModifier,
        contentAlignment = Alignment.Center
    ) {
        // Subtle cinematic depth scrim + unclipped ambient accent halo behind the plate
        Canvas(modifier = Modifier.fillMaxSize()) {
            val bgA = backdropAlpha.value.coerceIn(0f, 1f)
            if (bgA > 0.005f) {
                val centerAlpha = if (entry.firstVisit) 0.36f else 0.24f
                val edgeAlpha = if (entry.firstVisit) 0.60f else 0.44f
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color(0xFF040912).copy(alpha = edgeAlpha * bgA),
                        0.40f to Color(0xFF040912).copy(alpha = centerAlpha * bgA),
                        0.60f to Color(0xFF040912).copy(alpha = centerAlpha * bgA),
                        1f to Color(0xFF040912).copy(alpha = (edgeAlpha + 0.04f) * bgA)
                    )
                )
            }
            val plA = plateAlpha.value.coerceIn(0f, 1f)
            if (plA > 0.005f) {
                // Unclipped full-screen radial aura centered directly behind the banner plate
                val plateCenter = Offset(size.width * 0.5f, size.height * 0.43f)
                val haloRadius = (size.width * 0.62f).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        0f to primaryAccent.copy(alpha = (if (entry.firstVisit) 0.20f else 0.15f) * plA),
                        0.48f to primaryAccent.copy(alpha = 0.05f * plA),
                        1f to Color.Transparent,
                        center = plateCenter,
                        radius = haloRadius
                    ),
                    radius = haloRadius,
                    center = plateCenter
                )
            }
        }

        // Upper-center chamfered Starborn Architectural Plate (~95% opaque midnight carbon)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            contentAlignment = BiasAlignment(horizontalBias = 0f, verticalBias = -0.14f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .graphicsLayer {
                        val ep = enterProgress.value
                        val lift = exitLift.value
                        alpha = plateAlpha.value
                        translationY = slideInPx * (1f - ep) + slideOutPx * lift
                        val s = if (reducedMotion) 1f else 0.955f + 0.045f * ep + 0.01f * lift
                        scaleX = s
                        scaleY = s
                    }
                    .drawBehind {
                        drawStarbornArchitecturalPlate(
                            accent = primaryAccent,
                            brightAccent = brightAccent,
                            railProgress = railProgress.value.coerceIn(0f, 1f),
                            firstVisit = entry.firstVisit
                        )
                    }
                    .padding(
                        horizontal = 26.dp,
                        vertical = if (entry.firstVisit) 26.dp else 22.dp
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (entry.firstVisit) 8.dp else 7.dp)
                ) {
                    if (entry.firstVisit) {
                        Text(
                            text = "NEW AREA",
                            color = primaryAccent,
                            style = TextStyle(
                                fontFamily = OxaniumFont,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 3.4.sp
                            ),
                            textAlign = TextAlign.Center
                        )
                    } else if (regionLabel != null) {
                        Text(
                            text = regionLabel.uppercase(),
                            color = primaryAccent.copy(alpha = 0.92f),
                            style = TextStyle(
                                fontFamily = OxaniumFont,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 3.0.sp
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
                            fontSize = if (entry.firstVisit) 26.sp else 23.sp,
                            letterSpacing = 0.7.sp,
                            lineHeight = if (entry.firstVisit) 31.sp else 28.sp,
                            shadow = Shadow(
                                color = Color(0xB8000000),
                                offset = Offset(0f, 2f),
                                blurRadius = 8f
                            )
                        ),
                        textAlign = TextAlign.Center
                    )

                    // Subtle inner accent hairline divider
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (entry.firstVisit) 0.56f else 0.44f)
                            .height(2.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val p = railProgress.value.coerceIn(0f, 1f)
                            if (p > 0.01f) {
                                val cy = size.height * 0.5f
                                val halfSpan = (size.width * 0.5f) * p
                                val left = size.width * 0.5f - halfSpan
                                val right = size.width * 0.5f + halfSpan
                                drawLine(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            primaryAccent.copy(alpha = 0.65f),
                                            Color.Transparent
                                        ),
                                        startX = left,
                                        endX = right
                                    ),
                                    start = Offset(left, cy),
                                    end = Offset(right, cy),
                                    strokeWidth = 1.2.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }

                    if (entry.firstVisit && regionLabel != null) {
                        Text(
                            text = regionLabel.uppercase(),
                            color = Color(0xFFBCD2EA).copy(alpha = 0.92f),
                            style = TextStyle(
                                fontFamily = OxaniumFont,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 2.8.sp
                            ),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawStarbornArchitecturalPlate(
    accent: Color,
    brightAccent: Color,
    railProgress: Float,
    firstVisit: Boolean
) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return

    val cut = 15.dp.toPx().coerceAtMost(minOf(w, h) * 0.22f)
    val outerPath = buildChamferPath(0f, 0f, w, h, cut)

    // Soft chamfered multi-layer drop shadow (conforms strictly to plate silhouette, zero rectangle box)
    for (step in 4 downTo 1) {
        val spread = (step * 2.5f).dp.toPx()
        val dropY = (step * 2.8f).dp.toPx()
        val shadowPath = buildChamferPath(
            left = -spread * 0.35f,
            top = dropY * 0.45f,
            right = w + spread * 0.35f,
            bottom = h + dropY,
            cut = cut
        )
        drawPath(
            path = shadowPath,
            color = Color.Black.copy(alpha = 0.13f)
        )
    }

    // High-opacity deep midnight carbon-navy fill (~95-97% opaque)
    val topSurface = lerp(Color(0xFF121D30), accent, 0.09f).copy(alpha = 0.95f)
    val midSurface = Color(0xFF0A1220).copy(alpha = 0.96f)
    val bottomSurface = Color(0xFF060B16).copy(alpha = 0.97f)

    drawPath(
        path = outerPath,
        brush = Brush.verticalGradient(
            0f to topSurface,
            0.46f to midSurface,
            1f to bottomSurface
        )
    )

    // Soft top-center luminous sheen clipped cleanly inside the chamfered plate
    clipPath(outerPath) {
        val sheenRadius = (w * 0.48f).coerceAtLeast(1f)
        drawCircle(
            brush = Brush.radialGradient(
                0f to accent.copy(alpha = if (firstVisit) 0.20f else 0.16f),
                1f to Color.Transparent,
                center = Offset(w * 0.5f, 0f),
                radius = sheenRadius
            ),
            radius = sheenRadius,
            center = Offset(w * 0.5f, 0f)
        )
    }

    // Outer chamfer border + delicate inner bevel border
    drawPath(
        path = outerPath,
        color = accent.copy(alpha = 0.50f),
        style = Stroke(width = 1.4.dp.toPx())
    )
    val inset = 5.dp.toPx()
    val innerPath = buildChamferPath(
        left = inset,
        top = inset,
        right = w - inset,
        bottom = h - inset,
        cut = (cut - 3.dp.toPx()).coerceAtLeast(2.dp.toPx())
    )
    drawPath(
        path = innerPath,
        color = accent.copy(alpha = 0.16f),
        style = Stroke(width = 1.dp.toPx())
    )

    // Precision bright shoulder accents at the four chamfer vertices
    val tickLen = 14.dp.toPx()
    val tickStroke = 2.dp.toPx()
    val tickColor = brightAccent.copy(alpha = 0.88f)
    drawLine(tickColor, Offset(cut, 0f), Offset(cut + tickLen, 0f), tickStroke, StrokeCap.Round)
    drawLine(tickColor, Offset(w - cut - tickLen, 0f), Offset(w - cut, 0f), tickStroke, StrokeCap.Round)
    drawLine(tickColor, Offset(cut, h), Offset(cut + tickLen, h), tickStroke, StrokeCap.Round)
    drawLine(tickColor, Offset(w - cut - tickLen, h), Offset(w - cut, h), tickStroke, StrokeCap.Round)

    // Animated luminous top & bottom horizon hairlines expanding outward from center
    if (railProgress > 0.01f) {
        val cx = w * 0.5f
        val topMaxHalf = (w * 0.5f - cut - 4.dp.toPx()).coerceAtLeast(1f)
        val topHalf = topMaxHalf * railProgress
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    accent.copy(alpha = 0.88f),
                    Color.White.copy(alpha = 0.96f),
                    accent.copy(alpha = 0.88f),
                    Color.Transparent
                ),
                startX = cx - topHalf,
                endX = cx + topHalf
            ),
            start = Offset(cx - topHalf, 0f),
            end = Offset(cx + topHalf, 0f),
            strokeWidth = 2.2.dp.toPx(),
            cap = StrokeCap.Round
        )

        val botMaxHalf = (w * 0.5f - cut - 24.dp.toPx()).coerceAtLeast(1f)
        val botHalf = botMaxHalf * railProgress
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    accent.copy(alpha = 0.70f),
                    Color.Transparent
                ),
                startX = cx - botHalf,
                endX = cx + botHalf
            ),
            start = Offset(cx - botHalf, h),
            end = Offset(cx + botHalf, h),
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // Top 4-point star-compass crest straddling the upper rail
    val crestScale = (railProgress * 1.25f).coerceIn(0f, 1f)
    if (crestScale > 0.01f) {
        val cx = w * 0.5f
        val cy = 0f
        val diamondR = 11.dp.toPx() * crestScale
        val diamondPath = Path().apply {
            moveTo(cx, cy - diamondR)
            lineTo(cx + diamondR, cy)
            lineTo(cx, cy + diamondR)
            lineTo(cx - diamondR, cy)
            close()
        }
        drawPath(diamondPath, color = Color(0xFC09111E))
        drawPath(diamondPath, color = accent.copy(alpha = 0.92f), style = Stroke(width = 1.5.dp.toPx()))

        val starOut = 6.8.dp.toPx() * crestScale
        val starIn = starOut * 0.30f
        val starPath = Path().apply {
            moveTo(cx, cy - starOut)
            lineTo(cx + starIn, cy - starIn)
            lineTo(cx + starOut, cy)
            lineTo(cx + starIn, cy + starIn)
            lineTo(cx, cy + starOut)
            lineTo(cx - starIn, cy + starIn)
            lineTo(cx - starOut, cy)
            lineTo(cx - starIn, cy - starIn)
            close()
        }
        drawPath(starPath, color = brightAccent)
    }
}

private fun buildChamferPath(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    cut: Float
): Path = Path().apply {
    moveTo(left + cut, top)
    lineTo(right - cut, top)
    lineTo(right, top + cut)
    lineTo(right, bottom - cut)
    lineTo(right - cut, bottom)
    lineTo(left + cut, bottom)
    lineTo(left, bottom - cut)
    lineTo(left, top + cut)
    close()
}
