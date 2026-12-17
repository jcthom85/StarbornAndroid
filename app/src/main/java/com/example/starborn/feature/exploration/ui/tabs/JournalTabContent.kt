package com.example.starborn.feature.exploration.ui.tabs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.feature.exploration.presentation.QuestJournalGrouping
import com.example.starborn.feature.exploration.ui.menu.FieldMenuDesign
import com.example.starborn.feature.exploration.ui.menu.LocalFieldMenuLargeTargets
import com.example.starborn.feature.exploration.ui.menu.LocalFieldMenuHighContrast
import com.example.starborn.feature.exploration.ui.MenuSectionCard
import com.example.starborn.feature.exploration.viewmodel.QuestObjectiveUi
import com.example.starborn.feature.exploration.viewmodel.QuestSummaryUi

enum class QuestJournalPage { ACTIVE, COMPLETED }

@Composable
fun JournalTabContent(
    trackedQuest: QuestSummaryUi?,
    activeQuests: List<QuestSummaryUi>,
    completedQuests: List<QuestSummaryUi>,
    accentColor: Color,
    borderColor: Color,
    onQuestSelected: (String) -> Unit,
    onTrackQuest: ((String) -> Unit)? = null
) {
    var page by rememberSaveable { mutableStateOf(QuestJournalPage.ACTIVE) }
    val resolvedTracked = trackedQuest ?: activeQuests.firstOrNull()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        QuestJournalToggle(
            current = page,
            onSelect = { page = it },
            accentColor = accentColor,
            borderColor = borderColor,
            activeCount = activeQuests.size,
            completedCount = completedQuests.size
        )
        when (page) {
            QuestJournalPage.ACTIVE -> {
                ActiveQuestJournalBody(
                    trackedQuest = resolvedTracked,
                    activeQuests = activeQuests,
                    accentColor = accentColor,
                    borderColor = borderColor,
                    onQuestSelected = onQuestSelected,
                    onTrackQuest = onTrackQuest
                )
            }
            QuestJournalPage.COMPLETED -> CompletedQuestGroups(completedQuests, accentColor, borderColor, onQuestSelected)
        }
    }

}

