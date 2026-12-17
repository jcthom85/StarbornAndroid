package com.example.starborn.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
fun ShiftSupplies(
    summary: String?, inBunk: Boolean, ready: Boolean,
    dismiss: () -> Unit, inspect: () -> Unit, modifier: Modifier = Modifier
) {
    if (summary == null) return
    LaunchedEffect(summary, inBunk, ready) {
        if (!inBunk) dismiss()
        else if (ready) {
            delay(8000)
            dismiss()
        }
    }
    if (inBunk && ready) Surface(
        modifier.clickable(onClickLabel = "Open inventory") { dismiss(); inspect() },
        shape = RoundedCornerShape(12.dp), color = Color(0xF710202A)
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text("Jed’s shift kit   ›   Inventory", style = MaterialTheme.typography.labelLarge, color = Color(0xFFFFD08A))
            Text(summary, style = MaterialTheme.typography.bodyMedium, color = Color.White)
        }
    }
}
