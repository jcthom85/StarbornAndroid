package com.example.starborn.desktop.ui

import com.example.starborn.shared.ui.typewriterText
import com.example.starborn.ui.cinematic.*

import androidx.compose.animation.core.*
import androidx.compose.animation.core.Animatable as CoreAnimatable
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.key.*
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import com.example.starborn.feature.exploration.viewmodel.DialogueUi
import com.example.starborn.domain.model.DialogueLine
import java.util.Locale
import androidx.compose.ui.unit.*
import com.example.starborn.desktop.DesktopAppServices
import com.example.starborn.domain.audio.*
import com.example.starborn.domain.cinematic.*
import com.example.starborn.feature.exploration.viewmodel.CinematicUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private fun cinematicLerp(a: Float, b: Float, t: Float) = a + (b - a) * t
@Composable
private fun rememberAssetPainter(path: String?, fallback: ColorPainter, async: Boolean) =
    rememberDesktopAssetPainter(path, LocalCinematicServices.current.assetProvider)
val LocalDesktopForeground = staticCompositionLocalOf { true }
private val LocalCinematicServices = staticCompositionLocalOf<DesktopAppServices> { error("Cinematic services missing") }

@Composable
fun DesktopCinematicOverlay(state: CinematicUiState, services: DesktopAppServices, onAdvance: () -> Unit, onSkip: () -> Unit) {
    CompositionLocalProvider(LocalCinematicServices provides services) {
        // The movie covers the exploration controls; clicks must not reach them.
        Box(Modifier.fillMaxSize().pointerInput(state.sceneId) { detectTapGestures(onTap = {}) }) {
            if (state.presentation == CinematicPresentation.ILLUSTRATED) {
                DesktopIllustratedCinematicOverlay(state, onAdvance, onSkip, services)
            } else {
                DesktopStandardCinematicOverlay(state, services, onAdvance, onSkip)
            }
        }
    }
}

@Composable
private fun DesktopStandardCinematicOverlay(
    state: CinematicUiState,
    services: DesktopAppServices,
    onAdvance: () -> Unit,
    onSkip: () -> Unit
) {
    val advanceOnce = rememberCinematicAdvance(state.sceneId, state.stepIndex, onAdvance)
    val stepKey = "${state.sceneId}_${state.stepIndex}"
    val speaker = state.step.speaker?.takeIf { it.isNotBlank() }
    val focus = remember { FocusRequester() }

    LaunchedEffect(stepKey) {
        focus.requestFocus()
        state.step.audioCue?.takeIf { it.isNotBlank() }?.let {
            services.audioDriver.executeAll(listOf(AudioCommand.Play(AudioCueType.UI, it)))
        }
        state.step.voiceCue?.takeIf { it.isNotBlank() }?.let {
            services.audioDriver.executeAll(listOf(AudioCommand.Play(AudioCueType.VOICE, it)))
        }
        state.step.durationSeconds?.takeIf { it > 0 }?.let {
            delay((it * 1000).toLong())
            advanceOnce()
        }
    }

    if (speaker != null) {
        var dialogueRevealed by remember(stepKey) { mutableStateOf(false) }
        var revealAllRequest by remember(stepKey) { mutableIntStateOf(0) }
        val advanceOrReveal = {
            if (!dialogueRevealed) {
                revealAllRequest += 1
            } else {
                advanceOnce()
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (state.backdrop == CinematicBackdrop.BLACK) 1f else 0.72f))
                .focusRequester(focus)
                .onPreviewKeyEvent { event ->
                    if (event.key == Key.Enter || event.key == Key.Spacebar) {
                        if (event.type == KeyEventType.KeyUp) advanceOrReveal()
                        true
                    } else {
                        false
                    }
                }
                .focusable()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = advanceOrReveal
                )
        ) {
            DesktopAuthoredDialogueOverlay(
                services = services,
                dialogue = DialogueUi(
                    line = DialogueLine(
                        id = stepKey,
                        speaker = speaker,
                        text = state.step.text,
                        portrait = state.step.portrait,
                        voiceCue = state.step.voiceCue
                    ),
                    portrait = state.step.portrait,
                    voiceCue = state.step.voiceCue
                ),
                choices = emptyList(),
                onAdvance = advanceOnce,
                onChoice = { advanceOnce() },
                onPlayVoice = { cue ->
                    services.audioDriver.executeAll(listOf(AudioCommand.Play(AudioCueType.VOICE, cue, loop = false, fadeMs = 0L)))
                },
                onPlayMurmur = { cue ->
                    services.audioDriver.executeAll(listOf(AudioCommand.Play(AudioCueType.VOICE, cue, loop = false, fadeMs = 0L)))
                },
                onPlayMurmurWithPitch = { cue, pitch ->
                    services.audioDriver.executeAll(
                        listOf(AudioCommand.Play(AudioCueType.VOICE, cue, loop = false, fadeMs = 0L, pitch = pitch))
                    )
                },
                onRevealFinished = { dialogueRevealed = true },
                revealAllRequest = revealAllRequest,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 28.dp, end = 28.dp, bottom = 32.dp)
                    .widthIn(max = 920.dp)
                    .fillMaxWidth()
            )
            if (state.skippable) {
                TextButton(
                    onClick = onSkip,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(18.dp)
                ) {
                    Text("Skip", color = Color.White.copy(alpha = 0.82f))
                }
            }
        }
        return
    }

    val text = state.step.text
    var revealed by remember(stepKey) { mutableIntStateOf(0) }
    val advanceOrReveal = { if (revealed < text.length) revealed = text.length else advanceOnce() }
    LaunchedEffect(stepKey) {
        while (revealed < text.length) {
            delay(28)
            revealed = (revealed + 1).coerceAtMost(text.length)
        }
    }

    val accentColor = Color(0xFF7BE8FF)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (state.backdrop == CinematicBackdrop.BLACK) 1f else 0.72f))
            .focusRequester(focus)
            .onPreviewKeyEvent { event ->
                if (event.key == Key.Enter || event.key == Key.Spacebar) {
                    if (event.type == KeyEventType.KeyUp) advanceOrReveal()
                    true
                } else {
                    false
                }
            }
            .focusable()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = advanceOrReveal
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .padding(start = 28.dp, end = 28.dp, bottom = 48.dp)
                .widthIn(max = 760.dp)
                .fillMaxWidth(),
            color = CarbonCinemaDesign.gunmetal,
            shape = CarbonCinemaDesign.slateShape,
            border = BorderStroke(1.dp, CarbonCinemaDesign.steelBorder),
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CinematicAccentBar(CarbonCinemaDesign.brass)
                Text(
                    text = typewriterText(text, revealed),
                    color = CarbonCinemaDesign.ivory.copy(alpha = 0.94f),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontStyle = FontStyle.Italic,
                        lineHeight = 28.sp,
                        letterSpacing = 0.3.sp
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = advanceOrReveal) { Text("Continue ▸", color = CarbonCinemaDesign.brass) }
                    if (state.skippable) {
                        TextButton(onClick = onSkip) { Text("Skip", color = CarbonCinemaDesign.muted) }
                    }
                }
            }
        }
    }
}

/** The last frame drawn by [DesktopIllustratedCinematicOverlay], held so the next step can dissolve over it. */
private data class RenderedCinematicFrame(
    val imagePath: String?,
    val scale: Float,
    val translationX: Float,
    val translationY: Float,
    val alpha: Float = 1f
)

