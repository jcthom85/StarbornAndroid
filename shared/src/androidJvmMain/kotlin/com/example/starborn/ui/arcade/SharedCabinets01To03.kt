package com.example.starborn.ui.arcade

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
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
import com.example.starborn.feature.arcade.games.canopyhopper.CanopyDirection
import com.example.starborn.feature.arcade.games.canopyhopper.CanopyHopperAudioEvent
import com.example.starborn.feature.arcade.games.canopyhopper.CanopyHopperEngine
import com.example.starborn.feature.arcade.games.canopyhopper.CanopyHopperInput
import com.example.starborn.feature.arcade.games.canopyhopper.CanopyHopperSnapshot
import com.example.starborn.feature.arcade.games.deepmine.DeepMineAudioEvent
import com.example.starborn.feature.arcade.games.deepmine.DeepMineEngine
import com.example.starborn.feature.arcade.games.deepmine.DeepMineInput
import com.example.starborn.feature.arcade.games.deepmine.DeepMineSnapshot
import com.example.starborn.feature.arcade.games.spireinfiltrator.InfiltratorDir
import com.example.starborn.feature.arcade.games.spireinfiltrator.InfiltratorInput
import com.example.starborn.feature.arcade.games.spireinfiltrator.SpireAudioEvent
import com.example.starborn.feature.arcade.games.spireinfiltrator.SpireInfiltratorEngine
import com.example.starborn.feature.arcade.games.spireinfiltrator.SpireInfiltratorSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

// ================================================================================================
// CABINET 01: DEEP MINE ASTEROID DRILL
// ================================================================================================

@Composable
fun SharedDeepMineArcadeScreen(
    arcadeService: ArcadeService,
    mineBackdrop: ImageBitmap?,
    probeSheet: ImageBitmap?,
    onBack: () -> Unit,
    largeTouchTargets: Boolean,
    reducedFlashes: Boolean,
    onPlayCue: (String) -> Unit,
    hapticsDisabled: Boolean = false,
    onToolLoop: (String, Boolean) -> Unit = { _, _ -> },
    onScreenAwakeChanged: (Boolean) -> Unit = {},
    keyEvents: Flow<ArcadeKeyEvent>? = null
) {
    val engine = remember { DeepMineEngine() }
    val haptic = LocalHapticFeedback.current
    var snapshot by remember { mutableStateOf(engine.snapshot()) }
    var input by remember { mutableStateOf(DeepMineInput()) }
    var paused by remember { mutableStateOf(false) }
    var submitted by remember { mutableStateOf<ArcadeRunSubmission?>(null) }
    var tutorial by remember { mutableStateOf(true) }

    val isRunningActive = !tutorial && !paused && !snapshot.gameOver
    LaunchedEffect(isRunningActive) { onScreenAwakeChanged(isRunningActive) }
    DisposableEffect(Unit) { onDispose { onScreenAwakeChanged(false) } }

    val highScore = maxOf(arcadeService.progress(ArcadeIds.DEEP_MINE).highScore, submitted?.highScore ?: 0)
    val accent = Color(0xFFFFC857)
    val warmIvory = Color(0xFFFFE7B0)

    val startNewRun: () -> Unit = {
        engine.reset(randomizeSeed = true)
        snapshot = engine.snapshot()
        submitted = null
        input = DeepMineInput()
        paused = false
        tutorial = false
        onPlayCue("sfx_arcade_coin_insert")
    }

    val handleBack: () -> Unit = {
        if (tutorial || paused || snapshot.gameOver) {
            onBack()
        } else {
            paused = true
        }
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
                        DeepMineAudioEvent.PICKUP -> {
                            onPlayCue("sfx_arcade_jump")
                            if (!hapticsDisabled) runCatching { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                        }
                        DeepMineAudioEvent.CLEAN_LANDING -> {
                            onPlayCue("confirm")
                            if (!hapticsDisabled) runCatching { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                        }
                        DeepMineAudioEvent.HARD_LANDING -> {
                            onPlayCue("action_inspect")
                            if (!hapticsDisabled) runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                        }
                        DeepMineAudioEvent.STAGE_CLEAR -> {
                            onPlayCue("confirm")
                            if (!hapticsDisabled) runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                        }
                        DeepMineAudioEvent.CRASH -> {
                            onPlayCue("sfx_arcade_game_over")
                            if (!hapticsDisabled) runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                        }
                        DeepMineAudioEvent.THRUST, DeepMineAudioEvent.NONE, DeepMineAudioEvent.DRILL, DeepMineAudioEvent.ALARM -> Unit
                    }
                }
                previous = now
            }
        }
    }

    LaunchedEffect(snapshot.gameOver) {
        if (snapshot.gameOver && submitted == null) {
            submitted = arcadeService.submitDeepMineScore(snapshot.score)
            if (snapshot.audioEvent != DeepMineAudioEvent.CRASH) {
                onPlayCue("sfx_arcade_game_over")
            }
        }
    }

    val playTools = !paused && !tutorial && !snapshot.gameOver && snapshot.fuel > 0f
    val boosting = playTools && input.boost && !(snapshot.landed && input.drill && (snapshot.activePad?.ore ?: 0f) > 0f)
    val drilling = playTools && input.drill && snapshot.landed && (snapshot.activePad?.ore ?: 0f) > 0f
    val toolLoop by rememberUpdatedState(onToolLoop)
    DisposableEffect(boosting) {
        val cue = "sfx_arcade_probe_boost"
        if (boosting) toolLoop(cue, true)
        onDispose { if (boosting) toolLoop(cue, false) }
    }
    DisposableEffect(drilling) {
        val cue = "sfx_arcade_probe_drill"
        if (drilling) toolLoop(cue, true)
        onDispose { if (drilling) toolLoop(cue, false) }
    }

    LaunchedEffect(snapshot.fuel < 20f) {
        if (snapshot.fuel < 20f && !snapshot.gameOver) onPlayCue("error")
    }

    ArcadeCabinetScaffold(
        cabinetNumber = "01",
        title = "DEEP MINE",
        subtitle = "HYPERION ASTEROID DRILL",
        accent = accent,
        marqueeBg = Color(0xFF24180D),
        cabinetBg = Color(0xFF171014),
        roomBg = Color(0xFF070709),
        statusMessage = snapshot.message,
        isFailure = snapshot.gameOver,
        desktopHint = "A/D or ←/→ Thrust  ·  W/↑/Space Boost  ·  S/↓/E Hold Drill  ·  Esc Pause/Exit",
        keyEvents = keyEvents,
        onKeyEvent = { ev ->
            when (ev.action) {
                ArcadeKeyAction.LEFT -> input = input.copy(left = ev.pressed)
                ArcadeKeyAction.RIGHT -> input = input.copy(right = ev.pressed)
                ArcadeKeyAction.UP, ArcadeKeyAction.PRIMARY -> {
                    if (ev.pressed && (tutorial || snapshot.gameOver)) {
                        startNewRun()
                    } else if (ev.pressed && paused) {
                        paused = false
                    } else {
                        input = input.copy(boost = ev.pressed)
                    }
                }
                ArcadeKeyAction.DOWN, ArcadeKeyAction.SECONDARY -> input = input.copy(drill = ev.pressed)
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
                        Triple("HIGH SCORE", highScore.toString().padStart(6, '0'), warmIvory),
                        Triple("CHAIN", "×${snapshot.multiplier}", Color(0xFF7CF7D4))
                    )
                )
                val dangerous = snapshot.velocityY > 22f
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    DeepMineInstrument("FUEL", "${snapshot.fuel.toInt()}%", if (snapshot.fuel < 20f) Color(0xFFFF6B52) else Color(0xFF7CF7D4), Modifier.weight(1f))
                    DeepMineInstrument("DEPTH", "${snapshot.depth}M", accent, Modifier.weight(1f))
                    DeepMineInstrument("TILT", "%+.0f°".format(snapshot.tiltAngle), if (abs(snapshot.tiltAngle) > 8f) accent else warmIvory, Modifier.weight(1f))
                    DeepMineInstrument("V/S", if (snapshot.landed) "LOCK" else "%+d".format(snapshot.velocityY.toInt()), if (dangerous) Color(0xFFFF6B52) else warmIvory, Modifier.weight(1f))
                }
            }
        },
        viewportSection = {
            DeepMineViewportCanvas(
                snapshot = snapshot,
                input = input,
                mineBackdrop = mineBackdrop,
                probeSheet = probeSheet,
                reducedFlashes = reducedFlashes,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("deep_mine_viewport")
            )
            when {
                tutorial -> ArcadeCabinetOverlayCard(
                    title = "HOW TO DRILL",
                    lines = listOf(
                        "Steer with ◀ / ▶ and hold BOOST to cushion descent.",
                        "Touch down softly on lit mineral pads or cyan fissures.",
                        "Hold DRILL once landed to extract ore and refuel."
                    ),
                    accent = accent,
                    primaryAction = "START RUN",
                    onPrimaryAction = startNewRun,
                    onSecondaryAction = onBack
                )
                paused -> ArcadeCabinetOverlayCard(
                    title = "RUN PAUSED",
                    lines = listOf("Mining probe thrusters holding shaft station."),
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
                            add("DEPTH REACHED: ${snapshot.depth}M")
                            if (tokens > 0) add("+$tokens ARCADE ${if (tokens == 1) "TOKEN" else "TOKENS"} EARNED")
                            if (tiers.isNotBlank()) add("NEW REWARD UNLOCKED: $tiers")
                            else if (tokens == 0) add("Feather descent onto cyan fissures for bonus multipliers.")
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
            val btnH = if (largeTouchTargets) 58.dp else 52.dp
            val btnW = if (largeTouchTargets) 62.dp else 56.dp
            val boostW = if (largeTouchTargets) 74.dp else 66.dp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF18130F), RoundedCornerShape(10.dp))
                    .border(1.5.dp, Color(0xFF5D4A2C), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ArcadeHoldButton("◀", "LEFT", btnW, btnH, Color(0xFF7CF7D4), Color(0xFF152923), input.left, testTag = "arcade_left") { held ->
                        input = input.copy(left = held)
                    }
                    ArcadeHoldButton("▶", "RIGHT", btnW, btnH, Color(0xFF7CF7D4), Color(0xFF152923), input.right, testTag = "arcade_right") { held ->
                        input = input.copy(right = held)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ArcadeHoldButton("▲", "BOOST", boostW, btnH, Color(0xFFFF7A5A), Color(0xFF471B16), input.boost, testTag = "arcade_boost") { held ->
                        input = input.copy(boost = held)
                    }
                    ArcadeHoldButton("◆", "DRILL", btnW, btnH, accent, Color(0xFF3E3010), input.drill, testTag = "arcade_drill") { held ->
                        input = input.copy(drill = held)
                    }
                }
            }
        }
    )
}

