package com.example.starborn.feature.exploration.ui

import com.example.starborn.ui.MemorySound
import com.example.starborn.ui.MemorySoundCaption
import com.example.starborn.ui.components.maestroTag
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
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
import com.example.starborn.feature.exploration.viewmodel.DialogueChoiceUi
import com.example.starborn.feature.exploration.viewmodel.DialogueSceneMode
import com.example.starborn.feature.exploration.viewmodel.DialogueUi
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import com.example.starborn.ui.background.rememberCachedAssetPainterOrNull
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.random.Random

@Composable
fun DialogueOverlay(
    dialogue: DialogueUi,
    choices: List<DialogueChoiceUi>,
    onAdvance: () -> Unit,
    onChoice: (String) -> Unit,
    onPlayVoice: (String) -> Unit,
    onPlayMurmur: (String, Float) -> Unit = { _, _ -> },
    onRevealFinished: () -> Unit = {},
    revealAllRequest: Int = 0,
    canDismissByTap: Boolean = true,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val line = dialogue.line
    val memorySound = MemorySound.forCue(line.voiceCue)
    val formatted = remember(line.text) { formatDialogueText(line.text) }
    val fullText = formatted.displayText
    val textScroll = rememberScrollState()
    val choiceScroll = rememberScrollState()
    val density = LocalDensity.current
    val cueClearancePx = with(density) { 28.dp.roundToPx() }
    val scrollScope = rememberCoroutineScope()
    var textLayout by remember(line.id, fullText) { mutableStateOf<TextLayoutResult?>(null) }
    var textViewportHeight by remember { mutableIntStateOf(0) }
    LaunchedEffect(line.id, fullText) {
        textScroll.scrollTo(0)
        choiceScroll.scrollTo(0)
    }
    val context = LocalContext.current.applicationContext
    val settingsStore = remember(context) { com.example.starborn.data.local.UserSettingsStore(context) }
    val userSettings by settingsStore.settings.collectAsState(
        initial = com.example.starborn.data.local.UserSettings()
    )
    val reduceMotion = userSettings.disableScreenshake || userSettings.disableFlashes
    val effectiveTextSpeed = userSettings.textSpeed.coerceIn(0.5f, 4f)
    val instantText = dialogue.skipTypewriter || effectiveTextSpeed >= 3.5f
    var revealedCount by remember(line.id, fullText, instantText) {
        mutableIntStateOf(if (instantText) fullText.length else 0)
    }
    val textEntrance = remember(line.id, fullText, instantText, reduceMotion) {
        Animatable(if (instantText || reduceMotion) 1f else 0f)
    }
    LaunchedEffect(line.id, fullText, instantText, reduceMotion) {
        if (!instantText && !reduceMotion) {
            textEntrance.animateTo(1f, tween(durationMillis = 120))
        }
    }
    val revealFinished = revealedCount >= fullText.length
    val displayedText = fullText.take(revealedCount.coerceIn(0, fullText.length))
    val lastVisibleCharacter = displayedText.indexOfLast { !it.isWhitespace() }
    val showTextCue = textScroll.canScrollForward && textViewportHeight > 0 &&
        textScroll.value < textScroll.maxValue - cueClearancePx &&
        lastVisibleCharacter >= 0 &&
        textLayout?.let { layout ->
            val offset = lastVisibleCharacter.coerceAtMost((layout.layoutInput.text.length - 1).coerceAtLeast(0))
            layout.getLineBottom(layout.getLineForOffset(offset)) > textViewportHeight + textScroll.value
        } == true
    val voiceProfile = remember(line.speaker) { DialogueVoiceProfile.forSpeaker(line.speaker) }
    val latestOnPlayMurmur by rememberUpdatedState(onPlayMurmur)
    val latestOnRevealFinished by rememberUpdatedState(onRevealFinished)
    val latestTextSpeed by rememberUpdatedState(effectiveTextSpeed)

    val handleDismiss = onDismiss ?: if (canDismissByTap && choices.isEmpty()) onAdvance else null
    if (handleDismiss != null) {
        BackHandler(enabled = true) {
            if (!revealFinished) {
                revealedCount = fullText.length
            } else {
                handleDismiss()
            }
        }
    }

    LaunchedEffect(line.id, fullText, voiceProfile, instantText) {
        if (instantText || fullText.isBlank()) {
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
                latestOnPlayMurmur(voiceProfile.randomCue(random), voiceProfile.randomPitch(random))
            }
            val scaledDelay = (revealDelayMs(char) / latestTextSpeed).toLong().coerceAtLeast(6L)
            delay(scaledDelay)
        }
    }

    LaunchedEffect(line.id, revealFinished) {
        if (revealFinished) {
            latestOnRevealFinished()
        }
    }

    LaunchedEffect(line.id, revealAllRequest) {
        if (revealAllRequest > 0) revealedCount = fullText.length
    }

    val portraitPath = remember(dialogue.portrait) {
        dialogue.portrait?.takeIf { it.isNotBlank() }
    }
    val loadedPortraitPainter = rememberCachedAssetPainterOrNull(portraitPath, trimTransparentPadding = true)
    var lastPortraitSpeaker by remember { mutableStateOf<String?>(null) }
    var lastLoadedPortraitPainter by remember { mutableStateOf<Painter?>(null) }
    val speakerLabel = (dialogue.displaySpeaker ?: line.speaker).trim()
    val currentSpeakerKey = speakerLabel.lowercase(Locale.ROOT)
    if (loadedPortraitPainter != null) {
        lastPortraitSpeaker = currentSpeakerKey
        lastLoadedPortraitPainter = loadedPortraitPainter
    } else if (lastPortraitSpeaker != currentSpeakerKey) {
        lastPortraitSpeaker = currentSpeakerKey
        lastLoadedPortraitPainter = null
    }
    val portraitPainter = loadedPortraitPainter ?: lastLoadedPortraitPainter
    val hasPortrait = portraitPath != null

    val isRadio = dialogue.isRadioTransmission ||
        portraitPath?.contains("comms_radio", ignoreCase = true) == true ||
        line.id.contains("_comms_", ignoreCase = true)
    val palette = remember(speakerLabel, hasPortrait, isRadio) {
        resolveDialogueSpeakerPalette(speaker = speakerLabel, hasPortrait = hasPortrait, isRadio = isRadio)
    }
    val accentColor = palette.accent
    val isTerminal = palette.kind == DialoguePresentationKind.TERMINAL
    val isNarration = palette.kind == DialoguePresentationKind.NARRATION
    val isStoryCloseUp = hasPortrait && !isRadio && dialogue.sceneMode != DialogueSceneMode.ROUTINE
    val speakerOnRight = isStoryCloseUp && dialogue.speakerOnRight

    val tapToAdvanceAllowed = canDismissByTap && (choices.isEmpty() || !revealFinished)
    val tapInteraction = remember { MutableInteractionSource() }
    val containerModifier = Modifier
        .fillMaxWidth()
        .maestroTag(if (tapToAdvanceAllowed) "dialogue-advance" else "dialogue-choice-prompt")
        .semantics { contentDescription = if (tapToAdvanceAllowed) "Dialogue Popup. Tap to continue" else "Dialogue Popup" }
        .let { base ->
            if (tapToAdvanceAllowed) {
                base.clickable(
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

    val largeText = density.fontScale >= 1.25f
    val listener = dialogue.counterpartPortrait?.takeIf {
        isStoryCloseUp && !compact && dialogue.sceneMode == DialogueSceneMode.INTIMATE_DUAL
    }
    // Leave the center clear for the speaker name even on 320 dp phones.
    val window = LocalWindowInfo.current.containerSize
    val dualSize = ((with(density) { window.width.toDp() } - if (largeText) 152.dp else 124.dp) / 2)
        .coerceIn(72.dp, 136.dp)
    val bustSize: Dp = when {
        !hasPortrait -> 0.dp
        compact -> if (isStoryCloseUp) 90.dp else 84.dp
        listener != null -> dualSize
        isStoryCloseUp && choices.isNotEmpty() -> if (largeText) 118.dp else 128.dp
        isStoryCloseUp -> if (largeText) 134.dp else 146.dp
        choices.isNotEmpty() -> 112.dp
        else -> 130.dp
    }
    val bustTopOffset = 11.dp
    val bustOverlapIntoCard = 12.dp
    val portraitTextClearance = 8.dp
    val cardTopOffset = when {
        hasPortrait -> bustTopOffset + bustSize - bustOverlapIntoCard
        !isNarration && speakerLabel.isNotBlank() -> 28.dp
        else -> 0.dp
    }
    val maximumCardHeight = (with(density) { window.height.toDp() } - cardTopOffset - 132.dp)
        .coerceAtLeast(210.dp)

    // Reserve the final text width from the first glyph. Only the arrow's visibility changes.
    val reserveChevron = choices.isEmpty() && canDismissByTap && !compact
    val showContinueChevron = reserveChevron && revealFinished
    val continueBounceY = if (showContinueChevron && !reduceMotion) {
        val transition = rememberInfiniteTransition(label = "dialogueContinuePulse")
        val y by transition.animateFloat(
            initialValue = 0f,
            targetValue = 3f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dialogueContinueBounceY"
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
            .padding(horizontal = if (compact) 0.dp else 10.dp, vertical = 2.dp)
    ) {
        // Bare Rim Speaker Name perched directly above the top rim of the card (no pill, no Replay button)
        if (!isNarration && speakerLabel.isNotBlank()) {
            BareRimSpeakerHeader(
                speaker = speakerLabel,
                palette = palette,
                sidePadding = if (hasPortrait) bustSize + 10.dp else 10.dp,
                alignRight = speakerOnRight,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(
                        top = (cardTopOffset - if (largeText) 36.dp else 27.dp).coerceAtLeast(0.dp),
                        start = if (speakerOnRight) 10.dp else 0.dp,
                        end = if (speakerOnRight) 0.dp else 10.dp
                    )
                    .zIndex(1f)
            )
        }

        // Main Dialogue Card
        Surface(
            modifier = containerModifier
                .padding(top = cardTopOffset)
                .zIndex(1f),
            color = Color.Transparent,
            contentColor = Color(0xFFF5F8FC),
            shadowElevation = if (compact) 4.dp else 12.dp,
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
                    .heightIn(max = maximumCardHeight)
            ) {
                // Restrained glowing accent rim along top edge of card
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .padding(
                            start = if (hasPortrait && !speakerOnRight) bustSize + 8.dp else 18.dp,
                            end = if (hasPortrait && speakerOnRight) bustSize + 8.dp else 18.dp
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
                            start = 16.dp,
                            top = if (hasPortrait) bustOverlapIntoCard + portraitTextClearance else 14.dp,
                            end = 16.dp,
                            bottom = if (reserveChevron) 15.dp else 14.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (memorySound != null) MemorySoundCaption(memorySound, reduceMotion)
                    com.example.starborn.ui.CutterQuota(line.id, reduceMotion)
                    dialogue.remainingBridgePieces?.let { remaining ->
                        com.example.starborn.ui.MemoryCrossing(remaining)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(
                                min = if (isStoryCloseUp && !compact && choices.isEmpty()) {
                                    if (largeText) 186.dp else 126.dp
                                } else 0.dp,
                                max = if (compact) 110.dp else 240.dp
                            )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onSizeChanged { textViewportHeight = it.height }
                                .verticalScroll(textScroll)
                                .padding(
                                    end = if (reserveChevron) 16.dp else 0.dp,
                                    bottom = if (textLayout?.size?.height?.let { it > textViewportHeight } == true) 28.dp else 0.dp
                                )
                                .pointerInput(fullText, revealFinished) {
                                    if (!revealFinished) awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                        var moved = false
                                        var event = awaitPointerEvent(PointerEventPass.Initial)
                                        while (true) {
                                            if (event.changes.any { (it.position - down.position).getDistance() > viewConfiguration.touchSlop }) moved = true
                                            if (event.changes.none { it.pressed }) break
                                            event = awaitPointerEvent(PointerEventPass.Initial)
                                        }
                                        if (!moved) {
                                            event.changes.forEach { it.consume() }
                                            revealedCount = fullText.length
                                        }
                                    }
                                }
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
                                                    fontSize = 16.5.sp
                                                ),
                                                start,
                                                end
                                            )
                                        }
                                    }
                                }
                            }
                            val baseBodyStyle = MaterialTheme.typography.bodyLarge
                            Text(
                                text = typewriterText(annotated, displayedText.length),
                                style = baseBodyStyle.copy(
                                    fontSize = if (isTerminal) 16.sp else 18.sp,
                                    lineHeight = if (isTerminal) 23.sp else 26.sp,
                                    fontFamily = if (isTerminal) FontFamily.Monospace else baseBodyStyle.fontFamily,
                                    fontStyle = if (isNarration) FontStyle.Italic else FontStyle.Normal
                                ),
                                color = if (isTerminal) Color(0xFFE6FFF6) else Color(0xFFF5F8FC),
                                textAlign = TextAlign.Left,
                                modifier = Modifier.graphicsLayer { alpha = textEntrance.value },
                                onTextLayout = { textLayout = it }
                            )
                        }
                        ScrollContinuationCue(
                            visible = showTextCue,
                            accentColor = accentColor,
                            description = "Scroll for more dialogue",
                            tag = "dialogue-more-text",
                            onClick = {
                                scrollScope.launch {
                                    textScroll.animateScrollTo(
                                        (textScroll.value + textViewportHeight * 0.7f).toInt().coerceAtMost(textScroll.maxValue)
                                    )
                                }
                            },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }

                    if (choices.isNotEmpty()) {
                        val choiceViewportMaxHeight = 290.dp
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .heightIn(max = choiceViewportMaxHeight)
                        ) {
                            // Measure the unscrolled responses against the whole viewport. Keep the
                            // cue outside the touch area of the last visible response.
                            var responseHeight by remember { mutableIntStateOf(0) }
                            val needsCue = responseHeight > constraints.maxHeight
                            // Scrolling the final label into view can leave only its bottom inset.
                            val labelInset = with(density) { 12.dp.roundToPx() }
                            Column(
                                modifier = Modifier
                                    .padding(bottom = if (needsCue) 44.dp else 0.dp)
                                    .verticalScroll(choiceScroll)
                                    .onSizeChanged { responseHeight = it.height }
                                    .alpha(if (revealFinished) 1f else 0f)
                                    .then(
                                        if (revealFinished) Modifier
                                        else Modifier.clearAndSetSemantics { }
                                    ),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 1.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val choiceSectionHeading = remember(dialogue.choiceHeading, dialogue.isTopicHub, dialogue.isPuzzleChoice, isTerminal) {
                                        val raw = dialogue.choiceHeading
                                            ?: if (isTerminal) "Terminal options"
                                            else if (dialogue.isTopicHub) "Conversation topics"
                                            else if (dialogue.isPuzzleChoice) "Choose a setting"
                                            else "Choose a response"
                                        raw.uppercase(Locale.getDefault())
                                    }
                                    Text(
                                        text = choiceSectionHeading,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 12.sp,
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
                                choices.forEach { choice ->
                                    val parsed = remember(choice.label) { parseChoiceLabel(choice.label) }
                                    DialogueChoiceButton(
                                        pressCycle = line.id == "w4_belt_step_1",
                                        choice = choice,
                                        parsed = parsed,
                                        onChoice = onChoice,
                                        accentColor = accentColor,
                                        enabled = revealFinished
                                    )
                                }
                            }
                            ScrollContinuationCue(
                                visible = revealFinished && needsCue &&
                                    choiceScroll.maxValue - choiceScroll.value > labelInset,
                                accentColor = accentColor,
                                description = "Scroll for more responses",
                                tag = "dialogue-more-responses",
                                onClick = {
                                    scrollScope.launch {
                                        choiceScroll.animateScrollTo(
                                            (choiceScroll.value + choiceScroll.viewportSize * 0.7f).toInt().coerceAtMost(choiceScroll.maxValue)
                                        )
                                    }
                                },
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }
                }

                // Understated pulsing chevron signaling ready-to-continue
                if (showContinueChevron) {
                    Text(
                        text = "▾",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 17.sp,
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
                            .padding(end = 12.dp, bottom = 8.dp)
                            .graphicsLayer {
                                translationY = continueBounceY * density.density
                                alpha = continueAlpha
                            }
                            .clearAndSetSemantics { }
                    )
                }
            }
        }

        if (listener != null) {
            val right = dialogue.counterpartOnRight
            FloatingPortraitBust(
                painter = rememberCachedAssetPainterOrNull(listener, trimTransparentPadding = true),
                speakerKey = dialogue.counterpartSpeaker.orEmpty(),
                portraitKey = listener,
                speakerContentDescription = dialogue.counterpartSpeaker.orEmpty(),
                palette = palette,
                bustSize = bustSize - 10.dp,
                speakerOnRight = right,
                dimmedListener = true,
                blendBottomRim = true,
                reduceMotion = true,
                modifier = Modifier.align(if (right) Alignment.TopEnd else Alignment.TopStart)
                    .padding(horizontal = 6.dp).offset(y = bustTopOffset + 10.dp)
                    .zIndex(2f).maestroTag("dialogue-listener-portrait")
            )
        }

        // Unboxed Floating Transparent Character Bust rising freely over top corner of the card
        if (hasPortrait) {
            FloatingPortraitBust(
                painter = portraitPainter,
                speakerKey = currentSpeakerKey,
                portraitKey = portraitPath.orEmpty(),
                speakerContentDescription = speakerLabel,
                palette = palette,
                bustSize = bustSize,
                speakerOnRight = speakerOnRight,
                blendBottomRim = isStoryCloseUp,
                reduceMotion = reduceMotion,
                modifier = Modifier
                    .align(if (speakerOnRight) Alignment.TopEnd else Alignment.TopStart)
                    .padding(
                        start = if (speakerOnRight) 0.dp else 6.dp,
                        end = if (speakerOnRight) 6.dp else 0.dp
                    )
                    .offset(y = bustTopOffset)
                    .maestroTag("dialogue-active-portrait").zIndex(2f)
            )
        }
    }
}

