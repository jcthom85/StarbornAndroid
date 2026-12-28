package com.example.starborn.ui.cinematic

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.starborn.feature.exploration.viewmodel.DialogueUi

private enum class DialogueShot(val file: String, val description: String) {
    BREAKFAST("w1_breakfast_v1", "Jed slides his own unopened breakfast across the bench toward Nova."),
    ORDER("w1_order_v1", "Zeke looks up from the badge reader at Nova, his hand frozen over the keys.")
}

private fun shotFor(lineId: String) = when (lineId) {
    "jed_w1_mq01_intro_5" -> DialogueShot.BREAKFAST
    "zeke_w1_reader_warning", "zeke_w1_mq02_override_5", "zeke_w1_mq02_override_6" -> DialogueShot.ORDER
    else -> null
}

private const val STORY_SHOT_ENTER_MS = 950
private const val STORY_SHOT_EXIT_MS = 1050

/** Keep the existing line, reveal clock and choices. Only the staging changes. */
@Composable
fun StoryDialogue(
    dialogue: DialogueUi,
    modifier: Modifier,
    loadArt: @Composable (String) -> Painter?,
    card: @Composable (DialogueUi, Modifier) -> Unit
) {
    val activeShot = shotFor(dialogue.line.id)
    // Snapshot tests compose directly onto a shot line; live play transitions from a prior line.
    val startedOnShot = remember { activeShot != null }
    var initialized by remember { mutableStateOf(false) }
    var displayedShot by remember { mutableStateOf(activeShot) }
    var lastCardHeightPx by remember { mutableStateOf(0) }
    val shotAlpha = remember { Animatable(if (startedOnShot) 1f else 0f) }
    val latestCard by rememberUpdatedState(card)
    val normalCard = remember {
        movableContentOf<DialogueUi, Modifier> { d, m -> latestCard(d, m) }
    }

    LaunchedEffect(activeShot) {
        if (!initialized) {
            initialized = true
            if (activeShot != null) {
                displayedShot = activeShot
                shotAlpha.snapTo(1f)
            }
            return@LaunchedEffect
        }
        if (activeShot != null) {
            val switchingShots = displayedShot != null && displayedShot != activeShot
            displayedShot = activeShot
            if (switchingShots) {
                shotAlpha.snapTo(0f)
            }
            shotAlpha.animateTo(1f, tween(STORY_SHOT_ENTER_MS, easing = FastOutSlowInEasing))
        } else if (displayedShot != null) {
            shotAlpha.animateTo(0f, tween(STORY_SHOT_EXIT_MS, easing = FastOutSlowInEasing))
            displayedShot = null
        }
    }

    val shot = activeShot ?: displayedShot
    if (shot == null) {
        normalCard(dialogue, modifier)
        return
    }

    val isActiveShot = activeShot != null
    val fade = shotAlpha.value.coerceIn(0f, 1f)
    val artScale = if (isActiveShot) 1f + (1f - fade) * 0.035f else 1f

    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .then(
                if (isActiveShot) {
                    Modifier.pointerInput(Unit) { detectTapGestures { } }
                } else Modifier
            )
    ) {
        val wide = maxWidth > maxHeight
        val folder = if (wide) "images/desktop/cinematics" else "images/cinematics"
        val art = loadArt("$folder/${shot.file}.webp")
        val density = LocalDensity.current
        val preservedCardHeight = with(density) { lastCardHeightPx.toDp() }

        // Backdrop veil fades smoothly in/out behind the shot and dialogue card.
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = fade }
                .background(Color(0xFF060A10))
        )

        if (isActiveShot) {
            val staged = dialogue.copy(portrait = null, counterpartPortrait = null, speakerOnRight = false)
            val cardAlpha = (fade * 1.35f).coerceIn(0f, 1f)
            if (wide && shot == DialogueShot.BREAKFAST) {
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(1.35f)
                            .graphicsLayer { alpha = fade }
                    ) {
                        if (art != null) {
                            Image(
                                art, shot.description,
                                Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { scaleX = artScale; scaleY = artScale }
                                    .testTag(shot.file),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                    card(staged, Modifier.weight(1f).graphicsLayer { alpha = cardAlpha }.verticalScroll(rememberScrollState()))
                }
            } else {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    BoxWithConstraints(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .graphicsLayer { alpha = fade },
                        contentAlignment = Alignment.Center
                    ) {
                        if (art != null) {
                            // Keep the ration and badge in frame as the choice panel expands.
                            val frameWidth = minOf(maxWidth, maxHeight * if (wide) 2.12f else .86f)
                            val frameHeight = minOf(maxHeight, frameWidth * if (wide) .66f else 2.24f)
                            Box(Modifier.size(frameWidth, frameHeight)) {
                                Image(
                                    art, shot.description,
                                    Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { scaleX = artScale; scaleY = artScale }
                                        .testTag(shot.file),
                                    contentScale = ContentScale.Crop,
                                    alignment = BiasAlignment(
                                        0f,
                                        when {
                                            wide -> -1f
                                            shot == DialogueShot.BREAKFAST -> .65f
                                            else -> .1f
                                        }
                                    )
                                )
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight(.09f)
                                        .align(Alignment.BottomCenter)
                                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xFF060A10))))
                                )
                            }
                        }
                    }
                    Box(
                        Modifier
                            .widthIn(max = 960.dp)
                            .fillMaxWidth()
                            .graphicsLayer { alpha = cardAlpha }
                            .onSizeChanged { if (it.height > 0) lastCardHeightPx = it.height }
                    ) {
                        card(staged, Modifier.fillMaxWidth())
                    }
                }
            }
        } else {
            // While exiting, keep the artwork locked at its exact prior frame while dissolving out.
            if (wide && shot == DialogueShot.BREAKFAST) {
                Row(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = fade },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.weight(1f).aspectRatio(1.35f)) {
                        if (art != null) {
                            Image(art, shot.description, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                }
            } else {
                Column(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = fade },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BoxWithConstraints(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        if (art != null) {
                            val frameWidth = minOf(maxWidth, maxHeight * if (wide) 2.12f else .86f)
                            val frameHeight = minOf(maxHeight, frameWidth * if (wide) .66f else 2.24f)
                            Box(Modifier.size(frameWidth, frameHeight)) {
                                Image(
                                    art, shot.description,
                                    Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop,
                                    alignment = BiasAlignment(
                                        0f,
                                        when {
                                            wide -> -1f
                                            shot == DialogueShot.BREAKFAST -> .65f
                                            else -> .1f
                                        }
                                    )
                                )
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight(.09f)
                                        .align(Alignment.BottomCenter)
                                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xFF060A10))))
                                )
                            }
                        }
                    }
                    if (preservedCardHeight > 0.dp) {
                        Spacer(Modifier.height(preservedCardHeight))
                    }
                }
            }
            // Normal dialogue card (with portraits) sits cleanly at the bottom while the shot fades away.
            normalCard(dialogue, Modifier.align(Alignment.BottomCenter))
        }
    }
}
