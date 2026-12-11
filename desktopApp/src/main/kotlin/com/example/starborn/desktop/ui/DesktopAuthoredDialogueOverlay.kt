package com.example.starborn.desktop.ui

import com.example.starborn.shared.ui.typewriterText

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.ScrollbarStyle
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.starborn.desktop.DesktopAppServices
import androidx.compose.ui.graphics.painter.Painter
import com.example.starborn.feature.exploration.viewmodel.DialogueChoiceUi
import com.example.starborn.feature.exploration.viewmodel.DialogueUi
import kotlinx.coroutines.delay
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
    modifier: Modifier = Modifier
) {
    val line = dialogue.line
    val fullText = line.text
    var revealedCount by remember(line.id, fullText) { mutableIntStateOf(0) }
    val textEntrance = remember(line.id, fullText) { Animatable(0f) }
    LaunchedEffect(line.id, fullText) {
        textEntrance.animateTo(1f, tween(durationMillis = 120))
    }
    val revealFinished = revealedCount >= fullText.length
    val displayedText = fullText.take(revealedCount.coerceIn(0, fullText.length))
    val voiceProfile = remember(line.speaker) { DialogueVoiceProfile.forSpeaker(line.speaker) }
    val latestOnPlayMurmur by rememberUpdatedState(onPlayMurmur)
    val latestOnPlayMurmurWithPitch by rememberUpdatedState(onPlayMurmurWithPitch)
    val latestOnRevealFinished by rememberUpdatedState(onRevealFinished)

    val settings by services.userSettingsStore.settings.collectAsState(initial = com.example.starborn.data.local.UserSettings())
    val textSpeed = settings.textSpeed

    LaunchedEffect(line.id, fullText, voiceProfile, textSpeed) {
        revealedCount = 0
        if (fullText.isBlank() || textSpeed <= 0f) {
            revealedCount = fullText.length
            return@LaunchedEffect
        }
        val random = Random(line.id.hashCode())
        for (index in fullText.indices) {
            if (revealedCount >= fullText.length) return@LaunchedEffect
            revealedCount = index + 1
            val char = fullText[index]
            if (voiceProfile != DialogueVoiceProfile.NONE && shouldPlayMurmur(fullText, index)) {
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

    val accentColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
    val outlineColor = accentColor.copy(alpha = 0.55f)
    val surfaceColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f)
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
    val hasVoice = !dialogue.voiceCue.isNullOrBlank()
    val showPortrait = portraitPath != null
    val topPadding = if (showPortrait) (PortraitSize * 0.62f) else 0.dp
    val contentTopPadding = if (showPortrait) 42.dp else 16.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Surface(
            modifier = containerModifier.padding(top = topPadding),
            color = surfaceColor,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = 6.dp,
            tonalElevation = 1.dp,
            border = BorderStroke(1.dp, outlineColor),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, top = contentTopPadding, end = 20.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!showPortrait) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SpeakerName(
                            name = dialogue.displaySpeaker ?: line.speaker,
                            accentColor = accentColor
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        if (hasVoice) {
                            VoicePulseChip(
                                onClick = { onPlayVoice(dialogue.voiceCue.orEmpty()) },
                                accentColor = accentColor
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .background(accentColor.copy(alpha = 0.7f))
                    )
                    val dialogueScroll = rememberScrollState()
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(max = 240.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 10.dp)
                                .verticalScroll(dialogueScroll)
                        ) {
                            Text(
                                text = fullText,
                                modifier = Modifier
                                    .alpha(0f)
                                    .clearAndSetSemantics { },
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Left
                            )
                            Text(
                                text = typewriterText(fullText, displayedText.length),
                                modifier = Modifier.graphicsLayer { alpha = textEntrance.value },
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Left
                            )
                        }
                        if (dialogueScroll.maxValue > 0 && dialogueScroll.maxValue < Int.MAX_VALUE) {
                            Box(modifier = Modifier.matchParentSize()) {
                                VerticalScrollbar(
                                    adapter = rememberScrollbarAdapter(dialogueScroll),
                                    modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(5.dp),
                                    style = ScrollbarStyle(16.dp, 5.dp, RoundedCornerShape(3.dp), 150, accentColor.copy(alpha = 0.28f), accentColor.copy(alpha = 0.72f))
                                )
                            }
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
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = dialogue.choiceHeading
                                ?: if (dialogue.isTopicHub) "Conversation topics"
                                else if (dialogue.isPuzzleChoice) "Choose a setting"
                                else "Responses",
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor.copy(alpha = 0.8f)
                        )
                        choices.forEachIndexed { index, choice ->
                            val parsed = remember(choice.label) { parseChoiceLabel(choice.label) }
                            DialogueChoiceButton(
                                index = index + 1,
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
        }

        if (portraitPath != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopStart)
                    .offset(x = 16.dp, y = (-8).dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PortraitCard(
                        painter = portraitPainter,
                        speaker = dialogue.displaySpeaker ?: line.speaker,
                        accentColor = accentColor
                    )
                    SpeakerName(
                        name = dialogue.displaySpeaker ?: line.speaker,
                        accentColor = accentColor
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                if (hasVoice) {
                    VoicePulseChip(
                        onClick = { onPlayVoice(dialogue.voiceCue.orEmpty()) },
                        accentColor = accentColor,
                        modifier = Modifier.padding(end = 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SpeakerName(
    name: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Text(
        text = name,
        modifier = modifier,
        style = MaterialTheme.typography.titleMedium.copy(fontSize = 22.sp),
        fontWeight = FontWeight.Bold,
        color = accentColor.copy(alpha = 0.9f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun VoicePulseChip(
    onClick: () -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "voicePulse")
    val pulse by transition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "voicePulseAlpha"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = accentColor.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Canvas(modifier = Modifier.size(width = 18.dp, height = 12.dp)) {
                val barWidth = size.width / 5f
                val gaps = barWidth / 2f
                val base = size.height * 0.35f
                val heights = listOf(0.6f, 1f, 0.7f)
                heights.forEachIndexed { index, mult ->
                    val x = index * (barWidth + gaps)
                    val barHeight = base + size.height * 0.45f * mult * pulse
                    drawRoundRect(
                        color = accentColor.copy(alpha = 0.9f),
                        topLeft = Offset(x, size.height - barHeight),
                        size = androidx.compose.ui.geometry.Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(barWidth, barWidth)
                    )
                }
            }
            Text(
                text = "Voice",
                style = MaterialTheme.typography.labelSmall,
                color = accentColor
            )
        }
    }
}


@Composable
private fun PortraitCard(
    painter: Painter,
    speaker: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val portraitScale = remember { androidx.compose.animation.core.Animatable(0.92f) }
    LaunchedEffect(painter) {
        portraitScale.snapTo(0.92f)
        portraitScale.animateTo(
            targetValue = 1.0f,
            animationSpec = androidx.compose.animation.core.spring(
                dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                stiffness = androidx.compose.animation.core.Spring.StiffnessLow
            )
        )
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        tonalElevation = 1.dp,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        modifier = modifier
            .size(PortraitSize)
            .graphicsLayer {
                scaleX = portraitScale.value
                scaleY = portraitScale.value
            }
    ) {
        Image(
            painter = painter,
            contentDescription = speaker,
            contentScale = ContentScale.Crop
        )
    }
}


@Composable
private fun DialogueChoiceButton(
    index: Int,
    choice: DialogueChoiceUi,
    parsed: ParsedChoiceLabel,
    onChoice: (String) -> Unit,
    accentColor: Color,
    enabled: Boolean
) {
    Surface(
        onClick = { onChoice(choice.id) },
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.16f)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "$index. ${parsed.text}",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (parsed.tags.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    parsed.tags.forEach { tag ->
                        ChoiceTagChip(tag)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChoiceTagChip(tag: ChoiceTag) {
    val (label, color) = when (tag) {
        ChoiceTag.QUEST -> "Quest" to Color(0xFF43A047)
        ChoiceTag.TUTORIAL -> "Tutorial" to Color(0xFF1E88E5)
        ChoiceTag.MILESTONE -> "Milestone" to Color(0xFF7E57C2)
        ChoiceTag.SHOP -> "🛒 Shop" to Color(0xFFFFB300)
    }
    AssistChip(
        onClick = {},
        enabled = false,
        label = { Text(label) },
        colors = AssistChipDefaults.assistChipColors(
            disabledContainerColor = color.copy(alpha = 0.18f),
            disabledLabelColor = color
        )
    )
}

private data class ParsedChoiceLabel(
    val text: String,
    val tags: List<ChoiceTag>
)

private enum class ChoiceTag { QUEST, TUTORIAL, MILESTONE, SHOP }

private fun parseChoiceLabel(raw: String): ParsedChoiceLabel {
    var remaining = raw.trim()
    val tags = mutableListOf<ChoiceTag>()
    val bracketRegex = Regex("^\\s*\\[(.*?)\\]\\s*")
    while (true) {
        val match = bracketRegex.find(remaining) ?: break
        val tagText = match.groupValues[1].trim().lowercase(Locale.getDefault())
        tagText.toChoiceTag()?.let { tags += it }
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
        // Undulating melodic sine wave: moves smoothly up and down across the sentence
        val wave = kotlin.math.sin(index.toDouble() * 0.72).toFloat() * 0.12f

        // Sentence cadence and question inflection
        val endChar = fullText.trimEnd().lastOrNull()
        val distToEnd = fullText.length - index
        val cadence = when {
            endChar == '?' && distToEnd < 14 -> {
                // Pitch rises toward the end of a question
                0.16f * (1f - (distToEnd.toFloat() / 14f).coerceIn(0f, 1f))
            }
            endChar == '!' -> 0.08f
            else -> 0f
        }

        // Subtle micro-jitter (+/- 0.035) for natural speech variation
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

private val PortraitSize = 80.dp