@Composable
private fun BareRimSpeakerHeader(
    speaker: String,
    palette: DialogueSpeakerPalette,
    sidePadding: Dp,
    alignRight: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isTerminal = palette.kind == DialoguePresentationKind.TERMINAL
    val hasEyebrow = !palette.eyebrow.isNullOrBlank()
    Row(
        modifier = modifier.padding(
            start = if (alignRight) 0.dp else sidePadding,
            end = if (alignRight) sidePadding else 0.dp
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
                            listOf(
                                Color.Transparent,
                                palette.accent.copy(alpha = 0.65f)
                            )
                        )
                    )
            )
        }
        if (hasEyebrow) {
            Text(
                text = "▸ ${palette.eyebrow}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.3.sp,
                    shadow = Shadow(
                        color = Color(0xF0000000),
                        offset = Offset(0f, 2f),
                        blurRadius = 8f
                    )
                ),
                color = palette.accent
            )
        }
        Text(
            text = speaker,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = if (isTerminal) 17.sp else 20.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.45.sp,
                shadow = Shadow(
                    color = Color(0xF2000000),
                    offset = Offset(0f, 2.5f),
                    blurRadius = 11f
                )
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
                            listOf(
                                palette.accent.copy(alpha = 0.65f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }
    }
}

private val InactiveListenerColorFilter: ColorFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            0.70f, 0f, 0f, 0f, -3f,
            0f, 0.71f, 0f, 0f, -2f,
            0f, 0f, 0.75f, 0f, 2f,
            0f, 0f, 0f, 0.92f, 0f
        )
    ).apply {
        timesAssign(ColorMatrix().apply { setToSaturation(0.55f) })
    }
)

