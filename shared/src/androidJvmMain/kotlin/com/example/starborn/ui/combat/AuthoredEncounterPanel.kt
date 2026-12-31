package com.example.starborn.ui.combat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.domain.combat.CombatSide
import com.example.starborn.domain.combat.CombatState
import com.example.starborn.domain.model.Enemy
import com.example.starborn.feature.combat.presentation.EncounterPhaseUi
import com.example.starborn.feature.combat.presentation.EnemyChargeUi
import com.example.starborn.feature.combat.presentation.IncomingThreatUi
import com.example.starborn.feature.combat.presentation.encounterPhase
import com.example.starborn.feature.combat.presentation.WardenTiming
import com.example.starborn.feature.combat.presentation.resolveIncomingThreats

val ThreatCoral = Color(0xFFFF9C88)

fun hasAuthoredPreparation(state: CombatState?): Boolean = state?.outcome == null &&
    state?.authored?.preparations?.isNotEmpty() == true

/** Fits a preallocated message slot without changing the dimensions of the formation. */
@Composable
fun AuthoredEncounterPanel(
    state: CombatState?,
    enemies: List<Enemy>,
    onTarget: (String) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    canOfferCounter: (String, String) -> Boolean = { _, _ -> true },
    skillName: (String) -> String? = { null },
    warden: WardenTiming? = null
) {
    val threats = resolveIncomingThreats(state, enemies, canOfferCounter, skillName, warden)
    if (threats.isEmpty()) return
    BoxWithConstraints(modifier.fillMaxWidth().testTag("combat-authored-warnings")
        .semantics { liveRegion = LiveRegionMode.Polite }) {
        val width = maxWidth
        val groups = threats.chunked(if (compact) 1 else 2)
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            groups.forEach { group ->
                val groupWidth = if (compact && groups.size == 2) (width - 6.dp) / 2 else width
                Column(
                    Modifier.width(groupWidth),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    group.forEach { threat ->
                        EncounterThreatCard(threat, onTarget, slim = compact || threats.size > 1)
                    }
                }
            }
        }
    }
}

