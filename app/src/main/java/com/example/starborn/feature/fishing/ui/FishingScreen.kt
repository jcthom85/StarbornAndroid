package com.example.starborn.feature.fishing.ui

import com.example.starborn.navigation.ReportScreenAwake
import com.example.starborn.ui.fishing.*

import com.example.starborn.domain.fishing.handlingSummary
import com.example.starborn.domain.fishing.catchSummary

import android.hardware.SensorManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.launch
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.starborn.R
import com.example.starborn.domain.fishing.FishingFightPhase
import com.example.starborn.domain.fishing.FishingJournalEntry
import com.example.starborn.domain.fishing.localSalvage
import com.example.starborn.domain.fishing.MinigameResult
import com.example.starborn.domain.fishing.anglerFieldMedallionSpecies
import com.example.starborn.domain.model.itemIconAssetPath
import com.example.starborn.feature.common.ui.StationBackground
import com.example.starborn.feature.fishing.sensors.HookMotionDetector
import com.example.starborn.feature.fishing.viewmodel.FishingController.FishingEvent
import com.example.starborn.feature.fishing.viewmodel.FishingResultPayload
import com.example.starborn.feature.fishing.viewmodel.FishingState
import com.example.starborn.feature.fishing.viewmodel.FishingUiState
import com.example.starborn.feature.fishing.viewmodel.FishingViewModel
import com.example.starborn.ui.background.rememberCachedAssetPainterOrNull
import com.example.starborn.ui.background.rememberRoomBackgroundPainter
import com.example.starborn.ui.vfx.WeatherOverlay
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private fun weatherForZone(zoneId: String?): String? = when (zoneId?.lowercase()) {
    "sector9_stream" -> "fog"
    "colony_pit_drain" -> "cave_drip"
    "spire_runoff" -> "rain"
    "foundry_cooling_runoff" -> "steam"
    "orbital_false_tide" -> "resonance"
    "singularity_ether_well" -> "starfall"
    else -> "fog"
}

private enum class FishingModalSheet {
    NONE,
    ROD,
    LURE,
    LOG,
    CATCH_DETAILS
}

