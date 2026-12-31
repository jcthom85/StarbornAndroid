package com.example.starborn.feature.combat.viewmodel

import com.example.starborn.domain.audio.SoundPulse
import com.example.starborn.domain.audio.World2Cues
import com.example.starborn.domain.model.forEncounterRoom
import com.example.starborn.domain.model.forLaunchCrew
import com.example.starborn.feature.combat.viewmodel.helpers.*
import com.example.starborn.data.assets.WorldAssetDataSource
import com.example.starborn.data.local.Theme
import com.example.starborn.data.repository.ThemeRepository
import com.example.starborn.domain.audio.AudioCommand
import com.example.starborn.domain.audio.AudioCueType
import com.example.starborn.domain.audio.AudioRouter
import com.example.starborn.domain.combat.CombatAction
import com.example.starborn.domain.combat.WardenLockOn
import com.example.starborn.feature.combat.presentation.WardenTiming
import com.example.starborn.domain.combat.AuthoredEncounterRules
import com.example.starborn.domain.combat.EnemyPreparation
import com.example.starborn.domain.combat.TurnSlot
import com.example.starborn.domain.combat.CombatActionProcessor
import com.example.starborn.domain.combat.SkillEconomy
import com.example.starborn.domain.combat.NovaWeaponUpgrades
import com.example.starborn.domain.combat.CombatAiWeights
import com.example.starborn.domain.combat.CombatElements
import com.example.starborn.domain.combat.ModPassives
import com.example.starborn.domain.combat.PartyCombatStats
import com.example.starborn.domain.inventory.ModEquipmentRules
import com.example.starborn.domain.combat.CombatEngine
import com.example.starborn.domain.combat.CombatFormulas
import com.example.starborn.domain.combat.CombatOutcome
import com.example.starborn.domain.combat.CombatPlaytestBridge
import com.example.starborn.domain.combat.CombatRetreatPolicy
import com.example.starborn.domain.combat.CombatRetreatRules
import com.example.starborn.domain.combat.CombatReward
import com.example.starborn.domain.combat.CombatSetup
import com.example.starborn.domain.combat.CombatSide
import com.example.starborn.domain.combat.CombatState
import com.example.starborn.domain.combat.ElementalAffinityRules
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

    var autoBrace = false

    val player: Player?
    val playerParty: List<Player>
    private val guestPartyIds: Set<String>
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
    private val crewPrototypeEnabled: Boolean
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
    private val _pendingEnemyKnockouts = MutableStateFlow<Set<String>>(emptySet())
    val pendingEnemyKnockouts: StateFlow<Set<String>> = _pendingEnemyKnockouts.asStateFlow()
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
    private val encounterIsRespawned: Boolean
    private val preSimulationInventory: Map<String, Int>?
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
    // If Shock leaves Stability, release the command gates until the player earns the break.
    private var pendingLoaderBreak: CombatTutorialState? = null
    private var loaderBreakGraceSeconds = 0f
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
    private fun showZekeHint(key: String, title: String, message: String) {
        val session = sessionStore.state.value
        val zekeJoined = "ms_w1_zeke_recruited" in session.completedMilestones ||
            "ms_w1_mq04_complete" in session.completedMilestones ||
            "zeke" in session.partyMembers
        if (!tutorialsEnabled || session.worldId != "world_1" || _combatTutorial.value != null || _buildHint.value != null ||
            !zekeJoined || key in session.tutorialCompleted ||
            "party_basics" in session.tutorialCompleted) return
        _buildHint.value = com.example.starborn.domain.tutorial.TutorialEntry(key, title, message)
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
    private val _lungeActorInProgress = MutableStateFlow<String?>(null)
    val lungeActorInProgress: StateFlow<String?> = _lungeActorInProgress.asStateFlow()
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
        if (state.outcome != null || _timedPrompt.value != null || _buildHint.value != null) return
        if (!canInspectDuringTutorial(enemyId)) return
        if (enemyId !in enemyIdList || state.combatants[enemyId]?.isAlive != true) return
        _inspectedEnemyId.value = enemyId
        inspectLoaderRelay(enemyId)
        focusEnemyTarget(enemyId)
    }

    // Examining the machine teaches the same affinity as the yard strip. Only the
    // strip itself earns the exploration milestone and its dialogue.
    fun inspectLoaderRelay(enemyId: String) {
        if (encounterRoomId != "workshop_yard" || enemyId != "faulted_loader") return
        val state = _state.value ?: return
        if (state.outcome != null || state.combatants[enemyId]?.isAlive != true) return
        sessionStore.discoverEnemyWeakness(enemyId, "shock")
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
    private var lastImpactAudioAtMs: Long = 0L
    private var lastDotTickCueAtMs: Long = 0L
    private var lastHotTickCueAtMs: Long = 0L
    private var lastKnockoutCueAtMs: Long = 0L
    private var lastTelegraphCueAtMs: Long = 0L
    private var combatPauseMuffled: Boolean = false
    private var currentCombatMuffleAmount: Float = 0f
    // Only the first Riot Shield in the Launch Bay gives Nova time to earn Tether.
    private enum class ShieldOpening { BEFORE_SHIELD, BUILDING, FINISHED }
    private var shieldOpening = ShieldOpening.BEFORE_SHIELD
    private var firstShieldLockSeen: Boolean = false
    private var firstShieldLockGraceSeconds: Float = 0f

    fun isWaitingForProtectedPairReady(): Boolean {
        if (firstShieldLockGraceSeconds <= 0f) return false
        val current = _state.value ?: return false
        if (current.outcome != null) return false
        if (current.authored.preparations.keys.none { WardenLockOn.active(current, it) }) return false
        val meters = _atbMeters.value
        val eligible = listOf("nova", "zeke").all { id ->
            val member = current.combatants[id] ?: return false
            member.isAlive && member.breakTurns == 0 && member.statusEffects.none {
                !statusRegistry.definition(it.id)?.skipReason.isNullOrBlank()
            }
        }
        return eligible && listOf("nova", "zeke").any { (meters[it] ?: 0f) < 0.999f }
    }

    fun firstShieldCue(state: CombatState): String? {
        if (firstShieldLockSeen || state.outcome != null || !wardenFacesCrew(WARDEN_ID) ||
            state.combatants[WARDEN_ID]?.statusEffects?.any { it.id == "shield" } != true ||
            state.combatants["nova"]?.isAlive != true || state.combatants["zeke"]?.isAlive != true) return null
        return if (state.combatants.getValue("nova").momentum == 0) "Nova · Attack to build Momentum"
            else "Save Momentum for Arc Tether"
    }

    fun wardenTiming(state: CombatState, meters: Map<String, Float>): WardenTiming? {
        if (!WardenLockOn.active(state, WARDEN_ID)) return null
        val nova = state.combatants.getValue("nova")
        val ready = (meters["nova"] ?: 0f) >= .999f
        val gauge = meters[WARDEN_ID] ?: 1f
        val tether = skillById[WardenLockOn.TETHER]
        val build = nova.momentum == 0 && nova.breakTurns == 0 && tether != null &&
            (ready || isWaitingForProtectedPairReady()) && SkillEconomy.basicGain(nova) > 0 &&
            skillUnavailableReason("nova", tether, momentum = 1) == null
        return WardenTiming(
            novaReady = ready, zekeReady = (meters["zeke"] ?: 0f) >= .999f, canBuild = build,
            timeForBoth = gauge <= .65f, timeForStop = gauge < .85f, timeForSetup = gauge <= .4f
        )
    }

    fun controlProtectionHint(skill: Skill, state: CombatState?, targetId: String? = null): String? {
        // Legacy skill statuses omit the hostile source, so grace does not block them.
        if (!crewPrototypeEnabled || state == null) return null
        return com.example.starborn.feature.combat.presentation.bossProtectionHint(state, skill, statusRegistry, targetId)
    }

    fun tacticalHintForSkill(actorId: String, skill: Skill): String? {
        val current = _state.value ?: return null
        if (current.outcome != null || skill.basePower <= 0 || CombatElements.isHealing(skill)) return null
        val targetId = _selectedEnemies.value.firstOrNull { current.combatants[it]?.isAlive == true }
            ?: enemyIdList.singleOrNull { current.combatants[it]?.isAlive == true }
            ?: enemyIdList.firstOrNull { current.combatants[it]?.isAlive == true && WardenLockOn.active(current, it) }
            ?: enemyIdList.firstOrNull { current.combatants[it]?.isAlive == true }
            ?: return null
        return com.example.starborn.feature.combat.presentation.skillTacticalHint(current, actorId, skill.id, targetId)
    }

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
            com.example.starborn.domain.combat.GuestCombatants.skills +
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
        val baseParty = (if (partyIds.isEmpty()) players.take(1) else partyIds.mapNotNull { id ->
            players.find { it.id == id }
        }).ifEmpty { players.take(1) }
        val guestAlly = com.example.starborn.domain.combat.GuestCombatants.guestForEncounter(
            roomId = sessionSnapshot.roomId,
            enemyIds = enemyIds,
            partyIds = baseParty.map { it.id },
            completedMilestones = sessionSnapshot.completedMilestones
        )
        guestPartyIds = setOfNotNull(guestAlly?.id)
        val resolvedParty = if (guestAlly != null) baseParty + guestAlly else baseParty

        playerParty = resolvedParty.toList()
        player = playerParty.firstOrNull()
        playerDefaultSkillIds = playerParty.associate { member -> member.id to member.skills.toSet() }
        val pendingEncounter = encounterCoordinator.consumePendingEncounter()
        encounterSourcePartyId = pendingEncounter?.sourcePartyId
        encounterIsAmbush = pendingEncounter?.isAmbush == true
        encounterIsPreemptive = pendingEncounter?.isPreemptive == true && !encounterIsAmbush
        encounterIsRespawned = pendingEncounter?.isRespawned == true
        val zekeInWorldOneCrew = "zeke" in partyIds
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
                        apReward = overrides?.apReward ?: enemy.apReward).forEncounterRoom(sessionSnapshot.roomId, hasGuestJed = com.example.starborn.domain.combat.GuestCombatants.JED_ID in guestPartyIds)
                            .forLaunchCrew(sessionSnapshot.roomId, zekeInWorldOneCrew),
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
        if ((currentRoomId.equals("admin_security", ignoreCase = true) ||
                currentRoomId.equals(COMBAT_TUTORIAL_ROOM_ID, ignoreCase = true)) &&
            COMBAT_TUTORIAL_ENEMY_ID in encounterEnemyIdList &&
            COMBAT_TUTORIAL_SKILL_ID !in sessionStore.state.value.unlockedSkills
        ) {
            sessionStore.unlockSkill(COMBAT_TUTORIAL_SKILL_ID)
        }
        preSimulationInventory = if (currentRoomId == CombatRetreatRules.SIMULATION_DECK_ROOM_ID) {
            inventoryService.snapshot()
        } else {
            null
        }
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

        crewPrototypeEnabled = com.example.starborn.domain.leveling.CrewBuildPrototype.isEnabled(progression)
        actionProcessor = CombatActionProcessor(
            ownsSkill = { actor, skill -> skillsForPlayer(actor).any { it.id == skill.id } },
            prototypeMode = crewPrototypeEnabled,
            explicitStatusSkillIds = if (com.example.starborn.domain.leveling.NovaBuildPrototype.isEnabled(progression))
                allSkills.filter { it.character in setOf("nova", "zeke", "orion", "gh0st", com.example.starborn.domain.combat.GuestCombatants.JED_ID) }.map { it.id }.toSet() else emptySet(),
            random = random,
            engine = combatEngine,
            statusRegistry = statusRegistry,
            skillLookup = { id -> skillById[id] },
            consumeItem = { itemId -> inventoryService.useItem(itemId) },
            itemLookup = { itemId -> itemCatalog.findItem(itemId) },
            forcePhysicalHit = { attackerId, targetId ->
                val tutorial = _combatTutorial.value
                // The first free follow-up teaches the bonus. A random miss would hide it.
                val guidedFollowUp = loaderBreakGraceSeconds > 0f && targetId == "faulted_loader" &&
                    attackerId in playerIdList && (_state.value?.combatants?.get(targetId)?.breakTurns ?: 0) > 0
                guidedFollowUp || (tutorial?.step == CombatTutorialStep.TARGET_PRYBAR_PIN ||
                    tutorial?.step == CombatTutorialStep.TARGET_HYDRAULIC_KICK ||
                    tutorial?.step == CombatTutorialStep.AWAIT_BASIC_RESULT ||
                    tutorial?.step == CombatTutorialStep.AWAIT_JED_PIN ||
                    tutorial?.step == CombatTutorialStep.AWAIT_SHIELD_BREAK) &&
                    attackerId == tutorial.expectedActorId &&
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
            primeTutorialTurn = ::primeTutorialTurn,
            hasGuestJed = { com.example.starborn.domain.combat.GuestCombatants.JED_ID in guestPartyIds }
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
                    val canonicalEnemyId = id.substringBefore('#')
                    val activeBarrierStatuses = when {
                        canonicalEnemyId == "acoustic_bulwark" && currentRoomId in setOf("admin_security", "mine_checkpoint", "launch_lift") ->
                            listOf(
                                StatusEffect(id = "guard", remainingTurns = 2, stacks = 1, sourceId = id),
                                StatusEffect(id = "shield", remainingTurns = 2, stacks = 1, sourceId = id)
                            )
                        canonicalEnemyId == "resonance_buoy" && currentRoomId == "launch_lift" ->
                            listOf(StatusEffect(id = "shield", remainingTurns = 2, stacks = 1, sourceId = id))
                        id == "echo_borer#1" && currentRoomId == "mine_alpha" ->
                            listOf(StatusEffect(id = "guard", remainingTurns = 1, stacks = 1, sourceId = id))
                        else -> emptyList()
                    }
                    if (activeBarrierStatuses.isEmpty()) combatantState
                    else combatantState.copy(statusEffects = combatantState.statusEffects + activeBarrierStatuses)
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
            val seededWithIntel = seeded?.let { com.example.starborn.domain.combat.ExplorationBossIntel.apply(it, sessionSnapshot.completedMilestones) }
            val finalSeeded = seededWithIntel?.state ?: seeded
            _state.value = if (finalSeeded != null && tutorialTracker.isCombatTutorialEligible(encounterEnemyIdList, sessionSnapshot, currentRoomId)) {
                tutorialTracker.seedCombatTutorial(finalSeeded, enemyIdList, currentRoomId)
            } else {
                finalSeeded
            }
            if ("ms_w1_mq01_loader_inspected" in sessionSnapshot.completedMilestones) {
                inspectLoaderRelay("faulted_loader")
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
                seededWithIntel != null && _combatTutorial.value == null -> {
                    val accent = when (seededWithIntel.accentKey) {
                        "ORION" -> CombatBannerAccent.ORION
                        "GHOST" -> CombatBannerAccent.GHOST
                        "ZEKE" -> CombatBannerAccent.ZEKE
                        "SOURCE" -> CombatBannerAccent.SOURCE
                        else -> CombatBannerAccent.NOVA
                    }
                    _combatBanner.value = CombatBannerMessage(
                        id = UUID.randomUUID().toString(),
                        primary = seededWithIntel.bannerPrimary,
                        secondary = seededWithIntel.bannerSecondary,
                        accent = accent,
                        icon = CombatBannerIcon.STATUS,
                        importance = CombatBannerImportance.IMPORTANT
                    )
                }
                com.example.starborn.domain.combat.GuestCombatants.JED_ID in guestPartyIds && _combatTutorial.value == null -> {
                    postJedOpeningBanner()
                }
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

    fun basicAttackTargetsAllEnemies(actorId: String?): Boolean =
        actorId?.let { _state.value?.combatants?.get(it)?.combatant?.weapon?.attack } is WeaponAttack.AllEnemies

    fun playerAttack(targetIdOverride: String? = null) {
        val attackerId = _awaitingAction.value ?: return
        val snapshot = _state.value ?: return
        if (snapshot.outcome != null || snapshot.combatants[attackerId]?.isAlive != true) return
        val targetId = targetIdOverride ?: resolveEnemyTargets(snapshot).firstOrNull() ?: return
        if (targetId !in enemyIdList || snapshot.combatants[targetId]?.isAlive != true) return
        val tutorial = _combatTutorial.value
        if (tutorial != null) {
            if (tutorial.step != CombatTutorialStep.TARGET_BASIC_ATTACK) return
            val allEnemyWeapon = basicAttackTargetsAllEnemies(attackerId)
            if (attackerId != COMBAT_TUTORIAL_PLAYER_ID || (!allEnemyWeapon && targetIdOverride != tutorial.targetId)) return
            tutorialTracker.setCombatTutorialStep(CombatTutorialStep.AWAIT_BASIC_RESULT)
        }
        clearCombatBanner()
        executePlayerAttack(attackerId, targetId)
    }

    fun skillDisplayName(id: String): String? = skillById[id]?.name
    fun skillUsesPerBattle(id: String): Int? = skillById[id]?.usesPerBattle

    fun guard() {
        val id = _awaitingAction.value ?: return
        if (_combatTutorial.value != null || _state.value?.outcome != null) return
        updateState { current ->
            if (current.combatants[id]?.isAlive != true) return@updateState current
            actionProcessor.execute(current, CombatAction.Defend(id), ::victoryReward).applyOutcomeResults(current)
        }
        clearAwaitingAction(id)
        concludeActorTurn(id)
    }

    fun canInspectDuringTutorial(enemyId: String): Boolean {
        val tutorial = _combatTutorial.value ?: return true
        return tutorial.tutorialType == CombatTutorialType.LOADER_WEAKNESS &&
            tutorial.targetId == enemyId &&
            (tutorial.step == CombatTutorialStep.CHOOSE_JED_SKILLS || tutorial.step == CombatTutorialStep.CHOOSE_SKILLS)
    }

    fun useSkill(skill: Skill, explicitTargets: List<String>? = null): Boolean {
        val attackerId = _awaitingAction.value ?: return false
        val current = _state.value ?: return false
        if (current.outcome != null || current.combatants[attackerId]?.isAlive != true) return false
        if (skill !in skillsForPlayer(attackerId) || !canUseSkill(attackerId, skill)) return false
        val targets = explicitTargets ?: resolveSkillTargets(skill, current, attackerId)
        val scope = determineSkillTargeting(skill)
        when (scope) {
            SkillTargeting.ALL_ALLIES, SkillTargeting.ALL_ENEMIES ->
                if (targets.toSet() != resolveSkillTargets(skill, current, attackerId).toSet()) return false
            SkillTargeting.SELF -> if (targets.singleOrNull() != attackerId) return false
            SkillTargeting.SINGLE_ALLY -> if (targets.singleOrNull() !in playerIdList) return false
            SkillTargeting.SINGLE_ENEMY -> if (targets.singleOrNull() !in enemyIdList) return false
        }
        val tutorial = _combatTutorial.value
        if (tutorial != null && (tutorial.step !in setOf(CombatTutorialStep.TARGET_PRYBAR_PIN,
                CombatTutorialStep.TARGET_HYDRAULIC_KICK) || attackerId != tutorial.expectedActorId ||
                skill.id != tutorial.expectedSkillId || explicitTargets?.singleOrNull() != tutorial.targetId)) return false

        val action = CombatAction.SkillUse(attackerId, skill.id, targets)
        val resolved = actionProcessor.execute(current, action, ::victoryReward)
        if (resolved === current) return false
        val committed = resolved.log.drop(current.log.size).any { it is CombatLogEntry.ActionQueued && it.action == action }
        if (committed && tutorial != null) {
            tutorialTracker.setCombatTutorialStep(if (tutorial.step == CombatTutorialStep.TARGET_PRYBAR_PIN)
                CombatTutorialStep.AWAIT_JED_PIN else CombatTutorialStep.AWAIT_SHIELD_BREAK)
        }
        updateState { resolved.applyOutcomeResults(current) }
        if (committed) {
            telemetry.record("combat_action", mapOf("actor_id" to attackerId, "action_type" to "skill",
                "skill_id" to skill.id, "target_ids" to targets))
            if (isSupportSkill(skill)) {
                emitSupportCue(attackerId, skill.name, targets.filter { it in playerIdList }.ifEmpty { listOf(attackerId) }, ACTION_INTRO_PAUSE_MS)
            }
            val key = "$attackerId:${skill.id}"
            if (skill.usesPerBattle != null) skillUsageCounts[key] = skillUsageCounts.getOrDefault(key, 0) + 1
            val payment = SkillEconomy.resolve(skill, current.combatants.getValue(attackerId).momentum, CombatPlaytestBridge.isOpMode)
            if (payment.powerTier > 0) playBattleCue("momentum_ready")
            triggerAttackLunge(attackerId, resolveSkillAnimationStyle(skill), ACTION_INTRO_PAUSE_MS)
        }
        clearAwaitingAction(attackerId)
        concludeActorTurn(attackerId)
        return committed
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
        var struckTargets = emptyList<String>()
        val action = CombatAction.BasicAttack(attackerId, targetId)
        updateState { current ->
            val attackerState = current.combatants[attackerId] ?: return@updateState current
            if (targetId !in current.combatants) return@updateState current
            val targets = if (basicAttackTargetsAllEnemies(attackerId)) {
                enemyIdList.filter { current.combatants[it]?.isAlive == true }
            } else listOf(targetId)
            val previousLogSize = current.log.size
            val resolved = actionProcessor.execute(current, action, ::victoryReward)
            val newEntries = resolved.log.drop(previousLogSize)
            val damageEntries = newEntries
                .filterIsInstance<CombatLogEntry.Damage>()
                .filter { it.sourceId == attackerId }
            attackMissed = damageEntries.isNotEmpty() &&
                damageEntries.all { it.amount == 0 && it.element == "miss" }
            struckTargets = targets
            executed = true
            resolved.applyOutcomeResults(current)
        }
        if (executed) {
            telemetry.record(
                "combat_action",
                mapOf("actor_id" to attackerId, "action_type" to "basic_attack", "target_ids" to struckTargets)
            )
            val currentMomentum = _state.value?.combatants?.get(attackerId)?.momentum ?: 0
            if (currentMomentum == CombatActionProcessor.MAX_MOMENTUM) {
                playBattleCue("momentum_ready")
            }
            val style = if (attackMissed) AttackLungeStyle.MISS else AttackLungeStyle.MELEE
            triggerAttackLunge(attackerId, style)
            clearAwaitingAction(attackerId)
            concludeActorTurn(attackerId)
            // A charged weapon's first command does not hit or pay Momentum.
            val lesson = _combatTutorial.value
            if (lesson?.step == CombatTutorialStep.AWAIT_BASIC_RESULT &&
                _state.value?.combatants?.get(attackerId)?.weaponCharge != null) {
                scheduleTutorialExplanation(lesson, CombatTutorialStep.SELECT_NOVA_ATTACK, 0L)
            }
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
        if (_lungeActorInProgress.value == null) pauseAtbForAnimation()
        _lungeActorInProgress.value = actorId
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
        if (_lungeToken.value == token && _lungeActorInProgress.value != null) {
            lungeIntroJob?.cancel()
            lungeIntroJob = null
            _lungeActorId.value = null
            _lungeActorInProgress.value = null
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

    fun retreatPolicy(): CombatRetreatPolicy = CombatRetreatRules.evaluate(
        roomId = encounterRoomId,
        enemyIds = encounterEnemyIdList,
        enemies = activeEnemyDefinitions,
        tutorialAllowsRetreat = isCombatTutorialCommandEnabled("Retreat")
    )

    fun attemptRetreat(allowWithoutTurn: Boolean = false) {
        val policy = retreatPolicy()
        if (!policy.allowed) return
        val bypassTurnRequirement = allowWithoutTurn && policy.canTriggerFromPauseAnytime
        val attackerId = _awaitingAction.value
            ?: (if (bypassTurnRequirement) playerParty.firstOrNull()?.id else null)
            ?: return
        var executed = false
        updateState { current ->
            if (current.outcome != null) return@updateState current
            if (!bypassTurnRequirement) {
                val attackerState = current.combatants[attackerId] ?: return@updateState current
                if (!attackerState.isAlive) {
                    clearAwaitingAction(attackerId)
                    return@updateState current
                }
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
            if (!bypassTurnRequirement) {
                concludeActorTurn(attackerId)
            }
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
            if (!tutorial.isSelectActorStep || actorId != tutorial.expectedActorId) return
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
            CombatTutorialStep.SELECT_JED_SKILL -> tutorialTracker.setCombatTutorialStep(CombatTutorialStep.CHOOSE_JED_SKILLS)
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

    private fun postJedOpeningBanner() {
        _combatBanner.value = CombatBannerMessage(
            id = UUID.randomUUID().toString(),
            primary = "Jed",
            secondary = "“I’ll pin it. You hit it.”",
            accent = CombatBannerAccent.ZEKE,
            icon = CombatBannerIcon.STATUS,
            importance = CombatBannerImportance.IMPORTANT
        )
    }

    fun onCombatTutorialContinue() {
        val before = _combatTutorial.value
        if (before?.step == CombatTutorialStep.SUCCESS && before.tutorialType == CombatTutorialType.LOADER_WEAKNESS) {
            loaderBreakGraceSeconds = LOADER_BREAK_GRACE_SECONDS
        }
        tutorialTracker.onCombatTutorialContinue()
        if (before?.step == CombatTutorialStep.BRIEF &&
            before.tutorialType == CombatTutorialType.LOADER_WEAKNESS &&
            com.example.starborn.domain.combat.GuestCombatants.JED_ID in guestPartyIds
        ) {
            postJedOpeningBanner()
        }
    }

    fun skipCombatTutorial() {
        tutorialTracker.skipCombatTutorial()
    }




    fun onCombatTutorialCommand(command: String): Boolean {
        if (!tutorialTracker.onCombatTutorialCommand(command)) return false
        if (_awaitingAction.value == "zeke" &&
            (command.equals("skills", ignoreCase = true) || command.equals("abilities", ignoreCase = true))) {
            showZekeHint("tut_zeke_shatter_blow", "Shatter Blow", "Shatter Blow makes the target deal less damage for two turns.")
        }
        return true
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












































    private fun primeTutorialTurn(actorId: String) {
        val state = _state.value ?: return
        val actor = state.combatants[actorId] ?: return
        if (!actor.isAlive || state.outcome != null) return
        readyQueue.removeAll { it in playerIdList }
        readyQueue.add(0, actorId)
        _atbMeters.update { meters ->
            val updated = meters.toMutableMap()
            updated[actorId] = 1f
            if (actorId == com.example.starborn.domain.combat.GuestCombatants.JED_ID && "nova" in updated) {
                updated["nova"] = (updated["nova"] ?: 0.68f).coerceAtMost(0.78f)
            }
            updated
        }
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

    private fun earnedSkillIds(playerId: String, snapshot: GameSessionState): Set<String> =
        com.example.starborn.domain.leveling.CrewBuildPrototype.earnedSkills(snapshot) + playerDefaultSkillIds[playerId].orEmpty()

    fun skillsForPlayer(playerId: String): List<Skill> =
        run {
            val skills = playerSkillsById[playerId].orEmpty()
                .filterNot { it.id in NovaWeaponUpgrades.combatPassives || it.type.equals("passive", ignoreCase = true) }
            if (skills.isEmpty()) return@run emptyList()
            val snapshot = sessionStore.state.value
            val allowed = earnedSkillIds(playerId, snapshot)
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

    fun canOfferCounter(actorId: String, skillId: String): Boolean =
        skillsForPlayer(actorId).any { it.id == skillId && canUseSkill(actorId, it) }

    fun canUseSkill(actorId: String, skill: Skill): Boolean =
        skillUnavailableReason(actorId, skill) == null

    fun skillUnavailableReason(actorId: String, skill: Skill): String? =
        skillUnavailableReason(actorId, skill, momentumFor(actorId))

    private fun skillUnavailableReason(actorId: String, skill: Skill, momentum: Int): String? {
        if (CombatPlaytestBridge.isOpMode) return null
        val state = _state.value ?: return "Combat unavailable"
        
        // 0. Check Jammed
        val actorState = state.combatants[actorId] ?: return "Character unavailable"
        if (skillsForPlayer(actorId).none { it.id == skill.id }) return "Ability unavailable"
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
        
        return SkillEconomy.resolve(skill, momentum).unavailable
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
        val weapon = _state.value?.combatants?.get(actorId)?.combatant?.weapon ?: return null to null
        val element = CombatElements.normalize(weapon.attack.element)?.takeUnless { it == CombatElements.PHYSICAL }
        val status = statusRegistry.definition(weapon.statusOnHit)?.let {
            "${it.displayName ?: it.name} ${weapon.statusChance.toBigDecimal().stripTrailingZeros().toPlainString()}%"
        }
        return element to status
    }

    fun hasCryoBypass(actorId: String): Boolean =
        ModPassives.CRYO_BYPASS in _state.value?.combatants?.get(actorId)?.combatant?.modPassives.orEmpty()

    fun knownAffinities(target: CombatantState, discovered: Set<String>) =
        com.example.starborn.feature.combat.presentation.knownAffinities(discovered) { element ->
            combatEngine.resolveAffinityTier(target, element)
        }

    fun hasBrittleEnemy(): Boolean = _state.value?.combatants?.values.orEmpty().any { target ->
        target.combatant.side == CombatSide.ENEMY && target.hp > 0 && target.statusEffects.any { it.id == "brittle" }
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
                        target.breakTurns > 0 ||
                            target.statusEffects.any { it.id.equals("stun", true) || it.id.equals("stagger", true) }
                    }
                }
                trimmed.startsWith("self_not_") -> {
                    val statusId = trimmed.removePrefix("self_not_")
                    actorState.statusEffects.none { it.id.equals(statusId, ignoreCase = true) && it.stacks > 0 }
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

    private fun updateState(block: (CombatState) -> CombatState) {
        val current = _state.value ?: return
        val updated = AuthoredEncounterRules.reconcile(block(current), enemyDefinitions, statusRegistry, current)
        if (updated === current) return
        val newEntries = updated.log.drop(current.log.size)
        val downedEnemies = newEntries.filterIsInstance<CombatLogEntry.Damage>()
            .filter { it.targetDefeated && updated.combatants[it.targetId]?.combatant?.side == CombatSide.ENEMY }
            .map { it.targetId }
        // Keep sprites visible before publishing the HP change. Skill impacts arrive after the wind-up.
        if (downedEnemies.isNotEmpty()) _pendingEnemyKnockouts.update { it + downedEnemies }
        _state.value = updated
        processNewLogEntries(current, updated, newEntries)
        if (updated.outcome == null && updated.authored.phases != current.authored.phases &&
            updated.authored.phases.isNotEmpty()) {
            if (campaignBeast && (updated.authored.phases.keys - current.authored.phases.keys)
                    .any { enemyDefinitions[it]?.id == "the_beast" }) {
                emitAudio(World2Cues.dip(.42f, null, 24, 720, 420) +
                    World2Cues.sound("sfx_w2_beast_frenzy", .76f, SoundPulse.FRENZY, AudioCueType.BATTLE))
            } else maybePlayTelegraphCue()
        }
        if (updated.outcome != null && pendingLoaderBreak != null) {
            sessionStore.markTutorialCompleted(COMBAT_LOADER_TUTORIAL_ID)
            pendingLoaderBreak = null
        }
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

    private fun processNewLogEntries(previous: CombatState, updated: CombatState, newEntries: List<CombatLogEntry>) {
        if (newEntries.isEmpty()) return
        var linkCuePending = true
        val skippedActors = newEntries.filterIsInstance<CombatLogEntry.TurnSkipped>()
            .map { it.actorId }
            .toSet()
        val openingFollowUps = newEntries.filterIsInstance<CombatLogEntry.PassiveTriggered>()
            .mapNotNull { entry -> entry.openingFollowUpTargetId?.let { entry.actorId to it } }
            .toMutableSet()
        var currentAction: CombatAction? = null
        var actionDamageIndex = 0
        newEntries.forEach { entry ->
            when (entry) {
                is CombatLogEntry.ActionQueued -> {
                    currentAction = entry.action
                    actionDamageIndex = 0
                    linkCuePending = true
                    resetAtbMeter(entry.actorId)
                    combatFxEvents.tryEmit(CombatFxEvent.TurnQueued(entry.actorId))
                    if (shouldPauseForAttackAnimation(entry.action)) {
                        pauseForAttackAnimation()
                    }
                    if (entry.actorId !in skippedActors) {
                        playCombatActionSound(entry.action, updated)
                    }
                    setCombatBanner(entry, updated, previous = previous)
                }
                is CombatLogEntry.Damage -> {
                    val isStatusTick = entry.sourceId.startsWith(STATUS_SOURCE_PREFIX)
                    val targetPan = combatantStereoPan(entry.targetId, updated)
                    val isReactiveHit = !isStatusTick && !entry.isReflected && entry.sourceId != currentAction?.actorId
                    if (isReactiveHit) {
                        playCharacterAttackSound(entry.sourceId, null)
                    }
                    val baseDelayMs = actionEffectDelayMs(currentAction)
                    val staggerMs = if (!isStatusTick && !entry.isReflected) {
                        (actionDamageIndex++ * AOE_IMPACT_STAGGER_MS).coerceAtMost(MAX_AOE_IMPACT_STAGGER_MS)
                    } else 0L
                    val effectDelayMs = baseDelayMs + staggerMs
                    if (entry.amount == 0 && entry.element == "miss") {
                        val targetIsPlayer = entry.targetId in playerIdList
                        if (!targetIsPlayer && entry.targetId !in suppressMissLungeTargets) {
                            // Only trigger the miss lunge for non-player targets; players dodging should stay put.
                            triggerMissLunge(entry.targetId)
                        }
                    }
                    val showAttackFx = shouldShowAttackFx(entry, currentAction, updated)
                    val targetDefeated = entry.targetDefeated
                    if ((entry.isWeakness || entry.isVantage) && entry.amount > 0 && entry.sourceId in playerIdList) {
                        enemyDefinitions[entry.targetId]?.let { enemy ->
                            sessionStore.discoverEnemyWeakness(enemy.id, entry.element ?: "physical")
                        }
                    }
                    val fxElement = resolveImpactElement(entry, updated)
                    if (fxElement == "blocked" || entry.guardDamagePrevented > 0 || entry.braceDamagePrevented > 0) {
                        if (effectDelayMs <= 0L) {
                            maybePlayShieldBlockCue(targetPan)
                        } else {
                            viewModelScope.launch {
                                delay(effectDelayMs)
                                maybePlayShieldBlockCue(targetPan)
                            }
                        }
                    }
                    if (isStatusTick && entry.amount > 0) {
                        maybePlayDotTickCue(targetPan)
                    }
                    if (entry.isReflected && entry.amount > 0) {
                        playBattleCue("mirror_reflect", pan = targetPan)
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
                        emitShieldBreak(entry.targetId, effectDelayMs, isStabilityBreak = false)
                    }
                    val tutorial = _combatTutorial.value
                    if (tutorial?.step == CombatTutorialStep.AWAIT_JED_PIN &&
                        entry.sourceId == com.example.starborn.domain.combat.GuestCombatants.JED_ID &&
                        entry.targetId == tutorial.targetId
                    ) {
                        if (targetDefeated) {
                            tutorialTracker.completeCombatTutorial()
                        } else {
                            val bank = updated.combatants[COMBAT_TUTORIAL_PLAYER_ID]?.momentum ?: 0
                            val next = if (bank == 0) CombatTutorialStep.SELECT_NOVA_ATTACK
                                else CombatTutorialStep.SELECT_NOVA_SKILL
                            scheduleTutorialExplanation(tutorial, next, effectDelayMs)
                        }
                    } else if (tutorial?.step == CombatTutorialStep.AWAIT_SHIELD_BREAK &&
                        entry.sourceId == COMBAT_TUTORIAL_PLAYER_ID &&
                        entry.targetId == tutorial.targetId
                    ) {
                        if (tutorial.tutorialType == CombatTutorialType.LOADER_WEAKNESS) {
                            if (!targetDefeated && updated.combatants[entry.targetId]?.breakTurns == 0) {
                                pendingLoaderBreak = tutorial
                                _combatTutorial.value = null
                            }
                        } else if (isGuardBroken || targetDefeated) {
                            scheduleTutorialExplanation(tutorial, CombatTutorialStep.SUCCESS, effectDelayMs)
                        }
                    }
                    val impactSkillId = (currentAction as? CombatAction.SkillUse)
                        ?.takeIf { !isReactiveHit && !isStatusTick && !entry.isReflected && entry.sourceId == it.actorId }
                        ?.skillId
                    emitImpact(
                        entry = entry,
                        elementOverride = fxElement,
                        showAttackFx = showAttackFx,
                        delayMs = effectDelayMs,
                        isGuardBreak = isGuardBroken,
                        targetPan = targetPan,
                        playLinkCue = entry.linkDamagePrevented > 0 && linkCuePending,
                        usedCrewOpening = entry.amount > 0 && openingFollowUps.remove(entry.sourceId to entry.targetId),
                        isStatusTick = isStatusTick,
                        isTripleBurst = !isReactiveHit && !isStatusTick && !entry.isReflected &&
                            (currentAction as? CombatAction.SkillUse)?.skillId == "triple_burst",
                        skillId = impactSkillId
                    )
                    if (entry.linkDamagePrevented > 0) linkCuePending = false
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
                }
                is CombatLogEntry.Heal -> {
                    if (entry.sourceId.startsWith(STATUS_SOURCE_PREFIX) && entry.amount > 0) {
                        maybePlayHotTickCue(combatantStereoPan(entry.targetId, updated))
                    }
                    emitHeal(entry, actionEffectDelayMs(currentAction))
                    setCombatBanner(entry, updated, currentAction, previous)
                }
                is CombatLogEntry.StatusApplied -> {
                    maybePlayErosionWarningCue(entry, updated)
                    val statusContactDelayMs = actionEffectDelayMs(currentAction) + 85L
                    if (entry.statusId.equals("crew_opening", ignoreCase = true)) {
                        val openingPan = combatantStereoPan(entry.targetId, updated)
                        if (statusContactDelayMs <= 0L) {
                            playBattleCue("opening_mark", pan = openingPan)
                        } else {
                            viewModelScope.launch {
                                delay(statusContactDelayMs)
                                playBattleCue("opening_mark", pan = openingPan)
                            }
                        }
                    }
                    // Combine the two buff popups and Guard into one cue on Nova's portrait.
                    val smoke = currentAction is CombatAction.Defend && entry.targetId == currentAction?.actorId &&
                        NovaWeaponUpgrades.hasSmokeGuard(updated.combatants[entry.targetId])
                    when {
                        smoke && entry.statusId == "guard" -> {
                            emitStatusApplied(entry, 0L, smokeGuard = true)
                            _combatBanner.value = CombatBannerMessage(
                                id = bannerSession?.id ?: UUID.randomUUID().toString(),
                                primary = "Smoke Bomb",
                                secondary = "Guard · +${NovaWeaponUpgrades.SMOKE_EVASION} Evasion · ${NovaWeaponUpgrades.SMOKE_TURNS} turns",
                                icon = CombatBannerIcon.GUARD, accent = CombatBannerAccent.NOVA,
                                actorLabel = combatantName(updated, entry.targetId), isPlayerActor = true,
                                importance = CombatBannerImportance.IMPORTANT
                            )
                        }
                        smoke && (entry.statusId == "buff_defense" || entry.statusId == "buff_evasion") -> Unit
                        else -> {
                            emitStatusApplied(entry, statusContactDelayMs)
                            setCombatBanner(entry, updated, currentAction, previous = previous)
                        }
                    }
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
                        CombatFxEvent.CombatOutcomeFx.OutcomeType.DEFEAT -> playDefeatMusic()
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
                is CombatLogEntry.TurnSkipped -> setCombatBanner(entry, updated, previous = previous)
                is CombatLogEntry.PassiveTriggered -> {
                    entry.scanResults.forEach { (targetId, elements) ->
                        enemyDefinitions[targetId]?.let { enemy ->
                            elements.forEach { sessionStore.discoverEnemyWeakness(enemy.id, it) }
                        }
                    }
                    if (updated.outcome == null) {
                        if (entry.scanResults.isNotEmpty()) {
                            playBattleCue("skill_target_scan", pan = combatantStereoPan(entry.scanResults.keys.first(), updated))
                        }
                        entry.turnGaugeGain?.let { gain ->
                            boostAtb(gain.targetId, gain.fraction)
                            if (entry.label == WardenLockOn.HOLD && gain.targetId in playerIdList) {
                                promoteProtectedFollowUpReady(gain.targetId, updated)
                            }
                        }
                    }
                    if (entry.label == WardenLockOn.HOLD) {
                        maybePlayShieldBlockCue(combatantStereoPan("the_iron_warden", updated))
                    } else if (entry.label == WardenLockOn.VENT || entry.label == WardenLockOn.WEDGE) {
                        if (entry.label == WardenLockOn.VENT) {
                            playBattleCue("skill_smoke_cloak", pan = combatantStereoPan("the_iron_warden", updated))
                        } else {
                            maybePlayShieldBreakCue()
                        }
                        if (updated.outcome == null) {
                            val wardens = enemyIdList.filter { id ->
                                enemyTypeId(id) == "the_iron_warden" && updated.combatants[id]?.isAlive == true
                            }
                            if (wardens.isNotEmpty()) {
                                firstShieldLockGraceSeconds = 0f
                                _atbMeters.update { existing ->
                                    if (existing.isEmpty()) existing
                                    else existing + wardens.associateWith { id -> maxOf(existing[id] ?: 0f, 0.82f) }
                                }
                            }
                        }
                    } else if (entry.label == WardenLockOn.GAP) {
                        playBattleCue("skill_target_scan", pan = combatantStereoPan("the_iron_warden", updated))
                    }
                    if (entry.scanResults.isEmpty() || updated.outcome == null) {
                        setCombatBanner(entry, updated, previous = previous)
                    }
                }
            }
        }
        if (currentAction != null) {
            bannerSession = null
        }
        syncCombatMuffle(updated)
        val newlyBroken = updated.combatants.mapNotNull { (id, updatedState) ->
            val before = previous.combatants[id]?.breakTurns ?: 0
            if (before <= 0 && updatedState.breakTurns > 0) id else null
        }
        val loaderLesson = pendingLoaderBreak ?: _combatTutorial.value?.takeIf {
            it.tutorialType == CombatTutorialType.LOADER_WEAKNESS && it.step == CombatTutorialStep.AWAIT_SHIELD_BREAK
        }
        val earnedBreak = loaderLesson?.takeIf {
            updated.outcome == null && (updated.combatants[it.targetId]?.breakTurns ?: 0) > 0 &&
                (it.targetId in newlyBroken || newEntries.filterIsInstance<CombatLogEntry.Damage>().any { hit ->
                    hit.targetId == it.targetId && hit.sourceId == COMBAT_TUTORIAL_PLAYER_ID
                })
        }
        if (earnedBreak != null) {
            pendingLoaderBreak = null
            _combatTutorial.value = earnedBreak
            scheduleTutorialExplanation(earnedBreak, CombatTutorialStep.SUCCESS, actionEffectDelayMs(currentAction))
        }
        if (newlyBroken.isNotEmpty()) {
            maybePlayStabilityBreakCue()
            newlyBroken.forEach { emitShieldBreak(it, actionEffectDelayMs(currentAction), isStabilityBreak = true) }
            _atbMeters.update { existing ->
                if (existing.isEmpty()) existing else existing + newlyBroken.associateWith { 0f }
            }
            newlyBroken.forEach { removeFromReadyQueue(it) }
        }
        if (updated.outcome == null) {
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
        val interrupt = newEntries.filterIsInstance<CombatLogEntry.TurnSkipped>().lastOrNull { it.reason.endsWith(" interrupted") }
        val reward = newEntries.filterIsInstance<CombatLogEntry.WeaknessReward>().lastOrNull()
        val response = newEntries.filterIsInstance<CombatLogEntry.PassiveTriggered>().lastOrNull {
            WardenLockOn.isCallout(it.label)
        }
        // Keep the real break banner above cooldown and crew notices. On an unscouted
        // approach, report the remaining bar instead of claiming the Loader is Broken.
        if (earnedBreak != null) return
        if (loaderLesson != null && newEntries.filterIsInstance<CombatLogEntry.Damage>().any {
                it.targetId == loaderLesson.targetId && it.isWeakness && !it.targetDefeated
            }) {
            val left = updated.combatants.getValue(loaderLesson.targetId).stability
            _combatBanner.value = CombatBannerMessage(
                id = UUID.randomUUID().toString(),
                primary = "Shock · 2× Stability damage",
                secondary = "$left Stability left. Keep attacking to break it.",
                accent = CombatBannerAccent.SHOCK,
                icon = CombatBannerIcon.BURST,
                importance = CombatBannerImportance.IMPORTANT,
                isResolution = true
            )
            return
        }
        val feedback = response?.let { bannerForPassiveTriggered(it, updated).copy(isResolution = true, tags = emptyList()) }
            ?: interrupt?.let { interruptionBanner(it, previous, updated) }
            ?: defenseBanner(newEntries, updated, newlyBroken)
            ?: reward?.let { bannerForWeaknessReward(it, updated, newEntries) }
            ?: newEntries.filterIsInstance<CombatLogEntry.PassiveTriggered>().lastOrNull { it.label == "Field Intel" }
                ?.let { bannerForPassiveTriggered(it, updated) }
        if (feedback != null) _combatBanner.value = feedback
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
        delayMs: Long,
        isGuardBreak: Boolean = false,
        targetPan: Float = 0f,
        playLinkCue: Boolean,
        usedCrewOpening: Boolean = false,
        isStatusTick: Boolean = false,
        isTripleBurst: Boolean = false,
        skillId: String? = null
    ) {
        val targetDefeated = entry.targetDefeated
        val fireImpact: () -> Unit = {
            if (playLinkCue) playLinkProtectionCue()
            if (entry.element == "miss" && entry.amount == 0) {
                playBattleCue("miss_whoosh", pan = targetPan)
            } else if (entry.isImmune && elementOverride != "blocked" && !isStatusTick) {
                playBattleCue("resisted_hit", pan = targetPan)
            } else if (entry.amount > 0 && !isStatusTick && !entry.isReflected) {
                val now = elapsedRealtime()
                val allowImpactAudio = (now - lastImpactAudioAtMs) >= IMPACT_AUDIO_COOLDOWN_MS || isGuardBreak || usedCrewOpening
                if (allowImpactAudio) {
                    lastImpactAudioAtMs = now
                    val isHeavy = entry.critical || isGuardBreak || entry.isWeakness || entry.isBrokenBonus || targetDefeated
                    val impactAudio = audioRouter.commandsForBattleImpact(
                        isCrit = entry.critical,
                        isHeavy = isHeavy,
                        isShieldBreak = isGuardBreak,
                        isNormalHit = !isHeavy && !entry.isResisted && !usedCrewOpening,
                        isResisted = entry.isResisted,
                        isOpeningPayoff = usedCrewOpening,
                        pan = targetPan
                    )
                    emitAudio(impactAudio)
                }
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
                    targetDefeated = targetDefeated,
                    usedCrewOpening = usedCrewOpening,
                    isVantage = entry.isVantage,
                    isResisted = entry.isResisted,
                    isImmune = elementOverride != "blocked" && entry.isImmune,
                    braceDamagePrevented = entry.braceDamagePrevented,
                    guardDamagePrevented = entry.guardDamagePrevented,
                    linkDamagePrevented = entry.linkDamagePrevented,
                    isTripleBurst = isTripleBurst,
                    skillId = skillId
                )
            )
            if (targetDefeated) {
                val isAllyTarget = entry.targetId in playerIdList
                val enemyDef = if (isAllyTarget) null else enemyDefinitions[entry.targetId]
                val knockoutTier = enemyDef?.tier ?: "standard"
                val knockoutDurationMs = when (knockoutTier.trim().lowercase(Locale.US)) {
                    "boss" -> 1_950L
                    "miniboss" -> 1_150L
                    else -> CombatFxEvent.ATTACK_IMPACT_DURATION_MS
                }
                maybePlayKnockoutCue(isAlly = isAllyTarget, pan = targetPan)
                combatFxEvents.tryEmit(
                    CombatFxEvent.Knockout(
                        targetId = entry.targetId,
                        tier = knockoutTier,
                        enemyId = enemyDef?.id,
                        element = enemyDef?.element ?: "none",
                        tags = enemyDef?.tags.orEmpty(),
                        durationMs = knockoutDurationMs
                    )
                )
                if (entry.targetId in pendingEnemyKnockouts.value) {
                    viewModelScope.launch {
                        delay(knockoutDurationMs)
                        _pendingEnemyKnockouts.update { it - entry.targetId }
                    }
                }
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
        if (entry.guardDamagePrevented > 0 && entry.braceDamagePrevented == 0) return "blocked"
        val target = state.combatants[entry.targetId] ?: return entry.element
        val blocked = target.statusEffects.any { effect ->
            when (effect.id.trim().lowercase(Locale.getDefault())) {
                "invulnerable", "shield", "guard", "braced", "ring_guard" -> effect.stacks > 0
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

    private fun emitShieldBreak(targetId: String, delayMs: Long, isStabilityBreak: Boolean = true) {
        if (delayMs <= 0L) {
            combatFxEvents.tryEmit(CombatFxEvent.ShieldBreak(targetId = targetId, isStabilityBreak = isStabilityBreak))
            return
        }
        viewModelScope.launch {
            delay(delayMs)
            combatFxEvents.tryEmit(CombatFxEvent.ShieldBreak(targetId = targetId, isStabilityBreak = isStabilityBreak))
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

    private fun maybePlayShieldBlockCue(pan: Float = 0f) {
        val now = elapsedRealtime()
        if (now - lastShieldBlockCueAtMs < 280L) return
        lastShieldBlockCueAtMs = now
        playBattleCue("shield_block", pan = pan)
    }

    private fun maybePlayDotTickCue(pan: Float = 0f) {
        val now = elapsedRealtime()
        if (now - lastDotTickCueAtMs < 180L) return
        lastDotTickCueAtMs = now
        playBattleCue("dot_tick", pan = pan)
    }

    private fun maybePlayHotTickCue(pan: Float = 0f) {
        val now = elapsedRealtime()
        if (now - lastHotTickCueAtMs < 180L) return
        lastHotTickCueAtMs = now
        playBattleCue("hot_tick", pan = pan)
    }

    private fun maybePlayKnockoutCue(isAlly: Boolean, pan: Float = 0f) {
        val now = elapsedRealtime()
        if (now - lastKnockoutCueAtMs < 180L) return
        lastKnockoutCueAtMs = now
        playBattleCue(if (isAlly) "ally_down" else "enemy_ko", pan = pan)
    }

    private val campaignBeast get() = encounterRoomId == "sector9_canopy_ridge"

    private fun playHuntWarning(preparation: EnemyPreparation): Boolean {
        val brass = preparation.metallicHesitation
        val warning = when (preparation.skillId) {
            "beast_hunt_claw" -> World2Cues.dip(.57f, null, 25, if (brass) 680 else 400, 280) +
                World2Cues.sound("sfx_w2_beast_mark", .76f, SoundPulse.MARK, AudioCueType.BATTLE)
            "beast_frenzy_claw" -> World2Cues.dip(.62f, null, 20, 340, 200) +
                World2Cues.sound("sfx_w2_beast_mark", .68f, SoundPulse.CLAW, AudioCueType.BATTLE)
                    .copy(pitch = 1.12f)
            "beast_frenzy_pounce" -> World2Cues.dip(.54f, null, 14, 240, 170) +
                World2Cues.sound("sfx_w2_beast_pounce", .78f, SoundPulse.POUNCE, AudioCueType.BATTLE)
            else -> return false
        }
        emitAudio(warning)
        if (brass || preparation.skillId == "beast_frenzy_claw") viewModelScope.launch {
            fun pending() = !backgroundPaused && !atbMenuPaused && _state.value?.outcome == null &&
                _state.value?.authored?.preparations?.get(preparation.actorId) === preparation
            delay(if (brass) 210L else 180L)
            if (!pending()) return@launch
            if (brass) {
                emitAudio(listOf(World2Cues.sound("sfx_w2_beast_brass", .75f, SoundPulse.BRASS, AudioCueType.BATTLE)))
                delay(155)
                if (pending()) emitAudio(listOf(World2Cues.sound("sfx_w2_beast_brass", .52f,
                    type = AudioCueType.BATTLE).copy(pitch = 1.15f)))
            } else emitAudio(listOf(World2Cues.sound("sfx_w2_beast_mark", .55f,
                type = AudioCueType.BATTLE).copy(pitch = 1.24f)))
        }
        return true
    }

    private fun maybePlayTelegraphCue(pan: Float = 0f) {
        val now = elapsedRealtime()
        if (now - lastTelegraphCueAtMs < 350L) return
        lastTelegraphCueAtMs = now
        playBattleCue("telegraph_warn", pan = pan)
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

    private fun emitStatusApplied(entry: CombatLogEntry.StatusApplied, delayMs: Long, smokeGuard: Boolean = false) {
        val event = CombatFxEvent.StatusApplied(
            targetId = entry.targetId,
            statusId = entry.statusId,
            stacks = entry.stacks,
            displayLabel = if (smokeGuard) "Smoke Bomb" else CombatClarity.statusAppliedLabel(entry, statusDisplayName(entry.statusId)),
            smokeGuard = smokeGuard
        )
        if (delayMs <= 0L) combatFxEvents.tryEmit(event)
        else viewModelScope.launch {
            delay(delayMs)
            combatFxEvents.tryEmit(event)
        }
    }

    private fun initializeAtbMeters() {
        val seededEnemyTypes = mutableSetOf<String>()
        val initial = (playerCombatants + enemyCombatants).associate { combatant ->
            val isFriendly = combatant.side == CombatSide.PLAYER || combatant.side == CombatSide.ALLY
            val seed = when {
                encounterRoomId == "launch_checkpoint" && combatant.id == "zeke" -> 1.0
                encounterRoomId == "workshop_yard" && !encounterIsAmbush &&
                    com.example.starborn.domain.combat.GuestCombatants.JED_ID in guestPartyIds &&
                    combatant.id == com.example.starborn.domain.combat.GuestCombatants.JED_ID -> 0.88
                encounterRoomId == "workshop_yard" && !encounterIsAmbush &&
                    com.example.starborn.domain.combat.GuestCombatants.JED_ID in guestPartyIds &&
                    combatant.id == "nova" -> 0.68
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
            val definition = enemyDefinitions[combatant.id]
            val openingFloor = if (hasOwnTurn && definition != null && !encounterIsAmbush && !encounterIsPreemptive &&
                seededEnemyTypes.add(definition.id)) {
                if (wardenFacesCrew(definition.id)) 0.98f
                else crewEncounterTempo.openingAtbFloor(encounterRoomId, definition.id)
            } else 0f
            combatant.id to if (hasOwnTurn) maxOf(seed.toFloat() + atbBonus, openingFloor)
                .coerceAtMost(if (seed == 1.0) 1f else 0.98f) else 0f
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
        // Only the first guided break gets reading time. The crew charges normally.
        if (loaderBreakGraceSeconds > 0f && readyQueue.any { it in playerIdList }) {
            loaderBreakGraceSeconds = (loaderBreakGraceSeconds - deltaSeconds).coerceAtLeast(0f)
        }
        val holdEnemyFirstLock = if (firstShieldLockGraceSeconds > 0f) {
            if (currentState.authored.preparations.keys.any { WardenLockOn.active(currentState, it) }) {
                if (readyQueue.any { it in playerIdList }) {
                    // The first menu pauses every gauge. A slow partner with a low opening
                    // roll must be able to finish charging before desktop opens that menu.
                    if (firstShieldLockGraceSeconds == FIRST_SHIELD_LOCK_GRACE_SECONDS && isWaitingForProtectedPairReady()) {
                        for (id in listOf("nova", "zeke")) {
                            val speed = currentState.combatants.getValue(id).effectiveSpeed()
                            val floor = 1f - FIRST_SHIELD_PAIR_SECONDS * speed / ATB_SPEED_SCALE
                            meters[id] = maxOf(meters.getValue(id), floor)
                        }
                    }
                    firstShieldLockGraceSeconds = (firstShieldLockGraceSeconds - deltaSeconds).coerceAtLeast(0f)
                }
                firstShieldLockGraceSeconds > 0f
            } else {
                firstShieldLockGraceSeconds = 0f
                false
            }
        } else false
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
            if (loaderBreakGraceSeconds > 0f && id == "faulted_loader" && combatantState.breakTurns > 0) return@forEach
            if (holdEnemyFirstLock && combatantState.combatant.side == CombatSide.ENEMY) {
                return@forEach
            }
            val speed = combatantState.effectiveSpeed()
            val breakTurns = combatantState.breakTurns.coerceAtLeast(0)
            val breakSlowdown = when {
                breakTurns <= 1 -> 1f
                else -> 1.5f
            }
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
            val skipped = resolveUnableToActPlayerTurnIfNeeded(id)
            if (id == "zeke" && !skipped) {
                showZekeHint("tut_zeke_first_turn", "Zeke is ready", "Select Zeke to choose his move.")
            }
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
        // The normal ATB tick owns readiness, break recovery and skipped turns.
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
            is CombatLogEntry.WeaknessReward -> null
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
            skillById[entry.action.skillId]?.let {
                SkillEconomy.resolve(it, previous?.combatants?.get(actorId)?.momentum ?: 0, CombatPlaytestBridge.isOpMode).powerTier
            } ?: 0
        } else 0
        val secondary = when {
            (entry.action as? CombatAction.SkillUse)?.skillId in setOf("gathering_silence", "avatar_recalibration", "vent_exposure") ->
                "Recovery window — attack or heal"
            (entry.action as? CombatAction.SkillUse)?.skillId == SkillEconomy.CONSTRUCT ->
                "Party Guard · Restore up to 15 Stability"
            momentumSpent == 1 -> "Overcharge I · +25% Power"
            momentumSpent == 2 -> "Overcharge II · +50% Power · -1 CD"
            momentumSpent >= 3 -> "Max Overcharge · +80% Power · Crit on hit"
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
            secondary = "${combatantName(state, entry.targetId)} recovered ${entry.amount} HP",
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
        if (entry.reason.endsWith(" interrupted")) return null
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

    private fun interruptionBanner(entry: CombatLogEntry.TurnSkipped, previous: CombatState, state: CombatState): CombatBannerMessage {
        val windup = entry.reason.removeSuffix(" interrupted")
        val preparation = previous.authored.preparations[entry.actorId]?.takeIf { it.label == windup }
        val skillId = preparation?.skillId ?: enemyDefinitions[entry.actorId]?.authored?.windups?.entries
            ?.firstOrNull { it.value == windup }?.key
        val skill = skillId?.let(skillById::get)
        val sourceId = preparation?.sourceId ?: entry.actorId
        val brokenLock = skillId == "triple_burst" && entry.actorId.substringBefore('#') == "the_iron_warden" &&
            state.combatants[entry.actorId]?.breakTurns?.let { it > 0 } == true
        return CombatBannerMessage(
            id = UUID.randomUUID().toString(),
            primary = when {
                brokenLock -> "Stability broken"
                skill?.let(CombatElements::isHealing) == true -> "Heal Interrupted"
                else -> "Attack Interrupted"
            },
            secondary = if (brokenLock) "Triple Burst interrupted" else skill?.name ?: windup,
            accent = CombatBannerAccent.SHOCK,
            icon = CombatBannerIcon.BURST,
            importance = CombatBannerImportance.IMPORTANT,
            actorLabel = com.example.starborn.feature.combat.presentation.encounterCombatantName(state, sourceId),
            isResolution = true
        )
    }

    private fun defenseBanner(
        entries: List<CombatLogEntry>,
        state: CombatState,
        newlyBroken: List<String>
    ): CombatBannerMessage? {
        val hits = entries.filterIsInstance<CombatLogEntry.Damage>().filter { hit ->
            hit.targetId in playerIdList && (hit.guardDamagePrevented > 0 || hit.braceDamagePrevented > 0 || hit.linkDamagePrevented > 0)
        }
        val hit = hits.firstOrNull() ?: return null
        val statusLabels = entries.filterIsInstance<CombatLogEntry.StatusApplied>()
            .filter { it.targetId == hit.targetId }
            .map { statusDisplayName(it.statusId) }.distinct()
        val guardBlocked = hit.amount == 0 && hit.braceDamagePrevented == 0
        val primary = when {
            hit.braceDamagePrevented > 0 -> "Brace saved ${hit.braceDamagePrevented} HP"
            hit.guardDamagePrevented == 0 && hit.linkDamagePrevented > 0 -> "Link reduced damage by ${hit.linkDamagePrevented}"
            guardBlocked -> "Guard blocked the hit"
            else -> "Guard saved ${hit.guardDamagePrevented} HP"
        }
        val details = buildList {
            if (statusLabels.isNotEmpty()) add("Still applied: ${statusLabels.joinToString()}")
            if (hit.braceDamagePrevented > 0 && hit.guardDamagePrevented > 0) add("Guard also saved ${hit.guardDamagePrevented} HP")
            if (hit.linkDamagePrevented > 0 && (hit.guardDamagePrevented > 0 || hit.braceDamagePrevented > 0)) {
                add("Link reduced damage by ${hit.linkDamagePrevented}")
            }
            if (hit.targetId in newlyBroken) add("Stability broken")
            if (hits.size > 1) add("${hits.size} defended hits")
        }
        return CombatBannerMessage(
            id = UUID.randomUUID().toString(),
            primary = primary,
            secondary = details.joinToString(" · ").takeIf(String::isNotBlank),
            accent = CombatBannerAccent.HEAL,
            icon = CombatBannerIcon.STATUS,
            importance = CombatBannerImportance.IMPORTANT,
            actorLabel = combatantName(state, hit.targetId),
            isPlayerActor = true,
            isResolution = true
        )
    }

    private fun bannerForWeaknessReward(
        entry: CombatLogEntry.WeaknessReward,
        state: CombatState,
        entries: List<CombatLogEntry>
    ): CombatBannerMessage? {
        bannerSession = null
        if (entry.cooldownReductions.isEmpty() && entry.snackCooldownFrom == null) return null
        val affinity = if (entries.filterIsInstance<CombatLogEntry.Damage>().any {
                it.sourceId == entry.actorId && it.isWeakness
            }) "Weakness" else "Vantage"
        val shiftedCooldowns = entry.cooldownReductions.map { shift ->
            val skillName = skillById[shift.skillId]?.name ?: shift.skillId.replace('_', ' ')
            if (shift.toTurns == 0) "$skillName ready" else "$skillName cooldown −1"
        }
        val snackShift = if (entry.snackCooldownFrom != null && entry.snackCooldownTo != null) {
            if (entry.snackCooldownTo == 0) "Snack ready" else "Snack cooldown −1"
        } else {
            null
        }
        val reductions = shiftedCooldowns + listOfNotNull(snackShift)
        return CombatBannerMessage(
            id = UUID.randomUUID().toString(),
            primary = "$affinity exploited",
            secondary = if (reductions.size <= 2) reductions.joinToString(" · ") else
                "${reductions.first()} · ${reductions.size - 1} more cooldowns −1",
            accent = CombatBannerAccent.SHOCK,
            icon = CombatBannerIcon.BURST,
            tags = listOf(affinity, "Cooldown -1"),
            importance = CombatBannerImportance.IMPORTANT,
            actorLabel = combatantName(state, entry.actorId),
            isPlayerActor = entry.actorId in playerIdList,
            isResolution = true
        )
    }

    private fun promoteProtectedFollowUpReady(targetId: String, state: CombatState) {
        val actor = state.combatants[targetId] ?: return
        if (!actor.isAlive || actor.breakTurns > 0) return
        val skipped = actor.statusEffects.any { !statusRegistry.definition(it.id)?.skipReason.isNullOrBlank() }
        if (skipped || (_atbMeters.value[targetId] ?: 0f) < 0.999f) return
        val existingIdx = readyQueue.indexOf(targetId)
        if (existingIdx > 0) {
            readyQueue.removeAt(existingIdx)
            readyQueue.add(0, targetId)
        } else if (existingIdx < 0) {
            readyQueue.add(0, targetId)
        }
        updateActiveActorFromQueue(state)
    }

    private fun bannerForPassiveTriggered(entry: CombatLogEntry.PassiveTriggered, state: CombatState): CombatBannerMessage {
        val zekeHold = entry.label == WardenLockOn.HOLD
        return CombatBannerMessage(
            id = UUID.randomUUID().toString(),
            primary = if (entry.linkGranted) "Crew Combo · Link" else entry.label,
            secondary = entry.detail,
            accent = if (zekeHold) CombatBannerAccent.ZEKE else CombatBannerAccent.SHOCK,
            icon = if (zekeHold) CombatBannerIcon.SKILL else CombatBannerIcon.BURST,
            tags = if (zekeHold) emptyList() else listOf("Passive"),
            importance = CombatBannerImportance.IMPORTANT,
            actorLabel = combatantName(state, entry.actorId),
            isPlayerActor = entry.actorId in playerIdList,
            isResolution = entry.label == "Field Intel" || zekeHold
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
        if (element != null) return accentForElement(element)
        return when (statusId.trim().lowercase(Locale.getDefault())) {
            "freeze", "frozen", "ice", "brittle" -> CombatBannerAccent.FREEZE
            "short", "shock", "shocked", "static", "stun", "stagger", "staggered" -> CombatBannerAccent.SHOCK
            "burn", "burning", "meltdown" -> CombatBannerAccent.BURN
            "acid", "erosion", "corrode", "corrosion", "poison" -> CombatBannerAccent.ACID
            "regen", "regeneration", "heal", "crew_aftercare", "aftercare" -> CombatBannerAccent.HEAL
            "silence", "silenced", "jammed", "confuse", "confused", "blind", "dazzled", "weak", "discord" -> CombatBannerAccent.SOURCE
            else -> CombatBannerAccent.DEFAULT
        }
    }

    private fun accentForElement(element: String?): CombatBannerAccent {
        val normalized = element?.trim()?.lowercase(Locale.getDefault())
        return when (normalized) {
            "miss" -> CombatBannerAccent.MISS
            "heal" -> CombatBannerAccent.HEAL
            "fire", "burn" -> CombatBannerAccent.BURN
            "ice", "freeze" -> CombatBannerAccent.FREEZE
            "lightning", "shock" -> CombatBannerAccent.SHOCK
            "poison", "acid", "corrosion", "erosion" -> CombatBannerAccent.ACID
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
        // The Warden charges normally if Nova waits. Never reset a nearly full gauge.
        if (shieldOpening == ShieldOpening.BUILDING && (actorId == "nova" || actorId == WARDEN_ID)) {
            shieldOpening = ShieldOpening.FINISHED
            if (actorId == "nova" && !firstShieldLockSeen) {
                boostAtb(WARDEN_ID, RIOT_SHIELD_FOLLOW_UP - (_atbMeters.value[WARDEN_ID] ?: 0f))
            }
        }
        if (actorId in playerIdList) {
            loaderBreakGraceSeconds = 0f
            firstShieldLockGraceSeconds = 0f
        }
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
                maybePlayTelegraphCue(combatantStereoPan(enemyId))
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
            val braceSkills = enemyDefinitions[enemyId]?.authored?.braceSkills.orEmpty()
            val resolvedAction = if (skillUse != null && skillUse.targetIds.isNotEmpty() && skillUse.skillId in braceSkills) {
                val braced = autoBrace || awaitTimedWindow(
                    TimedWindowType.Defense(skillUse.targetIds), "Brace!", 1_300L
                )
                skillUse.copy(braced = braced)
            } else action
            while (backgroundPaused) delay(50)
            maybeTriggerAttackLunge(resolvedAction)
            if (resolvedAction is CombatAction.SkillUse) {
                val enemySkill = skillById[resolvedAction.skillId]
                val style = if (resolvedAction.skillId == "triple_burst") {
                    AttackLungeStyle.RANGED
                } else if (enemySkill != null) {
                    resolveSkillAnimationStyle(enemySkill)
                } else {
                    AttackLungeStyle.CAST
                }
                triggerAttackLunge(resolvedAction.actorId, style, ACTION_INTRO_PAUSE_MS)
                val capturedToken = _lungeToken.value
                viewModelScope.launch {
                    delay(ACTION_INTRO_PAUSE_MS + 400L)
                    onLungeFinished(capturedToken)
                }
            }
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
                var resolved = actionProcessor.execute(current, resolvedAction, ::victoryReward)
                executed = resolved.log.drop(current.log.size).any { it is CombatLogEntry.ActionQueued && it.actorId == enemyId }
                if (executed) {
                    if (skillUse?.skillId == "beast_frenzy_claw") {
                        resolved = resolved.copy(authored = resolved.authored.copy(rushPrey = skillUse.targetIds.singleOrNull()))
                    }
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
                if (executed && skillUse != null) {
                    val enemyType = enemyDefinitions.getValue(enemyId).id
                    val followUp = when {
                        wardenFacesCrew(enemyType) && skillUse.skillId == "iron_warden_riot_shield" -> {
                            if (shieldOpening == ShieldOpening.BEFORE_SHIELD) {
                                shieldOpening = ShieldOpening.BUILDING
                                0f
                            } else RIOT_SHIELD_FOLLOW_UP
                        }
                        wardenFacesCrew(enemyType) && skillUse.skillId == "iron_warden_overclock" -> 0.72f
                        enemyType == "the_beast" -> when (skillUse.skillId) {
                            "beast_frenzy_roar", "beast_frenzy_claw" -> .94f
                            "beast_hunt_claw", "beast_frenzy_pounce" -> .98f
                            "sector9_exposed_recovery" -> if (_state.value?.authored?.phases?.containsKey(enemyId) == true) 0f else .45f
                            else -> 0f
                        }
                        else -> crewEncounterTempo.followUpAtb(encounterRoomId, enemyType, skillUse.skillId)
                    }
                    boostAtb(enemyId, followUp)
                }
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

    private fun wardenFacesCrew(enemyType: String): Boolean = encounterRoomId == "launch_bay" &&
        enemyType == WARDEN_ID && "zeke" in playerIdList

    /** A charged action consumes a real ATB opportunity, leaving the party free to respond. */
    private fun waitAuthoredTurn(id: String, reason: String, nextAtb: Float = 0f) {
        updateState { before ->
            val ticked = tickLinkedParts(combatEngine.tickEndOfTurn(before, id), id)
            combatEngine.resolveOutcome(ticked.copy(
                log = ticked.log + CombatLogEntry.TurnSkipped(before.round, id, reason)), ::victoryReward)
                .applyOutcomeResults(before)
        }
        concludeActorTurn(id)
        if (nextAtb > 0f) boostAtb(id, nextAtb)
    }

    private fun executeAuthoredWaitOrPreparation(id: String): Boolean {
        val state = _state.value ?: return true
        if (id in state.authored.recovery) {
            updateState { current ->
                val runtime = current.authored
                val pattern = enemyDefinitions[id]?.authored
                val position = runtime.cyclePositions[id] ?: 0
                val cycle = pattern?.let { authoredCycle(id, current, it) }.orEmpty()
                val offset = nextAuthoredCycleOffset(id, current, cycle, position)
                // An interrupt already earns a recovery opportunity. Omit the
                // next scheduled cooldown, but keep the Emergency Power opener.
                val skipTitanCooldown = enemyDefinitions[id]?.id == "titan_walker_boss" &&
                    id !in runtime.phaseOpenings && cycle.isNotEmpty() &&
                    cycle[(position + offset) % cycle.size] == "foundry_titan_cooling"
                current.copy(authored = runtime.copy(
                    recovery = runtime.recovery - id,
                    cyclePositions = if (skipTitanCooldown) runtime.cyclePositions + (id to position + offset + 1)
                        else runtime.cyclePositions
                ))
            }
            waitAuthoredTurn(id, "Recovering after interruption")
            enemyTurnJob = null
            return true
        }
        return false
    }

    private fun authoredCycle(
        id: String,
        current: CombatState,
        pattern: com.example.starborn.domain.model.AuthoredEnemyPattern
    ): List<String> {
        val disarmed = pattern.disarmedCycle.isNotEmpty() && pattern.linkedActions.keys.none { skillId ->
            val part = AuthoredEncounterRules.sourceFor(id, skillId, enemyDefinitions)
            current.combatants[part]?.isAlive == true
        }
        return when {
            id in current.authored.brokenLinks -> pattern.coordination?.cycle.orEmpty()
            disarmed -> pattern.disarmedCycle
            id in current.authored.phases -> pattern.phase?.cycle.orEmpty()
            else -> pattern.cycle
        }
    }

    private fun nextAuthoredCycleOffset(id: String, current: CombatState, cycle: List<String>, position: Int): Int =
        cycle.indices.firstOrNull { step ->
            val skillId = cycle[(position + step) % cycle.size]
            val sourceId = AuthoredEncounterRules.sourceFor(id, skillId, enemyDefinitions)
            sourceId == id || current.combatants[sourceId]?.isAlive == true
        } ?: 0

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
        val cycle = authoredCycle(id, current, pattern)
        val position = current.authored.cyclePositions[id] ?: 0
        val offset = nextAuthoredCycleOffset(id, current, cycle, position)
        val desired = if (phaseOpening) openingSkill
            else cycle.getOrNull((position + offset) % cycle.size.coerceAtLeast(1))
        val rushTarget = if (desired == "beast_frenzy_pounce") current.authored.rushPrey else null
        if (desired == "beast_frenzy_pounce") {
            updateState { it.copy(authored = it.authored.copy(rushPrey = null)) }
            if (rushTarget == null || current.combatants[rushTarget]?.isAlive != true) {
                updateState { it.copy(authored = it.authored.copy(cyclePositions = it.authored.cyclePositions + (id to position + 1))) }
                waitAuthoredTurn(id, "Rush ended", .98f)
                enemyTurnJob = null
                return null
            }
        }
        val skill = desired?.let(skillById::get)
        val source = desired?.let { AuthoredEncounterRules.sourceFor(id, it, enemyDefinitions) }
        val reserveAvailable = desired != pattern.reinforcements?.skillId ||
            AuthoredEncounterRules.nextReserve(id, current, enemyDefinitions) != null
        val action = if (skill != null && source != null && reserveAvailable &&
            AuthoredEncounterRules.canPrepare(source, current, statusRegistry) && enemyAI.canEnemyUseSkill(id, skill, current)) {
            CombatAction.SkillUse(id, skill.id, rushTarget?.let(::listOf) ?: resolveSkillTargets(skill, current, id))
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
        // Only spend intel on a usable linked action, after advancing the cycle
        // and before showing a windup the player would otherwise try to interrupt.
        if (skill != null && source != null && source in current.authored.shortOnFirstUse) {
            updateState { it.copy(authored = it.authored.copy(shortOnFirstUse = it.authored.shortOnFirstUse - source)) }
            waitAuthoredTurn(id, "${skill.name} interrupted")
            enemyTurnJob = null
            return null
        }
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
        val enemyType = enemyDefinitions.getValue(id).id
        val shieldLock = wardenFacesCrew(enemyType) && use.skillId == "triple_burst" &&
            id !in current.authored.phases && current.combatants[id]?.statusEffects?.any { it.id == "shield" } == true
        if (shieldLock && !firstShieldLockSeen) {
            firstShieldLockSeen = true
            firstShieldLockGraceSeconds = FIRST_SHIELD_LOCK_GRACE_SECONDS
        }
        val casing = com.example.starborn.domain.combat.ExplorationBossIntel.CASINGS
        val hesitation = use.skillId == "beast_hunt_claw" && casing in current.authored.activeBossIntel &&
            casing !in current.authored.triggeredIntelKeys
        val preparation = EnemyPreparation(id, actualSource, use.skillId, use.targetIds,
            label, shieldLock, metallicHesitation = hesitation)
        if (use.skillId == "beast_hunt_claw" || use.skillId == "beast_frenzy_claw") {
            // Leave at least three seconds to choose Guard even on a fresh gauge.
            use.targetIds.forEach { prey ->
                val floor = .94f
                boostAtb(prey, floor - (_atbMeters.value[prey] ?: 0f))
            }
        }
        updateState { it.copy(authored = it.authored.copy(preparations = it.authored.preparations + (id to preparation))) }
        val tactile = campaignBeast && enemyType == "the_beast" && playHuntWarning(preparation)
        if (!tactile) maybePlayTelegraphCue(combatantStereoPan(id))
        combatFxEvents.tryEmit(CombatFxEvent.Telegraph(id, preparation.label, use.targetIds, tactile))
        val preparationAtb = when {
            hesitation -> .04f
            use.skillId == "beast_hunt_claw" -> .32f
            use.skillId == "beast_frenzy_claw" -> .38f
            use.skillId == "beast_frenzy_pounce" -> .79f
            shieldLock -> 0.20f
            enemyType == "titan_walker_boss" && use.skillId == "foundry_titan_salvo" -> 0.40f
            // Leave half a gauge to react to gas and the unshielded phase.
            // At 68% a gas grenade could land mid-selection and chain into another lock.
            wardenFacesCrew(enemyType) -> 0.50f
            else -> crewEncounterTempo.preparationAtb(encounterRoomId, enemyType)
        }
        waitAuthoredTurn(id, "Preparing ${preparation.label}", preparationAtb)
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

    private fun Player.toCombatant(
        equippedItems: Map<String, String>,
        equippedWeapons: Map<String, String>,
        equippedArmors: Map<String, String>,
        mealBuff: com.example.starborn.domain.session.ActiveMealBuff? = null
    ): Combatant {
        val session = sessionStore.state.value
        val loadout = session.copy(equippedItems = equippedItems, equippedWeapons = equippedWeapons, equippedArmors = equippedArmors)
        val passives = ModEquipmentRules.slots.mapNotNull { slot ->
            val weaponSlot = slot in ModEquipmentRules.weaponSlots
            val baseGear = if (weaponSlot) equippedWeapons else equippedArmors
            if (baseGear[id].isNullOrBlank()) return@mapNotNull null
            val mod = equippedItemId(id, slot, equippedItems)?.let(itemCatalog::findItem) ?: return@mapNotNull null
            if (ModEquipmentRules.slotCompatibilityError(slot, mod) != null) return@mapNotNull null
            mod.equipment?.passiveId?.let { it to mod.name }
        }.toMap()
        return Combatant(
            id = id,
            name = name,
            side = CombatSide.PLAYER,
            stats = PartyCombatStats.resolve(this, loadout, itemCatalog::findItem, skillNodesById, mealBuff),
            resistances = if (id.equals("gh0st", ignoreCase = true) &&
                com.example.starborn.domain.leveling.CrewBuildPrototype.GH0ST_SOURCE_BALANCE in session.unlockedSkills) {
                ResistanceProfile(source = 25)
            } else {
                ResistanceProfile()
            },
            skills = skills,
            weapon = resolveCombatWeapon(id, equippedItems, equippedWeapons),
            talents = com.example.starborn.domain.leveling.CrewBuildPrototype.ownedTalents(session, id) +
                if (id == "nova") earnedSkillIds(id, session).intersect(NovaWeaponUpgrades.combatPassives) else emptySet(),
            accessoryPassiveId = equippedItemId(id, "accessory", equippedItems)?.let(itemCatalog::findItem)?.equipment?.passiveId,
            accessoryName = equippedItemId(id, "accessory", equippedItems)?.let(itemCatalog::findItem)?.name,
            brokenTurns = 1,
            modPassives = passives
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
        val item = ModEquipmentRules.equippedWeapon(characterId, equippedWeapons, itemCatalog::findItem) ?: return null
        val equipment = item.equipment ?: return null
        val styleKey = equipment.attackStyle?.trim()?.lowercase(Locale.getDefault())
        val effects = ModEquipmentRules.weaponEffects(item, characterId, equippedItems, itemCatalog::findItem)
        val element = effects.element?.id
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
            statusOnHit = effects.status?.id,
            statusChance = effects.status?.chance ?: 0.0,
            passiveId = equipment.passiveId
        )
    }

    private fun equippedItemId(characterId: String, slotId: String, equippedItems: Map<String, String>): String? =
        PartyCombatStats.equippedItemId(equippedItems, characterId, slotId)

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
            val dropsToProcess = if (encounterIsRespawned) {
                slot.overrideDrops?.takeIf { it.isNotEmpty() } ?: enemy.drops
            } else {
                val baseDrops = slot.overrideDrops ?: enemy.drops
                if (slot.extraDrops.isEmpty()) baseDrops else baseDrops + slot.extraDrops
            }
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
        val snapshot = sessionStore.state.value
        val coreParty = playerParty.filterNot { it.id in guestPartyIds }
        val partyAverageLevel = if (coreParty.isNotEmpty()) {
            coreParty.map { snapshot.partyMemberLevels[it.id] ?: it.level }.average().roundToInt()
        } else {
            snapshot.playerLevel
        }
        val finalXp = com.example.starborn.domain.movement.EnemyRespawnRules.scaleRespawnXp(
            baseXp = xpTotal,
            worldId = snapshot.worldId,
            partyAverageLevel = partyAverageLevel,
            isRespawned = encounterIsRespawned
        )
        val drops = dropAccumulator.entries.map { (id, qty) -> LootDrop(id, qty) }
        return CombatReward(
            xp = finalXp,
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
            playerParty.filterNot { it.id in guestPartyIds }.forEach { member ->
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
        val isSimulation = encounterRoomId == CombatRetreatRules.SIMULATION_DECK_ROOM_ID
        if (isSimulation) {
            if (previous.outcome == null && resolved.outcome != null) {
                preSimulationInventory?.let { inventoryService.restore(it) }
            }
            return resolved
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
            if (previous.outcome == null) {
                // Persist consumed supplies on retreat/defeat so inventory stays synced with session saves.
                sessionStore.setInventory(inventoryService.snapshot())
                if (resolved.outcome is CombatOutcome.Retreat) {
                    sessionStore.decrementMealBuffEncounter()
                }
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
            if (actor.combatant.side == CombatSide.ENEMY && actor.isAlive && shutsDown) actor.knockedOut() else actor
        }
        return combatEngine.resolveOutcome(copy(combatants = survivors), ::victoryReward)
    }

    private fun persistPartyVitals(state: CombatState) {
        if (playerParty.isEmpty()) return
        val snapshot = buildMap {
            playerParty.filterNot { it.id in guestPartyIds }.forEach { member ->
                state.combatants[member.id]?.let { combatantState ->
                    val allowZeroHp = "ascended_vale" in encounterEnemyIdList && state.outcome is CombatOutcome.Victory
                    put(member.id, combatantState.hp.coerceAtLeast(if (allowZeroHp) 0 else 1))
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
            unlocks += SkillUnlockSummary(id = skillId, name = NovaWeaponUpgrades.unlockName(skillId, skillName))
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
            setSelection(emptySet())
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
            alive.size > 1 -> setOf(alive.first())
            else -> emptySet()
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
        if (deferred?.complete(true) == true) {
            playBattleCue("brace_parry")
        }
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
        playBattleCue("brace_prompt")
        return try {
            withTimeoutOrNull(durationMs) { deferred.await() } ?: false
        } finally {
            synchronized(timedPromptLock) {
                if (timedPromptDeferred === deferred) {
                    timedPromptDeferred = null
                    _timedPrompt.value = null
                }
            }
        }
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
        if (currentCombatMuffleAmount > 0.005f) {
            currentCombatMuffleAmount = 0f
            emitAudio(listOf(AudioCommand.SetMuffle(AudioCueType.MUSIC, amount = 0f, fadeMs = 120L)))
        }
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
                if (next == CombatTutorialStep.SELECT_NOVA_SKILL || next == CombatTutorialStep.SELECT_NOVA_ATTACK) {
                    primeTutorialTurn(COMBAT_TUTORIAL_PLAYER_ID)
                }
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
            restartFromBeginning = !audioRouter.carriesWardenMusic(encounterRoomId, encounterEnemyIdList)
        )
        emitAudio(commands)
    }

    fun playUiClick() {
        playUiCue("click")
    }

    fun playLevelUpCue() {
        playBattleCue("level_up")
    }

    fun setPauseMuffle(paused: Boolean) {
        if (combatPauseMuffled == paused) return
        combatPauseMuffled = paused
        syncCombatMuffle(_state.value)
    }

    private fun syncCombatMuffle(state: CombatState? = _state.value) {
        val target = when {
            state?.outcome != null -> 0f
            combatPauseMuffled -> COMBAT_PAUSE_MUFFLE_AMOUNT
            isPartyInLowHpDanger(state) -> COMBAT_LOW_HP_MUFFLE_AMOUNT
            else -> 0f
        }
        if (kotlin.math.abs(target - currentCombatMuffleAmount) < 0.01f) return
        currentCombatMuffleAmount = target
        val fadeMs = if (combatPauseMuffled || target == 0f) 140L else 320L
        emitAudio(listOf(AudioCommand.SetMuffle(AudioCueType.MUSIC, amount = target, fadeMs = fadeMs)))
    }

    private fun isPartyInLowHpDanger(state: CombatState?): Boolean {
        if (state == null || state.outcome != null) return false
        val livingAllies = playerIdList.mapNotNull { state.combatants[it] }.filter { it.isAlive }
        if (livingAllies.isEmpty()) return false
        return livingAllies.all { ally ->
            val maxHp = ally.combatant.stats.maxHp.coerceAtLeast(1)
            ally.hp.toFloat() / maxHp.toFloat() <= LOW_HP_MUFFLE_THRESHOLD
        }
    }

    fun playDefeatMusic() {
        val commands = audioRouter.commandsForLayerOverride(
            layer = AudioCueType.MUSIC,
            cueId = "music_game_over",
            fadeMs = 240L,
            loop = false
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

    // One Bridge pulse for a real reduction, even when the same attack hits both partners.
    private fun playLinkProtectionCue() {
        emitAudio(listOf(
            World2Cues.sound("sfx_skill_heal", .54f, SoundPulse.LINK, AudioCueType.BATTLE),
            World2Cues.sound("wpn_orion_bowl_resonance", .36f, type = AudioCueType.BATTLE)
        ))
        viewModelScope.launch {
            delay(430)
            emitAudio(listOf(AudioCommand.Stop(AudioCueType.BATTLE, "wpn_orion_bowl_resonance", 50)))
        }
    }

    private fun playCombatActionSound(action: CombatAction, state: CombatState? = _state.value) {
        if (action is CombatAction.SkillUse) {
            if (campaignBeast && action.skillId == "beast_frenzy_roar") return
        }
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
                if (action.skillId == "triple_burst") "enemy_attack_gunshot"
                else {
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
            is CombatAction.Defend -> if (NovaWeaponUpgrades.hasSmokeGuard(state?.combatants?.get(action.actorId))) {
                com.example.starborn.domain.combat.CombatAbilityAudioResolver.resolveSkillCue(
                    action.actorId, NovaWeaponUpgrades.SMOKE, skillById[NovaWeaponUpgrades.SMOKE], null
                )
            } else com.example.starborn.domain.combat.CombatAbilityAudioResolver.resolveDefendCue()
            is CombatAction.Flee -> null
        }
        if (cue != null) {
            val actorId = action.actorId
            val pan = combatantStereoPan(actorId, state)
            if (action is CombatAction.SkillUse && action.skillId == "triple_burst") {
                val weakened = state?.combatants?.get(actorId)?.statusEffects?.any { it.id == "weak" } == true
                viewModelScope.launch {
                    delay(ACTION_INTRO_PAUSE_MS - 40L)
                    repeat(3) { burstIdx ->
                        if (burstIdx > 0) delay(105L)
                        val cmds = audioRouter.commandsForBattle(cue, pan = pan).map { cmd ->
                            if (cmd is AudioCommand.Play && cmd.type == AudioCueType.BATTLE) {
                                cmd.copy(
                                    gain = (cmd.gain * if (weakened) 0.68f else 1f).coerceIn(0f, 1f),
                                    pitch = (if (weakened) 0.86f else 0.98f) + burstIdx * 0.03f
                                )
                            } else cmd
                        }
                        emitAudio(cmds)
                    }
                }
                return
            }
            val syncWithSkillContact = action is CombatAction.SkillUse && cue in CONTACT_SYNCED_SKILL_CUES
            if (syncWithSkillContact) {
                viewModelScope.launch {
                    delay(ACTION_INTRO_PAUSE_MS - 55L)
                    playBattleCue(cue, pan = pan)
                }
            } else {
                playBattleCue(cue, pan = pan)
            }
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
                CombatOutcome.Retreat -> if (encounterRoomId == CombatRetreatRules.SIMULATION_DECK_ROOM_ID) {
                    "Simulation ended."
                } else {
                    "Retreat successful."
                }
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
                    combatantState.knockedOut().copy(stability = 0)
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
        private const val LOADER_BREAK_GRACE_SECONDS = 3.2f
        private const val WARDEN_ID = "the_iron_warden"
        private const val RIOT_SHIELD_FOLLOW_UP = .88f
        private const val FIRST_SHIELD_LOCK_GRACE_SECONDS = 3.2f
        private const val FIRST_SHIELD_PAIR_SECONDS = 3.0f
        private val CONTACT_SYNCED_SKILL_CUES = setOf(
            "wpn_zeke_body_impact",
            "skill_shockwave_slam",
            "enemy_attack_slam",
            "enemy_attack_bite",
            "enemy_attack_slash",
            "robot_stomp"
        )
        private const val ATTACK_ANIMATION_PAUSE_MS = 500L
        private const val ACTION_INTRO_PAUSE_MS = 360L
        private const val MENU_DISMISS_ENEMY_GRACE_MS = 260L
        private const val EROSION_WARNING_AUDIO_COOLDOWN_MS = 8_000L
        private const val IMPACT_AUDIO_COOLDOWN_MS = 40L
        private const val AOE_IMPACT_STAGGER_MS = 55L
        private const val MAX_AOE_IMPACT_STAGGER_MS = 220L
        const val MAX_IMPACT_DELAY_MS = ACTION_INTRO_PAUSE_MS + MAX_AOE_IMPACT_STAGGER_MS
        private const val COMBAT_PAUSE_MUFFLE_AMOUNT = 0.72f
        private const val COMBAT_LOW_HP_MUFFLE_AMOUNT = 0.36f
        private const val LOW_HP_MUFFLE_THRESHOLD = 0.25f
        private const val ENEMY_ACTION_MEMORY = 3
        private const val ENEMY_BASIC_ACTION_MARKER = "__basic_attack__"
        private const val ENEMY_DEFEND_ACTION_MARKER = "__defend__"

        private const val TIMED_GUARD_WINDOW_MS = 700L
        private const val TIMED_GUARD_DEF_BONUS = 10
        private const val ZEKE_SUPPORT_ATB_BONUS = 0.25f
        private const val SNACK_COOLDOWN_TURNS = 3

        private val BLOCKING_STATUS_IDS = setOf("invulnerable", "shield", "guard", "braced", "ring_guard")
        private val ELEMENT_TAGS = setOf("burn", "freeze", "shock", "acid", "source", "physical")
        private val HIGH_IMPACT_STATUS_IDS = setOf(
            "stun",
            "blind",
            "silence",
            "meltdown",
            "erosion",
            "short",
            "overdrive"
        )
        private val EROSION_AUDIO_STATUS_IDS = setOf("erosion", "meltdown")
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
