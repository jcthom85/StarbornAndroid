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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class ChoicePuzzlePanel(val id: String, val submitLabel: String) {
    HAZARD_CYCLE("hazard_cycle", "Run test"),
    CONVEYOR_OVERRIDE("conveyor_override", "Set override"),
    CHOIR_LOCK("choir_lock", "Join the Chorus"),
    GRAVITON_WELL("graviton_well", "Release test mass");

    companion object {
        fun forPresentation(presentation: String?): ChoicePuzzlePanel? =
            entries.firstOrNull { it.id == presentation }
    }
}

@Composable
fun PuzzleChoices(
    panel: ChoicePuzzlePanel,
    prompt: String,
    dials: List<SignalDial>,
    feedback: String?,
    onChange: (String, Float) -> Unit,
    focusedRow: Int = -1,
    onCue: (PuzzleCueKind, Float) -> Unit = { _, _ -> },
    simulationProgress: Float = -1f,
    reducedMotion: Boolean = false
) {
    when (panel) {
        ChoicePuzzlePanel.HAZARD_CYCLE -> HazardCyclePanel(
            prompt = prompt,
            dials = dials,
            feedback = feedback,
            onChange = onChange,
            focusedRow = focusedRow,
            onCue = onCue,
            simulationProgress = simulationProgress,
            reducedMotion = reducedMotion
        )
        ChoicePuzzlePanel.CONVEYOR_OVERRIDE -> {
            val beat = dials.first { it.id == "beat" }
            val stop = dials.first { it.id == "stop" }
            val latch = dials.firstOrNull { it.id == "latch" }
                ?: SignalDial("latch", 1f, -1f, 2f, 1f, 0f)
            ConveyorOverridePanel(
                prompt = prompt,
                beat = beat,
                stop = stop,
                latch = latch,
                feedback = feedback,
                onChange = onChange,
                focusedRow = focusedRow,
                onCue = onCue,
                simulationProgress = simulationProgress,
                reducedMotion = reducedMotion
            )
        }
        ChoicePuzzlePanel.CHOIR_LOCK -> {
            val entry = dials.first { it.id == "entry" }
            val interval = dials.firstOrNull { it.id == "interval" }
                ?: SignalDial("interval", 1f, -1f, 2f, 1f, 0f)
            val breath = dials.firstOrNull { it.id == "breath" }
                ?: SignalDial("breath", 1f, -1f, 2f, 1f, 0f)
            ChoirLockPanel(
                prompt = prompt,
                entry = entry,
                interval = interval,
                breath = breath,
                feedback = feedback,
                onChange = onChange,
                focusedRow = focusedRow,
                onCue = onCue,
                simulationProgress = simulationProgress,
                reducedMotion = reducedMotion
            )
        }
        ChoicePuzzlePanel.GRAVITON_WELL -> {
            val deflection = dials.first { it.id == "deflection" }
            val shear = dials.firstOrNull { it.id == "shear" }
                ?: SignalDial("shear", 2f, 0f, 2f, 2f, 0f)
            val brake = dials.first { it.id == "brake" }
            GravitonWellPanel(
                prompt = prompt,
                deflection = deflection,
                shear = shear,
                brake = brake,
                feedback = feedback,
                onChange = onChange,
                focusedRow = focusedRow,
                onCue = onCue,
                simulationProgress = simulationProgress,
                reducedMotion = reducedMotion
            )
        }
    }
}

