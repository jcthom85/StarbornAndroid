package com.example.starborn.feature.combat.ui

import com.example.starborn.domain.combat.SkillEconomy
import com.example.starborn.navigation.ReportScreenAwake
import com.example.starborn.ui.vfx.AndroidRoomEnvironmentalEffects
import com.example.starborn.ui.vfx.rememberEnvironmentalSettings

import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.starborn.ui.haptics.Haptics
import com.example.starborn.ui.haptics.HapticType
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Composable
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.lerp
import kotlin.math.roundToInt
import kotlin.math.sin
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.navigation.NavController
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Whatshot
import com.example.starborn.domain.combat.CombatOutcome
import com.example.starborn.domain.combat.CombatLogEntry
import com.example.starborn.domain.combat.CombatState
import com.example.starborn.domain.combat.ActiveBuff
import com.example.starborn.domain.combat.StatusEffect
import com.example.starborn.domain.leveling.LevelUpSummary
import com.example.starborn.domain.model.Enemy
import com.example.starborn.domain.model.Player
import com.example.starborn.domain.model.Skill
import com.example.starborn.data.local.Theme
import com.example.starborn.feature.combat.viewmodel.AttackLungeStyle
import com.example.starborn.domain.combat.WardenLockOn
import com.example.starborn.ui.combat.WardenSignal
import com.example.starborn.feature.combat.viewmodel.CombatBannerAccent
import com.example.starborn.feature.combat.viewmodel.CombatBannerImportance
import com.example.starborn.feature.combat.viewmodel.CombatBannerIcon
import com.example.starborn.feature.combat.viewmodel.CombatBannerMessage
import com.example.starborn.feature.combat.viewmodel.CombatViewModel
import com.example.starborn.feature.combat.viewmodel.CombatController.TimedPromptState
import com.example.starborn.feature.combat.viewmodel.CombatTutorialState
import com.example.starborn.feature.combat.viewmodel.CombatTutorialStep
import com.example.starborn.feature.combat.viewmodel.CombatFxEvent
import com.example.starborn.feature.combat.ui.animations.CombatSide
import com.example.starborn.feature.combat.ui.animations.LungeAxis
import com.example.starborn.feature.combat.viewmodel.TargetRequirement
import com.example.starborn.feature.combat.ui.components.*
import com.example.starborn.feature.combat.presentation.encounterPhase
import com.example.starborn.feature.combat.presentation.enemyCharges
import com.example.starborn.feature.combat.presentation.combatDefeatPresentation
import com.example.starborn.feature.combat.presentation.IncomingThreatUi
import com.example.starborn.feature.combat.presentation.resolveIncomingThreats
import com.example.starborn.feature.combat.viewmodel.CombatController
import com.example.starborn.domain.cinematic.CinematicPlaybackState
import com.example.starborn.domain.cinematic.CinematicStepType
import com.example.starborn.feature.exploration.ui.menu.FieldMenuDesign
import com.example.starborn.feature.exploration.ui.CinematicOverlayHost
import com.example.starborn.feature.exploration.ui.CombatTransitionOverlay
import com.example.starborn.feature.exploration.ui.TransitionMode
import com.example.starborn.feature.exploration.viewmodel.CinematicStepUi
import com.example.starborn.feature.exploration.viewmodel.CinematicUiState
import com.example.starborn.ui.dialogs.SkillsDialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.starborn.R
import com.example.starborn.domain.audio.AudioCuePlayer
import com.example.starborn.domain.inventory.InventoryEntry
import com.example.starborn.navigation.CombatResultPayload
import com.example.starborn.ui.background.rememberAssetPainter
import com.example.starborn.ui.background.rememberRoomBackgroundPainter
import com.example.starborn.ui.vfx.WeatherOverlay
import com.example.starborn.ui.vfx.GlowProgressBar
import com.example.starborn.ui.theme.themeColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import kotlin.random.Random
import kotlin.math.sin
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min

private const val STATUS_SOURCE_PREFIX = "status_"
private const val ATTACK_FX_DURATION_MS = 500L
private const val COMBAT_NOTICE_MS = 2_350L

internal val CombatNameFont = FontFamily(
    Font(R.font.orbitron_medium, weight = FontWeight.Medium)
)
private val TargetRippleColor = Color(0xFF3FE4FF)



private fun CinematicPlaybackState.toUiState(): CinematicUiState {
    val steps = scene.steps
    if (steps.isEmpty()) {
        return CinematicUiState(
            sceneId = scene.id,
            title = scene.title,
            backdrop = scene.backdrop,
            presentation = scene.presentation,
            ambientCue = scene.ambientCue,
            skippable = scene.skippable,
            fadeOnExit = scene.fadeOnExit,
            preloadImages = scene.steps.mapNotNull { it.imagePath }.distinct(),
            stepIndex = 0,
            stepCount = 0,
            step = CinematicStepUi(
                type = CinematicStepType.NARRATION,
                speaker = null,
                text = ""
            )
        )
    }
    val safeIndex = stepIndex.coerceIn(0, steps.lastIndex)
    val step = steps[safeIndex]
    return CinematicUiState(
        sceneId = scene.id,
        title = scene.title,
        backdrop = scene.backdrop,
        presentation = scene.presentation,
        ambientCue = scene.ambientCue,
        skippable = scene.skippable,
        fadeOnExit = scene.fadeOnExit,
        preloadImages = scene.steps.mapNotNull { it.imagePath }.distinct(),
        stepIndex = safeIndex,
        stepCount = steps.size,
        step = CinematicStepUi(
            type = step.type,
            speaker = step.speaker,
            text = step.text,
            portrait = step.portrait,
            durationSeconds = step.durationSeconds,
            imagePath = step.imagePath,
            cameraMotion = step.cameraMotion,
            cameraStartScale = step.cameraStartScale,
            cameraEndScale = step.cameraEndScale,
            cameraStartX = step.cameraStartX,
            cameraEndX = step.cameraEndX,
            cameraStartY = step.cameraStartY,
            cameraEndY = step.cameraEndY,
            transition = step.transition,
            audioCue = step.audioCue,
            voiceCue = step.voiceCue,
            musicCue = step.musicCue,
            fadeOutSeconds = step.fadeOutSeconds,
            captionStyle = step.captionStyle,
            advanceMode = step.advanceMode,
            vfx = step.vfx,
            interaction = step.interaction
        )
    )
}



private val HUD_BAR_WIDTH = 156.dp