@Composable
fun QuestJournalToggle(
    current: QuestJournalPage,
    onSelect: (QuestJournalPage) -> Unit,
    accentColor: Color,
    borderColor: Color,
    activeCount: Int? = null,
    completedCount: Int? = null
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(999.dp),
        color = Color(0xE6060C14),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            JournalToggleButton(
                label = if (activeCount != null) "Active ($activeCount)" else "Active",
                selected = current == QuestJournalPage.ACTIVE,
                accentColor = accentColor,
                onClick = { onSelect(QuestJournalPage.ACTIVE) },
                modifier = Modifier.weight(1f)
            )
            JournalToggleButton(
                label = if (completedCount != null) "Completed ($completedCount)" else "Completed",
                selected = current == QuestJournalPage.COMPLETED,
                accentColor = accentColor,
                onClick = { onSelect(QuestJournalPage.COMPLETED) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ActiveQuestJournalBody(
    trackedQuest: QuestSummaryUi?,
    activeQuests: List<QuestSummaryUi>,
    accentColor: Color,
    borderColor: Color,
    onQuestSelected: (String) -> Unit,
    onTrackQuest: ((String) -> Unit)?
) {
    if (activeQuests.isEmpty() && trackedQuest == null) {
        Text(
            text = "No active quests yet.",
            color = Color.White.copy(alpha = 0.75f),
            style = MaterialTheme.typography.bodyMedium
        )
        return
    }
    var expandedIds by rememberSaveable { mutableStateOf(setOf<String>()) }
    val otherActive = remember(activeQuests, trackedQuest?.id) {
        activeQuests.filter { it.id != trackedQuest?.id }
    }
    val mainQuests = remember(otherActive) {
        otherActive.filter { QuestJournalGrouping.isMainQuest(it.id) }
    }
    val sideQuests = remember(otherActive) {
        otherActive.filterNot { QuestJournalGrouping.isMainQuest(it.id) }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        trackedQuest?.let { quest ->
            TrackedQuestHeroCard(
                quest = quest,
                accentColor = accentColor,
                onOpenDetails = { onQuestSelected(quest.id) }
            )
        }
        if (mainQuests.isNotEmpty()) {
            QuestGroupHeader(
                title = "Main Story",
                count = mainQuests.size,
                accentColor = FieldMenuDesign.gold
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                mainQuests.forEach { quest ->
                    key(quest.id) {
                        val isExpanded = quest.id in expandedIds
                        ExpandableQuestCard(
                            quest = quest,
                            accentColor = FieldMenuDesign.gold,
                            borderColor = borderColor,
                            expanded = isExpanded,
                            onToggleExpand = {
                                expandedIds = if (isExpanded) expandedIds - quest.id else expandedIds + quest.id
                            },
                            onOpenDetails = { onQuestSelected(quest.id) },
                            onTrack = onTrackQuest?.let { cb -> { cb(quest.id) } }
                        )
                    }
                }
            }
        }
        if (sideQuests.isNotEmpty()) {
            QuestGroupHeader(
                title = "Side Quests",
                count = sideQuests.size,
                accentColor = accentColor
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                sideQuests.forEach { quest ->
                    key(quest.id) {
                        val isExpanded = quest.id in expandedIds
                        ExpandableQuestCard(
                            quest = quest,
                            accentColor = accentColor,
                            borderColor = borderColor,
                            expanded = isExpanded,
                            onToggleExpand = {
                                expandedIds = if (isExpanded) expandedIds - quest.id else expandedIds + quest.id
                            },
                            onOpenDetails = { onQuestSelected(quest.id) },
                            onTrack = onTrackQuest?.let { cb -> { cb(quest.id) } }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestGroupHeader(
    title: String,
    count: Int,
    accentColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = accentColor.copy(alpha = 0.9f)
        )
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White.copy(alpha = 0.56f)
        )
    }
}

@Composable
private fun TrackedQuestHeroCard(
    quest: QuestSummaryUi,
    accentColor: Color,
    onOpenDetails: () -> Unit
) {
    val highlight = FieldMenuDesign.gold
    val shape = RoundedCornerShape(14.dp)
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
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onOpenDetails),
        shape = shape,
        color = FieldMenuDesign.panel,
        border = BorderStroke(1.dp, highlight.copy(alpha = 0.50f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            highlight.copy(alpha = 0.14f),
                            Color.Transparent
                        )
                    )
                )
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(highlight)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        text = "CURRENTLY TRACKED",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = highlight
                    )
                }
                if (quest.totalStages > 1) {
                    Text(
                        text = "STAGE ${quest.stageIndex + 1}/${quest.totalStages}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White.copy(alpha = 0.62f)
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
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            com.example.starborn.feature.exploration.ui.OpeningObjectiveHelp(quest)
            if (items.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.24f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Full Details",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = highlight.copy(alpha = 0.9f)
                )
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = highlight.copy(alpha = 0.9f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        }
    }
}

@Composable
private fun ExpandableQuestCard(
    quest: QuestSummaryUi,
    accentColor: Color,
    borderColor: Color,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onOpenDetails: () -> Unit,
    onTrack: (() -> Unit)?
) {
    val shape = RoundedCornerShape(12.dp)
    val items = remember(quest.objectiveItems, quest.objectives, quest.completed) {
        if (quest.objectiveItems.isNotEmpty()) {
            quest.objectiveItems
        } else {
            quest.objectives.mapIndexed { idx, text ->
                QuestObjectiveUi(id = "obj_$idx", text = text, completed = quest.completed)
            }
        }
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onToggleExpand),
        color = FieldMenuDesign.panel,
        border = BorderStroke(
            1.dp,
            Color.White.copy(alpha = if (LocalFieldMenuHighContrast.current) 0.65f else if (expanded) 0.28f else 0.11f)
        ),
        shape = shape
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(accentColor.copy(alpha = 0.14f), Color.Transparent)
                    )
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Flag,
                    contentDescription = null,
                    tint = accentColor.copy(alpha = 0.9f),
                    modifier = Modifier.size(16.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = quest.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val preview = quest.currentObjective ?: quest.stageTitle ?: quest.summary
                    if (!expanded && preview.isNotBlank()) {
                        Text(
                            text = preview,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (onTrack != null) {
                    Surface(
                        onClick = onTrack,
                        shape = RoundedCornerShape(999.dp),
                        color = accentColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.BookmarkBorder,
                                contentDescription = "Track quest",
                                tint = accentColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Track",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = Color.White.copy(alpha = 0.65f),
                    modifier = Modifier.size(18.dp)
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quest.stageTitle?.takeIf { it.isNotBlank() }?.let { stage ->
                        Text(
                            text = stage,
                            style = MaterialTheme.typography.labelMedium,
                            color = accentColor.copy(alpha = 0.9f)
                        )
                    }
                    (quest.stageDescription ?: quest.summary).takeIf { it.isNotBlank() }?.let { desc ->
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.76f)
                        )
                    }
                    if (items.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.22f))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Surface(
                            onClick = onOpenDetails,
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White.copy(alpha = 0.06f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Full Details",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = accentColor
                                )
                                Icon(
                                    imageVector = Icons.Filled.ChevronRight,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun QuestObjectiveChecklistRow(
    text: String,
    completed: Boolean,
    accentColor: Color
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (completed) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (completed) accentColor.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.78f),
            modifier = Modifier.padding(top = 2.dp).size(14.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = if (completed) FontWeight.Normal else FontWeight.Medium,
                textDecoration = if (completed) TextDecoration.LineThrough else TextDecoration.None
            ),
            color = Color.White.copy(alpha = if (completed) 0.56f else 0.92f)
        )
    }
}

@Composable
fun JournalToggleButton(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable { onClick() },
        color = if (selected) accentColor.copy(alpha = 0.18f) else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)) else null,
        shape = RoundedCornerShape(999.dp)
    ) {
        Box(
            modifier = Modifier.padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                ),
                color = if (selected) accentColor else FieldMenuDesign.textMuted
            )
        }
    }
}

