package com.example.starborn.desktop.ui

import com.example.starborn.ui.MemorySound
import com.example.starborn.ui.MemorySoundCaption
import com.example.starborn.shared.ui.typewriterText
import com.example.starborn.ui.dialogue.DialoguePresentationKind
import com.example.starborn.ui.dialogue.DialogueSpeakerPalette
import com.example.starborn.ui.dialogue.formatDialogueText
import com.example.starborn.ui.dialogue.resolveDialogueSpeakerPalette

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollbarStyle
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.starborn.desktop.DesktopAppServices
import com.example.starborn.feature.exploration.viewmodel.DialogueChoiceUi
import com.example.starborn.feature.exploration.viewmodel.DialogueSceneMode
import com.example.starborn.feature.exploration.viewmodel.DialogueUi
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.random.Random

@Composable
fun DesktopAuthoredDialogueOverlay(
    services: DesktopAppServices,
    dialogue: DialogueUi,
    choices: List<DialogueChoiceUi>,
    onAdvance: () -> Unit,
    onChoice: (String) -> Unit,
    onPlayVoice: (String) -> Unit,
    onPlayMurmur: (String) -> Unit = { cue ->
        services.audioDriver.execute(com.example.starborn.domain.audio.AudioCommand.Play(com.example.starborn.domain.audio.AudioCueType.VOICE, cue))
    },
    onPlayMurmurWithPitch: ((String, Float) -> Unit)? = null,
    onRevealFinished: () -> Unit = {},
    revealAllRequest: Int = 0,
    canDismissByTap: Boolean = true,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val line = dialogue.line
    val memorySound = MemorySound.forCue(line.voiceCue)
    val formatted = remember(line.text) { formatDialogueText(line.text) }
    val fullText = formatted.displayText
    val instantText = compact && dialogue.skipTypewriter
    var revealedCount by remember(line.id, fullText, instantText) {
        mutableIntStateOf(if (instantText) fullText.length else 0)
    }
    val settings by services.userSettingsStore.settings.collectAsState(initial = com.example.starborn.data.local.UserSettings())
    val reduceMotion = settings.disableScreenshake || settings.disableFlashes
    val textSpeed = settings.textSpeed
    val textEntrance = remember(line.id, fullText, reduceMotion) { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(line.id, fullText, reduceMotion) {
        if (!reduceMotion) {
            textEntrance.animateTo(1f, tween(durationMillis = 120))
        }
    }
    val revealFinished = revealedCount >= fullText.length
    val displayedText = fullText.take(revealedCount.coerceIn(0, fullText.length))
    val voiceProfile = remember(line.speaker) { DialogueVoiceProfile.forSpeaker(line.speaker) }
    val latestOnPlayMurmur by rememberUpdatedState(onPlayMurmur)
    val latestOnPlayMurmurWithPitch by rememberUpdatedState(onPlayMurmurWithPitch)
    val latestOnRevealFinished by rememberUpdatedState(onRevealFinished)

    LaunchedEffect(line.id, fullText, voiceProfile, textSpeed, instantText) {
        if (instantText || fullText.isBlank() || textSpeed <= 0f) {
            revealedCount = fullText.length
            return@LaunchedEffect
        }
        revealedCount = 0
        val random = Random(line.id.hashCode())
        for (index in fullText.indices) {
            if (revealedCount >= fullText.length) return@LaunchedEffect
            revealedCount = index + 1
            val char = fullText[index]
            if (memorySound == null && voiceProfile != DialogueVoiceProfile.NONE && shouldPlayMurmur(fullText, index)) {
                val cue = voiceProfile.randomCue(random)
                val pitch = voiceProfile.calculateCelestePitch(index, fullText, random)
                val pitchCallback = latestOnPlayMurmurWithPitch
                if (pitchCallback != null) {
                    pitchCallback(cue, pitch)
                } else {
                    latestOnPlayMurmur(cue)
                }
            }
            val delayMs = (revealDelayMs(char) / textSpeed.coerceAtLeast(0.1f)).toLong()
            delay(delayMs)
        }
    }

    LaunchedEffect(line.id, revealFinished, settings.autoAdvanceDialogue) {
        if (revealFinished) {
            latestOnRevealFinished()
            if (settings.autoAdvanceDialogue && choices.isEmpty()) {
                val advanceWait = (1200L + fullText.length * 15L).coerceIn(1500L, 4000L)
                delay(advanceWait)
                onAdvance()
            }
        }
    }

    LaunchedEffect(line.id, revealAllRequest) {
        if (revealAllRequest > 0) revealedCount = fullText.length
    }

    val portraitPath = remember(dialogue.portrait) {
        dialogue.portrait?.takeIf { it.isNotBlank() }
    }
    val portraitPainter = rememberDesktopAssetPainter(portraitPath, services.assetProvider)
    val hasPortrait = portraitPath != null
    val speakerLabel = (dialogue.displaySpeaker ?: line.speaker).trim()
    val speakerKey = speakerLabel.lowercase(Locale.ROOT)
    val isRadio = dialogue.isRadioTransmission ||
        portraitPath?.contains("comms_radio", ignoreCase = true) == true ||
        line.id.contains("_comms_", ignoreCase = true)
    val palette = remember(speakerLabel, hasPortrait, isRadio) {
        resolveDialogueSpeakerPalette(speaker = speakerLabel, hasPortrait = hasPortrait, isRadio = isRadio)
    }
    val accentColor = palette.accent
    val isTerminal = palette.kind == DialoguePresentationKind.TERMINAL
    val isNarration = palette.kind == DialoguePresentationKind.NARRATION

    val density = LocalDensity.current
    val winSize = LocalWindowInfo.current.containerSize
    val winWidthDp = if (winSize.width > 0) with(density) { winSize.width.toDp() } else 1280.dp
    val winHeightDp = if (winSize.height > 0) with(density) { winSize.height.toDp() } else 720.dp
    val shortWindow = winHeightDp < 620.dp
    val wideEnoughForDual = !compact && winWidthDp >= 620.dp

    val isStoryCloseUp = hasPortrait && !isRadio && dialogue.sceneMode != DialogueSceneMode.ROUTINE
    val speakerOnRight = isStoryCloseUp && dialogue.speakerOnRight
    val counterpartPath = remember(dialogue.counterpartPortrait, isStoryCloseUp, dialogue.sceneMode, wideEnoughForDual) {
        dialogue.counterpartPortrait?.takeIf {
            it.isNotBlank() && isStoryCloseUp && dialogue.sceneMode == DialogueSceneMode.INTIMATE_DUAL && wideEnoughForDual
        }
    }
    val counterpartPainter = rememberDesktopAssetPainter(counterpartPath, services.assetProvider)
    val hasCounterpart = counterpartPath != null
    val counterpartPalette = remember(dialogue.counterpartSpeaker, hasCounterpart) {
        resolveDialogueSpeakerPalette(dialogue.counterpartSpeaker.orEmpty(), hasPortrait = hasCounterpart)
    }

    val tapToAdvanceAllowed = canDismissByTap && (choices.isEmpty() || !revealFinished)
    val tapInteraction = remember { MutableInteractionSource() }
    val containerModifier = Modifier
        .fillMaxWidth()
        .semantics { contentDescription = if (tapToAdvanceAllowed) "Dialogue Popup. Click or Enter to continue" else "Dialogue Popup" }
        .let { base ->
            if (tapToAdvanceAllowed) {
                base.desktopPointerHover().clickable(
                    interactionSource = tapInteraction,
                    indication = null
                ) {
                    if (!revealFinished) {
                        revealedCount = fullText.length
                    } else {
                        onAdvance()
                    }
                }
            } else {
                base
            }
        }

    val compactHeight = shortWindow || choices.isNotEmpty()
    val bustSize: Dp = when {
        !hasPortrait -> 0.dp
        compact -> if (isStoryCloseUp) 88.dp else 80.dp
        isStoryCloseUp -> if (compactHeight) 168.dp else 198.dp
        choices.isNotEmpty() -> 118.dp
        else -> 136.dp
    }
    val listenerBustSize: Dp = if (hasCounterpart) {
        if (compactHeight) 156.dp else 184.dp
    } else {
        0.dp
    }
    val bustOverlapIntoCard = 10.dp
    val cardTopOffset = when {
        hasPortrait -> bustSize - bustOverlapIntoCard
        !isNarration && speakerLabel.isNotBlank() -> 28.dp
        else -> 0.dp
    }

    // Reserve the final text width from the first glyph. Only the arrow's visibility changes.
    val reserveChevron = choices.isEmpty() && canDismissByTap
    val showContinueChevron = reserveChevron && revealFinished
    val continueBounceY = if (showContinueChevron && !reduceMotion) {
        val transition = rememberInfiniteTransition(label = "desktopDialogueContinuePulse")
        val y by transition.animateFloat(
            initialValue = 0f,
            targetValue = 3f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "desktopDialogueContinueY"
        )
        y
    } else {
        0f
    }
    val continueAlpha = if (showContinueChevron && !reduceMotion) {
        0.62f + (continueBounceY / 3f) * 0.38f
    } else if (showContinueChevron) {
        0.92f
    } else {
        0f
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (compact) 0.dp else 12.dp, vertical = 4.dp)
    ) {
        // Bare Rim Speaker Name perched above top rim of the card (no pill, no Replay button)
        if (!isNarration && speakerLabel.isNotBlank()) {
            val activeSideInset = if (hasPortrait) bustSize + 12.dp else 10.dp
            val oppositeSideInset = if (hasCounterpart) listenerBustSize + 12.dp else 12.dp
            DesktopBareRimSpeakerHeader(
                speaker = speakerLabel,
                palette = palette,
                sidePadding = activeSideInset,
                oppositePadding = oppositeSideInset,
                alignRight = speakerOnRight,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(top = (cardTopOffset - if (density.fontScale >= 1.25f) 36.dp else 27.dp).coerceAtLeast(0.dp))
                    .zIndex(1f)
            )
        }

        Surface(
            modifier = containerModifier
                .padding(top = cardTopOffset)
                .zIndex(1f),
            color = Color.Transparent,
            contentColor = Color(0xFFF5F8FC),
            shadowElevation = if (compact) 4.dp else 10.dp,
            border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.50f)),
            shape = RoundedCornerShape(if (isTerminal) 16.dp else 18.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(palette.bgTop, palette.bgBottom)
                        )
                    )
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .padding(
                            start = if (hasPortrait && !speakerOnRight) bustSize + 10.dp else 18.dp,
                            end = if (hasPortrait && speakerOnRight) bustSize + 10.dp else 18.dp
                        )
                        .height(2.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = if (speakerOnRight) {
                                    listOf(
                                        Color.Transparent,
                                        palette.secondary.copy(alpha = 0.42f),
                                        accentColor.copy(alpha = 0.90f)
                                    )
                                } else {
                                    listOf(
                                        accentColor.copy(alpha = 0.90f),
                                        palette.secondary.copy(alpha = 0.42f),
                                        Color.Transparent
                                    )
                                }
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 18.dp,
                            top = if (hasPortrait) 16.dp else 15.dp,
                            end = 18.dp,
                            bottom = 16.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (memorySound != null) MemorySoundCaption(memorySound, reduceMotion)
                    com.example.starborn.ui.CutterQuota(line.id, reduceMotion)
                    dialogue.remainingBridgePieces?.let { remaining ->
                        com.example.starborn.ui.MemoryCrossing(remaining)
                    }
                    val dialogueScroll = rememberScrollState()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(
                                min = if (isStoryCloseUp && !compact && choices.isEmpty()) {
                                    if (density.fontScale >= 1.25f) 128.dp else 88.dp
                                } else 0.dp,
                                max = if (compact) 100.dp else 240.dp
                            )
                    ) {
                        val annotated = remember(formatted, accentColor) {
                            buildAnnotatedString {
                                append(formatted.displayText)
                                formatted.italicRanges.forEach { range ->
                                    val start = range.first.coerceIn(0, length)
                                    val end = (range.last + 1).coerceIn(start, length)
                                    if (start < end) {
                                        addStyle(
                                            SpanStyle(
                                                fontStyle = FontStyle.Italic,
                                                color = accentColor.copy(alpha = 0.88f),
                                                fontSize = 14.sp
                                            ),
                                            start,
                                            end
                                        )
                                    }
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = if (reserveChevron) 18.dp else 10.dp)
                                .verticalScroll(dialogueScroll)
                        ) {
                            Text(
                                text = annotated,
                                modifier = Modifier
                                    .alpha(0f)
                                    .clearAndSetSemantics { },
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = if (isTerminal) 14.5.sp else 16.sp,
                                    lineHeight = if (isTerminal) 22.sp else 24.sp,
                                    fontFamily = if (isTerminal) FontFamily.Monospace else FontFamily.Default,
                                    fontStyle = if (isNarration) FontStyle.Italic else FontStyle.Normal
                                ),
                                color = if (isTerminal) Color(0xFFE6FFF6) else Color(0xFFF5F8FC),
                                textAlign = TextAlign.Left
                            )
                            Text(
                                text = typewriterText(annotated, displayedText.length),
                                modifier = Modifier.graphicsLayer { alpha = textEntrance.value },
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = if (isTerminal) 14.5.sp else 16.sp,
                                    lineHeight = if (isTerminal) 22.sp else 24.sp,
                                    fontFamily = if (isTerminal) FontFamily.Monospace else FontFamily.Default,
                                    fontStyle = if (isNarration) FontStyle.Italic else FontStyle.Normal
                                ),
                                color = if (isTerminal) Color(0xFFE6FFF6) else Color(0xFFF5F8FC),
                                textAlign = TextAlign.Left
                            )
                        }
                        if (dialogueScroll.maxValue > 0 && dialogueScroll.maxValue < Int.MAX_VALUE) {
                            Box(modifier = Modifier.matchParentSize()) {
                                VerticalScrollbar(
                                    adapter = rememberScrollbarAdapter(dialogueScroll),
                                    modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(5.dp),
                                    style = ScrollbarStyle(
                                        16.dp, 5.dp, RoundedCornerShape(3.dp), 150,
                                        accentColor.copy(alpha = 0.28f), accentColor.copy(alpha = 0.72f)
                                    )
                                )
                            }
                        }
                    }

                    if (choices.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .alpha(if (revealFinished) 1f else 0f)
                                .then(
                                    if (revealFinished) Modifier
                                    else Modifier.clearAndSetSemantics { }
                                ),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val heading = (
                                    dialogue.choiceHeading
                                        ?: if (isTerminal) "Terminal options"
                                        else if (dialogue.isTopicHub) "Conversation topics"
                                        else if (dialogue.isPuzzleChoice) "Choose a setting"
                                        else "Choose a response"
                                ).uppercase(Locale.getDefault())
                                Text(
                                    text = heading,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.15.sp
                                    ),
                                    color = accentColor.copy(alpha = 0.85f)
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(1.dp)
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(accentColor.copy(alpha = 0.36f), Color.Transparent)
                                            )
                                        )
                                )
                            }
                            choices.forEachIndexed { index, choice ->
                                val parsed = remember(choice.label) { parseChoiceLabel(choice.label) }
                                DialogueChoiceButton(
                                    index = index + 1,
                                    pressCycle = line.id == "w4_belt_step_1",
                                    choice = choice,
                                    parsed = parsed,
                                    onChoice = onChoice,
                                    accentColor = accentColor,
                                    enabled = revealFinished
                                )
                            }
                        }
                    }
                }

                if (showContinueChevron) {
                    Text(
                        text = "▾",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            shadow = Shadow(
                                color = accentColor.copy(alpha = 0.75f),
                                offset = Offset.Zero,
                                blurRadius = 10f
                            )
                        ),
                        color = accentColor,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 14.dp, bottom = 10.dp)
                            .graphicsLayer {
                                translationY = continueBounceY * density.density
                                alpha = continueAlpha
                            }
                            .clearAndSetSemantics { }
                    )
                }
            }
        }

        if (hasCounterpart) {
            val listenerOnRight = dialogue.counterpartOnRight
            val listenerOffsetY = 11.dp + (bustSize - listenerBustSize)
            DesktopFloatingPortraitBust(
                painter = counterpartPainter,
                speakerKey = dialogue.counterpartSpeaker.orEmpty().lowercase(Locale.ROOT),
                portraitKey = counterpartPath.orEmpty(),
                speakerContentDescription = null,
                palette = counterpartPalette,
                bustSize = listenerBustSize,
                speakerOnRight = listenerOnRight,
                dimmedListener = true,
                blendBottomRim = true,
                reduceMotion = reduceMotion,
                modifier = Modifier
                    .align(if (listenerOnRight) Alignment.TopEnd else Alignment.TopStart)
                    .padding(
                        start = if (listenerOnRight) 0.dp else 10.dp,
                        end = if (listenerOnRight) 10.dp else 0.dp
                    )
                    .offset(y = listenerOffsetY)
                    .zIndex(1.8f)
                    .testTag("dialogue-listener-portrait")
                    .clearAndSetSemantics { }
            )
        }

        if (hasPortrait) {
            DesktopFloatingPortraitBust(
                painter = portraitPainter,
                speakerKey = speakerKey,
                portraitKey = portraitPath.orEmpty(),
                speakerContentDescription = speakerLabel,
                palette = palette,
                bustSize = bustSize,
                speakerOnRight = speakerOnRight,
                dimmedListener = false,
                blendBottomRim = isStoryCloseUp,
                reduceMotion = reduceMotion,
                modifier = Modifier
                    .align(if (speakerOnRight) Alignment.TopEnd else Alignment.TopStart)
                    .padding(
                        start = if (speakerOnRight) 0.dp else 8.dp,
                        end = if (speakerOnRight) 8.dp else 0.dp
                    )
                    .offset(y = 11.dp)
                    .zIndex(2.2f)
                    .testTag("dialogue-active-portrait")
            )
        }
    }
}

