package com.example.starborn.debug

import com.example.starborn.data.assets.WorldAssetDataSource
import com.example.starborn.domain.leveling.LevelingManager
import com.example.starborn.domain.leveling.ProgressionData
import com.example.starborn.domain.session.ArcadeCabinetProgress
import com.example.starborn.domain.session.AstraTravel
import com.example.starborn.domain.session.GameBootstrap
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.domain.tutorial.NovaProgressionTutorial
import com.example.starborn.feature.exploration.presentation.AstraCatalog
import com.example.starborn.feature.mainmenu.DebugScenario
import com.example.starborn.feature.mainmenu.DebugScenarioCategory
import com.example.starborn.feature.mainmenu.DebugScenarioDestination

/**
 * Checkpoints placed immediately before every illustrated story cinematic across Worlds 1–6.
 * Each scenario starts in live exploration so you see the surrounding room context, trigger
 * the cinematic naturally, and remain in exploration afterward to inspect the aftermath.
 */
object DebugSetpieceScenarios {
    const val INTRO = "setpiece_intro_prologue"
    const val CUTTER = "setpiece_live_cutter_test"
    const val RELIC_SYNC = "setpiece_relic_sync"
    const val LIFT_SEPARATION = "setpiece_lift_separation"
    const val LAUNCH_CRASH = "setpiece_launch_crash"

    const val ORION = "setpiece_orion_awakening"
    const val ANCHOR_DRILL = "setpiece_anchor_drill"
    const val ASTRA = "setpiece_astra_bridge"

    const val W3_LENS_HEIST = "setpiece_w3_lens_heist"
    const val W3_FOUNDRY_FLIGHT = "setpiece_w3_foundry_flight"

    const val W4_ANVIL_FORGED = "setpiece_w4_anvil_forged"
    const val W4_RYLOS_SPARED = "setpiece_w4_rylos_spared"
    const val W4_OUTER_SHIELD = "setpiece_w4_outer_shield"

    const val W5_ANCHOR_STASIS = "setpiece_w5_anchor_stasis"
    const val W5_SOLOIST_BREACH = "setpiece_w5_soloist_breach"
    const val W5_CROSS_THE_TEAR = "setpiece_w5_cross_the_tear"

    const val W6_SONG_FIRE_REUNION = "setpiece_w6_song_fire_reunion"
    const val W6_JED_ECHO_LESSON = "setpiece_w6_jed_echo_lesson"
    const val W6_SILENCE_RISES = "setpiece_w6_silence_rises"
    const val W6_FINAL_VICTORY = "setpiece_w6_final_victory"
    const val W6_FINAL_NOTE = "setpiece_w6_final_note"

    const val GREAT_FRONTIER_TAPES = "setpiece_great_frontier_tapes"

