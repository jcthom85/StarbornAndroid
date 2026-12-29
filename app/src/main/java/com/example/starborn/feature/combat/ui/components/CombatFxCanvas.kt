package com.example.starborn.feature.combat.ui.components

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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
            ImpactBurst(
                fx = fx,
                modifier = Modifier.align(Alignment.Center).zIndex(50f)
            )
            if (fx.guardDamagePrevented > 0 || fx.braceDamagePrevented > 0 || fx.element?.equals("blocked", ignoreCase = true) == true) {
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
                StatusPulse(
                    fx = fx,
                    modifier = Modifier.align(Alignment.TopCenter).offset(y = (-24 - index * 20).dp).zIndex(80f + index)
                )
                // Only draw the generic wireframe flash ring for unmapped statuses without hybrid inked art.
                if (CombatConditionArt.forStatus(fx.statusId) == null &&
                    !fx.statusId.equals(com.example.starborn.domain.leveling.CrewBuildPrototype.OPENING_STATUS, ignoreCase = true)
                ) {
                    StatusImpactFlash(
                        fx = fx,
                        modifier = Modifier.matchParentSize().zIndex(35f)
                    )
                }
            }
        }
        attackFx.forEach { fx ->
            AttackHitFx(
                fx = fx,
                modifier = Modifier.matchParentSize().zIndex(40f)
            )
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
    "ollie" -> AttackFxStyle.OLLIE_TECH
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
        "ollie" in normalized -> AttackFxStyle.OLLIE_TECH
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

@Composable
fun AttackHitFx(
    fx: AttackHitFxUi,
    modifier: Modifier = Modifier
) {
    val durationMillis = attackFxDurationFor(fx.style)
    val flashesDisabled = LocalCombatFlashesDisabled.current
    val flashScale = if (flashesDisabled) 0.42f else 1f
    val critScale = if (fx.critical) 1.16f else 1f
    val progress = remember { Animatable(0f) }
    val seed = remember(fx.id) { abs(fx.id.hashCode()) }
    LaunchedEffect(fx.id) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMillis.toInt(), easing = LinearEasing)
        )
    }
    val t = progress.value.coerceIn(0f, 1f)
    val fadeStart = 0.72f
    val fadeProgress = ((t - fadeStart) / (1f - fadeStart)).coerceIn(0f, 1f)
    val alpha = 1f - fadeProgress

    Canvas(modifier = modifier.graphicsLayer { this.alpha = alpha }) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val sizeMin = size.minDimension
        if (sizeMin <= 0f) return@Canvas
        val color = when (fx.style) {
            AttackFxStyle.NOVA_LASER -> Color(0xFF6CE7FF)
            AttackFxStyle.ZEKE_PUNCH -> Color(0xFFFFAE42)
            AttackFxStyle.ORION_JEWEL -> Color(0xFFC08BFF)
            AttackFxStyle.GHOST_SLASH -> Color(0xFF7BE8FF)
            AttackFxStyle.OLLIE_TECH -> Color(0xFFFFC15A)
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

        fun drawProgressiveArcSlash(
            slashPath: Path,
            sweepProgress: Float,
            slashAlpha: Float,
            outerColor: Color,
            coreColor: Color,
            outerStroke: Float,
            coreStroke: Float,
            tipGlow: Boolean = true
        ) {
            if (sweepProgress <= 0.01f || slashAlpha <= 0.01f) return
            val measure = PathMeasure().apply { setPath(slashPath, false) }
            val totalLen = measure.length
            if (totalLen <= 1f) return
            val head = totalLen * sweepProgress.coerceIn(0f, 1f)
            val tailFraction = ((sweepProgress - 0.55f) / 0.45f).coerceIn(0f, 1f)
            val tail = totalLen * (tailFraction * 0.48f)
            val segment = Path()
            if (!measure.getSegment(tail, head, segment, true)) return
            drawPath(
                path = segment,
                color = outerColor.copy(alpha = 0.42f * slashAlpha),
                style = Stroke(width = outerStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = segment,
                color = coreColor.copy(alpha = 0.88f * slashAlpha),
                style = Stroke(width = coreStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = segment,
                color = Color.White.copy(alpha = 0.94f * slashAlpha * flashScale),
                style = Stroke(width = coreStroke * 0.36f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            if (tipGlow) {
                val tip = measure.getPosition(head)
                val tipR = outerStroke * 0.65f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.95f * slashAlpha * flashScale),
                            coreColor.copy(alpha = 0.55f * slashAlpha),
                            Color.Transparent
                        ),
                        center = tip,
                        radius = tipR.coerceAtLeast(1f)
                    ),
                    radius = tipR,
                    center = tip
                )
            }
        }

        fun drawFourPointStar(
            origin: Offset,
            radius: Float,
            starColor: Color,
            starAlpha: Float,
            rotationDeg: Float = 0f,
            thickness: Float = 0.22f
        ) {
            if (radius <= 1f || starAlpha <= 0.01f) return
            val inner = radius * thickness
            val star = Path().apply {
                for (i in 0 until 8) {
                    val r = if (i % 2 == 0) radius else inner
                    val a = (i * 45f + rotationDeg) * (PI.toFloat() / 180f)
                    val px = origin.x + cos(a) * r
                    val py = origin.y + sin(a) * r
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            drawPath(star, starColor.copy(alpha = starAlpha))
        }

        withTransform({
            scale(critScale, critScale, center)
        }) {
            when (fx.style) {
                // =====================================================================
                // BASIC ATTACK SIGNATURES (Upgraded)
                // =====================================================================
                AttackFxStyle.NOVA_LASER -> {
                    // Angled plasma blaster bolt firing in from lower-left -> crisp cyan-white flash + ricochet sparks
                    val boltTravel = (t / 0.24f).coerceIn(0f, 1f)
                    val impactT = ((t - 0.14f) / 0.86f).coerceIn(0f, 1f)
                    val origin = center + Offset(-size.width * 0.42f, size.height * 0.36f)
                    val dir = (center - origin).let { d ->
                        val len = hypot(d.x, d.y).coerceAtLeast(1f)
                        Offset(d.x / len, d.y / len)
                    }
                    val perp = Offset(-dir.y, dir.x)

                    // Incoming bolt streak (kept clearly visible through impact)
                    val boltFade = 1f - ((t - 0.26f) / 0.34f).coerceIn(0f, 1f)
                    if (boltFade > 0.01f) {
                        val head = Offset(
                            origin.x + (center.x - origin.x) * boltTravel,
                            origin.y + (center.y - origin.y) * boltTravel
                        )
                        val tailT = (boltTravel - 0.72f).coerceIn(0f, 1f)
                        val tail = Offset(
                            origin.x + (center.x - origin.x) * tailT,
                            origin.y + (center.y - origin.y) * tailT
                        )
                        drawLine(
                            brush = Brush.linearGradient(
                                listOf(Color.Transparent, color.copy(alpha = 0.86f * boltFade), Color.White.copy(alpha = 0.98f * boltFade)),
                                start = tail,
                                end = head
                            ),
                            start = tail,
                            end = head,
                            strokeWidth = sizeMin * 0.105f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color.White.copy(alpha = 0.96f * boltFade * flashScale),
                            start = Offset(
                                tail.x + (head.x - tail.x) * 0.25f,
                                tail.y + (head.y - tail.y) * 0.25f
                            ),
                            end = head,
                            strokeWidth = sizeMin * 0.036f,
                            cap = StrokeCap.Round
                        )
                    }

                    // Impact bloom, dual compression rings, anisotropic lens glint, and ricochet sparks
                    if (impactT > 0f) {
                        val pop = (1f - impactT).coerceIn(0f, 1f)
                        val flareR = sizeMin * (0.14f + 0.30f * impactT)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.92f * pop * flashScale),
                                    color.copy(alpha = 0.62f * pop),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = flareR.coerceAtLeast(1f)
                            ),
                            radius = flareR,
                            center = center
                        )
                        drawCircle(
                            color = color.copy(alpha = 0.72f * pop),
                            radius = sizeMin * (0.10f + 0.44f * impactT),
                            center = center,
                            style = Stroke(width = sizeMin * (0.034f * pop).coerceAtLeast(1.4f))
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.55f * pop * flashScale),
                            radius = sizeMin * (0.06f + 0.28f * impactT),
                            center = center,
                            style = Stroke(width = sizeMin * (0.018f * pop).coerceAtLeast(1f))
                        )
                        // Sharp horizontal + vertical lens gleam
                        val horizLen = sizeMin * (0.34f * (1f - impactT * 0.45f))
                        val vertLen = sizeMin * (0.18f * (1f - impactT * 0.55f))
                        drawLine(
                            brush = Brush.horizontalGradient(
                                listOf(Color.Transparent, Color.White.copy(alpha = 0.92f * pop * flashScale), Color.Transparent),
                                startX = center.x - horizLen,
                                endX = center.x + horizLen
                            ),
                            start = Offset(center.x - horizLen, center.y),
                            end = Offset(center.x + horizLen, center.y),
                            strokeWidth = sizeMin * 0.022f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            brush = Brush.verticalGradient(
                                listOf(Color.Transparent, color.copy(alpha = 0.78f * pop), Color.Transparent),
                                startY = center.y - vertLen,
                                endY = center.y + vertLen
                            ),
                            start = Offset(center.x, center.y - vertLen),
                            end = Offset(center.x, center.y + vertLen),
                            strokeWidth = sizeMin * 0.016f,
                            cap = StrokeCap.Round
                        )
                        // Directional ricochet sparks
                        repeat(12) { i ->
                            val spread = (-72f + i * 13f + (seed % 11) - 5f) * (PI.toFloat() / 180f)
                            val sparkDir = Offset(
                                dir.x * cos(spread) - dir.y * sin(spread),
                                dir.x * sin(spread) + dir.y * cos(spread)
                            )
                            val d0 = sizeMin * (0.08f + 0.38f * impactT)
                            val len = sizeMin * (0.06f + 0.05f * pop)
                            val s = center + sparkDir * d0
                            val e = s + sparkDir * len
                            drawLine(
                                color = if (i % 3 == 0) Color.White.copy(alpha = 0.90f * pop) else color.copy(alpha = 0.75f * pop),
                                start = s,
                                end = e,
                                strokeWidth = sizeMin * (if (i % 3 == 0) 0.015f else 0.011f),
                                cap = StrokeCap.Round
                            )
                        }
                        // Tiny crisp cross-flash along strike normal
                        drawLine(
                            color = Color.White.copy(alpha = 0.75f * pop * flashScale),
                            start = center - perp * sizeMin * 0.14f,
                            end = center + perp * sizeMin * 0.14f,
                            strokeWidth = sizeMin * 0.014f,
                            cap = StrokeCap.Round
                        )
                    }
                }

                AttackFxStyle.ZEKE_PUNCH -> {
                    // Visceral heavy gauntlet impact: upward punch arc -> dense white-gold core + fracture lines + ember shards
                    val strikeSweep = (t / 0.24f).coerceIn(0f, 1f)
                    val shock = ((t - 0.10f) / 0.90f).coerceIn(0f, 1f)
                    val fade = (1f - shock).coerceIn(0f, 1f)

                    // Heavy sweeping gauntlet arc from lower-right into center
                    val punchPath = Path().apply {
                        val pStart = center + Offset(sizeMin * 0.30f, sizeMin * 0.42f)
                        val pCtrl = center + Offset(sizeMin * 0.22f, sizeMin * 0.08f)
                        val pEnd = center + Offset(-sizeMin * 0.06f, -sizeMin * 0.08f)
                        moveTo(pStart.x, pStart.y)
                        quadraticTo(pCtrl.x, pCtrl.y, pEnd.x, pEnd.y)
                    }
                    val arcAlpha = (1f - ((t - 0.18f) / 0.34f).coerceIn(0f, 1f))
                    drawProgressiveArcSlash(
                        slashPath = punchPath,
                        sweepProgress = strikeSweep,
                        slashAlpha = arcAlpha,
                        outerColor = Color(0xFFFF7024),
                        coreColor = color,
                        outerStroke = sizeMin * 0.15f,
                        coreStroke = sizeMin * 0.068f
                    )

                    if (shock > 0f) {
                        // White-amber core punch flash
                        val coreR = sizeMin * (0.20f + 0.18f * shock)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.94f * fade * flashScale),
                                    Color(0xFFFFD17A).copy(alpha = 0.72f * fade),
                                    Color(0xFFFF7A1F).copy(alpha = 0.28f * fade),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = coreR.coerceAtLeast(1f)
                            ),
                            radius = coreR,
                            center = center
                        )

                        // Double expanding concussion rings
                        drawCircle(
                            color = color.copy(alpha = 0.84f * fade),
                            radius = sizeMin * (0.14f + 0.48f * shock),
                            center = center,
                            style = Stroke(width = sizeMin * (0.052f * fade).coerceAtLeast(2f))
                        )
                        drawCircle(
                            color = Color(0xFFFFE5A3).copy(alpha = 0.65f * fade * flashScale),
                            radius = sizeMin * (0.08f + 0.30f * shock),
                            center = center,
                            style = Stroke(width = sizeMin * (0.024f * fade).coerceAtLeast(1.2f))
                        )

                        // Jagged impact fracture lines radiating from knuckle point
                        repeat(7) { i ->
                            val a = (i * 51.4f + (seed % 37)) * (PI.toFloat() / 180f)
                            val d = Offset(cos(a), sin(a))
                            val n = Offset(-d.y, d.x)
                            val p0 = center + d * (sizeMin * 0.06f)
                            val p1 = center + d * (sizeMin * (0.18f + 0.16f * shock)) + n * (sizeMin * (if (i % 2 == 0) 0.035f else -0.035f))
                            val p2 = center + d * (sizeMin * (0.26f + 0.26f * shock)) - n * (sizeMin * (if (i % 2 == 0) 0.022f else -0.022f))
                            val crack = Path().apply {
                                moveTo(p0.x, p0.y)
                                lineTo(p1.x, p1.y)
                                lineTo(p2.x, p2.y)
                            }
                            drawPath(
                                crack,
                                Color(0xFFFFE09E).copy(alpha = 0.85f * fade),
                                style = Stroke(width = sizeMin * 0.018f, cap = StrokeCap.Round, join = StrokeJoin.Miter)
                            )
                        }

                        // Flying kinetic sparks + hot debris chunks
                        repeat(10) { i ->
                            val a = (i * 36f + (seed % 45)) * (PI.toFloat() / 180f)
                            val d = Offset(cos(a), sin(a))
                            val dist = sizeMin * (0.14f + 0.40f * shock)
                            val pos = center + d * dist
                            val len = sizeMin * (0.055f + 0.04f * fade)
                            drawLine(
                                color = if (i % 2 == 0) Color.White.copy(alpha = 0.88f * fade) else Color(0xFFFF8A33).copy(alpha = 0.82f * fade),
                                start = pos,
                                end = pos + d * len,
                                strokeWidth = sizeMin * 0.018f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }

                AttackFxStyle.ORION_JEWEL -> {
                    // Snappy astral prism strike: converging rune ring snaps into faceted jewel star + sweeping crescent
                    val converge = (t / 0.22f).coerceIn(0f, 1f)
                    val burst = ((t - 0.16f) / 0.84f).coerceIn(0f, 1f)
                    val fade = (1f - burst).coerceIn(0f, 1f)
                    val coreColor = lerp(color, Color.White, 0.45f)
                    val deepViolet = Color(0xFF7C4DFF)

                    // Converging lock ring (0..0.24)
                    if (t < 0.28f) {
                        val lockAlpha = (1f - (t / 0.28f)).coerceIn(0f, 1f) * 0.85f
                        val lockR = sizeMin * (0.46f - 0.30f * converge)
                        drawCircle(
                            color = coreColor.copy(alpha = lockAlpha),
                            radius = lockR.coerceAtLeast(2f),
                            center = center,
                            style = Stroke(width = sizeMin * 0.022f)
                        )
                    }

                    // Astral burst aura & segmented rune ring
                    val auraR = sizeMin * (0.20f + 0.30f * burst)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.82f * fade * flashScale),
                                deepViolet.copy(alpha = 0.56f * fade),
                                color.copy(alpha = 0.16f * fade),
                                Color.Transparent
                            ),
                            center = center,
                            radius = auraR.coerceAtLeast(1f)
                        ),
                        radius = auraR,
                        center = center
                    )

                    val ringR = sizeMin * (0.14f + 0.44f * burst)
                    val ringRect = Rect(center = center, radius = ringR)
                    repeat(6) { i ->
                        drawArc(
                            color = coreColor.copy(alpha = 0.82f * fade),
                            startAngle = i * 60f + t * 180f,
                            sweepAngle = 36f,
                            useCenter = false,
                            topLeft = ringRect.topLeft,
                            size = ringRect.size,
                            style = Stroke(width = sizeMin * (0.024f * (0.5f + 0.5f * fade)), cap = StrokeCap.Round)
                        )
                    }

                    // Faceted astral star + jewel core
                    val starR = sizeMin * (0.26f + 0.18f * sin(burst * PI.toFloat()))
                    drawFourPointStar(center, starR, color, 0.72f * fade, rotationDeg = 12f + 75f * burst, thickness = 0.18f)
                    drawFourPointStar(center, starR * 0.62f, Color.White, 0.92f * fade * flashScale, rotationDeg = 57f + 75f * burst, thickness = 0.22f)

                    // Orbiting starlight motes
                    repeat(10) { i ->
                        val a = (i * 36f + (seed % 360)) * (PI.toFloat() / 180f) + burst * 2.2f
                        val r = sizeMin * (0.14f + 0.34f * burst)
                        val pos = center + Offset(cos(a), sin(a)) * r
                        drawCircle(
                            color = if (i % 2 == 0) Color.White.copy(alpha = 0.88f * fade) else color.copy(alpha = 0.78f * fade),
                            radius = sizeMin * (0.016f * (0.4f + 0.6f * fade)),
                            center = pos
                        )
                    }
                }

                AttackFxStyle.GHOST_SLASH -> {
                    // Progressive animated blade sweep cutting diagonally across the target + tip glint & wake sparks
                    val sweep = (t / 0.34f).coerceIn(0f, 1f)
                    val slashAlpha = if (t < 0.52f) 1f else (1f - (t - 0.52f) / 0.48f).coerceIn(0f, 1f)
                    val angleDeg = -34f + ((seed % 7) - 3) * 2.5f
                    val theta = angleDeg * (PI.toFloat() / 180f)
                    val dir = Offset(cos(theta), sin(theta))
                    val normal = Offset(-dir.y, dir.x)

                    val length = sizeMin * 0.96f
                    val start = center - dir * length * 0.52f - normal * sizeMin * 0.10f
                    val end = center + dir * length * 0.52f + normal * sizeMin * 0.14f
                    val control = center + normal * sizeMin * 0.26f
                    val slashPath = Path().apply {
                        moveTo(start.x, start.y)
                        quadraticTo(control.x, control.y, end.x, end.y)
                    }
                    // Secondary violet cyber-shadow wake slightly offset
                    val wakeOffset = normal * sizeMin * 0.065f
                    val wakePath = Path().apply {
                        moveTo(start.x + wakeOffset.x, start.y + wakeOffset.y)
                        quadraticTo(control.x + wakeOffset.x, control.y + wakeOffset.y, end.x + wakeOffset.x, end.y + wakeOffset.y)
                    }
                    drawProgressiveArcSlash(
                        slashPath = wakePath,
                        sweepProgress = (sweep * 0.92f).coerceIn(0f, 1f),
                        slashAlpha = slashAlpha * 0.65f,
                        outerColor = Color(0xFF7B61FF),
                        coreColor = Color(0xFF9F8CFF),
                        outerStroke = sizeMin * 0.11f,
                        coreStroke = sizeMin * 0.036f,
                        tipGlow = false
                    )
                    drawProgressiveArcSlash(
                        slashPath = slashPath,
                        sweepProgress = sweep,
                        slashAlpha = slashAlpha,
                        outerColor = Color(0xFF28B5FF),
                        coreColor = color,
                        outerStroke = sizeMin * 0.14f,
                        coreStroke = sizeMin * 0.056f,
                        tipGlow = true
                    )

                    // Exit tip glint + peeling blade sparks once sweep passes midpoint
                    val sparkT = ((t - 0.14f) / 0.86f).coerceIn(0f, 1f)
                    if (sparkT > 0f) {
                        val sFade = (1f - sparkT).coerceIn(0f, 1f)
                        drawFourPointStar(end, sizeMin * (0.14f * sFade), Color.White, 0.90f * sFade * flashScale, rotationDeg = angleDeg, thickness = 0.16f)
                        repeat(10) { i ->
                            val spread = -0.55f + i * (1.1f / 9f)
                            val sa = theta + spread
                            val sd = Offset(cos(sa), sin(sa))
                            val sPos = center + dir * (sizeMin * (0.06f + 0.34f * sparkT)) + sd * (sizeMin * 0.12f * sparkT)
                            val sLen = sizeMin * (0.055f + 0.045f * sFade)
                            drawLine(
                                color = if (i % 2 == 0) Color.White.copy(alpha = 0.85f * sFade) else color.copy(alpha = 0.78f * sFade),
                                start = sPos,
                                end = sPos + sd * sLen,
                                strokeWidth = sizeMin * 0.011f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }

                AttackFxStyle.OLLIE_TECH -> {
                    // Scrap-tech gadget zap: hexagonal lock ping + amber/cyan capacitor rings + corner discharge arcs
                    val snap = (t / 0.25f).coerceIn(0f, 1f)
                    val pulse = ((t - 0.10f) / 0.90f).coerceIn(0f, 1f)
                    val fade = (1f - pulse).coerceIn(0f, 1f)
                    val hexR = sizeMin * (0.34f - 0.10f * snap + 0.24f * pulse)
                    val hex = Path().apply {
                        for (i in 0 until 6) {
                            val a = (i * 60f - 30f + pulse * 30f) * (PI.toFloat() / 180f)
                            val p = center + Offset(cos(a) * hexR, sin(a) * hexR)
                            if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                        }
                        close()
                    }
                    drawPath(hex, color.copy(alpha = 0.14f * fade))
                    drawPath(hex, color.copy(alpha = 0.88f * fade), style = Stroke(width = sizeMin * 0.026f, join = StrokeJoin.Miter))
                    drawCircle(
                        color = Color(0xFF4DD0E1).copy(alpha = 0.78f * fade),
                        radius = sizeMin * (0.10f + 0.32f * pulse),
                        center = center,
                        style = Stroke(width = sizeMin * 0.022f)
                    )
                    // Corner discharge arcs
                    repeat(6) { i ->
                        val a = (i * 60f - 30f + pulse * 30f) * (PI.toFloat() / 180f)
                        val d = Offset(cos(a), sin(a))
                        val n = Offset(-d.y, d.x)
                        val p0 = center + d * (hexR * 0.72f)
                        val p1 = center + d * (hexR * 1.02f) + n * (sizeMin * 0.032f * if (i % 2 == 0) 1f else -1f)
                        val p2 = center + d * (hexR * 1.24f)
                        val zap = Path().apply { moveTo(p0.x, p0.y); lineTo(p1.x, p1.y); lineTo(p2.x, p2.y) }
                        drawPath(
                            zap,
                            if (i % 2 == 0) Color(0xFF80DEEA).copy(alpha = 0.90f * fade) else Color(0xFFFFD54F).copy(alpha = 0.90f * fade),
                            style = Stroke(width = sizeMin * 0.016f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                    drawCircle(Color.White.copy(alpha = 0.85f * fade * flashScale), sizeMin * 0.075f * fade, center)
                }

                // =====================================================================
                // SKILL ARCHETYPE OVERRIDES
                // =====================================================================
                AttackFxStyle.KINETIC_IMPACT -> {
                    // Heavy kick / slam / guard-break crush: diagonal kinetic sweep -> compressed directional shock-cone + flying sparks
                    val sweep = (t / 0.24f).coerceIn(0f, 1f)
                    val impact = ((t - 0.12f) / 0.88f).coerceIn(0f, 1f)
                    val fade = (1f - impact).coerceIn(0f, 1f)

                    // High-speed kinetic boot/slam streak crashing in from lower-left to upper-right
                    val kickPath = Path().apply {
                        val p0 = center + Offset(-sizeMin * 0.44f, sizeMin * 0.34f)
                        val pc = center + Offset(-sizeMin * 0.14f, sizeMin * 0.02f)
                        val p1 = center + Offset(sizeMin * 0.10f, -sizeMin * 0.10f)
                        moveTo(p0.x, p0.y)
                        quadraticTo(pc.x, pc.y, p1.x, p1.y)
                    }
                    val arcFade = 1f - ((t - 0.18f) / 0.34f).coerceIn(0f, 1f)
                    drawProgressiveArcSlash(
                        slashPath = kickPath,
                        sweepProgress = sweep,
                        slashAlpha = arcFade,
                        outerColor = Color(0xFFFF9E3D),
                        coreColor = color,
                        outerStroke = sizeMin * 0.16f,
                        coreStroke = sizeMin * 0.072f
                    )

                    if (impact > 0f) {
                        // Hot impact core flash
                        val coreR = sizeMin * (0.18f + 0.18f * impact)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.95f * fade * flashScale),
                                    color.copy(alpha = 0.68f * fade),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = coreR.coerceAtLeast(1f)
                            ),
                            radius = coreR,
                            center = center
                        )

                        // Tilted directional shockwave ellipses (feels like a massive physical slam cone!)
                        withTransform({
                            rotate(-36f, center)
                        }) {
                            val ovalW1 = sizeMin * (0.20f + 0.56f * impact)
                            val ovalH1 = sizeMin * (0.08f + 0.22f * impact)
                            drawOval(
                                color = Color.White.copy(alpha = 0.90f * fade * flashScale),
                                topLeft = Offset(center.x - ovalW1 / 2f, center.y - ovalH1 / 2f),
                                size = Size(ovalW1, ovalH1),
                                style = Stroke(width = sizeMin * (0.044f * fade).coerceAtLeast(2f))
                            )
                            val ovalW2 = sizeMin * (0.28f + 0.72f * impact)
                            val ovalH2 = sizeMin * (0.12f + 0.30f * impact)
                            drawOval(
                                color = color.copy(alpha = 0.78f * fade),
                                topLeft = Offset(center.x - ovalW2 / 2f, center.y - ovalH2 / 2f),
                                size = Size(ovalW2, ovalH2),
                                style = Stroke(width = sizeMin * (0.028f * fade).coerceAtLeast(1.4f))
                            )
                        }

                        // Radial speed-burst impact spikes
                        repeat(12) { i ->
                            val a = (i * 30f + (seed % 23)) * (PI.toFloat() / 180f)
                            val d = Offset(cos(a), sin(a))
                            val d0 = sizeMin * (0.10f + 0.28f * impact)
                            val len = sizeMin * (if (i % 2 == 0) 0.14f else 0.08f) * (0.4f + 0.6f * fade)
                            drawLine(
                                color = if (i % 3 == 0) Color.White.copy(alpha = 0.92f * fade) else color.copy(alpha = 0.82f * fade),
                                start = center + d * d0,
                                end = center + d * (d0 + len),
                                strokeWidth = sizeMin * (if (i % 2 == 0) 0.020f else 0.013f),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }

                AttackFxStyle.SHOCK_ARC -> {
                    // Organic high-voltage branching lightning bolt striking downward + forked tendrils & crackling sparks
                    val fade = (1f - ((t - 0.18f) / 0.82f).coerceIn(0f, 1f))
                    val flickerStep = if (t < 0.30f) 0 else if (t < 0.58f) 1 else 2
                    val electricCyan = Color(0xFF7AEBFF)

                    // Electric plasma core bloom
                    val haloR = sizeMin * (0.28f + 0.18f * t)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.90f * fade * flashScale),
                                color.copy(alpha = 0.62f * fade),
                                electricCyan.copy(alpha = 0.24f * fade),
                                Color.Transparent
                            ),
                            center = center,
                            radius = haloR.coerceAtLeast(1f)
                        ),
                        radius = haloR,
                        center = center
                    )

                    fun drawBoltPolyline(pts: List<Offset>, boltColor: Color, widthScale: Float) {
                        if (pts.size < 2) return
                        val p = Path().apply {
                            moveTo(pts.first().x, pts.first().y)
                            for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                        }
                        drawPath(
                            p,
                            boltColor.copy(alpha = 0.44f * fade),
                            style = Stroke(width = sizeMin * 0.056f * widthScale, cap = StrokeCap.Round, join = StrokeJoin.Miter)
                        )
                        drawPath(
                            p,
                            boltColor.copy(alpha = 0.96f * fade),
                            style = Stroke(width = sizeMin * 0.024f * widthScale, cap = StrokeCap.Round, join = StrokeJoin.Miter)
                        )
                        drawPath(
                            p,
                            Color.White.copy(alpha = 0.96f * fade * flashScale),
                            style = Stroke(width = sizeMin * 0.010f * widthScale, cap = StrokeCap.Round, join = StrokeJoin.Miter)
                        )
                    }

                    val fShift = (flickerStep - 1) * 0.022f
                    // Main jagged lightning bolt slicing steeply from upper-right through center to lower-left
                    val mainPts = listOf(
                        center + Offset(sizeMin * (0.22f + fShift), -sizeMin * 0.46f),
                        center + Offset(sizeMin * (0.08f - fShift), -sizeMin * 0.30f),
                        center + Offset(sizeMin * (0.16f + fShift), -sizeMin * 0.17f),
                        center + Offset(sizeMin * (-0.04f - fShift), -sizeMin * 0.04f),
                        center + Offset(sizeMin * (0.06f + fShift), sizeMin * 0.09f),
                        center + Offset(sizeMin * (-0.12f - fShift), sizeMin * 0.24f),
                        center + Offset(sizeMin * (-0.05f + fShift), sizeMin * 0.36f),
                        center + Offset(sizeMin * (-0.18f - fShift), sizeMin * 0.46f)
                    )
                    drawBoltPolyline(mainPts, color, 1.0f)

                    // Asymmetric cyan-gold forked branches snapping off the main bolt
                    val branch1 = listOf(
                        mainPts[2],
                        center + Offset(sizeMin * (0.30f - fShift), -sizeMin * 0.08f),
                        center + Offset(sizeMin * (0.24f + fShift), sizeMin * 0.06f),
                        center + Offset(sizeMin * (0.38f), sizeMin * 0.14f)
                    )
                    val branch2 = listOf(
                        mainPts[3],
                        center + Offset(sizeMin * (-0.22f + fShift), -sizeMin * 0.10f),
                        center + Offset(sizeMin * (-0.30f - fShift), sizeMin * 0.02f),
                        center + Offset(sizeMin * (-0.40f), -sizeMin * 0.04f)
                    )
                    val branch3 = listOf(
                        mainPts[4],
                        center + Offset(sizeMin * (0.18f + fShift), sizeMin * 0.22f),
                        center + Offset(sizeMin * (0.12f - fShift), sizeMin * 0.34f)
                    )
                    drawBoltPolyline(branch1, electricCyan, 0.72f)
                    drawBoltPolyline(branch2, electricCyan, 0.72f)
                    drawBoltPolyline(branch3, color, 0.62f)

                    // Snapping static surge ring + crackling sparks
                    drawCircle(
                        color = color.copy(alpha = 0.62f * fade),
                        radius = sizeMin * (0.14f + 0.34f * t),
                        center = center,
                        style = Stroke(width = sizeMin * 0.016f)
                    )
                    repeat(10) { i ->
                        val a = (i * 36f + flickerStep * 19f + 12f) * (PI.toFloat() / 180f)
                        val d = Offset(cos(a), sin(a))
                        val s = center + d * (sizeMin * (0.14f + 0.24f * t))
                        val e = s + d * (sizeMin * 0.075f)
                        drawLine(
                            color = if (i % 2 == 0) Color.White.copy(alpha = 0.92f * fade) else electricCyan.copy(alpha = 0.85f * fade),
                            start = s,
                            end = e,
                            strokeWidth = sizeMin * 0.013f,
                            cap = StrokeCap.Round
                        )
                    }
                }

                AttackFxStyle.CRYO_SHATTER -> {
                    // Sub-zero crystal eruption -> shattering spinning diamond frost shards (tightly framed)
                    val grow = (t / 0.30f).coerceIn(0f, 1f)
                    val shatter = ((t - 0.24f) / 0.76f).coerceIn(0f, 1f)
                    val fade = (1f - shatter).coerceIn(0f, 1f)
                    val deepIce = Color(0xFF39B8FF)

                    // Frost mist bloom
                    val mistR = sizeMin * (0.20f + 0.26f * t)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.82f * fade * flashScale),
                                color.copy(alpha = 0.48f * fade),
                                deepIce.copy(alpha = 0.18f * fade),
                                Color.Transparent
                            ),
                            center = center,
                            radius = mistR.coerceAtLeast(1f)
                        ),
                        radius = mistR,
                        center = center
                    )

                    // Expanding rotating frost hexagon
                    val hexR = sizeMin * (0.12f + 0.24f * grow + 0.10f * shatter)
                    val hex = Path().apply {
                        for (i in 0 until 6) {
                            val a = (i * 60f - 30f + t * 24f) * (PI.toFloat() / 180f)
                            val p = center + Offset(cos(a) * hexR, sin(a) * hexR)
                            if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                        }
                        close()
                    }
                    drawPath(hex, color.copy(alpha = 0.20f * fade))
                    drawPath(hex, Color.White.copy(alpha = 0.90f * fade), style = Stroke(width = sizeMin * 0.020f, join = StrokeJoin.Miter))

                    // 6 crystalline ice spikes erupting & fracturing outward into spinning diamond shards
                    repeat(6) { i ->
                        val baseA = (i * 60f - 90f) * (PI.toFloat() / 180f)
                        val d = Offset(cos(baseA), sin(baseA))
                        val n = Offset(-d.y, d.x)
                        val tipDist = sizeMin * (0.14f + 0.24f * grow + 0.14f * shatter)
                        val tailDist = sizeMin * (0.04f + 0.18f * shatter)
                        val midDist = (tipDist + tailDist) * 0.5f
                        val halfW = sizeMin * (0.042f * (1f - 0.35f * shatter))
                        val shard = Path().apply {
                            val pTip = center + d * tipDist
                            val pTail = center + d * tailDist
                            val pL = center + d * midDist + n * halfW
                            val pR = center + d * midDist - n * halfW
                            moveTo(pTip.x, pTip.y)
                            lineTo(pL.x, pL.y)
                            lineTo(pTail.x, pTail.y)
                            lineTo(pR.x, pR.y)
                            close()
                        }
                        drawPath(shard, color.copy(alpha = 0.76f * fade))
                        drawPath(shard, Color.White.copy(alpha = 0.95f * fade), style = Stroke(width = sizeMin * 0.011f))
                    }
                }

                AttackFxStyle.THERMAL_BLAST -> {
                    // Explosive plasma/grenade detonation: bright fiery core + flame tongues + crimson-amber blast ring
                    val expand = (t / 0.85f).coerceIn(0f, 1f)
                    val fade = (1f - expand).coerceIn(0f, 1f)
                    val coreR = sizeMin * (0.24f + 0.34f * expand)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFFBE0).copy(alpha = 0.98f * fade * flashScale),
                                Color(0xFFFFC14D).copy(alpha = 0.88f * fade),
                                color.copy(alpha = 0.62f * fade),
                                Color.Transparent
                            ),
                            center = center,
                            radius = coreR.coerceAtLeast(1f)
                        ),
                        radius = coreR,
                        center = center
                    )
                    // Jagged explosive plasma starburst core
                    val blastPath = Path().apply {
                        val pts = 16
                        for (i in 0 until pts) {
                            val a = (i * (360f / pts) + t * 25f) * (PI.toFloat() / 180f)
                            val r = sizeMin * (if (i % 2 == 0) (0.22f + 0.16f * expand) else (0.11f + 0.08f * expand))
                            val px = center.x + cos(a) * r
                            val py = center.y + sin(a) * r
                            if (i == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                    drawPath(blastPath, Color(0xFFFFB238).copy(alpha = 0.64f * fade))
                    drawPath(blastPath, Color(0xFFFFF3C4).copy(alpha = 0.86f * fade * flashScale), style = Stroke(width = sizeMin * 0.014f))
                    // Primary fiery blast ring + inner heat ring
                    drawCircle(
                        color = color.copy(alpha = 0.90f * fade),
                        radius = sizeMin * (0.14f + 0.44f * expand),
                        center = center,
                        style = Stroke(width = sizeMin * (0.052f * fade).coerceAtLeast(2f))
                    )
                    drawCircle(
                        color = Color(0xFFFFE594).copy(alpha = 0.85f * fade * flashScale),
                        radius = sizeMin * (0.10f + 0.30f * expand),
                        center = center,
                        style = Stroke(width = sizeMin * (0.024f * fade).coerceAtLeast(1.2f))
                    )
                    // Rising thermal flame streaks & embers
                    repeat(12) { i ->
                        val a = (i * 30f + (seed % 30)) * (PI.toFloat() / 180f)
                        val d = Offset(cos(a), sin(a))
                        val dist = sizeMin * (0.12f + 0.38f * expand)
                        val rise = Offset(0f, -sizeMin * 0.14f * expand)
                        val p0 = center + d * dist + rise
                        val p1 = p0 + d * (sizeMin * 0.065f) + Offset(0f, -sizeMin * 0.07f)
                        drawLine(
                            color = if (i % 2 == 0) Color(0xFFFFE082).copy(alpha = 0.94f * fade) else color.copy(alpha = 0.88f * fade),
                            start = p0,
                            end = p1,
                            strokeWidth = sizeMin * 0.020f,
                            cap = StrokeCap.Round
                        )
                    }
                }

                AttackFxStyle.SOLAR_BEAM -> {
                    // Orion's Sunbeam: radiant golden-white solar pillar descending onto target + blazing corona flare
                    val beamRamp = (t / 0.18f).coerceIn(0f, 1f)
                    val beamFade = if (t < 0.62f) 1f else (1f - (t - 0.62f) / 0.38f).coerceIn(0f, 1f)
                    val bAlpha = beamRamp * beamFade
                    val beamW = sizeMin * (0.24f + 0.06f * sin(t * PI.toFloat()))
                    val coreW = beamW * 0.42f
                    val topY = center.y - size.height * 0.65f
                    val botY = center.y + sizeMin * 0.16f

                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0xFFFF9A2E).copy(alpha = 0.48f * bAlpha), color.copy(alpha = 0.85f * bAlpha), Color.Transparent),
                            startY = topY,
                            endY = botY
                        ),
                        topLeft = Offset(center.x - beamW / 2f, topY),
                        size = Size(beamW, botY - topY),
                        cornerRadius = CornerRadius(beamW, beamW)
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.96f * bAlpha * flashScale), color.copy(alpha = 0.72f * bAlpha), Color.Transparent),
                            startY = topY,
                            endY = botY
                        ),
                        topLeft = Offset(center.x - coreW / 2f, topY),
                        size = Size(coreW, botY - topY),
                        cornerRadius = CornerRadius(coreW, coreW)
                    )
                    // Blazing solar corona star + expanding heat ring
                    val coronaR = sizeMin * (0.24f + 0.28f * t)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.95f * bAlpha * flashScale),
                                color.copy(alpha = 0.70f * bAlpha),
                                Color(0xFFFF7A1F).copy(alpha = 0.25f * bAlpha),
                                Color.Transparent
                            ),
                            center = center,
                            radius = coronaR.coerceAtLeast(1f)
                        ),
                        radius = coronaR,
                        center = center
                    )
                    drawFourPointStar(center, sizeMin * (0.34f * bAlpha), Color.White, 0.92f * bAlpha * flashScale, rotationDeg = t * 30f, thickness = 0.14f)
                    drawCircle(
                        color = color.copy(alpha = 0.78f * (1f - t)),
                        radius = sizeMin * (0.14f + 0.48f * t),
                        center = center,
                        style = Stroke(width = sizeMin * 0.028f)
                    )
                }

                AttackFxStyle.ACID_CORROSION -> {
                    // Caustic venomous slash + splattering dark-outlined corrosive droplets dripping under gravity
                    val sweep = (t / 0.28f).coerceIn(0f, 1f)
                    val fade = (1f - ((t - 0.16f) / 0.84f).coerceIn(0f, 1f))
                    val darkRim = Color(0xFF1A290D)
                    val brightAcid = Color(0xFFD9FF70)

                    val slashPath = Path().apply {
                        val s = center + Offset(-sizeMin * 0.36f, -sizeMin * 0.24f)
                        val c = center + Offset(sizeMin * 0.04f, -sizeMin * 0.16f)
                        val e = center + Offset(sizeMin * 0.38f, sizeMin * 0.26f)
                        moveTo(s.x, s.y)
                        quadraticTo(c.x, c.y, e.x, e.y)
                    }
                    drawProgressiveArcSlash(
                        slashPath = slashPath,
                        sweepProgress = sweep,
                        slashAlpha = fade,
                        outerColor = Color(0xFF4B8B1B),
                        coreColor = color,
                        outerStroke = sizeMin * 0.12f,
                        coreStroke = sizeMin * 0.048f
                    )
                    drawCircle(
                        color = color.copy(alpha = 0.72f * fade),
                        radius = sizeMin * (0.12f + 0.36f * t),
                        center = center,
                        style = Stroke(width = sizeMin * 0.024f)
                    )
                    // Bubbling droplets spraying out and dripping down slightly
                    repeat(11) { i ->
                        val a = (i * 33f + (seed % 40)) * (PI.toFloat() / 180f)
                        val dist = sizeMin * (0.12f + (0.24f + (i % 3) * 0.09f) * t)
                        val dripY = sizeMin * 0.16f * t * t
                        val pos = center + Offset(cos(a) * dist, sin(a) * dist + dripY)
                        val r = (sizeMin * (0.024f + (i % 3) * 0.011f) * (1f - 0.25f * t)).coerceAtLeast(2.2f)
                        drawCircle(darkRim.copy(alpha = 0.86f * fade), r * 1.32f, pos)
                        drawCircle(if (i % 2 == 0) brightAcid.copy(alpha = 0.94f * fade) else color.copy(alpha = 0.92f * fade), r, pos)
                    }
                }

                AttackFxStyle.PRECISION_SHOT -> {
                    // Contracting tactical reticle lock-on -> razor-sharp piercing tracer & tight exit spark cone
                    val lockT = (t / 0.28f).coerceIn(0f, 1f)
                    val shotT = ((t - 0.18f) / 0.82f).coerceIn(0f, 1f)
                    val lockFade = (1f - ((t - 0.26f) / 0.34f).coerceIn(0f, 1f))
                    val accentRed = Color(0xFFFF6B7A)

                    // Contracting corner-bracket targeting reticle
                    if (lockFade > 0.01f) {
                        val r = sizeMin * (0.40f - 0.22f * lockT)
                        val bLen = sizeMin * 0.085f
                        val sw = sizeMin * 0.018f
                        val c = if (lockT >= 0.9f) accentRed else color
                        listOf(
                            Offset(-1f, -1f), Offset(1f, -1f),
                            Offset(1f, 1f), Offset(-1f, 1f)
                        ).forEach { corner ->
                            val pt = center + Offset(corner.x * r, corner.y * r)
                            drawLine(c.copy(alpha = 0.92f * lockFade), pt, pt + Offset(-corner.x * bLen, 0f), sw, StrokeCap.Round)
                            drawLine(c.copy(alpha = 0.92f * lockFade), pt, pt + Offset(0f, -corner.y * bLen), sw, StrokeCap.Round)
                        }
                        drawCircle(
                            color = c.copy(alpha = 0.65f * lockFade),
                            radius = r * 0.68f,
                            center = center,
                            style = Stroke(width = sizeMin * 0.012f)
                        )
                    }

                    // Razor piercing tracer slicing straight through center + exit spark cone
                    if (shotT > 0f) {
                        val sFade = (1f - shotT).coerceIn(0f, 1f)
                        val shotAngle = -14f * (PI.toFloat() / 180f)
                        val dir = Offset(cos(shotAngle), sin(shotAngle))
                        val lineStart = center - dir * (sizeMin * 0.54f)
                        val lineEnd = center + dir * (sizeMin * 0.56f)
                        drawLine(
                            brush = Brush.linearGradient(
                                listOf(Color.Transparent, color.copy(alpha = 0.85f * sFade), Color.White.copy(alpha = 0.98f * sFade * flashScale), Color.Transparent),
                                start = lineStart,
                                end = lineEnd
                            ),
                            start = lineStart,
                            end = lineEnd,
                            strokeWidth = sizeMin * (0.048f * sFade).coerceAtLeast(1.8f),
                            cap = StrokeCap.Round
                        )
                        drawFourPointStar(center, sizeMin * (0.24f * sFade), Color.White, 0.95f * sFade * flashScale, rotationDeg = 0f, thickness = 0.14f)
                        // Tight directional exit sparks spraying forward along bullet vector
                        repeat(9) { i ->
                            val spread = (-28f + i * 7f) * (PI.toFloat() / 180f)
                            val sd = Offset(
                                dir.x * cos(spread) - dir.y * sin(spread),
                                dir.x * sin(spread) + dir.y * cos(spread)
                            )
                            val d0 = sizeMin * (0.06f + 0.40f * shotT)
                            val len = sizeMin * (0.08f * (0.4f + 0.6f * sFade))
                            drawLine(
                                color = if (i % 2 == 0) Color.White.copy(alpha = 0.92f * sFade) else Color(0xFFFFD873).copy(alpha = 0.85f * sFade),
                                start = center + sd * d0,
                                end = center + sd * (d0 + len),
                                strokeWidth = sizeMin * 0.014f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }

                AttackFxStyle.BLADE_FLURRY -> {
                    // Staggered triple X-slash combo cutting across the target in rapid succession
                    val violet = Color(0xFFA87BFF)
                    val slashes = listOf(
                        Triple(0.00f, -38f, color),
                        Triple(0.15f, 38f, violet),
                        Triple(0.30f, -6f, Color(0xFF9DF0FF))
                    )
                    slashes.forEachIndexed { idx, (startT, deg, slashColor) ->
                        val local = ((t - startT) / 0.66f).coerceIn(0f, 1f)
                        if (local > 0f) {
                            val sweep = (local / 0.34f).coerceIn(0f, 1f)
                            val sAlpha = if (local < 0.50f) 1f else (1f - (local - 0.50f) / 0.50f).coerceIn(0f, 1f)
                            val rad = deg * (PI.toFloat() / 180f)
                            val d = Offset(cos(rad), sin(rad))
                            val n = Offset(-d.y, d.x)
                            val len = sizeMin * (if (idx == 2) 1.02f else 0.88f)
                            val curveSign = if (idx % 2 == 0) 1f else -1f
                            val p0 = center - d * (len * 0.5f) - n * (sizeMin * 0.06f * curveSign)
                            val p1 = center + d * (len * 0.5f) + n * (sizeMin * 0.08f * curveSign)
                            val pc = center + n * (sizeMin * 0.18f * curveSign)
                            val path = Path().apply { moveTo(p0.x, p0.y); quadraticTo(pc.x, pc.y, p1.x, p1.y) }
                            drawProgressiveArcSlash(
                                slashPath = path,
                                sweepProgress = sweep,
                                slashAlpha = sAlpha,
                                outerColor = if (idx == 1) Color(0xFF6B42FF) else Color(0xFF20A8E8),
                                coreColor = slashColor,
                                outerStroke = sizeMin * (if (idx == 2) 0.13f else 0.105f),
                                coreStroke = sizeMin * (if (idx == 2) 0.052f else 0.042f)
                            )
                        }
                    }
                    // Center cross-cut glint flash
                    val glintFade = (1f - ((t - 0.25f) / 0.75f).coerceIn(0f, 1f))
                    if (t > 0.14f) {
                        drawFourPointStar(center, sizeMin * (0.22f * glintFade), Color.White, 0.88f * glintFade * flashScale, rotationDeg = 45f, thickness = 0.14f)
                    }
                }

                AttackFxStyle.SOURCE_RESONANCE -> {
                    // Harmonic violet-gold resonance wave + 8-point phase star + interference scan-bars
                    val fade = (1f - ((t - 0.15f) / 0.85f).coerceIn(0f, 1f))
                    val gold = Color(0xFFFFD87D)
                    val deepSource = Color(0xFF7B4DFF)

                    // Luminous harmonic bloom
                    val bloomR = sizeMin * (0.24f + 0.34f * t)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.84f * fade * flashScale),
                                color.copy(alpha = 0.52f * fade),
                                deepSource.copy(alpha = 0.20f * fade),
                                Color.Transparent
                            ),
                            center = center,
                            radius = bloomR.coerceAtLeast(1f)
                        ),
                        radius = bloomR,
                        center = center
                    )

                    // Triple expanding harmonic phase rings (violet + gold + outer echo)
                    drawCircle(
                        color = color.copy(alpha = 0.88f * fade),
                        radius = sizeMin * (0.14f + 0.52f * t),
                        center = center,
                        style = Stroke(width = sizeMin * (0.034f * fade).coerceAtLeast(1.8f))
                    )
                    drawCircle(
                        color = gold.copy(alpha = 0.82f * fade),
                        radius = sizeMin * (0.08f + 0.38f * t),
                        center = center,
                        style = Stroke(width = sizeMin * (0.022f * fade).coerceAtLeast(1.2f))
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.55f * fade * flashScale),
                        radius = sizeMin * (0.04f + 0.22f * t),
                        center = center,
                        style = Stroke(width = sizeMin * 0.014f)
                    )

                    // Rotating dual 4-point Source phase star
                    drawFourPointStar(center, sizeMin * (0.30f * (0.4f + 0.6f * fade)), gold, 0.78f * fade, rotationDeg = t * 55f, thickness = 0.15f)
                    drawFourPointStar(center, sizeMin * (0.22f * (0.4f + 0.6f * fade)), Color.White, 0.90f * fade * flashScale, rotationDeg = 45f - t * 40f, thickness = 0.16f)

                    // Crisp harmonic resonance scan-bars pulsing outward
                    repeat(5) { i ->
                        val offsetNorm = (i - 2) * 0.13f
                        val y = center.y + sizeMin * offsetNorm * (1f + 0.35f * t)
                        val halfW = sizeMin * (0.34f - abs(offsetNorm) * 0.85f) * (0.65f + 0.45f * t)
                        val shift = sin(t * PI.toFloat() * 3f + i) * sizeMin * 0.03f
                        drawLine(
                            brush = Brush.horizontalGradient(
                                listOf(Color.Transparent, if (i % 2 == 0) color.copy(alpha = 0.62f * fade) else gold.copy(alpha = 0.58f * fade), Color.Transparent),
                                startX = center.x - halfW + shift,
                                endX = center.x + halfW + shift
                            ),
                            start = Offset(center.x - halfW + shift, y),
                            end = Offset(center.x + halfW + shift, y),
                            strokeWidth = sizeMin * 0.014f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ImpactBurst(
    fx: DamageFxUi,
    modifier: Modifier = Modifier
) {
    com.example.starborn.shared.combat.ElementalImpactBurst(
        eventKey = fx.id,
        element = fx.element,
        critical = fx.critical,
        flashesDisabled = LocalCombatFlashesDisabled.current,
        modifier = modifier
    )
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
    val bubbleModifier = modifier.graphicsLayer {
        translationY = currentY
        translationX = currentX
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
                    val textModifier = if (isBlocked || fx.isImmune) {
                        Modifier.requiredWidth(112.dp)
                    } else {
                        Modifier
                    }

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
                            modifier = textModifier.offset(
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
                        modifier = textModifier,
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
        Text(
            text = fx.displayLabel?.substringBefore(" (") ?: fx.statusId.replace('_', ' '),
            style = MaterialTheme.typography.labelMedium,
            color = accent,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun StatusImpactFlash(
    fx: StatusFxUi,
    modifier: Modifier = Modifier
) {
    val flashesDisabled = LocalCombatFlashesDisabled.current
    val progress = remember { Animatable(0f) }
    LaunchedEffect(fx.id) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 760, easing = FastOutSlowInEasing))
    }
    val normalized = fx.statusId.lowercase(Locale.getDefault())
    val isBlind = normalized == "blind"
    val statusColor = if (isBlind) Color(0xFFE9F5FF) else colorForStatus(fx.statusId)
    val flashScale = if (flashesDisabled) 0.25f else 1f
    Canvas(modifier = modifier) {
        if (size.minDimension <= 0f) return@Canvas
        val t = progress.value.coerceIn(0f, 1f)
        val fade = (1f - t) * flashScale
        val center = Offset(size.width * 0.5f, size.height * 0.48f)
        val radius = size.minDimension * (0.18f + 0.72f * t)
        if (!flashesDisabled) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isBlind) 0.62f * fade else 0.28f * fade),
                        statusColor.copy(alpha = if (isBlind) 0.34f * fade else 0.26f * fade),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius.coerceAtLeast(1f)
                ),
                radius = radius,
                center = center
            )
        }
        drawCircle(
            color = statusColor.copy(alpha = 0.44f * fade),
            radius = size.minDimension * (0.28f + 0.44f * t),
            center = center,
            style = Stroke(width = size.minDimension * 0.035f)
        )
        if (isBlind && !flashesDisabled) {
            val sweepY = size.height * (0.28f + 0.32f * t)
            drawLine(
                color = Color.White.copy(alpha = 0.62f * fade),
                start = Offset(size.width * 0.12f, sweepY),
                end = Offset(size.width * 0.88f, sweepY),
                strokeWidth = size.minDimension * 0.035f,
                cap = StrokeCap.Round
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
                        Image(
                            painter = emotePainter,
                            contentDescription = player.name,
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
