package com.example.starborn.ui.combat

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.starborn.domain.combat.CombatLogEntry
import com.example.starborn.domain.combat.CombatState
import com.example.starborn.domain.combat.WardenLockOn
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class WardenFieldVisualState(
    val testTag: String,
    val statusLabel: String,
    val statusColor: Color,
    val accessibilityDescription: String
) {
    ZEKE_HOLDING_SEAM(
        testTag = "warden-field-seam",
        statusLabel = "SEAM HELD OPEN",
        statusColor = Color(0xFFFFC467),
        accessibilityDescription = "Zeke is holding the riot shield seam open for Nova"
    ),
    NOVA_RELAY_MARKED(
        testTag = "warden-field-relay",
        statusLabel = "SHIELD MARKED",
        statusColor = Color(0xFF65E8FF),
        accessibilityDescription = "Arc Tether conducting across the riot shield"
    ),
    VENTS_DISCHARGED(
        testTag = "warden-field-vent",
        statusLabel = "VENTS DISCHARGED · EXPOSED",
        statusColor = Color(0xFF65E8FF),
        accessibilityDescription = "Armor vents discharging; Triple Burst stopped and Warden exposed"
    ),
    SHIELD_WEDGED(
        testTag = "warden-field-wedge",
        statusLabel = "SHIELD WEDGED · WEAKER BURST",
        statusColor = Color(0xFFFFC467),
        accessibilityDescription = "Riot shield wedged open; burst weakened"
    ),
    SHIELD_GAP_OPEN(
        testTag = "warden-field-gap",
        statusLabel = "SHIELD GAP OPEN",
        statusColor = Color(0xFFFFD54F),
        accessibilityDescription = "Gap open through the riot shield for the next attack"
    )
}

fun resolveWardenFieldVisualState(state: CombatState?, combatantId: String): WardenFieldVisualState? {
    if (state == null || state.outcome != null || combatantId.substringBefore('#') != "the_iron_warden") return null
    val warden = state.combatants[combatantId] ?: return null
    if (!warden.isAlive) return null
    if (state.authored.wedgedShield == combatantId) {
        val burstPending = state.authored.preparations[combatantId]?.skillId == "triple_burst"
        val gapLogged = state.log.lastOrNull {
            it is CombatLogEntry.PassiveTriggered && WardenLockOn.isSignal(it.label)
        }?.let { (it as CombatLogEntry.PassiveTriggered).label == WardenLockOn.GAP } == true
        return if (!burstPending || gapLogged) {
            WardenFieldVisualState.SHIELD_GAP_OPEN
        } else {
            WardenFieldVisualState.SHIELD_WEDGED
        }
    }
    if (WardenLockOn.ventsDischarging(state, combatantId)) {
        return WardenFieldVisualState.VENTS_DISCHARGED
    }
    if (WardenLockOn.zekeHoldingSeam(state, combatantId)) {
        return WardenFieldVisualState.ZEKE_HOLDING_SEAM
    }
    if (WardenLockOn.novaMarkedRelay(state, combatantId)) {
        return WardenFieldVisualState.NOVA_RELAY_MARKED
    }
    return null
}

