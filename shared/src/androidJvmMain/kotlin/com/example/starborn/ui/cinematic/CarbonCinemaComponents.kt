package com.example.starborn.ui.cinematic

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.domain.cinematic.CinematicCaptionStyle
import com.example.starborn.domain.cinematic.CinematicAdvanceMode
import com.example.starborn.domain.cinematic.CinematicInteraction
import com.example.starborn.domain.cinematic.CinematicInteractionEffect
import com.example.starborn.domain.cinematic.CinematicInteractionKind
import com.example.starborn.feature.exploration.viewmodel.CinematicUiState
import com.example.starborn.shared.ui.typewriterText
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

/**
 * Shared Carbon industrial-relic design tokens for Starborn's Tactile Living Panels cinematic engine.
 * Replaces legacy rounded Neon bubble overlays across Android and Desktop.
 */
object CarbonCinemaDesign {
    val gunmetal = Color(0xF00A0E14)
    val gunmetalSolid = Color(0xFF0A0E14)
    val graphite = Color(0xFF131B24)
    val steelBorder = Color(0xFF283848)
    val brass = Color(0xFFFFC857)
    val cyan = Color(0xFF7FE6FF)
    val phosphor = Color(0xFF8BE6AC)
    val crimson = Color(0xFFFF5A4F)
    val sourceViolet = Color(0xFFB388FF)
    val ivory = Color(0xFFF4F7FA)
    val muted = Color(0xFFAABBC8)

    val slateShape = RoundedCornerShape(8.dp)
    val stripShape = RoundedCornerShape(6.dp)
    val capsuleShape = RoundedCornerShape(6.dp)

    fun parseAccent(hex: String?, effect: CinematicInteractionEffect): Color {
        val cleaned = hex?.trim()?.removePrefix("#")
        if (cleaned != null && (cleaned.length == 6 || cleaned.length == 8)) {
            val parsed = cleaned.toLongOrNull(16)
            if (parsed != null) {
                val argb = if (cleaned.length == 6) (0xFF000000L or parsed) else parsed
                return Color(argb.toInt())
            }
        }
        return when (effect) {
            CinematicInteractionEffect.BRASS_CONDUIT,
            CinematicInteractionEffect.FORGE_STRIKE -> brass
            CinematicInteractionEffect.CRYO_FROST,
            CinematicInteractionEffect.CRYO_THAW,
            CinematicInteractionEffect.ARC_STEADY,
            CinematicInteractionEffect.HARMONIC_CHARGE -> cyan
            CinematicInteractionEffect.BRACE_IMPACT -> crimson
            CinematicInteractionEffect.SOURCE_CHORD -> sourceViolet
        }
    }
}

private fun DrawScope.drawCarbonCornerBrackets(
    color: Color,
    bracketLengthPx: Float,
    insetPx: Float,
    strokeWidthPx: Float
) {
    // Top-left
    drawLine(color, Offset(insetPx, insetPx), Offset(insetPx + bracketLengthPx, insetPx), strokeWidthPx)
    drawLine(color, Offset(insetPx, insetPx), Offset(insetPx, insetPx + bracketLengthPx), strokeWidthPx)
    // Top-right
    drawLine(color, Offset(size.width - insetPx - bracketLengthPx, insetPx), Offset(size.width - insetPx, insetPx), strokeWidthPx)
    drawLine(color, Offset(size.width - insetPx, insetPx), Offset(size.width - insetPx, insetPx + bracketLengthPx), strokeWidthPx)
    // Bottom-left
    drawLine(color, Offset(insetPx, size.height - insetPx), Offset(insetPx + bracketLengthPx, size.height - insetPx), strokeWidthPx)
    drawLine(color, Offset(insetPx, size.height - insetPx - bracketLengthPx), Offset(insetPx, size.height - insetPx), strokeWidthPx)
    // Bottom-right
    drawLine(color, Offset(size.width - insetPx - bracketLengthPx, size.height - insetPx), Offset(size.width - insetPx, size.height - insetPx), strokeWidthPx)
    drawLine(color, Offset(size.width - insetPx, size.height - insetPx - bracketLengthPx), Offset(size.width - insetPx, size.height - insetPx), strokeWidthPx)
}

/**
 * Resolves effective VFX preset tags for a cinematic step, honoring explicit `vfx` tags
 * in `cinematics.json` while seamlessly preserving legacy per-asset atmospheric presets.
 */
fun resolveEffectiveCinematicVfx(state: CinematicUiState): Set<String> {
    val explicit = state.step.vfx.toSet()
    if (explicit == setOf("none")) return emptySet()
    if (explicit.isNotEmpty()) return explicit

    val path = state.step.imagePath.orEmpty()
    val tags = mutableSetOf<String>()
    if (path.contains("intro_v2_01_breach")) {
        tags += "ash_snow"
        tags += "breach_sparks"
    }
    if (path.contains("door_buckling") || path.contains("intro_v2_03_chime_load")) {
        tags += "breach_sparks"
    }
    if (state.step.captionStyle == CinematicCaptionStyle.SYSTEM ||
        state.step.captionStyle == CinematicCaptionStyle.ALERT_STRIP ||
        (path.contains("breach") &&
            state.step.captionStyle != CinematicCaptionStyle.LOCATION &&
            state.step.captionStyle != CinematicCaptionStyle.TITLE_PLATE) ||
        path.contains("door_buckling") ||
        path.contains("beast_strike")
    ) {
        tags += "emergency_strobe"
    }
    if (path.contains("intro_v2_00_sealed_sky")) tags += "sealed_sky"
    if (path.contains("intro_v2_08_the_pit")) tags += "pit_embers"
    if (path.contains("intro_v2_04_chime_launch")) tags += "launch_streaks"
    if (path.contains("intro_v2_05_chorus_answer")) tags += "harmonic_rings"
    if (path.contains("stasis")) tags += "cryo_frost"
    if (path.contains("cutter_surge_arc")) tags += "cutter_arc"
    if (path.contains("cutter_surge_steady")) tags += "conduit_glow"
    if (path.contains("relic_sync_discharge")) tags += "relic_discharge"
    if (path.contains("relic_sync_fork")) tags += "relic_halo"
    if (path.contains("pod_shield_impact")) tags += "shield_glare"
    if (path.contains("pod_brace_storm")) tags += "storm_alarm"
    if (path.contains("anchor_drill_buckle")) tags += "anchor_buckle"
    if (path.contains("anchor_drill_circuit")) tags += "anchor_circuit"
    if (state.sceneId == "scene_w2_astra_departure" && state.stepIndex in 3..6) tags += "spire_strobe"
    if (path.contains("w3_lens_vault_claim")) tags += "lens_prism"
    if (path.contains("w3_spire_burn_notice")) tags += "spire_strobe"
    if (path.contains("w3_foundry_descent")) tags += "foundry_magma"
    if (path.contains("w4_anvil_construct")) tags += "anvil_lattice"
    if (path.contains("w4_rylos_spared")) tags += "dock_embers"
    if (path.contains("w4_outer_shield_breach")) tags += "outer_shield"
    if (path.contains("w5_stasis_lunge")) tags += "stasis_lunge"
    if (path.contains("w5_vale_soloist_tear") || path.contains("w5_tear_hands")) tags += "void_tear"
    if (path.contains("w6_campfire_reunion") || path.contains("w5_tear_nova_wakes")) tags += "campfire_warmth"
    if (path.contains("w6_silence_rises")) tags += "silence_radiance"
    return tags
}

/**
 * Unified multiplatform atmospheric & interactive VFX Canvas for Illustrated Cinematics.
 * Keeps panels perpetually alive during player-paced `TAP` steps and reacts physically
 * to `interactionProgress` during `INTERACT` steps.
 */
