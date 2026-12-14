package com.example.starborn.shared.combat

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class BossDeathTheme {
    INDUSTRIAL,
    ORGANIC,
    CYBER,
    COSMIC
}

data class KnockoutSpriteTransform(
    val alpha: Float = 1f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val offsetXDp: Float = 0f,
    val offsetYDp: Float = 0f
)

fun knockoutDurationMsForTier(tier: String?): Long = when (tier?.trim()?.lowercase(Locale.US)) {
    "boss" -> 1_950L
    "miniboss" -> 1_150L
    else -> 520L
}

fun bossDeathThemeFor(
    enemyId: String?,
    element: String? = null,
    tags: List<String> = emptyList()
): BossDeathTheme {
    val id = enemyId?.trim()?.lowercase(Locale.US).orEmpty()
    val el = element?.trim()?.lowercase(Locale.US).orEmpty()
    val tagSet = tags.map { it.trim().lowercase(Locale.US) }.toSet()

    if (id.contains("ascended") || id.contains("choir") || id.contains("source") ||
        el in setOf("radiant", "void", "psionic") ||
        tagSet.any { it in setOf("cosmic", "source", "psionic", "singularity", "void") }
    ) {
        return BossDeathTheme.COSMIC
    }
    if (id.contains("administrator") || id.contains("compliance") || id.contains("firewall") ||
        id.contains("assassin") || id.contains("hk_droid") || id.contains("sentinel") ||
        tagSet.any { it in setOf("cyber", "hologram", "corporate", "digital", "security") }
    ) {
        return BossDeathTheme.CYBER
    }
    if (id.contains("beast") || id.contains("vine") || id.contains("spore") ||
        id.contains("hound") || id.contains("borer") || id.contains("crawler") ||
        el in setOf("bio", "acid", "poison", "toxic") ||
        tagSet.any { it in setOf("organic", "beast", "mutant", "flora", "bio") }
    ) {
        return BossDeathTheme.ORGANIC
    }
    return BossDeathTheme.INDUSTRIAL
}

/**
 * Computes synchronized sprite shake, collapse, and fade for a dying combatant.
 * Bosses hold hot during hit-stop, shudder violently during core ruptures, then dissolve cleanly.
 */
fun knockoutSpriteTransform(
    tier: String?,
    progress: Float,
    suppressScreenshake: Boolean
): KnockoutSpriteTransform {
    val t = progress.coerceIn(0f, 1f)
    val normalized = tier?.trim()?.lowercase(Locale.US).orEmpty()
    return when (normalized) {
        "boss" -> {
            val shakeAmp = when {
                suppressScreenshake -> 0f
                t < 0.16f -> 3.5f * (1f - t / 0.16f)
                t < 0.68f -> 4f + 7f * ((t - 0.16f) / 0.52f)
                else -> 5f * (1f - (t - 0.68f) / 0.32f)
            }
            val shakeX = if (shakeAmp > 0f) sin(t * 78f) * shakeAmp else 0f
            val shakeY = if (shakeAmp > 0f) cos(t * 63f) * (shakeAmp * 0.55f) else 0f
            val alpha = when {
                t < 0.62f -> 1f
                else -> (1f - ((t - 0.62f) / 0.34f)).coerceIn(0f, 1f)
            }
            val scale = when {
                t < 0.14f -> 1f + 0.05f * sin((t / 0.14f) * PI.toFloat())
                t < 0.64f -> 1f
                else -> (1f - 0.22f * ((t - 0.64f) / 0.36f)).coerceAtLeast(0.75f)
            }
            KnockoutSpriteTransform(
                alpha = alpha,
                scaleX = scale,
                scaleY = if (t > 0.68f) (scale * (1f + 0.12f * ((t - 0.68f) / 0.32f))) else scale,
                offsetXDp = shakeX,
                offsetYDp = shakeY - if (t > 0.68f) 10f * ((t - 0.68f) / 0.32f) else 0f
            )
        }
        "miniboss" -> {
            val shakeAmp = if (suppressScreenshake) 0f else if (t < 0.58f) 5.5f else 3f * (1f - (t - 0.58f) / 0.42f)
            val alpha = if (t < 0.52f) 1f else (1f - ((t - 0.52f) / 0.44f)).coerceIn(0f, 1f)
            val scale = if (t < 0.52f) 1f else (1f - 0.26f * ((t - 0.52f) / 0.48f)).coerceAtLeast(0.72f)
            KnockoutSpriteTransform(
                alpha = alpha,
                scaleX = scale,
                scaleY = scale,
                offsetXDp = if (shakeAmp > 0f) sin(t * 56f) * shakeAmp else 0f,
                offsetYDp = if (shakeAmp > 0f) cos(t * 48f) * shakeAmp * 0.5f else 0f
            )
        }
        else -> {
            val alpha = (1f - t * 1.15f).coerceIn(0f, 1f)
            val scale = 1f - 0.30f * t
            val shake = if (suppressScreenshake) 0f else sin(t * 36f) * 3f * (1f - t)
            KnockoutSpriteTransform(
                alpha = alpha,
                scaleX = scale,
                scaleY = scale,
                offsetXDp = shake
            )
        }
    }
}

