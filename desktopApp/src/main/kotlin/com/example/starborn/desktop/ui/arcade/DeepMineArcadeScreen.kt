package com.example.starborn.desktop.ui.arcade

import androidx.compose.runtime.Composable
import com.example.starborn.feature.arcade.domain.ArcadeService
import com.example.starborn.ui.arcade.SharedDeepMineArcadeScreen

@Composable
fun DeepMineArcadeScreen(
    arcadeService: ArcadeService,
    onBack: () -> Unit,
    largeTouchTargets: Boolean,
    reducedFlashes: Boolean,
    onPlayCue: (String) -> Unit,
    onToolLoop: (String, Boolean) -> Unit = { _, _ -> }
) {
    val mineBackdrop = arcadeBackdrop("images/arcade/deep_mine/mine_shaft_v1.webp")
    val probeSheet = arcadeBackdrop("images/arcade/deep_mine/mining_probe_sheet_v1.webp")
    val keyEvents = rememberDesktopArcadeKeyFlow(harmonicMode = false)
    SharedDeepMineArcadeScreen(
        arcadeService = arcadeService,
        mineBackdrop = mineBackdrop,
        probeSheet = probeSheet,
        onBack = onBack,
        largeTouchTargets = largeTouchTargets,
        reducedFlashes = reducedFlashes,
        onPlayCue = onPlayCue,
        onToolLoop = onToolLoop,
        keyEvents = keyEvents
    )
}