@Composable
fun CarbonCinematicVfxLayer(
    state: CinematicUiState,
    contentAlpha: Float,
    stepProgress: Float,
    interactionProgress: Float,
    parallaxX: Float,
    parallaxY: Float,
    suppressFlashes: Boolean,
    modifier: Modifier = Modifier
) {
    val tags = remember(state.sceneId, state.stepIndex, state.step.vfx, state.step.imagePath, state.step.captionStyle) {
        resolveEffectiveCinematicVfx(state) - panelCinematicEffects
    }
    val interaction = state.step.interaction
    if (tags.isEmpty() && interaction == null) return

    val infinite = rememberInfiniteTransition(label = "carbon_cinematic_vfx")
    val slowCycle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 5200, easing = LinearEasing), RepeatMode.Restart),
        label = "vfx_slow_cycle"
    )
    val mediumCycle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 2800, easing = LinearEasing), RepeatMode.Restart),
        label = "vfx_medium_cycle"
    )
    val fastPulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 480, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "vfx_fast_pulse"
    )
    val slowBreath by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 1650, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "vfx_slow_breath"
    )

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = contentAlpha }
    ) {
        val w = size.width
        val h = size.height
        val maxDim = maxOf(w, h)

        // 1. Cold Sector 9 Ash / Snow Motes (multi-depth drifting flakes + foreground bokeh)
        if ("ash_snow" in tags) {
            for (i in 0 until 36) {
                val depth = if (i % 4 == 0) 1.35f else if (i % 2 == 0) 0.95f else 0.62f
                val seedX = ((i * 79 + 13) % 1000) / 1000f
                val speed = 0.45f + (i % 5) * 0.14f
                val t = (slowCycle * speed + i * 0.113f) % 1f
                val sway = sin((t * 2.0 * PI + i * 0.9)).toFloat() * (11f * depth).dp.toPx()
                val px = ((w * seedX + sway + parallaxX * 0.55f * depth) % w + w) % w
                val py = h * (-0.04f + t * 1.08f) + parallaxY * 0.35f * depth
                val fade = sin(t * PI).toFloat().coerceIn(0f, 1f)
                val radius = (0.9f + (i % 3) * 0.65f * depth).dp.toPx()
                val flakeColor = if (i % 5 == 0) CarbonCinemaDesign.cyan else Color(0xFFE6F2FA)
                drawCircle(
                    color = flakeColor.copy(alpha = fade * (if (depth > 1.1f) 0.38f else 0.58f)),
                    radius = radius,
                    center = Offset(px, py)
                )
            }
        }

        // 2. Breach Sparks (falling hot amber & arc-cyan embers)
        if (!suppressFlashes && "breach_sparks" in tags) {
            for (i in 0 until 22) {
                val seedX = ((i * 73 + 19) % 100) / 100f
                val speed = 0.72f + (i % 5) * 0.18f
                val t = (mediumCycle * speed + i * 0.137f) % 1f
                val x = w * seedX + sin((t * 6.283f + i).toDouble()).toFloat() * 14.dp.toPx() + parallaxX * 0.4f
                val y = h * (0.08f + t * 0.88f)
                val fade = sin(t * PI).toFloat().coerceIn(0f, 1f)
                val col = if (i % 4 == 0) CarbonCinemaDesign.cyan else Color(0xFFFFA640)
                drawCircle(
                    color = col.copy(alpha = fade * 0.70f),
                    radius = (1.1f + (i % 3) * 0.6f).dp.toPx(),
                    center = Offset(x, y)
                )
            }
        }

        // 3. Emergency Bulkhead Strobe & Telemetry Scanlines
        if ("emergency_strobe" in tags) {
            val peak = if (state.step.imagePath?.contains("beast_strike") == true) 0.28f else 0.20f
            val strobeAlpha = if (suppressFlashes) 0.08f else (0.04f + fastPulse * (peak - 0.04f))
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFF2A00).copy(alpha = strobeAlpha * 0.62f),
                        Color(0xFFFF5722).copy(alpha = strobeAlpha * 0.20f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.15f, h * 0.08f),
                    radius = maxDim * 0.75f
                )
            )
            if (state.step.captionStyle == CinematicCaptionStyle.SYSTEM ||
                state.step.captionStyle == CinematicCaptionStyle.ALERT_STRIP
            ) {
                val stepPx = 4.dp.toPx().coerceAtLeast(2f)
                var sy = 0f
                while (sy < h) {
                    drawLine(
                        color = Color.Black.copy(alpha = 0.10f),
                        start = Offset(0f, sy),
                        end = Offset(w, sy),
                        strokeWidth = 1f
                    )
                    sy += stepPx
                }
            }
        }

        // 4. Vertical Launch Conduit Streaks
        if (!suppressFlashes && "launch_streaks" in tags) {
            for (i in 0 until 16) {
                val x = w * (0.16f + ((i * 47) % 68) / 100f)
                val t = (mediumCycle * 2.1f + i * 0.17f) % 1f
                val bottomY = h * (1.06f - t * 1.18f)
                val len = (54f + (i % 4) * 30f).dp.toPx()
                val a = sin(t * PI).toFloat().coerceIn(0f, 1f) * 0.52f
                drawLine(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFB8F8FF).copy(alpha = a), Color.Transparent),
                        startY = bottomY - len,
                        endY = bottomY
                    ),
                    start = Offset(x, bottomY - len),
                    end = Offset(x, bottomY),
                    strokeWidth = (1.3f + (i % 2) * 0.8f).dp.toPx()
                )
            }
        }

        // 5. Observatory / Chorus Concentric Harmonic Ripples
        if (!suppressFlashes && "harmonic_rings" in tags) {
            val center = Offset(w * 0.50f + parallaxX * 0.25f, h * 0.22f + parallaxY * 0.25f)
            val maxR = w * 0.46f
            for (k in 0 until 3) {
                val t = (slowCycle * 1.4f + k / 3f) % 1f
                val r = maxR * (0.08f + t * 0.92f)
                val a = (1f - t) * 0.44f
                drawCircle(
                    color = CarbonCinemaDesign.cyan.copy(alpha = a),
                    radius = r,
                    center = center,
                    style = Stroke(width = (1.8f * (1f - t * 0.5f)).dp.toPx())
                )
            }
        }

        // 6. Cryo Stasis Chamber Mist & Frost Vignette
        if ("cryo_frost" in tags && interaction?.effectStyle != CinematicInteractionEffect.CRYO_FROST &&
            interaction?.effectStyle != CinematicInteractionEffect.CRYO_THAW
        ) {
            val mistAlpha = 0.12f + slowBreath * 0.14f
            val baseFrost = 0.20f + stepProgress.coerceIn(0f, 1f) * 0.18f
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFF80DEEA).copy(alpha = mistAlpha * 0.35f),
                        Color(0xFFD6F7FF).copy(alpha = (baseFrost + mistAlpha * 0.25f).coerceIn(0f, 0.58f))
                    ),
                    center = Offset(w * 0.5f, h * 0.44f),
                    radius = maxDim * 0.68f
                )
            )
        }

        // 7. Campaign Scene Glows (Worlds 1-6 reusable presets)
        fun radialGlow(cxFrac: Float, cyFrac: Float, rFrac: Float, c1: Color, c2: Color, pulse: Float) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(c1.copy(alpha = pulse), c2.copy(alpha = pulse * 0.42f), Color.Transparent),
                    center = Offset(w * cxFrac, h * cyFrac),
                    radius = maxDim * rFrac
                )
            )
        }
        if (!suppressFlashes && "cutter_arc" in tags) {
            radialGlow(0.48f, 0.76f, 0.52f, Color(0xFF80F8FF), Color(0xFFFFB300), 0.08f + fastPulse * 0.22f)
        }
        if ("conduit_glow" in tags) {
            radialGlow(0.52f, 0.76f, 0.45f, Color(0xFF40E8FF), Color(0xFF00B8D4), 0.06f + slowBreath * 0.16f)
        }
        // Cut to black with the switch, then let the still-live conduit emerge.
        if ("power_cut" in tags && !suppressFlashes) {
            val darkness = ((0.40f - stepProgress) / 0.25f).coerceIn(0f, 1f)
            if (darkness > 0f) drawRect(Color.Black, alpha = darkness)
        }
        if (!suppressFlashes && "relic_discharge" in tags) {
            radialGlow(0.50f, 0.82f, 0.52f, Color(0xFFFFB74D), Color(0xFF40E8FF), 0.08f + fastPulse * 0.20f)
        }
        if ("relic_halo" in tags || "lens_prism" in tags) {
            radialGlow(0.56f, 0.36f, 0.48f, Color(0xFF7FE6FF), Color(0xFFFFE57F), 0.08f + slowBreath * 0.16f)
        }
        if (!suppressFlashes && "shield_glare" in tags) {
            radialGlow(0.50f, 0.28f, 0.58f, Color(0xFFFFE5E5), Color(0xFFFF2A2A), 0.08f + fastPulse * 0.22f)
        }
        if ("storm_alarm" in tags || "spire_strobe" in tags) {
            radialGlow(0.24f, 0.20f, 0.48f, Color(0xFFFF1744), Color(0xFFD50000), 0.05f + fastPulse * 0.18f)
        }
        if (!suppressFlashes && "anchor_buckle" in tags) {
            radialGlow(0.48f, 0.64f, 0.48f, Color(0xFFFFD54F), Color(0xFF40E8FF), 0.08f + fastPulse * 0.20f)
        }
        if ("anchor_circuit" in tags) {
            radialGlow(0.50f, 0.64f, 0.52f, Color(0xFF40E8FF), Color(0xFF00B8D4), 0.08f + slowBreath * 0.14f)
        }
        if ("foundry_magma" in tags || "dock_embers" in tags) {
            radialGlow(0.50f, 0.68f, 0.56f, Color(0xFFFF6D00), Color(0xFFFF3D00), 0.07f + slowBreath * 0.13f)
        }
        if ("anvil_lattice" in tags || "outer_shield" in tags) {
            radialGlow(0.50f, 0.50f, 0.50f, Color(0xFFFFD740), Color(0xFF40E8FF), 0.08f + slowBreath * 0.16f)
        }
        if ("stasis_lunge" in tags) {
            radialGlow(0.50f, 0.38f, 0.50f, Color(0xFF80F8FF), Color(0xFF2979FF), 0.08f + slowBreath * 0.16f)
        }
        if ("void_tear" in tags) {
            radialGlow(0.50f, 0.36f, 0.54f, Color(0xFFB388FF), Color(0xFF40E8FF), 0.08f + slowBreath * 0.18f)
        }
        if ("campfire_warmth" in tags) {
            radialGlow(0.48f, 0.58f, 0.46f, Color(0xFF40E8FF), Color(0xFF00B8D4), 0.06f + slowBreath * 0.13f)
        }
        if ("silence_radiance" in tags) {
            radialGlow(0.50f, 0.30f, 0.56f, Color.White, Color(0xFFB388FF), 0.08f + slowBreath * 0.18f)
        }

        // 8. Live Reactive Field Driven by Player Touch/Hold (`interactionProgress` 0..1)
        if (interaction != null) {
            val p = interactionProgress.coerceIn(0f, 1f)
            val focal = Offset(
                w * interaction.anchorX.toFloat().coerceIn(0.12f, 0.88f),
                h * interaction.anchorY.toFloat().coerceIn(0.18f, 0.86f)
            )
            when (interaction.effectStyle) {
                CinematicInteractionEffect.BRASS_CONDUIT,
                CinematicInteractionEffect.FORGE_STRIKE -> {
                    if (p > 0.01f) {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    CarbonCinemaDesign.brass.copy(alpha = 0.34f * p),
                                    CarbonCinemaDesign.cyan.copy(alpha = 0.18f * p),
                                    Color.Transparent
                                ),
                                center = focal,
                                radius = maxDim * (0.18f + 0.34f * p)
                            )
                        )
                        // Contracting harmonic lock rings converging into the launch breech
                        for (ring in 0 until 3) {
                            val ringPhase = ((1f - p) + ring * 0.22f) % 1f
                            val r = (38f + ringPhase * 165f).dp.toPx()
                            drawCircle(
                                color = (if (ring % 2 == 0) CarbonCinemaDesign.brass else CarbonCinemaDesign.cyan)
                                    .copy(alpha = p * (1f - ringPhase) * 0.55f),
                                radius = r,
                                center = focal,
                                style = Stroke(width = (1.4f + p * 1.4f).dp.toPx())
                            )
                        }
                    }
                }

                CinematicInteractionEffect.CRYO_FROST -> {
                    // Base cold mist + frost physically creeping inward (or descending canopy on PULL_DOWN)
                    val baseMist = 0.10f + slowBreath * 0.08f
                    val creepRadius = maxDim * (0.86f - p * 0.38f)
                    if (interaction.kind == CinematicInteractionKind.PULL_DOWN && p > 0.01f) {
                        val curtainBottom = h * (0.06f + p * 0.94f)
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFFD6F7FF).copy(alpha = 0.42f * p),
                                    Color(0xFF7FE6FF).copy(alpha = 0.24f * p),
                                    Color(0xFFE8FBFF).copy(alpha = 0.56f * p)
                                ),
                                startY = 0f,
                                endY = curtainBottom
                            ),
                            topLeft = Offset.Zero,
                            size = Size(w, curtainBottom)
                        )
                        // Frosted glass leading edge seal bar descending with thumb
                        drawLine(
                            color = Color(0xFFE8FBFF).copy(alpha = 0.72f * p),
                            start = Offset(0f, curtainBottom),
                            end = Offset(w, curtainBottom),
                            strokeWidth = 2.5.dp.toPx()
                        )
                    }
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xFF7FE6FF).copy(alpha = baseMist + p * 0.28f),
                                Color(0xFFE0F7FF).copy(alpha = (0.18f + p * 0.56f).coerceIn(0f, 0.76f))
                            ),
                            center = Offset(w * 0.50f, h * 0.42f),
                            radius = creepRadius
                        )
                    )
                    if (p > 0.05f) {
                        // Crystalline rime needles advancing from viewport edges
                        for (k in 0 until 28) {
                            val edgeAngle = (k / 28.0) * 2.0 * PI
                            val outerDist = maxDim * 0.56f
                            val innerDist = maxDim * (0.54f - p * 0.24f - (k % 3) * 0.025f)
                            val cx = w * 0.5f
                            val cy = h * 0.46f
                            val start = Offset(
                                cx + cos(edgeAngle).toFloat() * outerDist,
                                cy + sin(edgeAngle).toFloat() * outerDist
                            )
                            val end = Offset(
                                cx + cos(edgeAngle).toFloat() * innerDist,
                                cy + sin(edgeAngle).toFloat() * innerDist
                            )
                            drawLine(
                                color = Color(0xFFDFF9FF).copy(alpha = p * 0.36f),
                                start = start,
                                end = end,
                                strokeWidth = (1.2f + (k % 2) * 0.9f).dp.toPx()
                            )
                        }
                    }
                }

                CinematicInteractionEffect.CRYO_THAW -> {
                    // Inverse of CRYO_FROST: starts sealed in 20-year frost and cracks open outward
                    val remaining = (1f - p).coerceIn(0f, 1f)
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                CarbonCinemaDesign.brass.copy(alpha = p * 0.18f),
                                Color(0xFF7FE6FF).copy(alpha = remaining * 0.28f),
                                Color(0xFFE0F7FF).copy(alpha = remaining * 0.62f)
                            ),
                            center = focal,
                            radius = maxDim * (0.48f + p * 0.36f)
                        )
                    )
                }

                CinematicInteractionEffect.ARC_STEADY,
                CinematicInteractionEffect.BRACE_IMPACT,
                CinematicInteractionEffect.SOURCE_CHORD,
                CinematicInteractionEffect.HARMONIC_CHARGE -> {
                    val accent = CarbonCinemaDesign.parseAccent(interaction.accentHex, interaction.effectStyle)
                    if (p > 0.01f) {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.28f * p),
                                    Color.Transparent
                                ),
                                center = focal,
                                radius = maxDim * (0.16f + 0.28f * p)
                            )
                        )
                        val spread = (1f - p) * 28.dp.toPx()
                        drawCircle(
                            color = accent.copy(alpha = 0.45f * p),
                            radius = 52.dp.toPx() + spread,
                            center = Offset(focal.x - spread * 0.4f, focal.y),
                            style = Stroke(width = 1.6.dp.toPx())
                        )
                        drawCircle(
                            color = CarbonCinemaDesign.ivory.copy(alpha = 0.38f * p),
                            radius = 52.dp.toPx() + spread * 0.5f,
                            center = Offset(focal.x + spread * 0.4f, focal.y),
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                    }
                }
            }
        }
    }
}