@Composable
fun AuthoredEncounterPanel(
    threats: List<IncomingThreatUi>,
    hintActors: Set<String>,
    focusedActor: String?,
    onTarget: (IncomingThreatUi) -> Unit,
    onInspect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (threats.isEmpty()) return
    BoxWithConstraints(modifier.fillMaxWidth().testTag("combat-authored-warnings")
        .semantics { liveRegion = LiveRegionMode.Polite }) {
        val cardWidth = when {
            threats.size == 1 -> maxWidth
            maxWidth >= 560.dp -> (maxWidth - 6.dp) / 2
            else -> (maxWidth - 22.dp).coerceAtLeast(0.dp)
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            threats.forEach { threat ->
                val focused = focusedActor == threat.actorId
                val hint = threat.shieldHint ?: threat.counterHint.takeIf { threat.actorId in hintActors }
                Surface(
                    Modifier.width(cardWidth).fillMaxHeight()
                        .combinedClickable(
                            onClickLabel = "Show interrupt hint",
                            onLongClickLabel = "Inspect ${threat.sourceName}",
                            onClick = { onTarget(threat) },
                            onLongClick = { onInspect(threat.sourceId) }
                        )
                        .testTag("combat-preparation-${threat.actorId}")
                        .semantics {
                            contentDescription = listOfNotNull(threat.targetLine, threat.actionLabel, hint).joinToString(". ")
                        },
                    color = Color(0xF2111B25),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, ThreatCoral.copy(alpha = if (focused) .85f else .55f))
                ) {
                    val compactWarning = cardWidth < 360.dp && hint != null
                    Column(
                        Modifier.padding(horizontal = if (compactWarning) 6.dp else 10.dp, vertical = 3.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically)
                    ) {
                        val title = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        val detail = MaterialTheme.typography.labelSmall
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (compactWarning) 2.dp else 4.dp)) {
                            ThreatDiamond()
                            val titleText = if (compactWarning || threat.shieldHint != null) threat.actionLabel else threat.sourceName
                            Text(titleText, Modifier.weight(1f, fill = false), color = ThreatCoral,
                                style = if (compactWarning) detail.copy(fontWeight = FontWeight.Bold, lineHeight = detail.fontSize * 1.18f) else title,
                                maxLines = if (compactWarning) 2 else 1, overflow = TextOverflow.Ellipsis)
                            Text("→", color = ThreatCoral, style = title)
                            ThreatDiamond()
                            // Measure short target names first so the move can use all remaining space.
                            val targetWidth = if (threat.ventIntel) Modifier.weight(1f, fill = false)
                                else Modifier.widthIn(max = cardWidth * .4f)
                            Text(threat.targetSummary, targetWidth, color = Color.White,
                                style = title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (threat.ventIntel) Text("· Vents scouted", color = Color(0xFFFFD48B), style = detail)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            if (compactWarning || threat.shieldHint != null) {
                                // Keep both Warden responses on their own lines inside the fixed slot.
                                val text = if (threat.shieldHint != null) hint.orEmpty()
                                    .replace(" · Tether first", "\nTether first") else hint.orEmpty()
                                Text(text, color = Color(0xFFF2E7CC),
                                    style = detail.copy(lineHeight = detail.fontSize * 1.18f),
                                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                            } else {
                                Text(
                                    threat.actionLabel, Modifier.weight(1f, fill = false), color = Color(0xFFF2DDD7),
                                    style = detail.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1, overflow = TextOverflow.Ellipsis
                                )
                                if (hint != null) {
                                    Text("·", color = ThreatCoral, style = detail)
                                    Text(
                                        hint, Modifier.widthIn(max = cardWidth * .64f), color = Color(0xFFCEDAE1),
                                        style = detail, maxLines = 1, overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ThreatDiamond(modifier: Modifier = Modifier) {
    Canvas(modifier.size(10.dp)) { drawThreatDiamond(center, 3.dp.toPx()) }
}

private fun DrawScope.drawThreatDiamond(center: Offset, radius: Float) {
    val diamond = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius, center.y)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius, center.y)
        close()
    }
    drawPath(diamond, ThreatCoral, style = Stroke(1.dp.toPx()))
    drawCircle(ThreatCoral, radius * .22f, center)
}

private fun DrawScope.drawThreatMarker(center: Offset, highlighted: Boolean) {
    val halfSize = 6.5.dp.toPx()
    drawRoundRect(
        color = if (highlighted) Color(0xFF653237) else Color(0xF5191017),
        topLeft = center - Offset(halfSize, halfSize),
        size = androidx.compose.ui.geometry.Size(halfSize * 2f, halfSize * 2f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx())
    )
    if (highlighted) drawCircle(ThreatCoral.copy(alpha = .20f), 8.dp.toPx(), center)
    drawThreatDiamond(center, 4.dp.toPx())
}

@Composable
fun EncounterThreatCard(
    threat: IncomingThreatUi,
    onTarget: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier,
    slim: Boolean = false,
    detailed: Boolean = false
) {
    val interactive = if (onTarget == null) modifier else modifier.clickable(
        onClickLabel = "Inspect ${threat.sourceName}"
    ) { onTarget(threat.sourceId) }
    Surface(
        interactive
            .testTag(if (detailed) "combat-detail-preparation-${threat.actorId}" else "combat-preparation-${threat.actorId}")
            .semantics { contentDescription = "${threat.actionLabel}. ${threat.targetLine}. ${threat.counterHint}." },
        color = Color(0xF2111B25),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, ThreatCoral.copy(alpha = .44f))
    ) {
        Column(
            Modifier.padding(horizontal = if (slim) 8.dp else 11.dp, vertical = if (slim) 2.dp else 5.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.GpsFixed, null, Modifier.size(if (slim) 12.dp else 15.dp), tint = ThreatCoral)
                Text(
                    threat.actionLabel, Modifier.weight(1f, fill = false), color = ThreatCoral,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = if (detailed) 2 else 1, overflow = TextOverflow.Ellipsis
                )
                if (slim) {
                    Text(
                        threat.targetLine, Modifier.weight(1f, fill = false), color = Color(0xFFE1EBF2),
                        style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                } else if (!detailed) {
                    Text("→", color = ThreatCoral, style = MaterialTheme.typography.labelMedium)
                    Text(threat.targetSummary, Modifier.widthIn(max = 120.dp), color = Color.White,
                        style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (detailed) {
                Text(threat.targetLine, color = Color.White, style = MaterialTheme.typography.labelMedium)
            }
            if (slim && threat.shieldHint != null) {
                val prefix = if (threat.ventIntel) "Vent intel · " else ""
                Text(prefix + threat.shieldHint.orEmpty(), color = Color(0xFFF2E7CC), style = MaterialTheme.typography.labelSmall)
            }
            if (!slim) {
                val detail = if (detailed || threat.counterHint.contains(threat.sourceName)) {
                    threat.counterHint
                } else "${threat.sourceName} · ${threat.counterHint}"
                Text(
                    detail, color = Color(0xFFCEDAE1), style = MaterialTheme.typography.labelSmall,
                    maxLines = if (detailed) 2 else 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Static silhouette change inside the existing sprite slot, also visible with motion disabled. */
fun androidx.compose.ui.graphics.GraphicsLayerScope.beastStance(state: CombatState?, id: String) {
    if (id != "the_beast" || state == null || id !in state.authored.phases ||
        state.combatants[id]?.isAlive != true) return
    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(.5f, 1f)
    scaleX *= 1.07f
    scaleY *= .84f
}

fun beastRecovery(state: CombatState): EncounterPhaseUi? {
    val beast = state.combatants["the_beast"] ?: return null
    if (!beast.isAlive || state.outcome != null || beast.statusEffects.none { it.id == "sector9_exposed" }) return null
    val title = if ("the_beast" in state.authored.phases) "Overextended Recovery" else "Post-Lunge Recovery"
    val hit = if (beast.breakTurns > 0) state.log.asReversed().firstOrNull {
        it is com.example.starborn.domain.combat.CombatLogEntry.Damage && it.targetId == "the_beast" && it.amount > 0
    } as? com.example.starborn.domain.combat.CombatLogEntry.Damage else null
    val source = state.combatants[hit?.sourceId]?.combatant?.name
    return EncounterPhaseUi(title, if (source != null) "$source · Stability broken" else "Strike now · Double Stability damage")
}

@Composable
fun AuthoredEncounterStatus(state: CombatState?, modifier: Modifier = Modifier) {
    if (state == null || state.outcome != null) return
    val phases = state.authored.phases.filterKeys { state.combatants[it]?.isAlive == true }
    val recovery = beastRecovery(state)
    if (phases.isEmpty() && recovery == null) return
    val cards = recovery?.let { listOf(it) } ?: phases.values.map(::encounterPhase)
    val region = modifier.fillMaxWidth().testTag("combat-authored-status")
        .semantics { liveRegion = LiveRegionMode.Polite }
    if (cards.size == 1) {
        // Measure the line against the remaining header width, including the pause control.
        Box(region, contentAlignment = Alignment.Center) {
            PhaseStatusCard(cards.single(), Modifier.widthIn(max = 320.dp))
        }
    } else {
        Row(region.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
            cards.forEach { PhaseStatusCard(it, Modifier.widthIn(max = 320.dp)) }
        }
    }
}

@Composable
fun PhaseStatusCard(phase: EncounterPhaseUi, modifier: Modifier = Modifier) {
    Surface(
        modifier,
        color = Color(0xF21D1A1C),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, EliteAmber.copy(alpha = .50f))
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Bolt, null, Modifier.size(18.dp), tint = EliteAmber)
            Column(Modifier.widthIn(max = 270.dp)) {
                val title = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold)
                val body = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 13.sp)
                Text(phase.title, color = EliteAmber, style = title)
                phase.consequence?.let {
                    Text(it, color = Color(0xFFE1EBF2), style = body)
                }
            }
        }
    }
}

@Composable
fun EnemyChargeReadout(charge: EnemyChargeUi, modifier: Modifier = Modifier, compact: Boolean = false) {
    val tint = Color(0xFF91DDED)
    Column(
        modifier.testTag("combat-charge-${charge.skillId}")
            .semantics(mergeDescendants = true) { contentDescription = "${charge.label}, ${charge.remaining} of ${charge.capacity} left" },
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(
            charge.label, color = tint, style = MaterialTheme.typography.labelSmall,
            maxLines = if (compact) 1 else 2, overflow = TextOverflow.Ellipsis
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (charge.capacity in 1..6) {
                Canvas(Modifier.size(width = (charge.capacity * 8 - 2).dp, height = 6.dp)) {
                    for (index in 0 until charge.capacity) {
                        val corner = Offset((index * 8).dp.toPx(), 0f)
                        val pipSize = androidx.compose.ui.geometry.Size(6.dp.toPx(), size.height)
                        val radius = androidx.compose.ui.geometry.CornerRadius(1.dp.toPx())
                        if (index < charge.remaining) drawRoundRect(tint, corner, pipSize, radius)
                        else drawRoundRect(tint.copy(alpha = .55f), corner, pipSize, radius, style = Stroke(1.dp.toPx()))
                    }
                }
            }
            Text("${charge.remaining}/${charge.capacity}", color = Color(0xFFE1EBF2), style = MaterialTheme.typography.labelSmall)
        }
    }
}

/** Static reticle corners identify the threatened portrait without changing its layout or scale. */
@Composable
fun AuthoredTargetMarker(state: CombatState?, id: String, modifier: Modifier = Modifier, highlighted: Boolean = false) {
    if (!hasAuthoredPreparation(state) || state?.combatants?.get(id)?.isAlive != true ||
        state.authored.preparations.values.none { id in it.targetIds }) return
    Canvas(modifier.testTag("combat-threat-target-$id").semantics { contentDescription = "Targeted attack preparing" }) {
        val inset = 2.dp.toPx(); val arm = size.minDimension * .20f; val stroke = 2.dp.toPx()
        for (right in listOf(false,true)) for (bottom in listOf(false,true)) {
            val x = if (right) size.width-inset else inset; val y = if (bottom) size.height-inset else inset
            drawLine(ThreatCoral, Offset(x,y), Offset(x+if(right) -arm else arm,y),stroke)
            drawLine(ThreatCoral, Offset(x,y), Offset(x,y+if(bottom) -arm else arm),stroke)
        }
        drawThreatMarker(Offset(size.width / 2, inset + 2.dp.toPx()), highlighted)
    }
}

/** Coral reticle ties the attacker on the battlefield to the warning card. */
@Composable
fun AuthoredSourceMarker(id: String, modifier: Modifier = Modifier, highlighted: Boolean = false) {
    Canvas(modifier.testTag("combat-threat-source-$id")
        .semantics { contentDescription = "Preparing an attack" }) {
        val stroke = 2.dp.toPx()
        val inset = 4.dp.toPx()
        val arm = size.minDimension * .18f
        for (right in listOf(false, true)) {
            val x = if (right) size.width - inset else inset
            val endX = x + if (right) -arm else arm
            drawLine(ThreatCoral, Offset(x, inset + arm), Offset(x, inset), stroke)
            drawLine(ThreatCoral, Offset(x, inset), Offset(endX, inset), stroke)
        }
        drawThreatMarker(Offset(size.width / 2, inset), highlighted)
    }
}

/** Unscaled target buttons keep a multipart sprite's controls readable on short phone screens. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LinkedEnemyTargets(state: CombatState, ids: List<String>, selected: Set<String>, onTarget: (String) -> Unit,
                       modifier: Modifier = Modifier) {
    FlowRow(modifier.fillMaxWidth().testTag("combat-linked-targets"),
        horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp),
        maxItemsInEachRow = 3) {
        ids.mapNotNull(state.combatants::get).filter { it.combatant.side == CombatSide.ENEMY }.forEach { actor ->
            val preparing = state.authored.preparations.values.any { it.sourceId == actor.combatant.id }
            Surface(Modifier.weight(1f).widthIn(min = 90.dp).heightIn(min = 44.dp)
                .clickable(enabled = actor.isAlive) { onTarget(actor.combatant.id) }
                .testTag("combat-linked-target-${actor.combatant.id}")
                .semantics { if (preparing) stateDescription = "Preparing an action" },
                color = if (actor.combatant.id in selected) Color(0xFF334938) else Color(0xDD0A1721),
                shape = RoundedCornerShape(6.dp), border = BorderStroke(if (preparing) 2.dp else 1.dp, when {
                preparing -> ThreatCoral
                    actor.isAlive -> Color(0xFF6C899C)
                    else -> Color(0xFF35424D)
                })) {
                Column(Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
                    Text(actor.combatant.name, color = if (actor.isAlive) Color.White else Color(0xFF9AA8AF),
                        style = MaterialTheme.typography.labelMedium)
                    Text(if (actor.isAlive) "${actor.hp} / ${actor.combatant.stats.maxHp} HP" else "Disabled",
                        color = Color(0xFFB7CDD9), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
