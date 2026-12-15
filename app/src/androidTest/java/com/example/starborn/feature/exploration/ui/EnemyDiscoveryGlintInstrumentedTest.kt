package com.example.starborn.feature.exploration.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.math.abs

class EnemyDiscoveryGlintInstrumentedTest {
    @get:Rule val compose = createComposeRule()

    @Test fun glintStaysOnTheSpriteEdgeAndPlaysOnce() {
        var ready by mutableStateOf(false)
        var reduceMotion by mutableStateOf(false)
        var sprite by mutableStateOf("enemy")

        compose.mainClock.autoAdvance = false
        compose.setContent {
            Box(Modifier.size(100.dp).background(Color.Black).testTag("sprite-frame")) {
                Canvas(Modifier.matchParentSize().enemyDiscoveryGlint(sprite, ready, reduceMotion)) {
                    drawRect(
                        color = Color.DarkGray,
                        topLeft = Offset(size.width * 0.2f, size.height * 0.2f),
                        size = Size(size.width * 0.6f, size.height * 0.6f)
                    )
                }
            }
        }
        fun frame() = compose.onNodeWithTag("sprite-frame").captureToImage().toPixelMap()
        fun updatedPixels(baseline: PixelMap, current: PixelMap): List<Pair<Int, Int>> = buildList {
            for (y in 0 until baseline.height) {
                for (x in 0 until baseline.width) {
                    val before = baseline[x, y]
                    val after = current[x, y]
                    if (maxOf(
                            abs(before.red - after.red),
                            abs(before.green - after.green),
                            abs(before.blue - after.blue)
                        ) > 0.02f
                    ) add(x to y)
                }
            }
        }

        val still = frame()
        compose.runOnIdle { ready = true }
        compose.mainClock.advanceTimeBy(220)
        val lit = updatedPixels(still, frame())
        assertFalse("A visible edge should catch the glint", lit.isEmpty())
        val unexpected = lit.filterNot { (x, y) ->
            x >= still.width * 0.76f && still[x, y] != Color.Black
        }
        assertTrue("The glint stays at the right edge. Unexpected pixels: ${unexpected.take(8)}", unexpected.isEmpty())

        compose.mainClock.advanceTimeBy(440)
        assertEquals(emptyList<Pair<Int, Int>>(), updatedPixels(still, frame()))
        compose.runOnIdle { ready = false }
        compose.mainClock.advanceTimeByFrame()
        compose.runOnIdle { ready = true }
        compose.mainClock.advanceTimeBy(220)
        assertEquals(emptyList<Pair<Int, Int>>(), updatedPixels(still, frame()))

        compose.runOnIdle {
            sprite = "new-enemy"
            reduceMotion = true
        }
        compose.mainClock.advanceTimeBy(220)
        assertEquals(emptyList<Pair<Int, Int>>(), updatedPixels(still, frame()))
        compose.runOnIdle { reduceMotion = false }
        compose.mainClock.advanceTimeBy(220)
        assertEquals(emptyList<Pair<Int, Int>>(), updatedPixels(still, frame()))
    }
}
