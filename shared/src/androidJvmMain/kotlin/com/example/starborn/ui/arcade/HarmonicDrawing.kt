package com.example.starborn.ui.arcade

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.starborn.feature.arcade.games.harmonicpulse.HarmonicPulseEngine
import com.example.starborn.feature.arcade.games.harmonicpulse.HarmonicPulseSnapshot
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun DrawScope.drawHarmonicResonance(
    snapshot: HarmonicPulseSnapshot,
    laneColors: List<Color>,
    reducedFlashes: Boolean
) {
    val laneWidth = size.width / HarmonicPulseEngine.LANES
    val strike = HarmonicPulseEngine.STRIKE_LINE_Y * size.height
    val chain = (snapshot.combo / 18f).coerceIn(0f, 1f)
    val overdrive = snapshot.overdriveSeconds > 0f
    val beat = snapshot.barBeat % 1f

    for (lane in 0 until HarmonicPulseEngine.LANES) {
        val x = laneWidth * lane
        val color = laneColors[lane]
        val strength = .06f + chain * .08f + if (overdrive) .055f else 0f
        drawRect(
            Brush.verticalGradient(listOf(color.copy(alpha = .025f), color.copy(alpha = strength)), endY = strike),
            topLeft = Offset(x, 0f),
            size = Size(laneWidth, size.height)
        )
        if (lane > 0) {
            drawLine(Color(0xFF36204F), Offset(x, 0f), Offset(x, strike), 1.dp.toPx())
        }

        val center = Offset(x + laneWidth / 2f, strike)
        val shelf = (size.height - strike)
        val wave = Path()
        val movement = if (reducedFlashes) 0f else snapshot.barBeat + lane * .17f
        repeat(21) { index ->
            val fraction = index / 20f
            val height = sin(fraction * PI).toFloat() * shelf * (.06f + chain * .17f)
            val y = strike + shelf * .57f + cos((fraction * 1.5f - movement) * 2.0 * PI).toFloat() * height
            val waveX = x + fraction * laneWidth
            if (index == 0) wave.moveTo(waveX, y) else wave.lineTo(waveX, y)
        }
        drawPath(wave, color.copy(alpha = .45f + chain * .30f), style = Stroke(1.2.dp.toPx()))

        val receptorRadius = minOf(16.dp.toPx(), laneWidth * .39f)
        val ringAlpha = if (reducedFlashes) .68f else .54f + .13f * (1f - beat)
        val edge = if (overdrive) Color(0xFFFFDCAE) else color
        drawCircle(edge.copy(alpha = ringAlpha), receptorRadius, center, style = Stroke(1.6.dp.toPx()))
        drawCircle(color.copy(alpha = .78f), receptorRadius * .24f, center)
        for (side in listOf(-1f, 1f)) {
            val mark = center + Offset(side * receptorRadius, 0f)
            drawLine(edge.copy(alpha = .75f), mark, mark + Offset(side * receptorRadius * .33f, 0f), 1.6.dp.toPx())
        }

        val age = snapshot.strikeAges.getOrNull(lane) ?: continue
        val decay = (1f - age / HarmonicPulseEngine.STRIKE_EFFECT_SECONDS).coerceIn(0f, 1f)
        if (decay > 0f) {
            val reach = if (reducedFlashes) 1.12f else 1.13f + (1f - decay) * .45f
            drawCircle(
                edge.copy(alpha = decay * if (reducedFlashes) .55f else .84f),
                receptorRadius * reach,
                center,
                style = Stroke(2.dp.toPx())
            )
        }
    }
}
