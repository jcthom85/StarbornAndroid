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
    EnemyPresentationTier.ELITE -> 1.11f
    EnemyPresentationTier.BOSS -> 1.18f
}

fun enemyGroupCountLabel(enemies: List<String>): String? = when {
    enemies.size <= 1 -> null
    enemies.distinct().size == 1 -> "×${enemies.size}"
    else -> "+${enemies.size - 1}"
}
