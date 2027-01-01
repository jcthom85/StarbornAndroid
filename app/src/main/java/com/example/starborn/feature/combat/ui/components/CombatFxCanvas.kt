package com.example.starborn.feature.combat.ui.components

import com.example.starborn.domain.combat.CombatClarity.ringStatusLabel
import android.graphics.Paint
import android.graphics.Typeface
import android.os.SystemClock
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.starborn.R
import com.example.starborn.data.local.Theme
import com.example.starborn.domain.combat.CombatState
import com.example.starborn.domain.combat.CombatLogEntry
import com.example.starborn.domain.model.Player
import com.example.starborn.feature.combat.ui.CombatNameFont
import com.example.starborn.feature.combat.viewmodel.CombatFxEvent
import com.example.starborn.feature.combat.viewmodel.CombatController.TimedPromptState
import com.example.starborn.feature.combat.viewmodel.CombatController.TimedWindowType
import com.example.starborn.ui.background.loadAssetImage
import com.example.starborn.ui.background.rememberCachedAssetPainterOrNull
import com.example.starborn.ui.theme.themeColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.*
import kotlin.random.Random

private const val ATTACK_FX_DURATION_MS = com.example.starborn.feature.combat.viewmodel.CombatFxEvent.ATTACK_IMPACT_DURATION_MS

@Composable
fun CombatFxOverlay(
    damageFx: List<DamageFxUi>,
    attackFx: List<AttackHitFxUi>,
    healFx: List<HealFxUi>,
    statusFx: List<StatusFxUi>,
    shieldBreakFx: List<ShieldBreakFxUi>,
    showKnockout: Boolean,
    knockoutFx: KnockoutFxUi? = null,
    shape: Shape,
    modifier: Modifier = Modifier,
    supportFx: List<SupportFxUi> = emptyList(),
    telegraphFx: List<TelegraphFxUi> = emptyList()
) {
    val showSupportHighlight = supportFx.isNotEmpty()
    val showTelegraphHighlight = telegraphFx.isNotEmpty()
    val activeTelegraph = telegraphFx.firstOrNull()
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        if (showSupportHighlight) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(shape)
                    .background(Color(0xFF81C784).copy(alpha = 0.16f))
                    .border(BorderStroke(2.dp, Color(0xFF81C784).copy(alpha = 0.65f)), shape)
            )
        }
        if (showTelegraphHighlight && activeTelegraph != null) {
            val isAethel = activeTelegraph.skillName.lowercase(Locale.getDefault()).contains("aethel") ||
                activeTelegraph.skillName.lowercase(Locale.getDefault()).contains("resonance")
            val baseColor = if (isAethel) Color(0xFFBA68C8) else Color(0xFFFF5252)
            val borderPulse = rememberInfiniteTransition(label = "telegraph_pulse")
            val alphaPulse by borderPulse.animateFloat(
                initialValue = 0.35f,
                targetValue = 0.88f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "telegraph_alpha"
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(shape)
                    .background(baseColor.copy(alpha = 0.10f))
                    .border(BorderStroke(2.4.dp, baseColor.copy(alpha = alphaPulse)), shape)
                    .semantics { contentDescription = "Targeted by ${activeTelegraph.skillName}" }
            )
        }
        if (knockoutFx != null) {
            com.example.starborn.shared.combat.EnemyKnockoutOverlay(
                fxKey = knockoutFx.id,
                tier = knockoutFx.tier,
                theme = knockoutFx.theme,
                durationMs = knockoutFx.durationMs,
                suppressFlashes = LocalCombatFlashesDisabled.current,
                suppressScreenshake = com.example.starborn.shared.combat.LocalConditionMotionDisabled.current,
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(70f)
            )
        } else if (showKnockout) {
            com.example.starborn.shared.combat.EnemyKnockoutOverlay(
                fxKey = "fallback-ko",
                tier = "standard",
                theme = com.example.starborn.shared.combat.BossDeathTheme.INDUSTRIAL,
                durationMs = 520L,
                suppressFlashes = LocalCombatFlashesDisabled.current,
                suppressScreenshake = com.example.starborn.shared.combat.LocalConditionMotionDisabled.current,
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(70f)
            )
        }
        damageFx.forEachIndexed { index, fx ->
            val staggerY = -(index * 22).dp
            val staggerX = if (damageFx.size > 1) ((index % 2) * 16 - 8).dp else 0.dp
            if (fx.linkDamagePrevented > 0 || fx.guardDamagePrevented > 0 || fx.braceDamagePrevented > 0 || fx.element?.equals("blocked", ignoreCase = true) == true) {
                com.example.starborn.ui.combat.DefendedShieldFlashOverlay(
                    eventKey = fx.id,
                    targetId = fx.targetId,
                    braced = fx.braceDamagePrevented > 0,
                    flashesDisabled = LocalCombatFlashesDisabled.current,
                    modifier = Modifier.matchParentSize().zIndex(55f)
                )
            }
            DamageNumberBubble(
                fx = fx,
                showNumbers = LocalShowDamageNumbers.current,
                modifier = Modifier.align(Alignment.Center).offset(x = staggerX, y = staggerY).zIndex(100f + index)
            )
        }
        shieldBreakFx.forEach { fx ->
            ShieldBreakBurst(
                fx = fx,
                modifier = Modifier.align(Alignment.Center).zIndex(60f)
            )
        }
        statusFx.forEachIndexed { index, fx ->
            key(fx.id) {
                if (fx.smokeGuard) {
                    if (!LocalCombatFlashesDisabled.current) {
                        SmokeGuardCloud(Modifier.matchParentSize().clip(shape).testTag("smoke-guard-cloud").zIndex(35f))
                    }
                } else {
                    StatusPulse(
                        fx = fx,
                        modifier = Modifier.align(Alignment.TopCenter).offset(y = (-24 - index * 20).dp).zIndex(80f + index)
                    )
                }
            }
        }
        attackFx.forEach { fx ->
            key(fx.id) {
                AttackHitFx(
                    fx = fx,
                    modifier = Modifier.matchParentSize().zIndex(40f)
                )
            }
        }
        if (LocalShowDamageNumbers.current) {
            healFx.forEachIndexed { index, fx ->
                HealNumberBubble(
                    fx = fx,
                    modifier = Modifier.align(Alignment.Center).offset(y = -(index * 22).dp).zIndex(100f + index)
                )
            }
        }
    }
}

