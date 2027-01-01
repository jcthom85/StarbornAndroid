package com.example.starborn.feature.exploration.viewmodel

import com.example.starborn.data.local.Theme
import com.example.starborn.data.local.ThemeStyle
import com.example.starborn.domain.model.Hub
import com.example.starborn.domain.model.Equipment
import com.example.starborn.domain.model.ItemEffect
import com.example.starborn.domain.model.Room
import com.example.starborn.domain.model.RoomAction
import com.example.starborn.domain.model.World
import com.example.starborn.domain.prompt.UIPrompt
import com.example.starborn.domain.milestone.MilestoneEvent
import com.example.starborn.domain.quest.QuestLogEntryType
import com.example.starborn.domain.tutorial.TutorialRuntimeState
import com.example.starborn.domain.movement.EnemyAggressionState

data class ExplorationUiState(
    val isLoading: Boolean = true,
    val currentWorld: World? = null,
    val currentHub: Hub? = null,
    val currentRoom: Room? = null,
    val roomTransition: RoomTransitionUi? = null,
    val areaEntry: AreaEntryUi? = null,
    val availableConnections: Map<String, String?> = emptyMap(),
    val npcs: List<String> = emptyList(),
    val npcPresenceNames: Map<String, String> = emptyMap(),
    val npcPortraitPaths: Map<String, String> = emptyMap(),
    val npcTradeKeys: Set<String> = emptySet(),
    val actions: List<RoomAction> = emptyList(),
    val roomActionsVisible: Boolean = false,
    val roomObjectOffer: com.example.starborn.feature.exploration.presentation.RoomObjectOffer? = null,
    val actionHints: Map<String, ActionHintUi> = emptyMap(),
    val enemies: List<String> = emptyList(),
    val enemyTiers: Map<String, String> = emptyMap(),
    val enemyIcons: Map<String, EnemyIconUi> = emptyMap(),
    val blockedDirections: Set<String> = emptySet(),
    val directionIndicators: Map<String, DirectionIndicatorUi> = emptyMap(),
    val roomState: Map<String, Boolean> = emptyMap(),
    val groundItems: Map<String, Int> = emptyMap(),
    val activeDialogue: DialogueUi? = null,
    val dialogueChoices: List<DialogueChoiceUi> = emptyList(),
    val activeMeal: com.example.starborn.domain.session.ActiveMealBuff? = null,
    val statusMessage: String? = null,
    val gladeBallPlayToken: Int = 0,
    val gladeBallAnimating: Boolean = false,
    val menuFeedback: String? = null,
    val blockedPrompt: BlockedPrompt? = null,
    val activeQuests: Set<String> = emptySet(),
    val completedQuests: Set<String> = emptySet(),
    val failedQuests: Set<String> = emptySet(),
    val trackedQuestId: String? = null,
    val fishingJournal: List<com.example.starborn.domain.fishing.FishingJournalEntry> = emptyList(),
    val questLogEntries: List<QuestLogEntryUi> = emptyList(),
    val questLogActive: List<QuestSummaryUi> = emptyList(),
    val questLogCompleted: List<QuestSummaryUi> = emptyList(),
    val questDetail: QuestDetailUi? = null,
    val completedMilestones: Set<String> = emptySet(),
    val completedEvents: Set<String> = emptySet(),
    val milestoneBands: List<MilestoneBandUi> = emptyList(),
    val narrationPrompt: NarrationPrompt? = null,
    val partyStatus: PartyStatusUi = PartyStatusUi(),
    val progressionSummary: ProgressionSummaryUi = ProgressionSummaryUi(),
    val levelUpPrompt: LevelUpPrompt? = null,
    val cinematic: CinematicUiState? = null,
    val minimap: MinimapUiState? = null,
    val fullMap: FullMapUiState? = null,
    val theme: Theme? = null,
    val themeStyle: ThemeStyle? = null,
    val mineGeneratorOnline: Boolean = false,
    val darkCapableRooms: Set<String> = emptySet(),
    val generatorLitRooms: Set<String> = emptySet(),
    val canReturnToHub: Boolean = false,
    val isMapLegendVisible: Boolean = false,
    val isQuestLogVisible: Boolean = false,
    val shopGreeting: ShopGreetingUi? = null,
    val pendingShopId: String? = null,
    val prompt: UIPrompt? = null,
    val milestoneHistory: List<MilestoneEvent> = emptyList(),
    val isMilestoneGalleryVisible: Boolean = false,
    val isCatchLogVisible: Boolean = false,
    val isAstraRecreationVisible: Boolean = false,
    val astraArcades: List<com.example.starborn.feature.exploration.presentation.AstraArcadeDefinition> = emptyList(),
    val astraArcadeEntries: List<com.example.starborn.feature.exploration.presentation.AstraArcadeStatusUi> = emptyList(),
    val astraArcadeTokens: Int = 0,
    val astraPrizesAvailable: Boolean = true,
    val astraFacility: com.example.starborn.feature.exploration.presentation.AstraFacilityUi? = null,
    val isMenuOverlayVisible: Boolean = false,
    val menuTab: MenuTab = MenuTab.INVENTORY,
    val togglePrompt: TogglePromptUi? = null,
    val tuningPuzzle: TuningPuzzleUi? = null,
    val isSimulationDeckVisible: Boolean = false,
    val availableSimulations: List<com.example.starborn.feature.exploration.presentation.SimulationProgramDefinition> = emptyList(),
    val isTapeDeckVisible: Boolean = false,
    val isAstraNavConsoleVisible: Boolean = false,
    val showBurgQuestAstraExitDialog: Boolean = false,
    val isBurgQuestSession: Boolean = false,
    val astraDockedTitle: String = "",
    val astraDockedWorldId: String? = null,
    val astraBerthRoomId: String? = null,
    val astraTransitTitle: String? = null,
    val astraArrivalTitle: String? = null,
    val astraRouteHint: String = "",
    val astraDestinations: List<com.example.starborn.domain.session.AstraDestination> = emptyList(),
    val playingTapeId: String? = null,
    val isTapePaused: Boolean = false,
    val tapePlaybackMode: com.example.starborn.feature.exploration.presentation.GreatFrontierPlaybackMode =
        com.example.starborn.feature.exploration.presentation.GreatFrontierPlaybackMode.SINGLE,
    val screenedTapeIds: Set<String> = emptySet(),
    val isGreatFrontierComplete: Boolean = false,
    val settings: SettingsUiState = SettingsUiState(),
    val inventoryPreview: List<InventoryPreviewItemUi> = emptyList(),
    val equippedItems: Map<String, String> = emptyMap(),
    val equippedWeapons: Map<String, String> = emptyMap(),
    val equippedArmors: Map<String, String> = emptyMap(),
    val skillTreeOverlay: SkillTreeOverlayUi? = null,
    val partyMemberDetails: PartyMemberDetailsUi? = null,
    val eventAnnouncement: EventAnnouncementUi? = null,
    val enemyAggression: EnemyAggressionState? = null,
    val enemyMovementNotice: String? = null,
    val nearbyThreatDirection: String? = null,
    val forceBlackScreen: Boolean = false,
    val fadeOverlay: FadeOverlayCommand? = null,
    val tutorialState: TutorialRuntimeState = TutorialRuntimeState(),
    val isTinkeringTutorialActive: Boolean = false,
    val isGearTutorialActive: Boolean = false,
    val visualEnemyParties: List<VisualEnemyParty> = emptyList()
)

