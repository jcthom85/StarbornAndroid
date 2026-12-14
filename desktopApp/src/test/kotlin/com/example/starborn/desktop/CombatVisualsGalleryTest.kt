package com.example.starborn.desktop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.domain.combat.AffinityTier
import com.example.starborn.domain.combat.CombatElements
import com.example.starborn.domain.combat.CombatSide
import com.example.starborn.domain.combat.Combatant
import com.example.starborn.domain.combat.CombatantState
import com.example.starborn.domain.combat.StatBlock
import com.example.starborn.domain.combat.StatusEffect
import com.example.starborn.shared.combat.CombatConditionArt
import com.example.starborn.shared.combat.CombatConditionOverlay
import com.example.starborn.shared.combat.CombatElementPalette
import com.example.starborn.shared.combat.CrewOpeningCue
import com.example.starborn.shared.combat.ElementGlyph
import com.example.starborn.shared.combat.ElementalImpactBurst
import com.example.starborn.shared.combat.FrequencyWaveformGlyph
import com.example.starborn.shared.combat.LocalConditionFlashesDisabled
import com.example.starborn.shared.combat.LocalConditionMotionDisabled
import com.example.starborn.shared.combat.combatAffinityColor
import com.example.starborn.shared.combat.combatElementColor
import com.example.starborn.shared.combat.combatStatusColor
import com.example.starborn.shared.combat.combatStatusSummary
import com.example.starborn.shared.combat.hasTopLeftConditionBadge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.awt.color.ColorSpace
import java.awt.image.BufferedImage
import java.awt.image.ColorConvertOp
import java.io.File
import javax.imageio.ImageIO

class CombatVisualsGalleryTest {

