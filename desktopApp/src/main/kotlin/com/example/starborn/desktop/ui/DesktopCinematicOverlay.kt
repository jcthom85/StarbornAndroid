package com.example.starborn.desktop.ui

import com.example.starborn.domain.audio.SoundPulse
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

@Composable
private fun rememberCinematicStillPainter(path: String?) = LocalCinematicServices.current.assetProvider.let { assets ->
    val displayPath = remember(assets, path) {
        resolveDesktopWidescreenPath(path, assets) ?: path
    }
    rememberDesktopAssetPainter(displayPath, assets)
}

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
        state.step.audioCue?.takeIf { it.isNotBlank() && state.sceneId != "scene_w2_orion_awakening" }?.let {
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
    val isIntroPrologue = state.sceneId == "intro_prologue"
    val introActionLabel = state.introActionLabel()
    // Capture the previous step once, before updating its replacement's visible transform.
    val lastRenderedFrame = remember(state.sceneId) { mutableStateOf<RenderedCinematicFrame?>(null) }
    val outgoing = remember(stepKey) { lastRenderedFrame.value }
    val durationMs = ((state.step.durationSeconds ?: 4.0) * 1000.0).toLong().coerceAtLeast(500L)
    val waitsForTextReveal = state.step.text.isNotBlank() && (
        state.step.captionStyle == CinematicCaptionStyle.DIALOGUE ||
            state.step.captionStyle == CinematicCaptionStyle.NARRATION ||
            (!isIntroPrologue && advanceMode == CinematicAdvanceMode.TAP && state.step.captionStyle == CinematicCaptionStyle.SUBTITLE)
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
        rememberCinematicStillPainter(imagePath)
    }

    val sceneHasHoldDucking = remember(state.sceneId) { state.step.useHoldRamp }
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
            val ambFadeMs = if (cue == "amb_intro_containment_pressure") 1500L else 350L
            services.audioDriver.executeAll(
                listOf(AudioCommand.Play(AudioCueType.AMBIENT, cue, loop = true, fadeMs = ambFadeMs, gain = ambGain))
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

    StasisSealAmbience(state, activeAmbientCue) { command -> services.audioDriver.execute(command) }

    fun calibratedDesktopCinematicCueGain(cue: String): Float = when (cue) {
        "sfx_intro_door_buckle" -> 0.80f
        "sfx_intro_door_collapse" -> 0.58f
        "sfx_intro_chime_charge" -> 0.82f
        "sfx_intro_chime_launch" -> 0.84f
        "sfx_intro_chorus_answer" -> 0.58f
        "sfx_intro_stasis_seal" -> 0.58f
        "sfx_intro_stasis_lock" -> 0.44f
        "sfx_intro_beast_strike" -> 0.86f
        "sfx_intro_wake_hum" -> 0.84f
        "sfx_w1_cutter_pass" -> 0.82f
        "sfx_w1_cutter_seam_resonance" -> if (state.sceneId == "scene_cutter_surge") 0.56f else 0.78f
        "sfx_w1_projector_tin_tap" -> 0.78f
        "sfx_w1_chime_harmonic_lock" -> 0.82f
        "sfx_w1_lift_shutters_seal" -> 0.88f
        "sfx_w1_bench_power_cut" -> 0.80f
        "sfx_w1_datapad_battery_dead" -> 0.84f
        "sfx_w2_astra_launch" -> if (state.sceneId == "scene_w2_astra_departure") .76f else .90f
        "sfx_combat_plasma_arc" -> if (state.sceneId == "scene_anchor_drill") .58f else .90f
        "wpn_orion_bowl_resonance" -> if (state.sceneId == "scene_anchor_drill") .55f else .90f
        "sfx_w2_astra_descent" -> 0.66f
        "sfx_w2_astra_touchdown" -> 0.58f
        "sfx_w3_lens_recognition" -> 0.86f
        "sfx_w3_curtain_graze" -> 0.86f
        "sfx_w3_foundry_touchdown" -> 0.86f
        "sfx_w4_construct_fracture" -> 0.88f
        "sfx_w4_rylos_release" -> 0.76f
        "sfx_w4_shield_crossing" -> 0.86f
        "sfx_w5_tear_pull" -> 0.86f
        "sfx_w6_source_falls_quiet" -> 0.72f
        "sfx_w6_elara_grip" -> 0.78f
        "sfx_w6_diner_saucer" -> 0.90f
        "sfx_w6_silence_breaks" -> 0.78f
        "sfx_w4_orbital_dock_denied" -> 0.84f
        else -> 0.90f
    }

    LaunchedEffect(stepKey, services) {
        if (state.sceneId == "scene_w2_astra_descent" && state.stepIndex == 3) {
            if (!userSettings.disableHaptics) services.gamepadService.rumblePattern(SoundPulse.BUFFET)
        }
        if (state.step.musicCue == "music_intro_nova_wordmark" && duckedByHold) {
            duckedByHold = false
            services.audioDriver.executeAll(
                listOf(
                    AudioCommand.Restore(AudioCueType.MUSIC, fadeMs = 180L),
                    AudioCommand.Restore(AudioCueType.AMBIENT, fadeMs = 180L)
                )
            )
        }
        state.step.audioCue?.takeIf { it.isNotBlank() && state.sceneId != "scene_w2_orion_awakening" }?.let { cue ->
            services.audioDriver.executeAll(
                listOf(AudioCommand.Play(AudioCueType.UI, cue, loop = false, fadeMs = 0L, gain = calibratedDesktopCinematicCueGain(cue)))
            )
            if (!userSettings.disableHaptics) {
                when (cue) {
                    "sfx_intro_beast_strike",
                    "sfx_crash_impact",
                    "sfx_intro_door_collapse",
                    "sfx_security_lockdown",
                    "sfx_combat_enemy_void_blast",
                    "sfx_combat_shield_deflect" -> services.gamepadService.rumbleHeavyHit(1.0f)

                    "sfx_door_airlock_close",
                    "sfx_w1_lift_shutters_seal",
                    "sfx_combat_plasma_arc",
                    "sfx_w3_shield_anchor" -> services.gamepadService.rumbleHeavyHit(.75f)
                    "wpn_orion_bowl_resonance" -> if (state.sceneId == "scene_anchor_drill") {
                        services.gamepadService.rumblePattern(SoundPulse.LINK)
                    } else services.gamepadService.rumbleHeavyHit(.75f)
                    "sfx_w2_astra_touchdown" -> services.gamepadService.rumblePattern(SoundPulse.TOUCHDOWN)

                    "sfx_w2_stasis_release",
                    "sfx_w1_chime_harmonic_lock",
                    "sfx_intro_chime_launch" -> services.gamepadService.rumbleConfirm()

                    "sfx_w1_cutter_pass" -> services.gamepadService.rumble(0.42f, 0.28f, 2400)
                    "sfx_w1_cutter_seam_resonance" -> services.gamepadService.rumble(0.30f, 0.18f, 1300)
                    "sfx_w1_projector_tin_tap" -> launch {
                        delay(1450L)
                        services.gamepadService.rumbleTick(0.28f)
                        delay(240L)
                        services.gamepadService.rumbleTick(0.32f)
                    }
                    "sfx_w3_curtain_graze" -> services.gamepadService.rumble(0.22f, 0.32f, 460)
                    "sfx_w3_foundry_touchdown" -> services.gamepadService.rumbleLightHit(0.42f)
                    "sfx_w4_construct_fracture" -> services.gamepadService.rumbleLightHit(0.36f)
                    "sfx_w4_shield_crossing" -> services.gamepadService.rumble(0.38f, 0.24f, 680)
                    "sfx_w4_orbital_dock_denied" -> services.gamepadService.rumbleClick(0.52f)
                    "sfx_pod_launch",
                    "sfx_w2_astra_launch" -> services.gamepadService.rumble(0.56f, 0.36f, 1900)
                    "sfx_distant_gate_rumble" -> launch {
                        delay(180L)
                        services.gamepadService.rumble(0.46f, 0.18f, 1500)
                    }
                    "sfx_cine_zeke_radio_squelch" -> services.gamepadService.rumbleClick(0.72f)
                    "sfx_cine_dominion_register_seal" -> {
                        services.gamepadService.rumbleClick(0.70f)
                        launch {
                            delay(920L)
                            services.gamepadService.rumbleHeavyHit(0.72f)
                        }
                    }
                    "sfx_cine_elara_cryo_cable" -> launch {
                        delay(120L)
                        services.gamepadService.rumbleLightHit(0.65f)
                        delay(760L)
                        services.gamepadService.rumble(0.32f, 0.16f, 1300)
                    }
                    "sfx_cine_soloist_grid_coil" -> launch {
                        for (tMs in listOf(80L, 260L, 280L)) {
                            delay(tMs)
                            services.gamepadService.rumbleClick(0.65f)
                        }
                        delay(280L)
                        services.gamepadService.rumble(0.42f, 0.30f, 1450)
                    }
                    "sfx_cine_reunion_three_footsteps" -> launch {
                        for (gapMs in listOf(320L, 640L, 660L, 680L)) {
                            delay(gapMs)
                            services.gamepadService.rumbleTick(0.42f)
                        }
                    }
                }
            }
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
            delay(if (isIntroPrologue) durationMs else 1600L)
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

    val painter = rememberCinematicStillPainter(state.step.imagePath)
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
        isAnimatedTitleCard -> 6500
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
            val enterEasing = if (isAnimatedTitleCard) {
                CubicBezierEasing(0.45f, 0.0f, 0.25f, 1.0f)
            } else {
                FastOutSlowInEasing
            }
            enter.animateTo(1f, animationSpec = tween(durationMillis = transitionMs, easing = enterEasing))
            if (advanceRequested) advanceOnce()
        }
    }
    var titleCardTapReady by remember(stepKey) { mutableStateOf(false) }
    var titleCardEarlyDismissing by remember(stepKey) { mutableStateOf(false) }
    LaunchedEffect(stepKey, isAnimatedTitleCard, foreground) {
        if (foreground && isAnimatedTitleCard) {
            delay(2_500L)
            titleCardTapReady = true
            runCatching { focus.requestFocus() }
        }
    }
    val dimAlpha by animateFloatAsState(
        targetValue = if (contentDimmed || titleCardEarlyDismissing) 0f else 1f,
        animationSpec = tween(
            durationMillis = if (titleCardEarlyDismissing) 550 else fadeOutMs.toInt().coerceAtLeast(1),
            easing = when {
                titleCardEarlyDismissing -> FastOutSlowInEasing
                isAnimatedTitleCard -> CubicBezierEasing(0.38f, 0.0f, 0.22f, 1.0f)
                else -> LinearEasing
            }
        ),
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
            "sfx_intro_beast_strike" -> Color(0xFFD8F6FF)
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
                    if (!userSettings.disableHaptics) {
                        services.gamepadService.rumbleHeavyHit((ampDp / 18f).coerceIn(0.45f, 1.0f))
                    }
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
            val initialAmp = with(density) { (if (isBeast) 22.dp else 13.dp).toPx() }
            val tremorAmp = with(density) { (if (isBeast) 5.5.dp else 3.dp).toPx() }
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
        } else if (cue == "sfx_w1_cutter_pass") {
            val vibration = with(density) { 2.dp.toPx() }
            impactShakeY.animateTo(vibration, animationSpec = tween(220, easing = LinearEasing))
            for (cycle in 0 until 28) {
                val strength = (1f - (cycle - 22).coerceAtLeast(0) / 6f)
                val direction = if (cycle % 2 == 0) -1f else 1f
                impactShakeY.animateTo(direction * vibration * strength, animationSpec = tween(100, easing = LinearEasing))
            }
            impactShakeY.animateTo(0f, animationSpec = tween(180, easing = FastOutSlowInEasing))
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
                impactFlash.snapTo(0.22f)
                impactFlash.animateTo(0f, animationSpec = tween(durationMillis = 220, easing = LinearEasing))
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
                impactFlash.snapTo(0.55f)
                impactFlash.animateTo(0f, animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing))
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

    val triggerTitleCardTapAdvance: () -> Unit = {
        if (isAnimatedTitleCard && titleCardTapReady && !titleCardEarlyDismissing) {
            titleCardEarlyDismissing = true
            desktopScope.launch {
                delay(550L)
                advanceOnce()
            }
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
            interaction.completeAudioCue?.takeIf { it.isNotBlank() && state.sceneId != "scene_w2_orion_awakening" }?.let { doneCue ->
                services.audioDriver.executeAll(
                    listOf(AudioCommand.Play(AudioCueType.UI, doneCue, loop = false, fadeMs = 0L, gain = calibratedDesktopCinematicCueGain(doneCue)))
                )
            }
            if (!userSettings.disableHaptics && state.sceneId != "scene_anchor_drill") {
                if (state.sceneId == "scene_w2_orion_awakening") services.gamepadService.rumblePattern(SoundPulse.LATCH)
                else services.gamepadService.rumbleHeavyHit(0.75f)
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
                if (state.step.useHoldRamp && duckedByHold) {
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
                if (state.step.useHoldRamp) {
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
            if (state.step.useHoldRamp && duckedByHold) {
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
            .then(
                if (introActionLabel != null) Modifier
                else Modifier.semantics {
                    contentDescription = "Tap to continue cinematic"
                    onClick(label = "Continue") {
                        advanceOrReveal()
                        true
                    }
                }
            )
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
                    val isConfirm = event.key == Key.Enter || event.key == Key.Spacebar
                    if (interaction?.kind == CinematicInteractionKind.TAP || (introActionLabel != null && isConfirm)) {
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
                            if (change.isConsumed) break
                            rawParallaxX = (((change.position.x - wHalf) / wHalf) * maxParallaxPx).coerceIn(-maxParallaxPx, maxParallaxPx)
                            rawParallaxY = (((change.position.y - hHalf) / hHalf) * maxParallaxPx).coerceIn(-maxParallaxPx, maxParallaxPx)
                            if (isDrag && !interactionCompleted) {
                                val travel = when (interaction.kind) {
                                    CinematicInteractionKind.SWIPE_UP -> (startPos.y - change.position.y) / dragDistancePx
                                    CinematicInteractionKind.PULL_DOWN -> (change.position.y - startPos.y) / dragDistancePx
                                    CinematicInteractionKind.SLIDE_ALIGN -> (change.position.x - startPos.x) / dragDistancePx
                                    else -> 0f
                                }
                                val next = (baseProgress + travel).coerceIn(0f, 1f)
                                interactionProgress = next
                                val notch = (next * 8f).toInt()
                                if (state.step.useHoldRamp && notch != lastDuckNotch) {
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

        else -> if (isAnimatedTitleCard) {
            Modifier
                .focusRequester(focus)
                .onPreviewKeyEvent { event ->
                    if (titleCardTapReady && (event.key == Key.Enter || event.key == Key.Spacebar)) {
                        if (event.type == KeyEventType.KeyUp) triggerTitleCardTapAdvance()
                        true
                    } else false
                }
                .focusable()
                .then(
                    if (!titleCardTapReady) Modifier
                    else Modifier.semantics {
                        contentDescription = "Tap to continue cinematic"
                        onClick(label = "Continue") {
                            triggerTitleCardTapAdvance()
                            true
                        }
                    }
                )
                .pointerInput(stepKey, titleCardTapReady) {
                    if (!titleCardTapReady) return@pointerInput
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = true)
                        var releasedCleanly = false
                        while (true) {
                            val ev = awaitPointerEvent()
                            val change = ev.changes.firstOrNull() ?: break
                            if (change.isConsumed) break
                            if (ev.changes.none { it.pressed }) {
                                releasedCleanly = true
                                break
                            }
                        }
                        if (releasedCleanly) triggerTitleCardTapAdvance()
                    }
                }
        } else {
            Modifier
        }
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
            val outgoingPainter = rememberCinematicStillPainter(outgoing.imagePath)
            DesktopPortraitBackdrop(outgoingPainter, null,
                modifier = Modifier.graphicsLayer { alpha = outgoing.alpha * dimAlpha },
                extensionScale = outgoing.scale,
                extensionTranslationX = if (disableScreenshake) 0f else outgoing.translationX,
                extensionTranslationY = if (disableScreenshake) 0f else outgoing.translationY, animateCenter = true)
        }
        if (isAnimatedTitleCard) {
            DesktopAnimatedStarbornTitleCard(
                wordmarkPainter = rememberAssetPainter(
                    "drawable-nodpi/title_logo_hold_the_stars.webp",
                    fallback = ColorPainter(Color.Transparent),
                    async = false
                ),
                progress = progress,
                contentAlpha = contentAlpha,
                suppressFlashes = disableFlashes,
                modifier = Modifier.fillMaxSize()
            )
        } else if (!state.step.imagePath.isNullOrBlank()) {
            val isImpactBlackoutStep = state.step.audioCue == "sfx_intro_beast_strike" ||
                state.step.audioCue == "sfx_crash_impact"
            val dizzyRoll = if (isImpactBlackoutStep && !disableScreenshake) {
                cinematicLerp(0f, -1.7f, FastOutSlowInEasing.transform(progress.coerceIn(0f, 1f)))
            } else 0f
            DesktopPortraitBackdrop(painter, null,
                modifier = Modifier.graphicsLayer {
                    alpha = contentAlpha
                    rotationZ = dizzyRoll
                },
                extensionScale = effectiveScale,
                extensionTranslationX = effectiveTranslationX,
                extensionTranslationY = effectiveTranslationY,
                animateCenter = true,
                centerPainter = rememberCinematicPanelPainter(painter, state, progress, disableFlashes))
            if (isImpactBlackoutStep) {
                DesktopBeastStrikeBlackoutOverlay(
                    progress = progress,
                    contentAlpha = contentAlpha,
                    modifier = Modifier.fillMaxSize()
                )
            }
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
                onAccessibilityActivate = completeDesktopInteraction.takeIf { introActionLabel == null },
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
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .graphicsLayer { alpha = captionEntrance.value * dimAlpha }
                    .align(if (isCenteredPlate) Alignment.Center else Alignment.BottomCenter)
                    .then(
                        if (isCenteredPlate) {
                            Modifier.padding(horizontal = 32.dp)
                        } else {
                            Modifier
                                .navigationBarsPadding()
                                .padding(start = 28.dp, end = 28.dp, bottom = if (introActionLabel != null) 20.dp else 48.dp)
                        }
                    )
            ) {
                DesktopIllustratedCinematicCaption(
                    state = state,
                    showAdvanceCue = advanceMode == CinematicAdvanceMode.TAP && introActionLabel == null,
                    instantSubtitleReveal = advanceMode != CinematicAdvanceMode.TAP || isIntroPrologue,
                    revealAllRequest = revealAllRequest,
                    onRevealFinished = { captionRevealFinished = true },
                    onAdvance = requestAdvance,
                    services = services
                )
                if (introActionLabel != null) {
                    CarbonCinemaActionButton(
                        label = introActionLabel,
                        showDesktopKeyHint = true,
                        onClick = if (advanceMode == CinematicAdvanceMode.TAP) advanceOrReveal else completeDesktopInteraction
                    )
                }
            }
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
            speaker = state.step.speaker?.takeUnless { state.sceneId == "intro_prologue" && it == "????" },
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
private fun DesktopBeastStrikeBlackoutOverlay(
    progress: Float,
    contentAlpha: Float,
    modifier: Modifier = Modifier
) {
    val p = progress.coerceIn(0f, 1f)
    fun smoothstep(t: Float): Float {
        val c = t.coerceIn(0f, 1f)
        return c * c * (3f - 2f * c)
    }

    val crackGrow = smoothstep(p / 0.035f)
    val closure = when {
        p < 0.09f -> 0f
        p < 0.38f -> smoothstep((p - 0.09f) / 0.29f) * 0.68f
        p < 0.46f -> cinematicLerp(0.68f, 0.34f, smoothstep((p - 0.38f) / 0.08f))
        p < 0.52f -> cinematicLerp(0.34f, 0.42f, smoothstep((p - 0.46f) / 0.06f))
        p < 0.95f -> cinematicLerp(0.42f, 1.0f, smoothstep((p - 0.52f) / 0.43f))
        else -> 1f
    }

    val rayAnglesDeg = remember {
        floatArrayOf(12f, 44f, 78f, 112f, 148f, 182f, 214f, 246f, 278f, 312f, 342f)
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas
        val maxDim = kotlin.math.max(w, h)
        val impactX = w * 0.52f
        val impactY = h * 0.44f

        val crackVisibility = (1f - ((closure - 0.72f) / 0.28f).coerceIn(0f, 1f)) * contentAlpha
        if (crackGrow > 0.01f && crackVisibility > 0.01f) {
            val frostRadius = maxDim * 0.46f * crackGrow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFDFF8FF).copy(alpha = 0.26f * crackVisibility),
                        Color(0xFF8BE2FF).copy(alpha = 0.11f * crackVisibility),
                        Color.Transparent
                    ),
                    center = Offset(impactX, impactY),
                    radius = frostRadius.coerceAtLeast(1f)
                ),
                radius = frostRadius,
                center = Offset(impactX, impactY)
            )

            val rayLenMax = maxDim * 0.68f * crackGrow
            for (i in rayAnglesDeg.indices) {
                val baseRad = Math.toRadians(rayAnglesDeg[i].toDouble())
                val segCount = 4
                var prevX = impactX
                var prevY = impactY
                val reachFactor = if (i % 3 == 0) 1.0f else if (i % 2 == 0) 0.78f else 0.58f
                val totalLen = rayLenMax * reachFactor
                for (s in 1..segCount) {
                    val frac = s.toFloat() / segCount
                    val jitter = (((i * 37 + s * 19) % 11) - 5) * 0.032f
                    val ang = baseRad + jitter
                    val dist = totalLen * frac
                    val nextX = impactX + kotlin.math.cos(ang).toFloat() * dist
                    val nextY = impactY + kotlin.math.sin(ang).toFloat() * dist
                    val strokeW = ((1.2f - frac * 0.75f) * (if (i % 3 == 0) 2.8f else 1.8f)).coerceAtLeast(0.8f)
                    val lineAlpha = (0.72f - frac * 0.32f) * crackVisibility
                    drawLine(
                        color = Color(0xFF04101A).copy(alpha = lineAlpha * 0.55f),
                        start = Offset(prevX + 1.5f, prevY + 1.5f),
                        end = Offset(nextX + 1.5f, nextY + 1.5f),
                        strokeWidth = strokeW + 0.8f,
                        cap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFFE8FAFF).copy(alpha = lineAlpha),
                        start = Offset(prevX, prevY),
                        end = Offset(nextX, nextY),
                        strokeWidth = strokeW,
                        cap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                    prevX = nextX
                    prevY = nextY
                }
            }

            val ringRadii = floatArrayOf(0.065f, 0.145f, 0.25f)
            for (rIdx in ringRadii.indices) {
                val rDist = maxDim * ringRadii[rIdx] * crackGrow
                val ringAlpha = (0.52f - rIdx * 0.12f) * crackVisibility
                for (i in rayAnglesDeg.indices) {
                    if ((i + rIdx) % 4 == 3) continue
                    val a1 = Math.toRadians(rayAnglesDeg[i].toDouble())
                    val a2 = Math.toRadians(rayAnglesDeg[(i + 1) % rayAnglesDeg.size].toDouble())
                    val p1 = Offset(
                        impactX + kotlin.math.cos(a1).toFloat() * rDist,
                        impactY + kotlin.math.sin(a1).toFloat() * rDist
                    )
                    val p2 = Offset(
                        impactX + kotlin.math.cos(a2).toFloat() * (rDist * 0.96f),
                        impactY + kotlin.math.sin(a2).toFloat() * (rDist * 0.96f)
                    )
                    drawLine(
                        color = Color(0xFFDDF7FF).copy(alpha = ringAlpha),
                        start = p1,
                        end = p2,
                        strokeWidth = (1.6f - rIdx * 0.3f).coerceAtLeast(0.8f),
                        cap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                }
            }
        }

        if (closure > 0.005f) {
            val tunnelRadius = (maxDim * cinematicLerp(0.86f, 0.12f, closure)).coerceAtLeast(1f)
            val edgeAlpha = (0.35f + closure * 0.65f).coerceIn(0f, 1f)
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Transparent,
                        0.45f to Color(0xFF02070E).copy(alpha = (closure * 0.42f).coerceIn(0f, 1f)),
                        0.82f to Color(0xFF010409).copy(alpha = (edgeAlpha * 0.92f).coerceIn(0f, 1f)),
                        1.0f to Color.Black.copy(alpha = edgeAlpha)
                    ),
                    center = Offset(w * 0.5f, h * 0.48f),
                    radius = tunnelRadius
                )
            )

            val lidReach = (closure * 0.62f).coerceIn(0f, 0.62f)
            val feather = 0.22f
            val topSolid = (lidReach - feather * 0.55f).coerceAtLeast(0f)
            val topEnd = (lidReach + feather * 0.65f).coerceAtMost(1f)
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Black,
                        topSolid to Color.Black.copy(alpha = (0.88f + closure * 0.12f).coerceAtMost(1f)),
                        topEnd to Color.Transparent
                    ),
                    startY = 0f,
                    endY = h
                )
            )
            val botSolid = (1f - lidReach + feather * 0.55f).coerceAtMost(1f)
            val botStart = (1f - lidReach - feather * 0.65f).coerceAtLeast(0f)
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        botStart to Color.Transparent,
                        botSolid to Color.Black.copy(alpha = (0.88f + closure * 0.12f).coerceAtMost(1f)),
                        1.0f to Color.Black
                    ),
                    startY = 0f,
                    endY = h
                )
            )

            val blackoutVeil = smoothstep((closure - 0.76f) / 0.22f)
            if (blackoutVeil > 0.005f) {
                drawRect(color = Color.Black.copy(alpha = blackoutVeil))
            }
        }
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
        initialValue = 0.82f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "desktop_title_aura_pulse"
    )
    val p = progress.coerceIn(0f, 1f)
    val smoothProgress = FastOutSlowInEasing.transform(p)
    val backdropScale = cinematicLerp(1.105f, 1.01f, p)
    val backdropDriftXDp = cinematicLerp(-7f, 7f, p)
    val backdropDriftYDp = cinematicLerp(12f, -9f, p)

    val rawEnter = ((p - 0.110f) / 0.240f).coerceIn(0f, 1f)
    val smoothEnter = rawEnter * rawEnter * (3f - 2f * rawEnter)
    val wordmarkEnter = Math.pow(smoothEnter.toDouble(), 1.35).toFloat()
    val rawExit = ((p - 0.736f) / 0.182f).coerceIn(0f, 1f)
    val wordmarkExit = 1f - (rawExit * rawExit * (3f - 2f * rawExit))
    val wordmarkAlpha = (wordmarkEnter * wordmarkExit).coerceIn(0f, 1f)
    val logoScale = cinematicLerp(0.94f, 1.045f, smoothProgress)

    val climaxDelta = (p - 0.685f) / 0.15f
    val climaxCrest = kotlin.math.exp((-climaxDelta * climaxDelta).toDouble()).toFloat()

    BoxWithConstraints(
        modifier = modifier
            .background(Color(0xFF02040A)),
        contentAlignment = Alignment.Center
    ) {
        val isPortrait = maxHeight > maxWidth * 1.05f
        val logoWidthFrac = if (isPortrait) 0.93f else 0.72f
        val logoMaxWidthDp = 660.dp
        val logoOffsetYDp = -8f
        val logoAspectRatio = 1536f / 243f
        val starCenterX = 0.974f
        val starCenterY = 0.354f
        val spaceBackdropPath = if (isPortrait) {
            "images/cinematics/intro_title_space_backdrop_portrait.webp"
        } else {
            "images/cinematics/intro_title_space_backdrop.webp"
        }
        val spaceBackdropPainter = rememberAssetPainter(
            spaceBackdropPath,
            fallback = ColorPainter(Color(0xFF02040A)),
            async = false
        )

        Image(
            painter = spaceBackdropPainter,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = contentAlpha
                    scaleX = backdropScale
                    scaleY = backdropScale
                    translationX = backdropDriftXDp.dp.toPx()
                    translationY = backdropDriftYDp.dp.toPx()
                }
        )

        Canvas(modifier = Modifier.fillMaxSize().graphicsLayer { alpha = contentAlpha }) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.47f
            val maxDim = maxOf(size.width, size.height)
            val baseLogoW = minOf(size.width * logoWidthFrac, logoMaxWidthDp.toPx())
            val scaledLogoW = baseLogoW * logoScale
            val scaledLogoH = (baseLogoW / logoAspectRatio) * logoScale
            val starY = size.height * 0.5f + logoOffsetYDp.dp.toPx() +
                (starCenterY - 0.5f) * scaledLogoH

            drawRect(
                brush = Brush.radialGradient(
                    0.0f to Color.Transparent,
                    0.58f to Color.Transparent,
                    1.0f to Color.Black.copy(alpha = 0.48f),
                    center = Offset(cx, cy),
                    radius = maxDim * 0.72f
                )
            )

            if (!suppressFlashes) {
                val limbAurora = FastOutSlowInEasing.transform(((p - 0.02f) / 0.16f).coerceIn(0f, 1f)) *
                    (1f - ((p - 0.84f) / 0.14f).coerceIn(0f, 1f))
                val shieldBell = kotlin.math.sin((((p - 0.335f) / 0.130f).coerceIn(0f, 1f) * Math.PI)).toFloat()
                val planetRadius = size.width * (if (isPortrait) 0.92f else 0.62f)
                val planetCenterY = size.height * (if (isPortrait) 0.82f else 0.80f) + planetRadius
                if (limbAurora > 0.01f) {
                    drawRect(
                        brush = Brush.radialGradient(
                            0.0f to Color(0xFF42D6FF).copy(alpha = 0.11f * limbAurora * auraPulse),
                            0.55f to Color(0xFF105282).copy(alpha = 0.06f * limbAurora),
                            1.0f to Color.Transparent,
                            center = Offset(cx, size.height * 0.88f),
                            radius = size.width * 0.62f
                        )
                    )
                }
                if (shieldBell > 0.01f) {
                    val arcTopLeft = Offset(cx - planetRadius, planetCenterY - planetRadius)
                    val arcSize = androidx.compose.ui.geometry.Size(planetRadius * 2f, planetRadius * 2f)
                    drawArc(
                        color = Color(0xFF7BE8FF).copy(alpha = 0.28f * shieldBell),
                        startAngle = 242f,
                        sweepAngle = 56f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.4.dp.toPx())
                    )
                    val outerR = planetRadius + 9.dp.toPx()
                    drawArc(
                        color = Color(0xFFFFD884).copy(alpha = 0.16f * shieldBell),
                        startAngle = 248f,
                        sweepAngle = 44f,
                        useCenter = false,
                        topLeft = Offset(cx - outerR, planetCenterY - outerR),
                        size = androidx.compose.ui.geometry.Size(outerR * 2f, outerR * 2f),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 0.9.dp.toPx())
                    )
                    for (deg in listOf(252.0, 264.0, 276.0, 288.0)) {
                        val rad = Math.toRadians(deg)
                        val nx = cx + (outerR * kotlin.math.cos(rad)).toFloat()
                        val ny = planetCenterY + (outerR * kotlin.math.sin(rad)).toFloat()
                        drawCircle(
                            color = Color(0xFFA8F0FF).copy(alpha = 0.45f * shieldBell),
                            radius = 1.8.dp.toPx(),
                            center = Offset(nx, ny)
                        )
                    }
                }
            }

            val cyanBloomAlpha = (0.08f + 0.13f * climaxCrest) * auraPulse * wordmarkAlpha
            val goldBloomAlpha = (0.07f + 0.14f * climaxCrest) * auraPulse * wordmarkAlpha
            drawRect(
                brush = Brush.radialGradient(
                    0.0f to Color(0xFF38C6FF).copy(alpha = cyanBloomAlpha),
                    0.42f to Color(0xFF134B7A).copy(alpha = cyanBloomAlpha * 0.42f),
                    0.78f to Color(0xFF071B33).copy(alpha = cyanBloomAlpha * 0.12f),
                    1.0f to Color.Transparent,
                    center = Offset(cx, cy),
                    radius = maxDim * (0.44f + 0.07f * climaxCrest)
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    0.0f to Color(0xFFFFCA62).copy(alpha = goldBloomAlpha),
                    0.50f to Color(0xFFFFB347).copy(alpha = goldBloomAlpha * 0.32f),
                    1.0f to Color.Transparent,
                    center = Offset(cx, cy),
                    radius = maxDim * (0.24f + 0.06f * climaxCrest)
                )
            )

            for (i in 0 until 68) {
                val plane = when {
                    i % 6 == 0 -> 2
                    i % 3 == 0 -> 1
                    else -> 0
                }
                val sxBase = ((i * 131 + 47) % 1000) / 1000f
                val syBase = ((i * 197 + 83) % 1000) / 1000f
                val totalDriftY = when (plane) {
                    2 -> 0.36f * p
                    1 -> 0.13f * p
                    else -> 0.048f * p
                }
                val totalDriftX = when (plane) {
                    2 -> 0.0f
                    1 -> 0.022f * p
                    else -> 0.009f * p
                }
                val syNorm = if (!suppressFlashes) ((syBase - totalDriftY) + 2f) % 1f else syBase
                val sxNorm = if (!suppressFlashes && plane == 2) {
                    (sxBase + 0.015f * kotlin.math.sin((p * 18.85f + i).toDouble()).toFloat()).coerceIn(0.02f, 0.98f)
                } else ((sxBase + totalDriftX) % 1f)
                val twinkle = if (suppressFlashes) 0.65f
                else 0.32f + 0.68f * (0.5f + 0.5f * kotlin.math.sin((p * 37.70f + i * 1.71f).toDouble()).toFloat())
                val r = when (plane) {
                    2 -> (1.35f + (i % 2) * 0.45f).dp.toPx()
                    1 -> 0.95f.dp.toPx()
                    else -> (0.58f + (i % 3) * 0.26f).dp.toPx()
                }
                val col = when {
                    plane == 2 && i % 12 == 0 -> Color(0xFFFFDE8A)
                    plane == 2 -> Color(0xFF8BE8FF)
                    i % 5 == 0 -> Color(0xFFFFE29A)
                    i % 3 == 0 -> Color(0xFF9BEBFF)
                    else -> Color(0xFFEAF6FF)
                }
                val baseAlpha = when (plane) {
                    2 -> 0.50f + 0.16f * climaxCrest
                    1 -> 0.48f
                    else -> 0.38f
                }
                drawCircle(
                    color = col.copy(alpha = (twinkle * baseAlpha).coerceIn(0f, 0.85f)),
                    radius = r,
                    center = Offset(sxNorm * size.width, syNorm * size.height)
                )
            }

            if (!suppressFlashes) {
                fun drawMeteor(tStart: Float, tDur: Float, x0: Float, y0: Float, x1: Float, y1: Float, tint: Color) {
                    val mt = (p - tStart) / tDur
                    if (mt in 0f..1f) {
                        val headT = FastOutSlowInEasing.transform(mt)
                        val tailT = (headT - 0.28f).coerceAtLeast(0f)
                        val env = kotlin.math.sin(mt.toDouble() * Math.PI).toFloat()
                        val hx = cinematicLerp(x0, x1, headT) * size.width
                        val hy = cinematicLerp(y0, y1, headT) * size.height
                        val tx = cinematicLerp(x0, x1, tailT) * size.width
                        val ty = cinematicLerp(y0, y1, tailT) * size.height
                        drawLine(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    tint.copy(alpha = 0.45f * env),
                                    Color.White.copy(alpha = 0.85f * env)
                                ),
                                start = Offset(tx, ty),
                                end = Offset(hx, hy)
                            ),
                            start = Offset(tx, ty),
                            end = Offset(hx, hy),
                            strokeWidth = 1.6.dp.toPx()
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.90f * env),
                            radius = 1.9.dp.toPx(),
                            center = Offset(hx, hy)
                        )
                    }
                }
                drawMeteor(0.220f, 0.036f, 0.14f, 0.15f, 0.36f, 0.24f, Color(0xFF8BE8FF))
                drawMeteor(0.535f, 0.036f, 0.86f, 0.63f, 0.65f, 0.72f, Color(0xFFFFDE8A))

                val sigCenter = Offset(size.width * 0.78f, size.height * 0.21f)
                for ((ringStart, maxR) in listOf(0.478f to 36.dp.toPx(), 0.506f to 44.dp.toPx())) {
                    val rt = (p - ringStart) / 0.075f
                    if (rt in 0f..1f) {
                        val eased = FastOutSlowInEasing.transform(rt)
                        val rAlpha = (1f - rt) * kotlin.math.sin((rt.coerceAtMost(0.35f) / 0.35f) * Math.PI / 2.0).toFloat()
                        drawCircle(
                            color = Color(0xFF9BEBFF).copy(alpha = 0.38f * rAlpha),
                            radius = 2.dp.toPx() + maxR * eased,
                            center = sigCenter,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.1.dp.toPx())
                        )
                    }
                }
                if (p in 0.470f..0.590f) {
                    val starGlow = kotlin.math.sin(((p - 0.470f) / 0.120f) * Math.PI).toFloat()
                    drawCircle(
                        color = Color(0xFFFFE8A8).copy(alpha = 0.78f * starGlow),
                        radius = 2.4.dp.toPx(),
                        center = sigCenter
                    )
                }
            }

            if (!suppressFlashes && p in 0.602f..0.785f && wordmarkAlpha > 0.02f) {
                val expandT = FastOutSlowInEasing.transform(((p - 0.602f) / 0.125f).coerceIn(0f, 1f))
                val fadeEnv = kotlin.math.sin((((p - 0.602f) / 0.183f).coerceIn(0f, 1f) * Math.PI)).toFloat()
                val flareHalfW = size.width * 0.56f * expandT
                if (flareHalfW > 2f) {
                    val flareAlpha = (0.50f * fadeEnv * auraPulse * wordmarkAlpha).coerceIn(0f, 0.52f)
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xFF7BE8FF).copy(alpha = flareAlpha * 0.80f),
                                Color(0xFFFFE6A3).copy(alpha = (flareAlpha * 1.25f).coerceAtMost(0.65f)),
                                Color(0xFF7BE8FF).copy(alpha = flareAlpha * 0.80f),
                                Color.Transparent
                            ),
                            startX = cx - flareHalfW,
                            endX = cx + flareHalfW
                        ),
                        start = Offset(cx - flareHalfW, starY),
                        end = Offset(cx + flareHalfW, starY),
                        strokeWidth = 2.4.dp.toPx()
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .widthIn(max = minOf(maxWidth * logoWidthFrac, logoMaxWidthDp))
                .fillMaxWidth()
                .aspectRatio(logoAspectRatio)
                .graphicsLayer {
                    scaleX = logoScale
                    scaleY = logoScale
                    translationY = logoOffsetYDp.dp.toPx()
                }
        ) {
            Image(
                painter = wordmarkPainter,
                contentDescription = "Hold the Stars",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = wordmarkAlpha * contentAlpha }
            )

            if (!suppressFlashes && p >= 0.595f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val starX = size.width * starCenterX
                    val starY = size.height * starCenterY

                    val igniteIn = FastOutSlowInEasing.transform(((p - 0.595f) / 0.085f).coerceIn(0f, 1f))
                    val climaxPeak = if (p in 0.595f..0.770f) {
                        kotlin.math.sin(((p - 0.595f) / 0.175f) * Math.PI).toFloat()
                    } else 0f
                    val gracePulse = if (p in 0.822f..0.888f) {
                        kotlin.math.sin(((p - 0.822f) / 0.066f) * Math.PI).toFloat() * 0.35f
                    } else 0f
                    val solitaryHold = 0.58f + 0.42f * climaxPeak + gracePulse
                    val rawStarExit = ((p - 0.905f) / 0.088f).coerceIn(0f, 1f)
                    val starFadeOut = 1f - (rawStarExit * rawStarExit * (3f - 2f * rawStarExit))
                    val glint = (igniteIn * solitaryHold * starFadeOut).coerceIn(0f, 1f)

                    if (glint > 0.01f) {
                        val armH = (12f + 26f * glint).dp.toPx()
                        val armV = (9f + 19f * glint).dp.toPx()
                        drawCircle(
                            brush = Brush.radialGradient(
                                0.0f to Color.White.copy(alpha = 0.88f * glint),
                                0.45f to Color(0xFFFFE6A3).copy(alpha = 0.44f * glint),
                                1.0f to Color.Transparent,
                                center = Offset(starX, starY),
                                radius = (12f + 14f * glint).dp.toPx()
                            ),
                            radius = (12f + 14f * glint).dp.toPx(),
                            center = Offset(starX, starY)
                        )
                        drawLine(
                            brush = Brush.horizontalGradient(
                                listOf(Color.Transparent, Color.White.copy(alpha = 0.90f * glint), Color.Transparent),
                                startX = starX - armH,
                                endX = starX + armH
                            ),
                            start = Offset(starX - armH, starY),
                            end = Offset(starX + armH, starY),
                            strokeWidth = 1.8.dp.toPx()
                        )
                        drawLine(
                            brush = Brush.verticalGradient(
                                listOf(Color.Transparent, Color(0xFFFFE8AD).copy(alpha = 0.84f * glint), Color.Transparent),
                                startY = starY - armV,
                                endY = starY + armV
                            ),
                            start = Offset(starX, starY - armV),
                            end = Offset(starX, starY + armV),
                            strokeWidth = 1.6.dp.toPx()
                        )
                    }
                }
            }
        }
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

