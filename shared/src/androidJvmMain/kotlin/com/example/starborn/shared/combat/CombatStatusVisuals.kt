package com.example.starborn.shared.combat

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CrisisAlert
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HeartBroken
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowRight
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowUp
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SyncProblem
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.VerticalAlignBottom
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.starborn.domain.combat.CombatAction
import com.example.starborn.domain.combat.CombatLogEntry
import com.example.starborn.domain.combat.CombatantState
import com.example.starborn.domain.leveling.CrewBuildPrototype
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val CrewOpeningRose = Color(0xFFFFA1AD)

private enum class ConditionAnchorSlot {
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    PERIMETER
}

enum class CombatConditionArt(
    val label: String,
    val accent: Color,
    val duration: Int,
    val beneficial: Boolean = false
) {
    FREEZE("Freeze", CombatElementPalette.FREEZE, 360),
    SHORT("Short", CombatElementPalette.SHOCK, 300),
    STUN("Stun", Color(0xFFFFEFA8), 290),
    SILENCE("Silence", Color(0xFFDB91E8), 320),
    MELTDOWN("Meltdown", CombatElementPalette.BURN, 460),
    EROSION("Erosion", CombatElementPalette.ACID, 440),
    BLEED("Bleeding", Color(0xFFEF6D89), 400),
    INVULNERABLE("Invulnerable", Color(0xFFEAF4FB), 420, beneficial = true),
    MIRROR_GUARD("Mirror Guard", Color(0xFFFFB27A), 420, beneficial = true),
    GUARD("Guard", Color(0xFF75E6D4), 370, beneficial = true),
    SHIELD("Shield", Color(0xFF75E6D4), 420, beneficial = true),
    BRACED("Braced", Color(0xFF75E6D4), 350, beneficial = true),
    EXPOSED("Exposed", Color(0xFFF18282), 340),
    MARKED("Marked", Color(0xFFF18282), 340),
    TETHERED("Tethered", Color(0xFFF18282), 340),
    BRITTLE("Brittle", Color(0xFFDCECF7), 330),
    DISCORD("Discord", Color(0xFFADA8DD), 320),
    BLIND("Blind", Color(0xFFADA8DD), 320),
    CONFUSED("Confused", Color(0xFFADA8DD), 320),
    OVERDRIVE("Overdrive", Color(0xFFFFB347), 380, beneficial = true),
    REGEN("Regen", Color(0xFF7FE8A8), 620, beneficial = true),
    AFTERCARE("Aftercare", Color(0xFF7FE8A8), 620, beneficial = true);

    companion object {
        fun forStatus(id: String): CombatConditionArt? = when (id.lowercase(Locale.ROOT)) {
            "freeze", "frozen", "ice" -> FREEZE
            "short", "shock", "shocked" -> SHORT
            "stun", "stunned", "stagger", "staggered" -> STUN
            "silence", "silenced", "jammed" -> SILENCE
            "meltdown", "burn", "burning" -> MELTDOWN
            "erosion", "acid", "corrode", "corrosion" -> EROSION
            "bleed", "bleeding" -> BLEED
            "shield", "shielded", "barrier", "sector9_carapace", "sector9_root_shelter", "spire_shelter",
            "foundry_titan_barrier", "ring_command_ward", "source_echo_shelter" -> SHIELD
            "guard", "defend" -> GUARD
            "braced" -> BRACED
            "invulnerable", "riot_shield" -> INVULNERABLE
            "ring_guard" -> MIRROR_GUARD
            "exposed", "radiators_exposed", "sector9_exposed", "spire_exposed",
            "ring_link_exposed", "source_exposed", "foundry_opening" -> EXPOSED
            "marked", "target_lock", "locked_on", "ring_detention_mark",
            "source_review_mark", "foundry_magnetic_mark" -> MARKED
            "ring_gravity_tether" -> TETHERED
            "brittle" -> BRITTLE
            "weak", "discord", "ring_capture_drag" -> DISCORD
            "blind", "dazzled" -> BLIND
            "confuse", "confused" -> CONFUSED
            "overdrive", "ring_alignment" -> OVERDRIVE
            "regen", "regeneration" -> REGEN
            "crew_aftercare", "aftercare" -> AFTERCARE
            else -> null
        }
    }
}

private fun CombatConditionArt.anchorSlot(): ConditionAnchorSlot = when (this) {
    CombatConditionArt.STUN,
    CombatConditionArt.DISCORD,
    CombatConditionArt.BLIND,
    CombatConditionArt.CONFUSED -> ConditionAnchorSlot.TOP_LEFT
    CombatConditionArt.OVERDRIVE,
    CombatConditionArt.REGEN,
    CombatConditionArt.AFTERCARE,
    CombatConditionArt.SILENCE -> ConditionAnchorSlot.TOP_RIGHT
    CombatConditionArt.EROSION,
    CombatConditionArt.BRITTLE -> ConditionAnchorSlot.BOTTOM_LEFT
    CombatConditionArt.BLEED,
    CombatConditionArt.EXPOSED,
    CombatConditionArt.MARKED,
    CombatConditionArt.TETHERED -> ConditionAnchorSlot.BOTTOM_RIGHT
    CombatConditionArt.FREEZE,
    CombatConditionArt.SHORT,
    CombatConditionArt.MELTDOWN,
    CombatConditionArt.INVULNERABLE,
    CombatConditionArt.MIRROR_GUARD,
    CombatConditionArt.GUARD,
    CombatConditionArt.SHIELD,
    CombatConditionArt.BRACED -> ConditionAnchorSlot.PERIMETER
}

data class ConditionArtPreview(
    val effect: CombatConditionArt,
    val replay: Int = 0,
    val targets: Set<String>,
    val visible: Boolean = true,
    val tickReplay: Int = 0
)

val LocalConditionArtPreview = compositionLocalOf<ConditionArtPreview?> { null }
val LocalConditionMotionDisabled = compositionLocalOf { false }
val LocalConditionFlashesDisabled = compositionLocalOf { false }
val LocalConditionTextureLoader = compositionLocalOf<(@Composable (String) -> Painter?)?> { null }

private enum class HybridMotion(val label: String) {
    LOCK_SNAP("Lock Snap"),
    RISE_FLARE("Rise Flare"),
    SLAM_SEAL("Slam Seal"),
    ZAP_JOLT("Zap Jolt"),
    DRIP_DRIFT("Drip Drift")
}

fun CombatConditionArt.motionArchetypeLabel(): String = hybridSpec()?.motion?.label ?: "Standard"

fun CombatConditionArt.supportsTickPulse(): Boolean = when (this) {
    CombatConditionArt.MELTDOWN,
    CombatConditionArt.EROSION,
    CombatConditionArt.BLEED,
    CombatConditionArt.REGEN,
    CombatConditionArt.AFTERCARE -> true
    else -> false
}

private data class HybridConditionSpec(
    val assetPath: String,
    val anchorX: Float,
    val anchorY: Float,
    val faceAnchorX: Float,
    val faceAnchorY: Float,
    val widthFraction: Float,
    val faceWidthFraction: Float,
    val glowColor: Color,
    val motion: HybridMotion
)

private fun CombatConditionArt.hybridSpec(): HybridConditionSpec? = when (this) {
    CombatConditionArt.FREEZE -> HybridConditionSpec(
        assetPath = "images/combat/status/status_freeze.png",
        anchorX = 0.50f, anchorY = 0.80f,
        faceAnchorX = 0.50f, faceAnchorY = 0.80f,
        widthFraction = 0.96f, faceWidthFraction = 0.94f,
        glowColor = CombatElementPalette.FREEZE,
        motion = HybridMotion.SLAM_SEAL
    )
    CombatConditionArt.SHORT -> HybridConditionSpec(
        assetPath = "images/combat/status/status_short.png",
        anchorX = 0.50f, anchorY = 0.48f,
        faceAnchorX = 0.50f, faceAnchorY = 0.48f,
        widthFraction = 1.02f, faceWidthFraction = 1.00f,
        glowColor = CombatElementPalette.SHOCK,
        motion = HybridMotion.ZAP_JOLT
    )
    CombatConditionArt.MELTDOWN -> HybridConditionSpec(
        assetPath = "images/combat/status/status_meltdown.png",
        anchorX = 0.50f, anchorY = 0.72f,
        faceAnchorX = 0.50f, faceAnchorY = 0.72f,
        widthFraction = 0.96f, faceWidthFraction = 0.94f,
        glowColor = CombatElementPalette.BURN,
        motion = HybridMotion.RISE_FLARE
    )
    CombatConditionArt.EROSION -> HybridConditionSpec(
        assetPath = "images/combat/status/status_erosion.png",
        anchorX = 0.25f, anchorY = 0.68f,
        faceAnchorX = 0.24f, faceAnchorY = 0.72f,
        widthFraction = 0.44f, faceWidthFraction = 0.38f,
        glowColor = CombatElementPalette.ACID,
        motion = HybridMotion.DRIP_DRIFT
    )
    CombatConditionArt.BLEED -> HybridConditionSpec(
        assetPath = "images/combat/status/status_bleed.png",
        anchorX = 0.74f, anchorY = 0.64f,
        faceAnchorX = 0.76f, faceAnchorY = 0.68f,
        widthFraction = 0.44f, faceWidthFraction = 0.38f,
        glowColor = Color(0xFFEF6D89),
        motion = HybridMotion.DRIP_DRIFT
    )
    CombatConditionArt.BRITTLE -> HybridConditionSpec(
        assetPath = "images/combat/status/status_brittle.png",
        anchorX = 0.30f, anchorY = 0.64f,
        faceAnchorX = 0.26f, faceAnchorY = 0.68f,
        widthFraction = 0.48f, faceWidthFraction = 0.40f,
        glowColor = Color(0xFFDCECF7),
        motion = HybridMotion.SLAM_SEAL
    )
    CombatConditionArt.SHIELD -> HybridConditionSpec(
        assetPath = "images/combat/status/status_shield.png",
        anchorX = 0.50f, anchorY = 0.52f,
        faceAnchorX = 0.50f, faceAnchorY = 0.50f,
        widthFraction = 1.04f, faceWidthFraction = 1.02f,
        glowColor = Color(0xFF75E6D4),
        motion = HybridMotion.LOCK_SNAP
    )
    CombatConditionArt.GUARD -> HybridConditionSpec(
        assetPath = "images/combat/status/status_guard.png",
        anchorX = 0.50f, anchorY = 0.76f,
        faceAnchorX = 0.50f, faceAnchorY = 0.78f,
        widthFraction = 0.94f, faceWidthFraction = 0.92f,
        glowColor = Color(0xFF75E6D4),
        motion = HybridMotion.LOCK_SNAP
    )
    CombatConditionArt.BRACED -> HybridConditionSpec(
        assetPath = "images/combat/status/status_braced.png",
        anchorX = 0.50f, anchorY = 0.84f,
        faceAnchorX = 0.50f, faceAnchorY = 0.84f,
        widthFraction = 0.98f, faceWidthFraction = 0.96f,
        glowColor = Color(0xFF75E6D4),
        motion = HybridMotion.LOCK_SNAP
    )
    CombatConditionArt.INVULNERABLE -> HybridConditionSpec(
        assetPath = "images/combat/status/status_invulnerable.png",
        anchorX = 0.50f, anchorY = 0.52f,
        faceAnchorX = 0.50f, faceAnchorY = 0.50f,
        widthFraction = 1.06f, faceWidthFraction = 1.04f,
        glowColor = Color(0xFFEAF4FB),
        motion = HybridMotion.LOCK_SNAP
    )
    CombatConditionArt.MIRROR_GUARD -> HybridConditionSpec(
        assetPath = "images/combat/status/status_mirror_guard.png",
        anchorX = 0.50f, anchorY = 0.52f,
        faceAnchorX = 0.50f, faceAnchorY = 0.50f,
        widthFraction = 1.04f, faceWidthFraction = 1.02f,
        glowColor = Color(0xFFFFB27A),
        motion = HybridMotion.LOCK_SNAP
    )
    CombatConditionArt.REGEN, CombatConditionArt.AFTERCARE -> HybridConditionSpec(
        assetPath = "images/combat/status/status_regen.png",
        anchorX = 0.76f, anchorY = 0.28f,
        faceAnchorX = 0.78f, faceAnchorY = 0.26f,
        widthFraction = 0.44f, faceWidthFraction = 0.36f,
        glowColor = Color(0xFF7FE8A8),
        motion = HybridMotion.RISE_FLARE
    )
    CombatConditionArt.OVERDRIVE -> HybridConditionSpec(
        assetPath = "images/combat/status/status_overdrive.png",
        anchorX = 0.78f, anchorY = 0.30f,
        faceAnchorX = 0.80f, faceAnchorY = 0.32f,
        widthFraction = 0.32f, faceWidthFraction = 0.26f,
        glowColor = Color(0xFFFFB347),
        motion = HybridMotion.RISE_FLARE
    )
    CombatConditionArt.STUN -> HybridConditionSpec(
        assetPath = "images/combat/status/status_stun.png",
        anchorX = 0.48f, anchorY = 0.18f,
        faceAnchorX = 0.50f, faceAnchorY = 0.17f,
        widthFraction = 0.58f, faceWidthFraction = 0.54f,
        glowColor = Color(0xFFFFE08A),
        motion = HybridMotion.ZAP_JOLT
    )
    CombatConditionArt.DISCORD -> HybridConditionSpec(
        assetPath = "images/combat/status/status_discord.png",
        anchorX = 0.48f, anchorY = 0.22f,
        faceAnchorX = 0.50f, faceAnchorY = 0.16f,
        widthFraction = 0.74f, faceWidthFraction = 0.68f,
        glowColor = Color(0xFFB48CFF),
        motion = HybridMotion.DRIP_DRIFT
    )
    CombatConditionArt.SILENCE -> HybridConditionSpec(
        assetPath = "images/combat/status/status_silence.png",
        anchorX = 0.74f, anchorY = 0.34f,
        faceAnchorX = 0.76f, faceAnchorY = 0.32f,
        widthFraction = 0.46f, faceWidthFraction = 0.38f,
        glowColor = Color(0xFFDB91E8),
        motion = HybridMotion.ZAP_JOLT
    )
    CombatConditionArt.BLIND -> HybridConditionSpec(
        assetPath = "images/combat/status/status_blind.png",
        anchorX = 0.28f, anchorY = 0.26f,
        faceAnchorX = 0.24f, faceAnchorY = 0.26f,
        widthFraction = 0.42f, faceWidthFraction = 0.34f,
        glowColor = Color(0xFFB39DFF),
        motion = HybridMotion.DRIP_DRIFT
    )
    CombatConditionArt.CONFUSED -> HybridConditionSpec(
        assetPath = "images/combat/status/status_disorient.png",
        anchorX = 0.28f, anchorY = 0.28f,
        faceAnchorX = 0.24f, faceAnchorY = 0.28f,
        widthFraction = 0.46f, faceWidthFraction = 0.36f,
        glowColor = Color(0xFFADA8DD),
        motion = HybridMotion.DRIP_DRIFT
    )
    CombatConditionArt.EXPOSED -> HybridConditionSpec(
        assetPath = "images/combat/status/status_exposed.png",
        anchorX = 0.54f, anchorY = 0.50f,
        faceAnchorX = 0.74f, faceAnchorY = 0.68f,
        widthFraction = 0.52f, faceWidthFraction = 0.38f,
        glowColor = Color(0xFFFF5C73),
        motion = HybridMotion.SLAM_SEAL
    )
    CombatConditionArt.MARKED -> HybridConditionSpec(
        assetPath = "images/combat/status/status_marked.png",
        anchorX = 0.50f, anchorY = 0.46f,
        faceAnchorX = 0.74f, faceAnchorY = 0.68f,
        widthFraction = 0.36f, faceWidthFraction = 0.34f,
        glowColor = Color(0xFFFF5C73),
        motion = HybridMotion.LOCK_SNAP
    )
    CombatConditionArt.TETHERED -> HybridConditionSpec(
        assetPath = "images/combat/status/status_tethered.png",
        anchorX = 0.50f, anchorY = 0.70f,
        faceAnchorX = 0.74f, faceAnchorY = 0.68f,
        widthFraction = 0.54f, faceWidthFraction = 0.38f,
        glowColor = Color(0xFFFF5C73),
        motion = HybridMotion.LOCK_SNAP
    )
}