fun attackFxStyleFor(sourceId: String): AttackFxStyle? = when (sourceId) {
    "nova" -> AttackFxStyle.NOVA_LASER
    "zeke" -> AttackFxStyle.ZEKE_PUNCH
    "orion" -> AttackFxStyle.ORION_JEWEL
    "gh0st", "ghost" -> AttackFxStyle.GHOST_SLASH
    "jed" -> AttackFxStyle.KINETIC_IMPACT
    else -> null
}

fun attackFxStyleForSkill(skillId: String?, element: String? = null): AttackFxStyle? {
    val normalizedSkill = skillId?.trim()?.lowercase(Locale.getDefault())?.takeIf { it.isNotEmpty() }
        ?: return null
    val mapped = when (normalizedSkill) {
        "nova_hydraulic_kick",
        "slide_kick",
        "zeke_shatter_blow",
        "zeke_quake_slam",
        "jed_prybar_pin" -> AttackFxStyle.KINETIC_IMPACT

        "nova_arc_tether",
        "zeke_overload_fists" -> AttackFxStyle.SHOCK_ARC

        "nova_cryo_vent",
        "source_art_stasis",
        "orion_stasis_field" -> AttackFxStyle.CRYO_SHATTER

        "nova_plasma_burst",
        "nova_pulse_grenade" -> AttackFxStyle.THERMAL_BLAST

        "orion_sunbeam" -> AttackFxStyle.SOLAR_BEAM

        "orion_prism_lance",
        "gh0st_venom_edge" -> AttackFxStyle.ACID_CORROSION

        "nova_rend_round",
        "scrap_shot",
        "gh0st_headshot",
        "slingshot" -> AttackFxStyle.PRECISION_SHOT

        "gh0st_shadow_flurry",
        "gh0st_phase_counter" -> AttackFxStyle.BLADE_FLURRY

        "nova_blast_wave",
        "source_art_tune_world",
        "gh0st_system_crash",
        "zeke_signal_jammer" -> AttackFxStyle.SOURCE_RESONANCE

        else -> null
    }
    if (mapped != null) return mapped
    return when (element?.trim()?.lowercase(Locale.getDefault())) {
        "shock", "electric", "lightning" -> AttackFxStyle.SHOCK_ARC
        "freeze", "ice", "cryo", "cold" -> AttackFxStyle.CRYO_SHATTER
        "burn", "fire", "plasma", "thermal" -> AttackFxStyle.THERMAL_BLAST
        "acid", "venom", "poison", "corrosive" -> AttackFxStyle.ACID_CORROSION
        "source", "aethel", "void", "arcane" -> AttackFxStyle.SOURCE_RESONANCE
        else -> null
    }
}

fun resolveAttackStyle(
    sourceId: String,
    combatState: CombatState?,
    playerIdSet: Set<String>,
    skillId: String? = null,
    element: String? = null
): AttackFxStyle? {
    attackFxStyleForSkill(skillId, element)?.let { return it }
    val normalized = normalizeAttackSourceId(sourceId)
    val direct = attackFxStyleFor(normalized) ?: attackFxStyleForName(normalized)
    if (direct != null) return direct
    val combatantMatch = combatState?.combatants?.get(sourceId)
        ?: combatState?.combatants?.get(normalized)
        ?: combatState?.combatants?.values?.firstOrNull { state ->
            val id = state.combatant.id.lowercase(Locale.getDefault())
            val name = state.combatant.name.lowercase(Locale.getDefault())
            normalized == id || normalized.contains(id) || normalized.contains(name)
        }
    val fromCombatant = combatantMatch?.combatant?.name?.let { attackFxStyleForName(it) }
        ?: combatantMatch?.combatant?.id?.lowercase(Locale.getDefault())?.let { attackFxStyleFor(it) }
    if (fromCombatant != null) return fromCombatant
    val matchedPlayer = playerIdSet.firstOrNull { playerId ->
        normalized.startsWith(playerId) || normalized.contains(playerId)
    }
    return matchedPlayer?.let { attackFxStyleFor(it) }
}

fun attackFxStyleForName(name: String): AttackFxStyle? {
    val normalized = name.lowercase(Locale.getDefault())
    return when {
        "nova" in normalized -> AttackFxStyle.NOVA_LASER
        "zeke" in normalized -> AttackFxStyle.ZEKE_PUNCH
        "orion" in normalized -> AttackFxStyle.ORION_JEWEL
        "gh0st" in normalized || "ghost" in normalized -> AttackFxStyle.GHOST_SLASH
        "jed" in normalized -> AttackFxStyle.KINETIC_IMPACT
        else -> null
    }
}

fun attackFxDurationFor(style: AttackFxStyle): Long = when (style) {
    AttackFxStyle.BLADE_FLURRY,
    AttackFxStyle.SOLAR_BEAM,
    AttackFxStyle.SOURCE_RESONANCE -> (ATTACK_FX_DURATION_MS * 1.12f).toLong()
    else -> ATTACK_FX_DURATION_MS
}

fun normalizeAttackSourceId(sourceId: String): String {
    val base = sourceId.substringBefore('#')
    val segment = base.substringAfterLast(':').substringAfterLast('/')
    return segment.lowercase(Locale.getDefault()).removePrefix("player_")
}