@Composable
fun CombatScreen(
    navController: NavController,
    viewModel: CombatViewModel,
    audioCuePlayer: AudioCuePlayer,
    suppressFlashes: Boolean,
    suppressScreenshake: Boolean,
    highContrastMode: Boolean,
    largeTouchTargets: Boolean,
    showCombatActionText: Boolean,
    cinematicState: StateFlow<CinematicPlaybackState?>? = null,
    onAdvanceCinematic: (() -> Unit)? = null,
    onSkipCinematic: (() -> Unit)? = null,
    overlayPaused: Boolean = false,
    demoMode: Boolean = false,
    onDemoRootBack: (() -> Unit)? = null,
    musicVolume: Float = 1f,
    sfxVolume: Float = 1f,
    voiceVolume: Float = 1f,
    disableHaptics: Boolean = false,
    onMusicVolumeChange: (Float) -> Unit = {},
    onSfxVolumeChange: (Float) -> Unit = {},
    onVoiceVolumeChange: (Float) -> Unit = {},
    onToggleScreenshakeDisabled: (Boolean) -> Unit = {},
    onToggleFlashesDisabled: (Boolean) -> Unit = {},
    onToggleHapticsDisabled: (Boolean) -> Unit = {},
    onToggleLargeTouchTargets: (Boolean) -> Unit = {},
    oneHandedTargeting: Boolean = false,
    onToggleOneHandedTargeting: (Boolean) -> Unit = {},
    onToggleHighContrast: (Boolean) -> Unit = {},
    showPlaytestControls: Boolean = com.example.starborn.BuildConfig.DEBUG ||
        com.example.starborn.BuildConfig.IS_PLAYTEST_BUILD || com.example.starborn.BuildConfig.ENABLE_SCENARIO_MENU
) {
    var showCombatPause by remember { mutableStateOf(false) }
    var showRetreatConfirm by remember { mutableStateOf(false) }
    var retreatConfirmFromPause by remember { mutableStateOf(false) }
    var conditionPreview by remember(viewModel) { mutableStateOf<ConditionArtPreview?>(null) }
    var conditionPreviewAutoCycle by remember(viewModel) { mutableStateOf(false) }
    var inspectedCrewEffects by remember(viewModel) { mutableStateOf<String?>(null) }
    CombatLifecyclePause(
        overlayPaused || showCombatPause || showRetreatConfirm || inspectedCrewEffects != null || conditionPreview != null,
        viewModel::setBackgroundPaused
    )
    LaunchedEffect(showCombatPause) {
        viewModel.setPauseMuffle(showCombatPause)
    }
    val systemReducedMotion by com.example.starborn.ui.accessibility.rememberSystemReducedMotion()
    if (!systemReducedMotion) com.example.starborn.ui.background.PrefetchAssetImages(projectileArtPaths)
    val effectiveSuppressFlashes = suppressFlashes || systemReducedMotion
    val effectiveSuppressScreenshake = suppressScreenshake || systemReducedMotion
    val persistedEnvironmentSettings=rememberEnvironmentalSettings()
    androidx.compose.runtime.SideEffect { viewModel.runtime.autoBrace = persistedEnvironmentSettings.autoBrace }
    val environmentSettings=persistedEnvironmentSettings.copy(disableFlashes=effectiveSuppressFlashes || persistedEnvironmentSettings.disableFlashes,disableScreenshake=effectiveSuppressScreenshake || persistedEnvironmentSettings.disableScreenshake,highContrastMode=highContrastMode || persistedEnvironmentSettings.highContrastMode)
    val environmentSession by viewModel.environmentalSession.collectAsStateWithLifecycle()
    val playerParty = remember(viewModel) { viewModel.playerParty.toList() }
    val enemies = viewModel.enemies
    val enemyCombatantIds = viewModel.enemyCombatantIds
    val combatState by viewModel.state.collectAsState(initial = viewModel.combatState)
    BackHandler(enabled = true) {
        if (combatState?.outcome != null) return@BackHandler
        if (conditionPreview != null) {
            conditionPreview = null
        } else if (inspectedCrewEffects != null) {
            inspectedCrewEffects = null
        } else if (demoMode && onDemoRootBack != null) {
            onDemoRootBack.invoke()
        } else {
            showCombatPause = !showCombatPause
        }
    }
    inspectedCrewEffects?.takeIf { combatState?.outcome == null }?.let { actorId ->
        combatState?.combatants?.get(actorId)?.let { actor ->
            StatusDetailsDialog(
                name = actor.combatant.name,
                entries = statusChipsFor(actor.statusEffects, actor.buffs),
                portraitPath = playerParty.firstOrNull { it.id == actorId }?.miniIconPath,
                accent = FieldMenuDesign.signatureColor(actorId),
                highContrastMode = highContrastMode,
                onDismiss = { inspectedCrewEffects = null }
            )
        }
    }

    val inventoryEntries by viewModel.inventory.collectAsStateWithLifecycle()
    val battleUsableItems = remember(inventoryEntries) {
        inventoryEntries.filter { it.isBattleUsableItem() }
    }
    val inspectedEnemyId by viewModel.inspectedEnemyId.collectAsStateWithLifecycle()
    DisposableEffect(viewModel) { onDispose { viewModel.dismissEnemyInspection() } }
    val atbMeters by viewModel.atbMeters.collectAsStateWithLifecycle()
    val lungeActorId by viewModel.lungeActorId.collectAsStateWithLifecycle(null)
    val lungeActorInProgress by viewModel.lungeActorInProgress.collectAsStateWithLifecycle()
    val lungeToken by viewModel.lungeToken.collectAsStateWithLifecycle(0L)
    val lungeStyle by viewModel.lungeStyle.collectAsStateWithLifecycle(AttackLungeStyle.MELEE)
    val missLungeActorId by viewModel.missLungeActorId.collectAsStateWithLifecycle(null)
    val missLungeToken by viewModel.missLungeToken.collectAsStateWithLifecycle(0L)
    val timedPromptState by viewModel.timedPrompt.collectAsStateWithLifecycle()
    val combatTutorial by viewModel.combatTutorial.collectAsStateWithLifecycle()
    val buildHint by viewModel.buildHint.collectAsStateWithLifecycle()
    val awaitingActionId by viewModel.awaitingAction.collectAsStateWithLifecycle()
    val combatBanner by viewModel.combatBanner.collectAsStateWithLifecycle()
    var resolutionBanner by remember(viewModel) { mutableStateOf<CombatBannerMessage?>(null) }
    LaunchedEffect(combatBanner?.id) {
        combatBanner?.takeIf { it.isResolution }?.let { resolutionBanner = it }
    }
    LaunchedEffect(resolutionBanner?.id) {
        if (resolutionBanner != null) {
            delay(COMBAT_NOTICE_MS)
            resolutionBanner = null
        }
    }
    val isOpMode by viewModel.isOpMode.collectAsStateWithLifecycle()
        val cinematicPlayback = cinematicState
        ?.collectAsStateWithLifecycle(initialValue = null)
        ?.value
    
    // Transition State
    var exitTransitionVisible by remember { mutableStateOf(true) }
    var isExiting by remember { mutableStateOf(false) }
    var defeatReady by remember(viewModel) { mutableStateOf(false) }

    val damageFx = remember { mutableStateListOf<DamageFxUi>() }
    val healFx = remember { mutableStateListOf<HealFxUi>() }
    val statusFx = remember { mutableStateListOf<StatusFxUi>() }
    val knockoutFx = remember { mutableStateListOf<KnockoutFxUi>() }
    val supportFx = remember { mutableStateListOf<SupportFxUi>() }
    val telegraphFx = remember { mutableStateListOf<TelegraphFxUi>() }
    val attackHitFx = remember { mutableStateListOf<AttackHitFxUi>() }
    val stageProjectiles = remember { mutableStateListOf<StageProjectileFxUi>() }
    val actorCenters = remember { mutableStateMapOf<String, Offset>() }
    var stageOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    val shieldBreakFx = remember { mutableStateListOf<ShieldBreakFxUi>() }
    var activeMaxCutIn by remember { mutableStateOf<MaxOverchargeCutInUi?>(null) }

    val pendingEnemyKnockouts by viewModel.runtime.pendingEnemyKnockouts.collectAsStateWithLifecycle()
    var lastPlayerActionStyle by remember { mutableStateOf<AttackFxStyle?>(null) }
    var showRetreatOverlay by remember { mutableStateOf(false) }
    var pendingOutcome by remember { mutableStateOf<CombatOutcome?>(null) }
    var pendingVictoryPayload by remember { mutableStateOf<CombatResultPayload?>(null) }
    var victoryDialogStage by remember { mutableStateOf<VictoryDialogStage?>(null) }
    val selectedEnemyIds by viewModel.selectedEnemies.collectAsStateWithLifecycle()
    var pendingTargetRequest by remember { mutableStateOf<PendingTargetRequest?>(null) }
    var targetCursorId by remember { mutableStateOf<String?>(null) }
    var pendingInstruction by remember { mutableStateOf<String?>(null) }
    val density = LocalDensity.current
    val context = LocalContext.current
    val shakeOffset = remember { Animatable(Offset.Zero, Offset.VectorConverter) }

    val playerIdSet = remember(playerParty) {
        playerParty.map { it.id.lowercase(Locale.getDefault()) }.toSet()
    }
    val turnActorId = combatState?.activeCombatant?.combatant?.id
    val activeId = awaitingActionId

    val outcome = combatState?.outcome
    ReportScreenAwake(!overlayPaused && !showCombatPause && (cinematicPlayback != null || outcome == null))
    if (outcome != null && pendingOutcome == null && !isExiting) {
        pendingOutcome = outcome
    }

    var hitStopActive by remember { mutableStateOf(false) }
    val currentCombatState by rememberUpdatedState(combatState)
    val currentTurnActorId by rememberUpdatedState(turnActorId)
    LaunchedEffect(Unit) {
        launch {
            viewModel.fxEvents.collect { event ->
                when (event) {
                    is CombatFxEvent.Impact -> {
                        launch {
                            delay(85L)
                            when {
                                event.isGuardBreak -> Haptics.shieldShatter(context)
                                event.critical || event.isBrokenBonus -> Haptics.heavyImpact(context, intensity = 1.0f)
                                event.isWeakness -> Haptics.heavyImpact(context, intensity = 0.80f)
                                event.amount > 0 -> Haptics.lightImpact(context, intensity = 0.72f)
                                else -> Haptics.microTick(context, scale = 0.35f)
                            }
                            if (event.critical || event.isGuardBreak || event.targetDefeated) {
                                hitStopActive = true
                                delay(if (event.isGuardBreak) 70L else 54L)
                                hitStopActive = false
                            }
                        }
                        val fx = DamageFxUi(
                            id = UUID.randomUUID().toString(),
                            targetId = event.targetId,
                            amount = event.amount,
                            element = event.element,
                            critical = event.critical,
                            isWeakness = event.isWeakness,
                            isBrokenBonus = event.isBrokenBonus,
                            isGuardBreak = event.isGuardBreak,
                            usedCrewOpening = event.usedCrewOpening,
                            isVantage = event.isVantage,
                            isResisted = event.isResisted,
                            isImmune = event.isImmune,
                            braceDamagePrevented = event.braceDamagePrevented,
                            guardDamagePrevented = event.guardDamagePrevented,
                            linkDamagePrevented = event.linkDamagePrevented,
                            isTripleBurst = event.isTripleBurst
                        )
                        damageFx += fx
                        launch {
                            delay(if (fx.isGuardBreak) 1800L else 720L)
                            damageFx.remove(fx)
                        }
                        if (event.showAttackFx) {
                            val resolvedStyle = resolveAttackStyle(
                                sourceId = event.sourceId,
                                combatState = currentCombatState,
                                playerIdSet = playerIdSet,
                                skillId = event.skillId,
                                element = event.element
                            )
                            val style = resolvedStyle
                                ?: lastPlayerActionStyle?.takeIf { event.sourceId.isBlank() && event.targetId in enemyCombatantIds }
                            if (style != null) {
                                val hitFx = AttackHitFxUi(
                                    id = UUID.randomUUID().toString(),
                                    targetId = event.targetId,
                                    style = style,
                                    critical = event.critical
                                )
                                attackHitFx += hitFx
                                launch {
                                    delay(attackFxDurationFor(style) + 60L)
                                    attackHitFx.remove(hitFx)
                                }
                                if (!systemReducedMotion && style.trailPath() != null) {
                                    val normalizedSrc = normalizeAttackSourceId(event.sourceId)
                                    val srcRoot = actorCenters[event.sourceId] ?: actorCenters[normalizedSrc]
                                    val dstRoot = actorCenters[event.targetId]
                                    if (srcRoot != null && dstRoot != null) {
                                        val proj = StageProjectileFxUi(
                                            id = UUID.randomUUID().toString(),
                                            from = srcRoot - stageOriginInRoot,
                                            to = dstRoot - stageOriginInRoot,
                                            style = style,
                                            critical = event.critical
                                        )
                                        stageProjectiles += proj
                                        launch {
                                            delay(280L)
                                            stageProjectiles.remove(proj)
                                        }
                                    }
                                }
                            }
                        }
                        val defendedHit = event.guardDamagePrevented > 0 || event.braceDamagePrevented > 0
                        val allowShake = !defendedHit && (event.critical || event.isGuardBreak || event.isBrokenBonus ||
                            (event.isWeakness && event.amount > 0) ||
                            (event.targetId in playerIdSet && event.amount >= 28))
                        if (!effectiveSuppressScreenshake && allowShake) {
                            launch {
                                delay(85L)
                                val baseShakeDp = when {
                                    event.isGuardBreak -> 13.dp
                                    event.critical -> 9.5.dp
                                    else -> 5.5.dp
                                }
                                val amplitude = with(density) { baseShakeDp.toPx() }
                                val signX = if (Random.nextBoolean()) 1f else -1f
                                val signY = if (Random.nextBoolean()) 1f else -1f
                                shakeOffset.stop()
                                shakeOffset.snapTo(Offset(amplitude * signX, amplitude * 0.48f * signY))
                                shakeOffset.animateTo(Offset(-amplitude * 0.68f * signX, -amplitude * 0.32f * signY), tween(38, easing = LinearEasing))
                                shakeOffset.animateTo(Offset(amplitude * 0.40f * signX, amplitude * 0.18f * signY), tween(38, easing = LinearEasing))
                                shakeOffset.animateTo(Offset(-amplitude * 0.18f * signX, 0f), tween(36, easing = LinearEasing))
                                shakeOffset.animateTo(Offset.Zero, tween(48, easing = FastOutSlowInEasing))
                            }
                        }
                    }
                is CombatFxEvent.TurnQueued -> {
                    if (event.actorId in playerIdSet) {
                        val normalized = normalizeAttackSourceId(event.actorId)
                        lastPlayerActionStyle = attackFxStyleFor(normalized)
                            ?: attackFxStyleForName(normalized)
                    }
                }
                is CombatFxEvent.Heal -> {
                    val fx = HealFxUi(
                        id = UUID.randomUUID().toString(),
                        targetId = event.targetId,
                        amount = event.amount
                    )
                    healFx += fx
                    launch {
                        delay(720)
                        healFx.remove(fx)
                    }
                }
                is CombatFxEvent.StatusApplied -> {
                    if (currentCombatState?.combatants?.get(event.targetId)?.isAlive == false) return@collect
                    val fx = StatusFxUi(
                        id = UUID.randomUUID().toString(),
                        targetId = event.targetId,
                        statusId = event.statusId,
                        stacks = event.stacks,
                        displayLabel = event.displayLabel,
                        smokeGuard = event.smokeGuard
                    )
                    statusFx += fx
                    launch {
                        delay(880)
                        statusFx.remove(fx)
                    }
                }

                is CombatFxEvent.Knockout -> {
                    statusFx.removeAll { it.targetId == event.targetId }
                    val theme = com.example.starborn.shared.combat.bossDeathThemeFor(
                        enemyId = event.enemyId,
                        element = event.element,
                        tags = event.tags
                    )
                    val isBoss = event.tier.equals("boss", ignoreCase = true)
                    val isMiniboss = event.tier.equals("miniboss", ignoreCase = true)
                    val fx = KnockoutFxUi(
                        id = UUID.randomUUID().toString(),
                        targetId = event.targetId,
                        tier = event.tier,
                        theme = theme,
                        durationMs = event.durationMs
                    )
                    knockoutFx += fx
                    if (isBoss) {
                        Haptics.pulse(context, HapticType.ALERT)
                        launch {
                            delay(340L); Haptics.pulse(context, HapticType.TICK)
                            delay(340L); Haptics.pulse(context, HapticType.TICK)
                            delay(420L); Haptics.pulse(context, HapticType.ALERT)
                            delay(360L); Haptics.pulse(context, HapticType.SUCCESS)
                        }
                    } else if (isMiniboss) {
                        Haptics.pulse(context, HapticType.ALERT)
                        launch {
                            delay(420L); Haptics.pulse(context, HapticType.SUCCESS)
                        }
                    } else {
                        Haptics.pulse(context, HapticType.SUCCESS)
                    }
                    launch {
                        delay(event.durationMs)
                        knockoutFx.remove(fx)
                    }
                }
                is CombatFxEvent.CombatOutcomeFx -> {
                    if (event.outcome == CombatFxEvent.CombatOutcomeFx.OutcomeType.RETREAT) {
                        showRetreatOverlay = true
                    }
                }
                is CombatFxEvent.SupportCue -> {
                    Haptics.confirmRise(context)
                    val fx = SupportFxUi(
                        id = UUID.randomUUID().toString(),
                        actorId = event.actorId,
                        skillName = event.skillName,
                        targetIds = event.targetIds
                    )
                    supportFx += fx
                    launch {
                        delay(900)
                        supportFx.remove(fx)
                    }
                }
                is CombatFxEvent.Telegraph -> {
                    if (!event.hasTactileWarning) Haptics.pulse(context, HapticType.ALERT)
                    // Authored threats already show a persistent portrait marker and a warning.
                    if (viewModel.combatState?.authored?.preparations?.containsKey(event.actorId) == true) return@collect
                    val fx = TelegraphFxUi(
                        id = UUID.randomUUID().toString(),
                        actorId = event.actorId,
                        skillName = event.skillName,
                        targetIds = event.targetIds
                    )
                    telegraphFx += fx
                    launch {
                        delay(1200)
                        telegraphFx.remove(fx)
                    }
                }
                is CombatFxEvent.ShieldBreak -> {
                    Haptics.pulse(context, HapticType.ALERT)
                    val fx = ShieldBreakFxUi(
                        id = UUID.randomUUID().toString(),
                        targetId = event.targetId,
                        isStabilityBreak = event.isStabilityBreak
                    )
                    shieldBreakFx += fx
                    launch {
                        delay(520)
                        shieldBreakFx.remove(fx)
                    }
                }
                is CombatFxEvent.Audio -> audioCuePlayer.execute(event.commands)
            }
        }
        }
        delay(100)
        viewModel.onScreenReady()
    }

    LaunchedEffect(pendingOutcome) {
        val resolved = pendingOutcome ?: return@LaunchedEffect
        val handle = navController.previousBackStackEntry?.savedStateHandle
        val waitMillis = when (resolved) {
            is CombatOutcome.Victory -> 900L
            is CombatOutcome.Defeat -> CombatController.MAX_IMPACT_DELAY_MS + 16L
            CombatOutcome.Retreat -> {
                showRetreatOverlay = true
                600L
            }
        }
        delay(waitMillis)
        if (resolved is CombatOutcome.Victory) {
            while (attackHitFx.isNotEmpty() || damageFx.isNotEmpty() ||
                knockoutFx.isNotEmpty() || pendingEnemyKnockouts.isNotEmpty()) {
                delay(16L)
            }
            // Enemy exit fades begin after the last hit releases its death hold.
            delay(400L)
            viewModel.playVictoryMusic()
        }
        when (resolved) {
            is CombatOutcome.Victory -> {
                val rewards = resolved.rewards
                pendingVictoryPayload = CombatResultPayload(
                    outcome = CombatResultPayload.Outcome.VICTORY,
                    enemyIds = viewModel.encounterEnemyIds,
                    rewardXp = rewards.xp,
                    rewardAp = rewards.ap,
                    rewardCredits = rewards.credits,
                    rewardItems = rewards.drops.associate { it.itemId to it.quantity },
                    levelUps = viewModel.consumeLevelUpSummaries(),
                    sourcePartyId = viewModel.encounterSourcePartyId,
                    roomId = viewModel.encounterRoomId
                )
                victoryDialogStage = VictoryDialogStage.SPOILS
            }
            is CombatOutcome.Defeat -> {
                while (attackHitFx.isNotEmpty() || damageFx.isNotEmpty() || knockoutFx.isNotEmpty()) {
                    delay(16L)
                }
                delay(240L)
                defeatReady = true
            }
            CombatOutcome.Retreat -> {
                val payload = CombatResultPayload(
                    outcome = CombatResultPayload.Outcome.RETREAT,
                    enemyIds = viewModel.encounterEnemyIds,
                    sourcePartyId = viewModel.encounterSourcePartyId,
                    roomId = viewModel.encounterRoomId
                )
                handle?.set("combat_result", payload)
                pendingOutcome = null
                isExiting = true
            }
        }
    }

    fun completeVictory(payload: CombatResultPayload) {
        val handle = navController.previousBackStackEntry?.savedStateHandle
        handle?.set("combat_result", payload)
        pendingVictoryPayload = null
        victoryDialogStage = null
        pendingOutcome = null
        isExiting = true
    }

    fun advanceVictoryDialog() {
        val payload = pendingVictoryPayload ?: return
        if (victoryDialogStage == VictoryDialogStage.SPOILS && payload.levelUps.isNotEmpty()) {
            victoryDialogStage = VictoryDialogStage.LEVEL_UPS
            viewModel.playLevelUpCue()
        } else {
            completeVictory(payload)
        }
    }

    val state = combatState
    val enemyEntries = enemies.mapIndexed { index, enemy ->
        enemy to enemyCombatantIds.getOrElse(index) { enemy.id }
    }
    val focusEnemyEntry = (inspectedEnemyId ?: selectedEnemyIds.firstOrNull())?.let { id ->
        enemyEntries.firstOrNull { it.second == id }
    } ?: enemyEntries.firstOrNull { state?.combatants?.get(it.second)?.isAlive == true }
        ?: enemyEntries.firstOrNull()
    val focusEnemy = focusEnemyEntry?.first
    val focusEnemyCombatantId = focusEnemyEntry?.second

    Box(modifier = Modifier.fillMaxSize()) {
        if (focusEnemy != null && focusEnemyCombatantId != null && state != null) {
            val showSkillsDialog = remember { mutableStateOf(false) }
            val showItemsDialog = remember { mutableStateOf(false) }
            val enemyState = state.combatants[focusEnemyCombatantId]
            val combatLocked = conditionPreview != null || pendingOutcome != null || timedPromptState != null || pendingVictoryPayload != null
            val menuActor = awaitingActionId?.let { id -> playerParty.firstOrNull { it.id == id } }
            val menuActorState = awaitingActionId?.let { id -> state.combatants[id] }
        val menuActorCannotAct = menuActorState?.statusEffects.orEmpty().any { effect ->
            when (effect.id.lowercase()) {
                "shock", "short", "freeze", "stun", "stagger" -> true
                else -> false
            }
        }
        LaunchedEffect(menuActor?.id, menuActorCannotAct, combatLocked) {
            if (menuActor != null && menuActorCannotAct && !combatLocked) {
                viewModel.guard()
            }
        }
        val allowAllySelection = pendingTargetRequest?.accepts(TargetFilter.ALLY) == true
        if (combatLocked || menuActor == null) {
            showSkillsDialog.value = false
            showItemsDialog.value = false
        }
        if (combatLocked || cinematicPlayback != null || isExiting) {
            showCombatPause = false
        }
        val menuActorSkills = menuActor?.let { viewModel.skillsForPlayer(it.id) }.orEmpty()
        if (menuActorSkills.any { it.id == com.example.starborn.shared.combat.TUNE_WORLD_ID }) {
            // Warm the same portraits the cast uses, including any absent crew.
            com.example.starborn.shared.combat.tuneWorldPortraits.forEach { path ->
                com.example.starborn.ui.background.rememberCachedAssetPainterOrNull(path)
            }
        }
        val victoryEmotes = pendingVictoryPayload?.let { it.enemyIds != listOf("ascended_vale") } == true

        LaunchedEffect(inspectedEnemyId) {
            if (inspectedEnemyId != null) {
                CombatInspectHintState.dismissed = true
            }
        }

        BackHandler(
            enabled = outcome !is CombatOutcome.Defeat &&
                (showCombatPause || inspectedEnemyId != null || showSkillsDialog.value || showItemsDialog.value || pendingTargetRequest != null)
        ) {
            when {
                showCombatPause -> showCombatPause = false
                inspectedEnemyId != null -> viewModel.dismissEnemyInspection()
                showSkillsDialog.value -> {
                    showSkillsDialog.value = false
                    viewModel.onCombatTutorialSkillDialogDismissed()
                }
                showItemsDialog.value -> showItemsDialog.value = false
                pendingTargetRequest != null -> {
                    pendingTargetRequest = null
                    pendingInstruction = null
                    viewModel.onCombatTutorialTargetCancelled()
                }
            }
        }

        if (awaitingActionId == null && pendingTargetRequest != null) {
            pendingTargetRequest = null
            pendingInstruction = null
        }

        fun clearPendingRequest() {
            pendingTargetRequest = null
            targetCursorId = null
            pendingInstruction = null
            viewModel.onCombatTutorialTargetCancelled()
        }

        fun requestTarget(request: PendingTargetRequest) {
            if (request == PendingTargetRequest.Attack && viewModel.basicAttackTargetsAllEnemies(awaitingActionId)) {
                viewModel.playerAttack()
                return
            }
            pendingTargetRequest = request
            targetCursorId = null
            pendingInstruction = request.instruction
        }

        val pendingTargets = pendingTargetRequest?.let { request ->
            val enemyTargets = if (request.accepts(TargetFilter.ENEMY)) {
                enemyCombatantIds.filter(viewModel::isCombatTutorialTargetEnabled)
            } else emptyList()
            val allies = if (request.accepts(TargetFilter.ALLY)) playerParty.map { it.id } else emptyList()
            (enemyTargets + allies).mapNotNull(state.combatants::get).filter { it.isAlive }
        }.orEmpty()
        val pendingTargetIndex = pendingTargets.indexOfFirst { it.combatant.id == targetCursorId }
            .takeIf { it >= 0 }
            ?: pendingTargets.indexOfFirst { it.combatant.id in selectedEnemyIds }.coerceAtLeast(0)
        val highlightedTarget = pendingTargets.getOrNull(pendingTargetIndex)
        val displayedEnemySelection = if (pendingTargetRequest == null) selectedEnemyIds else {
            setOfNotNull(highlightedTarget?.combatant?.id?.takeIf { it in enemyCombatantIds })
        }

        fun focusPendingTarget(targetId: String) {
            val changed = targetCursorId != targetId
            targetCursorId = targetId
            if (changed && !disableHaptics) {
                Haptics.microTick(context, scale = 0.35f)
            }
            if (targetId in enemyCombatantIds) viewModel.focusEnemyTarget(targetId) else viewModel.playUiClick()
        }

        fun cyclePendingTarget(direction: Int) {
            if (pendingTargets.isEmpty()) return
            val index = (pendingTargetIndex + direction + pendingTargets.size) % pendingTargets.size
            focusPendingTarget(pendingTargets[index].combatant.id)
        }

        fun triggerMaxCutInIfReady(skill: Skill) {
            val actor = menuActor ?: return
            if (SkillEconomy.resolve(skill, menuActorState?.momentum ?: 0).powerTier < 3) return
            val detailParts = buildList {
                add(titleCaseName(actor.name))
                val tags = skill.combatTags.orEmpty()
                    .filterNot { it.equals("dmg", true) || it.equals("aoe", true) || it.equals("support", true) }
                    .take(2)
                    .map { it.replace('_', ' ') }
                val statuses = skill.statusApplications.orEmpty()
                    .take(2)
                    .map { it.replace('_', ' ') }
                val suffix = (tags + statuses).distinct().take(2).joinToString(" + ")
                if (suffix.isNotBlank()) add(suffix)
            }
            activeMaxCutIn = MaxOverchargeCutInUi(
                id = System.nanoTime(),
                actorId = actor.id,
                actorName = actor.name,
                skillId = skill.id,
                skillName = skill.name,
                subtitle = detailParts.joinToString(" · "),
                portraitPath = "images/characters/emotes/${actor.id}_angry.png"
            )
        }

        fun executePendingAction(request: PendingTargetRequest, targetId: String) {
            if (combatLocked) return
            if (pendingTargets.none { it.combatant.id == targetId }) {
                pendingInstruction = request.instruction
                return
            }
            when (request) {
                PendingTargetRequest.Attack -> {
                    viewModel.focusEnemyTarget(targetId)
                    viewModel.playerAttack(targetId)
                }
                is PendingTargetRequest.SnackRequest -> {
                    viewModel.useSnack(targetId)
                }
                is PendingTargetRequest.SkillRequest -> {
                    if (viewModel.useSkill(request.skill, listOf(targetId))) triggerMaxCutInIfReady(request.skill)
                }
                is PendingTargetRequest.ItemRequest -> {
                    viewModel.useItem(request.entry, targetId)
                }
            }
            clearPendingRequest()
        }

        fun handleEnemyTap(targetId: String) {
            if (combatLocked || state.combatants[targetId]?.isAlive != true) return
            val pending = pendingTargetRequest
            if (pending == null) {
                CombatInspectHintState.dismissed = true
                viewModel.inspectEnemy(targetId)
            } else if (pending.accepts(TargetFilter.ENEMY)) {
                executePendingAction(pending, targetId)
            } else {
                pendingInstruction = pending.instruction
            }
        }

        fun handleAllyTap(targetId: String) {
            if (combatLocked || state.combatants[targetId]?.isAlive != true) return
            val pending = pendingTargetRequest ?: return
            if (pending.accepts(TargetFilter.ALLY)) {
                if (oneHandedTargeting) focusPendingTarget(targetId) else executePendingAction(pending, targetId)
            } else {
                pendingInstruction = pending.instruction
            }
        }

        fun handlePartyMemberTap(targetId: String) {
            when {
                allowAllySelection -> handleAllyTap(targetId)
                pendingTargetRequest == null && !combatLocked && inspectedEnemyId != null -> viewModel.selectReadyPlayer(targetId)
                pendingTargetRequest == null && !combatLocked && targetId == awaitingActionId ->
                    viewModel.dismissActionMenu(targetId)
                pendingTargetRequest == null && !combatLocked -> viewModel.selectReadyPlayer(targetId)
            }
        }

        fun handleSkillSelection(skill: Skill) {
            if (!viewModel.onCombatTutorialSkillSelected(skill.id)) return
            when (viewModel.targetRequirementFor(skill)) {
                TargetRequirement.ENEMY -> requestTarget(
                    PendingTargetRequest.SkillRequest(
                        skill = skill,
                        filter = TargetFilter.ENEMY,
                        instruction = "Choose an enemy"
                    )
                )
                TargetRequirement.ALLY -> requestTarget(
                    PendingTargetRequest.SkillRequest(
                        skill = skill,
                        filter = TargetFilter.ALLY,
                        instruction = "Choose an ally"
                    )
                )
                TargetRequirement.ANY -> requestTarget(
                    PendingTargetRequest.SkillRequest(
                        skill = skill,
                        filter = TargetFilter.ANY,
                        instruction = "Choose a target"
                    )
                )
                TargetRequirement.NONE -> {
                    if (viewModel.useSkill(skill)) triggerMaxCutInIfReady(skill)
                }
            }
        }

        fun handleItemSelection(entry: InventoryEntry) {
            when (entry.targetFilter()) {
                TargetFilter.ENEMY -> requestTarget(
                    PendingTargetRequest.ItemRequest(
                        entry = entry,
                        filter = TargetFilter.ENEMY,
                        instruction = "Choose an enemy"
                    )
                )
                TargetFilter.ALLY -> requestTarget(
                    PendingTargetRequest.ItemRequest(
                        entry = entry,
                        filter = TargetFilter.ALLY,
                        instruction = "Choose an ally"
                    )
                )
                TargetFilter.ANY -> requestTarget(
                    PendingTargetRequest.ItemRequest(
                        entry = entry,
                        filter = TargetFilter.ANY,
                        instruction = "Choose a target"
                    )
                )
                null -> viewModel.useItem(entry)
            }
        }

        val combatFocusRequester = remember { FocusRequester() }
        LaunchedEffect(showSkillsDialog.value, showItemsDialog.value, showCombatPause) {
            if (!showSkillsDialog.value && !showItemsDialog.value && !showCombatPause) {
                androidx.compose.runtime.withFrameNanos { }
                combatFocusRequester.requestFocus()
            }
        }

        val backgroundPainter = rememberRoomBackgroundPainter(viewModel.roomBackground)
        BoxWithConstraints(
            modifier = Modifier
                    .fillMaxSize()
                .background(Color(0xFF05070B))
                .clipToBounds()
                .focusRequester(combatFocusRequester)
                .onKeyEvent { keyEvent ->
                    if (outcome is CombatOutcome.Defeat) return@onKeyEvent true
                    if (showCombatPause && keyEvent.key !in listOf(Key.ButtonB, Key.Escape, Key.ButtonStart)) return@onKeyEvent true
                    if (inspectedEnemyId != null && keyEvent.key !in listOf(Key.ButtonB, Key.Escape, Key.ButtonL1, Key.ButtonR1, Key.Tab)) return@onKeyEvent true
                    if (keyEvent.type == KeyEventType.KeyDown) {
                        when (keyEvent.key) {
                            Key.ButtonStart -> {
                                if (!demoMode && !combatLocked && cinematicPlayback == null && !isExiting) {
                                    showCombatPause = !showCombatPause
                                    return@onKeyEvent true
                                }
                            }
                            Key.ButtonB, Key.Escape -> {
                                when {
                                    showCombatPause -> {
                                        showCombatPause = false
                                        return@onKeyEvent true
                                    }
                                    inspectedEnemyId != null -> { viewModel.dismissEnemyInspection(); return@onKeyEvent true }
                                    showSkillsDialog.value -> {
                                        showSkillsDialog.value = false
                                        viewModel.onCombatTutorialSkillDialogDismissed()
                                        return@onKeyEvent true
                                    }
                                    showItemsDialog.value -> {
                                        showItemsDialog.value = false
                                        return@onKeyEvent true
                                    }
                                    pendingTargetRequest != null -> {
                                        clearPendingRequest()
                                        return@onKeyEvent true
                                    }
                                    pendingVictoryPayload != null -> return@onKeyEvent true
                                    !demoMode && !combatLocked && cinematicPlayback == null && !isExiting -> {
                                        showCombatPause = true
                                        return@onKeyEvent true
                                    }
                                }
                            }
                            Key.G -> {
                                if (!combatLocked && pendingTargetRequest == null && awaitingActionId != null && combatTutorial == null) {
                                    viewModel.guard()
                                    return@onKeyEvent true
                                }
                            }
                            Key.ButtonA, Key.Enter, Key.Spacebar -> {
                                when {
                                    combatTutorial?.showsModal == true -> {
                                        viewModel.onCombatTutorialContinue()
                                        return@onKeyEvent true
                                    }
                                    buildHint != null -> {
                                        viewModel.dismissBuildHint()
                                        return@onKeyEvent true
                                    }
                                    combatTutorial?.isSelectActorStep == true -> {
                                        viewModel.selectReadyPlayer(combatTutorial!!.expectedActorId)
                                        return@onKeyEvent true
                                    }
                                    pendingVictoryPayload != null -> {
                                        advanceVictoryDialog()
                                        return@onKeyEvent true
                                    }
                                    timedPromptState != null -> {
                                        viewModel.registerTimedPromptTap()
                                        return@onKeyEvent true
                                    }
                                    pendingTargetRequest != null -> {
                                        val request = pendingTargetRequest
                                        if (request != null && highlightedTarget != null) {
                                            executePendingAction(request, highlightedTarget.combatant.id)
                                        }
                                        return@onKeyEvent true
                                    }
                                    menuActor != null && !combatLocked && !menuActorCannotAct -> {
                                        if (viewModel.onCombatTutorialCommand("Attack")) {
                                            requestTarget(PendingTargetRequest.Attack)
                                            return@onKeyEvent true
                                        }
                                    }
                                }
                            }
                            Key.ButtonX -> {
                                if (menuActor != null && !combatLocked && !menuActorCannotAct && menuActorSkills.isNotEmpty()) {
                                    if (showSkillsDialog.value) {
                                        showSkillsDialog.value = false
                                        viewModel.onCombatTutorialSkillDialogDismissed()
                                        return@onKeyEvent true
                                    }
                                    if (viewModel.onCombatTutorialCommand("Abilities")) {
                                        showSkillsDialog.value = true
                                        showItemsDialog.value = false
                                        pendingTargetRequest = null
                                        pendingInstruction = null
                                        return@onKeyEvent true
                                    }
                                }
                            }
                            Key.ButtonY -> {
                                if (menuActor != null && !combatLocked && !menuActorCannotAct && battleUsableItems.isNotEmpty()) {
                                    if (viewModel.isCombatTutorialCommandEnabled("Items")) {
                                        val next = !showItemsDialog.value
                                        showItemsDialog.value = next
                                        if (next) showSkillsDialog.value = false
                                        pendingTargetRequest = null
                                        pendingInstruction = null
                                        return@onKeyEvent true
                                    }
                                }
                            }
                            Key.ButtonL1 -> {
                                if (pendingTargetRequest != null && !combatLocked && inspectedEnemyId == null) {
                                    cyclePendingTarget(-1)
                                    return@onKeyEvent true
                                }
                                if (enemyCombatantIds.isNotEmpty() && !combatLocked) {
                                    val livingEnemies = enemyEntries.filter { entry ->
                                        val combatant = state.combatants[entry.second]
                                        combatant == null || combatant.hp > 0
                                    }
                                    if (livingEnemies.isNotEmpty()) {
                                        val currentIndex = livingEnemies.indexOfFirst { it.second == focusEnemyCombatantId }
                                        val prevIndex = if (currentIndex <= 0) livingEnemies.lastIndex else currentIndex - 1
                                        if (inspectedEnemyId != null) viewModel.inspectEnemy(livingEnemies[prevIndex].second) else viewModel.focusEnemyTarget(livingEnemies[prevIndex].second)
                                        return@onKeyEvent true
                                    }
                                }
                            }
                            Key.ButtonR1, Key.Tab -> {
                                if (pendingTargetRequest != null && !combatLocked && inspectedEnemyId == null) {
                                    cyclePendingTarget(if (keyEvent.isShiftPressed) -1 else 1)
                                    return@onKeyEvent true
                                }
                                if (enemyCombatantIds.isNotEmpty() && !combatLocked) {
                                    val livingEnemies = enemyEntries.filter { entry ->
                                        val combatant = state.combatants[entry.second]
                                        combatant == null || combatant.hp > 0
                                    }
                                    if (livingEnemies.isNotEmpty()) {
                                        val currentIndex = livingEnemies.indexOfFirst { it.second == focusEnemyCombatantId }
                                        val nextIndex = if (currentIndex < 0 || currentIndex >= livingEnemies.lastIndex) 0 else currentIndex + 1
                                        if (inspectedEnemyId != null) viewModel.inspectEnemy(livingEnemies[nextIndex].second) else viewModel.focusEnemyTarget(livingEnemies[nextIndex].second)
                                        return@onKeyEvent true
                                    }
                                }
                            }
                            else -> {}
                        }
                    }
                    false
                }
                .focusable()
        ) {
            val isMobileLandscape = maxWidth > maxHeight && maxHeight < 520.dp
            val phoneBattle = !isMobileLandscape && maxWidth < 600.dp && !demoMode
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .onGloballyPositioned { stageOriginInRoot = it.positionInRoot() }
                    .graphicsLayer {
                        translationX = shakeOffset.value.x * 0.45f
                        translationY = shakeOffset.value.y * 0.45f
                    }
            ) {
                Image(
                    painter = backgroundPainter,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (phoneBattle) Modifier.graphicsLayer { translationY = -size.height * .278f } else Modifier.blur(3.dp)),
                    contentScale = ContentScale.Crop,
                    colorFilter = if (phoneBattle) null else ColorFilter.tint(Color(0xFF070B14).copy(alpha = 0.42f), BlendMode.Darken)
                )
                val environmentRoom=viewModel.environmentalRoom
                val environmentState=environmentRoom?.state.orEmpty().mapNotNull { (key,value) -> (value as? Boolean)?.let { key to it } }.toMap() + environmentSession.roomStates[environmentRoom?.id].orEmpty()
                AndroidRoomEnvironmentalEffects(environmentRoom,backgroundPainter.intrinsicSize,environmentState,
                    environmentSession.completedMilestones,environmentSettings,viewModel.environmentalAssets,
                    combat=true,paused=overlayPaused || showCombatPause || pendingOutcome!=null,
                    suppressAccents=timedPromptState!=null || combatTutorial?.showsModal==true)
                if (phoneBattle) {
                    val stageActorId = menuActor?.id ?: activeId
                    val stageSig = combatSignatureColor(stageActorId)
                    val stageSec = combatSignatureSecondary(stageActorId)
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                        0f to Color(0xE4051021), .20f to Color(0x8006111F), .43f to Color(0x43040912),
                        .55f to Color(0x78050D1B), .65f to Color(0xF7081121), .76f to Color(0xFF060F1E),
                        1f to Color(0xFF071221)
                    )))
                    if (stageActorId != null) {
                        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(stageSig.copy(alpha = 0.16f), Color.Transparent),
                                    center = Offset(size.width * 0.5f, size.height * 0.96f),
                                    radius = size.width * 0.72f
                                ),
                                radius = size.width * 0.72f,
                                center = Offset(size.width * 0.5f, size.height * 0.96f)
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(stageSec.copy(alpha = 0.08f), Color.Transparent),
                                    center = Offset(size.width * 0.18f, size.height * 0.72f),
                                    radius = size.width * 0.42f
                                ),
                                radius = size.width * 0.42f,
                                center = Offset(size.width * 0.18f, size.height * 0.72f)
                            )
                        }
                    }
                }
                if (highContrastMode) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.18f))
                    )
                }
            }
            val accentColor = themeColor(viewModel.theme?.accent, Color(0xFF7BE4FF))
            val borderColor = themeColor(viewModel.theme?.border, Color(0xFF5CCBE8))
            val panelColor = themeColor(viewModel.theme?.bg, Color(0xFF061018))
            val commandActor = menuActor
            val protectionHint = (pendingTargetRequest as? PendingTargetRequest.SkillRequest)?.let { request ->
                viewModel.runtime.controlProtectionHint(request.skill, state)
            }
            val targetSpend = (pendingTargetRequest as? PendingTargetRequest.SkillRequest)?.let { request ->
                SkillEconomy.targetSpend(request.skill, menuActorState?.momentum ?: 0, isOpMode)
            }
            val targetPromptText = pendingTargetRequest?.let {
                val instruction = pendingInstruction?.takeIf { it.isNotBlank() } ?: "Choose a target"
                val prompt = listOfNotNull(instruction, targetSpend).joinToString(" · ")
                listOfNotNull(prompt, protectionHint).joinToString("\n")
            }
            val targetMode = !targetPromptText.isNullOrBlank()
            val actionDrawerOpen = (showSkillsDialog.value || showItemsDialog.value) &&
                commandActor != null &&
                !combatLocked &&
                !menuActorCannotAct
            val oneHandedTargetBarVisible = oneHandedTargeting && combatTutorial == null && pendingTargetRequest != null &&
                highlightedTarget != null && !combatLocked && inspectedEnemyId == null
            // On very short portrait windows the dock shares the lower deck with the
            // crew. Restore direct ally taps and the header cancel affordance when aiming.
            val wardenFight = phoneBattle && enemies.singleOrNull()?.id == "the_iron_warden"
            val sharedDeck = maxHeight < 640.dp && maxWidth <= maxHeight &&
                (playerParty.size > 2 || wardenFight)
            val commandPaletteVisible = commandActor != null &&
                !(sharedDeck && allowAllySelection) &&
                !combatLocked &&
                !menuActorCannotAct &&
                !actionDrawerOpen &&
                !oneHandedTargetBarVisible &&
                inspectedEnemyId == null
            val coverParty = sharedDeck && !allowAllySelection &&
                (commandPaletteVisible || actionDrawerOpen || oneHandedTargetBarVisible)
            val hasTargets = enemyCombatantIds.any { state.combatants[it]?.isAlive == true }
            val snackBaseLabel = commandActor?.let { actor -> viewModel.snackLabel(actor.id) } ?: "Snack"
            val snackCooldown = commandActor?.let { actor -> viewModel.snackCooldownRemaining(actor.id) } ?: 0
            val snackRequirement = commandActor?.let { actor -> viewModel.snackTargetRequirement(actor.id) } ?: TargetRequirement.NONE
            val snackUsable = commandActor?.let { actor -> viewModel.canUseSnack(actor.id) } == true
            val canSnack = snackUsable && when (snackRequirement) {
                TargetRequirement.ENEMY -> hasTargets
                TargetRequirement.ALLY -> playerParty.any { member -> state.combatants[member.id]?.isAlive == true }
                TargetRequirement.ANY -> hasTargets || playerParty.any { member -> state.combatants[member.id]?.isAlive == true }
                TargetRequirement.NONE -> true
            }
            val commandActorState = commandActor?.let { actor -> state.combatants[actor.id] }
            val commandMaxHp = commandActorState?.combatant?.stats?.maxHp
                ?: commandActor?.hp?.coerceAtLeast(1)
                ?: 1
            val commandCurrentHp = commandActorState?.hp ?: commandMaxHp
            val bossFormation = enemies.any { it.usesBossBattleStage() }
            val crewSingleRow = maxWidth >= 600.dp || isMobileLandscape || phoneBattle
            // A second party row and separate warning strip otherwise crowd out the
            // formation on shorter phones. Choose once for the whole encounter.
            val twoCrewRows = !crewSingleRow && playerParty.size > 2
            val shortStage = maxHeight < 640.dp
            val compactStage = shortStage || ((twoCrewRows || phoneBattle) && maxHeight < 800.dp)
            val compactCrew = compactStage || phoneBattle
            var partyRosterHeightPx by remember { mutableStateOf(0) }
            val partyRosterBottomClearance = if (partyRosterHeightPx > 0) {
                with(density) { partyRosterHeightPx.toDp() } + 8.dp
            } else {
                when {
                    compactCrew && crewSingleRow -> 76.dp
                    compactCrew -> 150.dp
                    crewSingleRow || playerParty.size <= 2 -> 104.dp
                    else -> 206.dp
                }
            }
            val compositeGroup = enemies.firstOrNull()?.composite?.group
            val chargesByActor = remember(state.authored.remainingUses, enemies, enemyCombatantIds) {
                enemyCombatantIds.zip(enemies).mapNotNull { (id, enemy) ->
                    val charges = enemyCharges(state, id, enemy, viewModel.runtime::skillUsesPerBattle)
                    charges.takeIf { it.isNotEmpty() }?.let { id to it }
                }.toMap()
            }
            val wardenTiming = viewModel.runtime.wardenTiming(state, atbMeters)
            val shieldCue = viewModel.runtime.firstShieldCue(state)
            val incomingThreats = remember(state.authored, state.combatants, state.outcome, enemies, wardenTiming) {
                resolveIncomingThreats(state, enemies, viewModel.runtime::canOfferCounter, viewModel.runtime::skillDisplayName, wardenTiming)
            }
            val enemyAffinities = remember(state.combatants, enemyCombatantIds, enemies, environmentSession.knownEnemyWeaknesses) {
                enemyCombatantIds.zip(enemies).associate { (id, enemy) ->
                    val known = environmentSession.knownEnemyWeaknesses[enemy.id].orEmpty()
                    id to state.combatants[id]?.let { viewModel.runtime.knownAffinities(it, known) }.orEmpty()
                }
            }
            val multipart = compositeGroup?.let { it != "driller" } == true
            val silenceFormation = compositeGroup == "vale_silence"
            val orderedMultipartIds = remember(enemies, enemyCombatantIds, silenceFormation) {
                if (silenceFormation && enemies.size == enemyCombatantIds.size) {
                    enemies.indices
                        .sortedBy { idx -> enemies[idx].composite?.offsetX ?: 0f }
                        .map { idx -> enemyCombatantIds[idx] }
                } else {
                    enemyCombatantIds
                }
            }
            val battleScrollState = rememberScrollState()
            val contentPadding = if (phoneBattle) PaddingValues(bottom = 6.dp) else PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            val hudTextScale = density.fontScale.coerceAtLeast(1f)
            val warningHeight = 50.dp * hudTextScale
            // Reserve a second instruction line for enlarged boss phase messages before combat starts.
            val combatMessageHeight = when {
                // Reserve two full hint lines even before Triple Burst starts.
                wardenFight -> 62.dp
                !phoneBattle -> 54.dp
                bossFormation && hudTextScale > 1.1f -> 52.dp
                else -> 46.dp
            } * hudTextScale
            val hasAuthoredWarnings = remember(viewModel) { enemies.any { it.authored != null } }
            // Share a fixed top row so warnings and attacks cannot resize the battlefield.
            val packHeader = phoneBattle
            val reserveWarningSlot = hasAuthoredWarnings && !compactStage && !packHeader
            var phaseCueVisible by remember(viewModel) { mutableStateOf(false) }
            LaunchedEffect(state.authored.phases) {
                phaseCueVisible = state.authored.phases.isNotEmpty()
                if (phaseCueVisible) {
                    delay(3_200L)
                    phaseCueVisible = false
                }
            }
            val soloBoss = bossFormation && enemies.size == 1 && compositeGroup == null
            val titanFormation = compositeGroup == "titan_walker"
            val formationPadding = when {
                titanFormation || enemies.size == 4 -> 4.dp
                compactStage -> 10.dp
                else -> 20.dp
            }
            val canUseDrawer = menuActor != null && !combatLocked && !menuActorCannotAct
            val landscapePanelWidth = (maxWidth * 0.44f).coerceAtMost(420.dp)
            val actionPanelHeight = (if (phoneBattle) { if (largeTouchTargets) 154.dp else 120.dp } else if (largeTouchTargets) 200.dp else 178.dp) +
                ((hudTextScale - 1.15f).coerceAtLeast(0f) * 48).dp
            val drawerHeight = if (isMobileLandscape) {
                (maxHeight * 0.75f).coerceAtMost(320.dp)
            } else {
                (maxHeight * 0.46f).coerceAtMost(380.dp)
            }
            val formationVerticalBias = when {
                soloBoss -> 0f
                bossFormation -> 0.28f
                else -> 0.5f
            }
            val hitStopZoom = if (hitStopActive && !effectiveSuppressScreenshake) 1.012f else 1f
            val threatMoves = incomingThreats.associate { threat ->
                threat.actorId to state.authored.preparations.getValue(threat.actorId).skillId
            }
            val seenThreatMoves = remember(viewModel) { mutableSetOf<String>() }
            var firstUseHints by remember(viewModel) { mutableStateOf(emptyMap<String, String>()) }
            var focusedWarning by remember(viewModel) { mutableStateOf<Pair<String, String>?>(null) }
            LaunchedEffect(threatMoves) {
                val ongoingHints = firstUseHints.filter { (actor, move) -> threatMoves[actor] == move }
                val newHints = threatMoves.filterValues { seenThreatMoves.add(it) }
                firstUseHints = ongoingHints + newHints
                focusedWarning?.let { (actor, move) ->
                    if (threatMoves[actor] != move) focusedWarning = null
                }
            }
            val focusedActor = focusedWarning?.takeIf { (actor, move) -> threatMoves[actor] == move }?.first
            val focusedPreparation = state.authored.preparations[focusedActor]
            val hintActors = firstUseHints.filter { (actor, move) -> threatMoves[actor] == move }.keys + listOfNotNull(focusedActor)
            val showWarningTargets: (IncomingThreatUi) -> Unit = { threat ->
                val move = threatMoves[threat.actorId]
                if (!combatLocked && move != null) {
                    focusedWarning = threat.actorId to move
                    if (pendingTargetRequest == null) {
                        viewModel.focusEnemyTarget(threat.sourceId)
                    } else if (pendingTargets.any { it.combatant.id == threat.sourceId }) {
                        focusPendingTarget(threat.sourceId)
                    }
                }
            }
            val warnings: @Composable (List<IncomingThreatUi>) -> Unit = { threats ->
                if (threats.isEmpty() && shieldCue != null) {
                    Text(shieldCue, style = MaterialTheme.typography.labelMedium, color = Color.White)
                } else com.example.starborn.ui.combat.AuthoredEncounterPanel(
                    threats, hintActors, focusedActor, showWarningTargets,
                    onInspect = { if (!combatLocked) viewModel.inspectEnemy(it) }
                )
            }
            val recovering = com.example.starborn.ui.combat.beastRecovery(state) != null
            // The controller retains the last action. Expire it even when a warning
            // takes priority so an old action cannot replay when the warning clears.
            val action = combatBanner
            var actionExpired by remember(action?.id) { mutableStateOf(false) }
            LaunchedEffect(packHeader, action?.id) {
                if (packHeader && action != null) {
                    delay(COMBAT_NOTICE_MS)
                    actionExpired = true
                }
            }
            val message = if (showCombatActionText && !recovering) {
                resolutionBanner ?: action?.takeUnless { it.isResolution || phaseCueVisible || (packHeader && actionExpired) }
            } else null
            val notices: @Composable () -> Unit = {
                val noticeAnimation = tween<Float>(if (systemReducedMotion) 0 else 150)
                if (reserveWarningSlot) {
                    Box(Modifier.fillMaxWidth().height(warningHeight), contentAlignment = Alignment.Center) {
                        Crossfade(incomingThreats, animationSpec = noticeAnimation, label = "incoming combat warning") { threats ->
                            warnings(threats)
                        }
                    }
                }
                Box(
                    Modifier.fillMaxWidth().height(combatMessageHeight).testTag("combat-message-slot"),
                    contentAlignment = Alignment.Center
                ) {
                    // Short screens share the fixed notice area, with incoming warnings taking priority.
                    Crossfade(
                        targetState = if (reserveWarningSlot) emptyList() else incomingThreats,
                        animationSpec = noticeAnimation,
                        label = "combat notice"
                    ) { threats ->
                        if (threats.isNotEmpty() || (!reserveWarningSlot && shieldCue != null)) {
                            warnings(threats)
                        } else {
                            Row(
                                Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (phaseCueVisible || recovering) {
                                    com.example.starborn.ui.combat.AuthoredEncounterStatus(state, Modifier.weight(1f))
                                }
                                if (message != null) {
                                    Box(
                                        Modifier.weight(if (phaseCueVisible) 1.25f else 1f).fillMaxHeight().clipToBounds(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CombatImpactBanner(
                                            message = message,
                                            hasInstruction = phaseCueVisible,
                                            reducedMotion = effectiveSuppressFlashes || effectiveSuppressScreenshake,
                                            highContrastMode = highContrastMode,
                                            theme = viewModel.theme,
                                            modifier = Modifier.wrapContentHeight(Alignment.CenterVertically, unbounded = true)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            val pauseButton: @Composable () -> Unit = {
                if (!demoMode && !combatLocked && cinematicPlayback == null && !isExiting) {
                    CombatPauseButton(
                        onClick = { showCombatPause = true },
                        theme = viewModel.theme,
                        highContrastMode = highContrastMode,
                        largeTouchTargets = largeTouchTargets
                    )
                }
            }
            val header: @Composable () -> Unit = {
                val fallbackTargetRequest = pendingTargetRequest.takeUnless { commandPaletteVisible || oneHandedTargetBarVisible }
                CombatEncounterHeader(
                    refined = phoneBattle,
                    locationTitle = when (val request = fallbackTargetRequest) {
                        PendingTargetRequest.Attack -> "Attack"
                        is PendingTargetRequest.SkillRequest -> request.skill.name
                        is PendingTargetRequest.ItemRequest -> request.entry.item.name
                        is PendingTargetRequest.SnackRequest -> request.snackName
                        null -> viewModel.locationTitle
                    },
                    statusText = targetPromptText.orEmpty(),
                    targetMode = targetMode,
                    onCancelTarget = if (fallbackTargetRequest != null) {
                        { clearPendingRequest() }
                    } else null,
                    highContrastMode = highContrastMode,
                    modifier = Modifier.fillMaxWidth().padding(end = if (demoMode) 76.dp else 0.dp),
                    actions = {
                        if (isMobileLandscape) {
                            Column(Modifier.weight(1.6f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                notices()
                            }
                        }
                        pauseButton()
                    }
                )
            }
            val skillListStatesByActor = remember { mutableMapOf<String, androidx.compose.foundation.lazy.LazyListState>() }
            val actions: @Composable BoxScope.() -> Unit = {
                CommandPalette(
                    refined = phoneBattle,
                    visible = commandPaletteVisible,
                    onShowParty = if (sharedDeck && commandActor != null && combatTutorial == null)
                        ({ viewModel.dismissActionMenu(commandActor.id) }) else null,
                    actor = commandActor,
                    currentHp = commandCurrentHp,
                    maxHp = commandMaxHp,
                    momentum = commandActor?.let { viewModel.momentumFor(it.id) } ?: 0,
                    canAttack = hasTargets && viewModel.isCombatTutorialCommandEnabled("Attack"),
                    attackLabel = commandActorState?.let(SkillEconomy::attackLabel) ?: "Attack",
                    openingBonus = commandActorState?.let { SkillEconomy.openingBonusPossible(it, state) } == true,
                    hasSkills = menuActorSkills.isNotEmpty() && viewModel.isCombatTutorialCommandEnabled("Abilities"),
                    hasItems = battleUsableItems.isNotEmpty() && viewModel.isCombatTutorialCommandEnabled("Items"),
                    onGuard = viewModel::guard,
                    canGuard = combatTutorial == null,
                    onAttack = {
                        viewModel.playUiClick()
                        if (viewModel.onCombatTutorialCommand("Attack")) {
                            requestTarget(PendingTargetRequest.Attack)
                        }
                    },
                    onSkills = {
                        viewModel.playUiClick()
                        if (viewModel.onCombatTutorialCommand("Abilities")) {
                            showItemsDialog.value = false
                            showSkillsDialog.value = true
                            pendingTargetRequest = null
                            pendingInstruction = null
                        }
                    },
                    onItems = {
                        viewModel.playUiClick()
                        showSkillsDialog.value = false
                        showItemsDialog.value = true
                        pendingTargetRequest = null
                        pendingInstruction = null
                    },
                    snackLabel = snackBaseLabel,
                    canSnack = canSnack && viewModel.isCombatTutorialCommandEnabled("Snack"),
                    snackCooldown = snackCooldown,
                    onSnack = {
                        when (snackRequirement) {
                            TargetRequirement.ENEMY -> requestTarget(
                                PendingTargetRequest.SnackRequest(
                                    snackName = snackBaseLabel,
                                    filter = TargetFilter.ENEMY,
                                    instruction = "Choose an enemy"
                                )
                            )
                            TargetRequirement.ALLY -> requestTarget(
                                PendingTargetRequest.SnackRequest(
                                    snackName = snackBaseLabel,
                                    filter = TargetFilter.ALLY,
                                    instruction = "Choose an ally"
                                )
                            )
                            TargetRequirement.ANY -> requestTarget(
                                PendingTargetRequest.SnackRequest(
                                    snackName = snackBaseLabel,
                                    filter = TargetFilter.ANY,
                                    instruction = "Choose a target"
                                )
                            )
                            TargetRequirement.NONE -> {
                                pendingTargetRequest = null
                                pendingInstruction = null
                                viewModel.useSnack()
                            }
                        }
                    },
                    canRetreat = viewModel.retreatPolicy().allowed,
                    retreatLabel = viewModel.retreatPolicy().label,
                    onRetreat = {
                        pendingTargetRequest = null
                        pendingInstruction = null
                        val policy = viewModel.retreatPolicy()
                        if (policy.allowed) {
                            if (policy.requiresConfirmation) {
                                retreatConfirmFromPause = false
                                showRetreatConfirm = true
                            } else {
                                viewModel.attemptRetreat()
                            }
                        }
                    },
                    onInspectEnemy = if (hasTargets && viewModel.runtime.canInspectDuringTutorial(focusEnemyCombatantId)) {
                        { viewModel.inspectEnemy(focusEnemyCombatantId) }
                    } else null,
                    highContrastMode = highContrastMode,
                    largeTouchTargets = largeTouchTargets,
                    targetInstruction = targetPromptText,
                    onCancelTarget = if (pendingTargetRequest != null) ({ clearPendingRequest() }) else null,
                    modifier = Modifier.align(Alignment.BottomCenter).widthIn(max = 560.dp)
                )
                val oneHandedRequest = pendingTargetRequest
                if (oneHandedTargetBarVisible && oneHandedRequest != null) {
                    val target = highlightedTarget
                    val targetId = target.combatant.id
                    CombatTargetControls(
                        targetName = target.combatant.name,
                        protectionHint = (oneHandedRequest as? PendingTargetRequest.SkillRequest)?.let {
                            listOfNotNull(targetSpend, viewModel.runtime.controlProtectionHint(it.skill, state, targetId))
                                .joinToString(" · ").ifBlank { null }
                        },
                        ally = targetId !in enemyCombatantIds,
                        mixedTargets = oneHandedRequest.accepts(TargetFilter.ENEMY) && oneHandedRequest.accepts(TargetFilter.ALLY),
                        hp = target.hp,
                        maxHp = target.combatant.stats.maxHp,
                        position = pendingTargetIndex + 1,
                        targetCount = pendingTargets.size,
                        actionName = when (oneHandedRequest) {
                            PendingTargetRequest.Attack -> "Attack"
                            is PendingTargetRequest.SkillRequest -> "Use ${oneHandedRequest.skill.name}"
                            is PendingTargetRequest.ItemRequest -> "Use ${oneHandedRequest.entry.item.name}"
                            is PendingTargetRequest.SnackRequest -> "Use ${oneHandedRequest.snackName}"
                        },
                        onConfirm = { executePendingAction(oneHandedRequest, targetId) },
                        onPrevious = { cyclePendingTarget(-1) },
                        onNext = { cyclePendingTarget(1) },
                        onCancel = { clearPendingRequest() },
                        highContrastMode = highContrastMode,
                        modifier = Modifier.align(Alignment.BottomCenter).widthIn(max = 420.dp)
                            .fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
                            .zIndex(1f)
                    )
                }
            }
            val drawers: @Composable BoxScope.() -> Unit = {
                // Let a protection warning wrap above the fixed dock, without shrinking
                // the confirmation button or moving the battlefield at large text sizes.
                if (protectionHint != null) {
                    Box(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                            .padding(horizontal = if (phoneBattle) 10.dp else 0.dp),
                        content = actions
                    )
                }
                AnimatedVisibility(
                    visible = showSkillsDialog.value && canUseDrawer,
                    enter = fadeIn(tween(if (systemReducedMotion) 0 else 150)),
                    exit = fadeOut(tween(if (systemReducedMotion) 0 else 100)),
                    modifier = Modifier.align(Alignment.BottomCenter).widthIn(max = 560.dp).zIndex(2f)
                ) {
                    if (menuActor != null) {
                        val tutorial = combatTutorial
                        val tutorialSkillId = tutorial
                            ?.takeIf { it.isSkillSelectionStep }
                            ?.expectedSkillId
                        val actorListState = skillListStatesByActor.getOrPut(menuActor.id) {
                            androidx.compose.foundation.lazy.LazyListState()
                        }
                        SkillsDialog(
                            player = menuActor,
                            skills = menuActorSkills,
                            viewModel = viewModel,
                            onDismiss = {
                                showSkillsDialog.value = false
                                viewModel.onCombatTutorialSkillDialogDismissed()
                            },
                            onSkillSelected = { skill ->
                                showSkillsDialog.value = false
                                handleSkillSelection(skill)
                            },
                            allowedSkillIds = tutorialSkillId?.let { setOf(it) },
                            highlightedSkillId = tutorialSkillId,
                            theme = viewModel.theme,
                            highContrastMode = highContrastMode,
                            listState = actorListState,
                            inlineDrawer = true,
                            maxDrawerHeight = drawerHeight
                        )
                    }
                }
                AnimatedVisibility(
                    visible = showItemsDialog.value && canUseDrawer,
                    enter = fadeIn(tween(if (systemReducedMotion) 0 else 150)),
                    exit = fadeOut(tween(if (systemReducedMotion) 0 else 100)),
                    modifier = Modifier.align(Alignment.BottomCenter).widthIn(max = 560.dp).zIndex(2f)
                ) {
                    if (menuActor != null) {
                        CombatItemsDialog(
                            items = battleUsableItems,
                            theme = viewModel.theme,
                            highContrastMode = highContrastMode,
                            onItemSelected = { entry ->
                                showItemsDialog.value = false
                                handleItemSelection(entry)
                            },
                            onDismiss = { showItemsDialog.value = false },
                            inlineDrawer = true,
                            maxDrawerHeight = drawerHeight,
                            actorName = menuActor.name,
                            actorId = menuActor.id
                        )
                    }
                }
            }
            CompositionLocalProvider(
                com.example.starborn.feature.combat.ui.components.LocalCombatFlashesDisabled provides effectiveSuppressFlashes,
                com.example.starborn.feature.combat.ui.components.LocalCombatHitStop provides hitStopActive,
                com.example.starborn.feature.combat.ui.components.LocalShowDamageNumbers provides persistedEnvironmentSettings.showDamageNumbers,
                LocalConditionMotionDisabled provides systemReducedMotion,
                LocalConditionArtPreview provides conditionPreview
            ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(contentPadding)
                    .statusBarsPadding().navigationBarsPadding()
            ) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (packHeader) {
                        val needsCancel = pendingTargetRequest != null && !commandPaletteVisible && !oneHandedTargetBarVisible
                        Box(Modifier.fillMaxWidth().padding(horizontal = 10.dp).height(combatMessageHeight), contentAlignment = Alignment.CenterStart) {
                            if (incomingThreats.isNotEmpty() || shieldCue != null || phaseCueVisible || recovering || message != null) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (incomingThreats.isNotEmpty() && state.authored.wedgedShield != null) {
                                        WardenSignal(vent = false, reducedMotion = systemReducedMotion)
                                    }
                                    Box(Modifier.weight(1f)) { notices() }
                                    if (needsCancel) {
                                        IconButton(onClick = { clearPendingRequest() }) {
                                            Icon(Icons.Filled.Close, contentDescription = "Cancel targeting", tint = Color.White)
                                        }
                                    } else pauseButton()
                                }
                            } else header()
                        }
                    } else {
                        header()
                        if (!isMobileLandscape) notices()
                    }
                }
                Spacer(Modifier.height(4.dp))

                val actionSlot: @Composable (Modifier) -> Unit = { modifier ->
                    // The dock is part of the layout even while its controls are hidden.
                    Box(
                        modifier.padding(horizontal = if (phoneBattle) 10.dp else 0.dp).height(actionPanelHeight).clipToBounds().testTag("combat-action-panel"),
                        contentAlignment = Alignment.BottomCenter,
                        content = { if (protectionHint == null) actions() }
                    )
                }
                val enemyStage: @Composable (Modifier) -> Unit = { modifier ->
                    Column(
                        modifier = modifier.fillMaxWidth()
                            .clipToBounds()
                            .graphicsLayer {
                                translationX = shakeOffset.value.x
                                translationY = shakeOffset.value.y
                                scaleX = hitStopZoom
                                scaleY = hitStopZoom
                            }
                    ) {
                        BoxWithConstraints(Modifier.fillMaxSize()) {
                            val formation: @Composable () -> Unit = {
                                EnemyRoster(
                                    enemies = enemies,
                                    combatantIds = enemyCombatantIds,
                                    combatState = state,
                                    activeId = activeId,
                                    selectedEnemyIds = displayedEnemySelection,
                                    labelBorderColor = accentColor,
                                    damageFx = damageFx,
                                    attackFx = attackHitFx,
                                    healFx = healFx,
                                    statusFx = statusFx,
                                    shieldBreakFx = shieldBreakFx,

                                    knockoutFx = knockoutFx,
                                    telegraphFx = telegraphFx,
                                    pendingEnemyKnockouts = pendingEnemyKnockouts,
                                    onEnemyTap = { handleEnemyTap(it) },
                                    onEnemyLongPress = {
                                        if (!combatLocked) {
                                            viewModel.inspectEnemy(it)
                                        }
                                    },
                                    atbMeters = atbMeters,
                                    lungeActorId = lungeActorId,
                                    lungeToken = lungeToken,
                                    missLungeActorId = missLungeActorId,
                                    missLungeToken = missLungeToken,
                                    onLungeFinished = viewModel::onLungeFinished,
                                    onMissLungeFinished = viewModel::onMissLungeFinished,
                                    showTargetPrompt = false,
                                    lungeStyle = lungeStyle,
                                    enemyAffinities = enemyAffinities,
                                    chargesByActor = chargesByActor,
                                    phoneBattle = phoneBattle,
                                    compactLabels = (phoneBattle && enemies.size >= 2) || shortStage || enemies.size > 3 ||
                                        (compactStage && soloBoss && hudTextScale > 1.15f),
                                    highlightedThreatSource = focusedPreparation?.sourceId,
                                    showInspectHint = !CombatInspectHintState.dismissed &&
                                        pendingTargetRequest == null &&
                                        inspectedEnemyId == null,
                                    turnRibbon = if (phoneBattle) {
                                        {
                                            AtbTurnOrderRibbon(
                                                party = playerParty,
                                                enemies = enemies,
                                                enemyCombatantIds = enemyCombatantIds,
                                                combatState = state,
                                                atbMeters = atbMeters,
                                                activeActorId = activeId,
                                                selectedEnemyIds = displayedEnemySelection,
                                                onAllyTap = { handlePartyMemberTap(it) },
                                                onEnemyTap = { handleEnemyTap(it) }
                                            )
                                        }
                                    } else null,
                                    onCombatantPositioned = { id, center -> actorCenters[id] = center }
                                )
                            }
                            val multipartReadouts: @Composable (List<String>) -> Unit = { ids ->
                                com.example.starborn.feature.combat.ui.components.MultipartEnemyStatus(
                                    state, ids, enemies, activeId, displayedEnemySelection, atbMeters, accentColor,
                                    chargesByActor = chargesByActor,
                                    enemyAffinities = enemyAffinities,
                                    onEnemyTap = ::handleEnemyTap,
                                    onEnemyLongPress = { if (!combatLocked) viewModel.inspectEnemy(it) }
                                )
                            }
                            BoxWithConstraints(Modifier.fillMaxSize()) {
                                if (phoneBattle) {
                                    formation()
                                } else {
                                    // Give the Walker the middle lane on short phones. Keep every
                                    // component at native text scale and in its own touch target.
                                    if ((sharedDeck || maxHeight < 180.dp) && titanFormation && orderedMultipartIds.size == 5) {
                                        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically) {
                                            @Composable fun side(first: Int) {
                                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    multipartReadouts(listOf(orderedMultipartIds[first]))
                                                    multipartReadouts(listOf(orderedMultipartIds[first + 1]))
                                                }
                                            }
                                            side(1)
                                            Column(Modifier.weight(1f)) {
                                                EnemyFormationViewport(Modifier.fillMaxWidth().weight(1f).testTag("combat-enemies"),
                                                    verticalPadding = 2.dp, content = formation)
                                                multipartReadouts(listOf(orderedMultipartIds.first()))
                                            }
                                            side(3)
                                        }
                                        return@BoxWithConstraints
                                    }
                                    val fitReadouts = multipart && !titanFormation && maxHeight < 180.dp && !sharedDeck
                                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        com.example.starborn.feature.combat.ui.components.EnemyFormationViewport(
                                            Modifier.fillMaxWidth().weight(1f).testTag("combat-enemies"),
                                            verticalBias = formationVerticalBias,
                                            verticalPadding = formationPadding,
                                            topPadding = if (soloBoss) 4.dp else formationPadding,
                                            compositionScale = if (titanFormation && !isMobileLandscape && !fitReadouts) 1.17f else 1f
                                        ) {
                                            if (fitReadouts) {
                                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    formation()
                                                    multipartReadouts(orderedMultipartIds)
                                                }
                                            } else {
                                                formation()
                                            }
                                        }
                                        if (multipart && !fitReadouts) multipartReadouts(orderedMultipartIds)
                                    }
                                }
                                if (pendingTargetRequest == null) {
                                    com.example.starborn.ui.combat.WardenHoldInsert(
                                        state, wide = false,
                                        modifier = Modifier.align(Alignment.TopStart).padding(4.dp)
                                            .width(minOf(100.dp, maxWidth * .22f, maxHeight * .38f))
                                    ) { path -> com.example.starborn.ui.background.rememberCachedAssetPainterOrNull(path) }
                                }
                            }
                            combatTutorial?.takeUnless { it.showsModal }?.let { tutorial ->
                                CombatTutorialOverlay(
                                    tutorial,
                                    viewModel.theme,
                                    highContrastMode,
                                    viewModel::onCombatTutorialContinue,
                                    viewModel::skipCombatTutorial,
                                    Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(
                                            top = if (phoneBattle) 54.dp else 2.dp,
                                            start = if (phoneBattle) 10.dp else 0.dp,
                                            end = if (phoneBattle) 10.dp else 0.dp
                                        )
                                        .zIndex(12f)
                                        .testTag("combat-tutorial-guidance")
                                )
                            }
                        }
                    }
                }
                val battlefield: @Composable (Modifier) -> Unit = { modifier ->
                    BoxWithConstraints(modifier.fillMaxWidth()) {
                        val dockHeight = if (isMobileLandscape || sharedDeck) 0.dp else actionPanelHeight
                        val sceneHeight = maxOf(maxHeight, 44.dp + partyRosterBottomClearance + dockHeight)
                        Column(Modifier.fillMaxWidth().verticalScroll(battleScrollState).height(sceneHeight)) {
                            Box(Modifier.weight(1f).fillMaxWidth()) {
                                Column(Modifier.fillMaxSize()) {
                                    enemyStage(Modifier.weight(1f))
                                    if (!isMobileLandscape && !sharedDeck) actionSlot(Modifier.fillMaxWidth())
                                }
                                if (!isMobileLandscape && !sharedDeck) {
                                    // The taller drawers open upward from the dock, above the party.
                                    Box(
                                        Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                                            .heightIn(max = drawerHeight),
                                        content = drawers
                                    )
                                }
                            }
                            val clearance = if (sharedDeck) maxOf(8.dp, actionPanelHeight - partyRosterBottomClearance + 12.dp) else if (phoneBattle) 4.dp else 8.dp
                            Spacer(Modifier.height(clearance))
                            PartyRoster(
                                party = playerParty,
                                combatState = state,
                                activeId = activeId,
                                damageFx = damageFx,
                                attackFx = attackHitFx,
                                healFx = healFx,
                                statusFx = statusFx,
                                shieldBreakFx = shieldBreakFx,

                                knockoutFx = knockoutFx,
                                supportFx = supportFx,
                                telegraphFx = telegraphFx,
                                onMemberTap = { handlePartyMemberTap(it) },
                                onInspectEffects = { inspectedCrewEffects = it },
                                allowNonReadySelection = allowAllySelection,
                                selectedAllyId = highlightedTarget?.combatant?.id?.takeIf { allowAllySelection && it !in enemyCombatantIds },
                                victoryEmotes = victoryEmotes,
                                atbMeters = atbMeters,
                                lungeActorId = lungeActorId,
                                lungeToken = lungeToken,
                                lungeStyle = lungeStyle,
                                onLungeFinished = viewModel::onLungeFinished,
                                lungeActorInProgress = lungeActorInProgress,
                                singleRow = crewSingleRow,
                                stackPortraits = phoneBattle,
                                compact = compactCrew,
                                highlightedThreatTargets = focusedPreparation?.targetIds.orEmpty(),
                                onCombatantPositioned = { id, center -> actorCenters[id] = center },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = if (phoneBattle) 10.dp else 0.dp)
                                    // Keep the field geometry fixed, without exposed slivers or tap targets.
                                    .layout { measurable, constraints ->
                                        val roster = measurable.measure(constraints)
                                        layout(roster.width, roster.height) {
                                            if (!coverParty) roster.placeRelative(0, 0)
                                        }
                                    }
                                    .onSizeChanged { partyRosterHeightPx = it.height }
                                    .testTag("combat-party")
                            )
                        }
                        if (sharedDeck) {
                            actionSlot(Modifier.align(Alignment.BottomCenter).fillMaxWidth())
                            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().heightIn(max = drawerHeight), content = drawers)
                        }
                    }
                }
                if (isMobileLandscape) {
                    Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.Bottom) {
                        battlefield(Modifier.weight(1f).fillMaxHeight())
                        actionSlot(Modifier.width(landscapePanelWidth))
                    }
                } else {
                    battlefield(Modifier.weight(1f))
                }
            }
            if (isMobileLandscape) {
                Box(
                    modifier = Modifier.align(Alignment.BottomEnd)
                        .statusBarsPadding().navigationBarsPadding().padding(contentPadding)
                        .width(landscapePanelWidth).heightIn(max = drawerHeight),
                    content = drawers
                )
            }
            if (stageProjectiles.isNotEmpty()) {
                StageProjectileOverlay(
                    projectiles = stageProjectiles,
                    modifier = Modifier.matchParentSize().zIndex(18f)
                )
            }
            }

            activeMaxCutIn?.let { cutIn ->
                MaxOverchargeCutInBanner(
                    cutIn = cutIn,
                    reducedMotion = systemReducedMotion,
                    suppressFlashes = effectiveSuppressFlashes,
                    onFinished = { finishedId ->
                        if (activeMaxCutIn?.id == finishedId) activeMaxCutIn = null
                    },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 56.dp)
                        .zIndex(32f)
                )
            }

            conditionPreview?.let { preview ->
                ConditionPreviewControls(
                    active = preview.effect,
                    onChoose = {
                        conditionPreview = preview.copy(
                            effect = it,
                            replay = preview.replay + 1,
                            visible = true
                        )
                    },
                    onClose = {
                        conditionPreviewAutoCycle = false
                        conditionPreview = null
                    },
                    isVisible = preview.visible,
                    autoCycle = conditionPreviewAutoCycle,
                    onReplayEnter = {
                        conditionPreview = preview.copy(
                            replay = preview.replay + 1,
                            visible = true
                        )
                    },
                    onPlayExit = {
                        conditionPreview = preview.copy(visible = false)
                    },
                    onPlayTick = {
                        conditionPreview = preview.copy(
                            visible = true,
                            tickReplay = preview.tickReplay + 1
                        )
                    },
                    onToggleAutoCycle = {
                        conditionPreviewAutoCycle = !conditionPreviewAutoCycle
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(contentPadding)
                        .padding(bottom = partyRosterBottomClearance)
                        .zIndex(30f)
                )
            }

            val retreatPolicy = viewModel.retreatPolicy()
            if (showCombatPause && !demoMode) {
                val canRetreatFromPause = retreatPolicy.allowed &&
                    !combatLocked &&
                    (retreatPolicy.canTriggerFromPauseAnytime || (menuActor != null && !menuActorCannotAct))
                val retreatHint = when {
                    !retreatPolicy.allowed -> retreatPolicy.unavailableReason
                    !retreatPolicy.canTriggerFromPauseAnytime && (menuActor == null || menuActorCannotAct) ->
                        "Retreat becomes available when an ally's turn is ready."
                    else -> null
                }
                CombatPauseOverlay(
                    feedbackLocation = viewModel.environmentalRoom?.title ?: viewModel.encounterRoomId,
                    feedbackQuest = viewModel.questTitle(environmentSession.trackedQuestId) ?: environmentSession.trackedQuestId,
                    playtestControls = if (showPlaytestControls) {
                        {
                            CombatPlaytestControls(
                                isOpMode = isOpMode,
                                onToggleOpMode = { viewModel.toggleOpMode() },
                                onInstaWin = {
                                    showCombatPause = false
                                    viewModel.instaWinBattle()
                                }
                            )
                            val previewEnemyId = highlightedTarget?.combatant?.id?.takeIf {
                                it in enemyCombatantIds && state.combatants[it]?.isAlive == true
                            } ?: enemyCombatantIds.firstOrNull { state.combatants[it]?.isAlive == true }
                            val previewCrewId = playerParty.firstOrNull { state.combatants[it.id]?.isAlive == true }?.id
                            val previewTargets = setOfNotNull(previewEnemyId, previewCrewId)
                            if ((com.example.starborn.BuildConfig.DEBUG || com.example.starborn.BuildConfig.IS_PLAYTEST_BUILD) &&
                                previewTargets.isNotEmpty()
                            ) {
                                TextButton(onClick = {
                                    clearPendingRequest()
                                    showSkillsDialog.value = false
                                    showItemsDialog.value = false
                                    showCombatPause = false
                                    conditionPreviewAutoCycle = false
                                    conditionPreview = ConditionArtPreview(
                                        effect = CombatConditionArt.FREEZE,
                                        replay = 0,
                                        targets = previewTargets,
                                        visible = true
                                    )
                                }) { Text("Preview status effects") }
                            }
                        }
                    } else null,
                    theme = viewModel.theme,
                    highContrastMode = highContrastMode,
                    largeTouchTargets = largeTouchTargets,
                    musicVolume = musicVolume,
                    sfxVolume = sfxVolume,
                    voiceVolume = voiceVolume,
                    suppressScreenshake = suppressScreenshake,
                    suppressFlashes = suppressFlashes,
                    disableHaptics = disableHaptics,
                    onMusicVolumeChange = onMusicVolumeChange,
                    onSfxVolumeChange = onSfxVolumeChange,
                    onVoiceVolumeChange = onVoiceVolumeChange,
                    onToggleScreenshakeDisabled = onToggleScreenshakeDisabled,
                    onToggleFlashesDisabled = onToggleFlashesDisabled,
                    onToggleHapticsDisabled = onToggleHapticsDisabled,
                    onToggleLargeTouchTargets = onToggleLargeTouchTargets,
                    oneHandedTargeting = oneHandedTargeting,
                    onToggleOneHandedTargeting = onToggleOneHandedTargeting,
                    onToggleHighContrast = onToggleHighContrast,
                    canRetreat = canRetreatFromPause,
                    retreatLabel = retreatPolicy.label,
                    retreatUnavailableHint = retreatHint,
                    onRetreat = {
                        showCombatPause = false
                        showSkillsDialog.value = false
                        showItemsDialog.value = false
                        pendingTargetRequest = null
                        pendingInstruction = null
                        if (retreatPolicy.requiresConfirmation) {
                            retreatConfirmFromPause = true
                            showRetreatConfirm = true
                        } else {
                            viewModel.attemptRetreat(allowWithoutTurn = retreatPolicy.canTriggerFromPauseAnytime)
                        }
                    },
                    onResume = { showCombatPause = false },
                    modifier = Modifier.zIndex(40f)
                )
            }
            if (showRetreatConfirm && !demoMode) {
                com.example.starborn.ui.components.StarbornDialog(
                    onDismissRequest = { showRetreatConfirm = false },
                    title = retreatPolicy.confirmTitle,
                    kicker = if (retreatPolicy.isSimulation) "Simulation" else "Combat Warning",
                    tone = com.example.starborn.ui.components.StarbornDialogTone.CORAL,
                    bodyText = retreatPolicy.confirmMessage,
                    actions = {
                        com.example.starborn.ui.components.StarbornDialogActionRow(
                            primaryLabel = retreatPolicy.label,
                            onPrimary = {
                                showRetreatConfirm = false
                                viewModel.attemptRetreat(
                                    allowWithoutTurn = retreatConfirmFromPause && retreatPolicy.canTriggerFromPauseAnytime
                                )
                            },
                            tone = com.example.starborn.ui.components.StarbornDialogTone.CORAL,
                            dismissLabel = "Stay in Battle",
                            onDismiss = { showRetreatConfirm = false }
                        )
                    }
                )
            }
            if (showRetreatOverlay) {
                CombatRetreatOverlay(isSimulation = retreatPolicy.isSimulation)
            }
            timedPromptState?.let { prompt ->
                TimedPromptOverlay(
                    prompt = prompt,
                    theme = viewModel.theme,
                    highContrastMode = highContrastMode,
                    onTap = viewModel::registerTimedPromptTap
                )
            }
            combatTutorial?.takeIf { it.showsModal }?.let { tutorial ->
                CombatTutorialOverlay(
                    tutorial = tutorial,
                    theme = viewModel.theme,
                    highContrastMode = highContrastMode,
                    onContinue = viewModel::onCombatTutorialContinue,
                    onSkip = viewModel::skipCombatTutorial,
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(22f)
                )
            }
            if (inspectedEnemyId != null && enemyState != null) {
                val livingEnemies = enemyEntries.filter { entry ->
                    val combatant = state.combatants[entry.second]
                    combatant == null || combatant.hp > 0
                }.ifEmpty { enemyEntries }
                val currentEnemyIdx = livingEnemies.indexOfFirst { it.second == focusEnemyCombatantId }.coerceAtLeast(0)
                EnemyInspectionSheet(
                    enemy = focusEnemy,
                    state = enemyState,
                    affinities = enemyAffinities[focusEnemyCombatantId].orEmpty(),
                    displayName = com.example.starborn.feature.combat.presentation.encounterCombatantName(state, focusEnemyCombatantId)
                        ?: focusEnemy.name,
                    onClose = { viewModel.dismissEnemyInspection() },
                    theme = viewModel.theme,
                    highContrastMode = highContrastMode,
                    enemyIndex = currentEnemyIdx,
                    enemyCount = livingEnemies.size,
                    incomingThreats = incomingThreats,
                    onInspectThreat = viewModel::inspectEnemy,
                    phase = state.authored.phases[focusEnemyCombatantId]?.let(::encounterPhase),
                    charges = chargesByActor[focusEnemyCombatantId].orEmpty(),
                    openingSummary = com.example.starborn.feature.combat.presentation.inspectOpeningSummary(
                        state, focusEnemyCombatantId,
                        incomingThreats.firstOrNull { it.actorId == focusEnemyCombatantId }?.shieldHint
                    ),
                    onPreviousEnemy = if (livingEnemies.size > 1) {
                        {
                            val prevIdx = if (currentEnemyIdx <= 0) livingEnemies.lastIndex else currentEnemyIdx - 1
                            viewModel.inspectEnemy(livingEnemies[prevIdx].second)
                        }
                    } else null,
                    onNextEnemy = if (livingEnemies.size > 1) {
                        {
                            val nextIdx = if (currentEnemyIdx >= livingEnemies.lastIndex) 0 else currentEnemyIdx + 1
                            viewModel.inspectEnemy(livingEnemies[nextIdx].second)
                        }
                    } else null,
                    modifier = Modifier.zIndex(25f)
                )
            }
            LaunchedEffect(inspectedEnemyId, state.outcome, enemyState?.isAlive) {
                if (state.outcome != null || enemyState?.isAlive == false) {
                    viewModel.dismissEnemyInspection()
                }
            }
            buildHint?.let { hint ->
                com.example.starborn.feature.combat.ui.components.CombatBuildHintOverlay(
                    title = hint.context ?: "Nova's build",
                    message = hint.message,
                    theme = viewModel.theme,
                    highContrastMode = highContrastMode,
                    onDismiss = viewModel::dismissBuildHint,
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(22f)
                )
            }
            val victoryPayload = pendingVictoryPayload
            if (victoryPayload != null) {
                victoryDialogStage?.let { stage ->
                    val portraitById = remember(playerParty) {
                        playerParty.associate { member -> member.id to member.miniIconPath }
                    }
                    VictoryDialog(
                        stage = stage,
                        payload = victoryPayload,
                        itemNameResolver = viewModel::itemDisplayName,
                        itemResolver = viewModel::rewardItem,
                        party = playerParty,
                        portraitById = portraitById,
                        highContrastMode = highContrastMode,
                        theme = viewModel.theme,
                        onContinue = { advanceVictoryDialog() }
                    )
                }
            }
            CinematicOverlayHost(
                state = cinematicPlayback?.toUiState(),
                onAdvance = { onAdvanceCinematic?.invoke() },
                onSkip = { onSkipCinematic?.invoke() },
                audioCuePlayer = audioCuePlayer,
                disableScreenshake = effectiveSuppressScreenshake,
                disableFlashes = effectiveSuppressFlashes,
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(80f)
            )

            if (isExiting) {
                CombatTransitionOverlay(
                    visible = true,
                    theme = viewModel.theme,
                    suppressFlashes = effectiveSuppressFlashes,
                    highContrastMode = highContrastMode,
                    mode = TransitionMode.QUICK_CLOSE,
                    mainText = "",
                    subText = "",
                    onFinished = { navController.popBackStack() },
                    modifier = Modifier.zIndex(100f)
                )
            }
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Preparing encounter...",
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.85f)
            )
        }
    }

    if (defeatReady) {
        CombatDefeatDialog(
            presentation = combatDefeatPresentation(
                session = environmentSession,
                enemyIds = viewModel.encounterEnemyIds,
                demoMode = demoMode,
                tutorialsEnabled = persistedEnvironmentSettings.tutorialsEnabled
            ),
            party = playerParty,
            highContrastMode = highContrastMode,
            reducedMotion = systemReducedMotion,
            theme = viewModel.theme,
            onFinished = {
                navController.previousBackStackEntry?.savedStateHandle?.set(
                    "combat_result",
                    CombatResultPayload(
                        outcome = CombatResultPayload.Outcome.DEFEAT,
                        enemyIds = viewModel.encounterEnemyIds,
                        sourcePartyId = viewModel.encounterSourcePartyId,
                        roomId = viewModel.encounterRoomId
                    )
                )
                navController.popBackStack()
            }
        )
    }

    CombatTransitionOverlay(
        visible = exitTransitionVisible,
        theme = viewModel.theme,
        suppressFlashes = effectiveSuppressFlashes,
        highContrastMode = highContrastMode,
        mode = TransitionMode.EXIT,
        mainText = "",
        subText = "",
        holdUntilReady = combatState == null,
        onFinished = { exitTransitionVisible = false },
        modifier = Modifier.zIndex(100f).testTag("combat-entry-transition")
    )
    }
}

