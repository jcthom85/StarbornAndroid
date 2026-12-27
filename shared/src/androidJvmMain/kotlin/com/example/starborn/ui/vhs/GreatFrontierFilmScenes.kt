package com.example.starborn.ui.vhs

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Multi-act 2.35:1 CinemaScope-in-4:3 CRT procedural cinema scenes for The Great Frontier.
 * Setting: Appalachian Virginia (Blue Ridge ridgelines, pine hollows, mountain blacktop,
 * rainy crossroads, river gorges) woven with atmospheric sci-fi anomalies and monoliths.
 *
 * [progress] spans 0f..1f across the track's real runtime.
 * [audioLevel] (0f..1f when metered from live PCM output, null in static/headless tests)
 * drives the lower-matte phosphor trace so silent spoken pauses actually fall still.
 */
@Composable
internal fun GreatFrontierFilmSceneCanvas(
    theme: String,
    progress: Float,
    isPaused: Boolean,
    audioLevel: Float? = null,
    isTheaterMode: Boolean = false,
    disableFlashes: Boolean,
    accent: Color,
    secondary: Color,
    phase: Float,
    fastPhase: Float,
    modifier: Modifier = Modifier
) {
    val p = progress.coerceIn(0f, 1f)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val matteH = h * 0.105f
        val topY = matteH
        val botY = h - matteH
        val frameH = (botY - topY).coerceAtLeast(1f)

        drawRect(Color(0xFF040609))

        clipRect(left = 0f, top = topY, right = w, bottom = botY) {
            when (theme) {
                "hollow_signal", "desert_dust" ->
                    drawHollowSignalScene(w, topY, botY, frameH, p, phase, fastPhase, accent, secondary)
                "blue_ridge_fireflies", "starlight_haze" ->
                    drawBlueRidgeFirefliesScene(w, topY, botY, frameH, p, phase, fastPhase, accent, secondary)
                "crossroads_rain", "storm_rain" ->
                    drawCrossroadsRainScene(w, topY, botY, frameH, p, phase, fastPhase, disableFlashes, accent, secondary)
                "mountain_highway", "night_highway" ->
                    drawMountainHighwayScene(w, topY, botY, frameH, p, phase, fastPhase, accent, secondary)
                "noir_skyline" ->
                    drawBlackCityScene(w, topY, botY, frameH, p, phase, fastPhase, accent, secondary)
                "pine_hollow_cabin", "lantern_twilight" ->
                    drawPineHollowCabinScene(w, topY, botY, frameH, p, phase, fastPhase, accent, secondary)
                "valley_reactor", "forge_sparks" ->
                    drawValleyReactorScene(w, topY, botY, frameH, p, phase, fastPhase, accent, secondary)
                "ridge_ascent", "orbital_dawn" ->
                    drawRidgeAscentScene(w, topY, botY, frameH, p, phase, fastPhase, accent, secondary)
                "river_bend_dawn", "tide_reflections" ->
                    drawRiverBendDawnScene(w, topY, botY, frameH, p, phase, fastPhase, accent, secondary)
                "shattered_sky_grid", "cosmic_horizon" ->
                    drawShatteredSkyGridScene(w, topY, botY, frameH, p, phase, fastPhase, accent, secondary)
                else ->
                    drawBlueRidgeFirefliesScene(w, topY, botY, frameH, p, phase, fastPhase, accent, secondary)
            }

            // Organic VHS bottom head-switching scan-jitter (confined strictly to lower 6% of active image)
            if (!isPaused && !disableFlashes) {
                val headZoneTop = botY - frameH * 0.055f
                for (band in 0..3) {
                    val y = headZoneTop + band * (frameH * 0.013f)
                    val jitter = sin((fastPhase * 2f * PI * (band + 2) + phase * 9f).toDouble()).toFloat()
                    val segStart = w * (0.06f + ((band * 23 + (fastPhase * 100).toInt()) % 55) / 100f)
                    val segLen = w * (0.12f + abs(jitter) * 0.18f)
                    drawLine(
                        color = accent.copy(alpha = 0.07f),
                        start = Offset(segStart, y),
                        end = Offset((segStart + segLen).coerceAtMost(w), y),
                        strokeWidth = 1f
                    )
                }
            }
        }

        // Top & bottom 2.35:1 CinemaScope letterbox mattes
        drawRect(Color(0xFF040507), topLeft = Offset(0f, 0f), size = Size(w, matteH))
        drawRect(Color(0xFF040507), topLeft = Offset(0f, botY), size = Size(w, matteH))
        drawLine(accent.copy(alpha = 0.15f), Offset(0f, topY), Offset(w, topY), strokeWidth = 1f)
        drawLine(accent.copy(alpha = 0.15f), Offset(0f, botY), Offset(w, botY), strokeWidth = 1f)

        // Audio-reactive phosphor trace tucked inside the lower CinemaScope matte
        drawLowerMatteWaveform(
            w = w,
            centerY = botY + matteH * 0.52f,
            ampH = matteH * (if (isTheaterMode) 0.20f else 0.30f),
            isPaused = isPaused,
            audioLevel = audioLevel,
            isTheaterMode = isTheaterMode,
            phase = phase,
            fastPhase = fastPhase,
            accent = accent
        )
    }
}

private fun actIntensity(progress: Float): Float = when {
    progress < 0.25f -> 0.38f + (progress / 0.25f) * 0.27f
    progress < 0.65f -> 0.65f + ((progress - 0.25f) / 0.40f) * 0.20f
    progress < 0.90f -> 0.85f + sin(((progress - 0.65f) / 0.25f) * PI).toFloat() * 0.15f
    else -> 0.85f - ((progress - 0.90f) / 0.10f) * 0.38f
}.coerceIn(0.22f, 1f)

/** Film 01 · Unpayable Debt: Burnt-amber Appalachian dusk hollow, rim-lit lattice towers, & cyan carrier tails. */
private fun DrawScope.drawHollowSignalScene(
    w: Float,
    topY: Float,
    botY: Float,
    frameH: Float,
    progress: Float,
    phase: Float,
    fastPhase: Float,
    accent: Color,
    secondary: Color
) {
    val duskShift = (progress * 0.68f).coerceIn(0f, 0.68f)
    val intensity = actIntensity(progress)
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0B0E1D),
                Color(0xFF281A2E),
                secondary.copy(alpha = 0.92f - duskShift * 0.22f),
                accent.copy(alpha = (0.50f - duskShift * 0.18f).coerceAtLeast(0.18f)),
                Color(0xFF0B090C)
            ),
            startY = topY,
            endY = botY
        ),
        topLeft = Offset(0f, topY),
        size = Size(w, frameH)
    )

    // Fading Appalachian sun sinking into the mountain notch
    val sunCenter = Offset(w * 0.64f, topY + frameH * (0.38f + duskShift * 0.18f))
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFFFFE0A3).copy(alpha = 0.52f - duskShift * 0.18f), accent.copy(alpha = 0.26f), Color.Transparent),
            center = sunCenter,
            radius = frameH * 0.42f
        ),
        radius = frameH * 0.42f,
        center = sunCenter
    )
    drawStarMotes(w, topY, frameH * 0.36f, phase, Color(0xFFFFE8C8), 0.22f + duskShift * 0.72f, count = 18)

    // Four receding Blue Ridge mountain crests + warm valley haze
    drawRidgeSilhouette(w, topY + frameH * 0.47f, botY, frameH * 0.08f, seed = 0.7f, color = Color(0xFF2A1F33))
    drawMistBand(w, topY + frameH * 0.53f, frameH * 0.08f, phase, accent.copy(alpha = 0.16f))
    drawRidgeSilhouette(w, topY + frameH * 0.59f, botY, frameH * 0.10f, seed = 2.4f, color = Color(0xFF1C1624))
    drawMistBand(w, topY + frameH * 0.67f, frameH * 0.09f, 1f - phase, Color(0xFFE0B89C).copy(alpha = 0.11f))
    drawRidgeSilhouette(w, topY + frameH * 0.74f, botY, frameH * 0.08f, seed = 4.1f, color = Color(0xFF100E16))
    drawRidgeSilhouette(w, topY + frameH * 0.85f, botY, frameH * 0.05f, seed = 5.8f, color = Color(0xFF07070B))

    // Winding hollow creek-road & glowing homestead porch lanterns nestled in the valley
    val porchSpots = listOf(0.28f to 0.76f, 0.37f to 0.79f, 0.49f to 0.77f, 0.58f to 0.74f, 0.67f to 0.78f)
    porchSpots.forEachIndexed { idx, (lx, ly) ->
        val flicker = 0.70f + 0.30f * sin((fastPhase * 2f * PI + idx * 1.5).toDouble()).toFloat()
        val pos = Offset(w * lx, topY + frameH * ly)
        drawGlowPoint(pos, Color(0xFFFFC46B), coreRadius = 1.9f, haloRadius = 11f, alpha = 0.72f * flicker)
    }

    // Rim-lit steel lattice transmission towers so struts pop clearly against dark ridges
    val towers = listOf(
        Triple(w * 0.17f, topY + frameH * 0.38f, frameH * 0.50f),
        Triple(w * 0.45f, topY + frameH * 0.48f, frameH * 0.38f),
        Triple(w * 0.76f, topY + frameH * 0.56f, frameH * 0.30f)
    )
    val strutDark = Color(0xFF18141E)
    val strutRim = accent.copy(alpha = 0.34f)
    towers.forEach { (tx, ty, th) ->
        val spread = th * 0.13f
        // Main A-frame legs + dusk rim highlight + lattice X-bracing
        drawLine(strutDark, Offset(tx, ty), Offset(tx - spread, ty + th), strokeWidth = 2.6f)
        drawLine(strutDark, Offset(tx, ty), Offset(tx + spread, ty + th), strokeWidth = 2.6f)
        drawLine(strutRim, Offset(tx + 0.8f, ty), Offset(tx + spread + 0.8f, ty + th), strokeWidth = 1.1f)
        for (tier in 1..4) {
            val f0 = (tier - 1) / 4f
            val f1 = tier / 4f
            val y0 = ty + th * f0
            val y1 = ty + th * f1
            val s0 = spread * f0
            val s1 = spread * f1
            drawLine(strutRim, Offset(tx - s0, y0), Offset(tx + s1, y1), strokeWidth = 0.9f)
            drawLine(strutDark, Offset(tx + s0, y0), Offset(tx - s1, y1), strokeWidth = 0.9f)
        }
        // Double crossarms + insulators
        for (armFrac in listOf(0.14f, 0.27f)) {
            val ay = ty + th * armFrac
            val aw = th * (if (armFrac < 0.2f) 0.19f else 0.14f)
            drawLine(strutDark, Offset(tx - aw, ay), Offset(tx + aw, ay), strokeWidth = 2.2f)
            drawLine(strutRim, Offset(tx - aw, ay - 0.8f), Offset(tx + aw, ay - 0.8f), strokeWidth = 1.0f)
        }
        val blink = if (sin((phase * 4f * PI + tx).toDouble()) > 0.0) 0.92f else 0.25f
        drawGlowPoint(Offset(tx, ty), Color(0xFFFF5247), coreRadius = 2.0f, haloRadius = 9f, alpha = blink)
    }

    // Dual sagging catenary lines + blooming cyan telemetry packets with fading comet tails
    val cyanSignal = Color(0xFF7FE6FF)
    for (seg in 0 until towers.lastIndex) {
        val (x1, y1, h1) = towers[seg]
        val (x2, y2, h2) = towers[seg + 1]
        for (armIdx in 0..1) {
            val armFrac = if (armIdx == 0) 0.14f else 0.27f
            val side = if (armIdx == 0) -1f else 1f
            val p1 = Offset(x1 + side * h1 * 0.14f, y1 + h1 * armFrac)
            val p2 = Offset(x2 + side * h2 * 0.14f, y2 + h2 * armFrac)
            val sag = Offset((p1.x + p2.x) * 0.5f, maxOf(p1.y, p2.y) + frameH * 0.052f)
            val wire = Path().apply {
                moveTo(p1.x, p1.y)
                quadraticTo(sag.x, sag.y, p2.x, p2.y)
            }
            drawPath(wire, Color(0xFF393040).copy(alpha = 0.72f), style = Stroke(width = 1.2f))

            val headT = (fastPhase + seg * 0.42f + armIdx * 0.27f) % 1f
            for (tail in 0..4) {
                val t = (headT - tail * 0.024f).coerceIn(0f, 1f)
                val inv = 1f - t
                val px = inv * inv * p1.x + 2f * inv * t * sag.x + t * t * p2.x
                val py = inv * inv * p1.y + 2f * inv * t * sag.y + t * t * p2.y
                val fade = (1f - tail * 0.21f) * intensity
                if (tail == 0) {
                    drawGlowPoint(Offset(px, py), cyanSignal, coreRadius = 2.4f, haloRadius = 11f, alpha = 0.88f * fade)
                } else {
                    drawCircle(cyanSignal.copy(alpha = 0.36f * fade), radius = (2.1f - tail * 0.3f).coerceAtLeast(0.8f), center = Offset(px, py))
                }
            }
        }
    }
}

