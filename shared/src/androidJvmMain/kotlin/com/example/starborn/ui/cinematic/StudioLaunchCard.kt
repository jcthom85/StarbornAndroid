package com.example.starborn.ui.cinematic

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.delay

const val STUDIO_CARD_ART = "images/cinematics/w6_junewire_credit.webp"

@Composable
fun StudioLaunchCard(painter: Painter, onFinished: () -> Unit) {
    val finish = rememberUpdatedState(onFinished)
    val opacity = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        opacity.animateTo(1f, tween(300))
        delay(1250)
        opacity.animateTo(0f, tween(450))
        finish.value()
    }
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black)
            .clickable(onClickLabel = "Skip studio card", onClick = onFinished),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painter,
            contentDescription = "A game by June Wire Games",
            modifier = Modifier.fillMaxSize().graphicsLayer { alpha = opacity.value },
            contentScale = ContentScale.Fit
        )
    }
}
