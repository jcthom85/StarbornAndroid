package com.example.starborn.feature.exploration

import com.example.starborn.navigation.CombatResultPayload
import com.example.starborn.domain.movement.EnemyMovementParty
import com.example.starborn.data.assets.WorldAssetDataSource
import com.example.starborn.data.repository.MilestoneRepository
import com.example.starborn.data.repository.QuestRepository
import com.example.starborn.data.repository.ShopRepository
import com.example.starborn.data.repository.ThemeRepository
import com.example.starborn.core.DispatcherProvider
import com.example.starborn.domain.audio.AudioBindings
import com.example.starborn.domain.audio.AudioRouter
import com.example.starborn.domain.audio.VoiceoverController
import com.example.starborn.domain.cinematic.CinematicCoordinator
import com.example.starborn.domain.cinematic.CinematicService
import com.example.starborn.domain.crafting.CraftingService
import com.example.starborn.domain.dialogue.DialogueService
import com.example.starborn.domain.fishing.FishingService
import com.example.starborn.domain.inventory.InventoryEntry
import com.example.starborn.domain.inventory.InventoryService
import com.example.starborn.domain.leveling.LevelUpSummary
import com.example.starborn.domain.leveling.LevelingManager
import com.example.starborn.domain.model.Player
import com.example.starborn.domain.model.Skill
import com.example.starborn.domain.model.BlockedDirection
import com.example.starborn.domain.model.Room
import com.example.starborn.domain.model.Quest
import com.example.starborn.domain.model.QuestStage
import com.example.starborn.domain.model.QuestTask
import com.example.starborn.domain.milestone.MilestoneRuntimeManager
import com.example.starborn.domain.prompt.UIPromptManager
import com.example.starborn.domain.quest.QuestRuntimeManager
import com.example.starborn.domain.session.GameSessionStore
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.domain.session.GameSaveRepository
import com.example.starborn.domain.tutorial.TutorialRuntimeManager
import com.example.starborn.data.local.UserSettings
import com.example.starborn.data.local.UserSettingsStore
import com.example.starborn.domain.theme.EnvironmentThemeManager
import com.example.starborn.feature.combat.presentation.DEFEAT_TUTORIAL_MILESTONE
import com.example.starborn.feature.exploration.viewmodel.ExplorationController as ExplorationViewModel
import com.example.starborn.feature.exploration.viewmodel.FullMapUiState
import com.example.starborn.feature.exploration.viewmodel.MinimapUiState
import com.example.starborn.feature.exploration.viewmodel.MenuTab
import com.example.starborn.ui.events.UiEventBus
import com.example.starborn.domain.prompt.TutorialPrompt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doAnswer
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class ExplorationViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var scope: CoroutineScope

    @Before
    fun setupDispatcher() {
        Dispatchers.setMain(dispatcher)
        scope = CoroutineScope(dispatcher)
    }

    @After
    fun tearDownDispatcher() {
        scope.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun defeatAcknowledgedInCombatRecoversTheCrewWithoutASecondMessage() {
        val vm = createViewModel()
        val store = getPrivateField<GameSessionStore>(vm, "sessionStore")
        store.restore(GameSessionState(roomId = "pod_bay", partyMembers = listOf("nova"), partyMemberHp = mapOf("nova" to 0)))

        vm.onCombatDefeat(listOf("the_iron_warden"), shownInCombat = true)
        dispatcher.scheduler.runCurrent()

        assertEquals(35, store.state.value.partyMemberHp["nova"])
        assertTrue(DEFEAT_TUTORIAL_MILESTONE in store.state.value.completedMilestones)
        assertNull(vm.uiState.value.statusMessage)
    }

    @Test
    fun silenceDefeatAcknowledgedInCombatRestoresTheCheckpointWithoutASecondMessage() {
        val vm = createViewModel()
        val store = getPrivateField<GameSessionStore>(vm, "sessionStore")
        val before = GameSessionState(
            roomId = "source_center",
            partyMembers = listOf("nova"),
            partyMemberHp = mapOf("nova" to 74),
            inventory = mapOf("medkit" to 3),
            pendingBattleJson = "silence"
        )
        store.restore(before.copy(partyMemberHp = mapOf("nova" to 0), inventory = emptyMap(), battleCheckpoint = before))

        vm.onCombatDefeat(listOf("ascended_god"), shownInCombat = true)
        dispatcher.scheduler.runCurrent()

        assertEquals(before.partyMemberHp, store.state.value.partyMemberHp)
        assertEquals(before.inventory, store.state.value.inventory)
        assertNull(store.state.value.battleCheckpoint)
        assertNull(vm.uiState.value.statusMessage)
    }

    @Test
    fun initialLoadKeepsQueuedTutorialVisibleAndDismissible() {
        val viewModel = createViewModel()
        val prompts = getPrivateField<UIPromptManager>(viewModel, "promptManager")
        val tutorial = TutorialPrompt(com.example.starborn.domain.tutorial.TutorialEntry(
            key = "startup_guard", context = "Startup", message = "Review this queued tutorial."
        ))
        prompts.enqueue(tutorial)
        dispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(tutorial, viewModel.uiState.value.prompt)
        viewModel.dismissPrompt()
        dispatcher.scheduler.advanceUntilIdle()
        assertNull(viewModel.uiState.value.prompt)
        assertNull(viewModel.uiState.value.tutorialState.current)
    }

    @Test
    fun returningFromFishingDoesNotDuplicateSecuredCatch() {
        val viewModel = createViewModel()
        val inventory = getPrivateField<InventoryService>(viewModel, "inventoryService")
        whenever(inventory.itemDisplayName("glowfish")).thenReturn("Glowfish")
        viewModel.onFishingResult(
            com.example.starborn.feature.fishing.viewmodel.FishingResultPayload(
                "glowfish", 1, "Caught Glowfish!", success = true, secured = true
            )
        )
        org.mockito.kotlin.verify(inventory, org.mockito.kotlin.never()).addItem("glowfish", 1)
    }

    @Test
    fun enqueueLevelUpsPromotesSequentially() {
        val viewModel = createViewModel()

        val characterNova = Player(
            id = "nova",
            name = "Nova",
            level = 1,
            xp = 0,
            hp = 120,
            strength = 10,
            vitality = 8,
            agility = 6,
            focus = 5,
            luck = 4,
            skills = emptyList(),
            miniIconPath = "images/portraits/nova.png"
        )
        val characterZeke = characterNova.copy(id = "zeke", name = "Zeke")

        ExplorationViewModel::class.java.getDeclaredField("charactersById").apply {
            isAccessible = true
            set(viewModel, mapOf(characterNova.id to characterNova, characterZeke.id to characterZeke))
        }
        ExplorationViewModel::class.java.getDeclaredField("skillsById").apply {
            isAccessible = true
            set(viewModel, emptyMap<String, Skill>())
        }

        val method = ExplorationViewModel::class.java.getDeclaredMethod(
            "enqueueLevelUps",
            List::class.java
        )
        method.isAccessible = true

        val first = LevelUpSummary(
            characterId = "nova",
            characterName = "Nova",
            levelsGained = 1,
            newLevel = 2,
            unlockedSkills = emptyList()
        )
        val second = LevelUpSummary(
            characterId = "zeke",
            characterName = "Zeke",
            levelsGained = 2,
            newLevel = 4,
            unlockedSkills = emptyList()
        )

        method.invoke(viewModel, listOf(first, second))

        val initialPrompt = viewModel.uiState.value.levelUpPrompt
        assertNotNull(initialPrompt)
        assertEquals("nova", initialPrompt?.characterId)

        viewModel.dismissLevelUpPrompt()
        val followUpPrompt = viewModel.uiState.value.levelUpPrompt
        assertNotNull(followUpPrompt)
        assertEquals("zeke", followUpPrompt?.characterId)

        viewModel.dismissLevelUpPrompt()
        assertNull(viewModel.uiState.value.levelUpPrompt)
    }

    @Test
    fun restPartyRestoresCurrentPartyHpToMax() {
        val viewModel = createViewModel()
        val sessionStore = getPrivateField<GameSessionStore>(viewModel, "sessionStore")
        val characterNova = Player(
            id = "nova",
            name = "Nova",
            level = 1,
            xp = 0,
            hp = 120,
            strength = 10,
            vitality = 8,
            agility = 6,
            focus = 5,
            luck = 4,
            skills = emptyList(),
            miniIconPath = "images/portraits/nova.png"
        )
        val characterZeke = characterNova.copy(id = "zeke", name = "Zeke", hp = 150)
        setPrivateField(
            viewModel,
            "charactersById",
            mapOf(characterNova.id to characterNova, characterZeke.id to characterZeke)
        )

        sessionStore.setPlayer("nova")
        sessionStore.setPartyMembers(listOf("nova", "zeke"))
        sessionStore.updatePartyVitals(mapOf("nova" to 12, "zeke" to 40))

        val method = ExplorationViewModel::class.java.getDeclaredMethod("handleRestParty")
        method.isAccessible = true
        method.invoke(viewModel)

        val state = sessionStore.state.value
        assertEquals(200, state.partyMemberHp["nova"])
        assertEquals(230, state.partyMemberHp["zeke"])
        // Resting again must not reduce vitality-derived combat health.
        method.invoke(viewModel)
        assertEquals(state.partyMemberHp, sessionStore.state.value.partyMemberHp)

        // Companion banter leads on first rest; authored location copy follows once eligible companion lines have played.
        sessionStore.setRoom("sector9_stream_falls")
        val restWithMessage = ExplorationViewModel::class.java.getDeclaredMethod("handleRestParty", String::class.java)
        restWithMessage.isAccessible = true
        restWithMessage.invoke(viewModel, "Shelter behind the falls.")
        assertEquals("w2:boots", sessionStore.state.value.lastRestBanterId)
        restWithMessage.invoke(viewModel, "Shelter behind the falls.")
        assertEquals("place:sector9_stream_falls", sessionStore.state.value.lastRestBanterId)
        assertEquals(state.partyMemberHp, sessionStore.state.value.partyMemberHp)
    }

    @Test
    fun openingInventoryTabBeforeJedDoesNotQueueBagTutorial() {
        val viewModel = createViewModel()
        val promptManager = getPrivateField<UIPromptManager>(viewModel, "promptManager")

        viewModel.openMenuOverlay(MenuTab.INVENTORY)
        dispatcher.scheduler.advanceUntilIdle()

        assertNull(promptManager.state.value.current)
    }

    @Test
    fun openingInventoryTabAfterJedQueuesBagTutorial() {
        val viewModel = createViewModel()
        val promptManager = getPrivateField<UIPromptManager>(viewModel, "promptManager")
        val sessionStore = getPrivateField<GameSessionStore>(viewModel, "sessionStore")
        val inventory = getPrivateField<InventoryService>(viewModel, "inventoryService")
        val sight = com.example.starborn.domain.model.Item(
            "precision_sight",
            "Precision Sight",
            type = "accessory",
            equipment = com.example.starborn.domain.model.Equipment("accessory")
        )
        whenever(inventory.catalogItem("precision_sight")).thenReturn(sight)
        whenever(inventory.itemDisplayName("precision_sight")).thenReturn("Precision Sight")
        sessionStore.setInventory(mapOf("mining_pistol" to 1, "nova_flux_liner" to 1))
        sessionStore.setMilestone("ms_w1_mq01_jed_talked")

        viewModel.openMenuOverlay(MenuTab.INVENTORY)
        dispatcher.scheduler.advanceUntilIdle()

        val currentPrompt = promptManager.state.value.current as? TutorialPrompt
        assertNotNull(currentPrompt)
        assertEquals("bag_basics", currentPrompt?.entry?.key)

        promptManager.dismissCurrent()
        dispatcher.scheduler.advanceUntilIdle()

        // Starting pistol + liner alone do not spam an equipment tutorial
        assertNull(promptManager.state.value.current)

        val state = sessionStore.state.value
        assertTrue(state.tutorialSeen.contains("bag_basics"))
        assertTrue(state.tutorialCompleted.contains("bag_basics"))
    }

    private fun grantFirstNewGear(viewModel: ExplorationViewModel) {
        dispatcher.scheduler.advanceUntilIdle()
        val store = getPrivateField<GameSessionStore>(viewModel, "sessionStore")
        val inventory = getPrivateField<InventoryService>(viewModel, "inventoryService")
        val sight = com.example.starborn.domain.model.Item(
            "precision_sight",
            "Precision Sight",
            type = "accessory",
            equipment = com.example.starborn.domain.model.Equipment("accessory")
        )
        whenever(inventory.catalogItem("precision_sight")).thenReturn(sight)
        whenever(inventory.itemDetail("precision_sight")).thenReturn(sight)
        whenever(inventory.itemDisplayName("precision_sight")).thenReturn("Precision Sight")
        store.startQuest("w1_mq01")
        store.setEquippedWeapon("nova", "mining_pistol")
        store.setEquippedArmor("nova", "nova_flux_liner")
        store.setInventory(mapOf("mining_pistol" to 1, "nova_flux_liner" to 1, "precision_sight" to 1))
        dispatcher.scheduler.advanceUntilIdle()
    }

    @Test fun firstNewGearPickupShowsFourTypeTutorialAndOpensEquipment() {
        val vm = createViewModel()
        grantFirstNewGear(vm)
        val prompts = getPrivateField<UIPromptManager>(vm, "promptManager")
        val store = getPrivateField<GameSessionStore>(vm, "sessionStore")
        val prompt = prompts.state.value.current as TutorialPrompt
        assertEquals("gear_equip_basics", prompt.entry.key)
        assertEquals("Open Equipment", prompt.entry.metadata["action_label"])
        assertTrue(prompt.entry.message.contains("Precision Sight"))
        assertTrue(prompt.entry.message.contains("Weapon"))
        assertTrue(prompt.entry.message.contains("Armor"))
        assertTrue(prompt.entry.message.contains("Accessory"))
        assertTrue(prompt.entry.message.contains("Mod"))
        requireNotNull(prompt.primaryAction).invoke()
        dispatcher.scheduler.advanceUntilIdle()
        assertTrue(vm.uiState.value.isMenuOverlayVisible)
        assertEquals(MenuTab.STATS, vm.uiState.value.menuTab)
        assertTrue("gear_equip_basics" in store.state.value.tutorialCompleted)
    }

    @Test fun dismissingFirstGearTutorialCompletesWithoutRepeating() {
        val vm = createViewModel()
        grantFirstNewGear(vm)
        val prompts = getPrivateField<UIPromptManager>(vm, "promptManager")
        val store = getPrivateField<GameSessionStore>(vm, "sessionStore")
        prompts.dismissCurrent()
        store.setMilestone("unrelated_update")
        dispatcher.scheduler.advanceUntilIdle()
        assertNull(prompts.state.value.current)
        assertTrue("gear_equip_basics" in store.state.value.tutorialSeen)
        assertTrue("gear_equip_basics" in store.state.value.tutorialCompleted)
    }

    @Test fun disabledTutorialsSkipFirstGearPopup() {
        val vm = createViewModel(initialSettings = UserSettings(tutorialsEnabled = false))
        grantFirstNewGear(vm)
        val prompts = getPrivateField<UIPromptManager>(vm, "promptManager")
        assertNull(prompts.state.value.current)
    }

    @Test
    fun closingFieldMenuClearsMenuOwnedNestedPresentation() {
        val viewModel = createViewModel()

        viewModel.openMenuOverlay(MenuTab.MAP)
        viewModel.openMapLegend()
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isMenuOverlayVisible)
        assertTrue(viewModel.uiState.value.isMapLegendVisible)

        viewModel.closeMenuOverlay()
        dispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isMenuOverlayVisible)
        assertFalse(viewModel.uiState.value.isMapLegendVisible)
        assertNull(viewModel.uiState.value.questDetail)
        assertNull(viewModel.uiState.value.partyMemberDetails)
        assertNull(viewModel.uiState.value.skillTreeOverlay)
    }

    @Test
    fun openingAndClosingFieldMenuEmitsImmediateMusicMuffleCommands() {
        val viewModel = createViewModel()
        val emittedCommands = mutableListOf<com.example.starborn.domain.audio.AudioCommand>()
        val collectJob = scope.launch {
            viewModel.events.collect { event ->
                if (event is com.example.starborn.feature.exploration.viewmodel.ExplorationEvent.AudioCommands) {
                    emittedCommands += event.commands
                }
            }
        }
        dispatcher.scheduler.advanceUntilIdle()
        emittedCommands.clear()

        viewModel.openMenuOverlay(MenuTab.STATS)
        dispatcher.scheduler.advanceUntilIdle()

        val openMuffle = emittedCommands
            .filterIsInstance<com.example.starborn.domain.audio.AudioCommand.SetMuffle>()
            .lastOrNull()
        assertNotNull(openMuffle)
        assertEquals(com.example.starborn.domain.audio.AudioCueType.MUSIC, openMuffle?.type)
        assertEquals(0.78f, openMuffle?.amount ?: -1f, 0.001f)
        assertEquals(65L, openMuffle?.fadeMs)

        emittedCommands.clear()
        viewModel.closeMenuOverlay()
        dispatcher.scheduler.advanceUntilIdle()

        val closeMuffle = emittedCommands
            .filterIsInstance<com.example.starborn.domain.audio.AudioCommand.SetMuffle>()
            .lastOrNull()
        assertNotNull(closeMuffle)
        assertEquals(com.example.starborn.domain.audio.AudioCueType.MUSIC, closeMuffle?.type)
        assertEquals(0f, closeMuffle?.amount ?: -1f, 0.001f)
        assertEquals(110L, closeMuffle?.fadeMs)

        collectJob.cancel()
    }

    @Test
    fun fullMapCellsCoverEntireNodeAndPreserveDiscoveryState() {
        val viewModel = createViewModel()
        val roomA = testRoom(
            id = "room_a",
            connections = mapOf("east" to "room_b"),
            pos = listOf(0, 0)
        )
        val roomB = testRoom(
            id = "room_b",
            connections = mapOf("west" to "room_a", "east" to "room_c"),
            pos = listOf(1, 0)
        )
        val roomC = testRoom(
            id = "room_c",
            connections = mapOf("west" to "room_b", "east" to "room_d"),
            pos = listOf(2, 0)
        )
        val roomD = testRoom(
            id = "room_d",
            connections = mapOf("west" to "room_c"),
            pos = listOf(3, 0)
        )

        setPrivateField(
            viewModel,
            "roomsById",
            mapOf(roomA.id to roomA, roomB.id to roomB, roomC.id to roomC, roomD.id to roomD)
        )
        setPrivateField(
            viewModel,
            "roomsByNodeId",
            mapOf("node_1" to listOf(roomA, roomB, roomC, roomD))
        )
        setPrivateField(
            viewModel,
            "nodeIdByRoomId",
            mapOf(roomA.id to "node_1", roomB.id to "node_1", roomC.id to "node_1", roomD.id to "node_1")
        )

        val discoveredRooms = getPrivateField<MutableSet<String>>(viewModel, "discoveredRooms")
        discoveredRooms.clear()
        discoveredRooms.add(roomA.id)

        val visitedRooms = getPrivateField<MutableSet<String>>(viewModel, "visitedRooms")
        visitedRooms.clear()
        visitedRooms.addAll(listOf(roomA.id, roomB.id, roomC.id, roomD.id))

        val method = ExplorationViewModel::class.java.getDeclaredMethod("buildFullMapState", Room::class.java).apply {
            isAccessible = true
        }
        val fullMap = method.invoke(viewModel, roomA) as FullMapUiState

        assertEquals(4, fullMap.cells.size)
        val ids = fullMap.cells.map { it.roomId }.toSet()
        assertTrue(ids.containsAll(listOf("room_a", "room_b", "room_c", "room_d")))
        val currentCell = fullMap.cells.first { it.roomId == roomA.id }
        val farCell = fullMap.cells.first { it.roomId == roomD.id }

        assertTrue(currentCell.isCurrent)
        assertTrue(currentCell.visited)
        assertEquals(0, currentCell.offsetX)
        assertEquals(3, farCell.offsetX)
        assertFalse(farCell.discovered)
        assertTrue(farCell.visited)
    }

    @Test
    fun unlockingOneWayExitDoesNotUnlockAnotherRoomsReturnSlot() {
        val viewModel = createViewModel()
        val source = testRoom(
            id = "source", connections = mapOf("north" to "target"), pos = listOf(0, 0),
            blockedDirections = mapOf("north" to BlockedDirection(type = "lock"))
        )
        val target = testRoom(
            id = "target", connections = mapOf("south" to "other"), pos = listOf(0, 1),
            blockedDirections = mapOf("south" to BlockedDirection(type = "key", keyId = "other_key"))
        )
        setPrivateField(viewModel, "roomsById", mapOf(source.id to source, target.id to target))
        val method = ExplorationViewModel::class.java.getDeclaredMethod(
            "unlockDirection", String::class.java, String::class.java,
            BlockedDirection::class.java, Boolean::class.javaPrimitiveType
        ).apply { isAccessible = true }
        method.invoke(viewModel, "source", "north", source.blockedDirections?.get("north"), true)
        val updated = getPrivateField<Map<String, Room>>(viewModel, "roomsById")
        assertFalse(updated.getValue("source").blockedDirections.orEmpty().containsKey("north"))
        assertEquals("other_key", updated.getValue("target").blockedDirections?.get("south")?.keyId)
        val unlocked = getPrivateField<MutableMap<String, MutableSet<String>>>(viewModel, "unlockedDirections")
        assertFalse(unlocked["target"].orEmpty().contains("south"))
    }

    @Test
    fun unlockedExitClearsBlockedDirection() {
        val viewModel = createViewModel()
        val lockedRoom = testRoom(
            id = "lock_room",
            connections = mapOf("north" to "dest_room"),
            pos = listOf(0, 0),
            blockedDirections = mapOf(
                "north" to BlockedDirection(
                    type = "lock",
                    messageLocked = "Locked",
                    messageUnlock = "Unlocked"
                )
            )
        )
        val destination = testRoom(
            id = "dest_room",
            connections = mapOf("south" to "lock_room"),
            pos = listOf(0, 1)
        )

        setPrivateField(
            viewModel,
            "roomsById",
            mapOf(lockedRoom.id to lockedRoom, destination.id to destination)
        )

        val method = ExplorationViewModel::class.java.getDeclaredMethod(
            "updateUnlockedExits",
            Set::class.java
        ).apply { isAccessible = true }

        method.invoke(viewModel, setOf("lock_room::north"))

        val roomsById = getPrivateField<Map<String, Room>>(viewModel, "roomsById")
        val updated = roomsById[lockedRoom.id]
        assertNotNull(updated)
        assertTrue(updated?.blockedDirections?.containsKey("north") == false)
    }

    @Test
    fun tutorialScriptsTriggeredForQuestStage() {
        val viewModel = createViewModel()
        val questRepository = getPrivateField<QuestRepository>(viewModel, "questRepository")
        val tutorialManager = getPrivateField<TutorialRuntimeManager>(viewModel, "tutorialManager")
        val sessionStore = getPrivateField<GameSessionStore>(viewModel, "sessionStore")
        val quest = testQuest("quest_training", listOf("stage_one", "stage_two"))

        whenever(questRepository.questById("quest_training")).thenReturn(quest)

        val stageTutorialKey = "quest_training:stage_two:movement"
        val method = ExplorationViewModel::class.java.getDeclaredMethod(
            "scheduleQuestStageTutorials",
            String::class.java,
            String::class.java
        ).apply { isAccessible = true }

        sessionStore.startQuest("quest_training")
        method.invoke(viewModel, "quest_training", "stage_two")
        dispatcher.scheduler.advanceUntilIdle()

        val stageTutorialKeys = getPrivateField<MutableSet<String>>(viewModel, "stageTutorialKeys")
        assertTrue(stageTutorialKeys.contains(stageTutorialKey))
    }

    private fun testRoom(
        id: String,
        connections: Map<String, String>,
        pos: List<Int>,
        blockedDirections: Map<String, BlockedDirection>? = emptyMap()
    ): Room = Room(
        id = id,
        env = "env",
        title = id,
        backgroundImage = "bg_$id.png",
        description = id,
        npcs = emptyList(),
        items = emptyList(),
        enemies = emptyList(),
        connections = connections,
        pos = pos,
        state = emptyMap<String, Any>(),
        actions = emptyList<Map<String, Any?>>(),
        blockedDirections = blockedDirections
    )

    private fun testQuest(id: String, stageIds: List<String>): Quest {
        val stages = stageIds.mapIndexed { index, stageId ->
            QuestStage(
                id = stageId,
                title = "Stage ${index + 1}",
                description = "Stage description",
                tasks = listOf(
                    QuestTask(
                        id = "${stageId}_task",
                        text = "Complete $stageId",
                        tutorialId = "movement"
                    )
                )
            )
        }
        return Quest(
            id = id,
            title = "Test Quest",
            summary = "Quest summary",
            description = "Quest description",
            stages = stages
        )
    }

    private fun createViewModel(
        dialogueService: DialogueService = mock<DialogueService>(),
        isBurgQuestSession: Boolean = false,
        initialSettings: UserSettings = UserSettings(),
        initialSession: GameSessionState? = null,
        eventDefinitions: List<com.example.starborn.domain.model.GameEvent> = emptyList()
    ): ExplorationViewModel {
        val worldAssets = mock<WorldAssetDataSource> {
            on { loadRooms() } doReturn emptyList()
            on { loadHubs() } doReturn emptyList()
            on { loadWorlds() } doReturn emptyList()
            on { loadCharacters() } doReturn emptyList()
            on { loadSkills() } doReturn emptyList()
        }
        val sessionStore = GameSessionStore()
        initialSession?.let(sessionStore::restore)
        val inventoryFlow = MutableStateFlow<List<InventoryEntry>>(emptyList())
        val inventoryService = mock<InventoryService> {
            on { state } doReturn inventoryFlow
            on { itemDisplayName(any()) } doAnswer { it.getArgument<String>(0) }
        }
        doAnswer { }.whenever(inventoryService).loadItems()
        doAnswer { }.whenever(inventoryService).addOnItemAddedListener(any())
        doAnswer { }.whenever(inventoryService).removeOnItemAddedListener(any())
        val craftingService = mock<CraftingService> {
            on { tinkeringRecipes } doReturn emptyList()
            on { cookingRecipes } doReturn emptyList()
        }
        val cinematicService = mock<CinematicService>()
        val cinematicCoordinator = CinematicCoordinator(cinematicService)
        val questRepository = mock<QuestRepository>()
        val shopRepository = mock<ShopRepository>()
        val levelingManager = mock<LevelingManager> {
            on { levelBounds(any()) } doReturn (0 to 100)
        }
        val audioRouter = AudioRouter(AudioBindings())
        val promptManager = UIPromptManager()
        val uiEventBus = UiEventBus()
        val questRuntimeManager = QuestRuntimeManager(questRepository, sessionStore, scope, uiEventBus)
        val tutorialManager = TutorialRuntimeManager(sessionStore, promptManager, null, scope)
        val milestoneRepository = mock<MilestoneRepository> {
            on { milestoneById(any()) } doReturn null
        }
        val milestoneManager = MilestoneRuntimeManager(milestoneRepository, sessionStore, promptManager, scope)
        val fishingService = mock<FishingService>()
        val themeRepository = mock<ThemeRepository> {
            on { getTheme(any()) } doReturn null
            on { getStyle(any()) } doReturn null
        }
        val environmentThemeManager = EnvironmentThemeManager(themeRepository)
        val encounterCoordinator = com.example.starborn.domain.combat.EncounterCoordinator()
        val saveRepository = mock<GameSaveRepository>()
        val userSettingsFlow = MutableStateFlow(initialSettings)
        val userSettingsStore = mock<UserSettingsStore> {
            on { settings } doReturn userSettingsFlow
        }
        val voiceoverController = mock<VoiceoverController>()

        val dispatcherProvider = object : DispatcherProvider {
            override val io = dispatcher
            override val default = dispatcher
            override val main = dispatcher
        }
        return ExplorationViewModel(
            worldAssets = worldAssets,
            sessionStore = sessionStore,
            dialogueService = dialogueService,
            inventoryService = inventoryService,
            craftingService = craftingService,
            cinematicCoordinator = cinematicCoordinator,
            questRepository = questRepository,
            questRuntimeManager = questRuntimeManager,
            milestoneManager = milestoneManager,
            audioRouter = audioRouter,
            voiceoverController = voiceoverController,
            shopRepository = shopRepository,
            themeRepository = themeRepository,
            environmentThemeManager = environmentThemeManager,
            levelingManager = levelingManager,
            tutorialManager = tutorialManager,
            promptManager = promptManager,
            fishingService = fishingService,
            saveRepository = saveRepository,
            encounterCoordinator = encounterCoordinator,
            userSettingsStore = userSettingsStore,
            eventDefinitions = eventDefinitions,
            dispatchers = dispatcherProvider,
            isBurgQuestSession = isBurgQuestSession
        )
    }

    private fun createAstraViewModel(
        roomId: String = "astra_cargo_bay",
        returnRoom: String? = "spire_laundry_service",
        isBurgQuestSession: Boolean = false,
        completedMilestones: Set<String> = setOf("ms_w2_mq05_complete")
    ): ExplorationViewModel {
        val reader = com.example.starborn.data.assets.AssetJsonReader(
            com.example.starborn.core.platform.DesktopAssetProvider(), com.example.starborn.core.MoshiProvider.instance
        )
        val viewModel = createViewModel(
            isBurgQuestSession = isBurgQuestSession,
            eventDefinitions = com.example.starborn.data.assets.EventAssetDataSource(reader)
                .loadEvents().filter { it.id == "source_board_astra" }
        )
        val authored = WorldAssetDataSource(reader)
        val assets = getPrivateField<WorldAssetDataSource>(viewModel, "worldAssets")
        val nodes = authored.loadHubNodes()
        val hubs = authored.loadHubs()
        val roomIds = nodes.single { it.id == "astra_bridge_node" }.rooms +
            com.example.starborn.domain.session.AstraTravel.destinations.map { it.roomId } + "spire_laundry_service"
        whenever(assets.loadRooms()).thenReturn(authored.loadRooms().filter { it.id in roomIds })
        whenever(assets.loadHubNodes()).thenReturn(nodes)
        whenever(assets.loadHubs()).thenReturn(hubs)
        whenever(assets.loadWorlds()).thenReturn(authored.loadWorlds())
        val node = nodes.single { roomId in it.rooms }
        val hub = hubs.single { it.id == node.hubId }
        val store = getPrivateField<GameSessionStore>(viewModel, "sessionStore")
        store.restore(com.example.starborn.domain.session.GameSessionState(
            worldId = hub.worldId, hubId = hub.id, roomId = roomId,
            completedMilestones = completedMilestones,
            astraReturnWorldId = "world_3", astraReturnHubId = "hub_5_lower_city", astraReturnRoomId = returnRoom
        ))
        dispatcher.scheduler.advanceUntilIdle()
        return viewModel
    }

    @Test
    fun astraDeckIsConnectedAndOnlyCargoRampDisembarksToExactBoardingRoom() {
        val viewModel = createAstraViewModel()
        val store = getPrivateField<GameSessionStore>(viewModel, "sessionStore")
        assertEquals(5, viewModel.uiState.value.fullMap?.cells?.size)
        assertTrue(viewModel.uiState.value.canReturnToHub)
        val exitCells = viewModel.uiState.value.fullMap!!.cells.filter {
            com.example.starborn.feature.exploration.viewmodel.MinimapService.EXIT in it.services
        }
        assertEquals(listOf("astra_cargo_bay"), exitCells.map { it.roomId })
        viewModel.travel("east")
        assertEquals("astra_common_room", viewModel.uiState.value.currentRoom?.id)
        assertFalse(viewModel.uiState.value.canReturnToHub)
        viewModel.travel("north")
        assertEquals("astra_bridge", store.state.value.roomId)
        viewModel.travel("south")
        viewModel.travel("east")
        assertEquals("astra_quarters", store.state.value.roomId)
        viewModel.travel("west")
        viewModel.travel("west")
        viewModel.requestReturnToHub()
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals("spire_laundry_service", store.state.value.roomId)
        assertEquals(store.state.value.roomId, viewModel.uiState.value.currentRoom?.id)
        assertEquals("hub_6_upper_city", store.state.value.hubId)
        assertEquals("world_3", store.state.value.worldId)
        assertNull(store.state.value.astraReturnRoomId)
    }

    @Test
    fun astraRampActionRecoversMissingDockAndBoardingCanBeRepeated() {
        val viewModel = createAstraViewModel(returnRoom = null)
        val store = getPrivateField<GameSessionStore>(viewModel, "sessionStore")
        store.clearAstraReturnLocation()
        val ramp = viewModel.uiState.value.actions.single { it.name == "disembark" }
        viewModel.onActionSelected(ramp)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals("spire_sewers_landing", store.state.value.roomId)
        repeat(2) {
            viewModel.onActionSelected(com.example.starborn.domain.model.GenericAction(
                name = "board Astra", type = "generic", actionEvent = "source_board_astra"
            ))
            dispatcher.scheduler.advanceUntilIdle()
            assertEquals("astra_cargo_bay", store.state.value.roomId)
            assertEquals("astra_cargo_bay", viewModel.uiState.value.currentRoom?.id)
            assertEquals("spire_sewers_landing", store.state.value.astraReturnRoomId)
            val transition = requireNotNull(viewModel.uiState.value.roomTransition)
            assertEquals(com.example.starborn.feature.exploration.viewmodel.ScriptedTravelStyle.ASTRA_BOARDING,
                transition.scriptedStyle)
            viewModel.onScriptedTravelFinished(transition.id)
            viewModel.requestReturnToHub()
            dispatcher.scheduler.advanceUntilIdle()
            assertEquals("spire_sewers_landing", store.state.value.roomId)
        }
    }

    @Test
    fun astraBridgeRejectsFutureRoutesAndPersistsSuccessfulTransit() {
        val viewModel = createAstraViewModel(roomId = "astra_bridge")
        val store = getPrivateField<GameSessionStore>(viewModel, "sessionStore")
        val target = com.example.starborn.domain.session.AstraTravel.destinations.single { it.worldId == "world_4" }
        viewModel.travelToWorldFromAstra(target.worldId, target.hubId, target.roomId, target.nodeId)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals("astra_bridge", store.state.value.roomId)
        assertEquals("spire_laundry_service", store.state.value.astraReturnRoomId)
        store.setMilestone("ms_w3_mq15_complete")
        viewModel.travelToWorldFromAstra(target.worldId, target.hubId, target.roomId, target.nodeId)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals("astra_bridge", store.state.value.roomId)
        assertEquals("astra_bridge", viewModel.uiState.value.currentRoom?.id)
        assertEquals("hub_astra", store.state.value.hubId)
        assertEquals(target.hubId, store.state.value.astraReturnHubId)
        assertNull(store.state.value.astraReturnRoomId)
        assertEquals("The Foundry", viewModel.uiState.value.astraArrivalTitle)
        viewModel.disembarkAstra()
        dispatcher.scheduler.advanceUntilIdle()
        assertNull(store.state.value.roomId)
        assertEquals(target.worldId, store.state.value.worldId)
        assertEquals(target.hubId, store.state.value.hubId)
        assertNull(store.state.value.astraReturnRoomId)
    }

    @Test
    fun astraStayAboardKeepsNewDockForCargoRamp() {
        val viewModel = createAstraViewModel(roomId = "astra_bridge")
        val store = getPrivateField<GameSessionStore>(viewModel, "sessionStore")
        val target = com.example.starborn.domain.session.AstraTravel.destinations.first()
        viewModel.travelToWorldFromAstra(target.worldId, target.hubId, target.roomId, target.nodeId)
        dispatcher.scheduler.advanceUntilIdle()
        viewModel.dismissAstraNavConsole()
        assertEquals("astra_bridge", store.state.value.roomId)
        assertNull(viewModel.uiState.value.astraArrivalTitle)
        viewModel.travel("south")
        viewModel.travel("west")
        viewModel.requestReturnToHub()
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(target.hubId, store.state.value.hubId)
        assertNull(store.state.value.roomId)
    }

    @Test
    fun astraCurrentWorldCannotResetExactBoardingLocation() {
        val viewModel = createAstraViewModel(roomId = "astra_bridge")
        val store = getPrivateField<GameSessionStore>(viewModel, "sessionStore")
        val target = com.example.starborn.domain.session.AstraTravel.destinations.single { it.worldId == "world_3" }
        viewModel.travelToWorldFromAstra(target.worldId, target.hubId, target.roomId, target.nodeId)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals("spire_laundry_service", store.state.value.astraReturnRoomId)
        assertNull(viewModel.uiState.value.astraArrivalTitle)
    }

    @Test
    fun burgQuestSessionPreventsAstraDisembarkAndShowsPopup() {
        val viewModel = createAstraViewModel(isBurgQuestSession = true)
        val store = getPrivateField<GameSessionStore>(viewModel, "sessionStore")

        // Try disembarking via cargo ramp
        viewModel.disembarkAstra()
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.showBurgQuestAstraExitDialog)
        assertEquals("hub_astra", store.state.value.hubId)
        assertEquals("astra_cargo_bay", store.state.value.roomId)

        // Dismiss popup
        viewModel.dismissBurgQuestAstraExitDialog()
        assertFalse(viewModel.uiState.value.showBurgQuestAstraExitDialog)

        // Try travel from bridge
        viewModel.travel("east")
        viewModel.travel("north")
        assertEquals("astra_bridge", store.state.value.roomId)
        viewModel.travelToWorldFromAstra("world_1", "hub_1_homestead", "colony_airlock", "homestead_node")
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.showBurgQuestAstraExitDialog)
        assertEquals("hub_astra", store.state.value.hubId)
        assertEquals("astra_bridge", store.state.value.roomId)

        // Try requestReturnToHub while in BurgQuest
        viewModel.dismissBurgQuestAstraExitDialog()
        viewModel.requestReturnToHub()
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.showBurgQuestAstraExitDialog)
        assertEquals("hub_astra", store.state.value.hubId)
    }

    @Test
    fun burgQuestSessionHidesGalleyKitchenetteInCommonRoom() {
        val allCabinets = setOf(
            "ms_w2_mq05_complete",
            "ms_arcade_cabinet_01_repaired", "ms_arcade_cabinet_02_repaired",
            "ms_arcade_cabinet_03_repaired", "ms_arcade_cabinet_04_repaired",
            "ms_arcade_cabinet_05_repaired", "ms_arcade_cabinet_06_repaired"
        )
        val normalVm = createAstraViewModel(roomId = "astra_common_room", isBurgQuestSession = false, completedMilestones = allCabinets)
        val burgQuestVm = createAstraViewModel(roomId = "astra_common_room", isBurgQuestSession = true, completedMilestones = allCabinets)

        assertTrue(normalVm.uiState.value.actions.any { it.name.contains("galley", ignoreCase = true) })
        assertFalse(burgQuestVm.uiState.value.actions.any { it.name.contains("galley", ignoreCase = true) })

        // Cabinets now launch through the simulation deck recreation console,
        // rather than individual common-room actions. Astra navigation tests cover those routes.
        val arcadeCabinetNames = listOf("Deep Mine Asteroid Drill", "Canopy Hopper", "Spire Infiltrator", "Slag Catcher", "Orbital Defense 2000", "Harmonic Pulse")
        val normalArcadeActions = normalVm.uiState.value.actions.filter { it.name in arcadeCabinetNames }
        val burgQuestArcadeActions = burgQuestVm.uiState.value.actions.filter { it.name in arcadeCabinetNames }
        assertTrue(normalArcadeActions.isEmpty())
        assertTrue(burgQuestArcadeActions.isEmpty())
        assertFalse(burgQuestVm.uiState.value.actions.any { it.name.contains("prize", ignoreCase = true) })
        assertTrue(burgQuestVm.uiState.value.isBurgQuestSession)
    }

    private fun setPrivateField(target: Any, name: String, value: Any?) {
        val field = target.javaClass.getDeclaredField(name).apply { isAccessible = true }
        field.set(target, value)
    }

    @Test
    fun dialogueMusicLifecycleTransientAndPersistent() {
        val line = com.example.starborn.domain.model.DialogueLine(
            id = "test_dlg_1",
            speaker = "Jed",
            text = "Hello",
            musicCue = "gf_06_refuge"
        )
        val dialogueService = DialogueService(
            listOf(line),
            { true },
            { _ -> }
        )
        val viewModel = createViewModel(dialogueService = dialogueService)

        // Start dialogue with line that has musicCue
        val startMethod = viewModel.javaClass.getDeclaredMethod("startImmediateDialogue", String::class.java).apply {
            isAccessible = true
        }
        startMethod.invoke(viewModel, "Jed")
        val activeAfterStart: Boolean = getPrivateField(viewModel, "dialogueMusicActive")
        val persistentAfterStart: Boolean = getPrivateField(viewModel, "dialogueMusicPersistent")
        assertTrue("Transient dialogue music should be active", activeAfterStart)
        assertFalse("Transient dialogue music should not be persistent", persistentAfterStart)

        // End dialogue - should reset dialogueMusicActive
        viewModel.advanceDialogue()
        val activeAfterEnd: Boolean = getPrivateField(viewModel, "dialogueMusicActive")
        assertFalse("Dialogue music should deactivate after dialogue ends", activeAfterEnd)

        // Trigger persistent music via dialogue trigger
        val handleTriggerMethod = viewModel.javaClass.getDeclaredMethod("handleDialogueTrigger", String::class.java).apply {
            isAccessible = true
        }
        handleTriggerMethod.invoke(viewModel, "music_persist:gf_01_unpayable_debt")
        val persistentAfterTrigger: Boolean = getPrivateField(viewModel, "dialogueMusicPersistent")
        assertTrue("Persistent dialogue music should be flagged persistent", persistentAfterTrigger)

        // Room warp should reset persistence
        val warpMethod = viewModel.javaClass.getDeclaredMethod("warpToRoom", String::class.java,
            com.example.starborn.feature.exploration.viewmodel.ScriptedTravelStyle::class.java).apply {
            isAccessible = true
        }
        warpMethod.invoke(viewModel, "pit_nova_bunk", null)
        val persistentAfterWarp: Boolean = getPrivateField(viewModel, "dialogueMusicPersistent")
        assertFalse("Room warp should reset dialogue music persistence", persistentAfterWarp)
    }

    @Test
    fun restRespawnsAmbientRoomsButNotStoryRoomsAndMarksReencounterAsRespawned() {
        val reader = com.example.starborn.data.assets.AssetJsonReader(
            com.example.starborn.core.platform.DesktopAssetProvider(),
            com.example.starborn.core.MoshiProvider.instance
        )
        val authored = WorldAssetDataSource(reader)
        val events = com.example.starborn.data.assets.EventAssetDataSource(reader).loadEvents()
        val viewModel = createViewModel(eventDefinitions = events)
        val assets = getPrivateField<WorldAssetDataSource>(viewModel, "worldAssets")
        val allRooms = authored.loadRooms()
        val nodes = authored.loadHubNodes()
        val hubs = authored.loadHubs()
        val w1RoomIds = setOf("pit_nova_bunk", "medbay_vents", "workshop_yard")
        whenever(assets.loadRooms()).thenReturn(allRooms.filter { it.id in w1RoomIds })
        whenever(assets.loadEnemies()).thenReturn(authored.loadEnemies())
        whenever(assets.loadCharacters()).thenReturn(authored.loadCharacters())
        whenever(assets.loadHubNodes()).thenReturn(nodes)
        whenever(assets.loadHubs()).thenReturn(hubs)
        whenever(assets.loadWorlds()).thenReturn(authored.loadWorlds())

        val store = getPrivateField<GameSessionStore>(viewModel, "sessionStore")
        store.restore(
            com.example.starborn.domain.session.GameSessionState(
                worldId = "world_1",
                hubId = "hub_1_homestead",
                roomId = "pit_nova_bunk",
                playerId = "nova",
                partyMembers = listOf("nova")
            )
        )
        dispatcher.scheduler.runCurrent()

        // Mark non-encounter room state on medbay_vents, then clear both medbay_vents and workshop_yard
        store.setRoomState("medbay_vents", "visited", true)
        store.setRoomState("medbay_vents", "light_on", true)
        val roomStates = getPrivateField<MutableMap<String, MutableMap<String, Boolean>>>(viewModel, "roomStates")
        roomStates.getOrPut("medbay_vents") { mutableMapOf() }.apply {
            put("visited", true)
            put("light_on", true)
        }
        val medbayEnemies = allRooms.single { it.id == "medbay_vents" }.enemies
        viewModel.onCombatVictory(
            com.example.starborn.navigation.CombatResultPayload(
                outcome = com.example.starborn.navigation.CombatResultPayload.Outcome.VICTORY,
                enemyIds = medbayEnemies,
                roomId = "medbay_vents"
            )
        )
        viewModel.onCombatVictory(
            com.example.starborn.navigation.CombatResultPayload(
                outcome = com.example.starborn.navigation.CombatResultPayload.Outcome.VICTORY,
                enemyIds = listOf("faulted_loader"),
                roomId = "workshop_yard"
            )
        )
        dispatcher.scheduler.runCurrent()

        val roomsBeforeRest = getPrivateField<Map<String, Room>>(viewModel, "roomsById")
        assertTrue(roomsBeforeRest.getValue("medbay_vents").enemies.isEmpty())
        assertTrue(roomsBeforeRest.getValue("workshop_yard").enemies.isEmpty())

        // Rest in pit_nova_bunk
        val restMethod = ExplorationViewModel::class.java.getDeclaredMethod("handleRestParty").apply {
            isAccessible = true
        }
        restMethod.invoke(viewModel)
        dispatcher.scheduler.runCurrent()

        val roomsAfterRest = getPrivateField<Map<String, Room>>(viewModel, "roomsById")
        assertEquals(medbayEnemies, roomsAfterRest.getValue("medbay_vents").enemies)
        assertEquals(
            "Hostile patrols have regrouped across the sector.",
            viewModel.uiState.value.statusMessage
        )
        assertTrue(
            "Story encounter workshop_yard must remain cleared after rest",
            roomsAfterRest.getValue("workshop_yard").enemies.isEmpty()
        )
        val medbayFlags = store.state.value.roomStates["medbay_vents"].orEmpty()
        assertEquals(true, medbayFlags["visited"])
        assertEquals(true, medbayFlags["light_on"])
        assertEquals(
            true,
            medbayFlags[com.example.starborn.domain.movement.EnemyRespawnRules.encounterEverClearedStateKey(medbayEnemies)]
        )

        // Re-engaging medbay_vents produces a respawned EncounterDescriptor
        val buildDesc = ExplorationViewModel::class.java.getDeclaredMethod(
            "buildEncounterDescriptor",
            Room::class.java,
            List::class.java,
            String::class.java,
            Boolean::class.javaPrimitiveType,
            Boolean::class.javaPrimitiveType
        ).apply { isAccessible = true }
        val descriptor = buildDesc.invoke(
            viewModel,
            roomsAfterRest.getValue("medbay_vents"),
            medbayEnemies,
            null,
            false,
            false
        ) as com.example.starborn.domain.combat.EncounterDescriptor
        assertTrue("Re-engaging a respawned room must flag isRespawned=true", descriptor.isRespawned)
        viewModel.close()
    }

    @Test
    fun astraWorldTravelRespawnsDepartedAndDestinationWorldEnemies() {
        val reader = com.example.starborn.data.assets.AssetJsonReader(
            com.example.starborn.core.platform.DesktopAssetProvider(),
            com.example.starborn.core.MoshiProvider.instance
        )
        val authored = WorldAssetDataSource(reader)
        val events = com.example.starborn.data.assets.EventAssetDataSource(reader).loadEvents()
        val viewModel = createViewModel(eventDefinitions = events)
        val assets = getPrivateField<WorldAssetDataSource>(viewModel, "worldAssets")
        val allRooms = authored.loadRooms()
        val nodes = authored.loadHubNodes()
        val hubs = authored.loadHubs()
        whenever(assets.loadRooms()).thenReturn(allRooms)
        whenever(assets.loadEnemies()).thenReturn(authored.loadEnemies())
        whenever(assets.loadEnemyMovement()).thenReturn(authored.loadEnemyMovement())
        whenever(assets.loadHubNodes()).thenReturn(nodes)
        whenever(assets.loadHubs()).thenReturn(hubs)
        whenever(assets.loadWorlds()).thenReturn(authored.loadWorlds())

        val medbayEnemies = allRooms.single { it.id == "medbay_vents" }.enemies
        val clearedMedbayKey = com.example.starborn.domain.movement.EnemyRespawnRules.encounterClearedStateKey(medbayEnemies)
        val store = getPrivateField<GameSessionStore>(viewModel, "sessionStore")
        store.restore(
            com.example.starborn.domain.session.GameSessionState(
                worldId = "world_astra",
                hubId = "hub_astra",
                roomId = "astra_bridge",
                completedQuests = setOf("w1_mq05", "w2_mq05"),
                completedMilestones = setOf("ms_w2_mq05_complete"),
                astraReturnWorldId = "world_3",
                astraReturnHubId = "hub_5_lower_city",
                astraReturnRoomId = "spire_sewers_landing",
                roomStates = mapOf("medbay_vents" to mapOf(clearedMedbayKey to true))
            )
        )
        dispatcher.scheduler.runCurrent()

        val movement = requireNotNull(
            getPrivateField<com.example.starborn.domain.movement.EnemyMovementManager?>(viewModel, "enemyMovementManager")
        )
        movement.markDefeated("w3_exec_security_patrol")
        movement.markDefeated("spire_rooftop_assassin")

        // Travel from World 3 to World 1 via Astra bridge (uses runCurrent/advanceTimeBy since movement loop is active)
        viewModel.travelToWorldFromAstra("world_1", "hub_1_homestead", "pit_L1_landing", "pit")
        dispatcher.scheduler.advanceTimeBy(2_000)
        dispatcher.scheduler.runCurrent()

        val roomsAfterTravel = getPrivateField<Map<String, Room>>(viewModel, "roomsById")
        assertEquals(medbayEnemies, roomsAfterTravel.getValue("medbay_vents").enemies)
        assertFalse(
            "World 3 ambient patrol should respawn when departing World 3",
            movement.stateSnapshot().getValue("w3_exec_security_patrol").defeated
        )
        assertTrue(
            "Unique rooftop assassin must remain permanently defeated",
            movement.stateSnapshot().getValue("spire_rooftop_assassin").defeated
        )
        viewModel.close()
    }

    private val encounterAssets by lazy {
        WorldAssetDataSource(com.example.starborn.data.assets.AssetJsonReader(
            com.example.starborn.core.platform.DesktopAssetProvider(),
            com.example.starborn.core.MoshiProvider.instance
        ))
    }

    private fun authoredEncounterRoom(
        roomId: String,
        events: Set<String> = emptySet(),
        party: EnemyMovementParty? = null
    ): ExplorationViewModel {
        val authored = encounterAssets
        val vm = createViewModel(initialSession = GameSessionState(
            roomId = roomId, activeQuests = setOfNotNull(party?.requiresActiveQuest),
            completedMilestones = setOfNotNull(party?.requiresMilestone ?: "ms_w1_mq03_complete"),
            completedEvents = events
        ))
        val assets = getPrivateField<WorldAssetDataSource>(vm, "worldAssets")
        whenever(assets.loadRooms()).thenReturn(authored.loadRooms())
        whenever(assets.loadEnemies()).thenReturn(authored.loadEnemies())
        whenever(assets.loadEnemyMovement()).thenReturn(authored.loadEnemyMovement())
        whenever(assets.loadHubNodes()).thenReturn(authored.loadHubNodes())
        whenever(assets.loadHubs()).thenReturn(authored.loadHubs())
        whenever(assets.loadWorlds()).thenReturn(authored.loadWorlds())
        return vm
    }

    @Test
    fun everyCampaignPatrolClearsExactlyOnceEvenWhenCombatLosesItsPartyId() {
        val parties = encounterAssets.loadEnemyMovement().parties.filterNot { it.id.startsWith("debug") }
        assertTrue(parties.isNotEmpty())
        val duplicates = mutableListOf<String>()
        for (party in parties) {
            val vm = authoredEncounterRoom(party.startRoom, party = party)
            try {
                dispatcher.scheduler.runCurrent()
                val store = getPrivateField<GameSessionStore>(vm, "sessionStore")
                val before = vm.uiState.value.visualEnemyParties
                val id = "moving_${party.id}"
                assertEquals(party.id, vm.uiState.value.enemies.sorted(), before.flatMap { it.enemies }.sorted())
                assertTrue(party.id, before.any { it.id == id })
                vm.engageEnemy(party.enemies.first())
                assertTrue(party.id, store.state.value.pendingBattleJson.contains(party.id))
                vm.onCombatVictory(CombatResultPayload(CombatResultPayload.Outcome.VICTORY,
                    enemyIds = party.enemies, roomId = party.startRoom))
                assertEquals(party.id, true, store.state.value.enemyPartyStates[party.id]?.defeated)
                val after = vm.uiState.value.visualEnemyParties
                assertEquals(party.id, before.filterNot { it.id == id }, after)
                assertTrue(party.id, store.state.value.pendingBattleJson.isBlank())
                if (party.replacesStaticEncounter && after.any { it.enemies.sorted() == party.enemies.sorted() }) {
                    duplicates.add(party.id)
                }
            } finally { vm.close() }
        }
        assertEquals(emptyList<String>(), duplicates)
    }

    @Test
    fun initialStaticEncountersClearTheirOwnFormationAcrossCampaignRooms() {
        val rooms = encounterAssets.loadRooms().filterNot { it.id.startsWith("debug") }
            .filter { !it.enemyParties.isNullOrEmpty() || !it.enemies.isNullOrEmpty() }
        assertTrue(rooms.isNotEmpty())
        for (room in rooms) {
            val vm = authoredEncounterRoom(room.id)
            try {
                dispatcher.scheduler.runCurrent()
                val formations = vm.uiState.value.visualEnemyParties.filter { it.id.startsWith("static_") }
                assertTrue(room.id, formations.isNotEmpty())
                for (formation in formations) {
                    vm.onCombatVictory(CombatResultPayload(CombatResultPayload.Outcome.VICTORY,
                        enemyIds = formation.enemies, roomId = room.id))
                    val after = vm.uiState.value.visualEnemyParties
                    assertFalse(room.id, after.any { it.enemies == formation.enemies })
                    assertEquals(room.id, after.flatMap { it.enemies }.sorted(), vm.uiState.value.enemies.sorted())
                    // A later wave can legitimately contain another copy of the same enemy type.
                    val store = getPrivateField<GameSessionStore>(vm, "sessionStore")
                    for (gone in formation.enemies - vm.uiState.value.enemies.toSet()) {
                        vm.engageEnemy(gone)
                        assertTrue(room.id, store.state.value.pendingBattleJson.isBlank())
                    }
                }
            } finally { vm.close() }
        }
    }

    @Test
    fun lockdownVictoryRecoversMissingPartyFromArmedEncounter() {
        val vm = authoredEncounterRoom("launch_access")
        try {
            dispatcher.scheduler.runCurrent()
            val store = getPrivateField<GameSessionStore>(vm, "sessionStore")
            val sweep = "w1_launch_access_sweep"
            vm.engageEnemy("echo_borer")
            assertTrue(store.state.value.pendingBattleJson.contains(sweep))
            vm.onCombatVictory(CombatResultPayload(CombatResultPayload.Outcome.VICTORY,
                enemyIds = listOf("siren_skimmer", "echo_borer"), roomId = "launch_access"))
            assertEquals(true, store.state.value.enemyPartyStates[sweep]?.defeated)
            assertTrue(vm.uiState.value.enemies.isEmpty())
            assertTrue(vm.uiState.value.visualEnemyParties.isEmpty())
            assertNull(vm.uiState.value.enemyAggression)
            vm.engageEnemy("echo_borer")
            assertTrue(store.state.value.pendingBattleJson.isBlank())
        } finally { vm.close() }
    }

    @Test
    fun liftVictoryDeliveredBeforeRoomsLoadStillClearsTheBulwark() {
        val vm = authoredEncounterRoom("launch_lift")
        try {
            assertTrue(vm.uiState.value.isLoading)
            vm.onCombatVictory(CombatResultPayload(CombatResultPayload.Outcome.VICTORY,
                enemyIds = listOf("acoustic_bulwark", "resonance_buoy"), roomId = "launch_lift"))
            dispatcher.scheduler.runCurrent()
            assertEquals("launch_lift", vm.uiState.value.currentRoom?.id)
            assertTrue(vm.uiState.value.enemies.isEmpty())
            assertTrue(vm.uiState.value.visualEnemyParties.isEmpty())
        } finally { vm.close() }
    }

    @Test
    fun liftQuestVictoryRepairsMissingClearOnLoadAndIgnoresLateTaps() {
        val vm = authoredEncounterRoom("launch_lift", setOf("w1_mq04_gauntlet_victory"))
        try {
            dispatcher.scheduler.runCurrent()
            assertTrue(vm.uiState.value.visualEnemyParties.isEmpty())
            vm.engageEnemy("acoustic_bulwark")
            assertTrue(getPrivateField<GameSessionStore>(vm, "sessionStore").state.value.pendingBattleJson.isBlank())
        } finally { vm.close() }
    }

    @Test
    fun defeatingMovingPatrolRemovesVisualPartyImmediatelyWithoutLinger() {
        val reader = com.example.starborn.data.assets.AssetJsonReader(
            com.example.starborn.core.platform.DesktopAssetProvider(),
            com.example.starborn.core.MoshiProvider.instance
        )
        val authored = WorldAssetDataSource(reader)
        val viewModel = createViewModel(
            eventDefinitions = com.example.starborn.data.assets.EventAssetDataSource(reader).loadEvents()
        )
        val assets = getPrivateField<WorldAssetDataSource>(viewModel, "worldAssets")
        val catalog = requireNotNull(authored.loadEnemyMovement())
        val execPatrol = catalog.parties.single { it.id == "w3_exec_security_patrol" }
        whenever(assets.loadRooms()).thenReturn(authored.loadRooms())
        whenever(assets.loadEnemies()).thenReturn(authored.loadEnemies())
        whenever(assets.loadEnemyMovement()).thenReturn(catalog)
        whenever(assets.loadHubNodes()).thenReturn(authored.loadHubNodes())
        whenever(assets.loadHubs()).thenReturn(authored.loadHubs())
        whenever(assets.loadWorlds()).thenReturn(authored.loadWorlds())

        val store = getPrivateField<GameSessionStore>(viewModel, "sessionStore")
        store.restore(
            com.example.starborn.domain.session.GameSessionState(
                worldId = "world_3",
                hubId = "hub_5_lower_city",
                roomId = execPatrol.startRoom
            )
        )
        dispatcher.scheduler.runCurrent()

        assertTrue(
            "Patrol should be visible before victory",
            viewModel.uiState.value.visualEnemyParties.any { it.id == "moving_${execPatrol.id}" }
        )

        viewModel.onCombatVictory(
            com.example.starborn.navigation.CombatResultPayload(
                outcome = com.example.starborn.navigation.CombatResultPayload.Outcome.VICTORY,
                enemyIds = execPatrol.enemies,
                sourcePartyId = execPatrol.id,
                roomId = execPatrol.startRoom
            )
        )
        dispatcher.scheduler.runCurrent()

        assertFalse(
            "Defeated moving patrol must vanish immediately without lingering 1s",
            viewModel.uiState.value.visualEnemyParties.any { it.id == "moving_${execPatrol.id}" }
        )
        viewModel.close()
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> getPrivateField(target: Any, name: String): T {
        val field = target.javaClass.getDeclaredField(name).apply { isAccessible = true }
        return field.get(target) as T
    }
}
