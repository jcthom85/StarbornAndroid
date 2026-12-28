package com.example.starborn.desktop

import com.example.starborn.domain.session.SessionSaveRepository

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.AssetProvider
import com.example.starborn.core.platform.AudioDriver
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.*
import com.example.starborn.data.repository.*
import com.example.starborn.domain.audio.AudioBindings
import com.example.starborn.domain.audio.AudioCatalog
import com.example.starborn.domain.audio.AudioRouter
import com.example.starborn.domain.audio.VoiceoverController
import com.example.starborn.domain.cinematic.CinematicCoordinator
import com.example.starborn.domain.cinematic.CinematicService
import com.example.starborn.domain.combat.CombatEngine
import com.example.starborn.domain.combat.EncounterCoordinator
import com.example.starborn.domain.combat.StatusRegistry
import com.example.starborn.domain.crafting.CraftingService
import com.example.starborn.domain.dialogue.DialogueConditionEvaluator
import com.example.starborn.domain.dialogue.DialogueService
import com.example.starborn.domain.dialogue.DialogueTriggerHandler
import com.example.starborn.domain.dialogue.isDialogueConditionMet
import com.example.starborn.domain.dialogue.handleDialogueTrigger
import com.example.starborn.domain.fishing.FishingService
import com.example.starborn.domain.fx.UiFxBus
import com.example.starborn.domain.inventory.InventoryService
import com.example.starborn.domain.leveling.LevelingData
import com.example.starborn.domain.leveling.LevelingManager
import com.example.starborn.domain.leveling.ProgressionData
import com.example.starborn.domain.milestone.MilestoneRuntimeManager
import com.example.starborn.domain.model.GameEvent
import com.example.starborn.domain.model.MilestoneEffects
import com.example.starborn.domain.prompt.UIPromptManager
import com.example.starborn.domain.quest.QuestRuntimeManager
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.domain.session.GameSessionStore
import com.example.starborn.domain.telemetry.LocalPlaytestTelemetry
import com.example.starborn.domain.theme.EnvironmentThemeManager
import com.example.starborn.domain.tutorial.TutorialRuntimeManager
import com.example.starborn.domain.tutorial.TutorialScriptRepository
import com.example.starborn.ui.events.UiEventBus
import com.example.starborn.feature.arcade.domain.ArcadeService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.delay
import com.example.starborn.domain.session.SessionInventoryBridge
import com.example.starborn.domain.session.migrateOpeningNarrativeState
import com.example.starborn.domain.session.migrateCrewProgressionState
import java.io.File

/**
 * Service container for Desktop (Windows) environment.
 */
