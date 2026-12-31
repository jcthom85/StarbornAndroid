package com.example.starborn.desktop.ui

import com.example.starborn.ui.combat.CombatActorCyan
import com.example.starborn.ui.combat.CombatTargetGold
import com.example.starborn.ui.combat.CombatTargetCorners
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.testTag
import kotlin.math.sin
import kotlin.math.cos
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import com.example.starborn.ui.combat.beastStance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.example.starborn.desktop.DesktopAppServices
import com.example.starborn.domain.combat.CombatClarity
import com.example.starborn.domain.combat.CombatantState
import com.example.starborn.feature.combat.viewmodel.AttackLungeStyle
import com.example.starborn.data.local.UserSettings
import com.example.starborn.shared.combat.CombatConditionArt
import com.example.starborn.shared.combat.CombatConditionOverlay
import com.example.starborn.shared.combat.EnemyOpeningCue
import com.example.starborn.shared.combat.FrequencyWaveformGlyph
import com.example.starborn.shared.combat.LocalConditionFlashesDisabled
import com.example.starborn.shared.combat.LocalConditionMotionDisabled
import com.example.starborn.shared.combat.LocalConditionTextureLoader
import com.example.starborn.shared.combat.combatStatusColor
import com.example.starborn.shared.combat.frequencyShiftColor