/** Film 02 · Memories of Another Life: Crisp upper stars, low-meadow glowing fireflies, organic white oak & holographic echoes. */
private fun DrawScope.drawBlueRidgeFirefliesScene(
    w: Float,
    topY: Float,
    botY: Float,
    frameH: Float,
    progress: Float,
    phase: Float,
    fastPhase: Float,
    accent: Color,
    secondary: Color
) {
    val intensity = actIntensity(progress)
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF060C18), secondary, Color(0xFF1A3A4A), Color(0xFF070D12)),
            startY = topY,
            endY = botY
        ),
        topLeft = Offset(0f, topY),
        size = Size(w, frameH)
    )
    // Upper sky only: crisp tiny stars so they never confuse with low-meadow fireflies
    drawStarMotes(w, topY, frameH * 0.32f, phase, Color(0xFFD8F4FF), 0.62f, count = 24, maxRadius = 1.4f)

    // Soft moonlit Blue Ridge mountain layers & drifting valley mist
    drawRidgeSilhouette(w, topY + frameH * 0.50f, botY, frameH * 0.08f, seed = 3.1f, color = Color(0xFF152A3A))
    drawMistBand(w, topY + frameH * 0.57f, frameH * 0.10f, phase, accent.copy(alpha = 0.17f))
    drawRidgeSilhouette(w, topY + frameH * 0.63f, botY, frameH * 0.07f, seed = 5.0f, color = Color(0xFF0E1D28))

    // Rolling Virginia meadow hillcrest
    val hillYAt: (Float) -> Float = { xFrac ->
        topY + frameH * (0.74f - 0.09f * sin((xFrac * PI * 0.92 + 0.18).toDouble()).toFloat())
    }
    val hillPath = Path().apply {
        moveTo(0f, botY)
        for (s in 0..24) {
            val f = s / 24f
            lineTo(w * f, hillYAt(f))
        }
        lineTo(w, botY)
        close()
    }
    drawPath(hillPath, Color(0xFF071017))

    // Split-rail pasture fence tracing the meadow crest
    for (p in 0..7) {
        val fx = 0.08f + p * 0.032f
        val px = w * fx
        val py = hillYAt(fx)
        drawLine(Color(0xFF142430), Offset(px, py + 2f), Offset(px, py - frameH * 0.038f), strokeWidth = 1.5f)
        if (p < 7) {
            val nx = w * (fx + 0.032f)
            val ny = hillYAt(fx + 0.032f)
            drawLine(Color(0xFF172B38), Offset(px, py - frameH * 0.028f), Offset(nx, ny - frameH * 0.028f), strokeWidth = 1.1f)
            drawLine(Color(0xFF172B38), Offset(px, py - frameH * 0.015f), Offset(nx, ny - frameH * 0.015f), strokeWidth = 1.1f)
        }
    }

    // Old clapboard homestead + covered front porch & warm window halo
    val houseX = w * 0.33f
    val houseW = w * 0.12f
    val houseH = frameH * 0.105f
    val houseBaseY = hillYAt(0.38f) + 3f
    val houseTopY = houseBaseY - houseH
    val housePath = Path().apply {
        moveTo(houseX, houseBaseY)
        lineTo(houseX, houseTopY + houseH * 0.38f)
        lineTo(houseX + houseW * 0.46f, houseTopY)
        lineTo(houseX + houseW * 0.92f, houseTopY + houseH * 0.38f)
        lineTo(houseX + houseW * 1.12f, houseTopY + houseH * 0.46f) // Porch overhang
        lineTo(houseX + houseW * 1.12f, houseTopY + houseH * 0.50f)
        lineTo(houseX + houseW * 0.92f, houseTopY + houseH * 0.50f)
        lineTo(houseX + houseW * 0.92f, houseBaseY)
        close()
    }
    drawPath(housePath, Color(0xFF060B11))
    drawLine(Color(0xFF0D1A24), Offset(houseX + houseW * 1.09f, houseTopY + houseH * 0.50f), Offset(houseX + houseW * 1.09f, houseBaseY), strokeWidth = 1.6f)
    val winCenter = Offset(houseX + houseW * 0.46f, houseTopY + houseH * 0.62f)
    drawGlowPoint(winCenter, Color(0xFFFFD180), coreRadius = 2f, haloRadius = 16f, alpha = 0.45f)
    drawRect(
        Color(0xFFFFD98E).copy(alpha = 0.82f),
        topLeft = Offset(winCenter.x - houseW * 0.11f, winCenter.y - houseH * 0.13f),
        size = Size(houseW * 0.22f, houseH * 0.26f)
    )

    // Organic multi-limb Blue Ridge white oak silhouette (tapered trunk + irregular bough clusters)
    val oakX = w * 0.60f
    val oakBaseY = hillYAt(0.60f) + 4f
    val trunkH = frameH * 0.17f
    val trunkPath = Path().apply {
        moveTo(oakX - w * 0.011f, oakBaseY)
        quadraticTo(oakX - w * 0.005f, oakBaseY - trunkH * 0.5f, oakX - w * 0.004f, oakBaseY - trunkH)
        lineTo(oakX + w * 0.005f, oakBaseY - trunkH)
        quadraticTo(oakX + w * 0.006f, oakBaseY - trunkH * 0.5f, oakX + w * 0.013f, oakBaseY)
        close()
    }
    drawPath(trunkPath, Color(0xFF060B11))
    val limbs = listOf(
        Offset(oakX - w * 0.048f, oakBaseY - trunkH * 0.96f) to 0.056f,
        Offset(oakX - w * 0.024f, oakBaseY - trunkH * 1.18f) to 0.064f,
        Offset(oakX + w * 0.010f, oakBaseY - trunkH * 1.24f) to 0.068f,
        Offset(oakX + w * 0.044f, oakBaseY - trunkH * 1.04f) to 0.058f,
        Offset(oakX + w * 0.062f, oakBaseY - trunkH * 0.86f) to 0.042f,
        Offset(oakX - w * 0.064f, oakBaseY - trunkH * 0.82f) to 0.040f
    )
    limbs.forEach { (center, rFrac) ->
        drawLine(Color(0xFF060B11), Offset(oakX, oakBaseY - trunkH * 0.72f), center, strokeWidth = 2.6f)
        // Moonlight rim behind canopy cluster
        drawCircle(accent.copy(alpha = 0.09f), radius = frameH * (rFrac + 0.008f), center = Offset(center.x, center.y - 1.5f))
        drawCircle(Color(0xFF071019), radius = frameH * rFrac, center = center)
    }

    // Low-meadow golden fireflies + holographic sci-fi memory rings & vertical phase filaments (present from 0:00!)
    for (i in 0 until 18) {
        val fx = ((i * 61f + sin((phase * 2f * PI + i * 1.3).toDouble()).toFloat() * 18f) % w + w) % w
        val meadowDrift = ((i * 23f + phase * frameH * 0.24f) % (frameH * 0.30f))
        val fy = botY - frameH * 0.05f - meadowDrift
        val pulse = 0.30f + 0.70f * abs(sin((fastPhase * PI + i * 0.85).toDouble()).toFloat())
        val isMemoryEcho = (i % 4 == 0) || (progress > 0.35f && i % 3 == 0)
        if (isMemoryEcho) {
            val echoY = fy - progress * frameH * 0.14f
            drawLine(
                brush = Brush.verticalGradient(
                    listOf(Color.Transparent, accent.copy(alpha = 0.34f * pulse * intensity), Color.Transparent),
                    startY = echoY - 18f,
                    endY = echoY + 18f
                ),
                start = Offset(fx, echoY - 18f),
                end = Offset(fx, echoY + 18f),
                strokeWidth = 1.2f
            )
            drawCircle(
                color = accent.copy(alpha = 0.50f * pulse * intensity),
                radius = 5f + pulse * 4.5f,
                center = Offset(fx, echoY),
                style = Stroke(width = 1.1f)
            )
            drawGlowPoint(Offset(fx, echoY), accent, coreRadius = 1.7f, haloRadius = 9f, alpha = 0.85f * pulse)
        } else {
            drawGlowPoint(Offset(fx, fy), Color(0xFFFFD97D), coreRadius = 1.8f, haloRadius = 10f, alpha = 0.82f * pulse)
        }
    }
}

