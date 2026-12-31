package com.example.starborn.feature.combat.presentation

import com.example.starborn.domain.combat.CombatSide
import com.example.starborn.domain.combat.ExplorationBossIntel
import com.example.starborn.domain.combat.WardenLockOn
import com.example.starborn.domain.combat.CombatantState
import com.example.starborn.domain.combat.CombatState
import com.example.starborn.domain.combat.TalentEffects
import com.example.starborn.domain.leveling.CrewBuildPrototype
import com.example.starborn.domain.combat.StatusRegistry
import com.example.starborn.domain.model.Enemy
import com.example.starborn.domain.model.Skill

data class IncomingThreatUi(
    val actorId: String,
    val sourceId: String,
    val sourceName: String,
    val actionLabel: String,
    val targetSummary: String,
    val counterHint: String,
    val shieldHint: String? = null,
    val ventIntel: Boolean = false
) {
    val targetLine: String get() = "$sourceName → $targetSummary"
}

fun encounterCombatantName(state: CombatState, id: String): String? {
    val actor = state.combatants[id]?.combatant ?: return null
    val matching = state.combatants.values.filter {
        it.combatant.side == actor.side && it.combatant.name.equals(actor.name, ignoreCase = true)
    }
    if (matching.size < 2) return actor.name
    val number = matching.indexOfFirst { it.combatant.id == id } + 1
    return "${actor.name} #$number"
}

/** Only changes when the set of timely Warden responses changes. */
data class WardenTiming(
    val novaReady: Boolean,
    val zekeReady: Boolean,
    val canBuild: Boolean,
    val timeForBoth: Boolean,
    val timeForStop: Boolean,
    val timeForSetup: Boolean
)

fun resolveIncomingThreats(
    state: CombatState?,
    enemies: List<Enemy> = emptyList(),
    canOfferCounter: (String, String) -> Boolean = { _, _ -> true },
    skillName: (String) -> String? = { null },
    warden: WardenTiming? = null
): List<IncomingThreatUi> {
    if (state == null || state.outcome != null) return emptyList()
    val party = state.combatants.values.filter {
        it.isAlive && it.combatant.side != CombatSide.ENEMY
    }.map { it.combatant.id }.toSet()
    val definitions = enemies.associateBy { it.id }
    return state.authored.preparations.values.mapNotNull { intent ->
        if (state.combatants[intent.actorId]?.isAlive != true) return@mapNotNull null
        val source = state.combatants[intent.sourceId]?.takeIf { it.isAlive } ?: return@mapNotNull null
        val targets = intent.targetIds.distinct().mapNotNull { state.combatants[it]?.takeIf { target -> target.isAlive } }
        if (targets.isEmpty()) return@mapNotNull null
        val sourceName = encounterCombatantName(state, intent.sourceId) ?: source.combatant.name
        val pattern = definitions[intent.actorId.substringBefore('#')]?.authored
        val move = skillName(intent.skillId) ?: intent.label.ifBlank { "Preparing an attack" }
        val label = if (intent.skillId == "beast_hunt_claw") "Marked Prey · Lunge"
        else if (intent.label.startsWith("Frenzy ") && " — " in intent.label) {
            "${intent.label.substringBefore(" — ")} · ${move.substringAfter(": ")}"
        } else move
        val targetSummary = when {
            targets.singleOrNull()?.combatant?.id == intent.actorId -> "Self"
            targets.size > 1 && targets.map { it.combatant.id }.toSet() == party -> "Party"
            else -> targets.joinToString(" + ") { encounterCombatantName(state, it.combatant.id) ?: it.combatant.name }
        }
        val shieldHint = when {
            intent.skillId == "beast_hunt_claw" -> if (intent.metallicHesitation)
                "Brass rings · Beast hesitates · Break now" else "Guard or shield the marked ally"
            intent.skillId == "beast_frenzy_claw" -> "Guard both hits · Same prey"
            intent.skillId == "beast_frenzy_pounce" -> "Pounce · Strike during recovery"
            state.authored.wedgedShield == intent.actorId -> "Discord cuts damage 25% · One hit through"
            !WardenLockOn.active(state, intent.actorId) -> null
            else -> {
                fun available(actor: String, skill: String): Boolean {
                    val member = state.combatants.getValue(actor)
                    return member.breakTurns == 0 && member.activeCooldowns.getOrDefault(skill, 0) == 0 &&
                        canOfferCounter(actor, skill)
                }
                val tether = available("nova", WardenLockOn.TETHER)
                val shatter = available("zeke", WardenLockOn.SHATTER)
                val novaReady = warden?.novaReady != false
                val zekeReady = warden?.zekeReady != false
                val mark = source.statusEffects.firstOrNull { it.id == CrewBuildPrototype.OPENING_STATUS }
                val fallback = "Guard or break Stability"
                when {
                    mark?.sourceId == "nova" -> if (shatter && zekeReady)
                        "Shatter Blow · Weaken burst and open a gap" else fallback
                    mark?.sourceId == "zeke" -> if (tether && novaReady)
                        "“Nova! I’ve got it!” · Arc Tether stops burst" else fallback
                    !shatter || warden?.timeForStop == false -> fallback
                    tether && novaReady && zekeReady && warden?.timeForBoth != false ->
                        "Shatter Blow → Arc Tether stops it · Tether first weakens it"
                    tether && zekeReady -> "Shatter Blow → Arc Tether stops it"
                    tether && warden?.timeForSetup == true -> "Hold Momentum for Shatter Blow → Arc Tether"
                    warden?.canBuild == true && warden.timeForSetup -> "Nova Attack → Shatter Blow → Arc Tether"
                    else -> fallback
                }
            }
        }
        val counter = when {
            shieldHint != null -> shieldHint
            intent.sourceId != intent.actorId -> "Stop the source: $sourceName"
            intent.skillId in pattern?.interruptOnDamage.orEmpty() -> "Hit $sourceName to interrupt"
            intent.skillId in pattern?.braceSkills.orEmpty() -> "Interrupt or Brace on impact"
            else -> "Break or disable $sourceName"
        }
        IncomingThreatUi(intent.actorId, intent.sourceId, sourceName, label, targetSummary, counter,
            shieldHint, shieldHint != null && ExplorationBossIntel.INTEL_WARDEN_VENT_TIMING in state.authored.activeBossIntel)
    }
}

