package com.example.starborn.desktop.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.starborn.desktop.DesktopAppServices
import com.example.starborn.feature.exploration.ui.menu.FieldMenuDesign
import com.example.starborn.ui.events.*
import com.example.starborn.domain.quest.nextObjectiveText
import kotlinx.coroutines.delay

private fun questHeading(type: QuestBannerType) = when (type) {
    QuestBannerType.NEW -> "New Quest"
    QuestBannerType.COMPLETED -> "Quest Completed"
    QuestBannerType.FAILED -> "Quest Failed"
    QuestBannerType.PROGRESS -> "Quest Updated"
}

@Composable
internal fun DesktopQuestPresentation(
    services: DesktopAppServices,
    state: QuestPresentationState,
    sceneBlocked: Boolean,
    maxBannerWidth: androidx.compose.ui.unit.Dp = 560.dp,
    topPadding: androidx.compose.ui.unit.Dp = 20.dp,
    onDetails: (String) -> Unit
) {
    val current = state.important.firstOrNull()
    val visible = current != null && !sceneBlocked
    fun dismissCurrent() { current?.let(state::dismissImportant) }
    val focus = remember { FocusRequester() }
    val ui by services.exploration.uiState.collectAsState()
    val accent = ui.theme?.accent?.takeIf { it.size >= 3 }?.let { Color(it[0], it[1], it[2], it.getOrElse(3) { 1f }) } ?: Color(0xFF80E0FF)
    val settings by services.userSettingsStore.settings.collectAsState(initial = com.example.starborn.data.local.UserSettings())
    LaunchedEffect(current, visible) {
        if (visible && current != null) {
            withFrameNanos { }
            focus.requestFocus()
            if (state.markStarted(current) && current is QuestPresentationState.Important.Detail) {
                services.exploration.playQuestPresentationCue(when (current.event.type) {
                    QuestBannerType.NEW -> "quest_new"
                    QuestBannerType.COMPLETED -> "quest_complete"
                    QuestBannerType.PROGRESS -> "quest_update"
                    QuestBannerType.FAILED -> "error"
                })
            }
        }
    }
    val sweep = remember(current) { Animatable(-1.55f) }
    LaunchedEffect(current, visible, settings.disableFlashes) {
        if (visible && !settings.disableFlashes && current is QuestPresentationState.Important.Detail && current.event.type == QuestBannerType.NEW) {
            while (true) {
                sweep.snapTo(-1.55f)
                sweep.animateTo(2.55f, tween(2300, easing = LinearEasing))
                delay(850)
            }
        }
    }
    Box(Modifier.fillMaxSize().focusRequester(focus).onPreviewKeyEvent {
        if (visible && it.key in listOf(Key.Enter, Key.Spacebar, Key.Escape)) {
            if (it.type == KeyEventType.KeyUp) dismissCurrent()
            true
        } else false
    }.focusable()) {
        if (visible) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .55f))
                .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {},
                contentAlignment = Alignment.Center) {
                Surface(Modifier.padding(24.dp).clickable(onClick = ::dismissCurrent).widthIn(max = 600.dp).fillMaxWidth().heightIn(max = 700.dp), shape = RoundedCornerShape(14.dp), color = FieldMenuDesign.panel,
                    border = BorderStroke(1.dp, accent.copy(alpha = .5f))) {
                    Column(Modifier.background(Brush.horizontalGradient(listOf(accent.copy(alpha = .18f), Color.Transparent)))
                        .drawWithContent {
                            drawContent()
                            if (!settings.disableFlashes && current is QuestPresentationState.Important.Detail && current.event.type == QuestBannerType.NEW) {
                                val x = size.width * sweep.value
                                drawRect(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = .10f), Color.Transparent), Offset(x - size.width * .2f, 0f), Offset(x + size.width * .2f, size.height)))
                            }
                        }.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        val detail = (current as? QuestPresentationState.Important.Detail)?.event
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(when (detail?.type) { QuestBannerType.NEW -> Icons.Default.Star; QuestBannerType.FAILED -> Icons.Default.Warning; else -> Icons.Default.CheckCircle }, null, tint = accent)
                            Spacer(Modifier.width(10.dp))
                            Text(detail?.type?.let(::questHeading) ?: "Quest Summary", Modifier.weight(1f), color = accent, style = MaterialTheme.typography.titleMedium)
                            IconButton(onClick = ::dismissCurrent) { Icon(Icons.Default.Close, "Dismiss quest popup") }
                        }
                        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            when (current) {
                                is QuestPresentationState.Important.Detail -> {
                                    Text(current.event.questTitle, style = MaterialTheme.typography.headlineSmall)
                                    Text(current.event.summary)
                                    current.event.objectives.forEach { line ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Icon(if (current.event.type == QuestBannerType.COMPLETED) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked, null, Modifier.size(18.dp), tint = accent)
                                            Text(line, Modifier.weight(1f))
                                        }
                                    }
                                }
                                is QuestPresentationState.Important.Summary -> current.event.entries.forEach { entry ->
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("${entry.type.name.lowercase().replaceFirstChar { it.uppercase() }} · ${entry.questTitle}", color = accent)
                                        entry.objectiveTitle?.let { Text(it) }
                                        TextButton(onClick = { dismissCurrent(); onDetails(entry.questId) }) { Text("Details") }
                                    }
                                }
                                null -> Unit
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            detail?.let { TextButton(onClick = { dismissCurrent(); onDetails(it.questId) }) { Text("Details") } }
                            Button(onClick = ::dismissCurrent) { Text("Continue") }
                        }
                    }
                }
            }
        }
        val update = state.updates.firstOrNull()
        val showUpdate = update != null && !sceneBlocked && current == null
        var updateShowing by remember(update) { mutableStateOf(true) }
        var updateSwipe by remember(update) { mutableFloatStateOf(0f) }
        val checkProgress = questObjectiveFeedbackProgress(state, update, showUpdate && updateShowing, settings.disableScreenshake) {
            services.exploration.playQuestPresentationCue("quest_update")
        }
        DisposableEffect(update, showUpdate) {
            onDispose {
                if (showUpdate && update != null && updateShowing) {
                    state.dismissUpdateIfSeen(update)
                }
            }
        }
        LaunchedEffect(update, showUpdate) {
            if (showUpdate && update != null) {
                var remainingMs = (3200L - state.updateShownMillis(update)).coerceAtLeast(0L)
                val stepMs = 100L
                while (remainingMs > 0L) {
                    delay(stepMs)
                    remainingMs -= stepMs
                    state.recordUpdateShown(update, stepMs)
                }
                updateShowing = false
            }
        }
        AnimatedVisibility(showUpdate && updateShowing, Modifier.align(Alignment.TopCenter).padding(top = topPadding, start = 16.dp, end = 16.dp),
            enter = slideInVertically(tween(220, easing = LinearOutSlowInEasing)) { -it } + fadeIn(tween(220)),
            exit = slideOutVertically(tween(180, easing = FastOutLinearInEasing)) { -it } + fadeOut(tween(180))) {
            Surface(Modifier.graphicsLayer { translationX = updateSwipe }.pointerInput(update) {
                detectHorizontalDragGestures(onDragStart = { updateSwipe = 0f },
                    onDragCancel = { updateSwipe = 0f },
                    onDragEnd = { if (kotlin.math.abs(updateSwipe) >= 56.dp.toPx()) updateShowing = false else updateSwipe = 0f },
                    onHorizontalDrag = { change, amount -> change.consume(); updateSwipe += amount })
            }.clickable { updateShowing = false }.widthIn(max = maxBannerWidth).fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, color = FieldMenuDesign.panel, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, accent.copy(alpha = .5f))) {
                Row(Modifier.padding(horizontal = 15.dp, vertical = 12.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Quest Updated", color = accent, style = MaterialTheme.typography.labelLarge)
                        Text(update?.questTitle.orEmpty(), style = MaterialTheme.typography.titleMedium)
                        update?.objectives?.forEach { objective ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (objective.role == QuestObjectiveRole.JUST_COMPLETED) {
                                    QuestObjectiveCheckmark(accent, checkProgress, showPulse = !settings.disableFlashes)
                                } else {
                                    Icon(if (objective.completed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                        null, Modifier.size(18.dp).padding(1.dp), tint = FieldMenuDesign.textMuted)
                                }
                                Text(when (objective.role) {
                                    QuestObjectiveRole.JUST_COMPLETED -> "Completed: ${objective.text}"
                                    QuestObjectiveRole.NEXT ->
                                        "Next: ${nextObjectiveText(update.questId, objective.id, ui.currentRoom?.id, objective.text)}"
                                    QuestObjectiveRole.STANDARD -> objective.text
                                }, color = if (objective.completed) FieldMenuDesign.textMuted else FieldMenuDesign.text)
                            }
                        }
                        update?.remainingObjectiveCount?.takeIf { it > 0 }?.let { Text("+$it more objectives", color = FieldMenuDesign.textMuted) }
                    }
                    IconButton(onClick = { updateShowing = false }) { Icon(Icons.Default.Close, "Dismiss quest update") }
                }
            }
        }
        LaunchedEffect(updateShowing, showUpdate) {
            if (!updateShowing && showUpdate && update != null) { delay(180); state.dismissUpdate(update) }
        }
        val toast = state.toasts.firstOrNull()
        val showToast = toast != null && !sceneBlocked && current == null && update == null
        LaunchedEffect(toast, showToast) { if (showToast) { delay(1800); if (state.toasts.firstOrNull() == toast) state.toasts.removeAt(0) } }
        if (showToast) Surface(Modifier.align(Alignment.BottomCenter).padding(start = 16.dp, end = 16.dp, bottom = 68.dp).widthIn(max = maxBannerWidth).clickable { if (state.toasts.firstOrNull() == toast) state.toasts.removeAt(0) }, color = FieldMenuDesign.panel, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, accent.copy(alpha = .32f))) {
            Text(toast!!.text, Modifier.padding(horizontal = 15.dp, vertical = 11.dp).semantics { liveRegion = LiveRegionMode.Polite })
        }
    }
}