/** Film 03 · Showdown in the Rain: Mountain crossroads, sodium streetlamp vs. hovering sci-fi interceptor high beams. */
private fun DrawScope.drawCrossroadsRainScene(
    w: Float,
    topY: Float,
    botY: Float,
    frameH: Float,
    progress: Float,
    phase: Float,
    fastPhase: Float,
    disableFlashes: Boolean,
    accent: Color,
    secondary: Color
) {
    val stormLoad = if (progress > 0.88f) 1f - ((progress - 0.88f) / 0.12f) * 0.50f else (0.58f + actIntensity(progress) * 0.42f)
    val roadY = topY + frameH * 0.65f
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF050912), secondary, Color(0xFF132033), Color(0xFF070B11)),
            startY = topY,
            endY = botY
        ),
        topLeft = Offset(0f, topY),
        size = Size(w, frameH)
    )

    if (!disableFlashes && progress in 0.20f..0.88f && fastPhase in 0.84f..0.88f) {
        drawRect(
            Color(0xFFD6ECFF).copy(alpha = 0.16f * stormLoad),
            topLeft = Offset(0f, topY),
            size = Size(w, roadY - topY)
        )
    }

    // Layered stormy Blue Ridge gap & organic pine slopes
    drawRidgeSilhouette(w, topY + frameH * 0.44f, roadY + 4f, frameH * 0.11f, seed = 5.4f, color = Color(0xFF0E1828))
    drawMistBand(w, topY + frameH * 0.54f, frameH * 0.10f, phase, accent.copy(alpha = 0.14f))
    drawLayeredConiferSlope(
        startX = 0f,
        endX = w * 0.45f,
        startBaseY = roadY - frameH * 0.06f,
        endBaseY = roadY + 2f,
        bottomY = roadY + 4f,
        maxTreeH = frameH * 0.16f,
        count = 16,
        seed = 2,
        color = Color(0xFF070F1A)
    )
    drawLayeredConiferSlope(
        startX = w * 0.55f,
        endX = w,
        startBaseY = roadY + 2f,
        endBaseY = roadY - frameH * 0.07f,
        bottomY = roadY + 4f,
        maxTreeH = frameH * 0.16f,
        count = 16,
        seed = 9,
        color = Color(0xFF070F1A)
    )

    // Rain-slick crossroads asphalt
    drawRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF0A1018), Color(0xFF06090E)), startY = roadY, endY = botY),
        topLeft = Offset(0f, roadY),
        size = Size(w, botY - roadY)
    )

    // Left Cobra-head sodium streetlamp + overhead utility cable + lone rain-slicker silhouette
    val lampX = w * 0.21f
    val lampTopY = topY + frameH * 0.30f
    val poleRightX = w * 0.87f
    val poleRightTopY = topY + frameH * 0.36f
    drawLine(Color(0xFF1A2433), Offset(lampX, roadY), Offset(lampX, lampTopY), strokeWidth = 2.8f)
    drawLine(Color(0xFF1A2433), Offset(lampX, lampTopY + 3f), Offset(lampX + w * 0.06f, lampTopY), strokeWidth = 2.2f)
    drawLine(Color(0xFF161F2C), Offset(poleRightX, roadY), Offset(poleRightX, poleRightTopY), strokeWidth = 2.4f)
    val cable = Path().apply {
        moveTo(lampX, lampTopY + 6f)
        quadraticTo(w * 0.54f, topY + frameH * 0.41f, poleRightX, poleRightTopY + 4f)
    }
    drawPath(cable, Color(0xFF1D293A), style = Stroke(width = 1.1f))

    val sodium = Color(0xFFFFB75E)
    val lampHead = Offset(lampX + w * 0.06f, lampTopY + 2f)
    val sodiumCone = Path().apply {
        moveTo(lampHead.x - 4f, lampHead.y)
        lineTo(lampHead.x + 4f, lampHead.y)
        lineTo(lampX + w * 0.19f, roadY + frameH * 0.06f)
        lineTo(lampX - w * 0.07f, roadY + frameH * 0.06f)
        close()
    }
    drawPath(
        sodiumCone,
        brush = Brush.verticalGradient(
            listOf(sodium.copy(alpha = 0.30f), sodium.copy(alpha = 0.08f), Color.Transparent),
            startY = lampHead.y,
            endY = roadY + frameH * 0.06f
        )
    )
    drawGlowPoint(lampHead, sodium, coreRadius = 2.8f, haloRadius = 18f, alpha = 0.92f)

    // Hovering sci-fi interceptor craft on the right + twin intense cyan-white high-beam cones
    val craftX = w * 0.75f
    val hoverBob = sin((phase * 4f * PI).toDouble()).toFloat() * 2.5f
    val craftY = roadY - frameH * 0.032f + hoverBob

    val beamOrigin = Offset(craftX - w * 0.052f, craftY + 1f)
    val beamCone = Path().apply {
        moveTo(beamOrigin.x, beamOrigin.y)
        lineTo(w * 0.23f, roadY - frameH * 0.055f)
        lineTo(w * 0.27f, botY)
        lineTo(beamOrigin.x + w * 0.04f, botY)
        close()
    }
    drawPath(
        beamCone,
        brush = Brush.horizontalGradient(
            listOf(Color.Transparent, accent.copy(alpha = 0.17f + 0.10f * stormLoad), accent.copy(alpha = 0.36f))
        )
    )

    // Repulsor hover-glow pool on the wet road beneath the interceptor
    drawOval(
        color = accent.copy(alpha = 0.24f),
        topLeft = Offset(craftX - w * 0.04f, roadY + 2f),
        size = Size(w * 0.18f, frameH * 0.045f)
    )

    val craftHull = Path().apply {
        moveTo(craftX - w * 0.058f, craftY + 2f)
        lineTo(craftX - w * 0.015f, craftY - frameH * 0.068f)
        lineTo(craftX + w * 0.085f, craftY - frameH * 0.072f)
        lineTo(craftX + w * 0.145f, craftY - frameH * 0.020f)
        lineTo(craftX + w * 0.132f, craftY + 4f)
        close()
    }
    drawPath(craftHull, Color(0xFF060A11))
    // Wet sky/lightning metallic rim along top canopy & nose of the interceptor
    drawLine(
        color = accent.copy(alpha = 0.62f),
        start = Offset(craftX - w * 0.056f, craftY + 1f),
        end = Offset(craftX - w * 0.015f, craftY - frameH * 0.068f),
        strokeWidth = 1.3f
    )
    drawLine(
        color = Color(0xFFB8E2FF).copy(alpha = 0.50f),
        start = Offset(craftX - w * 0.015f, craftY - frameH * 0.068f),
        end = Offset(craftX + w * 0.085f, craftY - frameH * 0.072f),
        strokeWidth = 1.3f
    )
    // Red interceptor cockpit visor slit + glowing underside repulsor pads
    drawLine(
        color = Color(0xFFFF5E6B).copy(alpha = 0.82f),
        start = Offset(craftX - w * 0.022f, craftY - frameH * 0.036f),
        end = Offset(craftX + w * 0.014f, craftY - frameH * 0.038f),
        strokeWidth = 1.6f
    )
    drawLine(accent.copy(alpha = 0.78f), Offset(craftX - w * 0.025f, craftY + 5.5f), Offset(craftX + w * 0.025f, craftY + 5.5f), strokeWidth = 2.2f)
    drawLine(accent.copy(alpha = 0.72f), Offset(craftX + w * 0.060f, craftY + 5.5f), Offset(craftX + w * 0.115f, craftY + 5.5f), strokeWidth = 2.2f)

    drawGlowPoint(beamOrigin, Color(0xFFE8FAFF), coreRadius = 2.9f, haloRadius = 15f, alpha = 0.96f)
    drawGlowPoint(Offset(beamOrigin.x + w * 0.026f, beamOrigin.y + 1f), Color(0xFFE8FAFF), coreRadius = 2.4f, haloRadius = 12f, alpha = 0.90f)

    // Lone rain-slicker figure standing inside the sodium pool, silhouetted against the high beams
    val figX = w * 0.285f
    val figFootY = roadY + frameH * 0.055f
    val figH = frameH * 0.165f
    // Subtle dark shadow cast to the left on wet blacktop
    drawOval(
        color = Color(0xAA020408),
        topLeft = Offset(figX - figH * 0.36f, figFootY - 3f),
        size = Size(figH * 0.62f, 6f)
    )
    val headCenter = Offset(figX, figFootY - figH * 0.88f)
    drawCircle(Color(0xFF04060A), radius = figH * 0.12f, center = headCenter)
    // Hat brim
    drawLine(
        color = Color(0xFF04060A),
        start = Offset(figX - figH * 0.22f, headCenter.y - figH * 0.02f),
        end = Offset(figX + figH * 0.22f, headCenter.y - figH * 0.02f),
        strokeWidth = 2.0f
    )
    val coat = Path().apply {
        moveTo(figX - figH * 0.19f, figFootY - figH * 0.74f)
        lineTo(figX + figH * 0.17f, figFootY - figH * 0.74f)
        lineTo(figX + figH * 0.26f, figFootY - figH * 0.22f)
        lineTo(figX - figH * 0.23f, figFootY - figH * 0.22f)
        close()
    }
    drawPath(coat, Color(0xFF04060A))
    drawLine(Color(0xFF04060A), Offset(figX - figH * 0.08f, figFootY - figH * 0.24f), Offset(figX - figH * 0.10f, figFootY), strokeWidth = 2.3f)
    drawLine(Color(0xFF04060A), Offset(figX + figH * 0.08f, figFootY - figH * 0.24f), Offset(figX + figH * 0.11f, figFootY), strokeWidth = 2.3f)
    // Warm sodium rim-light on left shoulder/hat & cool high-beam catch-light on right coat edge
    drawLine(
        color = sodium.copy(alpha = 0.74f),
        start = Offset(figX - figH * 0.19f, figFootY - figH * 0.74f),
        end = Offset(figX - figH * 0.23f, figFootY - figH * 0.23f),
        strokeWidth = 1.25f
    )
    drawLine(
        color = sodium.copy(alpha = 0.70f),
        start = Offset(figX - figH * 0.21f, headCenter.y - figH * 0.03f),
        end = Offset(figX + figH * 0.02f, headCenter.y - figH * 0.05f),
        strokeWidth = 1.15f
    )
    drawLine(
        color = Color(0xFFD8F6FF).copy(alpha = 0.80f),
        start = Offset(figX + figH * 0.17f, figFootY - figH * 0.74f),
        end = Offset(figX + figH * 0.26f, figFootY - figH * 0.23f),
        strokeWidth = 1.3f
    )

    // Wet pavement glare streaks & raindrop puddle ripples
    for (r in 0..8) {
        val ry = roadY + (botY - roadY) * (0.14f + r * 0.095f)
        val jitter = sin((fastPhase * 2f * PI + r).toDouble()).toFloat() * 7f
        drawLine(sodium.copy(alpha = 0.26f), Offset(lampX + jitter, ry), Offset(lampX + w * 0.11f + jitter, ry), strokeWidth = 1.8f)
        drawLine(accent.copy(alpha = 0.30f), Offset(w * 0.62f - jitter, ry), Offset(w * 0.79f - jitter, ry), strokeWidth = 1.8f)
        if (r % 2 == 0) {
            val rippleR = 4f + ((fastPhase + r * 0.23f) % 1f) * 14f
            val rippleAlpha = (1f - ((fastPhase + r * 0.23f) % 1f)) * 0.24f
            drawOval(
                color = Color(0xFFC8E8FF).copy(alpha = rippleAlpha),
                topLeft = Offset(w * (0.36f + r * 0.045f) - rippleR, ry - rippleR * 0.25f),
                size = Size(rippleR * 2f, rippleR * 0.5f),
                style = Stroke(width = 1f)
            )
        }
    }

    // Driving mountain rain sheets
    val dropCount = (38 * stormLoad).toInt().coerceAtLeast(14)
    for (i in 0 until dropCount) {
        val rx = ((i * 47f + phase * w * 1.8f) % (w + 60f)) - 30f
        val ry = topY + ((i * 61f + fastPhase * frameH * 2.4f) % (frameH + 30f)) - 15f
        drawLine(
            color = Color(0xFFC4E8FF).copy(alpha = 0.28f * stormLoad),
            start = Offset(rx, ry),
            end = Offset(rx - 9f, ry + 24f),
            strokeWidth = 1.15f
        )
    }
}