data class EncounterPhaseUi(val title: String, val consequence: String?)

fun encounterPhase(label: String): EncounterPhaseUi {
    if (label == "Command link severed — recalibrating") {
        return EncounterPhaseUi("Command link severed", "Joint attacks disabled · Strike while the Avatar recalibrates")
    }
    val parts = label.split(" — ", limit = 2)
    val consequence = parts.getOrNull(1)?.takeIf(String::isNotBlank)?.replaceFirstChar { it.titlecase() }
    return EncounterPhaseUi(parts.first(), consequence)
}

data class EnemyChargeUi(val skillId: String, val label: String, val remaining: Int, val capacity: Int)

fun enemyCharges(
    state: CombatState,
    actorId: String,
    enemy: Enemy,
    skillLimit: (String) -> Int?
): List<EnemyChargeUi> {
    val remaining = state.authored.remainingUses[actorId] ?: return emptyList()
    return enemy.authored?.resourceLabels.orEmpty().mapNotNull { (id, label) ->
        val count = remaining[id] ?: return@mapNotNull null
        EnemyChargeUi(id, label, count, skillLimit(id) ?: count)
    }
}

/**
 * R02: Returns a plain-language target cue when [actorId] is an eligible ally who can cash in
 * a crew_opening mark on [targetId], using the exact same eligibility rule as [TalentEffects].
 */
fun openingCueForTarget(state: CombatState?, actorId: String?, targetId: String?): String? {
    if (state == null || actorId.isNullOrBlank() || targetId.isNullOrBlank()) return null
    val actor = state.combatants[actorId]?.takeIf { it.isAlive } ?: return null
    val target = state.combatants[targetId]?.takeIf { it.isAlive } ?: return null
    val sourceId = TalentEffects.activeOpeningSourceId(actor, target) ?: return null
    val sourceName = state.combatants[sourceId]?.combatant?.name ?: return null
    return "${sourceName}’s opening"
}

fun openingEligibleAllies(state: CombatState, target: CombatantState): List<CombatantState> {
    if (!target.isAlive || target.combatant.side != CombatSide.ENEMY) return emptyList()
    if (target.statusEffects.none { it.id == CrewBuildPrototype.OPENING_STATUS }) return emptyList()
    return state.combatants.values.filter { ally ->
        ally.isAlive && TalentEffects.activeOpeningSourceId(ally, target) != null
    }
}

