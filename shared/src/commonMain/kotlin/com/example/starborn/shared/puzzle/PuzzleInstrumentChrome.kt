package com.example.starborn.shared.puzzle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * Shared diegetic sci-fi instrumentation drawing & control primitives for Starborn's
 * 7 calibration terminals (oscilloscopes, crystal refractometers, foundry schematics,
 * orbital astrolabes, and the Source choral stave).
 */
internal fun DrawScope.drawInstrumentViewport(
    topColor: Color,
    bottomColor: Color,
    accentColor: Color,
    gridCols: Int = 8,
    gridRows: Int = 4,
    locked: Boolean = false
) {
    // 1. Deep recessed glass gradient fill
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(topColor, bottomColor)
        )
    )

    // 2. Subtle radial phosphor/backlight glow at viewport center
    val glowHue = if (locked) Color(0xFF8BE6AC) else accentColor
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                glowHue.copy(alpha = if (locked) 0.16f else 0.10f),
                Color.Transparent
            ),
            center = Offset(size.width * 0.5f, size.height * 0.5f),
            radius = size.maxDimension * 0.62f
        )
    )

    // 3. Calibrated graticule grid + center reticle ticks
    if (gridCols > 1) {
        for (c in 1 until gridCols) {
            val x = size.width * c / gridCols.toFloat()
            val isMid = c * 2 == gridCols
            drawLine(
                color = accentColor.copy(alpha = if (isMid) 0.14f else 0.06f),
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 1.dp.toPx()
            )
        }
    }
    if (gridRows > 1) {
        for (r in 1 until gridRows) {
            val y = size.height * r / gridRows.toFloat()
            val isMid = r * 2 == gridRows
            drawLine(
                color = accentColor.copy(alpha = if (isMid) 0.15f else 0.06f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx()
            )
        }
    }

    // 4. Fine CRT / optical scanlines
    val scanStep = 4.dp.toPx().coerceAtLeast(2f)
    var sy = scanStep
    while (sy < size.height) {
        drawLine(
            color = Color.Black.copy(alpha = 0.16f),
            start = Offset(0f, sy),
            end = Offset(size.width, sy),
            strokeWidth = 1f
        )
        sy += scanStep
    }

    // 5. Angled top-left curved glass reflection sheen
    val sheen = Path().apply {
        moveTo(0f, 0f)
        lineTo(size.width * 0.42f, 0f)
        lineTo(size.width * 0.18f, size.height * 0.48f)
        lineTo(0f, size.height * 0.48f)
        close()
    }
    drawPath(
        path = sheen,
        brush = Brush.linearGradient(
            colors = listOf(Color.White.copy(alpha = 0.045f), Color.Transparent),
            start = Offset.Zero,
            end = Offset(size.width * 0.35f, size.height * 0.45f)
        )
    )

    // 6. Recessed top shadow + machined corner fiducial L-brackets
    drawLine(
        color = Color.Black.copy(alpha = 0.45f),
        start = Offset(0f, 1.dp.toPx()),
        end = Offset(size.width, 1.dp.toPx()),
        strokeWidth = 2.dp.toPx()
    )
    val bracketLen = 8.dp.toPx()
    val inset = 4.dp.toPx()
    val bracketStroke = 1.4.dp.toPx()
    val fiducialColor = glowHue.copy(alpha = 0.55f)
    // Top-left
    drawLine(fiducialColor, Offset(inset, inset), Offset(inset + bracketLen, inset), bracketStroke)
    drawLine(fiducialColor, Offset(inset, inset), Offset(inset, inset + bracketLen), bracketStroke)
    // Top-right
    drawLine(fiducialColor, Offset(size.width - inset - bracketLen, inset), Offset(size.width - inset, inset), bracketStroke)
    drawLine(fiducialColor, Offset(size.width - inset, inset), Offset(size.width - inset, inset + bracketLen), bracketStroke)
    // Bottom-left
    drawLine(fiducialColor, Offset(inset, size.height - inset), Offset(inset + bracketLen, size.height - inset), bracketStroke)
    drawLine(fiducialColor, Offset(inset, size.height - inset - bracketLen), Offset(inset, size.height - inset), bracketStroke)
    // Bottom-right
    drawLine(fiducialColor, Offset(size.width - inset - bracketLen, size.height - inset), Offset(size.width - inset, size.height - inset), bracketStroke)
    drawLine(fiducialColor, Offset(size.width - inset, size.height - inset - bracketLen), Offset(size.width - inset, size.height - inset), bracketStroke)
}

internal fun DrawScope.drawGlowingPath(
    path: Path,
    color: Color,
    coreWidthPx: Float,
    glowAlpha: Float = 0.26f,
    pathEffect: PathEffect? = null
) {
    drawPath(
        path = path,
        color = color.copy(alpha = glowAlpha * 0.5f),
        style = Stroke(width = coreWidthPx * 3.6f, cap = StrokeCap.Round, pathEffect = pathEffect)
    )
    drawPath(
        path = path,
        color = color.copy(alpha = glowAlpha),
        style = Stroke(width = coreWidthPx * 2.0f, cap = StrokeCap.Round, pathEffect = pathEffect)
    )
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = coreWidthPx, cap = StrokeCap.Round, pathEffect = pathEffect)
    )
    drawPath(
        path = path,
        color = Color.White.copy(alpha = 0.48f),
        style = Stroke(width = (coreWidthPx * 0.36f).coerceAtLeast(1f), cap = StrokeCap.Round, pathEffect = pathEffect)
    )
}

