package com.example.starborn.feature.combat.ui.components

import com.example.starborn.shared.combat.ElementGlyph
import com.example.starborn.shared.combat.combatAffinityColor
import com.example.starborn.shared.combat.combatElementColor
import com.example.starborn.ui.combat.CombatActorCyan
import com.example.starborn.ui.combat.CombatTargetCorners
import com.example.starborn.ui.combat.CombatAllyTargetMint
import com.example.starborn.ui.combat.EnemyChargeReadout
import com.example.starborn.domain.combat.AffinityTier
import com.example.starborn.feature.combat.presentation.EnemyChargeUi
import com.example.starborn.feature.combat.presentation.KnownAffinityUi
import com.example.starborn.feature.combat.presentation.encounterCombatantName
import com.example.starborn.ui.combat.AuthoredSourceMarker
import com.example.starborn.feature.combat.presentation.encounterPhase
import com.example.starborn.ui.combat.CombatTargetGold
import com.example.starborn.ui.combat.EnemyTierBadge
import com.example.starborn.ui.combat.ThreatCoral
import com.example.starborn.ui.combat.ThreatDiamond
import com.example.starborn.ui.components.maestroTag
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import com.example.starborn.ui.combat.beastStance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.starborn.R
import com.example.starborn.domain.combat.*
import com.example.starborn.domain.leveling.CrewBuildPrototype
import com.example.starborn.domain.model.Player
import com.example.starborn.domain.model.Enemy
import kotlinx.coroutines.delay
import com.example.starborn.feature.combat.ui.CombatNameFont
import com.example.starborn.feature.combat.ui.titleCaseName
import com.example.starborn.feature.combat.ui.animations.CombatSide
import com.example.starborn.feature.combat.ui.animations.LungeAxis
import com.example.starborn.feature.combat.ui.animations.Lungeable
import com.example.starborn.feature.combat.presentation.openingEligibleAllies
import com.example.starborn.feature.combat.viewmodel.AttackLungeStyle
import com.example.starborn.feature.exploration.ui.menu.FieldMenuDesign
import com.example.starborn.feature.enemy.EnemyPresentationTier
import com.example.starborn.feature.enemy.enemyPresentationTier
import com.example.starborn.ui.background.rememberAssetPainter
import com.example.starborn.ui.background.rememberCachedAssetPainterOrNull
import java.util.Locale
import kotlin.math.*
import kotlin.random.Random

val LocalCombatFlashesDisabled = compositionLocalOf { false }
val LocalCombatHitStop = compositionLocalOf { false }
val LocalShowDamageNumbers = compositionLocalOf { true }

data class CompositeEnemyEntry(
    val enemy: com.example.starborn.domain.model.Enemy,
    val combatantId: String,
    val layout: com.example.starborn.domain.model.CompositePart
)

private val HUD_BAR_WIDTH = 156.dp
private val TargetRippleColor = CombatTargetGold
private val EnemyShadowDrop = 0.dp

