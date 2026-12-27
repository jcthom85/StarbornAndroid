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
    val claimedTiers: Set<String>,
    val playCount: Int = 0
)

data class AstraArcadeTierSpec(
    val tierId: String,
    val label: String,
    val threshold: Int,
    val rewardSummary: String
)

data class AstraArcadeCabinetPresentation(
    val id: String,
    val bayNumber: Int,
    val title: String,
    val subtitle: String,
    val genre: String,
    val worldHint: String,
    val requiredPartName: String,
    val accentHex: Long,
    val marqueeHex: Long,
    val synopsis: String,
    val gameplayRules: List<String>,
    val desktopControlsHint: String,
    val touchControlsHint: String,
    val tiers: List<AstraArcadeTierSpec>
)

object AstraCatalog {
    val arcades = listOf(
        AstraArcadeDefinition("deep_mine_asteroid_drill", "Deep Mine Asteroid Drill", "World 1 · Mining Colony"),
        AstraArcadeDefinition("canopy_hopper", "Canopy Hopper", "World 2 · Sector 9 Canopy"),
        AstraArcadeDefinition("spire_infiltrator", "Spire Infiltrator", "World 3 · Executive Spire"),
        AstraArcadeDefinition("slag_catcher", "Slag Catcher", "World 4 · Foundry Smelter"),
        AstraArcadeDefinition("orbital_defense", "Orbital Defense 2000", "World 5 · Zenith Ring"),
        AstraArcadeDefinition("harmonic_pulse", "Harmonic Pulse", "World 6 · The Source"))

