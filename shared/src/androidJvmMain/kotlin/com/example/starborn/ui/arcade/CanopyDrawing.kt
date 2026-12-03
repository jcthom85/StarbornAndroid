package com.example.starborn.ui.arcade

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import com.example.starborn.feature.arcade.games.canopyhopper.CanopyDirection
import com.example.starborn.feature.arcade.games.canopyhopper.CanopyHazard
import com.example.starborn.feature.arcade.games.canopyhopper.CanopyHopperSnapshot
import com.example.starborn.feature.arcade.games.canopyhopper.CanopyPlatform
import kotlin.math.PI
import kotlin.math.sin

private val LeafEdge = Color(0xFF86D891)
private val BogShadow = Color(0xFF092720)
private val ThreatEdge = Color(0xFFFF9C61)

fun DrawScope.drawCanopyNest(x: Float, sx: Float, sy: Float, occupied: Boolean) {
    translate(x, 0f) {
        scale(sx, sy, Offset.Zero) {
            val bowl = Path().apply {
                moveTo(2f, 11f)
                quadraticTo(16f, 3f, 30f, 11f)
                quadraticTo(28f, 31f, 16f, 31f)
                quadraticTo(4f, 31f, 2f, 11f)
                close()
            }
            drawPath(bowl, Color(0xFF2F3223))
            drawPath(bowl, Color(0xFFA98A4A), style = Stroke(1.5f))
            drawOval(BogShadow, Offset(6f, 10f), Size(20f, 13f))
            drawLine(Color(0xFF80643F), Offset(7f, 24f), Offset(24f, 27f), 1.5f)
            if (occupied) {
                drawOval(LeafEdge, Offset(12f, 10f), Size(8f, 12f))
                drawCircle(Color(0xFFEAFFB6), 2f, Offset(15f, 14f))
            } else {
                drawOval(LeafEdge.copy(alpha = .72f), Offset(11f, 13f), Size(10f, 7f), style = Stroke(1f))
            }
        }
    }
}

fun DrawScope.drawCanopyPlatform(platform: CanopyPlatform, sx: Float, sy: Float) {
    val width = platform.width
    translate(platform.x * sx, (platform.lane * 36f + 5f) * sy) {
        scale(sx, sy, Offset.Zero) {
            drawOval(Color(0x72041210), Offset(0f, 18f), Size(width, 11f))
            when {
                platform.isLilypad -> {
                    val pad = Path().apply {
                        moveTo(width, 13f)
                        cubicTo(width, 28f, 0f, 29f, 0f, 13f)
                        cubicTo(0f, 0f, width - 4f, -1f, width - 2f, 8f)
                        lineTo(width * .60f, 13f)
                        close()
                    }
                    drawPath(pad, Color(0xFF326B42))
                    drawPath(pad, LeafEdge, style = Stroke(1.4f))
                    val joint = Offset(width * .60f, 13f)
                    drawLine(LeafEdge.copy(alpha = .58f), Offset(6f, 10f), joint, 1f)
                    drawLine(LeafEdge.copy(alpha = .58f), Offset(12f, 22f), joint, 1f)
                    drawLine(LeafEdge.copy(alpha = .58f), Offset(width - 8f, 20f), joint, 1f)
                }
                platform.isEel -> {
                    val edge = when {
                        platform.electrified -> Color(0xFFA5F6FF)
                        platform.charging -> Color(0xFFFFCE6B)
                        else -> LeafEdge
                    }
                    val eel = Path().apply {
                        moveTo(0f, 17f)
                        cubicTo(12f, 1f, 18f, 19f, width - 16f, 6f)
                        quadraticTo(width, 0f, width, 12f)
                        cubicTo(width - 2f, 28f, 14f, 15f, 0f, 22f)
                        close()
                    }
                    drawPath(eel, Color(0xFF413456))
                    drawPath(eel, edge, style = Stroke(1.6f))
                    drawCircle(edge, 2f, Offset(width - 6f, 10f))
                    if (platform.electrified || platform.charging) {
                        val charge = Path().apply {
                            moveTo(12f, 18f)
                            lineTo(19f, 9f)
                            lineTo(24f, 15f)
                            lineTo(31f, 5f)
                            lineTo(36f, 12f)
                        }
                        drawPath(charge, edge, style = Stroke(2.1f, cap = StrokeCap.Round))
                    }
                }
                else -> {
                    drawRoundRect(Color(0xFF674928), size = Size(width, 26f), cornerRadius = CornerRadius(6f))
                    drawRoundRect(Color(0xFFC2975B), size = Size(width, 26f), cornerRadius = CornerRadius(6f), style = Stroke(1.35f))
                    drawRoundRect(Color(0xFF678846), Offset(5f, 3f), Size(width - 16f, 6f), CornerRadius(3f))
                    drawLine(Color(0xFFAC7546), Offset(5f, 19f), Offset(width - 10f, 19f), 1.5f, StrokeCap.Round)
                    drawOval(Color(0xFFBB8956), Offset(width - 13f, 3f), Size(10f, 20f))
                    drawOval(Color(0xFF61442B), Offset(width - 11f, 7f), Size(6f, 12f), style = Stroke(1.2f))
                }
            }
        }
    }
}

