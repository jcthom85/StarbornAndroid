package com.example.starborn.domain.playtest

import com.example.starborn.feature.combat.viewmodel.TargetRequirement
import com.example.starborn.feature.entitlement.FullGameAccessPolicy
import com.example.starborn.feature.entitlement.FullGameEntitlementUiState

import com.example.starborn.core.DispatcherProvider
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotEquals
import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.data.assets.CinematicAssetDataSource
import com.example.starborn.data.assets.CraftingAssetDataSource
import com.example.starborn.data.assets.DialogueAssetDataSource
import com.example.starborn.data.assets.EventAssetDataSource
import com.example.starborn.data.assets.ItemAssetDataSource
import com.example.starborn.data.assets.MilestoneAssetDataSource
import com.example.starborn.data.assets.QuestAssetDataSource
import com.example.starborn.data.assets.ShopAssetDataSource
import com.example.starborn.data.assets.ThemeAssetDataSource
import com.example.starborn.data.assets.ThemeStyleAssetDataSource
import com.example.starborn.data.assets.WorldAssetDataSource
import com.example.starborn.data.local.UserSettings
import com.example.starborn.data.local.UserSettingsStore
import com.example.starborn.data.repository.ItemRepository
import com.example.starborn.data.repository.MilestoneRepository
import com.example.starborn.data.repository.QuestRepository
import com.example.starborn.data.repository.ShopRepository
import com.example.starborn.data.repository.ThemeRepository
import com.example.starborn.domain.audio.AudioBindings
import com.example.starborn.domain.audio.AudioRouter
import com.example.starborn.domain.audio.VoiceoverController
import com.example.starborn.domain.cinematic.CinematicCoordinator
import com.example.starborn.domain.cinematic.CinematicService
import com.example.starborn.domain.combat.CombatAction
import com.example.starborn.domain.combat.CombatEngine
import com.example.starborn.domain.combat.CombatLogEntry
import com.example.starborn.domain.combat.WardenLockOn
import com.example.starborn.domain.combat.NovaWeaponUpgrades
import com.example.starborn.domain.combat.EncounterCoordinator
import com.example.starborn.domain.combat.SeededCombatRandom
import com.example.starborn.domain.combat.StatusRegistry
import com.example.starborn.domain.crafting.CraftingOutcome
import com.example.starborn.domain.crafting.CraftingService
import com.example.starborn.domain.dialogue.DialogueConditionEvaluator
import com.example.starborn.domain.dialogue.DialogueService
import com.example.starborn.domain.dialogue.DialogueTriggerHandler
import com.example.starborn.domain.dialogue.DialogueTriggerParser
import com.example.starborn.domain.event.EventHooks
import com.example.starborn.domain.event.EventManager
import com.example.starborn.domain.event.EventPayload
import com.example.starborn.domain.fishing.FishingService
import com.example.starborn.domain.inventory.InventoryService
import com.example.starborn.domain.leveling.ExplorationXpAwarder
import com.example.starborn.domain.leveling.LevelingManager
import com.example.starborn.domain.milestone.MilestoneRuntimeManager
import com.example.starborn.domain.model.DialogueLine
import com.example.starborn.domain.model.Enemy
import com.example.starborn.domain.model.GameEvent
import com.example.starborn.domain.model.Quest
import com.example.starborn.domain.model.Room
import com.example.starborn.domain.model.RoomAction
import com.example.starborn.domain.model.TravelAction
import com.example.starborn.feature.exploration.presentation.InlineActionTarget
import com.example.starborn.feature.exploration.presentation.buildInlineActionPlan
import com.example.starborn.feature.exploration.presentation.resolveRoomDarkness
import com.example.starborn.feature.exploration.presentation.resolveRoomDescription
import com.example.starborn.domain.model.actionKey
import com.example.starborn.domain.prompt.UIPromptManager
import com.example.starborn.domain.quest.QuestRuntimeManager
import com.example.starborn.domain.session.GameSaveRepository
import com.example.starborn.domain.session.GameSessionPersistence
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.domain.session.GameSessionStore
import com.example.starborn.domain.session.migrateOpeningNarrativeState
import com.example.starborn.domain.telemetry.NoOpPlaytestTelemetry
import com.example.starborn.domain.theme.EnvironmentThemeManager
import com.example.starborn.domain.tutorial.TutorialRuntimeManager
import com.example.starborn.feature.combat.viewmodel.CombatController as CombatViewModel
import com.example.starborn.feature.exploration.viewmodel.ShopDialogueAction
import com.example.starborn.feature.exploration.viewmodel.ExplorationController as ExplorationViewModel
import com.example.starborn.feature.hub.viewmodel.HubViewModel
import com.example.starborn.navigation.CombatResultPayload
import com.example.starborn.ui.events.UiEventBus
import com.squareup.moshi.Types
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import java.io.File
import java.util.ArrayDeque
import java.util.Locale
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
/**
 * Shared-runtime campaign coverage through public movement, visible actions, real combat,
 * and save/reload checkpoints. Missing routes or actions fail without fallback.
 * Uses virtual time and authored answers; physical controls and human discovery need playtesting.
 */
class LegalRouteCampaignRunnerTest {

    private val root = if (File("app/src/main/assets").exists()) File(".") else File("..")
    private val assets = File(root, "app/src/main/assets")
    private val moshi = MoshiProvider.instance
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var testScope: CoroutineScope
    private lateinit var saveDir: File
    private val systemsAudit by lazy { CampaignSystemsRouteAudit(AssetJsonReader(DesktopAssetProvider(listOf(assets)), moshi)) }
    private val assistance = mutableListOf<String>()
    private var exportWorld1Checkpoints = false
    private var exportProgressionSaves = false
    private var exportNarrativeReview = false
    private val publicCombats = mutableListOf<String>()
    private val prototypeSkillsUsed = mutableSetOf<String>()
    private val world3RewardObservations = mutableListOf<String>()
    private var recordSystemsAudit = false
    private var compareEarnedBossChoices = false
    private var compareEarnedGear = false
    private var focusStarts: MutableList<EarnedFight>? = null
    private var progressionRoute: String? = null
    private var linkCampaign: LinkCampaignTrace? = null
    private val progressionRows = mutableListOf<Map<String, Any?>>()
    private enum class SalvoResponse { INTERRUPT, GUARD, CHASSIS }

    private enum class BossChoice { BASELINE, GUARD, FIELD_PATCH, INTERRUPT }
    private var useProductionCrewRules = false
    private var playerCheckpointCombatAssist = false

    @Before
    fun setUp() {
        com.example.starborn.domain.combat.CombatPlaytestBridge.reset()
        useProductionCrewRules = false
        playerCheckpointCombatAssist = false
        exportNarrativeReview = false
        publicCombats.clear()
        world3RewardObservations.clear()
        assistance.clear()
        prototypeSkillsUsed.clear()
        recordSystemsAudit = false
        compareEarnedBossChoices = false
        compareEarnedGear = false
        progressionRoute = null
        progressionRows.clear()
        Dispatchers.setMain(testDispatcher)
        testScope = CoroutineScope(SupervisorJob() + testDispatcher)
        saveDir = File(System.getProperty("java.io.tmpdir"), "starborn-legal-runner-${System.nanoTime()}").apply { mkdirs() }
    }

    @After
    fun tearDown() {
        testScope.cancel()
        Dispatchers.resetMain()
        saveDir.deleteRecursively()
    }

    @Test
    fun crewBuildsAcrossSeedsProduceComparableCombatEvidence() {
        val reader = AssetJsonReader(DesktopAssetProvider(listOf(assets)), moshi)
        val middle = requireNotNull(WorldAssetDataSource(reader).loadCrewCheckpoint("middle"))
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = middle)
        try {
            val runner = LegalCampaignAgent(h)
            runner.prepareWorld5Supplies()
            val prepared = h.saveSlot(8)
            assertEquals(middle.playerAp, prepared.playerAp)
            assertTrue(prepared.purchasedSkillNodes.isEmpty())
            assertEquals(6, prepared.inventory["medkit_plus"])
            assertEquals(6, prepared.activeMealBuff?.speedBonus)
            val preparationLog = publicCombats.toList()
            h.sessionStore.restore(requireNotNull(h.worldDataSource.loadCrewCheckpoint("early")))
            h.inventoryService.restore(h.sessionStore.state.value.inventory)
            h.settle()
            runner.prepareWorld4Rest()
            val early = h.saveSlot(8)
            h.sessionStore.restore(requireNotNull(h.worldDataSource.loadCrewCheckpoint("late")))
            h.inventoryService.restore(h.sessionStore.state.value.inventory)
            h.settle()
            h.explorationVm.useInventoryItem("orbital_glimmer_tonic")
            h.settle()
            h.restAtVisibleStop()
            val late = h.saveSlot(8)
            CrewBalanceExperiment(reader, testDispatcher).run(mapOf("early" to early, "middle" to prepared, "late" to late), preparationLog)
        } finally { h.close() }
    }

    @Test
    fun compareCombatEconomyFromEarnedStarts() = withEarnedDock(CrewBalanceExperiment::compareEconomy)

    @Test
    fun compareDeliberateMomentumSaving() = withEarnedDock(CrewBalanceExperiment::compareSaving)

    private fun withEarnedDock(run: (CrewBalanceExperiment, GameSessionState) -> Unit) {
        useProductionCrewRules = true
        val reader = AssetJsonReader(DesktopAssetProvider(listOf(assets)), moshi)
        val ring = requireNotNull(WorldAssetDataSource(reader).loadCrewCheckpoint("middle"))
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = ring)
        val afterDock = try {
            val agent = LegalCampaignAgent(h)
            agent.prepareWorld5Supplies()
            agent.performAction("w5_mq21_force_dock")
            h.playPublicEncounter("orbital_fighter")
            assertTrue(assistance.isEmpty())
            val earned = h.saveSlot(8)
            assertTrue("ms_w5_fighter_screen_broken" in earned.completedMilestones)
            assertEquals(earned, h.loadSlot(8))
            earned
        } finally { h.close() }
        run(CrewBalanceExperiment(reader, testDispatcher), afterDock)
    }

    @Test
    fun compareNovaWeaponUpgrades() {
        useProductionCrewRules = true
        val reader = AssetJsonReader(DesktopAssetProvider(listOf(assets)), moshi)
        CrewBalanceExperiment(reader, testDispatcher).compareNovaWeaponUpgrades()
    }

    @Test
    fun compareLateWeaponsAndArmorInWorldsFiveAndSix() {
        val reader = AssetJsonReader(DesktopAssetProvider(listOf(assets)), moshi)
        val source = WorldAssetDataSource(reader)
        val ring = requireNotNull(source.loadCrewCheckpoint("middle"))
        val late = requireNotNull(source.loadCrewCheckpoint("late"))
        CrewBalanceExperiment(reader, testDispatcher).compareLateGear(ring, late)
    }

    @Test
    fun ringAndSourceWeaponsAreEarnedThroughCampaignActions() {
        useProductionCrewRules = true
        val reader = AssetJsonReader(DesktopAssetProvider(listOf(assets)), moshi)
        val source = WorldAssetDataSource(reader)
        val ring = requireNotNull(source.loadCrewCheckpoint("middle"))
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = ring)
        try {
            val agent = LegalCampaignAgent(h)
            agent.prepareWorld5Supplies()
            agent.performAction("w5_mq21_force_dock")
            h.playPublicEncounter("orbital_fighter")
            agent.performAction("w5_mq21_force_dock")
            agent.performAction("w5_mq21_hack_airlock")
            agent.navigateLegalPath("orbital_customs_lounge")
            h.buyAtVisibleShop("orbital_dispensary", "orion_lifeline_focus", 1)
            h.explorationVm.equipWeapon("orion", "orion_lifeline_focus")
            h.settle()
            assertEquals("orion_lifeline_focus", h.sessionStore.state.value.equippedWeapons["orion"])

            agent.navigateLegalPath("orbital_solarium")
            agent.performAction("w5_mq22_cross_solarium_scene")
            agent.finishDialogue("begin")
            agent.navigateLegalPath("orbital_grand_concourse")
            h.playPublicEncounter("customs_screener")
            agent.navigateLegalPath("orbital_security_hub")
            h.playPublicEncounter("compliance_officer")
            agent.navigateLegalPath("orbital_service_shaft")
            agent.performAction("w5_mq22_traverse_shaft")
            agent.navigateLegalPath("orbital_zero_g_junction")
            agent.performAction("magnetic clamp console")
            agent.travelDirection("east")
            assertEquals("orbital_breached_avionics_lab", h.sessionStore.state.value.roomId)

            fun dismissLoot() {
                repeat(6) {
                    h.explorationVm.dismissNarration()
                    h.explorationVm.dismissPrompt()
                    h.settle()
                }
            }
            val beforeVault = h.inventoryService.snapshot().getOrDefault("composite_plate", 0)
            agent.performAction("experimental ai sub-vault")
            dismissLoot()
            assertEquals(beforeVault + 1, h.inventoryService.snapshot().getOrDefault("composite_plate", 0))
            // A previous save can already have opened the main vault.
            h.saveSlot(8)
            h.loadSlot(8)
            val beforeBench = h.inventoryService.snapshot().getOrDefault("wiring_bundle", 0)
            agent.performAction("recoil test bench")
            dismissLoot()
            assertEquals(beforeBench + 1, h.inventoryService.snapshot().getOrDefault("wiring_bundle", 0))
            assertTrue(h.inventoryService.hasItem("schematic_caliper_carbine"))
            agent.craftItem("craft_nova_caliper_carbine", "nova_caliper_carbine")
            assertEquals(beforeVault, h.inventoryService.snapshot().getOrDefault("composite_plate", 0))
            assertEquals(beforeBench, h.inventoryService.snapshot().getOrDefault("wiring_bundle", 0))
            h.explorationVm.equipWeapon("nova", "nova_caliper_carbine")
            h.settle()
            assertEquals("nova_caliper_carbine", h.saveSlot(8).equippedWeapons["nova"])
            h.loadSlot(8)
            assertTrue(h.sessionStore.state.value.roomStates["orbital_breached_avionics_lab"]
                ?.get("w5_caliper_bench_searched") == true)
            assertFalse(h.explorationVm.uiState.value.actions.any { it.name == "recoil test bench" })
            assertFalse(h.inventoryService.hasItem("schematic_caliper_carbine"))
            assertEquals(beforeBench, h.inventoryService.snapshot().getOrDefault("wiring_bundle", 0))
        } finally { h.close() }

        val late = requireNotNull(source.loadCrewCheckpoint("late"))
        val forest = "source_gh0st_nightmare_node_scale_02"
        val g = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = late)
        try {
            val agent = LegalCampaignAgent(g)
            g.restAtVisibleStop()
            agent.navigateLegalPath(forest)
            agent.performAction("tool wrap")
            assertFalse(g.inventoryService.hasItem("gh0st_quiet_edge"))
            g.explorationVm.dismissNarration()
            g.settle()
            agent.navigateLegalPath("source_gh0st_kill_suite")
            g.playPublicEncounter("endless_war_echo")
            agent.navigateLegalPath(forest)
            agent.performAction("tool wrap")
            assertEquals(1, g.inventoryService.snapshot().getOrDefault("gh0st_quiet_edge", 0))
            g.explorationVm.equipWeapon("gh0st", "gh0st_quiet_edge")
            g.settle()
            assertEquals("gh0st_quiet_edge", g.saveSlot(8).equippedWeapons["gh0st"])
            g.loadSlot(8)
            agent.performAction("tool wrap")
            assertEquals(1, g.inventoryService.snapshot().getOrDefault("gh0st_quiet_edge", 0))
            assertTrue(assistance.isEmpty())
        } finally { g.close() }

        val migrated = late.copy(
            roomId = forest,
            activeQuests = late.activeQuests - "w6_mq26",
            completedQuests = late.completedQuests + "w6_mq26",
            completedMilestones = late.completedMilestones + "ms_w6_mq26_complete"
        )
        val oldSave = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = migrated)
        try {
            LegalCampaignAgent(oldSave).performAction("tool wrap")
            assertEquals(1, oldSave.inventoryService.snapshot().getOrDefault("gh0st_quiet_edge", 0))
        } finally { oldSave.close() }
    }

    @Test
    fun crewPrototypeProducesEarnedCheckpoints() {
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope, prototypeBranch = null)
        try {
            val runner = LegalCampaignAgent(h)
            runner.playWorld1()
            runner.playWorld2()
            runner.playWorld3()
            val checkpoints = linkedMapOf<String, GameSessionState>()
            fun capture(id: String, expectedAp: Int) {
                h.settle()
                val earned = h.saveSlot(8)
                var reset = earned.copy(progressionPrototypeVersion = 1,
                    playerAp = earned.playerAp + h.recordedApPurchases.values.sum(), purchasedSkillNodes = emptyMap(),
                    unlockedSkills = earned.unlockedSkills - h.recordedApPurchases.keys, progressionAwardClaims = emptySet())
                reset.completedQuests.forEach { reset = com.example.starborn.domain.leveling.NovaBuildPrototype.awardCompletedQuest(reset, it) }
                listOf("orion", "gh0st").filter { it in reset.partyMembers }.forEach { reset = com.example.starborn.domain.leveling.NovaBuildPrototype.awardRecruitment(reset, it) }
                reset = com.example.starborn.domain.leveling.CrewBuildPrototype.grantCore(reset)
                assertEquals("Earned AP at $id", expectedAp, reset.playerAp)
                assertTrue(reset.partyMembers.containsAll(listOf("nova", "zeke", "orion", "gh0st")))
                assertTrue(reset.pendingBattleJson.isBlank())
                assertNull(reset.battleCheckpoint)
                checkpoints[id] = reset
            }
            capture("early", 26)
            runner.playWorld4()
            capture("middle", 36)
            runner.playWorld5()
            capture("late", 44)
            assertTrue("Checkpoint routes must use real combat without assisted actions", assistance.isEmpty())
            val adapter = moshi.adapter(GameSessionState::class.java).indent("  ")
            val directory = File(assets, "playtest").apply { mkdirs() }
            checkpoints.forEach { (id, state) ->
                val json = adapter.toJson(state)
                assertEquals(state, adapter.fromJson(json))
                if (System.getenv("STARBORN_REGENERATE_CREW_CHECKPOINTS") == "1") {
                    File(directory, "crew_$id.json").writeText(json + "\n")
                } else {
                    val packaged = requireNotNull(h.worldDataSource.loadCrewCheckpoint(id))
                    assertEquals(state.playerAp, packaged.playerAp)
                    assertEquals(state.partyMemberLevels, packaged.partyMemberLevels)
                    assertEquals(state.partyMemberXp, packaged.partyMemberXp)
                    assertEquals(state.completedQuests, packaged.completedQuests)
                    assertEquals(state.completedMilestones, packaged.completedMilestones)
                    assertEquals(state.inventory, packaged.inventory)
                    assertEquals(state.equippedWeapons, packaged.equippedWeapons)
                    assertEquals(state.equippedArmors, packaged.equippedArmors)
                }
            }
            File("build/reports/progression-prototype/crew-checkpoints.txt").apply {
                requireNotNull(parentFile).mkdirs()
                writeText("Derived from the baseline public campaign route through World 5; seed 17; zero assisted actions.\n" +
                    "Opening fixture: 1 cryo_inductor + 2 scrap_metal for the mandatory recipe; no AP or XP grants.\n" +
                    "Snapshots refund only the two logged test-route AP purchases and backfill proposed rewards from completed quests/recruitments. These are experimental checkpoints, not prototype-route balance passes.\n" +
                    checkpoints.entries.joinToString("\n") { (id, s) -> "$id: room=${s.roomId} AP=${s.playerAp} levels=${s.partyMemberLevels} weapons=${s.equippedWeapons} armor=${s.equippedArmors} inventory=${s.inventory}" } +
                    "\n" + publicCombats.joinToString("\n"))
            }
        } finally { h.close() }
    }

    @Test
    fun `Nova saboteur earned world one and two route buys and uses real talents`() = playNovaPrototypeRoute("Saboteur")

    @Test
    fun `Nova improviser earned world one and two route buys and uses real talents`() = playNovaPrototypeRoute("Improviser")

    private fun playNovaPrototypeRoute(branch: String) {
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope, prototypeBranch = branch)
        try {
            val agent = LegalCampaignAgent(h)
            agent.playWorld1()
            val w1 = h.sessionStore.state.value
            assertTrue("Existing route includes Heavy Lifting optional training", "w1_sq03" in w1.completedQuests)
            assertEquals(8, w1.playerAp + w1.purchasedSkillNodes.values.sum())
            assertEquals(3, w1.purchasedSkillNodes.size)
            val w1Save = h.saveSlot(8)
            assertEquals(w1.purchasedSkillNodes, w1Save.purchasedSkillNodes)
            agent.playWorld2()
            val after = h.sessionStore.state.value
            assertTrue("Prototype routes require no assisted actions", assistance.isEmpty())
            assertEquals(16, after.playerAp + after.purchasedSkillNodes.values.sum())
            assertEquals(6, after.purchasedSkillNodes.values.sum())
            val expected = if (branch == "Saboteur") "nova_breaker_bolt" else "nova_scatter_charge"
            assertTrue("Earned move must be used through public combat controls: $expected", expected in prototypeSkillsUsed)
            val saved = h.saveSlot(8)
            val restored = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = saved)
            try {
                restored.loadSlot(8)
                restored.explorationVm.openSkillTree("nova")
                restored.settle()
                assertEquals(6, restored.explorationVm.uiState.value.skillTreeOverlay?.apInvested)
                assertEquals(saved.purchasedSkillNodes, restored.sessionStore.state.value.purchasedSkillNodes)
            } finally { restored.close() }
            File("build/reports/progression-prototype/${branch.lowercase()}.txt").apply {
                parentFile.mkdirs()
                writeText("Earned World 1/2 prototype route; seed 17; no assisted actions.\n" +
                    "AP earned=16 (14 main route + 2 optional training), paid=6, available=${after.playerAp}; purchases=${after.purchasedSkillNodes}\n" +
                    "Publicly used moves=$prototypeSkillsUsed\n" + publicCombats.joinToString("\n"))
            }
        } finally { h.close() }
    }

    @Test
    fun `public gear controls reject unowned gear and incompatible character weapons`() {
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope)
        try {
            h.explorationVm.equipWeapon("nova", "nova_arc_carbine")
            h.explorationVm.equipArmor("nova", "titan_exo_plate")
            h.explorationVm.equipWeapon("nova", "zeke_shock_fists")
            h.settle()
            assertEquals("mining_pistol", h.sessionStore.state.value.equippedWeapons["nova"])
            assertEquals("nova_flux_liner", h.sessionStore.state.value.equippedArmors["nova"])
            assertFalse("Rejected gear must not be unlocked", "nova_arc_carbine" in h.sessionStore.state.value.unlockedWeapons)
            assertFalse("Incompatible weapon must not be unlocked", "zeke_shock_fists" in h.sessionStore.state.value.unlockedWeapons)
        } finally { h.close() }
    }

    @Test
    fun `opening route earns combat victory and survives reload without assisted actions`() {
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope)
        try {
            LegalCampaignAgent(h).playOpening()
            assertTrue("Opening must contain no fallback actions", assistance.isEmpty())
            assertTrue(h.sessionStore.state.value.completedQuests.contains("w1_mq01"))
            assertTrue(h.inventoryService.hasItem("functional_cryo_inductor"))
            val saved = h.saveSlot(7)
            val restored = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = saved)
            try {
                assertEquals(saved, restored.loadSlot(7))
                assertEquals(saved.inventory, restored.inventoryService.snapshot())
            } finally { restored.close() }
            File("build/reports/campaign-systems/public-opening-route.txt").apply {
                requireNotNull(parentFile).mkdirs()
                writeText("PASS: public movement, Jed dialogue grant, equipment, authored loader encounter, production ATB and AI, crafting, quest completion, save/reload.\nAssisted actions: 0\n" + publicCombats.joinToString("\n") + "\n")
            }
        } finally { h.close() }
    }

    @Test
    fun productionOpeningEarnsItsFirstApAndPreservesItsSingleSuit() = verifyProductionOpening(inspectLoader = true)

    @Test
    fun productionOpeningCanFinishWhenThePlayerEngagesTheLoaderBeforeReadingItsStrip() = verifyProductionOpening(inspectLoader = false)

    @Test
    fun productionOpeningAllowsLeavingTheBenchAndRepairingInTheYard() =
        verifyProductionOpening(inspectLoader = true, fieldRepair = true, stepOut = true)

    @Test
    fun productionOpeningSupportsDirectBypassWithoutScouting() =
        verifyProductionOpening(inspectLoader = false, fieldRepair = false)

    private fun verifyProductionOpening(
        inspectLoader: Boolean, fieldRepair: Boolean = !inspectLoader, stepOut: Boolean = false
    ) {
        useProductionCrewRules = true
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope)
        try {
            assertEquals(mapOf("mining_pistol" to 1, "nova_flux_liner" to 1), h.sessionStore.state.value.inventory)
            assertEquals(0, h.sessionStore.state.value.playerAp)
            LegalCampaignAgent(h).playOpening(inspectLoader, collectSnack = true, fieldRepair = fieldRepair, stepOut = stepOut, checkpoints = true)
            val state = h.sessionStore.state.value
            assertTrue(assistance.isEmpty())
            assertEquals(2, state.playerAp)
            assertEquals(1, state.inventory["nova_flux_liner"])
            assertEquals("nova_flux_liner", state.equippedArmors["nova"])
            val quest = requireNotNull(h.questRepository.questById("w1_mq01"))
            assertEquals(quest.stages.flatMap { it.tasks }.map { it.id }.toSet(), state.questTasksCompleted["w1_mq01"])
            assertEquals(inspectLoader, "ms_w1_mq01_loader_inspected" in state.completedMilestones)
            val saved = h.saveSlot(7)
            h.sessionStore.addAp(99)
            assertEquals(saved, h.loadSlot(7))
            assertEquals(2, h.sessionStore.state.value.playerAp)
            assertEquals(1, h.inventoryService.snapshot()["starbar_crunch"])
            assertEquals("starbar_crunch", h.sessionStore.state.value.equippedItems["nova:snack"])
            assertEquals(true, h.sessionStore.state.value.roomStates["pit_kitchen"]?.get("shift_ration_tin_opened"))
            val branch = (if (inspectLoader) "read-strip" else "fight-first") +
                if (stepOut) "-return" else if (fieldRepair == inspectLoader) "-bench" else ""
            File("build/reports/world1-opening/$branch.txt").apply {
                requireNotNull(parentFile).mkdirs()
                writeText("Production crew; no seeded inventory/AP; real loader victory; first quest and every task complete; AP=2; one Flux Liner; save/reload; assisted actions=0.\n" + publicCombats.joinToString("\n"))
            }
        } finally { h.close() }
    }

    @Test
    fun jedsItemPickupsAppearInOrderAndSurviveRestartBeforeTheLoader() {
        useProductionCrewRules = true
        val first = ProductionCampaignHarness(saveDir, testDispatcher, testScope)
        val atHandoff = try {
            val agent = LegalCampaignAgent(first)
            agent.performAction("w1_mq01_turn_on_bunk_light")
            agent.performAction("w1_mq01_inspect_safety_fault")
            for ((room, exit) in listOf("pit_L1_landing" to "west", "pit_mess" to "north", "pit_showers" to "east")) {
                agent.navigateLegalPath(room)
                assertTrue("Meet Jed before leaving through $room", exit in first.explorationVm.uiState.value.blockedDirections)
            }
            agent.navigateLegalPath("pit_jed_bunk")
            agent.talkToNpc("Jed")
            val promptState = first.promptManager.state.value
            val pickups = (listOfNotNull(promptState.current) + promptState.queue)
                .filterIsInstance<com.example.starborn.domain.prompt.ItemGrantedPrompt>()
            assertEquals(listOf("cryo_inductor" to 1, "scrap_metal" to 2, "ration_pack" to 1),
                pickups.map { it.itemId to it.quantity })
            assertEquals(listOf(1, 2, 3), pickups.map { it.sequenceIndex })
            assertTrue(pickups.all { it.sequenceTotal == 3 })
            assertNotNull(pickups.map { it.sequenceId }.distinct().single())
            val expectedKit = mapOf("mining_pistol" to 1, "nova_flux_liner" to 1, "cryo_inductor" to 1,
                "scrap_metal" to 2, "ration_pack" to 1)
            assertEquals(expectedKit, first.inventoryService.snapshot())
            assertEquals("mining_pistol", first.sessionStore.state.value.equippedWeapons["nova"])
            assertEquals("nova_flux_liner", first.sessionStore.state.value.equippedArmors["nova"])
            first.saveSlot(6)
        } finally { first.close() }
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = atHandoff)
        try {
            val agent = LegalCampaignAgent(h)
            assertEquals(atHandoff.inventory, h.inventoryService.snapshot())
            assertTrue("Reload must not replay pickup cards", h.promptManager.state.value.queue.isEmpty())
            assertEquals("mining_pistol", h.sessionStore.state.value.equippedWeapons["nova"])
            assertEquals("nova_flux_liner", h.sessionStore.state.value.equippedArmors["nova"])
            assertNull("Starting gear should not trigger the first-new-gear tutorial", h.promptManager.state.value.current)
            agent.navigateLegalPath("workshop_yard")
            assertTrue("No early shift clearance", "west" in h.explorationVm.uiState.value.blockedDirections)
            assertTrue("Loader guards the bench", "north" in h.explorationVm.uiState.value.blockedDirections)
            agent.navigateLegalPath("trade_entrance")
            assertTrue("Delivery gate is bolted from inside", "west" in h.explorationVm.uiState.value.blockedDirections)
            agent.navigateLegalPath("workshop_yard")
            agent.performAction("w1_mq01_inspect_loader_relay")
            h.playPublicEncounter("faulted_loader")
            assertTrue("ms_w1_mq01_loader_cleared" in h.sessionStore.state.value.completedMilestones)
            assertTrue(assistance.isEmpty())
        } finally { h.close() }
    }

    @Test
    fun productionWorld1ReachesTheWorld2HandoffWithEarnedResourcesAndSaveParity() {
        useProductionCrewRules = true
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope)
        try {
            assertEquals(mapOf("mining_pistol" to 1, "nova_flux_liner" to 1), h.sessionStore.state.value.inventory)
            LegalCampaignAgent(h).playWorld1()
            val state = h.sessionStore.state.value
            assertTrue(assistance.isEmpty())
            assertTrue((1..5).all { "w1_mq0$it" in state.completedQuests })
            assertTrue("w1_sq03" in state.completedQuests)
            assertEquals(8, state.playerAp) // Six main-route AP plus the required certification's two.
            assertEquals("sector9_crash_site", state.roomId)
            assertTrue("w2_mq01" in state.activeQuests)
            val saved = h.saveSlot(7)
            // The demo resumes from the automatic slot, even if the player never opened Save.
            val wreck = runBlocking {
                h.persistence.writeAutosave(state)
                requireNotNull(h.persistence.readAutosave())
            }
            assertEquals(saved, wreck)
            assertTrue(wreck.pendingEventCinematics.isEmpty())
            assertEquals("w2_mq01", wreck.trackedQuestId)
            fun gated(access: FullGameEntitlementUiState, playing: Boolean = false) =
                FullGameAccessPolicy.shouldShowDemoGate(
                    wreck.worldId, wreck.roomId, wreck.hubId, access, cinematicActive = playing
                )
            val demo = FullGameEntitlementUiState()
            assertFalse(gated(demo, playing = true))
            assertTrue(gated(demo))
            assertFalse(gated(demo.copy(playPurchaseUnlocked = true)))
            assertFalse(gated(demo.copy(betaFounderUnlocked = true)))
            h.sessionStore.addAp(99)
            assertEquals(saved, h.loadSlot(7))
            assertEquals(8, h.sessionStore.state.value.playerAp)
            File("build/reports/world1-opening/world1-handoff.txt").apply {
                requireNotNull(parentFile).mkdirs()
                writeText("Production crew; no seeded inventory/AP; five main quests plus required certification; actual combat; World 2 handoff; AP=8; save parity; assisted actions=0.\n" + publicCombats.joinToString("\n"))
            }
        } finally { h.close() }
    }

    // Observe the same public route used for acceptance. Never seed inventory or skip a victory.
    internal fun sectorNineRoute(launchBay: GameSessionState? = null, manifest: Boolean = false): Map<String, GameSessionState> {
        useProductionCrewRules = true
        val initial = if (manifest) world1Checkpoint("w1_mq05") else launchBay
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = initial)
        val stages = linkedMapOf<String, GameSessionState>()
        try {
            h.settle()
            val agent = LegalCampaignAgent(h)
            if (initial == null) agent.playWorld1() else agent.finishWorld1Launch()
            stages["exit"] = h.saveSlot(7)
            assertEquals("sector9_crash_site", stages.getValue("exit").roomId)
            assertEquals(8, stages.getValue("exit").playerAp)
            val route = if (launchBay != null) "geared" else if (manifest) "manifest" else "main"
            val clock = testDispatcher.scheduler.currentTime
            val started = System.nanoTime()
            val log = mutableListOf("stage,virtual_ms,wall_ms,walks,unique_rooms,actions,cross_node")
            agent.measuring = true
            fun mark(stage: String) {
                log += listOf(stage, testDispatcher.scheduler.currentTime - clock, (System.nanoTime() - started) / 1_000_000,
                    agent.walks, agent.walkedRooms.size, agent.actions, agent.crossings).joinToString(",")
            }
            agent.playWorld2(completionist = launchBay != null, observe = { stage ->
                mark(stage)
                stages[stage] = h.sessionStore.state.value
            })
            mark("landing")
            File(root, "build/reports/world2-combat-audit/$route-pacing.csv").apply {
                parentFile!!.mkdirs()
                writeText(log.joinToString("\n"))
            }
            stages["landing"] = h.saveSlot(9)
            assertTrue(assistance.isEmpty())
            return stages
        } finally { h.close() }
    }

    private fun world1Checkpoint(id: String): GameSessionState {
        val reader = AssetJsonReader(DesktopAssetProvider(listOf(assets, File(root, "app/src/debug/assets"))), moshi)
        return requireNotNull(WorldAssetDataSource(reader).loadWorld1Checkpoint(id))
    }

    @Test
    fun productionWorld1LockdownSweepSurvivesInterruptionAndRetreatButStaysClearedAfterVictory() {
        useProductionCrewRules = true
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = world1Checkpoint("w1_mq04"))
        try {
            val agent = LegalCampaignAgent(h)
            agent.navigateLegalPath("launch_access")
            val before = h.sessionStore.state.value
            val sweep = "w1_launch_access_sweep"
            h.explorationVm.engageEnemy("echo_borer")
            h.settle()
            val armed = h.sessionStore.state.value.pendingBattleJson
            assertTrue(armed.contains(sweep))
            val enemies = requireNotNull(moshi.adapter(com.example.starborn.domain.combat.EncounterDescriptor::class.java)
                .fromJson(armed)).enemies.map { it.enemyId }
            assertEquals(setOf("siren_skimmer", "echo_borer"), enemies.toSet())
            val combat = h.publicCombat(enemies, seed = 17)
            val saved = try {
                combat.onScreenReady()
                for (tick in 0 until 200) {
                    testDispatcher.scheduler.advanceTimeBy(50)
                    testDispatcher.scheduler.runCurrent()
                    combat.selectReadyPlayer("nova")
                    if (combat.awaitingAction.value == "nova") break
                }
                assertEquals("nova", combat.awaitingAction.value)
                combat.playerAttack("echo_borer")
                testDispatcher.scheduler.advanceTimeBy(500)
                testDispatcher.scheduler.runCurrent()
                val state = requireNotNull(combat.combatState)
                assertTrue(state.log.filterIsInstance<CombatLogEntry.ActionQueued>().any { it.actorId == "nova" })
                assertNull(state.outcome)
                val checkpoint = requireNotNull(h.sessionStore.state.value.battleCheckpoint)
                runBlocking { h.persistence.writeAutosave(h.sessionStore.state.value) }
                val saved = requireNotNull(runBlocking { h.persistence.readAutosave() })
                assertEquals(armed, saved.pendingBattleJson)
                assertEquals(checkpoint.partyMemberHp, saved.partyMemberHp)
                assertEquals(checkpoint.inventory, saved.inventory)
                assertNull(saved.battleCheckpoint)
                saved
            } finally { combat.close() }
            h.sessionStore.restore(saved)
            h.inventoryService.restore(saved.inventory)
            h.settle()
            h.playPublicEncounter("echo_borer", pending = true, retreat = true)
            assertTrue("echo_borer" in h.explorationVm.uiState.value.enemies)
            assertEquals(before.playerXp, h.sessionStore.state.value.playerXp)
            assertEquals(before.playerCredits, h.sessionStore.state.value.playerCredits)
            h.playPublicEncounter("echo_borer")
            fun assertCleared() {
                val ui = h.explorationVm.uiState.value
                assertTrue("Enemies left in ${ui.currentRoom?.id}: ${ui.enemies}", ui.enemies.isEmpty())
                assertTrue(ui.visualEnemyParties.isEmpty())
                assertNull(ui.enemyAggression)
                assertTrue(h.sessionStore.state.value.pendingBattleJson.isBlank())
                assertNull(h.sessionStore.state.value.battleCheckpoint)
            }
            assertCleared()
            assertEquals(true, h.sessionStore.state.value.enemyPartyStates[sweep]?.defeated)
            agent.navigateLegalPath("launch_lift")
            agent.finishDialogue("correct")
            // Resting deliberately repopulates the sweep. Check ordinary room changes first.
            h.playPublicEncounter("acoustic_bulwark")
            assertCleared()
            val paid = h.saveSlot(8)
            h.loadSlot(8)
            assertCleared()
            agent.navigateLegalPath("launch_access")
            assertCleared()
            agent.navigateLegalPath("launch_lift")
            assertCleared()
            assertEquals(paid.playerXp, h.sessionStore.state.value.playerXp)
            assertEquals(paid.playerCredits, h.sessionStore.state.value.playerCredits)
            h.restAtVisibleStop()
            assertCleared()
            agent.navigateLegalPath("launch_access")
            assertTrue("Rest should repopulate the ordinary patrol", "echo_borer" in h.explorationVm.uiState.value.enemies)
            assertTrue(assistance.isEmpty())
        } finally { h.close() }
    }

    @Test
    fun productionWorld1CartBreachAndCachePersistAfterLeavingAndReloading() {
        useProductionCrewRules = true
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope,
            initialState = world1Checkpoint("w1_minecart_puzzle"))
        try {
            val agent = LegalCampaignAgent(h)
            agent.performAction("w1_cart_inspect_rails")
            agent.performAction("w1_cart_track_diverted")
            agent.performAction("w1_cart_release")
            assertTrue("ms_w1_cart_track_diverted" in h.sessionStore.state.value.completedMilestones)
            agent.navigateLegalPath("mine_sealed_munitions_vault")
            val before = h.inventoryService.snapshot()
            agent.performAction("w1_munitions_cache_opened")
            val after = h.inventoryService.snapshot()
            for (item in listOf("impact_node", "scrap_metal", "power_cell")) {
                assertEquals(item, before.getOrDefault(item, 0) + 1, after[item])
            }
            agent.navigateLegalPath("mine_junction")
            assertEquals(h.saveSlot(8), h.loadSlot(8))
            agent.navigateLegalPath("mine_sealed_munitions_vault")
            val ui = h.explorationVm.uiState.value
            assertTrue(ui.roomState["w1_munitions_cache_opened"] == true)
            assertFalse(ui.actions.any { it.name == "dominion munitions cache" })
            assertEquals(after, h.inventoryService.snapshot())
            assertTrue(assistance.isEmpty())
        } finally { h.close() }
    }

    @Test
    fun productionWorld1ProtocolOverrideOpensTheCheckpointRackOnlyOnce() {
        useProductionCrewRules = true
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope,
            initialState = world1Checkpoint("w1_mq05"))
        try {
            val agent = LegalCampaignAgent(h)
            assertTrue("w1_sq04" in h.sessionStore.state.value.completedQuests)
            agent.navigateLegalPath("launch_checkpoint")
            val before = h.inventoryService.snapshot()
            agent.performAction("w1_sq04_checkpoint_override")
            val after = h.inventoryService.snapshot()
            assertEquals(before.getOrDefault("medkit", 0) + 1, after["medkit"])
            assertEquals(before.getOrDefault("pulse_grenade", 0) + 2, after["pulse_grenade"])
            assertEquals(h.saveSlot(8), h.loadSlot(8))
            assertTrue("ms_w1_sq04_checkpoint_spoofed" in h.sessionStore.state.value.completedMilestones)
            agent.performAction("w1_sq04_checkpoint_override")
            assertEquals(after, h.inventoryService.snapshot())
            assertTrue(assistance.isEmpty())
        } finally { h.close() }
    }

    @Test
    fun productionWorld1RollLinksSurviveLeavingAndReloadWithoutPayingTwice() {
        useProductionCrewRules = true
        val checkpoint = world1Checkpoint("w1_sq05")
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = checkpoint)
        try {
            val agent = LegalCampaignAgent(h)
            agent.performAction("read_datapad_sq05")
            agent.finishDialogue("correct")
            val paid = h.sessionStore.state.value
            assertTrue("w1_sq05" in paid.completedQuests)
            assertFalse("ms_w1_roll_restored" in paid.completedMilestones)
            fun checkBoard(text: String) {
                agent.navigateLegalPath("mine_junction")
                val ui = h.explorationVm.uiState.value
                val prose = requireNotNull(resolveRoomDescription(
                    ui.currentRoom, ui.roomState, ui.completedMilestones, false, ui.completedEvents
                ))
                assertTrue(prose, text in prose)
                agent.performAction("w1_return_board")
                assertEquals(paid.trackedQuestId, h.sessionStore.state.value.trackedQuestId)
            }
            checkBoard("LIFT REQUEST PENDING")
            agent.navigateLegalPath("mine_shunt")
            h.saveSlot(8)
            h.loadSlot(8)
            agent.performAction("w1_restore_roll")
            h.saveSlot(8)
            h.loadSlot(8)
            assertTrue("ms_w1_roll_restored" in h.sessionStore.state.value.completedMilestones)
            assertFalse(h.explorationVm.uiState.value.actions.any { it.name == "Restore the roll" })
            checkBoard("12 CLOCKED IN · LIFT NEVER SENT")
            val restored = h.sessionStore.state.value
            assertEquals(paid.playerCredits, restored.playerCredits)
            assertEquals(paid.playerXp, restored.playerXp)
            assertEquals(paid.inventory, restored.inventory)
            assertTrue(assistance.isEmpty())
        } finally { h.close() }
    }

    @Test
    fun productionWorld1ShopkeepOffersTradeFromTheMarketStrip() {
        useProductionCrewRules = true
        val checkpoint = world1Checkpoint("w1_sq01")
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = checkpoint)
        try {
            val agent = LegalCampaignAgent(h)
            agent.navigateLegalPath("trade_strip")
            agent.talkToNpc("Shopkeep")
            val greeting = requireNotNull(h.explorationVm.uiState.value.shopGreeting)
            assertEquals("general_store", greeting.shopId)
            assertTrue(greeting.lines.any { it.speaker == "Shopkeep" && it.text.isNotBlank() })
            assertTrue(greeting.choices.any { it.enabled && it.action == ShopDialogueAction.ENTER_SHOP })
            assertTrue(assistance.isEmpty())
        } finally { h.close() }
    }

    @Test
    fun productionWorld1RefuelingBayLockerIsReachableDuringRedAlert() {
        useProductionCrewRules = true
        val checkpoint = world1Checkpoint("w1_mq04")
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = checkpoint)
        try {
            val agent = LegalCampaignAgent(h)
            agent.navigateLegalPath("launch_fuel")
            val before = h.inventoryService.snapshot()
            assertTrue("w1_mq04" in h.sessionStore.state.value.activeQuests)
            agent.performAction("w1_loot_launch_fuel")
            val after = h.inventoryService.snapshot()
            assertEquals(before.getOrDefault("medkit", 0) + 2, after["medkit"])
            assertEquals(before.getOrDefault("pulse_grenade", 0) + 1, after["pulse_grenade"])
            h.saveSlot(8)
            h.loadSlot(8)
            assertTrue("ms_w1_launch_fuel_looted" in h.sessionStore.state.value.completedMilestones)
            assertEquals(after, h.inventoryService.snapshot())
            assertTrue(assistance.isEmpty())
        } finally { h.close() }
    }

    @Test
    fun productionWorld1PreservesAnOldSoloWardenVictoryThroughTheCrash() {
        useProductionCrewRules = true
        val checkpoint = world1Checkpoint("w1_mq05")
        val old = checkpoint.copy(
            partyMembers = listOf("nova"),
            completedMilestones = checkpoint.completedMilestones + "ms_w1_warden_defeated",
            inventory = checkpoint.inventory + ("warden_keycard" to 1),
            roomStates = checkpoint.roomStates + mapOf(
                "launch_checkpoint" to mapOf("encounter_cleared:dominion_dampener|resonance_buoy" to true),
                "launch_bay" to mapOf("warden_defeated" to true, "encounter_cleared:the_iron_warden" to true)
            )
        )
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = old.migrateOpeningNarrativeState())
        try {
            LegalCampaignAgent(h).finishWorld1Launch(wardenAlreadyDefeated = true)
            assertEquals("sector9_crash_site", h.sessionStore.state.value.roomId)
            assertEquals(listOf("nova", "zeke"), h.sessionStore.state.value.partyMembers)
            assertTrue("w1_mq05" in h.sessionStore.state.value.completedQuests)
            assertTrue(assistance.isEmpty())
            assertEquals(1, h.inventoryService.snapshot()["warden_keycard"])
            assertTrue(publicCombats.isEmpty())
        } finally { h.close() }
    }

    @Test
    fun productionWorld1CompletionistRouteFinishesAllTenQuestsAndTheCartDetour() {
        useProductionCrewRules = true
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope)
        try {
            exportWorld1Checkpoints = true
            File("build/reports/world1-checkpoints").deleteRecursively()
            LegalCampaignAgent(h).playWorld1(completionist = true)
            val state = h.sessionStore.state.value
            assertTrue((1..5).all { "w1_mq0$it" in state.completedQuests && "w1_sq0$it" in state.completedQuests })
            assertEquals("sector9_crash_site", state.roomId)
            assertEquals(8, state.playerAp)
            assertTrue(state.roomStates["mine_junction"]?.get("bulkhead_breached") == true)
            assertTrue(assistance.isEmpty())
            val saved = h.saveSlot(7)
            assertEquals(saved, h.loadSlot(7))
            File("build/reports/world1-opening/completionist-handoff.txt").apply {
                requireNotNull(parentFile).mkdirs()
                writeText("Production crew; no seeded inventory/AP; all five main and five side quests; cart vault route; actual combat; World 2 handoff; AP=8; save parity; assisted actions=0. Authored puzzle answers are supplied.\n" + publicCombats.joinToString("\n"))
            }
            File("build/reports/world1-checkpoints/passed.json").writeText(
                "{\"test\":\"productionWorld1CompletionistRouteFinishesAllTenQuestsAndTheCartDetour\",\"roomId\":\"sector9_crash_site\",\"assistedActions\":0}")
        } finally { h.close() }
    }

    @Test
    fun bunkLightImmediatelyEndsOpeningFadeAndItsPresentationPause() {
        for (afterNaturalFade in listOf(false, true)) {
            val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope, openingFade = true)
            try {
                val fade = requireNotNull(h.explorationVm.uiState.value.fadeOverlay)
                assertTrue(h.explorationVm.uiState.value.forceBlackScreen)
                if (afterNaturalFade) {
                    h.explorationVm.onFadeOverlayFinished(fade.id)
                    h.settle()
                }
                val beforeTap = testDispatcher.scheduler.currentTime
                val light = h.explorationVm.uiState.value.actions.single { it.name == "bunk light" }
                h.explorationVm.onActionSelected(light)
                h.settle()
                assertEquals("Light must not wait for fade or its 2.2 second pause",
                    beforeTap, testDispatcher.scheduler.currentTime)
                assertNull(h.explorationVm.uiState.value.fadeOverlay)
                assertFalse(h.explorationVm.uiState.value.forceBlackScreen)
                assertNull("The lit room should be immediately inspectable", h.explorationVm.uiState.value.narrationPrompt)
                assertTrue("The door panel is available after the light comes on",
                    h.explorationVm.uiState.value.actions.any { it.name == "door control panel" })
                assertTrue("West door lock appears with the lit room",
                    "west" in h.explorationVm.uiState.value.blockedDirections)
                val lit = h.sessionStore.state.value
                // An obsolete renderer completion must not restart or repeat the opening.
                h.explorationVm.onFadeOverlayFinished(fade.id)
                h.settle()
                assertEquals(lit, h.sessionStore.state.value)
            } finally { h.close() }
        }
    }

    @Test
    fun world2InterruptedConfrontationCanRestartAfterSaveReload() {
        useProductionCrewRules = true
        val initial = GameSessionState(worldId = "world_2", hubId = "hub_3_sector9",
            roomId = "sector9_canopy_ridge", playerId = "nova", partyMembers = listOf("nova", "zeke", "orion"),
            activeQuests = setOf("w2_mq04"), completedMilestones = setOf("ms_w2_mq03_complete"),
            completedEvents = setOf("w2_mq04_confront")) // Also accept an older interrupted entry receipt.
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = initial)
        try {
            LegalCampaignAgent(h).performAction("w2_mq04_confront")
            assertNotNull(h.explorationVm.uiState.value.activeDialogue)
            assertFalse("confront_stalker" in h.sessionStore.state.value.questTasksCompleted["w2_mq04"].orEmpty())
            val restored = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = h.saveSlot(9))
            try {
                val agent = LegalCampaignAgent(restored)
                agent.performAction("w2_mq04_confront")
                assertNotNull(restored.explorationVm.uiState.value.activeDialogue)
                agent.finishDialogue("")
                val state = restored.sessionStore.state.value
                assertTrue("confront_stalker" in state.questTasksCompleted["w2_mq04"].orEmpty())
                assertEquals(true, state.roomStates["sector9_canopy_ridge"]?.get("hunter_confronted"))
                assertTrue("ms_w2_stalker_confronted" in state.completedMilestones)
            } finally { restored.close() }
        } finally { h.close() }
    }

    @Test
    fun world2IneligibleObjectiveActionDoesNotClaimCompletion() {
        useProductionCrewRules = true
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope,
            initialState = GameSessionState(worldId = "world_2", hubId = "hub_3_sector9",
                roomId = "sector9_canopy_ridge", playerId = "nova", partyMembers = listOf("nova", "zeke")))
        try {
            h.explorationVm.onActionSelected(com.example.starborn.domain.model.GenericAction(
                "stalker", "generic", actionEvent = "w2_mq04_confront", conditionUnmetMessage = "Objective completed."))
            h.settle()
            assertEquals("There is nothing more to do with stalker right now.", h.explorationVm.uiState.value.narrationPrompt?.message)
            assertNull(h.explorationVm.uiState.value.activeDialogue)
            assertFalse("ms_w2_stalker_confronted" in h.sessionStore.state.value.completedMilestones)
        } finally { h.close() }
    }

    @Test
    fun world2SecondHalfTransceiverInspectsAndCollectedCacheRetiresAcrossReload() {
        useProductionCrewRules = true
        fun state(room: String) = GameSessionState(worldId = "world_2", hubId = "hub_3_sector9",
            roomId = room, playerId = "nova", partyMembers = listOf("nova", "zeke"))
        for (active in listOf(false, true)) {
            val seed = state("sector9_wilds_grave").copy(activeQuests = if (active) setOf("w2_sq02") else emptySet())
            val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = seed)
            try {
                val action = h.explorationVm.uiState.value.actions.single { it.name == "transceiver" }
                h.explorationVm.onActionSelected(action); h.settle()
                assertTrue("Context inspection must present text", h.explorationVm.uiState.value.narrationPrompt?.message?.isNotBlank() == true)
                assertFalse("Context must not skip Signal Hollow's quest step",
                    "trace_beta" in h.sessionStore.state.value.questTasksCompleted["w2_sq02"].orEmpty())
                assertTrue(h.inventoryService.snapshot().isEmpty())
            } finally { h.close() }
        }
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope,
            initialState = state("sector9_ridge_plateau"))
        try {
            val action = h.explorationVm.uiState.value.actions.single { it.name == "ridge overlook cache" }
            h.explorationVm.onActionSelected(action); h.settle()
            assertEquals(1, h.inventoryService.snapshot()["vhs_tape_04"])
            assertTrue("Discovery text must present before obtained-item prompts", h.explorationVm.uiState.value.narrationPrompt != null)
            assertNull("No reward flash before discovery dismissal", h.explorationVm.uiState.value.prompt)
            h.explorationVm.dismissNarration(); h.settle()
            assertTrue("Obtained item follows discovery dismissal", h.explorationVm.uiState.value.prompt != null)
            assertFalse(h.explorationVm.uiState.value.actions.any { it.name == action.name })
            val awarded = h.inventoryService.snapshot()
            h.explorationVm.onActionSelected(action); h.settle()
            assertEquals(awarded, h.inventoryService.snapshot())
            val restored = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = h.saveSlot(9))
            try {
                assertFalse("Depleted cache must stay retired after reload", restored.explorationVm.uiState.value.actions.any { it.name == action.name })
            } finally { restored.close() }
        } finally { h.close() }
    }

    @Test
    fun world2Part1RestGatesAndReadStateSurviveRepeatUseAndReload() {
        useProductionCrewRules = true
        fun state(room: String) = GameSessionState(worldId = "world_2", hubId = "hub_3_sector9",
            roomId = room, playerId = "nova", partyMembers = listOf("nova", "zeke"),
            partyMemberHp = mapOf("nova" to 1, "zeke" to 1))
        val camps = listOf("sector9_stream_falls", "sector9_wilds_lookout", "sector9_ridge_plateau", "sector9_power_manifold",
            "spire_skypark_scale_02", "spire_night_market_scale_01", "foundry_obsidian_shelf_scale_02",
            "foundry_forge_control_alcove", "orbital_customs_lounge", "deep_anchor_chamber_scale_04")
        for (room in camps) {
            val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = state(room).let { seed ->
                val reader = AssetJsonReader(DesktopAssetProvider(listOf(assets)), MoshiProvider.instance)
                val node = reader.readList<com.example.starborn.domain.model.HubNode>("hub_nodes.json").first { room in it.rooms }
                seed.copy(worldId = reader.readList<com.example.starborn.domain.model.Hub>("hubs.json").first { it.id == node.hubId }.worldId, hubId = node.hubId)
            })
            val notices = mutableListOf<com.example.starborn.feature.exploration.viewmodel.ExplorationEvent.RestRecovered>()
            val listener = testScope.launch { h.explorationVm.events.collect { event ->
                if (event is com.example.starborn.feature.exploration.viewmodel.ExplorationEvent.RestRecovered) notices += event
            } }
            h.settle()
            try {
                val rest = h.explorationVm.uiState.value.actions.filterIsInstance<com.example.starborn.domain.model.RestStopAction>()
                    .firstOrNull { it.cookSource == null && it.restEvent != null }
                    ?: error("No REST action in $room; visible=${h.explorationVm.uiState.value.actions}; current=${h.explorationVm.uiState.value.currentRoom?.id}")
                h.explorationVm.onActionSelected(rest); h.settle()
                val firstHp = h.sessionStore.state.value.partyMemberHp
                val supplies = h.inventoryService.snapshot()
                assertEquals("Rest should not create medical supplies", 0, supplies.getOrDefault("painkillers", 0))
                assertTrue(firstHp.values.all { it > 1 })
                h.sessionStore.updatePartyVitals(mapOf("nova" to 1, "zeke" to 1)); h.settle()
                h.explorationVm.onActionSelected(rest); h.settle()
                assertEquals("Repeated REST at $room", firstHp, h.sessionStore.state.value.partyMemberHp)
                assertEquals("First-visit supplies must not be farmed", supplies, h.inventoryService.snapshot())
                h.explorationVm.onActionSelected(rest); h.settle()
                assertEquals(supplies, h.inventoryService.snapshot())
                assertEquals("Every rest must acknowledge the action", 3, notices.size)
                assertTrue("Full-health rest still reports normally", notices.last().alreadyFull)
            } finally { listener.cancel(); h.close() }
        }
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope,
            initialState = state("sector9_stream_sunken_passage"))
        try {
            assertTrue("south" in h.explorationVm.uiState.value.blockedDirections)
            val wheel = h.explorationVm.uiState.value.actions.filterIsInstance<com.example.starborn.domain.model.ToggleAction>().single()
            repeat(2) {
                h.explorationVm.onActionSelected(wheel); h.settle(); h.explorationVm.onTogglePromptSelection(true); h.settle()
                assertFalse("south" in h.explorationVm.uiState.value.blockedDirections)
                h.explorationVm.onActionSelected(wheel); h.settle(); h.explorationVm.onTogglePromptSelection(false); h.settle()
                assertTrue("south" in h.explorationVm.uiState.value.blockedDirections)
                h.explorationVm.travel("south"); h.settle()
                assertEquals("sector9_stream_sunken_passage", h.sessionStore.state.value.roomId)
            }
            h.sessionStore.unlockExit("sector9_stream_sunken_passage", "south"); h.settle()
            val saved = h.saveSlot(9)
            val restored = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = saved)
            try { assertTrue("Legacy permanent receipt must not bypass a closed sluice", "south" in restored.explorationVm.uiState.value.blockedDirections) }
            finally { restored.close() }
        } finally { h.close() }
        val crash = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = state("sector9_crash_site"))
        try {
            assertFalse(crash.explorationVm.uiState.value.actions.any { it.name.equals("moss", true) })
            crash.sessionStore.startQuest("w2_sq01"); crash.settle()
            assertTrue(crash.explorationVm.uiState.value.actions.any { it.name.equals("moss", true) })
            val inspect = crash.explorationVm.uiState.value.actions.single { it.name == "wreckage" }
            crash.explorationVm.onActionSelected(inspect); crash.settle()
            assertTrue(crash.sessionStore.state.value.roomStates["sector9_crash_site"].orEmpty().keys.any { it.startsWith("inspection_read_") })
            val saved = crash.saveSlot(9)
            assertEquals(saved, crash.loadSlot(9))
        } finally { crash.close() }
    }

    @Test
    fun unseenCharlieResumesLegacyTrustAndRewardsOnlyOnceAcrossReload() {
        for (initialTrust in 0..3) {
            val xp = listOf(0, 25, 60, 120)[initialTrust]
            val seed = GameSessionState(worldId = "world_2", hubId = "hub_3_sector9",
                roomId = "sector9_landing_glade", playerId = "nova", partyMembers = listOf("nova", "zeke"),
                playerXp = xp, partyMemberXp = mapOf("nova" to xp, "zeke" to xp), completedMilestones = (1..initialTrust).map { "ms_charlie_trust_$it" }.toSet(),
                inventory = if (initialTrust == 3) mapOf("charlies_comfort_stone" to 1) else emptyMap())
            val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = seed)
            try {
                h.explorationVm.setExplorationVisible(true)
                h.explorationVm.setExplorationInteractionBlocked(false)
                assertFalse(h.explorationVm.uiState.value.npcs.any { it.contains("charlie", true) })
                fun play() {
                    h.explorationVm.inspectGladeBall(); h.settle()
                    assertTrue("Use the existing room-object popup", h.explorationVm.uiState.value.roomObjectOffer != null)
                    val before = h.sessionStore.state.value.playerXp
                    h.explorationVm.confirmRoomObject(); h.settle()
                    assertTrue(h.explorationVm.uiState.value.gladeBallAnimating)
                    assertEquals("No reward before the return", before, h.sessionStore.state.value.playerXp)
                    h.explorationVm.playWithGladeBall(); h.settle()
                    assertTrue("Use the standard inspection popup", h.explorationVm.uiState.value.narrationPrompt != null)
                    assertNull("Reward must wait for inspection dismissal", h.explorationVm.uiState.value.prompt)
                    h.explorationVm.dismissNarration(); h.settle()
                    while (h.explorationVm.uiState.value.prompt != null) { h.explorationVm.dismissPrompt(); h.settle() }
                }
                h.explorationVm.inspectGladeBall(); h.settle()
                h.explorationVm.dismissRoomObject(); h.settle()
                assertEquals("Back must not advance trust", xp, h.sessionStore.state.value.playerXp)
                repeat(3 - initialTrust) { play() }
                assertEquals("Starting trust $initialTrust", 120, h.sessionStore.state.value.playerXp)
                assertEquals(1, h.inventoryService.snapshot()["charlies_comfort_stone"])
                assertTrue(h.explorationVm.uiState.value.activeDialogue == null)
                val snapshot = h.sessionStore.state.value
                repeat(3) { play() }
                assertEquals(snapshot.inventory, h.sessionStore.state.value.inventory)
                assertEquals(snapshot.playerXp, h.sessionStore.state.value.playerXp)
                val restored = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = h.saveSlot(9))
                try {
                    restored.explorationVm.setExplorationInteractionBlocked(false)
                    restored.explorationVm.onNpcInteraction("Charlie"); restored.settle()
                    assertNull(restored.explorationVm.uiState.value.activeDialogue)
                    assertTrue(restored.explorationVm.uiState.value.roomObjectOffer != null)
                    restored.explorationVm.dismissRoomObject(); restored.settle()
                    assertEquals(1, restored.inventoryService.snapshot()["charlies_comfort_stone"])
                    assertEquals(120, restored.sessionStore.state.value.playerXp)
                    restored.sessionStore.setRoom("sector9_crash_site"); restored.settle()
                    restored.explorationVm.playWithGladeBall(); restored.settle()
                    assertEquals(120, restored.sessionStore.state.value.playerXp)
                } finally { restored.close() }
            } finally { h.close() }
        }
    }

    @Test
    fun sanctuaryJournalKeepsUnknownOccupantAndFutureStageOutOfTheOpening() {
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = GameSessionState(
            worldId = "world_2", hubId = "hub_3_sector9", roomId = "sector9_temple_gate",
            playerId = "nova", partyMembers = listOf("nova", "zeke"), activeQuests = setOf("w2_mq03")))
        try {
            h.explorationVm.openQuestDetails("w2_mq03"); h.settle()
            val detail = requireNotNull(h.explorationVm.uiState.value.questDetail)
            assertEquals(listOf("investigate_murals"), detail.stages.map { it.id })
            val visible = listOf(detail.summary, detail.description.orEmpty(), detail.stageDescription.orEmpty()) + detail.objectives.map { it.text }
            assertFalse(visible.joinToString(" ").contains("Orion"))
            assertFalse(visible.joinToString(" ").contains("Bridge Echo"))
            assertTrue(detail.objectives.any { it.text.contains("Hall of Echoes") })
            assertTrue(detail.objectives.any { it.text.contains("Stasis Chamber") })
        } finally { h.close() }
    }

    @Test
    fun authoredContainersNarrateBeforeRewardsAndDoNotPayTwice() {
        val reader = AssetJsonReader(DesktopAssetProvider(listOf(assets)), MoshiProvider.instance)
        val rooms = reader.readList<Room>("rooms.json")
        val cases = rooms.filter { room -> room.actions.any { it["discovery_message"] != null } }
        assertEquals("Every audited later-world container has authored narration", 78, cases.sumOf { room -> room.actions.count { it["discovery_message"] != null } })
        val runtimeSamples = setOf("sector9_stream_wetlands", "sector9_sunken_aethel_vault",
            "spire_black_site_lab", "foundry_subterranean_smelter", "orbital_breached_avionics_lab",
            "source_campfire_node_scale_final")
        for (room in cases.filter { it.id in runtimeSamples }) {
            val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = GameSessionState(
                worldId = "world_2", hubId = "hub_3_sector9", roomId = room.id,
                playerId = "nova", partyMembers = listOf("nova", "zeke")))
            try {
                val action = h.explorationVm.uiState.value.actions.filterIsInstance<com.example.starborn.domain.model.ContainerAction>()
                    .firstOrNull { !it.discoveryMessage.isNullOrBlank() } ?: error("Missing container in ${room.id}")
                h.explorationVm.onActionSelected(action); h.settle()
                assertEquals(room.id, action.discoveryMessage, h.explorationVm.uiState.value.narrationPrompt?.message)
                assertNull("No item flash before narration at ${room.id}", h.explorationVm.uiState.value.prompt)
                val awarded = h.inventoryService.snapshot()
                for (id in action.items) assertEquals("${room.id}: $id", action.items.count { it == id }, awarded[id])
                h.explorationVm.dismissNarration(); h.settle()
                assertTrue("Items follow narration at ${room.id}", h.explorationVm.uiState.value.prompt != null)
                h.explorationVm.onActionSelected(action); h.settle()
                assertEquals("Container cannot pay twice at ${room.id}", awarded, h.inventoryService.snapshot())
            } finally { h.close() }
        }
    }

    @Test
    fun foundryAirlockAndBypassFollowTheDoorInEitherCrateOrder() {
        useProductionCrewRules = true
        val checkpoint = GameSessionState(
            worldId = "world_4",
            hubId = "hub_7_slag_pits",
            roomId = "foundry_service_airlock",
            activeQuests = setOf("w4_mq16", "w4_sq16"),
            trackedQuestId = "w4_mq16",
            questStageById = mapOf("w4_mq16" to "open_airlock"),
            questTasksCompleted = mapOf(
                "w4_mq16" to setOf("land_shelf", "cross_slag_river"),
                "w4_sq16" to setOf("crate_alpha", "crate_beta")
            )
        )
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = checkpoint)
        try {
            val agent = LegalCampaignAgent(h)
            agent.navigateLegalPath("foundry_service_airlock")
            h.saveSlot(6)

            fun checkDescription(door: String, crateDestroyed: Boolean) {
                val ui = h.explorationVm.uiState.value
                val state = h.sessionStore.state.value
                val description = requireNotNull(com.example.starborn.feature.exploration.presentation.resolveRoomDescription(
                    ui.currentRoom, ui.roomState, state.completedMilestones, false, state.completedEvents))
                assertTrue(description, door in description)
                assertEquals(description, crateDestroyed, "scorched brackets" in description)
            }

            fun checkBlocked(direction: String, room: String) {
                assertTrue(direction in h.explorationVm.uiState.value.blockedDirections)
                h.explorationVm.travel(direction)
                h.settle()
                assertEquals(room, h.sessionStore.state.value.roomId)
                h.explorationVm.dismissBlockedPrompt()
            }

            for (crateFirst in listOf(true, false)) {
                h.loadSlot(6)
                checkDescription("sealed against the heat", false)
                if (crateFirst) agent.performAction("w4_sq16_destroy_crate_gamma")
                checkDescription("sealed against the heat", crateFirst)
                checkBlocked("east", "foundry_service_airlock")
                listOf("north", "north", "east").forEach(agent::travelDirection)
                checkBlocked("south", "foundry_service_airlock_scale_final")

                listOf("west", "south", "south", "west").forEach(agent::travelDirection)
                assertEquals("foundry_waste_intake", h.sessionStore.state.value.roomId)
                agent.performAction("w4_mq16_hack_cooling_vents")
                agent.travelDirection("east")
                checkDescription("cooled enough to cycle", crateFirst)
                checkBlocked("east", "foundry_service_airlock")
                agent.performAction("w4_mq16_enter_airlock")
                assertTrue("w4_mq17" in h.sessionStore.state.value.activeQuests)
                checkDescription("stands open east", crateFirst)
                if (!crateFirst) agent.performAction("w4_sq16_destroy_crate_gamma")
                checkDescription("stands open east", true)
                assertEquals(1, h.inventoryService.snapshot()["heat_liner"])
                assertEquals(1, h.inventoryService.snapshot()["explosive_tip"])
                h.saveSlot(7)
                h.loadSlot(7)
                agent.travelDirection("east")
                assertEquals("foundry_decon_chamber", h.sessionStore.state.value.roomId)
                agent.travelDirection("north")
                agent.travelDirection("south")
                assertEquals("foundry_decon_chamber", h.sessionStore.state.value.roomId)
            }
        } finally { h.close() }
    }

    @Test
    fun eitherStreamBankEncounterRevealsTheTempleGate() {
        useProductionCrewRules = true
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope)
        try {
            val agent = LegalCampaignAgent(h)
            agent.playWorld1()
            agent.talkToNpc("Zeke")
            agent.performAction("w2_mq01_examine_pod")
            agent.navigateLegalPath("sector9_pod_interior")
            agent.performAction("w2_mq01_stabilize_zeke")
            agent.navigateLegalPath("sector9_landing_stream")
            assertEquals("w2_mq02", h.sessionStore.state.value.trackedQuestId)
            h.explorationVm.onNpcInteraction("Zeke")
            h.settle()
            val hint = requireNotNull(h.explorationVm.uiState.value.activeDialogue?.line)
            assertEquals("zeke_w2_mq02_intro_1", hint.id)
            assertTrue(hint.text.contains("south", ignoreCase = true) && hint.text.contains("wreck", ignoreCase = true))
            agent.finishDialogue("correct")
            h.saveSlot(6)

            for (viaWetlands in listOf(false, true)) {
                h.loadSlot(6)
                if (viaWetlands) {
                    listOf("east", "east", "north", "north").forEach(agent::travelDirection)
                    assertEquals("sector9_stream_cave_depths", h.sessionStore.state.value.roomId)
                    h.playPublicEncounter("moss_borer")
                } else {
                    agent.travelDirection("west")
                    assertEquals("sector9_crash_site", h.sessionStore.state.value.roomId)
                    agent.travelDirection("south")
                    assertEquals("sector9_canopy", h.sessionStore.state.value.roomId)
                    h.playPublicEncounter("stalker_vine")
                }
                assertTrue("clear_canopy_path" in h.sessionStore.state.value.questTasksCompleted["w2_mq02"].orEmpty())
                assertTrue("temple_gate" in h.sessionStore.state.value.revealedNodes)
                if (viaWetlands) {
                    agent.navigateLegalPath("sector9_landing_stream")
                    h.explorationVm.onNpcInteraction("Zeke")
                    h.settle()
                    assertEquals("zeke_w2_mq02_ridge_hint", h.explorationVm.uiState.value.activeDialogue?.line?.id)
                    agent.finishDialogue("correct")
                }
                agent.navigateLegalPath("sector9_temple_gate")
                agent.performAction("w2_mq02_use_chime")
                assertTrue("w2_mq02" in h.sessionStore.state.value.completedQuests)
                agent.travelDirection("east")
                assertEquals("sector9_foyer_grand_hall", h.sessionStore.state.value.roomId)
            }
            assertTrue(assistance.isEmpty())
        } finally { h.close() }
    }

    @Test
    fun productionWorld2ReachesItsDepartureWithEarnedCrewAndSaveParity() {
        useProductionCrewRules = true
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope)
        try {
            val agent = LegalCampaignAgent(h)
            agent.playWorld1()
            agent.playWorld2()
            val state = h.saveSlot(7)
            assertEquals("spire_sewers_landing", state.roomId)
            assertTrue(state.completedQuests.containsAll((1..5).map { "w2_mq%02d".format(it) }))
            assertTrue(state.partyMembers.containsAll(listOf("nova", "zeke", "orion", "gh0st")))
            assertTrue("nova_link" in state.unlockedSkills)
            assertTrue("ms_w2_bridge_installed" in state.completedMilestones)
            assertFalse(state.inventory.containsKey("bridge_relic"))
            assertTrue("w3_mq11" in state.activeQuests)
            assertEquals("w3_mq11", state.trackedQuestId)
            assertTrue(state.pendingEventCinematics.isEmpty())
            assertTrue("World 2 requires no assisted actions", assistance.isEmpty())
            assertEquals(state, h.loadSlot(7))
            File("build/reports/world2-readiness/earned-main-route.txt").apply {
                requireNotNull(parentFile).mkdirs()
                writeText("World 2 main route and departure/save parity passed. No World 3 traversal.\n" +
                    "Party: ${state.partyMembers}; level: ${state.playerLevel}; XP: ${state.playerXp}; AP: ${state.playerAp}\n" +
                    publicCombats.joinToString("\n") + "\nAssistance: $assistance\n")
            }
        } finally { h.close() }
    }

    @Test
    fun productionWorld2OptionalPairsCanBeDefeatedWithEarnedCrewAndResources() {
        useProductionCrewRules = true
        for (seed in listOf(1, 2, 3, 4, 5, 17)) {
            publicCombats.clear()
            val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope)
            try {
                val agent = LegalCampaignAgent(h)
                agent.playWorld1()
                assertEquals(1, h.inventoryService.snapshot()["nova_laser_blaster"])
                h.explorationVm.equipWeapon("nova", "nova_laser_blaster")
                h.settle()
                assertEquals("nova_laser_blaster", h.sessionStore.state.value.equippedWeapons["nova"])
                h.learnAtVisibleSkillTree("nova", com.example.starborn.domain.leveling.NovaBuildPrototype.GROUNDED)
                agent.playWorld2(defeatOptionalPairs = true, pairSeed = seed)
                assertEquals(1, h.inventoryService.snapshot()["ion_poppers"])
                assertTrue(assistance.isEmpty())
                File("build/reports/world2-readiness/earned-optional-pairs-$seed.txt").apply {
                    requireNotNull(parentFile).mkdirs()
                    writeText("Production crew rules; earned Laser Blaster, Grounded and crafted Brawler Rig; all three authored pairs; pair seed $seed.\n" + publicCombats.joinToString("\n"))
                }
            } finally { h.close() }
        }
    }

    @Test
    fun productionWorld2CanReplaceASpentEmergencyMedkitBeforeTreatingZeke() {
        useProductionCrewRules = true
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope)
        try {
            val runner = LegalCampaignAgent(h)
            runner.playWorld1()
            runner.talkToNpc("Zeke")
            runner.performAction("w2_mq01_examine_pod")
            // Adverse save state: the player used their ordinary healing supplies before treatment.
            h.inventoryService.removeItem("medkit", h.inventoryService.snapshot().getValue("medkit"))
            h.settle()
            assertFalse(h.inventoryService.hasItem("medkit"))
            runner.navigateLegalPath("sector9_stream_falls")
            assertTrue("Treatment must still be pending", "w2_mq01" in h.sessionStore.state.value.activeQuests)
            h.buyAtVisibleShop("davids_provisions", "medkit", 1)
            runner.navigateLegalPath("sector9_pod_interior")
            runner.performAction("w2_mq01_stabilize_zeke")
            assertFalse(h.inventoryService.hasItem("suit_patch_kit"))
            assertTrue(h.inventoryService.hasItem("medkit"))
            runner.navigateLegalPath("sector9_landing_stream")
            assertTrue("Replacement must let the earned route continue", "w2_mq01" in h.sessionStore.state.value.completedQuests)
            assertTrue("w2_mq02" in h.sessionStore.state.value.activeQuests)
        } finally { h.close() }
    }

    @Test
    fun productionWorld2CanEarnAMedkitReplacementFromZeroCredits() {
        useProductionCrewRules = true
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope)
        try {
            val runner = LegalCampaignAgent(h)
            runner.playWorld1()
            runner.talkToNpc("Zeke")
            runner.performAction("w2_mq01_examine_pod")
            h.inventoryService.removeItem("medkit", h.inventoryService.snapshot().getOrDefault("medkit", 0))
            h.sessionStore.restore(h.sessionStore.state.value.copy(playerCredits = 0))
            h.settle()
            runner.navigateLegalPath("sector9_stream_falls")
            h.restAtVisibleStop()
            for ((room, enemy) in listOf("sector9_canopy" to "stalker_vine",
                "sector9_wilds_nest" to "shard_hound", "sector9_stream_cave_depths" to "moss_borer")) {
                runner.navigateLegalPath(room)
                h.playPublicEncounter(enemy)
            }
            runner.navigateLegalPath("sector9_stream_falls")
            h.buyAtVisibleShop("davids_provisions", "medkit", 1)
            runner.navigateLegalPath("sector9_pod_interior")
            runner.performAction("w2_mq01_stabilize_zeke")
            runner.navigateLegalPath("sector9_landing_stream")
            assertTrue("A spent medkit and empty wallet must remain recoverable", "w2_mq01" in h.sessionStore.state.value.completedQuests)
        } finally { h.close() }
    }

    @Test
    fun productionWorld2CompletionistRouteFinishesAllTenQuests() {
        useProductionCrewRules = true
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope)
        try {
            val agent = LegalCampaignAgent(h)
            agent.playWorld1()
            agent.playWorld2(completionist = true)
            val state = h.saveSlot(7)
            assertTrue(state.completedQuests.containsAll((1..5).flatMap { listOf("w2_mq%02d".format(it), "w2_sq%02d".format(it)) }))
            assertTrue("No assisted movement, actions or combat", assistance.isEmpty())
            assertEquals(state, h.loadSlot(7))
            File("build/reports/world2-readiness/earned-completionist-route.txt").apply {
                requireNotNull(parentFile).mkdirs()
                writeText("All ten World 2 quests passed with earned resources and actual crafts. No World 3 traversal.\n" +
                    "Level: ${state.playerLevel}; XP: ${state.playerXp}; AP: ${state.playerAp}; party: ${state.partyMembers}\n" +
                    publicCombats.joinToString("\n") + "\nAssistance: $assistance\n")
            }
        } finally { h.close() }
    }

    @Test
    fun productionWorld3CompletionistRoutesVerifyBothLedgerOutcomesAndReloads() {
        useProductionCrewRules = true
        val source = WorldAssetDataSource(AssetJsonReader(DesktopAssetProvider(
            listOf(assets, File(root, "app/src/debug/assets"))), moshi))
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope,
            initialState = requireNotNull(source.loadWorld1Checkpoint("w1_mq05")))
        try {
            h.settle()
            val agent = LegalCampaignAgent(h)
            agent.finishWorld1Launch()
            agent.playWorld2(completionist = true)
            val arrival = h.saveSlot(6)
            val branches = mutableListOf<String>()
            for (weaponize in listOf(false, true)) {
                h.loadSlot(6)
                assertEquals(arrival.inventory, h.sessionStore.state.value.inventory)
                agent.playWorld3(completionist = true, weaponizeLedger = weaponize, exportReviewSaves = !weaponize)
                val state = h.saveSlot(7)
                assertEquals("foundry_slag_landing", state.roomId)
                assertTrue(state.completedQuests.containsAll((11..16).map { "w3_sq$it" }))
                assertTrue(state.completedQuests.containsAll((11..15).map { "w3_mq$it" }))
                assertEquals(if (weaponize) 2 else 1, state.inventory["phase_rounds"])
                assertEquals(if (weaponize) 0 else 1, state.inventory["encrypted_ledger"] ?: 0)
                assertEquals(weaponize, "ms_w3_ledger_weaponized" in state.completedMilestones)
                assertEquals(!weaponize, "ms_w3_blackmail_unlocked" in state.completedMilestones)
                assertEquals(1, state.inventory["neon_band"])
                assertEquals(1, state.inventory["cyano_coolant_injector"])
                assertEquals(1, state.inventory["skyline_master_passkey"])
                assertEquals(0, state.inventory["neon_sign_core"] ?: 0)
                assertTrue("gh0st_intercept" in state.unlockedSkills)
                h.loadSlot(7)
                assertEquals(state.inventory, h.sessionStore.state.value.inventory)
                assertEquals(state.playerXp, h.sessionStore.state.value.playerXp)
                assertEquals(state.playerAp, h.sessionStore.state.value.playerAp)
                assertEquals(state.questTasksCompleted, h.sessionStore.state.value.questTasksCompleted)
                branches += "branch=${if (weaponize) "private leverage" else "public disclosure"}; all 11 W3 quests; " +
                    "level=${state.playerLevel}; XP=${state.playerXp}; AP=${state.playerAp}; credits=${state.playerCredits}; " +
                    "inventory=${state.inventory}; skills=${state.unlockedSkills}; tasks=${state.questTasksCompleted.filterKeys { it.startsWith("w3_") }}"
            }
            h.loadSlot(6)
            agent.playWorld3(rooftopSeed = 41, exportReviewSaves = true)
            val main = h.saveSlot(7)
            assertEquals("foundry_slag_landing", main.roomId)
            assertTrue(main.completedQuests.containsAll((11..15).map { "w3_mq$it" }))
            assertEquals(main, h.loadSlot(7))
            branches += "main route; rooftop seed 41; five main quests; Foundry arrival and reload"
            assertTrue("Completionist routes must use earned resources and public actions", assistance.isEmpty())
            File("build/reports/world3-readiness/earned-completionist-routes.txt").apply {
                requireNotNull(parentFile).mkdirs()
                writeText("Production crew; earned W1/W2 arrival; real combat; both ledger outcomes from the same saved arrival; no injected inventory or victory.\n" +
                    branches.joinToString("\n") + "\n" + world3RewardObservations.joinToString("\n") + "\n" + publicCombats.joinToString("\n") + "\nAssistance: $assistance\n")
            }
        } finally { h.close() }
    }

    @Test
    fun earnedFoundryRouteVerifiesTitanAndExportsReviewSaves() {
        useProductionCrewRules = true
        val source = WorldAssetDataSource(AssetJsonReader(DesktopAssetProvider(
            listOf(assets, File(root, "app/src/debug/assets"))), moshi))
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope,
            initialState = requireNotNull(source.loadWorld1Checkpoint("w1_mq05")))
        try {
            h.settle()
            val agent = LegalCampaignAgent(h)
            agent.finishWorld1Launch()
            agent.playWorld2()
            agent.playWorld3()
            agent.playWorld4(completionist = true, exportReviewSaves = true)
            val arrival = h.saveSlot(7)
            assertEquals("orbital_executive_dock", arrival.roomId)
            assertTrue(arrival.completedQuests.containsAll((16..20).map { "w4_mq$it" }))
            assertTrue(arrival.completedQuests.containsAll((16..20).map { "w4_sq$it" } + "w4_sq_crucible"))
            assertEquals(arrival, h.loadSlot(7))
            assertTrue(assistance.isEmpty())
        } finally { h.close() }
    }

    @Test
    fun earnedRingMainAndCompletionistRoutesReachTheSource() {
        useProductionCrewRules = true
        val source = WorldAssetDataSource(AssetJsonReader(DesktopAssetProvider(
            listOf(assets, File(root, "app/src/debug/assets"))), moshi))
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope,
            initialState = requireNotNull(source.loadWorld1Checkpoint("w1_mq05")))
        try {
            h.settle()
            val agent = LegalCampaignAgent(h)
            agent.finishWorld1Launch()
            agent.playWorld2()
            agent.playWorld3()
            agent.playWorld4()
            val arrival = h.saveSlot(7)
            for (completionist in listOf(false, true)) {
                h.loadSlot(7)
                assertEquals(arrival.roomId, h.sessionStore.state.value.roomId)
                assertEquals(arrival.inventory, h.sessionStore.state.value.inventory)
                assertEquals(arrival.playerXp, h.sessionStore.state.value.playerXp)
                agent.playWorld5(completionist = completionist, avatarBodyFirst = completionist, avatarSeed = if (completionist) 41 else 17, sweepOptionalCombat = completionist)
                val end = h.saveSlot(8)
                assertEquals("source_campfire", end.roomId)
                assertTrue(end.completedQuests.containsAll((21..25).map { "w5_mq$it" }))
                if (completionist) assertTrue(end.completedQuests.containsAll((21..25).map { "w5_sq$it" }))
                assertEquals(end, h.loadSlot(8))
            }
            assertTrue(assistance.isEmpty())
            File("build/reports/world5-authored/earned-routes.txt").apply {
                parentFile.mkdirs()
                writeText("Earned W1 launch through W4 arrival; W5 main and completionist routes; support-first seed 17, body-first and all remaining static encounters seed 41.\n" +
                    publicCombats.joinToString("\n") + "\nAssistance: $assistance\n")
            }
        } finally { h.close() }
    }

    @Test
    fun earnedSourceRoutesReachCreditsAcrossRescueAndFinaleOrders() {
        useProductionCrewRules = true
        val reader = AssetJsonReader(DesktopAssetProvider(listOf(assets, File(root, "app/src/debug/assets"))), moshi)
        val checkpoint = requireNotNull(WorldAssetDataSource(reader).loadWorld1Checkpoint("w1_mq05"))
        val harness = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = checkpoint)
        try {
            val agent = LegalCampaignAgent(harness, exportStoryReview = true)
            agent.finishWorld1Launch()
            agent.playWorld2()
            agent.playWorld3()
            agent.playWorld4()
            agent.playWorld5()
            harness.saveSlot(7)
            for (alternate in listOf(false, true)) {
                harness.loadSlot(7)
                agent.playWorld6(completionist = true, alternate = alternate)
                val end = harness.sessionStore.state.value
                assertTrue(end.completedQuests.containsAll((26..30).map { "w6_sq$it" }))
                assertTrue("ms_game_complete" in end.completedMilestones)
                assertTrue("ms_credits_seen" in end.completedMilestones)
            }
            assertTrue(assistance.isEmpty())
            File("build/reports/world6-authored/earned-routes.txt").apply {
                parentFile!!.mkdirs()
                writeText(publicCombats.joinToString("\n"))
            }
        } finally { harness.close() }
    }

    @Test
    fun compareConstructBeforeImpact() = runConstructPanel(recovery = false)

    @Test
    fun comparePassiveLinkFromEarnedStarts() {
        // The paired audit compares every control decision against the frozen Construct panel.
        org.junit.Assume.assumeTrue("Supply the matched post-dock fixture for the Link experiment",
            System.getenv("CREW_BALANCE_DOCK_FIXTURE") != null)
        runConstructPanel(recovery = true)
    }

    private fun runConstructPanel(recovery: Boolean) {
        val earned = mutableListOf<EarnedFight>()
        focusStarts = earned
        try { traceEarnedRoutes() } finally { focusStarts = null }
        progressionRoute = null
        withEarnedDock { experiment, dock -> experiment.compareConstruct(earned, dock, recovery) }
    }

    @Test
    fun compareDeepTearAndSilence() {
        val earned = mutableListOf<EarnedFight>()
        focusStarts = earned
        try { traceEarnedRoutes() } finally { focusStarts = null }
        progressionRoute = null
        withEarnedDock { experiment, dock -> experiment.compareFocus(earned, dock) }
    }

    // Capture pending encounters before any test commands. Restore the same earned inputs for every policy.
    private var stasisStarts: MutableList<Pair<String, GameSessionState>>? = null

    @Test fun compareStasisFromLinkCampaign() {
        org.junit.Assume.assumeTrue(System.getenv("STASIS_PANEL") == "1")
        require(System.getenv("LINK_CAMPAIGN_AVATAR_RETRY") == null)
        val seeds = (System.getenv("CREW_BALANCE_SEEDS") ?: "17").split(',').map { it.trim().toInt() }
        require(seeds.distinct() == seeds)
        val failures = mutableListOf<String>()
        val output = if (System.getenv("CONTROL_AUDIT") == "1") "control-audit" else "stasis"
        val reports = File("build/reports/$output").apply { mkdirs() }
        for (seed in seeds) {
            val starts = mutableListOf<Pair<String, GameSessionState>>()
            stasisStarts = starts
            try {
                playLinkCampaign("stasis-reference", seed)
            } catch (failure: IllegalStateException) {
                if (failure.message?.startsWith("Public combat failed in ") != true) throw failure
                failures += "campaign $seed " + failure.message.orEmpty().substringBefore(';')
            } finally { stasisStarts = null }
            progressionRoute = null
            check(starts.isNotEmpty() && assistance.isEmpty())
            val harness = ProductionCampaignHarness(File(saveDir, "stasis-$seed"), testDispatcher, testScope, starts.first().second)
            try {
                val attacks = harness.worldDataSource.loadSkills(1).filter { it.basePower > 0 &&
                    !com.example.starborn.domain.combat.CombatElements.isHealing(it) }.map { it.id }.toSet()
                File(reports, "$seed.jsonl").bufferedWriter().use { writer ->
                    for ((id, snapshot) in starts) for (plan in StasisTrial.plans) {
                        harness.sessionStore.restore(snapshot)
                        harness.inventoryService.restore(snapshot.inventory)
                        val trace = LinkCampaignTrace(seed, null)
                        linkCampaign = trace
                        harness.playPublicEncounter(id, pending = true, stasis = StasisTrial(plan, attacks))
                        val row = trace.encounters.single()
                        writer.appendLine(moshi.adapter(Map::class.java).toJson(row))
                        if (row["outcome"] == "timeout") failures += "$seed $id $plan timeout"
                    }
                }
            } finally {
                linkCampaign = null
                harness.close()
            }
        }
        assertTrue("Unfinished runs: $failures", failures.isEmpty())
    }

    private val smokeStarts = mutableListOf<Pair<String, GameSessionState>>()

    private fun compareSmokeGuard(seed: Int, panel: String) {
        check(smokeStarts.isNotEmpty() && assistance.isEmpty())
        progressionRoute = null
        val harness = ProductionCampaignHarness(File(saveDir, "smoke-$seed"), testDispatcher, testScope, smokeStarts.first().second)
        try {
            File("build/reports/smoke-idle-$panel/choices-$seed.jsonl").bufferedWriter().use { writer ->
                for ((id, snapshot) in smokeStarts) {
                    for (plan in SmokeGuardTrial.plans) {
                        harness.sessionStore.restore(snapshot)
                        harness.inventoryService.restore(snapshot.inventory)
                        val trace = LinkCampaignTrace(seed, null)
                        linkCampaign = trace
                        val audit = CampaignMissAudit(harness.worldDataSource, varyOpening = panel == "varied")
                        harness.missAudit = audit
                        val trial = SmokeGuardTrial(plan, harness.smokeAttacks)
                        harness.playPublicEncounter(id, pending = true, smokeReplay = trial)
                        val row = trace.encounters.single() + ("audit" to audit.fights.single())
                        writer.appendLine(moshi.adapter(Map::class.java).toJson(row))
                        // No defensive decision to vary on this earned start.
                        if (plan == "normal" && (row["first"] as Map<*, *>).isEmpty()) break
                    }
                }
            }
        } finally {
            linkCampaign = null
            smokeStarts.clear()
            harness.close()
        }
    }

    private var shoreArrival: GameSessionState? = null

    // Replay a single earned arrival three ways. No isolated outcome flows back to the route.
    private fun compareShore(seed: Int, arrival: GameSessionState) {
        val study = requireNotNull(System.getenv("CAMPAIGN_MISS_AUDIT"))
        val output = File("build/reports/control-hit-shore-$study/shore-$seed.jsonl")
        output.parentFile!!.mkdirs()
        progressionRoute = null
        output.bufferedWriter().use { writer ->
            for (arm in ControlHitTrial.entries) {
                val harness = ProductionCampaignHarness(File(saveDir, "shore-$seed-$arm"), testDispatcher, testScope, arrival)
                try {
                    harness.sessionStore.restore(arrival)
                    harness.inventoryService.restore(arrival.inventory)
                    val trace = LinkCampaignTrace(seed, null)
                    linkCampaign = trace
                    val audit = CampaignMissAudit(harness.worldDataSource, varyOpening = study == "varied")
                    harness.missAudit = audit
                    harness.controlHitTrial = arm
                    harness.playPublicEncounter("silent_shore_wraith", pending = true, isolatedShore = true)
                    val row = trace.encounters.single() + mapOf("arm" to arm.name, "audit" to audit.fights.single())
                    writer.appendLine(moshi.adapter(Map::class.java).toJson(row))
                    check(row["outcome"] != "timeout" && assistance.isEmpty())
                } finally {
                    linkCampaign = null
                    harness.close()
                }
            }
        }
    }

    @Test
    fun continuousMainLinkComparison() {
        val mode = System.getenv("LINK_CAMPAIGN")
        org.junit.Assume.assumeTrue("Opt in with LINK_CAMPAIGN=passive", mode != null)
        require(mode == "passive")
        val seeds = (System.getenv("CREW_BALANCE_SEEDS") ?: "17").split(',').map { it.trim().toInt() }
        require(seeds.distinct() == seeds)
        val failures = mutableListOf<String>()
        for (seed in seeds) {
            try {
                playLinkCampaign(requireNotNull(mode), seed)
            } catch (failure: IllegalStateException) {
                if (failure.message?.startsWith("Public combat failed in ") != true) throw failure
                failures += "seed $seed: " + failure.message.orEmpty().substringBefore(';')
            }
            if (System.getenv("SMOKE_GUARD") == "idle")
                compareSmokeGuard(seed, requireNotNull(System.getenv("CAMPAIGN_MISS_AUDIT")))
            shoreArrival?.let { compareShore(seed, it) }
            shoreArrival = null
        }
        assertTrue("Unfinished campaigns: $failures", failures.isEmpty())
    }

    private fun playLinkCampaign(mode: String, seed: Int) {
        val retrySeed = System.getenv("LINK_CAMPAIGN_AVATAR_RETRY")?.toInt()
        val trace = LinkCampaignTrace(seed, retrySeed)
        publicCombats.clear()
        progressionRows.clear()
        prototypeSkillsUsed.clear()
        world3RewardObservations.clear()
        linkCampaign = trace
        useProductionCrewRules = true
        progressionRoute = "main"
        val folder = File(saveDir, "$mode-$seed").apply { mkdirs() }
        val harness = ProductionCampaignHarness(folder, testDispatcher, testScope)
        val missStudy = System.getenv("CAMPAIGN_MISS_AUDIT")
        val observeMisses = missStudy in setOf("baseline", "varied")
        val trial = System.getenv("CONTROL_HIT_TRIAL")
        val smoke = System.getenv("SMOKE_GUARD")
        val openingPlan = System.getenv("ALLY_OPENING")
        if (openingPlan != null) {
            require(openingPlan in setOf("ordinary", "basic") && smoke == "upgrade" && observeMisses &&
                trial == null && retrySeed == null && System.getenv("TUNE_WORLD_AUDIT") == null)
            harness.openingTrial = AllyOpeningTrial(openingPlan == "basic")
        }
        val ending = if (System.getenv("TUNE_WORLD_AUDIT") == "1") {
            require(observeMisses && smoke == "upgrade" && retrySeed == null)
            TuneWorldObservation(File("build/reports/tune-world-$missStudy"), seed)
        } else null
        if (smoke != null) {
            require(observeMisses && trial == null && smoke in setOf("idle", "upgrade"))
            harness.smokePlan = smoke
        }
        if (trial != null) {
            require(observeMisses && trial in setOf("shore", "hit", "rolls"))
            harness.controlHitTrial = when (trial) {
                "hit" -> ControlHitTrial.REQUIRE_HIT
                "rolls" -> ControlHitTrial.MATCH_ROLLS
                else -> ControlHitTrial.CONTROL
            }
        }
        if (observeMisses) {
            require(mode == "passive" && retrySeed == null)
            harness.missAudit = CampaignMissAudit(harness.worldDataSource, varyOpening = missStudy == "varied")
        }
        try {
            val agent = LegalCampaignAgent(harness)
            agent.playWorld1()
            agent.playWorld2()
            agent.playWorld3()
            agent.playWorld4()
            agent.playWorld5()
            agent.playWorld6(ending = ending)
            val end = harness.sessionStore.state.value
            assertTrue(assistance.isEmpty())
            assertEquals("source_new_world", end.roomId)
            assertTrue("ms_game_complete" in end.completedMilestones && "ms_credits_seen" in end.completedMilestones)
            assertTrue("source_art_tune_world" in end.unlockedSkills)
            assertEquals(30, end.completedQuests.count { it.matches(Regex("w[1-6]_mq[0-9]{2}")) })
            val complete = harness.saveSlot(3)
            assertEquals(complete, harness.loadSlot(3))
            if (ending != null) {
                linkCampaign = null
                observePostgame(complete, seed, ending)
            }
        } finally {
            val end = harness.sessionStore.state.value
            val result = mapOf("mode" to mode, "encounters" to trace.encounters, "rests" to trace.rests,
                "progression" to progressionRows, "log" to publicCombats, "assistance" to assistance,
                "creditsSeen" to ("ms_credits_seen" in end.completedMilestones),
                "quests" to end.completedQuests.sorted(), "credits" to end.playerCredits,
                "inventory" to harness.inventoryService.snapshot(), "hp" to end.partyMemberHp)
            val label = retrySeed?.let { "-retry-$it" }.orEmpty()
            val directory = when {
                openingPlan != null -> "ally-opening-$openingPlan-$missStudy"
                ending != null -> "tune-world-$missStudy"
                smoke != null -> "smoke-$smoke-$missStudy"
                trial != null -> "control-hit-$trial-$missStudy"
                observeMisses -> "control-misses-$missStudy"
                else -> "link-campaign"
            }
            if (observeMisses) {
                val fights = requireNotNull(harness.missAudit).fights
                check(fights.size == trace.encounters.size)
                harness.openingTrial?.let { audit ->
                    check(audit.fights.size == fights.size)
                    File("build/reports/$directory/commands-$seed.json").apply {
                        parentFile!!.mkdirs()
                        writeText(moshi.adapter(List::class.java).toJson(audit.fights))
                    }
                }
                File("build/reports/$directory/events-$seed$label.json").apply {
                    parentFile!!.mkdirs()
                    writeText(moshi.adapter(List::class.java).toJson(fights))
                }
            }
            File("build/reports/$directory/$mode-$seed$label.json").apply {
                parentFile!!.mkdirs()
                writeText(moshi.adapter(Map::class.java).indent("  ").toJson(result))
            }
            harness.close()
            linkCampaign = null
        }
    }

    // Only the test copy enters postgame. Keep the original campaign report intact.
    private fun observePostgame(complete: GameSessionState, seed: Int, trace: TuneWorldObservation) {
        val h = ProductionCampaignHarness(File(saveDir, "diner-$seed"), testDispatcher, testScope, complete)
        try {
            h.settle()
            val agent = LegalCampaignAgent(h)
            val save = h.sessionStore.state.value
            trace.checkpoint("Diner reload", save)
            check(save.unlockedSkills == complete.unlockedSkills && save.playerXp == complete.playerXp)
            val plus = com.example.starborn.domain.session.GameBootstrap.newGamePlus(
                h.worldDataSource.loadCharacters(), h.itemRepository.allItems().toList(), save)
            trace.checkpoint("NG+ seed only", plus)
            agent.performAction("w6_replay_epilogue")
            trace.checkpoint("Photo replay", h.sessionStore.state.value)
            check(h.sessionStore.state.value.playerXp == save.playerXp)
            h.restAtVisibleStop()
            for (room in listOf("source_center", "source_spire_arena", "source_memory_fragments",
                "source_memory_stair_node_scale_02")) {
                agent.navigateLegalPath(room)
                val enemies = h.explorationVm.uiState.value.enemies
                trace.record("Walk | $room enemies=$enemies")
                if (enemies.isEmpty()) continue
                if (seed == 17) runBlocking {
                    val copy = GameSessionPersistence(File("build/reports/tune-world-device").apply { mkdirs() })
                    copy.writeSlot(1, complete)
                    copy.writeSlot(2, h.sessionStore.state.value)
                }
                h.explorationVm.engageEnemy(enemies.first())
                h.settle()
                val pending = h.sessionStore.state.value.pendingBattleJson
                if (pending.isBlank()) continue
                val descriptor = requireNotNull(moshi.adapter(com.example.starborn.domain.combat.EncounterDescriptor::class.java)
                    .fromJson(pending))
                val vm = h.publicCombat(descriptor.enemies.map { it.enemyId }, seed)
                try {
                    vm.onScreenReady()
                    for (tick in 0 until 4800) {
                        testDispatcher.scheduler.advanceTimeBy(50)
                        testDispatcher.scheduler.runCurrent()
                        if (vm.lungeActorId.value != null) vm.onLungeFinished(vm.lungeToken.value)
                        if (vm.missLungeActorId.value != null) vm.onMissLungeFinished(vm.missLungeToken.value)
                        if (vm.combatState?.outcome != null) break
                        if (vm.buildHint.value != null) vm.dismissBuildHint()
                        save.partyMembers.forEach(vm::selectReadyPlayer)
                        val actor = vm.awaitingAction.value ?: continue
                        if (trace.command(vm, actor)) return
                    }
                    trace.record("Ended before cast | ${vm.combatState?.outcome}")
                    return
                } finally { vm.close() }
            }
            trace.record("No engagement on return path")
        } finally { h.close() }
    }

    @Test
    fun earnedRoutesTraceUnlocksAndEquipmentBeforeCombat() {
        traceEarnedRoutes()
        File("build/reports/player-choices/earned-progression.json").apply {
            parentFile!!.mkdirs()
            writeText(moshi.adapter(List::class.java).indent("  ").toJson(progressionRows))
        }
    }

    private fun traceEarnedRoutes() {
        useProductionCrewRules = true
        for (optional in listOf(false, true)) {
            progressionRoute = if (optional) "optional" else "main"
            val harness = ProductionCampaignHarness(saveDir, testDispatcher, testScope)
            try {
                val agent = LegalCampaignAgent(harness)
                agent.playWorld1(completionist = optional)
                agent.playWorld2(completionist = optional, defeatOptionalPairs = optional)
                agent.playWorld3(completionist = optional)
                agent.playWorld4(completionist = optional)
                agent.playWorld5(completionist = optional)
                agent.playWorld6(completionist = optional)
                assertTrue("Route reaches credits", "ms_credits_seen" in harness.sessionStore.state.value.completedMilestones)
            } finally { harness.close() }
        }
        assertTrue(assistance.isEmpty())
        for (route in listOf("main", "optional")) {
            assertEquals((1..6).map { "world_$it" }.toSet(),
                progressionRows.filter { it["route"] == route }.map { it["world"] }.toSet())
        }
    }

    @Test
    fun earnedGearChangesCombatFromIdenticalCheckpoints() {
        useProductionCrewRules = true
        compareEarnedGear = true
        val harness = ProductionCampaignHarness(saveDir, testDispatcher, testScope)
        try {
            val agent = LegalCampaignAgent(harness)
            agent.playWorld1()
            agent.playWorld2()
            agent.playWorld3()
            agent.playWorld4()
            agent.playWorld5()
            agent.playWorld6()
            assertTrue(assistance.isEmpty())
            val rows = publicCombats.filter { it.startsWith("GEAR ") }
            assertEquals(36, rows.size)
            File("build/reports/player-choices/earned-gear.txt").apply {
                parentFile!!.mkdirs()
                writeText(rows.joinToString("\n", postfix = "\n"))
            }
        } finally { harness.close() }
    }

    @Test
    fun earnedTitanAndSilenceCompareCombatChoicesFromIdenticalSaves() {
        useProductionCrewRules = true
        compareEarnedBossChoices = true
        val source = WorldAssetDataSource(AssetJsonReader(DesktopAssetProvider(
            listOf(assets, File(root, "app/src/debug/assets"))), moshi))
        val harness = ProductionCampaignHarness(saveDir, testDispatcher, testScope,
            initialState = requireNotNull(source.loadWorld1Checkpoint("w1_mq05")))
        try {
            val agent = LegalCampaignAgent(harness)
            agent.finishWorld1Launch()
            agent.playWorld2()
            agent.playWorld3()
            agent.playWorld4()
            agent.playWorld5()
            agent.playWorld6()
            assertTrue(assistance.isEmpty())
            val rows = publicCombats.filter { it.startsWith("CHOICE ") }
            assertEquals(24, rows.size)
            File("build/reports/player-choices/earned-boss-choices.txt").apply {
                parentFile!!.mkdirs()
                writeText((rows + publicCombats.filter { it.startsWith("SALVO ") }).joinToString("\n", postfix = "\n"))
            }
        } finally { harness.close() }
    }

    @Test
    fun productionWorlds456CompletionistRoutesVerifyBranchesAndCredits() {
        useProductionCrewRules = true
        exportProgressionSaves = true
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope)
        try {
            val agent = LegalCampaignAgent(h)
            agent.playWorld1(); agent.playWorld2(completionist = true); agent.playWorld3(completionist = true)
            h.saveSlot(6)
            val snapshots = mutableListOf<String>()
            for (alternate in listOf(false, true)) {
                exportProgressionSaves = !alternate
                h.loadSlot(6)
                agent.playWorld4(completionist = true, alternate = alternate)
                assertTrue(h.sessionStore.state.value.completedQuests.containsAll((16..20).map { "w4_sq$it" } + "w4_sq_crucible"))
                assertEquals(alternate, "ms_w4_units_defend_workers" in h.sessionStore.state.value.completedMilestones)
                snapshots += "W4 alternate=$alternate XP=${h.sessionStore.state.value.playerXp} AP=${h.sessionStore.state.value.playerAp} credits=${h.sessionStore.state.value.playerCredits}"
                agent.playWorld5(completionist = true, alternate = alternate)
                assertTrue(h.sessionStore.state.value.completedQuests.containsAll((21..25).map { "w5_sq$it" }))
                assertEquals(alternate, "ms_w5_guardian_covenant" in h.sessionStore.state.value.completedMilestones)
                snapshots += "W5 alternate=$alternate XP=${h.sessionStore.state.value.playerXp} AP=${h.sessionStore.state.value.playerAp} credits=${h.sessionStore.state.value.playerCredits}"
                agent.playWorld6(completionist = true, alternate = alternate)
                val end = h.saveSlot(7)
                assertTrue(end.completedQuests.containsAll((26..30).map { "w6_sq$it" }))
                assertEquals(alternate, "ms_w6_workers_unshackled" in end.completedMilestones)
                assertTrue("ms_game_complete" in end.completedMilestones)
                assertTrue("ms_credits_seen" in end.completedMilestones)
                h.loadSlot(7)
                assertEquals(end.inventory, h.sessionStore.state.value.inventory)
                assertEquals(end.playerXp, h.sessionStore.state.value.playerXp)
                assertEquals(end.playerAp, h.sessionStore.state.value.playerAp)
                snapshots += "W6 alternate=$alternate XP=${end.playerXp} AP=${end.playerAp} credits=${end.playerCredits}; quests=${end.completedQuests}; items=${end.inventory}; skills=${end.unlockedSkills}"
            }
            assertTrue("All routes require public actions and earned resources", assistance.isEmpty())
            File("build/reports/worlds456-readiness/earned-completionist-routes.txt").apply {
                requireNotNull(parentFile).mkdirs()
                writeText("Production crew; real combat; earned W4 arrival; complementary Quality Control/guardian/HR branches; known answers and seed 17.\n" +
                    snapshots.joinToString("\n") + "\n" + world3RewardObservations.joinToString("\n") + "\n" + publicCombats.joinToString("\n") + "\nAssistance: $assistance\n")
            }
        } finally { h.close() }
    }

    @Test
    fun earnedWorld1LaunchCheckpointResumesThroughActualCombatAndSaveReload() {
        useProductionCrewRules = true
        val reader = AssetJsonReader(DesktopAssetProvider(listOf(assets, File(root, "app/src/debug/assets"))), moshi)
        val source = WorldAssetDataSource(reader)
        val ids = listOf("w1_mq02", "w1_mq03", "w1_mq04", "w1_mq05", "w1_sq01", "w1_sq02", "w1_sq03", "w1_sq04", "w1_sq05", "w1_minecart_puzzle")
        ids.forEach { id ->
            val checkpoint = requireNotNull(source.loadWorld1Checkpoint(id)) { "Missing earned checkpoint: $id" }
            assertTrue(checkpoint.completedQuests.contains("w1_mq01"))
            assertEquals("mining_pistol", checkpoint.equippedWeapons["nova"])
            assertEquals("nova_flux_liner", checkpoint.equippedArmors["nova"])
            assertFalse("Target must not already be completed: $id", id in checkpoint.completedQuests)
        }
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope,
            initialState = requireNotNull(source.loadWorld1Checkpoint("w1_mq05")))
        try {
            LegalCampaignAgent(h).finishWorld1Launch()
            assertTrue(assistance.isEmpty())
            assertEquals(1, publicCombats.count { it.contains("enemies=[the_iron_warden]") })
            assertEquals("sector9_crash_site", h.sessionStore.state.value.roomId)
            val saved = h.saveSlot(7)
            assertEquals(saved, h.loadSlot(7))
        } finally { h.close() }
    }

    @Test
    fun narrativeMainRouteExportsReviewSavesWithoutOptionalMemoryQuests() {
        exportNarrativeReview = true
        productionCrewCampaignEarnsItsOpeningSuppliesAndReachesCredits()
        val saves = GameSessionPersistence(File("build/reports/narrative-review/slots"))
        val beforeEnding = runBlocking { requireNotNull(saves.readSlot(10)) }
        assertFalse("The ending must work without Tideglass Day", "w2_sq03" in beforeEnding.completedQuests)
        assertFalse("The refusal must work without Jed's Echo", "w6_sq26" in beforeEnding.completedQuests)

        // Return along the earned route to review the optional lesson separately.
        val bridge = runBlocking { requireNotNull(saves.readSlot(8)) }
        var h = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = bridge)
        try {
            val agent = LegalCampaignAgent(h)
            agent.navigateLegalPath("source_orion_chorus")
            agent.performAction("w6_sq26_jed_echo")
            agent.navigateLegalPath("source_echo_workbench")
            h.exportNarrativeReviewSave(11)
            val lesson = h.explorationVm.uiState.value.actions.single {
                it is com.example.starborn.domain.model.GenericAction && it.actionEvent == "w6_sq26_hear_lesson"
            }
            h.explorationVm.onActionSelected(lesson)
            h.settle()
            assertNotNull(h.cinematicCoordinator.state.value)
            assertFalse("Starting the lesson cannot credit it", "ms_w6_jed_lesson_heard" in h.sessionStore.state.value.completedMilestones)
            val pending = h.saveSlot(12)
            assertTrue("An interrupted lesson must be recoverable", pending.pendingEventCinematics.isNotEmpty())
            h.close()
            h = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = pending)
            agent.attach(h)
            assertNotNull("The lesson resumes in a new session", h.cinematicCoordinator.state.value)
            while (h.cinematicCoordinator.state.value != null) {
                h.explorationVm.skipCinematic()
                h.settle()
            }
            assertTrue("Completion credits the lesson", "ms_w6_jed_lesson_heard" in h.sessionStore.state.value.completedMilestones)
            assertTrue("talk_to_jed" in h.sessionStore.state.value.questTasksCompleted["w6_sq26"].orEmpty())
            assertFalse("The final gate still needs doing", "w6_sq26" in h.sessionStore.state.value.completedQuests)
            agent.navigateLegalPath("source_echo_patrol")
            val beforeReward = h.sessionStore.state.value
            agent.performAction("w6_sq26_carry_legacy")
            val rewarded = h.saveSlot(12)
            assertEquals(beforeReward.playerXp + 600, rewarded.playerXp)
            assertTrue("nova_legacy" in rewarded.unlockedSkills)
            h.loadSlot(12)
            agent.navigateLegalPath("source_echo_workbench")
            agent.performAction("w6_sq26_hear_lesson")
            assertNull("Completed lesson is an inspection", h.cinematicCoordinator.state.value)
            agent.navigateLegalPath("source_echo_patrol")
            agent.performAction("w6_sq26_carry_legacy")
            assertEquals("Revisiting cannot pay twice", rewarded.playerXp, h.sessionStore.state.value.playerXp)
            assertEquals(rewarded.inventory, h.sessionStore.state.value.inventory)
            assertTrue(assistance.isEmpty())
        } finally { h.close() }
    }

    @Test
    fun source198SavesResumeCrossingFinalNoteAndDinerWithoutDuplicateRewards() {
        useProductionCrewRules = true
        val dir = File(saveDir, "source198")
        check(File(root, "app/src/androidTest/assets/source198").copyRecursively(dir))
        val disk = GameSessionPersistence(dir)
        for (slot in 1..7) {
            val old = runBlocking { requireNotNull(disk.readSlot(slot)) }
            val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = old)
            try {
                val agent = LegalCampaignAgent(h)
                h.settle()
                val vm = h.explorationVm
                fun state() = h.sessionStore.state.value
                assertEquals(old.playerXp, state().playerXp)
                assertEquals(old.inventory, state().inventory)
                if (slot <= 4) {
                    val anchors = old.completedMilestones.count { it.startsWith("ms_w6_bridge_") && it.endsWith("_anchor") }
                    assertEquals(listOf(0, 3, 4, 4)[slot - 1], anchors)
                    if (anchors < 4) {
                        assertNotEquals(true, state().roomStates["source_memory_bridge"]?.get("bridge_built"))
                        agent.performAction("w6_bridge_open")
                        assertEquals(4 - anchors, vm.uiState.value.activeDialogue?.remainingBridgePieces?.size)
                        agent.finishDialogue("reach")
                    }
                    assertEquals("slot $slot", true, state().roomStates["source_memory_bridge"]?.get("bridge_built"))
                    assertTrue("build_bridge" in state().questTasksCompleted["w6_mq28"].orEmpty())
                    if (slot != 4) agent.navigateLegalPath("source_memory_bridge_span")
                    assertEquals("source_memory_bridge_span", state().roomId)
                    assertEquals(old.playerXp, state().playerXp)
                    continue
                }
                if (slot == 5) {
                    val focus = vm.uiState.value.actions.single { it is com.example.starborn.domain.model.TuningPuzzleAction }
                    vm.onActionSelected(focus)
                    h.settle()
                    vm.updateTuningSlider("entry", 2f)
                    vm.updateTuningSlider("interval", 1f)
                    vm.updateTuningSlider("breath", 1f)
                    vm.submitTuningPuzzle()
                    h.settle()
                }
                if (slot <= 6) {
                    assertEquals("scene_w6_final_note", h.cinematicCoordinator.state.value?.scene?.id)
                    vm.skipCinematic()
                    h.settle()
                    assertEquals("scene_w6_epilogue_credits", h.cinematicCoordinator.state.value?.scene?.id)
                    vm.skipCinematic()
                    h.settle()
                }
                val expected = old.playerXp + if (slot == 7) 0 else 3000
                assertEquals("source_new_world", state().roomId)
                assertTrue(state().completedMilestones.containsAll(listOf("ms_game_complete", "ms_credits_seen")))
                assertEquals(expected, state().playerXp)
                agent.performAction("w6_replay_epilogue")
                assertEquals(expected, state().playerXp)
                assertTrue(state().pendingEventCinematics.isEmpty())
            } finally { h.close() }
        }
    }

    @Test
    fun dinerReceiverKeepsTravelersVoiceAndLastLineForEveryDiscoveryRoute() {
        val dir = File(saveDir, "diner")
        check(File(root, "app/src/androidTest/assets/source198").copyRecursively(dir))
        val old = runBlocking { requireNotNull(GameSessionPersistence(dir).readSlot(7)) }
        val slip = "ms_w3_jed_mail_slip_found"
        val flags = setOf(slip, "ms_w1_mq01_netting_checked", "ms_w4_elara_ledger_seen",
            "ms_w5_jed_feed_seen", "ms_w3_blackmail_unlocked", "ms_w3_ledger_weaponized")
        val routes = listOf(emptySet(), flags - "ms_w3_blackmail_unlocked", flags - "ms_w3_ledger_weaponized") +
            flags.map { setOf(it) }
        for (route in routes) {
            val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope,
                initialState = old.copy(completedMilestones = old.completedMilestones - flags + route))
            try {
                val vm = h.explorationVm
                LegalCampaignAgent(h).navigateLegalPath("source_new_world_node_scale_final")
                vm.onActionSelected(vm.uiState.value.actions.single {
                    it is com.example.starborn.domain.model.GenericAction && it.actionEvent == "w6_listen_homecoming"
                })
                h.settle()
                fun step() = requireNotNull(vm.uiState.value.cinematic).step
                fun advance() { vm.advanceCinematic(); h.settle() }
                assertEquals(slip in route, step().interaction?.prompt?.contains("87 kHz") == true)
                advance()
                assertEquals(slip in route, "04-B" in step().text)
                advance()
                assertEquals("vo_w6_traveler_home", step().voiceCue)
                advance()
                assertEquals("Then keep walking. The diner’s open.", step().text)
                advance()
                assertTrue("ms_w6_homecoming_heard" in h.sessionStore.state.value.completedMilestones)
                assertEquals(old.playerXp, h.sessionStore.state.value.playerXp)
            } finally { h.close() }
        }
    }

    @Test
    fun productionCrewCampaignEarnsItsOpeningSuppliesAndReachesCredits() {
        useProductionCrewRules = true
        `fresh game legal route traverses Worlds 1 through 6 to ms_game_complete with save reload checkpoints`()
        File("build/reports/crew-production/campaign.txt").apply {
            requireNotNull(parentFile).mkdirs()
            writeText("Crew rules; no seeded Cryo-Inductor or Scrap Metal; all 30 main quests; credits; world-boundary save/reload; zero assisted combat actions.\n" + publicCombats.joinToString("\n"))
        }
    }

    @Test
    fun `fresh game legal route traverses Worlds 1 through 6 to ms_game_complete with save reload checkpoints`() {
        recordSystemsAudit = true
        var harness = ProductionCampaignHarness(saveDir, testDispatcher, testScope)
        try {
            val runner = LegalCampaignAgent(harness)

            // --- WORLD 1: THE HOMESTEAD & MINING COLONY ---
            runner.playWorld1()

            // Checkpoint 1 Save / Reload
            val w1Saved = harness.saveSlot(1)
            harness.close()
            harness = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = w1Saved)
            runner.attach(harness)
            val w1Restored = harness.loadSlot(1)
            assertEquals("World 1 save/reload state parity", w1Saved, w1Restored)
            assertEquals("sector9_crash_site", harness.sessionStore.state.value.roomId)
            assertTrue(harness.sessionStore.state.value.activeQuests.contains("w2_mq01"))
            assertTrue(harness.sessionStore.state.value.completedQuests.contains("w1_mq05"))

            // --- WORLD 2: SECTOR 9 UNCHARTED WILDS ---
            runner.playWorld2()
            assertTrue("Worlds 1-2 must have no assisted actions or victories", assistance.isEmpty())
            File("build/reports/campaign-systems/public-worlds12-combat.txt").apply {
                requireNotNull(parentFile).mkdirs()
                writeText(publicCombats.joinToString("\n") + "\nRemaining synthetic victories:\n" + assistance.joinToString("\n") + "\n")
            }

            // Checkpoint 2 Save / Reload
            val w2Saved = harness.saveSlot(2)
            harness.close()
            harness = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = w2Saved)
            runner.attach(harness)
            val w2Restored = harness.loadSlot(2)
            assertEquals("World 2 save/reload state parity", w2Saved, w2Restored)
            assertEquals("spire_sewers_landing", harness.sessionStore.state.value.roomId)
            assertTrue(harness.sessionStore.state.value.completedQuests.contains("w2_mq05"))
            assertTrue(harness.sessionStore.state.value.completedMilestones.contains("ms_w2_mq05_complete"))

            // --- WORLD 3: THE SPIRE ---
            runner.playWorld3()
            assertTrue("Worlds 1-3 must have no assisted actions or victories", assistance.isEmpty())
            File("build/reports/campaign-systems/public-worlds123-combat.txt").apply {
                requireNotNull(parentFile).mkdirs()
                writeText(publicCombats.joinToString("\n") + "\nAssisted actions: 0\n")
            }

            // Checkpoint 3 Save / Reload
            val w3Saved = harness.saveSlot(3)
            harness.close()
            harness = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = w3Saved)
            runner.attach(harness)
            val w3Restored = harness.loadSlot(3)
            assertEquals("World 3 save/reload state parity", w3Saved, w3Restored)
            assertEquals("foundry_slag_landing", harness.sessionStore.state.value.roomId)
            assertTrue(harness.sessionStore.state.value.completedQuests.contains("w3_mq15"))
            assertTrue(harness.sessionStore.state.value.completedMilestones.contains("ms_w3_mq15_complete"))

            // --- WORLD 4: THE FOUNDRY ---
            runner.playWorld4()
            assertTrue("Worlds 1-4 must have no assisted actions or victories", assistance.isEmpty())
            File("build/reports/campaign-systems/public-worlds1234-combat.txt").apply {
                requireNotNull(parentFile).mkdirs()
                writeText(publicCombats.joinToString("\n") + "\nAssisted actions: 0\n")
            }

            // Checkpoint 4 Save / Reload
            val w4Saved = harness.saveSlot(1)
            harness.close()
            harness = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = w4Saved)
            runner.attach(harness)
            val w4Restored = harness.loadSlot(1)
            assertEquals("World 4 save/reload state parity", w4Saved, w4Restored)
            assertEquals("orbital_executive_dock", harness.sessionStore.state.value.roomId)
            assertTrue(harness.sessionStore.state.value.completedQuests.contains("w4_mq20"))
            assertTrue(harness.sessionStore.state.value.completedMilestones.contains("ms_w5_access_unlocked"))

            // --- WORLD 5: THE ORBITAL RING ---
            runner.playWorld5()
            assertTrue("Worlds 1-5 must have no assisted actions or victories", assistance.isEmpty())
            File("build/reports/campaign-systems/public-worlds12345-combat.txt").apply {
                requireNotNull(parentFile).mkdirs()
                writeText(publicCombats.joinToString("\n") + "\nAssisted actions: 0\n")
            }

            // Checkpoint 5 Save / Reload
            val w5Saved = harness.saveSlot(2)
            harness.close()
            harness = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = w5Saved)
            runner.attach(harness)
            val w5Restored = harness.loadSlot(2)
            assertEquals("World 5 save/reload state parity", w5Saved, w5Restored)
            assertEquals("source_campfire", harness.sessionStore.state.value.roomId)
            assertTrue(harness.sessionStore.state.value.completedQuests.contains("w5_mq25"))
            assertTrue(harness.sessionStore.state.value.completedMilestones.contains("ms_w6_access_unlocked"))

            // --- WORLD 6: THE SOURCE & ASCENDED FINALE ---
            runner.playWorld6()
            assertTrue("The entire campaign must use no assisted actions or victories", assistance.isEmpty())
            File("build/reports/campaign-systems/public-full-campaign-combat.txt").apply {
                requireNotNull(parentFile).mkdirs()
                writeText(publicCombats.joinToString("\n") + "\nAssisted actions: 0\n")
            }

            // Final Verification
            val finalState = harness.sessionStore.state.value
            assertEquals("source_new_world", finalState.roomId)
            assertTrue("Milestone ms_game_complete must be set", finalState.completedMilestones.contains("ms_game_complete"))
            assertTrue("Milestone ms_credits_seen must be set", finalState.completedMilestones.contains("ms_credits_seen"))
            assertTrue("Final skill source_art_tune_world must be unlocked", finalState.unlockedSkills.contains("source_art_tune_world"))
            assertTrue("w6_mq30 must be completed", finalState.completedQuests.contains("w6_mq30"))

            val allMainQuests = (1..6).flatMap { w ->
                when (w) {
                    1 -> (1..5).map { "w1_mq%02d".format(it) }
                    2 -> (1..5).map { "w2_mq%02d".format(it) }
                    3 -> (11..15).map { "w3_mq%02d".format(it) }
                    4 -> (16..20).map { "w4_mq%02d".format(it) }
                    5 -> (21..25).map { "w5_mq%02d".format(it) }
                    6 -> (26..30).map { "w6_mq%02d".format(it) }
                    else -> emptyList()
                }
            }.toSet()
            assertTrue("All 30 main quests must be completed. Missing: ${allMainQuests - finalState.completedQuests}",
                finalState.completedQuests.containsAll(allMainQuests))

            val completedSave = harness.saveSlot(3)
            harness.close()
            harness = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = completedSave)
            assertEquals("Completed ending must survive save/reload", completedSave, harness.loadSlot(3))
            assertTrue("Credits flag must persist", "ms_credits_seen" in harness.sessionStore.state.value.completedMilestones)

            systemsAudit.writeReports(assistance)
        } finally {
            harness.close()
        }
    }

    @Test
    fun `unlocked public route buys a base catches components crafts and sells after Astra return`() {
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope)
        try {
            val setup = LegalCampaignAgent(h)
            setup.playWorld1()
            setup.playWorld2()
            val assistedSetup = assistance.size
            val started = testDispatcher.scheduler.currentTime
            val log = mutableListOf("Setup completed through public World 2 route; procurement slice starts at Spire landing.")
            fun note(text: String) { log += "${testDispatcher.scheduler.currentTime - started} ms | ${h.sessionStore.state.value.roomId} | $text" }
            fun walk(target: String) {
                val start = requireNotNull(h.sessionStore.state.value.roomId)
                val path = requireNotNull(h.findBfsPath(start, target)) { "Public slice needs a connected route: $start -> $target" }
                for ((direction, nextRoom) in path) {
                    val named = h.explorationVm.uiState.value.actions.filterIsInstance<com.example.starborn.domain.model.TravelAction>()
                        .firstOrNull { it.direction == direction }
                    if (named != null) h.explorationVm.onActionSelected(named) else h.explorationVm.travel(direction)
                    h.settle()
                    assertEquals("Public travel must succeed without a room-position fallback", nextRoom, h.sessionStore.state.value.roomId)
                }
                note("Walked to $target")
            }
            fun sail(world: String) {
                val room = requireNotNull(h.sessionStore.state.value.roomId)
                val node = h.hubNodes.first { room in it.rooms }
                walk(node.entryRoom)
                h.explorationVm.requestReturnToHub(); h.settle()
                h.hubVm.enterNode("astra_access") {}; h.settle()
                assertEquals("astra_cargo_bay", h.sessionStore.state.value.roomId)
                walk("astra_bridge")
                val console = h.explorationVm.uiState.value.actions.filterIsInstance<com.example.starborn.domain.model.GenericAction>()
                    .first { it.actionEvent == "astra_nav_console" }
                h.explorationVm.onActionSelected(console); h.settle()
                val destination = com.example.starborn.domain.session.AstraTravel.availableDestinations(h.sessionStore.state.value).single { it.worldId == world }
                h.explorationVm.travelToWorldFromAstra(destination.worldId, destination.hubId, destination.roomId, destination.nodeId)
                h.settle(); testDispatcher.scheduler.advanceTimeBy(1401); h.settle()
                h.explorationVm.disembarkAstra(); h.settle()
                h.hubVm.enterNode(destination.nodeId) {}; h.settle()
                assertEquals(destination.roomId, h.sessionStore.state.value.roomId)
                note("Astra arrived in $world")
            }
            fun merchant(id: String): com.example.starborn.feature.shop.ShopController {
                val action = h.explorationVm.uiState.value.actions.filterIsInstance<com.example.starborn.domain.model.ShopAction>().single { it.shopId == id }
                h.explorationVm.onActionSelected(action); h.settle()
                h.explorationVm.enterPendingShop(); h.settle()
                return com.example.starborn.feature.shop.ShopController(id, h.shopRepository, h.itemRepository, h.inventoryService, h.sessionStore, testScope)
            }
            sail("world_2")
            walk("sector9_stream_falls")
            merchant("davids_provisions").use { shop ->
                val before = h.sessionStore.state.value.playerCredits
                val price = shop.uiState.value.itemsForSale.single { it.id == "fiberglass_rod" }.price
                shop.buyItem("fiberglass_rod", 1); h.settle()
                assertTrue(h.inventoryService.hasItem("fiberglass_rod"))
                assertEquals(before - price, h.sessionStore.state.value.playerCredits)
                note("Bought Resin Rod for $price credits")
            }
            walk("sector9_crash_site")
            sail("world_3")
            walk("spire_sewers_passage")
            val fishAction = h.explorationVm.uiState.value.actions.filterIsInstance<com.example.starborn.domain.model.GenericAction>().single { it.zoneId == "spire_runoff" }
            h.explorationVm.onActionSelected(fishAction); h.settle()
            val fishing = com.example.starborn.feature.fishing.viewmodel.FishingController(h.fishingService, "spire_runoff", kotlin.random.Random(11), testScope)
            var casts = 0
            try {
                h.settle()
                fishing.selectRod(h.fishingService.getAvailableRods().single { it.id == "wooden_rod" })
                fishing.selectLure(h.fishingService.getAvailableLures().single { it.id == "basic_lure" })
                h.settle()
                val initialWiring = h.inventoryService.snapshot().getOrDefault("wiring_bundle", 0)
                val initialBoard = h.inventoryService.snapshot().getOrDefault("circuit_board", 0)
                while ((h.inventoryService.snapshot().getOrDefault("wiring_bundle", 0) <= initialWiring ||
                    h.inventoryService.snapshot().getOrDefault("circuit_board", 0) <= initialBoard) && casts++ < 300) {
                    fishing.startFishing(); h.settle()
                    var ticks = 0
                    while (fishing.uiState.value.fishingState == com.example.starborn.feature.fishing.viewmodel.FishingState.WAITING && ticks++ < 100) {
                        testDispatcher.scheduler.advanceTimeBy(50); h.settle()
                    }
                    fishing.onHookButtonPressed(); fishing.beginReeling(); h.settle()
                    ticks = 0
                    while (fishing.uiState.value.fishingState == com.example.starborn.feature.fishing.viewmodel.FishingState.REELING && ticks++ < 500) {
                        val reel = requireNotNull(fishing.uiState.value.reelState)
                        if (reel.phase !in setOf(com.example.starborn.domain.fishing.FishingFightPhase.WARNING, com.example.starborn.domain.fishing.FishingFightPhase.SURGE) && reel.tension < .65f)
                            fishing.onReelPressed() else fishing.onReelReleased()
                        testDispatcher.scheduler.advanceTimeBy(com.example.starborn.domain.fishing.FishingFight.TICK_MS); h.settle()
                    }
                    assertEquals(com.example.starborn.feature.fishing.viewmodel.FishingState.RESULT, fishing.uiState.value.fishingState)
                    assertTrue(requireNotNull(fishing.uiState.value.lastCatchResult).secured)
                    fishing.resetFishing(); h.settle()
                }
            } finally { fishing.close() }
            assertTrue("Public fishing must obtain both components", casts < 300)
            note("Caught upgrade components in $casts casts")
            h.explorationVm.openMenuOverlay(com.example.starborn.feature.exploration.viewmodel.MenuTab.FIELD_KIT); h.settle()
            val bench = com.example.starborn.feature.crafting.CraftingController(h.craftingService, h.inventoryService, h.sessionStore, testScope)
            try {
                bench.autoFill("gear_reinforced_resin_rod"); h.settle()
                assertTrue(bench.uiState.value.bench.canCraftSelection)
                bench.craftFromBench(); h.settle()
                assertTrue(h.inventoryService.hasItem("reinforced_resin_rod"))
                assertFalse(h.inventoryService.hasItem("fiberglass_rod"))
                h.explorationVm.onTinkeringCrafted("reinforced_resin_rod")
            } finally { bench.close() }
            h.explorationVm.closeMenuOverlay(); h.settle()
            note("Crafted Reinforced Resin Rod through Field Kit")
            walk("spire_sewers_landing")
            sail("world_2")
            walk("sector9_stream_falls")
            merchant("davids_provisions").use { shop ->
                var banked = 0
                for (sale in shop.uiState.value.sellInventory.filter { it.canSell && it.id in setOf("raw_glowfish", "chime_minnow", "stellarium_eel") }) {
                    val before = h.sessionStore.state.value.playerCredits
                    val owned = h.inventoryService.snapshot().getValue(sale.id)
                    val quantity = (sale.quantity - if (sale.id == "raw_glowfish") 2 else 0).coerceAtLeast(0)
                    if (quantity == 0) continue
                    shop.sellItem(sale.id, quantity); h.settle()
                    assertEquals(before + sale.price * quantity, h.sessionStore.state.value.playerCredits)
                    assertEquals(owned - quantity, h.inventoryService.snapshot()[sale.id] ?: 0)
                    banked += sale.price * quantity
                }
                assertTrue(banked > 0)
                note("Banked $banked credits by selling caught native fish after return trip")
            }
            walk("sector9_temple_lock_chamber")
            merchant("sentinel_scraps").use { shop ->
                shop.buyItem("fiery_pepper", 2); shop.buyItem("herb", 1); h.settle()
                assertTrue(h.inventoryService.hasItem("fiery_pepper", 2))
                assertTrue(h.inventoryService.hasItem("herb"))
                note("Bought cooking ingredients from Sentinel Scraps")
            }
            walk("sector9_ridge_plateau")
            val stove = h.explorationVm.uiState.value.actions.filterIsInstance<com.example.starborn.domain.model.RestStopAction>().first { it.cookSource != null }
            h.explorationVm.onActionSelected(stove); h.settle()
            assertEquals(true, h.sessionStore.state.value.roomStates["sector9_ridge_plateau"]?.get("cooking_discovered"))
            assertTrue(h.craftingService.cookMeal("snack_pulse_citrus", "nova") is CraftingOutcome.Success)
            assertTrue(h.inventoryService.hasItem("pulse_citrus"))
            assertFalse(h.inventoryService.hasItem("fiery_pepper"))
            note("Discovered the ridge cookfire and cooked Pulse Citrus")
            val saved = h.saveSlot(3)
            assertEquals(saved, h.loadSlot(3))
            assertTrue(h.inventoryService.hasItem("reinforced_resin_rod"))
            assertTrue(h.inventoryService.hasItem("pulse_citrus"))
            note("Save/reload preserved purchases, recipes, rewards and crafted items")
            assertEquals("Public procurement slice must add no assisted actions", assistedSetup, assistance.size)
            assertTrue(h.inventoryService.hasItem("wooden_rod"))
            assertTrue(h.inventoryService.hasItem("basic_lure"))
            File("build/reports/campaign-systems/public-procurement-route.txt").apply { requireNotNull(parentFile).mkdirs(); writeText(log.joinToString("\n") + "\n") }
        } finally { h.close() }
    }

    private enum class WardenPlan { ATTACK, GUARD, VENT, WEDGE, LATE, MISS }

    @Test
    fun wardenTimingAndHealingFromEarnedLaunchSave() {
        useProductionCrewRules = true
        val output = File("build/reports/authored-encounters/warden-timing.csv")
        output.parentFile!!.mkdirs()
        output.bufferedWriter().use { writer ->
            writer.appendLine("route,seed,healing,delayMs,outcome,actions,overrides,atRisk,damage,heal,knockouts,medkits,rations,vent,wedge,bursts,commands,firstBurstDamage,gapHit,interrupts,firstLock,target,firstLockCommands,remainingHp")
            for (completionist in listOf(false, true)) {
                val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope)
                try {
                    LegalCampaignAgent(h, stopAtWarden = true).playWorld1(completionist)
                    val earned = h.saveSlot(10)
                    assertEquals("launch_bay", earned.roomId)
                    val route = if (completionist) "all" else "main"
                    for (seed in 1..30) for (heal in listOf(false, true)) for (ticks in listOf(0, 15, 30, 60)) {
                        assertEquals(earned, h.loadSlot(10))
                        h.settle()
                        writer.appendLine("$route,$seed,$heal,${ticks * 50}," +
                            h.measureWarden(WardenPlan.ATTACK, seed, ticks, heal))
                    }
                    assertTrue(assistance.isEmpty())
                    assertEquals(earned, h.loadSlot(10))
                } finally { h.close() }
            }
        }
    }

    @Test
    fun wardenLockOnComparison() {
        useProductionCrewRules = true
        val checkpoint = world1Checkpoint("w1_mq05")
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = checkpoint)
        try {
            h.settle()
            LegalCampaignAgent(h).reachLaunchBay()
            val earned = h.saveSlot(10)
            assertTrue(earned.purchasedSkillNodes.isEmpty())
            val output = File("build/reports/authored-encounters/warden.csv")
            output.parentFile!!.mkdirs()
            output.writeText("seed,scouted,plan,outcome,actions,overrides,atRisk,damage,heal,knockouts,medkits,rations,vent,wedge,bursts,commands,firstBurstDamage,gapHit,interrupts,firstLock,target,firstLockCommands,remainingHp\n")
            for (seed in listOf(17, 41, 73, 101, 137, 193)) {
                for (scouted in listOf(false, true)) for (plan in WardenPlan.entries) {
                    val intel = "ms_w1_warden_vent_intel"
                    val base = h.loadSlot(10)
                    assertEquals(earned, base)
                    h.sessionStore.restore(base.copy(completedMilestones =
                        if (scouted) base.completedMilestones + intel else base.completedMilestones - intel))
                    h.settle()
                    output.appendText("$seed,$scouted,$plan," + h.measureWarden(plan, seed) + "\n")
                }
            }
            assertTrue(assistance.isEmpty())
            assertEquals(earned, h.loadSlot(10))
        } finally { h.close() }
    }

    @Test
    fun authoredWardenContinuesTheEarnedLaunchCheckpointThroughWorldTwoAndReload() {
        useProductionCrewRules = true
        val checkpoint = world1Checkpoint("w1_mq05")
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = checkpoint)
        try {
            h.settle()
            val arrival = h.saveSlot(8)
            assertEquals(arrival, h.loadSlot(8))
            LegalCampaignAgent(h).finishWorld1Launch(checkWardenPressure = true)
            assertEquals("sector9_crash_site", h.sessionStore.state.value.roomId)
            assertTrue("w1_mq05" in h.sessionStore.state.value.completedQuests)
            assertTrue("w2_mq01" in h.sessionStore.state.value.activeQuests)
            assertTrue("ms_w1_warden_defeated" in h.sessionStore.state.value.completedMilestones)
            assertEquals(1, h.inventoryService.snapshot()["warden_keycard"])
            assertTrue("The launch slice must use real public encounters", assistance.isEmpty())
            assertEquals(1, publicCombats.count { it.contains("enemies=[the_iron_warden]") })
            val saved = h.saveSlot(9)
            assertEquals(saved, h.loadSlot(9))
            File("build/reports/authored-encounters/earned-launch-route.txt").apply {
                requireNotNull(parentFile).mkdirs()
                writeText(publicCombats.joinToString("\n") + "\nWorld 2 arrival and slot 9 reload verified.\n")
            }
        } finally { h.close() }
    }

    @Test
    fun authoredWorld2CompletionistRouteFromEarnedLaunchReachesWorld3AndReloads() {
        useProductionCrewRules = true
        val checkpoint = world1Checkpoint("w1_mq05")
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = checkpoint)
        try {
            h.settle()
            val agent = LegalCampaignAgent(h)
            agent.finishWorld1Launch()
            agent.playWorld2(completionist = true, defeatOptionalPairs = true, defeatAllEncounters = true)
            val saved = h.saveSlot(9)
            assertEquals("spire_sewers_landing", saved.roomId)
            assertTrue(saved.completedQuests.containsAll((1..5).map { "w2_mq%02d".format(it) } +
                (1..5).map { "w2_sq%02d".format(it) }))
            assertTrue(saved.partyMembers.containsAll(listOf("nova", "zeke", "orion", "gh0st")))
            assertTrue("nova_link" in saved.unlockedSkills)
            assertTrue("w3_mq11" in saved.activeQuests)
            assertTrue(saved.pendingBattleJson.isBlank())
            assertTrue("Earned route requires no assistance: $assistance", assistance.isEmpty())
            assertEquals(saved, h.loadSlot(9))
            File("build/reports/world2-authored/earned-completionist-route.txt").apply {
                parentFile!!.mkdirs(); writeText(publicCombats.joinToString("\n") +
                    "\nAll ten World 2 quests complete; World 3 arrival and slot 9 reload verified.\nAssistance: $assistance\n")
            }
        } finally { h.close() }
    }

    @Test
    fun authoredWorld2MainRouteFromEarnedLaunchReachesWorld3WithoutOptionalFights() {
        useProductionCrewRules = true
        val checkpoint = world1Checkpoint("w1_mq05")
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = checkpoint)
        try {
            h.settle()
            val agent = LegalCampaignAgent(h)
            agent.finishWorld1Launch()
            agent.playWorld2()
            val saved = h.saveSlot(8)
            assertEquals("spire_sewers_landing", saved.roomId)
            assertTrue(saved.completedQuests.containsAll((1..5).map { "w2_mq%02d".format(it) }))
            assertTrue("w3_mq11" in saved.activeQuests)
            assertTrue(assistance.isEmpty())
            assertEquals(saved, h.loadSlot(8))
            File("build/reports/world2-authored/earned-main-route.txt").apply {
                parentFile!!.mkdirs();writeText(publicCombats.joinToString("\n") +
                    "\nAll five main quests complete; World 3 arrival and slot 8 reload verified.\nAssistance: $assistance\n")
            }
        } finally { h.close() }
    }

    @Test
    fun playerSlot10ProgressesThroughTheSourceRescuesToMineMemoriesInSlot21() = runBlocking {
        val inputPath = System.getenv("STARBORN_PLAYER_SAVE_DIR")
        org.junit.Assume.assumeTrue("Explicit player-save input required", inputPath != null)
        val input = File(requireNotNull(inputPath))
        val output = File(requireNotNull(System.getenv("STARBORN_PLAYER_SAVE_OUTPUT"))).apply { mkdirs() }
        val sourceFile = File(input, "game_session_slot10.pb")
        val originalBytes = sourceFile.readBytes()
        val arrival = requireNotNull(GameSessionPersistence(input).readSlot(10))
        assertEquals("world_6", arrival.worldId)
        assertEquals("source_campfire", arrival.roomId)
        useProductionCrewRules = true
        playerCheckpointCombatAssist = true
        val h = ProductionCampaignHarness(saveDir, testDispatcher, testScope, initialState = arrival)
        try {
            val agent = LegalCampaignAgent(h)
            fun dismiss() {
                repeat(12) {
                    h.explorationVm.dismissNarration()
                    h.explorationVm.dismissPrompt()
                    h.explorationVm.dismissEventAnnouncement()
                    h.settle()
                }
            }
            fun room(id: String) { dismiss(); agent.navigateLegalPath(id) }
            fun use(name: String) {
                dismiss()
                val action = h.explorationVm.uiState.value.actions.firstOrNull { it.name.equals(name, true) }
                    ?: error("Missing visible '$name' at ${h.sessionStore.state.value.roomId}")
                h.explorationVm.onActionSelected(action)
                h.settle()
                dismiss()
            }
            fun inspect(id: String, vararg names: String) { room(id); names.forEach(::use) }
            fun recover() { room("source_campfire"); h.restAtVisibleStop(); dismiss() }
            recover()
            room("source_zeke_review_loop"); h.playPublicEncounter("manager_projection")
            inspect("source_zeke_nightmare_node_scale_01", "badge labyrinth", "plastic smile", "corporate termination notice")
            inspect("source_zeke_nightmare_node_scale_02", "quota altar", "red stapler")
            inspect("source_zeke_nightmare_node_scale_03", "resignation window", "open sky", "freedom filing case")
            recover()
            room("source_gh0st_kill_suite"); h.playPublicEncounter("endless_war_echo")
            inspect("source_gh0st_nightmare_node_scale_01", "order well", "command static", "phantom dogtags")
            inspect("source_gh0st_nightmare_node_scale_02", "rifle forest", "cold barrels")
            inspect("source_gh0st_nightmare_node_scale_03", "sister signal", "soft waveform", "sister memory core")
            recover()
            inspect("source_orion_nightmare", "black ocean", "Aethel note")
            room("source_orion_tide_well"); h.playPublicEncounter("silent_shore_wraith")
            inspect("source_orion_chorus", "crooked tool marks")
            inspect("source_orion_nightmare_node_scale_01", "black tide", "salt stars", "salt-crusted chronometer")
            inspect("source_orion_nightmare_node_scale_02", "empty observatory", "silent lens")
            inspect("source_orion_nightmare_node_scale_03", "Chorus door", "tidal current", "tide glass shell")
            inspect("source_campfire_node_scale_01", "blue ash", "open ring")
            inspect("source_campfire_node_scale_02", "dark paths", "personal fears")
            inspect("source_campfire_node_scale_03", "unshared blanket", "empty corner")
            inspect("source_campfire_node_scale_04", "key ember", "single voice")
            inspect("source_campfire_node_scale_final", "tide marks", "blue ash", "hearth memory chest")
            recover()
            agent.performAction("w6_mq26_reassemble")
            agent.finishDialogue("correct")
            dismiss()
            val checkpoint = h.saveSlot(21)
            assertEquals("source_echo_mines", checkpoint.roomId)
            assertTrue("w6_mq26" in checkpoint.completedQuests)
            assertTrue("w6_mq27" in checkpoint.activeQuests)
            assertTrue("w6_sq26" in checkpoint.activeQuests)
            assertFalse("talk_to_jed" in checkpoint.questTasksCompleted["w6_sq26"].orEmpty())
            assertTrue("enter_mines" in checkpoint.questTasksCompleted["w6_mq27"].orEmpty())
            assertEquals("Only the three requested rescue battles use temporary assistance", 3, assistance.size)
            assertFalse(com.example.starborn.domain.combat.CombatPlaytestBridge.isOpMode)
            GameSessionPersistence(output).writeSlot(21, checkpoint)
            assertEquals(checkpoint, GameSessionPersistence(output).readSlot(21))
            org.junit.Assert.assertArrayEquals("Slot 10 source must remain unchanged", originalBytes, sourceFile.readBytes())
            File(output, "slot21-route.txt").writeText("Source: emulator slot 10. Completed World 6 guide steps 1–55 using visible actions, NSEW walking and user-approved temporary combat assistance (seed 17; normal encounter rewards), with Campfire rests between rescues. Four branch caches collected. Stopped at step 56, Echo of the Mines; Jed's lesson and remaining section 5 untouched. No AP purchases or artificial resources added.\n" +
                "XP ${arrival.playerXp} -> ${checkpoint.playerXp}; AP ${arrival.playerAp} -> ${checkpoint.playerAp}; room=${checkpoint.roomId}\n" + publicCombats.joinToString("\n"))
        } finally { h.close() }
    }

    private inner class LegalCampaignAgent(
        private var harness: ProductionCampaignHarness,
        private val exportStoryReview: Boolean = false,
        private val stopAtWarden: Boolean = false
    ) {

        fun attach(newHarness: ProductionCampaignHarness) {
            this.harness = newHarness
        }

        var measuring = false
        var walks = 0
        var actions = 0
        var crossings = 0
        val walkedRooms = mutableSetOf<String>()

        fun travelDirection(direction: String) {
            if (measuring) {
                val ui = harness.explorationVm.uiState.value
                val cell = requireNotNull(ui.minimap).cells.single { it.isCurrent }
                val dest = cell.connections.getValue(direction)
                check(direction in cell.pathHints) { "Missing $direction from ${cell.roomId}" }
                if (cell.roomId.startsWith("sector9_") && harness.hubNodes.none { cell.roomId in it.rooms && dest in it.rooms }) {
                    check(cell.nodeExits.any { it.direction == direction && !it.blocked }) { "Missing node exit ${cell.roomId} $direction" }
                    crossings++
                }
                walkedRooms.add(cell.roomId)
                walkedRooms.add(dest)
                walks++
            }
            val beforeRoom = harness.explorationVm.uiState.value.currentRoom?.id
            if (beforeRoom?.let { it.startsWith("spire_") || it.startsWith("foundry_") || it.startsWith("orbital_") || it.startsWith("deep_") || it.startsWith("source_") } == true) {
                assertTrue("Earned World 3–6 walking routes must use NSEW movement", direction in setOf("north", "south", "east", "west"))
            }
            harness.explorationVm.travel(direction)
            harness.settle()
            if (harness.sessionStore.state.value.roomStates["admin_elevator"]
                    ?.get("mine_map_reveal_pending") == true &&
                "deep_mine" !in harness.sessionStore.state.value.visitedNodes) {
                harness.hubVm.finishNodeReveal("deep_mine")
                harness.hubVm.enterNode("deep_mine") { }
                harness.settle()
            }
            val afterRoom = harness.explorationVm.uiState.value.currentRoom?.id
            check(afterRoom != null && afterRoom != beforeRoom) {
                "travel($direction) failed from room '$beforeRoom': blocked or no connection. status=${harness.explorationVm.uiState.value.statusMessage}; prompt=${harness.explorationVm.uiState.value.blockedPrompt}; session=${harness.sessionStore.state.value.roomId}; hub=${harness.sessionStore.state.value.hubId}; pending=${harness.sessionStore.state.value.roomStates["admin_elevator"]}; visited=${harness.sessionStore.state.value.visitedNodes}"
            }
        }

        private fun useNamedVerticalRoute(direction: String, expectedRoom: String) {
            val action = harness.explorationVm.uiState.value.actions.filterIsInstance<com.example.starborn.domain.model.TravelAction>()
                .single { it.direction == direction }
            harness.explorationVm.onActionSelected(action); harness.settle()
            assertEquals("Named travel must reach its stated landing", expectedRoom, harness.sessionStore.state.value.roomId)
        }

        fun navigateLegalPath(targetRoomId: String) {
            var currentRoomId = harness.explorationVm.uiState.value.currentRoom?.id
                ?: harness.sessionStore.state.value.roomId
                ?: error("No current room")
            if (currentRoomId == targetRoomId) return

            val path = harness.findBfsPath(currentRoomId, targetRoomId)
            if (path != null) {
                for ((dir, expectedRoom) in path) {
                    travelDirection(dir)
                    val arrived = harness.sessionStore.state.value.roomId
                    if (arrived == targetRoomId) return
                    if (arrived != expectedRoom) {
                        navigateLegalPath(targetRoomId)
                        return
                    }
                }
                assertEquals("Public navigation must reach its target", targetRoomId, harness.sessionStore.state.value.roomId)
                return
            }

            // If no intra-connection path, check if we need to return to Hub and enter target node
            val targetNode = harness.hubNodes.firstOrNull { targetRoomId in it.rooms }
            if (targetNode != null) {
                val currentNode = harness.hubNodes.firstOrNull { currentRoomId in it.rooms }
                if (currentNode != null && !harness.explorationVm.uiState.value.canReturnToHub) {
                    val pathToReturn = harness.findBfsPath(currentRoomId, currentNode.entryRoom)
                    if (pathToReturn != null) {
                        for ((dir, _) in pathToReturn) {
                            travelDirection(dir)
                        }
                    }
                }
                if (harness.explorationVm.uiState.value.canReturnToHub) {
                    harness.explorationVm.requestReturnToHub()
                    harness.settle()
                    harness.hubVm.enterNode(targetNode.id) { }
                    harness.settle()
                    currentRoomId = harness.explorationVm.uiState.value.currentRoom?.id
                        ?: harness.sessionStore.state.value.roomId
                        ?: error("Failed to enter node ${targetNode.id}")
                    if (currentRoomId == targetRoomId) return
                    val pathInNode = harness.findBfsPath(currentRoomId, targetRoomId)
                    if (pathInNode != null) {
                        for ((dir, _) in pathInNode) {
                            travelDirection(dir)
                        }
                        return
                    }
                }
            }

            error("No public route from $currentRoomId to $targetRoomId")
        }

        // A controller action can still exist after a description variant loses its link.
        // Check the same resolved text, visibility and offsets used by the room panel.
        private fun assertRoomLink(action: RoomAction, locked: Boolean = false) {
            val ui = harness.explorationVm.uiState.value
            val room = requireNotNull(ui.currentRoom)
            val description = resolveRoomDescription(
                room, ui.roomState, ui.completedMilestones, resolveRoomDarkness(ui), ui.completedEvents
            )
            val plan = buildInlineActionPlan(
                description, ui.actions.filterNot { it is TravelAction }, ui.actionHints, room, ui.roomState
            )
            val link = plan?.segments?.firstOrNull { (it.target as? InlineActionTarget.Room)?.action == action }
            check(plan != null && link != null && link.locked == locked &&
                plan.description.substring(link.start, link.end).isNotBlank()) {
                "Missing or locked room link for ${action.name} in ${room.id}: $description"
            }
        }

        fun performAction(actionId: String, expectLocked: Boolean = false) {
            val matchingAction = harness.explorationVm.uiState.value.actions.firstOrNull { action ->
                action.actionKey().contains(actionId, ignoreCase = true) ||
                    (action is com.example.starborn.domain.model.GenericAction && action.actionEvent == actionId) ||
                    (action is com.example.starborn.domain.model.ToggleAction &&
                        (action.actionEventOn == actionId || action.actionEventOff == actionId))
            }
            if (matchingAction != null) {
                if (measuring) actions++
                if (harness.sessionStore.state.value.worldId == "world_1" ||
                    (measuring && harness.sessionStore.state.value.roomId?.startsWith("sector9_") == true)) assertRoomLink(matchingAction, expectLocked)
                harness.explorationVm.onActionSelected(matchingAction)
                if (matchingAction is com.example.starborn.domain.model.GenericAction &&
                    (matchingAction.travelLabel != null ||
                        matchingAction.actionEvent in setOf("w2_mq05_return_to_pod", "w2_mq05_return_to_hangar")) &&
                    harness.explorationVm.uiState.value.roomObjectOffer != null) {
                    harness.explorationVm.confirmRoomObject()
                }
            } else {
                error("No visible action $actionId in ${harness.sessionStore.state.value.roomId}")
            }
            harness.settle()
            while (harness.cinematicCoordinator.state.value != null) {
                harness.explorationVm.skipCinematic()
                harness.settle()
            }
            harness.settle()
        }

        fun finishDialogue(choiceId: String) {
            var steps = 0
            while (harness.explorationVm.uiState.value.activeDialogue != null ||
                harness.cinematicCoordinator.state.value != null) {
                check(++steps <= 40) { "Puzzle dialogue stalled" }
                if (harness.cinematicCoordinator.state.value != null) {
                    harness.explorationVm.skipCinematic()
                    harness.settle()
                    continue
                }
                val choices = harness.explorationVm.uiState.value.dialogueChoices
                if (choices.isEmpty()) harness.explorationVm.advanceDialogue()
                else harness.explorationVm.onDialogueChoiceSelected(
                    (choices.firstOrNull { it.id == choiceId } ?: choices.first()).id
                )
                harness.settle()
            }
        }

        private fun finishDialogueWithDeferredTask(questId: String, taskId: String, response: String? = null) {
            var steps = 0
            assertNotNull(harness.explorationVm.uiState.value.activeDialogue)
            while (harness.explorationVm.uiState.value.activeDialogue != null) {
                check(++steps <= 30) { "Narrative dialogue stalled" }
                assertFalse("$questId/$taskId must wait for the final response",
                    taskId in harness.sessionStore.state.value.questTasksCompleted[questId].orEmpty())
                val choices = harness.explorationVm.uiState.value.dialogueChoices
                if (choices.isEmpty()) harness.explorationVm.advanceDialogue()
                else harness.explorationVm.onDialogueChoiceSelected(choices.single { it.id == response }.id)
                harness.settle()
            }
            assertTrue("$questId/$taskId must credit after the conversation",
                taskId in harness.sessionStore.state.value.questTasksCompleted[questId].orEmpty())
        }

        fun talkToNpc(npcName: String, choiceId: String? = null) {
            harness.explorationVm.onNpcInteraction(npcName)
            harness.settle()
            var steps = 0
            while (harness.explorationVm.uiState.value.activeDialogue != null) {
                check(++steps <= 100) { "Dialogue stalled with $npcName" }
                val choices = harness.explorationVm.uiState.value.dialogueChoices
                if (choices.isNotEmpty()) {
                    val choiceToPick = if (choiceId != null) {
                        choices.firstOrNull { it.id == choiceId } ?: choices.first()
                    } else {
                        choices.first()
                    }
                    harness.explorationVm.onDialogueChoiceSelected(choiceToPick.id)
                } else {
                    harness.explorationVm.advanceDialogue()
                }
                harness.settle()
            }
        }

        fun craftItem(recipeId: String, resultItemId: String) {
            harness.explorationVm.openMenuOverlay(com.example.starborn.feature.exploration.viewmodel.MenuTab.FIELD_KIT)
            harness.settle()
            val bench = com.example.starborn.feature.crafting.CraftingController(
                harness.craftingService, harness.inventoryService, harness.sessionStore, testScope)
            try {
                bench.autoFill(recipeId)
                harness.settle()
                assertTrue("Bench selection for $recipeId must be craftable", bench.uiState.value.bench.canCraftSelection)
                bench.craftFromBench()
                harness.settle()
                assertTrue("Crafting $recipeId must produce $resultItemId", harness.inventoryService.hasItem(resultItemId))
            } finally { bench.close() }
            harness.explorationVm.onTinkeringCrafted(resultItemId)
            harness.explorationVm.onTinkeringClosed()
            harness.explorationVm.closeMenuOverlay()
            harness.settle()
        }

        private fun captureWorld1Checkpoint(id: String) {
            if (!exportWorld1Checkpoints) return
            val snapshot = harness.saveSlot(8)
            check(snapshot.pendingBattleJson.isBlank() && snapshot.battleCheckpoint == null)
            val directory = File("build/reports/world1-checkpoints").apply { mkdirs() }
            val sourceDigests = assets.listFiles().orEmpty().filter { it.extension == "json" }.sortedBy { it.name }.associate {
                it.name to java.security.MessageDigest.getInstance("SHA-256").digest(it.readBytes()).joinToString("") { byte -> "%02x".format(byte) }
            }
            File(directory, "sources.json").writeText(moshi.adapter(Map::class.java).indent("  ").toJson(sourceDigests))
            File(directory, "world1_$id.json").writeText(moshi.adapter(GameSessionState::class.java).indent("  ").toJson(snapshot))
        }

        private fun currentRoomProse(): String? {
            val ui = harness.explorationVm.uiState.value
            val state = harness.sessionStore.state.value
            return com.example.starborn.feature.exploration.presentation.resolveRoomDescription(
                ui.currentRoom, ui.roomState, state.completedMilestones, false, state.completedEvents)
        }

        fun playWorld1(completionist: Boolean = false) {
            playOpening()
            captureWorld1Checkpoint("w1_mq02")
            if (completionist) {
                navigateLegalPath("workshop_back")
                travelDirection("east")
                assertEquals("trade_entrance", harness.sessionStore.state.value.roomId)
                travelDirection("west")
                assertEquals("workshop_back", harness.sessionStore.state.value.roomId)
                travelDirection("east")
                navigateLegalPath("trade_scrapper")
                captureWorld1Checkpoint("w1_sq01")
                talkToNpc("Scrapper")
                navigateLegalPath("trade_stash")
                performAction("w1_sq01_open_rebel_cache")
                navigateLegalPath("trade_scrapper")
                talkToNpc("Scrapper")
                assertTrue("w1_sq01" in harness.sessionStore.state.value.completedQuests)
                navigateLegalPath("trade_maint")
                travelDirection("west")
                assertEquals("pit_showers", harness.sessionStore.state.value.roomId)
                navigateLegalPath("pit_mess")
                assertTrue("return grille" in requireNotNull(currentRoomProse()))
                travelDirection("north")
                assertEquals("medbay_hall", harness.sessionStore.state.value.roomId)
                navigateLegalPath("medbay_exam1")
                captureWorld1Checkpoint("w1_sq02")
                talkToNpc("Doc")
                navigateLegalPath("medbay_vents")
                harness.playPublicEncounter("siren_skimmer")
                performAction("w1_sq02_patch_vent")
                performAction("w1_sq02_reroute_airflow")
                performAction("w1_sq02_clear_toxic_blockage")
                navigateLegalPath("medbay_exam1")
                talkToNpc("Doc")
                assertTrue("w1_sq02" in harness.sessionStore.state.value.completedQuests)
                navigateLegalPath("pit_mess")
                assertTrue("open return grille" in requireNotNull(currentRoomProse()))
                navigateLegalPath("workshop_yard")
                assertTrue("Scrapper" in requireNotNull(currentRoomProse()))
            } else {
                assertFalse("med_bay" in harness.sessionStore.state.value.visitedNodes)
                assertFalse("trade_row" in harness.sessionStore.state.value.visitedNodes)
            }

            // Navigate to Checkpoint Queue
            navigateLegalPath("checkpoint_queue")
            talkToNpc("Guard Hank")

            navigateLegalPath("checkpoint_booth")
            talkToNpc("Zeke", choiceId = "zeke_w1_mq02_choose_grid_instability")
            assertTrue("w1_mq02 completed", harness.sessionStore.state.value.completedQuests.contains("w1_mq02"))
            assertTrue("w1_mq03 active", harness.sessionStore.state.value.activeQuests.contains("w1_mq03"))
            assertTrue("Mine access badge acquired", (harness.sessionStore.state.value.inventory["mine_access_badge"] ?: 0) >= 1)

            captureWorld1Checkpoint("w1_mq03")
            playWorld1AfterCheckpoint(completionist)
        }

        fun playOpening(
            inspectLoader: Boolean = true,
            collectSnack: Boolean = false,
            fieldRepair: Boolean = false,
            stepOut: Boolean = false,
            checkpoints: Boolean = false
        ) {
            fun checkpoint(slot: Int) {
                if (!checkpoints) return
                val saved = harness.saveSlot(slot)
                assertEquals(saved, harness.loadSlot(slot))
                assertEquals(saved.inventory, harness.inventoryService.snapshot())
                assertEquals(saved.questTasksCompleted, harness.sessionStore.state.value.questTasksCompleted)
            }
            assertEquals("pit_nova_bunk", harness.sessionStore.state.value.roomId)
            assertTrue(harness.sessionStore.state.value.activeQuests.contains("w1_mq01"))

            // Wake up and isolate safety fault to unlock bunk exit
            performAction("w1_mq01_turn_on_bunk_light")
            performAction("w1_mq01_inspect_safety_fault")

            if (collectSnack) {
                navigateLegalPath("pit_L2_corridor")
                assertFalse("starbar_crunch" in harness.explorationVm.uiState.value.groundItems)
                navigateLegalPath("pit_kitchen")
                performAction("shift ration tin")
                assertEquals(1, harness.inventoryService.snapshot()["starbar_crunch"])
                harness.explorationVm.equipInventoryItem("snack", "starbar_crunch", "nova")
                harness.settle()
                harness.explorationVm.dismissNarration()
                harness.settle()
            }

            // Navigate legal path to Jed's bunk
            navigateLegalPath("pit_jed_bunk")
            talkToNpc("Jed")
            assertTrue("Starter weapon comes from Jed dialogue", harness.inventoryService.hasItem("mining_pistol"))
            harness.explorationVm.equipWeapon("nova", "mining_pistol")
            harness.explorationVm.equipArmor("nova", "nova_flux_liner")
            harness.settle()
            assertEquals("mining_pistol", harness.sessionStore.state.value.equippedWeapons["nova"])
            assertEquals("nova_flux_liner", harness.sessionStore.state.value.equippedArmors["nova"])
            assertTrue("Cryo-Inductor must persist after Jed's handoff: inventory=${harness.inventoryService.snapshot()}, session=${harness.sessionStore.state.value.inventory}",
                (harness.sessionStore.state.value.inventory["cryo_inductor"] ?: 0) >= 1)

            checkpoint(1)
            // Navigate to workshop yard and encounter faulted loader
            navigateLegalPath("workshop_yard")
            assertFalse("Mira must not appear while the faulted loader is active",
                "mechanic_mira" in harness.explorationVm.uiState.value.npcs)
            if (inspectLoader) performAction("w1_mq01_inspect_loader_relay")
            harness.playPublicEncounter("faulted_loader")
            assertTrue("Mira becomes available after the loader is cleared",
                "mechanic_mira" in harness.explorationVm.uiState.value.npcs)

            if (exportNarrativeReview) harness.exportNarrativeReviewSave(1)
            checkpoint(2)
            val originalScrap = harness.inventoryService.snapshot().getValue("scrap_metal")
            if (stepOut) {
                navigateLegalPath("workshop_floor")
                finishDialogue("correct")
                navigateLegalPath("workshop_yard")
            }
            if (fieldRepair) {
                craftItem("repair_cryo_inductor", "functional_cryo_inductor")
                assertNull("Jed should wait until Nova reaches the bench", harness.explorationVm.uiState.value.activeDialogue)
                assertFalse("patch_flux_liner" in harness.sessionStore.state.value.questTasksCompleted["w1_mq01"].orEmpty())
                checkpoint(3)
            }
            navigateLegalPath("workshop_floor")
            finishDialogue("correct")
            if (!fieldRepair) {
                craftItem("repair_cryo_inductor", "functional_cryo_inductor")
                finishDialogue("correct")
            }
            checkpoint(4)
            assertEquals(1, harness.inventoryService.snapshot()["functional_cryo_inductor"])
            assertEquals(originalScrap - 1, harness.inventoryService.snapshot().getOrDefault("scrap_metal", 0))
            assertTrue("patch_flux_liner" in harness.sessionStore.state.value.questTasksCompleted["w1_mq01"].orEmpty())
            performAction("w1_mq01_cutter_surge")
            if (fieldRepair) {
                finishDialogue("factory_sweep")
                checkpoint(5)
                assertTrue("ms_w1_factory_sweep_seen" in harness.sessionStore.state.value.completedMilestones)
                assertFalse("ms_w1_mq01_cutter_under_load" in harness.sessionStore.state.value.completedMilestones)
                performAction("w1_mq01_cutter_surge")
            }
            finishDialogue("push_past_limit")
            checkpoint(6)
            assertTrue("ms_w1_mq01_cutter_under_load" in harness.sessionStore.state.value.completedMilestones)
            assertEquals(fieldRepair, "ms_w1_factory_sweep_seen" in harness.sessionStore.state.value.completedMilestones)
            assertTrue("w1_mq01_confirm_governor" in harness.sessionStore.state.value.completedEvents)
            assertTrue("w1_mq01_cutter_surge" in harness.sessionStore.state.value.completedEvents)
            performAction("w1_mq01_cut_test_power")
            assertTrue("w1_mq01 completed. Tasks: ${harness.sessionStore.state.value.questTasksCompleted["w1_mq01"]}. Dialogue: ${harness.explorationVm.uiState.value.activeDialogue?.line?.id}", harness.sessionStore.state.value.completedQuests.contains("w1_mq01"))
            assertTrue("w1_mq02 active", harness.sessionStore.state.value.activeQuests.contains("w1_mq02"))
            finishDialogue("correct")

        }

        private fun playWorld1AfterCheckpoint(completionist: Boolean = false) {
            // Navigate through checkpoint gate to Admin Lobby
            navigateLegalPath("admin_lobby")
            captureWorld1Checkpoint("w1_sq03")
            talkToNpc("Foreman Boggs")
            assertTrue("Drill must grant Hydraulic Kick before Security Post",
                "nova_hydraulic_kick" in harness.sessionStore.state.value.unlockedSkills)
            if (completionist) {
                navigateLegalPath("server_hub")
                captureWorld1Checkpoint("w1_sq04")
                val boards = harness.inventoryService.snapshot().getOrDefault("circuit_board", 0)
                val xp = harness.sessionStore.state.value.playerXp
                performAction("start_hack_sq04")
                performAction("w1_sq04_thaw_console")
                performAction("w1_sq04_read_ports")
                performAction("start_hack_sq04")
                finishDialogue("board")
                assertTrue("w1_sq04" in harness.sessionStore.state.value.completedQuests)
                assertEquals(boards + 1, harness.inventoryService.snapshot()["circuit_board"])
                assertEquals(xp + 110, harness.sessionStore.state.value.playerXp)
            }
            navigateLegalPath("admin_window")
            finishDialogue("correct")
            assertEquals(listOf("nova", "zeke"), harness.sessionStore.state.value.partyMembers)
            navigateLegalPath("admin_security")
            harness.playPublicEncounter("acoustic_bulwark")

            // Navigate into deep mine and restore auxiliary power at Cavern Junction
            navigateLegalPath("mine_landing")
            navigateLegalPath("mine_alpha")
            harness.playPublicEncounter("echo_borer")
            navigateLegalPath("mine_junction")
            performAction("evt_mine_power_on")
            if (completionist) {
                navigateLegalPath("mine_shunt")
                captureWorld1Checkpoint("w1_sq05")
                performAction("read_datapad_sq05")
                finishDialogue("correct")
                assertTrue("w1_sq05" in harness.sessionStore.state.value.completedQuests)
                navigateLegalPath("mine_junction")
                captureWorld1Checkpoint("w1_minecart_puzzle")
                performAction("w1_cart_track_diverted")
                performAction("w1_cart_release")
                navigateLegalPath("mine_sealed_munitions_vault")
                performAction("w1_vault_warden_intel")
                harness.explorationVm.collectAllGroundItems()
                harness.settle()
            }

            // Traverse powered mine rooms to Echo Gap and claim Relic
            navigateLegalPath("echo_gap")
            navigateLegalPath("echo_heart")
            val tuningAction = harness.explorationVm.uiState.value.actions.single {
                it is com.example.starborn.domain.model.TuningPuzzleAction && it.puzzleId == "w1_echo_counter_tune"
            }
            assertRoomLink(tuningAction)
            harness.explorationVm.onActionSelected(tuningAction)
            harness.settle()
            val puzzle = requireNotNull(harness.explorationVm.uiState.value.tuningPuzzle)
            puzzle.sliders.forEach { harness.explorationVm.updateTuningSlider(it.id, it.target) }
            val beforeEnding = harness.sessionStore.state.value
            harness.explorationVm.submitTuningPuzzle()
            harness.settle()
            if (completionist) {
                assertNotNull("Final note must be pending before credits", harness.cinematicCoordinator.state.value)
                assertEquals("Ending XP waits for completion", beforeEnding.playerXp, harness.sessionStore.state.value.playerXp)
                harness.saveSlot(8); harness.loadSlot(8)
                assertNotNull("Pending finale survives reload", harness.cinematicCoordinator.state.value)
            }
            while (harness.cinematicCoordinator.state.value != null) {
                harness.explorationVm.skipCinematic()
                harness.settle()
            }
            assertTrue("w1_mq03 completed", harness.sessionStore.state.value.completedQuests.contains("w1_mq03"))
            assertTrue("w1_mq04 active", harness.sessionStore.state.value.activeQuests.contains("w1_mq04"))

            captureWorld1Checkpoint("w1_mq04")
            // Escape lockdown to launch lift
            navigateLegalPath("launch_lift")
            finishDialogue("correct")
            harness.restAtVisibleStop()
            harness.playPublicEncounter("acoustic_bulwark")
            assertTrue("The north exit should still be marked locked", "north" in harness.explorationVm.uiState.value.blockedDirections)
            harness.explorationVm.travel("north")
            harness.settle()
            assertEquals("launch_lift", harness.sessionStore.state.value.roomId)
            assertTrue(harness.explorationVm.uiState.value.blockedPrompt?.message.orEmpty().contains("Talk to Jed"))
            harness.explorationVm.dismissBlockedPrompt()
            if (exportNarrativeReview) harness.exportNarrativeReviewSave(2)
            talkToNpc("Jed")
            val separation = requireNotNull(harness.cinematicCoordinator.state.value)
            assertEquals("scene_w1_lift_separation", separation.scene.id)
            assertFalse("The next objective waits for Nova to answer Zeke",
                "w1_mq05" in harness.sessionStore.state.value.activeQuests)
            assertTrue("north" in harness.explorationVm.uiState.value.blockedDirections)
            repeat(separation.scene.steps.size) {
                harness.explorationVm.advanceCinematic()
                harness.settle()
            }
            assertTrue("w1_mq04 completed", harness.sessionStore.state.value.completedQuests.contains("w1_mq04"))
            assertTrue("w1_mq05 active", harness.sessionStore.state.value.activeQuests.contains("w1_mq05"))
            assertEquals(listOf("nova", "zeke"), harness.sessionStore.state.value.partyMembers)
            assertFalse("north" in harness.explorationVm.uiState.value.blockedDirections)

            captureWorld1Checkpoint("w1_mq05")
            if (stopAtWarden) reachLaunchBay() else finishWorld1Launch(talkToWarden = completionist)
        }

        fun reachLaunchBay(wardenAlreadyDefeated: Boolean = false) {
            harness.restAtVisibleStop()
            navigateLegalPath("launch_checkpoint")
            harness.explorationVm.collectAllGroundItems()
            harness.settle()
            if (!wardenAlreadyDefeated) harness.playPublicEncounter("dominion_dampener")
            navigateLegalPath("launch_bay")
        }

        fun finishWorld1Launch(wardenAlreadyDefeated: Boolean = false, checkWardenPressure: Boolean = false, talkToWarden: Boolean = false) {
            if (harness.sessionStore.state.value.roomId != "launch_bay") reachLaunchBay(wardenAlreadyDefeated)
            if (!wardenAlreadyDefeated) {
                if (compareEarnedGear) harness.compareBossGear("the_iron_warden")
                if (checkWardenPressure) harness.checkWardenPressure()
                if (talkToWarden) {
                    talkToNpc("The Warden")
                    assertTrue("Finishing the conversation should start combat", harness.sessionStore.state.value.pendingBattleJson.isNotBlank())
                }
                harness.playPublicEncounter("the_iron_warden", pending = talkToWarden)
            }
            assertTrue("A real Warden victory must be credited even if it preceded Jed's handoff",
                "ms_w1_warden_defeated" in harness.sessionStore.state.value.completedMilestones)
            talkToNpc("Zeke")
            navigateLegalPath("launch_pod")
            assertFalse("The rail is a launch sequence, not a walkable pre-launch exit",
                "north" in harness.explorationVm.uiState.value.availableConnections)
            harness.explorationVm.travel("north")
            harness.settle()
            assertEquals("launch_pod", harness.sessionStore.state.value.roomId)
            talkToNpc("Zeke")
            performAction("use_nav_console")

            assertEquals("sector9_crash_site", harness.sessionStore.state.value.roomId)
            assertTrue("w1_mq05 completed", harness.sessionStore.state.value.completedQuests.contains("w1_mq05"))
            assertTrue("w2_mq01 active", harness.sessionStore.state.value.activeQuests.contains("w2_mq01"))
        }

        fun playWorld2(completionist: Boolean = false, defeatOptionalPairs: Boolean = false, pairSeed: Int = 17, defeatAllEncounters: Boolean = false, observe: ((String) -> Unit)? = null) {
            assertTrue(harness.sessionStore.state.value.activeQuests.contains("w2_mq01"))
            talkToNpc("Zeke")
            performAction("w2_mq01_examine_pod")
            navigateLegalPath("sector9_pod_interior")
            performAction("w2_mq01_stabilize_zeke")
            if (measuring && completionist) {
                val console = harness.explorationVm.uiState.value.actions.single { it.name == "waterlogged survival console" }
                assertRoomLink(console)
                harness.explorationVm.onActionSelected(console)
                harness.settle()
                assertEquals(1, harness.sessionStore.state.value.inventory["sector9_optic_board"])
                craftItem("repair_canopy_hopper_cabinet", "canopy_hopper_cabinet_core")
                val state = harness.sessionStore.state.value
                assertTrue(state.arcadeProgress.getValue("canopy_hopper").installed)
                assertFalse(harness.inventoryService.hasItem("sector9_optic_board"))
                assertFalse(harness.inventoryService.hasItem("canopy_hopper_cabinet_core"))
            }
            navigateLegalPath("sector9_landing_stream")
            assertTrue("w2_mq01 completed", harness.sessionStore.state.value.completedQuests.contains("w2_mq01"))

            observe?.invoke("duo")
            // MQ02: The Signal; the dialogue must be reachable from the actual NPC rail.
            assertTrue("Zeke visible at Stream Bank", "zeke" in harness.explorationVm.uiState.value.npcs)
            talkToNpc("Zeke")
            navigateLegalPath("sector9_canopy")
            harness.playPublicEncounter("stalker_vine", retreat = !defeatOptionalPairs, seed = pairSeed)
            if (defeatOptionalPairs) {
                navigateLegalPath("sector9_wilds_nest")
                harness.playPublicEncounter("shard_hound", seed = pairSeed)
                performAction("trampled supply pack")
                craftItem("gear_brawler_rig", "zeke_brawler_rig")
                harness.explorationVm.equipArmor("zeke", "zeke_brawler_rig")
                harness.settle()
                assertEquals("zeke_brawler_rig", harness.sessionStore.state.value.equippedArmors["zeke"])
            }
            navigateLegalPath("sector9_stream_cave_depths")
            harness.playPublicEncounter("moss_borer", seed = pairSeed)
            navigateLegalPath("sector9_temple_gate")
            harness.explorationVm.travel("east")
            harness.settle()
            assertEquals("Temple Gate must physically block entry before authentication",
                "sector9_temple_gate", harness.sessionStore.state.value.roomId)
            performAction("w2_mq02_use_chime")
            assertTrue("w2_mq02 completed", harness.sessionStore.state.value.completedQuests.contains("w2_mq02"))
            assertTrue("w2_mq03 active", harness.sessionStore.state.value.activeQuests.contains("w2_mq03"))

            assertEquals("Opening the gate must not teleport the crew", "sector9_temple_gate", harness.sessionStore.state.value.roomId)
            harness.explorationVm.travel("east"); harness.settle()
            assertEquals("sector9_foyer_grand_hall", harness.sessionStore.state.value.roomId)
            navigateLegalPath("sector9_hall_of_echoes")
            observe?.invoke("gate")
            // MQ03: Sleeping Giant (Orion joins)
            performAction("w2_mq03_inspect_murals")
            navigateLegalPath("sector9_stasis_chamber")
            performAction("w2_mq03_inspect_pod")
            navigateLegalPath("sector9_stasis_observation")
            performAction("w2_mq03_read_mural_overview")
            navigateLegalPath("sector9_stasis_coolant_lines")
            performAction("w2_mq03_stabilize_coolant")
            navigateLegalPath("sector9_stasis_ring_array")
            performAction("w2_mq03_align_complete")
            finishDialogue("correct")
            navigateLegalPath("sector9_stasis_chamber")
            talkToNpc("Orion")
            performAction("w2_mq03_recover_bridge")
            assertTrue("w2_mq03 completed", harness.sessionStore.state.value.completedQuests.contains("w2_mq03"))
            assertTrue("Orion joins party", harness.sessionStore.state.value.partyMembers.contains("orion"))
            assertTrue("w2_mq04 active", harness.sessionStore.state.value.activeQuests.contains("w2_mq04"))

            observe?.invoke("trio")
            if (defeatAllEncounters) {
                for ((room, enemy) in listOf(
                    "sector9_stream_pools" to "mist_glider",
                    "sector9_stream_wetlands" to "spore_spitter",
                    "sector9_wilds_thickets" to "razor_vine",
                    "sector9_foyer_left_gallery" to "ruin_guardian",
                    "sector9_conduit_junction" to "sentinel_orb",
                    "sector9_hall_acoustics_lab" to "sentinel_orb",
                    "sector9_vents_gantry" to "sentinel_orb")) {
                    navigateLegalPath(room)
                    harness.playPublicEncounter(enemy, seed = pairSeed)
                }
            }
            if (completionist) completeWorld2EarlySideQuests()
            if (measuring && completionist) {
                navigateLegalPath("sector9_stream_cave_depths")
                performAction("find_vhs_tape_03")
                assertEquals(1, harness.sessionStore.state.value.inventory["vhs_tape_03"])
            }

            // MQ04: The Hunter (Source Beast & Gh0st joins)
            navigateLegalPath("sector9_ridge_plateau")
            if (measuring && completionist) {
                performAction("find_vhs_tape_04")
                assertEquals(1, harness.sessionStore.state.value.inventory["vhs_tape_04"])
            }
            harness.restAtVisibleStop()
            navigateLegalPath("sector9_canopy_ridge")
            performAction("w2_mq04_confront")
            assertFalse("Starting dialogue must not credit the confrontation", "ms_w2_stalker_confronted" in harness.sessionStore.state.value.completedMilestones)
            finishDialogue("")
            assertTrue("Finishing dialogue credits the confrontation", "ms_w2_stalker_confronted" in harness.sessionStore.state.value.completedMilestones)
            File("build/reports/world2-authored/beast-earned-arrival-${if (completionist) "completionist" else "main"}.json").apply {
                parentFile!!.mkdirs(); writeText(moshi.adapter(GameSessionState::class.java).toJson(harness.sessionStore.state.value))
            }
            observe?.invoke("ridge")
            if (observe != null) {
                performAction("spent casings")
                harness.explorationVm.dismissNarration()
                harness.settle()
                check("ms_w2_beast_tell_studied" in harness.sessionStore.state.value.completedMilestones)
                observe("scouted")
            }
            performAction("w2_mq04_beast_ambush")
            if (compareEarnedGear) harness.compareBossGear("the_beast", pending = true)
            harness.playPublicEncounter("the_beast", pending = true)
            assertTrue("Recruited Gh0st visible for later Stolen Tech offer",
                "gh0st" in harness.explorationVm.uiState.value.npcs)
            performAction("w2_mq04_anchor_drill")
            assertTrue("w2_mq04 completed", harness.sessionStore.state.value.completedQuests.contains("w2_mq04"))
            assertTrue("Gh0st joins party", harness.sessionStore.state.value.partyMembers.contains("gh0st"))
            assertTrue("w2_mq05 active", harness.sessionStore.state.value.activeQuests.contains("w2_mq05"))

            if (completionist) {
                assertTrue("Gh0st must be tappable for Stolen Tech", "gh0st" in harness.explorationVm.uiState.value.npcs)
                talkToNpc("Gh0st", "ghost_w2_sq05_accept")
                navigateLegalPath("sector9_vents_gantry")
                performAction("w2_sq05_hack_grid"); finishDialogue("correct")
                navigateLegalPath("sector9_vents_access_grate")
                performAction("w2_sq05_bypass_guards")
                navigateLegalPath("sector9_vents_tech_alcove")
                performAction("w2_sq05_search_vents")
                harness.explorationVm.useInventoryItem("schematic_rapid_capacitor")
                harness.settle()
                craftItem("mod_rapid_capacitor", "rapid_capacitor")
                assertTrue("w2_sq05" in harness.sessionStore.state.value.completedQuests)
            }

            // MQ05: Liftoff to Spire
            navigateLegalPath("sector9_source_gate")
            harness.explorationVm.travel("east")
            harness.settle()
            assertEquals("Source Gate must physically block entry before its puzzle",
                "sector9_source_gate", harness.sessionStore.state.value.roomId)
            navigateLegalPath("sector9_gate_emitter_left")
            performAction("w2_mq05_stabilize_horn")
            navigateLegalPath("sector9_gate_emitter_right")
            performAction("w2_mq05_ground_cup")
            navigateLegalPath("sector9_power_valve")
            performAction("w2_mq05_read_pressure_gauge")
            navigateLegalPath("sector9_power_breaker_deck")
            performAction("w2_mq05_overload_breakers")
            navigateLegalPath("sector9_source_gate")
            performAction("w2_mq05_bypass_gate")
            finishDialogue("correct")
            performAction("w2_mq05_inspect_astra")
            if (measuring) {
                performAction("w2_mq05_return_to_pod")
                assertEquals("sector9_landing_drop", harness.sessionStore.state.value.roomId)
            } else navigateLegalPath("sector9_landing_drop")
            performAction("w2_mq05_collect_conduits")
            performAction("w2_mq05_return_to_hangar")
            performAction("w2_mq05_reboot")
            if (exportStoryReview) harness.exportStoryReviewSave(22)
            observe?.invoke("launch")
            performAction("w2_mq05_launch")
            assertEquals("astra_cargo_bay", harness.sessionStore.state.value.roomId)
            travelDirection("east")
            travelDirection("north")
            performAction("astra_nav_console")
            finishDialogue("depart")
            while (harness.cinematicCoordinator.state.value != null) {
                harness.explorationVm.skipCinematic()
                harness.settle()
            }
            assertEquals("astra_bridge", harness.sessionStore.state.value.roomId)
            performAction("w2_mq05_read_guidance")
            performAction("w2_mq05_commit_descent")
            assertTrue("w2_mq05 completed", harness.sessionStore.state.value.completedQuests.contains("w2_mq05"))
            assertEquals("spire_sewers_landing", harness.sessionStore.state.value.roomId)
        }

        private fun completeWorld2EarlySideQuests() {
            navigateLegalPath("sector9_stasis_chamber")
            assertTrue("Botanist giver remains reachable", "zeke" in harness.explorationVm.uiState.value.npcs)
            talkToNpc("Zeke", "zeke_w2_sq01_accept")
            navigateLegalPath("sector9_source_gate")
            assertTrue("Orion offers optional quests before Hunter completion", "orion" in harness.explorationVm.uiState.value.npcs)
            talkToNpc("Orion", "orion_w2_sq03_accept")
            talkToNpc("Orion", "orion_w2_sq04_accept")
            assertTrue("Optional offers should start all three quests; active=${harness.sessionStore.state.value.activeQuests}",
                harness.sessionStore.state.value.activeQuests.containsAll(listOf("w2_sq01", "w2_sq03", "w2_sq04")))
            navigateLegalPath("sector9_crash_site"); performAction("w2_sq01_scan_moss")
            navigateLegalPath("sector9_canopy")
            performAction("w2_sq01_scan_ferns"); performAction("w2_sq01_scan_spores")
            if ("stalker_vine" in harness.explorationVm.uiState.value.enemies) {
                performAction("w2_sq02_trace_alpha", expectLocked = true)
                assertFalse("The scout remains are guarded until the pair is defeated",
                    "trace_alpha" in harness.sessionStore.state.value.questTasksCompleted["w2_sq02"].orEmpty())
                harness.explorationVm.dismissNarration()
                harness.settle()
                harness.playPublicEncounter("stalker_vine")
            }
            assertEquals(1, harness.inventoryService.snapshot()["stability_gyro_mod"])
            performAction("w2_sq02_trace_alpha")
            navigateLegalPath("sector9_wilds_hollow"); performAction("w2_sq02_trace_beta")
            navigateLegalPath("sector9_ridge_sniper_perch"); performAction("w2_sq02_trace_gamma")
            // Take the long loop; the east Canopy Walk shortcut still needs the cutter we are repairing.
            navigateLegalPath("sector9_wilds_archway")
            navigateLegalPath("sector9_wilds_dense_brush")
            navigateLegalPath("sector9_wilds_clearance"); performAction("w2_sq02_recover_transceiver")
            harness.explorationVm.useInventoryItem("schematic_thermal_cutter"); harness.settle()
            craftItem("repair_thermal_cutter", "thermal_cutter")
            navigateLegalPath("sector9_beach_pools")
            performAction("w2_sq01_scan_weeds"); performAction("w2_sq03_gather_tideglass")
            harness.explorationVm.useInventoryItem("schematic_source_resin"); harness.settle()
            craftItem("mod_source_resin", "source_resin")
            navigateLegalPath("sector9_temple_left_wing"); performAction("w2_sq04_crystal_west")
            navigateLegalPath("sector9_temple_right_wing"); performAction("w2_sq04_crystal_east")
            navigateLegalPath("sector9_hall_acoustics_lab"); performAction("w2_sq04_crystal_north")
            navigateLegalPath("sector9_hall_of_echoes"); performAction("w2_sq04_complete"); finishDialogue("correct")
            navigateLegalPath("sector9_stasis_chamber"); performAction("w2_sq01_scan_roots")
            assertTrue("Botanist must remain active until its reward turn-in", "w2_sq01" in harness.sessionStore.state.value.activeQuests)
            val beforeTurnIn = harness.sessionStore.state.value.playerXp
            val beforeStabilizers = harness.sessionStore.state.value.inventory.getOrDefault("painkillers", 0)
            while (harness.explorationVm.uiState.value.narrationPrompt != null) {
                harness.explorationVm.dismissNarration(); harness.settle()
            }
            assertEquals("zeke_w2_sq01_turnin_1", harness.explorationVm.uiState.value.activeDialogue?.line?.id)
            finishDialogue("")
            assertEquals(beforeTurnIn + 100, harness.sessionStore.state.value.playerXp)
            assertEquals(beforeStabilizers + 2, harness.sessionStore.state.value.inventory["painkillers"])
            talkToNpc("Zeke")
            assertEquals("Botanist XP pays once", beforeTurnIn + 100, harness.sessionStore.state.value.playerXp)
            assertTrue(harness.sessionStore.state.value.completedQuests.containsAll((1..4).map { "w2_sq%02d".format(it) }))
        }

        fun playWorld3(
            completionist: Boolean = false,
            weaponizeLedger: Boolean = false,
            rooftopSeed: Int = 17,
            exportReviewSaves: Boolean = false
        ) {
            assertTrue(harness.sessionStore.state.value.activeQuests.contains("w3_mq11"))
            navigateLegalPath("spire_sewers_scale_01")
            harness.playPublicEncounter("sewer_crawler")
            if (completionist) {
                navigateLegalPath("spire_sewers_scale_02")
                harness.playPublicEncounter("sewer_crawler")
            }
            navigateLegalPath("spire_vent_output")
            navigateLegalPath("spire_zekes_apartment")
            talkToNpc("Zeke")
            assertTrue("w3_mq11 completed", harness.sessionStore.state.value.completedQuests.contains("w3_mq11"))
            assertTrue("w3_mq12 active", harness.sessionStore.state.value.activeQuests.contains("w3_mq12"))

            if (completionist) {
                navigateLegalPath("spire_the_static")
                performAction("w3_sq11_inspect_sign")
                navigateLegalPath("spire_lantern_bridge")
                performAction("w3_sq13_trace_power_theft")
                navigateLegalPath("spire_night_market")
                performAction("w3_sq13_fix_market_lights")
                val marketBefore = harness.sessionStore.state.value
                performAction("w3_sq13_restore_market")
                assertWorld3Payout(marketBefore, "w3_sq13", 200)
                verifyWorld3RewardPersistence("w3_sq13", "w3_sq13_restore_market")
            }

            // MQ12: Heist Prep
            navigateLegalPath("spire_the_static")
            talkToNpc("Jax", "jax_w3_mq12_request_codes")
            navigateLegalPath("spire_underrail_platform")
            performAction("w3_mq12_map_patrols")
            if (completionist && weaponizeLedger) {
                useNamedVerticalRoute("down", "spire_transit_plaza")
                useNamedVerticalRoute("up", "spire_underrail_platform")
                useNamedVerticalRoute("down", "spire_transit_plaza")
            }
            navigateLegalPath("spire_security_kiosk")
            performAction("w3_mq12_interrogate_guard")
            navigateLegalPath("spire_elevator_service_gate")
            performAction("w3_mq12_copy_badges")
            navigateLegalPath("spire_safehouse_roof")
            performAction("w3_mq12_source_disguises")
            navigateLegalPath("spire_zekes_apartment")
            assertTrue("Zeke assembles the route on arrival",
                "hack_blueprints" in harness.sessionStore.state.value.questTasksCompleted["w3_mq12"].orEmpty())
            performAction("w3_mq12_review_plan")
            finishDialogue("w3_mq12_planning_leave")
            assertFalse("assemble_table" in harness.sessionStore.state.value.questTasksCompleted["w3_mq12"].orEmpty())
            performAction("w3_mq12_review_plan")
            val clearShift = completionist && !weaponizeLedger
            finishDialogue(if (clearShift) "clear_shift" else "clear_crew")
            val departure = harness.saveSlot(8)
            assertEquals(departure, harness.loadSlot(8))
            val registry = harness.sessionStore.state.value.completedMilestones
            assertEquals(clearShift, "ms_w3_registry_shift" in registry)
            assertEquals(!clearShift, "ms_w3_registry_crew" in registry)
            assertTrue("w3_mq12 completed", harness.sessionStore.state.value.completedQuests.contains("w3_mq12"))

            // Upper City Infiltration
            assertTrue(harness.sessionStore.state.value.activeQuests.contains("w3_mq13"))
            navigateLegalPath("spire_skypark_dome")
            performAction("w3_mq13_review_guest_access")
            finishDialogue("correct")
            navigateLegalPath("spire_laundry_service")
            performAction("w3_mq13_disable_sensors")
            performAction("w3_mq13_enter_lobby")
            assertTrue("w3_mq13 completed", harness.sessionStore.state.value.completedQuests.contains("w3_mq13"))
            assertTrue("w3_mq14 active", harness.sessionStore.state.value.activeQuests.contains("w3_mq14"))

            if (completionist) completeWorld3OptionalQuests(weaponizeLedger)
            if (completionist && weaponizeLedger) {
                navigateLegalPath("spire_service_lift")
                useNamedVerticalRoute("down", "spire_archive_vault")
                useNamedVerticalRoute("up", "spire_service_lift")
            }

            navigateLegalPath("spire_archive_vault")
            if (completionist) harness.playPublicEncounter("corporate_assassin")
            performAction("w3_mq14_read_containment_field")
            navigateLegalPath("spire_prism_gallery")
            performAction("w3_mq14_read_prism_shutters")
            navigateLegalPath("spire_archive_vault")
            performAction("w3_mq14_trace_command_tethers")
            navigateLegalPath("spire_prism_gallery")
            performAction("w3_mq14_route_prisms")
            finishDialogue("correct")
            navigateLegalPath("spire_archive_vault")
            if (exportNarrativeReview) harness.exportNarrativeReviewSave(3)
            if (exportStoryReview) harness.exportStoryReviewSave(23)
            performAction("w3_mq14_review_lens")
            finishDialogue("correct")
            assertTrue("w3_mq14 completed", harness.sessionStore.state.value.completedQuests.contains("w3_mq14"))
            assertTrue("The Lens acquired", (harness.sessionStore.state.value.inventory["the_lens"] ?: 0) >= 1)

            navigateLegalPath("spire_skypark_scale_02")
            harness.restAtVisibleStop()
            navigateLegalPath("spire_exec_lounge_bar")
            if (completionist) harness.buyAtVisibleShop("upper_city_lounge", "medkit", 2)
            if (completionist) {
                navigateLegalPath("spire_exec_lounge_scale_05")
                if (exportProgressionSaves) harness.exportProgressionSave(1, "riot_guard")
                harness.playPublicEncounter("riot_guard")
                assertEquals(1, harness.inventoryService.snapshot()["gh0st_splitter_edge"])
                harness.explorationVm.equipWeapon("gh0st", "gh0st_splitter_edge")
                harness.settle()
                assertEquals("gh0st_splitter_edge", harness.sessionStore.state.value.equippedWeapons["gh0st"])
            }
            navigateLegalPath("spire_landing_pad_roof")
            if (completionist) harness.verifyWorld3RewardEquipment()
            assertFalse("Administrator waits until the security line is cleared",
                "administrator_boss" in harness.explorationVm.uiState.value.enemies)
            if (exportReviewSaves && !completionist) harness.exportSpireReviewSave(15, "heavy_mech")
            harness.playPublicEncounter("heavy_mech", seed = rooftopSeed, verifyIntercept = completionist)
            navigateLegalPath("spire_skypark_scale_02")
            harness.restAtVisibleStop()
            navigateLegalPath("spire_landing_pad_roof")
            if (exportReviewSaves && !completionist) harness.exportSpireReviewSave(16, "administrator_boss")
            if (exportProgressionSaves) harness.exportProgressionSave(2, "administrator_boss")
            if (compareEarnedGear) harness.compareBossGear("administrator_boss")
            harness.playPublicEncounter("administrator_boss", seed = rooftopSeed)
            if (completionist) {
                navigateLegalPath("spire_landing_pad_scale_01")
                harness.playPublicEncounter("aero_drone")
                navigateLegalPath("spire_landing_pad_scale_03")
                val beforePatrol = harness.saveSlot(8)
                harness.loadSlot(8)
                if (exportReviewSaves) harness.exportSpireReviewSave(17, "corporate_assassin")
                harness.playPublicEncounter("corporate_assassin")
                assertTrue(harness.sessionStore.state.value.enemyPartyStates.getValue("spire_rooftop_assassin").defeated)
                val defeated = harness.saveSlot(8)
                harness.loadSlot(8)
                assertEquals(defeated.enemyPartyStates["spire_rooftop_assassin"],
                    harness.sessionStore.state.value.enemyPartyStates["spire_rooftop_assassin"])
                assertFalse("Patrol must stay cleared after reload",
                    "corporate_assassin" in harness.explorationVm.uiState.value.enemies)
                assertTrue(beforePatrol.enemyPartyStates["spire_rooftop_assassin"]?.defeated == false)
                navigateLegalPath("spire_landing_pad_roof")
            }
            performAction("w3_scan_shield_gap")
            performAction("w3_mq15_launch_astra")
            assertTrue("w3_mq15 completed", harness.sessionStore.state.value.completedQuests.contains("w3_mq15"))
            assertEquals("foundry_slag_landing", harness.sessionStore.state.value.roomId)
        }

        private fun assertWorld3Payout(before: GameSessionState, questId: String, xp: Int) {
            val after = harness.sessionStore.state.value
            assertEquals("$questId exact XP", before.playerXp + xp, after.playerXp)
            assertEquals("$questId exact AP", before.playerAp + if (questId == "w3_sq12") 2 else 0, after.playerAp)
            world3RewardObservations += "$questId payout: XP=$xp; AP=${after.playerAp - before.playerAp}; inventory delta=" +
                (after.inventory.keys + before.inventory.keys).associateWith { (after.inventory[it] ?: 0) - (before.inventory[it] ?: 0) }.filterValues { it != 0 }
        }

        private fun verifyWorld3RewardPersistence(questId: String, repeatEvent: String? = null) {
            assertTrue("$questId must complete through its public route", questId in harness.sessionStore.state.value.completedQuests)
            val before = harness.saveSlot(8)
            repeatEvent?.let { event ->
                val visible = harness.explorationVm.uiState.value.actions.filterIsInstance<com.example.starborn.domain.model.GenericAction>()
                    .firstOrNull { it.actionEvent == event }
                if (visible != null) { harness.explorationVm.onActionSelected(visible); harness.settle() }
            }
            assertEquals("$questId must not pay twice", before.inventory, harness.sessionStore.state.value.inventory)
            assertEquals(before.playerXp, harness.sessionStore.state.value.playerXp)
            assertEquals(before.playerAp, harness.sessionStore.state.value.playerAp)
            harness.loadSlot(8)
            assertEquals("$questId inventory after restore", before.inventory, harness.sessionStore.state.value.inventory)
            assertEquals(before.playerXp, harness.sessionStore.state.value.playerXp)
            assertEquals(before.playerAp, harness.sessionStore.state.value.playerAp)
            assertEquals(before.questTasksCompleted, harness.sessionStore.state.value.questTasksCompleted)
            assertEquals(before.completedMilestones, harness.sessionStore.state.value.completedMilestones)
            assertEquals(before.completedQuests, harness.sessionStore.state.value.completedQuests)
        }

        private fun completeWorld3OptionalQuests(weaponizeLedger: Boolean) {
            // The actual Neon Core source is upstairs: earn the drop, then return to Jax.
            navigateLegalPath("spire_skypark_scale_02")
            harness.restAtVisibleStop()
            navigateLegalPath("spire_exec_lounge_scale_02")
            harness.playPublicEncounter("sentinel_mki")
            assertTrue(harness.inventoryService.hasItem("neon_sign_core"))
            navigateLegalPath("spire_service_lift")
            performAction("w3_return_to_lower_city")
            navigateLegalPath("spire_the_static")
            assertTrue("Jax must be visible for turn-in", "jax" in harness.explorationVm.uiState.value.npcs)
            val neonBefore = harness.sessionStore.state.value
            talkToNpc("jax", "jax_w3_sq11_install")
            assertWorld3Payout(neonBefore, "w3_sq11", 200)
            verifyWorld3RewardPersistence("w3_sq11")
            val paid = harness.sessionStore.state.value
            talkToNpc("jax")
            assertEquals(paid.playerXp, harness.sessionStore.state.value.playerXp)
            assertEquals(paid.inventory, harness.sessionStore.state.value.inventory)

            navigateLegalPath("spire_transit_plaza")
            performAction("w3_mq12_use_elevator")
            // Discover the case upstairs, then use the cleared service lift back to the kiosk.
            navigateLegalPath("spire_uniform_sorting")
            performAction("w3_sq12_find_case_number")
            val caseFound = harness.saveSlot(8)
            harness.loadSlot(8)
            assertTrue("ms_w3_case_number_found" in harness.sessionStore.state.value.completedMilestones)
            assertEquals(caseFound.questTasksCompleted, harness.sessionStore.state.value.questTasksCompleted)
            navigateLegalPath("spire_service_lift")
            performAction("w3_return_to_lower_city")
            navigateLegalPath("spire_security_kiosk")
            performAction("w3_sq12_access_terminal")
            val coldBefore = harness.sessionStore.state.value
            performAction("w3_sq12_expose_transfer")
            assertWorld3Payout(coldBefore, "w3_sq12", 200)
            verifyWorld3RewardPersistence("w3_sq12", "w3_sq12_expose_transfer")
            navigateLegalPath("spire_transit_plaza")
            performAction("w3_mq12_use_elevator")

            navigateLegalPath("spire_exec_lounge_bar")
            performAction("w3_sq14_copy_concierge_key")
            performAction("w3_sq14_steal_ledger")
            val stolen = harness.saveSlot(8)
            harness.loadSlot(8)
            assertEquals(stolen.questTasksCompleted, harness.sessionStore.state.value.questTasksCompleted)
            navigateLegalPath("spire_service_lift")
            val selected = if (weaponizeLedger) "w3_sq14_weaponize_ledger" else "w3_sq14_leak_ledger"
            val ledgerBefore = harness.sessionStore.state.value
            performAction(selected)
            assertWorld3Payout(ledgerBefore, "w3_sq14", 250)
            verifyWorld3RewardPersistence("w3_sq14", selected)
            val chosen = harness.sessionStore.state.value
            val opposite = if (weaponizeLedger) "w3_sq14_leak_ledger" else "w3_sq14_weaponize_ledger"
            harness.explorationVm.uiState.value.actions.filterIsInstance<com.example.starborn.domain.model.GenericAction>()
                .firstOrNull { it.actionEvent == opposite }?.let { harness.explorationVm.onActionSelected(it); harness.settle() }
            assertEquals("Ledger outcomes must be exclusive", chosen.inventory, harness.sessionStore.state.value.inventory)
            assertEquals(chosen.playerXp, harness.sessionStore.state.value.playerXp)

            navigateLegalPath("spire_drone_test_alcove")
            performAction("w3_sq15_scan_targeting")
            performAction("w3_sq15_test_weapon")
            navigateLegalPath("spire_landing_pad_roof")
            val prototypeBefore = harness.sessionStore.state.value
            performAction("w3_sq15_scrub_telemetry")
            assertWorld3Payout(prototypeBefore, "w3_sq15", 300)
            verifyWorld3RewardPersistence("w3_sq15", "w3_sq15_scrub_telemetry")

            navigateLegalPath("spire_skyline_vip_suite")
            performAction("w3_sq16_start")
            for (npc in listOf("bartender_dax", "director_vance", "dr_lyra", "singer_selene")) {
                assertTrue("Suspect must be visible: $npc", npc in harness.explorationVm.uiState.value.npcs)
                talkToNpc(npc)
            }
            performAction("w3_sq16_inspect_dispenser")
            performAction("w3_sq16_inspect_terminal")
            navigateLegalPath("spire_vip_private_booth")
            performAction("w3_sq16_inspect_glass")
            performAction("w3_sq16_inspect_rig")
            performAction("w3_sq16_inspect_datapad")
            harness.saveSlot(8); harness.loadSlot(8)
            navigateLegalPath("spire_skyline_vip_suite")
            val murderBefore = harness.sessionStore.state.value
            talkToNpc("director_vance", "vance_confront_evidence")
            assertWorld3Payout(murderBefore, "w3_sq16", 450)
            verifyWorld3RewardPersistence("w3_sq16")
            val closed = harness.sessionStore.state.value
            talkToNpc("director_vance")
            assertEquals(closed.playerXp, harness.sessionStore.state.value.playerXp)
            assertEquals(closed.inventory, harness.sessionStore.state.value.inventory)
        }

        private fun completeLateSide(quest: String, room: String, event: String, xp: Int) {
            navigateLegalPath(room)
            val before = harness.sessionStore.state.value
            performAction(event)
            val after = harness.sessionStore.state.value
            assertTrue("$quest completion", quest in after.completedQuests)
            assertEquals("$quest XP", before.playerXp + xp, after.playerXp)
            val ap = com.example.starborn.domain.leveling.NovaBuildPrototype.questAwards[quest] ?: 0
            assertEquals("$quest AP", before.playerAp + ap, after.playerAp)
            world3RewardObservations += "$quest XP=$xp AP=$ap items=" + (after.inventory.keys + before.inventory.keys)
                .associateWith { (after.inventory[it] ?: 0) - (before.inventory[it] ?: 0) }.filterValues { it != 0 }
            val opposite = mapOf(
                "w4_sq19_release_units" to "w4_sq19_defend_workers", "w4_sq19_defend_workers" to "w4_sq19_release_units",
                "w5_sq24_restore_guardian" to "w5_sq24_bind_guardian", "w5_sq24_bind_guardian" to "w5_sq24_restore_guardian",
                "w6_sq27_leave_review" to "w6_sq27_free_workers", "w6_sq27_free_workers" to "w6_sq27_leave_review"
            )[event]
            if (opposite != null) {
                performAction(opposite)
                assertEquals("Opposite branch cannot change payout", after.inventory, harness.sessionStore.state.value.inventory)
                assertEquals(after.playerXp, harness.sessionStore.state.value.playerXp)
                assertEquals(after.playerAp, harness.sessionStore.state.value.playerAp)
                assertEquals(after.unlockedSkills, harness.sessionStore.state.value.unlockedSkills)
                assertEquals(after.completedMilestones, harness.sessionStore.state.value.completedMilestones)
            }
            verifyWorld3RewardPersistence(quest, event)
        }

        private fun completeFoundryEarlyQuestsAndCrucible() {
            navigateLegalPath("foundry_slag_river"); performAction("w4_sq16_destroy_crate_alpha")
            navigateLegalPath("foundry_waste_intake"); performAction("w4_sq16_destroy_crate_beta")
            completeLateSide("w4_sq16", "foundry_service_airlock", "w4_sq16_destroy_crate_gamma", 350)
            navigateLegalPath("foundry_waste_intake"); performAction("w4_sq17_trace_ping")
            navigateLegalPath("foundry_cooling_springs"); performAction("w4_sq17_find_worker")
            completeLateSide("w4_sq17", "foundry_service_airlock", "w4_sq17_vent_safe_route", 300)
            navigateLegalPath("foundry_waste_intake"); performAction("w4_sq18_stop_intake"); performAction("w4_sq18_salvage_mechs")
            completeLateSide("w4_sq18", "foundry_cooling_springs", "w4_sq18_build_bypass", 300)
            val rosters = listOf(
                listOf("magma_drone", "magma_drone", "welder_bot"),
                listOf("slag_golem", "welder_bot"),
                listOf("crucible_champion")
            )
            for ((index, roster) in rosters.withIndex()) {
                val round = index + 1
                val enemy = roster.first()
                navigateLegalPath("foundry_obsidian_shelf_scale_02"); harness.restAtVisibleStop()
                // Resting can repopulate the east crossing on each arena trip.
                navigateLegalPath("foundry_slag_river")
                if (harness.explorationVm.uiState.value.enemies.isNotEmpty()) {
                    harness.playPublicEncounter("magma_drone")
                }
                navigateLegalPath("foundry_crucible_arena")
                assertTrue("Brutus must be visible", "pitmaster_brutus" in harness.explorationVm.uiState.value.npcs)
                talkToNpc("pitmaster_brutus", "opt_brutus_start_round$round")
                assertTrue("Arena must start real combat", harness.sessionStore.state.value.pendingBattleJson.isNotBlank())
                if (round == 1) {
                    harness.playPublicEncounter(enemy, pending = true, retreat = true)
                    assertFalse("Retreat cannot clear a round", "ms_crucible_round1_cleared" in harness.sessionStore.state.value.completedMilestones)
                    harness.saveSlot(8); harness.loadSlot(8)
                    talkToNpc("pitmaster_brutus", "opt_brutus_start_round1")
                    assertTrue("Brutus must restart a retreated round", harness.sessionStore.state.value.pendingBattleJson.isNotBlank())
                }
                val descriptor = requireNotNull(
                    moshi.adapter(com.example.starborn.domain.combat.EncounterDescriptor::class.java)
                        .fromJson(harness.sessionStore.state.value.pendingBattleJson)
                )
                assertEquals(roster, descriptor.enemies.map { it.enemyId })
                val ironBefore = harness.sessionStore.state.value.inventory["pure_iron"] ?: 0
                harness.playPublicEncounter(enemy, pending = true)
                if (round == 3) assertEquals(ironBefore + 1, harness.sessionStore.state.value.inventory["pure_iron"])
                assertTrue("ms_crucible_round${round}_cleared" in harness.sessionStore.state.value.completedMilestones)
                if (round < 3) assertFalse("ms_crucible_round${round + 1}_cleared" in harness.sessionStore.state.value.completedMilestones)
                harness.saveSlot(8); harness.loadSlot(8)
            }
            val before = harness.sessionStore.state.value
            talkToNpc("pitmaster_brutus")
            assertTrue("w4_sq_crucible" in harness.sessionStore.state.value.completedQuests)
            assertEquals(before.playerXp + 500, harness.sessionStore.state.value.playerXp)
            assertEquals(before.playerCredits + 350, harness.sessionStore.state.value.playerCredits)
            assertEquals(1, harness.sessionStore.state.value.inventory["crucible_forge_plate"])
            verifyWorld3RewardPersistence("w4_sq_crucible")
            val claimed = harness.sessionStore.state.value
            talkToNpc("pitmaster_brutus")
            assertEquals(claimed.inventory, harness.sessionStore.state.value.inventory)
            assertEquals(claimed.playerXp, harness.sessionStore.state.value.playerXp)
            assertEquals(claimed.playerCredits, harness.sessionStore.state.value.playerCredits)
        }

        private fun completeFoundryAssemblyQuests(alternate: Boolean) {
            navigateLegalPath("foundry_reject_bay"); performAction("w4_sq19_read_rejection_codes")
            navigateLegalPath("foundry_conveyor_belt"); performAction("w4_sq19_reprogram_units")
            completeLateSide("w4_sq19", "foundry_conveyor_belt", if (alternate) "w4_sq19_defend_workers" else "w4_sq19_release_units", 400)
            navigateLegalPath("foundry_forge_control_alcove"); performAction("w4_sq20_map_hazards")
            navigateLegalPath("foundry_forge_anvil")
            performAction("test chamber terminal")
            val calibration = requireNotNull(harness.explorationVm.uiState.value.tuningPuzzle)
            assertEquals("hazard_cycle", calibration.presentation)
            harness.explorationVm.updateTuningSlider("heat", 2f)
            harness.explorationVm.updateTuningSlider("pressure", 0f)
            harness.explorationVm.updateTuningSlider("quiet", 1f)
            harness.explorationVm.submitTuningPuzzle()
            harness.settle()
            assertNotNull(harness.explorationVm.uiState.value.tuningPuzzle?.feedback)
            assertFalse("ms_w4_hazard_trial_cleared" in harness.sessionStore.state.value.completedMilestones)
            harness.explorationVm.updateTuningSlider("heat", 0f)
            harness.explorationVm.updateTuningSlider("pressure", 1f)
            harness.explorationVm.updateTuningSlider("quiet", 2f)
            harness.explorationVm.submitTuningPuzzle()
            harness.settle()
            assertNull(harness.explorationVm.uiState.value.tuningPuzzle)
            assertTrue("ms_w4_hazard_trial_cleared" in harness.sessionStore.state.value.completedMilestones)
            performAction("test chamber terminal")
            assertNull("Completed calibration remains an inspection", harness.explorationVm.uiState.value.tuningPuzzle)
            harness.explorationVm.dismissNarration()
            harness.settle()
            completeLateSide("w4_sq20", "foundry_forge_control_alcove", "w4_sq20_steal_overclock", 450)
        }

        private fun completeVoidOptionalQuests(alternate: Boolean) {
            val quests = listOf<() -> Unit>(
                {
                    navigateLegalPath("orbital_security_hub"); performAction("w5_sq21_find_redactions")
                    navigateLegalPath("orbital_grand_concourse"); performAction("w5_sq21_director_logs")
                    completeLateSide("w5_sq21", "orbital_grand_concourse", "w5_sq21_publish_logs", 400)
                },
                {
                    navigateLegalPath("orbital_mirror_walk"); performAction("w5_sq22_trace_false_sun"); performAction("w5_sq22_realign_mirrors_scene")
                    finishDialogue("correct")
                    completeLateSide("w5_sq22", "orbital_solarium", "w5_sq22_restore_gardens", 400)
                },
                {
                    navigateLegalPath("orbital_executive_dock"); performAction("w5_sq23_map_pressure_loss"); performAction("w5_sq23_route_bulkheads")
                    finishDialogue("correct")
                    completeLateSide("w5_sq23", "orbital_executive_dock", "w5_sq23_reopen_dock", 450)
                },
                {
                    navigateLegalPath("orbital_server_farm"); performAction("w5_sq24_trace_purge")
                    navigateLegalPath("deep_backup_rack"); performAction("w5_sq24_recover_backup")
                    completeLateSide("w5_sq24", "orbital_server_farm", if (alternate) "w5_sq24_bind_guardian" else "w5_sq24_restore_guardian", 500)
                },
                {
                    navigateLegalPath("deep_sysadmin_nest"); performAction("w5_sq25_find_keycard")
                    assertTrue("Admin key can be found before the Firewall fight", harness.inventoryService.hasItem("sysadmin_keycard"))
                }
            )
            (if (alternate) quests.reversed() else quests).forEach { it() }
        }

        private fun completeSourceNightmareQuests(alternate: Boolean) {
            navigateLegalPath("source_zeke_nightmare"); performAction("w6_sq27_delete_record")
            navigateLegalPath("source_zeke_review_loop"); performAction("w6_sq27_revoke_record")
            completeLateSide("w6_sq27", "source_zeke_break_room", if (alternate) "w6_sq27_free_workers" else "w6_sq27_leave_review", 600)
            for (name in listOf("unauthorized exit", "worker broadcast")) {
                val action = harness.explorationVm.uiState.value.actions.single { it.name == name }
                assertTrue("Both review outcomes become completed inspections",
                    (action as? com.example.starborn.domain.model.GenericAction)?.completedInspection == true)
            }
            harness.saveSlot(8)
            harness.loadSlot(8)
            for (name in listOf("unauthorized exit", "worker broadcast")) {
                val action = harness.explorationVm.uiState.value.actions.single { it.name == name }
                assertTrue("Closed outcomes persist after reload",
                    (action as? com.example.starborn.domain.model.GenericAction)?.completedInspection == true)
            }
            navigateLegalPath("source_gh0st_nightmare"); performAction("w6_sq28_elara_song")
            navigateLegalPath("source_gh0st_kill_suite"); performAction("w6_sq28_break_command")
            completeLateSide("w6_sq28", "source_gh0st_elara_signal", "w6_sq28_preserve_song", 600)
            navigateLegalPath("source_orion_chorus"); performAction("w6_sq26_jed_echo")
            navigateLegalPath("source_echo_workbench"); performAction("w6_sq26_hear_lesson")
            completeLateSide("w6_sq26", "source_echo_patrol", "w6_sq26_carry_legacy", 600)
        }

        private fun completeSourceAscentQuests() {
            navigateLegalPath("source_memory_threshold"); performAction("w6_sq29_aethel_grave")
            navigateLegalPath("source_memory_stair"); performAction("w6_sq29_tune_grave_scene")
            finishDialogue("w6_sq29_tune_grave_confirm")
            completeLateSide("w6_sq29", "source_memory_fragments", "w6_sq29_carry_chorus", 750)
            navigateLegalPath("source_spire_thought"); performAction("w6_sq30_final_scavenge")
            navigateLegalPath("source_spire_archive"); performAction("w6_sq30_detach_hull")
            completeLateSide("w6_sq30", "source_spire_arena", "w6_sq30_fit_hull", 800)
            navigateLegalPath("source_memory_stair")
        }

        fun prepareWorld4Rest() {
            performAction("w4_mq16_land_shelf")
            navigateLegalPath("foundry_obsidian_shelf_scale_02")
            harness.restAtVisibleStop()
        }

        fun playWorld4(completionist: Boolean = false, alternate: Boolean = false, exportReviewSaves: Boolean = false) {
            assertTrue(harness.sessionStore.state.value.activeQuests.contains("w4_mq16"))
            performAction("w4_mq16_land_shelf")
            navigateLegalPath("foundry_slag_river")
            if (exportReviewSaves) {
                harness.exportCombatReviewSave("world_4", 18, "magma_drone")
            }
            harness.playPublicEncounter("magma_drone")
            performAction("w4_mq16_cross_slag_river_scene")
            finishDialogue("correct")
            navigateLegalPath("foundry_waste_intake")
            performAction("w4_mq16_hack_cooling_vents")
            navigateLegalPath("foundry_service_airlock")
            performAction("w4_mq16_enter_airlock")
            if (completionist) {
                assertEquals(1, harness.inventoryService.snapshot()["heat_liner"])
                val previousArmor = harness.sessionStore.state.value.equippedArmors
                harness.explorationVm.equipArmor("nova", "heat_liner")
                harness.explorationVm.equipArmor("zeke", "heat_liner")
                harness.settle()
                assertEquals("nova", harness.sessionStore.state.value.equippedArmors.entries.single { it.value == "heat_liner" }.key)
                harness.explorationVm.equipArmor("nova", previousArmor["nova"])
                harness.explorationVm.equipArmor("zeke", "heat_liner")
                assertEquals("zeke", harness.sessionStore.state.value.equippedArmors.entries.single { it.value == "heat_liner" }.key)
                harness.explorationVm.equipArmor("zeke", previousArmor["zeke"])
                navigateLegalPath("foundry_service_airlock_scale_final")
                performAction("technician locker")
                craftItem("gear_driftweave_cloak", "orion_driftweave_cloak")
                harness.explorationVm.equipArmor("orion", "orion_driftweave_cloak")
                harness.settle()
                assertEquals("orion_driftweave_cloak", harness.sessionStore.state.value.equippedArmors["orion"])
            }
            navigateLegalPath("foundry_waste_intake")
            if (exportNarrativeReview) harness.exportNarrativeReviewSave(4)
            performAction("w4_mq17_access_phantom_terminal_scene")
            finishDialogueWithDeferredTask("w4_mq17", "access_phantom_terminal", if (alternate) "ask" else "put_down")
            navigateLegalPath("foundry_cooling_springs")
            if (completionist && !alternate) completeFoundryEarlyQuestsAndCrucible()
            navigateLegalPath("foundry_cooling_springs")
            if (exportNarrativeReview) harness.exportNarrativeReviewSave(5)
            performAction("w4_mq17_regroup_springs_scene")
            finishDialogueWithDeferredTask("w4_mq17", "regroup_springs")
            if (completionist) {
                val afterSprings = harness.sessionStore.state.value
                assertEquals(true, afterSprings.roomStates["foundry_pipe_gallery"]?.get("assembly_route_open"))
                navigateLegalPath("foundry_reject_bay"); travelDirection("west")
                assertEquals("foundry_pipe_gallery", harness.sessionStore.state.value.roomId)
                assertEquals("hub_7_slag_pits", harness.sessionStore.state.value.hubId)
                harness.saveSlot(8); harness.loadSlot(8)
                navigateLegalPath("foundry_cooling_springs")
                if (alternate) completeFoundryEarlyQuestsAndCrucible()
                navigateLegalPath("foundry_pipe_gallery"); travelDirection("east")
                assertEquals("foundry_reject_bay", harness.sessionStore.state.value.roomId)
                assertEquals("hub_8_assembly_line", harness.sessionStore.state.value.hubId)
                assertTrue("w4_mq18" in harness.sessionStore.state.value.activeQuests)
                if (!alternate) {
                    assertEquals(afterSprings.playerXp, harness.sessionStore.state.value.playerXp)
                    assertEquals(afterSprings.inventory, harness.sessionStore.state.value.inventory)
                }
                world3RewardObservations += "Foundry return corridor passed: real Assembly-to-Slag Pits-to-Assembly walk, save/reload; delayed early quests and Crucible=$alternate."
            }
            navigateLegalPath("foundry_conveyor_belt")
            if (exportReviewSaves) {
                harness.exportCombatReviewSave("world_4", 19, "welder_bot")
            }
            performAction("w4_mq18_navigate_conveyors_scene")
            finishDialogue("correct")
            if (exportReviewSaves) {
                harness.playPublicEncounter("welder_bot", retreat = true)
                for (direction in listOf("east", "south")) {
                    harness.explorationVm.travel(direction)
                    harness.settle()
                    assertEquals("The Assembly patrol holds $direction after retreat",
                        "foundry_conveyor_belt", harness.sessionStore.state.value.roomId)
                    assertNotNull(harness.explorationVm.uiState.value.blockedPrompt)
                    harness.explorationVm.dismissBlockedPrompt()
                    harness.settle()
                }
            }
            harness.playPublicEncounter("welder_bot")
            if (exportReviewSaves) {
                val cleared = harness.saveSlot(6)
                assertEquals(cleared, harness.loadSlot(6))
                assertTrue(harness.explorationVm.uiState.value.enemies.isEmpty())
            }
            navigateLegalPath("foundry_conditioning_chamber")
            performAction("w4_mq18_defeat_prototypes")
            navigateLegalPath("foundry_forge_anvil")
            performAction("w4_mq18_overload_matrix")

            if (completionist) completeFoundryAssemblyQuests(alternate)
            assertTrue(harness.sessionStore.state.value.activeQuests.contains("w4_mq19"))
            navigateLegalPath("foundry_conveyor_belt_scale_01")
            performAction("w4_mq19_read_pulse_board")
            navigateLegalPath("foundry_conveyor_belt_scale_03")
            performAction("w4_mq19_read_grease_marks")
            navigateLegalPath("foundry_conveyor_belt_scale_04")
            performAction("override paddle")
            val overridePuzzle = requireNotNull(harness.explorationVm.uiState.value.tuningPuzzle)
            assertEquals("conveyor_override", overridePuzzle.presentation)
            harness.explorationVm.updateTuningSlider("beat", 2f)
            harness.explorationVm.updateTuningSlider("stop", 1f)
            harness.explorationVm.updateTuningSlider("latch", 1f)
            harness.explorationVm.submitTuningPuzzle()
            harness.settle()
            assertNotNull(harness.explorationVm.uiState.value.tuningPuzzle?.feedback)
            assertFalse("ms_w4_paddle_thrown" in harness.sessionStore.state.value.completedMilestones)
            harness.explorationVm.updateTuningSlider("stop", 0f)
            harness.explorationVm.submitTuningPuzzle()
            harness.settle()
            assertTrue("ms_w4_paddle_thrown" in harness.sessionStore.state.value.completedMilestones)
            performAction("override paddle")
            assertNull("A secured belt stays parked", harness.explorationVm.uiState.value.tuningPuzzle)
            harness.explorationVm.dismissNarration()
            harness.settle()
            navigateLegalPath("foundry_forge_scale_01")
            performAction("w4_mq19_starve_breath_pistons")
            navigateLegalPath("foundry_forge_anvil")
            performAction("w4_mq19_open_anvil_cradle")
            performAction("w4_mq19_take_anvil_scene")
            finishDialogue("correct")
            assertTrue("w4_mq19 completed", harness.sessionStore.state.value.completedQuests.contains("w4_mq19"))
            assertTrue("The Anvil acquired", (harness.sessionStore.state.value.inventory["the_anvil"] ?: 0) >= 1)
            assertTrue("w4_mq20 active", harness.sessionStore.state.value.activeQuests.contains("w4_mq20"))

            // MQ20: Confront Rylos & Titan Walker Boss
            if (exportReviewSaves) {
                navigateLegalPath("foundry_power_core_scale_final")
                val before = harness.inventoryService.snapshot()
                performAction("shielded core case")
                assertEquals(before, harness.inventoryService.snapshot())
                harness.playPublicEncounter("slag_golem")
                performAction("shielded core case")
                val recovered = harness.inventoryService.snapshot()
                for (item in listOf("pure_iron", "focus_matrix")) {
                    assertEquals((before[item] ?: 0) + 1, recovered[item])
                }
                val looted = harness.saveSlot(6)
                assertEquals(looted, harness.loadSlot(6))
                assertTrue(harness.explorationVm.uiState.value.actions.none { it.name == "shielded core case" })
                assertEquals(recovered, harness.inventoryService.snapshot())
            }
            navigateLegalPath("foundry_forge_control_alcove")
            harness.restAtVisibleStop()
            navigateLegalPath("foundry_titan_dock")
            performAction("w4_mq20_confront_rylos_scene")
            finishDialogue("correct")
            if (exportReviewSaves) {
                harness.exportCombatReviewSave("world_4", 20, "titan_walker_boss")
                harness.explorationVm.travel("north")
                harness.settle()
                assertEquals("foundry_titan_dock", harness.sessionStore.state.value.roomId)
                harness.explorationVm.dismissBlockedPrompt()
                harness.settle()
            }
            if (exportProgressionSaves) harness.exportProgressionSave(3, "titan_walker_boss")
            if (compareEarnedBossChoices) harness.compareBossChoices("titan_walker_boss")
            if (compareEarnedGear) harness.compareBossGear("titan_walker_boss")
            harness.playPublicEncounter("titan_walker_boss")
            finishDialogue("correct")
            assertTrue("Real Titan victory must advance the quest", "ms_w4_titan_defeated" in harness.sessionStore.state.value.completedMilestones)
            if (exportReviewSaves) {
                harness.loadCombatReviewSave("world_4", 20)
                harness.playPublicEncounter("titan_walker_boss", seed = 41, preferChassis = true)
                finishDialogue("correct")
                harness.saveSlot(8); harness.loadSlot(8)
                assertFalse("The Titan stays cleared after reload",
                    "titan_walker_boss" in harness.explorationVm.uiState.value.enemies)
                travelDirection("north")
                assertEquals("foundry_escape_catwalk", harness.sessionStore.state.value.roomId)
                travelDirection("south")
            }
            performAction("w4_mq20_escape_launch")
            assertEquals("Escape must wait for both stolen components", "foundry_titan_dock", harness.sessionStore.state.value.roomId)
            assertTrue("Unprepared launch must not finish the quest", "w4_mq20" in harness.sessionStore.state.value.activeQuests)
            assertFalse("Unprepared launch must not unlock World 5", "ms_w5_access_unlocked" in harness.sessionStore.state.value.completedMilestones)
            navigateLegalPath("foundry_power_core")
            performAction("w4_mq20_steal_engine")
            performAction("w4_mq20_steal_arrays")
            assertTrue(harness.inventoryService.hasItem("deep_core_engine"))
            assertTrue(harness.inventoryService.hasItem("phase_cutter_arrays"))
            navigateLegalPath("foundry_titan_dock")
            if (exportStoryReview) harness.exportStoryReviewSave(24)
            performAction("w4_mq20_escape_launch")
            finishDialogue("correct")
            assertTrue("w4_mq20 completed", harness.sessionStore.state.value.completedQuests.contains("w4_mq20"))
            assertTrue("ms_w5_access_unlocked set", harness.sessionStore.state.value.completedMilestones.contains("ms_w5_access_unlocked"))
            assertEquals("orbital_executive_dock", harness.sessionStore.state.value.roomId)
        }

        fun prepareWorld5Supplies() {
            navigateLegalPath("orbital_customs_lounge")
            harness.explorationVm.equipArmor("orion", "heat_liner")
            harness.settle()
            assertEquals("Earned liner must equip through public controls", "heat_liner", harness.sessionStore.state.value.equippedArmors["orion"])
            val powerCells = harness.sessionStore.state.value.inventory["power_cell"] ?: 0
            if (powerCells > 0) harness.sellAtVisibleShop("orbital_dispensary", "power_cell", minOf(powerCells, 7))
            harness.sellAtVisibleShop("orbital_dispensary", "composite_plate", 4)
            harness.buyAtVisibleShop("orbital_dispensary", "medkit_plus", 6)
            harness.buyAtVisibleShop("orbital_dispensary", "orbital_glimmer_tonic", 1)
            harness.explorationVm.useInventoryItem("orbital_glimmer_tonic", "zeke")
            harness.settle()
            assertEquals("orbital_glimmer_tonic", harness.sessionStore.state.value.activeMealBuff?.recipeId)
            assertEquals(6, harness.sessionStore.state.value.activeMealBuff?.speedBonus)
            assertFalse("Eating must consume the purchased portion", harness.inventoryService.hasItem("orbital_glimmer_tonic"))
            harness.restAtVisibleStop()
            navigateLegalPath("orbital_executive_dock")
        }

        fun playWorld5(completionist: Boolean = false, alternate: Boolean = false, avatarBodyFirst: Boolean = false, avatarSeed: Int = 17, sweepOptionalCombat: Boolean = false) {
            assertTrue(harness.sessionStore.state.value.activeQuests.contains("w5_mq21"))
            if (exportProgressionSaves) harness.exportProgressionSave(4)
            if (harness.sessionStore.state.value.progressionPrototypeVersion == 1) {
                val crew = com.example.starborn.domain.leveling.CrewBuildPrototype
                val purchases = listOf("nova" to listOf(com.example.starborn.domain.leveling.NovaBuildPrototype.STEPS),
                    "zeke" to listOf(crew.COVER, crew.REINFORCED_HARNESS, crew.STEADY_COVER, crew.TRAINING_SESSION),
                    "orion" to listOf(crew.FIELD_RESILIENCE, crew.FIELD_TREATMENT, crew.TRIAGE, crew.CLEAR_FOCUS),
                    "gh0st" to listOf(crew.SCOPE, crew.STEADY_AIM, crew.EXECUTE, crew.QUICK_POSITION))
                purchases.forEach { (owner, ids) -> ids.forEach { harness.learnAtVisibleSkillTree(owner, it) } }
            } else {
                harness.learnAtVisibleSkillTree("nova", "nova_quiet_steps")
                harness.learnAtVisibleSkillTree("zeke", "zeke_motivational_speech")
            }
            prepareWorld5Supplies()
            performAction("w5_mq21_force_dock")
            assertFalse("Docking must wait for the real fighter victory", "ms_w5_forced_dock" in harness.sessionStore.state.value.completedMilestones)
            harness.playPublicEncounter("orbital_fighter")
            assertTrue("ms_w5_fighter_screen_broken" in harness.sessionStore.state.value.completedMilestones)
            performAction("w5_mq21_force_dock")
            performAction("w5_mq21_hack_airlock")
            navigateLegalPath("orbital_solarium")
            performAction("w5_mq22_cross_solarium_scene")
            finishDialogue("begin")
            assertTrue("ms_w5_solarium_crossed" in harness.sessionStore.state.value.completedMilestones)
            navigateLegalPath("orbital_grand_concourse")
            harness.playPublicEncounter("customs_screener")
            navigateLegalPath("orbital_security_hub")
            harness.playPublicEncounter("compliance_officer")
            navigateLegalPath("orbital_service_shaft")
            performAction("w5_mq22_traverse_shaft")
            if (completionist && alternate) {
                useNamedVerticalRoute("down", "orbital_server_farm")
                useNamedVerticalRoute("up", "orbital_service_shaft")
                useNamedVerticalRoute("down", "orbital_server_farm")
            }
            navigateLegalPath("orbital_server_farm")
            performAction("w5_mq22_access_mainframe")
            navigateLegalPath("deep_mainframe_nave")
            if (exportNarrativeReview) harness.exportNarrativeReviewSave(6)
            if (exportStoryReview) harness.exportStoryReviewSave(25)
            performAction("w5_mq22_find_thorne_scene")
            finishDialogueWithDeferredTask("w5_mq22", "find_thorne")
            if (completionist) completeVoidOptionalQuests(alternate)

            assertTrue(harness.sessionStore.state.value.activeQuests.contains("w5_mq23"))
            navigateLegalPath("orbital_server_farm")
            performAction("w5_mq23_navigate_maze")
            navigateLegalPath("deep_firewall_alpha")
            performAction("w5_mq23_firewall_alpha_console")
            finishDialogue("correct")
            navigateLegalPath("deep_firewall_beta")
            performAction("w5_mq23_firewall_beta_console")
            finishDialogue("correct")
            navigateLegalPath("deep_firewall_gamma")
            performAction("w5_mq23_firewall_gamma_console")
            finishDialogue("correct")
            assertTrue("Firewall controls alone must not complete the quest", "w5_mq23" in harness.sessionStore.state.value.activeQuests)
            navigateLegalPath("orbital_server_farm")
            harness.explorationVm.travel("east"); harness.settle()
            assertEquals("Anchor entry requires the actual Construct victory", "orbital_server_farm", harness.sessionStore.state.value.roomId)
            assertFalse(harness.sessionStore.state.value.roomStates["deep_anchor_chamber"]?.get("firewall_access_open") == true)
            harness.explorationVm.dismissBlockedPrompt(); harness.settle()
            navigateLegalPath("deep_firewall_gamma")
            if (exportProgressionSaves) harness.exportProgressionSave(5, "firewall_construct")
            harness.playPublicEncounter("firewall_construct")
            assertEquals(1, harness.inventoryService.snapshot()["zeke_quake_knuckles"])
            if (exportProgressionSaves) {
                harness.explorationVm.equipWeapon("zeke", "zeke_quake_knuckles")
                harness.settle()
                assertEquals("zeke_quake_knuckles", harness.sessionStore.state.value.equippedWeapons["zeke"])
            }
            assertTrue("w5_mq23 completed", harness.sessionStore.state.value.completedQuests.contains("w5_mq23"))
            assertTrue("w5_mq24 active", harness.sessionStore.state.value.activeQuests.contains("w5_mq24"))
            assertEquals(true, harness.sessionStore.state.value.roomStates["deep_anchor_chamber"]?.get("firewall_access_open"))
            if (completionist) {
                val clear = harness.sessionStore.state.value
                if (alternate) {
                    useNamedVerticalRoute("down", "deep_anchor_chamber")
                    useNamedVerticalRoute("up", "deep_firewall_gamma")
                }
                navigateLegalPath("orbital_customs_lounge"); harness.restAtVisibleStop()
                harness.saveSlot(8); harness.loadSlot(8)
                navigateLegalPath("orbital_server_farm")
                assertEquals("hub_10_deep_ring", harness.sessionStore.state.value.hubId)
                assertEquals(clear.playerXp, harness.sessionStore.state.value.playerXp)
                assertEquals(clear.inventory, harness.sessionStore.state.value.inventory)
                world3RewardObservations += "Ring return path passed: real Construct victory, walk up through SysAdmin Nest and Zero-G Junction to Customs, rest/save/reload, then walk back to the cleared Anchor entrance."
            }

            navigateLegalPath("deep_anchor_chamber")
            if (exportNarrativeReview) harness.exportNarrativeReviewSave(7)
            if (exportStoryReview) harness.exportStoryReviewSave(30)
            performAction("w5_mq24_find_elara_scene")
            finishDialogueWithDeferredTask("w5_mq24", "find_elara")
            performAction("w5_mq24_take_anchor")
            assertTrue("w5_mq24 completed", harness.sessionStore.state.value.completedQuests.contains("w5_mq24"))
            assertTrue("The Anchor acquired", (harness.sessionStore.state.value.inventory["anchor_relic"] ?: 0) >= 1)
            stasisStarts?.let { starts ->
                // The main route walks past the intended counter. Engage it on a separate earned copy.
                val earned = harness.sessionStore.state.value.copy(inventory = harness.inventoryService.snapshot())
                check(StasisTrial.STASIS in earned.unlockedSkills)
                val copy = ProductionCampaignHarness(File(saveDir, "anchor-copy"), testDispatcher, testScope, earned)
                try {
                    check("hk_droid" in copy.explorationVm.uiState.value.enemies)
                    copy.explorationVm.engageEnemy("hk_droid")
                    copy.settle()
                    val pending = copy.sessionStore.state.value
                    check(pending.pendingBattleJson.isNotBlank())
                    starts.add("hk_droid" to pending.copy(inventory = copy.inventoryService.snapshot()))
                } finally { copy.close() }
            }
            assertTrue("w5_mq25 active", harness.sessionStore.state.value.activeQuests.contains("w5_mq25"))

            navigateLegalPath("deep_throne_room")
            if (completionist) completeLateSide("w5_sq25", "deep_throne_room", "w5_sq25_open_armory", 550)
            if (exportStoryReview) harness.exportStoryReviewSave(26)
            performAction("w5_mq25_soloist_scene")
            assertFalse("Opening the scene cannot credit Witness the Soloist",
                "witness_soloist" in harness.sessionStore.state.value.questTasksCompleted["w5_mq25"].orEmpty())
            finishDialogue("correct")
            assertTrue("The scene's final beat credits Witness the Soloist",
                "witness_soloist" in harness.sessionStore.state.value.questTasksCompleted["w5_mq25"].orEmpty())
            navigateLegalPath("deep_tear")
            performAction("w5_mq25_enter_tear")
            assertEquals("The breach must wait for the Avatar victory", "deep_tear", harness.sessionStore.state.value.roomId)
            assertFalse("Uncleared breach must not unlock World 6", "ms_w6_access_unlocked" in harness.sessionStore.state.value.completedMilestones)
            if (exportProgressionSaves) harness.exportProgressionSave(6, "compliance_avatar")
            if (compareEarnedGear) harness.compareBossGear("compliance_avatar")
            // Optional diagnostic only. Keep the failed attempt and restore its actual pre-fight save.
            val retrySeed = linkCampaign?.avatarRetry
            val checkpoint = if (retrySeed != null) harness.saveSlot(6) else null
            try {
                harness.playPublicEncounter("compliance_avatar", seed = avatarSeed, preferChassis = avatarBodyFirst)
            } catch (failure: IllegalStateException) {
                if (checkpoint == null || retrySeed == null || linkCampaign?.encounters?.lastOrNull()?.get("outcome") != "Defeat" ||
                    failure.message?.startsWith("Public combat failed in deep_tear:") != true) throw failure
                assertEquals(checkpoint, harness.loadSlot(6))
                harness.playPublicEncounter("compliance_avatar", seed = retrySeed, preferChassis = avatarBodyFirst)
            }
            if (sweepOptionalCombat) {
                val ringRooms = harness.rooms.filter { it.backgroundImage.contains("/world_5/") && it.enemies.isNotEmpty() }
                for (room in ringRooms) {
                    navigateLegalPath(room.id)
                    // Resting between encounters can respawn regular enemies. Cover each
                    // enemy present on arrival once, while still checking persistent bosses.
                    val pendingEnemies = harness.explorationVm.uiState.value.enemies
                        .filterNot { it == "hk_droid" }.toMutableSet()
                    while (pendingEnemies.isNotEmpty()) {
                        val remaining = harness.explorationVm.uiState.value.enemies
                            .firstOrNull { it in pendingEnemies } ?: break
                        pendingEnemies.remove(remaining)
                        val beforeAp = harness.sessionStore.state.value.playerAp
                        harness.playPublicEncounter(remaining, seed = 41)
                        if (remaining == "boardroom_bailiff") {
                            val cleared = harness.saveSlot(9)
                            assertEquals("Bailiff awards 4 AP", beforeAp + 4, cleared.playerAp)
                            assertEquals(cleared, harness.loadSlot(9))
                        }
                        navigateLegalPath("orbital_customs_lounge")
                        harness.restAtVisibleStop()
                        navigateLegalPath(room.id)
                        if (remaining == "boardroom_bailiff") {
                            assertFalse("Bailiff stays defeated after reload and revisit",
                                "boardroom_bailiff" in harness.explorationVm.uiState.value.enemies)
                            assertEquals(beforeAp + 4, harness.sessionStore.state.value.playerAp)
                        }
                    }
                }
            }
            navigateLegalPath("orbital_customs_lounge")
            harness.sellAtVisibleShop("orbital_dispensary", "grav_boots", 1)
            val remainingCells = harness.sessionStore.state.value.inventory["power_cell"] ?: 0
            if (remainingCells > 0) harness.sellAtVisibleShop("orbital_dispensary", "power_cell", remainingCells)
            val medkitsToBuy = if (useProductionCrewRules) 10 else 7
            val tonicsToBuy = if (useProductionCrewRules) 2 else 3
            harness.buyAtVisibleShop("orbital_dispensary", "medkit_plus", medkitsToBuy)
            harness.buyAtVisibleShop("orbital_dispensary", "orbital_glimmer_tonic", tonicsToBuy)
            navigateLegalPath("deep_tear")
            performAction("w5_mq25_enter_tear")
            assertTrue("w5_mq25 completed", harness.sessionStore.state.value.completedQuests.contains("w5_mq25"))
            assertTrue("ms_w6_access_unlocked set", harness.sessionStore.state.value.completedMilestones.contains("ms_w6_access_unlocked"))
            assertEquals("source_campfire", harness.sessionStore.state.value.roomId)
        }

        fun playWorld6(completionist: Boolean = false, alternate: Boolean = false, ending: TuneWorldObservation? = null) {
            fun note(label: String) = ending?.checkpoint(label, harness.sessionStore.state.value,
                harness.cinematicCoordinator.state.value?.scene?.id)
            assertTrue(harness.sessionStore.state.value.activeQuests.contains("w6_mq26"))
            if (exportProgressionSaves) harness.exportProgressionSave(7)
            if (useProductionCrewRules) {
                // Spend earned late-game AP through the public tree before the Source fights.
                // The historical route's two-node build is not a crew campaign allocation.
                val nova = com.example.starborn.domain.leveling.NovaBuildPrototype
                listOf(nova.GROUNDED, nova.VENT, nova.BREAKER, nova.SEAM).forEach {
                    harness.learnAtVisibleSkillTree("nova", it)
                }
            }
            harness.explorationVm.useInventoryItem("orbital_glimmer_tonic")
            harness.settle()
            harness.restAtVisibleStop()
            val nightmares = listOf("source_zeke_review_loop" to "manager_projection",
                "source_gh0st_kill_suite" to "endless_war_echo", "source_orion_tide_well" to "silent_shore_wraith")
            for ((room, enemy) in if (alternate) nightmares.reversed() else nightmares) {
                navigateLegalPath(room); harness.playPublicEncounter(enemy)
                navigateLegalPath("source_campfire"); harness.restAtVisibleStop()
            }
            note("Before reunion")
            performAction("w6_mq26_reassemble")
            note("Reunion finished")
            if (completionist) completeSourceNightmareQuests(alternate)

            navigateLegalPath("source_echo_mines")
            navigateLegalPath("source_echo_patrol")
            performAction("w6_mq27_evade_manager_scene")
            finishDialogue("correct")

            navigateLegalPath("source_memory_bridge")
            performAction("w6_bridge_open")
            finishDialogue(if (alternate) "reach" else "brace")
            assertEquals(true, harness.sessionStore.state.value.roomStates["source_memory_bridge"]?.get("bridge_built"))
            assertTrue("build_bridge" in harness.sessionStore.state.value.questTasksCompleted["w6_mq28"].orEmpty())
            navigateLegalPath("source_memory_bridge_span")
            if (exportNarrativeReview) harness.exportNarrativeReviewSave(8)
            if (exportStoryReview) harness.exportStoryReviewSave(27)
            performAction("w6_mq28_final_banter_scene")
            finishDialogue("w6_mq28_final_banter_confirm")
            harness.explorationVm.useInventoryItem("orbital_glimmer_tonic")
            harness.settle()
            harness.restAtVisibleStop()
            navigateLegalPath("source_memory_threshold")
            performAction("w6_mq28_reach_singularity")

            assertTrue(harness.sessionStore.state.value.activeQuests.contains("w6_mq29"))
            navigateLegalPath("source_memory_stair")
            val revisions = listOf("jed", "astra", "foundry").let { if (alternate) it.reversed() else it }
            for ((index, revision) in revisions.withIndex()) {
                val action = "w6_mq29_refuse_${revision}_revision"
                val milestone = "ms_w6_refused_${revision}_revision"
                performAction("${action}_scene")
                assertFalse(milestone in harness.sessionStore.state.value.completedMilestones)
                if (index == 0) {
                    finishDialogue("${action}_leave")
                    assertFalse("Leaving a revision cannot count as refusing it",
                        milestone in harness.sessionStore.state.value.completedMilestones)
                    performAction("${action}_scene")
                }
                finishDialogue("${action}_confirm")
                assertTrue(milestone in harness.sessionStore.state.value.completedMilestones)
                if (index == 0) {
                    harness.saveSlot(8)
                    harness.loadSlot(8)
                    assertTrue(milestone in harness.sessionStore.state.value.completedMilestones)
                }
            }
            performAction("w6_mq29_climb_stair")
            if (completionist) completeSourceAscentQuests()
            navigateLegalPath("source_memory_fragments")
            harness.playPublicEncounter("source_shadow")
            navigateLegalPath("source_memory_bridge_span")
            harness.restAtVisibleStop()
            navigateLegalPath("source_spire_arena")
            if (exportProgressionSaves) harness.exportProgressionSave(8, "memory_leak")
            harness.playPublicEncounter("memory_leak")
            assertEquals(1, harness.inventoryService.snapshot()["sunder_seeds"])
            if (exportProgressionSaves) {
                harness.explorationVm.equipInventoryItem("snack", "sunder_seeds", "zeke")
                harness.settle()
                assertEquals("sunder_seeds", harness.sessionStore.state.value.equippedItems["zeke:snack"])
            }

            navigateLegalPath("source_center")
            assertTrue("w6_mq29 completed", harness.sessionStore.state.value.completedQuests.contains("w6_mq29"))
            assertTrue("w6_mq30 active", harness.sessionStore.state.value.activeQuests.contains("w6_mq30"))

            // Finale: Confront Vale, defeat Ascended Vale & Ascended God
            if (exportNarrativeReview) harness.exportNarrativeReviewSave(9)
            if (exportStoryReview) harness.exportStoryReviewSave(28)
            performAction("w6_mq30_confront_vale_scene")
            assertFalse("Vale's opening does not complete the confrontation",
                "confront_vale" in harness.sessionStore.state.value.questTasksCompleted["w6_mq30"].orEmpty())
            finishDialogue("correct")
            assertTrue("Nova's final answer completes the confrontation",
                "confront_vale" in harness.sessionStore.state.value.questTasksCompleted["w6_mq30"].orEmpty())
            val lockedTuning = harness.explorationVm.uiState.value.actions.single {
                it is com.example.starborn.domain.model.TuningPuzzleAction && it.puzzleId == "source_harmonic_focus"
            }
            harness.explorationVm.onActionSelected(lockedTuning)
            harness.settle()
            assertTrue("Final tuning must remain locked before both victories", harness.explorationVm.uiState.value.tuningPuzzle == null)
            assertFalse("Premature tuning must not complete the game", "ms_game_complete" in harness.sessionStore.state.value.completedMilestones)
            if (completionist) harness.verifyStarbornRewardEquipment()
            if (exportProgressionSaves) harness.exportProgressionSave(9, "ascended_vale")
            note("Focus locked")
            harness.playPublicEncounter("ascended_vale")
            note("Vale down")
            assertEquals("scene_w6_silence_rises", harness.cinematicCoordinator.state.value?.scene?.id)
            finishDialogue("correct")
            assertFalse("scene_w6_silence_rises" in harness.sessionStore.state.value.pendingEventCinematics)
            harness.explorationVm.onActionSelected(lockedTuning)
            harness.settle()
            assertTrue("Vale victory alone must not unlock final tuning", harness.explorationVm.uiState.value.tuningPuzzle == null)
            val interlude = harness.saveSlot(9)
            if (alternate) {
                // Simulate a save made at the former second-form arena.
                runBlocking {
                    harness.persistence.writeSlot(9, interlude.copy(roomId = "source_center_node_scale_03"))
                }
            }
            harness.loadSlot(9)
            if (alternate) performAction("w6_resume_silence_at_center")
            assertEquals(interlude.partyMemberHp, harness.sessionStore.state.value.partyMemberHp)
            assertEquals(interlude.inventory, harness.sessionStore.state.value.inventory)
            assertEquals(interlude.playerXp, harness.sessionStore.state.value.playerXp)
            assertEquals(interlude.playerAp, harness.sessionStore.state.value.playerAp)
            assertEquals(listOf("ascended_god"), harness.explorationVm.uiState.value.enemies)
            note("Interlude reload")
            if (compareEarnedBossChoices) harness.compareBossChoices("ascended_god")
            if (compareEarnedGear) harness.compareBossGear("ascended_god")
            harness.playPublicEncounter("ascended_god", seed = if (alternate) 41 else 17, preferChassis = alternate)
            val aftermath = requireNotNull(harness.cinematicCoordinator.state.value).scene
            note("Silence down")
            assertEquals("scene_w6_after_silence", aftermath.id)
            assertTrue("scene_w6_after_silence" in harness.sessionStore.state.value.pendingEventCinematics)
            if (alternate) {
                harness.saveSlot(9)
                harness.loadSlot(9)
                assertEquals(aftermath.id, harness.cinematicCoordinator.state.value?.scene?.id)
                harness.explorationVm.skipCinematic()
                harness.settle()
            } else {
                repeat(aftermath.steps.size) {
                    harness.explorationVm.advanceCinematic()
                    harness.settle()
                }
            }
            assertNull(harness.cinematicCoordinator.state.value)
            assertEquals("final_note", harness.sessionStore.state.value.questStageById["w6_mq30"])
            note("Focus available")
            if (exportNarrativeReview) harness.exportNarrativeReviewSave(10)
            if (exportStoryReview && !alternate) harness.exportStoryReviewSave(29)
            val finalTuning = harness.explorationVm.uiState.value.actions.single {
                it is com.example.starborn.domain.model.TuningPuzzleAction && it.puzzleId == "source_harmonic_focus"
            }
            harness.explorationVm.onActionSelected(finalTuning)
            harness.settle()
            val choir = requireNotNull(harness.explorationVm.uiState.value.tuningPuzzle)
            assertEquals("choir_lock", choir.presentation)
            harness.explorationVm.updateTuningSlider("entry", 1f)
            harness.explorationVm.updateTuningSlider("interval", 0f)
            harness.explorationVm.updateTuningSlider("breath", 1f)
            harness.explorationVm.submitTuningPuzzle()
            harness.settle()
            assertNotNull(harness.explorationVm.uiState.value.tuningPuzzle?.feedback)
            assertFalse("tune_world" in harness.sessionStore.state.value.questTasksCompleted["w6_mq30"].orEmpty())
            note("Wrong phrase")
            harness.explorationVm.updateTuningSlider("entry", 2f)
            harness.explorationVm.updateTuningSlider("interval", 1f)
            val beforeEnding = harness.sessionStore.state.value
            harness.explorationVm.submitTuningPuzzle()
            harness.settle()
            note("Correct phrase")
            if (completionist) {
                assertNotNull("Final note must be pending before credits", harness.cinematicCoordinator.state.value)
                assertEquals("Ending XP waits for completion", beforeEnding.playerXp, harness.sessionStore.state.value.playerXp)
                harness.saveSlot(8); harness.loadSlot(8)
                assertNotNull("Pending finale survives reload", harness.cinematicCoordinator.state.value)
            }
            while (harness.cinematicCoordinator.state.value != null) {
                val scene = requireNotNull(harness.cinematicCoordinator.state.value).scene
                if (ending == null) {
                    harness.explorationVm.skipCinematic()
                    harness.settle()
                } else {
                    repeat(scene.steps.size) {
                        if (harness.cinematicCoordinator.state.value?.scene?.id == scene.id) {
                            harness.explorationVm.advanceCinematic()
                            harness.settle()
                        }
                    }
                    check(harness.cinematicCoordinator.state.value?.scene?.id != scene.id)
                    note("Finished ${scene.id}")
                }
            }

            assertTrue("w6_mq30 completed", harness.sessionStore.state.value.completedQuests.contains("w6_mq30"))
            assertEquals("Finale pays exactly once", beforeEnding.playerXp + 3000, harness.sessionStore.state.value.playerXp)
            assertTrue("ms_credits_seen" in harness.sessionStore.state.value.completedMilestones)
        }
    }

    private inner class ProductionCampaignHarness(
        private val saveFolder: File,
        private val dispatcher: TestDispatcher,
        private val coroutineScope: CoroutineScope,
        initialState: GameSessionState? = null,
        private val prototypeBranch: String? = null,
        openingFade: Boolean = false
    ) {
        val moshi = MoshiProvider.instance
        private val reader = AssetJsonReader(DesktopAssetProvider(listOf(assets)), moshi)
        val worldDataSource = WorldAssetDataSource(reader)
        var missAudit: CampaignMissAudit? = null
        var controlHitTrial = ControlHitTrial.MATCH_ROLLS
        var openingTrial: AllyOpeningTrial? = null
        var smokePlan: String? = null
        val smokeAttacks by lazy { worldDataSource.loadSkills(1).filter { it.basePower > 0 &&
            !com.example.starborn.domain.combat.CombatElements.isHealing(it) }.map { it.id }.toSet() }
        val itemRepository = ItemRepository(ItemAssetDataSource(reader)).apply { load() }
        val questRepository = QuestRepository(QuestAssetDataSource(reader)).apply { load() }
        val milestoneRepository = MilestoneRepository(MilestoneAssetDataSource(reader)).apply { load() }
        val themeRepository = ThemeRepository(ThemeAssetDataSource(reader), ThemeStyleAssetDataSource(reader)).apply { load() }
        val craftingDataSource = CraftingAssetDataSource(reader)
        val cinematicDataSource = CinematicAssetDataSource(reader, moshi)
        val dialogueDataSource = DialogueAssetDataSource(reader)
        val eventDataSource = EventAssetDataSource(reader)

        val rooms = worldDataSource.loadRooms()
        val roomsById = rooms.associateBy { it.id }
        val hubNodes = worldDataSource.loadHubNodes()

        val sessionStore = GameSessionStore().apply {
            val base = initialState ?: com.example.starborn.domain.session.GameBootstrap.newGame(
                worldDataSource.loadCharacters(), itemRepository.allItems().toList()).let { bootstrapped ->
                bootstrapped.copy(
                    worldId = "world_1",
                    hubId = "hub_1_homestead",
                    roomId = "pit_nova_bunk",
                    progressionPrototypeVersion = if (prototypeBranch != null || useProductionCrewRules) 1 else 0,
                    playerId = "nova",
                    partyMembers = listOf("nova"),
                    unlockedSkills = setOf("nova_arc_tether"),
                    activeQuests = setOf("w1_mq01"),
                    trackedQuestId = "w1_mq01",
                    questStageById = mapOf("w1_mq01" to "wake_in_the_pit"),
                    inventory = if (useProductionCrewRules) bootstrapped.inventory else bootstrapped.inventory + mapOf("cryo_inductor" to 1, "scrap_metal" to 2)
                )
            }
            restore(base)
        }

        val inventoryService = InventoryService(itemRepository).apply {
            loadItems()
            restore(sessionStore.state.value.inventory)
        }
        // Match player-session publication; historical prepared fixtures keep their original wiring.
        private val productionInventoryBridge = if (useProductionCrewRules)
            com.example.starborn.domain.session.SessionInventoryBridge(sessionStore, inventoryService) else null
        val craftingService = CraftingService(craftingDataSource, inventoryService, sessionStore)
        val levelingData = requireNotNull(worldDataSource.loadLevelingData())
        val levelingManager = LevelingManager(levelingData)
        val progressionData = requireNotNull(worldDataSource.loadProgressionData())
        val xpAwarder = ExplorationXpAwarder(sessionStore, levelingManager, progressionData)
        val uiEventBus = UiEventBus()
        val promptManager = UIPromptManager()
        val questRuntimeManager = QuestRuntimeManager(questRepository, sessionStore, coroutineScope, uiEventBus)
        val milestoneManager = MilestoneRuntimeManager(
            milestoneRepository, sessionStore, promptManager, coroutineScope, sessionStore::applyCampaignMilestoneEffects
        )
        val environmentThemeManager = EnvironmentThemeManager(themeRepository)
        val cinematicService = CinematicService(cinematicDataSource)
        val cinematicCoordinator = CinematicCoordinator(cinematicService)
        val audioRouter = AudioRouter(AudioBindings())
        val voiceoverController = mock<VoiceoverController>()
        val shopRepository = ShopRepository(ShopAssetDataSource(reader)).apply { load() }
        val fishingService = FishingService(com.example.starborn.data.assets.FishingAssetDataSource(reader), inventoryService, kotlin.random.Random(42), sessionStore, craftingService)
        val encounterCoordinator = EncounterCoordinator()
        val userSettingsFlow = MutableStateFlow(UserSettings())
        val userSettingsStore = mock<UserSettingsStore> {
            on { settings } doReturn userSettingsFlow
        }
        val persistence = GameSessionPersistence(saveFolder)
        val saveRepository = mock<GameSaveRepository>()

        val rawEvents = eventDataSource.loadEvents()
        val rawDialogue = dialogueDataSource.loadDialogue()
        var dialogueTriggerListener: ((String) -> Boolean)? = null

        val dialogueService = DialogueService(
            rawDialogue,
            DialogueConditionEvaluator { cond -> conditionEvaluator(cond, sessionStore.state.value) },
            DialogueTriggerHandler { trig ->
                dialogueTriggerListener?.invoke(trig) ?: false
            }
        )

        val dispatcherProvider = object : DispatcherProvider {
            override val io = dispatcher
            override val default = dispatcher
            override val main = dispatcher
        }

        val explorationVm: ExplorationViewModel = ExplorationViewModel(
            worldAssets = worldDataSource,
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
            tutorialManager = TutorialRuntimeManager(sessionStore, promptManager, null, coroutineScope),
            promptManager = promptManager,
            fishingService = fishingService,
            saveRepository = saveRepository,
            encounterCoordinator = encounterCoordinator,
            userSettingsStore = userSettingsStore,
            eventDefinitions = rawEvents,
            bootstrapActions = if (openingFade) listOf("new_game_spawn_player_and_fade") else emptyList(),
            dispatchers = dispatcherProvider,
            telemetry = NoOpPlaytestTelemetry,
            dialogueTriggerBinder = { listener -> dialogueTriggerListener = listener }
        )

        val hubVm: HubViewModel = HubViewModel(
            worldAssets = worldDataSource,
            questRepository = questRepository,
            sessionStore = sessionStore,
            dispatchers = dispatcherProvider
        )

        init {
            settle()
        }

        private var lastPrototypeProbe: Triple<Int, Int, Set<String>>? = null
        fun settle() {
            dispatcher.scheduler.runCurrent()
            // Headless campaign runs acknowledge scripted room transitions in place of the UI.
            explorationVm.uiState.value.roomTransition?.takeIf { it.scriptedStyle != null }?.let {
                explorationVm.onScriptedTravelFinished(it.id)
                dispatcher.scheduler.runCurrent()
            }
            val branch = prototypeBranch
            val snapshot = sessionStore.state.value
            val probe = Triple(snapshot.playerAp, snapshot.purchasedSkillNodes.size, snapshot.completedMilestones)
            if (branch != null && probe != lastPrototypeProbe && snapshot.playerAp > 0) {
                explorationVm.openSkillTree("nova")
                dispatcher.scheduler.runCurrent()
                while (true) {
                    val next = explorationVm.uiState.value.skillTreeOverlay?.branches?.firstOrNull { it.title == branch }
                        ?.nodes?.firstOrNull { it.status.canPurchase } ?: break
                    explorationVm.unlockSkillNode(next.id)
                    dispatcher.scheduler.runCurrent()
                    check(next.id in sessionStore.state.value.purchasedSkillNodes)
                }
                explorationVm.closeSkillTreeOverlay()
                dispatcher.scheduler.runCurrent()
                lastPrototypeProbe = sessionStore.state.value.let { Triple(it.playerAp, it.purchasedSkillNodes.size, it.completedMilestones) }
            }
            if (recordSystemsAudit) systemsAudit.capture(explorationVm, sessionStore, inventoryService, craftingService, assistance.size, coroutineScope)
        }
        fun close() { productionInventoryBridge?.close() }

        fun saveSlot(slot: Int): GameSessionState = runBlocking {
            persistence.writeSlot(slot, sessionStore.state.value)
            requireNotNull(persistence.readSlot(slot))
        }

        fun loadSlot(slot: Int): GameSessionState = runBlocking {
            val loaded = requireNotNull(persistence.readSlot(slot))
            sessionStore.restore(loaded)
            inventoryService.restore(sessionStore.state.value.inventory)
            settle()
            loaded
        }

        fun findBfsPath(startRoomId: String, targetRoomId: String): List<Pair<String, String>>? {
            if (startRoomId == targetRoomId) return emptyList()
            val queue = ArrayDeque<Pair<String, List<Pair<String, String>>>>()
            queue.add(startRoomId to emptyList())
            val visited = mutableSetOf(startRoomId)

            while (queue.isNotEmpty()) {
                val (current, currentPath) = queue.removeFirst()
                if (current == targetRoomId) return currentPath
                val room = roomsById[current] ?: continue
                for ((dir, nextRoom) in room.connections) {
                    if ((current.startsWith("spire_") || current.startsWith("foundry_") || current.startsWith("orbital_") || current.startsWith("deep_") || current.startsWith("source_")) && dir !in setOf("north", "south", "east", "west")) continue
                    if (nextRoom !in visited && nextRoom in roomsById) {
                        visited.add(nextRoom)
                        queue.add(nextRoom to (currentPath + (dir to nextRoom)))
                    }
                }
            }
            return null
        }

        fun restAtVisibleStop() {
            val stop = explorationVm.uiState.value.actions.filterIsInstance<com.example.starborn.domain.model.RestStopAction>()
                .first { it.cookSource == null }
            val beforeRest = sessionStore.state.value
            explorationVm.onActionSelected(stop)
            settle()
            linkCampaign?.let { trace ->
                trace.rests.add(mapOf("room" to beforeRest.roomId.orEmpty(), "afterEncounters" to trace.encounters.size,
                    "before" to beforeRest.partyMemberHp, "after" to sessionStore.state.value.partyMemberHp))
            }
        }

        fun buyAtVisibleShop(shopId: String, itemId: String, quantity: Int) {
            val action = explorationVm.uiState.value.actions.filterIsInstance<com.example.starborn.domain.model.ShopAction>()
                .single { it.shopId == shopId }
            explorationVm.onActionSelected(action)
            settle()
            explorationVm.enterPendingShop()
            settle()
            com.example.starborn.feature.shop.ShopController(shopId, shopRepository, itemRepository, inventoryService, sessionStore, coroutineScope).use { shop ->
                val listing = shop.uiState.value.itemsForSale.single { it.id == itemId }
                val credits = sessionStore.state.value.playerCredits
                val owned = inventoryService.snapshot()[itemId] ?: 0
                assertTrue("Earned credits must cover supplies", credits >= listing.price * quantity)
                shop.buyItem(itemId, quantity)
                settle()
                assertEquals(owned + quantity, inventoryService.snapshot()[itemId])
                assertEquals(credits - listing.price * quantity, sessionStore.state.value.playerCredits)
                publicCombats += "shop=$shopId bought=$itemId quantity=$quantity cost=${listing.price * quantity} remainingCredits=${sessionStore.state.value.playerCredits}"
            }
        }

        val recordedApPurchases = linkedMapOf<String, Int>()
        fun learnAtVisibleSkillTree(characterId: String, nodeId: String) {
            explorationVm.openSkillTree(characterId)
            settle()
            val overlay = requireNotNull(explorationVm.uiState.value.skillTreeOverlay)
            val node = overlay.branches.flatMap { it.nodes }.single { it.id == nodeId }
            assertTrue("Earned AP must make $nodeId purchasable", node.status.canPurchase)
            val before = sessionStore.state.value.playerAp
            explorationVm.unlockSkillNode(nodeId)
            settle()
            assertTrue(nodeId in sessionStore.state.value.unlockedSkills || nodeId in sessionStore.state.value.purchasedSkillNodes)
            assertEquals(before - node.costAp, sessionStore.state.value.playerAp)
            recordedApPurchases[nodeId] = node.costAp
            explorationVm.closeSkillTreeOverlay()
            settle()
            publicCombats += "skillTree=$characterId purchased=$nodeId apSpent=${node.costAp} remainingAp=${sessionStore.state.value.playerAp}"
        }

        fun sellAtVisibleShop(shopId: String, itemId: String, quantity: Int) {
            val action = explorationVm.uiState.value.actions.filterIsInstance<com.example.starborn.domain.model.ShopAction>()
                .single { it.shopId == shopId }
            explorationVm.onActionSelected(action)
            settle()
            explorationVm.enterPendingShop()
            settle()
            com.example.starborn.feature.shop.ShopController(shopId, shopRepository, itemRepository, inventoryService, sessionStore, coroutineScope).use { shop ->
                val listing = shop.uiState.value.sellInventory.single { it.id == itemId }
                val sold = if (prototypeBranch != null || useProductionCrewRules) minOf(quantity, listing.quantity) else quantity
                assertTrue("Owned $itemId must be sellable (requested=$quantity, available=${listing.quantity})", listing.canSell && listing.quantity >= sold)
                val credits = sessionStore.state.value.playerCredits
                val owned = inventoryService.snapshot()[itemId] ?: 0
                shop.sellItem(itemId, sold)
                settle()
                assertEquals(owned - sold, inventoryService.snapshot()[itemId] ?: 0)
                assertEquals(credits + listing.price * sold, sessionStore.state.value.playerCredits)
                publicCombats += "shop=$shopId sold=$itemId quantity=$sold credits=${listing.price * sold} remainingCredits=${sessionStore.state.value.playerCredits}"
            }
        }

        fun verifyWorld3RewardEquipment() {
            // Compare the same earned checkpoint using ordinary equipment controls and save/load.
            explorationVm.equipInventoryItem("accessory", null, "orion")
            explorationVm.equipInventoryItem("accessory", null, "gh0st")
            explorationVm.equipInventoryMod("weapon_mod1", null, "nova")
            explorationVm.equipInventoryMod("weapon_mod2", null, "nova")
            settle()
            saveSlot(5)
            fun inspect(): Map<String, com.example.starborn.domain.combat.Combatant> {
                assertTrue("heavy_mech" in explorationVm.uiState.value.enemies)
                explorationVm.engageEnemy("heavy_mech"); settle()
                val descriptor = requireNotNull(moshi.adapter(com.example.starborn.domain.combat.EncounterDescriptor::class.java)
                    .fromJson(sessionStore.state.value.pendingBattleJson))
                val combat = publicCombat(descriptor.enemies.map { it.enemyId }, 17)
                try {
                    combat.onScreenReady()
                    assertTrue("Earned Intercept must appear in Gh0st's combat menu", combat.skillsForPlayer("gh0st").any { it.id == "gh0st_intercept" })
                    return requireNotNull(combat.combatState).combatants.mapValues { it.value.combatant }
                } finally { combat.close() }
            }
            val baseline = inspect()
            loadSlot(5)
            explorationVm.equipInventoryItem("accessory", "neon_band", "orion")
            explorationVm.equipInventoryItem("accessory", "phase_rounds", "gh0st")
            explorationVm.equipInventoryMod("weapon_mod1", "cyano_coolant_injector", "nova")
            settle()
            assertEquals("neon_band", sessionStore.state.value.equippedItems["orion:accessory"])
            assertEquals("phase_rounds", sessionStore.state.value.equippedItems["gh0st:accessory"])
            assertEquals("cyano_coolant_injector", sessionStore.state.value.equippedItems["nova:weapon_mod1"])
            saveSlot(5)
            val equipped = inspect()
            assertEquals(baseline.getValue("orion").stats.focus + 2, equipped.getValue("orion").stats.focus)
            assertEquals(baseline.getValue("orion").stats.critBonus + 5.0, equipped.getValue("orion").stats.critBonus, 0.001)
            assertEquals(baseline.getValue("gh0st").stats.agility + 3, equipped.getValue("gh0st").stats.agility)
            assertEquals(baseline.getValue("gh0st").stats.focus + 3, equipped.getValue("gh0st").stats.focus)
            assertEquals("Accessory must not promise a weapon conversion it does not supply", baseline.getValue("gh0st").weapon?.attack?.element,
                equipped.getValue("gh0st").weapon?.attack?.element)
            assertEquals(baseline.getValue("nova").stats.focus + 4, equipped.getValue("nova").stats.focus)
            assertEquals(baseline.getValue("nova").stats.accuracyBonus + 3.0, equipped.getValue("nova").stats.accuracyBonus, 0.001)
            assertEquals("freeze", equipped.getValue("nova").weapon?.attack?.element)
            assertEquals("freeze", equipped.getValue("nova").weapon?.statusOnHit)
            assertEquals(20.0, requireNotNull(equipped.getValue("nova").weapon).statusChance, 0.001)
            world3RewardObservations += "Equipment combat deltas passed: Neon Band Focus+2/Crit+5; Phase Rounds Agility+2/Focus+2; " +
                "Coolant Focus+4/Accuracy+3/Freeze element/20% freeze-on-hit; Phase weapon element=${equipped.getValue("gh0st").weapon?.attack?.element}"
            loadSlot(5) // Restore the pre-engagement save, keeping legally equipped rewards.
        }

        fun verifyStarbornRewardEquipment() {
            explorationVm.equipInventoryItem("accessory", null, "nova"); settle()
            saveSlot(5)
            fun inspect(): com.example.starborn.domain.combat.Combatant {
                explorationVm.engageEnemy("ascended_vale"); settle()
                val descriptor = requireNotNull(moshi.adapter(com.example.starborn.domain.combat.EncounterDescriptor::class.java)
                    .fromJson(sessionStore.state.value.pendingBattleJson))
                val combat = publicCombat(descriptor.enemies.map { it.enemyId }, 17)
                try { combat.onScreenReady(); return requireNotNull(combat.combatState).combatants.getValue("nova").combatant }
                finally { combat.close() }
            }
            val baseline = inspect(); loadSlot(5)
            explorationVm.equipInventoryItem("accessory", "starborn_mod", "nova"); settle()
            assertEquals("starborn_mod", sessionStore.state.value.equippedItems["nova:accessory"])
            saveSlot(5)
            val equipped = inspect()
            assertEquals(baseline.stats.strength + 5, equipped.stats.strength)
            assertEquals(baseline.stats.focus + 5, equipped.stats.focus)
            assertEquals(baseline.stats.luck + 3, equipped.stats.luck)
            assertEquals(baseline.stats.critBonus + 15.0, equipped.stats.critBonus, 0.001)
            assertEquals(baseline.weapon?.attack?.element, equipped.weapon?.attack?.element)
            loadSlot(5)
            world3RewardObservations += "Starborn earned accessory verified in actual combat setup: Strength+5, Focus+5, Luck+3, crit+15 percentage points; weapon element unchanged."
        }

        fun publicCombat(encounterIds: List<String>, seed: Int, tutorialsEnabled: Boolean = false): CombatViewModel {
            val registry = StatusRegistry(worldDataSource.loadStatuses())
            val engine = controlHitTrial.wrap(
                CombatEngine(statusRegistry = registry, random = kotlin.random.Random(seed)), registry)
            return CombatViewModel(
                worldAssets = worldDataSource,
                combatEngine = engine,
                statusRegistry = registry,
                sessionStore = sessionStore,
                inventoryService = inventoryService,
                itemCatalog = itemRepository,
                levelingManager = levelingManager,
                progressionData = progressionData,
                audioRouter = audioRouter,
                themeRepository = themeRepository,
                environmentThemeManager = environmentThemeManager,
                encounterCoordinator = encounterCoordinator,
                enemyIds = encounterIds,
                tutorialsEnabled = tutorialsEnabled,
                elapsedRealtime = { dispatcher.scheduler.currentTime },
                random = SeededCombatRandom(seed)
            )
        }

        fun exportProgressionSave(slot: Int, enemyId: String? = null) = runBlocking {
            val state = sessionStore.state.value
            check(state.pendingBattleJson.isBlank() && state.battleCheckpoint == null)
            check(state.pendingEventCinematics.isEmpty() && explorationVm.uiState.value.activeDialogue == null)
            if (enemyId != null) assertTrue(enemyId in explorationVm.uiState.value.enemies)
            val saves = GameSessionPersistence(File("build/reports/progression-review/slots").apply { mkdirs() })
            saves.writeSlot(slot, state)
            assertEquals(state, saves.readSlot(slot))
        }

        fun exportNarrativeReviewSave(slot: Int) = runBlocking {
            val state = sessionStore.state.value
            check(state.pendingBattleJson.isBlank() && state.battleCheckpoint == null)
            check(state.pendingEventCinematics.isEmpty() && explorationVm.uiState.value.activeDialogue == null)
            val saves = GameSessionPersistence(File("build/reports/narrative-review/slots").apply { mkdirs() })
            saves.writeSlot(slot, state)
            assertEquals(state, saves.readSlot(slot))
        }

        fun exportStoryReviewSave(slot: Int) = runBlocking {
            val state = sessionStore.state.value
            check(state.pendingBattleJson.isBlank() && state.pendingEventCinematics.isEmpty())
            check(explorationVm.uiState.value.activeDialogue == null)
            val saves = GameSessionPersistence(File("build/reports/story-review/slots").apply { mkdirs() })
            saves.writeSlot(slot, state)
            assertEquals(state, saves.readSlot(slot))
        }

        private fun combatReviewSaves(worldId: String) =
            GameSessionPersistence(File("build/reports/${worldId.replace("_", "")}-readiness/slots").apply { mkdirs() })

        fun exportSpireReviewSave(slot: Int, enemyId: String) = exportCombatReviewSave("world_3", slot, enemyId)

        fun exportCombatReviewSave(worldId: String, slot: Int, enemyId: String) = runBlocking {
            val state = sessionStore.state.value
            assertEquals(worldId, state.worldId)
            assertTrue(enemyId in explorationVm.uiState.value.enemies)
            assertTrue(state.pendingBattleJson.isBlank())
            assertNull(state.battleCheckpoint)
            val persistence = combatReviewSaves(worldId)
            persistence.writeSlot(slot, state)
            assertEquals(state, persistence.readSlot(slot))
        }

        fun loadCombatReviewSave(worldId: String, slot: Int) {
            val saved = runBlocking { requireNotNull(combatReviewSaves(worldId).readSlot(slot)) }
            runBlocking { persistence.writeSlot(slot, saved) }
            assertEquals(saved, loadSlot(slot))
        }

        fun compareBossGear(enemyId: String, pending: Boolean = false) {
            val checkpoint = saveSlot(10)
            for (seed in listOf(17, 41, 73)) for (useUpgrades in listOf(false, true)) {
                assertEquals(checkpoint, loadSlot(10))
                val before = sessionStore.state.value
                if (useUpgrades) {
                    if (enemyId == "the_iron_warden") {
                        assertTrue((before.inventory["stability_gyro"] ?: 0) > 0)
                        explorationVm.equipInventoryItem("accessory", "stability_gyro", "nova")
                        assertEquals("stability_gyro", sessionStore.state.value.equippedItems["nova:accessory"])
                    }
                    val weaponUpgrades = mapOf("nova" to "nova_laser_blaster", "zeke" to "zeke_quake_knuckles")
                    weaponUpgrades.filterValues { (before.inventory[it] ?: 0) > 0 }.forEach { (owner, item) ->
                        explorationVm.equipWeapon(owner, item)
                        assertEquals(item, sessionStore.state.value.equippedWeapons[owner])
                    }
                    if ((before.inventory["heat_liner"] ?: 0) > 0 && "heat_liner" !in before.equippedArmors.values) {
                        explorationVm.equipArmor("orion", "heat_liner")
                        assertEquals("heat_liner", sessionStore.state.value.equippedArmors["orion"])
                    }
                    val equipped = sessionStore.state.value
                    assertTrue(before.equippedWeapons != equipped.equippedWeapons ||
                        before.equippedItems != equipped.equippedItems || before.equippedArmors != equipped.equippedArmors)
                    assertEquals(before.inventory, equipped.inventory)
                    assertEquals(before.partyMemberHp, equipped.partyMemberHp)
                    assertEquals(before.purchasedSkillNodes, equipped.purchasedSkillNodes)
                }
                playPublicEncounter(enemyId, pending = pending, seed = seed, bossChoice = BossChoice.BASELINE,
                    gearLabel = if (useUpgrades) "upgrades" else "baseline")
            }
            assertEquals(checkpoint, loadSlot(10))
        }

        fun compareBossChoices(enemyId: String) {
            val checkpoint = saveSlot(10)
            assertTrue(checkpoint.pendingBattleJson.isBlank())
            fun combatInputs(state: GameSessionState) = state.copy(roomStates = state.roomStates.mapValues {
                it.value - "discovered"
            }.filterValues { it.isNotEmpty() })
            loadSlot(10)
            val restored = combatInputs(sessionStore.state.value)
            for (seed in listOf(17, 41, 73)) for (choice in BossChoice.entries) {
                assertEquals(checkpoint, loadSlot(10))
                assertEquals(restored, combatInputs(sessionStore.state.value))
                playPublicEncounter(enemyId, seed = seed, bossChoice = choice)
            }
            if (enemyId == "titan_walker_boss") {
                assertEquals(checkpoint, loadSlot(10))
                exportCombatReviewSave("world_4", 21, enemyId)
                for (seed in listOf(17, 41, 73)) for (response in SalvoResponse.entries) {
                    assertEquals(checkpoint, loadSlot(10))
                    playPublicEncounter(enemyId, seed = seed, salvoResponse = response)
                }
            }
            loadSlot(10)
            assertEquals(restored, combatInputs(sessionStore.state.value))
        }

        /** Only the first lock-on differs. All plans fall back to basic attacks
         * and heal the weakest ally below 35% with an earned medkit. */
        fun measureWarden(plan: WardenPlan, seed: Int, delayTicks: Int = 0, heal: Boolean = true): String {
            var readyAt = -1
            var firstLock = "unresolved"
            var target = ""
            var atLock = -1
            var firstLockCommands = 0
            val enemy = "the_iron_warden"
            val party = sessionStore.state.value.partyMembers
            val combat = publicCombat(listOf(enemy), seed)
            val order = if (plan == WardenPlan.WEDGE) listOf("nova", "zeke") else listOf("zeke", "nova")
            val response = plan in listOf(WardenPlan.VENT, WardenPlan.WEDGE, WardenPlan.LATE)
            var window = false
            var done = false
            var moves = 0
            var risks = 0
            try {
                combat.onScreenReady()
                for (tick in 0 until 4800) {
                    dispatcher.scheduler.advanceTimeBy(50)
                    dispatcher.scheduler.runCurrent()
                    if (combat.lungeActorId.value != null) combat.onLungeFinished(combat.lungeToken.value)
                    if (combat.missLungeActorId.value != null) combat.onMissLungeFinished(combat.missLungeToken.value)
                    val state = requireNotNull(combat.combatState)
                    if (state.outcome != null) break
                    if (combat.buildHint.value != null) combat.dismissBuildHint()
                    val pending = state.authored.preparations[enemy]
                    // The preparation is cleared before the queued attack lands. Keep
                    // watching until the next preparation instead of inferring a miss.
                    if (firstLock == "resolving") {
                        val shot = state.log.drop(atLock).filterIsInstance<CombatLogEntry.ActionQueued>()
                            .any { (it.action as? CombatAction.SkillUse)?.skillId == "triple_burst" }
                        if (shot) firstLock = "fired" else if (pending != null) firstLock = "unknown"
                    }
                    if (!window && pending?.skillId == "triple_burst") {
                        window = true
                        atLock = state.log.size
                        target = pending.targetIds.joinToString("+")
                    } else if (window && !done && pending?.skillId != "triple_burst") {
                        done = true
                        val entries = state.log.drop(atLock)
                        val interrupted = entries.filterIsInstance<CombatLogEntry.TurnSkipped>()
                            .any { it.actorId == enemy && "interrupted" in it.reason }
                        firstLock = when {
                            entries.filterIsInstance<CombatLogEntry.PassiveTriggered>().any { it.label == WardenLockOn.VENT } -> "vent"
                            entries.filterIsInstance<CombatLogEntry.ActionQueued>().any {
                                (it.action as? CombatAction.SkillUse)?.skillId == "triple_burst"
                            } -> "fired"
                            enemy in state.authored.phases -> "phase"
                            interrupted && state.combatants.getValue(enemy).breakTurns > 0 -> "break"
                            interrupted -> "interrupt"
                            else -> "resolving"
                        }
                    }
                    val lock = window && !done
                    if (lock && (plan == WardenPlan.MISS ||
                            (plan == WardenPlan.LATE && combat.atbMeters.value.getValue(enemy) < .90f))) continue
                    // Earn Tether before the warning, holding Zeke for the pair.
                    if (!window && response) {
                        if (combat.momentumFor("nova") == 0) {
                            combat.selectReadyPlayer("nova")
                            if (combat.awaitingAction.value == "nova") combat.playerAttack(enemy)
                        }
                        continue
                    }
                    // Wait before selecting a portrait. Selection itself freezes both gauges.
                    if (delayTicks > 0) {
                        if (party.none { (combat.atbMeters.value[it] ?: 0f) >= 1f }) {
                            readyAt = -1
                            continue
                        }
                        if (readyAt < 0) readyAt = tick
                        if (tick - readyAt < delayTicks) continue
                    }
                    val next = if (lock && response) order.getOrNull(moves) else null
                    if (next != null && state.combatants[next]?.isAlive == true) combat.selectReadyPlayer(next)
                    else party.forEach(combat::selectReadyPlayer)
                    val actor = combat.awaitingAction.value ?: continue
                    readyAt = -1
                    if (lock) firstLockCommands++
                    if (pending != null) risks++
                    val wounded = state.combatants.values.filter { it.combatant.id in party && it.isAlive }
                        .minByOrNull { it.hp.toDouble() / it.combatant.stats.maxHp }
                    val kit = combat.inventory.value.firstOrNull { it.item.id == "medkit" && it.quantity > 0 }
                    if (next == actor) {
                        val id = if (actor == "nova") "nova_arc_tether" else "zeke_shatter_blow"
                        val skill = combat.skillsForPlayer(actor).singleOrNull { it.id == id && combat.canUseSkill(actor, it) }
                        moves++
                        if (skill != null) {
                            combat.useSkill(skill, listOf(enemy))
                            continue
                        }
                    }
                    when {
                        lock && plan == WardenPlan.GUARD && actor in pending!!.targetIds -> combat.guard()
                        heal && wounded != null && wounded.hp * 100 < 35 * wounded.combatant.stats.maxHp && kit != null ->
                            combat.useItem(kit, wounded.combatant.id)
                        else -> combat.playerAttack(enemy)
                    }
                }
                val state = requireNotNull(combat.combatState)
                assertNotNull("Timeout seed=$seed plan=$plan", state.outcome)
                val log = state.log
                val actions = log.filterIsInstance<CombatLogEntry.ActionQueued>()
                val crew = actions.filter { it.actorId in party }
                val damage = log.filterIsInstance<CombatLogEntry.Damage>().filter { it.targetId in party }
                val healing = log.filterIsInstance<CombatLogEntry.Heal>().filter { it.targetId in party }
                val effects = log.filterIsInstance<CombatLogEntry.PassiveTriggered>()
                val vented = effects.count { it.label == WardenLockOn.VENT }
                val wedged = effects.count { it.label == WardenLockOn.WEDGE }
                val burst = log.indexOfFirst {
                    it is CombatLogEntry.ActionQueued && (it.action as? CombatAction.SkillUse)?.skillId == "triple_burst"
                }
                val burstDamage = if (burst < 0) 0 else log.drop(burst + 1)
                    .takeWhile { it !is CombatLogEntry.ActionQueued }
                    .filterIsInstance<CombatLogEntry.Damage>().filter { it.sourceId == enemy && it.targetId in party }
                    .sumOf { it.amount }
                val gap = log.indexOfFirst { it is CombatLogEntry.PassiveTriggered && it.label == WardenLockOn.WEDGE }
                val gapHit = if (gap < 0) 0 else log.drop(gap + 1)
                    .takeWhile { it !is CombatLogEntry.StatusExpired || it.targetId != enemy || it.statusId != "shield" }
                    .filterIsInstance<CombatLogEntry.Damage>()
                    .firstOrNull { it.sourceId in party && it.targetId == enemy && it.amount > 0 }?.amount ?: 0
                // Require a real decision on both versions of the same save. A critical
                // Stability break can legitimately interrupt a different seed before a wedge.
                assertTrue("Missing lock-on for $plan, seed $seed", window)
                when (plan) {
                    WardenPlan.VENT, WardenPlan.LATE -> assertEquals(1, vented)
                    WardenPlan.WEDGE -> {
                        // With vent intel Nova can bank two and break Stability before the wedge.
                        val intel = "ms_w1_warden_vent_intel" in sessionStore.state.value.completedMilestones
                        if (intel && seed != 101) {
                            assertEquals("break", firstLock)
                            assertEquals(0, wedged)
                        } else {
                            assertEquals(1, wedged)
                            assertTrue(burst >= 0 && gapHit > 0)
                        }
                    }
                    WardenPlan.GUARD -> assertTrue(crew.any { it.action is CombatAction.Defend })
                    WardenPlan.MISS -> assertTrue(burst >= 0 && vented + wedged == 0)
                    WardenPlan.ATTACK -> assertEquals(0, vented + wedged)
                }
                val commands = actions.joinToString(" ") {
                    val action = it.action
                    val id = (action as? CombatAction.SkillUse)?.skillId ?: action.javaClass.simpleName
                    "${it.actorId.first()}:$id"
                }
                return listOf(state.outcome!!::class.simpleName, crew.size,
                    crew.count { it.action !is CombatAction.BasicAttack }, risks,
                    damage.sumOf { it.amount }, healing.sumOf { it.amount }, damage.count { it.targetDefeated },
                    inventoryService.snapshot()["medkit"] ?: 0, inventoryService.snapshot()["ration_pack"] ?: 0,
                    vented, wedged, actions.count { (it.action as? CombatAction.SkillUse)?.skillId == "triple_burst" },
                    commands, burstDamage, gapHit, log.filterIsInstance<CombatLogEntry.TurnSkipped>()
                        .count { it.actorId == enemy && "interrupted" in it.reason },
                    firstLock, target, firstLockCommands, party.sumOf { state.combatants.getValue(it).hp }).joinToString(",")
            } finally { combat.close() }
        }

        fun checkWardenPressure() {
            val checkpoint = saveSlot(10)
            for (seed in listOf(17, 41, 73)) {
                assertEquals(checkpoint, loadSlot(10))
                playPublicEncounter("the_iron_warden", seed = seed, basicAttacksOnly = true)
            }
            assertEquals(checkpoint, loadSlot(10))
        }

        private fun measureMissileSalvo(combat: CombatViewModel, seed: Int, response: SalvoResponse): String {
            val titan = "titan_walker_boss"
            val crew = sessionStore.state.value.partyMembers
            val moves = mutableListOf<String>()
            var windowStart: Int? = null
            repeat(4800) {
                dispatcher.scheduler.advanceTimeBy(50)
                dispatcher.scheduler.runCurrent()
                if (combat.lungeActorId.value != null) combat.onLungeFinished(combat.lungeToken.value)
                if (combat.missLungeActorId.value != null) combat.onMissLungeFinished(combat.missLungeToken.value)
                val state = requireNotNull(combat.combatState)
                val pending = state.authored.preparations[titan]?.takeIf { it.skillId == "foundry_titan_salvo" }
                if (pending != null && windowStart == null) windowStart = state.log.size
                val start = windowStart ?: return@repeat
                if (pending == null) {
                    val log = state.log.drop(start)
                    val hit = log.filterIsInstance<CombatLogEntry.Damage>()
                        .filter { it.sourceId == titan && it.targetId in crew }
                    val resolution = log.filterIsInstance<CombatLogEntry.TurnSkipped>()
                        .filter { it.actorId == titan }.map { it.reason }
                    val fired = log.filterIsInstance<CombatLogEntry.ActionQueued>().any {
                        (it.action as? CombatAction.SkillUse)?.skillId == "foundry_titan_salvo"
                    }
                    if (fired && hit.isEmpty()) return@repeat
                    val damage = hit.sumOf { it.amount }
                    val prevented = hit.sumOf { it.guardDamagePrevented }
                    val battery = state.combatants.getValue("titan_missile_battery")
                    assertTrue("The crew must have a chance to respond", moves.isNotEmpty())
                    when (response) {
                        SalvoResponse.INTERRUPT -> {
                            assertFalse("Disabling the battery must stop Missile Salvo", fired)
                            assertTrue(resolution.any { it.endsWith(" interrupted") })
                            assertEquals(0, damage)
                            assertTrue("Titan owes the crew a recovery turn", titan in state.authored.recovery)
                            val position = state.authored.cyclePositions.getValue(titan)
                            repeat(400) {
                                if (titan in requireNotNull(combat.combatState).authored.recovery) {
                                    crew.forEach(combat::selectReadyPlayer)
                                    if (combat.awaitingAction.value != null) combat.guard()
                                    dispatcher.scheduler.advanceTimeBy(50)
                                    dispatcher.scheduler.runCurrent()
                                    combat.lungeActorId.value?.let { combat.onLungeFinished(combat.lungeToken.value) }
                                    combat.missLungeActorId.value?.let { combat.onMissLungeFinished(combat.missLungeToken.value) }
                                }
                            }
                            val recovered = requireNotNull(combat.combatState)
                            assertFalse("Titan must spend the earned recovery turn", titan in recovered.authored.recovery)
                            assertTrue(recovered.log.drop(state.log.size).filterIsInstance<CombatLogEntry.TurnSkipped>()
                                .any { it.actorId == titan && it.reason == "Recovering after interruption" })
                            assertEquals("Recovery should consume the next scheduled cooldown",
                                position + 1, recovered.authored.cyclePositions.getValue(titan))
                        }
                        SalvoResponse.GUARD -> {
                            assertTrue("Guard should leave the salvo intact and absorb damage", fired && prevented > 0)
                            assertTrue("Guard should absorb most of the salvo", prevented > damage)
                        }
                        SalvoResponse.CHASSIS -> {
                            assertEquals("Chassis attacks must leave the battery intact", battery.combatant.stats.maxHp, battery.hp)
                            assertTrue("Ignoring the battery should let the salvo hit the crew", fired && damage > 0)
                            assertEquals(0, prevented)
                        }
                    }
                    return "SALVO seed=$seed response=$response moves=$moves fired=$fired " +
                        "damage=$damage prevented=$prevented resolution=$resolution"
                }
                crew.forEach(combat::selectReadyPlayer)
                val actor = combat.awaitingAction.value ?: return@repeat
                if (response == SalvoResponse.GUARD) {
                    moves += "$actor:guard"
                    combat.guard()
                } else {
                    val target = if (response == SalvoResponse.INTERRUPT) pending.sourceId else titan
                    val skill = combat.skillsForPlayer(actor).filter {
                        combat.canUseSkill(actor, it) && combat.targetRequirementFor(it) == TargetRequirement.ENEMY
                    }.maxByOrNull { it.basePower }
                    moves += "$actor:${skill?.id ?: "attack"}"
                    if (skill != null) combat.useSkill(skill, listOf(target)) else combat.playerAttack(target)
                }
            }
            error("No resolved Missile Salvo for seed $seed and $response")
        }

        fun playPublicEncounter(
            enemyId: String, retreat: Boolean = false, pending: Boolean = false, seed: Int = 17,
            verifyIntercept: Boolean = false, preferChassis: Boolean = false, bossChoice: BossChoice? = null,
            gearLabel: String? = null, basicAttacksOnly: Boolean = false, salvoResponse: SalvoResponse? = null,
            stasis: StasisTrial? = null, isolatedShore: Boolean = false,
            smokeReplay: SmokeGuardTrial? = null
        ) {
            val room = requireNotNull(sessionStore.state.value.roomId)
            if (!pending && enemyId in setOf("the_iron_warden", "stalker_vine", "shard_hound")) {
                val snapshot=sessionStore.state.value
                assertTrue("Review checkpoint must precede battle entry",snapshot.pendingBattleJson.isBlank())
                File("build/reports/focused-combat-checkpoints/source-$enemyId.json").apply {
                    parentFile!!.mkdirs();writeText(moshi.adapter(GameSessionState::class.java).toJson(snapshot))
                }
            }
            if (!pending) {
                assertTrue("Enemy must be present before engagement in $room", enemyId in explorationVm.uiState.value.enemies)
                explorationVm.engageEnemy(enemyId)
                settle()
                if (enemyId == "the_iron_warden" &&
                    "survive_warden_intro" !in sessionStore.state.value.questTasksCompleted["w1_mq05"].orEmpty()) {
                    assertEquals("warden_boss_intro_1", explorationVm.uiState.value.activeDialogue?.line?.id)
                    explorationVm.engageEnemy(enemyId)
                    settle()
                    for (lineId in listOf("warden_boss_intro_1", "warden_boss_intro_2", "zeke_w1_warden_stand", "warden_boss_intro_3")) {
                        assertEquals(lineId, explorationVm.uiState.value.activeDialogue?.line?.id)
                        assertTrue("Combat should wait until the last line closes", sessionStore.state.value.pendingBattleJson.isBlank())
                        explorationVm.advanceDialogue()
                        settle()
                    }
                    assertNull(explorationVm.uiState.value.activeDialogue)
                    assertTrue("w1_mq05_warden_confronted" in sessionStore.state.value.completedEvents)
                }
            }
            val descriptor = requireNotNull(moshi.adapter(com.example.starborn.domain.combat.EncounterDescriptor::class.java)
                .fromJson(sessionStore.state.value.pendingBattleJson))
            // A pending replay bypasses engageEnemy. Restore its authored overrides and extra drops too.
            if (stasis != null || isolatedShore || smokeReplay != null) encounterCoordinator.setPendingEncounter(descriptor)
            val ownsSmoke = com.example.starborn.domain.combat.NovaWeaponUpgrades.SMOKE in sessionStore.state.value.unlockedSkills
            if (smokePlan == "idle" && ownsSmoke && !retreat)
                smokeStarts += enemyId to sessionStore.state.value.copy(inventory = inventoryService.snapshot())
            val smoke = smokeReplay ?: smokePlan?.takeIf { it in SmokeGuardTrial.plans && ownsSmoke }
                ?.let { SmokeGuardTrial(it, smokeAttacks) }
            if (!isolatedShore && enemyId == "silent_shore_wraith" && System.getenv("CONTROL_HIT_TRIAL") == "shore") {
                check(shoreArrival == null)
                shoreArrival = sessionStore.state.value.copy(inventory = inventoryService.snapshot())
            }
            val encounterIds = descriptor.enemies.map { it.enemyId }
            assertTrue("Public encounter must include $enemyId", enemyId in encounterIds)
            val previousOpMode = com.example.starborn.domain.combat.CombatPlaytestBridge.isOpMode
            if (playerCheckpointCombatAssist) {
                com.example.starborn.domain.combat.CombatPlaytestBridge.isOpMode = true
                assistance += "Temporary combat assistance: $room / $enemyId"
            }
            val zekeAtCheckpoint = room == "launch_checkpoint" && "zeke" in sessionStore.state.value.partyMembers
            val trace = linkCampaign
            val fightSeed = when {
                trace == null -> seed
                missAudit?.varyOpening == true -> trace.seed
                "nova_link" !in sessionStore.state.value.unlockedSkills -> seed
                trace.avatarRetry != null && trace.encounters.lastOrNull()?.get("outcome") == "Defeat" -> seed
                else -> trace.seed
            }
            if (stasisStarts != null && StasisTrial.STASIS in sessionStore.state.value.unlockedSkills) {
                stasisStarts?.add(enemyId to sessionStore.state.value.copy(inventory = inventoryService.snapshot()))
            }
            trace?.begin(sessionStore.state.value, inventoryService.snapshot(), enemyId, fightSeed)
            val started = dispatcher.scheduler.currentTime
            val audit = if (stasis != null && System.getenv("CONTROL_AUDIT") == "1")
                ControlAudit(StatusRegistry(worldDataSource.loadStatuses())) else null
            val combat = publicCombat(encounterIds, fightSeed, tutorialsEnabled = zekeAtCheckpoint)
            try {
                combat.onScreenReady()
                if (zekeAtCheckpoint) {
                    dispatcher.scheduler.advanceTimeBy(60)
                    dispatcher.scheduler.runCurrent()
                    assertEquals("tut_zeke_first_turn", combat.buildHint.value?.key)
                    assertEquals(1f, combat.atbMeters.value.getValue("zeke"), 0f)
                    assertTrue(combat.atbMeters.value.filterKeys { it != "zeke" }.values.all { it < 1f })
                    combat.dismissBuildHint()
                    combat.selectReadyPlayer("zeke")
                    assertEquals("zeke", combat.awaitingAction.value)
                    assertTrue(combat.onCombatTutorialCommand("Abilities"))
                    assertEquals("tut_zeke_shatter_blow", combat.buildHint.value?.key)
                    combat.dismissBuildHint()
                    val shatterBlow = combat.skillsForPlayer("zeke").single { it.id == "zeke_shatter_blow" }
                    openingTrial?.begin(combat, requireNotNull(combat.combatState), "zeke")
                    combat.useSkill(shatterBlow, listOf(enemyId))
                    assertTrue(combat.onCombatTutorialCommand("Abilities"))
                    assertNull(combat.buildHint.value)
                }
                progressionRoute?.let { route ->
                    val snapshot = sessionStore.state.value
                    val upgrades = combat.combatState?.combatants?.get("nova")?.combatant?.talents
                        .orEmpty().intersect(NovaWeaponUpgrades.ids)
                    if ("nova" in snapshot.partyMembers) {
                        assertEquals("Earned upgrades in $room", snapshot.unlockedSkills.intersect(NovaWeaponUpgrades.ids), upgrades)
                        assertEquals("Lens ownership in $room", NovaWeaponUpgrades.SCAN in snapshot.unlockedSkills,
                            NovaWeaponUpgrades.SCAN in combat.combatState!!.combatants.getValue("nova").combatant.talents)
                        assertEquals("Bridge ownership in $room", NovaWeaponUpgrades.LINK in snapshot.unlockedSkills,
                            NovaWeaponUpgrades.LINK in combat.combatState!!.combatants.getValue("nova").combatant.talents)
                        assertTrue(combat.skillsForPlayer("nova").none { it.id in NovaWeaponUpgrades.combatPassives })
                    }
                    if (enemyId == "compliance_avatar" || enemyId == "ascended_god" || NovaWeaponUpgrades.REND in upgrades) {
                        focusStarts?.add(EarnedFight(route, snapshot.copy(inventory = inventoryService.snapshot()), encounterIds))
                    }
                    progressionRows += linkedMapOf(
                        "novaAttackUpgrades" to upgrades.sorted(),
                        "route" to route,
                        "world" to snapshot.worldId,
                        "room" to room,
                        "enemy" to enemyId,
                        "levels" to snapshot.partyMemberLevels,
                        "unspentAp" to snapshot.playerAp,
                        "purchases" to snapshot.purchasedSkillNodes,
                        "capstonesOpen" to ("ms_w4_mq20_complete" in snapshot.completedMilestones),
                        "credits" to snapshot.playerCredits,
                        "inventory" to snapshot.inventory,
                        "weapons" to snapshot.equippedWeapons,
                        "armor" to snapshot.equippedArmors,
                        "otherGear" to snapshot.equippedItems,
                        "schematics" to snapshot.learnedSchematics.toList().sorted(),
                        "abilities" to snapshot.partyMembers.associateWith { id -> combat.skillsForPlayer(id).map { it.id } }
                    )
                }
                File("build/reports/campaign-systems/encounter-$enemyId-before.txt").apply {
                    requireNotNull(parentFile).mkdirs()
                    val snapshot = sessionStore.state.value
                    writeText("room=$room enemies=$encounterIds credits=${snapshot.playerCredits}\ninventory=${snapshot.inventory}\nweapons=${snapshot.equippedWeapons}\narmor=${snapshot.equippedArmors}\nhp=${snapshot.partyMemberHp}\nskills=${snapshot.partyMembers.associateWith { combat.skillsForPlayer(it).map { s -> s.id } }}\nmeal=${snapshot.activeMealBuff}\nstats=${combat.combatState?.combatants?.mapValues { it.value.combatant.stats }}\n")
                }
                assertEquals(room, combat.encounterRoomId)
                if (enemyId == "faulted_loader") {
                    assertEquals("Authored HP and vitality overrides must reach combat", com.example.starborn.domain.combat.CombatFormulas.maxHp(155, 2),
                        requireNotNull(combat.combatState).combatants.values.single { it.combatant.side == com.example.starborn.domain.combat.CombatSide.ENEMY }.hp)
                }
                if (salvoResponse != null) {
                    publicCombats += measureMissileSalvo(combat, seed, salvoResponse)
                    return
                }
                var interceptUsed = false
                var choiceActions = 0
                for (tick in 0 until 4800) {
                    audit?.resolve(combat)
                    openingTrial?.resolve(requireNotNull(combat.combatState))
                    trace?.resolve(requireNotNull(combat.combatState))
                    dispatcher.scheduler.advanceTimeBy(50)
                    dispatcher.scheduler.runCurrent()
                    if (combat.lungeActorId.value != null) combat.onLungeFinished(combat.lungeToken.value)
                    if (combat.missLungeActorId.value != null) combat.onMissLungeFinished(combat.missLungeToken.value)
                    val state = requireNotNull(combat.combatState)
                    if (state.outcome != null) break
                    if (combat.buildHint.value != null) combat.dismissBuildHint()
                    sessionStore.state.value.partyMembers.forEach(combat::selectReadyPlayer)
                    if (combat.awaitingAction.value != null) {
                        openingTrial?.begin(combat, state, requireNotNull(combat.awaitingAction.value))
                        if (retreat) {
                            combat.attemptRetreat()
                            continue
                        }
                        val actor = requireNotNull(combat.awaitingAction.value)
                        audit?.begin(state, actor)
                        missAudit?.decision(combat, state, actor)
                        trace?.command(state, actor)
                        val active = state.combatants.getValue(actor)
                        val livingEnemies = state.combatants.values.filter { it.combatant.side == com.example.starborn.domain.combat.CombatSide.ENEMY && it.isAlive }
                        if (basicAttacksOnly) {
                            combat.playerAttack(enemyId)
                            continue
                        }
                        if (bossChoice != null && bossChoice != BossChoice.BASELINE) {
                            val preparation = state.authored.preparations.values.firstOrNull()
                            val skillIds = when {
                                bossChoice == BossChoice.GUARD && preparation?.targetIds?.contains(actor) == true -> {
                                    combat.guard()
                                    choiceActions++
                                    continue
                                }
                                bossChoice == BossChoice.FIELD_PATCH && actor == "orion" -> listOf("orion_stasis_stitch")
                                bossChoice == BossChoice.INTERRUPT && preparation != null -> when (actor) {
                                    "nova" -> listOf("nova_breaker_bolt", "nova_arc_tether")
                                    "gh0st" -> listOf("gh0st_system_crash")
                                    else -> emptyList()
                                }
                                else -> emptyList()
                            }
                            val targetId = when (bossChoice) {
                                BossChoice.FIELD_PATCH -> state.combatants.values.filter {
                                    it.combatant.id in sessionStore.state.value.partyMembers && it.isAlive &&
                                        it.hp < it.combatant.stats.maxHp * .8
                                }.minByOrNull { it.hp.toDouble() / it.combatant.stats.maxHp }?.combatant?.id
                                BossChoice.INTERRUPT -> preparation?.sourceId
                                else -> null
                            }
                            val available = combat.skillsForPlayer(actor).filter { combat.canUseSkill(actor, it) }
                            val skill = skillIds.firstNotNullOfOrNull { id -> available.firstOrNull { it.id == id } }
                            if (skill != null && targetId != null) {
                                combat.useSkill(skill, listOf(targetId))
                                choiceActions++
                                continue
                            }
                        }
                        if (verifyIntercept && actor == "gh0st" && !interceptUsed) {
                            val intercept = combat.skillsForPlayer(actor).single { it.id == "gh0st_intercept" }
                            if (combat.canUseSkill(actor, intercept)) {
                                combat.useSkill(intercept)
                                interceptUsed = true
                                continue
                            }
                        }
                        val controlId = when {
                            (room.startsWith("orbital") || room.startsWith("deep") || room.startsWith("source")) && actor == "orion" && livingEnemies.any { enemy -> enemy.statusEffects.none { it.id == "weak" } } -> "orion_disruption_pulse"
                            else -> null
                        }
                        val control = combat.skillsForPlayer(actor).firstOrNull { it.id == controlId && combat.canUseSkill(actor, it) }
                        if (control != null) {
                            combat.useSkill(control)
                            continue
                        }
                        val injuredAllies = state.combatants.values.count {
                            it.combatant.side == com.example.starborn.domain.combat.CombatSide.PLAYER && it.isAlive && it.hp < it.combatant.stats.maxHp * .7
                        }
                        val supportId = when {
                            actor == "orion" && active.hp < active.combatant.stats.maxHp * .8 && active.statusEffects.none { it.id == "regen" } -> "orion_nano_repair"
                            actor == "zeke" && active.statusEffects.none { it.id == "guard" } -> "zeke_bulwark_stance"
                            else -> null
                        }
                        val support = combat.skillsForPlayer(actor).firstOrNull { it.id == supportId && combat.canUseSkill(actor, it) }
                        val wounded = state.combatants.values.filter {
                            it.combatant.side == com.example.starborn.domain.combat.CombatSide.PLAYER && it.isAlive &&
                                it.hp < it.combatant.stats.maxHp * .65
                        }.minByOrNull { it.hp.toDouble() / it.combatant.stats.maxHp }
                        val partyHealing = if (injuredAllies >= 2) {
                            combat.inventory.value.firstOrNull {
                                it.quantity > 0 && (it.item.effect?.restoreHp ?: 0) > 0 &&
                                    it.item.effect?.target?.trim()?.lowercase() == "party" &&
                                    it.item.type.equals("consumable", ignoreCase = true)
                            }
                        } else null
                        val healing = partyHealing ?: combat.inventory.value.filter {
                            it.quantity > 0 && (it.item.effect?.restoreHp ?: 0) > 0 &&
                                it.item.type.equals("consumable", ignoreCase = true)
                        }.maxByOrNull { it.item.effect?.restoreHp ?: 0 }
                        if (actor == "orion" && wounded != null && partyHealing == null) {
                            val recovery = combat.skillsForPlayer(actor).firstOrNull {
                                it.id in setOf("orion_field_treatment", "orion_stasis_stitch") && combat.canUseSkill(actor, it)
                            }
                            if (recovery != null) {
                                combat.useSkill(recovery, listOf(wounded.combatant.id))
                                continue
                            }
                        }
                        val canFinishLastEnemy = livingEnemies.size == 1 && livingEnemies.single().hp <= 35
                        val shouldHeal = !canFinishLastEnemy && wounded != null && healing != null &&
                            (actor != "gh0st" || wounded.combatant.id == "gh0st" || partyHealing != null)
                        if (shouldHeal && healing != null && wounded != null) {
                            val healTarget = if (healing.item.effect?.target?.trim()?.lowercase() == "party") null else wounded.combatant.id
                            combat.useItem(healing, healTarget)
                            continue
                        } else if (support != null) {
                            combat.useSkill(support)
                            continue
                        }
                        val target = if (preferChassis) enemyId else if (room.startsWith("source")) {
                            state.combatants.values.filter { it.combatant.side == com.example.starborn.domain.combat.CombatSide.ENEMY && it.isAlive }
                                .minBy { (if (it.statusEffects.any { s -> s.id in setOf("stun", "freeze") }) 500 else 0) + it.hp - it.combatant.stats.speed }.combatant.id
                        } else {
                            state.combatants.values.filter { it.combatant.side == com.example.starborn.domain.combat.CombatSide.ENEMY && it.isAlive }
                                .minBy { it.hp }.combatant.id
                        }
                        if (actor == "nova" && smoke?.choose(combat, state) == true) continue
                        if (actor == "nova" && stasis?.choose(combat, state, target) == true) continue
                        if ((prototypeBranch != null || useProductionCrewRules) && actor == "nova") {
                            val useAreaAttack = !preferChassis && livingEnemies.size > 1
                            val preferred = if (useAreaAttack) "nova_scatter_charge" else "nova_breaker_bolt"
                            val move = combat.skillsForPlayer(actor).firstOrNull { it.id == preferred && combat.canUseSkill(actor, it) }
                            if (move != null) {
                                combat.useSkill(move, if (useAreaAttack) livingEnemies.map { it.combatant.id } else listOf(target))
                                prototypeSkillsUsed += preferred
                                continue
                            }
                        }
                        val availableSkills = combat.skillsForPlayer(actor).filter {
                            (!preferChassis || combat.targetRequirementFor(it) ==
                                com.example.starborn.feature.combat.viewmodel.TargetRequirement.ENEMY) &&
                            (it.id in setOf("nova_arc_tether", "nova_blast_wave", "nova_hydraulic_kick", "zeke_shatter_blow", "orion_prism_lance", "gh0st_headshot") ||
                                ((room.startsWith("orbital") || room.startsWith("deep") || room.startsWith("source")) && it.id in setOf("nova_cryo_vent", "zeke_overload_fists", "gh0st_system_crash", "gh0st_venom_edge")) ||
                                (room.startsWith("source") && it.id == "source_art_stasis")) && combat.canUseSkill(actor, it)
                        }
                        val controlPriorities = if (livingEnemies.size > 1) listOf("nova_blast_wave", "source_art_stasis")
                            else listOf("source_art_stasis", "nova_blast_wave")
                        val priorities = controlPriorities + listOf("gh0st_system_crash", "nova_cryo_vent", "zeke_overload_fists", "gh0st_venom_edge", "nova_arc_tether", "zeke_shatter_blow", "gh0st_headshot", "orion_prism_lance")
                        val skill = if (room.startsWith("orbital") || room.startsWith("deep") || room.startsWith("source")) availableSkills.minByOrNull {
                            val idx = priorities.indexOf(it.id)
                            if (idx >= 0) idx else 999
                        } else availableSkills.maxByOrNull { it.basePower }
                        if (skill != null) {
                            if (openingTrial?.replaceAttack(state, actor, target, skill.id) == true) {
                                combat.playerAttack(target)
                                continue
                            }
                            if (combat.targetRequirementFor(skill) == com.example.starborn.feature.combat.viewmodel.TargetRequirement.NONE) {
                                combat.useSkill(skill)
                                val newEntries = requireNotNull(combat.combatState).log.drop(state.log.size)
                                val queued = newEntries
                                    .filterIsInstance<com.example.starborn.domain.combat.CombatLogEntry.ActionQueued>()
                                    .mapNotNull { it.action as? com.example.starborn.domain.combat.CombatAction.SkillUse }
                                    .firstOrNull { it.actorId == actor && it.skillId == skill.id }
                                if (queued == null) {
                                    assertTrue("Missing cast must be explained by an actual skipped turn", newEntries.any {
                                        it is com.example.starborn.domain.combat.CombatLogEntry.TurnSkipped && it.actorId == actor
                                    })
                                } else {
                                    assertEquals("Area attacks must use all living enemies", state.combatants.values.filter {
                                        it.combatant.side == com.example.starborn.domain.combat.CombatSide.ENEMY && it.isAlive
                                    }.map { it.combatant.id }.toSet(), queued.targetIds.toSet())
                                }
                            } else {
                                val skillTarget = if (skill.id == "source_art_stasis" && livingEnemies.size > 1) {
                                    livingEnemies.maxByOrNull { it.combatant.stats.strength }?.combatant?.id ?: target
                                } else target
                                combat.useSkill(skill, listOf(skillTarget))
                            }
                        } else combat.playerAttack(target)
                    }
                }
                val state = requireNotNull(combat.combatState)
                trace?.finish(state, sessionStore.state.value.partyMembers, inventoryService.snapshot(),
                    dispatcher.scheduler.currentTime - started)
                openingTrial?.finish(state)
                missAudit?.record(state, sessionStore.state.value, requireNotNull(trace).encounters.last())
                if (smoke != null) {
                    val rows = requireNotNull(trace).encounters
                    rows[rows.lastIndex] = rows.last() + smoke.report(state)
                    if (smokeReplay != null) return
                }
                if (isolatedShore) return
                if (stasis != null) {
                    val rows = requireNotNull(trace).encounters
                    rows[rows.lastIndex] = rows.last() + stasis.report(state)
                    if (audit != null) rows[rows.lastIndex] = rows.last() + ("control" to audit.results(combat))
                    return
                }
                if (bossChoice != null) {
                    val crew = sessionStore.state.value.partyMembers
                    val actions = state.log.filterIsInstance<CombatLogEntry.ActionQueued>().filter { it.actorId in crew }
                    val damage = state.log.filterIsInstance<CombatLogEntry.Damage>().filter { it.targetId in crew }.sumOf { it.amount }
                    val healing = state.log.filterIsInstance<CombatLogEntry.Heal>().filter { it.targetId in crew }.sumOf { it.amount }
                    val interrupts = state.log.filterIsInstance<CombatLogEntry.TurnSkipped>().count { it.reason.endsWith(" interrupted") }
                    val knockouts = crew.count { state.combatants[it]?.isAlive == false }
                    val items = actions.count { it.action is com.example.starborn.domain.combat.CombatAction.ItemUse }
                    val outcome = state.outcome?.javaClass?.simpleName ?: "timeout"
                    val policyLabel = if (gearLabel == null) "CHOICE" else "GEAR"
                    publicCombats += "$policyLabel boss=$enemyId seed=$fightSeed policy=${gearLabel ?: bossChoice} outcome=$outcome actions=${actions.size} overrides=$choiceActions damage=$damage heal=$healing items=$items interrupts=$interrupts knockouts=$knockouts"
                    return
                }
                if (retreat) {
                    assertEquals("Optional encounter must retreat through public command", com.example.starborn.domain.combat.CombatOutcome.Retreat, state.outcome)
                    explorationVm.onCombatRetreat(combat.encounterEnemyIds)
                    settle()
                    if (!pending) assertTrue("Retreat must preserve the undefeated enemy", enemyId in explorationVm.uiState.value.enemies)
                    assertTrue("Retreat must release the pending battle", sessionStore.state.value.pendingBattleJson.isBlank())
                    trace?.settled(sessionStore.state.value, inventoryService.snapshot())
                    publicCombats += "room=$room enemy=$enemyId seed=$fightSeed outcome=retreat; enemy remains undefeated"
                    return
                }
                val victory = state.outcome as? com.example.starborn.domain.combat.CombatOutcome.Victory
                    ?: error("Public combat failed in $room: ${state.outcome}; log=\n${state.log.joinToString("\n")}")
                assertTrue("Victory must include real damage", state.log.any { it is com.example.starborn.domain.combat.CombatLogEntry.Damage && it.amount > 0 })
                if (zekeAtCheckpoint) {
                    val opening = state.log.filterIsInstance<CombatLogEntry.ActionQueued>().first()
                    assertEquals("zeke", opening.actorId)
                    assertEquals("zeke_shatter_blow", (opening.action as com.example.starborn.domain.combat.CombatAction.SkillUse).skillId)
                    assertTrue(state.log.filterIsInstance<CombatLogEntry.StatusApplied>().any { it.statusId == "weak" })
                }
                if (enemyId == "the_iron_warden") {
                    val actions = state.log.filterIsInstance<CombatLogEntry.ActionQueued>()
                    val wardenActions = actions.filter { it.actorId == enemyId }
                    val skills = wardenActions.mapNotNull { (it.action as? com.example.starborn.domain.combat.CombatAction.SkillUse)?.skillId }
                    val duo = state.combatants.containsKey("zeke")
                    val wardenDamage = state.log.filterIsInstance<CombatLogEntry.Damage>()
                        .filter { it.sourceId == enemyId && it.targetId in listOf("nova", "zeke") }.sumOf { it.amount }
                    if (duo) {
                        assertTrue("Zeke should act against the Warden", actions.any { it.actorId == "zeke" })
                        assertTrue("The Warden should use his shield against the duo: $skills", "iron_warden_riot_shield" in skills)
                        val beats = state.log.filterIsInstance<CombatLogEntry.TurnSkipped>().filter { it.actorId == enemyId }
                        assertTrue("The Warden should telegraph an attack: $skills, $beats", beats.any { it.reason.startsWith("Preparing ") })
                        assertTrue("The Warden should enter his second phase: $skills, $beats", enemyId in state.authored.phases)
                        if (basicAttacksOnly) {
                            assertTrue("Basic attacks alone should leave the crew exposed: $skills, damage=$wardenDamage", wardenDamage >= 25)
                            publicCombats += "Warden basic attacks seed=$fightSeed: encountered $wardenDamage damage"
                            return
                        }
                    }
                    publicCombats += "Warden duo=$duo: crew actions=${actions.filter { it.actorId in listOf("nova", "zeke") }.groupingBy { it.actorId }.eachCount()}, Warden skills=$skills, damage to crew=$wardenDamage"
                }
                val reward = victory.rewards
                val usedItems = state.log.filterIsInstance<com.example.starborn.domain.combat.CombatLogEntry.ActionQueued>()
                    .mapNotNull { (it.action as? com.example.starborn.domain.combat.CombatAction.ItemUse)?.itemId }
                    .groupingBy { it }.eachCount()
                if (verifyIntercept) {
                    assertTrue("Earned Intercept must execute in actual combat", interceptUsed)
                    assertTrue(state.log.filterIsInstance<com.example.starborn.domain.combat.CombatLogEntry.StatusApplied>()
                        .any { it.targetId == "gh0st" && it.statusId == "guard" })
                    world3RewardObservations += "Intercept executed in earned rooftop combat; Guard applied to Gh0st."
                }
                val knockedOut = state.combatants.values.filter { it.combatant.side == com.example.starborn.domain.combat.CombatSide.PLAYER && !it.isAlive }
                    .map { it.combatant.id }
                publicCombats += "room=$room enemies=$encounterIds seed=$fightSeed damageEvents=${state.log.count { it is com.example.starborn.domain.combat.CombatLogEntry.Damage }} xp=${reward.xp} ap=${reward.ap} credits=${reward.credits} persistedHp=${sessionStore.state.value.partyMemberHp} knockedOut=$knockedOut usedItems=$usedItems"
                val guaranteedDrop = when (room) {
                    "foundry_conveyor_belt" -> "wiring_bundle" to 1
                    "sector9_wilds_nest" -> "ion_poppers" to 1
                    "spire_exec_lounge_scale_05" -> "circuit_board" to 1
                    "spire_landing_pad_scale_01" -> "wiring_bundle" to 1
                    "spire_landing_pad_scale_03" -> "ration_pack" to 2
                    else -> null
                }
                guaranteedDrop?.let { (item, count) ->
                    assertTrue("Preserve $item at $room", reward.drops.any { it.itemId == item && it.quantity >= count })
                }
                if (enemyId == "administrator_boss") {
                    assertEquals(490, reward.xp)
                    assertEquals(340, reward.credits)
                    assertEquals(2, reward.ap)
                    assertTrue(reward.drops.any { it.itemId == "power_cell" && it.quantity >= 2 })
                    assertTrue((state.authored.reservesUsed["administrator_boss"] ?: 0) <= 3)
                    assertTrue(state.combatants.values.none { it.isAlive && it.combatant.side == com.example.starborn.domain.combat.CombatSide.ENEMY })
                }
                if (enemyId == "titan_walker_boss") {
                    assertEquals(listOf(enemyId), combat.encounterEnemyIds)
                    assertEquals(600, reward.xp)
                    assertEquals(400, reward.credits)
                    assertEquals(3, reward.ap)
                    assertEquals(listOf(com.example.starborn.domain.combat.LootDrop("power_cell", 3)), reward.drops)
                    if (preferChassis) {
                        val defeatedParts = state.log.filterIsInstance<com.example.starborn.domain.combat.CombatLogEntry.Damage>()
                            .map { it.targetId }.filter { it.startsWith("titan_") && it != enemyId }
                        assertTrue("Chassis strategy must leave at least one system untouched", defeatedParts.distinct().size < 4)
                    }
                    File("build/reports/world4-readiness/$enemyId-$fightSeed-combat.txt").apply {
                        parentFile!!.mkdirs()
                        writeText(publicCombats.last() + "\n" + state.log.joinToString("\n") + "\nOutcome: ${state.outcome}\n")
                    }
                }
                if (room.startsWith("spire_")) File("build/reports/world3-readiness/$room-$enemyId-$fightSeed-combat.txt").apply {
                    parentFile!!.mkdirs()
                    writeText(state.log.joinToString("\n") + "\nOutcome: ${state.outcome}\n")
                }
                if (room.startsWith("sector9_")) File("build/reports/world2-authored/$enemyId-$fightSeed-combat.txt").apply {
                    parentFile!!.mkdirs();writeText(state.log.joinToString("\n")+"\nOutcome: ${state.outcome}\n")
                }
                if (room == "source_memory_fragments" || room == "source_spire_arena") {
                    File("build/reports/world6-authored/$enemyId-$fightSeed-combat.txt").apply {
                        parentFile!!.mkdirs()
                        writeText(state.log.joinToString("\n") + "\nOutcome: ${state.outcome}\n")
                    }
                }
                explorationVm.onCombatVictory(CombatResultPayload(
                    outcome = CombatResultPayload.Outcome.VICTORY,
                    enemyIds = combat.encounterEnemyIds,
                    roomId = combat.encounterRoomId,
                    sourcePartyId = descriptor.sourcePartyId,
                    rewardXp = reward.xp, rewardAp = reward.ap, rewardCredits = reward.credits,
                    rewardItems = reward.drops.associate { it.itemId to it.quantity }
                ))
                settle()
                trace?.settled(sessionStore.state.value, inventoryService.snapshot())
            } finally {
                combat.close()
                com.example.starborn.domain.combat.CombatPlaytestBridge.isOpMode = previousOpMode
            }
        }

        private fun conditionEvaluator(raw: String?, state: GameSessionState): Boolean =
            com.example.starborn.domain.dialogue.isDialogueConditionMet(raw, state, inventoryService)

    }
}
