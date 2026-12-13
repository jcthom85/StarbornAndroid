package com.example.starborn.feature.exploration.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.starborn.feature.exploration.viewmodel.QuestSummaryUi

/** Transparent space shared by the Menu, south exit, scene entities and notices. */
internal object ExplorationControlSpacing {
    val menuBottomPadding = 16.dp
    val southExitBottomClearance = 86.dp
    val sceneBottomClearance = 132.dp
    val noticeBottomClearance = 160.dp
}

@Composable
internal fun ExplorationBottomControls(
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isTutorialBeacon: Boolean = false,
    trackedQuest: QuestSummaryUi? = null,
    activeQuestCount: Int = 0,
    accentColor: Color = Color(0xFF7FE6FF),
    onOpenQuestPeek: (() -> Unit)? = null,
    questNotice: (@Composable () -> Unit)? = null
) {
    Box(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 0.dp)
            .padding(bottom = ExplorationControlSpacing.menuBottomPadding)
            .testTag("exploration-bottom-controls"),
        contentAlignment = Alignment.BottomCenter
    ) {
        Row(
            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (questNotice != null) {
                    questNotice()
                } else if (trackedQuest != null && onOpenQuestPeek != null) {
                    QuestPeekIconButton(
                        quest = trackedQuest,
                        activeQuestCount = activeQuestCount,
                        accentColor = accentColor,
                        enabled = enabled,
                        onClick = onOpenQuestPeek,
                        modifier = Modifier.testTag("exploration-quest-peek-button")
                    )
                }
            }
            MenuToggleButton(
                isOpen = false,
                onToggle = onOpenMenu,
                enabled = enabled,
                isTutorialBeacon = isTutorialBeacon,
                modifier = Modifier.testTag("exploration-menu-button")
            )
        }
    }
}