/** Film 04 · The Road at Night: Asymmetric Blue Ridge Parkway cut, organic conifers, connected W-beam guardrail & glowing sky rift. */
private fun DrawScope.drawMountainHighwayScene(
    w: Float,
    topY: Float,
    botY: Float,
    frameH: Float,
    progress: Float,
    phase: Float,
    fastPhase: Float,
    accent: Color,
    secondary: Color
) {
    val dawnGlow = ((progress - 0.72f) / 0.28f).coerceIn(0f, 1f)
    val intensity = actIntensity(progress)
    val horizonY = topY + frameH * 0.56f
    drawRect(
        brush = Brush.verticalGradient(
            listOf(
                Color(0xFF040610),
                secondary,
                accent.copy(alpha = 0.22f + dawnGlow * 0.24f),
                Color(0xFF07090F)
            ),
            startY = topY,
            endY = botY
        ),
        topLeft = Offset(0f, topY),
        size = Size(w, frameH)
    )
    drawStarMotes(w, topY, frameH * 0.40f, phase, Color.White, 0.62f * (1f - dawnGlow * 0.45f), count = 22)

    // Multi-layered phosphor bloom on the anomalous sci-fi orbital sky-streak over the Blue Ridge
    val arcPath = Path().apply {
        moveTo(w * 0.14f, topY + frameH * 0.40f)
        quadraticTo(w * 0.54f, topY + frameH * 0.13f, w * 0.90f, topY + frameH * 0.34f)
    }
    drawPath(arcPath, accent.copy(alpha = 0.12f + 0.10f * intensity), style = Stroke(width = 11f, cap = StrokeCap.Round))
    drawPath(arcPath, accent.copy(alpha = 0.26f + 0.16f * intensity), style = Stroke(width = 4.5f, cap = StrokeCap.Round))
    drawPath(arcPath, Color(0xFFFFD8EC).copy(alpha = 0.62f + 0.22f * intensity), style = Stroke(width = 1.6f, cap = StrokeCap.Round))

    // Distant Blue Ridge mountain layers & silver valley mist in the right-side overlook
    drawRidgeSilhouette(w, topY + frameH * 0.46f, botY, frameH * 0.09f, seed = 7.2f, color = Color(0xFF141830))
    drawMistBand(w, horizonY + frameH * 0.02f, frameH * 0.10f, phase, Color(0xFFB8CEEE).copy(alpha = 0.16f))
    drawRidgeSilhouette(w, horizonY + frameH * 0.08f, botY, frameH * 0.07f, seed = 3.9f, color = Color(0xFF0A0F1D))

    val vanishX = w * (0.50f + 0.038f * sin((phase * 2f * PI).toDouble()).toFloat())

    // Asymmetric mountain cut: steep rising wooded mountain slope on the LEFT, valley drop-off on the RIGHT
    val leftCutSlope = Path().apply {
        moveTo(0f, botY)
        lineTo(0f, topY + frameH * 0.36f)
        quadraticTo(w * 0.22f, topY + frameH * 0.45f, vanishX - w * 0.035f, horizonY + 2f)
        lineTo(w * 0.10f, botY)
        close()
    }
    drawPath(leftCutSlope, Color(0xFF070C15))
    drawLayeredConiferSlope(
        startX = 0f,
        endX = vanishX - w * 0.04f,
        startBaseY = topY + frameH * 0.39f,
        endBaseY = horizonY + 2f,
        bottomY = botY,
        maxTreeH = frameH * 0.19f,
        count = 17,
        seed = 4,
        color = Color(0xFF050910)
    )

    // Right shoulder drop-off verge + smaller distant ridge pines
    val rightShoulder = Path().apply {
        moveTo(vanishX + w * 0.035f, horizonY)
        lineTo(w, horizonY + frameH * 0.08f)
        lineTo(w, botY)
        lineTo(w * 0.88f, botY)
        close()
    }
    drawPath(rightShoulder, Color(0xFF070B13))
    drawLayeredConiferSlope(
        startX = vanishX + w * 0.06f,
        endX = w,
        startBaseY = horizonY + 3f,
        endBaseY = horizonY + frameH * 0.07f,
        bottomY = horizonY + frameH * 0.14f,
        maxTreeH = frameH * 0.11f,
        count = 12,
        seed = 11,
        color = Color(0xFF080F1B)
    )

    // Winding two-lane Blue Ridge blacktop
    val roadLeftTop = vanishX - w * 0.036f
    val roadRightTop = vanishX + w * 0.036f
    val roadLeftBot = w * 0.09f
    val roadRightBot = w * 0.89f
    val roadSurface = Path().apply {
        moveTo(roadLeftTop, horizonY)
        lineTo(roadRightTop, horizonY)
        lineTo(roadRightBot, botY)
        lineTo(roadLeftBot, botY)
        close()
    }
    drawPath(
        roadSurface,
        brush = Brush.verticalGradient(listOf(Color(0xFF0E131D), Color(0xFF090C13)), startY = horizonY, endY = botY)
    )

    // Twin warm headlight cones sweeping the mountain asphalt
    for (coneOffset in listOf(-0.10f, 0.10f)) {
        val cone = Path().apply {
            moveTo(w * (0.50f + coneOffset * 1.4f), botY)
            lineTo(vanishX + w * (coneOffset * 0.22f - 0.018f), horizonY + frameH * 0.02f)
            lineTo(vanishX + w * (coneOffset * 0.22f + 0.018f), horizonY + frameH * 0.02f)
            lineTo(w * (0.50f + coneOffset * 2.1f), botY)
            close()
        }
        drawPath(
            cone,
            brush = Brush.verticalGradient(
                listOf(Color.Transparent, Color(0xFFFFE4B5).copy(alpha = 0.09f), Color(0xFFFFE4B5).copy(alpha = 0.18f)),
                startY = horizonY,
                endY = botY
            )
        )
    }

    // White shoulder fog lines
    drawLine(Color.White.copy(alpha = 0.30f), Offset(roadLeftTop + 2f, horizonY), Offset(roadLeftBot + w * 0.035f, botY), strokeWidth = 1.5f)
    drawLine(Color.White.copy(alpha = 0.30f), Offset(roadRightTop - 2f, horizonY), Offset(roadRightBot - w * 0.035f, botY), strokeWidth = 1.5f)

    // Continuous connected steel W-beam guardrail along the right-hand valley drop-off!
    val railTopStart = Offset(roadRightTop + 2f, horizonY - frameH * 0.012f)
    val railTopEnd = Offset(roadRightBot + 4f, botY - frameH * 0.072f)
    val railMidEnd = Offset(roadRightBot + 4f, botY - frameH * 0.052f)
    for (seg in 0 until 7) {
        val t0 = ((seg / 7f) + fastPhase) % 1f
        val d0 = t0 * t0
        val y0 = horizonY + (botY - horizonY) * d0
        val gx = (roadRightTop + 2f) + ((roadRightBot + 4f) - (roadRightTop + 2f)) * d0
        val postH = frameH * (0.014f + 0.072f * d0)
        drawLine(Color(0xFF222B3B), Offset(gx, y0), Offset(gx, y0 - postH), strokeWidth = 1.3f + d0 * 2.2f)
    }
    drawLine(Color(0xFF465670), railTopStart, railTopEnd, strokeWidth = 2.4f)
    drawLine(Color(0xFF2A3548), Offset(railTopStart.x, railTopStart.y + 1.5f), railMidEnd, strokeWidth = 1.4f)

    // Glowing guardrail reflectors + double-yellow mountain centerline
    drawLine(Color(0xFFFFC857).copy(alpha = 0.42f), Offset(vanishX - 1.2f, horizonY), Offset(w * 0.49f - 2.2f, botY), strokeWidth = 1.4f)
    for (seg in 0 until 7) {
        val t0 = ((seg / 7f) + fastPhase) % 1f
        val t1 = (t0 + 0.075f).coerceAtMost(1f)
        val d0 = t0 * t0
        val d1 = t1 * t1
        val y0 = horizonY + (botY - horizonY) * d0
        val y1 = horizonY + (botY - horizonY) * d1
        val x0 = vanishX + 1.2f + (w * 0.49f + 2.2f - (vanishX + 1.2f)) * d0
        val x1 = vanishX + 1.2f + (w * 0.49f + 2.2f - (vanishX + 1.2f)) * d1
        drawLine(
            Color(0xFFFFC857).copy(alpha = (0.28f + 0.65f * d0).coerceIn(0f, 0.92f)),
            Offset(x0, y0),
            Offset(x1, y1),
            strokeWidth = 1.2f + d0 * 2.2f
        )

        val rx = railTopStart.x + (railTopEnd.x - railTopStart.x) * d0
        val ry = railTopStart.y + (railTopEnd.y - railTopStart.y) * d0 + 2f * d0
        drawGlowPoint(Offset(rx, ry), accent, coreRadius = 0.9f + d0 * 1.5f, haloRadius = 3f + d0 * 7f, alpha = 0.45f + 0.50f * d0)
    }
}

