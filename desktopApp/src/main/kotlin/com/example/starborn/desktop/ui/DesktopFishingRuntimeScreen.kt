package com.example.starborn.desktop.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.starborn.desktop.DesktopAppServices
import com.example.starborn.desktop.hasCue
import com.example.starborn.domain.fishing.FishingFightPhase
import com.example.starborn.domain.fishing.FishingJournalEntry
import com.example.starborn.domain.fishing.FishingLure
import com.example.starborn.domain.fishing.FishingRarity
import com.example.starborn.domain.fishing.FishingRod
import com.example.starborn.domain.fishing.FishingZone
import com.example.starborn.domain.fishing.handlingSummary
import com.example.starborn.domain.fishing.catchSummary
import com.example.starborn.domain.fishing.isNativeFish
import com.example.starborn.domain.fishing.MinigameResult
import com.example.starborn.feature.fishing.viewmodel.*
import com.example.starborn.ui.fishing.FishingWaterScene

@Composable
fun DesktopFishingScreen(
    services: DesktopAppServices,
    zoneId: String = "sector9_stream",
    onClose: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val runtime = remember(services, zoneId) {
        FishingController(services.fishingService, zoneId, parentScope = scope)
    }
    DisposableEffect(runtime) {
        val music = if (services.audioDriver.hasCue("music_fishing_ambient")) {
            services.audioRouter.temporaryMusic("music_fishing_ambient").also {
                services.audioDriver.executeAll(it.enter)
            }
        } else null
        onDispose {
            music?.let { services.audioDriver.executeAll(it.restore()) }
            runtime.close()
        }
    }
    DesktopFishingContent(services, runtime, onClose)
}

