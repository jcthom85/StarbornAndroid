package com.example.starborn.ui.cooking

import androidx.compose.ui.graphics.Color
import com.example.starborn.ui.crafting.IngredientRowColors

internal data class CookingColors(
    val backgroundTop: Color,
    val background: Color,
    val panel: Color,
    val inset: Color,
    val selected: Color,
    val border: Color,
    val controlBorder: Color,
    val glow: Color
) {
    val text = Color(0xFFFFF3E9)
    val muted = Color(0xFFD6BFB1)
    val ember = Color(0xFFF2B890)
    val action = Color(0xFFFFC38B)
    val actionText = Color(0xFF2C160D)
    val ready = Color(0xFFBED3AE)
    val missing = Color(0xFFFFAEAA)
    val disabled = Color(0xFF392D26)
    val disabledText = Color(0xFFBDA99A)
    val ingredients = IngredientRowColors(text, muted, ready, missing, inset, panel, border)

    companion object {
        val Warm = CookingColors(
            backgroundTop = Color(0xFF2B1B13),
            background = Color(0xFF110C09),
            panel = Color(0xFF231B17),
            inset = Color(0xFF34271F),
            selected = Color(0xFF4C3326),
            border = Color(0xFF70513D),
            controlBorder = Color(0xFFAC866D),
            glow = Color(0x45F5A45B)
        )
        val HighContrast = CookingColors(
            backgroundTop = Color.Black,
            background = Color.Black,
            panel = Color(0xFF171311),
            inset = Color(0xFF281E18),
            selected = Color(0xFF493023),
            border = Color(0xFFA58875),
            controlBorder = Color(0xFFC5A690),
            glow = Color.Transparent
        )
    }
}
