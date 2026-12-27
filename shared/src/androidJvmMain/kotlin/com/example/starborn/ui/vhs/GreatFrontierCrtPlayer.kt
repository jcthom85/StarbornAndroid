package com.example.starborn.ui.vhs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.starborn.core.platform.AudioDriver
import com.example.starborn.feature.exploration.presentation.AstraCatalog
import com.example.starborn.feature.exploration.presentation.GreatFrontierPlaybackMode
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val SEEK_STEP_MS = 15_000L
private const val LEADER_SLATE_VISIBLE_MS = 4_500L
private const val OSD_POPUP_VISIBLE_MS = 3_400L
private const val THEATER_CHROME_IDLE_MS = 3_000L
private const val THEATER_INITIAL_WITH_LEADER_MS = 8_200L

/**
 * Unified cross-platform Screening Booth, VHS Cassette Rack, and Theater Mode dialog
 * for The Great Frontier film archive aboard The Astra.
 */
@Composable
fun GreatFrontierScreeningDeckDialog(
    ownedTapeIds: Set<String>,
    screenedTapeIds: Set<String>,
    isCollectionComplete: Boolean,
    playingTapeId: String?,
    isPaused: Boolean,
    playbackMode: GreatFrontierPlaybackMode,
    audioDriver: AudioDriver? = null,
    cassettePainterFor: (@Composable (String) -> Painter?)? = null,
    onPlayTrack: (tapeId: String, cueId: String) -> Unit,
    onSetPaused: (Boolean) -> Unit,
    onCyclePlaybackMode: () -> Unit,
    onStepAdjacentTape: (Int) -> Unit,
    onTrackEnded: (String) -> Unit,
    onStopTrack: () -> Unit,
    onDismiss: () -> Unit,
    disableFlashes: Boolean = false,
    testTag: String = "astra-tape-deck-console",
    modifier: Modifier = Modifier
) {
    var isTheaterMode by remember { mutableStateOf(false) }
    LaunchedEffect(playingTapeId) {
        if (playingTapeId == null) isTheaterMode = false
    }
    Dialog(
        onDismissRequest = {
            if (isTheaterMode) isTheaterMode = false else onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GreatFrontierScreeningDeckSurface(
            ownedTapeIds = ownedTapeIds,
            screenedTapeIds = screenedTapeIds,
            isCollectionComplete = isCollectionComplete,
            playingTapeId = playingTapeId,
            isPaused = isPaused,
            playbackMode = playbackMode,
            isTheaterMode = isTheaterMode,
            onTheaterModeChange = { isTheaterMode = it },
            audioDriver = audioDriver,
            cassettePainterFor = cassettePainterFor,
            onPlayTrack = onPlayTrack,
            onSetPaused = onSetPaused,
            onCyclePlaybackMode = onCyclePlaybackMode,
            onStepAdjacentTape = onStepAdjacentTape,
            onTrackEnded = onTrackEnded,
            onStopTrack = onStopTrack,
            onDismiss = onDismiss,
            disableFlashes = disableFlashes,
            testTag = testTag,
            modifier = modifier
        )
    }
}

@Composable
fun GreatFrontierScreeningDeckSurface(
    ownedTapeIds: Set<String>,
    screenedTapeIds: Set<String>,
    isCollectionComplete: Boolean,
    playingTapeId: String?,
    isPaused: Boolean,
    playbackMode: GreatFrontierPlaybackMode,
    isTheaterMode: Boolean = false,
    onTheaterModeChange: (Boolean) -> Unit = {},
    audioDriver: AudioDriver? = null,
    cassettePainterFor: (@Composable (String) -> Painter?)? = null,
    onPlayTrack: (tapeId: String, cueId: String) -> Unit,
    onSetPaused: (Boolean) -> Unit,
    onCyclePlaybackMode: () -> Unit,
    onStepAdjacentTape: (Int) -> Unit,
    onTrackEnded: (String) -> Unit,
    onStopTrack: () -> Unit,
    onDismiss: () -> Unit,
    disableFlashes: Boolean = false,
    testTag: String = "astra-tape-deck-console",
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var inspectedTapeId by remember {
        mutableStateOf(
            playingTapeId ?: AstraCatalog.films.firstOrNull { it.first in ownedTapeIds }?.first
        )
    }

    LaunchedEffect(playingTapeId) {
        if (playingTapeId != null) {
            inspectedTapeId = playingTapeId
        } else {
            onTheaterModeChange(false)
        }
    }

    val activeFilm = remember(playingTapeId) {
        playingTapeId?.let { AstraCatalog.filmPresentations[it] }
    }
    var syncedPositionMs by remember(playingTapeId) { mutableLongStateOf(0L) }
    var syncedDurationMs by remember(playingTapeId) {
        mutableLongStateOf(activeFilm?.durationMs ?: 0L)
    }
    var syncedAudioLevel by remember(playingTapeId) { mutableStateOf<Float?>(null) }
    var endedHandledForTape by remember(playingTapeId) { mutableStateOf(false) }

    LaunchedEffect(playingTapeId, isPaused, audioDriver) {
        val film = activeFilm
        if (film == null) {
            syncedPositionMs = 0L
            syncedDurationMs = 0L
            syncedAudioLevel = null
            endedHandledForTape = false
            return@LaunchedEffect
        }
        syncedDurationMs = film.durationMs
        var fallbackElapsedMs = syncedPositionMs
        while (true) {
            val snap = audioDriver?.musicTransportSnapshot(film.cueId)
            if (snap != null) {
                syncedPositionMs = snap.positionMs.coerceAtLeast(0L)
                snap.durationMs?.takeIf { it > 0L }?.let { syncedDurationMs = it }
                syncedAudioLevel = if (isPaused) 0f else snap.outputLevel
                fallbackElapsedMs = syncedPositionMs
                if (snap.isEnded && !endedHandledForTape) {
                    endedHandledForTape = true
                    onTrackEnded(film.tapeId)
                    break
                }
            } else {
                syncedAudioLevel = if (isPaused) 0f else null
                if (!isPaused) {
                    syncedPositionMs = fallbackElapsedMs
                    if (film.durationMs > 0L && fallbackElapsedMs >= film.durationMs && !endedHandledForTape) {
                        endedHandledForTape = true
                        onTrackEnded(film.tapeId)
                        break
                    }
                }
            }
            delay(120L)
            if (!isPaused) {
                fallbackElapsedMs += 120L
            }
        }
    }

    // Theater Mode auto-hiding chrome state (wakes on pointer move, tap, or keypress)
    var theaterChromeWakeTick by remember(playingTapeId, isTheaterMode) { mutableIntStateOf(0) }
    var theaterControlsVisible by remember(playingTapeId, isTheaterMode) { mutableStateOf(true) }
    var lastMoveWakeWallMs by remember { mutableLongStateOf(0L) }

    val wakeTheaterChrome: (Boolean) -> Unit = { force ->
        val now = System.currentTimeMillis()
        if (force || !theaterControlsVisible || now - lastMoveWakeWallMs > 450L) {
            lastMoveWakeWallMs = now
            theaterChromeWakeTick += 1
        }
    }

    LaunchedEffect(isTheaterMode, playingTapeId, isPaused, theaterChromeWakeTick) {
        if (!isTheaterMode || playingTapeId == null) {
            theaterControlsVisible = true
            return@LaunchedEffect
        }
        theaterControlsVisible = true
        if (!isPaused) {
            val timeoutMs = if (theaterChromeWakeTick == 0 && syncedPositionMs < LEADER_SLATE_VISIBLE_MS) {
                THEATER_INITIAL_WITH_LEADER_MS
            } else {
                THEATER_CHROME_IDLE_MS
            }
            delay(timeoutMs)
            theaterControlsVisible = false
        }
    }

    val onSeekTo: (Long) -> Unit = { targetMs ->
        val film = activeFilm
        if (film != null) {
            val ceiling = syncedDurationMs.takeIf { it > 0L } ?: film.durationMs
            val clamped = targetMs.coerceIn(0L, (ceiling - 250L).coerceAtLeast(0L))
            syncedPositionMs = clamped
            audioDriver?.seekMusicTo(clamped, film.cueId)
        }
    }

    val onTogglePause: () -> Unit = {
        val film = activeFilm
        if (film != null) {
            val nextPaused = !isPaused
            audioDriver?.setMusicPaused(nextPaused, film.cueId)
            onSetPaused(nextPaused)
        } else {
            val candidate = inspectedTapeId?.takeIf { it in ownedTapeIds }
                ?: AstraCatalog.films.firstOrNull { it.first in ownedTapeIds }?.first
            if (candidate != null) {
                val cue = AstraCatalog.filmPresentations[candidate]?.cueId
                if (cue != null) onPlayTrack(candidate, cue)
            }
        }
    }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    val inActiveTheater = isTheaterMode && playingTapeId != null

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (inActiveTheater) 0.94f else 0.64f))
            .padding(
                horizontal = if (inActiveTheater) 6.dp else 14.dp,
                vertical = if (inActiveTheater) 6.dp else 16.dp
            )
            .pointerInput(inActiveTheater) {
                if (!inActiveTheater) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                        if (ev.type == PointerEventType.Press) {
                            wakeTheaterChrome(true)
                        } else if (ev.type == PointerEventType.Move) {
                            wakeTheaterChrome(false)
                        }
                    }
                }
            }
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                if (inActiveTheater) wakeTheaterChrome(true)
                when (event.key) {
                    Key.Escape -> {
                        if (isTheaterMode) onTheaterModeChange(false) else onDismiss()
                        true
                    }
                    Key.Spacebar -> {
                        if (playingTapeId != null || ownedTapeIds.isNotEmpty()) {
                            onTogglePause()
                            true
                        } else false
                    }
                    Key.DirectionLeft -> {
                        if (playingTapeId != null) {
                            onSeekTo(syncedPositionMs - SEEK_STEP_MS)
                            true
                        } else false
                    }
                    Key.DirectionRight -> {
                        if (playingTapeId != null) {
                            onSeekTo(syncedPositionMs + SEEK_STEP_MS)
                            true
                        } else false
                    }
                    Key.F -> {
                        if (playingTapeId != null) {
                            onTheaterModeChange(!isTheaterMode)
                            true
                        } else false
                    }
                    Key.LeftBracket -> {
                        if (ownedTapeIds.size > 1) {
                            onStepAdjacentTape(-1)
                            true
                        } else false
                    }
                    Key.RightBracket -> {
                        if (ownedTapeIds.size > 1) {
                            onStepAdjacentTape(1)
                            true
                        } else false
                    }
                    else -> false
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val isWideBooth = maxWidth >= 720.dp && maxHeight >= 430.dp
        val activeAccent = activeFilm?.let { Color(it.accentHex) } ?: Color(0xFFFFB300)

        Surface(
            modifier = Modifier
                .testTag(testTag)
                .then(
                    if (inActiveTheater) {
                        Modifier
                            .widthIn(max = 1180.dp)
                            .fillMaxWidth(0.995f)
                            .fillMaxHeight(0.98f)
                    } else if (isWideBooth) {
                        Modifier
                            .widthIn(max = 980.dp)
                            .fillMaxWidth(0.96f)
                            .fillMaxHeight(0.90f)
                    } else {
                        Modifier
                            .widthIn(max = 560.dp)
                            .fillMaxWidth(0.98f)
                            .fillMaxHeight(0.93f)
                    }
                ),
            shape = RoundedCornerShape(if (inActiveTheater) 14.dp else 18.dp),
            color = if (inActiveTheater) Color(0xFF040507) else Color(0xFF13110F),
            border = BorderStroke(
                width = if (inActiveTheater) 1.dp else 1.5.dp,
                color = when {
                    inActiveTheater -> activeAccent.copy(alpha = if (theaterControlsVisible) 0.16f else 0f)
                    playingTapeId != null -> activeAccent.copy(alpha = 0.78f)
                    else -> Color(0xFFFFB300).copy(alpha = 0.65f)
                }
            ),
            shadowElevation = if (inActiveTheater) 24.dp else 18.dp
        ) {
            if (inActiveTheater) {
                // Frameless dark cinema screening room with auto-hiding floating header & transport dock
                TheaterScreeningRoom(
                    playingTapeId = requireNotNull(playingTapeId),
                    recoveredCount = ownedTapeIds.size,
                    totalCount = AstraCatalog.films.size,
                    isCollectionComplete = isCollectionComplete,
                    isPaused = isPaused,
                    positionMs = syncedPositionMs,
                    durationMs = syncedDurationMs,
                    audioLevel = syncedAudioLevel,
                    playbackMode = playbackMode,
                    canStepReels = ownedTapeIds.size > 1,
                    controlsVisible = theaterControlsVisible,
                    disableFlashes = disableFlashes,
                    onWakeChrome = { wakeTheaterChrome(true) },
                    onTogglePause = onTogglePause,
                    onSeekTo = onSeekTo,
                    onStepAdjacent = onStepAdjacentTape,
                    onCyclePlaybackMode = onCyclePlaybackMode,
                    onExitTheater = { onTheaterModeChange(false) },
                    onEject = {
                        onTheaterModeChange(false)
                        onStopTrack()
                    },
                    onDismiss = onDismiss,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = if (isWideBooth) 18.dp else 10.dp,
                            vertical = if (isWideBooth) 14.dp else 8.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(if (isWideBooth) 12.dp else 7.dp)
                ) {
                    ArchiveHeaderBar(
                        recoveredCount = ownedTapeIds.size,
                        totalCount = AstraCatalog.films.size,
                        isCollectionComplete = isCollectionComplete,
                        playbackMode = playbackMode,
                        isCompact = !isWideBooth,
                        onCyclePlaybackMode = onCyclePlaybackMode,
                        onDismiss = onDismiss
                    )

                    if (isWideBooth) {
                        val linerTapeId = inspectedTapeId ?: playingTapeId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Left Column: 4:3 CRT Monitor + Hardware VCR Transport + Hero Cassette Liner Notes
                            Column(
                                modifier = Modifier
                                    .weight(0.55f)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GreatFrontierCrtMonitor(
                                    playingTapeId = playingTapeId,
                                    isPaused = isPaused,
                                    positionMs = syncedPositionMs,
                                    durationMs = syncedDurationMs,
                                    audioLevel = syncedAudioLevel,
                                    playbackMode = playbackMode,
                                    canStepReels = ownedTapeIds.size > 1,
                                    showFullReelTitleInDeck = false,
                                    onTogglePause = onTogglePause,
                                    onSeekTo = onSeekTo,
                                    onStepAdjacent = onStepAdjacentTape,
                                    onEject = {
                                        onTheaterModeChange(false)
                                        onStopTrack()
                                    },
                                    onToggleFullscreen = if (playingTapeId != null) {
                                        { onTheaterModeChange(true) }
                                    } else null,
                                    isFullscreen = false,
                                    disableFlashes = disableFlashes,
                                    viewportMaxHeightFraction = 0.56f,
                                    modifier = Modifier.weight(1f, fill = false)
                                )

                                ArchivalLinerNotesCard(
                                    tapeId = linerTapeId,
                                    isOwned = linerTapeId != null && linerTapeId in ownedTapeIds,
                                    isScreened = linerTapeId != null && linerTapeId in screenedTapeIds,
                                    isPlaying = playingTapeId != null && playingTapeId == linerTapeId,
                                    cassettePainter = linerTapeId
                                        ?.takeIf { it in ownedTapeIds }
                                        ?.let { AstraCatalog.filmPresentations[it]?.cassetteAssetPath }
                                        ?.let { path -> cassettePainterFor?.invoke(path) }
                                )
                            }

                            // Right Column: Full-height 10-Slot Physical VHS Cassette Rack
                            CassetteRackPanel(
                                ownedTapeIds = ownedTapeIds,
                                screenedTapeIds = screenedTapeIds,
                                playingTapeId = playingTapeId,
                                isPaused = isPaused,
                                inspectedTapeId = inspectedTapeId,
                                cassettePainterFor = cassettePainterFor,
                                onSelectReel = { tapeId, cueId, isOwned ->
                                    inspectedTapeId = tapeId
                                    runCatching {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    if (isOwned) {
                                        if (playingTapeId == tapeId) {
                                            onTogglePause()
                                        } else {
                                            onPlayTrack(tapeId, cueId)
                                        }
                                    }
                                },
                                onEjectActive = onStopTrack,
                                isCompact = false,
                                modifier = Modifier
                                    .weight(0.45f)
                                    .fillMaxHeight()
                            )
                        }
                    } else {
                        // Phone Portrait / Compact Viewport:
                        // CRT + Transport above spacious scrollable Cassette Rack with inline expanded Liner Notes
                        GreatFrontierCrtMonitor(
                            playingTapeId = playingTapeId,
                            isPaused = isPaused,
                            positionMs = syncedPositionMs,
                            durationMs = syncedDurationMs,
                            audioLevel = syncedAudioLevel,
                            playbackMode = playbackMode,
                            canStepReels = ownedTapeIds.size > 1,
                            showFullReelTitleInDeck = false,
                            onTogglePause = onTogglePause,
                            onSeekTo = onSeekTo,
                            onStepAdjacent = onStepAdjacentTape,
                            onEject = {
                                onTheaterModeChange(false)
                                onStopTrack()
                            },
                            onToggleFullscreen = if (playingTapeId != null) {
                                { onTheaterModeChange(true) }
                            } else null,
                            isFullscreen = false,
                            isCompactLayout = true,
                            disableFlashes = disableFlashes
                        )

                        CassetteRackPanel(
                            ownedTapeIds = ownedTapeIds,
                            screenedTapeIds = screenedTapeIds,
                            playingTapeId = playingTapeId,
                            isPaused = isPaused,
                            inspectedTapeId = inspectedTapeId,
                            cassettePainterFor = cassettePainterFor,
                            onSelectReel = { tapeId, cueId, isOwned ->
                                inspectedTapeId = tapeId
                                runCatching {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                if (isOwned) {
                                    if (playingTapeId == tapeId) {
                                        onTogglePause()
                                    } else {
                                        onPlayTrack(tapeId, cueId)
                                    }
                                }
                            },
                            onEjectActive = onStopTrack,
                            isCompact = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArchiveHeaderBar(
    recoveredCount: Int,
    totalCount: Int,
    isCollectionComplete: Boolean,
    playbackMode: GreatFrontierPlaybackMode,
    isCompact: Boolean,
    onCyclePlaybackMode: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val modeAccent = when (playbackMode) {
        GreatFrontierPlaybackMode.SINGLE -> Color(0xFFFFC857)
        GreatFrontierPlaybackMode.MARATHON -> Color(0xFF7FE6FF)
        GreatFrontierPlaybackMode.LOOP -> Color(0xFFB39DDB)
    }
    if (isCompact) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "THE GREAT FRONTIER // FILM ARCHIVE",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        lineHeight = 14.sp,
                        letterSpacing = 0.4.sp
                    ),
                    color = Color(0xFFFFD54F),
                    maxLines = 2,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = Color.White.copy(alpha = 0.80f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isCollectionComplete) Color(0xFFFFB300).copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f),
                    border = BorderStroke(
                        1.dp,
                        if (isCollectionComplete) Color(0xFFFFD54F).copy(alpha = 0.75f) else Color.White.copy(alpha = 0.18f)
                    )
                ) {
                    Text(
                        text = "$recoveredCount/$totalCount REELS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        ),
                        color = if (isCollectionComplete) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.82f),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                VcrPillButton(
                    label = "MODE: ${playbackMode.shortLabel}",
                    accent = modeAccent,
                    onClick = onCyclePlaybackMode
                )
            }
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "THE GREAT FRONTIER // FILM ARCHIVE",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp
                    ),
                    color = Color(0xFFFFD54F),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isCollectionComplete) {
                        "ASTRA ANALOG SCREENING BOOTH · COMPLETE 10-REEL COLLECTION RESTORED"
                    } else {
                        "ASTRA ANALOG SCREENING BOOTH · RECOVERED VHS REELS ($recoveredCount / $totalCount)"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.8.sp
                    ),
                    color = if (isCollectionComplete) Color(0xFFFFD54F).copy(alpha = 0.88f) else Color.White.copy(alpha = 0.54f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = if (isCollectionComplete) Color(0xFFFFB300).copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f),
                    border = BorderStroke(
                        1.dp,
                        if (isCollectionComplete) Color(0xFFFFD54F).copy(alpha = 0.75f) else Color.White.copy(alpha = 0.18f)
                    )
                ) {
                    Text(
                        text = "$recoveredCount/$totalCount REELS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        ),
                        color = if (isCollectionComplete) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.82f),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }

                VcrPillButton(
                    label = "MODE: ${playbackMode.shortLabel}",
                    accent = modeAccent,
                    onClick = onCyclePlaybackMode
                )

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * True frameless dark screening room for Theater Mode.
 * Eliminates nested hardware bezel cards so the 4:3 CRT glass owns the dark room,
 * while floating header and VCR transport chrome auto-hide after 3 seconds of idle.
 */
@Composable
private fun TheaterScreeningRoom(
    playingTapeId: String,
    recoveredCount: Int,
    totalCount: Int,
    isCollectionComplete: Boolean,
    isPaused: Boolean,
    positionMs: Long,
    durationMs: Long,
    audioLevel: Float?,
    playbackMode: GreatFrontierPlaybackMode,
    canStepReels: Boolean,
    controlsVisible: Boolean,
    disableFlashes: Boolean,
    onWakeChrome: () -> Unit,
    onTogglePause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onStepAdjacent: (Int) -> Unit,
    onCyclePlaybackMode: () -> Unit,
    onExitTheater: () -> Unit,
    onEject: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF040507))
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Fixed-height top slot so the CRT never shifts or resizes when header auto-hides
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(tween(220)),
                exit = fadeOut(tween(420))
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xD9090B0E),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ArchiveHeaderBar(
                        recoveredCount = recoveredCount,
                        totalCount = totalCount,
                        isCollectionComplete = isCollectionComplete,
                        playbackMode = playbackMode,
                        isCompact = false,
                        onCyclePlaybackMode = onCyclePlaybackMode,
                        onDismiss = onDismiss,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Maximized frameless 4:3 CRT glass + fixed-slot auto-hiding bottom transport dock
        GreatFrontierCrtMonitor(
            playingTapeId = playingTapeId,
            isPaused = isPaused,
            positionMs = positionMs,
            durationMs = durationMs,
            audioLevel = audioLevel,
            playbackMode = playbackMode,
            canStepReels = canStepReels,
            showFullReelTitleInDeck = true,
            framelessTheater = true,
            theaterControlsVisible = controlsVisible,
            onScreenTapped = onWakeChrome,
            onTogglePause = onTogglePause,
            onSeekTo = onSeekTo,
            onStepAdjacent = onStepAdjacent,
            onEject = onEject,
            onToggleFullscreen = onExitTheater,
            isFullscreen = true,
            disableFlashes = disableFlashes,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        )
    }
}

