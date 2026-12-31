package com.example.starborn.domain.combat

import com.example.starborn.domain.leveling.NovaBuildPrototype as Nova
import com.example.starborn.domain.leveling.CrewBuildPrototype as Crew
import kotlin.math.roundToInt

/** Executable talent contracts. HP bonuses never leak into independently resolved stability. */
object TalentEffects {
    /** Returns the sourceId of an active crew_opening mark if [attacker] is an eligible ally of the creator. */
    fun activeOpeningSourceId(attacker: CombatantState, target: CombatantState): String? {
        if (attacker.combatant.side != CombatSide.PLAYER) return null
        return target.statusEffects.firstOrNull {
            it.id == Crew.OPENING_STATUS && it.sourceId != null && it.sourceId != attacker.combatant.id
        }?.sourceId
    }

    fun hpMultiplier(attacker: CombatantState, target: CombatantState, skillId: String? = null, singleTargetSkill: Boolean = false): Double {
        val owned = attacker.combatant.talents
        val maxHp = target.combatant.stats.maxHp.toLong()
        val attackerMaxHp = attacker.combatant.stats.maxHp.toLong().coerceAtLeast(1L)
        var bonus = 0.0
        if (Nova.SEAM in owned && target.statusEffects.any { it.id == "weak" || it.id == "brittle" }) bonus += .15
        if (Nova.START in owned && target.hp.toLong() * 4 > maxHp * 3) bonus += .15
        if (Crew.CORPORATE_INSIGHT in owned && attacker.hp.toLong() * 2 > attackerMaxHp) bonus += .10
        if (Crew.NOVA_LEGACY in owned && attacker.hp.toLong() * 2 < attackerMaxHp) bonus += .15
        if (Crew.SCOPE in owned && skillId == "gh0st_headshot" && target.hp.toLong() * 4 >= maxHp * 3) bonus += .10
        if (Crew.EXECUTE in owned && singleTargetSkill && target.hp.toLong() * 10 <= maxHp * 3) bonus += .15
        if (Crew.COOL_HEAD in owned && skillId == "gh0st_headshot" && attacker.talentTriggers.getOrDefault(Crew.COOL_HEAD, 0) > 0) bonus += .15
        val openingBonus = if (activeOpeningSourceId(attacker, target) != null) .10 else 0.0
        val accessoryBonus = AccessoryPassives.hpBonus(attacker, target)
        return 1.0 + (bonus.coerceAtMost(.25) + accessoryBonus).coerceAtMost(.35) + openingBonus
    }

    fun stabilityMultiplier(attacker: CombatantState, skillId: String?, target: CombatantState? = null, physical: Boolean = false): Double {
        val owned = attacker.combatant.talents
        var bonus = 0.0
        if (skillId == "nova_arc_tether" && Nova.GROUNDED in owned) bonus += .20
        if (skillId == "nova_cryo_vent" && Nova.VENT in owned) bonus += .20
        if (skillId == Nova.BREAKER_SKILL && Nova.BREAKER in owned) bonus += .50
        if (skillId == "zeke_shatter_blow" && Crew.FAULT_LINE in owned) bonus += .20
        if (skillId == "orion_prism_lance" && Crew.PRISM_LENS in owned) bonus += .20
        if (skillId == null && Crew.SURGICAL_STRIKE in owned) bonus += .20
        if (physical && Crew.CONTROLLED_DEMOLITION in owned && target?.statusEffects?.any { it.id == "weak" } == true) bonus += .15
        val openingBonus = if (target != null && activeOpeningSourceId(attacker, target) != null) .15 else 0.0
        val accessoryBonus = AccessoryPassives.stabilityBonus(attacker)
        return 1.0 + (bonus.coerceAtMost(.50) + accessoryBonus).coerceAtMost(.60) + openingBonus
    }