/**
 * Self-animating tiered enemy/boss death FX overlay shared by Android and Desktop combat.
 *
 * - Boss (1950ms): 3-beat choreography (hit-stop fracture -> 4 staggered themed core ruptures ->
 *   horizontal scanline dissolve + rising embers + final shockwave ring).
 * - Miniboss (1150ms): 2 staggered ruptures + fracture + shockwave dissolve.
 * - Standard / Elite (520ms): crisp spark scatter & clean radial fade (replaces the flat dark box).
 */
@Composable
fun EnemyKnockoutOverlay(
    fxKey: Any,
    tier: String?,
    theme: BossDeathTheme,
    durationMs: Long = knockoutDurationMsForTier(tier),
    suppressFlashes: Boolean = false,
    suppressScreenshake: Boolean = false,
    onProgressChanged: ((Float) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val progress = remember(fxKey) { Animatable(0f) }
    LaunchedEffect(fxKey, durationMs) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs.toInt().coerceAtLeast(200), easing = LinearEasing)
        )
    }
    val t = progress.value
    onProgressChanged?.invoke(t)

    val normalizedTier = tier?.trim()?.lowercase(Locale.US).orEmpty()
    val palette = deathPalette(theme)

    Canvas(modifier = modifier.fillMaxSize()) {
        when (normalizedTier) {
            "boss" -> drawBossDeath(t, theme, palette, suppressFlashes, suppressScreenshake)
            "miniboss" -> drawMinibossDeath(t, theme, palette, suppressFlashes)
            else -> drawStandardDeath(t, palette, suppressFlashes)
        }
    }
}

private data class DeathPalette(
    val core: Color,
    val primary: Color,
    val secondary: Color,
    val accent: Color,
    val darkTint: Color
)

private fun deathPalette(theme: BossDeathTheme): DeathPalette = when (theme) {
    BossDeathTheme.INDUSTRIAL -> DeathPalette(
        core = Color(0xFFFFF3C4),
        primary = Color(0xFFFF8C2B),
        secondary = Color(0xFFFF4D2E),
        accent = Color(0xFFFFD166),
        darkTint = Color(0xFF1F120A)
    )
    BossDeathTheme.ORGANIC -> DeathPalette(
        core = Color(0xFFFFD6EC),
        primary = Color(0xFFE03E7D),
        secondary = Color(0xFF9C4DF4),
        accent = Color(0xFF7CF29C),
        darkTint = Color(0xFF1D0A18)
    )
    BossDeathTheme.CYBER -> DeathPalette(
        core = Color(0xFFE6FCFF),
        primary = Color(0xFF2CE8FF),
        secondary = Color(0xFFFF3FA4),
        accent = Color(0xFF8C7BFF),
        darkTint = Color(0xFF071624)
    )
    BossDeathTheme.COSMIC -> DeathPalette(
        core = Color(0xFFFFFFFF),
        primary = Color(0xFFFFD166),
        secondary = Color(0xFFB36BFF),
        accent = Color(0xFF7BE4FF),
        darkTint = Color(0xFF120B26)
    )
}