@Composable
private fun GravitonWellPanel(
    prompt: String,
    deflection: SignalDial,
    shear: SignalDial,
    brake: SignalDial,
    feedback: String?,
    onChange: (String, Float) -> Unit,
    focusedRow: Int = -1,
    onCue: (PuzzleCueKind, Float) -> Unit = { _, _ -> },
    simulationProgress: Float = -1f,
    reducedMotion: Boolean = false
) {
    val cyan = Color(0xFF8BE8FF)
    val green = Color(0xFF8BE6AC)
    val amber = Color(0xFFFFC78B)
    val coral = Color(0xFFFF977D)
    val panel = Color(0xFF0E1D28)

    val isSimulating = simulationProgress in 0f..1f
    val hasEvaluated = feedback != null
    val caught = deflection.matched && shear.matched && brake.matched

    val infinite = rememberInfiniteTransition(label = "graviton_eddies")
    val swirl by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing), RepeatMode.Restart),
        label = "graviton_swirl"
    )
    val orbitAngle = if (reducedMotion) 0f else swirl

    val midX = when (deflection.value.toInt()) {
        0 -> 0.50f
        2 -> 0.88f
        else -> 0.72f
    }
    val shearShift = when (shear.value.toInt()) {
        0 -> -0.34f
        1 -> -0.18f
        else -> 0.0f
    }
    val endX = (midX + shearShift).coerceIn(0.10f, 0.90f)
    val endY = if (brake.matched) 0.75f else 0.95f

    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(max = 540.dp)
            .verticalScroll(rememberScrollState())
            .testTag("graviton-panel"),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(prompt, style = MaterialTheme.typography.bodySmall, color = Color(0xFFD2E8F2))

        // Orbital Astrolabe & Microgravity Field Viewport
        Surface(
            color = Color(0xFF061118),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.2.dp, cyan.copy(alpha = 0.52f))
        ) {
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .height(128.dp)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                drawInstrumentViewport(
                    topColor = Color(0xFF050F17),
                    bottomColor = Color(0xFF0B202E),
                    accentColor = cyan,
                    gridCols = 8,
                    gridRows = 4
                )

                val center = Offset(size.width * 0.50f, size.height * 0.50f)
                val start = Offset(size.width * 0.50f, size.height * 0.11f)
                val receiver = Offset(size.width * 0.50f, size.height * 0.75f)
                val upperWell = Offset(size.width * 0.80f, size.height * 0.29f)
                val lowerEddy = Offset(size.width * 0.20f, size.height * 0.54f)

                // Polar astrolabe range rings
                drawCircle(cyan.copy(alpha = 0.08f), size.height * 0.42f, center, style = Stroke(1.dp.toPx()))
                drawCircle(cyan.copy(alpha = 0.06f), size.height * 0.68f, center, style = Stroke(1.dp.toPx()))

                // Centerline ballistic guide
                drawLine(
                    cyan.copy(alpha = 0.22f),
                    start,
                    Offset(size.width * 0.50f, size.height * 0.95f),
                    1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                )

                // Helper to draw swirling accretion vortex well
                fun drawGravityVortex(pos: Offset, radiusDp: Float, hue: Color, dir: Float) {
                    val r = radiusDp.dp.toPx()
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(hue.copy(alpha = 0.34f), Color.Transparent),
                            center = pos,
                            radius = r * 1.9f
                        ),
                        radius = r * 1.9f,
                        center = pos
                    )
                    drawCircle(hue.copy(alpha = 0.30f), r * 1.25f, pos, style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f))))
                    drawCircle(hue.copy(alpha = 0.55f), r * 0.82f, pos, style = Stroke(1.4.dp.toPx()))
                    for (k in 0..2) {
                        val a = orbitAngle * dir + k * (2.0 * PI / 3.0)
                        val sat = pos + Offset((cos(a) * r).toFloat(), (sin(a) * r).toFloat())
                        drawGlowingNode(hue, 2.5.dp.toPx(), sat, 0.28f)
                    }
                    drawGlowingNode(hue, 5.2.dp.toPx(), pos, 0.40f)
                }

                // Upper starboard gravity well (pulls right ->)
                drawGravityVortex(upperWell, 16f, amber, 1f)
                for (c in 0..2) {
                    val ax = size.width * (0.56f + c * 0.05f)
                    val ay = upperWell.y
                    drawLine(amber.copy(alpha = 0.65f), Offset(ax - 4.dp.toPx(), ay - 4.dp.toPx()), Offset(ax, ay), 1.6.dp.toPx())
                    drawLine(amber.copy(alpha = 0.65f), Offset(ax - 4.dp.toPx(), ay + 4.dp.toPx()), Offset(ax, ay), 1.6.dp.toPx())
                }

                // Lower port shear eddy (pulls left <-)
                drawGravityVortex(lowerEddy, 15f, cyan, -1f)
                for (c in 0..2) {
                    val ax = size.width * (0.44f - c * 0.05f)
                    val ay = lowerEddy.y
                    drawLine(cyan.copy(alpha = 0.65f), Offset(ax + 4.dp.toPx(), ay - 4.dp.toPx()), Offset(ax, ay), 1.6.dp.toPx())
                    drawLine(cyan.copy(alpha = 0.65f), Offset(ax + 4.dp.toPx(), ay + 4.dp.toPx()), Offset(ax, ay), 1.6.dp.toPx())
                }

                // Magnetic Capture Cradle + Brake Coils
                val brakeArmed = brake.value.toInt() == 1
                if (brakeArmed) {
                    val coilW = 24.dp.toPx()
                    drawGlowingLine(
                        color = cyan,
                        start = Offset(receiver.x - coilW, receiver.y + 13.dp.toPx()),
                        end = Offset(receiver.x + coilW, receiver.y + 13.dp.toPx()),
                        coreWidthPx = 2.4.dp.toPx(),
                        glowAlpha = 0.34f
                    )
                    drawRoundRect(
                        color = cyan.copy(alpha = 0.22f),
                        topLeft = Offset(receiver.x - 18.dp.toPx(), receiver.y - 14.dp.toPx()),
                        size = Size(36.dp.toPx(), 28.dp.toPx()),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                }
                drawCircle(cyan.copy(alpha = 0.4f), 16.dp.toPx(), receiver, style = Stroke(1.2.dp.toPx()))
                drawCircle(cyan, 11.dp.toPx(), receiver, style = Stroke(2.2.dp.toPx()))

                // Emitter Nozzle + Staged Counter-Field Thruster Vector
                drawRoundRect(
                    color = Color(0xFF1A3446),
                    topLeft = Offset(start.x - 10.dp.toPx(), 2.dp.toPx()),
                    size = Size(20.dp.toPx(), 10.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
                drawGlowingNode(cyan, 4.2.dp.toPx(), start, 0.30f)
                val defArrowX = when (deflection.value.toInt()) {
                    0 -> -20.dp.toPx()
                    2 -> 20.dp.toPx()
                    else -> 0f
                }
                if (defArrowX != 0f) {
                    drawGlowingLine(cyan, start, start + Offset(defArrowX, 9.dp.toPx()), 2.0.dp.toPx(), 0.28f)
                }

                // Animated Comet-Tail Probe Flight (only during simulation or post-attempt ghost trail!)
                if (isSimulating || hasEvaluated) {
                    val tMax = if (isSimulating) simulationProgress.coerceIn(0f, 1f) else 1f
                    val path = Path()
                    val steps = 42
                    var probePos = start
                    val cp1 = Offset(size.width * midX, size.height * 0.34f)
                    val cp2 = Offset(size.width * endX, size.height * 0.58f)
                    val targetEnd = Offset(size.width * endX, size.height * endY)
                    for (s in 0..steps) {
                        val u = (s / steps.toFloat()) * tMax
                        val inv = 1f - u
                        val px = inv * inv * inv * start.x +
                            3f * inv * inv * u * cp1.x +
                            3f * inv * u * u * cp2.x +
                            u * u * u * targetEnd.x
                        val py = inv * inv * inv * start.y +
                            3f * inv * inv * u * cp1.y +
                            3f * inv * u * u * cp2.y +
                            u * u * u * targetEnd.y
                        probePos = Offset(px, py)
                        if (s == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    val trailColor = when {
                        isSimulating && caught && tMax > 0.90f -> green
                        isSimulating -> cyan
                        else -> coral
                    }
                    drawGlowingPath(
                        path = path,
                        color = trailColor,
                        coreWidthPx = 2.4.dp.toPx(),
                        glowAlpha = if (isSimulating) 0.36f else 0.20f,
                        pathEffect = if (!isSimulating) PathEffect.dashPathEffect(floatArrayOf(8f, 5f)) else null
                    )
                    drawGlowingNode(trailColor, if (isSimulating) 5.8.dp.toPx() else 4.6.dp.toPx(), probePos, 0.42f)
                }
            }
        }

        Column(
            modifier = if (focusedRow == 0) Modifier.border(1.2.dp, cyan.copy(alpha = 0.78f), RoundedCornerShape(9.dp)).padding(6.dp) else Modifier,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Upper well counter-field (starboard pull)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Port Pull", "Neutral", "Starboard").forEachIndexed { i, label ->
                    InstrumentChoiceTile(label, deflection.value.toInt() == i, cyan, panel, Modifier.weight(1f).testTag("mass-field-$i")) {
                        onCue(PuzzleCueKind.DIAL_TICK, dialPitch(i.toFloat(), 0f, 2f))
                        onChange(deflection.id, i.toFloat())
                    }
                }
            }
        }

        Column(
            modifier = if (focusedRow == 1) Modifier.border(1.2.dp, cyan.copy(alpha = 0.78f), RoundedCornerShape(9.dp)).padding(6.dp) else Modifier,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Lower eddy trim (port shear)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Port Trim", "Zero Trim", "Starboard").forEachIndexed { i, label ->
                    InstrumentChoiceTile(label, shear.value.toInt() == i, cyan, panel, Modifier.weight(1f).testTag("mass-shear-$i")) {
                        onCue(PuzzleCueKind.DIAL_TICK, dialPitch(i.toFloat(), 0f, 2f))
                        onChange(shear.id, i.toFloat())
                    }
                }
            }
        }

        Column(
            modifier = if (focusedRow == 2) Modifier.border(1.2.dp, cyan.copy(alpha = 0.78f), RoundedCornerShape(9.dp)).padding(6.dp) else Modifier,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Capture brake", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Coast", "Pulse Lock").forEachIndexed { i, label ->
                    InstrumentChoiceTile(label, brake.value.toInt() == i, cyan, panel, Modifier.weight(1f).testTag("mass-brake-$i")) {
                        onCue(PuzzleCueKind.DIAL_TICK, dialPitch(i.toFloat(), 0f, 1f))
                        onChange(brake.id, i.toFloat())
                    }
                }
            }
        }

        val statusText = when {
            isSimulating -> "Tracking test mass through dual Ring eddies..."
            feedback != null -> when {
                !deflection.matched -> "Test missed. Upper starboard well pulled the mass off-line—apply Port Pull."
                !shear.matched -> "Test missed. Lower port eddy sheared the mass left—counter with Starboard trim."
                !brake.matched -> "Test missed. The mass lines up but overshoots the receiver."
                else -> feedback
            }
            else -> "Emitter armed. Configure field trims and brake, then release a test mass."
        }
        DiagnosticReadoutStrip(
            text = statusText,
            accent = cyan,
            isError = feedback != null
        )
    }
}

