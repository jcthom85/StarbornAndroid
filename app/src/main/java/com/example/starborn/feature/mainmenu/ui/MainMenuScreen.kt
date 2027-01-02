package com.example.starborn.feature.mainmenu.ui

import androidx.compose.ui.semantics.Role
import com.example.starborn.feature.feedback.SendFeedbackButton
import com.example.starborn.feature.feedback.openStarbornWebLink
import com.example.starborn.navigation.ReportScreenAwake
import com.example.starborn.ui.components.maestroTag
import androidx.compose.ui.res.stringResource
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.painter.ColorPainter
import com.example.starborn.ui.background.rememberAssetPainter
import com.example.starborn.ui.cinematic.STUDIO_CARD_ART
import com.example.starborn.ui.cinematic.StudioLaunchCard
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.starborn.BuildConfig
import com.example.starborn.R
import com.example.starborn.data.local.UserSettings
import com.example.starborn.domain.audio.AudioCuePlayer
import com.example.starborn.domain.audio.AudioCueType
import com.example.starborn.domain.audio.AudioRouter
import com.example.starborn.feature.exploration.ui.tabs.SettingsTabContent
import com.example.starborn.feature.exploration.viewmodel.SettingsUiState
import com.example.starborn.debug.DebugTestRegistry
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import com.example.starborn.domain.cinematic.CinematicScene
import com.example.starborn.feature.exploration.ui.IllustratedCinematicOverlay
import com.example.starborn.feature.mainmenu.MainMenuViewModel
import com.example.starborn.feature.mainmenu.SaveSlotSummary
import com.example.starborn.feature.mainmenu.ScreeningRoomEntry
import com.example.starborn.feature.mainmenu.DebugScenario
import com.example.starborn.feature.mainmenu.DebugScenarioCategory
import androidx.compose.ui.platform.testTag
import com.example.starborn.feature.mainmenu.DebugScenarioDestination
import com.example.starborn.ui.components.SaveLoadDialog
import com.example.starborn.ui.theme.themeColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private val TitleCream = Color(0xFFFDF3D7)
private val TitleGold = Color(0xFFEBB95C)
private val TitleGoldDeep = Color(0xFFC98F32)
private val TitleAmber = Color(0xFFFF9F2E)
private val TitleCyan = Color(0xFF7BD3FF)
private val TitlePanel = Color(0xFF091220)
private val TitleGlass = Color(0xC70B1423)
private val TitleMoonBorder = Color(0x38D6E8FF)
private val TitleText = Color(0xFFF4F7FB)
private val TitleMutedText = Color(0xFFA9BDD4)
private const val TITLE_LOAD_BLACKOUT_HOLD_MS = 120L

private data class TitleLoad(val slot: Int, val displayed: SaveSlotSummary? = null)

