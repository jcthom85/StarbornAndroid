package com.example.starborn.desktop.ui

import com.example.starborn.shared.puzzle.choirSelectionPitch
import com.example.starborn.shared.puzzle.playChoicePreview
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.starborn.data.local.UserSettings
import com.example.starborn.desktop.DesktopAppServices
import com.example.starborn.desktop.DesktopInputDevice
import com.example.starborn.domain.audio.AudioCommand
import com.example.starborn.domain.audio.AudioCueType
import com.example.starborn.domain.model.TuningPuzzle
import com.example.starborn.shared.puzzle.ChoicePuzzlePanel
import com.example.starborn.shared.puzzle.ChronoCoilPanel
import com.example.starborn.shared.puzzle.CounterTunePanel
import com.example.starborn.shared.puzzle.CounterTuneSignal
import com.example.starborn.shared.puzzle.CounterTuneStep
import com.example.starborn.shared.puzzle.PrismOpticsPanel
import com.example.starborn.shared.puzzle.PuzzleChoices
import com.example.starborn.shared.puzzle.PuzzleCueKind
import com.example.starborn.shared.puzzle.SignalDial
import com.example.starborn.shared.puzzle.dialPitch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private val ScopeCyan = Color(0xFF00F5D4)
private val ScopeGreen = Color(0xFF00E676)
private val ScopeAmber = Color(0xFFFFB703)
private val TerminalDark = Color(0xFF060A12)