fun attackFxAssetPath(style: AttackFxStyle): String = when (style) {
    AttackFxStyle.NOVA_LASER -> "images/combat/fx/fx_nova_laser.png"
    AttackFxStyle.ZEKE_PUNCH -> "images/combat/fx/fx_zeke_punch.png"
    AttackFxStyle.ORION_JEWEL -> "images/combat/fx/fx_orion_jewel.png"
    AttackFxStyle.GHOST_SLASH -> "images/combat/fx/fx_ghost_slash.png"
    AttackFxStyle.KINETIC_IMPACT -> "images/combat/fx/fx_kinetic_impact.png"
    AttackFxStyle.SHOCK_ARC -> "images/combat/fx/fx_shock_arc.png"
    AttackFxStyle.CRYO_SHATTER -> "images/combat/fx/fx_cryo_shatter.png"
    AttackFxStyle.THERMAL_BLAST -> "images/combat/fx/fx_thermal_blast.png"
    AttackFxStyle.SOLAR_BEAM -> "images/combat/fx/fx_solar_beam.png"
    AttackFxStyle.ACID_CORROSION -> "images/combat/fx/fx_acid_corrosion.png"
    AttackFxStyle.PRECISION_SHOT -> "images/combat/fx/fx_precision_shot.png"
    AttackFxStyle.BLADE_FLURRY -> "images/combat/fx/fx_blade_flurry.png"
    AttackFxStyle.SOURCE_RESONANCE -> "images/combat/fx/fx_source_resonance.png"
}

private fun impactLightColor(style: AttackFxStyle): Color = when (style) {
    AttackFxStyle.NOVA_LASER -> Color(0xFF6CE7FF)
    AttackFxStyle.ZEKE_PUNCH -> Color(0xFFFFAE42)
    AttackFxStyle.ORION_JEWEL -> Color(0xFFC08BFF)
    AttackFxStyle.GHOST_SLASH -> Color(0xFF7BE8FF)
    AttackFxStyle.KINETIC_IMPACT -> Color(0xFFFFD885)
    AttackFxStyle.SHOCK_ARC -> Color(0xFFFFE45C)
    AttackFxStyle.CRYO_SHATTER -> Color(0xFF8BE8FF)
    AttackFxStyle.THERMAL_BLAST -> Color(0xFFFF6D3B)
    AttackFxStyle.SOLAR_BEAM -> Color(0xFFFFD66B)
    AttackFxStyle.ACID_CORROSION -> Color(0xFFA8F04C)
    AttackFxStyle.PRECISION_SHOT -> Color(0xFF6CE7FF)
    AttackFxStyle.BLADE_FLURRY -> Color(0xFF78E6FF)
    AttackFxStyle.SOURCE_RESONANCE -> Color(0xFFBE8CFF)
}

private fun easeOutCubic(x: Float): Float {
    val inv = 1f - x.coerceIn(0f, 1f)
    return 1f - inv * inv * inv
}

private fun easeOutBackQuick(x: Float): Float {
    val c = x.coerceIn(0f, 1f)
    val c1 = 1.70158f
    val c3 = c1 + 1f
    val u = c - 1f
    return 1f + c3 * u * u * u + c1 * u * u
}

private fun smoothStep(x: Float): Float {
    val c = x.coerceIn(0f, 1f)
    return c * c * (3f - 2f * c)
}

