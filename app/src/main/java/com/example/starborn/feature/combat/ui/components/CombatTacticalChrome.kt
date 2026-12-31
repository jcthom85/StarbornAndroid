package com.example.starborn.feature.combat.ui.components

import com.example.starborn.shared.combat.TUNE_WORLD_ID
import com.example.starborn.shared.combat.TuneWorldChoir
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.starborn.R
import com.example.starborn.domain.combat.CombatState
import com.example.starborn.domain.model.Enemy
import com.example.starborn.domain.model.Player
import com.example.starborn.feature.combat.ui.CombatNameFont
import com.example.starborn.ui.background.rememberAssetPainter
import com.example.starborn.ui.background.rememberCachedAssetPainterOrNull
import kotlinx.coroutines.delay
import java.util.Locale

private val TacticalGold = Color(0xFFFFD67B)
private val TacticalAmber = Color(0xFFFB923C)
private val TacticalCoral = Color(0xFFFF7676)

/** Distinct, vibrant per-crew battle signature colors (all clearly distinct from gold READY). */
fun combatSignatureColor(characterId: String?): Color = when (characterId?.trim()?.lowercase(Locale.ROOT)) {
    "nova", "player" -> Color(0xFFE879F9)
    "zeke" -> Color(0xFF60A5FA)
    "orion" -> Color(0xFF67E8F9)
    "gh0st", "ghost" -> Color(0xFFA78BFA)
    "jed" -> Color(0xFFFFB866)
    else -> Color(0xFF7FF1D8)
}

/** Secondary accent for dual-tone Carbon rims and cut-in highlights. */
fun combatSignatureSecondary(characterId: String?): Color = when (characterId?.trim()?.lowercase(Locale.ROOT)) {
    "nova", "player" -> Color(0xFFFB923C)
    "zeke" -> Color(0xFFFFD67B)
    "orion" -> Color(0xFFE2E8F0)
    "gh0st", "ghost" -> Color(0xFF38BDF8)
    "jed" -> Color(0xFFF59E0B)
    else -> Color(0xFF67E8F9)
}

/** Shared Carbon obsidian panel base subtly tinted by the room's palette. */
fun combatCarbonPanelColor(themeBg: Color?): Color {
    val obsidian = Color(0xFF0A1120)
    return if (themeBg == null) obsidian else lerp(obsidian, themeBg.copy(alpha = 1f), 0.18f)
}

/** Unified Carbon tactical Close / Back button shared across combat drawers and sheets. */
@Composable
fun CombatDrawerCloseButton(
    label: String = "Close",
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Filled.Close,
    minHeight: Dp = 38.dp
) {
    val shape = RoundedCornerShape(9.dp)
    Surface(
        shape = shape,
        color = Color(0xFF141E2F),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.56f)),
        modifier = modifier
            .heightIn(min = minHeight)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .carbonTacticalChrome(
                    accent = accent,
                    topRimAlpha = 0.55f,
                    bracketAlpha = 0f
                )
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = CombatNameFont,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp,
                    color = Color.White
                ),
                maxLines = 1
            )
        }
    }
}

