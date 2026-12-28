@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.example.starborn.desktop.ui

import com.example.starborn.feature.exploration.viewmodel.ScriptedTravelStyle
import com.example.starborn.domain.audio.World2Cues
import com.example.starborn.domain.audio.World2Sound
import com.example.starborn.domain.environment.EnvironmentalGeometry
import com.example.starborn.domain.prompt.isFieldMenuInstruction

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.starborn.desktop.DesktopAppServices
import com.example.starborn.desktop.DesktopAction
import com.example.starborn.desktop.DesktopKeyBindings
import com.example.starborn.feature.exploration.presentation.*
import com.example.starborn.ui.cinematic.CarbonCinemaActionButton
import com.example.starborn.ui.cinematic.CarbonRoomSetpieceControls
import com.example.starborn.ui.cinematic.CarbonCinematicExitCurtain
import com.example.starborn.ui.cinematic.rememberCinematicExit
import com.example.starborn.domain.model.actionKey
import com.example.starborn.domain.model.GenericAction
import com.example.starborn.domain.model.Room
import com.example.starborn.domain.model.RoomAction
import com.example.starborn.domain.model.ToggleAction
import com.example.starborn.domain.model.TravelAction
import com.example.starborn.feature.exploration.ui.menu.FieldMenuDesign
import java.util.Locale
import kotlinx.coroutines.flow.collect
import kotlin.math.roundToInt

private val TitleWarmColor = Color(0xFFFF9F2E)
private val TitleCyanColor = Color(0xFF63E6FF)
private val HealthGreen = Color(0xFF00E676)
private val ShieldBlue = Color(0xFF2979FF)
private val NeonPink = Color(0xFFFF007F)

data class ActiveDialogueSession(
    val npcName: String,
    val npcRole: String,
    val portraitId: String,
    val text: String,
    val choices: List<String>
)

@Composable
fun DesktopExplorationScreen(
    services: DesktopAppServices,
    onEnterCombat: (List<String>) -> Unit,
    onOpenHub: () -> Unit,
    onOpenFieldKit: () -> Unit,
    onOpenFishing: () -> Unit,
    onOpenArcade: () -> Unit,
    onReturnToMenu: () -> Unit,
    onQuitToDesktop: (() -> Unit)? = null
) {
    DesktopExplorationTheme(services) {
        DesktopExplorationContent(services, onEnterCombat, onOpenHub, onOpenFieldKit, onOpenFishing, onOpenArcade, onReturnToMenu, onQuitToDesktop)
    }
}

