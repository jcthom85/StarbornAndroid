package com.example.starborn.domain.playtest

import com.example.starborn.core.MoshiProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.data.assets.WorldAssetDataSource
import com.example.starborn.data.repository.ThemeRepository
import com.example.starborn.domain.audio.AudioBindings
import com.example.starborn.domain.audio.AudioRouter
import com.example.starborn.domain.combat.*
import com.example.starborn.domain.inventory.InventoryService
import com.example.starborn.domain.inventory.ItemCatalog
import com.example.starborn.domain.leveling.CrewBuildPrototype as Crew
import com.example.starborn.domain.leveling.NovaBuildPrototype as Nova
import com.example.starborn.domain.leveling.LevelingManager
import com.example.starborn.domain.model.Item
import com.example.starborn.domain.model.Skill
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.domain.session.GameSessionStore
import com.example.starborn.domain.theme.EnvironmentThemeManager
import com.example.starborn.feature.combat.viewmodel.CombatController
import com.example.starborn.feature.combat.viewmodel.TargetRequirement
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import org.junit.Assert.*
import org.mockito.kotlin.*
import java.io.File
import kotlin.math.min

/** Paired seeded experiments through the real ATB controller. Outcomes are observations, not assertions of victory. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class CrewBalanceExperiment(private val reader: AssetJsonReader, private val dispatcher: TestDispatcher) {
    private val tempo = System.getenv("CREW_BALANCE_TEMPO") ?: "shipping"
    private val targeted = System.getenv("CREW_BALANCE_TARGETED") == "1"
    private val coverPolicy = System.getenv("CREW_BALANCE_COVER_POLICY") ?: "reactive"
    private val assets = WorldAssetDataSource(reader)
    private val output = File(System.getenv("CREW_BALANCE_REPORT")?.also {
        require(it.matches(Regex("[a-z0-9_-]+")))
    }?.let { "build/reports/crew-balance-experiments/$it" } ?: "build/reports/crew-balance").apply { mkdirs() }

    /** Explicit rule injection lets the same controller reproduce the original and candidate tempos. */
    private fun encounterTempo(): CrewEncounterTempo {
        require(tempo in setOf("shipping", "prior-opening", "baseline", "measured", "moderate", "strong"))
        require(coverPolicy in setOf("reactive", "skip", "proactive"))
        return when (tempo) {
            "prior-opening", "moderate" -> CrewEncounterTempo(lateEncounterPacingEnabled = false)
            "baseline" -> CrewEncounterTempo(20, 18, 18, 24, lateEncounterPacingEnabled = false)
            "measured" -> CrewEncounterTempo(12, 12, 12, 16, lateEncounterPacingEnabled = false)
            "strong" -> CrewEncounterTempo(2, 0, 0, 0, lateEncounterPacingEnabled = false)
            else -> CrewEncounterTempo()
        }
    }
    private val catalogItems = reader.readList<Item>("items.json").associateBy { it.id }
    private val catalog = object : ItemCatalog {
        override fun load() = Unit
        override fun findItem(idOrAlias: String) = catalogItems[idOrAlias]
    }
    private val themes = mock<ThemeRepository> {
        on { getTheme(any()) } doReturn null
        on { getStyle(any()) } doReturn null
    }
    private data class Scene(val checkpoint: String, val room: String, val enemies: List<String>)
    private val rooms = assets.loadRooms().associateBy { it.id }

    private fun authoredScene(checkpoint: String, roomId: String): Scene {
        val formation = rooms.getValue(roomId).enemyParties?.singleOrNull()
        return Scene(checkpoint, roomId, requireNotNull(formation) { "Expected one authored formation in $roomId" })
    }

    private val scenes = listOf(
        Scene("early", "foundry_waste_intake", listOf("slag_golem", "magma_drone")),
        Scene("early", "foundry_conveyor_belt", listOf("welder_bot", "magma_drone")),
        Scene("early", "foundry_titan_dock", listOf("titan_walker_boss")),
        authoredScene("middle", "orbital_executive_dock"),
        authoredScene("middle", "orbital_grand_concourse"),
        authoredScene("middle", "orbital_security_hub"),
        authoredScene("middle", "deep_tear"),
        Scene("late", "source_zeke_review_loop", listOf("manager_projection")),
        authoredScene("late", "source_memory_fragments"),
        Scene("late", "source_center", listOf("ascended_vale")),
        authoredScene("late", "source_spire_arena"),
        authoredScene("early", "foundry_power_core_scale_final")
    )
    private val builds = linkedMapOf(
        "protection" to listOf("Saboteur", "Protector", "Field Medic", "Precision"),
        "break" to listOf("Saboteur", "Disruptor", "Controller", "Tactical"),
        "precision" to listOf("Improviser", "Disruptor", "Field Medic", "Precision"),
        "unspent" to emptyList()
    )

    private fun comparisonSeeds() = (System.getenv("CREW_BALANCE_SEEDS") ?: "3,17,29,41,53,67,79,97,101,113,127,139,151,163,179,191").split(',').map { it.trim().toInt() }

    private fun comparisonDock(afterDock: GameSessionState): GameSessionState {
        // Preserve the route result separately when comparing both builds from an identical save.
        val sessions = MoshiProvider.instance.adapter(GameSessionState::class.java)
        val dockStart = System.getenv("CREW_BALANCE_DOCK_FIXTURE")?.let { path ->
            val frozen = requireNotNull(sessions.fromJson(File(path).readText()))
            require("ms_w5_fighter_screen_broken" in frozen.completedMilestones)
            File(output, "earned-after-dock.json").writeText(sessions.toJson(afterDock))
            frozen
        } ?: afterDock
        File(output, "after-dock.json").writeText(sessions.toJson(dockStart))
        return dockStart
    }

    /** Synthetic level jump. Vary only ownership, so an unchanged no-upgrade cell is a negative control. */
    fun compareNovaWeaponUpgrades() {
        check(!CombatPlaytestBridge.isOpMode && !targeted && tempo == "shipping" && coverPolicy == "reactive")
        val late = requireNotNull(assets.loadCrewCheckpoint("late"))
        val store = GameSessionStore().apply { restore(late) }
        val leveling = LevelingManager(requireNotNull(assets.loadLevelingData()))
        com.example.starborn.domain.leveling.ExplorationXpAwarder(store, leveling,
            requireNotNull(assets.loadProgressionData())).award(leveling.levelBounds(12).first - late.playerXp)
        val full = store.state.value
        val plasma = "nova_plasma_burst"
        val rend = "nova_rend_round"
        assertEquals(12, full.partyMemberLevels["nova"])
        assertTrue(full.unlockedSkills.containsAll(setOf(plasma, rend)))
        val variants = mapOf("both" to emptySet(), "plasma" to setOf(rend),
            "rend" to setOf(plasma), "neither" to setOf(plasma, rend))
        val adapter = MoshiProvider.instance.adapter(Map::class.java)
        val seeds = comparisonSeeds()
        File(output, "upgrades.jsonl").bufferedWriter().use { writer ->
            for (scene in scenes.filter { it.checkpoint == "late" }) for (build in builds.keys)
                for (seed in seeds) for (policy in listOf("tactical", "momentum", "one-basic"))
                    for ((label, excluded) in variants) {
                        val snapshot = full.copy(unlockedSkills = full.unlockedSkills - excluded)
                        val row = fight(snapshot, scene, build, seed, policy, label, writeTrace = false, observe = true)
                        assertEquals(0, row["rejectedCommands"])
                        assertNotEquals("timeout", row["outcome"])
                        writer.appendLine(adapter.toJson(row))
                    }
        }
    }

    /** Matched controls and Nova-only choices. No changes to the original matrix or the live controller. */
    fun compareSaving(afterDock: GameSessionState) {
        check(!CombatPlaytestBridge.isOpMode && !targeted && tempo == "shipping" && coverPolicy == "reactive")
        val seeds = comparisonSeeds()
        require(seeds.isNotEmpty() && seeds.distinct() == seeds)
        val checkpoints = scenes.map { it.checkpoint }.distinct().associateWith {
            requireNotNull(assets.loadCrewCheckpoint(it))
        }
        val dock = comparisonDock(afterDock)
        val ring = checkpoints.getValue("middle")
        val hpOnly = ring.copy(partyMemberHp = ring.partyMemberHp + ("nova" to 170))
        val source = checkpoints.getValue("late")
        val launcher = "nova_rocket_launcher"
        val charged = source.copy(inventory = source.inventory + (launcher to 1),
            equippedWeapons = source.equippedWeapons + ("nova" to launcher))
        val silence = Scene("late", "source_center", listOf("ascended_god"))
        val policies = listOf("tactical", "momentum", "respond", "bank", "reserve", "one-basic")
        val launcherPolicies = policies + listOf("finish", "tactical-finish")
        val adapter = MoshiProvider.instance.adapter(Map::class.java)
        val failures = mutableListOf<String>()
        var count = 0
        File(output, "saving.jsonl").bufferedWriter().use { writer ->
            for (scene in scenes + silence) for (build in builds.keys) for (seed in seeds) {
                fun compare(start: String, snapshot: GameSessionState) {
                    for (policy in if (start == "charged") launcherPolicies else policies) {
                        fun play() = fight(snapshot, scene, build, seed, policy, start, writeTrace = false, observe = true)
                        val row = play()
                        if (scene == scenes.first() && seed == seeds.first() && build == "protection")
                            assertEquals("Seeded replay of $policy", row, play())
                        writer.appendLine(adapter.toJson(row))
                        count++
                        if (row["outcome"] == "timeout" || row["rejectedCommands"] != 0)
                            failures += "$start ${scene.room} $build $seed $policy"
                    }
                }
                compare(if (scene == silence) "silence" else "earned", checkpoints.getValue(scene.checkpoint))
                if (scene.checkpoint == "middle") {
                    compare("hp-only", hpOnly)
                    if (scene.room != "orbital_executive_dock") compare("after-dock", dock)
                }
                if (scene != silence && build == "protection" && scene.room in setOf("source_memory_fragments", "source_center"))
                    compare("charged", charged)
            }
        }
        assertEquals((20 * builds.size * policies.size + 2 * launcherPolicies.size) * seeds.size, count)
        assertTrue("Unresolved or rejected commands in $failures", failures.isEmpty())
    }

    fun compareConstruct(earned: List<EarnedFight>, afterDock: GameSessionState, recovery: Boolean = false) {
        check(!CombatPlaytestBridge.isOpMode && !targeted && tempo == "shipping" && coverPolicy == "reactive")
        val ring = requireNotNull(assets.loadCrewCheckpoint("middle"))
        val late = requireNotNull(assets.loadCrewCheckpoint("late"))
        val dock = comparisonDock(afterDock)
        val deep = authoredScene("middle", "deep_tear")
        val silence = Scene("late", "source_center", listOf("ascended_god"))
        val attacks = assets.loadSkills(1).filter { it.basePower > 0 && !CombatElements.isHealing(it) }.map { it.id }.toSet()
        val adapter = MoshiProvider.instance.adapter(Map::class.java)
        val timeouts = mutableListOf<String>()
        // At one fixed pip, "banked" is identical to "first". Keep the historical panel intact.
        val plans = if (recovery) listOf("normal", "first", "save", "save-cast")
            else listOf("normal", "banked", "first", "save", "save-cast")
        val filename = if (recovery) "passive.jsonl" else "construct.jsonl"
        File(output, filename).bufferedWriter().use { writer ->
            fun compare(save: GameSessionState, scene: Scene, build: String, label: String, allocate: Boolean) {
                val policy = if (scene.room == "deep_tear") "area-break" else "momentum"
                assertTrue("source_art_construct" in save.unlockedSkills)
                if (recovery) assertTrue("nova_link" in save.unlockedSkills)
                for (seed in comparisonSeeds()) for (plan in plans) {
                    val strategy = if (plan.startsWith("save")) "bank" else policy
                    val row = fight(save, scene, build, seed, strategy, label, writeTrace = false,
                        allocateBuild = allocate, observe = true, focus = true, trial = ConstructTrial(plan, attacks),
                        recovery = if (recovery) LinkRecoveryTrial() else null)
                    writer.appendLine(adapter.toJson(row))
                    assertEquals(0, row["rejectedCommands"])
                    if (row["outcome"] == "timeout") timeouts += "$label/$build/$seed/$plan"
                }
            }
            for (build in builds.keys) {
                compare(ring, deep, build, "earned", true)
                compare(ring.copy(partyMemberHp = ring.partyMemberHp + ("nova" to 170)), deep, build, "hp-only", true)
                compare(dock, deep, build, "after-dock", true)
                compare(late, silence, build, "silence", true)
            }
            for (route in listOf("main", "optional")) for (id in listOf("compliance_avatar", "ascended_god")) {
                val (_, live, enemies) = earned.single { it.route == route && id in it.enemies }
                // Link now affects the approach too. Optionally hold HP and stock to 4g arrivals
                // while preserving the real route's gear, progression, crew and skill ownership.
                val fixture = System.getenv("LINK_ARRIVALS")?.takeIf { recovery }
                val save = if (fixture == null) live else {
                    val frozen = requireNotNull(MoshiProvider.instance.adapter(GameSessionState::class.java)
                        .fromJson(File(fixture, "$route-$id.json").readText()))
                    require(frozen.partyMemberHp.keys == live.partyMembers.toSet() && frozen.inventory.isNotEmpty())
                    live.copy(partyMemberHp = frozen.partyMemberHp, inventory = frozen.inventory)
                }
                val scene = Scene("route", requireNotNull(save.roomId), enemies)
                compare(save, scene, route, id, false)
                if (route == "main" && id == "ascended_god") {
                    compare(save.copy(partyMemberHp = save.partyMemberHp + ("zeke" to 530)), scene, route, "silence-530", false)
                }
            }
        }
        assertTrue("Bounded fights must resolve. Timed out $timeouts", timeouts.isEmpty())
    }

    /** Measure the two stress cases and the earned fights. Keep the five-minute bound. */
    fun compareFocus(earned: List<EarnedFight>, afterDock: GameSessionState) {
        check(!CombatPlaytestBridge.isOpMode && !targeted && tempo == "shipping" && coverPolicy == "reactive")
        val seeds = comparisonSeeds()
        require(seeds.isNotEmpty() && seeds.distinct() == seeds)
        val ring = requireNotNull(assets.loadCrewCheckpoint("middle"))
        val late = requireNotNull(assets.loadCrewCheckpoint("late"))
        val dock = comparisonDock(afterDock)
        val deep = authoredScene("middle", "deep_tear")
        val silence = Scene("late", "source_center", listOf("ascended_god"))
        val deepPolicies = listOf("momentum", "momentum-no-link", "respond", "one-basic", "bank", "area", "area-break")
        val silencePolicies = listOf("power-low", "rescue", "rescue-no-link", "after-loss", "solo-build", "momentum", "momentum-no-link", "one-basic")
        val adapter = MoshiProvider.instance.adapter(Map::class.java)
        val timeouts = mutableListOf<String>()
        File(output, "focus.jsonl").bufferedWriter().use { writer ->
            fun compare(save: GameSessionState, scene: Scene, build: String, label: String,
                        policies: List<String>, allocate: Boolean, sink: java.io.BufferedWriter = writer) {
                for (seed in seeds) for (policy in policies) {
                    val row = fight(save, scene, build, seed, policy, label, writeTrace = false,
                        allocateBuild = allocate, observe = true, focus = true)
                    sink.appendLine(adapter.toJson(row))
                    assertEquals(0, row["rejectedCommands"])
                    if (row["outcome"] == "timeout") timeouts += "$label/$build/$seed/$policy"
                }
            }
            for (build in builds.keys) {
                compare(ring, deep, build, "earned", deepPolicies, true)
                compare(ring.copy(partyMemberHp = ring.partyMemberHp + ("nova" to 170)), deep, build, "hp-only", deepPolicies, true)
                compare(dock, deep, build, "after-dock", deepPolicies, true)
                compare(late, silence, build, "silence", silencePolicies, true)
            }
            for (route in listOf("main", "optional")) {
                val fights = earned.filter { it.route == route }
                for (id in listOf("compliance_avatar", "ascended_god")) assertEquals(1, fights.count { id in it.enemies })
                assertTrue(fights.any { NovaWeaponUpgrades.REND in it.save.unlockedSkills })
                for ((_, save, enemies) in fights) {
                    val scene = Scene("route", requireNotNull(save.roomId), enemies)
                    val id = enemies.first()
                    val policies = when (id) {
                        "compliance_avatar" -> deepPolicies
                        "ascended_god" -> silencePolicies
                        else -> listOf("momentum")
                    }
                    val hasRend = NovaWeaponUpgrades.REND in save.unlockedSkills
                    compare(save, scene, route, id, if (hasRend) policies + listOf("rend", "rend-build") else policies, false)
                    // Keep the actual arrival above. Separately restore the main route's pre-Lens HP
                    // to distinguish in-fight changes from damage avoided earlier in the campaign.
                    if (route == "main" && id == "ascended_god" && hasRend) {
                        val held = save.copy(partyMemberHp = save.partyMemberHp + ("zeke" to 530))
                        File(output, "silence-530.jsonl").bufferedWriter().use { control ->
                            compare(held, scene, route, id, policies + listOf("rend", "rend-build"), false, control)
                            compare(held.copy(unlockedSkills = held.unlockedSkills - NovaWeaponUpgrades.REND),
                                scene, route, id, listOf("no-rend", "rend-build-control"), false, control)
                        }
                    }
                    // A separate sensitivity copy isolates the passive payoff under identical intent.
                    if (hasRend) compare(save.copy(unlockedSkills = save.unlockedSkills - NovaWeaponUpgrades.REND),
                        scene, route, id, listOf("no-rend", "rend-build-control"), false)
                }
            }
        }
        assertTrue("Bounded fights must resolve. Timed out $timeouts", timeouts.isEmpty())
    }

    /** Independent from run() so the historical reports remain directly comparable. */
    fun compareEconomy(afterDock: GameSessionState) {
        check(!CombatPlaytestBridge.isOpMode && !targeted && tempo == "shipping" && coverPolicy == "reactive")
        val seeds = comparisonSeeds()
        require(seeds.isNotEmpty() && seeds.distinct() == seeds)
        val checkpoints = scenes.map { it.checkpoint }.distinct().associateWith {
            requireNotNull(assets.loadCrewCheckpoint(it))
        }
        val ring = checkpoints.getValue("middle")
        val source = checkpoints.getValue("late")
        val silence = Scene("late", "source_center", listOf("ascended_god"))
        val policies = listOf("basic", "power-low", "power-max", "tactical", "momentum")
        val rows = mutableListOf<Map<String, Any>>()
        val dockStart = comparisonDock(afterDock)
        val adapter = MoshiProvider.instance.adapter(Map::class.java)
        File(output, "economy.jsonl").bufferedWriter().use { writer ->
            fun sample(snapshot: GameSessionState, scene: Scene, build: String, seed: Int,
                       policy: String, start: String, replay: Boolean = false) {
                fun play() = fight(snapshot, scene, build, seed, policy, start, writeTrace = false, observe = true)
                val row = play()
                if (replay) assertEquals("Repeat all decisions", row, play())
                writer.appendLine(adapter.toJson(row))
                if (policy in setOf("power-low", "power-max", "chassis", "reactive", "basic")) {
                    assertEquals("No offense policy may use items", 0, row["itemsUsed"])
                    if (policy == "basic") assertTrue((row.getValue("skillsUsed") as Map<*, *>).isEmpty())
                }
                if (policy == "skip-link") assertFalse("nova_link" in (row.getValue("skillsUsed") as Map<*, *>))
                rows += row - "decisions"
            }
            for (scene in scenes + silence) for (build in builds.keys) for (seed in seeds) {
                val snapshot = checkpoints.getValue(scene.checkpoint)
                for (policy in policies) {
                    sample(snapshot, scene, build, seed, policy, if (scene == silence) "silence" else "earned",
                        replay = scene == scenes.first() && build == "protection" && seed == seeds.first())
                }
                if (scene.room == "foundry_titan_dock") {
                    sample(snapshot, scene, build, seed, "chassis", "titan")
                    sample(snapshot, scene, build, seed, "reactive", "titan")
                }
                if (scene.checkpoint == "middle") {
                    // Change Nova's HP alone, leaving everyone else's HP, supplies and tempo untouched.
                    val control = ring.copy(partyMemberHp = ring.partyMemberHp + ("nova" to 170))
                    // Withhold the optional cast in the driver only. Everything remains available in game.
                    sample(ring, scene, build, seed, "skip-link", "earned")
                    for (policy in listOf("tactical", "skip-link")) {
                        sample(control, scene, build, seed, policy, "hp-only")
                        if (scene.room != "orbital_executive_dock") {
                            sample(dockStart, scene, build, seed, policy, "after-dock")
                        }
                    }
                }
            }
            // Only Nova's equipment varies. No demonstration turns. The Laser Blaster is already owned.
            val weapons = mapOf("laser" to "nova_laser_blaster", "spread" to "nova_plasma_shotgun",
                "charged" to "nova_rocket_launcher", "shock" to "nova_shift_breaker", "shock-mod" to "nova_shift_breaker")
            check(source.inventory.getOrDefault("nova_laser_blaster", 0) > 0)
            for ((label, weapon) in weapons) {
                val mods = if (label == "shock-mod") mapOf("nova:weapon_mod1" to "mod_corrosive_rounds") else emptyMap()
                val gear = source.copy(
                    inventory = source.inventory + (mods.values + weapon).associateWith { 1 },
                    equippedWeapons = source.equippedWeapons + ("nova" to weapon),
                    equippedItems = source.equippedItems + mods
                )
                for (scene in scenes.filter { it.room in setOf("source_memory_fragments", "source_center") })
                    for (seed in seeds) for (policy in listOf("basic", "tactical", "momentum")) {
                        sample(gear, scene, "protection", seed, policy, label)
                    }
            }
        }
        val timeouts = rows.filter { it["outcome"] == "timeout" }.map { row ->
            listOf("start", "room", "build", "seed", "policy").joinToString("/") { row.getValue(it).toString() }
        }
        assertTrue("Bounded fights must resolve. Timed out $timeouts", timeouts.isEmpty())
        assertTrue("No rejected commands", rows.all { it["rejectedCommands"] == 0 })
    }

    fun run(prepared: Map<String, GameSessionState>, preparationLog: List<String>) {
        check(!CombatPlaytestBridge.isOpMode)
        val seeds = comparisonSeeds()
        val checkpoints = listOf("early", "middle", "late").associateWith { requireNotNull(assets.loadCrewCheckpoint(it)) }
        val adapter = MoshiProvider.instance.adapter(GameSessionState::class.java).indent("  ")
        prepared.forEach { (id, snapshot) ->
            assertTrue(snapshot.pendingBattleJson.isBlank())
            assertNull(snapshot.battleCheckpoint)
            // Preparation only lands, walks and rests. Loading the early checkpoint must
            // not inherit later quest tasks and earn a phantom completion/level-up.
            assertEquals(checkpoints.getValue(id).playerAp, snapshot.playerAp)
            File(output, "prepared-$id.json").writeText(adapter.toJson(snapshot))
        }
        File(output, "preparation.txt").writeText("Public movement, equip, sale, purchase, meal consumption and rest from packaged middle checkpoint.\n" + preparationLog.joinToString("\n"))
        File(output, "parameters.txt").writeText("tempo=$tempo targeted=$targeted coverPolicy=$coverPolicy\n")
        val selectedScenes = if (targeted) scenes.filter { it.room in setOf("orbital_executive_dock", "source_memory_fragments") } else scenes
        val rows = mutableListOf<Map<String, Any>>()
        if (!targeted) for (scene in selectedScenes) for (build in builds.keys) for (seed in seeds) {
            rows += fight(requireNotNull(checkpoints[scene.checkpoint]), scene, build, seed, "tactical", "earned")
        }
        // Paired policy sensitivity after identical public rest/supply preparation.
        for (scene in selectedScenes) for (build in builds.keys)
            for (seed in seeds) for (policy in listOf("tactical", "aggressive")) {
                rows += fight(prepared.getValue(scene.checkpoint), scene, build, seed, policy, "prepared")
            }
        // Reusing exactly the same inputs must reproduce the entire observation, not just win/loss.
        val repeat = fight(prepared.getValue("middle"), scenes[3], "protection", seeds.first(), "tactical", "prepared", writeTrace = false)
        assertEquals(rows.single { it["checkpoint"] == "middle" && it["room"] == scenes[3].room && it["build"] == "protection" && it["seed"] == seeds.first() && it["policy"] == "tactical" && it["start"] == "prepared" }, repeat)
        File(output, "results.json").writeText(MoshiProvider.instance.adapter(List::class.java).indent("  ").toJson(rows))
        val headers = listOf("checkpoint", "start", "room", "build", "policy", "seed", "outcome", "playerActions", "enemyActions", "knockouts", "itemsUsed", "incomingDamage", "healing", "combatMs", "unusedAp")
        File(output, "results.csv").writeText(headers.joinToString(",") + "\n" + rows.joinToString("\n") { row -> headers.joinToString(",") { row.getValue(it).toString() } } + "\n")
        writeSummary(rows, seeds)
        val chains = mutableListOf<Map<String, Any>>()
        if (!targeted) for (build in builds.keys) for (seed in seeds) for (policy in listOf("tactical", "aggressive")) {
            var carry = allocate(prepared.getValue("middle"), build)
            for ((index, scene) in scenes.filter { it.checkpoint == "middle" && it.room != "orbital_grand_concourse" }.withIndex()) {
                val row = fight(carry, scene, build, seed + index, policy, "attrition", allocateBuild = false) { carry = it }
                chains += row
                if (row["outcome"] != "victory") break
            }
        }
        File(output, "attrition.json").writeText(MoshiProvider.instance.adapter(List::class.java).indent("  ").toJson(chains))
        assertTrue(chains.none { it["outcome"] == "timeout" || it["rejectedCommands"] != 0 })
        assertTrue("Unresolved bounded battles; inspect results before interpreting balance", rows.none { it["outcome"] == "timeout" })
        assertTrue("Rejected player commands invalidate a comparison", rows.all { it["rejectedCommands"] == 0 })
        if (System.getenv("CREW_BALANCE_COMPARE_PROTOTYPE") == "1") {
            comparePrototypeGear(prepared.getValue("late"), seeds)
        }
    }

    private fun comparePrototypeGear(snapshot: GameSessionState, seeds: List<Int>) {
        val mods = mapOf(
            "nova:weapon_mod1" to "cryo_bypass",
            "zeke:armor_mod1" to "relic_mod_graviton_matrix",
            "orion:armor_mod1" to "astral_weave_mod",
            "gh0st:weapon_mod1" to "catalytic_trigger"
        )
        val items = mods.values.toSet() + "nova_shift_breaker"
        check(items.all { (snapshot.inventory[it] ?: 0) > 0 })
        val equipped = snapshot.copy(
            equippedItems = snapshot.equippedItems + mods,
            equippedWeapons = snapshot.equippedWeapons + ("nova" to "nova_shift_breaker")
        )
        val rows = scenes.filter { it.checkpoint == "late" }.flatMap { scene ->
            seeds.flatMap { seed ->
                listOf(false, true).map { enabled ->
                    fight(equipped, scene, "protection", seed, "tactical",
                        if (enabled) "effects-on" else "effects-off", prototypeEffects = enabled)
                }
            }
        }
        assertTrue(rows.none { it["outcome"] == "timeout" || it["rejectedCommands"] != 0 })
        File(output, "prototype-pairs.json").writeText(MoshiProvider.instance.adapter(List::class.java).indent("  ").toJson(rows))
    }

    fun compareLateGear(ring: GameSessionState, source: GameSessionState) {
        val groupWeapons = mapOf(
            "nova" to "nova_plasma_shotgun", "zeke" to "zeke_quake_knuckles",
            "orion" to "orion_halo_array", "gh0st" to "gh0st_splitter_edge"
        )
        val ringFocus = mapOf(
            "nova" to "nova_caliper_carbine", "zeke" to "zeke_maul_gauntlet",
            "orion" to "orion_lifeline_focus", "gh0st" to "gh0st_void_fang"
        )
        val sourceFocus = ringFocus + ("gh0st" to "gh0st_quiet_edge")
        val signature = mapOf(
            "nova" to "nova_shift_breaker", "zeke" to "zeke_breaker_gauntlets",
            "orion" to "orion_aethel_chorus", "gh0st" to "gh0st_elara_refrain"
        )
        val fast = mapOf(
            "nova" to "nova_flux_liner", "zeke" to "zeke_surge_harness",
            "orion" to "orion_driftweave_cloak", "gh0st" to "gh0st_phaseweave_jacket"
        )
        val durable = mapOf(
            "nova" to "nova_helioguard_plate", "zeke" to "zeke_bulwark_plate",
            "orion" to "orion_ward_coat", "gh0st" to "gh0st_nullguard_coat"
        )
        val encounters = listOf(
            authoredScene("middle", "orbital_security_hub") to ring,
            authoredScene("middle", "deep_tear") to ring,
            authoredScene("late", "source_memory_fragments") to source,
            Scene("late", "source_center", listOf("ascended_vale")) to source
        )
        val rows = buildList {
            for ((scene, snapshot) in encounters) {
                val focused = if (scene.checkpoint == "middle") ringFocus else sourceFocus
                val loadouts = linkedMapOf("group-fast" to (groupWeapons to fast),
                    "focus-fast" to (focused to fast), "focus-durable" to (focused to durable))
                if (scene.checkpoint == "late") loadouts["signature-fast"] = signature to fast
                for ((label, gear) in loadouts) {
                    val (weapons, armors) = gear
                    val selectedGear = (weapons.values + armors.values).associateWith {
                        snapshot.inventory.getOrDefault(it, 0).coerceAtLeast(1)
                    }
                    val equipped = snapshot.copy(
                        inventory = snapshot.inventory + selectedGear,
                        equippedWeapons = weapons,
                        equippedArmors = armors
                    )
                    for (seed in listOf(3, 17, 29, 41, 53, 67)) {
                        add(fight(equipped, scene, "protection", seed, "tactical", label,
                            openingGroupBasics = label == "group-fast"))
                    }
                }
            }
        }
        File(output, "late-gear-pairs.json").writeText(MoshiProvider.instance.adapter(List::class.java).indent("  ").toJson(rows))
        assertTrue("All paired fights must resolve using valid commands",
            rows.all { it["outcome"] != "timeout" && it["rejectedCommands"] == 0 })
        for (room in listOf("orbital_security_hub", "source_memory_fragments")) {
            val group = rows.filter { it["room"] == room && it["start"] == "group-fast" }
            assertTrue("$room group weapons must hit multiple enemies in one command",
                group.all { (it.getValue("widestBasic") as Int) >= 2 })
            assertTrue("$room enemies still get actions against group weapons",
                group.all { (it.getValue("enemyActions") as Int) > 0 })
        }
        val vale = rows.filter { it["room"] == "source_center" }
        assertTrue("Vale must complete Accusation in every loadout and seed",
            vale.all { it["firstEnemySkill"] == "source_accuse" })
        assertTrue("Player interruptions still cancel Vale's windups",
            vale.any { (it.getValue("enemyInterruptions") as Int) > 0 })
        val wounded = source.copy(
            partyMemberHp = source.partyMemberHp + ("zeke" to 120),
            inventory = source.inventory + ("orion_lifeline_focus" to 1),
            equippedWeapons = source.equippedWeapons + ("orion" to "orion_lifeline_focus")
        )
        val rescue = fight(wounded, authoredScene("late", "source_memory_fragments"), "protection",
            17, "tactical", "lifeline-rescue", woundedSupportTarget = "zeke")
        assertEquals(1, (rescue["passives"] as Map<*, *>)["Lifeline Focus"])
    }

    private fun allocate(snapshot: GameSessionState, build: String): GameSessionState {
        val store = GameSessionStore().apply { restore(snapshot) }
        if (build == "unspent") return store.state.value
        val branches = builds.getValue(build)
        val selected = Crew.trees.mapIndexed { index, tree -> tree.branches.getValue(branches[index]) }
        val capped = "ms_w4_mq20_complete" in snapshot.completedMilestones
        selected.forEachIndexed { index, path ->
            val rank = if (!capped) 3 else if (snapshot.playerAp == 36 && index == (if (build == "protection") 0 else if (build == "break") 3 else 2)) 3 else 4
            path.take(rank).forEach { assertTrue("$build purchase ${it.id}", store.purchasePrototypeNode(it.id)) }
        }
        if (snapshot.playerAp in setOf(26, 28)) {
            (0 until snapshot.playerAp - 24).forEach { index ->
                val other = Crew.trees[index].branches.filterKeys { it != branches[index] }.values.single().first()
                assertTrue(store.purchasePrototypeNode(other.id))
            }
        } else if (snapshot.playerAp == 44) {
            val other = Crew.zeke.branches.filterKeys { it != branches[1] }.values.single()
            other.take(2).forEach { assertTrue(store.purchasePrototypeNode(it.id)) }
            val novaOther = Crew.trees[0].branches.filterKeys { it != branches[0] }.values.single().first()
            assertTrue(store.purchasePrototypeNode(novaOther.id))
        }
        assertEquals("Equal AP investment for $build", 0, store.state.value.playerAp)
        assertEquals(snapshot.playerAp, store.state.value.purchasedSkillNodes.values.sum())
        return store.state.value
    }

    private fun fight(snapshot: GameSessionState, scene: Scene, build: String, seed: Int, policy: String,
                      start: String, writeTrace: Boolean = true, allocateBuild: Boolean = true,
                      prototypeEffects: Boolean? = null, openingGroupBasics: Boolean = false,
                      woundedSupportTarget: String? = null, observe: Boolean = false, focus: Boolean = false,
                      trial: ConstructTrial? = null, recovery: LinkRecoveryTrial? = null,
                      onComplete: (GameSessionState) -> Unit = {}): Map<String, Any> {
        val initial = (if (allocateBuild) allocate(snapshot, build) else snapshot).copy(roomId = scene.room, pendingBattleJson = "", battleCheckpoint = null)
        val session = GameSessionStore().apply { restore(initial) }
        val encounterCatalog = if (prototypeEffects == false) object : ItemCatalog by catalog {
            override fun findItem(idOrAlias: String): Item? = catalog.findItem(idOrAlias)?.let { item ->
                if (item.equipment?.slot == "mod") item.copy(equipment = item.equipment?.copy(passiveId = null)) else item
            }
        } else catalog
        val inventory = InventoryService(encounterCatalog).apply { loadItems(); restore(initial.inventory) }
        val registry = StatusRegistry(assets.loadStatuses())
        val engine = CombatEngine(statusRegistry = registry, random = kotlin.random.Random(seed))
        val vm = CombatController(assets, engine, registry,
            session, inventory, encounterCatalog, LevelingManager(requireNotNull(assets.loadLevelingData())),
            requireNotNull(assets.loadProgressionData()), AudioRouter(AudioBindings()), themes,
            EnvironmentThemeManager(themes), EncounterCoordinator(), scene.enemies,
            tutorialsEnabled = false, elapsedRealtime = { dispatcher.scheduler.currentTime }, random = SeededCombatRandom(seed),
            crewEncounterTempo = encounterTempo())
        val beginning = requireNotNull(vm.combatState)
        recovery?.protection?.sample(beginning)
        val started = dispatcher.scheduler.currentTime
        val knockouts = mutableSetOf<String>()
        val broken = mutableMapOf<String, Int>()
        var previous = beginning
        val decisions = mutableListOf<Map<String, Any>>()
        var commands = 0
        var rejected = 0
        try {
            vm.onScreenReady()
            for (tick in 0 until 6000) {
                dispatcher.scheduler.advanceTimeBy(50)
                dispatcher.scheduler.runCurrent()
                if (vm.lungeActorId.value != null) vm.onLungeFinished(vm.lungeToken.value)
                if (vm.missLungeActorId.value != null) vm.onMissLungeFinished(vm.missLungeToken.value)
                val current = requireNotNull(vm.combatState)
                recovery?.protection?.sample(current)
                current.combatants.forEach { (id, actor) ->
                    if (id in initial.partyMembers && !actor.isAlive && previous.combatants[id]?.isAlive == true) knockouts += id
                    if (actor.breakTurns > 0 && previous.combatants[id]?.breakTurns == 0) broken[id] = broken.getOrDefault(id, 0) + 1
                }
                previous = current
                if (current.outcome != null || commands >= 200) break
                initial.partyMembers.forEach(vm::selectReadyPlayer)
                val actorId = vm.awaitingAction.value ?: continue
                val logSize = current.log.size
                val observation = if (observe) CrewDecision(vm, current, actorId, dispatcher.scheduler.currentTime - started) else null
                var savingChoice: String? = null
                if (woundedSupportTarget != null &&
                    current.log.none { it is CombatLogEntry.PassiveTriggered && it.turnGaugeGain != null }) {
                    if (actorId == "orion") {
                        val patch = vm.skillsForPlayer(actorId).single { it.id == Crew.PATCH_SKILL }
                        val previousGauge = vm.atbMeters.value.getValue(woundedSupportTarget)
                        vm.useSkill(patch, listOf(woundedSupportTarget))
                        val gain = vm.combatState!!.log.drop(logSize).filterIsInstance<CombatLogEntry.PassiveTriggered>()
                            .single { it.turnGaugeGain != null }.turnGaugeGain
                        assertEquals(TurnGaugeGain(woundedSupportTarget, .20f), gain)
                        assertEquals((previousGauge + .20f).coerceAtMost(1f),
                            vm.atbMeters.value.getValue(woundedSupportTarget), .0001f)
                    } else {
                        vm.guard()
                    }
                } else if (trial?.tryCast(vm, current, actorId) != true) {
                    command(vm, current, actorId, policy, prototypeEffects != null, openingGroupBasics, registry) { savingChoice = it }
                }
                dispatcher.scheduler.runCurrent()
                commands++
                // Basics can commit after the lunge callback; allow that before measuring rejection.
                if (vm.lungeActorId.value != null) vm.onLungeFinished(vm.lungeToken.value)
                if (vm.missLungeActorId.value != null) vm.onMissLungeFinished(vm.missLungeToken.value)
                observation?.resolve(requireNotNull(vm.combatState))?.let { decision ->
                    recovery?.observe(current, requireNotNull(vm.combatState), actorId, decisions.size)
                    val details = if (focus) decision + FocusedCombat.observe(current, requireNotNull(vm.combatState), actorId, registry) else decision
                    decisions += savingChoice?.let { details + ("savingChoice" to it) } ?: details
                }
                if (vm.combatState!!.log.drop(logSize).none { it is CombatLogEntry.ActionQueued && it.actorId == actorId } &&
                    vm.combatState!!.log.drop(logSize).none { it is CombatLogEntry.TurnSkipped && it.actorId == actorId }) rejected++
            }
            val end = requireNotNull(vm.combatState)
            val actions = end.log.filterIsInstance<CombatLogEntry.ActionQueued>()
            val enemySkips = end.log.filterIsInstance<CombatLogEntry.TurnSkipped>().filter { it.actorId !in initial.partyMembers }
            val enemyPreparationCount = enemySkips.count { it.reason.startsWith("Preparing ") }
            val enemyActionRows = actions.filter { it.actorId !in initial.partyMembers }
            val enemyDamageEvents = end.log.filterIsInstance<CombatLogEntry.Damage>()
                .count { it.targetId in initial.partyMembers && it.sourceId !in initial.partyMembers && it.amount > 0 }
            val skills = actions.mapNotNull { it.action as? CombatAction.SkillUse }
            val items = actions.mapNotNull { it.action as? CombatAction.ItemUse }
            var currentBasic: String? = null
            val basicTargets = mutableSetOf<String>()
            var widestBasic = 0
            end.log.forEach { entry ->
                when (entry) {
                    is CombatLogEntry.ActionQueued -> {
                        basicTargets.clear()
                        currentBasic = entry.actorId.takeIf { entry.action is CombatAction.BasicAttack && it in initial.partyMembers }
                    }
                    is CombatLogEntry.Damage -> if (entry.sourceId == currentBasic && entry.amount > 0) {
                        basicTargets.add(entry.targetId)
                        widestBasic = maxOf(widestBasic, basicTargets.size)
                    }
                    else -> Unit
                }
            }
            val row = linkedMapOf<String, Any>(
                "checkpoint" to scene.checkpoint, "start" to start, "room" to scene.room, "build" to build,
                "policy" to policy, "seed" to seed,
                "outcome" to when (end.outcome) { is CombatOutcome.Victory -> "victory"; is CombatOutcome.Defeat -> "defeat"; else -> "timeout" },
                "playerActions" to actions.count { it.actorId in initial.partyMembers },
                "enemyActions" to enemyActionRows.size,
                "enemyPreparations" to enemyPreparationCount,
                "enemyDamageEvents" to enemyDamageEvents,
                "enemyOtherSkips" to enemySkips.size - enemyPreparationCount,
                "enemyInterruptions" to enemySkips.count { it.reason.endsWith(" interrupted") },
                "firstEnemySkill" to (enemyActionRows.firstOrNull()?.action as? CombatAction.SkillUse)?.skillId.orEmpty(),
                "enemySkills" to enemyActionRows.mapNotNull { (it.action as? CombatAction.SkillUse)?.skillId }.groupingBy { it }.eachCount(),
                "knockouts" to knockouts.size, "knockedOutCrew" to knockouts.sorted(),
                "itemsUsed" to items.size, "itemUses" to items.groupingBy { it.itemId }.eachCount(),
                "incomingDamage" to end.log.filterIsInstance<CombatLogEntry.Damage>().filter { it.targetId in initial.partyMembers }.sumOf { it.amount },
                "healing" to end.log.filterIsInstance<CombatLogEntry.Heal>().filter { it.targetId in initial.partyMembers }.sumOf { it.amount },
                "combatMs" to dispatcher.scheduler.currentTime - started, "unusedAp" to initial.playerAp,
                "skillsUsed" to skills.filter { it.actorId in initial.partyMembers }.groupingBy { it.skillId }.eachCount(),
                "widestBasic" to widestBasic,
                "purchases" to initial.purchasedSkillNodes, "startHp" to beginning.combatants.filterKeys { it in initial.partyMembers }.mapValues { it.value.hp },
                "endHp" to end.combatants.filterKeys { it in initial.partyMembers }.mapValues { it.value.hp },
                "observedBreaks" to broken, "commands" to commands, "rejectedCommands" to rejected,
                "passives" to end.log.filterIsInstance<CombatLogEntry.PassiveTriggered>().groupingBy { it.label }.eachCount())
            if (focus) {
                row["novaLevel"] = initial.partyMemberLevels.getValue("nova")
                row["rendOwned"] = NovaWeaponUpgrades.REND in beginning.combatants.getValue("nova").combatant.talents
                row["inventory"] = initial.inventory
            }
            if (observe) {
                assertEquals("One record per accepted player command", row["playerActions"], decisions.size)
                row["enemies"] = scene.enemies
                row["weapons"] = initial.equippedWeapons
                row["mods"] = initial.equippedItems
                row["decisions"] = decisions
                val ticks = end.log.filterIsInstance<CombatLogEntry.Damage>().filter { it.sourceId == "status_meltdown" }
                if (ticks.isNotEmpty()) row["meltdownTicks"] = ticks.map { it.amount }
            }
            if (trial != null) row["construct"] = trial.results(end)
            if (recovery != null) row["recovery"] = recovery.results(end, initial.partyMembers)
            if (recovery != null) row["reductions"] = LinkRecoveryTrial.reductions(end)
            recovery?.protection?.let { row["protection"] = it.results(end, initial.partyMembers) }
            if (writeTrace) {
                val name = "${scene.checkpoint}-$start-${scene.room}-$build-$seed-$policy"
                File(output, "$name.txt").writeText("$row\n\nInitial combatants:\n${beginning.combatants}\n\n${end.log.joinToString("\n")}\n")
            }
            onComplete(session.state.value.copy(inventory = inventory.snapshot()))
            return row
        } finally { vm.close(); dispatcher.scheduler.runCurrent() }
    }

    private fun command(vm: CombatController, state: CombatState, actorId: String, policy: String,
                        prototypeComparison: Boolean, openingGroupBasics: Boolean, registry: StatusRegistry,
                        record: (String) -> Unit) {
        val allies = state.combatants.values.filter { it.combatant.side == CombatSide.PLAYER && it.isAlive }
        val enemies = state.combatants.values.filter { it.combatant.side == CombatSide.ENEMY && it.isAlive }
        val actor = state.combatants.getValue(actorId)
        val wounded = allies.minBy { it.hp.toDouble() / it.combatant.stats.maxHp }
        val ratio = wounded.hp.toDouble() / wounded.combatant.stats.maxHp
        val available = vm.skillsForPlayer(actorId).filter { vm.canUseSkill(actorId, it) }
        if (openingGroupBasics && enemies.size >= 2 && vm.basicAttackTargetsAllEnemies(actorId) &&
            state.log.none { it is CombatLogEntry.ActionQueued && it.actorId == actorId && it.action is CombatAction.BasicAttack }) {
            vm.playerAttack()
            return
        }
        fun cast(id: String, targets: List<String>): Boolean {
            val skill = available.firstOrNull { it.id == id } ?: return false
            vm.useSkill(skill, if (vm.targetRequirementFor(skill) == TargetRequirement.NONE) null else targets)
            return true
        }
        if (prototypeComparison) {
            if (actorId == "zeke" && state.log.none { it is CombatLogEntry.ActionQueued && it.action == CombatAction.Defend(actorId) }) {
                vm.guard()
                return
            }
            if (actorId == "orion" && state.log.none { it is CombatLogEntry.ActionQueued && (it.action as? CombatAction.SkillUse)?.skillId == Crew.PATCH_SKILL }) {
                val recipient = allies.filter { it.combatant.id != actorId }.minByOrNull { it.hp }
                if (recipient != null && cast(Crew.PATCH_SKILL, listOf(recipient.combatant.id))) return
            }
        }
        val preparing = state.authored.preparations.values.map { it.sourceId }
        fun offense() {
            val target = when (policy) {
                "power-max" -> enemies.maxBy { it.combatant.stats.maxHp }
                "chassis", "reactive" -> {
                    val component = enemies.firstOrNull { it.combatant.id in preparing && it.combatant.id != "titan_walker_boss" }
                    if (policy == "reactive" && component != null) component
                    else enemies.firstOrNull { it.combatant.id == "titan_walker_boss" } ?: enemies.minBy { it.hp }
                }
                else -> enemies.minBy { it.hp }
            }
            val best = if (policy == "basic") null else available.filter { skill ->
                // Blast Wave and other area attacks have no manual target and may only carry a tag.
                val tags = skill.combatTags.orEmpty()
                val area = skill.targeting == "all_enemies" ||
                    (skill.targeting == null && tags.any { it in setOf("aoe", "multi", "burst") })
                skill.basePower > 0 && !CombatElements.isHealing(skill) &&
                    skill.type !in setOf("support", "buff") && tags.none { it in setOf("buff", "support") } &&
                    (area || vm.targetRequirementFor(skill) == TargetRequirement.ENEMY)
            }.maxByOrNull { it.basePower }
            if (best == null) vm.playerAttack(target.combatant.id)
            else vm.useSkill(best, if (vm.targetRequirementFor(best) == TargetRequirement.ENEMY) listOf(target.combatant.id) else null)
            return
        }
        if (policy == "solo-build" && actorId == "nova" && allies.size == 1 && actor.momentum < 2) {
            record("solo-build")
            vm.playerAttack(enemies.minBy { it.hp }.combatant.id)
            return
        }
        val rescue = policy == "rescue" || policy == "rescue-no-link" || policy == "after-loss"
        if (policy in setOf("basic", "power-low", "power-max", "chassis", "reactive", "solo-build") ||
            (policy == "after-loss" && state.combatants.values.none { it.combatant.side == CombatSide.PLAYER && !it.isAlive })) {
            return offense()
        }
        val area = policy == "area" || policy == "area-break"
        val seekRend = policy == "rend" || policy == "rend-build" || policy == "rend-build-control"
        val reserve = policy == "reserve" || policy == "one-basic"
        val saving = policy == "bank" || reserve || (area && enemies.size > 1)
        val respond = saving || policy == "respond" || area
        val momentumAware = respond || seekRend || policy == "momentum" || policy == "finish" ||
            policy == "momentum-no-link" || policy == "no-rend"
        val tactical = rescue || momentumAware || policy in setOf("tactical", "tactical-finish", "skip-link")
        val healThreshold = if (tactical) .65 else .30
        if (ratio < healThreshold && actorId == "orion") {
            if (cast(Crew.TREATMENT_SKILL, listOf(wounded.combatant.id))) return
            if (cast(Crew.PATCH_SKILL, listOf(wounded.combatant.id))) return
            if (wounded.combatant.id == actorId && actor.statusEffects.none { it.id == "regen" } &&
                cast("orion_nano_repair", listOf(actorId))) return
        }
        // Spend the smallest sufficient carried restoration; inventory is never replenished in battle.
        if (ratio < (if (tactical) .40 else .25)) {
            val missing = wounded.combatant.stats.maxHp - wounded.hp
            val item = vm.inventory.value.filter { it.quantity > 0 && (it.item.effect?.restoreHp ?: 0) > 0 }
                .minByOrNull { val heal = it.item.effect!!.restoreHp!!; if (heal >= missing) heal - missing else 10000 - heal }
            if (item != null) { vm.useItem(item, wounded.combatant.id); return }
        }
        if (coverPolicy != "skip" && tactical && actorId == "zeke" &&
            ratio < (if (coverPolicy == "proactive") .85 else .55) && wounded.statusEffects.none { it.id == "shield" }) {
            if (cast(Crew.COVER_SKILL, listOf(wounded.combatant.id))) return
        }
        // Same attack selection as power-low. Only the existing healing, item and Cover decisions differ.
        if (rescue) return offense()
        if (tactical && actorId == "orion" && enemies.count { it.statusEffects.none { effect -> effect.id == "weak" } } >= 2 && enemies.sumOf { it.hp } > 100) {
            val pulse = available.firstOrNull { it.id == "orion_disruption_pulse" }
            if (pulse != null) { vm.useSkill(pulse); return }
        }
        // The builder policy keeps tactical recovery and prioritizes a live windup.
        val urgent = if (momentumAware) enemies.firstOrNull { it.combatant.id in preparing } else null
        val opening = if (momentumAware) enemies.filter {
            TalentEffects.activeOpeningSourceId(actor, it) != null
        }.minByOrNull { it.hp } else null
        val target = urgent ?: opening ?: enemies.minBy { it.hp }
        if (seekRend && actorId == "nova" && urgent == null) {
            val vulnerable = enemies.filter { FocusedCombat.vulnerable(it, registry) }
                .minByOrNull { it.hp }
            if (vulnerable != null && (policy == "rend" || actor.momentum < 2)) {
                record("rend")
                vm.playerAttack(vulnerable.combatant.id)
                return
            }
        }
        fun score(skill: Skill): Double {
            val tags = skill.combatTags.orEmpty()
            if (skill.type in setOf("support", "heal", "buff") || tags.any { it in setOf("heal", "buff", "support") } || skill.basePower <= 0) return -1.0
            val count = if (skill.targeting == "all_enemies" || "aoe" in tags) enemies.size else 1
            var score = skill.basePower.toDouble() * count
            if (skill.id == "gh0st_headshot") {
                score *= TalentEffects.hpMultiplier(actor, target, skill.id, true)
                if (Crew.STEADY_AIM in actor.combatant.talents) score *= 1.05
            }
            if (tactical) {
                score *= TalentEffects.stabilityMultiplier(actor, skill.id, target, "physical" in tags)
                if (target.breakTurns > 0) score *= 1.15
                if (target.statusEffects.none { it.id == "weak" } &&
                    ("weak" in skill.statusApplications.orEmpty() || skill.id == "orion_prism_lance" && Crew.SAFE_EXPOSURE in actor.combatant.talents)) score += 25
                if (skill.id == "zeke_shatter_blow" && Crew.OPENING in actor.combatant.talents) score += 15
                if ("stun" in skill.statusApplications.orEmpty() && target.statusEffects.none { it.id == "stun" }) score += 20 * count
            }
            // Do not spend a whole-party attack to finish one almost-dead target.
            if (count == 1) score = min(score, target.hp.toDouble() + 25)
            return score
        }
        val choice = available.maxByOrNull(::score)?.takeIf { score(it) > 0 }
        // Recovery above always wins. A live windup never waits for another pip.
        if (actorId == "nova" && policy == "tactical-finish" && preparing.isEmpty() && actor.weaponCharge != null) {
            record("finish")
            vm.playerAttack(target.combatant.id)
            return
        }
        if (actorId == "nova" && (respond || policy == "finish")) {
            val wave = available.firstOrNull { it.id == "nova_blast_wave" }
            if (urgent != null) {
                if (respond && wave != null) {
                    record("respond")
                    vm.useSkill(wave)
                    return
                }
            } else if (actor.weaponCharge != null) {
                record("finish")
                vm.playerAttack(target.combatant.id)
                return
            } else if (saving && (target.breakTurns == 0 || policy == "area-break") &&
                vm.skillsForPlayer(actorId).any { it.id == "nova_blast_wave" } &&
                vm.skillCooldownRemaining(actorId, "nova_blast_wave") == 0) {
                // Only use visible turn gauges. No cycle lookup, encounter script or future rolls.
                val imminent = reserve && enemies.any {
                    it.breakTurns == 0 && vm.atbMeters.value.getOrDefault(it.combatant.id, 0f) >= .5f
                }
                // An ally's Opening can fund both pips on a landed Basic. Starting a charge earns none.
                val oneBasic = actor.combatant.weapon?.attack !is WeaponAttack.ChargedSplash &&
                    (actor.momentum == 1 || opening != null)
                val build = actor.momentum < 2 && (policy != "one-basic" || oneBasic)
                if (build || (actor.momentum >= 2 && wave != null && imminent)) {
                    record(if (build) "build" else "hold")
                    vm.playerAttack(target.combatant.id)
                    return
                }
                if (actor.momentum >= 2 && wave != null) {
                    record("spend")
                    vm.useSkill(wave)
                    return
                }
            }
        }
        if (momentumAware && choice != null && urgent == null && target.breakTurns == 0) {
            // Estimate the next turn using the current weapon and bank. Never read future rolls.
            val weapon = actor.combatant.weapon
            val shape = weapon?.attack
            val scale = when (shape) {
                is WeaponAttack.AllEnemies -> shape.powerMultiplier * enemies.size
                is WeaponAttack.ChargedSplash -> (shape.powerMultiplier + shape.splashMultiplier * (enemies.size - 1)) /
                    (if (actor.weaponCharge == null) 1.0 + shape.chargeTurns else 1.0)
                else -> shape?.powerMultiplier ?: 1.0
            }
            val strike = (actor.combatant.stats.strength + (weapon?.let { (it.minDamage + it.maxDamage) / 2.0 } ?: 0.0)) * scale
            val charging = shape is WeaponAttack.ChargedSplash && actor.weaponCharge == null
            val nextPips = if (charging) 0 else min(3 - actor.momentum, if (opening == null) 1 else 2)
            val bankValue = nextPips * 0.25 * score(choice)
            if (actor.weaponCharge != null || (!charging && strike >= target.hp) || (charging && strike >= score(choice)) ||
                (nextPips > 0 && (opening != null || strike + bankValue >= score(choice)))) {
                vm.playerAttack(target.combatant.id)
                return
            }
        }
        if (choice == null) vm.playerAttack(target.combatant.id)
        else vm.useSkill(choice, if (vm.targetRequirementFor(choice) == TargetRequirement.ENEMY) listOf(target.combatant.id) else null)
    }

    private fun writeSummary(rows: List<Map<String, Any>>, seeds: List<Int>) {
        val text = StringBuilder("# Crew build automated comparison\n\nSeeds: $seeds. ${rows.size} independent fights plus one exact deterministic replay.\n\n")
        text.append("All runs use actual controller ATB, cooldowns, status and AI rules; OP mode off. Each comparison restores the same earned save. Builds spend equal AP; unspent is a core-ability control. Scene placement is an explicit encounter fixture, not a traversal or full-campaign claim.\n\n")
        text.append("Prepared starts use public rest (early), shopping/equip/meal/rest (middle), or a carried meal and rest (late). See preparation.txt and prepared snapshots. Other starts preserve saved wounds/supplies. No gear/HP/AP grants. The separate attrition.json carries HP, inventory, earned rewards and meal duration across three middle encounters without rest or replenishment. Scene placement is still a fixture. No optimal-policy claim.\n\n")
        text.append("| Checkpoint/start | Encounter | Policy | Build | Wins | Mean crew actions | Mean enemy actions | No enemy action | Mean KOs | Mean items |\n|---|---|---|---|---:|---:|---:|---:|---:|---:|\n")
        rows.groupBy { listOf(it["checkpoint"], it["start"], it["room"], it["policy"], it["build"]) }.forEach { (key, group) ->
            fun mean(field: String) = "%.2f".format(java.util.Locale.US, group.map { (it[field] as Number).toDouble() }.average())
            text.append("| ${key[0]}/${key[1]} | ${key[2]} | ${key[3]} | ${key[4]} | ${group.count { it["outcome"] == "victory" }}/${group.size} | ${mean("playerActions")} | ${mean("enemyActions")} | ${group.count { it["enemyActions"] == 0 }} | ${mean("knockouts")} | ${mean("itemsUsed")} |\n")
        }
        text.append("\n## Purchased active usage\n\n")
        val activeIds = Crew.nodes.values.filter { it.effect?.type == "active" }.mapNotNull { it.effect?.subtype }
        activeIds.forEach { id ->
            val eligible = rows.filter { row -> @Suppress("UNCHECKED_CAST") val paid = row["purchases"] as Map<String, Int>; id in Crew.activeSkills(paid) }
            val used = eligible.count { row -> @Suppress("UNCHECKED_CAST") val uses = row["skillsUsed"] as Map<String, Int>; uses.getOrDefault(id, 0) > 0 }
            text.append("- $id: used in $used/${eligible.size} eligible fights. Absence may reflect policy or cooldown opportunities, not a nonworking ability.\n")
        }
        File(output, "summary.md").writeText(text.toString())
    }
}

