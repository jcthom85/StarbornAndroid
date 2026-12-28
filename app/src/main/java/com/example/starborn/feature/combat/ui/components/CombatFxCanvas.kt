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
    else -> null
}

fun resolveAttackStyle(
    sourceId: String,
    combatState: CombatState?,
    playerIdSet: Set<String>
): AttackFxStyle? {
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
        else -> null
    }
}

fun attackFxDurationFor(style: AttackFxStyle): Long = when (style) {
    AttackFxStyle.NOVA_LASER -> ATTACK_FX_DURATION_MS
    AttackFxStyle.ZEKE_PUNCH -> ATTACK_FX_DURATION_MS
    AttackFxStyle.ORION_JEWEL -> ATTACK_FX_DURATION_MS
    AttackFxStyle.GHOST_SLASH -> ATTACK_FX_DURATION_MS
    AttackFxStyle.OLLIE_TECH -> ATTACK_FX_DURATION_MS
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
    val progress = remember { Animatable(0f) }
    val zekeWords = remember { listOf("BAM!", "WHAM!", "CRACK!", "POW!", "SMASH!") }
    val zekeTextPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.08f
        }
    }
    val seed = remember(fx.id) { abs(fx.id.hashCode()) }
    val zekeWord = remember(fx.id) { zekeWords[seed % zekeWords.size] }
    LaunchedEffect(fx.id) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMillis.toInt(), easing = LinearEasing)
        )
    }
    val t = progress.value
    val fadeStart = 0.7f
    val fadeProgress = ((t - fadeStart) / (1f - fadeStart)).coerceIn(0f, 1f)
    val alpha = 1f - fadeProgress
    val scale = 1f + 0.12f * (1f - t)

    Canvas(modifier = modifier.graphicsLayer { this.alpha = alpha }) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val sizeMin = size.minDimension
        val color = when (fx.style) {
            AttackFxStyle.NOVA_LASER -> Color(0xFF7BE4FF)
            AttackFxStyle.ZEKE_PUNCH -> Color(0xFFFFB74D)
            AttackFxStyle.ORION_JEWEL -> Color(0xFFB388FF)
            AttackFxStyle.GHOST_SLASH -> Color(0xFF80D8FF)
            AttackFxStyle.OLLIE_TECH -> Color(0xFFFFB74D)
        }
        withTransform({
            scale(scale, scale, center)
        }) {
            drawCircle(
                color = color.copy(alpha = 0.16f + 0.08f * (1f - t)),
                radius = sizeMin * 0.48f,
                center = center
            )
            when (fx.style) {
                AttackFxStyle.NOVA_LASER -> {
                    val beamRamp = (t / 0.18f).coerceIn(0f, 1f)
                    val beamFade = if (t < 0.65f) 1f else (1f - (t - 0.65f) / 0.35f).coerceIn(0f, 1f)
                    val beamAlpha = beamRamp * beamFade
                    val beamWidth = sizeMin * (0.1f - 0.02f * t)
                    val beamCore = beamWidth * 0.35f
                    val beamHeight = size.height * (0.5f + 0.25f * (1f - t))
                    val beamTop = center.y - beamHeight
                    val beamBottom = center.y + sizeMin * (0.08f + 0.04f * (1f - t))
                    val beamOuter = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            color.copy(alpha = 0.25f * beamAlpha),
                            color.copy(alpha = 0.75f * beamAlpha),
                            Color.Transparent
                        ),
                        startY = beamTop,
                        endY = beamBottom
                    )
                    drawRoundRect(
                        brush = beamOuter,
                        topLeft = Offset(center.x - beamWidth / 2f, beamTop),
                        size = Size(beamWidth, beamBottom - beamTop),
                        cornerRadius = CornerRadius(beamWidth, beamWidth)
                    )
                    val beamCoreBrush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.95f * beamAlpha),
                            color.copy(alpha = 0.45f * beamAlpha),
                            Color.Transparent
                        ),
                        startY = beamTop,
                        endY = beamBottom
                    )
                    drawRoundRect(
                        brush = beamCoreBrush,
                        topLeft = Offset(center.x - beamCore / 2f, beamTop),
                        size = Size(beamCore, beamBottom - beamTop),
                        cornerRadius = CornerRadius(beamCore, beamCore)
                    )

                    val flareRadius = sizeMin * (0.16f + 0.26f * t)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.9f * (1f - t)),
                                color.copy(alpha = 0.65f * (1f - t)),
                                Color.Transparent
                            ),
                            center = center,
                            radius = flareRadius
                        ),
                        radius = flareRadius,
                        center = center
                    )

                    val shock = ((t - 0.08f) / 0.92f).coerceIn(0f, 1f)
                    val ringRadius = sizeMin * (0.12f + 0.56f * shock)
                    val ringWidth = sizeMin * (0.035f - 0.015f * shock)
                    drawCircle(
                        color = color.copy(alpha = 0.6f * (1f - shock)),
                        radius = ringRadius,
                        center = center,
                        style = Stroke(width = ringWidth)
                    )

                    val crossAlpha = (1f - t).coerceIn(0f, 1f)
                    val crossLength = sizeMin * (0.22f + 0.12f * sin(t * PI.toFloat()))
                    val crossWidth = sizeMin * 0.018f
                    val lineColor = lerp(color, Color.White, 0.4f)
                    drawLine(
                        color = lineColor.copy(alpha = 0.8f * crossAlpha),
                        start = Offset(center.x - crossLength, center.y),
                        end = Offset(center.x + crossLength, center.y),
                        strokeWidth = crossWidth,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = lineColor.copy(alpha = 0.65f * crossAlpha),
                        start = Offset(center.x, center.y - crossLength),
                        end = Offset(center.x, center.y + crossLength),
                        strokeWidth = crossWidth * 0.75f,
                        cap = StrokeCap.Round
                    )

                    val sparkAlpha = (1f - t) * 0.6f
                    repeat(14) { index ->
                        val angle = (index * 26 + seed % 360) * (PI.toFloat() / 180f)
                        val distance = sizeMin * (0.12f + 0.42f * t)
                        val length = sizeMin * (0.05f + 0.04f * (1f - t))
                        val dir = Offset(cos(angle), sin(angle))
                        val start = center + dir * distance
                        val end = center + dir * (distance + length)
                        drawLine(
                            color = Color.White.copy(alpha = sparkAlpha),
                            start = start,
                            end = end,
                            strokeWidth = sizeMin * 0.012f,
                            cap = StrokeCap.Round
                        )
                    }
                }
                AttackFxStyle.ZEKE_PUNCH -> {
                    val slamIn = (t / 0.22f).coerceIn(0f, 1f)
                    val slamOut = if (t < 0.6f) 1f else (1f - (t - 0.6f) / 0.4f).coerceIn(0f, 1f)
                    val slamAlpha = slamIn * slamOut

                    val impactGlow = (1f - t).coerceIn(0f, 1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.85f * impactGlow),
                                color.copy(alpha = 0.6f * impactGlow),
                                Color.Transparent
                            ),
                            center = center,
                            radius = sizeMin * 0.22f
                        ),
                        radius = sizeMin * 0.22f,
                        center = center
                    )

                    val shock = ((t - 0.05f) / 0.95f).coerceIn(0f, 1f)
                    val ringRadius = sizeMin * (0.18f + 0.56f * shock)
                    val ringWidth = sizeMin * (0.05f - 0.02f * shock)
                    drawCircle(
                        color = color.copy(alpha = 0.55f * (1f - shock)),
                        radius = ringRadius,
                        center = center,
                        style = Stroke(width = ringWidth)
                    )

                    val shardAlpha = (1f - shock) * 0.75f
                    repeat(12) { index ->
                        val angle = (index * 27 + seed % 360) * (PI.toFloat() / 180f)
                        val dir = Offset(cos(angle), sin(angle))
                        val start = center + dir * (sizeMin * (0.12f + 0.32f * shock))
                        val end = start + dir * (sizeMin * (0.08f + 0.06f * (1f - shock)))
                        drawLine(
                            color = Color.White.copy(alpha = shardAlpha),
                            start = start,
                            end = end,
                            strokeWidth = sizeMin * 0.02f,
                            cap = StrokeCap.Round
                        )
                    }

                    repeat(6) { index ->
                        val angleDeg = (index * 60 + seed % 45).toFloat()
                        val angle = angleDeg * (PI.toFloat() / 180f)
                        val dir = Offset(cos(angle), sin(angle))
                        val tileSize = sizeMin * (0.045f + 0.015f * (1f - t))
                        val dist = sizeMin * (0.16f + 0.36f * shock)
                        val pos = center + dir * dist
                        withTransform({
                            translate(pos.x - tileSize / 2f, pos.y - tileSize / 2f)
                            rotate(angleDeg + 45f, pivot = Offset(tileSize / 2f, tileSize / 2f))
                        }) {
                            drawRoundRect(
                                color = color.copy(alpha = 0.35f * (1f - shock)),
                                topLeft = Offset.Zero,
                                size = Size(tileSize, tileSize),
                                cornerRadius = CornerRadius(tileSize * 0.2f, tileSize * 0.2f)
                            )
                        }
                    }

                    val bubbleScale = 0.85f + 0.22f * sin(t * PI.toFloat())
                    val bubbleRotation = -6f + 12f * sin(t * PI.toFloat() * 1.2f)
                    val bubbleOuter = sizeMin * 0.26f
                    val bubbleInner = bubbleOuter * 0.68f
                    val spikes = 14
                    val bubblePath = Path().apply {
                        for (i in 0 until spikes) {
                            val angle = (i * (2f * PI.toFloat() / spikes)) + t * 0.6f
                            val radius = if (i % 2 == 0) bubbleOuter else bubbleInner
                            val x = center.x + cos(angle) * radius
                            val y = center.y + sin(angle) * radius
                            if (i == 0) moveTo(x, y) else lineTo(x, y)
                        }
                        close()
                    }
                    val bubbleFill = Color(0xFFFFF3E0).copy(alpha = 0.95f * slamAlpha)
                    val bubbleStroke = color.copy(alpha = 0.9f * slamAlpha)
                    withTransform({
                        scale(bubbleScale, bubbleScale, center)
                        rotate(bubbleRotation, center)
                    }) {
                        drawPath(bubblePath, bubbleFill)
                        drawPath(
                            bubblePath,
                            bubbleStroke,
                            style = Stroke(width = sizeMin * 0.02f)
                        )
                    }

                    val baseTextSize = sizeMin * 0.16f * bubbleScale
                    val textColor = Color(0xFF1B1B1B).copy(alpha = slamAlpha)
                    zekeTextPaint.textSize = baseTextSize
                    zekeTextPaint.color = textColor.toArgb()
                    zekeTextPaint.setShadowLayer(
                        sizeMin * 0.02f,
                        0f,
                        sizeMin * 0.01f,
                        color.copy(alpha = 0.5f * slamAlpha).toArgb()
                    )
                    val maxTextWidth = bubbleInner * 2f
                    val measuredWidth = zekeTextPaint.measureText(zekeWord)
                    if (measuredWidth > maxTextWidth) {
                        zekeTextPaint.textSize = baseTextSize * (maxTextWidth / measuredWidth)
                    }
                    val fm = zekeTextPaint.fontMetrics
                    val textY = center.y - (fm.ascent + fm.descent) / 2f
                    drawIntoCanvas { canvas ->
                        val nativeCanvas = canvas.nativeCanvas
                        nativeCanvas.save()
                        nativeCanvas.rotate(bubbleRotation, center.x, center.y)
                        nativeCanvas.drawText(zekeWord, center.x, textY, zekeTextPaint)
                        nativeCanvas.restore()
                    }
                }
                AttackFxStyle.ORION_JEWEL -> {
                    val pulse = 0.5f + 0.5f * sin(t * PI.toFloat() * 2f)
                    val auraAlpha = (1f - t) * 0.55f
                    val coreColor = lerp(color, Color.White, 0.4f)
                    val accentColor = lerp(color, Color(0xFF7C4DFF), 0.5f)

                    val auraRadius = sizeMin * (0.28f + 0.18f * pulse)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = auraAlpha),
                                color.copy(alpha = 0.18f * auraAlpha),
                                Color.Transparent
                            ),
                            center = center,
                            radius = auraRadius
                        ),
                        radius = auraRadius,
                        center = center
                    )

                    val ringRadius = sizeMin * (0.18f + 0.48f * t)
                    val ringWidth = sizeMin * (0.022f + 0.01f * (1f - t))
                    val ringRect = Rect(center = center, radius = ringRadius)
                    val segmentSweep = 38f
                    repeat(6) { index ->
                        val start = index * 60f + t * 120f
                        drawArc(
                            color = coreColor.copy(alpha = 0.6f * (1f - t)),
                            startAngle = start,
                            sweepAngle = segmentSweep,
                            useCenter = false,
                            topLeft = ringRect.topLeft,
                            size = ringRect.size,
                            style = Stroke(width = ringWidth, cap = StrokeCap.Round)
                        )
                    }

                    val beamLength = sizeMin * (0.34f + 0.16f * (1f - t))
                    val beamWidth = sizeMin * 0.022f
                    repeat(4) { index ->
                        val angle = (45f + index * 90f + t * 25f) * (PI.toFloat() / 180f)
                        val dir = Offset(cos(angle), sin(angle))
                        drawLine(
                            color = coreColor.copy(alpha = 0.7f * (1f - t)),
                            start = center - dir * (beamLength * 0.15f),
                            end = center + dir * beamLength,
                            strokeWidth = beamWidth,
                            cap = StrokeCap.Round
                        )
                    }

                    val jewelSize = sizeMin * (0.12f + 0.02f * pulse)
                    val innerSize = jewelSize * 0.55f
                    val jewelPath = Path().apply {
                        moveTo(center.x, center.y - jewelSize)
                        lineTo(center.x + jewelSize, center.y)
                        lineTo(center.x, center.y + jewelSize)
                        lineTo(center.x - jewelSize, center.y)
                        close()
                    }
                    val innerPath = Path().apply {
                        moveTo(center.x, center.y - innerSize)
                        lineTo(center.x + innerSize, center.y)
                        lineTo(center.x, center.y + innerSize)
                        lineTo(center.x - innerSize, center.y)
                        close()
                    }
                    withTransform({
                        rotate(18f + 140f * t, center)
                    }) {
                        drawPath(jewelPath, coreColor.copy(alpha = 0.85f))
                        drawPath(
                            jewelPath,
                            color.copy(alpha = 0.4f),
                            style = Stroke(width = sizeMin * 0.012f)
                        )
                        drawPath(innerPath, Color.White.copy(alpha = 0.8f * (1f - t)))
                    }

                    val orbitBase = sizeMin * (0.2f + 0.06f * sin(t * PI.toFloat()))
                    repeat(12) { index ->
                        val angle = (index * 30 + seed % 360) * (PI.toFloat() / 180f) + t * 1.8f
                        val wobble = 0.85f + 0.2f * sin(t * PI.toFloat() * 2.6f + index)
                        val pos = center + Offset(cos(angle), sin(angle)) * (orbitBase * wobble)
                        val moteSize = sizeMin * (0.012f + 0.006f * (1f - t))
                        drawCircle(
                            color = accentColor.copy(alpha = 0.6f * (1f - t)),
                            radius = moteSize,
                            center = pos
                        )
                    }

                    val rippleRadius = sizeMin * (0.12f + 0.6f * t)
                    drawCircle(
                        color = accentColor.copy(alpha = 0.35f * (1f - t)),
                        radius = rippleRadius,
                        center = center,
                        style = Stroke(width = sizeMin * 0.018f)
                    )
                }
                AttackFxStyle.GHOST_SLASH -> {
                    val slashIn = (t / 0.18f).coerceIn(0f, 1f)
                    val slashOut = if (t < 0.55f) 1f else (1f - (t - 0.55f) / 0.45f).coerceIn(0f, 1f)
                    val slashAlpha = slashIn * slashOut
                    val angleJitter = ((seed % 9) - 4) * 2.2f
                    val angleDeg = -35f + angleJitter
                    val theta = angleDeg * (PI.toFloat() / 180f)
                    val dir = Offset(cos(theta), sin(theta))
                    val normal = Offset(-dir.y, dir.x)

                    val length = sizeMin * (0.95f + 0.08f * (1f - t))
                    val start = center - dir * length * 0.5f - normal * sizeMin * 0.1f
                    val end = center + dir * length * 0.5f + normal * sizeMin * 0.16f
                    val control = center + normal * sizeMin * 0.28f
                    val slashPath = Path().apply {
                        moveTo(start.x, start.y)
                        quadraticTo(control.x, control.y, end.x, end.y)
                    }

                    val trailBrush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0f to Color.Transparent,
                            0.45f to color.copy(alpha = 0.2f * slashAlpha),
                            1f to color.copy(alpha = 0.6f * slashAlpha)
                        ),
                        start = start,
                        end = end
                    )
                    val coreBrush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0f to color.copy(alpha = 0.2f * slashAlpha),
                            0.6f to color.copy(alpha = 0.85f * slashAlpha),
                            1f to Color.White.copy(alpha = 0.95f * slashAlpha)
                        ),
                        start = start,
                        end = end
                    )

                    val outerWidth = sizeMin * (0.16f - 0.04f * t)
                    val coreWidth = sizeMin * (0.08f - 0.02f * t)
                    val highlightWidth = sizeMin * 0.024f
                    drawPath(
                        path = slashPath,
                        brush = trailBrush,
                        style = Stroke(width = outerWidth, cap = StrokeCap.Round)
                    )
                    drawPath(
                        path = slashPath,
                        brush = coreBrush,
                        style = Stroke(width = coreWidth, cap = StrokeCap.Round)
                    )
                    drawPath(
                        path = slashPath,
                        color = Color.White.copy(alpha = 0.75f * slashAlpha),
                        style = Stroke(width = highlightWidth, cap = StrokeCap.Round)
                    )

                    val afterOffset = normal * sizeMin * 0.08f * (1f - t)
                    val afterPath = Path().apply {
                        moveTo(start.x + afterOffset.x, start.y + afterOffset.y)
                        quadraticTo(
                            control.x + afterOffset.x,
                            control.y + afterOffset.y,
                            end.x + afterOffset.x,
                            end.y + afterOffset.y
                        )
                    }
                    drawPath(
                        path = afterPath,
                        color = color.copy(alpha = 0.2f * slashAlpha),
                        style = Stroke(width = sizeMin * 0.06f, cap = StrokeCap.Round)
                    )

                    val speedAlpha = (1f - t) * 0.4f
                    repeat(6) { index ->
                        val offset = (index - 2.5f) * sizeMin * 0.035f
                        val lineStart = center - dir * sizeMin * (0.22f + 0.06f * index) + normal * offset
                        val lineEnd = lineStart + dir * sizeMin * 0.12f
                        drawLine(
                            color = color.copy(alpha = speedAlpha),
                            start = lineStart,
                            end = lineEnd,
                            strokeWidth = sizeMin * 0.012f,
                            cap = StrokeCap.Round
                        )
                    }

                    val sparkBurst = ((t - 0.08f) / 0.35f).coerceIn(0f, 1f)
                    repeat(10) { index ->
                        val spread = -0.6f + index * (1.2f / 9f)
                        val sparkAngle = theta + spread
                        val sparkDir = Offset(cos(sparkAngle), sin(sparkAngle))
                        val sparkLen = sizeMin * (0.04f + 0.07f * (1f - t))
                        val sparkStart = end + sparkDir * sizeMin * 0.02f
                        val sparkEnd = sparkStart + sparkDir * sparkLen
                        drawLine(
                            color = Color.White.copy(alpha = 0.7f * sparkBurst),
                            start = sparkStart,
                            end = sparkEnd,
                            strokeWidth = sizeMin * 0.008f,
                            cap = StrokeCap.Round
                        )
                    }

                    val glintAlpha = (1f - t) * slashAlpha
                    val glintSize = sizeMin * 0.06f
                    drawLine(
                        color = Color.White.copy(alpha = 0.8f * glintAlpha),
                        start = end - normal * glintSize * 0.5f,
                        end = end + normal * glintSize * 0.5f,
                        strokeWidth = sizeMin * 0.012f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.6f * glintAlpha),
                        start = end - dir * glintSize * 0.35f,
                        end = end + dir * glintSize * 0.35f,
                        strokeWidth = sizeMin * 0.008f,
                        cap = StrokeCap.Round
                    )

                    val mistAlpha = (1f - t) * 0.25f
                    val mist = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.2f * mistAlpha),
                            color.copy(alpha = 0.12f * mistAlpha),
                            Color.Transparent
                        ),
                        center = center,
                        radius = sizeMin * 0.4f
                    )
                    drawCircle(brush = mist, radius = sizeMin * 0.4f, center = center)
                }
                AttackFxStyle.OLLIE_TECH -> {
                    val pulseAlpha = (1f - t * 0.65f).coerceIn(0f, 1f)
                    val ringRadius = sizeMin * (0.16f + 0.28f * t)
                    drawCircle(
                        color = Color(0xFFFFB74D).copy(alpha = 0.78f * pulseAlpha),
                        radius = ringRadius,
                        center = center,
                        style = Stroke(width = sizeMin * (0.042f * (1f - 0.35f * t)))
                    )
                    drawCircle(
                        color = Color(0xFF4DD0E1).copy(alpha = 0.72f * pulseAlpha),
                        radius = ringRadius * 0.72f,
                        center = center,
                        style = Stroke(width = sizeMin * 0.025f)
                    )
                    val arcCount = 4
                    val baseAngle = t * 140f
                    val arcRectSize = Size(ringRadius * 1.75f, ringRadius * 1.75f)
                    val arcTopLeft = Offset(center.x - arcRectSize.width / 2f, center.y - arcRectSize.height / 2f)
                    for (i in 0 until arcCount) {
                        drawArc(
                            color = Color.White.copy(alpha = 0.85f * pulseAlpha),
                            startAngle = baseAngle + i * 90f,
                            sweepAngle = 42f,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcRectSize,
                            style = Stroke(width = sizeMin * 0.032f, cap = StrokeCap.Round)
                        )
                    }
                    val sparkCount = if (fx.critical) 10 else 6
                    for (i in 0 until sparkCount) {
                        val angle = ((i.toFloat() / sparkCount) * 360f + 35f * t) * (PI / 180f)
                        val inner = sizeMin * (0.08f + 0.14f * t)
                        val outer = inner + sizeMin * (0.12f * (1f - 0.3f * t))
                        val start = Offset(
                            x = center.x + cos(angle).toFloat() * inner,
                            y = center.y + sin(angle).toFloat() * inner
                        )
                        val end = Offset(
                            x = center.x + cos(angle).toFloat() * outer,
                            y = center.y + sin(angle).toFloat() * outer
                        )
                        drawLine(
                            color = if (i % 2 == 0) Color(0xFFFFD54F).copy(alpha = pulseAlpha) else Color(0xFF80DEEA).copy(alpha = pulseAlpha),
                            start = start,
                            end = end,
                            strokeWidth = sizeMin * 0.022f,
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