@Composable
private fun DesktopBareRimSpeakerHeader(
    speaker: String,
    palette: DialogueSpeakerPalette,
    sidePadding: Dp,
    oppositePadding: Dp = 12.dp,
    alignRight: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isTerminal = palette.kind == DialoguePresentationKind.TERMINAL
    val hasEyebrow = !palette.eyebrow.isNullOrBlank()
    Row(
        modifier = modifier.padding(
            start = if (alignRight) oppositePadding else sidePadding,
            end = if (alignRight) sidePadding else oppositePadding
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (alignRight) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, palette.accent.copy(alpha = 0.65f))
                        )
                    )
            )
        }
        if (hasEyebrow) {
            Text(
                text = "▸ ${palette.eyebrow}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.3.sp,
                    shadow = Shadow(color = Color(0xF0000000), offset = Offset(0f, 2f), blurRadius = 8f)
                ),
                color = palette.accent
            )
        }
        Text(
            text = speaker,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = if (isTerminal) 15.sp else 19.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.45.sp,
                shadow = Shadow(color = Color(0xF2000000), offset = Offset(0f, 2.5f), blurRadius = 11f)
            ),
            color = if (isTerminal) Color(0xFFECFFF8) else Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!alignRight) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(palette.accent.copy(alpha = 0.65f), Color.Transparent)
                        )
                    )
            )
        }
    }
}