data class RoomTransitionUi(
    val id: Long,
    val fromRoomId: String,
    val toRoomId: String,
    val direction: String,
    val fromBackgroundImage: String?,
    val fromIsDark: Boolean = false,
    val scriptedStyle: ScriptedTravelStyle? = null,
    val destinationTitle: String? = null
)

enum class ScriptedTravelStyle(val durationMs: Int, val departureCue: String, val arrivalCue: String? = null) {
    PASSAGE(580, "ui_room_move"),
    LIFT(1150, "sfx_w3_elevator_rise", "sfx_door_airlock_open"),
    ASTRA_BOARDING(1700, "sfx_w2_astra_launch", "sfx_door_airlock_open"),
    AIRLOCK(950, "sfx_door_airlock_close", "sfx_door_airlock_open"),
    FOUNDRY(1300, "sfx_door_airlock_open"),
    LAUNCH(2200, "sfx_w2_astra_launch"),
    SOURCE(1050, "sfx_w2_chime_gate"),
    MEMORY_LIFT(2300, "sfx_w3_elevator_rise", "sfx_door_airlock_open"),
    SINGULARITY(2900, "sfx_w2_chime_gate");

    companion object {
        fun fromAsset(value: String): ScriptedTravelStyle? = entries.firstOrNull { it.name.equals(value, true) }
    }
}