@Composable
fun AttackHitFx(
    fx: AttackHitFxUi,
    modifier: Modifier = Modifier
) {
    val durationMillis = attackFxDurationFor(fx.style)
    val flashesDisabled = LocalCombatFlashesDisabled.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val critBoost = if (fx.critical) 1.16f else 1f
    val maxAlpha = if (flashesDisabled) 0.78f else 1f
    val painter = rememberCachedAssetPainterOrNull(attackFxAssetPath(fx.style))
    val progress = remember(fx.id) { Animatable(0f) }

    LaunchedEffect(fx.id) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMillis.toInt(), easing = LinearEasing)
        )
    }

    val t = progress.value.coerceIn(0f, 1f)
    val fadeIn = smoothStep(t / 0.14f)
    // Finish dissolving cleanly to 0 before removal so there is never an abrupt pop-off.
    val exitT = ((t - 0.54f) / 0.40f).coerceIn(0f, 1f)
    val fadeOut = 1f - smoothStep(exitT)
    val baseAlpha = (fadeIn * fadeOut * maxAlpha).coerceIn(0f, 1f)

    // Keep labels and the original clock while a texture loads. Never flash a placeholder.
    if (painter == null) return

    val dpToPx = density.density
    val pop = easeOutBackQuick((t / 0.28f).coerceIn(0f, 1f))
    val travel = easeOutCubic((t / 0.22f).coerceIn(0f, 1f))
    val exitEase = smoothStep(exitT)

    var scaleX = 1.12f
    var scaleY = 1.12f
    var rotZ = 0f
    var transX = 0f
    var transY = 0f

    when (fx.style) {
        AttackFxStyle.NOVA_LASER -> {
            // Angled bolt travels in from lower-left, punches, then dissipates forward-right.
            val s = 0.58f + 0.56f * pop + 0.08f * exitEase
            scaleX = s; scaleY = s
            transX = (-30f * (1f - travel) + 8f * exitEase) * dpToPx
            transY = (24f * (1f - travel) - 6f * exitEase) * dpToPx
        }
        AttackFxStyle.ZEKE_PUNCH -> {
            // Heavy haymaker surges up-left from lower-right with follow-through twist on exit.
            val s = 0.52f + 0.66f * pop + 0.08f * exitEase
            scaleX = s; scaleY = s
            transX = (26f * (1f - travel) - 8f * exitEase) * dpToPx
            transY = (26f * (1f - travel) - 10f * exitEase) * dpToPx
            rotZ = 9f - 15f * easeOutCubic(t)
        }
        AttackFxStyle.KINETIC_IMPACT -> {
            // Diagonal kick/slam crashes into target and expands outward cleanly as it fades.
            val s = 0.46f + 0.72f * pop + 0.12f * exitEase
            scaleX = s; scaleY = s
            transX = (-26f * (1f - travel) + 8f * exitEase) * dpToPx
            transY = (20f * (1f - travel) - 6f * exitEase) * dpToPx
            rotZ = -10f + 15f * easeOutCubic(t)
        }
        AttackFxStyle.GHOST_SLASH -> {
            // Razor blade arc sweeps diagonally across target and drifts slightly past on exit.
            val s = 0.62f + 0.54f * pop + 0.06f * exitEase
            scaleX = s; scaleY = s
            transX = (-24f * (1f - travel) + 12f * exitEase) * dpToPx
            transY = (18f * (1f - travel) - 10f * exitEase) * dpToPx
            rotZ = -7f + 12f * easeOutCubic(t)
        }
        AttackFxStyle.BLADE_FLURRY -> {
            val s = 0.58f + 0.56f * pop + 0.08f * exitEase
            scaleX = s; scaleY = s
            rotZ = -8f + 14f * easeOutCubic(t)
        }
        AttackFxStyle.SHOCK_ARC -> {
            // High-voltage crackle: snappy entry, mid-hit polarity flicker, tight discharge fade.
            val step = if (t < 0.28f) 0 else if (t < 0.56f) 1 else 2
            val s = (0.76f + 0.40f * easeOutCubic((t / 0.22f).coerceIn(0f, 1f))) * (1f + 0.06f * exitEase)
            scaleX = if (step == 1) -s else s
            scaleY = s
            transX = (if (step == 1) 4f else if (step == 2) -3f else 0f) * dpToPx
            rotZ = if (step == 1) 5f else if (step == 2) -4f else 0f
        }
        AttackFxStyle.CRYO_SHATTER -> {
            // Crystallizes rapidly then expands & spins outward as frost shards dissipate.
            val s = 0.44f + 0.64f * pop + 0.18f * exitEase
            scaleX = s; scaleY = s
            rotZ = -14f + 28f * easeOutCubic(t)
        }
        AttackFxStyle.THERMAL_BLAST -> {
            // Explosive fireball blooms outward and rises slightly as heat dissipates.
            val s = 0.36f + 0.78f * pop + 0.20f * exitEase
            scaleX = s; scaleY = s
            transY = (-12f * easeOutCubic(t)) * dpToPx
            rotZ = -8f + 18f * easeOutCubic(t)
        }
        AttackFxStyle.SOLAR_BEAM -> {
            // Descending solar pillar drops cleanly from above, blooms, then pinches narrow on exit.
            val beamIn = easeOutCubic((t / 0.18f).coerceIn(0f, 1f))
            val pinchOut = 1f - 0.42f * exitEase
            scaleX = (0.56f + 0.60f * beamIn) * pinchOut
            scaleY = 1.26f - 0.08f * t
            transY = (-38f * (1f - beamIn)) * dpToPx
        }
        AttackFxStyle.ACID_CORROSION -> {
            // Splashes outward energetically, then settles downward under gravity as it fades.
            val s = 0.48f + 0.68f * pop + 0.08f * exitEase
            scaleX = s; scaleY = s
            transY = (16f * t * t) * dpToPx
            rotZ = -5f + 9f * easeOutCubic(t)
        }
        AttackFxStyle.PRECISION_SHOT -> {
            // Scope reticle snaps tightly onto target, punches on impact, then widens softly out.
            val lock = easeOutCubic((t / 0.22f).coerceIn(0f, 1f))
            val s = 1.34f - 0.26f * lock + 0.14f * exitEase
            scaleX = s; scaleY = s
        }
        AttackFxStyle.ORION_JEWEL -> {
            // Astral star blooms with celestial rotation and expands softly into starlight on exit.
            val s = 0.46f + 0.68f * pop + 0.14f * exitEase
            scaleX = s; scaleY = s
            rotZ = -24f + 48f * easeOutCubic(t)
        }
        AttackFxStyle.SOURCE_RESONANCE -> {
            // Harmonic pulse expands outward smoothly with rotating phase alignment.
            val s = 0.44f + 0.72f * pop + 0.22f * exitEase
            scaleX = s; scaleY = s
            rotZ = -10f + 22f * easeOutCubic(t)
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Image(
            painter = painter,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    clip = false
                    this.alpha = baseAlpha
                    this.scaleX = scaleX * critBoost
                    this.scaleY = scaleY * critBoost
                    this.rotationZ = rotZ
                    this.translationX = transX
                    this.translationY = transY
                }
        )
        // Secondary staggered echo slash for Blade Flurry so multi-hit flurry feels rapid-fire.
        if (fx.style == AttackFxStyle.BLADE_FLURRY && t > 0.18f) {
            val echoT = ((t - 0.18f) / 0.74f).coerceIn(0f, 1f)
            val echoIn = smoothStep(echoT / 0.20f)
            val echoOut = 1f - smoothStep((echoT - 0.48f) / 0.52f)
            val echoScale = (0.68f + 0.48f * easeOutBackQuick((echoT / 0.28f).coerceIn(0f, 1f))) * critBoost
            Image(
                painter = painter,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        clip = false
                        this.alpha = (echoIn * echoOut * 0.76f * maxAlpha).coerceIn(0f, 1f)
                        this.scaleX = -echoScale
                        this.scaleY = echoScale
                        this.rotationZ = 18f + 14f * echoT
                        this.translationX = 6f * dpToPx
                        this.translationY = -4f * dpToPx
                    }
            )
        }
    }
}

/**
 * Reactive 2.5D floor-plane light pool & expanding ground shockwave rendered beneath an enemy's feet
 * whenever an attack hits, grounding the VFX onto the receding arena plane.
 */
@Composable
fun FloorImpactLightPool(
    attackFx: List<AttackHitFxUi>,
    modifier: Modifier = Modifier
) {
    val active = attackFx.lastOrNull() ?: return
    val flashesDisabled = LocalCombatFlashesDisabled.current
    val intensity = if (flashesDisabled) 0.45f else 1f
    val progress = remember(active.id) { Animatable(0f) }
    LaunchedEffect(active.id) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = attackFxDurationFor(active.style).toInt(), easing = LinearEasing)
        )
    }
    val t = progress.value.coerceIn(0f, 1f)
    val fadeIn = smoothStep(t / 0.14f)
    val fadeOut = 1f - smoothStep((t - 0.35f) / 0.60f)
    val alpha = (fadeIn * fadeOut * intensity).coerceIn(0f, 1f)
    if (alpha <= 0.01f) return
    val color = impactLightColor(active.style)
    val critBoost = if (active.critical) 1.18f else 1f

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val cx = w * 0.5f
        val cy = h * 0.915f
        val expand = easeOutCubic(t)
        val poolRadius = w * (0.28f + 0.26f * expand) * critBoost
        // Perspective-flattened luminous splash across the floor plane
        withTransform({
            scale(scaleX = 1f, scaleY = 0.20f, pivot = Offset(cx, cy))
        }) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.55f * alpha),
                        color.copy(alpha = 0.62f * alpha),
                        color.copy(alpha = 0.18f * alpha),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = poolRadius.coerceAtLeast(1f)
                ),
                radius = poolRadius,
                center = Offset(cx, cy)
            )
        }
    }
}

