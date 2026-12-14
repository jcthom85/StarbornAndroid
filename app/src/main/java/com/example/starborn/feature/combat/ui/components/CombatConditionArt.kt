package com.example.starborn.feature.combat.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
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
import androidx.compose.ui.graphics.drawscope.scale
import com.example.starborn.domain.combat.CombatLogEntry
import com.example.starborn.domain.combat.CombatantState
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

internal enum class CombatConditionArt(
    val label: String,
    val accent: Color,
    val duration: Int,
    val beneficial: Boolean = false
) {
    FREEZE("Freeze", Color(0xFFAEEAFF), 360),
    SHORT("Short", Color(0xFFBBA2FF), 300),
    STUN("Stun", Color(0xFFFFE08A), 290),
    SILENCE("Silence", Color(0xFFDB91E8), 320),
    MELTDOWN("Meltdown", Color(0xFFFF873F), 460),
    EROSION("Erosion", Color(0xFFC4DD69), 440),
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
    OVERDRIVE("Overdrive", Color(0xFFFFCE78), 380, beneficial = true),
    REGEN("Regen", Color(0xFF9CE8A6), 620, beneficial = true),
    AFTERCARE("Aftercare", Color(0xFF9CE8A6), 620, beneficial = true);

    companion object {
        fun forStatus(id: String) = when (id.lowercase(Locale.ROOT)) {
            "freeze", "frozen", "ice" -> FREEZE
            "short", "shock", "shocked" -> SHORT
            "stun", "stagger", "staggered" -> STUN
            "silence", "silenced", "jammed" -> SILENCE
            "meltdown", "burn", "burning" -> MELTDOWN
            "erosion", "acid", "corrode", "corrosion" -> EROSION
            "bleed", "bleeding" -> BLEED
            "shield", "sector9_carapace", "sector9_root_shelter", "spire_shelter",
            "foundry_titan_barrier", "ring_command_ward", "source_echo_shelter" -> SHIELD
            "guard", "defend" -> GUARD
            "braced" -> BRACED
            "invulnerable", "riot_shield" -> INVULNERABLE
            "ring_guard" -> MIRROR_GUARD
            "exposed", "radiators_exposed", "sector9_exposed", "spire_exposed",
            "ring_link_exposed", "source_exposed", "foundry_opening" -> EXPOSED
            "marked", "target_lock", "ring_detention_mark",
            "source_review_mark", "foundry_magnetic_mark" -> MARKED
            "ring_gravity_tether" -> TETHERED
            "brittle" -> BRITTLE
            "weak", "discord", "ring_capture_drag" -> DISCORD
            "blind", "dazzled" -> BLIND
            "confuse", "confused" -> CONFUSED
            "overdrive", "ring_alignment" -> OVERDRIVE
            "regen" -> REGEN
            "crew_aftercare", "aftercare" -> AFTERCARE
            else -> null
        }
    }
}

internal data class ConditionArtPreview(val effect: CombatConditionArt, val replay: Int, val targets: Set<String>)
internal val LocalConditionArtPreview = compositionLocalOf<ConditionArtPreview?> { null }
internal val LocalConditionMotionDisabled = compositionLocalOf { false }

@Composable
internal fun visibleConditionArt(actor: CombatantState?): List<CombatConditionArt> {
    if (actor == null || !actor.isAlive) return emptyList()
    val preview = LocalConditionArtPreview.current?.takeIf { actor.combatant.id in it.targets }
    if (preview != null) return listOf(preview.effect)
    val active = actor.statusEffects.mapNotNull { CombatConditionArt.forStatus(it.id) }.toSet()
    val primary = CombatConditionArt.entries.firstOrNull { it in active && !it.beneficial }
    val secondary = CombatConditionArt.entries.firstOrNull { it in active && it.beneficial }
        ?: listOf(CombatConditionArt.EXPOSED, CombatConditionArt.MARKED, CombatConditionArt.TETHERED)
            .firstOrNull { it in active && it != primary }
    val recovery = listOf(CombatConditionArt.REGEN, CombatConditionArt.AFTERCARE)
        .firstOrNull { it in active && it != secondary }
    return listOfNotNull(secondary, primary ?: recovery)
}

