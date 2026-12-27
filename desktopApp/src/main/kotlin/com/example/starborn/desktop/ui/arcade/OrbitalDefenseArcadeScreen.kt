package com.example.starborn.desktop.ui.arcade

import androidx.compose.runtime.Composable
import com.example.starborn.feature.arcade.domain.ArcadeService
import com.example.starborn.ui.arcade.SharedOrbitalDefenseArcadeScreen

@Composable
fun OrbitalDefenseArcadeScreen(
    arcadeService: ArcadeService,
    onBack: () -> Unit,
    largeTouchTargets: Boolean,
    reducedFlashes: Boolean,
    onPlayCue: (String) -> Unit
) {
    val backdrop = arcadeBackdrop("images/arcade/orbital_defense/orbital_starfield_v1.png")
    val keyEvents = rememberDesktopArcadeKeyFlow(harmonicMode = false)
    SharedOrbitalDefenseArcadeScreen(
        arcadeService = arcadeService,
        backdrop = backdrop,
        onBack = onBack,
        largeTouchTargets = largeTouchTargets,
        reducedFlashes = reducedFlashes,
        onPlayCue = onPlayCue,
        keyEvents = keyEvents
    )
}
