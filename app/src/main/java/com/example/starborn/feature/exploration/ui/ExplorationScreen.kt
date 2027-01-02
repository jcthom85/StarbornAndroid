package com.example.starborn.feature.exploration.ui

import com.example.starborn.feature.exploration.viewmodel.ScriptedTravelStyle
import com.example.starborn.domain.audio.SoundPulse
import com.example.starborn.domain.audio.World2Cues
import com.example.starborn.domain.audio.World2Sound
import com.example.starborn.shared.puzzle.playChoicePreview
import com.example.starborn.navigation.ReportScreenAwake
import android.content.ContextWrapper
import android.view.KeyEvent as AndroidKeyEvent
import com.example.starborn.MainActivity
import com.example.starborn.ui.components.maestroTag
import com.example.starborn.shared.ui.typewriterText
import com.example.starborn.ui.cinematic.rememberCinematicAdvance

import com.example.starborn.ui.map.*
import com.example.starborn.ui.vfx.AndroidRoomEnvironmentalEffects
import com.example.starborn.ui.vfx.rememberEnvironmentalSettings

import com.example.starborn.feature.exploration.ui.components.*
import com.example.starborn.feature.exploration.ui.tabs.*
import com.example.starborn.feature.exploration.ui.hud.*
import com.example.starborn.feature.exploration.presentation.*
import com.example.starborn.feature.enemy.EnemyPresentationTier
import com.example.starborn.feature.enemy.aggressionCountdownLabel
import com.example.starborn.feature.enemy.enemyGroupCountLabel
import com.example.starborn.feature.enemy.enemyPresentationTier
import com.example.starborn.feature.enemy.explorationEnemyClusterWidthDp
import com.example.starborn.feature.enemy.explorationEnemyClusterWidthFactor
import com.example.starborn.feature.enemy.explorationEnemyMemberSizeDp
import com.example.starborn.feature.enemy.explorationEnemyOverlapFraction
import com.example.starborn.feature.enemy.explorationEnemySpriteScale
import com.example.starborn.feature.enemy.matchesAggressionParty
import com.example.starborn.feature.enemy.resolveRowHorizontalOffsets
import com.example.starborn.ui.combat.BossGold
import com.example.starborn.ui.combat.EliteAmber
import com.example.starborn.ui.combat.EnemyTierBadge
import com.example.starborn.domain.movement.EnemyAggressionState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.lerp as lerpColor

import androidx.annotation.DrawableRes
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.filled.Book
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.Animatable as CoreAnimatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.clip
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.VideogameAsset
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Phishing
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.rememberTextMeasurer
import com.example.starborn.feature.exploration.viewmodel.MapNodeExitUi
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.util.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import kotlin.math.roundToInt
import com.example.starborn.R
import com.example.starborn.domain.model.DialogueLine
import com.example.starborn.domain.cinematic.CinematicAdvanceMode
import com.example.starborn.domain.cinematic.CinematicBackdrop
import com.example.starborn.domain.cinematic.CinematicCameraMotion
import com.example.starborn.domain.cinematic.CinematicCaptionStyle
import com.example.starborn.domain.cinematic.CinematicInteractionKind
import com.example.starborn.domain.cinematic.CinematicTransition
import com.example.starborn.domain.cinematic.CinematicPresentation
import com.example.starborn.ui.cinematic.CarbonCinemaActionButton
import com.example.starborn.ui.cinematic.CarbonRoomSetpieceControls
import com.example.starborn.ui.cinematic.CarbonCinematicExitCurtain
import com.example.starborn.ui.cinematic.rememberCinematicExit
import com.example.starborn.ui.cinematic.introActionLabel
import com.example.starborn.ui.cinematic.CarbonCinemaAlertStrip
import com.example.starborn.ui.cinematic.CarbonCinemaDesign
import com.example.starborn.ui.cinematic.CarbonCinemaSubtitle
import com.example.starborn.ui.cinematic.CarbonCinemaTitlePlate
import com.example.starborn.ui.cinematic.CarbonCinematicVfxLayer
import com.example.starborn.ui.cinematic.CarbonHoldToSkipCapsule
import com.example.starborn.ui.cinematic.CarbonLocationPlate
import com.example.starborn.ui.cinematic.CarbonNarrationSlate
import com.example.starborn.ui.cinematic.CarbonTactileInteractionPrompt
import com.example.starborn.ui.cinematic.StasisSealAmbience
import com.example.starborn.ui.cinematic.rememberCinematicPanelPainter
import com.example.starborn.ui.haptics.HapticType
import com.example.starborn.ui.haptics.Haptics
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import com.example.starborn.domain.audio.AudioCommand
import com.example.starborn.domain.audio.AudioCueType
import com.example.starborn.domain.audio.AudioCuePlayer
import com.example.starborn.domain.inventory.GearRules
import com.example.starborn.domain.inventory.ItemUseResult
import com.example.starborn.domain.milestone.MilestoneEvent
import com.example.starborn.domain.model.ContainerAction
import com.example.starborn.domain.model.EventReward
import com.example.starborn.data.local.Theme
import com.example.starborn.domain.model.Room
import com.example.starborn.domain.model.isRoomServiceAction
import com.example.starborn.domain.model.RoomAction
import com.example.starborn.domain.model.RestStopAction
import com.example.starborn.domain.model.ShopAction
import com.example.starborn.domain.model.TinkeringAction
import com.example.starborn.domain.model.GenericAction
import com.example.starborn.domain.model.isFishingSpot
import com.example.starborn.domain.model.ToggleAction
import com.example.starborn.domain.model.TravelAction
import com.example.starborn.domain.model.TuningPuzzleAction
import com.example.starborn.domain.model.Equipment
import com.example.starborn.domain.model.Item
import com.example.starborn.domain.model.actionKey
import com.example.starborn.domain.model.serviceTag
import com.example.starborn.domain.theme.defaultWeatherForEnvironment
import com.example.starborn.domain.tutorial.TutorialEntry
import com.example.starborn.domain.tutorial.formattedTitle
import com.example.starborn.ui.background.rememberAssetPainter
import com.example.starborn.ui.background.rememberCachedAssetPainterOrNull
import com.example.starborn.ui.components.ItemTargetSelectionDialog
import com.example.starborn.ui.components.SaveLoadDialog
import com.example.starborn.ui.components.TargetSelectionOption
import com.example.starborn.ui.vfx.ThemeBandOverlay
import com.example.starborn.ui.vfx.VignetteOverlay
import com.example.starborn.ui.vfx.WeatherOverlay
import com.example.starborn.feature.exploration.viewmodel.ActionHintUi
import com.example.starborn.feature.exploration.viewmodel.BlockedPrompt
import com.example.starborn.feature.exploration.viewmodel.CinematicUiState
import com.example.starborn.feature.exploration.viewmodel.DialogueChoiceUi
import com.example.starborn.feature.exploration.viewmodel.DialogueUi
import com.example.starborn.feature.exploration.viewmodel.DirectionIndicatorStatus
import com.example.starborn.feature.exploration.viewmodel.DirectionIndicatorUi
import com.example.starborn.feature.exploration.viewmodel.EnemyCompositeIconUi
import com.example.starborn.feature.exploration.viewmodel.EnemyIconUi
import com.example.starborn.feature.exploration.viewmodel.ExplorationEvent
import com.example.starborn.feature.exploration.viewmodel.ExplorationUiState
import com.example.starborn.feature.exploration.viewmodel.ExplorationViewModel
import com.example.starborn.feature.exploration.viewmodel.LevelUpPrompt
import com.example.starborn.feature.exploration.viewmodel.InventoryPreviewItemUi
import com.example.starborn.feature.exploration.viewmodel.MilestoneBandUi
import com.example.starborn.feature.exploration.viewmodel.FullMapUiState
import com.example.starborn.feature.exploration.viewmodel.MinimapCellUi
import com.example.starborn.feature.exploration.viewmodel.MinimapService
import com.example.starborn.feature.exploration.viewmodel.MenuTab
import androidx.compose.ui.platform.LocalConfiguration
import com.example.starborn.feature.exploration.viewmodel.MinimapUiState
import com.example.starborn.feature.exploration.viewmodel.NarrationPrompt
import com.example.starborn.ui.components.StarbornDialogTone
import com.example.starborn.feature.exploration.viewmodel.PartyMemberDetailsUi
import com.example.starborn.feature.exploration.viewmodel.CharacterStatValueUi
import com.example.starborn.feature.exploration.viewmodel.PartyMemberStatusUi
import com.example.starborn.feature.exploration.viewmodel.PartyStatusUi
import com.example.starborn.feature.exploration.viewmodel.EventAnnouncementUi
import com.example.starborn.feature.exploration.viewmodel.QuestLogEntryUi
import com.example.starborn.feature.exploration.viewmodel.QuestSummaryUi
import com.example.starborn.feature.exploration.viewmodel.QuestDetailUi
import com.example.starborn.feature.exploration.viewmodel.QuestObjectiveUi
import com.example.starborn.feature.exploration.viewmodel.QuestStageDetailUi
import com.example.starborn.feature.exploration.viewmodel.ShopDialogueAction
import com.example.starborn.feature.exploration.viewmodel.ShopDialogueChoiceUi
import com.example.starborn.feature.exploration.viewmodel.ShopDialogueLineUi
import com.example.starborn.feature.exploration.viewmodel.ShopGreetingUi
import com.example.starborn.feature.exploration.viewmodel.TogglePromptUi
import com.example.starborn.feature.exploration.viewmodel.TuningPuzzleUi
import com.example.starborn.feature.exploration.viewmodel.VisualEnemyParty
import com.example.starborn.feature.exploration.viewmodel.SettingsUiState
import com.example.starborn.feature.exploration.viewmodel.SkillTreeBranchUi
import com.example.starborn.feature.exploration.viewmodel.SkillTreeNodeUi
import com.example.starborn.feature.exploration.viewmodel.SkillTreeOverlayUi
import com.example.starborn.feature.mainmenu.SaveSlotSummary
import android.text.format.DateUtils
import java.util.LinkedHashSet
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.text.buildString
import kotlinx.coroutines.delay
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import com.example.starborn.ui.background.rememberRoomBackgroundPainter
import java.util.Locale
import com.example.starborn.ui.events.UiEvent
import com.example.starborn.ui.events.UiEventBus
import com.example.starborn.ui.events.QuestBannerType
import com.example.starborn.ui.overlay.ProgressToastOverlay
import com.example.starborn.ui.overlay.FieldQuestNotice
import com.example.starborn.ui.overlay.QuestHudPalette
import com.example.starborn.ui.overlay.QuestDetailOverlay
import com.example.starborn.ui.theme.MinimapTextStyle
import com.example.starborn.ui.theme.themeColor
import kotlin.math.min
import com.example.starborn.feature.exploration.ui.components.SkillTreeOverlay
import com.example.starborn.feature.exploration.ui.components.GearSelectionDialog
import com.example.starborn.feature.exploration.ui.components.previewItemIconRes
import com.example.starborn.feature.exploration.ui.components.rememberItemIconPainter
import com.example.starborn.feature.exploration.ui.components.PartyMemberDetailsDialog
import com.example.starborn.feature.exploration.ui.components.EventAnnouncementOverlay
import com.example.starborn.feature.exploration.ui.components.TogglePromptDialog
import com.example.starborn.feature.crafting.CraftingViewModel
import com.example.starborn.feature.exploration.ui.tabs.TinkerTabContent
import com.example.starborn.feature.exploration.ui.tabs.InventoryTabContent
import com.example.starborn.feature.exploration.ui.tabs.JournalTabContent
import com.example.starborn.feature.exploration.ui.tabs.MapTabContent
import com.example.starborn.feature.exploration.ui.tabs.SettingsTabContent
import com.example.starborn.feature.exploration.ui.tabs.QuestJournalRow
import com.example.starborn.feature.exploration.ui.tabs.QuestJournalSectionCard
import com.example.starborn.feature.exploration.ui.tabs.QuestJournalToggle
import com.example.starborn.feature.exploration.ui.tabs.QuestJournalPage
import com.example.starborn.feature.exploration.ui.menu.LocalFieldMenuHighContrast
import com.example.starborn.feature.exploration.ui.menu.LocalFieldMenuLargeTargets
import com.example.starborn.feature.exploration.ui.menu.LocalModernFieldMenu
import com.example.starborn.feature.exploration.ui.menu.ModernFieldMenu
import com.example.starborn.feature.exploration.ui.menu.ModernPartyPage
import com.example.starborn.feature.exploration.ui.tabs.InventoryEquipmentPreview
import com.example.starborn.feature.exploration.ui.menu.FieldMenuDesign
import com.example.starborn.feature.exploration.ui.menu.MenuDetailKind

@Composable
fun ExplorationScreen(
    viewModel: ExplorationViewModel,
    audioCuePlayer: AudioCuePlayer,
    uiEventBus: UiEventBus,
    questPresentations: com.example.starborn.ui.events.QuestPresentationState,
    modifier: Modifier = Modifier,
    craftingViewModel: CraftingViewModel? = null,
    onEnemySelected: (List<String>, Boolean) -> Unit = { _, _ -> },
    onOpenTinkering: (String?) -> Unit = {},
    onOpenCooking: (String?) -> Unit = {},
    onOpenFieldKit: () -> Unit = {},
    onOpenFishing: (String?) -> Unit = {},
    onOpenArcade: (String) -> Unit = {},
    onOpenShop: (String) -> Unit = {},
    onReturnToHub: () -> Unit = {},
    onReturnToTitle: () -> Unit = {},
    onPlayAudio: (String) -> Unit = {},
    fxEvents: Flow<String>? = null,
    onDemoRootBack: (() -> Unit)? = null,
    hubAreaEntry: com.example.starborn.feature.exploration.viewmodel.AreaEntryUi? = null,
    onHubAreaEntryFinished: () -> Unit = {},
    isTestSession: Boolean = false,
    enableBetaCheckIn: Boolean = false,
    combatTransitionVisible: Boolean = false,
    returnReminderMenuAction: (@Composable (Boolean) -> Unit)? = null
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(craftingViewModel, uiState.settings.tutorialsEnabled) {
        craftingViewModel?.setTutorialsEnabled(uiState.settings.tutorialsEnabled)
    }
    val roomSetpiece = roomSetpiecePresentation(uiState)
    val bossBottomAllowance = if ("administrator_boss" in
        uiState.visualEnemyParties.singleOrNull()?.enemies.orEmpty()) 28.dp else 0.dp
    val areaEntry = uiState.areaEntry ?: hubAreaEntry
    var finishedAreaEntryId by rememberSaveable { mutableStateOf<Long?>(null) }
    val areaEntryActive = areaEntry != null && areaEntry.id != finishedAreaEntryId
    val areaEntryBlocking = areaEntryActive && areaEntry.firstVisit
    var areaEntryBackdropStrength by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(areaEntryActive) {
        if (!areaEntryActive) {
            areaEntryBackdropStrength = 0f
        }
    }
    val systemReducedMotion by com.example.starborn.ui.accessibility.rememberSystemReducedMotion()
    val effectiveDisableScreenshake = uiState.settings.disableScreenshake || systemReducedMotion
    val effectiveDisableFlashes = uiState.settings.disableFlashes || systemReducedMotion
    val effectiveReduceMotion = effectiveDisableScreenshake || effectiveDisableFlashes
    val areaArrivalScale by animateFloatAsState(
        targetValue = if (areaEntryBlocking && !effectiveReduceMotion) 1.022f else 1f,
        animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
        label = "areaArrivalScale"
    )
    val environmentSettings = rememberEnvironmentalSettings()
    val environmentMemory = remember { com.example.starborn.domain.environment.EnvironmentalSceneMemory() }
    val environmentSession by viewModel.environmentalSession.collectAsStateWithLifecycle()
    val environmentRooms=remember(viewModel) { viewModel.environmentalAssets.loadRooms().associateBy { it.id } }
    var pendingModMove by remember { mutableStateOf<com.example.starborn.domain.inventory.ModTransferRequest?>(null) }
    pendingModMove?.let { request ->
        com.example.starborn.feature.crafting.ui.ModTransferDialog(request, uiState.inventoryPreview.firstOrNull { it.id == request.itemId }?.name ?: request.itemId.replace('_', ' '), { pendingModMove = null }) { source ->
            pendingModMove = null
            viewModel.requestEquipInventoryMod(request.target.slotId, request.itemId, request.target.characterId, source)
        }
    }
    var pendingInventoryItem by remember { mutableStateOf<InventoryPreviewItemUi?>(null) }
    var showInventoryTargetDialog by remember { mutableStateOf(false) }
    var pendingMealReplacement by remember { mutableStateOf<InventoryPreviewItemUi?>(null) }
    var replacingMeal by remember { mutableStateOf(false) }
    val fxBursts = remember { mutableStateListOf<UiFxBurst>() }
    var saveLoadMode by remember { mutableStateOf<String?>(null) } // "save" or "load"
    var saveDialogBusy by remember { mutableStateOf(false) }
    var walkthroughVisible by rememberSaveable { mutableStateOf(false) }
    var slotSummaries by remember { mutableStateOf<List<SaveSlotSummary>>(emptyList()) }
    var debugWeatherOverride by remember { mutableStateOf<String?>(null) }
    var environmentalPreview by remember { mutableStateOf(false) }
    var importantQuestPopupVisible by remember { mutableStateOf(false) }
    var restRecoveryNotice by remember { mutableStateOf<ExplorationEvent.RestRecovered?>(null) }
    var restExitRequested by remember { mutableStateOf(false) }
    val weatherCycles = remember {
        listOf(null, "dust", "rain", "storm", "snow", "cave_drip", "starfall", "steam", "fog", "gas", "resonance", "sparks")
    }
    var approachingCombat by remember { mutableStateOf(false) }
    val hostileApproachScale by animateFloatAsState(
        targetValue = if (approachingCombat && !effectiveReduceMotion) 1.045f else 1f,
        animationSpec = tween(240, easing = FastOutSlowInEasing),
        label = "hostileApproach"
    )
    val gateReveal = com.example.starborn.ui.exploration.rememberTempleGateReveal(
        uiState.currentRoom?.id, uiState.roomState["temple_open"] == true, effectiveDisableScreenshake)
    val gateRevealActive = gateReveal.active
    val scriptedTravelActive = uiState.roomTransition?.scriptedStyle != null
    val cinematicExit = rememberCinematicExit(
        uiState.cinematic?.sceneId,
        viewModel::fadeMusicForCinematicExit,
        viewModel::revealMusicAfterCinematic
    )
    val coroutineScope = rememberCoroutineScope()
    var showQuestPeek by remember { mutableStateOf(false) }
    val blockingOverlayActive = showQuestPeek || scriptedTravelActive || cinematicExit.active || uiState.gladeBallAnimating || gateRevealActive || areaEntryBlocking || environmentalPreview || restRecoveryNotice != null ||
        walkthroughVisible || uiState.isMenuOverlayVisible ||
            uiState.blockedPrompt != null || uiState.roomActionsVisible || uiState.roomObjectOffer != null || uiState.togglePrompt != null ||
            uiState.tuningPuzzle != null ||
            uiState.activeDialogue != null ||
            uiState.shopGreeting != null ||
            uiState.narrationPrompt != null ||
            uiState.cinematic != null ||
            uiState.skillTreeOverlay != null ||
            uiState.partyMemberDetails != null ||
            uiState.prompt != null ||
            uiState.isMilestoneGalleryVisible || uiState.isCatchLogVisible || uiState.astraFacility != null || uiState.isAstraRecreationVisible ||
            uiState.eventAnnouncement != null ||
            uiState.levelUpPrompt != null ||
            uiState.isQuestLogVisible ||
            uiState.isMapLegendVisible ||
            uiState.tutorialState.current != null
    val questDetailBlockingOverlayActive =
        scriptedTravelActive || cinematicExit.active || gateRevealActive || uiState.gladeBallAnimating || restRecoveryNotice != null || walkthroughVisible || uiState.isMenuOverlayVisible ||
            uiState.blockedPrompt != null || uiState.roomActionsVisible || uiState.roomObjectOffer != null || uiState.togglePrompt != null ||
            uiState.tuningPuzzle != null ||
            uiState.activeDialogue != null ||
            uiState.shopGreeting != null ||
            uiState.narrationPrompt != null ||
            uiState.cinematic != null ||
            uiState.skillTreeOverlay != null ||
            uiState.partyMemberDetails != null ||
            uiState.isMilestoneGalleryVisible || uiState.isCatchLogVisible || uiState.astraFacility != null || uiState.isAstraRecreationVisible ||
            uiState.eventAnnouncement != null ||
            uiState.levelUpPrompt != null ||
            uiState.isQuestLogVisible ||
            uiState.isMapLegendVisible ||
            uiState.prompt != null ||
            uiState.tutorialState.current != null

    val queuedNotice = explorationNotice(uiState,
        externalModal = scriptedTravelActive || cinematicExit.active || gateRevealActive || areaEntryBlocking || environmentalPreview || restRecoveryNotice != null || walkthroughVisible ||
            saveLoadMode != null || showInventoryTargetDialog)

    LaunchedEffect(scriptedTravelActive, cinematicExit.active, importantQuestPopupVisible, areaEntryBlocking, environmentalPreview, restRecoveryNotice, walkthroughVisible,
        saveLoadMode, showInventoryTargetDialog) {
        viewModel.setNoticePresentationBlocked("android-presentation",
            scriptedTravelActive || cinematicExit.active || importantQuestPopupVisible || areaEntryBlocking || environmentalPreview || restRecoveryNotice != null ||
                walkthroughVisible || saveLoadMode != null || showInventoryTargetDialog)
    }
    DisposableEffect(viewModel) {
        onDispose { viewModel.setNoticePresentationBlocked("android-presentation", false) }
    }

    val explorationLifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(viewModel, explorationLifecycle) {
        explorationLifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.setExplorationVisible(true)
            try {
                kotlinx.coroutines.awaitCancellation()
            } finally {
                viewModel.setExplorationVisible(false)
            }
        }
    }

    val eventWorldId by rememberUpdatedState(uiState.currentWorld?.id)
    // Keep collecting across warps so the destination's audio commands reach the player.
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ExplorationEvent.EnterCombat -> {
                    if (!event.isAmbush && eventWorldId == "world_2") {
                        approachingCombat = true
                        viewModel.setExplorationInteractionBlocked(true)
                        delay(200L)
                    }
                    onEnemySelected(event.enemyIds, event.isAmbush)
                    approachingCombat = false
                }
                is ExplorationEvent.PlayCinematic -> Unit
                is ExplorationEvent.ShowMessage -> Unit
                is ExplorationEvent.ShowToast -> uiEventBus.tryEmit(
                    UiEvent.ShowToast(
                        id = event.id,
                        text = event.message
                    )
                )
                is ExplorationEvent.RewardGranted -> viewModel.showStatusMessage(formatRewardMessage(event.reward))
                is ExplorationEvent.ItemGranted -> Unit
                is ExplorationEvent.XpGained -> viewModel.showStatusMessage("Gained ${event.amount} XP")
                is ExplorationEvent.QuestAdvanced -> viewModel.showStatusMessage("${event.questId ?: "Quest"} advanced")
                is ExplorationEvent.QuestUpdated -> viewModel.showStatusMessage("Quest log updated")
                is ExplorationEvent.RoomStateChanged -> viewModel.showStatusMessage(formatRoomStateMessage(event.stateKey, event.value))
                is ExplorationEvent.SpawnEncounter -> viewModel.showStatusMessage("Encounter ${event.encounterId ?: "unknown"} triggered")
                is ExplorationEvent.BeginNode -> Unit
                is ExplorationEvent.TutorialRequested -> Unit
                is ExplorationEvent.GroundItemSpawned -> viewModel.showStatusMessage(event.message)
                is ExplorationEvent.RoomSearchUnlocked -> viewModel.showStatusMessage(event.note ?: "A hidden stash is now accessible")
                is ExplorationEvent.ItemUsed -> viewModel.showStatusMessage(event.message ?: formatItemUseResult(event.result))
                is ExplorationEvent.RestRecovered -> {
                    restExitRequested = false
                    restRecoveryNotice = event
                }
                is ExplorationEvent.OpenTinkering -> {
                    if (event.recipeId != null && craftingViewModel != null) {
                        craftingViewModel.autoFill(requireNotNull(event.recipeId))
                        viewModel.openMenuOverlay(MenuTab.FIELD_KIT)
                    } else onOpenTinkering(event.sourceId)
                }
                is ExplorationEvent.OpenCooking -> onOpenCooking(event.sourceId)
                is ExplorationEvent.OpenFishing -> onOpenFishing(event.zoneId)
                is ExplorationEvent.OpenArcade -> onOpenArcade(event.cabinetId)
                is ExplorationEvent.OpenShop -> onOpenShop(event.shopId)
                is ExplorationEvent.CombatOutcome -> viewModel.showStatusMessage(event.message)
                is ExplorationEvent.AudioCommands -> audioCuePlayer.execute(event.commands)
                is ExplorationEvent.AudioSettingsChanged -> {
                    audioCuePlayer.setUserMusicGain(event.musicVolume)
                    audioCuePlayer.setUserSfxGain(event.sfxVolume)
                    audioCuePlayer.setUserVoiceGain(event.voiceVolume)
                }
                is ExplorationEvent.TriggerVisualFx -> {
                    val visual = fxVisualInfo(event.fxId)
                    val message = event.message ?: visual.label
                    fxBursts += UiFxBurst(System.nanoTime(), message, visual.color)
                }
                is ExplorationEvent.ReturnToHub -> onReturnToHub()
            }
        }
    }


    LaunchedEffect(fxEvents) {
        fxEvents?.let { stream ->
            stream.collect { fxId ->
                val visual = fxVisualInfo(fxId)
                fxBursts += UiFxBurst(System.nanoTime(), visual.label, visual.color)
            }
        }
    }

    val fieldMenuVisibility = remember { MutableTransitionState(false) }
    fieldMenuVisibility.targetState = uiState.isMenuOverlayVisible

    var deferredCraftItemId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(uiState.isMenuOverlayVisible) {
        if (!uiState.isMenuOverlayVisible) {
            pendingMealReplacement = null
            replacingMeal = false
            pendingInventoryItem = null
            showInventoryTargetDialog = false
            craftingViewModel?.dismissFeedback()
            deferredCraftItemId?.let { pendingId ->
                deferredCraftItemId = null
                viewModel.onTinkeringCrafted(pendingId)
            }
        }
    }

    LaunchedEffect(craftingViewModel) {
        craftingViewModel?.craftResults?.collect { outcome ->
            val itemId = outcome.itemId
            if (itemId.equals("functional_cryo_inductor", ignoreCase = true) &&
                craftingViewModel.uiState.value.finishedBuild?.itemId.equals(itemId, ignoreCase = true)
            ) {
                deferredCraftItemId = itemId
            } else {
                viewModel.onTinkeringCrafted(itemId)
            }
        }
    }
    LaunchedEffect(craftingViewModel) {
        craftingViewModel?.buildDismissed?.collect { dismissedId ->
            if (deferredCraftItemId.equals(dismissedId, ignoreCase = true)) {
                deferredCraftItemId = null
                viewModel.onTinkeringCrafted(dismissedId)
            }
        }
    }

    val menuPartyMembers = uiState.partyStatus.members
    val beginInventoryUse: (InventoryPreviewItemUi, Boolean) -> Unit = { item, replace ->
        val effect = item.effect
        if (effect == null) {
            viewModel.showStatusMessage("${item.name} can't be used right now.")
        } else {
            val targetMode = effect.target?.lowercase(Locale.getDefault()) ?: "any"
            if (targetMode in listOf("party", "all_allies") || menuPartyMembers.isEmpty()) {
                viewModel.useInventoryItem(item.id, null, replaceMeal = replace)
            } else {
                pendingInventoryItem = item
                replacingMeal = replace
                showInventoryTargetDialog = true
            }
        }
    }
    val onUsePreviewItem: (InventoryPreviewItemUi) -> Unit = { item ->
        if (viewModel.isPreparedMeal(item.id) && uiState.activeMeal != null) pendingMealReplacement = item
        else beginInventoryUse(item, false)
    }

    val swipeThresholdPx = with(LocalDensity.current) { 72.dp.toPx() }
    var dragDelta by remember { mutableStateOf(Offset.Zero) }

    val keyboardFocusRequester = remember { FocusRequester() }

    val resolvedBackgroundPath = resolveRoomBackground(uiState)
    val backgroundPainter = rememberRoomBackgroundPainter(resolvedBackgroundPath)
    com.example.starborn.ui.background.PrefetchRoomBackgrounds(
        remember(uiState.currentRoom?.id, uiState.completedMilestones, uiState.astraBerthRoomId, uiState.astraTransitTitle) {
            buildList {
                uiState.currentRoom?.connections?.values.orEmpty().mapNotNullTo(this) { id ->
                    environmentRooms[id]?.let { next -> resolveRoomBackground(uiState.copy(currentRoom = next, roomState = emptyMap())) }
                }
                if (uiState.currentRoom?.id == "astra_bridge") {
                    add("images/rooms/astra/bridge_flight.webp")
                    add("images/rooms/astra/bridge_shutters.webp")
                }
            }
        }
    )
    val roomTransition = uiState.roomTransition
    val outgoingBackgroundPath = roomTransition?.fromBackgroundImage
    var roomTransitionActive by remember { mutableStateOf(false) }
    val roomTransitionProgress = remember(roomTransition?.id) {
        CoreAnimatable(if (roomTransition == null) 1f else 0f)
    }
    val roomTransitionSettled by remember(roomTransitionProgress) {
        derivedStateOf { roomTransitionProgress.value >= 0.999f }
    }
    val roomTransitionInProgress = roomTransitionActive || !roomTransitionSettled
    val patrolInteractionBlocked = blockingOverlayActive || importantQuestPopupVisible || approachingCombat ||
        combatTransitionVisible || roomTransitionInProgress
    LaunchedEffect(viewModel, patrolInteractionBlocked) {
        viewModel.setExplorationInteractionBlocked(patrolInteractionBlocked)
    }

    val outgoingBackgroundPainter = rememberRoomBackgroundPainter(outgoingBackgroundPath)
    val readBackdropProgress: () -> Float = {
        val raw = roomTransitionProgress.value
        if (scriptedTravelActive) {
            if (raw < .5f) 0f else 1f
        } else {
            raw
        }
    }

    val context = LocalContext.current
    LaunchedEffect(roomTransition?.id) {
        roomTransition ?: return@LaunchedEffect
        roomTransitionActive = true
        try {
            val style = roomTransition.scriptedStyle
            val boarding = style == ScriptedTravelStyle.ASTRA_BOARDING && "w2_mq05" in uiState.activeQuests
            if (style == null) {
                val surface = World2Sound.surface(roomTransition.toRoomId, uiState.roomState["sluice_drained"] == true)
                val stepCue = surface?.cue ?: com.example.starborn.domain.audio.AudioRouter.resolveRoomStepCue(
                    roomId = roomTransition.toRoomId,
                    env = uiState.currentRoom?.env,
                    weather = uiState.currentRoom?.weather
                )
                stepCue?.let { cueId ->
                    val enabled = !uiState.settings.disableHaptics
                    if (surface?.click == true) Haptics.mechanicalClick(context, surface.touch, enabled)
                    else Haptics.microTick(context, surface?.touch ?: .22f, enabled)
                    val stepPan = com.example.starborn.domain.audio.AudioRouter.directionToStereoPan(roomTransition.direction)
                    val stepPitch = 0.96f + kotlin.random.Random.nextFloat() * 0.08f
                    audioCuePlayer.execute(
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
                roomTransitionProgress.animateTo(1f, tween(280, easing = FastOutSlowInEasing))
            } else {
                com.example.starborn.ui.exploration.animateScriptedTravel(roomTransitionProgress, style,
                    uiState.settings.disableScreenshake, { cue ->
                        if (boarding) audioCuePlayer.execute(World2Cues.boarding(cue))
                        else audioCuePlayer.play(cue)
                    }) {
                    viewModel.onScriptedRoomRevealed(roomTransition.id)
                }
                viewModel.onScriptedTravelFinished(roomTransition.id)
            }
        } finally {
            roomTransitionActive = false
        }
    }
    val actionAccentColor = themeColor(uiState.theme?.accent, Color(0xFF80E0FF))
    val fadeCommand = uiState.fadeOverlay
    val fadeOverlayAnim = remember(uiState.forceBlackScreen) {
        CoreAnimatable(if (uiState.forceBlackScreen) 1f else 0f)
    }

    LaunchedEffect(fadeCommand?.id) {
        val command = fadeCommand ?: return@LaunchedEffect
        fadeOverlayAnim.snapTo(command.fromAlpha)
        fadeOverlayAnim.animateTo(
            targetValue = command.toAlpha,
            animationSpec = tween(durationMillis = command.durationMillis)
        )
        viewModel.onFadeOverlayFinished(command.id)
    }

    var showExitConfirmDialog by remember { mutableStateOf(false) }
    val betaPrefs = remember(context) {
        context.getSharedPreferences("studio_launch", android.content.Context.MODE_PRIVATE)
    }
    var betaSector9CheckInSeen by remember(betaPrefs) {
        mutableStateOf(betaPrefs.getBoolean("beta_sector9_checkin_seen", false))
    }
    var showBetaSector9CheckIn by remember { mutableStateOf(false) }
    val canShowSector9CheckIn = enableBetaCheckIn &&
        com.example.starborn.BuildConfig.ENABLE_FEEDBACK &&
        !isTestSession &&
        !betaSector9CheckInSeen &&
        !showBetaSector9CheckIn &&
        uiState.currentWorld?.id == "world_2" &&
        !uiState.isLoading &&
        !blockingOverlayActive &&
        !importantQuestPopupVisible &&
        !roomTransitionInProgress &&
        !combatTransitionVisible &&
        !approachingCombat &&
        saveLoadMode == null &&
        !showInventoryTargetDialog &&
        !showExitConfirmDialog
    LaunchedEffect(canShowSector9CheckIn) {
        if (!canShowSector9CheckIn) return@LaunchedEffect
        delay(1200L)
        if (betaPrefs.getBoolean("beta_sector9_checkin_seen", false)) {
            betaSector9CheckInSeen = true
            return@LaunchedEffect
        }
        betaPrefs.edit().putBoolean("beta_sector9_checkin_seen", true).apply()
        betaSector9CheckInSeen = true
        showBetaSector9CheckIn = true
    }

    val openFieldMenuImmediately = remember(audioCuePlayer, viewModel) {
        { defaultTab: MenuTab? ->
            audioCuePlayer.execute(
                listOf(
                    com.example.starborn.domain.audio.AudioCommand.SetMuffle(
                        type = com.example.starborn.domain.audio.AudioCueType.MUSIC,
                        amount = 0.78f,
                        fadeMs = 65L
                    )
                )
            )
            viewModel.openMenuOverlay(defaultTab)
        }
    }

    LaunchedEffect(uiState.isMenuOverlayVisible) {
        audioCuePlayer.execute(
            listOf(
                com.example.starborn.domain.audio.AudioCommand.SetMuffle(
                    type = com.example.starborn.domain.audio.AudioCueType.MUSIC,
                    amount = if (uiState.isMenuOverlayVisible) 0.78f else 0f,
                    fadeMs = if (uiState.isMenuOverlayVisible) 65L else 110L
                )
            )
        )
    }
    DisposableEffect(audioCuePlayer) {
        onDispose {
            audioCuePlayer.execute(
                listOf(
                    com.example.starborn.domain.audio.AudioCommand.SetMuffle(
                        type = com.example.starborn.domain.audio.AudioCueType.MUSIC,
                        amount = 0f,
                        fadeMs = 120L
                    )
                )
            )
        }
    }

    val isAnyOverlayOpen = restRecoveryNotice != null || uiState.isMenuOverlayVisible ||
        uiState.isTapeDeckVisible ||
        uiState.isSimulationDeckVisible ||
        uiState.isAstraNavConsoleVisible ||
        uiState.showBurgQuestAstraExitDialog ||
        uiState.isMilestoneGalleryVisible || uiState.isCatchLogVisible || uiState.astraFacility != null || uiState.isAstraRecreationVisible ||
        uiState.isQuestLogVisible ||
        uiState.skillTreeOverlay != null ||
        uiState.blockedPrompt != null || uiState.roomActionsVisible || uiState.roomObjectOffer != null || uiState.togglePrompt != null ||
        uiState.tuningPuzzle != null ||
        uiState.narrationPrompt != null ||
        uiState.prompt != null ||
        saveLoadMode != null ||
        showExitConfirmDialog ||
        showInventoryTargetDialog
    val keyboardNavigationReady = !blockingOverlayActive && !isAnyOverlayOpen &&
        !roomTransitionInProgress && !importantQuestPopupVisible && !uiState.isLoading &&
        !approachingCombat && !combatTransitionVisible
    val keepScreenAwake = when {
        uiState.isTapeDeckVisible -> uiState.playingTapeId != null && !uiState.isTapePaused
        uiState.isSimulationDeckVisible || uiState.isMenuOverlayVisible -> false
        uiState.isAstraNavConsoleVisible -> uiState.astraTransitTitle != null
        uiState.cinematic != null || cinematicExit.active || scriptedTravelActive -> true
        uiState.activeDialogue != null || queuedNotice == ExplorationNotice.NARRATION -> true
        uiState.tuningPuzzle != null || uiState.gladeBallAnimating -> true
        else -> !isAnyOverlayOpen && !walkthroughVisible
    }
    ReportScreenAwake(keepScreenAwake)
    fun handleMovementKey(event: AndroidKeyEvent): Boolean {
        if (roomSetpiece != null || !keyboardNavigationReady || event.action != AndroidKeyEvent.ACTION_DOWN ||
            !event.hasNoModifiers()) return false
        val direction = when (event.keyCode) {
            AndroidKeyEvent.KEYCODE_W, AndroidKeyEvent.KEYCODE_DPAD_UP -> "north"
            AndroidKeyEvent.KEYCODE_S, AndroidKeyEvent.KEYCODE_DPAD_DOWN -> "south"
            AndroidKeyEvent.KEYCODE_A, AndroidKeyEvent.KEYCODE_DPAD_LEFT -> "west"
            AndroidKeyEvent.KEYCODE_D, AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> "east"
            else -> return false
        }
        val target = uiState.availableConnections.keys.firstOrNull { it.equals(direction, ignoreCase = true) }
            ?: return false
        if (event.repeatCount == 0) viewModel.travel(target)
        return true
    }

    fun inspectWithFeedback(action: RoomAction) {
        if (!uiState.settings.disableHaptics) {
            when {
                uiState.actionHints[action.actionKey()]?.locked == true -> Haptics.rejectDouble(context)
                (action as? GenericAction)?.actionEvent == "w1_mq01_cut_test_power" -> Haptics.lockIn(context)
                action is ToggleAction -> Haptics.mechanicalClick(context)
                action !is TravelAction -> Haptics.microTick(context, scale = 0.36f)
            }
        }
        viewModel.inspectRoomAction(action)
    }
    val activity = remember(context) {
        generateSequence(context) { (it as? ContextWrapper)?.baseContext }
            .filterIsInstance<MainActivity>().firstOrNull()
    }
    val movementKeys by rememberUpdatedState(::handleMovementKey)
    LaunchedEffect(activity, explorationLifecycle) {
        if (activity == null) return@LaunchedEffect
        explorationLifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            // Route room movement even when the Compose exploration root has lost keyboard focus.
            val handler: (AndroidKeyEvent) -> Boolean = { movementKeys(it) }
            activity.explorationMovementKeys = handler
            try {
                kotlinx.coroutines.awaitCancellation()
            } finally {
                if (activity.explorationMovementKeys === handler) activity.explorationMovementKeys = null
            }
        }
    }
    LaunchedEffect(viewModel, keyboardNavigationReady) {
        if (keyboardNavigationReady) {
            // A dialog can dispose its focused node a frame after it closes.
            withFrameNanos { }
            keyboardFocusRequester.requestFocus()
        }
    }

    fun handleExplorationBack(allowTitleExit: Boolean = false) {
        when {
            scriptedTravelActive || areaEntryBlocking || cinematicExit.active -> Unit
            restRecoveryNotice != null -> restExitRequested = true
            showExitConfirmDialog -> showExitConfirmDialog = false
            environmentalPreview -> environmentalPreview = false
            uiState.showBurgQuestAstraExitDialog -> viewModel.dismissBurgQuestAstraExitDialog()
            saveLoadMode != null -> { if (!saveDialogBusy) saveLoadMode = null }
            showInventoryTargetDialog -> {
                showInventoryTargetDialog = false
                pendingInventoryItem = null
            }
            uiState.isTapeDeckVisible -> viewModel.dismissTapeDeck()
            uiState.isSimulationDeckVisible -> viewModel.dismissSimulationDeck()
            uiState.isAstraNavConsoleVisible -> viewModel.dismissAstraNavConsole()
            uiState.isAstraRecreationVisible -> viewModel.closeAstraRecreation()
            uiState.astraFacility != null -> viewModel.closeAstraFacility()
            uiState.isCatchLogVisible -> viewModel.closeCatchLog()
            uiState.isMilestoneGalleryVisible -> viewModel.closeMilestoneGallery()
            showQuestPeek -> showQuestPeek = false
            uiState.isMapLegendVisible -> viewModel.closeMapLegend()
            uiState.isQuestLogVisible -> viewModel.closeQuestLog()
            uiState.questDetail != null -> viewModel.closeQuestDetails()
            uiState.partyMemberDetails != null -> viewModel.closePartyMemberDetails()
            uiState.skillTreeOverlay != null -> viewModel.closeSkillTreeOverlay()
            queuedNotice == ExplorationNotice.ANNOUNCEMENT -> viewModel.dismissEventAnnouncement()
            uiState.levelUpPrompt != null && canPresentLevelUp(uiState, restRecoveryNotice != null) -> viewModel.dismissLevelUpPrompt()
            uiState.shopGreeting != null -> viewModel.dismissShopGreeting()
            uiState.blockedPrompt != null -> viewModel.dismissBlockedPrompt()
            uiState.roomObjectOffer != null -> viewModel.dismissRoomObject()
            uiState.roomActionsVisible -> viewModel.dismissRoomActions()
            uiState.togglePrompt != null -> viewModel.dismissTogglePrompt()
            uiState.tuningPuzzle != null -> viewModel.dismissTuningPuzzle()
            queuedNotice == ExplorationNotice.NARRATION -> { if (uiState.narrationPrompt?.tapToDismiss == true) viewModel.dismissNarration() }
            queuedNotice == ExplorationNotice.PROMPT -> viewModel.dismissPrompt(uiState.prompt?.id)
            uiState.isMenuOverlayVisible -> viewModel.closeMenuOverlay()
            else -> if (!blockingOverlayActive && !roomTransitionInProgress && !importantQuestPopupVisible && !uiState.isLoading) {
                when {
                    onDemoRootBack != null -> onDemoRootBack()
                    uiState.canReturnToHub -> viewModel.requestReturnToHub()
                    allowTitleExit -> showExitConfirmDialog = true
                }
            }
        }
    }

    BackHandler(enabled = true) { handleExplorationBack() }

    val areaEntryMaxBlurDp = if (areaEntry?.firstVisit == true) 13.dp else 9.dp
    val baseModifier = Modifier
        .fillMaxSize()
        .graphicsLayer {
            val blurPx = areaEntryMaxBlurDp.toPx() * areaEntryBackdropStrength
            renderEffect = if (blurPx > 0.5f) {
                androidx.compose.ui.graphics.BlurEffect(
                    radiusX = blurPx,
                    radiusY = blurPx,
                    edgeTreatment = androidx.compose.ui.graphics.TileMode.Clamp
                )
            } else {
                null
            }
        }
    val swipeGestureModifier = Modifier
        .pointerInput(uiState.availableConnections, uiState.blockedDirections, blockingOverlayActive, roomTransitionInProgress, queuedNotice, uiState.prompt?.id, roomSetpiece != null) {
            if (blockingOverlayActive || roomTransitionInProgress || roomSetpiece != null) {
                detectTapGestures(
                    onPress = {
                        tryAwaitRelease()
                    },
                    onTap = {
                        if (queuedNotice == ExplorationNotice.NARRATION) {
                            if (uiState.narrationPrompt?.tapToDismiss == true) viewModel.dismissNarration()
                        } else if (queuedNotice == ExplorationNotice.PROMPT) {
                            viewModel.dismissPrompt(uiState.prompt?.id)
                        }
                    }
                )
            } else {
                detectDragGestures(
                    onDragStart = { dragDelta = Offset.Zero },
                    onDrag = { _, dragAmount -> dragDelta += dragAmount },
                    onDragEnd = {
                        val dx = dragDelta.x
                        val dy = dragDelta.y
                        val absDx = abs(dx)
                        val absDy = abs(dy)
                        var direction: String? = null
                        if (absDx > absDy && absDx > swipeThresholdPx) {
                            direction = if (dx < 0f) "west" else "east"
                        } else if (absDy > swipeThresholdPx) {
                            direction = if (dy < 0f) "north" else "south"
                        }
                        direction?.let { dir ->
                            val targetDir = uiState.availableConnections.keys.firstOrNull { key ->
                                key.equals(dir, ignoreCase = true)
                            }
                            if (targetDir != null) {
                                viewModel.travel(targetDir)
                            } else {
                                val pan = com.example.starborn.domain.audio.AudioRouter.directionToStereoPan(dir)
                                audioCuePlayer.execute(
                                    listOf(
                                        com.example.starborn.domain.audio.AudioCommand.Play(
                                            type = com.example.starborn.domain.audio.AudioCueType.UI,
                                            cueId = "sfx_ui_wall_bump",
                                            fadeMs = 0L,
                                            gain = 0.72f,
                                            pitch = 0.96f + kotlin.random.Random.nextFloat() * 0.08f,
                                            pan = pan
                                        )
                                    )
                                )
                                Haptics.rejectDouble(context, enabledOverride = !uiState.settings.disableHaptics)
                            }
                        }
                    }
                )
            }
        }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(keyboardFocusRequester)
            .onPreviewKeyEvent { keyEvent ->
                if (scriptedTravelActive || areaEntryBlocking || cinematicExit.active) return@onPreviewKeyEvent true
                handleMovementKey(keyEvent.nativeKeyEvent)
            }
            .onKeyEvent { keyEvent ->
                if (uiState.activeDialogue != null || uiState.cinematic != null || importantQuestPopupVisible) return@onKeyEvent false
                if (keyEvent.type == KeyEventType.KeyDown) {
                    when (keyEvent.key) {
                        Key.ButtonB, Key.Escape -> {
                            handleExplorationBack(allowTitleExit = true)
                            return@onKeyEvent true
                        }
                        Key.ButtonA, Key.Enter, Key.Spacebar -> {
                            when {
                                restRecoveryNotice != null -> { restExitRequested = true; return@onKeyEvent true }
                                uiState.levelUpPrompt != null && canPresentLevelUp(uiState, restRecoveryNotice != null) -> { viewModel.dismissLevelUpPrompt(); return@onKeyEvent true }
                                queuedNotice == ExplorationNotice.ANNOUNCEMENT -> { viewModel.dismissEventAnnouncement(); return@onKeyEvent true }
                                uiState.blockedPrompt != null -> { viewModel.dismissBlockedPrompt(); return@onKeyEvent true }
                                queuedNotice == ExplorationNotice.NARRATION -> {
                                    if (uiState.narrationPrompt?.tapToDismiss == true) viewModel.dismissNarration()
                                    return@onKeyEvent true
                                }
                                queuedNotice == ExplorationNotice.PROMPT -> {
                                    viewModel.dismissPrompt(uiState.prompt?.id)
                                    return@onKeyEvent true
                                }
                                !blockingOverlayActive && !roomTransitionInProgress && !uiState.isMenuOverlayVisible -> {
                                    val action = uiState.actions.firstOrNull()
                                    if (action != null) {
                                        viewModel.onActionSelected(action)
                                        return@onKeyEvent true
                                    }
                                }
                            }
                        }
                        Key.ButtonX -> {
                            if (!blockingOverlayActive && !roomTransitionInProgress) {
                                onOpenFieldKit()
                                return@onKeyEvent true
                            }
                        }
                        Key.ButtonY -> {
                            if (!blockingOverlayActive && !roomTransitionInProgress && !uiState.isMenuOverlayVisible) {
                                if (uiState.isAstraNavConsoleVisible) {
                                    viewModel.dismissAstraNavConsole()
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
        Box(modifier = baseModifier) {
            val currentRoom = uiState.currentRoom
            val isRoomDark = remember(
                currentRoom,
                uiState.roomState,
                uiState.mineGeneratorOnline,
                uiState.darkCapableRooms,
                uiState.generatorLitRooms
            ) {
                com.example.starborn.feature.exploration.presentation.resolveRoomDarkness(uiState)
            }
            // Start each room immediately at its own darkness state (preventing bright flashes on room
            // entry/exit), and only animate smoothly when lighting toggles inside the same room.
            val darknessAnimatable = remember(currentRoom?.id) {
                CoreAnimatable(if (isRoomDark) 1f else 0f)
            }
            LaunchedEffect(currentRoom?.id, isRoomDark) {
                val target = if (isRoomDark) 1f else 0f
                if (darknessAnimatable.targetValue != target) {
                    darknessAnimatable.animateTo(
                        targetValue = target,
                        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
                    )
                }
            }
            val darknessAlpha = darknessAnimatable.value
            val transitionDirection = roomTransition?.direction
            val enterX = when (transitionDirection) {
                "east" -> 1f
                "west" -> -1f
                else -> 0f
            }
            val enterY = when (transitionDirection) {
                "north" -> -1f
                "south" -> 1f
                else -> 0f
            }
            // The west door and its amber work light are already in the left edge of
            // the shaft painting. Keep that edge visible even on tall phones.
            fun roomAlignment(path: String?) = if (path?.endsWith("/pit_shaft.webp") == true)
                Alignment.CenterStart else androidx.compose.ui.BiasAbsoluteAlignment(
                    com.example.starborn.feature.exploration.presentation.RoomTouchHotspots.horizontalBias(path), 0f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val bp = readBackdropProgress()
                        val remaining = 1f - bp
                        // Directional 2.5D perspective arrival: North steps forward from depth (0.94 -> 1.0),
                        // South arrives from closer-in (1.06 -> 1.0), East/West glides cleanly sideways.
                        translationX = if (effectiveReduceMotion) 0f else enterX * size.width * 0.10f * remaining
                        translationY = if (effectiveReduceMotion) 0f else enterY * size.height * 0.025f * remaining
                        val baseScale = if (effectiveReduceMotion) {
                            1f
                        } else when (transitionDirection) {
                            "north" -> 0.94f + (0.06f * bp)
                            "south" -> 1.06f - (0.06f * bp)
                            "east", "west" -> 1.015f - (0.015f * bp)
                            else -> 0.985f + (0.015f * bp)
                        }
                        scaleX = baseScale * areaArrivalScale
                        scaleY = scaleX
                    }
            ) {
                Image(
                    painter = backgroundPainter,
                    alignment = roomAlignment(resolvedBackgroundPath),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                if (darknessAlpha > 0.01f) {
                    DarkRoomAtmosphereOverlay(
                        darkness = darknessAlpha,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            if (outgoingBackgroundPath != null && !roomTransitionSettled) {
                val exitX = when (transitionDirection) {
                    "east" -> -1f
                    "west" -> 1f
                    else -> 0f
                }
                val exitY = when (transitionDirection) {
                    "north" -> 1f
                    "south" -> -1f
                    else -> 0f
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val exitProgress = readBackdropProgress()
                            // Outgoing 2.5D perspective push-through: North dollies past camera (1.0 -> 1.08),
                            // South recedes away (1.0 -> 0.93), East/West glides sideways with gentle depth breath.
                            translationX = if (effectiveReduceMotion) 0f else exitX * size.width * 0.18f * exitProgress
                            translationY = if (effectiveReduceMotion) 0f else exitY * size.height * 0.025f * exitProgress
                            alpha = (1f - (exitProgress / 0.88f)).coerceIn(0f, 1f)
                            scaleX = if (effectiveReduceMotion) {
                                1f
                            } else when (transitionDirection) {
                                "north" -> 1f + (0.08f * exitProgress)
                                "south" -> 1f - (0.07f * exitProgress)
                                "east", "west" -> 1f - (0.015f * exitProgress)
                                else -> 1f - (0.015f * exitProgress)
                            }
                            scaleY = scaleX
                        }
                        .zIndex(0.5f)
                ) {
                    Image(
                        painter = outgoingBackgroundPainter,
                        alignment = roomAlignment(outgoingBackgroundPath),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    if (roomTransition?.fromIsDark == true) {
                        DarkRoomAtmosphereOverlay(
                            darkness = 1f,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
            var backdropSize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
            val screenConfig = LocalConfiguration.current
            val hotspotDensity = LocalDensity.current
            val fallbackWidthPx = with(hotspotDensity) { screenConfig.screenWidthDp.dp.roundToPx() }
            val fallbackHeightPx = with(hotspotDensity) { screenConfig.screenHeightDp.dp.roundToPx() }
            val effectiveBackdropWidth = if (backdropSize.width > 0) backdropSize.width else fallbackWidthPx
            val effectiveBackdropHeight = if (backdropSize.height > 0) backdropSize.height else fallbackHeightPx
            var lastTappedHotspotId by remember { mutableStateOf<String?>(null) }
            var lastHotspotActivationMs by remember { mutableStateOf(0L) }
            val minHotspotTouchPx = with(hotspotDensity) { 48.dp.toPx() }
            val resolvedHotspots = remember(
                uiState.currentRoom?.id,
                resolvedBackgroundPath,
                roomSetpiece != null,
                uiState.actions,
                effectiveBackdropWidth,
                effectiveBackdropHeight,
                minHotspotTouchPx
            ) {
                if (effectiveBackdropWidth <= 0 || effectiveBackdropHeight <= 0) emptyList()
                else com.example.starborn.feature.exploration.presentation.RoomTouchHotspots
                    .forRoom(uiState.currentRoom?.id, resolvedBackgroundPath, roomSetpiece != null)
                    .mapNotNull { hotspot ->
                        val rect = com.example.starborn.feature.exploration.presentation.RoomTouchHotspots.projectToView(
                            bounds = hotspot.bounds,
                            artWidth = hotspot.artWidth,
                            artHeight = hotspot.artHeight,
                            viewWidth = effectiveBackdropWidth.toFloat(),
                            viewHeight = effectiveBackdropHeight.toFloat(),
                            minTouchSizePx = minHotspotTouchPx,
                            horizontalBias = com.example.starborn.feature.exploration.presentation.RoomTouchHotspots.horizontalBias(resolvedBackgroundPath)
                        ) ?: return@mapNotNull null
                        ResolvedRoomHotspot(
                            hotspot = hotspot,
                            rect = rect,
                            action = com.example.starborn.feature.exploration.presentation.RoomTouchHotspots.resolveAction(hotspot, uiState.actions)
                        )
                    }
            }
            val hotspotTapModifier = Modifier.pointerInput(
                resolvedHotspots,
                blockingOverlayActive,
                roomTransitionInProgress,
                roomSetpiece != null
            ) {
                if (blockingOverlayActive || roomTransitionInProgress || roomSetpiece != null) return@pointerInput
                detectTapGestures(
                    onTap = { offset ->
                        val hit = resolvedHotspots.firstOrNull { entry ->
                            entry.hotspot.interactionKind == com.example.starborn.feature.exploration.presentation.HotspotInteractionKind.TAP &&
                                entry.action != null &&
                                entry.rect.contains(offset.x, offset.y)
                        } ?: return@detectTapGestures
                        val now = android.os.SystemClock.elapsedRealtime()
                        if (now - lastHotspotActivationMs < 350L) return@detectTapGestures
                        lastHotspotActivationMs = now
                        lastTappedHotspotId = hit.hotspot.id
                        inspectWithFeedback(hit.action!!)
                    }
                )
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .onSizeChanged { backdropSize = it }
                    .then(swipeGestureModifier)
                    .then(hotspotTapModifier)
            )
            if (resolvedHotspots.isNotEmpty() && !blockingOverlayActive && !roomTransitionInProgress) {
                RoomTouchHotspotOverlay(
                    hotspots = resolvedHotspots,
                    lastTappedHotspotId = lastTappedHotspotId,
                    onPullLeverActivated = ::inspectWithFeedback,
                    onInspect = ::inspectWithFeedback,
                    disableFlashes = effectiveDisableFlashes,
                    reducedMotion = effectiveDisableScreenshake,
                    showDebugOverlay = false,
                    resolvedArtPath = resolvedBackgroundPath,
                    modifier = Modifier
                        .matchParentSize()
                        .zIndex(if (roomSetpiece != null) 0f else 0.25f)
                )
            }

        val isWeatherLab = currentRoom?.id == "weather_lab"
        LaunchedEffect(currentRoom?.id) {
            if (currentRoom?.id != "weather_lab") {
                debugWeatherOverride = null
            }
        }
        fun cycleDebugWeather(offset: Int) {
            val currentIndex = weatherCycles.indexOf(debugWeatherOverride).takeIf { it >= 0 } ?: 0
            val nextIndex = Math.floorMod(currentIndex + offset, weatherCycles.size)
            debugWeatherOverride = weatherCycles[nextIndex]
        }
        val baseRoomDescription = remember(currentRoom, uiState.roomState, uiState.completedMilestones, uiState.completedEvents, isRoomDark, uiState.isBurgQuestSession) {
            if (uiState.isBurgQuestSession && currentRoom?.id == "astra_common_room") {
                com.example.starborn.feature.exploration.presentation.BurgQuestPresentation.commonRoomDescription
            } else {
                resolveRoomDescription(
                    room = currentRoom,
                    roomState = uiState.roomState,
                    completedMilestones = uiState.completedMilestones,
                    isRoomDark = isRoomDark,
                    completedEvents = uiState.completedEvents
                )
            }
        }

        val activeWeatherId = debugWeatherOverride ?: currentRoom?.weather ?: defaultWeatherForEnvironment(currentRoom?.env)

        val effectEnterX = when (roomTransition?.direction) { "east" -> -1f; "west" -> 1f; else -> 0f }
        val effectEnterY = when (roomTransition?.direction) { "north" -> 1f; "south" -> -1f; else -> 0f }
        val effectsTransitioning = outgoingBackgroundPath != null && !roomTransitionSettled
        AndroidRoomEnvironmentalEffects(
            room = if (debugWeatherOverride != null) currentRoom?.copy(weather = activeWeatherId, environmentalEffects = null) else currentRoom,
            artworkSize = backgroundPainter.intrinsicSize,
            roomState = uiState.roomState,
            milestones = uiState.completedMilestones,
            settings = environmentSettings,
            assets = viewModel.environmentalAssets,
            dark = isRoomDark,
            paused = blockingOverlayActive || uiState.isMenuOverlayVisible,
            transition = effectsTransitioning,
            sceneMemory = environmentMemory,
            layerTransform = {
                val bp = readBackdropProgress().coerceIn(0f, 1f)
                val rem = 1f - bp
                translationX = if (effectiveReduceMotion) 0f else effectEnterX * size.width * 0.085f * rem
                translationY = if (effectiveReduceMotion) 0f else effectEnterY * size.height * 0.085f * rem
                val s = if (effectiveReduceMotion) 1f else 0.992f + 0.008f * bp
                scaleX = s
                scaleY = s
                alpha = if (outgoingBackgroundPath != null && bp < 1f) (0.35f + 0.65f * bp) else 1f
            }
        )
        if (currentRoom?.id == "admin_security" && !effectsTransitioning) {
            com.example.starborn.ui.LiftClampDisplay("ms_w1_guardbreak_trained" in uiState.completedMilestones) { width, height ->
                com.example.starborn.domain.environment.EnvironmentalGeometry.fit(
                    width, height, backgroundPainter.intrinsicSize.width, backgroundPainter.intrinsicSize.height, crop = true
                )
            }
        }
        if (currentRoom?.id == "sector9_canopy_ridge" && !effectsTransitioning && !isRoomDark) {
            resolvedHotspots.firstOrNull { it.hotspot.actionName == "spent casings" && it.action != null }?.let {
                com.example.starborn.ui.RidgeCasings(it.hotspot.bounds) { width, height ->
                    com.example.starborn.domain.environment.EnvironmentalGeometry.fit(
                        width, height, backgroundPainter.intrinsicSize.width, backgroundPainter.intrinsicSize.height, crop = true
                    )
                }
            }
        }
        if (currentRoom?.id == "launch_bay" && !effectsTransitioning) {
            com.example.starborn.ui.AnsweringLamps(uiState.completedMilestones) { width, height ->
                com.example.starborn.domain.environment.EnvironmentalGeometry.fit(
                    width, height, backgroundPainter.intrinsicSize.width, backgroundPainter.intrinsicSize.height, crop = true
                )
            }
        }
        val vignetteIntensity = 0.48f * darknessAlpha
        VignetteOverlay(
            visible = uiState.settings.vignetteEnabled && vignetteIntensity > 0f,
            intensity = vignetteIntensity,
            color = Color.Black,
            modifier = Modifier.fillMaxSize()
        )
        val actionHints = uiState.actionHints
        val activeTheme = uiState.theme.takeUnless { isRoomDark }
        val roomDialogTone = remember(actionAccentColor) { StarbornDialogTone.SKY.withRoomAccent(actionAccentColor) }
        val activeThemeStyle = uiState.themeStyle.takeUnless { isRoomDark }
        val panelBorderColor = themeColor(activeTheme?.border, Color.White.copy(alpha = 0.6f))
        val panelBackgroundColor = themeColor(activeTheme?.bg, Color(0xFF050A12)).copy(alpha = 0.5f)
        val roomTextColor = if (isRoomDark) {
            Color.White.copy(alpha = 0.92f)
        } else {
            themeColor(activeTheme?.fg, Color.White.copy(alpha = 0.92f))
        }
        val travelActions = uiState.actions.mapNotNull { action ->
            val label = when (action) {
                is TravelAction -> action.name
                is GenericAction -> action.travelLabel
                else -> null
            }
            label?.let { action to it }
        }
        val inlinePlan = remember(baseRoomDescription, uiState.actions, actionHints, currentRoom, uiState.roomState) {
            buildInlineActionPlan(
                description = baseRoomDescription,
                actions = uiState.actions.filterNot { it is TravelAction },
                hints = actionHints,
                room = currentRoom,
                inspectionState = uiState.roomState
            )
        }
        val descriptionForPanel = baseRoomDescription
        // Start every arrival and every changed room description with its text links available.
        val canInspectArt = !isRoomDark && roomSetpiece == null &&
            !isWeatherLab && resolvedHotspots.any { it.action != null }
        var lookingAround by remember(currentRoom?.id, descriptionForPanel) { mutableStateOf(false) }
        val roomDetailsHidden = canInspectArt && lookingAround
        val visibleNpcs = if (isRoomDark) emptyList() else uiState.npcs
        val visibleGroundItems = if (isRoomDark) emptyMap() else uiState.groundItems
        val hasLargeEnemy = !isRoomDark && uiState.visualEnemyParties.any { party ->
            party.enemies.any { enemyPresentationTier(uiState.enemyTiers[it]) != EnemyPresentationTier.STANDARD }
        }
        val serviceQuickActions = remember(uiState.actions, isRoomDark) {
            if (isRoomDark) {
                emptyList()
            } else {
                uiState.actions.filter { it.isRoomServiceAction() || it.isFishingSpot() }.map { action ->
                    when (action) {
                        is ShopAction -> QuickMenuAction(
                            label = action.name.replaceFirstChar { it.titlecase() },
                            detail = "Shop",
                            roomAction = action,
                            imageVector = Icons.Filled.ShoppingCart
                        )
                        is RestStopAction -> QuickMenuAction(
                            label = restStopServiceLabel(action),
                            detail = null,
                            roomAction = action,
                            imageVector = if (action.cookSource != null) Icons.Rounded.Restaurant else Icons.Rounded.Hotel
                        )
                        is TinkeringAction -> QuickMenuAction(
                            label = action.name.replaceFirstChar { it.titlecase() },
                            detail = "Workbench",
                            roomAction = action,
                            imageVector = Icons.Filled.Build
                        )
                        else -> QuickMenuAction(
                            label = if (action.isFishingSpot()) "Fish" else action.name.replaceFirstChar { it.titlecase() },
                            roomAction = action,
                            imageVector = Icons.Rounded.Phishing.takeIf { action.isFishingSpot() }
                        )
                    }
                }
            }
        }
        val hasRoomEntities = visibleNpcs.isNotEmpty() ||
            visibleGroundItems.isNotEmpty() ||
            serviceQuickActions.isNotEmpty() ||
            (!isRoomDark && travelActions.isNotEmpty())
        val isDisembarkingHub = uiState.currentHub?.id == "hub_astra"
        val gatewayEnabled = !blockingOverlayActive && !importantQuestPopupVisible && !roomTransitionInProgress
        if (roomSetpiece == null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(196.dp)
                    .background(
                        Brush.verticalGradient(
                            0f to Color(0xFF05090E).copy(alpha = if (isRoomDark) 0.90f else 0.80f),
                            0.58f to Color(0xFF05090E).copy(alpha = if (isRoomDark) 0.60f else 0.28f),
                            1f to Color.Transparent
                        )
                    )
            )
        }

        var topHudHeightPx by remember(uiState.currentRoom?.id) { mutableIntStateOf(0) }
        val hudDensity = LocalDensity.current
        if (roomSetpiece == null) BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(0.4f)
                .statusBarsPadding()
            .navigationBarsPadding()
            .padding(bottom = ExplorationControlSpacing.sceneBottomClearance - bossBottomAllowance)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .clipToBounds()
        ) {
            val density = hudDensity
            val topHudHeightDp = with(density) { topHudHeightPx.toDp() }
            val availableEnemyStageHeight = if (topHudHeightPx > 0) {
                (maxHeight - topHudHeightDp - 8.dp).coerceIn(190.dp, 420.dp)
            } else {
                (maxHeight * if (hasRoomEntities) 0.48f else 0.56f).coerceIn(210.dp, 420.dp)
            }
            val reduceEnemyMotion = effectiveDisableFlashes || effectiveDisableScreenshake
            ThemeBandOverlay(
                theme = activeTheme,
                bandStyle = activeThemeStyle?.bands,
                darkness = if (isRoomDark) 0.85f else 0f,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(96.dp)
            )
            val minimapSize = 84.dp
            val titleColor = themeColor(activeTheme?.accent, Color(0xFFBEE9FF))
            val warmTitleColor = Color(0xFFFF9F2E)
            if (uiState.currentRoom != null && !uiState.isLoading) {
            // A scrollable container also catches touches in blank space beside a chip.
            // Keep the same unbounded measurement and let visible artwork receive those taps.
            val hudScroll = rememberScrollState()
            val hudFits = topHudHeightPx in 1 until constraints.maxHeight
            val hudLayout = if (canInspectArt && hudFits) {
                Modifier.wrapContentHeight(align = Alignment.Top, unbounded = true)
            } else {
                Modifier.verticalScroll(hudScroll)
            }
            Column(
                modifier = Modifier
                    .maestroTag("room-${uiState.currentRoom?.id.orEmpty()}")
                    .zIndex(2f)
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .onSizeChanged { size ->
                        topHudHeightPx = size.height
                    }
                    .then(hudLayout),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val currentCell = uiState.minimap?.cells?.firstOrNull { it.isCurrent }
                val sectorLabel = remember(uiState.currentHub?.title, uiState.currentWorld?.title) {
                    uiState.currentHub?.title?.takeIf { it.isNotBlank() }
                        ?: uiState.currentWorld?.title?.takeIf { it.isNotBlank() }
                        ?: "SECTOR"
                }
                RoomHeaderPanel(
                    roomId = uiState.currentRoom?.id.orEmpty(),
                    worldId = uiState.currentWorld?.id.orEmpty(),
                    modifier = Modifier.testTag("exploration-room-header"),
                    sectorLabel = sectorLabel,
                    isGateway = currentCell?.hubExit != null || currentCell?.nodeExits?.isNotEmpty() == true,
                    canReturnToHub = uiState.canReturnToHub,
                    gatewayEnabled = gatewayEnabled,
                    hasHostiles = uiState.enemies.isNotEmpty() && !isRoomDark,
                    roomTitle = uiState.currentRoom?.title ?: "",
                    isDark = isRoomDark,
                    obscureTitle = isRoomDark && uiState.currentRoom?.revealTitleWhenDark != true,
                    reduceMotion = uiState.settings.disableFlashes || uiState.settings.disableScreenshake,
                    titleColor = titleColor,
                    warmTitleColor = warmTitleColor,
                    minimap = uiState.minimap,
                    minimapSize = minimapSize,
                    onReturnToHub = { viewModel.requestReturnToHub() },
                    detailsHidden = if (canInspectArt) roomDetailsHidden else null,
                    onTitleClick = {
                        if (isWeatherLab) environmentalPreview = true
                        else if (canInspectArt && gatewayEnabled) lookingAround = !lookingAround
                    },
                    onMapClick = {
                        if (!isRoomDark && !blockingOverlayActive) {
                            viewModel.selectMenuTab(MenuTab.MAP)
                            openFieldMenuImmediately(MenuTab.MAP)
                        }
                    }
                )

                if (!roomDetailsHidden) Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    RoomDescriptionPanel(
                        currentRoom = currentRoom,
                        animateHighlights = !uiState.settings.disableFlashes && !uiState.settings.disableScreenshake,
                        highContrast = uiState.settings.highContrastMode,
                        description = descriptionForPanel,
                        plan = inlinePlan,
                        isDark = isRoomDark,
                        onAction = { action -> inspectWithFeedback(action) },
                        onNpcClick = { name -> viewModel.onNpcInteraction(name) },
                        onEnemyClick = { enemyId -> viewModel.engageEnemy(enemyId) },
                        borderColor = panelBorderColor,
                        accentColor = actionAccentColor,
                        textColor = roomTextColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 290.dp)
                            .testTag("exploration-room-description")
                    )
                    if (hasRoomEntities) {
                        RoomEntitySection(
                            npcs = visibleNpcs,
                            centerNpcs = currentRoom?.id == "launch_bay" &&
                                "ms_w1_warden_defeated" in uiState.completedMilestones,
                            npcPresenceNames = uiState.npcPresenceNames,
                            npcPortraitPaths = uiState.npcPortraitPaths,
                            npcTradeKeys = uiState.npcTradeKeys,
                            groundItems = visibleGroundItems,
                            serviceActions = serviceQuickActions,
                            travelActions = if (isRoomDark) emptyList() else travelActions,
                            canReturnToHub = false,
                            gatewayEnabled = gatewayEnabled,
                            sectorTitle = if (isDisembarkingHub) "Cargo ramp" else uiState.currentHub?.title,
                            isDisembarking = isDisembarkingHub,
                            onReturnToHub = { viewModel.requestReturnToHub() },
                            itemDisplayName = { itemId -> viewModel.itemDisplayName(itemId) },
                            itemDetailLabel = { itemId -> viewModel.roomItemDetailLabel(itemId) },
                            itemIsEquipment = { itemId -> viewModel.roomItemIsEquipment(itemId) },
                            accentColor = actionAccentColor,
                            borderColor = panelBorderColor,
                            isDark = isRoomDark,
                            hasLargeEnemy = hasLargeEnemy,
                            onNpcClick = { name -> viewModel.onNpcInteraction(name) },
                            onCollectItem = { itemId -> viewModel.collectGroundItem(itemId) },
                            onCollectAll = { viewModel.collectAllGroundItems() },
                            onAction = { action -> viewModel.onActionSelected(action) },
                            onTravel = viewModel::inspectRoomAction
                        )
                    }
                }
            }
            }

            if (!isRoomDark && uiState.visualEnemyParties.isNotEmpty()) {
                EnemyPresenceStage(
                    visualParties = uiState.visualEnemyParties,
                    enemyTiers = uiState.enemyTiers,
                    enemyIcons = uiState.enemyIcons,
                    enemyAggression = if (!patrolInteractionBlocked) uiState.enemyAggression else null,
                    accentColor = actionAccentColor,
                    isDark = isRoomDark,
                    hasRoomEntities = hasRoomEntities,
                    availableStageHeight = availableEnemyStageHeight,
                    reduceMotion = reduceEnemyMotion,
                    canShowDiscoveryGlint = !patrolInteractionBlocked && !uiState.isMenuOverlayVisible && !uiState.isLoading,
                    roomId = uiState.currentRoom?.id,
                    onPartyClick = { enemyId -> if (!approachingCombat) viewModel.engageEnemy(enemyId) },
                    modifier = Modifier
                        .zIndex(1f)
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(0.5f, 1f)
                            scaleX = hostileApproachScale
                            scaleY = hostileApproachScale
                        }
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .heightIn(min = 190.dp, max = availableEnemyStageHeight)
                )
            }

            if (!patrolInteractionBlocked) {
                val aggression = uiState.enemyAggression
                if (aggression != null) {
                    val aggroSecond = ((aggression.remainingMs + 999L) / 1_000L).coerceAtLeast(0L)
                    LaunchedEffect(aggression.partyId, aggroSecond) {
                        if (aggroSecond in 1L..3L) {
                            audioCuePlayer.execute(
                                listOf(
                                    AudioCommand.Play(
                                        type = AudioCueType.UI,
                                        cueId = if (aggroSecond == 1L) "sfx_ui_error" else "ui_click",
                                        loop = false,
                                        fadeMs = 0L,
                                        triggerHaptic = aggroSecond <= 2L
                                    )
                                )
                            )
                        }
                    }
                    val aggressivePartyVisibleOnStage = !isRoomDark &&
                        uiState.visualEnemyParties.any { matchesAggressionParty(it.id, aggression.partyId) }
                    if (!aggressivePartyVisibleOnStage) {
                        com.example.starborn.ui.exploration.PatrolWarning(
                            aggression,
                            Modifier
                                .zIndex(4f)
                                .align(Alignment.TopCenter)
                                .padding(top = 84.dp, start = 16.dp, end = 16.dp)
                        )
                    }
                } else {
                    uiState.enemyMovementNotice?.let { notice ->
                        Surface(
                            Modifier
                                .zIndex(4f)
                                .align(Alignment.TopCenter)
                                .padding(top = 84.dp, start = 16.dp, end = 16.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xE2101A23),
                            border = BorderStroke(1.dp, Color(0x66FFD8B0))
                        ) {
                            Text(notice, Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                color = Color(0xFFFFD8B0), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            if (approachingCombat) {
                Surface(
                    modifier = Modifier
                        .zIndex(5f)
                        .align(Alignment.TopCenter)
                        .padding(top = 92.dp, start = 24.dp, end = 24.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xEE24191D),
                    border = BorderStroke(1.dp, Color(0xFFE5A36B)),
                    shadowElevation = 8.dp
                ) {
                    Text(
                        text = "Hostiles closing in",
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp),
                        color = Color(0xFFFFD8B0),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.3.sp
                        )
                    )
                }
            }

            if (isWeatherLab) {
                WeatherLabPanel(
                    activeWeatherId = activeWeatherId,
                    onPrevious = { cycleDebugWeather(-1) },
                    onNext = { cycleDebugWeather(1) },
                    accentColor = actionAccentColor,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, bottom = 104.dp)
                        .zIndex(8f)
                )
            }
        }

        if (uiState.currentRoom?.id == com.example.starborn.feature.exploration.presentation.GLADE_BALL_ROOM && !isRoomDark) {
            com.example.starborn.ui.exploration.GladePuffball(
                trust = com.example.starborn.feature.exploration.presentation.gladeBallTrust(uiState.completedMilestones),
                playToken = uiState.gladeBallPlayToken,
                enabled = !blockingOverlayActive && !importantQuestPopupVisible && !roomTransitionInProgress,
                reducedMotion = uiState.settings.disableScreenshake,
                onInspect = viewModel::inspectGladeBall, onPlayFinished = viewModel::playWithGladeBall,
                onCancel = viewModel::cancelGladeBallPlay,
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding()
                    .padding(bottom = ExplorationControlSpacing.sceneBottomClearance + 24.dp)
            )
        }
        if (gateRevealActive) {
            com.example.starborn.ui.exploration.TempleGateReveal(
                gateReveal.progress, uiState.settings.disableFlashes,
                Modifier.fillMaxSize().zIndex(45f).pointerInput(Unit) {
                    awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } }
                }, closedPainter = rememberRoomBackgroundPainter(com.example.starborn.ui.exploration.TEMPLE_GATE_CLOSED_ART),
                cropArtwork = true)
        }

        restRecoveryNotice
            ?.takeIf { uiState.activeDialogue == null && uiState.cinematic == null && uiState.shopGreeting == null }
            ?.let { notice ->
                key(notice) {
                    RestRecoveryOverlay(
                        notice = notice,
                        roomArt = backgroundPainter,
                        accentColor = actionAccentColor,
                        reducedMotion = effectiveDisableScreenshake || effectiveDisableFlashes,
                        exitRequested = restExitRequested,
                        onRequestExit = { restExitRequested = true },
                        onExit = {
                            restRecoveryNotice = null
                            restExitRequested = false
                        },
                        modifier = Modifier.fillMaxSize().zIndex(46f)
                    )
                }
            }
        uiState.narrationPrompt?.takeIf { queuedNotice == ExplorationNotice.NARRATION }?.let { narration ->
            InspectionOverlay(
                prompt = narration,
                theme = uiState.theme,
                illustration = if (uiState.currentRoom?.id == "workshop_yard" &&
                    narration.message.startsWith("SAFETY GOVERNOR BYPASSED") &&
                    "ms_w1_mq01_loader_inspected" in uiState.completedMilestones &&
                    "ms_w1_mq01_loader_cleared" !in uiState.completedMilestones
                ) {
                    { RelayDiagnostic(effectiveDisableFlashes || effectiveDisableScreenshake) }
                } else null,
                onDismiss = { viewModel.dismissNarration() },
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(40f)
            )
        }
        uiState.blockedPrompt?.let { prompt ->
            InspectionOverlay(
                prompt = NarrationPrompt(prompt.message, tapToDismiss = true),
                theme = uiState.theme,
                onDismiss = viewModel::dismissBlockedPrompt,
                modifier = Modifier.fillMaxSize().zIndex(40f)
            )
        }
        if (uiState.roomActionsVisible) {
            com.example.starborn.ui.components.StarbornDialog(
                onDismissRequest = viewModel::dismissRoomActions,
                title = "Room Actions",
                kicker = uiState.currentRoom?.title ?: "Current Area",
                tone = roomDialogTone,
                content = {
                    val uniqueActions = uiState.actions.distinctBy { it.actionKey() }
                    val isDark = com.example.starborn.feature.exploration.presentation.resolveRoomDarkness(uiState)
                    uniqueActions.forEach { action ->
                        Surface(
                            onClick = { inspectWithFeedback(action) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .maestroTag("room-action-${action.name}"),
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.05f),
                            border = BorderStroke(
                                1.dp,
                                roomDialogTone.accent.copy(alpha = 0.24f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = roomActionLabel(action),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.5.sp
                                    ),
                                    color = com.example.starborn.ui.components.StarbornDialogTokens.Cream,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "INSPECT",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        letterSpacing = 1.sp
                                    ),
                                    color = roomDialogTone.accent
                                )
                            }
                        }
                    }
                    if (!isDark) {
                        uiState.npcs.distinct().forEach { npc ->
                            Surface(
                                onClick = { viewModel.dismissRoomActions(); viewModel.onNpcInteraction(npc) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = com.example.starborn.ui.components.StarbornDialogTokens.Gold.copy(alpha = 0.07f),
                                border = BorderStroke(
                                    1.dp,
                                    com.example.starborn.ui.components.StarbornDialogTokens.Gold.copy(alpha = 0.28f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Talk to $npc",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.5.sp
                                        ),
                                        color = com.example.starborn.ui.components.StarbornDialogTokens.Cream,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "TALK",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            letterSpacing = 1.sp
                                        ),
                                        color = com.example.starborn.ui.components.StarbornDialogTokens.Gold
                                    )
                                }
                            }
                        }
                        uiState.enemies.distinct().forEach { enemy ->
                            Surface(
                                onClick = { viewModel.dismissRoomActions(); viewModel.engageEnemy(enemy) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = com.example.starborn.ui.components.StarbornDialogTokens.Coral.copy(alpha = 0.08f),
                                border = BorderStroke(
                                    1.dp,
                                    com.example.starborn.ui.components.StarbornDialogTokens.Coral.copy(alpha = 0.34f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Engage ${uiState.enemyIcons[enemy]?.displayName ?: enemy.replace('_', ' ')}",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.5.sp
                                        ),
                                        color = com.example.starborn.ui.components.StarbornDialogTokens.Cream,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "ENGAGE",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            letterSpacing = 1.sp
                                        ),
                                        color = com.example.starborn.ui.components.StarbornDialogTokens.Coral
                                    )
                                }
                            }
                        }
                    }
                },
                actions = {
                    com.example.starborn.ui.components.StarbornDialogGhostButton(
                        label = "Close",
                        onClick = viewModel::dismissRoomActions,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            )
        }
        uiState.roomObjectOffer?.let { offer ->
            RoomObjectOfferDialog(offer, uiState.theme,
                onConfirm = viewModel::confirmRoomObject, onDismiss = viewModel::dismissRoomObject)
        }
        uiState.togglePrompt?.let { prompt ->
            TogglePromptDialog(
                prompt = prompt,
                tone = roomDialogTone,
                onSelect = { enable -> viewModel.onTogglePromptSelection(enable) },
                onDismiss = { viewModel.dismissTogglePrompt() },
                modifier = Modifier.align(Alignment.Center).zIndex(45f)
            )
        }
        uiState.tuningPuzzle?.let { puzzle ->
            val prism = puzzle.id == "w2_biolum_matrix_tune"
            val puzzleContext = androidx.compose.ui.platform.LocalContext.current
            val puzzleHapticsOk = !uiState.settings.disableHaptics
            var lastPuzzleTickMs by remember { mutableStateOf(0L) }
            val puzzleAudioScope = rememberCoroutineScope()
            var cancellationSilenced by remember { mutableStateOf(false) }
            DisposableEffect(puzzle.id) {
                onDispose {
                    if (cancellationSilenced) {
                        audioCuePlayer.execute(
                            listOf(
                                AudioCommand.Restore(AudioCueType.MUSIC, fadeMs = 450L),
                                AudioCommand.Restore(AudioCueType.AMBIENT, fadeMs = 450L)
                            )
                        )
                    }
                }
            }
            TuningPuzzleDialog(
                puzzle = puzzle,
                onSliderChange = { sliderId, value -> viewModel.updateTuningSlider(sliderId, value) },
                onSubmit = { viewModel.submitTuningPuzzle() },
                onDismiss = { viewModel.dismissTuningPuzzle() },
                reducedMotion = effectiveDisableScreenshake || effectiveDisableFlashes,
                onCue = { kind, pitch ->
                    val now = android.os.SystemClock.uptimeMillis()
                    when (kind) {
                        com.example.starborn.shared.puzzle.PuzzleCueKind.DIAL_TICK -> {
                            if (now - lastPuzzleTickMs >= (if (prism) 65L else 32L)) {
                                lastPuzzleTickMs = now
                                Haptics.microTick(puzzleContext, scale = if (prism) .22f else .28f, enabledOverride = puzzleHapticsOk)
                                audioCuePlayer.execute(
                                    listOf(
                                        AudioCommand.Play(
                                            type = AudioCueType.UI,
                                            cueId = "ui_click",
                                            loop = false,
                                            fadeMs = 0L,
                                            gain = if (prism) .28f else .42f,
                                            pitch = pitch.coerceIn(0.65f, 1.5f),
                                            triggerHaptic = false
                                        )
                                    )
                                )
                            }
                        }
                        com.example.starborn.shared.puzzle.PuzzleCueKind.STAGE_LOCK -> {
                            Haptics.mechanicalClick(puzzleContext, scale = if (prism) .45f else .65f, enabledOverride = puzzleHapticsOk)
                            audioCuePlayer.execute(
                                listOf(
                                    AudioCommand.Play(
                                        type = AudioCueType.UI,
                                        cueId = "sfx_workshop_success",
                                        loop = false,
                                        fadeMs = 0L,
                                        gain = if (prism) .42f else .68f,
                                        pitch = pitch.coerceIn(0.8f, 1.4f),
                                        triggerHaptic = false
                                    )
                                )
                            )
                        }
                        com.example.starborn.shared.puzzle.PuzzleCueKind.CANCELLATION -> {
                            cancellationSilenced = true
                            Haptics.microTick(puzzleContext, scale = 0.42f, enabledOverride = puzzleHapticsOk)
                            audioCuePlayer.execute(
                                listOf(
                                    AudioCommand.Play(
                                        type = AudioCueType.UI,
                                        cueId = "sfx_w1_wave_cancel_null",
                                        loop = false,
                                        fadeMs = 0L,
                                        gain = 0.78f,
                                        pitch = 1f,
                                        triggerHaptic = false
                                    ),
                                    AudioCommand.Duck(AudioCueType.MUSIC, gain = 0.04f, fadeMs = 160L),
                                    AudioCommand.Duck(AudioCueType.AMBIENT, gain = 0.05f, fadeMs = 160L)
                                )
                            )
                            puzzleAudioScope.launch {
                                kotlinx.coroutines.delay(2_000L)
                                if (cancellationSilenced) {
                                    cancellationSilenced = false
                                    audioCuePlayer.execute(
                                        listOf(
                                            AudioCommand.Restore(AudioCueType.MUSIC, fadeMs = 750L),
                                            AudioCommand.Restore(AudioCueType.AMBIENT, fadeMs = 750L)
                                        )
                                    )
                                }
                            }
                        }
                        com.example.starborn.shared.puzzle.PuzzleCueKind.SIMULATION_STEP -> {
                            audioCuePlayer.execute(
                                listOf(
                                    AudioCommand.Play(
                                        type = AudioCueType.UI,
                                        cueId = "ui_confirm",
                                        loop = false,
                                        fadeMs = 0L,
                                        gain = 0.48f,
                                        pitch = pitch.coerceIn(0.75f, 1.5f),
                                        triggerHaptic = false
                                    )
                                )
                            )
                        }
                        com.example.starborn.shared.puzzle.PuzzleCueKind.CHOIR_VOICE -> {
                            audioCuePlayer.execute(
                                listOf(
                                    AudioCommand.Play(
                                        type = AudioCueType.UI,
                                        cueId = "wpn_orion_bowl_resonance",
                                        loop = false,
                                        fadeMs = 0L,
                                        gain = 0.62f,
                                        pitch = pitch.coerceIn(0.65f, 1.85f),
                                        triggerHaptic = true
                                    )
                                )
                            )
                        }
                        com.example.starborn.shared.puzzle.PuzzleCueKind.CHOIR_CHORD -> {
                            audioCuePlayer.execute(
                                listOf(
                                    AudioCommand.Play(
                                        type = AudioCueType.UI,
                                        cueId = "sfx_intro_chorus_answer",
                                        loop = false,
                                        fadeMs = 0L,
                                        gain = 0.88f,
                                        pitch = 1f,
                                        triggerHaptic = true
                                    )
                                )
                            )
                        }
                        com.example.starborn.shared.puzzle.PuzzleCueKind.SUBMIT_SUCCESS -> Unit
                        com.example.starborn.shared.puzzle.PuzzleCueKind.SUBMIT_ERROR -> {
                            audioCuePlayer.execute(
                                listOf(
                                    AudioCommand.Play(
                                        type = AudioCueType.UI,
                                        cueId = "sfx_ui_error",
                                        loop = false,
                                        fadeMs = 0L,
                                        gain = 0.72f,
                                        pitch = 0.96f,
                                        triggerHaptic = true
                                    )
                                )
                            )
                        }
                    }
                },
                modifier = Modifier.align(Alignment.Center).zIndex(45f)
            )
        }
        if (uiState.isSimulationDeckVisible) {
            SimulationDeckDialog(
                programs = uiState.availableSimulations,
                onSelectSimulation = { enemyIds -> viewModel.launchSimulationCombat(enemyIds) },
                onDismiss = { viewModel.dismissSimulationDeck() },
                modifier = Modifier.align(Alignment.Center).zIndex(45f)
            )
        }
        if (uiState.isAstraNavConsoleVisible) {
            AstraNavConsoleDialog(
                destinations = uiState.astraDestinations,
                dockedTitle = uiState.astraDockedTitle,
                routeHint = uiState.astraRouteHint,
                dockedWorldId = uiState.astraDockedWorldId,
                transitTitle = uiState.astraTransitTitle,
                arrivalTitle = uiState.astraArrivalTitle,
                onDisembark = { viewModel.disembarkAstra() },
                onSelectDestination = { worldId, hubId, roomId, nodeId ->
                    viewModel.travelToWorldFromAstra(worldId, hubId, roomId, nodeId)
                },
                onDismiss = { viewModel.dismissAstraNavConsole() },
                modifier = Modifier.align(Alignment.Center).zIndex(45f)
            )
        }
        if (uiState.isTapeDeckVisible) {
            val ownedTapeIds = remember(uiState.inventoryPreview, uiState.completedMilestones) {
                uiState.inventoryPreview.filter { it.quantity > 0 }.map { it.id }.toSet()
            }
            com.example.starborn.ui.vhs.GreatFrontierScreeningDeckDialog(
                ownedTapeIds = ownedTapeIds,
                screenedTapeIds = uiState.screenedTapeIds,
                isCollectionComplete = uiState.isGreatFrontierComplete,
                playingTapeId = uiState.playingTapeId,
                isPaused = uiState.isTapePaused,
                playbackMode = uiState.tapePlaybackMode,
                audioDriver = audioCuePlayer,
                cassettePainterFor = { path ->
                    com.example.starborn.ui.background.rememberCachedAssetPainterOrNull(path)
                },
                onPlayTrack = { tapeId, cueId -> viewModel.playTapeTrack(tapeId, cueId) },
                onSetPaused = { paused -> viewModel.setTapePaused(paused) },
                onCyclePlaybackMode = { viewModel.cycleTapePlaybackMode() },
                onStepAdjacentTape = { delta -> viewModel.stepAdjacentOwnedTape(delta) },
                onTrackEnded = { finishedId -> viewModel.onTapeTrackEnded(finishedId) },
                onStopTrack = { viewModel.stopTapeTrack() },
                disableFlashes = effectiveDisableFlashes,
                onDismiss = { viewModel.dismissTapeDeck() },
                modifier = Modifier.align(Alignment.Center).zIndex(45f)
            )
        }
        uiState.activeDialogue?.takeIf {
            !fieldMenuVisibility.currentState && !fieldMenuVisibility.targetState && fieldMenuVisibility.isIdle &&
                uiState.cinematic == null && !roomTransitionInProgress && !areaEntryBlocking && !uiState.isLoading
        }?.let { dialogue ->
            com.example.starborn.ui.cinematic.StoryDialogue(
                dialogue, Modifier.align(Alignment.BottomCenter).zIndex(50f),
                loadArt = { path -> com.example.starborn.ui.background.rememberCachedAssetPainterOrNull(path) }
            ) { staged, cardModifier ->
                DialogueOverlay(
                    dialogue = staged,
                    choices = uiState.dialogueChoices,
                    onAdvance = { viewModel.advanceDialogue() },
                    onChoice = { viewModel.onDialogueChoiceSelected(it) },
                    onPlayVoice = { viewModel.onDialogueVoiceRequested(it) },
                    onPlayMurmur = { cueId, pitch ->
                        audioCuePlayer.execute(
                            listOf(
                                AudioCommand.Play(
                                    AudioCueType.VOICE,
                                    cueId,
                                    loop = false,
                                    fadeMs = 0L,
                                    gain = 0.50f,
                                    pitch = pitch
                                )
                            )
                        )
                    },
                    modifier = cardModifier
                        .navigationBarsPadding()
                        .padding(bottom = 18.dp)
                )
            }
        }

        uiState.shopGreeting?.let { greeting ->
            ShopGreetingOverlay(
                greeting = greeting,
                onChoice = { viewModel.onShopChoiceSelected(it) },
                onDismiss = { viewModel.dismissShopGreeting() },
                modifier = Modifier.align(Alignment.Center).zIndex(45f)
            )
        }

        val menuScrimColor = themeColor(activeTheme?.bg, Color.Black)
        val menuScrimInteraction = remember { MutableInteractionSource() }
        val scrimAlpha by animateFloatAsState(
            targetValue = if (uiState.isMenuOverlayVisible) 0.75f else 0f,
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
            label = "menuScrimAlpha"
        )
        if (scrimAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxSize()
                    .zIndex(0.5f)
                    .background(menuScrimColor.copy(alpha = scrimAlpha))
                    .clickable(
                        enabled = uiState.isMenuOverlayVisible,
                        indication = null,
                        interactionSource = menuScrimInteraction
                    ) { viewModel.closeMenuOverlay() }
            )
        }
        AnimatedVisibility(
            visibleState = fieldMenuVisibility,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(1f)
        ) {
            val trackedQuest = uiState.questLogActive.firstOrNull { it.id == uiState.trackedQuestId }
            MenuOverlay(
                selectedTab = uiState.menuTab,
                returnReminderAction = {
                    if (uiState.isMenuOverlayVisible) {
                        returnReminderMenuAction?.invoke(
                            "w1_mq01" in uiState.completedQuests || "ms_w1_mq01_complete" in uiState.completedMilestones
                        )
                    }
                },
                onOpenWalkthrough = if (com.example.starborn.BuildConfig.ENABLE_SCENARIO_MENU) {
                    { walkthroughVisible = true }
                } else null,
                isTinkeringTutorialActive = uiState.isTinkeringTutorialActive,
                isGearTutorialActive = uiState.isGearTutorialActive,
                onSelectTab = { viewModel.selectMenuTab(it) },
                onClose = { viewModel.closeMenuOverlay() },
                onOpenInventory = {
                    viewModel.openMenuOverlay(MenuTab.INVENTORY)
                },
                onOpenJournal = {
                    viewModel.closeMenuOverlay()
                    viewModel.openQuestLog()
                },
                onOpenMapLegend = {
                    viewModel.openMapLegend()
                },
                onOpenFieldKit = {
                    viewModel.closeMenuOverlay()
                    onOpenFieldKit()
                },
                settings = uiState.settings,
                feedbackLocation = uiState.currentRoom?.title,
                feedbackQuest = trackedQuest?.title,
                onMusicVolumeChange = { viewModel.updateMusicVolume(it) },
                onSfxVolumeChange = { viewModel.updateSfxVolume(it) },
                onVoiceVolumeChange = { viewModel.updateVoiceVolume(it) },
                onToggleTutorials = { viewModel.updateTutorialsEnabled(it) },
                onToggleVignette = { viewModel.setVignetteEnabled(it) },
                onToggleHighContrast = { viewModel.setHighContrastMode(it) },
                onToggleModernFieldMenu = { viewModel.setModernFieldMenu(it) },
                onToggleLargeTouchTargets = { viewModel.setLargeTouchTargets(it) },
                onToggleOneHandedTargeting = { viewModel.setOneHandedTargeting(it) },
                onToggleScreenshakeDisabled = { viewModel.setScreenshakeDisabled(it) },
                onToggleFlashesDisabled = { viewModel.setFlashesDisabled(it) },
                onToggleHapticsDisabled = { viewModel.setHapticsDisabled(it) },
                onQuickSave = { viewModel.quickSave() },
                onSaveGame = {
                    coroutineScope.launch {
                        slotSummaries = viewModel.fetchSaveSlots()
                        saveLoadMode = "save"
                    }
                },
                onLoadGame = {
                    coroutineScope.launch {
                        slotSummaries = viewModel.fetchSaveSlots()
                        saveLoadMode = "load"
                    }
                },
                onReturnToTitle = { viewModel.quickSaveAndReturnToTitle(onReturnToTitle) },
                partyStatus = uiState.partyStatus,
                onShowSkillTree = { memberId -> viewModel.openSkillTree(memberId) },
                onShowDetails = { memberId -> viewModel.openPartyMemberDetails(memberId) },
                statusMessage = uiState.menuFeedback,
                trackedQuest = trackedQuest,
                activeQuests = uiState.questLogActive,
                completedQuests = uiState.questLogCompleted,
                minimap = uiState.minimap,
                fullMap = uiState.fullMap,
                theme = activeTheme,
                isCurrentRoomDark = isRoomDark,
                onMenuAction = { viewModel.onMenuActionInvoked() },
                creditsLabel = uiState.progressionSummary.creditsLabel,
                activeMeal = uiState.activeMeal,
                fishingJournal = uiState.fishingJournal,
                inventoryItems = uiState.inventoryPreview,
                equippedItems = uiState.equippedItems,
                completedMilestones = uiState.completedMilestones,
                equippedWeapons = uiState.equippedWeapons,
                equippedArmors = uiState.equippedArmors,
                onEquipItem = { slot, itemId, characterId ->
                    viewModel.equipInventoryItem(slot, itemId, characterId)
                },
                onEquipMod = { slot, itemId, characterId ->
                    val result = viewModel.requestEquipInventoryMod(slot, itemId, characterId)
                    if (result is com.example.starborn.domain.inventory.ModEquipResult.TransferRequired && itemId != null) {
                        val owner = characterId ?: result.sources.firstOrNull()?.characterId
                        if (owner != null) pendingModMove = com.example.starborn.domain.inventory.ModTransferRequest(
                            com.example.starborn.domain.inventory.ModLocation(owner, slot), itemId, result.sources)
                    }
                },
                onEquipWeapon = { characterId, weaponId ->
                    viewModel.equipWeapon(characterId, weaponId)
                },
                resolveWeaponItem = viewModel::weaponItem,
                onEquipArmor = { characterId, armorId ->
                    viewModel.equipArmor(characterId, armorId)
                },
                resolveArmorItem = viewModel::armorItem,
                onUseInventoryItem = onUsePreviewItem,
                onShowQuestDetails = { questId ->
                    viewModel.openQuestDetails(questId)
                },
                questDetail = uiState.questDetail,
                onCloseQuestDetails = { viewModel.closeQuestDetails() },
                onToggleQuestTracking = { viewModel.toggleQuestTracking(it) },
                partyMemberDetails = uiState.partyMemberDetails,
                onClosePartyMemberDetails = { viewModel.closePartyMemberDetails() },
                skillTreeOverlay = uiState.skillTreeOverlay,
                onCloseSkillTree = { viewModel.closeSkillTreeOverlay() },
                onUnlockSkill = { viewModel.unlockSkillNode(it) },
                onResetSkillBuild = viewModel::resetPrototypeBuild,
                onCloseMapLegend = { viewModel.closeMapLegend() },
                craftingViewModel = craftingViewModel,
                onTinkerTutorialStep = { viewModel.onTinkerTutorialStep(it) },
                onEnvironmentalPreview = if(com.example.starborn.BuildConfig.DEBUG) ({viewModel.closeMenuOverlay();environmentalPreview=true}) else null,
                onDebugTinkeringTutorial = if (com.example.starborn.BuildConfig.DEBUG) ({ viewModel.debugTriggerTinkeringTutorial() }) else null,
                onPlayAudio = onPlayAudio,
                modifier = Modifier.statusBarsPadding()
            )
        }

        pendingMealReplacement?.let { item ->
            val currentMeal = uiState.activeMeal
            val currentSummary = currentMeal?.let {
                "${it.recipeName} (${it.remainingEncounters}⚔ left · ${com.example.starborn.domain.crafting.MealRules.summary(it)})"
            } ?: "your active meal"
            com.example.starborn.ui.components.StarbornDialog(
                onDismissRequest = { pendingMealReplacement = null },
                title = "Replace your meal?",
                kicker = "Active Meal",
                tone = com.example.starborn.ui.components.StarbornDialogTone.GOLD,
                bodyText = "Eating ${item.name} replaces $currentSummary and starts a new three-battle party bonus.",
                actions = {
                    com.example.starborn.ui.components.StarbornDialogActionRow(
                        primaryLabel = "Replace Meal",
                        onPrimary = {
                            pendingMealReplacement = null
                            beginInventoryUse(item, true)
                        },
                        tone = com.example.starborn.ui.components.StarbornDialogTone.GOLD,
                        dismissLabel = "Keep Current",
                        onDismiss = { pendingMealReplacement = null }
                    )
                }
            )
        }
        if (showInventoryTargetDialog && pendingInventoryItem != null) {
            val targetOptions = menuPartyMembers.map {
                TargetSelectionOption(
                    id = it.id,
                    name = it.name,
                    detail = it.hpLabel,
                    hpProgress = it.hpProgress,
                    portraitPath = it.portraitPath,
                    level = it.level
                )
            }
            val pendingItem = pendingInventoryItem
            if (pendingItem != null) {
                ItemTargetSelectionDialog(
                    itemName = pendingItem.name,
                    targets = targetOptions,
                    onSelect = { targetId ->
                        viewModel.useInventoryItem(pendingItem.id, targetId, replaceMeal = replacingMeal)
                        pendingInventoryItem = null
                        showInventoryTargetDialog = false
                    },
                    onDismiss = {
                        pendingInventoryItem = null
                        showInventoryTargetDialog = false
                    },
                    backgroundColor = FieldMenuDesign.panel.copy(alpha = 0.98f),
                    borderColor = FieldMenuDesign.border.copy(alpha = 0.55f),
                    textColor = FieldMenuDesign.text,
                    accentColor = FieldMenuDesign.cyan
                )
            }
        }
        var saveDialogError by remember { mutableStateOf<String?>(null) }
        if (saveLoadMode != null) {
            SaveLoadDialog(
                mode = saveLoadMode!!,
                slots = slotSummaries,
                onSave = { slot ->
                    coroutineScope.launch {
                        if (!saveDialogBusy) {
                            saveDialogBusy = true
                            saveDialogError = null
                            try {
                                if (viewModel.saveGame(slot)) {
                                    slotSummaries = viewModel.fetchSaveSlots()
                                    saveLoadMode = null
                                } else saveDialogError = "Save failed. Try again."
                            } finally { saveDialogBusy = false }
                        }
                    }
                },
                onLoad = { slot ->
                    saveLoadMode = null
                    viewModel.closeMenuOverlay()
                    viewModel.loadGame(slot)
                },
                onDelete = { slot ->
                    coroutineScope.launch {
                        viewModel.deleteGame(slot)
                        slotSummaries = viewModel.fetchSaveSlots()
                    }
                },
                onDismiss = { if (!saveDialogBusy) { saveLoadMode = null; saveDialogError = null } },
                onSlotsChanged = {
                    coroutineScope.launch { slotSummaries = viewModel.fetchSaveSlots() }
                },
                accentColor = FieldMenuDesign.cyan,
                panelColor = FieldMenuDesign.panel,
                borderColor = FieldMenuDesign.border.copy(alpha = 0.45f),
                textColor = FieldMenuDesign.text,
                modern = true,
                largeTargets = uiState.settings.largeTouchTargets,
                highContrast = uiState.settings.highContrastMode,
                confirmLoad = true,
                busy = saveDialogBusy,
                errorMessage = saveDialogError,
                modifier = Modifier
                    .align(Alignment.Center)
                    .zIndex(90f)
            )
        }

        if (walkthroughVisible && com.example.starborn.BuildConfig.ENABLE_SCENARIO_MENU) {
            com.example.starborn.feature.playtest.WalkthroughViewer(
                worldId = uiState.currentWorld?.id,
                roomId = uiState.currentRoom?.id,
                roomTitle = uiState.currentRoom?.title,
                questId = uiState.trackedQuestId,
                questTitle = uiState.questLogActive.firstOrNull { it.id == uiState.trackedQuestId }?.title,
                isTestSession = isTestSession,
                onReturnToGame = { walkthroughVisible = false; viewModel.closeMenuOverlay() }
            )
        }

        if (showBetaSector9CheckIn) {
            val trackedQuestTitle = uiState.questLogActive.firstOrNull { it.id == uiState.trackedQuestId }?.title
            com.example.starborn.feature.feedback.BetaSector9CheckInDialog(
                location = uiState.currentRoom?.title,
                quest = trackedQuestTitle,
                onDismiss = { showBetaSector9CheckIn = false },
                modifier = Modifier.zIndex(100f)
            )
        }

        if (showExitConfirmDialog) {
            com.example.starborn.ui.components.StarbornDialog(
                onDismissRequest = { showExitConfirmDialog = false },
                title = "Return to Title?",
                kicker = "Session Warning",
                tone = com.example.starborn.ui.components.StarbornDialogTone.CORAL,
                bodyText = "Any unsaved progress since your last checkpoint will be lost.",
                modifier = Modifier.zIndex(100f),
                actions = {
                    com.example.starborn.ui.components.StarbornDialogActionRow(
                        primaryLabel = "Exit to Title",
                        onPrimary = {
                            showExitConfirmDialog = false
                            onReturnToTitle()
                        },
                        tone = com.example.starborn.ui.components.StarbornDialogTone.CORAL,
                        dismissLabel = "Stay",
                        onDismiss = { showExitConfirmDialog = false }
                    )
                }
            )
        }

        if (uiState.showBurgQuestAstraExitDialog) {
            com.example.starborn.ui.components.StarbornDialog(
                onDismissRequest = { viewModel.dismissBurgQuestAstraExitDialog() },
                title = "Astra Docked",
                kicker = "Ship Notice",
                tone = com.example.starborn.ui.components.StarbornDialogTone.GOLD,
                bodyText = "Disembarking is unavailable during the BurgQuest demo. Feel free to explore the ship, try out the simulation deck or workbench, or use the Demo menu to finish your visit.",
                modifier = Modifier.zIndex(100f),
                actions = {
                    com.example.starborn.ui.components.StarbornDialogPrimaryButton(
                        label = "Stay Aboard",
                        onClick = { viewModel.dismissBurgQuestAstraExitDialog() },
                        tone = com.example.starborn.ui.components.StarbornDialogTone.GOLD,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            )
        }

        roomTransition?.scriptedStyle?.let { style ->
            com.example.starborn.ui.exploration.ScriptedTravelOverlay(style, roomTransition.destinationTitle,
                roomTransitionProgress.value, uiState.settings.disableScreenshake, Modifier.zIndex(125f))
        }
        if (fadeOverlayAnim.value > 0.01f && uiState.cinematic == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = fadeOverlayAnim.value))
                    .align(Alignment.Center)
                    .zIndex(150f)
            )
        }

        if (roomSetpiece != null && uiState.currentRoom != null && !uiState.isLoading) {
            CarbonRoomSetpieceControls(
                caption = roomSetpiece.caption,
                speaker = roomSetpiece.speaker,
                controlsVisible = !blockingOverlayActive && !importantQuestPopupVisible && !roomTransitionInProgress,
                onOpenMenu = { openFieldMenuImmediately(null) },
                modifier = Modifier.maestroTag("room-${uiState.currentRoom?.id.orEmpty()}")
                    .statusBarsPadding()
            ) {
                roomSetpiece.actions.forEach { action ->
                    CarbonCinemaActionButton(
                        label = roomActionLabel(action),
                        showDesktopKeyHint = false,
                        modifier = Modifier.maestroTag("room-action-${action.name}"),
                        onClick = { inspectWithFeedback(action) }
                    )
                }
            }
        }
        val questAccentColor = themeColor(activeTheme?.accent, Color(0xFF80E0FF))
        val questPalette = QuestHudPalette(questAccentColor, themeColor(activeTheme?.bg, Color(0xFF070E18)), panelBorderColor)
        val trackedQuest = uiState.questLogActive.firstOrNull { it.id == uiState.trackedQuestId }
            ?: uiState.questLogActive.firstOrNull()
        LaunchedEffect(uiState.isMenuOverlayVisible, uiState.menuTab) {
            if (uiState.isMenuOverlayVisible && uiState.menuTab == MenuTab.JOURNAL) questPresentations.readJournal()
        }
        val deferPassiveBanners = blockingOverlayActive || importantQuestPopupVisible ||
            roomSetpiece != null || roomTransitionInProgress ||
            approachingCombat || combatTransitionVisible

        val showQuestNotice = !deferPassiveBanners && questPresentations.important.isEmpty() &&
            questPresentations.updates.isNotEmpty() && !uiState.isLoading
        if (showQuestNotice) {
            FieldQuestNotice(
                state = questPresentations,
                roomId = uiState.currentRoom?.id,
                palette = questPalette,
                reducedMotion = uiState.settings.disableScreenshake,
                showPulse = !uiState.settings.disableFlashes,
                onObjectiveChecked = { viewModel.playQuestPresentationCue("quest_update") },
                onOpenJournal = { questId ->
                    questPresentations.readQuest(questId)
                    if (uiState.questLogActive.any { it.id == questId }) {
                        if (uiState.trackedQuestId != questId) viewModel.toggleQuestTracking(questId)
                        showQuestPeek = true
                    } else {
                        viewModel.selectMenuTab(MenuTab.JOURNAL)
                        openFieldMenuImmediately(MenuTab.JOURNAL)
                        viewModel.openQuestDetails(questId)
                    }
                },
                modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding()
                    .padding(top = 8.dp, start = 16.dp, end = 16.dp)
                    .widthIn(max = 420.dp).zIndex(20f)
            )
        }
        if (roomSetpiece == null && !uiState.isMenuOverlayVisible && uiState.cinematic == null) {
            val bottomTrackedQuest = trackedQuest.takeUnless { isRoomDark }
            val bottomExitLabel = if (uiState.canReturnToHub) {
                com.example.starborn.ui.exploration.roomExitPillLabel(isDisembarkingHub)
            } else null
            val bottomExitDescription = if (uiState.canReturnToHub) {
                com.example.starborn.ui.exploration.roomExitAccessibilityLabel(
                    sectorTitle = uiState.currentHub?.title,
                    isDisembarking = isDisembarkingHub
                )
            } else null
            ExplorationBottomControls(
                isTutorialBeacon = uiState.isTinkeringTutorialActive || uiState.isGearTutorialActive,
                onOpenMenu = { openFieldMenuImmediately(null) },
                enabled = !blockingOverlayActive && !importantQuestPopupVisible && !roomTransitionInProgress && !uiState.isLoading,
                trackedQuest = bottomTrackedQuest,
                unreadQuestCount = if (isRoomDark) 0 else questPresentations.unreadQuestCount,
                accentColor = questAccentColor,
                questPalette = questPalette,
                onOpenQuestPeek = {
                    if (trackedQuest != null) {
                        questPresentations.readQuest(trackedQuest.id)
                        showQuestPeek = true
                    } else {
                        viewModel.selectMenuTab(MenuTab.JOURNAL)
                        openFieldMenuImmediately(MenuTab.JOURNAL)
                    }
                },
                exitLabel = bottomExitLabel,
                exitContentDescription = bottomExitDescription,
                onExit = if (uiState.canReturnToHub) { { viewModel.requestReturnToHub() } } else null,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        uiState.cinematic?.let { cinematic ->
            CinematicOverlay(
                state = cinematic,
                onAdvance = {
                    if (cinematic.fadeOnExit && cinematic.stepIndex == cinematic.stepCount - 1) {
                        cinematicExit.finish(cinematic.sceneId, viewModel::advanceCinematic)
                    } else viewModel.advanceCinematic()
                },
                onSkip = {
                    if (cinematic.fadeOnExit) {
                        cinematicExit.finish(cinematic.sceneId, viewModel::skipCinematic)
                    } else viewModel.skipCinematic()
                },
                audioCuePlayer = audioCuePlayer,
                disableScreenshake = effectiveDisableScreenshake,
                disableFlashes = effectiveDisableFlashes,
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(200f)
            )
        }
        CarbonCinematicExitCurtain(cinematicExit)

        uiState.skillTreeOverlay?.takeUnless { uiState.isMenuOverlayVisible }?.let { overlay ->
            SkillTreeOverlay(
                overlay = overlay,
                theme = null,
                onClose = { viewModel.closeSkillTreeOverlay() },
                onUnlockSkill = { viewModel.unlockSkillNode(it) },
                onResetBuild = { viewModel.resetPrototypeBuild(overlay.characterId) }
            )
        }

        uiState.partyMemberDetails?.takeUnless { uiState.isMenuOverlayVisible }?.let { details ->
            PartyMemberDetailsDialog(
                details = details,
                accentColor = FieldMenuDesign.cyan,
                borderColor = FieldMenuDesign.border,
                onDismiss = { viewModel.closePartyMemberDetails() }
            )
        }

        uiState.eventAnnouncement?.takeIf { queuedNotice == ExplorationNotice.ANNOUNCEMENT }?.let { announcement ->
            EventAnnouncementOverlay(
                announcement = announcement,
                theme = activeTheme,
                onDismiss = { viewModel.dismissEventAnnouncement() },
                modifier = Modifier
                    .align(Alignment.Center)
                    .zIndex(60f)
            )
        }

        uiState.levelUpPrompt?.takeIf { canPresentLevelUp(uiState, gateRevealActive || restRecoveryNotice != null || areaEntryBlocking || environmentalPreview || saveLoadMode != null || showInventoryTargetDialog) }?.let { prompt ->
            LevelUpOverlay(
                prompt = prompt,
                onDismiss = { viewModel.dismissLevelUpPrompt() },
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .zIndex(65f)
            )
        }


        if (uiState.isQuestLogVisible) {
            QuestJournalOverlay(
                trackedQuest = uiState.questLogActive.firstOrNull { it.id == uiState.trackedQuestId },
                activeQuests = uiState.questLogActive,
                completedQuests = uiState.questLogCompleted,
                failedQuests = uiState.failedQuests,
                questLog = uiState.questLogEntries,
                accentColor = questAccentColor,
                onClose = { viewModel.closeQuestLog() },
                onSelectQuest = { questId ->
                    viewModel.openQuestDetails(questId)
                },
                modifier = Modifier.align(Alignment.Center).zIndex(45f)
            )
        }

        if (uiState.isMapLegendVisible && !uiState.isMenuOverlayVisible) {
            MapLegendOverlay(
                onClose = { viewModel.closeMapLegend() },
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxSize()
                    .zIndex(50f),
                accentColor = themeColor(activeTheme?.accent, Color(0xFF7BE4FF)),
                panelColor = themeColor(activeTheme?.bg, Color(0xFF050A12)).copy(alpha = 0.94f),
                borderColor = themeColor(activeTheme?.border, Color.White.copy(alpha = 0.25f)),
                textColor = themeColor(activeTheme?.fg, Color.White)
            )
        }

        if (uiState.isAstraRecreationVisible) {
            com.example.starborn.feature.exploration.ui.components.AstraRecreationDialog(
                games = uiState.astraArcadeEntries,
                tokenBalance = uiState.astraArcadeTokens,
                prizesAvailable = uiState.astraPrizesAvailable,
                disableFlashes = effectiveDisableFlashes,
                onGame = viewModel::openRecreationArcade,
                onPrizes = viewModel::openRecreationPrizes,
                onClose = viewModel::closeAstraRecreation
            )
        }

        uiState.astraFacility?.let { facility ->
            val facilityKicker = if (facility.recordSection != null) {
                "ASTRA CARGO ARCHIVE"
            } else {
                "ASTRA FACILITY"
            }
            com.example.starborn.ui.components.StarbornDialog(
                onDismissRequest = viewModel::closeAstraFacility,
                title = facility.title,
                kicker = facilityKicker,
                tone = com.example.starborn.ui.components.StarbornDialogTone.SKY,
                maxWidth = 480.dp,
                content = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (facility.recordSection != null && facility.recordSection != "records") {
                            com.example.starborn.feature.exploration.ui.components.CargoRecordTabs(
                                facility.recordSection.orEmpty(), viewModel::selectCargoRecord
                            )
                        }
                        if (facility.entries.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.04f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (facility.recordSection == null) "The crew is out just now." else "No entries recorded yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = com.example.starborn.ui.components.StarbornDialogTokens.Muted,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                        facility.entries.forEach { entry ->
                            if (entry.action != null) {
                                Surface(
                                    onClick = { entry.action?.let(viewModel::selectAstraFacilityEntry) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFF0B1C2B),
                                    border = BorderStroke(
                                        1.dp,
                                        com.example.starborn.ui.components.StarbornDialogTokens.Sky.copy(alpha = 0.42f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = entry.title,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = com.example.starborn.ui.components.StarbornDialogTokens.Sky
                                            )
                                            if (entry.body.isNotBlank()) {
                                                Text(
                                                    text = entry.body,
                                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                                    color = com.example.starborn.ui.components.StarbornDialogTokens.BodyText
                                                )
                                            }
                                        }
                                        Text(
                                            text = "▸",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = com.example.starborn.ui.components.StarbornDialogTokens.Gold
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF0A1624),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Min)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(3.dp)
                                                .fillMaxHeight()
                                                .background(com.example.starborn.ui.components.StarbornDialogTokens.Sky.copy(alpha = 0.72f))
                                        )
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = entry.title,
                                                color = com.example.starborn.ui.components.StarbornDialogTokens.Sky,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                            if (entry.body.isNotBlank()) {
                                                Text(
                                                    text = entry.body,
                                                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                                                    color = com.example.starborn.ui.components.StarbornDialogTokens.BodyText
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                actions = {
                    com.example.starborn.ui.components.StarbornDialogGhostButton(
                        label = "Close",
                        onClick = viewModel::closeAstraFacility,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            )
        }

        if (uiState.isCatchLogVisible) {
            com.example.starborn.ui.components.StarbornDialog(
                onDismissRequest = viewModel::closeCatchLog,
                title = "Astra Catch Log",
                kicker = "CARGO BAY SPECIMEN ARCHIVE",
                tone = com.example.starborn.ui.components.StarbornDialogTone.SKY,
                maxWidth = 480.dp,
                content = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        com.example.starborn.feature.exploration.ui.components.CargoRecordTabs("catch", viewModel::selectCargoRecord)
                        Text(
                            text = "Records remain permanently logged even after cooking or selling your catch.",
                            style = MaterialTheme.typography.bodySmall,
                            color = com.example.starborn.ui.components.StarbornDialogTokens.Muted
                        )
                        com.example.starborn.feature.fishing.ui.FishingJournal(uiState.fishingJournal, initiallyExpanded = true)
                    }
                },
                actions = {
                    com.example.starborn.ui.components.StarbornDialogGhostButton(
                        label = "Close",
                        onClick = viewModel::closeCatchLog,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            )
        }

        if (uiState.isMilestoneGalleryVisible) {
            MilestoneGalleryOverlay(
                history = uiState.milestoneHistory,
                currentRoom = uiState.currentRoom,
                onClose = { viewModel.closeMilestoneGallery() }
            )
        }

        if (queuedNotice == ExplorationNotice.PROMPT) {
            val displayedPrompt = uiState.prompt
            UIPromptOverlay(
                prompt = displayedPrompt,
                onDismiss = { viewModel.dismissPrompt(displayedPrompt?.id) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp)
                    .zIndex(200f)
            )
        }

        QuickQuestPeekOverlay(
            visible = showQuestPeek,
            trackedQuest = uiState.questLogActive.firstOrNull { it.id == uiState.trackedQuestId },
            activeQuests = uiState.questLogActive,
            palette = questPalette,
            reducedMotion = uiState.settings.disableScreenshake,
            onDismiss = { showQuestPeek = false },
            onTrackQuest = { questId ->
                questPresentations.readQuest(questId)
                viewModel.toggleQuestTracking(questId)
            },
            onOpenFullJournal = {
                viewModel.selectMenuTab(MenuTab.JOURNAL)
                openFieldMenuImmediately(MenuTab.JOURNAL)
            },
            onOpenQuestDetails = { questId ->
                viewModel.selectMenuTab(MenuTab.JOURNAL)
                openFieldMenuImmediately(MenuTab.JOURNAL)
                viewModel.openQuestDetails(questId)
            },
            modifier = Modifier.zIndex(25f)
        )

        LaunchedEffect(roomSetpiece != null) {
            if (roomSetpiece != null) {
                questPresentations.discardStaleToasts()
            }
        }

        ProgressToastOverlay(
            state = questPresentations,
            deferShowing = deferPassiveBanners,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(start = 16.dp, bottom = ExplorationControlSpacing.noticeBottomClearance)
                .zIndex(180f)
        )

        QuestDetailOverlay(
            state = questPresentations,
            palette = questPalette,
            deferShowing = questDetailBlockingOverlayActive || areaEntryBlocking || environmentalPreview || saveLoadMode != null || showInventoryTargetDialog,
            onPresentationVisibleChanged = { importantQuestPopupVisible = it },
            onPresentationStarted = { type ->
                val cueKey = when (type) {
                    QuestBannerType.NEW -> "quest_new"
                    QuestBannerType.COMPLETED -> "quest_complete"
                    QuestBannerType.PROGRESS -> "quest_update"
                    QuestBannerType.FAILED -> "error"
                }
                viewModel.playQuestPresentationCue(cueKey)
            },
            onShowDetails = { questId ->
                viewModel.openQuestDetails(questId)
            },
            modifier = Modifier.zIndex(30f)
        )



        uiState.questDetail?.takeUnless { uiState.isMenuOverlayVisible }?.let { detail ->
            QuestDetailSheet(
                detail = detail,
                accentColor = questAccentColor,
                onClose = { viewModel.closeQuestDetails() },
                onToggleTrack = { questId -> viewModel.toggleQuestTracking(questId) },
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .zIndex(55f)
            )
        }

        CraftingFxOverlay(
            bursts = fxBursts,
            onExpired = { id -> fxBursts.removeAll { it.id == id } },
            modifier = Modifier.fillMaxSize()
        )

        if(environmentalPreview && uiState.currentRoom!=null) {
            val previewRoom=uiState.currentRoom!!
            val clipboard=androidx.compose.ui.platform.LocalClipboardManager.current
            com.example.starborn.ui.environment.EnvironmentalEffectsPreview(previewRoom,
                viewModel.environmentalAssets.environmentalEffectsCatalog,rememberRoomBackgroundPainter(previewRoom.backgroundImage),
                com.example.starborn.ui.vfx.rememberAndroidEnvironmentSteam(true),uiState.roomState,uiState.completedMilestones,
                onCopy={clipboard.setText(androidx.compose.ui.text.AnnotatedString(it))},onClose={environmentalPreview=false})
        }
        if (currentRoom?.id == "launch_bay" && keyboardNavigationReady &&
            !uiState.forceBlackScreen && uiState.fadeOverlay == null) {
            com.example.starborn.ui.AnsweringLampReveal(
                uiState.completedMilestones, uiState.roomState["lamps_answered"] == true,
                effectiveDisableFlashes || effectiveDisableScreenshake, viewModel.runtime::markAnsweringLampsSeen,
                Modifier.zIndex(25f), gestures = swipeGestureModifier,
                onStageAudio = viewModel.runtime::onAnsweringLampStageAudio
            ) { path -> com.example.starborn.ui.background.rememberCachedAssetPainterOrNull(path) }
        }
        val exitsVisible = roomSetpiece == null &&
            !blockingOverlayActive &&
            !importantQuestPopupVisible &&
            !roomTransitionInProgress &&
            !showInventoryTargetDialog &&
            saveLoadMode == null
        val directionTopClearance = if (topHudHeightPx > 0) {
            (with(hudDensity) { topHudHeightPx.toDp() } + 8.dp).coerceIn(112.dp, 460.dp)
        } else {
            112.dp
        }
        DirectionIndicatorsOverlay(
            indicators = uiState.directionIndicators,
            roomKey = uiState.currentRoom?.id,
            showWestLamp = uiState.currentRoom?.id == "pit_shaft",
            enabled = exitsVisible,
            visible = exitsVisible,
            reducedMotion = effectiveDisableFlashes || effectiveDisableScreenshake,
            onTravel = { direction ->
                if (!roomTransitionInProgress) viewModel.travel(direction)
            },
            topClearance = directionTopClearance,
            bottomClearance = ExplorationControlSpacing.southExitBottomClearance,
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(12.dp)
                .zIndex(1f)
        )
    }
    if (areaEntryActive) {
        AreaEntryOverlay(
            entry = areaEntry.copy(region = areaEntry.region ?: uiState.currentHub?.title),
            accentColor = themeColor(uiState.theme?.accent, Color(0xFF63E6FF)),
            reducedMotion = effectiveDisableScreenshake || effectiveDisableFlashes,
            onBackdropStrengthChanged = { areaEntryBackdropStrength = it }
        ) {
            finishedAreaEntryId = areaEntry.id
            if (areaEntry.id == hubAreaEntry?.id) onHubAreaEntryFinished()
        }
    }
}
}

private data class WorldHeaderPalette(
    val titleTint: Color,
    val accentTint: Color
)

private fun worldHeaderPalette(worldId: String, fallbackWarm: Color, fallbackAccent: Color): WorldHeaderPalette {
    val id = worldId.lowercase(Locale.ROOT)
    return when {
        id.contains("world_2") || id.contains("sector9") -> WorldHeaderPalette(
            titleTint = Color(0xFFE7F5C8),
            accentTint = Color(0xFF4BE3C8)
        )
        id.contains("world_3") || id.contains("spire") -> WorldHeaderPalette(
            titleTint = Color(0xFFF3E8FF),
            accentTint = Color(0xFF56E1FF)
        )
        id.contains("world_4") || id.contains("foundry") -> WorldHeaderPalette(
            titleTint = Color(0xFFFFD599),
            accentTint = Color(0xFFFF7A3D)
        )
        id.contains("world_5") || id.contains("orbital") -> WorldHeaderPalette(
            titleTint = Color(0xFFEAF4FF),
            accentTint = Color(0xFF7BC8FF)
        )
        id.contains("world_6") || id.contains("source") -> WorldHeaderPalette(
            titleTint = Color(0xFFFFE7A3),
            accentTint = Color(0xFFB58BFF)
        )
        else -> WorldHeaderPalette(
            titleTint = fallbackWarm,
            accentTint = fallbackAccent
        )
    }
}

@Composable
private fun RoomHeaderPanel(
    roomId: String,
    worldId: String,
    sectorLabel: String,
    isGateway: Boolean,
    canReturnToHub: Boolean = false,
    gatewayEnabled: Boolean = true,
    hasHostiles: Boolean,
    roomTitle: String,
    isDark: Boolean,
    obscureTitle: Boolean,
    reduceMotion: Boolean,
    titleColor: Color,
    warmTitleColor: Color,
    minimap: MinimapUiState?,
    minimapSize: Dp,
    onReturnToHub: () -> Unit = {},
    detailsHidden: Boolean?,
    onTitleClick: () -> Unit,
    onMapClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = remember(worldId, warmTitleColor, titleColor) {
        worldHeaderPalette(worldId, warmTitleColor, titleColor)
    }
    val arrivalProgress = remember(roomId) { CoreAnimatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(roomId, reduceMotion) {
        if (reduceMotion) {
            arrivalProgress.snapTo(1f)
        } else {
            arrivalProgress.snapTo(0f)
            arrivalProgress.animateTo(1f, animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing))
        }
    }
    val hostilePulse = if (hasHostiles && !reduceMotion) {
        val hostilePulseTransition = rememberInfiniteTransition(label = "roomHeaderHostilePulse")
        val p by hostilePulseTransition.animateFloat(
            initialValue = 0.55f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "hostilePulseAlpha"
        )
        p
    } else {
        1f
    }

    val tickColor = when {
        isDark -> Color(0xFF94A3B8).copy(alpha = 0.45f)
        hasHostiles -> Color(0xFFFF6B6B)
        else -> palette.titleTint
    }
    val breadcrumbClickable = canReturnToHub && gatewayEnabled && !isDark

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .then(
                            if (breadcrumbClickable) {
                                Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable(onClick = onReturnToHub)
                                    .semantics { contentDescription = "Exit to $sectorLabel" }
                                    .padding(vertical = 2.dp, horizontal = 2.dp)
                            } else Modifier
                        )
                ) {
                    if (breadcrumbClickable) {
                        Text(
                            text = "‹",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                shadow = Shadow(Color(0xF0000000), Offset(0f, 2f), 8f)
                            ),
                            color = palette.accentTint
                        )
                    }
                    Text(
                        text = sectorLabel.uppercase(Locale.ROOT),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 14.5.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp,
                            shadow = Shadow(Color(0xF0000000), Offset(0f, 2f), 8f)
                        ),
                        color = if (isDark) Color(0xFF94A3B8) else palette.accentTint,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (hasHostiles) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFF6B6B).copy(alpha = hostilePulse))
                    )
                    Text(
                        text = "HOSTILE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.85.sp,
                            shadow = Shadow(Color(0xF0000000), Offset(0f, 1.5f), 6f)
                        ),
                        color = Color(0xFFFF9B96)
                    )
                }
            }

            val p = arrivalProgress.value
            val titleAction = detailsHidden?.let { if (it) "Show room details" else "View room artwork" }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable(
                    enabled = titleAction != null || roomId == "weather_lab",
                    role = androidx.compose.ui.semantics.Role.Button,
                    onClickLabel = titleAction, onClick = onTitleClick
                )
            ) {
                Text(
                    text = if (obscureTitle) "???" else roomTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 26.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.15.sp,
                        shadow = Shadow(
                            color = Color(0xF0000000),
                            offset = Offset(0f, 2f),
                            blurRadius = 11f
                        )
                    ),
                    color = Color.White.copy(alpha = if (isDark) 0.92f else 1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .graphicsLayer {
                            alpha = 0.45f + 0.55f * p
                            translationX = (1f - p) * (-12f)
                        }
                )
                if (titleAction != null) {
                    Icon(Icons.Filled.ChevronRight, titleAction, tint = palette.accentTint,
                        modifier = Modifier.padding(start = 4.dp).size(24.dp).graphicsLayer {
                            rotationZ = if (detailsHidden == true) 90f else -90f
                        })
                }
            }

            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .width(34.dp)
                    .height(2.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .graphicsLayer {
                        scaleX = p.coerceAtLeast(0.01f)
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                    }
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(tickColor, Color.Transparent)
                        )
                    )
            )
        }
        MinimapWidget(
            minimap = minimap,
            onLegend = onMapClick,
            obscured = isDark,
            accentColor = palette.accentTint,
            modifier = Modifier.requiredSize(minimapSize)
        )
    }
}

private fun serviceOffsets(count: Int, spacing: Float): List<Pair<Float, Float>> = when (count) {
    1 -> listOf(0f to 0f)
    2 -> listOf(-spacing to 0f, spacing to 0f)
    3 -> listOf(-spacing to 0f, 0f to -spacing * 0.9f, spacing to 0f)
    else -> listOf(
        -spacing to -spacing,
        spacing to -spacing,
        -spacing to spacing,
        spacing to spacing
    )
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun QuestDetailSheet(
    detail: QuestDetailUi,
    accentColor: Color,
    onClose: () -> Unit,
    onToggleTrack: (String) -> Unit,
    embedded: Boolean = false,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val isMainOrTracked = detail.tracked || com.example.starborn.feature.exploration.presentation.QuestJournalGrouping.isMainQuest(detail.id)
    val tone = when {
        detail.completed -> com.example.starborn.ui.components.StarbornDialogTone.GOLD
        isMainOrTracked -> com.example.starborn.ui.components.StarbornDialogTone.GOLD
        else -> com.example.starborn.ui.components.StarbornDialogTone.SKY
    }
    val sheetAccent = tone.accent
    val sections = detail.stages.ifEmpty {
        listOf(
            QuestStageDetailUi(
                id = "current",
                title = detail.stageTitle ?: "Current Stage",
                description = detail.stageDescription,
                objectives = detail.objectives,
                stageIndex = detail.stageIndex,
                current = !detail.completed,
                completed = detail.completed
            )
        )
    }
    val shape = RoundedCornerShape(20.dp)
    Surface(
        modifier = if (embedded) modifier.fillMaxWidth() else modifier
            .fillMaxWidth(0.92f)
            .fillMaxHeight(0.85f),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, sheetAccent.copy(alpha = if (embedded) 0.36f else 0.48f)),
        shadowElevation = if (embedded) 0.dp else 18.dp
    ) {
        Column(
            modifier = Modifier
                .then(if (embedded) Modifier.fillMaxWidth() else Modifier.fillMaxSize())
                .background(Brush.verticalGradient(listOf(tone.glassTop, tone.glassBottom)))
        ) {
            com.example.starborn.ui.components.StarbornDialogHairline(tone = tone)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
                    .then(if (embedded) Modifier else Modifier.verticalScroll(scrollState)),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (detail.completed) {
                                com.example.starborn.ui.components.StarbornDialogBadge(
                                    label = "Completed",
                                    color = com.example.starborn.ui.components.StarbornDialogTokens.Emerald
                                )
                            } else {
                                if (detail.tracked) {
                                    com.example.starborn.ui.components.StarbornDialogBadge(
                                        label = "★ Tracked",
                                        color = com.example.starborn.ui.components.StarbornDialogTokens.Gold
                                    )
                                }
                                com.example.starborn.ui.components.StarbornDialogBadge(
                                    label = if (com.example.starborn.feature.exploration.presentation.QuestJournalGrouping.isMainQuest(detail.id)) "Main Story" else "Side Quest",
                                    color = com.example.starborn.ui.components.StarbornDialogTokens.Sky
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.White.copy(alpha = 0.06f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                                ) {
                                        Text(
                                            text = "STAGE ${detail.stageIndex + 1} / ${detail.totalStages}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.5.sp,
                                                letterSpacing = 0.8.sp,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = com.example.starborn.ui.components.StarbornDialogTokens.Muted,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = detail.title,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 23.sp,
                                    lineHeight = 28.sp
                                ),
                            color = com.example.starborn.ui.components.StarbornDialogTokens.Cream,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!embedded) {
                        IconButton(onClick = onClose) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close",
                                tint = com.example.starborn.ui.components.StarbornDialogTokens.Muted
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(sheetAccent.copy(alpha = 0.38f), Color.White.copy(alpha = 0.08f), Color.Transparent)
                            )
                        )
                )
                detail.summary.takeIf { it.isNotBlank() }?.let { summary ->
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.5.sp,
                            lineHeight = 21.sp
                        ),
                        color = com.example.starborn.ui.components.StarbornDialogTokens.BodyText
                    )
                }
                detail.description?.takeIf { it.isNotBlank() }?.let { description ->
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp
                        ),
                        color = com.example.starborn.ui.components.StarbornDialogTokens.Muted
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text(
                        text = if (detail.completed) "STAGE ARCHIVE" else "MISSION OBJECTIVES",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        ),
                        color = sheetAccent
                    )
                    if (sections.all { it.objectives.isEmpty() }) {
                        Text(
                            text = "No objectives listed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = com.example.starborn.ui.components.StarbornDialogTokens.Muted
                        )
                    } else {
                        sections.forEach { stage ->
                            QuestStageSection(stage = stage, accentColor = sheetAccent)
                        }
                    }
                }
                if (detail.rewards.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "REWARDS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            ),
                            color = com.example.starborn.ui.components.StarbornDialogTokens.Sky
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            detail.rewards.forEach { reward ->
                                Surface(
                                    color = com.example.starborn.ui.components.StarbornDialogTokens.Gold.copy(alpha = 0.11f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, com.example.starborn.ui.components.StarbornDialogTokens.Gold.copy(alpha = 0.34f))
                                ) {
                                    Text(
                                        text = reward,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = com.example.starborn.ui.components.StarbornDialogTokens.Cream,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                if (!detail.completed || !embedded) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!detail.completed) {
                            if (detail.tracked) {
                                com.example.starborn.ui.components.StarbornDialogGhostButton(
                                    label = "Stop Tracking",
                                    onClick = { onToggleTrack(detail.id) },
                                    accentColor = com.example.starborn.ui.components.StarbornDialogTokens.Gold,
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                com.example.starborn.ui.components.StarbornDialogPrimaryButton(
                                    label = "Track Quest",
                                    onClick = { onToggleTrack(detail.id) },
                                    tone = tone,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        if (!embedded) {
                            com.example.starborn.ui.components.StarbornDialogGhostButton(
                                label = "Close",
                                onClick = onClose,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestStatusPill(
    text: String,
    accentColor: Color,
    filled: Boolean
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (filled) accentColor.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.045f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = if (filled) 0.38f else 0.24f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (filled) accentColor else Color.White.copy(alpha = 0.72f),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            maxLines = 1
        )
    }
}

@Composable
private fun QuestStageSection(
    stage: QuestStageDetailUi,
    accentColor: Color
) {
    val statusLabel = when {
        stage.current -> "CURRENT"
        stage.completed -> "COMPLETE"
        else -> ""
    }
    val stageAccent = when {
        stage.current -> accentColor
        stage.completed -> com.example.starborn.ui.components.StarbornDialogTokens.Emerald
        else -> com.example.starborn.ui.components.StarbornDialogTokens.Muted
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(13.dp),
        color = if (stage.current) stageAccent.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.03f),
        border = BorderStroke(
            1.dp,
            if (stage.current) stageAccent.copy(alpha = 0.36f) else Color.White.copy(alpha = 0.10f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(stageAccent, CircleShape)
                    )
                    Text(
                        text = "Stage ${stage.stageIndex + 1}: ${stage.title}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.5.sp
                        ),
                        color = if (stage.current) com.example.starborn.ui.components.StarbornDialogTokens.Cream else com.example.starborn.ui.components.StarbornDialogTokens.BodyText
                    )
                }
                if (statusLabel.isNotBlank()) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            letterSpacing = 0.9.sp
                        ),
                        color = stageAccent
                    )
                }
            }
            stage.description?.takeIf { it.isNotBlank() }?.let { description ->
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 15.5.sp,
                        lineHeight = 22.sp
                    ),
                    color = com.example.starborn.ui.components.StarbornDialogTokens.Muted
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                stage.objectives.forEach { objective ->
                    QuestObjectiveRow(
                        objective = objective,
                        accentColor = stageAccent,
                        subdued = stage.completed && !stage.current
                    )
                }
            }
        }
    }
}

@Composable
private fun QuestObjectiveRow(
    objective: QuestObjectiveUi,
    accentColor: Color,
    subdued: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        val icon = if (objective.completed) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked
        val tint = if (objective.completed) accentColor else Color.White.copy(alpha = 0.7f)
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint.copy(alpha = if (subdued) 0.68f else 1f),
            modifier = Modifier.padding(top = 3.dp).size(17.dp)
        )
        Text(
            text = objective.text,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 16.sp,
                lineHeight = 23.sp
            ),
            color = if (subdued) {
                com.example.starborn.ui.components.StarbornDialogTokens.Muted
            } else {
                com.example.starborn.ui.components.StarbornDialogTokens.BodyText
            }
        )
    }
}

fun DrawScope.drawDarkRoomOverlay(
    topLeft: Offset,
    size: Size,
    cornerRadius: CornerRadius,
    overlayColor: Color,
    hatchColor: Color,
    hatchSpacing: Float
) {
    if (size.width <= 0f || size.height <= 0f) return
    val roundRect = RoundRect(
        left = topLeft.x,
        top = topLeft.y,
        right = topLeft.x + size.width,
        bottom = topLeft.y + size.height,
        cornerRadius = cornerRadius
    )
    val shapePath = Path().apply { addRoundRect(roundRect) }
    drawPath(shapePath, color = overlayColor)
    val canvas = drawContext.canvas
    canvas.save()
    canvas.clipPath(shapePath, ClipOp.Intersect)
    val strokeWidth = 1.dp.toPx().coerceAtLeast(0.5f)
    val spacing = hatchSpacing.coerceAtLeast(strokeWidth * 3f)
    var offset = -size.height
    while (offset < size.width + size.height) {
        val start = Offset(topLeft.x + offset, topLeft.y)
        val end = Offset(start.x + size.height * 1.2f, topLeft.y + size.height * 1.2f)
        drawLine(
            color = hatchColor,
            start = start,
            end = end,
            strokeWidth = strokeWidth
        )
        offset += spacing
    }
    canvas.restore()
}



@Composable
internal fun MenuOverlay(
    selectedTab: MenuTab,
    returnReminderAction: @Composable () -> Unit = {},
    onOpenRegionMap: (() -> Unit)? = null,
    onOpenWalkthrough: (() -> Unit)? = null,
    onSelectTab: (MenuTab) -> Unit,
    onClose: () -> Unit,
    onOpenInventory: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenMapLegend: () -> Unit,
    onOpenFieldKit: () -> Unit,
    settings: SettingsUiState,
    feedbackLocation: String? = null,
    feedbackQuest: String? = null,
    onMusicVolumeChange: (Float) -> Unit,
    onSfxVolumeChange: (Float) -> Unit,
    onVoiceVolumeChange: (Float) -> Unit,
    onToggleTutorials: (Boolean) -> Unit,
    onToggleVignette: (Boolean) -> Unit,
    onToggleModernFieldMenu: (Boolean) -> Unit = {},
    onToggleHighContrast: (Boolean) -> Unit = {},
    onToggleLargeTouchTargets: (Boolean) -> Unit = {},
    onToggleOneHandedTargeting: (Boolean) -> Unit = {},
    onToggleScreenshakeDisabled: (Boolean) -> Unit = {},
    onToggleFlashesDisabled: (Boolean) -> Unit = {},
    onToggleHapticsDisabled: (Boolean) -> Unit = {},
    onQuickSave: () -> Unit,
    onSaveGame: () -> Unit,
    onLoadGame: () -> Unit,
    onReturnToTitle: (() -> Unit)? = null,
    partyStatus: PartyStatusUi,
    onShowSkillTree: (String) -> Unit,
    onShowDetails: (String) -> Unit,
    statusMessage: String?,
    trackedQuest: QuestSummaryUi?,
    activeQuests: List<QuestSummaryUi>,
    completedQuests: List<QuestSummaryUi>,
    minimap: MinimapUiState?,
    fullMap: FullMapUiState?,
    theme: Theme?,
    isCurrentRoomDark: Boolean,
    onMenuAction: () -> Unit,
    creditsLabel: String,
    inventoryItems: List<InventoryPreviewItemUi>,
    equippedItems: Map<String, String>,
    completedMilestones: Set<String>,
    equippedWeapons: Map<String, String>,
    equippedArmors: Map<String, String>,
    onEquipItem: (String, String?, String) -> Unit,
    onEquipMod: (String, String?, String) -> Unit,
    onEquipWeapon: (String, String?) -> Unit,
    resolveWeaponItem: (String) -> Item?,
    onEquipArmor: (String, String?) -> Unit,
    resolveArmorItem: (String) -> Item?,
    onUseInventoryItem: (InventoryPreviewItemUi) -> Unit,
    onShowQuestDetails: (String) -> Unit,
    questDetail: QuestDetailUi?,
    onCloseQuestDetails: () -> Unit,
    onToggleQuestTracking: (String) -> Unit,
    partyMemberDetails: PartyMemberDetailsUi?,
    onClosePartyMemberDetails: () -> Unit,
    skillTreeOverlay: SkillTreeOverlayUi?,
    onCloseSkillTree: () -> Unit,
    onUnlockSkill: (String) -> Unit,
    onResetSkillBuild: (String) -> Unit,
    onCloseMapLegend: () -> Unit,
    craftingViewModel: CraftingViewModel? = null,
    onTinkerTutorialStep: ((com.example.starborn.feature.crafting.TinkeringTutorialStep) -> Unit)? = null,
    isTinkeringTutorialActive: Boolean = false,
    isGearTutorialActive: Boolean = false,
    activeMeal: com.example.starborn.domain.session.ActiveMealBuff? = null,
    fishingJournal: List<com.example.starborn.domain.fishing.FishingJournalEntry> = emptyList(),
    onEnvironmentalPreview: (() -> Unit)? = null,
    onDebugTinkeringTutorial: (() -> Unit)? = null,
    onPlayAudio: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val panelColor = FieldMenuDesign.shell.copy(alpha = 0.98f)
    val panelBorder = FieldMenuDesign.border
    val accentColor = FieldMenuDesign.cyan
    val warmAccent = FieldMenuDesign.gold
    val roomAtmosphere = themeColor(theme?.accent, accentColor)
    var detailKind by rememberSaveable { mutableStateOf<MenuDetailKind?>(null) }
    var detailId by rememberSaveable { mutableStateOf<String?>(null) }
    var detailItem by remember { mutableStateOf<InventoryPreviewItemUi?>(null) }
    var rootScrollPosition by rememberSaveable { mutableIntStateOf(0) }
    val sheetScroll = rememberScrollState()
    val menuScope = rememberCoroutineScope()

    fun openDetail(
        kind: MenuDetailKind,
        id: String? = null,
        item: InventoryPreviewItemUi? = null,
        onOpen: () -> Unit = {}
    ) {
        rootScrollPosition = sheetScroll.value
        detailKind = kind
        detailId = id
        detailItem = item
        menuScope.launch { sheetScroll.scrollTo(0) }
        onOpen()
    }

    fun closeDetail() {
        when (detailKind) {
            MenuDetailKind.QUEST -> onCloseQuestDetails()
            MenuDetailKind.PARTY_MEMBER -> onClosePartyMemberDetails()
            MenuDetailKind.SKILL_TREE -> onCloseSkillTree()
            MenuDetailKind.MAP_LEGEND -> onCloseMapLegend()
            else -> Unit
        }
        detailKind = null
        detailId = null
        detailItem = null
        menuScope.launch { sheetScroll.scrollTo(rootScrollPosition) }
    }

    var selectedPartyId by rememberSaveable { mutableStateOf<String?>(null) }
    val activePartyId = selectedPartyId?.takeIf { id -> partyStatus.members.any { it.id == id } }
        ?: partyStatus.members.firstOrNull()?.id
    val pageContent: @Composable () -> Unit = {
                    if (detailKind == null && selectedTab == MenuTab.MAP && onOpenRegionMap != null) {
                        val tone = com.example.starborn.ui.components.StarbornDialogTone.SKY
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, tone.accent.copy(alpha = 0.36f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Brush.verticalGradient(listOf(tone.glassTop, tone.glassBottom)))
                            ) {
                                com.example.starborn.ui.components.StarbornDialogHairline(tone = tone)
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    com.example.starborn.ui.components.StarbornDialogBadge(
                                        label = "Navigation Active",
                                        color = com.example.starborn.ui.components.StarbornDialogTokens.Sky
                                    )
                                    Text(
                                        text = "Region Map",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 21.sp
                                        ),
                                        color = com.example.starborn.ui.components.StarbornDialogTokens.Cream
                                    )
                                    Text(
                                        text = "Return to the region map to select a destination. Your current route selection is preserved.",
                                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                        color = com.example.starborn.ui.components.StarbornDialogTokens.BodyText
                                    )
                                    com.example.starborn.ui.components.StarbornDialogPrimaryButton(
                                        label = "Return to Region Map",
                                        onClick = onOpenRegionMap,
                                        tone = tone,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    } else if (detailKind == null) MenuTabContentArea(
                        tab = selectedTab,
                        selectedMemberId = activePartyId,
                        onSelectMember = { memberId -> selectedPartyId = memberId },
                        activeMeal = activeMeal,
                        accentColor = accentColor,
                        borderColor = panelBorder,
                        isCurrentRoomDark = isCurrentRoomDark,
                        statusMessage = statusMessage,
                        partyStatus = partyStatus,
                        trackedQuest = trackedQuest,
                        activeQuests = activeQuests,
                        completedQuests = completedQuests,
                        minimap = minimap,
                        fullMap = fullMap,
                        settings = settings,
                        feedbackLocation = feedbackLocation,
                        feedbackQuest = feedbackQuest,
                        onMenuAction = onMenuAction,
                        onOpenInventory = onOpenInventory,
                        onOpenJournal = onOpenJournal,
                        onOpenMapLegend = {
                            openDetail(MenuDetailKind.MAP_LEGEND, onOpen = onOpenMapLegend)
                        },
                        onOpenFieldKit = onOpenFieldKit,
                        onMusicVolumeChange = onMusicVolumeChange,
                        onSfxVolumeChange = onSfxVolumeChange,
                        onVoiceVolumeChange = onVoiceVolumeChange,
                        onToggleTutorials = onToggleTutorials,
                        onToggleVignette = onToggleVignette,
                        onToggleModernFieldMenu = onToggleModernFieldMenu,
                        onToggleHighContrast = onToggleHighContrast,
                        onToggleLargeTouchTargets = onToggleLargeTouchTargets,
                        onToggleOneHandedTargeting = onToggleOneHandedTargeting,
                        onToggleScreenshakeDisabled = onToggleScreenshakeDisabled,
                        onToggleFlashesDisabled = onToggleFlashesDisabled,
                        onToggleHapticsDisabled = onToggleHapticsDisabled,
                        onQuickSave = onQuickSave,
                        onSaveGame = onSaveGame,
                        onLoadGame = onLoadGame,
                        onReturnToTitle = onReturnToTitle,
                        onShowSkillTree = { memberId ->
                            openDetail(MenuDetailKind.SKILL_TREE, id = memberId) {
                                onShowSkillTree(memberId)
                            }
                        },
                        onShowDetails = { memberId ->
                            openDetail(MenuDetailKind.PARTY_MEMBER, id = memberId) {
                                onShowDetails(memberId)
                            }
                        },
                        inventoryItems = inventoryItems,
                        equippedItems = equippedItems,
                        completedMilestones = completedMilestones,
                        equippedWeapons = equippedWeapons,
                        equippedArmors = equippedArmors,
                        onEquipItem = onEquipItem,
                        onEquipMod = onEquipMod,
                        onEquipWeapon = onEquipWeapon,
                        resolveWeaponItem = resolveWeaponItem,
                        onEquipArmor = onEquipArmor,
                        resolveArmorItem = resolveArmorItem,
                        onUseInventoryItem = onUseInventoryItem,
                        onShowQuestDetails = { questId ->
                            openDetail(MenuDetailKind.QUEST, id = questId) {
                                onShowQuestDetails(questId)
                            }
                        },
                        onTrackQuest = onToggleQuestTracking,
                        onShowItemDetails = { item ->
                            openDetail(MenuDetailKind.INVENTORY_ITEM, id = item.id, item = item)
                        },
                        craftingViewModel = craftingViewModel,
                        onTinkerTutorialStep = onTinkerTutorialStep,
                        onEnvironmentalPreview = onEnvironmentalPreview,
                        onDebugTinkeringTutorial = onDebugTinkeringTutorial,
                        onOpenWalkthrough = onOpenWalkthrough,
                        onPlayAudio = onPlayAudio,
                        creditsLabel = creditsLabel,
                        isGearTutorialActive = isGearTutorialActive,
                        fishingJournal = fishingJournal
                    ) else MenuNestedDetailContent(
                        detailKind = detailKind,
                        detailId = detailId,
                        detailItem = detailItem?.let { saved ->
                            inventoryItems.firstOrNull { it.id == saved.id } ?: saved.copy(quantity = 0)
                        },
                        questDetail = questDetail,
                        partyMemberDetails = partyMemberDetails,
                        skillTreeOverlay = skillTreeOverlay,
                        fullMap = fullMap,
                        accentColor = accentColor,
                        borderColor = panelBorder,
                        onBack = ::closeDetail,
                        onToggleQuestTracking = onToggleQuestTracking,
                        onUnlockSkill = onUnlockSkill,
                        onResetSkillBuild = onResetSkillBuild,
                        onUseItem = { item ->
                            onUseInventoryItem(item)
                        }
                    )
    }

    BackHandler(enabled = detailKind != null) { closeDetail() }
    val cornerRadius = 14.dp

    Surface(
        modifier = modifier.fillMaxSize(),
        shape = RoundedCornerShape(topStart = cornerRadius, topEnd = cornerRadius),
        color = panelColor,
        border = null
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalModernFieldMenu provides true,
                LocalFieldMenuHighContrast provides settings.highContrastMode,
                LocalFieldMenuLargeTargets provides settings.largeTouchTargets,
                com.example.starborn.feature.exploration.ui.menu.LocalFieldMenuReducedMotion provides (settings.disableFlashes || settings.disableScreenshake)
            ) {
                ModernFieldMenu(
                    tab = selectedTab,
                    detailTitle = detailKind?.let { menuDetailTitle(it, selectedTab) },
                    party = partyStatus,
                    selectedMemberId = activePartyId,
                    credits = when {
                        detailKind == MenuDetailKind.SKILL_TREE -> "${skillTreeOverlay?.availableAp ?: 0} AP"
                        selectedTab == MenuTab.INVENTORY && detailKind == null -> creditsLabel
                        else -> null
                    },
                    activeMeal = activeMeal,
                    scroll = sheetScroll,
                    tinkerTutorial = isTinkeringTutorialActive,
                    gearTutorial = isGearTutorialActive,
                    roomAccent = roomAtmosphere,
                    statusMessage = statusMessage,
                    onSelectTab = { tab ->
                        if (detailKind != null) closeDetail()
                        menuScope.launch { sheetScroll.scrollTo(0) }
                        onSelectTab(tab)
                    },
                    onSelectMember = { memberId ->
                        selectedPartyId = memberId
                        when (detailKind) {
                            MenuDetailKind.PARTY_MEMBER -> {
                                detailId = memberId
                                onShowDetails(memberId)
                            }
                            MenuDetailKind.SKILL_TREE -> {
                                detailId = memberId
                                onShowSkillTree(memberId)
                            }
                            else -> Unit
                        }
                    },
                    onBack = ::closeDetail,
                    onSave = onQuickSave,
                    onClose = { if (detailKind != null) closeDetail(); onClose() },
                    feedbackAction = if (com.example.starborn.BuildConfig.ENABLE_FEEDBACK) {
                        { buttonSize ->
                            com.example.starborn.feature.feedback.SendFeedbackPillButton(
                                source = "exploration",
                                location = feedbackLocation,
                                quest = feedbackQuest,
                                buttonHeight = buttonSize
                            )
                        }
                    } else null,
                    returnReminderAction = returnReminderAction,
                    tutorialGuide = {
                        if (isTinkeringTutorialActive && selectedTab == MenuTab.FIELD_KIT && craftingViewModel != null) {
                            val craftState by craftingViewModel.uiState.collectAsState()
                            val step = craftState.tutorialStep
                            LaunchedEffect(step) {
                                if (step != null) onPlayAudio("sfx_hub_node_select")
                            }
                        }
                    },
                    content = pageContent
                )
            }
        }
    }
}

private fun menuDetailTitle(
    detailKind: MenuDetailKind?,
    selectedTab: MenuTab
): String = when (detailKind) {
    MenuDetailKind.QUEST -> "Quest Details"
    MenuDetailKind.INVENTORY_ITEM -> "Item Details"
    MenuDetailKind.PARTY_MEMBER -> "Party Details"
    MenuDetailKind.SKILL_TREE -> "Skill Tree"
    MenuDetailKind.MAP_LEGEND -> "Map Legend"
    null -> selectedTab.label()
}

@Composable
private fun MenuNestedDetailContent(
    detailKind: MenuDetailKind?,
    detailId: String?,
    detailItem: InventoryPreviewItemUi?,
    questDetail: QuestDetailUi?,
    partyMemberDetails: PartyMemberDetailsUi?,
    skillTreeOverlay: SkillTreeOverlayUi?,
    fullMap: FullMapUiState?,
    accentColor: Color,
    borderColor: Color,
    onBack: () -> Unit,
    onToggleQuestTracking: (String) -> Unit,
    onUnlockSkill: (String) -> Unit,
    onResetSkillBuild: (String) -> Unit,
    onUseItem: (InventoryPreviewItemUi) -> Unit
) {
    when (detailKind) {
        MenuDetailKind.QUEST -> if (questDetail?.id.equals(detailId, ignoreCase = true)) {
            QuestDetailSheet(
                detail = questDetail!!,
                accentColor = accentColor,
                onClose = onBack,
                onToggleTrack = onToggleQuestTracking,
                embedded = true,
                modifier = Modifier
            )
        } else MenuDetailLoading("Loading quest file…", accentColor)

        MenuDetailKind.INVENTORY_ITEM -> if (detailItem != null) {
            InventoryItemDetailsContent(
                item = detailItem,
                accentColor = accentColor,
                borderColor = borderColor,
                onUse = detailItem.effect?.takeIf { detailItem.quantity > 0 && !detailItem.combatOnly }?.let { { onUseItem(detailItem) } }
            )
        } else MenuDetailLoading("Item details unavailable.", accentColor)

        MenuDetailKind.PARTY_MEMBER -> if (partyMemberDetails?.id.equals(detailId, ignoreCase = true)) {
            PartyMemberDetailsContent(
                details = partyMemberDetails!!,
                accentColor = accentColor,
                borderColor = borderColor
            )
        } else MenuDetailLoading("Loading party file…", accentColor)

        MenuDetailKind.SKILL_TREE -> if (skillTreeOverlay?.characterId.equals(detailId, ignoreCase = true)) {
            SkillTreeContent(
                overlay = skillTreeOverlay!!,
                accentColor = accentColor,
                borderColor = borderColor,
                onUnlockSkill = onUnlockSkill,
                onResetBuild = { onResetSkillBuild(skillTreeOverlay.characterId) },
                modifier = Modifier
            )
        } else MenuDetailLoading("Loading skill tree…", accentColor)

        MenuDetailKind.MAP_LEGEND -> MapLegendOverlay(
            onClose = onBack,
            accentColor = accentColor,
            panelColor = FieldMenuDesign.panel,
            borderColor = borderColor.copy(alpha = 0.62f),
            textColor = FieldMenuDesign.text,
            embedded = true
        )
        null -> Unit
    }
}

@Composable
private fun MenuDetailLoading(message: String, accentColor: Color) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(FieldMenuDesign.cardRadius),
        color = FieldMenuDesign.panel,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
    ) {
        Text(
            text = message,
            color = FieldMenuDesign.textMuted,
            modifier = Modifier.padding(24.dp)
        )
    }
}

@Composable
internal fun TuningPuzzleDialog(
    puzzle: TuningPuzzleUi,
    onSliderChange: (String, Float) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
    onCue: (com.example.starborn.shared.puzzle.PuzzleCueKind, Float) -> Unit = { _, _ -> }
) {
    val choicePanel = com.example.starborn.shared.puzzle.ChoicePuzzlePanel.forPresentation(puzzle.presentation)
    var hintVisible by remember(puzzle.id) { mutableStateOf(false) }
    var simulationRunId by remember(puzzle.id) { mutableStateOf(0) }
    var isSimulating by remember(puzzle.id) { mutableStateOf(false) }
    val simAnim = remember(puzzle.id) { androidx.compose.animation.core.Animatable(0f) }

    LaunchedEffect(simulationRunId) {
        if (simulationRunId == 0) return@LaunchedEffect
        playChoicePreview(
            panel = choicePanel,
            animation = simAnim,
            reducedMotion = reducedMotion,
            value = { id -> puzzle.sliders.first { it.id == id }.value },
            cue = onCue
        )
        isSimulating = false
        onSubmit()
    }

    com.example.starborn.ui.components.StarbornDialog(
        onDismissRequest = onDismiss,
        title = puzzle.title,
        kicker = "Calibration Terminal",
        tone = com.example.starborn.ui.components.StarbornDialogTone.SKY,
        scrollableBody = false,
        maxWidth = 460.dp,
        modifier = modifier,
        content = {
            if (choicePanel != null) {
                com.example.starborn.shared.puzzle.PuzzleChoices(
                    panel = choicePanel,
                    prompt = puzzle.prompt,
                    hint = puzzle.failureHint,
                    hintVisible = hintVisible,
                    onToggleHint = { hintVisible = !hintVisible },
                    dials = puzzle.sliders.map {
                        com.example.starborn.shared.puzzle.SignalDial(it.id, it.value, it.min, it.max, it.target, it.tolerance)
                    },
                    feedback = puzzle.feedback,
                    onChange = { id, value -> if (!isSimulating) onSliderChange(id, value) },
                    onCue = onCue,
                    simulationProgress = if (isSimulating) simAnim.value else -1f,
                    reducedMotion = reducedMotion
                )
            } else if (puzzle.presentation == "counter_tune") {
                com.example.starborn.shared.puzzle.CounterTunePanel(
                    dials = puzzle.sliders.map {
                        com.example.starborn.shared.puzzle.SignalDial(it.id, it.value, it.min, it.max, it.target, it.tolerance)
                    },
                    onChange = onSliderChange,
                    onHandshake = onSubmit,
                    hintVisible = hintVisible,
                    onHintChange = { hintVisible = it },
                    modifier = Modifier.fillMaxWidth(),
                    feedback = puzzle.feedback,
                    reducedMotion = reducedMotion,
                    onCue = onCue
                )
            } else if (puzzle.presentation == "prism_optics") {
                com.example.starborn.shared.puzzle.PrismOpticsPanel(
                    dials = puzzle.sliders.map {
                        com.example.starborn.shared.puzzle.SignalDial(it.id, it.value, it.min, it.max, it.target, it.tolerance)
                    },
                    onChange = onSliderChange,
                    onCapture = onSubmit,
                    modifier = Modifier.fillMaxWidth(),
                    reducedMotion = reducedMotion,
                    feedbackOverride = puzzle.feedback,
                    onCue = onCue
                )
            } else if (puzzle.presentation == "chrono_trace") {
                com.example.starborn.shared.puzzle.ChronoCoilPanel(
                    dials = puzzle.sliders.map {
                        com.example.starborn.shared.puzzle.SignalDial(it.id, it.value, it.min, it.max, it.target, it.tolerance)
                    },
                    onChange = onSliderChange,
                    onLock = onSubmit,
                    modifier = Modifier.fillMaxWidth(),
                    reducedMotion = reducedMotion,
                    feedbackOverride = puzzle.feedback,
                    onCue = onCue
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = puzzle.prompt,
                        color = com.example.starborn.ui.components.StarbornDialogTokens.BodyText,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    puzzle.feedback?.takeIf { it.isNotBlank() }?.let { feedback ->
                        Text(
                            text = feedback,
                            color = com.example.starborn.ui.components.StarbornDialogTokens.Coral,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    val panelColor = Color.White.copy(alpha = 0.05f)
                    val accent = com.example.starborn.ui.components.StarbornDialogTokens.Sky
                    puzzle.sliders.forEach { slider ->
                        val aligned = kotlin.math.abs(slider.value - slider.target) <= slider.tolerance
                        val readoutColor = if (aligned) com.example.starborn.ui.components.StarbornDialogTokens.Emerald else accent
                        val unit = when (slider.unit) {
                            "deg" -> "°"
                            "BPM" -> " BPM"
                            else -> slider.unit.orEmpty()
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(panelColor, androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                                .border(
                                    1.dp,
                                    readoutColor.copy(alpha = 0.28f),
                                    androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    slider.label,
                                    color = com.example.starborn.ui.components.StarbornDialogTokens.Cream,
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    when {
                                        aligned -> "In range"
                                        slider.value < slider.target -> "Too low"
                                        else -> "Too high"
                                    },
                                    color = readoutColor,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { onSliderChange(slider.id, (slider.value - 1f).coerceIn(slider.min, slider.max)) },
                                    enabled = slider.value > slider.min,
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                    modifier = Modifier.semantics { contentDescription = "Decrease ${slider.label}" }
                                ) { Text("−") }
                                Text(
                                    text = slider.value.roundToInt().toString() + unit,
                                    color = readoutColor,
                                    style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum")
                                )
                                OutlinedButton(
                                    onClick = { onSliderChange(slider.id, (slider.value + 1f).coerceIn(slider.min, slider.max)) },
                                    enabled = slider.value < slider.max,
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                    modifier = Modifier.semantics { contentDescription = "Increase ${slider.label}" }
                                ) { Text("+") }
                            }
                            Slider(
                                value = slider.value,
                                onValueChange = { onSliderChange(slider.id, it.roundToInt().toFloat()) },
                                valueRange = slider.min..slider.max,
                                colors = androidx.compose.material3.SliderDefaults.colors(
                                    thumbColor = readoutColor, activeTrackColor = readoutColor
                                ),
                                modifier = Modifier.semantics { contentDescription = "${slider.label} control" }
                            )
                        }
                    }
                }
            }
        },
        actions = {
            if (puzzle.presentation !in setOf("counter_tune", "prism_optics", "chrono_trace")) {
                com.example.starborn.ui.components.StarbornDialogActionRow(
                    primaryLabel = choicePanel?.submitLabel ?: "Engage Handshake",
                    primaryWeight = if (choicePanel == com.example.starborn.shared.puzzle.ChoicePuzzlePanel.CHOIR_LOCK) 1.55f else 1f,
                    primaryMaxLines = 2,
                    onPrimary = {
                        if (choicePanel != null) {
                            if (!isSimulating) {
                                isSimulating = true
                                simulationRunId += 1
                            }
                        } else {
                            onSubmit()
                        }
                    },
                    tone = com.example.starborn.ui.components.StarbornDialogTone.SKY,
                    primaryEnabled = !isSimulating && (choicePanel == null || puzzle.sliders.all { it.value >= 0f }),
                    dismissLabel = "Cancel",
                    onDismiss = onDismiss
                )
            } else {
                com.example.starborn.ui.components.StarbornDialogGhostButton(
                    label = "Cancel",
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    )
}

@Composable
private fun MenuTabContentArea(
    tab: MenuTab,
    accentColor: Color,
    borderColor: Color,
    isCurrentRoomDark: Boolean,
    statusMessage: String?,
    partyStatus: PartyStatusUi,
    trackedQuest: QuestSummaryUi?,
    activeQuests: List<QuestSummaryUi>,
    completedQuests: List<QuestSummaryUi>,
    minimap: MinimapUiState?,
    fullMap: FullMapUiState?,
    settings: SettingsUiState,
    feedbackLocation: String? = null,
    feedbackQuest: String? = null,
    onMenuAction: () -> Unit,
    onOpenInventory: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenMapLegend: () -> Unit,
    onOpenFieldKit: () -> Unit,
    onMusicVolumeChange: (Float) -> Unit,
    onSfxVolumeChange: (Float) -> Unit,
    onVoiceVolumeChange: (Float) -> Unit,
    onToggleTutorials: (Boolean) -> Unit,
    onToggleVignette: (Boolean) -> Unit,
    onToggleModernFieldMenu: (Boolean) -> Unit = {},
    onToggleHighContrast: (Boolean) -> Unit = {},
    onToggleLargeTouchTargets: (Boolean) -> Unit = {},
    onToggleOneHandedTargeting: (Boolean) -> Unit = {},
    onToggleScreenshakeDisabled: (Boolean) -> Unit = {},
    onToggleFlashesDisabled: (Boolean) -> Unit = {},
    onToggleHapticsDisabled: (Boolean) -> Unit = {},
    onQuickSave: () -> Unit,
    onSaveGame: () -> Unit,
    onLoadGame: () -> Unit,
    onReturnToTitle: (() -> Unit)? = null,
    onShowSkillTree: (String) -> Unit,
    onShowDetails: (String) -> Unit,
    inventoryItems: List<InventoryPreviewItemUi>,
    equippedItems: Map<String, String>,
    completedMilestones: Set<String>,
    equippedWeapons: Map<String, String>,
    equippedArmors: Map<String, String>,
    onEquipItem: (String, String?, String) -> Unit,
    onEquipMod: (String, String?, String) -> Unit,
    onEquipWeapon: (String, String?) -> Unit,
    resolveWeaponItem: (String) -> Item?,
    onEquipArmor: (String, String?) -> Unit,
    resolveArmorItem: (String) -> Item?,
    onUseInventoryItem: (InventoryPreviewItemUi) -> Unit,
        onShowQuestDetails: (String) -> Unit,
    onTrackQuest: ((String) -> Unit)? = null,
    onShowItemDetails: (InventoryPreviewItemUi) -> Unit,
    craftingViewModel: CraftingViewModel? = null,
    onTinkerTutorialStep: ((com.example.starborn.feature.crafting.TinkeringTutorialStep) -> Unit)? = null,
    onEnvironmentalPreview: (() -> Unit)? = null,
    onDebugTinkeringTutorial: (() -> Unit)? = null,
    onOpenWalkthrough: (() -> Unit)? = null,
    onPlayAudio: (String) -> Unit = {},
    creditsLabel: String,
    isGearTutorialActive: Boolean = false,
    fishingJournal: List<com.example.starborn.domain.fishing.FishingJournalEntry> = emptyList(),
    selectedMemberId: String? = null,
    onSelectMember: (String) -> Unit = {},
    activeMeal: com.example.starborn.domain.session.ActiveMealBuff? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        when (tab) {
            MenuTab.INVENTORY -> InventoryTabContent(
                inventoryItems = inventoryItems,
                equippedItems = equippedItems,
                completedMilestones = completedMilestones,
                equippedWeapons = equippedWeapons,
                equippedArmors = equippedArmors,
                partyMembers = partyStatus.members,
                accentColor = accentColor,
                borderColor = borderColor,
                onEquipItem = onEquipItem,
                onEquipMod = onEquipMod,
                onEquipWeapon = onEquipWeapon,
                resolveWeaponItem = resolveWeaponItem,
                onEquipArmor = onEquipArmor,
                resolveArmorItem = resolveArmorItem,
                onUseConsumable = onUseInventoryItem,
                onShowItemDetails = onShowItemDetails,
                creditsLabel = creditsLabel,
                compareMod = craftingViewModel?.let { it::equipmentComparison },
                weaponLoadoutEffects = craftingViewModel?.let { it::weaponLoadoutEffects },
                isGearTutorialActive = isGearTutorialActive
            )
            MenuTab.FIELD_KIT -> {
                if (craftingViewModel != null) {
                    TinkerTabContent(
                        craftingViewModel = craftingViewModel,
                        onTutorialStepChanged = onTinkerTutorialStep,
                        accentColor = accentColor,
                        borderColor = borderColor,
                        onPlayAudio = onPlayAudio,
                        fishingJournal = fishingJournal
                    )
                } else {
                    FieldKitTabContent(
                        accentColor = accentColor,
                        borderColor = borderColor,
                        onOpenFieldKit = onOpenFieldKit
                    )
                }
            }
            MenuTab.JOURNAL -> JournalTabContent(
                trackedQuest = trackedQuest,
                activeQuests = activeQuests,
                completedQuests = completedQuests,
                accentColor = accentColor,
                borderColor = borderColor,
                onQuestSelected = onShowQuestDetails,
                onTrackQuest = onTrackQuest
            )
            MenuTab.MAP -> MapTabContent(
                objective = (trackedQuest ?: activeQuests.firstOrNull())?.let { it.currentObjective ?: it.stageDescription },
                minimap = minimap,
                fullMap = fullMap,
                isCurrentRoomDark = isCurrentRoomDark,
                accentColor = accentColor,
                borderColor = borderColor,
                onMenuAction = onMenuAction,
                onOpenMapLegend = onOpenMapLegend,
            )
            MenuTab.STATS -> {
                val member = partyStatus.members.firstOrNull { it.id == selectedMemberId }
                    ?: partyStatus.members.firstOrNull()
                ModernPartyPage(
                    member = member,
                    onDetails = onShowDetails,
                    onSkills = onShowSkillTree,
                    activeMeal = activeMeal,
                    members = partyStatus.members,
                    selectedMemberId = selectedMemberId,
                    onSelectMember = onSelectMember,
                    showEquipmentHint = isGearTutorialActive && member?.id == "nova"
                ) {
                    InventoryEquipmentPreview(
                        inventoryItems = inventoryItems,
                        equippedItems = equippedItems,
                        completedMilestones = completedMilestones,
                        equippedWeapons = equippedWeapons,
                        equippedArmors = equippedArmors,
                        partyMembers = listOfNotNull(member),
                        borderColor = borderColor,
                        accentColor = accentColor,
                        onEquipItem = onEquipItem,
                        onEquipMod = onEquipMod,
                        onEquipWeapon = onEquipWeapon,
                        resolveWeaponItem = resolveWeaponItem,
                        onEquipArmor = onEquipArmor,
                        resolveArmorItem = resolveArmorItem,
                        compareMod = craftingViewModel?.let { it::equipmentComparison },
                        weaponLoadoutEffects = craftingViewModel?.let { it::weaponLoadoutEffects },
                        isGearTutorialActive = isGearTutorialActive && member?.id == "nova"
                    )
                }
            }
            MenuTab.SETTINGS -> SettingsTabContent(
                settings = settings,
                feedbackLocation = feedbackLocation,
                feedbackQuest = feedbackQuest,
                onToggleModernFieldMenu = onToggleModernFieldMenu,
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
                onQuickSave = onQuickSave,
                onSaveGame = onSaveGame,
                onLoadGame = onLoadGame,
                onReturnToTitle = onReturnToTitle,
                onEnvironmentalPreview = onEnvironmentalPreview,
                onDebugTinkeringTutorial = onDebugTinkeringTutorial,
                onOpenWalkthrough = onOpenWalkthrough
            )
        }
    }
}

@Composable
private fun SimulationDeckDialog(
    programs: List<com.example.starborn.feature.exploration.presentation.SimulationProgramDefinition>,
    onSelectSimulation: (List<String>) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf("TRAINING PROTOCOLS") }

    val allPrograms = programs.map {
        SimulationProgram(it.title, it.category, it.enemyIds, it.description, Color(it.accentArgb))
    }

    val categories = listOf("THE RESONANCE CRUCIBLE", "APEX BOSS ARCHIVES", "TRAINING PROTOCOLS")
    val currentPrograms = remember(selectedCategory, programs) {
        allPrograms.filter { it.category == selectedCategory }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp)
                .wrapContentHeight(),
            shape = RoundedCornerShape(22.dp),
            color = Color.Transparent,
            shadowElevation = 20.dp,
            border = BorderStroke(1.2.dp, Color(0xFF00E5FF).copy(alpha = 0.52f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                com.example.starborn.ui.components.StarbornDialogTokens.MidnightTop.copy(alpha = 0.97f),
                                com.example.starborn.ui.components.StarbornDialogTokens.MidnightBottom.copy(alpha = 0.99f)
                            )
                        )
                    )
            ) {
                com.example.starborn.ui.components.StarbornDialogHairline(
                    tone = com.example.starborn.ui.components.StarbornDialogTone.SKY
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 580.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "COMBAT SIMULATOR",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.5.sp
                                ),
                                color = Color(0xFF67E8F9)
                            )
                            Text(
                                text = "ASTRA SIMULATION DECK",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 19.sp,
                                    letterSpacing = 0.6.sp
                                ),
                                color = com.example.starborn.ui.components.StarbornDialogTokens.Cream
                            )
                        }
                        Surface(
                            onClick = onDismiss,
                            shape = CircleShape,
                            color = Color(0xFF122034),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                androidx.compose.material3.Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Close",
                                    tint = com.example.starborn.ui.components.StarbornDialogTokens.Cream,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = com.example.starborn.feature.exploration.presentation.AstraCatalog.simulationRules,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                        color = com.example.starborn.ui.components.StarbornDialogTokens.Muted
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categories.forEach { cat ->
                            val isSelected = cat == selectedCategory
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedCategory = cat },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) Color(0xFF00E5FF).copy(alpha = 0.18f) else Color(0xFF0A1624),
                                border = BorderStroke(
                                    if (isSelected) 1.2.dp else 1.dp,
                                    if (isSelected) Color(0xFF67E8F9) else Color.White.copy(alpha = 0.14f)
                                )
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)) {
                                    Text(
                                        text = when (cat) {
                                            "THE RESONANCE CRUCIBLE" -> "CRUCIBLE"
                                            "APEX BOSS ARCHIVES" -> "APEX BOSS"
                                            else -> "TRAINING"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (isSelected) Color(0xFF67E8F9) else com.example.starborn.ui.components.StarbornDialogTokens.Muted,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    if (currentPrograms.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.04f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "More programs unlock as the crew completes campaign encounters.",
                                style = MaterialTheme.typography.bodySmall,
                                color = com.example.starborn.ui.components.StarbornDialogTokens.Muted,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                    currentPrograms.forEach { program ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectSimulation(program.enemyIds) },
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF0B1928),
                            border = BorderStroke(1.dp, program.accentColor.copy(alpha = 0.42f))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = program.title,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = program.accentColor
                                    )
                                    Text(
                                        text = program.description,
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                                        color = com.example.starborn.ui.components.StarbornDialogTokens.BodyText.copy(alpha = 0.84f)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = program.accentColor.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, program.accentColor.copy(alpha = 0.72f))
                                ) {
                                    Text(
                                        text = "ENGAGE",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.6.sp
                                        ),
                                        color = program.accentColor,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class SimulationProgram(
    val title: String,
    val category: String,
    val enemyIds: List<String>,
    val description: String,
    val accentColor: Color
)

@Composable
private fun AstraNavConsoleDialog(
    routeHint: String,
    destinations: List<com.example.starborn.domain.session.AstraDestination>,
    dockedTitle: String,
    dockedWorldId: String?,
    transitTitle: String?,
    arrivalTitle: String?,
    onDisembark: () -> Unit,
    onSelectDestination: (worldId: String, hubId: String, roomId: String, nodeId: String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp)
                .wrapContentHeight(),
            shape = RoundedCornerShape(22.dp),
            color = Color.Transparent,
            shadowElevation = 20.dp,
            border = BorderStroke(1.2.dp, com.example.starborn.ui.components.StarbornDialogTokens.Gold.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                com.example.starborn.ui.components.StarbornDialogTokens.MidnightTop.copy(alpha = 0.97f),
                                com.example.starborn.ui.components.StarbornDialogTokens.MidnightBottom.copy(alpha = 0.99f)
                            )
                        )
                    )
            ) {
                com.example.starborn.ui.components.StarbornDialogHairline(
                    tone = com.example.starborn.ui.components.StarbornDialogTone.GOLD
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 580.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "ORBITAL FLIGHT DECK",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.5.sp
                                ),
                                color = com.example.starborn.ui.components.StarbornDialogTokens.Gold
                            )
                            Text(
                                text = "ASTRA NAVIGATION TERMINAL",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.5.sp,
                                    letterSpacing = 0.5.sp
                                ),
                                color = com.example.starborn.ui.components.StarbornDialogTokens.Cream
                            )
                        }
                        if (transitTitle == null) {
                            Surface(
                                onClick = onDismiss,
                                shape = CircleShape,
                                color = Color(0xFF122034),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    androidx.compose.material3.Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Close",
                                        tint = com.example.starborn.ui.components.StarbornDialogTokens.Cream,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF0A1624),
                        border = BorderStroke(
                            1.dp,
                            if (arrivalTitle != null) com.example.starborn.ui.components.StarbornDialogTokens.Emerald.copy(alpha = 0.45f)
                            else com.example.starborn.ui.components.StarbornDialogTokens.Gold.copy(alpha = 0.28f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = when {
                                transitTitle != null -> "IN TRANSIT\nSetting course for $transitTitle…"
                                arrivalTitle != null -> "ARRIVAL COMPLETE\nDocked at $arrivalTitle. Disembark to explore the regional map, or stay aboard."
                                else -> "Currently docked at: $dockedTitle\nChoose a route and set course. Use the cargo ramp to disembark."
                            },
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                            color = com.example.starborn.ui.components.StarbornDialogTokens.BodyText,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }

                    if (transitTitle != null) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = com.example.starborn.ui.components.StarbornDialogTokens.Gold,
                            trackColor = Color.White.copy(alpha = 0.14f)
                        )
                    } else if (arrivalTitle != null) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            com.example.starborn.ui.components.StarbornDialogPrimaryButton(
                                label = "Disembark",
                                onClick = onDisembark,
                                tone = com.example.starborn.ui.components.StarbornDialogTone.GOLD,
                                modifier = Modifier.fillMaxWidth()
                            )
                            com.example.starborn.ui.components.StarbornDialogGhostButton(
                                label = "Stay aboard",
                                onClick = onDismiss,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            destinations.forEach { dest ->
                                val isDocked = dest.worldId == dockedWorldId
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(enabled = !isDocked) {
                                            onSelectDestination(dest.worldId, dest.hubId, dest.roomId, dest.nodeId)
                                        },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isDocked) Color(0xFF10222A) else Color(0xFF0E1B2B),
                                    border = BorderStroke(
                                        if (isDocked) 1.2.dp else 1.dp,
                                        if (isDocked) com.example.starborn.ui.components.StarbornDialogTokens.Emerald.copy(alpha = 0.55f)
                                        else com.example.starborn.ui.components.StarbornDialogTokens.Gold.copy(alpha = 0.38f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = dest.title.substringAfter(": "),
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = if (isDocked) com.example.starborn.ui.components.StarbornDialogTokens.Emerald
                                                else com.example.starborn.ui.components.StarbornDialogTokens.Gold
                                            )
                                            Text(
                                                text = dest.desc,
                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                                                color = com.example.starborn.ui.components.StarbornDialogTokens.BodyText.copy(alpha = 0.82f)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Surface(
                                            shape = RoundedCornerShape(9.dp),
                                            color = (if (isDocked) com.example.starborn.ui.components.StarbornDialogTokens.Emerald else com.example.starborn.ui.components.StarbornDialogTokens.Gold).copy(alpha = 0.16f),
                                            border = BorderStroke(
                                                1.dp,
                                                (if (isDocked) com.example.starborn.ui.components.StarbornDialogTokens.Emerald else com.example.starborn.ui.components.StarbornDialogTokens.Gold).copy(alpha = 0.65f)
                                            )
                                        ) {
                                            Text(
                                                text = if (isDocked) "DOCKED" else "SET COURSE",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = 0.5.sp
                                                ),
                                                color = if (isDocked) com.example.starborn.ui.components.StarbornDialogTokens.Emerald
                                                else com.example.starborn.ui.components.StarbornDialogTokens.Gold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FieldKitTabContent(
    accentColor: Color,
    borderColor: Color,
    onOpenFieldKit: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF061018).copy(alpha = 0.44f),
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Field Tinkering Kit",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
                color = Color.White
            )
            Text(
                text = "Assemble weapon modifications, reinforce suits, and repair scrap components directly in the field.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFA0AEC0)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onOpenFieldKit,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor.copy(alpha = 0.22f),
                    contentColor = Color.White
                ),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Open Tinkering")
            }
        }
    }
}









@Composable
fun MenuSectionCard(
    title: String,
    accentColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (title !in setOf("Inventory Overview", "Party Status", "Quest Journal", "Tinkering", "Map")) {
            Text(title, color = FieldMenuDesign.text, style = MaterialTheme.typography.titleMedium)
        }
        content()
    }
}





@Composable
private fun StatusTicker(
    statusMessage: String?,
    accentColor: Color
) {
    val displayText = statusMessage ?: "All systems normal."
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .background(accentColor, CircleShape)
        )
        Text(
            text = displayText,
            color = Color.White,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun WeatherLabPanel(
    activeWeatherId: String?,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val label = activeWeatherId
        ?.replace('_', ' ')
        ?.uppercase(Locale.getDefault())
        ?: "NONE"
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color(0xE6071018),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.62f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onPrevious,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.72f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = Color.White
                )
            ) {
                Text("PREV")
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "WEATHER LAB",
                    color = accentColor,
                    style = MaterialTheme.typography.labelSmall
                )
                Text(
                    text = label,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Button(
                onClick = onNext,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = Color.Black
                )
            ) {
                Text("NEXT")
            }
        }
    }
}

@Composable
private fun QuickContextActions(
    onOpenInventory: () -> Unit,
    onOpenJournal: () -> Unit,
    onMenuAction: () -> Unit,
    accentColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Shortcuts",
            color = Color.White.copy(alpha = 0.8f),
            style = MaterialTheme.typography.bodySmall
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            ThemedMenuButton(
                label = "Inventory",
                accentColor = accentColor,
                modifier = Modifier.weight(1f),
                onClick = {
                    onMenuAction()
                    onOpenInventory()
                }
            )
            ThemedMenuButton(
                label = "Journal",
                accentColor = accentColor,
                modifier = Modifier.weight(1f),
                onClick = {
                    onMenuAction()
                    onOpenJournal()
                }
            )
        }
    }
}

@Composable
private fun QuestPreviewCard(
    quest: QuestSummaryUi?,
    onQuestSelected: ((QuestSummaryUi) -> Unit)? = null
) {
    if (quest == null) {
        Text(
            text = "No quest tracked. Open the Journal to select one.",
            color = Color.White.copy(alpha = 0.8f),
            style = MaterialTheme.typography.bodyMedium
        )
        return
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = if (onQuestSelected != null) {
            Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White.copy(alpha = 0.04f))
                .clickable { onQuestSelected(quest) }
                .padding(14.dp)
        } else Modifier
    ) {
        Text(
            text = quest.title,
            color = Color.White,
            style = MaterialTheme.typography.titleSmall
        )
        quest.stageTitle?.let {
            Text(
                text = it,
                color = Color.White.copy(alpha = 0.85f),
                style = MaterialTheme.typography.bodyMedium
            )
        }
        quest.stageDescription?.let {
            Text(
                text = it,
                color = Color.White.copy(alpha = 0.7f),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}



@Composable
private fun StatBar(
    progress: Float,
    label: String,
    accentColor: Color
) {
    Column {
        LinearProgressIndicator(
            progress = progress.coerceIn(0f, 1f),
            modifier = Modifier.fillMaxWidth(),
            color = accentColor,
            trackColor = Color.White.copy(alpha = 0.2f)
        )
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.8f),
            style = MaterialTheme.typography.bodySmall
        )
    }
}



@Composable
fun ThemedMenuButton(
    label: String,
    accentColor: Color,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = if (enabled) 0.52f else 0.22f)),
        color = if (enabled) Color(0xFF061018).copy(alpha = 0.45f) else Color.Gray.copy(alpha = 0.16f),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            accentColor.copy(alpha = if (enabled) 0.35f else 0.15f),
                            Color(0xFFFFC857).copy(alpha = if (enabled) 0.10f else 0f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (enabled) Color.White else Color.White.copy(alpha = 0.6f),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private enum class MapPoiFilter(val label: String) {
    ALL("All"),
    SERVICES("Services"),
    THREATS("Threats"),
    EXITS("Exits")
}

@Composable
internal fun InteractiveMapPanel(
    fullMap: FullMapUiState?,
    onOpenMapLegend: (() -> Unit)? = null
) {
    val cells = fullMap?.cells.orEmpty()
    val mapMaxStepPx = with(LocalDensity.current) { 58.dp.toPx() }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var activeFilter by remember { mutableStateOf(MapPoiFilter.ALL) }
    var viewportScale by remember { mutableFloatStateOf(1f) }
    var viewportOffset by remember { mutableStateOf(Offset.Zero) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    val selected = cells.firstOrNull { it.roomId == selectedId } ?: cells.firstOrNull { it.isCurrent }

    val visitedCount = remember(cells) { cells.count { it.visited || it.isCurrent } }
    val serviceIds = remember(cells) {
        cells.filter { !it.isDark && !it.isPreview && it.services.any { s -> s != MinimapService.EXIT } }
            .map { it.roomId }.toSet()
    }
    val threatIds = remember(cells) {
        cells.filter { (it.hasEnemies || it.hasNearbyPatrol) && !it.isDark && !it.isPreview }.map { it.roomId }.toSet()
    }
    val exitIds = remember(cells) {
        cells.filter { com.example.starborn.ui.map.mapRoomHasExit(it) }.map { it.roomId }.toSet()
    }
    val highlightedIds: Set<String>? = when (activeFilter) {
        MapPoiFilter.ALL -> null
        MapPoiFilter.SERVICES -> serviceIds
        MapPoiFilter.THREATS -> threatIds
        MapPoiFilter.EXITS -> exitIds
    }

    fun clampOffset(raw: Offset, scale: Float): Offset {
        val maxX = viewportSize.width * scale / 2f
        val maxY = viewportSize.height * scale / 2f
        return Offset(raw.x.coerceIn(-maxX, maxX), raw.y.coerceIn(-maxY, maxY))
    }

    fun centerOnRoom(room: MinimapCellUi?) {
        val target = room ?: return
        if (viewportSize.width <= 0 || viewportSize.height <= 0 || cells.isEmpty()) return
        val minX = cells.minOf { it.gridX }; val maxX = cells.maxOf { it.gridX }
        val minY = cells.minOf { it.gridY }; val maxY = cells.maxOf { it.gridY }
        val step = minOf(
            viewportSize.width.toFloat() / (maxX - minX + 3),
            viewportSize.height.toFloat() / (maxY - minY + 3),
            mapMaxStepPx
        ) * viewportScale
        viewportOffset = clampOffset(
            Offset(((minX + maxX) / 2f - target.gridX) * step, (target.gridY - (minY + maxY) / 2f) * step),
            viewportScale
        )
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (cells.isEmpty()) {
            Text(
                "Survey more rooms to reveal the map.",
                style = MaterialTheme.typography.bodySmall,
                color = FieldMenuDesign.textMuted
            )
        } else {
            // POI Filter strip (proportional weights so Services/Threats/Exits never crowd on narrow phones)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                MapPoiFilter.entries.forEach { filter ->
                    val isSelected = activeFilter == filter
                    val count = when (filter) {
                        MapPoiFilter.ALL -> null
                        MapPoiFilter.SERVICES -> serviceIds.size
                        MapPoiFilter.THREATS -> threatIds.size
                        MapPoiFilter.EXITS -> exitIds.size
                    }
                    val accent = when (filter) {
                        MapPoiFilter.THREATS -> MapPalette.threat
                        MapPoiFilter.EXITS -> MapPalette.gateway
                        else -> FieldMenuDesign.gold
                    }
                    val pillWeight = if (filter == MapPoiFilter.ALL) 0.68f else 1.11f
                    Surface(
                        modifier = Modifier
                            .weight(pillWeight)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { activeFilter = filter },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) accent.copy(alpha = 0.18f) else FieldMenuDesign.panel,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) accent.copy(alpha = 0.72f) else FieldMenuDesign.subtleBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 4.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) Color.White else FieldMenuDesign.textMuted,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (count != null && count > 0) {
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = if (isSelected) accent else accent.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // Framed tactical blueprint map viewport with floating glass HUD controls
            Surface(
                modifier = Modifier.fillMaxWidth().height(330.dp),
                shape = RoundedCornerShape(16.dp),
                color = MapPalette.background,
                border = BorderStroke(1.dp, MapPalette.gateway.copy(alpha = 0.30f)),
                shadowElevation = 6.dp
            ) {
                Box(Modifier.fillMaxSize()) {
                    AreaMapCanvas(
                        cells = cells,
                        modifier = Modifier
                            .fillMaxSize()
                            .onSizeChanged { viewportSize = it }
                            .pointerInput(cells) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val nextScale = (viewportScale * zoom).coerceIn(0.6f, 3.5f)
                                    viewportScale = nextScale
                                    viewportOffset = clampOffset(viewportOffset + pan, nextScale)
                                }
                            },
                        scale = viewportScale,
                        offset = viewportOffset,
                        selectedId = selected?.roomId,
                        onSelect = { selectedId = it.roomId },
                        highlightedRoomIds = highlightedIds
                    )

                    // Top-left survey badge
                    Surface(
                        modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFF061018).copy(alpha = 0.86f),
                        border = BorderStroke(1.dp, MapPalette.visited.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "$visitedCount / ${cells.size} rooms",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                            color = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }

                    // Top-right compact compass badge
                    Surface(
                        modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                        shape = CircleShape,
                        color = Color(0xFF061018).copy(alpha = 0.86f),
                        border = BorderStroke(1.dp, MapPalette.gateway.copy(alpha = 0.40f))
                    ) {
                        Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = "N",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Black),
                                color = MapPalette.gateway
                            )
                        }
                    }

                    // Bottom-right floating glass control cluster (-, +, Fit, Center on Me)
                    Row(
                        modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MapViewportActionButton(
                            icon = Icons.Default.Remove,
                            contentDescription = "Zoom out"
                        ) {
                            val next = (viewportScale / 1.3f).coerceIn(0.6f, 3.5f)
                            viewportScale = next
                            viewportOffset = clampOffset(viewportOffset, next)
                        }
                        MapViewportActionButton(
                            icon = Icons.Default.Add,
                            contentDescription = "Zoom in"
                        ) {
                            val next = (viewportScale * 1.3f).coerceIn(0.6f, 3.5f)
                            viewportScale = next
                            viewportOffset = clampOffset(viewportOffset, next)
                        }
                        MapViewportActionButton(
                            icon = Icons.Default.ZoomOutMap,
                            contentDescription = "Fit map"
                        ) {
                            viewportScale = 1f
                            viewportOffset = Offset.Zero
                        }
                        MapViewportActionButton(
                            icon = Icons.Default.MyLocation,
                            contentDescription = "Center on current room",
                            tint = MapPalette.current
                        ) {
                            val current = cells.firstOrNull { it.isCurrent }
                            selectedId = current?.roomId
                            viewportScale = 1.25f
                            centerOnRoom(current)
                        }
                    }
                }
            }

            // Upgraded Room Inspector Card (with tappable adjacent room chips!)
            selected?.let { room ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = FieldMenuDesign.panel,
                    border = BorderStroke(1.dp, FieldMenuDesign.subtleBorder)
                ) {
                    MapRoomDetails(
                        cell = room,
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        cells = cells,
                        onSelectRoom = { targetId ->
                            selectedId = targetId
                            centerOnRoom(cells.firstOrNull { it.roomId == targetId })
                        }
                    )
                }
            }

            // Compact inline visual key strip + optional Legend button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InlineMapKeyDot(MapPalette.current, "You")
                    InlineMapKeyDot(MapPalette.gateway, "Exit")
                    InlineMapKeyDot(MapPalette.threat, "Hostiles")
                    InlineMapKeyDot(MapPalette.blocked, "Locked")
                }
                if (onOpenMapLegend != null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onOpenMapLegend() }
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = FieldMenuDesign.panel,
                            border = BorderStroke(1.dp, FieldMenuDesign.subtleBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Info, null, Modifier.size(13.dp), tint = MapPalette.gateway)
                                Text(
                                    "Legend",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MapViewportActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color = Color.White.copy(alpha = 0.9f),
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF061018).copy(alpha = 0.88f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(19.dp))
        }
    }
}

@Composable
private fun InlineMapKeyDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = FieldMenuDesign.textMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun MapLegendOverlay(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color,
    panelColor: Color,
    borderColor: Color,
    textColor: Color,
    embedded: Boolean = false
) {
    val tone = com.example.starborn.ui.components.StarbornDialogTone.SKY
    Box(
        modifier = if (embedded) {
            modifier.fillMaxWidth()
        } else {
            modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .padding(20.dp)
        },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            color = Color.Transparent,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, tone.accent.copy(alpha = 0.34f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(tone.glassTop, tone.glassBottom)))
            ) {
                com.example.starborn.ui.components.StarbornDialogHairline(tone = tone)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (embedded) Modifier else Modifier.verticalScroll(rememberScrollState()))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (!embedded) {
                        Text(
                            text = "Map Legend",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp
                            ),
                            color = com.example.starborn.ui.components.StarbornDialogTokens.Cream
                        )
                    }
                    MapLegend()
                    if (!embedded) {
                        com.example.starborn.ui.components.StarbornDialogGhostButton(
                            label = "Close",
                            onClick = onClose,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FullMapCanvas(
    fullMap: FullMapUiState,
    scale: Float = 1f,
    offset: Offset = Offset.Zero,
    modifier: Modifier = Modifier
) {
    AreaMapCanvas(fullMap.cells, modifier.fillMaxWidth().height(260.dp), scale = scale, offset = offset)
}




@Composable
internal fun MenuToggleButton(
    isOpen: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isTutorialBeacon: Boolean = false
) {
    val description = if (isOpen) "Close menu" else "Open menu"
    val baseAlpha = if (isOpen) 0.75f else 1f
    val alpha = if (enabled) baseAlpha else baseAlpha * 0.35f
    val accentColor = Color(0xFF7FE6FF)
    val warmColor = Color(0xFFFFC857)

    val showBeacon = isTutorialBeacon && !isOpen
    val pulseAlpha = if (showBeacon) {
        val pulseTransition = rememberInfiniteTransition(label = "menu_btn_pulse")
        pulseTransition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(750, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulseAlpha"
        ).value
    } else {
        1f
    }

    Surface(
        modifier = modifier
            .height(48.dp)
            .widthIn(min = 122.dp)
            .semantics { contentDescription = description }
            .graphicsLayer { this.alpha = alpha }
            .clickable(enabled = enabled, onClick = onToggle),
        shape = RoundedCornerShape(999.dp),
        color = Color(0xEB0A1422),
        border = BorderStroke(
            if (showBeacon) 1.5.dp else 1.2.dp,
            if (showBeacon) warmColor.copy(alpha = pulseAlpha) else accentColor.copy(alpha = if (isOpen) 0.88f else 0.70f)
        ),
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .height(48.dp)
                .background(
                    Brush.verticalGradient(
                        colors = if (showBeacon) {
                            listOf(
                                warmColor.copy(alpha = 0.22f * pulseAlpha),
                                Color.Transparent
                            )
                        } else {
                            listOf(
                                accentColor.copy(alpha = if (isOpen) 0.20f else 0.12f),
                                Color.Transparent
                            )
                        }
                    )
                )
                .padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Canvas(
                modifier = Modifier
                    .size(18.dp)
                    .alpha(if (enabled) 1f else 0.55f)
            ) {
                val strokeWidth = 2.1.dp.toPx()
                val startX = size.width * 0.10f
                val endX = size.width * 0.90f
                listOf(0.26f, 0.50f, 0.74f).forEach { yFactor ->
                    drawLine(
                        color = if (showBeacon) warmColor else accentColor,
                        start = Offset(startX, size.height * yFactor),
                        end = Offset(endX, size.height * yFactor),
                        strokeWidth = strokeWidth,
                        cap = StrokeCap.Round
                    )
                }
            }
            Text(
                text = "Menu",
                color = if (showBeacon) warmColor else Color(0xFFF6FBFF).copy(alpha = if (enabled) 0.96f else 0.55f),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.3.sp
                )
            )
        }
    }
}

private fun String.toActionTitleCase(): String {
    return this.split(" ")
        .filter { it.isNotBlank() }
        .joinToString(" ") { word ->
            word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
        }
}

internal data class QuickMenuAction(
    @DrawableRes val iconRes: Int? = null,
    val imageVector: ImageVector? = null,
    val label: String,
    val detail: String? = null,
    val roomAction: RoomAction
)


private const val ENEMY_FLAVOR_TAG = "enemy_flavor"

@Composable
private fun QuestJournalOverlay(
    trackedQuest: QuestSummaryUi?,
    activeQuests: List<QuestSummaryUi>,
    completedQuests: List<QuestSummaryUi>,
    failedQuests: Set<String>,
    questLog: List<QuestLogEntryUi>,
    accentColor: Color,
    onClose: () -> Unit,
    onSelectQuest: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val otherActive = remember(trackedQuest, activeQuests) {
        activeQuests.filterNot { it.id == trackedQuest?.id }
    }
    val recentLog = remember(questLog) {
        questLog.sortedByDescending { it.timestamp }.take(12)
    }

    val totalCount = activeQuests.size + completedQuests.size + failedQuests.size

    var page by rememberSaveable { mutableStateOf(QuestJournalPage.ACTIVE) }

    Surface(
        modifier = modifier
            .fillMaxWidth(0.9f)
            .fillMaxHeight(0.8f),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xF0061018),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.42f)),
        shadowElevation = 14.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            accentColor.copy(alpha = 0.12f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.12f)
                        )
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "QUEST JOURNAL",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = accentColor,
                    letterSpacing = 1.1.sp
                )
                Text(
                    text = "$totalCount quests",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = Color.White.copy(alpha = 0.7f)
                )
                Text(
                    text = "Close",
                    color = accentColor.copy(alpha = 0.92f),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, accentColor.copy(alpha = 0.28f), RoundedCornerShape(10.dp))
                        .clickable { onClose() }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }

            QuestJournalToggle(
                current = page,
                onSelect = { page = it },
                accentColor = accentColor,
                borderColor = accentColor.copy(alpha = 0.34f)
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                when (page) {
                    QuestJournalPage.ACTIVE -> {
                        trackedQuest?.let { quest ->
                            item {
                                QuestJournalSectionCard(title = "Tracked Quest") {
                                    QuestJournalRow(
                                        quest = quest,
                                        accentColor = accentColor,
                                        borderColor = accentColor.copy(alpha = 0.34f),
                                        onClick = { onSelectQuest(quest.id) }
                                    )
                                }
                            }
                        } ?: item {
                            QuestJournalSectionCard(title = "Tracked Quest") {
                                Text(
                                    text = "No quest tracked. Select one below.",
                                    color = Color.White.copy(alpha = 0.75f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }

                        if (recentLog.isNotEmpty()) {
                            item {
                                QuestJournalSectionCard(title = "Recent Updates") {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        recentLog.forEach { entry ->
                                            QuestLogEntryRow(entry)
                                        }
                                    }
                                }
                            }
                        }

                        if (otherActive.isNotEmpty()) {
                            item {
                                QuestJournalSectionCard(title = "Active Quests") {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        otherActive.forEach { quest ->
                                            QuestJournalRow(
                                                quest = quest,
                                                accentColor = accentColor,
                                                borderColor = accentColor.copy(alpha = 0.34f),
                                                onClick = { onSelectQuest(quest.id) }
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            item {
                                QuestJournalSectionCard(title = "Active Quests") {
                                    Text(
                                        text = "No active quests yet.",
                                        color = Color.White.copy(alpha = 0.75f),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                    QuestJournalPage.COMPLETED -> {
                        if (completedQuests.isNotEmpty()) {
                            item {
                                QuestJournalSectionCard(title = "Completed Quests") {
                                    com.example.starborn.feature.exploration.ui.tabs.CompletedQuestGroups(
                                        completedQuests, accentColor, accentColor.copy(alpha = .34f), onSelectQuest)

                                }
                            }
                        } else {
                            item {
                                QuestJournalSectionCard(title = "Completed Quests") {
                                    Text(
                                        text = "You haven't finished any quests yet.",
                                        color = Color.White.copy(alpha = 0.75f),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }

                        if (failedQuests.isNotEmpty()) {
                            item {
                                QuestJournalSectionCard(title = "Failed Quests") {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        failedQuests.take(8).forEach { questId ->
                                            Text(
                                                text = "• $questId",
                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp),
                                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { onSelectQuest(questId) }
                                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                            )
                                        }
                                        if (failedQuests.size > 8) {
                                            Text(
                                                text = "+${failedQuests.size - 8} more",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestLogEntryRow(entry: QuestLogEntryUi) {
    val timeLabel = remember(entry.timestamp) {
        DateUtils.getRelativeTimeSpanString(
            entry.timestamp,
            System.currentTimeMillis(),
            DateUtils.MINUTE_IN_MILLIS,
            DateUtils.FORMAT_ABBREV_RELATIVE
        ).toString()
    }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = entry.message,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp),
            color = Color.White
        )
        val subtitle = buildString {
            entry.stageTitle?.takeIf { it.isNotBlank() }?.let { append(it) }
            if (isNotEmpty()) append(" • ")
            append(timeLabel)
        }
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
            color = Color.White.copy(alpha = 0.65f)
        )
    }
}

@Composable
private fun MilestoneTimelineRow(event: MilestoneEvent) {
    val relativeTime = remember(event.timestamp) {
        DateUtils.getRelativeTimeSpanString(
            event.timestamp,
            System.currentTimeMillis(),
            DateUtils.MINUTE_IN_MILLIS,
            DateUtils.FORMAT_ABBREV_RELATIVE
        ).toString()
    }
    Surface(
        color = Color.White.copy(alpha = 0.06f),
        shape = RoundedCornerShape(20.dp)
    ) {
        ConstraintLayout(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            val (iconRef, textRef, timeRef) = createRefs()
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = null,
                tint = Color(0xFFFFD54F),
                modifier = Modifier
                    .size(28.dp)
                    .constrainAs(iconRef) {
                        start.linkTo(parent.start)
                        top.linkTo(parent.top)
                        bottom.linkTo(parent.bottom)
                    }
            )
            Column(
                modifier = Modifier.constrainAs(textRef) {
                    start.linkTo(iconRef.end, margin = 16.dp)
                    end.linkTo(timeRef.start, margin = 12.dp)
                    width = Dimension.fillToConstraints
                },
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = event.title.ifBlank { "Milestone ${event.id}" },
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                    color = Color.White
                )
                Text(
                    text = event.message,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
            Text(
                text = relativeTime,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = Color.White.copy(alpha = 0.65f),
                modifier = Modifier.constrainAs(timeRef) {
                    top.linkTo(parent.top)
                    end.linkTo(parent.end)
                }
            )
        }
    }
}



@Composable
private fun CompactServiceChip(
    action: QuickMenuAction,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        shape = shape,
        color = Color(0xFF0F1B2A).copy(alpha = 0.85f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = "${action.label} action"
                onClick(label = action.label) {
                    onClick()
                    true
                }
            }
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ServiceActionIcon(
                action = action,
                accentColor = accentColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = action.label,
                color = Color.White,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            )
        }
    }
}


private val PresenceChipMinWidth = 100.dp

@Composable
internal fun RoomEntitySection(
    npcs: List<String>,
    npcPresenceNames: Map<String, String>,
    npcPortraitPaths: Map<String, String>,
    npcTradeKeys: Set<String> = emptySet(),
    groundItems: Map<String, Int>,
    serviceActions: List<QuickMenuAction> = emptyList(),
    travelActions: List<Pair<RoomAction, String>> = emptyList(),
    canReturnToHub: Boolean = false,
    gatewayEnabled: Boolean = true,
    sectorTitle: String? = null,
    isDisembarking: Boolean = false,
    onReturnToHub: () -> Unit = {},
    itemDisplayName: (String) -> String,
    itemDetailLabel: (String) -> String?,
    itemIsEquipment: (String) -> Boolean,
    accentColor: Color,
    borderColor: Color,
    isDark: Boolean,
    onNpcClick: (String) -> Unit,
    onCollectItem: (String) -> Unit,
    onCollectAll: () -> Unit,
    onAction: (RoomAction) -> Unit,
    onTravel: (RoomAction) -> Unit = onAction,
    hasLargeEnemy: Boolean = false,
    centerNpcs: Boolean = false
) {
    val itemEntries = remember(groundItems, itemDisplayName, itemIsEquipment) {
        groundItems.entries.sortedWith(
            compareByDescending<Map.Entry<String, Int>> { itemIsEquipment(it.key) }
                .thenBy { itemDisplayName(it.key).lowercase(Locale.getDefault()) }
        )
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        travelActions.forEach { (action, label) ->
            OverworldGatewayCard(
                sectorTitle = null, isDark = isDark, enabled = gatewayEnabled,
                onClick = { onTravel(action) }, routeLabel = label,
                routeAccent = accentColor
            )
        }
        if (canReturnToHub) {
            OverworldGatewayCard(
                sectorTitle = sectorTitle,
                isDisembarking = isDisembarking,
                isDark = isDark,
                onClick = onReturnToHub,
                enabled = gatewayEnabled
            )
        }
        if (npcs.isNotEmpty()) {
            // Keep both Pod Bay galleries clear when the workers answer Jed’s lamp.
            PresenceRailRow(centered = centerNpcs) {
                npcs.forEach { npc ->
                    NpcPresenceChip(
                        npc = npc,
                        label = npcPresenceNames[npc.normalizedNpcKey()] ?: npcDisplayLabel(npc),
                        portraitPath = npcPortraitPaths[npc.normalizedNpcKey()],
                        offersTrade = npc.normalizedNpcKey() in npcTradeKeys,
                        accentColor = accentColor,
                        borderColor = borderColor,
                        isDark = isDark,
                        softenEdges = hasLargeEnemy,
                        onClick = { onNpcClick(npc) }
                    )
                }
            }
        }
        if (serviceActions.isNotEmpty()) {
            PresenceRailRow {
                serviceActions.forEach { action ->
                    ServicePresenceChip(
                        action = action,
                        accentColor = accentColor,
                        borderColor = borderColor,
                        isDark = isDark,
                        onClick = { onAction(action.roomAction) }
                    )
                }
            }
        }
        if (itemEntries.isNotEmpty()) {
            PresenceRailRow {
                itemEntries.forEach { (itemId, quantity) ->
                    FindPresenceChip(
                        itemId = itemId,
                        quantity = quantity,
                        name = itemDisplayName(itemId),
                        detail = itemDetailLabel(itemId),
                        isEquipment = itemIsEquipment(itemId),
                        accentColor = accentColor,
                        borderColor = borderColor,
                        isDark = isDark,
                        onCollectItem = onCollectItem
                    )
                }
                if (itemEntries.size > 1) {
                    Surface(
                        onClick = onCollectAll,
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF071018).copy(alpha = if (isDark) 0.86f else 0.78f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = if (isDark) 0.62f else 0.56f)),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .widthIn(min = 94.dp, max = 118.dp)
                            .height(46.dp)
                            .semantics { contentDescription = "Pick up all nearby items" }
                    ) {
                        Box(
                            modifier = Modifier.background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        accentColor.copy(alpha = if (isDark) 0.20f else 0.15f),
                                        Color.Transparent
                                    )
                                )
                            ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Take all",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ServicePresenceChip(
    action: QuickMenuAction,
    accentColor: Color,
    borderColor: Color,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    Surface(
        shape = shape,
        color = Color(0xFF071018).copy(alpha = if (isDark) 0.86f else 0.72f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = if (isDark) 0.58f else 0.46f)),
        modifier = modifier
            .widthIn(min = PresenceChipMinWidth)
            .heightIn(min = 46.dp)
            .clip(shape)
            .clickable(onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = "${action.label} action"
                onClick(label = action.label) {
                    onClick()
                    true
                }
            }
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onClick)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            accentColor.copy(alpha = if (isDark) 0.18f else 0.14f),
                            borderColor.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 9.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = accentColor.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.62f)),
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    ServiceActionIcon(
                        action = action,
                        accentColor = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = action.label,
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                action.detail?.let { detail ->
                    Text(
                        text = detail,
                        color = Color.White.copy(alpha = 0.72f),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.5.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun OverworldGatewayCard(
    sectorTitle: String?,
    isDisembarking: Boolean = false,
    isDark: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    routeLabel: String? = null,
    routeAccent: Color? = null
) {
    val shape = RoundedCornerShape(10.dp)
    val mapCyan = routeAccent ?: Color(0xFF00E5FF)
    val destination = sectorTitle?.takeIf { it.isNotBlank() } ?: "Colony Map"
    val label = routeLabel ?: when {
        isDisembarking -> "Disembark"
        sectorTitle.isNullOrBlank() -> "Colony Map"
        else -> "$destination map"
    }
    val accessibilityLabel = if (isDisembarking) "Disembark from the Astra" else label
    Surface(
        shape = shape,
        color = Color(0xFF060F17).copy(alpha = if (isDark) 0.88f else 0.76f),
        border = BorderStroke(1.dp, mapCyan.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(enabled = enabled, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = accessibilityLabel
                if (enabled) onClick(label = label) {
                    onClick()
                    true
                }
            }
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            mapCyan.copy(alpha = 0.08f),
                            Color(0xFF061018).copy(alpha = 0.40f)
                        )
                    )
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = mapCyan.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, mapCyan.copy(alpha = 0.45f)),
                    modifier = Modifier.size(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(if (routeLabel == null) Icons.Outlined.Map else Icons.Filled.ChevronRight, contentDescription = null,
                            tint = mapCyan.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
                    }
                }
                Text(
                    text = label,
                    color = routeAccent ?: Color.White.copy(alpha = 0.94f),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null,
                tint = mapCyan.copy(alpha = 0.85f), modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun ServiceActionIcon(
    action: QuickMenuAction,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    action.imageVector?.let { vector ->
        Icon(
            imageVector = vector,
            contentDescription = null,
            tint = accentColor,
            modifier = modifier
        )
    } ?: action.iconRes?.let { res ->
        Icon(
            painter = painterResource(id = res),
            contentDescription = null,
            tint = accentColor,
            modifier = modifier
        )
    }
}

@Composable
private fun PresenceRailRow(
    centered: Boolean = false,
    content: @Composable () -> Unit
) {
    val scrollState = rememberScrollState()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .drawWithContent {
                drawContent()
                val fadeWidth = 22.dp.toPx()
                if (scrollState.value > 0) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color(0xFF050A10), Color.Transparent),
                            startX = 0f,
                            endX = fadeWidth
                        ),
                        size = Size(fadeWidth, size.height)
                    )
                }
                if (scrollState.value < scrollState.maxValue) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color(0xFF050A10)),
                            startX = size.width - fadeWidth,
                            endX = size.width
                        ),
                        topLeft = Offset(size.width - fadeWidth, 0f),
                        size = Size(fadeWidth, size.height)
                    )
                }
            }
    ) {
        Row(
            modifier = Modifier
                .align(if (centered) Alignment.TopCenter else Alignment.TopStart)
                .horizontalScroll(scrollState)
                .padding(end = if (centered) 0.dp else 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            content()
        }
        if (scrollState.value < scrollState.maxValue) Text("›",
            color = Color.White, style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.align(Alignment.CenterEnd).background(Color(0xFF050A10)).padding(horizontal = 3.dp))
    }
}

@Composable
private fun NpcPresenceChip(
    npc: String,
    label: String,
    portraitPath: String?,
    offersTrade: Boolean,
    accentColor: Color,
    borderColor: Color,
    isDark: Boolean,
    softenEdges: Boolean,
    onClick: () -> Unit
) {
    var visibleState by remember(npc) { mutableStateOf(false) }
    val shimmer = remember(npc) { androidx.compose.animation.core.Animatable(0f) }

    LaunchedEffect(npc) {
        visibleState = true
        shimmer.snapTo(0f)
        shimmer.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 650, easing = androidx.compose.animation.core.FastOutSlowInEasing)
        )
    }

    val animAlpha by animateFloatAsState(
        targetValue = if (visibleState) 1f else 0f,
        animationSpec = tween(durationMillis = 280, easing = androidx.compose.animation.core.LinearOutSlowInEasing),
        label = "npcChipAlpha"
    )
    val animOffsetY by animateFloatAsState(
        targetValue = if (visibleState) 0f else 6f,
        animationSpec = tween(durationMillis = 320, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "npcChipOffsetY"
    )

    val halo = (kotlin.math.sin(shimmer.value * Math.PI.toFloat())).coerceIn(0f, 1f)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF071018).copy(alpha = when {
            isDark -> 0.88f
            softenEdges -> 0.48f
            else -> 0.76f
        }),
        border = BorderStroke(
            1.dp,
            accentColor.copy(alpha = if (isDark) (0.68f + 0.30f * halo).coerceAtMost(1f) else (0.54f + 0.38f * halo).coerceAtMost(1f))
        ),
        modifier = Modifier
            .widthIn(min = PresenceChipMinWidth)
            .heightIn(min = 46.dp)
            .graphicsLayer {
                alpha = animAlpha
                translationY = animOffsetY * density
            }
            .maestroTag("npc-$npc")
            .semantics { contentDescription = "Talk to $label" }
    ) {
        Row(
            modifier = Modifier
                .then(
                    if (softenEdges) Modifier.background(
                        Brush.horizontalGradient(
                            0f to Color.Transparent,
                            0.06f to Color(0xE6071018),
                            0.94f to Color(0xE6071018),
                            1f to Color.Transparent
                        )
                    ) else Modifier
                )
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            accentColor.copy(alpha = if (isDark) 0.22f else 0.18f),
                            accentColor.copy(alpha = (0.28f * halo)),
                            borderColor.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 9.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .border((1f + 0.5f * halo).dp, accentColor.copy(alpha = (0.72f + 0.28f * halo).coerceAtMost(1f)), CircleShape)
                    .padding(2.dp)
            ) {
                if (portraitPath.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.18f + 0.12f * halo)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                            color = Color.White.copy(alpha = 0.92f),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                    }
                } else {
                    Image(
                        painter = rememberAssetPainter(
                            portraitPath,
                            painterResource(R.drawable.inventory_icon)
                        ),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }
            }
            Column(
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = label,
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.55f),
                            offset = Offset(0f, 1f),
                            blurRadius = 2f
                        )
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (offersTrade) "Talk • 🛒 Shop" else "Talk",
                    color = if (offersTrade) Color(0xFFFFCA28) else accentColor.copy(alpha = 0.90f),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun String.normalizedNpcKey(): String =
    trim().lowercase(Locale.getDefault())

@Composable
private fun FindPresenceChip(
    itemId: String,
    quantity: Int,
    name: String,
    detail: String?,
    isEquipment: Boolean,
    accentColor: Color,
    borderColor: Color,
    isDark: Boolean,
    onCollectItem: (String) -> Unit
) {
    Surface(
        onClick = { onCollectItem(itemId) },
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF071018).copy(alpha = if (isDark) 0.84f else 0.70f),
        border = BorderStroke(
            1.dp,
            if (isEquipment) accentColor.copy(alpha = if (isDark) 0.62f else 0.50f) else borderColor.copy(alpha = if (isDark) 0.38f else 0.28f)
        ),
        modifier = Modifier
            .widthIn(min = PresenceChipMinWidth)
            .heightIn(min = 46.dp)
            .semantics {
                contentDescription = if (quantity > 1) {
                    "Pick up $quantity $name"
                } else {
                    "Pick up $name"
                }
            }
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            if (isEquipment) accentColor.copy(alpha = if (isDark) 0.20f else 0.15f) else borderColor.copy(alpha = 0.10f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 9.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = if (isEquipment) accentColor.copy(alpha = 0.17f) else Color.White.copy(alpha = 0.07f),
                border = BorderStroke(1.dp, if (isEquipment) accentColor.copy(alpha = 0.62f) else borderColor.copy(alpha = 0.32f)),
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    val itemPainter = com.example.starborn.feature.exploration.ui.components.rememberItemIconPainter(
                        itemId = itemId,
                        fallbackType = detail,
                        fallbackRes = roomPresenceItemIconRes(detail, isEquipment)
                    )
                    Image(
                        painter = itemPainter,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Column(
                verticalArrangement = Arrangement.Center
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = name,
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (quantity > 1) EntityCountPill("x$quantity", accentColor)
                }
            }
        }
    }
}

@Composable
private fun EntityCountPill(label: String, accentColor: Color) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accentColor.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.42f))
    ) {
        Text(
            text = label,
            color = accentColor.copy(alpha = 0.92f),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@DrawableRes
private fun roomPresenceItemIconRes(detail: String?, isEquipment: Boolean): Int {
    return previewItemIconRes(detail ?: if (isEquipment) "weapon" else null)
}

private fun npcDisplayLabel(npc: String): String = npc
    .replace('_', ' ')
    .split(' ')
    .filter { it.isNotBlank() }
    .joinToString(" ") { part ->
        part.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
        }
    }
    .ifBlank { npc }
private fun actionLabelFallback(action: RoomAction): String = when (action) {
    is ContainerAction -> "Search"
    is ToggleAction -> "Toggle"
    is TinkeringAction -> "Tinkering"
    is RestStopAction -> "Rest"
    is TuningPuzzleAction -> "Tune"
    is ShopAction -> "Shop"
    is GenericAction -> action.type.ifBlank { "Action" }.replaceFirstChar { ch ->
        if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
    }
    else -> "Action"
}

@Composable
private fun RoomActionChip(
    label: String,
    accentColor: Color,
    locked: Boolean = false,
    onClick: () -> Unit
) {
    val background = if (locked) Color.White.copy(alpha = 0.05f) else Color.Transparent
    val borderColor = accentColor.copy(alpha = if (locked) 0.2f else 0.8f)
    Surface(
        onClick = onClick,
        enabled = !locked,
        shape = RoundedCornerShape(12.dp),
        color = background,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Text(
            text = label.ifBlank { "Interact" },
            color = if (locked) Color.White.copy(alpha = 0.6f) else Color.White,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun FlavorBlock(
    title: String? = null,
    lines: List<String>
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (!title.isNullOrBlank()) {
            Text(
                text = title,
                color = Color.White.copy(alpha = 0.8f),
                style = MaterialTheme.typography.labelMedium
            )
        }
        lines.forEach { line ->
            Text(
                text = line,
                color = Color.White.copy(alpha = 0.78f),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun RoomFindsBlock(
    items: Map<String, Int>,
    itemFlavor: Map<String, String>,
    itemDisplayName: (String) -> String,
    onCollectItem: (String) -> Unit,
    onCollectAll: () -> Unit,
    accentColor: Color,
    borderColor: Color,
    isDark: Boolean
) {
    if (items.isEmpty()) return
    val entries = items.entries.sortedBy { itemDisplayName(it.key).lowercase(Locale.getDefault()) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Finds",
            color = Color.White.copy(alpha = 0.75f),
            style = MaterialTheme.typography.labelMedium
        )
        val containerShape = RoundedCornerShape(18.dp)
        Surface(
            shape = containerShape,
            color = Color.White.copy(alpha = if (isDark) 0.06f else 0.04f),
            border = BorderStroke(1.dp, borderColor.copy(alpha = if (isDark) 0.35f else 0.22f))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                entries.forEach { (itemId, quantity) ->
                    val name = itemDisplayName(itemId)
                    val flavor = itemFlavor[itemId].orEmpty()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = name,
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                if (quantity > 1) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = accentColor.copy(alpha = 0.2f),
                                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f))
                                    ) {
                                        Text(
                                            text = "x$quantity",
                                            color = accentColor.copy(alpha = 0.9f),
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            if (flavor.isNotBlank()) {
                                Text(
                                    text = flavor,
                                    color = Color.White.copy(alpha = 0.72f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = accentColor.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onCollectItem(itemId) }
                        ) {
                            Text(
                                text = "Pick Up",
                                color = accentColor.copy(alpha = 0.95f),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                if (entries.size > 1) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accentColor.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .align(Alignment.End)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onCollectAll() }
                    ) {
                        Text(
                            text = "Pick Up All",
                            color = accentColor.copy(alpha = 0.95f),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EnemyFlavorBlock(
    entries: List<Pair<String, String>>,
    accentColor: Color,
    onEnemyClick: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        entries.forEach { (enemyId, description) ->
            val displayName = remember(enemyId) {
                enemyId.replace('_', ' ').replaceFirstChar { char ->
                    if (char.isLowerCase()) char.titlecase(Locale.getDefault()) else char.toString()
                }
            }
            val annotated = remember(displayName, description, accentColor) {
                val trimmed = description
                val lowerText = trimmed.lowercase(Locale.getDefault())
                val lowerName = displayName.lowercase(Locale.getDefault())
                val matchIndex = lowerText.indexOf(lowerName)
                buildAnnotatedString {
                    append(trimmed)
                    val startIndex = if (matchIndex >= 0) {
                        matchIndex
                    } else {
                        trimmed.indexOf(' ').takeIf { it > 0 } ?: 0
                    }
                    val endIndex = if (matchIndex >= 0) {
                        (startIndex + lowerName.length).coerceAtMost(trimmed.length)
                    } else {
                        trimmed.indexOf(' ', startIndex + 1).takeIf { it > startIndex } ?: trimmed.length
                    }
                    addStyle(
                        SpanStyle(
                            color = accentColor,
                            fontWeight = FontWeight.Bold,
                            textDecoration = TextDecoration.Underline
                        ),
                        start = startIndex.coerceAtLeast(0),
                        end = endIndex.coerceAtMost(trimmed.length)
                    )
                    addStringAnnotation(
                        tag = ENEMY_FLAVOR_TAG,
                        annotation = enemyId,
                        start = startIndex.coerceAtLeast(0),
                        end = endIndex.coerceAtMost(trimmed.length)
                    )
                }
            }
            ClickableText(
                text = annotated,
                style = MaterialTheme.typography.bodyLarge.copy(color = Color.White.copy(alpha = 0.92f)),
                onClick = { offset ->
                    annotated
                        .getStringAnnotations(ENEMY_FLAVOR_TAG, offset, offset)
                        .firstOrNull()
                        ?.let { onEnemyClick(it.item) }
                }
            )
        }
    }
}

private val EnemyNameplateReserveHeight = 30.dp

@Composable
private fun EnemyPartyStrip(
    visualParties: List<VisualEnemyParty>,
    enemyTiers: Map<String, String>,
    enemyIcons: Map<String, EnemyIconUi>,
    enemyAggression: EnemyAggressionState?,
    accentColor: Color,
    isDark: Boolean,
    hasRoomEntities: Boolean,
    availableStageHeight: Dp,
    reduceMotion: Boolean,
    canShowDiscoveryGlint: Boolean,
    roomId: String?,
    onPartyClick: (String) -> Unit
) {
    if (visualParties.isEmpty()) return

    BoxWithConstraints(modifier = Modifier.widthIn(max = 1200.dp).fillMaxWidth()) {
        val stageWidth = maxWidth
        val soloBossParty = visualParties.singleOrNull()?.takeIf { party ->
            party.enemies.any { enemyPresentationTier(enemyTiers[it]) == EnemyPresentationTier.BOSS }
        }

        val slotAssignments = remember(roomId) { mutableMapOf<String, Int>() }
        val orderedParties = remember(visualParties) {
            visualParties
                .sortedWith(compareBy<VisualEnemyParty> { it.leavingTo != null }.thenBy { it.id })
        }
        val activePartyIds = orderedParties.map { it.id }.toSet()
        slotAssignments.keys.removeAll { it !in activePartyIds }

        val normalizedAssignments = mutableMapOf<String, Int>()
        slotAssignments.entries
            .sortedWith(compareBy<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .forEach { (partyId, slotIndex) ->
                if (slotIndex in ENEMY_PARTY_SLOTS.indices && slotIndex !in normalizedAssignments.values) {
                    normalizedAssignments[partyId] = slotIndex
                }
            }
        slotAssignments.clear()
        slotAssignments.putAll(normalizedAssignments)

        orderedParties.forEach { party ->
            if (slotAssignments.containsKey(party.id)) return@forEach
            val preferredSlot = preferredEnemyPartySlot(party)
                .takeIf { it in ENEMY_PARTY_SLOTS.indices && it !in slotAssignments.values }
            val openSlot = preferredSlot ?: ENEMY_PARTY_SLOTS.indices.firstOrNull { it !in slotAssignments.values }
            if (openSlot != null) {
                slotAssignments[party.id] = openSlot
            }
        }

        val singlePartyCentered = orderedParties.size == 1
        val placements = orderedParties.mapNotNull { party ->
            slotAssignments[party.id]?.let { slotIndex ->
                val slot = if (party == soloBossParty || singlePartyCentered) EnemyPartySlot(0.5f, row = 0)
                    else ENEMY_PARTY_SLOTS[slotIndex]
                Triple(party, slot, slotIndex)
            }
        }

        val rowFactorSums = placements
            .groupBy { it.second.row }
            .values
            .map { rowEntries ->
                rowEntries.sumOf { (party, _, _) ->
                    explorationEnemyClusterWidthFactor(party.enemies.size).toDouble()
                }.toFloat()
            }
        val maxSingleFactor = placements.maxOfOrNull { (party, _, _) ->
            explorationEnemyClusterWidthFactor(party.enemies.size)
        } ?: 1f
        val highestTierPresent = placements.maxOfOrNull { (party, _, _) ->
            party.enemies.maxOfOrNull { enemyPresentationTier(enemyTiers[it]) } ?: EnemyPresentationTier.STANDARD
        } ?: EnemyPresentationTier.STANDARD

        val baseMemberSize = explorationEnemyMemberSizeDp(
            stageWidthDp = stageWidth.value,
            partyCount = placements.size,
            isSoloBoss = false,
            leadTier = highestTierPresent,
            hasRoomEntities = hasRoomEntities,
            availableHeightDp = availableStageHeight.value,
            rowClusterWidthFactorSums = rowFactorSums,
            maxSingleClusterWidthFactor = maxSingleFactor
        ).dp
        val largeBossSize = if (soloBossParty != null) {
            explorationEnemyMemberSizeDp(
                stageWidthDp = stageWidth.value,
                partyCount = 1,
                isSoloBoss = true,
                soloBossMemberCount = soloBossParty.enemies.size,
                leadTier = EnemyPresentationTier.BOSS,
                hasRoomEntities = hasRoomEntities,
                availableHeightDp = availableStageHeight.value
            ).dp
        } else {
            baseMemberSize
        }

        val hasBackRow = placements.any { it.second.row > 0 }
        val laneRise = (baseMemberSize * 0.62f).coerceAtLeast(78.dp)
        val stageHeight = (
            maxOf(
                baseMemberSize + if (hasBackRow) laneRise else 0.dp,
                largeBossSize
            ) + EnemyNameplateReserveHeight + 6.dp
        ).coerceAtMost(availableStageHeight)

        val resolvedOffsetsByPartyId = remember(placements, stageWidth, baseMemberSize, largeBossSize, soloBossParty) {
            val map = mutableMapOf<String, Dp>()
            placements.groupBy { it.second.row }.values.forEach { rowEntries ->
                val widths = rowEntries.map { (party, _, _) ->
                    val memberSz = if (party == soloBossParty) largeBossSize else baseMemberSize
                    explorationEnemyClusterWidthDp(party.enemies.size, memberSz.value, isSoloBoss = party == soloBossParty)
                }
                val centers = rowEntries.map { (_, slot, _) -> slot.centerFraction }
                val offsets = resolveRowHorizontalOffsets(
                    widths = widths,
                    centerFractions = centers,
                    stageWidthDp = stageWidth.value,
                    edgePaddingDp = 4f,
                    minGapDp = 8f
                )
                rowEntries.forEachIndexed { i, (party, _, _) ->
                    map[party.id] = offsets[i].dp
                }
            }
            map
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(stageHeight),
            contentAlignment = Alignment.BottomCenter
        ) {
            val renderPlacements = placements.sortedWith(
                compareBy<Triple<VisualEnemyParty, EnemyPartySlot, Int>> { (party, _, _) ->
                    if (party.enteringFrom != null || party.leavingTo != null) 0 else 1
                }.thenBy { (_, slot, _) -> -slot.row }
                    .thenBy { (_, _, slotIndex) -> slotIndex }
            )
            renderPlacements.forEach { (party, slot, slotIndex) ->
                val isBossCluster = party == soloBossParty
                val memberSize = if (isBossCluster) largeBossSize else baseMemberSize
                val width = explorationEnemyClusterWidthDp(
                    memberCount = party.enemies.size,
                    memberSizeDp = memberSize.value,
                    isSoloBoss = isBossCluster
                ).dp
                val xOffset = resolvedOffsetsByPartyId[party.id] ?: ((stageWidth - width) / 2f).coerceAtLeast(0.dp)
                val yOffset = -laneRise * slot.row
                val offscreenPadding = 72.dp
                fun transitionOffsetX(direction: String?): Float = when (direction) {
                    "east" -> (stageWidth - xOffset + offscreenPadding).value
                    "west" -> -(xOffset + width + offscreenPadding).value
                    else -> 0f
                }
                fun transitionOffsetY(direction: String?): Float = when (direction) {
                    "north" -> -(stageHeight + yOffset + offscreenPadding).value
                    "south" -> (memberSize + EnemyNameplateReserveHeight - yOffset + offscreenPadding).value
                    "east", "west" -> 0f
                    else -> if (slot.row == 0) 36f else -36f
                }
                val transitionDirection = party.leavingTo ?: party.enteringFrom
                val transitionOffsetX = transitionOffsetX(transitionDirection)
                val transitionOffsetY = transitionOffsetY(transitionDirection)
                val transitionZ = if (party.enteringFrom != null || party.leavingTo != null) {
                    0f
                } else {
                    (ENEMY_PARTY_SLOTS.size - slotIndex + (if (slot.row == 0) 14 else 6)).toFloat()
                }
                val partyAggression = enemyAggression?.takeIf { agg ->
                    matchesAggressionParty(party.id, agg.partyId)
                }
                key(roomId, party.id) {
                    EnemyPartyCluster(
                        party = if (isBossCluster) party.copy(enemies = party.enemies.sortedByDescending {
                            enemyPresentationTier(enemyTiers[it]) == EnemyPresentationTier.BOSS
                        }) else party,
                        centerBoss = isBossCluster,
                        enemyTiers = enemyTiers,
                        enemyIcons = enemyIcons,
                        partyAggression = partyAggression,
                        accentColor = accentColor,
                        isDark = isDark,
                        reduceMotion = reduceMotion,
                        canShowDiscoveryGlint = canShowDiscoveryGlint,
                        memberSize = memberSize,
                        overlapFraction = explorationEnemyOverlapFraction(party.enemies.size),
                        transitionDirection = transitionDirection,
                        transitionOffsetX = transitionOffsetX,
                        transitionOffsetY = transitionOffsetY,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset(x = xOffset, y = yOffset)
                            .zIndex(transitionZ)
                            .width(width),
                        onEnemyClick = onPartyClick
                    )
                }
            }
        }
    }
}

private data class EnemyPartySlot(
    val centerFraction: Float,
    val row: Int
)

private val ENEMY_PARTY_SLOTS = listOf(
    EnemyPartySlot(centerFraction = 0.26f, row = 0),
    EnemyPartySlot(centerFraction = 0.74f, row = 0),
    EnemyPartySlot(centerFraction = 0.18f, row = 1),
    EnemyPartySlot(centerFraction = 0.50f, row = 1),
    EnemyPartySlot(centerFraction = 0.82f, row = 1)
)

private fun preferredEnemyPartySlot(party: VisualEnemyParty): Int {
    val staticIndex = party.id.removePrefix("static_").toIntOrNull()
    if (staticIndex != null) return staticIndex
    return abs(party.id.hashCode()) % ENEMY_PARTY_SLOTS.size
}

@Composable
private fun EnemyPresenceStage(
    visualParties: List<VisualEnemyParty>,
    enemyTiers: Map<String, String>,
    enemyIcons: Map<String, EnemyIconUi>,
    enemyAggression: EnemyAggressionState?,
    accentColor: Color,
    isDark: Boolean,
    hasRoomEntities: Boolean,
    availableStageHeight: Dp,
    reduceMotion: Boolean,
    canShowDiscoveryGlint: Boolean,
    roomId: String?,
    onPartyClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.BottomCenter
    ) {
        EnemyPartyStrip(
            visualParties = visualParties,
            enemyTiers = enemyTiers,
            enemyIcons = enemyIcons,
            enemyAggression = enemyAggression,
            accentColor = accentColor,
            isDark = isDark,
            hasRoomEntities = hasRoomEntities,
            availableStageHeight = availableStageHeight,
            reduceMotion = reduceMotion,
            canShowDiscoveryGlint = canShowDiscoveryGlint,
            roomId = roomId,
            onPartyClick = onPartyClick
        )
    }
}

private val EnemyPresenceShadowDrop = 3.dp

@Composable
private fun EnemyPartyCluster(
    party: VisualEnemyParty,
    centerBoss: Boolean = false,
    enemyTiers: Map<String, String>,
    enemyIcons: Map<String, EnemyIconUi>,
    partyAggression: EnemyAggressionState? = null,
    accentColor: Color,
    isDark: Boolean,
    reduceMotion: Boolean = false,
    canShowDiscoveryGlint: Boolean,
    memberSize: Dp,
    overlapFraction: Float,
    transitionDirection: String?,
    transitionOffsetX: Float,
    transitionOffsetY: Float,
    modifier: Modifier = Modifier,
    onEnemyClick: (String) -> Unit
) {
    val density = LocalDensity.current
    val verticalWiggle = transitionDirection == "north" || transitionDirection == "south"
    val transitionActive = party.enteringFrom != null || party.leavingTo != null
    val rawUrgency = partyAggression?.let { agg ->
        val total = agg.totalMs.coerceAtLeast(1L).toFloat()
        (1f - agg.remainingMs.toFloat() / total).coerceIn(0f, 1f)
    } ?: 0f
    val aggressionUrgency by animateFloatAsState(
        targetValue = rawUrgency,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 250, easing = LinearEasing),
        label = "partyAggroUrgency-${party.id}"
    )
    val motionCycle = if (transitionActive || reduceMotion) {
        0f
    } else {
        val motion = rememberInfiniteTransition(label = "hostilesMotion-${party.id}")
        val cycle by motion.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (partyAggression != null) 2_600 else 6_400,
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "hostilesMotionCycle-${party.id}"
        )
        cycle
    }
    val animX = remember(party.id) { androidx.compose.animation.core.Animatable(
        if (party.enteringFrom != null) transitionOffsetX else 0f
    ) }
    val animY = remember(party.id) { androidx.compose.animation.core.Animatable(
        if (party.enteringFrom != null) transitionOffsetY else 0f
    ) }
    val animAlpha = remember(party.id) { androidx.compose.animation.core.Animatable(1f) }

    LaunchedEffect(party.enteringFrom, party.leavingTo, transitionOffsetX, transitionOffsetY, reduceMotion) {
        when {
            party.leavingTo != null -> {
                animAlpha.snapTo(1f)
                if (!reduceMotion) {
                    val wiggleSpeed = 52
                    if (verticalWiggle) {
                        animY.animateTo(-10f, animationSpec = tween(wiggleSpeed, easing = androidx.compose.animation.core.LinearEasing))
                        animY.animateTo(10f, animationSpec = tween(wiggleSpeed, easing = androidx.compose.animation.core.LinearEasing))
                        animY.animateTo(-5f, animationSpec = tween(wiggleSpeed, easing = androidx.compose.animation.core.LinearEasing))
                        animY.animateTo(5f, animationSpec = tween(wiggleSpeed, easing = androidx.compose.animation.core.LinearEasing))
                        animY.animateTo(0f, animationSpec = tween(wiggleSpeed, easing = androidx.compose.animation.core.LinearEasing))
                    } else {
                        animX.animateTo(-10f, animationSpec = tween(wiggleSpeed, easing = androidx.compose.animation.core.LinearEasing))
                        animX.animateTo(10f, animationSpec = tween(wiggleSpeed, easing = androidx.compose.animation.core.LinearEasing))
                        animX.animateTo(-5f, animationSpec = tween(wiggleSpeed, easing = androidx.compose.animation.core.LinearEasing))
                        animX.animateTo(5f, animationSpec = tween(wiggleSpeed, easing = androidx.compose.animation.core.LinearEasing))
                        animX.animateTo(0f, animationSpec = tween(wiggleSpeed, easing = androidx.compose.animation.core.LinearEasing))
                    }
                }
                coroutineScope {
                    launch {
                        animX.animateTo(transitionOffsetX, animationSpec = tween(if (reduceMotion) 260 else 520, easing = androidx.compose.animation.core.FastOutLinearInEasing))
                    }
                    launch {
                        animY.animateTo(transitionOffsetY, animationSpec = tween(if (reduceMotion) 260 else 520, easing = androidx.compose.animation.core.FastOutLinearInEasing))
                    }
                    launch {
                        animAlpha.animateTo(0f, animationSpec = tween(if (reduceMotion) 220 else 420, delayMillis = if (reduceMotion) 0 else 80, easing = androidx.compose.animation.core.FastOutLinearInEasing))
                    }
                }
            }
            party.enteringFrom != null -> {
                animAlpha.snapTo(1f)
                animX.snapTo(transitionOffsetX)
                animY.snapTo(transitionOffsetY)
                coroutineScope {
                    launch {
                        animX.animateTo(0f, animationSpec = tween(if (reduceMotion) 240 else 460, easing = androidx.compose.animation.core.LinearOutSlowInEasing))
                    }
                    launch {
                        animY.animateTo(0f, animationSpec = tween(if (reduceMotion) 240 else 460, easing = androidx.compose.animation.core.LinearOutSlowInEasing))
                    }
                }
            }
            else -> {
                animAlpha.snapTo(1f)
                animX.snapTo(0f)
                animY.snapTo(0f)
            }
        }
    }

    val aggroSwell = if (reduceMotion) 1f else 1f + aggressionUrgency * 0.08f
    val clusterAggressivePulse = if ((party.isAggressive || aggressionUrgency > 0f) && !transitionActive && !reduceMotion) {
        val pulseTransition = rememberInfiniteTransition(label = "clusterAggroPulse-${party.id}")
        val pulse by pulseTransition.animateFloat(
            initialValue = 0.52f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (aggressionUrgency > 0.6f) 340 else 720,
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "clusterAggroPulseAlpha-${party.id}"
        )
        pulse
    } else {
        1f
    }

    Box(
        modifier = modifier
            .height(memberSize + EnemyNameplateReserveHeight)
            .graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 1f)
                translationX = animX.value * density.density
                translationY = animY.value * density.density
                scaleX = aggroSwell
                scaleY = aggroSwell
                alpha = animAlpha.value
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        val memberCount = party.enemies.size
        val spreadFactor = (1f - overlapFraction).coerceIn(0.42f, 0.72f)
        party.enemies.forEachIndexed { index, enemyId ->
            val step = (index + 1) / 2
            val isLeft = index % 2 == 1
            val offsetX = when {
                centerBoss && index == 0 -> 0.dp
                centerBoss -> memberSize * (if (isLeft) 0.36f else -0.36f) * step
                memberCount == 2 -> memberSize * (if (index == 0) -0.20f else 0.24f)
                index == 0 -> 0.dp
                else -> memberSize * (if (isLeft) -0.34f else 0.34f) * (spreadFactor / 0.64f) * step
            }
            val offsetY = when {
                centerBoss || index == 0 -> 0.dp
                memberCount == 2 -> (-10).dp
                else -> (-12).dp * step
            }
            val scale = when {
                centerBoss || index == 0 -> 1f
                memberCount == 2 -> 0.86f
                else -> (1f - 0.12f * step).coerceAtLeast(0.76f)
            }

            EnemyPartyStandee(
                enemyId = enemyId,
                instanceKey = "${party.id}-$enemyId-$index",
                tier = enemyPresentationTier(enemyTiers[enemyId]),
                motionCycle = motionCycle,
                accentColor = accentColor,
                isDark = isDark,
                reduceMotion = reduceMotion,
                canShowDiscoveryGlint = canShowDiscoveryGlint,
                transitionActive = transitionActive,
                icon = enemyIcons[enemyId],
                size = if (centerBoss && index > 0) memberSize * 0.52f else memberSize,
                isAggressive = party.isAggressive,
                aggressionUrgency = if (index == 0) aggressionUrgency else 0f,
                aggressivePulse = clusterAggressivePulse,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(if (centerBoss) index.toFloat() else (party.enemies.size - index).toFloat())
                    .offset(x = offsetX, y = offsetY - EnemyNameplateReserveHeight + 2.dp)
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(0.5f, 1f)
                        scaleX = scale
                        scaleY = scale
                    },
                onClick = { onEnemyClick(enemyId) }
            )
        }

        val leaderId = party.enemies.maxByOrNull { enemyPresentationTier(enemyTiers[it]).ordinal }
        if (!transitionActive && leaderId != null) {
            val leaderName = enemyIcons[leaderId]?.displayName?.takeIf { it.isNotBlank() }
                ?: enemyDisplayLabel(leaderId)
            EnemyClusterNameplate(
                displayName = leaderName,
                tier = enemyPresentationTier(enemyTiers[leaderId]),
                groupCount = enemyGroupCountLabel(party.enemies),
                isAggressive = party.isAggressive,
                remainingAggressionMs = partyAggression?.remainingMs,
                aggressionUrgency = aggressionUrgency,
                aggressivePulse = clusterAggressivePulse,
                accentColor = accentColor,
                onClick = { onEnemyClick(leaderId) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(party.enemies.size + 4f)
            )
        }
    }
}

@Composable
private fun EnemyClusterNameplate(
    displayName: String,
    tier: EnemyPresentationTier,
    groupCount: String?,
    isAggressive: Boolean,
    remainingAggressionMs: Long?,
    aggressionUrgency: Float,
    aggressivePulse: Float,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val aggroActive = remainingAggressionMs != null || aggressionUrgency > 0f
    val aggroColor = lerpColor(Color(0xFFF59E0B), Color(0xFFFF5757), aggressionUrgency)
    val lineAccent = when {
        aggroActive -> aggroColor.copy(alpha = (0.72f + 0.28f * aggressivePulse).coerceIn(0f, 1f))
        isAggressive -> Color(0xFFFF6B6B).copy(alpha = (0.62f + 0.38f * aggressivePulse).coerceIn(0f, 1f))
        tier == EnemyPresentationTier.BOSS -> BossGold.copy(alpha = 0.92f)
        tier == EnemyPresentationTier.ELITE -> EliteAmber.copy(alpha = 0.88f)
        else -> accentColor.copy(alpha = 0.62f)
    }
    val plateColor = when {
        aggroActive -> Color(0xEB260A0F)
        isAggressive -> Color(0xE81E0B10)
        tier == EnemyPresentationTier.BOSS -> Color(0xEB1C1408)
        else -> Color(0xE6080E16)
    }

    Surface(
        modifier = modifier
            .widthIn(max = 228.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = plateColor,
        border = BorderStroke(
            width = if (tier == EnemyPresentationTier.BOSS || aggroActive) 1.25.dp else 1.dp,
            color = lineAccent
        ),
        shadowElevation = 5.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (tier == EnemyPresentationTier.BOSS || tier == EnemyPresentationTier.ELITE) {
                val isBoss = tier == EnemyPresentationTier.BOSS
                val chipColor = if (isBoss) BossGold else EliteAmber
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(chipColor.copy(alpha = 0.22f))
                        .border(0.75.dp, chipColor.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                        .semantics { contentDescription = if (isBoss) "Boss enemy" else "Elite enemy" }
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = if (isBoss) "BOSS" else "ELITE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.45.sp
                        ),
                        color = if (isBoss) Color(0xFFFFE599) else Color(0xFFFCD34D)
                    )
                }
            }
            if (isAggressive && remainingAggressionMs == null) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEF4444).copy(alpha = aggressivePulse))
                )
            }
            Text(
                text = displayName,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = if (tier == EnemyPresentationTier.BOSS) FontWeight.Bold else FontWeight.SemiBold,
                    letterSpacing = 0.3.sp
                ),
                color = if (tier == EnemyPresentationTier.BOSS) Color(0xFFFFF3CC) else Color(0xFFF4F8FC)
            )
            if (groupCount != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .padding(horizontal = 5.dp, vertical = 0.5.dp)
                ) {
                    Text(
                        text = groupCount,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = Color(0xFFFFD8C4)
                    )
                }
            }
            if (remainingAggressionMs != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFFDC2626).copy(alpha = (0.78f + 0.22f * aggressivePulse).coerceIn(0f, 1f)))
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = aggressionCountdownLabel(remainingAggressionMs),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.3.sp
                        ),
                        color = Color.White
                    )
                }
            } else {
                Text(
                    text = "⚔",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = lineAccent.copy(alpha = 0.92f)
                )
            }
        }
    }
}

@Composable
private fun EnemyPartyStandee(
    enemyId: String,
    instanceKey: String,
    tier: EnemyPresentationTier,
    motionCycle: Float,
    accentColor: Color,
    isDark: Boolean,
    reduceMotion: Boolean = false,
    canShowDiscoveryGlint: Boolean,
    transitionActive: Boolean,
    icon: EnemyIconUi?,
    size: Dp,
    isAggressive: Boolean = false,
    aggressionUrgency: Float = 0f,
    aggressivePulse: Float = 1f,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember(instanceKey) { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 90, easing = FastOutSlowInEasing),
        label = "standeePress-$instanceKey"
    )
    val displayName = icon?.displayName?.takeIf { it.isNotBlank() } ?: enemyDisplayLabel(enemyId)

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 1f)
                scaleX = pressScale
                scaleY = pressScale
            }
            .maestroTag("engage-$enemyId")
            .semantics { contentDescription = "Engage $displayName" }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        EnemyPartyLeaderIcon(
            enemyId = enemyId,
            instanceKey = instanceKey,
            tier = tier,
            motionCycle = motionCycle,
            accentColor = if (isAggressive || aggressionUrgency > 0f) Color(0xFFFF3B30) else accentColor,
            isDark = isDark,
            reduceMotion = reduceMotion,
            canShowDiscoveryGlint = canShowDiscoveryGlint,
            transitionActive = transitionActive,
            icon = icon,
            iconSize = size,
            isAggressive = isAggressive,
            aggressionUrgency = aggressionUrgency,
            aggressionPulse = aggressivePulse
        )
    }
}

@Composable
private fun EnemyPartyLeaderIcon(
    enemyId: String,
    instanceKey: String,
    tier: EnemyPresentationTier,
    motionCycle: Float,
    accentColor: Color,
    isDark: Boolean,
    reduceMotion: Boolean = false,
    canShowDiscoveryGlint: Boolean,
    transitionActive: Boolean,
    icon: EnemyIconUi?,
    iconSize: Dp = 80.dp,
    isAggressive: Boolean = false,
    aggressionUrgency: Float = 0f,
    aggressionPulse: Float = 1f
) {
    val iconPath = icon?.spritePath ?: remember(enemyId) { "images/enemies/${enemyId}_combat.png" }
    val density = LocalDensity.current
    val phaseOffset = remember(instanceKey) {
        (abs(instanceKey.lowercase(Locale.getDefault()).hashCode()) % 1000) / 1000f
    }
    val t = (motionCycle + phaseOffset) % 1f
    val wave = if (transitionActive || reduceMotion) 0f else kotlin.math.sin(t * Math.PI * 2.0).toFloat()
    val bobAmplitude = when {
        aggressionUrgency > 0f -> 2.4.dp
        isDark -> 1.0.dp
        else -> 1.8.dp
    }
    val bobPx = with(density) { bobAmplitude.toPx() } * wave
    val breatheScale = 1f + (if (isDark) 0.01f else 0.016f) * wave
    val spriteScale = explorationEnemySpriteScale(tier)
    val shadowRingColor = when {
        aggressionUrgency > 0f -> lerpColor(Color(0xFFF59E0B), Color(0xFFEF4444), aggressionUrgency)
            .copy(alpha = (0.45f + 0.50f * aggressionUrgency) * aggressionPulse)
        isAggressive -> Color(0xFFEF4444).copy(alpha = 0.50f * aggressionPulse)
        tier == EnemyPresentationTier.BOSS -> BossGold.copy(alpha = 0.50f)
        else -> null
    }
    Box(
        modifier = Modifier.size(iconSize),
        contentAlignment = Alignment.BottomCenter
    ) {
        if (!transitionActive) {
            EnemyPresenceShadow(
                isDark = isDark,
                threatRingColor = shadowRingColor,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = EnemyPresenceShadowDrop)
                    .width(iconSize * 0.78f)
                    .height(maxOf(16.dp, iconSize * 0.15f))
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 3.dp, end = 3.dp, top = 4.dp, bottom = 3.dp)
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 1f)
                    translationY = bobPx
                    scaleX = breatheScale * spriteScale
                    scaleY = breatheScale * spriteScale
                },
            contentAlignment = Alignment.BottomCenter
        ) {
            val iconModifier = Modifier.fillMaxSize()
            val discoveryReady = canShowDiscoveryGlint && !transitionActive
            val composite = icon?.composite
            if (composite != null) {
                CompositeEnemyIcon(
                    composite = composite,
                    instanceKey = instanceKey,
                    discoveryReady = discoveryReady,
                    reduceMotion = reduceMotion,
                    modifier = iconModifier
                )
            } else {
                val painter = rememberCachedAssetPainterOrNull(iconPath, async = transitionActive)
                if (painter != null) {
                    Image(
                        painter = painter,
                        contentDescription = enemyId,
                        modifier = iconModifier.enemyDiscoveryGlint(instanceKey, discoveryReady, reduceMotion),
                        alignment = Alignment.BottomCenter,
                        contentScale = ContentScale.Fit
                    )
                }
            }
        }
    }
}

@Composable
private fun EnemyPresenceShadow(
    isDark: Boolean,
    threatRingColor: Color? = null,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        drawOval(
            color = Color.Black.copy(alpha = if (isDark) 0.34f else 0.24f),
            topLeft = Offset.Zero,
            size = size
        )
        drawOval(
            color = Color.Black.copy(alpha = if (isDark) 0.68f else 0.54f),
            topLeft = Offset(size.width * 0.10f, size.height * 0.16f),
            size = Size(size.width * 0.80f, size.height * 0.64f)
        )
        if (threatRingColor != null) {
            drawOval(
                color = threatRingColor.copy(alpha = (threatRingColor.alpha * 0.35f).coerceIn(0f, 1f)),
                topLeft = Offset(size.width * 0.01f, size.height * 0.02f),
                size = Size(size.width * 0.98f, size.height * 0.96f),
                style = Stroke(width = size.height * 0.24f)
            )
            drawOval(
                color = threatRingColor,
                topLeft = Offset(size.width * 0.03f, size.height * 0.06f),
                size = Size(size.width * 0.94f, size.height * 0.88f),
                style = Stroke(width = size.height * 0.13f)
            )
        }
    }
}

private fun enemyDisplayLabel(enemyId: String): String = enemyId
    .replace('_', ' ')
    .replace('-', ' ')
    .split(' ')
    .filter { it.isNotBlank() }
    .joinToString(" ") { part ->
        part.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
        }
    }
    .ifBlank { enemyId }

@Composable
private fun CompositeEnemyIcon(
    composite: EnemyCompositeIconUi,
    instanceKey: String,
    discoveryReady: Boolean,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val parts = remember(composite) { composite.parts.sortedBy { it.z } }
    if (parts.isEmpty()) return
    val painters = parts.map { part -> rememberCachedAssetPainterOrNull(part.spritePath) }
    BoxWithConstraints(
        modifier = modifier.enemyDiscoveryGlint(instanceKey, discoveryReady && painters.all { it != null }, reduceMotion),
        contentAlignment = Alignment.Center
    ) {
        val paddingFactor = 0.08f
        val groupOffsetX = composite.groupOffsetX
        val groupOffsetY = composite.groupOffsetY
        val minX = parts.minOf { part ->
            (part.offsetX + groupOffsetX) - part.widthScale / 2f
        }
        val maxX = parts.maxOf { part ->
            (part.offsetX + groupOffsetX) + part.widthScale / 2f
        }
        val minY = parts.minOf { part ->
            (part.offsetY + groupOffsetY) - part.heightScale / 2f
        }
        val maxY = parts.maxOf { part ->
            (part.offsetY + groupOffsetY) + part.heightScale / 2f
        }
        val spanX = (maxX - minX).coerceAtLeast(0.1f)
        val spanY = (maxY - minY).coerceAtLeast(0.1f)
        val baseSize = minOf(
            maxWidth / (spanX * (1f + paddingFactor)),
            maxHeight / (spanY * (1f + paddingFactor))
        )
        val centerX = (minX + maxX) / 2f
        val centerY = (minY + maxY) / 2f
        val bottomShiftY = ((maxHeight - baseSize * spanY) / 2f).coerceAtLeast(0.dp)
        parts.zip(painters).forEach { (part, painter) ->
            if (painter == null) return@forEach
            val partWidth = baseSize * part.widthScale
            val partHeight = baseSize * part.heightScale
            val offsetX = baseSize * (part.offsetX + groupOffsetX - centerX)
            val offsetY = baseSize * (part.offsetY + groupOffsetY - centerY) + bottomShiftY
            Image(
                painter = painter,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(width = partWidth, height = partHeight)
                    .offset(x = offsetX, y = offsetY)
                    .zIndex(part.z)
            )
        }
    }
}



@Composable
private fun QuestSummaryCard(
    trackedQuest: QuestSummaryUi?,
    activeQuests: List<QuestSummaryUi>,
    completedQuests: List<QuestSummaryUi>,
    failedQuests: Set<String>,
    questLog: List<QuestLogEntryUi>
) {
    SectionCard(title = "Quest Log") {
        trackedQuest?.let { quest ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = quest.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Text(
                    text = "Stage ${quest.stageIndex + 1} of ${quest.totalStages}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.7f)
                )
                if (!quest.stageDescription.isNullOrBlank()) {
                    Text(
                        text = quest.stageDescription.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.75f)
                    )
                }
                quest.objectives.take(3).forEach { objective ->
                    Text(objective, color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodySmall)
                }
                val remainingObjectives = quest.objectives.size - 3
                if (remainingObjectives > 0) {
                    Text("+$remainingObjectives more objectives", color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.bodySmall)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (questLog.isNotEmpty()) {
            Text("Recent Progress", color = Color.White.copy(alpha = 0.8f), fontWeight = FontWeight.Medium)
            questLog.take(3).forEach { entry ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(bottom = 6.dp)) {
                    Text(entry.message, color = Color.White, style = MaterialTheme.typography.bodySmall)
                    entry.stageTitle?.let { stageTitle ->
                        Text(stageTitle, color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        val otherActive = activeQuests.filter { it.id != trackedQuest?.id }
        if (otherActive.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text("Active Quests", color = Color.White.copy(alpha = 0.8f), fontWeight = FontWeight.Medium)
            otherActive.take(3).forEach { quest ->
                Text("• ${quest.title}", color = Color.White, style = MaterialTheme.typography.bodySmall)
            }
            if (otherActive.size > 3) {
                Text("+${otherActive.size - 3} more", color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.labelSmall)
            }
        }

        if (failedQuests.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text("Failed", color = MaterialTheme.colorScheme.error.copy(alpha = 0.85f), fontWeight = FontWeight.Medium)
            failedQuests.take(2).forEach { questId ->
                Text("• $questId", color = MaterialTheme.colorScheme.error.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
            }
            if (failedQuests.size > 2) {
                Text("+${failedQuests.size - 2} more", color = MaterialTheme.colorScheme.error.copy(alpha = 0.6f), style = MaterialTheme.typography.labelSmall)
            }
        }

        if (completedQuests.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text("Completed", color = Color.White.copy(alpha = 0.8f), fontWeight = FontWeight.Medium)
            completedQuests.take(3).forEach { quest ->
                Text("• ${quest.title}", color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.bodySmall)
            }
            if (completedQuests.size > 3) {
                Text("+${completedQuests.size - 3} more", color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

private fun formatRewardMessage(reward: EventReward): String {
    val parts = mutableListOf<String>()
    reward.xp?.takeIf { it > 0 }?.let { parts += "$it XP" }
    reward.ap?.takeIf { it > 0 }?.let { parts += "$it AP" }
    reward.credits?.takeIf { it > 0 }?.let { parts += "$it credits" }
    reward.items.filter { it.itemId.isNotBlank() }.forEach { item ->
        val qty = item.quantity ?: 1
        parts += "$qty x ${item.itemId}"
    }
    return if (parts.isEmpty()) "Reward collected" else "Reward: ${parts.joinToString(", ")}"
}

private fun formatRoomStateMessage(stateKey: String, value: Boolean): String {
    val label = stateKey.replace('_', ' ').replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
    val stateText = if (value) "enabled" else "disabled"
    return "$label $stateText"
}

private fun formatItemUseResult(result: ItemUseResult): String = when (result) {
    is ItemUseResult.Restore -> {
        val segments = buildList {
            if (result.hp > 0) add("${result.hp} HP")
        }
        "Restored ${segments.joinToString(" & ").ifBlank { "item" }}"
    }
    is ItemUseResult.Damage -> "${result.item.name} dealt ${result.amount} damage"
    is ItemUseResult.Buff -> "Buffs applied: ${result.buffs.joinToString { "${it.stat}+${it.value}" }}"
    is ItemUseResult.LearnSchematic -> "Learned schematic ${result.schematicId}"
    is ItemUseResult.None -> "Used ${result.item.name}"
}


@Composable
private fun MilestoneHistoryCard(
    history: List<MilestoneEvent>
) {
    SectionCard(title = "Recent Milestones") {
        history.forEachIndexed { index, event ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(bottom = if (index != history.lastIndex) 8.dp else 0.dp)) {
                Text(
                    text = event.title.ifBlank { "Milestone ${event.id}" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White
                )
                Text(
                    text = event.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.75f)
                )
            }
            if (index != history.lastIndex) {
                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
            }
        }
    }
}

@Composable
private fun MilestoneGalleryOverlay(
    history: List<MilestoneEvent>,
    currentRoom: Room?,
    onClose: () -> Unit
) {
    val ordered = remember(history) { history.sortedByDescending { it.timestamp } }
    val total = ordered.size

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose
            )
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            color = Color.Transparent,
            shape = RoundedCornerShape(22.dp),
            shadowElevation = 20.dp,
            border = BorderStroke(1.2.dp, com.example.starborn.ui.components.StarbornDialogTokens.Gold.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                com.example.starborn.ui.components.StarbornDialogTokens.MidnightTop.copy(alpha = 0.97f),
                                com.example.starborn.ui.components.StarbornDialogTokens.MidnightBottom.copy(alpha = 0.99f)
                            )
                        )
                    )
            ) {
                com.example.starborn.ui.components.StarbornDialogHairline(
                    tone = com.example.starborn.ui.components.StarbornDialogTone.GOLD
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "CAMPAIGN TIMELINE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.5.sp
                                ),
                                color = com.example.starborn.ui.components.StarbornDialogTokens.Gold
                            )
                            Text(
                                text = "Milestone Gallery",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp
                                ),
                                color = com.example.starborn.ui.components.StarbornDialogTokens.Cream
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = com.example.starborn.ui.components.StarbornDialogTokens.Gold.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, com.example.starborn.ui.components.StarbornDialogTokens.Gold.copy(alpha = 0.52f))
                        ) {
                            Text(
                                text = if (total == 0) "0 logged" else "$total logged",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = com.example.starborn.ui.components.StarbornDialogTokens.Gold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (ordered.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.04f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No milestones recorded yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = com.example.starborn.ui.components.StarbornDialogTokens.Muted,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 440.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(ordered) { event ->
                                MilestoneTimelineRow(event)
                            }
                        }
                    }

                    com.example.starborn.ui.components.StarbornDialogGhostButton(
                        label = "Close",
                        onClick = onClose,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF061018).copy(alpha = 0.58f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.05f),
                            Color.Transparent
                        )
                    )
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                title.uppercase(Locale.getDefault()),
                color = Color.White.copy(alpha = 0.82f),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            content()
        }
    }
}

@Composable
private fun DarkRoomAtmosphereOverlay(
    darkness: Float,
    modifier: Modifier = Modifier
) {
    val clampedDarkness = darkness.coerceIn(0f, 1f)
    val scanlineSpacing = with(LocalDensity.current) { 7.dp.toPx() }
    val scanlineStroke = with(LocalDensity.current) { 1.dp.toPx() }

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val longestSide = max(width, height)
        val shortestSide = min(width, height)
        val center = Offset(width * 0.5f, height * 0.42f)

        drawRect(
            color = Color(0xFF02050A).copy(alpha = 0.62f * clampedDarkness)
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0xFF02050A).copy(alpha = 0.80f * clampedDarkness)
                ),
                center = center,
                radius = longestSide * 0.74f
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF3C6A88).copy(alpha = 0.10f * clampedDarkness),
                    Color.Transparent
                ),
                center = Offset(width * 0.52f, height * 0.34f),
                radius = shortestSide * 0.52f
            ),
            radius = shortestSide * 0.52f,
            center = Offset(width * 0.52f, height * 0.34f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFA44A).copy(alpha = 0.08f * clampedDarkness),
                    Color.Transparent
                ),
                center = Offset(width * 0.58f, height * 0.38f),
                radius = shortestSide * 0.28f
            ),
            radius = shortestSide * 0.28f,
            center = Offset(width * 0.58f, height * 0.38f)
        )

        var y = 0f
        while (y < height) {
            drawLine(
                color = Color.White.copy(alpha = 0.025f * clampedDarkness),
                start = Offset(0f, y),
                end = Offset(width, y),
                strokeWidth = scanlineStroke
            )
            y += scanlineSpacing
        }
    }
}

@Composable
fun TutorialBanner(
    prompt: com.example.starborn.domain.tutorial.TutorialEntry,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onPrimaryAction: (() -> Unit)? = null
) {
    val resolvedTitle = prompt.formattedTitle()
    val eyebrow = if (resolvedTitle.equals("Tutorial", ignoreCase = true)) null else "TUTORIAL"
    PromptBanner(
        title = resolvedTitle,
        eyebrow = eyebrow,
        message = prompt.message,
        accentColor = Color(0xFF7BE8FF),
        actionLabel = prompt.metadata["action_label"] ?: "Continue",
        onAction = onPrimaryAction ?: onDismiss,
        modifier = modifier,
        tapToDismiss = onPrimaryAction == null,
        secondaryActionLabel = if (onPrimaryAction != null) prompt.metadata["dismiss_label"] ?: "Later" else null,
        onSecondaryAction = onDismiss,
        primaryTag = if (onPrimaryAction == null) "prompt-continue" else "tutorial-action"
    )
}

@Composable
fun MilestoneBanner(
    prompt: com.example.starborn.domain.milestone.MilestoneEvent,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    PromptBanner(
        title = "Milestone",
        message = prompt.message,
        accentColor = Color(0xFFFFD27F),
        actionLabel = "Dismiss",
        onAction = onDismiss,
        modifier = modifier,
        showTitle = false,
        tapToDismiss = true
    )
}

private fun itemCategoryAccentColor(category: String?): Color {
    val norm = category?.lowercase(Locale.getDefault())?.trim().orEmpty()
    return when {
        norm.contains("schematic") -> Color(0xFF7BE8FF)
        norm.contains("key") || norm.contains("relic") || norm.contains("core") || norm.contains("quest") || norm.contains("currency") || norm.contains("credit") -> Color(0xFFFFD54F) // Golden Amber
        norm.contains("weapon") || norm.contains("gun") || norm.contains("sword") || norm.contains("armor") || norm.contains("gear") || norm.contains("accessory") -> Color(0xFF7BE8FF) // Cyber Cyan
        norm.contains("consumable") || norm.contains("food") || norm.contains("ration") || norm.contains("heal") || norm.contains("stim") || norm.contains("firstaid") -> Color(0xFF81C784) // Medical Jade
        norm.contains("void") || norm.contains("erosion") || norm.contains("anomaly") -> Color(0xFFCE93D8) // Void Violet
        norm.contains("material") || norm.contains("ingredient") || norm.contains("scrap") || norm.contains("ore") || norm.contains("fish") -> Color(0xFFB0BEC5) // Industrial Steel Slate
        else -> Color(0xFFA5D6A7)
    }
}

@Composable
fun ItemGrantedBanner(
    prompt: com.example.starborn.domain.prompt.ItemGrantedPrompt,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accentColor = remember(prompt.category, prompt.itemId) { itemCategoryAccentColor(prompt.category) }
    val shape = RoundedCornerShape(20.dp)
    val category = prompt.category
        ?.replace('_', ' ')
        ?.replace('-', ' ')
        ?.trim()
        ?.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
        ?.takeIf { it.isNotBlank() }
        ?: "Item"
    val itemLabel = if (prompt.quantity > 1) "${prompt.itemName} ×${prompt.quantity}" else prompt.itemName
    val hasSequence = prompt.sequenceTotal > 1 && !prompt.sequenceId.isNullOrBlank()
    val iconPainter = rememberItemIconPainter(prompt.itemId, fallbackType = prompt.category)

    Surface(
        onClick = onDismiss,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .widthIn(min = 300.dp, max = 560.dp)
            .maestroTag("item-granted-continue")
            .semantics {
                contentDescription = prompt.acquisitionDescription
            },
        color = Color.Transparent,
        contentColor = com.example.starborn.ui.components.StarbornDialogTokens.Cream,
        shape = shape,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.44f)),
        shadowElevation = 16.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            com.example.starborn.ui.components.StarbornDialogTokens.MidnightTop.copy(alpha = 0.97f),
                            com.example.starborn.ui.components.StarbornDialogTokens.MidnightBottom.copy(alpha = 0.99f)
                        )
                    )
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, accentColor, Color.Transparent)
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    com.example.starborn.ui.components.StarbornDialogBadge(
                        label = prompt.announcementHeading,
                        color = accentColor
                    )
                    if (hasSequence) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.07f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                        ) {
                            Text(
                                text = "${prompt.sequenceIndex} / ${prompt.sequenceTotal}",
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = com.example.starborn.ui.components.StarbornDialogTokens.Muted
                            )
                        }
                    } else {
                        Text(
                            text = "TAP TO CONTINUE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                letterSpacing = 1.sp
                            ),
                            color = com.example.starborn.ui.components.StarbornDialogTokens.Muted.copy(alpha = 0.76f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(56.dp),
                        color = accentColor.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.38f))
                    ) {
                        if (prompt.category == "arcade_schematic") {
                            Icon(Icons.Default.VideogameAsset, null, Modifier.padding(10.dp), tint = accentColor)
                        } else {
                            Image(
                                painter = iconPainter,
                                contentDescription = null,
                                modifier = Modifier.padding(10.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = itemLabel,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp
                            ),
                            color = com.example.starborn.ui.components.StarbornDialogTokens.Cream
                        )
                        Text(
                            text = category.uppercase(Locale.getDefault()),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp
                            ),
                            color = accentColor.copy(alpha = 0.90f)
                        )
                        prompt.description?.takeIf { it.isNotBlank() }?.let { description ->
                            Text(
                                text = description,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 16.sp,
                                    lineHeight = 22.sp
                                ),
                                color = com.example.starborn.ui.components.StarbornDialogTokens.BodyText.copy(alpha = 0.88f),
                                maxLines = if (prompt.category == "arcade_schematic") Int.MAX_VALUE else 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ItemBatchGrantedBanner(
    summary: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    PromptBanner(
        title = "Items Obtained",
        message = "Acquired $summary",
        accentColor = com.example.starborn.ui.components.StarbornDialogTokens.Sky,
        actionLabel = "Dismiss",
        onAction = onDismiss,
        modifier = modifier,
        showTitle = false,
        tapToDismiss = true
    )
}

@Composable
private fun PromptBanner(
    title: String,
    message: String,
    accentColor: Color,
    backgroundColor: Color = com.example.starborn.ui.components.StarbornDialogTokens.MidnightTop,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    showTitle: Boolean = true,
    tapToDismiss: Boolean = false,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    primaryTag: String = "prompt-continue"
) {
    val shape = RoundedCornerShape(if (showTitle) 22.dp else 18.dp)
    val badgeLabel = (eyebrow ?: title).uppercase(Locale.getDefault())
    val badgeIcon = remember(badgeLabel) {
        when {
            badgeLabel.contains("TUTORIAL") -> Icons.Outlined.School
            badgeLabel.contains("QUEST") -> Icons.Filled.Flag
            badgeLabel.contains("MILESTONE") -> Icons.Filled.EmojiEvents
            else -> Icons.Rounded.AutoAwesome
        }
    }
    val ctaTone = remember(accentColor, badgeLabel) {
        if (badgeLabel.contains("MILESTONE") || accentColor == Color(0xFFFFD27F)) {
            com.example.starborn.ui.components.StarbornDialogTone.GOLD
        } else {
            com.example.starborn.ui.components.StarbornDialogTone.SKY
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (showTitle) 10.dp else 16.dp)
            .widthIn(min = if (showTitle) 300.dp else 260.dp, max = if (showTitle) 620.dp else 520.dp),
        color = Color.Transparent,
        shape = shape,
        shadowElevation = 14.dp
    ) {
        Column(
            modifier = Modifier
                .clip(shape)
                .clickable(
                    enabled = tapToDismiss,
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = onAction
                )
                .background(
                    Brush.verticalGradient(
                        listOf(
                            backgroundColor.copy(alpha = 0.96f),
                            com.example.starborn.ui.components.StarbornDialogTokens.MidnightBottom.copy(alpha = 0.98f)
                        )
                    )
                )
                .border(1.dp, accentColor.copy(alpha = if (showTitle) 0.42f else 0.38f), shape)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, accentColor, Color.Transparent)
                        )
                    )
            )
            if (showTitle) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (eyebrow != null) 38.dp else 34.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(accentColor.copy(alpha = 0.14f))
                                .border(1.dp, accentColor.copy(alpha = 0.38f), RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = badgeIcon,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        if (eyebrow != null) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = badgeLabel,
                                        color = accentColor,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            letterSpacing = 1.4.sp
                                        )
                                    )
                                    Spacer(
                                        modifier = Modifier
                                            .height(1.dp)
                                            .weight(1f)
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(accentColor.copy(alpha = 0.30f), Color.Transparent)
                                                )
                                            )
                                    )
                                }
                                Text(
                                    text = title,
                                    color = com.example.starborn.ui.components.StarbornDialogTokens.Cream,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                        lineHeight = 22.sp
                                    )
                                )
                            }
                        } else {
                            com.example.starborn.ui.components.StarbornDialogBadge(
                                label = badgeLabel,
                                color = accentColor
                            )
                            Spacer(
                                modifier = Modifier
                                    .height(1.dp)
                                    .weight(1f)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(accentColor.copy(alpha = 0.30f), Color.Transparent)
                                        )
                                    )
                            )
                        }
                    }
                    Text(
                        text = message,
                        color = com.example.starborn.ui.components.StarbornDialogTokens.BodyText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 17.5.sp,
                            lineHeight = 25.sp
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (secondaryActionLabel != null && onSecondaryAction != null) {
                            com.example.starborn.ui.components.StarbornDialogGhostButton(
                                label = secondaryActionLabel,
                                onClick = onSecondaryAction,
                                modifier = Modifier.maestroTag("tutorial-dismiss")
                            )
                        }
                        com.example.starborn.ui.components.StarbornDialogPrimaryButton(
                            label = actionLabel,
                            onClick = onAction,
                            tone = ctaTone,
                            fillWidth = false,
                            modifier = Modifier.maestroTag(primaryTag)
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accentColor.copy(alpha = 0.14f))
                            .border(1.dp, accentColor.copy(alpha = 0.42f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = badgeIcon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = message,
                        color = com.example.starborn.ui.components.StarbornDialogTokens.Cream,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.5.sp,
                            lineHeight = 23.sp
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onAction, modifier = Modifier.maestroTag(primaryTag)) {
                        Text(
                            text = actionLabel.uppercase(Locale.getDefault()),
                            color = accentColor,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                letterSpacing = 0.8.sp
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun InspectionOverlay(
    prompt: NarrationPrompt,
    theme: Theme?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    illustration: (@Composable () -> Unit)? = null
) {
    Box(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.56f))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = {
                    if (prompt.tapToDismiss) onDismiss()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        NarrationCard(
            prompt = prompt,
            illustration = illustration,
            theme = theme,
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 32.dp)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = {
                        if (prompt.tapToDismiss) onDismiss()
                    }
                ),
            onDismiss = onDismiss
        )
    }
}

@Composable
fun NarrationCard(
    prompt: NarrationPrompt,
    theme: Theme?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    illustration: (@Composable () -> Unit)? = null,
    title: String? = null,
    badgeLabel: String? = null,
    tone: StarbornDialogTone = StarbornDialogTone.SKY.withRoomAccent(themeColor(theme?.accent, Color.Unspecified)),
    actions: (@Composable ColumnScope.() -> Unit)? = null
) {
    val accentColor = tone.accent
    val shape = RoundedCornerShape(22.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth(0.92f)
            .widthIn(max = 560.dp),
        color = Color.Transparent,
        shape = shape,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.36f)),
        shadowElevation = 20.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(tone.glassTop, tone.glassBottom)))
        ) {
            com.example.starborn.ui.components.StarbornDialogHairline(tone = tone)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                illustration?.let { Box(Modifier.align(Alignment.CenterHorizontally)) { it() } }
                if (!badgeLabel.isNullOrBlank() || !title.isNullOrBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (!badgeLabel.isNullOrBlank()) {
                            com.example.starborn.ui.components.StarbornDialogBadge(
                                label = badgeLabel,
                                color = accentColor
                            )
                        }
                        if (!title.isNullOrBlank()) {
                            Text(
                                text = title,
                                color = com.example.starborn.ui.components.StarbornDialogTokens.Cream,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp,
                                    lineHeight = 28.sp
                                )
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 3.dp)
                            .width(3.dp)
                            .height(48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(accentColor, accentColor.copy(alpha = 0.18f))
                                )
                            )
                    )
                    Text(
                        text = prompt.message,
                        modifier = Modifier.weight(1f),
                        color = com.example.starborn.ui.components.StarbornDialogTokens.BodyText,
                        textAlign = TextAlign.Start,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 18.5.sp,
                            lineHeight = 26.sp
                        )
                    )
                }
                if (actions != null) {
                    actions()
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        com.example.starborn.ui.components.StarbornDialogPrimaryButton(
                            label = "Continue",
                            onClick = onDismiss,
                            tone = tone,
                            fillWidth = false,
                            modifier = Modifier.maestroTag("narration-continue")
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LevelUpOverlay(
    prompt: LevelUpPrompt,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tone = com.example.starborn.ui.components.StarbornDialogTone.GOLD
    val shape = RoundedCornerShape(22.dp)
    Surface(
        onClick = onDismiss,
        modifier = modifier
            .fillMaxWidth(0.90f)
            .widthIn(max = 420.dp),
        color = Color.Transparent,
        shape = shape,
        border = BorderStroke(1.dp, tone.accent.copy(alpha = 0.44f)),
        shadowElevation = 20.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(tone.glassTop, tone.glassBottom)))
        ) {
            com.example.starborn.ui.components.StarbornDialogHairline(tone = tone)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                com.example.starborn.ui.components.StarbornDialogBadge(
                    label = "Level Up",
                    color = com.example.starborn.ui.components.StarbornDialogTokens.Gold
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = prompt.characterName,
                        color = com.example.starborn.ui.components.StarbornDialogTokens.Cream,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp
                        )
                    )
                    Text(
                        text = "Reached Level ${prompt.newLevel}",
                        color = com.example.starborn.ui.components.StarbornDialogTokens.Gold,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
                if (prompt.statChanges.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        prompt.statChanges.forEach { stat ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.045f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stat.label,
                                        color = com.example.starborn.ui.components.StarbornDialogTokens.Muted,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        text = stat.value,
                                        color = com.example.starborn.ui.components.StarbornDialogTokens.Emerald,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
                com.example.starborn.ui.components.StarbornDialogPrimaryButton(
                    label = "Continue",
                    onClick = onDismiss,
                    tone = tone,
                    modifier = Modifier
                        .fillMaxWidth()
                        .maestroTag("level-up-continue")
                )
            }
        }
    }
}

@Composable
fun BlockedPromptCard(
    prompt: BlockedPrompt,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onDismiss,
        modifier = modifier,
        color = Color(0xFF261818).copy(alpha = 0.92f)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Path Blocked", color = Color.White, fontWeight = FontWeight.SemiBold)
            Text(prompt.message, color = Color.White.copy(alpha = 0.85f))
            prompt.requiresItemLabel?.let { Text(it, color = Color.White.copy(alpha = 0.7f)) }
            Button(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("Close") }
        }
    }
}

@Composable
fun CinematicOverlayHost(
    state: CinematicUiState?,
    onAdvance: () -> Unit,
    onSkip: () -> Unit = {},
    audioCuePlayer: AudioCuePlayer? = null,
    disableScreenshake: Boolean = false,
    disableFlashes: Boolean = false,
    modifier: Modifier = Modifier
) {
    var displayedState by remember { mutableStateOf(state) }
    LaunchedEffect(state) {
        if (state != null) {
            displayedState = state
        }
    }

    AnimatedVisibility(
        visible = state != null && displayedState != null,
        enter = fadeIn(animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)),
        exit = fadeOut(animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)),
        modifier = modifier
    ) {
        displayedState?.let { cinematic ->
            CinematicOverlay(
                state = cinematic,
                onAdvance = onAdvance,
                onSkip = onSkip,
                audioCuePlayer = audioCuePlayer,
                disableScreenshake = disableScreenshake,
                disableFlashes = disableFlashes,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun CinematicOverlay(
    state: CinematicUiState,
    onAdvance: () -> Unit,
    onSkip: () -> Unit = {},
    audioCuePlayer: AudioCuePlayer? = null,
    disableScreenshake: Boolean = false,
    disableFlashes: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (state.presentation == CinematicPresentation.ILLUSTRATED) {
        IllustratedCinematicOverlay(
            state = state,
            onAdvance = onAdvance,
            onSkip = onSkip,
            audioCuePlayer = audioCuePlayer,
            disableScreenshake = disableScreenshake,
            disableFlashes = disableFlashes,
            modifier = modifier
        )
        return
    }

    val advanceOnce = rememberCinematicAdvance(state.sceneId, state.stepIndex, onAdvance)
    val stepKey = remember(state.sceneId, state.stepIndex) { "${state.sceneId}_${state.stepIndex}" }
    LaunchedEffect(stepKey, audioCuePlayer) {
        state.step.audioCue?.takeIf { it.isNotBlank() && state.sceneId != "scene_w2_orion_awakening" }?.let { cue ->
            val isHeavyImpact = cue == "sfx_intro_beast_strike" ||
                cue == "sfx_intro_door_collapse" ||
                cue == "sfx_combat_plasma_arc" ||
                cue == "sfx_distant_gate_rumble" ||
                cue == "wpn_orion_bowl_resonance" ||
                cue == "sfx_door_airlock_close" ||
                cue == "sfx_pod_launch" ||
                cue == "sfx_combat_shield_deflect" ||
                cue == "sfx_crash_impact" ||
                cue == "sfx_w2_astra_launch" ||
                cue == "sfx_w2_stasis_release" ||
                cue == "sfx_security_lockdown" ||
                cue == "sfx_w3_shield_anchor" ||
                cue == "sfx_intro_stasis_lock" ||
                cue == "sfx_combat_enemy_void_blast"
            val cueGain = when (cue) {
                "sfx_intro_door_buckle" -> 0.80f
                "sfx_intro_door_collapse" -> 0.58f
                "sfx_intro_chime_launch" -> 0.84f
                "sfx_intro_chorus_answer" -> 0.58f
                "sfx_intro_stasis_seal" -> 0.58f
                "sfx_intro_stasis_lock" -> 0.44f
                "sfx_intro_beast_strike" -> 0.86f
                "sfx_intro_wake_hum" -> 0.84f
                else -> 0.90f
            }
            audioCuePlayer?.execute(
                listOf(
                    AudioCommand.Play(
                        type = AudioCueType.UI,
                        cueId = cue,
                        loop = false,
                        fadeMs = 0L,
                        gain = cueGain,
                        triggerHaptic = isHeavyImpact
                    )
                )
            )
        }
    }

    val speaker = state.step.speaker?.takeIf { it.isNotBlank() }
    if (speaker != null) {
        val dialogueLine = DialogueLine(
            id = "${state.sceneId}_${state.stepIndex}",
            speaker = speaker,
            text = state.step.text,
            portrait = state.step.portrait,
            voiceCue = null
        )
        val dialogueUi = DialogueUi(
            line = dialogueLine,
            portrait = state.step.portrait,
            voiceCue = null
        )
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(
                    if (state.backdrop == CinematicBackdrop.BLACK) Color.Black
                    else Color.Black.copy(alpha = 0.72f)
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            DialogueOverlay(
                dialogue = dialogueUi,
                choices = emptyList(),
                onAdvance = advanceOnce,
                onChoice = { advanceOnce() },
                onPlayVoice = {},
                onPlayMurmur = { cue, pitch ->
                    audioCuePlayer?.execute(
                        listOf(
                            AudioCommand.Play(
                                AudioCueType.VOICE,
                                cue,
                                loop = false,
                                fadeMs = 0L,
                                gain = 0.50f,
                                pitch = pitch
                            )
                        )
                    )
                },
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 18.dp)
            )
        }
        return
    }

    // --- Narration mode: cinematic popup ---

    // Typewriter text reveal
    val fullText = state.step.text
    val textKey = remember(state.sceneId, state.stepIndex) { "${state.sceneId}_${state.stepIndex}" }
    var revealedCount by remember(textKey) { mutableStateOf(0) }
    var revealFinished by remember(textKey) { mutableStateOf(false) }

    LaunchedEffect(textKey) {
        revealedCount = 0
        revealFinished = false
        for (i in 1..fullText.length) {
            if (revealFinished) return@LaunchedEffect
            revealedCount = i
            delay(28L)
        }
        revealFinished = true
    }

    val displayedText = if (revealFinished) fullText else fullText.substring(0, revealedCount)

    // Scrim fade-in
    val scrimAlpha by animateFloatAsState(
        targetValue = if (state.backdrop == CinematicBackdrop.BLACK) 1f else 0.72f,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "cinematicScrimAlpha"
    )

    val tapInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = scrimAlpha))
            .maestroTag("cinematic-advance")
            .clickable(
                interactionSource = tapInteraction,
                indication = null
            ) {
                if (revealFinished) {
                    advanceOnce()
                } else {
                    revealedCount = fullText.length
                    revealFinished = true
                }
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        CinematicNarrationCard(
            fullText = fullText,
            displayedText = displayedText,
            revealFinished = revealFinished,
            isLastStep = state.stepIndex + 1 >= state.stepCount,
            modifier = Modifier
                .navigationBarsPadding()
                .padding(start = 28.dp, end = 28.dp, bottom = 54.dp)
        )
    }
}

@Composable
private fun CinematicNarrationCard(
    fullText: String,
    displayedText: String,
    revealFinished: Boolean,
    isLastStep: Boolean,
    showTapToContinue: Boolean = true,
    modifier: Modifier = Modifier
) {
    val narrationStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = 18.sp,
        fontStyle = FontStyle.Italic,
        lineHeight = 26.sp,
        letterSpacing = 0.25.sp
    )
    Surface(
        modifier = modifier
            .widthIn(max = 700.dp)
            .fillMaxWidth(0.90f),
        color = CarbonCinemaDesign.gunmetal,
        shape = CarbonCinemaDesign.slateShape,
        border = BorderStroke(1.dp, CarbonCinemaDesign.steelBorder),
        shadowElevation = 14.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            CarbonCinemaDesign.graphite.copy(alpha = 0.55f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CinematicAccentBar(CarbonCinemaDesign.brass)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 340.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = fullText,
                    color = Color.Transparent,
                    style = narrationStyle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clearAndSetSemantics { }
                )
                Text(
                    text = typewriterText(fullText, displayedText.length),
                    color = CarbonCinemaDesign.ivory.copy(alpha = 0.94f),
                    style = narrationStyle,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (showTapToContinue) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = if (revealFinished) (if (isLastStep) "FINISH ▸" else "CONTINUE ▸") else "▸",
                        color = CarbonCinemaDesign.brass.copy(alpha = if (revealFinished) 0.90f else 0.35f),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun CinematicAccentBar(accentColor: Color) {
    Box(
        modifier = Modifier
            .width(40.dp)
            .height(3.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        accentColor.copy(alpha = 0f),
                        accentColor.copy(alpha = 0.7f),
                        accentColor.copy(alpha = 0f)
                    )
                )
            )
    )
}

/** The last frame drawn by [IllustratedCinematicOverlay], held so the next step can dissolve over it. */
private data class RenderedCinematicFrame(
    val imagePath: String?,
    val scale: Float,
    val translationX: Float,
    val translationY: Float,
    val alpha: Float = 1f
)

@Composable
internal fun IllustratedCinematicOverlay(
    state: CinematicUiState,
    onAdvance: () -> Unit,
    onSkip: () -> Unit,
    audioCuePlayer: AudioCuePlayer?,
    modifier: Modifier = Modifier,
    disableScreenshake: Boolean = false,
    disableFlashes: Boolean = false,
    showDebugHud: Boolean = false
) {
    val appContext = LocalContext.current.applicationContext
    val persistedSettingsStore = remember(appContext) { com.example.starborn.data.local.UserSettingsStore(appContext) }
    val persistedSettings by persistedSettingsStore.settings.collectAsStateWithLifecycle(
        initialValue = com.example.starborn.data.local.UserSettings()
    )
    val systemReducedMotion by com.example.starborn.ui.accessibility.rememberSystemReducedMotion()
    val suppressShake = disableScreenshake || persistedSettings.disableScreenshake || systemReducedMotion
    val suppressFlashes = disableFlashes || persistedSettings.disableFlashes || systemReducedMotion
    val stepKey = "${state.sceneId}_${state.stepIndex}"
    val advanceOnce = rememberCinematicAdvance(state.sceneId, state.stepIndex, onAdvance)
    val advanceMode = state.step.resolvedAdvanceMode()
    val interaction = state.step.interaction
    val isIntroPrologue = state.sceneId == "intro_prologue"
    val introActionLabel = state.introActionLabel()
    // Capture the previous step once, before updating its replacement's visible transform.
    val lastRenderedFrame = remember(state.sceneId) { mutableStateOf<RenderedCinematicFrame?>(null) }
    val outgoing = remember(stepKey) { lastRenderedFrame.value }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val durationMs = ((state.step.durationSeconds ?: 4.0) * 1000.0).toLong().coerceAtLeast(500L)
    val waitsForTextReveal = state.step.text.isNotBlank() && (
        state.step.captionStyle == CinematicCaptionStyle.DIALOGUE ||
            state.step.captionStyle == CinematicCaptionStyle.NARRATION ||
            (!isIntroPrologue && advanceMode == CinematicAdvanceMode.TAP && state.step.captionStyle == CinematicCaptionStyle.SUBTITLE)
        )
    var captionRevealFinished by remember(stepKey) { mutableStateOf(!waitsForTextReveal) }
    var revealAllRequest by remember(stepKey) { mutableIntStateOf(0) }
    var isInteractionPressed by remember(stepKey) { mutableStateOf(false) }
    var interactionProgress by remember(stepKey) { mutableFloatStateOf(0f) }
    var interactionCompleted by remember(stepKey) { mutableStateOf(false) }
    var rawParallaxX by remember(stepKey) { mutableFloatStateOf(0f) }
    var rawParallaxY by remember(stepKey) { mutableFloatStateOf(0f) }
    val animatedParallaxX by animateFloatAsState(
        targetValue = if (suppressShake) 0f else rawParallaxX,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "cinema_parallax_x"
    )
    val animatedParallaxY by animateFloatAsState(
        targetValue = if (suppressShake) 0f else rawParallaxY,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "cinema_parallax_y"
    )

    val smoothParallaxX = if (advanceMode == CinematicAdvanceMode.INTERACT) animatedParallaxX else 0f
    val smoothParallaxY = if (advanceMode == CinematicAdvanceMode.INTERACT) animatedParallaxY else 0f

    state.preloadImages.forEach { imagePath ->
        rememberAssetPainter(imagePath, fallback = ColorPainter(Color.Black), async = true)
    }

    // Ensure any real-time hold audio muffling is cleanly restored if the scene ends or is skipped mid-hold.
    val sceneHasHoldDucking = remember(state.sceneId) { state.step.useHoldRamp }
    var duckedByHold by remember(state.sceneId) { mutableStateOf(false) }
    DisposableEffect(state.sceneId, audioCuePlayer) {
        onDispose {
            if (duckedByHold || sceneHasHoldDucking) {
                audioCuePlayer?.execute(
                    listOf(
                        AudioCommand.Restore(AudioCueType.MUSIC, fadeMs = 180L),
                        AudioCommand.Restore(AudioCueType.AMBIENT, fadeMs = 180L)
                    )
                )
            }
        }
    }

    val suppressAmbientForStep = state.step.musicCue.equals("silence", ignoreCase = true) ||
        state.step.imagePath?.contains("intro_title_wordmark") == true ||
        state.step.imagePath?.contains("intro_v2_00_sealed_sky") == true ||
        state.step.imagePath?.contains("intro_v2_08_the_pit") == true ||
        (state.step.imagePath.isNullOrBlank() && state.backdrop == CinematicBackdrop.BLACK)
    val activeAmbientCue = if (suppressAmbientForStep) null else state.ambientCue

    DisposableEffect(state.sceneId, activeAmbientCue, audioCuePlayer) {
        val cue = activeAmbientCue
        if (!cue.isNullOrBlank()) {
            val ambGain = if (cue == "amb_intro_containment_pressure") 0.28f else 1.0f
            val ambFadeMs = if (cue == "amb_intro_containment_pressure") 1500L else 350L
            audioCuePlayer?.execute(
                listOf(AudioCommand.Play(AudioCueType.AMBIENT, cue, loop = true, fadeMs = ambFadeMs, gain = ambGain))
            )
        }
        onDispose {
            if (!cue.isNullOrBlank()) {
                audioCuePlayer?.execute(
                    listOf(AudioCommand.Stop(AudioCueType.AMBIENT, cue, fadeMs = 150L))
                )
            }
        }
    }

    StasisSealAmbience(state, activeAmbientCue) { command -> audioCuePlayer?.execute(listOf(command)) }

    fun calibratedCinematicCueGain(cue: String): Float = when (cue) {
        "sfx_intro_door_buckle" -> 0.80f
        "sfx_intro_door_collapse" -> 0.58f
        "sfx_intro_chime_charge" -> 0.82f
        "sfx_intro_chime_launch" -> 0.84f
        "sfx_intro_chorus_answer" -> 0.58f
        "sfx_intro_stasis_seal" -> 0.58f
        "sfx_intro_stasis_lock" -> 0.44f
        "sfx_intro_beast_strike" -> 0.86f
        "sfx_intro_wake_hum" -> 0.84f
        "sfx_w1_cutter_pass" -> 0.82f
        "sfx_w1_cutter_seam_resonance" -> if (state.sceneId == "scene_cutter_surge") 0.56f else 0.78f
        "sfx_w1_projector_tin_tap" -> 0.78f
        "sfx_w1_chime_harmonic_lock" -> 0.82f
        "sfx_w1_lift_shutters_seal" -> 0.88f
        "sfx_w1_bench_power_cut" -> 0.80f
        "sfx_w1_datapad_battery_dead" -> 0.84f
        "sfx_w2_astra_launch" -> if (state.sceneId == "scene_w2_astra_departure") .76f else .90f
        "sfx_combat_plasma_arc" -> if (state.sceneId == "scene_anchor_drill") .58f else .90f
        "wpn_orion_bowl_resonance" -> if (state.sceneId == "scene_anchor_drill") .55f else .90f
        "sfx_w2_astra_descent" -> 0.66f
        "sfx_w2_astra_touchdown" -> 0.58f
        "sfx_w3_lens_recognition" -> 0.86f
        "sfx_w3_curtain_graze" -> 0.86f
        "sfx_w3_foundry_touchdown" -> 0.86f
        "sfx_w4_construct_fracture" -> 0.88f
        "sfx_w4_rylos_release" -> 0.76f
        "sfx_w4_shield_crossing" -> 0.86f
        "sfx_w5_tear_pull" -> 0.86f
        "sfx_w6_source_falls_quiet" -> 0.72f
        "sfx_w6_elara_grip" -> 0.78f
        "sfx_w6_diner_saucer" -> 0.90f
        "sfx_w6_silence_breaks" -> 0.78f
        "sfx_w4_orbital_dock_denied" -> 0.84f
        else -> 0.90f
    }

    LaunchedEffect(stepKey, audioCuePlayer) {
        if (state.sceneId == "scene_w2_astra_descent" && state.stepIndex == 3) {
            Haptics.soundPattern(appContext, SoundPulse.BUFFET, !persistedSettings.disableHaptics)
        }
        if (state.step.musicCue == "music_intro_nova_wordmark" && duckedByHold) {
            duckedByHold = false
            audioCuePlayer?.execute(
                listOf(
                    AudioCommand.Restore(AudioCueType.MUSIC, fadeMs = 180L),
                    AudioCommand.Restore(AudioCueType.AMBIENT, fadeMs = 180L)
                )
            )
        }
        state.step.audioCue?.takeIf { it.isNotBlank() && state.sceneId != "scene_w2_orion_awakening" }?.let { cue ->
            val hapticsOk = !persistedSettings.disableHaptics
            when (cue) {
                "sfx_intro_beast_strike",
                "sfx_crash_impact",
                "sfx_intro_door_collapse",
                "sfx_security_lockdown",
                "sfx_combat_enemy_void_blast",
                "sfx_combat_shield_deflect" -> Haptics.heavyImpact(appContext, enabledOverride = hapticsOk, intensity = 1.0f)

                "sfx_door_airlock_close",
                "sfx_w1_lift_shutters_seal",
                "sfx_combat_plasma_arc",
                "sfx_w3_shield_anchor" -> Haptics.heavyImpact(appContext, enabledOverride = hapticsOk, intensity = .76f)
                "wpn_orion_bowl_resonance" -> if (state.sceneId == "scene_anchor_drill") {
                    Haptics.soundPattern(appContext, SoundPulse.LINK, hapticsOk)
                } else Haptics.heavyImpact(appContext, enabledOverride = hapticsOk, intensity = .76f)
                "sfx_w2_astra_touchdown" -> Haptics.soundPattern(appContext, SoundPulse.TOUCHDOWN, hapticsOk)

                "sfx_w2_stasis_release",
                "sfx_w1_chime_harmonic_lock",
                "sfx_intro_chime_launch" -> Haptics.lockIn(appContext, enabledOverride = hapticsOk)

                "sfx_w1_cutter_pass" -> Haptics.sustainedRumble(appContext, durationMs = 2600L, peakIntensity = 0.56f, enabledOverride = hapticsOk)
                "sfx_w1_cutter_seam_resonance" -> Haptics.sustainedRumble(appContext, durationMs = 1350L, peakIntensity = 0.42f, enabledOverride = hapticsOk)
                "sfx_w1_projector_tin_tap" -> launch {
                    delay(1450L)
                    Haptics.microTick(appContext, scale = 0.34f, enabledOverride = hapticsOk)
                    delay(240L)
                    Haptics.microTick(appContext, scale = 0.38f, enabledOverride = hapticsOk)
                }
                "sfx_w3_curtain_graze" -> Haptics.sustainedRumble(appContext, durationMs = 460L, peakIntensity = 0.32f, enabledOverride = hapticsOk)
                "sfx_w3_foundry_touchdown" -> Haptics.heavyImpact(appContext, enabledOverride = hapticsOk, intensity = 0.42f)
                "sfx_w4_construct_fracture" -> Haptics.heavyImpact(appContext, enabledOverride = hapticsOk, intensity = 0.36f)
                "sfx_w4_shield_crossing" -> Haptics.sustainedRumble(appContext, durationMs = 680L, peakIntensity = 0.40f, enabledOverride = hapticsOk)
                "sfx_w4_orbital_dock_denied" -> Haptics.mechanicalClick(appContext, scale = 0.52f, enabledOverride = hapticsOk)
                "sfx_pod_launch",
                "sfx_w2_astra_launch" -> Haptics.sustainedRumble(appContext, durationMs = 1950L, peakIntensity = 0.64f, enabledOverride = hapticsOk)
                "sfx_distant_gate_rumble" -> {
                    launch {
                        delay(180L)
                        Haptics.sustainedRumble(appContext, durationMs = 1550L, peakIntensity = 0.50f, enabledOverride = hapticsOk)
                    }
                }
                "sfx_cine_zeke_radio_squelch" -> Haptics.mechanicalClick(appContext, scale = 0.78f, enabledOverride = hapticsOk)
                "sfx_cine_dominion_register_seal" -> {
                    Haptics.mechanicalClick(appContext, scale = 0.72f, enabledOverride = hapticsOk)
                    launch {
                        delay(920L)
                        Haptics.heavyImpact(appContext, enabledOverride = hapticsOk, intensity = 0.72f)
                    }
                }
                "sfx_cine_elara_cryo_cable" -> {
                    launch {
                        delay(120L)
                        Haptics.heavyImpact(appContext, enabledOverride = hapticsOk, intensity = 0.54f)
                        delay(760L)
                        Haptics.sustainedRumble(appContext, durationMs = 1350L, peakIntensity = 0.44f, enabledOverride = hapticsOk)
                    }
                }
                "sfx_cine_soloist_grid_coil" -> {
                    launch {
                        for (tMs in listOf(80L, 260L, 280L)) {
                            delay(tMs)
                            Haptics.mechanicalClick(appContext, scale = 0.68f, enabledOverride = hapticsOk)
                        }
                        delay(280L)
                        Haptics.sustainedRumble(appContext, durationMs = 1500L, peakIntensity = 0.55f, enabledOverride = hapticsOk)
                    }
                }
                "sfx_cine_reunion_three_footsteps" -> {
                    launch {
                        for (gapMs in listOf(320L, 640L, 660L, 680L)) {
                            delay(gapMs)
                            Haptics.microTick(appContext, scale = 0.42f, enabledOverride = hapticsOk)
                        }
                    }
                }
            }
            audioCuePlayer?.execute(
                listOf(
                    AudioCommand.Play(
                        type = AudioCueType.UI,
                        cueId = cue,
                        loop = false,
                        fadeMs = 0L,
                        gain = calibratedCinematicCueGain(cue),
                        triggerHaptic = false
                    )
                )
            )
        }
        state.step.voiceCue?.takeIf { it.isNotBlank() }?.let { cue ->
            audioCuePlayer?.execute(
                listOf(AudioCommand.Play(AudioCueType.VOICE, cue, loop = false, fadeMs = 0L))
            )
        }
    }

    // Dims the frame over the tail of the step. Steps otherwise only fade in, so the
    // last step of a scene would pop off in a single frame.
    val fadeOutMs = ((state.step.fadeOutSeconds ?: 0.0) * 1000.0)
        .toLong()
        .coerceIn(0L, durationMs)
    var contentDimmed by remember(stepKey) { mutableStateOf(false) }

    LaunchedEffect(stepKey, durationMs, lifecycle, advanceMode) {
        if (advanceMode == CinematicAdvanceMode.AUTO) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                delay((durationMs - fadeOutMs).coerceAtLeast(0L))
                if (fadeOutMs > 0L) {
                    contentDimmed = true
                    delay(fadeOutMs)
                }
                advanceOnce()
            }
        }
    }

    // Optional accessibility auto-advance for player-paced TAP steps when enabled in Settings.
    LaunchedEffect(stepKey, advanceMode, captionRevealFinished, persistedSettings.autoAdvanceDialogue) {
        if (advanceMode == CinematicAdvanceMode.TAP && captionRevealFinished && persistedSettings.autoAdvanceDialogue) {
            delay(if (isIntroPrologue) durationMs else 1600L)
            if (fadeOutMs > 0L) {
                contentDimmed = true
                delay(fadeOutMs)
            }
            advanceOnce()
        }
    }

    if (
        state.step.captionStyle == CinematicCaptionStyle.NONE &&
        state.step.imagePath.isNullOrBlank() &&
        state.backdrop == CinematicBackdrop.ROOM
    ) {
        val reveal = remember(stepKey) { CoreAnimatable(1f) }
        LaunchedEffect(stepKey) {
            reveal.animateTo(0f, animationSpec = tween(durationMillis = durationMs.toInt(), easing = LinearEasing))
        }
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = reveal.value))
                .semantics { contentDescription = "Room fading in" }
        )
        return
    }

    val isAnimatedTitleCard = state.step.imagePath?.contains("intro_title_wordmark") == true
    val painter = if (isAnimatedTitleCard) {
        painterResource(R.drawable.title_logo_hold_the_stars)
    } else {
        rememberAssetPainter(state.step.imagePath, fallback = ColorPainter(Color.Black), async = false)
    }
    val motion = remember(stepKey) { CoreAnimatable(0f) }
    LaunchedEffect(stepKey, durationMs) {
        motion.animateTo(1f, animationSpec = tween(durationMillis = durationMs.toInt(), easing = LinearEasing))
    }
    val progress = motion.value
    val legacyStartScale = when (state.step.cameraMotion) {
        CinematicCameraMotion.SLOW_PUSH -> 1.02f
        CinematicCameraMotion.DRIFT_LEFT,
        CinematicCameraMotion.DRIFT_RIGHT -> 1.05f
        CinematicCameraMotion.NONE -> 1f
    }
    val legacyEndScale = when (state.step.cameraMotion) {
        CinematicCameraMotion.SLOW_PUSH -> 1.08f
        CinematicCameraMotion.DRIFT_LEFT,
        CinematicCameraMotion.DRIFT_RIGHT -> 1.05f
        CinematicCameraMotion.NONE -> 1f
    }
    val legacyEndX = when (state.step.cameraMotion) {
        CinematicCameraMotion.DRIFT_LEFT -> -32f
        CinematicCameraMotion.DRIFT_RIGHT -> 32f
        else -> 0f
    }
    // Enforce a minimum safe bleed scale (1.06f) so camera drift Y and screen shake
    // never pull the cropped image edge away from the top or bottom on tall aspect ratio displays.
    val density = LocalDensity.current
    val endX = with(density) { (state.step.cameraEndX?.toFloat() ?: legacyEndX).dp.toPx() }
    val endY = with(density) { (state.step.cameraEndY ?: 0.0).toFloat().dp.toPx() }
    // Carry the visible framing across captions, including when the player taps early.
    val continuousShot = outgoing?.takeIf {
        it.imagePath != null && it.imagePath == state.step.imagePath
    }
    val safeBleed = if (state.step.imagePath?.contains("title_card") == true || isAnimatedTitleCard) 1.0f else 1.06f
    val startScale = continuousShot?.let { it.scale / safeBleed }
        ?: state.step.cameraStartScale?.toFloat()
        ?: legacyStartScale
    val endScale = state.step.cameraEndScale?.toFloat() ?: legacyEndScale
    val startX = continuousShot?.translationX ?: with(density) { (state.step.cameraStartX ?: 0.0).toFloat().dp.toPx() }
    val startY = continuousShot?.translationY ?: with(density) { (state.step.cameraStartY ?: 0.0).toFloat().dp.toPx() }
    // A new line on the same art should hold its framing. Separate shots and
    // authored interactions can still use their camera moves.
    val cameraProgress = if (continuousShot != null && advanceMode == CinematicAdvanceMode.TAP) 0f else progress
    val scale = lerp(startScale, endScale, cameraProgress) * safeBleed
    val driftX = lerp(startX, endX, cameraProgress)
    val driftY = lerp(startY, endY, cameraProgress)
    // Keep authored cuts between shots. During a dissolve, draw the outgoing frame
    // at full opacity beneath the incoming one so black doesn't show through.
    val transitionMs = when {
        continuousShot != null || state.step.transition == CinematicTransition.CUT -> 0
        isAnimatedTitleCard -> 6500
        else -> 520
    }
    val enter = remember(stepKey) { CoreAnimatable(if (transitionMs == 0) 1f else 0f) }
    var advanceRequested by remember(stepKey) { mutableStateOf(false) }
    // A second tap may come in mid-dissolve. Finish that blend, then advance once.
    val requestAdvance: () -> Unit = {
        if (enter.value >= 1f) advanceOnce() else advanceRequested = true
    }
    LaunchedEffect(stepKey) {
        if (transitionMs > 0) {
            val enterEasing = if (isAnimatedTitleCard) {
                androidx.compose.animation.core.CubicBezierEasing(0.45f, 0.0f, 0.25f, 1.0f)
            } else {
                FastOutSlowInEasing
            }
            enter.animateTo(1f, animationSpec = tween(durationMillis = transitionMs, easing = enterEasing))
            if (advanceRequested) advanceOnce()
        }
    }
    var titleCardTapReady by remember(stepKey) { mutableStateOf(false) }
    var titleCardEarlyDismissing by remember(stepKey) { mutableStateOf(false) }
    LaunchedEffect(stepKey, isAnimatedTitleCard) {
        if (isAnimatedTitleCard) {
            delay(2_500L)
            titleCardTapReady = true
        }
    }
    val dimAlpha by animateFloatAsState(
        targetValue = if (contentDimmed || titleCardEarlyDismissing) 0f else 1f,
        // Dramatic slow ease-in-out dim for the title card; quick smooth dim on early tap; linear for standard panels.
        animationSpec = tween(
            durationMillis = if (titleCardEarlyDismissing) 550 else fadeOutMs.toInt().coerceAtLeast(1),
            easing = when {
                titleCardEarlyDismissing -> FastOutSlowInEasing
                isAnimatedTitleCard -> androidx.compose.animation.core.CubicBezierEasing(0.38f, 0.0f, 0.22f, 1.0f)
                else -> LinearEasing
            }
        ),
        label = "illustratedCinematicDim"
    )
    val contentAlpha = enter.value * dimAlpha

    val impactShakeX = remember(stepKey) { CoreAnimatable(0f) }
    val impactShakeY = remember(stepKey) { CoreAnimatable(0f) }
    val impactFlash = remember(stepKey) { CoreAnimatable(0f) }
    val impactFlashColor = remember(stepKey) {
        when (state.step.audioCue) {
            "sfx_combat_plasma_arc" -> Color(0xFF80F8FF)
            "wpn_orion_bowl_resonance" -> Color(0xFFB3F7FF)
            "sfx_w2_stasis_release" -> Color(0xFFC8F4FF)
            "sfx_security_lockdown" -> Color(0xFFFF1744)
            "sfx_w3_shield_anchor" -> Color(0xFFFFE57F)
            "sfx_intro_stasis_lock" -> Color(0xFFB3F7FF)
            "sfx_intro_beast_strike" -> Color(0xFFD8F6FF)
            "sfx_combat_enemy_void_blast" -> Color(0xFFD1A6FF)
            "sfx_combat_shield_deflect" -> Color(0xFFFFE0E0)
            else -> Color.White
        }
    }
    LaunchedEffect(stepKey) {
        val cue = state.step.audioCue
        if (cue == "sfx_intro_door_buckle") {
            // 5 accelerating, escalating pounding impacts against the reinforced blast doors
            val buckleHits = listOf(
                240L to 7,
                1009L to 9,
                1845L to 11,
                2296L to 13,
                2690L to 18
            )
            for ((atMs, ampDp) in buckleHits) {
                launch {
                    delay(atMs)
                    Haptics.heavyImpact(
                        appContext,
                        enabledOverride = !persistedSettings.disableHaptics,
                        intensity = (ampDp / 18f).coerceIn(0.45f, 1.0f)
                    )
                    val amp = with(density) { ampDp.dp.toPx() }
                    impactShakeX.snapTo(amp)
                    impactShakeY.snapTo(-amp * 0.45f)
                    launch {
                        impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing))
                        val cycles = if (ampDp >= 18) 6 else 3
                        val tremorAmp = with(density) { (ampDp * 0.22f).dp.toPx() }
                        for (cycle in cycles downTo 1) {
                            val decayRatio = cycle.toFloat() / cycles
                            val sign = if (cycle % 2 == 0) 1f else -1f
                            impactShakeX.animateTo(
                                targetValue = tremorAmp * decayRatio * sign,
                                animationSpec = tween(durationMillis = 35, easing = LinearEasing)
                            )
                            impactShakeX.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(durationMillis = 35, easing = LinearEasing)
                            )
                        }
                    }
                    launch {
                        impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing))
                    }
                }
            }
        } else if (cue == "sfx_intro_door_collapse" || cue == "sfx_intro_beast_strike") {
            val isBeast = cue == "sfx_intro_beast_strike"
            val initialAmp = with(density) { (if (isBeast) 22.dp else 13.dp).toPx() }
            val tremorAmp = with(density) { (if (isBeast) 5.5.dp else 3.dp).toPx() }
            // 1. Initial high-energy violent transient slam
            launch {
                impactShakeX.snapTo(initialAmp)
                impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing))
                // 2. Residual structural tremor decaying alongside the acoustic reverberation tail
                val tremorCycles = 8
                val cycleDuration = 120
                for (cycle in tremorCycles downTo 1) {
                    val decayRatio = cycle.toFloat() / tremorCycles
                    val sign = if (cycle % 2 == 0) 1f else -1f
                    impactShakeX.animateTo(
                        targetValue = tremorAmp * decayRatio * sign,
                        animationSpec = tween(durationMillis = cycleDuration / 2, easing = LinearEasing)
                    )
                    impactShakeX.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = cycleDuration / 2, easing = LinearEasing)
                    )
                }
            }
            launch {
                impactShakeY.snapTo(-initialAmp * 0.45f)
                impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing))
                val tremorCycles = 8
                val cycleDuration = 120
                for (cycle in tremorCycles downTo 1) {
                    val decayRatio = cycle.toFloat() / tremorCycles
                    val sign = if (cycle % 2 == 0) -1f else 1f
                    impactShakeY.animateTo(
                        targetValue = tremorAmp * 0.4f * decayRatio * sign,
                        animationSpec = tween(durationMillis = cycleDuration / 2, easing = LinearEasing)
                    )
                    impactShakeY.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = cycleDuration / 2, easing = LinearEasing)
                    )
                }
            }
        } else if (cue == "sfx_intro_chime_launch") {
            // Clean pneumatic tube launch impulse without repetitive dragging conduit shakes
            val launchAmp = with(density) { 5.dp.toPx() }
            launch {
                impactShakeX.snapTo(launchAmp)
                impactShakeY.snapTo(-launchAmp * 0.4f)
                impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
                impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
            }
        } else if (cue == "sfx_combat_plasma_arc") {
            // Sharp electrical surge kick + rapid high-frequency buzz tremor
            val arcAmp = with(density) { 10.dp.toPx() }
            val buzzAmp = with(density) { 3.dp.toPx() }
            launch {
                impactShakeX.snapTo(arcAmp)
                impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing))
                for (cycle in 7 downTo 1) {
                    val decay = cycle / 7f
                    val sign = if (cycle % 2 == 0) 1f else -1f
                    impactShakeX.animateTo(buzzAmp * decay * sign, animationSpec = tween(durationMillis = 36, easing = LinearEasing))
                    impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 36, easing = LinearEasing))
                }
            }
            launch {
                impactShakeY.snapTo(-arcAmp * 0.5f)
                impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing))
            }
        } else if (cue == "sfx_w1_cutter_pass") {
            val vibration = with(density) { 2.dp.toPx() }
            impactShakeY.animateTo(vibration, animationSpec = tween(220, easing = LinearEasing))
            for (cycle in 0 until 28) {
                val strength = (1f - (cycle - 22).coerceAtLeast(0) / 6f)
                val direction = if (cycle % 2 == 0) -1f else 1f
                impactShakeY.animateTo(direction * vibration * strength, animationSpec = tween(100, easing = LinearEasing))
            }
            impactShakeY.animateTo(0f, animationSpec = tween(180, easing = FastOutSlowInEasing))
        } else if (cue == "sfx_distant_gate_rumble") {
            // Deep subterranean tremor as the buried chamber seal cracks below the workshop
            val rumbleAmp = with(density) { 3.5.dp.toPx() }
            launch {
                delay(180L)
                for (cycle in 10 downTo 1) {
                    val decay = cycle / 10f
                    val sign = if (cycle % 2 == 0) 1f else -1f
                    impactShakeY.animateTo(rumbleAmp * decay * sign, animationSpec = tween(durationMillis = 85, easing = LinearEasing))
                    impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 85, easing = LinearEasing))
                }
            }
            launch {
                delay(180L)
                for (cycle in 10 downTo 1) {
                    val decay = cycle / 10f
                    val sign = if (cycle % 2 == 0) -1f else 1f
                    impactShakeX.animateTo(rumbleAmp * 0.45f * decay * sign, animationSpec = tween(durationMillis = 85, easing = LinearEasing))
                    impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 85, easing = LinearEasing))
                }
            }
        } else if (cue == "sfx_w2_stasis_release") {
            // Pneumatic frost-seal release hiss + soft settling tremor
            val sealAmp = with(density) { 4.5.dp.toPx() }
            launch {
                impactShakeY.snapTo(sealAmp)
                impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing))
                for (cycle in 5 downTo 1) {
                    val decay = cycle / 5f
                    val sign = if (cycle % 2 == 0) 1f else -1f
                    impactShakeX.animateTo(sealAmp * 0.35f * decay * sign, animationSpec = tween(durationMillis = 60, easing = LinearEasing))
                    impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 60, easing = LinearEasing))
                }
            }
            launch {
                impactFlash.snapTo(0.4f)
                impactFlash.animateTo(0f, animationSpec = tween(durationMillis = 360, easing = LinearEasing))
            }
        } else if (cue == "sfx_security_lockdown") {
            // Heavy Spire blast-shutter slam + crimson alarm flash
            val slamAmp = with(density) { 12.dp.toPx() }
            val rattleAmp = with(density) { 3.5.dp.toPx() }
            launch {
                impactShakeY.snapTo(slamAmp)
                impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing))
                for (cycle in 5 downTo 1) {
                    val decay = cycle / 5f
                    val sign = if (cycle % 2 == 0) 1f else -1f
                    impactShakeY.animateTo(rattleAmp * decay * sign, animationSpec = tween(durationMillis = 48, easing = LinearEasing))
                    impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 48, easing = LinearEasing))
                }
            }
            launch {
                impactShakeX.snapTo(slamAmp * 0.4f)
                impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing))
            }
            launch {
                impactFlash.snapTo(0.45f)
                impactFlash.animateTo(0f, animationSpec = tween(durationMillis = 340, easing = LinearEasing))
            }
        } else if (cue == "sfx_w3_shield_anchor") {
            // Resonant Forge Anvil chime impact + golden Construct flash
            val anvilAmp = with(density) { 6.dp.toPx() }
            launch {
                impactShakeY.snapTo(anvilAmp)
                impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing))
                for (cycle in 4 downTo 1) {
                    val decay = cycle / 4f
                    val sign = if (cycle % 2 == 0) 1f else -1f
                    impactShakeX.animateTo(anvilAmp * 0.35f * decay * sign, animationSpec = tween(durationMillis = 55, easing = LinearEasing))
                    impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 55, easing = LinearEasing))
                }
            }
            launch {
                impactFlash.snapTo(0.42f)
                impactFlash.animateTo(0f, animationSpec = tween(durationMillis = 380, easing = LinearEasing))
            }
        } else if (cue == "sfx_intro_stasis_lock") {
            // Sudden crisp Stasis time-lock snap + icy-cyan flash
            val snapAmp = with(density) { 5.dp.toPx() }
            launch {
                impactShakeX.snapTo(snapAmp)
                impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing))
            }
            launch {
                impactFlash.snapTo(0.22f)
                impactFlash.animateTo(0f, animationSpec = tween(durationMillis = 220, easing = LinearEasing))
            }
        } else if (cue == "sfx_combat_enemy_void_blast") {
            // Dimensional Tear rupture jolt + violet flash
            val riftAmp = with(density) { 13.dp.toPx() }
            val shudderAmp = with(density) { 4.dp.toPx() }
            launch {
                impactShakeX.snapTo(riftAmp)
                impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
                for (cycle in 6 downTo 1) {
                    val decay = cycle / 6f
                    val sign = if (cycle % 2 == 0) 1f else -1f
                    impactShakeX.animateTo(shudderAmp * decay * sign, animationSpec = tween(durationMillis = 52, easing = LinearEasing))
                    impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 52, easing = LinearEasing))
                }
            }
            launch {
                impactShakeY.snapTo(-riftAmp * 0.5f)
                impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
            }
            launch {
                impactFlash.snapTo(0.52f)
                impactFlash.animateTo(0f, animationSpec = tween(durationMillis = 380, easing = LinearEasing))
            }
        } else if (cue == "sfx_door_airlock_close") {
            // Heavy blast-shutter slam + brief metallic latch rattle
            val slamAmp = with(density) { 11.dp.toPx() }
            val rattleAmp = with(density) { 2.5.dp.toPx() }
            launch {
                impactShakeY.snapTo(slamAmp)
                impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing))
                for (cycle in 3 downTo 1) {
                    val decay = cycle / 3f
                    val sign = if (cycle % 2 == 0) 1f else -1f
                    impactShakeY.animateTo(rattleAmp * decay * sign, animationSpec = tween(durationMillis = 45, easing = LinearEasing))
                    impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 45, easing = LinearEasing))
                }
            }
            launch {
                impactShakeX.snapTo(slamAmp * 0.35f)
                impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing))
            }
        } else if (cue == "sfx_pod_launch" || cue == "sfx_w2_astra_launch") {
            // Rail-launch / starship liftoff thrust kick + sustained engine rumble
            val isAstra = cue == "sfx_w2_astra_launch"
            val kickAmp = with(density) { (if (isAstra) 7.dp else 9.dp).toPx() }
            val thrustAmp = with(density) { (if (isAstra) 2.2.dp else 2.8.dp).toPx() }
            val cycles = if (isAstra) 16 else 12
            launch {
                impactShakeY.snapTo(-kickAmp)
                impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
                for (cycle in cycles downTo 1) {
                    val decay = cycle / cycles.toFloat()
                    val sign = if (cycle % 2 == 0) 1f else -1f
                    impactShakeY.animateTo(thrustAmp * decay * sign, animationSpec = tween(durationMillis = 55, easing = LinearEasing))
                    impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 55, easing = LinearEasing))
                }
            }
            launch {
                impactShakeX.snapTo(kickAmp * 0.4f)
                impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
                for (cycle in cycles downTo 1) {
                    val decay = cycle / cycles.toFloat()
                    val sign = if (cycle % 2 == 0) -1f else 1f
                    impactShakeX.animateTo(thrustAmp * 0.6f * decay * sign, animationSpec = tween(durationMillis = 55, easing = LinearEasing))
                    impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 55, easing = LinearEasing))
                }
            }
        } else if (cue == "sfx_combat_shield_deflect") {
            // Violent Planetary Shield rejection jolt + stabilizer shear shudder
            val hitAmp = with(density) { 16.dp.toPx() }
            val shudderAmp = with(density) { 4.2.dp.toPx() }
            launch {
                impactShakeX.snapTo(-hitAmp)
                impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
                for (cycle in 7 downTo 1) {
                    val decay = cycle / 7f
                    val sign = if (cycle % 2 == 0) 1f else -1f
                    impactShakeX.animateTo(shudderAmp * decay * sign, animationSpec = tween(durationMillis = 48, easing = LinearEasing))
                    impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 48, easing = LinearEasing))
                }
            }
            launch {
                impactShakeY.snapTo(hitAmp * 0.6f)
                impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
                for (cycle in 7 downTo 1) {
                    val decay = cycle / 7f
                    val sign = if (cycle % 2 == 0) -1f else 1f
                    impactShakeY.animateTo(shudderAmp * 0.55f * decay * sign, animationSpec = tween(durationMillis = 48, easing = LinearEasing))
                    impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 48, easing = LinearEasing))
                }
            }
        } else if (cue == "sfx_crash_impact") {
            // Violent canopy & ground crash slam + heavy structural reverberation
            val crashAmp = with(density) { 20.dp.toPx() }
            val aftershockAmp = with(density) { 5.dp.toPx() }
            launch {
                impactShakeX.snapTo(crashAmp)
                impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing))
                for (cycle in 10 downTo 1) {
                    val decay = cycle / 10f
                    val sign = if (cycle % 2 == 0) 1f else -1f
                    impactShakeX.animateTo(aftershockAmp * decay * sign, animationSpec = tween(durationMillis = 65, easing = LinearEasing))
                    impactShakeX.animateTo(0f, animationSpec = tween(durationMillis = 65, easing = LinearEasing))
                }
            }
            launch {
                impactShakeY.snapTo(-crashAmp * 0.65f)
                impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing))
                for (cycle in 10 downTo 1) {
                    val decay = cycle / 10f
                    val sign = if (cycle % 2 == 0) -1f else 1f
                    impactShakeY.animateTo(aftershockAmp * 0.6f * decay * sign, animationSpec = tween(durationMillis = 65, easing = LinearEasing))
                    impactShakeY.animateTo(0f, animationSpec = tween(durationMillis = 65, easing = LinearEasing))
                }
            }
        }
        if (cue == "sfx_intro_beast_strike") {
            launch {
                impactFlash.snapTo(0.55f)
                impactFlash.animateTo(0f, animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing))
            }
        } else if (cue == "sfx_combat_plasma_arc") {
            launch {
                impactFlash.snapTo(0.55f)
                impactFlash.animateTo(0f, animationSpec = tween(durationMillis = 220, easing = LinearEasing))
            }
        } else if (cue == "wpn_orion_bowl_resonance") {
            launch {
                impactFlash.snapTo(0.35f)
                impactFlash.animateTo(0f, animationSpec = tween(durationMillis = 280, easing = LinearEasing))
            }
        } else if (cue == "sfx_combat_shield_deflect") {
            launch {
                impactFlash.snapTo(0.85f)
                impactFlash.animateTo(0f, animationSpec = tween(durationMillis = 300, easing = LinearEasing))
            }
        } else if (cue == "sfx_crash_impact") {
            launch {
                impactFlash.snapTo(0.9f)
                impactFlash.animateTo(0f, animationSpec = tween(durationMillis = 340, easing = LinearEasing))
            }
        }
    }

    // Only interactive shots use breathing drift and hold-tension zoom.
    val breathAngle by rememberInfiniteTransition(label = "cinema_living_breath").animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * kotlin.math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(durationMillis = 7600, easing = LinearEasing), RepeatMode.Restart),
        label = "cinema_breath_angle"
    )
    val isLivingStep = advanceMode == CinematicAdvanceMode.INTERACT
    val breathScale = if (isLivingStep && !suppressShake) {
        1f + 0.006f * kotlin.math.sin(breathAngle.toDouble()).toFloat() + interactionProgress * 0.036f
    } else 1f
    val breathOffsetX = if (isLivingStep && !suppressShake) {
        with(density) { (kotlin.math.sin(breathAngle.toDouble()).toFloat() * 3.5f).dp.toPx() }
    } else 0f
    val breathOffsetY = if (isLivingStep && !suppressShake) {
        with(density) { (kotlin.math.cos((breathAngle * 0.7f).toDouble()).toFloat() * 2.6f).dp.toPx() }
    } else 0f
    val holdTremorX = if (isInteractionPressed && interactionProgress > 0.05f && !suppressShake) {
        with(density) { (kotlin.math.sin((breathAngle * 42f).toDouble()).toFloat() * interactionProgress * 2.1f).dp.toPx() }
    } else 0f

    val bridgeCrew = state.step.imagePath?.endsWith("w2_astra_bridge_crew_v1.png") == true
    // At portrait width a centered crop loses Gh0st. Hold the left edge before
    // following the crew to Zeke. Reduced motion keeps the full illustration.
    val crewPan = FastOutSlowInEasing.transform(((progress - .23f) / .70f).coerceIn(0f, 1f))
    val effectiveScale = if (bridgeCrew) 1f else scale * breathScale
    val effectiveTranslationX = if (suppressShake || bridgeCrew) 0f else (driftX + impactShakeX.value + breathOffsetX + smoothParallaxX + holdTremorX)
    val effectiveTranslationY = if (suppressShake || bridgeCrew) 0f else (driftY + impactShakeY.value + breathOffsetY + smoothParallaxY)

    SideEffect {
        lastRenderedFrame.value = RenderedCinematicFrame(
            imagePath = state.step.imagePath,
            scale = effectiveScale,
            translationX = effectiveTranslationX,
            translationY = effectiveTranslationY,
            alpha = contentAlpha
        )
    }

    val tapAdvanceScope = rememberCoroutineScope()
    val advanceOrReveal: () -> Unit = {
        Haptics.pulse(appContext, HapticType.TICK)
        if (waitsForTextReveal && !captionRevealFinished) {
            revealAllRequest += 1
        } else if (fadeOutMs > 0L && !contentDimmed) {
            contentDimmed = true
            tapAdvanceScope.launch {
                delay(fadeOutMs)
                requestAdvance()
            }
        } else {
            requestAdvance()
        }
    }

    val triggerTitleCardTapAdvance: () -> Unit = {
        if (isAnimatedTitleCard && titleCardTapReady && !titleCardEarlyDismissing) {
            titleCardEarlyDismissing = true
            Haptics.pulse(appContext, HapticType.TICK)
            tapAdvanceScope.launch {
                delay(550L)
                advanceOnce()
            }
        }
    }

    val completeTactileInteraction: () -> Unit = {
        if (!interactionCompleted && interaction != null) {
            interactionCompleted = true
            interactionProgress = 1f
            isInteractionPressed = false
            interaction.startAudioCue?.takeIf { it.isNotBlank() }?.let { startCue ->
                audioCuePlayer?.execute(listOf(AudioCommand.Stop(AudioCueType.UI, startCue, fadeMs = 60L)))
            }
            interaction.completeAudioCue?.takeIf { it.isNotBlank() && state.sceneId != "scene_w2_orion_awakening" }?.let { doneCue ->
                audioCuePlayer?.execute(
                    listOf(
                        AudioCommand.Play(
                            type = AudioCueType.UI,
                            cueId = doneCue,
                            loop = false,
                            fadeMs = 0L,
                            gain = calibratedCinematicCueGain(doneCue),
                            triggerHaptic = false
                        )
                    )
                )
            }
            if (state.sceneId != "scene_anchor_drill") Haptics.lockIn(appContext, enabledOverride = !persistedSettings.disableHaptics)
            if (!suppressFlashes) {
                tapAdvanceScope.launch {
                    impactFlash.snapTo(0.46f)
                    impactFlash.animateTo(0f, animationSpec = tween(durationMillis = 240, easing = LinearEasing))
                }
            }
            requestAdvance()
        }
    }

    // Frame-accurate HOLD charge/decay loop + directional drag spring-back with audio/haptic choreography.
    LaunchedEffect(stepKey, isInteractionPressed, interaction) {
        if (interaction == null || interactionCompleted) return@LaunchedEffect
        if (interaction.kind.isDirectionalDrag) {
            if (!isInteractionPressed && interactionProgress > 0f) {
                interaction.startAudioCue?.takeIf { it.isNotBlank() }?.let { startCue ->
                    audioCuePlayer?.execute(listOf(AudioCommand.Stop(AudioCueType.UI, startCue, fadeMs = 90L)))
                }
                if (state.step.useHoldRamp && duckedByHold) {
                    duckedByHold = false
                    audioCuePlayer?.execute(
                        listOf(
                            AudioCommand.Restore(AudioCueType.MUSIC, fadeMs = 240L),
                            AudioCommand.Restore(AudioCueType.AMBIENT, fadeMs = 240L)
                        )
                    )
                }
                var lastNanos = withFrameNanos { it }
                while (!isInteractionPressed && interactionProgress > 0f && !interactionCompleted) {
                    val now = withFrameNanos { it }
                    val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
                    lastNanos = now
                    interactionProgress = (interactionProgress - dt * 2.8f).coerceIn(0f, 1f)
                }
            }
            return@LaunchedEffect
        }
        if (interaction.kind != CinematicInteractionKind.HOLD) return@LaunchedEffect
        val holdSec = interaction.holdSeconds.toFloat().coerceAtLeast(0.35f)
        if (isInteractionPressed) {
            interaction.startAudioCue?.takeIf { it.isNotBlank() }?.let { startCue ->
                audioCuePlayer?.execute(
                    listOf(
                        AudioCommand.Play(
                            type = AudioCueType.UI,
                            cueId = startCue,
                            loop = false,
                            fadeMs = 0L,
                            gain = calibratedCinematicCueGain(startCue)
                        )
                    )
                )
            }
            var lastNanos = withFrameNanos { it }
            var hapticAccumMs = 999f
            var duckAccumMs = 999f
            while (isInteractionPressed && !interactionCompleted) {
                val now = withFrameNanos { it }
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
                lastNanos = now
                interactionProgress = (interactionProgress + dt / holdSec).coerceIn(0f, 1f)
                val dtMs = dt * 1000f
                hapticAccumMs += dtMs
                val tickIntervalMs = lerp(135f, 52f, interactionProgress)
                if (hapticAccumMs >= tickIntervalMs && interactionProgress < 0.99f) {
                    hapticAccumMs = 0f
                    Haptics.chargeTick(appContext, interactionProgress, enabledOverride = !persistedSettings.disableHaptics)
                }
                if (state.step.useHoldRamp) {
                    duckAccumMs += dtMs
                    if (duckAccumMs >= 60f) {
                        duckAccumMs = 0f
                        duckedByHold = true
                        val targetMusicGain = lerp(0.95f, 0.14f, interactionProgress)
                        val targetAmbGain = lerp(0.95f, 0.10f, interactionProgress)
                        audioCuePlayer?.execute(
                            listOf(
                                AudioCommand.Duck(AudioCueType.MUSIC, gain = targetMusicGain, fadeMs = 55L),
                                AudioCommand.Duck(AudioCueType.AMBIENT, gain = targetAmbGain, fadeMs = 55L)
                            )
                        )
                    }
                }
                if (interactionProgress >= 1f) {
                    completeTactileInteraction()
                    return@LaunchedEffect
                }
            }
        } else if (interactionProgress > 0f && !interactionCompleted) {
            interaction.startAudioCue?.takeIf { it.isNotBlank() }?.let { startCue ->
                audioCuePlayer?.execute(listOf(AudioCommand.Stop(AudioCueType.UI, startCue, fadeMs = 90L)))
            }
            if (state.step.useHoldRamp && duckedByHold) {
                duckedByHold = false
                audioCuePlayer?.execute(
                    listOf(
                        AudioCommand.Restore(AudioCueType.MUSIC, fadeMs = 240L),
                        AudioCommand.Restore(AudioCueType.AMBIENT, fadeMs = 240L)
                    )
                )
            }
            var lastNanos = withFrameNanos { it }
            while (!isInteractionPressed && interactionProgress > 0f && !interactionCompleted) {
                val now = withFrameNanos { it }
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
                lastNanos = now
                interactionProgress = (interactionProgress - dt * 2.2f).coerceIn(0f, 1f)
            }
        }
    }

    val maxParallaxPx = with(density) { 6.5.dp.toPx() }
    val dragDistancePx = with(density) {
        (if (interaction?.kind == CinematicInteractionKind.SLIDE_ALIGN) 165.dp else 138.dp).toPx()
    }
    val cinematicInteractionModifier = when (advanceMode) {
        CinematicAdvanceMode.TAP -> Modifier
            .then(
                if (introActionLabel != null) Modifier
                else Modifier.semantics {
                    contentDescription = "Tap to continue cinematic"
                    onClick(label = "Continue") {
                        advanceOrReveal()
                        true
                    }
                }
            )
            .pointerInput(stepKey, captionRevealFinished, waitsForTextReveal) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = true)
                    var releasedCleanly = false
                    while (true) {
                        val ev = awaitPointerEvent()
                        val change = ev.changes.firstOrNull() ?: break
                        if (change.isConsumed) break
                        if (ev.changes.none { it.pressed }) {
                            releasedCleanly = true
                            break
                        }
                    }
                    if (releasedCleanly) {
                        advanceOrReveal()
                    }
                }
            }

        CinematicAdvanceMode.INTERACT -> Modifier
            .pointerInput(stepKey, interaction) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    val wHalf = (size.width * 0.5f).coerceAtLeast(1f)
                    val hHalf = (size.height * 0.5f).coerceAtLeast(1f)
                    rawParallaxX = (((down.position.x - wHalf) / wHalf) * maxParallaxPx).coerceIn(-maxParallaxPx, maxParallaxPx)
                    rawParallaxY = (((down.position.y - hHalf) / hHalf) * maxParallaxPx).coerceIn(-maxParallaxPx, maxParallaxPx)
                    if (interaction?.kind == CinematicInteractionKind.TAP) {
                        completeTactileInteraction()
                        return@awaitEachGesture
                    }
                    isInteractionPressed = true
                    val isDrag = interaction?.kind?.isDirectionalDrag == true
                    val startPos = down.position
                    val baseProgress = interactionProgress
                    var lastNotch = (baseProgress * 8f).toInt()
                    var lastDuckNotch = -1
                    if (isDrag) {
                        interaction?.startAudioCue?.takeIf { it.isNotBlank() }?.let { startCue ->
                            audioCuePlayer?.execute(
                                listOf(
                                    AudioCommand.Play(
                                        type = AudioCueType.UI,
                                        cueId = startCue,
                                        loop = false,
                                        fadeMs = 0L,
                                        gain = calibratedCinematicCueGain(startCue)
                                    )
                                )
                            )
                        }
                    }
                    try {
                        while (true) {
                            val ev = awaitPointerEvent()
                            val change = ev.changes.firstOrNull() ?: break
                            if (change.isConsumed) break
                            rawParallaxX = (((change.position.x - wHalf) / wHalf) * maxParallaxPx).coerceIn(-maxParallaxPx, maxParallaxPx)
                            rawParallaxY = (((change.position.y - hHalf) / hHalf) * maxParallaxPx).coerceIn(-maxParallaxPx, maxParallaxPx)
                            if (isDrag && !interactionCompleted) {
                                val travel = when (interaction.kind) {
                                    CinematicInteractionKind.SWIPE_UP -> (startPos.y - change.position.y) / dragDistancePx
                                    CinematicInteractionKind.PULL_DOWN -> (change.position.y - startPos.y) / dragDistancePx
                                    CinematicInteractionKind.SLIDE_ALIGN -> (change.position.x - startPos.x) / dragDistancePx
                                    else -> 0f
                                }
                                val next = (baseProgress + travel).coerceIn(0f, 1f)
                                interactionProgress = next
                                val notch = (next * 8f).toInt()
                                if (notch != lastNotch && next in 0.05f..0.93f) {
                                    lastNotch = notch
                                    Haptics.chargeTick(appContext, next, enabledOverride = !persistedSettings.disableHaptics)
                                }
                                if (state.step.useHoldRamp && notch != lastDuckNotch) {
                                    lastDuckNotch = notch
                                    duckedByHold = true
                                    audioCuePlayer?.execute(
                                        listOf(
                                            AudioCommand.Duck(AudioCueType.MUSIC, gain = lerp(0.95f, 0.14f, next), fadeMs = 60L),
                                            AudioCommand.Duck(AudioCueType.AMBIENT, gain = lerp(0.95f, 0.10f, next), fadeMs = 60L)
                                        )
                                    )
                                }
                                if (next >= 0.94f) {
                                    completeTactileInteraction()
                                    break
                                }
                            }
                            if (ev.changes.none { it.pressed }) break
                        }
                    } finally {
                        isInteractionPressed = false
                        rawParallaxX = 0f
                        rawParallaxY = 0f
                    }
                }
            }

        else -> if (isAnimatedTitleCard) {
            Modifier
                .then(
                    if (!titleCardTapReady) Modifier
                    else Modifier.semantics {
                        contentDescription = "Tap to continue cinematic"
                        onClick(label = "Continue") {
                            triggerTitleCardTapAdvance()
                            true
                        }
                    }
                )
                .pointerInput(stepKey, titleCardTapReady) {
                    if (!titleCardTapReady) return@pointerInput
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = true)
                        var releasedCleanly = false
                        while (true) {
                            val ev = awaitPointerEvent()
                            val change = ev.changes.firstOrNull() ?: break
                            if (change.isConsumed) break
                            if (ev.changes.none { it.pressed }) {
                                releasedCleanly = true
                                break
                            }
                        }
                        if (releasedCleanly) {
                            triggerTitleCardTapAdvance()
                        }
                    }
                }
        } else {
            Modifier
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .then(cinematicInteractionModifier)
    ) {
        // Outgoing frame, frozen where the previous step left it. Drawn only while the
        // dissolve is running, and skipped entirely on a cut.
        if (outgoing != null && outgoing.alpha > 0.001f && enter.value < 1f && !outgoing.imagePath.isNullOrBlank()) {
            val outgoingPainter = rememberAssetPainter(
                outgoing.imagePath,
                fallback = ColorPainter(Color.Black),
                async = false
            )
            Image(
                painter = outgoingPainter,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = outgoing.alpha * dimAlpha
                        scaleX = outgoing.scale
                        scaleY = outgoing.scale
                        translationX = if (suppressShake) 0f else outgoing.translationX
                        translationY = if (suppressShake) 0f else outgoing.translationY
                    }
            )
        }
        if (isAnimatedTitleCard) {
            AnimatedStarbornTitleCard(
                wordmarkPainter = painter,
                progress = progress,
                contentAlpha = contentAlpha,
                suppressFlashes = suppressFlashes,
                modifier = Modifier.fillMaxSize()
            )
        } else if (!state.step.imagePath.isNullOrBlank()) {
            val isImpactBlackoutStep = state.step.audioCue == "sfx_intro_beast_strike" ||
                state.step.audioCue == "sfx_crash_impact"
            val dizzyRoll = if (isImpactBlackoutStep && !suppressShake) {
                lerp(0f, -1.7f, FastOutSlowInEasing.transform(progress.coerceIn(0f, 1f)))
            } else 0f
            Image(
                painter = rememberCinematicPanelPainter(painter, state, progress, suppressFlashes),
                contentDescription = null,
                alignment = if (bridgeCrew && !suppressShake) androidx.compose.ui.BiasAlignment(-1f + 1.22f * crewPan, 0f)
                    else Alignment.Center,
                contentScale = if (bridgeCrew && suppressShake) ContentScale.Fit else ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = contentAlpha
                        scaleX = effectiveScale
                        scaleY = effectiveScale
                        translationX = effectiveTranslationX
                        translationY = effectiveTranslationY
                        rotationZ = dizzyRoll
                    }
            )
            if (isImpactBlackoutStep) {
                BeastStrikeBlackoutOverlay(
                    progress = progress,
                    contentAlpha = contentAlpha,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Impact flash on violent beast strike, lock-in, or electrical surge
        if (!suppressFlashes && impactFlash.value > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = impactFlash.value }
                    .background(impactFlashColor)
            )
        }

        // Unified data-driven Carbon atmospheric & interactive VFX layer
        CarbonCinematicVfxLayer(
            state = state,
            contentAlpha = contentAlpha,
            stepProgress = progress,
            interactionProgress = interactionProgress,
            parallaxX = smoothParallaxX,
            parallaxY = smoothParallaxY,
            suppressFlashes = suppressFlashes,
            modifier = Modifier.fillMaxSize()
        )

        val isStasisPod = state.step.imagePath?.contains("stasis") == true
        if (state.step.captionStyle != CinematicCaptionStyle.NONE) {
            val isCenteredPlate = state.step.captionStyle == CinematicCaptionStyle.TITLE_PLATE
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (isCenteredPlate) {
                            Brush.radialGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.48f),
                                    Color.Black.copy(alpha = 0.22f),
                                    Color.Black.copy(alpha = 0.62f)
                                )
                            )
                        } else {
                            Brush.verticalGradient(
                                listOf(
                                    if (isStasisPod) Color.Transparent else Color.Black.copy(alpha = 0.24f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.36f),
                                    Color.Black.copy(alpha = 0.90f)
                                )
                            )
                        }
                    )
            )
        }

        if (interaction != null) {
            CarbonTactileInteractionPrompt(
                interaction = interaction,
                progress = interactionProgress,
                isPressed = isInteractionPressed,
                largeTouchTargets = persistedSettings.largeTouchTargets,
                showDesktopKeyHint = false,
                onAccessibilityActivate = completeTactileInteraction.takeIf { introActionLabel == null },
                modifier = Modifier.graphicsLayer { alpha = contentAlpha }
            )
        }

        if (state.step.captionStyle != CinematicCaptionStyle.NONE) {
            val isCenteredPlate = state.step.captionStyle == CinematicCaptionStyle.TITLE_PLATE
            val isCleanCinema = state.step.captionStyle == CinematicCaptionStyle.SUBTITLE ||
                state.step.captionStyle == CinematicCaptionStyle.TITLE_PLATE ||
                state.step.captionStyle == CinematicCaptionStyle.ALERT_STRIP
            val captionEntrance = remember(stepKey) { CoreAnimatable(if (isIntroPrologue && !isCleanCinema) 1f else 0f) }
            LaunchedEffect(stepKey) {
                if (isCenteredPlate) {
                    delay(320L)
                    captionEntrance.animateTo(1f, tween(durationMillis = 620, easing = FastOutSlowInEasing))
                } else {
                    captionEntrance.animateTo(
                        1f,
                        tween(durationMillis = if (isCleanCinema) 340 else 150, easing = FastOutSlowInEasing)
                    )
                }
            }
            val isDialogueCaption = state.step.captionStyle == CinematicCaptionStyle.DIALOGUE
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .graphicsLayer { alpha = captionEntrance.value * dimAlpha }
                    .align(if (isCenteredPlate) Alignment.Center else Alignment.BottomCenter)
                    .then(
                        when {
                            isCenteredPlate -> Modifier.padding(horizontal = 32.dp)
                            isDialogueCaption -> Modifier
                                .navigationBarsPadding()
                                .padding(bottom = if (introActionLabel != null) 20.dp else 18.dp)
                            else -> Modifier
                                .navigationBarsPadding()
                                .padding(start = 28.dp, end = 28.dp, bottom = if (introActionLabel != null) 20.dp else 46.dp)
                        }
                    )
            ) {
                IllustratedCinematicCaption(
                    state = state,
                    showAdvanceCue = advanceMode == CinematicAdvanceMode.TAP && introActionLabel == null,
                    instantSubtitleReveal = advanceMode != CinematicAdvanceMode.TAP || isIntroPrologue,
                    revealAllRequest = revealAllRequest,
                    onRevealFinished = { captionRevealFinished = true },
                    onAdvance = requestAdvance,
                    audioCuePlayer = audioCuePlayer
                )
                if (introActionLabel != null) {
                    CarbonCinemaActionButton(
                        label = introActionLabel,
                        showDesktopKeyHint = false,
                        onClick = if (advanceMode == CinematicAdvanceMode.TAP) advanceOrReveal else completeTactileInteraction
                    )
                }
            }
        }

        if (showDebugHud) {
            val elapsedSec = (progress * (durationMs / 1000f)).coerceIn(0f, durationMs / 1000f)
            val totalSec = durationMs / 1000f
            val imageName = state.step.imagePath?.substringAfterLast('/') ?: "none"
            Surface(
                color = CarbonCinemaDesign.gunmetal,
                shape = CarbonCinemaDesign.stripShape,
                border = BorderStroke(1.dp, CarbonCinemaDesign.steelBorder),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(18.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        "${state.sceneId} · Step ${state.stepIndex + 1}/${state.stepCount} [${advanceMode.name}]",
                        color = CarbonCinemaDesign.cyan,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        String.format(Locale.US, "%.1fs / %.1fs · %s", elapsedSec, totalSec, imageName),
                        color = Color.White.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.labelSmall
                    )
                    if (!state.step.audioCue.isNullOrBlank() || !state.step.musicCue.isNullOrBlank()) {
                        Text(
                            "sfx: ${state.step.audioCue ?: "-"} | mus: ${state.step.musicCue ?: "-"}",
                            color = CarbonCinemaDesign.brass,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }

        if (state.skippable) {
            CarbonHoldToSkipCapsule(
                sceneId = state.sceneId,
                onSkip = onSkip,
                onHoldTick = { Haptics.pulse(appContext, HapticType.TICK) },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(18.dp)
            )
        }
    }
}

@Composable
private fun IllustratedCinematicCaption(
    state: CinematicUiState,
    showAdvanceCue: Boolean,
    instantSubtitleReveal: Boolean,
    revealAllRequest: Int,
    onRevealFinished: () -> Unit,
    onAdvance: () -> Unit,
    audioCuePlayer: AudioCuePlayer? = null,
    modifier: Modifier = Modifier
) {
    val stepKey = "${state.sceneId}_${state.stepIndex}"
    if (state.step.captionStyle == CinematicCaptionStyle.TITLE_PLATE) {
        CarbonCinemaTitlePlate(
            text = state.step.text,
            modifier = modifier
        )
        return
    }

    if (state.step.captionStyle == CinematicCaptionStyle.ALERT_STRIP) {
        CarbonCinemaAlertStrip(
            speaker = state.step.speaker,
            text = state.step.text,
            showAdvanceCue = showAdvanceCue,
            isSystemStyle = false,
            modifier = modifier
        )
        return
    }

    if (state.step.captionStyle == CinematicCaptionStyle.SUBTITLE) {
        CarbonCinemaSubtitle(
            speaker = state.step.speaker?.takeUnless { state.sceneId == "intro_prologue" && it == "????" },
            text = state.step.text,
            stepKey = stepKey,
            isDialogue = state.step.type == com.example.starborn.domain.cinematic.CinematicStepType.DIALOGUE,
            instantReveal = instantSubtitleReveal,
            revealAllRequest = revealAllRequest,
            showAdvanceCue = showAdvanceCue,
            onRevealFinished = onRevealFinished,
            modifier = modifier
        )
        return
    }

    if (state.step.captionStyle == CinematicCaptionStyle.DIALOGUE) {
        val speaker = state.step.speaker.orEmpty()
        DialogueOverlay(
            dialogue = DialogueUi(
                line = DialogueLine(
                    id = stepKey,
                    speaker = speaker,
                    text = state.step.text,
                    portrait = state.step.portrait,
                    voiceCue = null
                ),
                portrait = state.step.portrait,
                voiceCue = null
            ),
            choices = emptyList(),
            onAdvance = {},
            onChoice = {},
            onPlayVoice = {},
            canDismissByTap = false,
            onPlayMurmur = { cue, pitch ->
                audioCuePlayer?.execute(
                    listOf(AudioCommand.Play(AudioCueType.VOICE, cue, loop = false, fadeMs = 0L, gain = 0.50f, pitch = pitch))
                )
            },
            onRevealFinished = onRevealFinished,
            revealAllRequest = revealAllRequest,
            modifier = modifier
        )
        return
    }

    if (state.step.captionStyle == CinematicCaptionStyle.NARRATION) {
        CarbonNarrationSlate(
            text = state.step.text,
            stepKey = stepKey,
            revealAllRequest = revealAllRequest,
            onRevealFinished = onRevealFinished,
            showAdvanceCue = showAdvanceCue,
            modifier = modifier
        )
        return
    }

    if (state.step.captionStyle == CinematicCaptionStyle.LOCATION) {
        CarbonLocationPlate(
            text = state.step.text,
            modifier = modifier
        )
        return
    }

    if (state.step.captionStyle == CinematicCaptionStyle.SYSTEM) {
        CarbonCinemaAlertStrip(
            speaker = state.step.speaker,
            text = state.step.text,
            showAdvanceCue = showAdvanceCue,
            isSystemStyle = true,
            modifier = modifier
        )
        return
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        state.step.speaker?.takeIf { it.isNotBlank() }?.let { speaker ->
            Text(
                text = speaker.uppercase(),
                color = CarbonCinemaDesign.cyan,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.4.sp
                )
            )
        }
        Text(
            text = state.step.text,
            color = CarbonCinemaDesign.ivory,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Black,
                letterSpacing = 1.2.sp
            )
        )
    }
}

@Composable
private fun BeastStrikeBlackoutOverlay(
    progress: Float,
    contentAlpha: Float,
    modifier: Modifier = Modifier
) {
    val p = progress.coerceIn(0f, 1f)
    fun smoothstep(t: Float): Float {
        val c = t.coerceIn(0f, 1f)
        return c * c * (3f - 2f * c)
    }

    // Spiderweb glass crack snaps outward in the first ~130ms of impact
    val crackGrow = smoothstep(p / 0.035f)
    // Eyelid + tunnel-vision closure curve:
    //   0.00..0.09: shock of slam (eyes wide open)
    //   0.09..0.38: eyelids droop heavily (0 -> 0.68)
    //   0.38..0.46: one desperate blink-flutter back open (0.68 -> 0.34)
    //   0.46..0.52: brief heavy hang (0.34 -> 0.42)
    //   0.52..0.95: inevitable sink into total blackout (0.42 -> 1.0)
    //   0.95..1.00: hold pitch black into Step 9
    val closure = when {
        p < 0.09f -> 0f
        p < 0.38f -> smoothstep((p - 0.09f) / 0.29f) * 0.68f
        p < 0.46f -> lerp(0.68f, 0.34f, smoothstep((p - 0.38f) / 0.08f))
        p < 0.52f -> lerp(0.34f, 0.42f, smoothstep((p - 0.46f) / 0.06f))
        p < 0.95f -> lerp(0.42f, 1.0f, smoothstep((p - 0.52f) / 0.43f))
        else -> 1f
    }

    val rayAnglesDeg = remember {
        floatArrayOf(12f, 44f, 78f, 112f, 148f, 182f, 214f, 246f, 278f, 312f, 342f)
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas
        val maxDim = kotlin.math.max(w, h)
        val impactX = w * 0.52f
        val impactY = h * 0.44f

        // 1. Cryo-glass frost bloom & jagged spiderweb fractures (fade gently as blackout completes)
        val crackVisibility = (1f - ((closure - 0.72f) / 0.28f).coerceIn(0f, 1f)) * contentAlpha
        if (crackGrow > 0.01f && crackVisibility > 0.01f) {
            val frostRadius = maxDim * 0.46f * crackGrow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFDFF8FF).copy(alpha = 0.26f * crackVisibility),
                        Color(0xFF8BE2FF).copy(alpha = 0.11f * crackVisibility),
                        Color.Transparent
                    ),
                    center = Offset(impactX, impactY),
                    radius = frostRadius.coerceAtLeast(1f)
                ),
                radius = frostRadius,
                center = Offset(impactX, impactY)
            )

            // 11 radial jagged fracture rays branching outward from strike epicenter
            val rayLenMax = maxDim * 0.68f * crackGrow
            for (i in rayAnglesDeg.indices) {
                val baseRad = Math.toRadians(rayAnglesDeg[i].toDouble())
                val segCount = 4
                var prevX = impactX
                var prevY = impactY
                val reachFactor = if (i % 3 == 0) 1.0f else if (i % 2 == 0) 0.78f else 0.58f
                val totalLen = rayLenMax * reachFactor
                for (s in 1..segCount) {
                    val frac = s.toFloat() / segCount
                    val jitter = (((i * 37 + s * 19) % 11) - 5) * 0.032f
                    val ang = baseRad + jitter
                    val dist = totalLen * frac
                    val nextX = impactX + kotlin.math.cos(ang).toFloat() * dist
                    val nextY = impactY + kotlin.math.sin(ang).toFloat() * dist
                    val strokeW = ((1.2f - frac * 0.75f) * (if (i % 3 == 0) 2.8f else 1.8f)).coerceAtLeast(0.8f)
                    val lineAlpha = (0.72f - frac * 0.32f) * crackVisibility
                    // Subtle dark shadow offset for glass depth
                    drawLine(
                        color = Color(0xFF04101A).copy(alpha = lineAlpha * 0.55f),
                        start = Offset(prevX + 1.5f, prevY + 1.5f),
                        end = Offset(nextX + 1.5f, nextY + 1.5f),
                        strokeWidth = strokeW + 0.8f,
                        cap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                    // Bright icy fracture specular edge
                    drawLine(
                        color = Color(0xFFE8FAFF).copy(alpha = lineAlpha),
                        start = Offset(prevX, prevY),
                        end = Offset(nextX, nextY),
                        strokeWidth = strokeW,
                        cap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                    prevX = nextX
                    prevY = nextY
                }
            }

            // Concentric spiderweb cross-fractures connecting adjacent rays
            val ringRadii = floatArrayOf(0.065f, 0.145f, 0.25f)
            for (rIdx in ringRadii.indices) {
                val rDist = maxDim * ringRadii[rIdx] * crackGrow
                val ringAlpha = (0.52f - rIdx * 0.12f) * crackVisibility
                for (i in rayAnglesDeg.indices) {
                    if ((i + rIdx) % 4 == 3) continue
                    val a1 = Math.toRadians(rayAnglesDeg[i].toDouble())
                    val a2 = Math.toRadians(rayAnglesDeg[(i + 1) % rayAnglesDeg.size].toDouble())
                    val p1 = Offset(
                        impactX + kotlin.math.cos(a1).toFloat() * rDist,
                        impactY + kotlin.math.sin(a1).toFloat() * rDist
                    )
                    val p2 = Offset(
                        impactX + kotlin.math.cos(a2).toFloat() * (rDist * 0.96f),
                        impactY + kotlin.math.sin(a2).toFloat() * (rDist * 0.96f)
                    )
                    drawLine(
                        color = Color(0xFFDDF7FF).copy(alpha = ringAlpha),
                        start = p1,
                        end = p2,
                        strokeWidth = (1.6f - rIdx * 0.3f).coerceAtLeast(0.8f),
                        cap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                }
            }
        }

        // 2. Cold peripheral tunnel-vision vignette creeping in as consciousness fades
        if (closure > 0.005f) {
            val tunnelRadius = (maxDim * lerp(0.86f, 0.12f, closure)).coerceAtLeast(1f)
            val edgeAlpha = (0.35f + closure * 0.65f).coerceIn(0f, 1f)
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Transparent,
                        0.45f to Color(0xFF02070E).copy(alpha = (closure * 0.42f).coerceIn(0f, 1f)),
                        0.82f to Color(0xFF010409).copy(alpha = (edgeAlpha * 0.92f).coerceIn(0f, 1f)),
                        1.0f to Color.Black.copy(alpha = edgeAlpha)
                    ),
                    center = Offset(w * 0.5f, h * 0.48f),
                    radius = tunnelRadius
                )
            )

            // 3. Heavy top & bottom feathered eyelid curtains closing over the viewport
            val lidReach = (closure * 0.62f).coerceIn(0f, 0.62f)
            val feather = 0.22f
            val topSolid = (lidReach - feather * 0.55f).coerceAtLeast(0f)
            val topEnd = (lidReach + feather * 0.65f).coerceAtMost(1f)
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Black,
                        topSolid to Color.Black.copy(alpha = (0.88f + closure * 0.12f).coerceAtMost(1f)),
                        topEnd to Color.Transparent
                    ),
                    startY = 0f,
                    endY = h
                )
            )
            val botSolid = (1f - lidReach + feather * 0.55f).coerceAtMost(1f)
            val botStart = (1f - lidReach - feather * 0.65f).coerceAtLeast(0f)
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        botStart to Color.Transparent,
                        botSolid to Color.Black.copy(alpha = (0.88f + closure * 0.12f).coerceAtMost(1f)),
                        1.0f to Color.Black
                    ),
                    startY = 0f,
                    endY = h
                )
            )

            // 4. Final full-screen pitch-black seal so the cut into Step 9 is 100% seamless
            val blackoutVeil = smoothstep((closure - 0.76f) / 0.22f)
            if (blackoutVeil > 0.005f) {
                drawRect(color = Color.Black.copy(alpha = blackoutVeil))
            }
        }
    }
}

@Composable
private fun AnimatedStarbornTitleCard(
    wordmarkPainter: Painter,
    progress: Float,
    contentAlpha: Float,
    suppressFlashes: Boolean,
    modifier: Modifier = Modifier
) {
    val auraTransition = rememberInfiniteTransition(label = "title_card_aura")
    val auraPulse by auraTransition.animateFloat(
        initialValue = 0.82f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "title_aura_pulse"
    )
    val p = progress.coerceIn(0f, 1f)
    val smoothProgress = FastOutSlowInEasing.transform(p)

    // Slow 3D orbital pull-back + gentle diagonal drift across the 29.2-second title sequence.
    val backdropScale = lerp(1.105f, 1.01f, p)
    val backdropDriftXDp = lerp(-7f, 7f, p)
    val backdropDriftYDp = lerp(12f, -9f, p)

    // Bring the title up from 3.2 to 10.2 seconds,
    // then leave the star visible after the letters dissolve.
    val rawEnter = ((p - 0.110f) / 0.240f).coerceIn(0f, 1f)
    val smoothEnter = rawEnter * rawEnter * (3f - 2f * rawEnter)
    val wordmarkEnter = Math.pow(smoothEnter.toDouble(), 1.35).toFloat()
    val rawExit = ((p - 0.736f) / 0.182f).coerceIn(0f, 1f)
    val wordmarkExit = 1f - (rawExit * rawExit * (3f - 2f * rawExit))
    val wordmarkAlpha = (wordmarkEnter * wordmarkExit).coerceIn(0f, 1f)
    val logoScale = lerp(0.94f, 1.045f, smoothProgress)

    // Crest harmonic luminescence right around the 20-second D-add9 musical climax (progress ~ 0.685).
    val climaxDelta = (p - 0.685f) / 0.15f
    val climaxCrest = kotlin.math.exp((-climaxDelta * climaxDelta).toDouble()).toFloat()

    BoxWithConstraints(
        modifier = modifier
            .background(Color(0xFF02040A)),
        contentAlignment = Alignment.Center
    ) {
        val isPortrait = maxHeight > maxWidth * 1.05f
        val logoWidthFrac = if (isPortrait) 0.93f else 0.72f
        val logoMaxWidthDp = 660.dp
        val logoOffsetYDp = -10f
        val logoAspectRatio = wordmarkPainter.intrinsicSize.width / wordmarkPainter.intrinsicSize.height
        val starCenterX = 0.974f
        val starCenterY = 0.354f
        val spaceBackdropPath = if (isPortrait) {
            "images/cinematics/intro_title_space_backdrop_portrait.webp"
        } else {
            "images/cinematics/intro_title_space_backdrop.webp"
        }
        val spaceBackdropPainter = rememberAssetPainter(
            spaceBackdropPath,
            fallback = ColorPainter(Color(0xFF02040A)),
            async = false
        )

        Image(
            painter = spaceBackdropPainter,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = contentAlpha
                    scaleX = backdropScale
                    scaleY = backdropScale
                    translationX = backdropDriftXDp.dp.toPx()
                    translationY = backdropDriftYDp.dp.toPx()
                }
        )

        Canvas(modifier = Modifier.fillMaxSize().graphicsLayer { alpha = contentAlpha }) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.47f
            val maxDim = maxOf(size.width, size.height)
            val baseLogoW = minOf(size.width * logoWidthFrac, logoMaxWidthDp.toPx())
            val scaledLogoW = baseLogoW * logoScale
            val scaledLogoH = (baseLogoW / logoAspectRatio) * logoScale
            val starY = size.height * 0.5f + logoOffsetYDp.dp.toPx() +
                (starCenterY - 0.5f) * scaledLogoH

            // Subtle outer edge vignette while keeping the center obsidian completely unbanded.
            drawRect(
                brush = Brush.radialGradient(
                    0.0f to Color.Transparent,
                    0.58f to Color.Transparent,
                    1.0f to Color.Black.copy(alpha = 0.48f),
                    center = Offset(cx, cy),
                    radius = maxDim * 0.72f
                )
            )

            // Beat 1 & Beat 4: Planetary limb aurora awakening (0.8s..5.5s) + Sealed Sky orbital shield shimmer (9.8s..13.6s).
            if (!suppressFlashes) {
                val limbAurora = FastOutSlowInEasing.transform(((p - 0.02f) / 0.16f).coerceIn(0f, 1f)) *
                    (1f - ((p - 0.84f) / 0.14f).coerceIn(0f, 1f))
                val shieldBell = kotlin.math.sin((((p - 0.335f) / 0.130f).coerceIn(0f, 1f) * Math.PI)).toFloat()
                val planetRadius = size.width * (if (isPortrait) 0.92f else 0.62f)
                val planetCenterY = size.height * (if (isPortrait) 0.82f else 0.80f) + planetRadius
                if (limbAurora > 0.01f) {
                    drawRect(
                        brush = Brush.radialGradient(
                            0.0f to Color(0xFF42D6FF).copy(alpha = 0.11f * limbAurora * auraPulse),
                            0.55f to Color(0xFF105282).copy(alpha = 0.06f * limbAurora),
                            1.0f to Color.Transparent,
                            center = Offset(cx, size.height * 0.88f),
                            radius = size.width * 0.62f
                        )
                    )
                }
                if (shieldBell > 0.01f) {
                    val arcTopLeft = Offset(cx - planetRadius, planetCenterY - planetRadius)
                    val arcSize = androidx.compose.ui.geometry.Size(planetRadius * 2f, planetRadius * 2f)
                    drawArc(
                        color = Color(0xFF7BE8FF).copy(alpha = 0.28f * shieldBell),
                        startAngle = 242f,
                        sweepAngle = 56f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.4.dp.toPx())
                    )
                    val outerR = planetRadius + 9.dp.toPx()
                    drawArc(
                        color = Color(0xFFFFD884).copy(alpha = 0.16f * shieldBell),
                        startAngle = 248f,
                        sweepAngle = 44f,
                        useCenter = false,
                        topLeft = Offset(cx - outerR, planetCenterY - outerR),
                        size = androidx.compose.ui.geometry.Size(outerR * 2f, outerR * 2f),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 0.9.dp.toPx())
                    )
                    for (deg in listOf(252.0, 264.0, 276.0, 288.0)) {
                        val rad = Math.toRadians(deg)
                        val nx = cx + (outerR * kotlin.math.cos(rad)).toFloat()
                        val ny = planetCenterY + (outerR * kotlin.math.sin(rad)).toFloat()
                        drawCircle(
                            color = Color(0xFFA8F0FF).copy(alpha = 0.45f * shieldBell),
                            radius = 1.8.dp.toPx(),
                            center = Offset(nx, ny)
                        )
                    }
                }
            }

            // Living cosmic cyan + warm amber-gold harmonic bloom synced to the stinger climax.
            val cyanBloomAlpha = (0.08f + 0.13f * climaxCrest) * auraPulse * wordmarkAlpha
            val goldBloomAlpha = (0.07f + 0.14f * climaxCrest) * auraPulse * wordmarkAlpha
            drawRect(
                brush = Brush.radialGradient(
                    0.0f to Color(0xFF38C6FF).copy(alpha = cyanBloomAlpha),
                    0.42f to Color(0xFF134B7A).copy(alpha = cyanBloomAlpha * 0.42f),
                    0.78f to Color(0xFF071B33).copy(alpha = cyanBloomAlpha * 0.12f),
                    1.0f to Color.Transparent,
                    center = Offset(cx, cy),
                    radius = maxDim * (0.44f + 0.07f * climaxCrest)
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    0.0f to Color(0xFFFFCA62).copy(alpha = goldBloomAlpha),
                    0.50f to Color(0xFFFFB347).copy(alpha = goldBloomAlpha * 0.32f),
                    1.0f to Color.Transparent,
                    center = Offset(cx, cy),
                    radius = maxDim * (0.24f + 0.06f * climaxCrest)
                )
            )

            // Three-plane monotonic parallax twinkling stars & rising stardust motes (zero wrap resets).
            for (i in 0 until 68) {
                val plane = when {
                    i % 6 == 0 -> 2 // Foreground rising harmonic embers
                    i % 3 == 0 -> 1 // Mid-space parallax stars
                    else -> 0       // Deep-field stars
                }
                val sxBase = ((i * 131 + 47) % 1000) / 1000f
                val syBase = ((i * 197 + 83) % 1000) / 1000f
                val totalDriftY = when (plane) {
                    2 -> 0.36f * p
                    1 -> 0.13f * p
                    else -> 0.048f * p
                }
                val totalDriftX = when (plane) {
                    2 -> 0.0f
                    1 -> 0.022f * p
                    else -> 0.009f * p
                }
                val syNorm = if (!suppressFlashes) ((syBase - totalDriftY) + 2f) % 1f else syBase
                val sxNorm = if (!suppressFlashes && plane == 2) {
                    (sxBase + 0.015f * kotlin.math.sin((p * 18.85f + i).toDouble()).toFloat()).coerceIn(0.02f, 0.98f)
                } else ((sxBase + totalDriftX) % 1f)
                val twinkle = if (suppressFlashes) 0.65f
                else 0.32f + 0.68f * (0.5f + 0.5f * kotlin.math.sin((p * 37.70f + i * 1.71f).toDouble()).toFloat())
                val r = when (plane) {
                    2 -> (1.35f + (i % 2) * 0.45f).dp.toPx()
                    1 -> 0.95f.dp.toPx()
                    else -> (0.58f + (i % 3) * 0.26f).dp.toPx()
                }
                val col = when {
                    plane == 2 && i % 12 == 0 -> Color(0xFFFFDE8A)
                    plane == 2 -> Color(0xFF8BE8FF)
                    i % 5 == 0 -> Color(0xFFFFE29A)
                    i % 3 == 0 -> Color(0xFF9BEBFF)
                    else -> Color(0xFFEAF6FF)
                }
                val baseAlpha = when (plane) {
                    2 -> 0.50f + 0.16f * climaxCrest
                    1 -> 0.48f
                    else -> 0.38f
                }
                drawCircle(
                    color = col.copy(alpha = (twinkle * baseAlpha).coerceIn(0f, 0.85f)),
                    radius = r,
                    center = Offset(sxNorm * size.width, syNorm * size.height)
                )
            }

            // Beat 3 (6.4s..7.4s) & Beat 5b (15.6s..16.6s): Delicate cosmic shooting stars.
            if (!suppressFlashes) {
                fun drawMeteor(tStart: Float, tDur: Float, x0: Float, y0: Float, x1: Float, y1: Float, tint: Color) {
                    val mt = (p - tStart) / tDur
                    if (mt in 0f..1f) {
                        val headT = FastOutSlowInEasing.transform(mt)
                        val tailT = (headT - 0.28f).coerceAtLeast(0f)
                        val env = kotlin.math.sin(mt.toDouble() * Math.PI).toFloat()
                        val hx = lerp(x0, x1, headT) * size.width
                        val hy = lerp(y0, y1, headT) * size.height
                        val tx = lerp(x0, x1, tailT) * size.width
                        val ty = lerp(y0, y1, tailT) * size.height
                        drawLine(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    tint.copy(alpha = 0.45f * env),
                                    Color.White.copy(alpha = 0.85f * env)
                                ),
                                start = Offset(tx, ty),
                                end = Offset(hx, hy)
                            ),
                            start = Offset(tx, ty),
                            end = Offset(hx, hy),
                            strokeWidth = 1.6.dp.toPx()
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.90f * env),
                            radius = 1.9.dp.toPx(),
                            center = Offset(hx, hy)
                        )
                    }
                }
                drawMeteor(0.220f, 0.036f, 0.14f, 0.15f, 0.36f, 0.24f, Color(0xFF8BE8FF))
                drawMeteor(0.535f, 0.036f, 0.86f, 0.63f, 0.65f, 0.72f, Color(0xFFFFDE8A))

                // Beat 5a (14.0s..17.2s): Distant answering Chime-signal star rings in upper-right space.
                val sigCenter = Offset(size.width * 0.78f, size.height * 0.21f)
                for ((ringStart, maxR) in listOf(0.478f to 36.dp.toPx(), 0.506f to 44.dp.toPx())) {
                    val rt = (p - ringStart) / 0.075f
                    if (rt in 0f..1f) {
                        val eased = FastOutSlowInEasing.transform(rt)
                        val rAlpha = (1f - rt) * kotlin.math.sin((rt.coerceAtMost(0.35f) / 0.35f) * Math.PI / 2.0).toFloat()
                        drawCircle(
                            color = Color(0xFF9BEBFF).copy(alpha = 0.38f * rAlpha),
                            radius = 2.dp.toPx() + maxR * eased,
                            center = sigCenter,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.1.dp.toPx())
                        )
                    }
                }
                if (p in 0.470f..0.590f) {
                    val starGlow = kotlin.math.sin(((p - 0.470f) / 0.120f) * Math.PI).toFloat()
                    drawCircle(
                        color = Color(0xFFFFE8A8).copy(alpha = 0.78f * starGlow),
                        radius = 2.4.dp.toPx(),
                        center = sigCenter
                    )
                }
            }

            // Beat 6 (17.6s..22.8s): Symmetric expanding climax light sweep centered on screen width
            // so left and right wings extend equally through both sides of the wordmark.
            if (!suppressFlashes && p in 0.602f..0.785f && wordmarkAlpha > 0.02f) {
                val expandT = FastOutSlowInEasing.transform(((p - 0.602f) / 0.125f).coerceIn(0f, 1f))
                val fadeEnv = kotlin.math.sin((((p - 0.602f) / 0.183f).coerceIn(0f, 1f) * Math.PI)).toFloat()
                val flareHalfW = size.width * 0.56f * expandT
                if (flareHalfW > 2f) {
                    val flareAlpha = (0.50f * fadeEnv * auraPulse * wordmarkAlpha).coerceIn(0f, 0.52f)
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xFF7BE8FF).copy(alpha = flareAlpha * 0.80f),
                                Color(0xFFFFE6A3).copy(alpha = (flareAlpha * 1.25f).coerceAtMost(0.65f)),
                                Color(0xFF7BE8FF).copy(alpha = flareAlpha * 0.80f),
                                Color.Transparent
                            ),
                            startX = cx - flareHalfW,
                            endX = cx + flareHalfW
                        ),
                        start = Offset(cx - flareHalfW, starY),
                        end = Offset(cx + flareHalfW, starY),
                        strokeWidth = 2.4.dp.toPx()
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .widthIn(max = minOf(maxWidth * logoWidthFrac, logoMaxWidthDp))
                .fillMaxWidth()
                .aspectRatio(logoAspectRatio)
                .graphicsLayer {
                    scaleX = logoScale
                    scaleY = logoScale
                    translationY = logoOffsetYDp.dp.toPx()
                }
        ) {
            Image(
                painter = wordmarkPainter,
                contentDescription = "Hold the Stars",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = wordmarkAlpha * contentAlpha }
            )

            // The glint tracks the gold star beside the final letter. It ignites at the
            // 20s climax, pulses at the grace chime, and lingers as the lettering fades.
            if (!suppressFlashes && p >= 0.595f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val starX = size.width * starCenterX
                    val starY = size.height * starCenterY

                    val igniteIn = FastOutSlowInEasing.transform(((p - 0.595f) / 0.085f).coerceIn(0f, 1f))
                    val climaxPeak = if (p in 0.595f..0.770f) {
                        kotlin.math.sin(((p - 0.595f) / 0.175f) * Math.PI).toFloat()
                    } else 0f
                    val gracePulse = if (p in 0.822f..0.888f) {
                        kotlin.math.sin(((p - 0.822f) / 0.066f) * Math.PI).toFloat() * 0.35f
                    } else 0f
                    val solitaryHold = 0.58f + 0.42f * climaxPeak + gracePulse
                    val rawStarExit = ((p - 0.905f) / 0.088f).coerceIn(0f, 1f)
                    val starFadeOut = 1f - (rawStarExit * rawStarExit * (3f - 2f * rawStarExit))
                    val glint = (igniteIn * solitaryHold * starFadeOut).coerceIn(0f, 1f)

                    if (glint > 0.01f) {
                        val armH = (12f + 26f * glint).dp.toPx()
                        val armV = (9f + 19f * glint).dp.toPx()
                        drawCircle(
                            brush = Brush.radialGradient(
                                0.0f to Color.White.copy(alpha = 0.88f * glint),
                                0.45f to Color(0xFFFFE6A3).copy(alpha = 0.44f * glint),
                                1.0f to Color.Transparent,
                                center = Offset(starX, starY),
                                radius = (12f + 14f * glint).dp.toPx()
                            ),
                            radius = (12f + 14f * glint).dp.toPx(),
                            center = Offset(starX, starY)
                        )
                        drawLine(
                            brush = Brush.horizontalGradient(
                                listOf(Color.Transparent, Color.White.copy(alpha = 0.90f * glint), Color.Transparent),
                                startX = starX - armH,
                                endX = starX + armH
                            ),
                            start = Offset(starX - armH, starY),
                            end = Offset(starX + armH, starY),
                            strokeWidth = 1.8.dp.toPx()
                        )
                        drawLine(
                            brush = Brush.verticalGradient(
                                listOf(Color.Transparent, Color(0xFFFFE8AD).copy(alpha = 0.84f * glint), Color.Transparent),
                                startY = starY - armV,
                                endY = starY + armV
                            ),
                            start = Offset(starX, starY - armV),
                            end = Offset(starX, starY + armV),
                            strokeWidth = 1.6.dp.toPx()
                        )
                    }
                }
            }
        }
    }
}



@Composable
fun ShopGreetingOverlay(
    greeting: ShopGreetingUi,
    onChoice: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val skyAccent = com.example.starborn.ui.components.StarbornDialogTokens.Sky
    val goldAccent = com.example.starborn.ui.components.StarbornDialogTokens.Gold
    val creamText = com.example.starborn.ui.components.StarbornDialogTokens.Cream
    val bodyText = com.example.starborn.ui.components.StarbornDialogTokens.BodyText
    val mutedText = com.example.starborn.ui.components.StarbornDialogTokens.Muted

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp)
                .heightIn(max = 620.dp),
            shape = RoundedCornerShape(22.dp),
            color = Color.Transparent,
            shadowElevation = 20.dp,
            border = BorderStroke(1.2.dp, goldAccent.copy(alpha = 0.52f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                com.example.starborn.ui.components.StarbornDialogTokens.MidnightTop.copy(alpha = 0.97f),
                                com.example.starborn.ui.components.StarbornDialogTokens.MidnightBottom.copy(alpha = 0.99f)
                            )
                        )
                    )
            ) {
                com.example.starborn.ui.components.StarbornDialogHairline(
                    tone = com.example.starborn.ui.components.StarbornDialogTone.GOLD
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        greeting.portraitPath?.let { portrait ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFF07111D),
                                border = BorderStroke(1.2.dp, goldAccent.copy(alpha = 0.58f)),
                                shadowElevation = 4.dp,
                                modifier = Modifier.size(62.dp)
                            ) {
                                Image(
                                    painter = rememberAssetPainter(portrait, fallback = painterResource(R.drawable.shop_icon)),
                                    contentDescription = greeting.shopName,
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "MERCHANT",
                                color = goldAccent,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.4.sp
                                )
                            )
                            Text(
                                text = greeting.shopName,
                                color = creamText,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF0A1625),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.11f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .fillMaxHeight()
                                    .background(goldAccent.copy(alpha = 0.80f))
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 13.dp, vertical = 11.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                greeting.lines.forEach { line ->
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        line.speaker?.takeIf { it.isNotBlank() }?.let { speaker ->
                                            Text(
                                                text = speaker,
                                                color = skyAccent,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                        }
                                        Text(
                                            text = line.text,
                                            color = bodyText,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 15.5.sp,
                                                lineHeight = 22.sp
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "OPTIONS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = com.example.starborn.ui.theme.OxaniumFont,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp
                                ),
                                color = mutedText
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(1.dp)
                                    .background(Brush.horizontalGradient(listOf(goldAccent.copy(alpha = 0.35f), Color.Transparent)))
                            )
                        }
                        greeting.choices.forEach { choice ->
                            val isOpenShop = choice.action == ShopDialogueAction.ENTER_SHOP
                            val isLeave = choice.action == ShopDialogueAction.LEAVE
                            val isDoneSmalltalk = !choice.enabled && choice.action == ShopDialogueAction.SMALLTALK
                            val rowTint = when {
                                isOpenShop -> goldAccent
                                isLeave -> mutedText
                                isDoneSmalltalk -> skyAccent.copy(alpha = 0.45f)
                                else -> skyAccent
                            }
                            Surface(
                                onClick = { onChoice(choice.id) },
                                enabled = choice.enabled,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(13.dp),
                                color = when {
                                    isOpenShop -> goldAccent.copy(alpha = 0.16f)
                                    isLeave -> Color(0xFF0A1421)
                                    isDoneSmalltalk -> Color.White.copy(alpha = 0.03f)
                                    else -> Color(0xFF0D1D30)
                                },
                                border = BorderStroke(
                                    if (isOpenShop) 1.2.dp else 1.dp,
                                    when {
                                        isOpenShop -> goldAccent.copy(alpha = 0.72f)
                                        isLeave -> Color.White.copy(alpha = 0.16f)
                                        isDoneSmalltalk -> skyAccent.copy(alpha = 0.16f)
                                        else -> skyAccent.copy(alpha = 0.38f)
                                    }
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = when {
                                            isOpenShop -> "◈"
                                            isLeave -> "←"
                                            else -> "▸"
                                        },
                                        color = rowTint,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = choice.label,
                                        color = when {
                                            isOpenShop -> creamText
                                            isDoneSmalltalk -> mutedText.copy(alpha = 0.55f)
                                            isLeave -> mutedText
                                            else -> bodyText
                                        },
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = if (isOpenShop) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isDoneSmalltalk) {
                                        Text(
                                            text = "✓",
                                            color = skyAccent.copy(alpha = 0.58f),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


private data class UiFxBurst(
    val id: Long,
    val label: String,
    val color: Color
)

@Composable
private fun CraftingFxOverlay(
    bursts: List<UiFxBurst>,
    onExpired: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        bursts.forEach { burst ->
            GenericFxBurstView(burst = burst, onExpired = onExpired)
        }
    }
}

@Composable
private fun GenericFxBurstView(
    burst: UiFxBurst,
    onExpired: (Long) -> Unit
) {
    val radius = remember { CoreAnimatable(0f) }
    val alpha = remember { CoreAnimatable(1f) }

    LaunchedEffect(burst.id) {
        radius.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 420)
        )
        alpha.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 220, delayMillis = 200)
        )
        onExpired(burst.id)
    }

    AnimatedVisibility(visible = alpha.value > 0.01f) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier
                .fillMaxSize()
                .padding(96.dp)
            ) {
                val maxRadius = size.minDimension / 2f
                drawCircle(
                    color = burst.color.copy(alpha = alpha.value * 0.45f),
                    radius = maxRadius * radius.value
                )
            }
            Text(
                text = burst.label,
                color = burst.color.copy(alpha = alpha.value),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.background(Color.Black.copy(alpha = 0.4f)).padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}

private data class FxVisualInfo(val label: String, val color: Color)

private fun fxVisualInfo(fxId: String): FxVisualInfo {
    val normalized = fxId.trim().lowercase(Locale.getDefault())
    return when (normalized) {
        "electric_sparks" -> FxVisualInfo("⚡ Conduit Grounded", Color(0xFF80D8FF))
        else -> FxVisualInfo(
            label = normalized.replace('_', ' ').replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() },
            color = Color(0xFF90CAF9)
        )
    }
}
