package com.example.starborn.feature.exploration.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.feature.exploration.viewmodel.ExplorationEvent
import com.example.starborn.ui.background.rememberCachedAssetPainterOrNull
import com.example.starborn.ui.theme.OxaniumFont
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

private val RestFadeColor = Color(0xFF08090D)
private val RestHealMint = Color(0xFF6BE8B4)
private val RestHealGold = Color(0xFFFFDF9B)
private val RestLowHpAmber = Color(0xFFF29C6B)

@Composable
internal fun RestRecoveryOverlay(
    notice: ExplorationEvent.RestRecovered,
    roomArt: Painter,
    accentColor: Color,
    reducedMotion: Boolean,
    exitRequested: Boolean,
    onRequestExit: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cameraScale = remember { Animatable(1f) }
    val entranceDim = remember { Animatable(if (reducedMotion) 0f else 0.24f) }
    val panelAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val curtain = remember { Animatable(0f) }
    val fillProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val shineProgress = remember { Animatable(if (reducedMotion) 1f else -0.45f) }
    val shimmerProgress = remember { Animatable(if (reducedMotion) 1f else -0.45f) }

    var showRestShot by remember { mutableStateOf(true) }
    var skipAnimation by remember { mutableStateOf(reducedMotion) }
    var animationFinished by remember { mutableStateOf(reducedMotion) }
    val finish by rememberUpdatedState(onExit)
    val warmAccent = lerp(accentColor.copy(alpha = 1f), Color(0xFFFFE5C2), 0.52f)
    val hasHealing = notice.members.any { !it.alreadyFull }
    val hasAlreadyFull = notice.members.any { it.alreadyFull }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) cameraScale.snapTo(1f)
        else cameraScale.animateTo(1.065f, tween(1_500, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) entranceDim.snapTo(0f)
        else entranceDim.animateTo(0f, tween(780, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(exitRequested, reducedMotion) {
        if (exitRequested) {
            panelAlpha.animateTo(0f, tween(if (reducedMotion) 120 else 480))
        } else if (reducedMotion) {
            panelAlpha.snapTo(1f)
        } else {
            panelAlpha.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
        }
    }
    LaunchedEffect(skipAnimation, reducedMotion, notice) {
        if (reducedMotion || skipAnimation) {
            fillProgress.snapTo(1f)
            shineProgress.snapTo(1.35f)
            shimmerProgress.snapTo(1.35f)
            animationFinished = true
            return@LaunchedEffect
        }
        animationFinished = false
        fillProgress.snapTo(0f)
        shineProgress.snapTo(-0.45f)
        shimmerProgress.snapTo(-0.45f)
        delay(220L)
        if (hasHealing) {
            fillProgress.animateTo(1f, tween(800, easing = FastOutSlowInEasing))
            shineProgress.animateTo(1.35f, tween(460, easing = LinearEasing))
        } else if (hasAlreadyFull) {
            fillProgress.snapTo(1f)
            shimmerProgress.animateTo(1.35f, tween(780, easing = LinearEasing))
        } else {
            fillProgress.snapTo(1f)
        }
        animationFinished = true
    }
    LaunchedEffect(skipAnimation, reducedMotion, hasHealing, hasAlreadyFull) {
        if (reducedMotion || skipAnimation || !hasHealing || !hasAlreadyFull) return@LaunchedEffect
        delay(340L)
        shimmerProgress.animateTo(1.35f, tween(820, easing = LinearEasing))
    }
    LaunchedEffect(exitRequested) {
        if (!exitRequested) return@LaunchedEffect
        curtain.animateTo(1f, tween(if (reducedMotion) 170 else 680, easing = FastOutSlowInEasing))
        showRestShot = false
        delay(if (reducedMotion) 45L else 180L)
        curtain.animateTo(0f, tween(if (reducedMotion) 205 else 720, easing = FastOutSlowInEasing))
        finish()
    }

    Box(modifier.testTag("rest-recovery").clipToBounds()) {
        if (showRestShot) {
            Image(
                painter = roomArt,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    scaleX = cameraScale.value
                    scaleY = cameraScale.value
                }
            )
            // Keep the upper room art calm and visible while grounding the lower recovery panel.
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to Color(0x36080A12),
                        0.32f to Color.Transparent,
                        0.52f to Color(0x33090A14),
                        0.76f to Color(0xC80A0C15),
                        1f to Color(0xF5080910)
                    )
                )
            )
            Box(
                Modifier.fillMaxSize().graphicsLayer { alpha = entranceDim.value }.background(RestFadeColor)
            )
        }

        // The room stays out of reach while the art dissolves back to exploration.
        Box(Modifier.matchParentSize().pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) awaitPointerEvent().changes.forEach { it.consume() }
            }
        })

        if (showRestShot) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .widthIn(max = 436.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp)
                    .graphicsLayer { alpha = panelAlpha.value },
                shape = RoundedCornerShape(22.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, warmAccent.copy(alpha = 0.34f)),
                shadowElevation = 16.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xE8121521), Color(0xF5090B13))
                            )
                        )
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Transparent, warmAccent.copy(alpha = 0.80f), Color.Transparent)
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            notice.title.takeIf { it.isNotBlank() }?.let { shelterTitle ->
                                Text(
                                    text = shelterTitle.uppercase(Locale.getDefault()),
                                    color = warmAccent.copy(alpha = 0.78f),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 1.4.sp,
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "Rested",
                                modifier = Modifier.semantics { heading() },
                                color = Color(0xFFFFF5E8),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = OxaniumFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 27.sp,
                                    lineHeight = 31.sp
                                )
                            )
                            Text(
                                text = if (notice.alreadyFull) "Already at full HP" else "Recovered ${notice.restoredHp} HP",
                                color = if (notice.alreadyFull) warmAccent else RestHealMint,
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp
                                )
                            )
                        }

                        if (notice.members.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.04f))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                notice.members.forEach { member ->
                                    RestPartyMemberRow(
                                        member = member,
                                        fillProgress = fillProgress.value,
                                        shineProgress = if (member.alreadyFull) shimmerProgress.value else shineProgress.value,
                                        warmAccent = warmAccent,
                                        reducedMotion = reducedMotion
                                    )
                                }
                            }
                        }

                        notice.message?.takeIf { it.isNotBlank() }?.let { message ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.Black.copy(alpha = 0.24f))
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = message,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 96.dp)
                                        .verticalScroll(rememberScrollState()),
                                    color = Color(0xFFEAE0D6),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontStyle = FontStyle.Italic,
                                        lineHeight = 20.sp
                                    )
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                if (!animationFinished && !reducedMotion) {
                                    skipAnimation = true
                                } else {
                                    onRequestExit()
                                }
                            },
                            enabled = !exitRequested,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("rest-recovery-continue"),
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xF2262127),
                            border = BorderStroke(1.dp, warmAccent.copy(alpha = 0.48f))
                        ) {
                            Box(
                                Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Continue",
                                    color = Color(0xFFFFE9CF),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = OxaniumFont,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        if (exitRequested) {
            Box(Modifier.matchParentSize().graphicsLayer { alpha = curtain.value }.background(RestFadeColor))
        }
    }
}