/** Unified Carbon tactical "Use" button shared across Abilities and Items drawers. */
@Composable
fun CombatDrawerUseButton(
    label: String,
    enabled: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    maxOvercharge: Boolean = false,
    onDisabledClick: (() -> Unit)? = null,
    minHeight: Dp = 38.dp,
    minWidth: Dp = 70.dp
) {
    val shape = RoundedCornerShape(9.dp)
    val effectiveAccent = if (maxOvercharge && enabled) TacticalGold else accent
    val gradient = when {
        !enabled -> listOf(Color(0xFF121824), Color(0xFF0C111A))
        maxOvercharge -> listOf(Color(0xFF563B12), Color(0xFF24170B))
        highlighted -> listOf(lerp(Color(0xFF1A253B), effectiveAccent, 0.30f), Color(0xFF111728))
        else -> listOf(lerp(Color(0xFF1B2438), effectiveAccent, 0.20f), Color(0xFF101726))
    }
    val borderColor = when {
        !enabled -> Color.White.copy(alpha = 0.16f)
        maxOvercharge -> TacticalGold.copy(alpha = 0.92f)
        highlighted -> effectiveAccent.copy(alpha = 0.88f)
        else -> effectiveAccent.copy(alpha = 0.72f)
    }
    val textColor = when {
        !enabled -> Color.White.copy(alpha = 0.65f)
        maxOvercharge -> Color(0xFFFFF6D6)
        else -> Color.White
    }

    if (enabled) {
        Button(
            onClick = onClick,
            shape = shape,
            border = BorderStroke(if (maxOvercharge) 1.5.dp else 1.1.dp, borderColor),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Transparent,
                contentColor = textColor
            ),
            contentPadding = PaddingValues(0.dp),
            modifier = modifier
                .heightIn(min = minHeight)
                .widthIn(min = minWidth)
        ) {
            Box(
                modifier = Modifier
                    .heightIn(min = minHeight)
                    .widthIn(min = minWidth)
                    .background(Brush.verticalGradient(gradient))
                    .carbonTacticalChrome(
                        accent = if (maxOvercharge) Color(0xFFFFF4C8) else effectiveAccent,
                        cornerLength = 5.dp,
                        inset = 2.5.dp,
                        strokeWidth = 1.2.dp,
                        topRimAlpha = if (maxOvercharge) 0.92f else 0.72f,
                        bracketAlpha = if (maxOvercharge || highlighted) 0.78f else 0.42f
                    )
                    .padding(horizontal = 13.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = CombatNameFont,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp
                    ),
                    maxLines = 1
                )
            }
        }
    } else {
        Surface(
            onClick = { onDisabledClick?.invoke() },
            enabled = onDisabledClick != null,
            shape = shape,
            color = Color(0xFF111824),
            border = BorderStroke(1.dp, borderColor),
            modifier = modifier
                .heightIn(min = minHeight)
                .widthIn(min = minWidth)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = CombatNameFont,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = textColor,
                    maxLines = 1
                )
            }
        }
    }
}

/** Draws Carbon industrial-relic micro corner brackets + specular top rim over any surface. */
fun Modifier.carbonTacticalChrome(
    accent: Color,
    cornerLength: Dp = 7.dp,
    inset: Dp = 3.dp,
    strokeWidth: Dp = 1.4.dp,
    topRimAlpha: Float = 0.80f,
    bracketAlpha: Float = 0.78f
): Modifier = drawWithContent {
    drawContent()
    if (size.width <= 4f || size.height <= 4f) return@drawWithContent
    if (topRimAlpha > 0.01f) {
        val rimPad = 6.dp.toPx().coerceAtMost(size.width * 0.2f)
        val rimBrush = Brush.horizontalGradient(
            0f to Color.Transparent,
            0.25f to accent.copy(alpha = topRimAlpha * 0.45f),
            0.5f to accent.copy(alpha = topRimAlpha),
            0.75f to accent.copy(alpha = topRimAlpha * 0.45f),
            1f to Color.Transparent
        )
        drawLine(
            brush = rimBrush,
            start = Offset(rimPad, 1.dp.toPx()),
            end = Offset(size.width - rimPad, 1.dp.toPx()),
            strokeWidth = 1.4.dp.toPx()
        )
    }
    if (bracketAlpha > 0.01f) {
        val ins = inset.toPx()
        val len = cornerLength.toPx().coerceAtMost(size.minDimension * 0.35f)
        val sw = strokeWidth.toPx()
        val bc = accent.copy(alpha = bracketAlpha)
        // TL
        drawLine(bc, Offset(ins, ins + len), Offset(ins, ins), sw, cap = StrokeCap.Square)
        drawLine(bc, Offset(ins, ins), Offset(ins + len, ins), sw, cap = StrokeCap.Square)
        // TR
        drawLine(bc, Offset(size.width - ins - len, ins), Offset(size.width - ins, ins), sw, cap = StrokeCap.Square)
        drawLine(bc, Offset(size.width - ins, ins), Offset(size.width - ins, ins + len), sw, cap = StrokeCap.Square)
        // BL
        drawLine(bc, Offset(ins, size.height - ins - len), Offset(ins, size.height - ins), sw, cap = StrokeCap.Square)
        drawLine(bc, Offset(ins, size.height - ins), Offset(ins + len, size.height - ins), sw, cap = StrokeCap.Square)
        // BR
        drawLine(bc, Offset(size.width - ins - len, size.height - ins), Offset(size.width - ins, size.height - ins), sw, cap = StrokeCap.Square)
        drawLine(bc, Offset(size.width - ins, size.height - ins), Offset(size.width - ins, size.height - ins - len), sw, cap = StrokeCap.Square)
    }
}

