package com.example.starborn.shared.puzzle

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class SignalDial(
    val id: String,
    val value: Float,
    val min: Float,
    val max: Float,
    val target: Float,
    val tolerance: Float
) {
    val matched: Boolean get() = abs(value - target) <= tolerance
}

enum class CounterTuneStep { PULSE, COOLING, GROUND }

data class SignalSample(val fork: Float, val cutter: Float) {
    val combined: Float get() = fork + cutter
}

/** The same signal drives the visual trace and diagnostics on both platforms. */
class CounterTuneSignal(val dials: List<SignalDial>) {
    val sweep = dials.first { it.id == "frequency" }
    val cooling = dials.first { it.id == "coolant" }
    val ground = dials.first { it.id == "ground_phase" }
    val balanced: Boolean get() = sweep.matched && cooling.matched && ground.matched

    fun ready(step: CounterTuneStep): Boolean = when (step) {
        CounterTuneStep.PULSE -> sweep.matched
        CounterTuneStep.COOLING -> sweep.matched && cooling.matched
        CounterTuneStep.GROUND -> balanced
    }

    fun sample(position: Float, step: CounterTuneStep, timePhase: Float = 0f): SignalSample {
        val spatialAngle = position * 2.75 * 2.0 * PI
        val animatedAngle = spatialAngle + timePhase.toDouble()
        // Sweep changes pulse spacing. Cooling changes energy, with extra heat
        // from an unmatched sweep. Grounding finally reverses the cutter pulse.
        val amplitude = if (step == CounterTuneStep.PULSE) 1.0 else
            (1.0 + (cooling.target - cooling.value) / 50.0 +
                abs(sweep.value - sweep.target) / 100.0).coerceIn(0.1, 1.9)
        val phase = if (step == CounterTuneStep.GROUND)
            (ground.value - ground.target + 180.0) * PI / 180.0 else 0.0
        val sweepRatio = sweep.value / sweep.target
        return SignalSample(
            fork = sin(animatedAngle).toFloat(),
            cutter = (sin(spatialAngle * sweepRatio + timePhase + phase) * amplitude).toFloat()
        )
    }

    val residual: Float get() {
        val meanSquare = (0..120).sumOf { index ->
            val value = sample(index / 120f, CounterTuneStep.GROUND).combined.toDouble()
            value * value
        } / 121.0
        return sqrt(meanSquare).toFloat()
    }

    // Reference the strongest return (both matched waves cresting together).
    val returnPercent: Int get() {
        if (balanced) return 0
        val peakReturn = sqrt((0..120).map { index ->
            val peak = 2.0 * sample(index / 120f, CounterTuneStep.GROUND).fork
            peak * peak
        }.average())
        return (100 * residual / peakReturn).roundToInt().coerceIn(1, 100)
    }

    fun adjustmentHint(step: CounterTuneStep): String = when {
        !sweep.matched -> if (sweep.value < sweep.target) "Raise the sweep to bring the peaks closer together."
            else "Lower the sweep to spread the peaks apart."
        step != CounterTuneStep.PULSE && !cooling.matched ->
            if (cooling.value < cooling.target) "Increase cooling to lower the solid trace."
            else "Reduce cooling to raise the solid trace."
        step == CounterTuneStep.GROUND && !ground.matched ->
            if (ground.value < ground.target) "Raise the phase until the lower trace goes quiet."
            else "Lower the phase until the lower trace goes quiet."
        else -> diagnostic(step)
    }

    fun diagnostic(step: CounterTuneStep): String = when {
        !sweep.matched -> if (sweep.value < sweep.target)
            "The cutter peaks are farther apart than the Fork’s."
        else "The cutter peaks are closer together than the Fork’s."
        step == CounterTuneStep.PULSE -> "The peaks keep time. Just like Jed’s cutter on the bench."
        !cooling.matched -> if (cooling.value < cooling.target)
            "The cutter wave rises above the Fork’s. The coil runs hot."
        else "The cutter wave falls short of the Fork’s. The coil runs cold."
        step == CounterTuneStep.COOLING -> "Both waves reach the same height."
        ground.matched -> "Each peak fills a trough. The waves cancel."
        abs(ground.value - ground.target) >= 135f -> "Peak meets peak. The return swells."
        abs(ground.value - ground.target) >= 45f -> "The peaks are staggered. The return is weaker."
        else -> "The cutter peaks almost fill the Fork’s troughs. A faint pulse remains."
    }
}