@Composable
internal fun CombatConditionOverlay(
    actor: CombatantState?,
    log: List<CombatLogEntry>,
    modifier: Modifier = Modifier,
    face: Boolean = false
) {
    if (actor == null || !actor.isAlive) return
    val targetId = actor.combatant.id
    val preview = LocalConditionArtPreview.current?.takeIf { targetId in it.targets }
    val effects = visibleConditionArt(actor)
    for (effect in effects) {
        androidx.compose.runtime.key(targetId, effect) {
            // Only this condition's own tick replays the application animation.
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
            val stacks = actor.statusEffects.firstOrNull { CombatConditionArt.forStatus(it.id) == effect }?.stacks ?: 1
            ConditionMark(
                effect, face, preview?.replay, tick, stacks, (targetId.hashCode() and 0xFF) / 256f,
                modifier.testTag("condition-art-$targetId-${effect.name.lowercase(Locale.ROOT)}")
            )
        }
    }
}

@Composable
private fun ConditionMark(
    effect: CombatConditionArt,
    face: Boolean,
    replay: Int?,
    tick: Int,
    stacks: Int,
    phaseOffset: Float,
    modifier: Modifier
) {
    val motionDisabled = LocalConditionMotionDisabled.current
    val suppressBursts = motionDisabled || LocalCombatFlashesDisabled.current
    val application = remember { Animatable(1f) }
    val initialTick = remember { tick }
    val healTickOnly = effect == CombatConditionArt.REGEN || effect == CombatConditionArt.AFTERCARE
    LaunchedEffect(effect, replay, tick, suppressBursts) {
        if (suppressBursts || (healTickOnly && replay == null && tick == initialTick)) {
            application.snapTo(1f)
        } else {
            application.snapTo(0f)
            application.animateTo(1f, tween(effect.duration, easing = FastOutSlowInEasing))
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
        val arrival = if (suppressBursts) 0f else 1f - application.value
        val progress = cycle?.let { (it.value + phaseOffset) % 1f } ?: .18f
        val activity = if (cycle == null) 0f else wave(progress)
        when (effect) {
            CombatConditionArt.FREEZE -> drawFrost(arrival, progress, face)
            CombatConditionArt.SHORT -> drawShort(arrival, progress, face)
            CombatConditionArt.STUN -> drawLostAction(effect, arrival, progress, face)
            CombatConditionArt.SILENCE -> drawSkillLock(effect, arrival, progress, face)
            CombatConditionArt.MELTDOWN -> drawEmbers(arrival, progress, face)
            CombatConditionArt.EROSION -> drawCorrosion(stacks, arrival, progress, face)
            CombatConditionArt.BLEED -> drawBleed(arrival, progress, face)
            CombatConditionArt.SHIELD, CombatConditionArt.INVULNERABLE, CombatConditionArt.MIRROR_GUARD ->
                drawBarrier(effect, arrival, progress, face)
            CombatConditionArt.GUARD, CombatConditionArt.BRACED -> drawStance(effect, arrival, progress, face)
            CombatConditionArt.BRITTLE -> drawFractures(arrival, progress, face)
            CombatConditionArt.EXPOSED -> drawOpenSeam(arrival, activity, face)
            CombatConditionArt.MARKED, CombatConditionArt.TETHERED -> drawMarked(effect, arrival + .34f * activity, face)
            CombatConditionArt.DISCORD, CombatConditionArt.BLIND, CombatConditionArt.CONFUSED ->
                drawReducedOutput(effect, arrival + .60f * activity, face)
            CombatConditionArt.OVERDRIVE -> drawOverdrive(arrival, progress, face)
            CombatConditionArt.REGEN, CombatConditionArt.AFTERCARE -> drawRegen(effect, arrival, progress, face)
        }
    }
}

private fun wave(progress: Float): Float = .5f - .5f * cos(progress * (2f * Math.PI.toFloat()))

private fun DrawScope.drawTravelingHighlight(path: Path, progress: Float, color: Color, width: Float) {
    val measure = PathMeasure().apply { setPath(path, forceClosed = false) }
    // Start and end the streak outside the measured path so the loop has no jump.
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
        width = (scope.size.minDimension * width).coerceAtLeast(1f), cap = StrokeCap.Round, join = StrokeJoin.Round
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
    val surge = sin(arrival * Math.PI.toFloat()) * .09f
    val bolts = listOf(
        g.path(.23f, .28f - surge, .08f, .44f, .17f, .50f, .02f, .68f + surge, .09f, .51f, 0f, .45f, .13f, .31f),
        g.path(.81f, .27f - surge, .98f, .39f, .89f, .47f, 1f, .58f + surge, .81f, .51f, .87f, .41f, .76f, .35f)
    )
    val forks = listOf(g.path(.17f, .50f, .26f, .49f, .29f, .56f), g.path(.89f, .47f, .77f, .48f, .71f, .54f))
    for ((i, bolt) in bolts.withIndex()) {
        drawPath(bolt, accent.copy(alpha = .17f), style = g.stroke(.064f))
        drawPath(bolt, Color(0xFF201136).copy(alpha = .84f), style = g.stroke(.037f))
        drawPath(bolt, accent.copy(alpha = .88f), style = g.stroke(.017f))
        drawPath(forks[i], accent.copy(alpha = .55f), style = g.stroke(.011f))
        val current = (progress + i * .47f) % 1f
        drawTravelingHighlight(bolt, current, Color(0xFFEEE5FF), g.stroke(.022f).width)
    }
}

private fun DrawScope.drawLostAction(effect: CombatConditionArt, arrival: Float, progress: Float, face: Boolean) {
    val center = ConditionGeometry(this, face).point(.28f, .23f)
    val unit = (size.minDimension * .16f).coerceAtMost(23.dp.toPx())
    val jolt = sin(arrival * Math.PI.toFloat()) * .16f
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
        drawPath(fragment, Color(0xFF2C201A), style = Stroke(unit * .22f, join = StrokeJoin.Round))
        drawPath(fragment, effect.accent)
    }
    for (i in 0..2) {
        val angle = 2f * Math.PI.toFloat() * (progress + i / 3f)
        val orbit = center + Offset(cos(angle) * unit * 1.50f, sin(angle) * unit * .82f)
        drawCircle(effect.accent.copy(alpha = .46f + .26f * wave(progress + i / 3f)), unit * .105f, orbit)
    }
}