@Composable
private fun QuestListPanel(
    quests: List<QuestSummaryUi>,
    emptyMessage: String,
    accentColor: Color,
    borderColor: Color,
    onQuestSelected: (String) -> Unit,
    trackedQuestId: String? = null
) {
    if (quests.isEmpty()) {
        Text(
            text = emptyMessage,
            color = FieldMenuDesign.textMuted,
            style = MaterialTheme.typography.bodyMedium
        )
        return
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        quests.forEach { quest ->
            key(quest.id) {
                QuestJournalRow(quest, accentColor, borderColor, onClick = { onQuestSelected(quest.id) }, tracked = quest.id == trackedQuestId)
            }
        }
    }
}

@Composable
fun QuestJournalRow(
    quest: QuestSummaryUi,
    accentColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    tracked: Boolean = false
) {
    val shape = RoundedCornerShape(12.dp)
    val icon = if (quest.completed) Icons.Filled.CheckCircle else Icons.Filled.Flag
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable { onClick() },
        color = FieldMenuDesign.panel,
        border = BorderStroke(
            1.dp,
            if (tracked) FieldMenuDesign.gold.copy(alpha = 0.55f)
            else Color.White.copy(alpha = if (LocalFieldMenuHighContrast.current) 0.65f else 0.11f)
        ),
        shape = shape
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            accentColor.copy(alpha = if (quest.completed) 0.12f else 0.18f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor.copy(alpha = if (quest.completed) 0.72f else 0.9f),
                modifier = Modifier.size(18.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = quest.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        ),
                        color = com.example.starborn.ui.components.StarbornDialogTokens.Cream,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (quest.completed) "COMPLETED" else if (tracked) "TRACKED" else "ACTIVE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                            letterSpacing = 0.6.sp
                        ),
                        color = accentColor.copy(alpha = if (quest.completed) 0.78f else 0.90f)
                    )
                }
                quest.stageTitle?.takeIf { it.isNotBlank() && !quest.completed }?.let { stage ->
                    Text(
                        text = stage,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                        color = accentColor.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val objectives = if (quest.completed) emptyList() else listOfNotNull(quest.currentObjective)
                if (objectives.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        objectives.forEach { objective ->
                            QuestObjectiveLine(
                                text = objective,
                                completed = quest.completed,
                                accentColor = accentColor
                            )
                        }
                    }
                } else {
                    quest.summary.takeIf { it.isNotBlank() }?.let { summary ->
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.5.sp,
                                lineHeight = 19.sp
                            ),
                            color = com.example.starborn.ui.components.StarbornDialogTokens.Muted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestObjectiveLine(
    text: String,
    completed: Boolean,
    accentColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Icon(
            imageVector = if (completed) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (completed) accentColor.copy(alpha = 0.62f) else Color.White.copy(alpha = 0.56f),
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 13.5.sp,
                lineHeight = 18.sp
            ),
            color = Color.White.copy(alpha = if (completed) 0.62f else 0.82f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun QuestJournalSectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = FieldMenuDesign.panel,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.05f),
                            Color.Transparent
                        )
                    )
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                title.uppercase(),
                color = Color.White.copy(alpha = 0.82f),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            content()
        }
    }
}


