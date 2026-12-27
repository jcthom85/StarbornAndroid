package com.example.starborn.ui.arcade

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.starborn.feature.exploration.presentation.AstraArcadeCabinetPresentation
import com.example.starborn.feature.exploration.presentation.AstraArcadeStatusUi
import com.example.starborn.feature.exploration.presentation.AstraCatalog
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Unified cross-platform Astra Arcade Lounge & Prize Dispenser hub.
 * Matches the tactile CRT quality of The Great Frontier VHS Screening Booth across
 * Android Phone Portrait, Tablet, and Desktop 2-Column Parlor viewports.
 */
@Composable
fun AstraArcadeLoungeDialog(
    games: List<AstraArcadeStatusUi>,
    tokenBalance: Int,
    prizesAvailable: Boolean,
    backdropPainter: Painter? = null,
    dispenserPainter: Painter? = null,
    disableFlashes: Boolean = false,
    launchInstalledOnCardTap: Boolean = true,
    onLaunchCabinet: (String) -> Unit,
    onOpenPrizes: () -> Unit,
    onClose: () -> Unit,
    testTag: String = "astra-recreation-console",
    modifier: Modifier = Modifier
) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.66f))
                .padding(horizontal = 12.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            AstraArcadeLoungeSurface(
                games = games,
                tokenBalance = tokenBalance,
                prizesAvailable = prizesAvailable,
                backdropPainter = backdropPainter,
                dispenserPainter = dispenserPainter,
                disableFlashes = disableFlashes,
                isFullScreenParlor = false,
                launchInstalledOnCardTap = launchInstalledOnCardTap,
                onLaunchCabinet = onLaunchCabinet,
                onOpenPrizes = onOpenPrizes,
                onClose = onClose,
                testTag = testTag
            )
        }
    }
}

