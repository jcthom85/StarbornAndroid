package com.example.starborn.ui.combat

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.starborn.feature.enemy.EnemyPresentationTier

val EliteAmber = Color(0xFFFFB74D)
val BossGold = Color(0xFFFFD54F)

@Composable
fun EnemyTierBadge(tier: EnemyPresentationTier, modifier: Modifier = Modifier, announceTier: Boolean = true) {
    if (tier == EnemyPresentationTier.STANDARD) return
    val boss = tier == EnemyPresentationTier.BOSS
    val label = if (boss) "Boss enemy" else "Elite enemy"
    Canvas(modifier.size(14.dp).then(if (announceTier) Modifier.semantics { contentDescription = label } else Modifier)) {
        val w = size.width
        val h = size.height
        val emblem = Path().apply {
            if (boss) {
                moveTo(w * .12f, h * .30f)
                lineTo(w * .34f, h * .49f)
                lineTo(w * .50f, h * .16f)
                lineTo(w * .66f, h * .49f)
                lineTo(w * .88f, h * .30f)
                lineTo(w * .78f, h * .80f)
                lineTo(w * .22f, h * .80f)
            } else {
                moveTo(w * .50f, h * .12f)
                lineTo(w * .88f, h * .50f)
                lineTo(w * .50f, h * .88f)
                lineTo(w * .12f, h * .50f)
            }
            close()
        }
        drawPath(emblem, if (boss) BossGold else EliteAmber)
    }
}