@Composable
private fun DeepMineInstrument(label: String, value: String, color: Color, modifier: Modifier) {
    Row(
        modifier = modifier
            .background(Color(0xFF0C100E), RoundedCornerShape(5.dp))
            .border(1.dp, Color(0xFF363026), RoundedCornerShape(5.dp))
            .padding(horizontal = 6.dp, vertical = 3.5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color(0xFF948A76), fontFamily = FontFamily.Monospace, fontSize = 7.sp, fontWeight = FontWeight.Bold)
        Text(value, color = color, fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun DeepMineViewportCanvas(
    snapshot: DeepMineSnapshot,
    input: DeepMineInput,
    mineBackdrop: ImageBitmap?,
    probeSheet: ImageBitmap?,
    reducedFlashes: Boolean,
    modifier: Modifier
) {
    val phosphor = Color(0xFFFFC857)
    val fissureCyan = Color(0xFF7CF7D4)
    val fissureNeon = Color(0xFF00E5FF)

    Canvas(modifier.clipToBounds().background(Color(0xFF07110E))) {
        val sx = size.width / DeepMineEngine.WORLD_WIDTH
        val sy = size.height / DeepMineEngine.WORLD_HEIGHT
        val unit = min(sx, sy)
        fun p(x: Float, y: Float) = Offset(x * sx, y * sy)

        drawRect(Color(0xFF10231C))
        mineBackdrop?.let { backdrop ->
            drawImage(
                image = backdrop,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(backdrop.width, backdrop.height),
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                alpha = 0.74f,
                filterQuality = FilterQuality.Medium
            )
            drawRect(Color(0xFF06130F).copy(alpha = 0.20f))
        }

        // Ambient cavern dust motes
        repeat(18) { index ->
            val phase = snapshot.elapsedSeconds * (7f + index % 4) + index * 19.7f
            val dustX = ((index * 47f + phase * 3f) % DeepMineEngine.WORLD_WIDTH) * sx
            val dustY = ((index * 73f + phase * 5f) % DeepMineEngine.WORLD_HEIGHT) * sy
            drawCircle(Color(0x55FFD58A), radius = 0.9f + (index % 3) * 0.35f, center = Offset(dustX, dustY))
        }

        // High-visibility overhead slag warning laser column + glowing molten-fissure asteroid rock
        if (snapshot.slagWarning) {
            val warningX = snapshot.slagX * sx
            drawLine(
                brush = Brush.verticalGradient(listOf(Color(0xAAFF5252), Color(0x18FF5252), Color.Transparent)),
                start = Offset(warningX, 0f),
                end = Offset(warningX, DeepMineEngine.GROUND_Y * sy),
                strokeWidth = 2.5f
            )
            val warnTri = Path().apply {
                moveTo(warningX, 20f * sy)
                lineTo(warningX - 8f * unit, 6f * sy)
                lineTo(warningX + 8f * unit, 6f * sy)
                close()
            }
            drawPath(warnTri, Color(0xFFFF5252))
        }
        if (snapshot.slagY > -15f) {
            val slag = p(snapshot.slagX, snapshot.slagY)
            val r = 10.5f * unit
            // Fiery falling wake
            drawLine(
                brush = Brush.verticalGradient(listOf(Color.Transparent, Color(0xCCFF7A32))),
                start = Offset(slag.x, slag.y - r * 2.6f),
                end = slag,
                strokeWidth = r * 0.85f,
                cap = StrokeCap.Round
            )
            val rock = Path().apply {
                for (v in 0 until 7) {
                    val a = (v / 7f) * 2f * PI.toFloat() + snapshot.elapsedSeconds * 3f
                    val rad = r * (if (v % 2 == 0) 1.0f else 0.78f)
                    val vx = slag.x + cos(a) * rad
                    val vy = slag.y + sin(a) * rad
                    if (v == 0) moveTo(vx, vy) else lineTo(vx, vy)
                }
                close()
            }
            drawPath(rock, Color(0xFF3D2318))
            drawPath(rock, Color(0xFFFF9248), style = Stroke(1.8f))
            drawCircle(Color(0xFFFFDF8E), radius = r * 0.34f, center = Offset(slag.x - r * 0.15f, slag.y + r * 0.1f))
        }

        // Floating Coolant Pod Pickup
        snapshot.pickup?.takeIf { !it.collected }?.let { pickup ->
            val pickupCenter = p(pickup.x, pickup.y)
            val ringRadius = (8.5f + sin(snapshot.elapsedSeconds * 6f) * 1.5f) * unit
            drawCircle(Color(0x4400E5FF), radius = ringRadius, center = pickupCenter)
            drawRoundRect(
                color = fissureNeon,
                topLeft = Offset(pickupCenter.x - 4.5f * unit, pickupCenter.y - 6f * unit),
                size = Size(9f * unit, 12f * unit),
                cornerRadius = CornerRadius(3f * unit)
            )
            drawCircle(Color.White, radius = 2.0f * unit, center = pickupCenter)
        }

        // Cavern Floor & Mineral Landing Pads
        drawRect(
            Color(0xE00B0C09),
            topLeft = p(0f, DeepMineEngine.GROUND_Y),
            size = Size(size.width, size.height - DeepMineEngine.GROUND_Y * sy)
        )

        snapshot.pads.forEach { pad ->
            val padLeft = p(pad.x, DeepMineEngine.GROUND_Y - 4f)
            val padSize = Size(pad.width * sx, 7f * sy)
            val isTarget = snapshot.activePad?.id == pad.id
            if (pad.isFissure) {
                val padBaseColor = if (isTarget) Color(0xFF003D47) else Color(0xFF00262E)
                val padGlowColor = if (isTarget) fissureNeon else fissureCyan
                drawRoundRect(padBaseColor, topLeft = padLeft, size = padSize, cornerRadius = CornerRadius(3f, 3f))
                drawRect(padGlowColor, topLeft = p(pad.x, DeepMineEngine.GROUND_Y - 3f), size = Size(pad.width * sx, 2.8f * sy))
                val beaconCenter = p(pad.x + pad.width / 2f, DeepMineEngine.GROUND_Y - 14f)
                drawCircle(Color(0x9900E5FF), radius = 2.8f * unit, center = beaconCenter)
                drawLine(Color(0x8800E5FF), Offset(beaconCenter.x, beaconCenter.y + 3f), Offset(beaconCenter.x, beaconCenter.y + 10f * sy), 1.2f)
                val fillWidth = (pad.ore / pad.maxOre).coerceIn(0f, 1f) * pad.width * sx
                drawRect(Color(0xCC7CF7D4), topLeft = p(pad.x, DeepMineEngine.GROUND_Y + 0.5f), size = Size(fillWidth, 2.5f * sy))
            } else {
                drawRoundRect(Color(0xFF3A2B17), topLeft = p(pad.x - 2f, DeepMineEngine.GROUND_Y - 4f), size = Size((pad.width + 4f) * sx, 7f * sy), cornerRadius = CornerRadius(3f, 3f))
                drawRect(phosphor, topLeft = p(pad.x, DeepMineEngine.GROUND_Y - 3f), size = Size(pad.width * sx, 2.8f * sy))
                val fillWidth = (pad.ore / pad.maxOre).coerceIn(0f, 1f) * pad.width * sx
                drawRect(Color(0xCCFFC857), topLeft = p(pad.x, DeepMineEngine.GROUND_Y + 0.5f), size = Size(fillWidth, 2.5f * sy))
            }
        }

        // Approach alignment & descent rate guide
        if (!snapshot.landed && !snapshot.gameOver && snapshot.shipY > DeepMineEngine.GROUND_Y - 150f) {
            val half = DeepMineEngine.SHIP_HALF_WIDTH
            val aligned = snapshot.pads.any { snapshot.shipX in (it.x + half)..(it.x + it.width - half) }
            val safeSpeed = snapshot.velocityY <= DeepMineEngine.MAX_LANDING_DESCENT &&
                abs(snapshot.velocityX) <= DeepMineEngine.MAX_LANDING_SLIDE
            val indicator = when {
                !safeSpeed -> Color(0xFFFF7A5A)
                aligned -> Color(0xFF90F0B8)
                else -> Color(0xFFFFD07A)
            }
            val marker = p(snapshot.shipX, DeepMineEngine.GROUND_Y - 7f)
            drawLine(indicator.copy(alpha = 0.44f), p(snapshot.shipX, snapshot.shipY + 9f), marker, 1.2f)
            val chevron = Path().apply {
                moveTo(marker.x - 5.dp.toPx(), marker.y - 4.dp.toPx())
                lineTo(marker.x, marker.y)
                lineTo(marker.x + 5.dp.toPx(), marker.y - 4.dp.toPx())
            }
            drawPath(chevron, indicator, style = Stroke(2.dp.toPx()))
        }

        // Drilling sparks bursting right at the mineral pad surface (GROUND_Y)
        if (snapshot.landed && input.drill && !snapshot.gameOver) {
            val isFissure = snapshot.activePad?.isFissure == true
            val origin = p(snapshot.shipX, DeepMineEngine.GROUND_Y - 1f)
            repeat(14) { index ->
                val pulse = (snapshot.elapsedSeconds * (32f + index * 1.5f) + index * 2.1f) % 15f
                val angleSign = if (index % 2 == 0) -1f else 1f
                val particleColor = if (isFissure) {
                    if (index % 2 == 0) fissureNeon else Color.White
                } else {
                    if (index % 3 == 0) fissureCyan else Color(0xFFFFA640)
                }
                drawCircle(
                    color = particleColor,
                    radius = (2.6f - pulse * 0.13f).coerceAtLeast(0.7f),
                    center = Offset(origin.x + angleSign * pulse * unit * 1.25f, origin.y - pulse * 0.75f * unit)
                )
            }
        }

        // Mining Probe Sprite — anchored so landing skids (76% of cell height) sit flush on GROUND_Y!
        val probePos = p(snapshot.shipX, snapshot.shipY)
        rotate(degrees = snapshot.tiltAngle, pivot = probePos) {
            val frame = when {
                snapshot.gameOver -> 7
                snapshot.landed && input.drill -> 6
                snapshot.landed -> 5
                input.boost -> 3
                input.left -> 2
                input.right -> 1
                else -> 0
            }
            if (probeSheet != null) {
                val cellW = probeSheet.width / 4
                val cellH = probeSheet.height / 2
                val drawW = (52f * unit).toInt().coerceAtLeast(24)
                val drawH = (64f * unit).toInt().coerceAtLeast(28)
                // Bottom of physics box is (shipY + 9f) * sy; align sprite skids (0.76f * drawH) to that line!
                val skidBottomY = (snapshot.shipY + DeepMineEngine.SHIP_HALF_HEIGHT - 1.5f) * sy
                val topY = (skidBottomY - drawH * 0.76f).toInt()
                drawImage(
                    image = probeSheet,
                    srcOffset = IntOffset((frame % 4) * cellW, (frame / 4) * cellH),
                    srcSize = IntSize(cellW, cellH),
                    dstOffset = IntOffset((snapshot.shipX * sx - drawW / 2f).toInt(), topY),
                    dstSize = IntSize(drawW, drawH),
                    filterQuality = FilterQuality.Medium
                )
            } else {
                if (input.boost && !snapshot.gameOver && snapshot.fuel > 0f) {
                    val flameLen = (14f + (snapshot.elapsedSeconds * 36f) % 6f) * sy
                    val flame = Path().apply {
                        moveTo(probePos.x - 4.5f * sx, probePos.y + 8f * sy)
                        lineTo(probePos.x + 4.5f * sx, probePos.y + 8f * sy)
                        lineTo(probePos.x, probePos.y + 8f * sy + flameLen)
                        close()
                    }
                    drawPath(flame, Color(0xFFFF6E4A))
                }
                val shipPath = Path().apply {
                    moveTo(probePos.x, probePos.y - 10f * sy)
                    lineTo(probePos.x - 8f * sx, probePos.y + 8f * sy)
                    lineTo(probePos.x + 8f * sx, probePos.y + 8f * sy)
                    close()
                }
                drawPath(shipPath, Color(0xFFE8F5E9))
                drawPath(shipPath, phosphor, style = Stroke(1.6f))
            }
        }

        drawArcadeCrtOverlay(reducedFlashes)
    }
}

// ================================================================================================
// CABINET 02: CANOPY HOPPER
// ================================================================================================

@Composable
fun SharedCanopyHopperArcadeScreen(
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
    val engine = remember { CanopyHopperEngine() }
    val haptic = LocalHapticFeedback.current
    var snapshot by remember { mutableStateOf(engine.snapshot()) }
    var input by remember { mutableStateOf(CanopyHopperInput()) }
    var paused by remember { mutableStateOf(false) }
    var submitted by remember { mutableStateOf<ArcadeRunSubmission?>(null) }
    var tutorial by remember { mutableStateOf(true) }

    val isRunningActive = !tutorial && !paused && !snapshot.gameOver
    LaunchedEffect(isRunningActive) { onScreenAwakeChanged(isRunningActive) }
    DisposableEffect(Unit) { onDispose { onScreenAwakeChanged(false) } }

    val highScore = maxOf(arcadeService.progress(ArcadeIds.CANOPY_HOPPER).highScore, submitted?.highScore ?: 0)
    val accent = Color(0xFF00FF9D)

    fun updateInput(next: CanopyHopperInput) {
        if (!paused && !tutorial && !snapshot.gameOver) {
            val direction = when {
                (next.up && !input.up) || (next.hop && !input.hop) -> CanopyDirection.UP
                next.down && !input.down -> CanopyDirection.DOWN
                next.left && !input.left -> CanopyDirection.LEFT
                next.right && !input.right -> CanopyDirection.RIGHT
                else -> null
            }
            direction?.let(engine::queueHop)
        }
        input = next
    }

    val startNewRun: () -> Unit = {
        engine.reset(randomizeSeed = true)
        snapshot = engine.snapshot()
        submitted = null
        input = CanopyHopperInput()
        paused = false
        tutorial = false
        onPlayCue("sfx_arcade_coin_insert")
    }

    val handleBack: () -> Unit = {
        if (tutorial || paused || snapshot.gameOver) onBack() else paused = true
    }

    LaunchedEffect(paused) {
        if (paused) engine.clearPendingHop()
    }

    LaunchedEffect(engine, paused, tutorial) {
        var previous = 0L
        while (isActive) {
            withFrameNanos { now ->
                if (previous != 0L && !paused && !tutorial && !snapshot.gameOver) {
                    engine.advance((now - previous) / 1_000_000_000f, CanopyHopperInput())
                    val next = engine.snapshot()
                    snapshot = next
                    when (next.audioEvent) {
                        CanopyHopperAudioEvent.HOP -> {
                            onPlayCue("sfx_arcade_jump")
                            if (!hapticsDisabled) runCatching { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                        }
                        CanopyHopperAudioEvent.NEST_CLAIMED, CanopyHopperAudioEvent.ROUND_CLEAR -> {
                            onPlayCue("confirm")
                            if (!hapticsDisabled) runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                        }
                        CanopyHopperAudioEvent.PICKUP -> {
                            onPlayCue("sfx_arcade_laser")
                            if (!hapticsDisabled) runCatching { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                        }
                        CanopyHopperAudioEvent.SPLAT, CanopyHopperAudioEvent.SPLASH -> {
                            onPlayCue("action_inspect")
                            if (!hapticsDisabled) runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                        }
                        CanopyHopperAudioEvent.GAME_OVER -> {
                            onPlayCue("sfx_arcade_game_over")
                            if (!hapticsDisabled) runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                        }
                        CanopyHopperAudioEvent.NONE -> Unit
                    }
                }
                previous = now
            }
        }
    }

    LaunchedEffect(snapshot.gameOver) {
        if (snapshot.gameOver && submitted == null) {
            submitted = arcadeService.submitCanopyHopperScore(snapshot.score)
            if (snapshot.audioEvent != CanopyHopperAudioEvent.GAME_OVER) {
                onPlayCue("sfx_arcade_game_over")
            }
        }
    }

    ArcadeCabinetScaffold(
        cabinetNumber = "02",
        title = "CANOPY HOPPER",
        subtitle = "SECTOR-9 SURVIVAL POD",
        accent = accent,
        marqueeBg = Color(0xFF0F261C),
        cabinetBg = Color(0xFF0F1A15),
        roomBg = Color(0xFF050C09),
        statusMessage = snapshot.message,
        isFailure = snapshot.gameOver,
        desktopHint = "WASD or Arrow Keys to hop  ·  Space Hop Forward  ·  Esc Pause/Exit",
        keyEvents = keyEvents,
        onKeyEvent = { ev ->
            when (ev.action) {
                ArcadeKeyAction.UP -> updateInput(input.copy(up = ev.pressed))
                ArcadeKeyAction.DOWN -> updateInput(input.copy(down = ev.pressed))
                ArcadeKeyAction.LEFT -> updateInput(input.copy(left = ev.pressed))
                ArcadeKeyAction.RIGHT -> updateInput(input.copy(right = ev.pressed))
                ArcadeKeyAction.PRIMARY -> {
                    if (ev.pressed && (tutorial || snapshot.gameOver)) startNewRun()
                    else if (ev.pressed && paused) paused = false
                    else updateInput(input.copy(hop = ev.pressed))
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
                        Triple("CHAIN", "×${snapshot.multiplier}", Color(0xFF00E5FF)),
                        Triple("ROUND", "${snapshot.round}", Color(0xFFFFD700))
                    ),
                    trailingContent = {
                        ArcadePipCell("LIVES", snapshot.lives.coerceAtLeast(0), 3, ArcadePipKind.HEART, Color(0xFFFF6B52))
                    }
                )
                // Poison Fog Miasma Bar
                val danger = snapshot.poisonFog > 70f
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0C1913), RoundedCornerShape(4.dp))
                        .border(1.dp, Color(0xFF1F3D2E), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (danger) "MIASMA CRITICAL" else "POISON FOG",
                        color = if (danger) Color(0xFFFF6B52) else Color(0xFF8CC4A8),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Box(
                        Modifier
                            .weight(1f)
                            .height(6.dp)
                            .background(Color(0xFF060F0B), RoundedCornerShape(3.dp))
                    ) {
                        Box(
                            Modifier
                                .fillMaxHeight()
                                .fillMaxWidth((snapshot.poisonFog / 100f).coerceIn(0f, 1f))
                                .background(
                                    if (danger) Brush.horizontalGradient(listOf(Color(0xFFB388FF), Color(0xFFFF5252)))
                                    else Brush.horizontalGradient(listOf(Color(0xFF5CE1A6), Color(0xFFA66BFF))),
                                    RoundedCornerShape(3.dp)
                                )
                        )
                    }
                    Text(
                        text = "${snapshot.poisonFog.toInt()}%",
                        color = if (danger) Color(0xFFFF6B52) else Color(0xFFFFE7B0),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        viewportSection = {
            CanopyViewportCanvas(
                snapshot = snapshot,
                backdrop = backdrop,
                reducedFlashes = reducedFlashes,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("canopy_hopper_viewport")
            )
            when {
                tutorial -> ArcadeCabinetOverlayCard(
                    title = "HOW TO HOP",
                    lines = listOf(
                        "Leap across predator trails onto the mossy median bank.",
                        "Ride drifting river logs & lilypads; avoid arcing volt-eels.",
                        "Land inside all 5 canopy nests — avoid the thorny brambles!"
                    ),
                    accent = accent,
                    primaryAction = "START RUN",
                    onPrimaryAction = startNewRun,
                    onSecondaryAction = onBack
                )
                paused -> ArcadeCabinetOverlayCard(
                    title = "RUN PAUSED",
                    lines = listOf("Bog hopper holding position on the marsh."),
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
                            add("TIER REACHED: ROUND ${snapshot.round}")
                            if (tokens > 0) add("+$tokens ARCADE ${if (tokens == 1) "TOKEN" else "TOKENS"} EARNED")
                            if (tiers.isNotBlank()) add("REWARD UNLOCKED: $tiers")
                            else if (tokens == 0) add("Snag glow fireflies & spores to push back toxic fog.")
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
            val dpad = if (largeTouchTargets) 50.dp else 44.dp
            val hopSize = if (largeTouchTargets) 74.dp else 64.dp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0A1611), RoundedCornerShape(10.dp))
                    .border(1.5.dp, Color(0xFF1F4A38), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    ArcadeHoldButton("▲", null, dpad, dpad, accent, Color(0xFF11291F), input.up, testTag = "dpad_▲") { held ->
                        updateInput(input.copy(up = held))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        ArcadeHoldButton("◀", null, dpad, dpad, accent, Color(0xFF11291F), input.left, testTag = "dpad_◀") { held ->
                            updateInput(input.copy(left = held))
                        }
                        ArcadeHoldButton("▼", null, dpad, dpad, accent, Color(0xFF11291F), input.down, testTag = "dpad_▼") { held ->
                            updateInput(input.copy(down = held))
                        }
                        ArcadeHoldButton("▶", null, dpad, dpad, accent, Color(0xFF11291F), input.right, testTag = "dpad_▶") { held ->
                            updateInput(input.copy(right = held))
                        }
                    }
                }

                ArcadeHoldButton("HOP", "LEAP ▲", hopSize, hopSize, accent, Color(0xFF143A2A), input.hop, testTag = "arcade_canopy_hop") { held ->
                    updateInput(input.copy(hop = held))
                }
            }
        }
    )
}

@Composable
private fun CanopyViewportCanvas(
    snapshot: CanopyHopperSnapshot,
    backdrop: ImageBitmap?,
    reducedFlashes: Boolean,
    modifier: Modifier
) {
    Canvas(modifier.clipToBounds().background(Color(0xFF071B14))) {
        val sx = size.width / CanopyHopperEngine.WORLD_WIDTH
        val sy = size.height / CanopyHopperEngine.WORLD_HEIGHT
        val laneH = CanopyHopperEngine.LANE_HEIGHT * sy

        if (backdrop != null) {
            drawImage(
                image = backdrop,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(backdrop.width, backdrop.height),
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                alpha = 0.80f,
                filterQuality = FilterQuality.Medium
            )
        } else {
            // Distinct terrain bands fallback
            drawRect(Color(0xFF0D281E), topLeft = Offset(0f, 0f), size = Size(size.width, laneH))
            drawRect(Color(0xFF07212C), topLeft = Offset(0f, laneH), size = Size(size.width, laneH * 3f))
            drawRect(Color(0xFF1A3422), topLeft = Offset(0f, laneH * 4f), size = Size(size.width, laneH))
            drawRect(Color(0xFF141812), topLeft = Offset(0f, laneH * 5f), size = Size(size.width, laneH * 3f))
            drawRect(Color(0xFF183020), topLeft = Offset(0f, laneH * 8f), size = Size(size.width, size.height - laneH * 8f))
        }

        // Subtle water current ripples in Lanes 1..3
        for (lane in 1..3) {
            val dir = if (lane == 2) -1f else 1f
            val ry = (lane * 36f + 18f) * sy
            for (r in 0..4) {
                val rx = (((r * 68f + snapshot.elapsedSeconds * 24f * dir) % 320f + 320f) % 320f) * sx
                drawLine(Color(0x3866F2D5), Offset(rx, ry), Offset(rx + 18f * sx, ry), 1.2f)
            }
        }

        // Lane 0: Visible Thorny Canopy Brambles between the 5 Nests!
        drawRect(Color(0xAA0A1F16), topLeft = Offset(0f, 0f), size = Size(size.width, laneH))
        val brambleCols = listOf(0, 2, 4, 6, 8)
        brambleCols.forEach { col ->
            val bx = col * CanopyHopperEngine.TILE_WIDTH * sx
            val bw = CanopyHopperEngine.TILE_WIDTH * sx
            drawRoundRect(
                color = Color(0xFF28121E),
                topLeft = Offset(bx + 2f * sx, 3f * sy),
                size = Size(bw - 4f * sx, 30f * sy),
                cornerRadius = CornerRadius(4f * sx, 4f * sy)
            )
            val thorns = Path().apply {
                moveTo(bx + 4f * sx, 28f * sy)
                lineTo(bx + 9f * sx, 8f * sy)
                lineTo(bx + 16f * sx, 26f * sy)
                lineTo(bx + 23f * sx, 7f * sy)
                lineTo(bx + 28f * sx, 28f * sy)
            }
            drawPath(thorns, Color(0xFFD95B72), style = Stroke(1.7f * min(sx, sy), cap = StrokeCap.Round))
        }

        // 5 Canopy Nests at cols 1, 3, 5, 7, 9
        for (i in 0 until CanopyHopperEngine.NEST_COUNT) {
            val nx = (i * 2 + 1) * CanopyHopperEngine.TILE_WIDTH * sx
            drawCanopyNest(nx, sx, sy, snapshot.nests.getOrElse(i) { false })
        }

        // River Platforms & Volt Eels
        snapshot.platforms.forEach { drawCanopyPlatform(it, sx, sy) }

        // Road Predator Hazards
        snapshot.hazards.forEach { drawCanopyHazard(it, sx, sy, snapshot.elapsedSeconds, reducedFlashes) }

        // Bioluminescent Spores & Glow Fireflies
        val unit = min(sx, sy)
        snapshot.pickups.filter { !it.collected }.forEach { pickup ->
            val px = pickup.x * sx
            val py = (pickup.lane * CanopyHopperEngine.LANE_HEIGHT + 18f) * sy
            val pulse = if (reducedFlashes) 1f else 0.88f + 0.18f * sin(snapshot.elapsedSeconds * 8f + pickup.id)
            if (pickup.type == "golden_spore") {
                drawCircle(Color(0x55FFD700), radius = 9f * unit * pulse, center = Offset(px, py))
                drawCircle(Color(0xFFFFB300), radius = 5.2f * unit, center = Offset(px, py))
                drawCircle(Color(0xFFFFF3B0), radius = 2.4f * unit, center = Offset(px, py - 1f * unit))
            } else {
                // Fluttering cyan-gold firefly
                val wing = if (reducedFlashes) 4f else 3.5f + 2f * abs(sin(snapshot.elapsedSeconds * 22f))
                drawCircle(Color(0x557FE6FF), radius = 9.5f * unit * pulse, center = Offset(px, py))
                drawOval(Color(0xAA9EFFFA), topLeft = Offset(px - wing * unit, py - 3f * unit), size = Size(wing * unit, 5f * unit))
                drawOval(Color(0xAA9EFFFA), topLeft = Offset(px, py - 3f * unit), size = Size(wing * unit, 5f * unit))
                drawCircle(Color(0xFFFFF59D), radius = 2.5f * unit, center = Offset(px, py))
            }
        }

        // Player Bog Hopper
        drawBogHopper(snapshot, sx, sy)

        // Creeping Toxic Miasma Fog Overlay (warns visually as poisonFog approaches 100%)
        val fogFrac = (snapshot.poisonFog / 100f).coerceIn(0f, 1f)
        if (fogFrac > 0.12f) {
            val fogHeight = size.height * (0.18f + fogFrac * 0.72f)
            val fogAlpha = (fogFrac - 0.12f) * 0.52f
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(
                        Color.Transparent,
                        Color(0xFF7B2CBF).copy(alpha = fogAlpha * 0.65f),
                        Color(0xFF3C096C).copy(alpha = fogAlpha)
                    ),
                    startY = size.height - fogHeight,
                    endY = size.height
                ),
                topLeft = Offset(0f, size.height - fogHeight),
                size = Size(size.width, fogHeight)
            )
        }

        drawArcadeCrtOverlay(reducedFlashes)
    }
}

// ================================================================================================
// CABINET 03: SPIRE INFILTRATOR
// ================================================================================================

@Composable
fun SharedSpireInfiltratorArcadeScreen(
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
    val engine = remember { SpireInfiltratorEngine() }
    val haptic = LocalHapticFeedback.current
    var snapshot by remember { mutableStateOf(engine.snapshot()) }
    var input by remember { mutableStateOf(InfiltratorInput()) }
    var paused by remember { mutableStateOf(false) }
    var submitted by remember { mutableStateOf<ArcadeRunSubmission?>(null) }
    var tutorial by remember { mutableStateOf(true) }

    val isRunningActive = !tutorial && !paused && !snapshot.gameOver
    LaunchedEffect(isRunningActive) { onScreenAwakeChanged(isRunningActive) }
    DisposableEffect(Unit) { onDispose { onScreenAwakeChanged(false) } }

    val highScore = maxOf(arcadeService.progress(ArcadeIds.SPIRE_INFILTRATOR).highScore, submitted?.highScore ?: 0)
    val accent = Color(0xFF6BE4FF)
    val neonMagenta = Color(0xFFFF3399)

    val startNewRun: () -> Unit = {
        engine.reset(randomizeSeed = true)
        snapshot = engine.snapshot()
        submitted = null
        input = InfiltratorInput()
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
                        SpireAudioEvent.EAT_NODE -> onPlayCue("ui_click")
                        SpireAudioEvent.OVERCLOCK_START, SpireAudioEvent.ROUND_CLEAR -> {
                            onPlayCue("confirm")
                            if (!hapticsDisabled) runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                        }
                        SpireAudioEvent.EAT_SENTINEL -> {
                            onPlayCue("sfx_arcade_jump")
                            if (!hapticsDisabled) runCatching { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                        }
                        SpireAudioEvent.DEATH -> {
                            onPlayCue("action_inspect")
                            if (!hapticsDisabled) runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                        }
                        SpireAudioEvent.GAME_OVER -> {
                            onPlayCue("sfx_arcade_game_over")
                            if (!hapticsDisabled) runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                        }
                        SpireAudioEvent.NONE -> Unit
                    }
                }
                previous = now
            }
        }
    }

    LaunchedEffect(snapshot.gameOver) {
        if (snapshot.gameOver && submitted == null) {
            submitted = arcadeService.submitSpireInfiltratorScore(snapshot.score)
            if (snapshot.audioEvent != SpireAudioEvent.GAME_OVER) {
                onPlayCue("sfx_arcade_game_over")
            }
        }
    }

    ArcadeCabinetScaffold(
        cabinetNumber = "03",
        title = "SPIRE INFILTRATOR",
        subtitle = "MAINFRAME PACKET RUNNER",
        accent = accent,
        marqueeBg = Color(0xFF170B2E),
        cabinetBg = Color(0xFF0E091B),
        roomBg = Color(0xFF06040D),
        statusMessage = snapshot.message,
        isFailure = snapshot.gameOver,
        desktopHint = "WASD or Arrow Keys to queue turns  ·  Hold Space Boost  ·  Esc Pause/Exit",
        keyEvents = keyEvents,
        onKeyEvent = { ev ->
            when (ev.action) {
                ArcadeKeyAction.UP -> input = input.copy(up = ev.pressed)
                ArcadeKeyAction.DOWN -> input = input.copy(down = ev.pressed)
                ArcadeKeyAction.LEFT -> input = input.copy(left = ev.pressed)
                ArcadeKeyAction.RIGHT -> input = input.copy(right = ev.pressed)
                ArcadeKeyAction.PRIMARY -> {
                    if (ev.pressed && (tutorial || snapshot.gameOver)) startNewRun()
                    else if (ev.pressed && paused) paused = false
                    else input = input.copy(boost = ev.pressed)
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
                        Triple("CHAIN", "×${snapshot.multiplier}", neonMagenta),
                        Triple("LAYER", "${snapshot.round}", Color(0xFFFFD54F))
                    ),
                    trailingContent = {
                        ArcadePipCell("LIVES", snapshot.lives.coerceAtLeast(0), 3, ArcadePipKind.SHIELD, accent)
                    }
                )
                // Dual Overclock & Boost Charge Bar
                val ocActive = snapshot.overclockSeconds > 0f
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .background(Color(0xFF100A1C), RoundedCornerShape(4.dp))
                            .border(1.dp, Color(0xFF2C164D), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = if (ocActive) "OVERCLOCK %.1fS".format(snapshot.overclockSeconds) else "OVERCLOCK",
                            color = if (ocActive) neonMagenta else Color(0xFF8C7BA6),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Box(Modifier.weight(1f).height(5.dp).background(Color(0xFF07030F), RoundedCornerShape(3.dp))) {
                            Box(
                                Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth((snapshot.overclockSeconds / 8.0f).coerceIn(0f, 1f))
                                    .background(neonMagenta, RoundedCornerShape(3.dp))
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .weight(0.85f)
                            .background(Color(0xFF100A1C), RoundedCornerShape(4.dp))
                            .border(1.dp, Color(0xFF1E364D), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "BOOST",
                            color = accent,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Box(Modifier.weight(1f).height(5.dp).background(Color(0xFF07030F), RoundedCornerShape(3.dp))) {
                            Box(
                                Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth((snapshot.boostCharge / 100f).coerceIn(0f, 1f))
                                    .background(accent, RoundedCornerShape(3.dp))
                            )
                        }
                    }
                }
            }
        },
        viewportSection = {
            SpireViewportCanvas(
                snapshot = snapshot,
                backdrop = backdrop,
                reducedFlashes = reducedFlashes,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("spire_infiltrator_viewport")
            )
            when {
                tutorial -> ArcadeCabinetOverlayCard(
                    title = "MAINFRAME BREACH",
                    lines = listOf(
                        "Queue turns through the circuit grid to sweep all data nodes.",
                        "Use the mid-grid side warp tunnels to outflank hunter ICE.",
                        "Grab corner Overclock cores to dereference sentinels for chain points."
                    ),
                    accent = accent,
                    primaryAction = "START INFILTRATION",
                    onPrimaryAction = startNewRun,
                    onSecondaryAction = onBack
                )
                paused -> ArcadeCabinetOverlayCard(
                    title = "BREACH PAUSED",
                    lines = listOf("Intrusion packet cloaked in relay buffer."),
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
                            add("LAYER BREACHED: FLOOR ${snapshot.round}")
                            if (tokens > 0) add("+$tokens ARCADE ${if (tokens == 1) "TOKEN" else "TOKENS"} EARNED")
                            if (tiers.isNotBlank()) add("REWARD UNLOCKED: $tiers")
                            else if (tokens == 0) add("Chain all 4 Overclocked sentinels for maximum score.")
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
            val dpad = if (largeTouchTargets) 50.dp else 44.dp
            val boostSize = if (largeTouchTargets) 74.dp else 64.dp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0E091A), RoundedCornerShape(10.dp))
                    .border(1.5.dp, Color(0xFF2B184D), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    ArcadeHoldButton("▲", null, dpad, dpad, accent, Color(0xFF16102B), input.up, testTag = "dpad_▲") { held ->
                        input = input.copy(up = held)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        ArcadeHoldButton("◀", null, dpad, dpad, accent, Color(0xFF16102B), input.left, testTag = "dpad_◀") { held ->
                            input = input.copy(left = held)
                        }
                        ArcadeHoldButton("▼", null, dpad, dpad, accent, Color(0xFF16102B), input.down, testTag = "dpad_▼") { held ->
                            input = input.copy(down = held)
                        }
                        ArcadeHoldButton("▶", null, dpad, dpad, accent, Color(0xFF16102B), input.right, testTag = "dpad_▶") { held ->
                            input = input.copy(right = held)
                        }
                    }
                }

                ArcadeHoldButton("BOOST", "BURST", boostSize, boostSize, neonMagenta, Color(0xFF2B0F30), input.boost, testTag = "arcade_spire_boost") { held ->
                    input = input.copy(boost = held)
                }
            }
        }
    )
}