@Composable
fun DesktopIllustratedCinematicOverlay(
    state: CinematicUiState,
    onAdvance: () -> Unit,
    onSkip: () -> Unit,
    services: DesktopAppServices,
    modifier: Modifier = Modifier
) {
    val foreground = LocalDesktopForeground.current
    val userSettings by services.userSettingsStore.settings.collectAsState(initial = com.example.starborn.data.local.UserSettings())
    val disableScreenshake = userSettings.disableScreenshake
    val disableFlashes = userSettings.disableFlashes
    val stepKey = "${state.sceneId}_${state.stepIndex}"
    val advanceOnce = rememberCinematicAdvance(state.sceneId, state.stepIndex, onAdvance)
    val advanceMode = state.step.resolvedAdvanceMode()
    val interaction = state.step.interaction
    // Capture the previous step once, before updating its replacement's visible transform.
    val lastRenderedFrame = remember(state.sceneId) { mutableStateOf<RenderedCinematicFrame?>(null) }
    val outgoing = remember(stepKey) { lastRenderedFrame.value }
    val durationMs = ((state.step.durationSeconds ?: 4.0) * 1000.0).toLong().coerceAtLeast(500L)
    val waitsForTextReveal = state.step.text.isNotBlank() && (
        state.step.captionStyle == CinematicCaptionStyle.DIALOGUE ||
            state.step.captionStyle == CinematicCaptionStyle.NARRATION ||
            (advanceMode == CinematicAdvanceMode.TAP && state.step.captionStyle == CinematicCaptionStyle.SUBTITLE)
        )
    var captionRevealFinished by remember(stepKey) { mutableStateOf(!waitsForTextReveal) }
    var revealAllRequest by remember(stepKey) { mutableIntStateOf(0) }
    var isPointerPressed by remember(stepKey) { mutableStateOf(false) }
    var isKeyPressed by remember(stepKey) { mutableStateOf(false) }
    val isInteractionPressed = isPointerPressed || isKeyPressed
    var interactionProgress by remember(stepKey) { mutableFloatStateOf(0f) }
    var interactionCompleted by remember(stepKey) { mutableStateOf(false) }
    var rawParallaxX by remember(stepKey) { mutableFloatStateOf(0f) }
    var rawParallaxY by remember(stepKey) { mutableFloatStateOf(0f) }
    val smoothParallaxX by animateFloatAsState(
        targetValue = if (disableScreenshake) 0f else rawParallaxX,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "desktop_cinema_parallax_x"
    )
    val smoothParallaxY by animateFloatAsState(
        targetValue = if (disableScreenshake) 0f else rawParallaxY,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "desktop_cinema_parallax_y"
    )
    val focus = remember { FocusRequester() }
    LaunchedEffect(stepKey) {
        if (advanceMode != CinematicAdvanceMode.AUTO) {
            runCatching { focus.requestFocus() }
        }
    }

    state.preloadImages.forEach { imagePath ->
        rememberAssetPainter(imagePath, fallback = ColorPainter(Color.Black), async = true)
    }

    val sceneHasHoldDucking = remember(state.sceneId) { state.step.interaction?.duckMusicOnHold == true }
    var duckedByHold by remember(state.sceneId) { mutableStateOf(false) }
    DisposableEffect(state.sceneId, services) {
        onDispose {
            if (duckedByHold || sceneHasHoldDucking) {
                services.audioDriver.executeAll(
                    listOf(
                        AudioCommand.Restore(AudioCueType.MUSIC, fadeMs = 180L),
                        AudioCommand.Restore(AudioCueType.AMBIENT, fadeMs = 180L)
                    )
                )
            }
        }
    }

    val suppressAmbientForStep = state.step.musicCue.equals("silence", ignoreCase = true) ||
        state.step.imagePath?.contains("intro_title_wordmark") == true ||
        state.step.imagePath?.contains("intro_v2_00_sealed_sky") == true ||
        state.step.imagePath?.contains("intro_v2_08_the_pit") == true ||
        (state.step.imagePath.isNullOrBlank() && state.backdrop == CinematicBackdrop.BLACK)
    val activeAmbientCue = if (suppressAmbientForStep) null else state.ambientCue

    DisposableEffect(state.sceneId, activeAmbientCue, services) {
        val cue = activeAmbientCue
        if (!cue.isNullOrBlank()) {
            val ambGain = if (cue == "amb_intro_containment_pressure") 0.28f else 1.0f
            services.audioDriver.executeAll(
                listOf(AudioCommand.Play(AudioCueType.AMBIENT, cue, loop = true, fadeMs = 350L, gain = ambGain))
            )
        }
        onDispose {
            if (!cue.isNullOrBlank()) {
                services.audioDriver.executeAll(
                    listOf(AudioCommand.Stop(AudioCueType.AMBIENT, cue, fadeMs = 150L))
                )
            }
        }
    }

    fun calibratedDesktopCinematicCueGain(cue: String): Float = when (cue) {
        "sfx_intro_door_buckle" -> 0.34f
        "sfx_intro_door_collapse" -> 0.46f
        "sfx_intro_chime_charge" -> 0.30f
        "sfx_intro_chime_launch" -> 0.56f
        "sfx_intro_chorus_answer" -> 0.54f
        "sfx_intro_stasis_seal" -> 0.54f
        "sfx_intro_stasis_lock" -> 0.42f
        "sfx_intro_beast_strike" -> 0.68f
        "sfx_intro_wake_hum" -> 0.82f
        else -> 1.0f
    }

    LaunchedEffect(stepKey, services) {
        state.step.audioCue?.takeIf { it.isNotBlank() }?.let { cue ->
            services.audioDriver.executeAll(
                listOf(AudioCommand.Play(AudioCueType.UI, cue, loop = false, fadeMs = 0L, gain = calibratedDesktopCinematicCueGain(cue)))
            )
        }
        state.step.voiceCue?.takeIf { it.isNotBlank() }?.let { cue ->
            services.audioDriver.executeAll(
                listOf(AudioCommand.Play(AudioCueType.VOICE, cue, loop = false, fadeMs = 0L))
            )
        }
    }

    // Dims the frame over the tail of the step. Steps otherwise only fade in, so the
    // last step of a scene would pop off in a single frame.
    val fadeOutMs = ((state.step.fadeOutSeconds ?: 0.0) * 1000.0)
        .toLong()
        .coerceIn(0L, durationMs)
    var contentDimmed by remember(stepKey) { mutableStateOf(false) }

    LaunchedEffect(stepKey, durationMs, foreground, advanceMode) {
        if (foreground && advanceMode == CinematicAdvanceMode.AUTO) {
            delay((durationMs - fadeOutMs).coerceAtLeast(0L))
            if (fadeOutMs > 0L) {
                contentDimmed = true
                delay(fadeOutMs)
            }
            advanceOnce()
        }
    }

    LaunchedEffect(stepKey, advanceMode, captionRevealFinished, userSettings.autoAdvanceDialogue, foreground) {
        if (foreground && advanceMode == CinematicAdvanceMode.TAP && captionRevealFinished && userSettings.autoAdvanceDialogue) {
            delay(1600L)
            if (fadeOutMs > 0L) {
                contentDimmed = true
                delay(fadeOutMs)
            }
            advanceOnce()
        }
    }

    if (
        state.step.captionStyle == CinematicCaptionStyle.NONE &&
        state.step.imagePath.isNullOrBlank() &&
        state.backdrop == CinematicBackdrop.ROOM
    ) {
        val reveal = remember(stepKey) { CoreAnimatable(1f) }
        LaunchedEffect(stepKey) {
            reveal.animateTo(0f, animationSpec = tween(durationMillis = durationMs.toInt(), easing = LinearEasing))
        }
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = reveal.value))
                .semantics { contentDescription = "Room fading in" }
        )
        return
    }

    val painter = rememberAssetPainter(
        state.step.imagePath,
        fallback = ColorPainter(Color.Black),
        async = false
    )
    val motion = remember(stepKey) { CoreAnimatable(0f) }
    LaunchedEffect(stepKey, durationMs) {
        motion.animateTo(1f, animationSpec = tween(durationMillis = durationMs.toInt(), easing = LinearEasing))
    }
    val progress = motion.value
    val legacyStartScale = when (state.step.cameraMotion) {
        CinematicCameraMotion.SLOW_PUSH -> 1.02f
        CinematicCameraMotion.DRIFT_LEFT,
        CinematicCameraMotion.DRIFT_RIGHT -> 1.05f
        CinematicCameraMotion.NONE -> 1f
    }
    val legacyEndScale = when (state.step.cameraMotion) {
        CinematicCameraMotion.SLOW_PUSH -> 1.08f
        CinematicCameraMotion.DRIFT_LEFT,
        CinematicCameraMotion.DRIFT_RIGHT -> 1.05f
        CinematicCameraMotion.NONE -> 1f
    }
    val legacyEndX = when (state.step.cameraMotion) {
        CinematicCameraMotion.DRIFT_LEFT -> -32f
        CinematicCameraMotion.DRIFT_RIGHT -> 32f
        else -> 0f
    }
    // Enforce a minimum safe bleed scale (1.06f) so camera drift Y and screen shake
    // never pull the cropped image edge away from the top or bottom on tall aspect ratio displays.
    val density = LocalDensity.current
    val endX = with(density) { (state.step.cameraEndX?.toFloat() ?: legacyEndX).dp.toPx() }
    val endY = with(density) { (state.step.cameraEndY ?: 0.0).toFloat().dp.toPx() }
    // Consecutive captions on the same artwork should continue the camera move
    // from the visible framing, even when the player advances early.
    val continuousShot = outgoing?.takeIf {
        it.imagePath != null && it.imagePath == state.step.imagePath
    }
    val isAnimatedTitleCard = state.step.imagePath?.contains("intro_title_wordmark") == true
    val startScale = continuousShot?.scale ?: state.step.cameraStartScale?.toFloat() ?: legacyStartScale
    val endScale = state.step.cameraEndScale?.toFloat() ?: legacyEndScale
    val startX = continuousShot?.translationX ?: with(density) { (state.step.cameraStartX ?: 0.0).toFloat().dp.toPx() }
    val startY = continuousShot?.translationY ?: with(density) { (state.step.cameraStartY ?: 0.0).toFloat().dp.toPx() }
    val scale = cinematicLerp(startScale, endScale, progress).coerceAtLeast(1.06f)
    val driftX = cinematicLerp(startX, endX, progress)
    val driftY = cinematicLerp(startY, endY, progress)
    // Keep authored cuts between shots. During a dissolve, draw the outgoing frame
    // at full opacity beneath the incoming one so black doesn't show through.
    val transitionMs = when {
        continuousShot != null || state.step.transition == CinematicTransition.CUT -> 0
        isAnimatedTitleCard -> 780
        else -> 520
    }
    val enter = remember(stepKey) { CoreAnimatable(if (transitionMs == 0) 1f else 0f) }
    var advanceRequested by remember(stepKey) { mutableStateOf(false) }
    // A second tap may come in mid-dissolve. Finish that blend, then advance once.
    val requestAdvance: () -> Unit = {
        if (enter.value >= 1f) advanceOnce() else advanceRequested = true
    }
    LaunchedEffect(stepKey) {
        if (transitionMs > 0) {
            enter.animateTo(1f, animationSpec = tween(durationMillis = transitionMs, easing = FastOutSlowInEasing))
            if (advanceRequested) advanceOnce()
        }
    }
    val dimAlpha by animateFloatAsState(
        targetValue = if (contentDimmed) 0f else 1f,
        // Linear on the way out: an eased dim reads as the image stalling at the
        // top of the curve rather than settling into black.
        animationSpec = tween(durationMillis = fadeOutMs.toInt().coerceAtLeast(1), easing = LinearEasing),
        label = "illustratedCinematicDim"
    )
    val contentAlpha = enter.value * dimAlpha

    val impactShakeX = remember(stepKey) { CoreAnimatable(0f) }
    val impactShakeY = remember(stepKey) { CoreAnimatable(0f) }
    val impactFlash = remember(stepKey) { CoreAnimatable(0f) }
    val impactFlashColor = remember(stepKey) {
        when (state.step.audioCue) {
            "sfx_combat_plasma_arc" -> Color(0xFF80F8FF)
            "wpn_orion_bowl_resonance" -> Color(0xFFB3F7FF)
            "sfx_w2_stasis_release" -> Color(0xFFC8F4FF)
            "sfx_security_lockdown" -> Color(0xFFFF1744)
            "sfx_w3_shield_anchor" -> Color(0xFFFFE57F)
            "sfx_intro_stasis_lock" -> Color(0xFFB3F7FF)
            "sfx_combat_enemy_void_blast" -> Color(0xFFD1A6FF)
            "sfx_combat_shield_deflect" -> Color(0xFFFFE0E0)
            else -> Color.White
        }
    }
    LaunchedEffect(stepKey) {
        val cue = state.step.audioCue
        if (cue == "sfx_intro_door_buckle") {
            // 5 accelerating, escalating pounding impacts against the reinforced blast doors
            val buckleHits = listOf(
                240L to 7,
                1009L to 9,
                1845L to 11,
                2296L to 13,
                2690L to 18
            )
            for ((atMs, ampDp) in buckleHits) {
                launch {
                    delay(atMs)
                    val amp = with(density) { ampDp.dp.toPx() }
                    impactShakeX.snapTo(amp)
                    impactShakeY.snapTo(-amp * 0.45f)
                    launch {
                        impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing))
                        val cycles = if (ampDp >= 18) 6 else 3
                        val tremorAmp = with(density) { (ampDp * 0.22f).dp.toPx() }
                        for (cycle in cycles downTo 1) {
                            val decayRatio = cycle.toFloat() / cycles
                            val sign = if (cycle % 2 == 0) 1f else -1f
                            impactShakeX.animateTo(
                                targetValue = tremorAmp * decayRatio * sign,
                                animationSpec = tween(durationMillis = 35, easing = LinearEasing)
                            )
                            impactShakeX.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(durationMillis = 35, easing = LinearEasing)
                            )
                        }
                    }
                    launch {
                        impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing))
                    }
                }
            }
        } else if (cue == "sfx_intro_door_collapse" || cue == "sfx_intro_beast_strike") {
            val isBeast = cue == "sfx_intro_beast_strike"
            val initialAmp = with(density) { (if (isBeast) 18.dp else 13.dp).toPx() }
            val tremorAmp = with(density) { (if (isBeast) 4.5.dp else 3.dp).toPx() }
            launch {
                impactShakeX.snapTo(initialAmp)
                impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing))
                val tremorCycles = 8
                val cycleDuration = 120
                for (cycle in tremorCycles downTo 1) {
                    val decayRatio = cycle.toFloat() / tremorCycles
                    val sign = if (cycle % 2 == 0) 1f else -1f
                    impactShakeX.animateTo(
                        targetValue = tremorAmp * decayRatio * sign,
                        animationSpec = tween(durationMillis = cycleDuration / 2, easing = LinearEasing)
                    )
                    impactShakeX.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = cycleDuration / 2, easing = LinearEasing)
                    )
                }
            }
            launch {
                impactShakeY.snapTo(-initialAmp * 0.45f)
                impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing))
                val tremorCycles = 8
                val cycleDuration = 120
                for (cycle in tremorCycles downTo 1) {
                    val decayRatio = cycle.toFloat() / tremorCycles
                    val sign = if (cycle % 2 == 0) -1f else 1f
                    impactShakeY.animateTo(
                        targetValue = tremorAmp * 0.4f * decayRatio * sign,
                        animationSpec = tween(durationMillis = cycleDuration / 2, easing = LinearEasing)
                    )
                    impactShakeY.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = cycleDuration / 2, easing = LinearEasing)
                    )
                }
            }
        } else if (cue == "sfx_intro_chime_launch") {
            val launchAmp = with(density) { 5.dp.toPx() }
            launch {
                impactShakeX.snapTo(launchAmp)
                impactShakeY.snapTo(-launchAmp * 0.4f)
                impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
                impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
            }
        } else if (cue == "sfx_combat_plasma_arc") {
            val arcAmp = with(density) { 10.dp.toPx() }
            val buzzAmp = with(density) { 3.dp.toPx() }
            launch {
                impactShakeX.snapTo(arcAmp)
                impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing))
                for (cycle in 7 downTo 1) {
                    val decay = cycle / 7f
                    val sign = if (cycle % 2 == 0) 1f else -1f
                    impactShakeX.animateTo(buzzAmp * decay * sign, animationSpec = tween(durationMillis = 36, easing = LinearEasing))
                    impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 36, easing = LinearEasing))
                }
            }
            launch {
                impactShakeY.snapTo(-arcAmp * 0.5f)
                impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing))
            }
        } else if (cue == "sfx_distant_gate_rumble") {
            val rumbleAmp = with(density) { 3.5.dp.toPx() }
            launch {
                delay(180L)
                for (cycle in 10 downTo 1) {
                    val decay = cycle / 10f
                    val sign = if (cycle % 2 == 0) 1f else -1f
                    impactShakeY.animateTo(rumbleAmp * decay * sign, animationSpec = tween(durationMillis = 85, easing = LinearEasing))
                    impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 85, easing = LinearEasing))
                }
            }
            launch {
                delay(180L)
                for (cycle in 10 downTo 1) {
                    val decay = cycle / 10f
                    val sign = if (cycle % 2 == 0) -1f else 1f
                    impactShakeX.animateTo(rumbleAmp * 0.45f * decay * sign, animationSpec = tween(durationMillis = 85, easing = LinearEasing))
                    impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 85, easing = LinearEasing))
                }
            }
        } else if (cue == "sfx_w2_stasis_release") {
            val sealAmp = with(density) { 4.5.dp.toPx() }
            launch {
                impactShakeY.snapTo(sealAmp)
                impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing))
                for (cycle in 5 downTo 1) {
                    val decay = cycle / 5f
                    val sign = if (cycle % 2 == 0) 1f else -1f
                    impactShakeX.animateTo(sealAmp * 0.35f * decay * sign, animationSpec = tween(durationMillis = 60, easing = LinearEasing))
                    impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 60, easing = LinearEasing))
                }
            }
            launch {
                impactFlash.snapTo(0.4f)
                impactFlash.animateTo(0f, animationSpec = tween(durationMillis = 360, easing = LinearEasing))
            }
        } else if (cue == "sfx_security_lockdown") {
            val slamAmp = with(density) { 12.dp.toPx() }
            val rattleAmp = with(density) { 3.5.dp.toPx() }
            launch {
                impactShakeY.snapTo(slamAmp)
                impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing))
                for (cycle in 5 downTo 1) {
                    val decay = cycle / 5f
                    val sign = if (cycle % 2 == 0) 1f else -1f
                    impactShakeY.animateTo(rattleAmp * decay * sign, animationSpec = tween(durationMillis = 48, easing = LinearEasing))
                    impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 48, easing = LinearEasing))
                }
            }
            launch {
                impactShakeX.snapTo(slamAmp * 0.4f)
                impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing))
            }
            launch {
                impactFlash.snapTo(0.45f)
                impactFlash.animateTo(0f, animationSpec = tween(durationMillis = 340, easing = LinearEasing))
            }
        } else if (cue == "sfx_w3_shield_anchor") {
            val anvilAmp = with(density) { 6.dp.toPx() }
            launch {
                impactShakeY.snapTo(anvilAmp)
                impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing))
                for (cycle in 4 downTo 1) {
                    val decay = cycle / 4f
                    val sign = if (cycle % 2 == 0) 1f else -1f
                    impactShakeX.animateTo(anvilAmp * 0.35f * decay * sign, animationSpec = tween(durationMillis = 55, easing = LinearEasing))
                    impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 55, easing = LinearEasing))
                }
            }
            launch {
                impactFlash.snapTo(0.42f)
                impactFlash.animateTo(0f, animationSpec = tween(durationMillis = 380, easing = LinearEasing))
            }
        } else if (cue == "sfx_intro_stasis_lock") {
            val snapAmp = with(density) { 5.dp.toPx() }
            launch {
                impactShakeX.snapTo(snapAmp)
                impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing))
            }
            launch {
                impactFlash.snapTo(0.55f)
                impactFlash.animateTo(0f, animationSpec = tween(durationMillis = 420, easing = LinearEasing))
            }
        } else if (cue == "sfx_combat_enemy_void_blast") {
            val riftAmp = with(density) { 13.dp.toPx() }
            val shudderAmp = with(density) { 4.dp.toPx() }
            launch {
                impactShakeX.snapTo(riftAmp)
                impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
                for (cycle in 6 downTo 1) {
                    val decay = cycle / 6f
                    val sign = if (cycle % 2 == 0) 1f else -1f
                    impactShakeX.animateTo(shudderAmp * decay * sign, animationSpec = tween(durationMillis = 52, easing = LinearEasing))
                    impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 52, easing = LinearEasing))
                }
            }
            launch {
                impactShakeY.snapTo(-riftAmp * 0.5f)
                impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
            }
            launch {
                impactFlash.snapTo(0.52f)
                impactFlash.animateTo(0f, animationSpec = tween(durationMillis = 380, easing = LinearEasing))
            }
        } else if (cue == "sfx_door_airlock_close") {
            val slamAmp = with(density) { 11.dp.toPx() }
            val rattleAmp = with(density) { 2.5.dp.toPx() }
            launch {
                impactShakeY.snapTo(slamAmp)
                impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing))
                for (cycle in 3 downTo 1) {
                    val decay = cycle / 3f
                    val sign = if (cycle % 2 == 0) 1f else -1f
                    impactShakeY.animateTo(rattleAmp * decay * sign, animationSpec = tween(durationMillis = 45, easing = LinearEasing))
                    impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 45, easing = LinearEasing))
                }
            }
            launch {
                impactShakeX.snapTo(slamAmp * 0.35f)
                impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing))
            }
        } else if (cue == "sfx_pod_launch" || cue == "sfx_w2_astra_launch") {
            val isAstra = cue == "sfx_w2_astra_launch"
            val kickAmp = with(density) { (if (isAstra) 7.dp else 9.dp).toPx() }
            val thrustAmp = with(density) { (if (isAstra) 2.2.dp else 2.8.dp).toPx() }
            val cycles = if (isAstra) 16 else 12
            launch {
                impactShakeY.snapTo(-kickAmp)
                impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
                for (cycle in cycles downTo 1) {
                    val decay = cycle / cycles.toFloat()
                    val sign = if (cycle % 2 == 0) 1f else -1f
                    impactShakeY.animateTo(thrustAmp * decay * sign, animationSpec = tween(durationMillis = 55, easing = LinearEasing))
                    impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 55, easing = LinearEasing))
                }
            }
            launch {
                impactShakeX.snapTo(kickAmp * 0.4f)
                impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
                for (cycle in cycles downTo 1) {
                    val decay = cycle / cycles.toFloat()
                    val sign = if (cycle % 2 == 0) -1f else 1f
                    impactShakeX.animateTo(thrustAmp * 0.6f * decay * sign, animationSpec = tween(durationMillis = 55, easing = LinearEasing))
                    impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 55, easing = LinearEasing))
                }
            }
        } else if (cue == "sfx_combat_shield_deflect") {
            val hitAmp = with(density) { 16.dp.toPx() }
            val shudderAmp = with(density) { 4.2.dp.toPx() }
            launch {
                impactShakeX.snapTo(-hitAmp)
                impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
                for (cycle in 7 downTo 1) {
                    val decay = cycle / 7f
                    val sign = if (cycle % 2 == 0) 1f else -1f
                    impactShakeX.animateTo(shudderAmp * decay * sign, animationSpec = tween(durationMillis = 48, easing = LinearEasing))
                    impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 48, easing = LinearEasing))
                }
            }
            launch {
                impactShakeY.snapTo(hitAmp * 0.6f)
                impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
                for (cycle in 7 downTo 1) {
                    val decay = cycle / 7f
                    val sign = if (cycle % 2 == 0) -1f else 1f
                    impactShakeY.animateTo(shudderAmp * 0.55f * decay * sign, animationSpec = tween(durationMillis = 48, easing = LinearEasing))
                    impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 48, easing = LinearEasing))
                }
            }
        } else if (cue == "sfx_crash_impact") {
            val crashAmp = with(density) { 20.dp.toPx() }
            val aftershockAmp = with(density) { 5.dp.toPx() }
            launch {
                impactShakeX.snapTo(crashAmp)
                impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing))
                for (cycle in 10 downTo 1) {
                    val decay = cycle / 10f
                    val sign = if (cycle % 2 == 0) 1f else -1f
                    impactShakeX.animateTo(aftershockAmp * decay * sign, animationSpec = tween(durationMillis = 65, easing = LinearEasing))
                    impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 65, easing = LinearEasing))
                }
            }
            launch {
                impactShakeY.snapTo(-crashAmp * 0.65f)
                impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing))
                for (cycle in 10 downTo 1) {
                    val decay = cycle / 10f
                    val sign = if (cycle % 2 == 0) -1f else 1f
                    impactShakeY.animateTo(aftershockAmp * 0.6f * decay * sign, animationSpec = tween(durationMillis = 65, easing = LinearEasing))
                    impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 65, easing = LinearEasing))
                }
            }
        }
        when (cue) {
            "sfx_intro_beast_strike" -> launch {
                impactFlash.snapTo(0.7f)
                impactFlash.animateTo(0f, animationSpec = tween(durationMillis = 240, easing = LinearEasing))
            }
            "sfx_combat_plasma_arc" -> launch {
                impactFlash.snapTo(0.55f)
                impactFlash.animateTo(0f, animationSpec = tween(durationMillis = 220, easing = LinearEasing))
            }
            "wpn_orion_bowl_resonance" -> launch {
                impactFlash.snapTo(0.35f)
                impactFlash.animateTo(0f, animationSpec = tween(durationMillis = 280, easing = LinearEasing))
            }
            "sfx_combat_shield_deflect" -> launch {
                impactFlash.snapTo(0.85f)
                impactFlash.animateTo(0f, animationSpec = tween(durationMillis = 300, easing = LinearEasing))
            }
            "sfx_crash_impact" -> launch {
                impactFlash.snapTo(0.9f)
                impactFlash.animateTo(0f, animationSpec = tween(durationMillis = 340, easing = LinearEasing))
            }
        }
    }

    val breathAngle by rememberInfiniteTransition(label = "desktop_cinema_breath").animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * kotlin.math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(durationMillis = 7600, easing = LinearEasing), RepeatMode.Restart),
        label = "desktop_breath_angle"
    )
    val isLivingStep = advanceMode != CinematicAdvanceMode.AUTO && !isAnimatedTitleCard
    val breathScale = if (isLivingStep && !disableScreenshake) {
        1f + 0.006f * kotlin.math.sin(breathAngle.toDouble()).toFloat() + interactionProgress * 0.036f
    } else 1f
    val breathOffsetX = if (isLivingStep && !disableScreenshake) {
        with(density) { (kotlin.math.sin(breathAngle.toDouble()).toFloat() * 3.5f).dp.toPx() }
    } else 0f
    val breathOffsetY = if (isLivingStep && !disableScreenshake) {
        with(density) { (kotlin.math.cos((breathAngle * 0.7f).toDouble()).toFloat() * 2.6f).dp.toPx() }
    } else 0f
    val holdTremorX = if (isInteractionPressed && interactionProgress > 0.05f && !disableScreenshake) {
        with(density) { (kotlin.math.sin((breathAngle * 42f).toDouble()).toFloat() * interactionProgress * 2.1f).dp.toPx() }
    } else 0f

    val effectiveScale = scale * breathScale
    val effectiveTranslationX = if (disableScreenshake) 0f else (driftX + impactShakeX.value + breathOffsetX + smoothParallaxX + holdTremorX)
    val effectiveTranslationY = if (disableScreenshake) 0f else (driftY + impactShakeY.value + breathOffsetY + smoothParallaxY)

    SideEffect {
        lastRenderedFrame.value = RenderedCinematicFrame(
            imagePath = state.step.imagePath,
            scale = effectiveScale,
            translationX = effectiveTranslationX,
            translationY = effectiveTranslationY,
            alpha = contentAlpha
        )
    }

    val desktopScope = rememberCoroutineScope()
    val advanceOrReveal: () -> Unit = {
        if (waitsForTextReveal && !captionRevealFinished) {
            revealAllRequest += 1
        } else if (fadeOutMs > 0L && !contentDimmed) {
            contentDimmed = true
            desktopScope.launch {
                delay(fadeOutMs)
                requestAdvance()
            }
        } else {
            requestAdvance()
        }
    }

    val completeDesktopInteraction: () -> Unit = {
        if (!interactionCompleted && interaction != null) {
            interactionCompleted = true
            interactionProgress = 1f
            isPointerPressed = false
            isKeyPressed = false
            interaction.startAudioCue?.takeIf { it.isNotBlank() }?.let { startCue ->
                services.audioDriver.executeAll(listOf(AudioCommand.Stop(AudioCueType.UI, startCue, fadeMs = 60L)))
            }
            interaction.completeAudioCue?.takeIf { it.isNotBlank() }?.let { doneCue ->
                services.audioDriver.executeAll(
                    listOf(AudioCommand.Play(AudioCueType.UI, doneCue, loop = false, fadeMs = 0L, gain = calibratedDesktopCinematicCueGain(doneCue)))
                )
            }
            if (!disableFlashes) {
                desktopScope.launch {
                    impactFlash.snapTo(0.46f)
                    impactFlash.animateTo(0f, animationSpec = tween(durationMillis = 240, easing = LinearEasing))
                }
            }
            requestAdvance()
        }
    }

    LaunchedEffect(stepKey, isPointerPressed, isKeyPressed, interaction) {
        if (interaction == null || interactionCompleted) return@LaunchedEffect
        val driveWithKey = interaction.kind.isDirectionalDrag && isKeyPressed
        if (interaction.kind.isDirectionalDrag && !driveWithKey) {
            if (!isPointerPressed && interactionProgress > 0f) {
                interaction.startAudioCue?.takeIf { it.isNotBlank() }?.let { startCue ->
                    services.audioDriver.executeAll(listOf(AudioCommand.Stop(AudioCueType.UI, startCue, fadeMs = 90L)))
                }
                if (interaction.duckMusicOnHold && duckedByHold) {
                    duckedByHold = false
                    services.audioDriver.executeAll(
                        listOf(
                            AudioCommand.Restore(AudioCueType.MUSIC, fadeMs = 240L),
                            AudioCommand.Restore(AudioCueType.AMBIENT, fadeMs = 240L)
                        )
                    )
                }
                var lastNanos = withFrameNanos { it }
                while (!isPointerPressed && !isKeyPressed && interactionProgress > 0f && !interactionCompleted) {
                    val now = withFrameNanos { it }
                    val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
                    lastNanos = now
                    interactionProgress = (interactionProgress - dt * 2.8f).coerceIn(0f, 1f)
                }
            }
            return@LaunchedEffect
        }
        if (interaction.kind != CinematicInteractionKind.HOLD && !driveWithKey) return@LaunchedEffect
        val holdSec = (if (driveWithKey) 0.78f else interaction.holdSeconds.toFloat()).coerceAtLeast(0.35f)
        if (isInteractionPressed) {
            interaction.startAudioCue?.takeIf { it.isNotBlank() }?.let { startCue ->
                services.audioDriver.executeAll(
                    listOf(AudioCommand.Play(AudioCueType.UI, startCue, loop = false, fadeMs = 0L, gain = calibratedDesktopCinematicCueGain(startCue)))
                )
            }
            var lastNanos = withFrameNanos { it }
            var duckAccumMs = 999f
            while (isInteractionPressed && !interactionCompleted) {
                val now = withFrameNanos { it }
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
                lastNanos = now
                interactionProgress = (interactionProgress + dt / holdSec).coerceIn(0f, 1f)
                if (interaction.duckMusicOnHold) {
                    duckAccumMs += dt * 1000f
                    if (duckAccumMs >= 60f) {
                        duckAccumMs = 0f
                        duckedByHold = true
                        val targetMusicGain = cinematicLerp(0.95f, 0.14f, interactionProgress)
                        val targetAmbGain = cinematicLerp(0.95f, 0.10f, interactionProgress)
                        services.audioDriver.executeAll(
                            listOf(
                                AudioCommand.Duck(AudioCueType.MUSIC, gain = targetMusicGain, fadeMs = 55L),
                                AudioCommand.Duck(AudioCueType.AMBIENT, gain = targetAmbGain, fadeMs = 55L)
                            )
                        )
                    }
                }
                if (interactionProgress >= 1f) {
                    completeDesktopInteraction()
                    return@LaunchedEffect
                }
            }
        } else if (interactionProgress > 0f && !interactionCompleted) {
            interaction.startAudioCue?.takeIf { it.isNotBlank() }?.let { startCue ->
                services.audioDriver.executeAll(listOf(AudioCommand.Stop(AudioCueType.UI, startCue, fadeMs = 90L)))
            }
            if (interaction.duckMusicOnHold && duckedByHold) {
                duckedByHold = false
                services.audioDriver.executeAll(
                    listOf(
                        AudioCommand.Restore(AudioCueType.MUSIC, fadeMs = 240L),
                        AudioCommand.Restore(AudioCueType.AMBIENT, fadeMs = 240L)
                    )
                )
            }
            var lastNanos = withFrameNanos { it }
            while (!isInteractionPressed && interactionProgress > 0f && !interactionCompleted) {
                val now = withFrameNanos { it }
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
                lastNanos = now
                interactionProgress = (interactionProgress - dt * 2.2f).coerceIn(0f, 1f)
            }
        }
    }

    val maxParallaxPx = with(density) { 6.5.dp.toPx() }
    val dragDistancePx = with(density) {
        (if (interaction?.kind == CinematicInteractionKind.SLIDE_ALIGN) 165.dp else 138.dp).toPx()
    }
    val isIntroPrologue = state.sceneId == "intro_prologue"
    val cinematicInteractionModifier = when (advanceMode) {
        CinematicAdvanceMode.TAP -> Modifier
            .focusRequester(focus)
            .onPreviewKeyEvent { event ->
                if (event.key == Key.Enter || event.key == Key.Spacebar) {
                    if (event.type == KeyEventType.KeyUp) advanceOrReveal()
                    true
                } else false
            }
            .focusable()
            .semantics {
                contentDescription = "Tap to continue cinematic"
                onClick(label = "Continue") {
                    advanceOrReveal()
                    true
                }
            }
            .pointerInput(stepKey, captionRevealFinished, waitsForTextReveal) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    val wHalf = (size.width * 0.5f).coerceAtLeast(1f)
                    val hHalf = (size.height * 0.5f).coerceAtLeast(1f)
                    rawParallaxX = (((down.position.x - wHalf) / wHalf) * maxParallaxPx).coerceIn(-maxParallaxPx, maxParallaxPx)
                    rawParallaxY = (((down.position.y - hHalf) / hHalf) * maxParallaxPx).coerceIn(-maxParallaxPx, maxParallaxPx)
                    var releasedCleanly = false
                    while (true) {
                        val ev = awaitPointerEvent()
                        val change = ev.changes.firstOrNull() ?: break
                        if (change.isConsumed) break
                        rawParallaxX = (((change.position.x - wHalf) / wHalf) * maxParallaxPx).coerceIn(-maxParallaxPx, maxParallaxPx)
                        rawParallaxY = (((change.position.y - hHalf) / hHalf) * maxParallaxPx).coerceIn(-maxParallaxPx, maxParallaxPx)
                        if (ev.changes.none { it.pressed }) {
                            releasedCleanly = true
                            break
                        }
                    }
                    rawParallaxX = 0f
                    rawParallaxY = 0f
                    if (releasedCleanly) advanceOrReveal()
                }
            }

        CinematicAdvanceMode.INTERACT -> Modifier
            .focusRequester(focus)
            .onPreviewKeyEvent { event ->
                val matchesKey = when (interaction?.kind) {
                    CinematicInteractionKind.SWIPE_UP -> event.key == Key.DirectionUp || event.key == Key.W || event.key == Key.Spacebar || event.key == Key.Enter
                    CinematicInteractionKind.PULL_DOWN -> event.key == Key.DirectionDown || event.key == Key.S || event.key == Key.Spacebar || event.key == Key.Enter
                    CinematicInteractionKind.SLIDE_ALIGN -> event.key == Key.DirectionRight || event.key == Key.D || event.key == Key.Spacebar || event.key == Key.Enter
                    else -> event.key == Key.Enter || event.key == Key.Spacebar
                }
                if (matchesKey) {
                    if (interaction?.kind == CinematicInteractionKind.TAP) {
                        if (event.type == KeyEventType.KeyUp) completeDesktopInteraction()
                    } else {
                        isKeyPressed = event.type == KeyEventType.KeyDown
                    }
                    true
                } else false
            }
            .focusable()
            .pointerInput(stepKey, interaction) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    val wHalf = (size.width * 0.5f).coerceAtLeast(1f)
                    val hHalf = (size.height * 0.5f).coerceAtLeast(1f)
                    rawParallaxX = (((down.position.x - wHalf) / wHalf) * maxParallaxPx).coerceIn(-maxParallaxPx, maxParallaxPx)
                    rawParallaxY = (((down.position.y - hHalf) / hHalf) * maxParallaxPx).coerceIn(-maxParallaxPx, maxParallaxPx)
                    if (interaction?.kind == CinematicInteractionKind.TAP) {
                        completeDesktopInteraction()
                        return@awaitEachGesture
                    }
                    isPointerPressed = true
                    val isDrag = interaction?.kind?.isDirectionalDrag == true
                    val startPos = down.position
                    val baseProgress = interactionProgress
                    var lastDuckNotch = -1
                    if (isDrag) {
                        interaction?.startAudioCue?.takeIf { it.isNotBlank() }?.let { startCue ->
                            services.audioDriver.executeAll(
                                listOf(AudioCommand.Play(AudioCueType.UI, startCue, loop = false, fadeMs = 0L, gain = calibratedDesktopCinematicCueGain(startCue)))
                            )
                        }
                    }
                    try {
                        while (true) {
                            val ev = awaitPointerEvent()
                            val change = ev.changes.firstOrNull() ?: break
                            rawParallaxX = (((change.position.x - wHalf) / wHalf) * maxParallaxPx).coerceIn(-maxParallaxPx, maxParallaxPx)
                            rawParallaxY = (((change.position.y - hHalf) / hHalf) * maxParallaxPx).coerceIn(-maxParallaxPx, maxParallaxPx)
                            if (isDrag && interaction != null && !interactionCompleted) {
                                val travel = when (interaction.kind) {
                                    CinematicInteractionKind.SWIPE_UP -> (startPos.y - change.position.y) / dragDistancePx
                                    CinematicInteractionKind.PULL_DOWN -> (change.position.y - startPos.y) / dragDistancePx
                                    CinematicInteractionKind.SLIDE_ALIGN -> (change.position.x - startPos.x) / dragDistancePx
                                    else -> 0f
                                }
                                val next = (baseProgress + travel).coerceIn(0f, 1f)
                                interactionProgress = next
                                val notch = (next * 8f).toInt()
                                if (interaction.duckMusicOnHold && notch != lastDuckNotch) {
                                    lastDuckNotch = notch
                                    duckedByHold = true
                                    services.audioDriver.executeAll(
                                        listOf(
                                            AudioCommand.Duck(AudioCueType.MUSIC, gain = cinematicLerp(0.95f, 0.14f, next), fadeMs = 60L),
                                            AudioCommand.Duck(AudioCueType.AMBIENT, gain = cinematicLerp(0.95f, 0.10f, next), fadeMs = 60L)
                                        )
                                    )
                                }
                                if (next >= 0.94f) {
                                    completeDesktopInteraction()
                                    break
                                }
                            }
                            if (ev.changes.none { it.pressed }) break
                        }
                    } finally {
                        isPointerPressed = false
                        rawParallaxX = 0f
                        rawParallaxY = 0f
                    }
                }
            }

        else -> Modifier
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .then(cinematicInteractionModifier)
    ) {
        // Outgoing frame, frozen where the previous step left it. Drawn only while the
        // dissolve is running, and skipped entirely on a cut.
        if (outgoing != null && outgoing.alpha > 0.001f && enter.value < 1f && !outgoing.imagePath.isNullOrBlank()) {
            val outgoingPainter = rememberAssetPainter(
                outgoing.imagePath,
                fallback = ColorPainter(Color.Black),
                async = false
            )
            DesktopPortraitBackdrop(outgoingPainter, null,
                modifier = Modifier.graphicsLayer { alpha = outgoing.alpha * dimAlpha },
                extensionScale = outgoing.scale,
                extensionTranslationX = if (disableScreenshake) 0f else outgoing.translationX,
                extensionTranslationY = if (disableScreenshake) 0f else outgoing.translationY, animateCenter = true)
        }
        if (isAnimatedTitleCard) {
            DesktopAnimatedStarbornTitleCard(
                wordmarkPainter = painter,
                progress = progress,
                contentAlpha = contentAlpha,
                suppressFlashes = disableFlashes,
                modifier = Modifier.fillMaxSize()
            )
        } else if (!state.step.imagePath.isNullOrBlank()) {
            DesktopPortraitBackdrop(painter, null,
                modifier = Modifier.graphicsLayer { alpha = contentAlpha },
                extensionScale = effectiveScale,
                extensionTranslationX = effectiveTranslationX,
                extensionTranslationY = effectiveTranslationY, animateCenter = true)
        }

        // Impact flash on violent beast strike, lock-in, or electrical surge
        if (!disableFlashes && impactFlash.value > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = impactFlash.value }
                    .background(impactFlashColor)
            )
        }

        CarbonCinematicVfxLayer(
            state = state,
            contentAlpha = contentAlpha,
            stepProgress = progress,
            interactionProgress = interactionProgress,
            parallaxX = smoothParallaxX,
            parallaxY = smoothParallaxY,
            suppressFlashes = disableFlashes,
            modifier = Modifier.fillMaxSize()
        )

        val isStasisPod = state.step.imagePath?.contains("stasis") == true
        if (state.step.captionStyle != CinematicCaptionStyle.NONE) {
            val isCenteredPlate = state.step.captionStyle == CinematicCaptionStyle.TITLE_PLATE
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (isCenteredPlate) {
                            Brush.radialGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.48f),
                                    Color.Black.copy(alpha = 0.22f),
                                    Color.Black.copy(alpha = 0.62f)
                                )
                            )
                        } else {
                            Brush.verticalGradient(
                                listOf(
                                    if (isStasisPod) Color.Transparent else Color.Black.copy(alpha = 0.28f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.32f),
                                    Color.Black.copy(alpha = 0.94f)
                                )
                            )
                        }
                    )
            )
        }

        if (interaction != null) {
            CarbonTactileInteractionPrompt(
                interaction = interaction,
                progress = interactionProgress,
                isPressed = isInteractionPressed,
                largeTouchTargets = userSettings.largeTouchTargets,
                showDesktopKeyHint = true,
                onAccessibilityActivate = completeDesktopInteraction,
                modifier = Modifier.graphicsLayer { alpha = contentAlpha }
            )
        }

        if (state.step.captionStyle != CinematicCaptionStyle.NONE) {
            val isCenteredPlate = state.step.captionStyle == CinematicCaptionStyle.TITLE_PLATE
            val isCleanCinema = state.step.captionStyle == CinematicCaptionStyle.SUBTITLE ||
                state.step.captionStyle == CinematicCaptionStyle.TITLE_PLATE ||
                state.step.captionStyle == CinematicCaptionStyle.ALERT_STRIP
            val captionEntrance = remember(stepKey) { CoreAnimatable(if (isIntroPrologue && !isCleanCinema) 1f else 0f) }
            LaunchedEffect(stepKey) {
                if (isCenteredPlate) {
                    delay(320L)
                    captionEntrance.animateTo(1f, tween(durationMillis = 620, easing = FastOutSlowInEasing))
                } else {
                    captionEntrance.animateTo(
                        1f,
                        tween(durationMillis = if (isCleanCinema) 340 else 150, easing = FastOutSlowInEasing)
                    )
                }
            }
            DesktopIllustratedCinematicCaption(
                state = state,
                showAdvanceCue = advanceMode == CinematicAdvanceMode.TAP,
                instantSubtitleReveal = advanceMode != CinematicAdvanceMode.TAP,
                revealAllRequest = revealAllRequest,
                onRevealFinished = { captionRevealFinished = true },
                onAdvance = requestAdvance,
                services = services,
                modifier = Modifier
                    .graphicsLayer { alpha = captionEntrance.value * dimAlpha }
                    .align(if (isCenteredPlate) Alignment.Center else Alignment.BottomCenter)
                    .then(
                        if (isCenteredPlate) {
                            Modifier.padding(horizontal = 32.dp)
                        } else {
                            Modifier
                                .navigationBarsPadding()
                                .padding(start = 28.dp, end = 28.dp, bottom = 48.dp)
                        }
                    )
            )
        }

        if (state.skippable) {
            CarbonHoldToSkipCapsule(
                sceneId = state.sceneId,
                onSkip = onSkip,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(18.dp)
            )
        }
    }
}

