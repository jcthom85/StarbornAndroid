package com.example.starborn.ui.arcade

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import com.example.starborn.feature.arcade.games.spireinfiltrator.InfiltratorDir
import com.example.starborn.feature.arcade.games.spireinfiltrator.Sentinel
import com.example.starborn.feature.arcade.games.spireinfiltrator.SentinelState

fun DrawScope.drawSpireSentinel(sentinel: Sentinel, sx: Float, sy: Float, overclockSeconds: Float) {
    val center = Offset(sentinel.pixelX * sx, sentinel.pixelY * sy)
    if (sentinel.state == SentinelState.DEREFERENCED) {
        drawCircle(Color(0x6656D6ED), radius = 4f * sx, center = center, style = Stroke(1.25f * sx))
        return
    }
    val silhouette = when (sentinel.name) {
        "Red" -> listOf(Offset(0f, -9f), Offset(8f, 5f), Offset(0f, 3f), Offset(-8f, 5f))
        "Cyan" -> listOf(Offset(-8f, -6f), Offset(8f, -6f), Offset(8f, 4f), Offset(4f, 8f), Offset(-4f, 8f), Offset(-8f, 4f))
        "Gold" -> listOf(Offset(-8f, -2f), Offset(-4f, -8f), Offset(4f, -8f), Offset(8f, -2f), Offset(5f, 7f), Offset(-5f, 7f))
        else -> listOf(Offset(0f, -8f), Offset(8f, 0f), Offset(0f, 8f), Offset(-8f, 0f))
    }
    val identity = when (sentinel.name) {
        "Red" -> Color(0xFFFF5975)
        "Cyan" -> Color(0xFF57E4FF)
        "Gold" -> Color(0xFFFFCD6B)
        else -> Color(0xFFCD86FF)
    }
    val vulnerable = sentinel.state == SentinelState.VULNERABLE
    val edge = if (vulnerable) Color(0xFFA7BDFF) else identity
    val face = when (sentinel.dir) {
        InfiltratorDir.RIGHT -> 90f
        InfiltratorDir.DOWN -> 180f
        InfiltratorDir.LEFT -> 270f
        else -> 0f
    }

    translate(center.x, center.y) {
        scale(sx, sy, Offset.Zero) {
            if (vulnerable && overclockSeconds <= 2f) {
                drawCircle(Color(0xFFFFCC66), radius = 9.3f, center = Offset.Zero, style = Stroke(1.25f))
            }
            rotate(face, Offset.Zero) {
                val frame = Path().apply {
                    moveTo(silhouette.first().x, silhouette.first().y)
                    for (point in silhouette.drop(1)) lineTo(point.x, point.y)
                    close()
                }
                drawPath(frame, edge.copy(alpha = .40f))
                drawPath(frame, edge, style = Stroke(1.45f))
                if (vulnerable) {
                    drawCircle(edge, 2.4f, Offset.Zero, style = Stroke(1.35f))
                } else {
                    // The visor points along the direction of travel.
                    drawRoundRect(Color(0xFFF5FBFF), Offset(-2.9f, -3.6f), Size(5.8f, 2.4f), CornerRadius(1f))
                }
            }
        }
    }
}