    @Test
    fun canonicalElementAndStatusPalettesAreConsistentAndDistinct() {
        val elements = listOf("burn", "freeze", "shock", "acid", "source", "physical")
        val colors = elements.map { combatElementColor(it) }
        assertEquals("All 6 elements must have distinct canonical colors", elements.size, colors.toSet().size)
        assertEquals(CombatElementPalette.SHOCK, CombatConditionArt.SHORT.accent)
        assertEquals(CombatElementPalette.BURN, CombatConditionArt.MELTDOWN.accent)
        assertEquals(CombatElementPalette.FREEZE, CombatConditionArt.FREEZE.accent)
        assertEquals(CombatElementPalette.ACID, CombatConditionArt.EROSION.accent)
        assertNotEquals("Acid must not share Heal/Regen color", CombatElementPalette.ACID, CombatElementPalette.HEAL)
        assertNotEquals("Shock must not share Freeze color", CombatElementPalette.SHOCK, CombatElementPalette.FREEZE)
        assertNotEquals("Shock must not share Source color", CombatElementPalette.SHOCK, CombatElementPalette.SOURCE)

        assertTrue(combatStatusSummary("shock").orEmpty().contains("Skips", ignoreCase = true))
        assertFalse(combatStatusSummary("freeze").orEmpty().contains("thawed or struck", ignoreCase = true))
        assertEquals(CombatElementPalette.SHOCK, combatStatusColor("short"))
        assertEquals(CombatElementPalette.SHOCK, combatStatusColor("shock"))
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun renderUpdatedStatusAndElementGalleries() {
        val outDir = File("build/reports/combat-visuals").apply { mkdirs() }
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

        data class GalleryTile(val title: String, val subtitle: String, val statusId: String, val accent: Color, val special: String? = null)

        val tiles = CombatConditionArt.entries.map { art ->
            val id = statusIdFor.getValue(art)
            GalleryTile(art.label, id, id, art.accent)
        } + listOf(
            GalleryTile("Crew Opening", "crew_opening", "crew_opening", Color(0xFFFFA1AD), special = "opening"),
            GalleryTile("Amber Freq", "Weak to Burn", "ring_frequency_shock", Color(0xFFFFB766), special = "freq"),
            GalleryTile("Blue Freq", "Weak to Shock", "ring_frequency_burn", Color(0xFF82C4FF), special = "freq")
        )

        fun savePng(image: BufferedImage, file: File) {
            ImageIO.write(image, "png", file)
        }

        fun toGrayscale(src: BufferedImage): BufferedImage {
            val op = ColorConvertOp(ColorSpace.getInstance(ColorSpace.CS_GRAY), null)
            val dst = BufferedImage(src.width, src.height, BufferedImage.TYPE_INT_ARGB)
            op.filter(src, dst)
            return dst
        }

        // 1. All 25 status effects on one crisp 5x5 sheet (color + grayscale)
        runDesktopComposeUiTest(width = 960, height = 1040) {
            setContent {
                CompositionLocalProvider(
                    LocalConditionMotionDisabled provides true,
                    LocalConditionFlashesDisabled provides true
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0A0F17))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "Hold the Stars · Unified Combat Status Art (v4)",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        tiles.chunked(5).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                row.forEach { item ->
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        color = Color(0xFF141C29),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, item.accent.copy(alpha = 0.50f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(92.dp)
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
                                                        modifier = Modifier.size(width = 58.dp, height = 38.dp)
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
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1
                                            )
                                            Text(
                                                item.subtitle,
                                                color = Color(0xFFB5C2D4),
                                                fontSize = 10.sp,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                repeat(5 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
            waitForIdle()
            val img = onRoot().captureToImage().toAwtImage()
            savePng(img, File(outDir, "status-gallery-v4-color.png"))
            savePng(toGrayscale(img), File(outDir, "status-gallery-v4-grayscale.png"))
        }

        // 2. Elements (glyphs + mid-burst VFX + affinity tiers) & Collision-Free Multi-Status Stacking Sheet
        runDesktopComposeUiTest(width = 960, height = 820) {
            mainClock.autoAdvance = false
            val elements = listOf("burn", "freeze", "shock", "acid", "source", "physical")
            val stackPairs = listOf(
                Triple("Overdrive + Regen", listOf(StatusEffect("overdrive", 2), StatusEffect("regen", 3)), false),
                Triple("Shield + Meltdown", listOf(StatusEffect("shield", 3), StatusEffect("meltdown", 2)), false),
                Triple("Blind + Crew Opening", listOf(StatusEffect("blind", 2)), true),
                Triple("Bleeding + Marked", listOf(StatusEffect("bleed", 2), StatusEffect("marked", 2)), false),
                Triple("Freeze + Exposed", listOf(StatusEffect("freeze", 1), StatusEffect("exposed", 2)), false)
            )
            setContent {
                CompositionLocalProvider(
                    LocalConditionMotionDisabled provides true,
                    LocalConditionFlashesDisabled provides false
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0A0F17))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            "Hold the Stars · Canonical Elements, Impact Bursts & Stacking Verification",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            elements.forEach { el ->
                                val color = combatElementColor(el)
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    color = Color(0xFF141C29),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, color.copy(alpha = 0.55f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            ElementGlyph(el, Modifier.size(18.dp), color)
                                            Text(CombatElements.label(el), color = color, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(92.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color(0xFF1D2636)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            ElementalImpactBurst(
                                                eventKey = "burst_$el",
                                                element = el,
                                                critical = false,
                                                flashesDisabled = false,
                                                modifier = Modifier.matchParentSize()
                                            )
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                            listOf(AffinityTier.WEAKNESS to "Weak", AffinityTier.VANTAGE to "Vant", AffinityTier.RESIST to "Res").forEach { (tier, short) ->
                                                val tierColor = combatAffinityColor(tier)
                                                Surface(
                                                    color = if (tier == AffinityTier.RESIST) tierColor.copy(alpha = 0.14f) else color.copy(alpha = 0.16f),
                                                    shape = RoundedCornerShape(6.dp),
                                                    border = BorderStroke(1.dp, if (tier == AffinityTier.WEAKNESS) color.copy(alpha = 0.65f) else tierColor.copy(alpha = 0.55f))
                                                ) {
                                                    Row(Modifier.padding(horizontal = 6.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        ElementGlyph(el, Modifier.size(10.dp), if (tier == AffinityTier.RESIST) color.copy(alpha = 0.72f) else color)
                                                        Text(short, color = if (tier == AffinityTier.RESIST) Color(0xFFCFD8DC) else color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Text(
                            "Multi-Status Stacking Pairs (Collision Avoidance Check)",
                            color = Color(0xFFB5C2D4),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            stackPairs.forEach { (label, effects, showPortraitOpening) ->
                                val actor = CombatantState(
                                    combatant = Combatant("pair_$label", label, CombatSide.PLAYER, StatBlock(100, 10, 10, 10, 10, 10, 10)),
                                    hp = 100,
                                    stability = 100,
                                    statusEffects = effects
                                )
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    color = Color(0xFF141C29),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Color(0xFF3E5066))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(96.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF222B3B)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CombatConditionOverlay(
                                                actor = actor,
                                                log = emptyList(),
                                                modifier = Modifier.matchParentSize(),
                                                face = true
                                            )
                                            if (showPortraitOpening) {
                                                CrewOpeningCue(
                                                    modifier = Modifier.matchParentSize(),
                                                    tag = "pair-opening",
                                                    portrait = true,
                                                    displace = actor.hasTopLeftConditionBadge()
                                                )
                                            }
                                        }
                                        Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(110)
            waitForIdle()
            val img = onRoot().captureToImage().toAwtImage()
            savePng(img, File(outDir, "elements-and-stacking-v4.png"))
        }
    }
}