private fun DrawScope.drawSkillLock(effect: CombatConditionArt, arrival: Float, progress: Float, face: Boolean) {
    val center = ConditionGeometry(this, face).point(.77f, .43f)
    val unit = (size.minDimension * .14f).coerceAtMost(20.dp.toPx())
    val spread = arrival * .22f
    val plate = Path().apply {
        moveTo(center.x - unit, center.y)
        lineTo(center.x - unit * .57f, center.y - unit * .66f)
        lineTo(center.x + unit * .57f, center.y - unit * .66f)
        lineTo(center.x + unit, center.y)
        lineTo(center.x + unit * .57f, center.y + unit * .66f)
        lineTo(center.x - unit * .57f, center.y + unit * .66f)
        close()
    }
    drawPath(plate, Color(0xFF25152E))
    drawPath(plate, effect.accent.copy(alpha = .78f), style = Stroke(unit * .09f))
    drawTravelingHighlight(plate, progress, Color(0xFFF4CBF9), (unit * .12f).coerceAtLeast(1f))
    fun stroke(x1: Float, y1: Float, x2: Float, y2: Float) {
        drawLine(effect.accent, center + Offset(x1 * unit, y1 * unit),
            center + Offset(x2 * unit, y2 * unit), unit * .14f, StrokeCap.Round)
    }
    val left = .12f + wave(progress) * .10f
    val middle = .19f + wave(progress + .24f) * .14f
    val right = .12f + wave(progress + .48f) * .10f
    stroke(-.49f - spread, -left, -.49f - spread, left)
    stroke(0f, -middle, 0f, middle)
    stroke(.49f + spread, -right, .49f + spread, right)
    stroke(-.51f, .43f, .51f, -.43f)
}