@Composable
private fun DesktopIllustratedCinematicCaption(
    state: CinematicUiState,
    showAdvanceCue: Boolean,
    instantSubtitleReveal: Boolean,
    revealAllRequest: Int,
    onRevealFinished: () -> Unit,
    onAdvance: () -> Unit,
    services: DesktopAppServices,
    modifier: Modifier = Modifier
) {
    val stepKey = "${state.sceneId}_${state.stepIndex}"
    if (state.step.captionStyle == CinematicCaptionStyle.TITLE_PLATE) {
        CarbonCinemaTitlePlate(text = state.step.text, modifier = modifier)
        return
    }
    if (state.step.captionStyle == CinematicCaptionStyle.ALERT_STRIP) {
        CarbonCinemaAlertStrip(
            speaker = state.step.speaker,
            text = state.step.text,
            showAdvanceCue = showAdvanceCue,
            isSystemStyle = false,
            modifier = modifier
        )
        return
    }
    if (state.step.captionStyle == CinematicCaptionStyle.SUBTITLE) {
        CarbonCinemaSubtitle(
            speaker = state.step.speaker,
            text = state.step.text,
            stepKey = stepKey,
            isDialogue = state.step.type == CinematicStepType.DIALOGUE,
            instantReveal = instantSubtitleReveal,
            revealAllRequest = revealAllRequest,
            showAdvanceCue = showAdvanceCue,
            onRevealFinished = onRevealFinished,
            modifier = modifier
        )
        return
    }
    if (state.step.captionStyle == CinematicCaptionStyle.DIALOGUE) {
        val speaker = state.step.speaker.orEmpty()
        DesktopAuthoredDialogueOverlay(
            services = services,
            dialogue = DialogueUi(
                line = DialogueLine(
                    id = stepKey,
                    speaker = speaker,
                    text = state.step.text,
                    portrait = state.step.portrait,
                    voiceCue = null
                ),
                portrait = state.step.portrait,
                voiceCue = null
            ),
            choices = emptyList(),
            onAdvance = {},
            onChoice = {},
            onPlayVoice = {},
            canDismissByTap = false,
            onPlayMurmur = { cue ->
                services.audioDriver.executeAll(
                    listOf(AudioCommand.Play(AudioCueType.VOICE, cue, loop = false, fadeMs = 0L))
                )
            },
            onPlayMurmurWithPitch = { cue, pitch ->
                services.audioDriver.executeAll(
                    listOf(AudioCommand.Play(AudioCueType.VOICE, cue, loop = false, fadeMs = 0L, pitch = pitch))
                )
            },
            onRevealFinished = onRevealFinished,
            revealAllRequest = revealAllRequest,
            modifier = modifier.widthIn(max = 920.dp)
        )
        return
    }

    if (state.step.captionStyle == CinematicCaptionStyle.NARRATION) {
        CarbonNarrationSlate(
            text = state.step.text,
            stepKey = stepKey,
            revealAllRequest = revealAllRequest,
            onRevealFinished = onRevealFinished,
            showAdvanceCue = showAdvanceCue,
            modifier = modifier
        )
        return
    }

    if (state.step.captionStyle == CinematicCaptionStyle.LOCATION) {
        CarbonLocationPlate(
            text = state.step.text,
            modifier = modifier
        )
        return
    }

    if (state.step.captionStyle == CinematicCaptionStyle.SYSTEM) {
        CarbonCinemaAlertStrip(
            speaker = state.step.speaker,
            text = state.step.text,
            showAdvanceCue = showAdvanceCue,
            isSystemStyle = true,
            modifier = modifier
        )
        return
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        state.step.speaker?.takeIf { it.isNotBlank() }?.let { speaker ->
            Text(
                text = speaker.uppercase(),
                color = CarbonCinemaDesign.cyan,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.4.sp
                )
            )
        }
        Text(
            text = state.step.text,
            color = CarbonCinemaDesign.ivory,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Black,
                letterSpacing = 1.2.sp
            )
        )
    }
}