@Composable
internal fun DesktopFishingContent(services: DesktopAppServices, runtime: FishingController, onClose: () -> Unit) {
    val state by runtime.uiState.collectAsState()
    val fonts = LocalStarbornFonts.current
    val foreground = LocalDesktopForeground.current
    val settings by services.userSettingsStore.settings.collectAsState(initial = com.example.starborn.data.local.UserSettings())
    var showJournalDrawer by remember { mutableStateOf(false) }
    LaunchedEffect(runtime, foreground, showJournalDrawer) {
        runtime.setPaused(!foreground || showJournalDrawer)
    }

    val cue: (String) -> Unit = { cueName ->
        services.audioDriver.executeAll(services.audioRouter.commandsForUi(cueName))
    }

    // Audio & gamepad rumble listener for fishing events
    LaunchedEffect(runtime, settings.disableHaptics) {
        runtime.events.collect { event ->
            when (event) {
                FishingController.FishingEvent.Cast -> {
                    cue("fishing_cast")
                    if (!settings.disableHaptics) services.gamepadService.rumbleClick(0.65f)
                }
                FishingController.FishingEvent.Nibble -> {
                    cue("fishing_splash")
                    if (!settings.disableHaptics) services.gamepadService.rumbleTick(0.45f)
                }
                FishingController.FishingEvent.Bite -> {
                    cue("fishing_bite")
                    if (!settings.disableHaptics) services.gamepadService.rumbleHeavyHit(0.82f)
                }
                FishingController.FishingEvent.Warning -> {
                    cue("fishing_warning")
                    if (!settings.disableHaptics) services.gamepadService.rumbleReject()
                }
                FishingController.FishingEvent.CatchSuccess -> {
                    cue("fishing_catch")
                    if (!settings.disableHaptics) services.gamepadService.rumbleHeavyHit(0.85f)
                }
                FishingController.FishingEvent.LineSnap -> {
                    cue("fishing_snap")
                    if (!settings.disableHaptics) services.gamepadService.rumbleShieldBreak()
                }
            }
        }
    }

    LaunchedEffect(state.fishingState, state.reelState?.isReeling, settings.disableHaptics) {
        if (settings.disableHaptics || state.fishingState != FishingState.REELING) return@LaunchedEffect
        while (true) {
            val rs = runtime.uiState.value.reelState ?: break
            val t = rs.tension.coerceIn(0f, 1f)
            if (rs.isReeling || t >= 0.74f) {
                services.gamepadService.rumble(
                    lowFrequency = (0.04f + t * 0.26f).coerceIn(0.04f, 0.35f),
                    highFrequency = (0.08f + t * 0.38f).coerceIn(0.08f, 0.52f),
                    durationMs = 45
                )
            }
            val intervalMs = (145L - (t * 85f).toLong()).coerceIn(52L, 150L)
            kotlinx.coroutines.delay(intervalMs)
        }
    }

    fun acknowledgeCatch(leaveAfter: Boolean = false, quickCastAfter: Boolean = false) {
        state.lastCatchResult?.let { result ->
            services.exploration.onFishingResult(
                FishingResultPayload(
                    result.itemId,
                    result.quantity,
                    result.message,
                    state.lastResult != MinigameResult.FAIL,
                    secured = true
                ),
                restoreAudio = false
            )
        }
        if (quickCastAfter && !leaveAfter) {
            runtime.castAgain()
        } else {
            runtime.resetFishing()
        }
        if (leaveAfter) onClose()
    }

    var spaceHeld by remember { mutableStateOf(false) }
    LaunchedEffect(foreground, showJournalDrawer) { spaceHeld = false }
    // Keyboard controls
    val keyboardFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { keyboardFocus.requestFocus() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF040A12))
            .focusRequester(keyboardFocus)
            .onPreviewKeyEvent { event ->
                if (!foreground) return@onPreviewKeyEvent false
                if (showJournalDrawer) {
                    if ((event.key == Key.Escape || event.key == Key.J) && event.type == KeyEventType.KeyDown) {
                        showJournalDrawer = false
                    }
                    return@onPreviewKeyEvent true
                }
                if (event.key == Key.J && event.type == KeyEventType.KeyDown && state.fishingState == FishingState.SETUP) {
                    showJournalDrawer = true
                    return@onPreviewKeyEvent true
                }
                if (state.fishingState == FishingState.SETUP && event.type == KeyEventType.KeyDown) {
                    when (event.key) {
                        Key.DirectionLeft, Key.DirectionRight -> {
                            val rods = state.availableRods
                            if (rods.isNotEmpty()) {
                                val step = if (event.key == Key.DirectionLeft) -1 else 1
                                val cur = rods.indexOfFirst { it.id == state.selectedRod?.id }.coerceAtLeast(0)
                                runtime.selectRod(rods[(cur + step + rods.size) % rods.size])
                                return@onPreviewKeyEvent true
                            }
                        }
                        Key.DirectionUp, Key.DirectionDown -> {
                            val lures = state.availableLures
                            if (lures.isNotEmpty()) {
                                val step = if (event.key == Key.DirectionUp) -1 else 1
                                val cur = lures.indexOfFirst { it.id == state.selectedLure?.id }.coerceAtLeast(0)
                                runtime.selectLure(lures[(cur + step + lures.size) % lures.size])
                                return@onPreviewKeyEvent true
                            }
                        }
                        else -> Unit
                    }
                }
                if (event.key == Key.Escape && event.type == KeyEventType.KeyDown) {
                    if (state.fishingState == FishingState.WAITING) {
                        runtime.cancelWaiting()
                    } else if (state.fishingState == FishingState.RESULT) {
                        acknowledgeCatch(leaveAfter = true)
                    } else {
                        runtime.cancelFishing()
                        onClose()
                    }
                    true
                } else if (event.key == Key.Spacebar) {
                    when (event.type) {
                        KeyEventType.KeyDown -> {
                            if (spaceHeld) return@onPreviewKeyEvent true
                            spaceHeld = true
                            when (state.fishingState) {
                                FishingState.SETUP -> {
                                    if (state.selectedRod != null && state.selectedLure != null && state.currentZone != null) {
                                        runtime.startFishing()
                                    }
                                }
                                FishingState.HOOKSET -> runtime.onHookButtonPressed()
                                FishingState.READY -> runtime.beginReeling()
                                FishingState.REELING -> runtime.onReelPressed()
                                FishingState.RESULT -> acknowledgeCatch()
                                else -> Unit
                            }
                        }
                        KeyEventType.KeyUp -> {
                            spaceHeld = false
                            if (state.fishingState == FishingState.REELING) {
                                runtime.onReelReleased()
                            }
                        }
                    }
                    true
                } else if (event.key == Key.R && event.type == KeyEventType.KeyDown && state.fishingState == FishingState.RESULT) {
                    acknowledgeCatch(quickCastAfter = true)
                    true
                } else false
            }
            .focusable()
    ) {
        // Deep water animated sonar canvas
        if (!settings.disableFlashes) SonarAtmosphereCanvas(state.fishingState)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Telemetry Header Bar
            FishingHeaderBar(
                zone = state.currentZone,
                zoneName = state.currentZone?.name ?: "Abyssal Waters",
                zoneDescription = state.currentZone?.description ?: "Deep water thermocline.",
                selectedRod = state.selectedRod,
                selectedLure = state.selectedLure,
                journal = state.journal,
                itemDisplayName = services.inventoryService::itemDisplayName,
                journalCount = state.journal.flatMap { it.species }.groupBy { it.itemId }.values.count { list -> list.any { s -> s.caught } },
                onToggleJournal = { showJournalDrawer = !showJournalDrawer },
                onClose = {
                    runtime.cancelFishing()
                    onClose()
                }
            )

            // Main Phase Cockpit
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when (state.fishingState) {
                    FishingState.SETUP -> {
                        FishingSetupView(
                            state = state,
                            itemDisplayName = services.inventoryService::itemDisplayName,
                            onSelectRod = runtime::selectRod,
                            onSelectLure = runtime::selectLure,
                            onCast = runtime::startFishing
                        )
                    }
                    FishingState.WAITING -> {
                        FishingWaitingView(
                            state = state,
                            onCancel = runtime::cancelWaiting
                        )
                    }
                    FishingState.HOOKSET -> {
                        FishingHooksetView(
                            state = state,
                            disableFlashes = settings.disableFlashes,
                            onHook = runtime::onHookButtonPressed
                        )
                    }
                    FishingState.READY -> {
                        FishingReadyView(
                            reelState = state.reelState,
                            onBegin = runtime::beginReeling
                        )
                    }
                    FishingState.REELING -> {
                        FishingReelingCockpit(
                            state = state,
                            onReelPress = runtime::onReelPressed,
                            onReelRelease = runtime::onReelReleased
                        )
                    }
                    FishingState.RESULT -> {
                        FishingResultView(
                            result = state.lastCatchResult,
                            minigameResult = state.lastResult,
                            onQuickCast = { acknowledgeCatch(quickCastAfter = true) },
                            onContinue = { acknowledgeCatch(leaveAfter = false) },
                            onLeave = { acknowledgeCatch(leaveAfter = true) }
                        )
                    }
                }
            }

            // Bottom Key Legend HUD Bar
            FishingBottomKeyLegend(
                fishingState = state.fishingState,
                onCancelCast = runtime::cancelWaiting,
                onClose = {
                    runtime.cancelFishing()
                    onClose()
                }
            )
        }

        // Catch Journal Drawer Modal
        if (showJournalDrawer) {
            FishingJournalModal(
                journal = state.journal,
                onDismiss = { showJournalDrawer = false }
            )
        }
    }
}

