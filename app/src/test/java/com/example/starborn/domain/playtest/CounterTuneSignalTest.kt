package com.example.starborn.domain.playtest

import com.example.starborn.shared.puzzle.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class CounterTuneSignalTest {
    private fun signal(frequency: Float = 52f, cooling: Float = 35f, phase: Float = 0f) = CounterTuneSignal(listOf(
        SignalDial("frequency", frequency, 40f, 120f, 87f, 2f),
        SignalDial("coolant", cooling, 0f, 100f, 68f, 3f),
        SignalDial("ground_phase", phase, 0f, 360f, 180f, 6f)
    ))

    @Test fun hintTargetsFirstUnmatchedDialAndChangesDirectionAfterOvershoot() {
        val step = CounterTuneStep.GROUND
        assertTrue(signal().adjustmentHint(step).startsWith("Raise the sweep"))
        assertTrue(signal(99f).adjustmentHint(step).startsWith("Lower the sweep"))
        assertTrue(signal(87f).adjustmentHint(step).startsWith("Increase cooling"))
        assertTrue(signal(87f, 90f).adjustmentHint(step).startsWith("Reduce cooling"))
        assertTrue(signal(87f, 68f).adjustmentHint(step).startsWith("Raise the phase"))
        assertTrue(signal(87f, 68f, 220f).adjustmentHint(step).startsWith("Lower the phase"))
        val ready = signal(87f, 68f, 180f)
        assertEquals(ready.diagnostic(step), ready.adjustmentHint(step))
    }

    @Test fun stagesRequirePreviouslyMatchedSignalsAndCannotHandshakeEarly() {
        assertFalse(signal().ready(CounterTuneStep.PULSE))
        val sweep = signal(frequency = 87f)
        assertTrue(sweep.ready(CounterTuneStep.PULSE))
        assertFalse(sweep.ready(CounterTuneStep.COOLING))
        val cold = signal(frequency = 87f, cooling = 68f)
        assertTrue(cold.ready(CounterTuneStep.COOLING))
        assertFalse(cold.ready(CounterTuneStep.GROUND))
        assertTrue(signal(87f, 68f, 180f).ready(CounterTuneStep.GROUND))
        assertFalse(signal(80f, 68f, 180f).ready(CounterTuneStep.GROUND))
    }

    @Test fun canonicalCalibrationCancelsTheEntireTrace() {
        val quiet = signal(87f, 68f, 180f)
        for (i in 0..180) assertEquals(0f, quiet.sample(i / 180f, CounterTuneStep.GROUND).combined, 0.00001f)
        assertEquals(0f, quiet.residual, 0.00001f)
        assertTrue(signal(87f, 68f, 0f).residual > 1f)
    }

    @Test fun diagnosticsDescribeTheTraceWithoutGivingDialDirections() {
        assertTrue(signal(frequency = 52f).diagnostic(CounterTuneStep.PULSE).contains("farther apart"))
        assertTrue(signal(frequency = 110f).diagnostic(CounterTuneStep.PULSE).contains("closer together"))
        val hot = signal(87f, 35f)
        val balanced = signal(87f, 68f)
        val overcooled = signal(87f, 95f)
        assertTrue(hot.diagnostic(CounterTuneStep.COOLING).contains("rises above"))
        assertTrue(overcooled.diagnostic(CounterTuneStep.COOLING).contains("falls short"))
        val position = 0.08f
        assertTrue(abs(hot.sample(position, CounterTuneStep.COOLING).cutter) > abs(balanced.sample(position, CounterTuneStep.COOLING).cutter))
        assertTrue(abs(overcooled.sample(position, CounterTuneStep.COOLING).cutter) < abs(balanced.sample(position, CounterTuneStep.COOLING).cutter))
    }

    @Test fun phaseDescribesTheReturnOnBothSidesOfTheNull() {
        val step = CounterTuneStep.GROUND
        val phases = listOf(0f, 90f, 165f, 180f)
        val readings = phases.map { signal(87f, 68f, it) }
        assertTrue(readings.zipWithNext().all { (a, b) -> a.residual > b.residual })
        phases.zip(readings).forEach { (phase, reading) ->
            assertEquals(reading.diagnostic(step), signal(87f, 68f, 360f - phase).diagnostic(step))
        }
        assertEquals(4, readings.map { it.diagnostic(step) }.distinct().size)
        assertTrue(readings.last().diagnostic(step).contains("cancel"))
    }

    @Test fun sweepSpacingDoesNotJumpWhenTheAnimationLoops() {
        val trace = signal()
        for (i in 0..20) {
            val a = trace.sample(i / 20f, CounterTuneStep.PULSE, 0f)
            val b = trace.sample(i / 20f, CounterTuneStep.PULSE, (2 * kotlin.math.PI).toFloat())
            assertEquals(a.cutter, b.cutter, 0.00001f)
        }
    }

    @Test fun tolerancesAreInclusiveAndRejectJustOutsideValues() {
        assertTrue(signal(85f, 65f, 174f).balanced)
        assertTrue(signal(89f, 71f, 186f).balanced)
        assertFalse(signal(84.9f, 68f, 180f).balanced)
        assertFalse(signal(87f, 64.9f, 180f).balanced)
        assertFalse(signal(87f, 68f, 173.9f).balanced)
    }

    @Test fun animatedTimePhasePreservesDestructiveInterferenceAndDialPitchScalesMonotonically() {
        val quiet = signal(87f, 68f, 180f)
        for (phase in listOf(0f, 0.85f, 2.15f, 4.71f)) {
            for (i in 0..60) {
                assertEquals(0f, quiet.sample(i / 60f, CounterTuneStep.GROUND, phase).combined, 0.0001f)
            }
        }
        val lowPitch = dialPitch(40f, 40f, 120f)
        val midPitch = dialPitch(80f, 40f, 120f)
        val highPitch = dialPitch(120f, 40f, 120f)
        assertTrue(lowPitch < midPitch && midPitch < highPitch)
    }
}