fun frequencyShiftColor(statusId: String): Color? = when (statusId.lowercase(Locale.ROOT)) {
    "ring_frequency_shock" -> Color(0xFFFFB766)
    "ring_frequency_burn" -> Color(0xFF82C4FF)
    else -> null
}

fun combatStatusSummary(statusId: String): String? =
    when (statusId.lowercase(Locale.ROOT)) {
        "burn", "burning", "meltdown" -> "Deals burn damage at the end of each turn"
        "short", "shock", "shocked" -> "Skips the next action"
        "static" -> "Deals shock damage and slows turn recovery"
        "freeze", "frozen", "ice" -> "Skips the next turn in stasis"
        "wet", "water" -> "Increases vulnerability to Shock and Freeze"
        "acid", "erosion", "corrode", "corrosion" -> "Deals acid damage at the end of each turn"
        "poison" -> "Deals damage over time"
        "bleed", "bleeding" -> "Deals physical damage at the end of each turn"
        "stun", "stunned", "stagger", "staggered" -> "Skips the next turn"
        "blind", "dazzled" -> "Reduces attack accuracy"
        "confuse", "confused" -> "Reduces attack accuracy and outgoing damage"
        "shield", "shielded", "barrier", "guard", "defend", "sector9_carapace", "sector9_root_shelter",
        "spire_shelter", "foundry_titan_barrier", "ring_command_ward", "source_echo_shelter" -> "Reduces incoming damage"
        "braced" -> "Raises defense and prevents stagger"
        "invulnerable", "riot_shield" -> "Prevents incoming damage"
        "weak", "discord", "ring_capture_drag" -> "Reduces outgoing damage"
        "brittle" -> "Increases physical damage taken (+50%)"
        "marked", "target_lock", "locked_on" -> "Next attack is a guaranteed critical hit"
        CrewBuildPrototype.OPENING_STATUS -> "The next damaging attack from another crew member gets bonus damage"
        "exposed", "radiators_exposed", "sector9_exposed", "spire_exposed",
        "ring_link_exposed", "source_exposed", "foundry_opening",
        "ring_gravity_tether", "ring_detention_mark", "source_review_mark",
        "foundry_magnetic_mark" -> "Increases damage taken from attacks"
        "ring_guard" -> "Returns some damage from single-target energy attacks"
        "ring_frequency_shock" -> "Weak to Burn, resists Shock"
        "ring_frequency_burn" -> "Weak to Shock, resists Burn"
        "regen", "regeneration", "heal", CrewBuildPrototype.AFTERCARE_STATUS, "aftercare" -> "Restores HP at the end of each turn"
        "jammed", "silence", "silenced" -> "Prevents skill and tech ability usage"
        "overdrive", "ring_alignment" -> "Increases outgoing damage"
        "charged" -> "Telegraphing a powerful attack"
        "stability_broken", "broken" -> "Stability depleted; takes +25% damage from direct hits"
        else -> null
    }

fun combatStatusIsDebuff(statusId: String): Boolean {
    CombatConditionArt.forStatus(statusId)?.let { return !it.beneficial }
    return when (statusId.lowercase(Locale.ROOT)) {
        "heal", "charged", "ring_frequency_shock", "ring_frequency_burn" -> false
        else -> true
    }
}

fun combatStatusColor(statusId: String): Color {
    CombatConditionArt.forStatus(statusId)?.let { return it.accent }
    frequencyShiftColor(statusId)?.let { return it }
    return when (statusId.lowercase(Locale.ROOT)) {
        "static" -> CombatElementPalette.SHOCK
        "charged" -> Color(0xFFFFB74D)
        "poison" -> CombatElementPalette.ACID
        "wet", "water" -> CombatElementPalette.FREEZE
        "heal" -> CombatElementPalette.HEAL
        "stability_broken", "broken" -> Color(0xFFB388FF)
        CrewBuildPrototype.OPENING_STATUS -> CrewOpeningRose
        else -> Color(0xFF9E9E9E)
    }
}

fun combatStatusIcon(statusId: String): ImageVector {
    when (CombatConditionArt.forStatus(statusId)) {
        CombatConditionArt.FREEZE -> return Icons.Rounded.AcUnit
        CombatConditionArt.SHORT -> return Icons.Rounded.Bolt
        CombatConditionArt.STUN -> return Icons.Rounded.Star
        CombatConditionArt.SILENCE -> return if (statusId.equals("jammed", ignoreCase = true)) Icons.Rounded.Block else Icons.Rounded.VolumeOff
        CombatConditionArt.MELTDOWN -> return Icons.Rounded.Whatshot
        CombatConditionArt.EROSION -> return Icons.Rounded.Science
        CombatConditionArt.BLEED -> return Icons.Rounded.WaterDrop
        CombatConditionArt.INVULNERABLE -> return Icons.Rounded.Lock
        CombatConditionArt.MIRROR_GUARD -> return Icons.Rounded.Undo
        CombatConditionArt.GUARD, CombatConditionArt.SHIELD -> return Icons.Rounded.Shield
        CombatConditionArt.BRACED -> return Icons.Rounded.VerticalAlignBottom
        CombatConditionArt.BRITTLE -> return Icons.Rounded.LayersClear
        CombatConditionArt.EXPOSED -> return Icons.Rounded.CrisisAlert
        CombatConditionArt.MARKED -> return Icons.Rounded.GpsFixed
        CombatConditionArt.TETHERED -> return Icons.Rounded.Link
        CombatConditionArt.DISCORD -> return Icons.Rounded.TrendingDown
        CombatConditionArt.BLIND -> return Icons.Rounded.VisibilityOff
        CombatConditionArt.CONFUSED -> return Icons.Rounded.SyncProblem
        CombatConditionArt.OVERDRIVE -> return Icons.Rounded.KeyboardDoubleArrowUp
        CombatConditionArt.REGEN, CombatConditionArt.AFTERCARE -> return Icons.Rounded.Add
        null -> Unit
    }
    return when (statusId.lowercase(Locale.ROOT)) {
        "static" -> Icons.Rounded.Bolt
        "wet", "water" -> Icons.Rounded.WaterDrop
        "poison" -> Icons.Rounded.Science
        "ring_frequency_shock", "ring_frequency_burn" -> Icons.Rounded.GraphicEq
        CrewBuildPrototype.OPENING_STATUS -> Icons.Rounded.KeyboardDoubleArrowRight
        "heal" -> Icons.Rounded.AutoAwesome
        "stability_broken", "broken" -> Icons.Rounded.HeartBroken
        "charged" -> Icons.Rounded.Warning
        else -> Icons.Rounded.Warning
    }
}

fun combatStatIcon(stat: String): ImageVector = when (stat.lowercase(Locale.ROOT)) {
    "strength", "str", "atk" -> Icons.Rounded.FlashOn
    "defense", "def", "vitality", "vit" -> Icons.Rounded.Shield
    "speed", "spd", "agility", "agi" -> Icons.Rounded.Speed
    "focus", "foc", "int", "psi" -> Icons.Rounded.Bolt
    "accuracy", "acc" -> Icons.Rounded.GpsFixed
    "evasion", "eva" -> Icons.Rounded.DirectionsRun
    "crit", "crit_rate", "crit_chance" -> Icons.Rounded.Star
    "resist", "status_resist", "stability" -> Icons.Rounded.Security
    "hp", "max_hp" -> Icons.Rounded.Favorite
    "luck", "lck" -> Icons.Rounded.AutoAwesome
    else -> Icons.Rounded.Tune
}

fun CombatantState.hasVisibleOpening(): Boolean = isAlive && statusEffects.any {
    it.id == CrewBuildPrototype.OPENING_STATUS && it.sourceId != null
}

fun CombatantState.hasTopLeftConditionBadge(): Boolean = isAlive && statusEffects.any {
    CombatConditionArt.forStatus(it.id)?.anchorSlot() == ConditionAnchorSlot.TOP_LEFT
}

private val SHIELD_STANCE_PRIORITY = listOf(
    CombatConditionArt.INVULNERABLE,
    CombatConditionArt.MIRROR_GUARD,
    CombatConditionArt.SHIELD,
    CombatConditionArt.GUARD,
    CombatConditionArt.BRACED
)

private val SHIELD_STANCE_SET = SHIELD_STANCE_PRIORITY.toSet()

fun isConditionArtCovered(statusId: String, visible: List<CombatConditionArt>): Boolean {
    val art = CombatConditionArt.forStatus(statusId) ?: return false
    if (art in visible) return true
    return art in SHIELD_STANCE_SET && visible.any { it in SHIELD_STANCE_SET }
}

private val DEBUFF_VISUAL_PRIORITY = listOf(
    CombatConditionArt.FREEZE,
    CombatConditionArt.STUN,
    CombatConditionArt.SHORT,
    CombatConditionArt.MELTDOWN,
    CombatConditionArt.EROSION,
    CombatConditionArt.BLEED,
    CombatConditionArt.BRITTLE,
    CombatConditionArt.MARKED,
    CombatConditionArt.DISCORD,
    CombatConditionArt.EXPOSED,
    CombatConditionArt.BLIND,
    CombatConditionArt.SILENCE,
    CombatConditionArt.CONFUSED,
    CombatConditionArt.TETHERED
)