    fun canEmergencyCover(state: CombatState, actorId: String, skillId: String, targetIds: List<String>?): Boolean {
        if (skillId != Crew.COVER_SKILL) return false
        val actor = state.combatants[actorId] ?: return false
        if (!actor.isAlive || Crew.LAST_LINE !in actor.combatant.talents || actor.talentTriggers.getOrDefault(Crew.LAST_LINE, 0) > 0) return false
        val targets = targetIds?.takeIf { it.size == 1 }?.mapNotNull(state.combatants::get)
            ?: if (targetIds == null) state.combatants.values.toList() else emptyList()
        return targets.any { it.isAlive && it.combatant.side == actor.combatant.side && it.hp.toLong() * 10 < it.combatant.stats.maxHp.toLong() * 3 }
    }

    fun validSupportTarget(state: CombatState, action: CombatAction.SkillUse): Boolean {
        val actor = state.combatants[action.actorId] ?: return false
        val target = action.targetIds.singleOrNull()?.let(state.combatants::get) ?: return false
        return actor.isAlive && target.isAlive && target.combatant.side == actor.combatant.side
    }

    fun recenter(state: CombatState, actorId: String, registry: StatusRegistry): CombatState {
        val actor = state.combatants[actorId] ?: return state
        if (Crew.RECENTER !in actor.combatant.talents || actor.talentTriggers.getOrDefault(Crew.RECENTER, 0) > 0) return state
        val skipping = actor.statusEffects.filter { !registry.definition(it.id)?.skipReason.isNullOrBlank() }
        if (skipping.isEmpty() || skipping.any { it.id !in setOf("stun", "stagger") }) return state
        return state.copy(combatants = state.combatants + (actorId to actor.copy(
            statusEffects = actor.statusEffects.filterNot { it.id in setOf("stun", "stagger") },
            talentTriggers = actor.talentTriggers + (Crew.RECENTER to 1))),
            log = state.log + skipping.map { CombatLogEntry.StatusExpired(state.round, actorId, it.id) })
    }

    private fun putStatus(state: CombatState, targetId: String, id: String, duration: Int, source: String, potency: Int? = null, keepLonger: Boolean = false): CombatState {
        val actor = state.combatants[targetId]?.takeIf { it.isAlive } ?: return state
        val existing = actor.statusEffects.firstOrNull { it.id == id }
        val turns = if (keepLonger) maxOf(duration, existing?.remainingTurns ?: 0) else duration
        val statuses = actor.statusEffects.filterNot { it.id == id } + StatusEffect(id, turns, 1, source, potency)
        return state.copy(combatants = state.combatants + (targetId to actor.copy(statusEffects = statuses)),
            log = state.log + CombatLogEntry.StatusApplied(state.round, targetId, id, 1))
    }

