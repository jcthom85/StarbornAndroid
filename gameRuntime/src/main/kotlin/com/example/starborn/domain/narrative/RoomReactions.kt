package com.example.starborn.domain.narrative

import com.example.starborn.domain.session.GameSessionState

/**
 * One-shot, non-blocking crew reactions when stepping into iconic Worlds 2–5 rooms.
 * Keeps exploration between main story beats alive with companion voice and memory.
 */
object RoomReactions {

    data class Reaction(
        val id: String,
        val roomId: String,
        val line: String,
        val requiresParty: Set<String> = emptySet(),
        val forbidsParty: Set<String> = emptySet(),
        val requiresMilestones: Set<String> = emptySet()
    )

    private val entries: List<Reaction> = listOf(
        // World 1
        Reaction(
            id = "w1_pit_landing_shift",
            roomId = "pit_L1_landing",
            line = "Nova: “First-cage horn’s already whining. Skillet smoke from Pam’s Mess Hall east—and Jed’s yellow rail straight west.”",
            requiresParty = setOf("nova"),
            requiresMilestones = setOf("ms_w1_mq01_jed_talked")
        ),
        Reaction(
            id = "w1_server_hub_zeke",
            roomId = "server_hub",
            line = "Zeke: “Those racks aren’t indexing ore tonnage—they’re archiving acoustic scans from beneath every Pit sector.”",
            requiresParty = setOf("zeke")
        ),
        Reaction(
            id = "w1_mine_landing_zeke",
            roomId = "mine_landing",
            line = "Zeke: “Air tastes like wet copper down here. Keep that cutter lamp high—clerk orientation definitely stopped at Floor 1.”",
            requiresParty = setOf("zeke")
        ),
        Reaction(
            id = "w1_mine_vault_zeke",
            roomId = "mine_sealed_munitions_vault",
            line = "Zeke: “You just used Dominion’s own ore cart as a lockpick. Remind me never to audit your tool receipts.”",
            requiresParty = setOf("zeke")
        ),
        Reaction(
            id = "w1_mine_threshold_zeke",
            roomId = "mine_threshold",
            line = "Zeke: “Look where the drill scars stop dead at that black seam. Dominion didn’t dig this shaft, Nova—they built the colony on top of it.”",
            requiresParty = setOf("zeke")
        ),
        Reaction(
            id = "w1_echo_walkway_zeke",
            roomId = "echo_walkway",
            line = "Zeke: “...My boots stopped making noise. Why aren’t our boots making any noise?”",
            requiresParty = setOf("zeke")
        ),
        // World 2
        Reaction(
            id = "w2_beach_dunes_zeke",
            roomId = "sector9_beach_dunes",
            line = "Zeke: “Star-sand’s getting in my boots. If it glows in the dark, I’m blaming Orion.”",
            requiresParty = setOf("zeke")
        ),
        Reaction(
            id = "w2_aethel_vault_orion",
            roomId = "sector9_sunken_aethel_vault",
            line = "Orion: “Old Aethel coral. They tuned these pillars to sing when the tide came in.”",
            requiresParty = setOf("orion")
        ),
        Reaction(
            id = "w2_hunters_blind_zeke",
            roomId = "sector9_wilds_lookout",
            line = "Zeke: “Warm brass on the stone. Whoever’s watching this ridge has steady hands.”",
            requiresParty = setOf("zeke"),
            forbidsParty = setOf("gh0st")
        ),
        Reaction(
            id = "w2_beach_cargo_zeke",
            roomId = "sector9_beach_cargo",
            line = "Zeke: “Half a Dominion freight manifest washed up here. Nobody ever came back for the crew.”",
            requiresParty = setOf("zeke")
        ),

        // World 3
        Reaction(
            id = "w3_night_market_gh0st",
            roomId = "spire_night_market",
            line = "Gh0st: “Keep your coats loose. Everybody down here reads posture before they read faces.”",
            requiresParty = setOf("gh0st")
        ),
        Reaction(
            id = "w3_drone_alcove_gh0st",
            roomId = "spire_drone_test_alcove",
            line = "Gh0st: “Same sensor rigs they run on the roof. Scan that telemetry and we own their blind spots.”",
            requiresParty = setOf("gh0st")
        ),
        Reaction(
            id = "w3_safehouse_roof_orion",
            roomId = "spire_safehouse_roof",
            line = "Orion: “That skyline looks close enough to touch until you feel the shield glass hum.”",
            requiresParty = setOf("orion")
        ),
        Reaction(
            id = "w3_rigging_deck_zeke",
            roomId = "spire_rigging_deck",
            line = "Zeke: “Now this I understand—good steel, honest load tables, and cables that warn you before they snap.”",
            requiresParty = setOf("zeke")
        ),

        // World 4
        Reaction(
            id = "w4_obs_booth_gh0st",
            roomId = "foundry_conditioning_observation",
            line = "Gh0st: “Tinted glass so the people running the chairs never had to meet anybody’s eyes.”",
            requiresParty = setOf("gh0st")
        ),
        Reaction(
            id = "w4_intake_overlook_zeke",
            roomId = "foundry_intake_overlook",
            line = "Zeke: “Look at the serial plates in the slag. Half those rigs came off Pit salvage lines.”",
            requiresParty = setOf("zeke")
        ),
        Reaction(
            id = "w4_cooling_springs_orion",
            roomId = "foundry_cooling_springs",
            line = "Orion: “Warm mineral steam. Closest thing to Sector 9’s coast since we lifted off.”",
            requiresParty = setOf("orion")
        ),

        // World 5
        Reaction(
            id = "w5_solarium_orion",
            roomId = "orbital_solarium",
            line = "Orion: “Real soil under fake stars. Even up here, somebody still missed dirt.”",
            requiresParty = setOf("orion")
        ),
        Reaction(
            id = "w5_exec_dock_rylos_gh0st",
            roomId = "orbital_executive_dock",
            line = "Gh0st: “Rylos’s dock clearances still work on the outer locks. Leaving him breathing bought us time.”",
            requiresParty = setOf("gh0st"),
            requiresMilestones = setOf("ms_w4_rylos_confronted")
        ),
        Reaction(
            id = "w5_backup_rack_nova",
            roomId = "deep_backup_rack",
            line = "Nova: “Frost on a purged rack means somebody hid a routine where Vale forgot to sweep.”",
            requiresParty = setOf("nova")
        )
    )

    fun stateKey(reactionId: String): String = "crew_reaction:$reactionId"

    fun pickForEntry(roomId: String, session: GameSessionState): Reaction? {
        val party = session.partyMembers.map { it.lowercase() }.toSet()
        val roomState = session.roomStates[roomId].orEmpty()
        return entries.firstOrNull { entry ->
            entry.roomId == roomId &&
                roomState[stateKey(entry.id)] != true &&
                entry.requiresParty.all { it in party } &&
                entry.forbidsParty.none { it in party } &&
                entry.requiresMilestones.all { it in session.completedMilestones }
        }
    }

    fun all(): List<Reaction> = entries
}