@Composable
private fun DesktopAnimatedStarbornTitleCard(
    wordmarkPainter: androidx.compose.ui.graphics.painter.Painter,
    progress: Float,
    contentAlpha: Float,
    suppressFlashes: Boolean,
    modifier: Modifier = Modifier
) {
    val auraTransition = rememberInfiniteTransition(label = "desktop_title_aura")
    val auraPulse by auraTransition.animateFloat(
        initialValue = 0.78f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "desktop_title_aura_pulse"
    )
    val starPhase by auraTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "desktop_title_star_phase"
    )
    val bloomEased = FastOutSlowInEasing.transform(progress.coerceIn(0f, 1f))
    val logoScale = cinematicLerp(0.91f, 1.03f, bloomEased)
    Box(
        modifier = modifier
            .background(Color(0xFF030509))
            .graphicsLayer { alpha = contentAlpha },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.48f
            val maxDim = maxOf(size.width, size.height)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF28B8FF).copy(alpha = 0.24f * auraPulse),
                        Color(0xFF0C3B66).copy(alpha = 0.16f * auraPulse),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = maxDim * 0.42f
                )
            )
            for (i in 0 until 64) {
                val sx = ((i * 97 + 31) % 1000) / 1000f * size.width
                val syBase = ((i * 193 + 53) % 1000) / 1000f
                val driftY = if (i % 4 == 0 && !suppressFlashes) ((syBase - starPhase * 0.08f) + 1f) % 1f else syBase
                val sy = driftY * size.height
                val twinkle = if (suppressFlashes) 0.7f
                else 0.45f + 0.55f * kotlin.math.sin((starPhase * 6.283f + i * 1.37f).toDouble()).toFloat()
                val r = (0.7f + (i % 3) * 0.55f).dp.toPx()
                val col = when {
                    i % 7 == 0 -> Color(0xFFFFD875)
                    i % 3 == 0 -> Color(0xFF8BE8FF)
                    else -> Color.White
                }
                drawCircle(color = col.copy(alpha = twinkle * 0.65f), radius = r, center = Offset(sx, sy))
            }
        }
        Image(
            painter = wordmarkPainter,
            contentDescription = "Starborn",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth(0.68f)
                .widthIn(max = 560.dp)
                .graphicsLayer {
                    scaleX = logoScale
                    scaleY = logoScale
                }
        )
    }
}

