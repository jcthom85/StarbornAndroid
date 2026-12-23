package com.example.starborn.ui.cinematic

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope

// The last point is Nova's loose connection. The sky completes the pattern.
private val constellation = listOf(
    Offset(-.33f, .01f), Offset(-.23f, -.04f), Offset(-.15f, .04f),
    Offset(-.07f, .005f), Offset(.03f, -.09f), Offset(.12f, -.04f),
    Offset(.22f, .02f), Offset(.32f, -.07f)
)

internal fun DrawScope.drawNovaStars(seconds: Float, projected: Boolean) {
    val span = size.minDimension
    val drift = if (projected) .08f * (seconds / 4f).coerceIn(0f, 1f) - .04f else 0f
    val origin = Offset(size.width * .5f, size.height * if (projected) .268f else .42f)
    if (projected) {
        // The tin and Nova's hand are already lit in the dedicated still.
        drawRect(Brush.verticalGradient(listOf(Color(0x44040B20), Color.Transparent),
            endY = size.height * .52f))
    } else {
        // A trace of the red Shield stays between the pod and the stars.
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC210714)),
            startY = size.height * .62f, endY = size.height))
    }
    constellation.forEachIndexed { index, point ->
        val loose = projected && index == constellation.lastIndex
        val intensity = when {
            !loose -> 1f
            seconds < .55f -> .86f
            seconds < .85f -> .86f * (.85f - seconds) / .30f
            seconds < 1.25f -> 0f
            else -> (.6f - kotlin.math.abs(seconds - 1.5f) * 2.4f).coerceAtLeast(0f)
        }
        if (intensity <= 0f) return@forEachIndexed
        val center = origin + Offset(point.x + drift, point.y - drift * .2f) * span
        val radius = span * (if (projected) .011f else .0034f) * (1f - index % 3 * .14f)
        val tint = if (projected) Color(0xFFFFCD7E) else Color(0xFFA8E2FF)
        drawCircle(Brush.radialGradient(listOf(tint.copy(alpha = if (projected) .68f else .43f), Color.Transparent),
            center, radius * 6f), radius * 6f, center, alpha = intensity)
        drawCircle(Color(0xFFFFFCDE), radius, center, alpha = intensity)
    }
}