/** Film 05 · The Black City: Three-plane noir monolith skyline rising out of misty Appalachian foothills. */
private fun DrawScope.drawBlackCityScene(
    w: Float,
    topY: Float,
    botY: Float,
    frameH: Float,
    progress: Float,
    phase: Float,
    fastPhase: Float,
    accent: Color,
    secondary: Color
) {
    val intensity = actIntensity(progress)
    val magenta = Color(0xFFFF5E9E)
    drawRect(
        brush = Brush.verticalGradient(
            listOf(
                Color(0xFF050711),
                Color(0xFF1A1230),
                secondary,
                magenta.copy(alpha = 0.22f * intensity),
                Color(0xFF04070B)
            ),
            startY = topY,
            endY = botY
        ),
        topLeft = Offset(0f, topY),
        size = Size(w, frameH)
    )

    // Sweeping searchlight cones
    for (b in 0..2) {
        val swing = sin((phase * 2f * PI + b * 2.1).toDouble()).toFloat() * w * 0.17f
        val baseX = w * (0.24f + b * 0.26f)
        val cone = Path().apply {
            moveTo(baseX, botY - frameH * 0.22f)
            lineTo(baseX + swing - w * 0.055f, topY)
            lineTo(baseX + swing + w * 0.055f, topY)
            close()
        }
        drawPath(cone, accent.copy(alpha = 0.07f + 0.04f * intensity))
    }

    val transitY = botY - frameH * 0.18f

    // Plane 1: Visible rim-lit Appalachian mountain ridges encircling the Black City basin
    drawRidgeSilhouette(w, topY + frameH * 0.54f, transitY + 4f, frameH * 0.10f, seed = 8.4f, color = Color(0xFF1B1934))

    // Plane 2: Hazy mid-ground towers + vertical cyan transit shafts + spire beacons
    val midTowers = listOf(
        Triple(0.05f, 0.10f, 0.44f),
        Triple(0.18f, 0.09f, 0.58f),
        Triple(0.32f, 0.11f, 0.64f),
        Triple(0.49f, 0.10f, 0.72f),
        Triple(0.64f, 0.11f, 0.60f),
        Triple(0.80f, 0.12f, 0.50f)
    )
    midTowers.forEachIndexed { idx, (xf, wf, hf) ->
        val mx = w * xf
        val mw = w * wf
        val mh = frameH * hf * 0.78f
        val mTop = transitY - mh
        drawRect(Color(0xFF0E1726), topLeft = Offset(mx, mTop), size = Size(mw, mh))
        // Spire antenna + beacon
        val spireX = mx + mw * 0.5f
        drawLine(Color(0xFF1B2B42), Offset(spireX, mTop), Offset(spireX, mTop - frameH * 0.06f), strokeWidth = 1.3f)
        val blink = 0.35f + 0.65f * abs(sin((phase * 3f * PI + idx).toDouble()).toFloat())
        drawGlowPoint(Offset(spireX, mTop - frameH * 0.06f), if (idx % 2 == 0) magenta else accent, 1.4f, 6f, 0.65f * blink)
        // Vertical glowing elevator shaft
        drawLine(
            accent.copy(alpha = 0.22f * intensity),
            Offset(spireX, mTop + 10f),
            Offset(spireX, transitY - 10f),
            strokeWidth = 1.4f
        )
    }

    // Glowing cyan/magenta valley fog separating mid-ground skyline from foreground monoliths
    drawMistBand(w, transitY - frameH * 0.14f, frameH * 0.16f, phase, accent.copy(alpha = 0.14f))

    // Plane 3: Foreground dark architectural monoliths with varied chamfered crowns & window grids
    val fgWidths = floatArrayOf(0.11f, 0.09f, 0.13f, 0.11f, 0.14f, 0.10f, 0.13f, 0.10f, 0.09f)
    val fgHeights = floatArrayOf(0.36f, 0.52f, 0.44f, 0.68f, 0.50f, 0.60f, 0.42f, 0.50f, 0.32f)
    var bx = 0f
    for (i in fgWidths.indices) {
        val bw = w * fgWidths[i]
        val bh = frameH * fgHeights[i] * 0.80f
        val top = transitY - bh
        val towerPath = Path().apply {
            moveTo(bx, transitY)
            when (i % 3) {
                0 -> {
                    // Chamfered slant crown
                    lineTo(bx, top + bh * 0.10f)
                    lineTo(bx + bw * 0.32f, top)
                    lineTo(bx + bw - 3f, top)
                }
                1 -> {
                    // Stepped ziggurat crown
                    lineTo(bx, top + bh * 0.08f)
                    lineTo(bx + bw * 0.18f, top + bh * 0.08f)
                    lineTo(bx + bw * 0.18f, top)
                    lineTo(bx + bw * 0.82f, top)
                    lineTo(bx + bw * 0.82f, top + bh * 0.08f)
                    lineTo(bx + bw - 3f, top + bh * 0.08f)
                }
                else -> {
                    lineTo(bx, top)
                    lineTo(bx + bw - 3f, top)
                }
            }
            lineTo(bx + bw - 3f, transitY)
            close()
        }
        drawPath(towerPath, Color(0xFF05080E))
        // Rim highlight along crown
        drawLine(accent.copy(alpha = 0.38f * intensity), Offset(bx + bw * 0.20f, top + 6f), Offset(bx + bw * 0.76f, top + 6f), strokeWidth = 1.8f)

        for (row in 1..6) {
            val wy = top + 16f + row * (frameH * 0.052f)
            if (wy < transitY - 8f) {
                for (col in 0..2) {
                    if ((i + row + col) % 2 == 0) {
                        val lit = 0.20f + 0.55f * abs(sin((phase * 2f * PI + i * 0.9 + row * 0.6 + col).toDouble()).toFloat())
                        val winColor = if ((row + col) % 3 == 0) magenta else accent
                        drawRect(
                            winColor.copy(alpha = lit * 0.75f * intensity),
                            topLeft = Offset(bx + bw * (0.16f + col * 0.24f), wy),
                            size = Size(bw * 0.15f, 2.0f)
                        )
                    }
                }
            }
        }
        bx += bw
    }

    // Elevated mag-transit viaduct + support piers + streaking illuminated train
    drawRect(Color(0xFF0C1520), topLeft = Offset(0f, transitY), size = Size(w, 4f))
    for (pier in 0..7) {
        val px = w * (0.06f + pier * 0.13f)
        drawRect(Color(0xFF080E16), topLeft = Offset(px, transitY + 4f), size = Size(5f, botY - transitY))
    }
    val trainX = ((fastPhase * w * 1.35f) % (w + 100f)) - 50f
    drawLine(accent.copy(alpha = 0.92f), Offset(trainX, transitY - 2f), Offset(trainX + 42f, transitY - 2f), strokeWidth = 2.8f)
    drawGlowPoint(Offset(trainX + 42f, transitY - 2f), Color.White, coreRadius = 2.0f, haloRadius = 12f, alpha = 0.85f)

    // Rain-slick neon water/avenue reflections below the viaduct
    for (k in 0..9) {
        val ry = transitY + 8f + k * ((botY - transitY - 8f) / 10f)
        val rx = ((k * 89f + phase * 24f) % (w * 0.86f)) + w * 0.04f
        val col = if (k % 3 == 0) magenta else accent
        drawLine(col.copy(alpha = 0.24f), Offset(rx, ry), Offset(rx + w * 0.08f, ry), strokeWidth = 1.5f)
    }
}

/** Film 06 · Refuge: Enclosing pine hollow, detailed timber cabin with porch lantern & woodsmoke, faint orbital arc above. */
private fun DrawScope.drawPineHollowCabinScene(
    w: Float,
    topY: Float,
    botY: Float,
    frameH: Float,
    progress: Float,
    phase: Float,
    fastPhase: Float,
    accent: Color,
    secondary: Color
) {
    val nightCalm = (progress * 0.65f).coerceIn(0f, 0.65f)
    val groundY = topY + frameH * 0.73f
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF060A14), Color(0xFF152234), secondary, Color(0xFF080706)),
            startY = topY,
            endY = botY
        ),
        topLeft = Offset(0f, topY),
        size = Size(w, frameH)
    )
    drawStarMotes(w, topY, frameH * 0.42f, phase, Color(0xFFFFF1D6), 0.45f + nightCalm * 0.45f, count = 22)

    // Subtle sci-fi twist: faint orbital shield lattice thread high in the cold sky above the safe hollow
    val shieldArc = Path().apply {
        moveTo(w * 0.20f, topY + frameH * 0.24f)
        quadraticTo(w * 0.50f, topY + frameH * 0.10f, w * 0.82f, topY + frameH * 0.22f)
    }
    drawPath(shieldArc, Color(0xFF7FE6FF).copy(alpha = 0.14f), style = Stroke(width = 1.2f))

    // Steep protective Blue Ridge hollow walls & layered conifer slopes enclosing the clearing
    drawRidgeSilhouette(w, topY + frameH * 0.46f, groundY + 6f, frameH * 0.13f, seed = 6.1f, color = Color(0xFF101928))
    drawMistBand(w, topY + frameH * 0.60f, frameH * 0.10f, phase, Color(0xFF9EC5E8).copy(alpha = 0.12f))
    drawLayeredConiferSlope(0f, w * 0.46f, topY + frameH * 0.56f, groundY + 2f, groundY + 6f, frameH * 0.24f, 15, 3, Color(0xFF070E17))
    drawLayeredConiferSlope(w * 0.54f, w, groundY + 2f, topY + frameH * 0.54f, groundY + 6f, frameH * 0.24f, 15, 8, Color(0xFF070E17))
    drawRect(Color(0xFF07080A), topLeft = Offset(0f, groundY), size = Size(w, botY - groundY))

    // Detailed mountain cabin with wide eaves, covered front porch post, stone chimney, & warm hearth spill
    val cabX = w * 0.45f
    val cabW = w * 0.23f
    val cabH = frameH * 0.21f
    val cabBaseY = groundY + 2f
    val cabTopY = cabBaseY - cabH
    val windowCenter = Offset(cabX + cabW * 0.44f, cabTopY + cabH * 0.58f)
    val hearthBreath = 0.88f + 0.12f * sin((phase * 4f * PI).toDouble()).toFloat()

    drawCircle(
        brush = Brush.radialGradient(
            listOf(accent.copy(alpha = 0.46f * hearthBreath), accent.copy(alpha = 0.12f), Color.Transparent),
            center = windowCenter,
            radius = frameH * 0.38f
        ),
        radius = frameH * 0.38f,
        center = windowCenter
    )

    // Stone chimney + soft curling woodsmoke plumes
    val chimX = cabX + cabW * 0.72f
    drawRect(Color(0xFF141110), topLeft = Offset(chimX, cabTopY - cabH * 0.06f), size = Size(cabW * 0.10f, cabH * 0.40f))
    for (s in 0..6) {
        val drift = ((phase + s * 0.15f) % 1f)
        val sx = chimX + cabW * 0.05f + sin((drift * 2.5f * PI).toDouble()).toFloat() * 8f + drift * 22f
        val sy = cabTopY - cabH * 0.08f - drift * frameH * 0.22f
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFD2DFEC).copy(alpha = (1f - drift) * 0.16f), Color.Transparent),
                center = Offset(sx, sy),
                radius = 6f + drift * 13f
            ),
            radius = 6f + drift * 13f,
            center = Offset(sx, sy)
        )
    }

    // Cabin walls + overhanging gable roof + left covered porch
    drawRect(Color(0xFF0E0B0A), topLeft = Offset(cabX, cabTopY + cabH * 0.36f), size = Size(cabW * 0.90f, cabH * 0.64f))
    val roof = Path().apply {
        moveTo(cabX - cabW * 0.18f, cabTopY + cabH * 0.44f)
        lineTo(cabX + cabW * 0.45f, cabTopY)
        lineTo(cabX + cabW * 0.98f, cabTopY + cabH * 0.38f)
        lineTo(cabX + cabW * 0.90f, cabTopY + cabH * 0.42f)
        lineTo(cabX + cabW * 0.45f, cabTopY + cabH * 0.08f)
        lineTo(cabX - cabW * 0.14f, cabTopY + cabH * 0.47f)
        close()
    }
    drawPath(roof, Color(0xFF171311))
    // Porch timber post & hanging porch lantern
    val porchPostX = cabX - cabW * 0.11f
    drawLine(Color(0xFF161210), Offset(porchPostX, cabTopY + cabH * 0.45f), Offset(porchPostX, cabBaseY), strokeWidth = 2.0f)
    drawGlowPoint(Offset(porchPostX + cabW * 0.05f, cabTopY + cabH * 0.54f), accent, coreRadius = 1.8f, haloRadius = 11f, alpha = 0.80f * hearthBreath)

    // Multi-pane warm cabin window
    val winW = cabW * 0.24f
    val winH = cabH * 0.26f
    val winLeft = windowCenter.x - winW * 0.5f
    val winTop = windowCenter.y - winH * 0.5f
    drawRect(Color(0xFFFFE09E).copy(alpha = 0.92f * hearthBreath), topLeft = Offset(winLeft, winTop), size = Size(winW, winH))
    drawLine(Color(0xFF1C130C), Offset(windowCenter.x, winTop), Offset(windowCenter.x, winTop + winH), strokeWidth = 1.5f)
    drawLine(Color(0xFF1C130C), Offset(winLeft, windowCenter.y), Offset(winLeft + winW, windowCenter.y), strokeWidth = 1.5f)

    // Warm golden light spill trapezoid across the hollow grass
    val lightSpill = Path().apply {
        moveTo(winLeft - 4f, cabBaseY)
        lineTo(winLeft + winW + 4f, cabBaseY)
        lineTo(windowCenter.x + winW * 1.6f, botY)
        lineTo(windowCenter.x - winW * 1.8f, botY)
        close()
    }
    drawPath(
        lightSpill,
        brush = Brush.verticalGradient(
            listOf(accent.copy(alpha = 0.22f * hearthBreath), Color.Transparent),
            startY = cabBaseY,
            endY = botY
        )
    )

    // Drifting hollow fireflies / hearth sparks
    for (m in 0 until 10) {
        val mx = ((m * 89f + phase * 32f) % w)
        val my = topY + frameH * 0.48f + ((m * 37f - fastPhase * 12f) % (frameH * 0.34f) + frameH * 0.34f) % (frameH * 0.34f)
        drawGlowPoint(Offset(mx, my), accent, coreRadius = 1.4f, haloRadius = 7f, alpha = 0.55f)
    }
}