// Keep the face, chest and lower-right Opening arrows clear. The matching readout
// remains available with motion off or while the texture is unavailable.
@Composable
private fun WardenShieldAccent(
    state: WardenFieldVisualState,
    reducedMotion: Boolean,
    modifier: Modifier,
    loadArt: @Composable (String) -> Painter?
) {
    val art = when (state) {
        WardenFieldVisualState.ZEKE_HOLDING_SEAM -> "fx/fx_zeke_punch"
        WardenFieldVisualState.NOVA_RELAY_MARKED -> "fx/fx_shock_arc"
        WardenFieldVisualState.VENTS_DISCHARGED -> "status/status_exposed"
        WardenFieldVisualState.SHIELD_WEDGED -> "status/status_discord"
        WardenFieldVisualState.SHIELD_GAP_OPEN -> "status/status_marked"
    }
    val painter = loadArt("images/combat/$art.png")
    val pulse = if (reducedMotion) null else rememberInfiniteTransition(label = "shield").animateFloat(
        0f, 1f, infiniteRepeatable(tween(820, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "shield light"
    )
    Box(modifier.testTag(state.testTag).semantics { contentDescription = state.accessibilityDescription }) {
        if (painter != null) {
            Image(painter, contentDescription = null, modifier = Modifier.align(Alignment.CenterEnd)
                .fillMaxSize(.30f).graphicsLayer {
                    translationX = -size.width * .23f
                    translationY = -size.height * .41f
                    alpha = .76f + .24f * (pulse?.value ?: .55f)
                })
        }
    }
}

/**
 * Diegetic mechanical state drawn directly over the Iron Warden's figure so every partnership
 * state and lock-on resolution reads clearly on the battlefield even with damage numbers hidden.
 */
@Composable
fun WardenBattlefieldOverlay(
    state: CombatState?,
    combatantId: String,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    loadArt: (@Composable (String) -> Painter?)? = null
) {
    val visualState = resolveWardenFieldVisualState(state, combatantId) ?: return
    if (loadArt != null) {
        WardenShieldAccent(visualState, reducedMotion, modifier, loadArt)
        return
    }
    // Retain the original presentation for callers without the Android art loader.
    val transition = rememberInfiniteTransition(label = "warden_field_${visualState.name}")
    val animatedPulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 820, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "warden_pulse"
    )
    val animatedRise by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "warden_rise"
    )
    val pulse = if (reducedMotion) 0.55f else animatedPulse
    val rise = if (reducedMotion) 0.45f else animatedRise

    Canvas(
        modifier = modifier
            .testTag(visualState.testTag)
            .semantics { contentDescription = visualState.accessibilityDescription }
    ) {
        val minDim = size.minDimension
        if (minDim <= 0f) return@Canvas
        val cx = size.width * 0.5f
        val cy = size.height * 0.52f
        val stroke = (minDim * 0.022f).coerceAtLeast(1.8f)
        val steel = Color(0xFFB8CFE0)
        val amber = Color(0xFFFFC467)
        val cyan = Color(0xFF65E8FF)

        when (visualState) {
            WardenFieldVisualState.ZEKE_HOLDING_SEAM -> {
                // Glowing vertical vent seam pried open by amber hydraulic brackets
                val seamHalfGap = minDim * (0.042f + 0.010f * pulse)
                val topY = cy - minDim * 0.19f
                val bottomY = cy + minDim * 0.21f
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            cyan.copy(alpha = 0.18f),
                            cyan.copy(alpha = 0.52f + 0.22f * pulse),
                            cyan.copy(alpha = 0.18f)
                        ),
                        startY = topY,
                        endY = bottomY
                    ),
                    topLeft = Offset(cx - seamHalfGap, topY),
                    size = Size(seamHalfGap * 2f, bottomY - topY),
                    cornerRadius = CornerRadius(stroke, stroke)
                )
                for (side in listOf(-1f, 1f)) {
                    val edgeX = cx + side * seamHalfGap
                    drawLine(
                        color = steel.copy(alpha = 0.9f),
                        start = Offset(edgeX, topY),
                        end = Offset(edgeX, bottomY),
                        strokeWidth = stroke
                    )
                    // Zeke's amber pry-clamps holding both shield halves apart
                    for (clampY in listOf(cy - minDim * 0.07f, cy + minDim * 0.08f)) {
                        val bracket = Path().apply {
                            moveTo(edgeX + side * minDim * 0.075f, clampY - minDim * 0.032f)
                            lineTo(edgeX, clampY)
                            lineTo(edgeX + side * minDim * 0.075f, clampY + minDim * 0.032f)
                        }
                        drawPath(
                            path = bracket,
                            color = amber,
                            style = Stroke(width = stroke * 1.25f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }
                // Exposed vent core spark inside the held seam
                drawCircle(
                    color = Color.White.copy(alpha = 0.85f),
                    radius = minDim * (0.024f + 0.008f * pulse),
                    center = Offset(cx, cy)
                )
            }

            WardenFieldVisualState.NOVA_RELAY_MARKED -> {
                // Conductive Arc Tether coils bridged across the upper riot shield
                val arcRadius = minDim * 0.22f
                for (row in listOf(-0.06f, 0.04f)) {
                    val y = cy + minDim * row
                    val arcPath = Path().apply {
                        moveTo(cx - arcRadius, y)
                        lineTo(cx - arcRadius * 0.42f, y - minDim * 0.035f)
                        lineTo(cx + arcRadius * 0.12f, y + minDim * 0.032f)
                        lineTo(cx + arcRadius * 0.56f, y - minDim * 0.028f)
                        lineTo(cx + arcRadius, y)
                    }
                    drawPath(
                        path = arcPath,
                        color = cyan.copy(alpha = 0.65f + 0.28f * pulse),
                        style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
                for (side in listOf(-1f, 1f)) {
                    drawCircle(
                        color = cyan,
                        radius = stroke * 1.3f,
                        center = Offset(cx + side * arcRadius, cy - minDim * 0.01f)
                    )
                }
            }

            WardenFieldVisualState.VENTS_DISCHARGED -> {
                // Three pressurized steam + electric vent plumes discharging upward from armor vents
                val grillTop = cy + minDim * 0.05f
                for (bar in 0..2) {
                    val gy = grillTop + bar * minDim * 0.042f
                    drawLine(
                        color = steel.copy(alpha = 0.85f),
                        start = Offset(cx - minDim * 0.17f, gy),
                        end = Offset(cx + minDim * 0.17f, gy),
                        strokeWidth = stroke * 0.95f,
                        cap = StrokeCap.Round
                    )
                }
                for (lane in listOf(-1f, 0f, 1f)) {
                    val startX = cx + lane * minDim * 0.11f
                    val endX = startX + lane * minDim * (0.05f + 0.03f * rise)
                    val plumeHeight = minDim * (0.20f + (if (lane == 0f) 0.08f else 0.03f) + 0.05f * pulse)
                    val endY = grillTop - plumeHeight
                    drawLine(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, cyan.copy(alpha = 0.88f), Color.White.copy(alpha = 0.92f)),
                            startY = endY,
                            endY = grillTop
                        ),
                        start = Offset(startX, grillTop),
                        end = Offset(endX, endY),
                        strokeWidth = stroke * 1.55f,
                        cap = StrokeCap.Round
                    )
                    val puffY = grillTop - plumeHeight * (0.45f + 0.45f * rise)
                    val puffAlpha = (1f - rise * 0.7f).coerceIn(0.25f, 0.85f)
                    drawCircle(
                        color = cyan.copy(alpha = 0.34f * puffAlpha),
                        radius = minDim * (0.040f + 0.024f * rise),
                        center = Offset(startX + lane * minDim * 0.03f * rise, puffY)
                    )
                }
            }

            WardenFieldVisualState.SHIELD_WEDGED,
            WardenFieldVisualState.SHIELD_GAP_OPEN -> {
                val isGapOpen = visualState == WardenFieldVisualState.SHIELD_GAP_OPEN
                val gapHalf = minDim * if (isGapOpen) (0.085f + 0.015f * pulse) else (0.052f + 0.008f * pulse)
                val plateTop = cy - minDim * 0.22f
                val plateBottom = cy + minDim * 0.22f
                for (side in listOf(-1f, 1f)) {
                    val innerX = cx + side * gapHalf
                    val outerX = cx + side * minDim * 0.24f
                    val plate = Path().apply {
                        moveTo(innerX, plateTop)
                        lineTo(outerX, plateTop + minDim * 0.05f)
                        lineTo(outerX - side * minDim * 0.02f, plateBottom - minDim * 0.07f)
                        lineTo(innerX, plateBottom)
                        close()
                    }
                    drawPath(
                        path = plate,
                        color = steel.copy(alpha = 0.16f)
                    )
                    drawPath(
                        path = plate,
                        color = steel.copy(alpha = 0.86f),
                        style = Stroke(width = stroke, join = StrokeJoin.Round)
                    )
                }
                // Amber wedge spike / open gold breach diamond
                if (isGapOpen) {
                    val diamondR = minDim * (0.072f + 0.012f * pulse)
                    val breach = Path().apply {
                        moveTo(cx, cy - diamondR)
                        lineTo(cx + diamondR * 0.78f, cy)
                        lineTo(cx, cy + diamondR)
                        lineTo(cx - diamondR * 0.78f, cy)
                        close()
                    }
                    drawPath(breach, Color(0xFFFFD54F).copy(alpha = 0.30f))
                    drawPath(
                        breach,
                        Color(0xFFFFE082),
                        style = Stroke(width = stroke * 1.25f, join = StrokeJoin.Round)
                    )
                    drawCircle(Color.White.copy(alpha = 0.9f), stroke * 1.2f, Offset(cx, cy))
                } else {
                    val wedgePath = Path().apply {
                        moveTo(cx - minDim * 0.055f, plateTop - minDim * 0.02f)
                        lineTo(cx + minDim * 0.055f, plateTop - minDim * 0.02f)
                        lineTo(cx, cy + minDim * 0.11f)
                        close()
                    }
                    drawPath(wedgePath, amber.copy(alpha = 0.88f))
                    drawPath(wedgePath, Color.White.copy(alpha = 0.65f), style = Stroke(width = stroke * 0.6f))
                }
            }
        }
    }
}