@Composable
private fun ArchivalLinerNotesCard(
    tapeId: String?,
    isOwned: Boolean,
    isScreened: Boolean,
    isPlaying: Boolean,
    cassettePainter: Painter?
) {
    val film = tapeId?.let { AstraCatalog.filmPresentations[it] }
    val accent = film?.let { Color(it.accentHex) } ?: Color(0xFFFFB300)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF181512),
        border = BorderStroke(1.dp, if (isOwned) accent.copy(alpha = 0.44f) else Color.White.copy(alpha = 0.12f))
    ) {
        if (!isOwned || film == null) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CassetteArtBadge(
                    painter = null,
                    accent = accent,
                    channelNumber = film?.channelNumber ?: 0,
                    isOwned = false,
                    isPlaying = false,
                    sizeDp = 64
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.42f),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = film?.let {
                                "REEL ${it.channelNumber.toString().padStart(2, '0')} // UNRECOVERED CASSETTE"
                            } ?: "SELECT A RECOVERED REEL",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White.copy(alpha = 0.62f)
                        )
                    }
                    Text(
                        text = "Search hidden caches across the sectors to recover missing Great Frontier analog reels.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.44f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Hero 88dp showcase of the custom isometric VHS cassette artwork
                CassetteArtBadge(
                    painter = cassettePainter,
                    accent = accent,
                    channelNumber = film.channelNumber,
                    isOwned = true,
                    isPlaying = isPlaying,
                    sizeDp = 88
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "REEL ${film.channelNumber.toString().padStart(2, '0')} · ${film.displayTitle}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isScreened) {
                            ScreenedStampBadge()
                        }
                    }
                    Text(
                        text = film.settingLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.86f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = film.provenanceNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.54f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun CassetteRackPanel(
    ownedTapeIds: Set<String>,
    screenedTapeIds: Set<String>,
    playingTapeId: String?,
    isPaused: Boolean,
    inspectedTapeId: String?,
    cassettePainterFor: (@Composable (String) -> Painter?)?,
    onSelectReel: (tapeId: String, cueId: String, isOwned: Boolean) -> Unit,
    onEjectActive: () -> Unit,
    isCompact: Boolean,
    modifier: Modifier = Modifier
) {
    val screenedOwnedCount = remember(ownedTapeIds, screenedTapeIds) {
        ownedTapeIds.count { it in screenedTapeIds }
    }
    val listState = rememberLazyListState()
    LaunchedEffect(playingTapeId) {
        if (playingTapeId != null) {
            val idx = AstraCatalog.films.indexOfFirst { it.first == playingTapeId }
            if (idx >= 3) {
                runCatching { listState.animateScrollToItem((idx - 1).coerceAtLeast(0)) }
            }
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CASSETTE RACK",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                ),
                color = Color(0xFFFFD54F).copy(alpha = 0.82f)
            )
            Text(
                text = "SCREENED $screenedOwnedCount/${ownedTapeIds.size}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp
                ),
                color = Color.White.copy(alpha = 0.50f)
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("great-frontier-cassette-rack"),
            verticalArrangement = Arrangement.spacedBy(7.dp),
            contentPadding = PaddingValues(bottom = 6.dp)
        ) {
            items(AstraCatalog.films, key = { it.first }) { (tapeId, cueId, _) ->
                val film = AstraCatalog.filmPresentations[tapeId] ?: return@items
                val isOwned = tapeId in ownedTapeIds
                val isPlaying = playingTapeId == tapeId
                val isScreened = tapeId in screenedTapeIds
                val isInspected = inspectedTapeId == tapeId
                val showInlineNotes = isCompact && isInspected
                val accent = Color(film.accentHex)
                val painter = if (isOwned) cassettePainterFor?.invoke(film.cassetteAssetPath) else null
                val reelNum = film.channelNumber.toString().padStart(2, '0')

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vhs-rack-slot-$tapeId")
                        .clip(RoundedCornerShape(11.dp))
                        .then(
                            if (!isOwned) {
                                Modifier.semantics {
                                    contentDescription = "Reel $reelNum unrecovered cassette"
                                }
                            } else Modifier
                        )
                        .clickable(role = Role.Button) {
                            onSelectReel(tapeId, cueId, isOwned)
                        },
                    shape = RoundedCornerShape(11.dp),
                    color = when {
                        isPlaying -> Color(0xFF282015)
                        isOwned && isInspected -> Color(0xFF201C18)
                        isOwned -> Color(0xFF1A1714)
                        isInspected -> Color(0xFF171514)
                        else -> Color(0xFF11100F)
                    },
                    border = BorderStroke(
                        width = if (isPlaying) 1.5.dp else 1.dp,
                        color = when {
                            isPlaying -> accent
                            isOwned && isInspected -> accent.copy(alpha = 0.60f)
                            isOwned -> Color(0xFFFFB300).copy(alpha = 0.32f)
                            isInspected -> Color.White.copy(alpha = 0.26f)
                            else -> Color.White.copy(alpha = 0.08f)
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = if (isCompact) 8.dp else 9.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CassetteArtBadge(
                                painter = painter,
                                accent = accent,
                                channelNumber = film.channelNumber,
                                isOwned = isOwned,
                                isPlaying = isPlaying,
                                sizeDp = if (isCompact) 48 else 48
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isOwned) {
                                            "REEL $reelNum · ${AstraCatalog.formatDurationMmSs(film.durationMs)}"
                                        } else {
                                            "SLOT $reelNum"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        ),
                                        color = if (isOwned) accent.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.30f)
                                    )
                                    if (isOwned && isScreened) {
                                        ScreenedStampBadge(iconOnly = isCompact)
                                    }
                                }

                                Text(
                                    text = if (isOwned) film.displayTitle else "[Unrecovered Cassette]",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = when {
                                        isPlaying -> Color.White
                                        isOwned -> Color(0xFFFFE7B3)
                                        isInspected -> Color.White.copy(alpha = 0.48f)
                                        else -> Color.White.copy(alpha = 0.30f)
                                    },
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (isOwned) {
                                if (isPlaying) {
                                    if (isCompact) {
                                        VcrPillButton(
                                            label = if (isPaused) "RESUME" else "PAUSE",
                                            accent = accent,
                                            onClick = { onSelectReel(tapeId, cueId, true) }
                                        )
                                    } else {
                                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            VcrPillButton(
                                                label = if (isPaused) "RESUME" else "PAUSE",
                                                accent = accent,
                                                onClick = { onSelectReel(tapeId, cueId, true) }
                                            )
                                            VcrPillButton(
                                                label = "STOP",
                                                accent = Color(0xFFFF7A70),
                                                onClick = onEjectActive
                                            )
                                        }
                                    }
                                } else {
                                    VcrPillButton(
                                        label = "WATCH",
                                        accent = Color(0xFFFFD54F),
                                        onClick = { onSelectReel(tapeId, cueId, true) }
                                    )
                                }
                            } else {
                                Text(
                                    text = "LOCKED",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 10.sp
                                    ),
                                    color = Color.White.copy(alpha = if (isInspected) 0.42f else 0.24f),
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }
                        }

                        // Inline Liner Notes expansion on compact/phone layout (zero separate middle card, zero stacked ellipses)
                        if (showInlineNotes) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(if (isOwned) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.10f))
                            )
                            if (isOwned) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = film.settingLine,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.88f)
                                    )
                                    Text(
                                        text = film.provenanceNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.56f)
                                    )
                                }
                            } else {
                                Text(
                                    text = "Search hidden caches across the sectors to recover this missing Great Frontier analog reel.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.48f)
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
private fun ScreenedStampBadge(iconOnly: Boolean = false) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF80F2D8).copy(alpha = 0.14f))
            .padding(horizontal = if (iconOnly) 4.dp else 5.dp, vertical = 1.5.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = "Screened",
            tint = Color(0xFF80F2D8),
            modifier = Modifier.size(10.dp)
        )
        if (!iconOnly) {
            Text(
                text = "SCREENED",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.5.sp
                ),
                color = Color(0xFF80F2D8),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun CassetteArtBadge(
    painter: Painter?,
    accent: Color,
    channelNumber: Int,
    isOwned: Boolean,
    isPlaying: Boolean,
    sizeDp: Int
) {
    val corner = if (sizeDp >= 72) 11.dp else 9.dp
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(corner))
            .background(
                if (isOwned) {
                    Brush.radialGradient(
                        listOf(accent.copy(alpha = if (isPlaying) 0.30f else 0.16f), Color(0xFF0B0A09))
                    )
                } else {
                    Brush.verticalGradient(listOf(Color(0xFF0B0A0A), Color(0xFF080707)))
                }
            )
            .border(
                width = 1.dp,
                color = if (isOwned) accent.copy(alpha = if (isPlaying) 0.75f else 0.36f) else Color.White.copy(alpha = 0.10f),
                shape = RoundedCornerShape(corner)
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isOwned && painter != null) {
            Image(
                painter = painter,
                contentDescription = "VHS Reel ${channelNumber.toString().padStart(2, '0')}",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (sizeDp >= 72) 3.dp else 2.dp)
            )
        } else {
            // Molded empty VHS cassette recess silhouette (or procedural fallback when no asset loader supplied)
            Canvas(modifier = Modifier.fillMaxSize().padding(if (sizeDp >= 64) 10.dp else 7.dp)) {
                val cw = size.width
                val ch = size.height * 0.64f
                val top = (size.height - ch) * 0.5f
                val tint = if (isOwned) accent.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.16f)
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(0f, top),
                    size = Size(cw, ch),
                    cornerRadius = CornerRadius(3f, 3f),
                    style = Stroke(width = 1.3f)
                )
                val r = ch * 0.22f
                drawCircle(tint, radius = r, center = Offset(cw * 0.26f, top + ch * 0.52f), style = Stroke(1.1f))
                drawCircle(tint, radius = r, center = Offset(cw * 0.74f, top + ch * 0.52f), style = Stroke(1.1f))
            }
        }
    }
}