data class EnemyIconUi(
    val spritePath: String,
    val composite: EnemyCompositeIconUi? = null,
    val displayName: String? = null
)

data class EnemyCompositeIconUi(
    val groupOffsetX: Float,
    val groupOffsetY: Float,
    val parts: List<EnemyCompositePartUi>
)

data class EnemyCompositePartUi(
    val spritePath: String,
    val offsetX: Float,
    val offsetY: Float,
    val widthScale: Float,
    val heightScale: Float,
    val z: Float
)

data class FadeOverlayCommand(
    val id: Long,
    val fromAlpha: Float,
    val toAlpha: Float,
    val durationMillis: Int
)

data class NarrationPrompt(
    val message: String,
    val tapToDismiss: Boolean
)

data class DialogueChoiceUi(
    val id: String,
    val label: String,
    val isExit: Boolean = false,
    val isVisited: Boolean = false,
    val isFavorOrReward: Boolean = false
)

data class LevelUpPrompt(
    val characterName: String,
    val characterId: String,
    val newLevel: Int,
    val levelsGained: Int,
    val unlockedSkills: List<SkillUnlockUi>,
    val portraitPath: String?,
    val statChanges: List<StatChangeUi>
)

data class QuestSummaryUi(
    val id: String,
    val title: String,
    val summary: String,
    val stageTitle: String?,
    val stageDescription: String?,
    val objectives: List<String>,
    val completed: Boolean,
    val stageIndex: Int,
    val totalStages: Int,
    val currentObjective: String? = null,
    val objectiveItems: List<QuestObjectiveUi> = emptyList()
) {
    // Wake Up Call spans several locations within one stage. Keep the stage
    // heading in the history, and lead the active card with the current task.
    val openingObjective: String?
        get() = currentObjective?.takeIf { id == "w1_mq01" && !completed && it.isNotBlank() }

    val cardHeading: String? get() = openingObjective ?: stageTitle
    val cardDescription: String? get() = if (openingObjective != null) null else stageDescription ?: summary
    val cardItems: List<QuestObjectiveUi>
        get() {
            val items = objectiveItems.ifEmpty {
                objectives.mapIndexed { index, text -> QuestObjectiveUi("obj_$index", text, completed) }
            }
            val heading = openingObjective ?: return items
            return items.filterNot { it.completed || it.text == heading }
        }
}

data class QuestDetailUi(
    val id: String,
    val title: String,
    val summary: String,
    val description: String?,
    val stageTitle: String?,
    val stageDescription: String?,
    val objectives: List<QuestObjectiveUi>,
    val rewards: List<String>,
    val stageIndex: Int,
    val totalStages: Int,
    val tracked: Boolean,
    val stages: List<QuestStageDetailUi> = emptyList(),
    val completed: Boolean = false
)

data class QuestObjectiveUi(
    val id: String,
    val text: String,
    val completed: Boolean
)

data class QuestStageDetailUi(
    val id: String,
    val title: String,
    val description: String?,
    val objectives: List<QuestObjectiveUi>,
    val stageIndex: Int,
    val current: Boolean,
    val completed: Boolean
)

data class QuestLogEntryUi(
    val questId: String,
    val message: String,
    val stageId: String?,
    val stageTitle: String?,
    val timestamp: Long,
    val type: QuestLogEntryType,
    val questTitle: String?
)

