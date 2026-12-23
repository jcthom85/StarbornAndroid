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
import com.example.starborn.ui.AnsweringLampReveal
import com.example.starborn.ui.AnsweringLamps
import com.example.starborn.ui.LiftClampDisplay
import org.junit.Rule
import org.junit.Test
import java.io.File
import javax.imageio.ImageIO

class DesktopMineDetailsTest {
    @get:Rule val compose = createComposeRule()

    @Test fun answeringLampsLightThePaintedLanternsOnce() {
        val assets = DesktopAssetProvider()
        val ending = setOf("ms_w1_mq04_complete", "ms_w1_warden_defeated")
        val milestones = mutableStateOf(ending - "ms_w1_mq04_complete")
        val seen = mutableStateOf(false)
        val inBay = mutableStateOf(true)
        val reduced = mutableStateOf(false)
        val dir = File("build/reports/desktop/screenshots").apply { mkdirs() }
        compose.mainClock.autoAdvance = false
        compose.setContent {
            if (inBay.value) {
                AnsweringLampReveal(milestones.value, seen.value, reduced.value, {
                    check(!seen.value)
                    seen.value = true
                }, Modifier.requiredSize(896.dp, 504.dp)) { path ->
                    rememberDesktopAssetPainter(path, assets) as? DesktopBitmapPainter
                }
            }
        }
        val scene = compose.onNodeWithContentDescription("Zeke lifts Jed’s lamp.", substring = true)
        scene.assertDoesNotExist()
        compose.runOnIdle { milestones.value = ending }
        fun awaitFrame() {
            compose.waitUntil(10_000) {
                compose.mainClock.advanceTimeBy(16)
                compose.waitForIdle()
                seen.value
            }
            scene.assertIsDisplayed()
        }
        fun checkLights(name: String, count: Int) {
            val frame = scene.captureToImage().toAwtImage()
            ImageIO.write(frame, "png", File(dir, "mine-lamp-$name.png"))
            val points = listOf(.2985 to .2155, .6135 to .224, .7105 to .1998)
            points.forEachIndexed { index, (x, y) ->
                val pixel = java.awt.Color(frame.getRGB((frame.width * x).toInt(), (frame.height * y).toInt()))
                check((pixel.red > 200 && pixel.green > 160) == (index < count)) {
                    "$name lamp $index was $pixel"
                }
            }
        }
        awaitFrame()
        checkLights("raised", 0)
        compose.mainClock.advanceTimeBy(750)
        checkLights("first", 1)
        compose.mainClock.advanceTimeBy(600)
        checkLights("all", 3)
        compose.mainClock.advanceTimeBy(1500)
        scene.assertDoesNotExist()
        compose.runOnIdle { inBay.value = false }
        compose.mainClock.advanceTimeBy(32)
        compose.runOnIdle { inBay.value = true }
        compose.mainClock.advanceTimeBy(100)
        scene.assertDoesNotExist()
        compose.runOnIdle { inBay.value = false }
        compose.mainClock.advanceTimeBy(32)
        compose.runOnIdle {
            inBay.value = true
            reduced.value = true
            seen.value = false
            milestones.value = ending + "ms_w1_roll_restored"
        }
        awaitFrame()
        checkLights("steady", 3)
        compose.onNodeWithContentDescription("4-C", substring = true).performClick()
        compose.mainClock.advanceTimeBy(32)
        scene.assertDoesNotExist()
    }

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
                        geometry)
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
