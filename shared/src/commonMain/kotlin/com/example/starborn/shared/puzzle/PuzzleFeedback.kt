package com.example.starborn.shared.puzzle

enum class PuzzleCueKind {
    DIAL_TICK,
    STAGE_LOCK,
    CANCELLATION,
    SIMULATION_STEP,
    CHOIR_VOICE,
    CHOIR_CHORD,
    SUBMIT_SUCCESS,
    SUBMIT_ERROR
}

fun dialPitch(value: Float, min: Float, max: Float): Float {
    val span = (max - min).takeIf { it > 0f } ?: return 1f
    val normalized = ((value - min) / span).coerceIn(0f, 1f)
    return 0.82f + normalized * 0.48f
}