@Composable
private fun DesktopExplorationContent(services: DesktopAppServices, onEnterCombat: (List<String>) -> Unit,
    onOpenHub: () -> Unit, onOpenFieldKit: () -> Unit, onOpenFishing: () -> Unit,
    onOpenArcade: () -> Unit, onReturnToMenu: () -> Unit, onQuitToDesktop: (() -> Unit)?) {
    val drawer = remember { ExplorationDrawerState() }
    val settings = LocalExplorationSettings.current
    val environmentMemory=remember { com.example.starborn.domain.environment.EnvironmentalSceneMemory() }
    val environmentSession by services.sessionStore.state.collectAsState()
    val runtime = remember(services) { services.exploration }
    val ui by runtime.uiState.collectAsState()
    val roomSetpiece = roomSetpiecePresentation(ui)
    val cutoffAction = roomSetpiece?.actions?.filterIsInstance<GenericAction>()
        ?.firstOrNull { it.actionEvent == "w1_mq01_cut_test_power" }
    var cutoffActivated by remember(cutoffAction) { mutableStateOf(false) }
    fun inspectWithFeedback(action: RoomAction) {
        if (!settings.disableHaptics) {
            when {
                ui.actionHints[action.actionKey()]?.locked == true -> services.gamepadService.rumbleReject()
                (action as? GenericAction)?.actionEvent == "w1_mq01_cut_test_power" -> services.gamepadService.rumbleConfirm()
                action is ToggleAction -> services.gamepadService.rumbleClick()
                action !is TravelAction -> services.gamepadService.rumbleTick(0.36f)
            }
        }
        runtime.inspectRoomAction(action)
    }
    fun cutBenchPower() {
        if (cutoffAction == null || cutoffActivated) return
        cutoffActivated = true
        inspectWithFeedback(cutoffAction)
    }
    val menuOpen = ui.isMenuOverlayVisible
    val foreground = LocalDesktopForeground.current
    var dialogueRevealRequest by remember(ui.activeDialogue?.line?.id) { mutableIntStateOf(0) }
    var dialogueRevealed by remember(ui.activeDialogue?.line?.id) { mutableStateOf(false) }
    var shopId by remember { mutableStateOf<String?>(null) }
    var cookingSource by remember { mutableStateOf<String?>(null) }
    var controlsOpen by remember { mutableStateOf(false) }
    val actionsOpen = ui.roomActionsVisible
    var quickLoadOpen by remember { mutableStateOf(false) }
    var restNotice by remember { mutableStateOf<com.example.starborn.feature.exploration.viewmodel.ExplorationEvent.RestRecovered?>(null) }
    val bindings by services.userSettingsStore.keyBindings.collectAsState(initial = DesktopKeyBindings())
    var environmentPreview by remember { mutableStateOf(false) }
    val questPresentations = services.questPresentations
    val fadeAlpha = remember { androidx.compose.animation.core.Animatable(0f) }
    val keyboardFocus = remember { FocusRequester() }
    DisposableEffect(runtime, foreground) {
        runtime.setExplorationVisible(foreground)
        onDispose { runtime.setExplorationVisible(false) }
    }
    LaunchedEffect(runtime) {
        runtime.events.collect { event ->
            when (event) {
                is com.example.starborn.feature.exploration.viewmodel.ExplorationEvent.EnterCombat -> onEnterCombat(event.enemyIds)
                is com.example.starborn.feature.exploration.viewmodel.ExplorationEvent.OpenShop -> shopId = event.shopId
                is com.example.starborn.feature.exploration.viewmodel.ExplorationEvent.OpenTinkering -> {
                    services.pendingBenchRecipe = event.recipeId
                    services.openTinkeringOnNextFieldKit = true
                    onOpenFieldKit()
                }
                is com.example.starborn.feature.exploration.viewmodel.ExplorationEvent.OpenCooking -> cookingSource = event.sourceId ?: "Cooking"
                is com.example.starborn.feature.exploration.viewmodel.ExplorationEvent.RestRecovered -> restNotice = event
                is com.example.starborn.feature.exploration.viewmodel.ExplorationEvent.OpenFishing -> {
                    services.activeFishingZone = event.zoneId; onOpenFishing()
                }
                is com.example.starborn.feature.exploration.viewmodel.ExplorationEvent.OpenArcade -> {
                    services.activeArcadeCabinet = event.cabinetId; onOpenArcade()
                }
                com.example.starborn.feature.exploration.viewmodel.ExplorationEvent.ReturnToHub -> onOpenHub()
                else -> Unit
            }
        }
    }
    LaunchedEffect(ui.fadeOverlay?.id) {
        ui.fadeOverlay?.let { fade ->
            fadeAlpha.snapTo(fade.fromAlpha)
            fadeAlpha.animateTo(fade.toAlpha, androidx.compose.animation.core.tween(fade.durationMillis))
            runtime.onFadeOverlayFinished(fade.id)
        }
    }
    val roomTransition = ui.roomTransition
    val scriptedTravelActive = roomTransition?.scriptedStyle != null
    val moveProgress = remember(roomTransition?.id) { Animatable(if (roomTransition == null) 1f else 0f) }
    val backdropProgress = if (scriptedTravelActive) {
        if (moveProgress.value < .5f) 0f else 1f
    } else moveProgress.value
    LaunchedEffect(roomTransition?.id) {
        roomTransition ?: return@LaunchedEffect
        val playCue = { cue: String ->
            services.audioDriver.executeAll(listOf(com.example.starborn.domain.audio.AudioCommand.Play(
                com.example.starborn.domain.audio.AudioCueType.UI, cue, fadeMs = 0)))
        }
        val style = roomTransition.scriptedStyle
        val boarding = style == ScriptedTravelStyle.ASTRA_BOARDING && "w2_mq05" in ui.activeQuests
        if (style == null) {
            val surface = World2Sound.surface(roomTransition.toRoomId, ui.roomState["sluice_drained"] == true)
            val stepCue = surface?.cue ?: com.example.starborn.domain.audio.AudioRouter.resolveRoomStepCue(
                roomId = roomTransition.toRoomId,
                env = ui.currentRoom?.env,
                weather = ui.currentRoom?.weather
            )
            stepCue?.let { cueId ->
                if (!settings.disableHaptics) {
                    if (surface?.click == true) services.gamepadService.rumbleClick(surface.touch)
                    else services.gamepadService.rumbleTick(surface?.touch ?: .22f)
                }
                val stepPan = com.example.starborn.domain.audio.AudioRouter.directionToStereoPan(roomTransition.direction)
                val stepPitch = 0.96f + kotlin.random.Random.nextFloat() * 0.08f
                services.audioDriver.executeAll(
                    listOf(
                        com.example.starborn.domain.audio.AudioCommand.Play(
                            type = com.example.starborn.domain.audio.AudioCueType.UI,
                            cueId = cueId,
                            fadeMs = 0L,
                            gain = surface?.gain ?: .36f,
                            pitch = stepPitch,
                            pan = stepPan
                        )
                    )
                )
            }
            val stepDurationMs = if (settings.disableScreenshake || settings.disableFlashes) 160 else 260
            moveProgress.animateTo(1f, tween(stepDurationMs, easing = FastOutSlowInEasing))
        } else {
            com.example.starborn.ui.exploration.animateScriptedTravel(moveProgress, style,
                settings.disableScreenshake, { cue ->
                    if (boarding) services.audioDriver.executeAll(World2Cues.boarding(cue))
                    else playCue(cue)
                }) { runtime.onScriptedRoomRevealed(roomTransition.id) }
            runtime.onScriptedTravelFinished(roomTransition.id)
        }
    }
    val gateReveal = com.example.starborn.ui.exploration.rememberTempleGateReveal(
        ui.currentRoom?.id, ui.roomState["temple_open"] == true, settings.disableScreenshake)
    LaunchedEffect(menuOpen) {
        services.audioDriver.execute(
            com.example.starborn.domain.audio.AudioCommand.SetMuffle(
                type = com.example.starborn.domain.audio.AudioCueType.MUSIC,
                amount = if (menuOpen) 0.78f else 0f,
                fadeMs = if (menuOpen) 65L else 110L
            )
        )
    }
    DisposableEffect(services.audioDriver) {
        onDispose {
            services.audioDriver.execute(
                com.example.starborn.domain.audio.AudioCommand.SetMuffle(
                    type = com.example.starborn.domain.audio.AudioCueType.MUSIC,
                    amount = 0f,
                    fadeMs = 120L
                )
            )
        }
    }
    val revealingRoom = ui.fadeOverlay?.let { it.toAlpha < it.fromAlpha } == true
    val cinematicExit = rememberCinematicExit(
        ui.cinematic?.sceneId,
        runtime::fadeMusicForCinematicExit,
        runtime::revealMusicAfterCinematic
    )
    val sceneBlocked = gateReveal.active || ui.roomObjectOffer != null || restNotice != null || actionsOpen || quickLoadOpen || environmentPreview || menuOpen || shopId != null || controlsOpen || cookingSource != null || ui.activeDialogue != null || ui.cinematic != null || ui.prompt != null || ui.narrationPrompt != null || ui.togglePrompt != null || ui.tuningPuzzle != null || ui.blockedPrompt != null || ui.shopGreeting != null || ui.eventAnnouncement != null || (ui.forceBlackScreen && !revealingRoom) || ui.isAstraNavConsoleVisible || ui.isSimulationDeckVisible || ui.isTapeDeckVisible || ui.showBurgQuestAstraExitDialog || ui.isMilestoneGalleryVisible || ui.isCatchLogVisible || ui.astraFacility != null || ui.isAstraRecreationVisible || ui.levelUpPrompt != null || ui.skillTreeOverlay != null || ui.questDetail != null || ui.partyMemberDetails != null || ui.tutorialState.current != null
    val menuBlocksNotices = menuOpen && !ui.prompt.isFieldMenuInstruction()
    val queuedNotice = explorationNotice(ui, gateReveal.active || restNotice != null || actionsOpen || quickLoadOpen || environmentPreview ||
        menuBlocksNotices || shopId != null || controlsOpen || cookingSource != null || scriptedTravelActive || moveProgress.value < 1f)
    val questPopupVisible = !sceneBlocked && !scriptedTravelActive && !cinematicExit.active && questPresentations.important.isNotEmpty()
    val blocked = sceneBlocked || questPopupVisible || scriptedTravelActive || cinematicExit.active || moveProgress.value < 1f
    val externalNoticeBlocker = scriptedTravelActive || cinematicExit.active || gateReveal.active || questPopupVisible || restNotice != null || actionsOpen || quickLoadOpen || environmentPreview ||
        menuBlocksNotices || shopId != null || controlsOpen || cookingSource != null
    LaunchedEffect(externalNoticeBlocker) { runtime.setNoticePresentationBlocked("desktop-presentation", externalNoticeBlocker) }
    DisposableEffect(runtime) {
        onDispose { runtime.setNoticePresentationBlocked("desktop-presentation", false) }
    }
    LaunchedEffect(blocked, ui.currentRoom?.id, drawer.panel) {
        runtime.setExplorationInteractionBlocked(blocked)
        if (!blocked) {
            // A closing dialog clears focus during disposal; restore it on the next frame.
            withFrameNanos { }
            keyboardFocus.requestFocus()
        }
    }
    val dialogueOwnsInput = ui.activeDialogue != null && ui.cinematic == null && !scriptedTravelActive
    LaunchedEffect(dialogueOwnsInput, cutoffAction != null) {
        if (dialogueOwnsInput || cutoffAction != null && !blocked) {
            withFrameNanos { }
            keyboardFocus.requestFocus()
        }
    }
    fun travelIfAvailable(direction: String) {
        if (blocked || roomSetpiece != null) return
        ui.availableConnections.entries.firstOrNull { it.key.equals(direction, true) && it.value != null }?.let { runtime.travel(it.key) }
    }
    fun interactFirst() {
        if (!blocked) (roomSetpiece?.actions ?: ui.actions)
            .firstOrNull { ui.actionHints[it.actionKey()]?.locked != true }
            ?.let(::inspectWithFeedback)
    }

    val acknowledgeForeground: (() -> Unit)? = when {
        queuedNotice == ExplorationNotice.NARRATION -> if (ui.narrationPrompt?.tapToDismiss == true) runtime::dismissNarration else null
        queuedNotice == ExplorationNotice.ANNOUNCEMENT -> runtime::dismissEventAnnouncement
        queuedNotice == ExplorationNotice.PROMPT -> { { runtime.dismissPrompt(ui.prompt?.id) } }
        else -> null
    }
    LaunchedEffect(menuOpen, shopId, cookingSource, ui.activeDialogue, acknowledgeForeground != null, ui.tuningPuzzle != null) {
        services.gamepadService.context = services.gamepadService.context.copy(
            explorationDialogueOrPromptOpen = ui.activeDialogue != null || acknowledgeForeground != null,
            explorationMenuOrStationOpen = menuOpen || shopId != null || cookingSource != null || ui.tuningPuzzle != null
        )
    }

    CompositionLocalProvider(LocalExplorationDrawer provides drawer) {
    BoxWithConstraints(Modifier.fillMaxSize().focusRequester(keyboardFocus).pointerInput(controlsOpen, environmentPreview, drawer.panel, ui.prompt, ui.narrationPrompt, ui.eventAnnouncement, ui.activeDialogue, ui.cinematic, ui.tuningPuzzle) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent()
                if (event.type == PointerEventType.Press && event.button == PointerButton.Secondary) {
                    when {
                        controlsOpen -> { controlsOpen = false; event.changes.forEach { it.consume() } }
                        environmentPreview -> { environmentPreview = false; event.changes.forEach { it.consume() } }
                        drawer.panel != null -> { drawer.panel = null; event.changes.forEach { it.consume() } }
                        acknowledgeForeground != null -> { acknowledgeForeground(); event.changes.forEach { it.consume() } }
                    }
                }
            }
        }
    }.onPreviewKeyEvent { event ->
        if (scriptedTravelActive || cinematicExit.active) true
        else if (acknowledgeForeground != null && !menuOpen && event.key in listOf(Key.Enter, Key.Spacebar, Key.Escape)) {
            if (event.type == KeyEventType.KeyUp) {
                val primaryAction = if (queuedNotice == ExplorationNotice.PROMPT) {
                    (ui.prompt as? com.example.starborn.domain.prompt.TutorialPrompt)?.primaryAction
                } else null
                if (primaryAction != null && event.key != Key.Escape) {
                    primaryAction()
                } else {
                    acknowledgeForeground()
                }
            }
            true
        } else if (event.type != KeyEventType.KeyDown) false
        else if (menuOpen || questPopupVisible) false
        else if (event.key == Key.Escape && drawer.panel != null) { drawer.panel = null; true }
        else if (event.key == Key.Tab) false
        else if (ui.activeDialogue != null) {
            val index = listOf(Key.One, Key.Two, Key.Three, Key.Four, Key.Five, Key.Six, Key.Seven, Key.Eight, Key.Nine).indexOf(event.key)
            when {
                dialogueRevealed && index >= 0 && index < ui.dialogueChoices.size -> { runtime.onDialogueChoiceSelected(ui.dialogueChoices[index].id); true }
                event.key == Key.Enter -> { if (!dialogueRevealed) dialogueRevealRequest++ else if (ui.dialogueChoices.isEmpty()) runtime.advanceDialogue(); true }
                else -> false
            }
        }
        else if (blocked) false
        else if (cutoffAction != null && (event.key == Key.Enter || bindings.matches(DesktopAction.INTERACT, event))) {
            cutBenchPower()
            true
        } else if (event.key == Key.F8 && services.isDebugEnabled) {
            environmentPreview = true; true
        } else when (bindings.actionFor(event)) {
            DesktopAction.NORTH -> { travelIfAvailable("north"); true }
            DesktopAction.SOUTH -> { travelIfAvailable("south"); true }
            DesktopAction.WEST -> { travelIfAvailable("west"); true }
            DesktopAction.EAST -> { travelIfAvailable("east"); true }
            DesktopAction.INTERACT -> { interactFirst(); true }
            DesktopAction.ACTIONS -> { runtime.openRoomActions(); true }
            DesktopAction.MENU -> { runtime.openMenuOverlay(); true }
            DesktopAction.INVENTORY -> { runtime.openMenuOverlay(com.example.starborn.feature.exploration.viewmodel.MenuTab.INVENTORY); true }
            DesktopAction.MAP -> { runtime.openMenuOverlay(com.example.starborn.feature.exploration.viewmodel.MenuTab.MAP); true }
            DesktopAction.QUICK_SAVE -> { runtime.quickSave(); true }
            DesktopAction.QUICK_LOAD -> { quickLoadOpen = true; true }
            DesktopAction.HELP -> { controlsOpen = true; true }
            else -> false
        }
    }.focusable()) {
        if (actionsOpen) DesktopRoomInteractionDialog(services, ui, onDismiss = { runtime.dismissRoomActions() }) { target ->
            runtime.dismissRoomActions()
            when (target) {
                is InlineActionTarget.Room -> inspectWithFeedback(target.action)
                is InlineActionTarget.Npc -> runtime.onNpcInteraction(target.name)
                is InlineActionTarget.Enemy -> runtime.engageEnemy(target.id)
            }
        }
        if (quickLoadOpen) DesktopQuickLoadDialog(services, onDismiss = { quickLoadOpen = false }) {
            quickLoadOpen = false
            runtime.loadGame(-1)
        }
        val room = ui.currentRoom
        val isDark = resolveRoomDarkness(ui)
        val description = if (ui.isBurgQuestSession && room?.id == "astra_common_room")
            com.example.starborn.feature.exploration.presentation.BurgQuestPresentation.commonRoomDescription
            else resolveRoomDescription(room, ui.roomState, ui.completedMilestones, isDark, ui.completedEvents)
        val inlinePlan = remember(description, ui.actions, ui.actionHints, room, ui.roomState) { buildInlineActionPlan(description, ui.actions, ui.actionHints, room, ui.roomState) }
        val background = resolveRoomBackground(ui)
        DesktopRoomTransitionBackdrop(services, ui, backdropProgress, background) { layout ->
            if (isDark) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .85f)))
            val density = androidx.compose.ui.platform.LocalDensity.current
            val geometry = EnvironmentalGeometry(with(density) { maxWidth.toPx() }, with(density) { maxHeight.toPx() },
                layout.center.left,layout.center.top,layout.center.width,layout.center.height)
            // Keep HUD flank geometry stable across 16:9 desktop room plates and 9:16 portrait plates.
            val hudLayout = portraitBackdropLayout(
                androidx.compose.ui.geometry.Size(geometry.width, geometry.height),
                androidx.compose.ui.geometry.Size(1088f, 1920f)
            )
            val progress=backdropProgress.coerceIn(0f,1f)
            val moving=ui.roomTransition?.fromBackgroundImage!=null && progress<1f
            val moveSignX = when (ui.roomTransition?.direction?.lowercase()) { "east" -> 1f; "west" -> -1f; else -> 0f }
            val moveSignY = when (ui.roomTransition?.direction?.lowercase()) { "south" -> 1f; "north" -> -1f; else -> 0f }
            fun sceneGeometry(scale: Float, x: Float, y: Float, base: EnvironmentalGeometry = geometry) = base.copy(
                imageX = base.imageX + base.imageWidth * (1 - scale) / 2 + base.imageWidth * x,
                imageY = base.imageY + base.imageHeight * (1 - scale) / 2 + base.imageHeight * y,
                imageWidth = base.imageWidth * scale, imageHeight = base.imageHeight * scale)
            val incomingGeometry = if (settings.disableScreenshake || !moving) geometry else sceneGeometry(.98f + .02f * progress, moveSignX * .28f * (1 - progress), moveSignY * .28f * (1 - progress))
            if (moving) {
                val outgoingRoom = services.roomDefinitions[ui.roomTransition?.fromRoomId]
                val outgoingState = outgoingRoom?.state.orEmpty().mapNotNull { (k, v) -> (v as? Boolean)?.let { k to it } }.toMap() + environmentSession.roomStates[outgoingRoom?.id].orEmpty()
                val outgoingArtwork = rememberDesktopRoomPainter(ui.roomTransition?.fromBackgroundImage, services.assetProvider).intrinsicSize
                val outgoingBase = EnvironmentalGeometry.fit(geometry.width, geometry.height, outgoingArtwork.width, outgoingArtwork.height)
                val outgoingGeometry = if (settings.disableScreenshake) outgoingBase else sceneGeometry(1 - .02f * progress, -moveSignX * .28f * progress, -moveSignY * .28f * progress, outgoingBase)
                DesktopEnvironmentalEffects(services, outgoingRoom, outgoingGeometry, outgoingState, ui.completedMilestones,
                    dark = (outgoingState["dark"] ?: outgoingRoom?.dark ?: false), paused = !foreground || sceneBlocked,
                    opacity = if (settings.disableScreenshake) 1 - progress * progress * (3 - 2 * progress) else 1f - progress,
                    transition = true, sceneMemory = environmentMemory)
            }
            DesktopEnvironmentalEffects(services, room, incomingGeometry, ui.roomState, ui.completedMilestones,
                dark = isDark, paused = !foreground || sceneBlocked, opacity = if (moving) progress else 1f,
                transition = moving, sceneMemory = environmentMemory)
            if (room?.id == "admin_security" && !moving) {
                com.example.starborn.ui.LiftClampDisplay("ms_w1_guardbreak_trained" in ui.completedMilestones) { _, _ ->
                    incomingGeometry
                }
            }
            if (room?.id == "launch_bay" && !moving) {
                com.example.starborn.ui.AnsweringLamps(ui.completedMilestones) { _, _ -> incomingGeometry }
            }
            val wide = remember(background, services.assetProvider) {
                resolveDesktopWidescreenPath(background, services.assetProvider) != null
            }
            val objects = remember(room?.id, background) {
                RoomTouchHotspots.forRoom(room?.id, background, hasActiveSetpiece = false)
            }
            val inspectable = roomSetpiece == null && !isDark && hasThreePanelSpace(hudLayout, density.density) &&
                objects.any { (!wide || it.wideBounds != null) && RoomTouchHotspots.resolveAction(it, ui.actions) != null }
            var inspecting by remember(room?.id, description, inspectable) { mutableStateOf(false) }
            if (inspectable && !moving && !blocked && !ui.isLoading) {
                FilledTonalButton(onClick = { inspecting = !inspecting },
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp).desktopPointerHover()) {
                    Text(if (inspecting) "Show room ▾" else "Inspect art ▴")
                }
            }
            if (roomSetpiece == null && !moving && !blocked && !ui.isLoading) {
                for (obj in objects) {
                    // Desktop uses a fitted art plate, not the cropped Android viewport.
                    val bounds = if (wide) obj.wideBounds ?: continue else obj.bounds
                    val action = RoomTouchHotspots.resolveAction(obj, ui.actions) ?: continue
                    if (isDark && obj.id != "pit_nova_bunk_light") continue
                    if (obj.actionName == "spent casings") {
                        com.example.starborn.ui.RidgeCasings(bounds) { _, _ -> geometry }
                    }
                    DesktopArtAction(layout.center, bounds, obj.label) { inspectWithFeedback(action) }
                }
            }
            if (!isDark) DesktopExplorationEnemyStage(services, ui, hudLayout, blocked)
            if (roomSetpiece == null && !inspecting) DesktopExplorationPanels(
                services = services,
                ui = ui,
                layout = hudLayout,
                description = description,
                plan = inlinePlan,
                isDark = isDark,
                blocked = blocked,
                transitionProgress = progress,
                onMenu = { tab ->
                    runtime.openMenuOverlay(if (tab == DesktopMenuTab.STATS) null else com.example.starborn.feature.exploration.viewmodel.MenuTab.valueOf(tab.name))
                },
                onOpenControls = { controlsOpen = true },
                onInteractFirst = ::interactFirst,
                onChooseActions = { runtime.openRoomActions() }
            ) else if (roomSetpiece != null) {
                if (cutoffAction != null && !blocked && !cutoffActivated) {
                    val hotspot = RoomTouchHotspots.forRoom(room?.id, background, hasActiveSetpiece = true)
                        .firstOrNull { it.actionEvent == cutoffAction.actionEvent }
                    if (hotspot != null) {
                        val wideArt = remember(background, services.assetProvider) {
                            resolveDesktopWidescreenPath(background, services.assetProvider) != null
                        }
                        DesktopCutterLever(layout.center, hotspot, wideArt, ::cutBenchPower)
                    }
                }
                CarbonRoomSetpieceControls(
                    caption = roomSetpiece.caption,
                    speaker = roomSetpiece.speaker,
                    controlsVisible = !blocked,
                    onOpenMenu = { runtime.openMenuOverlay() }
                ) {
                    roomSetpiece.actions.forEach { action ->
                        val isCutoff = action == cutoffAction
                        CarbonCinemaActionButton(
                            label = roomActionLabel(action),
                            showDesktopKeyHint = isCutoff,
                            onClick = { if (isCutoff) cutBenchPower() else inspectWithFeedback(action) }
                        )
                    }
                }
            }
        }
        if (room?.id == "launch_bay" && foreground && !blocked && !ui.isLoading &&
            !ui.forceBlackScreen && ui.fadeOverlay == null) {
            com.example.starborn.ui.AnsweringLampReveal(
                ui.completedMilestones, ui.roomState["lamps_answered"] == true,
                settings.disableFlashes || settings.disableScreenshake, runtime::markAnsweringLampsSeen,
                Modifier.zIndex(25f),
                onStageAudio = runtime::onAnsweringLampStageAudio
            ) { path -> rememberDesktopAssetPainter(path, services.assetProvider) as? DesktopBitmapPainter }
        }
        if (room?.id == com.example.starborn.feature.exploration.presentation.GLADE_BALL_ROOM && !isDark) {
            com.example.starborn.ui.exploration.GladePuffball(
                trust = com.example.starborn.feature.exploration.presentation.gladeBallTrust(ui.completedMilestones),
                playToken = ui.gladeBallPlayToken, enabled = !blocked,
                reducedMotion = settings.disableScreenshake, onInspect = runtime::inspectGladeBall,
                onPlayFinished = runtime::playWithGladeBall, onCancel = runtime::cancelGladeBallPlay,
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 24.dp)
            )
        }
        ui.enemyAggression?.takeUnless { blocked }?.let { aggression ->
            val aggressivePartyVisibleOnStage = !isDark &&
                ui.visualEnemyParties.any { com.example.starborn.feature.enemy.matchesAggressionParty(it.id, aggression.partyId) }
            if (!aggressivePartyVisibleOnStage) {
                com.example.starborn.ui.exploration.PatrolWarning(
                    aggression,
                    Modifier.align(Alignment.TopCenter).padding(top = 72.dp, start = 16.dp, end = 16.dp)
                )
            }
        }
        if (gateReveal.active) {
            com.example.starborn.ui.exploration.TempleGateReveal(gateReveal.progress, settings.disableFlashes,
                Modifier.fillMaxSize().zIndex(45f).pointerInput(Unit) {
                    awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } }
                }, closedPainter = rememberDesktopAssetPainter(com.example.starborn.ui.exploration.TEMPLE_GATE_CLOSED_ART, services.assetProvider))
        }
        if (ui.forceBlackScreen && ui.fadeOverlay == null) Box(Modifier.fillMaxSize().background(Color.Black))
        if (ui.fadeOverlay != null) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = fadeAlpha.value.coerceIn(0f, 1f))))
        if (menuOpen) DesktopFieldMenuDialog(services = services, currentRoomTitle = room?.title, initialTab = DesktopMenuTab.valueOf(ui.menuTab.name),
            onOpenFieldKit = { runtime.closeMenuOverlay(); onOpenFieldKit() },
            onReturnToTitle = { runtime.quickSaveAndReturnToTitle(onReturnToMenu) }, onDismiss = runtime::closeMenuOverlay,
            onOpenControls = { runtime.closeMenuOverlay(); controlsOpen = true }, onQuitToDesktop = onQuitToDesktop)
        if(environmentPreview && room!=null) {
            val clipboard=androidx.compose.ui.platform.LocalClipboardManager.current
            val frames=rememberDesktopEnvironmentSteam(services,true)
            com.example.starborn.ui.environment.EnvironmentalEffectsPreview(room,
                services.worldDataSource.environmentalEffectsCatalog,
                rememberDesktopAssetPainter(room.backgroundImage,services.assetProvider),frames,ui.roomState,ui.completedMilestones,
                onCopy={clipboard.setText(androidx.compose.ui.text.AnnotatedString(it))},onClose={environmentPreview=false})
        }
        ui.roomObjectOffer?.let { offer ->
            val isShop = offer.action is com.example.starborn.domain.model.ShopAction
            val displayTitle = if (isShop && !offer.title.startsWith("[")) "[ 🛒 Shop ] ${offer.title}" else offer.title
            DesktopExplorationModal(offer.detail, runtime::dismissRoomObject, title = displayTitle) {
                Row(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = runtime::dismissRoomObject) { Text("Back") }
                    Button(onClick = runtime::confirmRoomObject) { Text(offer.confirmLabel) }
                }
            }
        }
        restNotice?.takeIf { ui.activeDialogue == null && ui.cinematic == null && ui.shopGreeting == null }?.let { notice ->
            DesktopExplorationModal(
                listOfNotNull(notice.message?.takeIf { it.isNotBlank() },
                    if (notice.alreadyFull) "Already at full HP." else "Restored ${notice.restoredHp} HP.").joinToString("\n\n"),
                { restNotice = null }, title = notice.title, tapToDismiss = true, eyebrow = "A Quiet Rest") {
                TextButton(onClick = { restNotice = null }) { Text("Continue") }
            }
        }
        if (controlsOpen) DesktopControlsDialog(onDismiss = { controlsOpen = false })
        shopId?.let { id -> DesktopShopDialog(services, id) { shopId = null } }
        ui.togglePrompt?.let { toggle ->
            DesktopExplorationModal(toggle.message, runtime::dismissTogglePrompt, toggle.title) {
                Row(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = runtime::dismissTogglePrompt) { Text("Cancel") }
                    Button(onClick = { runtime.onTogglePromptSelection(!toggle.isOn) }) {
                        Text(if (toggle.isOn) toggle.disableLabel else toggle.enableLabel)
                    }
                }
            }
        }
        ui.tuningPuzzle?.let { puzzle ->
            val definition = remember(puzzle.id) { services.worldDataSource.loadTuningPuzzles().firstOrNull { it.id == puzzle.id } }
            if (definition != null) DesktopTuningPuzzleDialog(services, definition,
                onSuccess = runtime::submitTuningPuzzle, onDismiss = runtime::dismissTuningPuzzle,
                onValues = { values -> values.forEach { (id, value) -> runtime.updateTuningSlider(id, value) } })
        }
        ui.blockedPrompt?.let { prompt ->
            DesktopExplorationModal(prompt.message, runtime::dismissBlockedPrompt, tapToDismiss = true) {
                Button(onClick = runtime::dismissBlockedPrompt, modifier = Modifier.align(Alignment.End)) { Text("OK") }
            }
        }
        ui.shopGreeting?.let { greeting ->
            DesktopExplorationModal(greeting.lines.joinToString("\n") { it.text }, runtime::dismissShopGreeting) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    greeting.portraitPath?.let { portrait ->
                        Image(rememberDesktopAssetPainter(portrait, services.assetProvider), greeting.shopName,
                            Modifier.size(64.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                    }
                    Text(greeting.shopName, color = Color.White, style = MaterialTheme.typography.titleMedium)
                }
                greeting.choices.forEach { choice ->
                    DesktopExplorationActionRow(choice.label, "inspect", choice.enabled) { runtime.onShopChoiceSelected(choice.id) }
                }
                if (greeting.choices.isEmpty()) Button(onClick = runtime::enterPendingShop, modifier = Modifier.align(Alignment.End)) { Text("Enter shop") }
            }
        }
        roomTransition?.scriptedStyle?.let { style ->
            com.example.starborn.ui.exploration.ScriptedTravelOverlay(style, roomTransition.destinationTitle,
                moveProgress.value, settings.disableScreenshake, Modifier.zIndex(125f))
        }
        ui.activeDialogue?.takeIf { ui.cinematic == null && !scriptedTravelActive }?.let { dialogue ->
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .62f))
                .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {}, contentAlignment = Alignment.BottomCenter) {
                com.example.starborn.ui.cinematic.StoryDialogue(
                    dialogue, Modifier,
                    loadArt = { path -> rememberDesktopAssetPainter(path, services.assetProvider) as? DesktopBitmapPainter }
                ) { staged, cardModifier ->
                    DesktopAuthoredDialogueOverlay(services = services, dialogue = staged, choices = ui.dialogueChoices,
                        onChoice = runtime::onDialogueChoiceSelected, onAdvance = runtime::advanceDialogue,
                        onPlayVoice = { services.audioDriver.executeAll(listOf(com.example.starborn.domain.audio.AudioCommand.Play(com.example.starborn.domain.audio.AudioCueType.VOICE, it, fadeMs = 0))) },
                        onPlayMurmur = { services.audioDriver.executeAll(listOf(com.example.starborn.domain.audio.AudioCommand.Play(com.example.starborn.domain.audio.AudioCueType.VOICE, it, fadeMs = 0))) },
                        onPlayMurmurWithPitch = { cue, pitch ->
                            services.audioDriver.executeAll(listOf(com.example.starborn.domain.audio.AudioCommand.Play(com.example.starborn.domain.audio.AudioCueType.VOICE, cue, fadeMs = 0, pitch = pitch)))
                        },
                        onRevealFinished = { dialogueRevealed = true }, revealAllRequest = dialogueRevealRequest,
                        modifier = cardModifier.padding(32.dp).widthIn(max = 960.dp).fillMaxWidth())
                }
            }
        }
        ui.cinematic?.let { cinematic ->
            DesktopCinematicOverlay(
                state = cinematic,
                services = services,
                onAdvance = {
                    if (cinematic.fadeOnExit && cinematic.stepIndex == cinematic.stepCount - 1) {
                        cinematicExit.finish(cinematic.sceneId, runtime::advanceCinematic)
                    } else runtime.advanceCinematic()
                },
                onSkip = {
                    if (cinematic.fadeOnExit) {
                        cinematicExit.finish(cinematic.sceneId, runtime::skipCinematic)
                    } else runtime.skipCinematic()
                }
            )
        }
        CarbonCinematicExitCurtain(cinematicExit)
        if (queuedNotice != ExplorationNotice.NONE) {
            // One foreground inspection at a time. Supporting notifications stay banners.
            val narration = ui.narrationPrompt
            val announcement = ui.eventAnnouncement
            when {
                queuedNotice == ExplorationNotice.NARRATION && narration != null -> DesktopInspectionPrompt(narration.message, runtime::dismissNarration, narration.tapToDismiss)
                queuedNotice == ExplorationNotice.ANNOUNCEMENT && announcement != null -> DesktopInspectionPrompt(announcement.message, runtime::dismissEventAnnouncement,
                    true, announcement.title, Color(announcement.accentColor))
                queuedNotice == ExplorationNotice.PROMPT && ui.prompt != null && !menuOpen -> DesktopExplorationPromptBanner(services, requireNotNull(ui.prompt), { runtime.dismissPrompt(ui.prompt?.id) },
                    Modifier.align(Alignment.BottomCenter).padding(horizontal = 24.dp, vertical = 76.dp))
            }
        }
        cookingSource?.let { source ->
            DesktopCookingScreen(services.craftingService, services.inventoryService, source,
                onBack = { cookingSource = null },
                onPlayAudio = { services.audioDriver.executeAll(services.audioRouter.commandsForUi(it)) },
                highContrastMode = settings.highContrastMode,
                largeTouchTargets = settings.largeTouchTargets,
                onCookAndEat = { recipe, chef, batch, replace ->
                    com.example.starborn.domain.inventory.ItemUseController(services.inventoryService, services.craftingService,
                        services.sessionStore, skillNodesProvider = { services.worldDataSource.loadSkillNodes() },
                        charactersProvider = { services.characterDefinitions }).cookAndEat(recipe, chef, batch, replace)
                }, characterName = { services.characterDefinitions[it]?.name ?: it },
                services = services)
        }
        DesktopRuntimeOverlays(services, runtime, ui, restNotice != null || actionsOpen || quickLoadOpen || environmentPreview || menuOpen || shopId != null || controlsOpen || cookingSource != null)
        val questDensity = LocalDensity.current
        val questHudLayout = portraitBackdropLayout(
            androidx.compose.ui.geometry.Size(with(questDensity) { maxWidth.toPx() }, with(questDensity) { maxHeight.toPx() }),
            androidx.compose.ui.geometry.Size(1088f, 1920f)
        )
        val questWide = hasThreePanelSpace(questHudLayout, questDensity.density)
        val questMaxBannerWidth = if (questWide) {
            (with(questDensity) { questHudLayout.center.width.toDp() } - 24.dp).coerceIn(280.dp, 520.dp)
        } else {
            480.dp
        }
        val questTopPadding = if (questWide) 20.dp else 68.dp
        DesktopQuestPresentation(
            services = services,
            state = questPresentations,
            sceneBlocked = sceneBlocked || cinematicExit.active,
            maxBannerWidth = questMaxBannerWidth,
            topPadding = questTopPadding
        ) { questId ->
            runtime.openQuestDetails(questId)
            runtime.openMenuOverlay(com.example.starborn.feature.exploration.viewmodel.MenuTab.JOURNAL)
        }
    }
    }
}