private val DimmedListenerColorFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            0.58f, 0f, 0f, 0f, -4f,
            0f, 0.59f, 0f, 0f, -3f,
            0f, 0f, 0.64f, 0f, 2f,
            0f, 0f, 0f, 0.90f, 0f
        )
    )
)

@Composable
private fun DesktopFloatingPortraitBust(
    painter: Painter,
    speakerKey: String,
    portraitKey: String,
    speakerContentDescription: String?,
    palette: DialogueSpeakerPalette,
    bustSize: Dp,
    speakerOnRight: Boolean = false,
    dimmedListener: Boolean = false,
    blendBottomRim: Boolean = false,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    var previousSpeakerKey by remember { mutableStateOf<String?>(null) }
    var previousPortraitKey by remember { mutableStateOf<String?>(null) }
    val slideX = remember { Animatable(0f) }
    val fadeAlpha = remember { Animatable(1f) }

    LaunchedEffect(speakerKey, portraitKey, speakerOnRight, dimmedListener, reduceMotion) {
        if (reduceMotion) {
            slideX.snapTo(0f)
            fadeAlpha.snapTo(1f)
            previousSpeakerKey = speakerKey
            previousPortraitKey = portraitKey
            return@LaunchedEffect
        }
        val firstEntrance = previousSpeakerKey == null
        val speakerChanged = !firstEntrance && previousSpeakerKey != speakerKey
        val expressionChanged = !firstEntrance && !speakerChanged && previousPortraitKey != portraitKey
        previousSpeakerKey = speakerKey
        previousPortraitKey = portraitKey
        val slideOffset = if (speakerOnRight) 10f else -10f
        when {
            firstEntrance -> {
                slideX.snapTo(if (dimmedListener) slideOffset * 0.5f else slideOffset)
                fadeAlpha.snapTo(0f)
                launch { slideX.animateTo(0f, tween(220, easing = FastOutSlowInEasing)) }
                launch { fadeAlpha.animateTo(1f, tween(220, easing = FastOutSlowInEasing)) }
            }
            speakerChanged && !dimmedListener -> {
                slideX.snapTo(slideOffset)
                fadeAlpha.snapTo(0f)
                launch { slideX.animateTo(0f, tween(160, easing = FastOutSlowInEasing)) }
                launch { fadeAlpha.animateTo(1f, tween(160, easing = FastOutSlowInEasing)) }
            }
            expressionChanged -> {
                slideX.snapTo(0f)
                fadeAlpha.snapTo(0.75f)
                fadeAlpha.animateTo(1f, tween(120, easing = FastOutSlowInEasing))
            }
            else -> {
                slideX.snapTo(0f)
                fadeAlpha.snapTo(1f)
            }
        }
    }

    Box(
        modifier = modifier
            .size(bustSize)
            .graphicsLayer {
                translationX = slideX.value * density.density
                alpha = fadeAlpha.value
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp)
                .size(width = bustSize * 0.86f, height = bustSize * 0.56f)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            if (dimmedListener) palette.glow.copy(alpha = palette.glow.alpha * 0.35f) else palette.glow,
                            Color.Transparent
                        )
                    )
                )
        )
        val imageModifier = if (blendBottomRim) {
            Modifier
                .size(bustSize)
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.78f to Color.Transparent,
                            1.0f to Color(0x8C060910)
                        ),
                        blendMode = BlendMode.SrcAtop
                    )
                }
        } else {
            Modifier.size(bustSize)
        }
        Image(
            painter = painter,
            contentDescription = speakerContentDescription,
            alignment = Alignment.BottomCenter,
            contentScale = ContentScale.Fit,
            colorFilter = if (dimmedListener) DimmedListenerColorFilter else null,
            modifier = imageModifier
        )
    }
}

