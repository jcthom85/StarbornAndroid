package com.example.starborn.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color

@Composable
fun ObjectiveHelp(clue: String, directions: String, showAlways: Boolean, onShowAlways: (Boolean) -> Unit) {
    var level by remember(clue, directions, showAlways) { mutableIntStateOf(if (showAlways) 2 else 0) }
    Column {
        if (level > 0) Text(
            if (level == 1) clue else directions,
            color = Color.White, style = MaterialTheme.typography.bodyMedium
        )
        if (!showAlways) {
            TextButton(onClick = { level = (level + 1) % 3 }) {
                Text(listOf("Hint", "Show directions", "Hide directions")[level], color = Color(0xFFFFCF7A))
            }
        }
        if (level == 2) TextButton(onClick = { onShowAlways(!showAlways) }) {
            Text(if (showAlways) "Use hints instead" else "Always show directions", color = Color(0xFF8CE4E1))
        }
    }
}
