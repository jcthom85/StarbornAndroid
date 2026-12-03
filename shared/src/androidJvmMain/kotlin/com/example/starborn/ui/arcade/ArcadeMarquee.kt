package com.example.starborn.ui.arcade

import androidx.compose.ui.graphics.Color
import com.example.starborn.feature.arcade.domain.ArcadeIds

val ArcadePanelAccent = Color(0xFF72EBC6)

fun arcadeMarqueeColor(cabinetId: String): Color = when (cabinetId) {
    ArcadeIds.CANOPY_HOPPER -> Color(0xFF66E8AA)
    ArcadeIds.SPIRE_INFILTRATOR -> Color(0xFF9BCFFF)
    ArcadeIds.SLAG_CATCHER -> Color(0xFFFFA163)
    ArcadeIds.ORBITAL_DEFENSE -> Color(0xFF6DE6F4)
    ArcadeIds.HARMONIC_PULSE -> Color(0xFFD6A0FF)
    else -> Color(0xFFFFC857)
}
