package com.example.starborn.desktop

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.desktop.ui.DesktopBitmapPainter
import com.example.starborn.desktop.ui.rememberDesktopAssetPainter
import com.example.starborn.domain.environment.EnvironmentalGeometry
import com.example.starborn.ui.AnsweringLamps
import com.example.starborn.ui.LiftClampDisplay
import org.junit.Rule
import org.junit.Test
import java.io.File
import javax.imageio.ImageIO

class DesktopMineDetailsTest {
    @get:Rule val compose = createComposeRule()

    @OptIn(ExperimentalTestApi::class)
    @Test fun staticArtShowsTheClampAndOptionalShiftWithoutRequiringAnimation() {
        val assets = DesktopAssetProvider()
        val bay = mutableStateOf(false)
        val changed = mutableStateOf(false)
        val wide = mutableStateOf(true)
        val dir = File("build/reports/desktop/screenshots").apply { mkdirs() }
        val ending = setOf("ms_w1_mq04_complete", "ms_w1_warden_defeated")
        compose.setContent {
            val room = if (bay.value) "launch_bay" else "admin_security"
            val path = if (wide.value) "images/desktop/rooms" else "images/rooms"
            val painter = rememberDesktopAssetPainter("$path/world_1/upgraded/$room.webp", assets)
            if (painter !is DesktopBitmapPainter) return@setContent
            val size = if (wide.value) Modifier.requiredSize(896.dp, 504.dp) else Modifier.requiredSize(324.dp, 720.dp)
            Box(size.testTag("art")) {
                Image(painter, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                val geometry = { w: Float, h: Float ->
                    EnvironmentalGeometry.fit(w, h, painter.intrinsicSize.width, painter.intrinsicSize.height, crop = true)
                }
                if (bay.value) {
                    AnsweringLamps(if (changed.value) ending + "ms_w1_roll_restored" else ending,
                        seen = true, reducedMotion = true, markSeen = { error("Should not replay") }, geometry)
                } else LiftClampDisplay(changed.value, geometry)
            }
        }
        val art = compose.onNodeWithTag("art")
        for (landscape in listOf(true, false)) {
            for (scene in listOf("locked", "released", "lamps", "roll")) {
                compose.runOnIdle {
                    wide.value = landscape
                    bay.value = scene == "lamps" || scene == "roll"
                    changed.value = scene == "released" || scene == "roll"
                }
                compose.waitUntil(10_000) {
                    compose.onAllNodesWithTag("art").fetchSemanticsNodes().isNotEmpty()
                }
                val desc = when (scene) {
                    "locked" -> "Lift clamp closed"
                    "released" -> "Lift clamp open"
                    "lamps" -> "Three workers on the galleries answer Jed’s lamp."
                    else -> "Three workers on the galleries answer Jed’s lamp. The first lights a strip marked 4-C."
                }
                compose.onNodeWithContentDescription(desc).assertExists()
                val format = if (landscape) "wide" else "portrait"
                ImageIO.write(art.captureToImage().toAwtImage(), "png", File(dir, "mine-$format-$scene.png"))
            }
        }
    }
}