@Composable
fun MainMenuScreen(
    viewModel: MainMenuViewModel,
    audioCuePlayer: AudioCuePlayer,
    audioRouter: AudioRouter,
    userSettings: UserSettings,
    onMusicVolumeChange: (Float) -> Unit,
    onSfxVolumeChange: (Float) -> Unit,
    onVoiceVolumeChange: (Float) -> Unit,
    onToggleTutorials: (Boolean) -> Unit,
    onToggleVignette: (Boolean) -> Unit,
    onToggleHighContrast: (Boolean) -> Unit = {},
    onToggleLargeTouchTargets: (Boolean) -> Unit = {},
    onToggleOneHandedTargeting: (Boolean) -> Unit = {},
    onToggleScreenshakeDisabled: (Boolean) -> Unit = {},
    onToggleFlashesDisabled: (Boolean) -> Unit = {},
    onToggleHapticsDisabled: (Boolean) -> Unit = {},
    onStartGame: () -> Unit,
    onStartHub: () -> Unit,
    onSlotLoaded: () -> Unit,
    onBurgQuestLaunch: ((com.example.starborn.feature.mainmenu.BurgQuestLaunch) -> Unit)? = null,
    enableDemoSampler: Boolean = false,
    onPlaytestLaunch: ((DebugScenario?) -> Unit)? = null,
    onPlaytestExit: (() -> Unit)? = null,
    isTestSession: Boolean = false,
    onDebugLaunchArcade: ((String) -> Unit)? = null,
    onDebugLaunchPrizeDispenser: (() -> Unit)? = null,
    showScenarioControls: Boolean = BuildConfig.ENABLE_SCENARIO_MENU,
    showBetaWelcome: Boolean = false,
    onTestReturnReminder: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val launchPrefs = remember(context) {
        context.getSharedPreferences("studio_launch", android.content.Context.MODE_PRIVATE)
    }
    var showStudioCard by remember(launchPrefs) { mutableStateOf(!launchPrefs.getBoolean("seen", false)) }
    if (showStudioCard) {
        StudioLaunchCard(rememberAssetPainter(STUDIO_CARD_ART, ColorPainter(Color.Black), async = false)) {
            launchPrefs.edit().putBoolean("seen", true).apply()
            showStudioCard = false
        }
        return
    }

    var startingGame by remember { mutableStateOf(false) }
    var startingGamePlus by remember { mutableStateOf(false) }
    var showNewGameConfirm by remember { mutableStateOf(false) }
    var pendingScenario by remember { mutableStateOf<DebugScenario?>(null) }
    var pendingLoad by remember { mutableStateOf<TitleLoad?>(null) }
    var showDebugBrowser by remember { mutableStateOf(false) }
    var showCinematicRoom by remember { mutableStateOf(false) }
    var showArcadeLauncher by remember { mutableStateOf(false) }
    var screeningDebugHud by remember { mutableStateOf(false) }
    var screeningQueue by remember { mutableStateOf<List<CinematicScene>>(emptyList()) }
    var screeningStepIndex by remember { mutableStateOf(0) }
    var showBurgfestDialog by remember { mutableStateOf(false) }
    var showPlaytestTools by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showUpgradeOverlay by remember { mutableStateOf(false) }
    var saveLoadMode by remember { mutableStateOf<String?>(null) }
    var showBetaFeedbackWelcome by remember(launchPrefs, showBetaWelcome) {
        mutableStateOf(
            showBetaWelcome &&
                BuildConfig.ENABLE_FEEDBACK &&
                !isTestSession &&
                !launchPrefs.getBoolean("beta_feedback_welcome_seen", false)
        )
    }
    val entitlementManager = com.example.starborn.feature.entitlement.LocalFullGameEntitlementManager.current
    val entitlementState = entitlementManager?.uiState?.collectAsStateWithLifecycle()?.value
    val appUpdateController = com.example.starborn.feature.update.rememberPlayAppUpdateController(
        enabled = !isTestSession
    )
    val snackbarHostState = remember { SnackbarHostState() }
    val slots by viewModel.slots.collectAsStateWithLifecycle()
    val newGamePlusUnlocked by viewModel.newGamePlusUnlocked.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val menuTheme = remember { viewModel.mainMenuTheme }
    val accentColor = remember(menuTheme) {
        themeColor(menuTheme?.accent, Color(0xFF7BE4FF))
    }
    val panelColor = remember(menuTheme) {
        themeColor(menuTheme?.bg, Color(0xFF0B111A)).copy(alpha = 0.96f)
    }
    val borderColor = remember(menuTheme) {
        themeColor(menuTheme?.border, Color.White.copy(alpha = 0.16f))
    }
    val textColor = remember(menuTheme) {
        themeColor(menuTheme?.fg, Color.White)
    }
    // Choreographed entrance timing aligned to 82 BPM (1 bar = ~2927ms, half-note/bar intervals)
    // 1. Logo begins at 0ms and completes fade-in over 5850ms (2 bars)
    val logoFadeAlpha = remember { Animatable(0f) }
    // 2. Starfield starts at 2925ms (1 bar in) and fades in over 2925ms (completing at 5850ms)
    val starfieldFadeAlpha = remember { Animatable(0f) }
    // 3. Stage 3 starts at 5850ms: background fades in over 5850ms (2 bars), buttons fade in gracefully over 2200ms
    val bgFadeAlpha = remember { Animatable(0f) }
    val buttonsFadeAlpha = remember { Animatable(0f) }
    val bgZoomFactor = remember { Animatable(0f) }
    var introFastForward by remember { mutableStateOf(false) }

    val fadeOutAlpha = remember { Animatable(0f) }
    val versionLabel = remember {
        "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
    }

    LaunchedEffect(introFastForward) {
        if (introFastForward) {
            // Tapping the title screen during intro fast-forwards all elements to full fade-in over 250ms
            launch {
                logoFadeAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)
                )
            }
            launch {
                starfieldFadeAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)
                )
            }
            launch {
                bgFadeAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)
                )
            }
            launch {
                buttonsFadeAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)
                )
            }
            launch {
                delay(250)
                bgZoomFactor.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 5000, easing = FastOutSlowInEasing)
                )
            }
            return@LaunchedEffect
        }

        // Normal sequence:
        // Stage 1: Starborn logo fades in smoothly over 2 bars (5850ms)
        launch {
            logoFadeAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 5850, easing = FastOutSlowInEasing)
            )
        }

        // Stage 2: Cosmic starfield starts at 2925ms (behind the logo) and fades in over 2925ms
        delay(2925)
        launch {
            starfieldFadeAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 2925, easing = FastOutSlowInEasing)
            )
        }

        // Stage 3: Starts at 5850ms (exactly 2925ms after stage 2 start)
        delay(2925) // Total elapsed: 5850ms

        // Buttons fade in naturally and smoothly over ~3.2s
        launch {
            buttonsFadeAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 3200, easing = LinearEasing)
            )
        }

        // Background image fades in over 2 bars (5850ms)
        bgFadeAlpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 5850, easing = LinearEasing)
        )

        // Once background is fully faded in, smoothly and gradually ease into the ambient zoom
        bgZoomFactor.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 6000, easing = FastOutSlowInEasing)
        )
    }

    LaunchedEffect(audioCuePlayer, audioRouter) {
        audioCuePlayer.execute(
            audioRouter.commandsForLayerOverride(
                layer = AudioCueType.MUSIC,
                cueId = "music_title_theme",
                fadeMs = 900L,
                loop = true
            )
        )
    }

    LaunchedEffect(audioCuePlayer, userSettings.musicVolume, userSettings.sfxVolume, userSettings.voiceVolume) {
        audioCuePlayer.setUserMusicGain(userSettings.musicVolume)
        audioCuePlayer.setUserSfxGain(userSettings.sfxVolume)
        audioCuePlayer.setUserVoiceGain(userSettings.voiceVolume)
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collectLatest { snackbarHostState.showSnackbar(it) }
    }

    LaunchedEffect(saveLoadMode) {
        if (saveLoadMode != null) {
            viewModel.refreshSlots()
        }
    }

    BackHandler {
        when {
            showBurgfestDialog -> showBurgfestDialog = false
            saveLoadMode != null -> saveLoadMode = null
            showDebugBrowser -> showDebugBrowser = false
            showPlaytestTools -> showPlaytestTools = false
            showSettings -> showSettings = false
            else -> Unit
        }
    }

    LaunchedEffect(startingGame, startingGamePlus, pendingScenario, pendingLoad) {
        if (!startingGame && !startingGamePlus && pendingScenario == null && pendingLoad == null) {
            fadeOutAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
            )
            return@LaunchedEffect
        }
        fadeOutAlpha.stop()
        fadeOutAlpha.snapTo(0f)
        audioCuePlayer.execute(audioRouter.commandsForUi("ui_title_start"))
        audioCuePlayer.execute(
            audioRouter.commandsForLayerOverride(
                layer = AudioCueType.MUSIC,
                fadeMs = 560L,
                stop = true
            )
        )
        // Smooth fade out before heavy work begins.
        fadeOutAlpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing)
        )
        // Give the frame a beat to present the black overlay before loading.
        delay(120)
        val onFailure: () -> Unit = {
            startingGame = false
            startingGamePlus = false
            pendingScenario = null
            pendingLoad = null
        }
        val scenario = pendingScenario
        val loadSlot = pendingLoad
        if (scenario != null) {
            // Give the frame a beat to present the black overlay before loading debug state.
            delay(120)
            viewModel.startDebugScenario(
                scenario = scenario,
                onComplete = {
                    when (scenario.destination) {
                        DebugScenarioDestination.HUB -> onStartHub()
                        DebugScenarioDestination.EXPLORATION -> onStartGame()
                    }
                },
                onFailure = onFailure
            )
        } else if (loadSlot != null) {
            delay(TITLE_LOAD_BLACKOUT_HOLD_MS)
            val success = loadSlot.displayed?.let { viewModel.continueFrom(it) } ?: viewModel.loadSlot(loadSlot.slot)
            if (success) {
                onSlotLoaded()
            } else {
                onFailure()
            }
        } else if (startingGamePlus) {
            delay(TITLE_LOAD_BLACKOUT_HOLD_MS + 2_000L)
            viewModel.startNewGamePlus(onComplete = { onStartGame() }, onFailure = onFailure)
        } else if (startingGame) {
            delay(TITLE_LOAD_BLACKOUT_HOLD_MS + 2_000L)
            viewModel.startNewGame(onComplete = { onStartGame() }, onFailure = onFailure)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = !introFastForward && buttonsFadeAlpha.value < 0.35f
            ) {
                introFastForward = true
            }
    ) {
        val compactHeight = maxHeight < 760.dp

        val bgTransition = rememberInfiniteTransition(label = "title_bg_motion")
        val bgScale by bgTransition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.035f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 14000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "title_bg_scale"
        )
        val bgPanY by bgTransition.animateFloat(
            initialValue = -4f,
            targetValue = 4f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 18000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "title_bg_pan"
        )
        val ambientBloom by bgTransition.animateFloat(
            initialValue = 0.04f,
            targetValue = 0.11f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 8000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "title_ambient_bloom"
        )

        // Base solid black canvas to support seamless sequential reveals
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        )

        // Stage 2: Starfield behind the logo
        TitleCosmicStarfield(alpha = starfieldFadeAlpha.value)

        // Stage 3: Background image with slow, gradual zoom/pan easing in seamlessly
        val zoomFactor = bgZoomFactor.value
        val effectiveBgScale = 1.0f + (bgScale - 1.0f) * zoomFactor
        val effectiveBgPanY = bgPanY * zoomFactor
        val bgAlpha = bgFadeAlpha.value

        if (bgAlpha > 0.001f) {
            Image(
                painter = painterResource(id = R.drawable.title_background_takeoff_sky),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = effectiveBgScale
                        scaleY = effectiveBgScale
                        translationY = effectiveBgPanY
                        alpha = bgAlpha
                    },
                contentScale = ContentScale.Crop
            )

            // 2.5D animated Astra starship layer with live twin cyan thruster plumes,
            // curved ion contrail, subtle foreground parallax, and start-game takeoff surge.
            TitleAstra25DLayer(
                bgAlpha = bgAlpha,
                bgPanY = effectiveBgPanY,
                launching = startingGame || startingGamePlus || pendingLoad != null,
                reducedMotion = userSettings.disableScreenshake || userSettings.disableFlashes,
                modifier = Modifier.fillMaxSize()
            )

            // Soft ambient celestial bloom
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                TitleCyan.copy(alpha = ambientBloom * bgAlpha),
                                TitleGold.copy(alpha = ambientBloom * 0.45f * bgAlpha),
                                Color.Transparent
                            ),
                            center = Offset(200f, 150f),
                            radius = 1100f
                        )
                    )
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0f to Color(0xFF060C16).copy(alpha = 0.22f * bgAlpha),
                                0.26f to Color.Transparent,
                                0.64f to Color.Transparent,
                                0.84f to Color(0xFF070E19).copy(alpha = 0.52f * bgAlpha),
                                1f to Color(0xFF070E19).copy(alpha = 0.86f * bgAlpha)
                            )
                        )
                    )
            )
        }

        // Stage 1: The wordmark fades in first over 2 bars
        val logoTop = maxHeight * 0.087f
        StarbornTitleLogo(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(
                    start = maxWidth * 0.055f,
                    top = if (isTestSession) maxOf(logoTop, 104.dp) else logoTop
                )
                .widthIn(max = minOf(maxWidth * 0.78f, 540.dp))
                .fillMaxWidth()
                .aspectRatio(1536f / 243f)
                .graphicsLayer {
                    alpha = logoFadeAlpha.value
                }
        )

        // Stage 3: Title screen buttons fade in alongside background start; unlock taps as soon as readable
        val buttonsInteractable = buttonsFadeAlpha.value >= 0.35f && !startingGame && !startingGamePlus && pendingScenario == null && pendingLoad == null
        val showDebugScenariosOnTitle = showScenarioControls && BuildConfig.ENABLE_SCENARIO_MENU
        val hasPlaytestTools = showDebugScenariosOnTitle || enableDemoSampler || (isTestSession && onPlaytestExit != null)
        val latestSaveSlot = viewModel.continueSave.collectAsStateWithLifecycle().value

        // Top-left Test Session indicator or World 1 Demo pill
        if (isTestSession) {
            Surface(
                onClick = { if (onPlaytestExit != null) showPlaytestTools = true },
                shape = RoundedCornerShape(999.dp),
                color = TitlePanel.copy(alpha = 0.82f),
                border = BorderStroke(1.dp, TitleCyan.copy(alpha = 0.55f)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .systemBarsPadding()
                    .padding(top = 12.dp, start = 16.dp)
                    .graphicsLayer { alpha = buttonsFadeAlpha.value }
            ) {
                Text(
                    text = "TEST SESSION",
                    color = TitleCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        } else if (entitlementState != null && entitlementState.isDemoMode) {
            Surface(
                onClick = { if (buttonsInteractable) showUpgradeOverlay = true },
                shape = RoundedCornerShape(999.dp),
                color = TitlePanel.copy(alpha = 0.84f),
                border = BorderStroke(1.dp, TitleGold.copy(alpha = 0.58f)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .systemBarsPadding()
                    .padding(top = 12.dp, start = 16.dp)
                    .graphicsLayer { alpha = buttonsFadeAlpha.value }
                    .testTag("title-demo-unlock-pill")
            ) {
                Text(
                    text = if (entitlementState.storePurchaseEnabled) "WORLD 1 DEMO · UNLOCK" else "WORLD 1 DEMO",
                    color = TitleGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.0.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        // Top-right circular glass utility orbs (Settings + optional Playtest Tools side-by-side)
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .systemBarsPadding()
                .padding(top = 12.dp, end = 16.dp)
                .graphicsLayer { alpha = buttonsFadeAlpha.value },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (hasPlaytestTools) {
                Surface(
                    onClick = { if (buttonsInteractable) showPlaytestTools = true },
                    shape = CircleShape,
                    color = TitlePanel.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, TitleCyan.copy(alpha = 0.42f)),
                    modifier = Modifier
                        .size(if (userSettings.largeTouchTargets) 48.dp else 42.dp)
                        .maestroTag("title-playtest-tools")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Build,
                            contentDescription = "Playtest Tools",
                            tint = TitleCyan,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
            Surface(
                onClick = { if (buttonsInteractable) showSettings = true },
                shape = CircleShape,
                color = TitlePanel.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, TitleMoonBorder),
                modifier = Modifier
                    .size(if (userSettings.largeTouchTargets) 48.dp else 42.dp)
                    .maestroTag("title-settings")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = "Settings",
                        tint = TitleCream,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        val largeFont = LocalDensity.current.fontScale >= 1.4f
        val newGameLabel = if (newGamePlusUnlocked) "New Game+" else "New Game"
        val onNewGameClick: () -> Unit = {
            if (newGamePlusUnlocked) {
                showNewGameConfirm = true
            } else {
                startingGame = true
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .systemBarsPadding()
                .padding(bottom = 42.dp)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(
                    start = 22.dp,
                    top = if (compactHeight) 14.dp else 20.dp,
                    end = 22.dp,
                    bottom = if (compactHeight) 16.dp else 22.dp
                )
                .graphicsLayer {
                    alpha = buttonsFadeAlpha.value
                },
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val updateBannerMinHeight = if (userSettings.largeTouchTargets) 48.dp else 44.dp
            when (val updateState = appUpdateController.state) {
                com.example.starborn.feature.update.AppUpdateBannerState.Hidden -> Unit
                is com.example.starborn.feature.update.AppUpdateBannerState.Available -> {
                    Surface(
                        onClick = { if (buttonsInteractable) appUpdateController.onAction() },
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xEB0C1524),
                        border = BorderStroke(1.dp, TitleCyan.copy(alpha = 0.62f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = updateBannerMinHeight)
                            .testTag("title-app-update-pill")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(TitleCyan.copy(alpha = 0.14f), Color.Transparent)
                                    )
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    tint = TitleCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Update available",
                                    color = TitleCream,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Update ›",
                                color = TitleCyan,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                is com.example.starborn.feature.update.AppUpdateBannerState.Downloading -> {
                    val pctLabel = updateState.progress?.let { " ${(it * 100).toInt()}%" }.orEmpty()
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xEB0C1524),
                        border = BorderStroke(1.dp, TitleCyan.copy(alpha = 0.42f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = updateBannerMinHeight)
                            .testTag("title-app-update-pill")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    tint = TitleCyan.copy(alpha = 0.85f),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Downloading update…",
                                    color = TitleCream.copy(alpha = 0.90f),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (pctLabel.isNotEmpty()) {
                                Text(
                                    text = pctLabel.trim(),
                                    color = TitleCyan,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                com.example.starborn.feature.update.AppUpdateBannerState.ReadyToInstall -> {
                    val emerald = Color(0xFF7FE8A8)
                    Surface(
                        onClick = { if (buttonsInteractable) appUpdateController.onAction() },
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xEB0C1524),
                        border = BorderStroke(1.1.dp, emerald.copy(alpha = 0.72f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = updateBannerMinHeight)
                            .testTag("title-app-update-pill")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(emerald.copy(alpha = 0.16f), Color.Transparent)
                                    )
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = null,
                                    tint = emerald,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Update ready to install",
                                    color = TitleCream,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Restart ›",
                                color = emerald,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            if (newGamePlusUnlocked) {
                Text("Master Protocol available in New Game+", color = TitleCream,
                    style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center,
                    modifier = Modifier.background(Color(0xEE070E18), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp))
            }
            if (latestSaveSlot != null) {
                TitleContinueResumeCard(
                    summary = latestSaveSlot,
                    enabled = buttonsInteractable,
                    onClick = { pendingLoad = TitleLoad(latestSaveSlot.slot, latestSaveSlot) }
                )
                if (largeFont) {
                    StarbornTitleButton(
                        text = "Load Game",
                        onClick = { saveLoadMode = "load" },
                        enabled = buttonsInteractable
                    )
                    StarbornTitleButton(
                        text = newGameLabel,
                        onClick = onNewGameClick,
                        enabled = buttonsInteractable
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StarbornTitleButton(
                            text = "Load Game",
                            onClick = { saveLoadMode = "load" },
                            enabled = buttonsInteractable,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                        StarbornTitleButton(
                            text = newGameLabel,
                            onClick = onNewGameClick,
                            enabled = buttonsInteractable,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                StarbornTitleButton(
                    text = newGameLabel,
                    onClick = onNewGameClick,
                    enabled = buttonsInteractable,
                    primary = true
                )
                StarbornTitleButton(
                    text = "Load Game",
                    onClick = { saveLoadMode = "load" },
                    enabled = buttonsInteractable,
                    compact = true
                )
            }
        }

        if (showUpgradeOverlay && entitlementManager != null && entitlementState != null) {
            if (entitlementState.hasFullAccess) {
                showUpgradeOverlay = false
            } else {
                val hostActivity = remember(context) {
                    var cur = context
                    while (cur is android.content.ContextWrapper && cur !is android.app.Activity) {
                        cur = cur.baseContext
                    }
                    cur as? android.app.Activity
                }
                com.example.starborn.feature.entitlement.DemoEndUnlockOverlay(
                    entitlement = entitlementState,
                    isEndOfDemo = false,
                    onUnlockClick = { hostActivity?.let { entitlementManager.launchPurchaseFlow(it) } },
                    onRestoreClick = { entitlementManager.refreshPurchases(userInitiated = true) },
                    onRedeemCodeClick = { entitlementManager.openPlayRedeemCode(context) },
                    onSecondaryExit = { showUpgradeOverlay = false }
                )
            }
        }

        if (showPlaytestTools && hasPlaytestTools) {
            AlertDialog(
                onDismissRequest = { showPlaytestTools = false },
                containerColor = panelColor,
                title = {
                    Text(
                        text = if (isTestSession) "Playtest Tools · Test Session" else "Playtest Tools",
                        color = TitleCyan,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isTestSession && onPlaytestExit != null) {
                            StarbornTitleButton(
                                text = "Return to Main Game",
                                onClick = {
                                    showPlaytestTools = false
                                    onPlaytestExit()
                                },
                                enabled = true,
                                primary = true
                            )
                        } else if (onPlaytestLaunch != null && showDebugScenariosOnTitle) {
                            StarbornTitleButton(
                                text = "Resume Playtest Saves",
                                onClick = {
                                    showPlaytestTools = false
                                    onPlaytestLaunch(null)
                                },
                                enabled = true,
                                primary = false
                            )
                        }
                        if (showDebugScenariosOnTitle) {
                            StarbornTitleButton(
                                text = "Playtest Scenarios",
                                onClick = {
                                    showPlaytestTools = false
                                    showDebugBrowser = true
                                },
                                enabled = true,
                                primary = false
                            )
                            StarbornTitleButton(
                                text = "Cinematic Screening Room",
                                onClick = {
                                    showPlaytestTools = false
                                    showCinematicRoom = true
                                },
                                enabled = true,
                                primary = false
                            )
                            if (onDebugLaunchArcade != null) {
                                StarbornTitleButton(
                                    text = "Arcade Debug Launcher",
                                    onClick = {
                                        showPlaytestTools = false
                                        showArcadeLauncher = true
                                    },
                                    enabled = true,
                                    primary = false
                                )
                            }
                            if (onTestReturnReminder != null) {
                                StarbornTitleButton(
                                    text = stringResource(R.string.return_reminder_test),
                                    onClick = {
                                        showPlaytestTools = false
                                        onTestReturnReminder()
                                    },
                                    enabled = true,
                                    primary = false
                                )
                            }
                        }
                        if (enableDemoSampler) {
                            StarbornTitleButton(
                                text = "Hold the Stars Sampler",
                                onClick = {
                                    showPlaytestTools = false
                                    showBurgfestDialog = true
                                },
                                enabled = true,
                                primary = false
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showPlaytestTools = false }) {
                        Text("Close", color = TitleText)
                    }
                }
            )
        }

        if (showNewGameConfirm && newGamePlusUnlocked) {
            com.example.starborn.ui.components.StarbornDialog(
                onDismissRequest = { showNewGameConfirm = false },
                title = "Select Campaign Protocol",
                kicker = "New Voyage",
                tone = com.example.starborn.ui.components.StarbornDialogTone.GOLD,
                bodyText = "Choose your deployment protocol. Master Protocol carries over your party levels, weapons, armor, skills, and inventory into an enhanced difficulty run with instant Astra access.",
                actions = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            com.example.starborn.ui.components.StarbornDialogGhostButton(
                                label = "Standard",
                                onClick = {
                                    showNewGameConfirm = false
                                    startingGame = true
                                },
                                accentColor = com.example.starborn.ui.components.StarbornDialogTokens.Sky,
                                modifier = Modifier.weight(1f)
                            )
                            com.example.starborn.ui.components.StarbornDialogPrimaryButton(
                                label = "Master (NG+)",
                                onClick = {
                                    showNewGameConfirm = false
                                    startingGamePlus = true
                                },
                                tone = com.example.starborn.ui.components.StarbornDialogTone.GOLD,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        com.example.starborn.ui.components.StarbornDialogGhostButton(
                            label = "Cancel",
                            onClick = { showNewGameConfirm = false },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            )
        }

        Box(
            modifier = Modifier.align(Alignment.BottomStart)
                .systemBarsPadding()
                .padding(start = 12.dp)
                .size(width = 112.dp, height = 48.dp)
                .graphicsLayer { alpha = buttonsFadeAlpha.value }
                .clickable(
                    enabled = buttonsInteractable,
                    onClickLabel = "Open Junewire Games website",
                    role = Role.Button
                ) { openStarbornWebLink(context, "https://junewiregames.com/") },
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.title_logo_junewire),
                contentDescription = "Junewire Games",
                modifier = Modifier.size(width = 102.dp, height = 24.dp),
                contentScale = ContentScale.Fit
            )
        }

        if (buttonsInteractable && BuildConfig.ENABLE_FEEDBACK) {
            SendFeedbackButton(
                source = "title",
                modifier = Modifier.align(Alignment.BottomEnd).systemBarsPadding().padding(end = 4.dp)
            )
        }

        Text(
            text = versionLabel,
            color = TitleMutedText.copy(alpha = 0.62f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .systemBarsPadding()
                .padding(bottom = 10.dp)
                .graphicsLayer {
                    alpha = buttonsFadeAlpha.value
                }
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
        )

        saveLoadMode?.let { mode ->
            SaveLoadDialog(
                mode = mode,
                slots = slots,
                onSave = { slot ->
                    scope.launch {
                        viewModel.saveSlot(slot)
                        viewModel.refreshSlots()
                        saveLoadMode = null
                    }
                },
                onLoad = { slot ->
                    saveLoadMode = null
                    pendingLoad = TitleLoad(slot)
                },
                onDelete = { slot ->
                    scope.launch {
                        viewModel.deleteSlot(slot)
                    }
                },
                onDismiss = { saveLoadMode = null },
                onSlotsChanged = { viewModel.refreshSlots() },
                accentColor = TitleCyan,
                panelColor = TitlePanel,
                borderColor = TitleMoonBorder,
                textColor = TitleText,
                modern = true,
                largeTargets = userSettings.largeTouchTargets,
                highContrast = userSettings.highContrastMode
            )
        }

        if (showBetaFeedbackWelcome && buttonsInteractable) {
            com.example.starborn.feature.feedback.BetaFeedbackWelcomeDialog(
                onDismiss = {
                    launchPrefs.edit().putBoolean("beta_feedback_welcome_seen", true).apply()
                    showBetaFeedbackWelcome = false
                }
            )
        }

        if (showBurgfestDialog) {
            BurgfestDemoDialog(
                onLaunch = { launch ->
                    showBurgfestDialog = false
                    if (onBurgQuestLaunch != null) onBurgQuestLaunch(launch) else pendingScenario = launch.scenario
                },
                onDismiss = { showBurgfestDialog = false }
            )
        }

        if (BuildConfig.ENABLE_SCENARIO_MENU && showDebugBrowser) {
            DebugScenarioDialog(
                onLaunch = { scenario ->
                    showDebugBrowser = false
                    if (scenario.category == DebugScenarioCategory.BURGFEST && onBurgQuestLaunch != null) {
                        onBurgQuestLaunch(com.example.starborn.feature.mainmenu.BurgQuestLaunch(scenario))
                    } else if (!isTestSession && onPlaytestLaunch != null) {
                        onPlaytestLaunch(scenario)
                    } else pendingScenario = scenario
                },
                onDismiss = { showDebugBrowser = false }
            )
        }

        if (BuildConfig.ENABLE_SCENARIO_MENU && showCinematicRoom && screeningQueue.isEmpty()) {
            val entries = remember { viewModel.screeningRoomEntries() }
            CinematicScreeningDialog(
                entries = entries,
                showDebugHud = screeningDebugHud,
                onToggleDebugHud = { screeningDebugHud = it },
                onPlayScenes = { scenes ->
                    if (scenes.isNotEmpty()) {
                        showCinematicRoom = false
                        screeningStepIndex = 0
                        screeningQueue = scenes
                        audioCuePlayer.execute(
                            audioRouter.commandsForLayerOverride(AudioCueType.MUSIC, stop = true, fadeMs = 250L)
                        )
                    }
                },
                onDismiss = { showCinematicRoom = false }
            )
        }

        if (showArcadeLauncher && onDebugLaunchArcade != null) {
            ArcadeDebugLauncherDialog(
                onLaunchCabinet = { cabinetId ->
                    showArcadeLauncher = false
                    onDebugLaunchArcade(cabinetId)
                },
                onLaunchPrizeDispenser = onDebugLaunchPrizeDispenser?.let { launch ->
                    {
                        showArcadeLauncher = false
                        launch()
                    }
                },
                onDismiss = { showArcadeLauncher = false }
            )
        }

        val activeScreeningScene = screeningQueue.firstOrNull()
        ReportScreenAwake(activeScreeningScene != null)
        LaunchedEffect(activeScreeningScene?.id, screeningStepIndex) {
            val scene = activeScreeningScene ?: return@LaunchedEffect
            val step = scene.steps.getOrNull(screeningStepIndex) ?: return@LaunchedEffect
            audioCuePlayer.execute(
                audioRouter.commandsForCinematicMusic(step, fadeOutMs = 450L)
            )
        }

        if (activeScreeningScene != null) {
            val screeningUiState = remember(activeScreeningScene.id, screeningStepIndex) {
                viewModel.buildScreeningCinematicState(activeScreeningScene, screeningStepIndex)
            }
            val finishScreening: (Boolean) -> Unit = { advanceReel ->
                val remaining = if (advanceReel) screeningQueue.drop(1) else emptyList()
                if (remaining.isNotEmpty()) {
                    screeningStepIndex = 0
                    screeningQueue = remaining
                    audioCuePlayer.execute(
                        audioRouter.commandsForLayerOverride(AudioCueType.MUSIC, stop = true, fadeMs = 250L)
                    )
                } else {
                    screeningQueue = emptyList()
                    screeningStepIndex = 0
                    showCinematicRoom = true
                    audioCuePlayer.execute(
                        audioRouter.commandsForLayerOverride(AudioCueType.MUSIC, cueId = "music_title_theme")
                    )
                }
            }
            IllustratedCinematicOverlay(
                state = screeningUiState,
                onAdvance = {
                    if (screeningStepIndex + 1 < activeScreeningScene.steps.size) {
                        screeningStepIndex += 1
                    } else {
                        finishScreening(true)
                    }
                },
                onSkip = { finishScreening(false) },
                audioCuePlayer = audioCuePlayer,
                showDebugHud = screeningDebugHud,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (showSettings) {
            TitleSettingsDialog(
                settings = SettingsUiState(
                    musicVolume = userSettings.musicVolume,
                    sfxVolume = userSettings.sfxVolume,
                    voiceVolume = userSettings.voiceVolume,
                    vignetteEnabled = userSettings.vignetteEnabled,
                    tutorialsEnabled = userSettings.tutorialsEnabled,
                    highContrastMode = userSettings.highContrastMode,
                    largeTouchTargets = userSettings.largeTouchTargets,
                    oneHandedTargeting = userSettings.oneHandedTargeting,
                    disableScreenshake = userSettings.disableScreenshake,
                    disableFlashes = userSettings.disableFlashes,
                    disableHaptics = userSettings.disableHaptics
                ),
                accentColor = accentColor,
                borderColor = borderColor,
                onMusicVolumeChange = onMusicVolumeChange,
                onSfxVolumeChange = onSfxVolumeChange,
                onVoiceVolumeChange = onVoiceVolumeChange,
                onToggleTutorials = onToggleTutorials,
                onToggleVignette = onToggleVignette,
                onToggleHighContrast = onToggleHighContrast,
                onToggleLargeTouchTargets = onToggleLargeTouchTargets,
                onToggleOneHandedTargeting = onToggleOneHandedTargeting,
                onToggleScreenshakeDisabled = onToggleScreenshakeDisabled,
                onToggleFlashesDisabled = onToggleFlashesDisabled,
                onToggleHapticsDisabled = onToggleHapticsDisabled,
                onDismiss = { showSettings = false }
            )
        }

        if (fadeOutAlpha.value > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = fadeOutAlpha.value))
            )
        }
    }
}

@Composable
private fun TitleSettingsDialog(
    settings: SettingsUiState,
    accentColor: Color,
    borderColor: Color,
    onMusicVolumeChange: (Float) -> Unit,
    onSfxVolumeChange: (Float) -> Unit,
    onVoiceVolumeChange: (Float) -> Unit,
    onToggleTutorials: (Boolean) -> Unit,
    onToggleVignette: (Boolean) -> Unit,
    onToggleHighContrast: (Boolean) -> Unit = {},
    onToggleLargeTouchTargets: (Boolean) -> Unit = {},
    onToggleOneHandedTargeting: (Boolean) -> Unit = {},
    onToggleScreenshakeDisabled: (Boolean) -> Unit = {},
    onToggleFlashesDisabled: (Boolean) -> Unit = {},
    onToggleHapticsDisabled: (Boolean) -> Unit = {},
    onDismiss: () -> Unit
) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        androidx.compose.material3.Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 680.dp),
            shape = RoundedCornerShape(22.dp),
            color = TitlePanel,
            border = BorderStroke(1.dp, TitleMoonBorder)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, TitleCyan, TitleGold, Color.Transparent)
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "SYSTEM CONFIGURATION",
                                color = TitleCyan,
                                style = androidx.compose.material3.MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.9.sp
                                )
                            )
                            Text(
                                text = "Settings",
                                color = TitleCream,
                                style = androidx.compose.material3.MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                            )
                        }
                        Surface(
                            onClick = onDismiss,
                            shape = CircleShape,
                            color = Color(0xFF122034),
                            border = BorderStroke(1.dp, TitleMoonBorder),
                            modifier = Modifier
                                .size(38.dp)
                                .semantics { contentDescription = "Close" }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Close",
                                    tint = TitleText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                    ) {
                        SettingsTabContent(
                            settings = settings,
                            accentColor = TitleCyan,
                            borderColor = borderColor,
                            showSaveData = false,
                            onMusicVolumeChange = onMusicVolumeChange,
                            onSfxVolumeChange = onSfxVolumeChange,
                            onVoiceVolumeChange = onVoiceVolumeChange,
                            onToggleTutorials = onToggleTutorials,
                            onToggleVignette = onToggleVignette,
                            onToggleHighContrast = onToggleHighContrast,
                            onToggleLargeTouchTargets = onToggleLargeTouchTargets,
                            onToggleOneHandedTargeting = onToggleOneHandedTargeting,
                            onToggleScreenshakeDisabled = onToggleScreenshakeDisabled,
                            onToggleFlashesDisabled = onToggleFlashesDisabled,
                            onToggleHapticsDisabled = onToggleHapticsDisabled,
                            onQuickSave = {},
                            onSaveGame = {},
                            onLoadGame = {}
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun DebugScenarioDialog(
    onLaunch: (DebugScenario) -> Unit,
    onDismiss: () -> Unit,
    testSession: Boolean = true
) {
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<DebugScenarioCategory?>(null) }
    var selectedScenario by remember { mutableStateOf<DebugScenario?>(null) }

    val filtered = remember(query, category) {
        DebugTestRegistry.allScenarios.filter { scenario ->
            (category == null || scenario.category == category) &&
                (query.isBlank() || listOf(scenario.id, scenario.title, scenario.description, scenario.worldLabel)
                    .any { it.contains(query, ignoreCase = true) })
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Debug Scenarios", fontWeight = FontWeight.Black) },
        text = {
            val scenarioForReview = selectedScenario
            if (scenarioForReview != null) {
                val procedure = scenarioForReview.procedure
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.heightIn(max = 430.dp)
                ) {
                    item {
                        Text("Launching resets the scenario. Save to a test slot to keep a checkpoint; use Load Game to resume it.",
                            color = TitleMutedText, fontSize = 14.sp)
                        Text("Playtest scenarios use a separate collection of test saves.",
                            color = TitleCyan, fontSize = 14.sp)
                        Text(scenarioForReview.title, fontWeight = FontWeight.Bold, color = TitleText, fontSize = 16.sp)
                        Text(
                            "${scenarioForReview.category.label}  |  ${scenarioForReview.worldLabel}",
                            color = TitleCyan,
                            fontSize = 11.sp
                        )
                    }
                    if (procedure != null) {
                        item {
                            Text("Starting State", fontWeight = FontWeight.SemiBold, color = TitleCyan, fontSize = 13.sp)
                            Text(procedure.startingState, color = TitleMutedText, fontSize = 12.sp)
                        }
                        item {
                            Text("Steps", fontWeight = FontWeight.SemiBold, color = TitleCyan, fontSize = 13.sp)
                            procedure.steps.forEachIndexed { index, step ->
                                Text("${index + 1}. $step", color = TitleMutedText, fontSize = 12.sp)
                            }
                        }
                        item {
                            Text("Expected", fontWeight = FontWeight.SemiBold, color = TitleCyan, fontSize = 13.sp)
                            procedure.expected.forEachIndexed { index, exp ->
                                Text("• $exp", color = TitleMutedText, fontSize = 12.sp)
                            }
                        }
                        if (procedure.limitations.isNotBlank()) {
                            item {
                                Text("Limitations: ${procedure.limitations}", color = TitleMutedText.copy(alpha = 0.8f), fontSize = 11.sp)
                            }
                        }
                    } else {
                        item {
                            Text(scenarioForReview.description, color = TitleMutedText, fontSize = 13.sp)
                        }
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.heightIn(max = 430.dp)
                ) {
                    item {
                        Text("Launching replaces the current unsaved session.", color = TitleMutedText, fontSize = 13.sp)
                    }
                    item {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            label = { Text("Search world, quest, room, or system", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().maestroTag("scenario-search")
                        )
                    }
                    item {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        ) {
                            DebugScenarioCategory.entries.forEach { option ->
                                FilterChip(
                                    selected = category == option,
                                    onClick = { category = option.takeUnless { it == category } },
                                    label = { Text(option.label, fontSize = 11.sp, maxLines = 1) }
                                )
                            }
                        }
                    }
                    items(filtered, key = { it.id }) { scenario ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .maestroTag("scenario-${scenario.id}")
                                .clickable { selectedScenario = scenario }
                                .background(TitleCyan.copy(alpha = 0.07f), RoundedCornerShape(10.dp))
                                .padding(12.dp)
                        ) {
                            Text(scenario.title, fontWeight = FontWeight.Bold, color = TitleText)
                            Text(
                                "${scenario.category.label}  |  ${scenario.worldLabel}",
                                color = TitleCyan,
                                fontSize = 11.sp
                            )
                            Text(scenario.description, color = TitleMutedText, fontSize = 13.sp)
                        }
                    }
                    if (filtered.isEmpty()) {
                        item { Text("No matching scenarios.", color = TitleMutedText) }
                    }
                    item { HorizontalDivider(color = TitleCyan.copy(alpha = 0.2f)) }
                }
            }
        },
        confirmButton = {
            val scenarioForReview = selectedScenario
            if (scenarioForReview != null) {
                Button(
                    onClick = { onLaunch(scenarioForReview) },
                    modifier = Modifier.maestroTag("scenario-launch")
                ) {
                    Text("Launch / Reset")
                }
            }
        },
        dismissButton = {
            if (selectedScenario != null) {
                OutlinedButton(onClick = { selectedScenario = null }) { Text("Back") }
            } else {
                OutlinedButton(onClick = onDismiss) { Text("Close") }
            }
        },
        containerColor = TitlePanel,
        titleContentColor = TitleText,
        textContentColor = TitleMutedText
    )
}

@Composable
internal fun BurgfestDemoDialog(
    onLaunch: (com.example.starborn.feature.mainmenu.BurgQuestLaunch) -> Unit,
    onDismiss: () -> Unit
) {
    val scenarios = com.example.starborn.feature.mainmenu.DebugScenarioCatalog.burgfestScenarios

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Hold the Stars Sampler Showcase", fontWeight = FontWeight.Black, color = TitleGold, fontSize = 20.sp)
                Text(
                    "Fight alongside the crew, then unwind aboard their ship.",
                    color = TitleCyan,
                    fontSize = 12.sp
                )
            }
        },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(2.dp, TitleGold, RoundedCornerShape(14.dp))
                            .background(TitleGold.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        androidx.compose.material3.Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = TitleGold,
                            contentColor = Color.Black
                        ) {
                            Text(
                                "★ RECOMMENDED FOR FIRST-TIME PLAYERS",
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            "Hold the Stars Sampler",
                            fontWeight = FontWeight.Black,
                            color = TitleGold,
                            fontSize = 18.sp
                        )
                        Text(
                            "The complete 5–10 min experience: fight in tactical combat with the crew, unwind aboard the Astra, and explore ship activities.",
                            color = TitleText,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                        Text(
                            "Go at your own pace · Campaign saves stay safe",
                            color = TitleAmber,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Button(
                            onClick = { onLaunch(com.example.starborn.feature.mainmenu.BurgQuestLaunch.sampler()) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("demo-start-sampler")
                                .padding(top = 4.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TitleGold,
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 12.dp)
                        ) {
                            Text(
                                "Start the Hold the Stars sampler",
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
                item {
                    val storyScenario = scenarios.firstOrNull { it.id == "burgfest_story" }
                    if (storyScenario != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = TitleCyan.copy(alpha = 0.3f)
                            )
                            Text(
                                "Or start from the beginning",
                                fontWeight = FontWeight.SemiBold,
                                color = TitleCyan,
                                fontSize = 12.sp
                            )
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = TitleCyan.copy(alpha = 0.3f)
                            )
                        }
                    }
                }
                item {
                    val storyScenario = scenarios.firstOrNull { it.id == "burgfest_story" }
                    if (storyScenario != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, TitleCyan.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                .background(TitleCyan.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(storyScenario.title, fontWeight = FontWeight.Bold, color = TitleText, fontSize = 15.sp)
                            Text(
                                storyScenario.worldLabel,
                                color = TitleAmber,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(storyScenario.description, color = TitleMutedText, fontSize = 12.sp)
                            OutlinedButton(
                                onClick = { onLaunch(com.example.starborn.feature.mainmenu.BurgQuestLaunch(storyScenario)) },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = TitleCyan
                                ),
                                border = BorderStroke(1.dp, TitleCyan.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .testTag("demo-launch-" + storyScenario.id)
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                            ) {
                                Text("Start Story Preview", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Close") }
        },
        containerColor = TitlePanel,
        titleContentColor = TitleText,
        textContentColor = TitleMutedText
    )
}

@Composable
private fun TitleAstra25DLayer(
    bgAlpha: Float,
    bgPanY: Float,
    launching: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "title_astra_25d")
    val flightPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "astra_flight_phase"
    )
    val thrustFlicker by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 480, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "astra_thrust_flicker"
    )
    val sparkStream by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "astra_spark_stream"
    )
    val launchProgress = remember { Animatable(0f) }
    LaunchedEffect(launching, reducedMotion) {
        if (launching && !reducedMotion) {
            launchProgress.snapTo(0f)
            launchProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing)
            )
        } else {
            launchProgress.snapTo(0f)
        }
    }

    val density = LocalDensity.current
    BoxWithConstraints(modifier = modifier) {
        val screenW = maxWidth
        val screenH = maxHeight
        // Match the visual crop proportions of the 841x1870 backdrop so the Astra sits cleanly
        // in the sky pocket below the title wordmark and above the sunrise ridge on any aspect ratio.
        val shipSize = minOf(screenW * 0.56f, screenH * 0.30f, 300.dp)
        val shipBaseX = screenW * 0.58f - shipSize * 0.5f
        val shipBaseY = screenH * 0.335f - shipSize * 0.5f

        val lp = launchProgress.value
        val launchEase = lp * lp // Accelerating takeoff curve
        // Strictly integer harmonics over 0..2π so value and velocity match identically at the wrap seam.
        val hoverX = if (reducedMotion) 0f else cos(flightPhase) * with(density) { 4.5.dp.toPx() }
        val hoverY = if (reducedMotion) 0f else sin(flightPhase * 2f) * with(density) { 7.5.dp.toPx() }
        val parallaxY = if (reducedMotion) 0f else bgPanY * 1.55f
        val bankDeg = if (reducedMotion) 0f else sin(flightPhase * 2f + 0.55f) * 2.2f - 4.5f * launchEase
        val idleDepthScale = if (reducedMotion) 1f else 1f + 0.022f * sin(flightPhase)
        val totalScale = idleDepthScale * (1f - 0.48f * launchEase)

        val launchDx = with(density) { 175.dp.toPx() } * launchEase
        val launchDy = with(density) { -145.dp.toPx() } * launchEase

        val shipOriginX = with(density) { shipBaseX.toPx() } + hoverX + launchDx
        val shipOriginY = with(density) { shipBaseY.toPx() } + hoverY + parallaxY + launchDy
        val shipSizePx = with(density) { shipSize.toPx() }

        // 1. Isolated Astra starship sprite floating in 2.5D
        Image(
            painter = painterResource(id = R.drawable.title_astra_ship),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(shipSize)
                .graphicsLayer {
                    alpha = bgAlpha
                    translationX = shipOriginX
                    translationY = shipOriginY
                    scaleX = totalScale
                    scaleY = totalScale
                    rotationZ = bankDeg
                }
        )

        // 2. Twin cyan plasma thruster plumes + sweeping curved ion contrail erupting cleanly
        // from the rear-facing engine bells down-left into the valley mist.
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = bgAlpha }
        ) {
            // Live engine centers in full-screen coordinates (matching the transformed Astra box)
            val cx = shipOriginX + shipSizePx * 0.5f
            val cy = shipOriginY + shipSizePx * 0.5f
            val rad = (bankDeg * PI / 180.0).toFloat()
            val cR = cos(rad)
            val sR = sin(rad)
            fun nozzleWorld(nx: Float, ny: Float): Offset {
                val lx = (nx - 0.5f) * shipSizePx * totalScale
                val ly = (ny - 0.5f) * shipSizePx * totalScale
                return Offset(cx + lx * cR - ly * sR, cy + lx * sR + ly * cR)
            }

            val leftNozzle = nozzleWorld(0.185f, 0.684f)
            val rightNozzle = nozzleWorld(0.323f, 0.725f)
            val midNozzle = Offset((leftNozzle.x + rightNozzle.x) * 0.5f, (leftNozzle.y + rightNozzle.y) * 0.5f)

            // Exhaust unit direction (down-left along ship tail axis)
            val baseDirX = -0.785f
            val baseDirY = 0.620f
            val exDir = Offset(baseDirX * cR - baseDirY * sR, baseDirX * sR + baseDirY * cR)

            val flicker = if (reducedMotion) 0.5f else 0.5f + 0.5f * sin(thrustFlicker)
            val flareBoost = 1f + 1.35f * launchEase

            // Sweeping curved cyan ion contrail arcing from the twin nozzles down toward the left colony cliff
            val contrailEnd = Offset(size.width * 0.08f, size.height * 0.57f)
            val contrailCtrl = Offset(midNozzle.x - size.width * 0.34f, midNozzle.y + size.height * 0.16f)
            val contrailPath = Path().apply {
                moveTo(midNozzle.x, midNozzle.y)
                quadraticTo(contrailCtrl.x, contrailCtrl.y, contrailEnd.x, contrailEnd.y)
            }
            val trailAlpha = (0.52f + 0.12f * flicker) * (1f - 0.4f * launchEase)
            drawPath(
                path = contrailPath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        TitleCyan.copy(alpha = 0.52f * trailAlpha),
                        Color(0xFF42C8FF).copy(alpha = 0.24f * trailAlpha),
                        Color.Transparent
                    ),
                    start = midNozzle,
                    end = contrailEnd
                ),
                style = Stroke(width = (14.dp.toPx() * totalScale * flareBoost), cap = StrokeCap.Round)
            )
            drawPath(
                path = contrailPath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.78f * trailAlpha),
                        TitleCyan.copy(alpha = 0.48f * trailAlpha),
                        Color.Transparent
                    ),
                    start = midNozzle,
                    end = contrailEnd
                ),
                style = Stroke(width = (3.4.dp.toPx() * totalScale * flareBoost), cap = StrokeCap.Round)
            )

            // Twin flickering cyan plasma thruster plumes locked dead-center onto both engine bells
            val plumeLen = shipSizePx * (0.28f + 0.055f * flicker) * totalScale * flareBoost
            val outerWidth = shipSizePx * (0.072f + 0.012f * flicker) * totalScale * (1f + 0.35f * launchEase)
            val coreWidth = outerWidth * 0.42f
            listOf(leftNozzle, rightNozzle).forEach { nozzle ->
                val tip = nozzle + exDir * plumeLen
                val coreTip = nozzle + exDir * (plumeLen * 0.64f)
                val bloomR = outerWidth * 1.45f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.90f),
                            TitleCyan.copy(alpha = 0.62f),
                            Color.Transparent
                        ),
                        center = nozzle,
                        radius = bloomR.coerceAtLeast(1f)
                    ),
                    radius = bloomR,
                    center = nozzle
                )
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            TitleCyan.copy(alpha = 0.88f),
                            Color(0xFF28B5FF).copy(alpha = 0.44f),
                            Color.Transparent
                        ),
                        start = nozzle,
                        end = tip
                    ),
                    start = nozzle,
                    end = tip,
                    strokeWidth = outerWidth,
                    cap = StrokeCap.Round
                )
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.96f),
                            TitleCyan.copy(alpha = 0.68f),
                            Color.Transparent
                        ),
                        start = nozzle,
                        end = coreTip
                    ),
                    start = nozzle,
                    end = coreTip,
                    strokeWidth = coreWidth,
                    cap = StrokeCap.Round
                )
            }

            // Drifting cyan ion sparks peeling off the twin thrusters
            if (!reducedMotion) {
                val perp = Offset(-exDir.y, exDir.x)
                repeat(8) { i ->
                    val phase = (sparkStream + i * 0.125f) % 1f
                    val origin = if (i % 2 == 0) leftNozzle else rightNozzle
                    val lateral = sin(i * 1.9f + phase * (2f * PI.toFloat())) * shipSizePx * 0.032f * totalScale
                    val dist = phase * shipSizePx * (0.58f * totalScale * flareBoost)
                    val p = origin + exDir * dist + perp * lateral
                    val sAlpha = (1f - phase).coerceIn(0f, 1f) * 0.85f
                    val r = (2.4.dp.toPx() * (1f - phase * 0.55f) * totalScale).coerceAtLeast(1f)
                    drawCircle(
                        color = if (i % 3 == 0) Color.White.copy(alpha = sAlpha) else TitleCyan.copy(alpha = sAlpha),
                        radius = r,
                        center = p
                    )
                }
            }
        }
    }
}

