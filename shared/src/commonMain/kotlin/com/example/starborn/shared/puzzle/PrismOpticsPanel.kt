package com.example.starborn.shared.puzzle

import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.ui.geometry.Offset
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
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val PrismGold = Color(0xFFFFDA8A)
private val PrismCyan = Color(0xFF7FE6FF)
private val PrismViolet = Color(0xFFCC93FF)
private val PrismGreen = Color(0xFF8BE6AC)
private val PrismCoral = Color(0xFFFF977D)

@Composable
fun PrismOpticsPanel(
    dials: List<SignalDial>,
    onChange: (String, Float) -> Unit,
    onCapture: () -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
    focusedRow: Int = -1,
    feedbackOverride: String? = null,
    onCue: (PuzzleCueKind, Float) -> Unit = { _, _ -> }
) {
    val optics = PrismOptics(dials)

    var prevMatchedCount by remember {
        mutableStateOf(listOf(optics.angle.matched, optics.focus.matched, optics.glow.matched).count { it })
    }
    val currentMatchedCount = listOf(optics.angle.matched, optics.focus.matched, optics.glow.matched).count { it }
    LaunchedEffect(currentMatchedCount) {
        if (currentMatchedCount > prevMatchedCount) {
            onCue(PuzzleCueKind.STAGE_LOCK, 1.05f + currentMatchedCount * 0.08f)
        }
        prevMatchedCount = currentMatchedCount
    }

    val lastInts = remember {
        mutableStateMapOf(
            "angle" to optics.angle.value.roundToInt(),
            "freq" to optics.focus.value.roundToInt(),
            "lux" to optics.glow.value.roundToInt()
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

    val infinite = rememberInfiniteTransition(label = "prism_optics_pulse")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "prism_beam_pulse"
    )
    val shimmer = if (reducedMotion) 0.5f else pulse

    Surface(
        modifier = modifier.testTag("prism-optics-panel"),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF071620),
        contentColor = Color(0xFFE5F1F3),
        border = BorderStroke(1.dp, (if (optics.ready) PrismGreen else PrismCyan).copy(alpha = 0.38f))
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
                    "The beam moves across the iris. Its edges spread or cross. The receiver records the light that gets through.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFC9E2EA)
                )

                var hint by remember { mutableStateOf(false) }
                TextButton(onClick = { hint = !hint }, modifier = Modifier.testTag("prism-hint")) {
                    Text(if (hint) "Hide hint" else "Hint", color = PrismGold)
                }
                if (hint) Text(
                    optics.hint,
                    color = Color.White, style = MaterialTheme.typography.bodySmall
                )
                // Aethel Sanctuary Crystal Refractometer Viewport
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF041018),
                    border = BorderStroke(1.2.dp, if (optics.ready) PrismGreen.copy(alpha = 0.78f) else PrismCyan.copy(alpha = 0.42f))
                ) {
                    Canvas(
                        Modifier
                            .fillMaxWidth()
                            .height(114.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .semantics { contentDescription = optics.feedback }
                    ) {
                        drawInstrumentViewport(
                            topColor = Color(0xFF041018),
                            bottomColor = Color(0xFF092230),
                            accentColor = PrismCyan,
                            gridCols = 8,
                            gridRows = 4,
                            locked = optics.ready
                        )

                        val emitter = Offset(0f, size.height * 0.78f)
                        val prism = Offset(size.width * 0.22f, size.height * 0.72f)
                        val receiver = Offset(size.width * 0.76f, size.height * 0.28f)
                        val hit = Offset(
                            (receiver.x + optics.aimOffset * size.width * 0.62f).coerceIn(18.dp.toPx(), size.width - 18.dp.toPx()),
                            receiver.y
                        )
                        val coreColor = when (optics.glowState) {
                            1 -> PrismCoral
                            0 -> PrismGreen
                            else -> Color(0xFF6BA697)
                        }

                        // Incoming raw Sanctuary carrier beam into crystal
                        drawGlowingLine(
                            color = PrismGold.copy(alpha = 0.85f),
                            start = emitter,
                            end = prism,
                            coreWidthPx = 2.4.dp.toPx(),
                            glowAlpha = 0.22f
                        )

                        // Concentric Sanctuary Iris Aperture at receiver
                        val irisOuter = 20.dp.toPx()
                        val irisInner = 12.dp.toPx()
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    (if (optics.ready) PrismGreen else PrismCyan).copy(alpha = 0.24f),
                                    Color.Transparent
                                ),
                                center = receiver,
                                radius = irisOuter * 1.6f
                            ),
                            radius = irisOuter * 1.6f,
                            center = receiver
                        )
                        drawCircle(
                            color = (if (optics.angle.matched) PrismGreen else PrismCyan).copy(alpha = 0.45f),
                            radius = irisOuter,
                            center = receiver,
                            style = Stroke(1.3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f)))
                        )
                        drawCircle(
                            color = if (optics.ready) PrismGreen else Color(0xFFB9F7FF),
                            radius = irisInner,
                            center = receiver,
                            style = Stroke(2.2.dp.toPx())
                        )
                        // Cardinal reticle blades on the iris
                        for (k in 0..3) {
                            val ang = k * (PI / 2.0)
                            val p0 = receiver + Offset((cos(ang) * (irisInner + 2.dp.toPx())).toFloat(), (sin(ang) * (irisInner + 2.dp.toPx())).toFloat())
                            val p1 = receiver + Offset((cos(ang) * (irisOuter + 3.dp.toPx())).toFloat(), (sin(ang) * (irisOuter + 3.dp.toPx())).toFloat())
                            drawLine(
                                color = if (optics.angle.matched) PrismGreen else PrismCyan.copy(alpha = 0.7f),
                                start = p0,
                                end = p1,
                                strokeWidth = 1.6.dp.toPx()
                            )
                        }

                        // Spectral dispersion fan & caustic wedge: under-focused (< 0) spreads wide; over-focused (> 0) crosses focal X
                        val spread = optics.fringe * size.height * 0.42f
                        if (spread > 0.6f) {
                            if (optics.signedFringe < 0f) {
                                val upper = hit - Offset(0f, spread)
                                val lower = hit + Offset(0f, spread)
                                val wedge = Path().apply {
                                    moveTo(prism.x, prism.y)
                                    lineTo(upper.x, upper.y)
                                    lineTo(lower.x, lower.y)
                                    close()
                                }
                                drawPath(
                                    path = wedge,
                                    brush = Brush.linearGradient(
                                        colors = listOf(PrismCyan.copy(alpha = 0.16f), PrismViolet.copy(alpha = 0.16f)),
                                        start = upper,
                                        end = lower
                                    )
                                )
                                drawGlowingLine(PrismViolet, prism, lower, 2.0.dp.toPx(), 0.24f)
                                drawGlowingLine(PrismCyan, prism, upper, 2.0.dp.toPx(), 0.24f)
                            } else {
                                val focalCross = Offset(
                                    prism.x + (hit.x - prism.x) * 0.52f,
                                    prism.y + (hit.y - prism.y) * 0.52f
                                )
                                drawGlowingLine(PrismViolet, prism + Offset(0f, -5.dp.toPx()), focalCross, 2.0.dp.toPx(), 0.22f)
                                drawGlowingLine(PrismViolet, focalCross, hit + Offset(0f, spread), 2.0.dp.toPx(), 0.22f)
                                drawGlowingLine(PrismCyan, prism + Offset(0f, 5.dp.toPx()), focalCross, 2.0.dp.toPx(), 0.22f)
                                drawGlowingLine(PrismCyan, focalCross, hit - Offset(0f, spread), 2.0.dp.toPx(), 0.22f)
                                drawGlowingNode(Color.White, 3.5.dp.toPx(), focalCross, 0.35f)
                            }
                        }

                        // Core refracted beam
                        val beamWidth = when (optics.glowState) {
                            -1 -> 2.0.dp.toPx()
                            0 -> (3.6f + shimmer * 0.8f).dp.toPx()
                            else -> (5.8f + shimmer * 1.2f).dp.toPx()
                        }
                        val dashEffect = if (optics.glowState == -1) {
                            PathEffect.dashPathEffect(floatArrayOf(10f, 7f), phase = if (reducedMotion) 0f else -shimmer * 17f)
                        } else null
                        drawGlowingLine(
                            color = coreColor,
                            start = prism,
                            end = hit,
                            coreWidthPx = beamWidth,
                            glowAlpha = if (optics.glowState == -1) 0.14f else 0.34f,
                            pathEffect = dashEffect
                        )

                        // Hit focal bloom / overload flare
                        when (optics.glowState) {
                            -1 -> drawGlowingNode(coreColor, 3.8.dp.toPx(), hit, 0.18f)
                            0 -> drawGlowingNode(coreColor, (6.2f + shimmer * 1.2f).dp.toPx(), hit, 0.38f)
                            else -> {
                                val flareRadius = (20f + shimmer * 3f).dp.toPx()
                                drawCircle(PrismCoral.copy(alpha = 0.35f), flareRadius, hit, style = Stroke(1.8.dp.toPx()))
                                for (i in 0 until 8) {
                                    val a = i * (PI / 4.0)
                                    val inner = hit + Offset((cos(a) * 9.dp.toPx()).toFloat(), (sin(a) * 9.dp.toPx()).toFloat())
                                    val outer = hit + Offset((cos(a) * (18f + shimmer * 4f).dp.toPx()).toFloat(), (sin(a) * (18f + shimmer * 4f).dp.toPx()).toFloat())
                                    drawLine(PrismCoral, inner, outer, 1.8.dp.toPx())
                                }
                                drawGlowingNode(PrismCoral, 7.5.dp.toPx(), hit, 0.40f)
                            }
                        }

                        // Faceted Hexagonal Aethel Crystal Prism
                        val crystalR = 16.dp.toPx()
                        val crystalPath = Path().apply {
                            for (v in 0 until 6) {
                                val ang = -PI / 2.0 + v * (PI / 3.0) + (optics.angle.value - 90f) * 0.004
                                val vx = prism.x + (cos(ang) * crystalR).toFloat()
                                val vy = prism.y + (sin(ang) * crystalR).toFloat()
                                if (v == 0) moveTo(vx, vy) else lineTo(vx, vy)
                            }
                            close()
                        }
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(PrismGold.copy(alpha = 0.34f + shimmer * 0.12f), Color.Transparent),
                                center = prism,
                                radius = crystalR * 1.9f
                            ),
                            radius = crystalR * 1.9f,
                            center = prism
                        )
                        drawPath(
                            path = crystalPath,
                            brush = Brush.linearGradient(
                                listOf(PrismGold, PrismCyan.copy(alpha = 0.85f)),
                                start = prism - Offset(crystalR, crystalR),
                                end = prism + Offset(crystalR, crystalR)
                            )
                        )
                        drawPath(crystalPath, Color.White.copy(alpha = 0.78f), style = Stroke(1.5.dp.toPx()))
                        drawGlowingNode(PrismGold, 4.dp.toPx(), prism, 0.25f)
                    }
                }

                feedbackOverride?.takeIf { it.isNotBlank() }?.let {
                    DiagnosticReadoutStrip(text = it, accent = PrismCoral, isError = true)
                }
                DiagnosticReadoutStrip(
                    text = optics.feedback,
                    accent = PrismCyan,
                    isLocked = optics.ready
                )

                val rows = listOf(
                    Triple(optics.angle, "Refraction", "°"),
                    Triple(optics.focus, "Crystal spacing", " kHz"),
                    Triple(optics.glow, "Glow", "%")
                )
                rows.forEachIndexed { idx, (dial, label, unit) ->
                    val isFocused = focusedRow == idx
                    val rowColor = if (dial.matched) PrismGreen else if (isFocused) PrismCyan else PrismGold
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isFocused) Modifier
                                    .border(1.2.dp, PrismCyan.copy(alpha = 0.78f), RoundedCornerShape(10.dp))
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
                                label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (dial.matched) PrismGreen else Color(0xFFE5F1F3)
                            )
                            InstrumentReadoutPill(
                                text = "${dial.value.roundToInt()}$unit · ${optics.axisStatus(dial.id)}",
                                color = rowColor,
                                locked = dial.matched,
                                modifier = Modifier.testTag("prism-readout-${dial.id}")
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
                                modifier = Modifier.size(width = 38.dp, height = 36.dp).testTag("prism-dec-${dial.id}")
                            ) { updateDial(dial, dial.value - 1f) }
                            CalibratedSliderHousing(
                                value = dial.value,
                                valueRange = dial.min..dial.max,
                                accentColor = if (dial.matched) PrismGreen else PrismCyan,
                                thumbColor = if (dial.matched) PrismGreen else PrismGold,
                                controlDescription = "$label control",
                                modifier = Modifier.weight(1f),
                                onValueChange = { updateDial(dial, it.roundToInt().toFloat()) }
                            )
                            MachinedStepButton(
                                symbol = "+",
                                accent = rowColor,
                                enabled = dial.value < dial.max,
                                contentDesc = "Increase $label",
                                modifier = Modifier.size(width = 38.dp, height = 36.dp).testTag("prism-inc-${dial.id}")
                            ) { updateDial(dial, dial.value + 1f) }
                        }
                    }
                }
            }
            Button(
                onClick = {
                    onCue(PuzzleCueKind.SUBMIT_SUCCESS, 1.32f)
                    onCapture()
                },
                enabled = optics.ready,
                modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp).testTag("prism-capture"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrismGold,
                    contentColor = Color(0xFF081923),
                    disabledContainerColor = Color(0xFF132633),
                    disabledContentColor = Color(0xFF698594)
                )
            ) {
                Text("Capture light", fontWeight = FontWeight.Bold)
            }
        }
    }
}
