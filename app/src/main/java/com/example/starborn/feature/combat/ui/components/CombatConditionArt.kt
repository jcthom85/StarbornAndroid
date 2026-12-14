package com.example.starborn.feature.combat.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import com.example.starborn.domain.combat.CombatLogEntry
import com.example.starborn.domain.combat.CombatantState
import com.example.starborn.shared.combat.LocalConditionFlashesDisabled

internal typealias CombatConditionArt = com.example.starborn.shared.combat.CombatConditionArt
internal typealias ConditionArtPreview = com.example.starborn.shared.combat.ConditionArtPreview

internal val LocalConditionArtPreview = com.example.starborn.shared.combat.LocalConditionArtPreview
internal val LocalConditionMotionDisabled = com.example.starborn.shared.combat.LocalConditionMotionDisabled

@Composable
internal fun visibleConditionArt(actor: CombatantState?): List<CombatConditionArt> =
    com.example.starborn.shared.combat.visibleConditionArt(actor)

@Composable
internal fun CombatConditionOverlay(
    actor: CombatantState?,
    log: List<CombatLogEntry>,
    modifier: Modifier = Modifier,
    face: Boolean = false
) {
    CompositionLocalProvider(LocalConditionFlashesDisabled provides LocalCombatFlashesDisabled.current) {
        com.example.starborn.shared.combat.CombatConditionOverlay(
            actor = actor,
            log = log,
            modifier = modifier,
            face = face
        )
    }
}

@Composable
internal fun ConditionPreviewControls(
    active: CombatConditionArt,
    onChoose: (CombatConditionArt) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    com.example.starborn.shared.combat.ConditionPreviewControls(
        active = active,
        onChoose = onChoose,
        onClose = onClose,
        modifier = modifier
    )
}