@Composable
private fun RestPartyMemberRow(
    member: ExplorationEvent.RestRecoveredMember,
    fillProgress: Float,
    shineProgress: Float,
    warmAccent: Color,
    reducedMotion: Boolean
) {
    val maxHp = member.maxHp.coerceAtLeast(1)
    val startFraction = (member.hpBefore.toFloat() / maxHp).coerceIn(0f, 1f)
    val effectiveFill = if (member.alreadyFull) 1f else {
        startFraction + (1f - startFraction) * fillProgress.coerceIn(0f, 1f)
    }
    val displayedHp = if (member.alreadyFull) {
        member.maxHp
    } else {
        (member.hpBefore + (member.maxHp - member.hpBefore) * fillProgress.coerceIn(0f, 1f)).roundToInt()
            .coerceIn(member.hpBefore, member.maxHp)
    }
    val portrait = rememberCachedAssetPainterOrNull(member.portraitPath, trimTransparentPadding = true)
    val isShining = !reducedMotion && shineProgress in -0.25f..1.25f
    val shineIntensity = if (isShining) {
        (1f - kotlin.math.abs(shineProgress - 0.5f) * 1.4f).coerceIn(0f, 1f)
    } else 0f
    val barColor = if (member.alreadyFull) {
        RestHealMint
    } else {
        lerp(
            if (startFraction < 0.45f) RestLowHpAmber else RestHealGold,
            RestHealMint,
            fillProgress.coerceIn(0f, 1f)
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("rest-member-${member.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            modifier = Modifier.size(38.dp),
            shape = CircleShape,
            color = Color(0xFF19202D),
            border = BorderStroke(
                1.dp,
                if (isShining && !member.alreadyFull) RestHealGold.copy(alpha = 0.85f)
                else warmAccent.copy(alpha = 0.42f)
            )
        ) {
            if (portrait != null) {
                Image(
                    painter = portrait,
                    contentDescription = member.name,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = member.name.take(1).uppercase(Locale.getDefault()),
                        color = warmAccent,
                        fontFamily = OxaniumFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = member.name,
                    color = Color(0xFFFFF5EA),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (member.alreadyFull) "Full" else "+${member.restoredHp}",
                        color = if (member.alreadyFull) Color.White.copy(alpha = 0.56f) else RestHealMint,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            fontFeatureSettings = "tnum"
                        )
                    )
                    Text(
                        text = "$displayedHp/${member.maxHp}",
                        color = Color.White.copy(alpha = 0.86f),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = OxaniumFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }

            // Animated HP bar with post-fill shine (for healed members) or calm shimmer (for full members).
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
            ) {
                val radius = CornerRadius(size.height / 2f, size.height / 2f)
                drawRoundRect(
                    color = Color(0xFF0A0F18),
                    size = size,
                    cornerRadius = radius
                )
                val fillW = (size.width * effectiveFill).coerceIn(0f, size.width)
                if (fillW > 0f) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                barColor.copy(alpha = 0.82f),
                                lerp(barColor, Color.White, if (!member.alreadyFull) 0.16f + shineIntensity * 0.25f else 0.10f)
                            ),
                            startX = 0f,
                            endX = fillW.coerceAtLeast(1f)
                        ),
                        size = Size(fillW, size.height),
                        cornerRadius = radius
                    )
                    if (isShining) {
                        val bandWidth = size.width * (if (member.alreadyFull) 0.24f else 0.30f)
                        val sweepX = size.width * shineProgress
                        val peakAlpha = if (member.alreadyFull) 0.42f else 0.88f
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = peakAlpha),
                                    RestHealGold.copy(alpha = peakAlpha * 0.72f),
                                    Color.Transparent
                                ),
                                start = Offset(sweepX - bandWidth, 0f),
                                end = Offset(sweepX + bandWidth, size.height)
                            ),
                            size = Size(fillW, size.height),
                            cornerRadius = radius
                        )
                    }
                }
            }
        }
    }
}