@Composable
private fun ConveyorOverridePanel(
    prompt: String,
    beat: SignalDial,
    stop: SignalDial,
    latch: SignalDial,
    feedback: String?,
    onChange: (String, Float) -> Unit,
    focusedRow: Int = -1,
    onCue: (PuzzleCueKind, Float) -> Unit = { _, _ -> },
    simulationProgress: Float = -1f,
    reducedMotion: Boolean = false
) {
    val amber = Color(0xFFFFBE78)
    val green = Color(0xFF91E5C1)
    val rust = Color(0xFFF1987C)
    val panel = Color(0xFF221813)

    val beatIndex = beat.value.toInt()
    val stopIndex = stop.value.toInt()
    val latchIndex = latch.value.toInt()
    val isSimulating = simulationProgress in 0f..1f
    val hasEvaluated = feedback != null

    val targetStopX = when (stopIndex) {
        0 -> 0.60f
        1 -> 0.80f
        2 -> 0.92f
        else -> 0.12f
    }

    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(max = 540.dp)
            .verticalScroll(rememberScrollState())
            .testTag("conveyor-panel"),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(prompt, style = MaterialTheme.typography.bodySmall, color = Color(0xFFF3E2D3))

        // Foundry Stamping Press & Underpass Cross-Section Schematic
        Surface(
            color = Color(0xFF140D0A),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.2.dp, amber.copy(alpha = 0.55f))
        ) {
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                drawInstrumentViewport(
                    topColor = Color(0xFF160F0B),
                    bottomColor = Color(0xFF251811),
                    accentColor = amber,
                    gridCols = 8,
                    gridRows = 4
                )

                val beltY = size.height * 0.68f
                val leftJaw = size.width * 0.28f
                val rightJaw = size.width * 0.44f

                val jawDepth = when {
                    isSimulating -> {
                        if (beat.matched) 0.18f else 0.18f + 0.46f * sin(simulationProgress * PI).toFloat()
                    }
                    hasEvaluated && !beat.matched -> 0.62f
                    else -> 0.34f
                }
                val jawY = size.height * jawDepth

                // 1. Conveyor structural girder + drive rollers along bed
                drawRect(
                    color = Color(0xFF332118),
                    topLeft = Offset(8.dp.toPx(), beltY),
                    size = Size(size.width - 16.dp.toPx(), 10.dp.toPx())
                )
                drawLine(amber.copy(alpha = 0.72f), Offset(8.dp.toPx(), beltY), Offset(size.width - 8.dp.toPx(), beltY), 2.dp.toPx())
                for (r in 0..8) {
                    val rx = size.width * (0.08f + r * 0.105f)
                    if (rx < size.width * 0.54f || rx > size.width * 0.66f) {
                        drawCircle(amber.copy(alpha = 0.42f), 3.2.dp.toPx(), Offset(rx, beltY + 5.dp.toPx()), style = Stroke(1.2.dp.toPx()))
                    }
                }

                // 2. Overhead Hydraulic Stamping Crusher (twin pistons + serrated jaw head)
                val pistonX1 = leftJaw + (rightJaw - leftJaw) * 0.25f
                val pistonX2 = leftJaw + (rightJaw - leftJaw) * 0.75f
                drawLine(amber.copy(alpha = 0.55f), Offset(pistonX1, 0f), Offset(pistonX1, jawY - 8.dp.toPx()), 4.dp.toPx())
                drawLine(amber.copy(alpha = 0.55f), Offset(pistonX2, 0f), Offset(pistonX2, jawY - 8.dp.toPx()), 4.dp.toPx())
                drawRoundRect(
                    color = amber.copy(alpha = 0.28f),
                    topLeft = Offset(leftJaw, jawY - 10.dp.toPx()),
                    size = Size(rightJaw - leftJaw, 10.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
                drawRoundRect(
                    color = amber,
                    topLeft = Offset(leftJaw, jawY - 10.dp.toPx()),
                    size = Size(rightJaw - leftJaw, 10.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                    style = Stroke(1.6.dp.toPx())
                )
                // Serrated crusher teeth
                val teeth = 4
                val toothW = (rightJaw - leftJaw) / teeth
                val teethPath = Path().apply {
                    for (t in 0 until teeth) {
                        val tx = leftJaw + t * toothW
                        moveTo(tx, jawY)
                        lineTo(tx + toothW * 0.5f, jawY + 6.dp.toPx())
                        lineTo(tx + toothW, jawY)
                    }
                }
                drawPath(teethPath, amber, style = Stroke(1.5.dp.toPx()))

                // 3. Station A (0.60): Underpass Service Notch & Recessed Crawlway Pit (neutral amber!)
                val notchLeft = size.width * 0.54f
                val notchRight = size.width * 0.66f
                drawRect(
                    color = Color(0xFF0B0705),
                    topLeft = Offset(notchLeft, beltY - 1.dp.toPx()),
                    size = Size(notchRight - notchLeft, size.height - beltY)
                )
                drawLine(amber.copy(alpha = 0.85f), Offset(notchLeft, beltY), Offset(notchLeft, size.height - 6.dp.toPx()), 1.8.dp.toPx())
                drawLine(amber.copy(alpha = 0.85f), Offset(notchRight, beltY), Offset(notchRight, size.height - 6.dp.toPx()), 1.8.dp.toPx())
                drawLine(amber.copy(alpha = 0.85f), Offset(notchLeft, size.height - 6.dp.toPx()), Offset(notchRight, size.height - 6.dp.toPx()), 1.8.dp.toPx())
                // Pinned latch indicator inside crawlway notch when Pinned hold (1) is staged
                if (latchIndex == 1) {
                    val midNotch = (notchLeft + notchRight) * 0.5f
                    drawLine(amber, Offset(midNotch - 6.dp.toPx(), beltY + 7.dp.toPx()), Offset(midNotch + 6.dp.toPx(), beltY + 7.dp.toPx()), 2.4.dp.toPx(), StrokeCap.Round)
                }

                // 4. Station B (0.80): Scarred Shear Scrape Marker
                val scrapeX = size.width * 0.80f
                drawLine(amber.copy(alpha = 0.72f), Offset(scrapeX - 5.dp.toPx(), beltY - 12.dp.toPx()), Offset(scrapeX + 5.dp.toPx(), beltY - 2.dp.toPx()), 1.8.dp.toPx())
                drawLine(amber.copy(alpha = 0.72f), Offset(scrapeX + 5.dp.toPx(), beltY - 12.dp.toPx()), Offset(scrapeX - 5.dp.toPx(), beltY - 2.dp.toPx()), 1.8.dp.toPx())

                // 5. Station C (0.92): End-of-Line Twin Pinch Rollers
                val pinchX = size.width * 0.92f
                drawCircle(amber.copy(alpha = 0.78f), 6.5.dp.toPx(), Offset(pinchX, beltY - 8.dp.toPx()), style = Stroke(1.8.dp.toPx()))
                drawCircle(amber.copy(alpha = 0.78f), 6.5.dp.toPx(), Offset(pinchX, beltY + 6.dp.toPx()), style = Stroke(1.8.dp.toPx()))

                // 6. Belt Carriage sled + spark collision feedback
                val carriageX = when {
                    isSimulating -> {
                        val maxReach = if (beat.matched) targetStopX else 0.28f
                        0.12f + (maxReach - 0.12f) * simulationProgress.coerceIn(0f, 1f)
                    }
                    hasEvaluated -> if (beat.matched) targetStopX else 0.28f
                    else -> 0.12f
                }
                val carriageColor = when {
                    isSimulating && beat.matched && stop.matched && latch.matched && simulationProgress > 0.9f -> green
                    hasEvaluated -> rust
                    else -> amber
                }
                val sledCenter = Offset(size.width * carriageX, beltY - 7.dp.toPx())
                drawRoundRect(
                    color = carriageColor.copy(alpha = 0.30f),
                    topLeft = sledCenter - Offset(9.dp.toPx(), 6.dp.toPx()),
                    size = Size(18.dp.toPx(), 12.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
                drawGlowingNode(carriageColor, 5.2.dp.toPx(), sledCenter, 0.38f)

                if (hasEvaluated && !(beat.matched && stop.matched && latch.matched)) {
                    for (sp in 0 until 6) {
                        val ang = -PI * 0.85 + sp * (PI * 0.17)
                        val p1 = sledCenter + Offset((cos(ang) * 14.dp.toPx()).toFloat(), (sin(ang) * 14.dp.toPx()).toFloat())
                        drawLine(rust, sledCenter, p1, 1.6.dp.toPx())
                    }
                }
            }
        }

        Column(
            modifier = if (focusedRow == 0) Modifier.border(1.2.dp, amber.copy(alpha = 0.8f), RoundedCornerShape(9.dp)).padding(6.dp) else Modifier,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Crusher beat", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("1 · Strike", "2 · Drag", "3 · Lift").forEachIndexed { i, label ->
                    InstrumentChoiceTile(label, beatIndex == i, amber, panel, Modifier.weight(1f).testTag("belt-beat-$i")) {
                        onCue(PuzzleCueKind.DIAL_TICK, dialPitch(i.toFloat(), 0f, 2f))
                        onChange(beat.id, i.toFloat())
                    }
                }
            }
        }

        Column(
            modifier = if (focusedRow == 1) Modifier.border(1.2.dp, amber.copy(alpha = 0.8f), RoundedCornerShape(9.dp)).padding(6.dp) else Modifier,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Belt stop", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Service notch", "Red scrape", "Flush rollers").forEachIndexed { i, label ->
                    InstrumentChoiceTile(label, stopIndex == i, amber, panel, Modifier.weight(1f).testTag("belt-stop-$i")) {
                        onCue(PuzzleCueKind.DIAL_TICK, dialPitch(i.toFloat(), 0f, 2f))
                        onChange(stop.id, i.toFloat())
                    }
                }
            }
        }

        Column(
            modifier = if (focusedRow == 2) Modifier.border(1.2.dp, amber.copy(alpha = 0.8f), RoundedCornerShape(9.dp)).padding(6.dp) else Modifier,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Underpass latch", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Live rollers", "Pinned hold", "Scrap dump").forEachIndexed { i, label ->
                    InstrumentChoiceTile(label, latchIndex == i, amber, panel, Modifier.weight(1f).testTag("belt-latch-$i")) {
                        onCue(PuzzleCueKind.DIAL_TICK, dialPitch(i.toFloat(), 0f, 2f))
                        onChange(latch.id, i.toFloat())
                    }
                }
            }
        }

        val statusMessage = when {
            isSimulating -> "Cycling crusher beat and advancing belt carriage..."
            feedback != null -> when {
                !beat.matched -> "Override rejected. Crusher teeth still block the lane on that beat."
                stopIndex == 1 -> "Override rejected. The rollers pinch shut at the red scrape."
                !stop.matched -> "Override rejected. Flush rollers crush anything past the red scrape."
                latchIndex == 0 -> "Override rejected. Live rollers pull the belt straight out of the notch."
                !latch.matched -> "Override rejected. Dumping scrap seals the underpass crawlway."
                else -> feedback
            }
            beatIndex < 0 || stopIndex < 0 || latchIndex < 0 -> "Stage crusher beat, belt stop, and underpass latch, then press Set override."
            else -> "Override staged — press Set override to test the lane."
        }
        DiagnosticReadoutStrip(
            text = statusMessage,
            accent = amber,
            isError = feedback != null
        )
    }
}