    /** Called after the normal action cooldown is committed, before its end-of-turn tick. */
    fun supportSkill(before: CombatState, state: CombatState, action: CombatAction.SkillUse, engine: CombatEngine): CombatState? {
        if (action.skillId == SkillEconomy.CONSTRUCT) {
            // One personal turn per recipient. The normal self-effect tick exemption covers Nova.
            return action.targetIds.fold(state) { current, id ->
                val guarded = putStatus(current, id, "guard", 1, action.actorId, keepLonger = true)
                restoreActorStability(guarded, id, 15)
            }
        }
        if (action.skillId !in setOf(Crew.COVER_SKILL, Crew.TREATMENT_SKILL, Crew.PATCH_SKILL, GuestCombatants.STEADY_HAND_SKILL)) return null
        if (!validSupportTarget(state, action)) return state
        val actor = state.combatants.getValue(action.actorId)
        val targetId = action.targetIds.single()
        val target = state.combatants.getValue(targetId)
        val owned = actor.combatant.talents
        var working = state
        when (action.skillId) {
            GuestCombatants.STEADY_HAND_SKILL -> {
                working = putStatus(working, targetId, "shield", 1, action.actorId, keepLonger = true)
                working = restoreActorStability(working, targetId, 15)
            }
            Crew.COVER_SKILL -> {
                working = putStatus(working, targetId, "shield", 2, action.actorId, keepLonger = true)
                if (Crew.STEADY_COVER in owned) {
                    val current = working.combatants.getValue(targetId)
                    working = working.copy(combatants = working.combatants + (targetId to current.copy(
                        stability = (current.stability + 20).coerceAtMost(current.combatant.stats.stability))))
                }
                if (before.combatants.getValue(action.actorId).activeCooldowns.getOrDefault(Crew.COVER_SKILL, 0) > 0) {
                    val current = working.combatants.getValue(action.actorId)
                    working = working.copy(combatants = working.combatants + (action.actorId to current.copy(
                        talentTriggers = current.talentTriggers + (Crew.LAST_LINE to 1))))
                }
            }
            Crew.TREATMENT_SKILL -> {
                val emergency = Crew.TRIAGE in owned && target.hp.toLong() * 100 < target.combatant.stats.maxHp.toLong() * 35
                val percent = if (emergency) 25 else 20
                val heal = (target.combatant.stats.maxHp.toLong() * percent / 100).toInt().coerceAtLeast(1)
                working = engine.applyHeal(working, action.actorId, targetId, heal)
                if (Crew.AFTERCARE in owned && target.statusEffects.none { it.id == "regen" }) {
                    working = putStatus(working, targetId, Crew.AFTERCARE_STATUS, 2, action.actorId,
                        potency = (target.combatant.stats.maxHp / 20).coerceAtLeast(1))
                }
            }
            Crew.PATCH_SKILL -> {
                val focus = actor.combatant.stats.focus + actor.buffs.filter { it.effect.stat.lowercase() in setOf("focus", "int", "psi") }.sumOf { it.effect.value }
                working = engine.applyHeal(working, action.actorId, targetId, (18 * CombatFormulas.skillPotencyMultiplier(focus.coerceAtLeast(0))).roundToInt())
                working = putStatus(working, targetId, "shield", 1, action.actorId, keepLonger = true)
            }
        }
        return working
    }

    private fun applyCrewOpening(state: CombatState, actor: CombatantState, target: CombatantState): CombatState {
        val marked = putStatus(state, target.combatant.id, Crew.OPENING_STATUS, 2, actor.combatant.id)
        return marked.copy(
            log = marked.log + CombatLogEntry.PassiveTriggered(
                turn = marked.round,
                actorId = actor.combatant.id,
                label = "Opening",
                detail = "${actor.combatant.name} made an opening on ${target.combatant.name}."
            )
        )
    }

    private fun restoreActorStability(state: CombatState, actorId: String, amount: Int): CombatState {
        val cur = state.combatants[actorId] ?: return state
        if (!cur.isAlive) return state
        val next = (cur.stability + amount).coerceAtMost(cur.combatant.stats.stability)
        return if (next == cur.stability) state
        else state.copy(combatants = state.combatants + (actorId to cur.copy(stability = next)))
    }