    val scenarios = listOf(
        // --- WORLD 1 ---
        DebugScenario(
            INTRO,
            "W1 / Opening Prologue",
            "Start from the opening Sector 9 prologue cinematic, then wake up in Nova's bunk in live exploration.",
            DebugScenarioCategory.CINEMATICS,
            DebugScenarioDestination.EXPLORATION,
            "World 1: The Mines",
            DebugTestProcedure(
                DebugFixture.OPENING,
                "Fresh opening state with intro_prologue queued before Nova's Bunk.",
                listOf(
                    "Play through the Sector 9 breach, swipe up to launch the signal, pull down to seal stasis, and watch the title card.",
                    "Inspect the wake-up fade and audio handoff in Nova's Bunk afterward."
                ),
                listOf(
                    "Intro plays with Orion's portraits, continuous breach music, cryo blackout, and Nova's motif title card.",
                    "Exploration continues normally in Nova's Bunk afterward."
                ),
                setOf("quests:w1_mq01"),
                "Uses the normal opening bootstrap."
            )
        ),
        scenario(
            CUTTER, "W1 / Live Cutter Test (Sweep & Surge)", "World 1: The Mines",
            "In Jed's Shutter with the Cryo-Inductor installed and ready for the live cutter test.",
            listOf(
                "Tap Live cutter test in the room to trigger scene_cutter_sweep.",
                "Select Cut bench power to trigger scene_cutter_surge, then talk to Jed afterward."
            ),
            listOf(
                "The clean cut and fault play before Cut bench power appears. The cutoff leaves the blue conduit lit.",
                "Wake Up Call completes and normal travel remains active."
            ),
            "w1_mq01"
        ),
        scenario(
            RELIC_SYNC, "W1 / Relic Sync (Echo Chamber)", "World 1: The Mines",
            "In the Echo Heart chamber right before counter-tuning the Tuning Fork.",
            listOf(
                "Open the Counter-Tune the Fork puzzle in the room and solve it to trigger scene_relic_sync.",
                "Remain in Echo Heart afterward to inspect the unlocked Fork and Harmony alert."
            ),
            listOf(
                "scene_relic_sync plays with Nova's dialogue boxes and SLIDE TO GROUND THE CIRCUIT.",
                "Exploration stays active in the Echo Chamber afterward."
            ),
            "w1_mq03"
        ),
        scenario(
            LIFT_SEPARATION, "W1 / The Cargo Lift (Jed's Sacrifice)", "World 1: The Mines",
            "At the Cargo Lift after the gauntlet, with Jed holding the override.",
            listOf(
                "Talk to Jed at the lift controls and ride the lift across.",
                "Hold to call Zeke on the communicator, meet him at the upper landing, then head into Security Checkpoint B."
            ),
            listOf(
                "Jed’s theme carries through the radio call and the reunion.",
                "Control returns with Zeke beside Nova. He is ready first at the checkpoint."
            ),
            "w1_mq04"
        ),
        scenario(
            LAUNCH_CRASH, "W1 / Launch & Planetary Crash", "World 1: The Mines",
            "Inside the Launch Pod with the Chime spliced and navigation console ready.",
            listOf(
                "Use the navigation console in the Launch Pod to trigger scene_launch_crash.",
                "Hold to brace for impact, watch the canopy crash blackout, and inspect the World 2 Crash Site afterward."
            ),
            listOf(
                "Zeke grips the rail when the hold completes. The canopy impact plays once before blackout.",
                "Exploration resumes cleanly at the Sector 9 Crash Site."
            ),
            "w1_mq05"
        ),

        // --- WORLD 2 ---
        scenario(
            ORION, "W2 / Orion's Awakening", "World 2: Sector 9",
            "At the Stasis Ring Array with all inspections complete and the ring console ready.",
            listOf(
                "Open the ring console and complete the bypass alignment.",
                "Swipe up to unseal stasis in scene_w2_orion_awakening, then go west to meet Orion."
            ),
            listOf(
                "The opening pod shot returns. Swipe up to lift the frost and hear Orion take his first breath.",
                "Normal exploration returns at the ring array to recruit Orion."
            ),
            "w2_mq03"
        ),
        scenario(
            ANCHOR_DRILL, "W2 / Anchor Drill (Gh0st Joins)", "World 2: Sector 9",
            "At Canopy Ridge right after defeating the Hunter Beast, ready to run the four-person Anchor Drill.",
            listOf(
                "Tap the Anchor Drill action at Canopy Ridge to trigger scene_anchor_drill.",
                "Slide to sync current and inspect Gh0st's recruitment and Link unlock afterward."
            ),
            listOf(
                "Gh0st offers his hand before the slide. The current steadies before the Link tutorial and recruitment.",
                "Exploration continues normally at Canopy Ridge."
            ),
            "w2_mq04"
        ),
        scenario(
            ASTRA, "W2 / Astra Departure & Spire Descent", "World 2: Sector 9",
            "On the Astra bridge while docked in Sector 9 with all four crew members aboard.",
            listOf(
                "Open the nav console and confirm departure to play scene_w2_astra_departure.",
                "Ask Orion for a lower route and select Take us down to play scene_w2_astra_descent, then explore the Spire sewers."
            ),
            listOf(
                "Liftoff hands control back to the red guidance warning. Descent has a separate approach sound followed by touchdown.",
                "Landing starts Under the Radar in the Spire sewers with exploration active."
            ),
            "w2_mq05"
        ),

        // --- WORLD 3 ---
        scenario(
            W3_LENS_HEIST, "W3 / The Lens Heist", "World 3: The Spire",
            "In the Archive Vault with the light puzzle solved and the Harmonic Lens ready to take.",
            listOf(
                "Inspect the lens relic and finish Zeke’s conversation to start Burn Notice.",
                "Slide to take the Lens. Watch how it responds to Nova before the shutters close."
            ),
            listOf(
                "scene_w3_lens_heist plays and transitions into the Spire lockdown escape.",
                "Exploration stays active afterward."
            ),
            "w3_mq14"
        ),
        scenario(
            W3_FOUNDRY_FLIGHT, "W3 / Flight to the Foundry", "World 3: The Spire",
            "On the Spire Landing Pad Roof after defeating the Administrator and scanning the local curtain.",
            listOf(
                "Launch the Astra from the roof pad to trigger scene_w3_foundry_flight.",
                "Tap when Orion cues the crossing, then watch the Astra touch down on the Obsidian Shelf."
            ),
            listOf(
                "scene_w3_foundry_flight plays and transitions cleanly to World 4.",
                "Exploration stays active on the Obsidian Shelf."
            ),
            "w3_mq15"
        ),

        // --- WORLD 4 ---
        scenario(
            W4_ANVIL_FORGED, "W4 / The Anvil Forged", "World 4: The Foundry",
            "At the Foundry Forge Anvil with the conveyor puzzle solved and the Anvil ready to claim.",
            listOf(
                "Claim the Anvil at the forge to trigger scene_w4_anvil_forged.",
                "Hold to shape Source. Watch the lattice form and fracture before the Walker stirs."
            ),
            listOf(
                "scene_w4_anvil_forged plays and keeps exploration active in the forge.",
                "Quest progresses cleanly toward the Titan Dock."
            ),
            "w4_mq19"
        ),
        scenario(
            W4_RYLOS_SPARED, "W4 / Rylos Spared (Titan Walker)", "World 4: The Foundry",
            "At Titan Dock right before the Titan Walker boss fight (use Insta-Win in combat to jump straight to the cinematic).",
            listOf(
                "Start the Titan Walker encounter at Titan Dock (or use the combat playtest Insta-Win button).",
                "Watch Gh0st lower his weapon, then inspect the dock and take the engine and arrays."
            ),
            listOf(
                "Defeating Titan Walker triggers scene_w4_rylos_spared.",
                "Exploration resumes at Titan Dock with the engine and arrays ready to claim."
            ),
            "w4_mq20"
        ),
        scenario(
            W4_OUTER_SHIELD, "W4 / Outer Shield Breach", "World 4: The Foundry",
            "At Titan Dock after stealing the Deep-Core Engine and arrays, ready to break through the planetary Shield.",
            listOf(
                "Trigger the escape launch at Titan Dock to play scene_w4_outer_shield.",
                "Slide to engage the Phase-Cutters, then watch the register change and dock at the Ring."
            ),
            listOf(
                "The Astra crosses the planetary Shield, then Vale’s order locks down the Ring.",
                "Control returns at Executive Dock with fighters outside and the collar sealed."
            ),
            "w4_mq20"
        ),

        // --- WORLD 5 ---
        scenario(
            W5_ANCHOR_STASIS, "W5 / Anchor Stasis Lunge", "World 5: The Void",
            "In the Deep Anchor Chamber after finding Elara, right before taking the Anchor.",
            listOf(
                "Take the Anchor in the Deep Anchor Chamber to trigger scene_w5_anchor_stasis.",
                "Inspect the Hunter-Killer lunge and chamber aftermath afterward."
            ),
            listOf(
                "scene_w5_anchor_stasis plays with the bespoke Anchor Chamber lunge panel.",
                "Exploration stays active in the chamber afterward."
            ),
            "w5_mq24"
        ),
        scenario(
            W5_SOLOIST_BREACH, "W5 / The Soloist Breach", "World 5: The Void",
            "In Vale's Deep Throne Room right before confronting Vale and witnessing the Soloist breach.",
            listOf(
                "Trigger the confrontation in the Deep Throne Room to play scene_w5_soloist_breach.",
                "Inspect the throne room aftermath afterward."
            ),
            listOf(
                "scene_w5_soloist_breach plays and leaves exploration active in the Throne Room.",
                "Normal progression toward the Tear continues."
            ),
            "w5_mq25"
        ),
        scenario(
            W5_CROSS_THE_TEAR, "W5 / Crossing the Tear", "World 5: The Void",
            "At the Deep Tear after defeating Vale's Avatar, ready to leap into the Source.",
            listOf(
                "Enter the Tear to trigger scene_w5_cross_the_tear.",
                "Hold to cross the Tear and inspect the World 6 Source Campfire afterward."
            ),
            listOf(
                "The crew catches hold before the Tear pulls Elara away.",
                "Exploration resumes at the World 6 Source Campfire."
            ),
            "w5_mq25"
        ),

        // --- WORLD 6 ---
        scenario(
            W6_SONG_FIRE_REUNION, "W6 / Song & Fire Reunion", "World 6: The Source",
            "At the Source Campfire after rescuing Zeke, Gh0st, and Orion, ready to reassemble the crew.",
            listOf(
                "Trigger the reunion at the Source Campfire to play scene_w6_song_fire_reunion.",
                "Inspect the reunited party and campfire afterward."
            ),
            listOf(
                "scene_w6_song_fire_reunion plays and keeps exploration active at the Source Campfire.",
                "The full crew is reunited for the final push."
            ),
            "w6_mq26"
        ),
        scenario(
            W6_JED_ECHO_LESSON, "W6 / Jed's Echo Lesson", "World 6: The Source",
            "At the Source Echo Workbench with Jed's marks found, ready to hear his final lesson.",
            listOf(
                "Interact with the Echo Workbench to trigger scene_w6_jed_echo_lesson.",
                "Pull down during the tactile beat and inspect the workbench aftermath afterward."
            ),
            listOf(
                "scene_w6_jed_echo_lesson plays and keeps exploration active at the workbench.",
                "Normal exploration continues afterward."
            ),
            "w6_sq26"
        ),
        scenario(
            W6_SILENCE_RISES, "W6 / Silence Rises (Ascended Vale)", "World 6: The Source",
            "At the Center of the Source right before defeating Ascended Vale (use Insta-Win in combat to jump straight to the cinematic).",
            listOf(
                "Confront Ascended Vale at the Source Center (or use the combat playtest Insta-Win button).",
                "Watch scene_w6_silence_rises with the bespoke Vale-fractures panel and inspect the Phase 2 aftermath."
            ),
            listOf(
                "Defeating Ascended Vale triggers scene_w6_silence_rises.",
                "Exploration resumes at Source Center ready for the final confrontation."
            ),
            "w6_mq30"
        ),
        scenario(
            W6_FINAL_VICTORY, "W6 / Final Boss & Homecoming", "World 6: The Source",
            "At the Center before Ascended Silence. Play the final fight or use Insta-Win from the combat pause menu.",
            listOf(
                "Defeat Ascended Silence and watch After the Silence.",
                "Solve the Choir Lock, watch the ending, then visit Elara’s receiver south of the diner."
            ),
            listOf(
                "The victory leads to the tuning focus and the credits leave a completed autosave.",
                "The crew has new conversations and the receiver plays the first arrival."
            ),
            "w6_mq30"
        ),
        scenario(
            W6_FINAL_NOTE, "W6 / The Final Note & Epilogue", "World 6: The Source",
            "At the Center of the Source after defeating the final form, ready for the Harmonic Choir Lock.",
            listOf(
                "Open the Harmonic Choir Lock puzzle in Source Center and solve it to trigger scene_w6_final_note and scene_w6_epilogue_credits.",
                "Talk to the crew in the diner, then go south to Elara’s receiver."
            ),
            listOf(
                "The Final Note and Epilogue Credits play through to completion.",
                "Exploration stays active in the New World epilogue room afterward."
            ),
            "w6_mq30"
        ),
        // --- THE ASTRA ---
        scenario(
            GREAT_FRONTIER_TAPES, "Astra / Great Frontier Film Archive (All 10 Tapes)", "The Astra",
            "On the Astra Simulation Deck with all 10 tapes, six restored arcade cabinets, every training program, and all six destinations available.",
            listOf(
                "Select Great Frontier VHS on the Simulation Deck. Play a reel, expand the CRT picture, then eject the tape.",
                "Open arcade cabinets or training console from the Simulation Deck.",
                "Go to the Bridge and use the nav console to select a world."
            ),
            listOf(
                "All 10 reels are available. The play icon blinks beside a stationary PLAY SP label.",
                "All six cabinets and every training program launch from their own menus.",
                "The nav console offers Worlds 1 through 6."
            ),
            "w6_mq30"
        )
    )

