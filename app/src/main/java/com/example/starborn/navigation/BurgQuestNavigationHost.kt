package com.example.starborn.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.starborn.di.AppServices
import com.example.starborn.R
import com.example.starborn.BuildConfig
import com.example.starborn.feature.reminder.rememberReturnReminderControls
import com.example.starborn.domain.prompt.TutorialPrompt
import com.example.starborn.domain.tutorial.TutorialEntry
import com.example.starborn.feature.mainmenu.BurgQuestDemo
import com.example.starborn.feature.mainmenu.BurgQuestLaunch
import com.example.starborn.feature.mainmenu.ui.BurgfestDemoDialog
import com.example.starborn.feature.mainmenu.ui.BurgQuestHomecoming
import com.example.starborn.data.local.UserSettings
import com.example.starborn.feature.exploration.ui.CombatTransitionOverlay
import com.example.starborn.feature.exploration.ui.TransitionMode
import kotlinx.coroutines.CancellationException

/** Normal services stay alive while a separate, disposable booth session is on screen. */
@Composable
fun NavigationHost(
    navController: NavHostController = rememberNavController(),
    showCombatActionText: Boolean = true,
    providedServices: AppServices? = null,
    initialDestination: String = NavigationDestination.MainMenu.route,
    enableDemoSampler: Boolean = false
) {
    val context = LocalContext.current
    val services = remember(providedServices) { providedServices ?: AppServices(context, isTestSession = com.example.starborn.BuildConfig.IS_PLAYTEST_BUILD) }
    val reminderControls = if (BuildConfig.ENABLE_SCENARIO_MENU && providedServices == null) rememberReturnReminderControls() else null
    var playtest by remember { mutableStateOf<PlaytestLaunch?>(null) }
    var demo by remember { mutableStateOf<BurgQuestLaunch?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    DisposableEffect(services) { onDispose { services.release() } }
    LaunchedEffect(demo, playtest) {
        if (demo != null || playtest != null) services.audioCuePlayer.pauseForBackground()
        else services.audioCuePlayer.resumeFromBackground()
    }
    val awakeRequests = remember { ScreenAwakeRequests() }
    CompositionLocalProvider(LocalScreenAwakeRequests provides awakeRequests) {
        val selected = demo
        val testLaunch = playtest
        if (testLaunch != null) {
            key(testLaunch) {
                PlaytestVisit(testLaunch, showCombatActionText, onExit = { playtest = null })
            }
        } else if (selected == null) {
            CampaignNavigationHost(navController, showCombatActionText, services, initialDestination,
                onBurgQuestLaunch = { demo = it },
                reminderControls = reminderControls,
                enableDemoSampler = enableDemoSampler,
                onPlaytestLaunch = if (com.example.starborn.BuildConfig.ENABLE_SCENARIO_MENU && !services.isTestSession)
                    { scenario -> playtest = PlaytestLaunch(scenario) } else null)
        } else key(selected, attempt) {
            BurgQuestVisit(selected, showCombatActionText, services::createBurgQuestSession,
                onRetry = { attempt++ },
                onChoose = { demo = it; attempt++ },
                onExit = { demo = null })
        }
    }
}

internal enum class BurgQuestEnding(val message: String) {
    VICTORY("Victory! You completed the combat showcase."),
    DEFEAT("The crew was defeated. Try again with fresh supplies, or take a breather aboard the Astra."),
    RETREAT("The crew withdrew. Try again with fresh supplies, or take a breather aboard the Astra."),
    FINISHED(BurgQuestDemo.farewell),
    START_FAILED("This showcase could not start. Please choose another demo.");

    val isCombatResult: Boolean get() = this == VICTORY || this == DEFEAT || this == RETREAT
}

@Composable
internal fun BurgQuestVisit(
    launch: BurgQuestLaunch,
    showCombatActionText: Boolean,
    createServices: () -> AppServices,
    onRetry: () -> Unit,
    onChoose: (BurgQuestLaunch) -> Unit,
    onExit: () -> Unit,
    startScenario: (AppServices, String) -> Boolean = { services, id ->
        services.startDebugScenario(id, allowInGameLaunch = true)
    }
) {
    Box(Modifier.fillMaxSize()) {
        // A static backdrop survives session teardown without keeping game/audio loops alive.
        Image(painterResource(R.drawable.title_background_starborn), contentDescription = null,
            modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        BurgQuestVisitContent(launch, showCombatActionText, createServices, onRetry, onChoose, onExit, startScenario)
    }
}

@Composable
private fun BurgQuestVisitContent(
    launch: BurgQuestLaunch,
    showCombatActionText: Boolean,
    createServices: () -> AppServices,
    onRetry: () -> Unit,
    onChoose: (BurgQuestLaunch) -> Unit,
    onExit: () -> Unit,
    startScenario: (AppServices, String) -> Boolean
) {
    val scenario = launch.scenario
    var begun by remember { mutableStateOf(launch.isHomecoming) }
    var ending by remember { mutableStateOf<BurgQuestEnding?>(null) }
    var showGuide by remember { mutableStateOf(false) }
    var showHomecoming by remember { mutableStateOf(launch.isHomecoming) }
    var showDemoMenu by remember { mutableStateOf(false) }
    var chooseAnother by remember { mutableStateOf(false) }
    BackHandler(enabled = begun && ending == null) { showDemoMenu = true }

    // Finishing unmounts the whole session: game loops, owned ViewModels and audio.
    val services = remember { createServices() }
    DisposableEffect(services) { onDispose {
        services.release()
    } }
    var homecomingTutorialShown by remember { mutableStateOf(false) }
    val showHomecomingTutorialIfNeeded = {
        if ((launch.isHomecoming || scenario.id == "burgfest_astra") && !homecomingTutorialShown) {
            homecomingTutorialShown = true
            services.promptManager.enqueue(
                TutorialPrompt(
                    TutorialEntry(
                        key = "tut_astra_sampler_movement",
                        context = "Exploration",
                        message = "Swipe to move between rooms, or tap the direction arrows."
                    )
                )
            )
        }
    }
    if (begun && ending == null) {
        val userSettings by services.userSettingsStore.settings.collectAsState(initial = UserSettings())
        val environmentThemeState by services.environmentThemeManager.state.collectAsState()
        val visitNavigation = rememberNavController()
        val visitEntry by visitNavigation.currentBackStackEntryAsState()
        val exploring = visitEntry?.destination?.route == NavigationDestination.Exploration.route
        val demoEnemies = remember(scenario.id) { BurgQuestDemo.enemies(scenario.id) }
        var combatTransitionVisible by remember { mutableStateOf(demoEnemies.isNotEmpty()) }
        val visitOwner = remember { object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        } }
        var ready by remember { mutableStateOf(false) }
        DisposableEffect(services) { onDispose {
            visitOwner.viewModelStore.clear()
        } }
        LaunchedEffect(services) {
            ready = try {
                startScenario(services, scenario.id)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                android.util.Log.e("BurgQuest", "Could not start ${scenario.id}", error)
                false
            }
            if (!ready) ending = BurgQuestEnding.START_FAILED
            else if (demoEnemies.isNotEmpty()) {
                services.audioCuePlayer.play("sfx_combat_transition_slam")
            }
        }
        Box(Modifier.fillMaxSize()) {
            if (ready) {
                CompositionLocalProvider(LocalViewModelStoreOwner provides visitOwner) {
                    CampaignNavigationHost(
                        navController = visitNavigation,
                        showCombatActionText = showCombatActionText,
                        providedServices = services,
                        initialDestination = NavigationDestination.Exploration.route,
                        demoEnemies = emptyList(),
                        onDemoCombatComposed = { combatTransitionVisible = false },
                        demoPaused = showGuide || showDemoMenu || showHomecoming,
                        onDemoRootBack = { showDemoMenu = true },
                        onDemoExit = { ending = BurgQuestEnding.FINISHED },
                        onDemoCombatResult = { result ->
                            ending = when (result.outcome) {
                                CombatResultPayload.Outcome.VICTORY -> BurgQuestEnding.VICTORY
                                CombatResultPayload.Outcome.DEFEAT -> BurgQuestEnding.DEFEAT
                                CombatResultPayload.Outcome.RETREAT -> BurgQuestEnding.RETREAT
                            }
                        }
                    )
                }
                if (!combatTransitionVisible || !exploring) {
                    Surface(
                        modifier = if (exploring) {
                            Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(start = 12.dp, bottom = 12.dp)
                        } else {
                            Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 4.dp, end = 8.dp)
                        },
                        shape = MaterialTheme.shapes.large,
                        tonalElevation = 4.dp
                    ) {
                        TextButton(onClick = { showDemoMenu = true }) { Text("Demo") }
                    }
                }
                if (showHomecoming && exploring) BurgQuestHomecoming(
                    audioCuePlayer = services.audioCuePlayer,
                    onComplete = { showHomecoming = false; showGuide = true }
                )
                if (combatTransitionVisible && demoEnemies.isNotEmpty()) {
                    CombatTransitionOverlay(
                        visible = true,
                        theme = environmentThemeState.theme,
                        suppressFlashes = userSettings.disableFlashes,
                        highContrastMode = userSettings.highContrastMode,
                        mode = TransitionMode.ENTER,
                        onFinished = {
                            visitNavigation.navigate(NavigationDestination.Combat.create(demoEnemies))
                        },
                        modifier = Modifier.zIndex(100f)
                    )
                }
                LaunchedEffect(exploring, showGuide, showHomecoming, showDemoMenu) {
                    if (exploring && !showGuide && !showHomecoming && !showDemoMenu) {
                        showHomecomingTutorialIfNeeded()
                    }
                }
            } else {
                CircularProgressIndicator(Modifier.align(Alignment.Center))
            }
        }
    }

    if (showDemoMenu && ending == null) AlertDialog(
        onDismissRequest = { showDemoMenu = false },
        title = { Text("Demo menu") },
        text = { Column {
            TextButton(onClick = { showDemoMenu = false; showGuide = true }) { Text("Demo guide") }
            TextButton(onClick = { showDemoMenu = false; ending = BurgQuestEnding.FINISHED }) { Text("Finish demo") }
        } },
        confirmButton = { TextButton(onClick = { showDemoMenu = false }) { Text("Resume demo") } }
    )
    if ((!begun || showGuide) && ending == null) AlertDialog(
        onDismissRequest = {
            if (begun) {
                showGuide = false
            } else onExit()
        },
        title = { Text(if (launch.isHomecoming) "Make yourself at home" else scenario.title) },
        text = {
            val introduction = if (!begun && scenario.id == "burgfest_combat") {
                BurgQuestDemo.combatIntroduction
            } else BurgQuestDemo.briefing(scenario.id)
            Text(introduction, Modifier.verticalScroll(rememberScrollState()))
        },
        confirmButton = { TextButton(onClick = {
            begun = true
            showGuide = false
        }) {
            Text(if (launch.isHomecoming) "Continue" else if (begun) "Back to demo" else "Begin demo")
        } },
        dismissButton = if (launch.isHomecoming) null else {
            { TextButton(onClick = onExit) { Text("Title screen") } }
        }
    )
    ending?.let { result ->
        if (!chooseAnother) BurgQuestFinishDialog(
            ending = result,
            scenarioTitle = scenario.title,
            onVisitAstra = { onChoose(BurgQuestLaunch.homecoming()) },
            onRetry = onRetry,
            onFinish = { ending = BurgQuestEnding.FINISHED },
            onChoose = { chooseAnother = true },
            onExit = onExit
        )
    }
    if (chooseAnother) BurgfestDemoDialog(onLaunch = onChoose, onDismiss = { chooseAnother = false })
}

