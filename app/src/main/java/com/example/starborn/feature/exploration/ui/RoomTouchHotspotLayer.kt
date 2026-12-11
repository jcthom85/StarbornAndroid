package com.example.starborn.feature.exploration.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.domain.model.RoomAction
import com.example.starborn.feature.exploration.presentation.HotspotInteractionKind
import com.example.starborn.feature.exploration.presentation.ProjectedRect
import com.example.starborn.feature.exploration.presentation.RoomTouchHotspot
import com.example.starborn.feature.exploration.presentation.RoomTouchHotspots
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class ResolvedRoomHotspot(
    val hotspot: RoomTouchHotspot,
    val rect: ProjectedRect,
    val action: RoomAction?
)

@Composable
fun RoomTouchHotspotOverlay(
    hotspots: List<ResolvedRoomHotspot>,
    lastTappedHotspotId: String?,
    onPullLeverActivated: (RoomAction) -> Unit,
    disableFlashes: Boolean,
    reducedMotion: Boolean,
    showDebugOverlay: Boolean,
    resolvedArtPath: String?,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    Box(modifier = modifier.fillMaxSize()) {
        // Brief local glow feedback for tap hotspots
        if (!disableFlashes && lastTappedHotspotId != null) {
            val tapped = hotspots.firstOrNull { it.hotspot.id == lastTappedHotspotId }
            if (tapped != null) {
                val glowAlpha = remember(lastTappedHotspotId) { Animatable(0.55f) }
                LaunchedEffect(lastTappedHotspotId) {
                    glowAlpha.snapTo(0.55f)
                    glowAlpha.animateTo(0f, tween(durationMillis = if (reducedMotion) 80 else 280))
                }
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRoundRect(
                        color = Color(0xFF7BE8FF).copy(alpha = glowAlpha.value * 0.35f),
                        topLeft = Offset(tapped.rect.left, tapped.rect.top),
                        size = Size(tapped.rect.width, tapped.rect.height),
                        cornerRadius = CornerRadius(14.dp.toPx())
                    )
                    drawRoundRect(
                        color = Color(0xFF7BE8FF).copy(alpha = glowAlpha.value),
                        topLeft = Offset(tapped.rect.left, tapped.rect.top),
                        size = Size(tapped.rect.width, tapped.rect.height),
                        cornerRadius = CornerRadius(14.dp.toPx()),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
        }

        // Interactive pull-down lever overlay for active setpieces (e.g. workshop_floor under load)
        hotspots.filter { it.hotspot.interactionKind == HotspotInteractionKind.PULL_DOWN && it.action != null }
            .forEach { entry ->
                val action = entry.action ?: return@forEach
                val rect = entry.rect
                val widthDp = with(density) { rect.width.toDp() }
                val heightDp = with(density) { rect.height.toDp() }
                val pullDistancePx = with(density) { 88.dp.toPx().coerceAtLeast(rect.height * 0.65f) }
                var pullProgress by remember(entry.hotspot.id, resolvedArtPath) { mutableFloatStateOf(0f) }
                var committed by remember(entry.hotspot.id, resolvedArtPath) { mutableStateOf(false) }

                Box(
                    modifier = Modifier
                        .offset { IntOffset(rect.left.roundToInt(), rect.top.roundToInt()) }
                        .size(width = widthDp, height = heightDp)
                        .semantics {
                            contentDescription = entry.hotspot.label
                            role = Role.Button
                        }
                        .clickable(enabled = !committed) {
                            committed = true
                            pullProgress = 1f
                            onPullLeverActivated(action)
                        }
                        .pointerInput(entry.hotspot.id, committed, pullDistancePx) {
                            if (committed) return@pointerInput
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    if (!committed) {
                                        if (pullProgress >= 0.7f) {
                                            committed = true
                                            pullProgress = 1f
                                            onPullLeverActivated(action)
                                        } else {
                                            scope.launch { pullProgress = 0f }
                                        }
                                    }
                                },
                                onDragCancel = {
                                    if (!committed) pullProgress = 0f
                                },
                                onVerticalDrag = { change, dragAmount ->
                                    if (!committed) {
                                        change.consume()
                                        pullProgress = (pullProgress + dragAmount / pullDistancePx).coerceIn(0f, 1f)
                                        if (pullProgress >= 0.92f) {
                                            committed = true
                                            onPullLeverActivated(action)
                                        }
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.BottomCenter
                ) {
                    // Subtle aligned track/handle hint that responds live to the pull
                    val accent = if (committed) Color(0xFF7BE8FF) else Color(0xFFFF6B5B)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(
                                width = 1.5.dp,
                                color = accent.copy(alpha = 0.55f + 0.35f * pullProgress),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .background(
                                color = accent.copy(alpha = 0.08f + 0.22f * pullProgress),
                                shape = RoundedCornerShape(14.dp)
                            )
                    )
                    Text(
                        text = if (committed) "CUTTING POWER" else if (pullProgress > 0.1f) "PULL DOWN" else (entry.hotspot.hint ?: "Pull down"),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        ),
                        color = Color.White,
                        modifier = Modifier
                            .padding(bottom = 4.dp)
                            .background(Color(0xCC060B13), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

        // T07: Development overlay (debug/playtest only)
        if (showDebugOverlay) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                hotspots.forEach { entry ->
                    val color = if (entry.action != null) Color(0xFF4ADE80) else Color(0xFFF87171)
                    drawRect(
                        color = color.copy(alpha = 0.2f),
                        topLeft = Offset(entry.rect.left, entry.rect.top),
                        size = Size(entry.rect.width, entry.rect.height)
                    )
                    drawRect(
                        color = color,
                        topLeft = Offset(entry.rect.left, entry.rect.top),
                        size = Size(entry.rect.width, entry.rect.height),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
            hotspots.forEach { entry ->
                Text(
                    text = "${entry.hotspot.actionName} (${if (entry.action != null) "OK" else "BLOCKED"})",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = Color.White,
                    modifier = Modifier
                        .offset { IntOffset(entry.rect.left.roundToInt(), entry.rect.top.roundToInt()) }
                        .background(Color(0xCC000000), RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
            if (!resolvedArtPath.isNullOrBlank()) {
                Text(
                    text = "ART: $resolvedArtPath",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = Color(0xFF7BE8FF),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 120.dp)
                        .background(Color(0xCC000000), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}