/**
 * Shared Retro 4:3 CRT VHS Screening Monitor for The Great Frontier film archive.
 * Renders a tactile spaceship CRT with blue-screen VIDEO 1 tracking boot, scanlines,
 * phosphor vignette, 4.5s auto-fading opening title leader slate, 10 Appalachian sci-fi
 * multi-act procedural cinema scenes, live engine-synced VCR OSD timecode, anatomically
 * accurate tape-transferring cassette reels, drag-and-tap progress scrubber, and VCR transport.
 */
@Composable
fun GreatFrontierCrtMonitor(
    playingTapeId: String?,
    onEject: () -> Unit,
    onToggleFullscreen: (() -> Unit)? = null,
    isFullscreen: Boolean = false,
    posterPainter: Painter? = null,
    cassettePainter: Painter? = null,
    isPaused: Boolean = false,
    positionMs: Long? = null,
    durationMs: Long? = null,
    audioLevel: Float? = null,
    playbackMode: GreatFrontierPlaybackMode = GreatFrontierPlaybackMode.SINGLE,
    canStepReels: Boolean = false,
    showFullReelTitleInDeck: Boolean = true,
    framelessTheater: Boolean = false,
    theaterControlsVisible: Boolean = true,
    onScreenTapped: (() -> Unit)? = null,
    onTogglePause: (() -> Unit)? = null,
    onSeekTo: ((Long) -> Unit)? = null,
    onStepAdjacent: ((Int) -> Unit)? = null,
    isCompactLayout: Boolean = false,
    viewportMaxHeightFraction: Float = 1f,
    modifier: Modifier = Modifier,
    disableFlashes: Boolean = false
) {
    val presentation = remember(playingTapeId) {
        playingTapeId?.let { AstraCatalog.filmPresentations[it] }
    }

    // Boot state when a new tape is inserted: 0 = blue screen, 1 = tracking snow, 2 = locked signal
    var bootStage by remember(playingTapeId) { mutableIntStateOf(if (playingTapeId != null) 0 else 2) }
    var internalElapsedMs by remember(playingTapeId) { mutableLongStateOf(0L) }
    var osdWakeGeneration by remember(playingTapeId) { mutableIntStateOf(0) }
    var showTapSlate by remember(playingTapeId) { mutableStateOf(false) }

    LaunchedEffect(playingTapeId, isPaused) {
        if (playingTapeId == null) {
            bootStage = 2
            internalElapsedMs = 0L
            return@LaunchedEffect
        }
        if (bootStage < 2) {
            bootStage = 0
            delay(340L)
            bootStage = 1
            delay(380L)
            bootStage = 2
        }
        while (true) {
            delay(250L)
            if (!isPaused) {
                internalElapsedMs += 250L
            }
        }
    }

    LaunchedEffect(osdWakeGeneration) {
        if (osdWakeGeneration <= 0) return@LaunchedEffect
        showTapSlate = true
        delay(OSD_POPUP_VISIBLE_MS)
        showTapSlate = false
    }

    val effectivePosMs = (positionMs ?: internalElapsedMs).coerceAtLeast(0L)
    val effectiveDurMs = (durationMs?.takeIf { it > 0L } ?: presentation?.durationMs ?: 0L).coerceAtLeast(0L)
    val progress = if (effectiveDurMs > 0L) {
        (effectivePosMs.toFloat() / effectiveDurMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    // Show opening title slate for the first 4.5s after tracking lock, then fade out cleanly
    val showOpeningLeader = presentation != null && bootStage == 2 && internalElapsedMs < LEADER_SLATE_VISIBLE_MS
    val leaderAlpha by animateFloatAsState(
        targetValue = if (showOpeningLeader || showTapSlate) 1f else 0f,
        animationSpec = tween(durationMillis = 520),
        label = "vhs_leader_alpha"
    )

    val slotLoadProgress by animateFloatAsState(
        targetValue = if (presentation != null) 1f else 0f,
        animationSpec = tween(durationMillis = 420),
        label = "vhs_slot_insert"
    )

    val motion = rememberInfiniteTransition(label = "vhs_crt_motion")
    val rawPhase by motion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vhs_phase"
    )
    val rawFastPhase by motion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vhs_fast_phase"
    )
    val phase = if (isPaused) 0.35f else rawPhase
    val fastPhase = if (isPaused) 0.25f else rawFastPhase

    val accent = presentation?.let { Color(it.accentHex) } ?: Color(0xFFFFB300)
    val secondary = presentation?.let { Color(it.secondaryHex) } ?: Color(0xFF1A222E)

    val screenViewport: @Composable (Modifier) -> Unit = { screenModifier ->
        Box(
            modifier = screenModifier
                .testTag("great-frontier-crt-screen")
                .clip(RoundedCornerShape(if (framelessTheater) 12.dp else 10.dp))
                .background(Color(0xFF05070A))
                .border(
                    width = 1.dp,
                    color = if (framelessTheater) accent.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(if (framelessTheater) 12.dp else 10.dp)
                )
                .then(
                    if (presentation != null) {
                        Modifier.clickable {
                            osdWakeGeneration += 1
                            onScreenTapped?.invoke()
                        }
                    } else Modifier
                )
        ) {
            when {
                presentation == null -> {
                    StandbyCrtCanvas(phase = rawPhase, modifier = Modifier.fillMaxSize())
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "AV-1 // NO CASSETTE",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.6.sp
                            ),
                            color = Color(0xFF7BE4FF).copy(alpha = 0.76f)
                        )
                        Text(
                            text = "Select a recovered reel from the rack",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.50f),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                bootStage == 0 -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF0A2E8C))
                            .padding(14.dp)
                    ) {
                        Text(
                            text = "VIDEO 1\nAUTO TRACKING...",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp
                            ),
                            color = Color(0xFF9EFFA8),
                            modifier = Modifier.align(Alignment.TopStart)
                        )
                    }
                }

                bootStage == 1 -> {
                    VhsTrackingStaticCanvas(
                        fastPhase = if (disableFlashes) 0f else rawFastPhase,
                        accent = accent,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                else -> {
                    if (posterPainter != null) {
                        Image(
                            painter = posterPainter,
                            contentDescription = presentation.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        GreatFrontierFilmSceneCanvas(
                            theme = presentation.visualTheme,
                            progress = progress,
                            isPaused = isPaused,
                            audioLevel = audioLevel,
                            isTheaterMode = isFullscreen,
                            disableFlashes = disableFlashes,
                            accent = accent,
                            secondary = secondary,
                            phase = phase,
                            fastPhase = fastPhase,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Auto-fading Analog Feature Title Leader Slate (never permanently blocks the picture)
                    if (posterPainter == null && leaderAlpha > 0.01f) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(horizontal = 14.dp, vertical = 22.dp)
                                .alpha(leaderAlpha)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xCC06080C))
                                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = presentation.subtitle,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        letterSpacing = 1.5.sp,
                                        fontSize = 9.sp
                                    ),
                                    color = accent.copy(alpha = 0.90f)
                                )
                                Text(
                                    text = presentation.title,
                                    style = (if (isFullscreen) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleSmall).copy(
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 1.6.sp
                                    ),
                                    color = Color.White.copy(alpha = 0.96f)
                                )
                            }
                        }
                    }

                    // Top Overscan VCR OSD (PLAY  SP / PAUSE  SP + CH 0X  01:42 / 04:48)
                    val showOsd = !framelessTheater || theaterControlsVisible || isPaused || leaderAlpha > 0.05f
                    if (showOsd) {
                        val posFormatted = AstraCatalog.formatDurationMmSs(effectivePosMs)
                        val durFormatted = if (effectiveDurMs > 0L) {
                            " / ${AstraCatalog.formatDurationMmSs(effectiveDurMs)}"
                        } else ""
                        val blinkOn = isPaused || rawFastPhase < 0.72f

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Canvas(Modifier.size(8.dp)) {
                                    if (isPaused) {
                                        val barW = size.width * 0.30f
                                        drawRect(Color(0xFFFFD54F), topLeft = Offset(0f, 0f), size = Size(barW, size.height))
                                        drawRect(Color(0xFFFFD54F), topLeft = Offset(size.width - barW, 0f), size = Size(barW, size.height))
                                    } else if (blinkOn) {
                                        val triangle = Path().apply {
                                            moveTo(0f, 0f)
                                            lineTo(size.width, size.height / 2f)
                                            lineTo(0f, size.height)
                                            close()
                                        }
                                        drawPath(triangle, Color(0xFF9EFFA8).copy(alpha = 0.92f))
                                    }
                                }
                                Text(
                                    text = if (isPaused) "PAUSE  SP" else "PLAY  SP",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    ),
                                    color = if (isPaused) Color(0xFFFFD54F) else Color(0xFF9EFFA8).copy(alpha = 0.92f)
                                )
                            }
                            Text(
                                text = "CH ${presentation.channelNumber.toString().padStart(2, '0')}  $posFormatted$durFormatted",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                color = Color(0xFF9EFFA8).copy(alpha = 0.92f)
                            )
                        }
                    }
                }
            }

            CrtScanlineOverlay(
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    val transportSection: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (presentation != null && effectiveDurMs > 0L) {
                TapeProgressScrubber(
                    progress = progress,
                    accent = accent,
                    enabled = onSeekTo != null,
                    onScrubFraction = { frac ->
                        onSeekTo?.invoke((frac.coerceIn(0f, 0.995f) * effectiveDurMs).toLong())
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    presentation == null -> Color(0xFFFF5252).copy(alpha = 0.55f)
                                    isPaused -> Color(0xFFFFD54F)
                                    else -> Color(0xFF69F0AE)
                                }
                            )
                    )
                    if (presentation != null) {
                        AnimatedVisibility(
                            visible = slotLoadProgress > 0.1f,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            SpinningCassetteReels(
                                fastPhase = fastPhase,
                                tapeProgress = progress,
                                isPaused = isPaused,
                                accent = accent
                            )
                        }
                    }
                    val deckReadout = when {
                        presentation == null -> "DECK STANDBY"
                        showFullReelTitleInDeck ->
                            "REEL ${presentation.channelNumber.toString().padStart(2, '0')}: ${presentation.title}"
                        isPaused ->
                            "DECK PAUSED · REEL ${presentation.channelNumber.toString().padStart(2, '0')} · SP"
                        else ->
                            "DECK ACTIVE · REEL ${presentation.channelNumber.toString().padStart(2, '0')} · SP"
                    }
                    Text(
                        text = deckReadout,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (presentation != null) accent else Color.White.copy(alpha = 0.50f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (presentation != null && onTogglePause == null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onToggleFullscreen != null) {
                            VcrPillButton(
                                label = if (isFullscreen) "BOOTH" else "THEATER",
                                accent = Color(0xFF7BE4FF),
                                onClick = onToggleFullscreen
                            )
                        }
                        VcrPillButton(
                            label = "EJECT",
                            accent = Color(0xFFFF7A70),
                            onClick = onEject
                        )
                    }
                }
            }

            if (presentation != null && onTogglePause != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(if (isCompactLayout) 4.dp else 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (canStepReels && onStepAdjacent != null) {
                            VcrTransportIconButton(
                                icon = Icons.Filled.SkipPrevious,
                                contentDescription = "Previous Reel",
                                accent = Color.White.copy(alpha = 0.82f),
                                compact = isCompactLayout,
                                onClick = { onStepAdjacent(-1) }
                            )
                        }
                        if (onSeekTo != null) {
                            VcrTransportIconButton(
                                icon = Icons.Filled.FastRewind,
                                contentDescription = "Rewind 15 seconds",
                                accent = Color.White.copy(alpha = 0.82f),
                                compact = isCompactLayout,
                                onClick = { onSeekTo(effectivePosMs - SEEK_STEP_MS) }
                            )
                        }
                        VcrTransportIconButton(
                            icon = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                            contentDescription = if (isPaused) "Resume Reel" else "Pause Reel",
                            accent = accent,
                            emphasized = true,
                            compact = isCompactLayout,
                            onClick = onTogglePause
                        )
                        if (onSeekTo != null) {
                            VcrTransportIconButton(
                                icon = Icons.Filled.FastForward,
                                contentDescription = "Fast Forward 15 seconds",
                                accent = Color.White.copy(alpha = 0.82f),
                                compact = isCompactLayout,
                                onClick = { onSeekTo(effectivePosMs + SEEK_STEP_MS) }
                            )
                        }
                        if (canStepReels && onStepAdjacent != null) {
                            VcrTransportIconButton(
                                icon = Icons.Filled.SkipNext,
                                contentDescription = "Next Reel",
                                accent = Color.White.copy(alpha = 0.82f),
                                compact = isCompactLayout,
                                onClick = { onStepAdjacent(1) }
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(if (isCompactLayout) 4.dp else 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onToggleFullscreen != null) {
                            VcrPillButton(
                                label = if (isFullscreen) "BOOTH" else "THEATER",
                                accent = Color(0xFF7BE4FF),
                                onClick = onToggleFullscreen
                            )
                        }
                        VcrPillButton(
                            label = "EJECT",
                            accent = Color(0xFFFF7A70),
                            onClick = onEject
                        )
                    }
                }
            }
        }
    }

    if (framelessTheater) {
        if (onTogglePause == null && !theaterControlsVisible) {
            // Pure frameless CRT viewport (e.g. visual contact-sheet cells)
            screenViewport(
                modifier
                    .fillMaxWidth()
                    .aspectRatio(1.48f)
            )
        } else {
            // Pure dark screening room layout: height-safe maximized CRT + fixed-slot auto-hiding dock
            Column(
                modifier = modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 880.dp)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val targetRatio = 1.48f
                    val availW = maxWidth
                    val availH = maxHeight
                    val (crtW, crtH) = if (availH > 0.dp && availW / availH > targetRatio) {
                        (availH * targetRatio) to availH
                    } else {
                        availW to (availW / targetRatio)
                    }
                    screenViewport(Modifier.size(crtW, crtH))
                }

                Box(
                    modifier = Modifier
                        .widthIn(max = 860.dp)
                        .fillMaxWidth()
                        .height(94.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = theaterControlsVisible,
                        enter = fadeIn(tween(220)),
                        exit = fadeOut(tween(420))
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xD90A0B0E),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                                transportSection()
                            }
                        }
                    }
                }
            }
        }
    } else {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF0D0C0B),
            border = BorderStroke(
                1.25.dp,
                if (presentation != null) accent.copy(alpha = 0.68f) else Color.White.copy(alpha = 0.16f)
            ),
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (isCompactLayout) 8.dp else 10.dp),
                verticalArrangement = Arrangement.spacedBy(if (isCompactLayout) 6.dp else 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val aspect = when {
                    isFullscreen -> 1.48f
                    isCompactLayout -> 1.92f
                    viewportMaxHeightFraction < 1f -> 1.50f
                    else -> 4f / 3f
                }
                screenViewport(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspect)
                )
                transportSection()
            }
        }
    }
}

