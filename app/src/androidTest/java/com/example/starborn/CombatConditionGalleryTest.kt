package com.example.starborn

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.core.app.ApplicationProvider
import com.example.starborn.domain.combat.CombatSide
import com.example.starborn.domain.combat.Combatant
import com.example.starborn.domain.combat.CombatantState
import com.example.starborn.domain.combat.StatBlock
import com.example.starborn.domain.combat.StatusEffect
import com.example.starborn.feature.combat.ui.components.CombatConditionArt
import com.example.starborn.feature.combat.ui.components.CombatConditionOverlay
import com.example.starborn.feature.combat.ui.components.CrewOpeningCue
import com.example.starborn.feature.combat.ui.components.FrequencyWaveformGlyph
import com.example.starborn.feature.combat.ui.components.LocalCombatFlashesDisabled
import com.example.starborn.feature.combat.ui.components.LocalConditionMotionDisabled
import com.example.starborn.ui.theme.StarbornTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

class CombatConditionGalleryTest {
    @get:Rule val compose = createComposeRule()

    private data class GalleryItem(
        val title: String,
        val subtitle: String,
        val statusId: String,
        val accent: Color,
        val special: String? = null
    )

    @Test fun persistentEffectsMoveInPlaceAndRespectReducedMotion() {
        var reduceMotion by mutableStateOf(false)
        val statusIds = listOf("freeze", "short", "meltdown", "erosion", "bleed", "shield")
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(
                LocalCombatFlashesDisabled provides true,
                LocalConditionMotionDisabled provides reduceMotion
            ) {
                Row {
                    for (id in statusIds) {
                        val enemy = CombatantState(
                            combatant = Combatant(id, id, CombatSide.ENEMY, StatBlock(100, 10, 10, 10, 10, 10, 10)),
                            hp = 100,
                            stability = 100,
                            statusEffects = listOf(StatusEffect(id, 3))
                        )
                        CombatConditionOverlay(enemy, emptyList(), Modifier.size(56.dp))
                    }
                }
            }
        }
        val nodes = statusIds.map { id -> compose.onNodeWithTag("condition-art-$id-$id") }
        fun capture() = nodes.map { node ->
            checkNotNull(node.captureToImage().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false))
        }
        fun checkFramesMatch(expected: Boolean) {
            compose.mainClock.advanceTimeBy(96)
            val bounds = nodes.map { it.fetchSemanticsNode().boundsInRoot }
            val first = capture()
            compose.mainClock.advanceTimeBy(420)
            val later = capture()
            try {
                assertEquals(bounds, nodes.map { it.fetchSemanticsNode().boundsInRoot })
                statusIds.forEachIndexed { i, status ->
                    if (expected) {
                        assertTrue("$status holds still with reduced motion", first[i].sameAs(later[i]))
                    } else {
                        assertFalse("$status moves with flashes disabled", first[i].sameAs(later[i]))
                    }
                }
            } finally {
                first.forEach(Bitmap::recycle)
                later.forEach(Bitmap::recycle)
            }
        }

        checkFramesMatch(expected = false)
        compose.runOnIdle { reduceMotion = true }
        checkFramesMatch(expected = true)
    }

    @Test fun renderAllStatusEffectGalleryPages() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val folder = File(context.getExternalFilesDir(null), "status-gallery").apply { mkdirs() }
        val statusIdFor = mapOf(
            CombatConditionArt.FREEZE to "freeze",
            CombatConditionArt.SHORT to "short",
            CombatConditionArt.STUN to "stun",
            CombatConditionArt.SILENCE to "silence",
            CombatConditionArt.MELTDOWN to "meltdown",
            CombatConditionArt.EROSION to "erosion",
            CombatConditionArt.BLEED to "bleed",
            CombatConditionArt.INVULNERABLE to "invulnerable",
            CombatConditionArt.MIRROR_GUARD to "ring_guard",
            CombatConditionArt.GUARD to "guard",
            CombatConditionArt.SHIELD to "shield",
            CombatConditionArt.BRACED to "braced",
            CombatConditionArt.EXPOSED to "exposed",
            CombatConditionArt.MARKED to "marked",
            CombatConditionArt.TETHERED to "ring_gravity_tether",
            CombatConditionArt.BRITTLE to "brittle",
            CombatConditionArt.DISCORD to "weak",
            CombatConditionArt.BLIND to "blind",
            CombatConditionArt.CONFUSED to "confuse",
            CombatConditionArt.OVERDRIVE to "overdrive",
            CombatConditionArt.REGEN to "regen",
            CombatConditionArt.AFTERCARE to "crew_aftercare"
        )
        val items = CombatConditionArt.entries.map { art ->
            val subtitle = statusIdFor.getValue(art)
            val id = subtitle.substringBefore(" / ")
            GalleryItem(art.label, subtitle, id, art.accent)
        } + listOf(
            GalleryItem("Crew Opening", "crew_opening", "crew_opening", Color(0xFFFFA1AD), special = "opening"),
            GalleryItem("Amber Freq", "Weak to Burn", "ring_frequency_shock", Color(0xFFFFB766), special = "freq"),
            GalleryItem("Blue Freq", "Weak to Shock", "ring_frequency_burn", Color(0xFF82C4FF), special = "freq")
        )
        val pages = items.chunked(15)
        var pageIndex by mutableStateOf(0)

        compose.setContent {
            StarbornTheme {
                CompositionLocalProvider(LocalConditionMotionDisabled provides true) {
                    val page = pages[pageIndex]
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0A0F17))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "Hold the Stars · Combat Status Art (${pageIndex + 1}/${pages.size})",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        page.chunked(3).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                row.forEach { item ->
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        color = Color(0xFF141C29),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, item.accent.copy(alpha = 0.45f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(76.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFF222B3B)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                when (item.special) {
                                                    "opening" -> CrewOpeningCue(
                                                        Modifier.matchParentSize(),
                                                        tag = "gallery-opening",
                                                        portrait = false
                                                    )
                                                    "freq" -> FrequencyWaveformGlyph(
                                                        statusId = item.statusId,
                                                        color = item.accent,
                                                        modifier = Modifier.size(width = 50.dp, height = 34.dp)
                                                    )
                                                    else -> {
                                                        val dummy = CombatantState(
                                                            combatant = Combatant(
                                                                id = "gallery_${item.statusId}",
                                                                name = item.title,
                                                                side = CombatSide.PLAYER,
                                                                stats = StatBlock(100, 10, 10, 10, 10, 10, 10)
                                                            ),
                                                            hp = 100,
                                                            stability = 100,
                                                            statusEffects = listOf(StatusEffect(item.statusId, 2))
                                                        )
                                                        CombatConditionOverlay(
                                                            actor = dummy,
                                                            log = emptyList(),
                                                            modifier = Modifier.matchParentSize(),
                                                            face = true
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                item.title,
                                                color = item.accent,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1
                                            )
                                            Text(
                                                item.subtitle,
                                                color = Color(0xFFB5C2D4),
                                                fontSize = 9.sp,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                repeat(3 - row.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        pages.indices.forEach { idx ->
            pageIndex = idx
            compose.waitForIdle()
            val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
            File(folder, "gallery-page-${idx + 1}.png").outputStream().use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            if (idx == 0) {
                val gray = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
                val paint = Paint().apply {
                    colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
                }
                AndroidCanvas(gray).drawBitmap(bitmap, 0f, 0f, paint)
                File(folder, "gallery-page-1-grayscale.png").outputStream().use {
                    gray.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
                gray.recycle()
            }
            bitmap.recycle()
        }
    }
}