fun DrawScope.drawCanopyHazard(hazard: CanopyHazard, sx: Float, sy: Float, elapsed: Float, reducedFlashes: Boolean) {
    val width = hazard.width
    translate(hazard.x * sx, (hazard.lane * 36f + 6f) * sy) {
        scale(sx, sy, Offset.Zero) {
            val direction = if (hazard.speed < 0f) -1f else 1f
            scale(direction, 1f, Offset(width / 2f, 12f)) {
                drawOval(Color(0x82070907), Offset(0f, 17f), Size(width, 9f))
                when (hazard.type) {
                    "skimmer" -> {
                        val wing = Path().apply {
                            moveTo(0f, 10f)
                            lineTo(9f, 2f)
                            lineTo(width, 12f)
                            lineTo(9f, 22f)
                            close()
                        }
                        drawPath(wing, Color(0xFF8B3528))
                        drawPath(wing, ThreatEdge, style = Stroke(1.5f))
                        drawLine(Color(0xFFFFD67D), Offset(8f, 12f), Offset(width - 5f, 12f), 2f, StrokeCap.Round)
                    }
                    "centipede" -> {
                        repeat(5) { segment ->
                            val x = segment * (width - 11f) / 4f
                            val leg = if (reducedFlashes) 0f else sin(elapsed * 18f + segment) * 2f
                            drawLine(ThreatEdge, Offset(x + 5f, 7f), Offset(x + 4f + leg, 2f), 1.4f)
                            drawLine(ThreatEdge, Offset(x + 5f, 17f), Offset(x + 4f - leg, 22f), 1.4f)
                            drawOval(Color(0xFF9B542B), Offset(x, 6f), Size(11f, 12f))
                            drawOval(ThreatEdge, Offset(x, 6f), Size(11f, 12f), style = Stroke(1.2f))
                        }
                        drawCircle(Color(0xFFFFDE9E), 1.7f, Offset(width - 4f, 11f))
                    }
                    else -> {
                        val stride = if (reducedFlashes) 0f else sin(elapsed * 14f + hazard.id) * 3f
                        drawLine(ThreatEdge, Offset(14f, 14f), Offset(9f + stride, 23f), 2.4f, StrokeCap.Round)
                        drawLine(ThreatEdge, Offset(width - 16f, 14f), Offset(width - 10f - stride, 23f), 2.4f, StrokeCap.Round)
                        val back = Path().apply {
                            moveTo(0f, 12f)
                            lineTo(12f, 8f)
                            lineTo(20f, 3f)
                            lineTo(34f, 7f)
                            lineTo(width - 8f, 4f)
                            lineTo(width, 12f)
                            lineTo(width - 9f, 18f)
                            lineTo(13f, 18f)
                            close()
                        }
                        drawPath(back, Color(0xFF693043))
                        drawPath(back, ThreatEdge, style = Stroke(1.5f))
                        drawCircle(Color(0xFFFFDA86), 2f, Offset(width - 8f, 10f))
                    }
                }
            }
        }
    }
}

fun DrawScope.drawBogHopper(snapshot: CanopyHopperSnapshot, sx: Float, sy: Float) {
    val arc = sin(snapshot.hopProgress * PI).toFloat().coerceAtLeast(0f)
    val x = snapshot.hopperPixelX * sx
    val y = snapshot.hopperPixelY * sy
    drawOval(Color(0x9905120F), Offset(x - 12f * sx, y - 5f * sy), Size(24f * sx, 10f * sy))
    val heading = when (snapshot.facing) {
        CanopyDirection.UP -> 0f
        CanopyDirection.RIGHT -> 90f
        CanopyDirection.DOWN -> 180f
        CanopyDirection.LEFT -> 270f
    }
    translate(x, y - arc * 9f * sy) {
        scale(sx, sy, Offset.Zero) {
            rotate(heading, Offset.Zero) {
                scale(1f - arc * .16f, 1f + arc * .23f, Offset.Zero) {
                    for (side in listOf(-1, 1)) {
                        val haunchX = 7f * side
                        drawOval(LeafEdge, Offset(haunchX - 3.7f, 1f + arc * 3f), Size(7.4f, 10f))
                        drawOval(Color(0xFF26784C), Offset(haunchX - 2.5f, 2f + arc * 3f), Size(5f, 7f))
                    }
                    drawOval(BogShadow, Offset(-8.6f, -10.8f), Size(17.2f, 21.5f))
                    drawOval(Color(0xFF3DB36C), Offset(-7.5f, -10f), Size(15f, 19f))
                    drawOval(Color(0xFF9CDD77), Offset(-4.5f, -4f), Size(9f, 10.5f))
                    for (eyeX in listOf(-5f, 5f)) {
                        drawCircle(LeafEdge, 3.5f, Offset(eyeX, -7.8f))
                        drawCircle(Color(0xFFFFEDB3), 2.5f, Offset(eyeX, -8.5f))
                        drawOval(BogShadow, Offset(eyeX - 1.5f, -9.4f), Size(3f, 1.7f))
                    }
                }
            }
        }
    }
}
