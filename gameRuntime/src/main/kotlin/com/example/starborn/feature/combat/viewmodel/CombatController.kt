package com.example.starborn.feature.combat.viewmodel

import com.example.starborn.domain.model.forEncounterRoom
import com.example.starborn.feature.combat.viewmodel.helpers.*
import com.example.starborn.data.assets.WorldAssetDataSource
import com.example.starborn.data.local.Theme
import com.example.starborn.data.repository.ThemeRepository
import com.example.starborn.domain.audio.AudioCommand
import com.example.starborn.domain.audio.AudioCueType
import com.example.starborn.domain.audio.AudioRouter
import com.example.starborn.domain.combat.CombatAction
import com.example.starborn.domain.combat.AuthoredEncounterRules
import com.example.starborn.domain.combat.EnemyPreparation
import com.example.starborn.domain.combat.TurnSlot
import com.example.starborn.domain.combat.CombatActionProcessor
import com.example.starborn.domain.combat.CombatAiWeights
import com.example.starborn.domain.combat.CombatEngine
import com.example.starborn.domain.combat.CombatFormulas
import com.example.starborn.domain.combat.CombatOutcome
import com.example.starborn.domain.combat.CombatPlaytestBridge
import com.example.starborn.domain.combat.CombatReward
import com.example.starborn.domain.combat.CombatSetup
import com.example.starborn.domain.combat.CombatSide
import com.example.starborn.domain.combat.CombatState
import com.example.starborn.domain.combat.ElementalAffinityRules
import com.example.starborn.domain.combat.ElementalStackRules
import com.example.starborn.domain.combat.EncounterCoordinator
import com.example.starborn.domain.combat.Combatant
import com.example.starborn.domain.combat.CombatantState
import com.example.starborn.domain.combat.CombatLogEntry
import com.example.starborn.domain.combat.CombatClarity
import com.example.starborn.domain.combat.CombatWeapon
import com.example.starborn.domain.combat.LootDrop
import com.example.starborn.domain.combat.ResistanceProfile
import com.example.starborn.domain.combat.StatBlock
import com.example.starborn.domain.combat.StatusEffect
import com.example.starborn.domain.combat.StatusRegistry
import com.example.starborn.domain.combat.WeaponAttack
import com.example.starborn.domain.inventory.InventoryEntry
import com.example.starborn.domain.inventory.InventoryService
import com.example.starborn.domain.inventory.ItemCatalog
import com.example.starborn.domain.inventory.GearRules
import com.example.starborn.domain.inventory.normalizeLootItemId
import com.example.starborn.domain.leveling.LevelUpSummary
import com.example.starborn.domain.leveling.LevelingManager
import com.example.starborn.domain.leveling.ProgressionData
import com.example.starborn.domain.leveling.SkillUnlockSummary
import com.example.starborn.domain.model.BuffEffect
import com.example.starborn.domain.model.Enemy
import com.example.starborn.domain.model.Item
import com.example.starborn.domain.model.Player
import com.example.starborn.domain.model.Room
import com.example.starborn.domain.model.Skill
import com.example.starborn.domain.model.SkillTreeNode
import com.example.starborn.domain.model.StatusDefinition
import com.example.starborn.domain.model.Drop
import com.example.starborn.domain.session.GameSessionStore
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.domain.theme.EnvironmentThemeManager
import com.example.starborn.domain.telemetry.NoOpPlaytestTelemetry
import com.example.starborn.domain.telemetry.PlaytestTelemetry
import com.example.starborn.domain.theme.defaultWeatherForEnvironment
import java.util.Locale
import com.example.starborn.domain.combat.CombatRandom
import com.example.starborn.domain.combat.DefaultCombatRandom
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID

enum class AttackLungeStyle {
    MELEE,
    RANGED,
    CAST,
    BUFF,
    ITEM,
    SNACK,
    MISS
}