@Composable
private fun DesktopCinemaTitlePlate(text: String, modifier: Modifier = Modifier) {
    val parts = remember(text) { text.split("//", limit = 2).map(String::trim) }
    val primary = parts.firstOrNull().orEmpty()
    val secondary = parts.getOrNull(1).orEmpty()
    val accent = Color(0xFF7BE8FF)
    val shadow = Shadow(color = Color.Black.copy(alpha = 0.92f), offset = Offset(0f, 3f), blurRadius = 14f)
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = primary,
            color = Color.White,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 5.5.sp,
                shadow = shadow
            )
        )
        Box(
            modifier = Modifier
                .width(96.dp)
                .height(1.5.dp)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, accent.copy(alpha = 0.9f), Color.Transparent)))
        )
        if (secondary.isNotBlank()) {
            Text(
                text = secondary,
                color = accent.copy(alpha = 0.90f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 3.4.sp,
                    shadow = shadow
                )
            )
        }
    }
}

@Composable
private fun DesktopCinemaAlertStrip(speaker: String?, text: String, modifier: Modifier = Modifier) {
    val alert = Color(0xFFFF6E4A)
    Surface(
        modifier = modifier.widthIn(max = 640.dp).fillMaxWidth(),
        color = Color(0xCC120506),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, alert.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(modifier = Modifier.size(8.dp).clip(androidx.compose.foundation.shape.CircleShape).background(alert))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                speaker?.takeIf { it.isNotBlank() }?.let { tag ->
                    Text(tag.uppercase(Locale.getDefault()), color = alert.copy(alpha = 0.90f),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 2.sp))
                }
                Text(text, color = Color(0xFFFFECE6),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 1.1.sp))
            }
        }
    }
}