    fun checkpoint(id: String, assets: WorldAssetDataSource): GameSessionState? {
        val w1All = (1..5).map { "w1_mq0$it" }.toSet()
        val w2All = (1..5).map { "w2_mq0$it" }.toSet()
        val w3All = (11..15).map { "w3_mq$it" }.toSet()
        val w4All = (16..20).map { "w4_mq$it" }.toSet()
        val w5All = (21..25).map { "w5_mq$it" }.toSet()
        val fullCrew = listOf("nova", "zeke", "orion", "gh0st")

        val initial = when (id) {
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
                    "ms_w1_mq01_workshop_briefed", "ms_w1_mq01_cryo_repaired", "ms_w1_mq01_test_briefed",
                    "ms_w1_mq01_governor_confirmed"
                ),
                roomStates = mapOf(
                    "workshop_yard" to mapOf("loader_cleared" to true, "encounter_cleared:faulted_loader" to true),
                    "workshop_floor" to mapOf("cryo_inductor_installed" to true)
                ),
                completedEvents = setOf(
                    "w1_mq01_receive_starter_kit", "w1_mq01_cryo_inductor_repaired",
                    "w1_mq01_patch_flux_liner", "w1_mq01_confirm_governor"
                ),
                inventory = mapOf("functional_cryo_inductor" to 1),
                revealedNodes = setOf("pit", "workshop")
            )