@Composable
fun FishingScreen(
    viewModel: FishingViewModel,
    onBack: () -> Unit,
    onFishingComplete: (FishingResultPayload?) -> Unit,
    highContrastMode: Boolean,
    largeTouchTargets: Boolean,
    disableHaptics: Boolean = false,
    onFishingCue: (String) -> Unit = {},
    onCatchResult: (FishingResultPayload) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var activeModal by remember { mutableStateOf(FishingModalSheet.NONE) }
    ReportScreenAwake(uiState.fishingState != FishingState.SETUP && uiState.fishingState != FishingState.RESULT)

    LaunchedEffect(uiState.fishingState) {
        if (uiState.fishingState != FishingState.SETUP && uiState.fishingState != FishingState.RESULT) {
            activeModal = FishingModalSheet.NONE
        }
        if (uiState.fishingState == FishingState.RESULT) {
            val catch = uiState.lastCatchResult
            val resultType = uiState.lastResult ?: MinigameResult.FAIL
            val success = resultType != MinigameResult.FAIL && (catch?.quantity ?: 0) > 0
            onCatchResult(
                FishingResultPayload(
                    itemId = catch?.itemId?.takeIf { it.isNotBlank() },
                    quantity = catch?.quantity,
                    message = catch?.message,
                    success = success,
                    secured = catch?.secured == true
                )
            )
        }
    }

    val zone = uiState.currentZone
    val context = LocalContext.current
    val sensorManager = remember(context) { context.getSystemService(SensorManager::class.java) }
    val hookDetector = remember(sensorManager) { HookMotionDetector(sensorManager) }
    val haptics = remember(context) { FishingHaptics(context) }

    val currentFishingCue by rememberUpdatedState(onFishingCue)
    LaunchedEffect(haptics, disableHaptics) {
        viewModel.events.collectLatest { event ->
            val cue = when (event) {
                FishingEvent.Cast -> "fishing_cast"
                FishingEvent.Nibble, FishingEvent.SurfaceSplash -> "fishing_splash"
                FishingEvent.Bite -> "fishing_bite"
                FishingEvent.Warning -> "fishing_warning"
                FishingEvent.LineSnap -> "fishing_snap"
                FishingEvent.CatchSuccess -> "fishing_catch"
            }
            currentFishingCue(cue)
            if (disableHaptics) return@collectLatest
            when (event) {
                FishingEvent.Cast -> haptics.cast()
                FishingEvent.Nibble -> haptics.nibble()
                FishingEvent.Bite -> haptics.bite()
                FishingEvent.Warning -> haptics.warning()
                FishingEvent.SurfaceSplash -> Unit
                FishingEvent.LineSnap -> haptics.lineSnap()
                FishingEvent.CatchSuccess -> haptics.catchSuccess()
            }
        }
    }

    // Continuous rotary reel-detent & line-strain haptics during active reeling
    val activeReel = uiState.reelState
    LaunchedEffect(uiState.fishingState, activeReel?.isReeling, disableHaptics) {
        if (disableHaptics || uiState.fishingState != FishingState.REELING) return@LaunchedEffect
        while (true) {
            val rs = viewModel.uiState.value.reelState ?: break
            val t = rs.tension.coerceIn(0f, 1f)
            if (rs.isReeling || t >= 0.74f) {
                haptics.reelTick(t)
            }
            val intervalMs = (145L - (t * 85f).toLong()).coerceIn(52L, 150L)
            kotlinx.coroutines.delay(intervalMs)
        }
    }

    LaunchedEffect(hookDetector, uiState.hookSensitivity) {
        hookDetector.threshold = uiState.hookSensitivity.thresholdValue
    }

    LaunchedEffect(hookDetector) {
        viewModel.setGyroAvailable(hookDetector.isSupported())
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(uiState.fishingState, uiState.motionEnabled, lifecycleOwner, hookDetector) {
        fun synchronize() {
            val resumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
            viewModel.setPaused(!resumed)
            if (resumed && uiState.motionEnabled && uiState.fishingState == FishingState.HOOKSET && hookDetector.isSupported()) {
                hookDetector.start { viewModel.onHookMotionDetected() }
            } else hookDetector.stop()
        }
        val observer = LifecycleEventObserver { _, _ -> synchronize() }
        lifecycleOwner.lifecycle.addObserver(observer)
        synchronize()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            hookDetector.stop()
            viewModel.setPaused(true)
        }
    }

    val biome = remember(zone?.id) { biomeStyleForZone(zone?.id) }

    FishingTheme {
        StationBackground(
            highContrastMode = highContrastMode,
            backgroundRes = R.drawable.beach_bg,
            backgroundPainter = rememberRoomBackgroundPainter(zone?.backgroundImage),
            vignetteRes = R.drawable.fishing_vignette
        ) {
            if (!highContrastMode) {
                WeatherOverlay(
                    weatherId = weatherForZone(zone?.id),
                    modifier = Modifier.fillMaxSize()
                )
            }

            val localEntry = remember(uiState.journal, zone?.id) {
                uiState.journal.firstOrNull { it.zoneId == zone?.id }
            }
            val localCaught = localEntry?.species?.count { it.caught } ?: 0
            val localTotal = localEntry?.species?.size ?: 0
            val activeFishId = uiState.reelState?.fishItemId ?: uiState.lastCatchResult?.itemId

            Box(modifier = Modifier.fillMaxSize()) {
                // Top & bottom atmospheric scrims for legible frameless chrome
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(124.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xD8040C12), Color(0x88040C12), Color.Transparent)
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (largeTouchTargets) 196.dp else 176.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color(0xD9040B11), Color(0xF5040A10))
                            )
                        )
                )

                // Fixed, non-scrolling overlay chrome (Bare Top Bar + Floating Catch Reveal + Zero-Jump Dock)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // 1. Frameless Bare Header with Catch Log Pill
                    FishingBareTopBar(
                        zoneName = zone?.name ?: "Fishing",
                        localCaught = localCaught,
                        localTotal = localTotal,
                        accentTint = biome.causticTint,
                        largeTouchTargets = largeTouchTargets,
                        onBack = onBack,
                        onOpenCatchLog = { activeModal = FishingModalSheet.LOG }
                    )

                    // Keep the water and its swipe target between the measured header and controls.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        FishingWaterScene(
                            state = uiState,
                            onHook = viewModel::onHookButtonPressed,
                            showHeaderText = uiState.fishingState != FishingState.RESULT,
                            showTelemetryFooter = false,
                            fishPainter = rememberCachedAssetPainterOrNull(fishingFishSpritePath(activeFishId)),
                            waterBackdrop = rememberCachedAssetPainterOrNull(fishingWaterBackdropPath(zone?.id)),
                            lurePainter = rememberCachedAssetPainterOrNull(itemIconAssetPath(uiState.selectedLure?.id)),
                            fullBleed = true,
                            onTwitchLure = { viewModel.twitchLure() },
                            onAmbientTap = { currentFishingCue("fishing_splash") },
                            modifier = Modifier.fillMaxSize()
                        )
                        if (uiState.fishingState == FishingState.RESULT) {
                            CompactCatchOverlayCard(
                                state = uiState,
                                onOpenDetails = { activeModal = FishingModalSheet.CATCH_DETAILS },
                                modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 12.dp)
                            )
                        }
                    }

                    // 3. Fixed-Height Bottom Control Dock: never shifts the water viewport when state changes
                    FixedBottomFishingDock(
                        state = uiState,
                        onCast = viewModel::startFishing,
                        onStrike = viewModel::onHookButtonPressed,
                        onBeginReeling = viewModel::beginReeling,
                        onReelPressed = viewModel::onReelPressed,
                        onReelReleased = viewModel::onReelReleased,
                        onCancelCast = viewModel::cancelFishing,
                        onFishAgain = viewModel::resetFishing,
                        onQuickCast = viewModel::castAgain,
                        onOpenRodPicker = { activeModal = FishingModalSheet.ROD },
                        onOpenLurePicker = { activeModal = FishingModalSheet.LURE },
                        onFinish = {
                            val catch = uiState.lastCatchResult
                            val success = uiState.lastResult != MinigameResult.FAIL && (catch?.quantity ?: 0) > 0
                            onFishingComplete(
                                FishingResultPayload(
                                    catch?.itemId?.takeIf { it.isNotBlank() },
                                    catch?.quantity,
                                    catch?.message,
                                    success,
                                    catch?.secured == true
                                )
                            )
                        },
                        largeTouchTargets = largeTouchTargets
                    )
                }
            }

            // On-demand lightweight modal sheets for Rod, Lure, Catch Log, and Catch Details
            when (activeModal) {
                FishingModalSheet.ROD -> GearPickerModal(
                    title = "Select Rod",
                    items = uiState.availableRods,
                    selectedId = uiState.selectedRod?.id,
                    itemIdOf = { it.id },
                    itemTitle = { it.name },
                    itemSubtitle = { it.handlingSummary() },
                    itemDescription = { it.description },
                    onSelect = {
                        viewModel.selectRod(it)
                        activeModal = FishingModalSheet.NONE
                    },
                    motionSupported = uiState.motionSupported,
                    motionEnabled = uiState.motionEnabled,
                    onToggleMotion = viewModel::toggleMotion,
                    hookSensitivity = uiState.hookSensitivity,
                    onSelectSensitivity = viewModel::selectSensitivity,
                    onDismiss = { activeModal = FishingModalSheet.NONE },
                    highContrastMode = highContrastMode
                )
                FishingModalSheet.LURE -> GearPickerModal(
                    title = "Select Lure",
                    items = uiState.availableLures,
                    selectedId = uiState.selectedLure?.id,
                    itemIdOf = { it.id },
                    itemTitle = { it.name },
                    itemSubtitle = { it.catchSummary(uiState.currentZone, uiState.journal, viewModel::catchDisplayName) },
                    itemDescription = { it.description },
                    onSelect = {
                        viewModel.selectLure(it)
                        activeModal = FishingModalSheet.NONE
                    },
                    onDismiss = { activeModal = FishingModalSheet.NONE },
                    highContrastMode = highContrastMode
                )
                FishingModalSheet.LOG -> CatchLogModal(
                    entries = uiState.journal,
                    localZoneId = zone?.id,
                    localSalvage = zone?.localSalvage(viewModel::catchDisplayName),
                    onDismiss = { activeModal = FishingModalSheet.NONE }
                )
                FishingModalSheet.CATCH_DETAILS -> CatchDetailsModal(
                    catch = uiState.lastCatchResult,
                    onDismiss = { activeModal = FishingModalSheet.NONE }
                )
                FishingModalSheet.NONE -> Unit
            }
        }
    }
}

