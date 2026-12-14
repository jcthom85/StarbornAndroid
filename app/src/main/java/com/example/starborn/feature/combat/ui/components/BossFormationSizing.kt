package com.example.starborn.feature.combat.ui.components

import com.example.starborn.domain.model.Enemy
import com.example.starborn.feature.enemy.EnemyPresentationTier
import com.example.starborn.feature.enemy.combatEnemySpriteScale
import com.example.starborn.feature.enemy.enemyPresentationTier

internal fun Enemy.usesBossBattleStage(): Boolean =
    enemyPresentationTier(tier) == EnemyPresentationTier.BOSS ||
        combatSize.equals("massive", ignoreCase = true) || composite != null

internal fun Enemy.preferredBattleSpriteScale(): Float {
    val size = when (combatSize) {
        "small" -> 0.92f
        "large" -> 1.04f
        else -> 1f
    }
    val authoredScale = when {
        id == "administrator_boss" -> 1.6f
        authored?.coordination != null -> 1.35f
        else -> 1f
    }
    return combatEnemySpriteScale(tier) * size * authoredScale
}

/** Reserve each sprite's drawn width so adjacent targets each have their own hit area. */
internal fun fitEnemyFormationRow(
    stageWidth: Float,
    gap: Float,
    normalCardWidth: Float,
    slots: List<Pair<Boolean, Float>>
): List<Float> {
    val availableWidth = (stageWidth - gap * (slots.size - 1)).coerceAtLeast(0f)
    val preferredBossWidth = stageWidth * if (slots.size == 1) 0.64f else 0.52f
    val widths = slots.map { (boss, normalSpriteWidth) ->
        maxOf(normalCardWidth, normalSpriteWidth, if (boss) preferredBossWidth else 0f)
    }
    val fit = minOf(1f, availableWidth / widths.sum().coerceAtLeast(1f))
    return widths.map { it * fit }
}
