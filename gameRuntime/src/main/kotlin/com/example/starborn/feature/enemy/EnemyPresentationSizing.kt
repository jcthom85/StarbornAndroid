package com.example.starborn.feature.enemy

import java.util.Locale

enum class EnemyPresentationTier {
    STANDARD,
    ELITE,
    BOSS
}

fun enemyPresentationTier(rawTier: String?): EnemyPresentationTier {
    val normalized = rawTier
        ?.trim()
        ?.lowercase(Locale.ROOT)
        ?.replace("_", "")
        ?.replace("-", "")
        ?.replace(" ", "")
        .orEmpty()
    return when (normalized) {
        "boss" -> EnemyPresentationTier.BOSS
        "elite", "miniboss" -> EnemyPresentationTier.ELITE
        else -> EnemyPresentationTier.STANDARD
    }
}

fun combatEnemySpriteScale(rawTier: String?): Float = when (enemyPresentationTier(rawTier)) {
    EnemyPresentationTier.STANDARD -> 1.35f
    EnemyPresentationTier.ELITE -> 1.53f
    EnemyPresentationTier.BOSS -> 1.65f
}

fun explorationEnemySpriteScale(tier: EnemyPresentationTier): Float = when (tier) {
    EnemyPresentationTier.STANDARD -> 1.00f
    EnemyPresentationTier.ELITE -> 1.13f
    EnemyPresentationTier.BOSS -> 1.20f
}

fun enemyGroupCountLabel(enemies: List<String>): String? = when {
    enemies.size <= 1 -> null
    enemies.distinct().size == 1 -> "×${enemies.size}"
    else -> "+${enemies.size - 1}"
}

fun explorationEnemyOverlapFraction(memberCount: Int): Float = when {
    memberCount >= 4 -> 0.46f
    memberCount == 3 -> 0.40f
    memberCount == 2 -> 0.34f
    else -> 0f
}

fun explorationEnemyClusterWidthFactor(memberCount: Int): Float {
    val count = memberCount.coerceAtLeast(1)
    val overlap = explorationEnemyOverlapFraction(count)
    return 1f + (count - 1) * (1f - overlap)
}

fun explorationEnemyClusterWidthDp(
    memberCount: Int,
    memberSizeDp: Float,
    isSoloBoss: Boolean
): Float = if (isSoloBoss) {
    memberSizeDp
} else {
    memberSizeDp * explorationEnemyClusterWidthFactor(memberCount)
}

fun explorationEnemyMemberSizeDp(
    stageWidthDp: Float,
    partyCount: Int,
    isSoloBoss: Boolean,
    soloBossMemberCount: Int = 1,
    leadTier: EnemyPresentationTier = if (isSoloBoss) EnemyPresentationTier.BOSS else EnemyPresentationTier.STANDARD,
    hasRoomEntities: Boolean = false,
    availableHeightDp: Float? = null,
    rowClusterWidthFactorSums: List<Float> = emptyList(),
    maxSingleClusterWidthFactor: Float = 1f
): Float {
    val safeWidth = stageWidthDp.coerceAtLeast(160f)
    if (isSoloBoss) {
        val bossSpriteScale = explorationEnemySpriteScale(EnemyPresentationTier.BOSS)
        val widthCap = safeWidth * if (soloBossMemberCount <= 1) 0.78f else 0.70f
        // When exact availableHeightDp is known, let the measured clearance cap the boss
        // rather than shrinking it arbitrarily for hasRoomEntities.
        val tierCap = if (availableHeightDp != null) 288f else if (hasRoomEntities) 256f else 288f
        val heightCap = availableHeightDp?.let {
            ((it - 36f) / bossSpriteScale).coerceAtLeast(156f)
        } ?: tierCap
        return minOf(widthCap, tierCap, heightCap).coerceAtLeast(156f)
    }

    val singlePartyBase = when {
        safeWidth < 360f -> 156f
        safeWidth < 520f -> 174f
        else -> 198f
    }
    val soloTierBoost = if (partyCount <= 1 && leadTier == EnemyPresentationTier.ELITE) 1.10f else 1.0f
    val partyScale = when {
        partyCount <= 1 -> soloTierBoost
        partyCount == 2 -> 0.76f
        else -> 0.64f
    }
    var target = singlePartyBase * partyScale

    val usableSingleWidth = (safeWidth - 12f).coerceAtLeast(120f)
    if (maxSingleClusterWidthFactor > 1f) {
        target = minOf(target, usableSingleWidth / maxSingleClusterWidthFactor)
    }

    val widestRowSum = rowClusterWidthFactorSums.maxOrNull() ?: 0f
    if (widestRowSum > 1f && partyCount >= 2) {
        val rowGapAllowance = if (partyCount == 2) 20f else 28f
        val usableRowWidth = (safeWidth - rowGapAllowance).coerceAtLeast(120f)
        target = minOf(target, usableRowWidth / widestRowSum)
    }

    if (availableHeightDp != null) {
        val leadSpriteScale = explorationEnemySpriteScale(leadTier)
        val heightAllowance = if (partyCount <= 2) {
            (availableHeightDp - 36f) / leadSpriteScale
        } else {
            ((availableHeightDp - 44f) * 0.68f) / leadSpriteScale
        }
        target = minOf(target, heightAllowance.coerceAtLeast(92f))
    }

    return target.coerceAtLeast(88f)
}