/** Film 07 · Reclamation: River-gorge Warren truss steel trestle & twin sci-fi resonance pylons awakening. */
private fun DrawScope.drawValleyReactorScene(
    w: Float,
    topY: Float,
    botY: Float,
    frameH: Float,
    progress: Float,
    phase: Float,
    fastPhase: Float,
    accent: Color,
    secondary: Color
) {
    val intensity = actIntensity(progress)
    val dawn = ((progress - 0.50f) / 0.50f).coerceIn(0f, 1f)
    val riverY = topY + frameH * 0.73f
    drawRect(
        brush = Brush.verticalGradient(
            listOf(
                Color(0xFF08070E),
                secondary,
                accent.copy(alpha = 0.28f + dawn * 0.32f),
                Color(0xFF0B0707)
            ),
            startY = topY,
            endY = botY
        ),
        topLeft = Offset(0f, topY),
        size = Size(w, frameH)
    )

    // Gorge reactor/sunrise bloom
    val coreCenter = Offset(w * 0.50f, topY + frameH * (0.56f - dawn * 0.14f))
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFFFFDF9E).copy(alpha = 0.38f + 0.28f * intensity), accent.copy(alpha = 0.25f), Color.Transparent),
            center = coreCenter,
            radius = frameH * 0.46f
        ),
        radius = frameH * 0.46f,
        center = coreCenter
    )

    // Steep gorge bluffs flanking the river notch
    drawRidgeSilhouette(w, topY + frameH * 0.48f, riverY + 4f, frameH * 0.15f, seed = 9.3f, color = Color(0xFF1A1012))

    // Twin towering sci-fi resonance pylons behind the trestle + harmonic plasma arcs
    val pylonXs = listOf(w * 0.30f, w * 0.70f)
    val pylonTopY = topY + frameH * 0.25f
    val cyanPlasma = Color(0xFF7FE6FF)
    pylonXs.forEachIndexed { idx, px ->
        val pylonPath = Path().apply {
            moveTo(px - w * 0.030f, riverY)
            lineTo(px - w * 0.015f, pylonTopY)
            lineTo(px + w * 0.015f, pylonTopY)
            lineTo(px + w * 0.030f, riverY)
            close()
        }
        drawPath(pylonPath, Color(0xFF0C080A))
        // Molten copper inner rim-light facing the gorge reactor/sunrise core
        val innerTopX = if (idx == 0) px + w * 0.015f else px - w * 0.015f
        val innerBotX = if (idx == 0) px + w * 0.030f else px - w * 0.030f
        drawLine(
            color = Color(0xFFFFBC7D).copy(alpha = 0.50f),
            start = Offset(innerTopX, pylonTopY),
            end = Offset(innerBotX, riverY),
            strokeWidth = 1.3f
        )
        // Vertical plasma core conduit + glowing containment rings up the pylon shaft
        drawLine(
            color = cyanPlasma.copy(alpha = 0.28f + 0.22f * intensity),
            start = Offset(px, pylonTopY + frameH * 0.04f),
            end = Offset(px, riverY - frameH * 0.04f),
            strokeWidth = 1.4f
        )
        for (ring in 0..2) {
            val ry = pylonTopY + frameH * (0.05f + ring * 0.08f)
            drawLine(cyanPlasma.copy(alpha = 0.55f + 0.35f * intensity), Offset(px - w * 0.022f, ry), Offset(px + w * 0.022f, ry), strokeWidth = 2.0f)
        }
        drawGlowPoint(Offset(px, pylonTopY + frameH * 0.03f), cyanPlasma, coreRadius = 3.0f, haloRadius = 16f, alpha = 0.78f * intensity)
    }
    // Harmonic plasma arc bridging the twin pylons as Reclamation builds
    if (progress > 0.15f) {
        val arcY = pylonTopY + frameH * 0.04f
        val bridgeArc = Path().apply {
            moveTo(pylonXs[0], arcY)
            val wave = sin((fastPhase * 4f * PI).toDouble()).toFloat() * frameH * 0.035f
            quadraticTo(w * 0.50f, arcY - frameH * 0.06f + wave, pylonXs[1], arcY)
        }
        drawPath(bridgeArc, cyanPlasma.copy(alpha = 0.22f * intensity), style = Stroke(width = 6f, cap = StrokeCap.Round))
        drawPath(bridgeArc, Color.White.copy(alpha = 0.65f * intensity), style = Stroke(width = 1.5f, cap = StrokeCap.Round))
    }

    // Authentic Warren-truss Appalachian steel railway trestle spanning the gorge
    val deckTopY = topY + frameH * 0.55f
    val deckBotY = deckTopY + frameH * 0.045f
    val steelDark = Color(0xFF0B0809)
    val steelRim = accent.copy(alpha = 0.32f)
    drawLine(steelDark, Offset(0f, deckTopY), Offset(w, deckTopY), strokeWidth = 2.8f)
    drawLine(steelRim, Offset(0f, deckTopY - 1f), Offset(w, deckTopY - 1f), strokeWidth = 1.0f)
    drawLine(steelDark, Offset(0f, deckBotY), Offset(w, deckBotY), strokeWidth = 2.0f)
    val trussSteps = 22
    for (t in 0 until trussSteps) {
        val x0 = w * (t.toFloat() / trussSteps)
        val x1 = w * ((t + 1).toFloat() / trussSteps)
        val yA = if (t % 2 == 0) deckTopY else deckBotY
        val yB = if (t % 2 == 0) deckBotY else deckTopY
        drawLine(steelDark, Offset(x0, yA), Offset(x1, yB), strokeWidth = 1.4f)
    }
    // Four tapered cross-braced trestle bents down to river piers
    for (bent in listOf(0.16f, 0.39f, 0.61f, 0.84f)) {
        val bx = w * bent
        val topHalf = w * 0.014f
        val botHalf = w * 0.028f
        drawLine(steelDark, Offset(bx - topHalf, deckBotY), Offset(bx - botHalf, riverY), strokeWidth = 2.2f)
        drawLine(steelDark, Offset(bx + topHalf, deckBotY), Offset(bx + botHalf, riverY), strokeWidth = 2.2f)
        drawLine(steelDark, Offset(bx - topHalf, deckBotY), Offset(bx + botHalf, riverY), strokeWidth = 1.1f)
        drawLine(steelDark, Offset(bx + topHalf, deckBotY), Offset(bx - botHalf, riverY), strokeWidth = 1.1f)
    }

    // Molten copper river surface + glowing reflections
    drawRect(Color(0xFF0A0607), topLeft = Offset(0f, riverY), size = Size(w, botY - riverY))
    for (r in 0..8) {
        val ry = riverY + (botY - riverY) * (0.10f + r * 0.10f)
        val span = w * (0.16f + r * 0.035f)
        val shimmer = sin((phase * 2f * PI + r).toDouble()).toFloat() * 10f
        drawLine(
            accent.copy(alpha = (0.42f - r * 0.035f) * intensity),
            Offset(coreCenter.x - span * 0.5f + shimmer, ry),
            Offset(coreCenter.x + span * 0.5f + shimmer, ry),
            strokeWidth = 2.0f
        )
    }

    // Rising glowing embers
    val sparkCount = (14 + 14 * intensity).toInt()
    for (i in 0 until sparkCount) {
        val sx = ((i * 67f + sin((phase * 2f * PI + i).toDouble()).toFloat() * 18f) % w + w) % w
        val sy = botY - ((i * 43f + fastPhase * frameH * 1.3f) % frameH)
        drawGlowPoint(Offset(sx, sy), accent, coreRadius = 1.6f, haloRadius = 6.5f, alpha = 0.72f * intensity)
    }
}

