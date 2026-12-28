package com.example.starborn.shared.puzzle

import kotlin.math.abs

/** Visual diagnostics use the same ranges and tolerances as puzzle submission. */
class PrismOptics(val dials: List<SignalDial>) {
    val angle = dials.first { it.id == "angle" }
    val focus = dials.first { it.id == "freq" }
    val glow = dials.first { it.id == "lux" }

    val ready: Boolean get() = angle.matched && focus.matched && glow.matched

    val aimOffset: Float
        get() = if (angle.matched) 0f else
            ((angle.value - angle.target) / (angle.max - angle.min)).coerceIn(-1f, 1f)

    /** Unsigned dispersion magnitude (0..1) preserved for tolerance checks. */
    val fringe: Float
        get() = if (focus.matched) 0f else
            (abs(focus.value - focus.target) / (focus.max - focus.min)).coerceIn(0f, 1f)

    /**
     * Signed focus delta (-1..1):
     * - Negative (< 0): under-focused — dispersion rays fan out wide without crossing.
     * - Positive (> 0): over-focused — rays cross a mid-beam focal point and invert past it.
     */
    val signedFringe: Float
        get() = if (focus.matched) 0f else
            ((focus.value - focus.target) / (focus.max - focus.min)).coerceIn(-1f, 1f)

    /** Effective luminance at the iris drops when a defocused beam spills outside the aperture. */
    val effectiveGlow: Float
        get() = (glow.value - fringe * 22f).coerceIn(glow.min, glow.max)

    /** Non-color intensity state: -1 = dim/under-powered, 0 = balanced, +1 = overloaded/blooming. */
    val glowState: Int
        get() = when {
            abs(effectiveGlow - glow.target) <= glow.tolerance -> 0
            effectiveGlow < glow.target -> -1
            else -> 1
        }

    fun axisStatus(id: String): String = when (id) {
        "angle" -> when {
            angle.matched -> "Centered"
            angle.value < angle.target -> "Left"
            else -> "Right"
        }
        "freq" -> when {
            focus.matched -> "Focused"
            focus.value < focus.target -> "Wide"
            else -> "Crossed"
        }
        "lux" -> when (glowState) {
            0 -> "Balanced"
            -1 -> "Dim"
            else -> "Overloaded"
        }
        else -> ""
    }

    val feedback: String
        get() = when {
            !angle.matched -> if (angle.value < angle.target) "Beam left of receiver." else "Beam right of receiver."
            !focus.matched -> if (focus.value < focus.target) "Wide fringe." else "Crossed fringe."
            !glow.matched -> if (glow.value < glow.target) "Receiver dim." else "Receiver overloaded."
            else -> "Beam centered, fringe closed, receiver steady."
        }

    val hint: String
        get() = when {
            !angle.matched -> if (angle.value < angle.target) "Beam left of receiver. Turn refraction up." else "Beam right of receiver. Turn refraction down."
            !focus.matched -> if (focus.value < focus.target) "Wide fringe (under-focused). Increase crystal spacing." else "Crossed fringe (over-focused). Reduce crystal spacing."
            !glow.matched -> if (glow.value < glow.target) "Receiver dim. Increase glow." else "Receiver overloaded. Reduce glow."
            else -> "Beam centered, fringe closed, receiver steady. Capture the light."
        }
}
