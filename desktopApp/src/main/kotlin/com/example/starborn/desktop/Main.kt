package com.example.starborn.desktop

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.zIndex
import com.example.starborn.data.local.UserSettings
import com.example.starborn.desktop.ui.DesktopHubTravel
import com.example.starborn.desktop.ui.LocalHubTravel
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import com.example.starborn.desktop.ui.LocalDesktopForeground
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.*
import com.example.starborn.desktop.ui.DesktopArcadeScreen
import com.example.starborn.desktop.ui.DesktopCombatScreen
import com.example.starborn.desktop.ui.DesktopExplorationScreen
import com.example.starborn.desktop.ui.DesktopFieldKitScreen
import com.example.starborn.desktop.ui.DesktopFishingScreen
import com.example.starborn.desktop.ui.DesktopHubScreen
import com.example.starborn.desktop.ui.DesktopMainMenuScreen
import com.example.starborn.desktop.ui.DesktopCombatTransitionOverlay
import com.example.starborn.desktop.ui.DesktopHubTransitionOverlay
import com.example.starborn.desktop.ui.TransitionMode
import com.example.starborn.desktop.ui.rememberDesktopAssetPainter
import com.example.starborn.ui.cinematic.STUDIO_CARD_ART
import com.example.starborn.ui.cinematic.StudioLaunchCard
import java.io.File
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

enum class DesktopScreenState {
    MAIN_MENU, HUB, EXPLORATION, COMBAT, FIELD_KIT, FISHING, ARCADE
}

fun main(args: Array<String>) {
    if ("--debug" in args) {
        System.setProperty("starborn.debug", "true")
    }
    if ("--smoke-test" in args || "--smoke-check" in args) {
        DesktopPackagedSmokeCheck.run(args)
        return
    }
    launchDesktop()
}