@Composable
private fun DialogueChoiceButton(
    index: Int,
    pressCycle: Boolean,
    choice: DialogueChoiceUi,
    parsed: ParsedChoiceLabel,
    onChoice: (String) -> Unit,
    accentColor: Color,
    enabled: Boolean
) {
    val favorGold = Color(0xFFFFD166)
    val isFavor = choice.isFavorOrReward && !choice.isVisited && !choice.isExit
    val isVisited = choice.isVisited && !choice.isExit
    val tint = when {
        choice.isExit -> Color.White.copy(alpha = 0.48f)
        isFavor -> favorGold
        isVisited -> accentColor.copy(alpha = 0.52f)
        else -> accentColor
    }
    val containerColor = when {
        choice.isExit -> Color.White.copy(alpha = 0.02f)
        isFavor -> favorGold.copy(alpha = 0.14f)
        isVisited -> Color.White.copy(alpha = 0.04f)
        else -> Color.White.copy(alpha = 0.06f)
    }
    val borderColor = when {
        choice.isExit -> Color.White.copy(alpha = 0.14f)
        isFavor -> favorGold.copy(alpha = 0.62f)
        isVisited -> accentColor.copy(alpha = 0.16f)
        else -> accentColor.copy(alpha = 0.38f)
    }
    val textColor = when {
        choice.isExit -> Color.White.copy(alpha = 0.64f)
        isVisited -> Color.White.copy(alpha = 0.54f)
        else -> Color(0xFFF5F8FC)
    }
    val visibleTags = remember(parsed.tags) { parsed.tags.filter { it != ChoiceTag.ACTION } }

    Surface(
        onClick = { onChoice(choice.id) },
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().desktopPointerHover(),
        color = containerColor,
        border = BorderStroke(if (isFavor) 1.2.dp else 1.dp, borderColor),
        shape = RoundedCornerShape(11.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (!choice.isExit) {
                        Modifier.background(
                            Brush.horizontalGradient(
                                listOf(tint.copy(alpha = if (isFavor) 0.14f else 0.09f), Color.Transparent)
                            )
                        )
                    } else Modifier
                )
                .padding(horizontal = 13.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Text(
                text = if (choice.isExit) "←" else if (isFavor) "✦" else "$index.",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = tint
            )
            if (pressCycle) com.example.starborn.ui.PressFrame(choice.id)
            Text(
                text = parsed.text,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 14.5.sp,
                    fontWeight = if (isFavor) FontWeight.SemiBold else FontWeight.Medium,
                    fontStyle = if (ChoiceTag.ACTION in parsed.tags) FontStyle.Italic else FontStyle.Normal
                ),
                color = textColor
            )
            visibleTags.forEach { tag ->
                DesktopChoiceTagMicroBadge(tag)
            }
            if (isFavor && visibleTags.none { it == ChoiceTag.QUEST || it == ChoiceTag.SHOP }) {
                DesktopChoiceMicroPill(label = "FAVOR", color = favorGold)
            } else if (isVisited) {
                Text(
                    text = "✓",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = accentColor.copy(alpha = 0.58f)
                )
            }
        }
    }
}