@Composable
fun DesktopTuningPuzzleDialog(
    services: DesktopAppServices,
    puzzle: TuningPuzzle,
    onSuccess: () -> Unit,
    onDismiss: () -> Unit,
    onValues: (Map<String, Float>) -> Unit = {}
) {
    val settings by services.userSettingsStore.settings.collectAsState(initial = UserSettings())
    val inputDevice by services.gamepadService.activeInputDevice.collectAsState()
    val reducedMotion = settings.disableScreenshake || settings.disableFlashes
    val hapticsEnabled = !settings.disableHaptics

    val sliderValues = remember(puzzle) {
        mutableStateMapOf<String, Float>().apply {
            puzzle.sliders.forEach { slider ->
                put(slider.id, slider.initial)
            }
        }
    }

    fun isCurrentlyTuned(): Boolean = puzzle.sliders.all { slider ->
        val current = sliderValues[slider.id] ?: slider.initial
        abs(current - slider.target) <= slider.tolerance
    }
    val isTuned = isCurrentlyTuned()

    val choicePanel = ChoicePuzzlePanel.forPresentation(puzzle.presentation)
    var feedback by remember(puzzle.id) { mutableStateOf<String?>(null) }
    var submitted by remember(puzzle.id) { mutableStateOf(false) }
    var focusedRow by remember(puzzle.id) { mutableIntStateOf(0) }
    var counterTuneStep by remember(puzzle.id) { mutableIntStateOf(0) }
    var lastTickNanos by remember { mutableLongStateOf(0L) }
    var hintVisible by remember(puzzle.id) { mutableStateOf(false) }
    var simulationRunId by remember(puzzle.id) { mutableIntStateOf(0) }
    var isSimulating by remember(puzzle.id) { mutableStateOf(false) }
    val simAnim = remember(puzzle.id) { Animatable(0f) }

    fun currentDials(): List<SignalDial> = puzzle.sliders.map {
        SignalDial(
            id = it.id,
            value = sliderValues[it.id] ?: it.initial,
            min = it.min,
            max = it.max,
            target = it.target,
            tolerance = it.tolerance
        )
    }

    val puzzleScope = rememberCoroutineScope()
    var cancellationSilenced by remember { mutableStateOf(false) }
    DisposableEffect(services) {
        onDispose {
            if (cancellationSilenced) {
                services.audioDriver.executeAll(
                    listOf(
                        AudioCommand.Restore(AudioCueType.MUSIC, fadeMs = 450L),
                        AudioCommand.Restore(AudioCueType.AMBIENT, fadeMs = 450L)
                    )
                )
            }
        }
    }

    val prism = puzzle.presentation == "prism_optics"
    fun playPuzzleCue(kind: PuzzleCueKind, pitch: Float = 1f) {
        when (kind) {
            PuzzleCueKind.DIAL_TICK -> {
                val now = System.nanoTime()
                if (now - lastTickNanos >= (if (prism) 65_000_000L else 32_000_000L)) {
                    lastTickNanos = now
                    services.audioDriver.execute(
                        AudioCommand.Play(
                            type = AudioCueType.UI,
                            cueId = "ui_click",
                            loop = false,
                            gain = if (prism) .28f else .42f,
                            pitch = pitch.coerceIn(0.65f, 1.5f)
                        )
                    )
                    if (hapticsEnabled) services.gamepadService.rumbleTick(if (prism) .22f else .28f)
                }
            }
            PuzzleCueKind.STAGE_LOCK -> {
                services.audioDriver.execute(
                    AudioCommand.Play(
                        type = AudioCueType.UI,
                        cueId = "sfx_workshop_success",
                        loop = false,
                        gain = if (prism) .42f else .68f,
                        pitch = pitch.coerceIn(0.8f, 1.4f)
                    )
                )
                if (hapticsEnabled) services.gamepadService.rumbleClick(if (prism) .45f else .55f)
            }
            PuzzleCueKind.CANCELLATION -> {
                cancellationSilenced = true
                services.audioDriver.executeAll(
                    listOf(
                        AudioCommand.Play(
                            type = AudioCueType.UI,
                            cueId = "sfx_w1_wave_cancel_null",
                            loop = false,
                            gain = 0.78f,
                            pitch = 1f
                        ),
                        AudioCommand.Duck(AudioCueType.MUSIC, gain = 0.04f, fadeMs = 160L),
                        AudioCommand.Duck(AudioCueType.AMBIENT, gain = 0.05f, fadeMs = 160L)
                    )
                )
                if (hapticsEnabled) services.gamepadService.rumbleTick(0.32f)
                puzzleScope.launch {
                    kotlinx.coroutines.delay(2_000L)
                    if (cancellationSilenced) {
                        cancellationSilenced = false
                        services.audioDriver.executeAll(
                            listOf(
                                AudioCommand.Restore(AudioCueType.MUSIC, fadeMs = 750L),
                                AudioCommand.Restore(AudioCueType.AMBIENT, fadeMs = 750L)
                            )
                        )
                    }
                }
            }
            PuzzleCueKind.SIMULATION_STEP -> {
                services.audioDriver.execute(
                    AudioCommand.Play(
                        type = AudioCueType.UI,
                        cueId = "ui_confirm",
                        loop = false,
                        gain = 0.48f,
                        pitch = pitch.coerceIn(0.75f, 1.5f)
                    )
                )
            }
            PuzzleCueKind.CHOIR_VOICE -> {
                services.audioDriver.execute(
                    AudioCommand.Play(
                        type = AudioCueType.UI,
                        cueId = "wpn_orion_bowl_resonance",
                        loop = false,
                        gain = 0.62f,
                        pitch = pitch.coerceIn(0.65f, 1.85f)
                    )
                )
            }
            PuzzleCueKind.CHOIR_CHORD -> {
                services.audioDriver.execute(
                    AudioCommand.Play(
                        type = AudioCueType.UI,
                        cueId = "sfx_intro_chorus_answer",
                        loop = false,
                        gain = 0.88f,
                        pitch = 1f
                    )
                )
                if (hapticsEnabled) services.gamepadService.rumble(0.32f, 0.60f, 190)
            }
            PuzzleCueKind.SUBMIT_SUCCESS -> {
                val cue = puzzle.audioCue?.takeIf { it.isNotBlank() } ?: "sfx_chime_splice"
                services.audioDriver.execute(
                    AudioCommand.Play(
                        type = AudioCueType.UI,
                        cueId = cue,
                        loop = false,
                        gain = 0.85f,
                        pitch = 1f
                    )
                )
                if (hapticsEnabled) services.gamepadService.rumble(0.30f, 0.55f, 160)
            }
            PuzzleCueKind.SUBMIT_ERROR -> {
                services.audioDriver.execute(
                    AudioCommand.Play(
                        type = AudioCueType.UI,
                        cueId = "sfx_ui_error",
                        loop = false,
                        gain = 0.72f,
                        pitch = 0.96f
                    )
                )
                if (hapticsEnabled) services.gamepadService.rumble(0.45f, 0.20f, 130)
            }
        }
    }

    fun completePuzzle(playCue: Boolean = true) {
        if (submitted) return
        submitted = true
        if (playCue) {
            if (choicePanel == ChoicePuzzlePanel.CHOIR_LOCK) {
                playPuzzleCue(PuzzleCueKind.CHOIR_CHORD, 1f)
            } else {
                playPuzzleCue(PuzzleCueKind.SUBMIT_SUCCESS, 1f)
            }
        }
        onValues(sliderValues.toMap())
        onSuccess()
    }

    fun triggerChoiceSubmission() {
        if (submitted || isSimulating) return
        if (puzzle.sliders.any { (sliderValues[it.id] ?: it.initial) < 0f }) return
        feedback = null
        isSimulating = true
        simulationRunId += 1
    }

    LaunchedEffect(simulationRunId) {
        if (simulationRunId == 0) return@LaunchedEffect
        playChoicePreview(
            panel = choicePanel,
            animation = simAnim,
            reducedMotion = reducedMotion,
            value = { id -> sliderValues.getValue(id) },
            cue = ::playPuzzleCue
        )
        isSimulating = false
        if (isCurrentlyTuned()) {
            completePuzzle(playCue = true)
        } else {
            feedback = puzzle.failureHint
            playPuzzleCue(PuzzleCueKind.SUBMIT_ERROR)
        }
    }

    fun stepContinuousDial(id: String, delta: Float) {
        val def = puzzle.sliders.firstOrNull { it.id == id } ?: return
        val cur = sliderValues[id] ?: def.initial
        val next = (cur + delta).coerceIn(def.min, def.max)
        if (next != cur) {
            sliderValues[id] = next
            feedback = null
            playPuzzleCue(PuzzleCueKind.DIAL_TICK, dialPitch(next, def.min, def.max))
        }
    }

    fun handleKeyEvent(keyEvent: KeyEvent): Boolean {
        if (keyEvent.type != KeyEventType.KeyDown) return false
        val key = keyEvent.key
        if (key == Key.Escape) {
            onDismiss()
            return true
        }
        if (submitted || isSimulating) return true

        val isConfirm = key == Key.Enter || key == Key.NumPadEnter || key == Key.Spacebar
        val isCoarseLeft = key == Key.Q || key == Key.LeftBracket
        val isCoarseRight = key == Key.E || key == Key.RightBracket

        when {
            puzzle.presentation == "counter_tune" -> {
                val step = CounterTuneStep.entries[counterTuneStep.coerceIn(0, CounterTuneStep.entries.lastIndex)]
                val signal = CounterTuneSignal(currentDials())
                val active = when (step) {
                    CounterTuneStep.PULSE -> signal.sweep
                    CounterTuneStep.COOLING -> signal.cooling
                    CounterTuneStep.GROUND -> signal.ground
                }
                val unitStep = if (step == CounterTuneStep.GROUND) 5f else 1f
                val coarseStep = unitStep * 5f
                return when {
                    key == Key.H -> {
                        if (!signal.ready(step)) hintVisible = !hintVisible
                        true
                    }
                    key == Key.DirectionLeft -> {
                        stepContinuousDial(active.id, -(if (keyEvent.isShiftPressed) coarseStep else unitStep))
                        true
                    }
                    key == Key.DirectionRight -> {
                        stepContinuousDial(active.id, if (keyEvent.isShiftPressed) coarseStep else unitStep)
                        true
                    }
                    isCoarseLeft -> {
                        stepContinuousDial(active.id, -coarseStep)
                        true
                    }
                    isCoarseRight -> {
                        stepContinuousDial(active.id, coarseStep)
                        true
                    }
                    key == Key.Backspace || key == Key.One || key == Key.DirectionUp -> {
                        if (counterTuneStep > 0) {
                            counterTuneStep -= 1
                            feedback = null
                            playPuzzleCue(PuzzleCueKind.DIAL_TICK, 0.9f)
                        }
                        true
                    }
                    isConfirm -> {
                        if (signal.ready(step)) {
                            feedback = null
                            if (step == CounterTuneStep.GROUND) {
                                completePuzzle()
                            } else {
                                sliderValues[active.id] = active.target
                                playPuzzleCue(PuzzleCueKind.STAGE_LOCK, 1.18f + counterTuneStep * 0.1f)
                                counterTuneStep += 1
                            }
                        } else {
                            feedback = "Signal still active."
                            playPuzzleCue(PuzzleCueKind.SUBMIT_ERROR)
                        }
                        true
                    }
                    else -> false
                }
            }

            puzzle.presentation == "prism_optics" || puzzle.presentation == "chrono_trace" -> {
                val rowIds = if (puzzle.presentation == "prism_optics") {
                    listOf("angle", "freq", "lux")
                } else {
                    listOf("damping", "pitch", "dilation")
                }
                val safeRow = focusedRow.coerceIn(0, rowIds.lastIndex)
                val activeId = rowIds[safeRow]
                val baseStep = if (activeId == "dilation") 2f else 1f
                val coarseStep = baseStep * 8f
                return when {
                    key == Key.DirectionUp -> {
                        focusedRow = (safeRow - 1 + rowIds.size) % rowIds.size
                        playPuzzleCue(PuzzleCueKind.DIAL_TICK, 0.94f)
                        true
                    }
                    key == Key.DirectionDown -> {
                        focusedRow = (safeRow + 1) % rowIds.size
                        playPuzzleCue(PuzzleCueKind.DIAL_TICK, 1.06f)
                        true
                    }
                    key == Key.DirectionLeft -> {
                        stepContinuousDial(activeId, -(if (keyEvent.isShiftPressed) coarseStep else baseStep))
                        true
                    }
                    key == Key.DirectionRight -> {
                        stepContinuousDial(activeId, if (keyEvent.isShiftPressed) coarseStep else baseStep)
                        true
                    }
                    isCoarseLeft -> {
                        stepContinuousDial(activeId, -coarseStep)
                        true
                    }
                    isCoarseRight -> {
                        stepContinuousDial(activeId, coarseStep)
                        true
                    }
                    isConfirm -> {
                        if (isCurrentlyTuned()) {
                            completePuzzle(playCue = !prism)
                        } else {
                            feedback = puzzle.failureHint
                            playPuzzleCue(PuzzleCueKind.SUBMIT_ERROR)
                        }
                        true
                    }
                    else -> false
                }
            }

            choicePanel != null -> {
                if (key == Key.H && choicePanel == ChoicePuzzlePanel.CHOIR_LOCK) {
                    hintVisible = !hintVisible
                    return true
                }
                val rows = puzzle.sliders
                if (rows.isEmpty()) return false
                val safeRow = focusedRow.coerceIn(0, rows.lastIndex)
                val activeSlider = rows[safeRow]
                val maxChoice = activeSlider.max.roundToInt().coerceAtLeast(0)
                val curChoice = (sliderValues[activeSlider.id] ?: activeSlider.initial).roundToInt()
                return when {
                    key == Key.DirectionUp -> {
                        if (rows.size > 1) {
                            focusedRow = (safeRow - 1 + rows.size) % rows.size
                            playPuzzleCue(PuzzleCueKind.DIAL_TICK, 0.94f)
                        }
                        true
                    }
                    key == Key.DirectionDown -> {
                        if (rows.size > 1) {
                            focusedRow = (safeRow + 1) % rows.size
                            playPuzzleCue(PuzzleCueKind.DIAL_TICK, 1.06f)
                        }
                        true
                    }
                    key == Key.DirectionLeft || isCoarseLeft || key == Key.DirectionRight || isCoarseRight -> {
                        val left = key == Key.DirectionLeft || isCoarseLeft
                        val next = when {
                            curChoice < 0 -> if (left) maxChoice else 0
                            left -> (curChoice - 1).coerceAtLeast(0)
                            else -> (curChoice + 1).coerceAtMost(maxChoice)
                        }
                        sliderValues[activeSlider.id] = next.toFloat()
                        feedback = null
                        if (choicePanel == ChoicePuzzlePanel.CHOIR_LOCK) {
                            playPuzzleCue(PuzzleCueKind.CHOIR_VOICE, choirSelectionPitch(activeSlider.id, next))
                        } else {
                            playPuzzleCue(PuzzleCueKind.DIAL_TICK, dialPitch(next.toFloat(), 0f, maxChoice.coerceAtLeast(1).toFloat()))
                        }
                        true
                    }
                    isConfirm -> {
                        val unselectedIdx = rows.indexOfFirst { (sliderValues[it.id] ?: it.initial) < 0f }
                        if (unselectedIdx >= 0) {
                            focusedRow = unselectedIdx
                            playPuzzleCue(PuzzleCueKind.DIAL_TICK, 1f)
                        } else {
                            triggerChoiceSubmission()
                        }
                        true
                    }
                    else -> false
                }
            }

            else -> {
                val rows = puzzle.sliders
                if (rows.isEmpty()) return false
                val safeRow = focusedRow.coerceIn(0, rows.lastIndex)
                val activeSlider = rows[safeRow]
                return when {
                    key == Key.DirectionUp -> {
                        focusedRow = (safeRow - 1 + rows.size) % rows.size
                        true
                    }
                    key == Key.DirectionDown -> {
                        focusedRow = (safeRow + 1) % rows.size
                        true
                    }
                    key == Key.DirectionLeft -> {
                        stepContinuousDial(activeSlider.id, if (keyEvent.isShiftPressed) -5f else -1f)
                        true
                    }
                    key == Key.DirectionRight -> {
                        stepContinuousDial(activeSlider.id, if (keyEvent.isShiftPressed) 5f else 1f)
                        true
                    }
                    isConfirm -> {
                        if (isCurrentlyTuned()) completePuzzle() else playPuzzleCue(PuzzleCueKind.SUBMIT_ERROR)
                        true
                    }
                    else -> false
                }
            }
        }
    }

    val controlsHint = when (inputDevice) {
        DesktopInputDevice.GAMEPAD_PLAYSTATION -> "D-Pad: Select/Tune · L1/R1: Coarse · (✕): Confirm · (○): Cancel"
        DesktopInputDevice.GAMEPAD_XBOX_DECK -> "D-Pad: Select/Tune · LB/RB: Coarse · (A): Confirm · (B): Cancel"
        DesktopInputDevice.KEYBOARD_MOUSE -> if (choicePanel == ChoicePuzzlePanel.CHOIR_LOCK) {
            "Arrows to select · H for hint · Enter to join · Esc to cancel"
        } else if (puzzle.presentation == "counter_tune") {
            "Arrows to tune · Q/E for coarse steps · H for hint · Enter to hold · Esc to cancel"
        } else "Arrows: Select/Tune · Shift+Arrows: Coarse · Enter: Confirm · Esc: Cancel"
    }

    val usesEmbeddedSubmit = puzzle.presentation in setOf("counter_tune", "prism_optics", "chrono_trace")
    val showReadyBadge = (choicePanel == null && isTuned) || submitted
    val themeAccent = when (puzzle.presentation) {
        "prism_optics" -> Color(0xFF7FE6FF)
        "chrono_trace" -> Color(0xFFB39DFF)
        "conveyor_override", "hazard_cycle" -> Color(0xFFFFBE78)
        "graviton_well" -> Color(0xFF8BE8FF)
        "choir_lock" -> Color(0xFFFFDA8A)
        else -> ScopeCyan
    }

    Dialog(
        onDismissRequest = onDismiss
    ) {
        val dialogFocus = remember { FocusRequester() }
        // When the focused hint disables on lock, keep Enter and the next dial's keys in the dialog.
        val dialLocked = puzzle.presentation == "counter_tune" &&
            CounterTuneSignal(currentDials()).ready(CounterTuneStep.entries[counterTuneStep])
        LaunchedEffect(puzzle.id, counterTuneStep, dialLocked) {
            withFrameNanos { }
            runCatching { dialogFocus.requestFocus() }
        }
        Surface(
            modifier = Modifier
                .width(640.dp)
                .heightIn(max = 750.dp)
                .testTag("calibration-terminal-dialog")
                .focusRequester(dialogFocus)
                .onPreviewKeyEvent(::handleKeyEvent)
                .focusable(),
            shape = RoundedCornerShape(16.dp),
            color = TerminalDark,
            border = BorderStroke(1.5.dp, if (showReadyBadge) ScopeGreen else themeAccent.copy(alpha = 0.85f)),
            shadowElevation = 24.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "CALIBRATION TERMINAL",
                            color = themeAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = LocalStarbornFonts.current.orbitron,
                            letterSpacing = 1.5.sp
                        )
                        Text(
                            text = puzzle.title,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    val badgeText = when {
                        isSimulating -> "RUNNING TEST"
                        showReadyBadge -> "LOCK READY"
                        else -> "CALIBRATING"
                    }
                    val badgeColor = when {
                        isSimulating -> themeAccent
                        showReadyBadge -> ScopeGreen
                        else -> ScopeAmber
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = badgeColor.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.85f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (showReadyBadge) Icons.Filled.CheckCircle else Icons.Filled.Lock,
                                contentDescription = null,
                                tint = badgeColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = badgeText,
                                color = badgeColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = LocalStarbornFonts.current.orbitron
                            )
                        }
                    }
                }

                HorizontalDivider(color = themeAccent.copy(alpha = 0.28f), thickness = 1.dp)

                Box(modifier = Modifier.weight(1f, fill = false).fillMaxWidth()) {
                    when {
                        choicePanel != null -> {
                            PuzzleChoices(
                                panel = choicePanel,
                                prompt = puzzle.prompt,
                                hint = puzzle.failureHint,
                                hintVisible = hintVisible,
                                onToggleHint = { hintVisible = !hintVisible },
                                dials = currentDials(),
                                feedback = feedback,
                                onChange = { id, value ->
                                    if (!isSimulating) {
                                        sliderValues[id] = value
                                        feedback = null
                                    }
                                },
                                focusedRow = focusedRow,
                                onCue = ::playPuzzleCue,
                                simulationProgress = if (isSimulating) simAnim.value else -1f,
                                reducedMotion = reducedMotion
                            )
                        }
                        puzzle.presentation == "prism_optics" -> {
                            PrismOpticsPanel(
                                dials = currentDials(),
                                onChange = { id, value ->
                                    sliderValues[id] = value
                                    feedback = null
                                },
                                onCapture = {
                                    if (isCurrentlyTuned()) completePuzzle(playCue = false) else {
                                        feedback = puzzle.failureHint
                                        playPuzzleCue(PuzzleCueKind.SUBMIT_ERROR)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                reducedMotion = reducedMotion,
                                focusedRow = focusedRow,
                                feedbackOverride = feedback,
                                onCue = ::playPuzzleCue
                            )
                        }
                        puzzle.presentation == "chrono_trace" -> {
                            ChronoCoilPanel(
                                dials = currentDials(),
                                onChange = { id, value ->
                                    sliderValues[id] = value
                                    feedback = null
                                },
                                onLock = {
                                    if (isCurrentlyTuned()) completePuzzle(playCue = false) else {
                                        feedback = puzzle.failureHint
                                        playPuzzleCue(PuzzleCueKind.SUBMIT_ERROR)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                reducedMotion = reducedMotion,
                                focusedRow = focusedRow,
                                feedbackOverride = feedback,
                                onCue = ::playPuzzleCue
                            )
                        }
                        puzzle.presentation == "counter_tune" -> {
                            CounterTunePanel(
                                dials = currentDials(),
                                onChange = { id, value ->
                                    sliderValues[id] = value
                                    feedback = null
                                },
                                hintVisible = hintVisible,
                                onHintChange = { hintVisible = it },
                                onHandshake = {
                                    if (isCurrentlyTuned()) completePuzzle(playCue = false) else {
                                        feedback = puzzle.failureHint
                                        playPuzzleCue(PuzzleCueKind.SUBMIT_ERROR)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                feedback = feedback,
                                reducedMotion = reducedMotion,
                                stepIndexOverride = counterTuneStep,
                                onStepIndexChange = { counterTuneStep = it },
                                onCue = ::playPuzzleCue
                            )
                        }
                        else -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = puzzle.prompt,
                                    color = Color.White.copy(alpha = 0.80f),
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = controlsHint,
                        color = Color.White.copy(alpha = 0.52f),
                        fontSize = 11.sp,
                        modifier = Modifier.weight(1f)
                    )
                    if (usesEmbeddedSubmit) {
                        TextButton(onClick = onDismiss) {
                            Text("Cancel", color = Color.White.copy(alpha = 0.82f))
                        }
                    }
                }

                if (!usesEmbeddedSubmit) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onDismiss, enabled = !isSimulating) {
                            Text("Cancel", color = Color.White.copy(alpha = 0.82f))
                        }
                        Spacer(Modifier.width(8.dp))
                        if (choicePanel != null) {
                            Button(
                                enabled = !submitted && !isSimulating && sliderValues.values.all { it >= 0f },
                                onClick = { triggerChoiceSubmission() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ScopeCyan,
                                    contentColor = TerminalDark
                                )
                            ) {
                                Text(choicePanel.submitLabel, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(
                                enabled = isTuned && !submitted,
                                onClick = { completePuzzle() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ScopeGreen,
                                    contentColor = Color.Black
                                )
                            ) {
                                Text("ENGAGE HARMONIC OVERRIDE", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
