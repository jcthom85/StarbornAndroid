package com.example.starborn.ui.overlay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.ui.events.QuestBannerType
import com.example.starborn.ui.events.QuestObjectiveCheckmark
import com.example.starborn.ui.events.QuestObjectiveRole
import com.example.starborn.ui.events.QuestPresentationState
import com.example.starborn.ui.events.questObjectiveFeedbackProgress
import com.example.starborn.ui.components.StarbornDialogTokens
import com.example.starborn.ui.theme.OxaniumFont
import com.example.starborn.ui.haptics.HapticType
import com.example.starborn.ui.haptics.Haptics
import kotlinx.coroutines.delay

/** A transient objective notice anchored below the room header. */
@Composable
internal fun FieldQuestNotice(
    state: QuestPresentationState,
    palette: QuestHudPalette,
    reducedMotion: Boolean,
    showPulse: Boolean,
    onObjectiveChecked: () -> Unit,
    onOpenJournal: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val update = state.updates.firstOrNull() ?: return
    val context = LocalContext.current
    val entrance = remember(update) { Animatable(if (reducedMotion) 1f else 0f) }
    val completed = update.objectives.filter { it.completed && it.role == QuestObjectiveRole.JUST_COMPLETED }
    val checked = completed.isNotEmpty()
    val progress = questObjectiveFeedbackProgress(state, update, true, reducedMotion, onObjectiveChecked)

    fun dismiss() {
        if (state.updates.firstOrNull() == update) state.updates.removeAt(0)
    }

    LaunchedEffect(update) {
        if (!checked) Haptics.pulse(context, HapticType.TICK)
        if (!reducedMotion) entrance.animateTo(1f, tween(180))
        delay(4200L + (completed.size - 1).coerceAtLeast(0) * 1200L)
        if (!reducedMotion) entrance.animateTo(0f, tween(160))
        dismiss()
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
    val next = update.objectives.firstOrNull { it.role == QuestObjectiveRole.NEXT }?.text
    Surface(
        onClick = {
            dismiss()
            onOpenJournal(update.questId)
        },
        modifier = modifier.fillMaxWidth().heightIn(min = 54.dp)
            .testTag("exploration-quest-notice")
            .graphicsLayer { alpha = entrance.value; translationY = if (reducedMotion) 0f else -8.dp.toPx() * (1f - entrance.value) }
            .semantics { liveRegion = LiveRegionMode.Polite },
        color = Color.Transparent,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, palette.border.copy(alpha = 0.65f)),
        shadowElevation = 8.dp
    ) {
        Column(Modifier.background(Brush.verticalGradient(listOf(palette.glassTop, palette.glassBottom)))) {
            Box(Modifier.fillMaxWidth().height(2.dp).background(
                Brush.horizontalGradient(listOf(Color.Transparent, palette.accent, accent, Color.Transparent))
            ))
            Row(
                Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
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
                        modifier = Modifier.size(20.dp)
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
                                fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = OxaniumFont
                            ),
                            color = accent,
                            modifier = Modifier.weight(1.65f, fill = false),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (checked || next != null) {
                            Text(update.questTitle, style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.65f), maxLines = 1,
                                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        }
                    }
                    val details = completed.map { it.text }.ifEmpty { listOf(next ?: update.questTitle) }
                    details.forEachIndexed { index, detail ->
                        Text(
                            detail,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 16.5.sp, lineHeight = 21.sp),
                            color = Color.White,
                            maxLines = if (index == details.lastIndex) 2 else 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (checked && next != null) {
                        Text(
                            "Next: $next",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 14.sp, lineHeight = 18.sp),
                            color = Color.White.copy(alpha = 0.76f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
