package com.example.starborn.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Static diagrams beside the selectable text work with reduced motion and keyboard input. */
@Composable
fun PressFrame(option: String) {
    val phase = when (option) {
        "step_amber" -> 0
        "correct" -> 1
        "sprint_strobe" -> 2
        else -> return
    }
    Canvas(Modifier.size(48.dp, 38.dp)) {
        val u = size.width / 48f
        val lamp = listOf(Color(0xFFFFBB52), Color(0xFFFF675C), Color.White)[phase]
        fun block(x: Int, y: Int, w: Int, h: Int, c: Color) =
            drawRoundRect(c, Offset(x*u, y*u), Size(w*u, h*u), CornerRadius(u))
        val steel = Color(0xFF8FB3C6)
        block(0,0,48,38,Color(0xFF06111D))
        block(3,31,42,4,steel)
        for (x in 6..42 step 6) drawCircle(Color(0xFF1F3B51),1.3f*u,Offset(x*u,33*u))
        val y = listOf(17,10,25)[phase]
        block(20,1,8,y,steel)
        block(11,y,26,5,lamp)
        block(if (phase == 1) 5 else 15,27,8,4,Color(0xFFF0BA76))
        drawCircle(lamp,3*u,Offset(6*u,6*u))
        if (phase == 1) {
            drawCircle(lamp,3*u,Offset(14*u,6*u))
            for (x in listOf(8f,40f)) drawLine(steel, Offset(x*u,14*u),
                Offset((x + if (x < 24) -5 else 5)*u,19*u),1.5f*u)
        }
    }
}

private val pieces = listOf("zeke", "ghost", "orion", "nova")

@Composable
fun MemoryCrossing(remaining: Set<String>) {
    val lit = pieces.count { it !in remaining }
    Canvas(Modifier.fillMaxWidth().height(48.dp).semantics {
        contentDescription = "Bridge, $lit of 4 steady"
    }) {
        val w = size.width / 4
        val u = size.height / 48f
        pieces.forEachIndexed { i, key ->
            val held = key !in remaining
            val ink = listOf(0xFFFFBA77, 0xFF85E8C1, 0xFF71C8FF, 0xFFFFDF83)[i]
                .let { Color(it).copy(alpha = if (held) 1f else .55f) }
            val x = w*(i+.5f)
            fun pt(dx: Int, y: Int) = Offset(x + dx*u, y*u)
            fun stroke(a: Int,b: Int,c: Int,d: Int) =
                drawLine(ink,pt(a,b),pt(c,d),2.4f*u,StrokeCap.Round)
            drawCircle(ink.copy(alpha = if (held) .17f else .04f),19*u,pt(0,20))
            when(i) {
                0 -> {
                    stroke(-15,23,0,14); stroke(0,14,15,17)
                    stroke(-11,26,1,20); stroke(1,20,13,23)
                    stroke(-8,16,-3,25); stroke(7,14,6,24)
                }
                1 -> {
                    stroke(0,7,0,18); stroke(0,18,-12,29); stroke(0,18,11,23)
                    stroke(11,23,15,30); stroke(0,18,2,31); stroke(-6,23,-15,22)
                }
                2 -> for (j in 0..3) stroke(-13+j%2*5,12+j*5,13-j%2*4,9+j*5)
                3 -> {
                    stroke(-10,31,10,31); stroke(-7,29,-7,14); stroke(7,29,7,14)
                    stroke(-9,14,9,14); stroke(-5,12,0,7); stroke(0,7,5,12)
                    drawCircle(ink,4*u,pt(0,22))
                }
            }
            val dx = if (held) w/2 else w*.28f
            drawLine(ink,Offset(x-dx,42*u),Offset(x+dx,42*u),if(held) 4*u else u)
        }
    }
}