@Composable
private fun DesktopArtAction(art: Rect, bounds: NormalizedRect, label: String, activate: () -> Unit) {
    val density = LocalDensity.current
    val width = art.width * (bounds.right - bounds.left)
    val height = art.height * (bounds.bottom - bounds.top)
    Box(
        Modifier.offset {
            IntOffset((art.left + art.width * bounds.left).roundToInt(),
                (art.top + art.height * bounds.top).roundToInt())
        }
            .size(with(density) { width.toDp() }, with(density) { height.toDp() })
            .semantics { contentDescription = label }
            .desktopPointerHover()
            .clickable(role = Role.Button, onClick = activate)
    )
}

@Composable
private fun DesktopCutterLever(
    art: Rect,
    hotspot: RoomTouchHotspot,
    wideArt: Boolean,
    onActivate: () -> Unit
) {
    // The widescreen plate places the lever closer to center than the portrait plate.
    val bounds = if (wideArt) NormalizedRect(0.474f, 0.26f, 0.54f, 0.45f) else hotspot.bounds
    val density = LocalDensity.current
    val activate by rememberUpdatedState(onActivate)
    val width = with(density) { (art.width * (bounds.right - bounds.left)).toDp() }
    val height = with(density) { (art.height * (bounds.bottom - bounds.top)).toDp() }
    Box(
        Modifier
            .offset {
                IntOffset(
                    (art.left + art.width * bounds.left).roundToInt(),
                    (art.top + art.height * bounds.top).roundToInt()
                )
            }
            .size(width, height)
            .semantics { contentDescription = hotspot.label }
            .desktopPointerHover()
            .clickable(role = Role.Button) { activate() }
            .pointerInput(hotspot.id) {
                val commitDistance = 28.dp.toPx()
                var distance = 0f
                detectVerticalDragGestures(
                    onDragStart = { distance = 0f },
                    onDragEnd = { if (distance >= commitDistance) activate() },
                    onVerticalDrag = { _, delta -> distance += delta }
                )
            }
    )
}