private fun DrawScope.drawStandardDeath(
    t: Float,
    palette: DeathPalette,
    suppressFlashes: Boolean
) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val minDim = size.minDimension

    // Brief soft core flash (or muted glow when suppressFlashes is enabled)
    val flashAlpha = ((1f - t * 2.4f).coerceIn(0f, 1f)) * if (suppressFlashes) 0.24f else 0.52f
    if (flashAlpha > 0.01f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.core.copy(alpha = flashAlpha), palette.primary.copy(alpha = flashAlpha * 0.4f), Color.Transparent),
                center = Offset(cx, cy),
                radius = minDim * (0.28f + t * 0.35f)
            ),
            radius = minDim * (0.28f + t * 0.35f),
            center = Offset(cx, cy)
        )
    }

    // Crisp outward shockwave ring
    val ringAlpha = (1f - t).coerceIn(0f, 1f) * 0.72f
    drawCircle(
        color = palette.primary.copy(alpha = ringAlpha),
        radius = minDim * (0.14f + t * 0.42f),
        center = Offset(cx, cy),
        style = Stroke(width = (3.5f * (1f - t * 0.6f)).coerceAtLeast(1f))
    )

    // 10 scattering sparks
    for (i in 0 until 10) {
        val angle = (i * (2.0 * PI / 10.0) + 0.22).toFloat()
        val dist = minDim * (0.10f + t * (0.34f + (i % 3) * 0.09f))
        val sx = cx + cos(angle) * dist
        val sy = cy + sin(angle) * dist - t * minDim * 0.08f
        val sparkAlpha = (1f - t).coerceIn(0f, 1f) * 0.9f
        val sparkColor = if (i % 2 == 0) palette.core else palette.primary
        drawCircle(
            color = sparkColor.copy(alpha = sparkAlpha),
            radius = (minDim * 0.018f * (1f - t * 0.65f)).coerceAtLeast(1.2f),
            center = Offset(sx, sy)
        )
    }
}

private fun DrawScope.drawMinibossDeath(
    t: Float,
    theme: BossDeathTheme,
    palette: DeathPalette,
    suppressFlashes: Boolean
) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val minDim = size.minDimension

    // Subtle radial fracture during first half
    if (t < 0.65f) {
        val crackAlpha = (1f - t / 0.65f) * 0.8f
        drawFractureCracks(cx, cy, minDim * 0.44f, (t / 0.35f).coerceIn(0f, 1f), palette, crackAlpha, rays = 5)
    }

    // 2 staggered core ruptures
    drawRuptureBurst(Offset(size.width * 0.36f, size.height * 0.44f), minDim * 0.28f, (t - 0.12f) / 0.42f, theme, palette, suppressFlashes)
    drawRuptureBurst(Offset(size.width * 0.64f, size.height * 0.54f), minDim * 0.32f, (t - 0.34f) / 0.44f, theme, palette, suppressFlashes)

    // Final shockwave + rising embers
    if (t > 0.50f) {
        val ft = ((t - 0.50f) / 0.50f).coerceIn(0f, 1f)
        drawFinalShockwaveAndEmbers(cx, cy, minDim, ft, theme, palette, suppressFlashes, emberCount = 16)
    }
}

