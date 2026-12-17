package com.example.starborn.shared.puzzle

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween

/** The score, the silent readout and playback all use the player's current phrase. */
internal data class ChoirPhrase(val entry: Int, val interval: Int, val breath: Int) {
    val voices = listOf("Orion", "Gh0st", null, "Zeke")
    val covered = voices.getOrNull(entry)
    val novaPitch = when (interval) {
        0 -> 1f
        2 -> .8f
        else -> 1.5f
    }

    fun pitchAt(measure: Int): Float? = when (measure) {
        entry -> novaPitch
        0 -> 1f
        1 -> 1.25f
        3 -> when (breath) {
            0 -> null
            2 -> novaPitch
            else -> 1.67f
        }
        else -> null
    }

    val readout: String get() = listOfNotNull(
        when {
            covered != null -> "Nova covers $covered."
            entry == 2 -> "Nova fills the gap."
            else -> null
        },
        when (interval) {
            0 -> "Her note matches Orion’s."
            1 -> "She harmonizes with Orion."
            2 -> "Her note goes flat."
            else -> null
        },
        when (breath) {
            0 -> "Zeke’s answer cuts off."
            1 -> if (entry == 3) null else "Zeke answers."
            2 -> "The swell buries Zeke."
            else -> null
        }
    ).joinToString(" ").ifEmpty { "Choose where Nova comes in." }
}

fun choirSelectionPitch(id: String, index: Int): Float = when (id) {
    "entry" -> listOf(1f, 1.25f, 1.5f, 1.67f)[index]
    "interval" -> ChoirPhrase(-1, index, -1).novaPitch
    else -> listOf(1.12f, 1.33f, .88f)[index]
}

/** Keep touch and keyboard submissions on the same four beats. */
suspend fun playChoicePreview(
    panel: ChoicePuzzlePanel?,
    animation: Animatable<Float, AnimationVector1D>,
    reducedMotion: Boolean,
    value: (String) -> Float,
    cue: (PuzzleCueKind, Float) -> Unit
) {
    animation.snapTo(0f)
    if (panel == null || (reducedMotion && panel != ChoicePuzzlePanel.CHOIR_LOCK)) {
        animation.snapTo(1f)
        return
    }
    val phrase = if (panel == ChoicePuzzlePanel.CHOIR_LOCK) ChoirPhrase(
        value("entry").toInt(), value("interval").toInt(), value("breath").toInt()
    ) else null
    fun playBeat(beat: Int) {
        if (phrase != null) {
            phrase.pitchAt(beat)?.let { cue(PuzzleCueKind.CHOIR_VOICE, it) }
        } else {
            cue(PuzzleCueKind.SIMULATION_STEP, if (beat == 0) .92f else .96f + beat * .12f)
        }
    }
    if (reducedMotion) {
        repeat(4) {
            playBeat(it)
            kotlinx.coroutines.delay(220)
        }
        return
    }
    playBeat(0)
    var last = 0
    animation.animateTo(1f, tween(if (phrase == null) 720 else 880, easing = LinearEasing)) {
        val beat = (this.value * 4).toInt().coerceAtMost(3)
        if (beat > last) {
            playBeat(beat)
            last = beat
        }
    }
}