@Composable
fun AstraArcadeLoungeSurface(
    games: List<AstraArcadeStatusUi>,
    tokenBalance: Int,
    prizesAvailable: Boolean,
    backdropPainter: Painter? = null,
    dispenserPainter: Painter? = null,
    disableFlashes: Boolean = false,
    isFullScreenParlor: Boolean = false,
    launchInstalledOnCardTap: Boolean = false,
    selectedIndexExternal: Int? = null,
    onSelectedIndexChange: ((Int) -> Unit)? = null,
    onInspectCue: (() -> Unit)? = null,
    onLaunchCabinet: (String) -> Unit,
    onOpenPrizes: (() -> Unit)? = null,
    onClose: () -> Unit,
    testTag: String = "astra-recreation-console",
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val entries = remember(games) {
        if (games.isNotEmpty()) {
            games
        } else {
            AstraCatalog.arcades.map { def ->
                AstraArcadeStatusUi(
                    id = def.id,
                    title = def.title,
                    worldHint = def.worldHint,
                    discovered = false,
                    installed = false,
                    highScore = 0,
                    claimedTiers = emptySet()
                )
            }
        }
    }

    var internalSelectedIndex by remember(entries.size) {
        val firstPlayable = entries.indexOfFirst { it.installed }.takeIf { it >= 0 }
            ?: entries.indexOfFirst { it.discovered }.takeIf { it >= 0 }
            ?: 0
        mutableIntStateOf(firstPlayable.coerceIn(0, (entries.size - 1).coerceAtLeast(0)))
    }
    val selectedIndex = (selectedIndexExternal ?: internalSelectedIndex)
        .coerceIn(0, (entries.size - 1).coerceAtLeast(0))
    val setSelectedIndex: (Int) -> Unit = { idx ->
        val clamped = idx.coerceIn(0, (entries.size - 1).coerceAtLeast(0))
        internalSelectedIndex = clamped
        onSelectedIndexChange?.invoke(clamped)
    }

    val selectedEntry = entries.getOrNull(selectedIndex)
    val selectedPresentation = selectedEntry?.let { AstraCatalog.arcadePresentations[it.id] }
    val selectedAccent = when {
        selectedEntry?.installed == true -> selectedPresentation?.let { Color(it.accentHex) } ?: ArcadePanelAccent
        selectedEntry?.discovered == true -> Color(0xFFFFC857)
        else -> ArcadePanelAccent
    }

    val installedCount = entries.count { it.installed }
    val totalCount = entries.size.coerceAtLeast(1)
    val combinedHighScore = entries.sumOf { it.highScore }

    val motion = rememberInfiniteTransition(label = "arcade_lounge_attract")
    val rawPhase by motion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "arcade_attract_phase"
    )
    val phase = if (disableFlashes) 0.32f else rawPhase

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        if (!isFullScreenParlor) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .then(
                if (isFullScreenParlor) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier
                        .widthIn(max = 1040.dp)
                        .fillMaxWidth(0.97f)
                        .fillMaxHeight(0.92f)
                }
            )
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (isFullScreenParlor || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.Escape -> {
                        onClose()
                        true
                    }
                    Key.DirectionUp, Key.W -> {
                        if (entries.isNotEmpty()) {
                            setSelectedIndex((selectedIndex - 1 + entries.size) % entries.size)
                            onInspectCue?.invoke()
                            true
                        } else false
                    }
                    Key.DirectionDown, Key.S -> {
                        if (entries.isNotEmpty()) {
                            setSelectedIndex((selectedIndex + 1) % entries.size)
                            onInspectCue?.invoke()
                            true
                        } else false
                    }
                    Key.Enter, Key.Spacebar -> {
                        if (selectedEntry?.installed == true) {
                            onLaunchCabinet(selectedEntry.id)
                            true
                        } else false
                    }
                    else -> false
                }
            }
    ) {
        val isWideLounge = maxWidth >= 740.dp && maxHeight >= 440.dp

        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag(testTag),
            shape = if (isFullScreenParlor) RoundedCornerShape(0.dp) else RoundedCornerShape(18.dp),
            color = Color(0xFF07101A),
            border = if (isFullScreenParlor) null else BorderStroke(1.5.dp, selectedAccent.copy(alpha = 0.65f)),
            shadowElevation = if (isFullScreenParlor) 0.dp else 20.dp
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (backdropPainter != null) {
                    Image(
                        painter = backdropPainter,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = 0.22f,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xDC060E18),
                                    Color(0xEE081320),
                                    Color(0xF8050A12)
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = if (isWideLounge) 18.dp else 11.dp,
                            vertical = if (isWideLounge) 14.dp else 9.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(if (isWideLounge) 12.dp else 8.dp)
                ) {
                    ArcadeLoungeHeaderBar(
                        installedCount = installedCount,
                        totalCount = totalCount,
                        tokenBalance = tokenBalance,
                        combinedHighScore = combinedHighScore,
                        prizesAvailable = prizesAvailable,
                        isCompact = !isWideLounge,
                        onClose = onClose
                    )

                    if (prizesAvailable && onOpenPrizes != null) {
                        PrizeDispenserBanner(
                            tokenBalance = tokenBalance,
                            dispenserPainter = dispenserPainter,
                            isCompact = !isWideLounge,
                            onClick = onOpenPrizes
                        )
                    }

                    if (isWideLounge) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Left Column: 6-Bay Cabinet Directory
                            CabinetDirectoryPanel(
                                entries = entries,
                                selectedIndex = selectedIndex,
                                installedCount = installedCount,
                                totalCount = totalCount,
                                isCompact = false,
                                phase = phase,
                                onSelectCard = { index, entry ->
                                    setSelectedIndex(index)
                                    onInspectCue?.invoke()
                                    runCatching { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                                    if (launchInstalledOnCardTap && entry.installed) {
                                        onLaunchCabinet(entry.id)
                                    }
                                },
                                onInspectOnly = { index ->
                                    setSelectedIndex(index)
                                    onInspectCue?.invoke()
                                },
                                onLaunchInstalled = onLaunchCabinet,
                                modifier = Modifier
                                    .weight(0.45f)
                                    .fillMaxHeight()
                            )

                            // Right Column: Live Animated CRT Attract Showcase & Mission Briefing
                            if (selectedEntry != null) {
                                CabinetShowcasePanel(
                                    entry = selectedEntry,
                                    presentation = selectedPresentation,
                                    bayIndex = selectedIndex,
                                    phase = phase,
                                    onLaunch = {
                                        if (selectedEntry.installed) {
                                            onLaunchCabinet(selectedEntry.id)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(0.55f)
                                        .fillMaxHeight()
                                )
                            }
                        }
                    } else {
                        // Compact Phone Portrait: Live Mini Attract Strip + Scrollable Cabinet Rack with Inline Briefing
                        if (selectedEntry != null) {
                            CompactAttractBanner(
                                entry = selectedEntry,
                                presentation = selectedPresentation,
                                bayIndex = selectedIndex,
                                phase = phase,
                                onLaunch = {
                                    if (selectedEntry.installed) onLaunchCabinet(selectedEntry.id)
                                }
                            )
                        }

                        CabinetDirectoryPanel(
                            entries = entries,
                            selectedIndex = selectedIndex,
                            installedCount = installedCount,
                            totalCount = totalCount,
                            isCompact = true,
                            phase = phase,
                            onSelectCard = { index, entry ->
                                setSelectedIndex(index)
                                onInspectCue?.invoke()
                                runCatching { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                                if (entry.installed) {
                                    onLaunchCabinet(entry.id)
                                }
                            },
                            onInspectOnly = { index ->
                                setSelectedIndex(index)
                                onInspectCue?.invoke()
                                runCatching { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                            },
                            onLaunchInstalled = onLaunchCabinet,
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
private fun ArcadeLoungeHeaderBar(
    installedCount: Int,
    totalCount: Int,
    tokenBalance: Int,
    combinedHighScore: Int,
    prizesAvailable: Boolean,
    isCompact: Boolean,
    onClose: () -> Unit
) {
    if (isCompact) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ASTRA RECREATION LOUNGE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.5.sp,
                            letterSpacing = 1.2.sp
                        ),
                        color = ArcadePanelAccent.copy(alpha = 0.85f)
                    )
                    Text(
                        text = "Arcade Cabinets",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
                TextButton(
                    onClick = onClose,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("Close", color = ArcadePanelAccent, fontWeight = FontWeight.SemiBold)
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArcadeTelemetryBadge(
                    label = "$installedCount/$totalCount ONLINE",
                    accent = if (installedCount > 0) ArcadePanelAccent else Color(0xFFFFB830)
                )
                if (prizesAvailable) {
                    ArcadeTokenChip(tokenBalance = tokenBalance)
                }
                if (combinedHighScore > 0) {
                    ArcadeTelemetryBadge(
                        label = "%,d PTS".format(combinedHighScore),
                        accent = Color(0xFF7BE4FF)
                    )
                }
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "ASTRA RECREATION LOUNGE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    ),
                    color = ArcadePanelAccent.copy(alpha = 0.88f)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Arcade Cabinets",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = "·  SECTOR-9 RESTORATION BAY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 0.9.sp
                        ),
                        color = Color.White.copy(alpha = 0.50f)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArcadeTelemetryBadge(
                    label = "$installedCount / $totalCount ONLINE",
                    accent = if (installedCount > 0) ArcadePanelAccent else Color(0xFFFFB830)
                )
                if (prizesAvailable || tokenBalance > 0) {
                    ArcadeTokenChip(tokenBalance = tokenBalance)
                }
                if (combinedHighScore > 0) {
                    ArcadeTelemetryBadge(
                        label = "TOTAL %,d PTS".format(combinedHighScore),
                        accent = Color(0xFF7BE4FF)
                    )
                }
                TextButton(
                    onClick = onClose,
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.80f),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Close", color = Color.White.copy(alpha = 0.90f), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun ArcadeTelemetryBadge(
    label: String,
    accent: Color
) {
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            ),
            color = accent,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun ArcadeTokenChip(tokenBalance: Int) {
    val gold = Color(0xFFFFD54F)
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = gold.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, gold.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Canvas(modifier = Modifier.size(12.dp)) {
                val r = size.minDimension * 0.46f
                val c = Offset(size.width * 0.5f, size.height * 0.5f)
                drawCircle(gold.copy(alpha = 0.28f), radius = r, center = c)
                drawCircle(gold, radius = r, center = c, style = Stroke(1.3f))
                drawCircle(gold, radius = r * 0.42f, center = c)
            }
            Text(
                text = "Tokens: $tokenBalance",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp
                ),
                color = gold
            )
        }
    }
}

@Composable
private fun PrizeDispenserBanner(
    tokenBalance: Int,
    dispenserPainter: Painter?,
    isCompact: Boolean,
    onClick: () -> Unit
) {
    val gold = Color(0xFFFFC857)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(11.dp),
        color = Color(0xFF19150C),
        border = BorderStroke(1.dp, gold.copy(alpha = 0.62f)),
        modifier = Modifier
            .fillMaxWidth()
            .pointerHoverIcon(PointerIcon.Hand)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = if (isCompact) 8.dp else 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (isCompact) 34.dp else 38.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF282011))
                    .border(1.dp, gold.copy(alpha = 0.5f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (dispenserPainter != null) {
                    Image(
                        painter = dispenserPainter,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Canvas(modifier = Modifier.size(20.dp)) {
                        drawRoundRect(
                            color = gold,
                            topLeft = Offset(2f, 2f),
                            size = Size(size.width - 4f, size.height - 4f),
                            cornerRadius = CornerRadius(3f, 3f),
                            style = Stroke(1.5f)
                        )
                        drawLine(gold, Offset(5f, size.height * 0.48f), Offset(size.width - 5f, size.height * 0.48f), 1.3f)
                        drawCircle(ArcadePanelAccent, radius = 2.4f, center = Offset(size.width * 0.5f, size.height * 0.27f))
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = "Arcade Prize Dispenser",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = gold
                )
                Text(
                    text = if (tokenBalance >= 2) {
                        "Redeem $tokenBalance tokens for mods, cyber-visors, relics & field supplies"
                    } else {
                        "Earn tokens from Bronze / Silver / Gold tiers and high-score runs"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFE5D5B5).copy(alpha = 0.80f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(6.dp),
                color = gold.copy(alpha = 0.20f),
                border = BorderStroke(1.dp, gold.copy(alpha = 0.72f))
            ) {
                Text(
                    text = "REDEEM",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    ),
                    color = gold,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun CompactAttractBanner(
    entry: AstraArcadeStatusUi,
    presentation: AstraArcadeCabinetPresentation?,
    bayIndex: Int,
    phase: Float,
    onLaunch: () -> Unit
) {
    val accent = when {
        entry.installed -> presentation?.let { Color(it.accentHex) } ?: ArcadePanelAccent
        entry.discovered -> Color(0xFFFFC857)
        else -> Color(0xFF6B859E)
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF0A1420),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(9.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AstraArcadeAttractCrt(
                cabinetId = entry.id,
                isInstalled = entry.installed,
                isDiscovered = entry.discovered,
                bayNumber = presentation?.bayNumber ?: (bayIndex + 1),
                accent = accent,
                phase = phase,
                compact = true,
                modifier = Modifier
                    .width(116.dp)
                    .aspectRatio(1.42f)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                val bayNum = (presentation?.bayNumber ?: (bayIndex + 1)).toString().padStart(2, '0')
                Text(
                    text = when {
                        entry.installed -> "CABINET $bayNum · ${presentation?.genre ?: "ONLINE"}"
                        entry.discovered -> "CABINET $bayNum · REPAIR REQUIRED"
                        else -> "CABINET BAY $bayNum · OFFLINE"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp
                    ),
                    color = accent
                )
                Text(
                    text = if (entry.installed || entry.discovered) entry.title.uppercase() else "[UNDISCOVERED CABINET]",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.5.sp,
                        letterSpacing = 0.4.sp
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        entry.installed -> presentation?.touchControlsHint ?: "Tap cabinet below to launch"
                        entry.discovered -> "Craft ${presentation?.requiredPartName ?: "repaired core"} in Menu → Tinker"
                        entry.worldHint.isNotBlank() -> "Signal trace: ${entry.worldHint}"
                        else -> "Recover damaged logic boards across explored sectors"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.68f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (entry.installed) {
                Surface(
                    onClick = onLaunch,
                    shape = RoundedCornerShape(8.dp),
                    color = accent,
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Launch ${entry.title}",
                        tint = Color(0xFF041018),
                        modifier = Modifier.padding(7.dp).size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CabinetDirectoryPanel(
    entries: List<AstraArcadeStatusUi>,
    selectedIndex: Int,
    installedCount: Int,
    totalCount: Int,
    isCompact: Boolean,
    phase: Float,
    onSelectCard: (Int, AstraArcadeStatusUi) -> Unit,
    onInspectOnly: (Int) -> Unit,
    onLaunchInstalled: (String) -> Unit,
    modifier: Modifier = Modifier
) {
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
                text = "CABINET DIRECTORY",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp
                ),
                color = Color(0xFF8FB0C4)
            )
            Text(
                text = "Restored cabinets ($installedCount/$totalCount)",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                ),
                color = ArcadePanelAccent
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("astra-arcade-directory-list"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 6.dp)
        ) {
            itemsIndexed(entries, key = { idx, g -> "${g.id}_$idx" }) { index, game ->
                val presentation = AstraCatalog.arcadePresentations[game.id]
                val isSelected = index == selectedIndex
                val bayNum = (presentation?.bayNumber ?: (index + 1)).toString().padStart(2, '0')
                val accent = when {
                    game.installed -> presentation?.let { Color(it.accentHex) } ?: arcadeMarqueeColor(game.id)
                    game.discovered -> Color(0xFFFFC857)
                    else -> Color(0xFF5D7890)
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cabinet-card-${game.id}")
                        .clip(RoundedCornerShape(12.dp))
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable(role = Role.Button) {
                            onSelectCard(index, game)
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = when {
                        isSelected && game.installed -> accent.copy(alpha = 0.14f)
                        game.installed -> Color(0xFF0E1B28)
                        isSelected && game.discovered -> Color(0xFF231C10)
                        game.discovered -> Color(0xFF19150E)
                        isSelected -> Color(0xFF101923)
                        else -> Color(0xFF0B121A)
                    },
                    border = BorderStroke(
                        width = if (isSelected) 1.75.dp else 1.dp,
                        color = when {
                            isSelected -> accent
                            game.installed -> accent.copy(alpha = 0.48f)
                            game.discovered -> Color(0xFFFFC857).copy(alpha = 0.36f)
                            else -> Color.White.copy(alpha = 0.09f)
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 11.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ArcadeCabinetEmblemBadge(
                                cabinetId = game.id,
                                bayNumber = bayNum,
                                isInstalled = game.installed,
                                isDiscovered = game.discovered,
                                accent = accent,
                                phase = phase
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
                                        text = when {
                                            game.installed -> "BAY $bayNum · ${presentation?.genre ?: "ARCADE"}"
                                            game.discovered -> "BAY $bayNum · LOGIC BOARD FOUND"
                                            else -> "BAY $bayNum · OFFLINE"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.5.sp
                                        ),
                                        color = if (game.installed || game.discovered) accent.copy(alpha = 0.90f) else Color.White.copy(alpha = 0.36f)
                                    )
                                }

                                Text(
                                    text = if (game.installed || game.discovered) {
                                        game.title
                                    } else {
                                        "Cabinet $bayNum — Undiscovered"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = when {
                                        game.installed -> Color.White
                                        game.discovered -> Color(0xFFFFE49C)
                                        else -> Color.White.copy(alpha = 0.44f)
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                when {
                                    game.installed -> {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (game.highScore > 0) "HI %,d".format(game.highScore) else "UNPLAYED",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 10.sp
                                                ),
                                                color = if (game.highScore > 0) Color(0xFFFFD54F) else Color(0xFF9AB6CC)
                                            )
                                            listOf(
                                                "BRONZE" to Color(0xFFCD7F32),
                                                "SILVER" to Color(0xFFC8D2E0),
                                                "GOLD" to Color(0xFFFFD54F)
                                            ).forEach { (tier, tint) ->
                                                val earned = tier in game.claimedTiers
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = if (earned) tint.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.04f),
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (earned) tint.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.12f)
                                                    )
                                                ) {
                                                    Text(
                                                        text = tier.first().toString(),
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFamily = FontFamily.Monospace,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 9.5.sp
                                                        ),
                                                        color = if (earned) tint else Color.White.copy(alpha = 0.28f),
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    game.discovered -> {
                                        Text(
                                            text = "Repair ${presentation?.requiredPartName ?: "core"} in Menu → Tinker to install.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFD7C6A3),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    game.worldHint.isNotBlank() -> {
                                        Text(
                                            text = "Signal trace: ${game.worldHint}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.36f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            if (game.installed) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isCompact) {
                                        IconButton(
                                            onClick = { onInspectOnly(index) },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Info,
                                                contentDescription = "Inspect ${game.title}",
                                                tint = if (isSelected) accent else Color.White.copy(alpha = 0.55f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = { onLaunchInstalled(game.id) },
                                        shape = RoundedCornerShape(7.dp),
                                        color = accent.copy(alpha = 0.20f),
                                        border = BorderStroke(1.dp, accent.copy(alpha = 0.78f)),
                                        modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                                    ) {
                                        Text(
                                            text = "Play",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = accent,
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = if (game.discovered) "REPAIR" else "LOCKED",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.5.sp
                                    ),
                                    color = if (game.discovered) Color(0xFFFFC857) else Color.White.copy(alpha = 0.26f)
                                )
                            }
                        }

                        // Inline expansion on Phone Portrait for the inspected cabinet (tier targets & rules)
                        if (isCompact && isSelected && (game.installed || game.discovered) && presentation != null) {
                            HorizontalDivider(color = accent.copy(alpha = 0.22f))
                            Text(
                                text = presentation.synopsis,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.84f)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                presentation.tiers.forEach { tier ->
                                    val claimed = tier.tierId in game.claimedTiers || game.highScore >= tier.threshold
                                    val tierColor = when (tier.tierId) {
                                        "BRONZE" -> Color(0xFFCD7F32)
                                        "SILVER" -> Color(0xFFC8D2E0)
                                        else -> Color(0xFFFFD54F)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (claimed) tierColor.copy(alpha = 0.16f) else Color(0xFF08111B),
                                        border = BorderStroke(1.dp, if (claimed) tierColor else Color.White.copy(alpha = 0.12f)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = tier.tierId,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 8.5.sp
                                                ),
                                                color = tierColor
                                            )
                                            Text(
                                                text = "%,d".format(tier.threshold),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 9.5.sp
                                                ),
                                                color = if (claimed) Color.White else Color.White.copy(alpha = 0.65f)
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

@Composable
private fun CabinetShowcasePanel(
    entry: AstraArcadeStatusUi,
    presentation: AstraArcadeCabinetPresentation?,
    bayIndex: Int,
    phase: Float,
    onLaunch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bayNum = (presentation?.bayNumber ?: (bayIndex + 1)).toString().padStart(2, '0')
    val isRevealed = entry.installed || entry.discovered
    val accent = when {
        entry.installed -> presentation?.let { Color(it.accentHex) } ?: ArcadePanelAccent
        entry.discovered -> Color(0xFFFFC857)
        else -> Color(0xFF5D7890)
    }
    val marqueeBg = if (isRevealed && presentation != null) Color(presentation.marqueeHex) else Color(0xFF0B141E)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF09131E),
        border = BorderStroke(1.5.dp, accent.copy(alpha = if (entry.installed) 0.68f else 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Illuminated Arcade Cabinet Marquee
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = marqueeBg,
                border = BorderStroke(1.25.dp, accent.copy(alpha = 0.80f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = when {
                                entry.installed -> "CABINET #$bayNum · ${presentation?.genre ?: "ARCADE"}"
                                entry.discovered -> "CABINET #$bayNum · WORKBENCH RESTORATION"
                                else -> "CABINET BAY #$bayNum · UNRECOVERED"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.1.sp
                            ),
                            color = accent
                        )
                        Text(
                            text = if (isRevealed) entry.title.uppercase() else "OFFLINE CABINET BAY",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isRevealed && presentation != null) {
                                presentation.subtitle
                            } else {
                                "No logic board installed in this Astra recreation bay"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (entry.installed) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF060E16),
                            border = BorderStroke(
                                1.dp,
                                if (entry.highScore > 0) Color(0xFFFFD54F).copy(alpha = 0.75f) else Color.White.copy(alpha = 0.16f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = "HIGH SCORE",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 8.5.sp,
                                        letterSpacing = 1.sp
                                    ),
                                    color = if (entry.highScore > 0) Color(0xFFFFD54F) else Color(0xFF7B9AB0)
                                )
                                Text(
                                    text = if (entry.highScore > 0) "%,d".format(entry.highScore) else "—",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // Live Procedural CRT Attract-Mode Monitor
            AstraArcadeAttractCrt(
                cabinetId = entry.id,
                isInstalled = entry.installed,
                isDiscovered = entry.discovered,
                bayNumber = presentation?.bayNumber ?: (bayIndex + 1),
                accent = accent,
                phase = phase,
                compact = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
            )

            // Scrollable Briefing, Tactical Rules, Tier Rewards & Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isRevealed && presentation != null) {
                    Text(
                        text = presentation.synopsis,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFDCEAF5),
                        lineHeight = 18.sp
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        presentation.gameplayRules.forEach { rule ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 6.dp)
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                                Text(
                                    text = rule,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFB5CEE0),
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }

                    // Score Targets & Gear Rewards
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presentation.tiers.forEach { tier ->
                            val claimed = tier.tierId in entry.claimedTiers || entry.highScore >= tier.threshold
                            val tierColor = when (tier.tierId) {
                                "BRONZE" -> Color(0xFFCD7F32)
                                "SILVER" -> Color(0xFFC8D2E0)
                                else -> Color(0xFFFFD54F)
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (claimed) tierColor.copy(alpha = 0.14f) else Color(0xFF060E17),
                                border = BorderStroke(
                                    1.dp,
                                    if (claimed) tierColor.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.12f)
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (claimed) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = null,
                                                tint = tierColor,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                        Text(
                                            text = "${tier.tierId} · %,d".format(tier.threshold),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 9.5.sp
                                            ),
                                            color = tierColor
                                        )
                                    }
                                    Text(
                                        text = tier.rewardSummary,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                        color = Color.White.copy(alpha = if (claimed) 0.88f else 0.62f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF060D15),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "CONTROLS // ${presentation.desktopControlsHint}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            ),
                            color = Color(0xFF9AC2DC),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF060D15),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.42f),
                                modifier = Modifier.size(20.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "CABINET BAY #$bayNum // OFFLINE",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White.copy(alpha = 0.72f)
                                )
                                Text(
                                    text = if (entry.worldHint.isNotBlank()) {
                                        "Signal trace detected in ${entry.worldHint}. Recover the damaged cabinet logic board and restore its core at the Tinkering Workbench."
                                    } else {
                                        "Search unexplored sectors for salvaged Sector-9 arcade logic boards to bring this bay online."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.52f)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Action Bar
            when {
                entry.installed -> {
                    Button(
                        onClick = onLaunch,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = Color(0xFF041018)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .pointerHoverIcon(PointerIcon.Hand)
                            .testTag("launch-cabinet-button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "INSERT TOKEN & LAUNCH RUN [Enter]",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp
                            )
                        )
                    }
                }

                entry.discovered -> {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF1D160B),
                        border = BorderStroke(1.25.dp, Color(0xFFFFC857).copy(alpha = 0.75f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "CABINET OFFLINE — WORKBENCH REPAIR REQUIRED",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color(0xFFFFC857)
                            )
                            Text(
                                text = "Recovered ${presentation?.requiredPartName ?: "logic board"}. Repair the cabinet core in Menu → Tinker to unlock play.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFFE4B5)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Custom vector cabinet emblem badge (zero platform-inconsistent emoji glyphs).
 */
@Composable
private fun ArcadeCabinetEmblemBadge(
    cabinetId: String,
    bayNumber: String,
    isInstalled: Boolean,
    isDiscovered: Boolean,
    accent: Color,
    phase: Float
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(
                if (isInstalled) {
                    Brush.radialGradient(listOf(accent.copy(alpha = 0.28f), Color(0xFF071019)))
                } else {
                    Brush.verticalGradient(listOf(Color(0xFF0C141D), Color(0xFF080E15)))
                }
            )
            .border(
                width = 1.dp,
                color = when {
                    isInstalled -> accent.copy(alpha = 0.72f)
                    isDiscovered -> Color(0xFFFFC857).copy(alpha = 0.45f)
                    else -> Color.White.copy(alpha = 0.12f)
                },
                shape = RoundedCornerShape(9.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        if (!isInstalled && !isDiscovered) {
            Text(
                text = bayNumber,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White.copy(alpha = 0.28f)
            )
        } else {
            Canvas(modifier = Modifier.size(26.dp)) {
                val w = size.width
                val h = size.height
                val tint = if (isInstalled) accent else Color(0xFFFFC857).copy(alpha = 0.75f)
                when (cabinetId) {
                    "deep_mine_asteroid_drill" -> {
                        // Mining probe + drill beam
                        val hull = Path().apply {
                            moveTo(w * 0.5f, h * 0.12f)
                            lineTo(w * 0.78f, h * 0.54f)
                            lineTo(w * 0.22f, h * 0.54f)
                            close()
                        }
                        drawPath(hull, tint.copy(alpha = 0.30f))
                        drawPath(hull, tint, style = Stroke(1.6f))
                        drawLine(tint, Offset(w * 0.24f, h * 0.56f), Offset(w * 0.14f, h * 0.74f), 1.6f)
                        drawLine(tint, Offset(w * 0.76f, h * 0.56f), Offset(w * 0.86f, h * 0.74f), 1.6f)
                        drawLine(Color(0xFF7FE6FF), Offset(w * 0.5f, h * 0.56f), Offset(w * 0.5f, h * 0.90f), 2.0f)
                    }
                    "canopy_hopper" -> {
                        // Lilypad + bog hoppereyes silhouette
                        drawArc(
                            color = tint,
                            startAngle = 25f,
                            sweepAngle = 310f,
                            useCenter = false,
                            topLeft = Offset(w * 0.14f, h * 0.20f),
                            size = Size(w * 0.72f, h * 0.64f),
                            style = Stroke(1.7f)
                        )
                        drawCircle(tint, radius = 2.6f, center = Offset(w * 0.38f, h * 0.42f))
                        drawCircle(tint, radius = 2.6f, center = Offset(w * 0.62f, h * 0.42f))
                    }
                    "spire_infiltrator" -> {
                        // Cyber diamond packet + circuit nodes
                        val diamond = Path().apply {
                            moveTo(w * 0.5f, h * 0.14f)
                            lineTo(w * 0.84f, h * 0.5f)
                            lineTo(w * 0.5f, h * 0.86f)
                            lineTo(w * 0.16f, h * 0.5f)
                            close()
                        }
                        drawPath(diamond, tint.copy(alpha = 0.26f))
                        drawPath(diamond, tint, style = Stroke(1.6f))
                        drawCircle(Color.White, radius = 2.2f, center = Offset(w * 0.5f, h * 0.5f))
                    }
                    "slag_catcher" -> {
                        // Foundry crucible cup + molten drop
                        val cup = Path().apply {
                            moveTo(w * 0.16f, h * 0.54f)
                            lineTo(w * 0.84f, h * 0.54f)
                            lineTo(w * 0.70f, h * 0.86f)
                            lineTo(w * 0.30f, h * 0.86f)
                            close()
                        }
                        drawPath(cup, tint.copy(alpha = 0.28f))
                        drawPath(cup, tint, style = Stroke(1.6f))
                        drawCircle(Color(0xFFFFE082), radius = 3.2f, center = Offset(w * 0.5f, h * (0.24f + 0.08f * sin(phase * 2f * PI).toFloat())))
                    }
                    "orbital_defense" -> {
                        // Starfighter delta wing
                        val jet = Path().apply {
                            moveTo(w * 0.5f, h * 0.12f)
                            lineTo(w * 0.86f, h * 0.78f)
                            lineTo(w * 0.5f, h * 0.64f)
                            lineTo(w * 0.14f, h * 0.78f)
                            close()
                        }
                        drawPath(jet, tint.copy(alpha = 0.28f))
                        drawPath(jet, tint, style = Stroke(1.6f))
                    }
                    else -> {
                        // Harmonic Pulse waveform + 4 lane nodes
                        val wave = Path().apply {
                            moveTo(w * 0.10f, h * 0.52f)
                            quadraticTo(w * 0.32f, h * 0.14f, w * 0.50f, h * 0.52f)
                            quadraticTo(w * 0.68f, h * 0.90f, w * 0.90f, h * 0.52f)
                        }
                        drawPath(wave, tint, style = Stroke(1.8f, cap = StrokeCap.Round))
                        drawCircle(Color(0xFF7FE6FF), radius = 2.2f, center = Offset(w * 0.5f, h * 0.52f))
                    }
                }
            }
        }
    }
}

/**
 * Live procedural CRT attract-mode preview for the 6 Astra Arcade cabinets.
 */
@Composable
internal fun AstraArcadeAttractCrt(
    cabinetId: String,
    isInstalled: Boolean,
    isDiscovered: Boolean,
    bayNumber: Int,
    accent: Color,
    phase: Float,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clipToBounds()
            .background(Color(0xFF04080E))
            .border(1.dp, accent.copy(alpha = if (isInstalled) 0.45f else 0.20f), RoundedCornerShape(10.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            when {
                !isInstalled && !isDiscovered -> {
                    drawRect(
                        Brush.radialGradient(
                            listOf(Color(0xFF0E1824), Color(0xFF04070C)),
                            center = Offset(w * 0.5f, h * 0.5f),
                            radius = w * 0.65f
                        )
                    )
                    val sweepY = h * phase
                    drawLine(
                        color = Color(0xFF63E6FF).copy(alpha = 0.16f),
                        start = Offset(0f, sweepY),
                        end = Offset(w, sweepY),
                        strokeWidth = 1.5f
                    )
                }

                !isInstalled && isDiscovered -> {
                    drawRect(
                        Brush.verticalGradient(listOf(Color(0xFF1A1308), Color(0xFF090704)))
                    )
                    val gridStep = 18f
                    var gx = 0f
                    while (gx < w) {
                        drawLine(Color(0x22FFC857), Offset(gx, 0f), Offset(gx, h), 1f)
                        gx += gridStep
                    }
                    val pulse = 0.45f + 0.35f * abs(sin(phase * 2f * PI).toFloat())
                    drawRoundRect(
                        color = Color(0xFFFFC857).copy(alpha = pulse),
                        topLeft = Offset(w * 0.26f, h * 0.26f),
                        size = Size(w * 0.48f, h * 0.48f),
                        cornerRadius = CornerRadius(6f, 6f),
                        style = Stroke(1.6f)
                    )
                }

                else -> {
                    drawCabinetAttractScene(cabinetId, w, h, accent, phase)
                }
            }

            // Full-height CRT scanlines + phosphor corner vignette
            var sy = 0f
            while (sy < h) {
                drawLine(Color.Black.copy(alpha = 0.22f), Offset(0f, sy), Offset(w, sy), 1.3f)
                sy += 4.5f
            }
            drawRect(
                Brush.radialGradient(
                    0.0f to Color.Transparent,
                    0.74f to Color.Transparent,
                    1.0f to Color.Black.copy(alpha = 0.55f),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = maxOf(w, h) * 0.68f
                )
            )
        }

        if (!compact) {
            val osdText = when {
                isInstalled -> "ATTRACT MODE // FREE PLAY"
                isDiscovered -> "DIAGNOSTIC // CORE UNINSTALLED"
                else -> "BAY 0$bayNumber // NO SIGNAL"
            }
            Text(
                text = osdText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp,
                    letterSpacing = 1.1.sp
                ),
                color = when {
                    isInstalled -> Color(0xFF9EFFA8).copy(alpha = 0.88f)
                    isDiscovered -> Color(0xFFFFC857).copy(alpha = 0.90f)
                    else -> Color.White.copy(alpha = 0.45f)
                },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }
}

private fun DrawScope.drawCabinetAttractScene(
    cabinetId: String,
    w: Float,
    h: Float,
    accent: Color,
    phase: Float
) {
    when (cabinetId) {
        "deep_mine_asteroid_drill" -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF1F140C), Color(0xFF0B0705))))
            // Cavern ceiling stalactites & rock walls
            val ceiling = Path().apply {
                moveTo(0f, 0f)
                lineTo(0f, h * 0.24f)
                lineTo(w * 0.14f, h * 0.12f)
                lineTo(w * 0.28f, h * 0.26f)
                lineTo(w * 0.44f, h * 0.10f)
                lineTo(w * 0.62f, h * 0.22f)
                lineTo(w * 0.80f, h * 0.11f)
                lineTo(w, h * 0.25f)
                lineTo(w, 0f)
                close()
            }
            drawPath(ceiling, Color(0xFF140D08))
            val floorY = h * 0.81f
            val terrain = Path().apply {
                moveTo(0f, h)
                lineTo(0f, floorY - h * 0.10f)
                lineTo(w * 0.22f, floorY)
                lineTo(w * 0.54f, floorY)
                lineTo(w * 0.66f, floorY - h * 0.08f)
                lineTo(w * 0.74f, floorY)
                lineTo(w * 0.92f, floorY)
                lineTo(w, floorY - h * 0.07f)
                lineTo(w, h)
                close()
            }
            drawPath(terrain, Color(0xFF2B1B11))
            // Primary gold mineral pad + optional cyan fissure vein
            drawLine(accent, Offset(w * 0.24f, floorY), Offset(w * 0.52f, floorY), 3.2f)
            drawLine(Color(0xFF00E5FF), Offset(w * 0.75f, floorY), Offset(w * 0.91f, floorY), 3.2f)
            // Floating cyan fuel pod
            drawCircle(Color(0x4400E5FF), radius = 8f, center = Offset(w * 0.20f, h * 0.46f))
            drawCircle(Color(0xFF00E5FF), radius = 3.6f, center = Offset(w * 0.20f, h * 0.46f))
            // Descending mining probe with thruster plume & approach laser
            val probeX = w * (0.38f + 0.08f * sin(phase * 2f * PI).toFloat())
            val probeY = h * (0.45f + 0.10f * cos(phase * 2f * PI).toFloat())
            drawLine(Color(0x5590F0B8), Offset(probeX, probeY + 12f), Offset(probeX, floorY - 3f), 1.2f)
            drawLine(Color(0xFFFF7A45), Offset(probeX, probeY + 10f), Offset(probeX, probeY + 23f), 3.5f)
            val hull = Path().apply {
                moveTo(probeX, probeY - 10f)
                lineTo(probeX + 9f, probeY + 6f)
                lineTo(probeX - 9f, probeY + 6f)
                close()
            }
            drawPath(hull, Color(0xFF5A4A32))
            drawPath(hull, accent, style = Stroke(1.6f))
            drawCircle(accent, radius = 3.5f, center = Offset(probeX, probeY))
            // Falling molten slag meteor + laser warning line
            val slagY = (phase * h * 1.15f) % h
            drawLine(Color(0x33FF5252), Offset(w * 0.68f, 0f), Offset(w * 0.68f, floorY), 1.2f)
            drawCircle(Color(0xFFFF7043), radius = 5.5f, center = Offset(w * 0.68f, slagY))
            drawCircle(Color(0xFFFFE082), radius = 2.2f, center = Offset(w * 0.68f, slagY))
        }

        "canopy_hopper" -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF07231C), Color(0xFF051318), Color(0xFF0B1F14))))
            // River band
            drawRect(Color(0xFF082936), topLeft = Offset(0f, h * 0.24f), size = Size(w, h * 0.34f))
            for (i in 0..2) {
                val lx = ((w * 0.35f * i + phase * w) % (w + 60f)) - 30f
                drawRoundRect(
                    color = Color(0xFF8C6239),
                    topLeft = Offset(lx, h * 0.30f),
                    size = Size(w * 0.20f, h * 0.10f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
            for (n in 0..4) {
                drawCircle(accent.copy(alpha = 0.65f), radius = 5.5f, center = Offset(w * (0.14f + n * 0.18f), h * 0.12f), style = Stroke(1.5f))
            }
            val hopY = h * (0.72f - 0.36f * abs(sin(phase * 2f * PI).toFloat()))
            drawCircle(accent, radius = 6.5f, center = Offset(w * 0.50f, hopY))
        }

        "spire_infiltrator" -> {
            drawRect(Color(0xFF060818))
            val cols = 9
            val rows = 5
            val cw = w / cols
            val ch = h / rows
            for (c in 1 until cols step 2) {
                for (r in 1 until rows step 2) {
                    drawRoundRect(
                        color = Color(0xFF28559A),
                        topLeft = Offset(c * cw + 3f, r * ch + 3f),
                        size = Size(cw - 6f, ch - 6f),
                        cornerRadius = CornerRadius(3f, 3f),
                        style = Stroke(1.4f)
                    )
                }
            }
            for (c in 0 until cols) {
                drawCircle(Color(0xFFFFD54F), radius = 2.2f, center = Offset(c * cw + cw * 0.5f, h * 0.5f))
            }
            val px = (phase * w) % w
            val diamond = Path().apply {
                moveTo(px, h * 0.5f - 7f)
                lineTo(px + 7f, h * 0.5f)
                lineTo(px, h * 0.5f + 7f)
                lineTo(px - 7f, h * 0.5f)
                close()
            }
            drawPath(diamond, accent)
            val gx = ((phase + 0.25f) % 1f) * w
            drawCircle(Color(0xFFFF5975), radius = 6.5f, center = Offset(gx, h * 0.5f))
        }

        "slag_catcher" -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF260D08), Color(0xFF0E0606))))
            val paddleX = w * (0.5f + 0.30f * sin(phase * 2f * PI).toFloat())
            drawRoundRect(
                color = accent,
                topLeft = Offset(paddleX - w * 0.11f, h * 0.80f),
                size = Size(w * 0.22f, h * 0.09f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            for (i in 0..3) {
                val dx = w * (0.20f + i * 0.20f)
                val dy = ((phase + i * 0.27f) % 1f) * (h * 0.78f)
                val color = if (i == 2) Color(0xFF83F0BD) else Color(0xFFFFCA62)
                drawCircle(color, radius = 5f, center = Offset(dx, dy))
            }
        }

        "orbital_defense" -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF040B18), Color(0xFF07172A))))
            val sway = sin(phase * 2f * PI).toFloat() * w * 0.08f
            for (row in 0..1) {
                for (col in 0..4) {
                    val ex = w * (0.22f + col * 0.14f) + sway
                    val ey = h * (0.24f + row * 0.15f)
                    val color = if (row == 0) Color(0xFFFFCD6B) else Color(0xFFFF5E7A)
                    drawCircle(color, radius = 4.8f, center = Offset(ex, ey))
                }
            }
            val shipX = w * (0.5f + 0.24f * cos(phase * 2f * PI).toFloat())
            val ship = Path().apply {
                moveTo(shipX, h * 0.76f)
                lineTo(shipX + 9f, h * 0.89f)
                lineTo(shipX - 9f, h * 0.89f)
                close()
            }
            drawPath(ship, accent)
            val boltY = h * (0.74f - (phase * 3f % 1f) * 0.56f)
            drawLine(Color(0xFF9EFFFA), Offset(shipX - 4f, boltY), Offset(shipX - 4f, boltY + 9f), 2f)
            drawLine(Color(0xFF9EFFFA), Offset(shipX + 4f, boltY), Offset(shipX + 4f, boltY + 9f), 2f)
        }

        else -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF120724), Color(0xFF080412))))
            val laneColors = listOf(Color(0xFF5CEBFF), Color(0xFF66F2A5), Color(0xFFFFC857), Color(0xFFFF66B5))
            val lw = w / 4f
            val strikeY = h * 0.80f
            for (l in 0..3) {
                val cx = lw * l + lw * 0.5f
                if (l > 0) drawLine(Color.White.copy(alpha = 0.10f), Offset(lw * l, 0f), Offset(lw * l, h), 1f)
                drawCircle(laneColors[l], radius = 6.5f, center = Offset(cx, strikeY), style = Stroke(1.6f))
                val ny = ((phase * 1.5f + l * 0.23f) % 1f) * strikeY
                drawCircle(laneColors[l], radius = 5.5f, center = Offset(cx, ny))
            }
        }
    }
}