@Composable
private fun SonarAtmosphereCanvas(state: FishingState) {
    val infiniteTransition = rememberInfiniteTransition()
    val pulseRadius by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                val center = Offset(size.width / 2f, size.height / 2f)

                // Background gradient
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF092032),
                            Color(0xFF040F1A),
                            Color(0xFF02070D)
                        ),
                        center = center,
                        radius = size.maxDimension * 0.7f
                    )
                )

                // Concentric sonar radar rings
                val maxRadius = size.minDimension * 0.45f
                for (i in 1..4) {
                    val r = maxRadius * (i / 4f)
                    drawCircle(
                        color = Color(0x1500E5FF),
                        radius = r,
                        center = center,
                        style = Stroke(width = 1f)
                    )
                }

                // Expanding sonar pulse wave
                drawCircle(
                    color = Color(0x3300FF9D).copy(alpha = (1f - pulseRadius) * 0.25f),
                    radius = maxRadius * pulseRadius,
                    center = center,
                    style = Stroke(width = 2f)
                )
            }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FishingHeaderBar(
    zone: FishingZone?,
    zoneName: String,
    zoneDescription: String,
    selectedRod: FishingRod?,
    selectedLure: FishingLure?,
    journal: List<FishingJournalEntry>,
    itemDisplayName: (String) -> String,
    journalCount: Int,
    onToggleJournal: () -> Unit,
    onClose: () -> Unit
) {
    val fonts = LocalStarbornFonts.current

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xDD081524),
        border = BorderStroke(1.5.dp, Color(0xFF1B3850)),
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Zone Lore & Hydrophone Status
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFF0E283D),
                    border = BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "SONAR",
                        color = Color(0xFF00E5FF),
                        fontFamily = fonts.orbitron,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = zoneName.uppercase(),
                        color = Color.White,
                        fontFamily = fonts.orbitron,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = zoneDescription,
                        color = Color(0xFF8FB0C4),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Tackles & Journal Badges + Exit
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Rod chip
                Surface(
                    shape = RoundedCornerShape(5.dp),
                    color = Color(0xFF0E2233),
                    border = BorderStroke(1.dp, Color(0xFF1E3C56))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("🎣", fontSize = 12.sp)
                        Text(
                            text = selectedRod?.name ?: "No Rod",
                            color = if (selectedRod != null) Color(0xFF00E5FF) else Color(0xFF7897AC),
                            fontFamily = fonts.orbitron,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Lure chip
                Surface(
                    shape = RoundedCornerShape(5.dp),
                    color = Color(0xFF0E2233),
                    border = BorderStroke(1.dp, Color(0xFF1E3C56))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("🪱", fontSize = 12.sp)
                        Text(
                            text = selectedLure?.name ?: "No Lure",
                            color = if (selectedLure != null) Color(0xFFFFD54F) else Color(0xFF7897AC),
                            fontFamily = fonts.orbitron,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Journal Button
                Surface(
                    shape = RoundedCornerShape(5.dp),
                    color = Color(0x2200FF9D),
                    border = BorderStroke(1.dp, Color(0xFF00FF9D).copy(alpha = 0.5f)),
                    modifier = Modifier
                        .testTag("journal-toggle-button")
                        .desktopPointerHover()
                        .clickable(onClick = onToggleJournal)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("📖", fontSize = 12.sp)
                        Text(
                            text = "CATCH LOG ($journalCount)",
                            color = Color(0xFF00FF9D),
                            fontFamily = fonts.orbitron,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                DesktopKeyBadge(
                    keyGlyph = "Esc",
                    label = "Leave Zone",
                    onClick = onClose
                )
            }

            val zoneJournal = remember(zone?.id, journal) {
                journal.firstOrNull { it.zoneId == zone?.id }?.species?.associateBy { it.itemId }.orEmpty()
            }
            val catches = zone?.catches.orEmpty()
            if (catches.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "WATERS:",
                        color = Color(0xFFFFD54F),
                        fontFamily = fonts.orbitron,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    catches.forEach { catchDef ->
                        val record = zoneJournal[catchDef.itemId]
                        val isNative = catchDef.isNativeFish()
                        val isDiscovered = !isNative || record?.caught == true
                        val labelName = if (isDiscovered) {
                            itemDisplayName(catchDef.itemId).ifBlank { catchDef.itemId.replace('_', ' ') }
                        } else {
                            "???"
                        }
                        val statusGlyph = when {
                            !isNative -> "◇"
                            record?.clean == true -> "★"
                            record?.caught == true -> "✓"
                            else -> "•"
                        }
                        val rarityColor = when (catchDef.rarity) {
                            FishingRarity.COMMON -> Color(0xFFB0BEC5)
                            FishingRarity.UNCOMMON -> Color(0xFF81C784)
                            FishingRarity.RARE -> Color(0xFF64B5F6)
                            FishingRarity.EPIC -> Color(0xFFCE93D8)
                            FishingRarity.EXOTIC -> Color(0xFFFFD54F)
                            else -> Color(0xFF90A4AE)
                        }
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = Color(0xFF0C1E2E),
                            border = BorderStroke(1.dp, rarityColor.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "$statusGlyph $labelName",
                                color = if (isDiscovered) Color(0xFFEAF6F8) else Color(0xFF7897AC),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FishingSetupView(
    state: FishingUiState,
    itemDisplayName: (String) -> String,
    onSelectRod: (FishingRod) -> Unit,
    onSelectLure: (FishingLure) -> Unit,
    onCast: () -> Unit
) {
    val fonts = LocalStarbornFonts.current
    val canCast = state.selectedRod != null && state.selectedLure != null && state.currentZone != null

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xEE07121E),
        border = BorderStroke(1.5.dp, Color(0xFF1B3A52)),
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = "TACKLE & RIGGING PREPARATION",
                color = Color(0xFF00E5FF),
                fontFamily = fonts.orbitron,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 1.sp
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Rod Selection Column
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "SELECT CASTING ROD",
                        color = Color(0xFF8FB0C4),
                        fontFamily = fonts.orbitron,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )

                    if (state.availableRods.isEmpty()) {
                        EmptyGearNotice("No fishing rods in inventory.")
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(state.availableRods, key = { it.id }) { rod ->
                                val isSelected = rod == state.selectedRod
                                GearSelectionCard(
                                    title = rod.name,
                                    subtitle = rod.handlingSummary(),
                                    description = rod.description.orEmpty(),
                                    isSelected = isSelected,
                                    accentColor = Color(0xFF00E5FF),
                                    onClick = { onSelectRod(rod) }
                                )
                            }
                        }
                    }
                }

                // Lure Selection Column
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "SELECT LURE / BAIT",
                        color = Color(0xFF8FB0C4),
                        fontFamily = fonts.orbitron,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )

                    if (state.availableLures.isEmpty()) {
                        EmptyGearNotice("No fishing lures in inventory.")
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(state.availableLures, key = { it.id }) { lure ->
                                val isSelected = lure == state.selectedLure
                                GearSelectionCard(
                                    title = lure.name,
                                    subtitle = lure.catchSummary(state.currentZone, itemDisplayName),
                                    description = lure.description.orEmpty(),
                                    isSelected = isSelected,
                                    accentColor = Color(0xFFFFD54F),
                                    onClick = { onSelectLure(lure) }
                                )
                            }
                        }
                    }
                }
            }

            // Big Cast Action CTA
            Button(
                onClick = onCast,
                enabled = canCast,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF00BCD4),
                    disabledContainerColor = Color(0xFF132A3B),
                    contentColor = Color(0xFF04101A),
                    disabledContentColor = Color(0xFF4C6A7C)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .desktopPointerHover(canCast)
                    .testTag("cast-line-button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("🎣", fontSize = 18.sp)
                    Text(
                        text = if (canCast) "CAST LINE INTO DEEP WATERS [Spacebar]" else "SELECT A ROD AND LURE TO CAST",
                        fontFamily = fonts.orbitron,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        letterSpacing = 1.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun GearSelectionCard(
    title: String,
    subtitle: String,
    description: String,
    isSelected: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    val fonts = LocalStarbornFonts.current
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isSelected) accentColor.copy(alpha = 0.12f) else Color(0xFF0B1B2A),
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) accentColor else Color(0xFF1C3A50)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("gear-card-${title.lowercase().replace(' ', '_')}")
            .desktopPointerHover()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    color = if (isSelected) Color.White else Color(0xFFC7DEEC),
                    fontFamily = fonts.orbitron,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                if (isSelected) {
                    Text(
                        text = "EQUIPPED ✓",
                        color = accentColor,
                        fontFamily = fonts.orbitron,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = subtitle,
                color = accentColor.copy(alpha = 0.85f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )

            if (description.isNotBlank()) {
                Text(
                    text = description,
                    color = Color(0xFF8FB0C4),
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun FishingWaitingView(
    state: FishingUiState,
    onCancel: () -> Unit
) {
    val fonts = LocalStarbornFonts.current

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xEE07121E),
        border = BorderStroke(1.5.dp, Color(0xFF1B3A52)),
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .heightIn(min = 140.dp, max = 260.dp)
            ) {
                FishingWaterScene(
                    state = state,
                    onHook = {},
                    showHeaderText = false,
                    showTelemetryFooter = false
                )
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = "LURE SUBMERGED · SCANNING FOR THERMAL BITE...",
                color = Color(0xFF00E5FF),
                fontFamily = fonts.orbitron,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                letterSpacing = 1.sp,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = "Watch the chime float and subsurface shadow — press [Spacebar] when it plunges.",
                color = Color(0xFF8FB0C4),
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(16.dp))

            OutlinedButton(
                onClick = onCancel,
                border = BorderStroke(1.dp, Color(0xFF6F90A6)),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.testTag("cancel-cast-button")
            ) {
                Text(
                    text = "Cancel Cast [Esc]",
                    color = Color(0xFF8FB0C4),
                    fontFamily = fonts.orbitron,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun FishingHooksetView(
    state: FishingUiState,
    disableFlashes: Boolean = false,
    onHook: () -> Unit
) {
    val hookState = state.hookState
    val fonts = LocalStarbornFonts.current
    val infiniteTransition = rememberInfiniteTransition()
    val alertAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        )
    )

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xEE1E0B08),
        border = BorderStroke(2.dp, Color(0xFFFF5252).copy(alpha = if (disableFlashes) 1f else alertAlpha)),
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .heightIn(min = 120.dp, max = 220.dp)
            ) {
                FishingWaterScene(
                    state = state,
                    onHook = onHook,
                    showHeaderText = false,
                    showTelemetryFooter = false
                )
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = "⚠ STRIKE DETECTED! ⚠",
                color = Color(0xFFFF5252),
                fontFamily = fonts.orbitron,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                letterSpacing = 2.sp
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = if (hookState?.practiceHook == true) "Your first bite - take your time. Press Hook when ready." else "A fish took the bait! Hook the line before it escapes!",
                color = Color(0xFFFFCDD2),
                fontSize = 14.sp
            )

            Spacer(Modifier.height(14.dp))

            // Reaction Time Meter
            val remainingMs = hookState?.timeRemainingMs ?: 2000L
            if (hookState?.practiceHook != true) LinearProgressIndicator(
                progress = { (remainingMs / 2400f).coerceIn(0f, 1f) },
                color = Color(0xFFFF5252),
                trackColor = Color(0xFF3E1616),
                modifier = Modifier
                    .width(360.dp)
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
            )

            Spacer(Modifier.height(18.dp))

            Button(
                onClick = onHook,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFF5252),
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .width(320.dp)
                    .height(54.dp)
                    .desktopPointerHover()
                    .testTag("hook-button")
            ) {
                Text(
                    text = "SET HOOK NOW! [Spacebar]",
                    fontFamily = fonts.orbitron,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    letterSpacing = 1.sp
                )
            }
        }
    }
}