/** R02: Plain-language Inspect summary for an active crew_opening mark on [targetId]. */
fun inspectOpeningSummary(state: CombatState?, targetId: String?, counterHint: String? = null): String? {
    if (state == null || targetId.isNullOrBlank()) return null
    val target = state.combatants[targetId]?.takeIf { it.isAlive } ?: return null
    if (state.authored.wedgedShield == targetId) return "The next crew attack goes through the shield."
    if (WardenLockOn.active(state, targetId)) {
        val intel = if (ExplorationBossIntel.INTEL_WARDEN_VENT_TIMING in state.authored.activeBossIntel)
            "Vent intel lowered starting Stability by 15%. When the shield drops, the vents turn Brittle. " else ""
        val advice = counterHint ?: "Build Momentum with Nova’s Attack. Shatter Blow then Arc Tether stops the burst"
        return intel + "The shield grounds Shock. $advice."
    }
    val mark = target.statusEffects.firstOrNull {
        it.id == CrewBuildPrototype.OPENING_STATUS
    } ?: return null
    val sourceName = mark.sourceId?.let { state.combatants[it]?.combatant?.name } ?: "An ally"
    val turns = if (mark.remainingTurns == 1) "1 turn" else "${mark.remainingTurns} turns"
    val names = openingEligibleAllies(state, target).joinToString { it.combatant.name }
    val followUp = if (names.isEmpty()) "No ally can follow up right now."
        else "$names can follow up. The next damaging attack from one of them gets bonus HP and Stability damage. A damaging Basic also earns +1 Momentum, up to 3."
    return "$sourceName made an opening ($turns). $followUp"
}

/** Only predict the deterministic boss grace check. A hit can still deal damage, break
 * Stability or consume an Opening. The drawer and direct targeting list every protected
 * enemy because the first tap may resolve the skill against any of them. */
internal fun bossProtectionHint(
    state: CombatState,
    skill: Skill,
    registry: StatusRegistry,
    targetId: String?
): String? {
    if (state.outcome != null || skill.statusApplications.isNullOrEmpty()) return null
    val enemies = state.combatants.values.filter { it.isAlive && it.combatant.side == CombatSide.ENEMY }
    val protected = enemies.filter { it.ccGraceTurns > 0 && (targetId == null || it.combatant.id == targetId) }
    if (protected.isEmpty()) return null
    val effects = skill.statusApplications.orEmpty().mapNotNull { id ->
        val status = registry.definition(id) ?: return@mapNotNull null
        if (status.target != "enemy" || (status.skipReason.isNullOrBlank() && status.id != "silence")) {
            return@mapNotNull null
        }
        status.id.replaceFirstChar { it.uppercase() }
    }.distinct()
    if (effects.isEmpty()) return null
    val subject = when {
        targetId != null || enemies.size == 1 -> "Recovering"
        protected.size == enemies.size -> "All enemies recovering"
        else -> protected.joinToString { encounterCombatantName(state, it.combatant.id) ?: it.combatant.name } +
            " recovering"
    }
    return "$subject · ${effects.joinToString(" & ")} blocked"
}

fun skillTacticalHint(
    state: CombatState?,
    actorId: String?,
    skillId: String?,
    targetId: String?
): String? {
    if (state == null || state.outcome != null || actorId.isNullOrBlank() || skillId.isNullOrBlank() || targetId.isNullOrBlank()) {
        return null
    }
    val target = state.combatants[targetId]?.takeIf { it.isAlive } ?: return null
    if (state.authored.wedgedShield == targetId) {
        return "Shield gap open · Strikes directly through barrier"
    }
    if (WardenLockOn.active(state, targetId)) {
        val mark = target.statusEffects.firstOrNull { it.id == CrewBuildPrototype.OPENING_STATUS }
        return when {
            actorId == "zeke" && skillId == WardenLockOn.SHATTER && mark?.sourceId == "nova" ->
                "Nova marked the shield · Weakens burst & wedges a gap"
            actorId == "nova" && skillId == WardenLockOn.TETHER && mark?.sourceId == "zeke" ->
                "Zeke holds the seam · Discharges vents & stops burst"
            actorId == "zeke" && skillId == WardenLockOn.SHATTER ->
                "Holds seam open so Nova can stop Triple Burst"
            actorId == "nova" && skillId == WardenLockOn.TETHER ->
                "Marks shield so Zeke can wedge a gap through"
            else -> null
        }
    }
    val cue = openingCueForTarget(state, actorId, targetId) ?: return null
    return "Follows up $cue · Bonus HP and Stability damage"
}
