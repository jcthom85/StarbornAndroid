package com.example.starborn.feature.exploration.viewmodel

import com.example.starborn.domain.audio.World2Sound
import com.example.starborn.domain.audio.SoundPulse
import com.example.starborn.domain.audio.World2Cues
import com.example.starborn.feature.combat.presentation.silenceRetryCheckpoint

import com.example.starborn.feature.exploration.presentation.astraConversationChapter
import com.example.starborn.feature.exploration.presentation.astraFacility
import com.example.starborn.feature.exploration.presentation.eligibleAstraPairScenes
import com.example.starborn.feature.exploration.presentation.isAstraPairHeard
import com.example.starborn.feature.exploration.presentation.resolveRoomDescription
import com.example.starborn.feature.exploration.presentation.resolveRoomBackground
import com.example.starborn.feature.exploration.presentation.inspectionReceiptKey

import com.example.starborn.feature.exploration.presentation.hasModalScene
import com.example.starborn.domain.tutorial.OpeningEquipmentGuide

import com.example.starborn.domain.model.forEncounterRoom
import com.example.starborn.feature.exploration.viewmodel.helpers.*

import com.example.starborn.domain.session.AstraTravel
import com.example.starborn.core.DefaultDispatcherProvider
import com.example.starborn.core.DispatcherProvider
import com.example.starborn.data.assets.WorldAssetDataSource
import com.example.starborn.data.local.Theme
import com.example.starborn.data.local.ThemeStyle
import com.example.starborn.data.local.UserSettings
import com.example.starborn.data.local.GameSettingsStore
import com.example.starborn.data.repository.QuestRepository
import com.example.starborn.data.repository.ShopRepository
import com.example.starborn.data.repository.ThemeRepository
import com.example.starborn.domain.audio.AudioCommand
import com.example.starborn.domain.audio.AudioCueType
import com.example.starborn.domain.audio.AudioRouter
import com.example.starborn.domain.audio.VoiceoverController
import com.example.starborn.domain.cinematic.CinematicScene
import com.example.starborn.domain.cinematic.CinematicCoordinator
import com.example.starborn.domain.cinematic.CinematicPlaybackState
import com.example.starborn.domain.cinematic.CinematicStepType
import com.example.starborn.domain.combat.CombatFormulas
import com.example.starborn.domain.combat.EncounterCoordinator
import com.example.starborn.domain.combat.EncounterDescriptor
import com.example.starborn.domain.combat.EncounterEnemyInstance
import com.example.starborn.domain.crafting.CraftingOutcome
import com.example.starborn.domain.crafting.CraftingService
import com.example.starborn.domain.dialogue.DialogueService
import com.example.starborn.domain.dialogue.DialogueTriggerParser
import com.example.starborn.domain.dialogue.DialogueSession
import com.example.starborn.domain.event.AudioLayerCommandSpec
import com.example.starborn.domain.event.EventHooks
import com.example.starborn.domain.event.EventManager
import com.example.starborn.domain.event.EventPayload
import com.example.starborn.domain.fishing.FishingService
import com.example.starborn.domain.inventory.GearRules
import com.example.starborn.domain.inventory.InventoryService
import com.example.starborn.domain.inventory.ItemUseController
import com.example.starborn.domain.inventory.ItemUseResult
import com.example.starborn.domain.inventory.normalizeLootItemId
import com.example.starborn.domain.leveling.LevelUpSummary
import com.example.starborn.domain.leveling.LevelingManager
import com.example.starborn.domain.milestone.MilestoneEvent
import com.example.starborn.domain.milestone.MilestoneRuntimeManager
import com.example.starborn.domain.movement.EnemyMovementManager
import com.example.starborn.domain.movement.EnemyMovementCatalog
import com.example.starborn.domain.movement.EnemyMovementParty
import com.example.starborn.domain.movement.MAX_ACTIVE_ENEMY_PARTIES_PER_ROOM
import com.example.starborn.domain.movement.EnemyMovementEvent
import com.example.starborn.domain.movement.EnemyRespawnRules
import com.example.starborn.domain.model.BlockedDirection
import com.example.starborn.domain.model.ContainerAction
import com.example.starborn.domain.model.DialogueLine
import com.example.starborn.domain.model.EventAction
import com.example.starborn.domain.model.EventReward
import com.example.starborn.domain.model.GameEvent
import com.example.starborn.domain.model.GenericAction
import com.example.starborn.domain.model.Item
import com.example.starborn.domain.model.Quest
import com.example.starborn.domain.model.QuestReward
import com.example.starborn.domain.model.Player
import com.example.starborn.domain.model.Equipment
import com.example.starborn.domain.model.Enemy
import com.example.starborn.domain.model.Hub
import com.example.starborn.domain.model.World
import com.example.starborn.domain.model.Requirement
import com.example.starborn.domain.model.RestStopAction
import com.example.starborn.domain.model.Room
import com.example.starborn.domain.combat.encounterDescriptor
import com.example.starborn.domain.model.RoomAction
import com.example.starborn.domain.model.ShopAction
import com.example.starborn.domain.model.ShopDefinition
import com.example.starborn.domain.model.Skill
import com.example.starborn.domain.model.SkillTreeDefinition
import com.example.starborn.domain.model.SkillTreeNode
import com.example.starborn.domain.model.TinkeringAction
import com.example.starborn.domain.model.ToggleAction
import com.example.starborn.domain.model.TravelAction
import com.example.starborn.domain.model.TuningPuzzle
import com.example.starborn.domain.model.TuningPuzzleAction
import com.example.starborn.domain.model.actionKey
import com.example.starborn.domain.prompt.UIPromptManager
import com.example.starborn.domain.prompt.TutorialPrompt
import com.example.starborn.domain.prompt.ItemBatchGrantedPrompt
import com.example.starborn.domain.prompt.ItemGrantedPrompt
import com.example.starborn.domain.quest.QuestJournalEntry
import com.example.starborn.domain.quest.QuestLogEntry
import com.example.starborn.domain.quest.visibleTasks
import com.example.starborn.domain.quest.QuestRuntimeManager
import com.example.starborn.domain.quest.QuestRuntimeState
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.domain.session.GameSessionStore
import com.example.starborn.domain.session.SessionSaveRepository
import com.example.starborn.domain.session.GameSessionSlotInfo
import com.example.starborn.domain.tutorial.TutorialEntry
import com.example.starborn.domain.tutorial.TutorialRuntimeState
import com.example.starborn.domain.tutorial.TutorialRuntimeManager
import com.example.starborn.domain.theme.EnvironmentThemeManager
import com.example.starborn.domain.telemetry.NoOpPlaytestTelemetry
import com.example.starborn.domain.telemetry.PlaytestTelemetry
import com.example.starborn.feature.fishing.viewmodel.FishingResultPayload
import com.example.starborn.feature.arcade.domain.ArcadeIds
import com.example.starborn.feature.arcade.domain.ArcadeService
import com.example.starborn.navigation.CombatResultPayload
import com.example.starborn.feature.mainmenu.SaveSlotSummary
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import kotlin.collections.ArrayDeque
import kotlin.math.abs
import kotlin.math.max
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val DEFAULT_PORTRAIT = "images/characters/communicator_portrait.png"
private const val LOG_TAG = "ExplorationVM"

// Fallback only. The real value is authored on the `new_game_fade_in` step in
// cinematics.json so the wake-up can be tuned without a rebuild.
private const val DEFAULT_NEW_GAME_FADE_MILLIS = 5000
private const val MILESTONE_BAND_LIMIT = 3
private const val FULL_MAP_COLUMNS = 16
private const val FULL_MAP_ROWS = 8
private const val DIALOGUE_MUSIC_FADE_OUT_MS = 1_600L
private const val DIALOGUE_MUSIC_BREATH_MS = 250L
private const val DIALOGUE_MUSIC_FADE_IN_MS = 1_500L
private const val EVENT_ANNOUNCEMENT_ACCENT = 0xFF7BE4FF
private const val STELLARIUM_GENERATOR_ROOM_ID = "mine_junction"
private const val STELLARIUM_ENV_ID = "mine"
private const val STELLARIUM_GENERATOR_ON_EVENT = "evt_mine_power_on"
private const val STELLARIUM_GENERATOR_OFF_EVENT = "evt_mine_power_off"
private const val STELLARIUM_GENERATOR_ON_MESSAGE_FALLBACK = "Power restored. Deep mine lighting online."
private const val STELLARIUM_GENERATOR_OFF_MESSAGE = "Power cut. Deep mine lighting offline."
private const val STELLARIUM_GENERATOR_OFF_ACCENT = 0xFFFF5252
private const val STELLARIUM_BREAKER_W_ROOM_ID = "mine_gas"
private const val STELLARIUM_BREAKER_E_ROOM_ID = "mine_sifter"
private const val STELLARIUM_SWITCHBACK_HUB_ROOM_ID = "mine_threshold"
private const val STELLARIUM_BREAKER_STATE_KEY = "breaker_on"
private const val STELLARIUM_BREAKER_ALERT_STATE_KEY = "breaker_alert_shown"
private const val STELLARIUM_BREAKER_FIRST_MESSAGE = "Power hums toward the hub."
private const val STELLARIUM_BREAKER_SECOND_MESSAGE = "You hear something loud in the next room."
private const val EXIT_KEY_SEPARATOR = "::"
private const val ENCOUNTER_CLEARED_STATE_PREFIX = "encounter_cleared:"
private const val BAG_TUTORIAL_ID = "bag_basics"
private const val GEAR_TUTORIAL_ID = "gear_equip_basics"
private const val PIT_ENTRY_ROOM_ID = "pit_L1_landing"
private val WORLD1_LOCKDOWN_MILESTONES = setOf("ms_w1_mq03_complete", "ms_w1_mq04_complete", "ms_w1_mq05_complete")
private val WORLD1_LOCKDOWN_ENTRY_ROOMS = setOf("echo_gap", "launch_access")



internal class SystemTutorialCoordinator(
    private val tutorialManager: TutorialRuntimeManager,
    private val scope: CoroutineScope,
    private val tutorialsEnabled: () -> Boolean = { true }
) {
    fun play(sceneId: String?, context: String?, delayMs: Long = 0L, onComplete: () -> Unit): Boolean {
        if (!tutorialsEnabled()) {
            onComplete()
            return false
        }
        if (delayMs > 0L) {
            scope.launch {
                if (delayMs > 0L) {
                    delay(delayMs)
                }
                playNow(sceneId, context, onComplete)
            }
            return true
        }
        return playNow(sceneId, context, onComplete)
    }

    private fun playNow(sceneId: String?, context: String?, onComplete: () -> Unit): Boolean {
        // Settings can change while a system event is waiting to show its hint.
        if (!tutorialsEnabled()) {
            onComplete()
            return false
        }
        val normalizedScene = sceneId?.takeIf { it.isNotBlank() }
        if (normalizedScene != null) {
            val played = tutorialManager.playScript(
                scriptId = normalizedScene,
                allowDuplicates = false,
                fallbackContext = context,
                onComplete = onComplete
            )
            if (played) return true
        }
        val message = buildMessage(normalizedScene, context)
        val key = normalizedScene ?: buildKey(context)
        tutorialManager.showOnce(
            entry = TutorialEntry(
                key = key,
                context = context,
                message = message,
                metadata = mapOf("source" to "system")
            ),
            allowDuplicates = false,
            onDismiss = onComplete
        )
        return true
    }


    private fun buildMessage(sceneId: String?, context: String?): String {
        val formattedScene = sceneId?.let { formatSceneId(it) }
        val parts = mutableListOf<String>()
        parts += formattedScene?.let { "Tutorial: $it" } ?: "Tutorial"
        context?.takeIf { it.isNotBlank() }?.let { parts += it }
        return parts.filter { it.isNotBlank() }.joinToString("\n").ifBlank { "Tutorial available" }
    }

    private fun buildKey(context: String?): String {
        return context?.takeIf { it.isNotBlank() }
            ?.lowercase(Locale.getDefault())
            ?.let { "system:$it" }
            ?: "system_tutorial"
    }

    private fun formatSceneId(sceneId: String): String =
        sceneId.replace('_', ' ').replaceFirstChar { char ->
            if (char.isLowerCase()) char.titlecase(Locale.getDefault()) else char.toString()
        }
}

class ExplorationController(
    private val worldAssets: WorldAssetDataSource,
    private val sessionStore: GameSessionStore,
    private val dialogueService: DialogueService,
    private val inventoryService: InventoryService,
    private val craftingService: CraftingService,
    private val cinematicCoordinator: CinematicCoordinator,
    private val questRepository: QuestRepository,
    private val questRuntimeManager: QuestRuntimeManager,
    private val milestoneManager: MilestoneRuntimeManager,
    private val audioRouter: AudioRouter,
    private val voiceoverController: VoiceoverController,
    private val shopRepository: ShopRepository,
    private val themeRepository: ThemeRepository,
    private val environmentThemeManager: EnvironmentThemeManager,
    private val levelingManager: LevelingManager,
    private val tutorialManager: TutorialRuntimeManager,
    private val promptManager: UIPromptManager,
    private val fishingService: FishingService,
    private val saveRepository: SessionSaveRepository,
    private val encounterCoordinator: EncounterCoordinator,
    private val userSettingsStore: GameSettingsStore,
    eventDefinitions: List<GameEvent>,
    bootstrapCinematics: List<String> = emptyList(),
    bootstrapActions: List<String> = emptyList(),
    private val dispatchers: DispatcherProvider = DefaultDispatcherProvider,
    private val telemetry: PlaytestTelemetry = NoOpPlaytestTelemetry,
    private val dialogueTriggerBinder: (((String) -> Boolean)?) -> Unit = {},
    private val isBurgQuestSession: Boolean = false,
    parentScope: CoroutineScope = CoroutineScope(kotlinx.coroutines.Dispatchers.Main.immediate),
    private val hubMenu: Boolean = false
) : AutoCloseable {
    val viewModelScope = CoroutineScope(parentScope.coroutineContext + kotlinx.coroutines.SupervisorJob(parentScope.coroutineContext[Job]))
    private val arcadeService = ArcadeService(sessionStore, inventoryService)
    private val explorationXpAwarder by lazy {
        com.example.starborn.domain.leveling.ExplorationXpAwarder(
            sessionStore, levelingManager,
            worldAssets.loadProgressionData() ?: com.example.starborn.domain.leveling.ProgressionData()
        )
    }

    private val eventsById: Map<String, GameEvent> = eventDefinitions.associateBy { it.id }
    // The exploration destination is composed before its queued cinematic is promoted to UI state.
    // Keep its very first frame black so the starting room cannot flash behind the intro.
    private val startWithBlackScreen: Boolean = bootstrapActions.any {
        it.equals("new_game_spawn_player_and_fade", ignoreCase = true)
    }
    private val _uiState = MutableStateFlow(
        ExplorationUiState(
            forceBlackScreen = startWithBlackScreen,
            isBurgQuestSession = isBurgQuestSession
        )
    )
    val uiState: StateFlow<ExplorationUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<ExplorationEvent>()
    val events: SharedFlow<ExplorationEvent> = _events.asSharedFlow()

    private var charactersById: Map<String, Player> = emptyMap()
    private var skillsById: Map<String, Skill> = emptyMap()
    private var enemyById: Map<String, Enemy> = emptyMap()
    private var enemyTierById: Map<String, String> = emptyMap()
    private var merchantShopByDialogueName: Map<String, String> = emptyMap()
    private var npcDialogueNameByKey: Map<String, String> = emptyMap()
    private var skillTreesByCharacter: Map<String, SkillTreeDefinition> = emptyMap()
    private var tutorialsEnabled: Boolean = true
    private var pendingInitialQuestPresentation: String? = null
    private val itemUseController = ItemUseController(
        inventoryService = inventoryService,
        craftingService = craftingService,
        sessionStore = sessionStore,
        charactersProvider = { charactersById },
        skillNodesProvider = { healthSkillNodes }
    )
    private val stageTutorialKeys: MutableSet<String> = mutableSetOf()
    private val inventoryAddListener: (String, Int) -> Unit = { itemId, _ ->
        handleItemAcquired(itemId)
    }
    private val systemTutorialCoordinator = SystemTutorialCoordinator(
        tutorialManager,
        scope = viewModelScope,
        tutorialsEnabled = { tutorialsEnabled }
    )
    private fun buildPreviewFromSnapshot(snapshot: Map<String, Int>): List<InventoryPreviewItemUi> {
        return snapshot
            .filterValues { it > 0 }
            .map { (id, qty) ->
                val item = inventoryService.itemDetail(id)
                val preparedMeal = item?.let { craftingService.isPreparedMeal(it.id) } ?: false
                InventoryPreviewItemUi(
                    id = item?.id ?: id,
                    name = item?.name ?: inventoryService.itemDisplayName(id),
                    quantity = qty,
                    type = item?.type ?: "misc",
                    description = item?.description,
                    effect = item?.effect,
                    equipment = item?.equipment,
                    combatOnly = item?.let { com.example.starborn.domain.inventory.FieldItemRules.isCombatOnly(it, preparedMeal) } ?: false,
                    isPreparedMeal = preparedMeal
                )
            }
            .sortedBy { it.name.lowercase(Locale.getDefault()) }
    }

    init {
        inventoryService.loadItems()
        inventoryService.addOnItemAddedListener(inventoryAddListener)
        dialogueTriggerBinder(::handleDialogueTrigger)
        cinematicCoordinator.setCallbacks()
        observeUserSettings()
    }

    private val eventManager = EventManager(
        events = eventDefinitions,
        sessionStore = sessionStore,
        eventHooks = EventHooks(
            onPlayCinematic = { sceneId, onComplete ->
                val normalizedScene = sceneId?.trim().orEmpty()

                // Special-case the Ollie intro: mark the meeting milestone but
                // don't auto-start the Jed quest until the player actually talks to Ollie.
                if (normalizedScene.equals("ollie_intro_scene", ignoreCase = true)) {
                    val complete: () -> Unit = {
                        onComplete()
                    }
                    val started = startSpecialCinematic(sceneId, complete) ||
                        startCinematic(sceneId, complete)
                    if (started) {
                        emitEvent(ExplorationEvent.PlayCinematic(sceneId))
                    } else {
                        val dialogueStarted = startImmediateDialogue("Ollie")
                        complete()
                        if (!dialogueStarted) {
                            postStatus("Ollie tries to get your attention, but something feels off.")
                        }
                    }
                    return@EventHooks
                }

                if (startSpecialCinematic(sceneId, onComplete)) {
                    if (!normalizedScene.equals("new_game_fade_in", ignoreCase = true)) {
                        emitEvent(ExplorationEvent.PlayCinematic(sceneId))
                    }
                    return@EventHooks
                }
                val started = cinematicCoordinator.play(sceneId) { onComplete() }
                if (started) {
                    if (!normalizedScene.equals("new_game_fade_in", ignoreCase = true)) {
                        emitEvent(ExplorationEvent.PlayCinematic(sceneId))
                    }
                    return@EventHooks
                }

                // Fallback for gather_broken_gear handoff scenes if cinematics are missing.
                if (applyFallbackCinematic(normalizedScene)) {
                    onComplete()
                    return@EventHooks
                }

                if (!sceneId.isNullOrBlank()) {
                    postStatus("Cinematic $sceneId is not available yet.")
                }
                onComplete()
            },
            onMessage = { message ->
                if (!isQuestCompletionStatusMessage(message)) {
                    postStatus(message)
                }
                val narrative = if (isQuestCompletionStatusMessage(message)) message.substringAfter("\n\n", "").trim() else message
                if (narrative.isNotBlank()) showNarration(narrative, tapToDismiss = true)
                emitEvent(ExplorationEvent.ShowMessage(message))
            },
            onReward = { reward ->
                handleReward(reward)
                emitEvent(ExplorationEvent.RewardGranted(reward))
            },
            onSetRoomState = { roomId, stateKey, value ->
                val applied = setRoomStateValue(roomId, stateKey, value)
                if (applied != null) {
                    val targetRoom = roomId ?: _uiState.value.currentRoom?.id
                    emitEvent(ExplorationEvent.RoomStateChanged(targetRoom, stateKey, applied))
                }
            },
            onToggleRoomState = { roomId, stateKey ->
                val newValue = toggleRoomStateValue(roomId, stateKey)
                if (newValue != null) {
                    val targetRoom = roomId ?: _uiState.value.currentRoom?.id
                    emitEvent(ExplorationEvent.RoomStateChanged(targetRoom, stateKey, newValue))
                }
            },
            onSpawnEncounter = { encounterId, roomId ->
                emitEvent(ExplorationEvent.SpawnEncounter(encounterId, roomId))
                enterEventEncounter(encounterId, roomId)
            },
            onGiveItem = { itemId, quantity ->
                oneTimeGiftMilestoneByItemId[itemId]?.let { milestone ->
                    val alreadyGifted = sessionStore.state.value.completedMilestones.contains(milestone)
                    val alreadyHas = inventoryService.hasItem(itemId, 1)
                    if (alreadyGifted || alreadyHas) {
                        RuntimeLog.debug(
                            LOG_TAG,
                            "Skipping duplicate one-time gift item: $itemId (milestone=$milestone gifted=$alreadyGifted has=$alreadyHas)"
                        )
                        return@EventHooks
                    }
                }
                inventoryService.addItem(itemId, quantity)
                sessionStore.setInventory(inventoryService.snapshot())
                val name = inventoryService.itemDisplayName(itemId)
                refreshCurrentRoomBlockedDirections()
                emitEvent(ExplorationEvent.ItemGranted(name, quantity))
                promptManager.enqueue(itemGrantedPrompt(itemId, quantity))
            },
            onTakeItem = { itemId, quantity ->
                val normalizedQuantity = quantity.coerceAtLeast(1)
                if (!inventoryService.hasItem(itemId, normalizedQuantity)) {
                    false
                } else {
                    val name = inventoryService.itemDisplayName(itemId)
                    inventoryService.removeItem(itemId, normalizedQuantity)
                    postStatus(if (itemId == "functional_cryo_inductor") "Used $normalizedQuantity x $name" else "Gave $normalizedQuantity x $name")
                    if (itemId == "functional_cryo_inductor") promptManager.enqueue(ItemGrantedPrompt(
                        itemName = name, quantity = normalizedQuantity, itemId = itemId,
                        category = "consumed", description = "Spent during calibration. Removed from inventory."))
                    refreshCurrentRoomBlockedDirections()
                    true
                }
            },
            onGiveXp = { amount ->
                if (amount > 0) {
                    explorationXpAwarder.award(amount)
                }
                postStatus("Gained $amount XP")
                emitEvent(ExplorationEvent.XpGained(amount))
            },
            onAdvanceQuest = { questId ->
                emitEvent(ExplorationEvent.QuestAdvanced(questId))
            },
            onQuestUpdated = {},
            onQuestTaskUpdated = { questId, taskId ->
                if (!questId.isNullOrEmpty() && !taskId.isNullOrEmpty()) {
                    questRuntimeManager.markTaskComplete(questId, taskId)
                }
            },
            onQuestStageAdvanced = { questId, stageId ->
                if (!questId.isNullOrEmpty() && !stageId.isNullOrEmpty()) {
                    questRuntimeManager.setStage(questId, stageId)
                }
            },
            onQuestStarted = { questId ->
                questId?.let {
                    telemetry.questStarted(it)
                    if (shouldDeferInitialQuestPresentation(it)) {
                        pendingInitialQuestPresentation = it
                    } else {
                        questRuntimeManager.recordQuestStarted(it)
                    }
                }
            },
            onQuestCompleted = { questId ->
                questId?.let(telemetry::questCompleted)
                handleEventQuestCompleted(questId)
            },
            onQuestFailed = { questId, reason ->
                questId?.let {
                    questRuntimeManager.markQuestFailed(it, reason)
                }
            },
            onBeginNode = { roomId ->
                roomId?.let { roomsById[it]?.let { room -> markDiscovered(room) } }
                emitEvent(ExplorationEvent.BeginNode(roomId))
            },
            onStartDialogue = { npcName ->
                startImmediateDialogue(npcName)
            },
            onSystemTutorial = { sceneId, context, delayMs, done ->
                val handled = systemTutorialCoordinator.play(sceneId, context, delayMs) { done() }
                if (handled) {
                    emitEvent(ExplorationEvent.TutorialRequested(sceneId, context))
                }
                handled
            },
            onMilestoneSet = { milestone ->
                if (milestone == "ms_game_complete") sessionStore.setRoomState("source_center", "ending_complete", true)
                if (milestone == "ms_credits_seen") saveCampaignCompletion()
                if (milestone.equals("ms_lights_out_complete", ignoreCase = true) ||
                    milestone.equals("ms_w1_mq01_fault_visible", ignoreCase = true)) {
                    finishInitialFade()
                }
                onWorld2Milestone(milestone)
                milestoneManager.handleMilestone(milestone, null)
                milestoneManager.applyEffectsFor(milestone)
                if (milestone in WORLD1_LOCKDOWN_MILESTONES) {
                    refreshCurrentRoomBlockedDirections()
                }

                itemPopupByMilestone[milestone]?.let { spec ->
                    promptManager.enqueue(
                        itemGrantedPrompt(
                            itemId = spec.itemId,
                            quantity = spec.quantity
                        )
                    )
                }
            },
            onNarration = { message, tapToDismiss ->
                showNarration(message, tapToDismiss)
                if (!tapToDismiss) {
                    postStatus(message)
                }
            },
            onSpawnGroundItem = { roomId, itemId, quantity ->
                handleGroundItemSpawn(roomId, itemId, quantity)
            },
            onUnlockRoomSearch = { roomId, note ->
                val targetRoom = roomId ?: _uiState.value.currentRoom?.id
                val message = note ?: "Something useful is now revealed."
                postStatus(message)
                emitEvent(ExplorationEvent.RoomSearchUnlocked(targetRoom, message))
            },
            onEventCompleted = { eventId ->
                milestoneManager.onEventCompleted(eventId)
            },
            onPartyMemberJoined = { memberId ->
                handlePartyMemberJoined(memberId)
            },
            onRestParty = { message ->
                handleRestParty(message)
            },
            onAudioLayerCommand = { handleAudioLayerCommand(it) },
            onTravelTransition = { roomId, style ->
                pendingScriptedTravel = ScriptedTravelStyle.fromAsset(style)?.let { roomId to it }
            }
        )
    )

    private val combatHandler = ExplorationCombatHandler(
        inventoryService = inventoryService,
        sessionStore = sessionStore,
        eventManager = eventManager,
        postStatus = ::postStatus,
        emitEvent = ::emitEvent,
        normalizeLootItemId = { normalizeLootItemId(it) }
    )

    private fun handleEventQuestCompleted(questId: String?) {
        questId?.let {
            questRuntimeManager.markQuestCompleted(it)
            questRuntimeManager.recordQuestCompleted(it)
            eventManager.handleTrigger("quest_stage_complete", EventPayload.QuestStage(it))
        }
    }

    private fun observeUserSettings() {
        viewModelScope.launch(dispatchers.io) {
            userSettingsStore.settings.collect { settings ->
                withContext(dispatchers.main) {
                    applyUserSettings(settings)
                }
            }
        }
    }

    private fun applyUserSettings(settings: UserSettings) {
        val newMusic = settings.musicVolume.coerceIn(0f, 1f)
        val newSfx = settings.sfxVolume.coerceIn(0f, 1f)
        val newVoice = settings.voiceVolume.coerceIn(0f, 1f)
        val newVignette = settings.vignetteEnabled
        val newTutorialsEnabled = settings.tutorialsEnabled
        val musicChanged = abs(newMusic - userMusicVolume) > 0.001f
        val sfxChanged = abs(newSfx - userSfxVolume) > 0.001f
        val voiceChanged = abs(newVoice - userVoiceVolume) > 0.001f
        userMusicVolume = newMusic
        userSfxVolume = newSfx
        userVoiceVolume = newVoice
        isVignetteEnabled = newVignette
        tutorialsEnabled = newTutorialsEnabled
        if (!tutorialsEnabled) {
            tutorialManager.cancelAllTutorials()
            promptManager.discardMatching { it.id == com.example.starborn.domain.tutorial.NovaProgressionTutorial.FIRST_AP }
        } else {
            scheduleNovaBuildTutorial(sessionStore.state.value)
        }
        val currentSession = sessionStore.state.value
        val tinkeringTutorialActive = tutorialsEnabled &&
            "ms_w1_mq01_workshop_briefed" in currentSession.completedMilestones &&
            "ms_w1_mq01_cryo_repaired" !in currentSession.completedMilestones
        val gearTutorialActive = tutorialsEnabled && OpeningEquipmentGuide.needsGuidance(currentSession)
        _uiState.update { state ->
            state.copy(
                settings = state.settings.copy(
                    musicVolume = userMusicVolume,
                    sfxVolume = userSfxVolume,
                    voiceVolume = userVoiceVolume,
                    vignetteEnabled = isVignetteEnabled,
                    tutorialsEnabled = tutorialsEnabled,
                    highContrastMode = settings.highContrastMode,
                    modernFieldMenu = settings.modernFieldMenu,
                    largeTouchTargets = settings.largeTouchTargets,
                    oneHandedTargeting = settings.oneHandedTargeting,
                    disableScreenshake = settings.disableScreenshake,
                    disableFlashes = settings.disableFlashes,
                    disableHaptics = settings.disableHaptics
                ),
                isTinkeringTutorialActive = tinkeringTutorialActive,
                isGearTutorialActive = gearTutorialActive,
                skillTreeOverlay = state.skillTreeOverlay?.copy(tutorialGuide =
                    com.example.starborn.domain.tutorial.NovaProgressionTutorial.treeGuide(currentSession, tutorialsEnabled))
            )
        }
        if (musicChanged || sfxChanged || voiceChanged) {
            emitEvent(ExplorationEvent.AudioSettingsChanged(userMusicVolume, userSfxVolume, userVoiceVolume))
        }
    }

    private var roomsById: Map<String, Room> = emptyMap()
    // Toggle-operated gates remain live, even for saves with an old permanent unlock receipt.
    private val reversibleBlocks by lazy {
        val authored = worldAssets.loadRooms()
        val switches = authored.flatMap { room -> room.actions.orEmpty().mapNotNull { action ->
            if ((action["type"] as? String).equals("toggle", true))
                (action["state_key"] as? String)?.let { room.id to it } else null
        } }.toSet()
        authored.associate { room -> room.id to room.blockedDirections.orEmpty().filterValues { block ->
            block.requires.orEmpty().any { it.roomId to it.stateKey in switches }
        } }
    }
    private var hubsById: Map<String, Hub> = emptyMap()
    private var worldsById: Map<String, World> = emptyMap()
    private var tuningPuzzlesById: Map<String, TuningPuzzle> = emptyMap()
    private var enemyMovementManager: EnemyMovementManager? = null
    private var enemyMovementJob: Job? = null
    private var explorationVisible: Boolean = false
    private var explorationInteractionBlocked: Boolean = true
    private var movementCombatRequested: Boolean = false
    private var movementNoticeExpiresAtMs: Long = 0L
    private var themeByRoomId: Map<String, Theme?> = emptyMap()
    private var themeStyleByRoomId: Map<String, ThemeStyle?> = emptyMap()
    private val roomStates: MutableMap<String, MutableMap<String, Boolean>> = mutableMapOf()
    private var authoredRoomsById: Map<String, Room> = emptyMap()
    private var observedRestorationVersion = sessionStore.restorationVersion
    private var pendingScriptedTravel: Pair<String, ScriptedTravelStyle>? = null
    private var revealedScriptedTravelId: Long? = null
    private var inFlightTravelRoomId: String? = null
    private val arrivalDialogueNpcs = ArrayDeque<String>()
    private val roomGroundItems: MutableMap<String, MutableMap<String, Int>> = mutableMapOf()
    private val visitedRooms: MutableSet<String> = mutableSetOf()
    private val discoveredRooms: MutableSet<String> = mutableSetOf()
    private var roomsByEnvironment: Map<String, List<Room>> = emptyMap()
    private var roomsByNodeId: Map<String, List<Room>> = emptyMap()
    private var nodeIdByRoomId: Map<String, String> = emptyMap()
    private var areaNodes: Map<String, com.example.starborn.domain.model.HubNode> = emptyMap()
    private var areaEdges: List<com.example.starborn.domain.model.NodeTransition> = emptyList()
    private var nodeExitResolver = NodeExitResolver(emptyList(), emptyList())
    private val portraitBySpeaker: MutableMap<String, String> = mutableMapOf()
    private val emotesBySpeaker: MutableMap<String, Map<String, String>> = mutableMapOf()
    private val portraitOverrides: Map<String, String> = mapOf(
        "pasha" to DEFAULT_PORTRAIT,
        "maddie" to DEFAULT_PORTRAIT,
        "ollie" to "images/characters/ollie_portrait.png"
    )
    private val standardCharacterEmotes = listOf(
        "angry",
        "confident",
        "cool",
        "crying",
        "gasping",
        "happy",
        "idle",
        "laughing",
        "puzzled",
        "sad",
        "scared",
        "surprised",
        "worried"
    )
    private var activeShopDialogue: ShopDialogueSession? = null
    private var lastDialogueVoiceCue: String? = null
    private var pendingStateMessage: String? = null
    private var suppressNextStateMessage: Boolean = false
    private val levelUpQueue: ArrayDeque<LevelUpPrompt> = ArrayDeque()
    private val bootstrapCinematicQueue: ArrayDeque<String> = ArrayDeque(bootstrapCinematics)
    private val bootstrapActionQueue: ArrayDeque<String> = ArrayDeque(bootstrapActions)
    private val milestoneMessages: Map<String, String> = mapOf(
        "ms_kasey_projector_collected" to "Recovered Kasey's broken projector.",
        "ms_maddie_grinder_collected" to "Recovered Maddie's coffee grinder.",
        "ms_ellie_display_collected" to "Recovered Ellie's arcade display.",
        "ms_repair_bundle_delivered" to "Jed received the bundle of broken devices.",
        "ms_tinkering_prompt_active" to "Jed unlocked tinkering. Head to the table to continue.",
        "ms_talked_to_jed" to "Jed's briefing is complete.",
        "ms_mine_power_on" to "Power restored. Deep mine lighting online.",
        "ms_breaker_alert_shown" to "You hear machinery unlocking nearby."
    )

    private data class ItemPopupSpec(
        val title: String,
        val itemId: String,
        val quantity: Int = 1
    )

    private val itemPopupByMilestone: Map<String, ItemPopupSpec> = emptyMap()

    private val oneTimeGiftMilestoneByItemId: Map<String, String> = emptyMap()
    private val acknowledgedMilestones: MutableSet<String> = mutableSetOf()
    private val unlockedDirections: MutableMap<String, MutableSet<String>> = mutableMapOf()
    private val unlockedAreaIds: MutableSet<String> = mutableSetOf()
    private val pendingUnlockedAreas: MutableSet<String> = mutableSetOf()
    private val unlockedExitKeys: MutableSet<String> = mutableSetOf()
    private val pendingUnlockedExitKeys: MutableSet<String> = mutableSetOf()
    private var activeDialogueSession: DialogueSession? = null
    private var activeDialogueNpcName: String? = null
    private var darkCapableRoomIds: Set<String> = emptySet()
    private var entryRoomIds: Set<String> = emptySet()
    private val darkRoomEntryDirection: MutableMap<String, String> = mutableMapOf()
    private var fadeOverlayCommandId: Long = 0L
    private var lastCinematicMusicStepKey: String? = null

    /**
     * Whether the scene currently playing started its own music track. A scene that does has to
     * hand back to the room when it ends, or its track keeps playing over whatever comes next.
     */
    private var cinematicMusicActive: Boolean = false
    private var dialogueMusicActive: Boolean = false
    private var dialogueMusicPersistent: Boolean = false
    private var dialogueMusicTransitionJob: Job? = null
    private var lastObservedInventory: Map<String, Int>? = null
    private var restMusicRestoreJob: Job? = null
    private var initialFadePrimed: Boolean = startWithBlackScreen
    private val pendingFadeCallbacks: MutableMap<Long, () -> Unit> = mutableMapOf()
    private var initialFadeCompletionJob: Job? = null
    private var pendingInitialFadeCompletion: (() -> Unit)? = null
    private var userMusicVolume: Float = 1f
    private var userSfxVolume: Float = 1f
    private var userVoiceVolume: Float = 1f
    private var isVignetteEnabled: Boolean = true
    private val eventAnnouncementQueue: ArrayDeque<EventAnnouncementUi> = ArrayDeque()
    private val narrationQueue = ArrayDeque<NarrationPrompt>()
    private val pendingDialogueNpcs = ArrayDeque<String>()
    private var nextEventAnnouncementId: Long = 0L

    override fun close() {
        enemyMovementJob?.cancel()
        inventoryService.removeOnItemAddedListener(inventoryAddListener)
        dialogueTriggerBinder(null)
        cinematicCoordinator.setCallbacks()
        viewModelScope.coroutineContext[Job]?.cancel()
        promptManager.setPresentationBlocked("exploration-scene", false)
        promptManager.setPresentationBlocked("field-menu", false)
        promptManager.setPresentationBlocked("narration", false)
        promptManager.setPresentationBlocked("room-action", false)
        promptManager.setPresentationBlocked("glade-play", false)
        promptManager.setToastsSuspended(false)
    }

    fun setExplorationVisible(visible: Boolean) {
        explorationVisible = visible
        if (!visible) {
            movementCombatRequested = false
            featureSound?.cancel()
            flightSound?.cancel()
        }
    }

    fun setExplorationInteractionBlocked(blocked: Boolean) {
        explorationInteractionBlocked = blocked
    }


    private fun emitEvent(event: ExplorationEvent) {
        viewModelScope.launch(dispatchers.main) {
            _events.emit(event)
        }
    }

    private fun emitAudioCommands(commands: List<AudioCommand>) {
        if (commands.isEmpty()) return
        emitEvent(ExplorationEvent.AudioCommands(commands))
    }

    private var featureSound: Job? = null
    private var featureRoom: String? = null
    private var shotSound: Job? = null
    private var flightSound: Job? = null
    private var landingSound: Job? = null
    private val soundedMilestones = mutableSetOf<String>()

    private fun playFeature(beats: List<World2Cues.Beat>, full: Boolean) {
        featureSound?.cancel()
        featureRoom = _uiState.value.currentRoom?.id
        emitAudioCommands(if (full) World2Cues.dip(.45f, .30f, 120, 2300, 780)
            else World2Cues.dip(.70f, .58f, 65, 420, 350))
        featureSound = viewModelScope.launch(dispatchers.main) {
            World2Cues.perform(beats, ::emitAudioCommands)
            if (full) delay((2500L - beats.last().ms).coerceAtLeast(0))
        }
    }

    private fun onWorld2Milestone(milestone: String) {
        if (!milestone.startsWith("ms_w2_")) return
        if (milestone == "ms_w2_bridge_installed") {
            playRoomAudio(sessionStore.state.value.hubId, _uiState.value.currentRoom?.id)
        }
        val beats = World2Cues.motifFor(milestone)
        if (beats.isNotEmpty() && soundedMilestones.add(milestone)) playFeature(beats, beats.size > 2)
    }

    private fun handleAudioLayerCommand(command: AudioLayerCommandSpec) {
        when (command.cueId) {
            "sfx_w2_chime_gate" -> if (_uiState.value.currentRoom?.id == "sector9_temple_gate") {
                playFeature(World2Cues.gate, true)
                return
            }
            "sfx_w2_astra_reboot" -> emitAudioCommands(World2Cues.dip(.58f, .52f, 80, 1380, 700))
            "sfx_security_lockdown" -> if (firstAstraDepartureInFlight(sessionStore.state.value)) {
                flightSound?.cancel()
                flightSound = viewModelScope.launch(dispatchers.main) {
                    World2Cues.perform(listOf(
                        World2Cues.Beat(0, World2Cues.sound("sfx_security_lockdown", .38f)),
                        World2Cues.Beat(580, AudioCommand.Stop(AudioCueType.UI, "sfx_security_lockdown", 100))
                    ), ::emitAudioCommands)
                }
                return
            }
        }
        if (command.context.equals("restore", ignoreCase = true)) {
            dialogueMusicTransitionJob?.cancel()
            dialogueMusicTransitionJob = null
            dialogueMusicActive = false
            dialogueMusicPersistent = false
            playRoomAudio(sessionStore.state.value.hubId, _uiState.value.currentRoom?.id)
            return
        }
        val layerType = command.layer?.let(::parseAudioLayer) ?: return
        if (layerType == AudioCueType.MUSIC) {
            dialogueMusicTransitionJob?.cancel()
            dialogueMusicTransitionJob = null
            dialogueMusicActive = true
            dialogueMusicPersistent = command.context.equals("persist", ignoreCase = true)
        }
        val commands = audioRouter.commandsForLayerOverride(
            layer = layerType,
            cueId = command.cueId,
            gain = command.gain,
            fadeMs = command.fadeMs,
            loop = command.loop,
            stop = command.stop
        )
        emitAudioCommands(commands)
    }

    private fun playDialogueMusic(cue: String, persistent: Boolean = false) {
        val trimmed = cue.trim()
        if (trimmed.isEmpty()) return
        if (_uiState.value.roomTransition?.scriptedStyle != null) return
        dialogueMusicTransitionJob?.cancel()
        dialogueMusicTransitionJob = null
        dialogueMusicActive = true
        dialogueMusicPersistent = persistent
        if (trimmed.equals("fade_out", ignoreCase = true) ||
            trimmed.equals("silence", ignoreCase = true) ||
            trimmed.equals("stop", ignoreCase = true) ||
            trimmed.equals("none", ignoreCase = true)
        ) {
            emitAudioCommands(
                audioRouter.commandsForLayerOverride(
                    AudioCueType.MUSIC,
                    stop = true,
                    fadeMs = DIALOGUE_MUSIC_FADE_OUT_MS
                )
            )
            return
        }
        val stopCommands = audioRouter.commandsForLayerOverride(
            AudioCueType.MUSIC,
            stop = true,
            fadeMs = DIALOGUE_MUSIC_FADE_OUT_MS
        )
        val silenceFarewellAlarm = if (trimmed.equals("music_nova_farewell", ignoreCase = true)) {
            audioRouter.commandsForLayerOverride(
                AudioCueType.AMBIENT,
                stop = true,
                fadeMs = 950L
            )
        } else emptyList()
        if (silenceFarewellAlarm.isNotEmpty()) {
            emitAudioCommands(silenceFarewellAlarm)
        }
        if (stopCommands.isNotEmpty()) {
            emitAudioCommands(stopCommands)
            dialogueMusicTransitionJob = viewModelScope.launch(dispatchers.main) {
                delay(DIALOGUE_MUSIC_FADE_OUT_MS + DIALOGUE_MUSIC_BREATH_MS)
                dialogueMusicTransitionJob = null
                if (!dialogueMusicActive && !dialogueMusicPersistent) return@launch
                emitAudioCommands(
                    audioRouter.commandsForLayerOverride(
                        AudioCueType.MUSIC,
                        cueId = trimmed,
                        gain = World2Sound.scoreGain(trimmed),
                        loop = null,
                        fadeMs = DIALOGUE_MUSIC_FADE_IN_MS
                    )
                )
            }
        } else {
            emitAudioCommands(
                audioRouter.commandsForLayerOverride(
                    AudioCueType.MUSIC,
                    cueId = trimmed,
                    gain = World2Sound.scoreGain(trimmed),
                    loop = null,
                    fadeMs = DIALOGUE_MUSIC_FADE_IN_MS
                )
            )
        }
    }

    private fun parseAudioLayer(raw: String): AudioCueType? {
        val normalized = raw.trim().lowercase(Locale.getDefault())
        return when (normalized) {
            "music", "music_primary", "primary", "music_pad", "pad" -> AudioCueType.MUSIC
            "ambience", "ambient", "environment" -> AudioCueType.AMBIENT
            "ui", "interface" -> AudioCueType.UI
            "battle", "combat", "stinger" -> AudioCueType.BATTLE
            "voice", "voiceover", "vo" -> AudioCueType.VOICE
            else -> null
        }
    }

    private fun applyFallbackCinematic(sceneId: String): Boolean {
        RuntimeLog.debug(LOG_TAG, "Fallback cinematic requested: $sceneId")
        return when (sceneId.lowercase(Locale.getDefault())) {
            "scene_collect_projector" -> {
                showNarration("Kasey reluctantly passes you the cracked projector lens.", tapToDismiss = true)
                true
            }
            "scene_collect_grinder" -> {
                showNarration("Maddie hands over the grinder, hopeful you can repair it.", tapToDismiss = true)
                true
            }
            "scene_collect_display" -> {
                showNarration("Ellie carefully packs the shattered display into a crate for repair.", tapToDismiss = true)
                true
            }
            else -> false
        }
    }

    private var landingPending = false
    private var lastAudioHubNodeId: String? = null

    private var cinematicMusicRevealPending = false
    private var novaIntroBridgeActive = false
    private var answeringLampRevealActive = false

    fun fadeMusicForCinematicExit(durationMs: Int) {
        val scene = cinematicCoordinator.state.value?.scene ?: return
        if (!scene.fadeMusicOnExit) return
        cinematicMusicRevealPending = true
        emitAudioCommands(
            audioRouter.commandsForLayerOverride(AudioCueType.MUSIC, stop = true).map {
                if (it is AudioCommand.Stop) it.copy(fadeMs = durationMs.toLong()) else it
            }
        )
    }

    fun revealMusicAfterCinematic(durationMs: Int) {
        if (!cinematicMusicRevealPending) return
        cinematicMusicRevealPending = false
        playRoomAudio(sessionStore.state.value.hubId, _uiState.value.currentRoom?.id, durationMs.toLong())
    }

    private fun playRoomAudio(hubId: String?, roomId: String?, musicFadeInMs: Long? = null) {
        if (roomId != featureRoom) featureSound?.cancel()
        if (roomId != "astra_bridge") flightSound?.cancel()
        if (roomId != "spire_sewers_landing") {
            landingPending = false
            landingSound?.cancel()
        }
        if (cinematicMusicRevealPending || novaIntroBridgeActive) return
        if (landingPending && landingSound?.isActive != true) {
            landingSound = viewModelScope.launch(dispatchers.main) {
                delay(1200)
                landingPending = false
                if (_uiState.value.currentRoom?.id == "spire_sewers_landing") playRoomAudio(hubId, roomId, 1500L)
            }
        }
        // The cinematic owns the music layer until its playback has actually ended.
        if (cinematicMusicActive && cinematicCoordinator.state.value != null) return
        val transition = _uiState.value.roomTransition
        if (transition?.scriptedStyle != null && transition.toRoomId == roomId &&
            transition.id != revealedScriptedTravelId) return
        val room = roomId?.let { roomsById[it] }
        val weatherId = room?.weather?.takeUnless { it.isBlank() }
        val suppressMusic = shouldSuppressRoomMusic(room)
        val tags = buildSet {
            room?.env?.takeIf { it.isNotBlank() }?.let { add(it.lowercase(Locale.getDefault())) }
            weatherId?.takeIf { it.isNotBlank() }?.let { add(it.lowercase(Locale.getDefault())) }
        }
        val hubNodeId = roomId?.let { nodeIdByRoomId[it] }
        val isNodeTransition = hubNodeId != null && lastAudioHubNodeId != null && hubNodeId != lastAudioHubNodeId
        if (hubNodeId != null) {
            lastAudioHubNodeId = hubNodeId
        }
        val session = sessionStore.state.value
        val musicOverride = resolveRoomMusicOverride(roomId, hubNodeId, session)
        val ambientOverride = resolveRoomAmbienceOverride(roomId, session)
        emitAudioCommands(
            audioRouter.commandsForRoom(
                hubId = hubId,
                roomId = roomId,
                weatherId = weatherId,
                tags = tags,
                suppressMusic = suppressMusic,
                hubNodeId = hubNodeId,
                worldId = session.worldId,
                musicOverride = musicOverride,
                ambientOverride = ambientOverride,
                session = session,
                postponeLandingScore = roomId == "spire_sewers_landing" && landingPending,
                fadeOverrideMs = if (isNodeTransition || _uiState.value.areaEntry != null) 1_350L else null
            ).map { command ->
                if (musicFadeInMs != null && command is AudioCommand.Play && command.type == AudioCueType.MUSIC) {
                    command.copy(fadeMs = musicFadeInMs)
                } else command
            }
        )
    }

    private fun resolveRoomAmbienceOverride(roomId: String?, session: GameSessionState): String? {
        val milestones = session.completedMilestones
        return when {
            roomId in setOf("astra_bridge", "astra_cargo_bay") && "ms_w4_engine_stolen" in milestones ->
                "amb_astra_deep_core"
            roomId == "workshop_floor" && "ms_w1_mq01_cutter_surge" in milestones ->
                "amb_w1_workshop_disconnected"
            "ms_w1_warden_defeated" in milestones && roomId in setOf("launch_bay", "launch_pod", "launch_rail") -> {
                val lampsUnseen = roomId == "launch_bay" &&
                    "ms_w1_mq04_complete" in milestones &&
                    (answeringLampRevealActive || roomStates["launch_bay"]?.get("lamps_answered") != true)
                if (lampsUnseen) "" else "amb_bunkroom_hum"
            }
            else -> null
        }
    }

    private fun resolveRoomMusicOverride(roomId: String?, hubNodeId: String?, session: GameSessionState): String? =
        when {
            roomId == "astra_bridge" && firstAstraDepartureInFlight(session) -> "music_zeke_theme"
            "ms_w1_warden_defeated" in session.completedMilestones && hubNodeId == "launch_bay" -> null
            isWorld1LockdownActive(session) && hubNodeId in setOf("echo_chamber", "launch_bay") ->
                "music_w1_launch_escape"
            hubNodeId == "admin_gate" && "ms_w1_mq02_complete" in session.completedMilestones ->
                "music_w1_logistics_explore"
            else -> null
        }

    private fun shouldSuppressRoomMusic(room: Room?): Boolean {
        val roomId = room?.id ?: return false
        val sessionState = sessionStore.state.value
        val milestones = sessionState.completedMilestones
        if ("ms_w1_warden_defeated" in milestones && roomId in setOf("launch_bay", "launch_pod", "launch_rail")) {
            return true
        }
        if (roomId.equals("workshop_floor", ignoreCase = true) &&
            "ms_w1_mq01_cutter_surge" in milestones &&
            "ms_w1_mq02_zeke_override" !in milestones
        ) {
            return true
        }
        if (!roomId.equals("pit_nova_bunk", ignoreCase = true)) return false
        val firstLightSeen = "ms_w1_mq01_bunk_light_on" in milestones
        val lightOn = roomStates[roomId]?.get("light_on") == true
        return !firstLightSeen && !lightOn
    }

    private fun playUiCue(key: String) {
        emitAudioCommands(audioRouter.commandsForUi(key))
    }

    private fun shouldSuppressStateAnnouncement(stateKey: String?): Boolean =
        stateKey?.equals("light_on", ignoreCase = true) == true

    private fun enqueueEventAnnouncement(
        title: String?,
        message: String,
        accentColor: Long = EVENT_ANNOUNCEMENT_ACCENT,
        eyebrow: String? = null,
        items: List<String> = emptyList(),
        portraitPath: String? = null,
        badge: String? = null
    ) {
        viewModelScope.launch(dispatchers.main) {
            val announcement = EventAnnouncementUi(
                id = ++nextEventAnnouncementId,
                title = title?.takeIf { it.isNotBlank() },
                message = message,
                accentColor = accentColor,
                eyebrow = eyebrow?.takeIf { it.isNotBlank() },
                items = items.filter { it.isNotBlank() },
                portraitPath = portraitPath?.takeIf { it.isNotBlank() },
                badge = badge?.takeIf { it.isNotBlank() }
            )
            if (_uiState.value.eventAnnouncement == null) {
                _uiState.update { it.copy(eventAnnouncement = announcement) }
            } else {
                eventAnnouncementQueue.addLast(announcement)
            }
        }
    }

    fun dismissEventAnnouncement() {
        val expected = _uiState.value.eventAnnouncement ?: return
        viewModelScope.launch(dispatchers.main) {
            if (_uiState.value.eventAnnouncement != expected) return@launch
            val next = if (eventAnnouncementQueue.isNotEmpty()) eventAnnouncementQueue.removeFirst() else null
            _uiState.update { it.copy(eventAnnouncement = next) }
        }
    }

    private fun announceMilestoneEvent(milestoneId: String, message: String) {
        if (!acknowledgedMilestones.add(milestoneId)) return
        postStatus(message)
    }

    private fun removeEnemiesFromRoom(roomId: String?, enemyIds: List<String>) {
        if (enemyIds.isEmpty()) return
        val currentRoom = roomsById[roomId] ?: return
        val replacesStaticEncounter =
            (currentRoom.id == "spire_landing_pad_scale_03" && enemyIds == listOf("corporate_assassin")) ||
                (currentRoom.id == "source_center_node_scale_03" && enemyIds == listOf("ascended_god"))
        if (roomEnemyParties(currentRoom).isEmpty() && !replacesStaticEncounter) return
        setRoomStateValue(
            roomIdOrNull = currentRoom.id,
            stateKey = encounterClearedStateKey(enemyIds),
            value = true,
            notify = false
        )
        setRoomStateValue(
            roomIdOrNull = currentRoom.id,
            stateKey = EnemyRespawnRules.encounterEverClearedStateKey(enemyIds),
            value = true,
            notify = false
        )
    }

    // Navigation can return a result before a recreated field has loaded its rooms and patrols.
    private var victoryDuringLoad: Pair<Long, CombatResultPayload>? = null

    fun onCombatVictory(result: CombatResultPayload) {
        if (result.isPlaceholder || result.outcome != CombatResultPayload.Outcome.VICTORY) return
        if (_uiState.value.isLoading) {
            victoryDuringLoad = sessionStore.restorationVersion to result
            return
        }
        val session = sessionStore.state.value
        val pendingBattle = session.pendingBattleJson
        val roomId = result.roomId ?: session.roomId ?: _uiState.value.currentRoom?.id
        // The in-memory encounter is consumed once. A recreated battle can lose the party ID.
        // Only recover it from the same room and full roster, never just the tapped enemy.
        val partyId = result.sourcePartyId?.takeIf { it.isNotBlank() } ?: pendingBattle.takeIf {
            it.isNotBlank() && roomId == session.roomId
        }?.let { json ->
            runCatching { battleDescriptorAdapter.fromJson(json) }.getOrNull()
                ?.takeIf { partiesMatch(it.enemies.map { slot -> slot.enemyId }, result.enemyIds) }
                ?.sourcePartyId
        }
        if (partyId == null) {
            removeEnemiesFromRoom(roomId, result.enemyIds)
        } else {
            enemyMovementManager?.party(partyId)?.let { party ->
                setRoomStateValue(
                    roomIdOrNull = party.startRoom,
                    stateKey = EnemyRespawnRules.partyEverDefeatedStateKey(party.id),
                    value = true,
                    notify = false
                )
            }
        }
        combatHandler.processVictory(
            result = result.copy(roomId = roomId, sourcePartyId = partyId),
            enemyMovementManager = enemyMovementManager,
            onVictoryProcessed = {
                persistEnemyMovementState()
                refreshMovementPresence()
                refreshCurrentRoomBlockedDirections()
            }
        )
        sessionStore.finishBattle(pendingBattle)
        if (result.enemyIds.any { it == "ascended_vale" || it == "ascended_god" }) {
            refreshMovementPresence()
        }
        playRoomAudio(sessionStore.state.value.hubId, _uiState.value.currentRoom?.id)
    }

    fun onCombatDefeat(enemyIds: List<String>, shownInCombat: Boolean = false) {
        val pendingBattle = sessionStore.state.value.pendingBattleJson
        val silenceRetry = sessionStore.state.value.silenceRetryCheckpoint(enemyIds)
        val patrolId = pendingBattle.takeIf { it.isNotBlank() }?.let {
            runCatching { battleDescriptorAdapter.fromJson(it)?.sourcePartyId }.getOrNull()
        }
        val currentRoomId = _uiState.value.currentRoom?.id ?: sessionStore.state.value.roomId
        if (patrolId != null || !currentRoomId.isNullOrBlank()) {
            enemyMovementManager?.applyRetreatGraceInRoom(
                roomId = currentRoomId,
                session = sessionStore.state.value,
                extraPartyId = patrolId
            )
            persistEnemyMovementState()
            refreshMovementPresence()
        }
        combatHandler.processDefeat(
            enemyIds = enemyIds,
            shownInCombat = shownInCombat,
            onDefeatProcessed = {
                if (silenceRetry == null) {
                    stabilizePartyAfterDefeat()
                } else {
                    inventoryService.restore(silenceRetry.inventory)
                    sessionStore.setInventory(silenceRetry.inventory)
                    val entryVitals = silenceRetry.partyMembers.associateWith { id ->
                        silenceRetry.partyMemberHp[id] ?: charactersById[id]?.let { maximumHp(it, silenceRetry) } ?: 1
                    }
                    sessionStore.updatePartyVitals(entryVitals)
                    if (!shownInCombat) postStatus("The crew returns to the moment before challenging the Silence. Tap it to retry.")
                }
                refreshCurrentRoomBlockedDirections()
            }
        )
        sessionStore.finishBattle(pendingBattle)
        playRoomAudio(sessionStore.state.value.hubId, _uiState.value.currentRoom?.id)
    }

    private fun stabilizePartyAfterDefeat() {
        val state = sessionStore.state.value
        val partyIds = state.partyMembers.ifEmpty { listOfNotNull(state.playerId) }
        val updatedHp = partyIds.mapNotNull { memberId ->
            val maxHp = charactersById[memberId]?.hp?.takeIf { it > 0 } ?: 100
            val currentHp = state.partyMemberHp[memberId] ?: 1
            val floorHp = ((maxHp * 35) / 100).coerceAtLeast(25)
            val recovered = maxOf(currentHp, floorHp).coerceAtMost(maxHp)
            memberId to recovered
        }.toMap()
        if (updatedHp.isNotEmpty()) {
            sessionStore.updatePartyVitals(updatedHp)
        }
    }

    fun onCombatRetreat(enemyIds: List<String>) {
        val pendingBattle = sessionStore.state.value.pendingBattleJson
        val silenceRetry = sessionStore.state.value.silenceRetryCheckpoint(enemyIds)
        val currentRoomId = _uiState.value.currentRoom?.id ?: sessionStore.state.value.roomId
        enemyMovementManager?.applyRetreatGraceInRoom(
            roomId = currentRoomId,
            session = sessionStore.state.value
        )
        persistEnemyMovementState()
        refreshMovementPresence()
        combatHandler.processRetreat(
            enemyIds = enemyIds,
            onRetreatProcessed = {
                if (silenceRetry != null) {
                    inventoryService.restore(silenceRetry.inventory)
                    sessionStore.setInventory(silenceRetry.inventory)
                    val entryVitals = silenceRetry.partyMembers.associateWith { id ->
                        silenceRetry.partyMemberHp[id] ?: charactersById[id]?.let { maximumHp(it, silenceRetry) } ?: 1
                    }
                    sessionStore.updatePartyVitals(entryVitals)
                }
                refreshCurrentRoomBlockedDirections()
            }
        )
        sessionStore.finishBattle(pendingBattle)
        playRoomAudio(sessionStore.state.value.hubId, _uiState.value.currentRoom?.id)
    }

    fun onCombatRetreat(result: CombatResultPayload) {
        val currentRoomId = result.roomId ?: _uiState.value.currentRoom?.id ?: sessionStore.state.value.roomId
        enemyMovementManager?.applyRetreatGraceInRoom(
            roomId = currentRoomId,
            session = sessionStore.state.value,
            extraPartyId = result.sourcePartyId
        )
        persistEnemyMovementState()
        refreshMovementPresence()
        onCombatRetreat(result.enemyIds)
    }

    fun showStatusMessage(message: String) {
        postStatus(message)
    }

    private fun handleRestParty() = handleRestParty(null)

    private val normalHealthSkillNodes by lazy { worldAssets.loadSkillNodes() }
    private val prototypeHealthSkillNodes by lazy { worldAssets.loadSkillNodes(1) }
    private val healthSkillNodes get() = if (sessionStore.state.value.progressionPrototypeVersion == 1)
        prototypeHealthSkillNodes else normalHealthSkillNodes

    private fun maximumHp(character: Player, state: GameSessionState): Int =
        com.example.starborn.domain.combat.PartyHealth.maxHp(character, state, inventoryService::catalogItem, healthSkillNodes)

    private fun handleRestParty(message: String?) {
        val state = sessionStore.state.value
        val partyIds = state.partyMembers.ifEmpty { listOfNotNull(state.playerId) }
        var restoredAmount = 0
        val recoveredMembers = mutableListOf<ExplorationEvent.RestRecoveredMember>()
        val restoredHp = partyIds.mapNotNull { memberId ->
            val character = charactersById[memberId] ?: return@mapNotNull null
            val maxHp = com.example.starborn.domain.combat.PartyHealth.maxHp(
                character, state, inventoryService::catalogItem, healthSkillNodes)
            val currentHp = (state.partyMemberHp[memberId] ?: maxHp).coerceIn(0, maxHp)
            restoredAmount += (maxHp - currentHp).coerceAtLeast(0)
            recoveredMembers += ExplorationEvent.RestRecoveredMember(
                id = character.id,
                name = character.name,
                portraitPath = character.miniIconPath.takeIf { it.isNotBlank() }
                    ?: character.combatIconPath.takeIf { it.isNotBlank() },
                hpBefore = currentHp,
                maxHp = maxHp
            )
            memberId to maxHp
        }.toMap()
        if (restoredHp.isEmpty()) return
        sessionStore.updatePartyVitals(restoredHp)
        val restRoomId = _uiState.value.currentRoom?.id ?: state.roomId
        val restWorldId = if (state.hubId == AstraTravel.HUB_ID || state.worldId == AstraTravel.WORLD_ID) {
            AstraTravel.dockingLocation(state, hubsById.values.toList(), areaNodes.values.toList()).worldId
        } else {
            state.worldId
        }
        val respawnedCount = respawnDefeatedEnemiesForWorld(restWorldId, excludeRoomId = restRoomId)
        restMusicRestoreJob?.cancel()
        emitAudioCommands(
            listOf(
                AudioCommand.Duck(AudioCueType.MUSIC, gain = 0f, fadeMs = 240L),
                AudioCommand.Duck(AudioCueType.AMBIENT, gain = 0.35f, fadeMs = 350L)
            ) + audioRouter.commandsForUi("sfx_rest_chime")
        )
        restMusicRestoreJob = viewModelScope.launch(dispatchers.main) {
            delay(5_000L)
            restMusicRestoreJob = null
            emitAudioCommands(
                listOf(
                    AudioCommand.Restore(AudioCueType.MUSIC, fadeMs = 1_100L),
                    AudioCommand.Restore(AudioCueType.AMBIENT, fadeMs = 900L)
                )
            )
        }
        val resolvedMessage = sessionStore.takeRestBanter(
            _uiState.value.currentRoom?.id ?: state.roomId.orEmpty(), message
        )
        emitEvent(
            ExplorationEvent.RestRecovered(
                restoredHp = restoredAmount,
                partySize = restoredHp.size,
                alreadyFull = restoredAmount == 0,
                message = resolvedMessage,
                title = roomActivityTitle(cooking = false) ?: _uiState.value.currentRoom?.title ?: "A Moment of Shelter",
                members = recoveredMembers
            )
        )
        if (respawnedCount > 0) {
            postStatus("Hostile patrols have regrouped across the sector.")
        }
    }

    private var menuFeedbackJob: Job? = null

    private fun postStatus(message: String) {
        val trimmed = message.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch(dispatchers.main) {
            _uiState.update { it.copy(statusMessage = trimmed) }
            if (_uiState.value.isMenuOverlayVisible) {
                menuFeedbackJob?.cancel()
                _uiState.update { it.copy(menuFeedback = trimmed) }
                menuFeedbackJob = viewModelScope.launch(dispatchers.main) {
                    delay(6000)
                    _uiState.update { it.copy(menuFeedback = null) }
                }
            }
        }
    }

    private fun isQuestCompletionStatusMessage(message: String): Boolean {
        val trimmed = message.trim()
        return trimmed.startsWith("Quest complete:", ignoreCase = true) ||
            trimmed.startsWith("Main Quest complete:", ignoreCase = true) ||
            trimmed.equals("Quest completed", ignoreCase = true) ||
            trimmed.equals("Quest complete", ignoreCase = true)
    }

    private fun enqueueLevelUps(summaries: List<LevelUpSummary>) {
        if (summaries.isEmpty()) return
        summaries.forEach { summary ->
            levelUpQueue.add(
                buildLevelUpPrompt(
                    summary = summary,
                    charactersById = charactersById,
                    skillsById = skillsById
                )
            )
        }
        if (_uiState.value.levelUpPrompt == null) {
            promoteNextLevelUp()
        }
    }

    private fun promoteNextLevelUp() {
        val next = if (levelUpQueue.isEmpty()) null else levelUpQueue.removeFirst()
        _uiState.update { it.copy(levelUpPrompt = next) }
    }

    fun dismissLevelUpPrompt() {
        promoteNextLevelUp()
    }

    private fun startSpecialCinematic(
        sceneId: String?,
        onComplete: () -> Unit
    ): Boolean {
        if (sceneId.isNullOrBlank()) return false
        return when (sceneId) {
            "new_game_fade_in" -> {
                // This scene is rendered as a bare fade overlay rather than through the
                // cinematic overlay, so its step never reaches the normal audio/timing
                // path. Read both off the asset so the fade stays authorable in
                // cinematics.json instead of being a constant buried here.
                val fadeStep = cinematicCoordinator.scene(sceneId)?.steps?.firstOrNull()
                val durationMillis = fadeStep?.durationSeconds
                    ?.takeIf { it > 0.0 }
                    ?.let { (it * 1000).toInt() }
                    ?: DEFAULT_NEW_GAME_FADE_MILLIS
                _uiState.update { it.copy(forceBlackScreen = true) }
                initialFadePrimed = true
                // The wake-up cue lands as the fade starts while the screen is still black.
                fadeStep?.audioCue?.takeIf { it.isNotBlank() }?.let { cue ->
                    val wakeGain = if (cue == "sfx_intro_wake_hum") 0.82f else 0.72f
                    emitAudioCommands(
                        listOf(AudioCommand.Play(AudioCueType.UI, cue, loop = false, fadeMs = 0L, gain = wakeGain))
                    )
                }
                triggerFadeOverlay(
                    fromAlpha = 1f,
                    toAlpha = 0f,
                    durationMillis = durationMillis,
                    onComplete = onComplete
                )
                true
            }
            else -> false
        }
    }

    private fun startCinematic(
        sceneId: String?,
        completion: (() -> Unit)? = null
    ): Boolean {
        val onComplete = completion ?: {}
        val started = cinematicCoordinator.play(sceneId) { onComplete() }
        if (!started && !sceneId.isNullOrBlank()) {
            postStatus("Cinematic $sceneId is not available yet.")
        }
        return started
    }

    private fun triggerFadeOverlay(
        fromAlpha: Float,
        toAlpha: Float,
        durationMillis: Int,
        onComplete: () -> Unit
    ) {
        val commandId = ++fadeOverlayCommandId
        pendingFadeCallbacks[commandId] = onComplete
        _uiState.update {
            it.copy(
                fadeOverlay = FadeOverlayCommand(
                    id = commandId,
                    fromAlpha = fromAlpha,
                    toAlpha = toAlpha,
                    durationMillis = durationMillis
                )
            )
        }
    }

    fun onFadeOverlayFinished(commandId: Long) {
        val pendingCallback = pendingFadeCallbacks.remove(commandId)
        var consumedInitialFade = false
        _uiState.update { state ->
            val isInitialFade = initialFadePrimed && state.fadeOverlay?.id == commandId
            if (isInitialFade) consumedInitialFade = true
            val cleared = if (state.fadeOverlay?.id == commandId) state.copy(fadeOverlay = null) else state
            if (isInitialFade) cleared.copy(forceBlackScreen = false) else cleared
        }
        if (consumedInitialFade) {
            initialFadePrimed = false
            finishNovaIntroBridge()
            promotePendingInitialQuestPresentation()
            pendingInitialFadeCompletion = pendingCallback
            initialFadeCompletionJob = viewModelScope.launch(dispatchers.main) {
                delay(2200L)
                val callback = pendingInitialFadeCompletion
                pendingInitialFadeCompletion = null
                initialFadeCompletionJob = null
                callback?.invoke()
            }
        } else {
            pendingCallback?.invoke()
        }
    }

    private fun finishInitialFade() {
        // The light is an explicit request to see the room now, including when
        // the visual fade has ended but its presentation pause is still pending.
        if (!initialFadePrimed && !_uiState.value.forceBlackScreen && pendingInitialFadeCompletion == null) return
        initialFadeCompletionJob?.cancel()
        initialFadeCompletionJob = null
        val callback = pendingInitialFadeCompletion
            ?: _uiState.value.fadeOverlay?.id?.let(pendingFadeCallbacks::remove)
        pendingInitialFadeCompletion = null
        initialFadePrimed = false
        _uiState.update { it.copy(forceBlackScreen = false, fadeOverlay = null) }
        finishNovaIntroBridge()
        callback?.invoke()
        promotePendingInitialQuestPresentation()
    }

    private fun finishNovaIntroBridge() {
        if (!novaIntroBridgeActive) return
        novaIntroBridgeActive = false
        playRoomAudio(sessionStore.state.value.hubId, _uiState.value.currentRoom?.id)
    }

    private fun shouldDeferInitialQuestPresentation(questId: String): Boolean {
        if (!questId.equals("w1_mq01", ignoreCase = true)) return false
        return initialFadePrimed || _uiState.value.forceBlackScreen || _uiState.value.fadeOverlay != null
    }

    private fun promotePendingInitialQuestPresentation() {
        val questId = pendingInitialQuestPresentation ?: return
        pendingInitialQuestPresentation = null
        viewModelScope.launch(dispatchers.main) {
            delay(450L)
            questRuntimeManager.recordQuestStarted(questId)
        }
    }

    private fun handlePartyMemberJoined(memberId: String) {
        if (memberId.trim().equals("ollie", ignoreCase = true)) return
        val state = sessionStore.state.value
        val weapon = com.example.starborn.domain.session.GameBootstrap.defaultWeapons[memberId]
        if (weapon != null && state.equippedWeapons[memberId] == null && weapon !in state.unlockedWeapons) {
            if (!inventoryService.hasItem(weapon)) inventoryService.addItem(weapon)
            sessionStore.setInventory(inventoryService.snapshot())
            sessionStore.setEquippedWeapon(memberId, weapon)
        }
        val armor = com.example.starborn.domain.session.GameBootstrap.defaultArmors[memberId]
        if (armor != null && state.equippedArmors[memberId] == null && armor !in state.unlockedArmors) {
            if (!inventoryService.hasItem(armor)) inventoryService.addItem(armor)
            sessionStore.setInventory(inventoryService.snapshot())
            sessionStore.setEquippedArmor(memberId, armor)
        }
        val character = charactersById[memberId]
        val displayName = character?.name
            ?: memberId.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
        val normalizedId = memberId.trim().lowercase(Locale.ROOT)
        val headline = "${displayName.ifBlank { "New party member" }} joins the party!"
        val (roleBadge, accent, joinFlavor) = when (normalizedId) {
            "zeke" -> Triple(
                "Frontline",
                0xFFFFC857L,
                "Shatter Blow weakens the target’s attacks."
            )
            "orion" -> Triple(
                "Support",
                0xFF63E6FFL,
                "Field Patch heals and shields. Prism Lance disrupts a charging iris."
            )
            "gh0st" -> Triple(
                "Precision",
                0xFFA78BFAL,
                "Headshot delivers a heavy hit to one enemy."
            )
            else -> Triple(null, EVENT_ANNOUNCEMENT_ACCENT, "Ready to fight alongside you.")
        }
        val recruitmentPortrait = when (normalizedId) {
            "zeke", "orion", "gh0st" -> resolveEmotePortrait(memberId, "confident")
            else -> null
        }
        postStatus(headline)
        enqueueEventAnnouncement(
            title = headline,
            message = joinFlavor,
            accentColor = accent,
            portraitPath = recruitmentPortrait ?: character?.miniIconPath,
            badge = roleBadge
        )
    }

    private fun removeNpcFromRoom(roomId: String, npcId: String, descriptionRemovals: List<String> = emptyList()) {
        val room = roomsById[roomId] ?: return
        val filtered = room.npcs.filterNot { it.equals(npcId, ignoreCase = true) }
        if (filtered.size == room.npcs.size) return
        var updatedRoom = room.copy(npcs = filtered)
        if (descriptionRemovals.isNotEmpty()) {
            val updatedDescription = scrubDescription(updatedRoom.description, descriptionRemovals)
            val updatedDarkDescription = scrubDescription(updatedRoom.descriptionDark, descriptionRemovals)
            if (updatedDescription != null || updatedDarkDescription != null) {
                updatedRoom = updatedRoom.copy(
                    description = updatedDescription ?: updatedRoom.description,
                    descriptionDark = updatedDarkDescription ?: updatedRoom.descriptionDark
                )
            }
        }
        roomsById = roomsById + (roomId to updatedRoom)
        if (_uiState.value.currentRoom?.id == roomId) {
            _uiState.update {
                it.copy(
                    currentRoom = updatedRoom,
                    npcs = filtered
                )
            }
        }
    }

        private fun scrubDescription(text: String?, tokens: List<String>): String? =
        CinematicPlaybackManager.scrubDescription(text, tokens)



    fun advanceCinematic() {
        cinematicCoordinator.advance()
    }

    fun skipCinematic() {
        cinematicCoordinator.skip()
    }

    private fun CinematicPlaybackState.toUiState(): CinematicUiState =
        CinematicPlaybackManager.toUiState(
            playback = this,
            sawFactorySweep = "ms_w1_factory_sweep_seen" in sessionStore.state.value.completedMilestones,
            hasMailSlip = "ms_w3_jed_mail_slip_found" in sessionStore.state.value.completedMilestones,
            resolveEmotePortrait = ::resolveEmotePortrait,
            resolvePortraitKey = ::resolvePortraitKey
        )

    private fun processBootstrapQueues() {
        if (bootstrapCinematicQueue.isEmpty() && bootstrapActionQueue.isEmpty()) return
        viewModelScope.launch(dispatchers.main) {
            processNextBootstrapEntry()
        }
    }

    private fun processNextBootstrapEntry() {
        if (bootstrapCinematicQueue.isNotEmpty()) {
            val sceneId = bootstrapCinematicQueue.removeFirst()
            val started = startCinematic(sceneId) { processNextBootstrapEntry() }
            if (!started) processNextBootstrapEntry()
            return
        }
        while (bootstrapActionQueue.isNotEmpty()) {
            triggerPlayerAction(bootstrapActionQueue.removeFirst())
        }
    }

    private fun updateMinimap(currentRoom: Room?) {
        currentRoom?.let { room ->
            if (nodeIdByRoomId[room.id] == AstraTravel.NODE_ID) {
                // A familiar ship has a deck plan, including cabins not yet visited.
                discoveredRooms.addAll(roomsByNodeId[AstraTravel.NODE_ID].orEmpty().map { it.id })
            }
            markDiscovered(room)
        }
        val minimap = currentRoom?.let { buildMinimapState(it) }
        val fullMap = currentRoom?.let { buildFullMapState(it) }
        _uiState.update { it.copy(minimap = minimap, fullMap = fullMap) }
    }

    private fun mapHubExit(room: Room): MapHubExitUi? {
        if (room.id !in entryRoomIds && room.id != "source_new_world_node_scale_final") return null
        val session = sessionStore.state.value
        val destination = if (nodeIdByRoomId[room.id] == AstraTravel.NODE_ID) {
            hubsById[session.astraReturnHubId]?.title ?: "Surface"
        } else hubsById[session.hubId]?.title ?: "Overworld"
        return MapHubExitUi(destination, blocked = !canReturnToHub(room))
    }

    private fun mapServicesForRoom(room: Room): Set<MinimapService> {
        val services = com.example.starborn.feature.exploration.viewmodel.helpers.mapServicesForActions(
            parseActions(room), room.id in entryRoomIds || room.id == "source_new_world_node_scale_final", !isBurgQuestSession)
        val hasMerchant = visibleNpcsForRoom(room).any { npc ->
            merchantShopByDialogueName[resolveNpcDialogueName(npc).lowercase(Locale.getDefault())]
                ?.let { shopRepository.shopById(it) } != null
        }
        return if (hasMerchant) services + MinimapService.SHOP else services
    }

    private fun proximityRoomIds(currentRoom: Room): Set<String> = buildSet {
        add(currentRoom.id)
        currentRoom.connections.values.forEach { dest ->
            if (!dest.isNullOrBlank()) add(dest)
        }
    }

    private fun roomHasNearbyPatrol(currentRoom: Room, candidate: Room): Boolean {
        val manager = enemyMovementManager ?: return false
        if (candidate.id !in proximityRoomIds(currentRoom)) return false
        return manager.partiesInRoom(candidate.id, sessionStore.state.value).isNotEmpty()
    }

    private fun roomIsPatrolRoute(room: Room): Boolean =
        enemyMovementManager?.isRoomOnActivePatrolRoute(room.id, sessionStore.state.value) == true

    private fun resolveObjectiveTargetRoomId(currentRoom: Room, roomsInContext: List<Room>): String? {
        val questState = questRuntimeManager.state.value
        val tracked = questState.trackedQuestId?.let { id ->
            questState.activeJournal.firstOrNull { it.id == id }
        } ?: questState.activeJournal.firstOrNull() ?: return null
        val nextTask = tracked.objectives.firstOrNull { !it.completed }
        val session = sessionStore.state.value
        return com.example.starborn.domain.quest.ObjectiveDestinationResolver.resolveRoomId(
            questId = tracked.id,
            taskId = nextTask?.id,
            objectiveText = nextTask?.text,
            stageDescription = tracked.stageDescription,
            roomsInContext = roomsInContext,
            allRoomsById = roomsById,
            nodeIdByRoomId = nodeIdByRoomId,
            nodeExitsForRoom = { nodeExitResolver.exits(it, session) }
        )
    }

    private fun buildMinimapState(currentRoom: Room): MinimapUiState {
        val rooms = roomsForMaps(currentRoom)
        return MapStateBuilder.buildMinimapState(
            nodeExits = { nodeExitResolver.exits(it, sessionStore.state.value) },
            hubExit = ::mapHubExit,
            currentRoom = currentRoom,
            roomsInContext = rooms,
            visitedRooms = visitedRooms,
            discoveredRooms = discoveredRooms,
            isRoomDark = ::isRoomDark,
            roomHasEnemies = { roomEnemyParties(it).isNotEmpty() },
            computeBlockedDirections = ::computeBlockedDirections,
            parseRoomServices = ::mapServicesForRoom,
            roomHasNearbyPatrol = { roomHasNearbyPatrol(currentRoom, it) },
            roomIsPatrolRoute = ::roomIsPatrolRoute,
            objectiveRoomId = resolveObjectiveTargetRoomId(currentRoom, rooms)
        )
    }

    private fun buildFullMapState(currentRoom: Room): FullMapUiState {
        val rooms = roomsForMaps(currentRoom)
        return MapStateBuilder.buildFullMapState(
            nodeExits = { nodeExitResolver.exits(it, sessionStore.state.value) },
            hubExit = ::mapHubExit,
            currentRoom = currentRoom,
            roomsInContext = rooms,
            visitedRooms = visitedRooms,
            discoveredRooms = discoveredRooms,
            isRoomDark = ::isRoomDark,
            roomHasEnemies = { roomEnemyParties(it).isNotEmpty() },
            computeBlockedDirections = ::computeBlockedDirections,
            parseRoomServices = ::mapServicesForRoom,
            roomHasNearbyPatrol = { roomHasNearbyPatrol(currentRoom, it) },
            roomIsPatrolRoute = ::roomIsPatrolRoute,
            objectiveRoomId = resolveObjectiveTargetRoomId(currentRoom, rooms)
        )
    }

    private fun roomPosition(room: Room): Pair<Int, Int> = MapStateBuilder.roomPosition(room)

    private fun roomsForMaps(anchor: Room): List<Room> {
        val nodeId = nodeIdByRoomId[anchor.id]
        val rooms = when {
            nodeId != null -> roomsByNodeId[nodeId].orEmpty()
            else -> roomsByEnvironment[environmentKey(anchor.env)].orEmpty()
        }
        return if (rooms.isNotEmpty()) rooms else listOf(anchor)
    }

    private fun environmentKey(env: String?): String =
        env?.takeIf { it.isNotBlank() }?.lowercase(Locale.getDefault()) ?: "__default"

    private fun isRoomDark(room: Room): Boolean = isRoomDark(room.id, room)

    private fun isRoomDark(roomId: String, fallback: Room? = roomsById[roomId]): Boolean {
        val stateValues = roomStates[roomId]
        val explicitLight = stateValues?.get("light_on")?.let { booleanValueOf(it) }
        if (explicitLight == true) return false
        if (explicitLight == false) return true
        val explicitDark = stateValues?.get("dark")?.let { booleanValueOf(it) }
        if (explicitDark != null) return explicitDark
        val room = fallback ?: roomsById[roomId]
        room ?: return false
        val initialLight = room.state["light_on"]?.let { booleanValueOf(it) }
        if (initialLight == true) return false
        val initialDark = room.state["dark"]?.let { booleanValueOf(it) }
        return initialDark ?: (room.dark == true)
    }

    private fun visibleConnections(room: Room): Map<String, String> {
        if (!isRoomDark(room)) return room.connections
        val allowed = darkRoomEntryDirection[room.id]?.lowercase(Locale.getDefault())
        if (allowed.isNullOrBlank()) return emptyMap()
        return room.connections.filterKeys { it.equals(allowed, ignoreCase = true) }
    }

    private fun resolveExitDestinationTitle(room: Room, direction: String): String? {
        val destId = getConnection(room, direction) ?: return null
        val destRoom = roomsById[destId] ?: return null
        if (isRoomDark(destRoom) && !destRoom.revealTitleWhenDark) return null
        return destRoom.title.takeIf { it.isNotBlank() }
    }

    private fun buildDirectionIndicators(
        room: Room?,
        nearbyThreatDirection: String? = _uiState.value.nearbyThreatDirection
    ): Map<String, DirectionIndicatorUi> {
        if (room == null) return emptyMap()
        val indicators = mutableMapOf<String, DirectionIndicatorUi>()
        val specialDirections = room.specialExits.keys
            .map { it.lowercase(Locale.getDefault()) }
            .toSet()
        val visibleDirections = visibleConnections(room).keys
            .map { it.lowercase(Locale.getDefault()) }
            .filterNot { it in specialDirections }
            .toSet()
        room.connections.keys.forEach { direction ->
            val status = resolveBlockedIndicatorStatus(room, direction)
            val key = direction.lowercase(Locale.getDefault())
            if (status != null &&
                key !in specialDirections &&
                !shouldSuppressDirectionIndicator(room, key) &&
                (!isRoomDark(room) || visibleDirections.contains(key))
            ) {
                indicators[key] = DirectionIndicatorUi(
                    direction = key,
                    status = status,
                    destinationTitle = resolveExitDestinationTitle(room, key)
                )
            }
        }
        visibleDirections.forEach { direction ->
            if (!indicators.containsKey(direction)) {
                val destId = getConnection(room, direction)
                val isVisited = destId != null && visitedRooms.contains(destId)
                indicators[direction] = DirectionIndicatorUi(
                    direction = direction,
                    status = if (isVisited) DirectionIndicatorStatus.EXPLORED else DirectionIndicatorStatus.UNEXPLORED,
                    destinationTitle = resolveExitDestinationTitle(room, direction)
                )
            }
        }
        nearbyThreatDirection
            ?.lowercase(Locale.getDefault())
            ?.takeIf { it in visibleDirections }
            ?.let { direction ->
                val existing = indicators[direction]
                if (existing == null || existing.status == DirectionIndicatorStatus.UNEXPLORED || existing.status == DirectionIndicatorStatus.EXPLORED) {
                    indicators[direction] = DirectionIndicatorUi(
                        direction = direction,
                        status = DirectionIndicatorStatus.NEARBY_THREAT,
                        destinationTitle = existing?.destinationTitle ?: resolveExitDestinationTitle(room, direction)
                    )
                }
            }
        return indicators
    }

    private fun shouldSuppressDirectionIndicator(room: Room, direction: String): Boolean {
        if (!room.id.equals("pit_nova_bunk", ignoreCase = true)) return false
        if (!direction.equals("west", ignoreCase = true)) return false
        return isRoomDark(room) && sessionStore.state.value.completedMilestones.none {
            it.equals("ms_w1_mq01_bunk_light_on", ignoreCase = true)
        }
    }

    private fun resolveBlockedIndicatorStatus(room: Room, direction: String): DirectionIndicatorStatus? {
        val normalized = direction.lowercase(Locale.getDefault())
        if (isAstraCockpitExitBlocked(room, normalized)) return DirectionIndicatorStatus.LOCKED
        if (world1LockdownBlockedMessage(room, normalized) != null) return DirectionIndicatorStatus.LOCKED
        val currentBlock = room.blockedDirections?.get(normalized)
        if (currentBlock != null && isBlockActive(room, normalized, currentBlock)) {
            return currentBlock.toIndicatorStatus()
        }

        val destId = getConnection(room, normalized)
        val opposite = destId?.let { roomsById[it] }?.let {
            MapStateBuilder.reciprocalDirection(room, normalized, it)
        }
        if (destId != null && opposite != null) {
            val destRoom = roomsById[destId]
            val destBlock = destRoom?.blockedDirections?.get(opposite)
            if (destRoom != null && destBlock != null &&
                !destBlock.type.equals("enemy", ignoreCase = true) && isBlockActive(destRoom, opposite, destBlock)) {
                return destBlock.toIndicatorStatus()
            }
        }
        return null
    }

    private fun BlockedDirection.toIndicatorStatus(): DirectionIndicatorStatus? =
        when (type.lowercase(Locale.getDefault())) {
            "enemy" -> DirectionIndicatorStatus.ENEMY
            "lock", "key", "state" -> DirectionIndicatorStatus.LOCKED
            else -> null
        }

    private fun isBlockActive(room: Room, direction: String, block: BlockedDirection): Boolean {
        val normalized = direction.lowercase(Locale.getDefault())
        if (isDirectionUnlocked(room.id, normalized)) return false
        return when (block.type.lowercase(Locale.getDefault())) {
            "enemy" -> hasBlockingEnemies(room, normalized)
            "lock", "key" -> {
                if (!requirementsMet(block.requires)) return true
                val keyId = block.keyId?.takeIf { it.isNotBlank() }
                keyId != null && !inventoryService.hasItem(keyId)
            }

            else -> true
        }
    }

    private fun refreshDirectionIndicatorsForCurrentRoom() {
        val room = _uiState.value.currentRoom ?: return
        val indicators = buildDirectionIndicators(room)
        _uiState.update { state ->
            if (state.directionIndicators == indicators) state else state.copy(directionIndicators = indicators)
        }
    }

    private val bridgeMembers = listOf("zeke", "ghost", "orion", "nova")
    private val bridgeLines = setOf(
        "w6_bridge_choose", "w6_bridge_rail", "w6_rail_tilt", "w6_rail_hold",
        "w6_roots_hold", "w6_blue_hold", "w6_lamp_seen", "w6_lamp_unseen"
    )

    private class ActiveDialogueScenePlan(
        val session: DialogueSession,
        val mode: DialogueSceneMode,
        val rightSpeakerKey: String?,
        val initialPortraits: Map<String, String>,
        val speakerLabels: Map<String, String>,
        val livePortraits: MutableMap<String, String> = LinkedHashMap(initialPortraits)
    )

    private var activeDialogueScenePlan: ActiveDialogueScenePlan? = null

    private fun normalizeDialogueSpeakerKey(raw: String): String = when (val trimmed = raw.trim().lowercase(Locale.ROOT)) {
        "player" -> "nova"
        "ghost" -> "gh0st"
        else -> trimmed
    }

    private fun resolveDialogueLinePortrait(line: DialogueLine): String? =
        if (line.speaker == "Prism Controls") null
        else line.portrait?.takeIf { it.isNotBlank() }?.let { sanitizePortraitPath(it) }
            ?: resolveEmotePortrait(line.speaker, line.emote)
            ?: resolvePortraitKey(line.speaker)

    private fun isRadioDialogueLine(line: DialogueLine, portrait: String?): Boolean =
        portrait?.contains("comms_radio", ignoreCase = true) == true ||
            line.id.contains("_comms_", ignoreCase = true) ||
            line.id.contains("_radio_", ignoreCase = true) ||
            line.speaker.contains("(Radio)", ignoreCase = true) ||
            line.voiceCue?.contains("radio", ignoreCase = true) == true

    private fun resolveDialogueDisplaySpeaker(rawSpeaker: String): String? =
        if (rawSpeaker.equals("Orion", true) && !orionIdentityKnown(sessionStore.state.value)) "???" else null

    private fun planForDialogueSession(session: DialogueSession): ActiveDialogueScenePlan {
        activeDialogueScenePlan?.takeIf { it.session === session }?.let { return it }
        val lines = session.reachableLines
        val initialPortraits = LinkedHashMap<String, String>()
        val speakerLabels = LinkedHashMap<String, String>()
        var anyRadio = false
        val tradeSpeakers = _uiState.value.npcTradeKeys.map { it.trim().lowercase(Locale.ROOT) }.toSet()
        var anyTradeSpeaker = false
        for (node in lines) {
            val nodePortrait = resolveDialogueLinePortrait(node)
            if (isRadioDialogueLine(node, nodePortrait)) {
                anyRadio = true
                continue
            }
            val key = normalizeDialogueSpeakerKey(node.speaker)
            if (key.isBlank() || key == "narrator" || key == "narration" || key == "system") continue
            if (key in tradeSpeakers || activeDialogueNpcName?.trim()?.lowercase(Locale.ROOT) in tradeSpeakers) {
                anyTradeSpeaker = true
            }
            if (nodePortrait != null && key !in initialPortraits) {
                initialPortraits[key] = nodePortrait
                speakerLabels[key] = resolveDialogueDisplaySpeaker(node.speaker) ?: node.speaker.trim()
            }
        }
        val singleAmbientBark = lines.size <= 1 && lines.firstOrNull()?.options.isNullOrEmpty()
        val mode = when {
            session.hasHubOrPuzzleLoop || session.hasShopTrigger || anyTradeSpeaker || anyRadio || singleAmbientBark || initialPortraits.isEmpty() ->
                DialogueSceneMode.ROUTINE
            initialPortraits.size == 2 ->
                DialogueSceneMode.INTIMATE_DUAL
            else ->
                DialogueSceneMode.STORY_SINGLE
        }
        val speakers = initialPortraits.keys.toList()
        val rightSpeakerKey = when (mode) {
            DialogueSceneMode.ROUTINE -> null
            DialogueSceneMode.STORY_SINGLE -> "nova"
            DialogueSceneMode.INTIMATE_DUAL -> if ("nova" in speakers) "nova" else speakers.getOrNull(1)
        }
        return ActiveDialogueScenePlan(
            session = session,
            mode = mode,
            rightSpeakerKey = rightSpeakerKey,
            initialPortraits = initialPortraits,
            speakerLabels = speakerLabels
        ).also { activeDialogueScenePlan = it }
    }

    private fun buildDialogueUi(line: DialogueLine?): DialogueUi? {
        if (line == null) return null
        val portrait = resolveDialogueLinePortrait(line)
        val isRadio = isRadioDialogueLine(line, portrait)
        val session = activeDialogueSession
        val plan = session?.let(::planForDialogueSession)
        val curKey = normalizeDialogueSpeakerKey(line.speaker)
        if (plan != null && portrait != null && !isRadio && curKey in plan.initialPortraits) {
            plan.livePortraits[curKey] = portrait
        }
        val effectiveMode = if (isRadio || portrait == null) DialogueSceneMode.ROUTINE else (plan?.mode ?: DialogueSceneMode.ROUTINE)
        val speakerOnRight = effectiveMode != DialogueSceneMode.ROUTINE && portrait != null && curKey == plan?.rightSpeakerKey
        val counterpartKey = if (effectiveMode == DialogueSceneMode.INTIMATE_DUAL && plan != null) {
            plan.initialPortraits.keys.firstOrNull { it != curKey }
        } else null
        val counterpartPortrait = counterpartKey?.let { key -> plan?.livePortraits?.get(key) ?: plan?.initialPortraits?.get(key) }
        val counterpartSpeaker = counterpartKey?.let { key -> plan?.speakerLabels?.get(key) }
        val counterpartOnRight = counterpartKey != null && counterpartKey == plan?.rightSpeakerKey
        return DialogueUi(
            line = line,
            portrait = portrait,
            voiceCue = line.voiceCue,
            remainingBridgePieces = if (line.id in bridgeLines) {
                val flags = sessionStore.state.value.completedMilestones
                bridgeMembers.filterNot { "ms_w6_bridge_${it}_anchor" in flags }.toSet()
            } else null,
            canDismiss = session?.choices()?.isNotEmpty() == true,
            isTopicHub = session?.isTopicHub() == true,
            isPuzzleChoice = session?.isPuzzleChoice() == true,
            choiceHeading = session?.choiceHeading(),
            // The recording has the same cadence each time Nova tests the latch.
            skipTypewriter = session?.isCurrentLineRevisited() == true && !line.replayOnRevisit,
            displaySpeaker = resolveDialogueDisplaySpeaker(line.speaker),
            sceneMode = effectiveMode,
            speakerOnRight = speakerOnRight,
            counterpartSpeaker = counterpartSpeaker,
            counterpartPortrait = counterpartPortrait,
            counterpartOnRight = counterpartOnRight,
            isRadioTransmission = isRadio
        )
    }

    private fun buildDialogueChoices(session: DialogueSession?): List<DialogueChoiceUi> {
        if (session == null) return emptyList()
        return session.choices().map { option ->
            DialogueChoiceUi(
                id = option.id,
                label = option.text,
                isExit = session.isExitOption(option),
                isVisited = session.isOptionVisited(option.id),
                isFavorOrReward = session.hasFavorOrReward(option)
            )
        }
    }

    private fun sceneIdForBlock(block: BlockedDirection?): String? {
        val type = block?.type?.lowercase(Locale.getDefault()) ?: return null
        return when (type) {
            "lock" -> "scene_blocked_lock"
            "enemy" -> "scene_blocked_enemy"
            else -> null
        }
    }

    private fun handleReward(reward: EventReward) {
        val parts = mutableListOf<String>()
        val showToast = reward.presentation == "toast"
        reward.xp?.takeIf { it > 0 }?.let { amount ->
            explorationXpAwarder.award(amount)
            parts.add("$amount XP")
            emitEvent(ExplorationEvent.XpGained(amount))
        }
        reward.ap?.takeIf { it > 0 }?.let { amount ->
            sessionStore.addAp(amount)
            parts.add("$amount AP")
        }
        reward.credits?.takeIf { it > 0 }?.let { amount ->
            sessionStore.addCredits(amount)
            parts.add("$amount credits")
            if (!showToast) promptManager.enqueue(
                ItemGrantedPrompt(
                    itemName = "+$amount Credits",
                    quantity = 1,
                    itemId = "currency_credits",
                    description = "Dominion scrip added to colony ledger.",
                    category = "currency"
                )
            )
        }
        val aggregatedItems = linkedMapOf<String, Int>()
        reward.items.filter { it.itemId.isNotBlank() }.forEach { item ->
            aggregatedItems[item.itemId] = aggregatedItems.getOrDefault(item.itemId, 0) +
                (item.quantity ?: 1).coerceAtLeast(1)
        }
        for ((itemId, qty) in aggregatedItems) {
            inventoryService.addItem(itemId, qty)
            val name = inventoryService.itemDisplayName(itemId)
            parts.add("$qty x $name")
            emitEvent(ExplorationEvent.ItemGranted(name, qty))
        }
        if (aggregatedItems.isNotEmpty()) {
            sessionStore.setInventory(inventoryService.snapshot())
        }
        if (!showToast && aggregatedItems.isNotEmpty()) {
            val sequenceId = "reward_${UUID.randomUUID()}"
            aggregatedItems.entries.forEachIndexed { index, (itemId, qty) ->
                promptManager.enqueue(
                    itemGrantedPrompt(
                        itemId = itemId,
                        quantity = qty,
                        sequenceId = sequenceId,
                        sequenceIndex = index + 1,
                        sequenceTotal = aggregatedItems.size
                    )
                )
            }
        }
        if (parts.isNotEmpty()) {
            val rewardText = "Reward: ${parts.joinToString(", ")}"
            postStatus(rewardText)
            if (showToast) emitEvent(ExplorationEvent.ShowToast("reward", rewardText))
        }
        refreshCurrentRoomBlockedDirections()
    }

    private fun itemGrantedPrompt(
        itemId: String,
        quantity: Int,
        sequenceId: String? = null,
        sequenceIndex: Int = 1,
        sequenceTotal: Int = 1
    ): ItemGrantedPrompt {
        val item = inventoryService.itemDetail(itemId)
        return ItemGrantedPrompt(
            itemName = item?.name ?: inventoryService.itemDisplayName(itemId),
            quantity = quantity.coerceAtLeast(1),
            itemId = itemId,
            description = item?.description,
            category = item?.equipment?.slot
                ?: item?.categoryOverride
                ?: item?.type,
            sequenceId = sequenceId,
            sequenceIndex = sequenceIndex,
            sequenceTotal = sequenceTotal
        )
    }

    private fun handleItemAcquired(itemId: String) {
        if (itemId.isBlank()) return
        val itemType = inventoryService.itemDetail(itemId)?.type
        eventManager.handleTrigger(
            type = "item_acquired",
            payload = EventPayload.ItemAcquired(itemId, itemType)
        )
    }

    private fun handleDialogueTrigger(trigger: String): Boolean {
        val actions = DialogueTriggerParser.parse(trigger)
        if (actions.isEmpty()) return false
        eventManager.performActions(actions)
        return true
    }

    private fun triggerPlayerAction(actionId: String?, itemId: String? = null) {
        if (actionId.isNullOrBlank()) return
        if (actionId.equals("new_game_spawn_player_and_fade", ignoreCase = true)) {
            initialFadePrimed = true
            _uiState.update { it.copy(forceBlackScreen = true) }
        }
        if (actionId.equals("astra_launch_simulation", ignoreCase = true)) {
            playUiCue("terminal_boot")
            _uiState.update { it.copy(isSimulationDeckVisible = true, availableSimulations = com.example.starborn.feature.exploration.presentation.AstraCatalog.availableSimulations(sessionStore.state.value)) }
        }
        if (actionId == "astra_recreation" && sessionStore.state.value.hubId == AstraTravel.HUB_ID) {
            val reconciled = arcadeService.reconcileCraftedCoresInInventory()
            if (reconciled > 0) {
                postStatus(
                    if (reconciled == 1) "Installed a restored arcade cabinet in the Recreation Lounge."
                    else "Installed $reconciled restored arcade cabinets in the Recreation Lounge."
                )
            }
            val catalogArcades = com.example.starborn.feature.exploration.presentation.AstraCatalog.arcades
            val entries = catalogArcades
                .filter { !isBurgQuestSession || it.id == ArcadeIds.DEEP_MINE }
                .map { game ->
                    val prog = arcadeService.progress(game.id)
                    com.example.starborn.feature.exploration.presentation.AstraArcadeStatusUi(
                        id = game.id,
                        title = game.title,
                        worldHint = game.worldHint,
                        discovered = prog.discovered,
                        installed = prog.installed,
                        highScore = prog.highScore,
                        claimedTiers = prog.claimedTiers,
                        playCount = prog.playCount
                    )
                }
            _uiState.update {
                it.copy(
                    isAstraRecreationVisible = true,
                    astraArcades = catalogArcades.filter { game ->
                        arcadeService.progress(game.id).installed && (!isBurgQuestSession || game.id == ArcadeIds.DEEP_MINE)
                    },
                    astraArcadeEntries = entries,
                    astraArcadeTokens = arcadeService.tokenBalance(),
                    astraPrizesAvailable = !isBurgQuestSession
                )
            }
        }
        val ship = sessionStore.state.value
        if (ship.hubId == AstraTravel.HUB_ID) {
            when (actionId) {
                "astra_chime_archive" -> {
                    val isolated = "ms_w6_elara_voice_isolated" in ship.completedMilestones
                    playUiCue(if (isolated) "sfx_astra_chime_elara" else "sfx_intro_chime_charge")
                    startImmediateDialogue(if (isolated) "line:astra_chime_elara" else "line:astra_chime_listen")
                }
                "astra_crew_checkin" -> {
                    val chapter = ship.astraConversationChapter()
                    val seated = ship.partyMembers.containsAll(listOf("zeke", "orion", "gh0st"))
                    val commonState = ship.roomStates["astra_common_room"].orEmpty()
                    val exchange = "astra_table_$chapter"
                    val nextPairExchange = eligibleAstraPairScenes(ship)
                        .firstOrNull { !isAstraPairHeard(ship, it.id) }
                        ?.id
                    when {
                        !seated && nextPairExchange != null -> startImmediateDialogue("line:$nextPairExchange")
                        !seated -> startImmediateDialogue("line:astra_table_early")
                        commonState[exchange] != true -> startImmediateDialogue("line:$exchange")
                        nextPairExchange != null -> startImmediateDialogue("line:$nextPairExchange")
                        else -> startImmediateDialogue("line:astra_table_between")
                    }
                }
                "astra_cargo_records", "astra_cargo_manifest", "astra_relic_array", "astra_crew_downtime" -> {
                    val section = when (actionId) {
                        "astra_cargo_records" -> "records"
                        "astra_cargo_manifest" -> "cargo"
                        "astra_relic_array" -> "relics"
                        else -> "quarters"
                    }
                    if (section != "quarters") playUiCue("terminal_boot")
                    val journal = if (section == "records") fishingService.getJournal() else emptyList()
                    _uiState.update { it.copy(astraFacility = astraFacility(section, ship, inventoryService::itemDetail, journal)) }
                }
            }
        }
        if (actionId.equals("astra_open_catch_log", ignoreCase = true) && sessionStore.state.value.hubId == AstraTravel.HUB_ID) {
            _uiState.update { it.copy(isCatchLogVisible = true, fishingJournal = fishingService.getJournal()) }
        }
        if (actionId.equals("astra_open_tape_deck", ignoreCase = true)) {
            reconcileGreatFrontierArchiveMilestones()
            playUiCue("menu_open")
            _uiState.update { it.copy(isTapeDeckVisible = true) }
        }
        if (actionId.equals("astra_nav_console", ignoreCase = true)) {
            val flight = sessionStore.state.value
            if (firstAstraDepartureInFlight(flight)) return
            if (firstAstraDeparturePending(flight)) {
                if (flight.roomId == "astra_bridge" && "reboot_bridge_relic" in flight.questTasksCompleted["w2_mq05"].orEmpty()) {
                    startImmediateDialogue("line:w2_departure_entry")
                } else {
                    playUiCue("error")
                    postStatus("Restore the Astra's systems before plotting departure.")
                }
                return
            }
            playUiCue("terminal_boot")
            val dock = AstraTravel.dockingLocation(sessionStore.state.value, worldAssets.loadHubs(), worldAssets.loadHubNodes())
            _uiState.update { it.copy(
                isAstraNavConsoleVisible = true,
                astraDockedTitle = dock.title.substringAfter(": "),
                astraDockedWorldId = dock.worldId,
                astraDestinations = AstraTravel.availableDestinations(sessionStore.state.value),
                astraRouteHint = if (isBurgQuestSession) "Inter-world travel is unavailable during this demo. Explore the ship instead." else AstraTravel.navigationHint(sessionStore.state.value)
            ) }
            return
        }
        if (actionId.equals("astra_disembark", ignoreCase = true)) {
            disembarkAstra()
            return
        }
        if (actionId.equals("source_board_astra", ignoreCase = true)) {
            if (sessionStore.state.value.roomId?.startsWith("source_") == true &&
                "ms_game_complete" !in sessionStore.state.value.completedMilestones) {
                showInspection("The Astra's hull signal stays out of reach beyond the Tear until the Source is settled.")
                return
            }
            boardAstraFromWorld()
            return
        }
        eventManager.handleTrigger("player_action", EventPayload.Action(actionId, itemId))
    }

    fun dismissAstraNavConsole() {
        if (_uiState.value.astraTransitTitle != null) return
        _uiState.update { it.copy(isAstraNavConsoleVisible = false, astraArrivalTitle = null) }
    }

    fun dismissBurgQuestAstraExitDialog() {
        _uiState.update { it.copy(showBurgQuestAstraExitDialog = false) }
    }

    fun travelToWorldFromAstra(worldId: String, hubId: String, roomId: String, nodeId: String) {
        viewModelScope.launch(dispatchers.main) {
            if (_uiState.value.astraTransitTitle != null || _uiState.value.astraArrivalTitle != null) return@launch
            if (isBurgQuestSession) {
                dismissAstraNavConsole()
                _uiState.update { it.copy(showBurgQuestAstraExitDialog = true) }
                return@launch
            }
            val session = sessionStore.state.value
            if (firstAstraDeparturePending(session)) {
                postStatus("Use the bridge nav console to prepare the first departure.")
                return@launch
            }
            val destination = AstraTravel.availableDestinations(session).firstOrNull {
                it.worldId == worldId && it.hubId == hubId && it.roomId == roomId && it.nodeId == nodeId
            }
            if (session.hubId != AstraTravel.HUB_ID || session.roomId != "astra_bridge" || destination == null) {
                postStatus("That route is not available yet.")
                return@launch
            }
            val dock = AstraTravel.dockingLocation(session, worldAssets.loadHubs(), worldAssets.loadHubNodes())
            if (dock.worldId == worldId) return@launch
            val title = destination.title.substringAfter(": ")
            _uiState.update { it.copy(astraTransitTitle = title) }
            playUiCue("menu_action")
            delay(1400)
            // A null return room records a regional-map dock and survives save/restore.
            sessionStore.setAstraReturnLocation(worldId, hubId, null)
            respawnDefeatedEnemiesForWorld(dock.worldId)
            respawnDefeatedEnemiesForWorld(worldId)
            _uiState.update { it.copy(astraTransitTitle = null, astraArrivalTitle = title,
                astraDockedTitle = title, astraDockedWorldId = worldId) }
        }
    }

    private fun boardAstraFromWorld() {
        viewModelScope.launch(dispatchers.main) {
            val session = sessionStore.state.value
            if (session.hubId == AstraTravel.HUB_ID) return@launch
            sessionStore.setAstraReturnLocation(session.worldId, session.hubId, session.roomId)
            sessionStore.setLocation("world_astra", AstraTravel.HUB_ID, AstraTravel.ENTRY_ROOM_ID)
            sessionStore.visitNode(AstraTravel.NODE_ID)
            warpToRoom(AstraTravel.ENTRY_ROOM_ID, ScriptedTravelStyle.ASTRA_BOARDING)
            postStatus("Astra boarding sequence complete.")
        }
    }

    fun dismissSimulationDeck() {
        _uiState.update { it.copy(isSimulationDeckVisible = false) }
    }

    fun disembarkAstra() {
        viewModelScope.launch(dispatchers.main) {
            val session = sessionStore.state.value
            if (_uiState.value.astraTransitTitle != null) return@launch
            if (isBurgQuestSession && session.hubId == AstraTravel.HUB_ID) {
                dismissAstraNavConsole()
                _uiState.update { it.copy(showBurgQuestAstraExitDialog = true) }
                return@launch
            }
            if (session.hubId != AstraTravel.HUB_ID ||
                (session.roomId != AstraTravel.ENTRY_ROOM_ID && _uiState.value.astraArrivalTitle == null)) return@launch
            if (firstAstraDepartureInFlight(session)) {
                postStatus("The Astra is in flight. Return to the bridge.")
                return@launch
            }
            val dock = AstraTravel.dockingLocation(session, worldAssets.loadHubs(), worldAssets.loadHubNodes())
            dismissAstraNavConsole()
            val returningToMap = AstraTravel.disembarksToMap(session)
            sessionStore.setLocation(dock.worldId, dock.hubId, if (returningToMap) null else dock.roomId)
            if (returningToMap) {
                playRoomAudio(dock.hubId, null)
                emitEvent(ExplorationEvent.ReturnToHub)
            } else {
                sessionStore.visitNode(dock.nodeId)
                warpToRoom(dock.roomId, ScriptedTravelStyle.AIRLOCK)
            }
            sessionStore.clearAstraReturnLocation()
            if (returningToMap) playUiCue("menu_action")
            postStatus("Disembarked from the Astra.")
        }
    }

    fun launchSimulationCombat(enemyIds: List<String>) {
        if (_uiState.value.currentRoom?.id != "astra_simulation_deck") return
        if (com.example.starborn.feature.exploration.presentation.AstraCatalog.availableSimulations(sessionStore.state.value)
                .none { it.enemyIds == enemyIds }) {
            postStatus("This simulation unlocks after the crew discovers its campaign encounter.")
            return
        }
        dismissSimulationDeck()
        setRecoverableEncounter(EncounterDescriptor(enemyIds.map { EncounterEnemyInstance(enemyId = it) }))
        emitEvent(ExplorationEvent.EnterCombat(enemyIds))
    }

    fun dismissTapeDeck() {
        if (_uiState.value.playingTapeId != null) stopTapeTrack()
        _uiState.update { it.copy(isTapeDeckVisible = false) }
    }

    private fun extractScreenedTapeIds(state: GameSessionState): Set<String> {
        val flags = state.roomStates[com.example.starborn.feature.exploration.presentation.AstraCatalog.TAPE_ARCHIVE_ROOM_STATE_KEY].orEmpty()
        return com.example.starborn.feature.exploration.presentation.AstraCatalog.films
            .map { it.first }
            .filterTo(linkedSetOf()) { tapeId ->
                flags[com.example.starborn.feature.exploration.presentation.AstraCatalog.tapeScreenedFlag(tapeId)] == true
            }
    }

    private fun reconcileGreatFrontierArchiveMilestones() {
        val current = sessionStore.state.value
        val presentations = com.example.starborn.feature.exploration.presentation.AstraCatalog.filmPresentations.values
        var ownedCount = 0
        presentations.forEach { film ->
            val owned = current.inventory.getOrDefault(film.tapeId, 0) > 0 ||
                film.milestoneId in current.completedMilestones
            if (owned) {
                ownedCount++
                if (film.milestoneId !in current.completedMilestones) {
                    sessionStore.setMilestone(film.milestoneId)
                }
            }
        }
        val completeMilestone = com.example.starborn.feature.exploration.presentation.AstraCatalog.GREAT_FRONTIER_COMPLETE_MILESTONE
        if (ownedCount == presentations.size && completeMilestone !in sessionStore.state.value.completedMilestones) {
            sessionStore.setMilestone(completeMilestone)
        }
    }

    fun playTapeTrack(tapeId: String, trackCueId: String) {
        playUiCue("tape_insert")
        sessionStore.setRoomState(
            com.example.starborn.feature.exploration.presentation.AstraCatalog.TAPE_ARCHIVE_ROOM_STATE_KEY,
            com.example.starborn.feature.exploration.presentation.AstraCatalog.tapeScreenedFlag(tapeId),
            true
        )
        reconcileGreatFrontierArchiveMilestones()
        _uiState.update {
            it.copy(
                playingTapeId = tapeId,
                isTapePaused = false,
                screenedTapeIds = it.screenedTapeIds + tapeId
            )
        }
        emitAudioCommands(
            audioRouter.commandsForLayerOverride(
                AudioCueType.MUSIC,
                cueId = trackCueId,
                loop = false,
                restartFromBeginning = true
            ) + AudioCommand.Duck(AudioCueType.AMBIENT, gain = 0f, fadeMs = 360L)
        )
        postStatus("Great Frontier screening started.")
    }

    fun setTapePaused(paused: Boolean) {
        if (_uiState.value.playingTapeId == null || _uiState.value.isTapePaused == paused) return
        _uiState.update { it.copy(isTapePaused = paused) }
        playUiCue("click")
        if (paused) {
            emitAudioCommands(listOf(AudioCommand.Restore(AudioCueType.AMBIENT, fadeMs = 480L)))
        } else {
            emitAudioCommands(listOf(AudioCommand.Duck(AudioCueType.AMBIENT, gain = 0f, fadeMs = 320L)))
        }
    }

    fun cycleTapePlaybackMode() {
        val modes = com.example.starborn.feature.exploration.presentation.GreatFrontierPlaybackMode.values()
        val next = modes[(_uiState.value.tapePlaybackMode.ordinal + 1) % modes.size]
        setTapePlaybackMode(next)
    }

    fun setTapePlaybackMode(mode: com.example.starborn.feature.exploration.presentation.GreatFrontierPlaybackMode) {
        if (_uiState.value.tapePlaybackMode == mode) return
        _uiState.update { it.copy(tapePlaybackMode = mode) }
        playUiCue("click")
    }

    fun stepAdjacentOwnedTape(delta: Int) {
        if (delta == 0) return
        val session = sessionStore.state.value
        val owned = com.example.starborn.feature.exploration.presentation.AstraCatalog.films.filter { (tapeId) ->
            session.inventory.getOrDefault(tapeId, 0) > 0
        }
        if (owned.isEmpty()) return
        val currentId = _uiState.value.playingTapeId
        val currentIdx = owned.indexOfFirst { it.first == currentId }
        val nextIdx = if (currentIdx < 0) {
            if (delta > 0) 0 else owned.lastIndex
        } else {
            Math.floorMod(currentIdx + delta, owned.size)
        }
        val (nextTapeId, nextCueId) = owned[nextIdx]
        playTapeTrack(nextTapeId, nextCueId)
    }

    fun onTapeTrackEnded(finishedTapeId: String) {
        val activeTapeId = _uiState.value.playingTapeId ?: return
        if (activeTapeId != finishedTapeId) return
        when (_uiState.value.tapePlaybackMode) {
            com.example.starborn.feature.exploration.presentation.GreatFrontierPlaybackMode.SINGLE -> {
                stopTapeTrack()
            }
            com.example.starborn.feature.exploration.presentation.GreatFrontierPlaybackMode.LOOP -> {
                val cueId = com.example.starborn.feature.exploration.presentation.AstraCatalog.filmPresentations[activeTapeId]?.cueId
                    ?: return stopTapeTrack()
                _uiState.update { it.copy(isTapePaused = false) }
                emitAudioCommands(
                    audioRouter.commandsForLayerOverride(
                        AudioCueType.MUSIC,
                        cueId = cueId,
                        loop = false,
                        restartFromBeginning = true
                    ) + AudioCommand.Duck(AudioCueType.AMBIENT, gain = 0f, fadeMs = 240L)
                )
            }
            com.example.starborn.feature.exploration.presentation.GreatFrontierPlaybackMode.MARATHON -> {
                val session = sessionStore.state.value
                val owned = com.example.starborn.feature.exploration.presentation.AstraCatalog.films.filter { (tapeId) ->
                    session.inventory.getOrDefault(tapeId, 0) > 0
                }
                val currentIdx = owned.indexOfFirst { it.first == activeTapeId }
                if (currentIdx >= 0 && currentIdx + 1 < owned.size) {
                    val (nextTapeId, nextCueId) = owned[currentIdx + 1]
                    playTapeTrack(nextTapeId, nextCueId)
                } else {
                    stopTapeTrack()
                }
            }
        }
    }

    fun stopTapeTrack() {
        _uiState.update { it.copy(playingTapeId = null, isTapePaused = false) }
        emitAudioCommands(
            listOf(AudioCommand.Restore(AudioCueType.AMBIENT, fadeMs = 520L)) +
                audioRouter.commandsForLayerOverride(AudioCueType.MUSIC, stop = true)
        )
        playRoomAudio(sessionStore.state.value.hubId, _uiState.value.currentRoom?.id)
    }

    init {
        viewModelScope.launch(dispatchers.main) {
            sessionStore.state.distinctUntilChanged { previous, next ->
                previous.copy(enemyPartyStates = next.enemyPartyStates) == next
            }.collect { newState ->
                if (observedRestorationVersion != sessionStore.restorationVersion && authoredRoomsById.isNotEmpty()) {
                    synchronizeRestoredWorld(newState)
                }
                newState.roomStates.forEach { (rId, flags) ->
                    val existing = roomStates.getOrPut(rId) { mutableMapOf() }
                    flags.forEach { (k, v) ->
                        if (existing[k] != v) {
                            existing[k] = v
                            updateRoomModelState(rId, k, v)
                        }
                    }
                }
                scheduleNovaBuildTutorial(newState)
                sessionStore.takeEquipmentRestoreNotice()?.let(::postStatus)
                val partyStatus = buildPartyStatusUi(
                    sessionState = newState,
                    charactersById = charactersById,
                    levelingManager = levelingManager,
                    skillsById = skillsById,
                    maxHpFor = { maximumHp(it, newState) }
                )
                val progressionSummary = buildProgressionSummaryUi(
                    sessionState = newState,
                    charactersById = charactersById,
                    levelingManager = levelingManager,
                    maxHpFor = { maximumHp(it, newState) }
                )
                _uiState.update { current ->
                    val overlay = current.skillTreeOverlay?.characterId?.let { characterId ->
                        buildSkillTreeOverlay(characterId, newState)
                    }
                    val visibleNpcs = current.currentRoom?.let { room ->
                        visibleNpcsForRoom(room, newState.completedMilestones)
                    } ?: current.npcs
                    val updatedActions = current.currentRoom?.let { parseActions(it) } ?: current.actions
                    val activeJournal = buildQuestSummariesFromSession(
                        questIds = newState.activeQuests,
                        session = newState,
                        completed = false,
                        questRepository = questRepository
                    )
                    val completedJournal = buildQuestSummariesFromSession(
                        questIds = newState.completedQuests,
                        session = newState,
                        completed = true,
                        questRepository = questRepository
                    )
                    current.copy(
                        completedMilestones = newState.completedMilestones,
                        screenedTapeIds = extractScreenedTapeIds(newState),
                        isGreatFrontierComplete = com.example.starborn.feature.exploration.presentation.AstraCatalog.GREAT_FRONTIER_COMPLETE_MILESTONE in newState.completedMilestones ||
                            com.example.starborn.feature.exploration.presentation.AstraCatalog.films.all { (tapeId) -> newState.inventory.getOrDefault(tapeId, 0) > 0 },
                        astraBerthRoomId = newState.astraReturnRoomId,
                        completedEvents = newState.completedEvents,
                        activeMeal = newState.activeMealBuff,
                        activeQuests = newState.activeQuests,
                        completedQuests = newState.completedQuests,
                        failedQuests = newState.failedQuests,
                        trackedQuestId = newState.trackedQuestId,
                        questLogActive = activeJournal,
                        questLogCompleted = completedJournal,
                        npcs = visibleNpcs,
                        npcPresenceNames = current.npcPresenceNames + ("orion" to
                            if (orionIdentityKnown(newState)) "Orion" else "???"),
                        actions = updatedActions,
                        actionHints = current.currentRoom?.let { buildActionHints(it, updatedActions) } ?: current.actionHints,
                        partyStatus = partyStatus,
                        partyMemberDetails = current.partyMemberDetails?.let { details ->
                            val member = partyStatus.members.firstOrNull { it.id == details.id }
                            details.copy(hpLabel = member?.hpLabel, hpProgress = member?.hpProgress)
                        },
                        progressionSummary = progressionSummary,
                        equippedItems = newState.equippedItems,
                        equippedWeapons = newState.equippedWeapons,
                        equippedArmors = newState.equippedArmors,
                        skillTreeOverlay = overlay,
                        isTinkeringTutorialActive = tutorialsEnabled &&
                            "ms_w1_mq01_workshop_briefed" in newState.completedMilestones &&
                            "ms_w1_mq01_cryo_repaired" !in newState.completedMilestones,
                        isGearTutorialActive = tutorialsEnabled && OpeningEquipmentGuide.needsGuidance(newState)
                    )
                }
                viewModelScope.launch(dispatchers.main) {
                    kotlinx.coroutines.yield()
                    maybeReviewBotanistScans()
                }
                eventManager.reconcileRecordedVictories()
                viewModelScope.launch(dispatchers.main) { kotlinx.coroutines.yield(); recoverNeonCore() }
                val prevInventory = lastObservedInventory
                lastObservedInventory = newState.inventory
                val gainedNewItem = prevInventory != null && newState.inventory.any { (id, qty) -> qty > (prevInventory[id] ?: 0) }
                if (gainedNewItem) {
                    maybeOfferOpeningEquipment(newState)
                }
                if ("ms_w1_mq01_cryo_repaired" in newState.completedMilestones) {
                    promptManager.discardMatching { it.id == "tut_tinker_open_menu" }
                    if (!tutorialManager.hasCompleted("tut_tinker_open_menu")) {
                        tutorialManager.markCompleted("tut_tinker_open_menu")
                    }
                }
                updateActionHints(_uiState.value.currentRoom)
                updateUnlockedAreas(newState.unlockedAreas)
                updateUnlockedExits(newState.unlockedExits)
                if (!_uiState.value.isLoading) {
                    roomsById.keys.forEach { roomId ->
                        reevaluateBlockedDirections(roomId, silent = false)
                    }
                    // Discovery and gate changes can rename/unlock an exit without moving rooms.
                    _uiState.value.currentRoom?.let { room ->
                        val minimap = buildMinimapState(room)
                        val fullMap = buildFullMapState(room)
                        _uiState.update { it.copy(minimap = minimap, fullMap = fullMap) }
                    }
                }
                val currentRoomId = _uiState.value.currentRoom?.id
                if (!hubMenu && !_uiState.value.isLoading && newState.roomId != null &&
                    newState.roomId != currentRoomId && newState.roomId != inFlightTravelRoomId
                ) {
                    newState.roomId?.let { warpToRoom(it) }
                }
            }
        }

        viewModelScope.launch(dispatchers.main) {
            inventoryService.state.collect { entries ->
                val preview = entries
                    .sortedBy { it.item.name.lowercase(Locale.getDefault()) }
                    .map { entry ->
                        val preparedMeal = craftingService.isPreparedMeal(entry.item.id)
                        InventoryPreviewItemUi(
                            id = entry.item.id,
                            name = entry.item.name,
                            quantity = entry.quantity,
                            type = entry.item.type,
                            description = entry.item.description,
                            effect = entry.item.effect,
                            equipment = entry.item.equipment,
                            combatOnly = com.example.starborn.domain.inventory.FieldItemRules.isCombatOnly(entry.item, preparedMeal),
                            isPreparedMeal = preparedMeal
                        )
                    }
                _uiState.update { it.copy(inventoryPreview = preview) }
            }
        }

        // Seed inventory preview immediately from any already-loaded inventory so the UI isn't empty on first open.
        val initialEntries = inventoryService.state.value
        if (initialEntries.isNotEmpty()) {
                val initialPreview = initialEntries
                    .sortedBy { it.item.name.lowercase(Locale.getDefault()) }
                    .map { entry ->
                        val preparedMeal = craftingService.isPreparedMeal(entry.item.id)
                        InventoryPreviewItemUi(
                            id = entry.item.id,
                            name = entry.item.name,
                            quantity = entry.quantity,
                            type = entry.item.type,
                            description = entry.item.description,
                            effect = entry.item.effect,
                            equipment = entry.item.equipment,
                            combatOnly = com.example.starborn.domain.inventory.FieldItemRules.isCombatOnly(entry.item, preparedMeal),
                            isPreparedMeal = preparedMeal
                        )
                    }
            _uiState.update { it.copy(inventoryPreview = initialPreview) }
        } else if (sessionStore.state.value.inventory.isNotEmpty()) {
            val snapshotPreview = buildPreviewFromSnapshot(sessionStore.state.value.inventory)
            if (snapshotPreview.isNotEmpty()) {
                _uiState.update { it.copy(inventoryPreview = snapshotPreview) }
            }
        }

        viewModelScope.launch(dispatchers.main) {
            // Ensure inventory is visible even when starting from a room without entering a hub first.
            var restoredFromSession = false
            sessionStore.state.collect { state ->
                if (!restoredFromSession && inventoryService.snapshot().isEmpty() && state.inventory.isNotEmpty()) {
                    inventoryService.restore(state.inventory)
                    restoredFromSession = true
                    val snapshotPreview = buildPreviewFromSnapshot(state.inventory)
                    if (snapshotPreview.isNotEmpty()) {
                        _uiState.update { it.copy(inventoryPreview = snapshotPreview) }
                    }
                } else if (_uiState.value.inventoryPreview.isEmpty() && state.inventory.isNotEmpty()) {
                    val snapshotPreview = buildPreviewFromSnapshot(state.inventory)
                    if (snapshotPreview.isNotEmpty()) {
                        _uiState.update { it.copy(inventoryPreview = snapshotPreview) }
                    }
                }
            }
        }

        viewModelScope.launch(dispatchers.main) {
            milestoneManager.history.collect { history ->
                _uiState.update { current ->
                    val bands = history.takeLast(MILESTONE_BAND_LIMIT)
                        .asReversed()
                        .map { event -> MilestoneBandUi(event.id, event.message) }
                    current.copy(
                        milestoneHistory = history,
                        milestoneBands = bands
                    )
                }
            }
        }

        viewModelScope.launch(dispatchers.main) {
            environmentThemeManager.state.collect { themeState ->
                val environmentId = themeState.environmentId
                if (!environmentId.isNullOrBlank()) {
                    val resolvedTheme = themeState.theme ?: themeRepository.getTheme(environmentId)
                    val resolvedStyle = themeState.style ?: themeRepository.getStyle(environmentId)
                    _uiState.update {
                        it.copy(
                            theme = resolvedTheme ?: it.theme,
                            themeStyle = resolvedStyle ?: it.themeStyle
                        )
                    }
                }
            }
        }

        viewModelScope.launch(dispatchers.main) {
            var previousActive: Set<String> = questRuntimeManager.state.value.activeQuestIds
            var previousCompleted: Set<String> = questRuntimeManager.state.value.completedQuestIds
            var previousStages: Map<String, String> = questRuntimeManager.state.value.stageProgress
            var firstEmission = true
            questRuntimeManager.state.collect { questState ->
                val activeChanged = questState.activeQuestIds != previousActive
                val completedChanged = questState.completedQuestIds != previousCompleted
                val stageChanges = if (firstEmission) {
                    emptyList()
                } else {
                    questState.stageProgress.mapNotNull { (questId, stageId) ->
                        val previousStage = previousStages[questId]
                        if (stageId != previousStage) {
                            questId to stageId
                        } else {
                            null
                        }
                    }
                }
                _uiState.update { current ->
                    val relevantLogs = questState.recentLog.filter { entry ->
                        questState.trackedQuestId.isNullOrBlank() || entry.questId.equals(questState.trackedQuestId, ignoreCase = true)
                    }
                    val sessionSnapshot = sessionStore.state.value
                    val activeJournal = questState.activeJournal
                        .map { it.toUiSummary() }
                        .ifEmpty {
                            buildQuestSummariesFromSession(
                                questIds = questState.activeQuestIds.ifEmpty { sessionSnapshot.activeQuests },
                                session = sessionSnapshot,
                                completed = false,
                                questRepository = questRepository
                            )
                        }
                    val completedJournal = questState.completedJournal
                        .map { it.toUiSummary() }
                        .ifEmpty {
                            buildQuestSummariesFromSession(
                                questIds = questState.completedQuestIds.ifEmpty { sessionSnapshot.completedQuests },
                                session = sessionSnapshot,
                                completed = true,
                                questRepository = questRepository
                            )
                        }
                    val activeQuestIds = questState.activeQuestIds.ifEmpty { sessionSnapshot.activeQuests }
                    val completedQuestIds = questState.completedQuestIds.ifEmpty { sessionSnapshot.completedQuests }
                    val failedQuestIds = questState.failedQuestIds.ifEmpty { sessionSnapshot.failedQuests }
                    val trackedQuestId = questState.trackedQuestId ?: sessionSnapshot.trackedQuestId
                    var updated = current.copy(
                        activeQuests = activeQuestIds,
                        completedQuests = completedQuestIds,
                        failedQuests = failedQuestIds,
                        trackedQuestId = trackedQuestId,
                        questLogEntries = relevantLogs.map { it.toUiEntry(questRepository) },
                        questLogActive = activeJournal,
                        questLogCompleted = completedJournal
                    )
                    current.questDetail?.id?.let { openId ->
                        val refreshed = buildQuestDetail(
                            questId = openId,
                            questState = questState,
                            questRepository = questRepository,
                            runtimeManager = questRuntimeManager,
                            inventoryService = inventoryService
                        )
                        updated = updated.copy(questDetail = refreshed)
                    }
                    updated
                }
                if (!firstEmission && (activeChanged || completedChanged)) {
                    emitEvent(ExplorationEvent.QuestUpdated(questState.activeQuestIds, questState.completedQuestIds))
                    postStatus("Quest log updated")
                    updateActionHints(_uiState.value.currentRoom)
                }
                if (firstEmission) {
                    questState.stageProgress.forEach { (questId, stageId) ->
                        scheduleQuestStageTutorials(questId, stageId)
                    }
                } else {
                    stageChanges.forEach { (questId, stageId) ->
                        scheduleQuestStageTutorials(questId, stageId)
                    }
                }
                previousActive = questState.activeQuestIds
                previousCompleted = questState.completedQuestIds
                previousStages = questState.stageProgress
                firstEmission = false
            }
        }

        viewModelScope.launch(dispatchers.main) {
            uiState.collect { ui ->
                promptManager.setPresentationBlocked("field-menu", ui.isMenuOverlayVisible)
                promptManager.setPresentationBlocked("exploration-scene",
                    ui.copy(isMenuOverlayVisible = false).hasModalScene() ||
                        ui.narrationPrompt != null || ui.eventAnnouncement != null)
            }
        }

        viewModelScope.launch(dispatchers.main) {
            promptManager.state.collect { promptState ->
                _uiState.update { it.copy(prompt = promptState.current) }
            }
        }

        viewModelScope.launch(dispatchers.main) {
            tutorialManager.runtimeState.collect { tutorialState ->
                _uiState.update { it.copy(tutorialState = tutorialState) }
            }
        }

        viewModelScope.launch(dispatchers.main) {
            cinematicCoordinator.state.collect { playback ->
                applyCinematicMusicCue(playback)
                _uiState.update { it.copy(cinematic = playback?.toUiState()) }
            }
        }
    }

    /**
     * Cinematic music is routed through [audioRouter] rather than played directly by
     * the overlay, so the router's notion of the current track stays accurate. Without
     * that, the next room's audio has no idea a cinematic track is playing and cannot
     * hand over from it — the track would simply keep looping under the room.
     */
    private fun world2Shot(scene: String, index: Int): Boolean {
        fun music(id: String, gain: Float) = emitAudioCommands(
            audioRouter.commandsForLayerOverride(AudioCueType.MUSIC, cueId = id, gain = gain))
        fun duck(bus: AudioCueType, value: Float, ms: Long) =
            emitAudioCommands(listOf(AudioCommand.Duck(bus, value, ms, absoluteLevel = bus == AudioCueType.MUSIC)))
        when (scene) {
            "scene_w2_orion_awakening" -> when (index) {
                0 -> {
                    duck(AudioCueType.AMBIENT, .06f, 420)
                    shotSound = viewModelScope.launch(dispatchers.main) {
                        delay(1050)
                        emitAudioCommands(audioRouter.commandsForLayerOverride(AudioCueType.MUSIC,
                            stop = true, fadeMs = 600))
                    }
                }
                1 -> {
                    // A fast advance must also leave the swipe waiting in silence.
                    emitAudioCommands(audioRouter.commandsForLayerOverride(AudioCueType.MUSIC,
                        stop = true, fadeMs = 180))
                }
                2 -> shotSound = viewModelScope.launch(dispatchers.main) {
                    World2Cues.perform(World2Cues.unseal, ::emitAudioCommands)
                    music("music_w2_stasis_sanctuary", .68f)
                }
            }
            "scene_anchor_drill" -> if (index == 5) {
                emitAudioCommands(World2Cues.dip(1f, .42f, 90, 920, 560))
                duck(AudioCueType.MUSIC, .47f, 90)
                return true
            }
            "scene_w2_astra_departure" -> when (index) {
                0 -> {
                    cinematicMusicActive = true
                    music("music_zeke_theme", .76f)
                    emitAudioCommands(
                        audioRouter.commandsForLayerOverride(
                            AudioCueType.AMBIENT,
                            cueId = "amb_w2_drive",
                            gain = .54f,
                            fadeMs = 2300L
                        ) + World2Cues.dip(.55f, .65f, 90, 2300, 1100)
                    )
                    return true
                }
                1 -> emitAudioCommands(listOf(World2Cues.sound("ui_click", .24f)))
            }
            "scene_w2_astra_descent" -> {
                flightSound?.cancel()
                cinematicMusicActive = true
                when (index) {
                    0 -> {
                        // Guidance already owns Zeke. Carry its position through the descent.
                        duck(AudioCueType.MUSIC, .68f, 420)
                        duck(AudioCueType.AMBIENT, .55f, 420)
                    }
                    3 -> emitAudioCommands(
                        World2Cues.dip(.70f, .60f, 60, 1100, 420) +
                            World2Cues.sound("sfx_w2_airframe_buffet", .47f, SoundPulse.BUFFET)
                    )
                    5 -> {
                        duck(AudioCueType.MUSIC, 0f, 400)
                        duck(AudioCueType.AMBIENT, 0f, 400)
                    }
                    6 -> shotSound = viewModelScope.launch(dispatchers.main) {
                        delay(440)
                        duck(AudioCueType.MUSIC, .42f, 620)
                    }
                }
                return true
            }
        }
        return false
    }

    private fun applyCinematicMusicCue(playback: CinematicPlaybackState?) {
        if (playback == null) {
            shotSound?.cancel()
            if (lastCinematicMusicStepKey?.startsWith("scene_w2_") == true) {
                emitAudioCommands(listOf(AudioCommand.Restore(AudioCueType.AMBIENT, 300)))
            }
            lastCinematicMusicStepKey = null
            if (cinematicMusicActive) {
                cinematicMusicActive = false
                emitAudioCommands(listOf(AudioCommand.SetMuffle(AudioCueType.MUSIC, amount = 0f, fadeMs = 0L)))
                // Hand the music layer back to the room. Without this the cold open's title theme
                // kept playing straight through the wake-up fade and into Nova's dark bunk: room
                // audio is applied once during load, before the cinematic runs, so the bunk's
                // "stay silent until the light is on" rule was never re-evaluated afterwards.
                viewModelScope.launch(dispatchers.main) {
                    // The coordinator clears playback before running the scene's arrival callback.
                    kotlinx.coroutines.yield()
                    if (cinematicCoordinator.state.value != null) return@launch
                    playRoomAudio(sessionStore.state.value.hubId, _uiState.value.currentRoom?.id)
                    emitAudioCommands(audioRouter.restoreLayer(AudioCueType.MUSIC))
                }
            }
            return
        }
        val stepKey = "${playback.scene.id}:${playback.stepIndex}"
        if (stepKey == lastCinematicMusicStepKey) return
        shotSound?.cancel()
        lastCinematicMusicStepKey = stepKey
        val step = playback.scene.steps.getOrNull(playback.stepIndex) ?: return

        if (world2Shot(playback.scene.id, playback.stepIndex)) return
        if (step.musicCue.isNullOrBlank() && step.musicGain == null) return
        emitAudioCommands(listOf(AudioCommand.SetMuffle(AudioCueType.MUSIC, amount = 0f, fadeMs = 0L)))
        cinematicMusicActive = true
        if (step.musicCue == "music_intro_nova_wordmark" && _uiState.value.forceBlackScreen) {
            novaIntroBridgeActive = true
        }
        dialogueMusicTransitionJob?.cancel()
        dialogueMusicTransitionJob = null
        emitAudioCommands(
            audioRouter.commandsForCinematicMusic(
                step,
                fadeInMs = DIALOGUE_MUSIC_FADE_IN_MS,
                fadeOutMs = DIALOGUE_MUSIC_FADE_OUT_MS
            )
        )
    }

    init {
        loadInitialState()
    }

    private fun scheduleQuestStageTutorials(questId: String, stageId: String) {
        if (!tutorialsEnabled) return
        val quest = questRepository.questById(questId) ?: return
        val stage = quest.stages.firstOrNull { it.id.equals(stageId, ignoreCase = true) } ?: return
        stage.tasks.forEach { task ->
            val tutorialId = task.tutorialId?.trim()?.lowercase(Locale.getDefault())
            if (!tutorialId.isNullOrEmpty()) {
                val key = listOf(questId, stageId, tutorialId).joinToString(":")
                if (stageTutorialKeys.add(key)) {
                    val scheduled = tutorialManager.playScript(tutorialId, allowDuplicates = false)
                    if (!scheduled) {
                        tutorialFallbackMessage(tutorialId)?.let { message ->
                            tutorialManager.showOnce(
                                key = key,
                                message = message,
                                context = stage.title.takeIf { it.isNotBlank() },
                                metadata = mapOf(
                                    "quest_id" to questId,
                                    "stage_id" to stageId
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    private fun scheduleNovaBuildTutorial(state: GameSessionState) {
        // Let the shift-clearance handoff finish before offering optional build guidance.
        if ("w1_mq02" in state.activeQuests || state.roomId == "workshop_floor") return
        if (activeDialogueSession != null || _uiState.value.activeDialogue != null) return
        com.example.starborn.domain.tutorial.NovaProgressionTutorial.firstAp(state, tutorialsEnabled)?.let { entry ->
            val key = requireNotNull(entry.key)
            val prompts = promptManager.state.value
            if (prompts.current?.id == key || prompts.queue.any { it.id == key }) return
            sessionStore.markTutorialSeen(key)
            promptManager.enqueue(TutorialPrompt(
                entry = entry,
                onDismissCallback = { tutorialManager.markCompleted(key) },
                primaryAction = {
                    promptManager.dismissCurrent(key)
                    openMenuOverlay(MenuTab.STATS, showTutorial = false)
                    openSkillTree("nova")
                },
                afterRewards = true
            ))
        }
    }

    private fun buildSkillTreeOverlay(
        characterId: String,
        sessionState: GameSessionState
    ): SkillTreeOverlayUi? {
        val tree = skillTreesByCharacter[characterId] ?: return null
        val character = charactersById[characterId]
        return buildSkillTreeOverlayUi(tree, character, sessionState, skillsById)?.copy(
            tutorialGuide = com.example.starborn.domain.tutorial.NovaProgressionTutorial.treeGuide(sessionState, tutorialsEnabled).takeIf { characterId == "nova" },
            respecRefund = if (com.example.starborn.domain.leveling.CrewBuildPrototype.isEnabled(sessionState))
                sessionState.purchasedSkillNodes.filterKeys { com.example.starborn.domain.leveling.CrewBuildPrototype.owners[it] == characterId }.values.sum() else 0)
    }

    private fun findSkillNode(characterId: String, nodeId: String): SkillTreeNode? =
        skillTreesByCharacter[characterId]
            ?.branches
            ?.values
            ?.flatten()
            ?.firstOrNull { it.id == nodeId }

    private fun tutorialFallbackMessage(tutorialId: String): String? {
        return when (tutorialId.lowercase(Locale.getDefault())) {
            "movement" -> "Swipe in the highlighted direction to move between rooms."
            "npc_talk" -> "Tap a character's name and choose Talk to start a conversation."
            "scene_light_switch_hint" -> "Turn on the light switch once power is restored to brighten Nova's House."
            "scene_scrap_run_tyson" -> "Head into Tyson's stall and tap the Talk prompt to hear his request."
            "scene_scrap_run_shop" -> "Loot the ration crate in Tyson's back room to collect his supplies."
            "scene_scrap_run_return" -> "Find Ollie in the plaza and hand over the ration pack."
            "scene_fixers_favor_jed" -> "Talk to Jed inside Scrap & Salvage so he can brief you on the repairs."
            "scene_fixers_favor_table" -> "Tap the tinkering table when Jed calls you over to begin the tutorial."
            "scene_fixers_favor_craft" -> "Follow Jed's prompts to slot parts and press Craft to seal the repair."
            "scene_fixers_favor_return" -> "Close the bench and talk to Jed again to wrap up the repair session."
            "scene_market_locator" -> "Use the minimap to follow open connections through the Scrap Yard to reach Jed's Workshop."
            "scene_market_journal" -> "Open your journal from the HUD to track errands and area summaries."
            else -> null
        }
    }

    private fun loadInitialState() {
        val initialVersion = sessionStore.restorationVersion
        viewModelScope.launch(dispatchers.io) {
            val initialUserSettings = runCatching { userSettingsStore.settings.first() }.getOrElse { UserSettings() }
            userMusicVolume = initialUserSettings.musicVolume.coerceIn(0f, 1f)
            userSfxVolume = initialUserSettings.sfxVolume.coerceIn(0f, 1f)
            userVoiceVolume = initialUserSettings.voiceVolume.coerceIn(0f, 1f)
            isVignetteEnabled = initialUserSettings.vignetteEnabled
            tutorialsEnabled = initialUserSettings.tutorialsEnabled
            val existingState = sessionStore.state.value
            val preselectedWorldId = existingState.worldId
            val preselectedHubId = existingState.hubId
            val preselectedRoomId = existingState.roomId
            unlockedAreaIds.clear()
            unlockedAreaIds.addAll(existingState.unlockedAreas)
            pendingUnlockedAreas.clear()
            pendingUnlockedAreas.addAll(unlockedAreaIds)
            unlockedExitKeys.clear()
            unlockedExitKeys.addAll(existingState.unlockedExits)
            pendingUnlockedExitKeys.clear()
            pendingUnlockedExitKeys.addAll(unlockedExitKeys)

            val worlds = worldAssets.loadWorlds()
            val hubs = worldAssets.loadHubs()
            val nodes = worldAssets.loadHubNodes()
            entryRoomIds = nodes.mapNotNull { node ->
                node.entryRoom.takeIf { it.isNotBlank() }
            }.toSet()
            val rooms = worldAssets.loadRooms().map { room ->
                if (room.env.isBlank()) {
                    val derivedEnv = room.id.substringBefore('_', room.id)
                    if (derivedEnv.isNotBlank()) {
                        room.copy(env = derivedEnv)
                    } else {
                        room
                    }
                } else {
                    room
                }
            }.map { normalizeRoomEnemies(it) }
            val players = worldAssets.loadCharacters()
            val skills = worldAssets.loadSkills(sessionStore.state.value.progressionPrototypeVersion).map { com.example.starborn.domain.leveling.CrewBuildPrototype.tune(it, sessionStore.state.value) }
            val skillTrees = worldAssets.loadSkillTrees(sessionStore.state.value.progressionPrototypeVersion)
            val npcs = worldAssets.loadNpcs()
            val enemies = worldAssets.loadEnemies()
            val tuningPuzzles = worldAssets.loadTuningPuzzles()

            worldsById = worlds.associateBy { it.id }
            tuningPuzzlesById = tuningPuzzles.associateBy { it.id }
            charactersById = players.associateBy { it.id }
            skillsById = skills.associateBy { it.id }
            skillTreesByCharacter = skillTrees.associateBy { it.character }
            enemyById = enemies.associateBy { it.id }
            enemyTierById = enemyById.mapValues { it.value.tier }
            npcDialogueNameByKey = buildMap {
                npcs.forEach { npc ->
                    val dialogueName = dialogueService.resolveNpcSpeaker(
                        npc.name.trim().ifBlank { npc.id.orEmpty().trim() },
                        npc.interactions.firstOrNull { it.type.equals("talk", true) }?.dialogueId
                    )
                    if (dialogueName.isBlank()) return@forEach
                    val keys = buildList<String?> {
                        add(npc.name)
                        add(npc.id)
                        addAll(npc.aliases)
                        add(npc.name.substringAfterLast(' ', missingDelimiterValue = npc.name))
                        add(npc.name.substringBefore(' ', missingDelimiterValue = npc.name))
                    }
                    keys.mapNotNull { key -> key?.trim()?.takeIf { it.isNotBlank() } }
                        .forEach { key -> put(key.lowercase(Locale.getDefault()), dialogueName) }
                }
            }

            merchantShopByDialogueName = npcs.filter { it.tradeAfterDialogue }.mapNotNull { npc ->
                npc.interactions.firstOrNull { it.type.equals("shop", true) && !it.shopId.isNullOrBlank() }
                    ?.shopId?.let { npc.name.lowercase(Locale.getDefault()) to it }
            }.toMap()

            authoredRoomsById = rooms.associateBy { it.id }
            roomsById = authoredRoomsById
            hubsById = hubs.associateBy { it.id }
            val movementCatalog = worldAssets.loadEnemyMovement() ?: EnemyMovementCatalog()
            enemyMovementManager = EnemyMovementManager(movementCatalog, rooms).also { manager ->
                manager.restore(existingState.enemyPartyStates, existingState)
                sessionStore.setEnemyPartyStates(manager.stateSnapshot())
            }
            themeByRoomId = rooms.associate { it.id to themeRepository.getTheme(it.env) }
            themeStyleByRoomId = rooms.associate { it.id to themeRepository.getStyle(it.env) }
            darkCapableRoomIds = rooms.filter { room ->
                room.dark == true || booleanValueOf(room.state["dark"]) == true
            }.map { it.id }.toSet()
            nodeIdByRoomId = nodes.flatMap { node -> node.rooms.map { it to node.id } }.toMap()
            areaNodes = nodes.associateBy { it.id }
            areaEdges = worldAssets.loadNodeTransitions()
            nodeExitResolver = NodeExitResolver(nodes, areaEdges)
            withContext(dispatchers.main) {
                restoreRoomStates(sessionStore.state.value.roomStates)
                flushPendingUnlockedExits()
                flushPendingUnlockedAreas()
                initializeRoomStates(rooms)
                sanitizeDarkStates()
                applyRoomStatesToRooms()
                roomsByEnvironment = roomsById.values.groupBy { environmentKey(it.env) }
                roomsByNodeId = nodes.associate { node ->
                    node.id to node.rooms.mapNotNull { roomId -> roomsById[roomId] }
                }
            }
            initializeUnlockedDirections(rooms)
            initializeGroundItems(rooms)
            val sessionSnapshot = sessionStore.state.value
            val player = sessionSnapshot.playerId?.let { id -> players.firstOrNull { it.id == id } }
                ?: players.firstOrNull()
            val initialWorld =
                preselectedWorldId?.let { id -> worlds.firstOrNull { it.id == id } }
                    ?: worlds.firstOrNull { it.id.equals("nova_prime", ignoreCase = true) }
                    ?: worlds.firstOrNull()
            val initialHub =
                preselectedHubId?.let { id -> hubs.firstOrNull { it.id == id } }
                    ?: initialWorld?.let { world -> hubs.firstOrNull { it.worldId == world.id } }
                    ?: hubs.firstOrNull()
            // A hub save has no room. Menu access must not silently enter the opening bunk.
            val resumingOnHub = hubMenu || (preselectedRoomId == null && preselectedHubId != null)
            val initialRoomBase = if (resumingOnHub) null else
                preselectedRoomId?.let { id -> roomsById[id] }
                    ?: rooms.firstOrNull { it.id.equals("pit_nova_bunk", ignoreCase = true) }
                    ?: rooms.firstOrNull()
            val initialRoom = initialRoomBase?.let(::roomWithMovement)
            val initialThemeId = initialRoom?.env
            val initialTheme = initialRoom?.let { themeByRoomId[it.id] }
            val initialThemeStyle = initialRoom?.let { themeStyleByRoomId[it.id] }
            environmentThemeManager.apply(initialThemeId, initialRoom?.weather)

            portraitBySpeaker.clear()
            emotesBySpeaker.clear()
            players.forEach { character ->
                registerPortrait(character.miniIconPath, character.name, character.id)
                registerCharacterEmotes(character.id, character.name)
            }
            players.firstOrNull()?.let {
                registerPortrait(it.miniIconPath, "player")
                registerCharacterEmotes(it.id, "player")
            }
            npcs.forEach { npc ->
                val keys = mutableListOf<String?>()
                keys += npc.name
                keys += npc.id
                keys.addAll(npc.aliases)
                keys += npc.name.substringAfterLast(' ', missingDelimiterValue = npc.name)
                keys += npc.name.substringBefore(' ', missingDelimiterValue = npc.name)
                registerPortrait(npc.portrait, *keys.toTypedArray())
                registerEmotes(npc.emotes, *keys.toTypedArray())
            }
            val npcPortraitPaths = buildNpcPortraitMap(npcs)
            val npcPresenceNames = buildNpcPresenceNameMap(npcs) +
                ("orion" to if (orionIdentityKnown(sessionStore.state.value)) "Orion" else "???")

            visitedRooms.clear()
            discoveredRooms.clear()
            existingState.roomStates.forEach { (roomId, states) ->
                if (states["discovered"] == true) {
                    discoveredRooms.add(roomId)
                }
                if (states["visited"] == true) {
                    visitedRooms.add(roomId)
                }
            }
            initialRoom?.let {
                markVisited(it.id)
                markDiscovered(it)
            }
            if (preselectedRoomId.isNullOrBlank() && !resumingOnHub &&
                "ms_master_protocol_active" !in existingState.completedMilestones
            ) {
                sessionStore.resetTutorialProgress()
            }
            acknowledgedMilestones.clear()
            eventAnnouncementQueue.clear()
            narrationQueue.clear()
            promptManager.setPresentationBlocked("narration", false)
            pendingDialogueNpcs.clear()
            nextEventAnnouncementId = 0L

            if (!hubMenu) {
                sessionStore.setWorld(initialWorld?.id)
                sessionStore.setHub(initialHub?.id)
                sessionStore.setRoom(initialRoom?.id)
                markContainingNodeVisited(initialRoom?.id, nodeIdByRoomId, sessionStore)
            }
            sessionStore.setPlayer(player?.id)
            val resolvedPlayerLevel = sessionSnapshot.partyMemberLevels[player?.id] ?: player?.level ?: 1
            val resolvedPlayerXp = sessionSnapshot.partyMemberXp[player?.id] ?: player?.xp ?: 0
            sessionStore.setPlayerLevel(resolvedPlayerLevel)
            sessionStore.setPlayerXp(resolvedPlayerXp)
            val resolvedPartyMembers = sessionSnapshot.partyMembers.takeIf { it.isNotEmpty() }
                ?: listOfNotNull(player?.id)
            sessionStore.setPartyMembers(resolvedPartyMembers)

            val sessionState = sessionStore.state.value
            val partyStatus = buildPartyStatusUi(
                sessionState = sessionState,
                charactersById = charactersById,
                levelingManager = levelingManager,
                skillsById = skillsById,
                maxHpFor = { maximumHp(it, sessionState) }
            )
            val progressionSummary = buildProgressionSummaryUi(
                sessionState = sessionState,
                charactersById = charactersById,
                levelingManager = levelingManager,
                maxHpFor = { maximumHp(it, sessionState) }
            )
            val initialActions = parseActions(initialRoom)
            val initialConnections = initialRoom?.let { visibleConnections(it) }.orEmpty()
            val boardingTransition = if (!hubMenu && initialRoom?.id == AstraTravel.ENTRY_ROOM_ID &&
                sessionStore.takeAstraBoardingFromMap()
            ) {
                RoomTransitionUi(
                    System.nanoTime(), sessionState.astraReturnRoomId ?: initialRoom.id,
                    initialRoom.id, "passage", null,
                    scriptedStyle = ScriptedTravelStyle.ASTRA_BOARDING, destinationTitle = initialRoom.title
                )
            } else null
            val activeJournal = buildQuestSummariesFromSession(
                questIds = sessionState.activeQuests,
                session = sessionState,
                completed = false,
                questRepository = questRepository
            )
            val completedJournal = buildQuestSummariesFromSession(
                questIds = sessionState.completedQuests,
                session = sessionState,
                completed = true,
                questRepository = questRepository
            )
            _uiState.update {
                ExplorationUiState(
                    isLoading = false,
                    // Prompt collectors can emit before asset loading finishes. Preserve
                    // their current state so initialization cannot hide a blocking tutorial.
                    prompt = promptManager.state.value.current,
                    tutorialState = tutorialManager.runtimeState.value,
                    currentWorld = initialWorld,
                    currentHub = initialHub,
                    currentRoom = initialRoom,
                    roomTransition = boardingTransition,
                    availableConnections = initialConnections,
                    npcs = visibleNpcsForRoom(initialRoom, sessionState.completedMilestones),
                    npcPresenceNames = npcPresenceNames,
                    npcPortraitPaths = npcPortraitPaths,
                    npcTradeKeys = npcDialogueNameByKey.filterValues { name ->
                        merchantShopByDialogueName[name.lowercase(Locale.getDefault())]?.let { shopRepository.shopById(it) } != null
                    }.keys.toSet(),
                    actions = initialActions,
                    actionHints = buildActionHints(initialRoom, initialActions),
                    enemies = initialRoom?.let { roomEnemyParties(it).flatten() }.orEmpty(),
                    enemyTiers = buildEnemyTierMap(initialRoom),
                    enemyIcons = buildEnemyIconMap(initialRoom),
                    blockedDirections = computeBlockedDirections(initialRoom),
                    directionIndicators = buildDirectionIndicators(initialRoom),
                    roomState = getRoomStateSnapshot(initialRoom?.id),
                    groundItems = getGroundItemsSnapshot(initialRoom?.id),
                    activeDialogue = null,
                    activeQuests = sessionState.activeQuests,
                    completedQuests = sessionState.completedQuests,
                    failedQuests = sessionState.failedQuests,
                    trackedQuestId = sessionState.trackedQuestId,
                    questLogActive = activeJournal,
                    questLogCompleted = completedJournal,
                    completedMilestones = sessionState.completedMilestones,
                    astraBerthRoomId = sessionState.astraReturnRoomId,
                    completedEvents = sessionState.completedEvents,
                    theme = initialTheme,
                    themeStyle = initialThemeStyle,
                    darkCapableRooms = darkCapableRoomIds,
                    generatorLitRooms = stellariumGeneratorLitRoomIds(),
                    canReturnToHub = canReturnToHub(initialRoom),
                    partyStatus = partyStatus,
                    progressionSummary = progressionSummary,
                    mineGeneratorOnline = isMineGeneratorOnline(),
                    activeMeal = sessionState.activeMealBuff,
                    settings = SettingsUiState(
                        musicVolume = userMusicVolume,
                        sfxVolume = userSfxVolume,
                        voiceVolume = userVoiceVolume,
                        vignetteEnabled = isVignetteEnabled,
                        tutorialsEnabled = tutorialsEnabled,
                        highContrastMode = initialUserSettings.highContrastMode,
                        modernFieldMenu = initialUserSettings.modernFieldMenu,
                        largeTouchTargets = initialUserSettings.largeTouchTargets,
                        oneHandedTargeting = initialUserSettings.oneHandedTargeting,
                        disableScreenshake = initialUserSettings.disableScreenshake,
                        disableFlashes = initialUserSettings.disableFlashes,
                        disableHaptics = initialUserSettings.disableHaptics
                    ),
                    isTinkeringTutorialActive = tutorialsEnabled &&
                        "ms_w1_mq01_workshop_briefed" in sessionState.completedMilestones &&
                        "ms_w1_mq01_cryo_repaired" !in sessionState.completedMilestones,
                    isGearTutorialActive = tutorialsEnabled && OpeningEquipmentGuide.needsGuidance(sessionState),
                    inventoryPreview = buildPreviewFromSnapshot(sessionState.inventory),
                    equippedItems = sessionState.equippedItems,
                    equippedWeapons = sessionState.equippedWeapons,
                    equippedArmors = sessionState.equippedArmors,
                    visualEnemyParties = initialRoomBase?.let { room ->
                        val staticVisuals = visibleStaticEnemyParties(room).mapIndexed { index, members ->
                            VisualEnemyParty(id = "static_$index", enemies = members)
                        }
                        val movingVisuals = enemyMovementManager?.partiesInRoom(room.id, sessionState).orEmpty().map { party ->
                            VisualEnemyParty(
                                id = "moving_${party.id}",
                                enemies = party.enemies,
                                isAggressive = party.aggression.equals("aggressive", ignoreCase = true)
                            )
                        }
                        staticVisuals + movingVisuals
                    }.orEmpty(),
                    forceBlackScreen = startWithBlackScreen,
                    isBurgQuestSession = isBurgQuestSession
                )
            }
            withContext(dispatchers.main) {
                val deferred = victoryDuringLoad
                victoryDuringLoad = null
                if (deferred != null && deferred.first == sessionStore.restorationVersion) {
                    onCombatVictory(deferred.second)
                }
            }
            initialRoom?.let { room ->
                handleRoomEntryTutorials(room)
                if (!isRoomDark(room)) {
                    markVisited(room.id)
                    markDiscovered(room)
                }
            }
            playRoomAudio(initialHub?.id, initialRoom?.id)
            // The screen is already interactive. A slow audio load can outlive a slot
            // switch or the controller itself. Never replay that room in the new save.
            if (!isActive || sessionStore.restorationVersion != initialVersion) return@launch
            updateMinimap(_uiState.value.currentRoom)
            refreshMovementPresence()
            val recoveringBattle = existingState.pendingBattleJson.takeIf {
                it.isNotBlank() && it == sessionStore.state.value.pendingBattleJson
            }
            if (!hubMenu && recoveringBattle != null) {
                val descriptor = runCatching { battleDescriptorAdapter.fromJson(recoveringBattle) }.getOrNull()
                if (descriptor != null && descriptor.enemies.isNotEmpty()) {
                    encounterCoordinator.setPendingEncounter(descriptor)
                    emitEvent(ExplorationEvent.EnterCombat(descriptor.enemies.map { it.enemyId }))
                } else {
                    postStatus("The interrupted encounter could not be restored. Load an earlier save.")
                }
            } else if (!hubMenu) {
                eventManager.resumePendingCinematics()
                initialRoom?.takeIf { it.id == sessionStore.state.value.roomId }?.let {
                    eventManager.handleTrigger("enter_room", EventPayload.EnterRoom(it.id))
                }
            }
            if (!hubMenu) processBootstrapQueues()
            if (!hubMenu && movementCatalog.parties.isNotEmpty()) {
                startEnemyMovementTicker()
            }
        }
    }

    fun travel(direction: String) {
        val currentRoom = _uiState.value.currentRoom ?: return
        val normalizedDirection = direction.lowercase(Locale.getDefault())
        if (isRoomDark(currentRoom)) {
            val allowedDirection = darkRoomEntryDirection[currentRoom.id]?.lowercase(Locale.getDefault())
            if (allowedDirection != null && allowedDirection != normalizedDirection) {
                postStatus("It's too dark to feel your way in that direction.")
                playUiCue("error")
                return
            }
        }
        val evaluation = evaluateDirection(currentRoom, direction, DirectionEvaluationMode.ATTEMPT)
        if (evaluation.blocked) {
            val message = evaluation.message ?: lockedDirectionFallback(direction, evaluation.block)
            showBlockedDirectionPrompt(direction, message, evaluation.block)
            return
        }
        evaluation.message?.let { postStatus(it) }
        dismissBlockedPrompt()
        val nextRoomId = getConnection(currentRoom, direction) ?: return
        val nextRoom = roomsById[nextRoomId] ?: return
        val destinationNodeId = nodeIdByRoomId[nextRoomId]
        val discoveringDestination = destinationNodeId != null &&
            destinationNodeId !in sessionStore.state.value.visitedNodes
        val nextRoomIsDark = isRoomDark(nextRoom)
        val nextTheme = themeByRoomId[nextRoom.id]
        val nextThemeStyle = themeStyleByRoomId[nextRoom.id]
        environmentThemeManager.apply(nextRoom.env, nextRoom.weather)

        val (nextHub, nextWorld) = getHubAndWorldForRoom(nextRoom)
        if (nextHub != null && nextHub.id != sessionStore.state.value.hubId) {
            sessionStore.setHub(nextHub.id)
        }
        if (nextWorld != null && nextWorld.id != sessionStore.state.value.worldId) {
            sessionStore.setWorld(nextWorld.id)
        }

        inFlightTravelRoomId = nextRoom.id
        try {
            sessionStore.setRoom(nextRoom.id)
            markContainingNodeVisited(nextRoom.id, nodeIdByRoomId, sessionStore)
            if (!nextRoomIsDark) {
                markVisited(nextRoom.id)
                markDiscovered(nextRoom)
                darkRoomEntryDirection.remove(nextRoom.id)
            } else {
                val allowedExit = oppositeDirection(normalizedDirection) ?: normalizedDirection
                darkRoomEntryDirection[nextRoom.id] = allowedExit.lowercase(Locale.getDefault())
            }
            darkRoomEntryDirection.remove(currentRoom.id)
            sessionStore.markTutorialCompleted("swipe_move")

            val sessionState = sessionStore.state.value
            val nextActions = parseActions(nextRoom)
            _uiState.update {
                it.copy(
                    currentRoom = nextRoom,
                    areaEntry = destinationNodeId?.takeIf { it != nodeIdByRoomId[currentRoom.id] }
                        ?.let { areaNodes[it] }?.let { node ->
                            AreaEntryUi(
                                id = System.nanoTime(), title = node.title, region = nextHub?.title,
                                text = areaEdges.firstOrNull { edge ->
                                    edge.fromRoom == currentRoom.id && edge.toRoom == nextRoom.id &&
                                        edge.direction.equals(normalizedDirection, true)
                                }?.transitionText,
                                firstVisit = discoveringDestination
                            )
                        },
                    roomTransition = RoomTransitionUi(
                        id = System.nanoTime(),
                        fromRoomId = currentRoom.id,
                        toRoomId = nextRoom.id,
                        direction = normalizedDirection,
                        fromBackgroundImage = resolveRoomBackground(it),
                        fromIsDark = com.example.starborn.feature.exploration.presentation.resolveRoomDarkness(it)
                    ),
                    currentHub = nextHub ?: it.currentHub,
                    currentWorld = nextWorld ?: it.currentWorld,
                    availableConnections = visibleConnections(nextRoom),
                    npcs = visibleNpcsForRoom(nextRoom, sessionState.completedMilestones),
                    actions = nextActions,
                    actionHints = buildActionHints(nextRoom, nextActions),
                    enemies = roomEnemyParties(nextRoom).flatten(),
                    enemyTiers = buildEnemyTierMap(nextRoom),
                    enemyIcons = buildEnemyIconMap(nextRoom),
                    blockedDirections = computeBlockedDirections(nextRoom),
                    directionIndicators = buildDirectionIndicators(nextRoom),
                    roomState = getRoomStateSnapshot(nextRoom.id),
                    groundItems = getGroundItemsSnapshot(nextRoom.id),
                    activeDialogue = null,
                    activeQuests = sessionState.activeQuests,
                    completedQuests = sessionState.completedQuests,
                    theme = nextTheme,
                    themeStyle = nextThemeStyle,
                    statusMessage = null,
                    canReturnToHub = canReturnToHub(nextRoom)
                )
            }
        } finally {
            inFlightTravelRoomId = null
        }
        activeDialogueSession = null
        updateMinimap(nextRoom)
        playRoomAudio(nextHub?.id ?: sessionStore.state.value.hubId, nextRoom.id)
        handleRoomEntryTutorials(nextRoom)
        eventManager.handleTrigger("enter_room", EventPayload.EnterRoom(nextRoom.id))
        if (discoveringDestination) {
            when (destinationNodeId) {
                "echo_chamber" -> {
                    playUiCue("sfx_hub_node_select")
                    postStatus("Echo Chamber discovered — the mine ends here. The pulse continues through the stone.")
                }
                "launch_bay" -> {
                    playUiCue("sfx_hub_node_select")
                    postStatus("Launch Bay reached — Zeke's route leads to the cargo lift. Keep moving.")
                }
            }
        }
        maybePostRoomReaction(nextRoom)
        telemetry.record(
            "room_entered",
            mapOf(
                "from_room_id" to currentRoom.id,
                "room_id" to nextRoom.id,
                "direction" to normalizedDirection,
                "is_dark" to nextRoomIsDark
            )
        )
        reconcileMovementAfterRoomChange(nextRoom.id)
    }

    private fun orionIdentityKnown(state: GameSessionState): Boolean =
        "w2_mq03" !in state.activeQuests || "ms_w2_orion_identified" in state.completedMilestones ||
            "ms_w2_orion_briefed" in state.completedMilestones || "w2_mq03" in state.completedQuests

    private fun recoverNeonCore() {
        val state = sessionStore.state.value
        if ("w3_sq11" !in state.activeQuests || "install_core" in state.questTasksCompleted["w3_sq11"].orEmpty() ||
            "ms_w3_neon_core_recovered" in state.completedMilestones || inventoryService.hasItem("neon_sign_core")) return
        if (state.roomStates["spire_exec_lounge_scale_02"].orEmpty().any { (key,value) ->
            value && key.startsWith("encounter_cleared:") && "sentinel_mki" in key.removePrefix("encounter_cleared:").split('|') }) {
            sessionStore.setMilestone("ms_w3_neon_core_recovered")
            inventoryService.addItem("neon_sign_core",1)
            sessionStore.setInventory(inventoryService.snapshot())
        }
    }

    private fun firstAstraDeparturePending(state: GameSessionState): Boolean =
        "w2_mq05" in state.activeQuests && "w2_mq05" !in state.completedQuests &&
            "ms_w2_mq05_complete" !in state.completedMilestones

    private fun firstAstraDepartureInFlight(state: GameSessionState): Boolean =
        firstAstraDeparturePending(state) && "ms_w2_astra_departure_in_flight" in state.completedMilestones

    private fun isAstraCockpitExitBlocked(room: Room, direction: String): Boolean =
        room.id == "astra_bridge" && direction == "south" && firstAstraDepartureInFlight(sessionStore.state.value)

    private fun isWorld1LockdownActive(state: GameSessionState = sessionStore.state.value): Boolean =
        "ms_w1_mq03_complete" in state.completedMilestones &&
            "ms_w1_mq05_complete" !in state.completedMilestones

    private fun world1LockdownBlockedMessage(room: Room, normalizedDirection: String): String? {
        val state = sessionStore.state.value
        if (!isWorld1LockdownActive(state)) return null
        return when {
            room.id == "echo_heart" && normalizedDirection == "south" ->
                "Containment shutters have sealed the upper mine behind Nova. Push north through the emergency exit."
            room.id == "launch_lift" && normalizedDirection == "north" &&
                "ms_w1_mq04_complete" !in state.completedMilestones && !hasBlockingEnemies(room, normalizedDirection) ->
                "The lift is still at Jed's landing. Talk to Jed at the bypass before crossing."
            room.id == "launch_lift" && normalizedDirection == "south" &&
                "ms_w1_mq04_complete" in state.completedMilestones ->
                "The blast shutters on Jed's side of the shaft are sealed. Follow Zeke's route north to the Pod Bay."
            else -> null
        }
    }

    private fun maybeReviewBotanistScans() {
        val state = sessionStore.state.value
        val ui = _uiState.value
        if ("w2_sq01" !in state.activeQuests || "w2_sq01" in state.completedQuests ||
            ui.isLoading || ui.currentRoom == null || ui.narrationPrompt != null ||
            ui.cinematic != null || activeDialogueSession != null) return
        val tasks = state.questTasksCompleted["w2_sq01"].orEmpty()
        if ((1..5).all { "scan_flora_$it" in tasks } && "report_to_zeke" !in tasks) {
            startImmediateDialogue("line:zeke_w2_sq01_turnin_1")
        }
    }

    private fun visibleNpcsForRoom(room: Room?, completedMilestones: Set<String> = sessionStore.state.value.completedMilestones): List<String> {
        if (room == null) return emptyList()
        val npcs = room.npcs.toMutableList()
        room.npcPresence.forEach { rule ->
            val npcId = rule.npc.trim().takeIf { it.isNotEmpty() } ?: return@forEach
            val hasRequirements = rule.requiresMilestones.all { it in completedMilestones }
            val blocked = rule.forbiddenMilestones.any { it in completedMilestones }
            if (hasRequirements && !blocked) {
                npcs += npcId
            }
        }
        return npcs.distinctBy { it.lowercase(Locale.getDefault()) }
    }

    private fun getHubAndWorldForRoom(room: Room): Pair<Hub?, World?> {
        val nextNodeId = nodeIdByRoomId[room.id]
        val nodes = worldAssets.loadHubNodes()
        val nextNode = nodes.firstOrNull { it.id == nextNodeId }
        val hubs = worldAssets.loadHubs()
        val worlds = worldAssets.loadWorlds()
        val nextHub = nextNode?.let { node -> hubs.firstOrNull { it.id == node.hubId } }
        val nextWorld = nextHub?.let { hub -> worlds.firstOrNull { it.id == hub.worldId } }
        return Pair(nextHub, nextWorld)
    }

    private fun warpToRoom(roomId: String, directStyle: ScriptedTravelStyle? = null) {
        if (roomId == "spire_sewers_landing" && _uiState.value.currentRoom?.id == "astra_bridge") {
            landingPending = true
        }
        val pending = pendingScriptedTravel
        pendingScriptedTravel = null
        dialogueMusicPersistent = false
        dialogueMusicActive = false
        val nextRoom = roomsById[roomId] ?: return
        val nextRoomIsDark = isRoomDark(nextRoom)
        val nextTheme = themeByRoomId[nextRoom.id]
        val nextThemeStyle = themeStyleByRoomId[nextRoom.id]
        environmentThemeManager.apply(nextRoom.env, nextRoom.weather)

        val (nextHub, nextWorld) = getHubAndWorldForRoom(nextRoom)

        if (nextHub != null && nextHub.id != sessionStore.state.value.hubId) {
            sessionStore.setHub(nextHub.id)
        }
        if (nextWorld != null && nextWorld.id != sessionStore.state.value.worldId) {
            sessionStore.setWorld(nextWorld.id)
        }
        markContainingNodeVisited(nextRoom.id, nodeIdByRoomId, sessionStore)

        if (!nextRoomIsDark) {
            markVisited(nextRoom.id)
            markDiscovered(nextRoom)
            darkRoomEntryDirection.remove(nextRoom.id)
        }

        val previousRoom = _uiState.value.currentRoom
        val boardingFromMap = roomId == AstraTravel.ENTRY_ROOM_ID && sessionStore.takeAstraBoardingFromMap()
        val style = directStyle ?: pending?.takeIf { it.first == roomId }?.second
            ?: ScriptedTravelStyle.ASTRA_BOARDING.takeIf { boardingFromMap }
        val transition = if (previousRoom != null && previousRoom.id != nextRoom.id && style != null &&
            _uiState.value.cinematic == null) {
            val previousSnapshot = _uiState.value.copy(roomState = getRoomStateSnapshot(previousRoom.id))
            RoomTransitionUi(
                id = System.nanoTime(),
                fromRoomId = previousRoom.id,
                toRoomId = nextRoom.id,
                direction = "passage",
                fromBackgroundImage = resolveRoomBackground(previousSnapshot),
                fromIsDark = com.example.starborn.feature.exploration.presentation.resolveRoomDarkness(previousSnapshot),
                scriptedStyle = style,
                destinationTitle = if (style == ScriptedTravelStyle.LAUNCH && nextWorld != null)
                    "${nextWorld.title} · ${nextRoom.title}" else nextRoom.title
            )
        } else null
        val nextActions = parseActions(nextRoom)
        val sessionState = sessionStore.state.value
        _uiState.update { current ->
            current.copy(
                areaEntry = null,
                roomTransition = transition,
                currentRoom = nextRoom,
                currentHub = nextHub ?: current.currentHub,
                currentWorld = nextWorld ?: current.currentWorld,
                availableConnections = visibleConnections(nextRoom),
                npcs = visibleNpcsForRoom(nextRoom, sessionState.completedMilestones),
                actions = nextActions,
                actionHints = buildActionHints(nextRoom, nextActions),
                enemies = roomEnemyParties(nextRoom).flatten(),
                enemyTiers = buildEnemyTierMap(nextRoom),
                enemyIcons = buildEnemyIconMap(nextRoom),
                blockedDirections = computeBlockedDirections(nextRoom),
                directionIndicators = buildDirectionIndicators(nextRoom),
                roomState = getRoomStateSnapshot(nextRoom.id),
                groundItems = getGroundItemsSnapshot(nextRoom.id),
                activeDialogue = null,
                activeQuests = sessionState.activeQuests,
                completedQuests = sessionState.completedQuests,
                theme = nextTheme,
                themeStyle = nextThemeStyle,
                statusMessage = null,
                canReturnToHub = canReturnToHub(nextRoom)
            )
        }
        activeDialogueSession = null
        dialogueMusicPersistent = false
        dialogueMusicActive = false
        updateMinimap(nextRoom)
        playRoomAudio(nextHub?.id ?: sessionStore.state.value.hubId, nextRoom.id)
        handleRoomEntryTutorials(nextRoom)
        eventManager.handleTrigger("enter_room", EventPayload.EnterRoom(nextRoom.id))
        reconcileMovementAfterRoomChange(nextRoom.id)
        if (transition == null) {
            presentArrivalDialogue()
            maybePostRoomReaction(nextRoom)
        }
    }

    private fun maybePostRoomReaction(room: Room) {
        val ui = _uiState.value
        if (ui.isBurgQuestSession || ui.cinematic != null || ui.activeDialogue != null ||
            activeDialogueSession != null || !ui.statusMessage.isNullOrBlank() || isRoomDark(room)
        ) return
        val session = sessionStore.state.value
        val reaction = com.example.starborn.domain.narrative.RoomReactions.pickForEntry(room.id, session) ?: return
        sessionStore.setRoomState(room.id, com.example.starborn.domain.narrative.RoomReactions.stateKey(reaction.id), true)
        postStatus(reaction.line)
    }

    fun onScriptedRoomRevealed(transitionId: Long) {
        val state = _uiState.value
        val transition = state.roomTransition ?: return
        if (transition.id != transitionId || transition.scriptedStyle == null ||
            state.currentRoom?.id != transition.toRoomId || revealedScriptedTravelId == transitionId) return
        revealedScriptedTravelId = transitionId
        playRoomAudio(sessionStore.state.value.hubId, transition.toRoomId)
    }

    fun onScriptedTravelFinished(transitionId: Long) {
        val transition = _uiState.value.roomTransition ?: return
        if (transition.id != transitionId || transition.scriptedStyle == null) return
        onScriptedRoomRevealed(transitionId)
        _uiState.update { it.copy(roomTransition = null) }
        presentArrivalDialogue()
    }

    private fun presentArrivalDialogue() {
        val queued = arrivalDialogueNpcs.toList()
        arrivalDialogueNpcs.clear()
        queued.forEach(::startImmediateDialogue)
    }

    private fun startImmediateDialogue(npcName: String): Boolean {
        if (pendingScriptedTravel != null || _uiState.value.roomTransition?.scriptedStyle != null) {
            if (arrivalDialogueNpcs.none { it.equals(npcName, true) }) arrivalDialogueNpcs.addLast(npcName)
            return true
        }
        if (activeDialogueSession != null) {
            // A scene already on screen must not queue another copy of itself.
            if (activeDialogueNpcName.equals(npcName, ignoreCase = true)) return true
            if (pendingDialogueNpcs.none { it.equals(npcName, true) }) pendingDialogueNpcs.addLast(npcName)
            return true
        }
        val dialogueName = resolveNpcDialogueName(npcName)
        val session = if (npcName.startsWith("line:")) dialogueService.startDialogueAt(npcName.removePrefix("line:"))
            else dialogueService.startDialogue(dialogueName)
        if (session == null) return false
        activeDialogueSession = session
        activeDialogueNpcName = npcName
        promptManager.setToastsSuspended(true)
        lastDialogueVoiceCue = null
        _uiState.update {
            it.copy(
                activeDialogue = buildDialogueUi(session.current()),
                dialogueChoices = buildDialogueChoices(session),
                statusMessage = null
            )
        }
        session.current()?.voiceCue?.let { playVoiceCue(it) }
        session.current()?.musicCue?.let { playDialogueMusic(it) }
        return true
    }

    private var gladePlayRepeat = 0

    fun inspectGladeBall() {
        if (_uiState.value.currentRoom?.id != com.example.starborn.feature.exploration.presentation.GLADE_BALL_ROOM ||
            explorationInteractionBlocked || _uiState.value.isLoading || _uiState.value.gladeBallAnimating) return
        val trust = com.example.starborn.feature.exploration.presentation.gladeBallTrust(sessionStore.state.value.completedMilestones)
        _uiState.update { it.copy(roomObjectOffer = com.example.starborn.feature.exploration.presentation.RoomObjectOffer(
            GenericAction("spore puffball", "glade_puffball"), "Spore puffball",
            if (trust == 0) "A velvety puffball rests outside the mossy hollow. Something rustles beneath the log, waiting."
            else "The familiar puffball waits at your boots. A quiet rustle comes from the ferns.",
            if (trust == 1) "Give it a gentle toss" else "Roll it back")) }
    }

    fun cancelGladeBallPlay() {
        _uiState.update { it.copy(gladeBallAnimating = false) }
        setNoticePresentationBlocked("glade-play", false)
    }

    fun playWithGladeBall() {
        if (!_uiState.value.gladeBallAnimating) return
        if (_uiState.value.currentRoom?.id != com.example.starborn.feature.exploration.presentation.GLADE_BALL_ROOM || _uiState.value.isLoading) {
            cancelGladeBallPlay(); return
        }
        val trust = com.example.starborn.feature.exploration.presentation.gladeBallTrust(sessionStore.state.value.completedMilestones)
        // Use the standard inspection popup, with rewards held until its dismissal.
        showInspection(com.example.starborn.feature.exploration.presentation.gladeBallReaction(trust, gladePlayRepeat))
        if (trust == 3) gladePlayRepeat = (gladePlayRepeat + 1) % 3
        if (trust < 3) triggerPlayerAction("w2_charlie_puffball_${trust + 1}")
        cancelGladeBallPlay()
    }

    fun onNpcInteraction(npcName: String) {
        // Room/party taps arriving behind the overlay must not replace its session.
        if (activeDialogueSession != null) return
        if (npcName.lowercase(Locale.ROOT) in setOf("charlie", "creature_charlie", "glade creature")) {
            inspectGladeBall()
            return
        }
        RuntimeLog.debug(LOG_TAG, "NPC interaction: $npcName (quest=${sessionStore.state.value.activeQuests.joinToString()})")
        val dialogueName = resolveNpcDialogueName(npcName)
        val session = dialogueService.startDialogue(dialogueName)
        activeDialogueSession = session
        activeDialogueNpcName = npcName
        promptManager.setToastsSuspended(true)
        playUiCue("click")
        lastDialogueVoiceCue = null
        _uiState.update {
            it.copy(
                activeDialogue = buildDialogueUi(session?.current()),
                dialogueChoices = buildDialogueChoices(session),
                statusMessage = null
            )
        }
        session?.current()?.voiceCue?.let { playVoiceCue(it) }
        session?.current()?.musicCue?.let { playDialogueMusic(it) }
        handleNpcTrigger("talk_to", npcName, dialogueName)
        handleNpcTrigger("npc_interaction", npcName, dialogueName)
        if (session == null) {
            handleNpcTrigger("dialogue_closed", npcName, dialogueName)
            activeDialogueNpcName = null
            promptManager.setToastsSuspended(false)
            if (_uiState.value.activeDialogue == null && !offerNpcTrade(npcName)) {
                val state = sessionStore.state.value
                val message = when {
                    dialogueName.equals("Jax", ignoreCase = true) &&
                        _uiState.value.currentRoom?.id == "spire_the_static" &&
                        "talk_jax" in state.questTasksCompleted["w3_mq12"].orEmpty() ->
                        "You already have Jax’s curfew schedules. Check The Plan in the Journal for the remaining preparations."
                    dialogueName.equals("Jax", ignoreCase = true) &&
                        _uiState.value.currentRoom?.id == "spire_the_static" &&
                        "w3_mq12" !in state.activeQuests ->
                        "Jax has nothing more for you right now. If you’re preparing to get past the patrols, speak to Zeke at Static Safehouse first."
                    else -> "$dialogueName has nothing more to say right now."
                }
                showInspection(message)
            }
        }
    }

    /** Cancel an NPC conversation without executing the current line's completion trigger. */
    fun dismissDialogue() {
        if (_uiState.value.activeDialogue?.canDismiss != true) return
        activeDialogueSession = null
        activeDialogueNpcName = null
        val queuedScenes = pendingDialogueNpcs.filter { it.startsWith("line:") }
        pendingDialogueNpcs.clear()
        _uiState.update { it.copy(activeDialogue = null, dialogueChoices = emptyList()) }
        promptManager.setToastsSuspended(false)
        lastDialogueVoiceCue = null
        if (dialogueMusicActive && !dialogueMusicPersistent) {
            dialogueMusicTransitionJob?.cancel()
            dialogueMusicTransitionJob = null
            playRoomAudio(sessionStore.state.value.hubId, _uiState.value.currentRoom?.id)
        }
        dialogueMusicActive = false
        // Preserve already-requested story sequences; canceling chatter must not consume their events.
        queuedScenes.forEach(::startImmediateDialogue)
    }

    fun advanceDialogue() {
        val session = activeDialogueSession ?: return
        if (session.choices().isNotEmpty()) return
        val finishedLine = session.current()
        val nextLine = session.advance()
        if (activeDialogueSession !== session) return
        if (nextLine == null) {
            val npcName = activeDialogueNpcName
            var completedTableOrPairInCommonRoom = false
            if (finishedLine != null && finishedLine.next.isNullOrBlank()) {
                val exchange = npcName?.removePrefix("line:").orEmpty()
                when {
                    exchange.startsWith("astra_private_") -> sessionStore.setRoomState("astra_quarters", exchange, true)
                    exchange.matches(Regex("astra_table_[2-6]")) || exchange.startsWith("astra_pair_") -> {
                        sessionStore.setRoomState("astra_common_room", exchange, true)
                        completedTableOrPairInCommonRoom = sessionStore.state.value.roomId == "astra_common_room"
                    }
                }
            }
            activeDialogueSession = null
            activeDialogueNpcName = null
            _uiState.update { it.copy(activeDialogue = null, dialogueChoices = emptyList()) }
            if (completedTableOrPairInCommonRoom) {
                _uiState.update { it.copy(roomState = getRoomStateSnapshot("astra_common_room")) }
                val latest = sessionStore.state.value
                if (eligibleAstraPairScenes(latest).any { !isAstraPairHeard(latest, it.id) }) {
                    postStatus("Two of the crew linger by the central table.")
                }
            }
            promptManager.setToastsSuspended(false)
            lastDialogueVoiceCue = null
            if (dialogueMusicActive && !dialogueMusicPersistent) {
                dialogueMusicTransitionJob?.cancel()
                dialogueMusicTransitionJob = null
                if (cinematicCoordinator.state.value != null || _uiState.value.cinematic != null) {
                    // Hand off restoration to cinematic completion so closing dialogue
                    // doesn't slam room music back on top of an incoming cinematic.
                    cinematicMusicActive = true
                } else {
                    playRoomAudio(sessionStore.state.value.hubId, _uiState.value.currentRoom?.id)
                }
            }
            dialogueMusicActive = false
            if (!npcName.isNullOrBlank()) {
                handleNpcTrigger("dialogue_closed", npcName, resolveNpcDialogueName(npcName))
                while (activeDialogueSession == null && pendingDialogueNpcs.isNotEmpty()) {
                    startImmediateDialogue(pendingDialogueNpcs.removeFirst())
                }
                if (activeDialogueSession == null) offerNpcTrade(npcName)
            }
            scheduleNovaBuildTutorial(sessionStore.state.value)
            maybeReviewBotanistScans()
        } else {
            _uiState.update {
                it.copy(
                    activeDialogue = buildDialogueUi(nextLine),
                    dialogueChoices = buildDialogueChoices(session)
                )
            }
            playVoiceCue(nextLine.voiceCue, force = nextLine.replayOnRevisit)
            nextLine.musicCue?.let { playDialogueMusic(it) }
        }
    }

    fun onDialogueChoiceSelected(optionId: String) {
        val session = activeDialogueSession ?: return
        telemetry.record(
            "dialogue_choice_selected",
            mapOf(
                "npc_id" to activeDialogueNpcName,
                "line_id" to session.current()?.id,
                "choice_id" to optionId
            )
        )
        val line = session.current()?.id.orEmpty()
        if (line.startsWith("w2_stasis_") || line.startsWith("w2_gate_") || line.startsWith("w2_mural_")) {
            when (optionId) {
                "wrong" -> playUiCue("error")
                "correct" -> if (line == "w2_gate_2") {
                    emitAudioCommands(listOf(World2Cues.sound("ui_click", .34f, SoundPulse.LATCH)))
                } else if (line != "w2_mural_2") {
                    emitAudioCommands(listOf(World2Cues.sound("ui_click", .26f, SoundPulse.MEMORY)))
                }
                else -> playUiCue("click")
            }
        } else playUiCue("confirm")
        val nextLine = session.choose(optionId)
        if (activeDialogueSession !== session) return
        if (nextLine == null) {
            val npcName = activeDialogueNpcName
            activeDialogueSession = null
            activeDialogueNpcName = null
            _uiState.update { it.copy(activeDialogue = null, dialogueChoices = emptyList()) }
            promptManager.setToastsSuspended(false)
            lastDialogueVoiceCue = null
            if (dialogueMusicActive && !dialogueMusicPersistent) {
                dialogueMusicTransitionJob?.cancel()
                dialogueMusicTransitionJob = null
                if (cinematicCoordinator.state.value != null || _uiState.value.cinematic != null) {
                    // Hand off restoration to cinematic completion so closing dialogue
                    // doesn't slam room music back on top of an incoming cinematic.
                    cinematicMusicActive = true
                } else {
                    playRoomAudio(sessionStore.state.value.hubId, _uiState.value.currentRoom?.id)
                }
            }
            dialogueMusicActive = false
            if (!npcName.isNullOrBlank()) {
                handleNpcTrigger("dialogue_closed", npcName, resolveNpcDialogueName(npcName))
                while (activeDialogueSession == null && pendingDialogueNpcs.isNotEmpty()) {
                    startImmediateDialogue(pendingDialogueNpcs.removeFirst())
                }
                if (activeDialogueSession == null) offerNpcTrade(npcName)
            }
            scheduleNovaBuildTutorial(sessionStore.state.value)
            maybeReviewBotanistScans()
        } else {
            _uiState.update {
                it.copy(
                    activeDialogue = buildDialogueUi(nextLine),
                    dialogueChoices = buildDialogueChoices(session)
                )
            }
            playVoiceCue(nextLine.voiceCue, force = nextLine.replayOnRevisit)
            nextLine.musicCue?.let { playDialogueMusic(it) }
        }
    }

    fun onDialogueVoiceRequested(cueId: String) {
        if (cueId.isBlank()) return
        playVoiceCue(cueId, force = true)
    }

    fun playQuestPresentationCue(key: String) {
        if (key.isBlank()) return
        val feature = featureSound
        if (feature?.isActive == true) {
            val room = featureRoom
            viewModelScope.launch(dispatchers.main) {
                feature.join()
                if (!feature.isCancelled && _uiState.value.currentRoom?.id == room) playUiCue(key)
            }
            return
        }
        if (lastCinematicMusicStepKey?.startsWith("scene_w2_orion") == true || landingPending) return
        playUiCue(key)
    }

    /** Offer commerce only after authored dialogue has executed its quest triggers. */
    private fun offerNpcTrade(npcName: String): Boolean {
        val dialogueName = resolveNpcDialogueName(npcName)
        val shopId = merchantShopByDialogueName[dialogueName.lowercase(Locale.getDefault())] ?: return false
        val room = _uiState.value.currentRoom ?: return false
        if (visibleNpcsForRoom(room).none { resolveNpcDialogueName(it).equals(dialogueName, true) }) return false
        // Rooms with a standalone shop action keep their existing access rules until migrated.
        if (room.actions.any { it["type"] == "shop" && it["shop_id"] == shopId }) return false
        val shop = shopRepository.shopById(shopId) ?: return false
        showShopGreeting(shop, shop.greeting ?: "Take a look at what I have in stock.")
        _uiState.update { state ->
            state.copy(shopGreeting = state.shopGreeting?.copy(
                shopName = dialogueName
            ))
        }
        return true
    }

    private fun resolveNpcDialogueName(npcName: String): String {
        val key = npcName.trim().lowercase(Locale.getDefault())
        return npcDialogueNameByKey[key] ?: npcName
    }

    private fun handleNpcTrigger(triggerType: String, rawNpcName: String, dialogueName: String) {
        eventManager.handleTrigger(triggerType, EventPayload.TalkTo(rawNpcName))
        if (!rawNpcName.equals(dialogueName, ignoreCase = true)) {
            eventManager.handleTrigger(triggerType, EventPayload.TalkTo(dialogueName))
        }
    }


    fun openRoomActions() { _uiState.update { it.copy(roomActionsVisible = true) } }
    fun dismissRoomActions() { _uiState.update { it.copy(roomActionsVisible = false) } }
    fun dismissRoomObject() { _uiState.update { it.copy(roomObjectOffer = null) } }
    fun inspectRoomAction(action: RoomAction) {
        dismissRoomActions()
        if (_uiState.value.actions.none { it.actionKey() == action.actionKey() }) return
        val offer = if ((action as? GenericAction)?.actionEvent == "astra_disembark" && !isBurgQuestSession) {
            val state = sessionStore.state.value
            val dock = AstraTravel.dockingLocation(state, worldAssets.loadHubs(), worldAssets.loadHubNodes())
            val destination = if (AstraTravel.disembarksToMap(state)) {
                worldAssets.loadHubs().firstOrNull { it.id == dock.hubId }?.title ?: dock.title.substringAfter(": ")
            } else {
                roomsById[dock.roomId]?.title ?: dock.title.substringAfter(": ")
            }
            com.example.starborn.feature.exploration.presentation.RoomObjectOffer(action,
                "Cargo ramp", "The ramp leads to $destination.", "Disembark")
        } else com.example.starborn.feature.exploration.presentation.roomObjectOffer(action)
        val canOffer = (action as? GenericAction)?.actionEvent != "w3_mq15_launch_astra" ||
            ("scan_shield_gap" in sessionStore.state.value.questTasksCompleted["w3_mq15"].orEmpty() &&
                eventManager.canHandleTrigger("player_action", EventPayload.Action("w3_mq15_launch_astra")))
        if (offer != null && canOffer && _uiState.value.actionHints[action.actionKey()]?.locked != true) {
            _uiState.update { it.copy(roomObjectOffer = offer) }
        } else onActionSelected(action)
    }
    fun confirmRoomObject() {
        val action = _uiState.value.roomObjectOffer?.action ?: return
        if (action is GenericAction && action.type == "glade_puffball") {
            if (_uiState.value.currentRoom?.id != com.example.starborn.feature.exploration.presentation.GLADE_BALL_ROOM || _uiState.value.isLoading || _uiState.value.gladeBallAnimating) {
                dismissRoomObject(); return
            }
            setNoticePresentationBlocked("glade-play", true)
            _uiState.update { it.copy(roomObjectOffer = null, gladeBallAnimating = true, gladeBallPlayToken = it.gladeBallPlayToken + 1) }
            return
        }
        dismissRoomObject()
        if (_uiState.value.actions.any { it.actionKey() == action.actionKey() }) {
            val route = (action as? GenericAction)?.actionEvent
            if (route in serviceRoutes && eventManager.canHandleTrigger("player_action", EventPayload.Action(route!!))) {
                _uiState.value.currentRoom?.id?.let { setRoomStateValue(it, "route_confirmed_$route", true) }
            }
            onActionSelected(action)
        }
    }

    private val serviceRoutes = mapOf(
        "w2_mq05_return_to_pod" to ("Pod Fragment" to "The maintenance passage follows the old conduit run back to the crashed pod. You can recover the conduits there."),
        "w2_mq05_return_to_hangar" to ("Hangar Bay" to "The maintenance passage climbs back to the Astra's launch hangar.")
    )

    fun onActionSelected(action: RoomAction) {
        // Ignore underlying room callbacks while a conversation owns interaction.
        if (activeDialogueSession != null) return
        guardedActionMessage(_uiState.value.currentRoom, action)?.let { message ->
            showInspection(message)
            updateActionHints(_uiState.value.currentRoom)
            return
        }
        if (action is GenericAction && action.type == "repair_bench") {
            val state = _uiState.value
            if (state.currentRoom?.id != "workshop_floor" || action !in state.actions ||
                "ms_w1_mq01_cryo_repaired" in state.completedMilestones) return
            // A save can land between the inventory transaction and the build result dismissal.
            if (inventoryService.hasItem("functional_cryo_inductor")) {
                onTinkeringCrafted("functional_cryo_inductor")
            } else {
                emitEvent(ExplorationEvent.OpenTinkering("jeds_bench", "repair_cryo_inductor"))
            }
            return
        }
        val routeId = (action as? GenericAction)?.actionEvent
        val route = serviceRoutes[routeId]
        if (route != null && _uiState.value.actions.any { it.actionKey() == action.actionKey() } &&
            eventManager.canHandleTrigger("player_action", EventPayload.Action(routeId!!)) &&
            _uiState.value.roomState["route_confirmed_$routeId"] != true) {
            _uiState.update { it.copy(roomObjectOffer = com.example.starborn.feature.exploration.presentation.RoomObjectOffer(
                action, "Passage to ${route.first}", route.second, "Follow the passage")) }
            return
        }
        val actionHint = _uiState.value.actionHints[action.actionKey()]
        telemetry.record(
            "room_action_selected",
            mapOf(
                "room_id" to _uiState.value.currentRoom?.id,
                "action_key" to action.actionKey(),
                "action_type" to action.javaClass.simpleName,
                "locked" to (actionHint?.locked == true)
            )
        )
        if (actionHint?.locked != true && action !is TravelAction && !action.hasAuthoredAudioCue()) {
            playUiCue("action_inspect")
        }
        dismissBlockedPrompt()
        if (actionHint?.locked == true) {
            playUiCue("error")
            val message = actionHint.message?.takeIf { it.isNotBlank() }
                ?: "That isn't available yet."
            showInspection(message)
            updateActionHints(_uiState.value.currentRoom)
            return
        }
        promptManager.setPresentationBlocked("room-action", true)
        try {
        when (action) {
            is TravelAction -> travel(action.direction)
            is ToggleAction -> handleToggleAction(action)
            is ContainerAction -> handleContainerAction(action)
            is TinkeringAction -> handleTinkeringAction(
                label = action.name,
                shopId = action.shopId,
                lockedMessage = action.conditionUnmetMessage
            )
            is ShopAction -> handleShopAction(action)
            is RestStopAction -> handleRestStopAction(action)
            is TuningPuzzleAction -> handleTuningPuzzleAction(action)
            is GenericAction -> handleGenericAction(action)
            else -> Unit
        }
        } finally { promptManager.setPresentationBlocked("room-action", false) }
        updateActionHints(_uiState.value.currentRoom)
    }

    private fun RoomAction.hasAuthoredAudioCue(): Boolean =
        eventIdsForAction().any { eventId -> eventHasAudioCue(eventId) }

    private fun RoomAction.eventIdsForAction(): List<String> = when (this) {
        is ToggleAction -> {
            val currentState = _uiState.value.roomState[stateKey] ?: false
            val eventId = if (!currentState) actionEventOn else actionEventOff
            listOfNotNull(eventId?.takeIf { it.isNotBlank() })
        }
        is ContainerAction -> listOfNotNull(actionEvent?.takeIf { it.isNotBlank() })
        is ShopAction -> listOfNotNull(actionEvent?.takeIf { it.isNotBlank() })
        is RestStopAction -> listOfNotNull(restEvent?.takeIf { it.isNotBlank() })
        is TuningPuzzleAction -> listOfNotNull(tuningPuzzlesById[puzzleId]?.successEvent?.takeIf { it.isNotBlank() })
        is GenericAction -> listOfNotNull(actionEvent?.takeIf { it.isNotBlank() })
        is TravelAction -> emptyList()
        else -> emptyList()
    }

    private fun eventHasAudioCue(eventId: String): Boolean =
        eventsById[eventId]?.actions.orEmpty().any(::eventActionHasAudioCue)

    private fun eventActionHasAudioCue(action: EventAction): Boolean =
        action.type.equals("audio_layer", ignoreCase = true) ||
            action.onComplete.orEmpty().any(::eventActionHasAudioCue) ||
            action.`do`.orEmpty().any(::eventActionHasAudioCue) ||
            action.elseDo.orEmpty().any(::eventActionHasAudioCue)

    private fun playToggleStateCue(stateKey: String, enable: Boolean) {
        if (stateKey == "sluice_drained" && _uiState.value.currentRoom?.id == "sector9_stream_sunken_passage") {
            playRoomAudio(sessionStore.state.value.hubId, _uiState.value.currentRoom?.id)
            emitAudioCommands(World2Cues.dip(.76f, .58f, 70, 860, 460))
            featureRoom = _uiState.value.currentRoom?.id
            featureSound?.cancel()
            featureSound = viewModelScope.launch(dispatchers.main) {
                World2Cues.perform(World2Cues.wheel(enable), ::emitAudioCommands)
            }
            return
        }
        val normalized = stateKey.lowercase(Locale.getDefault())
        val cue = when {
            normalized in setOf("light_on", "lamp_on", "power_on") ||
                normalized.contains("light") ||
                normalized.contains("lamp") ||
                normalized.contains("power") ||
                normalized.contains("generator") -> if (enable) "sfx_bunk_light_on" else "sfx_bunk_light_off"
            normalized.contains("door") ||
                normalized.contains("gate") ||
                normalized.contains("airlock") ||
                normalized.contains("hatch") ||
                normalized.contains("lock") -> if (enable) "door_open" else "door_close"
            else -> "confirm"
        }
        playUiCue(cue)
    }

    private fun handleToggleAction(action: ToggleAction) {
        val stateKey = action.stateKey
        if (stateKey.isBlank()) {
            val fallback = action.popupTitle?.takeIf { it.isNotBlank() } ?: action.name
            if (fallback.isNotBlank()) {
                postStatus(fallback)
            }
            return
        }
        val currentState = _uiState.value.roomState[stateKey] ?: false
        val targetState = !currentState
        val title = action.popupTitle?.takeIf { it.isNotBlank() }
            ?: action.name.ifBlank { formatStateKey(stateKey) }
        val enableLabel = action.labelOn.ifBlank { "Turn on" }
        val disableLabel = action.labelOff.ifBlank { "Turn off" }
        val roomId = _uiState.value.currentRoom?.id
        val applied = setRoomStateValue(roomId, stateKey, targetState)
        val eventId = if (targetState) {
            action.actionEventOn?.takeIf { it.isNotBlank() }
        } else {
            action.actionEventOff?.takeIf { it.isNotBlank() }
        }
        if (eventId != null && eventsById.containsKey(eventId)) {
            val event = eventsById[eventId]
            val message = if (targetState) {
                event?.onMessage ?: enableLabel
            } else {
                event?.offMessage ?: disableLabel
            }
            if (!shouldSuppressStateAnnouncement(stateKey)) {
                pendingStateMessage = message
                suppressNextStateMessage = true
            } else {
                pendingStateMessage = null
                suppressNextStateMessage = false
            }
            triggerPlayerAction(eventId)
            if (applied != null && !eventHasAudioCue(eventId) && !isStellariumGeneratorToggle(action)) {
                playToggleStateCue(stateKey, targetState)
            }
        } else if (applied != null) {
            if (!isStellariumGeneratorToggle(action)) {
                playToggleStateCue(stateKey, targetState)
            }
            if (!shouldSuppressStateAnnouncement(stateKey)) {
                val message = if (targetState) enableLabel else disableLabel
                postStatus(message)
            }
        }
        showGeneratorAnnouncementIfNeeded(action, targetState, title)
    }

    private fun showGeneratorAnnouncementIfNeeded(action: ToggleAction, targetState: Boolean, title: String) {
        if (!isStellariumGeneratorToggle(action)) return
        val message = if (targetState) {
            sessionStore.setMilestone("ms_mine_power_on")
            milestoneMessages["ms_mine_power_on"] ?: STELLARIUM_GENERATOR_ON_MESSAGE_FALLBACK
        } else {
            STELLARIUM_GENERATOR_OFF_MESSAGE
        }
        playUiCue(if (targetState) "sfx_bunk_light_on" else "sfx_bunk_light_off")
        showInspection(message)
    }

    private fun isStellariumGeneratorToggle(action: ToggleAction): Boolean {
        val titleContainsRelayOrGen = action.popupTitle?.contains("relay", ignoreCase = true) == true ||
            action.popupTitle?.contains("generator", ignoreCase = true) == true
        val nameContainsBreakerOrGen = action.name.contains("breaker", ignoreCase = true) ||
            action.name.contains("generator", ignoreCase = true)
        val eventOnMatches = action.actionEventOn?.equals(STELLARIUM_GENERATOR_ON_EVENT, ignoreCase = true) == true
        val eventOffMatches = action.actionEventOff?.equals(STELLARIUM_GENERATOR_OFF_EVENT, ignoreCase = true) == true
        return action.stateKey.equals("power_on", ignoreCase = true) &&
            (titleContainsRelayOrGen || nameContainsBreakerOrGen || eventOnMatches || eventOffMatches)
    }

    fun onTogglePromptSelection(enable: Boolean) {
        val prompt = _uiState.value.togglePrompt ?: return
        val currentState = _uiState.value.roomState[prompt.stateKey] ?: false
        if (enable == currentState) {
            playUiCue("error")
            val message = if (enable) {
                "${prompt.title} is already on."
            } else {
                "${prompt.title} is already off."
            }
            postStatus(message)
            _uiState.update { it.copy(togglePrompt = null) }
            return
        }
        val eventId = if (enable) prompt.eventOn else prompt.eventOff
        if (!eventId.isNullOrBlank()) {
            val event = eventsById[eventId]
            val message = if (enable) {
                prompt.onMessage ?: event?.onMessage ?: prompt.enableLabel
            } else {
                prompt.offMessage ?: event?.offMessage ?: prompt.disableLabel
            }
            if (!shouldSuppressStateAnnouncement(prompt.stateKey)) {
                pendingStateMessage = message
                suppressNextStateMessage = true
            } else {
                pendingStateMessage = null
                suppressNextStateMessage = false
            }
            triggerPlayerAction(eventId)
            if (!eventHasAudioCue(eventId)) {
                playToggleStateCue(prompt.stateKey, enable)
            }
        } else {
            val roomId = prompt.roomId ?: _uiState.value.currentRoom?.id
            val applied = setRoomStateValue(roomId, prompt.stateKey, enable)
            if (applied != null) {
                playToggleStateCue(prompt.stateKey, enable)
                if (!shouldSuppressStateAnnouncement(prompt.stateKey)) {
                    val message = if (enable) prompt.enableLabel else prompt.disableLabel
                    postStatus(message)
                }
            }
        }
        _uiState.update { it.copy(togglePrompt = null) }
    }

    fun dismissTogglePrompt() {
        _uiState.update { it.copy(togglePrompt = null) }
    }

    fun dismissTuningPuzzle() {
        _uiState.update { it.copy(tuningPuzzle = null) }
    }

    fun updateTuningSlider(sliderId: String, value: Float) {
        _uiState.update { state ->
            val puzzle = state.tuningPuzzle ?: return@update state
            state.copy(
                tuningPuzzle = puzzle.copy(
                    sliders = puzzle.sliders.map { slider ->
                        if (slider.id == sliderId) {
                            slider.copy(value = value.coerceIn(slider.min, slider.max))
                        } else {
                            slider
                        }
                    },
                    feedback = null
                )
            )
        }
    }

    fun submitTuningPuzzle() {
        val ui = _uiState.value.tuningPuzzle ?: return
        val definition = tuningPuzzlesById[ui.id] ?: run {
            postStatus("Tuning puzzle data unavailable.")
            return
        }
        if (!eventManager.canHandleTrigger("player_action", EventPayload.Action(definition.successEvent))) {
            _uiState.update { it.copy(tuningPuzzle = null) }
            showInspection("The tuning interface is not ready yet.")
            return
        }
        val solved = ui.sliders.all { slider ->
            abs(slider.value - slider.target) <= slider.tolerance
        }
        if (!solved) {
            playUiCue("error")
            _uiState.update { state ->
                state.copy(tuningPuzzle = state.tuningPuzzle?.copy(feedback = ui.failureHint))
            }
            return
        }
        definition.audioCue?.takeIf { it.isNotBlank() }?.let { cue ->
            if (ui.id == "w2_biolum_matrix_tune") {
                emitAudioCommands(World2Cues.dip(.82f, .76f, 45, 550, 300) +
                    World2Cues.sound(cue, .50f, SoundPulse.RETURN))
            } else emitAudioCommands(audioRouter.commandsForUi(cue))
        }
        _uiState.update { it.copy(tuningPuzzle = null) }
        definition.successMessage?.takeIf { it.isNotBlank() }?.let { postStatus(it) }
        triggerPlayerAction(definition.successEvent)
    }

    fun clearStatusMessage() {
        viewModelScope.launch(dispatchers.main) {
            _uiState.update { it.copy(statusMessage = null) }
        }
    }

    fun dismissBlockedPrompt() {
        viewModelScope.launch(dispatchers.main) {
            _uiState.update { it.copy(blockedPrompt = null) }
        }
    }

    fun onBlockedPromptHint(sceneId: String) {
        if (sceneId.isBlank()) return
        startCinematic(sceneId)
    }

    fun setNoticePresentationBlocked(owner: String, blocked: Boolean) {
        promptManager.setPresentationBlocked(owner, blocked)
    }

    fun dismissPrompt() { promptManager.dismissCurrent() }
    fun dismissPrompt(expectedId: String?) { promptManager.dismissCurrent(expectedId) }

    fun onTinkerTutorialStep(step: com.example.starborn.feature.crafting.TinkeringTutorialStep) {
        // In-context tutorial guide banner renders directly within the Workbench interface
    }

    fun debugTriggerTinkeringTutorial() {
        viewModelScope.launch(dispatchers.main) {
            inventoryService.addItem("cryo_inductor", 1)
            inventoryService.addItem("scrap_metal", 2)
            sessionStore.startQuest("w1_mq01", track = true)
            questRuntimeManager.markTaskComplete("w1_mq01", "talk_to_jed")
            questRuntimeManager.markTaskComplete("w1_mq01", "equip_starter_gear")
            sessionStore.setMilestone("ms_w1_mq01_workshop_briefed")
            sessionStore.clearMilestone("ms_w1_mq01_cryo_repaired")
            sessionStore.setRoom("pit_workshop")
            warpToRoom("pit_workshop")
            _uiState.update {
                it.copy(
                    isMenuOverlayVisible = true,
                    menuTab = MenuTab.FIELD_KIT
                )
            }
            postStatus("⚡ FAST TEST: Tinkering Tutorial primed & Field Kit opened!")
        }
    }

    fun dismissNarration() {
        val expected = _uiState.value.narrationPrompt ?: return
        if (featureRoom == "sector9_hall_of_echoes") featureSound?.cancel()
        viewModelScope.launch(dispatchers.main) {
            if (_uiState.value.narrationPrompt != expected) return@launch
            val next = if (narrationQueue.isEmpty()) null else narrationQueue.removeFirst()
            _uiState.update { it.copy(narrationPrompt = next) }
            if (next == null) {
                promptManager.setPresentationBlocked("narration", false)
                maybeReviewBotanistScans()
            }
        }
    }

    fun onFishingResult(result: FishingResultPayload, restoreAudio: Boolean = true) {
        if (result.success && !result.itemId.isNullOrBlank()) {
            val itemId = result.itemId
            val quantity = (result.quantity ?: 1).coerceAtLeast(1)
            if (!result.secured) inventoryService.addItem(itemId, quantity)
            val displayName = inventoryService.itemDisplayName(itemId)
            val message = result.message?.takeIf { it.isNotBlank() } ?: "Caught $displayName!"
            postStatus(message)
            emitEvent(ExplorationEvent.ItemGranted(displayName, quantity))
            triggerPlayerAction("fishing_success", itemId)
        } else {
            val message = result.message?.takeIf { it.isNotBlank() } ?: "The fish got away."
            postStatus(message)
            triggerPlayerAction("fishing_failed")
        }
        if (restoreAudio) {
            emitAudioCommands(audioRouter.restoreLayer(AudioCueType.MUSIC))
            emitAudioCommands(audioRouter.restoreLayer(AudioCueType.AMBIENT))
        }
    }

    fun openMapLegend() {
        viewModelScope.launch(dispatchers.main) {
            playUiCue("click")
            _uiState.update { it.copy(isMapLegendVisible = true) }
        }
    }

    fun closeMapLegend() {
        viewModelScope.launch(dispatchers.main) {
            playUiCue("click")
            _uiState.update { it.copy(isMapLegendVisible = false) }
        }
    }

    fun openQuestLog() {
        viewModelScope.launch(dispatchers.main) {
            playUiCue("click")
            _uiState.update { it.copy(isQuestLogVisible = true) }
        }
    }

    fun closeQuestLog() {
        viewModelScope.launch(dispatchers.main) {
            playUiCue("click")
            _uiState.update { it.copy(isQuestLogVisible = false) }
        }
    }

    fun openQuestDetails(questId: String) {
        viewModelScope.launch(dispatchers.main) {
            val detail = buildQuestDetail(
                questId = questId,
                questState = questRuntimeManager.state.value,
                questRepository = questRepository,
                runtimeManager = questRuntimeManager,
                inventoryService = inventoryService
            )
            if (detail != null) {
                _uiState.update { it.copy(questDetail = detail) }
            } else {
                postStatus("Quest details unavailable.")
            }
        }
    }

    fun closeQuestDetails() {
        viewModelScope.launch(dispatchers.main) {
            _uiState.update { it.copy(questDetail = null) }
        }
    }

    fun toggleQuestTracking(questId: String) {
        viewModelScope.launch(dispatchers.main) {
            val current = sessionStore.state.value.trackedQuestId
            val next = if (current != null && current.equals(questId, ignoreCase = true)) {
                null
            } else questId
            questRuntimeManager.trackQuest(next)
            _uiState.update { state ->
                val updatedDetail = state.questDetail?.takeIf { it.id.equals(questId, ignoreCase = true) }
                    ?.copy(tracked = next != null)
                state.copy(questDetail = updatedDetail ?: state.questDetail)
            }
        }
    }

    fun closeAstraRecreation() { _uiState.update { it.copy(isAstraRecreationVisible = false) } }

    fun openRecreationArcade(id: String) {
        if (sessionStore.state.value.hubId != AstraTravel.HUB_ID || !_uiState.value.isAstraRecreationVisible) return
        if (_uiState.value.astraArcades.none { it.id == id } || !arcadeService.progress(id).installed) return
        closeAstraRecreation()
        playUiCue("arcade_coin")
        emitEvent(ExplorationEvent.OpenArcade(id))
    }

    val canOpenArcadePrizes: Boolean
        get() = sessionStore.state.value.hubId == AstraTravel.HUB_ID && !isBurgQuestSession

    fun openRecreationPrizes() {
        if (sessionStore.state.value.hubId != AstraTravel.HUB_ID || !_uiState.value.isAstraRecreationVisible || isBurgQuestSession) return
        closeAstraRecreation()
        handleShopAction(ShopAction("arcade prize dispenser", "arcade_prize_shop"))
    }

    fun openArcadePrizeDispenserFromParlor() {
        if (!canOpenArcadePrizes) return
        closeAstraRecreation()
        handleShopAction(ShopAction("arcade prize dispenser", "arcade_prize_shop"))
    }

    fun selectCargoRecord(section: String) {
        if (sessionStore.state.value.hubId != AstraTravel.HUB_ID) return
        val action = when (section) {
            "records" -> "astra_cargo_records"
            "cargo" -> "astra_cargo_manifest"
            "relics" -> "astra_relic_array"
            "catch" -> "astra_open_catch_log"
            else -> return
        }
        closeAstraFacility()
        closeCatchLog()
        triggerPlayerAction(action)
    }

    fun selectAstraFacilityEntry(action: String) {
        val facility = _uiState.value.astraFacility ?: return
        if (facility.entries.none { it.action == action }) return
        if (facility.recordSection == "records") {
            selectCargoRecord(action)
        } else if (facility.recordSection == null && sessionStore.state.value.roomId == "astra_quarters") {
            closeAstraFacility()
            startImmediateDialogue("line:$action")
        }
    }

    fun closeAstraFacility() { _uiState.update { it.copy(astraFacility = null) } }

    fun closeCatchLog() {
        _uiState.update { it.copy(isCatchLogVisible = false) }
    }

    fun openMilestoneGallery() {
        viewModelScope.launch(dispatchers.main) {
            playUiCue("click")
            _uiState.update { it.copy(isMilestoneGalleryVisible = true) }
        }
    }

    fun closeMilestoneGallery() {
        viewModelScope.launch(dispatchers.main) {
            playUiCue("click")
            _uiState.update { it.copy(isMilestoneGalleryVisible = false) }
        }
    }


    private var lastMenuTab: MenuTab = MenuTab.INVENTORY
    private var hasOpenedFieldMenu = false

    fun openMenuOverlay(defaultTab: MenuTab? = null, showTutorial: Boolean = true) {
        viewModelScope.launch(dispatchers.main) {
            emitAudioCommands(
                audioRouter.commandsForUi("menu_open") +
                    AudioCommand.SetMuffle(AudioCueType.MUSIC, amount = 0.78f, fadeMs = 65L)
            )
            val isTinkeringTut = _uiState.value.isTinkeringTutorialActive
            val tab = defaultTab ?: if (isTinkeringTut) MenuTab.FIELD_KIT
                else if (!hasOpenedFieldMenu && _uiState.value.settings.modernFieldMenu) MenuTab.STATS else lastMenuTab
            hasOpenedFieldMenu = true
            lastMenuTab = tab
            _uiState.update { it.copy(isMenuOverlayVisible = true, menuTab = tab, fishingJournal = fishingService.getJournal()) }
            if (showTutorial) maybeShowMenuTutorial(tab)
            if (tab == MenuTab.FIELD_KIT) {
                triggerPlayerAction("tinkering_screen_entered")
            }
        }
    }

    fun closeMenuOverlay() {
        viewModelScope.launch(dispatchers.main) { closeFieldMenu() }
    }

    private fun closeFieldMenu() {
        if (!_uiState.value.isMenuOverlayVisible) return
        emitAudioCommands(
            audioRouter.commandsForUi("menu_close") +
                AudioCommand.SetMuffle(AudioCueType.MUSIC, amount = 0f, fadeMs = 110L)
        )
        promptManager.setToastsSuspended(false)
        _uiState.update {
            it.copy(
                isMenuOverlayVisible = false,
                questDetail = null,
                partyMemberDetails = null,
                skillTreeOverlay = null,
                isMapLegendVisible = false,
            )
        }
    }

    fun requestReturnToHub() {
        viewModelScope.launch(dispatchers.main) {
            val currentRoom = _uiState.value.currentRoom
            if (isBurgQuestSession && sessionStore.state.value.hubId == AstraTravel.HUB_ID) {
                dismissAstraNavConsole()
                _uiState.update { it.copy(showBurgQuestAstraExitDialog = true) }
                return@launch
            }
            if (currentRoom?.id == AstraTravel.ENTRY_ROOM_ID) {
                disembarkAstra()
                return@launch
            }
            if (!canReturnToHub(currentRoom)) {
                playUiCue("error")
                postStatus(returnToHubBlockedMessage(currentRoom))
                return@launch
            }
            playUiCue("menu_action")
            emitEvent(ExplorationEvent.ReturnToHub)
        }
    }

    fun openSkillTree(characterId: String) {
        viewModelScope.launch(dispatchers.main) {
            val overlay = buildSkillTreeOverlay(characterId, sessionStore.state.value)
            if (overlay != null) {
                playUiCue("menu_open")
                _uiState.update { it.copy(skillTreeOverlay = overlay) }
            } else {
                val name = charactersById[characterId]?.name ?: "that character"
                postStatus("Skill data unavailable for $name.")
            }
        }
    }

    fun closeSkillTreeOverlay() {
        viewModelScope.launch(dispatchers.main) {
            _uiState.update { it.copy(skillTreeOverlay = null) }
        }
    }

    fun openPartyMemberDetails(characterId: String) {
        viewModelScope.launch(dispatchers.main) {
            val character = charactersById[characterId] ?: run {
                postStatus("Unable to show details for that character.")
                return@launch
            }
            val sessionState = sessionStore.state.value
            val xp = sessionState.partyMemberXp[character.id]
                ?: sessionState.playerXp.takeIf { character.id == sessionState.playerId }
                ?: character.xp
            val level = sessionState.partyMemberLevels[character.id]
                ?: sessionState.playerLevel.takeIf { character.id == sessionState.playerId }
                ?: character.level
            val (startXp, nextXp) = levelingManager.levelBounds(level)
            val xpLabel = buildString {
                append(xp)
                append(" XP")
                nextXp?.let { next ->
                    val toNext = max(next - xp, 0)
                    append(" • ")
                    append(toNext)
                    append(" to next")
                }
            }
            val maxHp = maximumHp(character, sessionState).coerceAtLeast(0)
            val currentHp = (sessionState.partyMemberHp[character.id] ?: maxHp).coerceIn(0, maxHp)
            val hpLabel = if (maxHp > 0) "$currentHp / $maxHp HP" else null
            val primaryStats = listOf(
                CharacterStatValueUi("Strength", character.strength.toString()),
                CharacterStatValueUi("Vitality", character.vitality.toString()),
                CharacterStatValueUi("Agility", character.agility.toString()),
                CharacterStatValueUi("Focus", character.focus.toString()),
                CharacterStatValueUi("Luck", character.luck.toString())
            )
            val combatStats = listOf(
                CharacterStatValueUi("Attack", CombatFormulas.attackPower(character.strength).toString()),
                CharacterStatValueUi("Defense", CombatFormulas.defensePower(character.vitality).toString()),
                CharacterStatValueUi(
                    "Speed",
                    String.format(Locale.getDefault(), "%.1f", CombatFormulas.speed(0, character.agility))
                ),
                CharacterStatValueUi(
                    "Accuracy",
                    String.format(Locale.getDefault(), "%.1f%%", CombatFormulas.accuracy(character.focus))
                ),
                CharacterStatValueUi(
                    "Evasion",
                    String.format(Locale.getDefault(), "%.1f%%", CombatFormulas.evasion(character.agility))
                ),
                CharacterStatValueUi(
                    "Crit Rate",
                    String.format(
                        Locale.getDefault(),
                        "%.1f%%",
                        CombatFormulas.critChance(character.focus, character.luck)
                    )
                ),
                CharacterStatValueUi(
                    "Resistance",
                    CombatFormulas.generalResistance(character.focus).toString()
                )
            )
            val learned = com.example.starborn.domain.leveling.CrewBuildPrototype.earnedSkills(sessionState)
                .mapNotNull { skillsById[it] }
                .filter { it.character == character.id }
                .sortedBy { it.name.lowercase(Locale.getDefault()) }

            playUiCue("menu_open")
            _uiState.update {
                it.copy(
                    partyMemberDetails = PartyMemberDetailsUi(
                        id = character.id,
                        name = character.name,
                        level = level,
                        xpLabel = xpLabel,
                        hpLabel = hpLabel,
                        portraitPath = character.miniIconPath,
                        primaryStats = primaryStats,
                        combatStats = combatStats,
                        hpProgress = if (maxHp > 0) (currentHp.toFloat() / maxHp).coerceIn(0f, 1f) else null,
                        xpProgress = nextXp?.let { next ->
                            if (next > startXp) ((xp - startXp).toFloat() / (next - startXp)).coerceIn(0f, 1f) else 1f
                        } ?: 1f,
                        unlockedSkills = learned.map { it.name },
                        skillMinimums = learned.mapNotNull { skill ->
                            com.example.starborn.domain.combat.SkillEconomy.minimumLabel(skill)?.let { skill.name to it }
                        }.toMap(),
                        attackUpgrades = com.example.starborn.domain.combat.NovaWeaponUpgrades.combatPassives
                            .filter { it in sessionState.unlockedSkills }
                            .mapNotNull { skillsById[it]?.takeIf { skill -> skill.character == character.id } }
                            .associate { it.name to it.description }
                    )
                )
            }
        }
    }

    fun closePartyMemberDetails() {
        viewModelScope.launch(dispatchers.main) {
            _uiState.update { it.copy(partyMemberDetails = null) }
        }
    }

    fun resetPrototypeBuild(characterId: String) {
        viewModelScope.launch(dispatchers.main) {
            if (sessionStore.resetPrototypeBuild(characterId)) {
                playUiCue("confirm")
                postStatus("Build reset. Spent AP returned to the party.")
                _uiState.update { it.copy(skillTreeOverlay = buildSkillTreeOverlay(characterId, sessionStore.state.value)) }
            }
        }
    }

    fun unlockSkillNode(nodeId: String) {
        viewModelScope.launch(dispatchers.main) {
            val overlay = _uiState.value.skillTreeOverlay ?: return@launch
            val branchNode = overlay.branches
                .flatMap { it.nodes }
                .firstOrNull { it.id == nodeId } ?: return@launch
            val status = branchNode.status
            if (status.unlocked) {
                postStatus("${branchNode.name} already learned.")
                return@launch
            }
            if (!status.canPurchase) {
                val unmetLabels = status.unmetRequirements.mapNotNull { unmetId ->
                    branchNode.requirements.firstOrNull { it.id == unmetId }?.label
                }
                val message = when {
                    !status.hasEnoughAp -> "Not enough Ability Points."
                    !status.meetsTierRequirement -> "Invest ${status.requiredApForTier} AP into this tree to reach the next tier."
                    unmetLabels.isNotEmpty() -> "Requires ${unmetLabels.joinToString(", ")}."
                    else -> "Cannot unlock ${branchNode.name} yet."
                }
                postStatus(message)
                return@launch
            }
            val definition = findSkillNode(overlay.characterId, nodeId) ?: return@launch
            if (com.example.starborn.domain.leveling.NovaBuildPrototype.isEnabled(sessionStore.state.value)) {
                if (!sessionStore.purchasePrototypeNode(nodeId)) {
                    playUiCue("error")
                    postStatus("Purchase unavailable. Check AP and prerequisites.")
                    return@launch
                }
                tutorialManager.markCompleted(com.example.starborn.domain.tutorial.NovaProgressionTutorial.FIRST_AP)
                promptManager.discardMatching { it.id == com.example.starborn.domain.tutorial.NovaProgressionTutorial.FIRST_AP }
                playUiCue("skill_unlock")
                postStatus("Learned ${branchNode.name}")
                _uiState.update { it.copy(skillTreeOverlay = buildSkillTreeOverlay(overlay.characterId, sessionStore.state.value)) }
                return@launch
            }
            val cost = definition.costAp.coerceAtLeast(0)
            if (!sessionStore.spendAp(cost)) {
                playUiCue("error")
                postStatus("Not enough Ability Points.")
                return@launch
            }
            sessionStore.unlockSkill(definition.id)
            playUiCue("skill_unlock")
            postStatus("Learned ${branchNode.name}")
            val refreshed = buildSkillTreeOverlay(overlay.characterId, sessionStore.state.value)
            _uiState.update { it.copy(skillTreeOverlay = refreshed) }
        }
    }

    fun onMenuActionInvoked() {
        playUiCue("menu_action")
    }

    fun quickSave() {
        viewModelScope.launch(dispatchers.io) {
            val success = runCatching { saveRepository.quickSave() }.getOrElse { false }
            playUiCue(if (success) "save_confirm" else "error")
            val message = if (success) "Quicksave complete." else "Unable to quicksave."
            postStatus(message)
        }
    }

    private fun saveCampaignCompletion() {
        viewModelScope.launch(dispatchers.main) {
            val saved = withContext(dispatchers.io) {
                runCatching { saveRepository.save(SessionSaveRepository.AUTOSAVE_SLOT) }.isSuccess
            }
            val message = if (saved) "Campaign saved. Master Protocol unlocked."
                else "The ending played. Save from the field menu to keep your progress."
            emitEvent(ExplorationEvent.ShowToast("campaign_complete", message))
        }
    }

    fun quickSaveAndReturnToTitle(onReturn: () -> Unit) {
        viewModelScope.launch(dispatchers.io) {
            val success = runCatching { saveRepository.quickSave() }.getOrDefault(false)
            if (success) {
                playUiCue("save_confirm")
                withContext(dispatchers.main) { onReturn() }
            } else {
                playUiCue("error")
                postStatus("Unable to quicksave. Still in game; try saving again.")
            }
        }
    }

    suspend fun saveGame(slot: Int = 1): Boolean = withContext(dispatchers.io) {
        val success = when (slot) {
            SessionSaveRepository.QUICKSAVE_SLOT -> runCatching { saveRepository.quickSave() }.getOrDefault(false)
            else -> runCatching { saveRepository.save(slot) }.isSuccess
        }
        playUiCue(if (success) "save_confirm" else "error")
        val label = if (slot == SessionSaveRepository.QUICKSAVE_SLOT) "quicksave" else "slot $slot"
        postStatus(if (success) "Saved to $label." else "Save failed. Try again.")
        success
    }

    fun loadGame(slot: Int = 1) {
        viewModelScope.launch(dispatchers.main) {
            triggerFadeOverlay(
                fromAlpha = 0f,
                toAlpha = 1f,
                durationMillis = 350
            ) {
                viewModelScope.launch(dispatchers.io) {
                    val success = when (slot) {
                        SessionSaveRepository.QUICKSAVE_SLOT -> runCatching { saveRepository.loadQuickSave() }.getOrElse { false }
                        else -> runCatching { saveRepository.load(slot) }.getOrElse { false }
                    }
                    val label = if (slot == SessionSaveRepository.QUICKSAVE_SLOT) "quicksave" else "slot $slot"
                    val message = if (success) "Loaded $label." else "Load failed."
                    withContext(dispatchers.main) {
                        if (success) synchronizeRestoredWorld(sessionStore.state.value)
                        postStatus(message)
                        val targetRoomId = sessionStore.state.value.roomId
                        if (targetRoomId != null) {
                            warpToRoom(targetRoomId)
                        } else if (success) {
                            emitEvent(ExplorationEvent.ReturnToHub)
                        }
                        triggerFadeOverlay(
                            fromAlpha = 1f,
                            toAlpha = 0f,
                            durationMillis = 400
                        ) {}
                    }
                }
            }
        }
    }

    fun deleteGame(slot: Int) {
        viewModelScope.launch(dispatchers.io) {
            val result = when (slot) {
                SessionSaveRepository.QUICKSAVE_SLOT -> runCatching { saveRepository.clearQuickSave() }.isSuccess
                SessionSaveRepository.AUTOSAVE_SLOT -> runCatching { saveRepository.clearAutosave() }.isSuccess
                else -> runCatching { saveRepository.clear(slot) }.isSuccess
            }
            val label = when (slot) {
                SessionSaveRepository.QUICKSAVE_SLOT -> "quicksave"
                SessionSaveRepository.AUTOSAVE_SLOT -> "autosave"
                else -> "slot $slot"
            }
            postStatus(if (result) "Cleared $label." else "Unable to clear $label.")
        }
    }

    suspend fun fetchSaveSlots(): List<SaveSlotSummary> = withContext(dispatchers.io) {
        val quick = runCatching { saveRepository.quickSaveInfo() }.getOrNull()
        val slots = runCatching { saveRepository.slotInfos() }.getOrElse { emptyList() }
        buildList {
            add(quick.toSummary(SessionSaveRepository.QUICKSAVE_SLOT, isQuick = true))
            slots.forEach { (slot, info) ->
                add(info.toSummary(slot, isQuick = false))
            }
        }
    }

    fun placeholderSaveSlots(): List<SaveSlotSummary> = buildList {
        add(null.toSummary(SessionSaveRepository.QUICKSAVE_SLOT, isQuick = true))
        (SessionSaveRepository.MANUAL_SLOTS).forEach { slot ->
            add(null.toSummary(slot, isQuick = false))
        }
    }

    private fun GameSessionSlotInfo?.toSummary(slot: Int, isQuick: Boolean): SaveSlotSummary {
        val state = this?.state
        val savedAt = this?.savedAtMillis
        if (state == null || state.isEmptySlot()) {
            return SaveSlotSummary(
                slot = slot,
                state = null,
                title = if (isQuick) "Quicksave" else "Empty Slot",
                subtitle = if (isQuick) "No quicksave data" else "No data",
                isEmpty = true,
                isQuickSave = isQuick,
                isAutosave = false,
                savedAtMillis = null
            )
        }
        val location = buildList {
            state.roomId?.let { rid ->
                add(roomsById[rid]?.title?.takeIf { it.isNotBlank() } ?: rid.readableSaveLabel())
            }
            state.hubId?.let { hubId ->
                add(hubsById[hubId]?.title?.takeIf { it.isNotBlank() } ?: hubId.readableSaveLabel())
            }
        }.distinct().takeIf { it.isNotEmpty() }?.joinToString(" - ") ?: if (isQuick) "Quicksave" else "Unknown Location"
        val summary = saveDetails(state)
        val savedLabel = savedAt?.let {
            runCatching {
                Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("MMM d - HH:mm"))
            }.getOrNull()
        }
        val subtitle = listOfNotNull(summary, savedLabel).joinToString(" - ")
        return SaveSlotSummary(
            slot = slot,
            state = state,
            title = location,
            subtitle = subtitle,
            isEmpty = false,
            isQuickSave = isQuick,
            isAutosave = false,
            savedAtMillis = savedAt,
            partyPortraits = partyPortraitsFor(state)
        )
    }

    private fun GameSessionState.isEmptySlot(): Boolean {
        return roomId.isNullOrBlank() &&
            hubId.isNullOrBlank() &&
            activeQuests.isEmpty() &&
            inventory.isEmpty() &&
            completedQuests.isEmpty() &&
            completedMilestones.isEmpty()
    }

    private fun partyPortraitsFor(state: GameSessionState): List<String> {
        val partyIds = state.partyMembers.ifEmpty { listOfNotNull(state.playerId) }
        return partyIds.mapNotNull { id ->
            charactersById[id]?.miniIconPath?.takeIf { it.isNotBlank() }
        }
    }

    private fun saveDetails(state: GameSessionState): String {
        val world = state.worldId?.let { worldId ->
            worldsById[worldId]?.title?.takeIf { it.isNotBlank() } ?: worldId.readableSaveLabel()
        }
        return listOfNotNull(
            world,
            "Level ${state.playerLevel}",
            "${state.playerCredits} credits"
        ).joinToString(" • ")
    }

    private fun String.readableSaveLabel(): String =
        replace("_", " ")
            .split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { token ->
                token.lowercase(Locale.getDefault()).replaceFirstChar { ch ->
                    if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
                }
            }
            .ifBlank { this }

    fun selectMenuTab(tab: MenuTab) {
        val changed = _uiState.value.menuTab != tab
        lastMenuTab = tab
        _uiState.update { it.copy(menuTab = tab) }
        if (changed) {
            playUiCue("tab_switch")
        }
        maybeShowMenuTutorial(tab)
        if (tab == MenuTab.FIELD_KIT) {
            triggerPlayerAction("tinkering_screen_entered")
        }
    }

    fun updateMusicVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        if (abs(clamped - userMusicVolume) < 0.001f) return
        userMusicVolume = clamped
        _uiState.update { state ->
            state.copy(settings = state.settings.copy(musicVolume = clamped))
        }
        emitEvent(ExplorationEvent.AudioSettingsChanged(userMusicVolume, userSfxVolume, userVoiceVolume))
        viewModelScope.launch(dispatchers.io) {
            userSettingsStore.setMusicVolume(clamped)
        }
    }

    fun updateSfxVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        if (abs(clamped - userSfxVolume) < 0.001f) return
        userSfxVolume = clamped
        _uiState.update { state ->
            state.copy(settings = state.settings.copy(sfxVolume = clamped))
        }
        emitEvent(ExplorationEvent.AudioSettingsChanged(userMusicVolume, userSfxVolume, userVoiceVolume))
        viewModelScope.launch(dispatchers.io) {
            userSettingsStore.setSfxVolume(clamped)
        }
    }

    fun updateVoiceVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        if (abs(clamped - userVoiceVolume) < 0.001f) return
        userVoiceVolume = clamped
        _uiState.update { state ->
            state.copy(settings = state.settings.copy(voiceVolume = clamped))
        }
        emitEvent(ExplorationEvent.AudioSettingsChanged(userMusicVolume, userSfxVolume, userVoiceVolume))
        viewModelScope.launch(dispatchers.io) {
            userSettingsStore.setVoiceVolume(clamped)
        }
    }

    fun updateTutorialsEnabled(enabled: Boolean) {
        if (tutorialsEnabled == enabled) return
        tutorialsEnabled = enabled
        val currentSession = sessionStore.state.value
        val tinkeringTutorialActive = enabled &&
            "ms_w1_mq01_workshop_briefed" in currentSession.completedMilestones &&
            "ms_w1_mq01_cryo_repaired" !in currentSession.completedMilestones
        val gearTutorialActive = enabled && OpeningEquipmentGuide.needsGuidance(currentSession)
        _uiState.update { state ->
            state.copy(
                settings = state.settings.copy(tutorialsEnabled = enabled),
                isTinkeringTutorialActive = tinkeringTutorialActive,
                isGearTutorialActive = gearTutorialActive,
                skillTreeOverlay = state.skillTreeOverlay?.copy(tutorialGuide =
                    com.example.starborn.domain.tutorial.NovaProgressionTutorial.treeGuide(currentSession, enabled))
            )
        }
        if (!enabled) {
            tutorialManager.cancelAllTutorials()
            promptManager.discardMatching { it.id == com.example.starborn.domain.tutorial.NovaProgressionTutorial.FIRST_AP }
        } else {
            scheduleNovaBuildTutorial(currentSession)
        }
        viewModelScope.launch(dispatchers.io) {
            userSettingsStore.setTutorialsEnabled(enabled)
        }
    }

    private fun maybeShowMenuTutorial(tab: MenuTab) {
        if (!tutorialsEnabled) return
        if (tab == MenuTab.STATS && GearRules.isModSlotUnlocked("weapon_mod1", sessionStore.state.value.completedMilestones) &&
            !tutorialManager.hasCompleted("mod_slots_basics")) {
            tutorialManager.playScript("mod_slots_basics", allowDuplicates = false)
        }
        maybeShowInventoryTutorial(tab)
    }

    private fun maybeShowInventoryTutorial(tab: MenuTab) {
        if (!tutorialsEnabled) return
        if (tab != MenuTab.INVENTORY) return
        val session = sessionStore.state.value
        val receivedStarterSupplies =
            "ms_w1_mq01_jed_talked" in session.completedMilestones ||
                "w1_mq01" in session.completedQuests
        if (!receivedStarterSupplies) return
        if (tutorialManager.hasCompleted(BAG_TUTORIAL_ID)) {
            maybeShowGearTutorial()
            return
        }
        val scheduled = tutorialManager.playScript(
            scriptId = BAG_TUTORIAL_ID,
            allowDuplicates = false,
            fallbackContext = "Items"
        ) {
            tutorialManager.markCompleted(BAG_TUTORIAL_ID)
            maybeShowGearTutorial()
        }
        if (!scheduled) {
            tutorialManager.showOnce(
                entry = TutorialEntry(
                    key = BAG_TUTORIAL_ID,
                    context = "Items",
                    message = "Filter your pack by Food, Field, Craft, or Key Items. Tap any item to inspect it or use consumables between fights."
                ),
                allowDuplicates = false,
                onDismiss = {
                    tutorialManager.markCompleted(BAG_TUTORIAL_ID)
                    maybeShowGearTutorial()
                }
            )
        }
    }

    private fun maybeOfferOpeningEquipment(session: GameSessionState) {
        if (!tutorialsEnabled) return
        if (tutorialManager.hasCompleted(GEAR_TUTORIAL_ID) || tutorialManager.hasSeen(GEAR_TUTORIAL_ID)) return
        val newGearId = OpeningEquipmentGuide.firstUnequippedGearId(session, inventoryService::catalogItem) ?: return
        val promptState = promptManager.state.value
        val alreadyQueued = promptState.current?.id == GEAR_TUTORIAL_ID ||
            promptState.queue.any { it.id == GEAR_TUTORIAL_ID }
        if (alreadyQueued) return
        val itemName = inventoryService.itemDisplayName(newGearId)
        val destination = if (_uiState.value.settings.modernFieldMenu) "Party → Equipment" else "Inventory → Gear"
        promptManager.enqueue(
            com.example.starborn.domain.prompt.TutorialPrompt(
                entry = TutorialEntry(
                    key = GEAR_TUTORIAL_ID,
                    context = "Equipment",
                    message = OpeningEquipmentGuide.firstGearMessage(itemName, destination),
                    metadata = mapOf(
                        "title" to "Equipping Gear",
                        "action_label" to "Open Equipment",
                        "dismiss_label" to "Got it"
                    )
                ),
                onDismissCallback = {
                    sessionStore.markTutorialSeen(GEAR_TUTORIAL_ID)
                    sessionStore.markTutorialCompleted(GEAR_TUTORIAL_ID)
                },
                primaryAction = {
                    sessionStore.markTutorialSeen(GEAR_TUTORIAL_ID)
                    sessionStore.markTutorialCompleted(GEAR_TUTORIAL_ID)
                    promptManager.dismissCurrent(GEAR_TUTORIAL_ID)
                    openMenuOverlay(if (_uiState.value.settings.modernFieldMenu) MenuTab.STATS else MenuTab.INVENTORY, showTutorial = false)
                },
                afterRewards = true
            )
        )
    }

    private fun completeOpeningEquipmentTutorial() {
        if (!tutorialManager.hasCompleted(GEAR_TUTORIAL_ID)) {
            tutorialManager.completeAndDismiss(GEAR_TUTORIAL_ID)
            promptManager.discardMatching { it.id == OpeningEquipmentGuide.OFFER || it.id == GEAR_TUTORIAL_ID }
        }
    }

    private fun maybeShowGearTutorial() {
        maybeOfferOpeningEquipment(sessionStore.state.value)
    }

    fun setVignetteEnabled(enabled: Boolean) {
        if (isVignetteEnabled == enabled) return
        isVignetteEnabled = enabled
        _uiState.update { state ->
            state.copy(settings = state.settings.copy(vignetteEnabled = enabled))
        }
        viewModelScope.launch(dispatchers.io) {
            userSettingsStore.setVignetteEnabled(enabled)
        }
    }

    fun setHighContrastMode(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(settings = state.settings.copy(highContrastMode = enabled))
        }
        viewModelScope.launch(dispatchers.io) {
            userSettingsStore.setHighContrastMode(enabled)
        }
    }

    fun setModernFieldMenu(enabled: Boolean) {
        _uiState.update { it.copy(settings = it.settings.copy(modernFieldMenu = enabled)) }
        viewModelScope.launch(dispatchers.io) { userSettingsStore.setModernFieldMenu(enabled) }
    }

    fun setLargeTouchTargets(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(settings = state.settings.copy(largeTouchTargets = enabled))
        }
        viewModelScope.launch(dispatchers.io) {
            userSettingsStore.setLargeTouchTargets(enabled)
        }
    }

    fun setOneHandedTargeting(enabled: Boolean) {
        _uiState.update { it.copy(settings = it.settings.copy(oneHandedTargeting = enabled)) }
        viewModelScope.launch(dispatchers.io) { userSettingsStore.setOneHandedTargeting(enabled) }
    }

    fun setScreenshakeDisabled(disabled: Boolean) {
        _uiState.update { state ->
            state.copy(settings = state.settings.copy(disableScreenshake = disabled))
        }
        viewModelScope.launch(dispatchers.io) {
            userSettingsStore.setScreenshakeDisabled(disabled)
        }
    }

    fun setFlashesDisabled(disabled: Boolean) {
        _uiState.update { state ->
            state.copy(settings = state.settings.copy(disableFlashes = disabled))
        }
        viewModelScope.launch(dispatchers.io) {
            userSettingsStore.setFlashesDisabled(disabled)
        }
    }

    fun setHapticsDisabled(disabled: Boolean) {
        _uiState.update { state ->
            state.copy(settings = state.settings.copy(disableHaptics = disabled))
        }
        viewModelScope.launch(dispatchers.io) {
            userSettingsStore.setHapticsDisabled(disabled)
        }
    }

    private fun startEnemyMovementTicker() {
        if (enemyMovementJob != null) return
        enemyMovementJob = viewModelScope.launch(dispatchers.main) {
            var last = monotonicTimeMs()
            while (true) {
                delay(250L)
                val now = monotonicTimeMs()
                val delta = (now - last).coerceIn(0L, 1_000L)
                last = now
                val session = sessionStore.state.value
                if (!explorationVisible || explorationInteractionBlocked || _uiState.value.isLoading ||
                    session.pendingBattleJson.isNotBlank()) continue
                val manager = enemyMovementManager ?: continue
                val currentRoom = _uiState.value.currentRoom
                val tick = manager.tick(
                    deltaMs = delta,
                    currentRoomId = currentRoom?.id,
                    session = session,
                    currentRoomDark = currentRoom?.let(::isRoomDark) == true
                )
                sessionStore.setEnemyPartyStates(tick.states)
                val event = tick.events.lastOrNull()
                if (event != null) movementNoticeExpiresAtMs = now + 3_500L
                _uiState.update { current ->
                    current.copy(
                        enemyAggression = tick.aggression,
                        enemyMovementNotice = event?.message
                            ?: current.enemyMovementNotice.takeIf { now < movementNoticeExpiresAtMs },
                        nearbyThreatDirection = nearbyThreatDirection(current.currentRoom?.id.orEmpty())
                    )
                }
                refreshMovementPresence(tick.events)
                val partyId = tick.autoEngagePartyId
                if (partyId != null && !movementCombatRequested) {
                    movementCombatRequested = true
                    engageMovingParty(partyId)
                }
            }
        }
    }

    private fun monotonicTimeMs(): Long = System.nanoTime() / 1_000_000L

    private fun reconcileMovementAfterRoomChange(roomId: String) {
        movementCombatRequested = false
        val manager = enemyMovementManager ?: return
        val roomIsDark = roomsById[roomId]?.let(::isRoomDark) == true
        val tick = manager.onPlayerRoomChanged(roomId, sessionStore.state.value, currentRoomDark = roomIsDark)
        sessionStore.setEnemyPartyStates(tick.states)
        _uiState.update {
            it.copy(
                enemyAggression = tick.aggression,
                enemyMovementNotice = null,
                nearbyThreatDirection = nearbyThreatDirection(roomId)
            )
        }
        val room = roomsById[roomId]
        val staticVisuals = room?.let(::visibleStaticEnemyParties).orEmpty().mapIndexed { index, members ->
            VisualEnemyParty(id = "static_$index", enemies = members)
        }
        val movingVisuals = manager.partiesInRoom(roomId, sessionStore.state.value).map { party ->
            VisualEnemyParty(
                id = "moving_${party.id}",
                enemies = party.enemies,
                isAggressive = party.aggression.equals("aggressive", ignoreCase = true)
            )
        }
        val displayRoom = room?.let { roomWithMovement(it) }
        _uiState.update {
            it.copy(
                visualEnemyParties = staticVisuals + movingVisuals,
                enemyIcons = buildEnemyIconMap(displayRoom),
                enemyTiers = buildEnemyTierMap(displayRoom)
            )
        }
        refreshMovementPresence()
    }

    private fun persistEnemyMovementState() {
        enemyMovementManager?.stateSnapshot()?.let(sessionStore::setEnemyPartyStates)
    }

    private fun roomWithMovement(room: Room): Room {
        val moving = enemyMovementManager
            ?.partiesInRoom(room.id, sessionStore.state.value)
            .orEmpty()
            .map { it.enemies }
        val combined = visibleStaticEnemyParties(room) + moving
        return room.copy(enemyParties = combined, enemies = combined.flatten())
    }

    private fun visibleStaticEnemyParties(room: Room): List<List<String>> {
        val parties = roomEnemyParties(room)
        if (room.id == "source_center") {
            val state = sessionStore.state.value
            val tasks = state.questTasksCompleted["w6_mq30"].orEmpty()
            val events = state.completedEvents
            if ("w6_mq30" in state.completedQuests || "defeat_god_form" in tasks ||
                "w6_mq30_defeat_god" in events || "w6_mq30_defeat_god_legacy" in events ||
                state.roomStates["source_center_node_scale_03"]?.get("encounter_cleared:ascended_god") == true) return emptyList()
            val soloistDefeated = "defeat_vale" in tasks || "w6_mq30_defeat_vale" in events ||
                state.roomStates[room.id]?.get("encounter_cleared:ascended_vale") == true
            return parties.filter { (if (soloistDefeated) "ascended_god" else "ascended_vale") in it }
        }
        if (room.id != "spire_landing_pad_roof" || parties.none { "heavy_mech" in it }) return parties
        return parties.filterNot { "administrator_boss" in it }
    }

    private fun refreshMovementPresence(events: List<EnemyMovementEvent> = emptyList()) {
        val currentId = _uiState.value.currentRoom?.id ?: return
        val baseRoom = roomsById[currentId] ?: return
        val displayRoom = roomWithMovement(baseRoom)
        val session = sessionStore.state.value
        val manager = enemyMovementManager
        val movementStates = manager?.stateSnapshot().orEmpty()

        _uiState.update { current ->
            val staticVisuals = visibleStaticEnemyParties(baseRoom).mapIndexed { index, members ->
                VisualEnemyParty(id = "static_$index", enemies = members)
            }
            val activeMovingParties = manager?.partiesInRoom(currentId, session).orEmpty()
            val prevVisuals = current.visualEnemyParties

            val nextVisuals = mutableListOf<VisualEnemyParty>()
            nextVisuals.addAll(staticVisuals)

            val activeMovingIds = activeMovingParties.map { "moving_${it.id}" }.toSet()

            prevVisuals.forEach { prev ->
                if (prev.id.startsWith("static_")) return@forEach
                if (prev.id in activeMovingIds) {
                    val hasEnteringEvent = events.any { it.type == EnemyMovementEvent.Type.ENTERED && "moving_${it.partyId}" == prev.id }
                    if (hasEnteringEvent) {
                        nextVisuals.add(prev)
                    } else {
                        nextVisuals.add(prev.copy(enteringFrom = null))
                    }
                } else if (prev.leavingTo != null &&
                    movementStates[prev.id.removePrefix("moving_")]?.defeated != true) {
                    nextVisuals.add(prev)
                }
            }

            activeMovingParties.forEach { activeParty ->
                val partyId = "moving_${activeParty.id}"
                val alreadyExists = nextVisuals.any { it.id == partyId }
                if (!alreadyExists) {
                    val enterEvent = events.firstOrNull { it.type == EnemyMovementEvent.Type.ENTERED && it.partyId == activeParty.id }
                    val enteringFrom = if (enterEvent != null && enterEvent.fromRoomId != null) {
                        baseRoom.connections.entries.firstOrNull { it.value == enterEvent.fromRoomId }?.key
                    } else {
                        null
                    }
                    nextVisuals.add(
                        VisualEnemyParty(
                            id = partyId,
                            enemies = activeParty.enemies,
                            enteringFrom = enteringFrom,
                            isAggressive = activeParty.aggression.equals("aggressive", ignoreCase = true)
                        )
                    )
                }
            }

            prevVisuals.forEach { prev ->
                if (prev.id.startsWith("static_")) return@forEach
                if (prev.id !in activeMovingIds && prev.leavingTo == null) {
                    val activeId = prev.id.removePrefix("moving_")
                    val currentPartyState = movementStates[activeId]
                    if (currentPartyState?.defeated == true) return@forEach
                    val leaveEvent = events.firstOrNull { it.type == EnemyMovementEvent.Type.LEFT && it.partyId == activeId }
                    val leavingTo = if (leaveEvent != null) {
                        leaveEvent.direction
                    } else {
                        baseRoom.connections.entries.firstOrNull { it.value == currentPartyState?.roomId }?.key
                    } ?: return@forEach

                    val leavingParty = prev.copy(enteringFrom = null, leavingTo = leavingTo)
                    nextVisuals.add(leavingParty)

                    viewModelScope.launch(dispatchers.main) {
                        delay(1_000L)
                        _uiState.update { state ->
                            state.copy(
                                visualEnemyParties = state.visualEnemyParties.filterNot { it.id == prev.id }
                            )
                        }
                    }
                }
            }

            val finalVisuals = if (prevVisuals.isEmpty()) {
                val movingVisuals = activeMovingParties.map { party ->
                    VisualEnemyParty(
                        id = "moving_${party.id}",
                        enemies = party.enemies,
                        isAggressive = party.aggression.equals("aggressive", ignoreCase = true)
                    )
                }
                staticVisuals + movingVisuals
            } else {
                nextVisuals
            }

            current.copy(
                currentRoom = displayRoom,
                enemies = roomEnemyParties(displayRoom).flatten(),
                enemyTiers = buildEnemyTierMap(displayRoom),
                enemyIcons = buildEnemyIconMap(displayRoom, finalVisuals.map { it.enemies }),
                blockedDirections = computeBlockedDirections(displayRoom),
                directionIndicators = buildDirectionIndicators(displayRoom, current.nearbyThreatDirection),
                enemyAggression = current.enemyAggression?.takeIf { "moving_${it.partyId}" in activeMovingIds },
                enemyMovementNotice = current.enemyMovementNotice.takeUnless {
                    movementStates[current.enemyAggression?.partyId]?.defeated == true
                },
                visualEnemyParties = finalVisuals
            )
        }
        if (events.isNotEmpty()) {
            updateMinimap(baseRoom)
        }
    }

    private fun nearbyThreatDirection(roomId: String): String? {
        val room = roomsById[roomId] ?: return null
        val manager = enemyMovementManager ?: return null
        val session = sessionStore.state.value
        return room.connections.entries.firstOrNull { (_, destination) ->
            manager.partiesInRoom(destination, session).isNotEmpty()
        }?.key
    }

    private fun engageMovingParty(partyId: String) {
        val manager = enemyMovementManager ?: return
        val party = manager.party(partyId) ?: return
        val room = _uiState.value.currentRoom ?: return
        if (manager.partiesInRoom(room.id, sessionStore.state.value).none { it.id == partyId }) return
        preparePendingEncounter(room, party.enemies, party.id, isAmbush = true)
        emitEvent(ExplorationEvent.EnterCombat(party.enemies, isAmbush = true))
    }

    fun engageEnemy(enemyId: String) {
        if (sessionStore.state.value.pendingBattleJson.isNotBlank()) return
        // A click can arrive after the target dies or moves. Resolve against live room contents.
        val room = roomsById[_uiState.value.currentRoom?.id] ?: return
        val parties = roomEnemyParties(roomWithMovement(room))
        val normalizedEnemyId = enemyId.trim()
        if (room.id == "source_center" && normalizedEnemyId in setOf("ascended_vale", "ascended_god")) {
            if (parties.none { normalizedEnemyId in it }) return
            val state = sessionStore.state.value
            if (normalizedEnemyId == "ascended_vale" &&
                "confront_vale" !in state.questTasksCompleted["w6_mq30"].orEmpty() &&
                "w6_mq30_confront_vale" !in state.completedEvents) {
                postStatus("Speak to Vale before challenging the Soloist.")
                return
            }
        }
        if (room.id == "spire_landing_pad_roof" &&
            normalizedEnemyId.equals("administrator_boss", ignoreCase = true) &&
            parties.none { "administrator_boss" in it }) return
        val encounterIds = when {
            normalizedEnemyId.isBlank() -> parties.firstOrNull() ?: return
            else -> parties.firstOrNull { party ->
                party.firstOrNull()?.equals(normalizedEnemyId, ignoreCase = true) == true
            } ?: parties.firstOrNull { party ->
                party.any { member -> member.equals(normalizedEnemyId, ignoreCase = true) }
            } ?: return
        }
        val state = sessionStore.state.value
        if (room.id in setOf("launch_checkpoint", "launch_bay") && "w1_mq04" in state.activeQuests &&
            "ms_w1_mq04_complete" !in state.completedMilestones) {
            postStatus("Go back to the Cargo Lift and talk to Jed at the bypass.")
            return
        }
        if (room.id == "launch_bay" && "the_iron_warden" in encounterIds) {
            if ("ms_w1_warden_defeated" in state.completedMilestones ||
                parties.none { "the_iron_warden" in it }) return
            if ("w1_mq05" in state.activeQuests &&
                "survive_warden_intro" !in state.questTasksCompleted["w1_mq05"].orEmpty()) {
                startImmediateDialogue("The Warden")
                return
            }
        }
        val matchedParty = enemyMovementManager?.partiesInRoom(room.id, state)
            ?.firstOrNull { partiesMatch(it.enemies, encounterIds) }
        val isPreemptive = matchedParty != null &&
            matchedParty.aggression.equals("aggressive", ignoreCase = true) &&
            _uiState.value.enemyAggression?.partyId == matchedParty.id
        preparePendingEncounter(room, encounterIds, matchedParty?.id, isPreemptive = isPreemptive)
        emitEvent(ExplorationEvent.EnterCombat(encounterIds))
    }

    private fun preparePendingEncounter(
        room: Room,
        encounterIds: List<String>,
        sourcePartyId: String? = null,
        isAmbush: Boolean = false,
        isPreemptive: Boolean = false
    ) {
        val descriptor = buildEncounterDescriptor(room, encounterIds, sourcePartyId, isAmbush, isPreemptive)
        setRecoverableEncounter(descriptor)
    }

    private fun setRecoverableEncounter(descriptor: EncounterDescriptor) {
        sessionStore.armBattle(battleDescriptorAdapter.toJson(descriptor))
        encounterCoordinator.setPendingEncounter(descriptor)
    }

    private val battleDescriptorAdapter by lazy {
        com.example.starborn.core.MoshiProvider.instance.adapter(EncounterDescriptor::class.java)
    }

    private fun buildEncounterDescriptor(
        room: Room,
        encounterIds: List<String>,
        sourcePartyId: String? = null,
        isAmbush: Boolean = false,
        isPreemptive: Boolean = false
    ): EncounterDescriptor {
        return room.encounterDescriptor(encounterIds, sessionStore.state.value, sourcePartyId,
            sourcePartyId?.let { enemyMovementManager?.party(it) }, isAmbush, isPreemptive)
    }

    private fun handleRoomEntryTutorials(room: Room) {
        if (!tutorialsEnabled) return
        tutorialManager.markRoomVisited(room.id)
    }

    private fun onRoomStateChanged(roomId: String, stateKey: String, value: Boolean) {
        val currentRoom = _uiState.value.currentRoom
        if (currentRoom?.id.equals(roomId, ignoreCase = true)) {
            val resolvedRoom = roomsById[roomId] ?: currentRoom ?: return
            if (stateKey.equals("light_on", ignoreCase = true) && value) {
                darkRoomEntryDirection.remove(roomId)
                if (!visitedRooms.contains(roomId)) {
                    markVisited(roomId)
                    markDiscovered(resolvedRoom)
                }
                playRoomAudio(sessionStore.state.value.hubId, roomId)
            }
            if (stateKey.equals("dark", ignoreCase = true)) {
                if (!value) {
                    darkRoomEntryDirection.remove(roomId)
                    if (!visitedRooms.contains(roomId)) {
                        markVisited(roomId)
                        markDiscovered(resolvedRoom)
                    }
                } else {
                    darkRoomEntryDirection.putIfAbsent(roomId, "")
                }
            }
            updateMinimap(resolvedRoom)
            val updatedActions = parseActions(resolvedRoom)
            _uiState.update { state ->
                state.copy(
                    actions = updatedActions,
                    actionHints = buildActionHints(resolvedRoom, updatedActions),
                    availableConnections = visibleConnections(resolvedRoom),
                    blockedDirections = computeBlockedDirections(resolvedRoom),
                    directionIndicators = buildDirectionIndicators(resolvedRoom),
                    canReturnToHub = canReturnToHub(resolvedRoom)
                )
            }
        }
        maybeAnnounceStellariumBreakers(roomId, stateKey, value)
    }

    private fun maybeAnnounceStellariumBreakers(roomId: String, stateKey: String, value: Boolean) {
        if (!stateKey.equals(STELLARIUM_BREAKER_STATE_KEY, ignoreCase = true) || !value) return
        val isWest = roomId.equals(STELLARIUM_BREAKER_W_ROOM_ID, ignoreCase = true)
        val isEast = roomId.equals(STELLARIUM_BREAKER_E_ROOM_ID, ignoreCase = true)
        if (!isWest && !isEast) return

        val otherRoomId = if (isWest) STELLARIUM_BREAKER_E_ROOM_ID else STELLARIUM_BREAKER_W_ROOM_ID
        val otherOn = roomStateValue(otherRoomId, STELLARIUM_BREAKER_STATE_KEY) == true
        val title = "Breaker Lever"

        if (otherOn) {
            val alreadyShown = roomStateValue(STELLARIUM_SWITCHBACK_HUB_ROOM_ID, STELLARIUM_BREAKER_ALERT_STATE_KEY) == true
            if (alreadyShown) return
            setRoomStateValue(
                roomIdOrNull = STELLARIUM_SWITCHBACK_HUB_ROOM_ID,
                stateKey = STELLARIUM_BREAKER_ALERT_STATE_KEY,
                value = true,
                notify = false
            )
            enqueueEventAnnouncement(title, STELLARIUM_BREAKER_SECOND_MESSAGE)
        } else {
            enqueueEventAnnouncement(title, STELLARIUM_BREAKER_FIRST_MESSAGE)
        }
    }

    private fun roomStateValue(roomId: String, stateKey: String): Boolean? {
        val local = roomStates[roomId]?.get(stateKey)
        if (local != null) return local
        val room = roomsById[roomId] ?: return null
        return booleanValueOf(room.state[stateKey])
    }

    private fun currentEnemies(): List<String> = _uiState.value.currentRoom?.let { roomEnemyParties(it).flatten() }.orEmpty()

    private fun enemySpritePath(enemy: Enemy): String {
        return enemy.sprite.firstOrNull()?.takeIf { it.isNotBlank() }
            ?: enemy.portrait?.takeIf { it.isNotBlank() }
            ?: "images/enemies/${enemy.id}_combat.png"
    }

    private fun buildEnemyTierMap(room: Room?): Map<String, String> {
        if (room == null) return emptyMap()
        return roomEnemyParties(room)
            .flatten()
            .distinct()
            .associateWith { enemyId -> enemyTierById[enemyId] ?: "common" }
    }

    private fun buildEnemyIconMap(
        room: Room?,
        extraParties: List<List<String>> = emptyList()
    ): Map<String, EnemyIconUi> {
        if (room == null) return emptyMap()
        val parties = roomEnemyParties(room) + extraParties
        if (parties.isEmpty()) return emptyMap()
        val result = mutableMapOf<String, EnemyIconUi>()
        parties.forEach { party ->
            val partyIds = party.mapNotNull { id -> id.trim().takeIf { trimmed -> trimmed.isNotBlank() } }
            val leaderId = partyIds.firstOrNull().orEmpty()
            if (leaderId.isBlank()) return@forEach
            val leaderEnemy = enemyById[leaderId]?.forEncounterRoom(room.id)
            if (partyIds.size == 1 && leaderEnemy?.authored?.linkedActions?.isNotEmpty() == true &&
                !leaderEnemy.portrait.isNullOrBlank()) {
                result[leaderId] = EnemyIconUi(spritePath = leaderEnemy.portrait, displayName = leaderEnemy.name)
                return@forEach
            }
            val leaderSprite = leaderEnemy?.let { enemySpritePath(it) }
                ?: "images/enemies/${leaderId}_combat.png"
            val partyEnemies = partyIds.mapNotNull { enemyById[it] }
            val compositeGroup = partyEnemies.mapNotNull { enemy ->
                enemy.composite?.group?.takeIf { it.isNotBlank() }
            }.distinct()
            if (partyEnemies.size == partyIds.size && compositeGroup.size == 1) {
                val group = compositeGroup.first()
                val groupSource = partyEnemies.firstOrNull { enemy ->
                    enemy.composite?.role?.equals("core", ignoreCase = true) == true
                } ?: partyEnemies.firstOrNull { enemy ->
                    enemy.composite?.group == group
                }
                val groupOffsetX = groupSource?.composite?.groupOffsetX ?: 0f
                val groupOffsetY = groupSource?.composite?.groupOffsetY ?: 0f
                val parts = partyEnemies.mapNotNull { enemy ->
                    val composite = enemy.composite ?: return@mapNotNull null
                    if (composite.group != group) return@mapNotNull null
                    EnemyCompositePartUi(
                        spritePath = enemySpritePath(enemy),
                        offsetX = composite.offsetX,
                        offsetY = composite.offsetY,
                        widthScale = composite.widthScale,
                        heightScale = composite.heightScale,
                        z = composite.z
                    )
                }
                if (parts.size == partyEnemies.size && parts.isNotEmpty()) {
                    result[leaderId] = EnemyIconUi(
                        spritePath = leaderSprite,
                        displayName = groupSource?.name ?: leaderEnemy?.name,
                        composite = EnemyCompositeIconUi(
                            groupOffsetX = groupOffsetX,
                            groupOffsetY = groupOffsetY,
                            parts = parts.sortedBy { it.z }
                        )
                    )
                    return@forEach
                }
            }
            partyIds.forEach { memberId ->
                if (memberId !in result) {
                    val memberEnemy = enemyById[memberId]?.forEncounterRoom(room.id)
                    val memberSprite = memberEnemy?.let { enemySpritePath(it) }
                        ?: "images/enemies/${memberId}_combat.png"
                    result[memberId] = EnemyIconUi(
                        spritePath = memberSprite,
                        displayName = memberEnemy?.name
                    )
                }
            }
        }
        return result
    }

    fun itemDisplayName(itemId: String): String = inventoryService.itemDisplayName(itemId)

    fun roomItemDetailLabel(itemId: String): String? {
        val item = inventoryService.catalogItem(itemId) ?: inventoryService.itemDetail(itemId) ?: return null
        val equipment = item.equipment
        if (equipment != null) {
            val slot = equipment.slot.replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
            }
            val stat = when {
                equipment.damageMin != null && equipment.damageMax != null -> "DMG ${equipment.damageMin}-${equipment.damageMax}"
                equipment.defense != null -> "DEF ${equipment.defense}"
                equipment.hpBonus != null -> "HP +${equipment.hpBonus}"
                equipment.accuracy != null -> "ACC +${formatCompactNumber(requireNotNull(equipment.accuracy))}"
                equipment.critRate != null -> "CRIT +${formatCompactNumber(requireNotNull(equipment.critRate))}"
                else -> null
            }
            return listOfNotNull(slot, stat).joinToString(" | ")
        }
        return item.type
            .takeIf { it.isNotBlank() }
            ?.replace('_', ' ')
            ?.replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString() }
    }

    private fun formatCompactNumber(value: Double): String {
        val rounded = value.toInt()
        return if (value == rounded.toDouble()) rounded.toString() else String.format(Locale.getDefault(), "%.1f", value)
    }
    fun roomItemIsEquipment(itemId: String): Boolean {
        val item = inventoryService.catalogItem(itemId) ?: inventoryService.itemDetail(itemId) ?: return false
        return item.equipment != null
    }

    fun weaponItem(itemId: String): Item? = inventoryService.itemDetail(itemId)

    fun armorItem(itemId: String): Item? = inventoryService.itemDetail(itemId)

    fun isPreparedMeal(itemId: String): Boolean = craftingService.isPreparedMeal(itemId)

    fun useInventoryItem(itemId: String, targetId: String? = null, replaceMeal: Boolean = false) {
        viewModelScope.launch(dispatchers.main) {
            when (val outcome = itemUseController.useItem(itemId, targetId, replaceMeal)) {
                is ItemUseController.Result.Success -> {
                    playUiCue("confirm")
                    postStatus(outcome.message)
                    emitEvent(ExplorationEvent.ItemUsed(outcome.result, outcome.message))
                }
                is ItemUseController.Result.Failure -> {
                    playUiCue("error")
                    postStatus(outcome.message)
                }
            }
        }
    }

    fun equipInventoryItem(slotId: String, itemId: String?, characterId: String? = null) {
        val normalizedSlot = slotId.trim().lowercase(Locale.getDefault())
        if (normalizedSlot.isBlank() || normalizedSlot !in GearRules.equipSlots) return
        if (normalizedSlot == "armor") {
            if (characterId != null) {
                equipArmor(characterId, itemId)
            }
            return
        }
        if (itemId.isNullOrBlank()) {
            sessionStore.setEquippedItem(normalizedSlot, null, characterId)
            playUiCue("equip_item")
            postStatus("${normalizedSlot.replaceFirstChar { it.uppercase() }} unequipped.")
            telemetry.record("reward_equipped", mapOf("slot_id" to normalizedSlot, "item_id" to null, "character_id" to characterId))
            return
        }
        val entry = inventoryService.state.value.firstOrNull { it.item.id.equals(itemId, ignoreCase = true) } ?: return
        val normalizedType = entry.item.type.trim().lowercase(Locale.getDefault())
        val equipment = entry.item.equipment ?: run {
            val slotFromType = when {
                GearRules.equipSlots.contains(normalizedType) -> normalizedType
                GearRules.isWeaponType(normalizedType) -> "weapon"
                else -> null
            } ?: return
            Equipment(
                slot = slotFromType,
                weaponType = normalizedType.takeIf { GearRules.isWeaponType(it) }
            )
        }
        if (!GearRules.matchesSlot(equipment, normalizedSlot, characterId, entry.item.type)) {
            playUiCue("error")
            return
        }
        sessionStore.setEquippedItem(normalizedSlot, entry.item.id, characterId)
        completeOpeningEquipmentTutorial()
        playUiCue("equip_item")
        postStatus("Equipped ${entry.item.name}.")
        telemetry.record("reward_equipped", mapOf("slot_id" to normalizedSlot, "item_id" to entry.item.id, "character_id" to characterId))
    }

    fun requestEquipInventoryMod(slotId: String, itemId: String?, characterId: String?,
        source: com.example.starborn.domain.inventory.ModLocation? = null): com.example.starborn.domain.inventory.ModEquipResult {
        val owner = characterId ?: sessionStore.state.value.partyMembers.firstOrNull() ?: sessionStore.state.value.playerId
            ?: return com.example.starborn.domain.inventory.ModEquipResult.Rejected("Select a party member.")
        val item = itemId?.let(inventoryService::catalogItem)
        if (itemId != null && item == null) {
            playUiCue("error")
            return com.example.starborn.domain.inventory.ModEquipResult.Rejected("Unknown mod.")
        }
        val result = sessionStore.tryEquipMod(com.example.starborn.domain.inventory.ModLocation(owner, slotId), item, source)
        when (result) {
            is com.example.starborn.domain.inventory.ModEquipResult.Rejected -> {
                playUiCue("error")
                postStatus(result.message)
            }
            com.example.starborn.domain.inventory.ModEquipResult.Success -> {
                if (itemId != null) completeOpeningEquipmentTutorial()
                playUiCue("equip_item")
                telemetry.record("reward_equipped",
                    mapOf("slot_id" to slotId, "item_id" to itemId, "character_id" to owner))
            }
            else -> Unit
        }
        return result
    }

    fun equipInventoryMod(slotId: String, itemId: String?, characterId: String? = null) {
        if (requestEquipInventoryMod(slotId, itemId, characterId) is com.example.starborn.domain.inventory.ModEquipResult.TransferRequired)
            postStatus("This copy is already equipped. Choose a copy to move.")
    }

    fun equipWeapon(characterId: String, weaponId: String?) {
        val normalizedCharacter = characterId.trim().lowercase(Locale.getDefault())
        if (normalizedCharacter.isBlank()) return
        if (weaponId.isNullOrBlank()) {
            sessionStore.setEquippedWeapon(normalizedCharacter, null)
            playUiCue("equip_item")
            postStatus("Weapon unequipped.")
            telemetry.record("reward_equipped", mapOf("slot_id" to "weapon", "item_id" to null, "character_id" to normalizedCharacter))
            return
        }
        val item = inventoryService.itemDetail(weaponId) ?: return
        val resolvedWeaponId = item.id
        if (!GearRules.matchesSlot(item.equipment, "weapon", normalizedCharacter, item.type)) {
            playUiCue("error")
            return
        }
        if (inventoryService.hasItem(resolvedWeaponId) &&
            (sessionStore.state.value.inventory[resolvedWeaponId] ?: 0) <= 0
        ) {
            sessionStore.setInventory(inventoryService.snapshot())
        }
        if (!sessionStore.setEquippedWeapon(normalizedCharacter, resolvedWeaponId)) {
            playUiCue("error")
            postStatus("No available copy of ${item.name}. Unequip it from another character to move it.")
            return
        }
        playUiCue("equip_item")
        postStatus("Equipped ${item.name}.")
        if (normalizedCharacter == "nova") completeOpeningEquipmentTutorial()
        telemetry.record("reward_equipped", mapOf("slot_id" to "weapon", "item_id" to resolvedWeaponId, "character_id" to normalizedCharacter))
    }

    fun equipArmor(characterId: String, armorId: String?) {
        val normalizedCharacter = characterId.trim().lowercase(Locale.getDefault())
        if (normalizedCharacter.isBlank()) return
        if (armorId.isNullOrBlank()) {
            sessionStore.setEquippedArmor(normalizedCharacter, null)
            playUiCue("equip_item")
            postStatus("Armor unequipped.")
            telemetry.record("reward_equipped", mapOf("slot_id" to "armor", "item_id" to null, "character_id" to normalizedCharacter))
            return
        }
        val item = inventoryService.itemDetail(armorId) ?: return
        val resolvedArmorId = item.id
        if (!GearRules.matchesSlot(item.equipment, "armor", normalizedCharacter, item.type)) {
            playUiCue("error")
            return
        }
        if (inventoryService.hasItem(resolvedArmorId) &&
            (sessionStore.state.value.inventory[resolvedArmorId] ?: 0) <= 0
        ) {
            sessionStore.setInventory(inventoryService.snapshot())
        }
        if (!sessionStore.setEquippedArmor(normalizedCharacter, resolvedArmorId)) {
            playUiCue("error")
            postStatus("No available copy of ${item.name}. Unequip it from another character to move it.")
            return
        }
        playUiCue("equip_item")
        postStatus("Equipped ${item.name}.")
        if (normalizedCharacter == "nova") completeOpeningEquipmentTutorial()
        telemetry.record("reward_equipped", mapOf("slot_id" to "armor", "item_id" to resolvedArmorId, "character_id" to normalizedCharacter))
    }

    fun onTinkeringClosed() {
        triggerPlayerAction("tinkering_screen_closed")
    }

    fun onTinkeringCrafted(itemId: String?) {
        val normalized = itemId?.trim()
        if (normalized.isNullOrEmpty()) return
        telemetry.record(
            "craft_completed",
            mapOf(
                "item_id" to normalized,
                "room_id" to _uiState.value.currentRoom?.id
            )
        )
        if (normalized.equals("functional_cryo_inductor", ignoreCase = true)) {
            closeFieldMenu()
        }
        val hadCryoVent = "nova_cryo_vent" in sessionStore.state.value.unlockedSkills
        triggerPlayerAction("tinkering_craft", normalized)
        if (!hadCryoVent && "nova_cryo_vent" in sessionStore.state.value.unlockedSkills) {
            postStatus("Cryo Vent unlocked. Apply Brittle, then hit with a physical attack for 50% more damage.")
        }
        arcadeService.completeRepairForCraftedItem(normalized)?.let { message ->
            postStatus(message)
            updateActionHints(_uiState.value.currentRoom)
        }
    }

    private fun enterEventEncounter(encounterId: String?, roomId: String?) {
        val currentRoom = _uiState.value.currentRoom ?: return
        val targetRoomId = roomId?.trim().takeUnless { it.isNullOrEmpty() } ?: currentRoom.id
        if (!targetRoomId.equals(currentRoom.id, ignoreCase = true)) return
        val rawEncounter = encounterId?.trim().orEmpty()
        val isAmbush = rawEncounter.startsWith("ambush:", ignoreCase = true)
        val cleanedEncounter = if (isAmbush) rawEncounter.substringAfter(":") else rawEncounter
        val authoredIds = cleanedEncounter
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() && enemyById.containsKey(it.lowercase(Locale.getDefault())) }
        val enemyIds = if (currentRoom.id == "foundry_crucible_arena") authoredIds else authoredIds.distinct()
        if (enemyIds.isEmpty()) return
        if (
            enemyIds == listOf("the_beast") &&
            "ms_debug_w2_anchor_flow" in sessionStore.state.value.completedMilestones
        ) {
            setRecoverableEncounter(
                EncounterDescriptor(
                    enemies = listOf(EncounterEnemyInstance(enemyId = "the_beast", hp = 12, vitality = 0))
                )
            )
        } else {
            preparePendingEncounter(currentRoom, enemyIds, isAmbush = isAmbush)
        }
        emitEvent(ExplorationEvent.EnterCombat(enemyIds, isAmbush = isAmbush))
    }

    fun openTinkeringShortcut() {
        openMenuOverlay(MenuTab.FIELD_KIT)
    }

    fun collectGroundItem(itemId: String) {
        val roomId = _uiState.value.currentRoom?.id ?: return
        val items = roomGroundItems[roomId] ?: return
        val quantity = items[itemId] ?: return
        playUiCue("item_pickup")
        inventoryService.addItem(itemId, quantity)
        sessionStore.setInventory(inventoryService.snapshot())
        val displayName = inventoryService.itemDisplayName(itemId)
        items.remove(itemId)
        if (items.isEmpty()) {
            roomGroundItems.remove(roomId)
        }
        sessionStore.setRoomGroundItems(roomId, items.toMap())
        _uiState.update {
            it.copy(groundItems = getGroundItemsSnapshot(roomId))
        }
        emitEvent(ExplorationEvent.ItemGranted(displayName, quantity))
        promptManager.enqueue(itemGrantedPrompt(itemId, quantity))
    }

    fun collectAllGroundItems() {
        val roomId = _uiState.value.currentRoom?.id ?: return
        val items = roomGroundItems[roomId] ?: return
        if (items.isEmpty()) return
        playUiCue("item_pickup")
        val collectedItems = mutableListOf<String>()
        items.entries.toList().forEach { (itemId, quantity) ->
            inventoryService.addItem(itemId, quantity)
            val displayName = inventoryService.itemDisplayName(itemId)
            collectedItems += if (quantity > 1) "$quantity x $displayName" else displayName
            emitEvent(ExplorationEvent.ItemGranted(displayName, quantity))
        }
        if (collectedItems.isNotEmpty()) {
            sessionStore.setInventory(inventoryService.snapshot())
        }
        items.clear()
        roomGroundItems.remove(roomId)
        sessionStore.setRoomGroundItems(roomId, emptyMap())
        _uiState.update {
            it.copy(groundItems = emptyMap())
        }
        if (collectedItems.isNotEmpty()) {
            promptManager.enqueue(ItemBatchGrantedPrompt(collectedItems.joinToString(", ")))
        }
    }

    private fun restoreRoomStates(savedStates: Map<String, Map<String, Boolean>>) {
        roomStates.clear()
        if (savedStates.isEmpty()) return
        savedStates.forEach { (roomId, states) ->
            val normalizedRoomId = roomId.trim()
            if (normalizedRoomId.isBlank() || states.isEmpty()) return@forEach
            if (!roomsById.containsKey(normalizedRoomId)) return@forEach
            val filteredStates = states.filterKeys { it.isNotBlank() }
            if (filteredStates.isNotEmpty()) {
                roomStates[normalizedRoomId] = filteredStates.toMutableMap()
            }
        }
    }

    private fun initializeRoomStates(rooms: List<Room>) {
        rooms.forEach { room ->
            val stateSnapshot = roomStates.getOrPut(room.id) { mutableMapOf() }
            room.state.forEach { (key, value) ->
                if (key.isNotBlank()) {
                    booleanValueOf(value)?.let { stateSnapshot.putIfAbsent(key, it) }
                }
            }
            room.dark?.let { stateSnapshot.putIfAbsent("dark", it) }
        }
    }

    private fun applyRoomStatesToRooms() {
        if (roomStates.isEmpty()) return
        val updated = roomsById.toMutableMap()
        roomStates.forEach { (roomId, states) ->
            val room = updated[roomId] ?: return@forEach
            if (states.isEmpty()) {
                updated[roomId] = applyEncounterClearedStates(room, states)
                return@forEach
            }
            val mergedState = room.state.toMutableMap()
            states.forEach { (key, value) ->
                if (key.isNotBlank()) {
                    mergedState[key] = value
                }
            }
            val stateMergedRoom = if (mergedState != room.state) {
                room.copy(state = mergedState)
            } else {
                room
            }
            val encounterFilteredRoom = applyEncounterClearedStates(stateMergedRoom, states)
            if (encounterFilteredRoom != room) {
                updated[roomId] = encounterFilteredRoom
            }
        }
        roomsById = updated
    }

    private fun initializeGroundItems(rooms: List<Room>) {
        roomGroundItems.clear()
        val saved = sessionStore.state.value.roomGroundItems
        rooms.forEach { room ->
            val items = saved[room.id] ?: room.items.filter { it.isNotBlank() }.groupingBy { it }.eachCount()
            if (room.id in saved || items.isNotEmpty()) roomGroundItems[room.id] = items.toMutableMap()
        }
    }

    /** A load replaces caches; it must not union future progress into an earlier save. */
    private fun synchronizeRestoredWorld(state: GameSessionState) {
        observedRestorationVersion = sessionStore.restorationVersion
        pendingScriptedTravel = null
        revealedScriptedTravelId = null
        arrivalDialogueNpcs.clear()
        roomsById = authoredRoomsById
        restoreRoomStates(state.roomStates)
        initializeRoomStates(authoredRoomsById.values.toList())
        sanitizeDarkStates()
        applyRoomStatesToRooms()
        unlockedExitKeys.clear(); unlockedExitKeys.addAll(state.unlockedExits)
        pendingUnlockedExitKeys.clear(); pendingUnlockedExitKeys.addAll(state.unlockedExits)
        unlockedAreaIds.clear(); unlockedAreaIds.addAll(state.unlockedAreas)
        pendingUnlockedAreas.clear(); pendingUnlockedAreas.addAll(state.unlockedAreas)
        initializeGroundItems(authoredRoomsById.values.toList())
        unlockedDirections.clear()
        initializeUnlockedDirections(authoredRoomsById.values.toList())
        visitedRooms.clear(); discoveredRooms.clear(); darkRoomEntryDirection.clear()
        state.roomStates.forEach { (id, flags) ->
            if (flags["visited"] == true) visitedRooms.add(id)
            if (flags["discovered"] == true) discoveredRooms.add(id)
        }
        roomsByEnvironment = roomsById.values.groupBy { environmentKey(it.env) }
        roomsByNodeId = areaNodes.mapValues { (_, node) -> node.rooms.mapNotNull { roomsById[it] } }
        enemyMovementManager?.restore(state.enemyPartyStates, state)
        movementCombatRequested = false
        val aggression = enemyMovementManager?.onPlayerRoomChanged(state.roomId, state)?.aggression
        activeDialogueSession = null; activeDialogueNpcName = null
        pendingDialogueNpcs.clear(); eventAnnouncementQueue.clear(); narrationQueue.clear()
        promptManager.discardMatching { true }
        promptManager.setToastsSuspended(false)
        promptManager.setPresentationBlocked("narration", false)
        // Keep a changed location detectable by the normal session observer, which warps it once.
        val room = _uiState.value.currentRoom?.id?.let { roomsById[it] }
        _uiState.update { current -> current.copy(
            currentRoom = room, roomState = room?.id?.let { roomStates[it]?.toMap() }.orEmpty(),
            roomTransition = null, areaEntry = null,
            enemyAggression = aggression, enemyMovementNotice = null,
            nearbyThreatDirection = state.roomId?.let(::nearbyThreatDirection),
            groundItems = getGroundItemsSnapshot(room?.id), activeDialogue = null, dialogueChoices = emptyList(),
            roomObjectOffer = null, narrationPrompt = null, eventAnnouncement = null,
            tuningPuzzle = null, togglePrompt = null, blockedPrompt = null, shopGreeting = null,
            completedMilestones = state.completedMilestones,
            astraBerthRoomId = state.astraReturnRoomId,
            completedEvents = state.completedEvents,
            actions = room?.let(::parseActions).orEmpty(),
            availableConnections = room?.let(::visibleConnections).orEmpty(),
            blockedDirections = room?.let(::computeBlockedDirections).orEmpty(),
            directionIndicators = room?.let(::buildDirectionIndicators).orEmpty()
        ) }
        updateMinimap(room)
        // Loading another save in the same room does not trigger a location warp.
        // Rebuild the enemy rail as well as the room model from that save's receipts.
        refreshMovementPresence()
    }

    private fun initializeUnlockedDirections(rooms: List<Room>) {
        rooms.forEach { room ->
            reevaluateBlockedDirections(room.id, silent = true)
        }
    }

    private fun getRoomStateSnapshot(roomId: String?): Map<String, Boolean> {
        val snapshot = roomStates[roomId]?.toMap().orEmpty()
        if (roomId != "astra_common_room") return snapshot
        val ship = sessionStore.state.value
        val waiting = eligibleAstraPairScenes(ship).any { !isAstraPairHeard(ship, it.id) }
        return snapshot + ("crew_at_table" to waiting)
    }

    private fun getGroundItemsSnapshot(roomId: String?): Map<String, Int> =
        roomId?.let { id -> roomGroundItems[id]?.filterValues { it > 0 }?.toMap() }.orEmpty()

    fun markAnsweringLampsSeen() {
        if (_uiState.value.currentRoom?.id == "launch_bay") {
            setRoomStateValue("launch_bay", "lamps_answered", true)
        }
    }

    fun onAnsweringLampStageAudio(stage: Int) {
        when (stage) {
            0 -> {
                answeringLampRevealActive = true
                emitAudioCommands(
                    audioRouter.commandsForLayerOverride(AudioCueType.MUSIC, stop = true, fadeMs = 260L) +
                        audioRouter.commandsForLayerOverride(AudioCueType.AMBIENT, stop = true, fadeMs = 260L)
                )
            }
            1 -> emitAudioCommands(
                listOf(
                    AudioCommand.Play(
                        type = AudioCueType.UI,
                        cueId = "sfx_w1_distant_lamp_click",
                        loop = false,
                        fadeMs = 0L,
                        gain = 0.72f,
                        pan = -0.36f
                    )
                )
            )
            2 -> emitAudioCommands(
                listOf(
                    AudioCommand.Play(
                        type = AudioCueType.UI,
                        cueId = "sfx_w1_distant_lamp_click",
                        loop = false,
                        fadeMs = 0L,
                        gain = 0.56f,
                        pitch = 0.93f,
                        pan = 0.34f
                    )
                )
            )
            3 -> if (answeringLampRevealActive) {
                answeringLampRevealActive = false
                if (_uiState.value.currentRoom?.id == "launch_bay") {
                    playRoomAudio(sessionStore.state.value.hubId, "launch_bay", musicFadeInMs = 1_200L)
                }
            }
        }
    }

    private fun setRoomStateValue(
        roomIdOrNull: String?,
        stateKey: String?,
        value: Boolean,
        notify: Boolean = true
    ): Boolean? {
        val stateKeySafe = stateKey?.takeUnless { it.isBlank() } ?: return null
        val roomId = roomIdOrNull ?: _uiState.value.currentRoom?.id ?: return null
        val changed = applyRoomStateValue(roomId, stateKeySafe, value)
        if (!changed) return value
        var darkStateChanged = false
        if (stateKeySafe.equals("light_on", ignoreCase = true)) {
            val targetDark = !value
            darkStateChanged = applyRoomStateValue(roomId, "dark", targetDark)
        }
        reevaluateBlockedDirections(roomId, silent = true)
        if (notify) {
            onRoomStateChanged(roomId, stateKeySafe, value)
            if (darkStateChanged) {
                onRoomStateChanged(roomId, "dark", !value)
            }
            emitStateStatusIfNeeded(stateKeySafe, value)
            updateActionHints(_uiState.value.currentRoom)
        }
        if (
            notify &&
            stateKeySafe.equals("power_on", ignoreCase = true) &&
            roomId.equals(STELLARIUM_GENERATOR_ROOM_ID, ignoreCase = true)
        ) {
            updateMineLighting(powerOn = value)
        }
        return value
    }

    private fun applyRoomStateValue(
        roomId: String,
        stateKey: String,
        value: Boolean
    ): Boolean {
        if (stateKey.equals("dark", ignoreCase = true) || stateKey.equals("light_on", ignoreCase = true)) {
            if (!isDarkCapableRoom(roomId)) {
                return false
            }
        }
        val states = roomStates.getOrPut(roomId) { mutableMapOf() }
        if (states[stateKey] == value) return false
        states[stateKey] = value
        updateRoomModelState(roomId, stateKey, value)
        sessionStore.setRoomState(roomId, stateKey, value)
        return true
    }

    private fun isDarkCapableRoom(roomId: String?): Boolean =
        roomId != null && darkCapableRoomIds.contains(roomId)

    private fun sanitizeDarkStates() {
        val updated = roomsById.toMutableMap()
        roomsById.forEach { (roomId, room) ->
            if (!isDarkCapableRoom(roomId)) {
                val states = roomStates[roomId] ?: return@forEach
                var changed = false
                if (states.remove("dark") != null) changed = true
                if (states.remove("light_on") != null) changed = true
                if (changed) {
                    val newState = room.state.toMutableMap()
                    newState.remove("dark")
                    newState.remove("light_on")
                    updated[roomId] = room.copy(state = newState)
                }
            }
        }
        roomsById = updated
    }

    /** Rooms the Stellarium generator is wired to. See [generatorLitRoomIds]. */
    private fun stellariumGeneratorLitRoomIds(): Set<String> = generatorLitRoomIds(
        generatorRoomId = STELLARIUM_GENERATOR_ROOM_ID,
        nodeIdByRoomId = nodeIdByRoomId,
        darkCapableRoomIds = darkCapableRoomIds
    )

    private fun updateMineLighting(powerOn: Boolean) {
        val litRoomIds = stellariumGeneratorLitRoomIds()
        if (litRoomIds.isEmpty()) return
        val currentRoom = _uiState.value.currentRoom

        litRoomIds.forEach { roomId ->
            setRoomStateValue(roomId, "dark", !powerOn, notify = false)
            setRoomStateValue(roomId, "light_on", powerOn, notify = false)
        }

        if (currentRoom != null && litRoomIds.contains(currentRoom.id)) {
            updateActionHints(currentRoom)
        }
        _uiState.update {
            it.copy(mineGeneratorOnline = powerOn, generatorLitRooms = litRoomIds)
        }
    }

    private fun isMineGeneratorOnline(): Boolean =
        roomStates[STELLARIUM_GENERATOR_ROOM_ID]?.get("power_on") == true

    private fun canReturnToHub(room: Room?): Boolean {
        val roomId = room?.id ?: return false
        if (!entryRoomIds.contains(roomId) && roomId != "source_new_world_node_scale_final") return false
        if (roomId.equals(PIT_ENTRY_ROOM_ID, ignoreCase = true) && !hasJedSentNovaToWorkshop()) return false
        if (isWorld1LockdownActive() && roomId in WORLD1_LOCKDOWN_ENTRY_ROOMS) return false
        return true
    }

    private fun returnToHubBlockedMessage(room: Room?): String {
        val roomId = room?.id
        return when {
            nodeIdByRoomId[roomId] == AstraTravel.NODE_ID -> "Use the cargo ramp to disembark from the Astra."
            roomId.equals(PIT_ENTRY_ROOM_ID, ignoreCase = true) && !hasJedSentNovaToWorkshop() ->
                "Jed is waiting upstairs. Nova should check in before heading out."
            isWorld1LockdownActive() && roomId in WORLD1_LOCKDOWN_ENTRY_ROOMS ->
                "Colony lockdown is active. Every bulkhead behind Nova is sealed—push forward to the Pod Bay."
            else -> "You can only exit to the Overworld from the zone entrance."
        }
    }

    private fun hasJedSentNovaToWorkshop(): Boolean {
        val session = sessionStore.state.value
        return "ms_w1_mq01_jed_talked" in session.completedMilestones ||
            "w1_mq01" in session.completedQuests
    }

    private fun toggleRoomStateValue(
        roomIdOrNull: String?,
        stateKey: String?
    ): Boolean? {
        val stateKeySafe = stateKey?.takeUnless { it.isBlank() } ?: return null
        val roomId = roomIdOrNull ?: _uiState.value.currentRoom?.id ?: return null
        val states = roomStates.getOrPut(roomId) { mutableMapOf() }
        val newValue = !(states[stateKeySafe] ?: false)
        return setRoomStateValue(roomId, stateKeySafe, newValue)
    }

    private fun updateRoomModelState(roomId: String, stateKey: String, value: Boolean) {
        val room = roomsById[roomId] ?: return
        val updatedState = room.state.toMutableMap()
        updatedState[stateKey] = value
        var updatedRoom = room.copy(state = updatedState)
        if (isEncounterClearedStateKey(stateKey) && value) {
            defeatedEnemyIdsFromStateKey(stateKey)?.let { enemyIds ->
                updatedRoom = removeDefeatedEnemies(updatedRoom, enemyIds)
            }
        }
        roomsById = roomsById.toMutableMap().apply { put(roomId, updatedRoom) }
        if (_uiState.value.currentRoom?.id == roomId) {
            val snapshot = roomStates[roomId]?.toMap().orEmpty()
            val updatedActions = parseActions(updatedRoom)
            _uiState.update {
                it.copy(
                    currentRoom = updatedRoom,
                    roomState = snapshot,
                    actions = updatedActions,
                    actionHints = buildActionHints(updatedRoom, updatedActions),
                    availableConnections = visibleConnections(updatedRoom),
                    blockedDirections = computeBlockedDirections(updatedRoom),
                    directionIndicators = buildDirectionIndicators(updatedRoom),
                    canReturnToHub = canReturnToHub(updatedRoom)
                )
            }
            updateMinimap(updatedRoom)
        }
    }

    private fun booleanValueOf(value: Any?): Boolean? = when (value) {
        null -> null
        is Boolean -> value
        is Number -> value.toInt() != 0
        is String -> {
            val normalized = value.trim().lowercase(Locale.getDefault())
            when (normalized) {
                "true", "yes", "on", "enabled" -> true
                "false", "no", "off", "disabled" -> false
                else -> normalized.toIntOrNull()?.let { it != 0 }
            }
        }
        else -> null
    }

    private fun formatStateKey(stateKey: String): String =
        stateKey.replace('_', ' ').replaceFirstChar { char ->
            if (char.isLowerCase()) char.titlecase(Locale.getDefault()) else char.toString()
        }

    private fun formatMilestoneMessage(milestone: String): String {
        return milestoneMessages[milestone] ?: milestoneManager.messageFor(milestone)
    }

    private fun emitStateStatusIfNeeded(stateKey: String, value: Boolean) {
        val pending = pendingStateMessage
        if (pending != null) {
            pendingStateMessage = null
            suppressNextStateMessage = false
            postStatus(pending)
            return
        }
        if (suppressNextStateMessage) {
            suppressNextStateMessage = false
            return
        }
    }

    private fun markVisited(roomId: String) {
        visitedRooms.add(roomId)
        applyRoomStateValue(roomId, "visited", true)
    }

    private fun markDiscovered(room: Room) {
        if (isRoomDark(room)) return
        discoveredRooms.add(room.id)
        applyRoomStateValue(room.id, "discovered", true)
    }

    private fun updateUnlockedAreas(areas: Set<String>) {
        val removed = unlockedAreaIds - areas
        if (removed.isNotEmpty()) {
            unlockedAreaIds.removeAll(removed)
            pendingUnlockedAreas.removeAll(removed)
        }
        val newIds = areas - unlockedAreaIds
        if (newIds.isNotEmpty()) {
            unlockedAreaIds.addAll(newIds)
            markUnlockedAreas(newIds)
        }
        if (newIds.isNotEmpty() || removed.isNotEmpty()) {
            refreshDirectionIndicatorsForCurrentRoom()
        }
    }

    private fun markUnlockedAreas(areaIds: Collection<String>) {
        areaIds.forEach { areaId ->
            val room = roomsById[areaId]
            if (room != null) {
                markDiscovered(room)
                pendingUnlockedAreas.remove(areaId)
            } else {
                pendingUnlockedAreas.add(areaId)
            }
        }
    }

    private fun encounterClearedStateKey(enemyIds: List<String>): String =
        EnemyRespawnRules.encounterClearedStateKey(enemyIds)

    private fun isEncounterClearedStateKey(key: String): Boolean =
        EnemyRespawnRules.isEncounterClearedStateKey(key)

    private fun defeatedEnemyIdsFromStateKey(key: String): List<String>? =
        EnemyRespawnRules.defeatedEnemyIdsFromStateKey(key)

    private fun roomIdsForWorld(worldId: String): Set<String> {
        val worldHubIds = hubsById.values
            .filter { it.worldId.equals(worldId, ignoreCase = true) }
            .map { it.id }
            .toSet()
        if (worldHubIds.isEmpty()) return emptySet()
        return areaNodes.values
            .filter { it.hubId in worldHubIds }
            .flatMap { it.rooms }
            .toSet()
    }

    /**
     * Respawns defeated ambient static encounters and non-quest movement parties in [worldId]
     * when the crew rests or travels between worlds. Bosses, minibosses, story/event fights,
     * and rooms/parties marked `"respawn": false` remain permanently cleared.
     */
    private fun respawnDefeatedEnemiesForWorld(worldId: String?, excludeRoomId: String? = null): Int {
        val normalizedWorldId = worldId?.trim()?.takeIf(String::isNotBlank) ?: return 0
        if (normalizedWorldId.equals(AstraTravel.WORLD_ID, ignoreCase = true)) return 0
        val worldRoomIds = roomIdsForWorld(normalizedWorldId)
        if (worldRoomIds.isEmpty()) return 0

        var respawnedCount = 0
        val updatedRooms = roomsById.toMutableMap()
        var roomsMutated = false

        worldRoomIds.forEach { roomId ->
            if (roomId == excludeRoomId) return@forEach
            val authoredRoom = authoredRoomsById[roomId] ?: return@forEach
            val stateMap = roomStates[roomId] ?: return@forEach
            val clearedKeys = stateMap.entries
                .filter { (key, value) -> value && EnemyRespawnRules.isEncounterClearedStateKey(key) }
                .map { it.key }
            if (clearedKeys.isEmpty()) return@forEach

            val keysToRemove = mutableSetOf<String>()
            val everClearedKeys = mutableSetOf<String>()
            clearedKeys.forEach { key ->
                val enemyIds = EnemyRespawnRules.defeatedEnemyIdsFromStateKey(key) ?: return@forEach
                if (EnemyRespawnRules.isStaticEncounterRespawnable(
                        room = authoredRoom,
                        enemyIds = enemyIds,
                        enemiesById = enemyById,
                        events = eventsById.values
                    )
                ) {
                    keysToRemove += key
                    everClearedKeys += EnemyRespawnRules.encounterEverClearedStateKey(enemyIds)
                }
            }
            if (keysToRemove.isEmpty()) return@forEach

            everClearedKeys.forEach { everKey ->
                stateMap[everKey] = true
                sessionStore.setRoomState(roomId, everKey, true)
            }
            keysToRemove.forEach { stateMap.remove(it) }
            sessionStore.removeRoomStateKeys(roomId, keysToRemove)

            val currentRoomModel = updatedRooms[roomId] ?: authoredRoom
            val mergedState = currentRoomModel.state.toMutableMap().apply {
                keysToRemove.forEach { remove(it) }
                everClearedKeys.forEach { put(it, true) }
            }
            val restoredEnemiesRoom = currentRoomModel.copy(
                enemies = authoredRoom.enemies,
                enemyParties = authoredRoom.enemyParties,
                state = mergedState
            )
            updatedRooms[roomId] = applyEncounterClearedStates(restoredEnemiesRoom, stateMap.toMap())
            roomsMutated = true
            respawnedCount += keysToRemove.size
        }

        if (roomsMutated) {
            roomsById = updatedRooms
            roomsByEnvironment = roomsById.values.groupBy { environmentKey(it.env) }
            roomsByNodeId = areaNodes.mapValues { (_, node) -> node.rooms.mapNotNull { roomsById[it] } }
        }

        val respawnedParties = enemyMovementManager?.respawnDefeatedParties(
            session = sessionStore.state.value,
            allowedRooms = worldRoomIds,
            excludeRoomId = excludeRoomId
        ) { party ->
            EnemyRespawnRules.isMovementPartyRespawnable(party, enemyById, eventsById.values)
        }.orEmpty()

        if (respawnedParties.isNotEmpty()) {
            respawnedParties.forEach { party ->
                val everKey = EnemyRespawnRules.partyEverDefeatedStateKey(party.id)
                roomStates.getOrPut(party.startRoom) { mutableMapOf() }[everKey] = true
                sessionStore.setRoomState(party.startRoom, everKey, true)
            }
            persistEnemyMovementState()
            refreshMovementPresence()
            respawnedCount += respawnedParties.size
        }

        return respawnedCount
    }

    private fun applyEncounterClearedStates(room: Room, states: Map<String, Boolean>): Room {
        var updated = room
        // Repair saves made by the old desktop return path, which recorded the quest victory
        // but omitted the separate static-enemy cleanup callback.
        if (room.id == "workshop_yard" && (states["loader_cleared"] == true ||
                "w1_mq01_faulted_loader_victory" in sessionStore.state.value.completedEvents)) {
            updated = removeDefeatedEnemies(updated, listOf("faulted_loader"))
        }
        val session = sessionStore.state.value
        if (room.id == "launch_lift" && ("w1_mq04_gauntlet_victory" in session.completedEvents ||
                "clear_escape_gauntlet" in session.questTasksCompleted["w1_mq04"].orEmpty())) {
            updated = removeDefeatedEnemies(updated, listOf("acoustic_bulwark", "resonance_buoy"))
        }
        states.forEach { (key, value) ->
            if (!value) return@forEach
            val enemyIds = defeatedEnemyIdsFromStateKey(key) ?: return@forEach
            updated = removeDefeatedEnemies(updated, enemyIds)
        }
        return updated
    }

    private fun flushPendingUnlockedAreas() {
        if (pendingUnlockedAreas.isEmpty()) return
        val iterator = pendingUnlockedAreas.iterator()
        while (iterator.hasNext()) {
            val areaId = iterator.next()
            val room = roomsById[areaId]
            if (room != null) {
                markDiscovered(room)
                iterator.remove()
            }
        }
    }

    private fun updateUnlockedExits(exitKeys: Set<String>) {
        val removed = unlockedExitKeys - exitKeys
        if (removed.isNotEmpty()) {
            unlockedExitKeys.removeAll(removed)
            pendingUnlockedExitKeys.removeAll(removed)
        }
        val newKeys = exitKeys - unlockedExitKeys
        if (newKeys.isEmpty()) return
        val processedKeys = mutableSetOf<String>()
        newKeys.forEach { key ->
            val (roomId, direction) = parseExitKey(key) ?: return@forEach
            val room = roomsById[roomId]
            if (room == null) {
                pendingUnlockedExitKeys.add(key)
            } else {
                val block = room.blockedDirections?.get(direction.lowercase(Locale.getDefault()))
                unlockDirection(roomId, direction, block, silent = true)
                processedKeys.add(key)
            }
        }
        unlockedExitKeys.addAll(processedKeys)
    }

    private fun flushPendingUnlockedExits() {
        if (pendingUnlockedExitKeys.isEmpty()) return
        val iterator = pendingUnlockedExitKeys.iterator()
        while (iterator.hasNext()) {
            val key = iterator.next()
            val (roomId, direction) = parseExitKey(key) ?: continue
            val room = roomsById[roomId]
            if (room != null) {
                val block = room.blockedDirections?.get(direction.lowercase(Locale.getDefault()))
                unlockDirection(roomId, direction, block, silent = true)
                iterator.remove()
                unlockedExitKeys.add(key)
            }
        }
    }

    private fun parseExitKey(key: String): Pair<String, String>? {
        val parts = key.split(EXIT_KEY_SEPARATOR, limit = 2)
        if (parts.size != 2) return null
        val roomId = parts[0].takeIf { it.isNotBlank() } ?: return null
        val direction = parts[1].takeIf { it.isNotBlank() } ?: return null
        return roomId to direction
    }

    private fun registerPortrait(portraitPath: String?, vararg rawKeys: String?) {
        val sanitized = sanitizePortraitPath(portraitPath)
        val resolved = sanitized ?: DEFAULT_PORTRAIT
        rawKeys.filterNotNull()
            .map { it.normalizedKey() }
            .filter { it.isNotEmpty() }
            .forEach { key ->
                val existing = portraitBySpeaker[key]
                if (existing == null || sanitized != null) {
                    portraitBySpeaker[key] = resolved
                }
            }
    }

    private fun registerCharacterEmotes(characterId: String?, characterName: String?) {
        val normalizedId = characterId?.normalizedAssetKey()?.takeIf { it.isNotEmpty() } ?: return
        val emotes = standardCharacterEmotes.associateWith { emote ->
            "images/characters/emotes/${normalizedId}_${emote}.png"
        }
        registerEmotes(emotes, characterId, characterName)
    }

    private fun registerEmotes(emotes: Map<String, String>?, vararg rawKeys: String?) {
        if (emotes.isNullOrEmpty()) return
        val normalizedEmotes = emotes.mapNotNull { (key, value) ->
            val normalizedKey = key.trim().lowercase(Locale.getDefault())
            val sanitized = sanitizePortraitPath(value)
            if (normalizedKey.isNotEmpty() && sanitized != null) {
                normalizedKey to sanitized
            } else {
                null
            }
        }.toMap()
        if (normalizedEmotes.isEmpty()) return
        rawKeys.filterNotNull()
            .map { it.normalizedKey() }
            .filter { it.isNotEmpty() }
            .forEach { key ->
                emotesBySpeaker[key] = normalizedEmotes
            }
    }

    private fun buildNpcPortraitMap(npcs: List<com.example.starborn.domain.model.Npc>): Map<String, String> {
        val map = mutableMapOf<String, String>()
        npcs.forEach { npc ->
            val portrait = resolvePortraitKey(npc.name) ?: DEFAULT_PORTRAIT
            val keys = buildList<String?> {
                add(npc.name)
                add(npc.id)
                addAll(npc.aliases)
                add(npc.name.substringAfterLast(' ', missingDelimiterValue = npc.name))
                add(npc.name.substringBefore(' ', missingDelimiterValue = npc.name))
            }
            keys.mapNotNull { it?.trim()?.takeIf { value -> value.isNotEmpty() } }
                .map { it.normalizedKey() }
                .filter { it.isNotEmpty() }
                .forEach { key -> map[key] = portrait }
        }
        return map
    }

    private fun buildNpcPresenceNameMap(npcs: List<com.example.starborn.domain.model.Npc>): Map<String, String> {
        val map = mutableMapOf<String, String>()
        npcs.forEach { npc ->
            val label = npc.shortName?.trim()?.takeIf { it.isNotEmpty() }
                ?: npc.name.trim().takeIf { it.isNotEmpty() }
                ?: npc.id.orEmpty().trim()
            if (label.isBlank()) return@forEach
            val keys = buildList<String?> {
                add(npc.name)
                add(npc.id)
                addAll(npc.aliases)
                add(npc.name.substringAfterLast(' ', missingDelimiterValue = npc.name))
                add(npc.name.substringBefore(' ', missingDelimiterValue = npc.name))
            }
            keys.mapNotNull { it?.trim()?.takeIf { value -> value.isNotEmpty() } }
                .map { it.normalizedKey() }
                .filter { it.isNotEmpty() }
                .forEach { key -> map[key] = label }
        }
        return map
    }

    private fun resolvePortraitKey(speaker: String): String? {
        val normalized = speaker.normalizedKey()
        portraitBySpeaker[normalized]?.let { return it }
        val lastSegment = normalized.substringAfterLast(' ', normalized)
        portraitBySpeaker[lastSegment]?.let { return it }
        return DEFAULT_PORTRAIT
    }

    private fun resolveEmotePortrait(speaker: String, emote: String?): String? {
        val normalizedEmote = emote?.trim()?.lowercase(Locale.getDefault()) ?: return null
        if (normalizedEmote.isBlank()) return null
        val normalized = speaker.normalizedKey()
        emotesBySpeaker[normalized]?.get(normalizedEmote)?.let { return it }
        val lastSegment = normalized.substringAfterLast(' ', normalized)
        emotesBySpeaker[lastSegment]?.get(normalizedEmote)?.let { return it }
        return null
    }

    private fun sanitizePortraitPath(path: String?): String? {
        val trimmed = path?.trim()?.replace('\\', '/')?.takeIf { it.isNotEmpty() } ?: return null
        if (trimmed.contains('/')) return trimmed
        val base = trimmed.substringAfterLast('/').substringBeforeLast('.')
        val normalized = base.replace('-', '_').lowercase(Locale.getDefault())
        portraitOverrides[normalized]?.let { return it }
        val fileName = if (trimmed.endsWith(".png", ignoreCase = true)) trimmed else "$normalized.png"
        return "images/characters/$fileName"
    }

    private fun String.normalizedKey(): String = trim().lowercase(Locale.getDefault())

    private fun String.normalizedAssetKey(): String =
        trim().lowercase(Locale.getDefault()).replace('-', '_').replace(Regex("[^a-z0-9_]"), "")

    private fun playVoiceCue(cueId: String?, force: Boolean = false) {
        if (_uiState.value.roomTransition?.scriptedStyle != null) return
        val normalized = cueId?.trim()?.takeIf { it.isNotEmpty() } ?: return
        val dedupeKey = normalized.lowercase(Locale.getDefault()).replace('-', '_')
        if (!force && dedupeKey == lastDialogueVoiceCue) return
        lastDialogueVoiceCue = dedupeKey
        if (dedupeKey == "sfx_astra_intake") {
            emitAudioCommands(listOf(World2Cues.sound(dedupeKey, .77f, type = AudioCueType.VOICE)))
            return
        }
        val ambientDuck = when (dedupeKey) {
            "sfx_w1_wrench_brake_strain" ->
                audioRouter.commandsForLayerOverride(AudioCueType.AMBIENT, gain = 0.28f, fadeMs = 380L)
            "sfx_w1_printer_ribbon_stop" ->
                audioRouter.commandsForLayerOverride(AudioCueType.AMBIENT, gain = 0.42f, fadeMs = 320L)
            else -> emptyList()
        }
        emitAudioCommands(
            ambientDuck + AudioCommand.Play(AudioCueType.UI, dedupeKey, loop = false, fadeMs = 0L)
        )
    }

    private fun isTinkeringUnlocked(): Boolean {
        val milestones = sessionStore.state.value.completedMilestones
        return milestones.any {
            it.equals("ms_tinkering_prompt_active", ignoreCase = true) ||
                it.equals("ms_tinkering_tutorial_done", ignoreCase = true)
        }
    }

    private fun handleTinkeringAction(
        label: String,
        shopId: String?,
        lockedMessage: String?
    ) {
        val unlocked = isTinkeringUnlocked()
        if (!unlocked && shopId != null) {
            val message = lockedMessage?.takeIf { it.isNotBlank() }
                ?: "The tinkering table isn't ready yet."
            postStatus(message)
            return
        }
        if (!unlocked && shopId == null) {
            sessionStore.setMilestone("ms_tinkering_tutorial_done")
        }
        val display = label.ifBlank { "Tinkering Table" }
        postStatus("Opening $display")
        triggerPlayerAction("tinkering_screen_entered")
        emitEvent(ExplorationEvent.OpenTinkering(tinkeringSourceId(label, shopId)))
    }

    private fun tinkeringSourceId(label: String, shopId: String?): String {
        shopId?.takeIf { it.isNotBlank() }?.let { return it }
        val roomId = _uiState.value.currentRoom?.id.orEmpty()
        return when {
            roomId.equals("workshop_floor", ignoreCase = true) -> "jeds_bench"
            label.contains("astra", ignoreCase = true) -> "astra_bench"
            else -> "field_kit"
        }
    }

    private fun handleShopAction(action: ShopAction) {
        val required = collectRequiredMilestones(action.requiresMilestone, action.requiresMilestones)
        val completed = sessionStore.state.value.completedMilestones
        val locked = required.any { it !in completed }
        if (locked) {
            val message = action.conditionUnmetMessage?.takeIf { it.isNotBlank() }
                ?: "That shop is not available yet."
            postStatus(message)
            return
        }
        val shopId = action.shopId?.takeIf { it.isNotBlank() }
        if (shopId == null) {
            postStatus("Shop data missing.")
            return
        }
        val shop = shopRepository.shopById(shopId)
        if (shop == null) {
            postStatus("Shop data unavailable.")
            return
        }
        action.actionEvent?.takeIf { it.isNotBlank() }?.let { triggerPlayerAction(it) }
        val displayName = shop.name.ifBlank { "Shop" }
        openShop(shop, displayName)
    }

    fun enterPendingShop() {
        val shopId = _uiState.value.pendingShopId ?: return
        val shop = shopRepository.shopById(shopId)
        if (shop != null) {
            openShop(shop, shop.name.ifBlank { "Shop" })
        } else {
            activeShopDialogue = null
            _uiState.update { it.copy(shopGreeting = null, pendingShopId = null) }
        }
    }

    fun onShopChoiceSelected(choiceId: String) {
        val greeting = _uiState.value.shopGreeting ?: return
        val choice = greeting.choices.firstOrNull { it.id == choiceId } ?: return
        if (!choice.enabled && choice.action == ShopDialogueAction.SMALLTALK) {
            playUiCue("error")
            return
        }
        val shop = shopRepository.shopById(greeting.shopId)
        when (choice.action) {
            ShopDialogueAction.ENTER_SHOP -> {
                if (shop != null) {
                    openShop(shop, shop.name.ifBlank { "Shop" })
                } else {
                    dismissShopGreeting()
                }
            }
            ShopDialogueAction.SMALLTALK -> {
                if (shop != null) {
                    handleShopSmalltalk(shop, choiceId)
                }
            }
            ShopDialogueAction.LEAVE -> dismissShopGreeting()
        }
    }

    fun dismissShopGreeting() {
        activeShopDialogue = null
        _uiState.update { it.copy(shopGreeting = null, pendingShopId = null) }
    }

    private fun roomActivityTitle(cooking: Boolean): String? =
        _uiState.value.currentRoom?.actions?.firstNotNullOfOrNull { action ->
            if ((action["cook_source"] != null) == cooking) action["activity_title"].asStringOrNull() else null
        }

    private fun handleRestStopAction(action: RestStopAction) {
        if (action.cookSource != null || action.name.contains("cook", ignoreCase = true) || action.name.contains("kitchen", ignoreCase = true)) {
            _uiState.value.currentRoom?.id?.let { roomId ->
                val notices = craftingService.recordCookingStationVisit(roomId)
                if (notices.isNotEmpty()) {
                    postStatus(notices.joinToString(" · "))
                }
            }
            emitEvent(ExplorationEvent.OpenCooking(roomActivityTitle(cooking = true) ?: action.name))
        } else {
            val eventId = action.restEvent?.takeIf { it.isNotBlank() }
            if (eventId != null && eventManager.canHandleTrigger("player_action", EventPayload.Action(eventId))) {
                triggerPlayerAction(eventId)
            } else {
                // A camp's first-visit supplies are one-time; resting itself never is.
                handleRestParty(action.message)
            }
        }
    }

    private fun handleTuningPuzzleAction(action: TuningPuzzleAction) {
        val puzzle = tuningPuzzlesById[action.puzzleId]
        if (puzzle == null) {
            playUiCue("error")
            val message = action.conditionUnmetMessage?.takeIf { it.isNotBlank() }
                ?: "The tuning interface is unavailable."
            showInspection(message)
            return
        }
        if (!eventManager.canHandleTrigger("player_action", EventPayload.Action(puzzle.successEvent))) {
            playUiCue("error")
            showInspection(action.conditionUnmetMessage?.takeIf { it.isNotBlank() }
                ?: "The tuning interface is not ready yet.")
            return
        }
        playUiCue("terminal_boot")
        _uiState.update {
            it.copy(
                tuningPuzzle = TuningPuzzleUi(
                    id = puzzle.id,
                    title = puzzle.title,
                    prompt = puzzle.prompt,
                    sliders = puzzle.sliders.map { slider ->
                        TuningSliderUi(
                            id = slider.id,
                            label = slider.label,
                            min = slider.min,
                            max = slider.max,
                            value = slider.initial.coerceIn(slider.min, slider.max),
                            target = slider.target,
                            tolerance = slider.tolerance,
                            unit = slider.unit
                        )
                    },
                    failureHint = puzzle.failureHint,
                    successMessage = puzzle.successMessage,
                    presentation = puzzle.presentation
                )
            )
        }
    }

    private fun openShop(shop: ShopDefinition, displayName: String) {
        playShopCue(shop)
        activeShopDialogue = null
        _uiState.update { it.copy(shopGreeting = null, pendingShopId = null) }
        postStatus("Opening $displayName")
        emitEvent(ExplorationEvent.OpenShop(shop.id))
    }

    private fun showShopGreeting(shop: ShopDefinition, fallbackGreeting: String) {
        val session = ShopDialogueSessionManager.createSession(shop, fallbackGreeting).copy(tradeLabel = "Trade")
        activeShopDialogue = session
        _uiState.update {
            it.copy(
                shopGreeting = ShopDialogueSessionManager.buildGreetingUi(session, shop),
                pendingShopId = shop.id
            )
        }
        playShopCue(shop)
        session.baseLines.firstOrNull { !it.voiceCue.isNullOrBlank() }?.voiceCue?.let { playShopVoice(it) }
    }

    private fun playShopCue(shop: ShopDefinition) {
        val cue = shop.voCue?.takeIf { it.isNotBlank() } ?: return
        emitAudioCommands(audioRouter.commandsForUi(cue))
    }

    private fun playShopVoice(cueId: String) {
        val normalized = cueId.trim()
        if (normalized.isEmpty()) return
        emitAudioCommands(audioRouter.commandsForUi(normalized))
    }

    private fun handleShopSmalltalk(shop: ShopDefinition, topicId: String) {
        val session = activeShopDialogue ?: return
        val topic = session.topics[topicId] ?: return
        session.visitedTopics += topicId
        val updatedLines = session.baseLines + topic.responseLines
        _uiState.update { state ->
            val current = state.shopGreeting ?: return@update state
            state.copy(
                shopGreeting = current.copy(
                    lines = updatedLines,
                    choices = ShopDialogueSessionManager.buildShopChoices(session)
                )
            )
        }
        val cue = topic.voiceCue
            ?: topic.responseLines.firstOrNull { !it.voiceCue.isNullOrBlank() }?.voiceCue
        cue?.let { playShopVoice(it) }
        if (session.topics.size == session.visitedTopics.size && session.topics.isNotEmpty()) {
            val speaker = shop.name.ifBlank { "the shopkeeper" }
            postStatus("You've heard the latest from $speaker.")
        }
    }

    private fun collectRequiredMilestones(single: String?, many: List<String>?): Set<String> {
        val combined = mutableSetOf<String>()
        single?.takeIf { it.isNotBlank() }?.let { combined += it }
        many.orEmpty().forEach { milestone ->
            if (milestone.isNotBlank()) {
                combined += milestone
            }
        }
        return combined
    }

    private fun handleGenericAction(action: GenericAction) {
        if (action.completedInspection) {
            showInspection(action.conditionUnmetMessage ?: "There is nothing more to do with ${action.name}.")
            return
        }
        when (action.type.lowercase(Locale.getDefault())) {
            "combat_prototype_titan", "combat_prototype_reserves" -> {
                if ("ms_debug_combat_prototypes" !in sessionStore.state.value.completedMilestones ||
                    _uiState.value.currentRoom?.id != "astra_simulation_deck") return
                val ids = if (action.type == "combat_prototype_titan") listOf("prototype_titan", "prototype_missile",
                    "prototype_cutter", "prototype_anchor", "prototype_projector") else listOf("prototype_administrator")
                setRecoverableEncounter(EncounterDescriptor(ids.map { EncounterEnemyInstance(enemyId=it) }))
                emitEvent(ExplorationEvent.EnterCombat(ids))
            }
            "fishing" -> handleFishingAction(action)
            "arcade_discovery" -> {
                val room = _uiState.value.currentRoom?.id.orEmpty().lowercase(Locale.getDefault())
                val actionName = action.name.lowercase(Locale.getDefault())
                when {
                    room.contains("source") || actionName.contains("harmonic") || actionName.contains("pulse") || actionName.contains("tuning") -> {
                        if (arcadeService.discoverHarmonicPulse()) {
                            showInspection(
                                "Embedded in the crystal grain of the ancient workbench, a prismatic tuning fork hums with primordial frequencies. " +
                                    "You salvage the fork and copy the Harmonic Pulse repair schematic to your field kit."
                            )
                            emitEvent(ExplorationEvent.ItemGranted("Prismatic Tuning Fork", 1))
                            announceArcadeSchematic("Harmonic Pulse", "Prismatic Tuning Fork")
                        } else {
                            showInspection("The primordial workbench is quiet; the tuning fork is already safely in your field kit.")
                        }
                    }
                    room.contains("orbital") || actionName.contains("orbital") || actionName.contains("starfighter") -> {
                        if (arcadeService.discoverOrbitalDefense()) {
                            showInspection(
                                "Inside the locked customs observation niche, a crystal-tuned telemetry array blinks with deep orbital telemetry. " +
                                    "You salvage the array and copy the Orbital Defense 2000 repair schematic to your field kit."
                            )
                            emitEvent(ExplorationEvent.ItemGranted("Zenith Telemetry Array", 1))
                            announceArcadeSchematic("Orbital Defense 2000", "Zenith Telemetry Array")
                        } else {
                            showInspection("The observation console is stripped; the telemetry array is already safely in your field kit.")
                        }
                    }
                    room.contains("foundry") || actionName.contains("slag") || actionName.contains("smelter") -> {
                        if (arcadeService.discoverSlagCatcher()) {
                            showInspection(
                                "Buried under rejected chassis in the scrap bin, a scorched thermite logic gate still holds its memory. " +
                                    "You salvage the gate and copy the Slag Catcher repair schematic to your field kit."
                            )
                            emitEvent(ExplorationEvent.ItemGranted("Thermite Logic Gate", 1))
                            announceArcadeSchematic("Slag Catcher", "Thermite Logic Gate")
                        } else {
                            showInspection("The reject bay console is stripped; the thermite gate is already safely in your field kit.")
                        }
                    }
                    room.contains("spire") || actionName.contains("spire") || actionName.contains("infiltrator") -> {
                        if (arcadeService.discoverSpireInfiltrator()) {
                            showInspection(
                                "Behind the VIP velvet curtain, an overclocked Hyperion mainframe chip pulses with residual ICE cycles. " +
                                    "You salvage the chip and copy the Spire Infiltrator repair schematic to your field kit."
                            )
                            emitEvent(ExplorationEvent.ItemGranted("Hyperion Mainframe Chip", 1))
                            announceArcadeSchematic("Spire Infiltrator", "Hyperion Mainframe Chip")
                        } else {
                            showInspection("The VIP cabinet is stripped; the mainframe chip is already safely in your field kit.")
                        }
                    }
                    room.contains("sector9") || room.contains("pod") || actionName.contains("canopy") || actionName.contains("pod") -> {
                        if (arcadeService.discoverCanopyHopper()) {
                            showInspection(
                                "Inside the waterlogged escape pod console, an emerald optic board is sealed in watertight resin. " +
                                    "You salvage the board and copy the Canopy Hopper repair schematic to your field kit."
                            )
                            emitEvent(ExplorationEvent.ItemGranted("Sector 9 Optic Board", 1))
                            announceArcadeSchematic("Canopy Hopper", "Sector 9 Optic Board")
                        } else {
                            showInspection("The survival pod console is stripped; the optic board is already safely in your field kit.")
                        }
                    }
                    else -> {
                        handleArcadeDiscovery()
                    }
                }
            }
            "arcade" -> {
                val cabinetId = action.cabinetId?.takeIf { it.isNotBlank() }
                    ?: when {
                        action.name.contains("Harmonic", ignoreCase = true) || action.name.contains("Pulse", ignoreCase = true) -> ArcadeIds.HARMONIC_PULSE
                        action.name.contains("Orbital", ignoreCase = true) || action.name.contains("Defense", ignoreCase = true) -> ArcadeIds.ORBITAL_DEFENSE
                        action.name.contains("Slag", ignoreCase = true) || action.name.contains("Smelter", ignoreCase = true) -> ArcadeIds.SLAG_CATCHER
                        action.name.contains("Spire", ignoreCase = true) || action.name.contains("Infiltrator", ignoreCase = true) -> ArcadeIds.SPIRE_INFILTRATOR
                        action.name.contains("Canopy", ignoreCase = true) -> ArcadeIds.CANOPY_HOPPER
                        else -> ArcadeIds.DEEP_MINE
                    }
                val progress = arcadeService.progress(cabinetId)
                if (progress.installed) {
                    val installSeenKey = when (cabinetId) {
                        ArcadeIds.HARMONIC_PULSE -> "ms_arcade_harmonic_pulse_install_seen"
                        ArcadeIds.ORBITAL_DEFENSE -> "ms_arcade_orbital_defense_install_seen"
                        ArcadeIds.SLAG_CATCHER -> "ms_arcade_slag_catcher_install_seen"
                        ArcadeIds.SPIRE_INFILTRATOR -> "ms_arcade_spire_infiltrator_install_seen"
                        ArcadeIds.CANOPY_HOPPER -> "ms_arcade_canopy_hopper_install_seen"
                        else -> "ms_arcade_deep_mine_install_seen"
                    }
                    if (installSeenKey !in sessionStore.state.value.completedMilestones) {
                        sessionStore.setMilestone(installSeenKey)
                        when (cabinetId) {
                            ArcadeIds.HARMONIC_PULSE -> {
                                showInspection(
                                    "Nova rests a hand on the crystal bezel as clean six-part chimes carry across the common room. " +
                                        "\"Listen to that. All six cabinets are holding pitch together. Zeke's never leaving the rec bay again.\" " +
                                        "HARMONIC PULSE completes the Astra arcade collection!"
                                )
                            }
                            ArcadeIds.ORBITAL_DEFENSE -> {
                                showInspection(
                                    "Nova steps back with a wide grin as the deep cobalt starfield flares into life. " +
                                        "\"Calibrated the twin plasma triggers for instant response. That starfield scroll looks like looking straight out the airlock.\" " +
                                        "ORBITAL DEFENSE 2000 joins the Astra arcade line-up."
                                )
                            }
                            ArcadeIds.SLAG_CATCHER -> {
                                showInspection(
                                    "Nova wipes a soot smudge off the ceramic marquee. " +
                                        "\"Had to reinforce the lower heat shielding so it doesn't melt through the bulkhead deck. That paddle has zero dead-zone.\" " +
                                        "SLAG CATCHER joins the Astra arcade line-up."
                                )
                            }
                            ArcadeIds.SPIRE_INFILTRATOR -> {
                                showInspection(
                                    "Nova tests the vector glow on the CRT. " +
                                        "\"Overclocked the flyback transformer so the cyan circuits bleed right off the glass. Look at that mainframe hum.\" " +
                                        "SPIRE INFILTRATOR joins the Astra arcade line-up."
                                )
                            }
                            ArcadeIds.CANOPY_HOPPER -> {
                                showInspection(
                                    "Nova grins as the emerald marquee flares to life. " +
                                        "\"Gave the audio amp extra juice so you can hear the bog-hopper chirp across the mess deck.\" " +
                                        "CANOPY HOPPER joins the Astra arcade line-up."
                                )
                            }
                            else -> {
                                showInspection(
                                    "Nova rocks back on her heels beside the cabinet, grease across both gloves. " +
                                        "\"Had to shave three centimeters off the coin box. Worth it. Listen to that thing breathe.\" " +
                                        "The amber attract screen rolls over, and for once the recreation deck feels built for staying."
                                )
                            }
                        }
                    } else {
                        playUiCue("arcade_coin")
                        emitEvent(ExplorationEvent.OpenArcade(cabinetId))
                    }
                } else {
                    playUiCue("error")
                    showInspection(action.conditionUnmetMessage ?: "The cabinet is still awaiting restoration.")
                }
            }
            else -> {
                val required = collectRequiredMilestones(action.requiresMilestone, action.requiresMilestones)
                val completed = sessionStore.state.value.completedMilestones
                val locked = required.any { it !in completed }
                val status = action.conditionUnmetMessage?.takeIf { it.isNotBlank() }
                    ?: if (action.type.equals("inspect", ignoreCase = true)) "Inspected ${action.name}." else "Triggered ${action.name}"
                if (locked) {
                    playUiCue("error")
                    showInspection(status)
                    return
                }
                val eventId = action.actionEvent?.takeIf { it.isNotBlank() }
                if (eventId == null) {
                    val room = _uiState.value.currentRoom
                    val description = resolveRoomDescription(room, _uiState.value.roomState,
                        sessionStore.state.value.completedMilestones, room?.let(::isRoomDark) == true,
                        sessionStore.state.value.completedEvents)
                    inspectionReceiptKey(action, description)?.let { key ->
                        room?.id?.let { setRoomStateValue(it, key, true) }
                    }
                    showInspection(status)
                } else {
                    if (eventId in setOf("w3_scan_shield_gap", "w3_mq15_launch_astra") &&
                        !eventManager.canHandleTrigger("player_action", EventPayload.Action(eventId))) {
                        playUiCue("error")
                        val state = sessionStore.state.value
                        val tasks = state.questTasksCompleted["w3_mq15"].orEmpty()
                        val message = when {
                            "w3_mq15" in state.completedQuests -> "The crew has already cleared the Spire. The launch display retains the route to the Foundry."
                            "w3_mq15" !in state.activeQuests -> "The departure plan is not ready. Finish the Archive containment sequence and take the Lens before plotting the escape."
                            "defeat_administrator" !in tasks -> "The Administrator's targeting lattice still covers the launch route. Defeat the Administrator and its Aero Drone escort before departing."
                            eventId == "w3_scan_shield_gap" && "scan_shield_gap" in tasks -> "The low-altitude security-curtain timing is already recorded. Use the launch window display to depart toward the Foundry."
                            else -> "The escape display is waiting for the current objective to finish. Check Burn Notice in the Journal before retrying."
                        }
                        showInspection(message)
                        return
                    }
                    val roomId = _uiState.value.currentRoom?.id.orEmpty()
                    val needsUnavailableFeedback = roomId.startsWith("sector9_") ||
                        roomId.startsWith("spire_") ||
                        roomId.startsWith("foundry_") || roomId.startsWith("orbital_") ||
                        roomId.startsWith("deep_") || roomId.startsWith("source_") ||
                        eventId == "w2_sq02_trace_cliffs" || status == "Objective completed."
                    val authoredUnavailable = _uiState.value.currentRoom?.actions
                        ?.firstOrNull { it["name"] == action.name }?.get("unavailable_message").asStringOrNull()
                    val worldOne = _uiState.value.currentWorld?.id == "world_1"
                    if ((needsUnavailableFeedback || worldOne || authoredUnavailable != null) &&
                        !eventManager.canHandleTrigger("player_action", EventPayload.Action(eventId))) {
                        playUiCue("error")
                        val message = authoredUnavailable ?: action.conditionUnmetMessage?.takeIf {
                            (!worldOne || needsUnavailableFeedback) &&
                            it.isNotBlank() && it != "Objective completed."
                        } ?: "There is nothing more to do with ${action.name} right now."
                        showInspection(message)
                        return
                    }
                    if (!eventHasAudioCue(eventId)) {
                        val actionNameLower = action.name.lowercase(Locale.getDefault())
                        val eventLower = eventId.lowercase(Locale.getDefault())
                        when {
                            actionNameLower.contains("scavenge") || actionNameLower.contains("scrap") ||
                                actionNameLower.contains("salvage") || actionNameLower.contains("debris") ||
                                actionNameLower.contains("wreck") || eventLower.contains("scavenge") ||
                                eventLower.contains("salvage") -> {
                                playUiCue("scavenge")
                            }
                            actionNameLower.contains("stash") || actionNameLower.contains("cache") ||
                                actionNameLower.contains("chest") || actionNameLower.contains("crate") ||
                                actionNameLower.contains("locker") ||
                                eventLower.contains("loot") || eventLower.contains("cache") -> {
                                emitAudioCommands(audioRouter.commandsForUi("sfx_loot_cache"))
                            }
                            actionNameLower.contains("forage") || actionNameLower.contains("gather") ||
                                actionNameLower.contains("flora") || actionNameLower.contains("harvest") ||
                                actionNameLower.contains("starleaf") || actionNameLower.contains("mushroom") ||
                                actionNameLower.contains("meat") || eventLower.contains("forage") || eventLower.contains("gather") -> {
                                emitAudioCommands(audioRouter.commandsForUi("sfx_forage_gather"))
                            }
                            actionNameLower.contains("terminal") || actionNameLower.contains("console") ||
                                actionNameLower.contains("panel") || actionNameLower.contains("uplink") ||
                                actionNameLower.contains("hack") || eventLower.contains("hack") -> {
                                playUiCue("terminal_boot")
                            }
                            actionNameLower.contains("datapad") || actionNameLower.contains("log") ||
                                actionNameLower.contains("audit") || actionNameLower.contains("read") ||
                                actionNameLower.contains("manifest") || eventLower.contains("datapad") || eventLower.contains("log") -> {
                                emitAudioCommands(audioRouter.commandsForUi("sfx_datapad_read"))
                            }
                        }
                    }
                    // The authored event owns success feedback once eligible.
                    if (status != "Objective completed.") postStatus(status)
                    triggerPlayerAction(eventId)
                }
            }
        }
    }

    private fun announceArcadeSchematic(title: String, component: String) {
        playUiCue("confirm")
        promptManager.enqueue(ItemGrantedPrompt(
            itemName = "$title repair schematic", quantity = 1, category = "arcade_schematic",
            description = "$component recovered. Repair from Menu → Tinker. Playable in Astra Recreation after repair."
        ))
    }

    private fun handleArcadeDiscovery() {
        if (arcadeService.discoverDeepMine()) {
            showInspection(
                "Behind the cracked Hyperion marquee, one amber diagnostic still blinks. " +
                    "You ease out an intact logic board and copy the cabinet repair schematic to your field kit."
            )
            emitEvent(ExplorationEvent.ItemGranted("Hyperion Logic Board", 1))
            announceArcadeSchematic("Deep Mine Asteroid Drill", "Hyperion Logic Board")
        } else {
            showInspection("The stripped Hyperion cabinet waits for the logic board in your field kit to give it a second life.")
        }
    }

    private fun handleFishingAction(action: GenericAction) {
        val required = collectRequiredMilestones(action.requiresMilestone, action.requiresMilestones)
        val completed = sessionStore.state.value.completedMilestones
        if (required.any { it !in completed }) {
            showInspection(action.conditionUnmetMessage ?: "You need fishing gear to fish here.")
            return
        }
        val zoneId = action.zoneId?.takeIf { it.isNotBlank() } ?: _uiState.value.currentRoom?.id
        val status = action.conditionUnmetMessage?.takeIf { it.isNotBlank() }
            ?: if (action.name.isNotBlank()) action.name else "Time to fish"
        postStatus(status)
        triggerPlayerAction(action.actionEvent?.takeIf { it.isNotBlank() })
        emitEvent(ExplorationEvent.OpenFishing(zoneId))
    }

    private fun handleGroundItemSpawn(roomId: String?, itemId: String, quantity: Int) {
        val targetRoomId = roomId ?: _uiState.value.currentRoom?.id ?: return
        val normalizedQuantity = quantity.coerceAtLeast(1)
        val items = roomGroundItems.getOrPut(targetRoomId) { mutableMapOf() }
        items[itemId] = (items[itemId] ?: 0) + normalizedQuantity
        sessionStore.setRoomGroundItems(targetRoomId, items.toMap())

        val message = if (normalizedQuantity > 1) {
            "${inventoryService.itemDisplayName(itemId)} ×$normalizedQuantity has appeared nearby."
        } else {
            "${inventoryService.itemDisplayName(itemId)} has appeared nearby."
        }
        postStatus(message)

        if (_uiState.value.currentRoom?.id == targetRoomId) {
            _uiState.update {
                it.copy(groundItems = getGroundItemsSnapshot(targetRoomId))
            }
        }

        emitEvent(ExplorationEvent.GroundItemSpawned(targetRoomId, itemId, normalizedQuantity, message))
    }



    private fun showNarration(message: String, tapToDismiss: Boolean) {
        promptManager.setPresentationBlocked("narration", true)
        viewModelScope.launch(dispatchers.main) {
            val prompt = NarrationPrompt(message, tapToDismiss)
            if (_uiState.value.narrationPrompt == null) _uiState.update { it.copy(narrationPrompt = prompt) }
            else if (_uiState.value.narrationPrompt != prompt && narrationQueue.lastOrNull() != prompt) narrationQueue.addLast(prompt)
        }
    }

    fun showInspection(message: String) {
        postStatus(message)
        showNarration(message, tapToDismiss = true)
    }

    private fun showBlockedDirectionPrompt(direction: String, message: String, block: BlockedDirection?) {
        postStatus(message)
        val sceneId = sceneIdForBlock(block)
        val keyLabel = block?.keyId?.takeIf { it.isNotBlank() }?.let { keyId ->
            "Requires ${inventoryService.itemDisplayName(keyId)}"
        }
        viewModelScope.launch(dispatchers.main) {
            _uiState.update {
                it.copy(
                    blockedPrompt = BlockedPrompt(
                        direction = direction,
                        message = message,
                        sceneId = sceneId,
                        requiresItemLabel = keyLabel
                    )
                )
            }
        }
    }

    private fun guardedActionMessage(room: Room?, action: RoomAction): String? {
        if (room == null) return null
        if (action is GenericAction && action.completedInspection) return null
        if (action is ContainerAction && action.stateKey?.let { roomStates[room.id]?.get(it) } == true) return null
        val authored = room.actions.firstOrNull { it["name"] == action.name } ?: return null
        val guards = authored["guarded_by"].asListOrNull().orEmpty()
        if (guards.isEmpty() || roomEnemyParties(room).flatten().none { it in guards }) return null
        return authored["guarded_message"].asStringOrNull()
            ?: "Defeat the enemies guarding ${action.name} before using it."
    }

    private fun buildActionHints(room: Room?, actions: List<RoomAction>): Map<String, ActionHintUi> {
        if (room == null || actions.isEmpty()) return emptyMap()
        val hints = mutableMapOf<String, ActionHintUi>()
        actions.forEach { action ->
            val guardedMessage = guardedActionMessage(room, action)
            val hint = if (guardedMessage != null) {
                ActionHintUi(locked = true, message = guardedMessage)
            } else when (action) {
                is ToggleAction -> deriveToggleHint(action)
                else -> null
            }
            if (hint != null) {
                hints[action.actionKey()] = hint
            }
        }
        return hints
    }

    private fun updateActionHints(room: Room?) {
        val hints = buildActionHints(room, _uiState.value.actions)
        _uiState.update { it.copy(actionHints = hints) }
    }

    private fun deriveToggleHint(action: ToggleAction): ActionHintUi? {
        val eventId = action.actionEventOn?.takeIf { !it.isNullOrBlank() } ?: return null
        val event = eventsById[eventId] ?: return null
        return findToggleHint(event.actions)
    }

    private fun findToggleHint(actions: List<EventAction>?): ActionHintUi? {
        if (actions.isNullOrEmpty()) return null
        val completed = sessionStore.state.value.completedMilestones
        for (action in actions) {
            when (action.type.lowercase(Locale.getDefault())) {
                "if_milestone_set" -> {
                    val milestone = action.milestone?.takeIf { it.isNotBlank() }
                    if (milestone != null && milestone !in completed) {
                        val label = formatMilestoneLabel(milestone)
                        return ActionHintUi(locked = true, message = "Requires $label")
                    }
                }
                "if_milestones_set" -> {
                    val milestones = action.milestones.orEmpty()
                    val missing = milestones.filterNot { it in completed }
                    if (missing.isNotEmpty()) {
                        val label = missing.joinToString(", ") { formatMilestoneLabel(it) }
                        return ActionHintUi(locked = true, message = "Requires $label")
                    }
                }
                "if_milestone_not_set", "if_milestones_not_set" -> Unit
            }
            findToggleHint(action.`do`)?.let { return it }
            findToggleHint(action.elseDo)?.let { return it }
        }
        return null
    }

    private fun formatMilestoneLabel(milestoneId: String): String {
        milestoneMessages[milestoneId]?.let { message ->
            val trimmed = message.trim().removeSuffix(".")
            if (trimmed.isNotEmpty()) return trimmed
        }
        val cleaned = milestoneId
            .removePrefix("ms_")
            .replace('_', ' ')
            .replace('-', ' ')
        return cleaned.replaceFirstChar { char ->
            if (char.isLowerCase()) char.titlecase(Locale.getDefault()) else char.toString()
        }
    }

    private fun handleContainerAction(action: ContainerAction) {
        val roomId = _uiState.value.currentRoom?.id ?: return
        val stateKey = action.stateKey?.takeUnless { it.isBlank() }
        val alreadyOpen = stateKey?.let { _uiState.value.roomState[it] == true } ?: false
        val actionEventId = action.actionEvent?.takeIf { it.isNotBlank() }
        if (alreadyOpen) {
            if (actionEventId != null && eventManager.canHandleTrigger("player_action", EventPayload.Action(actionEventId))) {
                eventManager.handleTrigger("player_action", EventPayload.Action(actionEventId))
                return
            }
            playUiCue("error")
            val message = action.alreadyOpenMessage ?: "You've already searched ${action.name}."
            showInspection(message)
            return
        }

        if (actionEventId == null || !eventHasAudioCue(actionEventId)) {
            playUiCue("loot_open")
        }
        action.discoveryMessage?.takeIf { it.isNotBlank() }?.let(::showInspection)
        stateKey?.let { setRoomStateValue(roomId, it, true) }

        val validItems = action.items.filter { rawId ->
            if (rawId.isBlank()) return@filter false
            val catalogType = inventoryService.catalogItem(rawId)?.type?.lowercase()
            val duplicateTackle = (catalogType == "fishing_lure" || catalogType == "fishing_rod") && inventoryService.hasItem(rawId)
            !duplicateTackle
        }
        val sequenceId = "container_${UUID.randomUUID()}"
        val grantedDisplayNames = mutableListOf<String>()

        validItems.forEachIndexed { index, itemId ->
            inventoryService.addItem(itemId, 1)
            val displayName = inventoryService.itemDisplayName(itemId)
            emitEvent(ExplorationEvent.ItemGranted(displayName, 1))
            promptManager.enqueue(
                itemGrantedPrompt(
                    itemId = itemId,
                    quantity = 1,
                    sequenceId = sequenceId,
                    sequenceIndex = index + 1,
                    sequenceTotal = validItems.size
                )
            )
            grantedDisplayNames.add(displayName)
        }
        if (grantedDisplayNames.isNotEmpty()) {
            sessionStore.setInventory(inventoryService.snapshot())
        }

        val containerTitle = action.popupTitle?.takeIf { it.isNotBlank() } ?: action.name
        val message = when {
            grantedDisplayNames.isEmpty() -> "The ${containerTitle.lowercase(Locale.getDefault())} is empty."
            grantedDisplayNames.size == 1 -> "Found ${grantedDisplayNames.first()} in the $containerTitle."
            else -> {
                val prefix = grantedDisplayNames.dropLast(1).joinToString(", ")
                val suffix = grantedDisplayNames.last()
                "Found $prefix and $suffix in the $containerTitle."
            }
        }
        if (action.discoveryMessage.isNullOrBlank()) {
            if (grantedDisplayNames.isEmpty()) showInspection(message) else postStatus(message)
        }

        triggerPlayerAction(action.actionEvent?.takeIf { it.isNotBlank() })
        updateActionHints(_uiState.value.currentRoom)
    }

    private fun refreshCurrentRoomBlockedDirections() {
        val room = _uiState.value.currentRoom ?: return
        val blocked = computeBlockedDirections(room)
        val indicators = buildDirectionIndicators(room)
        _uiState.update {
            it.copy(
                blockedDirections = blocked,
                directionIndicators = indicators,
                canReturnToHub = canReturnToHub(room)
            )
        }
    }

    private fun computeBlockedDirections(room: Room?): Set<String> {
        if (room == null) return emptySet()
        return room.connections.keys.mapNotNull { direction ->
            val evaluation = evaluateDirection(room, direction, DirectionEvaluationMode.CHECK)
            if (evaluation.blocked) direction.lowercase(Locale.getDefault()) else null
        }.toSet()
    }

    private fun reevaluateBlockedDirections(roomId: String, silent: Boolean) {
        val room = roomsById[roomId] ?: return
        val blocks = room.blockedDirections ?: return
        blocks.forEach { (direction, block) ->
            val normalized = direction.lowercase(Locale.getDefault())
            if (reversibleBlocks[roomId]?.containsKey(normalized) == true) return@forEach
            if (isDirectionUnlocked(roomId, normalized)) return@forEach
            when (block.type.lowercase(Locale.getDefault())) {
                "lock", "key", "state" -> {
                    val requirementsMet = requirementsMet(block.requires)
                    val needsKey = !block.keyId.isNullOrBlank()
                    if (requirementsMet && !needsKey) {
                        unlockDirection(roomId, normalized, block, silent)
                    }
                }
                "enemy" -> {
                    if (!hasBlockingEnemies(room, normalized)) {
                        unlockDirection(roomId, normalized, block, true)
                    }
                }
            }
        }
        if (_uiState.value.currentRoom?.id == roomId) {
            val currentRoom = roomsById[roomId]
            val blocked = computeBlockedDirections(currentRoom)
            val indicators = buildDirectionIndicators(currentRoom)
            _uiState.update {
                val resolvedRoom = currentRoom ?: it.currentRoom
                it.copy(
                    currentRoom = resolvedRoom,
                    blockedDirections = blocked,
                    directionIndicators = indicators,
                    roomState = getRoomStateSnapshot(roomId),
                    canReturnToHub = canReturnToHub(resolvedRoom)
                )
            }
            currentRoom?.let { updateMinimap(it) }
        }
    }

    private enum class DirectionEvaluationMode { CHECK, ATTEMPT }

    private data class DirectionEvaluation(
        val blocked: Boolean,
        val message: String? = null,
        val block: BlockedDirection? = null
    )

    private fun evaluateDirection(
        room: Room,
        direction: String,
        mode: DirectionEvaluationMode
    ): DirectionEvaluation {
        val normalized = direction.lowercase(Locale.getDefault())
        if (isAstraCockpitExitBlocked(room, normalized)) {
            return DirectionEvaluation(true, "Stay on the bridge until the Astra lands.")
        }
        world1LockdownBlockedMessage(room, normalized)?.let { lockdownMessage ->
            return DirectionEvaluation(true, lockdownMessage)
        }
        val reversible = reversibleBlocks[room.id]?.get(normalized)
        if (reversible == null && isDirectionUnlocked(room.id, normalized)) {
            return DirectionEvaluation(blocked = false)
        }
        val block = reversible ?: room.blockedDirections?.get(normalized)
        if (block == null) {
            return DirectionEvaluation(blocked = false)
        }
        return when (block.type.lowercase(Locale.getDefault())) {
            "enemy" -> {
                val hasEnemies = hasBlockingEnemies(room, normalized)
                if (hasEnemies) {
                    DirectionEvaluation(true, block.messageLocked ?: lockedDirectionFallback(normalized, block), block)
                } else {
                    if (mode == DirectionEvaluationMode.ATTEMPT) {
                        unlockDirection(room.id, normalized, block, silent = true)
                    }
                    DirectionEvaluation(blocked = false)
                }
            }
            "lock", "key", "state" -> {
                if (!requirementsMet(block.requires)) {
                    return DirectionEvaluation(true, block.messageLocked ?: lockedDirectionFallback(normalized, block), block)
                }
                val keyId = block.keyId?.takeIf { it.isNotBlank() }
                if (keyId != null && !inventoryService.hasItem(keyId)) {
                    val requirementMessage = block.messageLocked ?: lockedDirectionFallback(normalized, block)
                    return DirectionEvaluation(true, requirementMessage, block)
                }
                if (mode == DirectionEvaluationMode.ATTEMPT) {
                    val consumedName = if (keyId != null && block.consume == true) {
                        val display = inventoryService.itemDisplayName(keyId)
                        inventoryService.removeItem(keyId)
                        display
                    } else null
                    val unlockMessage = unlockDirection(room.id, normalized, block, silent = false)
                    val message = unlockMessage ?: consumedName?.let { "Used $it" }
                    return DirectionEvaluation(blocked = false, message = message)
                }
                DirectionEvaluation(blocked = false)
            }
            else -> DirectionEvaluation(true, block.messageLocked ?: lockedDirectionFallback(normalized, block), block)
        }
    }

    private fun lockedDirectionFallback(direction: String, block: BlockedDirection?): String {
        val label = direction.replaceFirstChar { char ->
            if (char.isLowerCase()) char.titlecase(Locale.getDefault()) else char.toString()
        }
        val type = block?.type?.trim()?.lowercase(Locale.getDefault())
        val keyId = block?.keyId?.takeIf { it.isNotBlank() }
        return when {
            keyId != null -> "$label exit locked. Requires ${inventoryService.itemDisplayName(keyId)}."
            type == "enemy" -> "$label exit blocked. Hostiles are holding the route."
            type == "key" || type == "lock" -> "$label exit locked. Find the access route or required clearance."
            type != null -> "$label exit blocked."
            else -> "$label exit blocked."
        }
    }

    private fun requirementsMet(requirements: List<Requirement>?): Boolean {
        if (requirements.isNullOrEmpty()) return true
        return requirements.all { requirement ->
            val roomId = requirement.roomId
            val stateKey = requirement.stateKey
            if (roomId.isBlank() || stateKey.isBlank()) return@all false
            val value = roomStates[roomId]?.get(stateKey)
                ?: roomsById[roomId]?.state?.get(stateKey)?.let { booleanValueOf(it) }
            value == requirement.value
        }
    }

    private fun hasBlockingEnemies(room: Room, direction: String): Boolean {
        return roomEnemyParties(room).isNotEmpty()
    }

    private fun getConnection(room: Room, direction: String): String? {
        val normalized = direction.lowercase(Locale.getDefault())
        return room.connections.entries.firstOrNull { it.key.equals(normalized, ignoreCase = true) }?.value
    }

    private fun oppositeDirection(direction: String): String? = MapStateBuilder.oppositeDirection(direction)

    private fun isDirectionUnlocked(roomId: String, direction: String): Boolean {
        val normalized = direction.lowercase(Locale.getDefault())
        return unlockedDirections[roomId]?.contains(normalized) == true
    }

    private fun unlockDirection(
        roomId: String,
        direction: String,
        block: BlockedDirection?,
        silent: Boolean
    ): String? {
        val normalized = direction.lowercase(Locale.getDefault())
        if (reversibleBlocks[roomId]?.containsKey(normalized) == true) {
            return block?.messageUnlock?.takeUnless { silent }
        }
        val unlocked = unlockedDirections.getOrPut(roomId) { mutableSetOf() }
        if (!unlocked.add(normalized)) {
            return null
        }
        sessionStore.unlockExit(roomId, normalized)

        val message = block?.messageUnlock?.takeIf { !silent && !it.isNullOrBlank() }

        val currentRoom = roomsById[roomId]
        if (currentRoom != null) {
            val updatedBlocked = currentRoom.blockedDirections?.toMutableMap()?.apply { remove(normalized) }
            roomsById = roomsById.toMutableMap().apply {
                put(roomId, currentRoom.copy(blockedDirections = updatedBlocked))
            }
        }

        val destId = currentRoom?.let { getConnection(it, normalized) }
        val opposite = destId?.let { roomsById[it] }?.let { destination ->
            currentRoom?.let { MapStateBuilder.reciprocalDirection(it, normalized, destination) }
        }
        if (destId != null && opposite != null) {
            unlockedDirections.getOrPut(destId) { mutableSetOf() }.add(opposite)
            sessionStore.unlockExit(destId, opposite)
            val destRoom = roomsById[destId]
            if (destRoom != null) {
                val updatedBlocked = destRoom.blockedDirections?.toMutableMap()?.apply { remove(opposite) }
                roomsById = roomsById.toMutableMap().apply {
                    put(destId, destRoom.copy(blockedDirections = updatedBlocked))
                }
                markDiscovered(destRoom)
            }
        }

        if (_uiState.value.currentRoom?.id == roomId) {
            val updatedRoom = roomsById[roomId]
            val blocked = computeBlockedDirections(updatedRoom)
            val indicators = buildDirectionIndicators(updatedRoom)
            _uiState.update {
                val resolvedRoom = updatedRoom ?: it.currentRoom
                it.copy(
                    currentRoom = resolvedRoom,
                    blockedDirections = blocked,
                    directionIndicators = indicators,
                    canReturnToHub = canReturnToHub(resolvedRoom)
                )
            }
        }

        if (!silent) {
            val isCurrentRoom = _uiState.value.currentRoom?.id == roomId
            val blockType = block?.type?.lowercase(Locale.getDefault()) ?: ""
            if (blockType == "enemy") {
                emitAudioCommands(audioRouter.commandsForUi("sfx_path_cleared"))
                val notify = message ?: if (isCurrentRoom) "The passage $normalized is now clear." else null
                notify?.let { postStatus(it) }
            } else if (isCurrentRoom) {
                emitAudioCommands(audioRouter.commandsForUi("sfx_door_unlock"))
                val notify = message ?: "The passage $normalized unlocks with a mechanical click."
                postStatus(notify)
            } else {
                emitAudioCommands(audioRouter.commandsForUi("sfx_distant_gate_rumble"))
                val notify = message ?: "A distant mechanical rumble echoes... A passage has unlocked."
                postStatus(notify)
            }
        }

        return message
    }

    private fun parseActions(room: Room?): List<RoomAction> {
        if (room == null) return emptyList()
        val authoredActions = room.actions.mapNotNull { action ->
            if (!isActionVisible(room, action)) return@mapNotNull null
            val type = action["type"].asStringOrNull()?.lowercase()
            val name = action["name"].asStringOrNull() ?: return@mapNotNull null
            val clueEvent = action["inspection_completion_event"].asStringOrNull()
                ?: action["action_event"].asStringOrNull()
                ?: action["puzzle_id"].asStringOrNull()?.let { tuningPuzzlesById[it]?.successEvent }
            val completionMilestone = action["inspection_completion_milestone"].asStringOrNull()
            val session = sessionStore.state.value
            val completionQuest = action["inspection_completion_quest"].asStringOrNull()
            val completedHandler = eventsById.values.firstOrNull {
                action["inspection_completion_event"] == null && completionQuest == null &&
                it.trigger.action == clueEvent && it.id in session.completedEvents
            }
            val inspectionComplete = clueEvent in session.completedEvents || completedHandler != null ||
                (completionMilestone != null && completionMilestone in session.completedMilestones) ||
                (completionQuest != null && completionQuest in session.completedQuests)
            if (action["inspect_only"] == true && !inspectionComplete) return@mapNotNull null
            if (action["inspect_after_completion"] == true && clueEvent != null && inspectionComplete) {
                val text = action["completed_inspection_message"].asStringOrNull()
                    ?: (completedHandler ?: eventsById[clueEvent])?.actions
                        ?.firstOrNull { it.type == "show_message" }?.message
                    ?: action["condition_unmet_message"].asStringOrNull()
                return@mapNotNull GenericAction(name = name, type = "inspect",
                    actionEvent = action["action_event"].asStringOrNull(),
                    conditionUnmetMessage = text?.substringAfter("\n\n", text), completedInspection = true)
            }
            val discoveryCabinet = action["discovery_cabinet_id"].asStringOrNull()
            if (discoveryCabinet != null && arcadeService.progress(discoveryCabinet).discovered) {
                return@mapNotNull GenericAction(
                    name = name, type = "inspect", completedInspection = true,
                    conditionUnmetMessage = action["discovered_message"].asStringOrNull()
                        ?: "The cabinet's component and repair schematic are recorded in your field kit."
                )
            }
            when (type) {
                "toggle" -> ToggleAction(
                    name = name,
                    stateKey = action["state_key"].asStringOrNull().orEmpty(),
                    popupTitle = action["popup_title"].asStringOrNull(),
                    labelOn = action["label_on"].asStringOrNull() ?: "Toggle On",
                    labelOff = action["label_off"].asStringOrNull() ?: "Toggle Off",
                    actionEventOn = action["action_event_on"].asStringOrNull()?.takeIf { it.isNotBlank() }
                        ?: action["action_event"].asStringOrNull()?.takeIf { it.isNotBlank() },
                    actionEventOff = action["action_event_off"].asStringOrNull()?.takeIf { it.isNotBlank() }
                        ?: action["action_event"].asStringOrNull()?.takeIf { it.isNotBlank() },
                    hideInline = action["hide_inline"] as? Boolean ?: false
                )
                "container" -> ContainerAction(
                    name = name,
                    stateKey = action["state_key"].asStringOrNull(),
                    items = action["items"]?.asListOrNull() ?: emptyList(),
                    actionEvent = action["action_event"].asStringOrNull(),
                    alreadyOpenMessage = action["already_open_message"].asStringOrNull(),
                    popupTitle = action["popup_title"].asStringOrNull(),
                    discoveryMessage = action["discovery_message"].asStringOrNull()
                )
                "tinkering" -> TinkeringAction(
                    name = name,
                    shopId = action["shop_id"].asStringOrNull()?.takeIf { it.isNotBlank() },
                    conditionUnmetMessage = action["condition_unmet_message"].asStringOrNull()
                )
                "rest_stop", "rest", "camp", "cookfire" -> RestStopAction(
                    name = name,
                    restEvent = action["rest_event"].asStringOrNull()
                        ?: action["action_event"].asStringOrNull(),
                    cookSource = action["cook_source"].asStringOrNull(),
                    message = action["message"].asStringOrNull()
                        ?: action["condition_unmet_message"].asStringOrNull()
                )
                "tuning_puzzle", "tuning" -> TuningPuzzleAction(
                    name = name,
                    puzzleId = action["puzzle_id"].asStringOrNull().orEmpty(),
                    conditionUnmetMessage = action["condition_unmet_message"].asStringOrNull(),
                    opensDirectly = action["opens_directly"] == true
                )
                "shop" -> ShopAction(
                    name = name,
                    shopId = action["shop_id"].asStringOrNull()?.takeIf { it.isNotBlank() },
                    requiresMilestones = action["requires_milestones"].asListOrNull(),
                    requiresMilestone = action["requires_milestone"].asStringOrNull(),
                    actionEvent = action["action_event"].asStringOrNull(),
                    conditionUnmetMessage = action["condition_unmet_message"].asStringOrNull()
                )
                else -> GenericAction(
                    name = name,
                    type = type ?: "generic",
                    actionEvent = action["action_event"].asStringOrNull(),
                    zoneId = action["zone_id"].asStringOrNull(),
                    requiresMilestones = action["requires_milestones"].asListOrNull(),
                    requiresMilestone = action["requires_milestone"].asStringOrNull(),
                    conditionUnmetMessage = action["condition_unmet_message"].asStringOrNull()
                        ?: action["inspect_message"].asStringOrNull()
                        ?: action["message"].asStringOrNull()
                        ?: action["description"].asStringOrNull(),
                    hideInline = action["hide_inline"] as? Boolean ?: false,
                    travelLabel = action["travel_label"].asStringOrNull(),
                    drawAttention = action["highlight_when_milestone"].asStringOrNull()?.let { it in session.completedMilestones } == true &&
                        action["highlight_until_milestone"].asStringOrNull()?.let { it !in session.completedMilestones } == true
                )
            }
        }
        val travelActions = room.specialExits.mapNotNull { (direction, label) ->
            val normalized = direction.lowercase(Locale.getDefault())
            label.takeIf { it.isNotBlank() }
                ?.takeIf { visibleConnections(room).containsKey(normalized) }
                ?.let { TravelAction(name = it, direction = normalized) }
        }
        val prototypes = if (room.id == "astra_simulation_deck" &&
            "ms_debug_combat_prototypes" in sessionStore.state.value.completedMilestones) listOf(
            GenericAction("Titan systems prototype", "combat_prototype_titan", hideInline=true,
                travelLabel="Start Titan systems prototype"),
            GenericAction("Finite reserve prototype", "combat_prototype_reserves", hideInline=true,
                travelLabel="Start finite reserve prototype")) else emptyList()
        return authoredActions + travelActions + prototypes
    }

    private fun isActionVisible(room: Room, action: Map<String, Any?>): Boolean {
        if (isRoomDark(room)) {
            val type = (action["type"] as? String)?.lowercase(Locale.getDefault())
            if (type == "rest_stop" || type == "rest" || type == "camp" || type == "cookfire" ||
                type == "shop" || type == "tinkering") {
                return false
            }
        }
        if (isBurgQuestSession && room.id == "astra_common_room") {
            val name = (action["name"] as? String)?.lowercase(Locale.getDefault()).orEmpty()
            if (name.contains("galley") || name.contains("kitchen")) return false
            val type = (action["type"] as? String)?.lowercase(Locale.getDefault()).orEmpty()
            if (type == "arcade" && !name.contains("deep mine")) return false
            if (name.contains("arcade prize")) return false
        }
        val session = sessionStore.state.value
        if (action["show_when_event_available"] == true) {
            val event = action["action_event"] as? String ?: return false
            if (!eventManager.canHandleTrigger("player_action", EventPayload.Action(event))) return false
        }
        val activeQuest = action["show_when_quest_active"] as? String
        if (activeQuest != null && activeQuest !in session.activeQuests) return false
        val completedEvent = action["hide_when_event_completed"] as? String
        if (completedEvent != null && completedEvent in session.completedEvents) return false
        return narrativeActionVisible(
            action = action,
            staticState = room.state.mapValues { (_, value) -> value as? Boolean ?: false },
            persistedState = session.roomStates[room.id].orEmpty(),
            milestones = session.completedMilestones
        )
    }

}

fun narrativeActionVisible(
    action: Map<String, Any?>,
    staticState: Map<String, Boolean>,
    persistedState: Map<String, Boolean>,
    milestones: Set<String>
): Boolean {
    fun stateValue(key: String?): Boolean? {
        if (key.isNullOrBlank()) return null
        return persistedState[key] ?: staticState[key]
    }
    val type = action["type"] as? String
    val stateKey = action["state_key"] as? String
    if (type.equals("container", ignoreCase = true) && !stateKey.isNullOrBlank() && stateValue(stateKey) == true) {
        return false
    }
    val showState = action["show_when_state"] as? String
    if (!showState.isNullOrBlank() && stateValue(showState) != true) return false
    val hideState = action["hide_when_state"] as? String
    if (!hideState.isNullOrBlank() && stateValue(hideState) == true) return false
    val showMilestone = action["show_when_milestone"] as? String
    if (!showMilestone.isNullOrBlank() && showMilestone !in milestones) return false
    val showMilestones = (action["show_when_milestones"] as? List<*>)?.filterIsInstance<String>().orEmpty()
    if (showMilestones.any { it !in milestones }) return false
    val showAnyMilestones = (action["show_when_any_milestone"] as? List<*>)?.filterIsInstance<String>().orEmpty()
    if (showAnyMilestones.isNotEmpty() && showAnyMilestones.none { it in milestones }) return false
    val hideMilestone = (action["hide_when_milestone"] as? String)
        ?: (action["requires_milestone_not_set"] as? String)
        ?: (action["forbidden_milestone"] as? String)
    if (!hideMilestone.isNullOrBlank() && hideMilestone in milestones) return false
    val forbiddenMilestones = ((action["forbidden_milestones"] as? List<*>)?.filterIsInstance<String>().orEmpty()) +
        ((action["hide_when_any_milestone"] as? List<*>)?.filterIsInstance<String>().orEmpty())
    if (forbiddenMilestones.any { it in milestones }) return false
    return true
}

private fun buildQuestDetail(
    questId: String,
    questState: QuestRuntimeState,
    questRepository: QuestRepository,
    runtimeManager: QuestRuntimeManager,
    inventoryService: InventoryService
): QuestDetailUi? {
    val quest = questRepository.questById(questId) ?: return null
    val isCompleted = questState.completedQuestIds.contains(questId)
    val stage = if (isCompleted) {
        quest.stages.lastOrNull()
    } else {
        val stageId = questState.stageProgress[questId]
        quest.stages.firstOrNull { it.id == stageId } ?: quest.stages.firstOrNull()
    }
    val completedTasks = runtimeManager.completedTaskIds(questId)
    val objectives = runtimeManager.journalTasks(questId, stage, completedTasks, isCompleted).map { task ->
        val done = (isCompleted && !task.optional) || task.done || completedTasks.contains(task.id)
        QuestObjectiveUi(
            id = task.id,
            text = task.text,
            completed = done
        )
    }
    val stageIndex = quest.stages.indexOf(stage).takeIf { it >= 0 } ?: 0
    val visibleStages = if (isCompleted) {
        quest.stages
    } else {
        quest.stages.take(stageIndex + 1)
    }
    val stageSections = visibleStages.mapIndexed { index, questStage ->
        val stageCompleted = isCompleted || index < stageIndex
        val isCurrent = !isCompleted && index == stageIndex
        QuestStageDetailUi(
            id = questStage.id,
            title = questStage.title,
            description = questStage.description.takeIf { it.isNotBlank() },
            objectives = runtimeManager.journalTasks(questId, questStage, completedTasks, stageCompleted).map { task ->
                QuestObjectiveUi(
                    id = task.id,
                    text = task.text,
                    completed = (stageCompleted && !task.optional) || task.done || completedTasks.contains(task.id)
                )
            },
            stageIndex = index,
            current = isCurrent,
            completed = stageCompleted
        )
    }
    val summary = quest.summary.takeIf { it.isNotBlank() } ?: quest.description.takeIf { it.isNotBlank() } ?: ""
    val rewards = quest.rewards
        .filter { isCompleted || !it.showAfterCompletion }
        .map { formatQuestReward(it, inventoryService) }
    return QuestDetailUi(
        id = quest.id,
        title = quest.title,
        summary = summary,
        description = quest.description.takeIf { it.isNotBlank() },
        stageTitle = stage?.title,
        stageDescription = stage?.description,
        objectives = objectives,
        rewards = rewards,
        stageIndex = stageIndex,
        totalStages = quest.stages.size.coerceAtLeast(1),
        tracked = questState.trackedQuestId?.equals(questId, ignoreCase = true) == true,
        stages = stageSections,
        completed = isCompleted
    )
}

private fun formatQuestReward(reward: QuestReward, inventoryService: InventoryService): String {
    val amount = reward.amount ?: 0
    return when (reward.type.lowercase(Locale.getDefault())) {
        "xp" -> "+$amount XP"
        "credit", "credits" -> "+$amount credits"
        "item", "items" -> {
            val name = reward.itemId?.let { inventoryService.itemDisplayName(it) } ?: "Item"
            val quantity = reward.quantity ?: amount
            if (quantity > 1) "$quantity x $name" else name
        }
        else -> reward.itemId?.takeIf { it.isNotBlank() } ?: reward.type
    }
}

private fun sanitizeEnemyList(source: List<String>): List<String> =
    source.map { it.trim() }.filter { it.isNotEmpty() }

private fun sanitizeEnemyParties(raw: List<List<String>>?): List<List<String>>? {
    if (raw.isNullOrEmpty()) return null
    val sanitized = raw.map { sanitizeEnemyList(it) }
        .filter { it.isNotEmpty() }
        .take(MAX_ACTIVE_ENEMY_PARTIES_PER_ROOM)
    return sanitized.takeIf { it.isNotEmpty() }
}

private fun normalizeRoomEnemies(room: Room): Room {
    val parties = sanitizeEnemyParties(room.enemyParties)
    val singles = sanitizeEnemyList(room.enemies)
    return when {
        parties != null -> room.copy(enemyParties = parties, enemies = parties.flatten())
        singles != room.enemies -> room.copy(enemies = singles)
        else -> room
    }
}

private fun roomEnemyParties(room: Room): List<List<String>> {
    val parties = sanitizeEnemyParties(room.enemyParties)
    if (!parties.isNullOrEmpty()) return parties
    val singles = sanitizeEnemyList(room.enemies)
    return singles.map { listOf(it) }
}

private fun removeDefeatedEnemies(room: Room, historicalIds: List<String>): Room {
    val defeatedIds = when {
        room.id == "source_zeke_nightmare_node_scale_01" && historicalIds == listOf("manager_projection") -> listOf("review_clerk")
        room.id == "source_gh0st_nightmare_node_scale_01" && historicalIds == listOf("endless_war_echo") -> listOf("war_order_fragment")
        room.id == "source_orion_nightmare_node_scale_01" && historicalIds == listOf("silent_shore_wraith") -> listOf("tide_murmur")
        room.id == "source_echo_mines_node_scale_02" && historicalIds == listOf("source_shadow") -> listOf("source_shadow", "review_clerk")
        room.id == "deep_throne_room_scale_04" && historicalIds == listOf("compliance_avatar") ->
            listOf("boardroom_bailiff")
        room.id == "spire_archive_vault" && historicalIds == listOf("corporate_assassin") ->
            listOf("corporate_assassin", "concierge_relay")
        room.id == "spire_exec_lounge_scale_05" && historicalIds == listOf("aero_drone") ->
            listOf("riot_guard", "aero_drone")
        room.id == "spire_landing_pad_scale_01" && historicalIds == listOf("aero_drone") ->
            listOf("aero_drone", "concierge_relay")
        else -> com.example.starborn.domain.combat.FoundryEncounterCompatibility.creditedIds(room.id,
            com.example.starborn.domain.combat.World5EncounterCompatibility.creditedIds(room.id,
                com.example.starborn.domain.combat.World2EncounterCompatibility.creditedIds(room.id, historicalIds)))
    }
    val parties = roomEnemyParties(room)
    val targetIndex = parties.indexOfFirst { partiesMatch(it, defeatedIds) }
    val updatedParties = if (targetIndex >= 0) {
        parties.toMutableList().apply { removeAt(targetIndex) }
    } else {
        parties.map { party ->
            val remaining = party.toMutableList()
            defeatedIds.forEach { id ->
                val idx = remaining.indexOfFirst { candidate -> candidate == id }
                if (idx >= 0) {
                    remaining.removeAt(idx)
                }
            }
            remaining
        }.filter { it.isNotEmpty() }
    }
    val sanitized = sanitizeEnemyParties(updatedParties)
    return if (room.enemyParties != null) {
        room.copy(
            enemyParties = sanitized,
            enemies = sanitized?.flatten().orEmpty()
        )
    } else {
        room.copy(enemies = sanitized?.flatten().orEmpty())
    }
}

private fun partiesMatch(party: List<String>, defeatedIds: List<String>): Boolean {
    if (party.size != defeatedIds.size) return false
    val left = party.groupingBy { it }.eachCount()
    val right = defeatedIds.groupingBy { it }.eachCount()
    return left == right
}

private fun QuestJournalEntry.toUiSummary(): QuestSummaryUi = QuestSummaryUi(
    id = id,
    title = title,
    summary = summary,
    stageTitle = stageTitle,
    stageDescription = stageDescription,
    objectives = objectives.map { it.text },
    currentObjective = objectives.firstOrNull { !it.completed }?.text,
    completed = completed,
    stageIndex = stageIndex,
    totalStages = totalStages,
    objectiveItems = objectives.map { QuestObjectiveUi(id = it.id, text = it.text, completed = it.completed) }
)

private fun buildQuestSummariesFromSession(
    questIds: Set<String>,
    session: GameSessionState,
    completed: Boolean,
    questRepository: QuestRepository
): List<QuestSummaryUi> {
    return questIds.mapNotNull { questId ->
        val quest = questRepository.questById(questId) ?: return@mapNotNull null
        val stage = if (completed) {
            quest.stages.lastOrNull()
        } else {
            session.questStageById[quest.id]
                ?.let { stageId -> quest.stages.firstOrNull { it.id.equals(stageId, ignoreCase = true) } }
                ?: quest.stages.firstOrNull()
        }
        val stageIndex = stage?.let { quest.stages.indexOf(it).takeIf { index -> index >= 0 } } ?: 0
        val completedTaskIds = session.questTasksCompleted[questId].orEmpty()
        val visible = stage.visibleTasks(questId, completedTaskIds, session.completedMilestones, completed, session.roomId)
        val objectiveItems = visible.map { task ->
            QuestObjectiveUi(
                id = task.id,
                text = task.text,
                completed = completed || task.done || task.id in completedTaskIds
            )
        }
        QuestSummaryUi(
            id = quest.id,
            title = quest.title,
            summary = quest.summary.takeIf { it.isNotBlank() }
                ?: quest.description.takeIf { it.isNotBlank() }
                ?: "",
            stageTitle = stage?.title,
            stageDescription = stage?.description?.takeIf { it.isNotBlank() },
            objectives = visible.map { it.text },
            currentObjective = visible.firstOrNull {
                !completed && !it.optional && !it.done && it.id !in completedTaskIds
            }?.text,
            completed = completed,
            stageIndex = stageIndex,
            totalStages = quest.stages.size,
            objectiveItems = objectiveItems
        )
    }
}

private fun QuestLogEntry.toUiEntry(questRepository: QuestRepository): QuestLogEntryUi {
    val quest = questRepository.questById(questId)
    val stage = stageId?.let { id -> quest?.stages?.firstOrNull { it.id == id } }
    val resolvedTitle = questTitle ?: quest?.title
    return QuestLogEntryUi(
        questId = questId,
        message = message,
        stageId = stageId,
        stageTitle = stage?.title,
        timestamp = timestamp,
        type = type,
        questTitle = resolvedTitle
    )
}

private fun TutorialEntry.toUiPrompt(): TutorialPrompt = TutorialPrompt(this)

sealed interface ExplorationEvent {
    data class EnterCombat(val enemyIds: List<String>, val isAmbush: Boolean = false) : ExplorationEvent
    data class PlayCinematic(val sceneId: String) : ExplorationEvent
    data class ShowMessage(val message: String) : ExplorationEvent
    data class ShowToast(val id: String, val message: String) : ExplorationEvent
    data class RewardGranted(val reward: EventReward) : ExplorationEvent
    data class ItemGranted(val itemName: String, val quantity: Int) : ExplorationEvent
    data class XpGained(val amount: Int) : ExplorationEvent
    data class QuestAdvanced(val questId: String?) : ExplorationEvent
    data class QuestUpdated(val active: Set<String>, val completed: Set<String>) : ExplorationEvent
    data class RoomStateChanged(val roomId: String?, val stateKey: String, val value: Boolean) : ExplorationEvent
    data class SpawnEncounter(val encounterId: String?, val roomId: String?) : ExplorationEvent
    data class BeginNode(val roomId: String?) : ExplorationEvent
    data class TutorialRequested(val sceneId: String?, val context: String?) : ExplorationEvent
    data class GroundItemSpawned(val roomId: String?, val itemId: String, val quantity: Int, val message: String) : ExplorationEvent
    data class RoomSearchUnlocked(val roomId: String?, val note: String?) : ExplorationEvent
    data class ItemUsed(val result: ItemUseResult, val message: String? = null) : ExplorationEvent
    data class RestRecoveredMember(
        val id: String,
        val name: String,
        val portraitPath: String?,
        val hpBefore: Int,
        val maxHp: Int
    ) {
        val restoredHp: Int get() = (maxHp - hpBefore).coerceAtLeast(0)
        val alreadyFull: Boolean get() = hpBefore >= maxHp
    }
    data class RestRecovered(
        val restoredHp: Int,
        val partySize: Int,
        val alreadyFull: Boolean,
        val message: String? = null,
        val title: String = "A Moment of Shelter",
        val members: List<RestRecoveredMember> = emptyList()
    ) : ExplorationEvent
    data class OpenTinkering(val sourceId: String?, val recipeId: String? = null) : ExplorationEvent
    data class OpenCooking(val sourceId: String?) : ExplorationEvent
    data class OpenFishing(val zoneId: String?) : ExplorationEvent
    data class OpenArcade(val cabinetId: String) : ExplorationEvent
    data class OpenShop(val shopId: String) : ExplorationEvent
    data class CombatOutcome(
        val outcome: CombatResultPayload.Outcome,
        val enemyIds: List<String>,
        val message: String
    ) : ExplorationEvent
    data class AudioCommands(val commands: List<AudioCommand>) : ExplorationEvent
    data class AudioSettingsChanged(
        val musicVolume: Float,
        val sfxVolume: Float,
        val voiceVolume: Float
    ) : ExplorationEvent
    data class TriggerVisualFx(val fxId: String, val message: String? = null) : ExplorationEvent
    data object ReturnToHub : ExplorationEvent
}

private fun Any?.asStringOrNull(): String? = when (this) {
    null -> null
    is String -> this
    is Number -> toString()
    else -> this.toString()
}

fun markContainingNodeVisited(
    roomId: String?,
    nodeIdByRoomId: Map<String, String>,
    sessionStore: GameSessionStore
) {
    val nodeId = roomId?.let(nodeIdByRoomId::get) ?: return
    if (nodeId !in sessionStore.state.value.visitedNodes) {
        sessionStore.visitNode(nodeId)
    }
}

private fun Any?.asListOrNull(): List<String>? = when (this) {
    is List<*> -> this.mapNotNull {
        when (it) {
            is String -> it.takeIf { value -> value.isNotBlank() }
            is Number -> it.toString()
            else -> null
        }
    }
    else -> null
}