@Composable
private fun TapeProgressScrubber(
    progress: Float,
    accent: Color,
    enabled: Boolean,
    onScrubFraction: (Float) -> Unit
) {
    val clamped = progress.coerceIn(0f, 1f)
    var dragX by remember { mutableFloatStateOf(0f) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(20.dp)
            .testTag("vhs-progress-scrubber")
            .then(
                if (enabled) {
                    Modifier
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                if (size.width > 0) {
                                    onScrubFraction((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                                }
                            }
                        }
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragStart = { startOffset ->
                                    dragX = startOffset.x
                                    if (size.width > 0) {
                                        onScrubFraction((dragX / size.width.toFloat()).coerceIn(0f, 1f))
                                    }
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    dragX += dragAmount
                                    if (size.width > 0) {
                                        onScrubFraction((dragX / size.width.toFloat()).coerceIn(0f, 1f))
                                    }
                                }
                            )
                        }
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(6.dp)) {
            val w = size.width
            val h = size.height
            drawRoundRect(
                color = Color.White.copy(alpha = 0.12f),
                size = Size(w, h),
                cornerRadius = CornerRadius(3f, 3f)
            )
            // Subtle story-act ticks at 25%, 65%, and 90%
            listOf(0.25f, 0.65f, 0.90f).forEach { tick ->
                val tx = w * tick
                drawLine(
                    color = Color.White.copy(alpha = 0.22f),
                    start = Offset(tx, 0f),
                    end = Offset(tx, h),
                    strokeWidth = 1f
                )
            }
            val fillW = (w * clamped).coerceAtLeast(2f)
            drawRoundRect(
                color = accent.copy(alpha = 0.88f),
                size = Size(fillW, h),
                cornerRadius = CornerRadius(3f, 3f)
            )
            drawCircle(
                color = Color.White,
                radius = h * 0.78f,
                center = Offset(fillW.coerceIn(3f, (w - 3f).coerceAtLeast(3f)), h * 0.5f)
            )
        }
    }
}