data class EventAnnouncementUi(
    val id: Long,
    val title: String?,
    val message: String,
    val accentColor: Long,
    val eyebrow: String? = null,
    val items: List<String> = emptyList(),
    val portraitPath: String? = null,
    val badge: String? = null
)

data class InventoryPreviewItemUi(
    val id: String,
    val name: String,
    val quantity: Int,
    val type: String,
    val description: String? = null,
    val effect: ItemEffect? = null,
    val equipment: Equipment? = null,
    val combatOnly: Boolean = false,
    val isPreparedMeal: Boolean = false
)

data class CinematicUiState(
    val sceneId: String,
    val title: String?,
    val backdrop: com.example.starborn.domain.cinematic.CinematicBackdrop,
    val presentation: com.example.starborn.domain.cinematic.CinematicPresentation = com.example.starborn.domain.cinematic.CinematicPresentation.CARD,
    val ambientCue: String? = null,
    val skippable: Boolean = false,
    val fadeOnExit: Boolean = false,
    val preloadImages: List<String> = emptyList(),
    val stepIndex: Int,
    val stepCount: Int,
    val step: CinematicStepUi
)

data class CinematicStepUi(
    val type: com.example.starborn.domain.cinematic.CinematicStepType,
    val speaker: String?,
    val text: String,
    val portrait: String? = null,
    val durationSeconds: Double? = null,
    val imagePath: String? = null,
    val cameraMotion: com.example.starborn.domain.cinematic.CinematicCameraMotion = com.example.starborn.domain.cinematic.CinematicCameraMotion.NONE,
    val cameraStartScale: Double? = null,
    val cameraEndScale: Double? = null,
    val cameraStartX: Double? = null,
    val cameraEndX: Double? = null,
    val cameraStartY: Double? = null,
    val cameraEndY: Double? = null,
    val transition: com.example.starborn.domain.cinematic.CinematicTransition = com.example.starborn.domain.cinematic.CinematicTransition.FADE,
    val audioCue: String? = null,
    val voiceCue: String? = null,
    val musicCue: String? = null,
    val fadeOutSeconds: Double? = null,
    val captionStyle: com.example.starborn.domain.cinematic.CinematicCaptionStyle = com.example.starborn.domain.cinematic.CinematicCaptionStyle.NARRATION,
    val advanceMode: com.example.starborn.domain.cinematic.CinematicAdvanceMode = com.example.starborn.domain.cinematic.CinematicAdvanceMode.DEFAULT,
    val vfx: List<String> = emptyList(),
    val interaction: com.example.starborn.domain.cinematic.CinematicInteraction? = null,
    val musicGain: Float? = null
) {
    // An authored step gain already owns the mix through press, cancellation and advance.
    val useHoldRamp: Boolean get() = interaction?.duckMusicOnHold == true && musicGain == null

    fun resolvedAdvanceMode(): com.example.starborn.domain.cinematic.CinematicAdvanceMode = when {
        interaction != null -> com.example.starborn.domain.cinematic.CinematicAdvanceMode.INTERACT
        advanceMode != com.example.starborn.domain.cinematic.CinematicAdvanceMode.DEFAULT -> advanceMode
        else -> com.example.starborn.domain.cinematic.CinematicAdvanceMode.AUTO
    }
}

enum class DialogueSceneMode {
    ROUTINE,
    STORY_SINGLE,
    INTIMATE_DUAL
}

data class DialogueUi(
    val line: com.example.starborn.domain.model.DialogueLine,
    val portrait: String?,
    val voiceCue: String?,
    val displaySpeaker: String? = null,
    val canDismiss: Boolean = false,
    val isTopicHub: Boolean = false,
    val isPuzzleChoice: Boolean = false,
    val choiceHeading: String? = null,
    val skipTypewriter: Boolean = false,
    val remainingBridgePieces: Set<String>? = null,
    val sceneMode: DialogueSceneMode = DialogueSceneMode.ROUTINE,
    val speakerOnRight: Boolean = false,
    val counterpartSpeaker: String? = null,
    val counterpartPortrait: String? = null,
    val counterpartOnRight: Boolean = false,
    val isRadioTransmission: Boolean = false
)

