package com.example.starborn.ui.overlay

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.starborn.ui.components.StarbornDialogTone
import com.example.starborn.ui.components.StarbornDialogTokens

internal class QuestHudPalette(
    val accent: Color,
    roomBackground: Color,
    roomBorder: Color
) {
    private val background = roomBackground.copy(alpha = 1f)
    val glassTop = lerp(background, accent.copy(alpha = 1f), 0.12f)
    val glassBottom = lerp(background, Color.Black, 0.20f)
    val border = lerp(roomBorder.copy(alpha = 1f), accent.copy(alpha = 1f), 0.40f)
    val progress = StarbornDialogTokens.Gold
    fun tone(semanticAccent: Color = accent): StarbornDialogTone =
        StarbornDialogTone.SKY.withRoomAccent(semanticAccent).copy(
            glassTop = glassTop,
            glassBottom = glassBottom,
            hairlineStops = listOf(Color.Transparent, accent, semanticAccent, Color.Transparent)
        )
}
