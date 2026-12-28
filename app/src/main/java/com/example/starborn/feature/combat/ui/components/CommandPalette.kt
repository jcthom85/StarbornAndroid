package com.example.starborn.feature.combat.ui.components


import com.example.starborn.ui.components.maestroTag
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.starborn.R
import com.example.starborn.data.local.Theme
import com.example.starborn.domain.inventory.InventoryEntry
import com.example.starborn.domain.model.Player
import com.example.starborn.feature.combat.ui.CombatNameFont
import com.example.starborn.feature.combat.ui.titleCaseName
import com.example.starborn.feature.exploration.ui.menu.FieldMenuDesign
import com.example.starborn.ui.background.rememberAssetPainter
import com.example.starborn.ui.dialogs.CombatInlineDrawerFrame
import com.example.starborn.ui.theme.themeColor
import java.util.Locale

@Composable
fun TargetInstructionBadge(
    text: String,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.secondary
) {
    val shape = RoundedCornerShape(13.dp)
    Box(
        modifier.fillMaxWidth().clip(shape)
            .background(lerp(Color(0xFF091321), accent, 0.14f))
            .border(1.dp, accent.copy(alpha = 0.58f), shape)
    ) {
        Box(Modifier.matchParentSize().drawLeftAccent(accent, 4.dp))
        Text(
            text.uppercase(Locale.getDefault()),
            color = Color.White,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = CombatNameFont, fontSize = 13.sp, letterSpacing = 0.6.sp
            ),
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp)
        )
    }
}