private fun launchDesktop() = application {
    val services = remember {
        DesktopAppServices(
            gamepadServiceOverride = DesktopGamepadService(
                backend = Sdl3GamepadBackend(),
                startPollingLoop = true
            )
        )
    }
    val initialBounds = remember { services.userSettingsStore.initialWindowBounds() }
    val displayMode by services.userSettingsStore.displayMode.collectAsState(initial = initialBounds.displayMode)
    val coroutineScope = rememberCoroutineScope()
    var screenState by remember { mutableStateOf(DesktopScreenState.MAIN_MENU) }

    // Keep game composition alive while changing the native frame decoration.
    val gameContent = remember {
        movableContentOf {
            com.example.starborn.desktop.ui.DesktopStarbornTheme(services) {
                DesktopGameApp(services, screenState, { screenState = it }, {
                    services.close()
                    exitApplication()
                })
            }
        }
    }
    var monitorBounds by remember { mutableStateOf(java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().defaultScreenDevice.defaultConfiguration.bounds) }
    // Each mode gets fresh state: native maximize/fullscreen state must not leak
    // into the next mode or race the recreation of an undecorated frame.
    key(displayMode) {
        val restoredWindowBounds = remember(displayMode) { services.userSettingsStore.initialWindowBounds() }
        val isSavedPosValid = restoredWindowBounds.x != null && restoredWindowBounds.y != null && run {
            try {
                val ge = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment()
                val rect = java.awt.Rectangle(restoredWindowBounds.x!!, restoredWindowBounds.y!!, restoredWindowBounds.width, restoredWindowBounds.height)
                ge.screenDevices.any { it.defaultConfiguration.bounds.intersects(rect) }
            } catch (_: Throwable) { true }
        }
        val windowState = rememberWindowState(
            size = if (displayMode == DesktopDisplayMode.BORDERLESS)
                DpSize(monitorBounds.width.dp, monitorBounds.height.dp)
            else DpSize(restoredWindowBounds.width.dp, restoredWindowBounds.height.dp),
            position = if (displayMode == DesktopDisplayMode.BORDERLESS)
                WindowPosition.Absolute(monitorBounds.x.dp, monitorBounds.y.dp)
            else if (isSavedPosValid)
                WindowPosition.Absolute(restoredWindowBounds.x!!.dp, restoredWindowBounds.y!!.dp)
            else WindowPosition.Aligned(Alignment.Center),
            placement = when {
                displayMode == DesktopDisplayMode.FULLSCREEN -> WindowPlacement.Fullscreen
                restoredWindowBounds.isMaximized && displayMode == DesktopDisplayMode.WINDOWED -> WindowPlacement.Maximized
                else -> WindowPlacement.Floating
            }
        )
        val saveCurrentBounds: suspend () -> Unit = {
            if (displayMode == DesktopDisplayMode.WINDOWED) try {
                val isMax = windowState.placement == WindowPlacement.Maximized
                val pos = windowState.position as? WindowPosition.Absolute
                services.userSettingsStore.saveWindowBounds(
                    width = windowState.size.width.value.toInt(),
                    height = windowState.size.height.value.toInt(),
                    x = pos?.x?.value?.toInt(),
                    y = pos?.y?.value?.toInt(),
                    isMaximized = isMax
                )
            } catch (_: Throwable) {}
        }
        LaunchedEffect(windowState) {
            snapshotFlow {
                val isMax = windowState.placement == WindowPlacement.Maximized
                val pos = windowState.position as? WindowPosition.Absolute
                Triple(windowState.size, pos, isMax)
            }.collect { (size, pos, isMax) ->
                if (displayMode == DesktopDisplayMode.WINDOWED) try {
                    services.userSettingsStore.saveWindowBounds(
                        width = size.width.value.toInt(),
                        height = size.height.value.toInt(),
                        x = pos?.x?.value?.toInt(),
                        y = pos?.y?.value?.toInt(),
                        isMaximized = isMax
                    )
                } catch (_: Throwable) {}
            }
        }
        val icon = androidx.compose.ui.res.painterResource("icon.png")
        Window(
        onCloseRequest = {
            coroutineScope.launch {
                saveCurrentBounds()
                services.close()
                exitApplication()
            }
        },
        title = "Hold the Stars",
        icon = icon,
        state = windowState,
        undecorated = displayMode != DesktopDisplayMode.WINDOWED,
        onPreviewKeyEvent = { keyEvent ->
            if (keyEvent.isAltPressed && keyEvent.key == Key.Enter) {
                if (keyEvent.type == KeyEventType.KeyDown) coroutineScope.launch {
                    services.userSettingsStore.setDisplayMode(
                        if (displayMode == DesktopDisplayMode.WINDOWED) DesktopDisplayMode.BORDERLESS
                        else DesktopDisplayMode.WINDOWED)
                }
                true
            } else false
        },
        onKeyEvent = { keyEvent ->
            if (keyEvent.type == KeyEventType.KeyDown) {
                when (keyEvent.key) {
                    Key.F11 -> {
                        val nextMode = if (displayMode == DesktopDisplayMode.FULLSCREEN) {
                            DesktopDisplayMode.WINDOWED
                        } else {
                            DesktopDisplayMode.FULLSCREEN
                        }
                        coroutineScope.launch {
                            services.userSettingsStore.setDisplayMode(nextMode)
                        }
                        true
                    }
                    else -> false
                }
            } else false
        }
    ) {
        val currentSettings by services.userSettingsStore.settings.collectAsState(initial = UserSettings())
        val currentBindings by services.userSettingsStore.keyBindings.collectAsState(initial = DesktopKeyBindings())
        val isForeground = LocalWindowInfo.current.isWindowFocused && !windowState.isMinimized
        LaunchedEffect(screenState, isForeground, currentBindings) {
            services.gamepadService.context = services.gamepadService.context.copy(
                screenState = screenState,
                isWindowForeground = isForeground,
                bindings = currentBindings
            )
        }
        LaunchedEffect(isForeground, currentSettings.muteWhenUnfocused) {
            (services.audioDriver as? DesktopAudioDriver)?.let { driver ->
                val background = !isForeground && currentSettings.muteWhenUnfocused
                driver.setMuted(background)
                driver.setBackgroundPaused(background)
            }
        }
        val baseDensity = androidx.compose.ui.platform.LocalDensity.current
        val effectiveDensity = remember(baseDensity, currentSettings.uiScale, windowState.size) {
            val fittingScale = minOf(windowState.size.width.value / 800f, windowState.size.height.value / 560f).coerceAtLeast(.75f)
            val scale = currentSettings.uiScale.coerceIn(0.75f, minOf(2.5f, fittingScale))
            androidx.compose.ui.unit.Density(baseDensity.density * scale, baseDensity.fontScale)
        }
        CompositionLocalProvider(
            LocalDesktopForeground provides isForeground,
            androidx.compose.ui.platform.LocalDensity provides effectiveDensity
        ) {
        DisposableEffect(window, displayMode) {
            services.gamepadService.attachWindow(window)
            window.minimumSize = java.awt.Dimension(1024, 700)
            try {
                val iconStream = Thread.currentThread().contextClassLoader.getResourceAsStream("icon.png")
                if (iconStream != null) {
                    val awtImg = javax.imageio.ImageIO.read(iconStream)
                    if (awtImg != null) {
                        val sizes = listOf(16, 24, 32, 48, 64, 128, 256, 512)
                        val images = sizes.map { size ->
                            val scaled = java.awt.image.BufferedImage(size, size, java.awt.image.BufferedImage.TYPE_INT_ARGB)
                            val g = scaled.createGraphics()
                            g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR)
                            g.drawImage(awtImg, 0, 0, size, size, null)
                            g.dispose()
                            scaled
                        }
                        window.iconImages = images
                        window.iconImage = awtImg
                    }
                }
            } catch (_: Throwable) {}
            monitorBounds = window.graphicsConfiguration.bounds
            if (displayMode == DesktopDisplayMode.BORDERLESS) {
                // Full monitor bounds, including the taskbar area; no maximize work-area sizing.
                window.bounds = monitorBounds
            }
            onDispose {
                services.gamepadService.attachWindow(null)
                coroutineScope.launch { saveCurrentBounds() }
            }
        }
        gameContent()
        }
        }
    }
}

