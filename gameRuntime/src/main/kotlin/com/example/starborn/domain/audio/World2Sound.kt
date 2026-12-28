package com.example.starborn.domain.audio

import com.example.starborn.domain.session.GameSessionState

/** Campaign-only decisions. Reuse the packaged foley until replacement takes pass audition. */
object World2Sound {
    enum class Surface(val cue: String, val gain: Float, val touch: Float, val click: Boolean = false) {
        SAND("sfx_step_gravel", .22f, .15f),
        WET_STONE("sfx_step_stone", .32f, .24f),
        TILE("sfx_step_stone", .34f, .22f, true),
        DECK("sfx_step_metal", .29f, .28f, true),
        WATER("sfx_step_water", .27f, .22f),
        FOLIAGE("sfx_step_foliage", .45f, .18f),
        STONE("sfx_step_stone", .38f, .22f),
        GRAVEL("sfx_step_gravel", .27f, .22f),
        METAL("sfx_step_metal", .34f, .22f)
    }

    private val surfaces = buildMap {
        fun bind(material: Surface, vararg rooms: String) = rooms.forEach { put(it, material) }
        bind(Surface.GRAVEL,
            "sector9_crash_site", "sector9_ridge_crevice"
        )
        bind(Surface.METAL,
            "sector9_pod_interior", "sector9_landing_drop", "sector9_coastal_research_station",
            "sector9_power_turbine", "sector9_power_manifold", "sector9_power_valve",
            "sector9_the_sky", "sector9_sky_mesosphere", "sector9_sky_shield_threshold",
            "sector9_sky_sensor_buoy", "sector9_sky_barrier_core", "sector9_sky_hard_deck"
        )
        bind(Surface.FOLIAGE,
            "sector9_landing_brush", "sector9_landing_glade", "sector9_landing_perimeter",
            "sector9_canopy", "sector9_wilds_thickets", "sector9_wilds_nest",
            "sector9_wilds_hollow", "sector9_wilds_grave", "sector9_wilds_overlook",
            "sector9_wilds_canopy_walk", "sector9_wilds_dense_brush", "sector9_wilds_clearance",
            "sector9_ridge_climb"
        )
        bind(Surface.WATER,
            "sector9_landing_stream", "sector9_stream_pools", "sector9_stream_wetlands",
            "sector9_stream_tidepools", "sector9_stream_sunken_passage", "sector9_beach_pools"
        )
        bind(Surface.TILE,
            "sector9_wilds_archway", "sector9_wilds_lookout", "sector9_temple_plaza",
            "sector9_temple_vestibule", "sector9_temple_lock_chamber", "sector9_temple_left_wing",
            "sector9_temple_right_wing", "sector9_temple_gate", "sector9_foyer_grand_hall",
            "sector9_foyer_left_gallery", "sector9_foyer_right_gallery", "sector9_foyer_security_hub",
            "sector9_foyer_vault_door", "sector9_hall_of_echoes", "sector9_hall_echo_alcoves",
            "sector9_hall_acoustics_lab", "sector9_hall_reflection_pool", "sector9_archive_vault",
            "sector9_archive_reading_room", "sector9_archive_tuning_bay", "sector9_archive_secret_stash",
            "sector9_stasis_chamber", "sector9_stasis_ring_array", "sector9_stasis_coolant_lines",
            "sector9_stasis_observation", "sector9_source_gate", "sector9_gate_emitter_left",
            "sector9_gate_emitter_right"
        )
        bind(Surface.SAND,
            "sector9_stream_flats", "sector9_beach_cove", "sector9_beach_cargo",
            "sector9_beach_dunes"
        )
        bind(Surface.WET_STONE,
            "sector9_stream_falls", "sector9_stream_cave_entrance", "sector9_stream_cave_depths",
            "sector9_beach_cave", "sector9_beach_pillar", "sector9_sunken_aethel_vault",
            "spire_sewers_landing"
        )
        bind(Surface.STONE,
            "sector9_beach_cliffs", "sector9_beach_grotto", "sector9_ridge_ledges",
            "sector9_ridge_overhang", "sector9_canopy_ridge", "sector9_ridge_viewpoint",
            "sector9_ridge_sniper_perch", "sector9_ridge_plateau"
        )
        bind(Surface.DECK,
            "sector9_conduit_crawlspace", "sector9_conduit_junction", "sector9_conduit_breaker_room",
            "sector9_conduit_access_shaft", "sector9_vents_gantry", "sector9_vents_access_grate",
            "sector9_vents_tech_alcove", "sector9_power_breaker_deck", "sector9_hangar_bay",
            "sector9_hangar_scaffolding", "sector9_hangar_staging", "sector9_hangar_tower",
            "sector9_hangar_fuel_lines", "sector9_hangar_lock", "astra_bridge",
            "astra_common_room", "astra_quarters", "astra_cargo_bay",
            "astra_simulation_deck"
        )
    }