/**
 * Diegetic Carbon tactile prompt (`SWIPE_UP`, `PULL_DOWN`, `SLIDE_ALIGN`, `HOLD`, or `TAP`)
 * anchored over the artwork's focal mechanism while driven by full-canvas gestures.
 */
@Composable
fun CarbonTactileInteractionPrompt(
    interaction: CinematicInteraction,
    progress: Float,
    isPressed: Boolean,
    largeTouchTargets: Boolean,
    showDesktopKeyHint: Boolean,
    onAccessibilityActivate: (() -> Unit)?,
    modifier: Modifier = Modifier,
    desktopKeyHint: String? = null
) {
    val accent = remember(interaction.accentHex, interaction.effectStyle) {
        CarbonCinemaDesign.parseAccent(interaction.accentHex, interaction.effectStyle)
    }
    val pulse by rememberInfiniteTransition(label = "carbon_reticle_pulse").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 1250, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "reticle_beacon"
    )
    val clamped = progress.coerceIn(0f, 1f)
    val activeColor = if (clamped >= 0.94f) CarbonCinemaDesign.phosphor else accent
    val releasingStasis = interaction.effectStyle == CinematicInteractionEffect.CRYO_THAW &&
        interaction.kind == CinematicInteractionKind.SWIPE_UP
    val widgetWidthDp = when (interaction.kind) {
        CinematicInteractionKind.SLIDE_ALIGN -> 236.dp
        CinematicInteractionKind.PULL_DOWN -> 176.dp
        CinematicInteractionKind.SWIPE_UP -> if (releasingStasis) 176.dp else 72.dp
        else -> if (largeTouchTargets) 94.dp else 80.dp
    }
    val widgetHeightDp = when (interaction.kind) {
        CinematicInteractionKind.SWIPE_UP -> if (releasingStasis) 144.dp else 150.dp
        CinematicInteractionKind.PULL_DOWN -> 144.dp
        CinematicInteractionKind.SLIDE_ALIGN -> 64.dp
        else -> if (largeTouchTargets) 94.dp else 80.dp
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val maxW = constraints.maxWidth.toFloat()
        val maxH = constraints.maxHeight.toFloat()
        val blockW = with(density) { 256.dp.toPx() }
        val blockH = with(density) { (widgetHeightDp + 58.dp).toPx() }
        val targetCenterX = (maxW * interaction.anchorX.toFloat()).coerceIn(blockW * 0.5f + 16f, (maxW - blockW * 0.5f - 16f).coerceAtLeast(blockW * 0.5f + 16f))
        val targetCenterY = (maxH * interaction.anchorY.toFloat()).coerceIn(blockH * 0.5f + 48f, (maxH - blockH * 0.5f - 36f).coerceAtLeast(blockH * 0.5f + 48f))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .width(256.dp)
                .offset {
                    IntOffset(
                        x = (targetCenterX - blockW * 0.5f).roundToInt(),
                        y = (targetCenterY - blockH * 0.5f).roundToInt()
                    )
                }
                .then(
                    if (onAccessibilityActivate == null) Modifier.clearAndSetSemantics { }
                    else Modifier.semantics(mergeDescendants = true) {
                        role = Role.Button
                        contentDescription = interaction.prompt
                        onClick(label = interaction.prompt) {
                            onAccessibilityActivate()
                            true
                        }
                    }
                )
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .width(widgetWidthDp)
                    .height(widgetHeightDp)
                    .graphicsLayer {
                        val pressScale = if (isPressed && !interaction.kind.isDirectionalDrag) (1.04f + clamped * 0.06f) else 1.0f
                        scaleX = pressScale
                        scaleY = pressScale
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Reopen the same latch in reverse. Input and accessibility stay swipe-up.
                    if (releasingStasis) drawContext.transform.scale(1f, -1f, center)
                    when (if (releasingStasis) CinematicInteractionKind.PULL_DOWN else interaction.kind) {
                        CinematicInteractionKind.SWIPE_UP -> {
                            // Machined vertical launch rail with flowing upward chevrons & brass shuttle
                            val cx = size.width * 0.5f
                            val trackW = 28.dp.toPx()
                            val padY = 14.dp.toPx()
                            val trackTop = padY
                            val trackBottom = size.height - padY
                            val trackH = (trackBottom - trackTop).coerceAtLeast(1f)
                            val handleY = trackBottom - clamped * trackH

                            // Gunmetal channel
                            drawRoundRect(
                                color = CarbonCinemaDesign.gunmetalSolid.copy(alpha = 0.88f),
                                topLeft = Offset(cx - trackW * 0.5f, trackTop - 6.dp.toPx()),
                                size = Size(trackW, trackH + 12.dp.toPx()),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx())
                            )
                            drawRoundRect(
                                color = CarbonCinemaDesign.steelBorder,
                                topLeft = Offset(cx - trackW * 0.5f, trackTop - 6.dp.toPx()),
                                size = Size(trackW, trackH + 12.dp.toPx()),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx()),
                                style = Stroke(width = 1.2.dp.toPx())
                            )

                            // Energized conduit fill below shuttle
                            if (clamped > 0.01f) {
                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(activeColor.copy(alpha = 0.85f), activeColor.copy(alpha = 0.25f)),
                                        startY = handleY,
                                        endY = trackBottom
                                    ),
                                    topLeft = Offset(cx - trackW * 0.26f, handleY),
                                    size = Size(trackW * 0.52f, (trackBottom - handleY).coerceAtLeast(1f)),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx())
                                )
                            }

                            // Side calibration ticks
                            for (i in 0..8) {
                                val ty = trackBottom - (i / 8f) * trackH
                                val lit = (i / 8f) <= clamped && clamped > 0.01f
                                val tLen = if (i % 4 == 0) 7.dp.toPx() else 4.dp.toPx()
                                val tCol = if (lit) activeColor else CarbonCinemaDesign.steelBorder
                                drawLine(tCol, Offset(cx - trackW * 0.5f - tLen - 3.dp.toPx(), ty), Offset(cx - trackW * 0.5f - 3.dp.toPx(), ty), 1.3.dp.toPx())
                                drawLine(tCol, Offset(cx + trackW * 0.5f + 3.dp.toPx(), ty), Offset(cx + trackW * 0.5f + tLen + 3.dp.toPx(), ty), 1.3.dp.toPx())
                            }

                            // 3 animated upward chevron pulses guiding the thumb up the rail
                            for (c in 0 until 3) {
                                val phase = (pulse + c / 3f) % 1f
                                val cy = trackBottom - phase * trackH
                                if (cy < handleY - 12.dp.toPx()) {
                                    val a = sin(phase * PI).toFloat().coerceIn(0f, 1f) * 0.85f
                                    val chevW = 7.dp.toPx()
                                    val chevH = 4.5.dp.toPx()
                                    val pth = Path().apply {
                                        moveTo(cx - chevW, cy + chevH)
                                        lineTo(cx, cy)
                                        lineTo(cx + chevW, cy + chevH)
                                    }
                                    drawPath(pth, activeColor.copy(alpha = a), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                                }
                            }

                            // Top lock cap
                            drawLine(activeColor.copy(alpha = 0.85f), Offset(cx - 12.dp.toPx(), trackTop - 6.dp.toPx()), Offset(cx + 12.dp.toPx(), trackTop - 6.dp.toPx()), 2.4.dp.toPx())

                            // Machined shuttle grip
                            val gw = 44.dp.toPx()
                            val gh = 22.dp.toPx()
                            drawRoundRect(
                                color = CarbonCinemaDesign.graphite,
                                topLeft = Offset(cx - gw * 0.5f, handleY - gh * 0.5f),
                                size = Size(gw, gh),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx())
                            )
                            drawRoundRect(
                                color = activeColor,
                                topLeft = Offset(cx - gw * 0.5f, handleY - gh * 0.5f),
                                size = Size(gw, gh),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx()),
                                style = Stroke(width = 1.8.dp.toPx())
                            )
                            val tip = Path().apply {
                                moveTo(cx - 6.dp.toPx(), handleY + 2.dp.toPx())
                                lineTo(cx, handleY - 4.dp.toPx())
                                lineTo(cx + 6.dp.toPx(), handleY + 2.dp.toPx())
                            }
                            drawPath(tip, activeColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                        }

                        CinematicInteractionKind.PULL_DOWN -> {
                            // Twin-rail descending cryo canopy latch bar
                            val cx = size.width * 0.5f
                            val railOffset = 52.dp.toPx()
                            val padY = 14.dp.toPx()
                            val trackTop = padY
                            val trackBottom = size.height - padY
                            val trackH = (trackBottom - trackTop).coerceAtLeast(1f)
                            val handleY = trackTop + clamped * trackH

                            // Frosted veil descending between the twin rails
                            if (clamped > 0.01f) {
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(activeColor.copy(alpha = 0.14f), activeColor.copy(alpha = 0.34f)),
                                        startY = trackTop,
                                        endY = handleY
                                    ),
                                    topLeft = Offset(cx - railOffset, trackTop),
                                    size = Size(railOffset * 2f, (handleY - trackTop).coerceAtLeast(1f))
                                )
                            }

                            // Twin vertical guide rails
                            listOf(cx - railOffset, cx + railOffset).forEach { rx ->
                                drawLine(CarbonCinemaDesign.steelBorder, Offset(rx, trackTop), Offset(rx, trackBottom), 2.5.dp.toPx())
                                if (clamped > 0.01f) {
                                    drawLine(activeColor, Offset(rx, trackTop), Offset(rx, handleY), 2.5.dp.toPx())
                                }
                            }

                            // Animated downward chevrons guiding thumb pull
                            for (c in 0 until 3) {
                                val phase = (pulse + c / 3f) % 1f
                                val cy = trackTop + phase * trackH
                                if (cy > handleY + 14.dp.toPx()) {
                                    val a = sin(phase * PI).toFloat().coerceIn(0f, 1f) * 0.85f
                                    val chevW = 9.dp.toPx()
                                    val chevH = 5.dp.toPx()
                                    val pth = Path().apply {
                                        moveTo(cx - chevW, cy - chevH)
                                        lineTo(cx, cy)
                                        lineTo(cx + chevW, cy - chevH)
                                    }
                                    drawPath(pth, activeColor.copy(alpha = a), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                                }
                            }

                            // Bottom lock anvil
                            drawLine(activeColor.copy(alpha = 0.65f), Offset(cx - railOffset - 6.dp.toPx(), trackBottom), Offset(cx + railOffset + 6.dp.toPx(), trackBottom), 2.dp.toPx())

                            // Horizontal Carbon pull-bar handle
                            val barW = railOffset * 2f + 22.dp.toPx()
                            val barH = 24.dp.toPx()
                            drawRoundRect(
                                color = CarbonCinemaDesign.gunmetalSolid.copy(alpha = 0.94f),
                                topLeft = Offset(cx - barW * 0.5f, handleY - barH * 0.5f),
                                size = Size(barW, barH),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx())
                            )
                            drawRoundRect(
                                color = activeColor,
                                topLeft = Offset(cx - barW * 0.5f, handleY - barH * 0.5f),
                                size = Size(barW, barH),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx()),
                                style = Stroke(width = 1.8.dp.toPx())
                            )
                            // Center downward grip ribs
                            for (g in -1..1) {
                                val gx = cx + g * 12.dp.toPx()
                                drawLine(activeColor.copy(alpha = 0.85f), Offset(gx, handleY - 5.dp.toPx()), Offset(gx, handleY + 5.dp.toPx()), 1.8.dp.toPx())
                            }
                        }

                        CinematicInteractionKind.SLIDE_ALIGN -> {
                            // Horizontal Carbon vernier waveform aligner
                            val padX = 18.dp.toPx()
                            val cy = size.height * 0.5f
                            val leftX = padX
                            val rightX = size.width - padX
                            val trackW = (rightX - leftX).coerceAtLeast(1f)
                            val handleX = leftX + clamped * trackW

                            // Recessed instrument chassis
                            drawRoundRect(
                                color = CarbonCinemaDesign.gunmetalSolid.copy(alpha = 0.90f),
                                topLeft = Offset(4.dp.toPx(), 6.dp.toPx()),
                                size = Size(size.width - 8.dp.toPx(), size.height - 12.dp.toPx()),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx())
                            )
                            drawRoundRect(
                                color = CarbonCinemaDesign.steelBorder,
                                topLeft = Offset(4.dp.toPx(), 6.dp.toPx()),
                                size = Size(size.width - 8.dp.toPx(), size.height - 12.dp.toPx()),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx()),
                                style = Stroke(width = 1.2.dp.toPx())
                            )

                            // Live dual sine wave: jittery out-of-phase at 0%, snapping into pure lock at 100%
                            val instability = (1f - clamped).coerceIn(0f, 1f)
                            val wavePathA = Path()
                            val wavePathB = Path()
                            val steps = 36
                            for (s in 0..steps) {
                                val u = s / steps.toFloat()
                                val x = leftX + u * trackW
                                val amp = 10.dp.toPx() * (0.45f + 0.55f * instability)
                                val yA = cy + sin((u * 4.0 * PI + pulse * 2.0 * PI)).toFloat() * amp
                                val yB = cy + sin((u * 4.0 * PI + pulse * 2.0 * PI + instability * 2.4)).toFloat() * amp
                                if (s == 0) {
                                    wavePathA.moveTo(x, yA)
                                    wavePathB.moveTo(x, yB)
                                } else {
                                    wavePathA.lineTo(x, yA)
                                    wavePathB.lineTo(x, yB)
                                }
                            }
                            drawPath(wavePathA, activeColor.copy(alpha = 0.72f), style = Stroke(width = 1.8.dp.toPx()))
                            drawPath(wavePathB, CarbonCinemaDesign.ivory.copy(alpha = 0.45f + clamped * 0.45f), style = Stroke(width = 1.4.dp.toPx()))

                            // Right target lock bracket
                            drawLine(activeColor, Offset(rightX, cy - 16.dp.toPx()), Offset(rightX, cy + 16.dp.toPx()), 2.2.dp.toPx())

                            // Animated rightward chevron cue
                            if (clamped < 0.85f) {
                                val cxArrow = handleX + 18.dp.toPx() + pulse * 22.dp.toPx()
                                if (cxArrow < rightX - 6.dp.toPx()) {
                                    val chev = Path().apply {
                                        moveTo(cxArrow - 5.dp.toPx(), cy - 6.dp.toPx())
                                        lineTo(cxArrow + 2.dp.toPx(), cy)
                                        lineTo(cxArrow - 5.dp.toPx(), cy + 6.dp.toPx())
                                    }
                                    drawPath(chev, activeColor.copy(alpha = (1f - pulse) * 0.9f), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                                }
                            }

                            // Draggable vernier slider knob
                            val kw = 18.dp.toPx()
                            val kh = 34.dp.toPx()
                            drawRoundRect(
                                color = CarbonCinemaDesign.graphite,
                                topLeft = Offset(handleX - kw * 0.5f, cy - kh * 0.5f),
                                size = Size(kw, kh),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx())
                            )
                            drawRoundRect(
                                color = activeColor,
                                topLeft = Offset(handleX - kw * 0.5f, cy - kh * 0.5f),
                                size = Size(kw, kh),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()),
                                style = Stroke(width = 1.8.dp.toPx())
                            )
                        }

                        CinematicInteractionKind.HOLD,
                        CinematicInteractionKind.TAP -> {
                            val center = Offset(size.width * 0.5f, size.height * 0.5f)
                            val outerR = size.minDimension * 0.46f
                            val ringR = size.minDimension * 0.38f

                            if (!isPressed) {
                                drawCircle(
                                    color = accent.copy(alpha = (1f - pulse) * 0.42f),
                                    radius = ringR + pulse * 16.dp.toPx(),
                                    center = center,
                                    style = Stroke(width = 1.4.dp.toPx())
                                )
                            }

                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        CarbonCinemaDesign.graphite.copy(alpha = 0.90f),
                                        CarbonCinemaDesign.gunmetalSolid.copy(alpha = 0.94f)
                                    ),
                                    center = center,
                                    radius = ringR
                                ),
                                radius = ringR,
                                center = center
                            )

                            for (t in 0 until 24) {
                                val angle = (t / 24.0) * 2.0 * PI - PI / 2.0
                                val isCardinal = t % 6 == 0
                                val innerTick = outerR - (if (isCardinal) 5.5.dp else 3.dp).toPx()
                                val lit = (t / 24f) <= clamped && clamped > 0.01f
                                drawLine(
                                    color = when {
                                        lit -> activeColor.copy(alpha = 0.95f)
                                        isCardinal -> accent.copy(alpha = 0.55f)
                                        else -> CarbonCinemaDesign.steelBorder.copy(alpha = 0.85f)
                                    },
                                    start = Offset(center.x + cos(angle).toFloat() * innerTick, center.y + sin(angle).toFloat() * innerTick),
                                    end = Offset(center.x + cos(angle).toFloat() * outerR, center.y + sin(angle).toFloat() * outerR),
                                    strokeWidth = (if (isCardinal) 1.6.dp else 1.dp).toPx()
                                )
                            }

                            drawCircle(
                                color = CarbonCinemaDesign.steelBorder,
                                radius = ringR,
                                center = center,
                                style = Stroke(width = 3.2.dp.toPx())
                            )

                            val sweep = if (interaction.kind == CinematicInteractionKind.TAP) 360f else (clamped * 360f).coerceIn(0f, 360f)
                            if (sweep > 0.5f) {
                                val arcAlpha = if (interaction.kind == CinematicInteractionKind.TAP) 0.48f else 0.96f
                                val topLeft = Offset(center.x - ringR, center.y - ringR)
                                val arcSize = Size(ringR * 2f, ringR * 2f)
                                drawArc(
                                    color = activeColor.copy(alpha = arcAlpha * 0.32f),
                                    startAngle = -90f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Butt)
                                )
                                drawArc(
                                    color = activeColor.copy(alpha = arcAlpha),
                                    startAngle = -90f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Butt)
                                )
                            }

                            val d = (8.5f + clamped * 3.5f).dp.toPx()
                            val diamond = Path().apply {
                                moveTo(center.x, center.y - d)
                                lineTo(center.x + d, center.y)
                                lineTo(center.x, center.y + d)
                                lineTo(center.x - d, center.y)
                                close()
                            }
                            drawPath(path = diamond, color = activeColor.copy(alpha = if (isPressed) 0.92f else 0.28f))
                            drawPath(path = diamond, color = activeColor.copy(alpha = 0.92f), style = Stroke(width = 1.6.dp.toPx()))
                        }
                    }
                }
            }

            // Carbon Prompt Label Capsule with Corner Fiducial Ticks
            Surface(
                color = CarbonCinemaDesign.gunmetal,
                shape = CarbonCinemaDesign.capsuleShape,
                border = BorderStroke(1.dp, activeColor.copy(alpha = if (isPressed) 0.82f else 0.46f)),
                shadowElevation = 8.dp
            ) {
                Box(
                    modifier = Modifier
                        .drawWithContent {
                            drawContent()
                            drawCarbonCornerBrackets(
                                color = activeColor.copy(alpha = 0.72f),
                                bracketLengthPx = 5.dp.toPx(),
                                insetPx = 2.5.dp.toPx(),
                                strokeWidthPx = 1.2.dp.toPx()
                            )
                        }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = when {
                                onAccessibilityActivate != null || !showDesktopKeyHint -> interaction.prompt.uppercase(Locale.US)
                                interaction.kind == CinematicInteractionKind.SWIPE_UP -> "DRAG UP OR HOLD ↑"
                                else -> "DRAG DOWN OR HOLD ↓"
                            },
                            color = if (isPressed) CarbonCinemaDesign.ivory else activeColor,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.8.sp
                            )
                        )
                        if (showDesktopKeyHint && onAccessibilityActivate != null) {
                            val keyHint = desktopKeyHint ?: when (interaction.kind) {
                                CinematicInteractionKind.SWIPE_UP -> "[DRAG UP / ↑ / SPACE]"
                                CinematicInteractionKind.PULL_DOWN -> "[PULL DOWN / ↓ / SPACE]"
                                CinematicInteractionKind.SLIDE_ALIGN -> "[SLIDE RIGHT / → / SPACE]"
                                CinematicInteractionKind.HOLD -> "[HOLD SPACE / CLICK]"
                                CinematicInteractionKind.TAP -> "[SPACE / CLICK]"
                            }
                            Text(
                                text = keyHint,
                                color = CarbonCinemaDesign.muted.copy(alpha = 0.75f),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    letterSpacing = 1.2.sp
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Legacy intro bypass buttons ("Continue" / "Launch signal" / "Seal pod") are intentionally
 * disabled so players experience the tactile swipe/pull gestures directly; screen-reader
 * activation remains available via CarbonTactileInteractionPrompt's accessibility semantics.
 */
fun CinematicUiState.introActionLabel(): String? = null

@Composable
fun CarbonCinemaActionButton(
    label: String,
    showDesktopKeyHint: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        color = CarbonCinemaDesign.gunmetalSolid,
        contentColor = CarbonCinemaDesign.ivory,
        shape = CarbonCinemaDesign.capsuleShape,
        border = BorderStroke(1.dp, CarbonCinemaDesign.brass.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 18.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            if (showDesktopKeyHint) {
                Text(
                    "Enter",
                    color = CarbonCinemaDesign.muted,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.clearAndSetSemantics { }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CarbonRoomSetpieceControls(
    caption: String,
    controlsVisible: Boolean,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
    speaker: String? = null,
    actions: @Composable () -> Unit
) {
    Box(modifier.fillMaxSize()) {
        if (controlsVisible) {
            TextButton(
                onClick = onOpenMenu,
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                    .background(Color(0xDD09121A), androidx.compose.foundation.shape.RoundedCornerShape(24.dp))
            ) {
                Text("Menu", color = CarbonCinemaDesign.ivory)
            }
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color(0xED05080C), Color(0xFF05080C)))
                ).navigationBarsPadding(),
                contentAlignment = Alignment.BottomCenter
            ) {
                Column(
                    Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 44.dp, bottom = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (speaker != null) {
                            Text(
                                speaker.uppercase(),
                                color = CarbonCinemaDesign.brass,
                                letterSpacing = 2.sp,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        Text(
                            caption,
                            color = CarbonCinemaDesign.ivory,
                            textAlign = TextAlign.Center,
                            style = if (speaker == null) MaterialTheme.typography.bodyLarge
                                else MaterialTheme.typography.titleLarge
                        )
                    }
                    FlowRow(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) { actions() }
                }
            }
        }
    }
}

/**
 * Centered theatrical title plate (`SECTOR 9 // TWENTY YEARS EARLIER`) with Carbon brass/cyan rule.
 */
@Composable
fun CarbonCinemaTitlePlate(
    text: String,
    modifier: Modifier = Modifier
) {
    val parts = remember(text) { text.split("//", limit = 2).map(String::trim) }
    val primary = parts.firstOrNull().orEmpty()
    val secondary = parts.getOrNull(1).orEmpty()
    val shadow = Shadow(
        color = Color.Black.copy(alpha = 0.94f),
        offset = Offset(0f, 3f),
        blurRadius = 14f
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = primary,
            color = CarbonCinemaDesign.ivory,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 5.5.sp,
                shadow = shadow
            )
        )
        Canvas(modifier = Modifier.width(124.dp).height(6.dp)) {
            val cy = size.height * 0.5f
            val cx = size.width * 0.5f
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, CarbonCinemaDesign.cyan.copy(alpha = 0.85f), Color.Transparent)
                ),
                start = Offset(0f, cy),
                end = Offset(size.width, cy),
                strokeWidth = 1.4.dp.toPx()
            )
            val r = 2.5.dp.toPx()
            val diamond = Path().apply {
                moveTo(cx, cy - r)
                lineTo(cx + r, cy)
                lineTo(cx, cy + r)
                lineTo(cx - r, cy)
                close()
            }
            drawPath(diamond, CarbonCinemaDesign.brass)
        }
        if (secondary.isNotBlank()) {
            Text(
                text = secondary,
                color = CarbonCinemaDesign.cyan.copy(alpha = 0.92f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 3.4.sp,
                    shadow = shadow
                )
            )
        }
    }
}

