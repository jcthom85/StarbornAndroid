package com.example.starborn.domain.session

private val openingMilestoneAliases = mapOf(
    "ms_w1_mq01_resonance_visible" to "ms_w1_mq01_fault_visible",
    "ms_w1_mq01_resonance_traced" to "ms_w1_mq01_safety_fault_inspected",
    "ms_w1_mq01_loader_read" to "ms_w1_mq01_loader_inspected"
)

/**
 * Preserves progress from the discarded prototype opening without carrying its
 * resonance language into the current game state.
 */
fun GameSessionState.migrateOpeningNarrativeState(): GameSessionState {
    val migratedMilestones = completedMilestones.mapTo(linkedSetOf()) {
        openingMilestoneAliases[it] ?: it
    }
    val migratedHistory = milestoneHistory.map { openingMilestoneAliases[it] ?: it }.toMutableList()

    val oldTasks = questTasksCompleted["w1_mq01"].orEmpty()
    val migratedTasks = oldTasks.toMutableSet().apply {
        if (remove("trace_resonance")) add("inspect_safety_fault")
        if ("ms_w1_mq01_loader_read" in completedMilestones) add("inspect_loader_relay")
        // A post-combat autosave can contain the victory before its queued quest updates.
        // Both tasks belong to the win. Only reading the strip earns the scouting milestone.
        if ("w1_mq01" in activeQuests && "w1_mq01_faulted_loader_victory" in completedEvents) {
            add("clear_faulted_loader")
            add("inspect_loader_relay")
        }
    }

    val oldBunkState = roomStates["pit_nova_bunk"].orEmpty()
    val migratedBunkState = oldBunkState
        .filterKeys { it != "resonance_visible" && it != "resonance_investigated" }
        .toMutableMap()
        .apply {
            if (oldBunkState["resonance_visible"] == true) this["fault_visible"] = true
            if (oldBunkState["resonance_investigated"] == true) this["conduit_isolated"] = true
        }

    val migratedQuestTasks = questTasksCompleted.mapValues { (_, tasks) -> tasks.toMutableSet() }.toMutableMap()
    if (migratedTasks.isNotEmpty()) migratedQuestTasks["w1_mq01"] = migratedTasks
    val migratedRoomStates = roomStates.mapValues { (_, states) -> states.toMutableMap() }.toMutableMap()
    if ("pit_nova_bunk" in roomStates) migratedRoomStates["pit_nova_bunk"] = migratedBunkState
    val migratedInventory = inventory.toMutableMap()
    val migratedSkills = unlockedSkills.toMutableSet()
    val migratedQuestStages = questStageById.toMutableMap()

    fun backfillMilestone(id: String) {
        if (migratedMilestones.add(id)) migratedHistory.add(id)
    }
    fun roomState(roomId: String, key: String) {
        migratedRoomStates.getOrPut(roomId) { mutableMapOf() }[key] = true
    }
    fun task(questId: String, taskId: String) {
        migratedQuestTasks.getOrPut(questId) { mutableSetOf() }.add(taskId)
    }

    // Early drill victories used to clear the trainer without recording credit.
    // Recover evidence only; the guarded certification event grants its reward.
    val priorDrillWin = listOf("admin_security", "workshop_dock").any { room ->
        migratedRoomStates[room]?.get("encounter_cleared:acoustic_bulwark") == true
    } || "break_training_shield" in migratedQuestTasks["w1_sq03"].orEmpty()
    if (priorDrillWin || "w1_sq03" in completedQuests) {
        backfillMilestone("ms_w1_guard_drill_won")
    }
    if ("w1_sq03" in completedQuests) {
        backfillMilestone("ms_w1_guardbreak_trained")
        migratedSkills.add("nova_hydraulic_kick")
    }

    // The old cart event already destroyed the door, even if the switch was reset.
    if ("ms_w1_cart_track_diverted" in migratedMilestones) {
        roomState("mine_junction", "bulkhead_breached")
    }
    // Preserve a route set before this pass when the cart has not been released.
    if (migratedRoomStates["mine_junction"]?.get("track_diverted") == true) {
        backfillMilestone("ms_w1_cart_route_set")
    }

    if ("w1_mq01" in activeQuests && "w1_mq01" !in completedQuests &&
        "equip_starter_gear" in migratedTasks &&
        migratedInventory.getOrDefault("cryo_inductor", 0) == 0 &&
        migratedInventory.getOrDefault("functional_cryo_inductor", 0) == 0) {
        // Recover a sold unique part without granting sellable replacements repeatedly.
        if ("ms_w1_mq01_cryo_repaired" in migratedMilestones) {
            migratedInventory["functional_cryo_inductor"] = 1
        } else {
            migratedInventory["cryo_inductor"] = 1
        }
    }

    if ("ms_w1_mq01_jed_talked" in migratedMilestones || "w1_mq01" in completedQuests) {
        roomState("pit_L1_landing", "ready_for_shift")
    }

    if ("confirm_governor_bypass" in migratedTasks) {
        backfillMilestone("ms_w1_mq01_governor_confirmed")
    }

    if ("w1_mq01" in completedQuests) {
        backfillMilestone("ms_w1_mq01_cryo_repaired")
        backfillMilestone("ms_w1_mq01_governor_confirmed")
        backfillMilestone("ms_w1_mq01_cutter_surge")
        backfillMilestone("ms_w1_mq01_complete")
        task("w1_mq01", "patch_flux_liner")
        task("w1_mq01", "confirm_governor_bypass")
        task("w1_mq01", "test_cutter")
        roomState("workshop_floor", "cutter_surge_complete")
    }

    if ("w1_mq03" in completedQuests) {
        backfillMilestone("ms_w1_mq03_echo_marked")
        backfillMilestone("ms_w1_mq03_liner_ground_spent")
        backfillMilestone("ms_w1_mq03_complete")
        roomState("echo_heart", "relic_synced")
        if (migratedInventory.getOrDefault("tuning_fork", 0) < 1) migratedInventory["tuning_fork"] = 1
        if (migratedInventory.getOrDefault("nova_flux_liner", 0) < 1) migratedInventory["nova_flux_liner"] = 1
        migratedInventory["functional_cryo_inductor"]?.takeIf {
            "ms_w1_mq03_liner_ground_spent" !in completedMilestones
        }?.let { count ->
            if (count <= 1) migratedInventory.remove("functional_cryo_inductor")
            else migratedInventory["functional_cryo_inductor"] = count - 1
        }
    }

    // A boss defeated before Jed's handoff used to disappear without quest credit.
    // Recover physical evidence only, never XP, currency, drops or launch authorization.
    val wardenDefeated = "ms_w1_warden_defeated" in migratedMilestones ||
        migratedRoomStates["launch_bay"]?.get("warden_defeated") == true ||
        migratedRoomStates["launch_bay"]?.get("encounter_cleared:the_iron_warden") == true
    if (wardenDefeated) {
        backfillMilestone("ms_w1_warden_defeated")
        roomState("launch_bay", "warden_defeated")
        roomState("launch_bay", "encounter_cleared:the_iron_warden")
        if ("w1_mq05" in activeQuests && "w1_mq05" !in completedQuests) {
            listOf("fight_through_launch_access", "reach_pod_bay", "survive_warden_intro",
                "break_warden_guard", "defeat_the_warden").forEach { task("w1_mq05", it) }
            migratedQuestStages["w1_mq05"] = "launch_pod"
        }
    }

    // Recover task receipts lost by the old quest cache after loading an earlier save.
    // Inventory is not evidence: resin and herbs can come from unrelated sources.
    if ("w2_sq03" in activeQuests || "w2_sq03" in completedQuests) {
        if ("w2_sq03_visit" in completedEvents) task("w2_sq03", "visit_beach")
        if ("w2_sq03_gather" in completedEvents || "ms_w2_tideglass_gathered" in migratedMilestones) {
            task("w2_sq03", "visit_beach")
            task("w2_sq03", "collect_food")
            backfillMilestone("ms_w2_tideglass_gathered")
        }
        if ("w2_sq03_craft_source_resin" in completedEvents) task("w2_sq03", "craft_source_resin")
    }

    // The terminal scene can record its completion before the quest task write finishes.
    if ("w4_mq17" in activeQuests && "w4_mq17" !in completedQuests &&
        ("w4_mq17_access_phantom_terminal" in completedEvents ||
            "ms_w4_phantom_records_found" in migratedMilestones ||
            "access_phantom_terminal" in migratedQuestTasks["w4_mq17"].orEmpty())) {
        task("w4_mq17", "access_phantom_terminal")
        backfillMilestone("ms_w4_phantom_records_found")
        migratedQuestStages["w4_mq17"] = "cooling_springs"
    }

    // Older Foundry saves predate the permanent maintenance return corridor.
    // Restore access from story evidence, without replaying the Springs reward or transfer.
    val assemblyRouteCleared = "w4_mq17" in completedQuests ||
        "ms_w4_mq17_complete" in migratedMilestones || "ms_w4_springs_regrouped" in migratedMilestones ||
        "regroup_springs" in migratedQuestTasks["w4_mq17"].orEmpty() ||
        listOf("w4_mq18", "w4_mq19", "w4_mq20").any { it in activeQuests || it in completedQuests }
    if (assemblyRouteCleared) roomState("foundry_pipe_gallery", "assembly_route_open")

    if ("ms_w4_mq16_complete" in migratedMilestones || "w4_mq16" in completedQuests ||
        "w4_mq16_enter_airlock" in completedEvents || assemblyRouteCleared) {
        backfillMilestone("ms_w4_mq16_complete")
        roomState("foundry_service_airlock", "airlock_open")
    }

    // Honor completed Firewall progress and old saves that already reached the chamber.
    // This opens the physical return route; it does not award or complete the boss quest.
    val beyondAnchorEntrance = listOf("deep_anchor_chamber", "deep_throne_room", "deep_tear").any { prefix ->
        roomId == prefix || roomId?.startsWith(prefix + "_scale_") == true || prefix in visitedNodes
    }
    val anchorEntranceCleared = listOf("w5_mq23", "w5_mq24", "w5_mq25").any { it in completedQuests } ||
        listOf("ms_w5_mq23_complete", "ms_w5_mq24_complete", "ms_w5_mq25_complete",
            "ms_w5_anchor_chamber_entered", "ms_w5_anchor_taken").any { it in migratedMilestones } ||
        "w5_mq23_defeat_construct" in completedEvents ||
        "defeat_construct" in migratedQuestTasks["w5_mq23"].orEmpty() ||
        "enter_chamber" in migratedQuestTasks["w5_mq24"].orEmpty() ||
        listOf("w5_mq24", "w5_mq25").any { it in activeQuests || it in completedQuests } || beyondAnchorEntrance
    if (anchorEntranceCleared) roomState("deep_anchor_chamber", "firewall_access_open")

    // Restore Source passages from actual quest receipts or legacy locations beyond them.
    // Only physical access is repaired: no quest tasks, rewards, or victories are granted.
    fun sourceQuestDone(number: Int) = "w6_mq$number" in completedQuests ||
        "ms_w6_mq${number}_complete" in migratedMilestones
    fun sourceTask(quest: Int, vararg tasks: String) = tasks.any { it in migratedQuestTasks["w6_mq$quest"].orEmpty() }
    fun sourceEvent(vararg ids: String) = ids.any { it in completedEvents }
    fun sourceLocation(vararg entries: String) = entries.any { entry ->
        roomId == entry || roomId?.startsWith(entry + "_node_scale_") == true ||
            (entry + "_node") in visitedNodes
    }
    val sourceEndingKnown = sourceQuestDone(30) || "ms_game_complete" in migratedMilestones
    val sourceAtCenter = sourceLocation("source_center", "source_new_world")
    val sourceBeyondStair = sourceAtCenter || sourceLocation("source_spire_thought") ||
        roomId in setOf("source_memory_fragments", "source_spire_archive", "source_spire_arena")
    val sourceBeyondThreshold = sourceBeyondStair || sourceLocation("source_memory_stair")
    val sourceLaterStory = sourceQuestDone(29) || "w6_mq30" in activeQuests || sourceEndingKnown
    val sourceCenterCleared = sourceLaterStory || sourceAtCenter || sourceTask(29, "defeat_memory_guard", "reach_center") ||
        sourceEvent("w6_mq29_memory_guard", "w6_mq29_reach_center")
    val sourceAscentCleared = sourceCenterCleared || sourceBeyondStair || sourceTask(29, "climb_stair", "defeat_shadow_wave") ||
        sourceEvent("w6_mq29_climb_stair", "w6_mq29_shadow_wave")
    val sourceCrossed = sourceAscentCleared || sourceQuestDone(28) || "w6_mq29" in activeQuests ||
        sourceTask(28, "reach_singularity") || sourceEvent("w6_mq28_reach_singularity") || sourceBeyondThreshold
    if (sourceCrossed || sourceTask(28, "build_bridge", "final_banter") ||
        sourceEvent("w6_mq28_build_bridge", "w6_mq28_final_banter") ||
        roomId in setOf("source_memory_bridge_span", "source_memory_threshold")) {
        roomState("source_memory_bridge", "bridge_built")
    }
    if (sourceCrossed) roomState("source_memory_threshold", "crossing_open")
    if (sourceAscentCleared) roomState("source_memory_stair", "ascent_open")
    if (sourceCenterCleared) roomState("source_spire_arena", "center_path_open")

    if (sourceEndingKnown || sourceLocation("source_new_world")) roomState("source_center", "ending_complete")

    val bridgeInstalled = "ms_w2_bridge_installed" in migratedMilestones ||
        "w2_mq05" in completedQuests ||
        "reboot_bridge_relic" in migratedQuestTasks["w2_mq05"].orEmpty()
    if ("w2_mq03" in completedQuests) {
        backfillMilestone("ms_w2_bridge_recovered")
        task("w2_mq03", "recover_bridge_relic")
        if (!bridgeInstalled && migratedInventory.getOrDefault("bridge_relic", 0) < 1) {
            migratedInventory["bridge_relic"] = 1
        }
    }
    if (bridgeInstalled) {
        backfillMilestone("ms_w2_bridge_installed")
        migratedInventory.remove("bridge_relic")
    }

    if ("align_stasis_rings" in migratedQuestTasks["w2_mq03"].orEmpty() || "w2_mq03" in completedQuests) {
        backfillMilestone("ms_w2_stasis_awake")
    }
    if ("talk_to_orion" in migratedQuestTasks["w2_mq03"].orEmpty() || "w2_mq03" in completedQuests) {
        backfillMilestone("ms_w2_orion_identified")
        backfillMilestone("ms_w2_orion_briefed")
    }

    val ridgeTasks = migratedQuestTasks["w2_mq04"].orEmpty()
    // Old encounter starts and pending drills wrote completion milestones too early.
    if ("w2_mq04" in activeQuests && "w2_mq04" !in completedQuests) {
        if ("defeat_the_beast" !in ridgeTasks && migratedRoomStates["sector9_canopy_ridge"]?.get("beast_defeated") != true) {
            migratedMilestones.remove("ms_w2_beast_defeated")
            migratedHistory.removeAll { it == "ms_w2_beast_defeated" }
        }
        if ("complete_anchor_drill" !in ridgeTasks && migratedRoomStates["sector9_canopy_ridge"]?.get("anchor_drill_complete") != true) {
            migratedMilestones.remove("ms_w2_mq04_complete")
            migratedHistory.removeAll { it == "ms_w2_mq04_complete" }
        }
    }

    if ("confront_stalker" in ridgeTasks || "w2_mq04" in completedQuests) roomState("sector9_canopy_ridge", "hunter_confronted")
    if ("defeat_the_beast" in ridgeTasks || "w2_mq04" in completedQuests) roomState("sector9_canopy_ridge", "beast_defeated")
    if ("complete_anchor_drill" in ridgeTasks || "w2_mq04" in completedQuests) roomState("sector9_canopy_ridge", "anchor_drill_complete")
    if ("w2_mq04" in completedQuests) {
        task("w2_mq04", "complete_anchor_drill")
        migratedSkills.add("nova_link")
        backfillMilestone("ms_w2_link_unlocked")
        backfillMilestone("ms_w2_mq04_complete")
    }

    var foundTapeCount = 0
    for (index in 1..10) {
        val num = index.toString().padStart(2, '0')
        val tapeId = "vhs_tape_$num"
        val milestoneId = "ms_tape_${num}_found"
        val eventId = "find_vhs_tape_$num"
        val hasTape = migratedInventory.getOrDefault(tapeId, 0) > 0 ||
            eventId in completedEvents ||
            milestoneId in migratedMilestones
        if (hasTape) {
            foundTapeCount++
            backfillMilestone(milestoneId)
        }
    }
    if (foundTapeCount == 10) {
        backfillMilestone("ms_great_frontier_complete")
    }

    val launchInProgress = worldId == "world_1" && "w1_mq05" in activeQuests
    val jedHandoffComplete = "ms_w1_mq04_complete" in migratedMilestones || "w1_mq04" in completedQuests
    val recruitZeke = "zeke" !in partyMembers && jedHandoffComplete &&
        (launchInProgress || "w1_mq05" in completedQuests)
    if (recruitZeke) backfillMilestone("ms_w1_mq04_complete")

    val migrated = copy(
        // The old rail room described a flight that had never been launched. Keep its ID
        // readable for compatibility, but resume those saves at the actual pod controls.
        roomId = if (roomId == "launch_rail") "launch_pod" else roomId,
        completedEvents = if ("w1_mq05" in activeQuests && "w1_mq05" !in completedQuests &&
            "ms_w1_mq05_complete" !in migratedMilestones && "scene_launch_crash" !in pendingEventCinematics)
            completedEvents - "w1_mq05_use_nav_console" else completedEvents,
        completedMilestones = migratedMilestones,
        milestoneHistory = migratedHistory.distinct(),
        questTasksCompleted = migratedQuestTasks,
        questStageById = migratedQuestStages,
        roomStates = migratedRoomStates,
        inventory = migratedInventory,
        unlockedSkills = migratedSkills
    )
    if (!recruitZeke) return migrated

    // Older escape saves predate the recruitment event, including checkpoints saved
    // at the start of a fight. Restore the same starter kit as the live handoff.
    val recruited = migrated.withPartyMember("zeke")
    val weapon = GameBootstrap.defaultWeapons.getValue("zeke")
    val armor = GameBootstrap.defaultArmors.getValue("zeke")
    val needsWeapon = recruited.equippedWeapons["zeke"] == null && weapon !in recruited.unlockedWeapons
    val needsArmor = recruited.equippedArmors["zeke"] == null && armor !in recruited.unlockedArmors
    val gear = listOfNotNull(weapon.takeIf { needsWeapon }, armor.takeIf { needsArmor })
    return recruited.copy(
        inventory = recruited.inventory + gear.associateWith { recruited.inventory.getOrDefault(it, 0).coerceAtLeast(1) },
        equippedWeapons = if (needsWeapon) recruited.equippedWeapons + ("zeke" to weapon) else recruited.equippedWeapons,
        equippedArmors = if (needsArmor) recruited.equippedArmors + ("zeke" to armor) else recruited.equippedArmors
    )
}

internal fun GameSessionState.withPartyMember(id: String): GameSessionState {
    val updated = copy(
        partyMembers = (partyMembers + id).distinct(),
        partyMemberXp = partyMemberXp + (id to partyMemberXp.getOrElse(id) { playerXp }),
        partyMemberLevels = partyMemberLevels + (id to partyMemberLevels.getOrElse(id) { playerLevel })
    )
    return com.example.starborn.domain.leveling.CrewBuildPrototype.grantCore(
        com.example.starborn.domain.leveling.NovaBuildPrototype.awardRecruitment(updated, id)
    )
}