    fun surface(room: String?, drained: Boolean = false): Surface? =
        if (room == "sector9_stream_sunken_passage" && drained) Surface.WET_STONE else surfaces[room]

    private val quiet = setOf(
        "sector9_sunken_aethel_vault", "sector9_temple_plaza", "sector9_temple_vestibule",
        "sector9_temple_lock_chamber", "sector9_temple_left_wing", "sector9_temple_right_wing",
        "sector9_temple_gate", "sector9_foyer_grand_hall", "sector9_hall_of_echoes",
        "sector9_hall_echo_alcoves", "sector9_hall_acoustics_lab", "sector9_hall_reflection_pool",
        "astra_quarters"
    )

    data class Mix(val beds: Map<String, Float>, val silent: Boolean)

    fun mix(room: String, base: Map<String, Float>, session: GameSessionState, inFlight: Boolean,
            landing: Boolean): Mix? {
        val flags = session.completedMilestones
        if (room.startsWith("astra_") && ("ms_w4_engine_stolen" in flags ||
                session.worldId != null && session.worldId != "world_2" && "w2_mq05" !in session.activeQuests)) return null
        val beds = when {
            room == "sector9_stream_sunken_passage" &&
                session.roomStates[room]?.get("sluice_drained") == true -> mapOf("amb_cave_drips" to .25f)
            room.startsWith("sector9_hangar_") && "ms_w2_bridge_installed" in flags ->
                base + ("amb_astra_interior" to .46f)
            room == "astra_bridge" && inFlight -> mapOf("amb_astra_interior" to .95f)
            else -> base
        }
        val beforeRollCall = room == "sector9_crash_site" && "w2_mq01" in session.activeQuests &&
            "ms_w2_zeke_stabilized" !in flags && "check_on_zeke" !in session.questTasksCompleted["w2_mq01"].orEmpty()
        val ridgePause = room == "sector9_canopy_ridge" && "ms_w2_stalker_confronted" in flags &&
            "ms_w2_link_unlocked" !in flags && "w2_mq04" !in session.completedQuests
        val sleeping = "amb_w2_stasis_chamber" in beds && "ms_w2_stasis_awake" !in flags &&
            "ms_w2_mq03_complete" !in flags && "w2_mq03" !in session.completedQuests && "orion" !in session.partyMembers
        return Mix(if (beforeRollCall) beds.mapValues { it.value * .62f } else beds, room in quiet || beforeRollCall || ridgePause || sleeping || landing)
    }

    fun scoreGain(cue: String): Float? = when (cue) {
        "music_w2_sector9_explore" -> .80f
        "music_w2_tideglass_beach", "music_w3_spire_explore", "music_gh0st_theme" -> .78f
        "music_w2_ancient_gateway" -> .72f
        "music_w2_stasis_sanctuary", "music_cinematic_crash" -> .68f
        "music_astra_common_room" -> .70f
        "music_astra_bridge", "music_zeke_theme" -> .76f
        "music_orion_theme" -> .75f
        else -> null
    }
}