internal fun AttackFxStyle.trailPath(): String? {
    val name = when (this) {
        AttackFxStyle.NOVA_LASER -> "laser"
        AttackFxStyle.ORION_JEWEL -> "orion"
        AttackFxStyle.SHOCK_ARC -> "shock"
        AttackFxStyle.CRYO_SHATTER -> "cryo"
        AttackFxStyle.THERMAL_BLAST -> "thermal"
        AttackFxStyle.SOLAR_BEAM -> "solar"
        AttackFxStyle.ACID_CORROSION -> "acid"
        AttackFxStyle.PRECISION_SHOT -> "precision"
        AttackFxStyle.SOURCE_RESONANCE -> "source"
        AttackFxStyle.ZEKE_PUNCH, AttackFxStyle.KINETIC_IMPACT,
        AttackFxStyle.GHOST_SLASH, AttackFxStyle.BLADE_FLURRY -> return null
    }
    return "images/combat/trails/$name.png"
}

internal val projectileArtPaths = AttackFxStyle.entries.mapNotNull { it.trailPath() }

@Composable
fun StageProjectileOverlay(
    projectiles: List<StageProjectileFxUi>,
    modifier: Modifier = Modifier
) {
    if (projectiles.isEmpty() || LocalConditionMotionDisabled.current) return
    Box(modifier = modifier) {
        projectiles.forEach { proj ->
            key(proj.id) { StageProjectileItem(proj, Modifier.matchParentSize()) }
        }
    }
}

@Composable
private fun StageProjectileItem(proj: StageProjectileFxUi, modifier: Modifier) {
    val path = proj.style.trailPath() ?: return
    val context = LocalContext.current.applicationContext
    val bitmap = remember(path) { loadAssetImage(context, path)?.asAndroidBitmap() } ?: return
    val origin = if (proj.style == AttackFxStyle.SOLAR_BEAM) Offset(proj.to.x, 0f) else proj.from
    val delta = proj.to - origin
    val distance = delta.getDistance()
    if (distance < 12f) return
    val normal = Offset(-delta.y, delta.x) / distance
    val shock = proj.style == AttackFxStyle.SHOCK_ARC
    val ribbon = proj.style == AttackFxStyle.ORION_JEWEL || proj.style == AttackFxStyle.SOURCE_RESONANCE
    val opacity = if (LocalCombatFlashesDisabled.current) .5f else .94f
    val progress = remember { Animatable(0f) }
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG) }
    val columns = if (ribbon) 16 else 1
    val vertices = remember(columns) { FloatArray((columns + 1) * 4) }
    LaunchedEffect(proj.id) {
        progress.animateTo(1f, tween(durationMillis = 220, easing = LinearEasing))
    }

    // Map the painted texture along the flight path. Both edges follow the same
    // moving endpoints, even for a curved ribbon or a reversed attack.
    Canvas(modifier) {
        val t = progress.value
        val fade = smoothStep(t / .14f) * (1f - smoothStep((t - .58f) / .38f))
        if (fade <= .01f) return@Canvas
        val travel = when {
            shock -> .42f
            ribbon -> .58f
            else -> .52f
        }
        val head = easeOutCubic(t / travel)
        val tail = when {
            shock -> 0f
            ribbon -> smoothStep((t - .24f) / .68f)
            else -> smoothStep((t - .18f) / .68f)
        }
        val span = (head - tail) * distance
        if (span < 1f) return@Canvas
        val bend = if (origin.x <= proj.to.x) -.32f else .32f
        val width = when (proj.style) {
            AttackFxStyle.PRECISION_SHOT -> 12.dp
            AttackFxStyle.NOVA_LASER -> 20.dp
            AttackFxStyle.SHOCK_ARC -> 46.dp
            else -> 31.dp
        }.toPx() * (if (proj.critical) 1.25f else 1f)
        val edge = normal * (min(width, span * .35f) * .5f)
        for (i in 0..columns) {
            val fraction = tail + (head - tail) * i / columns
            val offset = if (ribbon) bend * distance * fraction * (1f - fraction) else 0f
            val center = origin + delta * fraction + normal * offset
            val lower = (columns + 1 + i) * 2
            vertices[i * 2] = center.x - edge.x
            vertices[i * 2 + 1] = center.y - edge.y
            vertices[lower] = center.x + edge.x
            vertices[lower + 1] = center.y + edge.y
        }
        paint.alpha = (255 * fade * opacity).roundToInt()
        drawIntoCanvas {
            it.nativeCanvas.drawBitmapMesh(bitmap, columns, 1, vertices, 0, null, 0, paint)
        }
    }
}

@Composable
fun ShieldBreakBurst(fx: ShieldBreakFxUi, modifier: Modifier = Modifier) {
    com.example.starborn.shared.combat.StabilityBreakBurst(
        eventKey = fx.id,
        modifier = modifier,
        flashesDisabled = LocalCombatFlashesDisabled.current,
        isStabilityBreak = fx.isStabilityBreak
    )
}

