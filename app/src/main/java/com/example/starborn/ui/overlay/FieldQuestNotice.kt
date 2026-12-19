package com.example.starborn.ui.overlay

import androidx.compose.foundation.BorderStroke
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
import com.example.starborn.ui.haptics.HapticType
import com.example.starborn.ui.haptics.Haptics
import kotlinx.coroutines.delay

/** Uses the journal's slot beside Menu in the exploration controls. */
@Composable
internal fun FieldQuestNotice(
    state: QuestPresentationState,
    accentColor: Color,
    reducedMotion: Boolean,
    showPulse: Boolean,
    onObjectiveChecked: () -> Unit,
    onOpenJournal: (String) -> Unit
) {
    val update = state.updates.firstOrNull() ?: return
    val context = LocalContext.current
    val completed = update.objectives.filter { it.completed && it.role == QuestObjectiveRole.JUST_COMPLETED }
    val checked = completed.isNotEmpty()
    val progress = questObjectiveFeedbackProgress(state, update, true, reducedMotion, onObjectiveChecked)

    fun dismiss() {
        if (state.updates.firstOrNull() == update) state.updates.removeAt(0)
    }

    LaunchedEffect(update) {
        if (!checked) Haptics.pulse(context, HapticType.TICK)
        delay(4200L)
        dismiss()
    }

    val accent = when (update.type) {
        QuestBannerType.COMPLETED -> StarbornDialogTokens.Gold
        QuestBannerType.FAILED -> Color(0xFFFF7770)
        else -> accentColor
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
        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        color = Color(0xEB061018),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.48f))
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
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
                    modifier = Modifier.size(16.dp)
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        completed.size > 1 -> "${completed.size} objectives completed"
                        checked -> "Objective completed"
                        next != null -> update.questTitle
                        else -> heading
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                val details = completed.map { it.text }.ifEmpty { listOf(next ?: update.questTitle) }
                details.forEach { detail ->
                    Text(
                        detail,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 16.5.sp, lineHeight = 21.sp),
                        color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                }
                if (checked && next != null) {
                    Text(
                        "Next: $next",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp),
                        color = Color.White.copy(alpha = 0.76f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