@Composable
fun PartyRoster(
    party: List<Player>,
    combatState: CombatState,
    activeId: String?,
    damageFx: List<DamageFxUi>,
    attackFx: List<AttackHitFxUi>,
    healFx: List<HealFxUi>,
    statusFx: List<StatusFxUi>,
    shieldBreakFx: List<ShieldBreakFxUi>,
    knockoutFx: List<KnockoutFxUi>,
    supportFx: List<SupportFxUi>,
    telegraphFx: List<TelegraphFxUi>,
    onMemberTap: ((String) -> Unit)? = null,
    onInspectEffects: (String) -> Unit,
    allowNonReadySelection: Boolean = false,
    selectedAllyId: String? = null,
    victoryEmotes: Boolean = false,
    atbMeters: Map<String, Float> = emptyMap(),
    lungeActorId: String?,
    lungeToken: Long,
    lungeStyle: AttackLungeStyle,
    onLungeFinished: (Long) -> Unit,
    lungeActorInProgress: String? = null,
    singleRow: Boolean = false,
    stackPortraits: Boolean = false,
    compact: Boolean = false,
    highlightedThreatTargets: List<String> = emptyList(),
    onCombatantPositioned: ((String, Offset) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (party.isEmpty()) return
    val rows = remember(party, singleRow) { party.chunked(if (singleRow) 4 else 2) }
    val openingTargets = remember(combatState.combatants) {
        buildMap<String, List<String>> {
            for (enemy in combatState.combatants.values) {
                for (ally in openingEligibleAllies(combatState, enemy)) {
                    val id = ally.combatant.id
                    put(id, get(id).orEmpty() + enemy.combatant.name)
                }
            }
        }
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        rows.forEach { rowMembers ->
            key(rowMembers.joinToString(separator = "|") { member -> member.id }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (stackPortraits) 6.dp else 12.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.Top
                ) {
                    rowMembers.forEach { member ->
                        key(member.id) {
                            val memberState = combatState.combatants[member.id]
                            val maxHp = memberState?.combatant?.stats?.maxHp ?: member.hp.coerceAtLeast(1)
                            val currentHp = memberState?.hp ?: maxHp
                            val isActive = member.id == activeId
                            val signature = combatSignatureColor(member.id)
                            val supportHighlights = supportFx.filter { member.id in it.targetIds }
                            val telegraphHighlights = telegraphFx.filter { member.id in it.targetIds }
                            val cardShape = RoundedCornerShape(22.dp)
                            val isAlive = memberState?.isAlive != false
                            val highlightedPortrait = isAlive && (isActive || member.id == lungeActorInProgress)
                            val memberLungeToken = if (member.id == lungeActorId) lungeToken else null
                            val executing = memberLungeToken != null && memberLungeToken > 0L && isAlive && combatState.outcome == null
                            val isMissLunge = memberLungeToken != null && lungeStyle == AttackLungeStyle.MISS
                            val damageFlash = rememberDamageFlash(member.id, combatState.log)
                            val livingMember = memberState?.takeIf { it.isAlive }
                            val statuses = livingMember?.statusEffects.orEmpty()
                            val buffs = livingMember?.buffs.orEmpty()
                            val normalizedStatuses = statuses.map { it.id.lowercase(Locale.ROOT) }
                            val isLostControl = normalizedStatuses.any {
                                it in setOf("short", "shock", "shocked", "stun", "stagger", "paralyze", "sleep")
                            }
                            val isFrozen = normalizedStatuses.any { it in setOf("freeze", "frozen", "ice") }
                            val hasSevereNegative = isLostControl || isFrozen || normalizedStatuses.any {
                                it in setOf(
                                    "meltdown", "burn", "burning", "erosion", "acid", "corrode",
                                    "corrosion", "bleed", "bleeding", "jammed", "silence",
                                    "blind", "dazzled", "confuse", "confused", "weak", "discord"
                                )
                            }
                            val isShieldedOrCharged = (memberState?.momentum ?: 0) >= 2 ||
                                statuses.any { isShieldVisualStatus(it.id) }
                            val isCriticalHp = maxHp > 0 && currentHp * 100 <= maxHp * 30
                            val attackPortraitPath = "images/characters/emotes/${member.id}_angry.png"
                            val portraitPath = when {
                                !isAlive -> "images/characters/emotes/${member.id}_down.png"
                                victoryEmotes -> "images/characters/emotes/${member.id}_cool.png"
                                isMissLunge -> "images/characters/emotes/${member.id}_confident.png"
                                memberLungeToken != null -> attackPortraitPath
                                damageFlash > 0.12f || isLostControl -> "images/characters/emotes/${member.id}_gasping.png"
                                isFrozen -> "images/characters/emotes/${member.id}_worried.png"
                                telegraphHighlights.isNotEmpty() -> "images/characters/emotes/${member.id}_surprised.png"
                                isCriticalHp -> "images/characters/emotes/${member.id}_worried.png"
                                !hasSevereNegative && supportHighlights.isNotEmpty() -> "images/characters/emotes/${member.id}_happy.png"
                                !hasSevereNegative && (highlightedPortrait || isShieldedOrCharged) -> "images/characters/emotes/${member.id}_confident.png"
                                else -> member.combatIconPath.takeIf { it.isNotBlank() } ?: member.miniIconPath
                            }
                            val basePortrait = rememberAssetPainter(member.combatIconPath.takeIf { it.isNotBlank() } ?: member.miniIconPath,
                                painterResource(R.drawable.main_menu_background))
                            val attackPortrait = if (highlightedPortrait) {
                                rememberCachedAssetPainterOrNull(attackPortraitPath)
                            } else null
                            val portraitPainter = if (portraitPath == attackPortraitPath) {
                                attackPortrait ?: basePortrait
                            } else {
                                rememberAssetPainter(portraitPath, basePortrait)
                            }
                            val crop = if (isAlive && !victoryEmotes) partyPortraitCrop(member.id) else null
                            val preferredPortraitFrameSize = if (stackPortraits) 64.dp else if (compact) 60.dp else 88.dp
                            val atbProgress = atbMeters[member.id] ?: 0f
                            val atbIsFull = isActive || atbProgress >= 1f
                            val readyToAct = isAlive && !isLostControl && !isFrozen &&
                                combatState.outcome == null && atbIsFull

                            val baseModifier = Modifier.weight(1f, fill = false).width(184.dp)
                                // Keep the text and thin beams readable against the white Source sky.
                                .background(if (stackPortraits) Brush.verticalGradient(listOf(
                                    Color.Transparent, Color.Transparent
                                )) else Brush.horizontalGradient(listOf(
                                    Color.Transparent, Color(0xBB070E18), Color(0xCF070E18)
                                )), cardShape)
                                .semantics {
                                    selected = if (allowNonReadySelection) selectedAllyId == member.id else isActive
                                    if (readyToAct && !executing) stateDescription = "Ready to act"
                                }
                            val canTap = onMemberTap != null && isAlive && (atbIsFull || allowNonReadySelection)
                            val interactiveModifier = if (canTap) {
                                baseModifier.maestroTag("combat-ready-${member.id}").clickable { onMemberTap(member.id) }
                            } else {
                                baseModifier.maestroTag("combat-party-${member.id}")
                            }
                            val hitPulse = rememberHitPulse(member.id, combatState.log)
                            val hitRecoilY = rememberHitRecoil(
                                targetId = member.id,
                                log = combatState.log,
                                directionSign = 1f
                            )
                            val suppressLunge = damageFlash > 0f
                            val activeStepY by animateFloatAsState(
                                targetValue = if (highlightedPortrait && !stackPortraits) -6f else 0f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                                label = "party_active_step_${member.id}"
                            )
                            val activeScale by animateFloatAsState(
                                targetValue = if (highlightedPortrait) 1.04f else 1f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                                label = "party_active_scale_${member.id}"
                            )
                            val positionedModifier = if (onCombatantPositioned != null) {
                                interactiveModifier.onGloballyPositioned { coords ->
                                    val pos = coords.positionInRoot()
                                    onCombatantPositioned(
                                        member.id,
                                        Offset(pos.x + coords.size.width * 0.5f, pos.y + coords.size.height * 0.24f)
                                    )
                                }
                            } else interactiveModifier
                            BoxWithConstraints(modifier = positionedModifier) {
                                // Reserve room for the name and pips in narrow four-card rows.
                                val portraitFrameSize = if (stackPortraits) preferredPortraitFrameSize else minOf(
                                    preferredPortraitFrameSize, (maxWidth - 90.dp).coerceAtLeast(36.dp)
                                )
                                val portraitSize = if (stackPortraits) portraitFrameSize else portraitFrameSize - 8.dp
                                val glowRadius = minOf(maxWidth / 2, 42.dp)
                                val narrowName = stackPortraits || (maxWidth < 180.dp && LocalDensity.current.fontScale > 1.1f)
                                val portrait: @Composable () -> Unit = {
                                    Box(
                                        modifier = if (stackPortraits) Modifier.fillMaxWidth().height(portraitFrameSize)
                                            else Modifier.size(portraitFrameSize),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val partyIdleTransition = rememberInfiniteTransition(label = "party_idle_${member.id}")
                                        val partyIdleWave by partyIdleTransition.animateFloat(
                                            initialValue = 0f,
                                            targetValue = (2f * Math.PI).toFloat(),
                                            animationSpec = infiniteRepeatable(
                                                animation = tween(durationMillis = 2800, easing = LinearEasing),
                                                repeatMode = RepeatMode.Restart
                                            ),
                                            label = "party_idle_wave"
                                        )
                                        val isLowHp = isAlive && (currentHp.toFloat() / maxHp.coerceAtLeast(1)) <= 0.25f
                                        val lungeDistance = when {
                                            suppressLunge -> 0.dp
                                            isMissLunge -> 18.dp
                                            lungeStyle == AttackLungeStyle.RANGED -> 12.dp
                                            lungeStyle == AttackLungeStyle.BUFF -> 16.dp
                                            lungeStyle == AttackLungeStyle.CAST -> 8.dp
                                            lungeStyle == AttackLungeStyle.ITEM -> 6.dp
                                            lungeStyle == AttackLungeStyle.SNACK -> 8.dp
                                            else -> 24.dp
                                        }
                                        val lungeAxis = if (isMissLunge || lungeStyle == AttackLungeStyle.ITEM) LungeAxis.X else LungeAxis.Y
                                        val lungeDirectionSign = when {
                                            isMissLunge -> -1f
                                            lungeStyle == AttackLungeStyle.RANGED -> -1f
                                            else -> 1f
                                        }
                                        Lungeable(
                                            side = CombatSide.PLAYER,
                                            triggerToken = memberLungeToken,
                                            distance = lungeDistance,
                                            axis = lungeAxis,
                                            directionSign = lungeDirectionSign,
                                            holdAtPeak = lungeStyle == AttackLungeStyle.CAST,
                                            modifier = Modifier.matchParentSize(),
                                            onFinished = { memberLungeToken?.let(onLungeFinished) }
                                        ) {
                                            Box(
                                                // Move the crop with the face so the top of a lunge remains visible.
                                                modifier = Modifier.matchParentSize()
                                                    .then(if (stackPortraits) Modifier.clipToBounds() else Modifier)
                                                    .graphicsLayer {
                                                    val pulse = 1f + 0.06f * hitPulse
                                                    if (isAlive) {
                                                        val breath = sin(partyIdleWave)
                                                        val idleBob = if (isLowHp) breath * 2.8f else breath * 1.5f
                                                        val breathScaleY = if (isLowHp) 0.024f else 0.012f
                                                        scaleX = pulse * activeScale * (1f + 0.008f * breath)
                                                        scaleY = pulse * activeScale * (1f + breathScaleY * breath)
                                                        translationY = hitRecoilY + idleBob + activeStepY
                                                        rotationZ = if (isLowHp) (-3.5f + sin(partyIdleWave * 1.5f) * 1.8f) else 0f
                                                    } else {
                                                        scaleX = pulse
                                                        scaleY = pulse
                                                        translationY = hitRecoilY
                                                    }
                                                },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (highlightedPortrait && !stackPortraits) {
                                                    Box(
                                                        Modifier.matchParentSize().background(
                                                            Brush.radialGradient(
                                                                0f to signature.copy(alpha = 0.32f),
                                                                0.86f to signature.copy(alpha = 0.22f),
                                                                1f to Color.Transparent
                                                            ), CircleShape
                                                        ).border(1.dp, signature.copy(alpha = 0.55f), CircleShape)
                                                    )
                                                }
                                                Box(
                                                    if (stackPortraits) Modifier.size(portraitSize) else Modifier.size(portraitSize).clip(CircleShape).background(
                                                        Brush.radialGradient(
                                                            listOf(
                                                                if (highlightedPortrait) lerp(Color(0xFF293542), signature, 0.16f)
                                                                else Color(0xFF303949),
                                                                Color(0xFF191F29)
                                                            )
                                                        )
                                                    ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Image(
                                                        painter = portraitPainter,
                                                        contentDescription = member.name + if (!isAlive) ", knocked out" else "",
                                                        modifier = Modifier.matchParentSize().graphicsLayer {
                                                            if (stackPortraits) {
                                                                scaleX = 1.55f
                                                                scaleY = 1.55f
                                                                transformOrigin = TransformOrigin(.5f, when (member.id) {
                                                                    "nova" -> .18f
                                                                    "zeke" -> .11f
                                                                    "gh0st", "ghost" -> .33f
                                                                    else -> .015f
                                                                })
                                                            } else if (crop != null) {
                                                                scaleX = crop.scale
                                                                scaleY = crop.scale
                                                                transformOrigin = TransformOrigin(0.5f, crop.pivotY)
                                                            }
                                                        },
                                                        contentScale = ContentScale.Crop
                                                    )
                                                    if (statuses.any { isLegacyShieldVisualStatus(it.id) }) {
                                                        ShieldFieldOverlay(Modifier.matchParentSize())
                                                    }
                                                    if (damageFlash > 0f && !LocalCombatFlashesDisabled.current) {
                                                        Box(
                                                            Modifier.matchParentSize()
                                                                .background(Color.White.copy(alpha = 0.44f * damageFlash))
                                                        )
                                                    }
                                                }
                                                CombatConditionOverlay(
                                                    memberState, combatState.log,
                                                    Modifier.size(portraitSize),
                                                    face = true
                                                )
                                                openingTargets[member.id]?.let { targets ->
                                                    CrewOpeningCue(
                                                        Modifier.size(portraitSize),
                                                        tag = "opening-ally-${member.id}",
                                                        description = "Can use the opening on ${targets.joinToString()}",
                                                        portrait = true,
                                                        displace = memberState?.hasTopLeftConditionBadge() == true
                                                    )
                                                }
                                                if (!stackPortraits && readyToAct && !executing) {
                                                    PartyReadySheen(Modifier.size(portraitFrameSize - 4.dp))
                                                }
                                            }
                                        }
                                        com.example.starborn.ui.combat.AuthoredTargetMarker(
                                            combatState, member.id, Modifier.matchParentSize(),
                                            highlighted = member.id in highlightedThreatTargets
                                        )
                                        if (isAlive && selectedAllyId == member.id) {
                                            CombatTargetCorners(Modifier.matchParentSize(), color = CombatAllyTargetMint)
                                        }
                                        if (livingMember?.linkProtected == true) {
                                            Text("LINK", modifier = Modifier.align(Alignment.TopCenter)
                                                .background(Color(0xED082734), RoundedCornerShape(5.dp))
                                                .padding(horizontal = 4.dp, vertical = 1.dp),
                                                color = Color(0xFF7FF1D8), fontSize = 10.sp, lineHeight = 11.sp,
                                                fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                        if (executing) {
                                            Text(
                                                "ACTING",
                                                modifier = Modifier.align(Alignment.BottomCenter)
                                                    .clearAndSetSemantics {}
                                                    .background(
                                                        Color(0xFF081823),
                                                        RoundedCornerShape(5.dp)
                                                    )
                                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                                                color = CombatActorCyan,
                                                fontSize = 11.sp, lineHeight = 12.sp,
                                                fontWeight = FontWeight.Bold, maxLines = 1
                                            )
                                        } else if (readyToAct) {
                                            val readySignature = combatSignatureColor(member.id)
                                            val readyTint = if (highlightedPortrait) readySignature else Color(0xFFFFD36E)
                                            val readyBg = if (highlightedPortrait) lerp(Color(0xEE08101C), readySignature, 0.16f) else Color(0xEE231A06)
                                            val pulseReady = !LocalCombatFlashesDisabled.current && !LocalConditionMotionDisabled.current
                                            val badgeAlpha = if (pulseReady && !highlightedPortrait) {
                                                rememberInfiniteTransition(label = "ready_pill_${member.id}").animateFloat(
                                                    initialValue = 0.78f,
                                                    targetValue = 1f,
                                                    animationSpec = infiniteRepeatable(
                                                        tween(680, easing = FastOutSlowInEasing),
                                                        RepeatMode.Reverse
                                                    ),
                                                    label = "ready_pill_alpha"
                                                ).value
                                            } else 1f
                                            Text(
                                                "READY",
                                                modifier = Modifier.align(Alignment.BottomCenter)
                                                    .clearAndSetSemantics {}
                                                    .graphicsLayer { alpha = badgeAlpha }
                                                    .background(readyBg, RoundedCornerShape(5.dp))
                                                    .border(1.dp, readyTint.copy(alpha = 0.85f), RoundedCornerShape(5.dp))
                                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                                                color = readyTint,
                                                fontSize = 9.5.sp, lineHeight = 11.sp,
                                                letterSpacing = 0.6.sp,
                                                fontWeight = FontWeight.ExtraBold, maxLines = 1
                                            )
                                        }
                                        CombatFxOverlay(
                                            damageFx = damageFx.filter { it.targetId == member.id },
                                            attackFx = attackFx.filter { it.targetId == member.id },
                                            healFx = healFx.filter { it.targetId == member.id },
                                            statusFx = statusFx.filter { isAlive && it.targetId == member.id },
                                            shieldBreakFx = shieldBreakFx.filter { it.targetId == member.id },
                                            showKnockout = knockoutFx.any { it.targetId == member.id },
                                            shape = CircleShape,
                                            modifier = Modifier.matchParentSize()
                                        )
                                    }
                                }
                                val effects: @Composable () -> Unit = {
                                    CrewStatusIndicators(
                                        statuses = statuses,
                                        buffs = buffs,
                                        onInspect = { onInspectEffects(member.id) },
                                        coveredStatusIds = coveredStatusIds(memberState)
                                    )
                                }
                                val stats: @Composable (Modifier) -> Unit = { statsModifier ->
                                    Column(
                                        modifier = statsModifier,
                                        horizontalAlignment = if (stackPortraits) Alignment.CenterHorizontally else Alignment.Start,
                                        verticalArrangement = Arrangement.spacedBy(if (stackPortraits) 2.dp else 4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = titleCaseName(member.name) + if (!isAlive) " · KO" else "",
                                                modifier = Modifier.weight(1f, fill = false),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = if (narrowName) FontFamily.SansSerif else CombatNameFont,
                                                    fontWeight = if (narrowName) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (!stackPortraits || (memberState?.momentum ?: 0) > 0)
                                                PartyOverchargePips(memberState?.momentum ?: 0)
                                        }
                                        AtbBar(
                                            progress = if (readyToAct) 1f else atbProgress,
                                            color = if (readyToAct) Color(0xFFFFD36E) else CombatSky,
                                            ready = readyToAct && !executing,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        PartyHpBar(
                                            currentHp = currentHp,
                                            maxHp = maxHp,
                                            modifier = Modifier.fillMaxWidth().maestroTag("combat-hp-${member.id}")
                                        )
                                        if (!stackPortraits) effects()
                                    }
                                }
                                val inset = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp)
                                if (stackPortraits) {
                                    val sigAccent = combatSignatureColor(member.id)
                                    val readyGold = Color(0xFFFFD36E)
                                    val highlight = highlightedPortrait || (allowNonReadySelection && selectedAllyId == member.id)
                                    val waitingReady = readyToAct && !executing && !highlight
                                    val readyPulse = if (waitingReady && !LocalCombatFlashesDisabled.current && !LocalConditionMotionDisabled.current) {
                                        rememberInfiniteTransition(label = "ready_card_${member.id}").animateFloat(
                                            initialValue = 0.65f,
                                            targetValue = 1f,
                                            animationSpec = infiniteRepeatable(
                                                tween(760, easing = FastOutSlowInEasing),
                                                RepeatMode.Reverse
                                            ),
                                            label = "ready_card_pulse"
                                        ).value
                                    } else 1f
                                    val auraColor = when {
                                        highlight -> sigAccent
                                        waitingReady -> readyGold
                                        else -> Color.Transparent
                                    }
                                    val auraPeak = when {
                                        highlight -> 0.65f
                                        waitingReady -> 0.50f * readyPulse
                                        else -> 0f
                                    }
                                    val accentColor = when {
                                        highlight -> sigAccent
                                        waitingReady -> readyGold
                                        else -> Color(0xFF33465C)
                                    }
                                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Box(Modifier.fillMaxWidth().height(portraitFrameSize)
                                            .background(Brush.radialGradient(listOf(
                                                auraColor.copy(auraPeak),
                                                auraColor.copy(auraPeak * 0.32f),
                                                Color.Transparent
                                            ), radius = with(LocalDensity.current) { glowRadius.toPx() })), contentAlignment = Alignment.Center) {
                                            portrait()
                                            Box(Modifier.align(Alignment.TopEnd)) { effects() }
                                        }
                                        val shape = RoundedCornerShape(6.dp)
                                        Column(Modifier.fillMaxWidth()
                                            .background(Brush.verticalGradient(listOf(
                                                when {
                                                    highlight -> lerp(Color(0xFF141B2D), sigAccent, 0.28f)
                                                    waitingReady -> Color(0xFF342710)
                                                    else -> Color(0xFF1A2D43)
                                                },
                                                Color(0xFF081121)
                                            )), shape)
                                            .border(
                                                width = if (highlight || waitingReady) 1.5.dp else 1.dp,
                                                color = when {
                                                    highlight -> sigAccent.copy(.88f)
                                                    waitingReady -> readyGold.copy(.78f * readyPulse)
                                                    else -> accentColor
                                                },
                                                shape = shape
                                            )
                                            .then(
                                                if (highlight || waitingReady) {
                                                    Modifier.carbonTacticalChrome(
                                                        accent = accentColor,
                                                        topRimAlpha = if (highlight) 0.85f else 0.72f * readyPulse,
                                                        bracketAlpha = 0f
                                                    )
                                                } else Modifier
                                            )
                                            .padding(horizontal = 5.dp, vertical = 3.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally) {
                                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                                if (highlight || waitingReady) Box(Modifier.align(Alignment.CenterStart).size(5.dp)
                                                    .graphicsLayer { rotationZ = 45f }.background(accentColor))
                                                Text(titleCaseName(member.name) + if (!isAlive) " · KO" else "",
                                                    fontSize = 13.sp, lineHeight = 15.sp, fontWeight = FontWeight.Bold,
                                                    color = when {
                                                        highlight -> lerp(Color.White, sigAccent, 0.32f)
                                                        waitingReady -> Color(0xFFFFEAB0)
                                                        else -> Color.White
                                                    }, maxLines = 1)
                                            }
                                            AtbBar(
                                                progress = if (readyToAct) 1f else atbProgress,
                                                modifier = Modifier.fillMaxWidth(),
                                                color = if (readyToAct) readyGold else CombatSky,
                                                ready = readyToAct && !executing
                                            )
                                            Text("$currentHp / $maxHp", Modifier.maestroTag("combat-hp-${member.id}"),
                                                fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold,
                                                color = Color.White, maxLines = 1, softWrap = false)
                                            StatBar(currentHp, maxHp, partyHpColor(currentHp, maxHp),
                                                background = Color(0xFF344255), height = 2.dp, modifier = Modifier.fillMaxWidth())
                                        }
                                    }
                                } else {
                                    Row(inset.heightIn(min = preferredPortraitFrameSize),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically) {
                                        portrait()
                                        stats(Modifier.weight(1f))
                                    }
                                }
                                CombatFxOverlay(
                                    damageFx = emptyList(),
                                    attackFx = emptyList(),
                                    healFx = emptyList(),
                                    statusFx = emptyList(),
                                    shieldBreakFx = emptyList(),
                                    showKnockout = false,
                                    shape = cardShape,
                                    supportFx = supportHighlights,
                                    telegraphFx = telegraphHighlights,
                                    modifier = Modifier.matchParentSize()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class PortraitCrop(val scale: Float, val pivotY: Float)

@Composable
private fun PartyReadySheen(modifier: Modifier = Modifier) {
    val animate = !LocalCombatFlashesDisabled.current && !LocalConditionMotionDisabled.current
    val sweep = if (animate) {
        rememberInfiniteTransition(label = "party_ready").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(760, delayMillis = 1450, easing = LinearEasing)),
            label = "party_ready_sweep"
        )
    } else null
    val tint = Color(0xFFE2F6FF)
    Canvas(modifier) {
        val rim = size.minDimension / 2f - 1.dp.toPx()
        if (rim <= 0f) return@Canvas
        drawCircle(Color(0xE8071019), radius = rim, style = Stroke(4.5.dp.toPx()))
        drawCircle(CombatSky.copy(alpha = 0.36f), radius = rim, style = Stroke(3.5.dp.toPx()))
        drawCircle(tint.copy(alpha = 0.94f), radius = rim, style = Stroke(2.dp.toPx()))
        val progress = sweep?.value ?: return@Canvas
        if (progress <= 0f || progress >= 1f) return@Canvas
        val width = size.width
        val x = width * (-0.48f + 1.96f * progress)
        val band = Brush.linearGradient(
            0f to Color.Transparent,
            0.5f to Color.White.copy(alpha = 0.85f),
            1f to Color.Transparent,
            start = Offset(x - width * 0.26f, size.height * 0.34f),
            end = Offset(x + width * 0.26f, size.height * 0.66f)
        )
        drawCircle(band, radius = rim, style = Stroke(3.dp.toPx()))
    }
}

private fun partyPortraitCrop(characterId: String): PortraitCrop? = when (characterId) {
    "nova" -> PortraitCrop(1.23f, 0.41f)
    "zeke" -> PortraitCrop(1.20f, 0.33f)
    "orion" -> PortraitCrop(1.23f, 0.34f)
    "gh0st", "ghost" -> PortraitCrop(1.26f, 0.46f)
    else -> null
}

@Composable
private fun PartyHpBar(currentHp: Int, maxHp: Int, modifier: Modifier = Modifier) {
    val hp = "$currentHp/$maxHp"
    val minHeight = 12.dp
    val shadowOffset = with(LocalDensity.current) { 1.dp.toPx() }
    Box(modifier.heightIn(min = minHeight).semantics { contentDescription = "HP $hp" }) {
        StatBar(
            current = currentHp,
            max = maxHp,
            color = partyHpColor(currentHp, maxHp),
            background = Color.Black.copy(alpha = 0.5f),
            height = minHeight,
            modifier = Modifier.matchParentSize()
        )
        Text(
            text = hp,
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp).clearAndSetSemantics {},
            color = Color.White,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                lineHeight = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
                shadow = Shadow(Color.Black, Offset(0f, shadowOffset), shadowOffset * 2f)
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun PartyOverchargePips(momentum: Int) {
    val stacks = momentum.coerceIn(0, 3)
    val isMax = stacks == 3
    Row(
        modifier = Modifier.semantics {
            if (stacks > 0) contentDescription = "Overcharge $stacks of 3"
        },
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        repeat(3) { index ->
            val color = when {
                isMax -> Color(0xFFFFD700)
                index < stacks -> Color(0xFF67E8F9)
                else -> Color.White.copy(alpha = 0.16f)
            }
            Box(
                Modifier.size(width = 6.dp, height = 3.5.dp)
                    .background(color, CircleShape)
                    .then(
                        if (isMax) Modifier.border(0.5.dp, CombatCream.copy(alpha = 0.65f), CircleShape)
                        else Modifier
                    )
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EnemyRoster(
    enemies: List<Enemy>,
    combatantIds: List<String>,
    combatState: CombatState,
    activeId: String?,
    selectedEnemyIds: Set<String>,
    labelBorderColor: Color,
    damageFx: List<DamageFxUi>,
    attackFx: List<AttackHitFxUi>,
    healFx: List<HealFxUi>,
    statusFx: List<StatusFxUi>,
    shieldBreakFx: List<ShieldBreakFxUi>,
    knockoutFx: List<KnockoutFxUi>,
    telegraphFx: List<TelegraphFxUi>,
    pendingEnemyKnockouts: Set<String>,
    onEnemyTap: (String) -> Unit,
    onEnemyLongPress: (String) -> Unit,
    atbMeters: Map<String, Float> = emptyMap(),
    lungeActorId: String?,
    lungeToken: Long,
    missLungeActorId: String?,
    missLungeToken: Long,
    onLungeFinished: (Long) -> Unit,
    onMissLungeFinished: (Long) -> Unit,
    showTargetPrompt: Boolean = false,
    lungeStyle: AttackLungeStyle = AttackLungeStyle.MELEE,
    enemyAffinities: Map<String, List<KnownAffinityUi>> = emptyMap(),
    chargesByActor: Map<String, List<EnemyChargeUi>> = emptyMap(),
    compactLabels: Boolean = false,
    phoneBattle: Boolean = false,
    highlightedThreatSource: String? = null,
    showInspectHint: Boolean = false,
    turnRibbon: (@Composable () -> Unit)? = null,
    onCombatantPositioned: ((String, Offset) -> Unit)? = null
) {
    val preparingSourceIds = remember(combatState.authored.preparations) {
        combatState.authored.preparations.values.map { it.sourceId }.toSet()
    }
    if (enemies.isEmpty()) return
    @Composable
    fun BoxScope.Figure(combatantId: String, enemy: Enemy, isAlive: Boolean, activeKnockout: KnockoutFxUi?,
                        drawnSpriteSize: Dp, targetSize: Dp) {
        val enemyState = combatState.combatants[combatantId]
        val isSelected = combatantId in selectedEnemyIds
        val spriteFrame = if (phoneBattle) Modifier.fillMaxSize() else Modifier.size(drawnSpriteSize)
        val telegraphHighlights = telegraphFx.filter { combatantId in it.targetIds }
        val flash = rememberDamageFlash(combatantId, combatState.log)
        val hitRecoilY = rememberHitRecoil(
            targetId = combatantId,
            log = combatState.log,
            directionSign = -1f
        )
        val spritePath = enemy.sprite.firstOrNull()?.takeIf { it.isNotBlank() }
            ?: enemy.portrait?.takeIf { it.isNotBlank() }
            ?: "images/enemies/${enemy.id}_combat.png"
        val painter = rememberAssetPainter(
            spritePath,
            painterResource(R.drawable.main_menu_background)
        )
        val shape = RoundedCornerShape(28.dp)
        val enemyLungeToken = if (combatantId == lungeActorId) lungeToken else null
        val enemyMissToken = if (combatantId == missLungeActorId) missLungeToken else null
        val idleTransition = rememberInfiniteTransition(label = "enemy_idle_$combatantId")
        val idlePhase = remember(combatantId) { Random.nextFloat() * (2f * Math.PI).toFloat() }
        val idleWave by idleTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "enemy_idle_wave"
        )
        val enemyBroken = (enemyState?.breakTurns ?: 0) > 0
        val recoilUnitPx = with(LocalDensity.current) { 20.dp.toPx() }.coerceAtLeast(1f)
        val recoilNorm = (kotlin.math.abs(hitRecoilY) / recoilUnitPx).coerceIn(0f, 1.35f)
        val depthRecoilScale = 1f - 0.085f * recoilNorm
        val enemyAttackFx = attackFx.filter { it.targetId == combatantId }
        if (isAlive && enemyAttackFx.isNotEmpty()) {
            FloorImpactLightPool(
                attackFx = enemyAttackFx,
                modifier = Modifier.align(Alignment.Center).then(spriteFrame)
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .then(spriteFrame)
                .then(
                    if (onCombatantPositioned != null) {
                        Modifier.onGloballyPositioned { coords ->
                            val pos = coords.positionInRoot()
                            onCombatantPositioned(
                                combatantId,
                                Offset(pos.x + coords.size.width * 0.5f, pos.y + coords.size.height * 0.50f)
                            )
                        }
                    } else Modifier
                )
                .maestroTag("combat-sprite-$combatantId")
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                    if (enemyBroken) {
                        val brokenDazeWave = sin(idleWave * 2f + idlePhase)
                        val brokenSway = sin(idleWave + idlePhase)
                        scaleX = (1f + 0.015f * brokenDazeWave) * depthRecoilScale
                        scaleY = (0.96f - 0.01f * brokenDazeWave) * depthRecoilScale
                        translationY = hitRecoilY * 0.85f + 6f + brokenDazeWave * 3.5f
                        rotationZ = brokenSway * 4.2f + recoilNorm * 3.2f
                    } else {
                        val idleBreath = sin(idleWave + idlePhase)
                        val idleBob = idleBreath * 2.2f
                        val idlePuff = 1f + 0.012f * idleBreath
                        scaleX = (1f + 0.006f * idleBreath) * depthRecoilScale
                        scaleY = idlePuff * depthRecoilScale
                        translationY = hitRecoilY * 0.85f + idleBob
                        rotationZ = recoilNorm * 3.8f
                    }
                    beastStance(combatState, combatantId)
                }
        ) {
            Lungeable(
                side = CombatSide.ENEMY,
                triggerToken = enemyMissToken,
                distance = 18.dp,
                axis = LungeAxis.X,
                directionSign = 1f,
                modifier = Modifier.matchParentSize(),
                onFinished = { enemyMissToken?.let(onMissLungeFinished) }
            ) {
                val dist = when (lungeStyle) {
                    AttackLungeStyle.RANGED -> 12.dp
                    AttackLungeStyle.BUFF -> 16.dp
                    AttackLungeStyle.CAST -> 8.dp
                    AttackLungeStyle.ITEM -> 6.dp
                    AttackLungeStyle.SNACK -> 8.dp
                    else -> 24.dp
                }
                val sign = when {
                    lungeStyle == AttackLungeStyle.RANGED || lungeStyle == AttackLungeStyle.BUFF || lungeStyle == AttackLungeStyle.SNACK -> -1f
                    else -> 1f
                }
                Lungeable(
                    side = CombatSide.ENEMY,
                    triggerToken = enemyLungeToken,
                    distance = dist,
                    axis = if (lungeStyle == AttackLungeStyle.ITEM) LungeAxis.X else LungeAxis.Y,
                    directionSign = sign,
                    modifier = Modifier.matchParentSize(),
                    onFinished = { enemyLungeToken?.let(onLungeFinished) }
                ) {
                    Image(
                        painter = painter,
                        contentDescription = enemy.name,
                        contentScale = ContentScale.Fit,
                        colorFilter = if (flash > 0.02f && !LocalCombatFlashesDisabled.current) {
                            ColorFilter.tint(Color.White.copy(alpha = (0.76f * flash).coerceIn(0f, 0.85f)), BlendMode.SrcAtop)
                        } else null,
                        modifier = Modifier.matchParentSize()
                    )
                }
            }
            val enemyShielded = enemyState?.statusEffects.orEmpty().any { status ->
                isLegacyShieldVisualStatus(status.id)
            }
            val enemyBroken = (enemyState?.breakTurns ?: 0) > 0
            if (enemyShielded && isAlive) {
                ShieldFieldOverlay(modifier = Modifier.matchParentSize())
            }
            if (enemyBroken && isAlive) {
                BrokenFieldOverlay(modifier = Modifier.matchParentSize())
            }
        }
        CombatConditionOverlay(
            enemyState, combatState.log,
            Modifier.align(Alignment.Center).then(spriteFrame)
        )
        EnemyOpeningCue(
            enemyState,
            damageFx.lastOrNull { it.targetId == combatantId && it.usedCrewOpening }?.id,
            Modifier.align(Alignment.Center).then(spriteFrame)
        )
        com.example.starborn.ui.combat.WardenBattlefieldOverlay(
            state = combatState,
            combatantId = combatantId,
            reducedMotion = LocalCombatFlashesDisabled.current || LocalConditionMotionDisabled.current,
            loadArt = AndroidConditionTextureLoader,
            modifier = Modifier.align(Alignment.Center).then(spriteFrame)
        )
        if (!phoneBattle && isAlive && isSelected) {
            CombatTargetCorners(Modifier.align(Alignment.Center).size(targetSize))
        }
        if (isAlive && combatantId in preparingSourceIds) {
            AuthoredSourceMarker(
                combatantId, Modifier.align(Alignment.Center).then(spriteFrame),
                highlighted = highlightedThreatSource == combatantId
            )
        }
        CombatFxOverlay(
            damageFx = damageFx.filter { it.targetId == combatantId },
            attackFx = attackFx.filter { it.targetId == combatantId },
            healFx = healFx.filter { it.targetId == combatantId },
            statusFx = statusFx.filter { isAlive && it.targetId == combatantId },
            shieldBreakFx = shieldBreakFx.filter { it.targetId == combatantId },
            showKnockout = activeKnockout != null,
            knockoutFx = activeKnockout,
            shape = shape,
            telegraphFx = telegraphHighlights,
            modifier = Modifier.matchParentSize()
        )
        EnemyStatusRail(
            statuses = enemyState?.takeIf { it.isAlive }?.statusEffects.orEmpty(),
            buffs = enemyState?.takeIf { it.isAlive }?.buffs.orEmpty(),
            coveredStatusIds = coveredStatusIds(enemyState, enemy = true),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = if (phoneBattle) 2.dp else (-10).dp)
                .zIndex(6f)
        )
    }
    if (phoneBattle) {
        val definitions = remember(combatantIds, enemies) { combatantIds.zip(enemies).toMap() }
        val focus = selectedEnemyIds.firstOrNull { combatState.combatants[it]?.isAlive == true }
            ?: combatantIds.firstOrNull { combatState.combatants[it]?.isAlive == true }
        val scale = LocalDensity.current.fontScale.coerceAtLeast(1f)
        Column(Modifier.fillMaxSize()) {
            com.example.starborn.ui.combat.RefinedFormation(
                combatState, definitions, selectedEnemyIds, atbMeters, onEnemyTap, onEnemyLongPress,
                Modifier.fillMaxWidth().weight(1f), affinities = enemyAffinities
            ) { id, enemy, width, height ->
                val alive = combatState.combatants[id]?.isAlive == true
                val knockout = knockoutFx.firstOrNull { it.targetId == id }
                val visible = alive || id in pendingEnemyKnockouts || knockout != null
                val shake = rememberDamageShake(id, combatState.log)
                Box(Modifier.fillMaxSize().enemyKnockoutVisual(id, alive, visible, knockout)
                    .graphicsLayer { translationX = shake * 6.dp.toPx() }
                    .then(if (visible) Modifier else Modifier.clearAndSetSemantics {})) {
                    Figure(id, enemy, alive, knockout, width, height)
                }
            }
            if (turnRibbon != null) {
                Box(Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 4.dp)) {
                    turnRibbon()
                }
            }
            Box(Modifier.fillMaxWidth().height(47.dp * scale).padding(horizontal = 10.dp)) {
                val livingIds = combatantIds.filter { combatState.combatants[it]?.isAlive == true }
                val enemyCount = livingIds.size
                val enemyIndex = focus?.let { livingIds.indexOf(it).coerceAtLeast(0) } ?: 0
                if (focus != null) com.example.starborn.ui.combat.FocusedEnemyStats(
                    combatState, definitions, focus, atbMeters, chargesByActor[focus].orEmpty(),
                    enemyAffinities[focus].orEmpty(), Modifier.fillMaxSize()
                        .combinedClickable(onClick = { onEnemyTap(focus) }, onLongClick = { onEnemyLongPress(focus) }),
                    enemyIndex = enemyIndex,
                    enemyCount = enemyCount,
                    showInspectHint = showInspectHint
                )
            }
        }
        return
    }
    val compositeGroup = enemies.firstOrNull()?.composite?.group
    val useCompositeLayout = compositeGroup != null &&
        enemies.all { it.composite?.group == compositeGroup }
    if (useCompositeLayout) {
        CompositeEnemyRoster(
            enemies = enemies,
            combatantIds = combatantIds,
            combatState = combatState,
            activeId = activeId,
            selectedEnemyIds = selectedEnemyIds,
            labelBorderColor = labelBorderColor,
            damageFx = damageFx,
            attackFx = attackFx,
            healFx = healFx,
            statusFx = statusFx,
            shieldBreakFx = shieldBreakFx,
            knockoutFx = knockoutFx,
            telegraphFx = telegraphFx,
            pendingEnemyKnockouts = pendingEnemyKnockouts,
            onEnemyTap = onEnemyTap,
            onEnemyLongPress = onEnemyLongPress,
            atbMeters = atbMeters,
            lungeActorId = lungeActorId,
            lungeToken = lungeToken,
            missLungeActorId = missLungeActorId,
            missLungeToken = missLungeToken,
            onLungeFinished = onLungeFinished,
            onMissLungeFinished = onMissLungeFinished,
            showTargetPrompt = showTargetPrompt,
            lungeStyle = lungeStyle,
            enemyAffinities = enemyAffinities,
            chargesByActor = chargesByActor,
            highlightedThreatSource = highlightedThreatSource
        )
        return
    }
    val density = LocalDensity.current
    val occupants = com.example.starborn.domain.combat.AuthoredEncounterRules.formationOccupants(combatState)
    val totalEnemies = occupants.size
    // Keep large text readable on short phones. Scaling a tall boss and the
    // readout together can otherwise shrink both below half size.
    val wideCard = compactLabels && totalEnemies == 1 && density.fontScale > 1.15f &&
        enemies.singleOrNull()?.usesBossBattleStage() == true
    // A quartet needs two readable columns. Size the art independently so
    // the viewport doesn't shrink both rows of text to fit oversized sprites.
    val quartet = compactLabels && totalEnemies == 4 && enemies.none { it.usesBossBattleStage() }
    val rowCounts = when {
        totalEnemies <= 3 -> listOf(totalEnemies)
        totalEnemies == 4 -> listOf(2, 2)
        totalEnemies == 5 -> listOf(2, 3)
        else -> occupants.chunked(3).map { it.size }
    }
    val indexedEnemies = occupants.mapIndexed { slot, id ->
        val index = combatantIds.indexOf(id)
        (if (index >= 0) index else -slot - 1) to enemies.getOrElse(index) { enemies.first() }
    }
    var cursor = 0
    val rows = rowCounts.mapNotNull { count ->
        if (cursor >= indexedEnemies.size) return@mapNotNull null
        val end = (cursor + count).coerceAtMost(indexedEnemies.size)
        val slice = indexedEnemies.subList(cursor, end)
        cursor = end
        slice
    }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (wideCard || quartet) 0.dp else if (rows.size > 1) 360.dp else 240.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        val boxWidth = this.maxWidth
        val rowSpacing = if (quartet) 6.dp else 14.dp
        val columnSpacing = 12.dp
        val maxColumnsForSizing = if (totalEnemies == 2) 2 else 3
        val baseCardSize = if (totalEnemies == 2) 156.dp else 200.dp
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(rowSpacing),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            rows.forEachIndexed { rowIndex, row ->
                val columns = row.size.coerceAtLeast(1)
                val rowWidth = boxWidth
                val maxCardSizeForLayout =
                    (rowWidth - columnSpacing * (maxColumnsForSizing - 1)) / maxColumnsForSizing
                val standardCardSize = baseCardSize.coerceAtMost(maxCardSizeForLayout)
                val standardPortraitSize = standardCardSize * 0.88f
                val barWidth = ((boxWidth - columnSpacing * (columns - 1)) / columns - 16.dp).coerceAtMost(224.dp)
                val rowOffset = if (!quartet && rowIndex == 0 && rows.size > 1) (-12).dp else 0.dp
                val spriteScales = row.map { (_, enemy) -> enemy.preferredBattleSpriteScale() }
                val fittedWidths = fitEnemyFormationRow(boxWidth.value, columnSpacing.value, standardCardSize.value,
                    row.mapIndexed { column, (index, enemy) ->
                        val boss = index >= 0 && enemy.usesBossBattleStage()
                        val spriteWidth = if (index >= 0) standardPortraitSize.value * spriteScales[column] else 0f
                        boss to spriteWidth
                    })
                Row(
                    horizontalArrangement = Arrangement.spacedBy(columnSpacing),
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.offset(y = rowOffset)
                ) {
                    row.forEachIndexed { column, (index, enemy) ->
                        val combatantId = combatantIds.getOrElse(index) { if (index >= 0) enemy.id else "__formation_vacancy_${-index}" }
                        val enemyState = combatState.combatants[combatantId]
                        val maxHp = enemyState?.combatant?.stats?.maxHp ?: enemy.hp.coerceAtLeast(1)
                        val currentHp = enemyState?.hp ?: maxHp
                        val maxStability = enemyState?.combatant?.stats?.stability ?: 100
                        val currentStability = enemyState?.stability ?: maxStability
                        val isActive = activeId == combatantId
                        val isSelected = combatantId in selectedEnemyIds
                        val isAlive = index >= 0 && enemyState?.isAlive != false
                        val activeKnockout = knockoutFx.firstOrNull { it.targetId == combatantId }
                        val isVisible = isAlive || combatantId in pendingEnemyKnockouts || activeKnockout != null
                        val tier = enemyPresentationTier(enemy.tier)
                        val hitPulse = rememberHitPulse(combatantId, combatState.log)
                        val damageShake = rememberDamageShake(combatantId, combatState.log)
                        val selectionGlow = remember { Animatable(0f) }
                        LaunchedEffect(isSelected) {
                            if (isSelected) {
                                selectionGlow.snapTo(0.6f)
                                selectionGlow.animateTo(0f, tween(durationMillis = 500))
                            } else {
                                selectionGlow.snapTo(0f)
                            }
                        }
                        val atbProgress = atbMeters[combatantId] ?: 0f
                        val cardSize = when {
                            wideCard -> minOf(boxWidth * .42f, 124.dp)
                            quartet -> minOf(boxWidth * .18f, 88.dp)
                            else -> fittedWidths[column].dp
                        }
                        val drawnSpriteSize = if (enemy.usesBossBattleStage()) {
                            cardSize * 0.96f
                        } else {
                            minOf(cardSize * 0.96f, standardPortraitSize * spriteScales[column])
                        }
                        val targetSize = drawnSpriteSize * 0.84f
                        val labelSpacer = if (tier == EnemyPresentationTier.ELITE) 8.dp else 4.dp
                        val enemyInteractionSource = remember(combatantId) { MutableInteractionSource() }
                        val cardModifier = Modifier
                            .maestroTag("combat-enemy-$combatantId")
                            .width(when {
                                wideCard -> boxWidth
                                quartet -> (boxWidth - columnSpacing) / 2
                                else -> cardSize
                            })
                            .graphicsLayer {
                                translationX = damageShake * with(density) { 6.dp.toPx() }
                            }
                            .zIndex(
                                when {
                                    isActive -> 3f
                                    isSelected -> 2.5f
                                    rowIndex == rows.lastIndex -> 2f
                                    else -> 1f
                                }
                            )
                            .combinedClickable(
                                interactionSource = enemyInteractionSource,
                                indication = null,
                                onClick = { if (isAlive) onEnemyTap(combatantId) },
                                onLongClick = { if (isAlive) onEnemyLongPress(combatantId) }
                            )

                        // Keep the measured slot after collapse; animation must not reflow the formation.
                        Box(
                            modifier = cardModifier
                                .enemyKnockoutVisual(combatantId, isAlive, isVisible, activeKnockout)
                                .then(if (!isVisible) Modifier.clearAndSetSemantics {} else Modifier)
                        ) {
                            EnemyCardLayout(wideCard, quartet) {
                                Box(
                                    modifier = Modifier
                                        .zIndex(1f)
                                        .size(cardSize)
                                        .graphicsLayer {
                                            val glowScale = 1f + selectionGlow.value * 0.08f
                                            val hitScale = 1f + 0.04f * hitPulse
                                            val combined = glowScale * hitScale
                                            scaleX = combined
                                            scaleY = combined
                                        }
                                ) {
                                    EnemyShadow(
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .offset(y = EnemyShadowDrop)
                                            .size(targetSize),
                                        widthFraction = 0.72f,
                                        heightFraction = 0.16f,
                                        alpha = 0.44f
                                    )
                                    SelectionRipple(
                                        isSelected = isSelected,
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .size(targetSize)
                                    )
                                    Figure(combatantId, enemy, isAlive, activeKnockout, drawnSpriteSize, targetSize)
                                }
                                val enemyLastDamageIdx = combatState.log.indexOfLast {
                                    it is CombatLogEntry.Damage && it.targetId == combatantId && !(it.amount == 0 && it.element == "miss")
                                }
                                val enemyBarImpactDelayMs = hitContactDelayForLogIndex(combatState.log, enemyLastDamageIdx)
                                if (!wideCard && !quartet) Spacer(modifier = Modifier.height(labelSpacer))
                                EnemyStatusLabel(
                                    name = encounterCombatantName(combatState, combatantId) ?: enemy.name,
                                    currentHp = currentHp,
                                    maxHp = maxHp,
                                    currentStability = currentStability,
                                    maxStability = maxStability,
                                    labelStability = enemy.id == "faulted_loader",
                                    breakTurns = enemyState?.breakTurns ?: 0,
                                    atbProgress = atbProgress,
                                    isAlive = isAlive,
                                    isActive = isActive,
                                    isSelected = isSelected,
                                    modifier = Modifier.zIndex(2f),
                                    accentColor = labelBorderColor,
                                    barWidth = barWidth.coerceAtMost(cardSize),
                                    affinities = enemyAffinities[combatantId].orEmpty(),
                                    preparing = combatantId in preparingSourceIds,
                                    charges = chargesByActor[combatantId].orEmpty(),
                                    phaseLabel = combatState.authored.phases[combatantId],
                                    tier = tier,
                                    compact = compactLabels,
                                    showAtb = true,
                                    impactDelayMs = enemyBarImpactDelayMs
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EnemyCardLayout(wide: Boolean, quartet: Boolean, content: @Composable () -> Unit) {
    if (wide) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            content()
        }
    } else {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(if (quartet) 2.dp else 8.dp)) {
            content()
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CompositeEnemyRoster(
    enemies: List<Enemy>,
    combatantIds: List<String>,
    combatState: CombatState,
    activeId: String?,
    selectedEnemyIds: Set<String>,
    labelBorderColor: Color,
    damageFx: List<DamageFxUi>,
    attackFx: List<AttackHitFxUi>,
    healFx: List<HealFxUi>,
    statusFx: List<StatusFxUi>,
    shieldBreakFx: List<ShieldBreakFxUi>,
    knockoutFx: List<KnockoutFxUi>,
    telegraphFx: List<TelegraphFxUi>,
    pendingEnemyKnockouts: Set<String>,
    onEnemyTap: (String) -> Unit,
    onEnemyLongPress: (String) -> Unit,
    atbMeters: Map<String, Float> = emptyMap(),
    lungeActorId: String?,
    lungeToken: Long,
    missLungeActorId: String?,
    missLungeToken: Long,
    onLungeFinished: (Long) -> Unit,
    onMissLungeFinished: (Long) -> Unit,
    showTargetPrompt: Boolean = false,
    lungeStyle: AttackLungeStyle = AttackLungeStyle.MELEE,
    enemyAffinities: Map<String, List<KnownAffinityUi>> = emptyMap(),
    chargesByActor: Map<String, List<EnemyChargeUi>> = emptyMap(),
    highlightedThreatSource: String? = null
) {
    val preparingSourceIds = remember(combatState.authored.preparations) {
        combatState.authored.preparations.values.map { it.sourceId }.toSet()
    }
    if (enemies.isEmpty()) return
    val entries = enemies.mapIndexedNotNull { index, enemy ->
        val layout = enemy.composite ?: return@mapIndexedNotNull null
        val combatantId = combatantIds.getOrElse(index) { enemy.id }
        CompositeEnemyEntry(enemy = enemy, combatantId = combatantId, layout = layout)
    }
    if (entries.size != enemies.size) return
    val compositeGroup = entries.firstOrNull()?.layout?.group
    val underSpriteIds = if (compositeGroup == "driller") {
        setOf("driller_drill_arm", "driller_fire_arm")
    } else {
        emptySet()
    }
    val groupOffsetSource = entries.firstOrNull { entry ->
        entry.layout.role?.equals("core", ignoreCase = true) == true
    } ?: entries.firstOrNull()
    val inlineReadouts = if (compositeGroup == "driller") entries.sortedBy { it.layout.offsetX } else emptyList()
    val density = LocalDensity.current
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (compositeGroup == "driller") 360.dp else 0.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        val boxWidth = maxWidth
        val paddingFactor = if (compositeGroup == "driller") 0.18f else 0.04f
        val groupOffsetX = groupOffsetSource?.layout?.groupOffsetX ?: 0f
        val groupOffsetY = groupOffsetSource?.layout?.groupOffsetY ?: 0f
        val extentFactorX = entries.maxOf { entry ->
            abs(entry.layout.offsetX + groupOffsetX) + (entry.layout.widthScale / 2f)
        }
        val widthLimit = if (compositeGroup == "driller") boxWidth * 0.95f else boxWidth
        val sizeLimit = widthLimit / ((extentFactorX + paddingFactor) * 2f)
        val baseSize = if (compositeGroup == "driller") minOf(237.6.dp, sizeLimit) else sizeLimit
        val baseValue = baseSize.value
        val groupOffsetYValue = baseValue * groupOffsetY
        val groupOffsetXDp = baseSize * groupOffsetX
        val groupOffsetYDp = baseSize * groupOffsetY
        var minY = 0f
        var maxY = 0f
        entries.forEach { entry ->
            val height = baseValue * entry.layout.heightScale
            val centerY = baseValue * entry.layout.offsetY + groupOffsetYValue
            minY = min(minY, centerY - height / 2f)
            maxY = max(maxY, centerY + height / 2f)
        }
        val padding = baseValue * paddingFactor
        val halfHeight = max(abs(minY), abs(maxY)) + padding
        val compositeWidth = baseSize * ((extentFactorX + paddingFactor) * 2f)
        val compositeHeight = (halfHeight * 2f).dp
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(compositeWidth, compositeHeight),
                contentAlignment = Alignment.Center
            ) {
                entries.forEach { entry ->
                    val enemy = entry.enemy
                    val combatantId = entry.combatantId
                    val enemyState = combatState.combatants[combatantId]
                    val isActive = activeId == combatantId
                    val isSelected = combatantId in selectedEnemyIds
                    val telegraphHighlights = telegraphFx.filter { combatantId in it.targetIds }
                    val isAlive = enemyState?.isAlive != false
                    val activePartKnockout = knockoutFx.firstOrNull { it.targetId == combatantId }
                    val isVisible = isAlive || combatantId in pendingEnemyKnockouts || activePartKnockout != null
                    val flash = rememberDamageFlash(combatantId, combatState.log)
                    val hitPulse = rememberHitPulse(combatantId, combatState.log)
                    val hitRecoilY = rememberHitRecoil(
                        targetId = combatantId,
                        log = combatState.log,
                        directionSign = -1f
                    )
                    val damageShake = rememberDamageShake(combatantId, combatState.log)
                    val selectionGlow = remember { Animatable(0f) }
                    LaunchedEffect(isSelected) {
                        if (isSelected) {
                            selectionGlow.snapTo(0.6f)
                            selectionGlow.animateTo(0f, tween(durationMillis = 500))
                        } else {
                            selectionGlow.snapTo(0f)
                        }
                    }
                    val spritePath = enemy.sprite.firstOrNull()?.takeIf { it.isNotBlank() }
                        ?: enemy.portrait?.takeIf { it.isNotBlank() }
                        ?: "images/enemies/${enemy.id}_combat.png"
                    val painter = rememberAssetPainter(
                        spritePath,
                        painterResource(R.drawable.main_menu_background)
                    )
                    val shape = RoundedCornerShape(24.dp)
                    val enemyLungeToken = if (combatantId == lungeActorId) lungeToken else null
                    val enemyMissToken = if (combatantId == missLungeActorId) missLungeToken else null
                    val partWidth = baseSize * entry.layout.widthScale
                    val partHeight = baseSize * entry.layout.heightScale
                    val partOffsetX = baseSize * entry.layout.offsetX
                    val partOffsetY = baseSize * entry.layout.offsetY + groupOffsetYDp
                    val enemyInteractionSource = remember(combatantId) { MutableInteractionSource() }
                    val partModifier = Modifier
                        .align(Alignment.Center)
                        .offset(x = partOffsetX + groupOffsetXDp, y = partOffsetY)
                        .size(width = partWidth, height = partHeight)
                        .graphicsLayer {
                            translationX = damageShake * with(density) { 6.dp.toPx() }
                        }
                        .zIndex(
                            when {
                                isActive -> entry.layout.z + 0.4f
                                isSelected -> entry.layout.z + 0.2f
                                else -> entry.layout.z
                            }
                        )
                        .combinedClickable(
                            interactionSource = enemyInteractionSource,
                            indication = null,
                            onClick = { if (isAlive) onEnemyTap(combatantId) },
                            onLongClick = { if (isAlive) onEnemyLongPress(combatantId) }
                        )
                    Box(
                        modifier = partModifier
                            .enemyKnockoutVisual(combatantId, isAlive, isVisible, activePartKnockout)
                            .then(if (!isVisible) Modifier.clearAndSetSemantics {} else Modifier)
                    ) {
                        val idleTransition = rememberInfiniteTransition(label = "enemy_idle_part_$combatantId")
                        val idlePhase = remember(combatantId) { Random.nextFloat() * (2f * Math.PI).toFloat() }
                        val idleWave by idleTransition.animateFloat(
                            initialValue = 0f,
                            targetValue = (2f * Math.PI).toFloat(),
                            animationSpec = infiniteRepeatable(
                                animation = tween(durationMillis = 2600, easing = LinearEasing),
                                repeatMode = RepeatMode.Restart
                            ),
                            label = "enemy_idle_wave"
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    compositingStrategy = CompositingStrategy.Offscreen
                                    val glowScale = 1f + selectionGlow.value * 0.08f
                                    val hitScale = 1f + 0.04f * hitPulse
                                    val combined = glowScale * hitScale
                                    val isBroken = (enemyState?.breakTurns ?: 0) > 0
                                    if (isBroken) {
                                        val brokenDazeWave = sin(idleWave * 2f + idlePhase)
                                        val brokenSway = sin(idleWave + idlePhase)
                                        scaleX = combined * (1f + 0.015f * brokenDazeWave)
                                        scaleY = combined * (0.96f - 0.01f * brokenDazeWave)
                                        translationY = hitRecoilY + 6f + brokenDazeWave * 3.5f
                                        rotationZ = brokenSway * 4.2f
                                    } else {
                                        val idleBreath = sin(idleWave + idlePhase)
                                        val idleBob = idleBreath * 2.0f
                                        val idlePuff = 1f + 0.01f * idleBreath
                                        scaleX = combined * (1f + 0.006f * idleBreath)
                                        scaleY = combined * idlePuff
                                        translationY = hitRecoilY + idleBob
                                        rotationZ = 0f
                                    }
                                    beastStance(combatState, combatantId)
                                }
                        ) {
                            if (entry.layout.role?.equals("core", ignoreCase = true) != false) {
                                EnemyShadow(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .offset(y = EnemyShadowDrop),
                                    widthFraction = 0.78f,
                                    heightFraction = 0.18f,
                                    alpha = 0.44f
                                )
                            }
                            SelectionRipple(
                                isSelected = isSelected,
                                modifier = Modifier.matchParentSize()
                            )
                            Lungeable(
                                side = CombatSide.ENEMY,
                                triggerToken = enemyMissToken,
                                distance = 18.dp,
                                axis = LungeAxis.X,
                                directionSign = 1f,
                                modifier = Modifier.matchParentSize(),
                                onFinished = { enemyMissToken?.let(onMissLungeFinished) }
                            ) {
                                val dist = when (lungeStyle) {
                                    AttackLungeStyle.RANGED -> 12.dp
                                    AttackLungeStyle.BUFF -> 16.dp
                                    AttackLungeStyle.CAST -> 8.dp
                                    AttackLungeStyle.ITEM -> 6.dp
                                    AttackLungeStyle.SNACK -> 8.dp
                                    else -> 24.dp
                                }
                                val sign = when {
                                    lungeStyle == AttackLungeStyle.RANGED || lungeStyle == AttackLungeStyle.BUFF || lungeStyle == AttackLungeStyle.SNACK -> -1f
                                    else -> 1f
                                }
                                Lungeable(
                                    side = CombatSide.ENEMY,
                                    triggerToken = enemyLungeToken,
                                    distance = dist,
                                    axis = if (lungeStyle == AttackLungeStyle.ITEM) LungeAxis.X else LungeAxis.Y,
                                    directionSign = sign,
                                    modifier = Modifier.matchParentSize(),
                                    onFinished = { enemyLungeToken?.let(onLungeFinished) }
                                ) {
                                    Image(
                                        painter = painter,
                                        contentDescription = enemy.name,
                                        contentScale = ContentScale.Fit,
                                        colorFilter = if (flash > 0.02f && !LocalCombatFlashesDisabled.current) {
                                            ColorFilter.tint(Color.White.copy(alpha = (0.76f * flash).coerceIn(0f, 0.85f)), BlendMode.SrcAtop)
                                        } else null,
                                        modifier = Modifier.matchParentSize()
                                    )
                                }
                            }
                            val enemyShielded = enemyState?.statusEffects.orEmpty().any { status ->
                                isLegacyShieldVisualStatus(status.id)
                            }
                            val enemyBroken = (enemyState?.breakTurns ?: 0) > 0
                            if (enemyShielded && isAlive) {
                                ShieldFieldOverlay(modifier = Modifier.matchParentSize())
                            }
                            if (enemyBroken && isAlive) {
                                BrokenFieldOverlay(modifier = Modifier.matchParentSize())
                            }
                            if (isAlive && isSelected) {
                                CombatTargetCorners(Modifier.matchParentSize())
                            }
                            if (isAlive && combatantId in preparingSourceIds) {
                                AuthoredSourceMarker(
                                    combatantId, Modifier.matchParentSize(),
                                    highlighted = highlightedThreatSource == combatantId
                                )
                            }
                            CombatFxOverlay(
                                damageFx = damageFx.filter { it.targetId == combatantId },
                                attackFx = attackFx.filter { it.targetId == combatantId },
                                healFx = healFx.filter { it.targetId == combatantId },
                                statusFx = statusFx.filter { isAlive && it.targetId == combatantId },
                                shieldBreakFx = shieldBreakFx.filter { it.targetId == combatantId },
                                showKnockout = activePartKnockout != null,
                                knockoutFx = activePartKnockout,
                                shape = shape,
                                telegraphFx = telegraphHighlights,
                                modifier = Modifier.matchParentSize()
                            )
                        }
                        CombatConditionOverlay(enemyState, combatState.log, Modifier.fillMaxSize())
                        EnemyOpeningCue(
                            enemyState,
                            damageFx.lastOrNull { it.targetId == combatantId && it.usedCrewOpening }?.id,
                            Modifier.fillMaxSize()
                        )
                    }
                }
            }
            if (inlineReadouts.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier
                        .widthIn(max = 1200.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    items(inlineReadouts, key = { it.combatantId }) { entry ->
                        CompositePartStatus(
                            entry = entry,
                            combatState = combatState,
                            activeId = activeId,
                            selectedEnemyIds = selectedEnemyIds,
                            atbMeters = atbMeters,
                            labelBorderColor = labelBorderColor,
                            onEnemyTap = onEnemyTap,
                            onEnemyLongPress = onEnemyLongPress,
                            affinities = enemyAffinities[entry.combatantId].orEmpty(),
                            charges = chargesByActor[entry.combatantId].orEmpty(),
                            showConditionArt = entry.enemy.id !in underSpriteIds
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CompositePartStatus(
    entry: CompositeEnemyEntry,
    combatState: CombatState,
    activeId: String?,
    selectedEnemyIds: Set<String>,
    atbMeters: Map<String, Float>,
    labelBorderColor: Color,
    onEnemyTap: (String) -> Unit,
    onEnemyLongPress: (String) -> Unit,
    affinities: List<KnownAffinityUi> = emptyList(),
    charges: List<EnemyChargeUi> = emptyList(),
    showConditionArt: Boolean = true
) {
    val combatantId = entry.combatantId
    val enemyState = combatState.combatants[combatantId]
    val maxHp = enemyState?.combatant?.stats?.maxHp ?: entry.enemy.hp.coerceAtLeast(1)
    val currentHp = enemyState?.hp ?: maxHp
    val maxStability = enemyState?.combatant?.stats?.stability ?: 100
    val currentStability = enemyState?.stability ?: maxStability
    val isAlive = enemyState?.isAlive != false
    val isActive = combatantId == activeId
    val isSelected = combatantId in selectedEnemyIds
    val atbProgress = atbMeters[combatantId] ?: 0f
    Box(modifier = Modifier.maestroTag("combat-enemy-$combatantId"), contentAlignment = Alignment.Center) {
        EnemyStatusLabel(
            name = encounterCombatantName(combatState, combatantId) ?: entry.enemy.name,
            currentHp = currentHp,
            maxHp = maxHp,
            currentStability = currentStability,
            maxStability = maxStability,
            breakTurns = enemyState?.breakTurns ?: 0,
            atbProgress = atbProgress,
            isAlive = isAlive,
            isActive = isActive,
            isSelected = isSelected,
            accentColor = labelBorderColor,
            barWidth = 90.dp,
            affinities = affinities,
            preparing = combatState.authored.preparations.values.any { it.sourceId == combatantId },
            charges = charges,
            phaseLabel = combatState.authored.phases[combatantId],
            tier = encounterLabelTier(entry.enemy),
            onClick = { if (isAlive) onEnemyTap(combatantId) },
            onLongClick = { if (isAlive) onEnemyLongPress(combatantId) }
        )
        EnemyStatusRail(
            statuses = enemyState?.takeIf { it.isAlive }?.statusEffects.orEmpty(),
            buffs = enemyState?.takeIf { it.isAlive }?.buffs.orEmpty(),
            coveredStatusIds = if (showConditionArt) coveredStatusIds(enemyState, enemy = true) else emptySet(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = 18.dp)
                .zIndex(2f)
        )
    }
}

@Composable
internal fun Modifier.enemyKnockoutVisual(
    combatantId: String,
    isAlive: Boolean,
    isVisible: Boolean,
    knockout: KnockoutFxUi?
): Modifier {
    var playedKnockout by remember(combatantId) { mutableStateOf(false) }
    SideEffect {
        if (knockout != null) playedKnockout = true
        else if (isAlive) playedKnockout = false
    }
    val progress = remember(knockout?.id) { Animatable(0f) }
    LaunchedEffect(knockout?.id) {
        if (knockout != null) {
            progress.animateTo(1f, tween(knockout.durationMs.toInt().coerceAtLeast(200), easing = LinearEasing))
        }
    }
    val visibilityAlpha by animateFloatAsState(if (isVisible) 1f else 0f, tween(360), label = "enemy visibility")
    val visibilityScale by animateFloatAsState(if (isVisible) 1f else .65f, tween(420), label = "enemy collapse")
    val suppressMotion = LocalConditionMotionDisabled.current
    val density = LocalDensity.current
    return graphicsLayer {
        if (knockout != null) {
            val transform = com.example.starborn.shared.combat.knockoutSpriteTransform(
                tier = knockout.tier,
                progress = progress.value,
                suppressScreenshake = suppressMotion
            )
            alpha = transform.alpha
            scaleX = transform.scaleX
            scaleY = transform.scaleY
            translationX = with(density) { transform.offsetXDp.dp.toPx() }
            translationY = with(density) { transform.offsetYDp.dp.toPx() }
        } else {
            // A completed knockout must never reveal the untransformed sprite again.
            alpha = if (!isAlive && playedKnockout) 0f else visibilityAlpha
            scaleX = visibilityScale
            scaleY = visibilityScale
        }
    }
}

@Composable
private fun coveredStatusIds(actor: CombatantState?, enemy: Boolean = false): Set<String> {
    if (actor == null || !actor.isAlive) return emptySet()
    val visible = visibleConditionArt(actor)
    val openingVisible = enemy && actor.hasVisibleOpening()
    return actor.statusEffects.filter {
        isConditionArtCovered(it.id, visible) ||
            (openingVisible && it.id == CrewBuildPrototype.OPENING_STATUS)
    }.map { it.id }.toSet()
}

@Composable
fun MultipartEnemyStatus(
    state: CombatState,
    ids: List<String>,
    enemies: List<Enemy>,
    activeId: String?,
    selectedIds: Set<String>,
    atbMeters: Map<String, Float>,
    accentColor: Color,
    modifier: Modifier = Modifier,
    chargesByActor: Map<String, List<EnemyChargeUi>> = emptyMap(),
    enemyAffinities: Map<String, List<KnownAffinityUi>> = emptyMap(),
    onEnemyTap: (String) -> Unit,
    onEnemyLongPress: (String) -> Unit
) {
    val titanCards = enemies.any { it.composite?.group == "titan_walker" }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ids.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach targets@{ id ->
                    val actor = state.combatants[id] ?: return@targets
                    val preparing = state.authored.preparations.values.any { it.sourceId == id }
                    EnemyStatusLabel(
                        name = encounterCombatantName(state, id) ?: actor.combatant.name,
                        currentHp = actor.hp,
                        maxHp = actor.combatant.stats.maxHp,
                        currentStability = actor.stability,
                        maxStability = actor.combatant.stats.stability,
                        breakTurns = actor.breakTurns,
                        atbProgress = atbMeters[id] ?: 0f,
                        isAlive = actor.isAlive,
                        isActive = id == activeId,
                        isSelected = id in selectedIds,
                        accentColor = accentColor,
                        barWidth = Dp.Unspecified,
                        charges = chargesByActor[id].orEmpty(),
                        affinities = enemyAffinities[id].orEmpty(),
                        phaseLabel = state.authored.phases[id],
                        tier = encounterLabelTier(enemies.firstOrNull { it.id == id.substringBefore('#') }),
                        modifier = Modifier.weight(1f).maestroTag("combat-linked-target-$id"),
                        compact = true,
                        preparing = preparing,
                        showSourceDiamond = preparing,
                        inlineAffinities = titanCards,
                        onClick = { onEnemyTap(id) },
                        onLongClick = { onEnemyLongPress(id) }
                    )
                }
            }
        }
    }
}

@Composable
fun EnemyStatusLabel(
    name: String,
    currentHp: Int,
    maxHp: Int,
    currentStability: Int,
    maxStability: Int,
    breakTurns: Int,
    atbProgress: Float,
    isAlive: Boolean,
    isActive: Boolean,
    isSelected: Boolean,
    accentColor: Color,
    barWidth: Dp,
    affinities: List<KnownAffinityUi> = emptyList(),
    tier: EnemyPresentationTier = EnemyPresentationTier.STANDARD,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    showAtb: Boolean = !compact,
    preparing: Boolean = false,
    showSourceDiamond: Boolean = false,
    inlineAffinities: Boolean = false,
    pack: Boolean = false,
    narrow: Boolean = false,
    charges: List<EnemyChargeUi> = emptyList(),
    phaseLabel: String? = null,
    impactDelayMs: Long = 85L,
    labelStability: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val baseAccent = accentColor.copy(alpha = 1f)
    val borderColor = when {
        preparing -> ThreatCoral
        isActive -> baseAccent
        isSelected -> CombatTargetGold
        else -> baseAccent.copy(alpha = 0.4f)
    }
    val isBroken = breakTurns > 0
    val visibleAffinities = remember(affinities, compact) {
        affinities.sortedBy {
            when (it.tier) {
                AffinityTier.WEAKNESS -> 0
                AffinityTier.VANTAGE -> 1
                AffinityTier.IMMUNE -> 2
                AffinityTier.RESIST -> 3
                AffinityTier.NEUTRAL -> 4
            }
        }.take(if (compact) 2 else 3)
    }
    val displayedStability = remember { Animatable(currentStability.toFloat()) }
    LaunchedEffect(currentStability, maxStability, breakTurns) {
        val target = if (isBroken) 0f else currentStability.toFloat()
        if (isBroken) {
            displayedStability.snapTo(0f)
        } else {
            val start = displayedStability.value
            val clampedTarget = target.coerceIn(0f, maxStability.toFloat())
            if (start != clampedTarget) {
                displayedStability.animateTo(
                    clampedTarget,
                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                )
            }
        }
    }
    val interactionModifier = if (onClick != null || onLongClick != null) {
        modifier.combinedClickable(
            enabled = isAlive,
            onClick = { onClick?.invoke() },
            onLongClick = { onLongClick?.invoke() }
        )
    } else {
        modifier
    }
    val barModifier = if (compact) Modifier.fillMaxWidth() else Modifier.width(barWidth)
    Surface(
        color = if (pack) Color(0xE50A1625) else Color(0xFF0C0F14).copy(alpha = if (isSelected) 0.72f else 0.5f),
        contentColor = Color.White,
        shape = RoundedCornerShape(if (pack) 9.dp else 14.dp),
        border = BorderStroke(if (preparing) 2.dp else 1.dp, borderColor),
        modifier = interactionModifier
            .semantics { if (preparing) stateDescription = "Preparing an action" }
            .maestroTag(if (isAlive) "combat-target-$name" else "combat-defeated-$name")
            .heightIn(min = if (pack) 0.dp else if (compact) 44.dp else if (affinities.isNotEmpty()) 112.dp else 96.dp)
            .alpha(if (isAlive) 1f else 0.45f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = if (narrow) 4.dp else 8.dp, vertical = if (compact) 4.dp else 6.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = barModifier,
                horizontalAlignment = Alignment.Start
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (showSourceDiamond) {
                        ThreatDiamond(Modifier.maestroTag("combat-source-diamond-$name"))
                        Spacer(Modifier.width(2.dp))
                    }
                    Box(Modifier.weight(1f)) {
                        com.example.starborn.ui.menu.ReadableEnemyName(titleCaseName(name),
                            modifier = Modifier.maestroTag("enemy-label-name-$name"),
                            baseSize = if (compact) 11 else 13)
                    }
                    if (pack) {
                        Text("$currentHp", color = Color(0xFFFFB8AC), fontSize = 11.sp, lineHeight = 14.sp,
                            fontWeight = FontWeight.Bold, maxLines = 1,
                            modifier = Modifier.padding(start = 3.dp).maestroTag("enemy-label-hp-$name")
                                .semantics { contentDescription = "HP $currentHp / $maxHp" })
                    }
                    if (inlineAffinities && !pack) {
                        // Reserve the space before discovery so the readout can't resize the sprite.
                        Box(Modifier.size(10.dp), contentAlignment = Alignment.Center) {
                            visibleAffinities.firstOrNull()?.takeIf { isAlive }?.let { affinity ->
                                ElementGlyph(
                                    element = affinity.element,
                                    tint = combatAffinityColor(affinity.tier),
                                    modifier = Modifier.fillMaxSize().semantics {
                                        contentDescription = visibleAffinities.joinToString { it.label }
                                    }
                                )
                            }
                        }
                    }
                }
                if (!compact) Spacer(modifier = Modifier.height(2.dp))
                if (!pack) Text(
                    text = if (narrow) "HP $currentHp/$maxHp" else "HP $currentHp / $maxHp",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = Color(0xFFD6E0E7),
                    modifier = Modifier.fillMaxWidth().maestroTag("enemy-label-hp-$name"),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatBar(
                current = currentHp,
                max = maxHp,
                color = Color(0xFFFF5252),
                background = Color.Black.copy(alpha = 0.5f),
                height = if (compact) 4.dp else 7.dp,
                impactDelayMs = impactDelayMs,
                modifier = barModifier
            )
            if (showAtb && !pack) AtbBar(
                progress = atbProgress,
                modifier = barModifier.height(3.dp),
                color = if (isActive) Color(0xFFFFD36E) else Color(0xFFFF9F43)
            )
            if (labelStability && isAlive) {
                Text(
                    text = if (isBroken) "Broken +25%" else "Stability $currentStability",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp, lineHeight = 14.sp
                    ),
                    color = if (isBroken) Color(0xFFFFAB91) else Color(0xFFD1C4E9),
                    modifier = barModifier
                )
            }
            // Keep the boss at the same scale when its phase marker appears.
            val phaseIconSize = if (inlineAffinities) 10.dp else 15.dp
            Row(
                modifier = if (tier == EnemyPresentationTier.BOSS) barModifier.heightIn(min = phaseIconSize) else barModifier,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (pack) {
                    AtbBar(atbProgress, Modifier.weight(1f).height(3.dp),
                        if (isActive) Color(0xFFFFD36E) else Color(0xFFFF9F43))
                    visibleAffinities.filter { isAlive }.forEach { affinity ->
                        ElementGlyph(affinity.element, tint = combatAffinityColor(affinity.tier),
                            modifier = Modifier.size(10.dp).semantics { contentDescription = affinity.label })
                    }
                }
                Icon(
                    imageVector = if (isBroken) Icons.Rounded.FlashOn else Icons.Rounded.Bolt,
                    contentDescription = if (isBroken) "Broken: takes 25% more direct damage" else "Stability (Stagger)",
                    tint = if (isBroken) Color(0xFFFF8A80) else Color(0xFFB39DDB).copy(alpha = 0.9f),
                    modifier = Modifier.size(if (compact) 8.dp else 12.dp)
                )
                StatBar(
                    current = displayedStability.value.roundToInt(),
                    max = maxStability,
                    color = if (isBroken) Color(0xFFE57373) else Color(0xFF7E57C2),
                    background = Color.Black.copy(alpha = 0.45f),
                    height = if (compact) 3.dp else 5.dp,
                    impactDelayMs = impactDelayMs,
                    modifier = Modifier.weight(1f)
                )
                EnemyTierBadge(tier, Modifier.size(if (compact) 10.dp else 13.dp))
                if (isAlive && phaseLabel != null) {
                    val phase = encounterPhase(phaseLabel)
                    Icon(
                        Icons.Rounded.Bolt,
                        contentDescription = listOfNotNull(phase.title, phase.consequence).joinToString(". "),
                        tint = Color(0xFFFFCA72),
                        modifier = Modifier.size(phaseIconSize).background(Color(0xFF42301C), RoundedCornerShape(4.dp))
                    )
                }
            }
            if (isAlive) charges.forEach { charge ->
                if (pack || narrow) {
                    Text("${charge.label}  ${charge.remaining}/${charge.capacity}",
                        color = Color(0xFF91DDED), fontSize = 11.sp, lineHeight = 14.sp,
                        modifier = barModifier.maestroTag("combat-charge-${charge.skillId}")
                            .semantics { contentDescription = "${charge.label}, ${charge.remaining} of ${charge.capacity} left" })
                } else EnemyChargeReadout(charge, modifier = barModifier, compact = true)
            }
            if (isAlive && !inlineAffinities) visibleAffinities.forEach { affinity ->
                Row(
                    modifier = barModifier,
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ElementGlyph(
                        element = affinity.element,
                        tint = combatElementColor(affinity.element),
                        modifier = Modifier.size(if (compact) 10.dp else 11.dp)
                    )
                    Text(
                        text = affinity.label,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.weight(1f),
                        color = combatAffinityColor(affinity.tier),
                        maxLines = if (compact) 2 else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun encounterLabelTier(enemy: Enemy?): EnemyPresentationTier =
    if (enemy?.authored?.linkedTo != null) EnemyPresentationTier.STANDARD else enemyPresentationTier(enemy?.tier)

private fun hitContactDelayForLogIndex(log: List<CombatLogEntry>, damageIndex: Int): Long {
    if (damageIndex <= 0 || damageIndex > log.size) return 85L
    val queued = log.subList(0, damageIndex)
        .lastOrNull { it is CombatLogEntry.ActionQueued } as? CombatLogEntry.ActionQueued
    val introMs = when (queued?.action) {
        is com.example.starborn.domain.combat.CombatAction.SkillUse,
        is com.example.starborn.domain.combat.CombatAction.ItemUse,
        is com.example.starborn.domain.combat.CombatAction.SnackUse -> 360L
        else -> 0L
    }
    return introMs + 85L
}

private fun hitQueuedSkillId(log: List<CombatLogEntry>, damageIndex: Int): String? {
    if (damageIndex <= 0 || damageIndex > log.size) return null
    val queued = log.subList(0, damageIndex)
        .lastOrNull { it is CombatLogEntry.ActionQueued } as? CombatLogEntry.ActionQueued
    return (queued?.action as? com.example.starborn.domain.combat.CombatAction.SkillUse)?.skillId
}

@Composable
fun rememberDamageFlash(
    targetId: String,
    log: List<CombatLogEntry>
): Float {
    val damageIndex = log.indexOfLast { entry ->
        entry is CombatLogEntry.Damage &&
            entry.targetId == targetId &&
            !(entry.amount == 0 && entry.element == "miss")
    }
    val lastIndex = remember { mutableStateOf(damageIndex) }
    val anim = remember { Animatable(0f) }
    LaunchedEffect(damageIndex) {
        if (damageIndex >= 0 && damageIndex > lastIndex.value) {
            lastIndex.value = damageIndex
            delay(hitContactDelayForLogIndex(log, damageIndex))
            anim.snapTo(1f)
            delay(36L)
            anim.animateTo(0f, animationSpec = tween(durationMillis = 165, easing = FastOutSlowInEasing))
        }
    }
    return anim.value
}

@Composable
fun rememberDamageShake(
    targetId: String,
    log: List<CombatLogEntry>
): Float {
    val lastHit = log.lastOrNull {
        it is CombatLogEntry.Damage &&
            it.targetId == targetId &&
            !(it.amount == 0 && it.element == "miss")
    } as? CombatLogEntry.Damage
    val damageIndex = log.indexOfLast {
        it is CombatLogEntry.Damage &&
            it.targetId == targetId &&
            !(it.amount == 0 && it.element == "miss")
    }
    val lastIndex = remember { mutableStateOf(damageIndex) }
    val anim = remember { Animatable(0f) }
    val direction = remember { mutableStateOf(1f) }
    val isCrit = lastHit?.critical == true
    val defended = (lastHit?.guardDamagePrevented ?: 0) > 0 || (lastHit?.braceDamagePrevented ?: 0) > 0
    LaunchedEffect(damageIndex) {
        if (damageIndex >= 0 && damageIndex > lastIndex.value) {
            lastIndex.value = damageIndex
            delay(hitContactDelayForLogIndex(log, damageIndex))
            direction.value = if (Random.nextBoolean()) 1f else -1f
            val peak = when {
                defended -> 0.42f
                isCrit -> 1.6f
                else -> 1f
            }
            anim.snapTo(peak)
            anim.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.38f, stiffness = Spring.StiffnessMedium)
            )
        }
    }
    return anim.value * direction.value
}

@Composable
fun rememberHitRecoil(
    targetId: String,
    log: List<CombatLogEntry>,
    directionSign: Float
): Float {
    val lastHit = log.lastOrNull { entry ->
        entry is CombatLogEntry.Damage &&
            entry.targetId == targetId &&
            !(entry.amount == 0 && entry.element == "miss")
    } as? CombatLogEntry.Damage
    val hitIndex = log.indexOfLast { entry ->
        entry is CombatLogEntry.Damage &&
            entry.targetId == targetId &&
            !(entry.amount == 0 && entry.element == "miss")
    }
    val lastIndex = remember { mutableStateOf(hitIndex) }
    val anim = remember { Animatable(0f) }
    val density = LocalDensity.current
    val critical = lastHit?.critical == true
    val defended = (lastHit?.guardDamagePrevented ?: 0) > 0 || (lastHit?.braceDamagePrevented ?: 0) > 0
    val baseDistance = if (critical) 24.dp else 14.dp
    val distance = if (defended) baseDistance * 0.45f else baseDistance
    LaunchedEffect(hitIndex) {
        if (hitIndex >= 0 && hitIndex > lastIndex.value) {
            lastIndex.value = hitIndex
            delay(hitContactDelayForLogIndex(log, hitIndex))
            val skillId = hitQueuedSkillId(log, hitIndex)
            if (skillId == "triple_burst" && !defended) {
                repeat(3) { burstIdx ->
                    if (burstIdx > 0) delay(35L)
                    anim.snapTo(1f - burstIdx * 0.08f)
                    anim.animateTo(0.28f, tween(70, easing = FastOutSlowInEasing))
                }
                anim.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow)
                )
            } else {
                anim.snapTo(1f)
                anim.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow)
                )
            }
        }
    }
    val distancePx = with(density) { distance.toPx() }
    return anim.value * distancePx * directionSign
}

@Composable
fun rememberHitPulse(
    targetId: String,
    log: List<CombatLogEntry>
): Float {
    val lastHit = log.lastOrNull { entry ->
        entry is CombatLogEntry.Damage &&
            entry.targetId == targetId &&
            !(entry.amount == 0 && entry.element == "miss")
    } as? CombatLogEntry.Damage
    val hitIndex = log.indexOfLast { entry ->
        entry is CombatLogEntry.Damage &&
            entry.targetId == targetId &&
            !(entry.amount == 0 && entry.element == "miss")
    }
    val lastIndex = remember { mutableStateOf(hitIndex) }
    val anim = remember { Animatable(0f) }
    val critical = lastHit?.critical == true
    LaunchedEffect(hitIndex) {
        if (hitIndex >= 0 && hitIndex > lastIndex.value) {
            lastIndex.value = hitIndex
            delay(hitContactDelayForLogIndex(log, hitIndex))
            anim.snapTo(if (critical) 1.8f else 1f)
            anim.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium)
            )
        }
    }
    return anim.value
}

private fun isLegacyShieldVisualStatus(id: String): Boolean =
    isShieldVisualStatus(id) && CombatConditionArt.forStatus(id) == null

fun isShieldVisualStatus(statusId: String): Boolean {
    val normalized = statusId.trim().lowercase(Locale.getDefault())
    return normalized == "invulnerable" ||
        normalized == "shield" ||
        normalized == "foundry_titan_barrier" ||
        normalized == "guard" ||
        normalized == "defend"
}

@Composable
fun EnemyShadow(
    modifier: Modifier = Modifier,
    widthFraction: Float = 0.62f,
    heightFraction: Float = 0.18f,
    liftFraction: Float = 0f,
    dropFraction: Float = 0f,
    alpha: Float = 0.35f
) {
    Canvas(modifier = modifier) {
        if (size.minDimension <= 0f) return@Canvas
        val shadowWidth = size.width * widthFraction
        val shadowHeight = size.height * heightFraction
        val topLeft = Offset(
            (size.width - shadowWidth) / 2f,
            size.height - shadowHeight - size.height * liftFraction + size.height * dropFraction
        )
        drawOval(
            color = Color.Black.copy(alpha = alpha * 0.45f),
            topLeft = topLeft,
            size = Size(shadowWidth, shadowHeight)
        )
        drawOval(
            color = Color.Black.copy(alpha = alpha),
            topLeft = topLeft + Offset(shadowWidth * 0.1f, shadowHeight * 0.12f),
            size = Size(shadowWidth * 0.8f, shadowHeight * 0.7f)
        )
    }
}

@Composable
fun SelectionRipple(
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    color: Color = TargetRippleColor
) {
    val rippleAnim = remember { Animatable(0f) }
    LaunchedEffect(isSelected) {
        if (isSelected) {
            rippleAnim.snapTo(0f)
            rippleAnim.animateTo(
                1f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
        } else {
            rippleAnim.snapTo(0f)
        }
    }
    val progress = rippleAnim.value
    if (progress <= 0f) return
    Canvas(modifier = modifier) {
        val minDimension = size.minDimension
        if (minDimension <= 0f) return@Canvas
        val t = progress.coerceIn(0f, 1f)
        val center = Offset(size.width / 2f, size.height * 0.82f)
        val radius = minDimension * (0.16f + 0.34f * t)
        val stroke = minDimension * (0.024f - 0.012f * t)
        val alpha = (1f - t).coerceIn(0f, 1f)
        drawCircle(
            color = color.copy(alpha = 0.65f * alpha),
            radius = radius,
            center = center,
            style = Stroke(width = stroke)
        )
        drawCircle(
            color = color.copy(alpha = 0.35f * alpha),
            radius = radius * 0.65f,
            center = center,
            style = Stroke(width = stroke * 0.6f)
        )
    }
}

@Composable
fun StatBar(
    current: Int,
    max: Int,
    color: Color,
    background: Color,
    height: Dp,
    modifier: Modifier = Modifier,
    impactDelayMs: Long = 85L
) {
    val targetRatio = (if (max <= 0) 0f else current.coerceAtLeast(0).coerceAtMost(max).toFloat() / max.toFloat()).coerceIn(0f, 1f)
    val liveAnim = remember { Animatable(targetRatio) }
    val ghostAnim = remember { Animatable(targetRatio) }
    LaunchedEffect(targetRatio) {
        if (targetRatio < liveAnim.value) {
            // Hold HP/Stability bar until attacker lunge/skill contact lands, then snap live bar & drain trauma ghost bar.
            delay(impactDelayMs.coerceAtLeast(0L))
            liveAnim.animateTo(targetRatio, animationSpec = tween(durationMillis = 95, easing = FastOutSlowInEasing))
            delay(95L)
            ghostAnim.animateTo(targetRatio, animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing))
        } else {
            ghostAnim.snapTo(targetRatio)
            liveAnim.animateTo(targetRatio, animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
        }
    }
    val clampedRatio = liveAnim.value.coerceIn(0f, 1f)
    val clampedGhost = ghostAnim.value.coerceIn(clampedRatio, 1f)
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(999.dp))
            .background(background)
    ) {
        if (clampedGhost > clampedRatio + 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(clampedGhost)
                    .align(Alignment.CenterStart)
                    .background(Color(0xFFFFD54F).copy(alpha = 0.82f))
            )
        }
        if (clampedRatio > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(clampedRatio)
                    .align(Alignment.CenterStart)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val corner = CornerRadius(size.height, size.height)
                    val bodyBrush = Brush.horizontalGradient(
                        colors = listOf(
                            color.copy(alpha = 0.6f),
                            color.copy(alpha = 0.85f),
                            color
                        )
                    )
                    drawRoundRect(
                        brush = bodyBrush,
                        size = size,
                        cornerRadius = corner
                    )
                    val tipWidth = size.width.coerceAtMost(size.height * 1.5f)
                    if (tipWidth > 0f) {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.35f),
                                    Color.White.copy(alpha = 0f)
                                )
                            ),
                            topLeft = Offset(size.width - tipWidth, 0f),
                            size = Size(tipWidth, size.height),
                            cornerRadius = corner
                        )
                    }
                }
            }
        }
    }
}