@Composable
private fun FloatingPortraitBust(
    painter: Painter?,
    speakerKey: String,
    portraitKey: String,
    speakerContentDescription: String,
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

    LaunchedEffect(speakerKey, portraitKey, speakerOnRight, reduceMotion) {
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
                slideX.snapTo(slideOffset)
                fadeAlpha.snapTo(0f)
                launch { slideX.animateTo(0f, tween(220, easing = FastOutSlowInEasing)) }
                launch { fadeAlpha.animateTo(1f, tween(220, easing = FastOutSlowInEasing)) }
            }
            speakerChanged -> {
                slideX.snapTo(slideOffset)
                fadeAlpha.snapTo(0f)
                launch { slideX.animateTo(0f, tween(160, easing = FastOutSlowInEasing)) }
                launch { fadeAlpha.animateTo(1f, tween(160, easing = FastOutSlowInEasing)) }
            }
            expressionChanged -> {
                slideX.snapTo(0f)
                fadeAlpha.snapTo(0.72f)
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
        // Soft shoulder-level ambient halo behind the transparent bust
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp)
                .size(width = bustSize * 0.86f, height = bustSize * 0.56f)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            if (dimmedListener) palette.glow.copy(alpha = palette.glow.alpha * 0.30f) else palette.glow,
                            Color.Transparent
                        )
                    )
                )
        )
        if (painter != null) {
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
                colorFilter = if (dimmedListener) InactiveListenerColorFilter else null,
                modifier = imageModifier
            )
        }
    }
}

