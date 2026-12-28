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

    const val INTEL_LOADER_SPLIT_RELAY = "w1_loader_split_relay"
    const val INTEL_WARDEN_VENT_TIMING = "w1_warden_vent_timing"
    const val CASINGS = "w2_brass_casings"
    const val INTEL_BEAST_PREDATOR_TELL = "w2_predator_tell"
    const val INTEL_ADMIN_DRONE_GEOMETRY = "w3_drone_geometry"
    const val INTEL_TITAN_THERMAL_CADENCE = "w4_thermal_cadence"
    const val INTEL_AVATAR_PURGED_CHECKSUM = "w5_purged_checksum"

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

        // World 1 Opening: Faulted Loader — Workshop Yard hanging diagnostic strip
        val loader = enemies.singleOrNull { it.combatant.id == "faulted_loader" }
        if (loader != null && "ms_w1_mq01_loader_inspected" in completedMilestones) {
            val lead = players.firstOrNull { it.combatant.id == "nova" } ?: players.first()
            val trimmedStab = (loader.stability * 0.75).roundToInt().coerceAtLeast(1)
            val updatedLoader = loader.copy(
                stability = trimmedStab,
                statusEffects = putStatus(loader.statusEffects, "exposed", 2, lead.combatant.id)
            )
            val updatedLead = lead.copy(momentum = (lead.momentum + 1).coerceAtMost(3))
            val detail = "Diagnostic strip read — Faulted Loader starts Exposed (-25% Stability) and ${lead.combatant.name} gains +1 Momentum!"
            val next = state.copy(
                combatants = state.combatants + mapOf(
                    loader.combatant.id to updatedLoader,
                    lead.combatant.id to updatedLead
                ),
                authored = state.authored.copy(activeBossIntel = state.authored.activeBossIntel + INTEL_LOADER_SPLIT_RELAY),
                log = state.log + CombatLogEntry.PassiveTriggered(
                    turn = state.round,
                    actorId = lead.combatant.id,
                    label = "Field Intel",
                    detail = detail
                )
            )
            return Result(
                state = next,
                bannerPrimary = "SCOUTED: SPLIT RELAY STRIP",
                bannerSecondary = "Faulted Loader starts Exposed (-25% Stability); Nova starts with +1 Momentum.",
                accentKey = "NOVA"
            )
        }

        // World 1: The Iron Warden — Boggs's server racks or Sealed Munitions Stash vent schematics
        val warden = enemies.firstOrNull { it.combatant.id.startsWith("the_iron_warden") }
        if (warden != null && "ms_w1_warden_vent_intel" in completedMilestones) {
            val lead = players.firstOrNull { it.combatant.id == "zeke" } ?: players.first()
            val trimmedStab = (warden.stability * 0.85).roundToInt().coerceAtLeast(1)
            val updatedWarden = warden.copy(
                stability = trimmedStab,
                statusEffects = putStatus(warden.statusEffects, Crew.OPENING_STATUS, 2, lead.combatant.id)
            )
            val detail = "Riot-frame intel holds — ${lead.combatant.name} opens The Iron Warden (-15% Stability)!"
            val next = state.copy(
                combatants = state.combatants + (warden.combatant.id to updatedWarden),
                authored = state.authored.copy(activeBossIntel = state.authored.activeBossIntel + INTEL_WARDEN_VENT_TIMING),
                log = state.log + CombatLogEntry.PassiveTriggered(
                    turn = state.round,
                    actorId = lead.combatant.id,
                    label = "Field Intel",
                    detail = detail
                )
            )
            return Result(
                state = next,
                bannerPrimary = "SCOUTED: RIOT-FRAME THERMAL VENTS",
                bannerSecondary = "Iron Warden starts Opened (-15% Stability) & vents Brittle + Opening when his barrier drops.",
                accentKey = "ZEKE"
            )
        }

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
                authored = state.authored.copy(activeBossIntel = state.authored.activeBossIntel + INTEL_BEAST_PREDATOR_TELL +
                    if ("ms_w2_beast_tell_studied" in completedMilestones) setOf(CASINGS) else emptySet()),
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
                bannerSecondary = if (CASINGS in next.authored.activeBossIntel)
                    "Orion has the brass ready. The first mark gives you time to break its stance."
                else "The record shows when to strike. Watch for Openings on lunges and Frenzy.",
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
            val detail = "Administrator gains ${CombatClarity.statusName("weak")} and loses 25% Stability. Crew +1 Momentum."
            val next = state.copy(
                combatants = updatedCombatants,
                authored = state.authored.copy(activeBossIntel = state.authored.activeBossIntel + INTEL_ADMIN_DRONE_GEOMETRY),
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
                bannerSecondary = "$detail Reinforcements & Emergency Mode also enter exposed.",
                accentKey = "GHOST"
            )
        }

        // World 4: Titan Walker — Forge Control Alcove thermal hazard cadence
        val hasTitan = enemies.any { it.combatant.id.startsWith("titan_walker_boss") }
        if (hasTitan && ("ms_w4_hazards_mapped" in completedMilestones || "ms_w4_overclocked_complete" in completedMilestones)) {
            val lead = players.firstOrNull { it.combatant.id == "zeke" } ?: players.first()
            val updatedCombatants = state.combatants.toMutableMap()
            val projectors = mutableSetOf<String>()
            enemies.forEach { enemy ->
                val eid = enemy.combatant.id
                val isPart = TITAN_SUBSYSTEM_PREFIXES.any { eid.startsWith(it) }
                if (isPart) {
                    val trimmedStab = (enemy.stability * 0.75).roundToInt().coerceAtLeast(1)
                    if (eid.startsWith("titan_shield_projector")) projectors.add(eid)
                    updatedCombatants[eid] = enemy.copy(stability = trimmedStab)
                }
            }
            val detail = "First Shield Pulse blocked. Titan parts lose 25% Stability."
            val next = state.copy(
                combatants = updatedCombatants,
                authored = state.authored.copy(
                    shortOnFirstUse = state.authored.shortOnFirstUse + projectors,
                    activeBossIntel = state.authored.activeBossIntel + INTEL_TITAN_THERMAL_CADENCE
                ),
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
                bannerSecondary = "$detail Breaking parts vents Brittle & Opening onto the chassis.",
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
                authored = state.authored.copy(activeBossIntel = state.authored.activeBossIntel + INTEL_AVATAR_PURGED_CHECKSUM),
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
                bannerSecondary = "Recovered backup active — ${jamTarget.combatant.name} jammed; interrupting links rebounds Shield & Opening.",
                accentKey = "SOURCE"
            )
        }

        return null
    }

    /**
     * Recurring mid-fight counterplay triggered on boss windups, reinforcements, subsystem breaks,
     * link interruptions, and phase transitions when exploration intel is active.
     */
    fun reconcile(
        state: CombatState,
        previous: CombatState?,
        enteredPhases: Set<String>,
        interruptedPreparations: List<EnemyPreparation>
    ): CombatState {
        if (state.outcome != null || state.authored.activeBossIntel.isEmpty()) return state
        val players = state.combatants.values.filter { it.combatant.side == CombatSide.PLAYER && it.isAlive }
        if (players.isEmpty()) return state

        var combatants = state.combatants
        var runtime = state.authored
        val logs = mutableListOf<CombatLogEntry>()

        // World 1: The Iron Warden — thermal vents backflush when Guard/Shield is stripped or Emergency Overclock triggers.
        if (INTEL_WARDEN_VENT_TIMING in runtime.activeBossIntel) {
            val warden = combatants.values.firstOrNull {
                it.combatant.side == CombatSide.ENEMY && it.isAlive && it.combatant.id.startsWith("the_iron_warden")
            }
            if (warden != null) {
                val wardenId = warden.combatant.id
                val lead = players.firstOrNull { it.combatant.id == "zeke" } ?: players.first()
                val prevWarden = previous?.combatants?.get(wardenId)
                val hadBarrier = prevWarden != null && prevWarden.statusEffects.any {
                    it.id.equals("guard", ignoreCase = true) || it.id.equals("shield", ignoreCase = true)
                }
                val hasBarrier = warden.statusEffects.any {
                    it.id.equals("guard", ignoreCase = true) || it.id.equals("shield", ignoreCase = true)
                }
                val barrierDropped = hadBarrier && !hasBarrier
                if (wardenId in enteredPhases) {
                    val statuses = putStatus(
                        putStatus(warden.statusEffects, "brittle", 2, lead.combatant.id),
                        Crew.OPENING_STATUS, 2, lead.combatant.id
                    )
                    combatants = combatants + (wardenId to warden.copy(statusEffects = statuses))
                    logs += CombatLogEntry.PassiveTriggered(
                        turn = state.round,
                        actorId = lead.combatant.id,
                        label = "Field Intel",
                        detail = "Emergency Overclock vents blown wide — ${warden.combatant.name} takes Brittle & Opening!"
                    )
                } else if (barrierDropped) {
                    val statuses = putStatus(
                        putStatus(warden.statusEffects, "brittle", 2, lead.combatant.id),
                        Crew.OPENING_STATUS, 2, lead.combatant.id
                    )
                    combatants = combatants + (wardenId to warden.copy(statusEffects = statuses))
                    logs += CombatLogEntry.PassiveTriggered(
                        turn = state.round,
                        actorId = lead.combatant.id,
                        label = "Field Intel",
                        detail = "Riot-frame vent timing holds — stripping the barrier exposes Brittle & Opening!"
                    )
                }
            }
        }

        // World 2: The Source Beast — expose Opening on windup lunges and <50% HP Frenzy transition.
        if (INTEL_BEAST_PREDATOR_TELL in runtime.activeBossIntel) {
            val beast = combatants.values.firstOrNull {
                it.combatant.side == CombatSide.ENEMY && it.isAlive && it.combatant.id.startsWith("the_beast")
            }
            if (beast != null) {
                val beastId = beast.combatant.id
                val scout = players.firstOrNull { it.combatant.id == "orion" }
                    ?: players.firstOrNull { it.combatant.id != "nova" }
                    ?: players.first()
                val prep = runtime.preparations[beastId]
                val newlyWindingUp = prep != null && previous?.authored?.preparations?.get(beastId)?.skillId != prep.skillId
                if (beastId in enteredPhases) {
                    val trimmedStab = (beast.stability * 0.85).roundToInt().coerceAtLeast(1)
                    combatants = combatants + (beastId to beast.copy(
                        stability = trimmedStab,
                        statusEffects = putStatus(beast.statusEffects, Crew.OPENING_STATUS, 2, scout.combatant.id)
                    ))
                    logs += CombatLogEntry.PassiveTriggered(
                        turn = state.round,
                        actorId = scout.combatant.id,
                        label = "Field Intel",
                        detail = "Predator overextension — ${scout.combatant.name} marks an Opening as Frenzy begins!"
                    )
                } else if (newlyWindingUp && prep != null) {
                    val ring = prep.skillId == "beast_hunt_claw" && CASINGS in runtime.activeBossIntel &&
                        CASINGS !in runtime.triggeredIntelKeys
                    if (ring) {
                        runtime = runtime.copy(triggeredIntelKeys = runtime.triggeredIntelKeys + CASINGS)
                        logs += CombatLogEntry.PassiveTriggered(state.round, scout.combatant.id,
                            "Metallic hesitation", "${scout.combatant.name} skips brass across stone. The Beast flinches.")
                    }
                    combatants = combatants + (beastId to beast.copy(
                        stability = if (ring) (beast.stability - beast.combatant.stats.stability / 4).coerceAtLeast(1)
                            else beast.stability,
                        statusEffects = putStatus(beast.statusEffects, Crew.OPENING_STATUS, 2, scout.combatant.id)
                    ))
                    logs += CombatLogEntry.PassiveTriggered(
                        turn = state.round,
                        actorId = scout.combatant.id,
                        label = "Field Intel",
                        detail = "Predator tell spotted — ${scout.combatant.name} exposes an Opening during ${prep.label}!"
                    )
                }
            }
        }

        // World 3: Administrator — expose newly deployed Interdictors and Emergency Mode frame.
        if (INTEL_ADMIN_DRONE_GEOMETRY in runtime.activeBossIntel) {
            val lead = players.firstOrNull { it.combatant.id == "gh0st" } ?: players.first()
            combatants.values.filter {
                it.combatant.side == CombatSide.ENEMY && it.isAlive && it.combatant.id.startsWith("administrator_interdictor")
            }.forEach { drone ->
                val droneId = drone.combatant.id
                val triggerKey = "spawn:$droneId"
                val newlySpawned = (previous != null && droneId !in previous.combatants) || droneId.contains("#reserve")
                if (newlySpawned && triggerKey !in runtime.triggeredIntelKeys) {
                    val statuses = putStatus(
                        putStatus(drone.statusEffects, "weak", 2, lead.combatant.id),
                        Crew.OPENING_STATUS, 2, lead.combatant.id
                    )
                    combatants = combatants + (droneId to drone.copy(statusEffects = statuses))
                    runtime = runtime.copy(triggeredIntelKeys = runtime.triggeredIntelKeys + triggerKey)
                    logs += CombatLogEntry.PassiveTriggered(
                        turn = state.round,
                        actorId = lead.combatant.id,
                        label = "Field Intel",
                        detail = "Drone geometry decoded — ${drone.combatant.name} deploys with ${CombatClarity.statusName("weak")} & Opening!"
                    )
                }
            }
            val admin = combatants.values.firstOrNull {
                it.combatant.side == CombatSide.ENEMY && it.isAlive && it.combatant.id.startsWith("administrator_boss")
            }
            if (admin != null && admin.combatant.id in enteredPhases) {
                val adminId = admin.combatant.id
                val statuses = putStatus(
                    putStatus(admin.statusEffects, "weak", 2, lead.combatant.id),
                    Crew.OPENING_STATUS, 2, lead.combatant.id
                )
                val nextMap = combatants.toMutableMap()
                nextMap[adminId] = admin.copy(statusEffects = statuses)
                players.forEach { ally ->
                    val cur = nextMap[ally.combatant.id] ?: ally
                    nextMap[ally.combatant.id] = cur.copy(momentum = (cur.momentum + 1).coerceAtMost(3))
                }
                combatants = nextMap
                logs += CombatLogEntry.PassiveTriggered(
                    turn = state.round,
                    actorId = lead.combatant.id,
                    label = "Field Intel",
                    detail = "Emergency command frame exposed — Administrator marked with ${CombatClarity.statusName("weak")} & Opening! Crew +1 Momentum."
                )
            }
        }

        // World 4: Titan Walker — thermal backflow onto main chassis when a subsystem breaks/falls or Emergency Power triggers.
        if (INTEL_TITAN_THERMAL_CADENCE in runtime.activeBossIntel) {
            val lead = players.firstOrNull { it.combatant.id == "zeke" } ?: players.first()
            val titan = combatants.values.firstOrNull {
                it.combatant.side == CombatSide.ENEMY && it.isAlive && it.combatant.id.startsWith("titan_walker_boss")
            }
            if (titan != null) {
                val titanId = titan.combatant.id
                val brokenOrDownedPart = if (previous == null) null else combatants.values.firstOrNull { part ->
                    val pid = part.combatant.id
                    if (TITAN_SUBSYSTEM_PREFIXES.none { pid.startsWith(it) }) return@firstOrNull false
                    val prevPart = previous.combatants[pid] ?: return@firstOrNull false
                    (prevPart.breakTurns == 0 && part.breakTurns > 0) || (prevPart.isAlive && !part.isAlive)
                }
                if (titanId in enteredPhases) {
                    val curTitan = combatants.getValue(titanId)
                    val statuses = putStatus(
                        putStatus(curTitan.statusEffects, "brittle", 2, lead.combatant.id),
                        Crew.OPENING_STATUS, 2, lead.combatant.id
                    )
                    val liveProjectors = combatants.values.filter {
                        it.isAlive && it.combatant.id.startsWith("titan_shield_projector")
                    }.map { it.combatant.id }.toSet()
                    combatants = combatants + (titanId to curTitan.copy(statusEffects = statuses))
                    runtime = runtime.copy(shortOnFirstUse = runtime.shortOnFirstUse + liveProjectors)
                    logs += CombatLogEntry.PassiveTriggered(
                        turn = state.round,
                        actorId = lead.combatant.id,
                        label = "Field Intel",
                        detail = "Emergency Power thermal spike — Shield Projector shorted & Titan Walker opened with Brittle!"
                    )
                } else if (brokenOrDownedPart != null) {
                    val curTitan = combatants.getValue(titanId)
                    val statuses = putStatus(
                        putStatus(curTitan.statusEffects, "brittle", 2, lead.combatant.id),
                        Crew.OPENING_STATUS, 2, lead.combatant.id
                    )
                    combatants = combatants + (titanId to curTitan.copy(statusEffects = statuses))
                    logs += CombatLogEntry.PassiveTriggered(
                        turn = state.round,
                        actorId = lead.combatant.id,
                        label = "Field Intel",
                        detail = "Thermal vent backflow — ${brokenOrDownedPart.combatant.name} rupture exposes Titan Walker with Brittle & Opening!"
                    )
                }
            }
        }

        // World 5: Compliance Avatar — rebound Shield to crew & Opening on Avatar when interrupting links or entering Purge Mode.
        if (INTEL_AVATAR_PURGED_CHECKSUM in runtime.activeBossIntel) {
            val lead = players.firstOrNull { it.combatant.id == "nova" } ?: players.first()
            val avatar = combatants.values.firstOrNull {
                it.combatant.side == CombatSide.ENEMY && it.isAlive && it.combatant.id.startsWith("compliance_avatar")
            }
            val interruptedDirective = interruptedPreparations.any { it.actorId.startsWith("compliance_avatar") }
            if (avatar != null && (interruptedDirective || avatar.combatant.id in enteredPhases)) {
                val avatarId = avatar.combatant.id
                val nextMap = combatants.toMutableMap()
                nextMap[avatarId] = avatar.copy(
                    statusEffects = putStatus(avatar.statusEffects, Crew.OPENING_STATUS, 2, lead.combatant.id)
                )
                players.forEach { ally ->
                    val cur = nextMap[ally.combatant.id] ?: ally
                    nextMap[ally.combatant.id] = cur.copy(
                        statusEffects = putStatus(cur.statusEffects, "shield", 1, lead.combatant.id)
                    )
                }
                combatants = nextMap
                logs += CombatLogEntry.PassiveTriggered(
                    turn = state.round,
                    actorId = lead.combatant.id,
                    label = "Field Intel",
                    detail = "Purged checksum rebound — crew Shielded & ${avatar.combatant.name} opened!"
                )
            }
        }

        return if (combatants == state.combatants && runtime == state.authored && logs.isEmpty()) state
        else state.copy(combatants = combatants, authored = runtime, log = state.log + logs)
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
