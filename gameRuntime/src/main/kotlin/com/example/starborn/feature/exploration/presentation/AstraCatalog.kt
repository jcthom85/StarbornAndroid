package com.example.starborn.feature.exploration.presentation

/** Authored Android catalogs, shared without rewriting titles, descriptions or identifiers. */
data class SimulationProgramDefinition(val title: String, val category: String, val enemyIds: List<String>, val description: String, val accentArgb: Long)
data class AstraArcadeDefinition(val id: String, val title: String, val worldHint: String = "")

data class AstraArcadeStatusUi(
    val id: String,
    val title: String,
    val worldHint: String,
    val discovered: Boolean,
    val installed: Boolean,
    val highScore: Int,
    val claimedTiers: Set<String>
)

object AstraCatalog {
    val arcades = listOf(
        AstraArcadeDefinition("deep_mine_asteroid_drill", "Deep Mine Asteroid Drill", "World 1 · Mining Colony"),
        AstraArcadeDefinition("canopy_hopper", "Canopy Hopper", "World 2 · Sector 9 Canopy"),
        AstraArcadeDefinition("spire_infiltrator", "Spire Infiltrator", "World 3 · Executive Spire"),
        AstraArcadeDefinition("slag_catcher", "Slag Catcher", "World 4 · Foundry Smelter"),
        AstraArcadeDefinition("orbital_defense", "Orbital Defense 2000", "World 5 · Zenith Ring"),
        AstraArcadeDefinition("harmonic_pulse", "Harmonic Pulse", "World 6 · The Source"))
    const val simulationRules = "Training uses your current loadout. Consumables are spent and injuries carry over. Simulations grant no XP, AP, credits or loot."