/**
 * Carbon industrial hazard / PA telemetry strip (`ALERT_STRIP` & `SYSTEM`).
 */
@Composable
fun CarbonCinemaAlertStrip(
    speaker: String?,
    text: String,
    showAdvanceCue: Boolean,
    isSystemStyle: Boolean = false,
    modifier: Modifier = Modifier
) {
    val alertColor = if (isSystemStyle) CarbonCinemaDesign.brass else CarbonCinemaDesign.crimson
    val pulse by rememberInfiniteTransition(label = "carbon_alert_pulse").animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 460, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "alert_dot_alpha"
    )

    Surface(
        modifier = modifier
            .widthIn(max = 660.dp)
            .fillMaxWidth(),
        color = CarbonCinemaDesign.gunmetal,
        shape = CarbonCinemaDesign.stripShape,
        border = BorderStroke(1.dp, alertColor.copy(alpha = 0.58f)),
        shadowElevation = 10.dp
    ) {
        Row(
            modifier = Modifier
                .drawWithContent {
                    drawContent()
                    drawCarbonCornerBrackets(
                        color = alertColor.copy(alpha = 0.70f),
                        bracketLengthPx = 6.dp.toPx(),
                        insetPx = 3.dp.toPx(),
                        strokeWidthPx = 1.2.dp.toPx()
                    )
                }
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(alertColor.copy(alpha = pulse))
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                speaker?.takeIf { it.isNotBlank() }?.let { tag ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(alertColor.copy(alpha = pulse))
                        )
                        Text(
                            text = tag.uppercase(Locale.US),
                            color = alertColor,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.0.sp
                            )
                        )
                    }
                }
                Text(
                    text = text,
                    color = CarbonCinemaDesign.ivory,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp,
                        lineHeight = 21.sp
                    )
                )
            }
            if (showAdvanceCue) {
                Text(
                    text = "▸",
                    color = alertColor.copy(alpha = 0.45f + pulse * 0.55f),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

/**
 * Borderless theatrical subtitle (`SUBTITLE`) with typewriter support and minimal Carbon advance chevron.
 */
@Composable
fun CarbonCinemaSubtitle(
    speaker: String?,
    text: String,
    stepKey: String,
    isDialogue: Boolean,
    instantReveal: Boolean,
    revealAllRequest: Int,
    showAdvanceCue: Boolean,
    onRevealFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    var revealedCount by remember(stepKey, text, instantReveal) {
        mutableIntStateOf(if (instantReveal) text.length else 0)
    }
    val revealFinished = revealedCount >= text.length
    val latestOnRevealFinished by rememberUpdatedState(onRevealFinished)

    LaunchedEffect(stepKey, text, instantReveal) {
        if (instantReveal || text.isBlank()) {
            revealedCount = text.length
            return@LaunchedEffect
        }
        revealedCount = 0
        for (i in text.indices) {
            if (revealedCount >= text.length) return@LaunchedEffect
            revealedCount = i + 1
            delay(14L)
        }
    }
    LaunchedEffect(stepKey, revealAllRequest) {
        if (revealAllRequest > 0) revealedCount = text.length
    }
    LaunchedEffect(stepKey, revealFinished) {
        if (revealFinished) latestOnRevealFinished()
    }

    val cueAlpha by rememberInfiniteTransition(label = "subtitle_cue").animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 850, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "subtitle_cue_alpha"
    )
    val shadow = Shadow(
        color = Color.Black.copy(alpha = 0.96f),
        offset = Offset(0f, 2.5f),
        blurRadius = 12f
    )
    val formattedFull = if (isDialogue) "“$text”" else text
    val visibleChars = if (isDialogue && revealedCount > 0) {
        (revealedCount + if (revealFinished) 2 else 1).coerceAtMost(formattedFull.length)
    } else {
        revealedCount.coerceIn(0, formattedFull.length)
    }

    Column(
        modifier = modifier
            .widthIn(max = 660.dp)
            .fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        speaker?.takeIf { it.isNotBlank() }?.let { tag ->
            Text(
                text = tag.uppercase(Locale.US),
                color = CarbonCinemaDesign.cyan.copy(alpha = 0.88f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.6.sp,
                    shadow = shadow
                )
            )
        }
        Box(contentAlignment = Alignment.Center) {
            // Invisible full text reserves exact height so lines never jump during typewriter reveal
            Text(
                text = formattedFull,
                color = Color.Transparent,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = if (isDialogue) FontWeight.Medium else FontWeight.Normal,
                    fontStyle = if (isDialogue) FontStyle.Normal else FontStyle.Italic,
                    fontSize = 19.sp,
                    lineHeight = 28.sp,
                    letterSpacing = 0.35.sp
                ),
                modifier = Modifier.clearAndSetSemantics { }
            )
            Text(
                text = typewriterText(formattedFull, visibleChars),
                color = CarbonCinemaDesign.ivory.copy(alpha = 0.97f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = if (isDialogue) FontWeight.Medium else FontWeight.Normal,
                    fontStyle = if (isDialogue) FontStyle.Normal else FontStyle.Italic,
                    fontSize = 19.sp,
                    lineHeight = 28.sp,
                    letterSpacing = 0.35.sp,
                    shadow = shadow
                )
            )
        }
        if (showAdvanceCue && revealFinished) {
            Text(
                text = "▸",
                color = CarbonCinemaDesign.brass.copy(alpha = cueAlpha),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    shadow = shadow
                )
            )
        } else if (showAdvanceCue) {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * Carbon matte narration slate (`NARRATION`) replacing the legacy `28.dp` Neon bubble card.
 */
@Composable
fun CarbonNarrationSlate(
    text: String,
    stepKey: String,
    revealAllRequest: Int,
    onRevealFinished: () -> Unit,
    showAdvanceCue: Boolean,
    modifier: Modifier = Modifier
) {
    var revealedCount by remember(stepKey, text) { mutableIntStateOf(0) }
    val revealFinished = revealedCount >= text.length
    val latestOnRevealFinished by rememberUpdatedState(onRevealFinished)

    LaunchedEffect(stepKey, text) {
        revealedCount = 0
        if (text.isBlank()) {
            revealedCount = text.length
            return@LaunchedEffect
        }
        for (index in text.indices) {
            if (revealedCount >= text.length) return@LaunchedEffect
            revealedCount = index + 1
            delay(12L)
        }
    }
    LaunchedEffect(stepKey, revealAllRequest) {
        if (revealAllRequest > 0) revealedCount = text.length
    }
    LaunchedEffect(stepKey, revealFinished) {
        if (revealFinished) latestOnRevealFinished()
    }

    val cuePulse by rememberInfiniteTransition(label = "carbon_slate_cue").animateFloat(
        initialValue = 0.40f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "slate_cue_alpha"
    )
    val narrationStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = 18.sp,
        fontStyle = FontStyle.Italic,
        lineHeight = 26.sp,
        letterSpacing = 0.25.sp
    )

    Surface(
        modifier = modifier
            .widthIn(max = 700.dp)
            .fillMaxWidth(0.92f),
        color = CarbonCinemaDesign.gunmetal,
        shape = CarbonCinemaDesign.slateShape,
        border = BorderStroke(1.dp, CarbonCinemaDesign.steelBorder),
        shadowElevation = 14.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            CarbonCinemaDesign.graphite.copy(alpha = 0.55f),
                            Color.Transparent
                        )
                    )
                )
                .drawWithContent {
                    drawContent()
                    drawCarbonCornerBrackets(
                        color = CarbonCinemaDesign.cyan.copy(alpha = 0.52f),
                        bracketLengthPx = 7.dp.toPx(),
                        insetPx = 3.5.dp.toPx(),
                        strokeWidthPx = 1.2.dp.toPx()
                    )
                }
                .padding(horizontal = 22.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = text,
                    color = Color.Transparent,
                    style = narrationStyle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clearAndSetSemantics { }
                )
                Text(
                    text = typewriterText(text, revealedCount.coerceIn(0, text.length)),
                    color = CarbonCinemaDesign.ivory.copy(alpha = 0.94f),
                    style = narrationStyle,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (showAdvanceCue) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (revealFinished) "CONTINUE ▸" else "▸",
                        color = CarbonCinemaDesign.brass.copy(alpha = if (revealFinished) cuePulse else 0.35f),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp
                        )
                    )
                }
            }
        }
    }
}

