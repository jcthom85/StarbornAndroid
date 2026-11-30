package com.example.starborn.shared.puzzle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

private val safeguards = listOf("Coolant spray", "Pressure vent", "Belt advance")
private val phaseTelemetry = mapOf(
    "heat" to ("Phase I · 940°C Thermal Surge" to 0.88f),
    "pressure" to ("Phase II · 210 PSI Seal Lock" to 0.78f),
    "quiet" to ("Phase III · 0 kN Retract Gap" to 0.22f)
)

@Composable
fun HazardCyclePanel(
    prompt: String,
    dials: List<SignalDial>,
    feedback: String?,
    onChange: (String, Float) -> Unit,
    modifier: Modifier = Modifier,
    focusedRow: Int = -1,
    onCue: (PuzzleCueKind, Float) -> Unit = { _, _ -> },
    simulationProgress: Float = -1f,
    reducedMotion: Boolean = false
) {
    val amber = Color(0xFFFFC47C)
    val magma = Color(0xFFFF7E47)
    val cyan = Color(0xFF7FE6FF)
    val green = Color(0xFFA1ECC5)
    val coral = Color(0xFFFF9A84)
    val surface = Color(0xFF1F1713)
    val isSimulating = simulationProgress in 0f..1f

    Column(
        modifier
            .fillMaxWidth()
            .heightIn(max = 540.dp)
            .verticalScroll(rememberScrollState())
            .testTag("forge-hazard-panel"),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        DiagnosticReadoutStrip(
            text = when {
                isSimulating -> "Cycling recorded Forge phases against armed chamber safeguards..."
                feedback != null -> feedback
                else -> prompt
            },
            accent = amber,
            isError = feedback != null
        )

        // 3-Bay Industrial Forge Chamber Telemetry Viewport
        Surface(
            color = Color(0xFF120C09),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.2.dp, amber.copy(alpha = 0.52f))
        ) {
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .testTag("forge-cycle-canvas")
            ) {
                drawInstrumentViewport(
                    topColor = Color(0xFF160E0A),
                    bottomColor = Color(0xFF26160E),
                    accentColor = amber,
                    gridCols = 6,
                    gridRows = 4
                )

                val segW = size.width / dials.size.coerceAtLeast(1)
                val pad = 10.dp.toPx()

                // Redline hazard threshold across chamber bays
                val redlineY = size.height * 0.26f
                drawLine(
                    color = coral.copy(alpha = 0.45f),
                    start = Offset(0f, redlineY),
                    end = Offset(size.width, redlineY),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))
                )

                dials.forEachIndexed { idx, dial ->
                    val x0 = idx * segW
                    val bayW = (segW - pad * 2f).coerceAtLeast(8f)
                    val bx = x0 + pad
                    val load = phaseTelemetry[dial.id]?.second ?: 0.5f
                    val bayColor = when {
                        feedback != null && !dial.matched -> coral
                        feedback != null && dial.matched -> green
                        idx == 0 -> magma
                        idx == 1 -> cyan
                        else -> amber
                    }

                    if (idx > 0) {
                        drawLine(amber.copy(alpha = 0.28f), Offset(x0, 6.dp.toPx()), Offset(x0, size.height - 6.dp.toPx()), 1.2.dp.toPx())
                    }

                    when (idx) {
                        0 -> {
                            // Bay I: 940°C Thermal Surge — rising dual-peak plasma flame envelope
                            val flame = Path().apply {
                                moveTo(bx, size.height - 6.dp.toPx())
                                for (s in 0..24) {
                                    val t = s / 24f
                                    val px = bx + bayW * t
                                    val crest = sin(t * PI).toFloat() * (0.78f + 0.22f * sin(t * 5.0 * PI).toFloat())
                                    val py = size.height - 6.dp.toPx() - (size.height * load * 0.82f * crest)
                                    lineTo(px, py)
                                }
                                lineTo(bx + bayW, size.height - 6.dp.toPx())
                                close()
                            }
                            drawPath(
                                path = flame,
                                brush = Brush.verticalGradient(
                                    listOf(bayColor.copy(alpha = 0.55f), bayColor.copy(alpha = 0.08f))
                                )
                            )
                            val crestLine = Path().apply {
                                for (s in 0..24) {
                                    val t = s / 24f
                                    val px = bx + bayW * t
                                    val crest = sin(t * PI).toFloat() * (0.78f + 0.22f * sin(t * 5.0 * PI).toFloat())
                                    val py = size.height - 6.dp.toPx() - (size.height * load * 0.82f * crest)
                                    if (s == 0) moveTo(px, py) else lineTo(px, py)
                                }
                            }
                            drawGlowingPath(crestLine, bayColor, 2.0.dp.toPx(), 0.28f)
                        }
                        1 -> {
                            // Bay II: 210 PSI Seal Lock — 4 pressurized pneumatic manifold columns + seal cap
                            val cols = 4
                            val colGap = 4.dp.toPx()
                            val colW = ((bayW - colGap * (cols - 1)) / cols).coerceAtLeast(4f)
                            val barH = size.height * load * 0.76f
                            for (c in 0 until cols) {
                                val cx = bx + c * (colW + colGap)
                                val topY = size.height - 6.dp.toPx() - barH * (if (c == 1 || c == 2) 1f else 0.86f)
                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        listOf(bayColor.copy(alpha = 0.65f), bayColor.copy(alpha = 0.14f))
                                    ),
                                    topLeft = Offset(cx, topY),
                                    size = Size(colW, size.height - 6.dp.toPx() - topY),
                                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                                )
                                drawRoundRect(
                                    color = bayColor,
                                    topLeft = Offset(cx, topY),
                                    size = Size(colW, size.height - 6.dp.toPx() - topY),
                                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                                    style = Stroke(1.3.dp.toPx())
                                )
                            }
                        }
                        else -> {
                            // Bay III: 0 kN Retract Gap — raised hammer block + open low transit corridor
                            val upperBlockH = size.height * 0.24f
                            drawRoundRect(
                                color = bayColor.copy(alpha = 0.22f),
                                topLeft = Offset(bx + bayW * 0.12f, 8.dp.toPx()),
                                size = Size(bayW * 0.76f, upperBlockH),
                                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                            )
                            drawRoundRect(
                                color = bayColor.copy(alpha = 0.75f),
                                topLeft = Offset(bx + bayW * 0.12f, 8.dp.toPx()),
                                size = Size(bayW * 0.76f, upperBlockH),
                                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                                style = Stroke(1.4.dp.toPx())
                            )
                            // Open belt lane arrow at bottom
                            val laneY = size.height - 14.dp.toPx()
                            drawGlowingLine(bayColor, Offset(bx, laneY), Offset(bx + bayW, laneY), 2.2.dp.toPx(), 0.26f)
                            drawLine(bayColor, Offset(bx + bayW - 7.dp.toPx(), laneY - 4.dp.toPx()), Offset(bx + bayW, laneY), 1.8.dp.toPx())
                            drawLine(bayColor, Offset(bx + bayW - 7.dp.toPx(), laneY + 4.dp.toPx()), Offset(bx + bayW, laneY), 1.8.dp.toPx())
                        }
                    }
                }

                if (isSimulating) {
                    val px = size.width * simulationProgress.coerceIn(0f, 1f)
                    drawRect(
                        brush = Brush.horizontalGradient(
                            listOf(Color.Transparent, cyan.copy(alpha = 0.28f)),
                            startX = (px - 28.dp.toPx()).coerceAtLeast(0f),
                            endX = px
                        ),
                        topLeft = Offset((px - 28.dp.toPx()).coerceAtLeast(0f), 0f),
                        size = Size(28.dp.toPx(), size.height)
                    )
                    drawGlowingLine(cyan, Offset(px, 0f), Offset(px, size.height), 2.5.dp.toPx(), 0.40f)
                }
            }
        }

        dials.forEachIndexed { index, dial ->
            val selected = dial.value.toInt()
            val issue = feedback != null && !dial.matched
            val ready = feedback != null && dial.matched
            val isFocused = focusedRow == index
            val activeSweep = isSimulating && ((simulationProgress * dials.size).toInt().coerceIn(0, dials.lastIndex) == index)
            val signal = when {
                activeSweep -> cyan
                issue -> coral
                ready -> green
                isFocused -> cyan
                else -> amber
            }
            val headerLabel = phaseTelemetry[dial.id]?.first
                ?: "Phase ${index + 1} · ${dial.id.replaceFirstChar { it.uppercaseChar() }}"

            Surface(
                Modifier.fillMaxWidth().testTag("forge-beat-${dial.id}"),
                shape = RoundedCornerShape(12.dp),
                color = surface,
                contentColor = Color(0xFFF8E6D7),
                border = BorderStroke(
                    if (isFocused || activeSweep) 1.6.dp else 1.dp,
                    signal.copy(alpha = if (isFocused || activeSweep) 0.92f else 0.48f)
                )
            ) {
                Column(
                    Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(headerLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = signal)
                        if (feedback != null) {
                            InstrumentReadoutPill(
                                text = if (issue) "Check this beat" else "Safeguard accepted",
                                color = signal,
                                locked = ready
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        safeguards.forEachIndexed { option, label ->
                            InstrumentChoiceTile(
                                label = label,
                                selected = selected == option,
                                ink = signal,
                                surface = Color(0xFF140F0C),
                                modifier = Modifier.weight(1f).testTag("forge-tile-${dial.id}-$option")
                            ) {
                                onCue(PuzzleCueKind.DIAL_TICK, dialPitch(option.toFloat(), 0f, 2f))
                                onChange(dial.id, option.toFloat())
                            }
                        }
                    }
                }
            }
        }
    }
}
