package com.example.starborn.ui.overlay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.starborn.ui.events.QuestBannerType
import com.example.starborn.ui.events.QuestObjectiveStatus
import com.example.starborn.ui.events.QuestObjectiveRole
import com.example.starborn.ui.events.QuestObjectiveCheckmark
import com.example.starborn.ui.events.questObjectiveFeedbackProgress
import com.example.starborn.ui.haptics.HapticType
import com.example.starborn.ui.haptics.Haptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class Banner(
    val type: QuestBannerType,
    val questId: String,
    val title: String,
    val objectives: List<QuestObjectiveStatus>,
    val remainingObjectiveCount: Int
)

private enum class BannerDismissMode { TUCK_UP, SWIPE_LEFT, SWIPE_RIGHT, IMMEDIATE }

private const val QUEST_BANNER_AUTO_DISMISS_MS = 3_400L

@Composable
fun QuestBannerOverlay(
    state: com.example.starborn.ui.events.QuestPresentationState,
    accentColor: Color,
    modifier: Modifier = Modifier,
    deferShowing: Boolean = false,
    reducedMotion: Boolean = false,
    showPulse: Boolean = true,
    anchorBottom: Boolean = false,
    onObjectiveChecked: () -> Unit = {},
    onOpenJournal: ((String) -> Unit)? = null
) {
    val current = state.updates.firstOrNull()
    val visible = current != null && !deferShowing && state.important.isEmpty()
    val checkProgress = questObjectiveFeedbackProgress(state, current, visible, reducedMotion, onObjectiveChecked)
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val enterExitProgress = remember(current) { Animatable(if (reducedMotion) 1f else 0f) }
    val swipeOffsetX = remember(current) { Animatable(0f) }
    var dismissing by remember(current) { mutableStateOf(false) }

    fun removeCurrent() {
        if (state.updates.firstOrNull() == current) {
            state.updates.removeAt(0)
        }
    }

    fun dismiss(mode: BannerDismissMode = BannerDismissMode.TUCK_UP, afterDismiss: (() -> Unit)? = null) {
        if (dismissing) return
        dismissing = true
        if (reducedMotion || mode == BannerDismissMode.IMMEDIATE) {
            removeCurrent()
            afterDismiss?.invoke()
            return
        }
        scope.launch {
            when (mode) {
                BannerDismissMode.TUCK_UP -> {
                    enterExitProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 260, easing = FastOutLinearInEasing)
                    )
                }
                BannerDismissMode.SWIPE_LEFT, BannerDismissMode.SWIPE_RIGHT -> {
                    val targetPx = with(density) {
                        (if (mode == BannerDismissMode.SWIPE_LEFT) -340.dp else 340.dp).toPx()
                    }
                    launch {
                        swipeOffsetX.animateTo(
                            targetValue = targetPx,
                            animationSpec = tween(durationMillis = 180, easing = FastOutLinearInEasing)
                        )
                    }
                    enterExitProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 180, easing = FastOutLinearInEasing)
                    )
                }
                BannerDismissMode.IMMEDIATE -> Unit
            }
            removeCurrent()
            afterDismiss?.invoke()
        }
    }

    LaunchedEffect(current, visible) {
        if (visible && current != null) {
            if (!reducedMotion) {
                enterExitProgress.snapTo(0f)
                swipeOffsetX.snapTo(0f)
                enterExitProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
                )
            } else {
                enterExitProgress.snapTo(1f)
            }
            if (current.objectives.none { it.completed && it.role == QuestObjectiveRole.JUST_COMPLETED }) {
                Haptics.pulse(context, HapticType.TICK)
            }
            delay(QUEST_BANNER_AUTO_DISMISS_MS)
            dismiss(BannerDismissMode.TUCK_UP)
        }
    }

    if (visible && current != null) {
        val progress = enterExitProgress.value.coerceIn(0f, 1f)
        val slideOffsetPx = with(density) { (if (anchorBottom) 22.dp else (-26).dp).toPx() }
        Box(
            modifier = modifier
                .then(if (anchorBottom) Modifier.padding(bottom = 8.dp, start = 16.dp, end = 16.dp) else Modifier.statusBarsPadding().padding(top = 12.dp, start = 16.dp, end = 16.dp))
                .graphicsLayer {
                    alpha = progress
                    translationY = slideOffsetPx * (1f - progress)
                    translationX = swipeOffsetX.value
                    val scale = 0.96f + 0.04f * progress
                    scaleX = scale
                    scaleY = scale
                },
            contentAlignment = if (anchorBottom) Alignment.BottomCenter else Alignment.TopCenter
        ) {
            QuestBannerCard(
                banner = Banner(
                    current.type,
                    current.questId,
                    current.questTitle,
                    current.objectives,
                    current.remainingObjectiveCount
                ),
                accentColor = accentColor,
                checkProgress = checkProgress,
                showPulse = showPulse,
                canOpenJournal = onOpenJournal != null,
                onTap = {
                    val targetQuestId = current.questId
                    if (onOpenJournal != null) {
                        dismiss(BannerDismissMode.IMMEDIATE) { onOpenJournal(targetQuestId) }
                    } else {
                        dismiss(BannerDismissMode.TUCK_UP)
                    }
                },
                onDismiss = { dismiss(BannerDismissMode.TUCK_UP) },
                onHorizontalDrag = { delta ->
                    if (!dismissing) {
                        scope.launch { swipeOffsetX.snapTo(swipeOffsetX.value + delta) }
                    }
                },
                onHorizontalDragEnd = { thresholdPx ->
                    if (!dismissing) {
                        val offset = swipeOffsetX.value
                        when {
                            offset <= -thresholdPx -> dismiss(BannerDismissMode.SWIPE_LEFT)
                            offset >= thresholdPx -> dismiss(BannerDismissMode.SWIPE_RIGHT)
                            else -> scope.launch {
                                swipeOffsetX.animateTo(
                                    0f,
                                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                                )
                            }
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun QuestBannerCard(
    banner: Banner,
    accentColor: Color,
    checkProgress: Float,
    showPulse: Boolean,
    canOpenJournal: Boolean,
    onTap: () -> Unit,
    onDismiss: () -> Unit,
    onHorizontalDrag: (Float) -> Unit,
    onHorizontalDragEnd: (Float) -> Unit
) {
    val accent = when (banner.type) {
        QuestBannerType.NEW -> Color(0xFFFFB300)
        QuestBannerType.COMPLETED -> accentColor.copy(alpha = 0.9f)
        QuestBannerType.FAILED -> Color(0xFFFF5252)
        QuestBannerType.PROGRESS -> accentColor.copy(alpha = 0.85f)
    }
    val heading = when (banner.type) {
        QuestBannerType.NEW -> "New Quest"
        QuestBannerType.COMPLETED -> "Quest Completed"
        QuestBannerType.FAILED -> "Quest Failed"
        QuestBannerType.PROGRESS -> "Quest Updated"
    }
    val icon = when (banner.type) {
        QuestBannerType.NEW -> Icons.Filled.Star
        QuestBannerType.COMPLETED -> Icons.Filled.CheckCircle
        QuestBannerType.FAILED -> Icons.Filled.Warning
        QuestBannerType.PROGRESS -> Icons.Filled.CheckCircle
    }

    Card(
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .widthIn(max = 500.dp)
            .pointerInput(banner.questId, banner.type) {
                val thresholdPx = 56.dp.toPx()
                detectHorizontalDragGestures(
                    onDragCancel = { onHorizontalDragEnd(Float.MAX_VALUE) },
                    onDragEnd = { onHorizontalDragEnd(thresholdPx) },
                    onHorizontalDrag = { change, amount ->
                        change.consume()
                        onHorizontalDrag(amount)
                    }
                )
            }
            .draggable(
                state = rememberDraggableState { delta ->
                    if (delta < -12f) onDismiss()
                },
                orientation = Orientation.Vertical
            )
            .clickable(onClick = onTap)
            .semantics { contentDescription = "Quest Banner" },
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF061018).copy(alpha = 0.98f))
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.30f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = heading.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (canOpenJournal) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = "• Journal",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.58f),
                                maxLines = 1
                            )
                            Icon(
                                imageVector = Icons.Filled.ChevronRight,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.58f),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
                Text(
                    text = banner.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if ((banner.type == QuestBannerType.PROGRESS || banner.type == QuestBannerType.NEW) && banner.objectives.isNotEmpty()) {
                    val next = banner.objectives.firstOrNull { it.role == QuestObjectiveRole.NEXT }
                    val visibleObjectives = next?.let { listOf(it) } ?: banner.objectives
                    visibleObjectives.forEach { objective ->
                        BannerObjectiveRow(objective, accent, checkProgress, showPulse)
                    }
                    if (next == null && banner.remainingObjectiveCount > 0) {
                        Text(
                            text = "+${banner.remainingObjectiveCount} more objectives",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White.copy(alpha = 0.68f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Dismiss Quest Banner",
                    tint = Color.White.copy(alpha = 0.68f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun BannerObjectiveRow(
    objective: QuestObjectiveStatus,
    accentColor: Color,
    checkProgress: Float,
    showPulse: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (objective.role == QuestObjectiveRole.JUST_COMPLETED) {
            QuestObjectiveCheckmark(accentColor, checkProgress, showPulse = showPulse)
        } else {
            Icon(
                imageVector = if (objective.completed) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (objective.completed) accentColor else Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp).padding(1.dp)
            )
        }
        Text(
            text = when (objective.role) {
                QuestObjectiveRole.JUST_COMPLETED -> "Completed: ${objective.text}"
                QuestObjectiveRole.NEXT -> "Next: ${objective.text}"
                QuestObjectiveRole.STANDARD -> objective.text
            },
            style = MaterialTheme.typography.bodySmall.copy(
                color = Color.White.copy(alpha = if (objective.completed) 0.74f else 0.96f),
                fontWeight = if (objective.completed) FontWeight.Medium else FontWeight.SemiBold,
            ),
            maxLines = if (objective.role == QuestObjectiveRole.NEXT) 3 else 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}


