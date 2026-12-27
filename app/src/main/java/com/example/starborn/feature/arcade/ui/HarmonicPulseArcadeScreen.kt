package com.example.starborn.feature.arcade.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.starborn.feature.arcade.domain.ArcadeService
import com.example.starborn.navigation.ReportScreenAwake
import com.example.starborn.ui.arcade.SharedHarmonicPulseArcadeScreen

@Composable
fun HarmonicPulseArcadeScreen(
    arcadeService: ArcadeService,
    onBack: () -> Unit,
    largeTouchTargets: Boolean,
    reducedFlashes: Boolean,
    onPlayCue: (String) -> Unit,
    hapticsDisabled: Boolean = false,
    musicPositionSecondsProvider: (() -> Float?)? = null,
    onRestartMusic: (() -> Unit)? = null,
    onMusicPausedChanged: ((Boolean) -> Unit)? = null
) {
    var keepAwake by remember { mutableStateOf(false) }
    ReportScreenAwake(keepAwake)
    val backdrop = rememberAndroidArcadeBitmap("images/arcade/harmonic_pulse/source_prism_v1.png")
    val keyEvents = rememberAndroidArcadeBackFlow()
    SharedHarmonicPulseArcadeScreen(
        arcadeService = arcadeService,
        backdrop = backdrop,
        onBack = onBack,
        largeTouchTargets = largeTouchTargets,
        reducedFlashes = reducedFlashes,
        onPlayCue = onPlayCue,
        hapticsDisabled = hapticsDisabled,
        musicPositionSecondsProvider = musicPositionSecondsProvider,
        onRestartMusic = onRestartMusic,
        onMusicPausedChanged = onMusicPausedChanged,
        onScreenAwakeChanged = { keepAwake = it },
        keyEvents = keyEvents
    )
}