@Composable
fun FishingRoute(
    viewModel: FishingViewModel,
    onBack: () -> Unit,
    onFinish: (FishingResultPayload?) -> Unit,
    highContrastMode: Boolean,
    largeTouchTargets: Boolean,
    disableHaptics: Boolean = false,
    onFishingCue: (String) -> Unit = {},
    onCatchResult: (FishingResultPayload) -> Unit = {}
) {
    FishingScreen(
        viewModel = viewModel,
        onBack = onBack,
        onFishingComplete = onFinish,
        highContrastMode = highContrastMode,
        largeTouchTargets = largeTouchTargets,
        disableHaptics = disableHaptics,
        onFishingCue = onFishingCue,
        onCatchResult = onCatchResult
    )
}

@Composable
private fun FishingBareTopBar(
    zoneName: String,
    localCaught: Int,
    localTotal: Int,
    accentTint: Color,
    largeTouchTargets: Boolean,
    onBack: () -> Unit,
    onOpenCatchLog: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            onClick = onBack,
            shape = CircleShape,
            color = Color(0xCC08131C),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
            modifier = Modifier
                .size(if (largeTouchTargets) 44.dp else 38.dp)
                .semantics { contentDescription = "Back" }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            if (localTotal > 0) {
                Text(
                    text = "ANGLING · $localCaught/$localTotal SPECIES",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.1.sp,
                        shadow = Shadow(Color(0xEE000000), Offset(0f, 2f), 8f)
                    ),
                    color = accentTint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = zoneName,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    shadow = Shadow(Color(0xF0000000), Offset(0f, 2f), 10f)
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Surface(
            onClick = onOpenCatchLog,
            shape = RoundedCornerShape(999.dp),
            color = Color(0xCC08131C),
            border = BorderStroke(1.dp, FishingGold.copy(alpha = 0.56f)),
            modifier = Modifier
                .heightIn(min = if (largeTouchTargets) 42.dp else 36.dp)
                .semantics { contentDescription = "Catch Log" }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = null,
                    tint = FishingGold,
                    modifier = Modifier.size(16.dp)
                )
                if (localTotal > 0) {
                    Text(
                        text = "$localCaught/$localTotal",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = FishingGold
                    )
                }
            }
        }
    }
}

/**
 * Constant-height bottom dock so transitioning between SETUP -> WAITING -> HOOKSET -> REELING -> RESULT
 * never shifts the water canvas by a single pixel.
 */