@Composable
private fun StarbornTitleLogo(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "starborn_title_logo")
    val bobOffset by transition.animateFloat(
        initialValue = -5f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "starborn_title_logo_bob"
    )
    val logoScale by transition.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.015f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "starborn_title_logo_scale"
    )
    val shimmerSweep by transition.animateFloat(
        initialValue = -1.1f,
        targetValue = -1.1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 6400
                -1.1f at 0
                -1.1f at 900
                2.1f at 5000
                2.1f at 6400
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "starborn_title_logo_sweep"
    )

    Image(
        painter = painterResource(id = R.drawable.title_logo_hold_the_stars),
        contentDescription = "Hold the Stars",
        contentScale = ContentScale.Fit,
        modifier = modifier
            .graphicsLayer {
                translationY = bobOffset
                scaleX = logoScale
                scaleY = logoScale
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .drawWithContent {
                drawContent()
                val x = size.width * shimmerSweep
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.18f),
                            TitleCyan.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        start = Offset(x - size.width * 0.28f, 0f),
                        end = Offset(x + size.width * 0.12f, size.height)
                    ),
                    blendMode = BlendMode.SrcAtop
                )
            }
    )
}

private fun formatRelativeSaveAge(savedAtMillis: Long?): String {
    if (savedAtMillis == null || savedAtMillis <= 0L) return ""
    val diffMs = (System.currentTimeMillis() - savedAtMillis).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    val hours = diffMs / 3_600_000L
    val days = diffMs / 86_400_000L
    return when {
        mins < 1L -> "Just now"
        mins < 60L -> "${mins}m ago"
        hours < 24L -> "${hours}h ago"
        days == 1L -> "Yesterday"
        days < 7L -> "${days}d ago"
        else -> java.text.SimpleDateFormat("MMM d", java.util.Locale.getDefault()).format(java.util.Date(savedAtMillis))
    }
}