/**
 * Carbon location plate (`LOCATION`).
 */
@Composable
fun CarbonLocationPlate(
    text: String,
    modifier: Modifier = Modifier
) {
    val parts = remember(text) { text.split("//", limit = 2).map(String::trim) }
    val location = parts.firstOrNull().orEmpty()
    val time = parts.getOrNull(1).orEmpty()

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = CarbonCinemaDesign.gunmetal,
            contentColor = CarbonCinemaDesign.ivory,
            shape = CarbonCinemaDesign.slateShape,
            border = BorderStroke(1.dp, CarbonCinemaDesign.steelBorder),
            shadowElevation = 12.dp,
            modifier = Modifier.widthIn(min = 260.dp, max = 500.dp)
        ) {
            Column(
                modifier = Modifier
                    .drawWithContent {
                        drawContent()
                        drawCarbonCornerBrackets(
                            color = CarbonCinemaDesign.cyan.copy(alpha = 0.65f),
                            bracketLengthPx = 7.dp.toPx(),
                            insetPx = 3.5.dp.toPx(),
                            strokeWidthPx = 1.2.dp.toPx()
                        )
                    }
                    .padding(horizontal = 26.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = location,
                    color = CarbonCinemaDesign.ivory,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.0.sp
                    )
                )
                Box(
                    modifier = Modifier
                        .width(72.dp)
                        .height(1.5.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, CarbonCinemaDesign.brass.copy(alpha = 0.85f), Color.Transparent)
                            )
                        )
                )
                if (time.isNotBlank()) {
                    Text(
                        text = time,
                        color = CarbonCinemaDesign.cyan.copy(alpha = 0.88f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.6.sp
                        )
                    )
                }
            }
        }
    }
}