internal fun DrawScope.drawGlowingLine(
    color: Color,
    start: Offset,
    end: Offset,
    coreWidthPx: Float,
    glowAlpha: Float = 0.28f,
    pathEffect: PathEffect? = null
) {
    drawLine(
        color = color.copy(alpha = glowAlpha * 0.5f),
        start = start,
        end = end,
        strokeWidth = coreWidthPx * 3.4f,
        cap = StrokeCap.Round,
        pathEffect = pathEffect
    )
    drawLine(
        color = color.copy(alpha = glowAlpha),
        start = start,
        end = end,
        strokeWidth = coreWidthPx * 1.9f,
        cap = StrokeCap.Round,
        pathEffect = pathEffect
    )
    drawLine(
        color = color,
        start = start,
        end = end,
        strokeWidth = coreWidthPx,
        cap = StrokeCap.Round,
        pathEffect = pathEffect
    )
}

internal fun DrawScope.drawGlowingNode(
    color: Color,
    radiusPx: Float,
    center: Offset,
    glowAlpha: Float = 0.30f
) {
    drawCircle(color.copy(alpha = glowAlpha * 0.55f), radiusPx * 2.4f, center)
    drawCircle(color.copy(alpha = glowAlpha), radiusPx * 1.55f, center)
    drawCircle(color, radiusPx, center)
    drawCircle(Color.White.copy(alpha = 0.72f), (radiusPx * 0.42f).coerceAtLeast(1.5f), center)
}

@Composable
internal fun InstrumentReadoutPill(
    text: String,
    color: Color,
    locked: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = Color(0xFF040911),
        border = BorderStroke(1.dp, color.copy(alpha = if (locked) 0.85f else 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (locked) Color(0xFF8BE6AC) else color)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}

@Composable
internal fun MachinedStepButton(
    symbol: String,
    accent: Color,
    enabled: Boolean,
    contentDesc: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.semantics { contentDescription = contentDesc },
        shape = RoundedCornerShape(8.dp),
        color = if (enabled) Color(0xFF101C28) else Color(0xFF091018),
        contentColor = if (enabled) accent else accent.copy(alpha = 0.32f),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(
                    accent.copy(alpha = if (enabled) 0.65f else 0.18f),
                    accent.copy(alpha = if (enabled) 0.25f else 0.08f)
                )
            )
        )
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Text(
                text = symbol,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black
            )
        }
    }
}

@Composable
internal fun CalibratedSliderHousing(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accentColor: Color,
    thumbColor: Color,
    controlDescription: String,
    modifier: Modifier = Modifier,
    onValueChange: (Float) -> Unit
) {
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF060D16))
            .border(1.dp, accentColor.copy(alpha = 0.28f), RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val midY = size.height * 0.5f
            val padX = 10.dp.toPx()
            val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
            // Graduated scale ticks along top and bottom of fader slot
            val tickCount = 20
            for (t in 0..tickCount) {
                val tx = padX + usableW * (t / tickCount.toFloat())
                val major = t % 5 == 0
                val tickLen = if (major) 5.dp.toPx() else 2.8.dp.toPx()
                val alpha = if (t / tickCount.toFloat() <= fraction) 0.55f else 0.20f
                drawLine(
                    color = accentColor.copy(alpha = alpha),
                    start = Offset(tx, 2.dp.toPx()),
                    end = Offset(tx, 2.dp.toPx() + tickLen),
                    strokeWidth = if (major) 1.3.dp.toPx() else 1f
                )
                drawLine(
                    color = accentColor.copy(alpha = alpha * 0.8f),
                    start = Offset(tx, size.height - 2.dp.toPx() - tickLen),
                    end = Offset(tx, size.height - 2.dp.toPx()),
                    strokeWidth = if (major) 1.3.dp.toPx() else 1f
                )
            }
            // Recessed slot groove
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.65f),
                topLeft = Offset(padX, midY - 3.dp.toPx()),
                size = Size(usableW, 6.dp.toPx()),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .semantics { contentDescription = controlDescription },
            colors = SliderDefaults.colors(
                thumbColor = thumbColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = accentColor.copy(alpha = 0.16f)
            )
        )
    }
}

@Composable
internal fun DiagnosticReadoutStrip(
    text: String,
    accent: Color,
    isError: Boolean = false,
    isLocked: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tone = when {
        isError -> Color(0xFFFF8F7A)
        isLocked -> Color(0xFF8BE6AC)
        else -> accent
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = tone.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, tone.copy(alpha = 0.38f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(18.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(tone)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = if (isError || isLocked) tone else Color(0xFFECF4F8)
            )
        }
    }
}

@Composable
internal fun InstrumentChoiceTile(
    label: String,
    selected: Boolean,
    ink: Color,
    surface: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val bgBrush = if (selected) {
        Brush.verticalGradient(
            listOf(
                ink.copy(alpha = 0.30f),
                surface.copy(alpha = 0.95f)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.04f),
                surface
            )
        )
    }
    Surface(
        onClick = onClick,
        modifier = modifier.semantics {
            role = Role.RadioButton
            this.selected = selected
        },
        shape = RoundedCornerShape(9.dp),
        color = Color.Transparent,
        contentColor = if (selected) Color.White else ink.copy(alpha = 0.92f),
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = ink.copy(alpha = if (selected) 0.98f else 0.36f)
        )
    ) {
        Column(
            modifier = Modifier
                .background(bgBrush)
                .heightIn(min = 46.dp)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Tactile LED indicator bar at top of keycap
            Box(
                modifier = Modifier
                    .width(if (selected) 22.dp else 10.dp)
                    .height(2.5.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(if (selected) ink else ink.copy(alpha = 0.24f))
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                textAlign = TextAlign.Center,
                color = if (selected) ink else ink.copy(alpha = 0.88f)
            )
        }
    }
}
