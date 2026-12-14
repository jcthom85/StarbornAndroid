package com.example.starborn.domain.combat

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.data.assets.ThemeAssetDataSource
import com.example.starborn.data.assets.ThemeStyleAssetDataSource
import com.example.starborn.data.assets.WorldAssetDataSource
import com.example.starborn.data.repository.ThemeRepository
import com.example.starborn.domain.audio.AudioBindings
import com.example.starborn.domain.audio.AudioRouter
import com.example.starborn.domain.inventory.InventoryService
import com.example.starborn.domain.inventory.ItemCatalog
import com.example.starborn.domain.leveling.LevelingManager
import com.example.starborn.domain.model.Item
import com.example.starborn.domain.model.Room
import com.example.starborn.domain.movement.EnemyMovementCatalog
import com.example.starborn.domain.movement.EnemyMovementManager
import com.example.starborn.domain.movement.EnemyMovementParty
import com.example.starborn.domain.movement.EnemyMovementZone
import com.example.starborn.domain.session.ActiveMealBuff
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.domain.session.GameSessionStore
import com.example.starborn.domain.theme.EnvironmentThemeManager
import com.example.starborn.feature.combat.viewmodel.CombatController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CombatRetreatTest {

    private val dispatcher = StandardTestDispatcher()
    private val reader by lazy { AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance) }
    private val assets by lazy { WorldAssetDataSource(reader) }
    private val enemiesById by lazy { assets.loadEnemies().associateBy { it.id } }

    @Before
    fun setup() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun cleanup() {
        Dispatchers.resetMain()
    }

    private fun createController(
        enemyIds: List<String>,
        state: GameSessionState
    ): Triple<CombatController, GameSessionStore, InventoryService> {
        val store = GameSessionStore().apply { restore(state) }
        val items = reader.readList<Item>("items.json").associateBy { it.id }
        val catalog = object : ItemCatalog {
            override fun load() = Unit
            override fun findItem(idOrAlias: String) = items[idOrAlias]
        }
        val inventory = InventoryService(catalog).apply {
            loadItems()
            restore(state.inventory)
        }
        val registry = StatusRegistry(assets.loadStatuses())
        val themes = ThemeRepository(ThemeAssetDataSource(reader), ThemeStyleAssetDataSource(reader))
        val controller = CombatController(
            worldAssets = assets,
            combatEngine = CombatEngine(statusRegistry = registry),
            statusRegistry = registry,
            sessionStore = store,
            inventoryService = inventory,
            itemCatalog = catalog,
            levelingManager = LevelingManager(requireNotNull(assets.loadLevelingData())),
            progressionData = requireNotNull(assets.loadProgressionData()),
            audioRouter = AudioRouter(AudioBindings()),
            themeRepository = themes,
            environmentThemeManager = EnvironmentThemeManager(themes),
            encounterCoordinator = EncounterCoordinator(),
            enemyIds = enemyIds,
            tutorialsEnabled = false,
            elapsedRealtime = { dispatcher.scheduler.currentTime },
            random = SeededCombatRandom(7)
        )
        return Triple(controller, store, inventory)
    }

    private fun makePlayerTurnReady(controller: CombatController, actorId: String = "nova") {
        val awaitingField = CombatController::class.java.getDeclaredField("_awaitingAction").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val flow = awaitingField.get(controller) as kotlinx.coroutines.flow.MutableStateFlow<String?>
        flow.value = actorId
    }

    @Test
    fun policyHandlesStandardBossCrucibleSimulationTutorialAndFinalClimax() {
        val standard = CombatRetreatRules.evaluate(
            roomId = "medbay_vents",
            enemyIds = listOf("siren_skimmer"),
            enemies = listOf(requireNotNull(enemiesById["siren_skimmer"])),
            tutorialAllowsRetreat = true
        )
        assertTrue(standard.allowed)
        assertTrue(standard.requiresConfirmation)
        assertEquals("Retreat", standard.label)
        assertFalse(standard.isSimulation)

        val boss = CombatRetreatRules.evaluate(
            roomId = "launch_bay",
            enemyIds = listOf("the_iron_warden"),
            enemies = listOf(requireNotNull(enemiesById["the_iron_warden"])),
            tutorialAllowsRetreat = true
        )
        assertTrue(boss.allowed)
        assertTrue(boss.requiresConfirmation)
        assertTrue(boss.confirmTitle.contains("Boss", ignoreCase = true))

        val crucible = CombatRetreatRules.evaluate(
            roomId = CombatRetreatRules.CRUCIBLE_ARENA_ROOM_ID,
            enemyIds = listOf("crucible_champion"),
            enemies = listOf(requireNotNull(enemiesById["crucible_champion"])),
            tutorialAllowsRetreat = true
        )
        assertTrue(crucible.allowed)
        assertTrue(crucible.confirmTitle.contains("Crucible", ignoreCase = true))

        val sim = CombatRetreatRules.evaluate(
            roomId = CombatRetreatRules.SIMULATION_DECK_ROOM_ID,
            enemyIds = listOf("ascended_god"),
            enemies = listOf(requireNotNull(enemiesById["ascended_god"])),
            tutorialAllowsRetreat = true
        )
        assertTrue(sim.allowed)
        assertTrue(sim.isSimulation)
        assertTrue(sim.canTriggerFromPauseAnytime)
        assertEquals("End Simulation", sim.label)

        val finalClimax = CombatRetreatRules.evaluate(
            roomId = "source_center",
            enemyIds = listOf("ascended_god"),
            enemies = listOf(requireNotNull(enemiesById["ascended_god"])),
            tutorialAllowsRetreat = true
        )
        assertFalse(finalClimax.allowed)
        assertNotNull(finalClimax.unavailableReason)

        val tutorial = CombatRetreatRules.evaluate(
            roomId = "workshop_yard",
            enemyIds = listOf("faulted_loader"),
            enemies = listOf(requireNotNull(enemiesById["faulted_loader"])),
            tutorialAllowsRetreat = false
        )
        assertFalse(tutorial.allowed)
        assertNotNull(tutorial.unavailableReason)
    }

    @Test
    fun retreatPersistsConsumedInventoryAndDecrementsMealBuffInNormalCombat() {
        val state = GameSessionState(
            worldId = "world_1",
            roomId = "medbay_vents",
            playerId = "nova",
            playerLevel = 3,
            partyMembers = listOf("nova"),
            partyMemberLevels = mapOf("nova" to 3),
            inventory = mapOf("medkit" to 2),
            activeMealBuff = ActiveMealBuff(
                recipeId = "stew",
                recipeName = "Hearty Stew",
                remainingEncounters = 3
            )
        )
        val (controller, store, inventory) = createController(listOf("siren_skimmer"), state)
        makePlayerTurnReady(controller)

        // Consume one medkit during combat, then retreat
        assertNotNull(inventory.useItem("medkit"))
        controller.attemptRetreat()

        assertEquals(CombatOutcome.Retreat, controller.combatState?.outcome)
        assertEquals(1, store.state.value.inventory["medkit"])
        assertEquals(2, store.state.value.activeMealBuff?.remainingEncounters)
        controller.close()
    }

    @Test
    fun simulationDeckExitWorksWithoutTurnAndPreservesRealHpSuppliesAndMealBuff() {
        val state = GameSessionState(
            worldId = "world_astra",
            roomId = CombatRetreatRules.SIMULATION_DECK_ROOM_ID,
            playerId = "nova",
            playerLevel = 8,
            partyMembers = listOf("nova"),
            partyMemberLevels = mapOf("nova" to 8),
            partyMemberHp = mapOf("nova" to 120),
            inventory = mapOf("medkit" to 3),
            activeMealBuff = ActiveMealBuff(
                recipeId = "stew",
                recipeName = "Hearty Stew",
                remainingEncounters = 2
            )
        )
        val (controller, store, inventory) = createController(listOf("the_iron_warden"), state)
        // Consume a medkit during VR simulation and end simulation WITHOUT waiting for an ATB turn
        assertNotNull(inventory.useItem("medkit"))
        assertEquals(2, inventory.snapshot()["medkit"])

        controller.attemptRetreat(allowWithoutTurn = true)

        assertEquals(CombatOutcome.Retreat, controller.combatState?.outcome)
        assertEquals(3, inventory.snapshot()["medkit"])
        assertEquals(3, store.state.value.inventory["medkit"])
        assertEquals(120, store.state.value.partyMemberHp["nova"])
        assertEquals(2, store.state.value.activeMealBuff?.remainingEncounters)
        controller.close()
    }

    @Test
    fun finalClimaxBlocksRetreatAndAscendedValeRetreatNeverPersistsZeroHp() {
        val climaxState = GameSessionState(
            worldId = "world_6",
            roomId = "source_center",
            playerId = "nova",
            playerLevel = 12,
            partyMembers = listOf("nova"),
            partyMemberLevels = mapOf("nova" to 12)
        )
        val (climaxController, _, _) = createController(listOf("ascended_god"), climaxState)
        makePlayerTurnReady(climaxController)
        climaxController.attemptRetreat()
        assertNull("The Silence must not allow retreat", climaxController.combatState?.outcome)
        climaxController.close()

        val valeState = climaxState.copy(partyMembers = listOf("nova", "zeke"), partyMemberLevels = mapOf("nova" to 12, "zeke" to 12))
        val (valeController, valeStore, _) = createController(listOf("ascended_vale"), valeState)
        // Knock zeke to 0 HP in combat state, then retreat with nova
        val stateField = CombatController::class.java.getDeclaredField("_state").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val stateFlow = stateField.get(valeController) as kotlinx.coroutines.flow.MutableStateFlow<CombatState?>
        val cur = requireNotNull(stateFlow.value)
        stateFlow.value = cur.copy(
            combatants = cur.combatants + ("zeke" to cur.combatants.getValue("zeke").copy(hp = 0))
        )
        makePlayerTurnReady(valeController, "nova")
        valeController.attemptRetreat()

        assertEquals(CombatOutcome.Retreat, valeController.combatState?.outcome)
        assertTrue(
            "Downed ally must be floored to at least 1 HP on retreat from Ascended Vale",
            (valeStore.state.value.partyMemberHp["zeke"] ?: 0) >= 1
        )
        valeController.close()
    }

    @Test
    fun retreatGraceInRoomProtectsAgainstAllActivePatrolsInSameRoom() {
        val rooms = listOf(
            Room(
                id = "corridor",
                env = "mines",
                title = "Corridor",
                backgroundImage = "",
                description = "",
                npcs = emptyList(),
                items = emptyList(),
                enemies = emptyList(),
                connections = mapOf("east" to "shaft"),
                pos = listOf(0, 0),
                state = emptyMap(),
                actions = emptyList()
            ),
            Room(
                id = "shaft",
                env = "mines",
                title = "Shaft",
                backgroundImage = "",
                description = "",
                npcs = emptyList(),
                items = emptyList(),
                enemies = emptyList(),
                connections = mapOf("west" to "corridor"),
                pos = listOf(1, 0),
                state = emptyMap(),
                actions = emptyList()
            )
        )
        val catalog = EnemyMovementCatalog(
            zones = listOf(EnemyMovementZone("z", listOf("corridor", "shaft"))),
            parties = listOf(
                EnemyMovementParty(
                    id = "patrol_a",
                    zoneId = "z",
                    enemies = listOf("echo_borer"),
                    startRoom = "corridor",
                    route = listOf("corridor", "shaft"),
                    behavior = "patrol",
                    aggression = "aggressive",
                    engageDelaySeconds = 5
                ),
                EnemyMovementParty(
                    id = "patrol_b",
                    zoneId = "z",
                    enemies = listOf("siren_skimmer"),
                    startRoom = "corridor",
                    route = listOf("corridor", "shaft"),
                    behavior = "patrol",
                    aggression = "aggressive",
                    engageDelaySeconds = 5
                )
            )
        )
        val session = GameSessionState(roomId = "corridor")
        val manager = EnemyMovementManager(catalog, rooms)
        manager.restore(emptyMap(), session)

        // Both patrols are aggressive in corridor; retreating grants grace to BOTH
        manager.applyRetreatGraceInRoom("corridor", session, extraPartyId = "patrol_a", durationMs = 15_000L)

        val tick = manager.tick(10_000L, "corridor", session)
        assertNull("Neither patrol in the room should aggro during retreat grace", tick.aggression)
        assertNull(tick.autoEngagePartyId)
        assertEquals(5_000L, tick.states.getValue("patrol_a").retreatGraceRemainingMs)
        assertEquals(5_000L, tick.states.getValue("patrol_b").retreatGraceRemainingMs)
    }
}