/** Film 08 · The End of the Beginning: Blazing Blue Ridge sunset sinking into valley clouds as an ascending trail climbs into cobalt evening stars. */
private fun DrawScope.drawRidgeAscentScene(
    w: Float,
    topY: Float,
    botY: Float,
    frameH: Float,
    progress: Float,
    phase: Float,
    fastPhase: Float,
    accent: Color,
    secondary: Color
) {
    val p = progress.coerceIn(0f, 1f)
    val sunsetCrimson = Color(0xFFE8523F)
    val sunsetGold = Color(0xFFFFCA70)
    val twilightViolet = Color(0xFF56285A)
    val ridgeBase = topY + frameH * 0.58f

    // Cobalt-indigo starry zenith transitioning through twilight violet into fiery Blue Ridge sunset
    drawRect(
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0.00f to Color(0xFF060B22),
                0.26f to secondary,
                0.44f to twilightViolet,
                0.56f to sunsetCrimson.copy(alpha = 0.86f),
                0.66f to accent.copy(alpha = 0.90f),
                0.76f to Color(0xFF1A1026),
                1.00f to Color(0xFF070711)
            ),
            startY = topY,
            endY = botY
        ),
        topLeft = Offset(0f, topY),
        size = Size(w, frameH)
    )

    // Evening stars emerging in the deep cobalt upper sky (brightening as the sun sinks lower)
    drawStarMotes(w, topY, frameH * 0.40f, phase, Color(0xFFEAF2FF), 0.68f + p * 0.24f, count = 26)

    // Faint high upper-atmosphere orbital arc catching warm sunset light
    val limbCenter = Offset(w * 0.50f, botY + frameH * 0.86f)
    val limbRadius = w * 0.96f
    drawCircle(sunsetGold.copy(alpha = 0.14f), radius = limbRadius, center = limbCenter, style = Stroke(width = 5f))
    drawCircle(Color(0xFFFFDFB8).copy(alpha = 0.36f), radius = limbRadius, center = limbCenter, style = Stroke(width = 1.2f))

    // Setting sun disk sinking gently toward the western Blue Ridge saddle (echoing vhs_tape_08 cassette art)
    val sunCenter = Offset(w * 0.68f, ridgeBase - frameH * (0.10f - p * 0.08f))
    drawCircle(
        brush = Brush.radialGradient(
            listOf(
                Color(0xFFFFF4CC).copy(alpha = 0.72f),
                sunsetGold.copy(alpha = 0.46f),
                sunsetCrimson.copy(alpha = 0.22f),
                Color.Transparent
            ),
            center = sunCenter,
            radius = frameH * 0.44f
        ),
        radius = frameH * 0.44f,
        center = sunCenter
    )
    // Sunlit high cirrus cloud bands glowing gold & crimson across the western horizon
    for (band in 0..4) {
        val cy = sunCenter.y - frameH * 0.07f + band * (frameH * 0.032f)
        val drift = sin((phase * 2f * PI + band * 1.3f).toDouble()).toFloat() * 10f
        val halfSpan = w * (0.24f - band * 0.025f)
        drawLine(
            color = (if (band % 2 == 0) sunsetGold else sunsetCrimson).copy(alpha = 0.26f - band * 0.03f),
            start = Offset((sunCenter.x - halfSpan + drift).coerceAtLeast(0f), cy),
            end = Offset((sunCenter.x + halfSpan * 0.85f + drift).coerceAtMost(w), cy),
            strokeWidth = 2.4f,
            cap = StrokeCap.Round
        )
    }
    // Crisp glowing solar disk dipping behind the distant ridge
    val sunRadius = frameH * 0.082f
    drawCircle(sunsetGold.copy(alpha = 0.45f), radius = sunRadius * 1.32f, center = sunCenter)
    drawCircle(
        brush = Brush.verticalGradient(
            listOf(Color(0xFFFFF9DF), sunsetGold, Color(0xFFFF7A38)),
            startY = sunCenter.y - sunRadius,
            endY = sunCenter.y + sunRadius
        ),
        radius = sunRadius,
        center = sunCenter
    )

    // Three receding tiers of Blue Ridge peaks with warm rose-gold sunset mist pooling in the valleys
    val farRidgeY = ridgeBase - frameH * 0.03f
    drawRidgeSilhouette(w, farRidgeY, botY, frameH * 0.085f, seed = 2.2f, color = Color(0xFF2A1838))
    // Golden sunset rim glow along the distant mountain saddle near the setting sun
    drawLine(
        brush = Brush.horizontalGradient(
            listOf(Color.Transparent, sunsetGold.copy(alpha = 0.55f), Color.Transparent),
            startX = w * 0.42f,
            endX = w * 0.92f
        ),
        start = Offset(w * 0.42f, farRidgeY - frameH * 0.01f),
        end = Offset(w * 0.92f, farRidgeY + frameH * 0.01f),
        strokeWidth = 1.6f
    )
    drawMistBand(w, ridgeBase + frameH * 0.04f, frameH * 0.085f, phase, Color(0xFFFFB284).copy(alpha = 0.24f))
    drawRidgeSilhouette(w, ridgeBase + frameH * 0.10f, botY, frameH * 0.085f, seed = 4.9f, color = Color(0xFF171029))
    drawMistBand(w, ridgeBase + frameH * 0.16f, frameH * 0.075f, 1f - phase, sunsetCrimson.copy(alpha = 0.16f))
    drawRidgeSilhouette(w, ridgeBase + frameH * 0.22f, botY, frameH * 0.07f, seed = 7.4f, color = Color(0xFF090814))

    // Left foreground Blue Ridge overlook spruce silhouettes framing the sunset vista
    drawLayeredConiferSlope(
        startX = 0f,
        endX = w * 0.24f,
        startBaseY = ridgeBase + frameH * 0.15f,
        endBaseY = botY - frameH * 0.03f,
        bottomY = botY,
        maxTreeH = frameH * 0.16f,
        count = 9,
        seed = 18,
        color = Color(0xFF06050E)
    )

    // Sweeping sunlit cream-gold ascending launch trail climbing diagonally into the cobalt stars
    val launchOrigin = Offset(w * 0.24f, ridgeBase + frameH * 0.08f)
    val tipX = w * (0.48f + p * 0.22f)
    val tipY = (ridgeBase - frameH * (0.18f + p * 0.25f)).coerceAtLeast(topY + frameH * 0.11f)
    val ctrlX = (launchOrigin.x + tipX) * 0.44f
    val ctrlY = (launchOrigin.y + tipY) * 0.50f - frameH * 0.075f
    val contrail = Path().apply {
        moveTo(launchOrigin.x, launchOrigin.y)
        quadraticTo(ctrlX, ctrlY, tipX, tipY)
    }
    drawPath(contrail, accent.copy(alpha = 0.28f), style = Stroke(width = 8f, cap = StrokeCap.Round))
    drawPath(contrail, sunsetGold.copy(alpha = 0.46f), style = Stroke(width = 3.8f, cap = StrokeCap.Round))
    drawPath(contrail, Color(0xFFFFF4DC).copy(alpha = 0.90f), style = Stroke(width = 1.8f, cap = StrokeCap.Round))

    // Bright 4-point star flare at the ascending craft tip
    val pulse = 0.72f + 0.28f * abs(sin((fastPhase * 2f * PI).toDouble()).toFloat())
    val tip = Offset(tipX, tipY)
    drawGlowPoint(tip, Color(0xFFFFF6E0), coreRadius = 2.6f, haloRadius = 15f, alpha = 0.96f * pulse)
    val spike = 8.5f * pulse
    drawLine(Color(0xFFFFF8E8).copy(alpha = 0.85f), Offset(tip.x - spike, tip.y), Offset(tip.x + spike, tip.y), strokeWidth = 1.2f)
    drawLine(Color(0xFFFFF8E8).copy(alpha = 0.85f), Offset(tip.x, tip.y - spike), Offset(tip.x, tip.y + spike), strokeWidth = 1.2f)
}

/** Film 09 · Reconciliation: Winding S-curve Appalachian river bend at dawn with reeds & uniting reflections. */
private fun DrawScope.drawRiverBendDawnScene(
    w: Float,
    topY: Float,
    botY: Float,
    frameH: Float,
    progress: Float,
    phase: Float,
    fastPhase: Float,
    accent: Color,
    secondary: Color
) {
    val convergence = progress.coerceIn(0f, 1f)
    val waterY = topY + frameH * 0.56f
    val coral = Color(0xFFFF9E7D)
    drawRect(
        brush = Brush.verticalGradient(
            listOf(
                Color(0xFF0B1C24),
                secondary,
                accent.copy(alpha = 0.36f),
                coral.copy(alpha = 0.34f + convergence * 0.18f),
                Color(0xFF0A181C)
            ),
            startY = topY,
            endY = botY
        ),
        topLeft = Offset(0f, topY),
        size = Size(w, frameH)
    )

    // Rising dawn sun in the mountain river gap
    val sunCenter = Offset(w * 0.50f, waterY - frameH * (0.05f + convergence * 0.09f))
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFFFFF4D2).copy(alpha = 0.68f), coral.copy(alpha = 0.28f), Color.Transparent),
            center = sunCenter,
            radius = frameH * 0.34f
        ),
        radius = frameH * 0.34f,
        center = sunCenter
    )

    // Wooded river bluffs & tranquil river water
    drawRidgeSilhouette(w, topY + frameH * 0.45f, waterY + 4f, frameH * 0.09f, seed = 1.8f, color = Color(0xFF173538))
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF15343A), Color(0xFF0C2026), Color(0xFF071317)),
            startY = waterY,
            endY = botY
        ),
        topLeft = Offset(0f, waterY),
        size = Size(w, botY - waterY)
    )

    // Two luminous reflections (cool teal-cyan & warm dawn-coral) converging across the river bend
    val separation = (1f - convergence).coerceIn(0f, 1f) * w * 0.16f
    for (index in 0..13) {
        val frac = index / 13f
        val y = waterY + (botY - waterY) * (0.06f + frac * 0.86f)
        val bendShift = sin((frac * PI * 1.1).toDouble()).toFloat() * w * 0.035f
        val shimmer = sin((phase * 2f * PI + index * 0.75 + fastPhase * 0.5).toDouble()).toFloat() * w * 0.012f
        val segW = w * (0.055f + frac * 0.13f)
        val leftX = w * 0.50f + bendShift - separation + shimmer
        val rightX = w * 0.50f + bendShift + separation - shimmer
        drawLine(accent.copy(alpha = 0.34f), Offset(leftX - segW * 0.5f, y), Offset(leftX + segW * 0.5f, y), strokeWidth = 2.0f)
        drawLine(coral.copy(alpha = 0.32f), Offset(rightX - segW * 0.5f, y), Offset(rightX + segW * 0.5f, y), strokeWidth = 2.0f)
    }

    // Asymmetric wooded S-curve riverbanks carving the bend + layered pines
    val leftBank = Path().apply {
        moveTo(0f, waterY - 2f)
        lineTo(w * 0.30f, waterY + 2f)
        quadraticTo(w * 0.18f, waterY + (botY - waterY) * 0.45f, w * 0.26f, botY)
        lineTo(0f, botY)
        close()
    }
    val rightBank = Path().apply {
        moveTo(w, waterY - 2f)
        lineTo(w * 0.70f, waterY + 2f)
        quadraticTo(w * 0.84f, waterY + (botY - waterY) * 0.52f, w * 0.74f, botY)
        lineTo(w, botY)
        close()
    }
    drawPath(leftBank, Color(0xFF0A1D20))
    drawPath(rightBank, Color(0xFF0A1D20))
    drawLayeredConiferSlope(0f, w * 0.30f, waterY - frameH * 0.04f, waterY + 2f, waterY + 8f, frameH * 0.15f, 11, 5, Color(0xFF08181B))
    drawLayeredConiferSlope(w * 0.70f, w, waterY + 2f, waterY - frameH * 0.05f, waterY + 8f, frameH * 0.15f, 11, 12, Color(0xFF08181B))

    // Delicate foreground riverbank reeds / cattails swaying gently
    for (reed in 0..8) {
        val rx = w * (0.04f + reed * 0.022f)
        val sway = sin((phase * 2f * PI + reed * 0.6).toDouble()).toFloat() * 3.5f
        val rh = frameH * (0.10f + (reed % 3) * 0.035f)
        drawLine(Color(0xFF050E10), Offset(rx, botY), Offset(rx + sway, botY - rh), strokeWidth = 1.4f)
    }

    drawMistBand(w, waterY + frameH * 0.02f, frameH * 0.07f, phase, Color(0xFFDFFAF2).copy(alpha = 0.14f))
}

