package com.example.starborn.ui.fishing

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.domain.fishing.FishingFightPhase
import com.example.starborn.domain.fishing.motionDescription
import com.example.starborn.domain.model.itemIconAssetPath
import com.example.starborn.feature.fishing.viewmodel.*
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

val FishingInk = Color(0xFF081B25)
val FishingGold = Color(0xFFF2CF85)
val FishingMist = Color(0xFFEAF6F8)
val FishingCoral = Color(0xFFFFA38D)
val FishingButtonSurface = Color(0xFF1B4B5A)
val FishingButtonHighlight = Color(0xFF266272)

@Composable
fun FishingTheme(content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme.copy(
        background = FishingInk,
        surface = FishingInk,
        surfaceVariant = Color(0xFF15313B),
        onSurface = FishingMist,
        onSurfaceVariant = Color(0xFFBAD3D8),
        primary = FishingButtonHighlight,
        onPrimary = FishingMist,
        primaryContainer = Color(0xFF183B47),
        onPrimaryContainer = FishingMist,
        secondary = Color(0xFF8ED9D3),
        onSecondary = FishingMist,
        tertiary = FishingGold,
        onTertiary = FishingMist,
        error = FishingCoral,
        onError = FishingMist,
        outline = Color(0xFF66858D)
    )
    MaterialTheme(colorScheme = colors, content = content)
}

data class FishingWaterBiomeStyle(
    val horizonGlow: Color,
    val shallowWater: Color,
    val midWater: Color,
    val deepWater: Color,
    val causticTint: Color,
    val bankColor: Color,
    val bankRimTint: Color,
    val moteColor: Color,
    val fishCoreTint: Color,
    val fishFinTint: Color
)

fun biomeStyleForZone(zoneId: String?): FishingWaterBiomeStyle = when (zoneId?.lowercase()) {
    "colony_pit_drain" -> FishingWaterBiomeStyle(
        horizonGlow = Color(0xFF3E2D1E),
        shallowWater = Color(0xFF212C31),
        midWater = Color(0xFF12191E),
        deepWater = Color(0xFF080D10),
        causticTint = Color(0xFFFFB74D),
        bankColor = Color(0xFF171E22),
        bankRimTint = Color(0xFFFFAB40),
        moteColor = Color(0xFFFFCC80),
        fishCoreTint = Color(0xFFCFE8E2),
        fishFinTint = Color(0xFF88B8B0)
    )
    "spire_runoff" -> FishingWaterBiomeStyle(
        horizonGlow = Color(0xFF2A1842),
        shallowWater = Color(0xFF18203C),
        midWater = Color(0xFF0E1326),
        deepWater = Color(0xFF060813),
        causticTint = Color(0xFFEA80FC),
        bankColor = Color(0xFF10152B),
        bankRimTint = Color(0xFF80D8FF),
        moteColor = Color(0xFFCE93D8),
        fishCoreTint = Color(0xFFD1C4E9),
        fishFinTint = Color(0xFF80D8FF)
    )
    "foundry_cooling_runoff" -> FishingWaterBiomeStyle(
        horizonGlow = Color(0xFF3D2219),
        shallowWater = Color(0xFF1E2D3A),
        midWater = Color(0xFF131B24),
        deepWater = Color(0xFF090D12),
        causticTint = Color(0xFFFF8A65),
        bankColor = Color(0xFF181F26),
        bankRimTint = Color(0xFFFF6E40),
        moteColor = Color(0xFFFFAB91),
        fishCoreTint = Color(0xFFDCEDC8),
        fishFinTint = Color(0xFF80CBC4)
    )
    "orbital_false_tide" -> FishingWaterBiomeStyle(
        horizonGlow = Color(0xFF1A4658),
        shallowWater = Color(0xFF13455C),
        midWater = Color(0xFF0B2B3B),
        deepWater = Color(0xFF05151E),
        causticTint = Color(0xFFFFE57F),
        bankColor = Color(0xFF0F2D3A),
        bankRimTint = Color(0xFF84FFFF),
        moteColor = Color(0xFFFFF59D),
        fishCoreTint = Color(0xFFE0F7FA),
        fishFinTint = Color(0xFF64FFDA)
    )
    "singularity_ether_well" -> FishingWaterBiomeStyle(
        horizonGlow = Color(0xFF2E1A52),
        shallowWater = Color(0xFF221442),
        midWater = Color(0xFF120926),
        deepWater = Color(0xFF070312),
        causticTint = Color(0xFFB388FF),
        bankColor = Color(0xFF160D2E),
        bankRimTint = Color(0xFFFFD54F),
        moteColor = Color(0xFFEA80FC),
        fishCoreTint = Color(0xFFEDE7F6),
        fishFinTint = Color(0xFFB388FF)
    )
    else -> FishingWaterBiomeStyle(
        // Starflower Retention Pond / Sector 9 Canopy Tide Pools default
        horizonGlow = Color(0xFF134852),
        shallowWater = Color(0xFF0E3942),
        midWater = Color(0xFF08232B),
        deepWater = Color(0xFF041217),
        causticTint = Color(0xFF64FFDA),
        bankColor = Color(0xFF0B282E),
        bankRimTint = Color(0xFF80CBC4),
        moteColor = Color(0xFFA7FFEB),
        fishCoreTint = Color(0xFFC8EFE6),
        fishFinTint = Color(0xFF7AD9C9)
    )
}

private data class RodVisualStyle(
    val grip: Color,
    val gripWrap: Color,
    val shaftStart: Color,
    val shaftEnd: Color,
    val ferrule: Color,
    val guide: Color,
    val tipGlow: Color,
    val reelBody: Color,
    val reelSpool: Color,
    val accentRing: Color? = null,
    val gemColor: Color? = null,
    val harmonicHalos: Boolean = false,
    val flexMultiplier: Float = 1.0f
)

private fun rodVisualStyleFor(rodId: String?): RodVisualStyle = when (rodId?.lowercase()) {
    "wooden_rod" -> RodVisualStyle(
        grip = Color(0xFF8B5228),
        gripWrap = Color(0xFF4B2B15),
        shaftStart = Color(0xFFB87034),
        shaftEnd = Color(0xFF7B441B),
        ferrule = Color(0xFFE0B44A),
        guide = Color(0xFFD6DEE6),
        tipGlow = Color(0xFFF2CF85),
        reelBody = Color(0xFF707C88),
        reelSpool = Color(0xFFBAC6D1),
        flexMultiplier = 1.32f
    )
    "fiberglass_rod" -> RodVisualStyle(
        grip = Color(0xFFD69F66),
        gripWrap = Color(0xFF333B42),
        shaftStart = Color(0xFFE5A42B),
        shaftEnd = Color(0xFFA86110),
        ferrule = Color(0xFF6B7782),
        guide = Color(0xFFBFCBD4),
        tipGlow = Color(0xFFFCD34D),
        reelBody = Color(0xFF47515A),
        reelSpool = Color(0xFFE6B64C),
        flexMultiplier = 1.12f
    )
    "reinforced_resin_rod" -> RodVisualStyle(
        grip = Color(0xFF5D3A24),
        gripWrap = Color(0xFF2D1C12),
        shaftStart = Color(0xFFD98A2B),
        shaftEnd = Color(0xFF8C4612),
        ferrule = Color(0xFFD4A243),
        guide = Color(0xFFD9A35F),
        tipGlow = Color(0xFFFFB020),
        reelBody = Color(0xFF4E4036),
        reelSpool = Color(0xFFEA7B21),
        accentRing = Color(0xFFD95B26),
        gemColor = Color(0xFFFFB81C),
        flexMultiplier = 0.96f
    )
    "carbon_rod" -> RodVisualStyle(
        grip = Color(0xFF1F242B),
        gripWrap = Color(0xFF111419),
        shaftStart = Color(0xFF36414F),
        shaftEnd = Color(0xFF181F28),
        ferrule = Color(0xFF2563EB),
        guide = Color(0xFF60A5FA),
        tipGlow = Color(0xFF38BDF8),
        reelBody = Color(0xFF253244),
        reelSpool = Color(0xFF2563EB),
        accentRing = Color(0xFF3B82F6),
        flexMultiplier = 0.84f
    )
    "harmonic_carbon_rod" -> RodVisualStyle(
        grip = Color(0xFF171E26),
        gripWrap = Color(0xFF0D1117),
        shaftStart = Color(0xFF24303D),
        shaftEnd = Color(0xFF10161E),
        ferrule = Color(0xFFE0B44A),
        guide = Color(0xFF67E8F9),
        tipGlow = Color(0xFF67E8F9),
        reelBody = Color(0xFF283440),
        reelSpool = Color(0xFF2DD4BF),
        accentRing = Color(0xFF38BDF8),
        harmonicHalos = true,
        flexMultiplier = 0.74f
    )
    else -> RodVisualStyle(
        grip = Color(0xFF6E472B),
        gripWrap = Color(0xFF3A2416),
        shaftStart = Color(0xFFD9B26A),
        shaftEnd = Color(0xFF8B6933),
        ferrule = Color(0xFFF2CF85),
        guide = Color(0xFFEAF6F8),
        tipGlow = Color(0xFF64FFDA),
        reelBody = Color(0xFF3F525C),
        reelSpool = Color(0xFFF2CF85),
        flexMultiplier = 1.0f
    )
}

