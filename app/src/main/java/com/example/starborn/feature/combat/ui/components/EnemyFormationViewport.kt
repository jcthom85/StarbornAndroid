package com.example.starborn.feature.combat.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Measure the complete formation, including composite bosses, before fitting it above the party. */
@Composable
fun EnemyFormationViewport(
    modifier: Modifier = Modifier,
    topOverlap: Dp = 0.dp,
    verticalBias: Float = 0.5f,
    verticalPadding: Dp = 20.dp,
    topPadding: Dp = verticalPadding,
    content: @Composable () -> Unit
) {
    Layout(modifier = modifier, content = {
        // Leave room for idle motion, recoil and selection effects around the formation.
        val topInset = if (topOverlap > 0.dp) 0.dp else topPadding
        val bottomInset = if (topOverlap > 0.dp) 0.dp else verticalPadding * 2 - topPadding
        Box(Modifier.padding(start = 12.dp, end = 12.dp, top = topInset, bottom = bottomInset)) { content() }
    }) { measurables, constraints ->
        val formation = measurables.single().measure(
            Constraints(maxWidth = constraints.maxWidth, maxHeight = Constraints.Infinity)
        )
        val viewportHeight = constraints.maxHeight
        val scale = minOf(1f, viewportHeight.toFloat() / formation.height.coerceAtLeast(1))
        val verticalSpace = viewportHeight - formation.height * scale
        layout(constraints.maxWidth, constraints.maxHeight) {
            formation.placeWithLayer(
                ((constraints.maxWidth - formation.width * scale) / 2).roundToInt(),
                if (topOverlap > 0.dp) -topOverlap.roundToPx()
                else (verticalSpace * verticalBias).roundToInt()
            ) {
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = scale
                scaleY = scale
            }
        }
    }
}
