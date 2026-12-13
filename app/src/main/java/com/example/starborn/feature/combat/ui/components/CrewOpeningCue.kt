package com.example.starborn.feature.combat.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.starborn.domain.combat.CombatantState
import com.example.starborn.domain.leveling.CrewBuildPrototype

internal val CrewOpeningRose = Color(0xFFFFA1AD)

internal fun CombatantState.hasVisibleOpening() = isAlive && statusEffects.any {
    it.id == CrewBuildPrototype.OPENING_STATUS && it.sourceId != null
}

@Composable
internal fun EnemyOpeningCue(enemy: CombatantState?, followUpId: String?, modifier: Modifier) {
    if (enemy == null) return
    val active = enemy.hasVisibleOpening()
    val id = enemy.combatant.id
    if (active) {
        CrewOpeningCue(modifier, tag = "opening-target-$id", description = "Opening for an ally")
    }
    val motionDisabled = LocalConditionMotionDisabled.current || LocalCombatFlashesDisabled.current
    if (followUpId != null && !motionDisabled) {
        val progress = remember(followUpId) { Animatable(0f) }
        LaunchedEffect(followUpId) {
            progress.animateTo(1f, tween(320, easing = LinearOutSlowInEasing))
        }
        if (progress.value < 1f) {
            CrewOpeningCue(modifier, tag = "opening-follow-up-$id", followUpProgress = progress.value)
        }
    }
}

@Composable
internal fun CrewOpeningCue(
    modifier: Modifier,
    tag: String,
    description: String? = null,
    portrait: Boolean = false,
    followUpProgress: Float? = null
) {
    val cueModifier = modifier.testTag(tag)
    Canvas(if (description == null) cueModifier else cueModifier.semantics {
        contentDescription = description
    }) {
        val progress = followUpProgress ?: 0f
        val opacity = 1f - progress
        val unit = size.minDimension * if (portrait) .107f else .118f
        val center = Offset(
            size.width * (if (portrait) .21f else .72f) + unit * progress,
            size.height * if (portrait) .24f else .69f
        )
        drawCircle(Color(0xFF291620).copy(alpha = .92f * opacity), unit, center)
        for (offset in listOf(-.32f, .17f)) {
            val x = center.x + unit * offset
            val y = center.y - unit * offset * .30f
            val chevron = Path().apply {
                moveTo(x - unit * .15f, y - unit * .43f)
                lineTo(x + unit * .28f, y)
                lineTo(x - unit * .15f, y + unit * .43f)
            }
            drawPath(chevron, CrewOpeningRose.copy(alpha = opacity), style = Stroke(
                width = (unit * .20f).coerceAtLeast(1f),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            ))
        }
    }
}