class DesktopAppServices(
    val saveDirectory: File = defaultSaveDirectory(),
    audioDriverOverride: AudioDriver? = null,
    gamepadServiceOverride: DesktopGamepadService? = null
) {
    val gamepadService: DesktopGamepadService = gamepadServiceOverride ?: DesktopGamepadService()
    init {
        saveDirectory.mkdirs()
    }

    val isDebugEnabled: Boolean = System.getProperty("starborn.debug") == "true" || System.getenv("STARBORN_DEBUG") == "true"

    val assetProvider: AssetProvider = DesktopAssetProvider()
    val moshi = MoshiProvider.instance
    val assetReader = AssetJsonReader(assetProvider, moshi)

    val worldDataSource = WorldAssetDataSource(assetReader)
    val characterDefinitions by lazy { worldDataSource.loadCharacters().associateBy { it.id } }
    val enemyDefinitions by lazy { worldDataSource.loadEnemies().associateBy { it.id } }
    private val baseSkillDefinitions by lazy { worldDataSource.loadSkills(0) }
    val skillDefinitions: Map<String, com.example.starborn.domain.model.Skill> get() {
        val state = sessionStore.state.value
        val crew = com.example.starborn.domain.leveling.CrewBuildPrototype
        return (baseSkillDefinitions + if (crew.isEnabled(state)) crew.skills else emptyList())
            .map { crew.tune(it, state) }.associateBy { it.id }
    }
    val roomDefinitions by lazy { worldDataSource.loadRooms().associateBy { it.id } }
    fun roomTitle(id: String): String = roomDefinitions[id]?.title ?: id
    val worldDefinitions by lazy { worldDataSource.loadWorlds().associateBy { it.id } }
    val themeDataSource = ThemeAssetDataSource(assetReader)
    val themeStyleDataSource = ThemeStyleAssetDataSource(assetReader)
    val dialogueDataSource = DialogueAssetDataSource(assetReader)
    val eventDataSource = EventAssetDataSource(assetReader)
    val itemRepository = ItemRepository(ItemAssetDataSource(assetReader))
    val craftingDataSource = CraftingAssetDataSource(assetReader)
    val cinematicDataSource = CinematicAssetDataSource(assetReader, moshi)
    val shopDataSource = ShopAssetDataSource(assetReader)
    val fishingDataSource = FishingAssetDataSource(assetReader)
    val milestoneDataSource = MilestoneAssetDataSource(assetReader)

    val questRepository = QuestRepository(QuestAssetDataSource(assetReader)).apply { load() }
    val shopRepository = ShopRepository(shopDataSource).apply { load() }
    val milestoneRepository = MilestoneRepository(milestoneDataSource).apply { load() }
    val themeRepository = ThemeRepository(themeDataSource, themeStyleDataSource).apply { load() }
    val environmentThemeManager = EnvironmentThemeManager(themeRepository)

    val inventoryService = InventoryService(itemRepository).apply { loadItems() }
    val sessionStore = GameSessionStore().apply {
        configureRestoredHpCeilings { state ->
            val nodes = worldDataSource.loadSkillNodes(state.progressionPrototypeVersion)
            worldDataSource.loadCharacters().associate { player -> player.id to
                com.example.starborn.domain.combat.PartyHealth.maxHp(player, state, inventoryService::catalogItem, nodes) }
        }
    }
    private val inventoryBridge = SessionInventoryBridge(sessionStore, inventoryService)
    val arcadeService = ArcadeService(sessionStore, inventoryService)

    val playtestTelemetry = LocalPlaytestTelemetry(File(saveDirectory, "playtest")).apply {
        startSession("desktop_app_launch")
    }

    val events: List<GameEvent> = eventDataSource.loadEvents()
    val statusRegistry = StatusRegistry(worldDataSource.loadStatuses())
    val craftingService = CraftingService(
        craftingDataSource, inventoryService, sessionStore,
        characters = { characterDefinitions },
        skillNodes = worldDataSource::loadSkillNodes,
        statuses = statusRegistry,
        ingredientSources = com.example.starborn.domain.crafting.IngredientSourceLookup(
            worldDataSource, fishingDataSource, shopRepository, itemRepository
        )
    )
    private val schematicNames by lazy { craftingDataSource.loadTinkeringRecipes().associate { it.id to it.name } }
    fun contentName(id: String): String = statusRegistry.definition(id)?.let { it.displayName ?: it.name }
        ?: schematicNames[id] ?: itemRepository.findItem(id)?.name ?: id
    val combatEngine = CombatEngine(statusRegistry = statusRegistry)
    val encounterCoordinator = EncounterCoordinator()
    val levelingManager = LevelingManager(worldDataSource.loadLevelingData() ?: LevelingData())
    val progressionData: ProgressionData = worldDataSource.loadProgressionData() ?: ProgressionData()

    val cinematicService = CinematicService(cinematicDataSource)
    val cinematicCoordinator = CinematicCoordinator(cinematicService)

    val audioBindings: AudioBindings = assetReader.readObject<AudioBindings>("audio_bindings.json") ?: AudioBindings()
    val audioCatalog: AudioCatalog = assetReader.readObject<AudioCatalog>("audio_catalog.json") ?: AudioCatalog()
    val audioDriver: AudioDriver = audioDriverOverride ?: DesktopAudioDriver(assetProvider)
    val audioRouter = AudioRouter(audioBindings, audioCatalog)

    val uiFxBus = UiFxBus()
    val uiEventBus = UiEventBus()
    val questPresentations = com.example.starborn.ui.events.QuestPresentationState()
    val promptManager = UIPromptManager()

    val fishingService = FishingService(fishingDataSource, inventoryService, sessionStore = sessionStore, craftingService = craftingService)
    val tutorialScripts = TutorialScriptRepository(assetReader)
    val userSettingsStore = DesktopUserSettingsStore(saveDirectory)
    val saveManager = DesktopSaveManager(saveDirectory) { id ->
        worldDataSource.loadRooms().firstOrNull { it.id == id }?.title ?: id
    }

    @Volatile private var sessionActive = false
    private var lastAutosaveAt = 0L
    var playIntroOnStart: Boolean = false
        private set

    private val runtimeScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val voiceoverController = VoiceoverController(
        audioRouter = audioRouter,
        dispatchCommands = { audioDriver.executeAll(it) },
        scope = runtimeScope,
        dispatcher = Dispatchers.Default
    )

    val questRuntimeManager = QuestRuntimeManager(questRepository, sessionStore, runtimeScope, uiEventBus)
    val milestoneManager = MilestoneRuntimeManager(
        milestoneRepository,
        sessionStore,
        promptManager,
        runtimeScope,
        ::applyMilestoneEffects
    )
    val tutorialManager = TutorialRuntimeManager(sessionStore, promptManager, tutorialScripts, runtimeScope)

    private var dialogueTriggerListener: ((String) -> Boolean)? = null

    val dialogueService: DialogueService = DialogueService(
        dialogueDataSource.loadDialogue(),
        DialogueConditionEvaluator { condition ->
            com.example.starborn.domain.dialogue.isDialogueConditionMet(condition, sessionStore.state.value, inventoryService)
        },
        DialogueTriggerHandler { trigger ->
            if (dialogueTriggerListener?.invoke(trigger) != true) {
                com.example.starborn.domain.dialogue.handleDialogueTrigger(
                    trigger = trigger,
                    sessionStore = sessionStore,
                    questRuntimeManager = questRuntimeManager,
                    inventoryService = inventoryService,
                    onMilestoneSet = { milestone: String ->
                        milestoneManager.handleMilestone(milestone, null)
                        milestoneManager.applyEffectsFor(milestone)
                    }
                )
            }
        }
    )

    private var explorationInstance: com.example.starborn.feature.exploration.viewmodel.ExplorationController? = null
    private var explorationAudioJob: kotlinx.coroutines.Job? = null
    private val bootstrapCinematics = mutableListOf<String>()
    private val bootstrapActions = mutableListOf<String>()
    var activeFishingZone: String? = null
    var activeArcadeCabinet: String? = null
    var pendingBenchRecipe: String? = null
    var openTinkeringOnNextFieldKit = false

    private val runtimeSaves = object : SessionSaveRepository {
        override suspend fun slotInfos() = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { (SessionSaveRepository.MANUAL_SLOTS).map { it to saveManager.slotInfo(it) } }
        override suspend fun save(slot: Int) {
            val snapshot = inventoryBridge.snapshot()
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                check(saveManager.saveGame(slot, snapshot)) { saveManager.lastError.value.orEmpty() }
            }
        }
        override suspend fun load(slot: Int) = loadSlot(slot, resetRuntime = false)
        override suspend fun quickSave(): Boolean {
            val snapshot = inventoryBridge.snapshot()
            return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { saveManager.saveGame(-1, snapshot) }
        }
        override suspend fun loadQuickSave() = loadSlot(-1, resetRuntime = false)
        override suspend fun quickSaveInfo() = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { saveManager.slotInfo(-1) }
        override suspend fun clearQuickSave() = clear(-1)
        override suspend fun clearAutosave() = clear(0)
        override suspend fun clear(slot: Int) { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { check(saveManager.deleteSlot(slot)) } }
    }

    val exploration: com.example.starborn.feature.exploration.viewmodel.ExplorationController
        get() = explorationInstance ?: com.example.starborn.feature.exploration.viewmodel.ExplorationController(
            worldAssets = worldDataSource, sessionStore = sessionStore, dialogueService = dialogueService,
            inventoryService = inventoryService, craftingService = craftingService,
            cinematicCoordinator = cinematicCoordinator, questRepository = questRepository,
            questRuntimeManager = questRuntimeManager, milestoneManager = milestoneManager,
            audioRouter = audioRouter, voiceoverController = voiceoverController,
            shopRepository = shopRepository, themeRepository = themeRepository,
            environmentThemeManager = environmentThemeManager, levelingManager = levelingManager,
            tutorialManager = tutorialManager, promptManager = promptManager, fishingService = fishingService,
            saveRepository = runtimeSaves, encounterCoordinator = encounterCoordinator,
            userSettingsStore = userSettingsStore, eventDefinitions = events,
            bootstrapCinematics = bootstrapCinematics.toList(), bootstrapActions = bootstrapActions.toList(),
            parentScope = CoroutineScope(runtimeScope.coroutineContext + Dispatchers.Main.immediate),
            dialogueTriggerBinder = { dialogueTriggerListener = it },
            telemetry = playtestTelemetry
        ).also { controller ->
            explorationInstance = controller
            // One collector per controller, including controllers recreated by New Game / Load.
            explorationAudioJob = runtimeScope.launch(Dispatchers.Main.immediate, start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                controller.events.collect { event ->
                    when (event) {
                        is com.example.starborn.feature.exploration.viewmodel.ExplorationEvent.AudioCommands ->
                            audioDriver.executeAll(event.commands)
                        is com.example.starborn.feature.exploration.viewmodel.ExplorationEvent.ShowToast ->
                            uiEventBus.tryEmit(com.example.starborn.ui.events.UiEvent.ShowToast(event.id, event.message))
                        else -> Unit
                    }
                }
            }
            bootstrapCinematics.clear()
            bootstrapActions.clear()
            recoverMissedJedReward()
        }

    fun playTitleMusic() {
        // The title theme is an explicit cue, just as on Android; there is no main_menu room binding.
        audioDriver.executeAll(
            audioRouter.commandsForLayerOverride(com.example.starborn.domain.audio.AudioCueType.AMBIENT, stop = true) +
                audioRouter.commandsForLayerOverride(com.example.starborn.domain.audio.AudioCueType.MUSIC,
                    cueId = "music_title_theme", loop = true) +
                com.example.starborn.domain.audio.AudioCommand.Restore(com.example.starborn.domain.audio.AudioCueType.MUSIC, 0L)
        )
    }

    private fun recoverMissedJedReward() {
        val state = sessionStore.state.value
        if ("ms_w1_mq01_jed_talked" in state.completedMilestones &&
            "w1_mq01_receive_starter_kit" !in state.completedEvents) {
            dialogueTriggerListener?.invoke("player_action:w1_mq01_receive_starter_kit")
        }
    }

    private fun resetExploration() {
        questPresentations.clear()
        explorationAudioJob?.cancel()
        explorationAudioJob = null
        explorationInstance?.close()
        explorationInstance = null
        cinematicCoordinator.cancelAll()
        bootstrapCinematics.clear()
        bootstrapActions.clear()
    }

    fun hasExistingSave(): Boolean {
        return (SessionSaveRepository.ALL_SLOTS).any { saveManager.hasSave(it) }
    }

    fun completedGameForNewGamePlus(): GameSessionState? {
        sessionStore.state.value.takeIf { "ms_game_complete" in it.completedMilestones }?.let { return it }
        return (SessionSaveRepository.ALL_SLOTS).mapNotNull { saveManager.slotInfo(it) }
            .filter { "ms_game_complete" in it.state.completedMilestones }.maxByOrNull { it.savedAtMillis ?: 0L }?.state
    }

    fun startNewGamePlus(): Boolean {
        val previous = completedGameForNewGamePlus() ?: return false
        if (!startNewGame()) return false
        val seed = com.example.starborn.domain.session.GameBootstrap.newGamePlus(worldDataSource.loadCharacters(), itemRepository.allItems().toList(), previous)
        inventoryBridge.restore(seed.migrateOpeningNarrativeState().migrateCrewProgressionState())
        sessionStore.resetQuestProgress()
        questRuntimeManager.resetAll()
        sessionStore.startQuest(com.example.starborn.domain.session.GameBootstrap.startingQuest, track = true)
        sessionStore.setQuestStage(com.example.starborn.domain.session.GameBootstrap.startingQuest, com.example.starborn.domain.session.GameBootstrap.startingStage)
        saveManager.saveGame(0, inventoryBridge.snapshot())
        return true
    }

    fun startNewGame(debugFullInventory: Boolean = false, novaPrototype: Boolean = java.lang.Boolean.getBoolean("starborn.novaPrototype")): Boolean {
        // Keep the named argument for existing workbenches; all new games now use crew rules.
        sessionActive = false
        resetExploration()
        resetSessionMusic()
        lastAutosaveAt = System.currentTimeMillis()
        promptManager.discardMatching { true }
        tutorialManager.cancelAllScheduled()
        milestoneManager.clearHistory()

        val players = runCatching { worldDataSource.loadCharacters() }.getOrNull().orEmpty()
        val seedState = com.example.starborn.domain.session.GameBootstrap.newGame(players, itemRepository.allItems().toList(), debugFullInventory)
        val party = seedState.partyMembers
        val baseLevel = seedState.playerLevel
        inventoryBridge.restore(seedState.migrateOpeningNarrativeState().migrateCrewProgressionState())
        sessionStore.resetTutorialProgress()
        sessionStore.resetQuestProgress()
        if (debugFullInventory) {
            inventoryService.restore(itemRepository.allItems().associate { it.id to 99 })
            sessionStore.addCredits(50_000)
        }
        com.example.starborn.domain.session.GameBootstrap.startingSkills(party, players, progressionData, baseLevel,
            worldDataSource.loadSkills(), debugFullInventory).forEach(sessionStore::unlockSkill)
        questRuntimeManager.resetAll()
        sessionStore.startQuest(com.example.starborn.domain.session.GameBootstrap.startingQuest, track = true)
        sessionStore.setQuestStage(com.example.starborn.domain.session.GameBootstrap.startingQuest, com.example.starborn.domain.session.GameBootstrap.startingStage)

        sessionActive = true
        playIntroOnStart = true
        when {
            cinematicService.scene("intro_prologue") != null -> bootstrapCinematics.add("intro_prologue")
            cinematicService.scene("new_game_intro") != null -> bootstrapCinematics.add("new_game_intro")
        }
        bootstrapActions.add("new_game_spawn_player_and_fade")
        saveManager.saveGame(0, inventoryBridge.snapshot(), "Nova's Bunk")
        return true
    }

    fun startDebugScenario(scenarioId: String): Boolean {
        val checkpointId = com.example.starborn.domain.leveling.CrewBuildPrototype.checkpointScenarios[scenarioId]
        if (checkpointId != null) {
            if (!java.lang.Boolean.getBoolean("starborn.novaPrototype") && !com.example.starborn.domain.leveling.CrewBuildPrototype.isEnabled(sessionStore.state.value)) return false
            val snapshot = worldDataSource.loadCrewPlaytestCheckpoint(checkpointId) ?: return false
            resetExploration()
            cinematicCoordinator.cancelAll()
            tutorialManager.cancelAllScheduled()
            promptManager.discardMatching { true }
            encounterCoordinator.clear()
            inventoryBridge.restore(snapshot)
            sessionActive = false
            playIntroOnStart = false
            return true
        }
        if (scenarioId in setOf(com.example.starborn.domain.leveling.NovaBuildPrototype.SCENARIO, com.example.starborn.domain.leveling.CrewBuildPrototype.SCENARIO)) {
            // Interactive prototype launches must use the separate prototype save directory.
            return java.lang.Boolean.getBoolean("starborn.novaPrototype") && startNewGame(novaPrototype = true)
        }
        if (scenarioId == com.example.starborn.debug.DebugSetpieceScenarios.INTRO) {
            return startNewGame()
        }
        com.example.starborn.debug.DebugSetpieceScenarios.checkpoint(scenarioId, worldDataSource)?.let { checkpoint ->
            resetExploration()
            cinematicCoordinator.cancelAll()
            tutorialManager.cancelAllScheduled()
            promptManager.discardMatching { true }
            encounterCoordinator.clear()
            inventoryBridge.restore(checkpoint)
            sessionActive = false
            playIntroOnStart = false
            return true
        }
        val scenario = com.example.starborn.feature.mainmenu.DebugScenarioCatalog.scenarios.firstOrNull { it.id == scenarioId } ?: return false
        val hubs = worldDataSource.loadHubs()
        val nodes = worldDataSource.loadHubNodes()
        val startingRoom = desktopDebugRooms[scenarioId]
            ?: hubs.firstOrNull { it.id == scenarioId }?.let { hub -> nodes.firstOrNull { it.hubId == hub.id }?.entryRoom }
            ?: return false
        if (startingRoom !in roomDefinitions) return false
        val node = nodes.firstOrNull { startingRoom == it.entryRoom || startingRoom in it.rooms }
        val hub = hubs.firstOrNull { it.id == node?.hubId }
            ?: if (scenarioId == "weather_lab") hubs.firstOrNull { it.id == "hub_1_homestead" } else null
        if (hub == null) return false
        val worldId = hub.worldId
        val hubId = hub.id
        val party = when (worldId) {
            "world_6", "world_5", "world_4" -> listOf("nova", "zeke", "orion", "gh0st")
            "world_3" -> listOf("nova", "zeke", "orion")
            "world_2" -> if (scenarioId in listOf("w2_hunter_canopy", "w2_source_gate", "w2_astra_repair")) listOf("nova", "zeke", "orion") else listOf("nova", "zeke")
            else -> if (scenarioId == "tut_party_combat") listOf("nova", "zeke") else listOf("nova")
        }
        val level = when (worldId) {
            "world_6" -> 25
            "world_5" -> 20
            "world_4" -> 15
            "world_3" -> 10
            "world_2" -> 5
            else -> 2
        }

        sessionActive = false
        resetExploration()
        val initialState = GameSessionState(
            worldId = worldId,
            hubId = hubId,
            roomId = startingRoom,
            playerId = party.firstOrNull() ?: "nova",
            playerLevel = level,
            partyMembers = party,
            partyMemberLevels = party.associateWith { level },
            partyMemberXp = party.associateWith { 0 },
            partyMemberHp = party.associateWith { characterDefinitions[it]?.hp ?: 100 },
            playerCredits = 500,
            unlockedWeapons = setOf("mining_pistol", "nova_laser_blaster", "zeke_shock_fists", "orion_prism_focus", "gh0st_whisperblade"),
            unlockedArmors = setOf("nova_flux_liner", "zeke_surge_harness", "orion_channeler_mantle", "gh0st_phaseweave_jacket"),
            equippedWeapons = party.mapNotNull { id -> com.example.starborn.domain.session.GameBootstrap.defaultWeapons[id]?.let { id to it } }.toMap(),
            equippedArmors = party.mapNotNull { id -> com.example.starborn.domain.session.GameBootstrap.defaultArmors[id]?.let { id to it } }.toMap()
        )
        inventoryBridge.restore(initialState.migrateOpeningNarrativeState().migrateCrewProgressionState())
        node?.let { sessionStore.visitNode(it.id) }
        inventoryService.addItem("medkit", 5)
        sessionActive = false
        playIntroOnStart = false
        return true
    }

    private fun resetSessionMusic() {
        audioDriver.executeAll(audioRouter.reset())
        audioDriver.resetMusicPlayback()
    }

    fun loadSlot(slotIndex: Int, resetRuntime: Boolean = true): Boolean {
        val loaded = saveManager.loadGame(slotIndex) ?: return false
        resetSessionMusic()
        if (resetRuntime) resetExploration()
        sessionActive = false
        lastAutosaveAt = System.currentTimeMillis()
        promptManager.discardMatching { true }
        tutorialManager.cancelAllScheduled()
        inventoryBridge.restore(loaded)
        if (explorationInstance != null) recoverMissedJedReward()
        sessionActive = true
        playIntroOnStart = false
        return true
    }

    init {
        gamepadService.hapticsEnabled = false // Wait for the saved preference before the first pulse.
        (audioDriver as? DesktopAudioDriver)?.let {
            it.onHaptic = gamepadService::rumbleForCue
            it.onPulse = gamepadService::rumblePattern
        }
        runtimeScope.launch(Dispatchers.Main.immediate, start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
            uiEventBus.events.collect { questPresentations.accept(it) }
        }
        runtimeScope.launch(Dispatchers.IO) {
            userSettingsStore.settings.collectLatest { settings ->
                gamepadService.hapticsEnabled = !settings.disableHaptics
                (audioDriver as? DesktopAudioDriver)?.setMasterGain(settings.masterVolume)
                audioDriver.setUserGain(com.example.starborn.domain.audio.AudioCueType.MUSIC, settings.musicVolume)
                audioDriver.setUserGain(com.example.starborn.domain.audio.AudioCueType.AMBIENT, settings.ambienceVolume)
                audioDriver.setUserGain(com.example.starborn.domain.audio.AudioCueType.UI, settings.sfxVolume)
                audioDriver.setUserGain(com.example.starborn.domain.audio.AudioCueType.BATTLE, settings.sfxVolume)
                audioDriver.setUserGain(com.example.starborn.domain.audio.AudioCueType.VOICE, settings.voiceVolume)
            }
        }
        runtimeScope.launch(Dispatchers.IO) {
            sessionStore.state.collectLatest { state ->
                if (!sessionActive || state.worldId == null) return@collectLatest
                val remaining = (90_000 - (System.currentTimeMillis() - lastAutosaveAt)).coerceAtLeast(0)
                delay(remaining)
                if (sessionActive && saveManager.saveGame(0, inventoryBridge.snapshot())) {
                    lastAutosaveAt = System.currentTimeMillis()
                }
            }
        }
    }

    suspend fun setTutorialsEnabled(enabled: Boolean) {
        val activeExploration = explorationInstance
        if (activeExploration != null) {
            activeExploration.updateTutorialsEnabled(enabled)
        } else {
            if (!enabled) {
                tutorialManager.cancelAllTutorials()
            }
            userSettingsStore.setTutorialsEnabled(enabled)
        }
    }

    fun close() {
        val shouldSave = sessionActive
        sessionActive = false
        resetExploration()
        runtimeScope.cancel()
        if (shouldSave && sessionStore.state.value.worldId != null) {
            saveManager.saveGame(0, inventoryBridge.snapshot())
        }
        inventoryBridge.close()
        userSettingsStore.close()
        gamepadService.close()
        audioDriver.release()
    }

    private fun applyMilestoneEffects(effects: MilestoneEffects) {
        effects.unlockAbilities.orEmpty().forEach { abilityId ->
            sessionStore.unlockSkill(abilityId)
        }
        effects.unlockAreas.orEmpty().forEach { areaId ->
            sessionStore.unlockArea(areaId)
        }
        effects.unlockExits.orEmpty().forEach { exit ->
            sessionStore.unlockExit(exit.roomId, exit.direction)
        }
    }

    companion object {
        fun resolveSaveDirectory(
            appDataEnv: String? = System.getenv("APPDATA"),
            userHome: String = System.getProperty("user.home", "."),
            osName: String = System.getProperty("os.name", ""),
            xdgDataHome: String? = System.getenv("XDG_DATA_HOME")
        ): File {
            if (!appDataEnv.isNullOrBlank()) {
                return File(appDataEnv.trim(), "Starborn")
            }
            val normalizedOs = osName.lowercase()
            val looksLikeWindowsHome = userHome.contains(":\\") || normalizedOs.contains("win")
            return when {
                looksLikeWindowsHome -> File(userHome, ".starborn")
                normalizedOs.contains("mac") || normalizedOs.contains("darwin") ->
                    File(File(userHome, "Library/Application Support"), "Starborn")
                normalizedOs.contains("linux") || normalizedOs.contains("nix") || normalizedOs.contains("nux") -> {
                    val xdg = xdgDataHome?.trim()?.takeIf { it.isNotEmpty() }
                    if (xdg != null) File(xdg, "Starborn") else File(File(userHome, ".local/share"), "Starborn")
                }
                else -> File(userHome, ".starborn")
            }
        }

        fun migrateSaveDirectory(source: File, target: File): Boolean {
            if (source.canonicalPath == target.canonicalPath) return false
            if (!source.exists() || !source.isDirectory) return false
            val sourceFiles = source.listFiles() ?: return false
            if (sourceFiles.isEmpty()) return false

            // If target already has game files, avoid overwriting
            if (target.exists() && !target.listFiles().isNullOrEmpty()) return false

            target.mkdirs()
            return try {
                val copied = source.copyRecursively(target, overwrite = false)
                if (copied) {
                    println("[DesktopAppServices] Successfully migrated Starborn data from ${source.absolutePath} to ${target.absolutePath}")
                }
                copied
            } catch (e: Exception) {
                System.err.println("[DesktopAppServices] Failed to migrate save directory: ${e.message}")
                false
            }
        }

        fun defaultSaveDirectory(): File {
            val target = resolveSaveDirectory()
            if (java.lang.Boolean.getBoolean("starborn.novaPrototype")) return File(target, "nova-build-prototype")
            val legacy = File(System.getProperty("user.home", "."), ".starborn")
            migrateSaveDirectory(source = legacy, target = target)
            return target
        }
    }
}