@Composable
internal fun BurgQuestFinishDialog(
    ending: BurgQuestEnding,
    scenarioTitle: String = "Tactical Combat",
    onVisitAstra: () -> Unit,
    onRetry: () -> Unit,
    onFinish: () -> Unit,
    onChoose: () -> Unit,
    onExit: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {},
        title = { Text(if (ending == BurgQuestEnding.FINISHED) "Until the next adventure" else "Hold the Stars Sampler") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(ending.message)
                if (ending.isCombatResult) {
                    if (ending != BurgQuestEnding.VICTORY) {
                        Button(onClick = onRetry, modifier = Modifier.fillMaxWidth()) { Text("Try again ($scenarioTitle)") }
                    }
                    Button(onClick = onVisitAstra, modifier = Modifier.fillMaxWidth()) { Text("Visit the Astra") }
                    Text("The Astra starts fresh, with a rested crew and stocked supplies.", style = MaterialTheme.typography.bodySmall)
                    if (ending == BurgQuestEnding.VICTORY) {
                        TextButton(onClick = onRetry, modifier = Modifier.fillMaxWidth()) { Text("Play again ($scenarioTitle)") }
                    }
                    TextButton(onClick = onFinish, modifier = Modifier.fillMaxWidth()) { Text("Finish demo") }
                } else {
                    Button(onClick = onExit, modifier = Modifier.fillMaxWidth()) { Text("Return to title") }
                }
                TextButton(onClick = onChoose, modifier = Modifier.fillMaxWidth()) { Text("Explore another demo") }
            }
        },
        confirmButton = {}
    )
}


