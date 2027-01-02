package com.example.starborn.navigation

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.NavHostController
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import com.example.starborn.feature.combat.ui.CombatScreen
import com.example.starborn.feature.combat.viewmodel.CombatViewModel
import com.example.starborn.feature.combat.viewmodel.CombatViewModelFactory
import com.example.starborn.feature.mainmenu.ui.MainMenuScreen
import com.example.starborn.feature.mainmenu.MainMenuViewModel
import com.example.starborn.feature.mainmenu.MainMenuViewModelFactory
import com.example.starborn.feature.exploration.ui.ExplorationScreen
import com.example.starborn.feature.exploration.ui.CombatTransitionOverlay
import com.example.starborn.navigation.NavigationDestination.Combat
import com.example.starborn.navigation.NavigationDestination.Exploration
import com.example.starborn.navigation.NavigationDestination.MainMenu
import com.example.starborn.navigation.NavigationDestination.Hub
import com.example.starborn.navigation.NavigationDestination.Tinkering
import com.example.starborn.navigation.NavigationDestination.Shop
import com.example.starborn.navigation.NavigationDestination.Fishing
import com.example.starborn.navigation.NavigationDestination.Cooking
import com.example.starborn.navigation.NavigationDestination.Arcade
import com.example.starborn.feature.arcade.ui.DeepMineArcadeScreen
import com.example.starborn.feature.arcade.ui.CanopyHopperArcadeScreen
import com.example.starborn.feature.arcade.ui.SpireInfiltratorArcadeScreen
import com.example.starborn.feature.arcade.ui.SlagCatcherArcadeScreen
import com.example.starborn.feature.arcade.ui.OrbitalDefenseArcadeScreen
import com.example.starborn.feature.arcade.ui.HarmonicPulseArcadeScreen
import com.example.starborn.feature.arcade.domain.ArcadeIds
import com.example.starborn.feature.crafting.ui.CookingScreen
import com.example.starborn.di.AppServices
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.starborn.feature.exploration.viewmodel.ExplorationViewModel
import com.example.starborn.feature.exploration.viewmodel.ExplorationViewModelFactory
import com.example.starborn.feature.crafting.CraftingViewModel
import com.example.starborn.feature.crafting.CraftingViewModelFactory
import com.example.starborn.feature.crafting.TinkeringFilter
import com.example.starborn.feature.crafting.ui.TinkeringRoute
import com.example.starborn.navigation.CombatResultPayload
import com.example.starborn.feature.shop.ShopViewModel
import com.example.starborn.feature.shop.ShopViewModelFactory
import com.example.starborn.feature.shop.ui.ShopRoute
import com.example.starborn.feature.fishing.viewmodel.FishingResultPayload
import com.example.starborn.feature.fishing.ui.FishingRoute
import com.example.starborn.feature.fishing.viewmodel.FishingViewModel
import com.example.starborn.feature.fishing.viewmodel.FishingViewModelFactory
import com.example.starborn.feature.hub.ui.HubScreen
import com.example.starborn.feature.hub.viewmodel.HubViewModel
import com.example.starborn.feature.hub.viewmodel.HubViewModelFactory
import com.example.starborn.data.local.UserSettings
import com.example.starborn.ui.events.UiEvent
import com.example.starborn.domain.audio.AudioCueType
import com.example.starborn.domain.audio.AudioCommand
import androidx.compose.runtime.DisposableEffect
import com.example.starborn.feature.exploration.ui.TransitionMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.starborn.feature.reminder.ReminderKind
import com.example.starborn.feature.reminder.ReturnReminderControls
import com.example.starborn.feature.reminder.ReturnReminderFieldMenuAction

