package com.example.starborn.ui.overlay

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.ui.components.StarbornDialogTokens
import kotlinx.coroutines.delay

/** One passive notice at a time; its timer runs only while the scene is clear. */
@Composable
fun ProgressToastOverlay(
    state: com.example.starborn.ui.events.QuestPresentationState,
    modifier: Modifier = Modifier,
    autoHideMillis: Long = 1_800,
    deferShowing: Boolean = false
) {
    val current = state.toasts.firstOrNull()
    val visible = current != null && !deferShowing && state.important.isEmpty() && state.updates.isEmpty()
    fun dismiss() { if (state.toasts.firstOrNull() == current) state.toasts.removeAt(0) }
    LaunchedEffect(current, visible) {
        if (visible) { delay(autoHideMillis); dismiss() }
    }
    if (visible && current != null) Box(modifier, contentAlignment = Alignment.BottomStart) {
        val shape = RoundedCornerShape(999.dp)
        Surface(
            modifier = Modifier
                .padding(16.dp)
                .wrapContentWidth()
                .clip(shape)
                .clickable(onClick = ::dismiss),
            shape = shape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, StarbornDialogTokens.Sky.copy(alpha = 0.42f)),
            shadowElevation = 12.dp
        ) {
            Row(
                modifier = Modifier
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                StarbornDialogTokens.MidnightTop.copy(alpha = 0.96f),
                                StarbornDialogTokens.MidnightBottom.copy(alpha = 0.98f)
                            )
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(StarbornDialogTokens.Gold)
                )
                Text(
                    text = current.text,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp
                    ),
                    color = StarbornDialogTokens.Cream
                )
            }
        }
    }
}