@Composable
private fun VcrTransportIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    accent: Color,
    emphasized: Boolean = false,
    compact: Boolean = false,
    onClick: () -> Unit
) {
    val btnWidth = when {
        compact && emphasized -> 31.dp
        compact -> 26.dp
        emphasized -> 38.dp
        else -> 32.dp
    }
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = if (emphasized) accent.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, if (emphasized) accent.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.18f)),
        modifier = Modifier
            .size(width = btnWidth, height = if (compact) 26.dp else 28.dp)
            .clip(RoundedCornerShape(7.dp))
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = accent,
                modifier = Modifier.size(if (emphasized) 17.dp else 15.dp)
            )
        }
    }
}

@Composable
internal fun VcrPillButton(
    label: String,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = accent.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            ),
            color = accent,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
        )
    }
}

/**
 * Anatomically accurate VHS cassette reels: magnetic tape pack transfers smoothly from the
 * left supply spool to the right take-up spool as [tapeProgress] advances from 0f to 1f.
 */
@Composable
private fun SpinningCassetteReels(
    fastPhase: Float,
    tapeProgress: Float,
    isPaused: Boolean,
    accent: Color
) {
    val p = tapeProgress.coerceIn(0f, 1f)
    Canvas(modifier = Modifier.size(width = 36.dp, height = 14.dp)) {
        val outerR = size.height * 0.46f
        val hubR = outerR * 0.36f
        val cy = size.height * 0.5f
        val leftX = outerR + 1.5f
        val rightX = size.width - outerR - 1.5f
        val baseAngle = if (isPaused) 0.4f else fastPhase * 2f * PI.toFloat()

        // Left supply pack shrinks while right take-up pack grows
        val leftPackR = hubR + (outerR - hubR) * (1f - p * 0.78f)
        val rightPackR = hubR + (outerR - hubR) * (0.22f + p * 0.78f)

        val reels = listOf(Triple(leftX, leftPackR, 1f), Triple(rightX, rightPackR, 0.92f))
        reels.forEach { (cx, packR, speedScale) ->
            drawCircle(
                color = accent.copy(alpha = 0.24f),
                radius = packR,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = accent.copy(alpha = 0.75f),
                radius = outerR,
                center = Offset(cx, cy),
                style = Stroke(1.1f)
            )
            drawCircle(
                color = accent.copy(alpha = 0.92f),
                radius = hubR,
                center = Offset(cx, cy),
                style = Stroke(1.1f)
            )
            val angle = baseAngle * speedScale
            for (spoke in 0 until 3) {
                val a = angle + spoke * (2f * PI.toFloat() / 3f)
                drawLine(
                    color = accent.copy(alpha = 0.95f),
                    start = Offset(cx, cy),
                    end = Offset(cx + cos(a) * (outerR * 0.80f), cy + sin(a) * (outerR * 0.80f)),
                    strokeWidth = 1.2f
                )
            }
        }
        drawLine(
            color = Color.White.copy(alpha = 0.42f),
            start = Offset(leftX, cy + outerR * 0.82f),
            end = Offset(rightX, cy + outerR * 0.82f),
            strokeWidth = 1f
        )
    }
}