@Composable
private fun ChoirLockPanel(
    prompt: String,
    entry: SignalDial,
    interval: SignalDial,
    breath: SignalDial,
    feedback: String?,
    onChange: (String, Float) -> Unit,
    focusedRow: Int = -1,
    onCue: (PuzzleCueKind, Float) -> Unit = { _, _ -> },
    simulationProgress: Float = -1f,
    reducedMotion: Boolean = false
) {
    val measureLabels = listOf("Measure I", "Measure II", "Measure III", "Measure IV")
    val crewHolders = mapOf(0 to "Orion", 1 to "Gh0st", 3 to "Zeke")
    val measurePitches = listOf(1.00f, 1.25f, 1.50f, 1.67f)
    val inks = listOf(Color(0xFF8CC8FF), Color(0xFFDDA8FF), Color(0xFF9DF0C8), Color(0xFFFFCA88))
    val violet = Color(0xFFD9C0FF)
    val gold = Color(0xFFFFDA8A)
    val coral = Color(0xFFFF9A99)
    val surface = Color(0xFF171026)

    val chosenBeat = entry.value.toInt()
    val chosenInterval = interval.value.toInt()
    val chosenBreath = breath.value.toInt()
    val isSimulating = simulationProgress in 0f..1f

    val infinite = rememberInfiniteTransition(label = "choir_voices_breath")
    val breathWave by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "choir_breath_phase"
    )
    val livePhase = if (reducedMotion) 0f else breathWave

    fun voicePitchForSelection(beatIdx: Int, intIdx: Int, breathIdx: Int): Float {
        if (beatIdx in crewHolders.keys) return 1.06f
        return when (intIdx) {
            0 -> 1.00f
            1 -> if (breathIdx == 1) 1.50f else 1.42f
            2 -> 0.78f
            else -> measurePitches.getOrElse(beatIdx.coerceIn(0, 3)) { 1.25f }
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(max = 540.dp)
            .verticalScroll(rememberScrollState())
            .testTag("choir-panel"),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(prompt, style = MaterialTheme.typography.bodySmall, color = Color(0xFFECE2FA))

        // Illuminated 4-Measure Source Astral Counterpoint Score
        Surface(
            color = Color(0xFF0C0718),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.2.dp, gold.copy(alpha = 0.48f))
        ) {
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "CREW STAVE · I Orion · II Gh0st · IV Zeke",
                        color = violet,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "NOVA COUNTERPOINT · LOWER",
                        color = gold,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Canvas(
                    Modifier
                        .fillMaxWidth()
                        .height(106.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .testTag("choir-score")
                ) {
                    drawInstrumentViewport(
                        topColor = Color(0xFF090514),
                        bottomColor = Color(0xFF170F2B),
                        accentColor = violet,
                        gridCols = 4,
                        gridRows = 4
                    )

                    val beatWidth = size.width / measureLabels.size
                    val voiceLine = size.height * 0.30f
                    val novaLine = size.height * 0.73f

                    // Subtle 3-line harmonic staves for Crew (upper) and Nova (lower)
                    for (s in -1..1) {
                        val dy = s * 6.dp.toPx()
                        drawLine(
                            violet.copy(alpha = if (s == 0) 0.34f else 0.12f),
                            Offset(0f, voiceLine + dy),
                            Offset(size.width, voiceLine + dy),
                            1.dp.toPx()
                        )
                        drawLine(
                            gold.copy(alpha = if (s == 0) 0.34f else 0.12f),
                            Offset(0f, novaLine + dy),
                            Offset(size.width, novaLine + dy),
                            1.dp.toPx()
                        )
                    }

                    measureLabels.indices.forEach { i ->
                        val x = beatWidth * i
                        if (i > 0) {
                            drawLine(gold.copy(alpha = 0.26f), Offset(x, 6.dp.toPx()), Offset(x, size.height - 6.dp.toPx()), 1.2.dp.toPx())
                        }
                        if (i in crewHolders.keys) {
                            // Anchor voice node gem + glowing harmonic phrase
                            drawGlowingNode(inks[i], 3.5.dp.toPx(), Offset(x + 8.dp.toPx(), voiceLine), 0.32f)
                            drawGlowingPath(
                                path = voicePhrase(
                                    x = x + 6.dp.toPx(),
                                    width = beatWidth - 12.dp.toPx(),
                                    baseline = voiceLine,
                                    height = size.height * 0.18f,
                                    cycles = i + 1,
                                    phaseOffset = livePhase * 0.5f
                                ),
                                color = inks[i],
                                coreWidthPx = 2.2.dp.toPx(),
                                glowAlpha = 0.32f
                            )
                        }
                        if (chosenBeat == i) {
                            val cycles = when (chosenInterval) {
                                0 -> 1
                                2 -> 5
                                else -> 3
                            }
                            val ampScale = when (chosenBreath) {
                                0 -> 0.48f
                                2 -> 1.45f
                                else -> 1.0f
                            }
                            val novaInk = when {
                                isSimulating && entry.matched && interval.matched && breath.matched && simulationProgress > 0.7f -> inks[2]
                                feedback != null -> coral
                                else -> gold
                            }
                            // Highlight Nova's chosen measure bay softly
                            drawRect(
                                brush = Brush.verticalGradient(
                                    listOf(Color.Transparent, novaInk.copy(alpha = 0.14f))
                                ),
                                topLeft = Offset(x, size.height * 0.48f),
                                size = Size(beatWidth, size.height * 0.52f)
                            )
                            drawGlowingNode(novaInk, 3.8.dp.toPx(), Offset(x + 8.dp.toPx(), novaLine), 0.36f)
                            drawGlowingPath(
                                path = voicePhrase(
                                    x = x + 6.dp.toPx(),
                                    width = beatWidth - 12.dp.toPx(),
                                    baseline = novaLine,
                                    height = size.height * 0.17f * ampScale,
                                    cycles = cycles,
                                    phaseOffset = -livePhase * 0.6f
                                ),
                                color = novaInk,
                                coreWidthPx = 2.4.dp.toPx(),
                                glowAlpha = 0.38f
                            )
                        }
                    }

                    // Astral Conductor Playhead Ribbon during "Join the Chorus"
                    if (isSimulating) {
                        val playX = size.width * simulationProgress.coerceIn(0f, 1f)
                        drawRect(
                            brush = Brush.horizontalGradient(
                                listOf(Color.Transparent, gold.copy(alpha = 0.30f)),
                                startX = (playX - 34.dp.toPx()).coerceAtLeast(0f),
                                endX = playX
                            ),
                            topLeft = Offset((playX - 34.dp.toPx()).coerceAtLeast(0f), 0f),
                            size = Size(34.dp.toPx(), size.height)
                        )
                        drawGlowingLine(gold, Offset(playX, 0f), Offset(playX, size.height), 2.6.dp.toPx(), 0.45f)
                    }
                }
            }
        }

        Column(
            modifier = if (focusedRow == 0) Modifier.border(1.2.dp, violet.copy(alpha = 0.8f), RoundedCornerShape(9.dp)).padding(5.dp) else Modifier,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Entry measure", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                measureLabels.forEachIndexed { i, label ->
                    InstrumentChoiceTile(label, chosenBeat == i, violet, surface, Modifier.weight(1f).testTag("choir-beat-$i")) {
                        onCue(PuzzleCueKind.CHOIR_VOICE, voicePitchForSelection(i, chosenInterval, chosenBreath))
                        onChange(entry.id, i.toFloat())
                    }
                }
            }
        }

        Column(
            modifier = if (focusedRow == 1) Modifier.border(1.2.dp, gold.copy(alpha = 0.8f), RoundedCornerShape(9.dp)).padding(5.dp) else Modifier,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Harmonic voicing", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("Unison 1:1", "Open Fifth", "Hard Clamp").forEachIndexed { i, label ->
                    InstrumentChoiceTile(label, chosenInterval == i, gold, surface, Modifier.weight(1f).testTag("choir-interval-$i")) {
                        val pitch = when (i) {
                            0 -> 1.00f
                            1 -> 1.50f
                            else -> 0.80f
                        }
                        onCue(PuzzleCueKind.CHOIR_VOICE, pitch)
                        onChange(interval.id, i.toFloat())
                    }
                }
            }
        }

        Column(
            modifier = if (focusedRow == 2) Modifier.border(1.2.dp, violet.copy(alpha = 0.8f), RoundedCornerShape(9.dp)).padding(5.dp) else Modifier,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Phrase breath", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("Clipped", "Shared Breath", "Overdriven").forEachIndexed { i, label ->
                    InstrumentChoiceTile(label, chosenBreath == i, violet, surface, Modifier.weight(1f).testTag("choir-breath-$i")) {
                        val pitch = when (i) {
                            0 -> 1.12f
                            1 -> 1.33f
                            else -> 0.88f
                        }
                        onCue(PuzzleCueKind.CHOIR_VOICE, pitch)
                        onChange(breath.id, i.toFloat())
                    }
                }
            }
        }

        val status = when {
            isSimulating -> "Sounding Orion, Gh0st, Nova, and Zeke across the Source..."
            feedback != null -> {
                val overlapped = crewHolders[chosenBeat]
                when {
                    overlapped != null -> "Nova's note covers $overlapped. Leave that voice its own beat."
                    chosenInterval == 0 -> "Unison flattens the crew into one monotone—Vale's answer, not yours. Voice an Open Fifth."
                    !interval.matched -> "Hard clamping chokes the overtones. Let Nova ring in an Open Fifth."
                    chosenBreath == 0 -> "A clipped note dies before Zeke can answer. Hold a Shared Breath."
                    !breath.matched -> "An overdriven swell drowns Zeke's final measure. Hold a Shared Breath."
                    else -> feedback
                }
            }
            chosenBeat < 0 || chosenInterval < 0 || chosenBreath < 0 ->
                "Select Nova's measure, harmonic voicing, and breath to audition the phrase."
            else -> "Phrase staged — press Join the Chorus to sound all four voices together."
        }
        DiagnosticReadoutStrip(
            text = status,
            accent = violet,
            isError = feedback != null
        )
    }
}

private fun voicePhrase(
    x: Float,
    width: Float,
    baseline: Float,
    height: Float,
    cycles: Int,
    phaseOffset: Float = 0f
): Path = Path().apply {
    moveTo(x, baseline)
    for (point in 1..36) {
        val t = point / 36f
        val envelope = sin(PI * t)
        val wave = sin(2 * PI * cycles * t + phaseOffset.toDouble()) * envelope
        lineTo(x + width * t, baseline + (height * wave).toFloat())
    }
}