@Composable
fun visibleConditionArt(actor: CombatantState?): List<CombatConditionArt> {
    if (actor == null || !actor.isAlive) return emptyList()
    val preview = LocalConditionArtPreview.current?.takeIf { actor.combatant.id in it.targets }
    if (preview != null) return if (preview.visible) listOf(preview.effect) else emptyList()
    val active = actor.statusEffects.mapNotNull { CombatConditionArt.forStatus(it.id) }.toSet()
    if (active.isEmpty()) return emptyList()

    // Cap simultaneous full-sprite overlays so characters stay legible (max 2 normally, max 1 while
    // BrokenFieldOverlay is already wrapping the sprite). Overflow effects still appear in the status rail.
    val maxSlots = if (actor.breakTurns > 0) 1 else 2

    // Collapse stacked defensive barriers/stances to the strongest single perimeter visual so
    // combos like Guard + Shield or Guard + Invulnerable don't double-draw or leak into old pips.
    val barrier = SHIELD_STANCE_PRIORITY.firstOrNull { it in active }
    val nonBarrierBeneficial = CombatConditionArt.entries.filter {
        it in active && it.beneficial && it !in SHIELD_STANCE_SET
    }
    val orderedDebuffs = buildList {
        for (art in DEBUFF_VISUAL_PRIORITY) {
            if (art in active) add(art)
        }
        for (art in CombatConditionArt.entries) {
            if (art in active && !art.beneficial && art !in this) add(art)
        }
    }

    // Draw perimeter/beneficial art behind high-priority debuffs within the sprite overlay cap.
    val chosen = ArrayList<CombatConditionArt>(maxSlots)
    if (barrier != null && chosen.size < maxSlots) chosen += barrier
    for (debuff in orderedDebuffs) {
        if (chosen.size >= maxSlots) break
        chosen += debuff
    }
    for (buff in nonBarrierBeneficial) {
        if (chosen.size >= maxSlots) break
        chosen += buff
    }
    return chosen
}

private data class RetainedConditionLayout(
    val displace: Boolean,
    val stacks: Int
)

private fun CombatConditionArt.hybridEnterDurationMs(): Int = when (hybridSpec()?.motion) {
    HybridMotion.LOCK_SNAP -> 220
    HybridMotion.RISE_FLARE -> 260
    HybridMotion.SLAM_SEAL -> if (this == CombatConditionArt.FREEZE) 200 else 180
    HybridMotion.ZAP_JOLT -> 190
    HybridMotion.DRIP_DRIFT -> 250
    null -> duration
}

private fun CombatConditionArt.hybridExitDurationMs(): Int = when (hybridSpec()?.motion) {
    HybridMotion.LOCK_SNAP -> 220
    HybridMotion.RISE_FLARE -> 260
    HybridMotion.SLAM_SEAL -> if (this == CombatConditionArt.FREEZE) 240 else 220
    HybridMotion.ZAP_JOLT -> 180
    HybridMotion.DRIP_DRIFT -> if (this == CombatConditionArt.EROSION || this == CombatConditionArt.BLEED) 220 else 240
    null -> 200
}

private fun statusEnterDelayMs(
    targetId: String,
    effect: CombatConditionArt,
    log: List<CombatLogEntry>,
    mountedLogSize: Int
): Long {
    val statusIndex = log.indexOfLast {
        it is CombatLogEntry.StatusApplied &&
            it.targetId == targetId &&
            CombatConditionArt.forStatus(it.statusId) == effect
    }
    if (statusIndex < 0 || statusIndex < mountedLogSize) return 0L
    val queued = log.subList(0, statusIndex)
        .lastOrNull { it is CombatLogEntry.ActionQueued } as? CombatLogEntry.ActionQueued
    val actionIntroMs = when (queued?.action) {
        is CombatAction.SkillUse,
        is CombatAction.ItemUse,
        is CombatAction.SnackUse -> 360L
        else -> 0L
    }
    // Sync status/elemental arrival with damage impact contact (85ms after attack/skill intro).
    return actionIntroMs + 85L
}

@Composable
fun CombatConditionOverlay(
    actor: CombatantState?,
    log: List<CombatLogEntry>,
    modifier: Modifier = Modifier,
    face: Boolean = false
) {
    val targetId = actor?.combatant?.id
    val isAlive = actor?.isAlive == true
    val mountedLogSize = remember(targetId) { log.size }
    val exitingEffects = remember(targetId) { mutableStateMapOf<CombatConditionArt, RetainedConditionLayout>() }
    val lastRendered = remember(targetId) { LinkedHashMap<CombatConditionArt, RetainedConditionLayout>() }

    if (actor == null || !isAlive || targetId == null) {
        LaunchedEffect(targetId, isAlive) {
            exitingEffects.clear()
            lastRendered.clear()
        }
        return
    }

    val preview = LocalConditionArtPreview.current?.takeIf { targetId in it.targets }
    val effects = visibleConditionArt(actor)
    val hasLowerRim = effects.any {
        it == CombatConditionArt.FREEZE || it == CombatConditionArt.MELTDOWN ||
            it == CombatConditionArt.GUARD || it == CombatConditionArt.BRACED
    }
    val claimedSlots = mutableSetOf<ConditionAnchorSlot>()
    val currentLayouts = LinkedHashMap<CombatConditionArt, RetainedConditionLayout>(effects.size)
    for (effect in effects) {
        val slot = effect.anchorSlot()
        val lowerRimConflict = hasLowerRim && slot == ConditionAnchorSlot.BOTTOM_RIGHT
        val displace = lowerRimConflict || (slot != ConditionAnchorSlot.PERIMETER && !claimedSlots.add(slot))
        val stacks = actor.statusEffects.firstOrNull { CombatConditionArt.forStatus(it.id) == effect }?.stacks ?: 1
        currentLayouts[effect] = RetainedConditionLayout(displace = displace, stacks = stacks)
    }

    // Switching directly between two previewed effects replaces immediately without overlapping exits.
    val suppressExitRetention = preview != null && preview.visible
    val removedNow = if (suppressExitRetention) {
        emptyMap()
    } else {
        lastRendered.filterKeys { it !in currentLayouts && it !in exitingEffects }
    }

    LaunchedEffect(targetId, effects, preview?.effect, preview?.visible) {
        if (suppressExitRetention) {
            exitingEffects.clear()
        } else {
            effects.forEach { exitingEffects.remove(it) }
            removedNow.forEach { (effect, layout) -> exitingEffects[effect] = layout }
        }
        lastRendered.clear()
        lastRendered.putAll(currentLayouts)
    }

    val exitingToDraw = if (suppressExitRetention) {
        emptyMap()
    } else {
        buildMap {
            exitingEffects.forEach { (effect, layout) ->
                if (effect !in currentLayouts) put(effect, layout)
            }
            removedNow.forEach { (effect, layout) ->
                if (effect !in currentLayouts) put(effect, layout)
            }
        }
    }

    // Render exiting effects behind active ones so a replacement status reads cleanly on top.
    for ((effect, layout) in exitingToDraw) {
        androidx.compose.runtime.key(targetId, effect) {
            ConditionMark(
                effect = effect,
                face = face,
                displace = layout.displace,
                replay = preview?.replay,
                tick = -1,
                previewTickReplay = 0,
                stacks = layout.stacks,
                phaseOffset = (targetId.hashCode() and 0xFF) / 256f,
                exiting = true,
                onExitComplete = { exitingEffects.remove(effect) },
                modifier = modifier
            )
        }
    }

    for ((effect, layout) in currentLayouts) {
        androidx.compose.runtime.key(targetId, effect) {
            // Only this condition's own tick triggers the DoT/HoT tick pulse.
            val tick = if (preview == null) {
                when (effect) {
                    CombatConditionArt.MELTDOWN,
                    CombatConditionArt.EROSION,
                    CombatConditionArt.BLEED -> log.indexOfLast {
                        it is CombatLogEntry.Damage && it.targetId == targetId &&
                            it.sourceId.startsWith("status_") &&
                            CombatConditionArt.forStatus(it.sourceId.removePrefix("status_")) == effect
                    }
                    CombatConditionArt.REGEN,
                    CombatConditionArt.AFTERCARE -> log.indexOfLast {
                        it is CombatLogEntry.Heal && it.targetId == targetId &&
                            it.sourceId.startsWith("status_") &&
                            CombatConditionArt.forStatus(it.sourceId.removePrefix("status_")) == effect &&
                            it.amount > 0
                    }
                    else -> -1
                }
            } else -1
            val enterDelayMs = remember(targetId, effect, preview != null) {
                if (preview != null) 0L else statusEnterDelayMs(targetId, effect, log, mountedLogSize)
            }
            ConditionMark(
                effect = effect,
                face = face,
                displace = layout.displace,
                replay = preview?.replay,
                tick = tick,
                previewTickReplay = preview?.tickReplay ?: 0,
                stacks = layout.stacks,
                phaseOffset = (targetId.hashCode() and 0xFF) / 256f,
                enterDelayMs = enterDelayMs,
                exiting = false,
                onExitComplete = {},
                modifier = modifier.testTag("condition-art-$targetId-${effect.name.lowercase(Locale.ROOT)}")
            )
        }
    }
}

@Composable
private fun ConditionMark(
    effect: CombatConditionArt,
    face: Boolean,
    displace: Boolean,
    replay: Int?,
    tick: Int,
    previewTickReplay: Int,
    stacks: Int,
    phaseOffset: Float,
    enterDelayMs: Long = 0L,
    exiting: Boolean,
    onExitComplete: () -> Unit,
    modifier: Modifier
) {
    val motionDisabled = LocalConditionMotionDisabled.current
    val flashesDisabled = LocalConditionFlashesDisabled.current
    val suppressBursts = motionDisabled || flashesDisabled
    val hybridSpec = effect.hybridSpec()
    val textureLoader = LocalConditionTextureLoader.current
    val hybridPainter = if (hybridSpec != null && textureLoader != null) {
        textureLoader(hybridSpec.assetPath)
    } else null
    val hasHybridArt = hybridSpec != null && hybridPainter != null &&
        hybridPainter.intrinsicSize.width > 0f && hybridPainter.intrinsicSize.height > 0f

    val enterAnim = remember { Animatable(if (motionDisabled && enterDelayMs <= 0L) 1f else 0f) }
    val tickAnim = remember { Animatable(0f) }
    val exitAnim = remember { Animatable(0f) }
    val initialTick = remember { tick }
    val initialPreviewTick = remember { previewTickReplay }

    LaunchedEffect(effect, replay, exiting, motionDisabled, hasHybridArt) {
        if (exiting) return@LaunchedEffect
        val pendingDelay = if (replay == null && enterAnim.value <= 0.001f) enterDelayMs else 0L
        if (pendingDelay > 0L) {
            enterAnim.snapTo(0f)
            delay(pendingDelay)
        }
        if (motionDisabled && !hasHybridArt) {
            enterAnim.snapTo(1f)
        } else if (motionDisabled) {
            // Reduced motion: gentle 140ms alpha fade-in on replay or live impact appearance.
            if (replay != null || pendingDelay > 0L) {
                enterAnim.snapTo(0f)
                enterAnim.animateTo(1f, tween(140, easing = LinearEasing))
            } else {
                enterAnim.snapTo(1f)
            }
        } else {
            enterAnim.snapTo(0f)
            val dur = if (hasHybridArt) effect.hybridEnterDurationMs() else effect.duration
            enterAnim.animateTo(1f, tween(dur, easing = LinearEasing))
        }
    }

    LaunchedEffect(effect, tick, previewTickReplay, motionDisabled) {
        val realTickFired = tick > initialTick && tick >= 0
        val previewTickFired = previewTickReplay > initialPreviewTick
        if (!realTickFired && !previewTickFired) return@LaunchedEffect
        tickAnim.snapTo(1f)
        val dur = if (motionDisabled) 180 else 320
        tickAnim.animateTo(0f, tween(dur, easing = LinearOutSlowInEasing))
    }

    LaunchedEffect(exiting, motionDisabled, hasHybridArt) {
        if (!exiting) {
            exitAnim.snapTo(0f)
        } else {
            exitAnim.snapTo(0f)
            val dur = if (motionDisabled) 140 else effect.hybridExitDurationMs()
            exitAnim.animateTo(1f, tween(dur, easing = LinearEasing))
            onExitComplete()
        }
    }

    // Read the clock in the canvas so the animation only invalidates drawing.
    val cycle = if (motionDisabled) null else {
        val period = when (effect) {
            CombatConditionArt.SHORT -> 1150
            CombatConditionArt.MELTDOWN, CombatConditionArt.BLEED -> 1550
            CombatConditionArt.FREEZE, CombatConditionArt.SHIELD, CombatConditionArt.INVULNERABLE,
            CombatConditionArt.MIRROR_GUARD -> 2900
            else -> 2200
        }
        rememberInfiniteTransition(label = "condition motion").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(period, easing = LinearEasing)),
            label = "condition cycle"
        )
    }
    Canvas(modifier) {
        if (size.minDimension <= 0f) return@Canvas
        val enterProgress = enterAnim.value.coerceIn(0f, 1f)
        val tickPulse = tickAnim.value.coerceIn(0f, 1f)
        val exitProgress = exitAnim.value.coerceIn(0f, 1f)
        val progress = cycle?.let { (it.value + phaseOffset) % 1f } ?: .18f
        val activity = if (cycle == null) 0f else wave(progress)
        if (hasHybridArt) {
            drawHybridCondition(
                effect = effect,
                spec = hybridSpec!!,
                painter = hybridPainter!!,
                enter = enterProgress,
                tickPulse = tickPulse,
                exit = exitProgress,
                progress = progress,
                activity = activity,
                face = face,
                displace = displace,
                motionDisabled = motionDisabled,
                flashesDisabled = flashesDisabled
            )
            return@Canvas
        }
        val arrival = if (suppressBursts) 0f else maxOf(1f - enterProgress, tickPulse)
        val legacyFade = 1f - exitProgress
        if (legacyFade <= 0.01f || enterProgress <= 0.001f) return@Canvas
        when (effect) {
            CombatConditionArt.FREEZE -> drawFrost(arrival, progress, face)
            CombatConditionArt.SHORT -> drawShort(arrival, progress, face)
            CombatConditionArt.STUN -> drawLostAction(effect, arrival, progress, face, displace)
            CombatConditionArt.SILENCE -> drawSkillLock(effect, arrival, progress, face, displace)
            CombatConditionArt.MELTDOWN -> drawEmbers(arrival, progress, face)
            CombatConditionArt.EROSION -> drawCorrosion(stacks, arrival, progress, face)
            CombatConditionArt.BLEED -> drawBleed(arrival, progress, face, displace)
            CombatConditionArt.SHIELD, CombatConditionArt.INVULNERABLE, CombatConditionArt.MIRROR_GUARD ->
                drawBarrier(effect, arrival, progress, face)
            CombatConditionArt.GUARD, CombatConditionArt.BRACED -> drawStance(effect, arrival, progress, face)
            CombatConditionArt.BRITTLE -> drawFractures(arrival, progress, face)
            CombatConditionArt.EXPOSED -> drawOpenSeam(arrival, activity, face, displace)
            CombatConditionArt.MARKED, CombatConditionArt.TETHERED ->
                drawMarked(effect, arrival + .34f * activity, face, displace)
            CombatConditionArt.DISCORD, CombatConditionArt.BLIND, CombatConditionArt.CONFUSED ->
                drawReducedOutput(effect, arrival + .60f * activity, progress, face, displace)
            CombatConditionArt.OVERDRIVE -> drawOverdrive(arrival, progress, face, displace)
            CombatConditionArt.REGEN, CombatConditionArt.AFTERCARE ->
                drawRegen(effect, arrival, progress, face, displace)
        }
    }
}

