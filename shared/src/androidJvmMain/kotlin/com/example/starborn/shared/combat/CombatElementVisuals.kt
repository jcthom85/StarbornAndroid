package com.example.starborn.shared.combat

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import com.example.starborn.domain.combat.AffinityTier
import com.example.starborn.domain.combat.CombatElements
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Single canonical palette, iconography, and hit-burst visuals for all 6 combat elements
 * and 5 affinity tiers, shared across Android mobile and Desktop.
 */
object CombatElementPalette {
    val BURN = Color(0xFFFF873F)
    val FREEZE = Color(0xFF9CE8FF)
    val SHOCK = Color(0xFFFFF266)
    val ACID = Color(0xFFC4DD69)
    val SOURCE = Color(0xFFCE93D8)
    val PHYSICAL = Color(0xFFDCE6F0)

    val HEAL = Color(0xFF7FE8A8)
    val MISS = Color(0xFFB0BEC5)
    val BLOCKED = Color(0xFF90CAF9)

    val AFFINITY_WEAKNESS = Color(0xFFFFD54F)
    val AFFINITY_VANTAGE = Color(0xFF80DEEA)
    val AFFINITY_NEUTRAL = Color(0xFFD6E0E7)
    val AFFINITY_RESIST = Color(0xFF9FB0BE)
    val AFFINITY_IMMUNE = Color(0xFFEF9A9A)
}

fun canonicalElementKey(element: String?): String? {
    val raw = element?.trim()?.lowercase(Locale.ROOT) ?: return null
    CombatElements.normalize(raw)?.let { return it }
    return when (raw) {
        "cold" -> "freeze"
        "corrosive", "erosion" -> "acid"
        "void", "aethel", "resonance" -> "source"
        "kinetic" -> CombatElements.PHYSICAL
        else -> null
    }
}

fun combatElementColor(element: String?): Color = when (canonicalElementKey(element)) {
    "burn" -> CombatElementPalette.BURN
    "freeze" -> CombatElementPalette.FREEZE
    "shock" -> CombatElementPalette.SHOCK
    "acid" -> CombatElementPalette.ACID
    "source" -> CombatElementPalette.SOURCE
    CombatElements.PHYSICAL -> CombatElementPalette.PHYSICAL
    else -> when (element?.trim()?.lowercase(Locale.ROOT)) {
        "miss" -> CombatElementPalette.MISS
        "blocked" -> CombatElementPalette.BLOCKED
        "heal" -> CombatElementPalette.HEAL
        else -> CombatElementPalette.PHYSICAL
    }
}

fun combatAffinityColor(tier: AffinityTier): Color = when (tier) {
    AffinityTier.WEAKNESS -> CombatElementPalette.AFFINITY_WEAKNESS
    AffinityTier.VANTAGE -> CombatElementPalette.AFFINITY_VANTAGE
    AffinityTier.NEUTRAL -> CombatElementPalette.AFFINITY_NEUTRAL
    AffinityTier.RESIST -> CombatElementPalette.AFFINITY_RESIST
    AffinityTier.IMMUNE -> CombatElementPalette.AFFINITY_IMMUNE
}

fun combatDamageNumberColors(
    element: String?,
    critical: Boolean,
    isHealing: Boolean
): Pair<Color, Color> {
    if (isHealing) {
        val base = CombatElementPalette.HEAL
        val top = lerp(base, Color.White, if (critical) 0.42f else 0.25f)
        val bottom = lerp(base, Color.Black, if (critical) 0.20f else 0.14f)
        return top to bottom
    }
    val normalized = element?.trim()?.lowercase(Locale.ROOT)
    if (normalized == "miss") {
        return lerp(CombatElementPalette.MISS, Color.White, 0.2f) to lerp(CombatElementPalette.MISS, Color.Black, 0.2f)
    }
    if (normalized == "blocked") {
        return lerp(CombatElementPalette.BLOCKED, Color.White, 0.25f) to lerp(CombatElementPalette.BLOCKED, Color.Black, 0.2f)
    }
    val key = canonicalElementKey(normalized)
    if (key == null || key == CombatElements.PHYSICAL) {
        val top = if (critical) Color(0xFFFFF1A8) else Color(0xFFF2F6FA)
        val bottom = if (critical) Color(0xFFFFB74D) else Color(0xFF94A8BA)
        return top to bottom
    }
    val base = combatElementColor(key)
    val top = lerp(base, Color.White, if (critical) 0.34f else 0.16f)
    val bottom = lerp(base, Color.Black, if (critical) 0.24f else 0.16f)
    return top to bottom
}

