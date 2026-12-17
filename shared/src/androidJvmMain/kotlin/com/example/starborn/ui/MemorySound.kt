package com.example.starborn.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Timings match the two transients baked into each mono cue, including the
 * 45 ms lead-in. Both marks remain visible after the second strike. */
enum class MemorySound(val cue: String, val caption: String, val gapMs: Long) {
    WRENCH("sfx_jed_bench_taps", "Wrench · tap, tap", 320),
    INTAKE("sfx_astra_intake", "Loose bolt · knock … knock", 470);

    companion object {
        fun forCue(id: String?) = entries.firstOrNull { it.cue == id }
    }
}

@Composable
fun MemorySoundCaption(sound: MemorySound, steady: Boolean) {
    var strikes by remember(sound, steady) { mutableIntStateOf(if (steady) 2 else 0) }
    LaunchedEffect(sound, steady) {
        if (steady) return@LaunchedEffect
        delay(45)
        strikes = 1
        delay(sound.gapMs)
        strikes = 2
    }
    val vibration = remember(sound) { Animatable(0f) }
    LaunchedEffect(strikes, steady) {
        if (!steady && strikes > 0 && sound == MemorySound.INTAKE) {
            vibration.animateTo(0f, keyframes {
                durationMillis = 135
                -1.8f at 16
                1.4f at 44
                -.8f at 77
            })
        } else vibration.snapTo(0f)
    }
    val brass = Color(0xFFFFCB83)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(Modifier.size(46.dp, 17.dp).semantics {
            contentDescription = if (sound == MemorySound.WRENCH) "Two even taps" else "Two uneven knocks"
        }) {
            drawLine(brass.copy(alpha = .35f), Offset(0f, center.y), Offset(size.width, center.y), 1.dp.toPx())
            repeat(2) { beat ->
                val x = size.width * (if (beat == 0) .18f else if (sound == MemorySound.WRENCH) .67f else .81f)
                val height = center.y * (if (beat == 1 && sound == MemorySound.INTAKE) .55f else .93f)
                val ink = brass.copy(alpha = if (beat < strikes) 1f else .18f)
                for (i in -1..1) {
                    val bar = Offset(x + i * 3.dp.toPx(), center.y + vibration.value.dp.toPx())
                    val dy = Offset(0f, if (i == 0) height else height * .39f)
                    drawLine(ink, bar - dy, bar + dy, 1.6.dp.toPx(), StrokeCap.Round)
                }
            }
        }
        Text(sound.caption, color = brass, style = MaterialTheme.typography.labelMedium)
    }
}
