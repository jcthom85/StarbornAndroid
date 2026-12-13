package com.example.starborn.domain.combat

import com.example.starborn.domain.leveling.CrewBuildPrototype as Crew
import kotlin.math.roundToInt

/**
 * Exploration-earned tactical payoffs ("knowledge beats force") for major campaign bosses
 * in Worlds 2–5. Each advantage rewards optional world discoveries without gating victory.
 */
object ExplorationBossIntel {

    data class Result(
        val state: CombatState,
        val bannerPrimary: String,
        val bannerSecondary: String,
        val accentKey: String
    )

    private val TITAN_SUBSYSTEM_PREFIXES = setOf(
        "titan_shield_projector",
        "titan_anchor_cannon",
        "titan_missile_battery",
        "titan_cutting_arm"
    )

    fun apply(state: CombatState, completedMilestones: Set<String>): Result? {
        val enemies = state.combatants.values.filter { it.combatant.side == CombatSide.ENEMY && it.isAlive }
        if (enemies.isEmpty()) return null
        val players = state.combatants.values.filter { it.combatant.side == CombatSide.PLAYER && it.isAlive }
        if (players.isEmpty()) return null

        // World 2: The Source Beast — Hunter's Blind casings or Sanctuary Bridge record
        val beast = enemies.firstOrNull { it.combatant.id.startsWith("the_beast") }
        if (beast != null && ("ms_w2_beast_tell_studied" in completedMilestones || "ms_w2_bridge_record_decoded" in completedMilestones)) {
            val scout = players.firstOrNull { it.combatant.id == "orion" }
                ?: players.firstOrNull { it.combatant.id != "nova" }
                ?: players.first()
            val trimmedStab = (beast.stability * 0.80).roundToInt().coerceAtLeast(1)
            val updatedBeast = beast.copy(
                stability = trimmedStab,
                statusEffects = putStatus(beast.statusEffects, Crew.OPENING_STATUS, 2, scout.combatant.id)
            )
            val detail = "Sector 9 intel holds — ${scout.combatant.name} opens The Source Beast for an ally follow-up!"
            val next = state.copy(
                combatants = state.combatants + (beast.combatant.id to updatedBeast),
                log = state.log + CombatLogEntry.PassiveTriggered(
                    turn = state.round,
                    actorId = scout.combatant.id,
                    label = "Field Intel",
                    detail = detail
                )
            )
            return Result(
                state = next,
                bannerPrimary = "SCOUTED: PREDATOR TELL",
                bannerSecondary = "Sector 9 intel holds — Source Beast starts with an Opening & -20% Stability.",
                accentKey = "ORION"
            )
        }

        // World 3: Administrator — Drone Test Alcove targeting telemetry
        val admin = enemies.firstOrNull { it.combatant.id.startsWith("administrator_boss") }
        if (admin != null && (
                "ms_w3_prototype_bias_scanned" in completedMilestones ||
                    "ms_w3_prototype_trial_complete" in completedMilestones ||
                    "ms_w3_prototype_tested" in completedMilestones
                )
        ) {
            val lead = players.firstOrNull { it.combatant.id == "gh0st" } ?: players.first()
            val trimmedStab = (admin.stability * 0.75).roundToInt().coerceAtLeast(1)
            val updatedAdmin = admin.copy(
                stability = trimmedStab,
                statusEffects = putStatus(admin.statusEffects, "weak", 2, lead.combatant.id)
            )
            val updatedCombatants = buildMap {
                putAll(state.combatants)
                put(admin.combatant.id, updatedAdmin)
                players.forEach { ally ->
                    put(ally.combatant.id, ally.copy(momentum = (ally.momentum + 1).coerceAtMost(3)))
                }
            }
            val detail = "Drone Test Alcove telemetry applied — Administrator starts Exposed & crew gains +1 Momentum!"
            val next = state.copy(
                combatants = updatedCombatants,
                log = state.log + CombatLogEntry.PassiveTriggered(
                    turn = state.round,
                    actorId = lead.combatant.id,
                    label = "Field Intel",
                    detail = detail
                )
            )
            return Result(
                state = next,
                bannerPrimary = "INTEL: DRONE GEOMETRY",
                bannerSecondary = "Test Alcove telemetry applied — Administrator Exposed & crew +1 Momentum.",
                accentKey = "GHOST"
            )
        }

        // World 4: Titan Walker — Forge Control Alcove thermal hazard cadence
        val hasTitan = enemies.any { it.combatant.id.startsWith("titan_walker_boss") }
        if (hasTitan && ("ms_w4_hazards_mapped" in completedMilestones || "ms_w4_overclocked_complete" in completedMilestones)) {
            val lead = players.firstOrNull { it.combatant.id == "zeke" } ?: players.first()
            val updatedCombatants = state.combatants.toMutableMap()
            enemies.forEach { enemy ->
                val eid = enemy.combatant.id
                val isPart = TITAN_SUBSYSTEM_PREFIXES.any { eid.startsWith(it) }
                if (isPart) {
                    val trimmedStab = (enemy.stability * 0.75).roundToInt().coerceAtLeast(1)
                    val statuses = if (eid.startsWith("titan_shield_projector")) {
                        putStatus(enemy.statusEffects, "short", 2, lead.combatant.id)
                    } else {
                        enemy.statusEffects
                    }
                    updatedCombatants[eid] = enemy.copy(stability = trimmedStab, statusEffects = statuses)
                }
            }
            val detail = "Forge hazard cadence applied — Shield Projector shorted & Titan subsystems destabilized!"
            val next = state.copy(
                combatants = updatedCombatants,
                log = state.log + CombatLogEntry.PassiveTriggered(
                    turn = state.round,
                    actorId = lead.combatant.id,
                    label = "Field Intel",
                    detail = detail
                )
            )
            return Result(
                state = next,
                bannerPrimary = "INTEL: THERMAL CADENCE",
                bannerSecondary = "Forge hazard map applied — Shield Projector shorted & parts -25% Stability.",
                accentKey = "ZEKE"
            )
        }

        // World 5: Compliance Avatar + Directive Conductor — Purged Backup Rack defensive routine
        val avatar = enemies.firstOrNull { it.combatant.id.startsWith("compliance_avatar") }
        if (avatar != null && (
                "ms_w5_backup_recovered" in completedMilestones ||
                    "ms_w5_data_shield_unlocked" in completedMilestones ||
                    "ms_w5_guardian_covenant" in completedMilestones
                )
        ) {
            val lead = players.firstOrNull { it.combatant.id == "nova" } ?: players.first()
            val jamTarget = enemies.firstOrNull { it.combatant.id.startsWith("directive_conductor") } ?: avatar
            val trimmedStab = (jamTarget.stability * 0.75).roundToInt().coerceAtLeast(1)
            val updatedTarget = jamTarget.copy(
                stability = trimmedStab,
                statusEffects = putStatus(jamTarget.statusEffects, "jammed", 2, lead.combatant.id)
            )
            val updatedCombatants = buildMap {
                putAll(state.combatants)
                put(jamTarget.combatant.id, updatedTarget)
                players.forEach { ally ->
                    put(
                        ally.combatant.id,
                        ally.copy(statusEffects = putStatus(ally.statusEffects, "shield", 1, lead.combatant.id))
                    )
                }
            }
            val detail = "Purged Backup checksum active — ${jamTarget.combatant.name} starts Jammed & crew starts Shielded!"
            val next = state.copy(
                combatants = updatedCombatants,
                log = state.log + CombatLogEntry.PassiveTriggered(
                    turn = state.round,
                    actorId = lead.combatant.id,
                    label = "Field Intel",
                    detail = detail
                )
            )
            return Result(
                state = next,
                bannerPrimary = "INTEL: PURGED CHECKSUM",
                bannerSecondary = "Recovered backup active — ${jamTarget.combatant.name} jammed & crew Shielded.",
                accentKey = "SOURCE"
            )
        }

        return null
    }

    private fun putStatus(
        existing: List<StatusEffect>,
        statusId: String,
        turns: Int,
        sourceId: String
    ): List<StatusEffect> {
        val current = existing.firstOrNull { it.id == statusId }
        val next = StatusEffect(
            id = statusId,
            remainingTurns = maxOf(current?.remainingTurns ?: 0, turns),
            stacks = current?.stacks ?: 1,
            sourceId = sourceId,
            potency = current?.potency
        )
        return existing.filterNot { it.id == statusId } + next
    }
}
