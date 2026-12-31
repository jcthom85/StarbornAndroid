package com.example.starborn.feature.combat

import androidx.lifecycle.viewModelScope
import com.example.starborn.data.assets.WorldAssetDataSource
import com.example.starborn.data.repository.ThemeRepository
import com.example.starborn.domain.audio.AudioCommand
import com.example.starborn.domain.audio.AudioBindings
import com.example.starborn.domain.audio.AudioRouter
import com.example.starborn.domain.combat.CombatAction
import com.example.starborn.domain.combat.CombatEngine
import com.example.starborn.domain.combat.CombatLogEntry
import com.example.starborn.domain.combat.CombatOutcome
import com.example.starborn.domain.combat.CombatRandom
import com.example.starborn.domain.combat.CombatReward
import com.example.starborn.domain.combat.CombatSetup
import com.example.starborn.domain.combat.CombatSide
import com.example.starborn.domain.combat.CombatState
import com.example.starborn.domain.combat.EncounterCoordinator
import com.example.starborn.domain.combat.EncounterDescriptor
import com.example.starborn.domain.combat.EncounterEnemyInstance
import com.example.starborn.domain.combat.Combatant
import com.example.starborn.domain.combat.CombatantState
import com.example.starborn.domain.combat.StatusRegistry
import com.example.starborn.domain.combat.TurnSlot
import com.example.starborn.domain.inventory.InventoryService
import com.example.starborn.domain.inventory.ItemCatalog
import com.example.starborn.domain.leveling.LevelUpSummary
import com.example.starborn.domain.leveling.LevelingData
import com.example.starborn.domain.leveling.LevelingManager
import com.example.starborn.domain.leveling.ProgressionData
import com.example.starborn.domain.model.Enemy
import com.example.starborn.domain.model.Item
import com.example.starborn.domain.model.Player
import com.example.starborn.domain.model.Resistances
import com.example.starborn.domain.model.Room
import com.example.starborn.domain.model.Skill
import com.example.starborn.domain.model.SkillNodeEffect
import com.example.starborn.domain.model.SkillTreeNode
import com.example.starborn.domain.model.StatusDefinition
import com.example.starborn.domain.session.GameSessionStore
import com.example.starborn.domain.theme.EnvironmentThemeManager
import com.example.starborn.feature.combat.viewmodel.CombatController as CombatViewModel
import com.example.starborn.feature.combat.viewmodel.CombatBannerAccent
import com.example.starborn.feature.combat.viewmodel.CombatBannerIcon
import com.example.starborn.feature.combat.viewmodel.CombatBannerImportance
import com.example.starborn.feature.combat.viewmodel.CombatFxEvent
import com.example.starborn.feature.combat.viewmodel.COMBAT_BASICS_TUTORIAL_ID
import com.example.starborn.feature.combat.viewmodel.COMBAT_LOADER_TUTORIAL_ID
import com.example.starborn.feature.combat.viewmodel.COMBAT_LOADER_SKILL_ID
import com.example.starborn.feature.combat.viewmodel.COMBAT_TUTORIAL_SKILL_ID
import com.example.starborn.feature.combat.viewmodel.CombatTutorialStep
import com.example.starborn.feature.combat.viewmodel.CombatTutorialType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Locale
import org.mockito.kotlin.any
import org.mockito.kotlin.doAnswer
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify

