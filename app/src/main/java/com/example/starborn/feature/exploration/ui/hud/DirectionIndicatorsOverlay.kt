package com.example.starborn.feature.exploration.ui.hud

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import kotlinx.coroutines.delay
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.feature.exploration.viewmodel.DirectionIndicatorStatus
import com.example.starborn.feature.exploration.viewmodel.DirectionIndicatorUi
import java.util.Locale

private val ExitUnexploredAccent = Color(0xFF7BE4FF)
private val ExitExploredAccent = Color(0xFF9AB6D2)
private val ExitEnemyAccent = Color(0xFFFF6B6B)
private val ExitThreatAccent = Color(0xFFFFA857)
private val ExitLockedAccent = Color(0xFFE6C07B)

@Composable
fun DirectionIndicatorsOverlay(
    indicators: Map<String, DirectionIndicatorUi>,
    onTravel: (String) -> Unit,
    modifier: Modifier = Modifier,
    roomKey: Any? = null,
    topClearance: Dp = 112.dp,
    bottomClearance: Dp = 0.dp,
    showWestLamp: Boolean = false,
    enabled: Boolean = true,
    visible: Boolean = true,
    reducedMotion: Boolean = false
) {
    // Freeze the outgoing room's capsules and clearance while fading out so tapping an exit
    // never snap-swaps to the destination room's labels mid-fade-out.
    var renderedIndicators by remember { mutableStateOf(indicators) }
    var renderedTopClearance by remember { mutableStateOf(topClearance) }
    var renderedShowWestLamp by remember { mutableStateOf(showWestLamp) }
    if (visible) {
        renderedIndicators = indicators
        renderedTopClearance = topClearance
        renderedShowWestLamp = showWestLamp
    }

    val showOverlay = visible && indicators.isNotEmpty()
    val enterDuration = if (reducedMotion) 0 else 260
    val exitDuration = if (reducedMotion) 0 else 140

    // Peek destination labels briefly on room entry / overlay reveal, then smoothly collapse
    // into compact edge emblems so the painted room background can breathe.
    var labelsExpanded by remember(roomKey) { mutableStateOf(true) }
    LaunchedEffect(roomKey, showOverlay) {
        if (showOverlay) {
            labelsExpanded = true
            delay(2200L)
            labelsExpanded = false
        }
    }

    Box(modifier.padding(top = renderedTopClearance, bottom = bottomClearance)) {
        AnimatedVisibility(
            visible = showOverlay,
            enter = fadeIn(tween(durationMillis = enterDuration, easing = LinearOutSlowInEasing)),
            exit = fadeOut(tween(durationMillis = exitDuration, easing = FastOutLinearInEasing)),
            modifier = Modifier.fillMaxSize()
        ) {
            if (renderedIndicators.isEmpty()) return@AnimatedVisibility
            Box(Modifier.fillMaxSize()) {
                renderedIndicators.values.forEach { indicator ->
                    val direction = indicator.direction.lowercase(Locale.getDefault())
                    key(direction, indicator.destinationTitle, indicator.status) {
                    val (alignment, edgePadding) = when (direction) {
                        "north" -> Alignment.TopCenter to PaddingValues(top = 4.dp)
                        "south" -> Alignment.BottomCenter to PaddingValues(bottom = 4.dp)
                        "east" -> Alignment.CenterEnd to PaddingValues(end = 4.dp)
                        "west" -> Alignment.CenterStart to PaddingValues(start = 4.dp)
                        "northeast" -> Alignment.TopEnd to PaddingValues(top = 4.dp, end = 4.dp)
                        "southeast" -> Alignment.BottomEnd to PaddingValues(bottom = 4.dp, end = 4.dp)
                        "southwest" -> Alignment.BottomStart to PaddingValues(bottom = 4.dp, start = 4.dp)
                        "northwest" -> Alignment.TopStart to PaddingValues(top = 4.dp, start = 4.dp)
                        else -> Alignment.Center to PaddingValues(0.dp)
                    }

                    val status = indicator.status
                    val isExplored = status == DirectionIndicatorStatus.EXPLORED
                    val isHighPriority = status == DirectionIndicatorStatus.UNEXPLORED ||
                        status == DirectionIndicatorStatus.ENEMY ||
                        status == DirectionIndicatorStatus.NEARBY_THREAT
                    val pulse = if (!reducedMotion && isHighPriority) {
                        val loop = rememberInfiniteTransition(label = "dirPulse-$direction")
                        loop.animateFloat(
                            initialValue = 0f,
                            targetValue = 1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(
                                    durationMillis = if (status == DirectionIndicatorStatus.ENEMY) 950 else 1550,
                                    easing = FastOutSlowInEasing
                                ),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "pulse-$direction"
                        ).value
                    } else 0.5f

                    val accent = when (status) {
                        DirectionIndicatorStatus.UNEXPLORED -> ExitUnexploredAccent
                        DirectionIndicatorStatus.EXPLORED -> ExitExploredAccent
                        DirectionIndicatorStatus.LOCKED -> ExitLockedAccent
                        DirectionIndicatorStatus.ENEMY -> ExitEnemyAccent
                        DirectionIndicatorStatus.NEARBY_THREAT -> ExitThreatAccent
                    }

                    val canTravel = status == DirectionIndicatorStatus.UNEXPLORED ||
                        status == DirectionIndicatorStatus.EXPLORED ||
                        status == DirectionIndicatorStatus.LOCKED ||
                        status == DirectionIndicatorStatus.ENEMY ||
                        status == DirectionIndicatorStatus.NEARBY_THREAT
                    val interactive = canTravel && enabled && visible
                    val destination = indicator.destinationTitle?.takeIf { it.isNotBlank() }
                    val actionLabel = when (status) {
                        DirectionIndicatorStatus.UNEXPLORED -> if (destination != null) "Travel $direction to $destination" else "Travel $direction"
                        DirectionIndicatorStatus.EXPLORED -> if (destination != null) "Travel $direction to $destination" else "Travel $direction"
                        DirectionIndicatorStatus.LOCKED -> if (destination != null) "$direction exit to $destination locked" else "$direction exit locked"
                        DirectionIndicatorStatus.ENEMY -> if (destination != null) "$direction exit to $destination blocked by enemy" else "$direction exit blocked by enemy"
                        DirectionIndicatorStatus.NEARBY_THREAT -> if (destination != null) "Threat nearby $direction toward $destination" else "Threat nearby in $direction direction"
                    }

                    val iconOnRight = direction == "east" || direction == "northeast" || direction == "southeast"
                    val maxLabelWidth = when (direction) {
                        "north", "south" -> 148.dp
                        "east", "west" -> 118.dp
                        else -> 104.dp
                    }

                    // Keep symmetric 48dp touch envelope so E/W remain mathematically centered between N/S.
                    Box(
                        modifier = Modifier
                            .align(alignment)
                            .padding(edgePadding)
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .clearAndSetSemantics {
                                testTagsAsResourceId = true
                                testTag = when (status) {
                                    DirectionIndicatorStatus.UNEXPLORED, DirectionIndicatorStatus.EXPLORED -> "travel-$direction"
                                    DirectionIndicatorStatus.ENEMY -> "travel-blocked-enemy-$direction"
                                    DirectionIndicatorStatus.LOCKED -> "travel-locked-$direction"
                                    DirectionIndicatorStatus.NEARBY_THREAT -> "travel-threat-$direction"
                                }
                                contentDescription = if (renderedShowWestLamp && direction == "west") "$actionLabel · Jed’s lamp" else actionLabel
                                if (interactive) {
                                    onClick(label = actionLabel) {
                                        onTravel(indicator.direction)
                                        true
                                    }
                                }
                            }
                            .clickable(
                                enabled = interactive,
                                onClick = { onTravel(indicator.direction) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        CarbonRelicExitCapsule(
                            direction = direction,
                            status = status,
                            destination = destination,
                            accent = accent,
                            explored = isExplored,
                            highPriority = isHighPriority,
                            pulse = pulse,
                            iconOnRight = iconOnRight,
                            maxLabelWidth = maxLabelWidth,
                            showLabel = labelsExpanded,
                            reducedMotion = reducedMotion
                        )
                    }
                    }
                }
            }
        }
    }
}

@Composable
private fun CarbonRelicExitCapsule(
    direction: String,
    status: DirectionIndicatorStatus,
    destination: String?,
    accent: Color,
    explored: Boolean,
    highPriority: Boolean,
    pulse: Float,
    iconOnRight: Boolean,
    maxLabelWidth: Dp,
    showLabel: Boolean,
    reducedMotion: Boolean
) {
    val capsuleHeight = 36.dp
    val labelVisible = showLabel && destination != null
    val animMs = if (reducedMotion) 0 else 260
    val startPad by animateDpAsState(
        targetValue = if (!labelVisible) 5.dp else if (iconOnRight) 11.dp else 7.dp,
        animationSpec = tween(durationMillis = animMs, easing = FastOutSlowInEasing),
        label = "exitStartPad"
    )
    val endPad by animateDpAsState(
        targetValue = if (!labelVisible) 5.dp else if (iconOnRight) 7.dp else 11.dp,
        animationSpec = tween(durationMillis = animMs, easing = FastOutSlowInEasing),
        label = "exitEndPad"
    )
    val restingAlpha by animateFloatAsState(
        targetValue = if (!labelVisible && explored) 0.78f else if (!labelVisible) 0.90f else 1f,
        animationSpec = tween(durationMillis = animMs, easing = FastOutSlowInEasing),
        label = "exitAlpha"
    )
    val collapseAlignment = when {
        iconOnRight -> Alignment.End
        direction == "west" || direction == "northwest" || direction == "southwest" -> Alignment.Start
        else -> Alignment.CenterHorizontally
    }

    Row(
        modifier = Modifier
            .alpha(restingAlpha)
            .height(capsuleHeight)
            .drawBehind {
                val corner = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                val w = size.width
                val h = size.height

                // Soft grounding drop shadow for bright rooms (The Source, Upper City, etc.)
                drawRoundRect(
                    color = Color(0x7802060C),
                    topLeft = Offset(-1.dp.toPx(), 1.8.dp.toPx()),
                    size = Size(w + 2.dp.toPx(), h + 1.5.dp.toPx()),
                    cornerRadius = CornerRadius(11.dp.toPx(), 11.dp.toPx())
                )

                // Calm breathing outer aura on unexplored / threat / enemy exits
                if (highPriority) {
                    val glowAlpha = if (status == DirectionIndicatorStatus.ENEMY) {
                        0.12f + 0.14f * pulse
                    } else {
                        0.09f + 0.11f * pulse
                    }
                    val expand = 3.dp.toPx()
                    drawRoundRect(
                        color = accent.copy(alpha = glowAlpha),
                        topLeft = Offset(-expand, -expand),
                        size = Size(w + expand * 2f, h + expand * 2f),
                        cornerRadius = CornerRadius(13.dp.toPx(), 13.dp.toPx())
                    )
                }

                // Translucent Carbon obsidian vertical gradient fill so room art breathes softly behind edges
                val topFill = if (explored) {
                    Color(0xC8131E30)
                } else {
                    lerp(Color(0xD4162236), accent, 0.14f)
                }
                val botFill = Color(0xDC08101C)
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(topFill, botFill)),
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = corner
                )

                // Top specular Carbon rim
                val rimPad = 9.dp.toPx().coerceAtMost(w * 0.28f)
                val rimPeak = if (explored) 0.48f else (0.76f + 0.18f * pulse)
                drawLine(
                    brush = Brush.horizontalGradient(
                        0f to Color.Transparent,
                        0.5f to accent.copy(alpha = rimPeak),
                        1f to Color.Transparent
                    ),
                    start = Offset(rimPad, 1.dp.toPx()),
                    end = Offset(w - rimPad, 1.dp.toPx()),
                    strokeWidth = 1.4.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Outer border
                drawRoundRect(
                    color = accent.copy(alpha = if (explored) 0.50f else (0.76f + 0.16f * pulse)),
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = corner,
                    style = Stroke(width = (if (explored) 1.dp else 1.3.dp).toPx())
                )

                // Micro directional accent bar hugging the travel edge
                val barColor = accent.copy(alpha = if (explored) 0.62f else 0.94f)
                when (direction) {
                    "west", "northwest", "southwest" -> {
                        val barH = (h - 16.dp.toPx()).coerceAtLeast(8.dp.toPx())
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(2.4.dp.toPx(), (h - barH) / 2f),
                            size = Size(2.4.dp.toPx(), barH),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }
                    "east", "northeast", "southeast" -> {
                        val barH = (h - 16.dp.toPx()).coerceAtLeast(8.dp.toPx())
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(w - 4.8.dp.toPx(), (h - barH) / 2f),
                            size = Size(2.4.dp.toPx(), barH),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }
                    "north" -> {
                        val barW = minOf(30.dp.toPx(), w * 0.36f)
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset((w - barW) / 2f, 2.2.dp.toPx()),
                            size = Size(barW, 2.2.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }
                    "south" -> {
                        val barW = minOf(30.dp.toPx(), w * 0.36f)
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset((w - barW) / 2f, h - 4.4.dp.toPx()),
                            size = Size(barW, 2.2.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }
                }

                // Outward directional pointer tick on the travel edge (gives clear direction even on Locked / Enemy)
                val tipSize = 4.dp.toPx()
                val tipColor = accent.copy(alpha = if (explored) 0.68f else 0.95f)
                val tipPath = Path().apply {
                    when (direction) {
                        "north" -> {
                            moveTo(w / 2f, -tipSize - 0.5.dp.toPx())
                            lineTo(w / 2f + tipSize, -0.4.dp.toPx())
                            lineTo(w / 2f - tipSize, -0.4.dp.toPx())
                        }
                        "south" -> {
                            moveTo(w / 2f, h + tipSize + 0.5.dp.toPx())
                            lineTo(w / 2f + tipSize, h + 0.4.dp.toPx())
                            lineTo(w / 2f - tipSize, h + 0.4.dp.toPx())
                        }
                        "west", "northwest", "southwest" -> {
                            moveTo(-tipSize - 0.5.dp.toPx(), h / 2f)
                            lineTo(-0.4.dp.toPx(), h / 2f - tipSize)
                            lineTo(-0.4.dp.toPx(), h / 2f + tipSize)
                        }
                        "east", "northeast", "southeast" -> {
                            moveTo(w + tipSize + 0.5.dp.toPx(), h / 2f)
                            lineTo(w + 0.4.dp.toPx(), h / 2f - tipSize)
                            lineTo(w + 0.4.dp.toPx(), h / 2f + tipSize)
                        }
                    }
                    close()
                }
                drawPath(tipPath, color = tipColor)
            }
            .padding(start = startPad, end = endPad),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (iconOnRight && destination != null) {
            AnimatedVisibility(
                visible = showLabel,
                enter = expandHorizontally(
                    animationSpec = tween(durationMillis = animMs, easing = LinearOutSlowInEasing),
                    expandFrom = collapseAlignment
                ) + fadeIn(tween(durationMillis = animMs)),
                exit = shrinkHorizontally(
                    animationSpec = tween(durationMillis = animMs, easing = FastOutSlowInEasing),
                    shrinkTowards = collapseAlignment
                ) + fadeOut(tween(durationMillis = (animMs * 0.7f).toInt()))
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CapsuleDestinationText(destination, explored, maxLabelWidth)
                    Spacer(Modifier.width(7.dp))
                }
            }
        }
        MiniRelicDiamondEmblem(
            direction = direction,
            status = status,
            accent = accent,
            explored = explored,
            pulse = pulse
        )
        if (!iconOnRight && destination != null) {
            AnimatedVisibility(
                visible = showLabel,
                enter = expandHorizontally(
                    animationSpec = tween(durationMillis = animMs, easing = LinearOutSlowInEasing),
                    expandFrom = collapseAlignment
                ) + fadeIn(tween(durationMillis = animMs)),
                exit = shrinkHorizontally(
                    animationSpec = tween(durationMillis = animMs, easing = FastOutSlowInEasing),
                    shrinkTowards = collapseAlignment
                ) + fadeOut(tween(durationMillis = (animMs * 0.7f).toInt()))
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.width(7.dp))
                    CapsuleDestinationText(destination, explored, maxLabelWidth)
                }
            }
        }
    }
}