@Composable
private fun FishingReadyView(
    reelState: FishingReelState?,
    onBegin: () -> Unit
) {
    val fonts = LocalStarbornFonts.current

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xEE071524),
        border = BorderStroke(1.5.dp, Color(0xFF00FF9D)),
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "HOOK CONFIRMED! SPECIMEN ON LINE",
                color = Color(0xFF00FF9D),
                fontFamily = fonts.orbitron,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                letterSpacing = 1.sp
            )

            Spacer(Modifier.height(12.dp))

            Text(
                text = "Hold [Spacebar] or click the winch pad to reel in.\nRelease when line tension enters the RED zone to prevent line snapping!",
                color = Color(0xFFC7DEEC),
                fontSize = 13.5.sp,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp
            )

            Spacer(Modifier.height(30.dp))

            Button(
                onClick = onBegin,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF00FF9D),
                    contentColor = Color(0xFF04101A)
                ),
                modifier = Modifier
                    .width(280.dp)
                    .height(52.dp)
                    .desktopPointerHover()
                    .testTag("begin-reel-button")
            ) {
                Text(
                    text = "ENGAGE REEL [Spacebar]",
                    fontFamily = fonts.orbitron,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
private fun FishingReelingCockpit(
    state: FishingUiState,
    onReelPress: () -> Unit,
    onReelRelease: () -> Unit
) {
    val reelState = state.reelState
    val fonts = LocalStarbornFonts.current
    val progress = reelState?.progress ?: 0f
    val tension = reelState?.tension ?: 0f
    val isTensionCritical = tension > 0.8f
    val phase = reelState?.phase ?: FishingFightPhase.CALM

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xEE07121E),
        border = BorderStroke(1.5.dp, if (isTensionCritical) Color(0xFFFF5252) else Color(0xFF1B3A52)),
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Fish Telemetry & Phase Indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    val unspoiledSignal = when {
                        reelState?.salvage == true -> "SUBMERGED SALVAGE"
                        !reelState?.behavior?.fightStyle.isNullOrBlank() -> "UNIDENTIFIED SPECIMEN (${reelState?.behavior?.fightStyle?.uppercase()})"
                        else -> "UNIDENTIFIED SPECIMEN"
                    }
                    Text(
                        text = "ENGAGED BIO-SIGNAL: $unspoiledSignal",
                        color = Color.White,
                        fontFamily = fonts.orbitron,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = phase.instruction,
                        color = when (phase) {
                            FishingFightPhase.CALM, FishingFightPhase.RECOVERY -> Color(0xFF00FF9D)
                            FishingFightPhase.PULL -> Color(0xFF00E5FF)
                            FishingFightPhase.WARNING -> Color(0xFFFFD54F)
                            FishingFightPhase.SURGE -> Color(0xFFFF5252)
                        },
                        fontFamily = fonts.orbitron,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Fish Stamina chip
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color(0xFF0F2233),
                    border = BorderStroke(1.dp, Color(0xFF1F3D56))
                ) {
                    Text(
                        text = "STAMINA: ${(reelState?.staminaRemaining?.times(100) ?: 100f).toInt()}%",
                        color = Color(0xFF8FB0C4),
                        fontFamily = fonts.orbitron,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = Color(0xFF14293A))

            // Live Water Basin Viewport
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
            ) {
                FishingWaterScene(
                    state = state,
                    onHook = {},
                    showHeaderText = false,
                    showTelemetryFooter = false
                )
            }

            // Gauge 1: Catch Retrieval Progress (Distance to Boat)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "RETRIEVAL PROGRESS",
                        color = Color(0xFF8FB0C4),
                        fontFamily = fonts.orbitron,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        color = Color(0xFF00E5FF),
                        fontFamily = fonts.orbitron,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    color = Color(0xFF00E5FF),
                    trackColor = Color(0xFF0F2538),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(7.dp))
                )
            }

            // Gauge 2: Line Tension Meter
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isTensionCritical) "⚠ LINE TENSION (CRITICAL OVERLOAD!)" else "LINE TENSION",
                        color = if (isTensionCritical) Color(0xFFFF5252) else Color(0xFF8FB0C4),
                        fontFamily = fonts.orbitron,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "${(tension * 100).toInt()}%",
                        color = when {
                            tension > 0.8f -> Color(0xFFFF5252)
                            tension > 0.5f -> Color(0xFFFFD54F)
                            else -> Color(0xFF00FF9D)
                        },
                        fontFamily = fonts.orbitron,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
                LinearProgressIndicator(
                    progress = { tension },
                    color = when {
                        tension > 0.8f -> Color(0xFFFF5252)
                        tension > 0.5f -> Color(0xFFFFD54F)
                        else -> Color(0xFF00FF9D)
                    },
                    trackColor = Color(0xFF1A1D24),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(7.dp))
                )
            }

            Spacer(Modifier.weight(1f))

            // Interactive Winch Pad
            val isReeling = reelState?.isReeling == true
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isReeling) Color(0xFF134230) else Color(0xFF0A1D2B),
                border = BorderStroke(2.dp, if (isReeling) Color(0xFF00FF9D) else Color(0xFF1E425E)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp)
                    .desktopPointerHover()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                onReelPress()
                                try {
                                    awaitRelease()
                                } finally {
                                    onReelRelease()
                                }
                            }
                        )
                    }
                    .testTag("winch-action-pad")
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (isReeling) "⚙ WINCH REELING ENGAGED" else "⚙ HOLD [SPACEBAR] OR CLICK TO REEL",
                            color = if (isReeling) Color(0xFF00FF9D) else Color.White,
                            fontFamily = fonts.orbitron,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = if (isTensionCritical) "RELEASE WINCH NOW TO PREVENT LINE SNAP!" else "Keep tension in the safe zone until the specimen reaches 100%",
                            color = if (isTensionCritical) Color(0xFFFF8A80) else Color(0xFF8FB0C4),
                            fontSize = 11.5.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FishingResultView(
    result: com.example.starborn.domain.fishing.FishingResult?,
    minigameResult: MinigameResult?,
    onQuickCast: () -> Unit = {},
    onContinue: () -> Unit,
    onLeave: () -> Unit = {}
) {
    val fonts = LocalStarbornFonts.current
    val isSuccess = minigameResult != MinigameResult.FAIL

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xEE07121E),
        border = BorderStroke(2.dp, if (isSuccess) Color(0xFFFFD54F) else Color(0xFFFF5252)),
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = if (isSuccess) "★ CATCH SECURED! ★" else "CATCH LOST",
                color = if (isSuccess) Color(0xFFFFD54F) else Color(0xFFFF5252),
                fontFamily = fonts.orbitron,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                letterSpacing = 1.sp
            )

            Spacer(Modifier.height(14.dp))

            Text(
                text = result?.message ?: if (isSuccess) "Specimen hauled aboard." else "The specimen broke the tension limit and escaped.",
                color = Color.White,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp
            )

            if (isSuccess && result?.itemId != null) {
                Spacer(Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0x3300FF9D),
                    border = BorderStroke(1.dp, Color(0xFF00FF9D).copy(alpha = 0.6f))
                ) {
                    Text(
                        text = "+${result.quantity} ${result.displayName.ifBlank { result.itemId.replace('_', ' ') }} ACQUIRED",
                        color = Color(0xFF00FF9D),
                        fontFamily = fonts.orbitron,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            result?.let { catch ->
                catch.flavorText?.let { Text(it, color = Color.White, textAlign = TextAlign.Center) }
                if (catch.cleanCatch) Text("Clean catch recorded", color = Color(0xFF00FF9D))
                catch.cleanCatchProgress?.let { Text("Next clean-catch bonus: $it / ${catch.cleanCatchThreshold}", color = Color.White) }
                catch.uses.forEach { Text(it, color = Color.White, textAlign = TextAlign.Center) }
                catch.rewards.forEach { Text(it, color = Color(0xFFFFD54F), textAlign = TextAlign.Center) }
            }
            Spacer(Modifier.height(30.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onQuickCast,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF00BCD4),
                        contentColor = Color(0xFF04101A)
                    ),
                    modifier = Modifier
                        .height(50.dp)
                        .desktopPointerHover()
                        .testTag("fishing-quick-cast-button")
                ) {
                    Text(
                        text = "QUICK CAST [R]",
                        fontFamily = fonts.orbitron,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                Button(
                    onClick = onContinue,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSuccess) Color(0xFFFFD54F) else Color(0xFF1E3A52),
                        contentColor = if (isSuccess) Color(0xFF07121E) else Color.White
                    ),
                    modifier = Modifier
                        .width(220.dp)
                        .height(50.dp)
                        .desktopPointerHover()
                        .testTag("fishing-continue-button")
                ) {
                    Text(
                        text = "FISH AGAIN [Spacebar]",
                        fontFamily = fonts.orbitron,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                OutlinedButton(
                    onClick = onLeave,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color(0xFF6F90A6)),
                    modifier = Modifier
                        .height(50.dp)
                        .desktopPointerHover()
                        .testTag("fishing-leave-button")
                ) {
                    Text(
                        text = "LEAVE [Esc]",
                        color = Color(0xFFC7DEEC),
                        fontFamily = fonts.orbitron,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun FishingJournalModal(
    journal: List<com.example.starborn.domain.fishing.FishingJournalEntry>,
    onDismiss: () -> Unit
) {
    val fonts = LocalStarbornFonts.current

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF081524),
            border = BorderStroke(1.5.dp, Color(0xFF00FF9D)),
            shadowElevation = 20.dp,
            modifier = Modifier
                .width(620.dp)
                .height(480.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "📖 CATCH LOG",
                        color = Color(0xFF00FF9D),
                        fontFamily = fonts.orbitron,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    DesktopKeyBadge(
                        keyGlyph = "Esc",
                        label = "Close",
                        onClick = onDismiss
                    )
                }

                HorizontalDivider(color = Color(0xFF162D42))

                if (journal.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No species documented in this sector yet.",
                            color = Color(0xFF7897AC),
                            fontSize = 13.sp
                        )
                    }
                } else {
                    val waters = journal.count { entry -> entry.species.any { it.caught } }
                    val cleanWaters = journal.count { entry -> entry.species.any { it.clean } }
                    val allSpecies = journal.flatMap { it.species }.groupBy { it.itemId }
                    val caughtSpecies = allSpecies.values.count { list -> list.any { it.caught } }
                    val cleanSpecies = allSpecies.values.count { list -> list.any { it.clean } }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF0B1C2C),
                        border = BorderStroke(1.dp, Color(0xFF1E3C56))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text("COLLECTION GOALS", color = Color(0xFFFFD54F), fontFamily = fonts.orbitron, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text("• Glimmer Lure (1 clean species): ${cleanSpecies.coerceAtMost(1)}/1   ·   Ghost-Signal Lure (3 clean species): ${cleanSpecies.coerceAtMost(3)}/3", color = Color(0xFFC7DEEC), fontSize = 11.sp)
                            Text("• Six-Water Lure (every water): $waters/${journal.size}   ·   Angler's Field Medallion (every species): $caughtSpecies/${allSpecies.size}", color = Color(0xFFC7DEEC), fontSize = 11.sp)
                            Text("• Clean-Water Angler (2-catch mastery bonus): $cleanWaters/${journal.size} clean waters", color = Color(0xFF00FF9D), fontSize = 11.sp)
                        }
                    }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(journal, key = { it.zoneId }) { entry ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = entry.name.uppercase(),
                                    color = Color(0xFF00E5FF),
                                    fontFamily = fonts.orbitron,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                entry.species.forEach { sp ->
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color(0xFF0D1E2D),
                                        border = BorderStroke(1.dp, Color(0xFF1D3B54))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = if (sp.caught) sp.name else "Undiscovered species",
                                                color = if (sp.caught) Color.White else Color(0xFF6F8F9F),
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp
                                            )

                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = if (sp.caught) Color(0x3300FF9D) else Color(0xFF142433)
                                            ) {
                                                Text(
                                                    text = if (sp.clean) "CLEAN CATCH" else if (sp.caught) "DOCUMENTED" else "UNKNOWN",
                                                    color = if (sp.caught) Color(0xFF00FF9D) else Color(0xFF688899),
                                                    fontFamily = fonts.orbitron,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FishingBottomKeyLegend(
    fishingState: FishingState,
    onCancelCast: () -> Unit = {},
    onClose: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(0xCC07111B),
        border = BorderStroke(1.dp, Color(0xFF182D3D)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (fishingState) {
                    FishingState.SETUP -> DesktopKeyBadge("Space", "Cast Line", highlighted = true)
                    FishingState.WAITING -> DesktopKeyBadge("Waiting", "Watch Bobber")
                    FishingState.HOOKSET -> DesktopKeyBadge("Space", "Strike / Hook", highlighted = true)
                    FishingState.READY -> DesktopKeyBadge("Space", "Engage Reel", highlighted = true)
                    FishingState.REELING -> DesktopKeyBadge("Hold Space", "Winch Reel (Release to Slacken)", highlighted = true)
                    FishingState.RESULT -> {
                        DesktopKeyBadge("R", "Quick Cast", highlighted = true)
                        DesktopKeyBadge("Space", "Fish Again")
                    }
                }
            }

            DesktopKeyBadge(
                keyGlyph = "Esc",
                label = if (fishingState == FishingState.WAITING) "Cancel Cast" else "Exit",
                onClick = if (fishingState == FishingState.WAITING) onCancelCast else onClose
            )
        }
    }
}

@Composable
private fun EmptyGearNotice(message: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            color = Color(0xFF7897AC),
            fontSize = 12.sp
        )
    }
}
