package com.example.starborn.shared.puzzle

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clipScrollableContainer
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.roundToInt

private val ForkCyan = Color(0xFF63E6FF)
private val CutterGold = Color(0xFFFFC857)
private val QuietGreen = Color(0xFF8BE6AC)
private val ErrorCoral = Color(0xFFFF8F7A)

@Composable
fun CounterTunePanel(
    dials: List<SignalDial>,
    onChange: (String, Float) -> Unit,
    onHandshake: () -> Unit,
    modifier: Modifier = Modifier,
    feedback: String? = null,
    reducedMotion: Boolean = false,
    stepIndexOverride: Int? = null,
    onStepIndexChange: ((Int) -> Unit)? = null,
    onCue: (PuzzleCueKind, Float) -> Unit = { _, _ -> }
) {
    var internalStepIndex by rememberSaveable { mutableStateOf(0) }
    val stepIndex = (stepIndexOverride ?: internalStepIndex).coerceIn(0, CounterTuneStep.entries.lastIndex)
    fun setStepIndex(next: Int) {
        val clamped = next.coerceIn(0, CounterTuneStep.entries.lastIndex)
        internalStepIndex = clamped
        onStepIndexChange?.invoke(clamped)
    }

    val step = CounterTuneStep.entries[stepIndex]
    val signal = CounterTuneSignal(dials)
    val active = when (step) {
        CounterTuneStep.PULSE -> signal.sweep
        CounterTuneStep.COOLING -> signal.cooling
        CounterTuneStep.GROUND -> signal.ground
    }
    val ready = signal.ready(step)
    var wasReady by remember(stepIndex) { mutableStateOf(ready) }
    LaunchedEffect(ready, stepIndex) {
        if (ready && !wasReady) {
            onCue(PuzzleCueKind.STAGE_LOCK, 1.08f + stepIndex * 0.08f)
        }
        wasReady = ready
    }

    var lastTickInt by remember(active.id) { mutableStateOf(active.value.roundToInt()) }
    fun updateActive(nextValue: Float) {
        val clamped = nextValue.coerceIn(active.min, active.max)
        val rounded = clamped.roundToInt()
        if (rounded != lastTickInt) {
            lastTickInt = rounded
            onCue(PuzzleCueKind.DIAL_TICK, dialPitch(clamped, active.min, active.max))
        }
        onChange(active.id, clamped)
    }

    val infinite = rememberInfiniteTransition(label = "counter_tune_wave")
    val animatedPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "counter_tune_phase"
    )
    val timePhase = if (reducedMotion) 0f else animatedPhase

    val title = when (step) {
        CounterTuneStep.PULSE -> "Find the pulse"
        CounterTuneStep.COOLING -> "Balance the cold loop"
        CounterTuneStep.GROUND -> "Quiet the feedback"
    }
    val instruction = when (step) {
        CounterTuneStep.PULSE -> "Line up the peaks of the dashed Fork trace and the solid cutter trace."
        CounterTuneStep.COOLING -> "Hold the sweep. Use cooling to bring the gold wave to the same height as cyan."
        CounterTuneStep.GROUND -> "Turn the ground phase until the lower signal flattens."
    }
    val controlLabel = when (step) {
        CounterTuneStep.PULSE -> "Phase sweep"
        CounterTuneStep.COOLING -> "Cold loop"
        CounterTuneStep.GROUND -> "Ground phase"
    }
    val unitSuffix = when (step) {
        CounterTuneStep.PULSE -> " kHz"
        CounterTuneStep.COOLING -> "%"
        CounterTuneStep.GROUND -> "°"
    }
    val stageLabels = listOf("01 PULSE", "02 COOL", "03 NULL")

    Surface(
        modifier = modifier.testTag("counter-tune-panel"),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF0A121C),
        contentColor = Color(0xFFEAF3F8),
        border = BorderStroke(1.dp, (if (ready) QuietGreen else ForkCyan).copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${stepIndex + 1} / 3 · $title",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    CounterTuneStep.entries.forEachIndexed { idx, s ->
                        val done = idx < stepIndex || (idx == stepIndex && signal.ready(s))
                        val activeChip = idx == stepIndex
                        val chipColor = when {
                            done -> QuietGreen
                            activeChip -> CutterGold
                            else -> Color(0xFF7A8FA3)
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = chipColor.copy(alpha = if (done || activeChip) 0.18f else 0.06f),
                            border = BorderStroke(1.dp, chipColor.copy(alpha = if (done || activeChip) 0.85f else 0.25f))
                        ) {
                            Text(
                                text = stageLabels[idx],
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = chipColor
                            )
                        }
                    }
                }
            }

            Text(
                instruction,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFCDE0EC)
            )

            // Dual-Beam Phosphor Oscilloscope Viewport
            Surface(
                color = Color(0xFF050B12),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.2.dp, if (ready) QuietGreen.copy(alpha = 0.72f) else ForkCyan.copy(alpha = 0.38f))
            ) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("┄ FORK", color = ForkCyan, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Text("━ CUTTER", color = CutterGold, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            if (ready) "PHASE SYNCED" else "LIVE TRACE",
                            color = if (ready) QuietGreen else CutterGold.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    SignalTrace(
                        signal = signal,
                        step = step,
                        combined = false,
                        timePhase = timePhase,
                        locked = ready,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(116.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    if (step == CounterTuneStep.GROUND) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "DESTRUCTIVE INTERFERENCE · ${(signal.residual * 100).roundToInt()}% RESIDUAL NOISE",
                                color = if (ready) QuietGreen else ForkCyan,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        SignalTrace(
                            signal = signal,
                            step = step,
                            combined = true,
                            timePhase = timePhase,
                            locked = ready,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    }
                }
            }

            feedback?.takeIf { it.isNotBlank() }?.let {
                DiagnosticReadoutStrip(text = it, accent = ErrorCoral, isError = true)
            }
            var showHint by remember(step) { mutableStateOf(false) }
            if (!ready) {
                TextButton(onClick = { showHint = !showHint }, modifier = Modifier.testTag("counter-tune-hint")) {
                    Text(if (showHint) "Hide hint" else "Show hint")
                }
            }
            DiagnosticReadoutStrip(
                text = if (showHint && !ready) signal.adjustmentHint(step) else signal.diagnostic(step),
                accent = ForkCyan,
                isLocked = ready
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(controlLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                InstrumentReadoutPill(
                    text = "${active.value.roundToInt()}$unitSuffix",
                    color = if (ready) QuietGreen else CutterGold,
                    locked = ready,
                    modifier = Modifier.testTag("counter-tune-readout")
                )
            }

            CalibratedSliderHousing(
                value = active.value,
                valueRange = active.min..active.max,
                accentColor = if (ready) QuietGreen else ForkCyan,
                thumbColor = if (ready) QuietGreen else CutterGold,
                controlDescription = "$controlLabel control",
                modifier = Modifier.fillMaxWidth(),
                onValueChange = { updateActive(it) }
            )

            val increment = if (step == CounterTuneStep.GROUND) 5f else 1f
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { updateActive(active.value - increment) },
                    border = BorderStroke(1.dp, ForkCyan.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0xFF0E1A28),
                        contentColor = ForkCyan
                    ),
                    modifier = Modifier.weight(1f).heightIn(min = 46.dp).testTag("counter-tune-dec")
                ) {
                    Text(
                        if (step == CounterTuneStep.PULSE) "− Slower" else if (step == CounterTuneStep.COOLING) "− Less cooling" else "− Turn left",
                        fontWeight = FontWeight.SemiBold
                    )
                }
                OutlinedButton(
                    onClick = { updateActive(active.value + increment) },
                    border = BorderStroke(1.dp, CutterGold.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0xFF171820),
                        contentColor = CutterGold
                    ),
                    modifier = Modifier.weight(1f).heightIn(min = 46.dp).testTag("counter-tune-inc")
                ) {
                    Text(
                        if (step == CounterTuneStep.PULSE) "Faster +" else if (step == CounterTuneStep.COOLING) "More cooling +" else "Turn right +",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (stepIndex > 0) {
                    OutlinedButton(
                        onClick = {
                            onCue(PuzzleCueKind.DIAL_TICK, 0.9f)
                            setStepIndex(stepIndex - 1)
                        },
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("counter-tune-prev")
                    ) { Text("Previous step") }
                }
                Button(
                    onClick = {
                        if (step == CounterTuneStep.GROUND) {
                            onCue(PuzzleCueKind.SUBMIT_SUCCESS, 1.35f)
                            onHandshake()
                        } else {
                            onChange(active.id, active.target)
                            onCue(PuzzleCueKind.STAGE_LOCK, 1.18f + stepIndex * 0.1f)
                            setStepIndex(stepIndex + 1)
                        }
                    },
                    enabled = ready,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = QuietGreen,
                        contentColor = Color(0xFF061018),
                        disabledContainerColor = Color(0xFF162430),
                        disabledContentColor = Color(0xFF6B8194)
                    ),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("counter-tune-advance")
                ) {
                    Text(
                        when (step) {
                            CounterTuneStep.PULSE -> "Hold sweep"
                            CounterTuneStep.COOLING -> "Hold cold loop"
                            CounterTuneStep.GROUND -> "Hold phase"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun SignalTrace(
    signal: CounterTuneSignal,
    step: CounterTuneStep,
    combined: Boolean,
    timePhase: Float,
    locked: Boolean,
    modifier: Modifier
) {
    Canvas(
        modifier
            .clipScrollableContainer(Orientation.Horizontal)
            .semantics {
                contentDescription = if (combined) "Combined signal. ${signal.diagnostic(step)}" else signal.diagnostic(step)
            }
    ) {
        drawInstrumentViewport(
            topColor = Color(0xFF040B14),
            bottomColor = Color(0xFF081726),
            accentColor = if (combined) QuietGreen else ForkCyan,
            gridCols = 8,
            gridRows = 4,
            locked = locked
        )

        val center = size.height / 2f
        val scale = size.height / 4.8f

        // Amplitude envelope reference rails
        val railDash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
        drawLine(
            color = ForkCyan.copy(alpha = 0.18f),
            start = Offset(0f, center - scale),
            end = Offset(size.width, center - scale),
            strokeWidth = 1.dp.toPx(),
            pathEffect = railDash
        )
        drawLine(
            color = ForkCyan.copy(alpha = 0.18f),
            start = Offset(0f, center + scale),
            end = Offset(size.width, center + scale),
            strokeWidth = 1.dp.toPx(),
            pathEffect = railDash
        )

        fun buildWavePath(selector: (SignalSample) -> Float): Path {
            val path = Path()
            for (index in 0..180) {
                val position = index / 180f
                val x = position * size.width
                val y = (center - selector(signal.sample(position, step, timePhase)) * scale)
                    .coerceIn(4.dp.toPx(), size.height - 4.dp.toPx())
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            return path
        }

        if (combined) {
            val quiet = signal.ready(CounterTuneStep.GROUND)
            if (quiet) {
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            QuietGreen.copy(alpha = 0.24f),
                            Color.Transparent
                        ),
                        startY = center - 12.dp.toPx(),
                        endY = center + 12.dp.toPx()
                    )
                )
            }
            drawGlowingPath(
                path = buildWavePath { it.combined },
                color = if (quiet) QuietGreen else CutterGold,
                coreWidthPx = if (quiet) 2.8.dp.toPx() else 2.2.dp.toPx(),
                glowAlpha = if (quiet) 0.36f else 0.24f
            )
        } else {
            drawGlowingPath(
                path = buildWavePath { it.fork },
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 4.dp.toPx())),
                color = ForkCyan,
                coreWidthPx = 2.2.dp.toPx(),
                glowAlpha = 0.28f
            )
            drawGlowingPath(
                path = buildWavePath { it.cutter },
                color = if (locked && step != CounterTuneStep.GROUND) QuietGreen else CutterGold,
                coreWidthPx = 2.2.dp.toPx(),
                glowAlpha = 0.28f
            )
        }
    }
}
