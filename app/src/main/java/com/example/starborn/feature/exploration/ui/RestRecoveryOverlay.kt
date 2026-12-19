package com.example.starborn.feature.exploration.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.feature.exploration.viewmodel.ExplorationEvent
import com.example.starborn.ui.theme.OxaniumFont
import kotlinx.coroutines.delay

private val RestFadeColor = Color(0xFF08090D)

@Composable
internal fun RestRecoveryOverlay(
    notice: ExplorationEvent.RestRecovered,
    roomArt: Painter,
    accentColor: Color,
    reducedMotion: Boolean,
    exitRequested: Boolean,
    onRequestExit: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cameraScale = remember { Animatable(1f) }
    val entranceDim = remember { Animatable(if (reducedMotion) 0f else 0.27f) }
    val copyAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val curtain = remember { Animatable(0f) }
    var showRestShot by remember { mutableStateOf(true) }
    val finish by rememberUpdatedState(onExit)
    val warmAccent = lerp(accentColor.copy(alpha = 1f), Color.White, 0.47f)

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) cameraScale.snapTo(1f)
        else cameraScale.animateTo(1.085f, tween(1_580, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) entranceDim.snapTo(0f)
        else entranceDim.animateTo(0f, tween(950, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(exitRequested, reducedMotion) {
        if (exitRequested) {
            copyAlpha.animateTo(0f, tween(if (reducedMotion) 120 else 520))
        } else if (reducedMotion) {
            copyAlpha.snapTo(1f)
        } else {
            copyAlpha.animateTo(1f, tween(950))
        }
    }
    LaunchedEffect(exitRequested) {
        if (!exitRequested) return@LaunchedEffect
        curtain.animateTo(1f, tween(if (reducedMotion) 170 else 720, easing = FastOutSlowInEasing))
        showRestShot = false
        delay(if (reducedMotion) 45L else 200L)
        curtain.animateTo(0f, tween(if (reducedMotion) 205 else 760, easing = FastOutSlowInEasing))
        finish()
    }

    Box(modifier.testTag("rest-recovery").clipToBounds()) {
        if (showRestShot) {
            Image(
                painter = roomArt,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    scaleX = cameraScale.value
                    scaleY = cameraScale.value
                }
            )
            Box(
                Modifier.fillMaxSize().background(Brush.verticalGradient(
                    0f to Color(0x4D090A13),
                    0.30f to Color.Transparent,
                    0.48f to Color(0x10090A13),
                    0.75f to Color(0xB7100E19),
                    1f to Color(0xFC0B0B13)
                ))
            )
            Box(
                Modifier.fillMaxSize().graphicsLayer { alpha = entranceDim.value }.background(RestFadeColor)
            )
        }

        // The room stays out of reach while the art dissolves back to exploration.
        Box(Modifier.matchParentSize().pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) awaitPointerEvent().changes.forEach { it.consume() }
            }
        })

        if (showRestShot) {
            Column(
                Modifier.align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .padding(start = 30.dp, end = 30.dp, bottom = 28.dp)
                    .graphicsLayer { alpha = copyAlpha.value },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    Modifier.width(82.dp).height(1.dp).background(
                        Brush.horizontalGradient(listOf(Color.Transparent, warmAccent, Color.Transparent))
                    )
                )
                Text(
                    text = "Rested",
                    modifier = Modifier.semantics { heading() },
                    color = Color(0xFFFFF4E6),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = OxaniumFont, fontWeight = FontWeight.Bold, fontSize = 31.sp, lineHeight = 36.sp
                    )
                )
                Text(
                    text = if (notice.alreadyFull) "Already at full HP" else "Recovered ${notice.restoredHp} HP",
                    color = warmAccent,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge
                )
                notice.message?.takeIf { it.isNotBlank() }?.let { message ->
                    Text(
                        text = message,
                        modifier = Modifier.heightIn(max = 112.dp).verticalScroll(rememberScrollState()),
                        color = Color(0xFFE9DCD2),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Surface(
                    onClick = onRequestExit,
                    enabled = !exitRequested,
                    modifier = Modifier.padding(top = 6.dp).widthIn(max = 280.dp).fillMaxWidth()
                        .heightIn(min = 50.dp).testTag("rest-recovery-continue"),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xF22C2223),
                    border = BorderStroke(1.dp, warmAccent.copy(alpha = 0.46f))
                ) {
                    Box(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
                        Text(
                            "Continue",
                            color = Color(0xFFFFE6CA),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = OxaniumFont, fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }

        if (exitRequested) {
            Box(Modifier.matchParentSize().graphicsLayer { alpha = curtain.value }.background(RestFadeColor))
        }
    }
}
