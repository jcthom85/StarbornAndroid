package com.example.starborn.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.starborn.domain.environment.EnvironmentalGeometry
import com.example.starborn.feature.exploration.presentation.NormalizedRect

/** Three static brass rounds on the shelf. Use the same plate coordinates as the tap target. */
@Composable
fun RidgeCasings(bounds: NormalizedRect, geometry: (Float, Float) -> EnvironmentalGeometry) {
    Canvas(Modifier.fillMaxSize()) {
        val plate = geometry(size.width, size.height)
        val x = plate.x((bounds.left + bounds.right) / 2, "scene")
        val y = plate.y((bounds.top + bounds.bottom) / 2, "scene")
        val r = plate.imageHeight * .004f
        fun casing(dx: Float, dy: Float, angle: Float) {
            val p = Offset(x + dx * r, y + dy * r)
            rotate(angle, p) {
                val end = p + Offset(4.5f * r, 0f)
                drawLine(Color(0xB51D1220), p, end, r * 2.5f)
                drawLine(Color(0xFFC08039), p, end, r * 1.8f)
                drawLine(Color(0xFFFFDF98), p - Offset(0f, r * .4f), end - Offset(0f, r * .4f), r * .5f)
                drawCircle(Color(0xFFFADB8D), r, p)
                drawCircle(Color(0xFF55372A), r * .5f, p)
            }
        }
        casing(-6f, -2f, 18f)
        casing(-2f, 3f, -27f)
        casing(2f, -3f, 52f)
    }
}