/**
 * Compact crisp vector glyph for any of the 6 elements, legible at 11–24 dp and in grayscale.
 */
@Composable
fun ElementGlyph(
    element: String?,
    modifier: Modifier = Modifier,
    tint: Color = combatElementColor(element)
) {
    val key = canonicalElementKey(element) ?: CombatElements.PHYSICAL
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val minDim = size.minDimension
        if (minDim <= 0f) return@Canvas
        val stroke = (minDim * 0.14f).coerceAtLeast(1.2f)
        val thinStroke = (minDim * 0.10f).coerceAtLeast(1f)
        when (key) {
            "burn" -> {
                val flame = Path().apply {
                    moveTo(w * 0.50f, h * 0.08f)
                    cubicTo(w * 0.78f, h * 0.36f, w * 0.86f, h * 0.60f, w * 0.72f, h * 0.82f)
                    quadraticTo(w * 0.62f, h * 0.94f, w * 0.50f, h * 0.93f)
                    quadraticTo(w * 0.26f, h * 0.92f, w * 0.22f, h * 0.68f)
                    cubicTo(w * 0.18f, h * 0.52f, w * 0.34f, h * 0.38f, w * 0.38f, h * 0.24f)
                    quadraticTo(w * 0.45f, h * 0.30f, w * 0.50f, h * 0.08f)
                    close()
                }
                drawPath(flame, tint)
                val core = Path().apply {
                    moveTo(w * 0.50f, h * 0.48f)
                    quadraticTo(w * 0.64f, h * 0.66f, w * 0.50f, h * 0.82f)
                    quadraticTo(w * 0.36f, h * 0.66f, w * 0.50f, h * 0.48f)
                    close()
                }
                drawPath(core, Color(0xFFFFF1C7).copy(alpha = 0.85f))
            }
            "freeze" -> {
                val cx = w * 0.5f
                val cy = h * 0.5f
                val r = minDim * 0.42f
                val tick = r * 0.36f
                for (i in 0 until 3) {
                    val a = (i * 60.0 - 90.0) * PI / 180.0
                    val dx = cos(a).toFloat()
                    val dy = sin(a).toFloat()
                    drawLine(tint, Offset(cx - dx * r, cy - dy * r), Offset(cx + dx * r, cy + dy * r), stroke, StrokeCap.Round)
                    for (sign in listOf(-1f, 1f)) {
                        val tip = Offset(cx + dx * r * 0.62f * sign, cy + dy * r * 0.62f * sign)
                        for (branch in listOf(-0.65f, 0.65f)) {
                            val ba = a + branch
                            val end = tip + Offset(cos(ba).toFloat() * tick * sign, sin(ba).toFloat() * tick * sign)
                            drawLine(tint, tip, end, thinStroke, StrokeCap.Round)
                        }
                    }
                }
                drawCircle(Color.White.copy(alpha = 0.9f), minDim * 0.08f, Offset(cx, cy))
            }
            "shock" -> {
                val bolt = Path().apply {
                    moveTo(w * 0.58f, h * 0.06f)
                    lineTo(w * 0.22f, h * 0.52f)
                    lineTo(w * 0.49f, h * 0.52f)
                    lineTo(w * 0.38f, h * 0.94f)
                    lineTo(w * 0.78f, h * 0.44f)
                    lineTo(w * 0.51f, h * 0.44f)
                    close()
                }
                drawPath(bolt, tint)
            }
            "acid" -> {
                val drop = Path().apply {
                    moveTo(w * 0.50f, h * 0.10f)
                    cubicTo(w * 0.76f, h * 0.42f, w * 0.84f, h * 0.68f, w * 0.50f, h * 0.90f)
                    cubicTo(w * 0.16f, h * 0.68f, w * 0.24f, h * 0.42f, w * 0.50f, h * 0.10f)
                    close()
                }
                drawPath(drop, tint)
                drawCircle(Color(0xFF1F2B11), minDim * 0.11f, Offset(w * 0.56f, h * 0.64f))
                drawCircle(Color(0xFF1F2B11).copy(alpha = 0.8f), minDim * 0.07f, Offset(w * 0.39f, h * 0.54f))
            }
            "source" -> {
                val cx = w * 0.5f
                val cy = h * 0.5f
                val diamond = Path().apply {
                    moveTo(cx, h * 0.14f)
                    lineTo(w * 0.84f, cy)
                    lineTo(cx, h * 0.86f)
                    lineTo(w * 0.16f, cy)
                    close()
                }
                drawPath(diamond, tint, style = Stroke(width = stroke, join = StrokeJoin.Round))
                drawCircle(tint.copy(alpha = 0.35f), minDim * 0.22f, Offset(cx, cy))
                drawCircle(Color.White.copy(alpha = 0.92f), minDim * 0.11f, Offset(cx, cy))
            }
            else -> {
                // Physical: crisp angled kinetic slash blade
                val blade = Path().apply {
                    moveTo(w * 0.84f, h * 0.14f)
                    quadraticTo(w * 0.62f, h * 0.46f, w * 0.18f, h * 0.84f)
                    quadraticTo(w * 0.44f, h * 0.52f, w * 0.84f, h * 0.14f)
                    close()
                }
                drawPath(blade, tint)
                drawLine(
                    tint,
                    Offset(w * 0.20f, h * 0.82f),
                    Offset(w * 0.82f, h * 0.18f),
                    stroke,
                    StrokeCap.Round
                )
                drawLine(
                    tint.copy(alpha = 0.72f),
                    Offset(w * 0.22f, h * 0.62f),
                    Offset(w * 0.38f, h * 0.78f),
                    thinStroke,
                    StrokeCap.Round
                )
            }
        }
    }
}

