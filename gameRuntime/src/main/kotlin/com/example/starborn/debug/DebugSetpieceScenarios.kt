package com.example.starborn.debug

import com.example.starborn.data.assets.WorldAssetDataSource
import com.example.starborn.domain.leveling.LevelingManager
import com.example.starborn.domain.leveling.ProgressionData
import com.example.starborn.domain.session.AstraTravel
import com.example.starborn.domain.session.GameBootstrap
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.domain.tutorial.NovaProgressionTutorial
import com.example.starborn.feature.mainmenu.DebugScenario
import com.example.starborn.feature.mainmenu.DebugScenarioCategory
import com.example.starborn.feature.mainmenu.DebugScenarioDestination

/** Checkpoints before the normal player actions. The campaign owns all subsequent progression. */
object DebugSetpieceScenarios {
    const val ASTRA = "setpiece_astra_bridge"
    const val ORION = "setpiece_orion_awakening"
    const val CUTTER = "setpiece_live_cutter_test"

    val scenarios = listOf(
        scenario(ASTRA, "Setpiece / Astra Bridge", "World 2: Sector 9",
            "On the Astra bridge while still docked in Sector 9. Liftoff is active, the repair is complete, and all four crew members are aboard.",
            listOf(
                "Open the nav console and confirm departure.",
                "On the bridge, check the guidance display or ask Orion for a lower route. Select Take us down.",
                "After landing, look at the journal and continue east toward the runoff lock."
            ),
            listOf("Liftoff hands control back on the bridge before the descent.",
                "The landing starts Under the Radar in the Spire sewers and keeps exploration active."),
            "w2_mq05"),
        scenario(ORION, "Setpiece / Orion's Awakening", "World 2: Sector 9",
            "At the Stasis Ring Array. All four inspections are complete and the ring console is ready.",
            listOf(
                "Open the ring console. Use the outer bypass, keep each identity on its own band, and reconnect the return path after the bypass settles.",
                "After the pod opens, go west. Speak to the stranger and recover the Bridge from its cradle."
            ),
            listOf("The completed puzzle opens the pod and briefly shows the awakening.",
                "Normal exploration returns at the ring array. The conversation and Bridge recovery are available in the chamber."),
            "w2_mq03"),
        scenario(CUTTER, "Setpiece / Live Cutter Test", "World 1: The Mines",
            "In Jed’s Shutter with the Cryo-Inductor already repaired and installed. The Flux Liner and governor are ready for the live test.",
            listOf(
                "Tap Live cutter test in the room. The repair is already done.",
                "Select Cut bench power. After the brief scene, listen to Jed and continue toward the checkpoint."
            ),
            listOf("The live test leaves control in the workshop. Cutting power triggers the underground reaction.",
                "Wake Up Call awards its rewards once. Shift Clearance and normal travel are available afterward."),
            "w1_mq01")
    )