class CombatController(
    worldAssets: WorldAssetDataSource,
    private val combatEngine: CombatEngine,
    private val statusRegistry: StatusRegistry,
    private val sessionStore: GameSessionStore,
    private val inventoryService: InventoryService,
    private val itemCatalog: ItemCatalog,
    private val levelingManager: LevelingManager,
    private val progressionData: ProgressionData,
    private val audioRouter: AudioRouter,
    private val themeRepository: ThemeRepository,
    private val environmentThemeManager: EnvironmentThemeManager,
    private val encounterCoordinator: EncounterCoordinator,
    enemyIds: List<String>,
    private val tutorialsEnabled: Boolean = true,
    private val telemetry: PlaytestTelemetry = NoOpPlaytestTelemetry,
    private val elapsedRealtime: () -> Long = { System.nanoTime() / 1_000_000 },
    private val random: CombatRandom = DefaultCombatRandom,
    parentScope: kotlinx.coroutines.CoroutineScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main.immediate),
    private val crewEncounterTempo: com.example.starborn.domain.combat.CrewEncounterTempo = com.example.starborn.domain.combat.CrewEncounterTempo()
) : AutoCloseable {
    val viewModelScope = kotlinx.coroutines.CoroutineScope(parentScope.coroutineContext + kotlinx.coroutines.SupervisorJob(parentScope.coroutineContext[kotlinx.coroutines.Job]))

    val player: Player?
    val playerParty: List<Player>
    private val activeEnemyDefinitions = mutableListOf<Enemy>()
    val enemies: List<Enemy> get() = activeEnemyDefinitions
    private val encounterEnemySlots: List<EncounterEnemySlot>
    private val enemyCatalog: Map<String, Enemy>

    private val playerSkillsById: Map<String, List<Skill>>
    private val playerDefaultSkillIds: Map<String, Set<String>>
    private val playerCombatants: List<Combatant>
    private val enemyCombatants: MutableList<Combatant>
    private val playerIdList: List<String>
    private val enemyIdList: MutableList<String>
    private val encounterEnemyIdList: List<String>
    private val bossCoreCombatantIds: Set<String>
    private val readyQueue = mutableListOf<String>()
    private val skillById: Map<String, Skill>
    private val skillNodesById: Map<String, SkillTreeNode>
    private val actionProcessor: CombatActionProcessor
    private val enemyAI: CombatEnemyAI
    private val tutorialTracker: CombatTutorialTracker
    private val aiWeights = CombatAiWeights() // Default configuration
    private val enemyCooldowns: MutableMap<String, Int> = mutableMapOf()
    private val enemyBrains: MutableMap<String, EnemyBrain> = mutableMapOf()
    private val enemyDefinitions: MutableMap<String, Enemy> = mutableMapOf()
    private val enemyActionHistory: MutableMap<String, ArrayDeque<String>> = mutableMapOf()
    private val enemySkillUsageCounts: MutableMap<String, Int> = mutableMapOf()
    private val playerCooldowns: MutableMap<String, Int> = mutableMapOf()
    private val skillUsageCounts: MutableMap<String, Int> = mutableMapOf()
    private val snackUsageCounts: MutableMap<String, Int> = mutableMapOf()
    private val snackCooldowns: MutableMap<String, Int> = mutableMapOf()
    private val combatFxEvents = MutableSharedFlow<CombatFxEvent>(extraBufferCapacity = 16)
    private var lastEnemyTargetId: String? = null
    val fxEvents: SharedFlow<CombatFxEvent> = combatFxEvents.asSharedFlow()
    private val pendingLevelUps = mutableListOf<LevelUpSummary>()
    val environmentId: String?
    val weatherId: String?
    val theme: Theme?
    val roomBackground: String?
    val locationTitle: String?
    val encounterTitle: String
    val encounterSourcePartyId: String?
    private val encounterIsAmbush: Boolean
    private val encounterIsPreemptive: Boolean
    val encounterRoomId: String?
    private val timedPromptLock = Any()
    private var timedPromptDeferred: CompletableDeferred<Boolean>? = null
    private val _timedPrompt = MutableStateFlow<TimedPromptState?>(null)
    val timedPrompt: StateFlow<TimedPromptState?> = _timedPrompt.asStateFlow()
    private val _awaitingAction = MutableStateFlow<String?>(null)
    val awaitingAction: StateFlow<String?> = _awaitingAction.asStateFlow()
    private fun setAwaitingAction(actorId: String?) {
        val previous = _awaitingAction.value
        if (previous == actorId) return
        _awaitingAction.value = actorId
        if (actorId != null) {
            atbMenuPaused = true
            if (actorId in playerIdList) {
                playUiCue("turn_start")
            }
        } else {
            atbMenuPaused = false
            if (!isAtbPaused()) {
                tryProcessEnemyTurns()
            }
        }
    }
    private val combatTextVerbosity = CombatTextVerbosity.STANDARD
    private var bannerSession: BannerSession? = null
    private val _combatBanner = MutableStateFlow<CombatBannerMessage?>(null)
    val combatBanner: StateFlow<CombatBannerMessage?> = _combatBanner.asStateFlow()
    private val _combatTutorial = MutableStateFlow<CombatTutorialState?>(null)
    val combatTutorial: StateFlow<CombatTutorialState?> = _combatTutorial.asStateFlow()
    private val _buildHint = MutableStateFlow<com.example.starborn.domain.tutorial.TutorialEntry?>(null)
    val buildHint: StateFlow<com.example.starborn.domain.tutorial.TutorialEntry?> = _buildHint.asStateFlow()

    fun dismissBuildHint() {
        val hint = _buildHint.value ?: return
        hint.key?.let(sessionStore::markTutorialCompleted)
        _buildHint.value = null
        if (!isAtbPaused()) tryProcessEnemyTurns()
    }
    val isOpMode: StateFlow<Boolean> = CombatPlaytestBridge.isOpModeFlow

    private val _state = MutableStateFlow<CombatState?>(null)
    val state: StateFlow<CombatState?> = _state.asStateFlow()
    val combatState: CombatState? get() = _state.value
    private var enemyTurnJob: Job? = null
    private var enemyTurnResumeJob: Job? = null
    private var enemyTurnsBlockedUntilMs: Long = 0L
    val encounterEnemyIds: List<String> get() = encounterEnemyIdList
    val enemyCombatantIds: List<String> get() = enemyIdList.toList()
    private val _selectedEnemies = MutableStateFlow<Set<String>>(emptySet())
    val selectedEnemies: StateFlow<Set<String>> = _selectedEnemies.asStateFlow()
    val weaknessKnowledge = sessionStore.state
    fun enemyTypeId(combatantId: String): String? = enemyDefinitions[combatantId]?.id
    private val _lungeActorId = MutableStateFlow<String?>(null)
    private var lungePauseActive = false
    private var lungeIntroJob: Job? = null
    val lungeActorId: StateFlow<String?> = _lungeActorId.asStateFlow()
    private val _lungeToken = MutableStateFlow(0L)
    val lungeToken: StateFlow<Long> = _lungeToken.asStateFlow()
    private val _lungeStyle = MutableStateFlow(AttackLungeStyle.MELEE)
    val lungeStyle: StateFlow<AttackLungeStyle> = _lungeStyle.asStateFlow()
    private val _missLungeActorId = MutableStateFlow<String?>(null)
    val missLungeActorId: StateFlow<String?> = _missLungeActorId.asStateFlow()
    private val _missLungeToken = MutableStateFlow(0L)
    val missLungeToken: StateFlow<Long> = _missLungeToken.asStateFlow()
    val inventory: StateFlow<List<InventoryEntry>> = inventoryService.state

    private val _atbMeters = MutableStateFlow<Map<String, Float>>(emptyMap())
    val atbMeters: StateFlow<Map<String, Float>> = _atbMeters.asStateFlow()
    private var atbJob: Job? = null
    private var atbMenuPaused: Boolean = false
    private var backgroundPaused: Boolean = false
    private val _inspectedEnemyId = MutableStateFlow<String?>(null)
    val inspectedEnemyId: StateFlow<String?> = _inspectedEnemyId.asStateFlow()

    fun inspectEnemy(enemyId: String) {
        val state = _state.value ?: return
        if (state.outcome != null || _timedPrompt.value != null || _combatTutorial.value != null || _buildHint.value != null) return
        if (enemyId !in enemyIdList || state.combatants[enemyId]?.isAlive != true) return
        _inspectedEnemyId.value = enemyId
        focusEnemyTarget(enemyId)
    }

    fun dismissEnemyInspection() {
        if (_inspectedEnemyId.value == null) return
        _inspectedEnemyId.value = null
        if (!isAtbPaused()) tryProcessEnemyTurns()
    }

    fun setBackgroundPaused(paused: Boolean) {
        backgroundPaused = paused
        if (!paused && !isAtbPaused()) tryProcessEnemyTurns()
    }
    private var atbAnimationPauses: Int = 0
    private var suppressMissLungeTargets: Set<String> = emptySet()
    private var lastShieldBlockCueAtMs: Long = 0L
    private var lastShieldBreakCueAtMs: Long = 0L
    private var lastStabilityBreakCueAtMs: Long = 0L
    private var lastErosionWarningCueAtMs: Long = 0L

    private fun isAtbPaused(): Boolean =
        _inspectedEnemyId.value != null || backgroundPaused || atbMenuPaused || atbAnimationPauses > 0 || _combatTutorial.value?.paused == true || _buildHint.value != null

    private fun clearCombatBanner() {
        bannerSession = null
        _combatBanner.value = null
    }

    private fun pauseAtbForAnimation() {
        atbAnimationPauses += 1
    }

    private fun resumeAtbForAnimation() {
        atbAnimationPauses = (atbAnimationPauses - 1).coerceAtLeast(0)
        if (!isAtbPaused()) {
            tryProcessEnemyTurns()
        }
    }

    private fun deferEnemyTurns(durationMs: Long) {
        if (durationMs <= 0L) return
        val resumeAtMs = currentTimeMs() + durationMs
        enemyTurnsBlockedUntilMs = maxOf(enemyTurnsBlockedUntilMs, resumeAtMs)
        scheduleEnemyTurnResume()
    }

    private fun scheduleEnemyTurnResume() {
        val remainingMs = enemyTurnsBlockedUntilMs - currentTimeMs()
        if (remainingMs <= 0L) {
            enemyTurnsBlockedUntilMs = 0L
            return
        }
        if (enemyTurnResumeJob?.isActive == true) return
        enemyTurnResumeJob = viewModelScope.launch {
            delay(remainingMs)
            enemyTurnResumeJob = null
            enemyTurnsBlockedUntilMs = 0L
            tryProcessEnemyTurns()
        }
    }

    private fun pauseForAttackAnimation(durationMs: Long = ATTACK_ANIMATION_PAUSE_MS) {
        pauseAtbForAnimation()
        viewModelScope.launch {
            delay(durationMs)
            resumeAtbForAnimation()
        }
    }

    private fun shouldPauseForAttackAnimation(action: CombatAction): Boolean {
        return when (action) {
            is CombatAction.BasicAttack -> true
            is CombatAction.SkillUse -> {
                val skill = skillById[action.skillId]
                skill == null || !isSupportTaggedSkill(skill)
            }
            is CombatAction.ItemUse -> isDamageItem(action.itemId)
            is CombatAction.SnackUse -> isDamageItem(action.snackItemId)
            is CombatAction.Defend,
            is CombatAction.Flee -> false
        }
    }

    private fun isDamageItem(itemId: String): Boolean {
        val effect = itemCatalog.findItem(itemId)?.effect ?: return false
        return effect.damage?.let { it > 0 } == true
    }

    private fun isSupportTaggedSkill(skill: Skill): Boolean {
        val supportType = skill.type.equals("support", true) || skill.type.equals("heal", true)
        if (supportType) return true
        return skill.combatTags.orEmpty().any { tag ->
            when (tag.trim().lowercase(Locale.getDefault())) {
                "support", "heal", "buff" -> true
                else -> false
            }
        }
    }

    init {
        itemCatalog.load()
        val players = worldAssets.loadCharacters()
        val prototypeEncounter = enemyIds.any { it.startsWith("prototype_") }
        val allEnemies = worldAssets.loadEnemies() + if (prototypeEncounter) worldAssets.loadCombatPrototypeEnemies() else emptyList()
        enemyCatalog = allEnemies.associateBy { it.id }
        val progression = sessionStore.state.value
        val allSkills = (worldAssets.loadSkills(progression.progressionPrototypeVersion) +
            if (prototypeEncounter) worldAssets.loadCombatPrototypeSkills() else emptyList()).map {
            com.example.starborn.domain.leveling.CrewBuildPrototype.tune(it, progression)
        }
        val rooms = worldAssets.loadRooms()

        sessionStore.checkpointBattle()
        val sessionSnapshot = sessionStore.state.value
        val equippedItemsSnapshot = sessionSnapshot.equippedItems
        val equippedWeaponsSnapshot = sessionSnapshot.equippedWeapons
        val equippedArmorsSnapshot = sessionSnapshot.equippedArmors
        val partyIds = sessionSnapshot.partyMembers
        val resolvedParty = (if (partyIds.isEmpty()) players.take(1) else partyIds.mapNotNull { id ->
            players.find { it.id == id }
        }).ifEmpty { players.take(1) }

        playerParty = resolvedParty.toList()
        player = playerParty.firstOrNull()
        playerDefaultSkillIds = playerParty.associate { member -> member.id to member.skills.toSet() }
        val pendingEncounter = encounterCoordinator.consumePendingEncounter()
        encounterSourcePartyId = pendingEncounter?.sourcePartyId
        encounterIsAmbush = pendingEncounter?.isAmbush == true
        encounterIsPreemptive = pendingEncounter?.isPreemptive == true && !encounterIsAmbush
        val pendingSlots = pendingEncounter?.enemies.orEmpty()
        val requestedSlots = enemyIds
            .mapIndexedNotNull { index, id ->
                val canonicalId = id.takeIf { it.isNotBlank() } ?: return@mapIndexedNotNull null
                val enemy = allEnemies.find { it.id == canonicalId } ?: return@mapIndexedNotNull null
                val overrides = pendingSlots.getOrNull(index)?.takeIf { it.enemyId == canonicalId }
                EncounterEnemySlot(
                    canonicalId = canonicalId,
                    enemy = crewEncounterTempo.apply(enemy.copy(
                        xpReward = overrides?.xpReward ?: enemy.xpReward,
                        creditReward = overrides?.creditReward ?: enemy.creditReward,
                        apReward = overrides?.apReward ?: enemy.apReward).forEncounterRoom(sessionSnapshot.roomId),
                        sessionSnapshot.roomId, sessionSnapshot.progressionPrototypeVersion),
                    hp = overrides?.hp,
                    vitality = overrides?.vitality,
                    stability = overrides?.stability,
                    overrideDrops = overrides?.overrideDrops,
                    extraDrops = overrides?.extraDrops.orEmpty()
                )
            }
        encounterEnemyIdList = requestedSlots.map { it.canonicalId }
        val slots = requestedSlots.flatMap { slot ->
            // Room and victory receipts name the chassis. Its systems exist only in combat.
            val parts = slot.enemy.authored?.linkedActions?.values.orEmpty().distinct()
                .filterNot { it in encounterEnemyIdList }
                .mapNotNull { id -> enemyCatalog[id]?.let { EncounterEnemySlot(id, it) } }
            listOf(slot) + parts
        }
        encounterEnemySlots = slots
        activeEnemyDefinitions.addAll(slots.map { it.enemy })

        val currentRoomId = sessionSnapshot.roomId
        encounterRoomId = currentRoomId
        val currentRoom: Room? = currentRoomId?.let { id -> rooms.firstOrNull { it.id == id } }
        environmentId = currentRoom?.env
        weatherId = currentRoom?.weather ?: defaultWeatherForEnvironment(currentRoom?.env)
        theme = environmentId?.let { themeRepository.getTheme(it) }
        roomBackground = currentRoom?.backgroundImage
        locationTitle = currentRoom?.title
        environmentThemeManager.apply(environmentId, weatherId)

        playerSkillsById = playerParty.associate { member ->
            member.id to allSkills.filter { it.character == member.id }
        }

        skillById = allSkills.associateBy { it.id }
        skillNodesById = worldAssets.loadSkillNodes(progression.progressionPrototypeVersion)

        val activeMeal = sessionSnapshot.activeMealBuff
        playerCombatants = playerParty.map {
            it.toCombatant(
                equippedItemsSnapshot,
                equippedWeaponsSnapshot,
                equippedArmorsSnapshot,
                activeMeal
            )
        }
        val duplicateCounts = slots.groupingBy { it.canonicalId }.eachCount()
        val instanceCounters = mutableMapOf<String, Int>()
        val isMasterProtocol = "ms_master_protocol_active" in sessionSnapshot.completedMilestones
        enemyCombatants = encounterEnemySlots.map { slot ->
            val canonicalId = slot.canonicalId
            val enemy = slot.enemy
            val nextIndex = instanceCounters.getOrDefault(canonicalId, 0) + 1
            instanceCounters[canonicalId] = nextIndex
            val requireSuffix = (duplicateCounts[canonicalId] ?: 0) > 1
            val instanceId = if (requireSuffix) "${canonicalId}#$nextIndex" else canonicalId
            enemyDefinitions[instanceId] = enemy
            val baseHp = slot.hp ?: enemy.hp
            val finalHp = if (isMasterProtocol) (baseHp * 1.35).toInt() else slot.hp
            val finalVit = if (isMasterProtocol) slot.vitality?.let { (it * 1.25).toInt() } else slot.vitality
            enemy.toCombatant(
                combatantId = instanceId,
                hpOverride = finalHp,
                vitalityOverride = finalVit,
                stabilityOverride = slot.stability
            )
        }.toMutableList()
        val rawTitle = buildEncounterTitle(encounterEnemySlots.map { it.enemy }.filter { it.authored?.linkedTo == null })
        encounterTitle = if (isMasterProtocol) "⚡ MASTER: $rawTitle" else rawTitle
        playerIdList = playerCombatants.map { it.id }
        enemyIdList = enemyCombatants.map { it.id }.toMutableList()
        bossCoreCombatantIds = encounterEnemySlots.mapIndexedNotNull { index, slot ->
            val role = slot.enemy.composite?.role
            if (role.equals("core", ignoreCase = true) || slot.enemy.authored?.reinforcements != null || slot.enemy.authored?.coordination != null) {
                enemyCombatants.getOrNull(index)?.id
            } else {
                null
            }
        }.toSet()

        readyQueue.clear()
        initializeAtbMeters()

        actionProcessor = CombatActionProcessor(
            prototypeMode = com.example.starborn.domain.leveling.CrewBuildPrototype.isEnabled(progression),
            explicitStatusSkillIds = if (com.example.starborn.domain.leveling.NovaBuildPrototype.isEnabled(progression))
                allSkills.filter { it.character in setOf("nova", "zeke", "orion", "gh0st") }.map { it.id }.toSet() else emptySet(),
            random = random,
            engine = combatEngine,
            statusRegistry = statusRegistry,
            skillLookup = { id -> skillById[id] },
            consumeItem = { itemId -> inventoryService.useItem(itemId) },
            itemLookup = { itemId -> itemCatalog.findItem(itemId) },
            forcePhysicalHit = { attackerId, targetId ->
                val tutorial = _combatTutorial.value
                tutorial?.step == CombatTutorialStep.AWAIT_BASIC_RESULT &&
                    attackerId == COMBAT_TUTORIAL_PLAYER_ID &&
                    targetId == tutorial.targetId
            }
        )
        enemyAI = CombatEnemyAI(
            random = random,
            skillById = skillById,
            enemyDefinitions = enemyDefinitions,
            statusRegistry = statusRegistry,
            aiWeights = aiWeights,
            isSupportSkill = ::isSupportSkill,
            skillStatusDefinitions = ::skillStatusDefinitions,
            determineSkillTargeting = ::determineSkillTargeting,
            checkSkillConditions = { actorId, skill, state, targets -> checkSkillConditions(actorId, skill, state, targets) },
            enemyBrains = enemyBrains,
            enemyActionHistory = enemyActionHistory,
            enemySkillUsageCounts = enemySkillUsageCounts,
            getPlayerIdList = { playerIdList }
        )

        tutorialTracker = CombatTutorialTracker(
            tutorialsEnabled = tutorialsEnabled,
            sessionStore = sessionStore,
            getCombatTutorial = { _combatTutorial.value },
            setCombatTutorial = { _combatTutorial.value = it },
            tryProcessEnemyTurns = ::tryProcessEnemyTurns,
            isAtbPaused = ::isAtbPaused,
            primeTutorialTurn = ::primeTutorialTurn
        )

        initializeEnemyBrains()

        if (playerCombatants.isNotEmpty() && enemyCombatants.isNotEmpty()) {
            val baseSeeded = combatEngine.beginEncounter(
                CombatSetup(
                    playerParty = playerCombatants,
                    enemyParty = enemyCombatants
                )
            )
            val updatedCombatants = baseSeeded?.combatants?.mapValues { (id, combatantState) ->
                if (combatantState.combatant.side == CombatSide.PLAYER) {
                    val maxHp = combatantState.combatant.stats.maxHp
                    val persistedHp = sessionSnapshot.partyMemberHp[id] ?: maxHp
                    val initialHp = persistedHp.coerceIn(if ("ascended_god" in encounterEnemyIdList) 0 else 1, maxHp)
                    val initialStatuses = if (com.example.starborn.domain.leveling.CrewBuildPrototype.ORION_ANCESTRAL_GRACE in combatantState.combatant.talents &&
                        combatantState.statusEffects.none { it.id == "regen" }) {
                        combatantState.statusEffects + StatusEffect(id = "regen", remainingTurns = 3, stacks = 1, sourceId = id)
                    } else {
                        combatantState.statusEffects
                    }
                    val initialMomentum = if (encounterIsPreemptive) (combatantState.momentum + 1).coerceAtMost(3) else combatantState.momentum
                    combatantState.copy(hp = initialHp, statusEffects = initialStatuses, momentum = initialMomentum)
                } else {
                    combatantState
                }
            }
            val seeded = if (baseSeeded != null && updatedCombatants != null) {
                baseSeeded.copy(combatants = updatedCombatants, authored = baseSeeded.authored.copy(
                    formationSlots = enemyIdList.withIndex().associate { it.value to it.index },
                    formationCapacity = enemyIdList.size + (enemyIdList.maxOfOrNull { owner ->
                        val limit = enemyDefinitions[owner]?.authored?.reinforcements?.maxAlive ?: return@maxOfOrNull 0
                        val escorts = enemyIdList.count { it != owner && AuthoredEncounterRules.linkedOwner(it, enemyDefinitions) == null }
                        (limit - escorts).coerceAtLeast(0)
                    } ?: 0),
                    cyclePositions = enemyIdList.associateWith { id ->
                        val definition = enemyDefinitions.getValue(id)
                        val ordinal = enemyIdList.filter { enemyDefinitions[it]?.id == definition.id }.indexOf(id)
                        ordinal * (definition.authored?.duplicateCycleOffset ?: 0).coerceAtLeast(0)
                    },
                    remainingUses = enemyIdList.mapNotNull { id ->
                        val pattern = enemyDefinitions[id]?.authored ?: return@mapNotNull null
                        val limits = pattern.resourceLabels.keys.mapNotNull { skillId ->
                            skillById[skillId]?.usesPerBattle?.let { skillId to it }
                        }.toMap()
                        (id to limits).takeIf { limits.isNotEmpty() }
                    }.toMap()))
            } else {
                baseSeeded
            }
            _state.value = if (seeded != null && tutorialTracker.isCombatTutorialEligible(encounterEnemyIdList, sessionSnapshot, currentRoomId)) {
                tutorialTracker.seedCombatTutorial(seeded, enemyIdList, currentRoomId)
            } else {
                seeded
            }
            telemetry.record(
                "combat_started",
                mapOf(
                    "room_id" to currentRoomId,
                    "enemy_ids" to encounterEnemyIdList,
                    "party_ids" to playerIdList
                )
            )
            startAtbTicker()
            when {
                encounterIsAmbush -> {
                    _combatBanner.value = CombatBannerMessage(
                        id = UUID.randomUUID().toString(),
                        primary = "AMBUSH!",
                        secondary = "Hostiles seize the opening strike!",
                        accent = CombatBannerAccent.ENEMY,
                        icon = CombatBannerIcon.ATTACK,
                        importance = CombatBannerImportance.IMPORTANT
                    )
                }
                encounterIsPreemptive -> {
                    _combatBanner.value = CombatBannerMessage(
                        id = UUID.randomUUID().toString(),
                        primary = "FIRST STRIKE!",
                        secondary = "Initiative gained · +1 Momentum",
                        accent = CombatBannerAccent.SHOCK,
                        icon = CombatBannerIcon.BURST,
                        importance = CombatBannerImportance.IMPORTANT
                    )
                }
            }
        }
        refreshSelection(_state.value)
        if (CombatPlaytestBridge.isOpMode) {
            healPartyToFull()
        }
    }

    fun playerAttack(targetIdOverride: String? = null) {
        val attackerId = _awaitingAction.value ?: return
        clearCombatBanner()
        val tutorial = _combatTutorial.value
        if (tutorial != null) {
            if (tutorial.step != CombatTutorialStep.TARGET_BASIC_ATTACK) return
            if (attackerId != COMBAT_TUTORIAL_PLAYER_ID || targetIdOverride != tutorial.targetId) return
            tutorialTracker.setCombatTutorialStep(CombatTutorialStep.AWAIT_BASIC_RESULT)
        }
        val snapshot = _state.value ?: return
        val attackerState = snapshot.combatants[attackerId]
        if (attackerState?.isAlive != true) {
            clearAwaitingAction(attackerId)
            return
        }
        val targetId = targetIdOverride ?: resolveEnemyTargets(snapshot).firstOrNull() ?: return
        playUiCue("confirm")
        executePlayerAttack(attackerId, targetId)
    }

    fun skillDisplayName(id: String): String? = skillById[id]?.name

    fun guard() {
        val id = _awaitingAction.value ?: return
        if (_combatTutorial.value != null || _state.value?.outcome != null) return
        updateState { current ->
            if (current.combatants[id]?.isAlive != true) return@updateState current
            actionProcessor.execute(current, CombatAction.Defend(id), ::victoryReward).applyOutcomeResults(current)
        }
        playUiCue("confirm")
        clearAwaitingAction(id)
        concludeActorTurn(id)
    }

    fun useSkill(skill: Skill, explicitTargets: List<String>? = null) {
        val attackerId = _awaitingAction.value ?: return
        val tutorial = _combatTutorial.value
        if (tutorial != null) {
            val targetId = explicitTargets?.singleOrNull()
            if (tutorial.step != CombatTutorialStep.TARGET_HYDRAULIC_KICK) return
            val expectedSkill = if (tutorial.tutorialType == CombatTutorialType.LOADER_WEAKNESS) {
                COMBAT_LOADER_SKILL_ID
            } else {
                COMBAT_TUTORIAL_SKILL_ID
            }
            if (attackerId != COMBAT_TUTORIAL_PLAYER_ID ||
                skill.id != expectedSkill ||
                targetId != tutorial.targetId
            ) {
                return
            }
            tutorialTracker.setCombatTutorialStep(CombatTutorialStep.AWAIT_SHIELD_BREAK)
        }
        if (!canUseSkill(attackerId, skill)) {
            playUiCue("error")
            return
        }
        var executed = false
        var momentumSpent = 0
        updateState { current ->
            val attackerState = current.combatants[attackerId] ?: return@updateState current
            if (!attackerState.isAlive) {
                clearAwaitingAction(attackerId)
                return@updateState current
            }
            if (skillsForPlayer(attackerId).none { it.id == skill.id }) return@updateState current
            val targets = explicitTargets?.takeIf { it.isNotEmpty() }
                ?: resolveSkillTargets(skill, current, attackerId).ifEmpty { resolveEnemyTargets(current) }
            if (targets.isEmpty()) return@updateState current
            momentumSpent = attackerState.momentum
            playUiCue("confirm")
            val action = CombatAction.SkillUse(attackerId, skill.id, targets)
            val supportTargets = if (isSupportSkill(skill)) {
                targets.filter { it in playerIdList || it == attackerId }.ifEmpty { listOf(attackerId) }.distinct()
            } else {
                emptyList()
            }
            val resolved = actionProcessor.execute(current, action, ::victoryReward)
            val withRewards = resolved.applyOutcomeResults(current)
            if (supportTargets.isNotEmpty()) {
                emitSupportCue(attackerId, skill.name, supportTargets, ACTION_INTRO_PAUSE_MS)
            }
            executed = true
            withRewards
        }
        if (executed) {
            telemetry.record(
                "combat_action",
                mapOf("actor_id" to attackerId, "action_type" to "skill", "skill_id" to skill.id, "target_ids" to explicitTargets)
            )
            val key = "$attackerId:${skill.id}"
            val usesPerBattle = skill.usesPerBattle
        if (usesPerBattle != null) {
                skillUsageCounts[key] = skillUsageCounts.getOrDefault(key, 0) + 1
            }
            if (momentumSpent > 0) {
                playBattleCue("weakness_resolve")
            }
            val animStyle = resolveSkillAnimationStyle(skill)
            triggerAttackLunge(attackerId, animStyle, ACTION_INTRO_PAUSE_MS)
            clearAwaitingAction(attackerId)
            concludeActorTurn(attackerId)
        }
    }

    private fun resolveSkillAnimationStyle(skill: Skill): AttackLungeStyle {
        val tags = skill.combatTags.orEmpty().map { it.lowercase(Locale.getDefault()) }
        return when {
            tags.contains("heal") || tags.contains("support") || tags.contains("buff") -> AttackLungeStyle.BUFF
            tags.contains("shock") || tags.contains("burn") || tags.contains("freeze") || tags.contains("acid") || tags.contains("source") -> AttackLungeStyle.CAST
            skill.scaling?.lowercase(Locale.getDefault()) == "tech" -> AttackLungeStyle.RANGED
            tags.contains("physical") || tags.contains("dmg") -> AttackLungeStyle.MELEE
            else -> AttackLungeStyle.CAST
        }
    }

    private fun maybeTriggerAttackLunge(
        action: CombatAction,
        style: AttackLungeStyle = AttackLungeStyle.MELEE
    ) {
        if (action is CombatAction.BasicAttack) {
            triggerAttackLunge(action.actorId, style)
        }
    }

    private fun triggerMissLunge(targetId: String) {
        if (_missLungeActorId.value == null) pauseAtbForAnimation()
        _missLungeToken.value = _missLungeToken.value + 1
        _missLungeActorId.value = targetId
    }

    private fun executePlayerAttack(attackerId: String, targetId: String) {
        var executed = false
        var attackMissed = false
        val action = CombatAction.BasicAttack(attackerId, targetId)
        updateState { current ->
            val attackerState = current.combatants[attackerId] ?: return@updateState current
            val targetState = current.combatants[targetId] ?: return@updateState current
            val previousLogSize = current.log.size
            val resolved = actionProcessor.execute(current, action, ::victoryReward)
            val newEntries = resolved.log.drop(previousLogSize)
            val damageEntries = newEntries
                .filterIsInstance<CombatLogEntry.Damage>()
                .filter { it.sourceId == attackerId }
            attackMissed = damageEntries.isNotEmpty() &&
                damageEntries.all { it.amount == 0 && it.element == "miss" }
            executed = true
            resolved.applyOutcomeResults(current)
        }
        if (executed) {
            telemetry.record(
                "combat_action",
                mapOf("actor_id" to attackerId, "action_type" to "basic_attack", "target_ids" to listOf(targetId))
            )
            val currentMomentum = _state.value?.combatants?.get(attackerId)?.momentum ?: 0
            if (currentMomentum == CombatActionProcessor.MAX_MOMENTUM) {
                playBattleCue("weakness_resolve")
            }
            val style = if (attackMissed) AttackLungeStyle.MISS else AttackLungeStyle.MELEE
            triggerAttackLunge(attackerId, style)
            clearAwaitingAction(attackerId)
            concludeActorTurn(attackerId)
        } else {
            removeFromReadyQueue(attackerId)
            updateActiveActorFromQueue()
        }
    }

    private fun triggerAttackLunge(
        actorId: String,
        style: AttackLungeStyle = AttackLungeStyle.MELEE,
        introDelayMs: Long = 0L
    ) {
        // One visible animation slot owns one pause, even if a newer lunge
        // supersedes it before the UI finishes the previous token.
        lungeIntroJob?.cancel()
        if (!lungePauseActive) {
            lungePauseActive = true
            pauseAtbForAnimation()
        }
        _lungeToken.value = _lungeToken.value + 1
        val token = _lungeToken.value
        if (introDelayMs > 0L) {
            _lungeActorId.value = null
            lungeIntroJob = viewModelScope.launch {
                delay(introDelayMs)
                if (_lungeToken.value != token) return@launch
                _lungeStyle.value = style
                _lungeActorId.value = actorId
            }
            return
        }
        _lungeStyle.value = style
        _lungeActorId.value = actorId
    }

    fun onLungeFinished(token: Long) {
        if (_lungeToken.value == token && lungePauseActive) {
            lungeIntroJob?.cancel()
            lungeIntroJob = null
            lungePauseActive = false
            _lungeActorId.value = null
            resumeAtbForAnimation()
        }
    }

    fun onMissLungeFinished(token: Long) {
        if (_missLungeToken.value == token && _missLungeActorId.value != null) {
            _missLungeActorId.value = null
            resumeAtbForAnimation()
        }
    }

    fun useItem(entry: InventoryEntry, targetId: String? = null) {
        val attackerId = _awaitingAction.value ?: return
        var executed = false
        updateState { current ->
            val attackerState = current.combatants[attackerId] ?: return@updateState current
            if (!attackerState.isAlive) {
                clearAwaitingAction(attackerId)
                return@updateState current
            }
            val targetMode = entry.item.effect?.target?.trim()?.lowercase()
            val resolvedTarget = targetId ?: when {
                entry.item.effect?.damage?.let { it > 0 } == true &&
                    targetMode !in setOf("enemy_group", "all_enemies") -> resolveEnemyTargets(current).firstOrNull()
                else -> null
            }
            val action = CombatAction.ItemUse(attackerId, entry.item.id, resolvedTarget)
            if (!entry.item.effect?.cleanses.isNullOrEmpty() && !inventoryService.hasItem(entry.item.id)) {
                return@updateState current
            }
            val resolved = actionProcessor.execute(current, action, ::victoryReward)
            if (resolved === current && !entry.item.effect?.cleanses.isNullOrEmpty()) {
                _combatBanner.value = CombatBannerMessage(
                    id = UUID.randomUUID().toString(),
                    primary = "No effect on this target",
                    accent = CombatBannerAccent.DEFAULT,
                    icon = CombatBannerIcon.ITEM
                )
                return@updateState current
            }
            playUiCue("confirm")
            executed = true
            resolved.applyOutcomeResults(current)
        }
        if (executed) {
            telemetry.record(
                "combat_action",
                mapOf("actor_id" to attackerId, "action_type" to "item", "item_id" to entry.item.id, "target_ids" to listOfNotNull(targetId))
            )
            triggerAttackLunge(attackerId, AttackLungeStyle.ITEM, ACTION_INTRO_PAUSE_MS)
            clearAwaitingAction(attackerId)
            concludeActorTurn(attackerId)
        }
    }

    fun snackLabel(actorId: String): String {
        val equippedItems = sessionStore.state.value.equippedItems
        val snackId = equippedItemId(actorId, "snack", equippedItems) ?: return "Snack"
        return itemCatalog.findItem(snackId)?.name ?: "Snack"
    }

    fun snackPreview(actorId: String): String {
        val id = equippedItemId(actorId, "snack", sessionStore.state.value.equippedItems)
        return com.example.starborn.domain.combat.CombatClarity.snackPreview(id?.let(itemCatalog::findItem), snackCooldownRemaining(actorId))
    }

    fun snackTargetRequirement(actorId: String): TargetRequirement {
        return TargetRequirement.NONE
    }

    fun snackCooldownRemaining(actorId: String): Int {
        if (CombatPlaytestBridge.isOpMode) return 0
        val state = _state.value ?: return 0
        val actorState = state.combatants[actorId] ?: return 0
        return actorState.snackCooldown.coerceAtLeast(0)
    }

    fun canUseSnack(actorId: String): Boolean {
        if (CombatPlaytestBridge.isOpMode) return true
        if (snackCooldownRemaining(actorId) > 0) return false
        val equippedItems = sessionStore.state.value.equippedItems
        val snackId = equippedItemId(actorId, "snack", equippedItems) ?: return false
        val item = itemCatalog.findItem(snackId) ?: return false
        val effect = item.effect ?: return false
        
        effect.usesPerBattle?.let { limit ->
            val key = "$actorId:$snackId"
            val used = snackUsageCounts.getOrDefault(key, 0)
            if (used >= limit) return false
        }
        return true
    }

    fun useSnack(targetIdOverride: String? = null) {
        val attackerId = _awaitingAction.value ?: return
        val equippedItems = sessionStore.state.value.equippedItems
        val snackId = equippedItemId(attackerId, "snack", equippedItems) ?: run {
            playUiCue("error")
            return
        }
        val snack = itemCatalog.findItem(snackId) ?: run {
            playUiCue("error")
            return
        }
        if (!canUseSnack(attackerId)) {
            playUiCue("error")
            return
        }

        val requirement = snackTargetRequirement(attackerId)
        var executed = false
        updateState { current ->
            val attackerState = current.combatants[attackerId] ?: return@updateState current
            if (!attackerState.isAlive) {
                clearAwaitingAction(attackerId)
                return@updateState current
            }
            val validOverride = targetIdOverride?.takeIf { candidate ->
                val snapshot = current.combatants[candidate] ?: return@takeIf false
                val isEnemy = snapshot.combatant.side == CombatSide.ENEMY
                val isAlly = snapshot.combatant.side == CombatSide.PLAYER || snapshot.combatant.side == CombatSide.ALLY
                snapshot.isAlive && when (requirement) {
                    TargetRequirement.ENEMY -> isEnemy
                    TargetRequirement.ALLY -> isAlly
                    TargetRequirement.ANY -> isEnemy || isAlly
                    TargetRequirement.NONE -> false
                }
            }
            val targetId = when (requirement) {
                TargetRequirement.ENEMY -> validOverride ?: resolveEnemyTargets(current).firstOrNull()
                TargetRequirement.ALLY -> validOverride ?: attackerId
                TargetRequirement.ANY -> validOverride ?: resolveEnemyTargets(current).firstOrNull() ?: attackerId
                TargetRequirement.NONE -> null
            }

            playUiCue("confirm")
            val action = CombatAction.SnackUse(
                actorId = attackerId,
                snackItemId = snackId,
                targetId = targetId
            )
            val resolved = actionProcessor.execute(current, action, ::victoryReward)
            executed = true
            resolved.applyOutcomeResults(current)
        }
        if (executed) {
            telemetry.record(
                "combat_action",
                mapOf("actor_id" to attackerId, "action_type" to "snack", "item_id" to snackId, "target_ids" to listOfNotNull(targetIdOverride))
            )
            val key = "$attackerId:$snackId"
            snack.effect?.usesPerBattle?.let {
                snackUsageCounts[key] = snackUsageCounts.getOrDefault(key, 0) + 1
            }
            triggerAttackLunge(attackerId, AttackLungeStyle.SNACK, ACTION_INTRO_PAUSE_MS)
            clearAwaitingAction(attackerId)
            concludeActorTurn(attackerId)
        }
    }

    fun attemptRetreat() {
        val attackerId = _awaitingAction.value ?: return
        var executed = false
        updateState { current ->
            val attackerState = current.combatants[attackerId] ?: return@updateState current
            if (!attackerState.isAlive) {
                clearAwaitingAction(attackerId)
                return@updateState current
            }
            playUiCue("confirm")
            val action = CombatAction.Flee(attackerId)
            val resolved = actionProcessor.execute(current, action, ::victoryReward)
            executed = true
            resolved.applyOutcomeResults(current)
        }
        if (executed) {
            telemetry.record("combat_action", mapOf("actor_id" to attackerId, "action_type" to "retreat"))
            clearAwaitingAction(attackerId)
            concludeActorTurn(attackerId)
        }
    }

    fun focusEnemyTarget(enemyId: String) {
        val state = _state.value ?: return
        if (enemyId !in enemyIdList) return
        if (state.combatants[enemyId]?.isAlive != true) return
        playUiCue("click")
        setSelection(setOf(enemyId))
    }

    fun selectReadyPlayer(actorId: String) {
        clearCombatBanner()
        val tutorial = _combatTutorial.value
        if (tutorial != null) {
            val validStep = tutorial.step == CombatTutorialStep.SELECT_NOVA_ATTACK ||
                tutorial.step == CombatTutorialStep.SELECT_NOVA_SKILL
            if (!validStep || actorId != COMBAT_TUTORIAL_PLAYER_ID) return
        }
        val state = _state.value ?: return
        if (actorId !in playerIdList) return
        if (!readyQueue.contains(actorId)) return
        val actorState = state.combatants[actorId] ?: return
        if (!actorState.isAlive) return
        if (resolveUnableToActPlayerTurnIfNeeded(actorId)) return
        val index = readyQueue.indexOf(actorId)
        if (index > 0) {
            readyQueue.removeAt(index)
            readyQueue.add(0, actorId)
            updateActiveActorFromQueue(state)
        }
        setAwaitingAction(actorId)
        _inspectedEnemyId.value = null // The action-menu pause now owns planning.
        when (tutorial?.step) {
            CombatTutorialStep.SELECT_NOVA_ATTACK -> tutorialTracker.setCombatTutorialStep(CombatTutorialStep.CHOOSE_ATTACK)
            CombatTutorialStep.SELECT_NOVA_SKILL -> tutorialTracker.setCombatTutorialStep(CombatTutorialStep.CHOOSE_SKILLS)
            else -> Unit
        }
    }

    fun dismissActionMenu(actorId: String) {
        if (_combatTutorial.value != null) return
        clearCombatBanner()
        deferEnemyTurns(MENU_DISMISS_ENEMY_GRACE_MS)
        clearAwaitingAction(actorId)
    }

    fun onCombatTutorialContinue() {
        tutorialTracker.onCombatTutorialContinue()
    }

    fun skipCombatTutorial() {
        tutorialTracker.skipCombatTutorial()
    }




    fun onCombatTutorialCommand(command: String): Boolean {
        return tutorialTracker.onCombatTutorialCommand(command)
    }
















    fun onCombatTutorialSkillSelected(skillId: String): Boolean {
        return tutorialTracker.onCombatTutorialSkillSelected(skillId)
    }










    fun onCombatTutorialSkillDialogDismissed() {
        tutorialTracker.onCombatTutorialSkillDialogDismissed()
    }





    fun onCombatTutorialTargetCancelled() {
        tutorialTracker.onCombatTutorialTargetCancelled()
    }









    fun isCombatTutorialCommandEnabled(command: String): Boolean {
        return tutorialTracker.isCombatTutorialCommandEnabled(command)
    }








    fun isCombatTutorialTargetEnabled(targetId: String): Boolean {
        return tutorialTracker.isCombatTutorialTargetEnabled(targetId)
    }












































    private fun primeTutorialTurn() {
        val state = _state.value ?: return
        val nova = state.combatants[COMBAT_TUTORIAL_PLAYER_ID] ?: return
        if (!nova.isAlive || state.outcome != null) return
        readyQueue.remove(COMBAT_TUTORIAL_PLAYER_ID)
        readyQueue.add(0, COMBAT_TUTORIAL_PLAYER_ID)
        _atbMeters.update { meters -> meters + (COMBAT_TUTORIAL_PLAYER_ID to 1f) }
        setAwaitingAction(null)
        updateActiveActorFromQueue(state)
    }









    fun toggleEnemyTarget(enemyId: String) {
        val state = _state.value ?: return
        if (enemyId !in enemyIdList) return
        if (state.combatants[enemyId]?.isAlive != true) return
        val current = _selectedEnemies.value
        val updated = if (enemyId in current) {
            val remaining = current - enemyId
            if (remaining.isEmpty()) setOf(enemyId) else remaining
        } else {
            current + enemyId
        }
        playUiCue("click")
        setSelection(updated)
    }

    fun checkCombatEnd(): Boolean = combatState?.outcome != null

    fun skillsForPlayer(playerId: String): List<Skill> =
        run {
            val skills = playerSkillsById[playerId].orEmpty()
                .filterNot { it.type.equals("passive", ignoreCase = true) }
            if (skills.isEmpty()) return@run emptyList()
            val snapshot = sessionStore.state.value
            val talentSkills = if (com.example.starborn.domain.leveling.NovaBuildPrototype.isEnabled(snapshot))
                com.example.starborn.domain.leveling.CrewBuildPrototype.activeSkills(snapshot.purchasedSkillNodes) + com.example.starborn.domain.leveling.CrewBuildPrototype.coreSkills(snapshot) else emptySet()
            val allowed = snapshot.unlockedSkills + playerDefaultSkillIds[playerId].orEmpty() + talentSkills
            if (allowed.isEmpty()) {
                if (com.example.starborn.domain.leveling.NovaBuildPrototype.isEnabled(snapshot)) emptyList() else skills
            } else {
                skills.filter { it.id in allowed }
            }
        }

    fun activePlayerSkills(): List<Skill> =
        combatState?.let { current ->
            resolveActivePlayerId(current)?.let { skillsForPlayer(it) }
        }.orEmpty()

    fun canUseSkill(actorId: String, skill: Skill): Boolean =
        skillUnavailableReason(actorId, skill) == null

    fun skillUnavailableReason(actorId: String, skill: Skill): String? {
        if (CombatPlaytestBridge.isOpMode) return null
        val state = _state.value ?: return "Combat unavailable"
        
        // 0. Check Jammed
        val actorState = state.combatants[actorId] ?: return "Character unavailable"
        val isJammed = actorState.statusEffects.any { status ->
            statusRegistry.definition(status.id)?.blockSkills == true
        }
        if (isJammed) return "Abilities blocked by status"

        // 1. Check Cooldown
        if (actorState.activeCooldowns.getOrDefault(skill.id, 0) > 0 &&
            !com.example.starborn.domain.combat.TalentEffects.canEmergencyCover(state, actorId, skill.id, null)) return "On cooldown"
        
        val key = "$actorId:${skill.id}"
        
        // 2. Check Usage Limits
        val usesPerBattle = skill.usesPerBattle
        if (usesPerBattle != null) {
            val used = skillUsageCounts.getOrDefault(key, 0)
            if (used >= usesPerBattle) return "Battle use limit reached"
        }
        
        // 3. Check Conditions (Weapon Requirements, HP thresholds, etc.)
        if (!checkSkillConditions(actorId, skill, state)) return "Requirements not met - see details"
        
        return null
    }

    fun skillCooldownRemaining(actorId: String, skillId: String): Int {
        if (CombatPlaytestBridge.isOpMode) return 0
        val state = _state.value ?: return 0
        val actorState = state.combatants[actorId] ?: return 0
        return actorState.activeCooldowns.getOrDefault(skillId, 0)
    }

    fun momentumFor(actorId: String): Int {
        val state = _state.value ?: return 0
        return state.combatants[actorId]?.momentum ?: 0
    }

    fun isOverchargeReady(actorId: String): Boolean {
        return momentumFor(actorId) > 0
    }

    fun weaponInfusionFor(actorId: String): Pair<String?, String?> {
        val state = _state.value ?: return null to null
        val weapon = state.combatants[actorId]?.combatant?.weapon ?: return null to null
        val element = weapon.attack.element?.takeIf { it.isNotBlank() && it != "physical" }
        val status = weapon.statusOnHit?.takeIf { it.isNotBlank() }
        return element to status
    }

    private fun checkSkillConditions(
        actorId: String,
        skill: Skill,
        state: CombatState,
        targetIds: List<String>? = null
    ): Boolean {
        val conditions = skill.conditions
        if (conditions.isNullOrEmpty()) return true
        
        val actorState = state.combatants[actorId] ?: return false
        
        return conditions.all { cond ->
            val trimmed = cond.trim().lowercase()
            when {
                trimmed.startsWith("hp_below_") -> {
                    val pct = trimmed.removePrefix("hp_below_").toIntOrNull() ?: 0
                    val maxHp = actorState.combatant.stats.maxHp
                    actorState.hp.toDouble() / maxHp * 100.0 < pct
                }
                trimmed.startsWith("hp_above_") -> {
                    val pct = trimmed.removePrefix("hp_above_").toIntOrNull() ?: 0
                    val maxHp = actorState.combatant.stats.maxHp
                    actorState.hp.toDouble() / maxHp * 100.0 > pct
                }
                trimmed.endsWith("_equipped") -> {
                    val weaponType = trimmed.removeSuffix("_equipped")
                    val equippedType = actorState.combatant.weapon?.weaponType?.lowercase()
                    equippedType == weaponType
                }
                trimmed == "target_stunned" -> {
                    val targets = conditionTargets(actorState, skill, state, targetIds)
                    targets.any { target ->
                        target.statusEffects.any { it.id.equals("stun", true) || it.id.equals("stagger", true) }
                    }
                }
                trimmed == "target_staggered" -> {
                    val targets = conditionTargets(actorState, skill, state, targetIds)
                    targets.any { target ->
                        target.statusEffects.any { it.id.equals("stagger", true) }
                    }
                }
                else -> true
            }
        }
    }

    private fun conditionTargets(
        actorState: CombatantState,
        skill: Skill,
        state: CombatState,
        targetIds: List<String>?
    ): List<CombatantState> {
        if (!targetIds.isNullOrEmpty()) {
            return targetIds.mapNotNull { state.combatants[it] }
        }
        val actorSide = actorState.combatant.side
        return state.combatants.values.filter { target ->
            target.isAlive &&
                if (isSupportSkill(skill)) target.combatant.side == actorSide
                else target.combatant.side != actorSide
        }
    }

    fun consumeLevelUpSummaries(): List<LevelUpSummary> {
        if (pendingLevelUps.isEmpty()) return emptyList()
        val copy = pendingLevelUps.toList()
        pendingLevelUps.clear()
        return copy
    }

    private fun CombatState.firstAliveEnemy(): CombatantState? =
        enemyIdList.asSequence()
            .mapNotNull { combatants[it] }
            .firstOrNull { it.isAlive }

    private fun CombatState.firstAlivePlayer(): CombatantState? =
        playerIdList.asSequence()
            .mapNotNull { combatants[it] }
            .firstOrNull { it.isAlive }

    private fun initializeEnemyBrains() {
        enemyBrains.clear()
        enemyActionHistory.clear()
        enemySkillUsageCounts.clear()
        enemyCooldowns.clear()
        encounterEnemySlots.forEachIndexed { index, slot ->
            val combatant = enemyCombatants.getOrNull(index) ?: return@forEachIndexed
            val skills = combatant.skills.mapNotNull { skillById[it] }
            val behavior = enemyAI.parseBehavior(slot.enemy.combatBehavior)
                ?: enemyAI.parseBehavior(slot.enemy.behavior)
                ?: enemyAI.inferBehavior(skills)
            val role = enemyAI.parseRole(slot.enemy.combatRole) ?: enemyAI.inferRole(skills)
            enemyBrains[combatant.id] = EnemyBrain(behavior = behavior, role = role)
            enemyActionHistory[combatant.id] = ArrayDeque()
        }
    }

    private fun selectEnemyAction(state: CombatState, enemyState: CombatantState): CombatAction {
        return enemyAI.selectEnemyAction(
            state = state,
            enemyState = enemyState,
            lastEnemyTargetId = lastEnemyTargetId,
            setLastEnemyTargetId = { lastEnemyTargetId = it }
        )
    }

    private fun guardableTargetsFor(action: CombatAction): List<String> =
        when (action) {
            is CombatAction.BasicAttack -> listOf(action.targetId)
            is CombatAction.SkillUse -> action.targetIds
            is CombatAction.ItemUse -> listOfNotNull(action.targetId)
            else -> emptyList()
        }.filter { it in playerIdList }

    private fun guardPromptMessage(targetIds: List<String>, state: CombatState): String {
        val names = targetIds.mapNotNull { id -> state.combatants[id]?.combatant?.name }.distinct()
        return when {
            names.isEmpty() -> "Guard!"
            names.size == 1 -> "Guard ${names.first()}!"
            else -> "Guard the party!"
        }
    }

    private fun recordEnemyActionUse(action: CombatAction) {
        when (action) {
            is CombatAction.SkillUse -> {
                val key = "${action.actorId}:${action.skillId}"
                enemySkillUsageCounts[key] = enemySkillUsageCounts.getOrDefault(key, 0) + 1
                updateState { current ->
                    val limits = current.authored.remainingUses[action.actorId]
                    val remaining = limits?.get(action.skillId)
                    if (remaining == null) current else current.copy(authored = current.authored.copy(
                        remainingUses = current.authored.remainingUses +
                            (action.actorId to (limits + (action.skillId to (remaining - 1).coerceAtLeast(0))))))
                }
                recordEnemyAction(action.actorId, action.skillId)
            }
            is CombatAction.BasicAttack -> recordEnemyAction(action.actorId, ENEMY_BASIC_ACTION_MARKER)
            is CombatAction.Defend -> recordEnemyAction(action.actorId, ENEMY_DEFEND_ACTION_MARKER)
            else -> Unit
        }
    }

    private fun recordEnemyAction(enemyId: String, actionId: String) {
        val history = enemyActionHistory.getOrPut(enemyId) { ArrayDeque() }
        history.addLast(actionId)
        while (history.size > ENEMY_ACTION_MEMORY) {
            history.removeFirst()
        }
    }
















































































































































































































































































    private fun shouldTelegraph(skill: Skill): Boolean {
        val tags = skill.combatTags.orEmpty().map { it.lowercase(Locale.getDefault()) }
        if (skill.basePower >= 140) return true
        if (tags.any { it == "aoe" || it == "burst" || it == "summon" || it == "overdrive" }) return true
        if (tags.any { it == "stun" || it == "stagger" || it == "guard_break" }) return true
        val statusIds = skillStatusDefinitions(skill).map { it.id.lowercase(Locale.getDefault()) }
        return statusIds.any { it in HIGH_IMPACT_STATUS_IDS }
    }























































































































    private fun diversityPenalty(enemyId: String, skillId: String): Double {
        return enemyAI.diversityPenalty(enemyId, skillId)
    }

    private var zekePodBayRailSurgeUsed = false
    private var zekePodBayReserveChargeUsed = false

    private fun updateState(block: (CombatState) -> CombatState) {
        val current = _state.value ?: return
        val reconciled = AuthoredEncounterRules.reconcile(block(current), enemyDefinitions, statusRegistry, current)
        val updated = applyPodBayZekeSupport(current, reconciled)
        if (updated === current) return
        _state.value = updated
        processNewLogEntries(current, updated)
        if (updated.outcome != null && _combatTutorial.value != null) {
            tutorialExplanationJob?.cancel()
            tutorialTracker.completeCombatTutorial()
        }
        if (tutorialsEnabled && _combatTutorial.value == null && _buildHint.value == null) {
            _buildHint.value = com.example.starborn.domain.tutorial.NovaProgressionTutorial.combatHint(sessionStore.state.value, current, updated)
        }
        refreshSelection(updated)
        pruneReadyActors(updated)
        updateActiveActorFromQueue(updated)
    }

    private fun applyPodBayZekeSupport(previous: CombatState, state: CombatState): CombatState {
        if (state.outcome != null || !encounterRoomId.equals("launch_bay", ignoreCase = true)) return state
        if ("ms_w1_mq04_complete" !in sessionStore.state.value.completedMilestones) return state
        val wardenEntry = enemyDefinitions.entries.firstOrNull { it.value.id == "the_iron_warden" } ?: return state
        val wardenId = wardenEntry.key
        val warden = state.combatants[wardenId] ?: return state
        val nova = state.combatants["nova"] ?: return state
        if (!warden.isAlive || !nova.isAlive) return state

        val prevWarden = previous.combatants[wardenId]
        val hadShieldBefore = prevWarden?.statusEffects?.any { it.id == "shield" || it.id == "guard" } == true
        val hasShieldNow = warden.statusEffects.any { it.id == "shield" || it.id == "guard" }

        // Beat 1: First time the Warden plants his Riot Shield, Zeke bridges the live hatch rail into it.
        if (!zekePodBayRailSurgeUsed && !hadShieldBefore && hasShieldNow && warden.hp > 40) {
            zekePodBayRailSurgeUsed = true
            val arcDamage = 32.coerceAtMost(warden.hp - 1)
            val newStability = (warden.stability - 28).coerceAtLeast(1)
            val updatedWarden = warden.copy(
                hp = warden.hp - arcDamage,
                stability = newStability
            )
            playBattleCue("skill_electric")
            return state.copy(
                combatants = state.combatants + (wardenId to updatedWarden),
                log = state.log + listOf(
                    CombatLogEntry.Damage(
                        turn = state.round,
                        sourceId = "nova",
                        targetId = wardenId,
                        amount = arcDamage,
                        element = "shock",
                        isWeakness = true
                    ),
                    CombatLogEntry.PassiveTriggered(
                        turn = state.round,
                        actorId = "nova",
                        label = "Zeke · Hatch Conduit Surge",
                        detail = "Shorts the cargo rail into the Warden's shield!"
                    )
                )
            )
        }

        // Beat 2: When the Warden enters Emergency Overclock (<40% HP), Zeke dumps reserve pod power to Nova.
        val enteredOverclock = wardenId !in previous.authored.phases && wardenId in state.authored.phases
        if (!zekePodBayReserveChargeUsed && enteredOverclock) {
            zekePodBayReserveChargeUsed = true
            val maxHp = nova.combatant.stats.maxHp
            val healed = (maxHp - nova.hp).coerceIn(0, 45)
            val updatedNova = nova.copy(
                hp = nova.hp + healed,
                momentum = (nova.momentum + 1).coerceAtMost(3)
            )
            val extraLogs = buildList {
                if (healed > 0) {
                    add(
                        CombatLogEntry.Heal(
                            turn = state.round,
                            sourceId = "nova",
                            targetId = "nova",
                            amount = healed
                        )
                    )
                }
                add(
                    CombatLogEntry.PassiveTriggered(
                        turn = state.round,
                        actorId = "nova",
                        label = "Zeke · Pod Reserve Charge",
                        detail = "Hatch almost clear! Vents auxiliary charge to Nova (+1 Momentum)"
                    )
                )
            }
            return state.copy(
                combatants = state.combatants + ("nova" to updatedNova),
                log = state.log + extraLogs
            )
        }

        return state
    }

    private fun processNewLogEntries(previous: CombatState, updated: CombatState) {
        val previousSize = previous.log.size
        if (updated.log.size <= previousSize) return
        val newEntries = updated.log.drop(previousSize)
        val skippedActors = newEntries.filterIsInstance<CombatLogEntry.TurnSkipped>()
            .map { it.actorId }
            .toSet()
        var currentAction: CombatAction? = null
        newEntries.forEach { entry ->
            when (entry) {
                is CombatLogEntry.ActionQueued -> {
                    currentAction = entry.action
                    resetAtbMeter(entry.actorId)
                    combatFxEvents.tryEmit(CombatFxEvent.TurnQueued(entry.actorId))
                    if (shouldPauseForAttackAnimation(entry.action)) {
                        pauseForAttackAnimation()
                    }
                    if (entry.actorId !in skippedActors) {
                        playCombatActionSound(entry.action)
                    }
                    setCombatBanner(entry, updated, previous = previous)
                }
                is CombatLogEntry.Damage -> {
                    val isStatusTick = entry.sourceId.startsWith(STATUS_SOURCE_PREFIX)
                    val isReactiveHit = !isStatusTick && entry.sourceId != currentAction?.actorId
                    if (isReactiveHit) {
                        playCharacterAttackSound(entry.sourceId, null)
                    }
                    val effectDelayMs = actionEffectDelayMs(currentAction)
                    if (entry.amount == 0 && entry.element == "miss") {
                        val targetIsPlayer = entry.targetId in playerIdList
                        if (!targetIsPlayer && entry.targetId !in suppressMissLungeTargets) {
                            // Only trigger the miss lunge for non-player targets; players dodging should stay put.
                            triggerMissLunge(entry.targetId)
                        }
                    }
                    val showAttackFx = shouldShowAttackFx(entry, currentAction, updated)
                    val targetState = updated.combatants[entry.targetId]
                    val targetDefeated = targetState?.isAlive == false
                    if ((entry.isWeakness || entry.isVantage) && entry.amount > 0 && entry.sourceId in playerIdList) {
                        enemyDefinitions[entry.targetId]?.let { enemy ->
                            sessionStore.discoverEnemyWeakness(enemy.id, entry.element ?: "physical")
                        }
                    }
                    val fxElement = resolveImpactElement(entry, updated)
                    if (fxElement == "blocked" && entry.sourceId in playerIdList) {
                        maybePlayShieldBlockCue()
                    }
                    val tutorialAfterBasic = _combatTutorial.value
                    if (tutorialAfterBasic?.step == CombatTutorialStep.AWAIT_BASIC_RESULT &&
                        entry.sourceId == COMBAT_TUTORIAL_PLAYER_ID &&
                        entry.targetId == tutorialAfterBasic.targetId &&
                        (fxElement == "blocked" || tutorialAfterBasic.tutorialType == CombatTutorialType.LOADER_WEAKNESS)
                    ) {
                        scheduleTutorialExplanation(tutorialAfterBasic, CombatTutorialStep.BLOCKED_EXPLANATION, effectDelayMs)
                    }
                    val isGuardBroken = shouldEmitShieldBreak(entry, currentAction, previous, updated)
                    if (isGuardBroken) {
                        emitShieldBreak(entry.targetId, effectDelayMs)
                        maybePlayShieldBreakCue()
                    }
                    val tutorial = _combatTutorial.value
                    if (tutorial?.step == CombatTutorialStep.AWAIT_SHIELD_BREAK &&
                        entry.sourceId == COMBAT_TUTORIAL_PLAYER_ID &&
                        entry.targetId == tutorial.targetId
                    ) {
                        scheduleTutorialExplanation(tutorial, CombatTutorialStep.SUCCESS, effectDelayMs)
                    }
                    emitImpact(
                        entry = entry,
                        elementOverride = fxElement,
                        showAttackFx = showAttackFx,
                        targetDefeated = targetDefeated,
                        delayMs = effectDelayMs,
                        isGuardBreak = isGuardBroken,
                        targetPan = combatantStereoPan(entry.targetId, updated)
                    )
                    setCombatBanner(entry, updated, previous = previous)
                }
                is CombatLogEntry.WeaknessReward -> {
                    playBattleCue("weakness_resolve")
                    telemetry.record(
                        "weakness_cooldown_reduced",
                        mapOf(
                            "actor_id" to entry.actorId,
                            "cooldown_skill_ids" to entry.cooldownReductions.map { it.skillId },
                            "cooldown_count" to entry.cooldownReductions.size,
                            "snack_reduced" to (entry.snackCooldownFrom != null)
                        )
                    )
                    setCombatBanner(entry, updated, previous = previous)
                }
                is CombatLogEntry.Heal -> {
                    emitHeal(entry, actionEffectDelayMs(currentAction))
                    setCombatBanner(entry, updated, previous = previous)
                }
                is CombatLogEntry.StatusApplied -> {
                    val scan = currentAction as? CombatAction.SkillUse
                    if (scan?.skillId == "source_art_scan" && scan.actorId in playerIdList) {
                        enemyDefinitions[entry.targetId]?.let { enemy ->
                            val res = enemy.resistances
                            mapOf("physical" to res.physical, "burn" to res.burn,
                                "freeze" to res.freeze, "shock" to res.shock,
                                "acid" to res.acid, "source" to res.source)
                                .filterValues { (it ?: 0) < 0 }.keys.forEach {
                                    sessionStore.discoverEnemyWeakness(enemy.id, it)
                                }
                        }
                    }
                    maybePlayErosionWarningCue(entry, updated)
                    emitStatusApplied(entry, actionEffectDelayMs(currentAction))
                    setCombatBanner(entry, updated, currentAction, previous = previous)
                }
                is CombatLogEntry.Outcome -> {
                    val outcomeType = when (entry.result) {
                        is CombatOutcome.Victory -> CombatFxEvent.CombatOutcomeFx.OutcomeType.VICTORY
                        is CombatOutcome.Defeat -> CombatFxEvent.CombatOutcomeFx.OutcomeType.DEFEAT
                        CombatOutcome.Retreat -> CombatFxEvent.CombatOutcomeFx.OutcomeType.RETREAT
                    }
                    when (outcomeType) {
                        // Victory stinger is triggered by the UI right when the "Spoils Recovered"
                        // dialog appears (after hit/knockout animations settle), not on the killing blow.
                        CombatFxEvent.CombatOutcomeFx.OutcomeType.VICTORY -> Unit
                        CombatFxEvent.CombatOutcomeFx.OutcomeType.DEFEAT -> playBattleCue("defeat")
                        CombatFxEvent.CombatOutcomeFx.OutcomeType.RETREAT -> playBattleCue("retreat")
                    }
                    combatFxEvents.tryEmit(
                        CombatFxEvent.CombatOutcomeFx(
                            outcome = outcomeType
                        )
                    )
                    setCombatBanner(entry, updated, previous = previous)
                    if (updated.outcome != null) {
                        readyQueue.clear()
                        enemyTurnJob?.cancel()
                        enemyTurnJob = null
                        cancelTimedPrompt()
                        setAwaitingAction(null)
                    }
                }
                is CombatLogEntry.StatusExpired,
                is CombatLogEntry.TurnSkipped,
                is CombatLogEntry.PassiveTriggered -> setCombatBanner(entry, updated, previous = previous)
            }
        }
        if (currentAction != null) {
            bannerSession = null
        }
        val newlyBroken = updated.combatants.mapNotNull { (id, updatedState) ->
            val before = previous.combatants[id]?.breakTurns ?: 0
            if (before <= 0 && updatedState.breakTurns > 0) id else null
        }
        if (newlyBroken.isNotEmpty()) {
            maybePlayStabilityBreakCue()
            newlyBroken.forEach { emitShieldBreak(it, actionEffectDelayMs(currentAction)) }
            _atbMeters.update { existing ->
                if (existing.isEmpty()) existing else existing + newlyBroken.associateWith { 0f }
            }
            newlyBroken.forEach { removeFromReadyQueue(it) }
        }
        if (updated.outcome == null) {
            val interrupted = newEntries.filterIsInstance<CombatLogEntry.TurnSkipped>()
                .lastOrNull { it.reason.endsWith(" interrupted") }
            val broken = newlyBroken.filter { updated.combatants[it]?.isAlive == true }
            val skillAction = currentAction as? CombatAction.SkillUse
            val skillAttribution = skillAction?.let { action ->
                val actorName = combatantName(updated, action.actorId)
                val skillTitle = skillById[action.skillId]?.name
                if (skillTitle != null) "$actorName · $skillTitle" else actorName
            }
            val skillByPlayer = skillAction?.let { action ->
                updated.combatants[action.actorId]?.combatant?.side != CombatSide.ENEMY
            } ?: false
            when {
                interrupted != null -> setCombatBanner(interrupted, updated, previous = previous)
                broken.isNotEmpty() -> _combatBanner.value = CombatBannerMessage(
                    id = UUID.randomUUID().toString(),
                    primary = "Stability Break",
                    secondary = broken.joinToString { combatantName(updated, it) } + " · Turn delayed",
                    accent = CombatBannerAccent.SHOCK,
                    icon = CombatBannerIcon.BURST,
                    importance = CombatBannerImportance.IMPORTANT,
                    actorLabel = skillAttribution,
                    isPlayerActor = skillByPlayer
                )
                skillAction != null &&
                    skillById[skillAction.skillId]?.combatTags.orEmpty().contains("guard_break") -> {
                    val removed = updated.combatants.keys.filter { id ->
                        lostBlockingStatus(previous.combatants[id], updated.combatants[id])
                    }
                    if (removed.isNotEmpty()) _combatBanner.value = CombatBannerMessage(
                        id = UUID.randomUUID().toString(),
                        primary = "Guard Broken",
                        secondary = removed.joinToString { combatantName(updated, it) },
                        accent = CombatBannerAccent.PHYSICAL,
                        icon = CombatBannerIcon.GUARD,
                        importance = CombatBannerImportance.IMPORTANT,
                        actorLabel = skillAttribution,
                        isPlayerActor = skillByPlayer
                    )
                }
            }
        }
    }

    private fun actionEffectDelayMs(action: CombatAction?): Long =
        when (action) {
            is CombatAction.SkillUse,
            is CombatAction.ItemUse,
            is CombatAction.SnackUse -> ACTION_INTRO_PAUSE_MS
            else -> 0L
        }

    private fun combatantStereoPan(combatantId: String, state: CombatState? = _state.value): Float {
        val current = state ?: return 0f
        val unit = current.combatants[combatantId] ?: return 0f
        val sameSide = current.combatants.values
            .filter { it.combatant.side == unit.combatant.side }
            .map { it.combatant.id }
        if (sameSide.size <= 1) return 0f
        val idx = sameSide.indexOf(combatantId)
        if (idx < 0) return 0f
        val norm = (idx.toFloat() / (sameSide.size - 1).toFloat()) * 2f - 1f
        return (norm * 0.45f).coerceIn(-0.5f, 0.5f)
    }

    private fun shouldShowAttackFx(
        entry: CombatLogEntry.Damage,
        action: CombatAction?,
        state: CombatState
    ): Boolean {
        if (entry.element == "miss" || entry.amount <= 0) return false
        if (entry.sourceId.startsWith(STATUS_SOURCE_PREFIX)) return false
        return when (action) {
            is CombatAction.BasicAttack -> entry.sourceId == action.actorId
            is CombatAction.SkillUse -> entry.sourceId == action.actorId
            else -> false
        }
    }

    private fun emitImpact(
        entry: CombatLogEntry.Damage,
        elementOverride: String?,
        showAttackFx: Boolean,
        targetDefeated: Boolean,
        delayMs: Long,
        isGuardBreak: Boolean = false,
        targetPan: Float = 0f
    ) {
        val fireImpact: () -> Unit = {
            if (entry.amount > 0 && entry.element != "miss") {
                val isHeavy = entry.critical || isGuardBreak || entry.isWeakness || entry.isBrokenBonus || targetDefeated
                val impactAudio = audioRouter.commandsForBattleImpact(
                    isCrit = entry.critical,
                    isHeavy = isHeavy,
                    isShieldBreak = isGuardBreak,
                    pan = targetPan
                )
                emitAudio(impactAudio)
            }
            combatFxEvents.tryEmit(
                CombatFxEvent.Impact(
                    sourceId = entry.sourceId,
                    targetId = entry.targetId,
                    amount = entry.amount,
                    element = elementOverride ?: entry.element,
                    critical = entry.critical,
                    isWeakness = entry.isWeakness,
                    isBrokenBonus = entry.isBrokenBonus,
                    isGuardBreak = isGuardBreak,
                    showAttackFx = showAttackFx,
                    targetDefeated = targetDefeated
                )
            )
            if (targetDefeated) {
                combatFxEvents.tryEmit(CombatFxEvent.Knockout(entry.targetId))
            }
        }
        if (delayMs <= 0L) {
            fireImpact()
            return
        }
        viewModelScope.launch {
            delay(delayMs)
            fireImpact()
        }
    }

    private fun resolveImpactElement(entry: CombatLogEntry.Damage, state: CombatState): String? {
        val normalized = entry.element?.trim()?.lowercase(Locale.getDefault())
        if (entry.amount != 0) return entry.element
        if (normalized == "miss") return entry.element
        val target = state.combatants[entry.targetId] ?: return entry.element
        val blocked = target.statusEffects.any { effect ->
            when (effect.id.trim().lowercase(Locale.getDefault())) {
                "invulnerable", "shield", "guard" -> effect.stacks > 0
                else -> false
            }
        }
        return if (blocked) "blocked" else entry.element
    }

    private fun emitHeal(entry: CombatLogEntry.Heal, delayMs: Long) {
        if (delayMs <= 0L) {
            combatFxEvents.tryEmit(
                CombatFxEvent.Heal(
                    sourceId = entry.sourceId,
                    targetId = entry.targetId,
                    amount = entry.amount
                )
            )
            return
        }
        viewModelScope.launch {
            delay(delayMs)
            combatFxEvents.tryEmit(
                CombatFxEvent.Heal(
                    sourceId = entry.sourceId,
                    targetId = entry.targetId,
                    amount = entry.amount
                )
            )
        }
    }

    private fun emitShieldBreak(targetId: String, delayMs: Long) {
        if (delayMs <= 0L) {
            combatFxEvents.tryEmit(CombatFxEvent.ShieldBreak(targetId = targetId))
            return
        }
        viewModelScope.launch {
            delay(delayMs)
            combatFxEvents.tryEmit(CombatFxEvent.ShieldBreak(targetId = targetId))
        }
    }

    private fun emitSupportCue(
        actorId: String,
        skillName: String,
        targetIds: List<String>,
        delayMs: Long
    ) {
        if (delayMs <= 0L) {
            combatFxEvents.tryEmit(
                CombatFxEvent.SupportCue(
                    actorId = actorId,
                    skillName = skillName,
                    targetIds = targetIds
                )
            )
            return
        }
        viewModelScope.launch {
            delay(delayMs)
            combatFxEvents.tryEmit(
                CombatFxEvent.SupportCue(
                    actorId = actorId,
                    skillName = skillName,
                    targetIds = targetIds
                )
            )
        }
    }

    private fun maybePlayShieldBlockCue() {
        val now = elapsedRealtime()
        if (now - lastShieldBlockCueAtMs < 280L) return
        lastShieldBlockCueAtMs = now
        playBattleCue("shield_block")
    }

    private fun maybePlayShieldBreakCue() {
        val now = elapsedRealtime()
        if (now - lastShieldBreakCueAtMs < 280L) return
        lastShieldBreakCueAtMs = now
        playBattleCue("shield_break")
    }

    private fun maybePlayStabilityBreakCue() {
        val now = elapsedRealtime()
        if (now - lastStabilityBreakCueAtMs < 500L) return
        lastStabilityBreakCueAtMs = now
        playBattleCue("stability_break")
    }

    private fun maybePlayErosionWarningCue(entry: CombatLogEntry.StatusApplied, state: CombatState) {
        val normalizedStatus = entry.statusId.trim().lowercase(Locale.getDefault())
        if (normalizedStatus !in EROSION_AUDIO_STATUS_IDS) return
        val targetSide = state.combatants[entry.targetId]?.combatant?.side ?: return
        if (targetSide != CombatSide.PLAYER && targetSide != CombatSide.ALLY) return
        val now = elapsedRealtime()
        if (now - lastErosionWarningCueAtMs < EROSION_WARNING_AUDIO_COOLDOWN_MS) return
        lastErosionWarningCueAtMs = now
        playBattleCue("erosion_warning")
    }

    private fun shouldEmitShieldBreak(
        entry: CombatLogEntry.Damage,
        currentAction: CombatAction?,
        previous: CombatState,
        updated: CombatState
    ): Boolean {
        if (entry.sourceId !in playerIdList) return false
        val skillUse = currentAction as? CombatAction.SkillUse ?: return false
        if (skillUse.actorId != entry.sourceId) return false
        val skill = skillById[skillUse.skillId] ?: return false
        val guardBreak = skill.combatTags.orEmpty().any { tag -> tag.equals("guard_break", ignoreCase = true) }
        if (!guardBreak) return false
        return lostBlockingStatus(previous.combatants[entry.targetId], updated.combatants[entry.targetId])
    }

    private fun lostBlockingStatus(before: CombatantState?, after: CombatantState?): Boolean {
        fun hasBlockingStatus(state: CombatantState?) = state?.statusEffects.orEmpty().any {
            it.stacks > 0 && it.id.lowercase(Locale.ROOT) in setOf("invulnerable", "guard", "shield")
        }
        return hasBlockingStatus(before) && !hasBlockingStatus(after)
    }

    private fun emitStatusApplied(entry: CombatLogEntry.StatusApplied, delayMs: Long) {
        if (delayMs <= 0L) {
            combatFxEvents.tryEmit(
                CombatFxEvent.StatusApplied(
                    targetId = entry.targetId,
                    statusId = entry.statusId,
                    stacks = entry.stacks,
                    displayLabel = CombatClarity.statusAppliedLabel(entry, statusDisplayName(entry.statusId))
                )
            )
            return
        }
        viewModelScope.launch {
            delay(delayMs)
            combatFxEvents.tryEmit(
                CombatFxEvent.StatusApplied(
                    targetId = entry.targetId,
                    statusId = entry.statusId,
                    stacks = entry.stacks,
                    displayLabel = CombatClarity.statusAppliedLabel(entry, statusDisplayName(entry.statusId))
                )
            )
        }
    }



    private fun initializeAtbMeters() {
        val initial = (playerCombatants + enemyCombatants).associate { combatant ->
            val isFriendly = combatant.side == CombatSide.PLAYER || combatant.side == CombatSide.ALLY
            val seed = when {
                encounterIsAmbush && isFriendly -> random.nextDouble(0.10, 0.25)
                encounterIsAmbush && !isFriendly -> random.nextDouble(0.78, 0.95)
                encounterIsPreemptive && isFriendly -> random.nextDouble(0.75, 0.92)
                encounterIsPreemptive && !isFriendly -> random.nextDouble(0.10, 0.30)
                isFriendly -> random.nextDouble(0.4, 0.8)
                else -> random.nextDouble(0.2, 0.6)
            }
            val atbBonus = if (isFriendly) {
                com.example.starborn.domain.combat.AccessoryPassives.initialAtbBonus(combatant.accessoryPassiveId)
            } else {
                0f
            }
            val hasOwnTurn = AuthoredEncounterRules.linkedOwner(combatant.id, enemyDefinitions) == null
            combatant.id to if (hasOwnTurn) (seed.toFloat() + atbBonus).coerceAtMost(0.98f) else 0f
        }
        _atbMeters.value = initial
    }

    private fun startAtbTicker() {
        if (atbJob != null) return
        atbJob = viewModelScope.launch {
            var last = elapsedRealtime()
            while (isActive) {
                delay(50)
                val now = elapsedRealtime()
                val delta = (now - last) / 1000f
                last = now
                advanceAtb(delta)
            }
        }
    }

    private fun advanceAtb(deltaSeconds: Float) {
        val currentState = _state.value ?: return
        if (currentState.outcome != null) return
        if (isAtbPaused()) return
        val meters = _atbMeters.value.toMutableMap()
        val recoveredBreaks = mutableListOf<String>()
        val newlyReadyPlayers = mutableListOf<String>()
        currentState.turnOrder.forEach { slot ->
            val id = slot.combatantId
            val combatantState = currentState.combatants[id] ?: return@forEach
            if (!combatantState.isAlive || AuthoredEncounterRules.linkedOwner(id, enemyDefinitions) != null) {
                meters[id] = 0f
                removeFromReadyQueue(id)
                return@forEach
            }
            if (readyQueue.contains(id)) {
                meters[id] = 1f
                return@forEach
            }
            val speed = combatantState.effectiveSpeed()
            val breakTurns = combatantState.breakTurns.coerceAtLeast(0)
            val breakSlowdown = if (breakTurns > 0) breakTurns.toFloat() else 1f
            val gain = deltaSeconds * speed / ATB_SPEED_SCALE / breakSlowdown
            val current = meters.getOrElse(id) { 0f }
            val next = (current + gain).coerceIn(0f, 1f)
            meters[id] = next
            if (next >= 0.999f) {
                if (breakTurns > 0) {
                    recoveredBreaks += id
                }
                readyQueue.add(id)
                meters[id] = 1f
                if (id in playerIdList) {
                    newlyReadyPlayers += id
                }
                updateActiveActorFromQueue()
            }
        }
        _atbMeters.value = meters
        if (recoveredBreaks.isNotEmpty()) {
            updateState { state ->
                val updated = state.combatants.mapValues { (id, combatant) ->
                    if (id in recoveredBreaks && combatant.breakTurns > 0) {
                        combatant.copy(breakTurns = 0)
                    } else {
                        combatant
                    }
                }
                state.copy(combatants = updated)
            }
        }
        newlyReadyPlayers.forEach { id ->
            resolveUnableToActPlayerTurnIfNeeded(id)
        }
        tryProcessEnemyTurns()
    }

    private fun resolveUnableToActPlayerTurnIfNeeded(actorId: String): Boolean {
        if (CombatPlaytestBridge.isOpMode) return false
        if (_combatTutorial.value != null) return false
        val snapshot = _state.value ?: return false
        if (snapshot.outcome != null) return false
        val actorState = snapshot.combatants[actorId] ?: return false
        if (!actorState.isAlive) return false
        val hasSkipStatus = actorState.statusEffects.any { effect ->
            !statusRegistry.definition(effect.id)?.skipReason.isNullOrBlank()
        }
        if (!hasSkipStatus) return false

        val recentered = com.example.starborn.domain.combat.TalentEffects.recenter(snapshot, actorId, statusRegistry)
        if (recentered !== snapshot && recentered != snapshot) {
            updateState { recentered }
            val afterRecenter = _state.value?.combatants?.get(actorId) ?: return false
            val stillSkipped = afterRecenter.statusEffects.any { effect ->
                !statusRegistry.definition(effect.id)?.skipReason.isNullOrBlank()
            }
            if (!stillSkipped) return false
        }

        updateState { current ->
            if (current.combatants[actorId]?.isAlive != true) return@updateState current
            actionProcessor.execute(current, CombatAction.Defend(actorId), ::victoryReward).applyOutcomeResults(current)
        }
        clearAwaitingAction(actorId)
        concludeActorTurn(actorId)
        return true
    }

    private fun resetAtbMeter(id: String) {
        _atbMeters.update { existing ->
            if (existing.isEmpty()) existing else existing + (id to 0f)
        }
    }

    private fun CombatantState.effectiveSpeed(): Int {
        if (buffs.isEmpty()) return combatant.stats.speed.coerceAtLeast(1)
        var speedBonus = 0
        var agilityBonus = 0
        buffs.forEach { buff ->
            when (buff.effect.stat.trim().lowercase(Locale.getDefault())) {
                "speed", "spd" -> speedBonus += buff.effect.value
                "agility", "agi" -> agilityBonus += buff.effect.value
            }
        }
        val agilitySpeed = CombatFormulas.speed(0, agilityBonus).roundToInt()
        return (combatant.stats.speed + speedBonus + agilitySpeed).coerceAtLeast(1)
    }

    private fun boostAtb(targetId: String, amount: Float) {
        if (amount <= 0f) return
        val state = _state.value ?: return
        val targetState = state.combatants[targetId] ?: return
        if (!targetState.isAlive) return
        val current = _atbMeters.value[targetId] ?: 0f
        val next = (current + amount).coerceIn(0f, 1f)
        _atbMeters.update { existing ->
            if (existing.isEmpty()) existing else existing + (targetId to next)
        }
        if (next >= 0.999f && !readyQueue.contains(targetId)) {
            readyQueue.add(targetId)
            updateActiveActorFromQueue(stateOverride = state)
        }
    }

    private fun clearAwaitingAction(actorId: String) {
        if (_awaitingAction.value == actorId) {
            setAwaitingAction(null)
        }
    }

    private data class BannerSession(
        val id: String,
        val actorId: String,
        val actorLabel: String,
        val isPlayerActor: Boolean,
        val primary: String,
        val secondary: String?,
        val accent: CombatBannerAccent,
        val icon: CombatBannerIcon?
    )

    private fun setCombatBanner(
        entry: CombatLogEntry,
        state: CombatState,
        currentAction: CombatAction? = null,
        previous: CombatState? = null
    ) {
        when (combatTextVerbosity) {
            CombatTextVerbosity.VERBOSE -> {
                val message = describeEntry(entry, state).orEmpty().trim()
                if (message.isNotBlank()) {
                    bannerSession = null
                    _combatBanner.value = CombatBannerMessage(
                        id = UUID.randomUUID().toString(),
                        primary = message,
                        accent = CombatBannerAccent.DEFAULT,
                        icon = null
                    )
                }
                return
            }
            else -> Unit
        }

        val update = when (entry) {
            is CombatLogEntry.ActionQueued -> bannerForActionQueued(entry, state, previous)
            is CombatLogEntry.Damage -> bannerForDamage(entry, state)
            is CombatLogEntry.Heal -> bannerForHeal(entry, state, currentAction)
            is CombatLogEntry.StatusApplied -> bannerForStatusApplied(entry, state, currentAction)
            is CombatLogEntry.StatusExpired -> bannerForStatusExpired(entry, state)
            is CombatLogEntry.TurnSkipped -> bannerForTurnSkipped(entry, state)
            is CombatLogEntry.Outcome -> bannerForOutcome(entry)
            is CombatLogEntry.WeaknessReward -> bannerForWeaknessReward(entry, state)
            is CombatLogEntry.PassiveTriggered -> bannerForPassiveTriggered(entry, state)
        }
        if (update != null) {
            _combatBanner.value = update
        } else if (entry is CombatLogEntry.ActionQueued) {
            clearCombatBanner()
        }
    }

    private fun bannerForActionQueued(
        entry: CombatLogEntry.ActionQueued,
        state: CombatState,
        previous: CombatState? = null
    ): CombatBannerMessage? {
        if (entry.action is CombatAction.BasicAttack) {
            clearCombatBanner()
            return null
        }
        val actorId = entry.actorId
        val actorLabel = combatantName(state, actorId)
        val isPlayerActor = state.combatants[actorId]?.combatant?.side != CombatSide.ENEMY
        val actionDescriptor = actionDescriptor(entry.action)
        val primary = actionDescriptor.label
        val momentumSpent = if (isPlayerActor && entry.action is CombatAction.SkillUse) {
            previous?.combatants?.get(actorId)?.momentum ?: 0
        } else 0
        val secondary = when {
            (entry.action as? CombatAction.SkillUse)?.skillId in setOf("gathering_silence", "avatar_recalibration", "vent_exposure") ->
                "Recovery window — attack or heal"
            momentumSpent == 1 -> "Overcharge I · +25% Power"
            momentumSpent == 2 -> "Overcharge II · +50% Power · -1 CD"
            momentumSpent >= 3 -> "Max Overcharge · +80% Power · Crit"
            else -> null
        }
        val session = BannerSession(
            id = UUID.randomUUID().toString(),
            actorId = actorId,
            actorLabel = actorLabel,
            isPlayerActor = isPlayerActor,
            primary = primary,
            secondary = secondary,
            accent = actionDescriptor.accent ?: accentForActor(actorId, state),
            icon = actionDescriptor.icon
        )
        bannerSession = session
        if (!shouldShowActionBanner(actorId = actorId, action = entry.action, state = state)) {
            return null
        }
        return CombatBannerMessage(
            id = session.id,
            primary = session.primary,
            secondary = session.secondary,
            accent = session.accent,
            icon = session.icon,
            actorLabel = session.actorLabel,
            isPlayerActor = session.isPlayerActor
        )
    }

    private fun bannerForDamage(
        entry: CombatLogEntry.Damage,
        state: CombatState
    ): CombatBannerMessage? {
        return null // Suppress all damage banners including DOT as requested
    }

    private fun bannerForHeal(
        entry: CombatLogEntry.Heal,
        state: CombatState,
        currentAction: CombatAction?
    ): CombatBannerMessage? {
        if (combatTextVerbosity == CombatTextVerbosity.MINIMAL) return null
        val isStatusTick = entry.sourceId.startsWith(STATUS_SOURCE_PREFIX)
        if (isStatusTick) return null

        val session = bannerSession?.takeIf { it.actorId == entry.sourceId }
        val actionFallback = currentAction?.takeIf { it.actorId == entry.sourceId }
        val primary = session?.primary ?: run {
            actionFallback?.let { actionDescriptor(it).label } ?: "Heal"
        }
        val messageId = session?.id ?: UUID.randomUUID().toString()
        val icon = session?.icon ?: actionFallback?.let { actionDescriptor(it).icon } ?: CombatBannerIcon.HEAL
        val fallbackActor = combatantName(state, entry.sourceId)
        val fallbackIsPlayer = state.combatants[entry.sourceId]?.combatant?.side != CombatSide.ENEMY
        return CombatBannerMessage(
            id = messageId,
            primary = primary,
            secondary = session?.secondary,
            accent = CombatBannerAccent.HEAL,
            icon = icon,
            importance = CombatBannerImportance.IMPORTANT,
            actorLabel = session?.actorLabel ?: fallbackActor,
            isPlayerActor = session?.isPlayerActor ?: fallbackIsPlayer
        )
    }

    private fun bannerForStatusApplied(
        entry: CombatLogEntry.StatusApplied,
        state: CombatState,
        currentAction: CombatAction?
    ): CombatBannerMessage? {
        val targetIsPlayer = entry.targetId in playerIdList
        if (combatTextVerbosity != CombatTextVerbosity.VERBOSE && !targetIsPlayer) return null

        val statusName = statusDisplayName(entry.statusId)
        val statusLabel = CombatClarity.statusAppliedLabel(entry, statusName)
        val importance = if (targetIsPlayer) CombatBannerImportance.IMPORTANT else CombatBannerImportance.NORMAL
        val session = bannerSession?.takeIf { actionOwnsStatusBanner(currentAction, entry) }
        val primary = session?.primary ?: statusLabel
        val secondary = if (session != null) {
            listOfNotNull(session.secondary, statusLabel.takeIf { !it.equals(primary, ignoreCase = true) })
                .joinToString(" · ")
                .ifBlank { null }
        } else null
        return CombatBannerMessage(
            id = session?.id ?: UUID.randomUUID().toString(),
            primary = primary,
            secondary = secondary,
            accent = accentForStatus(entry.statusId),
            icon = session?.icon ?: CombatBannerIcon.STATUS,
            importance = importance,
            actorLabel = session?.actorLabel ?: combatantName(state, entry.targetId),
            isPlayerActor = session?.isPlayerActor ?: targetIsPlayer
        )
    }

    private fun actionOwnsStatusBanner(
        action: CombatAction?,
        entry: CombatLogEntry.StatusApplied
    ): Boolean =
        when (action) {
            is CombatAction.SkillUse -> {
                action.targetIds.isEmpty() ||
                    entry.targetId == action.actorId ||
                    entry.targetId in action.targetIds ||
                    skillById[action.skillId]?.let { skill ->
                        isSupportSkill(skill) && entry.targetId in playerIdList
                    } == true
            }
            is CombatAction.ItemUse -> entry.targetId == action.actorId || entry.targetId == action.targetId
            is CombatAction.SnackUse -> entry.targetId == action.actorId || entry.targetId == action.targetId
            else -> false
        }

    private fun bannerForStatusExpired(
        entry: CombatLogEntry.StatusExpired,
        state: CombatState
    ): CombatBannerMessage? {
        if (!entry.cleansed) return null
        return CombatBannerMessage(
            id = UUID.randomUUID().toString(),
            primary = "Cleansed ${statusDisplayName(entry.statusId)}",
            secondary = combatantName(state, entry.targetId),
            accent = CombatBannerAccent.HEAL,
            icon = CombatBannerIcon.STATUS,
            importance = CombatBannerImportance.IMPORTANT
        )
    }

    private fun bannerForTurnSkipped(
        entry: CombatLogEntry.TurnSkipped,
        state: CombatState
    ): CombatBannerMessage? {
        if (entry.reason.endsWith(" interrupted")) {
            bannerSession = null
            return CombatBannerMessage(
                id = UUID.randomUUID().toString(),
                primary = "Attack Interrupted",
                secondary = "${combatantName(state, entry.actorId)} · ${entry.reason.removeSuffix(" interrupted")}",
                accent = CombatBannerAccent.SHOCK,
                icon = CombatBannerIcon.BURST,
                importance = CombatBannerImportance.IMPORTANT
            )
        }
        val chargingWeapon = chargingWeaponName(entry.reason)
        if (chargingWeapon == null && combatTextVerbosity != CombatTextVerbosity.VERBOSE && entry.actorId !in playerIdList) {
            return null
        }
        val reason = chargingWeapon?.let { "$it..." } ?: skipReasonLabel(entry.reason)
        bannerSession = null
        return CombatBannerMessage(
            id = UUID.randomUUID().toString(),
            primary = reason,
            accent = CombatBannerAccent.DEFAULT,
            icon = if (chargingWeapon != null) CombatBannerIcon.ATTACK else CombatBannerIcon.STATUS,
            importance = if (chargingWeapon != null) CombatBannerImportance.IMPORTANT else CombatBannerImportance.IMPORTANT,
            actorLabel = combatantName(state, entry.actorId),
            isPlayerActor = entry.actorId in playerIdList
        )
    }

    private fun bannerForWeaknessReward(entry: CombatLogEntry.WeaknessReward, state: CombatState): CombatBannerMessage {
        bannerSession = null
        val shiftedCooldowns = entry.cooldownReductions.map { shift ->
            val skillName = skillById[shift.skillId]?.name ?: shift.skillId.replace('_', ' ')
            "$skillName cooldown: ${shift.fromTurns} -> ${shift.toTurns}"
        }
        val snackShift = if (entry.snackCooldownFrom != null && entry.snackCooldownTo != null) {
            "Snack cooldown: ${entry.snackCooldownFrom} -> ${entry.snackCooldownTo}"
        } else {
            null
        }
        val reductions = shiftedCooldowns + listOfNotNull(snackShift)
        val shiftSummary = when (reductions.size) {
            1 -> reductions.single()
            else -> "Active cooldowns reduced by 1"
        }
        return CombatBannerMessage(
            id = UUID.randomUUID().toString(),
            primary = "Weakness exploited",
            secondary = shiftSummary,
            accent = CombatBannerAccent.SHOCK,
            icon = CombatBannerIcon.BURST,
            tags = listOf("Weakness", "Cooldown -1"),
            importance = CombatBannerImportance.IMPORTANT,
            actorLabel = combatantName(state, entry.actorId),
            isPlayerActor = entry.actorId in playerIdList
        )
    }

    private fun bannerForPassiveTriggered(entry: CombatLogEntry.PassiveTriggered, state: CombatState): CombatBannerMessage {
        return CombatBannerMessage(
            id = UUID.randomUUID().toString(),
            primary = entry.label,
            secondary = entry.detail,
            accent = CombatBannerAccent.SHOCK,
            icon = CombatBannerIcon.BURST,
            tags = listOf("Passive"),
            importance = CombatBannerImportance.IMPORTANT,
            actorLabel = combatantName(state, entry.actorId),
            isPlayerActor = entry.actorId in playerIdList
        )
    }

    private fun bannerForOutcome(entry: CombatLogEntry.Outcome): CombatBannerMessage? {
        bannerSession = null
        return null
    }

    private data class ActionDescriptor(
        val label: String,
        val icon: CombatBannerIcon,
        val accent: CombatBannerAccent? = null
    )

    private fun actionDescriptor(action: CombatAction): ActionDescriptor =
        when (action) {
            is CombatAction.BasicAttack -> ActionDescriptor(label = "Strike", icon = CombatBannerIcon.ATTACK)
            is CombatAction.SkillUse -> ActionDescriptor(
                label = skillById[action.skillId]?.name ?: "Skill",
                icon = CombatBannerIcon.SKILL
            )
            is CombatAction.ItemUse -> ActionDescriptor(
                label = itemDisplayName(action.itemId),
                icon = CombatBannerIcon.ITEM
            )
            is CombatAction.SnackUse -> ActionDescriptor(
                label = itemDisplayName(action.snackItemId),
                icon = CombatBannerIcon.SNACK
            )
            is CombatAction.Defend -> ActionDescriptor(label = "Guard", icon = CombatBannerIcon.GUARD)
            is CombatAction.Flee -> ActionDescriptor(label = "Retreat", icon = CombatBannerIcon.RETREAT)
        }

    private fun shouldShowActionBanner(
        actorId: String,
        action: CombatAction,
        state: CombatState
    ): Boolean {
        val side = state.combatants[actorId]?.combatant?.side
        val isEnemy = side == CombatSide.ENEMY
        return when (combatTextVerbosity) {
            CombatTextVerbosity.MINIMAL -> !isEnemy
            CombatTextVerbosity.STANDARD -> !isEnemy || action !is CombatAction.BasicAttack
            CombatTextVerbosity.VERBOSE -> true
        }
    }

    private fun combatantName(state: CombatState, combatantId: String): String =
        state.combatants[combatantId]?.combatant?.name ?: combatantId

    private fun accentForActor(actorId: String, state: CombatState): CombatBannerAccent {
        val normalized = actorId.lowercase(Locale.getDefault()).removePrefix("player_")
        return when {
            normalized.contains("nova") -> CombatBannerAccent.NOVA
            normalized.contains("zeke") -> CombatBannerAccent.ZEKE
            normalized.contains("orion") -> CombatBannerAccent.ORION
            normalized.contains("gh0st") || normalized.contains("ghost") -> CombatBannerAccent.GHOST
            state.combatants[actorId]?.combatant?.side == CombatSide.ENEMY -> CombatBannerAccent.ENEMY
            else -> CombatBannerAccent.DEFAULT
        }
    }

    private fun statusDisplayName(statusId: String): String =
        statusRegistry.definition(statusId)?.displayName?.takeIf { it.isNotBlank() }
            ?: statusRegistry.definition(statusId)?.name?.takeIf { it.isNotBlank() }
            ?: CombatClarity.statusName(statusId)

    private fun accentForStatus(statusId: String): CombatBannerAccent {
        val element = statusRegistry.definition(statusId)?.tick?.element
        return accentForElement(element)
    }

    private fun accentForElement(element: String?): CombatBannerAccent {
        val normalized = element?.trim()?.lowercase(Locale.getDefault())
        return when (normalized) {
            "miss" -> CombatBannerAccent.MISS
            "heal" -> CombatBannerAccent.HEAL
            "fire", "burn" -> CombatBannerAccent.BURN
            "ice", "freeze" -> CombatBannerAccent.FREEZE
            "lightning", "shock" -> CombatBannerAccent.SHOCK
            "poison", "acid", "corrosion" -> CombatBannerAccent.ACID
            "source", "harmonic", "psychic", "psionic", "void" -> CombatBannerAccent.SOURCE
            "physical" -> CombatBannerAccent.PHYSICAL
            else -> CombatBannerAccent.DEFAULT
        }
    }

    private fun skipReasonLabel(reason: String): String {
        val cleaned = reason.trim()
        val lowered = cleaned.lowercase(Locale.getDefault())
        val withoutIs = if (lowered.startsWith("is ")) cleaned.drop(3) else cleaned
        return withoutIs.replace('_', ' ').trim().replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
        }
    }

    private fun chargingWeaponName(reason: String): String? {
        val match = Regex("""\bcharging\s+(.+)$""", RegexOption.IGNORE_CASE)
            .find(reason.trim())
        val weapon = match?.groupValues?.getOrNull(1)?.trim().orEmpty()
        return weapon.takeIf { it.isNotBlank() }
    }

    private fun concludeActorTurn(actorId: String) {
        removeFromReadyQueue(actorId, updateActive = false)
        resetAtbMeter(actorId)
        updateActiveActorFromQueue()
        tryProcessEnemyTurns()
    }

    private fun removeFromReadyQueue(actorId: String, updateActive: Boolean = true) {
        val index = readyQueue.indexOf(actorId)
        if (index >= 0) {
            readyQueue.removeAt(index)
            if (actorId in playerIdList && _awaitingAction.value == actorId) {
                setAwaitingAction(null)
            }
            if (updateActive && index == 0) {
                updateActiveActorFromQueue()
            }
        }
    }

    private fun updateActiveActorFromQueue(stateOverride: CombatState? = null) {
        val state = stateOverride ?: _state.value ?: return
        val head = readyQueue.firstOrNull() ?: return
        val idx = state.turnOrder.indexOfFirst { it.combatantId == head }
        if (idx >= 0 && state.activeTurnIndex != idx) {
            _state.value = state.copy(activeTurnIndex = idx)
        }
    }

    private fun pruneReadyActors(state: CombatState) {
        if (readyQueue.isEmpty()) return
        val iterator = readyQueue.listIterator()
        var removed = false
        while (iterator.hasNext()) {
            val id = iterator.next()
            val alive = state.combatants[id]?.isAlive == true
            if (!alive || state.outcome != null) {
                iterator.remove()
                resetAtbMeter(id)
                if (_awaitingAction.value == id) {
                    setAwaitingAction(null)
                }
                removed = true
            }
        }
        if (state.outcome != null) {
            readyQueue.clear()
            enemyTurnJob?.cancel()
            enemyTurnJob = null
            cancelTimedPrompt()
            setAwaitingAction(null)
        } else if (removed) {
            updateActiveActorFromQueue(state)
        }
    }

    private fun tryProcessEnemyTurns() {
        val state = _state.value ?: return
        if (state.outcome != null) return
        if (isAtbPaused()) return
        if (enemyTurnsBlockedUntilMs > currentTimeMs()) {
            scheduleEnemyTurnResume()
            return
        }
        if (enemyTurnJob?.isActive == true) return
        val readyEnemy = readyQueue.firstOrNull { id ->
            id in enemyIdList && state.combatants[id]?.isAlive == true
        } ?: return
        enemyTurnJob = viewModelScope.launch {
            executeEnemyTurn(readyEnemy)
        }
    }

    private suspend fun executeEnemyTurn(enemyId: String) {
        pauseAtbForAnimation()
        try {
            val snapshot = _state.value
            val enemyStateSnapshot = snapshot?.combatants?.get(enemyId)
            if (snapshot == null || enemyStateSnapshot == null || !enemyStateSnapshot.isAlive) {
                removeFromReadyQueue(enemyId)
                updateActiveActorFromQueue()
                enemyTurnJob = null
                tryProcessEnemyTurns()
                return
            }
            if (executeAuthoredWaitOrPreparation(enemyId)) return
            val action = authoredEnemyAction(enemyId) ?: return
            val skillUse = action as? CombatAction.SkillUse
            val telegraphSkill = skillUse?.let { skillById[it.skillId] }
            if (telegraphSkill != null && shouldTelegraph(telegraphSkill) &&
                telegraphSkill.id !in enemyDefinitions[enemyId]?.authored?.windups.orEmpty()) {
                combatFxEvents.tryEmit(
                    CombatFxEvent.Telegraph(
                        actorId = enemyId,
                        skillName = telegraphSkill.name,
                        targetIds = skillUse.targetIds
                    )
                )
                delay(420)
            }
            // A telegraph may have started just before the activity paused.
            while (backgroundPaused) delay(50)
            maybeTriggerAttackLunge(action)
            // Guard minigame disabled: enemy attacks always resolve immediately.
            suppressMissLungeTargets = emptySet()
            var acted = false
            var executed = false
            updateState { current ->
                val enemyState = current.combatants[enemyId] ?: return@updateState current
                if (!enemyState.isAlive) return@updateState current
                if (skillUse != null && enemyDefinitions[enemyId]?.authored?.linkedActions?.containsKey(skillUse.skillId) == true) {
                    val source = AuthoredEncounterRules.sourceFor(enemyId, skillUse.skillId, enemyDefinitions)
                    if (source == null || !AuthoredEncounterRules.canPrepare(source, current, statusRegistry)) return@updateState current
                }
                var resolved = actionProcessor.execute(current, action, ::victoryReward)
                executed = resolved.log.drop(current.log.size).any { it is CombatLogEntry.ActionQueued && it.actorId == enemyId }
                if (executed) {
                    val reinforcement = enemyDefinitions[enemyId]?.authored?.reinforcements
                    if (skillUse?.skillId == reinforcement?.skillId) resolved = deployReserve(resolved, enemyId)
                }
                resolved = tickLinkedParts(resolved, enemyId)
                acted = true
                resolved.applyOutcomeResults(current)
            }
            if (acted) {
                if (executed) recordEnemyActionUse(action)
                concludeActorTurn(enemyId)
            } else {
                removeFromReadyQueue(enemyId)
                updateActiveActorFromQueue()
            }
            suppressMissLungeTargets = emptySet()
            enemyTurnJob = null
            tryProcessEnemyTurns()
        } finally {
            resumeAtbForAnimation()
        }
    }

    /** A charged action consumes a real ATB opportunity, leaving the party free to respond. */
    private fun waitAuthoredTurn(id: String, reason: String) {
        updateState { before ->
            val ticked = tickLinkedParts(combatEngine.tickEndOfTurn(before, id), id)
            combatEngine.resolveOutcome(ticked.copy(
                log = ticked.log + CombatLogEntry.TurnSkipped(before.round, id, reason)), ::victoryReward)
                .applyOutcomeResults(before)
        }
        concludeActorTurn(id)
    }

    private fun executeAuthoredWaitOrPreparation(id: String): Boolean {
        val state = _state.value ?: return true
        if (id in state.authored.recovery) {
            updateState { it.copy(authored = it.authored.copy(recovery = it.authored.recovery - id)) }
            waitAuthoredTurn(id, "Recovering after interruption")
            enemyTurnJob = null
            return true
        }
        return false
    }

    private fun authoredEnemyAction(id: String): CombatAction? {
        var current = _state.value ?: return null
        val pattern = enemyDefinitions[id]?.authored ?: return selectEnemyAction(current, current.combatants.getValue(id))
        val pending = current.authored.preparations[id]
        if (pending != null) {
            updateState { it.copy(authored = it.authored.copy(preparations = it.authored.preparations - id)) }
            val skill = skillById[pending.skillId]
            val deploymentUnavailable = pending.skillId == pattern.reinforcements?.skillId &&
                AuthoredEncounterRules.nextReserve(id, current, enemyDefinitions) == null
            if (skill == null || deploymentUnavailable || !enemyAI.canEnemyUseSkill(id, skill, current) ||
                !AuthoredEncounterRules.canPrepare(pending.sourceId, current, statusRegistry)) {
                waitAuthoredTurn(id, "${pending.label} interrupted")
                enemyTurnJob = null
                return null
            }
            return CombatAction.SkillUse(id, pending.skillId,
                pending.targetIds.filter { current.combatants[it]?.isAlive == true })
        }
        val phaseOpening = id in current.authored.phaseOpenings
        val brokenLink = id in current.authored.brokenLinks
        val openingSkill = if (brokenLink) pattern.coordination?.openingSkill else pattern.phase?.openingSkill
        val disarmed = pattern.disarmedCycle.isNotEmpty() && pattern.linkedActions.keys.none { skillId ->
            val part = AuthoredEncounterRules.sourceFor(id, skillId, enemyDefinitions)
            current.combatants[part]?.isAlive == true
        }
        val cycle = when {
            brokenLink -> pattern.coordination?.cycle.orEmpty()
            disarmed -> pattern.disarmedCycle
            id in current.authored.phases -> pattern.phase?.cycle.orEmpty()
            else -> pattern.cycle
        }
        val position = current.authored.cyclePositions[id] ?: 0
        val offset = cycle.indices.firstOrNull { step ->
            val skillId = cycle[(position + step) % cycle.size]
            val sourceId = AuthoredEncounterRules.sourceFor(id, skillId, enemyDefinitions)
            skillId !in pattern.linkedActions || current.combatants[sourceId]?.isAlive == true
        } ?: 0
        val desired = if (phaseOpening) openingSkill
            else cycle.getOrNull((position + offset) % cycle.size.coerceAtLeast(1))
        val skill = desired?.let(skillById::get)
        val source = desired?.let { AuthoredEncounterRules.sourceFor(id, it, enemyDefinitions) }
        val reserveAvailable = desired != pattern.reinforcements?.skillId ||
            AuthoredEncounterRules.nextReserve(id, current, enemyDefinitions) != null
        val action = if (skill != null && source != null && reserveAvailable &&
            AuthoredEncounterRules.canPrepare(source, current, statusRegistry) && enemyAI.canEnemyUseSkill(id, skill, current)) {
            CombatAction.SkillUse(id, skill.id, resolveSkillTargets(skill, current, id))
        } else if (desired != null && (!reserveAvailable || desired in pattern.linkedActions || pattern.waitWhenUnavailable)) {
            updateState { it.copy(authored = it.authored.copy(cyclePositions = it.authored.cyclePositions + (id to position + offset + 1))) }
            waitAuthoredTurn(id, if (!reserveAvailable) "Deployment bay unavailable"
                else "${pattern.windups[desired] ?: skill?.name ?: "Weapon"} unavailable")
            enemyTurnJob = null
            return null
        } else if (desired != null) {
            CombatAction.BasicAttack(id, resolvePlayerTargets(current).firstOrNull() ?: return null)
        } else selectEnemyAction(current, current.combatants.getValue(id))
        updateState { it.copy(authored = it.authored.copy(
            cyclePositions = if (phaseOpening) it.authored.cyclePositions else it.authored.cyclePositions + (id to position + offset + 1),
            phaseOpenings = if (phaseOpening && (action as? CombatAction.SkillUse)?.skillId != openingSkill)
                it.authored.phaseOpenings else it.authored.phaseOpenings - id)) }
        val use = action as? CombatAction.SkillUse ?: return action
        val label = pattern.windups[use.skillId] ?: return action
        current = _state.value ?: return null
        if (pattern.windupGroup != null && current.authored.preparations.keys.any {
                it != id && enemyDefinitions[it]?.authored?.windupGroup == pattern.windupGroup }) {
            waitAuthoredTurn(id, "Covering the formation")
            enemyTurnJob = null
            return null
        }
        val actualSource = AuthoredEncounterRules.sourceFor(id, use.skillId, enemyDefinitions)
        if (actualSource == null || !AuthoredEncounterRules.canPrepare(actualSource, current, statusRegistry)) {
            waitAuthoredTurn(id, "$label unavailable")
            enemyTurnJob = null
            return null
        }
        val preparation = EnemyPreparation(id, actualSource, use.skillId, use.targetIds, label)
        updateState { it.copy(authored = it.authored.copy(preparations = it.authored.preparations + (id to preparation))) }
        combatFxEvents.tryEmit(CombatFxEvent.Telegraph(id, label, use.targetIds))
        waitAuthoredTurn(id, "Preparing $label")
        enemyTurnJob = null
        return null
    }

    private fun tickLinkedParts(state: CombatState, owner: String): CombatState {
        var result = state
        enemyIdList.filter { AuthoredEncounterRules.linkedOwner(it, enemyDefinitions) == owner }.forEach { id ->
            val part = result.combatants[id] ?: return@forEach
            if (part.isAlive) {
                result = combatEngine.tickEndOfTurn(result, id)
                val ticked = result.combatants.getValue(id)
                if (ticked.breakTurns > 0) result = result.copy(combatants = result.combatants +
                    (id to ticked.copy(breakTurns = ticked.breakTurns - 1)))
            }
        }
        return result
    }

    private fun deployReserve(state: CombatState, owner: String): CombatState {
        if (state.outcome != null || state.combatants.values.count { it.isAlive && it.combatant.side == CombatSide.ENEMY } >= 5) return state
        val canonical = AuthoredEncounterRules.nextReserve(owner, state, enemyDefinitions) ?: return state
        val definition = enemyCatalog[canonical] ?: return state
        val used = state.authored.reservesUsed[owner] ?: 0
        val id = "$canonical#reserve${used + 1}@$owner"
        if (id in state.combatants) return state
        val slot = (0 until state.authored.formationCapacity).firstOrNull { slot ->
            state.authored.formationSlots.none { (actor, position) ->
                position == slot && state.combatants[actor]?.isAlive == true
            }
        } ?: return state
        val combatant = definition.toCombatant(id)
        enemyDefinitions[id] = definition
        activeEnemyDefinitions.add(definition)
        enemyCombatants.add(combatant)
        enemyIdList.add(id)
        val skills = combatant.skills.mapNotNull(skillById::get)
        enemyBrains[id] = EnemyBrain(enemyAI.parseBehavior(definition.combatBehavior) ?: enemyAI.inferBehavior(skills),
            enemyAI.parseRole(definition.combatRole) ?: enemyAI.inferRole(skills))
        enemyActionHistory[id] = ArrayDeque()
        _atbMeters.update { it + (id to 0f) }
        playBattleCue("enemy_attack_drone")
        return state.copy(turnOrder = state.turnOrder + TurnSlot(id, 0),
            combatants = state.combatants + (id to CombatantState(combatant, combatant.stats.maxHp, combatant.stats.stability)),
            authored = state.authored.copy(reservesUsed = state.authored.reservesUsed + (owner to used + 1),
                formationSlots = state.authored.formationSlots + (id to slot),
                reserveOwners = state.authored.reserveOwners + (id to owner)),
            log = state.log + CombatLogEntry.TurnSkipped(state.round, owner, "${definition.name} deployed"))
    }

    private data class EquipmentBonuses(
        val hpBonus: Int = 0,
        val strength: Int = 0,
        val vitality: Int = 0,
        val agility: Int = 0,
        val focus: Int = 0,
        val luck: Int = 0,
        val speed: Int = 0,
        val stability: Int = 0,
        val accuracyBonus: Double = 0.0,
        val evasionBonus: Double = 0.0,
        val critBonus: Double = 0.0,
        val flatDamageReduction: Int = 0
    )

    private fun equipmentBonuses(
        characterId: String,
        equippedItems: Map<String, String>,
        equippedWeapons: Map<String, String>,
        equippedArmors: Map<String, String>
    ): EquipmentBonuses {
        var hpBonus = 0
        var strength = 0
        var vitality = 0
        var agility = 0
        var focus = 0
        var luck = 0
        var speed = 0
        var stability = 0
        var accuracyBonus = 0.0
        var evasionBonus = 0.0
        var critBonus = 0.0
        var flatDamageReduction = 0

        val unlockedSkills = sessionStore.state.value.unlockedSkills + sessionStore.state.value.purchasedSkillNodes.keys
        unlockedSkills.forEach { skillId ->
            if (skillId.startsWith("${characterId}_")) {
                val node = skillNodesById[skillId]
                val effect = node?.effect
                if (effect?.type == "buff") {
                    val value = effect.value ?: 0
                    val buffType = effect.buffType
                    if (buffType != null && value != 0) {
                        when (canonicalModKey(buffType)) {
                            "strength" -> strength += value
                            "vitality" -> vitality += value
                            "agility" -> agility += value
                            "focus" -> focus += value
                            "luck" -> luck += value
                            "speed" -> speed += value
                            "stability" -> stability += value
                            "accuracy" -> accuracyBonus += value
                            "evasion" -> evasionBonus += value
                            "crit_rate" -> critBonus += value
                            "flat_defense" -> flatDamageReduction += value
                        }
                    }
                }
            }
        }

        val baseSlots = listOf("weapon", "armor", "accessory", "snack")
        val weaponId = equippedWeaponId(characterId, equippedWeapons)
        val armorId = equippedArmorId(characterId, equippedArmors)
        val hasWeapon = !weaponId.isNullOrBlank()
        val hasArmor = !armorId.isNullOrBlank()
        val modSlots = listOf("weapon_mod1", "weapon_mod2", "armor_mod1", "armor_mod2")
        (baseSlots + modSlots).forEach { slot ->
            if (slot.startsWith("weapon_") && !hasWeapon) return@forEach
            if (slot.startsWith("armor_") && !hasArmor) return@forEach
            val itemId = when (slot) {
                "weapon" -> weaponId
                "armor" -> armorId
                else -> equippedItemId(characterId, slot, equippedItems)
            } ?: return@forEach
            val item = itemCatalog.findItem(itemId) ?: return@forEach
            val equipment = item.equipment ?: return@forEach
            hpBonus += equipment.hpBonus ?: 0
            flatDamageReduction += equipment.defense ?: 0
            accuracyBonus += equipment.accuracy ?: 0.0
            critBonus += equipment.critRate ?: 0.0
            equipment.statMods?.forEach { (stat, value) ->
                when (canonicalModKey(stat)) {
                    "strength" -> strength += value
                    "vitality" -> vitality += value
                    "agility" -> agility += value
                    "focus" -> focus += value
                    "luck" -> luck += value
                    "speed" -> speed += value
                    "stability" -> stability += value
                    "accuracy" -> accuracyBonus += value
                    "evasion" -> evasionBonus += value
                    "crit_rate" -> critBonus += value
                    "flat_defense" -> flatDamageReduction += value
                }
            }
        }

        if (characterId.equals("zeke", ignoreCase = true) &&
            com.example.starborn.domain.leveling.CrewBuildPrototype.ZEKE_UNSHACKLED in sessionStore.state.value.unlockedSkills) {
            agility += 3
            speed += 2
        }
        if (characterId.equals("gh0st", ignoreCase = true) &&
            com.example.starborn.domain.leveling.CrewBuildPrototype.GH0ST_SOURCE_BALANCE in sessionStore.state.value.unlockedSkills) {
            flatDamageReduction += 5
        }

        return EquipmentBonuses(
            hpBonus = hpBonus,
            strength = strength,
            vitality = vitality,
            agility = agility,
            focus = focus,
            luck = luck,
            speed = speed,
            stability = stability,
            accuracyBonus = accuracyBonus,
            evasionBonus = evasionBonus,
            critBonus = critBonus,
            flatDamageReduction = flatDamageReduction
        )
    }

    private fun canonicalModKey(raw: String): String {
        val normalized = raw.trim().lowercase(Locale.getDefault())
        return when (normalized) {
            "str", "atk", "attack" -> "strength"
            "vit" -> "vitality"
            "agi" -> "agility"
            "foc", "int", "psi", "tech" -> "focus"
            "lck" -> "luck"
            "spd" -> "speed"
            "stab", "stability" -> "stability"
            "acc" -> "accuracy"
            "eva" -> "evasion"
            "crit", "crit_chance" -> "crit_rate"
            "def", "defense", "armor", "damage_reduction", "dr" -> "flat_defense"
            else -> normalized
        }
    }

    private fun Player.toCombatant(
        equippedItems: Map<String, String>,
        equippedWeapons: Map<String, String>,
        equippedArmors: Map<String, String>,
        mealBuff: com.example.starborn.domain.session.ActiveMealBuff? = null
    ): Combatant =
        run {
            val session = sessionStore.state.value
            val normalizedId = id.trim().lowercase(Locale.getDefault())
            val resolvedLevel = session.partyMemberLevels[normalizedId]
                ?: session.partyMemberLevels[id]
                ?: session.playerLevel.takeIf { normalizedId == session.playerId?.trim()?.lowercase(Locale.getDefault()) }
                ?: level
            val levelGrowth = com.example.starborn.domain.leveling.LevelStatGrowth.forLevel(normalizedId, resolvedLevel)
            val bonuses = equipmentBonuses(id, equippedItems, equippedWeapons, equippedArmors)
            val adjustedStrength = (strength + levelGrowth.strength + bonuses.strength + (mealBuff?.strengthBonus ?: 0)).coerceAtLeast(0)
            val adjustedVitality = (vitality + levelGrowth.vitality + bonuses.vitality).coerceAtLeast(0)
            val adjustedAgility = (agility + levelGrowth.agility + bonuses.agility + (mealBuff?.agilityBonus ?: 0)).coerceAtLeast(0)
            val adjustedFocus = (focus + levelGrowth.focus + bonuses.focus + (mealBuff?.focusBonus ?: 0)).coerceAtLeast(0)
            val adjustedLuck = (luck + bonuses.luck + (mealBuff?.luckBonus ?: 0)).coerceAtLeast(0)
            val mealSpeedBonus = mealBuff?.speedBonus ?: 0
            val adjustedSpeed = CombatFormulas.speed(bonuses.speed + mealSpeedBonus, adjustedAgility).roundToInt().coerceAtLeast(0)
            val mealHpBonus = mealBuff?.hpBonus ?: 0
            val mealCritBonus = mealBuff?.critBonus ?: 0.0
            val mealStabilityBonus = mealBuff?.stabilityBonus ?: 0
            val mealResistBonus = mealBuff?.statusResistBonus ?: 0

            Combatant(
            id = id,
            name = name,
            side = CombatSide.PLAYER,
            stats = StatBlock(
                maxHp = com.example.starborn.domain.combat.PartyHealth.maxHp(this, session, itemCatalog::findItem, skillNodesById),
                strength = adjustedStrength,
                vitality = adjustedVitality,
                agility = adjustedAgility,
                focus = adjustedFocus,
                luck = adjustedLuck,
                speed = adjustedSpeed,
                stability = 100 + bonuses.stability + mealStabilityBonus,
                accuracyBonus = bonuses.accuracyBonus + (mealBuff?.accuracyBonus ?: 0).toDouble(),
                evasionBonus = bonuses.evasionBonus + (mealBuff?.evasionBonus ?: 0).toDouble(),
                critBonus = bonuses.critBonus + mealCritBonus,
                flatDamageReduction = bonuses.flatDamageReduction + (mealBuff?.defenseBonus ?: 0),
                statusResistance = mealResistBonus + if (com.example.starborn.domain.leveling.CrewBuildPrototype.isEnabled(sessionStore.state.value)) CombatFormulas.generalResistance(adjustedFocus) else 0
            ),
            resistances = if (id.equals("gh0st", ignoreCase = true) &&
                com.example.starborn.domain.leveling.CrewBuildPrototype.GH0ST_SOURCE_BALANCE in sessionStore.state.value.unlockedSkills) {
                ResistanceProfile(source = 25)
            } else {
                ResistanceProfile()
            },
            skills = skills,
            weapon = resolveCombatWeapon(id, equippedItems, equippedWeapons),
            talents = com.example.starborn.domain.leveling.CrewBuildPrototype.ownedTalents(sessionStore.state.value, id),
            accessoryPassiveId = equippedItemId(id, "accessory", equippedItems)?.let(itemCatalog::findItem)?.equipment?.passiveId,
            accessoryName = equippedItemId(id, "accessory", equippedItems)?.let(itemCatalog::findItem)?.name,
            brokenTurns = 1
        )
        }

    private fun Enemy.toCombatant(
        combatantId: String = id,
        hpOverride: Int? = null,
        vitalityOverride: Int? = null,
        stabilityOverride: Int? = null
    ): Combatant =
        run {
            val baseProfile = ElementalAffinityRules.fromTags(tags)
            val resolvedProfile = ElementalAffinityRules.applyOverrides(baseProfile, resistances)
            val resolvedBaseHp = hpOverride?.coerceAtLeast(1) ?: hp
            val resolvedVitality = vitalityOverride?.coerceAtLeast(0) ?: vitality
            val maxHp = CombatFormulas.maxHp(resolvedBaseHp, resolvedVitality)
            val resolvedStability = stabilityOverride?.coerceAtLeast(1)
                ?: stability
                ?: CombatFormulas.stabilityForTier(maxHp, tier)
            val isStandaloneBoss = tier.equals("boss", ignoreCase = true) && authored?.linkedTo == null
            Combatant(
                id = combatantId,
                name = name,
                side = CombatSide.ENEMY,
                stats = StatBlock(
                    maxHp = maxHp,
                    strength = strength,
                    vitality = resolvedVitality,
                    agility = agility,
                    focus = focus,
                    luck = luck,
                    speed = CombatFormulas.speed(speed, agility).roundToInt(),
                    stability = resolvedStability,
                    statusResistance = (statusResistance ?: 0).coerceIn(0, 100)
                ),
                resistances = resolvedProfile,
                skills = abilities,
                brokenTurns = (brokenTurns ?: 1).coerceAtLeast(1),
                ccRecoveryGrace = isStandaloneBoss
            )
        }

    private fun resolveCombatWeapon(
        characterId: String,
        equippedItems: Map<String, String>,
        equippedWeapons: Map<String, String>
    ): CombatWeapon? {
        val item = resolveWeaponItemForCharacter(characterId, equippedWeapons) ?: return null
        val equipment = item.equipment ?: return null
        if (!equipment.slot.equals("weapon", ignoreCase = true)) return null

        val styleKey = equipment.attackStyle?.trim()?.lowercase(Locale.getDefault())
        val modEquipments = listOf("weapon_mod1", "weapon_mod2").mapNotNull { slot ->
            equippedItemId(characterId, slot, equippedItems)
                ?.let { itemId -> itemCatalog.findItem(itemId) }
                ?.equipment
        }
        val element = com.example.starborn.domain.inventory.ModEquipmentRules.resolveAttackElement(
            equipment.attackElement, modEquipments.map { it.attackElement })
        val baseStatus = equipment.statusOnHit?.trim()?.lowercase(Locale.getDefault())
        val baseChance = equipment.statusChance ?: 100.0
        val modStatus = modEquipments.mapNotNull { mod ->
            val status = mod.statusOnHit?.trim()?.lowercase(Locale.getDefault())
            val chance = mod.statusChance ?: 100.0
            status?.let { it to chance }
        }.maxByOrNull { it.second }
        val statusOnHit = baseStatus ?: modStatus?.first
        val statusChance = if (baseStatus != null) baseChance else (modStatus?.second ?: 0.0)
        val power = equipment.attackPowerMultiplier ?: 1.0
        val minDamage = equipment.damageMin?.coerceAtLeast(0) ?: 0
        val maxDamage = equipment.damageMax?.coerceAtLeast(minDamage) ?: minDamage
        val attack = when (styleKey) {
            null, "", "single", "single_target", "default" -> WeaponAttack.SingleTarget(
                powerMultiplier = power,
                element = element
            )
            "all", "aoe", "all_enemies", "spread", "shotgun" -> WeaponAttack.AllEnemies(
                powerMultiplier = power,
                element = element
            )
            "charged_splash", "charge_splash", "rocket", "launcher" -> WeaponAttack.ChargedSplash(
                chargeTurns = equipment.attackChargeTurns ?: 1,
                powerMultiplier = power,
                splashMultiplier = equipment.attackSplashMultiplier ?: 0.5,
                element = element
            )
            else -> WeaponAttack.SingleTarget(
                powerMultiplier = power,
                element = element
            )
        }

        return CombatWeapon(
            itemId = item.id,
            name = item.name,
            weaponType = equipment.weaponType ?: "",
            attack = attack,
            minDamage = minDamage,
            maxDamage = maxDamage,
            statusOnHit = statusOnHit,
            statusChance = statusChance
        )
    }

    private fun resolveWeaponItemForCharacter(
        characterId: String,
        equippedWeapons: Map<String, String>
    ): Item? {
        val normalizedId = characterId.trim().lowercase(Locale.getDefault())
        val expectedType = GearRules.allowedWeaponTypeFor(normalizedId)
        fun matches(item: Item): Boolean {
            if (!item.isWeaponItem()) return false
            if (expectedType == null) return true
            val weaponType = item.equipment?.weaponType?.trim()?.lowercase(Locale.getDefault())
                ?: item.type.trim().lowercase(Locale.getDefault())
            return weaponType == expectedType
        }

        val equippedId = equippedWeaponId(characterId, equippedWeapons)
        val equippedItem = equippedId?.let { itemCatalog.findItem(it) }
        if (equippedItem != null && matches(equippedItem)) return equippedItem

        return null
    }

    private fun equippedWeaponId(
        characterId: String,
        equippedWeapons: Map<String, String>
    ): String? {
        val normalizedId = characterId.trim().lowercase(Locale.getDefault())
        return equippedWeapons[normalizedId]?.trim()?.takeIf { it.isNotBlank() }
    }

    private fun equippedArmorId(
        characterId: String,
        equippedArmors: Map<String, String>
    ): String? {
        val normalizedId = characterId.trim().lowercase(Locale.getDefault())
        return equippedArmors[normalizedId]?.trim()?.takeIf { it.isNotBlank() }
    }

    private fun equippedItemId(
        characterId: String,
        slotId: String,
        equippedItems: Map<String, String>
    ): String? {
        val normalizedId = characterId.trim().lowercase(Locale.getDefault())
        val normalizedSlot = slotId.trim().lowercase(Locale.getDefault())
        val scopedKey = "$normalizedId:$normalizedSlot"
        val scoped = equippedItems.entries.firstOrNull { (key, value) ->
            key.equals(scopedKey, ignoreCase = true) && value.isNotBlank()
        }?.value
        if (!scoped.isNullOrBlank()) return scoped
        return equippedItems.entries.firstOrNull { (key, value) ->
            key.equals(normalizedSlot, ignoreCase = true) && value.isNotBlank()
        }?.value
    }

    private fun victoryReward(): CombatReward {
        if (sessionStore.state.value.roomId == "astra_simulation_deck") {
            return CombatReward(xp = 0, ap = 0, credits = 0, drops = emptyList())
        }
        if (enemies.isEmpty()) return CombatReward()
        var xpTotal = 0
        var apTotal = 0
        var creditsTotal = 0
        val dropAccumulator = mutableMapOf<String, Int>()
        encounterEnemySlots.forEach { slot ->
            val enemy = slot.enemy
            if (enemy.authored?.linkedTo != null && enemies.any { it.id == enemy.authored.linkedTo }) return@forEach
            xpTotal += enemy.xpReward
            apTotal += enemy.apReward ?: 0
            creditsTotal += enemy.creditReward
            val baseDrops = slot.overrideDrops ?: enemy.drops
            val dropsToProcess = if (slot.extraDrops.isEmpty()) baseDrops else baseDrops + slot.extraDrops
            dropsToProcess.forEach { drop ->
                val chance = drop.chance.coerceIn(0.0, 1.0)
                if (chance <= 0.0) return@forEach
                if (chance >= 1.0 || random.nextDouble(0.0, 1.0) <= chance) {
                    val qty = rollDropQuantity(drop)
                    if (qty <= 0) return@forEach
                    val canonicalId = canonicalLootId(drop.id)
                    dropAccumulator[canonicalId] = dropAccumulator.getOrDefault(canonicalId, 0) + qty
                }
            }
        }
        val drops = dropAccumulator.entries.map { (id, qty) -> LootDrop(id, qty) }
        return CombatReward(
            xp = xpTotal,
            ap = apTotal,
            credits = creditsTotal,
            drops = drops
        )
    }

    private fun canonicalLootId(rawId: String): String {
        if (rawId.isBlank()) return rawId
        val normalized = normalizeLootItemId(rawId).trim()
        if (normalized.isEmpty()) return rawId
        val resolved = itemCatalog.findItem(normalized)
        if (resolved != null) return resolved.id
        val fallback = normalized.lowercase(Locale.getDefault())
        return fallback.replace("\\s+".toRegex(), "_")
    }

    private fun rollDropQuantity(drop: Drop): Int {
        drop.quantity?.let { return it.coerceAtLeast(1) }
        val min = (drop.qtyMin ?: 1).coerceAtLeast(1)
        val max = (drop.qtyMax ?: min).coerceAtLeast(min)
        if (max <= min) return min
        return random.nextInt(min, max + 1)
    }

    private fun applyVictoryRewards(reward: CombatReward): List<LevelUpSummary> {
        val levelUps = mutableListOf<LevelUpSummary>()
        if (reward.xp > 0) {
            val snapshot = sessionStore.state.value
            val knownSkills = snapshot.unlockedSkills.toMutableSet()
            playerParty.forEach { member ->
                val previousXp = snapshot.partyMemberXp[member.id] ?: member.xp
                val previousLevel = snapshot.partyMemberLevels[member.id] ?: member.level
                val newXp = previousXp + reward.xp
                sessionStore.setPartyMemberXp(member.id, newXp)
                // Retain levels earned under an earlier XP curve when loading saves.
                val newLevel = maxOf(previousLevel, levelingManager.levelForXp(newXp))
                sessionStore.setPartyMemberLevel(member.id, newLevel)
                val statChanges = mutableListOf<com.example.starborn.domain.leveling.StatDeltaSummary>()
                if (newLevel > previousLevel) {
                    statChanges += com.example.starborn.domain.leveling.StatDeltaSummary(
                        label = "Level",
                        value = "+${newLevel - previousLevel}"
                    )
                    statChanges += com.example.starborn.domain.leveling.LevelStatGrowth.deltaSummary(
                        characterId = member.id,
                        fromLevel = previousLevel,
                        toLevel = newLevel
                    )
                }
                if (newLevel > previousLevel) {
                    if (reward.xp > 0) {
                        statChanges += com.example.starborn.domain.leveling.StatDeltaSummary(
                            label = "XP",
                            value = "+${reward.xp}"
                        )
                    }
                    if (reward.ap > 0) {
                        statChanges += com.example.starborn.domain.leveling.StatDeltaSummary(
                            label = "AP",
                            value = "+${reward.ap}"
                        )
                    }
                    val unlocked = collectSkillUnlocks(
                        characterId = member.id,
                        fromLevelExclusive = previousLevel,
                        toLevelInclusive = newLevel,
                        knownSkills = knownSkills
                    )
                    levelUps += LevelUpSummary(
                        characterId = member.id,
                        characterName = member.name,
                        levelsGained = newLevel - previousLevel,
                        newLevel = newLevel,
                        unlockedSkills = unlocked,
                        statChanges = statChanges
                    )
                }
            }
        }
        if (reward.ap > 0) sessionStore.addAp(reward.ap)
        if (reward.credits > 0) sessionStore.addCredits(reward.credits)

        reward.drops.forEach { drop ->
            inventoryService.addItem(drop.itemId, drop.quantity)
        }

        // Consumed supplies must persist even when the loot roll awards nothing.
        sessionStore.setInventory(inventoryService.snapshot())

        return levelUps
    }

    private fun CombatState.applyOutcomeResults(previous: CombatState): CombatState {
        val resolved = applyBossCoreOutcome()
        if (previous.outcome == null && resolved.outcome != null) {
            val outcomeLabel = when (requireNotNull(resolved.outcome)) {
                is CombatOutcome.Victory -> "victory"
                is CombatOutcome.Defeat -> "defeat"
                CombatOutcome.Retreat -> "retreat"
            }
            val partyHp = resolved.combatants.values
                .filter { it.combatant.side == CombatSide.PLAYER || it.combatant.side == CombatSide.ALLY }
                .associate { it.combatant.id to it.hp }
            telemetry.record(
                "combat_completed",
                mapOf(
                    "room_id" to encounterRoomId,
                    "enemy_ids" to encounterEnemyIdList,
                    "outcome" to outcomeLabel,
                    "round_count" to resolved.round,
                    "party_hp" to partyHp
                )
            )
        }
        if (previous.outcome == null && resolved.outcome is CombatOutcome.Victory) {
            val rewards = (resolved.outcome as CombatOutcome.Victory).rewards
            val levelUps = applyVictoryRewards(rewards)
            if (levelUps.isNotEmpty()) {
                pendingLevelUps.addAll(levelUps)
            }
            sessionStore.decrementMealBuffEncounter()
            persistPartyVitals(resolved)
        } else if (resolved.outcome != null) {
            if (previous.outcome == null && resolved.outcome is CombatOutcome.Retreat) {
                sessionStore.decrementMealBuffEncounter()
            }
            persistPartyVitals(resolved)
        }
        return resolved
    }

    private fun CombatState.applyBossCoreOutcome(): CombatState {
        if (outcome != null || bossCoreCombatantIds.isEmpty()) return this
        val downedCores = bossCoreCombatantIds.filter { id ->
            combatants[id]?.isAlive == false
        }
        if (downedCores.isEmpty()) return this
        val shutsDownFormation = downedCores.any {
            enemyDefinitions[it]?.authored?.let { pattern -> pattern.reinforcements != null || pattern.coordination != null } == true
        }
        val survivors = combatants.mapValues { (id, actor) ->
            val shutsDown = shutsDownFormation || AuthoredEncounterRules.linkedOwner(id, enemyDefinitions) in downedCores
            if (actor.combatant.side == CombatSide.ENEMY && actor.isAlive && shutsDown) actor.copy(hp = 0) else actor
        }
        return combatEngine.resolveOutcome(copy(combatants = survivors), ::victoryReward)
    }

    private fun persistPartyVitals(state: CombatState) {
        if (playerParty.isEmpty()) return
        val snapshot = buildMap {
            playerParty.forEach { member ->
                state.combatants[member.id]?.let { combatantState ->
                    put(member.id, combatantState.hp.coerceAtLeast(if ("ascended_vale" in encounterEnemyIdList) 0 else 1))
                }
            }
        }
        if (snapshot.isNotEmpty()) {
            sessionStore.updatePartyVitals(snapshot)
        }
    }

    private fun collectSkillUnlocks(
        characterId: String,
        fromLevelExclusive: Int,
        toLevelInclusive: Int,
        knownSkills: MutableSet<String>
    ): List<SkillUnlockSummary> {
        if (toLevelInclusive <= fromLevelExclusive) return emptyList()
        val mapping = progressionData.levelUpSkills[characterId].orEmpty()
        val unlocks = mutableListOf<SkillUnlockSummary>()
        for (level in (fromLevelExclusive + 1)..toLevelInclusive) {
            val skillId = mapping[level.toString()] ?: continue
            if (!knownSkills.add(skillId)) continue
            sessionStore.unlockSkill(skillId)
            val skillName = skillById[skillId]?.name
                ?: skillNodesById[skillId]?.name
                ?: humanizeSkillId(skillId, characterId)
            unlocks += SkillUnlockSummary(id = skillId, name = skillName)
        }
        return unlocks
    }

    private fun humanizeSkillId(skillId: String, characterId: String? = null): String {
        val trimmed = characterId
            ?.takeIf { skillId.startsWith("${it}_") }
            ?.let { skillId.removePrefix("${it}_") }
            ?: skillId
        val locale = Locale.getDefault()
        return trimmed
            .split('_', ' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { part ->
                part.replaceFirstChar { c ->
                    if (c.isLowerCase()) c.titlecase(locale) else c.toString()
                }
            }
            .ifBlank { skillId }
    }

    private fun buildEncounterTitle(enemies: List<Enemy>): String {
        if (enemies.isEmpty()) return "Combat"
        val grouped = enemies.groupingBy { it.name.ifBlank { it.id } }.eachCount()
        if (grouped.size == 1) {
            val (name, count) = grouped.entries.first()
            return if (count > 1) "$name x$count" else name
        }
        if (enemies.size <= 2) {
            return enemies.joinToString(" + ") { enemy -> enemy.name.ifBlank { enemy.id } }
        }
        val boss = enemies.firstOrNull { it.tier.equals("boss", ignoreCase = true) }
        if (boss != null) return "${boss.name} + ${enemies.size - 1} more"
        val elite = enemies.firstOrNull { it.tier.equals("elite", ignoreCase = true) }
        if (elite != null) return "${elite.name} + ${enemies.size - 1} more"
        return "${enemies.size} hostiles"
    }

    private data class EncounterEnemySlot(
        val canonicalId: String,
        val enemy: Enemy,
        val hp: Int? = null,
        val vitality: Int? = null,
        val stability: Int? = null,
        val overrideDrops: List<Drop>? = null,
        val extraDrops: List<Drop> = emptyList()
    )

    private fun isSupportSkill(skill: Skill): Boolean {
        val tags = skill.combatTags.orEmpty()
        if (skill.type.equals("support", true) || skill.type.equals("heal", true)) return true
        if (tags.any { it.equals("support", true) || it.equals("heal", true) || it.equals("buff", true) }) return true
        if (skill.basePower <= 0 && skill.statusApplications.orEmpty().isNotEmpty()) return true
        return false
    }

    private fun resolveEnemyTargets(state: CombatState, allowMultiple: Boolean = false): List<String> {
        val aliveIds = enemyIdList.filter { state.combatants[it]?.isAlive == true }
        if (aliveIds.isEmpty()) return emptyList()
        val aliveSelection = _selectedEnemies.value.filter { state.combatants[it]?.isAlive == true }
        if (allowMultiple && aliveSelection.isNotEmpty()) {
            return aliveSelection
        }
        if (!allowMultiple && aliveSelection.isNotEmpty()) {
            return listOf(aliveSelection.first())
        }
        return if (allowMultiple) aliveIds else listOf(aliveIds.first())
    }

    private fun resolvePlayerTargets(state: CombatState, allowMultiple: Boolean = false): List<String> {
        val aliveIds = playerIdList.filter { state.combatants[it]?.isAlive == true }
        if (aliveIds.isEmpty()) return emptyList()
        if (allowMultiple || aliveIds.size == 1) return aliveIds
        val candidates = aliveIds.filterNot { it == lastEnemyTargetId }.ifEmpty { aliveIds }
        val chosen = candidates[random.nextInt(0, candidates.size)]
        lastEnemyTargetId = chosen
        return listOf(chosen)
    }

    private fun resolveActivePlayerId(state: CombatState): String? {
        val active = state.activeCombatant ?: return null
        val side = active.combatant.side
        return if (side == CombatSide.PLAYER || side == CombatSide.ALLY) active.combatant.id else null
    }

    private fun resolveSkillTargets(
        skill: Skill,
        state: CombatState,
        attackerId: String
    ): List<String> {
        val targeting = determineSkillTargeting(skill)
        val attackerState = state.combatants[attackerId]
        val attackerSide = attackerState?.combatant?.side ?: CombatSide.PLAYER
        return when (targeting) {
            SkillTargeting.SELF -> listOf(attackerId)
            // Interactive callers choose the ally; direct callers retain a safe self fallback.
            SkillTargeting.SINGLE_ALLY -> listOf(attackerId)
            SkillTargeting.ALL_ALLIES -> {
                val allies = state.turnOrder.asSequence()
                    .mapNotNull { state.combatants[it.combatantId] }
                    .filter { it.combatant.side == attackerState?.combatant?.side && it.isAlive }
                    .map { it.combatant.id }
                    .toList()
                allies.ifEmpty { listOf(attackerId) }
            }
            SkillTargeting.ALL_ENEMIES -> {
                if (attackerSide == CombatSide.ENEMY) {
                    playerIdList.filter { state.combatants[it]?.isAlive == true }
                } else {
                    enemyIdList.filter { state.combatants[it]?.isAlive == true }
                }
            }
            SkillTargeting.SINGLE_ENEMY -> {
                if (attackerSide == CombatSide.ENEMY) {
                    val mark = enemyDefinitions[attackerId]?.authored?.preferredTargetStatus
                    val marked = playerIdList.filter { id -> state.combatants[id]?.let { actor ->
                        actor.isAlive && mark != null && actor.statusEffects.any { it.id == mark }
                    } == true }
                    marked.take(1).ifEmpty { resolvePlayerTargets(state) }
                } else {
                    resolveEnemyTargets(state)
                }
            }
        }
    }

    fun skillTargetScopeLabel(skill: Skill): String = when (determineSkillTargeting(skill)) {
        SkillTargeting.SINGLE_ALLY -> "One ally"
        SkillTargeting.SINGLE_ENEMY -> "One enemy"
        SkillTargeting.ALL_ENEMIES -> "All enemies"
        SkillTargeting.ALL_ALLIES -> "All allies"
        SkillTargeting.SELF -> "Self"
    }

    fun targetRequirementFor(skill: Skill): TargetRequirement {
        return when (determineSkillTargeting(skill)) {
            SkillTargeting.SINGLE_ALLY -> TargetRequirement.ALLY
            SkillTargeting.SINGLE_ENEMY -> TargetRequirement.ENEMY
            SkillTargeting.ALL_ALLIES -> TargetRequirement.NONE
            SkillTargeting.ALL_ENEMIES -> TargetRequirement.NONE
            SkillTargeting.SELF -> TargetRequirement.NONE
        }
    }