private fun DrawScope.drawEmbers(arrival: Float, progress: Float, face: Boolean) {
    val geometry = ConditionGeometry(this, face)
    val accent = CombatConditionArt.MELTDOWN.accent
    val lift = arrival * .13f
    val tongues = listOf(Triple(.12f, .05f, .23f), Triple(.23f, .26f, .135f), Triple(.85f, .92f, .17f))
    for ((i, tongue) in tongues.withIndex()) {
        val (root, tip, height) = tongue
        val flicker = wave(progress * 2f + i * .36f)
        val base = geometry.point(root, .87f)
        val peak = geometry.point(tip + .038f * (flicker - .5f), .87f - height - lift - .060f * flicker)
        val inside = geometry.point(root + .075f, .75f - lift * .3f)
        val outside = geometry.point(root - .07f, .81f)
        val flame = Path().apply {
            moveTo(base.x, base.y)
            cubicTo(outside.x, base.y, outside.x, outside.y, peak.x, peak.y)
            quadraticTo(peak.x - size.width * .005f, peak.y + size.height * .10f, inside.x, inside.y)
            quadraticTo(inside.x + size.width * .015f, base.y, base.x, base.y)
            close()
        }
        drawPath(flame, Color(0xFF3D1415).copy(alpha = .92f), style = geometry.stroke(.024f))
        drawPath(flame, Brush.verticalGradient(
            listOf(Color(0xFFFFCB8B).copy(alpha = .75f), accent, Color(0xFF9A3026)),
            startY = peak.y, endY = base.y
        ))
        drawLine(
            Color(0xFFFFDA9B).copy(alpha = .86f),
            geometry.point(root, .843f), geometry.point(root + .025f, .794f - lift * .36f - flicker * .036f),
            strokeWidth = geometry.stroke(.013f).width, cap = StrokeCap.Round
        )
    }
    for ((i, x) in listOf(.034f, .18f, .96f, .81f, .91f).withIndex()) {
        val rise = (progress + i * .23f) % 1f
        val y = .80f - rise * (.28f + i * .013f) - lift
        val drift = .035f * sin(rise * Math.PI.toFloat())
        val tail = geometry.point(x + drift, y)
        val head = geometry.point(x + drift + .008f, y - .022f - arrival * .04f)
        val opacity = wave(rise)
        drawLine(Color(0xFF451C1B).copy(alpha = opacity), tail, head, geometry.stroke(.031f).width, StrokeCap.Round)
        drawLine(Color(0xFFFFC577).copy(alpha = opacity), tail, head, geometry.stroke(.015f).width, StrokeCap.Round)
    }
}

private fun DrawScope.drawFractures(arrival: Float, progress: Float, face: Boolean) {
    val g = ConditionGeometry(this, face)
    val accent = CombatConditionArt.BRITTLE.accent
    val displacement = arrival * .042f
    val fault = g.path(
        .05f - displacement, .58f, .16f, .63f, .13f, .69f,
        .25f, .71f, .28f, .78f, .40f + displacement, .83f
    )
    val branches = g.path(.16f, .63f, .24f, .59f, .26f, .53f,
        .24f, .59f, .34f, .61f, .36f, .66f,
        .25f, .71f, .20f, .78f, .11f, .80f)
    drawPath(fault, Color(0xFF182434), style = g.stroke(.057f))
    drawPath(branches, Color(0xFF182434), style = g.stroke(.037f))
    drawPath(fault, accent, style = g.stroke(.022f))
    drawPath(branches, accent.copy(alpha = .85f), style = g.stroke(.011f))
    drawTravelingHighlight(fault, progress, Color.White, g.stroke(.016f).width)
    drawPath(
        g.path(.06f, .55f, .19f, .61f, .17f, .67f, .28f, .69f, .31f, .76f),
        accent.copy(alpha = .55f + arrival * .25f), style = g.stroke(.010f)
    )
}

private fun DrawScope.drawOpenSeam(arrival: Float, activity: Float, face: Boolean) {
    val g = ConditionGeometry(this, face)
    val accent = CombatConditionArt.EXPOSED.accent
    val x = if (face) .77f else .64f
    val y = if (face) .67f else .55f
    val gap = .038f + arrival * .035f + activity * .013f
    // A tapered opening between two edges reads as a seam even on an organic target.
    val opening = g.path(
        x - .14f, y, x - .01f, y - gap - .012f, x + .13f, y - .02f,
        x + .02f, y + gap, closed = true
    )
    drawPath(opening, Color(0xFF381B29), style = g.stroke(.046f))
    drawPath(opening, Brush.verticalGradient(
        listOf(Color(0xFF251522), Color(0xFF97464E)),
        startY = g.point(x, y - gap - .012f).y, endY = g.point(x, y + gap).y
    ))
    drawPath(g.path(x - .14f, y, x - .01f, y - gap - .012f, x + .13f, y - .02f),
        accent, style = g.stroke(.023f))
    drawPath(g.path(x - .12f, y + .004f, x + .02f, y + gap, x + .115f, y - .011f),
        accent.copy(alpha = .68f + activity * .19f), style = g.stroke(.015f))
}