    fun afterSkill(before: CombatState, after: CombatState, action: CombatAction.SkillUse, engine: CombatEngine): CombatState {
        val actor = before.combatants[action.actorId] ?: return after
        var working = after
        val owned = actor.combatant.talents
        val skillEntries = after.log.drop(before.log.size)
        var zekeCreatedOpening = false
        var novaVentedOpening = false
        var orionExposedOpening = false
        action.targetIds.distinct().forEach { targetId ->
            val target = before.combatants[targetId] ?: return@forEach
            if (target.combatant.side == actor.combatant.side || after.combatants[targetId]?.isAlive != true) return@forEach
            val targetDamage = skillEntries.filterIsInstance<CombatLogEntry.Damage>()
                .filter { it.sourceId == action.actorId && it.targetId == targetId && it.amount > 0 }
            val landedHit = targetDamage.isNotEmpty()
            val landedCrit = targetDamage.any { it.critical }
            val notStatusImmune = target.combatant.stats.statusResistance < 100
            val appliedWeak = skillEntries.any {
                it is CombatLogEntry.StatusApplied && it.targetId == targetId && it.statusId == "weak"
            }
            val appliedBrittle = skillEntries.any {
                it is CombatLogEntry.StatusApplied && it.targetId == targetId && it.statusId == "brittle"
            }
            val appliedShock = skillEntries.any {
                it is CombatLogEntry.StatusApplied && it.targetId == targetId && (it.statusId == "shock" || it.statusId == "short")
            }
            // Zeke: innate Crew Opening on Shatter Blow Discord; Crew.OPENING extends to Quake Slam + Braced poise.
            if (action.skillId == "zeke_shatter_blow" && appliedWeak) {
                working = applyCrewOpening(working, actor, target)
                zekeCreatedOpening = true
            }
            if (action.skillId == "zeke_quake_slam" && Crew.OPENING in owned && appliedWeak) {
                working = applyCrewOpening(working, actor, target)
                zekeCreatedOpening = true
            }
            // Nova: innate Crew Opening on landed Arc Tether, Cryo Vent Brittle, Hydraulic Kick, and Blast Wave.
            if (action.skillId == "nova_arc_tether" && (appliedShock || (landedHit && notStatusImmune))) {
                working = applyCrewOpening(working, actor, target)
            }
            if (action.skillId == "nova_cryo_vent" && appliedBrittle) {
                working = applyCrewOpening(working, actor, target)
                if (Nova.VENT in owned) novaVentedOpening = true
            }
            if (action.skillId in setOf("nova_hydraulic_kick", "nova_blast_wave") && (appliedWeak || (landedHit && notStatusImmune))) {
                working = applyCrewOpening(working, actor, target)
            }
            // Gh0st: innate Crew Opening on opening/critical Headshot (>=75% HP or crit) and Discord skills.
            if (action.skillId == "gh0st_headshot" && landedHit && notStatusImmune &&
                (target.hp.toLong() * 4 >= target.combatant.stats.maxHp.toLong() * 3 || landedCrit)
            ) {
                working = applyCrewOpening(working, actor, target)
            }
            if (action.skillId in setOf(Crew.DISARM_SKILL, "gh0st_phase_counter") && appliedWeak) {
                working = applyCrewOpening(working, actor, target)
            }
            // Orion: innate Crew Opening on landed Prism Lance and Disruption Pulse; SAFE_EXPOSURE adds Discord + poise.
            if (action.skillId == "orion_disruption_pulse" && appliedWeak) {
                working = applyCrewOpening(working, actor, target)
            }
            if (action.skillId == "orion_prism_lance") {
                var exposureApplied = false
                if (Crew.SAFE_EXPOSURE in owned && target.statusEffects.none { it.id == "weak" }) {
                    val beforeExposureLogSize = working.log.size
                    working = engine.applyStatus(working, targetId, "weak", if (Crew.STEADY_FIELD in owned) 2 else 1, sourceId = action.actorId)
                    exposureApplied = working.log.drop(beforeExposureLogSize).any {
                        it is CombatLogEntry.StatusApplied && it.targetId == targetId && it.statusId == "weak"
                    }
                }
                if (exposureApplied || (landedHit && notStatusImmune)) {
                    working = applyCrewOpening(working, actor, target)
                    if (Crew.SAFE_EXPOSURE in owned) orionExposedOpening = true
                }
            }
        }
        if (zekeCreatedOpening && Crew.OPENING in owned) {
            working = putStatus(working, action.actorId, "braced", 1, action.actorId, keepLonger = true)
            working = restoreActorStability(working, action.actorId, 15)
        }
        if (novaVentedOpening) {
            working = restoreActorStability(working, action.actorId, 10)
        }
        if (orionExposedOpening) {
            working = restoreActorStability(working, action.actorId, 15)
        }
        return working
    }

