package com.example.starborn.ui.arcade

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.Flow

enum class ArcadeKeyAction {
    UP,
    DOWN,
    LEFT,
    RIGHT,
    PRIMARY,
    SECONDARY,
    LANE_1,
    LANE_2,
    LANE_3,
    LANE_4,
    CONFIRM,
    PAUSE,
    BACK
}

data class ArcadeKeyEvent(
    val action: ArcadeKeyAction,
    val pressed: Boolean
)

/**
 * Shared upright Astra Arcade Cabinet frame used by all 6 cabinets on Android & Desktop.
 * - Constrains wide Desktop monitors to a true upright 2:3/3:4 arcade bezel (`maxWidth = 520.dp`)
 *   so portrait backdrops and world coordinates never stretch 3.6× horizontally.
 * - Guarantees visible `PAUSE` + `LEAVE CABINET` controls on every platform.
 * - Fixes Back/Esc handling so pressing Back/Esc on Tutorial or Game Over exits immediately.
 */
@Composable
fun ArcadeCabinetScaffold(
    cabinetNumber: String,
    title: String,
    subtitle: String,
    accent: Color,
    marqueeBg: Color,
    cabinetBg: Color,
    roomBg: Color,
    statusMessage: String,
    isFailure: Boolean,
    desktopHint: String,
    keyEvents: Flow<ArcadeKeyEvent>? = null,
    onKeyEvent: ((ArcadeKeyEvent) -> Unit)? = null,
    onPauseClick: () -> Unit,
    onLeaveClick: () -> Unit,
    telemetrySection: @Composable () -> Unit,
    viewportSection: @Composable BoxScope.() -> Unit,
    controlsSection: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val latestKeyHandler by rememberUpdatedState(onKeyEvent)
    if (keyEvents != null) {
        LaunchedEffect(keyEvents) {
            keyEvents.collect { ev ->
                latestKeyHandler?.invoke(ev)
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    listOf(marqueeBg.copy(alpha = 0.45f), roomBg, Color(0xFF030508))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        val isWideViewport = maxWidth >= 660.dp

        Column(
            modifier = Modifier
                .then(
                    if (isWideViewport) {
                        Modifier
                            .widthIn(max = 520.dp)
                            .fillMaxWidth()
                            .fillMaxHeight()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    } else {
                        Modifier
                            .fillMaxSize()
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                    }
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Illuminated Cabinet Marquee
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(marqueeBg, RoundedCornerShape(9.dp))
                    .border(1.75.dp, accent.copy(alpha = 0.72f), RoundedCornerShape(9.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    color = accent,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    fontSize = if (isWideViewport) 21.sp else 19.sp,
                    letterSpacing = 1.8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$subtitle // CABINET $cabinetNumber",
                    color = Color(0xFFFFE7B0).copy(alpha = 0.88f),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.5.sp,
                    letterSpacing = 1.0.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            telemetrySection()

            // Upright CRT Bezel & Clipped Viewport
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(cabinetBg, RoundedCornerShape(13.dp))
                    .border(1.75.dp, accent.copy(alpha = 0.36f), RoundedCornerShape(13.dp))
                    .padding(7.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .clipToBounds(),
                contentAlignment = Alignment.Center,
                content = viewportSection
            )

            // Live Diagnostic Status Lamp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0A0F14), RoundedCornerShape(5.dp))
                    .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(5.dp))
                    .padding(horizontal = 8.dp, vertical = 3.5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.5.dp)
                        .clip(CircleShape)
                        .background(if (isFailure) Color(0xFFFF5252) else accent)
                )
                Text(
                    text = statusMessage,
                    color = if (isFailure) Color(0xFFFF9A90) else Color(0xFFFFE7B0),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            controlsSection()

            if (isWideViewport && desktopHint.isNotBlank()) {
                Text(
                    text = desktopHint,
                    color = Color.White.copy(alpha = 0.48f),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Always-present Service Bar on BOTH Android & Desktop
            Row(
                modifier = Modifier.fillMaxWidth(0.92f),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ArcadeServiceButton(
                    text = "PAUSE",
                    accent = accent,
                    onClick = onPauseClick,
                    modifier = Modifier.weight(1f)
                )
                ArcadeServiceButton(
                    text = "LEAVE CABINET",
                    accent = Color(0xFFFF8A7A),
                    onClick = onLeaveClick,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun ArcadeServiceButton(
    text: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF0B1118),
            contentColor = accent.copy(alpha = 0.92f)
        ),
        shape = RoundedCornerShape(6.dp),
        modifier = modifier
            .height(31.dp)
            .border(1.dp, accent.copy(alpha = 0.38f), RoundedCornerShape(6.dp))
            .pointerHoverIcon(PointerIcon.Hand),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
    ) {
        Text(
            text = text,
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            maxLines = 1
        )
    }
}

@Composable
fun ArcadeCabinetOverlayCard(
    title: String,
    lines: List<String>,
    accent: Color,
    primaryAction: String,
    onPrimaryAction: () -> Unit,
    secondaryAction: String = "LEAVE CABINET",
    onSecondaryAction: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xEB070C12),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.82f)),
        shadowElevation = 14.dp,
        modifier = Modifier
            .padding(14.dp)
            .widthIn(max = 360.dp)
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                color = accent,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                fontSize = 15.sp,
                letterSpacing = 1.1.sp,
                textAlign = TextAlign.Center
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                lines.forEach { line ->
                    val isHighlight = line.startsWith("+") || line.contains("UNLOCKED") || line.contains("REWARD")
                    Text(
                        text = line,
                        color = if (isHighlight) Color(0xFFFFD54F) else Color(0xFFE0ECF5),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = if (isHighlight) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Button(
                onClick = onPrimaryAction,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = Color(0xFF040A10)
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .pointerHoverIcon(PointerIcon.Hand)
            ) {
                Text(
                    text = primaryAction,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp,
                    letterSpacing = 1.sp
                )
            }
            OutlinedButton(
                onClick = onSecondaryAction,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(35.dp)
                    .pointerHoverIcon(PointerIcon.Hand)
            ) {
                Text(
                    text = secondaryAction,
                    color = Color.White.copy(alpha = 0.85f),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                    letterSpacing = 0.8.sp
                )
            }
        }
    }
}

@Composable
fun ArcadeScoreBar(
    accent: Color,
    cells: List<Triple<String, String, Color>>,
    trailingContent: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0B1219), RoundedCornerShape(7.dp))
            .border(1.dp, accent.copy(alpha = 0.30f), RoundedCornerShape(7.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        cells.forEachIndexed { idx, (label, value, tint) ->
            val isPrimaryScore = idx <= 1
            Column(
                modifier = (if (isPrimaryScore) Modifier.weight(1f) else Modifier.widthIn(min = 46.dp))
                    .background(Color(0xFF060A0F), RoundedCornerShape(4.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 5.dp, vertical = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = label,
                    color = Color.White.copy(alpha = 0.56f),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 7.sp,
                    maxLines = 1
                )
                Text(
                    text = value,
                    color = tint,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isPrimaryScore) 12.5.sp else 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
        }
        trailingContent?.invoke()
    }
}

enum class ArcadePipKind { HEART, SHIELD, CRUCIBLE, BOLT }

@Composable
fun ArcadePipCell(
    label: String,
    count: Int,
    maxCount: Int = 3,
    kind: ArcadePipKind,
    tint: Color
) {
    Column(
        modifier = Modifier
            .background(Color(0xFF060A0F), RoundedCornerShape(4.dp))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.56f),
            fontFamily = FontFamily.Monospace,
            fontSize = 7.sp,
            maxLines = 1
        )
        Row(
            modifier = Modifier.height(15.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val slots = maxOf(maxCount, count)
            for (i in 0 until slots) {
                val active = i < count
                Canvas(modifier = Modifier.size(10.dp)) {
                    val w = size.width
                    val h = size.height
                    val c = if (active) tint else Color.White.copy(alpha = 0.14f)
                    when (kind) {
                        ArcadePipKind.HEART -> {
                            val p = Path().apply {
                                moveTo(w * 0.5f, h * 0.90f)
                                lineTo(w * 0.08f, h * 0.44f)
                                lineTo(w * 0.26f, h * 0.14f)
                                lineTo(w * 0.5f, h * 0.34f)
                                lineTo(w * 0.74f, h * 0.14f)
                                lineTo(w * 0.92f, h * 0.44f)
                                close()
                            }
                            drawPath(p, c)
                        }
                        ArcadePipKind.SHIELD -> {
                            val p = Path().apply {
                                moveTo(w * 0.5f, h * 0.08f)
                                lineTo(w * 0.90f, h * 0.86f)
                                lineTo(w * 0.5f, h * 0.68f)
                                lineTo(w * 0.10f, h * 0.86f)
                                close()
                            }
                            drawPath(p, c)
                        }
                        ArcadePipKind.CRUCIBLE -> {
                            val p = Path().apply {
                                moveTo(w * 0.10f, h * 0.22f)
                                lineTo(w * 0.90f, h * 0.22f)
                                lineTo(w * 0.72f, h * 0.88f)
                                lineTo(w * 0.28f, h * 0.88f)
                                close()
                            }
                            drawPath(p, c)
                        }
                        ArcadePipKind.BOLT -> {
                            val p = Path().apply {
                                moveTo(w * 0.62f, h * 0.05f)
                                lineTo(w * 0.20f, h * 0.54f)
                                lineTo(w * 0.50f, h * 0.54f)
                                lineTo(w * 0.36f, h * 0.95f)
                                lineTo(w * 0.80f, h * 0.44f)
                                lineTo(w * 0.52f, h * 0.44f)
                                close()
                            }
                            drawPath(p, c)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Cancellation-safe hold/press arcade hardware button (`try / finally` prevents stuck movement).
 */
@Composable
fun ArcadeHoldButton(
    glyph: String,
    subLabel: String? = null,
    width: Dp,
    height: Dp,
    accent: Color,
    containerColor: Color,
    pressed: Boolean,
    enabled: Boolean = true,
    testTag: String,
    onHeldChange: (Boolean) -> Unit
) {
    val latestOnHeld by rememberUpdatedState(onHeldChange)
    Box(
        modifier = Modifier
            .size(width = width, height = height)
            .graphicsLayer {
                scaleX = if (pressed) 0.93f else 1f
                scaleY = if (pressed) 0.93f else 1f
            }
            .clip(RoundedCornerShape(9.dp))
            .background(if (pressed) accent.copy(alpha = 0.35f) else containerColor)
            .border(
                width = if (pressed) 2.dp else 1.5.dp,
                color = if (!enabled) Color.White.copy(alpha = 0.14f) else if (pressed) accent else accent.copy(alpha = 0.55f),
                shape = RoundedCornerShape(9.dp)
            )
            .pointerHoverIcon(PointerIcon.Hand)
            .then(
                if (enabled) {
                    Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            latestOnHeld(true)
                            try {
                                waitForUpOrCancellation()
                            } finally {
                                latestOnHeld(false)
                            }
                        }
                    }
                } else Modifier
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = glyph,
                color = if (enabled) Color.White else Color.White.copy(alpha = 0.35f),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                fontSize = if (subLabel != null) 13.sp else 15.sp
            )
            if (subLabel != null) {
                Text(
                    text = subLabel,
                    color = if (enabled) accent else Color.White.copy(alpha = 0.30f),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.5.sp
                )
            }
        }
    }
}

/**
 * Full-height CRT scanlines & subtle phosphor vignette (never cuts off at 360dp).
 */
fun DrawScope.drawArcadeCrtOverlay(reducedFlashes: Boolean) {
    val step = 5.dp.toPx().coerceAtLeast(3f)
    val alpha = if (reducedFlashes) 0.07f else 0.17f
    var y = 0f
    while (y < size.height) {
        drawLine(
            color = Color.Black.copy(alpha = alpha),
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1f
        )
        y += step
    }
    drawRect(
        brush = Brush.radialGradient(
            0.0f to Color.Transparent,
            0.76f to Color.Transparent,
            1.0f to Color.Black.copy(alpha = 0.42f),
            center = Offset(size.width * 0.5f, size.height * 0.5f),
            radius = maxOf(size.width, size.height) * 0.70f
        )
    )
}