/**
 * Tactile Carbon `HOLD TO SKIP` capsule with live fill progress bar (`620ms` hold).
 * Also exposes standard single-click accessibility semantics (`Skip intro` / `Skip cinematic`).
 */
@Composable
fun CarbonHoldToSkipCapsule(
    sceneId: String,
    onSkip: () -> Unit,
    onHoldTick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val latestOnSkip by rememberUpdatedState(onSkip)
    val latestOnHoldTick by rememberUpdatedState(onHoldTick)
    var holding by remember(sceneId) { mutableStateOf(false) }
    var skipProgress by remember(sceneId) { mutableFloatStateOf(0f) }

    LaunchedEffect(sceneId, holding) {
        if (holding) {
            latestOnHoldTick()
            var lastNanos = withFrameNanos { it }
            while (holding && skipProgress < 1f) {
                val now = withFrameNanos { it }
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
                lastNanos = now
                skipProgress = (skipProgress + dt / 0.62f).coerceIn(0f, 1f)
                if (skipProgress >= 1f) {
                    holding = false
                    latestOnSkip()
                    return@LaunchedEffect
                }
            }
        } else if (skipProgress > 0f) {
            var lastNanos = withFrameNanos { it }
            while (!holding && skipProgress > 0f) {
                val now = withFrameNanos { it }
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
                lastNanos = now
                skipProgress = (skipProgress - dt * 2.8f).coerceIn(0f, 1f)
            }
        }
    }

    val semanticLabel = if (sceneId == "intro_prologue") "Skip intro" else "Skip cinematic"
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .semantics {
                contentDescription = semanticLabel
                role = Role.Button
                onClick(label = "Skip cinematic") {
                    latestOnSkip()
                    true
                }
            }
            .pointerInput(sceneId) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    holding = true
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            event.changes.forEach { it.consume() }
                            if (event.changes.none { it.pressed }) break
                        }
                    } finally {
                        holding = false
                    }
                }
            }
    ) {
        Surface(
            color = CarbonCinemaDesign.gunmetal.copy(alpha = 0.82f),
            shape = CarbonCinemaDesign.capsuleShape,
            border = BorderStroke(
                1.dp,
                if (skipProgress > 0.02f) CarbonCinemaDesign.brass.copy(alpha = 0.78f)
                else CarbonCinemaDesign.steelBorder
            )
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .drawWithContent {
                        if (skipProgress > 0.005f) {
                            drawRect(
                                color = CarbonCinemaDesign.brass.copy(alpha = 0.28f),
                                size = Size(size.width * skipProgress, size.height)
                            )
                            drawLine(
                                color = CarbonCinemaDesign.brass,
                                start = Offset(0f, size.height - 1.5.dp.toPx()),
                                end = Offset(size.width * skipProgress, size.height - 1.5.dp.toPx()),
                                strokeWidth = 2.dp.toPx()
                            )
                        }
                        drawContent()
                    }
                    .padding(horizontal = 13.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "HOLD TO SKIP",
                    color = if (skipProgress > 0.02f) CarbonCinemaDesign.ivory else CarbonCinemaDesign.muted,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.4.sp
                    )
                )
            }
        }
    }
}