fun clampEnemyClusterX(
    centerFraction: Float,
    clusterWidthDp: Float,
    stageWidthDp: Float,
    edgePaddingDp: Float = 4f
): Float {
    val maxLeft = stageWidthDp - clusterWidthDp - edgePaddingDp
    if (maxLeft <= edgePaddingDp) {
        return ((stageWidthDp - clusterWidthDp) / 2f).coerceAtLeast(0f)
    }
    return (stageWidthDp * centerFraction - clusterWidthDp / 2f).coerceIn(edgePaddingDp, maxLeft)
}

fun resolveRowHorizontalOffsets(
    widths: List<Float>,
    centerFractions: List<Float>,
    stageWidthDp: Float,
    edgePaddingDp: Float = 4f,
    minGapDp: Float = 8f
): List<Float> {
    if (widths.isEmpty()) return emptyList()
    if (widths.size == 1) {
        return listOf(clampEnemyClusterX(centerFractions.firstOrNull() ?: 0.5f, widths[0], stageWidthDp, edgePaddingDp))
    }
    val indexed = widths.indices.sortedBy { centerFractions.getOrElse(it) { 0.5f } }
    val positions = MutableList(widths.size) { i ->
        clampEnemyClusterX(centerFractions.getOrElse(i) { 0.5f }, widths[i], stageWidthDp, edgePaddingDp)
    }
    if (indexed.size == 2) {
        val leftIdx = indexed[0]
        val rightIdx = indexed[1]
        val overlap = (positions[leftIdx] + widths[leftIdx] + minGapDp) - positions[rightIdx]
        if (overlap > 0f) {
            var left = (positions[leftIdx] - overlap / 2f).coerceAtLeast(edgePaddingDp)
            var right = (positions[rightIdx] + overlap / 2f).coerceAtMost(stageWidthDp - widths[rightIdx] - edgePaddingDp)
            val remainingOverlap = (left + widths[leftIdx] + minGapDp) - right
            if (remainingOverlap > 0f) {
                left = (left - remainingOverlap).coerceAtLeast(edgePaddingDp)
                right = (left + widths[leftIdx] + minGapDp).coerceAtMost(stageWidthDp - widths[rightIdx] - edgePaddingDp)
            }
            positions[leftIdx] = left
            positions[rightIdx] = right.coerceAtLeast(edgePaddingDp)
        }
        return positions
    }
    // 3+ parties on the same row: pack left-to-right within bounds.
    val totalWidths = indexed.sumOf { widths[it].toDouble() }.toFloat()
    val availableSpan = (stageWidthDp - edgePaddingDp * 2f - totalWidths).coerceAtLeast(0f)
    val gap = if (indexed.size > 1) availableSpan / (indexed.size - 1) else 0f
    var cursor = edgePaddingDp
    indexed.forEach { idx ->
        positions[idx] = cursor.coerceIn(edgePaddingDp, (stageWidthDp - widths[idx] - edgePaddingDp).coerceAtLeast(edgePaddingDp))
        cursor += widths[idx] + gap
    }
    return positions
}

fun aggressionCountdownSeconds(remainingMs: Long): Long =
    ((remainingMs + 999L) / 1_000L).coerceAtLeast(0L)

fun aggressionCountdownLabel(remainingMs: Long): String =
    if (remainingMs <= 700L) "!" else "! ${aggressionCountdownSeconds(remainingMs)}s"

fun matchesAggressionParty(partyId: String, aggressionPartyId: String): Boolean =
    partyId == "moving_$aggressionPartyId" || partyId == aggressionPartyId