/** Sprites occupy the scene; status stays immediately below the corresponding target. */
@Composable
internal fun DesktopBattleFormation(
    members: List<CombatantState>, services: DesktopAppServices, modifier: Modifier,
    enemySide: Boolean, sprite: (String) -> String?, selectedId: String?,
    validTargets: Set<String>, targeting: Boolean, meters: Map<String, Float>,
    intents: Map<String, String>, feedback: Map<String, String>,
    cues: List<DesktopCombatCue>, lungeStyle: AttackLungeStyle,
    lungeActor: String?, lungeToken: Long, missActor: String?, missToken: Long,
    battleHeight: androidx.compose.ui.unit.Dp = 800.dp, opposingCount: Int = 0,
    choosingId: String? = null, executingId: String? = null,
    authoredState: com.example.starborn.domain.combat.CombatState? = null,
    definitions: Map<String, com.example.starborn.domain.model.Enemy> = emptyMap(),
    enemySize: (String) -> String = { "medium" },
    enemyWidth: (String) -> Float = { 1f },
    composite: (String) -> com.example.starborn.domain.model.CompositePart? = { null },
    activeKnockouts: Map<String, com.example.starborn.feature.combat.viewmodel.CombatFxEvent.Knockout> = emptyMap(),
    onHover: (String?) -> Unit = {},
    onSelect: (String) -> Unit
) {
    val settings by services.userSettingsStore.settings.collectAsState(initial = UserSettings())
    val occupants = if (enemySide && authoredState != null)
        com.example.starborn.domain.combat.AuthoredEncounterRules.formationOccupants(authoredState)
        else members.map { it.combatant.id }
    val slotShapes = remember(enemySide, authoredState?.authored?.formationCapacity) {
        occupants.map { id -> FormationMember(id.orEmpty(), id?.let(enemySize) ?: "medium", id?.let(enemyWidth) ?: 1f) }
    }
    BoxWithConstraints(modifier) {
        if (enemySide && authoredState != null && definitions.isNotEmpty()) {
            com.example.starborn.ui.combat.RefinedFormation(
                authoredState, definitions, setOfNotNull(selectedId), meters, onSelect, onSelect,
                Modifier.fillMaxSize(), enabled = { !targeting || it in validTargets }, onHover = onHover,
                hitTag = { "combat-figure-$it" }, targeting = targeting
            ) { id, _, width, height ->
                val member = authoredState.combatants.getValue(id)
                DesktopBattleFigure(member, sprite(id), services, true, selectedId == id,
                    id in validTargets, targeting, meters[id], intents[id], feedback[id], height, width,
                    if (lungeActor == id) lungeToken else 0L, if (missActor == id) missToken else 0L,
                    cues.filter { it.targetId == id }, lungeStyle, settings, onHover = {}, onClick = {},
                    actionState = null, showStatus = false, authoredState = authoredState,
                    activeKnockout = activeKnockouts[id], staged = true)
            }
        } else {
            val parts = members.associate { it.combatant.id to composite(it.combatant.id) }
            val isComposite = enemySide && parts.isNotEmpty() && parts.values.all { it != null } &&
                parts.values.map { it?.group }.distinct().size == 1
            val targetRows = (members.size + 2) / 3
            val hud = if (!isComposite) 0f else if (targetRows <= 1) 64f else 112f
            val orderedCompositeIds = remember(members, parts) {
                members.sortedWith(
                    compareBy<CombatantState>(
                        { parts[it.combatant.id]?.offsetX ?: 0f },
                        { parts[it.combatant.id]?.offsetY ?: 0f }
                    )
                ).map { it.combatant.id }
            }
            if (isComposite) Box(Modifier.fillMaxWidth().align(Alignment.TopCenter).zIndex(10f)) {
                com.example.starborn.ui.combat.LinkedEnemyTargets(
                    authoredState ?: com.example.starborn.domain.combat.CombatState(emptyList(), 0, members.associateBy { it.combatant.id }),
                    orderedCompositeIds, setOfNotNull(selectedId), onSelect)
            }
            val placements = if (isComposite) {
                val layouts = parts.values.filterNotNull()
                val silence = layouts.any { it.group == "vale_silence" }
                val titan = layouts.any { it.group == "titan_walker" }
                val extentX = layouts.maxOf { kotlin.math.abs(it.offsetX) + it.widthScale / 2f }.coerceAtLeast(.5f) * 2
                val extentY = layouts.maxOf { kotlin.math.abs(it.offsetY) + it.heightScale / 2f }.coerceAtLeast(.5f) * 2
                val fitScale = if (silence) .98f else .90f
                val unit = minOf(maxWidth.value / extentX, (maxHeight.value - hud).coerceAtLeast(1f) / extentY) * fitScale
                members.map { member ->
                    val part = requireNotNull(parts[member.combatant.id])
                    FormationPlacement(member.combatant.id,
                        maxWidth.value / 2 + unit * (part.offsetX - part.widthScale / 2),
                        (if (titan) hud - 8f + unit * extentY / 2 else hud + (maxHeight.value - hud) / 2) +
                            unit * (part.offsetY - part.heightScale / 2),
                        unit * part.widthScale, unit * part.heightScale, 0f)
                }
            } else planBattleFormation(
                occupants.mapIndexed { slot, id -> slotShapes.getOrElse(slot) { FormationMember("") }
                    .copy(id = id ?: "__formation_vacancy_$slot") },
                maxWidth.value, maxHeight.value, enemySide)
            placements.forEach { placement ->
                val member = members.firstOrNull { it.combatant.id == placement.id } ?: return@forEach
                val id = member.combatant.id
                val partZ = if (isComposite) (parts[id]?.z ?: 0).toFloat() else 0f
                key(id) {
                    Box(Modifier.offset(x = placement.x.dp, y = placement.y.dp).width(placement.width.dp).zIndex(partZ)) {
                        DesktopBattleFigure(member, sprite(id), services, enemySide,
                            selectedId == id, id in validTargets, targeting, meters[id], intents[id], feedback[id],
                            placement.spriteHeight.dp, placement.width.dp,
                            if (lungeActor == id) lungeToken else 0L, if (missActor == id) missToken else 0L,
                            cues = cues.filter { it.targetId == id }, lungeStyle = lungeStyle, settings = settings,
                            onHover = onHover, onClick = { onSelect(id) },
                            showStatus = !isComposite, authoredState = authoredState,
                            activeKnockout = activeKnockouts[id],
                            actionState = if (enemySide) null else combatActionState(member.isAlive, id == executingId, id == choosingId, (meters[id] ?: 0f) >= .999f))
                    }
                }
            }
        }
        if (enemySide && !targeting) {
            com.example.starborn.ui.combat.WardenHoldInsert(
                authoredState, wide = true,
                modifier = Modifier.align(Alignment.TopStart).padding(4.dp)
                    .width(minOf(260.dp, maxWidth * .40f, maxHeight * .54f))
            ) { path -> rememberDesktopAssetPainter(path, services.assetProvider) as? DesktopBitmapPainter }
        }

    }
}