@Composable
private fun FixedBottomFishingDock(
    state: FishingUiState,
    onCast: () -> Unit,
    onStrike: () -> Unit,
    onBeginReeling: () -> Unit,
    onReelPressed: () -> Unit,
    onReelReleased: () -> Unit,
    onCancelCast: () -> Unit,
    onFishAgain: () -> Unit,
    onQuickCast: () -> Unit,
    onOpenRodPicker: () -> Unit,
    onOpenLurePicker: () -> Unit,
    onFinish: () -> Unit,
    largeTouchTargets: Boolean
) {
    val primarySlotHeight = if (largeTouchTargets) 88.dp else 76.dp
    val secondaryRowHeight = if (largeTouchTargets) 54.dp else 46.dp

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Slot 1: Fixed-Height Primary Action Control (Cast / Set Hook / Ready / Reel Drum / Recast)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(primarySlotHeight)
        ) {
            when (state.fishingState) {
                FishingState.SETUP -> {
                    val canCast = state.selectedRod != null && state.selectedLure != null
                    Surface(
                        onClick = onCast,
                        enabled = canCast,
                        shape = RoundedCornerShape(20.dp),
                        color = if (canCast) Color(0xFF1C4E5E) else Color(0xFF10242C),
                        border = BorderStroke(1.8.dp, if (canCast) FishingGold else Color(0xFF35505A)),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Text(
                                text = "Cast Line",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (canCast) FishingMist else FishingMist.copy(alpha = 0.45f)
                            )
                        }
                    }
                }

                FishingState.WAITING -> {
                    // Always-present disabled "Set hook" button so the UI never jumps when the bite hits
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFF0E222A),
                        border = BorderStroke(1.2.dp, Color(0xFF2E4B56)),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Set hook",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = FishingMist.copy(alpha = 0.38f)
                            )
                            Text(
                                text = "Wait for the plunge...",
                                style = MaterialTheme.typography.bodySmall,
                                color = FishingMist.copy(alpha = 0.32f)
                            )
                        }
                    }
                }

                FishingState.HOOKSET -> {
                    val remainingFrac = if (state.hookState?.practiceHook == true) 1f
                    else ((state.hookState?.timeRemainingMs ?: 2400L) / 2400f).coerceIn(0f, 1f)
                    Surface(
                        onClick = onStrike,
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFF285866),
                        border = BorderStroke(2.2.dp, FishingGold),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Set hook",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = FishingMist
                            )
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { remainingFrac },
                                modifier = Modifier
                                    .fillMaxWidth(0.78f)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = FishingGold,
                                trackColor = Color(0xFF102830)
                            )
                        }
                    }
                }

                FishingState.READY -> {
                    Surface(
                        onClick = onBeginReeling,
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFF1E5260),
                        border = BorderStroke(1.8.dp, FishingGold),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Text(
                                text = "Start Reeling",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = FishingMist
                            )
                        }
                    }
                }

                FishingState.REELING -> {
                    val reelState = state.reelState
                    val isReeling = reelState?.isReeling == true
                    val progress by animateFloatAsState(reelState?.progress ?: 0f, tween(110), label = "drumProgress")
                    val tension by animateFloatAsState((reelState?.tension ?: 0f).coerceIn(0f, 1f), tween(110), label = "drumTension")
                    val isUrgent = reelState?.phase == FishingFightPhase.SURGE ||
                        reelState?.phase == FishingFightPhase.WARNING ||
                        tension >= 0.75f
                    val inSweetSpot = reelState?.inSweetSpot == true && isReeling && !isUrgent
                    val drumBorderColor = when {
                        isUrgent -> FishingCoral
                        inSweetSpot -> Color(0xFFFFD86B)
                        isReeling -> FishingGold
                        else -> Color(0xFF8ED9D3).copy(alpha = 0.75f)
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("fishing-reel-control")
                            .semantics {
                                role = Role.Button
                                onClick(label = "Toggle reeling and slack") {
                                    if (reelState?.isReeling == true) onReelReleased() else onReelPressed()
                                    true
                                }
                            }
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown()
                                    onReelPressed()
                                    try {
                                        waitForUpOrCancellation()
                                    } finally {
                                        onReelReleased()
                                    }
                                }
                            },
                        shape = RoundedCornerShape(20.dp),
                        color = when {
                            isUrgent && isReeling -> Color(0xFF441E20)
                            isReeling -> Color(0xFF1E4B56)
                            else -> Color(0xFF112A34)
                        },
                        border = BorderStroke(if (isReeling || isUrgent) 2.dp else 1.4.dp, drumBorderColor)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(54.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(Modifier.fillMaxSize()) {
                                    val strokeOuter = 5.dp.toPx()
                                    val strokeInner = 4.dp.toPx()
                                    val outerInset = strokeOuter / 2f
                                    val innerInset = strokeOuter + 4.dp.toPx()

                                    drawArc(
                                        color = Color.White.copy(alpha = 0.14f),
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        topLeft = Offset(outerInset, outerInset),
                                        size = Size(size.width - outerInset * 2, size.height - outerInset * 2),
                                        style = Stroke(width = strokeOuter, cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        color = Color(0xFF8ED9D3),
                                        startAngle = -90f,
                                        sweepAngle = (progress * 360f).coerceIn(0f, 360f),
                                        useCenter = false,
                                        topLeft = Offset(outerInset, outerInset),
                                        size = Size(size.width - outerInset * 2, size.height - outerInset * 2),
                                        style = Stroke(width = strokeOuter, cap = StrokeCap.Round)
                                    )

                                    val tensionArcColor = when {
                                        tension >= 0.75f -> FishingCoral
                                        tension >= 0.45f -> FishingGold
                                        else -> Color(0xFF81C784)
                                    }
                                    drawArc(
                                        color = Color.White.copy(alpha = 0.10f),
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        topLeft = Offset(innerInset, innerInset),
                                        size = Size(size.width - innerInset * 2, size.height - innerInset * 2),
                                        style = Stroke(width = strokeInner, cap = StrokeCap.Round)
                                    )
                                    // Subtle Golden Sweet-Spot band (50%..74%) on inner tension track
                                    drawArc(
                                        color = FishingGold.copy(alpha = 0.34f),
                                        startAngle = -90f + 0.50f * 360f,
                                        sweepAngle = 0.24f * 360f,
                                        useCenter = false,
                                        topLeft = Offset(innerInset, innerInset),
                                        size = Size(size.width - innerInset * 2, size.height - innerInset * 2),
                                        style = Stroke(width = strokeInner, cap = StrokeCap.Butt)
                                    )
                                    drawArc(
                                        color = tensionArcColor,
                                        startAngle = -90f,
                                        sweepAngle = (tension * 360f).coerceIn(0f, 360f),
                                        useCenter = false,
                                        topLeft = Offset(innerInset, innerInset),
                                        size = Size(size.width - innerInset * 2, size.height - innerInset * 2),
                                        style = Stroke(width = strokeInner, cap = StrokeCap.Round)
                                    )

                                    val center = Offset(size.width / 2f, size.height / 2f)
                                    val hubR = size.minDimension * 0.18f
                                    val spokeRotation = progress * 720f
                                    repeat(6) { idx ->
                                        val angleRad = ((idx * 60f + spokeRotation) * PI / 180.0).toFloat()
                                        val spokeEnd = center + Offset(cos(angleRad) * hubR, sin(angleRad) * hubR)
                                        drawLine(
                                            color = if (isReeling) FishingGold else FishingMist.copy(alpha = 0.45f),
                                            start = center,
                                            end = spokeEnd,
                                            strokeWidth = 1.6.dp.toPx(),
                                            cap = StrokeCap.Round
                                        )
                                    }
                                    drawCircle(
                                        color = if (isReeling) FishingGold else FishingMist,
                                        radius = 3.dp.toPx(),
                                        center = center
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = when {
                                        isUrgent -> "Give it slack"
                                        inSweetSpot -> "✦ Sweet Spot!"
                                        isReeling && reelState?.salvage == true -> "Retrieving..."
                                        isReeling -> "Reeling..."
                                        reelState?.salvage == true -> "Hold to Retrieve"
                                        else -> "Hold to Reel"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        isUrgent -> FishingCoral
                                        inSweetSpot -> FishingGold
                                        else -> FishingMist
                                    }
                                )
                                Text(
                                    text = when {
                                        isUrgent -> "Let the fish pull"
                                        inSweetSpot -> "${(progress * 100).toInt()}% · Faster pull!"
                                        isReeling -> "${(progress * 100).toInt()}% · Aim for gold"
                                        else -> "Release for slack"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FishingMist.copy(alpha = 0.80f)
                                )
                            }
                        }
                    }
                }

                FishingState.RESULT -> {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = onQuickCast,
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFF1C4E5E),
                            border = BorderStroke(1.8.dp, FishingGold),
                            modifier = Modifier.weight(1f).fillMaxSize()
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Text(
                                    text = "Quick cast",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = FishingMist
                                )
                            }
                        }
                        Surface(
                            onClick = onFishAgain,
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFF122C36),
                            border = BorderStroke(1.2.dp, Color(0xFF5D8996)),
                            modifier = Modifier.weight(1f).fillMaxSize()
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Text(
                                    text = "Change gear",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = FishingMist
                                )
                            }
                        }
                    }
                }
            }
        }

        // Slot 2: Fixed-Height Secondary Bar (Gear & Log pills in SETUP; Cancel/Leave in active/result)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(secondaryRowHeight)
        ) {
            when (state.fishingState) {
                FishingState.SETUP -> {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EquippedGearDockPill(
                            kicker = "Rod",
                            itemName = state.selectedRod?.name ?: "Choose Rod",
                            itemId = state.selectedRod?.id,
                            onClick = onOpenRodPicker,
                            modifier = Modifier.weight(1f).fillMaxSize()
                        )
                        EquippedGearDockPill(
                            kicker = "Lure",
                            itemName = state.selectedLure?.name ?: "Choose Lure",
                            itemId = state.selectedLure?.id,
                            onClick = onOpenLurePicker,
                            modifier = Modifier.weight(1f).fillMaxSize()
                        )
                    }
                }

                FishingState.RESULT -> {
                    CompactDockPill(
                        label = "Pack up",
                        onClick = onFinish,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                else -> {
                    CompactDockPill(
                        label = if (state.fishingState == FishingState.REELING) "Put the line down" else "Cancel cast",
                        onClick = onCancelCast,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun EquippedGearDockPill(
    kicker: String,
    itemName: String,
    itemId: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = Color(0xE00B1A23),
        border = BorderStroke(1.dp, Color(0xFF67E8F9).copy(alpha = 0.30f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 6.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = Color(0xF0040C12),
                border = BorderStroke(1.dp, FishingGold.copy(alpha = 0.38f)),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(4.dp)) {
                    if (!itemId.isNullOrBlank()) {
                        CatchPortrait(itemId, Modifier.fillMaxSize())
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = kicker.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp
                    ),
                    color = FishingMist.copy(alpha = 0.62f),
                    maxLines = 1
                )
                Text(
                    text = itemName,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CompactDockPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = Color(0xDD0F252E),
        border = BorderStroke(1.dp, Color(0xFF3E616E)),
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = FishingMist,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Spotlight catch reveal overlay card with Clean Catch ribbon, mastery bar, uses chips, and Details link.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompactCatchOverlayCard(
    state: FishingUiState,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val catch = state.lastCatchResult
    val success = state.lastResult != MinigameResult.FAIL && (catch?.quantity ?: 0) > 0

    Surface(
        onClick = { if (success && catch != null) onOpenDetails() },
        enabled = success && catch != null,
        shape = RoundedCornerShape(20.dp),
        color = Color(0xF0081722),
        border = BorderStroke(1.5.dp, if (success) FishingGold.copy(alpha = 0.78f) else FishingCoral.copy(alpha = 0.68f)),
        shadowElevation = 10.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            (if (success) Color(0x2867E8F9) else Color(0x24FF7A70)),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (success && catch != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (catch.cleanCatch) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = FishingGold
                        ) {
                            Text(
                                text = "★ CLEAN CATCH!",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.8.sp
                                ),
                                color = Color(0xFF181104),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    } else {
                        Spacer(Modifier.size(1.dp))
                    }
                    Text(
                        text = "Details ›",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = FishingGold
                    )
                }

                AquaticCatchPedestal(
                    itemId = catch.itemId,
                    cleanCatch = catch.cleanCatch
                )

                val catchName = catch.displayName.ifBlank { catch.itemId.replace('_', ' ') }
                Text(
                    text = if (catch.quantity > 1) "${catch.quantity} × $catchName" else catchName,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color(0xFFFDF3D7),
                    textAlign = TextAlign.Center
                )
                catch.flavorText?.takeIf { it.isNotBlank() }?.let { flavor ->
                    Text(
                        text = flavor,
                        style = MaterialTheme.typography.bodySmall,
                        color = FishingMist.copy(alpha = 0.82f),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                catch.cleanCatchProgress?.let { prog ->
                    val threshold = catch.cleanCatchThreshold.coerceAtLeast(1)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.05f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Clean-catch mastery",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = FishingGold
                                )
                                Text(
                                    text = "$prog / $threshold (+1 bonus fish)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = FishingGold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (prog.toFloat() / threshold.toFloat()).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = FishingGold,
                                trackColor = Color.White.copy(alpha = 0.12f)
                            )
                        }
                    }
                }

                if (catch.uses.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        catch.uses.take(2).forEach { use ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0x1F5EEAD4),
                                border = BorderStroke(1.dp, Color(0x665EEAD4))
                            ) {
                                Text(
                                    text = use,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = Color(0xFF5EEAD4),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = "The water settles",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = FishingCoral
                )
                Text(
                    text = catch?.message ?: "It slipped away. Cast again whenever you're ready.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FishingMist,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

private val OceanCyan = Color(0xFF67E8F9)
private val OceanCream = Color(0xFFFDF3D7)
private val OceanMint = Color(0xFF5EEAD4)

@Composable
private fun AquaticCatchPedestal(
    itemId: String,
    cleanCatch: Boolean
) {
    val popScale = remember(itemId) { Animatable(0.72f) }
    val rippleProgress = remember(itemId) { Animatable(0f) }
    LaunchedEffect(itemId) {
        launch {
            popScale.animateTo(
                1f,
                spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow)
            )
        }
        launch {
            rippleProgress.animateTo(1f, tween(600, easing = FastOutSlowInEasing))
        }
    }
    val infinite = rememberInfiniteTransition(label = "catchPedestal")
    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(15000, easing = LinearEasing)),
        label = "catchOrbit"
    )
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3000, easing = LinearEasing)),
        label = "catchPhase"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "catchPulse"
    )
    val primary = if (cleanCatch) FishingGold else OceanCyan
    val secondary = if (cleanCatch) OceanCyan else OceanMint
    val density = LocalDensity.current
    val bobPx = with(density) { (sin(phase * 2f * PI.toFloat()) * 3.dp.toPx()) }

    Box(
        modifier = Modifier.size(116.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            val maxR = size.minDimension * 0.5f

            val glowR = maxR * 0.96f * pulse
            drawCircle(
                brush = Brush.radialGradient(
                    0f to primary.copy(alpha = 0.34f),
                    0.46f to secondary.copy(alpha = 0.18f),
                    1f to Color.Transparent,
                    center = center,
                    radius = glowR.coerceAtLeast(1f)
                ),
                radius = glowR,
                center = center
            )

            drawCircle(
                color = primary.copy(alpha = 0.34f),
                radius = maxR * 0.78f,
                center = center,
                style = Stroke(
                    width = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), orbitAngle * 0.7f)
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    0f to Color(0xFF0E2938).copy(alpha = 0.90f),
                    0.82f to Color(0xFF06151E).copy(alpha = 0.94f),
                    1f to Color.Transparent,
                    center = center,
                    radius = maxR * 0.62f
                ),
                radius = maxR * 0.62f,
                center = center
            )

            // Rising water droplets & starlight motes
            for (i in 0 until 7) {
                val t = (phase + i * 0.157f) % 1f
                val life = sin(t * PI.toFloat()).coerceIn(0f, 1f)
                val sx = ((i * 37 % 100) / 100f - 0.5f) * size.width * 0.76f
                val mx = center.x + sx + sin((t * 2f + i) * PI.toFloat()) * 3.dp.toPx()
                val my = center.y + maxR * 0.55f - t * maxR * 1.15f
                val r = (if (i % 2 == 0) 2.6.dp else 1.9.dp).toPx() * (0.65f + 0.35f * life)
                drawCircle(
                    color = (if (i % 2 == 0) primary else OceanCream).copy(alpha = 0.85f * life),
                    radius = r,
                    center = Offset(mx, my)
                )
            }

            // Entrance concentric water ripple shockwave
            val rp = rippleProgress.value
            if (rp in 0.01f..0.99f) {
                val waveR = maxR * (0.36f + 0.62f * rp)
                val waveA = (1f - rp) * (1f - rp) * 0.75f
                drawCircle(
                    color = primary.copy(alpha = waveA),
                    radius = waveR,
                    center = center,
                    style = Stroke(width = (2.4.dp * (1f - rp * 0.6f)).toPx())
                )
            }
        }
        Box(
            modifier = Modifier
                .size(74.dp)
                .graphicsLayer {
                    scaleX = popScale.value
                    scaleY = popScale.value
                    translationY = bobPx
                },
            contentAlignment = Alignment.Center
        ) {
            CatchPortrait(itemId, Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun FishingOceanModalContainer(
    accent: Color,
    highContrastMode: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        shadowElevation = 20.dp,
        border = BorderStroke(1.2.dp, accent.copy(alpha = if (highContrastMode) 0.88f else 0.50f)),
        modifier = modifier.widthIn(max = 460.dp).fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (highContrastMode) {
                        Brush.verticalGradient(listOf(Color(0xFF091018), Color(0xFF05090E)))
                    } else {
                        Brush.verticalGradient(
                            listOf(
                                Color(0xF80D2330),
                                Color(0xFA081620),
                                Color(0xFC050E15)
                            )
                        )
                    }
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, accent, FishingGold, accent, Color.Transparent)
                        )
                    )
            )
            content()
        }
    }
}

