package com.example.starborn.ui.cinematic

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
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

/** Keep the existing line, reveal clock and choices. Only the staging changes. */
@Composable
fun StoryDialogue(
    dialogue: DialogueUi,
    modifier: Modifier,
    loadArt: @Composable (String) -> Painter?,
    card: @Composable (DialogueUi, Modifier) -> Unit
) {
    val shot = shotFor(dialogue.line.id)
    if (shot == null) {
        card(dialogue, modifier)
        return
    }
    BoxWithConstraints(modifier.fillMaxSize().background(Color(0xFF060A10))
        .pointerInput(Unit) { detectTapGestures { } }) {
        val wide = maxWidth > maxHeight
        val folder = if (wide) "images/desktop/cinematics" else "images/cinematics"
        val art = loadArt("$folder/${shot.file}.webp")
        val staged = dialogue.copy(portrait = null, counterpartPortrait = null, speakerOnRight = false)
        if (wide && shot == DialogueShot.BREAKFAST) {
            // Four replies leave little vertical space for the offer on short windows.
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).aspectRatio(1.35f)) {
                    if (art != null) {
                        Image(art, shot.description, Modifier.fillMaxSize().testTag(shot.file),
                            contentScale = ContentScale.Crop)
                    }
                }
                card(staged, Modifier.weight(1f).verticalScroll(rememberScrollState()))
            }
            return@BoxWithConstraints
        }
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                if (art != null) {
                    // Keep the ration and badge in frame as the choice panel expands.
                    val frameWidth = minOf(maxWidth, maxHeight * if (wide) 2.12f else .86f)
                    val frameHeight = minOf(maxHeight, frameWidth * if (wide) .66f else 2.24f)
                    Box(Modifier.size(frameWidth, frameHeight)) {
                        Image(art, shot.description, Modifier.fillMaxSize().testTag(shot.file),
                            contentScale = ContentScale.Crop,
                            alignment = BiasAlignment(0f, when {
                                wide -> -1f
                                shot == DialogueShot.BREAKFAST -> .65f
                                else -> .1f
                            }))
                        Box(Modifier.fillMaxWidth().fillMaxHeight(.09f).align(Alignment.BottomCenter)
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xFF060A10)))))
                    }
                }
            }
            card(staged, Modifier.widthIn(max = 960.dp).fillMaxWidth())
        }
    }
}