private data class TimelineToken(
    val id: String,
    val isAlly: Boolean,
    val progress: Float,
    val label: String,
    val portraitPath: String?,
    val isActive: Boolean,
    val isSelectedEnemy: Boolean,
    val isPreparing: Boolean,
    val accent: Color
)

/** Compact horizontal ATB Turn-Order Ribbon showing crew and enemies racing toward the ACT gate. */
@Composable
fun AtbTurnOrderRibbon(
    party: List<Player>,
    enemies: List<Enemy>,
    enemyCombatantIds: List<String>,
    combatState: CombatState,
    atbMeters: Map<String, Float>,
    activeActorId: String?,
    selectedEnemyIds: Set<String>,
    onAllyTap: ((String) -> Unit)? = null,
    onEnemyTap: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val preparingIds = remember(combatState.authored.preparations) {
        combatState.authored.preparations.values.map { it.sourceId }.toSet()
    }
    val tokens = buildList {
        party.forEach { member ->
            val st = combatState.combatants[member.id]
            if (st?.isAlive == true) {
                val isAct = member.id == activeActorId
                val prog = if (isAct) 1f else (atbMeters[member.id] ?: 0f).coerceIn(0f, 1f)
                val sig = combatSignatureColor(member.id)
                add(
                    TimelineToken(
                        id = member.id,
                        isAlly = true,
                        progress = prog,
                        label = member.name.take(1).uppercase(Locale.ROOT),
                        portraitPath = member.combatIconPath.takeIf { it.isNotBlank() } ?: member.miniIconPath,
                        isActive = isAct,
                        isSelectedEnemy = false,
                        isPreparing = false,
                        accent = if (isAct) sig else if (prog >= 0.999f) TacticalGold else sig.copy(alpha = 0.85f)
                    )
                )
            }
        }
        enemyCombatantIds.zip(enemies).forEach { (id, enemy) ->
            val st = combatState.combatants[id]
            if (st?.isAlive == true && enemy.authored?.linkedTo == null) {
                val prog = (atbMeters[id] ?: 0f).coerceIn(0f, 1f)
                val preparing = id in preparingIds
                val focused = id in selectedEnemyIds
                val initial = enemy.name.trim()
                    .removePrefix("The ")
                    .split(' ')
                    .lastOrNull { it.isNotBlank() }
                    ?.firstOrNull()
                    ?.uppercaseChar()
                    ?.toString()
                    ?: "E"
                add(
                    TimelineToken(
                        id = id,
                        isAlly = false,
                        progress = prog,
                        label = initial,
                        portraitPath = null,
                        isActive = false,
                        isSelectedEnemy = focused,
                        isPreparing = preparing,
                        accent = when {
                            preparing -> TacticalCoral
                            focused -> TacticalGold
                            else -> Color(0xFFEF5350)
                        }
                    )
                )
            }
        }
    }.sortedWith(compareBy<TimelineToken> { it.progress }.thenBy { if (it.isActive) 1 else 0 })

    if (tokens.isEmpty()) return

    val shape = RoundedCornerShape(7.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(26.dp)
            .background(
                Brush.horizontalGradient(listOf(Color(0xDC08101C), Color(0xE8101828))),
                shape
            )
            .border(1.dp, Color(0xFF425972).copy(alpha = 0.52f), shape)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            contentAlignment = Alignment.CenterStart
        ) {
            val trackW = maxWidth
            val tokenSize = 20.dp
            val usableW = (trackW - tokenSize).coerceAtLeast(1.dp)

            // Horizontal track line + subtle tick marks at 25/50/75%
            Canvas(Modifier.fillMaxSize()) {
                val y = size.height / 2f
                val startX = tokenSize.toPx() / 2f
                val endX = size.width - tokenSize.toPx() / 2f
                if (endX > startX) {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            0f to Color(0xFF283A4E),
                            0.75f to Color(0xFF4B6480),
                            1f to TacticalGold.copy(alpha = 0.72f)
                        ),
                        start = Offset(startX, y),
                        end = Offset(endX, y),
                        strokeWidth = 2.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    for (frac in listOf(0.25f, 0.5f, 0.75f)) {
                        val tx = startX + (endX - startX) * frac
                        drawLine(
                            color = Color.White.copy(alpha = 0.16f),
                            start = Offset(tx, y - 3.dp.toPx()),
                            end = Offset(tx, y + 3.dp.toPx()),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                }
            }

            tokens.forEachIndexed { idx, token ->
                val animatedProg by animateFloatAsState(
                    targetValue = token.progress,
                    animationSpec = tween(durationMillis = 120, easing = LinearEasing),
                    label = "atb_token_${token.id}"
                )
                val xOffset = usableW * animatedProg.coerceIn(0f, 1f)
                val z = when {
                    token.isActive -> 20f
                    token.isAlly && token.progress >= 0.999f -> 16f
                    token.isPreparing -> 12f
                    token.isSelectedEnemy -> 10f
                    else -> idx.toFloat()
                }
                Box(
                    modifier = Modifier
                        .offset(x = xOffset)
                        .size(tokenSize)
                        .zIndex(z)
                        .semantics {
                            contentDescription = "${if (token.isAlly) "Ally" else "Enemy"} ATB ${(token.progress * 100).toInt()}%"
                        }
                        .then(
                            when {
                                token.isAlly && token.progress >= 0.999f && onAllyTap != null ->
                                    Modifier.clickable { onAllyTap(token.id) }
                                !token.isAlly && onEnemyTap != null ->
                                    Modifier.clickable { onEnemyTap(token.id) }
                                else -> Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (token.isAlly) {
                        val painter = rememberAssetPainter(
                            token.portraitPath,
                            painterResource(R.drawable.main_menu_background)
                        )
                        Box(
                            modifier = Modifier
                                .size(if (token.isActive) 20.dp else 18.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF0C1624))
                                .border(if (token.isActive || token.progress >= 0.999f) 1.6.dp else 1.1.dp, token.accent, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painter,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = 1.55f
                                        scaleY = 1.55f
                                        transformOrigin = TransformOrigin(0.5f, 0.16f)
                                    }
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .graphicsLayer { rotationZ = 45f }
                                .background(
                                    if (token.isPreparing) Color(0xFFE5483B) else Color(0xFFB72F38),
                                    RoundedCornerShape(2.dp)
                                )
                                .border(
                                    width = if (token.isSelectedEnemy || token.isPreparing) 1.4.dp else 1.dp,
                                    color = if (token.isSelectedEnemy) TacticalGold else Color(0xFFFFD8C4),
                                    shape = RoundedCornerShape(2.dp)
                                )
                        )
                        Text(
                            text = token.label,
                            color = Color.White,
                            fontFamily = CombatNameFont,
                            fontSize = 8.5.sp,
                            lineHeight = 9.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Glowing ACT gate on the right edge
        Box(
            modifier = Modifier
                .height(17.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Brush.horizontalGradient(listOf(TacticalGold, TacticalAmber)))
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "ACT",
                color = Color(0xFF120C04),
                fontFamily = CombatNameFont,
                fontSize = 9.sp,
                lineHeight = 10.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.6.sp,
                maxLines = 1
            )
        }
    }
}

data class MaxOverchargeCutInUi(
    val id: Long,
    val actorId: String,
    val actorName: String,
    val skillId: String,
    val skillName: String,
    val subtitle: String,
    val portraitPath: String
)

private object AngledCutInShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val skew = with(density) { 10.dp.toPx() }.coerceAtMost(size.height * 0.22f)
        val path = Path().apply {
            moveTo(0f, skew)
            lineTo(size.width, 0f)
            lineTo(size.width, size.height - skew)
            lineTo(0f, size.height)
            close()
        }
        return Outline.Generic(path)
    }
}

/** Fast (~420ms) angled portrait slash overlay fired on MAX Overcharge (3/3) abilities. */
@Composable
fun MaxOverchargeCutInBanner(
    cutIn: MaxOverchargeCutInUi,
    reducedMotion: Boolean,
    suppressFlashes: Boolean,
    onFinished: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val enterAnim = remember(cutIn.id) { Animatable(0f) }
    val exitAnim = remember(cutIn.id) { Animatable(0f) }
    val accent = combatSignatureColor(cutIn.actorId)
    val secondary = combatSignatureSecondary(cutIn.actorId)
    val portrait = if (cutIn.skillId == TUNE_WORLD_ID) null else {
        rememberCachedAssetPainterOrNull(cutIn.portraitPath, async = false)
            ?: rememberCachedAssetPainterOrNull("images/characters/${cutIn.actorId}_portrait.png", async = false)
    }

    LaunchedEffect(cutIn.id, reducedMotion) {
        if (reducedMotion) {
            enterAnim.animateTo(1f, tween(110, easing = LinearEasing))
            delay(260L)
            exitAnim.animateTo(1f, tween(110, easing = LinearEasing))
        } else {
            enterAnim.animateTo(1f, tween(115, easing = FastOutSlowInEasing))
            delay(235L)
            exitAnim.animateTo(1f, tween(115, easing = FastOutSlowInEasing))
        }
        onFinished(cutIn.id)
    }

    val density = LocalDensity.current
    val slideInPx = if (reducedMotion) 0f else with(density) { (1f - enterAnim.value) * -64.dp.toPx() }
    val slideOutPx = if (reducedMotion) 0f else with(density) { exitAnim.value * 84.dp.toPx() }
    val masterAlpha = (enterAnim.value * (1f - exitAnim.value)).coerceIn(0f, 1f)
    if (masterAlpha <= 0.005f) return

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
            .graphicsLayer {
                alpha = masterAlpha
                translationX = slideInPx + slideOutPx
            }
            .clip(AngledCutInShape)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color(0xF51A0B26),
                        Color(0xF2120E24),
                        Color(0xEC090D1A)
                    )
                )
            )
    ) {
        // Diagonal speed streaks + bright angled top/bottom slash rims
        Canvas(Modifier.fillMaxSize()) {
            val skew = 10.dp.toPx().coerceAtMost(size.height * 0.22f)
            if (!suppressFlashes) {
                var sx = -size.height
                while (sx < size.width + size.height) {
                    drawLine(
                        color = accent.copy(alpha = 0.14f),
                        start = Offset(sx, size.height),
                        end = Offset(sx + size.height * 0.85f, 0f),
                        strokeWidth = 1.6.dp.toPx()
                    )
                    sx += 26.dp.toPx()
                }
            }
            // Portrait radial glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.45f), Color.Transparent),
                    center = Offset(72.dp.toPx(), size.height * 0.5f),
                    radius = 74.dp.toPx()
                ),
                radius = 74.dp.toPx(),
                center = Offset(72.dp.toPx(), size.height * 0.5f)
            )
            // Top & bottom slash accent edges
            drawLine(accent, Offset(0f, skew), Offset(size.width, 0f), strokeWidth = 3.dp.toPx())
            drawLine(TacticalGold, Offset(0f, size.height), Offset(size.width, size.height - skew), strokeWidth = 2.2.dp.toPx())
        }

        if (cutIn.skillId == TUNE_WORLD_ID) {
            TuneWorldChoir(cutIn.skillName, Modifier.fillMaxSize(), CombatNameFont) { path ->
                rememberCachedAssetPainterOrNull(path, async = false)
            }
            return@Box
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (portrait != null) {
                Box(
                    modifier = Modifier
                        .width(106.dp)
                        .fillMaxHeight()
                ) {
                    Image(
                        painter = portrait,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = 1.48f
                                scaleY = 1.48f
                                transformOrigin = TransformOrigin(0.5f, 0.14f)
                            }
                    )
                    Box(
                        Modifier
                            .align(Alignment.CenterEnd)
                            .width(30.dp)
                            .fillMaxHeight()
                            .background(Brush.horizontalGradient(listOf(Color.Transparent, Color(0xEE120E24))))
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color.Transparent
                ) {
                    Box(
                        Modifier
                            .background(Brush.horizontalGradient(listOf(TacticalGold, secondary)), RoundedCornerShape(4.dp))
                            .padding(horizontal = 7.dp, vertical = 1.5.dp)
                    ) {
                        Text(
                            text = "OVERCHARGE MAX",
                            color = Color(0xFF140C04),
                            fontFamily = CombatNameFont,
                            fontSize = 9.5.sp,
                            lineHeight = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp,
                            maxLines = 1
                        )
                    }
                }
                Text(
                    text = cutIn.skillName.uppercase(Locale.ROOT),
                    color = Color.White,
                    fontFamily = CombatNameFont,
                    fontSize = 20.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (cutIn.subtitle.isNotBlank()) {
                    Text(
                        text = cutIn.subtitle.uppercase(Locale.ROOT),
                        color = accent.copy(alpha = 0.92f),
                        fontFamily = CombatNameFont,
                        fontSize = 10.sp,
                        lineHeight = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(4.dp))
        }
    }
}
