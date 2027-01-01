package com.example.starborn.domain.playtest

import com.example.starborn.core.DispatcherProvider
import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.*
import com.example.starborn.data.local.UserSettings
import com.example.starborn.data.local.UserSettingsStore
import com.example.starborn.data.repository.*
import com.example.starborn.domain.audio.AudioBindings
import com.example.starborn.domain.audio.AudioRouter
import com.example.starborn.domain.audio.VoiceoverController
import com.example.starborn.domain.cinematic.CinematicCoordinator
import com.example.starborn.domain.cinematic.CinematicService
import com.example.starborn.domain.combat.*
import com.example.starborn.domain.crafting.CraftingService
import com.example.starborn.domain.dialogue.DialogueConditionEvaluator
import com.example.starborn.domain.dialogue.DialogueService
import com.example.starborn.domain.dialogue.DialogueTriggerHandler
import com.example.starborn.domain.dialogue.isDialogueConditionMet
import com.example.starborn.domain.fishing.FishingService
import com.example.starborn.domain.inventory.InventoryService
import com.example.starborn.domain.leveling.CrewBuildPrototype
import com.example.starborn.domain.leveling.LevelingManager
import com.example.starborn.domain.leveling.NovaBuildPrototype
import com.example.starborn.domain.milestone.MilestoneRuntimeManager
import com.example.starborn.domain.model.GenericAction
import com.example.starborn.domain.model.RestStopAction
import com.example.starborn.domain.model.ToggleAction
import com.example.starborn.domain.model.TuningPuzzleAction
import com.example.starborn.domain.model.actionKey
import com.example.starborn.domain.prompt.UIPromptManager
import com.example.starborn.domain.quest.QuestRuntimeManager
import com.example.starborn.domain.session.*
import com.example.starborn.domain.telemetry.NoOpPlaytestTelemetry
import com.example.starborn.domain.theme.EnvironmentThemeManager
import com.example.starborn.domain.tutorial.TutorialRuntimeManager
import com.example.starborn.feature.combat.viewmodel.CombatController
import com.example.starborn.feature.combat.viewmodel.TargetRequirement
import com.example.starborn.feature.crafting.CraftingController
import com.example.starborn.feature.exploration.viewmodel.ExplorationController
import com.example.starborn.feature.exploration.viewmodel.MenuTab
import com.example.starborn.feature.hub.viewmodel.HubController
import com.example.starborn.navigation.CombatResultPayload
import com.example.starborn.ui.events.UiEventBus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.util.ArrayDeque
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class World1CombatAuditTest {

    private val root = if (File("app/src/main/assets").exists()) File(".") else File("..")
    private val assetsDir = File(root, "app/src/main/assets")
    private val moshi = MoshiProvider.instance
    internal val testDispatcher = StandardTestDispatcher()
    private lateinit var testScope: CoroutineScope
    private lateinit var saveDir: File

    enum class AuditPolicy {
        BASIC_NO_HEAL,
        BASIC_HEAL,
        BASIC_DELAY_1500,
        BASIC_DELAY_3000,
        DEFENSIVE,
        GREEDY_SKILLS,
        COORDINATED,
        SINGLE_TARGET_NO_BLAST,
        FOCUS_DAMPENER_FIRST,
        WARDEN_VENT,
        WARDEN_WEDGE,
        WARDEN_GUARD,
        WARDEN_MISS,
        WARDEN_VENT_DELAY_3000,
        WARDEN_WEDGE_DELAY_3000,
        WARDEN_GUARD_DELAY_3000
    }

    data class EncounterCheckpoint(
        val id: String,
        val route: String,
        val roomId: String,
        val triggerEnemyId: String,
        val state: GameSessionState,
        val wardenPendingAfterTalk: Boolean = false
    )

    data class FightMetrics(
        val checkpointId: String,
        val buildLabel: String,
        val policy: AuditPolicy,
        val seed: Int,
        val victory: Boolean,
        val durationSec: Double,
        val playerActions: Int,
        val enemyActions: Int,
        val damageTaken: Int,
        val damagePrevented: Int,
        val healAmount: Int,
        val knockouts: Int,
        val medkitsUsed: Int,
        val rationsUsed: Int,
        val enemyGuardInstances: Int,
        val playerGuardBreaks: Int,
        val enemyStabilityBreaks: Int,
        val weaknessHits: Int,
        val resistedHits: Int,
        val brittleApplied: Int,
        val brittlePhysicalHits: Int,
        val openingsCreated: Int,
        val openingsConsumed: Int,
        val wardenVents: Int,
        val wardenWedges: Int,
        val wardenBurstsFired: Int,
        val firstLockOutcome: String
    )

    @Before
    fun setUp() {
        CombatPlaytestBridge.reset()
        Dispatchers.setMain(testDispatcher)
        testScope = CoroutineScope(SupervisorJob() + testDispatcher)
        saveDir = File(System.getProperty("java.io.tmpdir"), "starborn-w1-audit-${System.nanoTime()}").apply { mkdirs() }
    }

    @After
    fun tearDown() {
        testScope.cancel()
        Dispatchers.resetMain()
        saveDir.deleteRecursively()
    }

    @Test
    fun captureWorld1CombatAuditMatrix() {
        val tag = System.getenv("W1_AUDIT_TAG") ?: "current"
        val outDir = File(root, "build/reports/world1-combat-audit").apply { mkdirs() }
        val checkpoints = mutableListOf<EncounterCheckpoint>()
        val partySnapshots = mutableListOf<String>()

        // 1. Collect Main-Route Earned Checkpoints
        Harness().use { h ->
            checkpoints += collectMainRouteCheckpoints(h, partySnapshots)
        }

        // 2. Collect Completionist + Optional + Roaming Earned Checkpoints
        Harness().use { h ->
            checkpoints += collectCompletionistCheckpoints(h, partySnapshots)
        }

        val allMetrics = mutableListOf<FightMetrics>()
        val seeds = (1..20).toList()

        // 3. Simulate all encounter/build/policy/seed combinations using a single shared Harness
        Harness().use { simHarness ->
            checkpoints.forEach { cp ->
                val policies = when (cp.triggerEnemyId) {
                    "the_iron_warden" -> listOf(
                        AuditPolicy.BASIC_NO_HEAL,
                        AuditPolicy.BASIC_DELAY_1500,
                        AuditPolicy.BASIC_DELAY_3000,
                        AuditPolicy.BASIC_HEAL,
                        AuditPolicy.WARDEN_GUARD,
                        AuditPolicy.WARDEN_VENT,
                        AuditPolicy.WARDEN_WEDGE,
                        AuditPolicy.WARDEN_MISS,
                        AuditPolicy.WARDEN_VENT_DELAY_3000,
                        AuditPolicy.WARDEN_WEDGE_DELAY_3000,
                        AuditPolicy.WARDEN_GUARD_DELAY_3000
                    )
                    "acoustic_bulwark" -> if (cp.roomId == "launch_lift") {
                        listOf(
                            AuditPolicy.BASIC_NO_HEAL,
                            AuditPolicy.DEFENSIVE,
                            AuditPolicy.SINGLE_TARGET_NO_BLAST,
                            AuditPolicy.COORDINATED,
                            AuditPolicy.BASIC_DELAY_1500
                        )
                    } else {
                        listOf(
                            AuditPolicy.BASIC_NO_HEAL,
                            AuditPolicy.DEFENSIVE,
                            AuditPolicy.GREEDY_SKILLS,
                            AuditPolicy.COORDINATED,
                            AuditPolicy.BASIC_DELAY_1500
                        )
                    }
                    "dominion_dampener" -> if (cp.roomId == "launch_checkpoint") {
                        listOf(
                            AuditPolicy.BASIC_NO_HEAL,
                            AuditPolicy.DEFENSIVE,
                            AuditPolicy.FOCUS_DAMPENER_FIRST,
                            AuditPolicy.COORDINATED,
                            AuditPolicy.GREEDY_SKILLS
                        )
                    } else {
                        listOf(
                            AuditPolicy.BASIC_NO_HEAL,
                            AuditPolicy.DEFENSIVE,
                            AuditPolicy.GREEDY_SKILLS,
                            AuditPolicy.COORDINATED
                        )
                    }
                    else -> listOf(
                        AuditPolicy.BASIC_NO_HEAL,
                        AuditPolicy.BASIC_HEAL,
                        AuditPolicy.DEFENSIVE,
                        AuditPolicy.GREEDY_SKILLS,
                        AuditPolicy.COORDINATED,
                        AuditPolicy.BASIC_DELAY_1500
                    )
                }

                // Default earned state (0 AP spent, default gear)
                val baseEngaged = prepareEngagedEncounter(simHarness, cp, cp.state)
                policies.forEach { policy ->
                    seeds.forEach { seed ->
                        allMetrics += simulateEncounter(simHarness, cp, "unspent_base", baseEngaged.first, baseEngaged.second, policy, seed)
                    }
                }

                // Talent & Gear Build Comparisons on key mid/late/optional encounters
                if (cp.id in setOf("03_echo_borers", "opt03_riot_control_post", "opt04_pressure_hauler", "04_cargo_lift", "05_launch_checkpoint", "06_iron_warden_main", "06_iron_warden_comp")) {
                    val buildVariants = buildLoadoutVariants(cp)
                    val buildPolicies = if (cp.triggerEnemyId == "the_iron_warden") {
                        listOf(AuditPolicy.BASIC_NO_HEAL, AuditPolicy.BASIC_DELAY_1500, AuditPolicy.WARDEN_VENT, AuditPolicy.WARDEN_WEDGE, AuditPolicy.WARDEN_GUARD)
                    } else {
                        listOf(AuditPolicy.BASIC_NO_HEAL, AuditPolicy.COORDINATED)
                    }
                    buildVariants.forEach { (buildLabel, variantState) ->
                        val variantEngaged = prepareEngagedEncounter(simHarness, cp, variantState)
                        buildPolicies.forEach { policy ->
                            seeds.forEach { seed ->
                                allMetrics += simulateEncounter(simHarness, cp, buildLabel, variantEngaged.first, variantEngaged.second, policy, seed)
                            }
                        }
                    }
                }
            }
        }

        // Write raw CSV
        val csvFile = File(outDir, "$tag-fights.csv")
        csvFile.bufferedWriter().use { w ->
            w.appendLine("checkpoint,build,policy,seed,victory,durationSec,playerActions,enemyActions,damageTaken,damagePrevented,healAmount,knockouts,medkitsUsed,rationsUsed,enemyGuardInstances,playerGuardBreaks,enemyStabilityBreaks,weaknessHits,resistedHits,brittleApplied,brittlePhysicalHits,openingsCreated,openingsConsumed,wardenVents,wardenWedges,wardenBursts,firstLock")
            allMetrics.forEach { m ->
                w.appendLine(listOf(
                    m.checkpointId, m.buildLabel, m.policy, m.seed, m.victory,
                    "%.2f".format(Locale.US, m.durationSec), m.playerActions, m.enemyActions,
                    m.damageTaken, m.damagePrevented, m.healAmount, m.knockouts,
                    m.medkitsUsed, m.rationsUsed, m.enemyGuardInstances, m.playerGuardBreaks,
                    m.enemyStabilityBreaks, m.weaknessHits, m.resistedHits,
                    m.brittleApplied, m.brittlePhysicalHits, m.openingsCreated, m.openingsConsumed,
                    m.wardenVents, m.wardenWedges, m.wardenBurstsFired, m.firstLockOutcome
                ).joinToString(","))
            }
        }

        // Write aggregated Markdown summary
        val mdFile = File(outDir, "$tag-summary.md")
        mdFile.bufferedWriter().use { w ->
            w.appendLine("# World 1 Combat Audit Summary ($tag)")
            w.appendLine()
            w.appendLine("## Earned Pre-Encounter Snapshots")
            partySnapshots.forEach { w.appendLine("- $it") }
            w.appendLine()
            w.appendLine("## Aggregated Encounter Matrix (20 seeds per row)")
            w.appendLine("| Checkpoint | Build | Policy | Wins | Dur(s) | P.Act | E.Act | DmgIn | Prev | KOs | Kits | E.Guard | G.Brk | S.Brk | Weak | Res | Brit→Phys | Open(C/U) | W.Vent/Wedge/Burst |")
            w.appendLine("|---|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---|---|")
            allMetrics.groupBy { Triple(it.checkpointId, it.buildLabel, it.policy) }.forEach { (key, rows) ->
                val n = rows.size.toDouble()
                w.appendLine(
                    "| ${key.first} | ${key.second} | ${key.third} | ${rows.count { it.victory }}/${rows.size} | " +
                        "%.1f | %.1f | %.1f | %.1f | %.1f | %d | %.2f | %.2f | %.2f | %.2f | %.2f | %.2f | %.2f/%.2f | %.1f/%.1f | %d/%d/%d |".format(
                            Locale.US,
                            rows.sumOf { it.durationSec } / n,
                            rows.sumOf { it.playerActions } / n,
                            rows.sumOf { it.enemyActions } / n,
                            rows.sumOf { it.damageTaken } / n,
                            rows.sumOf { it.damagePrevented } / n,
                            rows.sumOf { it.knockouts },
                            rows.sumOf { it.medkitsUsed } / n,
                            rows.sumOf { it.enemyGuardInstances } / n,
                            rows.sumOf { it.playerGuardBreaks } / n,
                            rows.sumOf { it.enemyStabilityBreaks } / n,
                            rows.sumOf { it.weaknessHits } / n,
                            rows.sumOf { it.resistedHits } / n,
                            rows.sumOf { it.brittleApplied } / n,
                            rows.sumOf { it.brittlePhysicalHits } / n,
                            rows.sumOf { it.openingsCreated } / n,
                            rows.sumOf { it.openingsConsumed } / n,
                            rows.sumOf { it.wardenVents },
                            rows.sumOf { it.wardenWedges },
                            rows.sumOf { it.wardenBurstsFired }
                        )
                )
            }
        }
        assertTrue(checkpoints.size >= 13)
        // Catch the two regressions that prompted this pass without pinning exact damage rolls.
        val main = allMetrics.filter { it.checkpointId == "06_iron_warden_main" && it.buildLabel == "unspent_base" }
            .groupBy { it.policy }
        fun damage(policy: AuditPolicy) = main.getValue(policy).map { it.damageTaken }.average()
        val basic = damage(AuditPolicy.BASIC_NO_HEAL)
        for (response in listOf(AuditPolicy.WARDEN_VENT, AuditPolicy.WARDEN_WEDGE, AuditPolicy.WARDEN_GUARD)) {
            assertTrue("$response should reduce incoming damage versus immediate attacks", damage(response) < basic)
        }
        val slow = main.getValue(AuditPolicy.BASIC_DELAY_3000)
        assertTrue("Three-second inputs should retain at least the pre-handoff 16/20 wins", slow.count { it.victory } >= 16)
        val slowVent = main.getValue(AuditPolicy.WARDEN_VENT_DELAY_3000)
        assertTrue("The protected opening must allow deliberate interrupts without healing",
            slowVent.count { it.firstLockOutcome == "vent" && it.victory && it.healAmount == 0 } >= 16)
        assertTrue("Waiting to read the warning should still reward Vent",
            damage(AuditPolicy.WARDEN_VENT_DELAY_3000) < damage(AuditPolicy.BASIC_DELAY_3000))
    }

    private fun buildLoadoutVariants(cp: EncounterCheckpoint): List<Pair<String, GameSessionState>> {
        val variants = mutableListOf<Pair<String, GameSessionState>>()
        Harness(cp.state).use { h ->
            val ap = h.sessionStore.state.value.playerAp
            if (ap >= 1) {
                // Variant 1: Nova Saboteur (spend available AP down Saboteur)
                h.restore(cp.state)
                buyChain(h, "nova", listOf(NovaBuildPrototype.GROUNDED, NovaBuildPrototype.VENT, NovaBuildPrototype.BREAKER))
                variants += "nova_saboteur" to h.sessionStore.state.value

                // Variant 2: Nova Improviser
                h.restore(cp.state)
                buyChain(h, "nova", listOf(NovaBuildPrototype.STEPS, NovaBuildPrototype.SCATTER, NovaBuildPrototype.START))
                variants += "nova_improviser" to h.sessionStore.state.value

                // Variant 3: Duo Protector (Nova Grounded + Zeke Cover + Harness)
                if ("zeke" in cp.state.partyMembers && ap >= 2) {
                    h.restore(cp.state)
                    buyChain(h, "nova", listOf(NovaBuildPrototype.GROUNDED))
                    buyChain(h, "zeke", listOf(CrewBuildPrototype.COVER, CrewBuildPrototype.REINFORCED_HARNESS))
                    variants += "duo_protector" to h.sessionStore.state.value

                    // Variant 4: Duo Disruptor (Nova Grounded + Zeke Training + Fault Line)
                    h.restore(cp.state)
                    buyChain(h, "nova", listOf(NovaBuildPrototype.GROUNDED))
                    buyChain(h, "zeke", listOf(CrewBuildPrototype.TRAINING_SESSION, CrewBuildPrototype.FAULT_LINE))
                    variants += "duo_disruptor" to h.sessionStore.state.value
                }
            }
            // Variant 5: Completionist / Crafted Gear + Mods + Snack + Talents
            if (cp.route == "completionist") {
                h.restore(cp.state)
                buyChain(h, "nova", listOf(NovaBuildPrototype.GROUNDED, NovaBuildPrototype.VENT))
                if ("zeke" in cp.state.partyMembers) {
                    buyChain(h, "zeke", listOf(CrewBuildPrototype.COVER, CrewBuildPrototype.REINFORCED_HARNESS))
                }
                equipBestOwnedGear(h)
                variants += "comp_geared_built" to h.sessionStore.state.value
            }
        }
        return variants
    }

    internal fun buyChain(h: Harness, characterId: String, nodeIds: List<String>) {
        h.explorationVm.openSkillTree(characterId)
        h.settle()
        for (nodeId in nodeIds) {
            val node = h.explorationVm.uiState.value.skillTreeOverlay?.branches?.flatMap { it.nodes }
                ?.firstOrNull { it.id == nodeId } ?: break
            if (!node.status.canPurchase) break
            h.explorationVm.unlockSkillNode(nodeId)
            h.settle()
        }
        h.explorationVm.closeSkillTreeOverlay()
        h.settle()
    }

    internal fun equipBestOwnedGear(h: Harness) {
        // Craft World 1 upgrades if ingredients are in earned inventory
        listOf(
            "gear_brawler_rig" to "zeke_brawler_rig",
            "gear_arc_welder_rig" to "nova_arc_rig",
            "mod_armor_plating_1" to "armor_plating_mk_i",
            "mod_cryo_bypass" to "cryo_bypass"
        ).forEach { (recipeId, _) ->
            CraftingController(h.craftingService, h.inventoryService, h.sessionStore, testScope).use { bench ->
                bench.autoFill(recipeId)
                h.settle()
                if (bench.uiState.value.bench.canCraftSelection) {
                    bench.craftFromBench()
                    h.settle()
                }
            }
        }
        val inv = h.inventoryService.snapshot()
        if ((inv["nova_arc_rig"] ?: 0) > 0) h.explorationVm.equipArmor("nova", "nova_arc_rig")
        if ("zeke" in h.sessionStore.state.value.partyMembers && (inv["zeke_brawler_rig"] ?: 0) > 0) {
            h.explorationVm.equipArmor("zeke", "zeke_brawler_rig")
        }
        val novaAcc = listOf("papaws_marine_slide_rule", "precision_sight", "stability_gyro", "digital_watch")
            .firstOrNull { (inv[it] ?: 0) > 0 }
        if (novaAcc != null) h.explorationVm.equipInventoryItem("accessory", novaAcc, "nova")
        if ("zeke" in h.sessionStore.state.value.partyMembers) {
            val zekeAcc = listOf("stability_gyro", "focus_conduit", "digital_watch", "precision_sight")
                .firstOrNull { it != novaAcc && (inv[it] ?: 0) > 0 }
            if (zekeAcc != null) h.explorationVm.equipInventoryItem("accessory", zekeAcc, "zeke")
        }
        if ((inv["starbar_crunch"] ?: 0) > 0) h.explorationVm.equipInventoryItem("snack", "starbar_crunch", "nova")
        val novaWMod = listOf("mod_corrosive_rounds", "impact_node", "recoil_dampener").firstOrNull { (inv[it] ?: 0) > 0 }
        if (novaWMod != null) h.explorationVm.equipInventoryMod("weapon_mod1", novaWMod, "nova")
        if ("zeke" in h.sessionStore.state.value.partyMembers) {
            val zekeWMod = listOf("cryo_bypass", "impact_node", "recoil_dampener", "mod_corrosive_rounds")
                .firstOrNull { it != novaWMod && (inv[it] ?: 0) > 0 }
            if (zekeWMod != null) h.explorationVm.equipInventoryMod("weapon_mod1", zekeWMod, "zeke")
        }
        if ((inv["armor_plating_mk_i"] ?: 0) > 0) h.explorationVm.equipInventoryMod("armor_mod1", "armor_plating_mk_i", "nova")
        h.settle()
    }

    private fun recordSnapshot(h: Harness, id: String, route: String, triggerEnemyId: String, out: MutableList<String>): EncounterCheckpoint {
        val s = h.sessionStore.state.value
        val combat = h.createPreviewCombat(triggerEnemyId)
        val statsSummary = try {
            combat.onScreenReady()
            val cs = requireNotNull(combat.combatState)
            val partyStr = cs.combatants.values.filter { it.combatant.side != CombatSide.ENEMY }.joinToString { c ->
                "${c.combatant.id}(Lv=${s.partyMemberLevels[c.combatant.id] ?: 1},HP=${c.hp}/${c.combatant.stats.maxHp},STR=${c.combatant.stats.strength},AGI=${c.combatant.stats.agility},FOC=${c.combatant.stats.focus},SPD=${c.combatant.stats.speed},DR=${c.combatant.stats.flatDamageReduction},skills=${combat.skillsForPlayer(c.combatant.id).map { it.id }})"
            }
            val enemyStr = cs.combatants.values.filter { it.combatant.side == CombatSide.ENEMY }.joinToString { e ->
                "${e.combatant.id}(HP=${e.hp},STAB=${e.stability},STR=${e.combatant.stats.strength},VIT=${e.combatant.stats.vitality},SPD=${e.combatant.stats.speed},statuses=${e.statusEffects.map { it.id }})"
            }
            "party=[$partyStr] vs enemies=[$enemyStr]"
        } finally {
            combat.close()
        }
        out += "**$id** ($route @ `${s.roomId}`): AP=${s.playerAp}, Credits=${s.playerCredits}, Medkits=${s.inventory["medkit"] ?: 0}, Rations=${s.inventory["ration_pack"] ?: 0}, Grenades=${s.inventory["pulse_grenade"] ?: 0} · $statsSummary"
        return EncounterCheckpoint(id, route, requireNotNull(s.roomId), triggerEnemyId, s)
    }

    private fun collectMainRouteCheckpoints(h: Harness, notes: MutableList<String>): List<EncounterCheckpoint> {
        val list = mutableListOf<EncounterCheckpoint>()
        h.performAction("w1_mq01_turn_on_bunk_light")
        h.performAction("w1_mq01_inspect_safety_fault")
        h.navigateLegalPath("pit_jed_bunk")
        h.talkToNpc("Jed")
        h.navigateLegalPath("workshop_yard")
        list += recordSnapshot(h, "01a_loader_unscouted", "main", "faulted_loader", notes)
        h.performAction("w1_mq01_inspect_loader_relay")
        list += recordSnapshot(h, "01b_loader_scouted", "main", "faulted_loader", notes)
        h.winCurrentEncounter("faulted_loader")

        h.navigateLegalPath("workshop_floor")
        h.finishDialogue("correct")
        h.craftItem("repair_cryo_inductor", "functional_cryo_inductor")
        h.finishDialogue("correct")
        h.performAction("w1_mq01_cutter_surge")
        h.finishDialogue("push_past_limit")
        h.performAction("w1_mq01_cut_test_power")
        h.finishDialogue("correct")

        h.navigateLegalPath("checkpoint_queue")
        h.talkToNpc("Guard Hank")
        h.navigateLegalPath("checkpoint_booth")
        h.talkToNpc("Zeke", "zeke_w1_mq02_choose_grid_instability")

        h.navigateLegalPath("admin_lobby")
        h.talkToNpc("Foreman Boggs")
        h.navigateLegalPath("admin_window")
        h.finishDialogue("correct")
        h.navigateLegalPath("admin_security")
        list += recordSnapshot(h, "02_security_bulwark", "main", "acoustic_bulwark", notes)
        h.winCurrentEncounter("acoustic_bulwark")

        h.navigateLegalPath("mine_landing")
        h.navigateLegalPath("mine_alpha")
        list += recordSnapshot(h, "03_echo_borers", "main", "echo_borer", notes)
        h.winCurrentEncounter("echo_borer")

        h.navigateLegalPath("mine_junction")
        h.performAction("evt_mine_power_on")
        h.navigateLegalPath("echo_gap")
        h.navigateLegalPath("echo_heart")
        h.solveEchoTuning()

        h.navigateLegalPath("launch_lift")
        h.finishDialogue("correct")
        h.restAtVisibleStop()
        list += recordSnapshot(h, "04_cargo_lift", "main", "acoustic_bulwark", notes)
        h.winCurrentEncounter("acoustic_bulwark")

        h.talkToNpc("Jed")
        h.restAtVisibleStop()
        h.navigateLegalPath("launch_checkpoint")
        h.explorationVm.collectAllGroundItems()
        h.settle()
        list += recordSnapshot(h, "05_launch_checkpoint", "main", "dominion_dampener", notes)
        h.winCurrentEncounter("dominion_dampener")

        h.navigateLegalPath("launch_bay")
        list += recordSnapshot(h, "06_iron_warden_main", "main", "the_iron_warden", notes)
        return list
    }

    internal fun collectCompletionistCheckpoints(h: Harness, notes: MutableList<String>): List<EncounterCheckpoint> {
        val list = mutableListOf<EncounterCheckpoint>()
        h.performAction("w1_mq01_turn_on_bunk_light")
        h.performAction("w1_mq01_inspect_safety_fault")
        h.navigateLegalPath("pit_kitchen")
        h.performAction("shift ration tin")
        h.explorationVm.dismissNarration(); h.settle()
        h.navigateLegalPath("pit_jed_bunk")
        h.talkToNpc("Jed")
        h.navigateLegalPath("workshop_yard")
        h.performAction("w1_mq01_inspect_loader_relay")
        h.winCurrentEncounter("faulted_loader")

        h.navigateLegalPath("workshop_floor")
        h.finishDialogue("correct")
        h.craftItem("repair_cryo_inductor", "functional_cryo_inductor")
        h.finishDialogue("correct")
        h.performAction("w1_mq01_cutter_surge")
        h.finishDialogue("push_past_limit")
        h.performAction("w1_mq01_cut_test_power")
        h.finishDialogue("correct")

        // Loot Workshop Loft (Papaw's Slide Rule + Precision Sight) & Basement & Back
        h.navigateLegalPath("workshop_loft")
        h.explorationVm.collectAllGroundItems(); h.settle()
        h.performAction("shipwright's slide rule"); h.dismissAll()
        h.performAction("mod bench"); h.dismissAll()
        h.navigateLegalPath("workshop_back")
        h.performAction("salvage dolly"); h.dismissAll()
        h.travelDirection("east") // trade_entrance
        h.navigateLegalPath("trade_gantry")
        h.performAction("crane crate"); h.dismissAll()
        h.navigateLegalPath("trade_scrapper")
        h.talkToNpc("Scrapper")
        h.navigateLegalPath("trade_stash")
        h.performAction("w1_sq01_open_rebel_cache"); h.dismissAll()
        h.navigateLegalPath("trade_scrapper")
        h.talkToNpc("Scrapper")

        // Med-Bay optional quest w1_sq02 (Siren Skimmers x2)
        h.navigateLegalPath("trade_maint")
        h.performAction("tuning valve"); h.dismissAll()
        h.travelDirection("west")
        h.navigateLegalPath("pit_mess")
        h.travelDirection("north")
        h.navigateLegalPath("medbay_storage")
        h.explorationVm.collectAllGroundItems(); h.settle()
        h.navigateLegalPath("medbay_exam1")
        h.talkToNpc("Doc")
        h.navigateLegalPath("medbay_vents")
        list += recordSnapshot(h, "opt01_medbay_skimmers", "completionist", "siren_skimmer", notes)
        h.winCurrentEncounter("siren_skimmer")
        h.performAction("w1_sq02_patch_vent")
        h.performAction("w1_sq02_reroute_airflow")
        h.performAction("w1_sq02_clear_toxic_blockage")
        h.navigateLegalPath("medbay_exam1")
        h.talkToNpc("Doc")

        // Checkpoint & Logistics
        h.navigateLegalPath("checkpoint_queue")
        h.talkToNpc("Guard Hank")
        h.navigateLegalPath("checkpoint_cell")
        h.performAction("w1_loot_checkpoint_cell"); h.dismissAll()
        h.navigateLegalPath("checkpoint_booth")
        h.talkToNpc("Zeke", "zeke_w1_mq02_choose_grid_instability")

        h.navigateLegalPath("admin_lobby")
        h.talkToNpc("Foreman Boggs")

        // Server Room optional quest w1_sq04 — snapshot both solo (before Zeke) and duo (after Zeke)
        h.navigateLegalPath("server_aisle1")
        list += recordSnapshot(h, "opt02a_server_buoys_solo", "completionist", "resonance_buoy", notes)
        h.navigateLegalPath("admin_window")
        h.finishDialogue("correct")
        h.navigateLegalPath("server_aisle1")
        list += recordSnapshot(h, "opt02b_server_buoys_duo", "completionist", "resonance_buoy", notes)
        h.winCurrentEncounter("resonance_buoy")
        h.navigateLegalPath("server_cooling")
        h.performAction("w1_loot_server_cooling"); h.dismissAll()
        h.navigateLegalPath("server_backup")
        h.performAction("backup breaker box")
        h.performAction("w1_loot_server_backup_cases"); h.dismissAll()
        h.navigateLegalPath("server_crawl")
        h.performAction("w1_tap_server_crawl_junction"); h.dismissAll()
        h.navigateLegalPath("server_hub")
        h.performAction("start_hack_sq04")
        h.performAction("w1_sq04_thaw_console")
        h.performAction("w1_sq04_read_ports")
        h.performAction("start_hack_sq04")
        h.finishDialogue("board")

        // Security Post Bulwark
        h.navigateLegalPath("admin_security")
        h.winCurrentEncounter("acoustic_bulwark")

        // Deep Mine: Echo Borers, Lost Shift, Cart Vault, Riot Control Post, Pressure Hauler
        h.navigateLegalPath("mine_landing")
        h.navigateLegalPath("mine_alpha")
        h.winCurrentEncounter("echo_borer")
        h.navigateLegalPath("mine_junction")
        h.performAction("evt_mine_power_on")

        h.navigateLegalPath("mine_shunt")
        h.performAction("read_datapad_sq05")
        h.finishDialogue("correct")

        h.navigateLegalPath("mine_junction")
        h.performAction("w1_cart_track_diverted")
        h.performAction("w1_cart_release")
        h.navigateLegalPath("mine_sealed_munitions_vault")
        h.performAction("w1_vault_warden_intel")
        h.performAction("dominion munitions cache"); h.dismissAll()
        h.explorationVm.collectAllGroundItems(); h.settle()

        // Riot Control Post (mine_checkpoint)
        h.navigateLegalPath("mine_checkpoint")
        list += recordSnapshot(h, "opt03_riot_control_post", "completionist", "acoustic_bulwark", notes)
        h.winCurrentEncounter("acoustic_bulwark")

        // Roaming Pressure Hauler (mine_conveyor / mine_sifter / mine_shoring)
        for (patrolRoom in listOf("mine_conveyor", "mine_sifter", "mine_shoring")) {
            h.navigateLegalPath(patrolRoom)
            if ("pressure_hauler" in h.explorationVm.uiState.value.enemies) break
        }
        if ("pressure_hauler" !in h.explorationVm.uiState.value.enemies) {
            // Wait at mine_conveyor for patrol to arrive
            h.navigateLegalPath("mine_conveyor")
            repeat(40) {
                if ("pressure_hauler" in h.explorationVm.uiState.value.enemies) return@repeat
                testDispatcher.scheduler.advanceTimeBy(1_000)
                h.settle()
            }
        }
        assertTrue("Pressure Hauler patrol must be reachable", "pressure_hauler" in h.explorationVm.uiState.value.enemies)
        list += recordSnapshot(h, "opt04_pressure_hauler", "completionist", "pressure_hauler", notes)
        h.winCurrentEncounter("pressure_hauler")

        // Rest at Survey Crew Bench in mine_shoring before Echo Heart
        h.navigateLegalPath("mine_shoring")
        h.restAtVisibleStop()

        h.navigateLegalPath("echo_gap")
        h.navigateLegalPath("echo_heart")
        h.solveEchoTuning()

        // Launch Access Lockdown Sweep Pack (siren_skimmer + echo_borer)
        h.navigateLegalPath("launch_access")
        assertTrue("Lockdown sweep pack must be active in launch_access", "siren_skimmer" in h.explorationVm.uiState.value.enemies)
        list += recordSnapshot(h, "opt05_launch_access_sweep", "completionist", "siren_skimmer", notes)
        h.winCurrentEncounter("siren_skimmer")

        // Refueling Bay loot + Cargo Lift
        h.navigateLegalPath("launch_fuel")
        h.explorationVm.collectAllGroundItems(); h.settle()
        h.navigateLegalPath("launch_lift")
        h.finishDialogue("correct")
        h.restAtVisibleStop()
        h.winCurrentEncounter("acoustic_bulwark")

        h.talkToNpc("Jed")
        h.restAtVisibleStop()
        h.navigateLegalPath("launch_checkpoint")
        h.performAction("w1_sq04_checkpoint_override"); h.dismissAll()
        h.explorationVm.collectAllGroundItems(); h.settle()
        h.winCurrentEncounter("dominion_dampener")

        h.navigateLegalPath("launch_bay")
        list += recordSnapshot(h, "06_iron_warden_comp", "completionist", "the_iron_warden", notes)
        return list
    }

    private fun prepareEngagedEncounter(
        h: Harness,
        cp: EncounterCheckpoint,
        baseState: GameSessionState
    ): Pair<GameSessionState, List<String>> {
        h.restore(baseState)
        h.explorationVm.engageEnemy(cp.triggerEnemyId)
        h.settle()
        if (cp.triggerEnemyId == "the_iron_warden" && h.explorationVm.uiState.value.activeDialogue != null) {
            h.explorationVm.engageEnemy(cp.triggerEnemyId)
            h.settle()
            while (h.explorationVm.uiState.value.activeDialogue != null) {
                h.explorationVm.advanceDialogue()
                h.settle()
            }
        }
        val descriptor = requireNotNull(
            moshi.adapter(EncounterDescriptor::class.java).fromJson(h.sessionStore.state.value.pendingBattleJson)
        )
        return h.sessionStore.state.value to descriptor.enemies.map { it.enemyId }
    }

    private fun simulateEncounter(
        h: Harness,
        cp: EncounterCheckpoint,
        buildLabel: String,
        engagedState: GameSessionState,
        encounterIds: List<String>,
        requestedPolicy: AuditPolicy,
        seed: Int
    ): FightMetrics {
        // Reuse the same skill logic at reading speed. The production controller's
        // virtual clock already counts the opening grace, so never add it to the delay.
        val policy = when (requestedPolicy) {
            AuditPolicy.WARDEN_VENT_DELAY_3000 -> AuditPolicy.WARDEN_VENT
            AuditPolicy.WARDEN_WEDGE_DELAY_3000 -> AuditPolicy.WARDEN_WEDGE
            AuditPolicy.WARDEN_GUARD_DELAY_3000 -> AuditPolicy.WARDEN_GUARD
            else -> requestedPolicy
        }
        h.restore(engagedState)
        val combat = h.createCombat(encounterIds, seed, tutorialsEnabled = false)
            try {
                combat.onScreenReady()
                val startTime = testDispatcher.scheduler.currentTime
                val delayTicks = when {
                    policy == AuditPolicy.BASIC_DELAY_1500 -> 30 // 1500 ms
                    policy == AuditPolicy.BASIC_DELAY_3000 || policy != requestedPolicy -> 60 // 3000 ms
                    else -> 0
                }
                val allowHeal = delayTicks == 0 && policy != AuditPolicy.BASIC_NO_HEAL

                var readyAtTick = -1
                var wardenComboStep = 0
                var seenFirstWardenLock = false
                var resolvedFirstWardenLock = false
                var atFirstLockLogIdx = -1
                var firstLockOutcome = "none"

                var enemyGuardInstances = 0
                var playerGuardBreaks = 0
                var enemyStabilityBreaks = 0
                var brittlePhysicalHits = 0
                var prevLogSize = requireNotNull(combat.combatState).log.size
                var prevEnemyStatuses = captureEnemyBlockingAndBreak(requireNotNull(combat.combatState))

                // Count initial enemy guard/invulnerable if any
                enemyGuardInstances += prevEnemyStatuses.count { it.value.first }

                val controllableActors = combat.playerParty.map { it.id }

                for (tick in 0 until 6000) {
                    testDispatcher.scheduler.advanceTimeBy(50)
                    testDispatcher.scheduler.runCurrent()
                    if (combat.lungeActorId.value != null) combat.onLungeFinished(combat.lungeToken.value)
                    if (combat.missLungeActorId.value != null) combat.onMissLungeFinished(combat.missLungeToken.value)
                    val state = requireNotNull(combat.combatState)

                    // Inspect new log & state transitions since last tick
                    if (state.log.size > prevLogSize) {
                        val deltaLogs = state.log.drop(prevLogSize)
                        val curEnemyStatuses = captureEnemyBlockingAndBreak(state)
                        curEnemyStatuses.forEach { (eid, pair) ->
                            val (nowBlocking, nowBroken) = pair
                            val (wasBlocking, wasBroken) = prevEnemyStatuses[eid] ?: (false to false)
                            if (!wasBlocking && nowBlocking) enemyGuardInstances++
                            if (!wasBroken && nowBroken) enemyStabilityBreaks++
                            if (wasBlocking && !nowBlocking) {
                                val brokenByPlayer = deltaLogs.filterIsInstance<CombatLogEntry.ActionQueued>().any { q ->
                                    q.actorId in controllableActors && (
                                        ((q.action as? CombatAction.SkillUse)?.skillId?.let { sid ->
                                            sid in setOf("nova_hydraulic_kick", "nova_blast_wave", "slide_kick")
                                        } == true) ||
                                            ((q.action as? CombatAction.ItemUse)?.itemId == "pulse_grenade")
                                        )
                                }
                                if (brokenByPlayer) playerGuardBreaks++
                            }
                        }
                        // Check Brittle + Physical follow-up hits
                        deltaLogs.filterIsInstance<CombatLogEntry.Damage>().forEach { dmg ->
                            if (dmg.sourceId in controllableActors && dmg.amount > 0 && dmg.element == "physical") {
                                val hadBrittle = state.combatants[dmg.targetId]?.statusEffects?.any { it.id == "brittle" } == true
                                if (hadBrittle) brittlePhysicalHits++
                            }
                        }
                        prevEnemyStatuses = curEnemyStatuses
                        prevLogSize = state.log.size
                    }

                    if (state.outcome != null) break
                    if (combat.buildHint.value != null) combat.dismissBuildHint()
                    if (combat.combatTutorial.value != null) combat.skipCombatTutorial()

                    // Track Iron Warden first lock-on
                    val wardenPrep = state.authored.preparations["the_iron_warden"]
                    if (firstLockOutcome == "resolving") {
                        val fired = state.log.drop(atFirstLockLogIdx).filterIsInstance<CombatLogEntry.ActionQueued>()
                            .any { (it.action as? CombatAction.SkillUse)?.skillId == "triple_burst" }
                        if (fired) firstLockOutcome = "fired" else if (wardenPrep != null) firstLockOutcome = "other"
                    }
                    if (!seenFirstWardenLock && wardenPrep?.skillId == "triple_burst") {
                        seenFirstWardenLock = true
                        atFirstLockLogIdx = state.log.size
                    } else if (seenFirstWardenLock && !resolvedFirstWardenLock && wardenPrep?.skillId != "triple_burst") {
                        resolvedFirstWardenLock = true
                        val entries = state.log.drop(atFirstLockLogIdx)
                        val interrupted = entries.filterIsInstance<CombatLogEntry.TurnSkipped>()
                            .any { it.actorId == "the_iron_warden" && "interrupted" in it.reason }
                        firstLockOutcome = when {
                            entries.filterIsInstance<CombatLogEntry.PassiveTriggered>().any { it.label == WardenLockOn.VENT } -> "vent"
                            entries.filterIsInstance<CombatLogEntry.ActionQueued>().any {
                                (it.action as? CombatAction.SkillUse)?.skillId == "triple_burst"
                            } -> "fired"
                            "the_iron_warden" in state.authored.phases -> "phase"
                            interrupted && state.combatants["the_iron_warden"]?.breakTurns?.let { it > 0 } == true -> "break"
                            interrupted -> "interrupt"
                            else -> "resolving"
                        }
                    }

                    val inFirstWardenLock = seenFirstWardenLock && !resolvedFirstWardenLock
                    if (inFirstWardenLock && policy == AuditPolicy.WARDEN_MISS) continue

                    if (delayTicks > 0) {
                        if (controllableActors.none { (combat.atbMeters.value[it] ?: 0f) >= 1f }) {
                            readyAtTick = -1
                            continue
                        }
                        if (readyAtTick < 0) readyAtTick = tick
                        if (tick - readyAtTick < delayTicks) continue
                    }

                    // Select ready actor
                    val desiredWardenActor = when {
                        inFirstWardenLock && policy == AuditPolicy.WARDEN_VENT -> listOf("zeke", "nova").getOrNull(wardenComboStep)
                        inFirstWardenLock && policy == AuditPolicy.WARDEN_WEDGE -> listOf("nova", "zeke").getOrNull(wardenComboStep)
                        else -> null
                    }
                    if (desiredWardenActor != null && state.combatants[desiredWardenActor]?.isAlive == true) {
                        combat.selectReadyPlayer(desiredWardenActor)
                    } else {
                        controllableActors.forEach(combat::selectReadyPlayer)
                    }
                    val actor = combat.awaitingAction.value ?: continue
                    readyAtTick = -1

                    chooseAndExecuteAction(
                        combat = combat,
                        state = state,
                        actor = actor,
                        controllableActors = controllableActors,
                        policy = policy,
                        allowHeal = allowHeal,
                        inFirstWardenLock = inFirstWardenLock,
                        desiredWardenActor = desiredWardenActor,
                        onWardenComboAdvance = { wardenComboStep++ }
                    )
                }

                val finalState = requireNotNull(combat.combatState)
                val durationSec = (testDispatcher.scheduler.currentTime - startTime) / 1000.0
                val log = finalState.log
                val queued = log.filterIsInstance<CombatLogEntry.ActionQueued>()
                val pActions = queued.count { it.actorId in controllableActors }
                val eActions = queued.count { it.actorId !in controllableActors }
                val dmgToParty = log.filterIsInstance<CombatLogEntry.Damage>().filter { it.targetId in controllableActors }
                val dmgFromParty = log.filterIsInstance<CombatLogEntry.Damage>().filter { it.sourceId in controllableActors && it.amount > 0 }
                val heals = log.filterIsInstance<CombatLogEntry.Heal>().filter { it.targetId in controllableActors }
                val passives = log.filterIsInstance<CombatLogEntry.PassiveTriggered>()
                val statuses = log.filterIsInstance<CombatLogEntry.StatusApplied>()

                val medkitsUsed = queued.count { (it.action as? CombatAction.ItemUse)?.itemId == "medkit" }
                val rationsUsed = queued.count { (it.action as? CombatAction.ItemUse)?.itemId in setOf("ration_pack", "ration_soup") }

                return FightMetrics(
                    checkpointId = cp.id,
                    buildLabel = buildLabel,
                    policy = requestedPolicy,
                    seed = seed,
                    victory = finalState.outcome is CombatOutcome.Victory,
                    durationSec = durationSec,
                    playerActions = pActions,
                    enemyActions = eActions,
                    damageTaken = dmgToParty.sumOf { it.amount },
                    damagePrevented = dmgToParty.sumOf { it.guardDamagePrevented + it.braceDamagePrevented },
                    healAmount = heals.sumOf { it.amount },
                    knockouts = dmgToParty.count { it.targetDefeated },
                    medkitsUsed = medkitsUsed,
                    rationsUsed = rationsUsed,
                    enemyGuardInstances = enemyGuardInstances,
                    playerGuardBreaks = playerGuardBreaks,
                    enemyStabilityBreaks = enemyStabilityBreaks,
                    weaknessHits = dmgFromParty.count { it.isWeakness || it.isVantage },
                    resistedHits = dmgFromParty.count { it.isResisted || it.isImmune },
                    brittleApplied = statuses.count { it.statusId == "brittle" },
                    brittlePhysicalHits = brittlePhysicalHits,
                    openingsCreated = passives.count { it.label == "Opening" && it.openingFollowUpTargetId == null },
                    openingsConsumed = passives.count { it.openingFollowUpTargetId != null },
                    wardenVents = passives.count { it.label == WardenLockOn.VENT },
                    wardenWedges = passives.count { it.label == WardenLockOn.WEDGE },
                    wardenBurstsFired = queued.count { (it.action as? CombatAction.SkillUse)?.skillId == "triple_burst" },
                    firstLockOutcome = firstLockOutcome
                )
            } finally {
                combat.close()
            }
    }

    private fun captureEnemyBlockingAndBreak(state: CombatState): Map<String, Pair<Boolean, Boolean>> =
        state.combatants.values.filter { it.combatant.side == CombatSide.ENEMY }.associate { e ->
            val blocking = e.isAlive && e.statusEffects.any {
                it.stacks > 0 && it.id.lowercase(Locale.ROOT) in setOf("invulnerable", "guard", "defend", "shield")
            }
            val broken = e.isAlive && e.breakTurns > 0
            e.combatant.id to (blocking to broken)
        }

    private fun chooseAndExecuteAction(
        combat: CombatController,
        state: CombatState,
        actor: String,
        controllableActors: List<String>,
        policy: AuditPolicy,
        allowHeal: Boolean,
        inFirstWardenLock: Boolean,
        desiredWardenActor: String?,
        onWardenComboAdvance: () -> Unit
    ) {
        val livingEnemies = state.combatants.values.filter { it.combatant.side == CombatSide.ENEMY && it.isAlive }
        if (livingEnemies.isEmpty()) return
        val lowestHpEnemy = livingEnemies.minBy { it.hp }.combatant.id

        // Emergency heal check when allowed
        val wounded = state.combatants.values
            .filter { it.combatant.id in controllableActors && it.isAlive }
            .minByOrNull { it.hp.toDouble() / it.combatant.stats.maxHp }
        val medkit = combat.inventory.value.firstOrNull { it.item.id == "medkit" && it.quantity > 0 }
        val ration = combat.inventory.value.firstOrNull { it.item.id == "ration_pack" && it.quantity > 0 }
        val healThreshold = if (policy == AuditPolicy.DEFENSIVE) 45 else 35

        // Warden lock-on specific responses
        if (inFirstWardenLock) {
            val wardenPrep = state.authored.preparations["the_iron_warden"]
            if (policy == AuditPolicy.WARDEN_GUARD && wardenPrep != null && actor in wardenPrep.targetIds) {
                combat.guard()
                return
            }
            if ((policy == AuditPolicy.WARDEN_VENT || policy == AuditPolicy.WARDEN_WEDGE) && desiredWardenActor == actor) {
                val sid = if (actor == "nova") "nova_arc_tether" else "zeke_shatter_blow"
                val skill = combat.skillsForPlayer(actor).firstOrNull { it.id == sid && combat.canUseSkill(actor, it) }
                onWardenComboAdvance()
                if (skill != null) {
                    combat.useSkill(skill, listOf("the_iron_warden"))
                    return
                }
            }
        }

        if (allowHeal && actor != "jed" && wounded != null && wounded.hp * 100 < healThreshold * wounded.combatant.stats.maxHp) {
            if (medkit != null) {
                combat.useItem(medkit, wounded.combatant.id)
                return
            } else if (ration != null) {
                combat.useItem(ration, null)
                return
            }
        }

        if (policy in setOf(AuditPolicy.BASIC_NO_HEAL, AuditPolicy.BASIC_HEAL, AuditPolicy.BASIC_DELAY_1500, AuditPolicy.BASIC_DELAY_3000,
                AuditPolicy.WARDEN_VENT, AuditPolicy.WARDEN_WEDGE, AuditPolicy.WARDEN_GUARD, AuditPolicy.WARDEN_MISS)) {
            combat.playerAttack(lowestHpEnemy)
            return
        }

        val usableSkills = combat.skillsForPlayer(actor).filter { combat.canUseSkill(actor, it) }
        fun skill(id: String) = usableSkills.firstOrNull { it.id == id }
        fun isGuarding(e: CombatantState) = e.statusEffects.any {
            it.stacks > 0 && it.id.lowercase(Locale.ROOT) in setOf("invulnerable", "guard", "defend", "shield")
        }

        when (policy) {
            AuditPolicy.DEFENSIVE -> {
                val targetedByWindup = state.authored.preparations.values.any { actor in it.targetIds }
                val actorState = state.combatants.getValue(actor)
                if (targetedByWindup) {
                    combat.guard()
                    return
                }
                if (actor == "jed" && state.combatants["nova"]?.let { it.hp * 100 < 75 * it.combatant.stats.maxHp && it.statusEffects.none { s -> s.id == "shield" } } == true) {
                    skill(GuestCombatants.STEADY_HAND_SKILL)?.let { combat.useSkill(it, listOf("nova")); return }
                }
                if (actor == "zeke") {
                    val coverTarget = state.combatants.values.filter {
                        it.combatant.id in controllableActors && it.isAlive && it.statusEffects.none { s -> s.id == "shield" }
                    }.minByOrNull { it.hp.toDouble() / it.combatant.stats.maxHp }
                    if (coverTarget != null) {
                        skill(CrewBuildPrototype.COVER_SKILL)?.let { combat.useSkill(it, listOf(coverTarget.combatant.id)); return }
                    }
                    if (actorState.statusEffects.none { it.id == "guard" }) {
                        skill("zeke_bulwark_stance")?.let { combat.useSkill(it); return }
                    }
                    val unweakened = livingEnemies.firstOrNull { e -> e.statusEffects.none { it.id == "weak" } }
                    if (unweakened != null) {
                        skill("zeke_shatter_blow")?.let { combat.useSkill(it, listOf(unweakened.combatant.id)); return }
                    }
                }
                if (actor == "nova") {
                    val guardedEnemy = livingEnemies.firstOrNull(::isGuarding)
                    if (guardedEnemy != null) {
                        skill("nova_hydraulic_kick")?.let { combat.useSkill(it, listOf(guardedEnemy.combatant.id)); return }
                    }
                    if (NovaWeaponUpgrades.hasSmokeGuard(actorState) && actorState.buffs.none { it.effect.stat == "evasion" }) {
                        combat.guard()
                        return
                    }
                }
                combat.playerAttack(lowestHpEnemy)
            }

            AuditPolicy.GREEDY_SKILLS -> {
                val offensive = usableSkills.filter { it.basePower > 0 }
                    .maxByOrNull { it.basePower + if (livingEnemies.size > 1 && it.targeting == "all_enemies") 40 else 0 }
                if (offensive != null) {
                    if (combat.targetRequirementFor(offensive) == TargetRequirement.NONE) {
                        combat.useSkill(offensive)
                    } else {
                        combat.useSkill(offensive, listOf(lowestHpEnemy))
                    }
                } else {
                    combat.playerAttack(lowestHpEnemy)
                }
            }

            AuditPolicy.SINGLE_TARGET_NO_BLAST -> {
                // Same as coordinated, except Blast Wave is withheld to isolate Blast Wave's value at Cargo Lift
                executeCoordinated(combat, state, actor, livingEnemies, usableSkills, allowBlastWave = false, dampenerFirst = false)
            }

            AuditPolicy.FOCUS_DAMPENER_FIRST -> {
                executeCoordinated(combat, state, actor, livingEnemies, usableSkills, allowBlastWave = false, dampenerFirst = true)
            }

            AuditPolicy.COORDINATED -> {
                executeCoordinated(combat, state, actor, livingEnemies, usableSkills, allowBlastWave = true, dampenerFirst = false)
            }

            else -> combat.playerAttack(lowestHpEnemy)
        }
    }

    private fun executeCoordinated(
        combat: CombatController,
        state: CombatState,
        actor: String,
        livingEnemies: List<CombatantState>,
        usableSkills: List<com.example.starborn.domain.model.Skill>,
        allowBlastWave: Boolean,
        dampenerFirst: Boolean
    ) {
        fun skill(id: String) = usableSkills.firstOrNull { it.id == id }
        fun isGuarding(e: CombatantState) = e.statusEffects.any {
            it.stacks > 0 && it.id.lowercase(Locale.ROOT) in setOf("invulnerable", "guard", "defend", "shield")
        }

        // Priority target selection
        val priorityEnemy = when {
            dampenerFirst -> livingEnemies.firstOrNull { it.combatant.id.startsWith("dominion_dampener") }
                ?: livingEnemies.minBy { it.hp }
            // Prefer enemy with ally's Crew Opening if not immune/invulnerable
            else -> livingEnemies.firstOrNull { e ->
                TalentEffects.activeOpeningSourceId(state.combatants.getValue(actor), e) != null && !isGuarding(e)
            } ?: livingEnemies.firstOrNull { it.combatant.id.startsWith("resonance_buoy") }
                ?: livingEnemies.firstOrNull { it.combatant.id.startsWith("siren_skimmer") }
                ?: livingEnemies.minBy { it.hp }
        }

        if (actor == "jed") {
            skill(GuestCombatants.PRYBAR_PIN_SKILL)?.let {
                combat.useSkill(it, listOf(priorityEnemy.combatant.id))
                return
            }
            combat.playerAttack(priorityEnemy.combatant.id)
            return
        }

        if (actor == "nova") {
            val guardedEnemies = livingEnemies.filter(::isGuarding)
            // 1. Group fight or multiple guarded targets: Blast Wave
            if (allowBlastWave && livingEnemies.size >= 2) {
                skill("nova_blast_wave")?.let {
                    combat.useSkill(it)
                    return
                }
            }
            // 2. Cash in an active Brittle setup with Physical damage (+50% bonus; Hydraulic Kick also strips Guard if burrowed!)
            val brittleTarget = livingEnemies.firstOrNull { it.statusEffects.any { s -> s.id == "brittle" } }
            if (brittleTarget != null) {
                if (isGuarding(brittleTarget)) {
                    skill("nova_hydraulic_kick")?.let {
                        combat.useSkill(it, listOf(brittleTarget.combatant.id))
                        return
                    }
                } else {
                    skill(NovaBuildPrototype.BREAKER_SKILL)?.let {
                        combat.useSkill(it, listOf(brittleTarget.combatant.id))
                        return
                    }
                    skill("nova_hydraulic_kick")?.let {
                        combat.useSkill(it, listOf(brittleTarget.combatant.id))
                        return
                    }
                    combat.playerAttack(brittleTarget.combatant.id)
                    return
                }
            }
            // 3. Exploit Freeze weakness/vantage OR set up Brittle against Shock-resistant unburrowed enemies before they burrow
            val freezeOrBrittleTarget = livingEnemies.firstOrNull {
                !isGuarding(it) && (it.combatant.resistances.freeze < 0 || it.combatant.resistances.shock > 0) &&
                    it.statusEffects.none { s -> s.id == "brittle" }
            }
            if (freezeOrBrittleTarget != null) {
                skill("nova_cryo_vent")?.let {
                    combat.useSkill(it, listOf(freezeOrBrittleTarget.combatant.id))
                    return
                }
            }
            // 4. Single target Guard Break with Hydraulic Kick
            if (guardedEnemies.isNotEmpty()) {
                skill("nova_hydraulic_kick")?.let {
                    combat.useSkill(it, listOf(guardedEnemies.first().combatant.id))
                    return
                }
                if (allowBlastWave) {
                    skill("nova_blast_wave")?.let { combat.useSkill(it); return }
                }
            }
            // 5. Scatter Charge against unguarded groups when Blast Wave on CD
            if (livingEnemies.size >= 2 && livingEnemies.any { it.combatant.resistances.physical <= 0 }) {
                skill(NovaBuildPrototype.SCATTER_SKILL)?.let {
                    combat.useSkill(it, livingEnemies.map { e -> e.combatant.id })
                    return
                }
            }
            // 6. Exploit Shock weakness if target is weak/vantage to Shock (< 0)
            val shockWeakTarget = livingEnemies.firstOrNull { it.combatant.resistances.shock < 0 && !isGuarding(it) }
            if (shockWeakTarget != null) {
                skill("nova_arc_tether")?.let {
                    combat.useSkill(it, listOf(shockWeakTarget.combatant.id))
                    return
                }
            }
            // 7. Fallback best single-target skill that isn't resisted
            skill(NovaBuildPrototype.BREAKER_SKILL)?.takeIf { priorityEnemy.combatant.resistances.physical <= 0 }?.let {
                combat.useSkill(it, listOf(priorityEnemy.combatant.id)); return
            }
            skill("nova_hydraulic_kick")?.takeIf { priorityEnemy.combatant.resistances.physical <= 0 }?.let {
                combat.useSkill(it, listOf(priorityEnemy.combatant.id)); return
            }
            skill("nova_arc_tether")?.takeIf { priorityEnemy.combatant.resistances.shock <= 0 }?.let {
                combat.useSkill(it, listOf(priorityEnemy.combatant.id)); return
            }
            combat.playerAttack(priorityEnemy.combatant.id)
            return
        }

        if (actor == "zeke") {
            // Cover endangered ally against heavy elites/bosses
            val endangered = state.combatants.values.firstOrNull {
                it.combatant.side == CombatSide.PLAYER && it.isAlive &&
                    it.hp * 100 < 60 * it.combatant.stats.maxHp &&
                    it.statusEffects.none { s -> s.id == "shield" }
            }
            if (endangered != null) {
                skill(CrewBuildPrototype.COVER_SKILL)?.let {
                    combat.useSkill(it, listOf(endangered.combatant.id))
                    return
                }
            }
            // Shatter Blow on highest-threat un-weakened unguarded enemy to apply Discord + Crew Opening
            val shatterTarget = livingEnemies.filterNot(::isGuarding)
                .sortedByDescending { it.combatant.stats.strength }
                .firstOrNull { e -> e.statusEffects.none { it.id == "weak" } }
                ?: priorityEnemy.takeUnless(::isGuarding)
            if (shatterTarget != null) {
                skill("zeke_shatter_blow")?.let {
                    combat.useSkill(it, listOf(shatterTarget.combatant.id))
                    return
                }
            }
            combat.playerAttack(priorityEnemy.combatant.id)
        }
    }

    internal inner class Harness(initialState: GameSessionState? = null) : AutoCloseable {
        private val harnessScope = CoroutineScope(SupervisorJob(testScope.coroutineContext[Job]) + testDispatcher)
        private val reader = AssetJsonReader(DesktopAssetProvider(listOf(assetsDir)), moshi)
        val worldDataSource = WorldAssetDataSource(reader)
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
            val base = initialState ?: GameBootstrap.newGame(
                worldDataSource.loadCharacters(),
                itemRepository.allItems().toList()
            ).copy(
                worldId = "world_1",
                hubId = "hub_1_homestead",
                roomId = "pit_nova_bunk",
                progressionPrototypeVersion = 1,
                playerId = "nova",
                partyMembers = listOf("nova"),
                unlockedSkills = setOf("nova_arc_tether"),
                activeQuests = setOf("w1_mq01"),
                trackedQuestId = "w1_mq01",
                questStageById = mapOf("w1_mq01" to "wake_in_the_pit")
            )
            restore(base)
        }

        val inventoryService = InventoryService(itemRepository).apply {
            loadItems()
            restore(sessionStore.state.value.inventory)
        }
        private val bridge = SessionInventoryBridge(sessionStore, inventoryService)
        val craftingService = CraftingService(craftingDataSource, inventoryService, sessionStore)
        val levelingData = requireNotNull(worldDataSource.loadLevelingData())
        val levelingManager = LevelingManager(levelingData)
        val progressionData = requireNotNull(worldDataSource.loadProgressionData())
        val uiEventBus = UiEventBus()
        val promptManager = UIPromptManager()
        val questRuntimeManager = QuestRuntimeManager(questRepository, sessionStore, harnessScope, uiEventBus)
        val milestoneManager = MilestoneRuntimeManager(
            milestoneRepository, sessionStore, promptManager, harnessScope, sessionStore::applyCampaignMilestoneEffects
        )
        val environmentThemeManager = EnvironmentThemeManager(themeRepository)
        val cinematicService = CinematicService(cinematicDataSource)
        val cinematicCoordinator = CinematicCoordinator(cinematicService)
        val audioRouter = AudioRouter(AudioBindings())
        val voiceoverController = mock<VoiceoverController>()
        val shopRepository = ShopRepository(ShopAssetDataSource(reader)).apply { load() }
        val fishingService = FishingService(FishingAssetDataSource(reader), inventoryService, kotlin.random.Random(42), sessionStore, craftingService)
        val encounterCoordinator = EncounterCoordinator()
        val userSettingsFlow = MutableStateFlow(UserSettings())
        val userSettingsStore = mock<UserSettingsStore> { on { settings } doReturn userSettingsFlow }
        val saveRepository = mock<GameSaveRepository>()
        var dialogueTriggerListener: ((String) -> Boolean)? = null
        val dialogueService = DialogueService(
            dialogueDataSource.loadDialogue(),
            DialogueConditionEvaluator { cond -> isDialogueConditionMet(cond, sessionStore.state.value, inventoryService) },
            DialogueTriggerHandler { trig -> dialogueTriggerListener?.invoke(trig) ?: false }
        )
        val dispatchers: DispatcherProvider = object : DispatcherProvider {
            override val io: TestDispatcher = testDispatcher
            override val default: TestDispatcher = testDispatcher
            override val main: TestDispatcher = testDispatcher
        }

        val explorationVm = ExplorationController(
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
            tutorialManager = TutorialRuntimeManager(sessionStore, promptManager, null, harnessScope),
            promptManager = promptManager,
            fishingService = fishingService,
            saveRepository = saveRepository,
            encounterCoordinator = encounterCoordinator,
            userSettingsStore = userSettingsStore,
            eventDefinitions = eventDataSource.loadEvents(),
            bootstrapActions = emptyList(),
            dispatchers = dispatchers,
            telemetry = NoOpPlaytestTelemetry,
            dialogueTriggerBinder = { listener -> dialogueTriggerListener = listener }
        )

        val hubVm = HubController(
            worldAssets = worldDataSource,
            questRepository = questRepository,
            sessionStore = sessionStore,
            dispatchers = dispatchers,
            parentScope = harnessScope
        )
        val cachedStatusRegistry = StatusRegistry(worldDataSource.loadStatuses())

        init {
            settle()
        }

        fun restore(state: GameSessionState) {
            sessionStore.restore(state)
            inventoryService.restore(sessionStore.state.value.inventory)
            settle()
        }

        fun settle() {
            testDispatcher.scheduler.runCurrent()
            explorationVm.uiState.value.roomTransition?.takeIf { it.scriptedStyle != null }?.let {
                explorationVm.onScriptedTravelFinished(it.id)
                testDispatcher.scheduler.runCurrent()
            }
        }

        fun dismissAll() {
            repeat(8) {
                explorationVm.dismissNarration()
                explorationVm.dismissPrompt()
                explorationVm.dismissEventAnnouncement()
                settle()
            }
        }

        fun travelDirection(direction: String) {
            val before = explorationVm.uiState.value.currentRoom?.id
            explorationVm.travel(direction)
            settle()
            if (sessionStore.state.value.roomStates["admin_elevator"]?.get("mine_map_reveal_pending") == true &&
                "deep_mine" !in sessionStore.state.value.visitedNodes
            ) {
                hubVm.finishNodeReveal("deep_mine")
                hubVm.enterNode("deep_mine") { }
                settle()
            }
            val after = explorationVm.uiState.value.currentRoom?.id
            check(after != null && after != before) { "travel($direction) failed from $before" }
        }

        fun findBfsPath(startRoomId: String, targetRoomId: String): List<Pair<String, String>>? {
            if (startRoomId == targetRoomId) return emptyList()
            val queue = ArrayDeque<Pair<String, List<Pair<String, String>>>>()
            queue.add(startRoomId to emptyList())
            val visited = mutableSetOf(startRoomId)
            while (queue.isNotEmpty()) {
                val (cur, path) = queue.removeFirst()
                if (cur == targetRoomId) return path
                val room = roomsById[cur] ?: continue
                for ((dir, next) in room.connections) {
                    if (next !in visited && next in roomsById) {
                        visited.add(next)
                        queue.add(next to (path + (dir to next)))
                    }
                }
            }
            return null
        }

        fun navigateLegalPath(targetRoomId: String) {
            var cur = explorationVm.uiState.value.currentRoom?.id ?: sessionStore.state.value.roomId ?: error("No room")
            if (cur == targetRoomId) return
            val path = findBfsPath(cur, targetRoomId)
            if (path != null) {
                for ((dir, expected) in path) {
                    travelDirection(dir)
                    val arrived = sessionStore.state.value.roomId
                    if (arrived == targetRoomId) return
                    if (arrived != expected) {
                        navigateLegalPath(targetRoomId)
                        return
                    }
                }
                return
            }
            val targetNode = hubNodes.firstOrNull { targetRoomId in it.rooms } ?: error("No route $cur -> $targetRoomId")
            val currentNode = hubNodes.firstOrNull { cur in it.rooms }
            if (currentNode != null && !explorationVm.uiState.value.canReturnToHub) {
                findBfsPath(cur, currentNode.entryRoom)?.forEach { (dir, _) -> travelDirection(dir) }
            }
            check(explorationVm.uiState.value.canReturnToHub) { "Cannot return to hub from ${sessionStore.state.value.roomId}" }
            explorationVm.requestReturnToHub(); settle()
            hubVm.enterNode(targetNode.id) { }; settle()
            cur = sessionStore.state.value.roomId ?: error("Failed enter node")
            if (cur == targetRoomId) return
            findBfsPath(cur, targetRoomId)?.forEach { (dir, _) -> travelDirection(dir) }
        }

        fun performAction(actionId: String) {
            val match = explorationVm.uiState.value.actions.firstOrNull { action ->
                action.actionKey().contains(actionId, ignoreCase = true) ||
                    (action is GenericAction && action.actionEvent == actionId) ||
                    (action is ToggleAction && (action.actionEventOn == actionId || action.actionEventOff == actionId))
            } ?: error("No visible action '$actionId' in ${sessionStore.state.value.roomId}: ${explorationVm.uiState.value.actions}")
            explorationVm.onActionSelected(match)
            if (match is GenericAction && match.travelLabel != null && explorationVm.uiState.value.roomObjectOffer != null) {
                explorationVm.confirmRoomObject()
            }
            settle()
            while (cinematicCoordinator.state.value != null) {
                explorationVm.skipCinematic()
                settle()
            }
            settle()
        }

        fun finishDialogue(choiceId: String) {
            var steps = 0
            while (explorationVm.uiState.value.activeDialogue != null || cinematicCoordinator.state.value != null) {
                check(++steps <= 60) { "Dialogue stalled" }
                if (cinematicCoordinator.state.value != null) {
                    explorationVm.skipCinematic()
                    settle()
                    continue
                }
                val choices = explorationVm.uiState.value.dialogueChoices
                if (choices.isEmpty()) explorationVm.advanceDialogue()
                else explorationVm.onDialogueChoiceSelected((choices.firstOrNull { it.id == choiceId } ?: choices.first()).id)
                settle()
            }
        }

        fun talkToNpc(npcName: String, choiceId: String? = null) {
            explorationVm.onNpcInteraction(npcName)
            settle()
            finishDialogue(choiceId ?: "")
        }

        fun craftItem(recipeId: String, resultItemId: String) {
            explorationVm.openMenuOverlay(MenuTab.FIELD_KIT); settle()
            CraftingController(craftingService, inventoryService, sessionStore, testScope).use { bench ->
                bench.autoFill(recipeId); settle()
                check(bench.uiState.value.bench.canCraftSelection) { "Cannot craft $recipeId" }
                bench.craftFromBench(); settle()
            }
            explorationVm.onTinkeringCrafted(resultItemId)
            explorationVm.onTinkeringClosed()
            explorationVm.closeMenuOverlay()
            settle()
        }

        fun solveEchoTuning() {
            val action = explorationVm.uiState.value.actions.single {
                it is TuningPuzzleAction && it.puzzleId == "w1_echo_counter_tune"
            }
            explorationVm.onActionSelected(action); settle()
            val puzzle = requireNotNull(explorationVm.uiState.value.tuningPuzzle)
            puzzle.sliders.forEach { explorationVm.updateTuningSlider(it.id, it.target) }
            explorationVm.submitTuningPuzzle(); settle()
            while (cinematicCoordinator.state.value != null) {
                explorationVm.skipCinematic(); settle()
            }
        }

        fun restAtVisibleStop() {
            val stop = explorationVm.uiState.value.actions.filterIsInstance<RestStopAction>().first { it.cookSource == null }
            explorationVm.onActionSelected(stop)
            settle()
        }

        fun createPreviewCombat(enemyId: String): CombatController {
            val saved = sessionStore.state.value
            explorationVm.engageEnemy(enemyId); settle()
            if (enemyId == "the_iron_warden" && explorationVm.uiState.value.activeDialogue != null) {
                explorationVm.engageEnemy(enemyId); settle()
                while (explorationVm.uiState.value.activeDialogue != null) {
                    explorationVm.advanceDialogue(); settle()
                }
            }
            val descriptor = requireNotNull(moshi.adapter(EncounterDescriptor::class.java).fromJson(sessionStore.state.value.pendingBattleJson))
            val combat = createCombat(descriptor.enemies.map { it.enemyId }, 17, false)
            restore(saved)
            return combat
        }

        fun createCombat(encounterIds: List<String>, seed: Int, tutorialsEnabled: Boolean): CombatController {
            return CombatController(
                worldAssets = worldDataSource,
                combatEngine = CombatEngine(statusRegistry = cachedStatusRegistry, random = kotlin.random.Random(seed)),
                statusRegistry = cachedStatusRegistry,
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
                elapsedRealtime = { testDispatcher.scheduler.currentTime },
                random = SeededCombatRandom(seed)
            )
        }

        fun winCurrentEncounter(enemyId: String, seed: Int = 17) {
            explorationVm.engageEnemy(enemyId); settle()
            val descriptor = requireNotNull(moshi.adapter(EncounterDescriptor::class.java).fromJson(sessionStore.state.value.pendingBattleJson))
            val combat = createCombat(descriptor.enemies.map { it.enemyId }, seed, false)
            try {
                combat.onScreenReady()
                val actors = combat.playerParty.map { it.id }
                for (tick in 0 until 6000) {
                    testDispatcher.scheduler.advanceTimeBy(50)
                    testDispatcher.scheduler.runCurrent()
                    if (combat.lungeActorId.value != null) combat.onLungeFinished(combat.lungeToken.value)
                    if (combat.missLungeActorId.value != null) combat.onMissLungeFinished(combat.missLungeToken.value)
                    val state = requireNotNull(combat.combatState)
                    if (state.outcome != null) break
                    if (combat.buildHint.value != null) combat.dismissBuildHint()
                    actors.forEach(combat::selectReadyPlayer)
                    val actor = combat.awaitingAction.value ?: continue
                    chooseAndExecuteAction(combat, state, actor, actors, AuditPolicy.COORDINATED, true, false, null) {}
                }
                val victory = requireNotNull(combat.combatState?.outcome as? CombatOutcome.Victory) {
                    "Failed encounter $enemyId in ${sessionStore.state.value.roomId}"
                }
                val reward = victory.rewards
                explorationVm.onCombatVictory(
                    CombatResultPayload(
                        outcome = CombatResultPayload.Outcome.VICTORY,
                        enemyIds = combat.encounterEnemyIds,
                        roomId = combat.encounterRoomId,
                        sourcePartyId = descriptor.sourcePartyId,
                        rewardXp = reward.xp,
                        rewardAp = reward.ap,
                        rewardCredits = reward.credits,
                        rewardItems = reward.drops.associate { it.itemId to it.quantity }
                    )
                )
                settle()
            } finally {
                combat.close()
            }
        }

        override fun close() {
            explorationVm.close()
            hubVm.close()
            bridge.close()
            harnessScope.cancel()
        }
    }
}