@Composable
private fun DesktopChoiceTagMicroBadge(tag: ChoiceTag) {
    val (label, color) = when (tag) {
        ChoiceTag.ACTION -> "ACTION" to Color(0xFFB9DCD5)
        ChoiceTag.QUEST -> "QUEST" to Color(0xFF4ADE80)
        ChoiceTag.TUTORIAL -> "GUIDE" to Color(0xFF60A5FA)
        ChoiceTag.MILESTONE -> "STORY" to Color(0xFFC084FC)
        ChoiceTag.SHOP -> "SHOP" to Color(0xFFFBBF24)
    }
    DesktopChoiceMicroPill(label = label, color = color)
}

@Composable
private fun DesktopChoiceMicroPill(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.18f),
        border = BorderStroke(0.9.dp, color.copy(alpha = 0.62f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.6.sp
            ),
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
        )
    }
}

private data class ParsedChoiceLabel(
    val text: String,
    val tags: List<ChoiceTag>
)

private enum class ChoiceTag { QUEST, TUTORIAL, MILESTONE, SHOP, ACTION }

private fun parseChoiceLabel(raw: String): ParsedChoiceLabel {
    var remaining = raw.trim()
    val tags = mutableListOf<ChoiceTag>()
    val bracketRegex = Regex("^\\s*\\[(.*?)\\]\\s*")
    while (true) {
        val match = bracketRegex.find(remaining) ?: break
        val tagText = match.groupValues[1].trim().lowercase(Locale.getDefault())
        val tag = tagText.toChoiceTag()
        if (tag == null) {
            tags += ChoiceTag.ACTION
            remaining = listOf(match.groupValues[1].trim(), remaining.removeRange(match.range).trim())
                .filter { it.isNotBlank() }
                .joinToString(" ")
            break
        }
        tags += tag
        remaining = remaining.removeRange(match.range).trimStart()
    }
    if (tags.isEmpty()) {
        val lowered = remaining.lowercase(Locale.getDefault())
        when {
            "quest" in lowered -> tags += ChoiceTag.QUEST
            "tutorial" in lowered -> tags += ChoiceTag.TUTORIAL
            "milestone" in lowered -> tags += ChoiceTag.MILESTONE
            "shop" in lowered || "trade" in lowered || "contraband" in lowered || "wares" in lowered -> tags += ChoiceTag.SHOP
        }
    }
    val cleaned = remaining.removePrefix("-").trimStart()
    return ParsedChoiceLabel(text = cleaned.ifBlank { raw }, tags = tags.distinct())
}