    fun availableSimulations(state: com.example.starborn.domain.session.GameSessionState): List<SimulationProgramDefinition> {
        fun completed(quest: String) = quest in state.completedQuests || "ms_${quest}_complete" in state.completedMilestones
        fun defeated(enemy: String): Boolean = when (enemy) {
            "the_iron_warden" -> "ms_w1_warden_defeated" in state.completedMilestones || completed("w1_mq05")
            "the_beast" -> "ms_w2_beast_defeated" in state.completedMilestones || completed("w2_mq04") || completed("w2_mq05")
            "administrator_boss" -> "defeat_administrator" in state.questTasksCompleted["w3_mq15"].orEmpty() || completed("w3_mq15")
            "titan_walker_boss" -> "ms_w4_titan_defeated" in state.completedMilestones || completed("w4_mq20")
            "compliance_avatar" -> "ms_w5_avatar_defeated" in state.completedMilestones || completed("w5_mq25")
            "ascended_vale" -> "defeat_vale" in state.questTasksCompleted["w6_mq30"].orEmpty() || completed("w6_mq30")
            "ascended_god" -> "defeat_god" in state.questTasksCompleted["w6_mq30"].orEmpty() || completed("w6_mq30")
            else -> false
        }
        return simulations.filter { program -> when (program.category) {
            "TRAINING PROTOCOLS" -> program.enemyIds != listOf("ruin_guardian") || completed("w2_mq05")
            "APEX BOSS ARCHIVES" -> program.enemyIds.all(::defeated)
            else -> when (program.enemyIds) {
                listOf("magma_drone", "slag_golem", "welder_bot") -> completed("w4_mq20")
                listOf("riot_guard", "corporate_assassin", "heavy_mech") -> completed("w3_mq15")
                listOf("elite_guard", "void_turret", "hk_droid") -> completed("w5_mq25")
                else -> program.enemyIds.all(::defeated)
            }
        } }
    }
    val simulations = listOf(
        SimulationProgramDefinition("Sentinel Target Droid", "TRAINING PROTOCOLS", listOf("sentinel_mki"), "Basic targeting calibration & ATB cadence.", 0xFF00E5FFL),
        SimulationProgramDefinition("Faulted Loader Sub-Routine", "TRAINING PROTOCOLS", listOf("faulted_loader"), "Exploit the relay’s Shock weakness to shorten active cooldowns.", 0xFF00E5FFL),
        SimulationProgramDefinition("Ruin-Guardian Defense Matrix", "TRAINING PROTOCOLS", listOf("ruin_guardian"), "Heavy armor barrier penetration and stability shattering.", 0xFF00E5FFL),

        SimulationProgramDefinition("Apex I: The Iron Warden", "APEX BOSS ARCHIVES", listOf("the_iron_warden"), "World 1 heavy enforcer benchmark. Ground slams & seismic pulse.", 0xFFFFB703L),
        SimulationProgramDefinition("Apex II: The Source Beast", "APEX BOSS ARCHIVES", listOf("the_beast"), "World 2 apex predator warped by Sector 9 Source leaks. Hunts by acoustic resonance; high vitality and frenzy lunges.", 0xFFFFB703L),
        SimulationProgramDefinition("Apex III: Dominion Administrator", "APEX BOSS ARCHIVES", listOf("administrator_boss"), "World 3 corporate mastermind with defensive subroutines.", 0xFFFFB703L),
        SimulationProgramDefinition("Apex IV: Titan Walker Siegemaster", "APEX BOSS ARCHIVES", listOf("titan_walker_boss"), "World 4 foundry dreadnought with explosive artillery.", 0xFFFFB703L),
        SimulationProgramDefinition("Apex V: Compliance Avatar", "APEX BOSS ARCHIVES", listOf("compliance_avatar"), "World 5 digital construct of executive control.", 0xFFFFB703L),
        SimulationProgramDefinition("Apex VI: Ascended Vale", "APEX BOSS ARCHIVES", listOf("ascended_vale"), "World 6 pre-singularity manifestation with psionic power.", 0xFFFFB703L),

        SimulationProgramDefinition("Crucible I: Foundry Smelter Hazard", "THE RESONANCE CRUCIBLE", listOf("magma_drone", "slag_golem", "welder_bot"), "Thermal combat against high-heat automated factory defenders.", 0xFFFF5252L),
        SimulationProgramDefinition("Crucible II: Corporate Strike Team", "THE RESONANCE CRUCIBLE", listOf("riot_guard", "corporate_assassin", "heavy_mech"), "Coordinated suppression assault. Prioritize high-threat targets.", 0xFFFF5252L),
        SimulationProgramDefinition("Crucible III: Void Security Overdrive", "THE RESONANCE CRUCIBLE", listOf("elite_guard", "void_turret", "hk_droid"), "Dominion supreme hunter-killer droid with 900 HP chassis.", 0xFFFF5252L),
        SimulationProgramDefinition("Crucible IV: Twin Titans of Steel", "THE RESONANCE CRUCIBLE", listOf("the_iron_warden", "titan_walker_boss"), "Simultaneous dual-boss encounter testing ultimate defensive survival.", 0xFFFF5252L),
        SimulationProgramDefinition("Crucible Omega: The Ascended God", "THE RESONANCE CRUCIBLE", listOf("ascended_god"), "The supreme combat challenge. Cosmic singularity and paired anchors testing build perfection.", 0xFFFF1744L)
    )


    val films = listOf(
        Triple("vhs_tape_01", "gf_01_unpayable_debt", "Film 01: Unpayable Debt"),
        Triple("vhs_tape_02", "gf_02_memories_of_another_life", "Film 02: Memories of Another Life"),
        Triple("vhs_tape_03", "gf_03_showdown_in_the_rain", "Film 03: Showdown in the Rain"),
        Triple("vhs_tape_04", "gf_04_the_road_at_night", "Film 04: The Road at Night"),
        Triple("vhs_tape_05", "gf_05_the_black_city", "Film 05: The Black City"),
        Triple("vhs_tape_06", "gf_06_refuge", "Film 06: Refuge"),
        Triple("vhs_tape_07", "gf_07_reclamation", "Film 07: Reclamation"),
        Triple("vhs_tape_08", "gf_08_the_end_of_the_beginning", "Film 08: The End of the Beginning"),
        Triple("vhs_tape_09", "gf_09_reconciliation", "Film 09: Reconciliation"),
        Triple("vhs_tape_10", "gf_10_shackles", "Film 10: Shackles")
    )

    data class GreatFrontierFilmPresentation(
        val tapeId: String,
        val cueId: String,
        val channelNumber: Int,
        val title: String,
        val subtitle: String,
        val visualTheme: String,
        val accentHex: Long,
        val secondaryHex: Long
    )

