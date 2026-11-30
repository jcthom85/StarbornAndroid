package com.example.starborn.shared.puzzle

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

private val ChronoGreen = Color(0xFF8BE6AC)
private val ChronoCyan = Color(0xFF7FE6FF)
private val ChronoViolet = Color(0xFFB39DFF)
private val ChronoGold = Color(0xFFFFDA8A)
private val ChronoCoral = Color(0xFFFF977D)

@Composable
fun ChronoCoilPanel(
    dials: List<SignalDial>,
    onChange: (String, Float) -> Unit,
    onLock: () -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
    focusedRow: Int = -1,
    feedbackOverride: String? = null,
    onCue: (PuzzleCueKind, Float) -> Unit = { _, _ -> }
) {
    val trace = ChronoCoilTrace(dials)

    var wasCarrierStable by remember { mutableStateOf(trace.carrierStable) }
    var wasGateLocked by remember { mutableStateOf(trace.dilation.matched) }
    LaunchedEffect(trace.carrierStable, trace.dilation.matched) {
        if (trace.carrierStable && !wasCarrierStable) {
            onCue(PuzzleCueKind.STAGE_LOCK, 1.15f)
        } else if (trace.dilation.matched && !wasGateLocked) {
            onCue(PuzzleCueKind.STAGE_LOCK, 1.25f)
        }
        wasCarrierStable = trace.carrierStable
        wasGateLocked = trace.dilation.matched
    }

    val lastInts = remember {
        mutableStateMapOf(
            "damping" to trace.damping.value.roundToInt(),
            "pitch" to trace.drift.value.roundToInt(),
            "dilation" to trace.dilation.value.roundToInt()
        )
    }
    fun updateDial(dial: SignalDial, next: Float) {
        val clamped = next.coerceIn(dial.min, dial.max)
        val rounded = clamped.roundToInt()
        if (lastInts[dial.id] != rounded) {
            lastInts[dial.id] = rounded
            onCue(PuzzleCueKind.DIAL_TICK, dialPitch(clamped, dial.min, dial.max))
        }
        onChange(dial.id, clamped)
    }

    val infinite = rememberInfiniteTransition(label = "chrono_coil_trace")
    val animatedPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "chrono_wave_phase"
    )
    val wavePhase = if (reducedMotion) 0f else animatedPhase

    Surface(
        modifier = modifier.testTag("chrono-coil-panel"),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF080F1E),
        contentColor = Color(0xFFE5F1F3),
        border = BorderStroke(1.dp, (if (trace.ready) ChronoGreen else ChronoViolet).copy(alpha = 0.40f))
    ) {
        Column(
            Modifier.fillMaxWidth().heightIn(max = 560.dp).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "Damping and carrier drift pull against each other—flatten the coupled trace inside the corridor, then align the return echo in the gate.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD0DCEB)
                )

                // Spire Tachyon Phase Stabilizer Viewport
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF050914),
                    border = BorderStroke(1.2.dp, if (trace.ready) ChronoGreen.copy(alpha = 0.78f) else ChronoViolet.copy(alpha = 0.45f))
                ) {
                    Canvas(
                        Modifier
                            .fillMaxWidth()
                            .height(116.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .semantics { contentDescription = trace.feedback }
                    ) {
                        drawInstrumentViewport(
                            topColor = Color(0xFF050914),
                            bottomColor = Color(0xFF0D172C),
                            accentColor = ChronoViolet,
                            gridCols = 10,
                            gridRows = 4,
                            locked = trace.ready
                        )

                        val midY = size.height * 0.5f
                        val corridorHalf = size.height * 0.15f
                        val corridorColor = if (trace.carrierStable) ChronoGreen else ChronoCyan

                        // Illuminated horizontal carrier containment corridor
                        drawRect(
                            brush = Brush.verticalGradient(
                                listOf(
                                    corridorColor.copy(alpha = 0.04f),
                                    corridorColor.copy(alpha = if (trace.carrierStable) 0.22f else 0.12f),
                                    corridorColor.copy(alpha = 0.04f)
                                ),
                                startY = midY - corridorHalf,
                                endY = midY + corridorHalf
                            ),
                            topLeft = Offset(0f, midY - corridorHalf),
                            size = Size(size.width, corridorHalf * 2f)
                        )
                        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 5f))
                        drawLine(corridorColor.copy(alpha = 0.45f), Offset(0f, midY - corridorHalf), Offset(size.width, midY - corridorHalf), 1.dp.toPx(), pathEffect = dash)
                        drawLine(corridorColor.copy(alpha = 0.45f), Offset(0f, midY + corridorHalf), Offset(size.width, midY + corridorHalf), 1.dp.toPx(), pathEffect = dash)

                        // Bracketed central Tachyon Phase Gate
                        val gateX = size.width * 0.5f
                        val gateHalf = size.width * 0.062f
                        val gateHue = if (trace.dilation.matched) ChronoGreen else ChronoGold
                        drawRoundRect(
                            color = gateHue.copy(alpha = if (trace.dilation.matched) 0.24f else 0.14f),
                            topLeft = Offset(gateX - gateHalf, 8.dp.toPx()),
                            size = Size(gateHalf * 2f, size.height - 16.dp.toPx()),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                        drawRoundRect(
                            color = gateHue.copy(alpha = 0.85f),
                            topLeft = Offset(gateX - gateHalf, 8.dp.toPx()),
                            size = Size(gateHalf * 2f, size.height - 16.dp.toPx()),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                            style = Stroke(1.6.dp.toPx())
                        )

                        // Live coupled carrier waveform with multi-pass phosphor bloom
                        val baselineY = midY - trace.effectiveDriftOffset * size.height * 0.36f
                        val amp = trace.jitter * size.height * 0.28f
                        val laminarRipple = if (trace.carrierStable && !reducedMotion) 2.4.dp.toPx() else 0f
                        val traceColor = when {
                            trace.carrierStable -> ChronoGreen
                            trace.jitter > 0.55f -> ChronoCoral
                            else -> ChronoCyan
                        }
                        val path = Path()
                        val steps = 84
                        for (i in 0..steps) {
                            val t = i.toFloat() / steps
                            val x = t * size.width
                            val y = if (trace.carrierStable) {
                                val calm = sin(t * 4.0 * PI + wavePhase.toDouble()) * laminarRipple
                                (midY + calm.toFloat()).coerceIn(6.dp.toPx(), size.height - 6.dp.toPx())
                            } else {
                                val harmonic = sin(t * 10.0 * PI + wavePhase.toDouble()) * 0.65 +
                                    sin(t * 23.0 * PI - wavePhase.toDouble() * 1.7) * 0.35
                                (baselineY + harmonic.toFloat() * amp).coerceIn(6.dp.toPx(), size.height - 6.dp.toPx())
                            }
                            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawGlowingPath(
                            path = path,
                            color = traceColor,
                            coreWidthPx = 2.4.dp.toPx(),
                            glowAlpha = if (trace.carrierStable) 0.36f else 0.26f
                        )

                        // Return echo pulse reticle (controlled by Phase Dilation)
                        val echoX = (gateX + trace.phaseOffset * size.width * 0.42f)
                            .coerceIn(12.dp.toPx(), size.width - 12.dp.toPx())
                        val echoY = (if (trace.carrierStable) midY else baselineY)
                            .coerceIn(14.dp.toPx(), size.height - 14.dp.toPx())
                        val echoColor = if (trace.dilation.matched) ChronoGreen else ChronoGold
                        drawGlowingLine(
                            color = echoColor.copy(alpha = 0.85f),
                            start = Offset(echoX, 10.dp.toPx()),
                            end = Offset(echoX, size.height - 10.dp.toPx()),
                            coreWidthPx = 1.8.dp.toPx(),
                            glowAlpha = 0.22f
                        )
                        drawCircle(echoColor.copy(alpha = 0.55f), 10.dp.toPx(), Offset(echoX, echoY), style = Stroke(1.4.dp.toPx()))
                        drawGlowingNode(echoColor, 5.5.dp.toPx(), Offset(echoX, echoY), 0.38f)
                    }
                }

                feedbackOverride?.takeIf { it.isNotBlank() }?.let {
                    DiagnosticReadoutStrip(text = it, accent = ChronoCoral, isError = true)
                }
                DiagnosticReadoutStrip(
                    text = trace.feedback,
                    accent = ChronoCyan,
                    isLocked = trace.ready
                )

                val controls = listOf(
                    Triple(trace.damping, "Flux Damping", "%"),
                    Triple(trace.drift, "Carrier Drift", " kHz"),
                    Triple(trace.dilation, "Phase Dilation", "°")
                )
                controls.forEachIndexed { idx, (dial, label, unit) ->
                    val dialLocked = if (dial.id == "dilation") dial.matched else trace.carrierStable
                    val isFocused = focusedRow == idx
                    val stepAmount = if (dial.id == "dilation") 2f else 1f
                    val rowColor = if (dialLocked) ChronoGreen else if (isFocused) ChronoCyan else ChronoGold
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isFocused) Modifier
                                    .border(1.2.dp, ChronoCyan.copy(alpha = 0.78f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                else Modifier
                            ),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (dial.id == "dilation") label else "$label (coupled)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (dialLocked) ChronoGreen else Color(0xFFE5F1F3)
                            )
                            InstrumentReadoutPill(
                                text = "${dial.value.roundToInt()}$unit",
                                color = rowColor,
                                locked = dialLocked,
                                modifier = Modifier.testTag("chrono-readout-${dial.id}")
                            )
                        }
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MachinedStepButton(
                                symbol = "−",
                                accent = rowColor,
                                enabled = dial.value > dial.min,
                                contentDesc = "Decrease $label",
                                modifier = Modifier.size(width = 38.dp, height = 36.dp).testTag("chrono-dec-${dial.id}")
                            ) { updateDial(dial, dial.value - stepAmount) }
                            CalibratedSliderHousing(
                                value = dial.value,
                                valueRange = dial.min..dial.max,
                                accentColor = if (dialLocked) ChronoGreen else ChronoCyan,
                                thumbColor = if (dialLocked) ChronoGreen else ChronoGold,
                                controlDescription = "$label control",
                                modifier = Modifier.weight(1f),
                                onValueChange = { updateDial(dial, it.roundToInt().toFloat()) }
                            )
                            MachinedStepButton(
                                symbol = "+",
                                accent = rowColor,
                                enabled = dial.value < dial.max,
                                contentDesc = "Increase $label",
                                modifier = Modifier.size(width = 38.dp, height = 36.dp).testTag("chrono-inc-${dial.id}")
                            ) { updateDial(dial, dial.value + stepAmount) }
                        }
                    }
                }
            }
            Button(
                onClick = {
                    onCue(PuzzleCueKind.SUBMIT_SUCCESS, 1.35f)
                    onLock()
                },
                enabled = trace.ready,
                modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp).testTag("chrono-lock"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ChronoGreen,
                    contentColor = Color(0xFF0A1220),
                    disabledContainerColor = Color(0xFF151E33),
                    disabledContentColor = Color(0xFF6E7F9E)
                )
            ) {
                Text("Lock tachyon phase", fontWeight = FontWeight.Bold)
            }
        }
    }
}
