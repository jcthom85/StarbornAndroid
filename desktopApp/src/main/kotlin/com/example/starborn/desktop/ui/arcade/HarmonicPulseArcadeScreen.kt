package com.example.starborn.desktop.ui.arcade

import androidx.compose.runtime.Composable
import com.example.starborn.feature.arcade.domain.ArcadeService
import com.example.starborn.ui.arcade.SharedHarmonicPulseArcadeScreen

@Composable
fun HarmonicPulseArcadeScreen(
    arcadeService: ArcadeService,
    onBack: () -> Unit,
    largeTouchTargets: Boolean,
    reducedFlashes: Boolean,
    onPlayCue: (String) -> Unit,
    musicPositionSecondsProvider: (() -> Float?)? = null,
    onRestartMusic: (() -> Unit)? = null,
    onMusicPausedChanged: ((Boolean) -> Unit)? = null
) {
    val backdrop = arcadeBackdrop("images/arcade/harmonic_pulse/source_prism_v1.png")
    val keyEvents = rememberDesktopArcadeKeyFlow(harmonicMode = true)
    SharedHarmonicPulseArcadeScreen(
        arcadeService = arcadeService,
        backdrop = backdrop,
        onBack = onBack,
        largeTouchTargets = largeTouchTargets,
        reducedFlashes = reducedFlashes,
        onPlayCue = onPlayCue,
        musicPositionSecondsProvider = musicPositionSecondsProvider,
        onRestartMusic = onRestartMusic,
        onMusicPausedChanged = onMusicPausedChanged,
        keyEvents = keyEvents
    )
}
