package com.example.starborn.ui.overlay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.ui.components.StarbornDialogTokens
import com.example.starborn.ui.events.QuestBannerType
import com.example.starborn.ui.events.QuestObjectiveCheckmark
import com.example.starborn.ui.events.QuestObjectiveRole
import com.example.starborn.ui.events.QuestPresentationState
import com.example.starborn.ui.events.questObjectiveFeedbackProgress
import com.example.starborn.ui.haptics.HapticType
import com.example.starborn.ui.haptics.Haptics
import com.example.starborn.ui.theme.OxaniumFont
import com.example.starborn.domain.quest.nextObjectiveText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

private enum class SwipeAxis { NONE, HORIZONTAL, VERTICAL }

/** A transient heads-up objective notice anchored at the top edge; swipe left, right, or up to dismiss. */
@Composable
internal fun FieldQuestNotice(
    state: QuestPresentationState,
    palette: QuestHudPalette,
    reducedMotion: Boolean,
    showPulse: Boolean,
    onObjectiveChecked: () -> Unit,
    onOpenJournal: (String) -> Unit,
    modifier: Modifier = Modifier,
    roomId: String? = null
) {
    val update = state.updates.firstOrNull() ?: return
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val entrance = remember(update) { Animatable(if (reducedMotion) 1f else 0f) }
    val dragX = remember(update) { Animatable(0f) }
    val dragY = remember(update) { Animatable(0f) }
    var isDragging by remember(update) { mutableStateOf(false) }
    var isDismissing by remember(update) { mutableStateOf(false) }
    var cardWidthPx by remember(update) { mutableFloatStateOf(0f) }
    var cardHeightPx by remember(update) { mutableFloatStateOf(0f) }
    val completed = update.objectives.filter { it.completed && it.role == QuestObjectiveRole.JUST_COMPLETED }
    val checked = completed.isNotEmpty()
    val progress = questObjectiveFeedbackProgress(state, update, true, reducedMotion, onObjectiveChecked)

    fun removeCurrent() {
        state.dismissUpdate(update)
    }

    fun dismissBySwipe(axis: SwipeAxis, direction: Float) {
        if (isDismissing) return
        isDismissing = true
        isDragging = false
        Haptics.pulse(context, HapticType.TICK)
        if (reducedMotion) {
            removeCurrent()
            return
        }
        scope.launch {
            if (axis == SwipeAxis.HORIZONTAL) {
                val targetX = (if (cardWidthPx > 0f) cardWidthPx * 1.15f else 600f) * direction
                launch { dragX.animateTo(targetX, tween(160)) }
            } else {
                val targetY = -((if (cardHeightPx > 0f) cardHeightPx else 120f) + with(density) { 28.dp.toPx() })
                launch { dragY.animateTo(targetY, tween(150)) }
            }
            entrance.animateTo(0f, tween(150))
            removeCurrent()
        }
    }

    DisposableEffect(update) {
        onDispose {
            // Room transitions, dialogue, or combat unmount passive notices before their full timer ends.
            // Once a notice has been visible on screen, retire it rather than replaying it on later rooms.
            if (!isDismissing) {
                state.dismissUpdateIfSeen(update)
            }
        }
    }

    LaunchedEffect(update) {
        val totalMs = 3800L + (completed.size - 1).coerceAtLeast(0) * 1200L
        val alreadyShownMs = state.updateShownMillis(update)
        var remainingMs = (totalMs - alreadyShownMs).coerceAtLeast(0L)
        if (remainingMs <= 0L) {
            removeCurrent()
            return@LaunchedEffect
        }
        if (!checked && alreadyShownMs == 0L) Haptics.pulse(context, HapticType.TICK)
        if (!reducedMotion) entrance.animateTo(1f, tween(180))
        val stepMs = 100L
        while (remainingMs > 0L && !isDismissing) {
            delay(stepMs)
            if (!isDragging) {
                remainingMs -= stepMs
                state.recordUpdateShown(update, stepMs)
            }
        }
        if (!isDismissing) {
            isDismissing = true
            if (!reducedMotion) entrance.animateTo(0f, tween(160))
            removeCurrent()
        }
    }

    val accent = when (update.type) {
        QuestBannerType.COMPLETED -> StarbornDialogTokens.Gold
        QuestBannerType.FAILED -> Color(0xFFFF7770)
        else -> palette.accent
    }
    val heading = when (update.type) {
        QuestBannerType.NEW -> "New quest"
        QuestBannerType.PROGRESS -> "Quest updated"
        QuestBannerType.COMPLETED -> "Quest completed"
        QuestBannerType.FAILED -> "Quest failed"
    }
    // A notice can wait behind dialogue or a completion while the player keeps walking.
    val next = update.objectives.firstOrNull { it.role == QuestObjectiveRole.NEXT }?.let {
        nextObjectiveText(update.questId, it.id, roomId, it.text)
    }
    val minHorizontalThresholdPx = with(density) { 64.dp.toPx() }
    val verticalDismissThresholdPx = with(density) { 36.dp.toPx() }
    val maxDownwardRubberPx = with(density) { 12.dp.toPx() }
    val horizontalVelocityThreshold = with(density) { 320.dp.toPx() }
    val upwardVelocityThreshold = with(density) { 260.dp.toPx() }

    Surface(
        onClick = {
            if (!isDismissing) {
                isDismissing = true
                removeCurrent()
                onOpenJournal(update.questId)
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag("exploration-quest-notice")
            .onSizeChanged {
                cardWidthPx = it.width.toFloat()
                cardHeightPx = it.height.toFloat()
            }
            .pointerInput(update) {
                var axis = SwipeAxis.NONE
                var currentDragX = 0f
                var currentDragY = 0f
                var velocityTracker: VelocityTracker? = null
                detectDragGestures(
                    onDragStart = {
                        if (isDismissing) return@detectDragGestures
                        axis = SwipeAxis.NONE
                        currentDragX = dragX.value
                        currentDragY = dragY.value
                        velocityTracker = VelocityTracker()
                        isDragging = true
                    },
                    onDragEnd = {
                        if (isDismissing) return@detectDragGestures
                        val velocity = velocityTracker?.calculateVelocity()
                        velocityTracker = null
                        val vx = velocity?.x ?: 0f
                        val vy = velocity?.y ?: 0f
                        val horizontalThreshold = maxOf(cardWidthPx * 0.28f, minHorizontalThresholdPx)
                        val commitHorizontal = axis == SwipeAxis.HORIZONTAL && (
                            abs(currentDragX) >= horizontalThreshold ||
                                (abs(vx) >= horizontalVelocityThreshold && abs(currentDragX) >= minHorizontalThresholdPx * 0.45f)
                            )
                        val commitUp = axis == SwipeAxis.VERTICAL && (
                            currentDragY <= -verticalDismissThresholdPx ||
                                (vy <= -upwardVelocityThreshold && currentDragY <= -verticalDismissThresholdPx * 0.4f)
                            )
                        when {
                            commitHorizontal -> {
                                val dir = if (currentDragX != 0f) sign(currentDragX) else sign(vx).takeIf { it != 0f } ?: 1f
                                dismissBySwipe(SwipeAxis.HORIZONTAL, dir)
                            }
                            commitUp -> dismissBySwipe(SwipeAxis.VERTICAL, -1f)
                            else -> {
                                isDragging = false
                                scope.launch {
                                    if (reducedMotion) {
                                        dragX.snapTo(0f)
                                        dragY.snapTo(0f)
                                    } else {
                                        launch { dragX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow)) }
                                        launch { dragY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow)) }
                                    }
                                }
                            }
                        }
                    },
                    onDragCancel = {
                        velocityTracker = null
                        isDragging = false
                        if (!isDismissing) {
                            scope.launch {
                                if (reducedMotion) {
                                    dragX.snapTo(0f)
                                    dragY.snapTo(0f)
                                } else {
                                    launch { dragX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow)) }
                                    launch { dragY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow)) }
                                }
                            }
                        }
                    },
                    onDrag = { change, dragAmount ->
                        if (isDismissing) return@detectDragGestures
                        change.consume()
                        velocityTracker?.addPosition(change.uptimeMillis, change.position)
                        if (axis == SwipeAxis.NONE) {
                            axis = if (abs(dragAmount.x) >= abs(dragAmount.y)) SwipeAxis.HORIZONTAL else SwipeAxis.VERTICAL
                        }
                        if (axis == SwipeAxis.HORIZONTAL) {
                            currentDragX += dragAmount.x
                            val target = currentDragX
                            scope.launch { dragX.snapTo(target) }
                        } else {
                            val nextY = currentDragY + dragAmount.y
                            currentDragY = if (nextY > 0f) {
                                (nextY * 0.2f).coerceAtMost(maxDownwardRubberPx)
                            } else nextY
                            val target = currentDragY
                            scope.launch { dragY.snapTo(target) }
                        }
                    }
                )
            }
            .graphicsLayer {
                val widthDenom = (cardWidthPx * 0.85f).coerceAtLeast(1f)
                val horizFade = (abs(dragX.value) / widthDenom).coerceIn(0f, 1f) * 0.65f
                val vertFade = ((-dragY.value) / (verticalDismissThresholdPx * 3.5f).coerceAtLeast(1f)).coerceIn(0f, 1f) * 0.65f
                val dragAlpha = (1f - maxOf(horizFade, vertFade)).coerceIn(0.2f, 1f)
                alpha = entrance.value * dragAlpha
                translationX = dragX.value
                translationY = (if (reducedMotion) 0f else -14.dp.toPx() * (1f - entrance.value)) + dragY.value
            }
            .semantics {
                liveRegion = LiveRegionMode.Polite
                dismiss("Dismiss quest notification") {
                    if (!isDismissing) {
                        isDismissing = true
                        removeCurrent()
                    }
                    true
                }
            },
        color = Color.Transparent,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, palette.border.copy(alpha = 0.72f)),
        shadowElevation = 10.dp
    ) {
        Column(Modifier.background(Brush.verticalGradient(listOf(palette.glassTop, palette.glassBottom)))) {
            Box(Modifier.fillMaxWidth().height(2.dp).background(
                Brush.horizontalGradient(listOf(Color.Transparent, palette.accent, accent, Color.Transparent))
            ))
            Row(
                Modifier.padding(start = 13.dp, end = 13.dp, top = 8.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (checked) {
                    QuestObjectiveCheckmark(accent, progress, showPulse = showPulse)
                } else {
                    Icon(
                        when (update.type) {
                            QuestBannerType.COMPLETED -> Icons.Filled.CheckCircle
                            QuestBannerType.FAILED -> Icons.Filled.Warning
                            else -> Icons.Filled.Bookmark
                        },
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column(Modifier.weight(1f)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            when {
                                completed.size > 1 -> "${completed.size} objectives completed"
                                checked -> "Objective completed"
                                else -> heading
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 12.5.sp, fontWeight = FontWeight.Bold, fontFamily = OxaniumFont
                            ),
                            color = accent,
                            modifier = Modifier.weight(1.65f, fill = false),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (checked || next != null) {
                            Text(
                                update.questTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.65f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                    }
                    val details = completed.map { it.text }.ifEmpty { listOf(next ?: update.questTitle) }
                    details.forEachIndexed { index, detail ->
                        Text(
                            detail,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 15.5.sp, lineHeight = 19.5.sp),
                            color = Color.White,
                            maxLines = if (index == details.lastIndex) 2 else 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (checked && next != null) {
                        Text(
                            "Next: $next",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.5.sp, lineHeight = 17.sp),
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 28.dp, height = 3.dp)
                        .background(Color.White.copy(alpha = 0.24f), RoundedCornerShape(999.dp))
                )
            }
        }
    }
}
