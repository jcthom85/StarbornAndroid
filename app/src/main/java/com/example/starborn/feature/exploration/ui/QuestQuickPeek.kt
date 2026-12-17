package com.example.starborn.feature.exploration.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.collectAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.feature.exploration.presentation.QuestJournalGrouping
import com.example.starborn.feature.exploration.ui.menu.FieldMenuDesign
import com.example.starborn.feature.exploration.ui.tabs.QuestObjectiveChecklistRow
import com.example.starborn.feature.exploration.viewmodel.QuestObjectiveUi
import com.example.starborn.feature.exploration.viewmodel.QuestSummaryUi

@Composable
fun QuestPeekIconButton(
    quest: QuestSummaryUi,
    activeQuestCount: Int,
    accentColor: Color,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isMain = QuestJournalGrouping.isMainQuest(quest.id)
    val warmColor = FieldMenuDesign.gold
    val iconTint = if (isMain) warmColor else accentColor
    val alpha = if (enabled) 1f else 0.35f
    val shape = CircleShape

    Box(modifier = modifier.size(46.dp)) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .clickable(enabled = enabled, onClick = onClick)
                .semantics { contentDescription = "Active Quest: ${quest.title}" },
            shape = shape,
            color = Color(0xE0080F18).copy(alpha = 0.88f * alpha),
            border = BorderStroke(1.1.dp, accentColor.copy(alpha = 0.54f * alpha)),
            shadowElevation = 6.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.12f * alpha),
                                Color.Transparent
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Bookmark,
                    contentDescription = "Open Active Quest",
                    tint = iconTint.copy(alpha = 0.96f * alpha),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        if (activeQuestCount > 1) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp),
                shape = CircleShape,
                color = Color(0xF008121E),
                border = BorderStroke(1.dp, iconTint.copy(alpha = 0.72f * alpha))
            ) {
                Text(
                    text = "$activeQuestCount",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White.copy(alpha = 0.94f * alpha),
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
        }
    }
}

@Composable
fun QuickQuestPeekOverlay(
    visible: Boolean,
    trackedQuest: QuestSummaryUi?,
    activeQuests: List<QuestSummaryUi>,
    accentColor: Color,
    reducedMotion: Boolean,
    onDismiss: () -> Unit,
    onTrackQuest: (String) -> Unit,
    onOpenFullJournal: () -> Unit,
    onOpenQuestDetails: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val displayedQuest = trackedQuest ?: activeQuests.firstOrNull()

    AnimatedVisibility(
        visible = visible && displayedQuest != null,
        enter = fadeIn(animationSpec = tween(durationMillis = if (reducedMotion) 120 else 180)),
        exit = fadeOut(animationSpec = tween(durationMillis = if (reducedMotion) 100 else 150)),
        modifier = modifier.fillMaxSize()
    ) {
        val quest = displayedQuest ?: return@AnimatedVisibility
        val isMain = QuestJournalGrouping.isMainQuest(quest.id)
        val highlight = if (isMain) FieldMenuDesign.gold else accentColor
        val items = remember(quest.objectiveItems, quest.objectives, quest.completed) {
            if (quest.objectiveItems.isNotEmpty()) {
                if (quest.id == "w1_mq01" && !quest.completed) quest.objectiveItems.filterNot { it.completed }
                else quest.objectiveItems
            } else {
                quest.objectives.mapIndexed { idx, text ->
                    QuestObjectiveUi(id = "obj_$idx", text = text, completed = quest.completed)
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.56f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                shape = RoundedCornerShape(16.dp),
                color = FieldMenuDesign.panel.copy(alpha = 0.98f),
                border = BorderStroke(1.25.dp, highlight.copy(alpha = 0.55f)),
                shadowElevation = 12.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(highlight.copy(alpha = 0.14f), Color.Transparent)
                            )
                        )
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bookmark,
                                contentDescription = null,
                                tint = highlight,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isMain) "MAIN STORY • TRACKED" else "SIDE QUEST • TRACKED",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = highlight
                            )
                            if (quest.totalStages > 1) {
                                Text(
                                    text = "· ${quest.stageIndex + 1}/${quest.totalStages}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.6f)
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close Quest Peek",
                                tint = Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Text(
                        text = quest.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )

                    quest.stageTitle?.takeIf { it.isNotBlank() }?.let { stage ->
                        Text(
                            text = stage,
                            style = MaterialTheme.typography.labelLarge,
                            color = accentColor.copy(alpha = 0.92f)
                        )
                    }

                    (quest.stageDescription ?: quest.summary).takeIf { it.isNotBlank() }?.let { desc ->
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OpeningObjectiveHelp(quest)
                    if (items.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black.copy(alpha = 0.28f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            items.forEach { objective ->
                                QuestObjectiveChecklistRow(
                                    text = objective.text,
                                    completed = objective.completed,
                                    accentColor = accentColor
                                )
                            }
                        }
                    }

                    if (activeQuests.size > 1) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "SWITCH TRACKED QUEST",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White.copy(alpha = 0.56f)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                activeQuests.forEach { candidate ->
                                    val selected = candidate.id == quest.id
                                    val chipColor = if (QuestJournalGrouping.isMainQuest(candidate.id)) {
                                        FieldMenuDesign.gold
                                    } else {
                                        accentColor
                                    }
                                    Surface(
                                        onClick = { if (!selected) onTrackQuest(candidate.id) },
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (selected) chipColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f),
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) chipColor.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.14f)
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (selected) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                                contentDescription = null,
                                                tint = if (selected) chipColor else Color.White.copy(alpha = 0.6f),
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = candidate.title,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (selected) Color.White else Color.White.copy(alpha = 0.78f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = {
                                onDismiss()
                                onOpenQuestDetails(quest.id)
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White.copy(alpha = 0.07f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Quest Details",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White
                                )
                            }
                        }
                        Surface(
                            onClick = {
                                onDismiss()
                                onOpenFullJournal()
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            color = accentColor.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Book,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Full Journal",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

internal val LocalOpeningController = androidx.compose.runtime.staticCompositionLocalOf<
    com.example.starborn.feature.exploration.viewmodel.ExplorationController?
> { null }

@Composable
internal fun OpeningObjectiveHelp(quest: QuestSummaryUi) {
    if (quest.id != "w1_mq01" || quest.completed) return
    val controller = LocalOpeningController.current ?: return
    val state = controller.uiState.collectAsState().value
    val hint = com.example.starborn.domain.quest.openingHint(
        quest.id, quest.objectiveItems.firstOrNull { !it.completed }?.id, state.completedMilestones, state.currentRoom?.id
    ) ?: return
    com.example.starborn.ui.ObjectiveHelp(
        hint.clue, hint.directions, state.settings.fullDirections, controller::setFullDirections
    )
}