@Composable
private fun <T> GearPickerModal(
    title: String,
    items: List<T>,
    selectedId: String?,
    itemIdOf: (T) -> String,
    itemTitle: (T) -> String,
    itemSubtitle: (T) -> String,
    itemDescription: (T) -> String?,
    onSelect: (T) -> Unit,
    motionSupported: Boolean = false,
    motionEnabled: Boolean = false,
    onToggleMotion: (() -> Unit)? = null,
    hookSensitivity: com.example.starborn.feature.fishing.viewmodel.HookSensitivity = com.example.starborn.feature.fishing.viewmodel.HookSensitivity.MEDIUM,
    onSelectSensitivity: ((com.example.starborn.feature.fishing.viewmodel.HookSensitivity) -> Unit)? = null,
    onDismiss: () -> Unit,
    highContrastMode: Boolean
) {
    Dialog(onDismissRequest = onDismiss) {
        FishingOceanModalContainer(accent = OceanCyan, highContrastMode = highContrastMode) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 540.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "TACKLE BOX",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.6.sp
                        ),
                        color = OceanCyan
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp
                        ),
                        color = OceanCream
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items.forEach { item ->
                        val id = itemIdOf(item)
                        val name = itemTitle(item)
                        val isSelected = id == selectedId
                        GearCard(
                            itemId = id,
                            title = name,
                            subtitle = itemSubtitle(item),
                            description = itemDescription(item),
                            selected = isSelected,
                            onClick = { onSelect(item) },
                            highContrastMode = highContrastMode,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (onToggleMotion != null) {
                    Surface(
                        onClick = onToggleMotion,
                        enabled = motionSupported,
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF0A1C26),
                        border = BorderStroke(
                            1.dp,
                            if (motionEnabled) FishingGold.copy(alpha = 0.65f) else OceanCyan.copy(alpha = 0.28f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (motionEnabled) "Motion hook: On" else "Motion hook: Off · touch ready",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = OceanCream
                            )
                            Surface(
                                shape = CircleShape,
                                color = (if (motionEnabled) FishingGold else OceanCyan).copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, (if (motionEnabled) FishingGold else OceanCyan).copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = if (motionEnabled) "ON" else "OFF",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    ),
                                    color = if (motionEnabled) FishingGold else OceanCyan,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    if (motionEnabled && onSelectSensitivity != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            com.example.starborn.feature.fishing.viewmodel.HookSensitivity.entries.forEach { sens ->
                                val selected = hookSensitivity == sens
                                Surface(
                                    onClick = { onSelectSensitivity(sens) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) Color(0xFF1A4656) else Color(0xFF0B1E28),
                                    border = BorderStroke(1.dp, if (selected) FishingGold else Color.White.copy(alpha = 0.16f)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = sens.name,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) FishingGold else FishingMist,
                                        modifier = Modifier.padding(vertical = 9.dp),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, OceanCyan.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Close", color = OceanCream, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun CatchDetailsModal(
    catch: com.example.starborn.domain.fishing.FishingResult?,
    onDismiss: () -> Unit
) {
    if (catch == null) return
    Dialog(onDismissRequest = onDismiss) {
        FishingOceanModalContainer(accent = FishingGold) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 540.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF071620),
                        border = BorderStroke(1.dp, FishingGold.copy(alpha = 0.48f)),
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                            CatchPortrait(catch.itemId, Modifier.fillMaxSize())
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "CATCH RECORD",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp
                            ),
                            color = OceanCyan
                        )
                        Text(
                            text = catch.displayName.ifBlank { catch.itemId.replace('_', ' ') },
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                fontWeight = FontWeight.Bold
                            ),
                            color = OceanCream
                        )
                        if (catch.cleanCatch) {
                            Surface(
                                shape = CircleShape,
                                color = FishingGold.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, FishingGold.copy(alpha = 0.65f))
                            ) {
                                Text(
                                    text = "★ CLEAN CATCH!",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 10.sp
                                    ),
                                    color = FishingGold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                catch.flavorText?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                        color = FishingMist.copy(alpha = 0.90f)
                    )
                }

                catch.cleanCatchProgress?.let { prog ->
                    val threshold = catch.cleanCatchThreshold.coerceAtLeast(1)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF071620),
                        border = BorderStroke(1.dp, FishingGold.copy(alpha = 0.30f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Clean-catch mastery",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = FishingGold
                                )
                                Text(
                                    text = "$prog / $threshold (+1 bonus fish)",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = FishingGold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (prog.toFloat() / threshold.toFloat()).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(999.dp)),
                                color = FishingGold,
                                trackColor = Color.White.copy(alpha = 0.12f)
                            )
                        }
                    }
                }

                if (catch.uses.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF081A24),
                        border = BorderStroke(1.dp, OceanMint.copy(alpha = 0.30f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "USES",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp
                                ),
                                color = OceanMint
                            )
                            catch.uses.forEach {
                                Text("• $it", style = MaterialTheme.typography.bodySmall, color = OceanCream)
                            }
                        }
                    }
                }

                if (catch.rewards.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF171612),
                        border = BorderStroke(1.dp, FishingGold.copy(alpha = 0.38f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "MILESTONES",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp
                                ),
                                color = FishingGold
                            )
                            catch.rewards.forEach {
                                Text("✦ $it", style = MaterialTheme.typography.bodySmall, color = FishingGold)
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, FishingGold.copy(alpha = 0.48f)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Close", color = OceanCream, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun CatchLogModal(
    entries: List<FishingJournalEntry>,
    localZoneId: String?,
    localSalvage: String?,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        FishingOceanModalContainer(accent = OceanCyan) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 580.dp)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "ANGLER ARCHIVE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.6.sp
                        ),
                        color = OceanCyan
                    )
                    Text(
                        text = "Catch Log",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp
                        ),
                        color = OceanCream
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                ) {
                    FishingJournal(
                        entries = entries,
                        initiallyExpanded = true,
                        localZoneId = localZoneId,
                        localSalvage = localSalvage
                    )
                }
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, OceanCyan.copy(alpha = 0.48f)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Close", color = OceanCream, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private data class CatchGoalItem(
    val title: String,
    val reward: String,
    val current: Int,
    val target: Int
)