    val arcadePresentations: Map<String, AstraArcadeCabinetPresentation> = listOf(
        AstraArcadeCabinetPresentation(
            id = "deep_mine_asteroid_drill",
            bayNumber = 1,
            title = "Deep Mine Asteroid Drill",
            subtitle = "Sub-Surface Probe Lander & Core Extractor",
            genre = "THRUST LANDER",
            worldHint = "World 1 · Mining Colony",
            requiredPartName = "Hyperion Logic Board",
            accentHex = 0xFFFFB830L,
            marqueeHex = 0xFF281A05L,
            synopsis = "Feather thrusters against cavern gravity to set the mining probe softly onto mineral pads and high-risk fissure veins, then hold the drill laser to extract the core before fuel runs dry.",
            gameplayRules = listOf(
                "Touch down gently (vertical speed under 18 m/s) inside the lit mineral pad to avoid hull shock and raise your clean-landing multiplier.",
                "Hold DRILL once landed to extract the vein; narrow amber fissure pads pay bonus points and +1× multiplier.",
                "Watch overhead laser beacons for falling cavern slag and collect cyan fuel pods mid-flight."
            ),
            desktopControlsHint = "A / D or ← / → Thrust · W / ↑ / Space Boost · S / ↓ / E Hold Drill",
            touchControlsHint = "Hold LEFT / RIGHT to steer · BOOST to brake descent · Hold DRILL on pad",
            tiers = listOf(
                AstraArcadeTierSpec("BRONZE", "Bronze", 5_000, "500 Cr · +2 Tokens · Salvage"),
                AstraArcadeTierSpec("SILVER", "Silver", 15_000, "Miner Gyro Mod · +5 Tokens"),
                AstraArcadeTierSpec("GOLD", "Gold", 30_000, "Drill Bit Mod · +10 Tokens")
            )
        ),
        AstraArcadeCabinetPresentation(
            id = "canopy_hopper",
            bayNumber = 2,
            title = "Canopy Hopper",
            subtitle = "Bioluminescent Swamp Crosser",
            genre = "TACTICAL HOPPER",
            worldHint = "World 2 · Sector 9 Canopy",
            requiredPartName = "Sector-9 Optic Board",
            accentHex = 0xFF42F5A1L,
            marqueeHex = 0xFF062115L,
            synopsis = "Leap across predator-prowled bog trails and fast-flowing bioluminescent currents. Ride drifting timber and lilypads into all five upper canopy nests before toxic marsh miasma rises.",
            gameplayRules = listOf(
                "Cross three lower predator trails, rest on the mossy median bank, then ride drifting river logs and lilypads across the upper currents.",
                "Avoid volt-eels when their spines charge amber and arc cyan electricity.",
                "Land squarely inside all 5 canopy nest bowls — thorny brambles between nests are lethal, and lingering lets poison fog rise."
            ),
            desktopControlsHint = "WASD or Arrow Keys (or Space) to hop one tile",
            touchControlsHint = "Tap directional D-Pad or HOP to leap across lanes",
            tiers = listOf(
                AstraArcadeTierSpec("BRONZE", "Bronze", 4_000, "500 Cr · +2 Tokens · Foraged Provisions"),
                AstraArcadeTierSpec("SILVER", "Silver", 12_000, "Tideglass Delight ×2 · +5 Tokens"),
                AstraArcadeTierSpec("GOLD", "Gold", 25_000, "Bioluminescent Lure · +10 Tokens")
            )
        ),
        AstraArcadeCabinetPresentation(
            id = "spire_infiltrator",
            bayNumber = 3,
            title = "Spire Infiltrator",
            subtitle = "Mainframe Maze Packet Runner",
            genre = "CYBER MAZE",
            worldHint = "World 3 · Executive Spire",
            requiredPartName = "Hyperion Mainframe Chip",
            accentHex = 0xFF6BE4FFL,
            marqueeHex = 0xFF150A2CL,
            synopsis = "Pilot an intrusion packet through corporate mainframe corridors, sweeping every data node while outmaneuvering four hunter sentinels or flipping the grid with Overclock cores.",
            gameplayRules = listOf(
                "Sweep all data nodes across the circuit grid to breach deeper Spire floors; use the mid-grid side tunnels to wrap across the board.",
                "Grab corner Overclock cores to turn hunter sentinels vulnerable and dereference them in escalating score chains.",
                "Hold BOOST for emergency speed bursts when cornered — boost charge regenerates while cruising."
            ),
            desktopControlsHint = "WASD or Arrow Keys to queue turns · Hold Space to Boost",
            touchControlsHint = "Tap or hold D-Pad to queue turns · Hold BOOST for speed burst",
            tiers = listOf(
                AstraArcadeTierSpec("BRONZE", "Bronze", 6_000, "750 Cr · +2 Tokens · Tech Components"),
                AstraArcadeTierSpec("SILVER", "Silver", 18_000, "Phase Rounds · +5 Tokens"),
                AstraArcadeTierSpec("GOLD", "Gold", 35_000, "Cyber Visor · +10 Tokens")
            )
        ),
        AstraArcadeCabinetPresentation(
            id = "slag_catcher",
            bayNumber = 4,
            title = "Slag Catcher",
            subtitle = "Foundry Crucible Overdrive",
            genre = "FOUNDRY CATCHER",
            worldHint = "World 4 · Foundry Smelter",
            requiredPartName = "Thermite Logic Gate",
            accentHex = 0xFFFF7A3DL,
            marqueeHex = 0xFF290F05L,
            synopsis = "Slide the armored smelter crucible along foundry rails to capture falling molten slag, refined titanium ingots, and cooling prismatic cores while dodging volatile charges.",
            gameplayRules = listOf(
                "Catch golden slag droplets, high-value titanium ingots, and cooling cyan prismatic cores to build your streak multiplier.",
                "Dodge pulsing crimson volatile bombs — direct hits or missed ingots crack a crucible bucket, and missed droplets spike furnace heat.",
                "Trigger VENT STEAM before furnace heat hits 100% boil-over to purge heat into bonus points."
            ),
            desktopControlsHint = "A / D, ← / →, or Mouse Drag to slide crucible · Space to Vent Steam",
            touchControlsHint = "Drag directly on the foundry floor or hold ◄ / ► · Tap VENT STEAM",
            tiers = listOf(
                AstraArcadeTierSpec("BRONZE", "Bronze", 5_000, "850 Cr · +2 Tokens · Pure Iron & Scrap"),
                AstraArcadeTierSpec("SILVER", "Silver", 15_000, "Foundry Crucible Lining · +5 Tokens"),
                AstraArcadeTierSpec("GOLD", "Gold", 30_000, "Thermal Solder Gun · +10 Tokens")
            )
        ),
        AstraArcadeCabinetPresentation(
            id = "orbital_defense",
            bayNumber = 5,
            title = "Orbital Defense 2000",
            subtitle = "Zenith Ring Starfighter Interceptor",
            genre = "SPACE SHMUP",
            worldHint = "World 5 · Zenith Ring",
            requiredPartName = "Zenith Telemetry Array",
            accentHex = 0xFF5CEBFFL,
            marqueeHex = 0xFF061B29L,
            synopsis = "Scramble an orbital interceptor across the Zenith defensive perimeter to repel diving Dominion formations, snipe high-altitude telemetry ships, and survive Dreadnought plasma salvos.",
            gameplayRules = listOf(
                "Strafe and fire twin pulse lasers; landing both bolts dead-center deals double hull damage to armored Flagships and Dreadnoughts.",
                "Intercept sweeping gold Mystery Motherships for major point jackpots and streak momentum.",
                "Trigger EMP NOVA to vaporize all incoming enemy plasma fire and stun diving raiders during Sector 3+ Dreadnought barrages."
            ),
            desktopControlsHint = "A / D, ← / →, or Mouse Drag · Space to Fire · E / Shift for EMP Nova",
            touchControlsHint = "Drag on starfield or hold ◄ / ► · Hold FIRE · Tap EMP NOVA",
            tiers = listOf(
                AstraArcadeTierSpec("BRONZE", "Bronze", 7_500, "1,000 Cr · +2 Tokens · Hull Alloys"),
                AstraArcadeTierSpec("SILVER", "Silver", 20_000, "Plasma Lens Mod · +5 Tokens"),
                AstraArcadeTierSpec("GOLD", "Gold", 40_000, "Orbital Deflector Matrix · +10 Tokens")
            )
        ),
        AstraArcadeCabinetPresentation(
            id = "harmonic_pulse",
            bayNumber = 6,
            title = "Harmonic Pulse",
            subtitle = "Prismatic Source Resonance Highway",
            genre = "RHYTHM CADENCE",
            worldHint = "World 6 · The Source",
            requiredPartName = "Prismatic Tuning Fork",
            accentHex = 0xFFD694FFL,
            marqueeHex = 0xFF190A30L,
            synopsis = "Synchronize four chromatic resonance channels with the Source harmonic cadence. Strike descending pulse gems and paired chord bars on the beat to ignite 2× Overdrive.",
            gameplayRules = listOf(
                "Strike each chromatic lane as descending pulse gems cross the receptor ring for PERFECT, GREAT, or OK resonance.",
                "Connected chord bars require tapping both linked lanes on the same beat.",
                "Filling Harmony to 100% automatically ignites 6 seconds of 2× Prismatic Overdrive; letting Harmony collapse to 0% severs the link."
            ),
            desktopControlsHint = "1–4, D / F / J / K, or ← / ↓ / ↑ / → to strike lanes 1–4",
            touchControlsHint = "Tap the 4 chromatic strike pads (CH 1 – CH 4) on the beat",
            tiers = listOf(
                AstraArcadeTierSpec("BRONZE", "Bronze", 10_000, "1,500 Cr · +2 Tokens · Astral Thread"),
                AstraArcadeTierSpec("SILVER", "Silver", 25_000, "Harmonic Resonator Tome · +5 Tokens"),
                AstraArcadeTierSpec("GOLD", "Gold", 50_000, "Source Cadence Crown · +10 Tokens")
            )
        )
    ).associateBy { it.id }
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

