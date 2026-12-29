package com.example.starborn.domain.combat

import com.example.starborn.domain.leveling.CrewBuildPrototype
import com.example.starborn.domain.model.Enemy

/** Room-specific enemy tempo. Opening ATB is separate from refill speed. */
data class CrewEncounterTempo(
    val orbitalFighter: Int = 8,
    val sourceShadow: Int = 8,
    val distortedSentinel: Int = 8,
    val glitchHound: Int = 10,
    val lateEncounterPacingEnabled: Boolean = true
) {
    init { require(listOf(orbitalFighter, sourceShadow, distortedSentinel, glitchHound).all { it >= 0 }) }

    /** One combatant per configured enemy type gets a head start in a normal opening. */
    fun openingAtbFloor(roomId: String?, enemyId: String): Float = if (!lateEncounterPacingEnabled) 0f else when (roomId to enemyId) {
        "workshop_yard" to "faulted_loader" -> 0.62f
        "admin_security" to "acoustic_bulwark" -> 0.74f
        "mine_alpha" to "echo_borer" -> 0.85f
        "mine_checkpoint" to "acoustic_bulwark" -> 0.72f
        "mine_checkpoint" to "dominion_dampener" -> 0.80f
        "mine_conveyor" to "pressure_hauler" -> 0.88f
        "mine_sifter" to "pressure_hauler" -> 0.88f
        "mine_shoring" to "pressure_hauler" -> 0.88f
        "launch_access" to "siren_skimmer" -> 0.84f
        "launch_access" to "echo_borer" -> 0.78f
        "launch_lift" to "acoustic_bulwark" -> 0.70f
        "launch_lift" to "resonance_buoy" -> 0.78f
        "launch_checkpoint" to "resonance_buoy" -> 0.86f
        "launch_checkpoint" to "dominion_dampener" -> 0.74f
        "sector9_canopy_ridge" to "the_beast" -> .98f
        "sector9_stream_pools" to "mist_glider",
        "sector9_foyer_left_gallery" to "ruin_guardian" -> 0.94f
        "sector9_stream_wetlands" to "spore_spitter",
        "sector9_vents_gantry" to "sentinel_orb",
        "sector9_wilds_thickets" to "razor_vine",
        "sector9_wilds_nest" to "shard_hound" -> 0.86f
        "sector9_canopy" to "stalker_vine" -> 0.94f
        "sector9_canopy" to "spore_spitter" -> 0.83f
        "sector9_stream_cave_depths" to "moss_borer" -> 0.85f
        "spire_landing_pad_roof" to "heavy_mech" -> 0.90f
        "spire_landing_pad_roof" to "administrator_boss" -> 0.85f
        "foundry_waste_intake" to "slag_golem" -> 0.85f
        "foundry_waste_intake" to "magma_drone" -> 0.80f
        "foundry_conveyor_belt" to "magma_drone" -> 0.90f
        "foundry_conveyor_belt" to "welder_bot" -> 0.78f
        "foundry_power_core" to "phantom_prototype" -> 0.88f
        "foundry_power_core_scale_final" to "slag_golem" -> 0.90f
        "foundry_power_core_scale_final" to "welder_bot" -> 0.92f
        "orbital_executive_dock" to "orbital_fighter" -> 0.90f
        "orbital_grand_concourse" to "customs_screener" -> 0.88f
        "orbital_security_hub" to "compliance_officer" -> 0.86f
        "deep_tear" to "compliance_avatar" -> 0.88f
        "source_zeke_review_loop" to "manager_projection" -> 0.85f
        "source_gh0st_kill_suite" to "endless_war_echo" -> 0.85f
        "source_orion_tide_well" to "silent_shore_wraith" -> 0.85f
        "source_memory_fragments" to "glitch_hound" -> 0.88f
        "source_spire_arena" to "nightmare_guard" -> 0.94f
        "source_spire_arena" to "memory_leak" -> 0.87f
        "source_center" to "ascended_vale" -> 0.96f
        else -> 0f
    }

    fun preparationAtb(roomId: String?, enemyId: String): Float = if (!lateEncounterPacingEnabled) 0f else when (roomId to enemyId) {
        "sector9_foyer_left_gallery" to "ruin_guardian",
        "sector9_stream_wetlands" to "spore_spitter",
        "sector9_stream_pools" to "mist_glider",
        "sector9_wilds_nest" to "shard_hound" -> 0.55f
        "sector9_vents_gantry" to "sentinel_orb",
        "sector9_canopy" to "spore_spitter",
        "sector9_stream_cave_depths" to "moss_borer",
        "spire_landing_pad_roof" to "heavy_mech" -> 0.42f
        "spire_landing_pad_roof" to "administrator_boss" -> 0.50f
        "foundry_waste_intake" to "slag_golem" -> 0.58f
        "foundry_waste_intake" to "magma_drone" -> 0.50f
        "foundry_conveyor_belt" to "magma_drone" -> 0.55f
        "foundry_conveyor_belt" to "welder_bot" -> 0.45f
        "foundry_power_core" to "flame_trooper",
        "foundry_power_core" to "phantom_prototype" -> 0.55f
        "foundry_power_core_scale_final" to "slag_golem" -> 0.62f
        "foundry_power_core_scale_final" to "welder_bot" -> 0.45f
        "foundry_titan_dock" to "titan_walker_boss" -> 0.52f
        "orbital_executive_dock" to "orbital_fighter" -> 0.62f
        "orbital_security_hub" to "compliance_officer" -> 0.60f
        "source_zeke_review_loop" to "manager_projection",
        "source_gh0st_kill_suite" to "endless_war_echo",
        "source_orion_tide_well" to "silent_shore_wraith" -> 0.55f
        "source_spire_arena" to "memory_leak",
        "source_spire_arena" to "nightmare_guard" -> 0.60f
        "deep_tear" to "compliance_avatar" -> 0.54f
        "source_center" to "ascended_vale" -> 0.45f
        else -> 0f
    }

    fun followUpAtb(roomId: String?, enemyId: String, skillId: String): Float =
        if (!lateEncounterPacingEnabled) 0f else when (roomId) {
            "mine_conveyor", "mine_sifter", "mine_shoring" -> if (enemyId == "pressure_hauler" && skillId == "hydraulic_overheat") 0.72f else 0f
            "sector9_foyer_left_gallery" -> if (skillId == "sector9_ward") 0.78f else 0f
            "sector9_stream_pools" -> if (skillId == "sector9_mist") 0.75f else 0f
            "sector9_canopy" -> if (enemyId == "stalker_vine" && skillId == "sector9_shelter") 0.55f else 0f
            "foundry_waste_intake" -> when {
                enemyId == "slag_golem" && skillId == "slag_cooldown" -> 0.68f
                enemyId == "magma_drone" && skillId == "foundry_heat_vent" -> 0.65f
                else -> 0f
            }
            "orbital_security_hub" -> if (enemyId == "compliance_officer" && skillId == "ring_designate") 0.70f else 0f
            "deep_tear" -> when {
                enemyId == "compliance_avatar" && skillId == "ring_link_exposure" -> 0.55f
                enemyId == "compliance_avatar" && skillId == "avatar_recalibration" -> 0.68f
                else -> 0f
            }
            "source_spire_arena" -> when {
                enemyId == "nightmare_guard" && skillId == "source_memory_shelter" -> 0.75f
                enemyId == "nightmare_guard" && skillId == "source_expose" -> 0.65f
                enemyId == "memory_leak" && skillId == "source_expose" -> 0.68f
                else -> 0f
            }
            "source_center" -> when {
                enemyId == "ascended_vale" && skillId == "source_accuse" -> 0.40f
                enemyId == "ascended_vale" && skillId == "source_recover" -> 0.55f
                enemyId == "ascended_god" && skillId == "source_recover" -> 0.60f
                else -> 0f
            }
            else -> 0f
        }

    fun apply(enemy: Enemy, roomId: String?, prototypeVersion: Int): Enemy {
        val paced = if (lateEncounterPacingEnabled) openingPattern(enemy, roomId) else enemy
        if (prototypeVersion != CrewBuildPrototype.VERSION) return paced
        val speed = when (roomId) {
            "orbital_executive_dock" -> orbitalFighter.takeIf { enemy.id == "orbital_fighter" }
            "source_memory_fragments" -> when (enemy.id) {
                "source_shadow" -> sourceShadow
                "distorted_sentinel" -> distortedSentinel
                "glitch_hound" -> glitchHound
                else -> null
            }
            else -> null
        } ?: return paced
        return paced.copy(speed = speed)
    }

    private fun openingPattern(enemy: Enemy, roomId: String?): Enemy {
        val pattern = enemy.authored ?: return enemy
        return when (roomId to enemy.id) {
            "sector9_stream_cave_depths" to "moss_borer" -> enemy.copy(
                speed = 13,
                authored = pattern.copy(cycle = listOf("sector9_exhale", "sector9_exposed_recovery", "gnaw", "sector9_carapace"))
            )
            "spire_landing_pad_roof" to "heavy_mech" -> enemy.copy(
                speed = 16,
                authored = pattern.copy(cycle = listOf("spire_heat_sweep", "spire_open_vents", "guard_protocol", "spire_recover"))
            )
            "foundry_conveyor_belt" to "welder_bot" -> enemy.copy(
                speed = 17,
                authored = pattern.copy(cycle = listOf("field_weld", "torch_cut", "torch_cut"))
            )
            "foundry_power_core_scale_final" to "welder_bot" -> enemy.copy(speed = 19)
            "foundry_power_core_scale_final" to "slag_golem" -> enemy.copy(speed = 14)
            "orbital_grand_concourse" to "customs_screener" -> enemy.copy(
                abilities = enemy.abilities + "ring_detain",
                authored = pattern.copy(
                    cycle = listOf("ring_designate", "ring_detain", "ring_recover"),
                    windups = mapOf("ring_detain" to "Scanner paddles lining up a detention sweep"),
                    preferredTargetStatus = "ring_detention_mark",
                    interruptOnDamage = setOf("ring_detain")
                )
            )
            "orbital_security_hub" to "compliance_officer" -> enemy.copy(speed = 26)
            "source_memory_fragments" to "glitch_hound" -> enemy.copy(
                abilities = enemy.abilities + "source_glitch_snap",
                authored = pattern.copy(cycle = listOf("source_glitch_snap") + pattern.cycle)
            )
            "source_center" to "ascended_vale" -> enemy.copy(
                abilities = enemy.abilities + "source_accuse",
                authored = pattern.copy(cycle = listOf("source_accuse") + pattern.cycle)
            )
            else -> enemy
        }
    }
}
