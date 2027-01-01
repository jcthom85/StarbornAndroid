package com.example.starborn

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.starborn.domain.combat.StatusEffect
import com.example.starborn.feature.combat.ui.components.*
import com.example.starborn.ui.theme.StarbornTheme
import java.io.File
import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class PaintedCombatEffectsTest {
    @get:Rule val compose = createComposeRule()

    private fun capture(tag: String, name: String): Bitmap {
        val pixels = compose.onNodeWithTag(tag).captureToImage().asAndroidBitmap()
        val context = ApplicationProvider.getApplicationContext<Context>()
        File(context.getExternalFilesDir(null), "$name.png").outputStream().use {
            pixels.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        return pixels
    }

    @Test fun shippedConditionsAndHitsHaveArt() {
        val assets = ApplicationProvider.getApplicationContext<Context>().assets
        val catalog = JSONArray(assets.open("statuses.json").bufferedReader().use { it.readText() })
        assertTrue(catalog.length() > 0)
        val paths = mutableSetOf<String>()
        for (i in 0 until catalog.length()) {
            val id = catalog.getJSONObject(i).getString("id")
            val badge = frequencyBadgePath(id)
            if (badge != null) paths.add(badge)
            else assertNotNull("Missing condition art for $id", CombatConditionArt.forStatus(id))
        }
        val folder = "images/combat/status"
        paths.addAll(requireNotNull(assets.list(folder)).filter { it.endsWith(".png") }.map { "$folder/$it" })
        paths.addAll(AttackFxStyle.entries.map(::attackFxAssetPath))
        paths.addAll(projectileArtPaths)
        for (path in paths) {
            val bitmap = assets.open(path).use { BitmapFactory.decodeStream(it) }
            assertNotNull("Unreadable combat texture $path", bitmap)
            bitmap.recycle()
        }
    }

    @Test fun allNineTrailsRenderThenClearAndRespectMotionSettings() {
        val styles = AttackFxStyle.entries.filter { it.trailPath() != null }
        assertEquals(9, styles.size)
        assertEquals(9, projectileArtPaths.distinct().size)
        var quiet by mutableStateOf(false)
        var still by mutableStateOf(false)
        var run by mutableIntStateOf(0)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(
                LocalCombatFlashesDisabled provides quiet,
                LocalConditionMotionDisabled provides still
            ) {
                Column(Modifier.testTag("trails").background(Color.Black)) {
                    styles.chunked(3).forEachIndexed { row, group ->
                        Row {
                            group.forEachIndexed { col, style ->
                                BoxWithConstraints(Modifier.size(105.dp, 160.dp)) {
                                    val width = constraints.maxWidth.toFloat()
                                    val height = constraints.maxHeight.toFloat()
                                    val reverse = (row + col) % 2 == 1
                                    val from = Offset(width * (if (reverse) .8f else .2f), height * .92f)
                                    val to = if (style == AttackFxStyle.SOLAR_BEAM) {
                                        Offset(width * .5f, height * .92f)
                                    } else {
                                        Offset(width - from.x, height * .08f)
                                    }
                                    StageProjectileOverlay(
                                        listOf(StageProjectileFxUi("$style-$run", from, to, style, false)),
                                        Modifier.matchParentSize()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        fun energy(frame: Bitmap, index: Int): Long {
            val height = frame.height / 3
            val width = frame.width / 3
            val pixels = IntArray(width * height)
            frame.getPixels(pixels, 0, width, index % 3 * width, index / 3 * height, width, height)
            return pixels.sumOf { ((it shr 8) and 255).toLong() + (it and 255) + ((it shr 16) and 255) }
        }
        fun sample(label: String, ms: Long): List<Long> {
            compose.mainClock.advanceTimeBy(ms)
            val frame = capture("trails", label)
            return styles.indices.map { energy(frame, it) }
        }
        val normal = sample("trails-active", 96)
        styles.forEachIndexed { i, style -> assertTrue("$style missing", normal[i] > 0) }
        assertTrue(sample("trails-expired", 192).all { it == 0L })
        compose.runOnIdle { quiet = true; run++ }
        val dim = sample("trails-dim", 96)
        styles.forEachIndexed { i, style -> assertTrue("$style brightness", dim[i] in 1 until normal[i]) }
        compose.runOnIdle { still = true; run++ }
        assertTrue(sample("trails-disabled", 96).all { it == 0L })
    }

    @Test fun firewallShowsTheVulnerableElementAndBuffsDoNotDrawRings() {
        val amber = "ring_frequency_shock"
        val blue = "ring_frequency_burn"
        assertTrue(frequencyBadgePath(amber)!!.endsWith("weak_burn.png"))
        assertTrue(frequencyBadgePath(blue)!!.endsWith("weak_shock.png"))
        compose.mainClock.autoAdvance = false
        compose.setContent {
            StarbornTheme {
                Column(Modifier.background(Color.Black).testTag("frequencies")) {
                    for (id in listOf(amber, blue)) EnemyStatusRail(listOf(StatusEffect(id, 3)), emptyList())
                    Spacer(Modifier.height(32.dp))
                    Box(Modifier.size(160.dp).testTag("buff").background(Color.Black)) {
                        CombatFxOverlay(
                            damageFx = emptyList(), attackFx = emptyList(), healFx = emptyList(),
                            statusFx = listOf(StatusFxUi("buff", "nova", "buff_defense", 1, displayLabel = "Defense +4")),
                            shieldBreakFx = emptyList(), showKnockout = false,
                            shape = androidx.compose.ui.graphics.RectangleShape
                        )
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(96)
        for (id in listOf(amber, blue)) compose.onNodeWithTag("frequency-wave-$id", true).assertIsDisplayed()
        compose.onNodeWithText("Weak to Burn", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Weak to Shock", useUnmergedTree = true).assertIsDisplayed()
        capture("frequencies", "frequency-badges")
        val frame = capture("buff", "buff-clear")
        for (y in frame.height / 4 until frame.height) for (x in 0 until frame.width step 3) {
            check(frame.getPixel(x, y) and 0xffffff == 0) { "Unexpected status flash at $x,$y" }
        }
    }
}