data class MinimapUiState(
    val cells: List<MinimapCellUi>
)

data class FullMapUiState(
    val cells: List<MinimapCellUi>
)

data class MinimapCellUi(
    val roomId: String,
    val offsetX: Int,
    val offsetY: Int,
    val gridX: Int,
    val gridY: Int,
    val visited: Boolean,
    val discovered: Boolean,
    val isCurrent: Boolean,
    val hasEnemies: Boolean,
    val blockedDirections: Set<String>,
    val connections: Map<String, String>,
    val pathHints: Set<String> = emptySet(),
    val services: Set<MinimapService> = emptySet(),
    val isDark: Boolean = false,
    val isPreview: Boolean = false,
    val nodeExits: List<MapNodeExitUi> = emptyList(),
    val title: String = roomId,
    val hubExit: MapHubExitUi? = null,
    // Relative target positions for paths continuing outside the minimap's dot viewport.
    val continuationOffsets: Map<String, Pair<Int, Int>> = emptyMap(),
    val hasNearbyPatrol: Boolean = false,
    val isPatrolRoute: Boolean = false,
    val isObjectiveTarget: Boolean = false
)

data class MapHubExitUi(val destinationTitle: String, val blocked: Boolean = false)

data class MapNodeExitUi(
    val direction: String,
    val destinationNodeId: String,
    val destinationTitle: String,
    val blocked: Boolean = false
)

enum class MinimapService {
    SHOP,
    COOKING,
    REST,
    TINKERING,
    EXIT
}

data class MilestoneBandUi(
    val milestoneId: String,
    val message: String
)

data class BlockedPrompt(
    val direction: String,
    val message: String,
    val sceneId: String? = null,
    val requiresItemLabel: String? = null
)

data class DirectionIndicatorUi(
    val direction: String,
    val status: DirectionIndicatorStatus,
    val destinationTitle: String? = null
)

enum class DirectionIndicatorStatus {
    UNEXPLORED,
    EXPLORED,
    LOCKED,
    ENEMY,
    NEARBY_THREAT
}


data class ActionHintUi(
    val locked: Boolean,
    val message: String?
)

data class TogglePromptUi(
    val title: String,
    val message: String,
    val isOn: Boolean,
    val enableLabel: String,
    val disableLabel: String,
    val eventOn: String?,
    val eventOff: String?,
    val stateKey: String,
    val roomId: String?,
    val onMessage: String?,
    val offMessage: String?
)

data class TuningPuzzleUi(
    val id: String,
    val title: String,
    val prompt: String,
    val sliders: List<TuningSliderUi>,
    val failureHint: String,
    val successMessage: String?,
    val feedback: String? = null,
    val presentation: String = "sliders"
)

data class TuningSliderUi(
    val id: String,
    val label: String,
    val min: Float,
    val max: Float,
    val value: Float,
    val target: Float,
    val tolerance: Float,
    val unit: String?
)

data class SettingsUiState(
    val musicVolume: Float = 1f,
    val sfxVolume: Float = 1f,
    val voiceVolume: Float = 1f,
    val vignetteEnabled: Boolean = true,
    val tutorialsEnabled: Boolean = true,
    val highContrastMode: Boolean = false,
    val largeTouchTargets: Boolean = false,
    val oneHandedTargeting: Boolean = false,
    val disableScreenshake: Boolean = false,
    val disableFlashes: Boolean = false,
    val disableHaptics: Boolean = false,
    val modernFieldMenu: Boolean = true
)

data class PartyStatusUi(
    val members: List<PartyMemberStatusUi> = emptyList()
)

data class PartyMemberStatusUi(
    val id: String,
    val name: String,
    val level: Int,
    val xpProgress: Float,
    val xpLabel: String,
    val hpLabel: String?,
    val hpProgress: Float? = null,
    val portraitPath: String?,
    val unlockedSkills: List<String>,
    val availableAp: Int = 0
)