/**
 * Non-numeric hexagonal shield deflection flash shown when Guard or Brace absorbs incoming damage,
 * ensuring defended hits read unmistakably even with floating damage numbers hidden.
 */
@Composable
fun DefendedShieldFlashOverlay(
    eventKey: Any,
    targetId: String,
    braced: Boolean = false,
    flashesDisabled: Boolean = false,
    modifier: Modifier = Modifier
) {
    val progress = remember(eventKey) { Animatable(0f) }
    LaunchedEffect(eventKey) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 560, easing = FastOutSlowInEasing))
    }
    val t = progress.value.coerceIn(0f, 1f)
    if (t >= 0.999f) return
    val baseColor = if (braced) Color(0xFF80E7A0) else Color(0xFF65E8FF)
    val fade = (1f - t).coerceIn(0f, 1f) * if (flashesDisabled) 0.55f else 1f

    Canvas(
        modifier = modifier
            .testTag("combat-defended-shield-$targetId")
            .semantics { contentDescription = if (braced) "Braced impact" else "Guarded impact" }
    ) {
        val minDim = size.minDimension
        if (minDim <= 0f) return@Canvas
        val center = Offset(size.width * 0.5f, size.height * 0.5f)
        val radius = minDim * (0.34f + 0.10f * t)
        val stroke = (minDim * 0.032f * (1f - 0.35f * t)).coerceAtLeast(2.dp.toPx())

        val hex = Path().apply {
            for (i in 0 until 6) {
                val angle = (i * 60.0 - 30.0) * (PI / 180.0)
                val px = center.x + cos(angle).toFloat() * radius
                val py = center.y + sin(angle).toFloat() * radius
                if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
        }
        drawPath(hex, baseColor.copy(alpha = 0.20f * fade))
        drawPath(hex, baseColor.copy(alpha = 0.92f * fade), style = Stroke(width = stroke, join = StrokeJoin.Round))
        drawPath(hex, Color.White.copy(alpha = 0.65f * fade), style = Stroke(width = stroke * 0.42f, join = StrokeJoin.Round))

        // Radial deflection sparks flying outward off the barrier face
        for (i in 0 until 6) {
            val angle = (i * 60.0) * (PI / 180.0)
            val dir = Offset(cos(angle).toFloat(), sin(angle).toFloat())
            val inner = radius * (0.92f + 0.18f * t)
            val outer = inner + minDim * 0.09f * (1f - t * 0.5f)
            drawLine(
                color = Color.White.copy(alpha = 0.85f * fade),
                start = center + dir * inner,
                end = center + dir * outer,
                strokeWidth = (stroke * 0.55f).coerceAtLeast(1.5f),
                cap = StrokeCap.Round
            )
        }
    }
}