            RELIC_SYNC -> GameSessionState(
                worldId = "world_1", hubId = "hub_2_logistics", roomId = "echo_heart",
                playerLevel = 4, partyMembers = listOf("nova"),
                completedQuests = setOf("w1_mq01", "w1_mq02"),
                activeQuests = setOf("w1_mq03"), trackedQuestId = "w1_mq03",
                completedMilestones = setOf("ms_w1_mq01_complete", "ms_w1_mq02_complete"),
                revealedNodes = setOf("deep_mine", "echo_chamber")
            )

            LIFT_SEPARATION -> GameSessionState(
                worldId = "world_1", hubId = "hub_2_logistics", roomId = "launch_lift",
                questStageById = mapOf("w1_mq04" to "cargo_lift_sacrifice"),
                questTasksCompleted = mapOf("w1_mq04" to setOf("clear_escape_gauntlet", "reach_cargo_lift")),
                roomStates = mapOf("launch_lift" to mapOf(
                    "encounter_cleared:acoustic_bulwark" to true,
                    "encounter_cleared:resonance_buoy" to true
                )),
                playerLevel = 5, partyMembers = listOf("nova"),
                completedQuests = setOf("w1_mq01", "w1_mq02", "w1_mq03"),
                activeQuests = setOf("w1_mq04"), trackedQuestId = "w1_mq04",
                completedMilestones = setOf("ms_w1_mq01_complete", "ms_w1_mq02_complete", "ms_w1_mq03_complete"),
                revealedNodes = setOf("deep_mine", "echo_chamber", "launch_bay")
            )

