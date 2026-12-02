package com.example.starborn.ui.vhs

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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.feature.exploration.presentation.AstraCatalog
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Shared Retro 4:3 CRT VHS Screening Monitor for The Great Frontier film archive.
 * Renders a tactile spaceship CRT with blue-screen VIDEO 1 tracking boot, scanlines,
 * phosphor vignette, film-specific retro scenes (or optional key-frame poster art),
 * live ticking VCR OSD timecode, spinning cassette reels, toggleable [CC] captions,
 * crew reaction notes, and 1-tap fullscreen expansion.
 */
@Composable
fun GreatFrontierCrtMonitor(
    playingTapeId: String?,
    onEject: () -> Unit,
    onToggleFullscreen: (() -> Unit)? = null,
    isFullscreen: Boolean = false,
    posterPainter: Painter? = null,
    modifier: Modifier = Modifier
) {
    val presentation = remember(playingTapeId) {
        playingTapeId?.let { AstraCatalog.filmPresentations[it] }
    }

    // Boot state when a new tape is inserted: 0 = blue screen, 1 = tracking snow, 2 = locked signal
    var bootStage by remember(playingTapeId) { mutableIntStateOf(if (playingTapeId != null) 0 else 2) }
    var elapsedSeconds by remember(playingTapeId) { mutableIntStateOf(0) }
    var captionsEnabled by remember { mutableStateOf(true) }

    LaunchedEffect(playingTapeId) {
        if (playingTapeId == null) {
            bootStage = 2
            elapsedSeconds = 0
            return@LaunchedEffect
        }
        bootStage = 0
        elapsedSeconds = 0
        delay(360L)
        bootStage = 1
        delay(420L)
        bootStage = 2
        while (true) {
            delay(1_000L)
            elapsedSeconds += 1
        }
    }

    val motion = rememberInfiniteTransition(label = "vhs_crt_motion")
    val phase by motion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vhs_phase"
    )
    val fastPhase by motion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vhs_fast_phase"
    )

    val accent = presentation?.let { Color(it.accentHex) } ?: Color(0xFFFFB300)
    val secondary = presentation?.let { Color(it.secondaryHex) } ?: Color(0xFF1A222E)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF0E0D0C),
        border = BorderStroke(
            1.25.dp,
            if (presentation != null) accent.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.18f)
        ),
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 4:3 Curved CRT Screen Viewport
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(if (isFullscreen) 1.45f else 1.65f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF05070A))
                    .then(
                        if (presentation != null && onToggleFullscreen != null) {
                            Modifier.clickable(onClick = onToggleFullscreen)
                        } else Modifier
                    )
            ) {
                when {
                    presentation == null -> {
                        StandbyCrtCanvas(phase = phase, modifier = Modifier.fillMaxSize())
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
                                color = Color(0xFF7BE4FF).copy(alpha = 0.72f)
                            )
                            Text(
                                text = "Select a recovered reel below to begin screening",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.48f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    bootStage == 0 -> {
                        // Classic VCR Blue Screen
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
                        // VHS Tracking Static Burst
                        VhsTrackingStaticCanvas(fastPhase = fastPhase, accent = accent, modifier = Modifier.fillMaxSize())
                    }

                    else -> {
                        // Active Film Screening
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
                                accent = accent,
                                secondary = secondary,
                                phase = phase,
                                fastPhase = fastPhase,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Center Retro Film Title Watermark (subtly visible on procedural CRT)
                        if (posterPainter == null) {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = presentation.subtitle,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        letterSpacing = 2.sp
                                    ),
                                    color = accent.copy(alpha = 0.82f)
                                )
                                Text(
                                    text = presentation.title,
                                    style = (if (isFullscreen) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium).copy(
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 2.2.sp
                                    ),
                                    color = Color.White.copy(alpha = 0.94f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        // VCR Corner OSD (PLAY / SP / Live Timecode)
                        val mins = elapsedSeconds / 60
                        val secs = elapsedSeconds % 60
                        val timecode = "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
                        val blinkOn = fastPhase < 0.72f
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter)
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (blinkOn) "▶ PLAY  SP" else "  PLAY  SP",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                color = Color(0xFF9EFFA8).copy(alpha = 0.9f)
                            )
                            Text(
                                text = "CH ${presentation.channelNumber.toString().padStart(2, '0')}  $timecode",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                color = Color(0xFF9EFFA8).copy(alpha = 0.9f)
                            )
                        }

                        // Toggleable Closed Captions ([CC])
                        if (captionsEnabled && presentation.captionBeats.isNotEmpty()) {
                            val beatIdx = (elapsedSeconds / 11) % presentation.captionBeats.size
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                shape = RoundedCornerShape(4.dp),
                                color = Color.Black.copy(alpha = 0.78f)
                            ) {
                                Text(
                                    text = presentation.captionBeats[beatIdx],
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = if (isFullscreen) 12.sp else 10.5.sp
                                    ),
                                    color = Color(0xFFFFF8DC),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                // CRT Scanlines + Phosphor Curvature Vignette Overlay (always on top of the screen)
                CrtScanlineOverlay(
                    phase = phase,
                    fastPhase = fastPhase,
                    isActive = presentation != null && bootStage == 2,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // VCR Transport Bar + Spinning Cassette Reels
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
                    // Power LED + Spinning Mini Cassette Reels
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (presentation != null) Color(0xFF69F0AE) else Color(0xFFFF5252).copy(alpha = 0.55f))
                    )
                    if (presentation != null) {
                        SpinningCassetteReels(fastPhase = fastPhase, accent = accent)
                    }
                    Text(
                        text = presentation?.let { "REEL ${it.channelNumber.toString().padStart(2, '0')}: ${it.title}" }
                            ?: "DECK STANDBY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (presentation != null) accent else Color.White.copy(alpha = 0.5f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (presentation != null) {
                        VcrPillButton(
                            label = if (captionsEnabled) "CC ON" else "CC OFF",
                            accent = if (captionsEnabled) accent else Color.White.copy(alpha = 0.45f),
                            onClick = { captionsEnabled = !captionsEnabled }
                        )
                        if (onToggleFullscreen != null) {
                            VcrPillButton(
                                label = if (isFullscreen) "COMPACT" else "EXPAND",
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

            // In-Character Crew Screening Note
            if (presentation != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF171512),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "${presentation.crewSpeaker.uppercase()}:",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accent
                        )
                        Text(
                            text = "\"${presentation.crewReaction}\"",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = Color.White.copy(alpha = 0.82f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VcrPillButton(
    label: String,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            ),
            color = accent,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun SpinningCassetteReels(fastPhase: Float, accent: Color) {
    Canvas(modifier = Modifier.size(width = 30.dp, height = 12.dp)) {
        val r = size.height * 0.44f
        val cy = size.height * 0.5f
        val leftX = r + 1f
        val rightX = size.width - r - 1f
        val angle = fastPhase * 2f * PI.toFloat()
        for (cx in listOf(leftX, rightX)) {
            drawCircle(color = accent.copy(alpha = 0.75f), radius = r, center = Offset(cx, cy), style = Stroke(1.2f))
            for (spoke in 0 until 3) {
                val a = angle + spoke * (2f * PI.toFloat() / 3f)
                drawLine(
                    color = accent.copy(alpha = 0.9f),
                    start = Offset(cx, cy),
                    end = Offset(cx + cos(a) * (r * 0.78f), cy + sin(a) * (r * 0.78f)),
                    strokeWidth = 1.2f
                )
            }
        }
        drawLine(
            color = Color.White.copy(alpha = 0.35f),
            start = Offset(leftX, cy + r * 0.75f),
            end = Offset(rightX, cy + r * 0.75f),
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
        // Gentle idle flatline phosphor trace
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
        // Heavy white horizontal sync bar tearing upward
        val tearY = size.height * (1f - fastPhase)
        drawRect(
            color = Color.White.copy(alpha = 0.62f),
            topLeft = Offset(0f, tearY),
            size = Size(size.width, size.height * 0.06f)
        )
    }
}

@Composable
private fun GreatFrontierFilmSceneCanvas(
    theme: String,
    accent: Color,
    secondary: Color,
    phase: Float,
    fastPhase: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val horizonY = h * 0.62f

        // 1. Atmospheric retro sky gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF06080E), secondary, accent.copy(alpha = 0.28f), Color(0xFF07070A)),
                startY = 0f,
                endY = h
            )
        )

        // 2. Film-specific background motif
        when (theme) {
            "desert_dust" -> {
                // Twin amber frontier suns + drifting dust bands
                drawCircle(accent.copy(alpha = 0.34f), radius = h * 0.22f, center = Offset(w * 0.68f, h * 0.34f))
                drawCircle(accent.copy(alpha = 0.18f), radius = h * 0.11f, center = Offset(w * 0.56f, h * 0.40f))
                drawPerspectiveGrid(w, h, horizonY, phase, accent.copy(alpha = 0.26f))
            }
            "storm_rain" -> {
                // Lightning pulse + diagonal rain streaks
                val flash = if (fastPhase in 0.82f..0.88f) 0.22f else 0f
                if (flash > 0f) drawRect(Color(0xFFD8F0FF).copy(alpha = flash))
                for (i in 0 until 26) {
                    val x = ((i * 53f + phase * w * 2.5f) % (w + 60f)) - 30f
                    val y = ((i * 71f + fastPhase * h * 2.0f) % (h + 40f)) - 20f
                    drawLine(
                        color = Color(0xFFB3E5FC).copy(alpha = 0.30f),
                        start = Offset(x, y),
                        end = Offset(x - 10f, y + 26f),
                        strokeWidth = 1.2f
                    )
                }
            }
            "night_highway" -> {
                drawPerspectiveGrid(w, h, horizonY, fastPhase, accent.copy(alpha = 0.38f))
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(accent.copy(alpha = 0.45f), Color.Transparent),
                        center = Offset(w * 0.5f, horizonY),
                        radius = h * 0.36f
                    ),
                    radius = h * 0.36f,
                    center = Offset(w * 0.5f, horizonY)
                )
            }
            "noir_skyline" -> {
                // Dark skyscraper silhouettes + flickering neon windows
                val buildingWidths = floatArrayOf(0.11f, 0.08f, 0.14f, 0.10f, 0.12f, 0.09f, 0.15f, 0.11f, 0.10f)
                val buildingHeights = floatArrayOf(0.36f, 0.52f, 0.44f, 0.62f, 0.48f, 0.56f, 0.38f, 0.50f, 0.32f)
                var bx = 0f
                for (i in buildingWidths.indices) {
                    val bw = w * buildingWidths[i]
                    val bh = h * buildingHeights[i]
                    drawRect(Color(0xFF070B10), topLeft = Offset(bx, h - bh), size = Size(bw - 2f, bh))
                    if (i % 2 == 0) {
                        drawRect(
                            accent.copy(alpha = 0.42f),
                            topLeft = Offset(bx + bw * 0.25f, h - bh + 12f),
                            size = Size(bw * 0.45f, 3f)
                        )
                    }
                    bx += bw
                }
            }
            "forge_sparks" -> {
                for (i in 0 until 24) {
                    val x = ((i * 67f + sin((phase * 2f * PI + i).toDouble()).toFloat() * 18f) % w + w) % w
                    val y = h - ((i * 43f + fastPhase * h * 1.4f) % h)
                    drawCircle(accent.copy(alpha = 0.55f), radius = 2.2f, center = Offset(x, y))
                }
            }
            "orbital_dawn", "cosmic_horizon" -> {
                // Curving luminous planet horizon arc
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(accent.copy(alpha = 0.42f), secondary.copy(alpha = 0.25f), Color.Transparent),
                        center = Offset(w * 0.5f, h * 1.38f),
                        radius = w * 0.95f
                    ),
                    radius = w * 0.95f,
                    center = Offset(w * 0.5f, h * 1.38f)
                )
                for (i in 0 until 28) {
                    val sx = ((i * 97f + phase * 30f) % w)
                    val sy = (i * 53f) % (h * 0.62f)
                    val tw = 0.3f + 0.55f * abs(sin((phase * 2f * PI + i).toDouble()).toFloat())
                    drawCircle(Color.White.copy(alpha = tw), radius = 1.6f, center = Offset(sx, sy))
                }
            }
            else -> {
                // Starlight haze / lantern twilight / tide reflections
                for (i in 0 until 22) {
                    val sx = ((i * 83f + phase * 42f) % w)
                    val sy = (i * 47f) % (h * 0.72f)
                    val tw = 0.25f + 0.5f * abs(sin((phase * 2f * PI + i * 0.7).toDouble()).toFloat())
                    drawCircle(accent.copy(alpha = tw), radius = 2.1f, center = Offset(sx, sy))
                }
            }
        }

        // 3. Live retro phosphor audio-drama oscilloscope trace across the lower third
        val waveY = h * 0.74f
        val path = Path()
        val points = 44
        for (i in 0..points) {
            val frac = i.toFloat() / points
            val x = w * frac
            val env = sin(frac * PI).toFloat()
            val yOff = (
                sin((frac * 14f + fastPhase * 2f * PI).toDouble()).toFloat() * 0.55f +
                    sin((frac * 29f - phase * 6f * PI).toDouble()).toFloat() * 0.35f
                ) * (h * 0.055f) * env
            val y = waveY + yOff
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = accent.copy(alpha = 0.65f),
            style = Stroke(width = 2.0f, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawPerspectiveGrid(
    w: Float,
    h: Float,
    horizonY: Float,
    scrollPhase: Float,
    color: Color
) {
    val cx = w * 0.5f
    // Horizontal scrolling ground lines
    for (i in 0 until 7) {
        val t = ((i.toFloat() / 7f) + scrollPhase) % 1f
        val y = horizonY + (h - horizonY) * (t * t)
        drawLine(color = color.copy(alpha = color.alpha * t), start = Offset(0f, y), end = Offset(w, y), strokeWidth = 1.2f)
    }
    // Converging road/horizon rails
    for (k in -4..4) {
        val bottomX = cx + k * (w * 0.24f)
        drawLine(color = color, start = Offset(cx, horizonY), end = Offset(bottomX, h), strokeWidth = 1.1f)
    }
}

@Composable
private fun CrtScanlineOverlay(
    phase: Float,
    fastPhase: Float,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Subtle horizontal CRT scanlines
        val step = 5f
        var y = 0f
        while (y < h) {
            drawLine(
                color = Color.Black.copy(alpha = 0.22f),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.5f
            )
            y += step
        }
        // Occasional soft VHS tracking band drifting slowly down
        if (isActive && phase in 0.72f..0.79f) {
            val local = (phase - 0.72f) / 0.07f
            val glitchY = h * local
            drawRect(
                color = Color.White.copy(alpha = 0.14f),
                topLeft = Offset(0f, glitchY),
                size = Size(w, 6f)
            )
        }
        // CRT curved glass edge vignette
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color.Transparent,
                    0.72f to Color.Transparent,
                    1.0f to Color.Black.copy(alpha = 0.62f)
                ),
                center = Offset(w * 0.5f, h * 0.5f),
                radius = maxOf(w, h) * 0.68f
            )
        )
    }
}