private fun determineSkillTargeting(skill: Skill): SkillTargeting {
        when (skill.targeting) {
            "self" -> return SkillTargeting.SELF
            "all_allies" -> return SkillTargeting.ALL_ALLIES
            "all_enemies" -> return SkillTargeting.ALL_ENEMIES
            "single_enemy" -> return SkillTargeting.SINGLE_ENEMY
            "single_ally" -> return SkillTargeting.SINGLE_ALLY
        }
        // Positive healing power is not damage; these authored repairs target
        // their caster even though the generic power-based fallback does not.
        if (skill.id == "driller_core_repair" || skill.id == "nature_heal") return SkillTargeting.SELF
        val statusDefs = skillStatusDefinitions(skill)
        val hasSelf = statusDefs.any { it.target.equals("self", true) }
        val hasAlly = statusDefs.any { it.target.equals("ally", true) }
        val hasEnemy = statusDefs.any { it.target.equals("enemy", true) }
        val healing = skill.type.equals("heal", true) || skill.combatTags.orEmpty().any { it.equals("heal", true) }
        val dealsDamage = skill.basePower > 0 && !healing
        val supportTag = skill.combatTags.orEmpty().any { it.equals("support", true) || it.equals("heal", true) }
        val aoeTag = skill.combatTags.orEmpty().any {
            it.equals("aoe", true) || it.equals("burst", true) || it.equals("multi", true)
        }
        return when {
            healing && aoeTag -> SkillTargeting.ALL_ALLIES
            healing -> SkillTargeting.SELF
            hasSelf || (hasAlly && !dealsDamage) || (!dealsDamage && supportTag) -> SkillTargeting.SELF
            aoeTag -> SkillTargeting.ALL_ENEMIES
            hasEnemy && supportTag && !dealsDamage -> SkillTargeting.ALL_ENEMIES
            hasAlly && dealsDamage -> SkillTargeting.ALL_ALLIES
            else -> SkillTargeting.SINGLE_ENEMY
        }
    }

    private fun skillStatusDefinitions(skill: Skill): List<StatusDefinition> {
        val seen = mutableSetOf<String>()
        val results = mutableListOf<StatusDefinition>()
        fun addDefinition(id: String?) {
            if (id.isNullOrBlank()) return
            val definition = statusRegistry.definition(id) ?: return
            val key = definition.id.lowercase()
            if (seen.add(key)) {
                results += definition
            }
        }
        skill.statusApplications.orEmpty().forEach(::addDefinition)
        skill.combatTags.orEmpty().forEach(::addDefinition)
        return results
    }

    private fun refreshSelection(state: CombatState?) {
        if (state == null) {
            enemyIdList.firstOrNull()?.let { setSelection(setOf(it)) } ?: setSelection(emptySet())
            return
        }
        val alive = enemyIdList.filter { state.combatants[it]?.isAlive == true }
        if (alive.isEmpty()) {
            setSelection(emptySet())
            return
        }
        val filtered = _selectedEnemies.value.filter { state.combatants[it]?.isAlive == true }.toSet()
        val target = when {
            filtered.isNotEmpty() -> filtered
            else -> setOf(alive.first())
        }
        setSelection(target)
    }

    private fun setSelection(newSelection: Set<String>) {
        if (_selectedEnemies.value != newSelection) {
            _selectedEnemies.value = newSelection
        }
    }

    fun itemDisplayName(itemId: String): String =
        inventoryService.itemDisplayName(itemId)

    fun registerTimedPromptTap() {
        val deferred = synchronized(timedPromptLock) { timedPromptDeferred }
        deferred?.complete(true)
    }

    private suspend fun awaitTimedWindow(
        type: TimedWindowType,
        message: String,
        durationMs: Long
    ): Boolean {
        if (_state.value?.outcome != null) return false
        val prompt = TimedPromptState(
            id = UUID.randomUUID().toString(),
            message = message,
            durationMillis = durationMs,
            type = type,
            startedAt = elapsedRealtime()
        )
        val deferred = CompletableDeferred<Boolean>()
        synchronized(timedPromptLock) {
            timedPromptDeferred?.complete(false)
            timedPromptDeferred = deferred
            _timedPrompt.value = prompt
        }
        val result = withTimeoutOrNull(durationMs) { deferred.await() } ?: false
        synchronized(timedPromptLock) {
            if (timedPromptDeferred === deferred) {
                timedPromptDeferred = null
                if (_timedPrompt.value?.id == prompt.id) {
                    _timedPrompt.value = null
                }
            }
        }
        return result
    }

    private fun cancelTimedPrompt() {
        val pending: CompletableDeferred<Boolean>?
        synchronized(timedPromptLock) {
            pending = timedPromptDeferred
            timedPromptDeferred = null
            _timedPrompt.value = null
        }
        pending?.complete(false)
    }

    override fun close() {
        cancelTimedPrompt()
        viewModelScope.coroutineContext[kotlinx.coroutines.Job]?.cancel()
    }

    private var tutorialExplanationJob: kotlinx.coroutines.Job? = null

    private fun scheduleTutorialExplanation(expected: CombatTutorialState, next: CombatTutorialStep, effectDelayMs: Long) {
        tutorialExplanationJob?.cancel()
        tutorialExplanationJob = viewModelScope.launch {
            // Leave the impact, block badge and break effect visible before explaining them.
            delay(effectDelayMs + 1100L)
            if (_combatTutorial.value == expected && _state.value?.outcome == null) {
                tutorialTracker.setCombatTutorialStep(next)
            }
        }
    }

    private fun playUiCue(key: String) {
        emitAudio(audioRouter.commandsForUi(key))
    }

    private fun playBattleCue(key: String, pan: Float = 0f) {
        val commands = audioRouter.commandsForBattle(key, pan = pan)
        val shouldVaryPitch = com.example.starborn.domain.combat.CombatAbilityAudioResolver.shouldVaryPitch(key)
        if (!shouldVaryPitch) {
            emitAudio(commands)
            return
        }
        val pitchJitter = 0.94f + kotlin.random.Random.nextFloat() * 0.12f
        emitAudio(
            commands.map { cmd ->
                if (cmd is com.example.starborn.domain.audio.AudioCommand.Play && cmd.type == AudioCueType.BATTLE) {
                    cmd.copy(pitch = pitchJitter)
                } else {
                    cmd
                }
            }
        )
    }

    private var audioStarted = false

    fun onScreenReady() {
        if (!audioStarted) {
            audioStarted = true
            val hasWarden = enemyDefinitions.keys.any { it.contains("the_iron_warden") }
            if (hasWarden) {
                playBattleCue("warden_entry")
            } else {
                playBattleCue("start")
            }
            playCombatMusic()
        }
    }

    private fun isBossEncounter(): Boolean =
        enemyDefinitions.values.any { it.tier.equals("boss", ignoreCase = true) } ||
            enemyDefinitions.keys.any { key ->
                val norm = key.lowercase(Locale.getDefault())
                norm.contains("boss") || norm.contains("warden") || norm.contains("beast")
            }

    private fun playCombatMusic() {
        val worldId = sessionStore.state.value.worldId ?: "world_1"
        val hasBoss = isBossEncounter()
        val trackId = audioRouter.resolveCombatMusicTrack(
            enemyIds = encounterEnemyIdList,
            worldId = worldId,
            isBoss = hasBoss
        ) ?: if (hasBoss) {
            when (worldId) {
                "world_2" -> "music_w2_boss_guardian"
                "world_3" -> "music_w3_boss_phantom"
                "world_4" -> "music_w4_boss_titan"
                "world_5" -> "music_w5_boss_compliance"
                "world_6" -> "music_w6_boss_final"
                else -> "music_w1_boss_warden"
            }
        } else {
            if (sessionStore.state.value.roomId == "sector9_canopy" && enemyDefinitions.containsKey("siren_skimmer")) {
                "music_w1_combat"
            } else {
                when (worldId) {
                    "world_2" -> "music_w2_combat"
                    "world_3" -> "music_w3_combat"
                    "world_4" -> "music_w4_combat"
                    "world_5" -> "music_w5_combat"
                    "world_6" -> "music_w6_combat"
                    else -> "music_w1_combat"
                }
            }
        }
        val commands = mutableListOf<com.example.starborn.domain.audio.AudioCommand>()
        commands += audioRouter.commandsForLayerOverride(
            layer = AudioCueType.AMBIENT,
            stop = true,
            fadeMs = 300L
        )
        commands += audioRouter.commandsForLayerOverride(
            layer = AudioCueType.MUSIC,
            cueId = trackId,
            fadeMs = 0L,
            loop = true,
            restartFromBeginning = true
        )
        emitAudio(commands)
    }

    fun playVictoryMusic() {
        if (encounterEnemyIdList == listOf("ascended_vale")) return
        val victoryCue = if (isBossEncounter()) "music_victory_boss" else "music_victory_standard"
        val commands = mutableListOf<com.example.starborn.domain.audio.AudioCommand>()
        commands += audioRouter.commandsForLayerOverride(
            layer = AudioCueType.MUSIC,
            cueId = victoryCue,
            fadeMs = 200L,
            loop = false
        )
        emitAudio(commands)
    }

    private fun playCombatActionSound(action: CombatAction) {
        val cue = when (action) {
            is CombatAction.BasicAttack -> {
                val base = action.actorId.substringBefore('#')
                val enemy = enemyDefinitions[action.actorId] ?: enemyDefinitions[base]
                com.example.starborn.domain.combat.CombatAbilityAudioResolver.resolveBasicAttackCue(
                    sourceId = action.actorId,
                    enemy = enemy
                )
            }
            is CombatAction.SkillUse -> {
                val base = action.actorId.substringBefore('#')
                val enemy = enemyDefinitions[action.actorId] ?: enemyDefinitions[base]
                val skill = skillById[action.skillId]
                com.example.starborn.domain.combat.CombatAbilityAudioResolver.resolveSkillCue(
                    sourceId = action.actorId,
                    skillId = action.skillId,
                    skill = skill,
                    enemy = enemy
                )
            }
            is CombatAction.ItemUse -> {
                val effect = itemCatalog.findItem(action.itemId)?.effect
                com.example.starborn.domain.combat.CombatAbilityAudioResolver.resolveItemCue(
                    itemId = action.itemId,
                    effect = effect
                )
            }
            is CombatAction.SnackUse -> {
                val effect = itemCatalog.findItem(action.snackItemId)?.effect
                com.example.starborn.domain.combat.CombatAbilityAudioResolver.resolveItemCue(
                    itemId = action.snackItemId,
                    effect = effect
                )
            }
            is CombatAction.Defend -> com.example.starborn.domain.combat.CombatAbilityAudioResolver.resolveDefendCue()
            is CombatAction.Flee -> null
        }
        if (cue != null) {
            val actorId = when (action) {
                is CombatAction.BasicAttack -> action.actorId
                is CombatAction.SkillUse -> action.actorId
                is CombatAction.ItemUse -> action.actorId
                is CombatAction.SnackUse -> action.actorId
                is CombatAction.Defend -> action.actorId
                is CombatAction.Flee -> action.actorId
            }
            playBattleCue(cue, pan = combatantStereoPan(actorId))
        }
    }

    private fun playCharacterAttackSound(sourceId: String, skillId: String? = null) {
        val base = sourceId.substringBefore('#')
        val enemy = enemyDefinitions[sourceId] ?: enemyDefinitions[base]
        val skill = skillId?.let { skillById[it] }
        val cue = com.example.starborn.domain.combat.CombatAbilityAudioResolver.resolveSkillCue(
            sourceId = sourceId,
            skillId = skillId,
            skill = skill,
            enemy = enemy
        )
        playBattleCue(cue, pan = combatantStereoPan(sourceId))
    }



    private fun emitAudio(commands: List<AudioCommand>) {
        if (commands.isEmpty()) return
        combatFxEvents.tryEmit(CombatFxEvent.Audio(commands))
    }















    private fun describeEntry(entry: CombatLogEntry, state: CombatState): String? =
        when (entry) {
            is CombatLogEntry.Damage -> {
                val targetName = state.combatants[entry.targetId]?.combatant?.name ?: entry.targetId
                if (entry.sourceId.startsWith(STATUS_SOURCE_PREFIX)) {
                    val statusLabel = entry.sourceId.removePrefix(STATUS_SOURCE_PREFIX).replace('_', ' ')
                    "$targetName reels from ${statusLabel.trim()} (${entry.amount})"
                } else {
                    val sourceName = state.combatants[entry.sourceId]?.combatant?.name ?: entry.sourceId
                    if (entry.element == "miss") {
                        "$sourceName whiffs past $targetName"
                    } else if (entry.amount <= 0) {
                        "$sourceName hits $targetName but deals no damage"
                    } else {
                        "$sourceName hits $targetName for ${entry.amount}"
                    }
                }
            }
            is CombatLogEntry.Heal -> {
                val sourceName = state.combatants[entry.sourceId]?.combatant?.name ?: entry.sourceId
                val targetName = state.combatants[entry.targetId]?.combatant?.name ?: entry.targetId
                "$sourceName restores ${entry.amount} HP to $targetName"
            }
            is CombatLogEntry.StatusApplied -> {
                val targetName = state.combatants[entry.targetId]?.combatant?.name ?: entry.targetId
                "$targetName gains ${CombatClarity.statusAppliedLabel(entry, statusDisplayName(entry.statusId))}"
            }
            is CombatLogEntry.StatusExpired -> {
                val targetName = state.combatants[entry.targetId]?.combatant?.name ?: entry.targetId
                if (entry.cleansed) "${statusDisplayName(entry.statusId)} cleared from $targetName"
                else "${statusDisplayName(entry.statusId)} expires on $targetName"
            }

            is CombatLogEntry.TurnSkipped -> {
                val actorName = state.combatants[entry.actorId]?.combatant?.name ?: entry.actorId
                "$actorName ${entry.reason}"
            }
            is CombatLogEntry.ActionQueued -> {
                val actorName = state.combatants[entry.actorId]?.combatant?.name ?: entry.actorId
                "$actorName lines up an action"
            }
            is CombatLogEntry.WeaknessReward -> "Weakness exploited. Active cooldowns reduced by 1."
            is CombatLogEntry.PassiveTriggered -> "${entry.label}: ${entry.detail}"
            is CombatLogEntry.Outcome -> when (entry.result) {
                is CombatOutcome.Victory -> "All foes defeated!"
                is CombatOutcome.Defeat -> "Party overwhelmed..."
                CombatOutcome.Retreat -> "Retreat successful."
            }
        }

    data class TimedPromptState(
        val id: String,
        val message: String,
        val durationMillis: Long,
        val type: TimedWindowType,
        val startedAt: Long = System.nanoTime() / 1_000_000
    )

    sealed interface TimedWindowType {
        data class Offense(val actorId: String, val targetId: String) : TimedWindowType
        data class Defense(val targetIds: List<String>) : TimedWindowType
    }

    private fun Item.isWeaponItem(): Boolean {
        val normalizedType = type.trim().lowercase(Locale.getDefault())
        return normalizedType == "weapon" ||
            GearRules.isWeaponType(normalizedType) ||
            equipment?.slot?.equals("weapon", ignoreCase = true) == true
    }

    fun toggleOpMode(): Boolean {
        val enabled = CombatPlaytestBridge.toggleOpMode()
        if (enabled) {
            healPartyToFull()
        }
        return enabled
    }

    fun healPartyToFull() {
        updateState { current ->
            val updatedCombatants = current.combatants.mapValues { (_, combatantState) ->
                if (combatantState.combatant.side == CombatSide.PLAYER || combatantState.combatant.side == CombatSide.ALLY) {
                    combatantState.copy(
                        hp = combatantState.combatant.stats.maxHp,
                        stability = combatantState.combatant.stats.stability,
                        breakTurns = 0
                    )
                } else {
                    combatantState
                }
            }
            val updatedState = current.copy(combatants = updatedCombatants)
            persistPartyVitals(updatedState)
            updatedState
        }
    }

    fun instaWinBattle() {
        updateState { current ->
            if (current.outcome != null) return@updateState current
            val updatedCombatants = current.combatants.mapValues { (_, combatantState) ->
                if (combatantState.combatant.side == CombatSide.ENEMY) {
                    combatantState.copy(hp = 0, stability = 0)
                } else {
                    combatantState
                }
            }
            val defeatEnemiesState = current.copy(combatants = updatedCombatants)
            val withOutcome = combatEngine.resolveOutcome(defeatEnemiesState, ::victoryReward)
            withOutcome.applyOutcomeResults(current)
        }
    }

    companion object {
        private const val COMBAT_TUTORIAL_PLAYER_ID = "nova"
        private const val COMBAT_TUTORIAL_ENEMY_ID = "acoustic_bulwark"
        private const val COMBAT_TUTORIAL_ROOM_ID = "workshop_dock"
        private const val COMBAT_TUTORIAL_QUEST_ID = "w1_sq03"
        private const val COMBAT_TUTORIAL_QUEST_STAGE = "guard_break_training"
        private const val STATUS_SOURCE_PREFIX = "status_"
        private const val ATB_SPEED_SCALE = 90f
        private const val ATTACK_ANIMATION_PAUSE_MS = 500L
        private const val ACTION_INTRO_PAUSE_MS = 360L
        private const val MENU_DISMISS_ENEMY_GRACE_MS = 260L
        private const val EROSION_WARNING_AUDIO_COOLDOWN_MS = 8_000L
        private const val ENEMY_ACTION_MEMORY = 3
        private const val ENEMY_BASIC_ACTION_MARKER = "__basic_attack__"
        private const val ENEMY_DEFEND_ACTION_MARKER = "__defend__"

        private const val TIMED_GUARD_WINDOW_MS = 700L
        private const val TIMED_GUARD_DEF_BONUS = 10
        private const val ZEKE_SUPPORT_ATB_BONUS = 0.25f
        private const val SNACK_COOLDOWN_TURNS = 3

        private val BLOCKING_STATUS_IDS = setOf("invulnerable", "shield", "guard", "defend")
        private val ELEMENT_TAGS = setOf("burn", "freeze", "shock", "acid", "source", "physical")
        private val HIGH_IMPACT_STATUS_IDS = setOf(
            "stun",
            "stagger",
            "blind",
            "jammed",
            "meltdown",
            "erosion",
            "short",
            "overdrive"
        )
        private val EROSION_AUDIO_STATUS_IDS = setOf("erosion", "burnout", "meltdown")
    }
}

private fun currentTimeMs(): Long = System.currentTimeMillis()

enum class TargetRequirement {
    NONE,
    ENEMY,
    ALLY,
    ANY
}

enum class SkillTargeting {
    SELF,
    SINGLE_ALLY,
    SINGLE_ENEMY,
    ALL_ENEMIES,
    ALL_ALLIES
}