@Composable
internal fun CampaignNavigationHost(
    navController: NavHostController = rememberNavController(),
    showCombatActionText: Boolean = true,
    providedServices: AppServices? = null,
    initialDestination: String = MainMenu.route,
    onBurgQuestLaunch: ((com.example.starborn.feature.mainmenu.BurgQuestLaunch) -> Unit)? = null,
    onDemoCombatResult: ((CombatResultPayload) -> Unit)? = null,
    onDemoExit: (() -> Unit)? = null,
    demoEnemies: List<String> = emptyList(),
    demoPaused: Boolean = false,
    onDemoRootBack: (() -> Unit)? = null,
    onDemoCombatComposed: (() -> Unit)? = null,
    enableDemoSampler: Boolean = false,
    onPlaytestLaunch: ((com.example.starborn.feature.mainmenu.DebugScenario?) -> Unit)? = null,
    onPlaytestExit: (() -> Unit)? = null,
    reminderControls: ReturnReminderControls? = null
) {
    val context = LocalContext.current
    val hostView = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val keepScreenAwake = LocalScreenAwakeRequests.current?.shouldKeepAwake(currentBackStackEntry) == true
    val currentRoute = currentBackStackEntry?.destination?.route
    val inCampaign by rememberUpdatedState(currentRoute != null && currentRoute != MainMenu.route)
    val services = remember(providedServices) { providedServices ?: AppServices(context, isTestSession = com.example.starborn.BuildConfig.IS_PLAYTEST_BUILD) }
    val userSettings by services.userSettingsStore.settings.collectAsState(initial = UserSettings())
    val sessionState by services.sessionStore.state.collectAsState()
    val cinematicState by services.cinematicState.collectAsState()
    val entitlementState by services.fullGameEntitlementManager.uiState.collectAsState()
    var previewDemoEndOverlay by remember { mutableStateOf(false) }
    var pendingAreaEntry by remember { mutableStateOf<com.example.starborn.feature.exploration.viewmodel.AreaEntryUi?>(null) }
    val environmentThemeState by services.environmentThemeManager.state.collectAsState()
    val settingsScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        if (demoEnemies.isNotEmpty()) navController.navigate(Combat.create(demoEnemies))
    }
    LaunchedEffect(currentBackStackEntry?.destination?.route) {
        if (services.isBurgQuestSession && currentBackStackEntry?.destination?.route == MainMenu.route) {
            onDemoExit?.invoke()
        }
    }

    DisposableEffect(hostView, keepScreenAwake) {
        hostView.keepScreenOn = keepScreenAwake
        onDispose {
            hostView.keepScreenOn = false
        }
    }

    LaunchedEffect(
        services.audioCuePlayer,
        userSettings.musicVolume,
        userSettings.sfxVolume,
        userSettings.voiceVolume,
        userSettings.disableHaptics
    ) {
        val hapticsEnabled = !userSettings.disableHaptics
        com.example.starborn.ui.haptics.Haptics.enabled = hapticsEnabled
        services.audioCuePlayer.setHapticsEnabled(hapticsEnabled)
        services.audioCuePlayer.setUserMusicGain(userSettings.musicVolume)
        services.audioCuePlayer.setUserSfxGain(userSettings.sfxVolume)
        services.audioCuePlayer.setUserVoiceGain(userSettings.voiceVolume)
    }

    DisposableEffect(lifecycleOwner, services) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    services.audioCuePlayer.pauseForBackground()
                    val state = services.sessionStore.state.value
                    services.playtestTelemetry.endSession(
                        exitPoint = state.trackedQuestId,
                        worldId = state.worldId,
                        roomId = state.roomId
                    )
                }
                Lifecycle.Event.ON_START -> {
                    services.audioCuePlayer.resumeFromBackground()
                    services.playtestTelemetry.record("app_foregrounded")
                    if (inCampaign) reminderControls?.reminder?.campaignEntered(resumedSavedGame = true)
                }
                Lifecycle.Event.ON_RESUME -> {
                    // Automatically detects redeemed Google Play Promo Codes or completed checkout on return.
                    services.fullGameEntitlementManager.refreshPurchases(userInitiated = false)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val isCampaignRoute = currentRoute == Exploration.route || currentRoute == Hub.route
    val showDemoGate = isCampaignRoute && com.example.starborn.feature.entitlement.FullGameAccessPolicy.shouldShowDemoGate(
        worldId = sessionState.worldId,
        roomId = sessionState.roomId,
        hubId = sessionState.hubId,
        entitlement = entitlementState,
        cinematicActive = cinematicState != null,
        isBurgQuestSession = services.isBurgQuestSession,
        isTestSession = services.isTestSession
    )

    CompositionLocalProvider(
        com.example.starborn.ui.components.LocalSaveServices provides services,
        com.example.starborn.feature.entitlement.LocalFullGameEntitlementManager provides services.fullGameEntitlementManager,
        com.example.starborn.feature.entitlement.LocalDemoEndPreviewTrigger provides { previewDemoEndOverlay = true }
    ) {
    Box(Modifier.fillMaxSize()) {
    NavHost(
        navController = navController,
        startDestination = initialDestination
    ) {
        composable(MainMenu.route) {
            val mainMenuViewModel: MainMenuViewModel = viewModel(factory = MainMenuViewModelFactory(services))
            MainMenuScreen(
                onBurgQuestLaunch = onBurgQuestLaunch,
                onPlaytestLaunch = onPlaytestLaunch,
                onPlaytestExit = onPlaytestExit,
                isTestSession = services.isTestSession,
                showBetaWelcome = com.example.starborn.BuildConfig.ENABLE_FEEDBACK && !services.isTestSession,
                enableDemoSampler = enableDemoSampler,
                onTestReturnReminder = reminderControls?.let { controls -> { controls.request(ReminderKind.TEST) } },
                viewModel = mainMenuViewModel,
                audioCuePlayer = services.audioCuePlayer,
                audioRouter = services.audioRouter,
                userSettings = userSettings,
                onMusicVolumeChange = { value ->
                    settingsScope.launch { services.userSettingsStore.setMusicVolume(value) }
                },
                onSfxVolumeChange = { value ->
                    settingsScope.launch { services.userSettingsStore.setSfxVolume(value) }
                },
                onVoiceVolumeChange = { value ->
                    settingsScope.launch { services.userSettingsStore.setVoiceVolume(value) }
                },
                onToggleTutorials = { enabled ->
                    settingsScope.launch { services.userSettingsStore.setTutorialsEnabled(enabled) }
                },
                onToggleVignette = { enabled ->
                    settingsScope.launch { services.userSettingsStore.setVignetteEnabled(enabled) }
                },
                onToggleHighContrast = { enabled ->
                    settingsScope.launch { services.userSettingsStore.setHighContrastMode(enabled) }
                },
                onToggleLargeTouchTargets = { enabled ->
                    settingsScope.launch { services.userSettingsStore.setLargeTouchTargets(enabled) }
                },
                onToggleOneHandedTargeting = { enabled ->
                    settingsScope.launch { services.userSettingsStore.setOneHandedTargeting(enabled) }
                },
                onToggleScreenshakeDisabled = { disabled ->
                    settingsScope.launch { services.userSettingsStore.setScreenshakeDisabled(disabled) }
                },
                onToggleFlashesDisabled = { disabled ->
                    settingsScope.launch { services.userSettingsStore.setFlashesDisabled(disabled) }
                },
                onToggleHapticsDisabled = { disabled ->
                    settingsScope.launch { services.userSettingsStore.setHapticsDisabled(disabled) }
                },
                onStartGame = {
                    reminderControls?.reminder?.campaignEntered(resumedSavedGame = false)
                    navController.navigate(Exploration.route) {
                        popUpTo(MainMenu.route) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onStartHub = {
                    reminderControls?.reminder?.campaignEntered(resumedSavedGame = false)
                    navController.navigate(Hub.route) {
                        popUpTo(MainMenu.route) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onSlotLoaded = {
                    reminderControls?.reminder?.campaignEntered(resumedSavedGame = true)
                    navController.navigate(if (services.sessionStore.state.value.roomId == null) Hub.route else Exploration.route) {
                        popUpTo(MainMenu.route) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onDebugLaunchArcade = { cabinetId ->
                    navController.navigate(Arcade.create(cabinetId))
                },
                onDebugLaunchPrizeDispenser = {
                    services.inventoryService.addItem(ArcadeIds.TOKEN_ITEM_ID, 25)
                    services.sessionStore.setInventory(services.inventoryService.snapshot())
                    navController.navigate(Shop.create("arcade_prize_shop"))
                }
            )
        }
        composable(Hub.route) {
            val hubViewModel: HubViewModel = viewModel(
                factory = HubViewModelFactory(
                    services.worldDataSource,
                    services.questRepository,
                    services.sessionStore
                )
            )
            var hubSaveFeedback by remember { mutableStateOf<String?>(null) }
            LaunchedEffect(hubSaveFeedback) { if (hubSaveFeedback != null) { kotlinx.coroutines.delay(3000); hubSaveFeedback = null } }
            val returnRoom = remember(sessionState.roomId) {
                sessionState.roomId?.let { id ->
                    services.worldDataSource.loadRooms().firstOrNull { it.id == id }
                }
            }
            HubScreen(
                viewModel = hubViewModel,
                saveFeedback = hubSaveFeedback,
                returnRoomTitle = returnRoom?.title,
                onReturnToRoom = returnRoom?.let {
                    {
                        services.audioCuePlayer.execute(services.audioRouter.commandsForUi("back"))
                        pendingAreaEntry = null
                        navController.navigate(Exploration.route) {
                            popUpTo(Hub.route) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                },
                fieldMenuContent = { tab, quest, dismiss ->
                    // Release the menu controller when its host closes, before exploration resumes.
                    val menuOwner = remember { object : androidx.lifecycle.ViewModelStoreOwner {
                        override val viewModelStore = androidx.lifecycle.ViewModelStore()
                    } }
                    DisposableEffect(menuOwner) { onDispose { menuOwner.viewModelStore.clear() } }
                    val menuViewModel: ExplorationViewModel = viewModel(viewModelStoreOwner = menuOwner,
                        factory = ExplorationViewModelFactory(services, hubMenu = true))
                    LaunchedEffect(menuViewModel, services.audioCuePlayer) {
                        menuViewModel.events.collect { event ->
                            if (event is com.example.starborn.feature.exploration.viewmodel.ExplorationEvent.AudioCommands) {
                                services.audioCuePlayer.execute(event.commands)
                            }
                        }
                    }
                    DisposableEffect(services.audioCuePlayer) {
                        services.audioCuePlayer.execute(
                            listOf(
                                com.example.starborn.domain.audio.AudioCommand.SetMuffle(
                                    type = com.example.starborn.domain.audio.AudioCueType.MUSIC,
                                    amount = 0.78f,
                                    fadeMs = 65L
                                )
                            )
                        )
                        onDispose {
                            services.audioCuePlayer.execute(
                                listOf(
                                    com.example.starborn.domain.audio.AudioCommand.SetMuffle(
                                        type = com.example.starborn.domain.audio.AudioCueType.MUSIC,
                                        amount = 0f,
                                        fadeMs = 110L
                                    )
                                )
                            )
                        }
                    }
                    val craftingViewModel: CraftingViewModel = viewModel(viewModelStoreOwner = menuOwner, factory = CraftingViewModelFactory(
                        services.craftingService, services.inventoryService, services.sessionStore))
                    com.example.starborn.feature.hub.ui.HubFieldMenu(menuViewModel, craftingViewModel, tab, quest,
                        onDismiss = dismiss,
                        onReturnToTitle = { menuOwner.viewModelStore.clear(); navController.navigate(MainMenu.route) { popUpTo(0) { inclusive = true } } },
                        onLoad = { slot -> if (slot == -1) services.loadQuickSave() else services.loadSlot(slot) },
                        onLoaded = { menuOwner.viewModelStore.clear(); navController.navigate(if (services.sessionStore.state.value.roomId == null) Hub.route else Exploration.route) {
                            popUpTo(Hub.route) { inclusive = true }; launchSingleTop = true
                        } })
                },
                userSettings = userSettings,
                onMusicVolumeChange = { value ->
                    settingsScope.launch { services.userSettingsStore.setMusicVolume(value) }
                },
                onSfxVolumeChange = { value ->
                    settingsScope.launch { services.userSettingsStore.setSfxVolume(value) }
                },
                onVoiceVolumeChange = { value ->
                    settingsScope.launch { services.userSettingsStore.setVoiceVolume(value) }
                },
                onToggleTutorials = { enabled ->
                    settingsScope.launch { services.userSettingsStore.setTutorialsEnabled(enabled) }
                },
                onToggleVignette = { enabled ->
                    settingsScope.launch { services.userSettingsStore.setVignetteEnabled(enabled) }
                },
                onQuickSave = {
                    settingsScope.launch {
                        hubSaveFeedback = if (services.quickSave()) "Saved." else "Save failed. Try again."
                    }
                },
                onPlayAudio = { cue ->
                    services.audioCuePlayer.execute(services.audioRouter.commandsForUi(cue))
                },
                onEnterNode = { node ->
                    if (services.sessionStore.state.value.roomId != null && node.special != "astra") {
                        pendingAreaEntry = com.example.starborn.feature.exploration.viewmodel.AreaEntryUi(
                            System.nanoTime(), node.title, firstVisit = !node.visited
                        )
                    }
                    navController.navigate(if (services.sessionStore.state.value.roomId == null) Hub.route else Exploration.route) {
                        popUpTo(Hub.route) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onReturnToTitle = {
                    navController.navigate(MainMenu.route) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }
        composable(
            route = Exploration.route,
            enterTransition = {
                if (initialState.destination.route == Combat.route) {
                    androidx.compose.animation.EnterTransition.None
                } else null
            },
            exitTransition = {
                if (targetState.destination.route == Combat.route) {
                    androidx.compose.animation.ExitTransition.None
                } else null
            },
            popEnterTransition = {
                if (initialState.destination.route == Combat.route) {
                    androidx.compose.animation.EnterTransition.None
                } else null
            },
            popExitTransition = {
                if (targetState.destination.route == Combat.route) {
                    androidx.compose.animation.ExitTransition.None
                } else null
            }
        ) { backStackEntry ->
            val explorationViewModel: ExplorationViewModel = viewModel(factory = ExplorationViewModelFactory(services))
            val craftingViewModel: CraftingViewModel = viewModel(
                factory = CraftingViewModelFactory(
                    services.craftingService,
                    services.inventoryService,
                    services.sessionStore
                )
            )
            LaunchedEffect(craftingViewModel, userSettings.tutorialsEnabled) {
                craftingViewModel.setTutorialsEnabled(userSettings.tutorialsEnabled)
            }
            var combatTransitionVisible by remember { mutableStateOf(false) }
            val pendingCombatResultOnEntry = backStackEntry.savedStateHandle
                .get<CombatResultPayload>("combat_result")
                ?.takeUnless { it.isPlaceholder }
            var combatReturnVeilVisible by remember {
                mutableStateOf(onDemoCombatResult == null && pendingCombatResultOnEntry != null)
            }
            if (onDemoCombatResult == null && pendingCombatResultOnEntry != null && !combatReturnVeilVisible) {
                combatReturnVeilVisible = true
            }
            var pendingCombatEnemyIds by remember { mutableStateOf<List<String>?>(null) }
            var pendingAmbush by remember { mutableStateOf(false) }
            val pulseScale = remember { androidx.compose.animation.core.Animatable(1f) }
            val reducedMotion by com.example.starborn.ui.accessibility.rememberSystemReducedMotion()

            DisposableEffect(Unit) {
                onDispose {
                    combatTransitionVisible = false
                }
            }

            LaunchedEffect(combatTransitionVisible, userSettings.disableScreenshake, reducedMotion) {
                if (combatTransitionVisible && !userSettings.disableScreenshake && !reducedMotion) {
                    pulseScale.animateTo(
                        targetValue = 1.022f,
                        animationSpec = androidx.compose.animation.core.tween(90)
                    )
                    pulseScale.animateTo(
                        targetValue = 1f,
                        animationSpec = androidx.compose.animation.core.tween(110)
                    )
                } else {
                    pulseScale.snapTo(1f)
                }
            }

            LaunchedEffect(backStackEntry) {
                val resultFlow = backStackEntry.savedStateHandle
                    .getStateFlow("combat_result", CombatResultPayload.EMPTY)
                val tinkeringClosedFlow = backStackEntry.savedStateHandle
                    .getStateFlow("tinkering_closed", false)
                val tinkeringCraftFlow = backStackEntry.savedStateHandle
                    .getStateFlow("tinkering_craft", "")
                val fishingResultFlow = backStackEntry.savedStateHandle
                    .getStateFlow("fishing_result", null as FishingResultPayload?)

                launch {
                    resultFlow.collect { result ->
                        if (!result.isPlaceholder) {
                            combatTransitionVisible = false
                            combatReturnVeilVisible = onDemoCombatResult == null
                            if (onDemoCombatResult != null) onDemoCombatResult(result)
                            else when (result.outcome) {
                                CombatResultPayload.Outcome.VICTORY ->
                                    explorationViewModel.onCombatVictory(result)
                                CombatResultPayload.Outcome.DEFEAT ->
                                    explorationViewModel.onCombatDefeat(result.enemyIds)
                                CombatResultPayload.Outcome.RETREAT ->
                                    explorationViewModel.onCombatRetreat(result)
                            }
                            backStackEntry.savedStateHandle["combat_result"] = CombatResultPayload.EMPTY
                        }
                    }
                }

                launch {
                    tinkeringClosedFlow.collect { closed ->
                        if (closed) {
                            explorationViewModel.onTinkeringClosed()
                            backStackEntry.savedStateHandle["tinkering_closed"] = false
                        }
                    }
                }

                launch {
                    tinkeringCraftFlow.collect { craftedId ->
                        if (!craftedId.isNullOrBlank()) {
                            explorationViewModel.onTinkeringCrafted(craftedId)
                            backStackEntry.savedStateHandle["tinkering_craft"] = ""
                        }
                    }
                }

                launch {
                    fishingResultFlow.collect { payload ->
                        if (payload != null) {
                            explorationViewModel.onFishingResult(payload)
                            backStackEntry.savedStateHandle["fishing_result"] = null
                        }
                    }
                }
            }
            Box(modifier = Modifier.fillMaxSize()) {
                CompositionLocalProvider(
                    com.example.starborn.feature.exploration.ui.tabs.LocalTinkeringMusicSession provides {
                        val music = services.audioRouter.temporaryMusic("music_tinkering_focus")
                        services.audioCuePlayer.execute(music.enter)
                        ({ services.audioCuePlayer.execute(music.restore()) })
                    }
                ) {
                ExplorationScreen(
                    returnReminderMenuAction = reminderControls?.let { controls ->
                        { canOffer -> ReturnReminderFieldMenuAction(controls, canOffer) }
                    },
                    hubAreaEntry = pendingAreaEntry,
                    onHubAreaEntryFinished = { pendingAreaEntry = null },
                    isTestSession = services.isTestSession,
                    enableBetaCheckIn = com.example.starborn.BuildConfig.ENABLE_FEEDBACK &&
                        !services.isTestSession &&
                        !showDemoGate &&
                        !previewDemoEndOverlay,
                    combatTransitionVisible = combatTransitionVisible,
                    onDemoRootBack = onDemoRootBack,
                    viewModel = explorationViewModel,
                    audioCuePlayer = services.audioCuePlayer,
                    uiEventBus = services.uiEventBus,
                    questPresentations = services.questPresentations,
                    modifier = Modifier.graphicsLayer {
                        val s = pulseScale.value
                        scaleX = s
                        scaleY = s
                    },
                    onEnemySelected = { enemyIds, isAmbush ->
                        if (enemyIds.isEmpty() || combatTransitionVisible) return@ExplorationScreen
                        val carryMusic = services.audioRouter.carriesWardenMusic(
                            services.sessionStore.state.value.roomId, enemyIds
                        )
                        val transitionAudio = services.audioRouter.commandsForLayerOverride(
                            AudioCueType.AMBIENT, stop = true, fadeMs = 150L
                        ) + if (carryMusic) emptyList() else {
                            services.audioRouter.commandsForLayerOverride(AudioCueType.MUSIC, stop = true, fadeMs = 150L) +
                                services.audioRouter.commandsForLayerOverride(AudioCueType.BATTLE, cueId = "sfx_combat_transition_slam")
                        }
                        services.audioCuePlayer.execute(transitionAudio)
                        pendingCombatEnemyIds = enemyIds
                        pendingAmbush = isAmbush
                        combatTransitionVisible = true
                    },
                    onOpenTinkering = { source ->
                        backStackEntry.savedStateHandle["tinkering_closed"] = false
                        backStackEntry.savedStateHandle["tinkering_craft"] = ""
                        navController.navigate(Tinkering.create(source))
                    },
                    onOpenCooking = { source ->
                        navController.navigate(Cooking.create(source))
                    },
                    onOpenFieldKit = {
                        backStackEntry.savedStateHandle["tinkering_closed"] = false
                        backStackEntry.savedStateHandle["tinkering_craft"] = ""
                        navController.navigate(Tinkering.create("field_kit"))
                    },
                    onOpenFishing = { zoneId -> navController.navigate(Fishing.create(zoneId)) },
                    onOpenArcade = { cabinetId -> navController.navigate(Arcade.create(cabinetId)) },
                    onOpenShop = { shopId ->
                        navController.navigate(Shop.create(shopId))
                    },
                    onReturnToHub = {
                        navController.navigate(Hub.route) {
                            popUpTo(Exploration.route) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onReturnToTitle = {
                        navController.navigate(MainMenu.route) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    craftingViewModel = craftingViewModel,
                    onPlayAudio = { audioCueId ->
                        services.audioCuePlayer.play(audioCueId)
                    },
                    fxEvents = services.uiFxBus.fxEvents
                )
                }

                CombatTransitionOverlay(
                    visible = combatTransitionVisible,
                    theme = environmentThemeState.theme,
                    suppressFlashes = userSettings.disableFlashes || reducedMotion,
                    highContrastMode = userSettings.highContrastMode,
                    mode = TransitionMode.ENTER,
                    mainText = if (pendingAmbush) "Ambush" else "Hostile Contact",
                    isAmbush = pendingAmbush,
                    onFinished = {
                        val enemyIds = pendingCombatEnemyIds
                        pendingCombatEnemyIds = null
                        if (!enemyIds.isNullOrEmpty()) {
                            navController.navigate(Combat.create(enemyIds))
                        } else {
                            combatTransitionVisible = false
                        }
                    }
                )

                CombatTransitionOverlay(
                    visible = combatReturnVeilVisible,
                    theme = environmentThemeState.theme,
                    suppressFlashes = userSettings.disableFlashes,
                    highContrastMode = userSettings.highContrastMode,
                    mode = TransitionMode.QUICK_OPEN,
                    mainText = "",
                    onFinished = { combatReturnVeilVisible = false }
                )
            }
        }
        composable(
            route = Tinkering.route,
            arguments = listOf(
                navArgument("source") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument("filter") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { tinkeringEntry ->
            val source = tinkeringEntry.arguments?.getString("source")
            val initialFilter = when (tinkeringEntry.arguments?.getString("filter")?.lowercase()) {
                "repair" -> TinkeringFilter.REPAIR
                "gear" -> TinkeringFilter.GEAR
                "all" -> TinkeringFilter.ALL
                else -> null
            }
            val craftingViewModel: CraftingViewModel = viewModel(
                factory = CraftingViewModelFactory(
                    services.craftingService,
                    services.inventoryService,
                    services.sessionStore
                )
            )
            LaunchedEffect(craftingViewModel, userSettings.tutorialsEnabled) {
                craftingViewModel.setTutorialsEnabled(userSettings.tutorialsEnabled)
            }
            DisposableEffect(Unit) {
                    val music = services.audioRouter.temporaryMusic("music_tinkering_focus")
                    services.audioCuePlayer.execute(music.enter)
                    onDispose { services.audioCuePlayer.execute(music.restore()) }
                }
            TinkeringRoute(
                viewModel = craftingViewModel,
                onBack = { navController.popBackStack() },
                onCrafted = { result ->
                    navController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.set("tinkering_craft", result.itemId)
                },
                onClosed = {
                    navController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.set("tinkering_closed", true)
                },
                source = source,
                initialFilter = initialFilter,
                promptManager = services.promptManager,
                highContrastMode = userSettings.highContrastMode,
                largeTouchTargets = userSettings.largeTouchTargets,
                theme = environmentThemeState.theme,
                fishingJournal = services.fishingService.getJournal(),
                onPlayAudio = { cue ->
                    services.audioCuePlayer.execute(services.audioRouter.commandsForUi(cue))
                }
            )
        }
        composable(
            route = Cooking.route,
            arguments = listOf(
                navArgument("source") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val source = backStackEntry.arguments?.getString("source")
            DisposableEffect(Unit) {
                    val music = services.audioRouter.temporaryMusic("music_cooking_kitchen")
                    services.audioCuePlayer.execute(music.enter)
                    onDispose { services.audioCuePlayer.execute(music.restore()) }
                }
            CookingScreen(
                craftingService = services.craftingService,
                inventoryService = services.inventoryService,
                source = source,
                onCookAndEat = { recipe, chef, batch, replace ->
                    com.example.starborn.domain.inventory.ItemUseController(services.inventoryService, services.craftingService,
                        services.sessionStore, skillNodesProvider = { services.worldDataSource.loadSkillNodes() },
                        charactersProvider = { services.worldDataSource.loadCharacters().associateBy { it.id } })
                        .cookAndEat(recipe, chef, batch, replace)
                },
                highContrastMode = userSettings.highContrastMode,
                largeTouchTargets = userSettings.largeTouchTargets,
                onBack = { navController.popBackStack() },
                onPlayAudio = { cue ->
                    services.audioCuePlayer.execute(services.audioRouter.commandsForUi(cue))
                }
            )
        }
        composable(
            route = Fishing.route,
            arguments = listOf(
                navArgument("zoneId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val zoneId = backStackEntry.arguments?.getString("zoneId")
            if (zoneId != null) {
                val fishingViewModel: FishingViewModel = viewModel(
                    factory = FishingViewModelFactory(
                        fishingService = services.fishingService,
                        zoneId = zoneId,
                        tutorialsEnabled = userSettings.tutorialsEnabled
                    )
                )
                DisposableEffect(Unit) {
                    val music = services.audioRouter.temporaryMusic("music_fishing_ambient")
                    services.audioCuePlayer.execute(music.enter)
                    onDispose { services.audioCuePlayer.execute(music.restore()) }
                }
                FishingRoute(
                    viewModel = fishingViewModel,
                    onBack = { navController.popBackStack() },
                    onCatchResult = { result ->
                        navController.previousBackStackEntry
                            ?.savedStateHandle
                            ?.set("fishing_result", result)
                    },
                    onFinish = {
                        navController.popBackStack()
                    },
                    highContrastMode = userSettings.highContrastMode,
                    largeTouchTargets = userSettings.largeTouchTargets,
                    disableHaptics = userSettings.disableHaptics,
                    onFishingCue = { cue ->
                        services.audioCuePlayer.execute(services.audioRouter.commandsForUi(cue).map { command ->
                            if (command is AudioCommand.Play) command.copy(triggerHaptic = false) else command
                        })
                    }
                )
            } else {
                navController.popBackStack()
            }
        }
        composable(
            route = Arcade.route,
            arguments = listOf(navArgument("cabinetId") { type = NavType.StringType })
        ) { backStackEntry ->
            val cabinetId = backStackEntry.arguments?.getString("cabinetId")?.let(Uri::decode)
            if (cabinetId in setOf(ArcadeIds.DEEP_MINE, ArcadeIds.CANOPY_HOPPER,
                    ArcadeIds.SPIRE_INFILTRATOR, ArcadeIds.SLAG_CATCHER,
                    ArcadeIds.ORBITAL_DEFENSE, ArcadeIds.HARMONIC_PULSE)) {
                val resolvedArcadeCue = remember(cabinetId, services) {
                    val preferredCue = ArcadeIds.musicCueFor(cabinetId)
                    if (services.audioCuePlayer.hasCue(preferredCue)) {
                        preferredCue
                    } else {
                        ArcadeIds.DEFAULT_MUSIC_CUE
                    }
                }
                DisposableEffect(cabinetId, resolvedArcadeCue) {
                    val music = services.audioRouter.temporaryMusic(resolvedArcadeCue)
                    services.audioCuePlayer.execute(music.enter)
                    onDispose {
                        services.audioCuePlayer.setMusicPausedForOverlay(false, resolvedArcadeCue)
                        services.audioCuePlayer.execute(music.restore())
                    }
                }
                when (cabinetId) {
                    ArcadeIds.CANOPY_HOPPER -> {
                        CanopyHopperArcadeScreen(
                            arcadeService = services.arcadeService,
                            onBack = { navController.popBackStack() },
                            largeTouchTargets = userSettings.largeTouchTargets,
                            reducedFlashes = userSettings.disableFlashes,
                            onPlayCue = { cue -> services.audioCuePlayer.execute(services.audioRouter.commandsForUi(cue)) },
                            hapticsDisabled = userSettings.disableHaptics
                        )
                    }
                    ArcadeIds.SPIRE_INFILTRATOR -> {
                        SpireInfiltratorArcadeScreen(
                            arcadeService = services.arcadeService,
                            onBack = { navController.popBackStack() },
                            largeTouchTargets = userSettings.largeTouchTargets,
                            reducedFlashes = userSettings.disableFlashes,
                            onPlayCue = { cue -> services.audioCuePlayer.execute(services.audioRouter.commandsForUi(cue)) },
                            hapticsDisabled = userSettings.disableHaptics
                        )
                    }
                    ArcadeIds.SLAG_CATCHER -> {
                        SlagCatcherArcadeScreen(
                            arcadeService = services.arcadeService,
                            onBack = { navController.popBackStack() },
                            largeTouchTargets = userSettings.largeTouchTargets,
                            reducedFlashes = userSettings.disableFlashes,
                            onPlayCue = { cue -> services.audioCuePlayer.execute(services.audioRouter.commandsForUi(cue)) },
                            hapticsDisabled = userSettings.disableHaptics
                        )
                    }
                    ArcadeIds.ORBITAL_DEFENSE -> {
                        OrbitalDefenseArcadeScreen(
                            arcadeService = services.arcadeService,
                            onBack = { navController.popBackStack() },
                            largeTouchTargets = userSettings.largeTouchTargets,
                            reducedFlashes = userSettings.disableFlashes,
                            onPlayCue = { cue -> services.audioCuePlayer.execute(services.audioRouter.commandsForUi(cue)) },
                            hapticsDisabled = userSettings.disableHaptics
                        )
                    }
                    ArcadeIds.HARMONIC_PULSE -> {
                        HarmonicPulseArcadeScreen(
                            arcadeService = services.arcadeService,
                            onBack = { navController.popBackStack() },
                            largeTouchTargets = userSettings.largeTouchTargets,
                            reducedFlashes = userSettings.disableFlashes,
                            onPlayCue = { cue -> services.audioCuePlayer.execute(services.audioRouter.commandsForUi(cue)) },
                            hapticsDisabled = userSettings.disableHaptics,
                            musicPositionSecondsProvider = {
                                services.audioCuePlayer
                                    .currentMusicPositionMs(resolvedArcadeCue)
                                    ?.let { it / 1000f }
                            },
                            onRestartMusic = {
                                services.audioCuePlayer.restartCurrentMusicFromStart(resolvedArcadeCue)
                            },
                            onMusicPausedChanged = { isPaused ->
                                services.audioCuePlayer.setMusicPausedForOverlay(isPaused, resolvedArcadeCue)
                            }
                        )
                    }
                    else -> {
                        DeepMineArcadeScreen(
                            arcadeService = services.arcadeService,
                            onBack = { navController.popBackStack() },
                            largeTouchTargets = userSettings.largeTouchTargets,
                            reducedFlashes = userSettings.disableFlashes,
                            onPlayCue = { cue -> services.audioCuePlayer.execute(services.audioRouter.commandsForUi(cue)) },
                            onToolLoop = { cue, playing ->
                                val command = if (playing) AudioCommand.Play(AudioCueType.UI, cue, loop = true, gain = .65f, fadeMs = 0)
                                    else AudioCommand.Stop(AudioCueType.UI, cue, fadeMs = 90)
                                services.audioCuePlayer.execute(listOf(command))
                            },
                            hapticsDisabled = userSettings.disableHaptics
                        )
                    }
                }
            } else {
                LaunchedEffect(cabinetId) { navController.popBackStack() }
            }
        }
        composable(
            route = Combat.route,
            enterTransition = { androidx.compose.animation.EnterTransition.None },
            exitTransition = { androidx.compose.animation.ExitTransition.None },
            popEnterTransition = { androidx.compose.animation.EnterTransition.None },
            popExitTransition = { androidx.compose.animation.ExitTransition.None },
            arguments = listOf(navArgument("enemyIds") { type = NavType.StringType })
        ) { backStackEntry ->
            val encoded = backStackEntry.arguments?.getString("enemyIds")
            val enemyIds = encoded
                ?.let { Uri.decode(it) }
                ?.split(',')
                ?.mapNotNull { id -> id.takeIf { it.isNotBlank() } }
                ?.ifEmpty { null }
            if (enemyIds != null) {
                val combatViewModel: CombatViewModel = viewModel(
                    factory = CombatViewModelFactory(
                        services = services,
                        enemyIds = enemyIds,
                        tutorialsEnabled = userSettings.tutorialsEnabled && !services.isBurgQuestSession
                    )
                )
                CombatScreen(
                    onDemoRootBack = onDemoRootBack,
                    overlayPaused = demoPaused,
                    demoMode = onDemoExit != null,
                    navController = navController,
                    viewModel = combatViewModel,
                    audioCuePlayer = services.audioCuePlayer,
                    suppressFlashes = userSettings.disableFlashes,
                    suppressScreenshake = userSettings.disableScreenshake,
                    highContrastMode = userSettings.highContrastMode,
                    largeTouchTargets = userSettings.largeTouchTargets,
                    oneHandedTargeting = userSettings.oneHandedTargeting,
                    showCombatActionText = showCombatActionText,
                    cinematicState = services.cinematicState,
                    onAdvanceCinematic = services.cinematicCoordinator::advance,
                    onSkipCinematic = services.cinematicCoordinator::skip,
                    musicVolume = userSettings.musicVolume,
                    sfxVolume = userSettings.sfxVolume,
                    voiceVolume = userSettings.voiceVolume,
                    disableHaptics = userSettings.disableHaptics,
                    onMusicVolumeChange = { value ->
                        settingsScope.launch { services.userSettingsStore.setMusicVolume(value) }
                    },
                    onSfxVolumeChange = { value ->
                        settingsScope.launch { services.userSettingsStore.setSfxVolume(value) }
                    },
                    onVoiceVolumeChange = { value ->
                        settingsScope.launch { services.userSettingsStore.setVoiceVolume(value) }
                    },
                    onToggleScreenshakeDisabled = { disabled ->
                        settingsScope.launch { services.userSettingsStore.setScreenshakeDisabled(disabled) }
                    },
                    onToggleFlashesDisabled = { disabled ->
                        settingsScope.launch { services.userSettingsStore.setFlashesDisabled(disabled) }
                    },
                    onToggleHapticsDisabled = { disabled ->
                        settingsScope.launch { services.userSettingsStore.setHapticsDisabled(disabled) }
                    },
                    onToggleLargeTouchTargets = { enabled ->
                        settingsScope.launch { services.userSettingsStore.setLargeTouchTargets(enabled) }
                    },
                    onToggleOneHandedTargeting = { enabled ->
                        settingsScope.launch { services.userSettingsStore.setOneHandedTargeting(enabled) }
                    },
                    onToggleHighContrast = { enabled ->
                        settingsScope.launch { services.userSettingsStore.setHighContrastMode(enabled) }
                    }
                )
                // Release the booth cover only after the combat surface and its opaque
                // reveal overlay have successfully composed, not on back-stack mutation.
                androidx.compose.runtime.SideEffect { onDemoCombatComposed?.invoke() }
            }
        }
        composable(
            route = Shop.route,
            arguments = listOf(navArgument("shopId") { type = NavType.StringType })
        ) { backStackEntry ->
            val encoded = backStackEntry.arguments?.getString("shopId")
            val shopId = encoded?.let { Uri.decode(it) }
            if (!shopId.isNullOrBlank()) {
                val shopViewModel: ShopViewModel = viewModel(
                    factory = ShopViewModelFactory(services, shopId)
                )
                DisposableEffect(Unit) {
                    val music = services.audioRouter.temporaryMusic("music_shop_cozy")
                    services.audioCuePlayer.execute(music.enter)
                    onDispose { services.audioCuePlayer.execute(music.restore()) }
                }
                ShopRoute(
                    viewModel = shopViewModel,
                    onBack = { navController.popBackStack() },
                    highContrastMode = userSettings.highContrastMode,
                    largeTouchTargets = userSettings.largeTouchTargets,
                    voiceoverController = services.voiceoverController,
                    onPlayAudio = { cue -> services.audioCuePlayer.execute(services.audioRouter.commandsForUi(cue)) }
                )
            } else {
                navController.popBackStack()
            }
        }
    }

    if (showDemoGate || previewDemoEndOverlay) {
        val hostActivity = remember(context) {
            var cur = context
            while (cur is android.content.ContextWrapper && cur !is android.app.Activity) {
                cur = cur.baseContext
            }
            cur as? android.app.Activity
        }
        com.example.starborn.feature.entitlement.DemoEndUnlockOverlay(
            entitlement = entitlementState,
            isEndOfDemo = true,
            saveBeforeUnlock = if (showDemoGate) services::persistAutosaveNow else null,
            feedbackLocation = "Sector 9 · End of Demo",
            onFeedbackOpened = {
                context.getSharedPreferences("studio_launch", android.content.Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean("beta_sector9_checkin_seen", true)
                    .apply()
            },
            onUnlockClick = {
                hostActivity?.let { services.fullGameEntitlementManager.launchPurchaseFlow(it) }
            },
            onRestoreClick = {
                services.fullGameEntitlementManager.refreshPurchases(userInitiated = true)
            },
            onRedeemCodeClick = {
                services.fullGameEntitlementManager.openPlayRedeemCode(context)
            },
            onSecondaryExit = {
                if (previewDemoEndOverlay && !showDemoGate) {
                    previewDemoEndOverlay = false
                } else {
                    previewDemoEndOverlay = false
                    navController.navigate(MainMenu.route) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            },
            secondaryExitLabel = if (previewDemoEndOverlay && !showDemoGate) "Close Preview" else "Return to Title",
            modifier = Modifier.zIndex(500f)
        )
    }
    }
    }
}
