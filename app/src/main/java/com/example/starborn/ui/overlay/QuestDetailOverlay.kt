package com.example.starborn.ui.overlay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.ui.components.StarbornDialogActionRow
import com.example.starborn.ui.components.StarbornDialogBadge
import com.example.starborn.ui.components.StarbornDialogHairline
import com.example.starborn.ui.components.StarbornDialogTokens
import com.example.starborn.ui.components.StarbornDialogTone
import com.example.starborn.ui.components.maestroTag
import com.example.starborn.ui.events.QuestBannerType
import com.example.starborn.ui.events.UiEvent
import com.example.starborn.ui.theme.OxaniumFont
import kotlinx.coroutines.delay

@Composable
fun QuestDetailOverlay(
    state: com.example.starborn.ui.events.QuestPresentationState,
    gradientColor: Color,
    outlineColor: Color,
    deferShowing: Boolean = false,
    modifier: Modifier = Modifier,
    onPresentationVisibleChanged: (Boolean) -> Unit = {},
    onPresentationStarted: (QuestBannerType) -> Unit = {},
    onShowDetails: (String) -> Unit
) {
    val current = state.important.firstOrNull()
    val visible = current != null && !deferShowing
    val entrance = remember(current) { Animatable(0f) }
    LaunchedEffect(current, visible) {
        if (visible) { entrance.snapTo(0f); entrance.animateTo(1f, tween(420)) }
    }
    LaunchedEffect(current, visible) {
        onPresentationVisibleChanged(visible)
        if (visible && current != null && state.markStarted(current) &&
            current is com.example.starborn.ui.events.QuestPresentationState.Important.Detail) {
            onPresentationStarted(current.event.type)
        }
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { onPresentationVisibleChanged(false) }
    }
    fun dismiss() { current?.let(state::dismissImportant) }
    androidx.activity.compose.BackHandler(enabled = visible) { dismiss() }
    // Unmount immediately when a scene takes focus; an exit animation must not cover dialogue.
    if (visible) Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = entrance.value }
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null
            ) {}
            .padding(horizontal = 20.dp, vertical = 40.dp),
        contentAlignment = Alignment.Center
    ) {
        when (current) {
            is com.example.starborn.ui.events.QuestPresentationState.Important.Detail -> QuestDetailCard(
                detail = current.event,
                gradientColor = gradientColor,
                outlineColor = outlineColor,
                onDismiss = ::dismiss,
                onShowDetails = onShowDetails
            )
            is com.example.starborn.ui.events.QuestPresentationState.Important.Summary -> QuestSummaryCard(
                data = current.event,
                accentColor = gradientColor,
                onDismiss = ::dismiss,
                onShowDetails = { id -> dismiss(); onShowDetails(id) }
            )
            null -> Unit
        }
    }
}

