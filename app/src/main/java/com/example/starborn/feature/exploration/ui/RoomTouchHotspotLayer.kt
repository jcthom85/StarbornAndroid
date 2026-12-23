package com.example.starborn.feature.exploration.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.domain.model.RoomAction
import com.example.starborn.feature.exploration.presentation.HotspotInteractionKind
import com.example.starborn.feature.exploration.presentation.ProjectedRect
import com.example.starborn.feature.exploration.presentation.RoomTouchHotspot
import com.example.starborn.ui.background.rememberAssetPainter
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
    onInspect: (RoomAction) -> Unit,
    disableFlashes: Boolean,
    reducedMotion: Boolean,
    showDebugOverlay: Boolean,
    resolvedArtPath: String?,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current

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

        // Hit area can grow for accessibility. The drawing stays registered to the art.
        hotspots.forEach { entry ->
            val action = entry.action ?: return@forEach
            val rect = entry.rect
            if (entry.hotspot.interactionKind == HotspotInteractionKind.TAP) {
                // Leave pointer input on the swipe layer so dragging across an object still travels.
                Box(Modifier.offset { IntOffset(rect.left.roundToInt(), rect.top.roundToInt()) }
                    .size(with(density) { rect.width.toDp() }, with(density) { rect.height.toDp() })
                    .semantics {
                        role = Role.Button
                        contentDescription = entry.hotspot.label
                        onClick { onInspect(action); true }
                    })
                return@forEach
            }
            val travel = with(density) { maxOf(40.dp.toPx(), rect.height * 0.55f) }
            var progress by remember(entry.hotspot.id, resolvedArtPath) { mutableFloatStateOf(0f) }
            var committed by remember(entry.hotspot.id, resolvedArtPath) { mutableStateOf(false) }
            fun activate() {
                if (committed) return
                committed = true
                progress = 1f
                onPullLeverActivated(action)
            }
            BreakerLighting(entry.hotspot, reducedMotion || disableFlashes) { progress }
            Box(
                Modifier
                    .offset { IntOffset(rect.left.roundToInt(), rect.top.roundToInt()) }
                    .size(with(density) { rect.width.toDp() }, with(density) { rect.height.toDp() })
                    .semantics { contentDescription = entry.hotspot.label }
                    .clickable(enabled = !committed, role = Role.Button, onClick = ::activate)
                    .pointerInput(entry.hotspot.id, committed, travel) {
                        if (committed) return@pointerInput
                        detectVerticalDragGestures(
                            onDragEnd = { if (progress >= 0.7f) activate() else progress = 0f },
                            onDragCancel = { progress = 0f },
                            onVerticalDrag = { change, delta ->
                                change.consume()
                                progress = (progress + delta / travel).coerceIn(0f, 1f)
                                if (progress >= 0.96f) activate()
                            }
                        )
                    }
            )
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

// Keep both illustrated switch positions intact. As the player pulls, the power sags.
// The cut to the next painted panel completes the throw with the mechanical sound.
@Composable
private fun BreakerLighting(art: RoomTouchHotspot, steady: Boolean, pull: () -> Float) {
    val flicker = if (steady) null else {
        val light = rememberInfiniteTransition(label = "breaker indicator")
        light.animateFloat(
            initialValue = .65f, targetValue = .65f,
            animationSpec = infiniteRepeatable(keyframes {
                durationMillis = 1900
                1f at 620
                .38f at 720
                .90f at 850
                .48f at 1520
            }),
            label = "amber lamp"
        )
    }
    Canvas(Modifier.fillMaxSize()) {
        // Project the lamp and the grip highlight with the same centered crop as the room.
        val scale = maxOf(size.width / art.artWidth, size.height / art.artHeight)
        val origin = center - Offset(art.artWidth / 2f, art.artHeight / 2f) * scale
        val lamp = origin + Offset(565f, 793f) * scale
        val progress = pull()
        val intensity = (flicker?.value ?: .75f) * (1f - progress)
        val radius = 72f * scale
        drawCircle(
            Brush.radialGradient(listOf(Color(0xFFFFF6A1), Color(0xAAFF9800), Color.Transparent), lamp, radius),
            radius, lamp, alpha = intensity * .7f
        )
        drawLine(
            Color(0xFFFFDE75).copy(alpha = .35f + intensity * .45f),
            origin + Offset(574f, 626f) * scale,
            origin + Offset(596f, 546f) * scale,
            strokeWidth = 2.8f * scale
        )
        if (!steady && progress > 0f) drawRect(Color.Black, alpha = progress * .30f)
    }
}

@Composable
internal fun RelayDiagnostic(reducedMotion: Boolean) {
    val scan = remember { androidx.compose.animation.core.Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) scan.snapTo(1f)
        else scan.animateTo(1f, androidx.compose.animation.core.tween(1250))
    }
    // The square battle sprite has empty headroom. Crop it to the loader and
    // illuminate the green relay on the extended arm once, then hold the mark.
    Box(Modifier.size(164.dp, 112.dp).clipToBounds()) {
        Image(
            painter = rememberAssetPainter("images/enemies/heavy_loader_combat.png"),
            contentDescription = "Split relay on the loader’s extended arm",
            modifier = Modifier.matchParentSize(),
            alignment = Alignment.BottomCenter,
            contentScale = ContentScale.Crop
        )
        Canvas(Modifier.matchParentSize()) {
            val relay = Offset(size.width * .312f, size.height - size.width * .367f)
            val radius = size.width * .115f
            val strength = 1f - kotlin.math.abs(scan.value - .63f).times(4f).coerceAtMost(1f)
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFFFFF8C2), Color(0xFFFFA227), Color.Transparent), relay, radius),
                radius, relay, alpha = .32f + strength * .55f
            )
            drawCircle(Color(0xFFFFD270), size.width * .048f, relay, style = Stroke(1.4.dp.toPx()))
        }
    }
}