@Composable
fun DamageNumberBubble(
    fx: DamageFxUi,
    modifier: Modifier = Modifier,
    showNumbers: Boolean = true
) {
    val normalizedElement = fx.element?.trim()?.lowercase(Locale.getDefault())
    val isMiss = normalizedElement == "miss" && fx.amount == 0
    val isBlocked = normalizedElement == "blocked" && fx.amount == 0
    val isHealing = fx.amount < 0
    val displayAmount = abs(fx.amount)

    val progress = remember(fx.id) { Animatable(0f) }
    val scaleAnim = remember(fx.id) { Animatable(1f) }
    val driftX = remember(fx.id, isMiss, isBlocked) { (Random.nextFloat() - 0.5f) * if (isMiss || isBlocked) 24f else 52f }
    val tilt = remember(fx.id, isHealing, isMiss, isBlocked) {
        when {
            isHealing -> 0f
            isMiss -> 0f
            isBlocked -> 0f
            else -> (Random.nextFloat() - 0.5f) * if (fx.critical) 14f else 8f
        }
    }

    LaunchedEffect(fx.id) {
        progress.snapTo(0f)
        val initialScale = when {
            fx.critical -> 1.75f
            isMiss || isBlocked -> 1.15f
            isHealing -> 1.20f
            else -> 1.38f
        }
        scaleAnim.snapTo(initialScale)

        launch {
            scaleAnim.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(durationMillis = 180, easing = EaseOutBack)
            )
        }
        launch {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = if (fx.isGuardBreak) 1800 else 720, easing = LinearEasing)
            )
        }
    }

    val t = progress.value
    // Parabolic Ballistic Motion: y(t) = v0*t + 0.5*g*t^2
    val v0 = when {
        fx.critical -> -160f
        isMiss || isBlocked -> -80f
        isHealing -> -100f
        else -> -130f
    }
    val gravity = when {
        fx.critical -> 220f
        isMiss || isBlocked -> 110f
        isHealing -> 140f
        else -> 180f
    }
    val currentY = v0 * t + 0.5f * gravity * (t * t)
    val currentX = driftX * (1f - (1f - t) * (1f - t)) // Smooth initial drift

    val fadeStart = if (fx.isGuardBreak) .75f else .42f
    val currentAlpha = if (t < fadeStart) {
        1f
    } else {
        (1f - (t - fadeStart) / (1f - fadeStart)).coerceIn(0f, 1f)
    }

    val nonNumericOutcome = isMiss || isBlocked || fx.isImmune
    val headline = when {
        isMiss -> "MISS!"
        isBlocked -> "BLOCKED"
        fx.isImmune -> "IMMUNE"
        !showNumbers -> ""
        isHealing -> "+$displayAmount"
        fx.critical -> "$displayAmount"
        else -> "$displayAmount"
    }
    val (topColor, bottomColor) = damageNumberColors(fx.element, fx.critical, isHealing)
    // Let long outcomes span a small portrait, but keep the scaled text inside the screen.
    val fitOutcome = isBlocked || fx.isImmune
    var screenSpace by remember(fx.id) { mutableStateOf(Offset.Zero) }
    val bubbleBounds = if (fitOutcome) {
        modifier.wrapContentWidth(unbounded = true).width(IntrinsicSize.Max).onPlaced { coordinates ->
            val center = coordinates.positionInRoot().x + coordinates.size.width / 2f
            screenSpace = Offset(center, coordinates.findRootCoordinates().size.width - center)
        }
    } else modifier
    val bubbleModifier = bubbleBounds.graphicsLayer {
        translationY = currentY
        translationX = if (fitOutcome) {
            val margin = size.width * scaleAnim.value / 2f + 4.dp.toPx()
            val left = margin - screenSpace.x
            val right = screenSpace.y - margin
            if (left <= right) currentX.coerceIn(left, right) else currentX
        } else currentX
        alpha = currentAlpha
        scaleX = scaleAnim.value
        scaleY = scaleAnim.value
        rotationZ = tilt
    }
    Box(
        modifier = bubbleModifier,
        contentAlignment = Alignment.Center
    ) {
        // Weakness / Crit sparkle flare particles (first 280ms)
        if ((fx.isWeakness || fx.critical || fx.isBrokenBonus) && t < 0.38f) {
            val sparkProgress = (t / 0.38f)
            val sparkAlpha = (1f - sparkProgress) * 0.9f
            Canvas(modifier = Modifier.size(72.dp)) {
                val sparkDist = size.minDimension * 0.45f * sparkProgress
                val sparkColor = if (fx.isWeakness) Color(0xFFFFD54F) else Color(0xFFFFCC80)
                val seedVal = (abs(fx.id.hashCode()) % 100).toFloat()
                for (i in 0 until 6) {
                    val angle = (i * (PI.toFloat() / 3f) + (seedVal * 0.1f))
                    val sx = center.x + cos(angle.toDouble()).toFloat() * sparkDist
                    val sy = center.y + sin(angle.toDouble()).toFloat() * sparkDist
                    drawCircle(
                        color = sparkColor.copy(alpha = sparkAlpha),
                        radius = (3.5f * (1f - sparkProgress)).coerceAtLeast(1f),
                        center = Offset(sx, sy)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = sparkAlpha),
                        radius = (1.8f * (1f - sparkProgress)).coerceAtLeast(0.5f),
                        center = Offset(sx, sy)
                    )
                }
            }
        }

        if (isBlocked) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = bottomColor.copy(alpha = 0.55f),
                modifier = Modifier.size(46.dp)
            )
            Canvas(modifier = Modifier.size(46.dp)) {
                val w = size.width
                val h = size.height
                val crackColor = Color.White.copy(alpha = 0.62f)
                val stroke = (size.minDimension * 0.06f).coerceAtLeast(2f)
                drawLine(
                    color = crackColor,
                    start = Offset(w * 0.58f, h * 0.22f),
                    end = Offset(w * 0.46f, h * 0.52f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = crackColor,
                    start = Offset(w * 0.46f, h * 0.52f),
                    end = Offset(w * 0.62f, h * 0.78f),
                    strokeWidth = stroke * 0.8f,
                    cap = StrokeCap.Round
                )
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            val affinity = when {
                isMiss || isBlocked || fx.isImmune -> null
                fx.isResisted -> "RESISTED" to com.example.starborn.shared.combat.CombatElementPalette.AFFINITY_RESIST
                fx.isWeakness -> "WEAKNESS" to com.example.starborn.shared.combat.CombatElementPalette.AFFINITY_WEAKNESS
                fx.isVantage -> "VANTAGE" to com.example.starborn.shared.combat.CombatElementPalette.AFFINITY_VANTAGE
                else -> null
            }
            val impact = when {
                fx.linkDamagePrevented > 0 && !showNumbers -> "LINK" to Color(0xFF7FF1D8)
                fx.linkDamagePrevented > 0 -> "LINK −${fx.linkDamagePrevented}" to Color(0xFF7FF1D8)
                fx.braceDamagePrevented > 0 && !showNumbers -> "BRACED" to CombatConditionArt.BRACED.accent
                fx.braceDamagePrevented > 0 -> "BRACED · ${fx.braceDamagePrevented} HP SAVED" to CombatConditionArt.BRACED.accent
                fx.guardDamagePrevented > 0 -> "GUARDED" to Color(0xFFA3E1FF)
                fx.isTripleBurst && fx.amount > 0 -> "BURST HIT" to Color(0xFFFF9679)
                fx.isGuardBreak -> "GUARD BREAK!" to Color(0xFF64B5F6)
                fx.isBrokenBonus -> "BROKEN +25%" to Color(0xFFFF8A80)
                fx.critical && !fx.isImmune && !isMiss && !isBlocked -> "CRITICAL!" to Color(0xFFFF8A65)
                else -> null
            }
            for ((calloutText, calloutColor) in listOfNotNull(impact, affinity)) {
                Surface(
                    modifier = Modifier.wrapContentWidth(unbounded = true),
                    shape = RoundedCornerShape(4.dp),
                    color = Color.Black.copy(alpha = 0.75f),
                    border = BorderStroke(1.dp, calloutColor.copy(alpha = 0.85f))
                ) {
                    Text(
                        text = calloutText,
                        color = calloutColor,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.6.sp
                        ),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }

            if (showNumbers || nonNumericOutcome) {
                Box(
                    contentAlignment = Alignment.Center
                ) {
                    val outlineColor = Color.Black.copy(alpha = 0.8f)
                    val outlineOffset = 1.5.dp
                    val textStyle = MaterialTheme.typography.titleLarge.copy(
                        fontSize = if (fx.critical) 28.sp else 24.sp,
                        fontFamily = CombatNameFont,
                        letterSpacing = if (isMiss || isBlocked) 0.85.sp else 0.sp,
                        fontStyle = if (isHealing) FontStyle.Italic else FontStyle.Normal,
                        fontWeight = FontWeight.Black
                    )

                    // Outline layers
                    listOf(
                        Offset(-1f, -1f), Offset(1f, -1f),
                        Offset(-1f, 1f), Offset(1f, 1f),
                        Offset(0f, -1.2f), Offset(0f, 1.2f),
                        Offset(-1.2f, 0f), Offset(1.2f, 0f)
                    ).forEach { offset ->
                        Text(
                            text = headline,
                            style = textStyle,
                            color = outlineColor,
                            modifier = Modifier.offset(
                                x = (offset.x * outlineOffset.value).dp,
                                y = (offset.y * outlineOffset.value).dp
                            ),
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.Center
                        )
                    }

                    // Main Text
                    Text(
                        text = headline,
                        style = textStyle.copy(
                            shadow = Shadow(
                                color = bottomColor.copy(alpha = 0.9f),
                                offset = Offset(0f, 4f),
                                blurRadius = 12f
                            )
                        ),
                        color = topColor,
                        maxLines = 1,
                        softWrap = false,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

fun damageNumberColors(
    element: String?,
    critical: Boolean,
    isHealing: Boolean
): Pair<Color, Color> =
    com.example.starborn.shared.combat.combatDamageNumberColors(element, critical, isHealing)

private fun seed(id: String): Float = (abs(id.hashCode()) % 100).toFloat()

@Composable
fun HealNumberBubble(
    fx: HealFxUi,
    modifier: Modifier = Modifier
) {
    val progress = remember(fx.id) { Animatable(0f) }
    val scaleAnim = remember(fx.id) { Animatable(1.22f) }

    LaunchedEffect(fx.id) {
        progress.snapTo(0f)
        scaleAnim.snapTo(1.22f)
        launch {
            scaleAnim.animateTo(1.0f, tween(durationMillis = 160, easing = FastOutSlowInEasing))
        }
        launch {
            progress.animateTo(1f, tween(durationMillis = 620, easing = LinearEasing))
        }
    }

    val t = progress.value
    val currentY = -90f * t + 0.5f * 120f * (t * t)
    val currentAlpha = if (t < 0.40f) 1f else (1f - (t - 0.40f) / 0.60f).coerceIn(0f, 1f)

    Box(
        modifier = modifier.graphicsLayer {
            translationY = currentY
            alpha = currentAlpha
            scaleX = scaleAnim.value
            scaleY = scaleAnim.value
        },
        contentAlignment = Alignment.Center
    ) {
        val text = "+${fx.amount}"
        val textStyle = MaterialTheme.typography.titleLarge.copy(
            fontSize = 24.sp,
            fontFamily = CombatNameFont,
            fontWeight = FontWeight.Black
        )
        val outlineColor = Color.Black.copy(alpha = 0.8f)
        val outlineOffset = 1.4.dp

        // Outline
        listOf(
            Offset(-1f, -1f), Offset(1f, -1f),
            Offset(-1f, 1f), Offset(1f, 1f)
        ).forEach { offset ->
            Text(
                text = text,
                style = textStyle,
                color = outlineColor,
                modifier = Modifier.offset(
                    x = (offset.x * outlineOffset.value).dp,
                    y = (offset.y * outlineOffset.value).dp
                )
            )
        }

        Text(
            text = text,
            style = textStyle.copy(
                shadow = Shadow(
                    color = Color(0xFF81C784).copy(alpha = 0.85f),
                    offset = Offset(0f, 2f),
                    blurRadius = 8f
                )
            ),
            color = Color(0xFFA5D6A7)
        )
    }
}

/** A short, soft plume confined to the lower portrait. No flash or delay to the next turn. */
@Composable
private fun SmokeGuardCloud(modifier: Modifier) {
    val drift = remember { Animatable(0f) }
    LaunchedEffect(Unit) { drift.animateTo(1f, tween(780, easing = LinearEasing)) }
    Canvas(modifier) {
        val t = drift.value
        for (i in -3..3) {
            val u = ((t - (i + 3) % 3 * .05f) / .9f).coerceIn(0f, 1f)
            val alpha = (u * 7f).coerceAtMost(1f) * (1f - u)
            val center = Offset(size.width * (.5f + i * (.06f + u * .15f)),
                size.height * (.91f - u * (if (i % 2 == 0) .53f else .78f)))
            val radius = size.minDimension * (.15f + .34f * u)
            drawCircle(Brush.radialGradient(
                listOf(Color(0xFFDCF5FA), Color(0xFF8098AE), Color.Transparent), center, radius
            ), radius, center, alpha = alpha * .8f)
        }
    }
}

@Composable
fun StatusPulse(
    fx: StatusFxUi,
    modifier: Modifier = Modifier
) {
    val alphaAnim = remember { Animatable(1f) }
    LaunchedEffect(fx.id) {
        alphaAnim.snapTo(1f)
        alphaAnim.animateTo(0f, tween(durationMillis = 600, easing = LinearEasing))
    }
    val accent = colorForStatus(fx.statusId)
    Surface(
        modifier = modifier.graphicsLayer { alpha = alphaAnim.value },
        color = Color(0xFF0A1420).copy(alpha = 0.90f),
        contentColor = accent,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
            if (frequencyBadgePath(fx.statusId) != null) {
                FrequencyBadge(fx.statusId, Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = ringStatusLabel(fx.statusId) ?: fx.displayLabel?.substringBefore(" (")
                    ?: fx.statusId.replace('_', ' '),
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
internal fun CombatRetreatOverlay(isSimulation: Boolean) {
    val accentColor = Color(0xFF7CD8FF)
    val eyebrow = if (isSimulation) "Astra Simulation" else "Tactical Exit"
    val title = if (isSimulation) "Simulation Ended" else "Retreat"
    val subtitle = if (isSimulation) "VR program terminated" else "Disengaged from combat"
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.52f))
            .padding(horizontal = 22.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = Color(0xFF15100D).copy(alpha = 0.92f),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.25.dp, accentColor.copy(alpha = 0.72f)),
            shadowElevation = 18.dp,
            modifier = Modifier.widthIn(max = 520.dp)
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            listOf(accentColor.copy(alpha = 0.18f), Color.Transparent)
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = eyebrow,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = accentColor
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = CombatNameFont,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.2.dp)
                        .background(accentColor.copy(alpha = 0.44f))
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White.copy(alpha = 0.78f),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
internal fun OutcomePartyPortraits(party: List<Player>, victory: Boolean, accentColor: Color) {
    val emote = if (victory) "cool" else "down"
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        party.take(4).forEach { player ->
            Surface(
                modifier = Modifier.weight(1f).height(if (victory) 96.dp else 82.dp),
                shape = RoundedCornerShape(18.dp),
                color = Color.Black.copy(alpha = 0.32f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.36f))
            ) {
                Box {
                    val emotePainter = rememberCachedAssetPainterOrNull(
                        "images/characters/emotes/${player.id}_${emote}.png"
                    ) ?: rememberCachedAssetPainterOrNull(
                        player.miniIconPath ?: "images/characters/${player.id}_portrait.png"
                    )
                    if (emotePainter != null) {
                        val portraitAlignment = if (player.id.equals("jed", ignoreCase = true)) {
                            androidx.compose.ui.BiasAlignment(0f, -0.66f)
                        } else {
                            Alignment.Center
                        }
                        Image(
                            painter = emotePainter,
                            contentDescription = player.name,
                            alignment = portraitAlignment,
                            modifier = Modifier.matchParentSize().graphicsLayer {
                                if (victory) {
                                    scaleX = 1.18f
                                    scaleY = 1.18f
                                }
                            },
                            contentScale = ContentScale.Crop
                        )
                    }
                    Box(
                        Modifier.matchParentSize().background(
                            Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.36f)))
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun TimedPromptOverlay(
    prompt: TimedPromptState,
    theme: Theme?,
    highContrastMode: Boolean,
    onTap: () -> Unit
) {
    val duration = prompt.durationMillis.coerceAtLeast(1L).toFloat()
    val elapsed = { SystemClock.elapsedRealtime() - prompt.startedAt }
    val remaining = remember(prompt.id) {
        mutableFloatStateOf((1f - elapsed() / duration).coerceIn(0f, 1f))
    }
    LaunchedEffect(prompt.id) {
        while (remaining.floatValue > 0f) {
            withFrameNanos {
                remaining.floatValue = (1f - elapsed() / duration).coerceIn(0f, 1f)
            }
        }
    }
    val isDefense = prompt.type is TimedWindowType.Defense
    val accent = if (isDefense) CombatConditionArt.BRACED.accent else Color(0xFF7BE4FF)
    val panel = if (highContrastMode) Color(0xFF071219) else themeColor(theme?.bg, Color(0xFF101A23))
    val title = prompt.message.removeSuffix("!")
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (highContrastMode) .42f else .26f))
            .clickable(
                interactionSource = null,
                indication = null,
                onClickLabel = title,
                role = Role.Button,
                onClick = onTap
            )
            .testTag("combat-timed-prompt")
            .semantics { liveRegion = LiveRegionMode.Assertive }
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 56.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
            color = panel.copy(alpha = if (highContrastMode) 1f else .96f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, accent.copy(alpha = if (highContrastMode) 1f else .68f)),
            shadowElevation = 12.dp
        ) {
            Row(
                modifier = Modifier
                    .background(Brush.horizontalGradient(listOf(accent.copy(alpha = .15f), Color.Transparent)))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.matchParentSize().padding(3.dp)) {
                        val stroke = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
                        drawCircle(accent.copy(alpha = .23f), style = stroke)
                        val sweep = 360f * remaining.floatValue
                        if (sweep > 0f) drawArc(accent, -90f, sweep, useCenter = false, style = stroke)
                    }
                    Icon(
                        if (isDefense) Icons.Rounded.Shield else Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = title.uppercase(Locale.ROOT),
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = CombatNameFont),
                        color = accent
                    )
                    Text(
                        text = if (isDefense) "Tap anywhere to reduce damage" else "Tap anywhere",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = if (highContrastMode) 1f else .9f)
                    )
                }
            }
        }
    }
}