    val filmPresentations: Map<String, GreatFrontierFilmPresentation> = listOf(
        GreatFrontierFilmPresentation(
            tapeId = "vhs_tape_01",
            cueId = "gf_01_unpayable_debt",
            channelNumber = 1,
            title = "UNPAYABLE DEBT",
            subtitle = "FEATURE 01 // FRONTIER ARCHIVE",
            visualTheme = "desert_dust",
            accentHex = 0xFFFFB347L,
            secondaryHex = 0xFF7A3A1EL
        ),
        GreatFrontierFilmPresentation(
            tapeId = "vhs_tape_02",
            cueId = "gf_02_memories_of_another_life",
            channelNumber = 2,
            title = "MEMORIES OF ANOTHER LIFE",
            subtitle = "FEATURE 02 // FRONTIER ARCHIVE",
            visualTheme = "starlight_haze",
            accentHex = 0xFF7FE6FFL,
            secondaryHex = 0xFF284B63L
        ),
        GreatFrontierFilmPresentation(
            tapeId = "vhs_tape_03",
            cueId = "gf_03_showdown_in_the_rain",
            channelNumber = 3,
            title = "SHOWDOWN IN THE RAIN",
            subtitle = "FEATURE 03 // FRONTIER ARCHIVE",
            visualTheme = "storm_rain",
            accentHex = 0xFF66B2FFL,
            secondaryHex = 0xFF1B2A4AL
        ),
        GreatFrontierFilmPresentation(
            tapeId = "vhs_tape_04",
            cueId = "gf_04_the_road_at_night",
            channelNumber = 4,
            title = "THE ROAD AT NIGHT",
            subtitle = "FEATURE 04 // FRONTIER ARCHIVE",
            visualTheme = "night_highway",
            accentHex = 0xFFFF6B9DL,
            secondaryHex = 0xFF3A1C5AL
        ),
        GreatFrontierFilmPresentation(
            tapeId = "vhs_tape_05",
            cueId = "gf_05_the_black_city",
            channelNumber = 5,
            title = "THE BLACK CITY",
            subtitle = "FEATURE 05 // FRONTIER ARCHIVE",
            visualTheme = "noir_skyline",
            accentHex = 0xFF5CE1E6L,
            secondaryHex = 0xFF16202CL
        ),
        GreatFrontierFilmPresentation(
            tapeId = "vhs_tape_06",
            cueId = "gf_06_refuge",
            channelNumber = 6,
            title = "REFUGE",
            subtitle = "FEATURE 06 // FRONTIER ARCHIVE",
            visualTheme = "lantern_twilight",
            accentHex = 0xFFFFCA64L,
            secondaryHex = 0xFF3D2B1FL
        ),
        GreatFrontierFilmPresentation(
            tapeId = "vhs_tape_07",
            cueId = "gf_07_reclamation",
            channelNumber = 7,
            title = "RECLAMATION",
            subtitle = "FEATURE 07 // FRONTIER ARCHIVE",
            visualTheme = "forge_sparks",
            accentHex = 0xFFFF6A3DL,
            secondaryHex = 0xFF4A1914L
        ),
        GreatFrontierFilmPresentation(
            tapeId = "vhs_tape_08",
            cueId = "gf_08_the_end_of_the_beginning",
            channelNumber = 8,
            title = "THE END OF THE BEGINNING",
            subtitle = "FEATURE 08 // FRONTIER ARCHIVE",
            visualTheme = "orbital_dawn",
            accentHex = 0xFF70D6FFL,
            secondaryHex = 0xFF2B1B4DL
        ),
        GreatFrontierFilmPresentation(
            tapeId = "vhs_tape_09",
            cueId = "gf_09_reconciliation",
            channelNumber = 9,
            title = "RECONCILIATION",
            subtitle = "FEATURE 09 // FRONTIER ARCHIVE",
            visualTheme = "tide_reflections",
            accentHex = 0xFF80F2D8L,
            secondaryHex = 0xFF1A3A3AL
        ),
        GreatFrontierFilmPresentation(
            tapeId = "vhs_tape_10",
            cueId = "gf_10_shackles",
            channelNumber = 10,
            title = "SHACKLES",
            subtitle = "FEATURE 10 // FINAL ARCHIVE REEL",
            visualTheme = "cosmic_horizon",
            accentHex = 0xFFD9A6FFL,
            secondaryHex = 0xFF221338L
        )
    ).associateBy { it.tapeId }
}