@OptIn(ExperimentalCoroutinesApi::class)
class CombatViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        com.example.starborn.domain.combat.CombatPlaytestBridge.reset()
        Dispatchers.resetMain()
    }

    @Test fun enemyInspectionPausesIndependentlyAndAutomaticFocusDoesNotInspect() = runTest(dispatcher) {
        val vm = createWeaknessRewardViewModel { testScheduler.currentTime }
        try {
            runCurrent()
            val enemy = vm.enemyCombatantIds.first()
            fun paused(): Boolean = vm.javaClass.getDeclaredMethod("isAtbPaused").apply { isAccessible = true }.invoke(vm) as Boolean
            vm.focusEnemyTarget(enemy)
            assertNull(vm.inspectedEnemyId.value)
            vm.inspectEnemy("missing")
            assertNull(vm.inspectedEnemyId.value)
            vm.inspectEnemy(enemy)
            assertEquals(enemy, vm.inspectedEnemyId.value)
            assertTrue(paused())
            val meters = vm.atbMeters.value
            testScheduler.advanceTimeBy(1000); runCurrent()
            assertEquals(meters, vm.atbMeters.value)
            vm.setBackgroundPaused(true)
            vm.dismissEnemyInspection()
            assertNull(vm.inspectedEnemyId.value)
            assertTrue(paused())
            vm.setBackgroundPaused(false)
            assertFalse(paused())
            testScheduler.advanceTimeBy(1000); runCurrent()
            assertTrue(meters != vm.atbMeters.value)
        } finally { vm.close() }
    }

    @Test fun inspectionTransfersToReadyCharacterWithoutLosingEnemyFocus() = runTest(dispatcher) {
        val vm = createWeaknessRewardViewModel { testScheduler.currentTime }
        try {
            runCurrent()
            val enemy = vm.enemyCombatantIds.first()
            // Boundary fixture: the player is ready before opening the inspection.
            val queue = vm.javaClass.getDeclaredField("readyQueue").apply { isAccessible = true }
            @Suppress("UNCHECKED_CAST")
            (queue.get(vm) as MutableList<String>).add("nova")
            vm.inspectEnemy(enemy)
            vm.selectReadyPlayer("nova")
            assertNull(vm.inspectedEnemyId.value)
            assertEquals("nova", vm.awaitingAction.value)
            assertTrue(enemy in vm.selectedEnemies.value)
            vm.inspectEnemy(enemy)
            vm.dismissEnemyInspection()
            assertEquals("nova", vm.awaitingAction.value)
        } finally { vm.close() }
    }

    @Test
    fun consumeLevelUpSummariesClearsQueue() {
        val player = Player(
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
            skills = listOf("nova_strike"),
            miniIconPath = "images/portraits/nova.png"
        )
        val enemy = Enemy(
            id = "scrap_bandit",
            name = "Scrap Bandit",
            tier = "normal",
            hp = 90,
            strength = 8,
            vitality = 6,
            agility = 5,
            focus = 3,
            luck = 2,
            speed = 4,
            element = "physical",
            resistances = Resistances(),
            abilities = emptyList(),
            flavor = "A scavenger looking for trouble.",
            xpReward = 40,
            creditReward = 20,
            drops = emptyList(),
            description = "An opportunistic raider.",
            portrait = "",
            sprite = emptyList(),
            attack = 12,
            apReward = 1
        )
        val skill = Skill(
            id = "nova_strike",
            name = "Nova Strike",
            character = player.id,
            type = "attack",
            basePower = 20,
            cooldown = 0,
            description = "A swift strike."
        )

        val worldAssets = mock<WorldAssetDataSource> {
            on { loadCharacters() } doReturn listOf(player)
            on { loadEnemies() } doReturn listOf(enemy)
            on { loadSkills() } doReturn listOf(skill)
        }

        val combatantPlayer = Combatant(
            id = player.id,
            name = player.name,
            side = CombatSide.PLAYER,
            stats = com.example.starborn.domain.combat.StatBlock(
                maxHp = player.hp,
                strength = player.strength,
                vitality = player.vitality,
                agility = player.agility,
                focus = player.focus,
                luck = player.luck,
                speed = player.agility
            ),
            skills = player.skills
        )
        val combatantEnemy = Combatant(
            id = enemy.id,
            name = enemy.name,
            side = CombatSide.ENEMY,
            stats = com.example.starborn.domain.combat.StatBlock(
                maxHp = enemy.hp,
                strength = enemy.strength,
                vitality = enemy.vitality,
                agility = enemy.agility,
                focus = enemy.focus,
                luck = enemy.luck,
                speed = enemy.speed
            ),
            skills = enemy.abilities
        )

        val initialState = CombatState(
            turnOrder = listOf(TurnSlot(combatantPlayer.id, 10)),
            activeTurnIndex = 0,
            combatants = mapOf(
                combatantPlayer.id to CombatantState(combatantPlayer, combatantPlayer.stats.maxHp, combatantPlayer.stats.stability),
                combatantEnemy.id to CombatantState(combatantEnemy, combatantEnemy.stats.maxHp, combatantEnemy.stats.stability)
            ),
            outcome = CombatOutcome.Victory(CombatReward())
        )

        val combatEngine = mock<CombatEngine> {
            on { beginEncounter(any()) } doReturn initialState
        }

        val inventoryService = InventoryService(FakeItemCatalog()).apply { loadItems() }

        val themeRepository = mock<ThemeRepository> {
            on { getTheme(any()) } doReturn null
            on { getStyle(any()) } doReturn null
        }
        val environmentThemeManager = EnvironmentThemeManager(themeRepository)

        val viewModel = CombatViewModel(
            worldAssets = worldAssets,
            combatEngine = combatEngine,
            statusRegistry = StatusRegistry(),
            sessionStore = GameSessionStore(),
            inventoryService = inventoryService,
            itemCatalog = FakeItemCatalog(),
            levelingManager = LevelingManager(LevelingData(mapOf("1" to 0, "2" to 100))),
            progressionData = ProgressionData(),
            audioRouter = AudioRouter(AudioBindings()),
            themeRepository = themeRepository,
            environmentThemeManager = environmentThemeManager,
            encounterCoordinator = EncounterCoordinator(),
            enemyIds = listOf(enemy.id)
        )

        val field = CombatViewModel::class.java.getDeclaredField("pendingLevelUps")
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val pending = field.get(viewModel) as MutableList<LevelUpSummary>
        pending += LevelUpSummary(
            characterId = player.id,
            characterName = player.name,
            levelsGained = 1,
            newLevel = 2,
            unlockedSkills = emptyList()
        )

        val first = viewModel.consumeLevelUpSummaries()
        assertEquals(1, first.size)

        val second = viewModel.consumeLevelUpSummaries()
        assertTrue(second.isEmpty())
    }

    @Test
    fun lootDropsAreAddedToInventoryOnVictory() {
        val player = Player(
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
            skills = listOf("nova_strike"),
            miniIconPath = "images/portraits/nova.png"
        )
        val enemy = Enemy(
            id = "scrap_bandit",
            name = "Scrap Bandit",
            tier = "normal",
            hp = 90,
            strength = 8,
            vitality = 6,
            agility = 5,
            focus = 3,
            luck = 2,
            speed = 4,
            element = "physical",
            resistances = Resistances(),
            abilities = emptyList(),
            flavor = "A scavenger looking for trouble.",
            xpReward = 40,
            creditReward = 20,
            drops = emptyList(),
            description = "An opportunistic raider.",
            portrait = "",
            sprite = emptyList(),
            attack = 12,
            apReward = 1
        )
        val skill = Skill(
            id = "nova_strike",
            name = "Nova Strike",
            character = player.id,
            type = "attack",
            basePower = 20,
            cooldown = 0,
            description = "A swift strike."
        )

        val worldAssets = mock<WorldAssetDataSource> {
            on { loadCharacters() } doReturn listOf(player)
            on { loadEnemies() } doReturn listOf(enemy)
            on { loadSkills() } doReturn listOf(skill)
        }

        val expectedLoot = listOf(
            com.example.starborn.domain.combat.LootDrop("item_a", 2),
            com.example.starborn.domain.combat.LootDrop("item_b", 1)
        )
        val combatRewardWithLoot = CombatReward(
            xp = 100,
            ap = 10,
            credits = 50,
            drops = expectedLoot
        )

        val combatEngine = mock<CombatEngine>()
        val inventoryService = mock<InventoryService>()
        val gameSessionStore = GameSessionStore()

        val themeRepository = mock<ThemeRepository> {
            on { getTheme(any()) } doReturn null
            on { getStyle(any()) } doReturn null
        }
        val environmentThemeManager = EnvironmentThemeManager(themeRepository)

        val viewModel = CombatViewModel(
            worldAssets = worldAssets,
            combatEngine = combatEngine,
            statusRegistry = StatusRegistry(),
            sessionStore = gameSessionStore,
            inventoryService = inventoryService,
            itemCatalog = FakeItemCatalog(),
            levelingManager = LevelingManager(LevelingData(mapOf("1" to 0, "2" to 100))),
            progressionData = ProgressionData(),
            audioRouter = AudioRouter(AudioBindings()),
            themeRepository = themeRepository,
            environmentThemeManager = environmentThemeManager,
            encounterCoordinator = EncounterCoordinator(),
            enemyIds = listOf(enemy.id)
        )

        // Use reflection to call the private applyVictoryRewards method
        val method = CombatViewModel::class.java.getDeclaredMethod(
            "applyVictoryRewards",
            CombatReward::class.java
        )
        method.isAccessible = true
        method.invoke(viewModel, combatRewardWithLoot)

        // Verify that addItem was called for each loot drop
        expectedLoot.forEach { drop ->
            verify(inventoryService).addItem(drop.itemId, drop.quantity)
        }
    }

    @Test
    fun victoryRewardCanonicalizesLootIds() {
        val player = Player(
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
            skills = listOf("nova_strike"),
            miniIconPath = "images/portraits/nova.png"
        )
        val enemy = Enemy(
            id = "siren_skimmer",
            name = "Siren Skimmer",
            tier = "standard",
            hp = 20,
            strength = 4,
            vitality = 2,
            agility = 3,
            focus = 1,
            luck = 2,
            speed = 5,
            element = "fire",
            resistances = Resistances(),
            abilities = emptyList(),
            flavor = "",
            xpReward = 10,
            creditReward = 5,
            drops = listOf(
                com.example.starborn.domain.model.Drop(
                    id = "fiery pepper",
                    chance = 1.0,
                    quantity = 1
                )
            ),
            description = "",
            portrait = "",
            sprite = emptyList(),
            attack = 6,
            apReward = 0
        )
        val skill = Skill(
            id = "nova_strike",
            name = "Nova Strike",
            character = player.id,
            type = "attack",
            basePower = 20,
            cooldown = 0,
            description = "A swift strike."
        )

        val worldAssets = mock<WorldAssetDataSource> {
            on { loadCharacters() } doReturn listOf(player)
            on { loadEnemies() } doReturn listOf(enemy)
            on { loadSkills() } doReturn listOf(skill)
        }

        val combatantPlayer = Combatant(
            id = player.id,
            name = player.name,
            side = CombatSide.PLAYER,
            stats = com.example.starborn.domain.combat.StatBlock(
                maxHp = player.hp,
                strength = player.strength,
                vitality = player.vitality,
                agility = player.agility,
                focus = player.focus,
                luck = player.luck,
                speed = player.agility
            ),
            skills = player.skills
        )
        val combatantEnemy = Combatant(
            id = enemy.id,
            name = enemy.name,
            side = CombatSide.ENEMY,
            stats = com.example.starborn.domain.combat.StatBlock(
                maxHp = enemy.hp,
                strength = enemy.strength,
                vitality = enemy.vitality,
                agility = enemy.agility,
                focus = enemy.focus,
                luck = enemy.luck,
                speed = enemy.speed
            ),
            skills = enemy.abilities
        )
        val initialState = CombatState(
            turnOrder = listOf(TurnSlot(combatantPlayer.id, 10)),
            activeTurnIndex = 0,
            combatants = mapOf(
                combatantPlayer.id to CombatantState(
                    combatantPlayer,
                    combatantPlayer.stats.maxHp,
                    combatantPlayer.stats.stability
                ),
                combatantEnemy.id to CombatantState(
                    combatantEnemy,
                    combatantEnemy.stats.maxHp,
                    combatantEnemy.stats.stability
                )
            )
        )

        val combatEngine = mock<CombatEngine> {
            on { beginEncounter(any()) } doReturn initialState
        }
        val inventoryService = InventoryService(SingleItemCatalog()).apply { loadItems() }
        val themeRepository = mock<ThemeRepository> {
            on { getTheme(any()) } doReturn null
            on { getStyle(any()) } doReturn null
        }
        val environmentThemeManager = EnvironmentThemeManager(themeRepository)

        val viewModel = CombatViewModel(
            worldAssets = worldAssets,
            combatEngine = combatEngine,
            statusRegistry = StatusRegistry(),
            sessionStore = GameSessionStore(),
            inventoryService = inventoryService,
            itemCatalog = SingleItemCatalog(),
            levelingManager = LevelingManager(LevelingData(mapOf("1" to 0, "2" to 100))),
            progressionData = ProgressionData(),
            audioRouter = AudioRouter(AudioBindings()),
            themeRepository = themeRepository,
            environmentThemeManager = environmentThemeManager,
            encounterCoordinator = EncounterCoordinator(),
            enemyIds = listOf(enemy.id)
        )

        val method = CombatViewModel::class.java.getDeclaredMethod("victoryReward")
        method.isAccessible = true
        val reward = method.invoke(viewModel) as CombatReward

        assertTrue(reward.drops.any { it.itemId == "fiery_pepper" })
    }

    @Test
    fun victoryRewardSkipsDropsWhenChanceFails() {
        val player = Player(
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
            skills = listOf("nova_strike"),
            miniIconPath = "images/portraits/nova.png"
        )
        val enemy = Enemy(
            id = "siren_skimmer",
            name = "Siren Skimmer",
            tier = "standard",
            hp = 20,
            strength = 4,
            vitality = 2,
            agility = 3,
            focus = 1,
            luck = 2,
            speed = 5,
            element = "fire",
            resistances = Resistances(),
            abilities = emptyList(),
            flavor = "",
            xpReward = 10,
            creditReward = 5,
            drops = listOf(
                com.example.starborn.domain.model.Drop(
                    id = "fiery pepper",
                    chance = 0.0,
                    quantity = 1
                )
            ),
            description = "",
            portrait = "",
            sprite = emptyList(),
            attack = 6,
            apReward = 0
        )
        val skill = Skill(
            id = "nova_strike",
            name = "Nova Strike",
            character = player.id,
            type = "attack",
            basePower = 20,
            cooldown = 0,
            description = "A swift strike."
        )

        val worldAssets = mock<WorldAssetDataSource> {
            on { loadCharacters() } doReturn listOf(player)
            on { loadEnemies() } doReturn listOf(enemy)
            on { loadSkills() } doReturn listOf(skill)
        }

        val combatantPlayer = Combatant(
            id = player.id,
            name = player.name,
            side = CombatSide.PLAYER,
            stats = com.example.starborn.domain.combat.StatBlock(
                maxHp = player.hp,
                strength = player.strength,
                vitality = player.vitality,
                agility = player.agility,
                focus = player.focus,
                luck = player.luck,
                speed = player.agility
            ),
            skills = player.skills
        )
        val combatantEnemy = Combatant(
            id = enemy.id,
            name = enemy.name,
            side = CombatSide.ENEMY,
            stats = com.example.starborn.domain.combat.StatBlock(
                maxHp = enemy.hp,
                strength = enemy.strength,
                vitality = enemy.vitality,
                agility = enemy.agility,
                focus = enemy.focus,
                luck = enemy.luck,
                speed = enemy.speed
            ),
            skills = enemy.abilities
        )
        val initialState = CombatState(
            turnOrder = listOf(TurnSlot(combatantPlayer.id, 10)),
            activeTurnIndex = 0,
            combatants = mapOf(
                combatantPlayer.id to CombatantState(
                    combatantPlayer,
                    combatantPlayer.stats.maxHp,
                    combatantPlayer.stats.stability
                ),
                combatantEnemy.id to CombatantState(
                    combatantEnemy,
                    combatantEnemy.stats.maxHp,
                    combatantEnemy.stats.stability
                )
            )
        )

        val combatEngine = mock<CombatEngine> {
            on { beginEncounter(any()) } doReturn initialState
        }
        val inventoryService = InventoryService(SingleItemCatalog()).apply { loadItems() }
        val themeRepository = mock<ThemeRepository> {
            on { getTheme(any()) } doReturn null
            on { getStyle(any()) } doReturn null
        }
        val environmentThemeManager = EnvironmentThemeManager(themeRepository)

        val viewModel = CombatViewModel(
            worldAssets = worldAssets,
            combatEngine = combatEngine,
            statusRegistry = StatusRegistry(),
            sessionStore = GameSessionStore(),
            inventoryService = inventoryService,
            itemCatalog = SingleItemCatalog(),
            levelingManager = LevelingManager(LevelingData(mapOf("1" to 0, "2" to 100))),
            progressionData = ProgressionData(),
            audioRouter = AudioRouter(AudioBindings()),
            themeRepository = themeRepository,
            environmentThemeManager = environmentThemeManager,
            encounterCoordinator = EncounterCoordinator(),
            enemyIds = listOf(enemy.id)
        )

        val method = CombatViewModel::class.java.getDeclaredMethod("victoryReward")
        method.isAccessible = true
        val reward = method.invoke(viewModel) as CombatReward

        assertTrue(reward.drops.isEmpty())
    }

    @Test
    fun encounterExtraDropsAreGrantedToSpecificInstance() {
        val player = Player(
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
            skills = listOf("nova_strike"),
            miniIconPath = "images/portraits/nova.png"
        )
        val enemy = Enemy(
            id = "siren_skimmer",
            name = "Siren Skimmer",
            tier = "standard",
            hp = 20,
            strength = 4,
            vitality = 2,
            agility = 3,
            focus = 1,
            luck = 2,
            speed = 5,
            element = "fire",
            resistances = Resistances(),
            abilities = emptyList(),
            flavor = "",
            xpReward = 10,
            creditReward = 5,
            drops = emptyList(),
            description = "",
            portrait = "",
            sprite = emptyList(),
            attack = 6,
            apReward = 0
        )
        val skill = Skill(
            id = "nova_strike",
            name = "Nova Strike",
            character = player.id,
            type = "attack",
            basePower = 20,
            cooldown = 0,
            description = "A swift strike."
        )

        val worldAssets = mock<WorldAssetDataSource> {
            on { loadCharacters() } doReturn listOf(player)
            on { loadEnemies() } doReturn listOf(enemy)
            on { loadSkills() } doReturn listOf(skill)
        }

        val combatantPlayer = Combatant(
            id = player.id,
            name = player.name,
            side = CombatSide.PLAYER,
            stats = com.example.starborn.domain.combat.StatBlock(
                maxHp = player.hp,
                strength = player.strength,
                vitality = player.vitality,
                agility = player.agility,
                focus = player.focus,
                luck = player.luck,
                speed = player.agility
            ),
            skills = player.skills
        )
        val combatantEnemy = Combatant(
            id = enemy.id,
            name = enemy.name,
            side = CombatSide.ENEMY,
            stats = com.example.starborn.domain.combat.StatBlock(
                maxHp = enemy.hp,
                strength = enemy.strength,
                vitality = enemy.vitality,
                agility = enemy.agility,
                focus = enemy.focus,
                luck = enemy.luck,
                speed = enemy.speed
            ),
            skills = enemy.abilities
        )
        val initialState = CombatState(
            turnOrder = listOf(TurnSlot(combatantPlayer.id, 10)),
            activeTurnIndex = 0,
            combatants = mapOf(
                combatantPlayer.id to CombatantState(
                    combatantPlayer,
                    combatantPlayer.stats.maxHp,
                    combatantPlayer.stats.stability
                ),
                combatantEnemy.id to CombatantState(
                    combatantEnemy,
                    combatantEnemy.stats.maxHp,
                    combatantEnemy.stats.stability
                )
            )
        )

        val combatEngine = mock<CombatEngine> {
            on { beginEncounter(any()) } doReturn initialState
        }
        val inventoryService = InventoryService(SingleItemCatalog()).apply { loadItems() }
        val themeRepository = mock<ThemeRepository> {
            on { getTheme(any()) } doReturn null
            on { getStyle(any()) } doReturn null
        }
        val environmentThemeManager = EnvironmentThemeManager(themeRepository)
        val encounterCoordinator = EncounterCoordinator().apply {
            setPendingEncounter(
                EncounterDescriptor(
                    enemies = listOf(
                        EncounterEnemyInstance(
                            enemyId = enemy.id,
                            extraDrops = listOf(
                                com.example.starborn.domain.model.Drop(
                                    id = "mine_keycard",
                                    chance = 1.0,
                                    quantity = 1
                                )
                            )
                        )
                    )
                )
            )
        }

        val viewModel = CombatViewModel(
            worldAssets = worldAssets,
            combatEngine = combatEngine,
            statusRegistry = StatusRegistry(),
            sessionStore = GameSessionStore(),
            inventoryService = inventoryService,
            itemCatalog = SingleItemCatalog(),
            levelingManager = LevelingManager(LevelingData(mapOf("1" to 0, "2" to 100))),
            progressionData = ProgressionData(),
            audioRouter = AudioRouter(AudioBindings()),
            themeRepository = themeRepository,
            environmentThemeManager = environmentThemeManager,
            encounterCoordinator = encounterCoordinator,
            enemyIds = listOf(enemy.id)
        )

        val method = CombatViewModel::class.java.getDeclaredMethod("victoryReward")
        method.isAccessible = true
        val reward = method.invoke(viewModel) as CombatReward

        assertTrue(reward.drops.any { it.itemId == "mine_keycard" })
    }

    @Test
    fun encounterOverrideDropsReplaceBaseTable() {
        val player = Player(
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
            skills = listOf("nova_strike"),
            miniIconPath = "images/portraits/nova.png"
        )
        val enemy = Enemy(
            id = "siren_skimmer",
            name = "Siren Skimmer",
            tier = "standard",
            hp = 20,
            strength = 4,
            vitality = 2,
            agility = 3,
            focus = 1,
            luck = 2,
            speed = 5,
            element = "fire",
            resistances = Resistances(),
            abilities = emptyList(),
            flavor = "",
            xpReward = 10,
            creditReward = 5,
            drops = listOf(
                com.example.starborn.domain.model.Drop(
                    id = "fiery pepper",
                    chance = 1.0,
                    quantity = 1
                )
            ),
            description = "",
            portrait = "",
            sprite = emptyList(),
            attack = 6,
            apReward = 0
        )
        val skill = Skill(
            id = "nova_strike",
            name = "Nova Strike",
            character = player.id,
            type = "attack",
            basePower = 20,
            cooldown = 0,
            description = "A swift strike."
        )

        val worldAssets = mock<WorldAssetDataSource> {
            on { loadCharacters() } doReturn listOf(player)
            on { loadEnemies() } doReturn listOf(enemy)
            on { loadSkills() } doReturn listOf(skill)
        }

        val combatantPlayer = Combatant(
            id = player.id,
            name = player.name,
            side = CombatSide.PLAYER,
            stats = com.example.starborn.domain.combat.StatBlock(
                maxHp = player.hp,
                strength = player.strength,
                vitality = player.vitality,
                agility = player.agility,
                focus = player.focus,
                luck = player.luck,
                speed = player.agility
            ),
            skills = player.skills
        )
        val combatantEnemy = Combatant(
            id = enemy.id,
            name = enemy.name,
            side = CombatSide.ENEMY,
            stats = com.example.starborn.domain.combat.StatBlock(
                maxHp = enemy.hp,
                strength = enemy.strength,
                vitality = enemy.vitality,
                agility = enemy.agility,
                focus = enemy.focus,
                luck = enemy.luck,
                speed = enemy.speed
            ),
            skills = enemy.abilities
        )
        val initialState = CombatState(
            turnOrder = listOf(TurnSlot(combatantPlayer.id, 10)),
            activeTurnIndex = 0,
            combatants = mapOf(
                combatantPlayer.id to CombatantState(
                    combatantPlayer,
                    combatantPlayer.stats.maxHp,
                    combatantPlayer.stats.stability
                ),
                combatantEnemy.id to CombatantState(
                    combatantEnemy,
                    combatantEnemy.stats.maxHp,
                    combatantEnemy.stats.stability
                )
            )
        )

        val combatEngine = mock<CombatEngine> {
            on { beginEncounter(any()) } doReturn initialState
        }
        val inventoryService = InventoryService(SingleItemCatalog()).apply { loadItems() }
        val themeRepository = mock<ThemeRepository> {
            on { getTheme(any()) } doReturn null
            on { getStyle(any()) } doReturn null
        }
        val environmentThemeManager = EnvironmentThemeManager(themeRepository)
        val encounterCoordinator = EncounterCoordinator().apply {
            setPendingEncounter(
                EncounterDescriptor(
                    enemies = listOf(
                        EncounterEnemyInstance(
                            enemyId = enemy.id,
                            overrideDrops = listOf(
                                com.example.starborn.domain.model.Drop(
                                    id = "mine_keycard",
                                    chance = 1.0,
                                    quantity = 1
                                )
                            )
                        )
                    )
                )
            )
        }

        val viewModel = CombatViewModel(
            worldAssets = worldAssets,
            combatEngine = combatEngine,
            statusRegistry = StatusRegistry(),
            sessionStore = GameSessionStore(),
            inventoryService = inventoryService,
            itemCatalog = SingleItemCatalog(),
            levelingManager = LevelingManager(LevelingData(mapOf("1" to 0, "2" to 100))),
            progressionData = ProgressionData(),
            audioRouter = AudioRouter(AudioBindings()),
            themeRepository = themeRepository,
            environmentThemeManager = environmentThemeManager,
            encounterCoordinator = encounterCoordinator,
            enemyIds = listOf(enemy.id)
        )

        val method = CombatViewModel::class.java.getDeclaredMethod("victoryReward")
        method.isAccessible = true
        val reward = method.invoke(viewModel) as CombatReward

        assertTrue(reward.drops.any { it.itemId == "mine_keycard" })
        assertTrue(reward.drops.none { it.itemId == "fiery_pepper" })
    }

    @Test
    fun duplicateEnemyIdsCreateUniqueCombatantIdsAndCanonicalResults() {
        val player = Player(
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
            skills = listOf("nova_strike"),
            miniIconPath = "images/portraits/nova.png"
        )
        val enemy = Enemy(
            id = "scrap_bandit",
            name = "Scrap Bandit",
            tier = "normal",
            hp = 90,
            strength = 8,
            vitality = 6,
            agility = 5,
            focus = 3,
            luck = 2,
            speed = 4,
            element = "physical",
            resistances = Resistances(),
            abilities = emptyList(),
            flavor = "A scavenger looking for trouble.",
            xpReward = 40,
            creditReward = 20,
            drops = emptyList(),
            description = "An opportunistic raider.",
            portrait = "",
            sprite = emptyList(),
            attack = 12,
            apReward = 1
        )
        val skill = Skill(
            id = "nova_strike",
            name = "Nova Strike",
            character = player.id,
            type = "attack",
            basePower = 20,
            cooldown = 0,
            description = "A swift strike."
        )

        val worldAssets = mock<WorldAssetDataSource> {
            on { loadCharacters() } doReturn listOf(player)
            on { loadEnemies() } doReturn listOf(enemy)
            on { loadSkills() } doReturn listOf(skill)
            on { loadRooms() } doReturn emptyList()
            on { loadSkillNodes() } doReturn emptyMap()
        }

        var capturedSetup: CombatSetup? = null
        val combatEngine = mock<CombatEngine> {
            on { beginEncounter(any()) } doAnswer { invocation ->
                val setup = invocation.arguments[0] as CombatSetup
                capturedSetup = setup
                val combatants = setup.allCombatants.associate { combatant ->
                    combatant.id to CombatantState(
                        combatant = combatant,
                        hp = combatant.stats.maxHp,
                        stability = combatant.stats.stability
                    )
                }
                CombatState(
                    turnOrder = setup.allCombatants.mapIndexed { index, combatant ->
                        TurnSlot(combatant.id, setup.allCombatants.size - index)
                    },
                    activeTurnIndex = 0,
                    combatants = combatants
                )
            }
        }

        val inventoryService = InventoryService(FakeItemCatalog()).apply { loadItems() }
        val themeRepository = mock<ThemeRepository> {
            on { getTheme(any()) } doReturn null
            on { getStyle(any()) } doReturn null
        }
        val environmentThemeManager = EnvironmentThemeManager(themeRepository)

        val viewModel = CombatViewModel(
            worldAssets = worldAssets,
            combatEngine = combatEngine,
            statusRegistry = StatusRegistry(),
            sessionStore = GameSessionStore(),
            inventoryService = inventoryService,
            itemCatalog = FakeItemCatalog(),
            levelingManager = LevelingManager(LevelingData(mapOf("1" to 0, "2" to 100))),
            progressionData = ProgressionData(),
            audioRouter = AudioRouter(AudioBindings()),
            themeRepository = themeRepository,
            environmentThemeManager = environmentThemeManager,
            encounterCoordinator = EncounterCoordinator(),
            enemyIds = listOf(enemy.id, enemy.id)
        )

        val encounterIds = viewModel.encounterEnemyIds
        assertEquals(listOf(enemy.id, enemy.id), encounterIds)

        val setupIds = capturedSetup?.enemyParty?.map { it.id }
        assertEquals(listOf("${enemy.id}#1", "${enemy.id}#2"), setupIds)
    }

    @Test
    fun enemyBasicActionClearsConsecutiveSkillPenalty() {
        val viewModel = createMinimalCombatViewModel(enemySkillId = "flashbang")

        val recordAction = CombatViewModel::class.java.getDeclaredMethod(
            "recordEnemyActionUse",
            CombatAction::class.java
        )
        recordAction.isAccessible = true
        val diversityPenalty = CombatViewModel::class.java.getDeclaredMethod(
            "diversityPenalty",
            String::class.java,
            String::class.java
        )
        diversityPenalty.isAccessible = true

        recordAction.invoke(
            viewModel,
            CombatAction.SkillUse("scrap_bandit", "flashbang", listOf("nova"))
        )
        val penaltyAfterSkill = diversityPenalty.invoke(
            viewModel,
            "scrap_bandit",
            "flashbang"
        ) as Double

        recordAction.invoke(
            viewModel,
            CombatAction.BasicAttack("scrap_bandit", "nova")
        )
        val penaltyAfterBasic = diversityPenalty.invoke(
            viewModel,
            "scrap_bandit",
            "flashbang"
        ) as Double

        assertEquals(17.0, penaltyAfterSkill, 0.001)
        assertEquals(7.0, penaltyAfterBasic, 0.001)
    }

    @Test
    fun readyEnemyCanActBehindReadyPlayerWhenMenuIsNotOpen() {
        val viewModel = createMinimalCombatViewModel(enemySkillId = "suppressive_fire")
        val readyQueueField = CombatViewModel::class.java.getDeclaredField("readyQueue")
        readyQueueField.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val readyQueue = readyQueueField.get(viewModel) as MutableList<String>
        readyQueue.clear()
        readyQueue.add("nova")
        readyQueue.add("scrap_bandit")

        val tryProcessEnemyTurns = CombatViewModel::class.java.getDeclaredMethod("tryProcessEnemyTurns")
        tryProcessEnemyTurns.isAccessible = true
        tryProcessEnemyTurns.invoke(viewModel)

        val enemyTurnJobField = CombatViewModel::class.java.getDeclaredField("enemyTurnJob")
        enemyTurnJobField.isAccessible = true
        assertNotNull(enemyTurnJobField.get(viewModel))
    }

    @Test
    fun readyEnemyCannotActWhilePlayerCommandMenuIsOpen() {
        val viewModel = createMinimalCombatViewModel(enemySkillId = "suppressive_fire")
        val readyQueueField = CombatViewModel::class.java.getDeclaredField("readyQueue")
        readyQueueField.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val readyQueue = readyQueueField.get(viewModel) as MutableList<String>
        readyQueue.clear()
        readyQueue.add("nova")
        readyQueue.add("scrap_bandit")

        viewModel.selectReadyPlayer("nova")

        val tryProcessEnemyTurns = CombatViewModel::class.java.getDeclaredMethod("tryProcessEnemyTurns")
        tryProcessEnemyTurns.isAccessible = true
        tryProcessEnemyTurns.invoke(viewModel)

        val enemyTurnJobField = CombatViewModel::class.java.getDeclaredField("enemyTurnJob")
        enemyTurnJobField.isAccessible = true
        assertNull(enemyTurnJobField.get(viewModel))
    }

    @Test
    fun dismissingPlayerCommandMenuDefersReadyEnemyAction() {
        val viewModel = createMinimalCombatViewModel(enemySkillId = "suppressive_fire")
        val readyQueueField = CombatViewModel::class.java.getDeclaredField("readyQueue")
        readyQueueField.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val readyQueue = readyQueueField.get(viewModel) as MutableList<String>
        readyQueue.clear()
        readyQueue.add("nova")
        readyQueue.add("scrap_bandit")

        viewModel.selectReadyPlayer("nova")
        viewModel.dismissActionMenu("nova")

        val tryProcessEnemyTurns = CombatViewModel::class.java.getDeclaredMethod("tryProcessEnemyTurns")
        tryProcessEnemyTurns.isAccessible = true
        tryProcessEnemyTurns.invoke(viewModel)

        val enemyTurnJobField = CombatViewModel::class.java.getDeclaredField("enemyTurnJob")
        enemyTurnJobField.isAccessible = true
        assertNull(enemyTurnJobField.get(viewModel))
    }

    @Test
    fun heavyLiftingTutorialGuidesBlockedHitThenGuardBreak() = runTest(dispatcher) {
        val fixture = createHeavyLiftingTutorialViewModel()
        val viewModel = fixture.viewModel

        assertEquals(CombatTutorialStep.BRIEF, viewModel.combatTutorial.value?.step)
        viewModel.onCombatTutorialContinue()
        assertEquals(CombatTutorialStep.SELECT_NOVA_ATTACK, viewModel.combatTutorial.value?.step)

        viewModel.selectReadyPlayer("nova")
        assertEquals(CombatTutorialStep.CHOOSE_ATTACK, viewModel.combatTutorial.value?.step)
        assertTrue(viewModel.onCombatTutorialCommand("Attack"))
        viewModel.playerAttack("acoustic_bulwark")
        assertEquals(CombatTutorialStep.AWAIT_BASIC_RESULT, viewModel.combatTutorial.value?.step)
        runCurrent()
        testScheduler.advanceTimeBy(1100); runCurrent()
        assertEquals(CombatTutorialStep.BLOCKED_EXPLANATION, viewModel.combatTutorial.value?.step)

        viewModel.onCombatTutorialContinue()
        viewModel.selectReadyPlayer("nova")
        assertEquals(CombatTutorialStep.CHOOSE_SKILLS, viewModel.combatTutorial.value?.step)
        assertTrue(viewModel.onCombatTutorialCommand("Skills"))
        assertTrue(viewModel.onCombatTutorialSkillSelected(COMBAT_TUTORIAL_SKILL_ID))
        val hydraulicKick = viewModel.skillsForPlayer("nova").first { it.id == COMBAT_TUTORIAL_SKILL_ID }
        assertTrue(viewModel.momentumFor("nova") >= 1)
        viewModel.useSkill(hydraulicKick, listOf("acoustic_bulwark"))
        assertEquals(0, viewModel.momentumFor("nova"))

        assertEquals(CombatTutorialStep.AWAIT_SHIELD_BREAK, viewModel.combatTutorial.value?.step)
        assertTrue(viewModel.combatState!!.combatants.getValue("acoustic_bulwark").isAlive)
        assertFalse(viewModel.combatState!!.combatants.getValue("acoustic_bulwark").statusEffects.any { it.id == "invulnerable" })
        runCurrent()
        testScheduler.advanceTimeBy(3000); runCurrent()
        assertEquals(CombatTutorialStep.SUCCESS, viewModel.combatTutorial.value?.step)
        viewModel.onCombatTutorialContinue()
        assertNull(viewModel.combatTutorial.value)
        assertTrue(COMBAT_BASICS_TUTORIAL_ID in fixture.sessionStore.state.value.tutorialCompleted)
        viewModel.close()
    }

    @Test
    fun endingBattleDuringTutorialClearsPendingExplanationAndRecordsCompletion() = runTest(dispatcher) {
        val fixture = createHeavyLiftingTutorialViewModel()
        val vm = fixture.viewModel
        try {
            vm.onCombatTutorialContinue()
            vm.selectReadyPlayer("nova")
            vm.onCombatTutorialCommand("Attack")
            vm.playerAttack("acoustic_bulwark")
            assertEquals(CombatTutorialStep.AWAIT_BASIC_RESULT, vm.combatTutorial.value?.step)
            vm.toggleOpMode()
            vm.instaWinBattle()
            runCurrent(); testScheduler.advanceTimeBy(2000); runCurrent()
            assertNull(vm.combatTutorial.value)
            assertTrue(COMBAT_BASICS_TUTORIAL_ID in fixture.sessionStore.state.value.tutorialCompleted)
        } finally { vm.close() }
    }

    @Test
    fun heavyLiftingTutorialPausePreventsReadyEnemyTurn() {
        val fixture = createHeavyLiftingTutorialViewModel()
        val viewModel = fixture.viewModel
        val readyQueueField = CombatViewModel::class.java.getDeclaredField("readyQueue")
        readyQueueField.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val readyQueue = readyQueueField.get(viewModel) as MutableList<String>
        readyQueue.add("acoustic_bulwark")

        val tryProcessEnemyTurns = CombatViewModel::class.java.getDeclaredMethod("tryProcessEnemyTurns")
        tryProcessEnemyTurns.isAccessible = true
        tryProcessEnemyTurns.invoke(viewModel)

        val enemyTurnJobField = CombatViewModel::class.java.getDeclaredField("enemyTurnJob")
        enemyTurnJobField.isAccessible = true
        assertNull(enemyTurnJobField.get(viewModel))
    }

    @Test
    fun faultedLoaderSoloGuideReachesInspectAndTheFollowUpWithoutJed() = runTest(dispatcher) {
        val fixture = createLoaderTutorialViewModel()
        val vm = fixture.viewModel
        try {
            vm.onCombatTutorialContinue()
            vm.selectReadyPlayer("nova")
            assertTrue(vm.onCombatTutorialCommand("Attack"))
            vm.playerAttack("faulted_loader")
            testScheduler.advanceTimeBy(1500)
            runCurrent()
            assertEquals(CombatTutorialStep.BLOCKED_EXPLANATION, vm.combatTutorial.value?.step)
            vm.onCombatTutorialContinue()
            vm.selectReadyPlayer("nova")
            vm.inspectEnemy("faulted_loader")
            assertTrue("shock" in fixture.sessionStore.state.value.knownEnemyWeaknesses["faulted_loader"].orEmpty())
            vm.dismissEnemyInspection()
            val arcTether = vm.skillsForPlayer("nova").single { it.id == COMBAT_LOADER_SKILL_ID }
            assertTrue(vm.onCombatTutorialCommand("Abilities"))
            assertTrue(vm.onCombatTutorialSkillSelected(arcTether.id))
            vm.useSkill(arcTether, listOf("faulted_loader"))
            testScheduler.advanceTimeBy(3000)
            runCurrent()
            if (vm.combatTutorial.value?.step == CombatTutorialStep.SUCCESS) vm.onCombatTutorialContinue()
            assertNull(vm.combatTutorial.value)
        } finally {
            vm.close()
        }
    }

    @Test
    fun faultedLoaderScoutingWorksWithTutorialsOffAndDoesNotRequireInspect() = runTest(dispatcher) {
        for (scouted in listOf(false, true)) {
            val fixture = createLoaderTutorialViewModel(withGuestJed = true, loaderInspected = scouted, tutorialsEnabled = false)
            try {
                assertNull(fixture.viewModel.combatTutorial.value)
                val known = fixture.sessionStore.state.value.knownEnemyWeaknesses["faulted_loader"].orEmpty()
                assertEquals(scouted, "shock" in known)
            } finally {
                fixture.viewModel.close()
            }
        }
    }

    @Test
    fun faultedLoaderTutorialGuidesJedPrybarPinAndNovaArcTetherDuoSpotlight() = runTest(dispatcher) {
        val jedId = com.example.starborn.domain.combat.GuestCombatants.JED_ID
        val prybarPinId = com.example.starborn.domain.combat.GuestCombatants.PRYBAR_PIN_SKILL
        for (inspected in listOf(false, true)) {
            val fixture = createLoaderTutorialViewModel(
                withGuestJed = true,
                loaderInspected = inspected
            )
            val viewModel = fixture.viewModel
            try {
                val tutorialState = viewModel.combatTutorial.value
                assertNotNull(tutorialState)
                assertEquals(CombatTutorialStep.BRIEF, tutorialState?.step)
                assertEquals(CombatTutorialType.LOADER_WEAKNESS, tutorialState?.tutorialType)
                assertEquals(inspected, tutorialState?.loaderInspected)
                assertTrue(tutorialState?.hasGuestJed == true)
                assertFalse(tutorialState?.canSkip == true)

                val copy = com.example.starborn.feature.combat.presentation.CombatTutorialCopy.message(tutorialState!!)
                fun knowsShock() = "shock" in fixture.sessionStore.state.value.knownEnemyWeaknesses["faulted_loader"].orEmpty()
                assertEquals(inspected, knowsShock())
                assertEquals(inspected, "Shock" in copy)
                assertEquals(inspected, "diagnostic strip" in copy)
                assertEquals(!inspected, "Inspect" in copy)
                assertFalse("Arc Tether" in copy)

                // Jed's opening banner stays deferred until the player dismisses the brief modal
                assertNull(viewModel.combatBanner.value)

                // Beat 1: Engaging primes Jed at 100% ATB and gates onto Jed -> Abilities -> Prybar Pin
                viewModel.onCombatTutorialContinue()
                assertEquals(CombatTutorialStep.SELECT_JED_SKILL, viewModel.combatTutorial.value?.step)
                assertEquals(jedId, viewModel.combatTutorial.value?.expectedActorId)
                assertEquals("Jed", viewModel.combatBanner.value?.primary)
                assertEquals(1f, viewModel.atbMeters.value[jedId] ?: 0f, 0.001f)

                // Selecting Nova during Jed's beat is blocked
                viewModel.selectReadyPlayer("nova")
                assertEquals(CombatTutorialStep.SELECT_JED_SKILL, viewModel.combatTutorial.value?.step)

                // Select Jed -> Abilities -> Prybar Pin -> Faulted Loader
                viewModel.selectReadyPlayer(jedId)
                assertEquals(CombatTutorialStep.CHOOSE_JED_SKILLS, viewModel.combatTutorial.value?.step)
                assertFalse(viewModel.isCombatTutorialCommandEnabled("Attack"))
                assertTrue(viewModel.isCombatTutorialCommandEnabled("Abilities"))
                viewModel.inspectEnemy("faulted_loader")
                assertEquals("faulted_loader", viewModel.inspectedEnemyId.value)
                assertTrue(knowsShock())
                assertEquals(inspected, "ms_w1_mq01_loader_inspected" in fixture.sessionStore.state.value.completedMilestones)
                viewModel.dismissEnemyInspection()
                val prybarPin = viewModel.skillsForPlayer(jedId).first { it.id == prybarPinId }
                viewModel.useSkill(prybarPin, listOf("faulted_loader"))
                assertEquals(CombatTutorialStep.CHOOSE_JED_SKILLS, viewModel.combatTutorial.value?.step)

                assertTrue(viewModel.onCombatTutorialCommand("Abilities"))
                assertEquals(CombatTutorialStep.CHOOSE_PRYBAR_PIN, viewModel.combatTutorial.value?.step)
                assertEquals(prybarPinId, viewModel.combatTutorial.value?.expectedSkillId)
                assertFalse(viewModel.onCombatTutorialSkillSelected(com.example.starborn.domain.combat.GuestCombatants.STEADY_HAND_SKILL))
                assertTrue(viewModel.onCombatTutorialSkillSelected(prybarPinId))
                assertEquals(CombatTutorialStep.TARGET_PRYBAR_PIN, viewModel.combatTutorial.value?.step)
                viewModel.useSkill(prybarPin)
                assertEquals(CombatTutorialStep.TARGET_PRYBAR_PIN, viewModel.combatTutorial.value?.step)
                viewModel.useSkill(prybarPin, listOf("faulted_loader"))
                assertEquals(CombatTutorialStep.AWAIT_JED_PIN, viewModel.combatTutorial.value?.step)
                runCurrent(); testScheduler.advanceTimeBy(1500); runCurrent()

                if (!inspected) {
                    assertEquals(CombatTutorialStep.SELECT_NOVA_ATTACK, viewModel.combatTutorial.value?.step)
                    viewModel.selectReadyPlayer("nova")
                    assertTrue(viewModel.onCombatTutorialCommand("Attack"))
                    viewModel.onCombatTutorialTargetCancelled()
                    assertEquals(CombatTutorialStep.CHOOSE_ATTACK, viewModel.combatTutorial.value?.step)
                    assertEquals(0, viewModel.momentumFor("nova"))
                    assertTrue(viewModel.onCombatTutorialCommand("Attack"))
                    viewModel.playerAttack("faulted_loader")
                    testScheduler.advanceTimeBy(2500)
                    runCurrent()
                    assertEquals(CombatTutorialStep.BLOCKED_EXPLANATION, viewModel.combatTutorial.value?.step)
                    viewModel.onCombatTutorialContinue()
                }
                assertTrue(viewModel.momentumFor("nova") >= 1)
                val openingCopy = com.example.starborn.feature.combat.presentation.CombatTutorialCopy.message(viewModel.combatTutorial.value!!)
                assertTrue("Momentum" in openingCopy && "Tap Nova" in openingCopy)
                assertEquals(CombatTutorialStep.SELECT_NOVA_SKILL, viewModel.combatTutorial.value?.step)
                assertEquals("nova", viewModel.combatTutorial.value?.expectedActorId)
                assertEquals(1f, viewModel.atbMeters.value["nova"] ?: 0f, 0.001f)

                viewModel.selectReadyPlayer("nova")
                assertEquals(CombatTutorialStep.CHOOSE_SKILLS, viewModel.combatTutorial.value?.step)
                assertTrue(viewModel.onCombatTutorialCommand("Abilities"))
                assertEquals(CombatTutorialStep.CHOOSE_HYDRAULIC_KICK, viewModel.combatTutorial.value?.step)
                assertEquals(COMBAT_LOADER_SKILL_ID, viewModel.combatTutorial.value?.expectedSkillId)
                assertTrue(viewModel.onCombatTutorialSkillSelected(COMBAT_LOADER_SKILL_ID))
                assertEquals(CombatTutorialStep.TARGET_HYDRAULIC_KICK, viewModel.combatTutorial.value?.step)
                val arcTether = viewModel.skillsForPlayer("nova").first { it.id == COMBAT_LOADER_SKILL_ID }
                viewModel.useSkill(arcTether, listOf(jedId))
                assertEquals(CombatTutorialStep.TARGET_HYDRAULIC_KICK, viewModel.combatTutorial.value?.step)
                viewModel.useSkill(arcTether, listOf("faulted_loader"))
                runCurrent(); testScheduler.advanceTimeBy(3000); runCurrent()
                val broken = viewModel.combatState!!.combatants.getValue("faulted_loader").breakTurns > 0
                if (broken) {
                    assertEquals(CombatTutorialStep.SUCCESS, viewModel.combatTutorial.value?.step)
                    viewModel.onCombatTutorialContinue()
                }
                assertNull(viewModel.combatTutorial.value)
                assertEquals(broken, COMBAT_LOADER_TUTORIAL_ID in fixture.sessionStore.state.value.tutorialCompleted)
                assertTrue(viewModel.isCombatTutorialCommandEnabled("Attack"))
                assertTrue(viewModel.isCombatTutorialCommandEnabled("Abilities"))
                assertTrue(viewModel.isCombatTutorialCommandEnabled("Guard"))
            } finally {
                viewModel.close()
            }
        }
    }

    @Test
    fun adminSecurityLockdownBulwarkUsesSingleBriefWithoutInflatingHpOrFreezingZeke() = runTest(dispatcher) {
        val fixture = createHeavyLiftingTutorialViewModel(
            roomId = "admin_security",
            unlockHydraulicKickInitially = false,
            tutorialsEnabled = true
        )
        val vm = fixture.viewModel
        try {
            assertTrue("Hydraulic Kick should unlock for Bulwark encounter", COMBAT_TUTORIAL_SKILL_ID in fixture.sessionStore.state.value.unlockedSkills)
            val tutorial = vm.combatTutorial.value
            assertNotNull(tutorial)
            assertEquals(CombatTutorialStep.BRIEF, tutorial?.step)
            assertTrue(tutorial?.isAdminLockdown == true)
            val message = com.example.starborn.feature.combat.presentation.CombatTutorialCopy.message(tutorial!!)
            assertTrue("Should name Lockdown Bulwark", "Lockdown Bulwark" in message)
            assertFalse("Should not call it Shield Trainer", "Shield Trainer" in message)
            val bulwark = vm.state.value?.combatants?.get("acoustic_bulwark")
            val adminMaxHpWithTutorials = bulwark?.combatant?.stats?.maxHp
            assertTrue("Should not inflate Lockdown Bulwark HP to 240", (adminMaxHpWithTutorials ?: 0) < 240)
            assertTrue("Should not force artificial 99-turn invulnerable", bulwark?.statusEffects.orEmpty().none { it.id == "invulnerable" })

            vm.onCombatTutorialContinue()
            assertNull(vm.combatTutorial.value)
            assertTrue(COMBAT_BASICS_TUTORIAL_ID in fixture.sessionStore.state.value.tutorialCompleted)

            // Also verify Hydraulic Kick unlocks and enemy HP is identical when tutorials are OFF
            val disabledFixture = createHeavyLiftingTutorialViewModel(
                roomId = "admin_security",
                unlockHydraulicKickInitially = false,
                tutorialsEnabled = false
            )
            try {
                assertNull(disabledFixture.viewModel.combatTutorial.value)
                assertEquals(
                    "Tutorials toggle must not change Lockdown Bulwark maxHp",
                    adminMaxHpWithTutorials,
                    disabledFixture.viewModel.state.value?.combatants?.get("acoustic_bulwark")?.combatant?.stats?.maxHp
                )
                assertTrue(
                    "Hydraulic Kick must unlock regardless of tutorialsEnabled",
                    COMBAT_TUTORIAL_SKILL_ID in disabledFixture.sessionStore.state.value.unlockedSkills
                )
            } finally {
                disabledFixture.viewModel.close()
            }
        } finally {
            vm.close()
        }
    }

    @Test
    fun skillKnockoutHoldsTheSpriteThroughImpactAndFiresOnlyForTheLethalHit() = runTest {
        val vm = createWeaknessRewardViewModel { testScheduler.currentTime }
        val fx = mutableListOf<CombatFxEvent>()
        backgroundScope.launch { vm.fxEvents.collect { fx += it } }
        runCurrent()
        try {
            vm.setBackgroundPaused(true)
            val target = "shock_weak_drone"
            val action = CombatAction.SkillUse("nova", "nova_shock_probe", listOf(target))
            val engine = CombatEngine()
            val updateState = CombatViewModel::class.java.getDeclaredMethod("updateState", Function1::class.java)
                .apply { isAccessible = true }
            val resolveHits: (CombatState) -> CombatState = { before ->
                val started = before.copy(log = before.log + CombatLogEntry.ActionQueued(before.round, "nova", action))
                val firstHit = engine.applyDamage(started, "nova", target, 1, "shock")
                val finishingHit = engine.applyDamage(firstHit, "nova", target, firstHit.combatants.getValue(target).hp, "shock")
                engine.applyDamage(finishingHit, "status_meltdown", target, 10, "burn")
            }
            updateState.invoke(vm, resolveHits)

            assertFalse(vm.state.value!!.combatants.getValue(target).isAlive)
            assertEquals(setOf(target), vm.pendingEnemyKnockouts.value)
            assertTrue(fx.filterIsInstance<CombatFxEvent.Knockout>().isEmpty())

            testScheduler.advanceTimeBy(600L)
            runCurrent()
            val hits = fx.filterIsInstance<CombatFxEvent.Impact>().filter { it.targetId == target }
            assertEquals(3, hits.size)
            assertEquals(listOf(false, true), hits.filter { it.sourceId == "nova" }.map { it.targetDefeated })
            assertFalse(hits.single { it.sourceId == "status_meltdown" }.targetDefeated)
            val knockout = fx.filterIsInstance<CombatFxEvent.Knockout>().single()
            assertEquals(target, knockout.targetId)
            assertEquals(setOf(target), vm.pendingEnemyKnockouts.value)

            testScheduler.advanceTimeBy(knockout.durationMs)
            runCurrent()
            assertTrue(vm.pendingEnemyKnockouts.value.isEmpty())
        } finally {
            vm.close()
        }
    }

    @Test
    fun scanDiscoversEnemyWeaknessEvenOnResistanceOrFinalBlow() = runTest {
        for (hp in listOf(90, 1)) {
            val runtime = createWeaknessRewardViewModel(hp = hp, resistance = 100)
            try {
                val initialHp = runtime.state.value!!.combatants["shock_weak_drone"]!!.hp
                val field = CombatViewModel::class.java.getDeclaredField("readyQueue").apply { isAccessible = true }
                @Suppress("UNCHECKED_CAST")
                (field.get(runtime) as MutableList<String>).add("nova")
                runtime.selectReadyPlayer("nova")
                assertTrue(runtime.skillsForPlayer("nova").none { it.id == "source_art_scan" })
                runtime.playerAttack("shock_weak_drone")
                runtime.onLungeFinished(runtime.lungeToken.value)
                runCurrent()
                assertTrue(runtime.state.value!!.combatants.getValue("shock_weak_drone").hp < initialHp)
                val enemy = runtime.state.value!!.combatants.getValue("shock_weak_drone")
                assertEquals(hp > 1, enemy.isAlive)
                assertTrue(enemy.statusEffects.none { it.id == "weak" })
                assertEquals(setOf("shock"), runtime.weaknessKnowledge.value.knownEnemyWeaknesses["shock_weak_drone"])
            } finally { runtime.viewModelScope.cancel() }
        }
    }

    @Test
    fun weaknessHitShowsCooldownRewardBanner() = runTest {
        val viewModel = createWeaknessRewardViewModel()
        assertTrue(viewModel.weaknessKnowledge.value.knownEnemyWeaknesses.isEmpty())
        val audioEvents = mutableListOf<CombatFxEvent.Audio>()
        backgroundScope.launch {
            viewModel.fxEvents.collect { event ->
                if (event is CombatFxEvent.Audio) {
                    audioEvents += event
                }
            }
        }
        runCurrent()
        val shockSkill = viewModel.skillsForPlayer("nova").first { it.id == "nova_shock_probe" }
        val readyQueueField = CombatViewModel::class.java.getDeclaredField("readyQueue")
        readyQueueField.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val readyQueue = readyQueueField.get(viewModel) as MutableList<String>
        readyQueue.add("nova")

        viewModel.selectReadyPlayer("nova")
        viewModel.useSkill(shockSkill, listOf("shock_weak_drone"))
        runCurrent()

        try {
            val banner = viewModel.combatBanner.value
            assertEquals(setOf("shock"), viewModel.weaknessKnowledge.value.knownEnemyWeaknesses["shock_weak_drone"])
            assertEquals("shock_weak_drone", viewModel.enemyTypeId("shock_weak_drone"))
            assertEquals("Weakness exploited", banner?.primary)
            assertTrue(banner?.secondary.orEmpty().contains("Shock Probe"))
            assertTrue(banner?.secondary.orEmpty().let { "ready" in it || "cooldown −1" in it })
            assertEquals("Nova", banner?.actorLabel)
            assertTrue(banner?.isPlayerActor == true)
            assertEquals(CombatBannerAccent.SHOCK, banner?.accent)
            assertEquals(CombatBannerIcon.BURST, banner?.icon)
            assertEquals(CombatBannerImportance.IMPORTANT, banner?.importance)
            assertTrue(banner?.tags.orEmpty().contains("Weakness"))
            assertTrue(banner?.tags.orEmpty().contains("Cooldown -1"))
            assertTrue(
                audioEvents.flatMap { it.commands }.any {
                    it is AudioCommand.Play && it.cueId == "battle_weakness_resolve"
                }
            )
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    @Test
    fun scanBannerIncludesActorWithoutSpendingOrAdvertisingOvercharge() = runTest {
        val viewModel = createWeaknessRewardViewModel()
        val stateField = CombatViewModel::class.java.getDeclaredField("_state").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val stateFlow = stateField.get(viewModel) as kotlinx.coroutines.flow.MutableStateFlow<CombatState?>
        val readyQueueField = CombatViewModel::class.java.getDeclaredField("readyQueue").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val readyQueue = readyQueueField.get(viewModel) as MutableList<String>
        try {
            val initial = requireNotNull(stateFlow.value)
            val novaState = initial.combatants.getValue("nova")
            stateFlow.value = initial.copy(
                combatants = initial.combatants + ("nova" to novaState.copy(momentum = 2))
            )
            readyQueue.add("nova")
            viewModel.selectReadyPlayer("nova")
            viewModel.playerAttack("shock_weak_drone")
            viewModel.onLungeFinished(viewModel.lungeToken.value)
            runCurrent()

            val banner = viewModel.combatBanner.value
            assertNotNull(banner)
            assertEquals("Scan", banner?.primary)
            assertEquals("Shock · Discord", banner?.secondary)
            assertEquals("Nova", banner?.actorLabel)
            assertTrue(banner?.isPlayerActor == true)
            assertFalse(banner?.secondary.orEmpty().contains("Overcharge"))
            assertEquals(3, viewModel.momentumFor("nova"))
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    @Test
    fun testPassiveSkillTreeStatBonusesAreAppliedToCombatant() {
        val player = Player(
            id = "nova",
            name = "Nova",
            level = 1,
            xp = 0,
            hp = 500,
            strength = 10,
            vitality = 10,
            agility = 10,
            focus = 10,
            luck = 10,
            skills = listOf("nova_strike"),
            miniIconPath = "",
            combatIconPath = ""
        )
        val enemy = Enemy(
            id = "echo_borer",
            name = "Echo-Borer",
            tier = "standard",
            hp = 55,
            strength = 6,
            vitality = 5,
            agility = 2,
            focus = 1,
            luck = 1,
            speed = 8,
            element = "physical",
            resistances = Resistances(),
            abilities = emptyList(),
            flavor = "",
            xpReward = 40,
            creditReward = 10,
            drops = emptyList(),
            description = "",
            portrait = "",
            sprite = emptyList(),
            attack = 6,
            apReward = 0
        )
        val passiveNode = SkillTreeNode(
            id = "nova_quiet_steps",
            name = "Quiet Steps",
            costAp = 1,
            effect = SkillNodeEffect(
                type = "buff",
                buffType = "speed",
                value = 5
            )
        )
        val worldAssets = mock<WorldAssetDataSource> {
            on { loadCharacters() } doReturn listOf(player)
            on { loadEnemies() } doReturn listOf(enemy)
            on { loadSkills() } doReturn emptyList()
            on { loadRooms() } doReturn emptyList()
            on { loadSkillNodes() } doReturn mapOf("nova_quiet_steps" to passiveNode)
        }
        val sessionStore = GameSessionStore().apply {
            unlockSkill("nova_quiet_steps")
        }
        val themeRepository = mock<ThemeRepository> {
            on { getTheme(any()) } doReturn null
            on { getStyle(any()) } doReturn null
        }
        val viewModel = CombatViewModel(
            worldAssets = worldAssets,
            combatEngine = CombatEngine(statusRegistry = StatusRegistry()),
            statusRegistry = StatusRegistry(),
            sessionStore = sessionStore,
            inventoryService = InventoryService(FakeItemCatalog()),
            itemCatalog = FakeItemCatalog(),
            levelingManager = LevelingManager(LevelingData(mapOf("1" to 0, "2" to 100))),
            progressionData = ProgressionData(),
            audioRouter = AudioRouter(AudioBindings()),
            themeRepository = themeRepository,
            environmentThemeManager = EnvironmentThemeManager(themeRepository),
            encounterCoordinator = EncounterCoordinator(),
            enemyIds = listOf(enemy.id),
            tutorialsEnabled = false,
            elapsedRealtime = { 1_000L }
        )
        val combatant = viewModel.combatState?.combatants?.get("nova")?.combatant
        assertNotNull(combatant)
        assertEquals(17, combatant!!.stats.speed)
    }

    private fun createMinimalCombatViewModel(enemySkillId: String): CombatViewModel {
        val player = Player(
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
            skills = listOf("nova_strike"),
            miniIconPath = "images/portraits/nova.png"
        )
        val enemy = Enemy(
            id = "scrap_bandit",
            name = "Scrap Bandit",
            tier = "normal",
            hp = 90,
            strength = 8,
            vitality = 6,
            agility = 5,
            focus = 3,
            luck = 2,
            speed = 4,
            element = "physical",
            resistances = Resistances(),
            abilities = listOf(enemySkillId),
            flavor = "A scavenger looking for trouble.",
            xpReward = 40,
            creditReward = 20,
            drops = emptyList(),
            description = "An opportunistic raider.",
            portrait = "",
            sprite = emptyList(),
            attack = 12,
            apReward = 1
        )
        val playerSkill = Skill(
            id = "nova_strike",
            name = "Nova Strike",
            character = player.id,
            type = "attack",
            basePower = 20,
            cooldown = 0,
            description = "A swift strike."
        )
        val enemySkill = Skill(
            id = enemySkillId,
            name = "Flashbang",
            character = "enemy",
            type = "enemy",
            basePower = 25,
            cooldown = 2,
            description = "Disorienting burst."
        )
        val worldAssets = mock<WorldAssetDataSource> {
            on { loadCharacters() } doReturn listOf(player)
            on { loadEnemies() } doReturn listOf(enemy)
            on { loadSkills() } doReturn listOf(playerSkill, enemySkill)
            on { loadRooms() } doReturn emptyList()
            on { loadSkillNodes() } doReturn emptyMap()
        }
        val combatEngine = mock<CombatEngine> {
            on { beginEncounter(any()) } doAnswer { invocation ->
                val setup = invocation.arguments[0] as CombatSetup
                val combatants = setup.allCombatants.associate { combatant ->
                    combatant.id to CombatantState(
                        combatant = combatant,
                        hp = combatant.stats.maxHp,
                        stability = combatant.stats.stability
                    )
                }
                CombatState(
                    turnOrder = setup.allCombatants.mapIndexed { index, combatant ->
                        TurnSlot(combatant.id, setup.allCombatants.size - index)
                    },
                    activeTurnIndex = 0,
                    combatants = combatants
                )
            }
        }
        val inventoryService = InventoryService(FakeItemCatalog()).apply { loadItems() }
        val themeRepository = mock<ThemeRepository> {
            on { getTheme(any()) } doReturn null
            on { getStyle(any()) } doReturn null
        }

        return CombatViewModel(
            worldAssets = worldAssets,
            combatEngine = combatEngine,
            statusRegistry = StatusRegistry(),
            sessionStore = GameSessionStore(),
            inventoryService = inventoryService,
            itemCatalog = FakeItemCatalog(),
            levelingManager = LevelingManager(LevelingData(mapOf("1" to 0, "2" to 100))),
            progressionData = ProgressionData(),
            audioRouter = AudioRouter(AudioBindings()),
            themeRepository = themeRepository,
            environmentThemeManager = EnvironmentThemeManager(themeRepository),
            encounterCoordinator = EncounterCoordinator(),
            enemyIds = listOf(enemy.id)
        )
    }

    @Test
    fun authoredFoundryRepairTargetsSquadAndCoolingTargetsCaster() {
        val vm = createMinimalCombatViewModel("torch_cut")
        try {
            val assets = WorldAssetDataSource(com.example.starborn.data.assets.AssetJsonReader(
                com.example.starborn.core.platform.DesktopAssetProvider(), com.example.starborn.core.MoshiProvider.instance))
            val skills = assets.loadSkills().associateBy { it.id }
            val method = CombatViewModel::class.java.getDeclaredMethod("determineSkillTargeting", Skill::class.java)
                .apply { isAccessible = true }
            assertEquals(com.example.starborn.feature.combat.viewmodel.SkillTargeting.ALL_ALLIES,
                method.invoke(vm, skills.getValue("field_weld")))
            assertEquals(com.example.starborn.feature.combat.viewmodel.SkillTargeting.SELF,
                method.invoke(vm, skills.getValue("slag_cooldown")))
        } finally {
            vm.viewModelScope.cancel()
        }
    }

    private fun createWeaknessRewardViewModel(hp: Int = 90, resistance: Int = 0, clock: () -> Long = { 1_000L }): CombatViewModel {
        val player = Player(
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
            skills = listOf("nova_shock_probe", "source_art_scan"),
            miniIconPath = "images/portraits/nova.png"
        )
        val enemy = Enemy(
            id = "shock_weak_drone",
            name = "Shock-Weak Drone",
            tier = "normal",
            hp = hp,
            statusResistance = resistance,
            strength = 8,
            vitality = if (hp == 1) 0 else 6,
            agility = 5,
            focus = 3,
            luck = 2,
            speed = 4,
            element = "physical",
            resistances = Resistances(shock = -100),
            abilities = emptyList(),
            flavor = "",
            xpReward = 40,
            creditReward = 20,
            drops = emptyList(),
            description = "A drone vulnerable to shock.",
            portrait = "",
            sprite = emptyList(),
            attack = 12,
            apReward = 1
        )
        val shockSkill = Skill(
            id = "nova_shock_probe",
            name = "Shock Probe",
            character = player.id,
            type = "active",
            basePower = 20,
            cooldown = 2,
            description = "A testing spark.",
            combatTags = listOf("shock")
        )
        val scanSkill = Skill(id = "source_art_scan", name = "Scan", character = player.id,
            type = "passive", basePower = 0, description = "Analyze weaknesses")
        val worldAssets = mock<WorldAssetDataSource> {
            on { loadCharacters() } doReturn listOf(player)
            on { loadEnemies() } doReturn listOf(enemy)
            on { loadSkills() } doReturn listOf(shockSkill, scanSkill)
            on { loadRooms() } doReturn emptyList()
            on { loadSkillNodes() } doReturn emptyMap()
        }
        val inventoryService = InventoryService(FakeItemCatalog()).apply { loadItems() }
        val themeRepository = mock<ThemeRepository> {
            on { getTheme(any()) } doReturn null
            on { getStyle(any()) } doReturn null
        }
        val statuses = StatusRegistry(listOf(StatusDefinition("weak", defaultDuration = 2)))
        return CombatViewModel(
            worldAssets = worldAssets,
            combatEngine = CombatEngine(statusRegistry = statuses),
            statusRegistry = statuses,
            sessionStore = GameSessionStore(),
            inventoryService = inventoryService,
            itemCatalog = FakeItemCatalog(),
            levelingManager = LevelingManager(LevelingData(mapOf("1" to 0, "2" to 100))),
            progressionData = ProgressionData(),
            audioRouter = AudioRouter(
                AudioBindings(
                    battle = mapOf(
                        "weakness_resolve" to "battle_weakness_resolve",
                        "wpn_nova_laser" to "wpn_nova_resonance_shot"
                    )
                )
            ),
            themeRepository = themeRepository,
            environmentThemeManager = EnvironmentThemeManager(themeRepository),
            encounterCoordinator = EncounterCoordinator(),
            enemyIds = listOf(enemy.id),
            tutorialsEnabled = false,
            random = com.example.starborn.domain.combat.SeededCombatRandom(9),
            elapsedRealtime = clock
        )
    }

    private data class TutorialFixture(
        val viewModel: CombatViewModel,
        val sessionStore: GameSessionStore
    )

    private fun createHeavyLiftingTutorialViewModel(
        roomId: String = "workshop_dock",
        unlockHydraulicKickInitially: Boolean = true,
        tutorialsEnabled: Boolean = true
    ): TutorialFixture {
        val player = Player(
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
            skills = listOf("nova_strike", COMBAT_TUTORIAL_SKILL_ID),
            miniIconPath = "images/portraits/nova.png"
        )
        val enemy = Enemy(
            id = "acoustic_bulwark",
            name = "Acoustic Bulwark",
            tier = "elite",
            hp = 120,
            strength = 7,
            vitality = 8,
            agility = 1,
            focus = 5,
            luck = 1,
            speed = 7,
            element = "physical",
            resistances = Resistances(),
            abilities = emptyList(),
            flavor = "",
            xpReward = 100,
            creditReward = 40,
            drops = emptyList(),
            description = "Shield trainer.",
            portrait = "",
            sprite = emptyList(),
            attack = 8,
            apReward = 0
        )
        val strike = Skill(
            id = "nova_strike",
            name = "Attack",
            character = "nova",
            type = "attack",
            basePower = 20,
            cooldown = 0,
            description = "A direct hit."
        )
        val hydraulicKick = Skill(
            id = COMBAT_TUTORIAL_SKILL_ID,
            name = "Hydraulic Kick",
            character = "nova",
            type = "active",
            description = "Breaks guards.",
            combatTags = listOf("dmg", "guard_break"),
            basePower = 110,
            cooldown = 2
        )
        val room = Room(
            id = "workshop_dock",
            env = "mine",
            title = "Loading Dock",
            backgroundImage = "",
            description = "",
            npcs = emptyList(),
            items = emptyList(),
            enemies = listOf(enemy.id),
            connections = emptyMap(),
            pos = listOf(0, 0),
            state = emptyMap(),
            actions = emptyList()
        )
        val worldAssets = mock<WorldAssetDataSource> {
            on { loadCharacters() } doReturn listOf(player)
            on { loadEnemies() } doReturn listOf(enemy)
            on { loadSkills() } doReturn listOf(strike, hydraulicKick)
            on { loadRooms() } doReturn listOf(room)
            on { loadSkillNodes() } doReturn emptyMap()
        }
        val statusRegistry = StatusRegistry(
            listOf(
                StatusDefinition(
                    id = "invulnerable",
                    incomingMultiplier = 0.0,
                    target = "enemy"
                )
            )
        )
        val sessionStore = GameSessionStore().apply {
            setRoom(roomId)
            startQuest("w1_sq03", track = true)
            setQuestStage("w1_sq03", "guard_break_training")
            if (unlockHydraulicKickInitially) {
                unlockSkill(COMBAT_TUTORIAL_SKILL_ID)
            }
        }
        val inventoryService = InventoryService(FakeItemCatalog()).apply { loadItems() }
        val themeRepository = mock<ThemeRepository> {
            on { getTheme(any()) } doReturn null
            on { getStyle(any()) } doReturn null
        }
        val viewModel = CombatViewModel(
            worldAssets = worldAssets,
            combatEngine = CombatEngine(statusRegistry = statusRegistry),
            statusRegistry = statusRegistry,
            sessionStore = sessionStore,
            inventoryService = inventoryService,
            itemCatalog = FakeItemCatalog(),
            levelingManager = LevelingManager(LevelingData(mapOf("1" to 0, "2" to 100))),
            progressionData = ProgressionData(),
            audioRouter = AudioRouter(AudioBindings()),
            themeRepository = themeRepository,
            environmentThemeManager = EnvironmentThemeManager(themeRepository),
            encounterCoordinator = EncounterCoordinator(),
            enemyIds = listOf(enemy.id),
            tutorialsEnabled = tutorialsEnabled,
            elapsedRealtime = { 1_000L }
        )
        return TutorialFixture(viewModel, sessionStore)
    }

    private fun createLoaderTutorialViewModel(
        withGuestJed: Boolean = false,
        loaderInspected: Boolean = false,
        tutorialsEnabled: Boolean = true
    ): TutorialFixture {
        val player = Player(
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
            skills = listOf("nova_strike", COMBAT_LOADER_SKILL_ID),
            miniIconPath = "images/portraits/nova.png"
        )
        val enemy = Enemy(
            id = "faulted_loader",
            name = "Faulted Loader",
            tier = "standard",
            hp = 45,
            strength = 5,
            vitality = 1,
            stability = 18,
            agility = 1,
            focus = 5,
            luck = 1,
            speed = 5,
            element = "physical",
            resistances = Resistances(shock = -50),
            abilities = emptyList(),
            flavor = "",
            xpReward = 50,
            creditReward = 20,
            drops = emptyList(),
            description = "Workshop loader.",
            portrait = "",
            sprite = emptyList(),
            attack = 6,
            apReward = 0
        )
        val strike = Skill(
            id = "nova_strike",
            name = "Attack",
            character = "nova",
            type = "attack",
            basePower = 20,
            cooldown = 0,
            description = "A direct hit."
        )
        val arcTether = Skill(
            id = COMBAT_LOADER_SKILL_ID,
            name = "Arc Tether",
            character = "nova",
            type = "active",
            description = "Shock attack.",
            combatTags = listOf("dmg", "shock"),
            basePower = 40,
            cooldown = 2
        )
        val room = Room(
            id = "workshop_yard",
            env = "mine",
            title = "Scrap Yard",
            backgroundImage = "",
            description = "",
            npcs = emptyList(),
            items = emptyList(),
            enemies = listOf(enemy.id),
            connections = emptyMap(),
            pos = listOf(0, 0),
            state = emptyMap(),
            actions = emptyList()
        )
        val worldAssets = mock<WorldAssetDataSource> {
            on { loadCharacters() } doReturn listOf(player)
            on { loadEnemies() } doReturn listOf(enemy)
            on { loadSkills() } doReturn listOf(strike, arcTether)
            on { loadRooms() } doReturn listOf(room)
            on { loadSkillNodes() } doReturn emptyMap()
        }
        val statusRegistry = StatusRegistry(emptyList())
        val sessionStore = GameSessionStore().apply {
            setRoom("workshop_yard")
            startQuest("w1_mq01", track = true)
            unlockSkill(COMBAT_LOADER_SKILL_ID)
            if (withGuestJed) setMilestone("ms_w1_mq01_jed_talked")
            if (loaderInspected) setMilestone("ms_w1_mq01_loader_inspected")
        }
        val inventoryService = InventoryService(FakeItemCatalog()).apply { loadItems() }
        val themeRepository = mock<ThemeRepository> {
            on { getTheme(any()) } doReturn null
            on { getStyle(any()) } doReturn null
        }
        val viewModel = CombatViewModel(
            worldAssets = worldAssets,
            combatEngine = CombatEngine(statusRegistry = statusRegistry),
            statusRegistry = statusRegistry,
            sessionStore = sessionStore,
            inventoryService = inventoryService,
            itemCatalog = FakeItemCatalog(),
            levelingManager = LevelingManager(LevelingData(mapOf("1" to 0, "2" to 100))),
            progressionData = ProgressionData(),
            audioRouter = AudioRouter(AudioBindings()),
            themeRepository = themeRepository,
            environmentThemeManager = EnvironmentThemeManager(themeRepository),
            encounterCoordinator = EncounterCoordinator(),
            enemyIds = listOf(enemy.id),
            tutorialsEnabled = tutorialsEnabled,
            elapsedRealtime = { 1_000L },
            random = object : CombatRandom {
                override fun nextDouble(from: Double, until: Double): Double = from + (until - from) / 2
                override fun nextInt(from: Int, until: Int): Int = from + (until - from) / 2
            }
        )
        return TutorialFixture(viewModel, sessionStore)
    }

    private class FakeItemCatalog : ItemCatalog {
        override fun load() = Unit
        override fun findItem(idOrAlias: String): Item? = null
    }

    private class SingleItemCatalog : ItemCatalog {
        override fun load() = Unit

        override fun findItem(idOrAlias: String): Item? {
            val key = idOrAlias.trim().lowercase(Locale.getDefault())
            return when (key) {
                "fiery_pepper", "fiery pepper" -> Item(
                    id = "fiery_pepper",
                    name = "Fiery Pepper",
                    type = "ingredient"
                )
                else -> null
            }
        }
    }
}