@Composable
private fun DialogueChoiceButton(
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
    val leadingGlyph = when {
        choice.isExit -> "←"
        isFavor -> "✦"
        else -> "▸"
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
        modifier = Modifier.fillMaxWidth(),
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
                .padding(horizontal = 12.dp, vertical = 9.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Text(
                text = leadingGlyph,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = tint
            )
            if (pressCycle) com.example.starborn.ui.PressFrame(choice.id)
            Text(
                text = parsed.text,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 16.5.sp,
                    lineHeight = 22.sp,
                    fontWeight = if (isFavor) FontWeight.SemiBold else FontWeight.Medium,
                    fontStyle = if (ChoiceTag.ACTION in parsed.tags) FontStyle.Italic else FontStyle.Normal
                ),
                color = textColor
            )
            visibleTags.forEach { tag ->
                ChoiceTagMicroBadge(tag)
            }
            if (isFavor && visibleTags.none { it == ChoiceTag.QUEST || it == ChoiceTag.SHOP }) {
                ChoiceMicroPill(label = "FAVOR", color = favorGold)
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
private fun ChoiceTagMicroBadge(tag: ChoiceTag) {
    val (label, color) = when (tag) {
        ChoiceTag.ACTION -> "ACTION" to Color(0xFFB9DCD5)
        ChoiceTag.QUEST -> "QUEST" to Color(0xFF4ADE80)
        ChoiceTag.TUTORIAL -> "GUIDE" to Color(0xFF60A5FA)
        ChoiceTag.MILESTONE -> "STORY" to Color(0xFFC084FC)
        ChoiceTag.SHOP -> "SHOP" to Color(0xFFFBBF24)
    }
    ChoiceMicroPill(label = label, color = color)
}

@Composable
private fun ChoiceMicroPill(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.18f),
        border = BorderStroke(0.9.dp, color.copy(alpha = 0.62f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.6.sp
            ),
            color = color,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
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
            remaining = listOf(match.groupValues[1].trim(), remaining.removeRange(match.range).trim()).filter { it.isNotBlank() }.joinToString(" ")
            break
        }
        tags += tag
        remaining = remaining.removeRange(match.range).trimStart()
    }
    if (tags.isEmpty()) {
        val lowered = remaining.lowercase(Locale.getDefault())
        when {
            Regex("\\bquest\\b").containsMatchIn(lowered) -> tags += ChoiceTag.QUEST
            Regex("\\btutorial\\b").containsMatchIn(lowered) -> tags += ChoiceTag.TUTORIAL
            Regex("\\bmilestone\\b").containsMatchIn(lowered) -> tags += ChoiceTag.MILESTONE
            Regex("\\b(shop|trade|contraband|wares|buy|sell)\\b").containsMatchIn(lowered) -> tags += ChoiceTag.SHOP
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
    private val cuePrefix: String?,
    private val basePitch: Float = 1.0f
) {
    NOVA("voice_murmur_female", 1.06f),
    ORION("voice_murmur_male", 0.94f),
    ZEKE("voice_murmur_male", 0.85f),
    GH0ST("voice_murmur_male", 1.14f),
    FEMALE("voice_murmur_female", 1.00f),
    MALE("voice_murmur_male", 0.96f),
    MACHINE("voice_murmur_machine", 1.00f),
    NONE(null, 1.0f);

    fun randomCue(random: Random): String {
        val prefix = cuePrefix ?: return ""
        val variant = random.nextInt(1, 5)
        return "${prefix}_${variant.toString().padStart(2, '0')}"
    }

    fun randomPitch(random: Random): Float {
        val jitter = (random.nextFloat() * 2f - 1f) * 0.04f
        return (basePitch + jitter).coerceIn(0.75f, 1.35f)
    }

    companion object {
        fun forSpeaker(speaker: String): DialogueVoiceProfile {
            val normalized = speaker.trim().lowercase(Locale.getDefault())
            return when (normalized) {
                "nova",
                "player" -> NOVA

                "???",
                "????",
                "orion" -> ORION

                "zeke",
                "ollie" -> ZEKE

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
                "schoolteacher kasey",
                "pam",
                "megan",
                "evelyn",
                "selene",
                "angela",
                "kasey",
                "nancy" -> FEMALE

                "sentinel-3" -> MACHINE

                "system",
                "lab terminal",
                "maintenance bot",
                "stasis console",
                "source gate console",
                "rebel terminal",
                "prism controls",
                "dock interlock",
                "mural array",
                "vent scanner",
                "oliver",
                "penny",
                "meeko",
                "charlie" -> NONE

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