private fun DrawScope.drawMarked(effect: CombatConditionArt, arrival: Float, face: Boolean) {
    val g = ConditionGeometry(this, face)
    val accent = effect.accent
    val dark = Color(0xFF381B29)
    val center = g.point(if (face) .76f else .67f, if (face) .65f else .56f)
    val unit = (size.minDimension * .135f).coerceAtMost(20.dp.toPx())
    val spread = unit * (.62f + arrival * .28f)
    val halfH = unit * .56f
    val hook = unit * .26f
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
    val outerStroke = Stroke(width = (unit * .28f).coerceAtLeast(1.5f), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val innerStroke = Stroke(width = (unit * .14f).coerceAtLeast(1f), cap = StrokeCap.Round, join = StrokeJoin.Round)
    for (bracket in listOf(leftBracket, rightBracket)) {
        drawPath(bracket, dark, style = outerStroke)
        drawPath(bracket, accent, style = innerStroke)
    }
    if (effect == CombatConditionArt.TETHERED) {
        val barStart = center + Offset(-unit * .32f, 0f)
        val barEnd = center + Offset(unit * .32f, 0f)
        drawLine(dark, barStart, barEnd, strokeWidth = (unit * .28f).coerceAtLeast(1.5f), cap = StrokeCap.Round)
        drawLine(accent, barStart, barEnd, strokeWidth = (unit * .13f).coerceAtLeast(1f), cap = StrokeCap.Round)
        drawCircle(dark, unit * .16f, center)
        drawCircle(Color(0xFFFFD0D0), unit * .08f, center)
    } else {
        val diamond = Path().apply {
            moveTo(center.x, center.y - unit * .24f)
            lineTo(center.x + unit * .24f, center.y)
            lineTo(center.x, center.y + unit * .24f)
            lineTo(center.x - unit * .24f, center.y)
            close()
        }
        drawPath(diamond, dark, style = Stroke(width = (unit * .20f).coerceAtLeast(1.2f), join = StrokeJoin.Round))
        drawPath(diamond, Color(0xFFFFD0D0))
    }
}

private fun DrawScope.drawReducedOutput(effect: CombatConditionArt, arrival: Float, face: Boolean) {
    val g = ConditionGeometry(this, face)
    val accent = effect.accent
    val dark = Color(0xFF231E36)
    val light = Color(0xFFE6E2FF)
    val center = g.point(if (face) .24f else .27f, if (face) .29f else .34f)
    val unit = (size.minDimension * .14f).coerceAtMost(21.dp.toPx())
    val badgeRadius = unit * .92f
    drawCircle(dark.copy(alpha = .92f), badgeRadius, center)
    drawCircle(accent.copy(alpha = .76f), badgeRadius, center, style = Stroke(width = (unit * .10f).coerceAtLeast(1f)))
    val stroke = Stroke(width = (unit * .16f).coerceAtLeast(1.2f), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val drift = arrival * unit * .18f
    when (effect) {
        CombatConditionArt.DISCORD -> {
            // Fractured downward stroke.
            drawLine(accent, center + Offset(0f, -unit * .52f - drift), center + Offset(0f, -unit * .12f), stroke.width, StrokeCap.Round)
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
            // Split directional marks for Confused (does not suggest friendly fire).
            val spread = unit * (.16f + arrival * .18f)
            val leftArrow = Path().apply {
                moveTo(center.x - spread, center.y - unit * .34f)
                lineTo(center.x - spread - unit * .34f, center.y)
                lineTo(center.x - spread, center.y + unit * .34f)
            }
            val rightArrow = Path().apply {
                moveTo(center.x + spread, center.y - unit * .34f)
                lineTo(center.x + spread + unit * .34f, center.y)
                lineTo(center.x + spread, center.y + unit * .34f)
            }
            drawPath(leftArrow, accent, style = stroke)
            drawPath(rightArrow, light, style = stroke)
            drawLine(
                accent.copy(alpha = .7f),
                center + Offset(0f, -unit * .36f),
                center + Offset(0f, unit * .36f),
                strokeWidth = (unit * .10f).coerceAtLeast(1f),
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawOverdrive(arrival: Float, progress: Float, face: Boolean) {
    val g = ConditionGeometry(this, face)
    val accent = CombatConditionArt.OVERDRIVE.accent
    val dark = Color(0xFF35230A)
    val tip = Color(0xFFFFF1C2)
    val center = g.point(if (face) .78f else .76f, if (face) .25f else .30f)
    val unit = (size.minDimension * .135f).coerceAtMost(20.dp.toPx())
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
    val unit = (size.minDimension * .135f).coerceAtMost(21.dp.toPx())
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
    drawCircle(dark, unit * (.16f + .04f * wave(progress)), pitCenter)
    drawCircle(dark.copy(alpha = .75f), unit * .12f, origin + Offset(-unit * .20f, unit * .05f))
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

private fun DrawScope.drawBleed(arrival: Float, progress: Float, face: Boolean) {
    val g = ConditionGeometry(this, face)
    val accent = CombatConditionArt.BLEED.accent
    val dark = Color(0xFF36101B)
    val center = g.point(if (face) .79f else .76f, if (face) .70f else .67f)
    val unit = (size.minDimension * .13f).coerceAtMost(20.dp.toPx())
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

private fun DrawScope.drawRegen(effect: CombatConditionArt, arrival: Float, progress: Float, face: Boolean) {
    val g = ConditionGeometry(this, face)
    val accent = effect.accent
    val center = g.point(.78f, if (face) .25f else .31f)
    val unit = size.minDimension
    val radius = unit * .094f
    if (arrival > 0f) {
        val travel = 1f - arrival
        val echo = center - Offset(0f, unit * (.09f + travel * .12f))
        val glowRadius = radius * (1f + travel)
        drawCircle(
            Brush.radialGradient(listOf(accent.copy(alpha = arrival * .45f), Color.Transparent), center, glowRadius),
            glowRadius, center
        )
        drawRegenCross(echo, radius * (.55f + travel * .25f), accent.copy(alpha = arrival * .84f))
    }
    drawCircle(Color(0xF0142D24), radius, center)
    val ringColor = accent.copy(alpha = .60f + arrival * .40f)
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
            g.path(.17f, .60f-settle, .17f, .77f-settle, .34f, .88f-settle, .43f, .88f-settle),
            g.path(.83f, .60f-settle, .83f, .77f-settle, .66f, .88f-settle, .57f, .88f-settle)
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
    val isInvulnerable = effect == CombatConditionArt.INVULNERABLE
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
            val returnArrow = g.path(.49f,.75f,.72f,.62f,.74f,.43f,.55f,.34f,.33f,.40f,
                .41f,.29f,.33f,.40f,.45f,.47f)
            drawPath(returnArrow, Color(0xFF3A1812), style = g.stroke(.070f))
            drawPath(returnArrow, Color(0xFFFF9B63), style = g.stroke(.034f))
            drawPath(returnArrow, Color(0xFFFFE1B3), style = g.stroke(.012f))
        }
        else -> drawPath(g.path(.07f+inset,.55f,.15f+inset,.69f,.29f,.79f),
            Color(0xFFC9FFF0), style = g.stroke(.011f))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ConditionPreviewControls(
    active: CombatConditionArt,
    onChoose: (CombatConditionArt) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = Color(0xF510151E),
        contentColor = Color.White,
        border = BorderStroke(1.dp, Color(0xFF586477)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(Modifier.padding(horizontal = 8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Status preview", Modifier.weight(1f))
                TextButton(onClick = onClose) { Text("Done") }
            }
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 180.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CombatConditionArt.entries.forEach { effect ->
                    FilterChip(
                        selected = active == effect,
                        onClick = { onChoose(effect) },
                        label = { Text(effect.label, color = effect.accent, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = effect.accent.copy(alpha = .15f)
                        )
                    )
                }
            }
        }
    }
}
