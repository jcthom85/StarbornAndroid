package com.example.starborn.ui.overlay

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.ui.components.StarbornDialogBadge
import com.example.starborn.ui.components.StarbornDialogHairline
import com.example.starborn.ui.components.StarbornDialogPrimaryButton
import com.example.starborn.ui.components.StarbornDialogTokens
import com.example.starborn.ui.components.StarbornDialogTone
import com.example.starborn.ui.components.maestroTag
import com.example.starborn.ui.events.SummaryType
import com.example.starborn.ui.events.UiEvent
import com.example.starborn.ui.theme.OxaniumFont

@Composable
internal fun QuestSummaryCard(
    data: UiEvent.ShowQuestSummary,
    palette: QuestHudPalette,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit,
    onShowDetails: (String) -> Unit
) {
    val tone = palette.tone()
    val shape = RoundedCornerShape(22.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth(0.94f)
            .widthIn(max = 480.dp)
            .semantics { contentDescription = "Quest Summary Popup" },
        shape = shape,
        border = BorderStroke(1.dp, palette.border.copy(alpha = 0.65f)),
        color = Color.Transparent,
        shadowElevation = 20.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(tone.glassTop, tone.glassBottom)))
        ) {
            StarbornDialogHairline(tone = tone)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    StarbornDialogBadge(label = "Quest Log", color = palette.accent)
                    Text(
                        text = "Quest Updates",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = OxaniumFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp
                        ),
                        color = StarbornDialogTokens.Cream
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    data.entries.forEach { entry ->
                        QuestSummaryEntryRow(
                            questId = entry.questId,
                            type = entry.type,
                            questTitle = entry.questTitle,
                            objectiveTitle = entry.objectiveTitle,
                            roomAccent = palette.accent,
                            onDetails = { onShowDetails(entry.questId) }
                        )
                    }
                }
                StarbornDialogPrimaryButton(
                    label = "Continue",
                    onClick = onDismiss,
                    tone = tone,
                    modifier = Modifier
                        .fillMaxWidth()
                        .maestroTag("quest-summary-continue")
                )
            }
        }
    }
}

@Composable
private fun QuestSummaryEntryRow(
    questId: String,
    type: SummaryType,
    questTitle: String,
    objectiveTitle: String?,
    roomAccent: Color,
    onDetails: () -> Unit
) {
    val accent = when (type) {
        SummaryType.ACCEPTED -> roomAccent
        SummaryType.UPDATED -> roomAccent
        SummaryType.COMPLETED -> StarbornDialogTokens.Gold
        SummaryType.FAILED -> StarbornDialogTokens.Coral
    }
    val icon = when (type) {
        SummaryType.ACCEPTED -> Icons.Filled.Flag
        SummaryType.UPDATED -> Icons.Filled.CheckCircle
        SummaryType.COMPLETED -> Icons.Filled.CheckCircle
        SummaryType.FAILED -> Icons.Filled.Warning
    }
    val label = when (type) {
        SummaryType.ACCEPTED -> "Accepted"
        SummaryType.UPDATED -> "Updated"
        SummaryType.COMPLETED -> "Completed"
        SummaryType.FAILED -> "Failed"
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .maestroTag("quest-summary-${type.name.lowercase()}-$questId"),
        shape = RoundedCornerShape(13.dp),
        color = Color.White.copy(alpha = 0.045f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = OxaniumFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        letterSpacing = 1.sp
                    ),
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = questTitle,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = OxaniumFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    ),
                    color = StarbornDialogTokens.Cream,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                objectiveTitle?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 15.sp),
                        color = StarbornDialogTokens.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            TextButton(onClick = onDetails) {
                Text(
                    text = "Details",
                    color = accent,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = OxaniumFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                )
            }
        }
    }
}