@Composable
private fun TitleContinueResumeCard(
    summary: com.example.starborn.feature.mainmenu.SaveSlotSummary,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val cardScale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "continue_card_scale"
    )
    val slotLabel = when {
        summary.isAutosave -> "AUTOSAVE"
        summary.isQuickSave -> "QUICKSAVE"
        else -> "SLOT ${summary.slot}"
    }
    val slotTint = when {
        summary.isAutosave -> TitleCyan
        summary.isQuickSave -> TitleGold
        else -> Color(0xFFC4B5FD)
    }
    val ageLabel = remember(summary.savedAtMillis) { formatRelativeSaveAge(summary.savedAtMillis) }
    val shape = RoundedCornerShape(17.dp)

    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = shape,
        color = Color(0xEB0C1524),
        border = BorderStroke(1.25.dp, TitleGold.copy(alpha = 0.74f)),
        shadowElevation = 10.dp,
        modifier = modifier
            .fillMaxWidth()
            .maestroTag("title-continue")
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            TitleGold.copy(alpha = 0.16f),
                            Color.Transparent,
                            TitleCyan.copy(alpha = 0.10f)
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Continue",
                        color = TitleCream,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.15.sp
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = slotTint.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, slotTint.copy(alpha = 0.48f))
                    ) {
                        Text(
                            text = slotLabel,
                            color = slotTint,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (ageLabel.isNotBlank()) {
                        Text(
                            text = ageLabel,
                            color = TitleGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "›",
                        color = TitleGold,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            HorizontalDivider(color = TitleCream.copy(alpha = 0.10f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = summary.title,
                        color = TitleText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (summary.subtitle.isNotBlank()) {
                        Text(
                            text = summary.subtitle,
                            color = TitleMutedText,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (summary.partyPortraits.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy((-6).dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        summary.partyPortraits.take(4).forEach { portrait ->
                            Image(
                                painter = rememberAssetPainter(portrait, painterResource(R.drawable.inventory_icon)),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                alignment = Alignment.BottomCenter,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StarbornTitleButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean,
    primary: Boolean = false,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val buttonScale by animateFloatAsState(
        targetValue = if (isPressed) 0.965f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "btn_scale"
    )

    val buttonModifier = modifier
        .maestroTag(when (text) {
            "New Game", "New Game+" -> "title-new-game"
            "Playtest Scenarios" -> "title-scenarios"
            "Load Game" -> "title-load-game"
            else -> "title-${text.lowercase().replace(' ', '-')}"
        })
        .fillMaxWidth()
        .height(
            when {
                primary -> 56.dp
                compact -> 48.dp
                else -> 54.dp
            }
        )
        .graphicsLayer {
            scaleX = buttonScale
            scaleY = buttonScale
        }

    if (primary) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            interactionSource = interactionSource,
            shape = RoundedCornerShape(15.dp),
            color = TitleGold,
            border = BorderStroke(1.dp, TitleCream.copy(alpha = 0.55f)),
            shadowElevation = 10.dp,
            modifier = buttonModifier
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFFF7D488), TitleGoldDeep)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = text,
                    color = Color(0xFF191206),
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                    letterSpacing = 0.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    } else {
        Surface(
            onClick = onClick,
            enabled = enabled,
            interactionSource = interactionSource,
            shape = RoundedCornerShape(14.dp),
            color = TitleGlass,
            border = BorderStroke(1.dp, TitleMoonBorder),
            modifier = buttonModifier
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                TitleCyan.copy(alpha = 0.08f),
                                Color.Transparent,
                                TitleGold.copy(alpha = 0.06f)
                            )
                        )
                    )
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = text,
                    color = TitleText,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (compact) 14.5.sp else 16.sp,
                    letterSpacing = 0.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private data class TitleStar(
    val relX: Float,
    val relY: Float,
    val radius: Float,
    val baseAlpha: Float,
    val r: Float,
    val g: Float,
    val b: Float
)

@Composable
private fun TitleCosmicStarfield(
    modifier: Modifier = Modifier,
    alpha: Float
) {
    if (alpha <= 0.001f) return

    val stars = remember {
        val rnd = java.util.Random(42L)
        List(120) {
            val rx = rnd.nextFloat()
            val ry = rnd.nextFloat()
            val size = if (rnd.nextFloat() > 0.82f) 2.2f else 1.2f
            val brightness = 0.35f + rnd.nextFloat() * 0.65f
            TitleStar(
                relX = rx,
                relY = ry,
                radius = size,
                baseAlpha = brightness,
                r = (0.65f + rnd.nextFloat() * 0.35f).coerceIn(0f, 1f),
                g = (0.85f + rnd.nextFloat() * 0.15f).coerceIn(0f, 1f),
                b = 1.0f
            )
        }
    }

    val twinkleTransition = rememberInfiniteTransition(label = "title_star_twinkle")
    val twinklePulse by twinkleTransition.animateFloat(
        initialValue = 0.82f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(3800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "twinkle_pulse"
    )

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { this.alpha = alpha }
    ) {
        val cx = size.width / 2f
        val cy = size.height * 0.22f // Centers behind the Starborn title logo

        // 1. Cosmic radial nebula glow (outer teal -> mid cyan -> inner bright core)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF008CDC).copy(alpha = 0.40f),
                    Color(0xFF0B3A5A).copy(alpha = 0.22f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = size.width * 0.65f
            ),
            center = Offset(cx, cy),
            radius = size.width * 0.65f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF1EC8FF).copy(alpha = 0.45f),
                    Color(0xFF008CDC).copy(alpha = 0.20f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = size.width * 0.35f
            ),
            center = Offset(cx, cy),
            radius = size.width * 0.35f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFA0F0FF).copy(alpha = 0.50f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = size.width * 0.15f
            ),
            center = Offset(cx, cy),
            radius = size.width * 0.15f
        )

        // 2. Anamorphic horizontal streak through the central star
        val streakWidth = size.width * 0.88f
        val streakHeight = 5.dp.toPx()
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF78DCFF).copy(alpha = 0.65f),
                    Color(0xFF1EC8FF).copy(alpha = 0.25f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = streakWidth / 2f
            ),
            topLeft = Offset(cx - streakWidth / 2f, cy - streakHeight / 2f),
            size = androidx.compose.ui.geometry.Size(streakWidth, streakHeight)
        )

        // 3. Deterministic cosmic starfield
        for (star in stars) {
            val sx = star.relX * size.width
            val sy = star.relY * size.height
            val dist = kotlin.math.hypot(sx - cx, (sy - cy) * 1.5f)
            val centerSuppression = if (dist < 140f) 0.35f else 1f
            val starAlpha = (star.baseAlpha * centerSuppression * twinklePulse).coerceIn(0f, 1f)

            drawCircle(
                color = Color(
                    red = star.r,
                    green = star.g,
                    blue = star.b,
                    alpha = starAlpha
                ),
                radius = star.radius,
                center = Offset(sx, sy)
            )
        }
    }
}

@Composable
private fun CinematicScreeningDialog(
    entries: List<ScreeningRoomEntry>,
    showDebugHud: Boolean,
    onToggleDebugHud: (Boolean) -> Unit,
    onPlayScenes: (List<CinematicScene>) -> Unit,
    onDismiss: () -> Unit
) {
    val grouped = remember(entries) { entries.groupBy { it.worldLabel } }
    val world1Reel = remember(entries) {
        entries.filter { it.worldLabel.startsWith("World 1") && it.scene.id != "new_game_fade_in" }
            .map { it.scene }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TitlePanel,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Cinematic Screening Room",
                    color = TitleGold,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Review HUD (step / time / cues)",
                        color = TitleMutedText,
                        fontSize = 12.sp
                    )
                    Switch(
                        checked = showDebugHud,
                        onCheckedChange = onToggleDebugHud,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = TitlePanel,
                            checkedTrackColor = TitleCyan
                        )
                    )
                }
                if (world1Reel.isNotEmpty()) {
                    Button(
                        onClick = { onPlayScenes(world1Reel) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TitleCyan.copy(alpha = 0.2f),
                            contentColor = TitleCyan
                        ),
                        border = BorderStroke(1.dp, TitleCyan.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Play World 1 Reel (${world1Reel.size} scenes)",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                grouped.forEach { (worldLabel, worldEntries) ->
                    Text(
                        worldLabel.uppercase(java.util.Locale.US),
                        color = TitleCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    worldEntries.forEach { entry ->
                        Surface(
                            color = Color.White.copy(alpha = 0.05f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPlayScenes(listOf(entry.scene)) }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    entry.scene.title ?: entry.scene.id,
                                    color = TitleText,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    String.format(
                                        java.util.Locale.US,
                                        "%s · %d beats · %d imgs · %.1fs",
                                        entry.scene.id,
                                        entry.scene.steps.size,
                                        entry.imageCount,
                                        entry.durationSeconds
                                    ),
                                    color = TitleMutedText.copy(alpha = 0.78f),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = TitleGold)
            }
        }
    )
}

@Composable
private fun ArcadeDebugLauncherDialog(
    onLaunchCabinet: (String) -> Unit,
    onLaunchPrizeDispenser: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val cabinets = remember { com.example.starborn.feature.exploration.presentation.AstraCatalog.arcades }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TitlePanel,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Arcade Debug Launcher",
                    color = TitleGold,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                Text(
                    "Test any restored cabinet or redeem tokens at the Prize Dispenser.",
                    color = TitleMutedText,
                    fontSize = 12.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onLaunchPrizeDispenser != null) {
                    Button(
                        onClick = onLaunchPrizeDispenser,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TitleGold.copy(alpha = 0.20f),
                            contentColor = TitleGold
                        ),
                        border = BorderStroke(1.dp, TitleGold.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Prize Dispenser (+25 Test Tokens)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
                cabinets.forEachIndexed { index, cabinet ->
                    Surface(
                        color = Color.White.copy(alpha = 0.05f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, TitleCyan.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onLaunchCabinet(cabinet.id) }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                "0${index + 1}. ${cabinet.title}",
                                color = TitleText,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Text(
                                cabinet.worldHint,
                                color = TitleMutedText.copy(alpha = 0.78f),
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = TitleGold)
            }
        }
    )
}