@Composable
private fun DesktopCinemaSubtitle(speaker: String?, text: String, isDialogue: Boolean, modifier: Modifier = Modifier) {
    val shadow = Shadow(color = Color.Black.copy(alpha = 0.95f), offset = Offset(0f, 2.5f), blurRadius = 12f)
    Column(
        modifier = modifier.widthIn(max = 640.dp).fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        speaker?.takeIf { it.isNotBlank() }?.let { tag ->
            Text(
                text = tag.uppercase(Locale.getDefault()),
                color = Color(0xFF8BE8FF).copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 2.6.sp, shadow = shadow)
            )
        }
        Text(
            text = if (isDialogue) "“$text”" else text,
            color = Color.White.copy(alpha = 0.96f),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = if (isDialogue) FontWeight.Medium else FontWeight.Normal,
                fontStyle = if (isDialogue) FontStyle.Normal else FontStyle.Italic,
                fontSize = 19.sp,
                lineHeight = 28.sp,
                letterSpacing = 0.35.sp,
                shadow = shadow
            )
        )
    }
}

@Composable
private fun IllustratedLocationPlate(
    text: String,
    modifier: Modifier = Modifier
) {
    val parts = remember(text) { text.split("//", limit = 2).map(String::trim) }
    val location = parts.firstOrNull().orEmpty()
    val time = parts.getOrNull(1).orEmpty()
    val accent = Color(0xFF7BE8FF)

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = Color(0xE8060B14),
            contentColor = Color.White,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.52f)),
            shadowElevation = 14.dp,
            modifier = Modifier.widthIn(min = 280.dp, max = 520.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Text(
                    text = location,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.2.sp
                    )
                )
                Box(
                    modifier = Modifier
                        .width(72.dp)
                        .height(2.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, accent.copy(alpha = 0.82f), Color.Transparent)
                            )
                        )
                )
                if (time.isNotBlank()) {
                    Text(
                        text = time,
                        color = accent.copy(alpha = 0.86f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.1.sp
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun IllustratedNarrationCaption(
    text: String,
    stepKey: String,
    revealAllRequest: Int,
    onRevealFinished: () -> Unit,
    isLastStep: Boolean,
    showTapToContinue: Boolean = true,
    modifier: Modifier = Modifier
) {
    var revealedCount by remember(stepKey) { mutableIntStateOf(0) }
    val revealFinished = revealedCount >= text.length
    val displayedText = text.take(revealedCount.coerceIn(0, text.length))

    LaunchedEffect(stepKey, text) {
        revealedCount = 0
        if (text.isBlank()) {
            revealedCount = text.length
            return@LaunchedEffect
        }
        for (index in text.indices) {
            if (revealedCount >= text.length) return@LaunchedEffect
            revealedCount = index + 1
            delay(12L)
        }
    }
    LaunchedEffect(stepKey, revealAllRequest) {
        if (revealAllRequest > 0) revealedCount = text.length
    }
    LaunchedEffect(stepKey, revealFinished) {
        if (revealFinished) onRevealFinished()
    }

    CinematicNarrationCard(
        fullText = text,
        displayedText = displayedText,
        revealFinished = revealFinished,
        isLastStep = isLastStep,
        showTapToContinue = showTapToContinue,
        modifier = modifier
    )
}



@Composable
private fun CinematicNarrationCard(
    fullText: String,
    displayedText: String,
    revealFinished: Boolean,
    isLastStep: Boolean,
    showTapToContinue: Boolean = true,
    modifier: Modifier = Modifier
) {
    val glowAlpha by rememberInfiniteTransition(label = "cinematicGlow").animateFloat(
        initialValue = 0.25f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cinematicGlowPulse"
    )
    val accentColor = Color(0xFF7BE8FF)
    val cardShape = RoundedCornerShape(28.dp)
    val narrationStyle = MaterialTheme.typography.bodyLarge.copy(
        fontStyle = FontStyle.Italic,
        lineHeight = 28.sp,
        letterSpacing = 0.3.sp
    )

    Box(
        modifier = modifier
            .widthIn(max = 720.dp)
            .fillMaxWidth(0.88f)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { alpha = glowAlpha }
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = 0.12f), Color.Transparent),
                        radius = 400f
                    ),
                    shape = cardShape
                )
        )
        Surface(
            color = Color(0xFF060B14).copy(alpha = 0.96f),
            shape = cardShape,
            border = BorderStroke(
                1.2.dp,
                Brush.linearGradient(
                    listOf(
                        accentColor.copy(alpha = 0.45f),
                        accentColor.copy(alpha = 0.12f),
                        accentColor.copy(alpha = 0.30f)
                    )
                )
            ),
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CinematicAccentBar(accentColor)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = fullText,
                        color = Color.Transparent,
                        style = narrationStyle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clearAndSetSemantics { }
                    )
                    Text(
                        text = typewriterText(fullText, displayedText.length),
                        color = Color.White.copy(alpha = 0.92f),
                        style = narrationStyle,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                CinematicAccentBar(accentColor)
            }
        }
    }
}

@Composable
private fun CinematicAccentBar(accentColor: Color) {
    Box(
        modifier = Modifier
            .width(40.dp)
            .height(3.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        accentColor.copy(alpha = 0f),
                        accentColor.copy(alpha = 0.7f),
                        accentColor.copy(alpha = 0f)
                    )
                )
            )
    )
}