    fun checkpoint(id: String, assets: WorldAssetDataSource): GameSessionState? {
        val priorWorldOne = (1..5).map { "w1_mq0$it" }.toSet()
        val initial = when (id) {
            ASTRA -> GameSessionState(
                worldId = AstraTravel.WORLD_ID, hubId = AstraTravel.HUB_ID, roomId = "astra_bridge",
                astraReturnWorldId = "world_2", astraReturnHubId = "hub_4_facility", astraReturnRoomId = "sector9_hangar_bay",
                playerLevel = 8, partyMembers = listOf("nova", "zeke", "orion", "gh0st"),
                completedQuests = priorWorldOne + (1..4).map { "w2_mq0$it" },
                activeQuests = setOf("w2_mq05"), trackedQuestId = "w2_mq05",
                questStageById = mapOf("w2_mq05" to "repair_astra"),
                questTasksCompleted = mapOf("w2_mq05" to setOf(
                    "bypass_source_gate", "inspect_astra", "collect_power_conduits", "reboot_bridge_relic"
                )),
                completedMilestones = setOf(
                    "ms_w2_access_unlocked", "ms_w2_gate_bypassed", "ms_w2_bridge_installed",
                    "ms_w2_mq02_complete", "ms_w2_mq03_complete", "ms_w2_mq04_complete",
                    "ms_w2_stasis_awake", "ms_w2_orion_identified", "ms_w2_orion_briefed", "ms_w2_bridge_recovered"
                ),
                inventory = mapOf("ghost_signal_cell" to 1),
                revealedNodes = setOf(AstraTravel.NODE_ID, "source_gate")
            )
            ORION -> GameSessionState(
                worldId = "world_2", hubId = "hub_4_facility", roomId = "sector9_stasis_ring_array",
                playerLevel = 6, partyMembers = listOf("nova", "zeke"),
                completedQuests = priorWorldOne + setOf("w2_mq01", "w2_mq02"),
                activeQuests = setOf("w2_mq03"), trackedQuestId = "w2_mq03",
                questStageById = mapOf("w2_mq03" to "override_stasis"),
                questTasksCompleted = mapOf("w2_mq03" to setOf("inspect_murals", "find_stasis_chamber")),
                completedMilestones = setOf(
                    "ms_w2_access_unlocked", "ms_w2_mq02_complete", "ms_w2_pod_inspected",
                    "ms_w2_murals_read", "ms_w2_stasis_pod_read", "ms_w2_stasis_overview_read", "ms_w2_coolant_stabilized"
                ),
                roomStates = mapOf("sector9_temple_gate" to mapOf("temple_open" to true)),
                revealedNodes = setOf("temple_gate", "hall_of_echoes", "stasis_chamber")
            )
            CUTTER -> GameSessionState(
                worldId = "world_1", hubId = "hub_1_homestead", roomId = "workshop_floor",
                partyMembers = listOf("nova"),
                activeQuests = setOf("w1_mq01"), trackedQuestId = "w1_mq01",
                questStageById = mapOf("w1_mq01" to "report_to_jed"),
                questTasksCompleted = mapOf("w1_mq01" to setOf(
                    "turn_on_bunk_light", "inspect_safety_fault", "leave_sleeping_level", "find_jed",
                    "talk_to_jed", "equip_starter_gear", "inspect_loader_relay", "clear_faulted_loader",
                    "reach_workshop", "use_tinkering_table", "patch_flux_liner", "confirm_governor_bypass"
                )),
                completedMilestones = setOf(
                    "ms_w1_mq01_bunk_light_on", "ms_w1_mq01_fault_visible", "ms_w1_mq01_jed_talked",
                    "ms_w1_manual_starter_equipment", "ms_w1_mq01_loader_inspected", "ms_w1_mq01_loader_cleared",
                    "ms_w1_mq01_workshop_briefed", "ms_w1_mq01_cryo_repaired", "ms_w1_mq01_test_briefed"
                ),
                roomStates = mapOf(
                    "workshop_yard" to mapOf("loader_cleared" to true, "encounter_cleared:faulted_loader" to true),
                    "workshop_floor" to mapOf("cryo_inductor_installed" to true)
                ),
                completedEvents = setOf(
                    "w1_mq01_cryo_inductor_repaired", "w1_mq01_patch_flux_liner", "w1_mq01_confirm_governor"
                ),
                inventory = mapOf("functional_cryo_inductor" to 1),
                revealedNodes = setOf("pit", "workshop")
            )
            else -> return null
        }
        val party = initial.partyMembers
        val weapons = if (id == CUTTER) mapOf("nova" to "mining_pistol")
            else GameBootstrap.defaultWeapons.filterKeys { it in party }
        val armors = GameBootstrap.defaultArmors.filterKeys { it in party }
        val xp = assets.loadLevelingData()?.let { LevelingManager(it).levelBounds(initial.playerLevel).first } ?: 0
        val skills = GameBootstrap.startingSkills(
            party, assets.loadCharacters(), assets.loadProgressionData() ?: ProgressionData(), initial.playerLevel
        )
        return initial.copy(
            playerId = "nova", playerXp = xp,
            partyMemberLevels = party.associateWith { initial.playerLevel },
            partyMemberXp = party.associateWith { xp },
            physicalGearInventory = true,
            inventory = initial.inventory + (weapons.values + armors.values).groupingBy { it }.eachCount(),
            equippedWeapons = weapons, equippedArmors = armors,
            unlockedWeapons = weapons.values.toSet(), unlockedArmors = armors.values.toSet(),
            unlockedSkills = skills + "nova_cryo_vent",
            tutorialCompleted = setOf(NovaProgressionTutorial.FIRST_AP),
            unlockedNodes = initial.revealedNodes,
            visitedNodes = initial.revealedNodes
        )
    }

    private fun scenario(
        id: String, title: String, world: String, startingState: String,
        steps: List<String>, expected: List<String>, quest: String
    ) = DebugScenario(
        id, title, startingState, DebugScenarioCategory.STORY, DebugScenarioDestination.EXPLORATION, world,
        DebugTestProcedure(DebugFixture.SETPIECE, startingState, steps, expected, setOf("quests:$quest"),
            "Earlier prerequisites are prepared. The sequence and all onward play use the normal campaign.",
            targetId = id)
    )
}