private fun DrawScope.drawBossDeath(
    t: Float,
    theme: BossDeathTheme,
    palette: DeathPalette,
    suppressFlashes: Boolean,
    suppressScreenshake: Boolean
) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val minDim = size.minDimension

    // Phase 1 (0.00..0.22): Impact hit-stop hot flash & radial fracture fissures
    if (t < 0.28f) {
        val p1 = (t / 0.22f).coerceIn(0f, 1f)
        val flashMax = if (suppressFlashes) 0.28f else 0.72f
        val flashAlpha = sin(p1 * PI.toFloat()).coerceIn(0f, 1f) * flashMax
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.core.copy(alpha = flashAlpha), palette.primary.copy(alpha = flashAlpha * 0.55f), Color.Transparent),
                center = Offset(cx, cy),
                radius = minDim * (0.35f + p1 * 0.28f)
            ),
            radius = minDim * (0.35f + p1 * 0.28f),
            center = Offset(cx, cy)
        )
    }
    if (t < 0.72f) {
        val grow = (t / 0.28f).coerceIn(0f, 1f)
        val fade = if (t > 0.55f) (1f - (t - 0.55f) / 0.17f).coerceIn(0f, 1f) else 1f
        drawFractureCracks(cx, cy, minDim * 0.52f, grow, palette, alpha = 0.92f * fade, rays = 7)
    }

    // Phase 2 (0.16..0.68): 4 staggered themed core ruptures across silhouette
    val burstSpecs = listOf(
        Triple(Offset(size.width * 0.33f, size.height * 0.40f), 0.16f, 0.28f),
        Triple(Offset(size.width * 0.67f, size.height * 0.36f), 0.28f, 0.30f),
        Triple(Offset(size.width * 0.42f, size.height * 0.62f), 0.40f, 0.32f),
        Triple(Offset(size.width * 0.60f, size.height * 0.52f), 0.51f, 0.36f)
    )
    burstSpecs.forEach { (center, startT, radiusFactor) ->
        val localT = (t - startT) / 0.28f
        drawRuptureBurst(center, minDim * radiusFactor, localT, theme, palette, suppressFlashes)
    }

    // Theme-specific dramatic signature during Phase 2 -> Phase 3
    if (theme == BossDeathTheme.CYBER && t in 0.18f..0.84f) {
        val glitchIntensity = if (t < 0.65f) 1f else (1f - (t - 0.65f) / 0.19f).coerceIn(0f, 1f)
        drawCyberGlitchSlices(t, glitchIntensity, palette, suppressScreenshake)
    } else if (theme == BossDeathTheme.COSMIC && t in 0.22f..0.92f) {
        val cosmicT = ((t - 0.22f) / 0.70f).coerceIn(0f, 1f)
        drawCosmicHarmonicRings(cx, cy, minDim, cosmicT, palette)
    }

    // Phase 3 (0.62..1.00): Scanline slice dissolve + rising embers + final expanding shockwave
    if (t > 0.60f) {
        val ft = ((t - 0.60f) / 0.40f).coerceIn(0f, 1f)
        drawScanlineDissolveBands(ft, palette)
        drawFinalShockwaveAndEmbers(cx, cy, minDim, ft, theme, palette, suppressFlashes, emberCount = 26)
    }
}