    const val TAPE_ARCHIVE_ROOM_STATE_KEY = "astra_tape_archive"
    const val GREAT_FRONTIER_COMPLETE_MILESTONE = "ms_great_frontier_complete"

    fun tapeScreenedFlag(tapeId: String): String = "screened:${tapeId.trim().lowercase()}"

    fun formatDurationMmSs(durationMs: Long): String {
        val totalSeconds = ((durationMs.coerceAtLeast(0L) + 500L) / 1_000L).toInt()
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    }

    data class GreatFrontierFilmPresentation(
        val tapeId: String,
        val cueId: String,
        val channelNumber: Int,
        val title: String,
        val displayTitle: String,
        val subtitle: String,
        val cassetteAssetPath: String,
        val durationMs: Long,
        val milestoneId: String,
        val settingLine: String,
        val provenanceNote: String,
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
            displayTitle = "Unpayable Debt",
            subtitle = "FEATURE 01 // FRONTIER ARCHIVE",
            cassetteAssetPath = "images/items/vhs_tape_01.webp",
            durationMs = 288_800L,
            milestoneId = "ms_tape_01_found",
            settingLine = "Burnt-amber dusk settles into an Appalachian hollow beneath humming ridge transmission lines.",
            provenanceNote = "Recovered from the smuggler lockbox hidden in the colony mining pit.",
            visualTheme = "hollow_signal",
            accentHex = 0xFFFFB347L,
            secondaryHex = 0xFF5C2C18L
        ),
        GreatFrontierFilmPresentation(
            tapeId = "vhs_tape_02",
            cueId = "gf_02_memories_of_another_life",
            channelNumber = 2,
            title = "MEMORIES OF ANOTHER LIFE",
            displayTitle = "Memories of Another Life",
            subtitle = "FEATURE 02 // FRONTIER ARCHIVE",
            cassetteAssetPath = "images/items/vhs_tape_02.webp",
            durationMs = 338_400L,
            milestoneId = "ms_tape_02_found",
            settingLine = "Blue Ridge valley mist and rising fireflies fracture into faint holographic echoes over an old hillcrest.",
            provenanceNote = "Recovered from the discarded document locker in Zeke’s Booth.",
            visualTheme = "blue_ridge_fireflies",
            accentHex = 0xFF7FE6FFL,
            secondaryHex = 0xFF23445AL
        ),
        GreatFrontierFilmPresentation(
            tapeId = "vhs_tape_03",
            cueId = "gf_03_showdown_in_the_rain",
            channelNumber = 3,
            title = "SHOWDOWN IN THE RAIN",
            displayTitle = "Showdown in the Rain",
            subtitle = "FEATURE 03 // FRONTIER ARCHIVE",
            cassetteAssetPath = "images/items/vhs_tape_03.webp",
            durationMs = 310_700L,
            milestoneId = "ms_tape_03_found",
            settingLine = "Cold mountain rain lashes a Virginia crossroads caught between sodium streetlamps and a high-beam glare.",
            provenanceNote = "Recovered from a waterproof cargo case in the coastal crash shallows.",
            visualTheme = "crossroads_rain",
            accentHex = 0xFF66B2FFL,
            secondaryHex = 0xFF192844L
        ),
        GreatFrontierFilmPresentation(
            tapeId = "vhs_tape_04",
            cueId = "gf_04_the_road_at_night",
            channelNumber = 4,
            title = "THE ROAD AT NIGHT",
            displayTitle = "The Road at Night",
            subtitle = "FEATURE 04 // FRONTIER ARCHIVE",
            cassetteAssetPath = "images/items/vhs_tape_04.webp",
            durationMs = 252_300L,
            milestoneId = "ms_tape_04_found",
            settingLine = "Headlights carve a winding two-lane Blue Ridge blacktop past dark pines, steel guardrails, and anomalous skyglow.",
            provenanceNote = "Recovered from the high sanctuary ridge overlook cache.",
            visualTheme = "mountain_highway",
            accentHex = 0xFFFF7A9EL,
            secondaryHex = 0xFF2A1B4EL
        ),
        GreatFrontierFilmPresentation(
            tapeId = "vhs_tape_05",
            cueId = "gf_05_the_black_city",
            channelNumber = 5,
            title = "THE BLACK CITY",
            displayTitle = "The Black City",
            subtitle = "FEATURE 05 // FRONTIER ARCHIVE",
            cassetteAssetPath = "images/items/vhs_tape_05.webp",
            durationMs = 170_700L,
            milestoneId = "ms_tape_05_found",
            settingLine = "Dark sci-fi monoliths and transit spans tower out of misty foothills under sweeping searchlights.",
            provenanceNote = "Recovered from a locked stash in the neon night market.",
            visualTheme = "noir_skyline",
            accentHex = 0xFF5CE1E6L,
            secondaryHex = 0xFF16202CL
        ),
        GreatFrontierFilmPresentation(
            tapeId = "vhs_tape_06",
            cueId = "gf_06_refuge",
            displayTitle = "Refuge",
            channelNumber = 6,
            title = "REFUGE",
            subtitle = "FEATURE 06 // FRONTIER ARCHIVE",
            cassetteAssetPath = "images/items/vhs_tape_06.webp",
            durationMs = 360_100L,
            milestoneId = "ms_tape_06_found",
            settingLine = "A lone cabin window burns warm gold deep inside a pine-shadowed mountain hollow as night falls.",
            provenanceNote = "Recovered from the quiet skypark pavilion.",
            visualTheme = "pine_hollow_cabin",
            accentHex = 0xFFFFCA64L,
            secondaryHex = 0xFF35261CL
        ),
        GreatFrontierFilmPresentation(
            tapeId = "vhs_tape_07",
            cueId = "gf_07_reclamation",
            channelNumber = 7,
            title = "RECLAMATION",
            displayTitle = "Reclamation",
            subtitle = "FEATURE 07 // FRONTIER ARCHIVE",
            cassetteAssetPath = "images/items/vhs_tape_07.webp",
            durationMs = 217_900L,
            milestoneId = "ms_tape_07_found",
            settingLine = "Dormant valley trestles and resonance pylons roar awake, casting molten copper across the river gap.",
            provenanceNote = "Recovered from an industrial smelter scrap pile.",
            visualTheme = "valley_reactor",
            accentHex = 0xFFFF7242L,
            secondaryHex = 0xFF471A14L
        ),
        GreatFrontierFilmPresentation(
            tapeId = "vhs_tape_08",
            cueId = "gf_08_the_end_of_the_beginning",
            channelNumber = 8,
            title = "THE END OF THE BEGINNING",
            displayTitle = "The End of the Beginning",
            subtitle = "FEATURE 08 // FRONTIER ARCHIVE",
            cassetteAssetPath = "images/items/vhs_tape_08.webp",
            durationMs = 361_800L,
            milestoneId = "ms_tape_08_found",
            settingLine = "A blazing Blue Ridge sunset sinks into valley clouds as an ascending trail climbs toward the evening stars.",
            provenanceNote = "Recovered from the Titan Dock gantry stash.",
            visualTheme = "ridge_ascent",
            accentHex = 0xFFFF9A4DL,
            secondaryHex = 0xFF192458L
        ),
        GreatFrontierFilmPresentation(
            tapeId = "vhs_tape_09",
            cueId = "gf_09_reconciliation",
            channelNumber = 9,
            title = "RECONCILIATION",
            displayTitle = "Reconciliation",
            subtitle = "FEATURE 09 // FRONTIER ARCHIVE",
            cassetteAssetPath = "images/items/vhs_tape_09.webp",
            durationMs = 342_000L,
            milestoneId = "ms_tape_09_found",
            settingLine = "First light warms a quiet mountain river bend as two separated reflections drift together across the current.",
            provenanceNote = "Recovered beside the Solarium tide pool.",
            visualTheme = "river_bend_dawn",
            accentHex = 0xFF80F2D8L,
            secondaryHex = 0xFF1A3A3AL
        ),
        GreatFrontierFilmPresentation(
            tapeId = "vhs_tape_10",
            cueId = "gf_10_shackles",
            channelNumber = 10,
            title = "SHACKLES",
            displayTitle = "Shackles",
            subtitle = "FEATURE 10 // FINAL ARCHIVE REEL",
            cassetteAssetPath = "images/items/vhs_tape_10.webp",
            durationMs = 179_300L,
            milestoneId = "ms_tape_10_found",
            settingLine = "A containment grid hanging above the Blue Ridge fractures open, revealing an unbroken field of stars.",
            provenanceNote = "Recovered from the memory altar at the event horizon.",
            visualTheme = "shattered_sky_grid",
            accentHex = 0xFFD9A6FFL,
            secondaryHex = 0xFF221338L
        )
    ).associateBy { it.tapeId }
}

enum class GreatFrontierPlaybackMode(val shortLabel: String, val description: String) {
    SINGLE("SINGLE", "Auto-eject at reel end"),
    MARATHON("MARATHON", "Auto-screen next recovered reel"),
    LOOP("LOOP", "Repeat active reel")
}