@Composable
fun FishingJournal(
    entries: List<FishingJournalEntry>,
    initiallyExpanded: Boolean = false,
    localZoneId: String? = null,
    localSalvage: String? = null
) {
    var expanded by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(initiallyExpanded) }
    val waters = entries.count { entry -> entry.species.any { it.caught } }
    val cleanWaters = entries.count { entry -> entry.species.any { it.clean } }
    val species = entries.flatMap { it.species }.groupBy { it.itemId }
    val caughtSpecies = species.values.count { records -> records.any { it.caught } }
    val cleanSpecies = species.values.count { records -> records.any { it.clean } }
    val medallionSpecies = anglerFieldMedallionSpecies.count { id -> species[id]?.any { it.caught } == true }
    val summaryText = "Catch Log · $caughtSpecies/${species.size} species · $waters/${entries.size} waters"

    val goals = listOf(
        CatchGoalItem("First clean species", "Glimmer Lure", cleanSpecies.coerceAtMost(1), 1),
        CatchGoalItem("Three clean species", "Ghost-Signal Lure", cleanSpecies.coerceAtMost(3), 3),
        CatchGoalItem("Master Angler", "Six-Water Lure", waters, entries.size.coerceAtLeast(1)),
        CatchGoalItem("Field collection", "Angler's Field Medallion", medallionSpecies, anglerFieldMedallionSpecies.size.coerceAtLeast(1)),
        CatchGoalItem("Complete Catch Log", "All species logged", caughtSpecies, species.size.coerceAtLeast(1)),
        CatchGoalItem("Clean-Water Angler", "Clean catch in every water", cleanWaters, entries.size.coerceAtLeast(1))
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (initiallyExpanded) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF081B26),
                border = BorderStroke(1.dp, OceanCyan.copy(alpha = 0.32f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = OceanCyan,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                )
            }
        } else {
            OutlinedButton(
                onClick = { expanded = !expanded },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, OceanCyan.copy(alpha = 0.40f)),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(summaryText, color = FishingMist)
            }
        }

        if (expanded) {
            Text(
                text = "COLLECTION GOALS",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp
                ),
                color = FishingGold
            )
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                goals.forEach { goal ->
                    val done = goal.current >= goal.target
                    val progress = (goal.current.toFloat() / goal.target.toFloat()).coerceIn(0f, 1f)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (done) Color(0xFF15251E) else Color(0xFF091B25),
                        border = BorderStroke(
                            1.dp,
                            if (done) OceanMint.copy(alpha = 0.52f) else Color.White.copy(alpha = 0.12f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = goal.title,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (done) OceanMint else OceanCream
                                    )
                                    Text(
                                        text = goal.reward,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FishingMist.copy(alpha = 0.72f)
                                    )
                                }
                                Text(
                                    text = if (done) "✓ ${goal.current}/${goal.target}" else "${goal.current}/${goal.target}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (done) OceanMint else FishingGold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(999.dp)),
                                color = if (done) OceanMint else FishingGold,
                                trackColor = Color.White.copy(alpha = 0.10f)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(2.dp))
            Text(
                text = "WATERS & SPECIES",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp
                ),
                color = OceanCyan
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                entries.sortedBy { it.zoneId != localZoneId }.forEach { entry ->
                    val caught = entry.species.count { it.caught }
                    val isHere = entry.zoneId == localZoneId
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF081A24),
                        border = BorderStroke(
                            1.dp,
                            if (isHere) FishingGold.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.12f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = entry.name,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (isHere) FishingGold else OceanCream
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = (if (caught == entry.species.size) OceanMint else OceanCyan).copy(alpha = 0.15f),
                                    border = BorderStroke(
                                        1.dp,
                                        (if (caught == entry.species.size) OceanMint else OceanCyan).copy(alpha = 0.45f)
                                    )
                                ) {
                                    Text(
                                        text = "$caught/${entry.species.size}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = if (caught == entry.species.size) OceanMint else OceanCyan,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            entry.species.forEach { record ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(9.dp),
                                        color = Color(0xFF050F16),
                                        border = BorderStroke(
                                            1.dp,
                                            if (record.clean) FishingGold.copy(alpha = 0.55f)
                                            else if (record.caught) OceanCyan.copy(alpha = 0.35f)
                                            else Color.White.copy(alpha = 0.10f)
                                        ),
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(4.dp)) {
                                            if (record.caught) {
                                                CatchPortrait(record.itemId, Modifier.fillMaxSize())
                                            } else {
                                                Text(
                                                    text = "?",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = FishingMist.copy(alpha = 0.38f)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = if (record.caught) {
                                            "${record.name}${if (record.clean) " · Clean catch" else " · Caught"}"
                                        } else {
                                            "Undiscovered species"
                                        },
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = if (record.caught) FontWeight.SemiBold else FontWeight.Normal
                                        ),
                                        color = if (record.caught) OceanCream else FishingMist.copy(alpha = 0.50f),
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (record.clean) {
                                        Surface(
                                            shape = CircleShape,
                                            color = FishingGold.copy(alpha = 0.16f),
                                            border = BorderStroke(1.dp, FishingGold.copy(alpha = 0.58f))
                                        ) {
                                            Text(
                                                text = "★",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = FishingGold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (isHere && localSalvage != null) {
                                Text(
                                    text = "Salvage here · $localSalvage",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OceanMint.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CatchPortrait(itemId: String, modifier: Modifier) {
    val painter = rememberCachedAssetPainterOrNull(itemIconAssetPath(itemId))
    Box(modifier, contentAlignment = Alignment.Center) {
        if (painter != null) Image(painter, contentDescription = null, modifier = Modifier.fillMaxSize())
    }
}

@Composable
private fun GearCard(
    itemId: String,
    title: String,
    subtitle: String,
    description: String?,
    selected: Boolean,
    onClick: () -> Unit,
    highContrastMode: Boolean,
    modifier: Modifier = Modifier
) {
    val surfaceColor = if (highContrastMode) Color(0xFF111A25) else if (selected) Color(0xFF153947) else Color(0xFF0A1D27)
    val border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) FishingGold.copy(alpha = 0.80f) else Color.White.copy(alpha = 0.14f))
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        tonalElevation = if (selected) 3.dp else 1.dp,
        color = surfaceColor,
        border = border
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xF0050E15),
                border = BorderStroke(1.dp, if (selected) FishingGold.copy(alpha = 0.65f) else OceanCyan.copy(alpha = 0.25f)),
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(5.dp)) {
                    CatchPortrait(itemId, Modifier.fillMaxSize())
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = OceanCream,
                        modifier = Modifier.weight(1f)
                    )
                    if (selected) {
                        Surface(
                            shape = CircleShape,
                            color = FishingGold.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, FishingGold.copy(alpha = 0.62f))
                        ) {
                            Text(
                                text = "EQUIPPED",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp,
                                    letterSpacing = 0.8.sp
                                ),
                                color = FishingGold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) FishingGold else FishingMist.copy(alpha = 0.85f)
                )
                description?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = FishingMist.copy(alpha = 0.70f)
                    )
                }
            }
        }
    }
}