private fun wave(progress: Float): Float = .5f - .5f * cos(progress * (2f * PI.toFloat()))

private fun easeOutCubic(t: Float): Float {
    val u = 1f - t.coerceIn(0f, 1f)
    return 1f - u * u * u
}

private fun easeInCubic(t: Float): Float {
    val c = t.coerceIn(0f, 1f)
    return c * c * c
}

private fun easeOutBack(t: Float, overshoot: Float = 1.4f): Float {
    val c = t.coerceIn(0f, 1f)
    val c3 = overshoot + 1f
    val x = c - 1f
    return 1f + c3 * x * x * x + overshoot * x * x
}

private fun DrawScope.drawHybridCondition(
    effect: CombatConditionArt,
    spec: HybridConditionSpec,
    painter: Painter,
    enter: Float,
    tickPulse: Float,
    exit: Float,
    progress: Float,
    activity: Float,
    face: Boolean,
    displace: Boolean,
    motionDisabled: Boolean,
    flashesDisabled: Boolean
) {
    val g = ConditionGeometry(this, face)
    val baseX = if (face) spec.faceAnchorX else spec.anchorX
    val rawY = if (face) spec.faceAnchorY else spec.anchorY
    val baseY = when {
        !displace -> rawY
        rawY < 0.45f -> (rawY + 0.18f).coerceAtMost(0.76f)
        else -> (rawY - 0.18f).coerceAtLeast(0.22f)
    }
    val anchor = g.point(baseX, baseY)
    val aspect = (painter.intrinsicSize.height / painter.intrinsicSize.width).coerceIn(0.35f, 2.2f)
    val baseW = size.minDimension * (if (face) spec.faceWidthFraction else spec.widthFraction)
    val baseH = baseW * aspect

    val en = enter.coerceIn(0f, 1f)
    val ex = exit.coerceIn(0f, 1f)
    val tk = tickPulse.coerceIn(0f, 1f)
    val idleWeight = (1f - ex).coerceIn(0f, 1f)

    // Reduced-motion mode: clean alpha fade-in/out and subtle tick glow only.
    if (motionDisabled) {
        val alpha = (en * (1f - ex)).coerceIn(0f, 1f)
        if (alpha <= 0.005f) return
        val glowRadius = maxOf(baseW, baseH) * 0.60f
        val glowAlpha = ((0.30f + 0.14f * tk) * alpha).coerceIn(0f, if (flashesDisabled) 0.36f else 0.48f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    spec.glowColor.copy(alpha = glowAlpha),
                    spec.glowColor.copy(alpha = glowAlpha * 0.35f),
                    Color.Transparent
                ),
                center = anchor,
                radius = glowRadius
            ),
            radius = glowRadius,
            center = anchor
        )
        translate(left = anchor.x - baseW / 2f, top = anchor.y - baseH / 2f) {
            with(painter) {
                draw(size = Size(baseW, baseH), alpha = 0.95f * alpha)
            }
        }
        return
    }

    val isMarkTarget = effect == CombatConditionArt.MARKED
    val isFreeze = effect == CombatConditionArt.FREEZE
    val isDisorient = effect == CombatConditionArt.CONFUSED
    val isDripDot = effect == CombatConditionArt.EROSION || effect == CombatConditionArt.BLEED

    var offsetX = 0f
    var offsetY = 0f
    var scaleX = 1f
    var scaleY = 1f
    var rotationDeg = 0f
    var enterAlpha = 1f
    var exitAlpha = 1f
    var glowBoost = 0f

    val enEase = easeOutCubic(en)
    val exEase = easeOutCubic(ex)

    when (spec.motion) {
        HybridMotion.LOCK_SNAP -> {
            // Appear: crisp inward snap 1.22x -> 1.00x; Marked/Tethered rotates 28° -> 0°.
            val snapScale = 1.22f - 0.22f * easeOutBack(en, overshoot = 0.9f)
            val idleBreath = (if (isMarkTarget) 0.965f + 0.065f * activity else 0.975f + 0.045f * activity)
            val exitScale = 1f + 0.16f * exEase
            val combinedScale = snapScale * (1f + (idleBreath - 1f) * idleWeight) * exitScale
            scaleX = combinedScale
            scaleY = combinedScale
            if (isMarkTarget) {
                rotationDeg = (1f - enEase) * 28f - exEase * 18f
            }
            enterAlpha = (en / 0.45f).coerceIn(0f, 1f)
            exitAlpha = (1f - exEase * 1.05f).coerceIn(0f, 1f)
            glowBoost = sin(en * PI.toFloat()) * 0.22f + (if (ex > 0f) (1f - ex) * 0.24f else 0f)
        }

        HybridMotion.RISE_FLARE -> {
            // Appear: rises from +10% Y -> 0%, scales 0.78x -> 1.05x -> 1.00x.
            val enterScale = 0.78f + 0.22f * easeOutBack(en, overshoot = 1.6f)
            val idleScale = 0.98f + 0.045f * activity
            val tickScale = 1f + 0.11f * tk
            val exitScaleX = 1f - 0.14f * exEase
            val exitScaleY = 1f + 0.08f * exEase
            scaleX = enterScale * (1f + (idleScale - 1f) * idleWeight) * tickScale * exitScaleX
            scaleY = enterScale * (1f + (idleScale - 1f) * idleWeight) * tickScale * exitScaleY
            offsetY = size.height * (0.10f * (1f - enEase)) +
                (-size.height * 0.024f * activity * idleWeight) +
                (-size.height * 0.045f * tk) +
                (-size.height * 0.11f * exEase)
            enterAlpha = (en / 0.52f).coerceIn(0f, 1f)
            exitAlpha = (1f - exEase).coerceIn(0f, 1f)
            glowBoost = sin(en * PI.toFloat()) * 0.20f + tk * 0.26f
        }

        HybridMotion.SLAM_SEAL -> {
            if (isFreeze) {
                // Freeze: surges up +8% Y -> 0%; exit sinks +6% Y and dissolves.
                val enterScale = 0.86f + 0.14f * easeOutBack(en, overshoot = 1.2f)
                val idleScale = 0.98f + 0.035f * activity
                val exitScale = 1f - 0.08f * exEase
                val combined = enterScale * (1f + (idleScale - 1f) * idleWeight) * exitScale
                scaleX = combined
                scaleY = combined
                offsetY = size.height * (0.08f * (1f - enEase) + 0.06f * exEase)
            } else {
                // Brittle / Exposed: cracks in 1.18x -> 1.00x + 1-beat micro-jolt; exit closes inward 1.00x -> 0.82x.
                val enterScale = 1.18f - 0.18f * easeOutBack(en, overshoot = 1.1f)
                val idleScale = 0.98f + 0.045f * activity
                val exitScale = 1f - 0.18f * exEase
                val combined = enterScale * (1f + (idleScale - 1f) * idleWeight) * exitScale
                scaleX = combined
                scaleY = combined
                offsetX = size.width * sin(en * 2f * PI.toFloat()) * (1f - en) * 0.022f
            }
            enterAlpha = (en / 0.42f).coerceIn(0f, 1f)
            exitAlpha = (1f - exEase).coerceIn(0f, 1f)
            glowBoost = sin(en * PI.toFloat()) * 0.22f
        }

        HybridMotion.ZAP_JOLT -> {
            // Appear: energetic snap 0.72x -> 1.11x -> 1.00x + damped horizontal jolt.
            val enterScale = 0.72f + 0.28f * easeOutBack(en, overshoot = 2.0f)
            val idleScale = 0.97f + 0.055f * activity
            val exitScale = 1f - 0.14f * exEase
            val combined = enterScale * (1f + (idleScale - 1f) * idleWeight) * exitScale
            scaleX = combined
            scaleY = combined
            offsetX = size.width * sin(en * 3f * PI.toFloat()) * (1f - en) * 0.036f
            offsetY = size.height * 0.03f * exEase
            enterAlpha = (en / 0.35f).coerceIn(0f, 1f)
            // Disappear: crisp 2-beat power-cut flicker (or smooth fast fade if flashes disabled).
            exitAlpha = if (ex <= 0f) {
                1f
            } else if (flashesDisabled) {
                (1f - exEase).coerceIn(0f, 1f)
            } else {
                when {
                    ex < 0.26f -> 1f - (ex / 0.26f) * 0.72f
                    ex < 0.44f -> 0.28f + ((ex - 0.26f) / 0.18f) * 0.46f
                    else -> (0.74f * (1f - (ex - 0.44f) / 0.56f)).coerceIn(0f, 1f)
                }
            }
            glowBoost = (1f - en) * 0.28f
        }

        HybridMotion.DRIP_DRIFT -> {
            // Appear: settles from -8% Y -> 0%; Blind/Confused spirals -22° -> 0°.
            val enterScale = 0.86f + 0.14f * easeOutBack(en, overshoot = 1.1f)
            val idleScale = 0.985f + 0.03f * activity
            val tickScale = 1f + 0.10f * tk
            val exitScale = 1f - 0.12f * exEase
            val combined = enterScale * (1f + (idleScale - 1f) * idleWeight) * tickScale * exitScale
            scaleX = combined
            scaleY = combined
            val idleBobY = if (isDisorient) 0f else size.height * (0.016f * (activity - 0.5f)) * idleWeight
            val exitMoveY = if (isDripDot) size.height * 0.09f * exEase else -size.height * 0.07f * exEase
            offsetY = -size.height * 0.08f * (1f - enEase) + idleBobY + size.height * 0.048f * tk + exitMoveY
            rotationDeg = when {
                isDisorient -> -22f * (1f - enEase) + ((progress * 18f - 9f) * idleWeight) + 14f * exEase
                !isDripDot -> 10f * exEase
                else -> 0f
            }
            enterAlpha = (en / 0.50f).coerceIn(0f, 1f)
            exitAlpha = (1f - exEase).coerceIn(0f, 1f)
            glowBoost = sin(en * PI.toFloat()) * 0.16f + tk * 0.24f
        }
    }

    val masterAlpha = (enterAlpha * exitAlpha).coerceIn(0f, 1f)
    if (masterAlpha <= 0.004f) return

    val center = Offset(anchor.x + offsetX, anchor.y + offsetY)
    val drawW = baseW * scaleX
    val drawH = baseH * scaleY
    val glowRadius = maxOf(drawW, drawH) * 0.62f
    val maxGlow = if (flashesDisabled) 0.42f else 0.66f
    val glowAlpha = ((0.28f + 0.16f * activity * idleWeight + glowBoost) * masterAlpha).coerceIn(0f, maxGlow)

    // 1. Soft procedural under-glow that integrates the inked texture into the sprite's lighting.
    if (glowAlpha > 0.005f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    spec.glowColor.copy(alpha = glowAlpha),
                    spec.glowColor.copy(alpha = glowAlpha * 0.35f),
                    Color.Transparent
                ),
                center = center,
                radius = glowRadius
            ),
            radius = glowRadius,
            center = center
        )
    }

    // 2. Inked raster VFX overlay with subtle procedural breath/alpha modulation.
    val artAlpha = ((0.88f + 0.12f * activity) * masterAlpha).coerceIn(0f, 1f)
    if (artAlpha > 0.005f) {
        rotate(degrees = rotationDeg, pivot = center) {
            translate(left = center.x - drawW / 2f, top = center.y - drawH / 2f) {
                with(painter) {
                    draw(size = Size(drawW, drawH), alpha = artAlpha)
                }
            }
        }
    }

    // 3. Archetype-specific procedural transition accents (enter flash rings, exit shards/flecks/droplets).
    if (!flashesDisabled) {
        val accentRadius = maxOf(baseW, baseH) * 0.48f
        when (spec.motion) {
            HybridMotion.LOCK_SNAP -> {
                if (ex > 0f && ex < 1f) {
                    val ringA = ((1f - exEase) * 0.62f).coerceIn(0f, 0.62f)
                    // Crisp outward shards releasing from the barrier/lock rim.
                    val shardCount = 6
                    val shardLen = (size.minDimension * 0.055f) * (1f - exEase * 0.45f)
                    repeat(shardCount) { i ->
                        val angle = (i * (2.0 * PI / shardCount) + 0.35).toFloat()
                        val innerR = accentRadius * (0.72f + 0.46f * exEase)
                        val start = Offset(anchor.x + cos(angle) * innerR, anchor.y + sin(angle) * innerR)
                        val end = Offset(anchor.x + cos(angle) * (innerR + shardLen), anchor.y + sin(angle) * (innerR + shardLen))
                        drawLine(
                            color = spec.glowColor.copy(alpha = ringA),
                            start = start,
                            end = end,
                            strokeWidth = (size.minDimension * 0.015f).coerceAtLeast(1.4f),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            HybridMotion.RISE_FLARE -> {
                if (ex > 0f && ex < 1f) {
                    val wispA = ((1f - exEase) * 0.72f).coerceIn(0f, 0.72f)
                    val offsets = floatArrayOf(-0.34f, -0.10f, 0.16f, 0.36f)
                    offsets.forEachIndexed { i, relX ->
                        val x = anchor.x + baseW * relX * 0.55f
                        val y = anchor.y - size.height * (0.04f + 0.16f * exEase + (i % 2) * 0.03f)
                        val r = (size.minDimension * (0.014f + (i % 2) * 0.005f)) * (1f - exEase * 0.5f)
                        drawCircle(color = spec.glowColor.copy(alpha = wispA), radius = r, center = Offset(x, y))
                    }
                }
            }

            HybridMotion.SLAM_SEAL -> {
                if (isFreeze && ex > 0f && ex < 1f) {
                    // Falling frost flecks as stasis thaws.
                    val fleckA = ((1f - exEase) * 0.75f).coerceIn(0f, 0.75f)
                    val relXs = floatArrayOf(-0.38f, -0.18f, 0.04f, 0.24f, 0.40f)
                    relXs.forEachIndexed { i, relX ->
                        val x = anchor.x + baseW * relX * 0.52f
                        val y = anchor.y + size.height * (0.02f + 0.12f * exEase + (i % 3) * 0.02f)
                        val r = (size.minDimension * 0.014f) * (1f - exEase * 0.4f)
                        drawCircle(color = Color(0xFFE6FAFF).copy(alpha = fleckA), radius = r, center = Offset(x, y))
                    }
                }
            }

            HybridMotion.ZAP_JOLT -> Unit

            HybridMotion.DRIP_DRIFT -> {
                if (isDripDot && ex > 0f && ex < 1f) {
                    // Small falling droplets as erosion/bleed clears.
                    val dropA = ((1f - exEase) * 0.75f).coerceIn(0f, 0.75f)
                    val relXs = floatArrayOf(-0.24f, 0.05f, 0.26f)
                    relXs.forEachIndexed { i, relX ->
                        val x = anchor.x + baseW * relX * 0.45f
                        val y = anchor.y + size.height * (0.04f + 0.13f * easeInCubic(ex) + (i % 2) * 0.025f)
                        val r = (size.minDimension * 0.014f) * (1f - exEase * 0.35f)
                        drawCircle(color = spec.glowColor.copy(alpha = dropA), radius = r, center = Offset(x, y))
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawTravelingHighlight(path: Path, progress: Float, color: Color, width: Float) {
    val measure = PathMeasure().apply { setPath(path, forceClosed = false) }
    val end = (progress * 1.26f) * measure.length
    val start = (end - .26f * measure.length).coerceAtLeast(0f)
    val streak = Path()
    if (measure.getSegment(start, end.coerceAtMost(measure.length), streak)) {
        drawPath(streak, color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

private class ConditionGeometry(private val scope: DrawScope, private val face: Boolean) {
    fun point(x: Float, y: Float): Offset {
        val inset = if (face) .08f else .10f
        return Offset(scope.size.width * (inset + x * (1f - 2f * inset)), scope.size.height * y)
    }

    fun path(vararg vertices: Float, closed: Boolean = false): Path = Path().apply {
        val first = point(vertices[0], vertices[1])
        moveTo(first.x, first.y)
        for (index in 2 until vertices.size step 2) {
            val next = point(vertices[index], vertices[index + 1])
            lineTo(next.x, next.y)
        }
        if (closed) close()
    }

    fun stroke(width: Float) = Stroke(
        width = (scope.size.minDimension * width).coerceAtLeast(1f),
        cap = StrokeCap.Round,
        join = StrokeJoin.Round
    )
}

private fun DrawScope.drawFrost(arrival: Float, progress: Float, face: Boolean) {
    val g = ConditionGeometry(this, face)
    val lift = arrival * .15f
    val ice = g.path(
        0f, .76f + lift, .12f, .80f, .09f, .65f + lift, .24f, .78f, .28f, .69f + lift,
        .40f, .84f, .59f, .86f, .69f, .73f + lift, .76f, .80f, .92f, .61f + lift,
        .89f, .77f, 1f, .72f + lift, .89f, .89f, .65f, .96f, .33f, .95f, .12f, .89f,
        closed = true
    )
    val accent = CombatConditionArt.FREEZE.accent
    drawPath(ice, Color(0xFF10273E), style = g.stroke(.033f))
    drawPath(ice, Brush.verticalGradient(listOf(Color(0xFFF0FAFF), accent, Color(0xFF387EAA)), size.height * .62f, size.height))
    val facets = g.path(.09f, .65f + lift, .24f, .87f, .24f, .78f, .40f, .88f, .59f, .92f, .76f, .84f, .92f, .61f + lift)
    drawPath(g.path(.09f, .65f + lift, .24f, .87f, .33f, .95f, .12f, .89f, closed = true), Color(0xFF509AC2))
    drawPath(g.path(.92f, .61f + lift, .76f, .84f, .65f, .96f, .89f, .89f, closed = true), Color(0xFF509AC2))
    drawPath(ice, accent, style = g.stroke(.012f))
    drawPath(facets, Color(0xFFE2F8FF).copy(alpha = .70f), style = g.stroke(.010f))
    drawTravelingHighlight(facets, progress, Color(0xFFF2FCFF), g.stroke(.022f).width)
    for (i in 0..2) {
        val drift = (progress + i * .33f) % 1f
        val x = if (i == 1) .88f else .11f + i * .09f
        val center = g.point(x + .04f * drift, .76f - .24f * drift)
        val arm = size.minDimension * (.014f + .008f * wave(drift))
        val glint = Color(0xFFCBF4FF).copy(alpha = .68f * wave(drift))
        drawLine(glint, center - Offset(arm, 0f), center + Offset(arm, 0f), g.stroke(.009f).width, StrokeCap.Round)
        drawLine(glint, center - Offset(0f, arm * 1.5f), center + Offset(0f, arm * 1.5f), g.stroke(.009f).width, StrokeCap.Round)
    }
}

private fun DrawScope.drawShort(arrival: Float, progress: Float, face: Boolean) {
    val g = ConditionGeometry(this, face)
    val accent = CombatConditionArt.SHORT.accent
    val dark = Color(0xFF2B2006)
    val core = Color(0xFFFFFBE0)
    val surge = sin(arrival * PI.toFloat()) * .09f
    val bolts = listOf(
        g.path(.23f, .28f - surge, .08f, .44f, .17f, .50f, .02f, .68f + surge, .09f, .51f, 0f, .45f, .13f, .31f),
        g.path(.81f, .27f - surge, .98f, .39f, .89f, .47f, 1f, .58f + surge, .81f, .51f, .87f, .41f, .76f, .35f)
    )
    val forks = listOf(g.path(.17f, .50f, .26f, .49f, .29f, .56f), g.path(.89f, .47f, .77f, .48f, .71f, .54f))
    for ((i, bolt) in bolts.withIndex()) {
        drawPath(bolt, accent.copy(alpha = .20f), style = g.stroke(.064f))
        drawPath(bolt, dark.copy(alpha = .90f), style = g.stroke(.039f))
        drawPath(bolt, accent.copy(alpha = .94f), style = g.stroke(.018f))
        drawPath(forks[i], dark.copy(alpha = .75f), style = g.stroke(.020f))
        drawPath(forks[i], accent.copy(alpha = .72f), style = g.stroke(.011f))
        val current = (progress + i * .47f) % 1f
        drawTravelingHighlight(bolt, current, core, g.stroke(.022f).width)
    }
}

private fun DrawScope.drawLostAction(
    effect: CombatConditionArt,
    arrival: Float,
    progress: Float,
    face: Boolean,
    displace: Boolean
) {
    val center = ConditionGeometry(this, face).point(if (displace) .26f else .28f, if (displace) .50f else .23f)
    val unit = (size.minDimension * .16f).coerceAtMost(23.dp.toPx())
    val jolt = sin(arrival * PI.toFloat()) * .16f
    fun point(x: Float, y: Float) = center + Offset((x + jolt) * unit, y * unit)
    val upper = Path().apply {
        fun vertex(x: Float, y: Float) = point(x, y).let { lineTo(it.x, it.y) }
        point(-.85f, .03f).let { moveTo(it.x, it.y) }
        vertex(-.29f, -.22f)
        vertex(-.09f, -.92f)
        vertex(.23f, -.33f)
        vertex(.85f, -.39f)
        vertex(.37f, .04f)
        vertex(-.18f, -.09f)
        close()
    }
    val shard = Path().apply {
        point(-.47f, .24f).let { moveTo(it.x, it.y) }
        point(.11f, .12f).let { lineTo(it.x, it.y) }
        point(.46f, .65f).let { lineTo(it.x, it.y) }
        point(-.16f, .42f).let { lineTo(it.x, it.y) }
        point(-.56f, .68f).let { lineTo(it.x, it.y) }
        close()
    }
    for (fragment in listOf(upper, shard)) {
        drawPath(fragment, Color(0xFF2C201A), style = Stroke(unit * .24f, join = StrokeJoin.Round))
        drawPath(fragment, effect.accent)
    }
    for (i in 0..2) {
        val angle = 2f * PI.toFloat() * (progress + i / 3f)
        val orbit = center + Offset(cos(angle) * unit * 1.50f, sin(angle) * unit * .82f)
        drawCircle(effect.accent.copy(alpha = .46f + .26f * wave(progress + i / 3f)), unit * .105f, orbit)
    }
}

private fun DrawScope.drawSkillLock(
    effect: CombatConditionArt,
    arrival: Float,
    progress: Float,
    face: Boolean,
    displace: Boolean
) {
    // Simplified, higher-legibility muted signal wave inside a crisp hexagon.
    val center = ConditionGeometry(this, face).point(
        if (face) .77f else .75f,
        if (displace) .54f else if (face) .38f else .35f
    )
    val unit = (size.minDimension * .155f).coerceAtMost(23.dp.toPx())
    val plate = Path().apply {
        moveTo(center.x - unit, center.y)
        lineTo(center.x - unit * .56f, center.y - unit * .74f)
        lineTo(center.x + unit * .56f, center.y - unit * .74f)
        lineTo(center.x + unit, center.y)
        lineTo(center.x + unit * .56f, center.y + unit * .74f)
        lineTo(center.x - unit * .56f, center.y + unit * .74f)
        close()
    }
    drawPath(plate, Color(0xF022122B))
    drawPath(plate, effect.accent.copy(alpha = .85f), style = Stroke((unit * .12f).coerceAtLeast(1.2f), join = StrokeJoin.Round))
    drawTravelingHighlight(plate, progress, Color(0xFFF7D4FC), (unit * .14f).coerceAtLeast(1.2f))

    // Clean single wave pulse behind a bold dark-halod slash so strokes never tangle at 20 dp.
    val pulse = .22f + wave(progress) * .12f
    val signal = Path().apply {
        moveTo(center.x - unit * .56f, center.y)
        lineTo(center.x - unit * .22f, center.y - unit * pulse)
        lineTo(center.x + unit * .18f, center.y + unit * pulse)
        lineTo(center.x + unit * .56f, center.y)
    }
    drawPath(
        signal,
        effect.accent.copy(alpha = .78f),
        style = Stroke((unit * .16f).coerceAtLeast(1.2f), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    val spread = arrival * .14f
    val slashStart = center + Offset(-unit * (.52f + spread), unit * .46f)
    val slashEnd = center + Offset(unit * (.52f + spread), -unit * .46f)
    drawLine(Color(0xFF22122B), slashStart, slashEnd, (unit * .34f).coerceAtLeast(2f), StrokeCap.Round)
    drawLine(Color(0xFFF7D4FC), slashStart, slashEnd, (unit * .18f).coerceAtLeast(1.3f), StrokeCap.Round)
}

private fun DrawScope.drawEmbers(arrival: Float, progress: Float, face: Boolean) {
    // Scaled up ~35% vs v3 with fuller layered tongues so Meltdown matches Freeze and Short visually.
    val geometry = ConditionGeometry(this, face)
    val accent = CombatConditionArt.MELTDOWN.accent
    val lift = arrival * .14f
    val tongues = listOf(
        Triple(.11f, .02f, .33f),
        Triple(.24f, .29f, .21f),
        Triple(.76f, .72f, .20f),
        Triple(.88f, .96f, .31f)
    )
    for ((i, tongue) in tongues.withIndex()) {
        val (root, tip, height) = tongue
        val flicker = wave(progress * 2f + i * .29f)
        val base = geometry.point(root, .90f)
        val peak = geometry.point(tip + .044f * (flicker - .5f), .90f - height - lift - .065f * flicker)
        val inside = geometry.point(root + (if (root < .5f) .095f else -.095f), .74f - lift * .3f)
        val outside = geometry.point(root + (if (root < .5f) -.085f else .085f), .80f)
        val flame = Path().apply {
            moveTo(base.x, base.y)
            cubicTo(outside.x, base.y, outside.x, outside.y, peak.x, peak.y)
            quadraticTo(peak.x, peak.y + size.height * .12f, inside.x, inside.y)
            quadraticTo(inside.x, base.y, base.x, base.y)
            close()
        }
        drawPath(flame, Color(0xFF3A1111).copy(alpha = .94f), style = geometry.stroke(.030f))
        drawPath(
            flame,
            Brush.verticalGradient(
                listOf(Color(0xFFFFDE9E), accent, Color(0xFFA82C20)),
                startY = peak.y,
                endY = base.y
            )
        )
        drawLine(
            Color(0xFFFFEAB8).copy(alpha = .90f),
            geometry.point(root, .865f),
            geometry.point(root + (if (root < .5f) .02f else -.02f), .865f - height * .46f - lift * .32f - flicker * .035f),
            strokeWidth = geometry.stroke(.018f).width,
            cap = StrokeCap.Round
        )
    }
    for ((i, x) in listOf(.04f, .19f, .33f, .68f, .82f, .95f).withIndex()) {
        val rise = (progress + i * .19f) % 1f
        val y = .82f - rise * (.34f + i * .015f) - lift
        val drift = .038f * sin(rise * PI.toFloat())
        val tail = geometry.point(x + drift, y)
        val head = geometry.point(x + drift + .008f, y - .028f - arrival * .04f)
        val opacity = wave(rise)
        drawLine(Color(0xFF451C1B).copy(alpha = opacity), tail, head, geometry.stroke(.032f).width, StrokeCap.Round)
        drawLine(Color(0xFFFFD180).copy(alpha = opacity), tail, head, geometry.stroke(.016f).width, StrokeCap.Round)
    }
}

private fun DrawScope.drawFractures(arrival: Float, progress: Float, face: Boolean) {
    val g = ConditionGeometry(this, face)
    val accent = CombatConditionArt.BRITTLE.accent
    val displacement = arrival * .042f
    // Subtle faceted frost-glass patch grounds the crack lines as a shattering surface.
    val shard = g.path(
        .03f, .57f, .19f, .51f, .37f, .58f, .42f, .81f, .19f, .85f, .05f, .76f,
        closed = true
    )
    drawPath(shard, Color(0xFF132030).copy(alpha = .58f))
    drawPath(
        shard,
        Brush.linearGradient(
            listOf(Color.White.copy(alpha = .24f), accent.copy(alpha = .12f), Color(0xFF7CA7C9).copy(alpha = .18f)),
            start = g.point(.05f, .52f),
            end = g.point(.40f, .84f)
        )
    )
    drawPath(shard, accent.copy(alpha = .42f), style = g.stroke(.010f))
    val fault = g.path(
        .05f - displacement, .58f, .16f, .63f, .13f, .69f,
        .25f, .71f, .28f, .78f, .40f + displacement, .83f
    )
    val branches = g.path(
        .16f, .63f, .24f, .59f, .26f, .53f,
        .24f, .59f, .34f, .61f, .36f, .66f,
        .25f, .71f, .20f, .78f, .11f, .80f
    )
    drawPath(fault, Color(0xFF182434), style = g.stroke(.057f))
    drawPath(branches, Color(0xFF182434), style = g.stroke(.037f))
    drawPath(fault, accent, style = g.stroke(.022f))
    drawPath(branches, accent.copy(alpha = .85f), style = g.stroke(.011f))
    drawTravelingHighlight(fault, progress, Color.White, g.stroke(.016f).width)
    drawPath(
        g.path(.06f, .55f, .19f, .61f, .17f, .67f, .28f, .69f, .31f, .76f),
        accent.copy(alpha = .55f + arrival * .25f),
        style = g.stroke(.010f)
    )
}

private fun DrawScope.drawOpenSeam(arrival: Float, activity: Float, face: Boolean, displace: Boolean) {
    // Crisp cracked shield silhouette split by a jagged fault so "defense breached / Exposed" reads instantly.
    val g = ConditionGeometry(this, face)
    val accent = CombatConditionArt.EXPOSED.accent
    val dark = Color(0xFF2B101C)
    val hotCore = Color(0xFFFFE2E2)
    val center = g.point(
        if (face) .75f else .69f,
        if (displace) .34f else if (face) .69f else .62f
    )
    val unit = (size.minDimension * .175f).coerceAtMost(26.dp.toPx())
    val gap = unit * (.12f + arrival * .18f + activity * .05f)
    val plateRadius = unit * 1.06f

    drawCircle(dark.copy(alpha = .94f), plateRadius, center)
    drawCircle(accent.copy(alpha = .55f + activity * .20f), plateRadius, center, style = Stroke((unit * .10f).coerceAtLeast(1f)))

    // Left half of cracked armor shield
    val leftHalf = Path().apply {
        moveTo(center.x - gap * .6f, center.y - unit * .62f)
        lineTo(center.x - unit * .64f, center.y - unit * .44f)
        lineTo(center.x - unit * .58f, center.y + unit * .12f)
        lineTo(center.x - gap * .9f, center.y + unit * .66f)
        lineTo(center.x - gap * .4f, center.y + unit * .20f)
        lineTo(center.x - gap * 1.35f, center.y - unit * .04f)
        lineTo(center.x - gap * .3f, center.y - unit * .30f)
        close()
    }
    // Right half of cracked armor shield
    val rightHalf = Path().apply {
        moveTo(center.x + gap * .6f, center.y - unit * .62f)
        lineTo(center.x + unit * .64f, center.y - unit * .44f)
        lineTo(center.x + unit * .58f, center.y + unit * .12f)
        lineTo(center.x + gap * .9f, center.y + unit * .66f)
        lineTo(center.x + gap * .4f, center.y + unit * .20f)
        lineTo(center.x + gap * 1.35f, center.y - unit * .04f)
        lineTo(center.x + gap * .3f, center.y - unit * .30f)
        close()
    }
    val shieldStroke = Stroke((unit * .13f).coerceAtLeast(1.2f), cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawPath(leftHalf, accent.copy(alpha = .34f))
    drawPath(rightHalf, accent.copy(alpha = .34f))
    drawPath(leftHalf, accent, style = shieldStroke)
    drawPath(rightHalf, accent, style = shieldStroke)

    // Jagged fracture line slicing through the broken shield
    val faultLine = Path().apply {
        moveTo(center.x + unit * .08f, center.y - unit * .68f)
        lineTo(center.x - unit * .10f, center.y - unit * .26f)
        lineTo(center.x + unit * .12f, center.y + unit * .02f)
        lineTo(center.x - unit * .08f, center.y + unit * .30f)
        lineTo(center.x + unit * .04f, center.y + unit * .68f)
    }
    drawPath(faultLine, hotCore.copy(alpha = .90f + activity * .10f), style = Stroke((unit * .12f).coerceAtLeast(1.2f), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawMarked(effect: CombatConditionArt, arrival: Float, face: Boolean, displace: Boolean) {
    val g = ConditionGeometry(this, face)
    val accent = effect.accent
    val dark = Color(0xFF2B111E)
    val portraitMarked = face && effect == CombatConditionArt.MARKED
    val center = g.point(
        when {
            portraitMarked && !displace -> .81f
            face -> .75f
            else -> .69f
        },
        when {
            displace -> .34f
            portraitMarked -> .75f
            face -> .68f
            else -> .60f
        }
    )
    val unit = if (portraitMarked) {
        (size.minDimension * .125f).coerceAtMost(18.dp.toPx())
    } else {
        (size.minDimension * .17f).coerceAtMost(25.dp.toPx())
    }
    val boxHalf = unit * .96f
    drawRoundRect(
        color = dark.copy(alpha = .92f),
        topLeft = Offset(center.x - boxHalf, center.y - boxHalf),
        size = Size(boxHalf * 2f, boxHalf * 2f),
        cornerRadius = CornerRadius(unit * .34f, unit * .34f)
    )
    val spread = unit * (.64f + arrival * .18f)
    val halfH = unit * .58f
    val hook = unit * .28f
    val leftBracket = Path().apply {
        moveTo(center.x - spread + hook, center.y - halfH)
        lineTo(center.x - spread, center.y - halfH)
        lineTo(center.x - spread, center.y + halfH)
        lineTo(center.x - spread + hook, center.y + halfH)
    }
    val rightBracket = Path().apply {
        moveTo(center.x + spread - hook, center.y - halfH)
        lineTo(center.x + spread, center.y - halfH)
        lineTo(center.x + spread, center.y + halfH)
        lineTo(center.x + spread - hook, center.y + halfH)
    }
    val strokeW = (unit * .16f).coerceAtLeast(1.3f)
    val bracketStroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawPath(leftBracket, accent, style = bracketStroke)
    drawPath(rightBracket, accent, style = bracketStroke)

    if (effect == CombatConditionArt.TETHERED) {
        // Distinct twin chain-link anchor bar across the brackets.
        val barStroke = (unit * .15f).coerceAtLeast(1.2f)
        drawLine(accent, center + Offset(-unit * .52f, 0f), center + Offset(unit * .52f, 0f), barStroke, StrokeCap.Round)
        drawCircle(dark, unit * .22f, center + Offset(-unit * .28f, 0f))
        drawCircle(accent, unit * .20f, center + Offset(-unit * .28f, 0f), style = Stroke(barStroke * .8f))
        drawCircle(dark, unit * .22f, center + Offset(unit * .28f, 0f))
        drawCircle(accent, unit * .20f, center + Offset(unit * .28f, 0f), style = Stroke(barStroke * .8f))
        drawCircle(Color(0xFFFFD8D8), unit * .11f, center)
    } else {
        // Distinct 4-tick sniper crosshair + bright center diamond for guaranteed-crit Marked.
        val tickStroke = (unit * .12f).coerceAtLeast(1.1f)
        drawLine(accent, center + Offset(0f, -unit * .62f), center + Offset(0f, -unit * .26f), tickStroke, StrokeCap.Round)
        drawLine(accent, center + Offset(0f, unit * .26f), center + Offset(0f, unit * .62f), tickStroke, StrokeCap.Round)
        drawLine(accent, center + Offset(-unit * .44f, 0f), center + Offset(-unit * .24f, 0f), tickStroke, StrokeCap.Round)
        drawLine(accent, center + Offset(unit * .24f, 0f), center + Offset(unit * .44f, 0f), tickStroke, StrokeCap.Round)
        val diamond = Path().apply {
            moveTo(center.x, center.y - unit * .26f)
            lineTo(center.x + unit * .26f, center.y)
            lineTo(center.x, center.y + unit * .26f)
            lineTo(center.x - unit * .26f, center.y)
            close()
        }
        drawPath(diamond, Color(0xFFFFE0E0))
    }
}

private fun DrawScope.drawReducedOutput(
    effect: CombatConditionArt,
    arrival: Float,
    progress: Float,
    face: Boolean,
    displace: Boolean
) {
    val g = ConditionGeometry(this, face)
    val accent = effect.accent
    val dark = Color(0xFF231E36)
    val light = Color(0xFFEAE6FF)
    val center = g.point(
        if (face) .24f else .27f,
        if (displace) .54f else if (face) .29f else .34f
    )
    val unit = (size.minDimension * .15f).coerceAtMost(22.dp.toPx())
    val badgeRadius = unit * .94f
    drawCircle(dark.copy(alpha = .94f), badgeRadius, center)
    drawCircle(accent.copy(alpha = .82f), badgeRadius, center, style = Stroke(width = (unit * .11f).coerceAtLeast(1.1f)))
    val stroke = Stroke(width = (unit * .16f).coerceAtLeast(1.2f), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val drift = arrival * unit * .16f
    when (effect) {
        CombatConditionArt.DISCORD -> {
            // Fractured downward output arrow.
            drawLine(accent, center + Offset(0f, -unit * .52f - drift), center + Offset(0f, -unit * .10f), stroke.width, StrokeCap.Round)
            drawLine(accent, center + Offset(0f, unit * .14f), center + Offset(0f, unit * .46f + drift), stroke.width, StrokeCap.Round)
            val tip = Path().apply {
                moveTo(center.x - unit * .34f, center.y + unit * .18f + drift)
                lineTo(center.x, center.y + unit * .52f + drift)
                lineTo(center.x + unit * .34f, center.y + unit * .18f + drift)
            }
            drawPath(tip, accent, style = stroke)
        }
        CombatConditionArt.BLIND -> {
            // Interrupted eye.
            val eye = Path().apply {
                moveTo(center.x - unit * .56f, center.y)
                quadraticTo(center.x, center.y - unit * .44f, center.x + unit * .56f, center.y)
                quadraticTo(center.x, center.y + unit * .44f, center.x - unit * .56f, center.y)
                close()
            }
            drawPath(eye, accent, style = Stroke(width = (unit * .13f).coerceAtLeast(1f), join = StrokeJoin.Round))
            drawCircle(accent, unit * .16f, center)
            drawLine(
                dark,
                center + Offset(-unit * .52f - drift, unit * .44f),
                center + Offset(unit * .52f + drift, -unit * .44f),
                strokeWidth = (unit * .28f).coerceAtLeast(1.5f),
                cap = StrokeCap.Round
            )
            drawLine(
                light,
                center + Offset(-unit * .48f - drift, unit * .40f),
                center + Offset(unit * .48f + drift, -unit * .40f),
                strokeWidth = (unit * .14f).coerceAtLeast(1f),
                cap = StrokeCap.Round
            )
        }
        else -> {
            // Redesigned Confused: broken opposing spiral/orbit arcs (reads as disorientation, not HTML <>).
            val spin = progress * 360f * 0.25f
            val outerR = unit * .54f
            val innerR = unit * .27f
            val outerTopLeft = center - Offset(outerR, outerR)
            val outerSize = Size(outerR * 2f, outerR * 2f)
            drawArc(accent, spin - 35f, 135f, false, outerTopLeft, outerSize, style = stroke)
            drawArc(light, spin + 145f, 135f, false, outerTopLeft, outerSize, style = stroke)
            val innerTopLeft = center - Offset(innerR, innerR)
            val innerSize = Size(innerR * 2f, innerR * 2f)
            drawArc(
                light.copy(alpha = .85f),
                -spin + 20f,
                210f,
                false,
                innerTopLeft,
                innerSize,
                style = Stroke(width = (unit * .13f).coerceAtLeast(1.1f), cap = StrokeCap.Round)
            )
            drawCircle(light, unit * .10f, center)
        }
    }
}

private fun DrawScope.drawOverdrive(arrival: Float, progress: Float, face: Boolean, displace: Boolean) {
    val g = ConditionGeometry(this, face)
    val accent = CombatConditionArt.OVERDRIVE.accent
    val dark = Color(0xFF35230A)
    val tip = Color(0xFFFFF1C2)
    val center = g.point(if (face) .78f else .76f, if (displace) .50f else if (face) .25f else .30f)
    val unit = (size.minDimension * .14f).coerceAtMost(21.dp.toPx())
    val flare = arrival * unit * .22f
    for ((index, yOff) in listOf(0f, .44f).withIndex()) {
        val y = center.y + yOff * unit - flare * (if (index == 0) 1.2f else .7f)
        val chevron = Path().apply {
            moveTo(center.x - unit * .52f, y + unit * .18f)
            lineTo(center.x, y - unit * .30f)
            lineTo(center.x + unit * .52f, y + unit * .18f)
        }
        drawPath(chevron, dark, style = Stroke(width = (unit * .34f).coerceAtLeast(1.8f), cap = StrokeCap.Round, join = StrokeJoin.Round))
        val charge = wave(progress + index * .31f)
        val stroke = Stroke(width = (unit * .18f).coerceAtLeast(1.2f), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawPath(chevron, accent.copy(alpha = .66f + .34f * charge), style = stroke)
        drawTravelingHighlight(chevron, (progress + index * .31f) % 1f, tip, stroke.width)
    }
}

private fun DrawScope.drawCorrosion(stacks: Int, arrival: Float, progress: Float, face: Boolean) {
    val g = ConditionGeometry(this, face)
    val accent = CombatConditionArt.EROSION.accent
    val dark = Color(0xFF1F2B11)
    val center = g.point(if (face) .22f else .24f, if (face) .73f else .69f)
    val unit = (size.minDimension * .15f).coerceAtMost(23.dp.toPx())
    val dropOffset = Offset(0f, -arrival * .16f * unit)
    val origin = center + dropOffset
    val drop = Path().apply {
        moveTo(origin.x, origin.y - unit * .95f)
        cubicTo(
            origin.x + unit * .62f, origin.y - unit * .25f,
            origin.x + unit * .76f, origin.y + unit * .48f,
            origin.x, origin.y + unit * .76f
        )
        cubicTo(
            origin.x - unit * .76f, origin.y + unit * .48f,
            origin.x - unit * .62f, origin.y - unit * .25f,
            origin.x, origin.y - unit * .95f
        )
        close()
    }
    drawPath(drop, dark, style = Stroke(width = (unit * .26f).coerceAtLeast(1.5f), join = StrokeJoin.Round))
    drawPath(
        drop,
        Brush.verticalGradient(
            listOf(Color(0xFFECFFAC), accent, Color(0xFF6B8528)),
            startY = origin.y - unit * .95f,
            endY = origin.y + unit * .76f
        )
    )
    // Pitted bite inside the droplet keeps acid distinct from bleeding in grayscale.
    val pitCenter = origin + Offset(unit * .16f, unit * .22f)
    drawCircle(dark, unit * (.17f + .04f * wave(progress)), pitCenter)
    drawCircle(dark.copy(alpha = .78f), unit * .12f, origin + Offset(-unit * .20f, unit * .05f))
    for (i in 0..2) {
        val rise = (progress + i * .37f) % 1f
        val bubble = center + Offset(unit * (-.50f + i * .48f + .25f * rise), -unit * (.73f + rise * 1.48f))
        val opacity = wave(rise)
        val radius = unit * (.12f + .10f * rise)
        drawCircle(dark.copy(alpha = opacity * .83f), radius, bubble)
        drawCircle(accent.copy(alpha = opacity), radius, bubble, style = g.stroke(.010f))
    }

    val etchShift = arrival * .12f * unit
    val notches = buildList {
        add(Offset(.88f, .10f) to Offset(1.18f, .34f))
        add(Offset(.76f, .52f) to Offset(1.06f, .72f))
        if (stacks > 1) {
            add(Offset(-.95f, .44f) to Offset(-.66f, .64f))
        }
    }
    for ((start, end) in notches) {
        val p1 = center + Offset(start.x * unit + etchShift * (if (start.x >= 0f) 1f else -1f), start.y * unit)
        val p2 = center + Offset(end.x * unit + etchShift * (if (end.x >= 0f) 1f else -1f), end.y * unit)
        drawLine(dark, p1, p2, strokeWidth = (unit * .24f).coerceAtLeast(1.5f), cap = StrokeCap.Round)
        drawLine(accent, p1, p2, strokeWidth = (unit * .12f).coerceAtLeast(1f), cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawBleed(arrival: Float, progress: Float, face: Boolean, displace: Boolean) {
    val g = ConditionGeometry(this, face)
    val accent = CombatConditionArt.BLEED.accent
    val dark = Color(0xFF36101B)
    val center = g.point(if (face) .79f else .76f, if (displace) .34f else if (face) .70f else .67f)
    val unit = (size.minDimension * .145f).coerceAtMost(22.dp.toPx())
    val sink = arrival * .18f * unit
    val origin = center + Offset(0f, sink)

    for (i in 0..1) {
        val fall = (progress + i * .5f) % 1f
        val length = .12f + .26f * fall
        val y = -1.90f + 1.16f * fall - arrival * .18f
        val x = if (i == 0) -.15f else .22f
        val top = center + Offset(x * unit, y * unit)
        val bottom = top + Offset(0f, length * unit)
        val opacity = wave(fall)
        drawLine(dark.copy(alpha = opacity), top, bottom, (unit * .28f).coerceAtLeast(1.5f), StrokeCap.Round)
        drawLine(accent.copy(alpha = opacity), top, bottom, (unit * .14f).coerceAtLeast(1f), StrokeCap.Round)
    }

    val drop = Path().apply {
        moveTo(origin.x, origin.y - unit * .52f)
        cubicTo(
            origin.x + unit * .58f, origin.y + unit * .04f,
            origin.x + unit * .68f, origin.y + unit * .68f,
            origin.x, origin.y + unit * .88f
        )
        cubicTo(
            origin.x - unit * .68f, origin.y + unit * .68f,
            origin.x - unit * .58f, origin.y + unit * .04f,
            origin.x, origin.y - unit * .52f
        )
        close()
    }
    drawPath(drop, dark, style = Stroke(width = (unit * .26f).coerceAtLeast(1.5f), join = StrokeJoin.Round))
    drawPath(
        drop,
        Brush.verticalGradient(
            listOf(Color(0xFFFFB2C4), accent, Color(0xFF9C2947)),
            startY = origin.y - unit * .52f,
            endY = origin.y + unit * .88f
        )
    )
    drawLine(
        Color(0xFFFFDCE4).copy(alpha = .85f),
        origin + Offset(-unit * .22f, unit * .18f),
        origin + Offset(-unit * .16f, unit * .46f),
        strokeWidth = (unit * .11f).coerceAtLeast(1f),
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawRegen(
    effect: CombatConditionArt,
    arrival: Float,
    progress: Float,
    face: Boolean,
    displace: Boolean
) {
    val g = ConditionGeometry(this, face)
    val accent = effect.accent
    val center = g.point(
        if (face) .78f else .76f,
        if (displace) .52f else if (face) .25f else .31f
    )
    val unit = size.minDimension
    val radius = (unit * .102f).coerceAtMost(16.dp.toPx())
    if (arrival > 0f) {
        val travel = 1f - arrival
        val echo = center - Offset(0f, unit * (.09f + travel * .12f))
        val glowRadius = (radius * (1f + travel)).coerceAtLeast(1f)
        drawCircle(
            Brush.radialGradient(listOf(accent.copy(alpha = arrival * .45f), Color.Transparent), center, glowRadius),
            glowRadius, center
        )
        drawRegenCross(echo, radius * (.55f + travel * .25f), accent.copy(alpha = arrival * .84f))
    }
    drawCircle(Color(0xF0142D24), radius, center)
    val ringColor = accent.copy(alpha = .65f + arrival * .35f)
    if (effect == CombatConditionArt.AFTERCARE) {
        val arcTopLeft = center - Offset(radius, radius)
        val arcSize = Size(radius * 2f, radius * 2f)
        drawArc(ringColor, -65f, 130f, false, arcTopLeft, arcSize, style = g.stroke(.014f))
        drawArc(ringColor, 115f, 130f, false, arcTopLeft, arcSize, style = g.stroke(.014f))
    } else {
        drawCircle(ringColor, radius, center, style = g.stroke(.012f))
    }
    val orbitRadius = radius * 1.26f
    val orbitBounds = Size(orbitRadius * 2f, orbitRadius * 2f)
    val orbitOrigin = center - Offset(orbitRadius, orbitRadius)
    drawArc(accent.copy(alpha = .68f), 360f * progress, 65f, false, orbitOrigin, orbitBounds, style = g.stroke(.012f))
    if (effect == CombatConditionArt.AFTERCARE) {
        drawArc(accent.copy(alpha = .48f), 360f * progress + 180f, 65f, false, orbitOrigin, orbitBounds, style = g.stroke(.012f))
    }
    drawRegenCross(center, radius * .55f, accent)
}

private fun DrawScope.drawRegenCross(center: Offset, arm: Float, color: Color) {
    val horizontal = Offset(arm, 0f)
    val vertical = Offset(0f, arm)
    val width = (arm * .63f).coerceAtLeast(1f)
    drawLine(color, center - horizontal, center + horizontal, width, StrokeCap.Round)
    drawLine(color, center - vertical, center + vertical, width, StrokeCap.Round)
}

private fun DrawScope.drawStance(effect: CombatConditionArt, arrival: Float, progress: Float, face: Boolean) {
    val g = ConditionGeometry(this, face)
    val settle = .09f * arrival
    val marks = if (effect == CombatConditionArt.GUARD) {
        val left = g.point(.10f, .61f - settle)
        val right = g.point(.90f, .61f - settle)
        val base = g.point(.5f, .89f - settle)
        listOf(Path().apply {
            moveTo(left.x, left.y)
            quadraticTo(left.x, base.y, base.x, base.y)
            quadraticTo(right.x, base.y, right.x, right.y)
        })
    } else {
        listOf(
            g.path(.17f, .60f - settle, .17f, .77f - settle, .34f, .88f - settle, .43f, .88f - settle),
            g.path(.83f, .60f - settle, .83f, .77f - settle, .66f, .88f - settle, .57f, .88f - settle)
        )
    }
    for ((i, mark) in marks.withIndex()) {
        drawPath(mark, Color(0xFF102B38), style = g.stroke(.057f))
        drawPath(mark, effect.accent.copy(alpha = .79f), style = g.stroke(.023f))
        drawTravelingHighlight(mark, (progress + i * .28f) % 1f, Color(0xFFD7FFF5), g.stroke(.025f).width)
    }
}

private fun DrawScope.drawBarrier(effect: CombatConditionArt, arrival: Float, progress: Float, face: Boolean) {
    val g = ConditionGeometry(this, face)
    val shellAccent = effect.accent
    val shellDark = if (effect == CombatConditionArt.MIRROR_GUARD) Color(0xFF3A1812) else Color(0xFF102B38)
    val inset = arrival * .11f
    val crest = g.point(.5f, .14f + inset)
    val left = g.point(.015f + inset, .37f)
    val right = g.point(.985f - inset, .37f)
    val point = g.point(.5f, .91f - inset)
    val barrier = Path().apply {
        moveTo(crest.x, crest.y)
        quadraticTo(right.x * .83f, crest.y, right.x, right.y)
        quadraticTo(right.x, point.y * .82f, point.x, point.y)
        quadraticTo(left.x, point.y * .82f, left.x, left.y)
        quadraticTo(size.width * .20f, crest.y, crest.x, crest.y)
        close()
    }
    drawPath(
        barrier,
        Brush.verticalGradient(
            0f to shellAccent.copy(alpha = .22f),
            .54f to shellAccent.copy(alpha = .045f),
            1f to shellAccent.copy(alpha = .26f),
            startY = crest.y,
            endY = point.y
        )
    )
    drawPath(barrier, shellAccent.copy(alpha = .15f), style = g.stroke(.068f))
    drawPath(barrier, shellDark, style = g.stroke(.037f))
    drawPath(barrier, shellAccent.copy(alpha = .84f), style = g.stroke(.015f))
    val reflection = if (effect == CombatConditionArt.MIRROR_GUARD) 1f - progress else progress
    drawTravelingHighlight(barrier, reflection, Color.White.copy(alpha = .92f), g.stroke(.020f).width)
    when (effect) {
        CombatConditionArt.INVULNERABLE -> scale(.82f, .82f, pivot = g.point(.5f, .52f)) {
            drawPath(barrier, shellDark.copy(alpha = .65f), style = g.stroke(.029f))
            drawPath(barrier, Color.White.copy(alpha = .72f), style = g.stroke(.012f))
            drawTravelingHighlight(barrier, (progress + .47f) % 1f, Color.White, g.stroke(.018f).width)
        }
        CombatConditionArt.MIRROR_GUARD -> {
            val returnArrow = g.path(
                .49f, .75f, .72f, .62f, .74f, .43f, .55f, .34f, .33f, .40f,
                .41f, .29f, .33f, .40f, .45f, .47f
            )
            drawPath(returnArrow, Color(0xFF3A1812), style = g.stroke(.070f))
            drawPath(returnArrow, Color(0xFFFF9B63), style = g.stroke(.034f))
            drawPath(returnArrow, Color(0xFFFFE1B3), style = g.stroke(.012f))
        }
        else -> drawPath(
            g.path(.07f + inset, .55f, .15f + inset, .69f, .29f, .79f),
            Color(0xFFC9FFF0),
            style = g.stroke(.011f)
        )
    }
}

@Composable
fun FrequencyWaveformGlyph(statusId: String, color: Color, modifier: Modifier = Modifier) {
    val isAmber = statusId.equals("ring_frequency_shock", ignoreCase = true)
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val midY = h * .5f
        val amp = h * .34f
        val path = Path().apply {
            if (isAmber) {
                moveTo(w * .05f, midY)
                lineTo(w * .24f, midY - amp)
                lineTo(w * .43f, midY + amp)
                lineTo(w * .62f, midY - amp)
                lineTo(w * .81f, midY + amp)
                lineTo(w * .95f, midY)
            } else {
                moveTo(w * .05f, midY)
                cubicTo(w * .22f, midY - amp * 1.45f, w * .38f, midY - amp * 1.45f, w * .50f, midY)
                cubicTo(w * .62f, midY + amp * 1.45f, w * .78f, midY + amp * 1.45f, w * .95f, midY)
            }
        }
        drawPath(
            path,
            color,
            style = Stroke(width = (size.minDimension * .18f).coerceAtLeast(1.5f), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun EnemyOpeningCue(enemy: CombatantState?, followUpId: String?, modifier: Modifier) {
    if (enemy == null) return
    val active = enemy.hasVisibleOpening()
    val id = enemy.combatant.id
    val displace = enemy.statusEffects.any {
        CombatConditionArt.forStatus(it.id)?.anchorSlot() == ConditionAnchorSlot.BOTTOM_RIGHT
    }
    if (active) {
        CrewOpeningCue(modifier, tag = "opening-target-$id", description = "Opening for an ally", displace = displace)
    }
    val motionDisabled = LocalConditionMotionDisabled.current || LocalConditionFlashesDisabled.current
    if (followUpId != null && !motionDisabled) {
        val progress = remember(followUpId) { Animatable(0f) }
        LaunchedEffect(followUpId) {
            progress.animateTo(1f, tween(320, easing = LinearOutSlowInEasing))
        }
        if (progress.value < 1f) {
            CrewOpeningCue(
                modifier,
                tag = "opening-follow-up-$id",
                followUpProgress = progress.value,
                displace = displace
            )
        }
    }
}

@Composable
fun CrewOpeningCue(
    modifier: Modifier,
    tag: String,
    description: String? = null,
    portrait: Boolean = false,
    followUpProgress: Float? = null,
    displace: Boolean = false
) {
    val textureLoader = LocalConditionTextureLoader.current
    val openingPainter = textureLoader?.invoke("images/combat/status/status_opening.png")
    val hasHybrid = openingPainter != null &&
        openingPainter.intrinsicSize.width > 0f && openingPainter.intrinsicSize.height > 0f
    val motionDisabled = LocalConditionMotionDisabled.current
    val pulse = if (!motionDisabled && followUpProgress == null) {
        rememberInfiniteTransition(label = "opening_pulse").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing)),
            label = "opening_wave"
        ).value
    } else 0.25f
    val cueModifier = modifier.testTag(tag)
    Canvas(if (description == null) cueModifier else cueModifier.semantics {
        contentDescription = description
    }) {
        val progress = followUpProgress ?: 0f
        val opacity = (1f - progress).coerceIn(0f, 1f)
        if (opacity <= 0.01f) return@Canvas
        val unit = size.minDimension * if (portrait) .107f else .118f
        val nudge = if (followUpProgress == null && !motionDisabled) wave(pulse) * unit * 0.14f else 0f
        val center = Offset(
            size.width * (if (portrait) .21f else if (displace) .26f else .72f) + unit * progress + nudge,
            size.height * (if (portrait) (if (displace) .54f else .24f) else .69f)
        )
        val glowR = unit * 1.65f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(CrewOpeningRose.copy(alpha = .44f * opacity), Color.Transparent),
                center = center,
                radius = glowR
            ),
            radius = glowR,
            center = center
        )
        if (hasHybrid && openingPainter != null) {
            val aspect = (openingPainter.intrinsicSize.height / openingPainter.intrinsicSize.width).coerceIn(0.45f, 1.8f)
            val scaleFactor = (1f + 0.06f * wave(pulse)) * (1f + 0.22f * progress)
            val drawW = size.minDimension * (if (portrait) 0.34f else 0.36f) * scaleFactor
            val drawH = drawW * aspect
            translate(left = center.x - drawW / 2f, top = center.y - drawH / 2f) {
                with(openingPainter) {
                    draw(size = Size(drawW, drawH), alpha = 0.96f * opacity)
                }
            }
            return@Canvas
        }
        for (offset in listOf(-.30f, .18f)) {
            val x = center.x + unit * offset
            val y = center.y - unit * offset * .30f
            val chevron = Path().apply {
                moveTo(x - unit * .16f, y - unit * .46f)
                lineTo(x + unit * .30f, y)
                lineTo(x - unit * .16f, y + unit * .46f)
            }
            drawPath(
                chevron,
                Color(0xFF2B101C).copy(alpha = .92f * opacity),
                style = Stroke(
                    width = (unit * .36f).coerceAtLeast(2f),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
            drawPath(
                chevron,
                CrewOpeningRose.copy(alpha = opacity),
                style = Stroke(
                    width = (unit * .20f).coerceAtLeast(1.2f),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
            drawPath(
                chevron,
                Color(0xFFFFE6EC).copy(alpha = .75f * opacity),
                style = Stroke(
                    width = (unit * .08f).coerceAtLeast(1f),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConditionPreviewControls(
    active: CombatConditionArt,
    onChoose: (CombatConditionArt) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    isVisible: Boolean = true,
    autoCycle: Boolean = false,
    onReplayEnter: () -> Unit = { onChoose(active) },
    onPlayExit: () -> Unit = {},
    onPlayTick: () -> Unit = {},
    onToggleAutoCycle: () -> Unit = {}
) {
    LaunchedEffect(active, autoCycle) {
        if (!autoCycle) return@LaunchedEffect
        while (true) {
            onReplayEnter()
            delay(1050L)
            if (active.supportsTickPulse()) {
                onPlayTick()
                delay(720L)
            }
            onPlayExit()
            delay(650L)
        }
    }
    val entries = CombatConditionArt.entries
    val currentIndex = entries.indexOf(active).coerceAtLeast(0)

    Surface(
        modifier = modifier,
        color = Color(0xF510151E),
        contentColor = Color.White,
        border = BorderStroke(1.dp, Color(0xFF586477)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${active.label} · ${active.motionArchetypeLabel()}",
                    color = active.accent,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${currentIndex + 1}/${entries.size}",
                    color = Color(0xFF94A3B8),
                    fontSize = 11.sp
                )
                TextButton(
                    onClick = onClose,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) { Text("Done", fontSize = 12.sp) }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val compactPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                OutlinedButton(
                    onClick = {
                        val prev = entries[(currentIndex - 1 + entries.size) % entries.size]
                        onChoose(prev)
                    },
                    contentPadding = compactPadding,
                    modifier = Modifier.height(30.dp)
                ) { Text("◀", fontSize = 12.sp) }
                OutlinedButton(
                    onClick = {
                        val next = entries[(currentIndex + 1) % entries.size]
                        onChoose(next)
                    },
                    contentPadding = compactPadding,
                    modifier = Modifier.height(30.dp)
                ) { Text("▶", fontSize = 12.sp) }
                FilledTonalButton(
                    onClick = onReplayEnter,
                    contentPadding = compactPadding,
                    modifier = Modifier.height(30.dp)
                ) { Text("Enter", fontSize = 12.sp) }
                if (active.supportsTickPulse()) {
                    FilledTonalButton(
                        onClick = onPlayTick,
                        contentPadding = compactPadding,
                        modifier = Modifier.height(30.dp)
                    ) { Text("Tick", fontSize = 12.sp) }
                }
                FilledTonalButton(
                    onClick = onPlayExit,
                    enabled = isVisible,
                    contentPadding = compactPadding,
                    modifier = Modifier.height(30.dp)
                ) { Text("Exit", fontSize = 12.sp) }
                FilledTonalButton(
                    onClick = onToggleAutoCycle,
                    contentPadding = compactPadding,
                    colors = if (autoCycle) {
                        ButtonDefaults.filledTonalButtonColors(
                            containerColor = active.accent.copy(alpha = 0.28f),
                            contentColor = Color.White
                        )
                    } else ButtonDefaults.filledTonalButtonColors(),
                    modifier = Modifier.height(30.dp)
                ) { Text(if (autoCycle) "Loop ●" else "Loop", fontSize = 12.sp) }
            }
            Spacer(Modifier.height(4.dp))
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 150.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                entries.forEach { effect ->
                    FilterChip(
                        selected = active == effect,
                        onClick = { onChoose(effect) },
                        label = { Text(effect.label, color = effect.accent, maxLines = 1, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = effect.accent.copy(alpha = .15f)
                        )
                    )
                }
            }
        }
    }
}