/** Film 10 · Shackles: Curved 2D geodesic sky-dome fracturing into varied polygon shards over the Blue Ridge. */
private fun DrawScope.drawShatteredSkyGridScene(
    w: Float,
    topY: Float,
    botY: Float,
    frameH: Float,
    progress: Float,
    phase: Float,
    fastPhase: Float,
    accent: Color,
    secondary: Color
) {
    val fracture = progress.coerceIn(0f, 1f)
    val openSky = ((fracture - 0.45f) / 0.55f).coerceIn(0f, 1f)
    val cyanCore = Color(0xFF8BE9FD)
    drawRect(
        brush = Brush.verticalGradient(
            listOf(
                Color(0xFF04030A),
                secondary,
                accent.copy(alpha = 0.26f + openSky * 0.26f),
                Color(0xFF07060D)
            ),
            startY = topY,
            endY = botY
        ),
        topLeft = Offset(0f, topY),
        size = Size(w, frameH)
    )

    // Dense Milky Way starfield growing brighter as the dome shatters open
    drawStarMotes(w, topY, frameH * 0.68f, phase, Color.White, 0.36f + openSky * 0.64f, count = 42)

    // Searing horizon breach core (matching vhs_tape_10.webp's diagonal energy rupture)
    val breachY = topY + frameH * 0.43f
    val beamSpread = frameH * (0.05f + fracture * 0.18f)
    drawRect(
        brush = Brush.verticalGradient(
            listOf(
                Color.Transparent,
                accent.copy(alpha = 0.36f),
                cyanCore.copy(alpha = 0.42f + openSky * 0.22f),
                Color.White.copy(alpha = 0.72f),
                cyanCore.copy(alpha = 0.42f),
                accent.copy(alpha = 0.32f),
                Color.Transparent
            ),
            startY = breachY - beamSpread,
            endY = breachY + beamSpread
        ),
        topLeft = Offset(0f, breachY - beamSpread),
        size = Size(w, beamSpread * 2f)
    )
    drawGlowPoint(Offset(w * 0.50f, breachY), Color.White, coreRadius = 5f, haloRadius = frameH * 0.26f, alpha = 0.55f + openSky * 0.25f)

    // Curved 2D geodesic sky-dome lattice (intersecting arched latitude + meridian ribs) parting outward from the rupture
    val gridAlpha = (1f - openSky * 0.85f).coerceIn(0.10f, 0.90f)
    val breachGap = w * (0.05f + openSky * 0.38f)
    // Arched latitude dome ribs (interrupted across the central breach)
    for (lat in 0..3) {
        val ly = topY + frameH * (0.12f + lat * 0.13f)
        val archLift = frameH * (0.06f - lat * 0.01f)
        for (side in listOf(-1f, 1f)) {
            val innerX = (w * 0.5f + side * breachGap * (0.55f + lat * 0.12f)).coerceIn(0f, w)
            val outerX = if (side < 0f) 0f else w
            if (abs(outerX - innerX) > 8f) {
                val rib = Path().apply {
                    moveTo(outerX, ly + archLift)
                    quadraticTo((outerX + innerX) * 0.5f, ly - archLift * 0.5f, innerX, ly)
                }
                drawPath(rib, accent.copy(alpha = 0.30f * gridAlpha), style = Stroke(width = 1.3f))
            }
        }
    }
    // Curved meridian ribs
    for (m in -4..4) {
        if (m == 0) continue
        val sign = if (m < 0) -1f else 1f
        val pushedFrac = (m / 4.5f) + sign * openSky * 0.32f
        if (abs(pushedFrac) <= 1.05f) {
            val topX = w * (0.5f + pushedFrac * 0.36f)
            val botX = w * (0.5f + pushedFrac * 0.54f)
            val meridian = Path().apply {
                moveTo(topX, topY)
                quadraticTo(w * (0.5f + pushedFrac * 0.48f), breachY, botX, topY + frameH * 0.70f)
            }
            drawPath(meridian, Color(0xFF281C40).copy(alpha = gridAlpha), style = Stroke(width = 2.2f))
            drawPath(meridian, cyanCore.copy(alpha = 0.28f * gridAlpha), style = Stroke(width = 1.0f))
        }
    }

    // Varied rotated crystalline polygon shards breaking away from the ruptured sky-dome
    val shardCount = 18
    for (s in 0 until shardCount) {
        val dir = if (s % 2 == 0) -1f else 1f
        val dist = w * (0.04f + ((s * 41f) % (w * 0.38f)) / w + openSky * 0.14f)
        val cx = w * 0.5f + dir * dist
        val cy = breachY + sin((s * 1.9 + phase * 2f * PI).toDouble()).toFloat() * (frameH * 0.22f) - openSky * frameH * 0.06f
        val radius = 3.5f + (s % 4) * 2.6f
        val angle = (s * 0.85f + phase * 2f * PI.toFloat() * (if (s % 3 == 0) 1f else -0.7f))
        val sides = if (s % 3 == 0) 4 else 3
        val poly = Path().apply {
            for (v in 0 until sides) {
                val a = angle + v * (2f * PI.toFloat() / sides) + (if (v == 1) 0.25f else 0f)
                val r = radius * (if (v % 2 == 0) 1.25f else 0.72f)
                val px = cx + cos(a) * r
                val py = cy + sin(a) * r
                if (v == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
        }
        val shardAlpha = (0.35f + 0.55f * actIntensity(progress)).coerceIn(0.2f, 0.9f)
        drawPath(poly, accent.copy(alpha = 0.28f * shardAlpha))
        drawPath(poly, Color.White.copy(alpha = 0.82f * shardAlpha), style = Stroke(width = 1.2f))
    }

    // Free, unbroken Blue Ridge mountain spine beneath the open sky
    drawRidgeSilhouette(w, topY + frameH * 0.67f, botY, frameH * 0.09f, seed = 3.7f, color = Color(0xFF161126))
    drawMistBand(w, topY + frameH * 0.73f, frameH * 0.06f, phase, accent.copy(alpha = 0.12f))
    drawRidgeSilhouette(w, topY + frameH * 0.77f, botY, frameH * 0.07f, seed = 6.8f, color = Color(0xFF080610))
}

/** Soft radial phosphor halo + bright core so distant lights bloom authentically on CRT glass. */
private fun DrawScope.drawGlowPoint(
    center: Offset,
    color: Color,
    coreRadius: Float,
    haloRadius: Float,
    alpha: Float = 1f
) {
    val a = alpha.coerceIn(0f, 1f)
    if (a <= 0.01f) return
    if (haloRadius > coreRadius) {
        drawCircle(
            brush = Brush.radialGradient(
                listOf(color.copy(alpha = 0.42f * a), color.copy(alpha = 0.10f * a), Color.Transparent),
                center = center,
                radius = haloRadius
            ),
            radius = haloRadius,
            center = center
        )
    }
    drawCircle(color.copy(alpha = (0.95f * a).coerceAtMost(1f)), radius = coreRadius, center = center)
}

/**
 * Draws an organic, irregular slope of Appalachian spruce/pine silhouettes (tiered boughs,
 * varied heights, clustering, and terrain contour tracking—never uniform sawtooth triangles).
 */
private fun DrawScope.drawLayeredConiferSlope(
    startX: Float,
    endX: Float,
    startBaseY: Float,
    endBaseY: Float,
    bottomY: Float,
    maxTreeH: Float,
    count: Int,
    seed: Int,
    color: Color
) {
    if (count <= 0 || endX <= startX) return
    val span = endX - startX
    val path = Path().apply {
        moveTo(startX, bottomY)
        lineTo(startX, startBaseY)
        for (i in 0 until count) {
            val baseFrac = (i + 0.5f) / count
            val jitter = (((i * 73 + seed * 31) % 19) - 9) / (count * 26f)
            val f = (baseFrac + jitter).coerceIn(0.01f, 0.99f)
            val cx = startX + span * f
            val groundY = startBaseY + (endBaseY - startBaseY) * f
            val scale = 0.52f + ((i * 53 + seed * 17) % 13) * 0.042f
            val th = maxTreeH * scale
            val halfW = (span / count) * (0.72f + (i % 3) * 0.16f)

            // Three-tier spruce bough silhouette
            lineTo(cx - halfW, groundY)
            lineTo(cx - halfW * 0.42f, groundY - th * 0.42f)
            lineTo(cx - halfW * 0.66f, groundY - th * 0.40f)
            lineTo(cx - halfW * 0.24f, groundY - th * 0.74f)
            lineTo(cx - halfW * 0.42f, groundY - th * 0.72f)
            lineTo(cx, groundY - th)
            lineTo(cx + halfW * 0.42f, groundY - th * 0.72f)
            lineTo(cx + halfW * 0.24f, groundY - th * 0.74f)
            lineTo(cx + halfW * 0.66f, groundY - th * 0.40f)
            lineTo(cx + halfW * 0.42f, groundY - th * 0.42f)
            lineTo(cx + halfW, groundY)
        }
        lineTo(endX, endBaseY)
        lineTo(endX, bottomY)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawRidgeSilhouette(
    w: Float,
    baseY: Float,
    bottomY: Float,
    amplitude: Float,
    seed: Float,
    color: Color
) {
    val path = Path().apply {
        moveTo(0f, bottomY)
        val steps = 32
        for (i in 0..steps) {
            val frac = i.toFloat() / steps
            val x = w * frac
            val wave = sin((frac * PI * 2.3 + seed).toDouble()).toFloat() * 0.55f +
                sin((frac * PI * 5.7 + seed * 1.7).toDouble()).toFloat() * 0.30f +
                cos((frac * PI * 9.1 + seed * 0.6).toDouble()).toFloat() * 0.15f
            val y = baseY - wave * amplitude
            lineTo(x, y)
        }
        lineTo(w, bottomY)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawMistBand(
    w: Float,
    centerY: Float,
    bandH: Float,
    phase: Float,
    color: Color
) {
    val offset = sin((phase * 2f * PI).toDouble()).toFloat() * (bandH * 0.18f)
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color.Transparent, color, Color.Transparent),
            startY = centerY - bandH * 0.5f + offset,
            endY = centerY + bandH * 0.5f + offset
        ),
        topLeft = Offset(0f, centerY - bandH * 0.5f + offset),
        size = Size(w, bandH)
    )
}

private fun DrawScope.drawStarMotes(
    w: Float,
    topY: Float,
    spanH: Float,
    phase: Float,
    color: Color,
    maxAlpha: Float,
    count: Int,
    maxRadius: Float = 1.8f
) {
    for (i in 0 until count) {
        val sx = ((i * 97f + phase * 14f) % w)
        val sy = topY + 5f + ((i * 53f) % spanH.coerceAtLeast(8f))
        val twinkle = 0.35f + 0.65f * abs(sin((phase * 2f * PI + i * 0.85).toDouble()).toFloat())
        val r = if (i % 5 == 0) maxRadius else (maxRadius * 0.68f)
        drawCircle(color.copy(alpha = (maxAlpha * twinkle).coerceIn(0f, 1f)), radius = r, center = Offset(sx, sy))
    }
}

private fun DrawScope.drawLowerMatteWaveform(
    w: Float,
    centerY: Float,
    ampH: Float,
    isPaused: Boolean,
    audioLevel: Float?,
    isTheaterMode: Boolean,
    phase: Float,
    fastPhase: Float,
    accent: Color
) {
    // When live PCM audioLevel is available, quiet dialogue pauses settle nearly flat;
    // in headless tests (audioLevel == null), modulate organically with breath pauses.
    val dynamicGain = when {
        isPaused -> 0f
        audioLevel != null -> audioLevel.coerceIn(0f, 1f)
        else -> {
            val cadence = (0.35f + 0.65f * abs(sin((phase * 3f * PI).toDouble()).toFloat())) *
                (0.45f + 0.55f * abs(cos((fastPhase * PI).toDouble()).toFloat()))
            cadence.coerceIn(0.08f, 0.85f)
        }
    }
    val path = Path()
    val points = 56
    val margin = w * (if (isTheaterMode) 0.22f else 0.14f)
    val span = (w - margin * 2f).coerceAtLeast(1f)
    for (i in 0..points) {
        val frac = i.toFloat() / points
        val x = margin + span * frac
        val env = sin(frac * PI).toFloat()
        val yOff = if (dynamicGain <= 0.015f) {
            0f
        } else {
            (
                sin((frac * 15f + fastPhase * 2f * PI).toDouble()).toFloat() * 0.58f +
                    sin((frac * 31f - phase * 6f * PI).toDouble()).toFloat() * 0.34f
                ) * ampH * env * dynamicGain
        }
        val y = centerY + yOff
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    val baseAlpha = if (isTheaterMode) 0.30f else 0.52f
    drawPath(
        path = path,
        color = accent.copy(alpha = if (isPaused || dynamicGain <= 0.015f) 0.18f else (baseAlpha * (0.45f + 0.55f * dynamicGain))),
        style = Stroke(width = if (isTheaterMode) 1.3f else 1.6f, cap = StrokeCap.Round)
    )
}