@Composable
private fun DesktopBattleFigure(
    state: CombatantState, sprite: String?, services: DesktopAppServices, enemySide: Boolean,
    selected: Boolean, validTarget: Boolean, targeting: Boolean, meter: Float?, intent: String?,
    feedback: String?, figureHeight: androidx.compose.ui.unit.Dp, cardWidth: androidx.compose.ui.unit.Dp, lungeToken: Long, missToken: Long,
    cues: List<DesktopCombatCue>, lungeStyle: AttackLungeStyle, settings: UserSettings,
    onHover: (String?) -> Unit, onClick: () -> Unit, actionState: String?, showStatus: Boolean = true,
    authoredState: com.example.starborn.domain.combat.CombatState? = null,
    staged: Boolean = false,
    activeKnockout: com.example.starborn.feature.combat.viewmodel.CombatFxEvent.Knockout? = null
) {
    val motion = remember { Animatable(0f) }
    val recoil = remember { Animatable(0f) }
    val feedbackRise = remember { Animatable(0f) }
    val hp by animateFloatAsState(state.hp.toFloat() / state.combatant.stats.maxHp.coerceAtLeast(1), tween(350))
    val readiness = (meter ?: 0f).coerceIn(0f, 1f)
    val direction = if (enemySide) 1f else -1f
    var previousHp by remember(state.combatant.id) { mutableIntStateOf(state.hp) }
    val idle = rememberInfiniteTransition(label = "combat idle")
    val wave by idle.animateFloat(0f, 6.28318f, infiniteRepeatable(tween(3000, easing = LinearEasing)), label = "breathing")
    val phase = (state.combatant.id.hashCode() % 100) / 100f * 6.28318f
    val breath = sin(wave + phase)
    val legacyShielded = state.statusEffects.any {
        it.id.lowercase() in setOf("invulnerable", "shield", "guard", "defend", "foundry_titan_barrier") &&
            CombatConditionArt.forStatus(it.id) == null
    }
    val knockoutProgress = remember(activeKnockout) { Animatable(0f) }
    LaunchedEffect(activeKnockout) {
        if (activeKnockout != null) {
            knockoutProgress.snapTo(0f)
            knockoutProgress.animateTo(
                1f,
                tween(activeKnockout.durationMs.toInt().coerceAtLeast(200), easing = LinearEasing)
            )
        } else {
            knockoutProgress.snapTo(0f)
        }
    }
    val koTransform = if (activeKnockout != null) {
        com.example.starborn.shared.combat.knockoutSpriteTransform(
            tier = activeKnockout.tier,
            progress = knockoutProgress.value,
            suppressScreenshake = settings.disableScreenshake
        )
    } else null
    val lifeAlpha by animateFloatAsState(
        if (state.isAlive || activeKnockout != null) 1f else if (enemySide) 0f else .65f,
        tween(420),
        label = "knockout"
    )
    val isBroken = enemySide && state.isAlive && state.breakTurns > 0
    val displayedStability = remember(state.combatant.id) { Animatable(state.stability.toFloat()) }
    LaunchedEffect(state.stability, state.breakTurns) {
        if (isBroken) displayedStability.snapTo(0f)
        else displayedStability.animateTo(state.stability.toFloat(), tween(420, easing = FastOutSlowInEasing))
    }
    val hitFlash = remember(state.combatant.id) { Animatable(0f) }
    LaunchedEffect(lungeToken) {
        if (lungeToken > 0) {
            val distance = when (lungeStyle) {
                AttackLungeStyle.MELEE -> 24f
                AttackLungeStyle.RANGED -> -10f
                AttackLungeStyle.CAST -> 12f
                AttackLungeStyle.BUFF -> -12f
                AttackLungeStyle.ITEM, AttackLungeStyle.SNACK -> -8f
                else -> 14f
            }
            motion.animateTo(distance * direction, tween(95, easing = FastOutSlowInEasing))
            motion.animateTo(0f, tween(210, easing = FastOutSlowInEasing))
        }
    }
    LaunchedEffect(missToken) {
        if (missToken > 0) { recoil.animateTo(-18f * direction, tween(120)); recoil.animateTo(0f, tween(220)) }
    }
    LaunchedEffect(state.hp) {
        val damaged = state.hp < previousHp
        previousHp = state.hp
        if (damaged) {
            val log = authoredState?.log.orEmpty()
            val dmgIdx = log.indexOfLast {
                it is com.example.starborn.domain.combat.CombatLogEntry.Damage &&
                    it.targetId == state.combatant.id &&
                    !(it.amount == 0 && it.element == "miss")
            }
            val hitEntry = if (dmgIdx >= 0) log[dmgIdx] as? com.example.starborn.domain.combat.CombatLogEntry.Damage else null
            val queued = if (dmgIdx > 0) {
                log.subList(0, dmgIdx).lastOrNull { it is com.example.starborn.domain.combat.CombatLogEntry.ActionQueued }
                    as? com.example.starborn.domain.combat.CombatLogEntry.ActionQueued
            } else null
            val introMs = when (queued?.action) {
                is com.example.starborn.domain.combat.CombatAction.SkillUse,
                is com.example.starborn.domain.combat.CombatAction.ItemUse,
                is com.example.starborn.domain.combat.CombatAction.SnackUse -> 360L
                else -> 0L
            }
            val defended = (hitEntry?.guardDamagePrevented ?: 0) > 0 || (hitEntry?.braceDamagePrevented ?: 0) > 0
            val burstSalvo = (queued?.action as? com.example.starborn.domain.combat.CombatAction.SkillUse)?.skillId == "triple_burst" && !defended
            kotlinx.coroutines.delay(introMs + 85L)
            if (!settings.disableFlashes) {
                launch {
                    hitFlash.snapTo(if (defended) 0.55f else 1f)
                    kotlinx.coroutines.delay(36L)
                    hitFlash.animateTo(0f, tween(160, easing = FastOutSlowInEasing))
                }
            }
            if (!settings.disableScreenshake) {
                val recoilAmp = if (defended) -5.5f * direction else -12f * direction
                recoil.snapTo(0f)
                if (burstSalvo) {
                    repeat(3) { burstIdx ->
                        if (burstIdx > 0) kotlinx.coroutines.delay(35L)
                        recoil.animateTo(recoilAmp * (1f - burstIdx * 0.08f), tween(45, easing = FastOutSlowInEasing))
                        recoil.animateTo(recoilAmp * 0.25f, tween(60, easing = FastOutSlowInEasing))
                    }
                    recoil.animateTo(0f, tween(140, easing = FastOutSlowInEasing))
                } else {
                    recoil.animateTo(recoilAmp, tween(65, easing = FastOutSlowInEasing))
                    recoil.animateTo(0f, tween(150, easing = FastOutSlowInEasing))
                }
            }
        }
    }
    LaunchedEffect(feedback) { feedbackRise.snapTo(0f); if (feedback != null) feedbackRise.animateTo(-18f, tween(850)) }
    val activeCrew = actionState == "ACTING" || actionState == "CHOOSING"
    val targetLocked = selected && state.isAlive && (enemySide || targeting && validTarget)
    val accent = when {
        targetLocked -> CombatTargetGold
        activeCrew -> CombatActorCyan
        targeting && validTarget -> Color(0xFF63E6FF)
        else -> Color(0xFF425566)
    }
    val figureNotice: @Composable () -> Unit = {
        val ringFreqStatus = if (enemySide) {
            state.statusEffects.firstOrNull { frequencyShiftColor(it.id) != null }
        } else null
        val wardenVisualState = if (enemySide) {
            com.example.starborn.ui.combat.resolveWardenFieldVisualState(authoredState, state.combatant.id)
        } else null
        val notice: Pair<String, Color>? = when {
            state.isAlive && enemySide && !staged && state.breakTurns > 0 -> "STABILITY BROKEN" to Color(0xFFFF8A80)
            wardenVisualState != null -> wardenVisualState.statusLabel to wardenVisualState.statusColor
            intent != null -> intent to Color(0xFFFFBB55)
            ringFreqStatus != null -> (CombatClarity.ringStatusLabel(ringFreqStatus.id) ?: ringFreqStatus.id) to (frequencyShiftColor(ringFreqStatus.id) ?: Color(0xFFFFBB55))
            enemySide && state.statusEffects.any { CombatClarity.ringStatusLabel(it.id) != null } -> {
                val s = state.statusEffects.first { CombatClarity.ringStatusLabel(it.id) != null }
                (CombatClarity.ringStatusLabel(s.id) ?: s.id) to combatStatusColor(s.id)
            }
            state.weaponCharge != null -> "Charging ${state.weaponCharge?.remainingTurns}" to Color(0xFFFFE066)
            state.statusEffects.isNotEmpty() -> {
                val primary = state.statusEffects.first()
                val extra = state.statusEffects.size + state.buffs.size - 1
                val label = "${CombatClarity.statusName(primary.id)} ${primary.remainingTurns}t" + if (extra > 0) " (+$extra)" else ""
                label to combatStatusColor(primary.id)
            }
            state.buffs.isNotEmpty() -> {
                val primary = state.buffs.first()
                val extra = state.buffs.size - 1
                val label = CombatClarity.compactBuffLabel(primary) + if (extra > 0) " (+$extra)" else ""
                label to if (primary.effect.value >= 0) Color(0xFF7FE8A8) else Color(0xFFFF8A80)
            }
            else -> null
        }
        notice?.let { (text, color) ->
            Row(
                modifier = if (staged) Modifier.background(Color(0xEE0A1322), RoundedCornerShape(4.dp)).padding(3.dp) else Modifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (ringFreqStatus != null && intent == null && !(enemySide && state.breakTurns > 0)) {
                    FrequencyWaveformGlyph(
                        statusId = ringFreqStatus.id,
                        color = color,
                        modifier = Modifier.size(width = 12.dp, height = 10.dp)
                    )
                }
                Text(text, color = color, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    val status: @Composable () -> Unit = {
        val mint = Color(0xFF7FF1D8)
        val shape = RoundedCornerShape(6.dp)
        val card = if (enemySide) Modifier else Modifier
            .background(Brush.verticalGradient(listOf(
                if (activeCrew) Color(0xFF154843) else Color(0xFF1D3048), Color(0xFA081020)
            )), shape)
            .border(1.dp, if (activeCrew) mint else Color(0xFF42556D), shape)
            .padding(horizontal = 6.dp, vertical = 3.dp)
        Column(Modifier.fillMaxWidth().padding(horizontal = 3.dp).then(card),
            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.Top),
            horizontalAlignment = Alignment.CenterHorizontally) {
            if (enemySide) com.example.starborn.ui.menu.ReadableEnemyName(state.combatant.name, baseSize = 11)
            else Text(state.combatant.name + if (state.isAlive) "" else " · KO",
                color = if (activeCrew) mint else Color.White, fontSize = 12.sp, lineHeight = 13.sp,
                fontWeight = FontWeight.Bold, maxLines = 1)
            LinearProgressIndicator(progress = { readiness }, modifier = Modifier.fillMaxWidth().height(3.dp),
                color = if (!enemySide && readiness >= .999f) Color(0xFFFFD36E) else Color(0xFF54B8FF), trackColor = Color(0xCC070B12))
            if (!enemySide) Text("${state.hp} / ${state.combatant.stats.maxHp}", color = Color.White,
                fontSize = 10.sp, lineHeight = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            LinearProgressIndicator(progress = { hp.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(3.dp),
                color = when {
                    enemySide || hp < .25f -> Color(0xFFFF7275)
                    hp <= .5f -> Color(0xFFFFD36E)
                    else -> mint
                }, trackColor = Color(0xCC070B12))
            if (enemySide && state.combatant.id == "faulted_loader" && state.isAlive) {
                Text(if (isBroken) "Broken +25%" else "Stability ${state.stability}",
                    fontSize = 11.sp, color = if (isBroken) Color(0xFFFFAB91) else Color(0xFFD1C4E9))
            }
            if (enemySide) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (isBroken) Icons.Rounded.FlashOn else Icons.Rounded.Bolt,
                    contentDescription = if (isBroken) "Broken: takes 25% more direct damage" else "Stability (Stagger)",
                    tint = if (isBroken) Color(0xFFFF8A80) else Color(0xFFB39DDB).copy(alpha = .9f), modifier = Modifier.size(12.dp))
                LinearProgressIndicator(progress = { displayedStability.value.div(state.combatant.stats.stability.coerceAtLeast(1)).coerceIn(0f, 1f) },
                    modifier = Modifier.weight(1f).height(5.dp), color = if (isBroken) Color(0xFFE57373) else Color(0xFF7E57C2), trackColor = Color(0xCC070B12))
            }
            if (!enemySide && state.momentum > 0) Row(Modifier.fillMaxWidth().height(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(3) { index -> Box(Modifier.weight(1f).fillMaxHeight().background(if (state.momentum > index) Color(0xFF63E6FF) else Color.White.copy(alpha = .12f))) }
            }
            if (state.linkProtected) Text("LINK", color = mint, fontWeight = FontWeight.Bold,
                fontSize = 10.sp, lineHeight = 11.sp, maxLines = 1)
            figureNotice()
            val focusLabel = when {
                targeting && targetLocked && validTarget ->
                    if (cardWidth < 92.dp * androidx.compose.ui.platform.LocalDensity.current.fontScale) "SELECTED" else "SELECTED TARGET"
                !targeting || activeCrew -> actionState
                else -> null
            }
            focusLabel?.let { Text(it, color = accent, fontWeight = FontWeight.Bold,
                fontSize = 10.sp, lineHeight = 11.sp, maxLines = 1) }
        }
    }
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    LaunchedEffect(isHovered) {
        onHover(if (isHovered) state.combatant.id else null)
    }

    Column(if (staged) Modifier.width(cardWidth) else Modifier.width(cardWidth).testTag("combat-figure-${state.combatant.id}").desktopPointerHover(!targeting || validTarget)
        .hoverable(interactionSource)
        .clickable(interactionSource = interactionSource, indication = null, enabled = !targeting || validTarget, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally) {
        val spritePainter = rememberCombatSpritePainter(sprite, services.assetProvider)
        val intrinsic = spritePainter.intrinsicSize
        val aspect = if (intrinsic.width.isFinite() && intrinsic.height.isFinite() && intrinsic.height > 0f) intrinsic.width / intrinsic.height else 1f
        val visibleWidth = minOf(cardWidth, figureHeight * aspect)
        val visibleHeight = minOf(figureHeight, cardWidth / aspect.coerceAtLeast(.1f))
        Box(Modifier.fillMaxWidth().height(figureHeight).testTag("combat-sprite-${state.combatant.id}"), contentAlignment = Alignment.BottomCenter) {
            val isReady = !enemySide && state.isAlive && readiness >= 0.999f
            if (isReady) {
                DesktopReadyAura(modifier = Modifier.fillMaxWidth().height(figureHeight))
            }
            Canvas(Modifier.align(Alignment.BottomCenter).width(visibleWidth).height(visibleHeight)) {
                drawOval(Color.Black.copy(alpha = .40f * lifeAlpha), Offset(size.width * .2f, size.height * .9f), androidx.compose.ui.geometry.Size(size.width * .6f, size.height * .08f))
                if (state.isAlive && (activeCrew || isHovered || targeting && validTarget)) {
                    val ringColor = if (activeCrew || isHovered && !targetLocked) CombatActorCyan else accent
                    val ringWidth = minOf(size.width * .76f, size.height * .9f)
                    val ringAlpha = when {
                        activeCrew -> .95f
                        targeting && targetLocked -> .92f
                        else -> .38f
                    }
                    val ringStroke = if (targeting && targetLocked) 2.6.dp.toPx() else 2.dp.toPx()
                    drawOval(ringColor.copy(alpha = ringAlpha),
                        Offset((size.width - ringWidth) / 2, size.height * .86f),
                        androidx.compose.ui.geometry.Size(ringWidth, size.height * .12f), style = Stroke(ringStroke))
                }
            }
            Box(
                Modifier.align(Alignment.BottomCenter).width(visibleWidth).height(visibleHeight).graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                    val daze = sin(wave * 2f + phase)
                    val animate = state.isAlive && !settings.disableScreenshake
                    translationX = koTransform?.offsetXDp?.dp?.toPx() ?: 0f
                    translationY = motion.value + recoil.value + (koTransform?.offsetYDp?.dp?.toPx() ?: 0f) + when {
                        animate && isBroken -> 6f + daze * 3.5f
                        animate -> breath * (if (hp < .25f) 2.8f else 1.5f)
                        else -> 0f
                    }
                    rotationZ = if (isBroken && animate) breath * 4.2f else 0f
                    scaleX = (if (isBroken) 1f + if (animate) .015f * daze else 0f
                        else 1f + if (animate) breath * .006f else 0f) * (koTransform?.scaleX ?: 1f)
                    scaleY = (if (isBroken) .96f - (if (animate) .01f * daze else 0f) else scaleX) * (koTransform?.scaleY ?: 1f)
                    beastStance(authoredState, state.combatant.id)
                    alpha = lifeAlpha * (koTransform?.alpha ?: 1f) * if (targeting && !validTarget && !activeCrew) .45f else 1f
                }) {
                Image(
                    spritePainter,
                    state.combatant.name + if (!enemySide && !state.isAlive) ", knocked out" else "",
                    Modifier.matchParentSize(),
                    alignment = if (staged) Alignment.Center else Alignment.BottomCenter,
                    contentScale = ContentScale.Fit,
                    colorFilter = if (hitFlash.value > 0.02f && !settings.disableFlashes) {
                        ColorFilter.tint(Color.White.copy(alpha = (0.76f * hitFlash.value).coerceIn(0f, 0.85f)), BlendMode.SrcAtop)
                    } else null
                )
                if (isBroken) com.example.starborn.shared.combat.StabilityBrokenField(
                    Modifier.matchParentSize().testTag("combat-broken-field-${state.combatant.id}"), flashesDisabled = settings.disableFlashes)
            }
            if (!staged && targetLocked) CombatTargetCorners(Modifier.align(Alignment.BottomCenter).width(visibleWidth).height(visibleHeight))
            CompositionLocalProvider(
                LocalConditionFlashesDisabled provides settings.disableFlashes,
                LocalConditionMotionDisabled provides settings.disableScreenshake,
                LocalConditionTextureLoader provides { path ->
                    rememberDesktopAssetPainter(path, services.assetProvider, Color.Transparent)
                        .takeIf { it is DesktopBitmapPainter }
                }
            ) {
                CombatConditionOverlay(
                    actor = state,
                    log = authoredState?.log.orEmpty(),
                    modifier = Modifier.align(Alignment.BottomCenter).width(visibleWidth).height(visibleHeight),
                    face = !enemySide
                )
                if (enemySide) {
                    EnemyOpeningCue(
                        enemy = state,
                        followUpId = null,
                        modifier = Modifier.align(Alignment.BottomCenter).width(visibleWidth).height(visibleHeight)
                    )
                    com.example.starborn.ui.combat.WardenBattlefieldOverlay(
                        state = authoredState,
                        combatantId = state.combatant.id,
                        reducedMotion = settings.disableScreenshake || settings.disableFlashes,
                        modifier = Modifier.align(Alignment.BottomCenter).width(visibleWidth).height(visibleHeight)
                    )
                }
            }
            if (activeKnockout != null) {
                com.example.starborn.shared.combat.EnemyKnockoutOverlay(
                    fxKey = activeKnockout,
                    tier = activeKnockout.tier,
                    theme = com.example.starborn.shared.combat.bossDeathThemeFor(
                        enemyId = activeKnockout.enemyId,
                        element = activeKnockout.element,
                        tags = activeKnockout.tags
                    ),
                    durationMs = activeKnockout.durationMs,
                    suppressFlashes = settings.disableFlashes,
                    suppressScreenshake = settings.disableScreenshake,
                    modifier = Modifier.align(Alignment.BottomCenter).width(visibleWidth).height(visibleHeight).zIndex(20f)
                )
            }
            if (legacyShielded && state.isAlive) Canvas(Modifier.align(Alignment.Center).size(figureHeight)) {
                val center = Offset(size.width / 2, size.height / 2)
                val radius = size.minDimension * .47f
                val shield = Color(0xFF7FE6FF).copy(alpha = if (settings.disableFlashes) .22f else .3f + .12f * breath)
                drawCircle(shield.copy(alpha = .08f), radius, center)
                repeat(6) { index ->
                    val a = index * Math.PI / 3; val b = (index + 1) * Math.PI / 3
                    drawLine(shield, center + Offset(cos(a).toFloat(), sin(a).toFloat()) * radius,
                        center + Offset(cos(b).toFloat(), sin(b).toFloat()) * radius, 2.dp.toPx())
                }
            }
            val activeTelegraphSkill = if (!enemySide && state.isAlive) {
                cues.firstOrNull { it.kind == DesktopCueKind.TELEGRAPH }?.label
                    ?: authoredState?.authored?.preparations?.values
                        ?.firstOrNull { state.combatant.id in it.targetIds }
                        ?.skillId?.replace('_', ' ')
            } else null
            if (activeTelegraphSkill != null) {
                DesktopTargetedWarningBadge(
                    skillName = activeTelegraphSkill,
                    flashesDisabled = settings.disableFlashes,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .width(visibleWidth.coerceAtLeast(72.dp))
                        .height(visibleHeight.coerceAtLeast(72.dp))
                        .zIndex(12f)
                )
            }
            cues.forEach { cue -> key(cue.token) { DesktopCombatHit(cue, settings.disableFlashes, Modifier.fillMaxSize()) } }
            cues.forEach { cue ->
                key(cue.token) {
                    if (cue.kind == DesktopCueKind.HIT || cue.kind == DesktopCueKind.HEAL) {
                        if (cue.kind == DesktopCueKind.HIT || settings.showDamageNumbers) {
                            DesktopDamageBubble(cue, Modifier.align(Alignment.Center), showDamageNumbers = settings.showDamageNumbers)
                        }
                    } else if (cue.kind == DesktopCueKind.BREAK || (!enemySide && cue.kind == DesktopCueKind.TELEGRAPH)) {
                        // Break uses its shared badge; party telegraphs use DesktopTargetedWarningBadge.
                    } else {
                        Surface(
                            modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp),
                            color = Color(0xF007111A),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(cue.label, Modifier.padding(horizontal = 6.dp, vertical = 3.dp), color = cue.color, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
            if (staged && state.isAlive) Box(Modifier.align(Alignment.BottomCenter)) { figureNotice() }
            feedback?.let { label ->
                Surface(Modifier.align(Alignment.BottomCenter).graphicsLayer { translationY = feedbackRise.value },
                    shape = RoundedCornerShape(8.dp), color = Color(0xEE07111A)) {
                    Text(label, Modifier.padding(8.dp), color = if (label.startsWith("+")) Color(0xFF80E7A0) else Color(0xFFFFBB55),
                        style = MaterialTheme.typography.titleMedium)
                }
            }
            com.example.starborn.ui.combat.AuthoredTargetMarker(authoredState, state.combatant.id,
                Modifier.align(Alignment.Center).size(figureHeight))
        }
        if (showStatus) status()
    }
}