@Composable
fun CommandPalette(
    visible: Boolean,
    actor: Player?,
    currentHp: Int,
    maxHp: Int,
    canAttack: Boolean,
    attackTargetsAll: Boolean,
    hasSkills: Boolean,
    hasItems: Boolean,
    onAttack: () -> Unit,
    onSkills: () -> Unit,
    onItems: () -> Unit,
    snackLabel: String,
    canSnack: Boolean,
    snackCooldown: Int,
    onSnack: () -> Unit,
    canRetreat: Boolean = true,
    retreatLabel: String = "Retreat",
    onRetreat: () -> Unit,
    onInspectEnemy: (() -> Unit)? = null,
    highContrastMode: Boolean,
    largeTouchTargets: Boolean,
    targetInstruction: String? = null,
    onCancelTarget: (() -> Unit)? = null,
    momentum: Int = 0,
    canGuard: Boolean = false,
    onGuard: () -> Unit = {},
    refined: Boolean = false,
    onShowParty: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (actor == null) return
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn() + slideInVertically(initialOffsetY = { full -> full }),
        exit = fadeOut() + slideOutVertically(targetOffsetY = { full -> full / 2 })
    ) {
        val signature = if (refined) combatSignatureColor(actor.id) else FieldMenuDesign.signatureColor(actor.id)
        val secondary = combatSignatureSecondary(actor.id)
        val isTargetMode = !targetInstruction.isNullOrBlank()
        Surface(
            modifier = if (refined) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            color = Color.Transparent,
            shape = RoundedCornerShape(if (refined) 0.dp else 20.dp),
            shadowElevation = if (refined) 0.dp else 10.dp,
            border = if (refined) null else BorderStroke(1.dp, signature.copy(alpha = if (highContrastMode) 0.78f else 0.45f))
        ) {
            Column(if (refined) Modifier else Modifier.background(Brush.verticalGradient(CombatIndigo))) {
                if (!refined) Box(
                    Modifier.fillMaxWidth().height(2.5.dp).background(
                        Brush.horizontalGradient(
                            0f to Color.Transparent,
                            0.38f to signature,
                            0.55f to lerp(signature, Color.White, 0.5f),
                            0.72f to signature,
                            1f to Color.Transparent
                        )
                    )
                )
                Column(
                    if (refined) Modifier else Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(if (refined) 4.dp else 6.dp)
                ) {
                    if (refined) {
                        val isMaxMomentum = momentum >= 3
                        val pipAccent = if (isMaxMomentum) Color(0xFFFFD67B) else signature
                        Row(Modifier.fillMaxWidth().height(if (largeTouchTargets) 46.dp else 30.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(if (onShowParty == null) Modifier else Modifier.maestroTag("combat-command-party")
                                .clickable(onClick = onShowParty), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(7.dp).background(signature, CircleShape))
                                Text(actor.name.uppercase(Locale.getDefault()), Modifier.padding(horizontal = 6.dp), fontFamily = CombatNameFont,
                                    color = Color.White, fontSize = 13.sp, maxLines = 1)
                                if (onShowParty != null) Icon(Icons.Rounded.Group, "Show party", tint = signature, modifier = Modifier.size(16.dp))
                            }
                            repeat(3) {
                                val lit = it < momentum
                                Box(
                                    Modifier.size(if (lit) 9.dp else 7.dp, if (lit) 4.dp else 3.dp)
                                        .background(if (lit) pipAccent else Color(0xFF39485D), CircleShape)
                                )
                            }
                            Box(
                                Modifier.weight(1f).height(1.2.dp).background(
                                    Brush.horizontalGradient(listOf(signature.copy(alpha = 0.65f), Color(0xFF25384C).copy(alpha = 0.35f)))
                                )
                            )
                            val click = if (isTargetMode) onCancelTarget else onInspectEnemy
                            if (click != null) Row(Modifier.fillMaxHeight().maestroTag("combat-command-inspect")
                                .clickable(onClick = click), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(if (isTargetMode) Icons.Filled.Close else Icons.Rounded.Info,
                                    if (isTargetMode) "Cancel targeting" else "Inspect enemy", tint = signature, modifier = Modifier.size(15.dp))
                                Text(if (isTargetMode) "Cancel" else "Inspect", fontSize = 11.sp,
                                    color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else CommandDockHeader(
                        actor, currentHp, maxHp, signature, isTargetMode,
                        onInspectEnemy, onCancelTarget, largeTouchTargets, onShowParty
                    )
                    if (isTargetMode) {
                        TargetInstructionBadge(targetInstruction.orEmpty(), accent = signature)
                    } else {
                        val overchargeBadge = when (momentum) {
                            1 -> "+25%"
                            2 -> "+50%"
                            in 3..Int.MAX_VALUE -> "MAX!"
                            else -> null
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            CombatCommandButton(
                                if (attackTargetsAll) "Attack All" else "Attack",
                                Icons.Rounded.Whatshot, canAttack, onAttack, largeTouchTargets,
                                refined = refined, modifier = Modifier.weight(1f), hero = true, attack = true,
                                signatureColor = signature
                            )
                            CombatCommandButton(
                                "Abilities", Icons.Rounded.AutoAwesome, hasSkills, onSkills, largeTouchTargets,
                                refined = refined, modifier = Modifier.weight(1f), hero = true, badge = overchargeBadge,
                                overchargeColor = if (momentum >= 3) Color(0xFFFFD67B) else signature,
                                signatureColor = signature,
                                secondarySignature = secondary,
                                isMaxOvercharge = momentum >= 3
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CombatCommandButton(
                                "Guard", Icons.Rounded.Shield, canGuard, onGuard, largeTouchTargets,
                                refined = refined, modifier = Modifier.weight(1f), signatureColor = signature
                            )
                            CombatCommandButton(
                                "Items", Icons.Rounded.Inventory2, hasItems, onItems, largeTouchTargets,
                                refined = refined, modifier = Modifier.weight(1f), signatureColor = signature
                            )
                            CombatCommandButton(
                                snackLabel, Icons.Rounded.Restaurant, canSnack, onSnack, largeTouchTargets,
                                refined = refined, modifier = Modifier.weight(1f), cooldownRemaining = snackCooldown,
                                compactLabel = if ((refined || onShowParty != null) && snackLabel.length > 8) "Snack" else snackLabel,
                                signatureColor = signature
                            )
                            CombatCommandButton(
                                retreatLabel, Icons.AutoMirrored.Rounded.ExitToApp, canRetreat, onRetreat,
                                largeTouchTargets, refined = refined, modifier = Modifier.weight(1f), signatureColor = signature
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommandDockHeader(
    actor: Player,
    currentHp: Int,
    maxHp: Int,
    signature: Color,
    isTargetMode: Boolean,
    onInspectEnemy: (() -> Unit)?,
    onCancelTarget: (() -> Unit)?,
    largeTouchTargets: Boolean,
    onShowParty: (() -> Unit)?
) {
    val hp = currentHp.coerceAtLeast(0)
    val max = maxHp.coerceAtLeast(1)
    val ratio = (hp.toFloat() / max).coerceIn(0f, 1f)
    val hpColor = partyHpColor(hp, max)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (onShowParty != null && !isTargetMode) {
            Box(Modifier.size(48.dp).maestroTag("combat-command-party")
                .clickable(role = Role.Button, onClick = onShowParty)
                .semantics { contentDescription = "Show party" }) {
                CombatBust(actor.miniIconPath, signature, Modifier.size(42.dp))
                Icon(Icons.Rounded.ExpandMore, null, tint = Color.White,
                    modifier = Modifier.align(Alignment.BottomEnd).size(20.dp).background(Color(0xFF131E2D), CircleShape))
            }
        } else {
            CombatBust(actor.miniIconPath, signature, Modifier.size(if (largeTouchTargets) 46.dp else 38.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    titleCaseName(actor.name), modifier = Modifier.weight(1f).alignByBaseline(),
                    color = Color.White, fontFamily = CombatNameFont, fontSize = 15.5.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    "HP $hp / $max", modifier = Modifier.alignByBaseline(), color = hpColor,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp, fontFeatureSettings = "tnum", fontWeight = FontWeight.Bold
                    )
                )
            }
            Box(
                Modifier.fillMaxWidth().height(5.dp).clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.6f))
                    .border(1.dp, Color.White.copy(alpha = 0.06f), CircleShape)
            ) {
                Box(Modifier.fillMaxWidth(ratio).fillMaxHeight().background(hpColor, CircleShape))
            }
        }
        val onClick = if (isTargetMode) onCancelTarget else onInspectEnemy
        if (onClick != null) {
            val density = LocalDensity.current
            val windowWidth = LocalWindowInfo.current.containerSize.width
            val iconOnly = density.fontScale > 1.1f && with(density) { windowWidth.toDp() < 420.dp }
            val actionModifier = if (isTargetMode) {
                Modifier.semantics { contentDescription = "Cancel targeting" }
            } else {
                Modifier.maestroTag("combat-command-inspect")
            }
            Surface(
                color = Color(0xFF131E2D),
                shape = CircleShape,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                modifier = actionModifier.clickable(role = Role.Button, onClick = onClick)
            ) {
                Row(
                    if (iconOnly) Modifier.size(if (largeTouchTargets) 48.dp else 40.dp)
                    else Modifier.heightIn(min = if (largeTouchTargets) 48.dp else 34.dp).padding(horizontal = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (iconOnly) Arrangement.Center else Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        if (isTargetMode) Icons.Filled.Close else Icons.Rounded.Info,
                        contentDescription = if (isTargetMode) null else "Inspect enemy",
                        tint = if (isTargetMode) CombatMuted else signature,
                        modifier = Modifier.size(if (iconOnly) 22.dp else 15.dp)
                    )
                    if (!iconOnly) Text(
                        if (isTargetMode) "Cancel" else "Inspect",
                        color = Color.White, style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun CombatCommandButton(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    largeTouchTargets: Boolean,
    modifier: Modifier = Modifier,
    refined: Boolean = false,
    hero: Boolean = false,
    attack: Boolean = false,
    cooldownRemaining: Int = 0,
    compactLabel: String = label,
    badge: String? = null,
    overchargeColor: Color = Color.Transparent,
    signatureColor: Color = Color(0xFF7FF1D8),
    secondarySignature: Color = signatureColor,
    isMaxOvercharge: Boolean = false
) {
    val minHeight = when {
        refined -> if (largeTouchTargets) 50.dp else if (hero) 42.dp else 40.dp
        hero -> if (largeTouchTargets) 58.dp else 50.dp
        else -> if (largeTouchTargets) 54.dp else 46.dp
    }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(isPressed) {
        if (isPressed && enabled) {
            com.example.starborn.ui.haptics.Haptics.microTick(context, scale = 0.48f)
        }
    }
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.945f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessHigh),
        label = "cmd_press_scale"
    )
    val overcharged = badge != null && enabled
    val maxActive = overcharged && isMaxOvercharge
    val animateMax = maxActive && !LocalCombatFlashesDisabled.current && !LocalConditionMotionDisabled.current
    val maxPulse = if (animateMax) {
        rememberInfiniteTransition(label = "max_overcharge_btn").animateFloat(
            initialValue = 0.72f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(680, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "max_overcharge_pulse"
        ).value
    } else 1f
    val maxSweep = if (animateMax) {
        rememberInfiniteTransition(label = "max_overcharge_sweep").animateFloat(
            initialValue = -0.35f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(tween(1450, easing = LinearEasing), RepeatMode.Restart),
            label = "max_overcharge_sweep_x"
        ).value
    } else null
    val background = when {
        maxActive -> listOf(Color(0xFF563B12), Color(0xFF1E130B))
        overcharged && refined -> listOf(lerp(Color(0xFF19162C), signatureColor, 0.28f), Color(0xFF110D21))
        overcharged -> listOf(lerp(Color(0xFF15253A), overchargeColor, 0.24f), Color(0xFF0C1522))
        refined && hero -> listOf(lerp(Color(0xFF1B2438), signatureColor, 0.20f), Color(0xFF121526))
        refined -> listOf(Color(0xFF1A2336), Color(0xFF0D1422))
        attack -> listOf(Color(0xFF232C3A), Color(0xFF121925))
        hero -> listOf(Color(0xFF1C2A3E), Color(0xFF101A28))
        else -> listOf(Color(0xFF0E1623).copy(alpha = 0.90f), Color(0xFF0E1623).copy(alpha = 0.90f))
    }
    val borderColor = when {
        maxActive -> Color(0xFFFFD67B).copy(alpha = 0.85f + 0.15f * maxPulse)
        overcharged -> overchargeColor
        refined && hero -> signatureColor.copy(alpha = 0.72f)
        refined -> signatureColor.copy(alpha = 0.28f)
        attack -> CombatCream.copy(alpha = 0.26f)
        else -> Color.White.copy(alpha = if (hero) 0.16f else 0.09f)
    }
    val chromeAccent = when {
        maxActive -> Color(0xFFFFF4C8)
        overcharged && refined -> secondarySignature
        refined && hero -> signatureColor
        else -> Color(0xFFC8DAEE)
    }
    val tagLabel = if (cooldownRemaining > 0) "$label (ready in $cooldownRemaining turns)" else label
    val shape = RoundedCornerShape(if (refined) 8.dp else if (hero) 15.dp else 12.dp)
    Box(
        modifier.graphicsLayer {
            scaleX = pressScale
            scaleY = pressScale
        }
    ) {
        Surface(
            shape = shape,
            color = Color.Transparent,
            border = BorderStroke(if (maxActive) 1.8.dp else if (overcharged || (refined && hero)) 1.4.dp else 1.dp, borderColor),
            modifier = Modifier.fillMaxWidth()
                .shadow(
                    if (maxActive) 12.dp else if (overcharged) 9.dp else 0.dp, shape, clip = false,
                    ambientColor = if (maxActive) Color(0xFFFFD67B) else overchargeColor,
                    spotColor = if (maxActive) Color(0xFFFFD67B) else overchargeColor
                )
                .maestroTag("combat-command-${tagLabel.lowercase()}")
                .alpha(if (enabled) 1f else 0.42f)
                .clickable(
                    enabled = enabled, role = Role.Button, onClick = onClick,
                    interactionSource = interactionSource, indication = null
                )
        ) {
            val chromeModifier = when {
                refined && hero -> Modifier.carbonTacticalChrome(
                    accent = chromeAccent,
                    cornerLength = if (maxActive) 8.dp else 6.5.dp,
                    inset = 3.dp,
                    strokeWidth = if (maxActive) 1.6.dp else 1.3.dp,
                    topRimAlpha = if (maxActive) 0.95f * maxPulse else 0.80f,
                    bracketAlpha = if (maxActive) 0.95f * maxPulse else 0.78f
                )
                refined -> Modifier.carbonTacticalChrome(
                    accent = chromeAccent,
                    topRimAlpha = 0.28f,
                    bracketAlpha = 0f
                )
                else -> Modifier
            }
            val contentModifier = Modifier.fillMaxWidth().heightIn(min = minHeight)
                .background(Brush.verticalGradient(background))
                .then(chromeModifier)
                .padding(horizontal = 3.dp, vertical = 3.dp)
            val iconTint = when {
                maxActive -> Color(0xFFFFD67B)
                overcharged -> overchargeColor
                refined && hero -> signatureColor
                refined -> lerp(CombatMuted, signatureColor, 0.25f)
                hero -> CombatCream
                else -> CombatMuted
            }
            Box(Modifier.fillMaxWidth()) {
                if (hero) {
                    Row(
                        contentModifier, horizontalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (refined && attack) {
                            Canvas(Modifier.size(19.dp)) {
                                val u = size.width / 24
                                fun stroke(x: Int, y: Int, x2: Int, y2: Int) = drawLine(iconTint,
                                    Offset(x * u, y * u), Offset(x2 * u, y2 * u), 1.8f * u, StrokeCap.Round)
                                stroke(3, 21, 8, 16)
                                stroke(4, 12, 12, 20)
                                stroke(7, 14, 17, 4)
                                stroke(10, 17, 20, 7)
                                stroke(17, 4, 21, 3)
                                stroke(20, 7, 21, 3)
                            }
                        } else Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(21.dp))
                        Text(
                            label, color = if (maxActive) Color(0xFFFFF8E0) else Color.White, fontFamily = CombatNameFont, fontSize = 15.sp,
                            maxLines = 2, overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Column(
                        contentModifier, verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
                        Text(
                            compactLabel, color = CombatMuted, fontSize = 11.sp, lineHeight = 11.sp,
                            modifier = if (compactLabel == label) Modifier else Modifier.semantics { contentDescription = label },
                            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                            maxLines = 2, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (maxActive && maxSweep != null) {
                    Canvas(Modifier.matchParentSize()) {
                        val bandW = size.width * 0.26f
                        val cx = size.width * maxSweep
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, Color(0xFFFFF4C2).copy(alpha = 0.24f), Color.Transparent),
                                startX = cx - bandW,
                                endX = cx + bandW
                            )
                        )
                    }
                }
            }
        }
        if (badge != null && overcharged) {
            Text(
                badge, color = Color(0xFF080D14),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFeatureSettings = "tnum", fontWeight = FontWeight.Black, lineHeight = 12.sp
                ),
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 6.dp).offset(y = (-6).dp)
                    .background(overchargeColor, CircleShape).padding(horizontal = 6.dp, vertical = 1.dp)
            )
        }
        if (cooldownRemaining > 0) {
            Text(
                cooldownRemaining.toString(), color = CombatGold,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 2.dp, end = 4.dp)
                    .background(Color(0xFF0A111B), CircleShape).padding(horizontal = 4.dp)
                    .semantics { contentDescription = "Ready in $cooldownRemaining turns" }
            )
        }
    }
}

@Composable
fun CommandPaletteMarkers(color: Color, modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 42.dp, vertical = 8.dp)
    ) {
        val strokeWidth = 4.dp.toPx()
        val markerLength = 38.dp.toPx()
        val y = strokeWidth / 2f
        val tint = color.copy(alpha = 0.9f)
        drawLine(
            color = tint,
            start = Offset(0f, y),
            end = Offset(markerLength, y),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(size.width - markerLength, y),
            end = Offset(size.width, y),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun CombatItemsDialog(
    items: List<InventoryEntry>,
    theme: Theme?,
    highContrastMode: Boolean,
    onItemSelected: (InventoryEntry) -> Unit,
    onDismiss: () -> Unit,
    inlineDrawer: Boolean = false,
    maxDrawerHeight: Dp = 400.dp,
    actorName: String? = null,
    modifier: Modifier = Modifier
) {
    val accent = themeColor(theme?.accent, Color(0xFF7BE4FF))
    val border = themeColor(theme?.border, Color(0xFF5CCBE8))
    val panel = themeColor(theme?.bg, Color(0xFF061018))
    if (inlineDrawer) {
        CombatInlineDrawerFrame(
            accent = accent,
            border = border,
            panel = panel,
            highContrastMode = highContrastMode,
            maxHeight = maxDrawerHeight,
            modifier = modifier
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    if (!actorName.isNullOrBlank()) {
                        Text(
                            text = "${titleCaseName(actorName).uppercase(Locale.getDefault())} · TACTICAL PACK",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = CombatNameFont,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp
                            ),
                            color = accent.copy(alpha = 0.90f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "Items",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = CombatNameFont,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF1E2534),
                    border = BorderStroke(1.dp, border.copy(alpha = 0.58f)),
                    modifier = Modifier
                        .heightIn(min = 42.dp)
                        .maestroTag("combat-items-close")
                        .clickable(onClick = onDismiss)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Close",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = CombatNameFont,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(accent.copy(alpha = 0.80f), border.copy(alpha = 0.28f), Color.Transparent)
                        )
                    )
            )

            if (items.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.05f),
                    border = BorderStroke(1.dp, border.copy(alpha = 0.24f))
                ) {
                    Text(
                        text = "No usable items available.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.76f),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = maxDrawerHeight),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(items, key = { it.item.id }) { entry ->
                        val iconPainter = rememberAssetPainter(
                            entry.item.resolvedIconAssetPath(),
                            painterResource(R.drawable.main_menu_background),
                            async = true
                        )
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF0D1622).copy(alpha = if (highContrastMode) 0.96f else 0.90f),
                            border = BorderStroke(1.dp, border.copy(alpha = 0.36f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = Color(0xFF151E2C),
                                    border = BorderStroke(1.dp, border.copy(alpha = 0.32f)),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Image(
                                        painter = iconPainter,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(3.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = entry.item.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${combatItemEffectSummary(entry)} · x${entry.quantity}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent.copy(alpha = 0.88f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Button(
                                    onClick = { onItemSelected(entry) },
                                    enabled = entry.quantity > 0,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.72f)),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF1E2534),
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .heightIn(min = 42.dp)
                                        .widthIn(min = 82.dp)
                                        .maestroTag("combat-item-${entry.item.id}")
                                ) {
                                    Text(
                                        text = "Use",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = CombatNameFont,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

        }
        return
    }
    com.example.starborn.ui.components.StarbornDialog(
        onDismissRequest = onDismiss,
        title = "Combat Supplies",
        kicker = "Field Pack",
        tone = com.example.starborn.ui.components.StarbornDialogTone.SKY,
        scrollableBody = false,
        content = {
            if (items.isEmpty()) {
                Text(
                    text = "No usable items available.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = com.example.starborn.ui.components.StarbornDialogTokens.Muted
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(items) { entry ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = if (highContrastMode) 0.10f else 0.055f),
                            border = BorderStroke(1.dp, border.copy(alpha = 0.34f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = entry.item.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 15.sp
                                        ),
                                        color = com.example.starborn.ui.components.StarbornDialogTokens.Cream,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${combatItemEffectSummary(entry)} · x${entry.quantity}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent.copy(alpha = 0.88f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                com.example.starborn.ui.components.StarbornDialogPrimaryButton(
                                    label = "Use",
                                    onClick = { onItemSelected(entry) },
                                    tone = com.example.starborn.ui.components.StarbornDialogTone.SKY,
                                    enabled = entry.quantity > 0,
                                    modifier = Modifier
                                        .widthIn(min = 76.dp, max = 92.dp)
                                        .maestroTag("combat-item-${entry.item.id}")
                                )
                            }
                        }
                    }
                }
            }
        },
        actions = {
            com.example.starborn.ui.components.StarbornDialogGhostButton(
                label = "Close",
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .maestroTag("combat-items-close")
            )
        }
    )
}

private fun combatItemEffectSummary(entry: InventoryEntry): String {
    val effect = entry.item.effect ?: return "No battle effect"
    val parts = mutableListOf<String>()
    effect.restoreHp?.takeIf { it > 0 }?.let { parts += "Restore $it HP" }
    if (effect.cleanses.isNotEmpty()) {
        val names = effect.cleanses.joinToString(transform = com.example.starborn.domain.combat.CombatClarity::statusName)
        parts += "Clear $names"
    }
    effect.damage?.takeIf { it > 0 }?.let { parts += "Deal $it damage" }
    effect.amount?.takeIf { it > 0 && (effect.restoreHp ?: 0) <= 0 && (effect.damage ?: 0) <= 0 }?.let {
        parts += "Power $it"
    }
    effect.status?.takeIf { it.isNotBlank() }?.let { status ->
        parts += "Inflicts ${status.replace('_', ' ')}"
    }
    effect.singleBuff?.let { buff -> parts += "${buff.stat.uppercase(Locale.getDefault())} +${buff.value}" }
    effect.buffs?.forEach { buff -> parts += "${buff.stat.uppercase(Locale.getDefault())} +${buff.value}" }
    val target = when (effect.target?.trim()?.lowercase(Locale.getDefault())) {
        "enemy" -> "Enemy"
        "single_enemy" -> "Enemy"
        "enemy_group", "all_enemies" -> "All enemies"
        "ally" -> "Ally"
        "single_ally" -> "Ally"
        "party", "all_allies" -> "Party"
        "self" -> "Self"
        "any" -> "Any target"
        else -> when {
            (effect.damage ?: 0) > 0 || !effect.status.isNullOrBlank() -> "Enemy"
            (effect.restoreHp ?: 0) > 0 || effect.singleBuff != null || !effect.buffs.isNullOrEmpty() -> "Ally"
            else -> null
        }
    }
    return buildString {
        append(parts.joinToString(", ").ifBlank { entry.item.description.orEmpty().ifBlank { "Battle effect" } })
        target?.let { append(" - ").append(it) }
    }
}

@Composable
fun AtbBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = Color(0xFF2D9CFF),
    ready: Boolean = false
) {
    val animateReady = ready && !LocalCombatFlashesDisabled.current && !LocalConditionMotionDisabled.current
    val readySweep = if (animateReady) {
        rememberInfiniteTransition(label = "atb_ready_sweep").animateFloat(
            initialValue = -0.35f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1250, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "atb_sweep_x"
        ).value
    } else null
    val readyPulse = if (animateReady) {
        rememberInfiniteTransition(label = "atb_ready_pulse").animateFloat(
            initialValue = 0.55f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "atb_pulse_alpha"
        ).value
    } else if (ready) 0.85f else 0f

    Canvas(modifier.height(if (ready) 9.dp else 8.dp)) {
        val beamHeight = minOf((if (ready) 4.5.dp else 3.dp).toPx(), size.height)
        if (size.width <= 0f || beamHeight <= 0f) return@Canvas

        val top = (size.height - beamHeight) / 2f
        val corner = CornerRadius(beamHeight / 2f, beamHeight / 2f)
        drawRoundRect(
            color = Color(0xFF070B12),
            topLeft = Offset(0f, top),
            size = Size(size.width, beamHeight),
            cornerRadius = corner
        )

        val fillWidth = size.width * progress.coerceIn(0f, 1f)
        if (fillWidth <= 0f) return@Canvas

        if (ready) {
            val glowExpand = 2.dp.toPx()
            drawRoundRect(
                color = color.copy(alpha = 0.34f * readyPulse),
                topLeft = Offset(0f, (top - glowExpand).coerceAtLeast(0f)),
                size = Size(fillWidth, (beamHeight + glowExpand * 2f).coerceAtMost(size.height)),
                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
            )
        }

        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = if (ready) {
                    listOf(lerp(color, Color(0xFFFFF4CC), 0.25f), color, lerp(color, Color.White, 0.38f))
                } else {
                    listOf(lerp(Color(0xFF0B1320), color, 0.45f), color)
                },
                endX = fillWidth
            ),
            topLeft = Offset(0f, top),
            size = Size(fillWidth, beamHeight),
            cornerRadius = corner
        )

        if (ready && readySweep != null) {
            val bandW = size.width * 0.32f
            val centerX = size.width * readySweep
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.85f), Color.Transparent),
                    startX = centerX - bandW,
                    endX = centerX + bandW
                ),
                topLeft = Offset(0f, top),
                size = Size(fillWidth, beamHeight),
                cornerRadius = corner
            )
        }

        val tipRadius = minOf(0.85.dp.toPx(), beamHeight / 2f, fillWidth / 2f)
        val tip = Offset(fillWidth - tipRadius, size.height / 2f)
        val tipAlpha = (fillWidth / 4.dp.toPx()).coerceIn(0f, 1f)
        val haloRadius = (if (ready) 4.8.dp else 3.4.dp).toPx()
        val tipColor = lerp(color, Color.White, if (ready) 0.72f else 0.55f)
        val highlightStart = (tip.x - 18.dp.toPx()).coerceAtLeast(0f)
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, tipColor.copy(alpha = 0.75f * tipAlpha)),
                startX = highlightStart,
                endX = tip.x
            ),
            start = Offset(highlightStart, tip.y),
            end = tip,
            strokeWidth = minOf(1.dp.toPx(), beamHeight)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = (if (ready) 0.72f * readyPulse else 0.48f) * tipAlpha), Color.Transparent),
                center = tip,
                radius = haloRadius
            ),
            radius = haloRadius,
            center = tip
        )
        if (progress >= .999f) {
            val r = (if (ready) 4.2.dp else 3.5.dp).toPx()
            val x = size.width - r
            drawPath(androidx.compose.ui.graphics.Path().apply {
                moveTo(x - r, tip.y)
                lineTo(x, tip.y - r)
                lineTo(x + r, tip.y)
                lineTo(x, tip.y + r)
                close()
            }, tipColor)
        } else drawCircle(color = tipColor.copy(alpha = tipAlpha), radius = tipRadius, center = tip)
    }
}
