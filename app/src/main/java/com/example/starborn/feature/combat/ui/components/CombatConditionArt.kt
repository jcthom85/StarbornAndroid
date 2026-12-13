package com.example.starborn.feature.combat.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import com.example.starborn.domain.combat.CombatLogEntry
import com.example.starborn.domain.combat.CombatantState
import java.util.Locale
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
            // Refreshing duration keeps the artwork still. Only a status's own tick replays it.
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
                effect, face, preview?.replay, tick, stacks,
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
    modifier: Modifier
) {
    val static = LocalConditionMotionDisabled.current || LocalCombatFlashesDisabled.current
    val phase = remember { Animatable(1f) }
    val initialTick = remember { tick }
    val healTickOnly = effect == CombatConditionArt.REGEN || effect == CombatConditionArt.AFTERCARE
    LaunchedEffect(effect, replay, tick, static) {
        if (static || (healTickOnly && replay == null && tick == initialTick)) {
            phase.snapTo(1f)
        } else {
            phase.snapTo(0f)
            phase.animateTo(1f, tween(effect.duration, easing = FastOutSlowInEasing))
        }
    }
    Canvas(modifier) {
        val arrival = 1f - phase.value
        when (effect) {
            CombatConditionArt.FREEZE -> drawFrost(arrival, face)
            CombatConditionArt.SHORT -> drawShort(arrival, face)
            CombatConditionArt.STUN ->
                drawLostAction(effect, arrival, face)
            CombatConditionArt.SILENCE ->
                drawSkillLock(effect, arrival, face)
            CombatConditionArt.MELTDOWN -> drawEmbers(arrival, face)
            CombatConditionArt.EROSION -> drawCorrosion(stacks, arrival, face)
            CombatConditionArt.BLEED -> drawBleed(arrival, face)
            CombatConditionArt.SHIELD -> drawBarrier(arrival, face)
            CombatConditionArt.INVULNERABLE, CombatConditionArt.MIRROR_GUARD ->
                drawBarrier(arrival, face, effect)
            CombatConditionArt.GUARD, CombatConditionArt.BRACED ->
                drawStance(effect, arrival, face)
            CombatConditionArt.BRITTLE -> drawFractures(arrival, face)
            CombatConditionArt.EXPOSED -> drawOpenSeam(arrival, face)
            CombatConditionArt.MARKED, CombatConditionArt.TETHERED ->
                drawMarked(effect, arrival, face)
            CombatConditionArt.DISCORD, CombatConditionArt.BLIND, CombatConditionArt.CONFUSED ->
                drawReducedOutput(effect, arrival, face)
            CombatConditionArt.OVERDRIVE -> drawOverdrive(arrival, face)
            CombatConditionArt.REGEN, CombatConditionArt.AFTERCARE ->
                drawRegen(effect, arrival, face)
        }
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

private fun DrawScope.drawFrost(arrival: Float, face: Boolean) {
    val g = ConditionGeometry(this, face)
    val lift = arrival * .15f
    val ice = g.path(
        0f, .76f + lift, .12f, .80f, .09f, .65f + lift, .24f, .78f, .28f, .69f + lift,
        .40f, .84f, .59f, .86f, .69f, .73f + lift, .76f, .80f, .92f, .61f + lift,
        .89f, .77f, 1f, .72f + lift, .89f, .89f, .65f, .96f, .33f, .95f, .12f, .89f,
        closed = true
    )
    val accent = CombatConditionArt.FREEZE.accent
    drawPath(ice, Brush.verticalGradient(listOf(accent, Color(0xFF387EAA)), size.height * .64f, size.height))
    drawPath(ice, Color(0xFF10273E), style = g.stroke(.033f))
    drawPath(ice, accent, style = g.stroke(.014f))
    drawPath(g.path(.09f,.65f+lift,.24f,.87f,.24f,.78f,.40f,.88f,.59f,.92f,.76f,.84f,.92f,.61f+lift),
        Color(0xFFE2F8FF).copy(alpha = .76f), style = g.stroke(.010f))
}

private fun DrawScope.drawShort(arrival: Float, face: Boolean) {
    val g = ConditionGeometry(this, face)
    val accent = CombatConditionArt.SHORT.accent
    val surge = sin(arrival * Math.PI.toFloat()) * .09f
    val bolts = listOf(
        g.path(.23f, .28f - surge, .08f, .44f, .17f, .50f, .02f, .68f + surge, .09f, .51f, 0f, .45f, .13f, .31f),
        g.path(.81f, .27f - surge, .98f, .39f, .89f, .47f, 1f, .58f + surge, .81f, .51f, .87f, .41f, .76f, .35f)
    )
    for (bolt in bolts) {
        drawPath(bolt, Color(0xFF201136), style = g.stroke(.053f))
        drawPath(bolt, accent, style = g.stroke(.026f))
        drawPath(bolt, Color(0xFFEEE5FF), style = g.stroke(.009f))
    }
}

private fun DrawScope.drawLostAction(effect: CombatConditionArt, arrival: Float, face: Boolean) {
    val center = ConditionGeometry(this, face).point(.28f, .23f)
    val unit = (size.minDimension * .16f).coerceAtMost(23.dp.toPx())
    val tilt = 0f
    val jolt = sin(arrival * Math.PI.toFloat()) * .16f
    fun point(x: Float, y: Float) = center + Offset((x + tilt * y + jolt) * unit, y * unit)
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
}

private fun DrawScope.drawSkillLock(effect: CombatConditionArt, arrival: Float, face: Boolean) {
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
    fun stroke(x1: Float, y1: Float, x2: Float, y2: Float) {
        drawLine(effect.accent, center + Offset(x1 * unit, y1 * unit),
            center + Offset(x2 * unit, y2 * unit), unit * .14f, StrokeCap.Round)
    }
    stroke(-.49f - spread, -.13f, -.49f - spread, .13f)
    stroke(0f, -.32f, 0f, .32f)
    stroke(.49f + spread, -.13f, .49f + spread, .13f)
    stroke(-.51f, .43f, .51f, -.43f)
}

private fun DrawScope.drawEmbers(arrival: Float, face: Boolean) {
    val geometry = ConditionGeometry(this, face)
    val accent = CombatConditionArt.MELTDOWN.accent
    val lift = arrival * .15f
    // Varied tongues rise from two contact points. Only the tick lifts the sparks above them.
    for ((root, tip, height) in listOf(Triple(.12f, .05f, .23f), Triple(.23f, .26f, .135f), Triple(.85f, .92f, .17f))) {
        val base = geometry.point(root, .87f)
        val peak = geometry.point(tip, .87f - height - lift)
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
            listOf(Color(0xFFFFB56F).copy(alpha = .66f), accent, Color(0xFF9A3026)),
            startY = peak.y, endY = base.y
        ))
        drawLine(
            Color(0xFFFFDA9B).copy(alpha = .86f),
            geometry.point(root, .843f), geometry.point(root + .025f, .794f - lift * .36f),
            strokeWidth = geometry.stroke(.013f).width, cap = StrokeCap.Round
        )
    }
    for ((x, y) in listOf(.034f to .54f, .18f to .64f, .96f to .59f, .81f to .72f)) {
        val tail = geometry.point(x - .013f * arrival, y - lift)
        val head = geometry.point(x + .006f, y - lift - .018f - arrival * .04f)
        drawLine(Color(0xFF451C1B), tail, head, strokeWidth = geometry.stroke(.036f).width, cap = StrokeCap.Round)
        drawLine(Color(0xFFFFC577), tail, head, strokeWidth = geometry.stroke(.018f).width, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawFractures(arrival: Float, face: Boolean) {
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
    drawPath(
        g.path(.06f, .55f, .19f, .61f, .17f, .67f, .28f, .69f, .31f, .76f),
        accent.copy(alpha = .55f + arrival * .25f), style = g.stroke(.010f)
    )
}

private fun DrawScope.drawOpenSeam(arrival: Float, face: Boolean) {
    val g = ConditionGeometry(this, face)
    val accent = CombatConditionArt.EXPOSED.accent
    val x = if (face) .77f else .64f
    val y = if (face) .67f else .55f
    val gap = .038f + arrival * .035f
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
        accent.copy(alpha = .74f), style = g.stroke(.015f))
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

private fun DrawScope.drawOverdrive(arrival: Float, face: Boolean) {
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
        drawPath(chevron, if (index == 0) tip else accent, style = Stroke(width = (unit * .18f).coerceAtLeast(1.2f), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

private fun DrawScope.drawCorrosion(stacks: Int, arrival: Float, face: Boolean) {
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
    drawCircle(dark, unit * .20f, pitCenter)
    drawCircle(Color(0xFFECFFAC).copy(alpha = .75f), unit * .08f, origin + Offset(-unit * .20f, unit * .05f))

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

private fun DrawScope.drawBleed(arrival: Float, face: Boolean) {
    val g = ConditionGeometry(this, face)
    val accent = CombatConditionArt.BLEED.accent
    val dark = Color(0xFF36101B)
    val center = g.point(if (face) .79f else .76f, if (face) .70f else .67f)
    val unit = (size.minDimension * .13f).coerceAtMost(20.dp.toPx())
    val sink = arrival * .18f * unit
    val origin = center + Offset(0f, sink)

    // Short broken vertical trail above the heavy drop.
    val trailSegments = listOf(
        (-.92f - arrival * .15f) to (-.64f - arrival * .08f),
        (-1.38f - arrival * .22f) to (-1.18f - arrival * .16f)
    )
    for ((y1, y2) in trailSegments) {
        val top = center + Offset(0f, y1 * unit)
        val bottom = center + Offset(0f, y2 * unit)
        drawLine(dark, top, bottom, strokeWidth = (unit * .28f).coerceAtLeast(1.5f), cap = StrokeCap.Round)
        drawLine(accent, top, bottom, strokeWidth = (unit * .14f).coerceAtLeast(1f), cap = StrokeCap.Round)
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

private fun DrawScope.drawRegen(effect: CombatConditionArt, arrival: Float, face: Boolean) {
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
    drawRegenCross(center, radius * .55f, accent)
}

private fun DrawScope.drawRegenCross(center: Offset, arm: Float, color: Color) {
    val horizontal = Offset(arm, 0f)
    val vertical = Offset(0f, arm)
    val width = (arm * .63f).coerceAtLeast(1f)
    drawLine(color, center - horizontal, center + horizontal, width, StrokeCap.Round)
    drawLine(color, center - vertical, center + vertical, width, StrokeCap.Round)
}

private fun DrawScope.drawStance(effect: CombatConditionArt, arrival: Float, face: Boolean) {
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
    for (mark in marks) {
        drawPath(mark, Color(0xFF102B38), style = g.stroke(.069f))
        drawPath(mark, effect.accent, style = g.stroke(.032f))
    }
}

private fun DrawScope.drawBarrier(arrival: Float, face: Boolean, effect: CombatConditionArt = CombatConditionArt.SHIELD) {
    val g = ConditionGeometry(this, face)
    val isInvulnerable = effect == CombatConditionArt.INVULNERABLE
    val shellAccent = if (isInvulnerable) CombatConditionArt.INVULNERABLE.accent else CombatConditionArt.SHIELD.accent
    val shellDark = if (isInvulnerable) Color(0xFF182430) else Color(0xFF102B38)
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
            colors = if (isInvulnerable) {
                listOf(Color(0xFFEAF4FB).copy(alpha = .34f), Color(0xFFB7CCD9).copy(alpha = .18f), Color(0xFFEAF4FB).copy(alpha = .42f))
            } else {
                listOf(shellAccent.copy(alpha = .23f), shellAccent.copy(alpha = .12f), shellAccent.copy(alpha = .33f))
            },
            startY = crest.y,
            endY = point.y
        )
    )
    drawPath(barrier, shellDark, style = g.stroke(if (isInvulnerable) .050f else .043f))
    drawPath(barrier, shellAccent.copy(alpha = if (isInvulnerable) .98f else .92f), style = g.stroke(if (isInvulnerable) .025f else .021f))
    when (effect) {
        CombatConditionArt.INVULNERABLE -> scale(.82f, .82f, pivot = g.point(.5f, .52f)) {
            drawPath(barrier, shellDark, style = g.stroke(.046f))
            drawPath(barrier, Color.White, style = g.stroke(.022f))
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
