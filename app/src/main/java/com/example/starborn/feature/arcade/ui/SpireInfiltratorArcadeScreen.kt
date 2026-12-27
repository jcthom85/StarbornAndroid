package com.example.starborn.feature.arcade.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.starborn.feature.arcade.domain.ArcadeService
import com.example.starborn.navigation.ReportScreenAwake
import com.example.starborn.ui.arcade.SharedSpireInfiltratorArcadeScreen

@Composable
fun SpireInfiltratorArcadeScreen(
    arcadeService: ArcadeService,
    onBack: () -> Unit,
    largeTouchTargets: Boolean,
    reducedFlashes: Boolean,
    onPlayCue: (String) -> Unit,
    hapticsDisabled: Boolean = false
) {
    var keepAwake by remember { mutableStateOf(false) }
    ReportScreenAwake(keepAwake)
    val backdrop = rememberAndroidArcadeBitmap("images/arcade/spire_infiltrator/spire_grid_v1.png")
    val keyEvents = rememberAndroidArcadeBackFlow()
    SharedSpireInfiltratorArcadeScreen(
        arcadeService = arcadeService,
        backdrop = backdrop,
        onBack = onBack,
        largeTouchTargets = largeTouchTargets,
        reducedFlashes = reducedFlashes,
        onPlayCue = onPlayCue,
        hapticsDisabled = hapticsDisabled,
        onScreenAwakeChanged = { keepAwake = it },
        keyEvents = keyEvents
    )
}