            LAUNCH_CRASH -> GameSessionState(
                worldId = "world_1", hubId = "hub_2_logistics", roomId = "launch_pod",
                playerLevel = 5, partyMembers = listOf("nova", "zeke"),
                completedQuests = setOf("w1_mq01", "w1_mq02", "w1_mq03", "w1_mq04"),
                activeQuests = setOf("w1_mq05"), trackedQuestId = "w1_mq05",
                questStageById = mapOf("w1_mq05" to "launch_pod"),
                completedMilestones = setOf(
                    "ms_w1_mq01_complete", "ms_w1_mq02_complete", "ms_w1_mq03_complete",
                    "ms_w1_mq04_complete", "ms_w1_chime_spliced"
                ),
                revealedNodes = setOf("deep_mine", "echo_chamber", "launch_bay")
            )

            ORION -> GameSessionState(
                worldId = "world_2", hubId = "hub_4_facility", roomId = "sector9_stasis_ring_array",
                playerLevel = 6, partyMembers = listOf("nova", "zeke"),
                completedQuests = w1All + setOf("w2_mq01", "w2_mq02"),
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

            ANCHOR_DRILL -> GameSessionState(
                worldId = "world_2", hubId = "hub_3_sector9", roomId = "sector9_canopy_ridge",
                playerLevel = 7, partyMembers = listOf("nova", "zeke", "orion"),
                completedQuests = w1All + setOf("w2_mq01", "w2_mq02", "w2_mq03"),
                activeQuests = setOf("w2_mq04"), trackedQuestId = "w2_mq04",
                questTasksCompleted = mapOf("w2_mq04" to setOf("reach_canopy_ridge", "confront_stalker", "defeat_the_beast")),
                completedMilestones = setOf(
                    "ms_w2_access_unlocked", "ms_w2_mq02_complete", "ms_w2_mq03_complete",
                    "ms_w2_stasis_awake", "ms_w2_orion_identified", "ms_w2_bridge_recovered"
                ),
                roomStates = mapOf("sector9_canopy_ridge" to mapOf("encounter_cleared:the_beast" to true)),
                revealedNodes = setOf("crash_site", "canopy_ridge")
            )

            ASTRA -> GameSessionState(
                worldId = AstraTravel.WORLD_ID, hubId = AstraTravel.HUB_ID, roomId = "astra_bridge",
                astraReturnWorldId = "world_2", astraReturnHubId = "hub_4_facility", astraReturnRoomId = "sector9_hangar_bay",
                playerLevel = 8, partyMembers = fullCrew,
                completedQuests = w1All + (1..4).map { "w2_mq0$it" },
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

            W3_LENS_HEIST -> GameSessionState(
                worldId = "world_3", hubId = "hub_6_upper_city", roomId = "spire_archive_vault",
                playerLevel = 10, partyMembers = fullCrew,
                completedQuests = w1All + w2All + setOf("w3_mq11", "w3_mq12", "w3_mq13"),
                activeQuests = setOf("w3_mq14"), trackedQuestId = "w3_mq14",
                questTasksCompleted = mapOf("w3_mq14" to setOf("enter_archive", "solve_light_puzzle")),
                completedMilestones = setOf("ms_w2_mq05_complete", "ms_w3_mq13_complete", "ms_w3_prism_solved"),
                revealedNodes = setOf("spire_archive")
            )

            W3_FOUNDRY_FLIGHT -> GameSessionState(
                worldId = "world_3", hubId = "hub_6_upper_city", roomId = "spire_landing_pad_roof",
                playerLevel = 11, partyMembers = fullCrew,
                completedQuests = w1All + w2All + setOf("w3_mq11", "w3_mq12", "w3_mq13", "w3_mq14"),
                activeQuests = setOf("w3_mq15"), trackedQuestId = "w3_mq15",
                questTasksCompleted = mapOf("w3_mq15" to setOf("reach_landing_pad", "defeat_administrator", "scan_shield_gap")),
                completedMilestones = setOf("ms_w2_mq05_complete", "ms_w3_mq14_complete"),
                revealedNodes = setOf("spire_archive", "spire_landing_pad")
            )

            W4_ANVIL_FORGED -> GameSessionState(
                worldId = "world_4", hubId = "hub_8_assembly_line", roomId = "foundry_forge_anvil",
                playerLevel = 13, partyMembers = fullCrew,
                completedQuests = w1All + w2All + w3All + setOf("w4_mq16", "w4_mq17", "w4_mq18"),
                activeQuests = setOf("w4_mq19"), trackedQuestId = "w4_mq19",
                questStageById = mapOf("w4_mq19" to "claim_anvil"),
                questTasksCompleted = mapOf("w4_mq19" to setOf("reach_core_chamber", "solve_conveyor_puzzle")),
                completedMilestones = setOf("ms_w3_mq15_complete", "ms_w4_mq18_complete", "ms_w4_conveyor_puzzle_solved"),
                revealedNodes = setOf("foundry_forge")
            )

            W4_RYLOS_SPARED -> GameSessionState(
                worldId = "world_4", hubId = "hub_8_assembly_line", roomId = "foundry_titan_dock",
                playerLevel = 14, partyMembers = fullCrew,
                completedQuests = w1All + w2All + w3All + setOf("w4_mq16", "w4_mq17", "w4_mq18", "w4_mq19"),
                activeQuests = setOf("w4_mq20"), trackedQuestId = "w4_mq20",
                completedMilestones = setOf("ms_w3_mq15_complete", "ms_w4_mq19_complete", "ms_w4_anvil_claimed"),
                revealedNodes = setOf("foundry_forge", "foundry_titan_dock")
            )

            W4_OUTER_SHIELD -> GameSessionState(
                worldId = "world_4", hubId = "hub_8_assembly_line", roomId = "foundry_titan_dock",
                playerLevel = 14, partyMembers = fullCrew,
                completedQuests = w1All + w2All + w3All + setOf("w4_mq16", "w4_mq17", "w4_mq18", "w4_mq19"),
                activeQuests = setOf("w4_mq20"), trackedQuestId = "w4_mq20",
                questStageById = mapOf("w4_mq20" to "steal_and_escape"),
                questTasksCompleted = mapOf("w4_mq20" to setOf("confront_rylos", "defeat_titan_walker", "steal_engine", "steal_arrays")),
                completedMilestones = setOf("ms_w3_mq15_complete", "ms_w4_mq19_complete", "ms_w4_anvil_claimed",
                    "ms_w4_rylos_confronted", "ms_w4_titan_defeated", "ms_w4_engine_stolen", "ms_w4_arrays_stolen"),
                inventory = mapOf("the_anvil" to 1, "deep_core_engine" to 1, "phase_cutter_arrays" to 1),
                roomStates = mapOf("foundry_titan_dock" to mapOf("encounter_cleared:titan_walker_boss" to true)),
                revealedNodes = setOf("foundry_forge", "foundry_titan_dock")
            )

            W5_ANCHOR_STASIS -> GameSessionState(
                worldId = "world_5", hubId = "hub_10_deep_ring", roomId = "deep_anchor_chamber",
                playerLevel = 16, partyMembers = fullCrew,
                completedQuests = w1All + w2All + w3All + w4All + setOf("w5_mq21", "w5_mq22", "w5_mq23"),
                activeQuests = setOf("w5_mq24"), trackedQuestId = "w5_mq24",
                questTasksCompleted = mapOf("w5_mq24" to setOf("find_elara")),
                completedMilestones = setOf("ms_w4_mq20_complete", "ms_w5_mq23_complete"),
                revealedNodes = setOf("deep_anchor_chamber")
            )

            W5_SOLOIST_BREACH -> GameSessionState(
                worldId = "world_5", hubId = "hub_10_deep_ring", roomId = "deep_throne_room",
                playerLevel = 17, partyMembers = fullCrew,
                completedQuests = w1All + w2All + w3All + w4All + setOf("w5_mq21", "w5_mq22", "w5_mq23", "w5_mq24"),
                activeQuests = setOf("w5_mq25"), trackedQuestId = "w5_mq25",
                questTasksCompleted = mapOf("w5_mq25" to setOf("reach_throne")),
                completedMilestones = setOf("ms_w4_mq20_complete", "ms_w5_mq24_complete"),
                revealedNodes = setOf("deep_anchor_chamber", "deep_throne_room")
            )

            W5_CROSS_THE_TEAR -> GameSessionState(
                worldId = "world_5", hubId = "hub_10_deep_ring", roomId = "deep_tear",
                playerLevel = 17, partyMembers = fullCrew,
                completedQuests = w1All + w2All + w3All + w4All + setOf("w5_mq21", "w5_mq22", "w5_mq23", "w5_mq24"),
                activeQuests = setOf("w5_mq25"), trackedQuestId = "w5_mq25",
                questTasksCompleted = mapOf("w5_mq25" to setOf("reach_throne", "witness_soloist", "defeat_avatar")),
                completedEvents = setOf("w5_mq25_defeat_avatar"),
                completedMilestones = setOf("ms_w4_mq20_complete", "ms_w5_mq24_complete", "ms_w5_avatar_defeated"),
                roomStates = mapOf("deep_tear" to mapOf("encounter_cleared:compliance_avatar" to true)),
                revealedNodes = setOf("deep_anchor_chamber", "deep_throne_room", "deep_tear")
            )

            W6_SONG_FIRE_REUNION -> GameSessionState(
                worldId = "world_6", hubId = "hub_11_event_horizon", roomId = "source_campfire",
                playerLevel = 18, partyMembers = fullCrew,
                completedQuests = w1All + w2All + w3All + w4All + w5All,
                activeQuests = setOf("w6_mq26"), trackedQuestId = "w6_mq26",
                questTasksCompleted = mapOf("w6_mq26" to setOf("rescue_zeke", "rescue_gh0st", "rescue_orion")),
                completedMilestones = setOf("ms_w5_mq25_complete"),
                revealedNodes = setOf("source_campfire_node")
            )

            W6_JED_ECHO_LESSON -> GameSessionState(
                worldId = "world_6", hubId = "hub_11_event_horizon", roomId = "source_echo_workbench",
                playerLevel = 19, partyMembers = fullCrew,
                completedQuests = w1All + w2All + w3All + w4All + w5All + setOf("w6_mq26"),
                activeQuests = setOf("w6_mq27"), trackedQuestId = "w6_mq27",
                completedMilestones = setOf("ms_w5_mq25_complete", "ms_w6_mq26_complete", "ms_w6_jed_marks_found"),
                revealedNodes = setOf("source_campfire_node", "source_echo_mines_node")
            )

            W6_SILENCE_RISES -> GameSessionState(
                worldId = "world_6", hubId = "hub_12_singularity", roomId = "source_center",
                playerLevel = 20, partyMembers = fullCrew,
                completedQuests = w1All + w2All + w3All + w4All + w5All + setOf("w6_mq26", "w6_mq27", "w6_mq28", "w6_mq29"),
                activeQuests = setOf("w6_mq30"), trackedQuestId = "w6_mq30",
                questTasksCompleted = mapOf("w6_mq30" to setOf("confront_vale")),
                completedMilestones = setOf("ms_w5_mq25_complete", "ms_w6_mq29_complete"),
                revealedNodes = setOf("source_center_node")
            )

            W6_FINAL_VICTORY, W6_FINAL_NOTE -> {
                val afterVictory = id == W6_FINAL_NOTE
                GameSessionState(
                    worldId = "world_6", hubId = "hub_12_singularity", roomId = "source_center",
                    playerLevel = 20, partyMembers = fullCrew,
                    completedQuests = w1All + w2All + w3All + w4All + w5All + setOf("w6_mq26", "w6_mq27", "w6_mq28", "w6_mq29"),
                    activeQuests = setOf("w6_mq30"), trackedQuestId = "w6_mq30",
                    questTasksCompleted = mapOf("w6_mq30" to buildSet {
                        addAll(setOf("confront_vale", "defeat_vale"))
                        if (afterVictory) add("defeat_god_form")
                    }),
                    questStageById = mapOf("w6_mq30" to if (afterVictory) "final_note" else "singularity"),
                    completedEvents = buildSet {
                        addAll(setOf("w6_mq30_confront_vale", "w6_mq30_defeat_vale"))
                        if (afterVictory) add("w6_mq30_defeat_god")
                    },
                    completedMilestones = setOf("ms_w5_mq25_complete", "ms_w6_mq29_complete"),
                    roomStates = mapOf("source_center" to mapOf(
                        "encounter_cleared:ascended_vale" to true,
                        "encounter_cleared:ascended_god" to afterVictory
                    )),
                    revealedNodes = setOf("source_center_node")
                )
            }

            GREAT_FRONTIER_TAPES -> GameSessionState(
                worldId = AstraTravel.WORLD_ID, hubId = AstraTravel.HUB_ID, roomId = "astra_simulation_deck",
                astraReturnWorldId = "world_2", astraReturnHubId = "hub_4_facility", astraReturnRoomId = "sector9_hangar_bay",
                playerLevel = 20, partyMembers = fullCrew,
                completedQuests = w1All + w2All + w3All + w4All + w5All + (26..30).map { "w6_mq$it" },
                completedMilestones = setOf(
                    "ms_w2_mq05_complete", "ms_w3_mq15_complete", "ms_w4_mq20_complete", "ms_w5_mq25_complete", "ms_game_complete",
                    "ms_all_arcade_cabinets_restored", "ms_arcade_deep_mine_install_seen", "ms_arcade_canopy_hopper_install_seen",
                    "ms_arcade_spire_infiltrator_install_seen", "ms_arcade_slag_catcher_install_seen",
                    "ms_arcade_orbital_defense_install_seen", "ms_arcade_harmonic_pulse_install_seen"
                ),
                arcadeProgress = AstraCatalog.arcades.associate { it.id to ArcadeCabinetProgress(discovered = true, repaired = true, installed = true) },
                inventory = AstraCatalog.films.associate { it.first to 1 },
                revealedNodes = AstraTravel.destinations.map { it.nodeId }.toSet() + AstraTravel.NODE_ID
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
        id, title, startingState, DebugScenarioCategory.CINEMATICS, DebugScenarioDestination.EXPLORATION, world,
        DebugTestProcedure(
            DebugFixture.SETPIECE, startingState, steps, expected, setOf("quests:$quest"),
            "Starts just before the cinematic in live exploration and stays in exploration afterward.",
            targetId = id
        )
    )
}
