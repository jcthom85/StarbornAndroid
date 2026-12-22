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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.feature.exploration.presentation.QuestJournalGrouping
import com.example.starborn.feature.exploration.ui.menu.FieldMenuDesign
import com.example.starborn.feature.exploration.ui.tabs.QuestObjectiveChecklistRow
import com.example.starborn.feature.exploration.viewmodel.QuestSummaryUi
import com.example.starborn.ui.overlay.QuestHudPalette
import com.example.starborn.ui.theme.OxaniumFont

@Composable
internal fun QuestPeekIconButton(
    quest: QuestSummaryUi?,
    unreadCount: Int,
    palette: QuestHudPalette,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconTint = if (quest != null && QuestJournalGrouping.isMainQuest(quest.id)) {
        palette.progress
    } else palette.accent
    val alpha = if (enabled) 1f else 0.35f
    val shape = RoundedCornerShape(999.dp)

    Box(modifier = modifier.height(48.dp).widthIn(max = 132.dp)) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.height(48.dp).semantics {
                contentDescription = quest?.let { "Active Quest: ${it.title}" } ?: "Open Quest Journal"
                if (unreadCount > 0) stateDescription = "$unreadCount quests with unread updates"
            },
            shape = shape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, palette.border.copy(alpha = 0.64f * alpha)),
            shadowElevation = 6.dp
        ) {
            Row(
                Modifier.background(Brush.verticalGradient(listOf(palette.glassTop, palette.glassBottom)))
                    .padding(horizontal = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Filled.Bookmark, null, tint = iconTint.copy(alpha = alpha), modifier = Modifier.size(18.dp))
                Text(
                    if (quest == null) "Journal" else "Quest",
                    color = Color.White.copy(alpha = alpha),
                    fontFamily = OxaniumFont, fontWeight = FontWeight.Bold,
                    fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (unreadCount > 0) {
            Surface(
                modifier = Modifier.align(Alignment.TopEnd).offset(x = 2.dp, y = (-3).dp)
                    .testTag("exploration-quest-unread"),
                shape = CircleShape,
                color = palette.accent,
                border = BorderStroke(1.dp, palette.glassBottom)
            ) {
                Text(
                    if (unreadCount > 9) "9+" else unreadCount.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = Color(0xFF091016),
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
        }
    }
}

@Composable
internal fun QuickQuestPeekOverlay(
    visible: Boolean,
    trackedQuest: QuestSummaryUi?,
    activeQuests: List<QuestSummaryUi>,
    palette: QuestHudPalette,
    reducedMotion: Boolean,
    onDismiss: () -> Unit,
    onTrackQuest: (String) -> Unit,
    onOpenFullJournal: () -> Unit,
    onOpenQuestDetails: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val displayedQuest = trackedQuest ?: activeQuests.firstOrNull()
    val accentColor = palette.accent

    AnimatedVisibility(
        visible = visible && displayedQuest != null,
        enter = fadeIn(tween(if (reducedMotion) 0 else 180)),
        exit = fadeOut(tween(if (reducedMotion) 0 else 140)),
        modifier = modifier.fillMaxSize()
    ) {
        val quest = displayedQuest ?: return@AnimatedVisibility
        val isMain = QuestJournalGrouping.isMainQuest(quest.id)
        val highlight = if (isMain) FieldMenuDesign.gold else accentColor
        val nextObjective = quest.currentObjective ?: quest.objectiveItems.firstOrNull { !it.completed }?.text
        val items = quest.cardItems.filterNot { it.text == nextObjective }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.38f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .navigationBarsPadding()
                .padding(horizontal = 16.dp).padding(top = 16.dp, bottom = 74.dp),
            contentAlignment = Alignment.BottomStart
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxHeight)
                    .testTag("exploration-quest-drawer")
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                shape = RoundedCornerShape(16.dp),
                color = Color.Transparent,
                border = BorderStroke(1.25.dp, palette.border.copy(alpha = 0.65f)),
                shadowElevation = 12.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(palette.glassTop, palette.glassBottom)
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
                                text = if (isMain) "MAIN STORY · TRACKED" else "SIDE QUEST · TRACKED",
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
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = OxaniumFont, fontWeight = FontWeight.Bold),
                        color = Color.White
                    )

                    quest.cardHeading?.takeIf { it.isNotBlank() && it != nextObjective }?.let { stage ->
                        Text(
                            text = stage,
                            style = MaterialTheme.typography.labelLarge,
                            color = accentColor.copy(alpha = 0.92f)
                        )
                    }

                    nextObjective?.let { objective ->
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .background(accentColor.copy(alpha = 0.12f)).padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("CURRENT OBJECTIVE", fontFamily = OxaniumFont,
                                style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
                                color = accentColor)
                            Text(objective, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 23.sp),
                                color = Color.White)
                            OpeningObjectiveHelp(quest, showControls = false)
                        }
                    }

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
                                text = "TRACK ANOTHER QUEST",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White.copy(alpha = 0.70f)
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
internal fun OpeningObjectiveHelp(quest: QuestSummaryUi, showControls: Boolean = true) {
    if (quest.id != "w1_mq01" || quest.completed) return
    val controller = LocalOpeningController.current ?: return
    val state = controller.uiState.collectAsState().value
    val hint = com.example.starborn.domain.quest.openingHint(
        quest.id, quest.objectiveItems.firstOrNull { !it.completed }?.id, state.completedMilestones, state.currentRoom?.id
    ) ?: return
    if (showControls) {
        com.example.starborn.ui.ObjectiveHelp(
            hint.clue, hint.directions, state.settings.fullDirections, controller::setFullDirections
        )
    } else if (state.settings.fullDirections) {
        Text(
            text = hint.directions,
            color = Color.White.copy(alpha = 0.78f),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