@Composable
fun CompletedQuestGroups(
    quests: List<QuestSummaryUi>,
    accentColor: Color,
    borderColor: Color,
    onQuestSelected: (String) -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(listOf<String>()) }
    if (quests.isEmpty()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = FieldMenuDesign.panel,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
        ) {
            Text(
                text = "No completed quests yet.",
                color = FieldMenuDesign.textMuted,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(18.dp)
            )
        }
        return
    }
    val grouped = remember(quests) {
        quests.groupBy { QuestJournalGrouping.group(it.id) }
            .toSortedMap(QuestJournalGrouping.comparator)
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        grouped.forEach { (group, entries) ->
            val open = group in expanded
            Surface(
                onClick = { expanded = if (open) expanded - group else expanded + group },
                modifier = Modifier.fillMaxWidth(),
                color = Color.Transparent,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    1.dp,
                    if (open) FieldMenuDesign.gold.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.12f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    com.example.starborn.ui.components.StarbornDialogTokens.MidnightTop.copy(alpha = 0.94f),
                                    com.example.starborn.ui.components.StarbornDialogTokens.MidnightBottom.copy(alpha = 0.96f)
                                )
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = group,
                            color = com.example.starborn.ui.components.StarbornDialogTokens.Cream,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = com.example.starborn.ui.components.StarbornDialogTokens.Emerald.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, com.example.starborn.ui.components.StarbornDialogTokens.Emerald.copy(alpha = 0.42f))
                        ) {
                            Text(
                                text = "${entries.size}",
                                color = com.example.starborn.ui.components.StarbornDialogTokens.Emerald,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Icon(
                        imageVector = if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (open) "Collapse $group" else "Expand $group",
                        tint = if (open) FieldMenuDesign.gold else FieldMenuDesign.textMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            AnimatedVisibility(visible = open) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    entries.sortedBy { it.title }.forEach { quest ->
                        key(quest.id) {
                            QuestJournalRow(
                                quest = quest,
                                accentColor = com.example.starborn.ui.components.StarbornDialogTokens.Emerald,
                                borderColor = borderColor,
                                onClick = { onQuestSelected(quest.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}