@Composable
fun DesktopGameApp(
    services: DesktopAppServices,
    screenState: DesktopScreenState,
    onScreenStateChange: (DesktopScreenState) -> Unit,
    onExit: () -> Unit
) {
    val studioMarker = remember(services) { File(services.saveDirectory, "studio-launch-seen") }
    var showStudioCard by remember(studioMarker) { mutableStateOf(!studioMarker.exists()) }
    if (screenState == DesktopScreenState.MAIN_MENU && showStudioCard) {
        StudioLaunchCard(rememberDesktopAssetPainter(STUDIO_CARD_ART, services.assetProvider, Color.Black)) {
            showStudioCard = false
            runCatching {
                studioMarker.parentFile.mkdirs()
                studioMarker.createNewFile()
            }.onFailure { System.err.println("Cannot record studio card completion: ${it.message}") }
        }
        return
    }

    val travelScope = rememberCoroutineScope()
    val travel = remember { DesktopHubTravel(travelScope) }

    var pendingCombatEnemies by remember { mutableStateOf<List<String>?>(null) }
    var enteringCombatTransition by remember { mutableStateOf(false) }
    var exitingCombatTransition by remember { mutableStateOf(false) }
    var exitCombatPayload by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    val currentSettings by services.userSettingsStore.settings.collectAsState(initial = com.example.starborn.data.local.UserSettings())
    val envThemeState by services.environmentThemeManager.state.collectAsState()
    val roomTheme = envThemeState.theme

    CompositionLocalProvider(LocalHubTravel provides travel) {
    Box(Modifier.fillMaxSize().onPreviewKeyEvent { travel.busy }) {
    var activeCombatEnemies by remember { mutableStateOf(listOf("scrapper_guard", "scrapper_drone")) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFF05070D)
    ) {
        when (screenState) {
            DesktopScreenState.MAIN_MENU -> DesktopMainMenuScreen(
                services = services,
                onStartGame = {
                    onScreenStateChange(if (services.sessionStore.state.value.roomId == null) DesktopScreenState.HUB else DesktopScreenState.EXPLORATION)
                },
                onOpenSettings = { /* Handled inside menu dialog */ },
                onQuit = onExit
            )
            DesktopScreenState.HUB -> DesktopHubScreen(
                services = services,
                onEnterRoom = { roomId ->
                    services.sessionStore.setRoom(roomId)
                    onScreenStateChange(DesktopScreenState.EXPLORATION)
                },
                onBackToExploration = { onScreenStateChange(DesktopScreenState.EXPLORATION) },
                onReturnToTitle = { onScreenStateChange(DesktopScreenState.MAIN_MENU) },
                onQuitToDesktop = onExit
            )
            DesktopScreenState.EXPLORATION -> DesktopExplorationScreen(
                services = services,
                onEnterCombat = { enemies ->
                    if (enemies.isEmpty() || pendingCombatEnemies != null) return@DesktopExplorationScreen
                    val carryMusic = services.audioRouter.carriesWardenMusic(
                        services.sessionStore.state.value.roomId, enemies
                    )
                    val stopAudio = services.audioRouter.commandsForLayerOverride(
                        com.example.starborn.domain.audio.AudioCueType.AMBIENT, stop = true, fadeMs = 150L
                    ) + if (carryMusic) emptyList() else {
                        services.audioRouter.commandsForLayerOverride(com.example.starborn.domain.audio.AudioCueType.MUSIC, stop = true, fadeMs = 150L) +
                            listOf(com.example.starborn.domain.audio.AudioCommand.Play(com.example.starborn.domain.audio.AudioCueType.UI, "sfx_combat_transition_slam", loop = false))
                    }
                    services.audioDriver.executeAll(stopAudio)
                    pendingCombatEnemies = enemies
                },
                onOpenHub = { travel.requestHubReturn(travelScope) { onScreenStateChange(DesktopScreenState.HUB) } },
                onOpenFieldKit = { onScreenStateChange(DesktopScreenState.FIELD_KIT) },
                onOpenFishing = { onScreenStateChange(DesktopScreenState.FISHING) },
                onOpenArcade = { onScreenStateChange(DesktopScreenState.ARCADE) },
                onReturnToMenu = { onScreenStateChange(DesktopScreenState.MAIN_MENU) },
                onQuitToDesktop = onExit
            )
            DesktopScreenState.COMBAT -> DesktopCombatScreen(
                services = services,
                enemyIds = activeCombatEnemies,
                onVictory = { result ->
                    exitCombatPayload = "" to {
                        services.exploration.onCombatVictory(result)
                        onScreenStateChange(DesktopScreenState.EXPLORATION)
                        exitingCombatTransition = true
                    }
                },
                onDefeat = {
                    exitCombatPayload = "The party collapses in defeat... Regrouping to recover." to {
                        services.exploration.onCombatDefeat(activeCombatEnemies)
                        onScreenStateChange(DesktopScreenState.EXPLORATION)
                        exitingCombatTransition = true
                    }
                },
                onFlee = {
                    val isSimulation = services.sessionStore.state.value.roomId == "astra_simulation_deck"
                    exitCombatPayload = (if (isSimulation) "Exiting simulation..." else "Disengaging from combat...") to {
                        services.exploration.onCombatRetreat(com.example.starborn.navigation.CombatResultPayload(
                            outcome = com.example.starborn.navigation.CombatResultPayload.Outcome.RETREAT,
                            enemyIds = activeCombatEnemies, roomId = services.sessionStore.state.value.roomId,
                            sourcePartyId = services.encounterCoordinator.currentSourcePartyId()))
                        onScreenStateChange(DesktopScreenState.EXPLORATION)
                        exitingCombatTransition = true
                    }
                }
            )
            DesktopScreenState.FIELD_KIT -> DesktopFieldKitScreen(
                services = services,
                onClose = { onScreenStateChange(DesktopScreenState.EXPLORATION) }
            )
            DesktopScreenState.FISHING -> DesktopFishingScreen(
                services = services,
                zoneId = services.activeFishingZone ?: "sector9_stream",
                onClose = { onScreenStateChange(DesktopScreenState.EXPLORATION) }
            )
            DesktopScreenState.ARCADE -> DesktopArcadeScreen(
                services = services,
                onClose = { onScreenStateChange(DesktopScreenState.EXPLORATION) }
            )
        }
    }
    DesktopHubTransitionOverlay(travel = travel)

    pendingCombatEnemies?.let { enemies ->
        DesktopCombatTransitionOverlay(
            visible = true,
            theme = roomTheme,
            suppressFlashes = currentSettings.disableFlashes,
            highContrastMode = currentSettings.highContrastMode,
            mode = TransitionMode.ENTER,
            mainText = "HOSTILE CONTACT",
            subText = "",
            onFinished = {
                activeCombatEnemies = enemies
                pendingCombatEnemies = null
                enteringCombatTransition = true
                onScreenStateChange(DesktopScreenState.COMBAT)
            },
            modifier = Modifier.fillMaxSize().zIndex(150f)
        )
    }

    if (enteringCombatTransition) {
        DesktopCombatTransitionOverlay(
            visible = true,
            theme = roomTheme,
            suppressFlashes = currentSettings.disableFlashes,
            highContrastMode = currentSettings.highContrastMode,
            mode = TransitionMode.EXIT,
            onFinished = { enteringCombatTransition = false },
            modifier = Modifier.fillMaxSize().zIndex(150f)
        )
    }

    exitCombatPayload?.let { (text, action) ->
        DesktopCombatTransitionOverlay(
            visible = true,
            theme = roomTheme,
            suppressFlashes = currentSettings.disableFlashes,
            highContrastMode = currentSettings.highContrastMode,
            mode = TransitionMode.QUICK_CLOSE,
            mainText = text,
            subText = "",
            onFinished = {
                val act = action
                exitCombatPayload = null
                act()
            },
            modifier = Modifier.fillMaxSize().zIndex(150f)
        )
    }

    if (exitingCombatTransition) {
        DesktopCombatTransitionOverlay(
            visible = true,
            theme = roomTheme,
            suppressFlashes = currentSettings.disableFlashes,
            highContrastMode = currentSettings.highContrastMode,
            mode = TransitionMode.QUICK_OPEN,
            onFinished = { exitingCombatTransition = false },
            modifier = Modifier.fillMaxSize().zIndex(150f)
        )
    }
    }
    }

}