private fun lureAccentColor(lureId: String?): Color = when (lureId?.lowercase()) {
    "bioluminescent_lure" -> Color(0xFF67E8F9)
    "six_water_lure" -> Color(0xFFFCD34D)
    "shiny_lure" -> Color(0xFFFFE57F)
    "mystery_lure" -> Color(0xFFC084FC)
    "harmonic_spool_lure" -> Color(0xFF5EEAD4)
    "salvage_lure" -> Color(0xFFFB923C)
    else -> FishingGold
}

private data class WaterTouchRipple(
    val normalizedPos: Offset,
    val isSparklePop: Boolean = false,
    val tint: Color = Color(0xFF67E8F9)
)

/**
 * Living multi-biome water viewport shared by Android portrait and Desktop fishing screens.
 * Driven deterministically from controller tick state with finite Animatables so
 * Compose UI tests never block on infinite transitions.
 */
@Composable
fun FishingWaterScene(
    state: FishingUiState,
    onHook: () -> Unit,
    modifier: Modifier = Modifier,
    showHeaderText: Boolean = true,
    showTelemetryFooter: Boolean = true,
    fishPainter: Painter? = null,
    waterBackdrop: Painter? = null,
    lurePainter: Painter? = null,
    fullBleed: Boolean = false,
    onTwitchLure: () -> Unit = {},
    onAmbientTap: () -> Unit = {}
) {
    val cue = fishingCue(state)
    val currentHook by rememberUpdatedState(onHook)
    val currentTwitch by rememberUpdatedState(onTwitchLure)
    val currentAmbientTap by rememberUpdatedState(onAmbientTap)
    val scope = rememberCoroutineScope()
    val threshold = with(LocalDensity.current) { 48.dp.toPx() }
    val biome = remember(state.currentZone?.id) { biomeStyleForZone(state.currentZone?.id) }
    val rodStyle = remember(state.selectedRod?.id) { rodVisualStyleFor(state.selectedRod?.id) }
    val lureGlow = remember(state.selectedLure?.id) { lureAccentColor(state.selectedLure?.id) }

    val rawProgress = state.reelState?.progress ?: 0f
    val progress by animateFloatAsState(rawProgress, tween(110), label = "fishDistance")
    val rawTension = (state.reelState?.tension ?: 0f).coerceIn(0f, 1f)
    val tension by animateFloatAsState(rawTension, tween(110), label = "lineTension")

    // Finite state-transition animations (never infinite, so Compose UI tests always settle!)
    val castAnim = remember { Animatable(1f) }
    val twitchAnim = remember { Animatable(0f) }
    val hookWhipAnim = remember { Animatable(0f) }
    val landingLeapAnim = remember { Animatable(1f) }
    val reelFidgetAnim = remember { Animatable(0f) }
    val toyRippleAnim = remember { Animatable(1f) }
    val minnowDartAnim = remember { Animatable(0f) }
    var lastTouchRipple by remember { mutableStateOf<WaterTouchRipple?>(null) }
    var startledMinnowIdx by remember { mutableIntStateOf(-1) }
    var prevState by remember { mutableStateOf(state.fishingState) }

    LaunchedEffect(state.fishingState) {
        val from = prevState
        prevState = state.fishingState
        when (state.fishingState) {
            FishingState.WAITING -> if (from == FishingState.SETUP || from == FishingState.RESULT) {
                castAnim.snapTo(0f)
                castAnim.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
            }
            FishingState.REELING -> if (from == FishingState.HOOKSET || from == FishingState.READY) {
                hookWhipAnim.snapTo(1f)
                hookWhipAnim.animateTo(0f, tween(420, easing = FastOutSlowInEasing))
            }
            FishingState.RESULT -> {
                val caught = state.lastResult != com.example.starborn.domain.fishing.MinigameResult.FAIL &&
                    (state.lastCatchResult?.quantity ?: 0) > 0
                if (from == FishingState.REELING && caught) {
                    landingLeapAnim.snapTo(0f)
                    landingLeapAnim.animateTo(1f, tween(460, easing = FastOutSlowInEasing))
                } else {
                    landingLeapAnim.snapTo(1f)
                }
            }
            else -> Unit
        }
    }

    val twitchCount = state.waitingState?.twitchCount ?: 0
    LaunchedEffect(twitchCount) {
        if (twitchCount > 0) {
            twitchAnim.snapTo(1f)
            twitchAnim.animateTo(0f, tween(340, easing = FastOutSlowInEasing))
        }
    }

    // Deterministic elapsed time in seconds derived from active phase state, interpolated smoothly.
    val rawPhaseSeconds = when (state.fishingState) {
        FishingState.WAITING -> (state.waitingState?.elapsedMs ?: 0L) / 1000f
        FishingState.HOOKSET -> (2400L - (state.hookState?.timeRemainingMs ?: 2400L)).coerceAtLeast(0L) / 1000f
        FishingState.REELING, FishingState.READY -> {
            val explicit = state.reelState?.elapsedMs ?: 0L
            if (explicit > 0L) explicit / 1000f
            else (rawProgress * 12f + rawTension * 4f)
        }
        FishingState.RESULT -> 2.4f
        FishingState.SETUP -> 0.8f
    }
    val timeSec by animateFloatAsState(rawPhaseSeconds, tween(120), label = "waterTimeSec")

    val fighting = state.fishingState == FishingState.REELING || state.fishingState == FishingState.READY
    val phase = state.reelState?.phase ?: FishingFightPhase.CALM
    val surge = phase == FishingFightPhase.SURGE
    val warning = phase == FishingFightPhase.WARNING
    val pull = phase == FishingFightPhase.PULL
    val fightStyle = state.reelState?.behavior?.fightStyle ?: "gentle"
    val fishId = state.reelState?.fishItemId
    val motion = remember(fightStyle) { fishMotion(fightStyle) }

    val phaseCenter = when (phase) {
        FishingFightPhase.SURGE -> 0.36f
        FishingFightPhase.WARNING -> 0.43f
        FishingFightPhase.PULL -> 0.52f
        else -> 0.51f
    }
    val fishXFraction by animateFloatAsState(
        phaseCenter + sin(rawPhaseSeconds * motion.speed) * motion.weave * (if (surge) 1.6f else 1f),
        tween(120),
        label = "fishLateralX"
    )
    val kick by animateFloatAsState(if (surge) 1f else if (warning || pull) 0.5f else 0f, tween(120), label = "swimEffort")
    val fishPosition by remember(motion) {
        derivedStateOf {
            val swim = sin(timeSec * (motion.speed * 2f + 1.5f))
            Offset(
                fishXFraction,
                0.27f + progress * 0.46f + motion.depth * (1f - progress) + swim * motion.bob * (0.4f + kick)
            )
        }
    }
    var wakeSamples by remember(fishId, fighting) { mutableStateOf(emptyList<Offset>()) }
    LaunchedEffect(fishId, fighting, motion) {
        if (fighting && fishId != null) {
            // Sample the rendered path in water time, so the trail stays put when the fight is paused.
            snapshotFlow { (timeSec * 20f).toInt() }.collect {
                wakeSamples = wakeSamples.takeLast(6) + fishPosition
            }
        }
    }
    val paintedPool = state.currentZone?.id == "sector9_stream"

    val inSweetSpot = state.reelState?.inSweetSpot == true && state.reelState?.isReeling == true
    val lineColor = when {
        cue.urgent || tension >= 0.75f -> FishingCoral
        inSweetSpot -> Color(0xFFFFD86B)
        warning || tension >= 0.45f -> FishingGold
        fighting && state.reelState?.isReeling == true -> FishingGold
        else -> Color(0xFF8ED9D3)
    }

    Column(
        modifier = modifier.fillMaxSize().testTag("fishing-portrait-scene"),
        verticalArrangement = Arrangement.spacedBy(if (fullBleed) 0.dp else 8.dp)
    ) {
        if (showHeaderText) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (fullBleed) Modifier.padding(horizontal = 14.dp, vertical = 6.dp) else Modifier),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = cue.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (cue.urgent) FishingCoral else if (inSweetSpot) Color(0xFFFFE28A) else FishingGold
                        )
                        if (inSweetSpot) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = FishingGold.copy(alpha = 0.20f),
                                border = BorderStroke(1.dp, FishingGold.copy(alpha = 0.75f))
                            ) {
                                Text(
                                    text = "✦ SWEET SPOT",
                                    color = FishingGold,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        } else if (fighting && state.reelState?.perfectStrike == true && (state.reelState?.elapsedMs ?: Long.MAX_VALUE) < 1_800L) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0x3367E8F9),
                                border = BorderStroke(1.dp, Color(0xFF67E8F9))
                            ) {
                                Text(
                                    text = "⚡ PERFECT STRIKE!",
                                    color = Color(0xFF67E8F9),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = cue.instruction,
                        style = MaterialTheme.typography.bodyMedium,
                        color = FishingMist,
                        minLines = if (fighting) 2 else 1
                    )
                }
                if (fighting && state.reelState?.salvage != true) {
                    val stamina = (state.reelState?.staminaRemaining ?: 1f).coerceIn(0f, 1f)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xCC0D2630),
                        border = BorderStroke(1.dp, biome.causticTint.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "FISH STAMINA",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = FishingMist.copy(alpha = 0.78f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                repeat(5) { idx ->
                                    val thresholdPip = (idx + 1) / 5f
                                    val filled = stamina >= thresholdPip - 0.1f
                                    Box(
                                        modifier = Modifier
                                            .size(width = 10.dp, height = 5.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(
                                                if (filled) biome.causticTint else Color.White.copy(alpha = 0.16f)
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(
                    if (fullBleed) Modifier
                    else Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(biome.deepWater)
                        .border(
                            BorderStroke(
                                width = if (cue.urgent) 1.8.dp else 1.dp,
                                color = if (cue.urgent) FishingCoral.copy(alpha = 0.85f) else biome.bankRimTint.copy(alpha = 0.32f)
                            ),
                            RoundedCornerShape(18.dp)
                        )
                )
                .semantics { contentDescription = "Fishing water. ${cue.title}. ${cue.instruction}" }
                .pointerInput(state.fishingState, threshold) {
                    if (state.fishingState == FishingState.HOOKSET) {
                        var delta = Offset.Zero
                        detectDragGestures(
                            onDragStart = { delta = Offset.Zero },
                            onDragCancel = { delta = Offset.Zero },
                            onDragEnd = { if (isUpwardHookSwipe(delta.x, delta.y, threshold)) currentHook() },
                            onDrag = { change, amount -> delta += amount; change.consume() }
                        )
                    } else if (state.fishingState != FishingState.REELING) {
                        detectTapGestures { tapOffset ->
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            val nx = (tapOffset.x / w).coerceIn(0f, 1f)
                            val ny = (tapOffset.y / h).coerceIn(0f, 1f)

                            // 1. Fidget spin on the foreground rod reel in SETUP!
                            if (state.fishingState == FishingState.SETUP && nx >= 0.72f && ny >= 0.72f) {
                                currentAmbientTap()
                                scope.launch {
                                    reelFidgetAnim.snapTo(0f)
                                    reelFidgetAnim.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
                                }
                                return@detectTapGestures
                            }

                            // 2. Check if tapping a curious ambient shallow minnow
                            if (state.fishingState == FishingState.SETUP || state.fishingState == FishingState.WAITING) {
                                val minnowSlots = listOf(
                                    Offset(0.24f, 0.36f),
                                    Offset(0.66f, 0.28f),
                                    Offset(0.32f, 0.62f)
                                )
                                val hitMinnow = minnowSlots.indexOfFirst { slot ->
                                    hypot(nx - slot.x, ny - slot.y) <= 0.11f
                                }
                                if (hitMinnow >= 0) {
                                    startledMinnowIdx = hitMinnow
                                    scope.launch {
                                        minnowDartAnim.snapTo(0f)
                                        minnowDartAnim.animateTo(1f, tween(680, easing = FastOutSlowInEasing))
                                    }
                                }
                            }

                            // 3. Check if popping a drifting glowing mote
                            val nearMote = (0 until 12).any { i ->
                                val mx = ((i * 73 + 19) % 88) / 100f + 0.06f
                                val my = ((i * 41 + 11) % 68) / 100f + 0.18f
                                hypot(nx - mx, ny - my) <= 0.08f
                            }
                            lastTouchRipple = WaterTouchRipple(
                                normalizedPos = Offset(nx, ny),
                                isSparklePop = nearMote,
                                tint = if (nearMote) FishingGold else biome.causticTint
                            )
                            scope.launch {
                                toyRippleAnim.snapTo(0f)
                                toyRippleAnim.animateTo(1f, tween(620, easing = FastOutSlowInEasing))
                            }
                            if (state.fishingState == FishingState.WAITING) {
                                currentTwitch()
                            } else {
                                currentAmbientTap()
                            }
                        }
                    }
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val minDim = min(w, h)

                // 1. Multi-stop perspective water depth gradient
                drawRect(
                    brush = Brush.verticalGradient(
                        0.00f to biome.horizonGlow,
                        0.16f to biome.shallowWater,
                        0.58f to biome.midWater,
                        1.00f to biome.deepWater
                    )
                )
                val backdropSize = waterBackdrop?.intrinsicSize
                if (waterBackdrop != null && backdropSize != null && backdropSize.isSpecified) {
                    val zoom = maxOf(w / backdropSize.width, h / backdropSize.height)
                    val waterSize = Size(backdropSize.width * zoom, backdropSize.height * zoom)
                    translate((w - waterSize.width) / 2f, (h - waterSize.height) / 2f) {
                        with(waterBackdrop) { draw(waterSize) }
                    }
                    drawRect(Brush.verticalGradient(listOf(FishingInk.copy(alpha = 0.12f), FishingInk.copy(alpha = 0.42f))))
                }

                // 2. Top shoreline ledge & bank reflection rim
                val bankPath = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(w, 0f)
                    lineTo(w, h * 0.13f)
                    quadraticTo(w * 0.68f, h * 0.17f, w * 0.34f, h * 0.12f)
                    quadraticTo(w * 0.14f, h * 0.09f, 0f, h * 0.14f)
                    close()
                }
                drawPath(bankPath, biome.bankColor.copy(alpha = if (waterBackdrop == null) 0.88f else 0.16f))
                drawPath(
                    bankPath,
                    biome.bankRimTint.copy(alpha = if (waterBackdrop == null) 0.35f else 0.17f),
                    style = Stroke(width = 1.5.dp.toPx())
                )

                // 3. Perspective caustic wave ribbons across the water basin
                repeat(9) { idx ->
                    val depthFrac = idx / 8f
                    // Perspective compression near top shoreline, wider in foreground
                    val yBase = h * (0.17f + depthFrac * depthFrac * 0.64f)
                    val wavePhase = timeSec * (0.9f + idx * 0.12f) + idx * 1.3f
                    val sway = sin(wavePhase) * w * 0.03f
                    val ribbonWidth = w * (0.36f + (idx % 3) * 0.16f)
                    val xStart = w * (0.06f + ((idx * 37) % 40) / 100f) + sway
                    val wavePath = Path().apply {
                        moveTo(xStart, yBase)
                        quadraticTo(
                            xStart + ribbonWidth * 0.5f,
                            yBase + sin(wavePhase + 1.1f) * (2f + depthFrac * 5f).dp.toPx(),
                            (xStart + ribbonWidth).coerceAtMost(w * 0.94f),
                            yBase
                        )
                    }
                    drawPath(
                        path = wavePath,
                        color = biome.causticTint.copy(alpha = (0.08f + (1f - depthFrac) * 0.10f) *
                            (if (waterBackdrop == null) 1f else 0.56f)),
                        style = Stroke(width = (1f + depthFrac * 1.4f).dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // 4. Drifting bioluminescent spore / bubble / drip motes
                repeat(12) { i ->
                    val seedX = ((i * 73 + 19) % 88) / 100f + 0.06f
                    val seedY = ((i * 41 + 11) % 68) / 100f + 0.18f
                    val driftX = sin(timeSec * 0.8f + i * 1.7f) * w * 0.018f
                    val driftY = cos(timeSec * 0.6f + i * 2.3f) * h * 0.015f
                    val moteCenter = Offset(w * seedX + driftX, h * seedY + driftY)
                    val moteR = (1.5f + (i % 3) * 1.1f).dp.toPx()
                    drawCircle(biome.moteColor.copy(alpha = 0.08f), radius = moteR * 3.2f, center = moteCenter)
                    drawCircle(biome.moteColor.copy(alpha = 0.34f), radius = moteR, center = moteCenter)
                }

                // 4b. Curious ambient minnows in the shallows (tap to startle!)
                if (state.fishingState == FishingState.SETUP || state.fishingState == FishingState.WAITING) {
                    val minnowSlots = listOf(
                        Offset(0.24f, 0.36f),
                        Offset(0.66f, 0.28f),
                        Offset(0.32f, 0.62f)
                    )
                    minnowSlots.forEachIndexed { idx, slot ->
                        val isStartled = idx == startledMinnowIdx && minnowDartAnim.value < 1f
                        val dart = if (isStartled) minnowDartAnim.value else 0f
                        val dirX = if (idx % 2 == 0) -1f else 1f
                        val mx = w * (slot.x + dirX * dart * 0.28f) + sin(timeSec * (1.2f + idx * 0.35f) + idx) * 7.dp.toPx()
                        val my = h * (slot.y - dart * 0.08f) + cos(timeSec * 0.9f + idx * 2f) * 4.dp.toPx()
                        val mAlpha = (0.36f * (1f - dart * 0.85f)).coerceAtLeast(0f)
                        if (mAlpha > 0.02f) {
                            if (isStartled) {
                                drawLine(
                                    color = biome.causticTint.copy(alpha = mAlpha * 1.4f),
                                    start = Offset(mx - dirX * 18.dp.toPx(), my + 4.dp.toPx()),
                                    end = Offset(mx, my),
                                    strokeWidth = 2.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                            drawSubsurfaceFishSilhouette(
                                center = Offset(mx, my),
                                scale = 0.42f,
                                minDim = minDim,
                                fightStyle = "dart",
                                tailSwing = sin(timeSec * (if (isStartled) 18f else 4f) + idx),
                                bodyColor = biome.fishCoreTint.copy(alpha = mAlpha),
                                finColor = biome.causticTint.copy(alpha = mAlpha * 0.7f),
                                nodeColor = biome.moteColor.copy(alpha = mAlpha),
                                facingLeft = dirX < 0f
                            )
                        }
                    }
                }

                // 4c. Tactile water touch ripple / mote sparkle burst
                val ripple = lastTouchRipple
                val rt = toyRippleAnim.value
                if (ripple != null && rt < 1f) {
                    val center = Offset(w * ripple.normalizedPos.x, h * ripple.normalizedPos.y)
                    val fade = (1f - rt).coerceIn(0f, 1f)
                    val r1 = (8f + rt * 44f).dp.toPx()
                    val r2 = (4f + rt * 28f).dp.toPx()
                    drawOval(
                        color = ripple.tint.copy(alpha = 0.65f * fade),
                        topLeft = center - Offset(r1, r1 * 0.42f),
                        size = Size(r1 * 2f, r1 * 0.84f),
                        style = Stroke(width = 1.8.dp.toPx())
                    )
                    drawOval(
                        color = FishingMist.copy(alpha = 0.45f * fade),
                        topLeft = center - Offset(r2, r2 * 0.42f),
                        size = Size(r2 * 2f, r2 * 0.84f),
                        style = Stroke(width = 1.1.dp.toPx())
                    )
                    if (ripple.isSparklePop) {
                        repeat(6) { s ->
                            val angle = (s * 60f * PI / 180.0).toFloat() + rt * 0.8f
                            val dist = (6f + rt * 26f).dp.toPx()
                            val pt = center + Offset(cos(angle) * dist, sin(angle) * dist - rt * 10.dp.toPx())
                            drawCircle(
                                color = FishingGold.copy(alpha = fade),
                                radius = (2.8f * fade).dp.toPx(),
                                center = pt
                            )
                        }
                    }
                }

                // 5. Foreground shallows & landing net zone arc at bottom
                drawOval(
                    color = biome.bankColor.copy(alpha = if (waterBackdrop == null) 0.92f else 0.20f),
                    topLeft = Offset(-w * 0.18f, h * 0.82f),
                    size = Size(w * 1.36f, h * 0.42f)
                )
                if (fighting) {
                    // Subtle landing zone guide arc at y ~ 0.74h (where progress == 1.0 lands)
                    drawArc(
                        color = biome.causticTint.copy(alpha = if (progress >= 0.78f) 0.55f else 0.22f),
                        startAngle = 200f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(w * 0.18f, h * 0.70f),
                        size = Size(w * 0.64f, h * 0.16f),
                        style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
                    )
                }

                // Determine focal point (bobber or hooked fish)
                val waitRemainingMs = (state.waitingState?.targetMs ?: 3000L) - (state.waitingState?.elapsedMs ?: 0L)
                val isNibbleWindow = state.fishingState == FishingState.WAITING && waitRemainingMs in 1..1500
                val nibblePulse = if (isNibbleWindow) sin(timeSec * 10.5f).coerceAtLeast(0f) else 0f

                val fishSize = (w * 0.34f).coerceIn(76.dp.toPx(), 156.dp.toPx()).coerceAtMost(h * 0.86f)
                val swim = sin(timeSec * (motion.speed * 2f + 1.5f))
                val fishPos = Offset(w * fishPosition.x, h * fishPosition.y)
                val depth = ((1f - progress) * 0.56f + motion.depth * 1.5f - swim * motion.bob * 2f - kick * 0.08f)
                    .coerceIn(0f, 1f)
                val mouth = fishMouth(fishId)
                // Source art faces left. Mirror it toward Nova and let the tail move around the hook.
                val hookPos = fishPos + Offset((0.5f - mouth.x) * fishSize, (mouth.y - 0.5f) * fishSize)
                val castProgress = if (state.fishingState == FishingState.WAITING) castAnim.value else 1f
                val twitchPulse = twitchAnim.value
                val hookWhip = hookWhipAnim.value
                val baseFloatTarget = Offset(
                    x = w * 0.48f + sin(timeSec * 1.6f) * 3.dp.toPx(),
                    y = h * 0.40f + cos(timeSec * 2.1f) * 2.dp.toPx() + nibblePulse * 6.dp.toPx() - twitchPulse * 9.dp.toPx()
                )
                val rodFlexX = when {
                    fighting -> (tension * 0.16f + (if (surge) 0.045f else 0f)) * rodStyle.flexMultiplier
                    state.fishingState == FishingState.HOOKSET -> 0.09f * rodStyle.flexMultiplier
                    state.fishingState == FishingState.WAITING && castProgress < 0.35f -> -0.10f * (castProgress / 0.35f)
                    state.fishingState == FishingState.WAITING && castProgress < 0.72f -> 0.12f * ((castProgress - 0.35f) / 0.37f)
                    else -> 0.02f + twitchPulse * 0.05f
                }
                val rodFlexY = when {
                    fighting -> (tension * 0.08f) * rodStyle.flexMultiplier - hookWhip * 0.14f
                    state.fishingState == FishingState.HOOKSET -> 0.04f
                    else -> -twitchPulse * 0.045f
                }
                val surgeJitterX = if (fighting && (surge || tension >= 0.74f)) sin(timeSec * 42f) * 2.5.dp.toPx() else 0f
                val rodBase = Offset(w * 0.94f, h * 1.02f)
                val rodMid = Offset(w * (0.77f - rodFlexX * 0.45f) + surgeJitterX * 0.5f, h * (0.80f + rodFlexY * 0.4f))
                val rodTip = Offset(w * (0.66f - rodFlexX) + surgeJitterX, h * (0.64f + rodFlexY))

                val floatPos = when (state.fishingState) {
                    FishingState.REELING, FishingState.READY -> if (fishPainter != null) hookPos else fishPos
                    FishingState.HOOKSET -> Offset(w * 0.48f, h * 0.42f + 8.dp.toPx())
                    FishingState.WAITING -> if (castProgress < 0.36f) {
                        rodTip + Offset(0f, 10.dp.toPx())
                    } else if (castProgress < 1f) {
                        val f = ((castProgress - 0.36f) / 0.64f).coerceIn(0f, 1f)
                        Offset(
                            x = rodTip.x + (baseFloatTarget.x - rodTip.x) * f,
                            y = rodTip.y + (baseFloatTarget.y - rodTip.y) * f - sin(f * PI.toFloat()) * h * 0.18f
                        )
                    } else {
                        baseFloatTarget
                    }
                    else -> Offset(w * 0.52f, h * 0.44f)
                }

                // Subsurface glow under focal point
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            (if (warning || surge) FishingCoral else biome.causticTint)
                                .copy(alpha = if (fighting && !warning && !surge) 0.08f else 0.20f),
                            Color.Transparent
                        ),
                        center = if (fighting) fishPos else floatPos,
                        radius = minDim * 0.28f
                    ),
                    radius = minDim * 0.28f,
                    center = if (fighting) fishPos else floatPos
                )

                // 6. Subsurface circling shadow during WAITING nibble window
                if (state.fishingState == FishingState.WAITING && waitRemainingMs <= 1800L) {
                    val approach = (1f - (waitRemainingMs / 1800f).coerceIn(0f, 1f))
                    val angle = timeSec * 2.2f
                    val shadowOffset = Offset(
                        x = floatPos.x - cos(angle) * (28f * (1f - approach * 0.55f)).dp.toPx(),
                        y = floatPos.y + 12.dp.toPx() + sin(angle) * 8.dp.toPx()
                    )
                    drawSubsurfaceFishSilhouette(
                        center = shadowOffset,
                        scale = 0.72f,
                        minDim = minDim,
                        fightStyle = "gentle",
                        tailSwing = sin(timeSec * 5f),
                        bodyColor = Color(0xFF030D12).copy(alpha = 0.45f + approach * 0.30f),
                        finColor = biome.causticTint.copy(alpha = 0.18f),
                        nodeColor = biome.causticTint.copy(alpha = 0.25f * approach),
                        facingLeft = sin(angle) < 0f
                    )
                }

                // 7. Ripple Rings around float / fish
                val ringCount = when {
                    fighting && fishPainter != null -> 0
                    surge || state.fishingState == FishingState.HOOKSET -> 4
                    else -> 3
                }
                for (ring in 1..ringCount) {
                    val animExpand = ((timeSec * (if (surge) 2.4f else 1.1f) + ring * 0.33f) % 1f)
                    val baseR = when {
                        state.fishingState == FishingState.HOOKSET -> (10f + ring * 13f).dp.toPx()
                        surge -> (10f + ring * 14f + animExpand * 8f).dp.toPx()
                        isNibbleWindow -> (7f + ring * 9f + nibblePulse * 6f).dp.toPx()
                        else -> (6f + ring * 7f).dp.toPx()
                    }
                    val ringAlpha = ((0.34f / ring) * (1f - animExpand * 0.35f)).coerceIn(0.05f, 0.45f)
                    drawOval(
                        color = lineColor.copy(alpha = ringAlpha),
                        topLeft = floatPos - Offset(baseR, baseR * 0.34f),
                        size = Size(baseR * 2f, baseR * 0.68f),
                        style = Stroke(width = (if (ring == 1 && (surge || warning)) 1.8f else 1.1f).dp.toPx())
                    )
                }

                // 8. Active Fight: Subsurface Fish / Salvage + Coral Warning Telegraph Ring
                if (fighting) {
                    val fishScale = 0.78f + progress * 0.36f
                    val r = minDim * 0.058f * fishScale

                    // Coral Warning / Surge Telegraph Ring (borrowed from Combat TelegraphFxUi)
                    if (warning || surge) {
                        val pulseR = r * (if (surge) 2.6f else 2.2f)
                        drawOval(
                            color = FishingCoral.copy(alpha = if (surge) 0.55f else 0.42f),
                            topLeft = fishPos - Offset(pulseR, pulseR * 0.52f),
                            size = Size(pulseR * 2f, pulseR * 1.04f),
                            style = Stroke(
                                width = 2.2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 8f))
                            )
                        )
                    }

                    if (fishPainter != null) {
                        drawFishWake(wakeSamples, fishPos, fishSize, biome.causticTint, depth, kick)
                    }

                    if (state.reelState?.salvage == true) {
                        // Submerged metallic salvage canister with glint & air bubbles
                        drawRoundRect(
                            color = Color(0xFF2B3E47),
                            topLeft = fishPos - Offset(r * 1.2f, r * 0.85f),
                            size = Size(r * 2.4f, r * 1.7f),
                            cornerRadius = CornerRadius(4.dp.toPx())
                        )
                        drawRoundRect(
                            color = FishingGold,
                            topLeft = fishPos - Offset(r * 1.2f, r * 0.85f),
                            size = Size(r * 2.4f, r * 1.7f),
                            cornerRadius = CornerRadius(4.dp.toPx()),
                            style = Stroke(width = 2.dp.toPx())
                        )
                        drawLine(
                            color = biome.causticTint,
                            start = fishPos - Offset(r * 0.7f, 0f),
                            end = fishPos + Offset(r * 0.7f, 0f),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    } else if (fishPainter == null) {
                        val tailFreq = when {
                            surge -> 11f
                            warning || pull -> 7.5f
                            else -> 4.2f
                        }
                        val tailSwing = sin(timeSec * tailFreq)
                        drawSubsurfaceFishSilhouette(
                            center = fishPos,
                            scale = fishScale,
                            minDim = minDim,
                            fightStyle = fightStyle,
                            tailSwing = tailSwing,
                            bodyColor = if (warning || surge) Color(0xFFFFD0C2) else biome.fishCoreTint,
                            finColor = if (warning || surge) FishingCoral else biome.fishFinTint,
                            nodeColor = if (warning || surge) FishingCoral else biome.causticTint,
                            facingLeft = false
                        )
                    }
                } else {
                    // 9. Resonant Chime Bobber & Hookset Strike Ring
                    if (state.fishingState == FishingState.HOOKSET) {
                        val remainingFrac = ((state.hookState?.timeRemainingMs ?: 2400L) / 2400f).coerceIn(0.15f, 1f)
                        val strikeRingR = (16f + remainingFrac * 28f).dp.toPx()
                        // Contracting gold-coral strike ring
                        drawCircle(
                            color = FishingGold.copy(alpha = 0.88f),
                            radius = strikeRingR,
                            center = floatPos,
                            style = Stroke(width = 2.8.dp.toPx())
                        )
                        drawCircle(
                            color = FishingCoral.copy(alpha = 0.45f),
                            radius = strikeRingR * 0.65f,
                            center = floatPos,
                            style = Stroke(width = 1.6.dp.toPx())
                        )
                        // Upward swipe chevron trail above strike point
                        for (c in 0..2) {
                            val cy = floatPos.y - (18f + c * 13f).dp.toPx()
                            val chevAlpha = 0.95f - c * 0.22f
                            drawLine(
                                color = FishingGold.copy(alpha = chevAlpha),
                                start = Offset(floatPos.x - 9.dp.toPx(), cy + 7.dp.toPx()),
                                end = Offset(floatPos.x, cy),
                                strokeWidth = 2.8.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = FishingGold.copy(alpha = chevAlpha),
                                start = Offset(floatPos.x + 9.dp.toPx(), cy + 7.dp.toPx()),
                                end = Offset(floatPos.x, cy),
                                strokeWidth = 2.8.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    // Equipped Lure Sprite bobbing in the water (falls back to Chime Float)
                    val submergedShift = if (state.fishingState == FishingState.HOOKSET) 5.dp.toPx() else 0f
                    val bobberCenter = floatPos + Offset(0f, submergedShift)
                    if (state.fishingState != FishingState.SETUP && state.fishingState != FishingState.RESULT) {
                        // Lure water glow halo
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(lureGlow.copy(alpha = 0.40f), Color.Transparent),
                                center = bobberCenter,
                                radius = 22.dp.toPx()
                            ),
                            radius = 22.dp.toPx(),
                            center = bobberCenter
                        )
                        if (lurePainter != null) {
                            val lureSize = 34.dp.toPx()
                            val bobAngle = sin(timeSec * 2.6f) * 8f - twitchPulse * 18f
                            rotate(bobAngle, pivot = bobberCenter) {
                                translate(bobberCenter.x - lureSize / 2f, bobberCenter.y - lureSize / 2f) {
                                    with(lurePainter) {
                                        draw(Size(lureSize, lureSize), alpha = if (state.fishingState == FishingState.HOOKSET) 0.78f else 0.96f)
                                    }
                                }
                            }
                        } else {
                            drawLine(
                                color = lureGlow.copy(alpha = 0.55f),
                                start = bobberCenter,
                                end = bobberCenter + Offset(0f, 10.dp.toPx()),
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            drawOval(
                                color = FishingInk,
                                topLeft = bobberCenter - Offset(5.5.dp.toPx(), 7.dp.toPx()),
                                size = Size(11.dp.toPx(), 14.dp.toPx())
                            )
                            drawOval(
                                color = if (state.fishingState == FishingState.HOOKSET) FishingCoral else lureGlow,
                                topLeft = bobberCenter - Offset(4.5.dp.toPx(), 6.dp.toPx()),
                                size = Size(9.dp.toPx(), 12.dp.toPx())
                            )
                            drawLine(
                                color = FishingMist,
                                start = bobberCenter - Offset(0f, 6.dp.toPx()),
                                end = bobberCenter - Offset(0f, 14.dp.toPx()),
                                strokeWidth = 1.8.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            drawCircle(
                                color = biome.causticTint,
                                radius = 2.6.dp.toPx(),
                                center = bobberCenter - Offset(0f, 15.dp.toPx())
                            )
                        }
                    }

                    // Landing Leap splash arc when entering RESULT after a successful catch
                    val leapT = landingLeapAnim.value
                    if (state.fishingState == FishingState.RESULT && leapT < 1f) {
                        val leapCenter = Offset(w * 0.5f, h * 0.58f - sin(leapT * PI.toFloat()) * h * 0.24f)
                        val splashFade = (1f - leapT).coerceIn(0f, 1f)
                        repeat(8) { idx ->
                            val a = -PI.toFloat() * (0.12f + idx * 0.11f)
                            val dist = (14f + leapT * 52f).dp.toPx()
                            val pt = Offset(w * 0.5f + cos(a) * dist, h * 0.58f + sin(a) * dist)
                            drawCircle(
                                color = FishingMist.copy(alpha = 0.78f * splashFade),
                                radius = (3.2f * splashFade).dp.toPx(),
                                center = pt
                            )
                        }
                        if (fishPainter != null) {
                            val leapSize = 96.dp.toPx()
                            rotate(-22f + leapT * 44f, pivot = leapCenter) {
                                translate(leapCenter.x - leapSize / 2f, leapCenter.y - leapSize / 2f) {
                                    with(fishPainter) { draw(Size(leapSize, leapSize), alpha = splashFade) }
                                }
                            }
                        }
                    }
                }

                // 10. Dynamic Tension Line (drawn when line is cast out)
                if (state.fishingState != FishingState.SETUP && state.fishingState != FishingState.RESULT) {
                    val linePath = Path().apply {
                        moveTo(rodTip.x, rodTip.y)
                        if (fighting && (tension >= 0.68f || surge || warning)) {
                            val segments = 12
                            for (s in 1..segments) {
                                val t = s / segments.toFloat()
                                val bx = rodTip.x + (floatPos.x - rodTip.x) * t
                                val by = rodTip.y + (floatPos.y - rodTip.y) * t
                                val jitterAmp = if (surge || tension >= 0.75f) 3.5.dp.toPx() else 1.8.dp.toPx()
                                val jitter = sin(t * PI.toFloat() * 4f + timeSec * 30f) * jitterAmp * sin(t * PI.toFloat())
                                lineTo(bx + jitter, by - jitter * 0.5f)
                            }
                        } else {
                            val sag = if (castProgress < 1f) -h * 0.04f else (1f - tension) * h * 0.11f
                            quadraticTo(
                                (rodTip.x + floatPos.x) * 0.5f - w * 0.06f,
                                (rodTip.y + floatPos.y) * 0.5f + sag,
                                floatPos.x,
                                floatPos.y
                            )
                        }
                    }
                    drawPath(
                        path = linePath,
                        color = lineColor.copy(alpha = if (inSweetSpot) 0.44f else 0.28f),
                        style = Stroke(width = (3.5f + tension * 2f).dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawPath(
                        path = linePath,
                        color = lineColor,
                        style = Stroke(width = (1.5f + tension * 1.1f).dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                if (fighting && fishPainter != null) {
                    val pitch = swim * (3f + kick * motion.pitch)
                    val flank = 0.97f + swim * (0.035f + kick * 0.05f)
                    if (fightStyle == "ether" && surge) {
                        drawHookedFish(fishPainter, fishPos + Offset(-14.dp.toPx(), 6.dp.toPx()),
                            fishSize, hookPos + Offset(-14.dp.toPx(), 6.dp.toPx()), -pitch, flank, alpha = 0.28f)
                    }
                    drawHookedFish(
                        fishPainter, fishPos, fishSize, hookPos, pitch, flank,
                        lighting = fishWaterLight(fishSize, timeSec, fishPosition, depth, biome, paintedPool)
                    )
                    drawCircle(lineColor, radius = 1.8.dp.toPx(), center = hookPos)
                    if ((fightStyle == "surface" && (warning || surge)) || surge) {
                        for (i in 0..3) {
                            val drift = (timeSec * 2.1f + i * 0.24f) % 1f
                            val splash = fishPos + Offset(-fishSize * (0.22f + drift * 0.27f), -fishSize * (.08f + drift * .22f))
                            drawCircle(FishingMist.copy(alpha = (1f - drift) * .7f),
                                radius = (2.3f - drift).dp.toPx(), center = splash)
                        }
                    }
                }

                // 11. Articulated Icon-Matched Foreground Fishing Rod (with spinning reel!)
                val reelSpinRad = (progress * 720f + reelFidgetAnim.value * 720f) * PI.toFloat() / 180f
                drawArticulatedFishingRod(
                    style = rodStyle,
                    base = rodBase,
                    ctrl = rodMid,
                    tip = rodTip,
                    reelSpinRad = reelSpinRad,
                    timeSec = timeSec
                )
            }

            if (state.fishingState == FishingState.HOOKSET && state.hookState?.practiceHook == true) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = FishingInk.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, FishingGold.copy(alpha = 0.7f)),
                    modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp)
                ) {
                    Text(
                        text = "FIRST BITE · NO RUSH",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = FishingGold
                    )
                }
            }
        }

        if (showTelemetryFooter && state.fishingState == FishingState.REELING) {
            val mysteryLabel = if (state.reelState?.salvage == true) "Submerged Salvage"
            else "Unidentified Catch · ${state.reelState?.behavior.motionDescription()}"
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = mysteryLabel,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    color = FishingMist
                )
                Text(
                    text = if (tension >= .75f) "Tight — release" else if (tension >= .4f) "Line loading" else "Line relaxed",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = lineColor
                )
            }
            LinearProgressIndicator(
                progress = { tension },
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(999.dp)),
                color = lineColor,
                trackColor = Color(0xFF233B44)
            )
        }
    }
}

private fun quadBezierPoint(p0: Offset, p1: Offset, p2: Offset, u: Float): Offset {
    val inv = 1f - u
    return Offset(
        inv * inv * p0.x + 2f * inv * u * p1.x + u * u * p2.x,
        inv * inv * p0.y + 2f * inv * u * p1.y + u * u * p2.y
    )
}

private fun DrawScope.drawArticulatedFishingRod(
    style: RodVisualStyle,
    base: Offset,
    ctrl: Offset,
    tip: Offset,
    reelSpinRad: Float,
    timeSec: Float
) {
    // 1. Soft drop shadow beneath rod
    val shadowPath = Path().apply {
        moveTo(base.x + 5.dp.toPx(), base.y + 5.dp.toPx())
        quadraticTo(ctrl.x + 4.dp.toPx(), ctrl.y + 5.dp.toPx(), tip.x + 3.dp.toPx(), tip.y + 4.dp.toPx())
    }
    drawPath(shadowPath, Color.Black.copy(alpha = 0.45f), style = Stroke(width = 11.dp.toPx(), cap = StrokeCap.Round))

    // 2. Tapered multi-segment rod blank (grip -> butt -> slender flexing tip)
    val segments = 18
    for (i in 0 until segments) {
        val u0 = i / segments.toFloat()
        val u1 = (i + 1) / segments.toFloat()
        val p0 = quadBezierPoint(base, ctrl, tip, u0)
        val p1 = quadBezierPoint(base, ctrl, tip, u1)
        val strokeW = (10.dp.toPx()) * (1f - u0 * 0.74f)
        if (u0 < 0.25f) {
            drawLine(
                color = if (i % 2 == 0) style.grip else style.gripWrap,
                start = p0,
                end = p1,
                strokeWidth = strokeW + 2.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        } else {
            drawLine(
                brush = Brush.linearGradient(listOf(style.shaftStart, style.shaftEnd), start = p0, end = p1),
                start = p0,
                end = p1,
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
            // Subtle specular highlight along top edge
            drawLine(
                color = Color.White.copy(alpha = 0.26f),
                start = p0 - Offset(1.dp.toPx(), 1.dp.toPx()),
                end = p1 - Offset(1.dp.toPx(), 1.dp.toPx()),
                strokeWidth = (strokeW * 0.24f).coerceAtLeast(1.dp.toPx()),
                cap = StrokeCap.Round
            )
        }
    }

    // 3. Ferrule collar + optional glowing gem (Reinforced Resin Rod)
    val collar = quadBezierPoint(base, ctrl, tip, 0.26f)
    drawCircle(style.ferrule, radius = 6.dp.toPx(), center = collar)
    style.gemColor?.let { gem ->
        val gemPos = quadBezierPoint(base, ctrl, tip, 0.36f)
        drawCircle(
            brush = Brush.radialGradient(listOf(gem.copy(alpha = 0.55f), Color.Transparent), center = gemPos, radius = 9.dp.toPx()),
            radius = 9.dp.toPx(),
            center = gemPos
        )
        drawCircle(gem, radius = 3.8.dp.toPx(), center = gemPos)
    }

    // 4. Accent wraps or Floating Cyan Harmonic Halos (Harmonic Carbon Rod)
    style.accentRing?.let { ringColor ->
        val ringPositions = if (style.harmonicHalos) listOf(0.42f, 0.56f, 0.70f) else listOf(0.40f, 0.58f, 0.76f)
        ringPositions.forEachIndexed { idx, u ->
            val p = quadBezierPoint(base, ctrl, tip, u)
            if (style.harmonicHalos) {
                val pulse = 0.65f + 0.35f * sin(timeSec * 4.5f - idx * 1.1f)
                val r = (7.2f - idx * 1.0f).dp.toPx()
                drawCircle(ringColor.copy(alpha = 0.28f * pulse), radius = r + 3.dp.toPx(), center = p, style = Stroke(2.2.dp.toPx()))
                drawCircle(ringColor.copy(alpha = 0.92f * pulse), radius = r, center = p, style = Stroke(2.dp.toPx()))
            } else {
                drawCircle(ringColor.copy(alpha = 0.88f), radius = (4.5f - idx * 0.6f).dp.toPx(), center = p, style = Stroke(1.8.dp.toPx()))
            }
        }
    }

    // 5. Mounted Spinning Reel with live rotating handle
    val seat = quadBezierPoint(base, ctrl, tip, 0.20f)
    val reelCenter = seat + Offset(-12.dp.toPx(), 10.dp.toPx())
    drawLine(style.reelBody, start = seat, end = reelCenter, strokeWidth = 3.5.dp.toPx(), cap = StrokeCap.Round)
    drawCircle(style.reelBody, radius = 10.dp.toPx(), center = reelCenter)
    drawCircle(style.ferrule, radius = 10.dp.toPx(), center = reelCenter, style = Stroke(1.4.dp.toPx()))
    drawCircle(style.reelSpool, radius = 6.dp.toPx(), center = reelCenter)
    val handleEnd = reelCenter + Offset(cos(reelSpinRad) * 10.dp.toPx(), sin(reelSpinRad) * 10.dp.toPx())
    drawLine(FishingMist, start = reelCenter, end = handleEnd, strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
    drawCircle(style.ferrule, radius = 2.4.dp.toPx(), center = handleEnd)

    // 6. Metallic Guide Eyelets
    listOf(0.48f, 0.68f, 0.84f).forEachIndexed { idx, u ->
        val p = quadBezierPoint(base, ctrl, tip, u)
        drawCircle(
            color = style.guide,
            radius = (3.0f - idx * 0.45f).dp.toPx(),
            center = p + Offset(-3.dp.toPx(), -2.dp.toPx()),
            style = Stroke(1.4.dp.toPx())
        )
    }

    // 7. Glowing Tip Emitter
    val tipRadius = if (style.harmonicHalos) 13.dp.toPx() else 9.dp.toPx()
    drawCircle(
        brush = Brush.radialGradient(listOf(style.tipGlow.copy(alpha = 0.72f), Color.Transparent), center = tip, radius = tipRadius),
        radius = tipRadius,
        center = tip
    )
    drawCircle(Color.White, radius = 2.6.dp.toPx(), center = tip)
}

fun fishingFishSpritePath(itemId: String?): String? =
    if (itemId != null && itemId in dedicatedSwimMouths) "images/fishing/$itemId.webp"
    else itemIconAssetPath(itemId)

fun fishingWaterBackdropPath(zoneId: String?): String? =
    "images/fishing/canopy_basin.webp".takeIf { zoneId == "sector9_stream" }

private data class FishMotion(
    val weave: Float = 0.045f,
    val speed: Float = 2.1f,
    val depth: Float = 0f,
    val bob: Float = 0.017f,
    val pitch: Float = 8f
)

private fun fishMotion(style: String): FishMotion = when (style) {
    "bottom" -> FishMotion(0.035f, 1.5f, 0.16f, 0.012f, 5f)
    "surface" -> FishMotion(0.045f, 4.4f, -0.08f, 0.055f, 15f)
    "glass", "dart" -> FishMotion(0.066f, 5f, -0.02f, 0.025f, 10f)
    "heavy" -> FishMotion(0.040f, 1.15f, 0.12f, 0.015f, 5f)
    "sweep", "wave" -> FishMotion(0.115f, 1.9f, 0.025f, 0.025f, 9f)
    "drift" -> FishMotion(0.070f, 1.55f, 0.06f, 0.028f, 8f)
    "ether" -> FishMotion(0.080f, 2.6f, 0.03f, 0.035f, 12f)
    else -> FishMotion()
}

private fun fishMouth(itemId: String?): Offset = when (itemId) {
    "ironback_loach" -> Offset(.065f, .64f)
    "canopy_fanfin" -> Offset(.05f, .56f)
    "spire_glassfish" -> Offset(.054f, .52f)
    "copperback" -> Offset(.05f, .61f)
    "ring_sailfin" -> Offset(.052f, .62f)
    else -> dedicatedSwimMouths[itemId] ?: Offset(.055f, .52f)
}

private val dedicatedSwimMouths = mapOf(
    "raw_glowfish" to Offset(.058f, .58f),
    "resonance_carp" to Offset(.052f, .62f),
    "chime_minnow" to Offset(.05f, .55f),
    "stellarium_eel" to Offset(.055f, .52f),
    "frequency_tetra" to Offset(.05f, .51f),
    "void_ray" to Offset(.09f, .50f),
    "chronos_guppy" to Offset(.054f, .50f)
)

private fun DrawScope.drawHookedFish(
    painter: Painter,
    center: Offset,
    length: Float,
    hook: Offset,
    pitch: Float,
    flank: Float,
    alpha: Float = 1f,
    lighting: Brush? = null
) {
    rotate(pitch, pivot = hook) {
        scale(flank, 1f, pivot = hook) {
            scale(-1f, 1f, pivot = center) {
                translate(center.x - length * .5f, center.y - length * .5f) {
                    val spriteSize = Size(length, length)
                    if (lighting == null) {
                        with(painter) { draw(spriteSize, alpha = alpha) }
                    } else {
                        val canvas = drawContext.canvas
                        canvas.saveLayer(Rect(Offset.Zero, spriteSize), Paint())
                        try {
                            with(painter) { draw(spriteSize, alpha = alpha) }
                            drawRect(lighting, size = spriteSize, blendMode = BlendMode.SrcAtop)
                        } finally {
                            canvas.restore()
                        }
                    }
                }
            }
        }
    }
}

private fun fishWaterLight(
    length: Float,
    timeSec: Float,
    position: Offset,
    depth: Float,
    biome: FishingWaterBiomeStyle,
    paintedPool: Boolean
): Brush {
    val shade = biome.midWater.copy(alpha = if (paintedPool) 0.12f + depth * 0.42f else 0.08f + depth * 0.32f)
    val glint = biome.causticTint.copy(alpha = (0.24f - depth * 0.16f) * if (paintedPool) 1f else 0.7f)
    val lightCenter = 0.50f + sin(timeSec * 1.35f + position.x * 3f - position.y * 2f) * 0.24f
    return Brush.linearGradient(
        (lightCenter - 0.18f) to shade,
        lightCenter to glint,
        (lightCenter + 0.18f) to shade,
        start = Offset(0f, length * 0.30f),
        end = Offset(length, length * 0.70f)
    )
}

private fun DrawScope.drawFishWake(
    samples: List<Offset>,
    fish: Offset,
    length: Float,
    color: Color,
    depth: Float,
    effort: Float
) {
    val viewport = size
    for (age in listOf(2, 5)) {
        val sample = samples.getOrNull(samples.lastIndex - age) ?: continue
        val prior = Offset(sample.x * viewport.width, sample.y * viewport.height)
        val travel = fish - prior
        val distance = travel.getDistance()
        if (distance < length * 0.045f) continue

        val direction = travel / distance
        val across = Offset(-direction.y, direction.x)
        val ageFraction = age / 5f
        val center = prior - direction * (length * (0.15f + ageFraction * 0.20f))
        val span = across * (length * (0.10f + ageFraction * 0.13f))
        val bend = center + direction * (length * 0.16f)
        val wake = Path().apply {
            moveTo(center.x - span.x, center.y - span.y)
            quadraticTo(bend.x, bend.y, center.x + span.x, center.y + span.y)
        }
        val strength = (distance / (length * 0.16f)).coerceIn(0f, 1f)
        val alpha = (0.37f + effort * 0.24f) * (1f - ageFraction * 0.52f) * (1f - depth * 0.65f) * strength
        drawPath(wake, color.copy(alpha = alpha), style = Stroke(1.4.dp.toPx(), cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawSubsurfaceFishSilhouette(
    center: Offset,
    scale: Float,
    minDim: Float,
    fightStyle: String,
    tailSwing: Float,
    bodyColor: Color,
    finColor: Color,
    nodeColor: Color,
    facingLeft: Boolean
) {
    val r = minDim * 0.055f * scale
    val dir = if (facingLeft) 1f else -1f
    val tailOffset = tailSwing * r * 0.42f

    when (fightStyle) {
        "ether" -> {
            // Wide winged manta / Void Ray silhouette
            val wingPath = Path().apply {
                moveTo(center.x - dir * r * 1.4f, center.y) // Snout
                quadraticTo(center.x - dir * r * 0.2f, center.y - r * 1.65f, center.x + dir * r * 0.9f, center.y - r * 0.35f)
                lineTo(center.x + dir * r * 2.4f, center.y + tailOffset) // Whip tail tip
                lineTo(center.x + dir * r * 0.9f, center.y + r * 0.35f)
                quadraticTo(center.x - dir * r * 0.2f, center.y + r * 1.65f, center.x - dir * r * 1.4f, center.y)
                close()
            }
            drawPath(wingPath, bodyColor)
            drawCircle(nodeColor, radius = r * 0.18f, center = center - Offset(dir * r * 0.4f, 0f))
            drawCircle(FishingInk, radius = r * 0.11f, center = center - Offset(dir * r * 0.95f, r * 0.18f))
        }
        "drift" -> {
            // Sinuous S-curve Stellarium Eel silhouette
            val eelPath = Path().apply {
                moveTo(center.x - dir * r * 1.7f, center.y)
                cubicTo(
                    center.x - dir * r * 0.5f, center.y - r * 0.85f + tailOffset * 0.5f,
                    center.x + dir * r * 0.6f, center.y + r * 0.85f - tailOffset * 0.5f,
                    center.x + dir * r * 2.1f, center.y + tailOffset
                )
            }
            drawPath(eelPath, finColor.copy(alpha = 0.55f), style = Stroke(width = r * 0.95f, cap = StrokeCap.Round))
            drawPath(eelPath, bodyColor, style = Stroke(width = r * 0.58f, cap = StrokeCap.Round))
            drawCircle(nodeColor, radius = r * 0.14f, center = center - Offset(dir * r * 1.3f, 0f))
        }
        else -> {
            // Sculpted fusiform fish (minnow / carp / glowfish / tetra) with dorsal fin & forked tail
            val bodyLen = if (fightStyle == "dart") r * 1.65f else r * 1.50f
            val bodyHalfH = if (fightStyle == "dart") r * 0.52f else r * 0.68f

            // Pectoral / dorsal fins
            val dorsalPath = Path().apply {
                moveTo(center.x - dir * r * 0.2f, center.y - bodyHalfH * 0.7f)
                lineTo(center.x + dir * r * 0.45f, center.y - bodyHalfH * 1.45f)
                lineTo(center.x + dir * r * 0.75f, center.y - bodyHalfH * 0.5f)
                close()
            }
            drawPath(dorsalPath, finColor)

            // Forked caudal tail oscillating with tailSwing
            val tailBaseX = center.x + dir * bodyLen * 0.82f
            val tailTipX = center.x + dir * bodyLen * 1.55f
            val tailPath = Path().apply {
                moveTo(tailBaseX, center.y)
                lineTo(tailTipX, center.y - bodyHalfH * 1.15f + tailOffset)
                lineTo(center.x + dir * bodyLen * 1.22f, center.y + tailOffset * 0.5f)
                lineTo(tailTipX, center.y + bodyHalfH * 1.15f + tailOffset)
                close()
            }
            drawPath(tailPath, finColor)

            // Main sculpted body
            val bodyPath = Path().apply {
                moveTo(center.x - dir * bodyLen, center.y) // Nose
                quadraticTo(center.x - dir * bodyLen * 0.15f, center.y - bodyHalfH * 1.15f, tailBaseX, center.y - bodyHalfH * 0.22f)
                lineTo(tailBaseX, center.y + bodyHalfH * 0.22f)
                quadraticTo(center.x - dir * bodyLen * 0.15f, center.y + bodyHalfH * 1.15f, center.x - dir * bodyLen, center.y)
                close()
            }
            drawPath(bodyPath, bodyColor)

            // Bioluminescent lateral line nodes
            for (n in 0..2) {
                val nx = center.x - dir * (bodyLen * 0.35f - n * r * 0.42f)
                drawCircle(nodeColor.copy(alpha = 0.85f), radius = r * 0.11f, center = Offset(nx, center.y))
            }
            // Eye
            drawCircle(
                color = FishingInk,
                radius = r * 0.13f,
                center = Offset(center.x - dir * bodyLen * 0.62f, center.y - bodyHalfH * 0.18f)
            )
        }
    }
}
