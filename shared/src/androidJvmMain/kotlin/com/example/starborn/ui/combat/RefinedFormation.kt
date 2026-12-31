package com.example.starborn.ui.combat

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.example.starborn.domain.combat.AuthoredEncounterRules
import com.example.starborn.domain.combat.CombatState
import com.example.starborn.domain.model.Enemy
import com.example.starborn.feature.combat.presentation.*
import com.example.starborn.feature.enemy.EnemyPresentationTier
import com.example.starborn.feature.enemy.enemyPresentationTier
import com.example.starborn.shared.combat.ElementGlyph
import com.example.starborn.shared.combat.LocalConditionFlashesDisabled
import com.example.starborn.shared.combat.LocalConditionMotionDisabled
import com.example.starborn.shared.combat.combatAffinityColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val gold = Color(0xFFFFD67B)
private val violet = Color(0xFFCCACFF)
private val cyan = Color(0xFF8BEAFF)
private val ink = Color(0xF20A1221)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RefinedFormation(
    state: CombatState, definitions: Map<String, Enemy>, selected: Set<String>,
    meters: Map<String, Float>, onTarget: (String) -> Unit, onInspect: (String) -> Unit,
    modifier: Modifier = Modifier, enabled: (String) -> Boolean = { true },
    onHover: ((String?) -> Unit)? = null,
    affinities: Map<String, List<KnownAffinityUi>> = emptyMap(),
    hitTag: (String) -> String = { "combat-enemy-$it" },
    targeting: Boolean = false,
    figure: @Composable (String, Enemy, Dp, Dp) -> Unit
) {
    val occupants = AuthoredEncounterRules.formationOccupants(state)
    val boss = definitions.values.firstOrNull { enemyPresentationTier(it.tier) == EnemyPresentationTier.BOSS }?.id
    val poses = remember(occupants, definitions) {
        occupants.mapIndexedNotNull { slot, id ->
            if (id == null) return@mapIndexedNotNull null
            val enemy = definitions[id] ?: return@mapIndexedNotNull null
            id to battlePose(enemy, slot, occupants.size, boss)
        }.sortedBy { it.second.depth }
    }
    BoxWithConstraints(modifier.testTag("combat-enemies"), contentAlignment = Alignment.Center) {
        val side = minOf(maxWidth, maxHeight).coerceAtLeast(1.dp)
        val enlarged = LocalDensity.current.fontScale > 1.14f
        val unit = side / 900
        Box(Modifier.size(side)) {
            val living = poses.filter { state.combatants[it.first]?.isAlive == true }
            val focus = selected.filterTo(mutableSetOf()) { state.combatants[it]?.isAlive == true }
                .ifEmpty { setOfNotNull(occupants.firstOrNull { state.combatants[it]?.isAlive == true }) }
            val phase = state.authored.phases.keys.any { definitions[it]?.id == boss }
            val aliveTypes = living.map { definitions.getValue(it.first).id }
            if (boss != null) BossBackdrop(boss, aliveTypes, phase, boss == "the_beast" && beastRecovery(state) != null)
            poses.filter { it.first in state.combatants }.forEach { (id, pose) ->
                key(id) {
                    val enemy = definitions.getValue(id)
                    val actorState = state.combatants[id]
                    val alive = actorState?.isAlive == true
                    val isPreparing = state.authored.preparations.values.any { it.sourceId == id }
                    val isBroken = (actorState?.breakTurns ?: 0) > 0
                    val w = unit * pose.width
                    val h = unit * pose.height
                    Box(Modifier.offset(unit * pose.x - w / 2, unit * pose.top).requiredSize(w, h)) {
                        if (alive && enemy.composite?.role.let { it == null || it == "core" }) {
                            GroundMark(
                                selected = id in focus && boss == null,
                                preparing = isPreparing && boss == null,
                                broken = isBroken && boss == null
                            )
                        }
                        figure(id, enemy, w, h)
                    }
                }
            }
            if (boss == "crucible_champion" && phase || boss == "compliance_avatar" && "directive_conductor" in aliveTypes) {
                Canvas(Modifier.fillMaxSize()) {
                    scale(size.width / 900f, pivot = Offset.Zero) {
                        if (boss == "crucible_champion") {
                            for (x in listOf(181f, 727f)) {
                                val p = Offset(x, 396f)
                                drawCircle(Brush.radialGradient(listOf(Color(0x9AFFC57A), Color.Transparent), p, 159f), 159f, p)
                            }
                        } else {
                            val link = Path().apply { moveTo(474f, 258f); quadraticTo(591f, 315f, 681f, 249f) }
                            drawPath(link, cyan.copy(.35f), style = Stroke(12f))
                            drawPath(link, cyan, style = Stroke(3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 9f))))
                        }
                    }
                }
            }
            // Paint the controls after every sprite, so even the back rank remains accessible.
            poses.filter { it.first in state.combatants }.forEach { (id, pose) ->
                key(id) {
                    val actor = state.combatants.getValue(id)
                    val enemy = definitions.getValue(id)
                    val linked = enemy.composite != null
                    if (actor.isAlive || linked) {
                        val name = encounterCombatantName(state, id) ?: enemy.name
                        val hp = actor.hp.coerceAtLeast(0)
                        val maxHp = actor.combatant.stats.maxHp.coerceAtLeast(1)
                        val tier = enemyPresentationTier(enemy.tier)
                        val main = tier == EnemyPresentationTier.BOSS
                        val atb = if (enemy.authored?.linkedTo != null) null else meters[id] ?: 0f
                        val description = if (!actor.isAlive) "$name disabled" else "$name, $hp of $maxHp HP" +
                            (atb?.let { ", ATB ${(it * 100).roundToInt()}%" } ?: "")
                        val interactive = actor.isAlive && enabled(id)
                        val preparing = state.authored.preparations.values.any { it.sourceId == id }
                        val source = remember { MutableInteractionSource() }
                        if (onHover != null) {
                            val hovering by source.collectIsHoveredAsState()
                            LaunchedEffect(hovering) { onHover(if (hovering) id else null) }
                        }
                        fun Modifier.target(tag: String) = testTag(tag)
                            .semantics {
                                contentDescription = description
                                this.selected = id in focus
                                if (preparing) stateDescription = "Preparing an action"
                            }
                            .hoverable(source, enabled = interactive)
                            .combinedClickable(interactionSource = source, indication = null, enabled = interactive,
                                onClick = { onTarget(id) }, onLongClick = { onInspect(id) })
                        val mw = when {
                            main -> maxOf(134.dp, unit * 652).coerceAtMost(side)
                            pose.label != null -> maxOf(unit * 264, 91.dp).coerceAtMost(side * .35f)
                            tier == EnemyPresentationTier.ELITE -> unit * 217
                            else -> unit * 190
                        }
                        val mh = when {
                            pose.label != null && (enlarged || mw < 84.dp) -> 46.dp
                            pose.label != null -> 34.dp
                            main -> 24.dp
                            else -> 18.dp
                        }
                        val touchHeight = if (linked) maxOf(mh, 45.dp) else mh
                        val top = (unit * pose.meterY - touchHeight / 2).coerceIn(0.dp, maxOf(0.dp, side - touchHeight))
                        val hit = pose.hit
                        Box(Modifier.offset(unit * (hit.x - hit.width / 2), unit * (hit.y - hit.height / 2))
                            .size(unit * hit.width, unit * hit.height).target(hitTag(id)),
                            contentAlignment = Alignment.BottomCenter) {
                            if (actor.breakTurns > 0 || targeting && id in selected && interactive) {
                                // A solo enemy's meter can extend into the bottom of its hit area.
                                // Lift only the label, keeping the touch target in place.
                                val hitBottom = unit * (hit.y + hit.height / 2)
                                val inset = if (occupants.size == 1 && pose.meterY > hit.y)
                                    (hitBottom - top + 2.dp).coerceAtLeast(0.dp) else 0.dp
                                Text(if (actor.breakTurns > 0) "Broken +25%" else "SELECTED TARGET",
                                    Modifier.padding(bottom = inset).background(ink, RoundedCornerShape(4.dp)).padding(horizontal = 5.dp, vertical = 2.dp),
                                    fontSize = 10.sp, lineHeight = 11.sp, fontWeight = FontWeight.Bold,
                                    color = if (actor.breakTurns > 0) Color(0xFFFFAB91) else gold)
                            }
                        }
                        val left = (unit * pose.meterX - mw / 2).coerceIn(0.dp, side - mw)
                        val accent = when {
                            preparing -> Color(0xFFFF957D)
                            id in focus || main -> gold
                            else -> Color(0xFF8390AA)
                        }
                        Box(Modifier.offset(left, top).requiredSize(mw, touchHeight)
                            .target(if (linked) "combat-linked-target-$id" else "combat-target-$name"), contentAlignment = Alignment.Center) {
                            val position = if (main && linked) Alignment.BottomCenter else Alignment.Center
                            Column(Modifier.align(position).fillMaxWidth().height(mh)
                                .background(ink, RoundedCornerShape(5.dp))
                                .border(1.dp, accent.copy(alpha = if (id in focus || preparing) .9f else .45f), RoundedCornerShape(5.dp))
                                .padding(horizontal = 4.dp), verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally) {
                                pose.label?.let {
                                    Text(if (actor.isAlive) it else "Disabled", color = if (preparing) accent else Color.White,
                                        fontWeight = FontWeight.Bold, fontSize = 10.sp, lineHeight = 11.sp,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        maxLines = if (mh > 36.dp) 2 else 1, overflow = TextOverflow.Ellipsis)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (pose.label == null && tier != EnemyPresentationTier.STANDARD) {
                                        EnemyTierBadge(tier, Modifier.size(if (main) 16.dp else 12.dp))
                                        Spacer(Modifier.width(2.dp))
                                    }
                                    val known = affinities[id].orEmpty()
                                    if (known.isNotEmpty() && id !in focus) {
                                        Box(Modifier.size(6.dp).background(cyan, RoundedCornerShape(3.dp))
                                            .semantics { contentDescription = known.joinToString { it.label } })
                                        Spacer(Modifier.width(3.dp))
                                    }
                                    val health by animateFloatAsState(hp.toFloat() / maxHp, label = "enemy health")
                                    MeterBeams(health, atb, enemy.authored?.phase?.hpBelow?.toFloat(),
                                        Modifier.weight(1f).height(if (main) 14.dp else 11.dp))
                                }
                            }
                            if (preparing) {
                                ThreatDiamond(Modifier.align(Alignment.TopStart).offset((-4).dp, (-2).dp)
                                    .testTag("combat-source-diamond-$name"))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MeterBeams(hp: Float, atb: Float?, phase: Float?, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        fun beam(y: Float, thickness: Float, value: Float, color: Color) {
            val from = Offset(0f, y)
            val to = Offset(w * value.coerceIn(0f, 1f), y)
            drawLine(Color(0xFF364155), from, Offset(w, y), thickness)
            drawLine(color.copy(.25f), from, to, thickness * 1.65f)
            drawLine(color, from, to, thickness)
        }
        val y = if (atb == null) h * .5f else h * .25f
        beam(y, h * .32f, hp, Color(0xFFFF7979))
        if (phase != null) drawLine(Color.White, Offset(w * phase, 0f), Offset(w * phase, h * .48f), 1.dp.toPx())
        if (atb != null) {
            beam(.77f * h, .2f * h, atb, if (atb >= .999f) gold else Color(0xFFFFB353))
            val p = Offset(w * atb.coerceIn(0f, 1f), .77f * h)
            if (atb > 0f) {
                val r = h * (if (atb >= .999f) .32f else .16f)
                drawCircle(Brush.radialGradient(listOf(gold, Color.Transparent), p, r * 3), r * 3, p)
                drawPath(Path().apply {
                    moveTo(p.x - r, p.y); lineTo(p.x, p.y - r); lineTo(p.x + r, p.y); lineTo(p.x, p.y + r); close()
                }, Color(0xFFFFF3BC))
            }
        }
    }
}

@Composable
private fun GroundMark(
    selected: Boolean,
    preparing: Boolean = false,
    broken: Boolean = false
) {
    val showRing = selected || preparing || broken
    val animate = showRing && !LocalConditionMotionDisabled.current && !LocalConditionFlashesDisabled.current
    val spinDeg = if (animate) {
        rememberInfiniteTransition(label = "reticle_spin").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(if (preparing) 4200 else 9600, easing = LinearEasing)),
            label = "reticle_deg"
        ).value
    } else 14f
    val breath = if (animate) {
        rememberInfiniteTransition(label = "reticle_breath").animateFloat(
            initialValue = 0.72f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(if (preparing) 640 else 1350, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "reticle_alpha"
        ).value
    } else 0.90f
    val ringColor = when {
        preparing -> Color(0xFFFF7676)
        broken -> violet
        else -> gold
    }

    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val base = Offset(w / 2, h * .915f)
        // Two-layer grounded contact shadow: broad ambient drop + tight dark core under feet/chassis.
        scale(1f, .19f, base) {
            drawCircle(
                Brush.radialGradient(
                    listOf(Color.Black.copy(0.68f), Color.Black.copy(0.28f), Color.Transparent),
                    base,
                    w * .52f
                ),
                w * .52f,
                base
            )
            drawCircle(
                Brush.radialGradient(
                    listOf(Color.Black.copy(0.92f), Color.Black.copy(0.50f), Color.Transparent),
                    base,
                    w * .31f
                ),
                w * .31f,
                base
            )
        }
        if (showRing) {
            val rx = w * .41f
            val ry = h * .048f
            val cx = w / 2f
            val cy = h * .935f
            val outerTL = Offset(cx - rx, cy - ry)
            val outerSize = Size(rx * 2f, ry * 2f)

            // Soft concentric glow halo
            drawOval(
                color = ringColor.copy(alpha = 0.16f * breath),
                topLeft = Offset(cx - rx * 1.07f, cy - ry * 1.18f),
                size = Size(rx * 2.14f, ry * 2.36f),
                style = Stroke(width = 6.dp.toPx())
            )
            // Four rotating segmented tactical arcs
            val strokeMain = Stroke(width = (if (selected) 2.2.dp else 1.8.dp).toPx(), cap = StrokeCap.Round)
            for (i in 0 until 4) {
                drawArc(
                    color = ringColor.copy(alpha = 0.92f * breath),
                    startAngle = (spinDeg + i * 90f) % 360f,
                    sweepAngle = 58f,
                    useCenter = false,
                    topLeft = outerTL,
                    size = outerSize,
                    style = strokeMain
                )
            }
            // Inner counter-rotating subtle arcs
            val innerTL = Offset(cx - rx * 0.78f, cy - ry * 0.78f)
            val innerSize = Size(rx * 1.56f, ry * 1.56f)
            val strokeInner = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round)
            for (i in 0 until 2) {
                drawArc(
                    color = ringColor.copy(alpha = 0.52f * breath),
                    startAngle = (360f - (spinDeg * 0.7f) % 360f + i * 180f) % 360f,
                    sweepAngle = 84f,
                    useCenter = false,
                    topLeft = innerTL,
                    size = innerSize,
                    style = strokeInner
                )
            }
            // Four cardinal tactical ticks
            val tickStroke = 1.6.dp.toPx()
            for (deg in listOf(0f, 90f, 180f, 270f)) {
                val a = (deg + spinDeg * 0.25f) * (PI.toFloat() / 180f)
                val c = cos(a)
                val s = sin(a)
                drawLine(
                    color = ringColor.copy(alpha = 0.88f * breath),
                    start = Offset(cx + c * rx * 0.86f, cy + s * ry * 0.86f),
                    end = Offset(cx + c * rx * 1.12f, cy + s * ry * 1.12f),
                    strokeWidth = tickStroke,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun BossBackdrop(boss: String, living: List<String>, phase: Boolean, recovery: Boolean) {
    Canvas(Modifier.fillMaxSize()) {
        scale(size.width / 900f, pivot = Offset.Zero) {
            fun light(center: Offset, r: Float, color: Color) {
                drawCircle(Brush.radialGradient(listOf(color, Color.Transparent), center, r), r, center)
            }
            fun halo(y: Float, r: Float, tint: Color) {
                val p = Offset(450f, y)
                light(p, r * 1.32f, Color(0x990C1034))
                light(p, r * 1.24f, tint.copy(.45f))
                for (radius in listOf(r, r * .956f, r * .9f)) {
                    drawCircle(tint.copy(.16f), radius, p, style = Stroke(11f))
                    drawCircle(tint.copy(.66f), radius, p, style = Stroke(2f))
                }
            }
            fun link(x: Float, y: Float, end: Offset, tint: Color) {
                val path = Path().apply { moveTo(x, y); quadraticTo((x + end.x) / 2f, y + 60, end.x, end.y) }
                drawPath(path, tint.copy(.36f), style = Stroke(13f))
                drawPath(path, tint, style = Stroke(4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 9f))))
            }
            when (boss) {
                "ascended_vale" -> halo(286f, 274f, violet)
                "ascended_god" -> {
                    halo(390f, 366f, if (phase) Color.White else violet)
                    if ("silence_voice_anchor" in living) link(118f, 303f, Offset(432f, 241f), violet)
                    if ("silence_memory_anchor" in living) link(778f, 302f, Offset(469f, 245f), violet)
                }
                "aethel_first_choir" -> {
                    halo(376f, 355f, cyan)
                    if (phase) halo(251f, 190f, cyan)
                    for (x in listOf(98f, 132f, 174f, 224f, 282f)) {
                        for (a in listOf(x, 900 - x)) drawLine(cyan.copy(if (phase) .8f else .36f),
                            Offset(a, 260 - x * .72f), Offset(a, 360 + x * .49f), 2f)
                    }
                    for (w in listOf(408f, 360f, 316f)) drawOval(cyan.copy(.75f),
                        Offset(450 - w, 758 - w * .12f), Size(w * 2, w * .24f), style = Stroke(2f))
                }
                "crucible_champion" -> if (phase) {
                    for (x in listOf(180f, 730f)) light(Offset(x, 390f), 220f, Color(0xDCFF8435))
                }
                "the_beast" -> if (recovery) light(Offset(450f, 456f), 466f, gold.copy(.6f))
                "titan_walker_boss" -> {
                    for (x in listOf(213f, 683f, 164f, 733f)) {
                        val top = x == 213f || x == 683f
                        val dx = (if (x < 450) 1f else -1f) * (if (top) 33 else -54)
                        drawLine(gold.copy(.75f), Offset(x, if (top) 94f else 612f),
                            Offset(x + dx, if (top) 202f else 438f), 3f)
                    }
                }
            }
        }
    }
}

@Composable
fun FocusedEnemyStats(
    state: CombatState, definitions: Map<String, Enemy>, id: String, meters: Map<String, Float>,
    charges: List<EnemyChargeUi>, affinities: List<KnownAffinityUi>, modifier: Modifier = Modifier,
    enemyIndex: Int = 0, enemyCount: Int = 1, showInspectHint: Boolean = false
) {
    val actor = state.combatants[id] ?: return
    val enemy = definitions[id] ?: return
    val name = encounterCombatantName(state, id) ?: enemy.name
    val large = LocalDensity.current.fontScale > 1.14f
    val owner = AuthoredEncounterRules.linkedOwner(id, definitions)
    val atb = ((meters[owner ?: id] ?: 0f).coerceIn(0f, 1f) * 100).roundToInt()
    val stats = actor.combatant.stats
    val shape = RoundedCornerShape(9.dp)
    val phase = state.authored.phases[id]?.let { encounterPhase(it).title }
    val reserves = enemy.authored?.reinforcements?.pool?.size ?: 0
    val parts = definitions.count { (key, part) -> part.authored?.linkedTo == enemy.id && state.combatants[key]?.isAlive == true }
    val wardenState = resolveWardenFieldVisualState(state, id)
    val detail = when {
        wardenState == WardenFieldVisualState.VENTS_DISCHARGED -> "Burst stopped"
        wardenState == WardenFieldVisualState.SHIELD_WEDGED -> "Weaker burst"
        wardenState == WardenFieldVisualState.SHIELD_GAP_OPEN -> "Gap open"
        actor.breakTurns > 0 -> "Broken · ${actor.breakTurns}"
        phase != null -> phase
        reserves > 0 -> "Reserves ${reserves - (state.authored.reservesUsed[id] ?: 0)}/$reserves"
        enemy.id == "the_iron_warden" -> wardenState?.statusLabel ?: "Riot shield raised"
        enemy.id == "ascended_god" -> "Anchors $parts/2"
        enemy.id == "titan_walker_boss" -> "Chassis · $parts systems"
        enemy.id == "compliance_avatar" -> if (state.combatants["directive_conductor"]?.isAlive == true) "Command link active" else "Link severed"
        enemy.id == "the_beast" -> beastRecovery(state)?.title ?: "Hunting"
        owner != null -> "Linked to ${definitions[owner]?.name}"
        else -> ""
    }
    Row(
        modifier
            .background(Brush.horizontalGradient(listOf(Color(0xF51A1E30), ink)), shape)
            .border(1.dp, gold.copy(.58f), shape)
            .drawWithContent {
                drawContent()
                val rimBrush = Brush.horizontalGradient(
                    0f to Color.Transparent,
                    0.28f to gold.copy(alpha = 0.42f),
                    0.5f to gold.copy(alpha = 0.78f),
                    0.72f to gold.copy(alpha = 0.42f),
                    1f to Color.Transparent
                )
                drawLine(rimBrush, Offset(6.dp.toPx(), 1.dp.toPx()), Offset(size.width - 6.dp.toPx(), 1.dp.toPx()), 1.4.dp.toPx())
                val inset = 3.dp.toPx()
                val len = 6.dp.toPx()
                val sw = 1.3.dp.toPx()
                val bc = gold.copy(alpha = 0.76f)
                drawLine(bc, Offset(inset, inset + len), Offset(inset, inset), sw)
                drawLine(bc, Offset(inset, inset), Offset(inset + len, inset), sw)
                drawLine(bc, Offset(size.width - inset - len, inset), Offset(size.width - inset, inset), sw)
                drawLine(bc, Offset(size.width - inset, inset), Offset(size.width - inset, inset + len), sw)
                drawLine(bc, Offset(inset, size.height - inset - len), Offset(inset, size.height - inset), sw)
                drawLine(bc, Offset(inset, size.height - inset), Offset(inset + len, size.height - inset), sw)
                drawLine(bc, Offset(size.width - inset - len, size.height - inset), Offset(size.width - inset, size.height - inset), sw)
                drawLine(bc, Offset(size.width - inset, size.height - inset), Offset(size.width - inset, size.height - inset - len), sw)
            }
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Canvas(Modifier.size(14.dp)) {
                val s = size.width
                for (x in listOf(0f, s)) for (y in listOf(0f, s)) {
                    drawLine(gold, Offset(x,y), Offset(x * .7f + .15f * s, y), 1.dp.toPx())
                    drawLine(gold, Offset(x,y), Offset(x, y * .7f + .15f * s), 1.dp.toPx())
                }
                drawCircle(gold, s * .19f, style = Stroke(1.dp.toPx()))
            }
            if (enemyCount > 1) {
                Text(
                    "${enemyIndex + 1}/$enemyCount",
                    color = Color.White.copy(alpha = 0.64f),
                    fontSize = if (large) 8.5.sp else 9.5.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    modifier = Modifier
                        .testTag("focused-enemy-count")
                        .semantics { contentDescription = "Enemy ${enemyIndex + 1} of $enemyCount" }
                )
            }
        }
        Column(Modifier.weight(1f)) {
            val title = if (enemy.id in setOf("ascended_vale", "ascended_god")) name.removePrefix("The ") else name
            Text(title, Modifier.testTag("enemy-label-name-$name"), color = gold, fontWeight = FontWeight.Bold,
                fontSize = if (large || title.length > 18) 12.sp else 14.sp, lineHeight = 14.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(Modifier.horizontalScroll(key(id) { rememberScrollState() }), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                charges.forEach { charge ->
                    Text("${charge.label} ${charge.remaining}/${charge.capacity}", Modifier.testTag("combat-charge-${charge.skillId}").semantics { contentDescription = "${charge.label}, ${charge.remaining} of ${charge.capacity} left" },
                        fontSize = 11.sp, lineHeight = 14.sp, color = cyan, fontWeight = FontWeight.Bold)
                }
                if (detail.isNotEmpty()) Text(detail, color = wardenState?.statusColor ?: Color.White,
                    fontSize = 11.sp, lineHeight = 14.sp, maxLines = 1)
                affinities.forEach { affinity ->
                    val tint = combatAffinityColor(affinity.tier)
                    Row(
                        modifier = Modifier
                            .background(tint.copy(alpha = 0.14f), RoundedCornerShape(4.dp))
                            .border(0.75.dp, tint.copy(alpha = 0.58f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                            .semantics { contentDescription = affinity.label },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        ElementGlyph(affinity.element, tint = tint, modifier = Modifier.size(9.dp))
                        Text(affinity.label, color = tint, fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (showInspectHint && enemyCount > 1 && charges.isEmpty() && detail.isEmpty() && affinities.isEmpty()) {
                    Text(
                        "Tap enemy to inspect",
                        color = Color.White.copy(alpha = 0.56f),
                        fontSize = if (large) 9.5.sp else 10.5.sp,
                        lineHeight = 13.sp,
                        maxLines = 1,
                        modifier = Modifier.testTag("focused-enemy-inspect-hint")
                    )
                }
            }
        }
        Column(Modifier.weight(1.1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("HP ${actor.hp}/${stats.maxHp}", Modifier.testTag("enemy-label-hp-$name"),
                    fontSize = if (large) 9.sp else 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFDBDA), maxLines = 1)
                Text("ATB $atb%", fontSize = if (large) 9.sp else 11.sp, lineHeight = 13.sp, color = gold, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Stability", fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.Bold, color = violet)
                Box(Modifier.weight(1f).height(3.dp).background(Color(0xFF3B334F))) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth((actor.stability.toFloat() / stats.stability.coerceAtLeast(1)).coerceIn(0f, 1f))
                        .background(violet))
                }
            }
        }
    }
}
