package com.example.starborn.feature.exploration.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    questNotice: (@Composable () -> Unit)? = null,
    exitLabel: String? = null,
    exitContentDescription: String? = null,
    onExit: (() -> Unit)? = null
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
        Column(
            modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (questNotice != null) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .fillMaxWidth()
                        // Leave the entire south touch target free above the menu row.
                        .padding(bottom = ExplorationControlSpacing.southExitBottomClearance)
                ) {
                    questNotice()
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (trackedQuest != null && onOpenQuestPeek != null) {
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
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                    if (!exitLabel.isNullOrBlank() && onExit != null) {
                        Surface(
                            onClick = onExit,
                            enabled = enabled,
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xE0080F18),
                            border = BorderStroke(
                                1.1.dp,
                                accentColor.copy(alpha = if (enabled) 0.54f else 0.24f)
                            ),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .height(46.dp)
                                .testTag("exploration-exit-button")
                                .semantics {
                                    if (!exitContentDescription.isNullOrBlank()) {
                                        contentDescription = exitContentDescription
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                accentColor.copy(alpha = 0.14f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                                    .padding(horizontal = 13.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = "↩",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = accentColor,
                                    modifier = Modifier.clearAndSetSemantics { }
                                )
                                Text(
                                    text = exitLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.2.sp
                                    ),
                                    color = Color(0xFFFFF8EC),
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