private data class PlaytestLaunch(val scenario: com.example.starborn.feature.mainmenu.DebugScenario?)

/** Own services, navigation and ViewModels keep test saves and transient state away from the campaign. */
@Composable
private fun PlaytestVisit(launch: PlaytestLaunch, showCombatActionText: Boolean, onExit: () -> Unit) {
    val context = LocalContext.current
    val services = remember { AppServices(context, isTestSession = true) }
    val owner = remember { object : ViewModelStoreOwner { override val viewModelStore = ViewModelStore() } }
    var ready by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    DisposableEffect(services, owner) { onDispose {
        owner.viewModelStore.clear()
        services.release()
    } }
    LaunchedEffect(launch) {
        val scenario = launch.scenario
        if (scenario == null || services.startDebugScenario(scenario.id)) ready = true
        else error = services.debugScenarioError ?: "Could not prepare this playtest."
    }
    if (ready) {
        CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
            CampaignNavigationHost(showCombatActionText = showCombatActionText, providedServices = services,
                initialDestination = when {
                    launch.scenario == null -> NavigationDestination.MainMenu.route
                    launch.scenario.destination == com.example.starborn.feature.mainmenu.DebugScenarioDestination.HUB -> NavigationDestination.Hub.route
                    else -> NavigationDestination.Exploration.route
                }, onPlaytestExit = onExit)
        }
    } else if (error != null) {
        AlertDialog(onDismissRequest = onExit, title = { Text("Playtest setup failed") },
            text = { Text(error.orEmpty()) }, confirmButton = { TextButton(onClick = onExit) { Text("Return to Main Game") } })
    } else Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}