private fun String.toChoiceTag(): ChoiceTag? = when (this.lowercase(Locale.getDefault())) {
    "action" -> ChoiceTag.ACTION
    "quest" -> ChoiceTag.QUEST
    "tutorial" -> ChoiceTag.TUTORIAL
    "milestone" -> ChoiceTag.MILESTONE
    "shop", "trade" -> ChoiceTag.SHOP
    else -> null
}

internal enum class DialogueVoiceProfile(
    val cuePrefix: String?,
    val basePitch: Float = 1.0f
) {
    NOVA("voice_murmur_nova", basePitch = 1.12f),
    ORION("voice_murmur_orion", basePitch = 0.90f),
    ZEKE("voice_murmur_zeke", basePitch = 0.82f),
    GH0ST("voice_murmur_gh0st", basePitch = 1.22f),
    FEMALE("voice_murmur_female", basePitch = 1.08f),
    MALE("voice_murmur_male", basePitch = 0.94f),
    MACHINE("voice_murmur_machine"),
    NONE(null);

    fun randomCue(random: Random): String {
        val prefix = cuePrefix ?: return ""
        val variant = random.nextInt(1, 5)
        return "${prefix}_${variant.toString().padStart(2, '0')}"
    }

    fun calculateCelestePitch(index: Int, fullText: String, random: Random): Float {
        if (cuePrefix == null) return 1.0f
        val wave = kotlin.math.sin(index.toDouble() * 0.72).toFloat() * 0.12f
        val endChar = fullText.trimEnd().lastOrNull()
        val distToEnd = fullText.length - index
        val cadence = when {
            endChar == '?' && distToEnd < 14 -> {
                0.16f * (1f - (distToEnd.toFloat() / 14f).coerceIn(0f, 1f))
            }
            endChar == '!' -> 0.08f
            else -> 0f
        }
        val jitter = (random.nextFloat() * 2f - 1f) * 0.035f
        return (basePitch * (1.0f + wave + cadence + jitter)).coerceIn(0.6f, 1.8f)
    }

    companion object {
        fun forSpeaker(speaker: String): DialogueVoiceProfile {
            val normalized = speaker.trim().lowercase(Locale.getDefault())
            return when (normalized) {
                "nova",
                "player" -> NOVA

                "???",
                "orion" -> ORION

                "zeke" -> ZEKE

                "gh0st",
                "ghost" -> GH0ST

                "maddie",
                "ellie",
                "mika",
                "elara",
                "gardener",
                "caretaker iva",
                "doctor sera",
                "juno",
                "pasha",
                "rana",
                "sima",
                "schoolteacher kasey" -> FEMALE

                "system",
                "lab terminal" -> NONE

                "maintenance bot",
                "sentinel-3" -> MACHINE

                "vale",
                "arden vale" -> MALE

                else -> MALE
            }
        }
    }
}

private fun shouldPlayMurmur(text: String, index: Int): Boolean {
    val char = text[index]
    if (!char.isLetterOrDigit()) return false
    val spokenCharsBefore = text.take(index).count { it.isLetterOrDigit() }
    return spokenCharsBefore % 3 == 0
}

private fun revealDelayMs(char: Char): Long = when (char) {
    '.', '!', '?' -> 95L
    ',', ';', ':' -> 55L
    else -> 26L
}