@Composable
private fun ExplorationInteraction(label: String, onClick: () -> Unit, danger: Boolean = false, enabled: Boolean = true) {
    Surface(Modifier.fillMaxWidth().desktopPointerHover(enabled).clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(10.dp), color = Color(0xFF13232E),
        border = BorderStroke(1.dp, if (danger) Color(0xFFAA704C) else Color(0xFF354D5D))) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(label, modifier = Modifier.weight(1f), color = Color(0xFFE2E8ED), style = MaterialTheme.typography.bodyMedium)
            Text("›", color = if (danger) TitleWarmColor else TitleCyanColor, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
fun DesktopDialogueOverlay(
    speakerName: String,
    speakerRole: String,
    portraitId: String,
    text: String,
    choices: List<String>,
    services: DesktopAppServices,
    onSelectChoice: (Int) -> Unit,
    onAdvance: () -> Unit,
    onClose: () -> Unit
) {
    val portraitPainter = rememberDesktopAssetPainter(portraitId, services.assetProvider)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x88000000))
            .clickable(onClick = {
                if (choices.isEmpty()) onAdvance() else onClose()
            }),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 960.dp)
                .fillMaxWidth(0.88f)
                .padding(bottom = 32.dp)
                .clip(RoundedCornerShape(FieldMenuDesign.cardRadius))
                .background(FieldMenuDesign.shell.copy(alpha = 0.98f))
                .border(BorderStroke(1.5.dp, TitleCyanColor), RoundedCornerShape(FieldMenuDesign.cardRadius))
                .clickable(enabled = false) {}
                .heightIn(max = 500.dp)
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.Top
            ) {
                Image(
                    painter = portraitPainter,
                    contentDescription = speakerName,
                    modifier = Modifier
                        .size(110.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(BorderStroke(1.5.dp, TitleCyanColor), RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = speakerName.uppercase() + if (speakerRole.isNotBlank()) " · ${speakerRole.uppercase()}" else "",
                            color = TitleWarmColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            fontFamily = LocalStarbornFonts.current.orbitron
                        )

                        Text(
                            text = if (choices.isEmpty()) "CONTINUE" else "CHOOSE A RESPONSE",
                            color = FieldMenuDesign.textMuted,
                            fontSize = 11.sp,
                            modifier = Modifier.desktopPointerHover(choices.isEmpty()).clickable(enabled = choices.isEmpty(), onClick = onAdvance)
                        )
                    }

                    Text(
                        text = text,
                        color = FieldMenuDesign.text,
                        fontSize = 15.sp,
                        lineHeight = 23.sp
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    if (choices.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            choices.forEachIndexed { index, choiceText ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(FieldMenuDesign.controlRadius))
                                        .background(FieldMenuDesign.elevatedPanel)
                                        .border(BorderStroke(1.dp, FieldMenuDesign.border.copy(alpha = 0.35f)), RoundedCornerShape(FieldMenuDesign.controlRadius))
                                        .desktopPointerHover()
                                        .clickable { onSelectChoice(index) }
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = "◆ [${index + 1}] $choiceText",
                                        color = TitleCyanColor,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            DesktopMinimalPillButton(
                                text = "Continue [Enter]",
                                onClick = onAdvance
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DesktopMinimalPillButton(
    text: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .desktopPointerHover()
            .clip(RoundedCornerShape(FieldMenuDesign.controlRadius))
            .background(FieldMenuDesign.panel.copy(alpha = 0.85f))
            .border(BorderStroke(1.dp, FieldMenuDesign.border.copy(alpha = 0.45f)), RoundedCornerShape(FieldMenuDesign.controlRadius))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = text,
            color = FieldMenuDesign.text,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = LocalStarbornFonts.current.orbitron
        )
    }
}
