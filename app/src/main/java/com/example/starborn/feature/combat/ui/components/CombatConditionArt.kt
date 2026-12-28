package com.example.starborn.feature.combat.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import com.example.starborn.domain.combat.CombatLogEntry
import com.example.starborn.domain.combat.CombatantState
import com.example.starborn.shared.combat.LocalConditionFlashesDisabled
import com.example.starborn.shared.combat.LocalConditionTextureLoader
import com.example.starborn.ui.background.rememberCachedAssetPainterOrNull

internal typealias CombatConditionArt = com.example.starborn.shared.combat.CombatConditionArt
internal typealias ConditionArtPreview = com.example.starborn.shared.combat.ConditionArtPreview

internal val LocalConditionArtPreview = com.example.starborn.shared.combat.LocalConditionArtPreview
internal val LocalConditionMotionDisabled = com.example.starborn.shared.combat.LocalConditionMotionDisabled

internal val AndroidConditionTextureLoader: @Composable (String) -> Painter? = { path ->
    rememberCachedAssetPainterOrNull(path, async = false)
}

@Composable
internal fun visibleConditionArt(actor: CombatantState?): List<CombatConditionArt> =
    com.example.starborn.shared.combat.visibleConditionArt(actor)

internal fun isConditionArtCovered(statusId: String, visible: List<CombatConditionArt>): Boolean =
    com.example.starborn.shared.combat.isConditionArtCovered(statusId, visible)

@Composable
internal fun CombatConditionOverlay(
    actor: CombatantState?,
    log: List<CombatLogEntry>,
    modifier: Modifier = Modifier,
    face: Boolean = false
) {
    CompositionLocalProvider(
        LocalConditionFlashesDisabled provides LocalCombatFlashesDisabled.current,
        LocalConditionTextureLoader provides AndroidConditionTextureLoader
    ) {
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
    modifier: Modifier = Modifier,
    isVisible: Boolean = true,
    autoCycle: Boolean = false,
    onReplayEnter: () -> Unit = { onChoose(active) },
    onPlayExit: () -> Unit = {},
    onPlayTick: () -> Unit = {},
    onToggleAutoCycle: () -> Unit = {}
) {
    com.example.starborn.shared.combat.ConditionPreviewControls(
        active = active,
        onChoose = onChoose,
        onClose = onClose,
        modifier = modifier,
        isVisible = isVisible,
        autoCycle = autoCycle,
        onReplayEnter = onReplayEnter,
        onPlayExit = onPlayExit,
        onPlayTick = onPlayTick,
        onToggleAutoCycle = onToggleAutoCycle
    )
}
