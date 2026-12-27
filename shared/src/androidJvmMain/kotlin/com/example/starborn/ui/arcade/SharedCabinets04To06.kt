package com.example.starborn.ui.arcade

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.feature.arcade.domain.ArcadeIds
import com.example.starborn.feature.arcade.domain.ArcadeRunSubmission
import com.example.starborn.feature.arcade.domain.ArcadeService
import com.example.starborn.feature.arcade.games.harmonicpulse.HarmonicPulseEngine
import com.example.starborn.feature.arcade.games.harmonicpulse.HarmonicPulseInput
import com.example.starborn.feature.arcade.games.harmonicpulse.HarmonicPulseSnapshot
import com.example.starborn.feature.arcade.games.harmonicpulse.HitRating
import com.example.starborn.feature.arcade.games.harmonicpulse.PulseAudioEvent
import com.example.starborn.feature.arcade.games.orbitaldefense.EnemyType
import com.example.starborn.feature.arcade.games.orbitaldefense.OrbitalAudioEvent
import com.example.starborn.feature.arcade.games.orbitaldefense.OrbitalDefenseEngine
import com.example.starborn.feature.arcade.games.orbitaldefense.OrbitalDefenseInput
import com.example.starborn.feature.arcade.games.orbitaldefense.OrbitalDefenseSnapshot
import com.example.starborn.feature.arcade.games.slagcatcher.SlagAudioEvent
import com.example.starborn.feature.arcade.games.slagcatcher.SlagCatcherEngine
import com.example.starborn.feature.arcade.games.slagcatcher.SlagCatcherInput
import com.example.starborn.feature.arcade.games.slagcatcher.SlagCatcherSnapshot
import com.example.starborn.feature.arcade.games.slagcatcher.SlagItemType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

// ================================================================================================
// CABINET 04: SLAG CATCHER
// ================================================================================================

@Composable
fun SharedSlagCatcherArcadeScreen(
    arcadeService: ArcadeService,
    backdrop: ImageBitmap?,
    onBack: () -> Unit,
    largeTouchTargets: Boolean,
    reducedFlashes: Boolean,
    onPlayCue: (String) -> Unit,
    hapticsDisabled: Boolean = false,
    onScreenAwakeChanged: (Boolean) -> Unit = {},
    keyEvents: Flow<ArcadeKeyEvent>? = null
) {
    val engine = remember { SlagCatcherEngine() }
    val haptic = LocalHapticFeedback.current
    var snapshot by remember { mutableStateOf(engine.snapshot()) }
    var input by remember { mutableStateOf(SlagCatcherInput()) }
    var paused by remember { mutableStateOf(false) }
    var submitted by remember { mutableStateOf<ArcadeRunSubmission?>(null) }
    var tutorial by remember { mutableStateOf(true) }

    val isRunningActive = !tutorial && !paused && !snapshot.gameOver
    LaunchedEffect(isRunningActive) { onScreenAwakeChanged(isRunningActive) }
    DisposableEffect(Unit) { onDispose { onScreenAwakeChanged(false) } }

    val highScore = maxOf(arcadeService.progress(ArcadeIds.SLAG_CATCHER).highScore, submitted?.highScore ?: 0)
    val accent = Color(0xFFFF7A3D)
    val ingotCyan = Color(0xFF7FE6FF)
    val hazardRed = Color(0xFFFF3D4D)

    val startNewRun: () -> Unit = {
        engine.reset(randomizeSeed = true)
        snapshot = engine.snapshot()
        submitted = null
        input = SlagCatcherInput()
        paused = false
        tutorial = false
        onPlayCue("sfx_arcade_coin_insert")
    }

    val handleBack: () -> Unit = {
        if (tutorial || paused || snapshot.gameOver) onBack() else paused = true
    }

    LaunchedEffect(engine, paused, tutorial) {
        var previous = 0L
        while (isActive) {
            withFrameNanos { now ->
                if (previous != 0L && !paused && !tutorial && !snapshot.gameOver) {
                    engine.advance((now - previous) / 1_000_000_000f, input)
                    val next = engine.snapshot()
                    snapshot = next
                    when (next.audioEvent) {
                        SlagAudioEvent.CATCH_DROPLET, SlagAudioEvent.VENT_STEAM -> {
                            onPlayCue("sfx_arcade_laser")
                            if (!hapticsDisabled) runCatching { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                        }
                        SlagAudioEvent.CATCH_INGOT, SlagAudioEvent.ROUND_CLEAR -> {
                            onPlayCue("confirm")
                            if (!hapticsDisabled) runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                        }
                        SlagAudioEvent.CATCH_CORE -> {
                            onPlayCue("sfx_arcade_jump")
                            if (!hapticsDisabled) runCatching { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                        }
                        SlagAudioEvent.HIT_BOMB, SlagAudioEvent.BUCKET_LOST -> {
                            onPlayCue("action_inspect")
                            if (!hapticsDisabled) runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                        }
                        SlagAudioEvent.GAME_OVER -> {
                            onPlayCue("sfx_arcade_game_over")
                            if (!hapticsDisabled) runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                        }
                        SlagAudioEvent.NONE -> Unit
                    }
                }
                previous = now
            }
        }
    }

    LaunchedEffect(snapshot.gameOver) {
        if (snapshot.gameOver && submitted == null) {
            submitted = arcadeService.submitSlagCatcherScore(snapshot.score)
            if (snapshot.audioEvent != SlagAudioEvent.GAME_OVER) {
                onPlayCue("sfx_arcade_game_over")
            }
        }
    }

    ArcadeCabinetScaffold(
        cabinetNumber = "04",
        title = "SLAG CATCHER",
        subtitle = "FOUNDRY CRUCIBLE OVERDRIVE",
        accent = accent,
        marqueeBg = Color(0xFF281006),
        cabinetBg = Color(0xFF180B06),
        roomBg = Color(0xFF0A0503),
        statusMessage = snapshot.message,
        isFailure = snapshot.gameOver,
        desktopHint = "A/D, ←/→, or Mouse Drag to steer  ·  Space Vent Steam  ·  Esc Pause/Exit",
        keyEvents = keyEvents,
        onKeyEvent = { ev ->
            when (ev.action) {
                // Explicitly clear paddleTargetX so mouse drag NEVER locks out keyboard steering!
                ArcadeKeyAction.LEFT -> input = input.copy(moveLeft = ev.pressed, paddleTargetX = null)
                ArcadeKeyAction.RIGHT -> input = input.copy(moveRight = ev.pressed, paddleTargetX = null)
                ArcadeKeyAction.PRIMARY, ArcadeKeyAction.SECONDARY -> {
                    if (ev.pressed && (tutorial || snapshot.gameOver)) startNewRun()
                    else if (ev.pressed && paused) paused = false
                    else input = input.copy(ventSteam = ev.pressed)
                }
                ArcadeKeyAction.CONFIRM -> if (ev.pressed) {
                    when {
                        tutorial || snapshot.gameOver -> startNewRun()
                        paused -> paused = false
                    }
                }
                ArcadeKeyAction.PAUSE -> if (ev.pressed && !tutorial && !snapshot.gameOver) paused = !paused
                ArcadeKeyAction.BACK -> if (ev.pressed) handleBack()
                else -> Unit
            }
        },
        onPauseClick = { if (!tutorial && !snapshot.gameOver) paused = !paused },
        onLeaveClick = onBack,
        telemetrySection = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ArcadeScoreBar(
                    accent = accent,
                    cells = listOf(
                        Triple("SCORE", snapshot.score.toString().padStart(6, '0'), accent),
                        Triple("HIGH SCORE", highScore.toString().padStart(6, '0'), Color(0xFFFFE7B0)),
                        Triple("CHAIN", "×${snapshot.multiplier}", ingotCyan),
                        Triple("SHIFT", "${snapshot.round}", Color(0xFFFFD54F))
                    ),
                    trailingContent = {
                        ArcadePipCell("BUCKETS", snapshot.buckets.coerceAtLeast(0), 3, ArcadePipKind.CRUCIBLE, accent)
                    }
                )
                val overheating = snapshot.heat >= 75f
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF140804), RoundedCornerShape(4.dp))
                        .border(1.dp, Color(0xFF3B180A), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (overheating) "BOIL WARNING" else "CRUCIBLE HEAT",
                        color = if (overheating) hazardRed else Color(0xFFB8927B),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Box(Modifier.weight(1f).height(6.dp).background(Color(0xFF090302), RoundedCornerShape(3.dp))) {
                        Box(
                            Modifier
                                .fillMaxHeight()
                                .fillMaxWidth((snapshot.heat / 100f).coerceIn(0f, 1f))
                                .background(
                                    if (overheating) Brush.horizontalGradient(listOf(accent, hazardRed))
                                    else Brush.horizontalGradient(listOf(Color(0xFFFFC857), accent)),
                                    RoundedCornerShape(3.dp)
                                )
                        )
                    }
                    Text(
                        text = "${snapshot.heat.toInt()}%",
                        color = if (overheating) hazardRed else Color(0xFFFFE7B0),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "LEFT: ${snapshot.itemsRemainingInShift}",
                        color = ingotCyan,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        viewportSection = {
            SlagViewportCanvas(
                snapshot = snapshot,
                backdrop = backdrop,
                reducedFlashes = reducedFlashes,
                onDirectTouch = { targetX -> input = input.copy(paddleTargetX = targetX) },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("slag_catcher_viewport")
            )
            when {
                tutorial -> ArcadeCabinetOverlayCard(
                    title = "HOW TO SMELT",
                    lines = listOf(
                        "Drag on the foundry floor or use ◀ / ▶ to slide the crucible.",
                        "Catch slag droplets, cyan ingots & cooling emerald cores.",
                        "Dodge spiked crimson bombs and VENT STEAM before 100% heat!"
                    ),
                    accent = accent,
                    primaryAction = "START SHIFT",
                    onPrimaryAction = startNewRun,
                    onSecondaryAction = onBack
                )
                paused -> ArcadeCabinetOverlayCard(
                    title = "SHIFT PAUSED",
                    lines = listOf("Crucible locked on maintenance rail."),
                    accent = accent,
                    primaryAction = "RESUME",
                    onPrimaryAction = { paused = false },
                    onSecondaryAction = onBack
                )
                snapshot.gameOver -> {
                    val tiers = submitted?.newlyClaimed.orEmpty().joinToString()
                    val tokens = submitted?.tokensEarned ?: 0
                    ArcadeCabinetOverlayCard(
                        title = snapshot.message,
                        lines = buildList {
                            add("FINAL SCORE: %,d".format(snapshot.score))
                            add("SHIFT REACHED: ROUND ${snapshot.round}")
                            if (tokens > 0) add("+$tokens ARCADE ${if (tokens == 1) "TOKEN" else "TOKENS"} EARNED")
                            if (tiers.isNotBlank()) add("REWARD UNLOCKED: $tiers")
                            else if (tokens == 0) add("Vent high furnace heat during safe gaps for bonus points.")
                        },
                        accent = accent,
                        primaryAction = "TRY AGAIN",
                        onPrimaryAction = startNewRun,
                        onSecondaryAction = onBack
                    )
                }
            }
        },
        controlsSection = {
            val steerH = if (largeTouchTargets) 54.dp else 48.dp
            val steerW = if (largeTouchTargets) 80.dp else 70.dp
            val ventSize = if (largeTouchTargets) 72.dp else 62.dp
            val canVent = snapshot.heat >= SlagCatcherEngine.MIN_VENT_HEAT
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF140804), RoundedCornerShape(10.dp))
                    .border(1.5.dp, Color(0xFF3A1A0C), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ArcadeHoldButton("◀", "LEFT", steerW, steerH, accent, Color(0xFF241008), input.moveLeft, testTag = "steer_◀") { held ->
                        input = input.copy(moveLeft = held, paddleTargetX = null)
                    }
                    ArcadeHoldButton("▶", "RIGHT", steerW, steerH, accent, Color(0xFF241008), input.moveRight, testTag = "steer_▶") { held ->
                        input = input.copy(moveRight = held, paddleTargetX = null)
                    }
                }

                ArcadeHoldButton(
                    glyph = "VENT",
                    subLabel = if (snapshot.heat >= 75f) "PURGE!" else "${snapshot.heat.toInt()}%",
                    width = ventSize + 10.dp,
                    height = ventSize,
                    accent = if (canVent) Color(0xFFD6F3FF) else Color(0xFF7A6254),
                    containerColor = if (canVent) Color(0xFF264458) else Color(0xFF1D120C),
                    pressed = input.ventSteam,
                    testTag = "arcade_slag_vent"
                ) { held ->
                    input = input.copy(ventSteam = held)
                }
            }
        }
    )
}