@Composable
internal fun CombatImpactBanner(
    message: CombatBannerMessage?,
    hasInstruction: Boolean,
    persistent: Boolean = false,
    highContrastMode: Boolean,
    theme: Theme?,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false
) {
    if (message == null || message.primary.isBlank()) return
    val alpha = remember { Animatable(0f) }
    val offsetY = remember { Animatable(14f) }
    val scale = remember { Animatable(0.98f) }
    val glow = remember { Animatable(0f) }
    val lastId = remember { mutableStateOf<String?>(null) }
    val tagKey = remember(message.tags) { message.tags.joinToString("|") }

    LaunchedEffect(message.id, message.primary, message.secondary, tagKey, persistent) {
        val isNew = message.id != lastId.value
        if (isNew) {
            lastId.value = message.id
            alpha.snapTo(0f)
            offsetY.snapTo(14f)
            scale.snapTo(0.98f)
            glow.snapTo(0f)
            launch {
                offsetY.animateTo(0f, tween(durationMillis = 220, easing = FastOutSlowInEasing))
            }
            launch {
                scale.animateTo(1f, tween(durationMillis = 240, easing = FastOutSlowInEasing))
            }
            alpha.animateTo(1f, tween(durationMillis = 140, easing = LinearEasing))
        } else {
            if (alpha.value < 1f) {
                alpha.animateTo(1f, tween(durationMillis = 80, easing = LinearEasing))
            }
            glow.snapTo(1f)
            glow.animateTo(0f, tween(durationMillis = 320, easing = FastOutSlowInEasing))
        }
        if (!persistent) {
            val baseHoldMs = if (message.importance == CombatBannerImportance.IMPORTANT) 1700L else 1400L
            val holdMs = when {
                message.icon == CombatBannerIcon.OUTCOME -> 2200L
                message.icon == CombatBannerIcon.BURST -> 2000L
                message.tags.any { it.equals("KO", ignoreCase = true) } -> 2000L
                else -> baseHoldMs
            }
            delay(holdMs)
            alpha.animateTo(0f, tween(durationMillis = 200, easing = LinearEasing))
        }
    }

    if (alpha.value <= 0.001f) return
    val accent = bannerAccentColor(message.accent, theme)
    val tightMode = hasInstruction
    val icon = if (tightMode) null else bannerIcon(message.icon)
    val bannerShape = RoundedCornerShape(12.dp)
    val primaryStyle = MaterialTheme.typography.titleMedium.copy(
        fontSize = 15.sp,
        lineHeight = 19.sp,
        fontFamily = CombatNameFont,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.4.sp,
        shadow = Shadow(color = Color.Black, offset = Offset(1.5f, 1.5f), blurRadius = 2f)
    )
    val secondaryStyle = MaterialTheme.typography.bodyMedium.copy(
        color = Color(0xFFDCE7EE),
        fontWeight = FontWeight.Medium,
        shadow = Shadow(color = Color.Black, offset = Offset(1f, 1f), blurRadius = 1f)
    )

    @OptIn(ExperimentalLayoutApi::class)
    Surface(
        modifier = modifier
            .graphicsLayer {
                this.alpha = alpha.value
                translationY = offsetY.value
                scaleX = scale.value
                scaleY = scale.value
            }
            .fillMaxWidth(),
        color = Color(0xFF0A1120).copy(alpha = if (highContrastMode) 0.97f else 0.92f),
        shape = bannerShape,
        border = BorderStroke(1.dp, accent.copy(alpha = if (highContrastMode) 0.85f else 0.56f)),
        shadowElevation = 6.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .carbonTacticalChrome(
                    accent = accent,
                    cornerLength = 6.dp,
                    inset = 3.dp,
                    strokeWidth = 1.2.dp,
                    topRimAlpha = 0.78f,
                    bracketAlpha = 0.65f
                )
        ) {
            // Subtle Gradient Highlight
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.28f),
                                accent.copy(alpha = 0.05f),
                                Color.Transparent
                            ),
                            startX = 0f,
                            endX = 320f
                        ),
                        shape = bannerShape
                    )
            )

            Row(
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .heightIn(min = 24.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(accent)
                )

                if (WardenLockOn.isSignal(message.primary)) {
                    WardenSignal(message.primary == WardenLockOn.VENT, reducedMotion)
                } else if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (message.isPlayerActor) accent else Color.White,
                        modifier = Modifier
                            .size(20.dp)
                            .shadow(elevation = 3.dp, shape = CircleShape)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        itemVerticalAlignment = Alignment.CenterVertically
                    ) {
                        message.actorLabel?.takeIf { it.isNotBlank() }?.let { actor ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = accent.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = actor.uppercase(Locale.getDefault()),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = CombatNameFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        letterSpacing = 0.5.sp
                                    ),
                                    color = accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = message.primary,
                            style = primaryStyle,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    message.secondary?.takeIf { it.isNotBlank() }?.let { detail ->
                        Text(
                            text = detail,
                            style = secondaryStyle.copy(fontSize = 12.5.sp, lineHeight = 16.sp),
                            color = Color(0xFFDCE7EE),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

private fun bannerIcon(icon: CombatBannerIcon?): ImageVector? =
    when (icon) {
        null -> null
        CombatBannerIcon.ATTACK -> Icons.Rounded.Bolt
        CombatBannerIcon.SKILL -> Icons.Rounded.AutoAwesome
        CombatBannerIcon.ITEM -> Icons.Rounded.Inventory2
        CombatBannerIcon.SNACK -> Icons.Rounded.Restaurant
        CombatBannerIcon.GUARD -> Icons.Rounded.Shield
        CombatBannerIcon.RETREAT -> Icons.AutoMirrored.Rounded.ExitToApp
        CombatBannerIcon.HEAL -> Icons.Filled.CheckCircle
        CombatBannerIcon.STATUS -> Icons.Filled.Flag
        CombatBannerIcon.BURST -> Icons.Rounded.Whatshot
        CombatBannerIcon.OUTCOME -> Icons.Filled.EmojiEvents
        CombatBannerIcon.MISS -> Icons.Outlined.RadioButtonUnchecked
    }

private fun bannerAccentColor(accent: CombatBannerAccent, theme: Theme?): Color =
    when (accent) {
        CombatBannerAccent.DEFAULT -> themeColor(theme?.accent, Color(0xFF2D9CFF))
        CombatBannerAccent.MISS -> com.example.starborn.shared.combat.CombatElementPalette.MISS
        CombatBannerAccent.HEAL -> com.example.starborn.shared.combat.CombatElementPalette.HEAL
        CombatBannerAccent.BURN -> com.example.starborn.shared.combat.CombatElementPalette.BURN
        CombatBannerAccent.FREEZE -> com.example.starborn.shared.combat.CombatElementPalette.FREEZE
        CombatBannerAccent.SHOCK -> com.example.starborn.shared.combat.CombatElementPalette.SHOCK
        CombatBannerAccent.ACID -> com.example.starborn.shared.combat.CombatElementPalette.ACID
        CombatBannerAccent.SOURCE -> com.example.starborn.shared.combat.CombatElementPalette.SOURCE
        CombatBannerAccent.PHYSICAL -> com.example.starborn.shared.combat.CombatElementPalette.PHYSICAL
        CombatBannerAccent.NOVA -> combatSignatureColor("nova")
        CombatBannerAccent.ZEKE -> combatSignatureColor("zeke")
        CombatBannerAccent.ORION -> combatSignatureColor("orion")
        CombatBannerAccent.GHOST -> combatSignatureColor("gh0st")
        CombatBannerAccent.OLLIE -> combatSignatureColor("jed")
        CombatBannerAccent.ENEMY -> Color(0xFFFF786E)
    }

internal fun titleCaseName(name: String): String {
    val cleaned = name.replace('_', ' ').trim()
    if (cleaned.isEmpty()) return name
    return cleaned.split(' ')
        .filter { it.isNotBlank() }
        .joinToString(" ") { token ->
            val lower = token.lowercase(Locale.getDefault())
            lower.replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
            }
        }
}

private fun InventoryEntry.targetFilter(): TargetFilter? =
    when (com.example.starborn.feature.combat.presentation.CombatItemPresentation.targetRequirement(this)) {
        TargetRequirement.ENEMY -> TargetFilter.ENEMY
        TargetRequirement.ALLY -> TargetFilter.ALLY
        TargetRequirement.ANY -> TargetFilter.ANY
        TargetRequirement.NONE -> null
    }

private fun InventoryEntry.isBattleUsableItem(): Boolean =
    com.example.starborn.feature.combat.presentation.CombatItemPresentation.isUsable(this)

internal object CombatInspectHintState {
    var dismissed by mutableStateOf(false)
}