data class PartyMemberDetailsUi(
    val id: String,
    val name: String,
    val level: Int,
    val xpLabel: String,
    val hpLabel: String?,
    val portraitPath: String?,
    val primaryStats: List<CharacterStatValueUi>,
    val combatStats: List<CharacterStatValueUi>,
    val unlockedSkills: List<String>,
    val hpProgress: Float? = null,
    val xpProgress: Float = 0f,
    val attackUpgrades: Map<String, String> = emptyMap(),
    val skillMinimums: Map<String, String> = emptyMap()
) {
    fun skillLabel(name: String): String = skillMinimums[name]?.let { "$name · $it" } ?: name
}

data class CharacterStatValueUi(
    val label: String,
    val value: String
)

data class ProgressionSummaryUi(
    val playerLevel: Int = 1,
    val xpLabel: String = "0 XP",
    val xpProgress: Float = 0f,
    val xpToNextLabel: String? = null,
    val actionPointLabel: String = "0 AP",
    val creditsLabel: String = "0 credits",
    val hpLabel: String? = null
)

data class SkillUnlockUi(
    val id: String,
    val name: String,
    val description: String?
)

data class StatChangeUi(
    val label: String,
    val value: String
)

data class SkillTreeOverlayUi(
    val characterId: String,
    val characterName: String,
    val portraitPath: String?,
    val availableAp: Int,
    val apInvested: Int,
    val branches: List<SkillTreeBranchUi>,
    val tutorialGuide: String? = null,
    val respecRefund: Int = 0
)

data class SkillTreeBranchUi(
    val id: String,
    val title: String,
    val nodes: List<SkillTreeNodeUi>
)

enum class SkillNodeCategory {
    STAT,
    PERK,
    KEYSTONE
}

data class ActiveCombatSkillSummary(
    val id: String,
    val name: String,
    val description: String,
    val basePower: Int,
    val cooldown: Int,
    val scaling: String?,
    val combatTags: List<String> = emptyList(),
    val statusApplications: List<String> = emptyList(),
    val targeting: String? = null
)

data class SkillTreeNodeUi(
    val id: String,
    val name: String,
    val costAp: Int,
    val row: Int,
    val column: Int,
    val status: com.example.starborn.feature.exploration.skilltree.SkillNodeStatus,
    val description: String?,
    val requirements: List<SkillTreeRequirementUi>,
    val category: SkillNodeCategory = SkillNodeCategory.STAT,
    val activeCombatSkill: ActiveCombatSkillSummary? = null
)

data class SkillTreeRequirementUi(
    val id: String,
    val label: String
)

data class ShopGreetingUi(
    val shopId: String,
    val shopName: String,
    val portraitPath: String?,
    val lines: List<ShopDialogueLineUi>,
    val choices: List<ShopDialogueChoiceUi>
)

data class ShopDialogueLineUi(
    val id: String,
    val speaker: String?,
    val text: String,
    val voiceCue: String?
)

data class ShopDialogueChoiceUi(
    val id: String,
    val label: String,
    val action: ShopDialogueAction,
    val enabled: Boolean = true
)

enum class ShopDialogueAction {
    ENTER_SHOP,
    SMALLTALK,
    LEAVE
}

enum class MenuTab {
    INVENTORY,
    FIELD_KIT,
    JOURNAL,
    MAP,
    STATS,
    SETTINGS;

    fun label(): String = when (this) {
        INVENTORY -> "Inventory"
        FIELD_KIT -> "Tinker"
        JOURNAL -> "Journal"
        MAP -> "Map"
        STATS -> "Stats"
        SETTINGS -> "Settings"
    }
}

data class VisualEnemyParty(
    val id: String,
    val enemies: List<String>,
    val enteringFrom: String? = null,
    val leavingTo: String? = null,
    val isAggressive: Boolean = false
)

data class AreaEntryUi(
    val id: Long,
    val title: String,
    val region: String? = null,
    val text: String? = null,
    val firstVisit: Boolean = false
)
