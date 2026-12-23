package com.example.starborn.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.starborn.domain.environment.EnvironmentalGeometry

/** The two jaws separate on the console. Shape conveys the change even without color or motion. */
@Composable
fun LiftClampDisplay(released: Boolean, geometry: (Float, Float) -> EnvironmentalGeometry) {
    Canvas(Modifier.fillMaxSize().semantics {
        contentDescription = if (released) "Lift clamp open" else "Lift clamp closed"
    }) {
        val art = geometry(size.width, size.height)
        val wide = art.imageWidth > art.imageHeight
        val center = Offset(art.x(if (wide) .495f else .482f, "scene"), art.y(.486f, "scene"))
        val h = art.imageHeight * .076f
        val glow = if (released) Color(0xFF79FFBA) else Color(0xFFFF856C)
        drawRoundRect(Color(0xFF091A24), center - Offset(h, h / 2), Size(2 * h, h), CornerRadius(h * .12f))
        drawCircle(Brush.radialGradient(listOf(glow.copy(alpha = .32f), Color.Transparent),
            center, h * .82f), h * .82f, center)
        drawLine(glow, center - Offset(0f, h * .42f), center + Offset(0f, h * .42f), h * .055f)
        for (side in listOf(-1f, 1f)) {
            val jaw = center + Offset(side * h * (if (released) .67f else .26f), 0f)
            drawLine(glow, jaw - Offset(0f, h * .27f), jaw + Offset(0f, h * .27f), h * .11f)
            for (end in listOf(-1f, 1f)) {
                val tip = jaw + Offset(0f, end * h * .23f)
                drawLine(glow, tip, tip - Offset(side * h * .25f, 0f), h * .10f)
            }
        }
    }
}
