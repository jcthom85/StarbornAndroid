package com.example.starborn.ui.arcade

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.starborn.feature.arcade.games.slagcatcher.SlagCatcherEngine
import com.example.starborn.feature.arcade.games.slagcatcher.SlagCatcherSnapshot
import com.example.starborn.feature.arcade.games.slagcatcher.SlagItemType
import kotlin.math.abs
import kotlin.math.sin

private val FurnaceRim = Color(0xFFFFCD82)
private val DarkSteel = Color(0xFF332325)
private val Steam = Color(0xFFD3ECF8)

fun DrawScope.drawSlagCrucibles(snapshot: SlagCatcherSnapshot, reducedFlashes: Boolean) {
    val width = snapshot.paddleWidth * size.width
    val center = snapshot.paddleX * size.width
    val rim = size.height * .88f
    val bodyHeight = minOf(24.dp.toPx(), size.height * .075f)
    val heat = (snapshot.heat / SlagCatcherEngine.MAX_HEAT).coerceIn(0f, 1f)

    if (snapshot.steamVentingSeconds > 0f) {
        val age = 1f - snapshot.steamVentingSeconds / SlagCatcherEngine.STEAM_SECONDS
        for (nozzle in listOf(-1f, 1f)) {
            val start = Offset(center + nozzle * width * .36f, rim)
            val jetHeight = bodyHeight * (.6f + age * 1.85f)
            val spread = width * (.045f + age * .13f)
            val jet = Path().apply {
                moveTo(start.x - spread * .37f, start.y)
                quadraticTo(start.x + nozzle * width * .06f - spread, start.y - jetHeight * .65f, start.x + nozzle * spread, start.y - jetHeight)
                quadraticTo(start.x + nozzle * width * .17f + spread, start.y - jetHeight * .65f, start.x + spread * .37f, start.y)
                close()
            }
            val opacity = if (reducedFlashes) .30f else .60f
            drawPath(jet, Brush.verticalGradient(
                listOf(Steam.copy(alpha = 0f), Steam.copy(alpha = opacity * (1f - age))),
                startY = start.y - jetHeight, endY = start.y
            ))
        }
    }

    for (index in snapshot.buckets - 1 downTo 0) {
        val y = rim + index * bodyHeight * .37f
        val half = width * (.5f - index * .045f)
        val cup = Path().apply {
            moveTo(center - half, y)
            lineTo(center + half, y)
            lineTo(center + half * .78f, y + bodyHeight)
            lineTo(center - half * .78f, y + bodyHeight)
            close()
        }
        drawPath(cup, Brush.verticalGradient(listOf(Color(0xFFAD7550), DarkSteel), y, y + bodyHeight))
        val rimColor = if (index == 0) FurnaceRim else Color(0xFFBF8B5D)
        drawPath(cup, rimColor, style = Stroke(1.4.dp.toPx()))
        if (index == 0) {
            val well = Size(width * .88f, bodyHeight * .30f)
            val opening = Offset(center - well.width / 2f, y + bodyHeight * .07f)
            drawRoundRect(Color(0xFF241414), opening, well, CornerRadius(bodyHeight * .19f))
            drawRoundRect(Color(0xFFFF6D39).copy(alpha = .16f + heat * .8f), opening, well, CornerRadius(bodyHeight * .19f))
            for (mount in listOf(-1f, 1f)) {
                drawCircle(FurnaceRim, bodyHeight * .078f, Offset(center + mount * half * .68f, y + bodyHeight * .67f))
            }
        }
    }

    for (impact in snapshot.impacts) {
        val age = ((snapshot.elapsedSeconds - impact.time) / SlagCatcherEngine.IMPACT_SECONDS).coerceIn(0f, 1f)
        val at = Offset(impact.x * size.width, rim)
        val color = when {
            impact.bucketLost -> Color(0xFFFF7653)
            impact.type == SlagItemType.TITANIUM_INGOT -> Color(0xFF8EDFFF)
            impact.type == SlagItemType.PRISMATIC_CORE -> Color(0xFF83F0BD)
            else -> FurnaceRim
        }
        val marks = if (reducedFlashes) 3 else if (impact.bucketLost) 9 else 6
        val opacity = (1f - age) * if (reducedFlashes) .60f else .88f
        for (mark in 0 until marks) {
            val across = mark.toFloat() / (marks - 1) * 2f - 1f
            val scale = if (reducedFlashes) .55f else 1f
            val travel = Offset(across * width * (.09f + age * .35f), -bodyHeight * (.30f + sin(age * 2.4f) * (1.7f - abs(across))))
            val tip = at + travel * scale
            drawLine(color.copy(alpha = opacity), tip, tip - travel * .19f, 1.65.dp.toPx(), StrokeCap.Round)
        }
    }
}