@Composable
private fun StandbyCrtCanvas(phase: Float, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF121C26), Color(0xFF06090D)),
                center = Offset(size.width * 0.5f, size.height * 0.5f),
                radius = size.width * 0.7f
            )
        )
        val cy = size.height * 0.5f
        val sweepX = size.width * phase
        drawLine(
            color = Color(0xFF5CE1E6).copy(alpha = 0.16f),
            start = Offset(0f, cy),
            end = Offset(size.width, cy),
            strokeWidth = 1.5f
        )
        drawCircle(
            color = Color(0xFF7BE4FF).copy(alpha = 0.45f),
            radius = 3.5f,
            center = Offset(sweepX, cy)
        )
    }
}

@Composable
private fun VhsTrackingStaticCanvas(fastPhase: Float, accent: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawRect(Color(0xFF0E1116))
        val bandCount = 38
        val bandH = size.height / bandCount
        for (i in 0 until bandCount) {
            val seed = ((i * 97 + (fastPhase * 1000f).toInt() * 31) % 100) / 100f
            val alpha = 0.08f + seed * 0.48f
            val color = if (i % 9 == 0) accent.copy(alpha = alpha * 0.5f) else Color.White.copy(alpha = alpha)
            drawRect(
                color = color,
                topLeft = Offset(0f, i * bandH),
                size = Size(size.width, bandH * 0.85f)
            )
        }
        val tearY = size.height * (1f - fastPhase)
        drawRect(
            color = Color.White.copy(alpha = 0.62f),
            topLeft = Offset(0f, tearY),
            size = Size(size.width, size.height * 0.06f)
        )
    }
}

@Composable
private fun CrtScanlineOverlay(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val step = 5f
        var y = 0f
        while (y < h) {
            drawLine(
                color = Color.Black.copy(alpha = 0.21f),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.4f
            )
            y += step
        }
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color.Transparent,
                    0.75f to Color.Transparent,
                    1.0f to Color.Black.copy(alpha = 0.58f)
                ),
                center = Offset(w * 0.5f, h * 0.5f),
                radius = maxOf(w, h) * 0.68f
            )
        )
    }
}
