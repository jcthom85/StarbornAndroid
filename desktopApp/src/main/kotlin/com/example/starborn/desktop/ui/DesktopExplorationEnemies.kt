package com.example.starborn.desktop.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.starborn.data.local.UserSettings
import com.example.starborn.desktop.DesktopAppServices
import com.example.starborn.feature.enemy.*
import com.example.starborn.feature.exploration.viewmodel.ExplorationUiState
import com.example.starborn.ui.combat.BossGold
import com.example.starborn.ui.combat.EliteAmber
import kotlin.math.abs
import kotlin.math.sin

private val DesktopNameplateReserveHeight = 30.dp

private data class DesktopEnemySlot(val centerFraction: Float, val row: Int)

private val DESKTOP_ENEMY_SLOTS = listOf(
    DesktopEnemySlot(0.26f, row = 0),
    DesktopEnemySlot(0.74f, row = 0),
    DesktopEnemySlot(0.18f, row = 1),
    DesktopEnemySlot(0.50f, row = 1),
    DesktopEnemySlot(0.82f, row = 1)
)

/** Render the same authored party/sprite/composite data Android uses in the room. */
@Composable
internal fun DesktopExplorationEnemyStage(
    services: DesktopAppServices,
    ui: ExplorationUiState,
    layout: PortraitBackdropLayout,
    blocked: Boolean
) {
    if (ui.visualEnemyParties.isEmpty()) return
    val density = LocalDensity.current
    val settings by services.userSettingsStore.settings.collectAsState(initial = UserSettings())
    val reduceMotion = settings.disableScreenshake || settings.disableFlashes
    val width = with(density) { layout.center.width.toDp() }
    val height = with(density) { layout.center.height.toDp() }
    val hasRoomEntities = ui.npcs.isNotEmpty() || ui.groundItems.isNotEmpty() || ui.canReturnToHub
    val hasSoloBoss = ui.visualEnemyParties.size == 1 && ui.visualEnemyParties.first().enemies.any {
        enemyPresentationTier(ui.enemyTiers[it]) == EnemyPresentationTier.BOSS
    }
    val stageHeight = if (hasSoloBoss) {
        minOf(420.dp, height * .54f).coerceAtLeast(240.dp)
    } else {
        minOf(360.dp, height * if (hasRoomEntities) .45f else .50f).coerceAtLeast(210.dp)
    }

    BoxWithConstraints(
        Modifier
            .offset(
                x = with(density) { layout.center.left.toDp() },
                y = with(density) { layout.center.bottom.toDp() } - stageHeight - 64.dp
            )
            .width(width)
            .height(stageHeight)
            .testTag("exploration-enemies")
    ) {
        val orderedParties = remember(ui.visualEnemyParties) {
            ui.visualEnemyParties.sortedWith(compareBy({ it.leavingTo != null }, { it.id }))
        }
        val soloBossParty = orderedParties.singleOrNull()?.takeIf { party ->
            party.enemies.any { enemyPresentationTier(ui.enemyTiers[it]) == EnemyPresentationTier.BOSS }
        }
        val singlePartyCentered = orderedParties.size == 1
        val placements = orderedParties.mapIndexed { index, party ->
            val slot = if (party == soloBossParty || singlePartyCentered) {
                DesktopEnemySlot(0.5f, row = 0)
            } else {
                DESKTOP_ENEMY_SLOTS[index % DESKTOP_ENEMY_SLOTS.size]
            }
            Triple(party, slot, index)
        }
        val rowFactorSums = placements
            .groupBy { it.second.row }
            .values
            .map { entries ->
                entries.sumOf { (party, _, _) ->
                    explorationEnemyClusterWidthFactor(party.enemies.size).toDouble()
                }.toFloat()
            }
        val maxSingleFactor = placements.maxOfOrNull { (party, _, _) ->
            explorationEnemyClusterWidthFactor(party.enemies.size)
        } ?: 1f
        val highestTierPresent = placements.maxOfOrNull { (party, _, _) ->
            party.enemies.maxOfOrNull { enemyPresentationTier(ui.enemyTiers[it]) } ?: EnemyPresentationTier.STANDARD
        } ?: EnemyPresentationTier.STANDARD

        val baseMemberSize = explorationEnemyMemberSizeDp(
            stageWidthDp = width.value,
            partyCount = placements.size,
            isSoloBoss = false,
            leadTier = highestTierPresent,
            hasRoomEntities = hasRoomEntities,
            availableHeightDp = stageHeight.value,
            rowClusterWidthFactorSums = rowFactorSums,
            maxSingleClusterWidthFactor = maxSingleFactor
        ).dp
        val largeBossSize = if (soloBossParty != null) {
            explorationEnemyMemberSizeDp(
                stageWidthDp = width.value,
                partyCount = 1,
                isSoloBoss = true,
                soloBossMemberCount = soloBossParty.enemies.size,
                leadTier = EnemyPresentationTier.BOSS,
                hasRoomEntities = hasRoomEntities,
                availableHeightDp = stageHeight.value
            ).dp
        } else {
            baseMemberSize
        }
        val laneRise = (baseMemberSize * 0.60f).coerceAtLeast(76.dp)

        val resolvedXByPartyId = remember(placements, width, baseMemberSize, largeBossSize, soloBossParty) {
            val map = mutableMapOf<String, Dp>()
            placements.groupBy { it.second.row }.values.forEach { rowEntries ->
                val widths = rowEntries.map { (party, _, _) ->
                    val sz = if (party == soloBossParty) largeBossSize else baseMemberSize
                    explorationEnemyClusterWidthDp(party.enemies.size, sz.value, isSoloBoss = party == soloBossParty)
                }
                val centers = rowEntries.map { (_, slot, _) -> slot.centerFraction }
                val offsets = resolveRowHorizontalOffsets(
                    widths = widths,
                    centerFractions = centers,
                    stageWidthDp = width.value,
                    edgePaddingDp = 6f,
                    minGapDp = 10f
                )
                rowEntries.forEachIndexed { idx, (party, _, _) ->
                    map[party.id] = offsets[idx].dp
                }
            }
            map
        }

        val renderPlacements = placements.sortedWith(
            compareBy<Triple<com.example.starborn.feature.exploration.viewmodel.VisualEnemyParty, DesktopEnemySlot, Int>> { (party, _, _) ->
                if (party.enteringFrom != null || party.leavingTo != null) 0 else 1
            }.thenBy { (_, slot, _) -> -slot.row }
                .thenBy { (_, _, idx) -> idx }
        )

        renderPlacements.forEach { (party, slot, idx) ->
            key(ui.currentRoom?.id, party.id) {
                val soloBoss = party == soloBossParty
                val count = party.enemies.size.coerceAtLeast(1)
                val overlap = explorationEnemyOverlapFraction(count)
                val members = if (soloBoss) {
                    party.enemies.sortedByDescending {
                        enemyPresentationTier(ui.enemyTiers[it]) == EnemyPresentationTier.BOSS
                    }
                } else {
                    party.enemies
                }
                val memberSize = if (soloBoss) largeBossSize else baseMemberSize
                val clusterWidth = explorationEnemyClusterWidthDp(count, memberSize.value, isSoloBoss = soloBoss).dp
                val xOffset = resolvedXByPartyId[party.id] ?: ((width - clusterWidth) / 2f).coerceAtLeast(0.dp)
                val yOffset = -laneRise * slot.row

                val arrival = remember { Animatable(0f) }
                LaunchedEffect(party.enteringFrom, party.leavingTo, reduceMotion) {
                    arrival.snapTo(0f)
                    arrival.animateTo(1f, tween(if (reduceMotion) 180 else 450))
                }
                val transitionActive = party.enteringFrom != null || party.leavingTo != null
                val partyAggression = ui.enemyAggression?.takeUnless { blocked }?.takeIf { agg ->
                    matchesAggressionParty(party.id, agg.partyId)
                }
                val rawUrgency = partyAggression?.let { agg ->
                    val total = agg.totalMs.coerceAtLeast(1L).toFloat()
                    (1f - agg.remainingMs.toFloat() / total).coerceIn(0f, 1f)
                } ?: 0f
                val aggressionUrgency by animateFloatAsState(
                    targetValue = rawUrgency,
                    animationSpec = tween(durationMillis = if (reduceMotion) 0 else 250, easing = LinearEasing),
                    label = "desktopPartyAggroUrgency-${party.id}"
                )
                val wave = if (reduceMotion || transitionActive) {
                    0f
                } else {
                    val transition = rememberInfiniteTransition(label = "room enemies-${party.id}")
                    val w by transition.animateFloat(
                        initialValue = 0f,
                        targetValue = 6.28318f,
                        animationSpec = infiniteRepeatable(
                            tween(if (partyAggression != null) 2200 else 3600, easing = LinearEasing)
                        ),
                        label = "breathing"
                    )
                    w
                }
                val aggroPulse = if ((party.isAggressive || aggressionUrgency > 0f) && !transitionActive && !reduceMotion) {
                    val pulseTransition = rememberInfiniteTransition(label = "desktopAggroPulse-${party.id}")
                    val p by pulseTransition.animateFloat(
                        initialValue = 0.52f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            tween(if (aggressionUrgency > 0.6f) 340 else 720, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "desktopAggroPulseAlpha"
                    )
                    p
                } else {
                    1f
                }
                val direction = party.leavingTo ?: party.enteringFrom
                val distance = if (party.leavingTo != null) arrival.value else 1f - arrival.value
                val aggroSwell = if (reduceMotion) 1f else 1f + aggressionUrgency * 0.08f
                val clusterZ = if (transitionActive) 0f else (16 - idx - slot.row * 4).toFloat()

                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = xOffset, y = yOffset)
                        .zIndex(clusterZ)
                        .width(clusterWidth)
                        .height(memberSize + DesktopNameplateReserveHeight)
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(0.5f, 1f)
                            scaleX = aggroSwell
                            scaleY = aggroSwell
                            alpha = if (party.leavingTo != null) 1f - arrival.value else arrival.value
                            translationX = when (direction?.lowercase()) {
                                "west" -> -distance * 90.dp.toPx()
                                "east" -> distance * 90.dp.toPx()
                                else -> 0f
                            }
                            translationY = when (direction?.lowercase()) {
                                "north" -> -distance * 60.dp.toPx()
                                "south" -> distance * 60.dp.toPx()
                                else -> 0f
                            }
                        }
                ) {
                    val spreadFactor = (1f - overlap).coerceIn(0.42f, 0.72f)
                    members.forEachIndexed { index, enemyId ->
                        val icon = ui.enemyIcons[enemyId]
                        val tier = enemyPresentationTier(ui.enemyTiers[enemyId])
                        val tierScale = explorationEnemySpriteScale(tier)
                        val standeeSize = if (soloBoss && index > 0) memberSize * 0.52f else memberSize
                        val step = (index + 1) / 2
                        val isLeft = index % 2 == 1
                        val memberOffsetX = when {
                            soloBoss && index == 0 -> 0.dp
                            soloBoss -> memberSize * (if (isLeft) 0.36f else -0.36f) * step
                            count == 2 -> memberSize * (if (index == 0) -0.20f else 0.24f)
                            index == 0 -> 0.dp
                            else -> memberSize * (if (isLeft) -0.34f else 0.34f) * (spreadFactor / 0.64f) * step
                        }
                        val memberOffsetY = when {
                            soloBoss || index == 0 -> 0.dp
                            count == 2 -> (-10).dp
                            else -> (-12).dp * step
                        }
                        val memberScale = when {
                            soloBoss || index == 0 -> 1f
                            count == 2 -> 0.86f
                            else -> (1f - 0.12f * step).coerceAtLeast(0.76f)
                        }
                        val phase = (abs("${party.id}-$enemyId-$index".hashCode()) % 100) / 100f * 6.28318f
                        val bobWave = if (reduceMotion || transitionActive) 0f else sin(wave + phase)
                        val shadowRingColor = when {
                            aggressionUrgency > 0f && index == 0 -> lerpColor(Color(0xFFF59E0B), Color(0xFFEF4444), aggressionUrgency)
                                .copy(alpha = (0.45f + 0.50f * aggressionUrgency) * aggroPulse)
                            party.isAggressive && index == 0 -> Color(0xFFEF4444).copy(alpha = 0.50f * aggroPulse)
                            tier == EnemyPresentationTier.BOSS -> BossGold.copy(alpha = 0.50f)
                            else -> null
                        }
                        val displayName = icon?.displayName?.takeIf { it.isNotBlank() } ?: services.contentName(enemyId)

                        Box(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .offset(x = memberOffsetX, y = memberOffsetY - DesktopNameplateReserveHeight + 2.dp)
                                .size(standeeSize)
                                .zIndex(if (soloBoss) index.toFloat() else (count - index).toFloat())
                                .graphicsLayer {
                                    transformOrigin = TransformOrigin(0.5f, 1f)
                                    scaleX = memberScale
                                    scaleY = memberScale
                                }
                                .explorationFeedback(!blocked && party.leavingTo == null, Color(0xFFFF8A80))
                                .clickable(enabled = !blocked && party.leavingTo == null) {
                                    services.exploration.engageEnemy(enemyId)
                                }
                                .semantics { contentDescription = "Engage $displayName" },
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            if (!transitionActive) {
                                Canvas(
                                    Modifier
                                        .align(Alignment.BottomCenter)
                                        .offset(y = 3.dp)
                                        .width(standeeSize * 0.78f)
                                        .height(maxOf(16.dp, standeeSize * 0.15f))
                                ) {
                                    drawOval(
                                        color = Color.Black.copy(alpha = 0.24f),
                                        topLeft = Offset.Zero,
                                        size = size
                                    )
                                    drawOval(
                                        color = Color.Black.copy(alpha = 0.54f),
                                        topLeft = Offset(size.width * 0.10f, size.height * 0.16f),
                                        size = Size(size.width * 0.80f, size.height * 0.64f)
                                    )
                                    if (shadowRingColor != null) {
                                        drawOval(
                                            color = shadowRingColor.copy(alpha = (shadowRingColor.alpha * 0.35f).coerceIn(0f, 1f)),
                                            topLeft = Offset(size.width * 0.01f, size.height * 0.02f),
                                            size = Size(size.width * 0.98f, size.height * 0.96f),
                                            style = Stroke(width = size.height * 0.24f)
                                        )
                                        drawOval(
                                            color = shadowRingColor,
                                            topLeft = Offset(size.width * 0.03f, size.height * 0.06f),
                                            size = Size(size.width * 0.94f, size.height * 0.88f),
                                            style = Stroke(width = size.height * 0.13f)
                                        )
                                    }
                                }
                            }
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .padding(start = 3.dp, end = 3.dp, top = 4.dp, bottom = 3.dp)
                                    .graphicsLayer {
                                        transformOrigin = TransformOrigin(0.5f, 1f)
                                        scaleX = tierScale * (1f + 0.015f * bobWave)
                                        scaleY = tierScale * (1f + 0.015f * bobWave)
                                        translationY = bobWave * 1.8.dp.toPx()
                                    },
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                val composite = icon?.composite
                                if (composite != null && composite.parts.isNotEmpty()) {
                                    val minX = composite.parts.minOf { (it.offsetX + composite.groupOffsetX) - it.widthScale / 2f }
                                    val maxX = composite.parts.maxOf { (it.offsetX + composite.groupOffsetX) + it.widthScale / 2f }
                                    val minY = composite.parts.minOf { (it.offsetY + composite.groupOffsetY) - it.heightScale / 2f }
                                    val maxY = composite.parts.maxOf { (it.offsetY + composite.groupOffsetY) + it.heightScale / 2f }
                                    val spanX = (maxX - minX).coerceAtLeast(0.1f)
                                    val spanY = (maxY - minY).coerceAtLeast(0.1f)
                                    val baseUnit = minOf(standeeSize / (spanX * 1.08f), standeeSize / (spanY * 1.08f))
                                    val centerX = (minX + maxX) / 2f
                                    val centerY = (minY + maxY) / 2f
                                    val bottomShiftY = ((standeeSize - baseUnit * spanY) / 2f).coerceAtLeast(0.dp)
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        composite.parts.sortedBy { it.z }.forEach { part ->
                                            Image(
                                                rememberDesktopAssetPainter(part.spritePath, services.assetProvider),
                                                null,
                                                Modifier
                                                    .offset(
                                                        x = baseUnit * (part.offsetX + composite.groupOffsetX - centerX),
                                                        y = baseUnit * (part.offsetY + composite.groupOffsetY - centerY) + bottomShiftY
                                                    )
                                                    .size(baseUnit * part.widthScale, baseUnit * part.heightScale)
                                                    .zIndex(part.z),
                                                contentScale = ContentScale.Fit
                                            )
                                        }
                                    }
                                } else {
                                    Image(
                                        rememberDesktopAssetPainter(
                                            icon?.spritePath ?: services.enemyDefinitions[enemyId]?.portrait,
                                            services.assetProvider
                                        ),
                                        null,
                                        Modifier.fillMaxSize(),
                                        alignment = Alignment.BottomCenter,
                                        contentScale = ContentScale.Fit
                                    )
                                }
                            }
                        }
                    }

                    val leaderId = members.maxByOrNull { enemyPresentationTier(ui.enemyTiers[it]).ordinal }
                    if (!transitionActive && leaderId != null) {
                        val leaderName = ui.enemyIcons[leaderId]?.displayName?.takeIf { it.isNotBlank() }
                            ?: services.contentName(leaderId)
                        DesktopEnemyClusterNameplate(
                            displayName = leaderName,
                            tier = enemyPresentationTier(ui.enemyTiers[leaderId]),
                            groupCount = enemyGroupCountLabel(members),
                            isAggressive = party.isAggressive,
                            remainingAggressionMs = partyAggression?.remainingMs,
                            aggressionUrgency = aggressionUrgency,
                            aggressivePulse = aggroPulse,
                            enabled = !blocked && party.leavingTo == null,
                            onClick = { services.exploration.engageEnemy(leaderId) },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .zIndex(members.size + 4f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DesktopEnemyClusterNameplate(
    displayName: String,
    tier: EnemyPresentationTier,
    groupCount: String?,
    isAggressive: Boolean,
    remainingAggressionMs: Long?,
    aggressionUrgency: Float,
    aggressivePulse: Float,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val aggroActive = remainingAggressionMs != null || aggressionUrgency > 0f
    val aggroColor = lerpColor(Color(0xFFF59E0B), Color(0xFFFF5757), aggressionUrgency)
    val lineAccent = when {
        aggroActive -> aggroColor.copy(alpha = (0.72f + 0.28f * aggressivePulse).coerceIn(0f, 1f))
        isAggressive -> Color(0xFFFF6B6B).copy(alpha = (0.62f + 0.38f * aggressivePulse).coerceIn(0f, 1f))
        tier == EnemyPresentationTier.BOSS -> BossGold.copy(alpha = 0.92f)
        tier == EnemyPresentationTier.ELITE -> EliteAmber.copy(alpha = 0.88f)
        else -> Color(0xFF7BE4FF).copy(alpha = 0.62f)
    }
    val plateColor = when {
        aggroActive -> Color(0xEB260A0F)
        isAggressive -> Color(0xE81E0B10)
        tier == EnemyPresentationTier.BOSS -> Color(0xEB1C1408)
        else -> Color(0xE6080E16)
    }

    Surface(
        modifier = modifier
            .widthIn(max = 228.dp)
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = plateColor,
        border = BorderStroke(
            width = if (tier == EnemyPresentationTier.BOSS || aggroActive) 1.25.dp else 1.dp,
            color = lineAccent
        ),
        shadowElevation = 5.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (tier == EnemyPresentationTier.BOSS || tier == EnemyPresentationTier.ELITE) {
                val isBoss = tier == EnemyPresentationTier.BOSS
                val chipColor = if (isBoss) BossGold else EliteAmber
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(chipColor.copy(alpha = 0.22f))
                        .border(0.75.dp, chipColor.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                        .semantics { contentDescription = if (isBoss) "Boss enemy" else "Elite enemy" }
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = if (isBoss) "BOSS" else "ELITE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.45.sp
                        ),
                        color = if (isBoss) Color(0xFFFFE599) else Color(0xFFFCD34D)
                    )
                }
            }
            if (isAggressive && remainingAggressionMs == null) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEF4444).copy(alpha = aggressivePulse))
                )
            }
            Text(
                text = displayName,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = if (tier == EnemyPresentationTier.BOSS) FontWeight.Bold else FontWeight.SemiBold,
                    letterSpacing = 0.3.sp
                ),
                color = if (tier == EnemyPresentationTier.BOSS) Color(0xFFFFF3CC) else Color(0xFFF4F8FC)
            )
            if (groupCount != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .padding(horizontal = 5.dp, vertical = 0.5.dp)
                ) {
                    Text(
                        text = groupCount,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = Color(0xFFFFD8C4)
                    )
                }
            }
            if (remainingAggressionMs != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFFDC2626).copy(alpha = (0.78f + 0.22f * aggressivePulse).coerceIn(0f, 1f)))
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = aggressionCountdownLabel(remainingAggressionMs),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.3.sp
                        ),
                        color = Color.White
                    )
                }
            } else {
                Text(
                    text = "⚔",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = lineAccent.copy(alpha = 0.92f)
                )
            }
        }
    }
}
