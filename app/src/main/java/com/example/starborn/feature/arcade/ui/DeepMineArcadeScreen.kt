package com.example.starborn.feature.arcade.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.starborn.feature.arcade.domain.ArcadeService
import com.example.starborn.navigation.ReportScreenAwake
import com.example.starborn.ui.arcade.SharedDeepMineArcadeScreen

@Composable
fun DeepMineArcadeScreen(
    arcadeService: ArcadeService,
    onBack: () -> Unit,
    largeTouchTargets: Boolean,
    reducedFlashes: Boolean,
    onPlayCue: (String) -> Unit,
    hapticsDisabled: Boolean = false,
    onToolLoop: (String, Boolean) -> Unit = { _, _ -> }
) {
    var keepAwake by remember { mutableStateOf(false) }
    ReportScreenAwake(keepAwake)
    val mineBackdrop = rememberAndroidArcadeBitmap("images/arcade/deep_mine/mine_shaft_v1.webp")
    val probeSheet = rememberAndroidArcadeBitmap("images/arcade/deep_mine/mining_probe_sheet_v1.webp")
    val keyEvents = rememberAndroidArcadeBackFlow()
    SharedDeepMineArcadeScreen(
        arcadeService = arcadeService,
        mineBackdrop = mineBackdrop,
        probeSheet = probeSheet,
        onBack = onBack,
        largeTouchTargets = largeTouchTargets,
        reducedFlashes = reducedFlashes,
        onPlayCue = onPlayCue,
        hapticsDisabled = hapticsDisabled,
        onToolLoop = onToolLoop,
        onScreenAwakeChanged = { keepAwake = it },
        keyEvents = keyEvents
    )
}
