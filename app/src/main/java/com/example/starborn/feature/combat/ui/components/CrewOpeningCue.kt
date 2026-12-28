package com.example.starborn.feature.combat.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import com.example.starborn.domain.combat.CombatantState
import com.example.starborn.shared.combat.LocalConditionFlashesDisabled
import com.example.starborn.shared.combat.LocalConditionTextureLoader
import com.example.starborn.shared.combat.hasTopLeftConditionBadge as sharedHasTopLeftConditionBadge
import com.example.starborn.shared.combat.hasVisibleOpening as sharedHasVisibleOpening

internal val CrewOpeningRose = com.example.starborn.shared.combat.CrewOpeningRose

internal fun CombatantState.hasVisibleOpening(): Boolean = sharedHasVisibleOpening()

internal fun CombatantState.hasTopLeftConditionBadge(): Boolean = sharedHasTopLeftConditionBadge()

@Composable
internal fun EnemyOpeningCue(enemy: CombatantState?, followUpId: String?, modifier: Modifier) {
    CompositionLocalProvider(
        LocalConditionFlashesDisabled provides LocalCombatFlashesDisabled.current,
        LocalConditionTextureLoader provides AndroidConditionTextureLoader
    ) {
        com.example.starborn.shared.combat.EnemyOpeningCue(enemy, followUpId, modifier)
    }
}

@Composable
internal fun CrewOpeningCue(
    modifier: Modifier,
    tag: String,
    description: String? = null,
    portrait: Boolean = false,
    followUpProgress: Float? = null,
    displace: Boolean = false
) {
    CompositionLocalProvider(
        LocalConditionFlashesDisabled provides LocalCombatFlashesDisabled.current,
        LocalConditionTextureLoader provides AndroidConditionTextureLoader
    ) {
        com.example.starborn.shared.combat.CrewOpeningCue(
            modifier = modifier,
            tag = tag,
            description = description,
            portrait = portrait,
            followUpProgress = followUpProgress,
            displace = displace
        )
    }
}
