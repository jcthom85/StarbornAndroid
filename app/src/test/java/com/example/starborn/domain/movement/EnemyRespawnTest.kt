package com.example.starborn.domain.movement

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.data.assets.ThemeAssetDataSource
import com.example.starborn.data.assets.ThemeStyleAssetDataSource
import com.example.starborn.data.assets.WorldAssetDataSource
import com.example.starborn.data.repository.ThemeRepository
import com.example.starborn.domain.audio.AudioBindings
import com.example.starborn.domain.audio.AudioRouter
import com.example.starborn.domain.combat.CombatEngine
import com.example.starborn.domain.combat.CombatReward
import com.example.starborn.domain.combat.EncounterCoordinator
import com.example.starborn.domain.combat.EncounterDescriptor
import com.example.starborn.domain.combat.EncounterEnemyInstance
import com.example.starborn.domain.combat.SeededCombatRandom
import com.example.starborn.domain.combat.StatusRegistry
import com.example.starborn.domain.inventory.InventoryService
import com.example.starborn.domain.inventory.ItemCatalog
import com.example.starborn.domain.leveling.LevelingManager
import com.example.starborn.domain.model.Drop
import com.example.starborn.domain.model.GameEvent
import com.example.starborn.domain.model.Item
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EnemyRespawnTest {

    private val dispatcher = StandardTestDispatcher()
    private val reader by lazy { AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance) }
    private val assets by lazy { WorldAssetDataSource(reader) }
    private val events by lazy { reader.readList<GameEvent>("events.json") }

    @Before
    fun setup() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun cleanup() {
        Dispatchers.resetMain()
    }

    @Test
    fun realCatalogClassifiesAmbientBossStoryAndUniqueRoomsCorrectly() {
        val roomsById = assets.loadRooms().associateBy { it.id }
        val enemiesById = assets.loadEnemies().associateBy { it.id }

        fun staticEnemyIds(roomId: String): List<String> {
            val room = requireNotNull(roomsById[roomId]) { "Missing room $roomId" }
            val parties = room.enemyParties
            return if (!parties.isNullOrEmpty()) parties.flatten() else room.enemies
        }

        // Standard + elite ambient rooms MUST respawn
        val shouldRespawnRooms = listOf(
            "medbay_vents",
            "server_aisle1",
            "sector9_canopy",
            "sector9_foyer_left_gallery",
            "spire_archive_vault",
            "spire_sewers_scale_01",
            "foundry_waste_intake",
            "foundry_power_core",
            "deep_throne_room",
            "source_spire_thought_node_scale_01"
        )
        shouldRespawnRooms.forEach { roomId ->
            val room = requireNotNull(roomsById[roomId])
            assertTrue(
                "Expected ambient room $roomId to be respawnable",
                EnemyRespawnRules.isStaticEncounterRespawnable(room, staticEnemyIds(roomId), enemiesById, events)
            )
        }

        // Bosses, story/event encounters, unique guardians, and Astra docks MUST NOT respawn
        val mustNotRespawnRooms = listOf(
            "workshop_yard",
            "admin_security",
            "mine_checkpoint",
            "launch_lift",
            "launch_bay",
            "sector9_canopy_ridge",
            "spire_landing_pad_roof",
            "foundry_titan_dock",
            "foundry_crucible_arena",
            "orbital_executive_dock",
            "orbital_security_hub",
            "deep_firewall_gamma",
            "deep_anchor_chamber",
            "deep_throne_room_scale_04",
            "deep_tear",
            "source_zeke_review_loop",
            "source_spire_arena",
            "source_center"
        )
        mustNotRespawnRooms.forEach { roomId ->
            val room = requireNotNull(roomsById[roomId])
            assertFalse(
                "Expected protected room $roomId NOT to respawn",
                EnemyRespawnRules.isStaticEncounterRespawnable(room, staticEnemyIds(roomId), enemiesById, events)
            )
        }
    }

    @Test
    fun realCatalogClassifiesMovementPartiesCorrectly() {
        val catalog = requireNotNull(assets.loadEnemyMovement())
        val partiesById = catalog.parties.associateBy { it.id }
        val enemiesById = assets.loadEnemies().associateBy { it.id }

        val shouldRespawnParties = listOf(
            "w1_launch_access_sweep",
            "w2_wilds_hound_patrol",
            "w2_facility_sentinel_patrol",
            "w3_exec_security_patrol",
            "w4_waste_intake_patrol",
            "w4_conditioning_phantom_patrol",
            "w5_security_precinct_patrol",
            "w5_throne_lockdown_patrol",
            "w6_echo_mines_shadow_patrol",
            "w6_spire_thought_guard"
        )
        shouldRespawnParties.forEach { partyId ->
            val party = requireNotNull(partiesById[partyId])
            assertTrue(
                "Expected movement party $partyId to be respawnable",
                EnemyRespawnRules.isMovementPartyRespawnable(party, enemiesById, events)
            )
        }

        val mustNotRespawnParties = listOf(
            "spire_rooftop_assassin",
            "w1_deep_mine_pressure_patrol",
            "w1_mine_alpha_borers",
            "debug_patrol_2"
        )
        mustNotRespawnParties.forEach { partyId ->
            val party = requireNotNull(partiesById[partyId])
            assertFalse(
                "Expected movement party $partyId NOT to respawn",
                EnemyRespawnRules.isMovementPartyRespawnable(party, enemiesById, events)
            )
        }
    }

    @Test
    fun movementManagerRespawnsOnlyEligibleDefeatedPartiesInTargetWorldAndExcludesCurrentRoom() {
        val catalog = requireNotNull(assets.loadEnemyMovement())
        val rooms = assets.loadRooms()
        val enemiesById = assets.loadEnemies().associateBy { it.id }
        val manager = EnemyMovementManager(catalog, rooms)
        val session = GameSessionState(
            worldId = "world_3",
            completedMilestones = setOf("ms_w2_mq01_complete")
        )
        manager.restore(emptyMap(), session)

        val execPatrol = requireNotNull(manager.party("w3_exec_security_patrol"))
        val assassin = requireNotNull(manager.party("spire_rooftop_assassin"))
        val w2Patrol = requireNotNull(manager.party("w2_wilds_hound_patrol"))

        manager.tick(execPatrol.moveIntervalSeconds * 1_000L, null, session)
        manager.markDefeated(execPatrol.id)
        manager.markDefeated(assassin.id)
        manager.markDefeated(w2Patrol.id)

        val w3Rooms = setOf(execPatrol.startRoom, assassin.startRoom) + execPatrol.route + assassin.route

        val blockedByCurrentRoom = manager.respawnDefeatedParties(
            session = session,
            allowedRooms = w3Rooms,
            excludeRoomId = execPatrol.startRoom
        ) { party -> EnemyRespawnRules.isMovementPartyRespawnable(party, enemiesById, events) }
        assertTrue(blockedByCurrentRoom.isEmpty())
        assertTrue(manager.stateSnapshot().getValue(execPatrol.id).defeated)

        val respawned = manager.respawnDefeatedParties(
            session = session,
            allowedRooms = w3Rooms,
            excludeRoomId = "spire_sewers_landing"
        ) { party -> EnemyRespawnRules.isMovementPartyRespawnable(party, enemiesById, events) }

        assertEquals(listOf(execPatrol.id), respawned.map { it.id })
        val execState = manager.stateSnapshot().getValue(execPatrol.id)
        assertFalse(execState.defeated)
        assertEquals(execPatrol.startRoom, execState.roomId)
        assertTrue(manager.stateSnapshot().getValue(assassin.id).defeated)
        assertTrue(manager.stateSnapshot().getValue(w2Patrol.id).defeated)
    }

    @Test
    fun softWorldLevelXpTaperAppliesOnlyToOverLeveledRespawnedFights() {
        assertEquals(100, EnemyRespawnRules.scaleRespawnXp(100, "world_1", partyAverageLevel = 12, isRespawned = false))
        assertEquals(100, EnemyRespawnRules.scaleRespawnXp(100, "world_1", partyAverageLevel = 4, isRespawned = true))
        assertEquals(100, EnemyRespawnRules.scaleRespawnXp(100, "world_1", partyAverageLevel = 5, isRespawned = true))
        assertEquals(50, EnemyRespawnRules.scaleRespawnXp(100, "world_1", partyAverageLevel = 6, isRespawned = true))
        assertEquals(25, EnemyRespawnRules.scaleRespawnXp(100, "world_1", partyAverageLevel = 7, isRespawned = true))
        assertEquals(25, EnemyRespawnRules.scaleRespawnXp(100, "world_1", partyAverageLevel = 12, isRespawned = true))
        assertEquals(1, EnemyRespawnRules.scaleRespawnXp(2, "world_1", partyAverageLevel = 12, isRespawned = true))
    }

    @Test
    fun sessionStoreRemovesOnlyClearedEncounterKeysAndPreservesOtherRoomStates() {
        val store = GameSessionStore()
        val clearedKey = EnemyRespawnRules.encounterClearedStateKey(listOf("siren_skimmer"))
        val everKey = EnemyRespawnRules.encounterEverClearedStateKey(listOf("siren_skimmer"))

        store.setRoomState("medbay_vents", "visited", true)
        store.setRoomState("medbay_vents", "light_on", true)
        store.setRoomState("medbay_vents", clearedKey, true)
        store.setRoomState("medbay_vents", everKey, true)

        store.removeRoomStateKeys("medbay_vents", setOf(clearedKey))

        val roomFlags = store.state.value.roomStates["medbay_vents"].orEmpty()
        assertFalse(clearedKey in roomFlags)
        assertEquals(true, roomFlags["visited"])
        assertEquals(true, roomFlags["light_on"])
        assertEquals(true, roomFlags[everKey])
    }

    @Test
    fun respawnedCombatTapersXpKeepsCreditsAndSkipsOneTimeExtraDrops() {
        val items = reader.readList<Item>("items.json").associateBy { it.id }
        val catalog = object : ItemCatalog {
            override fun load() = Unit
            override fun findItem(idOrAlias: String) = items[idOrAlias]
        }
        val registry = StatusRegistry(assets.loadStatuses())
        val themes = ThemeRepository(ThemeAssetDataSource(reader), ThemeStyleAssetDataSource(reader))
        val levelingManager = LevelingManager(requireNotNull(assets.loadLevelingData()))
        val progressionData = requireNotNull(assets.loadProgressionData())

        fun computeVictoryReward(isRespawned: Boolean, partyLevel: Int): CombatReward {
            val state = GameSessionState(
                worldId = "world_2",
                roomId = "sector9_canopy",
                playerId = "nova",
                playerLevel = partyLevel,
                partyMembers = listOf("nova"),
                partyMemberLevels = mapOf("nova" to partyLevel)
            )
            val store = GameSessionStore().apply { restore(state) }
            val coordinator = EncounterCoordinator().apply {
                setPendingEncounter(
                    EncounterDescriptor(
                        enemies = listOf(
                            EncounterEnemyInstance(
                                enemyId = "spore_spitter",
                                extraDrops = listOf(Drop(id = "stability_gyro_mod", chance = 1.0, quantity = 1))
                            )
                        ),
                        isRespawned = isRespawned
                    )
                )
            }
            val controller = CombatController(
                worldAssets = assets,
                combatEngine = CombatEngine(statusRegistry = registry),
                statusRegistry = registry,
                sessionStore = store,
                inventoryService = InventoryService(catalog).apply { loadItems() },
                itemCatalog = catalog,
                levelingManager = levelingManager,
                progressionData = progressionData,
                audioRouter = AudioRouter(AudioBindings()),
                themeRepository = themes,
                environmentThemeManager = EnvironmentThemeManager(themes),
                encounterCoordinator = coordinator,
                enemyIds = listOf("spore_spitter"),
                tutorialsEnabled = false,
                elapsedRealtime = { dispatcher.scheduler.currentTime },
                random = SeededCombatRandom(42)
            )
            val method = CombatController::class.java.getDeclaredMethod("victoryReward")
            method.isAccessible = true
            val reward = method.invoke(controller) as CombatReward
            controller.close()
            return reward
        }

        val firstClear = computeVictoryReward(isRespawned = false, partyLevel = 8)
        val respawnedAtLevel = computeVictoryReward(isRespawned = true, partyLevel = 6)
        val respawnedOverLeveled = computeVictoryReward(isRespawned = true, partyLevel = 8)

        assertTrue(firstClear.drops.any { it.itemId == "stability_gyro_mod" })
        assertEquals(firstClear.xp, respawnedAtLevel.xp)
        assertEquals(firstClear.credits, respawnedAtLevel.credits)
        assertFalse(respawnedAtLevel.drops.any { it.itemId == "stability_gyro_mod" })

        assertEquals(
            EnemyRespawnRules.scaleRespawnXp(firstClear.xp, "world_2", 8, isRespawned = true),
            respawnedOverLeveled.xp
        )
        assertEquals(firstClear.credits, respawnedOverLeveled.credits)
        assertFalse(respawnedOverLeveled.drops.any { it.itemId == "stability_gyro_mod" })

        // Non-empty overrideDrops (e.g., quench_mite crafting loot) still drop on respawn,
        // while empty overrideDrops + extraDrops (riot_guard's gh0st_splitter_edge) fall back to base enemy.drops.
        val quenchState = GameSessionState(
            worldId = "world_4",
            roomId = "foundry_service_airlock",
            playerId = "nova",
            playerLevel = 9,
            partyMembers = listOf("nova"),
            partyMemberLevels = mapOf("nova" to 9)
        )
        val quenchStore = GameSessionStore().apply { restore(quenchState) }
        val quenchCoordinator = EncounterCoordinator().apply {
            setPendingEncounter(
                EncounterDescriptor(
                    enemies = listOf(
                        EncounterEnemyInstance(
                            enemyId = "quench_mite",
                            overrideDrops = listOf(Drop(id = "scrap_metal", chance = 1.0, quantity = 1)),
                            extraDrops = listOf(Drop(id = "gh0st_splitter_edge", chance = 1.0, quantity = 1))
                        )
                    ),
                    isRespawned = true
                )
            )
        }
        val quenchController = CombatController(
            worldAssets = assets,
            combatEngine = CombatEngine(statusRegistry = registry),
            statusRegistry = registry,
            sessionStore = quenchStore,
            inventoryService = InventoryService(catalog).apply { loadItems() },
            itemCatalog = catalog,
            levelingManager = levelingManager,
            progressionData = progressionData,
            audioRouter = AudioRouter(AudioBindings()),
            themeRepository = themes,
            environmentThemeManager = EnvironmentThemeManager(themes),
            encounterCoordinator = quenchCoordinator,
            enemyIds = listOf("quench_mite"),
            tutorialsEnabled = false,
            elapsedRealtime = { dispatcher.scheduler.currentTime },
            random = SeededCombatRandom(42)
        )
        val method = CombatController::class.java.getDeclaredMethod("victoryReward").apply { isAccessible = true }
        val quenchReward = method.invoke(quenchController) as CombatReward
        quenchController.close()
        assertTrue(quenchReward.drops.any { it.itemId == "scrap_metal" })
        assertFalse(quenchReward.drops.any { it.itemId == "gh0st_splitter_edge" })
    }
}