/**
 * Distinct, element-shaped hit impact burst shared by Android mobile and Desktop.
 */
@Composable
fun ElementalImpactBurst(
    eventKey: Any,
    element: String?,
    critical: Boolean,
    flashesDisabled: Boolean = false,
    modifier: Modifier = Modifier
) {
    val anim = remember(eventKey) { Animatable(0f) }
    LaunchedEffect(eventKey) {
        anim.snapTo(0f)
        anim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = if (critical) 310 else 240, easing = FastOutSlowInEasing)
        )
    }
    val t = anim.value.coerceIn(0f, 1f)
    val envelope = (1f - t * t).coerceIn(0f, 1f) * if (flashesDisabled) 0.40f else 1f
    val ringScale = if (critical) 1.18f else 1f
    val key = canonicalElementKey(element) ?: CombatElements.PHYSICAL
    val baseColor = combatElementColor(key)
    val topColor = lerp(baseColor, Color.White, if (critical) 0.35f else 0.22f)

    Canvas(modifier = modifier.graphicsLayer { this.alpha = envelope }) {
        val minSize = size.minDimension
        if (minSize <= 0f) return@Canvas
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = (minSize * 0.18f) * (1f + 0.65f * t) * ringScale
        val stroke = (minSize * 0.028f).coerceAtLeast(2.2f)

        when (key) {
            "burn" -> {
                // Thermal radial flare + rising flame sparks
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFEAB8).copy(alpha = 0.72f),
                            baseColor.copy(alpha = 0.46f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = (radius * 1.25f).coerceAtLeast(1f)
                    ),
                    radius = radius * 1.25f,
                    center = center
                )
                drawCircle(topColor.copy(alpha = 0.88f), radius * 0.80f, center, style = Stroke(stroke))
                repeat(7) { i ->
                    val angle = (-150f + i * 20f) * (PI.toFloat() / 180f)
                    val dist = radius * (0.48f + 0.58f * t)
                    val rise = minSize * 0.10f * t
                    val start = center + Offset(cos(angle) * dist, sin(angle) * dist - rise)
                    val end = start + Offset(cos(angle) * minSize * 0.055f, -minSize * 0.09f * ringScale)
                    drawLine(Color(0xFFFFDE8A).copy(alpha = 0.95f), start, end, stroke * 0.85f, StrokeCap.Round)
                }
            }
            "freeze" -> {
                // Expanding hexagonal frost prism + 6 crystalline shards
                val hex = Path().apply {
                    for (i in 0 until 6) {
                        val a = (i * 60f - 30f + t * 18f) * (PI.toFloat() / 180f)
                        val p = center + Offset(cos(a) * radius, sin(a) * radius)
                        if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                    }
                    close()
                }
                drawPath(hex, baseColor.copy(alpha = 0.18f))
                drawPath(hex, topColor.copy(alpha = 0.92f), style = Stroke(stroke, join = StrokeJoin.Miter))
                repeat(6) { i ->
                    val a = (i * 60f - 90f) * (PI.toFloat() / 180f)
                    val dir = Offset(cos(a), sin(a))
                    val start = center + dir * (radius * 0.30f)
                    val end = center + dir * (radius * 1.18f)
                    drawLine(Color.White.copy(alpha = 0.92f), start, end, stroke * 0.78f, StrokeCap.Round)
                }
            }
            "shock" -> {
                // Jagged electric yellow-gold arcs + white spark core
                drawCircle(Color.White.copy(alpha = 0.88f), radius * 0.24f, center)
                drawCircle(baseColor.copy(alpha = 0.76f), radius * 0.88f, center, style = Stroke(stroke * 0.85f))
                repeat(4) { i ->
                    val baseAngle = (i * 90f + 22f) * (PI.toFloat() / 180f)
                    val dir = Offset(cos(baseAngle), sin(baseAngle))
                    val perp = Offset(-dir.y, dir.x)
                    val p0 = center + dir * (radius * 0.16f)
                    val p1 = center + dir * (radius * 0.56f) + perp * (minSize * 0.055f)
                    val p2 = center + dir * (radius * 0.78f) - perp * (minSize * 0.048f)
                    val p3 = center + dir * (radius * 1.22f)
                    val arc = Path().apply {
                        moveTo(p0.x, p0.y)
                        lineTo(p1.x, p1.y)
                        lineTo(p2.x, p2.y)
                        lineTo(p3.x, p3.y)
                    }
                    drawPath(arc, baseColor.copy(alpha = 0.96f), style = Stroke(stroke * 1.0f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(arc, Color.White.copy(alpha = 0.88f), style = Stroke(stroke * 0.45f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
            "acid" -> {
                // Splattering chartreuse ring + flying droplets
                drawCircle(baseColor.copy(alpha = 0.82f), radius * 0.86f, center, style = Stroke(stroke * 0.92f))
                repeat(7) { i ->
                    val a = (i * 51.4f + t * 28f) * (PI.toFloat() / 180f)
                    val dist = radius * (0.45f + (i % 3) * 0.22f + 0.35f * t)
                    val pos = center + Offset(cos(a) * dist, sin(a) * dist)
                    val dropRadius = (minSize * (0.028f + (i % 2) * 0.014f) * (1f - t * 0.25f)).coerceAtLeast(2f)
                    drawCircle(Color(0xFF1F2B11).copy(alpha = 0.82f), dropRadius * 1.28f, pos)
                    drawCircle(topColor.copy(alpha = 0.95f), dropRadius, pos)
                }
            }
            "source" -> {
                // Dual harmonic resonance rings + 4-point phase star
                drawCircle(baseColor.copy(alpha = 0.22f), radius * 0.64f, center)
                drawCircle(topColor.copy(alpha = 0.92f), radius, center, style = Stroke(stroke))
                drawCircle(baseColor.copy(alpha = 0.78f), radius * 0.62f, center, style = Stroke(stroke * 0.82f))
                val arm = radius * 0.92f
                drawLine(Color.White.copy(alpha = 0.90f), center - Offset(arm, 0f), center + Offset(arm, 0f), stroke * 0.72f, StrokeCap.Round)
                drawLine(Color.White.copy(alpha = 0.90f), center - Offset(0f, arm), center + Offset(0f, arm), stroke * 0.72f, StrokeCap.Round)
            }
            else -> {
                // Physical kinetic ring + crisp impact ticks
                drawCircle(topColor.copy(alpha = 0.88f), radius, center, style = Stroke(stroke))
                val shardLength = minSize * 0.095f * ringScale
                val angleOffset = t * 0.8f
                repeat(4) { index ->
                    val angle = angleOffset + index * (PI.toFloat() / 2f)
                    val dir = Offset(cos(angle), sin(angle))
                    drawLine(
                        color = topColor.copy(alpha = 0.82f),
                        start = center + dir * radius * 0.55f,
                        end = center + dir * (radius * 0.55f + shardLength),
                        strokeWidth = (stroke * 0.72f).coerceAtLeast(1.2f),
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}