@Composable
private fun QuestDetailObjectiveRow(
    text: String,
    completed: Boolean,
    accentColor: Color
) {
    val icon = if (completed) Icons.Filled.CheckBox else Icons.Outlined.CheckBoxOutlineBlank
    val iconTint = if (completed) StarbornDialogTokens.Emerald else accentColor

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(11.dp),
        color = Color.White.copy(alpha = 0.045f),
        border = BorderStroke(1.dp, (if (completed) StarbornDialogTokens.Emerald else accentColor).copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = if (completed) "Completed objective" else "Incomplete objective",
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 16.sp,
                    lineHeight = 22.sp
                ),
                color = if (completed) StarbornDialogTokens.Muted else StarbornDialogTokens.BodyText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun QuestDetailCard(
    detail: UiEvent.ShowQuestDetail,
    gradientColor: Color,
    outlineColor: Color,
    onDismiss: () -> Unit,
    onShowDetails: (String) -> Unit
) {
    val tone = when (detail.type) {
        QuestBannerType.NEW -> StarbornDialogTone.GOLD
        QuestBannerType.COMPLETED -> StarbornDialogTone.GOLD
        QuestBannerType.FAILED -> StarbornDialogTone.CORAL
        QuestBannerType.PROGRESS -> StarbornDialogTone.SKY
    }
    val accent = tone.accent
    val isNewQuest = detail.type == QuestBannerType.NEW
    val shimmerSweep = remember(detail.questId, detail.type) { Animatable(-1.55f) }

    LaunchedEffect(isNewQuest, detail.questId, detail.type) {
        if (isNewQuest) {
            while (true) {
                shimmerSweep.snapTo(-1.55f)
                shimmerSweep.animateTo(
                    targetValue = 2.55f,
                    animationSpec = tween(durationMillis = 2300, easing = LinearEasing)
                )
                delay(850)
            }
        }
    }

    val icon = when (detail.type) {
        QuestBannerType.NEW -> Icons.Filled.Star
        QuestBannerType.COMPLETED -> Icons.Filled.CheckCircle
        QuestBannerType.FAILED -> Icons.Filled.Warning
        QuestBannerType.PROGRESS -> Icons.Filled.CheckCircle
    }
    val heading = when (detail.type) {
        QuestBannerType.NEW -> "New Quest"
        QuestBannerType.COMPLETED -> "Quest Completed"
        QuestBannerType.FAILED -> "Quest Failed"
        QuestBannerType.PROGRESS -> "Quest Updated"
    }

    val shape = RoundedCornerShape(22.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth(0.94f)
            .widthIn(max = 480.dp)
            .clickable(onClick = onDismiss)
            .semantics { contentDescription = "Quest Detail Popup" },
        shape = shape,
        shadowElevation = 20.dp,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(tone.glassTop, tone.glassBottom)))
                .then(
                    if (isNewQuest) {
                        Modifier.graphicsLayer {
                            compositingStrategy = CompositingStrategy.Offscreen
                        }
                    } else {
                        Modifier
                    }
                )
                .then(
                    if (isNewQuest) {
                        Modifier.drawWithContent {
                            drawContent()
                            val sweep = shimmerSweep.value
                            val shimmerAlpha = when {
                                sweep < -1.05f -> 0f
                                sweep < -0.60f -> ((sweep + 1.05f) / 0.45f).coerceIn(0f, 1f)
                                sweep > 2.05f -> 0f
                                sweep > 1.60f -> ((2.05f - sweep) / 0.45f).coerceIn(0f, 1f)
                                else -> 1f
                            }
                            if (shimmerAlpha > 0f) {
                                val x = size.width * sweep
                                drawRect(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            accent.copy(alpha = 0.13f * shimmerAlpha),
                                            Color.White.copy(alpha = 0.11f * shimmerAlpha),
                                            accent.copy(alpha = 0.08f * shimmerAlpha),
                                            Color.Transparent
                                        ),
                                        start = Offset(x - size.width * 0.30f, 0f),
                                        end = Offset(x + size.width * 0.16f, size.height)
                                    )
                                )
                            }
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            StarbornDialogHairline(tone = tone)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(18.dp)
                            )
                            StarbornDialogBadge(label = heading, color = accent)
                        }
                        Text(
                            text = detail.questTitle,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = OxaniumFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                lineHeight = 28.sp
                            ),
                            color = StarbornDialogTokens.Cream,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "Dismiss",
                            tint = StarbornDialogTokens.Muted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = detail.summary,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 17.5.sp,
                        lineHeight = 25.sp
                    ),
                    color = StarbornDialogTokens.BodyText
                )
                if (detail.objectives.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        detail.objectives.forEach { line ->
                            QuestDetailObjectiveRow(
                                text = line,
                                completed = detail.type == QuestBannerType.COMPLETED,
                                accentColor = accent
                            )
                        }
                    }
                }
                StarbornDialogActionRow(
                    primaryLabel = "Continue",
                    onPrimary = onDismiss,
                    tone = tone,
                    primaryModifier = Modifier.maestroTag(
                        "quest-continue-${detail.type.name.lowercase()}-${detail.questId}"
                    ),
                    dismissLabel = "Details",
                    onDismiss = {
                        onDismiss()
                        onShowDetails(detail.questId)
                    }
                )
            }
        }
    }
}



