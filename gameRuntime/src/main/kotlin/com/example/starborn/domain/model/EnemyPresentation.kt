package com.example.starborn.domain.model

/** Keep canonical combat IDs and stats while distinguishing drill equipment. */
fun Enemy.forEncounterRoom(roomId: String?, hasGuestJed: Boolean = false): Enemy =
    if (id == "faulted_loader" && roomId == "workshop_yard" && hasGuestJed) {
        copy(
            hp = 155,
            vitality = 2,
            strength = 10,
            speed = 11,
            stability = 120
        )
    } else if (id == "siren_skimmer" && roomId == "medbay_vents") {
        copy(
            hp = 26,
            stability = 22,
            speed = 11
        )
    } else if (id == "acoustic_bulwark" && roomId == "admin_security") {
        copy(
            name = "Lockdown Bulwark",
            flavor = "A Compliance riot frame locks down the Deep Mine lift clamp behind a powered shield.",
            description = "Lockdown riot frame guarding the Deep Mine clamp. Shatter its Guard with Hydraulic Kick to open it for Zeke."
        )
    } else if (id == "acoustic_bulwark" && roomId == "workshop_dock") {
        copy(
            name = "Shield Trainer",
            flavor = "A Dominion drill frame braces behind a powered riot shield. It records each completed certification run.",
            description = "Certification drill frame with an active barrier. Use Hydraulic Kick to break its Guard before committing attacks."
        )
    } else if (roomId == "sector9_hall_acoustics_lab") {
        // One remixed opportunity keeps the old plant encounter's XP/credit/drop budget.
        when (id) {
            "sentinel_orb" -> copy(xpReward = 55, creditReward = 15, drops = emptyList())
            "spore_spitter" -> copy(xpReward = 0, creditReward = 0)
            else -> this
        }
    } else if (roomId == "spire_exec_lounge_scale_05" && id == "riot_guard") {
        // The guard joins the existing drone encounter without increasing its payout.
        copy(xpReward = 0, creditReward = 0, drops = emptyList())
    } else this

/** Duo Nova + Zeke tuning across World 1 without changing earlier solo routes or Med-Bay. */
fun Enemy.forLaunchCrew(roomId: String?, hasZeke: Boolean): Enemy {
    if (!hasZeke || roomId == null) return this
    return when (roomId to id) {
        "admin_security" to "acoustic_bulwark" -> copy(hp = 175, stability = 58, strength = 12, speed = 11)
        "launch_checkpoint" to "dominion_dampener" -> copy(hp = 170, stability = 48, strength = 13, speed = 11)
        "launch_bay" to "the_iron_warden" -> copy(
            hp = 625,
            stability = 150,
            strength = 24,
            speed = 16,
            authored = authored?.let { pattern ->
                pattern.copy(
                    cycle = listOf("iron_warden_riot_shield", "triple_burst", "iron_warden_gas_grenade", "warden_recovery"),
                    phase = pattern.phase?.copy(cycle = listOf("triple_burst", "iron_warden_gas_grenade", "warden_recovery"))
                )
            }
        )
        else -> {
            val isWorld1DuoZone = roomId.startsWith("server_") ||
                roomId.startsWith("mine_") ||
                roomId.startsWith("echo_") ||
                roomId.startsWith("launch_")
            if (!isWorld1DuoZone) this else when (id) {
                "resonance_buoy" -> copy(hp = 72, stability = 30, strength = 9, focus = 11, speed = 13)
                "echo_borer" -> copy(
                    hp = 115,
                    stability = 48,
                    strength = 12,
                    speed = 11,
                    authored = AuthoredEnemyPattern(
                        cycle = listOf("burrow", "gnaw", "gnaw"),
                        duplicateCycleOffset = 1
                    )
                )
                "siren_skimmer" -> copy(hp = 60, stability = 30, focus = 6, speed = 13)
                "acoustic_bulwark" -> copy(hp = 160, stability = 54, strength = 13, speed = 11)
                "dominion_dampener" -> copy(hp = 145, stability = 46, strength = 13, speed = 10)
                "pressure_hauler" -> copy(
                    hp = 440,
                    stability = 180,
                    strength = 18,
                    speed = 13,
                    statusResistance = 35,
                    authored = AuthoredEnemyPattern(
                        cycle = listOf("slide_slam", "hydraulic_overheat", "slide_slam")
                    )
                )
                else -> this
            }
        }
    }
}