@Composable
private fun CapsuleDestinationText(
    destination: String,
    explored: Boolean,
    maxWidth: Dp
) {
    Text(
        text = destination,
        color = if (explored) Color(0xFFD8E6F4) else Color.White,
        style = MaterialTheme.typography.labelMedium.copy(
            fontSize = 11.5.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.2.sp
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.widthIn(max = maxWidth)
    )
}

@Composable
private fun MiniRelicDiamondEmblem(
    direction: String,
    status: DirectionIndicatorStatus,
    accent: Color,
    explored: Boolean,
    pulse: Float
) {
    Canvas(modifier = Modifier.size(26.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.49f
        val diamond = beveledDiamondPath(cx, cy, r)

        // Beveled Carbon diamond fill
        val topFill = lerp(Color(0xF51A2840), accent, if (explored) 0.08f else 0.22f)
        val botFill = Color(0xF809111E)
        drawPath(
            path = diamond,
            brush = Brush.verticalGradient(
                colors = listOf(topFill, botFill),
                startY = cy - r,
                endY = cy + r
            )
        )
        drawPath(
            path = diamond,
            color = accent.copy(alpha = if (explored) 0.65f else (0.85f + 0.15f * pulse)),
            style = Stroke(width = (if (explored) 1.dp else 1.25.dp).toPx())
        )

        // Glyph inside diamond
        when (status) {
            DirectionIndicatorStatus.UNEXPLORED, DirectionIndicatorStatus.EXPLORED -> {
                val angle = directionAngle(direction)
                val nudgePx = if (!explored) (pulse - 0.5f) * 1.8.dp.toPx() else 0f
                rotate(degrees = angle, pivot = Offset(cx, cy)) {
                    translate(top = -nudgePx) {
                        val tipY = cy - r * 0.44f
                        val wingY = cy + r * 0.34f
                        val notchY = cy + r * 0.12f
                        val wingX = r * 0.44f
                        val chev = Path().apply {
                            moveTo(cx, tipY)
                            lineTo(cx + wingX, wingY)
                            lineTo(cx, notchY)
                            lineTo(cx - wingX, wingY)
                            close()
                        }
                        if (explored) {
                            drawPath(chev, color = accent.copy(alpha = 0.28f))
                            drawPath(
                                chev,
                                color = accent.copy(alpha = 0.92f),
                                style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        } else {
                            drawPath(chev, color = accent)
                            drawPath(
                                chev,
                                color = Color.White.copy(alpha = 0.78f),
                                style = Stroke(width = 0.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                    }
                }
            }
            DirectionIndicatorStatus.ENEMY, DirectionIndicatorStatus.NEARBY_THREAT -> {
                // Always upright "!" regardless of exit direction
                drawCircle(
                    color = accent.copy(alpha = 0.22f + 0.14f * pulse),
                    radius = r * 0.56f,
                    center = Offset(cx, cy)
                )
                val barW = 2.4.dp.toPx()
                val barH = 6.2.dp.toPx()
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(cx - barW / 2f, cy - 4.8.dp.toPx()),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                )
                drawCircle(
                    color = Color.White,
                    radius = 1.45.dp.toPx(),
                    center = Offset(cx, cy + 3.6.dp.toPx())
                )
            }
            DirectionIndicatorStatus.LOCKED -> {
                // Crisp upright padlock
                val bodyW = 9.2.dp.toPx()
                val bodyH = 6.8.dp.toPx()
                val bodyTop = cy - 0.8.dp.toPx()
                val shackleW = 6.2.dp.toPx()
                val shackleH = 6.2.dp.toPx()
                drawArc(
                    color = accent,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx - shackleW / 2f, bodyTop - shackleH * 0.56f),
                    size = Size(shackleW, shackleH),
                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                )
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(cx - bodyW / 2f, bodyTop),
                    size = Size(bodyW, bodyH),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
                drawCircle(
                    color = Color(0xFF09111E),
                    radius = 1.25.dp.toPx(),
                    center = Offset(cx, bodyTop + bodyH * 0.42f)
                )
                drawLine(
                    color = Color(0xFF09111E),
                    start = Offset(cx, bodyTop + bodyH * 0.42f),
                    end = Offset(cx, bodyTop + bodyH * 0.78f),
                    strokeWidth = 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

private fun beveledDiamondPath(cx: Float, cy: Float, r: Float): Path {
    val c = r * 0.24f
    return Path().apply {
        moveTo(cx - c, cy - r + c)
        lineTo(cx, cy - r)
        lineTo(cx + c, cy - r + c)
        lineTo(cx + r - c, cy - c)
        lineTo(cx + r, cy)
        lineTo(cx + r - c, cy + c)
        lineTo(cx + c, cy + r - c)
        lineTo(cx, cy + r)
        lineTo(cx - c, cy + r - c)
        lineTo(cx - r + c, cy + c)
        lineTo(cx - r, cy)
        lineTo(cx - r + c, cy - c)
        close()
    }
}

private fun directionAngle(direction: String): Float = when (direction.lowercase(Locale.getDefault())) {
    "northeast" -> 45f
    "east" -> 90f
    "southeast" -> 135f
    "south" -> 180f
    "southwest" -> 225f
    "west" -> 270f
    "northwest" -> 315f
    else -> 0f
}