private fun DrawScope.drawFractureCracks(
    cx: Float,
    cy: Float,
    maxLen: Float,
    growth: Float,
    palette: DeathPalette,
    alpha: Float,
    rays: Int
) {
    if (alpha <= 0.01f || growth <= 0.01f) return
    for (i in 0 until rays) {
        val baseAngle = (i * (2.0 * PI / rays) + 0.35).toFloat()
        val len = maxLen * growth * (0.72f + (i % 3) * 0.14f)
        val midAngle = baseAngle + if (i % 2 == 0) 0.16f else -0.16f
        val p1 = Offset(cx + cos(baseAngle) * len * 0.45f, cy + sin(baseAngle) * len * 0.45f)
        val p2 = Offset(cx + cos(midAngle) * len * 0.78f, cy + sin(midAngle) * len * 0.78f)
        val p3 = Offset(cx + cos(baseAngle) * len, cy + sin(baseAngle) * len)
        val path = Path().apply {
            moveTo(cx, cy)
            lineTo(p1.x, p1.y)
            lineTo(p2.x, p2.y)
            lineTo(p3.x, p3.y)
        }
        drawPath(path, color = palette.primary.copy(alpha = alpha * 0.55f), style = Stroke(width = 6f, cap = StrokeCap.Round))
        drawPath(path, color = palette.core.copy(alpha = alpha), style = Stroke(width = 2.2f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawRuptureBurst(
    center: Offset,
    maxRadius: Float,
    localT: Float,
    theme: BossDeathTheme,
    palette: DeathPalette,
    suppressFlashes: Boolean
) {
    if (localT !in 0f..1f) return
    val easeOut = 1f - (1f - localT) * (1f - localT)
    val fade = (1f - localT).coerceIn(0f, 1f)
    val flashCap = if (suppressFlashes) 0.35f else 0.85f

    // Expanding fiery / energy core
    val coreRadius = maxRadius * (0.20f + easeOut * 0.75f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                palette.core.copy(alpha = fade * flashCap),
                palette.primary.copy(alpha = fade * 0.65f),
                palette.secondary.copy(alpha = fade * 0.25f),
                Color.Transparent
            ),
            center = center,
            radius = coreRadius
        ),
        radius = coreRadius,
        center = center
    )

    // Crisp outer ring
    drawCircle(
        color = palette.accent.copy(alpha = fade * 0.85f),
        radius = maxRadius * (0.28f + easeOut * 0.85f),
        center = center,
        style = Stroke(width = (4f * fade).coerceAtLeast(1f))
    )

    // Directional sparks / spores / shards
    val count = if (theme == BossDeathTheme.ORGANIC) 7 else 8
    for (i in 0 until count) {
        val angle = (i * (2.0 * PI / count) + center.x * 0.01f).toFloat()
        val r = maxRadius * (0.22f + easeOut * 0.95f)
        val end = Offset(center.x + cos(angle) * r, center.y + sin(angle) * r)
        if (theme == BossDeathTheme.INDUSTRIAL || theme == BossDeathTheme.COSMIC) {
            val start = Offset(center.x + cos(angle) * (r * 0.55f), center.y + sin(angle) * (r * 0.55f))
            drawLine(
                color = palette.core.copy(alpha = fade * 0.9f),
                start = start,
                end = end,
                strokeWidth = (2.6f * fade).coerceAtLeast(1f),
                cap = StrokeCap.Round
            )
        } else {
            drawCircle(
                color = (if (i % 2 == 0) palette.primary else palette.accent).copy(alpha = fade * 0.9f),
                radius = (maxRadius * 0.08f * fade).coerceAtLeast(1.5f),
                center = end
            )
        }
    }
}

private fun DrawScope.drawCyberGlitchSlices(
    t: Float,
    intensity: Float,
    palette: DeathPalette,
    suppressScreenshake: Boolean
) {
    val bands = 8
    val bandH = size.height / (bands * 2.2f)
    for (i in 0 until bands) {
        val y = size.height * (0.12f + i * 0.10f)
        val shift = if (suppressScreenshake) 0f else sin(t * 42f + i * 2.1f) * size.width * 0.09f
        val barWidth = size.width * (0.35f + (i % 3) * 0.18f)
        val x = (size.width - barWidth) * 0.5f + shift
        val color = if (i % 2 == 0) palette.primary else palette.secondary
        drawRect(
            color = color.copy(alpha = 0.28f * intensity),
            topLeft = Offset(x, y),
            size = Size(barWidth, bandH * 0.45f)
        )
    }
}

private fun DrawScope.drawCosmicHarmonicRings(
    cx: Float,
    cy: Float,
    minDim: Float,
    cosmicT: Float,
    palette: DeathPalette
) {
    val fade = sin(cosmicT * PI.toFloat()).coerceIn(0f, 1f)
    for (ring in 0 until 3) {
        val phase = ((cosmicT * 1.4f + ring * 0.33f) % 1f)
        val radius = minDim * (0.12f + phase * 0.56f)
        val ringColor = when (ring) {
            0 -> palette.primary
            1 -> palette.secondary
            else -> palette.accent
        }
        drawCircle(
            color = ringColor.copy(alpha = (1f - phase) * fade * 0.72f),
            radius = radius,
            center = Offset(cx, cy),
            style = Stroke(width = (3.2f * (1f - phase) + 1f))
        )
    }
}

private fun DrawScope.drawScanlineDissolveBands(
    ft: Float,
    palette: DeathPalette
) {
    val slices = 14
    val sliceHeight = size.height / slices
    val fade = sin(ft * PI.toFloat()).coerceIn(0f, 1f)
    for (i in 0 until slices) {
        val driftY = -ft * size.height * (0.12f + (i % 4) * 0.04f)
        val driftX = (if (i % 2 == 0) 1f else -1f) * ft * size.width * (0.04f + (i % 3) * 0.025f)
        val y = i * sliceHeight + driftY
        val w = size.width * (0.58f - ft * 0.35f).coerceAtLeast(0.08f)
        val x = (size.width - w) * 0.5f + driftX
        drawRect(
            color = (if (i % 3 == 0) palette.core else palette.primary).copy(alpha = fade * 0.32f),
            topLeft = Offset(x, y),
            size = Size(w, (sliceHeight * 0.24f).coerceAtLeast(1.5f))
        )
    }
}

private fun DrawScope.drawFinalShockwaveAndEmbers(
    cx: Float,
    cy: Float,
    minDim: Float,
    ft: Float,
    theme: BossDeathTheme,
    palette: DeathPalette,
    suppressFlashes: Boolean,
    emberCount: Int
) {
    val easeOut = 1f - (1f - ft) * (1f - ft)
    val fade = (1f - ft).coerceIn(0f, 1f)

    // Core implosion -> supernova flash
    if (ft < 0.45f) {
        val p = ft / 0.45f
        val flashAlpha = sin(p * PI.toFloat()).coerceIn(0f, 1f) * if (suppressFlashes) 0.30f else 0.78f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.core.copy(alpha = flashAlpha), palette.primary.copy(alpha = flashAlpha * 0.5f), Color.Transparent),
                center = Offset(cx, cy),
                radius = minDim * (0.28f + p * 0.45f)
            ),
            radius = minDim * (0.28f + p * 0.45f),
            center = Offset(cx, cy)
        )
    }

    // Twin expanding shockwave rings
    drawCircle(
        color = palette.core.copy(alpha = fade * 0.85f),
        radius = minDim * (0.16f + easeOut * 0.62f),
        center = Offset(cx, cy),
        style = Stroke(width = (5.5f * fade).coerceAtLeast(1f))
    )
    drawCircle(
        color = palette.secondary.copy(alpha = fade * 0.60f),
        radius = minDim * (0.10f + easeOut * 0.48f),
        center = Offset(cx, cy),
        style = Stroke(width = (3f * fade).coerceAtLeast(1f))
    )

    // Rising disintegration embers
    for (i in 0 until emberCount) {
        val seedAngle = (i * 2.39996f)
        val spreadX = cos(seedAngle) * minDim * (0.10f + (i % 5) * 0.08f) * (0.4f + easeOut * 0.9f)
        val startY = cy + sin(seedAngle) * minDim * 0.22f
        val riseY = -ft * minDim * (0.28f + (i % 4) * 0.10f)
        val x = cx + spreadX
        val y = startY + riseY
        val emberColor = when {
            i % 4 == 0 -> palette.core
            i % 4 == 1 -> palette.primary
            i % 4 == 2 -> palette.accent
            else -> palette.secondary
        }
        val radius = (minDim * (0.012f + (i % 3) * 0.005f) * (1f - ft * 0.6f)).coerceAtLeast(1.2f)
        if (theme == BossDeathTheme.CYBER && i % 2 == 0) {
            drawRect(
                color = emberColor.copy(alpha = fade * 0.92f),
                topLeft = Offset(x - radius, y - radius),
                size = Size(radius * 2.2f, radius * 1.4f)
            )
        } else {
            drawCircle(
                color = emberColor.copy(alpha = fade * 0.92f),
                radius = radius,
                center = Offset(x, y)
            )
        }
    }
}