@Composable
private fun SlagViewportCanvas(
    snapshot: SlagCatcherSnapshot,
    backdrop: ImageBitmap?,
    reducedFlashes: Boolean,
    onDirectTouch: (Float) -> Unit,
    modifier: Modifier
) {
    val latestDirectTouch by rememberUpdatedState(onDirectTouch)
    val moltenOrange = Color(0xFFFF7A2E)
    val blastYellow = Color(0xFFFFE57F)
    val ingotCyan = Color(0xFF7FE6FF)
    val coreEmerald = Color(0xFF42F5A1)
    val hazardRed = Color(0xFFFF2A4B)

    Canvas(
        modifier
            .clipToBounds()
            .background(Color(0xFF0D0604))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (size.width > 0) {
                        latestDirectTouch((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    if (size.width > 0) {
                        latestDirectTouch((change.position.x / size.width.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val unit = min(w, h)

        backdrop?.let { bg ->
            drawImage(
                image = bg,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(bg.width, bg.height),
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(w.toInt(), h.toInt()),
                alpha = 0.72f,
                filterQuality = FilterQuality.Medium
            )
            drawRect(Color(0xFF0A0402).copy(alpha = 0.26f))
        }

        // Top Blast Furnace Chute Header
        val chuteH = 22.dp.toPx()
        drawRect(Color(0xFF261208), topLeft = Offset(0f, 0f), size = Size(w, chuteH))
        drawLine(Color(0xFF6B351B), Offset(0f, chuteH), Offset(w, chuteH), 2f)
        repeat(8) { i ->
            val sparkX = ((i * 47f + snapshot.elapsedSeconds * 30f) % 320f) / 320f * w
            drawCircle(moltenOrange.copy(alpha = 0.65f), radius = 2.2f, center = Offset(sparkX, chuteH * 0.5f))
        }

        // Falling Foundry Payloads & High-Visibility Spiked Hazards
        snapshot.fallingItems.forEach { item ->
            if (item.caught) return@forEach
            val ix = item.x * w
            val iy = item.y * h
            val ir = item.radius * unit

            when (item.type) {
                SlagItemType.SLAG_DROPLET -> {
                    // Teardrop molten slag globule with warm tail
                    val drop = Path().apply {
                        moveTo(ix, iy - ir * 1.65f)
                        quadraticTo(ix + ir * 1.15f, iy - ir * 0.1f, ix, iy + ir)
                        quadraticTo(ix - ir * 1.15f, iy - ir * 0.1f, ix, iy - ir * 1.65f)
                        close()
                    }
                    drawCircle(moltenOrange.copy(alpha = 0.36f), radius = ir * 1.55f, center = Offset(ix, iy))
                    drawPath(drop, moltenOrange)
                    drawCircle(blastYellow, radius = ir * 0.48f, center = Offset(ix, iy + ir * 0.1f))
                }

                SlagItemType.TITANIUM_INGOT -> {
                    // Beveled metallic trapezoidal foundry bar
                    val rw = ir * 2.3f
                    val rh = ir * 1.35f
                    val bar = Path().apply {
                        moveTo(ix - rw * 0.40f, iy - rh * 0.5f)
                        lineTo(ix + rw * 0.40f, iy - rh * 0.5f)
                        lineTo(ix + rw * 0.52f, iy + rh * 0.5f)
                        lineTo(ix - rw * 0.52f, iy + rh * 0.5f)
                        close()
                    }
                    drawPath(bar, Color(0xFF1F6582))
                    drawPath(bar, ingotCyan, style = Stroke(1.8f))
                    drawLine(Color.White.copy(alpha = 0.85f), Offset(ix - rw * 0.32f, iy - rh * 0.25f), Offset(ix + rw * 0.32f, iy - rh * 0.25f), 2f)
                }

                SlagItemType.PRISMATIC_CORE -> {
                    // Faceted cooling diamond crystal
                    val pulse = if (reducedFlashes) 1f else 0.92f + 0.16f * sin(snapshot.elapsedSeconds * 11f)
                    drawCircle(coreEmerald.copy(alpha = 0.32f), radius = ir * 1.9f * pulse, center = Offset(ix, iy))
                    val gem = Path().apply {
                        moveTo(ix, iy - ir * 1.35f)
                        lineTo(ix + ir * 1.15f, iy)
                        lineTo(ix, iy + ir * 1.35f)
                        lineTo(ix - ir * 1.15f, iy)
                        close()
                    }
                    drawPath(gem, coreEmerald)
                    drawPath(gem, Color.White, style = Stroke(1.4f))
                    drawCircle(Color.White, radius = ir * 0.35f, center = Offset(ix, iy))
                }

                SlagItemType.VOLATILE_BOMB -> {
                    // High-contrast spiked crimson hazard mine with pulsing danger halo & bright detonator X!
                    val pulse = if (reducedFlashes) 1f else 0.85f + 0.25f * abs(sin(snapshot.elapsedSeconds * 14f + item.id))
                    drawCircle(hazardRed.copy(alpha = 0.34f * pulse), radius = ir * 1.95f, center = Offset(ix, iy))
                    for (s in 0 until 8) {
                        val a = (s / 8f) * 2f * PI.toFloat() + snapshot.elapsedSeconds * 2.2f
                        drawLine(
                            color = Color(0xFFFF8A80),
                            start = Offset(ix + cos(a) * ir * 0.7f, iy + sin(a) * ir * 0.7f),
                            end = Offset(ix + cos(a) * ir * 1.55f, iy + sin(a) * ir * 1.55f),
                            strokeWidth = 2.0f,
                            cap = StrokeCap.Round
                        )
                    }
                    drawCircle(Color(0xFF420912), radius = ir * 1.05f, center = Offset(ix, iy))
                    drawCircle(hazardRed, radius = ir * 1.05f, center = Offset(ix, iy), style = Stroke(2.2f))
                    val cross = ir * 0.48f
                    drawLine(Color(0xFFFFF176), Offset(ix - cross, iy - cross), Offset(ix + cross, iy + cross), 2.0f, StrokeCap.Round)
                    drawLine(Color(0xFFFFF176), Offset(ix + cross, iy - cross), Offset(ix - cross, iy + cross), 2.0f, StrokeCap.Round)
                }
            }
        }

        // Crucibles, Steam Plumes & Catch Sparks
        drawSlagCrucibles(snapshot, reducedFlashes)

        // Foundry Waste Drain Lip
        drawLine(Color(0xFF4A2010), Offset(0f, 0.96f * h), Offset(w, 0.96f * h), 3f)

        drawArcadeCrtOverlay(reducedFlashes)
    }
}

// ================================================================================================
// CABINET 05: ORBITAL DEFENSE 2000
// ================================================================================================

@Composable
fun SharedOrbitalDefenseArcadeScreen(
    arcadeService: ArcadeService,
    backdrop: ImageBitmap?,
    onBack: () -> Unit,
    largeTouchTargets: Boolean,
    reducedFlashes: Boolean,
    onPlayCue: (String) -> Unit,
    hapticsDisabled: Boolean = false,
    onScreenAwakeChanged: (Boolean) -> Unit = {},
    keyEvents: Flow<ArcadeKeyEvent>? = null
) {
    val engine = remember { OrbitalDefenseEngine() }
    val haptic = LocalHapticFeedback.current
    var snapshot by remember { mutableStateOf(engine.snapshot()) }
    var input by remember { mutableStateOf(OrbitalDefenseInput()) }
    var paused by remember { mutableStateOf(false) }
    var submitted by remember { mutableStateOf<ArcadeRunSubmission?>(null) }
    var tutorial by remember { mutableStateOf(true) }

    val isRunningActive = !tutorial && !paused && !snapshot.gameOver
    LaunchedEffect(isRunningActive) { onScreenAwakeChanged(isRunningActive) }
    DisposableEffect(Unit) { onDispose { onScreenAwakeChanged(false) } }

    val highScore = maxOf(arcadeService.progress(ArcadeIds.ORBITAL_DEFENSE).highScore, submitted?.highScore ?: 0)
    val accent = Color(0xFF5CEBFF)
    val mysteryGold = Color(0xFFFFD54F)

    val startNewRun: () -> Unit = {
        engine.reset(randomizeSeed = true)
        snapshot = engine.snapshot()
        submitted = null
        input = OrbitalDefenseInput()
        paused = false
        tutorial = false
        onPlayCue("sfx_arcade_coin_insert")
    }

    val handleBack: () -> Unit = {
        if (tutorial || paused || snapshot.gameOver) onBack() else paused = true
    }

    LaunchedEffect(engine, paused, tutorial) {
        var previous = 0L
        while (isActive) {
            withFrameNanos { now ->
                if (previous != 0L && !paused && !tutorial && !snapshot.gameOver) {
                    engine.advance((now - previous) / 1_000_000_000f, input)
                    val next = engine.snapshot()
                    snapshot = next
                    when (next.audioEvent) {
                        OrbitalAudioEvent.PLAYER_FIRE -> onPlayCue("sfx_arcade_laser")
                        OrbitalAudioEvent.ENEMY_EXPLODE -> {
                            onPlayCue("sfx_arcade_ship_burst")
                            if (!hapticsDisabled) runCatching { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                        }
                        OrbitalAudioEvent.MYSTERY_SPAWN, OrbitalAudioEvent.ROUND_CLEAR -> {
                            onPlayCue("confirm")
                            if (!hapticsDisabled) runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                        }
                        OrbitalAudioEvent.EMP_BLAST -> {
                            onPlayCue("sfx_arcade_jump")
                            if (!hapticsDisabled) runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                        }
                        OrbitalAudioEvent.PLAYER_HIT -> {
                            onPlayCue("action_inspect")
                            if (!hapticsDisabled) runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                        }
                        OrbitalAudioEvent.GAME_OVER -> {
                            onPlayCue("sfx_arcade_game_over")
                            if (!hapticsDisabled) runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                        }
                        OrbitalAudioEvent.NONE -> Unit
                    }
                }
                previous = now
            }
        }
    }

    LaunchedEffect(snapshot.gameOver) {
        if (snapshot.gameOver && submitted == null) {
            submitted = arcadeService.submitOrbitalDefenseScore(snapshot.score)
            if (snapshot.audioEvent != OrbitalAudioEvent.GAME_OVER) {
                onPlayCue("sfx_arcade_game_over")
            }
        }
    }

    ArcadeCabinetScaffold(
        cabinetNumber = "05",
        title = "ORBITAL DEFENSE 2000",
        subtitle = "ZENITH RING PERIMETER",
        accent = accent,
        marqueeBg = Color(0xFF0A192B),
        cabinetBg = Color(0xFF060E1A),
        roomBg = Color(0xFF02060C),
        statusMessage = snapshot.message,
        isFailure = snapshot.gameOver,
        desktopHint = "A/D, ←/→, or Mouse Drag  ·  Space Fire  ·  E/Shift EMP Nova  ·  Esc Pause/Exit",
        keyEvents = keyEvents,
        onKeyEvent = { ev ->
            when (ev.action) {
                // Explicitly clear shipTargetX so mouse drag NEVER locks out keyboard strafing!
                ArcadeKeyAction.LEFT -> input = input.copy(moveLeft = ev.pressed, shipTargetX = null)
                ArcadeKeyAction.RIGHT -> input = input.copy(moveRight = ev.pressed, shipTargetX = null)
                ArcadeKeyAction.PRIMARY -> {
                    if (ev.pressed && (tutorial || snapshot.gameOver)) startNewRun()
                    else if (ev.pressed && paused) paused = false
                    else input = input.copy(fire = ev.pressed)
                }
                ArcadeKeyAction.SECONDARY -> input = input.copy(triggerEmp = ev.pressed)
                ArcadeKeyAction.CONFIRM -> if (ev.pressed) {
                    when {
                        tutorial || snapshot.gameOver -> startNewRun()
                        paused -> paused = false
                    }
                }
                ArcadeKeyAction.PAUSE -> if (ev.pressed && !tutorial && !snapshot.gameOver) paused = !paused
                ArcadeKeyAction.BACK -> if (ev.pressed) handleBack()
                else -> Unit
            }
        },
        onPauseClick = { if (!tutorial && !snapshot.gameOver) paused = !paused },
        onLeaveClick = onBack,
        telemetrySection = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ArcadeScoreBar(
                    accent = accent,
                    cells = listOf(
                        Triple("SCORE", snapshot.score.toString().padStart(6, '0'), accent),
                        Triple("HIGH SCORE", highScore.toString().padStart(6, '0'), Color(0xFFFFE7B0)),
                        Triple("CHAIN", "×${snapshot.multiplier}", Color(0xFF7CF7D4)),
                        Triple("SECTOR", "${snapshot.round}", mysteryGold)
                    ),
                    trailingContent = {
                        ArcadePipCell("SHIELDS", snapshot.lives.coerceAtLeast(0), 3, ArcadePipKind.SHIELD, accent)
                        ArcadePipCell("EMP", snapshot.empBombs.coerceAtLeast(0), 2, ArcadePipKind.BOLT, mysteryGold)
                    }
                )
                if (snapshot.empActiveSeconds > 0f) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF071526), RoundedCornerShape(4.dp))
                            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("EMP NOVA JAMMING", color = accent, fontFamily = FontFamily.Monospace, fontSize = 7.5.sp, fontWeight = FontWeight.Bold)
                        Box(Modifier.weight(1f).height(5.dp).background(Color(0xFF040A12), RoundedCornerShape(3.dp))) {
                            Box(
                                Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth((snapshot.empActiveSeconds / 3.0f).coerceIn(0f, 1f))
                                    .background(accent, RoundedCornerShape(3.dp))
                            )
                        }
                        Text("%.1fS".format(snapshot.empActiveSeconds), color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        viewportSection = {
            OrbitalViewportCanvas(
                snapshot = snapshot,
                backdrop = backdrop,
                reducedFlashes = reducedFlashes,
                onDirectTouch = { targetX -> input = input.copy(shipTargetX = targetX) },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("orbital_defense_viewport")
            )
            when {
                tutorial -> ArcadeCabinetOverlayCard(
                    title = "ORBITAL DEFENSE BRIEF",
                    lines = listOf(
                        "Drag on the starfield or use ◀ / ▶ to strafe; hold FIRE to shoot.",
                        "Snipe diving raiders and gold Mystery Motherships for chain bonuses.",
                        "Trigger EMP to clear enemy plasma volleys during Dreadnought sieges."
                    ),
                    accent = accent,
                    primaryAction = "ENGAGE ENEMY FLEET",
                    onPrimaryAction = startNewRun,
                    onSecondaryAction = onBack
                )
                paused -> ArcadeCabinetOverlayCard(
                    title = "PATROL PAUSED",
                    lines = listOf("Starfighter holding Zenith orbital perimeter."),
                    accent = accent,
                    primaryAction = "RESUME",
                    onPrimaryAction = { paused = false },
                    onSecondaryAction = onBack
                )
                snapshot.gameOver -> {
                    val tiers = submitted?.newlyClaimed.orEmpty().joinToString()
                    val tokens = submitted?.tokensEarned ?: 0
                    ArcadeCabinetOverlayCard(
                        title = snapshot.message,
                        lines = buildList {
                            add("FINAL SCORE: %,d".format(snapshot.score))
                            add("SECTOR DEFENDED: WAVE ${snapshot.round}")
                            if (tokens > 0) add("+$tokens ARCADE ${if (tokens == 1) "TOKEN" else "TOKENS"} EARNED")
                            if (tiers.isNotBlank()) add("REWARD UNLOCKED: $tiers")
                            else if (tokens == 0) add("Save EMP Nova charges for Sector 3 Dreadnought tri-cannon salvos.")
                        },
                        accent = accent,
                        primaryAction = "TRY AGAIN",
                        onPrimaryAction = startNewRun,
                        onSecondaryAction = onBack
                    )
                }
            }
        },
        controlsSection = {
            val steerSize = if (largeTouchTargets) 54.dp else 48.dp
            val actionSize = if (largeTouchTargets) 70.dp else 60.dp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF081322), RoundedCornerShape(10.dp))
                    .border(1.5.dp, Color(0xFF1A3554), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ArcadeHoldButton("◀", null, steerSize + 8.dp, steerSize, accent, Color(0xFF0E2238), input.moveLeft, testTag = "steer_◀") { held ->
                        input = input.copy(moveLeft = held, shipTargetX = null)
                    }
                    ArcadeHoldButton("▶", null, steerSize + 8.dp, steerSize, accent, Color(0xFF0E2238), input.moveRight, testTag = "steer_▶") { held ->
                        input = input.copy(moveRight = held, shipTargetX = null)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ArcadeHoldButton(
                        glyph = "EMP",
                        subLabel = "×${snapshot.empBombs}",
                        width = actionSize,
                        height = actionSize,
                        accent = if (snapshot.empBombs > 0) mysteryGold else Color(0xFF5A738C),
                        containerColor = if (snapshot.empBombs > 0) Color(0xFF163858) else Color(0xFF0B1724),
                        pressed = input.triggerEmp,
                        testTag = "arcade_orbital_emp"
                    ) { held ->
                        input = input.copy(triggerEmp = held)
                    }
                    ArcadeHoldButton(
                        glyph = "FIRE",
                        subLabel = "AUTO",
                        width = actionSize + 8.dp,
                        height = actionSize,
                        accent = accent,
                        containerColor = Color(0xFF0B4D7A),
                        pressed = input.fire,
                        testTag = "arcade_orbital_fire"
                    ) { held ->
                        input = input.copy(fire = held)
                    }
                }
            }
        }
    )
}

@Composable
private fun OrbitalViewportCanvas(
    snapshot: OrbitalDefenseSnapshot,
    backdrop: ImageBitmap?,
    reducedFlashes: Boolean,
    onDirectTouch: (Float) -> Unit,
    modifier: Modifier
) {
    val latestDirectTouch by rememberUpdatedState(onDirectTouch)
    val electricCyan = Color(0xFF5CEBFF)
    val cobaltBlue = Color(0xFF2B95FF)
    val mysteryGold = Color(0xFFFFD54F)
    val hazardOrange = Color(0xFFFF6D3F)

    Canvas(
        modifier
            .clipToBounds()
            .background(Color(0xFF02050B))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (size.width > 0) {
                        latestDirectTouch((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    if (size.width > 0) {
                        latestDirectTouch((change.position.x / size.width.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val unit = min(w, h)

        backdrop?.let { bg ->
            drawImage(
                image = bg,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(bg.width, bg.height),
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(w.toInt(), h.toInt()),
                alpha = 0.78f,
                filterQuality = FilterQuality.Medium
            )
            drawRect(Color(0xFF020409).copy(alpha = 0.18f))
        }

        // Parallax Starfield
        repeat(26) { i ->
            val starY = ((i * 31f + snapshot.elapsedSeconds * (15f + (i % 3) * 15f)) % 360f) / 360f * h
            val starX = ((i * 47f) % 320f) / 320f * w
            val alpha = 0.28f + (i % 4) * 0.18f
            drawCircle(Color.White.copy(alpha = alpha), radius = 1.2f, center = Offset(starX, starY))
        }

        // EMP Shockwave Ring & Field Tint
        if (snapshot.empActiveSeconds > 0f) {
            val empFrac = (snapshot.empActiveSeconds / 3.0f).coerceIn(0f, 1f)
            if (!reducedFlashes) {
                drawRect(electricCyan.copy(alpha = empFrac * 0.16f), size = Size(w, h))
            }
            val waveR = (1f - empFrac) * maxOf(w, h) * 0.85f
            drawCircle(
                color = electricCyan.copy(alpha = empFrac * 0.65f),
                radius = waveR,
                center = Offset(snapshot.playerX * w, OrbitalDefenseEngine.PLAYER_Y * h),
                style = Stroke(2.5f)
            )
        }

        // Projectiles
        snapshot.projectiles.forEach { p ->
            val px = p.x * w
            val py = p.y * h
            if (p.isPlayer) {
                drawLine(cobaltBlue, Offset(px, py - 2f), Offset(px, py + 11.dp.toPx()), 3.2f, StrokeCap.Round)
                drawLine(Color.White, Offset(px, py), Offset(px, py + 7.dp.toPx()), 1.4f, StrokeCap.Round)
            } else {
                drawCircle(hazardOrange.copy(alpha = 0.45f), radius = 5.5.dp.toPx(), center = Offset(px, py))
                drawCircle(hazardOrange, radius = 3.2.dp.toPx(), center = Offset(px, py))
                drawCircle(Color.White, radius = 1.5.dp.toPx(), center = Offset(px, py))
            }
        }

        // Enemies with hit-flash highlights & distinct silhouettes
        val er = unit * 0.034f
        snapshot.enemies.forEach { e ->
            val ex = e.x * w
            val ey = e.y * h
            val flashing = !reducedFlashes && e.hitFlashSeconds > 0f

            when (e.type) {
                EnemyType.DREADNOUGHT -> {
                    val halfWidth = w * 0.115f
                    val hull = Path().apply {
                        moveTo(ex - halfWidth, ey - er * 0.6f)
                        lineTo(ex - halfWidth * 0.45f, ey - er * 1.15f)
                        lineTo(ex + halfWidth * 0.45f, ey - er * 1.15f)
                        lineTo(ex + halfWidth, ey - er * 0.6f)
                        lineTo(ex + halfWidth * 0.72f, ey + er * 0.85f)
                        lineTo(ex - halfWidth * 0.72f, ey + er * 0.85f)
                        close()
                    }
                    drawPath(hull, if (flashing) Color.White else Color(0xFF5A247A))
                    drawPath(hull, mysteryGold, style = Stroke(2.2f))
                    for (offset in OrbitalDefenseEngine.DREADNOUGHT_CANNON_OFFSETS) {
                        val cannon = Offset(ex + w * offset, ey + er * 0.45f)
                        drawCircle(hazardOrange, radius = 3.5.dp.toPx(), center = cannon)
                        if (snapshot.dreadnoughtCharging) {
                            drawCircle(mysteryGold, radius = 7.5.dp.toPx(), center = cannon, style = Stroke(2.dp.toPx()))
                        }
                    }
                    val maxBossHp = maxOf(EnemyType.DREADNOUGHT.maxHp, e.hp)
                    val barY = ey - er * 1.65f
                    drawLine(Color(0xFF2B1C38), Offset(ex - halfWidth, barY), Offset(ex + halfWidth, barY), 4.5.dp.toPx(), StrokeCap.Round)
                    drawLine(
                        mysteryGold,
                        Offset(ex - halfWidth, barY),
                        Offset(ex - halfWidth + halfWidth * 2f * (e.hp.toFloat() / maxBossHp), barY),
                        3.5.dp.toPx(),
                        StrokeCap.Round
                    )
                }

                EnemyType.FLAGSHIP -> {
                    val shipPath = Path().apply {
                        moveTo(ex, ey + er * 1.05f)
                        lineTo(ex - er * 1.25f, ey - er * 0.55f)
                        lineTo(ex - er * 0.35f, ey - er * 0.95f)
                        lineTo(ex + er * 0.35f, ey - er * 0.95f)
                        lineTo(ex + er * 1.25f, ey - er * 0.55f)
                        close()
                    }
                    drawPath(shipPath, if (flashing) Color.White else Color(0xFF7209B7))
                    drawPath(shipPath, mysteryGold, style = Stroke(1.6f))
                    drawCircle(mysteryGold, radius = er * 0.28f, center = Offset(ex, ey - er * 0.2f))
                }

                EnemyType.CRUISER -> {
                    val shipPath = Path().apply {
                        moveTo(ex, ey + er * 0.92f)
                        lineTo(ex - er * 1.08f, ey - er * 0.55f)
                        lineTo(ex, ey - er * 0.22f)
                        lineTo(ex + er * 1.08f, ey - er * 0.55f)
                        close()
                    }
                    drawPath(shipPath, if (flashing) Color.White else Color(0xFF154E8A))
                    drawPath(shipPath, electricCyan, style = Stroke(1.5f))
                }

                EnemyType.SWARM -> {
                    // Swept twin-wing crimson raider drone (replaces flat circle)
                    val drone = Path().apply {
                        moveTo(ex, ey + er * 0.85f)
                        lineTo(ex - er * 0.95f, ey - er * 0.35f)
                        lineTo(ex - er * 0.45f, ey - er * 0.75f)
                        lineTo(ex, ey - er * 0.25f)
                        lineTo(ex + er * 0.45f, ey - er * 0.75f)
                        lineTo(ex + er * 0.95f, ey - er * 0.35f)
                        close()
                    }
                    drawPath(drone, if (flashing) Color.White else Color(0xFFD92B4B))
                    drawPath(drone, hazardOrange, style = Stroke(1.3f))
                }

                EnemyType.MYSTERY -> {
                    // Classic golden saucer mothership with glass dome & running lights
                    drawOval(
                        color = if (flashing) Color.White else mysteryGold,
                        topLeft = Offset(ex - er * 1.85f, ey - er * 0.45f),
                        size = Size(er * 3.7f, er * 0.95f)
                    )
                    drawArc(
                        color = electricCyan,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(ex - er * 0.95f, ey - er * 1.05f),
                        size = Size(er * 1.9f, er * 1.15f)
                    )
                    for (light in -1..1) {
                        drawCircle(Color.White, radius = er * 0.16f, center = Offset(ex + light * er * 0.95f, ey))
                    }
                }
            }
        }

        // Expanding Multi-Spark Plasma Explosions!
        snapshot.explosions.forEach { exp ->
            val age = ((snapshot.elapsedSeconds - exp.time) / OrbitalDefenseEngine.EXPLOSION_SECONDS).coerceIn(0f, 1f)
            val cx = exp.x * w
            val cy = exp.y * h
            val baseColor = when (exp.enemyType) {
                EnemyType.DREADNOUGHT, EnemyType.MYSTERY, EnemyType.FLAGSHIP -> mysteryGold
                EnemyType.CRUISER -> electricCyan
                null -> Color(0xFFFF5252)
                else -> hazardOrange
            }
            val maxR = unit * (if (exp.isBig) 0.11f else 0.065f)
            val ringR = maxR * (0.25f + age * 0.85f)
            val alpha = (1f - age) * (if (reducedFlashes) 0.6f else 0.95f)
            drawCircle(baseColor.copy(alpha = alpha), radius = ringR, center = Offset(cx, cy), style = Stroke(2.2f))
            val rays = if (exp.isBig) 10 else 6
            for (r in 0 until rays) {
                val a = (r.toFloat() / rays) * 2f * PI.toFloat() + exp.time
                val inner = ringR * 0.45f
                val outer = ringR * 1.25f
                drawLine(
                    color = Color.White.copy(alpha = alpha),
                    start = Offset(cx + cos(a) * inner, cy + sin(a) * inner),
                    end = Offset(cx + cos(a) * outer, cy + sin(a) * outer),
                    strokeWidth = 1.6f,
                    cap = StrokeCap.Round
                )
            }
        }

        // Player Starfighter (with invulnerability shield blink after taking a hit)
        val playerVisible = snapshot.playerInvulnSeconds <= 0f || reducedFlashes || ((snapshot.elapsedSeconds * 16f).toInt() % 2 == 0)
        val sx = snapshot.playerX * w
        val sy = OrbitalDefenseEngine.PLAYER_Y * h
        val sr = unit * 0.042f

        if (snapshot.playerInvulnSeconds > 0f) {
            drawCircle(
                color = electricCyan.copy(alpha = 0.35f),
                radius = sr * 1.55f,
                center = Offset(sx, sy),
                style = Stroke(1.6f)
            )
        }

        if (playerVisible && !snapshot.gameOver) {
            val fighterPath = Path().apply {
                moveTo(sx, sy - sr * 1.25f)
                lineTo(sx - sr * 1.05f, sy + sr * 0.85f)
                lineTo(sx - sr * 0.38f, sy + sr * 0.42f)
                lineTo(sx, sy + sr * 0.65f)
                lineTo(sx + sr * 0.38f, sy + sr * 0.42f)
                lineTo(sx + sr * 1.05f, sy + sr * 0.85f)
                close()
            }
            drawPath(fighterPath, Color(0xFFF0F8FF))
            drawPath(fighterPath, cobaltBlue, style = Stroke(1.6f))
            drawCircle(electricCyan, radius = sr * 0.28f, center = Offset(sx, sy - sr * 0.08f))

            val engineGlow = if (reducedFlashes) 2f else (sin(snapshot.elapsedSeconds * 22f) * 2.5f).coerceAtLeast(0f)
            drawLine(electricCyan, Offset(sx - sr * 0.48f, sy + sr * 0.62f), Offset(sx - sr * 0.48f, sy + sr * 1.05f + engineGlow), 2.4f, StrokeCap.Round)
            drawLine(electricCyan, Offset(sx + sr * 0.48f, sy + sr * 0.62f), Offset(sx + sr * 0.48f, sy + sr * 1.05f + engineGlow), 2.4f, StrokeCap.Round)
        }

        drawArcadeCrtOverlay(reducedFlashes)
    }
}

// ================================================================================================
// CABINET 06: HARMONIC PULSE
// ================================================================================================

@Composable
fun SharedHarmonicPulseArcadeScreen(
    arcadeService: ArcadeService,
    backdrop: ImageBitmap?,
    onBack: () -> Unit,
    largeTouchTargets: Boolean,
    reducedFlashes: Boolean,
    onPlayCue: (String) -> Unit,
    hapticsDisabled: Boolean = false,
    musicPositionSecondsProvider: (() -> Float?)? = null,
    onRestartMusic: (() -> Unit)? = null,
    onMusicPausedChanged: ((Boolean) -> Unit)? = null,
    onScreenAwakeChanged: (Boolean) -> Unit = {},
    keyEvents: Flow<ArcadeKeyEvent>? = null
) {
    val engine = remember { HarmonicPulseEngine() }
    val haptic = LocalHapticFeedback.current
    var snapshot by remember { mutableStateOf(engine.snapshot()) }
    var input by remember { mutableStateOf(HarmonicPulseInput()) }
    var paused by remember { mutableStateOf(false) }
    var submitted by remember { mutableStateOf<ArcadeRunSubmission?>(null) }
    var tutorial by remember { mutableStateOf(true) }

    val isRunningActive = !tutorial && !paused && !snapshot.gameOver
    LaunchedEffect(isRunningActive) { onScreenAwakeChanged(isRunningActive) }

    val latestMusicPositionProvider by rememberUpdatedState(musicPositionSecondsProvider)
    val latestOnRestartMusic by rememberUpdatedState(onRestartMusic)
    val latestOnMusicPausedChanged by rememberUpdatedState(onMusicPausedChanged)

    DisposableEffect(Unit) {
        onDispose {
            onScreenAwakeChanged(false)
            latestOnMusicPausedChanged?.invoke(false)
        }
    }

    val highScore = maxOf(arcadeService.progress(ArcadeIds.HARMONIC_PULSE).highScore, submitted?.highScore ?: 0)
    val accent = Color(0xFFD694FF)
    val laneCyan = Color(0xFF5CEBFF)
    val laneGold = Color(0xFFFFD54F)
    val laneMagenta = Color(0xFFFF5CA8)
    val laneEmerald = Color(0xFF42F5A1)

    val queueTap: (Int) -> Unit = { lane ->
        if (!paused && !tutorial && !snapshot.gameOver) engine.queueTap(lane)
    }

    val startNewRun: () -> Unit = {
        engine.reset(randomizeSeed = true)
        snapshot = engine.snapshot()
        submitted = null
        input = HarmonicPulseInput()
        paused = false
        tutorial = false
        latestOnMusicPausedChanged?.invoke(false)
        latestOnRestartMusic?.invoke()
        onPlayCue("sfx_arcade_coin_insert")
    }

    val handleBack: () -> Unit = {
        if (tutorial || paused || snapshot.gameOver) onBack() else paused = true
    }

    LaunchedEffect(paused, tutorial, snapshot.gameOver) {
        if (paused) engine.clearPendingTaps()
        if (!tutorial && !snapshot.gameOver) {
            latestOnMusicPausedChanged?.invoke(paused)
        }
    }

    LaunchedEffect(engine, paused, tutorial) {
        var previous = 0L
        var lastRawMusicSec = -1f
        var lastRawMusicNano = 0L
        while (isActive) {
            withFrameNanos { now ->
                if (previous != 0L && !paused && !tutorial && !snapshot.gameOver) {
                    val frameDeltaSec = (now - previous) / 1_000_000_000f
                    val rawMusicSec = latestMusicPositionProvider?.invoke()
                    val interpolatedMusicSec = if (rawMusicSec != null && rawMusicSec >= 0f) {
                        if (rawMusicSec != lastRawMusicSec) {
                            lastRawMusicSec = rawMusicSec
                            lastRawMusicNano = now
                        }
                        val subTick = ((now - lastRawMusicNano) / 1_000_000_000f).coerceIn(0f, 0.05f)
                        rawMusicSec + subTick
                    } else {
                        lastRawMusicSec = -1f
                        null
                    }
                    engine.advance(frameDeltaSec, HarmonicPulseInput(), interpolatedMusicSec)
                    val next = engine.snapshot()
                    snapshot = next
                    when (next.audioEvent) {
                        PulseAudioEvent.HIT_NOTE -> {
                            onPlayCue("ui_click")
                            if (!hapticsDisabled) runCatching { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                        }
                        PulseAudioEvent.HIT_PERFECT -> {
                            onPlayCue("sfx_chime_splice")
                            if (!hapticsDisabled) runCatching { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                        }
                        PulseAudioEvent.OVERDRIVE_TRIGGER -> {
                            onPlayCue("sfx_skill_source_harmonic")
                            if (!hapticsDisabled) runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                        }
                        PulseAudioEvent.MISS_NOTE -> {
                            onPlayCue("ui_error")
                            if (!hapticsDisabled) runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                        }
                        PulseAudioEvent.TRACK_CLEAR -> {
                            lastRawMusicSec = -1f
                            latestOnRestartMusic?.invoke()
                            onPlayCue("harmonic_track_clear")
                            if (!hapticsDisabled) runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                        }
                        PulseAudioEvent.GAME_OVER -> {
                            onPlayCue("sfx_arcade_game_over")
                            if (!hapticsDisabled) runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                        }
                        PulseAudioEvent.NONE -> Unit
                    }
                }
                previous = now
            }
        }
    }

    LaunchedEffect(snapshot.gameOver) {
        if (snapshot.gameOver && submitted == null) {
            submitted = arcadeService.submitHarmonicPulseScore(snapshot.score)
            if (snapshot.audioEvent != PulseAudioEvent.GAME_OVER) {
                onPlayCue("sfx_arcade_game_over")
            }
        }
    }

    ArcadeCabinetScaffold(
        cabinetNumber = "06",
        title = "HARMONIC PULSE",
        subtitle = "THE SOURCE PRIMORDIAL CORE",
        accent = accent,
        marqueeBg = Color(0xFF1E0836),
        cabinetBg = Color(0xFF0E051C),
        roomBg = Color(0xFF040208),
        statusMessage = snapshot.message,
        isFailure = snapshot.gameOver,
        desktopHint = "1–4, D/F/J/K, or ←/↓/↑/→ to strike channels 1–4  ·  Esc Pause/Exit",
        keyEvents = keyEvents,
        onKeyEvent = { ev ->
            when (ev.action) {
                ArcadeKeyAction.LANE_1, ArcadeKeyAction.LEFT -> {
                    if (ev.pressed && !input.tapLane0) queueTap(0)
                    input = input.copy(tapLane0 = ev.pressed)
                }
                ArcadeKeyAction.LANE_2, ArcadeKeyAction.DOWN -> {
                    if (ev.pressed && !input.tapLane1) queueTap(1)
                    input = input.copy(tapLane1 = ev.pressed)
                }
                ArcadeKeyAction.LANE_3, ArcadeKeyAction.UP -> {
                    if (ev.pressed && !input.tapLane2) queueTap(2)
                    input = input.copy(tapLane2 = ev.pressed)
                }
                ArcadeKeyAction.LANE_4, ArcadeKeyAction.RIGHT -> {
                    if (ev.pressed && !input.tapLane3) queueTap(3)
                    input = input.copy(tapLane3 = ev.pressed)
                }
                ArcadeKeyAction.PRIMARY, ArcadeKeyAction.CONFIRM -> if (ev.pressed) {
                    when {
                        tutorial || snapshot.gameOver -> startNewRun()
                        paused -> paused = false
                    }
                }
                ArcadeKeyAction.PAUSE -> if (ev.pressed && !tutorial && !snapshot.gameOver) paused = !paused
                ArcadeKeyAction.BACK -> if (ev.pressed) handleBack()
                else -> Unit
            }
        },
        onPauseClick = { if (!tutorial && !snapshot.gameOver) paused = !paused },
        onLeaveClick = onBack,
        telemetrySection = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ArcadeScoreBar(
                    accent = accent,
                    cells = listOf(
                        Triple("SCORE", snapshot.score.toString().padStart(6, '0'), accent),
                        Triple("HIGH SCORE", highScore.toString().padStart(6, '0'), Color(0xFFFFE7B0)),
                        Triple("COMBO", "${snapshot.combo}", laneMagenta),
                        Triple("MULT", "×${snapshot.multiplier}", laneGold),
                        Triple("LAYER", "${snapshot.round}", laneEmerald)
                    )
                )
                val inOverdrive = snapshot.overdriveSeconds > 0f
                val danger = snapshot.harmony < 25f
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF110420), RoundedCornerShape(4.dp))
                        .border(1.dp, Color(0xFF3C096C), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (inOverdrive) "OVERDRIVE 2×" else "HARMONY",
                        color = if (inOverdrive) laneGold else if (danger) Color(0xFFFF3366) else laneCyan,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Box(Modifier.weight(1f).height(6.dp).background(Color(0xFF070110), RoundedCornerShape(3.dp))) {
                        Box(
                            Modifier
                                .fillMaxHeight()
                                .fillMaxWidth((snapshot.harmony / 100f).coerceIn(0f, 1f))
                                .background(
                                    if (inOverdrive) Brush.horizontalGradient(listOf(laneCyan, laneMagenta, laneGold, laneEmerald))
                                    else if (danger) Brush.horizontalGradient(listOf(Color(0xFFFF3366), Color(0xFFFF007F)))
                                    else Brush.horizontalGradient(listOf(laneCyan, accent)),
                                    RoundedCornerShape(3.dp)
                                )
                        )
                    }
                    Text(
                        text = if (inOverdrive) "%.1fS".format(snapshot.overdriveSeconds) else "${snapshot.harmony.toInt()}%",
                        color = if (inOverdrive) laneGold else Color(0xFFFFE7B0),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        viewportSection = {
            HarmonicViewportCanvas(
                snapshot = snapshot,
                backdrop = backdrop,
                laneColors = listOf(laneCyan, laneGold, laneMagenta, laneEmerald),
                reducedFlashes = reducedFlashes,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("harmonic_pulse_viewport")
            )

            // Crisp On-Highway Hit Judgment Callout (PERFECT / GREAT / OK / MISS + Combo) right above the strike zone!
            val rating = snapshot.lastRating
            if (!tutorial && !paused && !snapshot.gameOver && rating != null && snapshot.ratingTimer > 0f) {
                val fade = (snapshot.ratingTimer / 0.55f).coerceIn(0f, 1f)
                val ratingColor = when (rating) {
                    HitRating.PERFECT -> laneGold
                    HitRating.GREAT -> laneCyan
                    HitRating.OK -> laneEmerald
                    HitRating.MISS -> Color(0xFFFF4D6D)
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 66.dp)
                        .alpha(fade),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = rating.label,
                        color = ratingColor,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp,
                        letterSpacing = 2.sp
                    )
                    if (snapshot.combo >= 3) {
                        Text(
                            text = "${snapshot.combo} CHAIN",
                            color = Color.White.copy(alpha = 0.90f),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 1.2.sp
                        )
                    }
                }
            }

            when {
                tutorial -> ArcadeCabinetOverlayCard(
                    title = "HARMONIC RESONANCE BRIEF",
                    lines = listOf(
                        "Tap the matching channel pad (1–4 or D/F/J/K) as gems cross the rings.",
                        "Connected chord bars require striking both linked lanes together.",
                        "Reach 100% Harmony to ignite 6 seconds of 2× Prismatic Overdrive!"
                    ),
                    accent = accent,
                    primaryAction = "START RESONANCE",
                    onPrimaryAction = startNewRun,
                    onSecondaryAction = onBack
                )
                paused -> ArcadeCabinetOverlayCard(
                    title = "CADENCE PAUSED",
                    lines = listOf("Prismatic tuning fork held in stasis."),
                    accent = accent,
                    primaryAction = "RESUME",
                    onPrimaryAction = { paused = false },
                    onSecondaryAction = onBack
                )
                snapshot.gameOver -> {
                    val tiers = submitted?.newlyClaimed.orEmpty().joinToString()
                    val tokens = submitted?.tokensEarned ?: 0
                    ArcadeCabinetOverlayCard(
                        title = snapshot.message,
                        lines = buildList {
                            add("FINAL SCORE: %,d".format(snapshot.score))
                            add("MAX COMBO: ${snapshot.maxCombo}")
                            add("LAYER REACHED: CADENCE ${snapshot.round}")
                            if (tokens > 0) add("+$tokens ARCADE ${if (tokens == 1) "TOKEN" else "TOKENS"} EARNED")
                            if (tiers.isNotBlank()) add("REWARD UNLOCKED: $tiers")
                            else if (tokens == 0) add("Lock into the 124 BPM beat grid to chain Overdrive surges.")
                        },
                        accent = accent,
                        primaryAction = "TRY AGAIN",
                        onPrimaryAction = startNewRun,
                        onSecondaryAction = onBack
                    )
                }
            }
        },
        controlsSection = {
            val deckHeight = if (largeTouchTargets) 68.dp else 58.dp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(deckHeight)
                    .background(Color(0xFF0F031E), RoundedCornerShape(10.dp))
                    .border(1.5.dp, Color(0xFF38105C), RoundedCornerShape(10.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HarmonicStrikePad("1", "D", laneCyan, input.tapLane0, Modifier.weight(1f)) { held ->
                    if (held) queueTap(0)
                    input = input.copy(tapLane0 = held)
                }
                HarmonicStrikePad("2", "F", laneGold, input.tapLane1, Modifier.weight(1f)) { held ->
                    if (held) queueTap(1)
                    input = input.copy(tapLane1 = held)
                }
                HarmonicStrikePad("3", "J", laneMagenta, input.tapLane2, Modifier.weight(1f)) { held ->
                    if (held) queueTap(2)
                    input = input.copy(tapLane2 = held)
                }
                HarmonicStrikePad("4", "K", laneEmerald, input.tapLane3, Modifier.weight(1f)) { held ->
                    if (held) queueTap(3)
                    input = input.copy(tapLane3 = held)
                }
            }
        }
    )
}

@Composable
private fun HarmonicViewportCanvas(
    snapshot: HarmonicPulseSnapshot,
    backdrop: ImageBitmap?,
    laneColors: List<Color>,
    reducedFlashes: Boolean,
    modifier: Modifier
) {
    Canvas(modifier.clipToBounds().background(Color(0xFF07020E))) {
        val w = size.width
        val h = size.height
        val laneWidth = w / 4f
        val strikeY = HarmonicPulseEngine.STRIKE_LINE_Y * h

        backdrop?.let { bg ->
            drawImage(
                image = bg,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(bg.width, bg.height),
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(w.toInt(), h.toInt()),
                alpha = 0.72f,
                filterQuality = FilterQuality.Medium
            )
            drawRect(Color(0xFF07020E).copy(alpha = 0.30f))
        }

        // Descending 124-BPM Beat Grid Lines riding down the highway!
        val beatDuration = 60f / HarmonicPulseEngine.DEFAULT_BPM
        val speedMultiplier = 1f + (snapshot.round - 1) * 0.08f
        val noteFallSpeed = HarmonicPulseEngine.STRIKE_LINE_Y / HarmonicPulseEngine.NOTE_FALL_DURATION * speedMultiplier
        val firstBeat = (snapshot.songTimeSeconds / beatDuration).toInt()
        for (b in firstBeat..(firstBeat + 5)) {
            val bt = b * beatDuration
            val by = (HarmonicPulseEngine.STRIKE_LINE_Y - (bt - snapshot.songTimeSeconds) * noteFallSpeed) * h
            if (by in 0f..strikeY) {
                val isMeasureBar = b % 4 == 0
                drawLine(
                    color = Color(0xFFB388FF).copy(alpha = if (isMeasureBar) 0.30f else 0.13f),
                    start = Offset(0f, by),
                    end = Offset(w, by),
                    strokeWidth = if (isMeasureBar) 1.8f else 1f
                )
            }
        }

        drawLine(Color(0xFF6B4E90), Offset(0f, strikeY), Offset(w, strikeY), 1.4.dp.toPx())
        drawHarmonicResonance(snapshot, laneColors, reducedFlashes)

        // Horizontal Chord Tie-Bars linking simultaneous paired notes!
        val activeNotes = snapshot.notes.filter { !it.missed }
        val chordGroups = activeNotes.groupBy { (it.targetTime * 100f).toInt() }.values.filter { it.size >= 2 }
        chordGroups.forEach { chord ->
            val minLane = chord.minOf { it.lane }
            val maxLane = chord.maxOf { it.lane }
            val cy = chord.first().y * h
            val x1 = minLane * laneWidth + laneWidth * 0.5f
            val x2 = maxLane * laneWidth + laneWidth * 0.5f
            drawLine(
                color = Color(0xFFFFF3C4).copy(alpha = 0.72f),
                start = Offset(x1, cy),
                end = Offset(x2, cy),
                strokeWidth = 3.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Faceted Chromatic Pulse Gems
        val gemR = min(14.dp.toPx(), laneWidth * 0.30f)
        snapshot.notes.forEach { note ->
            val color = laneColors[note.lane]
            val nx = note.lane * laneWidth + laneWidth / 2f
            val ny = note.y * h
            val alpha = if (note.missed) 0.25f else 1f

            drawCircle(color.copy(alpha = 0.26f * alpha), radius = gemR * 1.25f, center = Offset(nx, ny))
            val diamond = Path().apply {
                moveTo(nx, ny - gemR * 0.86f)
                lineTo(nx + gemR * 0.92f, ny)
                lineTo(nx, ny + gemR * 0.86f)
                lineTo(nx - gemR * 0.92f, ny)
                close()
            }
            drawPath(diamond, color.copy(alpha = alpha))
            drawPath(diamond, Color.White.copy(alpha = 0.85f * alpha), style = Stroke(1.4f))
            drawCircle(Color.White.copy(alpha = alpha), radius = gemR * 0.26f, center = Offset(nx, ny))
        }

        drawArcadeCrtOverlay(reducedFlashes)
    }
}

@Composable
private fun HarmonicStrikePad(
    label: String,
    keyHint: String,
    accent: Color,
    pressed: Boolean,
    modifier: Modifier,
    onHeld: (Boolean) -> Unit
) {
    val latestOnHeld by rememberUpdatedState(onHeld)
    Box(
        modifier = modifier
            .fillMaxHeight()
            .graphicsLayer {
                scaleX = if (pressed) 0.93f else 1f
                scaleY = if (pressed) 0.93f else 1f
            }
            .clip(RoundedCornerShape(8.dp))
            .background(if (pressed) accent.copy(alpha = 0.38f) else Color(0xFF140526))
            .border(
                width = 2.dp,
                color = if (pressed) accent else accent.copy(alpha = 0.55f),
                shape = RoundedCornerShape(8.dp)
            )
            .pointerHoverIcon(PointerIcon.Hand)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    latestOnHeld(true)
                    try {
                        waitForUpOrCancellation()
                    } finally {
                        latestOnHeld(false)
                    }
                }
            }
            .testTag("strike_pad_$label"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text("▼", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Black)
            Text(
                text = "CH $label · $keyHint",
                color = Color(0xFFFFE7B0),
                fontFamily = FontFamily.Monospace,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}