@Composable
private fun SpireViewportCanvas(
    snapshot: SpireInfiltratorSnapshot,
    backdrop: ImageBitmap?,
    reducedFlashes: Boolean,
    modifier: Modifier
) {
    val gridFloor = Color(0xFF070512)
    val wallFill = Color(0xE0130E2B)
    val wallEdge = Color(0xFF3A78C9)
    val dataGold = Color(0xFFFFD54F)
    val neonMagenta = Color(0xFFFF3399)
    val neonCyan = Color(0xFF5CEBFF)

    Canvas(modifier.clipToBounds().background(gridFloor)) {
        val sx = size.width / (SpireInfiltratorEngine.COLS * SpireInfiltratorEngine.TILE_SIZE + 20f)
        val sy = size.height / (SpireInfiltratorEngine.ROWS * SpireInfiltratorEngine.TILE_SIZE + 40f)
        val unit = min(sx, sy)

        backdrop?.let { bg ->
            drawImage(
                image = bg,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(bg.width, bg.height),
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                alpha = 0.58f,
                filterQuality = FilterQuality.Medium
            )
            drawRect(gridFloor.copy(alpha = 0.36f))
        }

        // Connected Circuit Maze Walls + Crisp Diamond Data Nodes
        for (r in 0 until SpireInfiltratorEngine.ROWS) {
            for (c in 0 until SpireInfiltratorEngine.COLS) {
                val tileX = (c * SpireInfiltratorEngine.TILE_SIZE + SpireInfiltratorEngine.OFFSET_X) * sx
                val tileY = (r * SpireInfiltratorEngine.TILE_SIZE + SpireInfiltratorEngine.OFFSET_Y) * sy
                val tileW = SpireInfiltratorEngine.TILE_SIZE * sx
                val tileH = SpireInfiltratorEngine.TILE_SIZE * sy
                val char = snapshot.grid.getOrNull(r)?.getOrNull(c) ?: ' '

                when (char) {
                    '#' -> {
                        drawRect(wallFill, topLeft = Offset(tileX, tileY), size = Size(tileW + 0.5f, tileH + 0.5f))
                        // Only draw exposed outer wall edges so adjacent walls fuse into clean circuit corridors!
                        val upWall = snapshot.grid.getOrNull(r - 1)?.getOrNull(c) == '#'
                        val downWall = snapshot.grid.getOrNull(r + 1)?.getOrNull(c) == '#'
                        val leftWall = snapshot.grid.getOrNull(r)?.getOrNull(c - 1) == '#'
                        val rightWall = snapshot.grid.getOrNull(r)?.getOrNull(c + 1) == '#'
                        if (!upWall) drawLine(wallEdge, Offset(tileX, tileY + 1f), Offset(tileX + tileW, tileY + 1f), 1.6f)
                        if (!downWall) drawLine(wallEdge, Offset(tileX, tileY + tileH - 1f), Offset(tileX + tileW, tileY + tileH - 1f), 1.6f)
                        if (!leftWall) drawLine(wallEdge, Offset(tileX + 1f, tileY), Offset(tileX + 1f, tileY + tileH), 1.6f)
                        if (!rightWall) drawLine(wallEdge, Offset(tileX + tileW - 1f, tileY), Offset(tileX + tileW - 1f, tileY + tileH), 1.6f)
                    }
                    '.' -> {
                        val cx = tileX + tileW * 0.5f
                        val cy = tileY + tileH * 0.5f
                        val dr = 2.6f * unit
                        drawCircle(dataGold.copy(alpha = 0.25f), radius = dr * 1.6f, center = Offset(cx, cy))
                        drawCircle(dataGold, radius = dr, center = Offset(cx, cy))
                    }
                    'O' -> {
                        val cx = tileX + tileW * 0.5f
                        val cy = tileY + tileH * 0.5f
                        val pulse = (4.8f + if (reducedFlashes) 0f else sin(snapshot.elapsedSeconds * 9f) * 1.3f) * unit
                        drawCircle(neonMagenta.copy(alpha = 0.35f), radius = pulse * 1.5f, center = Offset(cx, cy))
                        drawCircle(neonMagenta, radius = pulse, center = Offset(cx, cy))
                        drawCircle(Color.White, radius = 2.1f * unit, center = Offset(cx, cy))
                    }
                }
            }
        }

        // Row 7 Warp Tunnel Guide Arrows
        val tunnelY = (SpireInfiltratorEngine.TUNNEL_ROW * SpireInfiltratorEngine.TILE_SIZE + SpireInfiltratorEngine.OFFSET_Y + 10f) * sy
        drawLine(neonCyan.copy(alpha = 0.45f), Offset(4f * sx, tunnelY), Offset(14f * sx, tunnelY), 1.5f)
        drawLine(neonCyan.copy(alpha = 0.45f), Offset(size.width - 14f * sx, tunnelY), Offset(size.width - 4f * sx, tunnelY), 1.5f)

        // Sentinels (with reboot shield ring when respawning at (7, 7))
        snapshot.sentinels.forEach { s ->
            if (s.rebootShieldSeconds > 0f) {
                val blink = reducedFlashes || ((snapshot.elapsedSeconds * 12f).toInt() % 2 == 0)
                if (blink) {
                    drawSpireSentinel(s, sx, sy, snapshot.overclockSeconds)
                    drawCircle(
                        color = Color.White.copy(alpha = 0.55f),
                        radius = 10f * unit,
                        center = Offset(s.pixelX * sx, s.pixelY * sy),
                        style = Stroke(1.2f)
                    )
                }
            } else {
                drawSpireSentinel(s, sx, sy, snapshot.overclockSeconds)
            }
        }

        // Player Cyber-Diamond Intrusion Packet (scaled by min(sx, sy) so it NEVER overflows corridors!)
        val px = snapshot.playerPixelX * sx
        val py = snapshot.playerPixelY * sy
        val pr = 7.5f * unit

        if (snapshot.playerDir != InfiltratorDir.NONE) {
            val steps = if (snapshot.isBoosting) 3 else 1
            for (t in 1..steps) {
                val tx = px - snapshot.playerDir.dx * (t * 6.5f) * sx
                val ty = py - snapshot.playerDir.dy * (t * 6.5f) * sy
                val trailColor = if (snapshot.isBoosting) neonMagenta else neonCyan
                drawCircle(trailColor.copy(alpha = 0.42f / t), radius = pr * (0.65f / t), center = Offset(tx, ty))
            }
        }

        val headingDeg = when (snapshot.playerDir) {
            InfiltratorDir.RIGHT -> 90f
            InfiltratorDir.DOWN -> 180f
            InfiltratorDir.LEFT -> 270f
            else -> 0f
        }
        rotate(degrees = headingDeg, pivot = Offset(px, py)) {
            val diamond = Path().apply {
                moveTo(px, py - pr * 1.18f)
                lineTo(px + pr * 0.92f, py + pr * 0.15f)
                lineTo(px, py + pr * 0.95f)
                lineTo(px - pr * 0.92f, py + pr * 0.15f)
                close()
            }
            drawCircle(neonCyan.copy(alpha = 0.24f), radius = pr * 1.45f, center = Offset(px, py))
            drawPath(diamond, if (snapshot.isBoosting) neonMagenta else neonCyan)
            drawPath(diamond, Color.White, style = Stroke(1.3f))
            drawCircle(Color.White, radius = pr * 0.30f, center = Offset(px, py - pr * 0.1f))
        }

        drawArcadeCrtOverlay(reducedFlashes)
    }
}