    fun afterDirectAction(before: CombatState, after: CombatState, action: CombatAction, engine: CombatEngine): CombatState {
        val entries = after.log.drop(before.log.size)
        if (entries.none { it is CombatLogEntry.ActionQueued && it.actorId == action.actorId } ||
            entries.any { it is CombatLogEntry.TurnSkipped && it.actorId == action.actorId }) return after
        var working = after
        val damaged = entries.filterIsInstance<CombatLogEntry.Damage>().filter {
            it.sourceId == action.actorId && it.amount > 0 && !it.isReflected &&
                before.combatants[it.targetId]?.combatant?.side == CombatSide.ENEMY
        }
        var comboAvailable = action is CombatAction.BasicAttack
        val nova = after.combatants["nova"]
        var linkAvailable = after.outcome == null && nova?.isAlive == true &&
            NovaWeaponUpgrades.LINK in nova.combatant.talents
        // afterSkill may already have replaced the ally's mark. Pay out the pre-hit
        // mark once per target and remove only that mark, leaving the new one intact.
        damaged.map { it.targetId }.distinct().forEach { targetId ->
            val target = working.combatants[targetId] ?: return@forEach
            val originalTarget = before.combatants[targetId] ?: return@forEach
            val actingBefore = before.combatants[action.actorId] ?: return@forEach
            if (action !is CombatAction.BasicAttack && action !is CombatAction.SkillUse) return@forEach
            val sourceId = activeOpeningSourceId(actingBefore, originalTarget)
            if (sourceId != null) {
                val sourceName = before.combatants[sourceId]?.combatant?.name ?: "Ally"
                val actorName = actingBefore.combatant.name
                val isSilenceEncounter = targetId.startsWith("ascended_god") ||
                    targetId.startsWith("silence_")
                val current = working.combatants.getValue(action.actorId)
                val gain = if (comboAvailable && current.momentum < SkillEconomy.CAP) 1 else 0
                comboAvailable = false
                val bonus = if (gain > 0) " (+1 Momentum)" else ""
                val link = linkAvailable && sourceId == "nova" && current.isAlive
                if (link) linkAvailable = false
                val nextCombatants = buildMap {
                    putAll(working.combatants)
                    put(targetId, target.copy(statusEffects = target.statusEffects.filterNot {
                        it.id == Crew.OPENING_STATUS && it.sourceId == sourceId
                    }))
                    if (gain > 0 || link) put(action.actorId, current.copy(
                        momentum = current.momentum + gain, linkProtected = current.linkProtected || link))
                    if (link) put("nova", working.combatants.getValue("nova").copy(linkProtected = true))
                }
                val detail = when {
                    isSilenceEncounter -> "$actorName answered ${sourceName}’s opening — two voices cut through the Silence!$bonus"
                    else -> "$actorName followed up on ${sourceName}’s setup$bonus."
                }
                working = working.copy(
                    combatants = nextCombatants,
                    log = working.log + CombatLogEntry.PassiveTriggered(
                        turn = working.round,
                        actorId = action.actorId,
                        label = "Crew Combo",
                        detail = detail,
                        openingFollowUpTargetId = targetId,
                        linkGranted = link
                    )
                )
            }
        }
        if (action is CombatAction.BasicAttack) {
            working = NovaWeaponUpgrades.afterBasic(before, working, action, damaged, engine)
            working = NovaWeaponUpgrades.scan(working, action, damaged, engine)
        }
        var actor = working.combatants[action.actorId] ?: return working
        val owned = actor.combatant.talents
        if (Crew.COOL_HEAD in owned) {
            val charge = when {
                action is CombatAction.BasicAttack && damaged.isNotEmpty() -> 1
                action is CombatAction.SkillUse && action.skillId == "gh0st_headshot" -> 0
                else -> actor.talentTriggers.getOrDefault(Crew.COOL_HEAD, 0)
            }
            actor = actor.copy(talentTriggers = actor.talentTriggers + (Crew.COOL_HEAD to charge))
            working = working.copy(combatants = working.combatants + (action.actorId to actor))
        }
        if (!actor.isAlive || Nova.MOVING !in owned || action is CombatAction.Defend || action is CombatAction.Flee) return working
        val used = actor.talentTriggers[Nova.MOVING] ?: 0
        if (used >= 2) return working
        val killed = damaged.any { hit -> before.combatants[hit.targetId]?.let { it.isAlive && it.combatant.side == CombatSide.ENEMY } == true && after.combatants[hit.targetId]?.isAlive == false }
        if (!killed) return working
        val shielded = putStatus(working, action.actorId, "shield", 1, action.actorId, keepLonger = true)
        val current = shielded.combatants.getValue(action.actorId)
        return shielded.copy(combatants = shielded.combatants + (action.actorId to current.copy(talentTriggers = current.talentTriggers + (Nova.MOVING to used + 1))))
    }
}
