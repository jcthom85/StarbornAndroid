package com.example.starborn.domain.combat

import com.example.starborn.domain.inventory.ItemUseResult
import com.example.starborn.domain.model.BuffEffect
import com.example.starborn.domain.model.Item
import com.example.starborn.domain.model.Skill
import kotlin.math.roundToInt
import java.util.LinkedHashMap
import com.example.starborn.domain.model.StatusDefinition

class CombatActionProcessor(
    private val engine: CombatEngine,
    private val statusRegistry: StatusRegistry,
    private val skillLookup: (String) -> Skill?,
    private val consumeItem: ((String) -> ItemUseResult?)? = null,
    private val itemLookup: ((String) -> Item?)? = null,
    private val forcePhysicalHit: (attackerId: String, targetId: String) -> Boolean = { _, _ -> false },
    private val random: CombatRandom = DefaultCombatRandom,
    private val explicitStatusSkillIds: Set<String> = emptySet(),
    private val prototypeMode: Boolean = false,
    private val ownsSkill: ((String, Skill) -> Boolean)? = null
) {

    fun execute(
        state: CombatState,
        action: CombatAction,
        rewardProvider: () -> CombatReward
    ): CombatState = executeState(state, action, rewardProvider)

    private fun executeState(
        initialState: CombatState,
        action: CombatAction,
        rewardProvider: () -> CombatReward
    ): CombatState {
        var state = initialState
        val actorState = state.combatants[action.actorId] ?: return state
        
        if (!actorState.isAlive || state.outcome != null) return state
        when (action) {
            is CombatAction.BasicAttack -> if (actorState.combatant.side == CombatSide.PLAYER) {
                val target = state.combatants[action.targetId] ?: return state
                if (!target.isAlive || target.combatant.side != CombatSide.ENEMY) return state
            }
            is CombatAction.SkillUse -> {
                val skill = skillLookup(action.skillId) ?: return state
                if (actorState.combatant.side == CombatSide.PLAYER) {
                    if (skill.id in NovaWeaponUpgrades.combatPassives || skill.type == "passive" || (SkillEconomy.classified(skill.id) && skill.character != action.actorId) ||
                        ownsSkill?.invoke(action.actorId, skill) == false) return state
                    if (!validPlayerTargets(state, action, skill)) return state
                    if (!CombatPlaytestBridge.isOpMode) {
                        if (actorState.statusEffects.any { statusRegistry.definition(it.id)?.blockSkills == true }) return state
                        if (SkillEconomy.resolve(skill, actorState.momentum).missing > 0) return state
                        val limit = skill.usesPerBattle
                        if (limit != null && state.log.count {
                            it is CombatLogEntry.ActionQueued && it.actorId == action.actorId &&
                                (it.action as? CombatAction.SkillUse)?.skillId == skill.id
                        } >= limit) return state
                    }
                }
                if (!CombatPlaytestBridge.isOpMode && actorState.activeCooldowns.getOrDefault(skill.id, 0) > 0 &&
                    !TalentEffects.canEmergencyCover(state, action.actorId, skill.id, action.targetIds)) return state
                if (!CombatPlaytestBridge.isOpMode && !checkSkillConditions(action.actorId, skill, state, action.targetIds)) return state
                if (prototypeMode && skill.id in setOf("gh0st_headshot", com.example.starborn.domain.leveling.CrewBuildPrototype.DISARM_SKILL)) {
                    val target = action.targetIds.singleOrNull()?.let(state.combatants::get) ?: return state
                    if (!target.isAlive || target.combatant.side == actorState.combatant.side) return state
                }
                if (skill.id in setOf(com.example.starborn.domain.leveling.CrewBuildPrototype.COVER_SKILL, com.example.starborn.domain.leveling.CrewBuildPrototype.TREATMENT_SKILL, com.example.starborn.domain.leveling.CrewBuildPrototype.PATCH_SKILL) && skill.id in explicitStatusSkillIds && !TalentEffects.validSupportTarget(state, action)) return state
            }
            is CombatAction.SnackUse -> {
                if (!CombatPlaytestBridge.isOpMode && actorState.snackCooldown > 0) return state
            }
            is CombatAction.ItemUse -> {
                val effect = itemLookup?.invoke(action.itemId)?.effect
                if (effect != null && effect.cleanses.isNotEmpty()) {
                    val targets = resolveTargetsForItem(state, action, itemSupportTargeting(effect.target))
                    if (targets.none { id ->
                            val target = state.combatants[id] ?: return@none false
                            target.isAlive && (target.combatant.side == CombatSide.ENEMY) == (actorState.combatant.side == CombatSide.ENEMY) &&
                                (((effect.restoreHp ?: 0) > 0 && target.hp < target.combatant.stats.maxHp) ||
                                    target.statusEffects.any { it.id in effect.cleanses })
                        }) return state
                }
            }
            else -> {}
        }

        state = TalentEffects.recenter(state, action.actorId, statusRegistry)
        val isFriendly = actorState.combatant.side == CombatSide.PLAYER || actorState.combatant.side == CombatSide.ALLY
        val skipInfo = if (CombatPlaytestBridge.isOpMode && isFriendly) null else skipReason(state.combatants.getValue(action.actorId))
        if (skipInfo != null) {
            val skipped = engine.expireLink(state, action.actorId).copy(
                log = state.log + CombatLogEntry.TurnSkipped(
                    turn = state.round,
                    actorId = action.actorId,
                    reason = skipInfo.reason
                )
            )
            val afterTick = engine.tickEndOfTurn(skipped, action.actorId)
            val withOutcome = engine.resolveOutcome(afterTick, rewardProvider)
            return if (withOutcome.outcome != null) withOutcome else engine.advance(withOutcome)
        }
        val beforeLogSize = state.log.size
        val queued = engine.queueAction(state, action)
        val sanitized = if (action is CombatAction.BasicAttack) queued else queued.clearWeaponCharge(action.actorId)
        val resolved = when (action) {
            is CombatAction.BasicAttack -> finalizeAction(
                processBasicAttack(sanitized, action),
                rewardProvider, action.actorId, beforeLogSize
            )
            is CombatAction.SkillUse -> finalizeAction(
                processSkillUse(sanitized, action),
                rewardProvider, action.actorId, beforeLogSize
            )
            is CombatAction.ItemUse -> finalizeAction(
                processItemUse(sanitized, action),
                rewardProvider, action.actorId, beforeLogSize
            )
            is CombatAction.SnackUse -> finalizeAction(
                processSnackUse(sanitized, action),
                rewardProvider, action.actorId, beforeLogSize
            )
            is CombatAction.Defend -> finalizeAction(
                processDefend(sanitized, action),
                rewardProvider, action.actorId, beforeLogSize
            )
            is CombatAction.Flee -> finalizeAction(
                processFlee(sanitized),
                rewardProvider, action.actorId, beforeLogSize,
                advance = false
            )
        }
        val afterTalents = TalentEffects.afterDirectAction(state,
            appendWeaknessRewardIfNeeded(state, action, resolved, beforeLogSize), action, engine)
        val afterAccessories = AccessoryPassives.afterAction(state, afterTalents, action, engine)
        return WardenLockOn.resolve(state, WeaponPassives.afterAction(state, afterAccessories, action), action)
    }

    private fun validPlayerTargets(state: CombatState, action: CombatAction.SkillUse, skill: Skill): Boolean {
        val ids = action.targetIds
        if (ids.isEmpty()) return skill.targeting == null && skill.basePower == 0 &&
            skill.statusApplications.orEmpty().any { statusRegistry.definition(it)?.target == "ally" }
        if (ids.distinct().size != ids.size) return false
        val targets = ids.map { state.combatants[it]?.takeIf { actor -> actor.isAlive } ?: return false }
        if (skill.id == SkillEconomy.CONSTRUCT) {
            return ids.toSet() == state.combatants.filterValues {
                it.isAlive && it.combatant.side == CombatSide.PLAYER
            }.keys
        }
        val friendly = targets.all { it.combatant.side != CombatSide.ENEMY }
        val hostile = targets.all { it.combatant.side == CombatSide.ENEMY }
        return when (skill.targeting) {
            "single_enemy" -> hostile && ids.size == 1
            "single_ally" -> friendly && ids.size == 1
            "self" -> ids.singleOrNull() == action.actorId
            "all_allies" -> friendly
            "all_enemies" -> hostile
            else -> when {
                CombatElements.isHealing(skill) -> friendly
                skill.combatTags.orEmpty().any { it in setOf("aoe", "multi", "burst") } -> hostile
                skill.basePower > 0 -> hostile && ids.size == 1
                else -> ids.size == 1
            }
        }
    }

    private fun processBasicAttack(
        state: CombatState,
        action: CombatAction.BasicAttack
    ): CombatState {
        val attacker = state.combatants[action.actorId] ?: return state
        val weapon = attacker.combatant.weapon
        val attacked = when (val attack = weapon?.attack) {
            null -> processBasicAttackUnarmed(state, action, attacker)
            is WeaponAttack.SingleTarget -> {
                state.clearWeaponCharge(action.actorId).applyWeaponAttack(
                    attackerId = action.actorId,
                    preferredTargetId = action.targetId,
                    multiplier = attack.powerMultiplier,
                    element = CombatElements.normalize(attack.element) ?: CombatElements.PHYSICAL,
                    forceHit = forcePhysicalHit(action.actorId, action.targetId)
                )
            }
            is WeaponAttack.AllEnemies -> {
                state.clearWeaponCharge(action.actorId).applyWeaponAttackAllEnemies(
                    attackerId = action.actorId,
                    multiplier = attack.powerMultiplier,
                    element = CombatElements.normalize(attack.element) ?: CombatElements.PHYSICAL
                )
            }
            is WeaponAttack.ChargedSplash -> {
                val resolvedWeapon = weapon ?: return processBasicAttackUnarmed(state, action, attacker)
                processChargedSplashAttack(
                    state = state,
                    action = action,
                    weapon = resolvedWeapon,
                    attack = attack
                )
            }
        }
        val finalAttacker = attacked.combatants[action.actorId]
        if (finalAttacker?.weaponCharge != null) {
            return attacked
        }
        return grantAttackMomentum(attacked, action.actorId, SkillEconomy.basicGain(attacker))
    }

    private fun grantAttackMomentum(state: CombatState, actorId: String, gain: Int): CombatState {
        val combatant = state.combatants[actorId] ?: return state
        if (combatant.combatant.side != CombatSide.PLAYER) return state
        val currentMomentum = combatant.momentum
        val newMomentum = (currentMomentum + gain).coerceAtMost(MAX_MOMENTUM)
        if (newMomentum == currentMomentum) return state
        return state.copy(
            combatants = state.combatants + (actorId to combatant.copy(momentum = newMomentum))
        )
    }

    private fun processBasicAttackUnarmed(
        state: CombatState,
        action: CombatAction.BasicAttack,
        attacker: CombatantState
    ): CombatState {
        val targetId = resolveValidEnemyTarget(
            state = state,
            attacker = attacker,
            preferredTargetId = action.targetId,
            allowFallback = true
        ) ?: return state
        val target = state.combatants[targetId] ?: return state
        val critBonus = targetLockCritBonus(target)
        val hit = if (forcePhysicalHit(action.actorId, targetId)) {
            HitRoll.Hit(
                damage = basePhysicalDamage(attacker, target),
                critical = false
            )
        } else {
            rollPhysicalHit(attacker, target, critBonus = critBonus)
        }
        if (hit is HitRoll.Miss) {
            return state.logMiss(action.actorId, targetId)
        }
        val outgoing = adjustOutgoingDamage(attacker, hit.damage)
        val brokenBonus = qualifiesForBrokenDamageBonus(attacker, target)
        return applyDirectHit(state, action.actorId, targetId, outgoing, CombatElements.PHYSICAL,
            hit.critical, brokenBonus).consumeTargetLockIfPresent(targetId)
    }

    private fun processChargedSplashAttack(
        state: CombatState,
        action: CombatAction.BasicAttack,
        weapon: CombatWeapon,
        attack: WeaponAttack.ChargedSplash
    ): CombatState {
        val attacker = state.combatants[action.actorId] ?: return state
        val chargeTurns = attack.chargeTurns.coerceAtLeast(0)
        val existingCharge = attacker.weaponCharge
        val sameWeaponCharging = existingCharge?.weaponItemId == weapon.itemId
        if (!sameWeaponCharging) {
            if (chargeTurns <= 0) {
                return state.clearWeaponCharge(action.actorId).applyChargedSplashDamage(
                    attackerId = action.actorId,
                    preferredTargetId = action.targetId,
                    attack = attack
                )
            }
            val updatedAttacker = attacker.copy(
                weaponCharge = WeaponChargeState(
                    weaponItemId = weapon.itemId,
                    remainingTurns = chargeTurns
                )
            )
            return state.copy(
                combatants = state.combatants + (action.actorId to updatedAttacker),
                log = state.log + CombatLogEntry.TurnSkipped(
                    turn = state.round,
                    actorId = action.actorId,
                    reason = "is charging ${weapon.name}"
                )
            )
        }

        val remaining = (existingCharge?.remainingTurns ?: 0) - 1
        return if (remaining > 0) {
            val updatedAttacker = attacker.copy(
                weaponCharge = existingCharge!!.copy(remainingTurns = remaining)
            )
            state.copy(
                combatants = state.combatants + (action.actorId to updatedAttacker),
                log = state.log + CombatLogEntry.TurnSkipped(
                    turn = state.round,
                    actorId = action.actorId,
                    reason = "continues charging ${weapon.name}"
                )
            )
        } else {
            state.clearWeaponCharge(action.actorId).applyChargedSplashDamage(
                attackerId = action.actorId,
                preferredTargetId = action.targetId,
                attack = attack
            )
        }
    }

    private fun CombatState.applyChargedSplashDamage(
        attackerId: String,
        preferredTargetId: String,
        attack: WeaponAttack.ChargedSplash
    ): CombatState {
        val attacker = combatants[attackerId] ?: return this
        val targetId = resolveValidEnemyTarget(
            state = this,
            attacker = attacker,
            preferredTargetId = preferredTargetId,
            allowFallback = true
        ) ?: return this
        val element = CombatElements.normalize(attack.element) ?: CombatElements.PHYSICAL
        val primaryMultiplier = attack.powerMultiplier
        val splashMultiplier = attack.splashMultiplier

        var working = applyWeaponAttack(
            attackerId = attackerId,
            preferredTargetId = targetId,
            multiplier = primaryMultiplier,
            element = element,
            forceHit = true,
            allowCrit = false
        )

        if (splashMultiplier <= 0.0) return working
        val refreshedAttacker = working.combatants[attackerId] ?: return working
        val splashTargets = opposingLivingTargets(working, refreshedAttacker).filterNot { it == targetId }
        if (splashTargets.isEmpty()) return working
        val combinedMultiplier = primaryMultiplier * splashMultiplier
        splashTargets.forEach { otherId ->
            working = working.applyWeaponAttack(
                attackerId = attackerId,
                preferredTargetId = otherId,
                multiplier = combinedMultiplier,
                element = element,
                forceHit = true,
                allowCrit = false,
                fallbackToOtherTarget = false
            )
        }
        return working
    }

    private fun CombatState.applyWeaponAttackAllEnemies(
        attackerId: String,
        multiplier: Double,
        element: String
    ): CombatState {
        val attacker = combatants[attackerId] ?: return this
        val targets = opposingLivingTargets(this, attacker)
        if (targets.isEmpty()) return this
        var working = this
        targets.forEach { targetId ->
            working = working.applyWeaponAttack(
                attackerId = attackerId,
                preferredTargetId = targetId,
                multiplier = multiplier,
                element = element,
                fallbackToOtherTarget = false
            )
        }
        return working
    }

    private fun CombatState.applyWeaponAttack(
        attackerId: String,
        preferredTargetId: String,
        multiplier: Double,
        element: String,
        forceHit: Boolean = false,
        allowCrit: Boolean = true,
        fallbackToOtherTarget: Boolean = true
    ): CombatState {
        val attacker = combatants[attackerId] ?: return this
        val targetId = resolveValidEnemyTarget(
            state = this,
            attacker = attacker,
            preferredTargetId = preferredTargetId,
            allowFallback = fallbackToOtherTarget
        ) ?: return this
        val target = combatants[targetId] ?: return this
        if (!attacker.isAlive || !target.isAlive) return this

        val shouldApplyTargetLock = target.hasStatus(TARGET_LOCK_STATUS_ID)
        val critBonus = if (shouldApplyTargetLock) GHOST_TARGET_LOCK_CRIT_BONUS else 0.0
        val hit = if (forceHit) {
            HitRoll.Hit(
                damage = basePhysicalDamage(attacker, target),
                critical = false
            )
        } else {
            rollPhysicalHit(attacker, target, critBonus = critBonus)
        }
        if (hit is HitRoll.Miss) return logMiss(attackerId, targetId)

        val scaledDamage = scaleDamage(hit.damage, multiplier)
        val outgoing = adjustOutgoingDamage(attacker, scaledDamage)
        val brokenBonus = qualifiesForBrokenDamageBonus(attacker, target)
        val damaged = applyDirectHit(this, attackerId, targetId, outgoing, element,
            allowCrit && hit.critical, brokenBonus)
        val withStatus = if ((damaged.combatants[targetId]?.hp ?: target.hp) < target.hp) {
            applyWeaponPayload(damaged, attacker, listOf(targetId))
        } else damaged

        val withConsumedCrit = withStatus.consumeForceCritIfPresent(targetId)
        
        return if (shouldApplyTargetLock) withConsumedCrit.consumeTargetLockIfPresent(targetId) else withConsumedCrit
    }

    private fun applyWeaponPayload(
        state: CombatState,
        attacker: CombatantState,
        struckTargets: List<String>,
        authoredStatuses: Set<String> = emptySet()
    ): CombatState {
        val weapon = attacker.combatant.weapon ?: return state
        val status = statusRegistry.definition(weapon.statusOnHit) ?: return state
        if (status.id in authoredStatuses || weapon.statusChance <= 0.0) return state
        return struckTargets.fold(state) { working, targetId ->
            if (working.combatants[targetId]?.isAlive == true && random.nextDouble(0.0, 100.0) < weapon.statusChance) {
                val potency = if (status.id == "erosion") WEAPON_EROSION_TICK_DAMAGE else null
                engine.applyStatus(working, targetId, status.id, duration = 0, sourceId = attacker.combatant.id, potency = potency)
            } else working
        }
    }

    private fun CombatState.clearWeaponCharge(actorId: String): CombatState {
        val actor = combatants[actorId] ?: return this
        if (actor.weaponCharge == null) return this
        return copy(
            combatants = combatants + (actorId to actor.copy(weaponCharge = null))
        )
    }

    private fun opposingLivingTargets(
        state: CombatState,
        attacker: CombatantState
    ): List<String> {
        val opposingSide = opposingSide(attacker.combatant.side)
        return state.turnOrder.asSequence()
            .map { it.combatantId }
            .mapNotNull(state.combatants::get)
            .filter { it.combatant.side == opposingSide && it.isAlive }
            .map { it.combatant.id }
            .toList()
    }

    private fun resolveValidEnemyTarget(
        state: CombatState,
        attacker: CombatantState,
        preferredTargetId: String,
        allowFallback: Boolean
    ): String? {
        val preferred = state.combatants[preferredTargetId]
        if (preferred?.isAlive == true && preferred.combatant.side == opposingSide(attacker.combatant.side)) {
            return preferredTargetId
        }
        return if (allowFallback) opposingLivingTargets(state, attacker).firstOrNull() else null
    }

    private fun resolveValidAllyTarget(
        state: CombatState,
        attacker: CombatantState,
        preferredTargetId: String,
        allowFallback: Boolean
    ): String? {
        val preferred = state.combatants[preferredTargetId]
        if (preferred?.isAlive == true && preferred.combatant.side == attacker.combatant.side) {
            return preferredTargetId
        }
        if (!allowFallback) return null
        if (attacker.isAlive) return attacker.combatant.id
        return state.turnOrder.asSequence()
            .map { it.combatantId }
            .mapNotNull(state.combatants::get)
            .filter { it.combatant.side == attacker.combatant.side && it.isAlive }
            .map { it.combatant.id }
            .firstOrNull()
    }

    private fun targetLockCritBonus(target: CombatantState): Double =
        if (target.hasStatus(TARGET_LOCK_STATUS_ID)) GHOST_TARGET_LOCK_CRIT_BONUS else 0.0

    private fun CombatantState.hasStatus(statusId: String): Boolean =
        statusEffects.any { it.id.equals(statusId, ignoreCase = true) && it.stacks > 0 }

    private fun CombatantState.hasBlockingStatus(): Boolean =
        statusEffects.any { effect ->
            effect.stacks > 0 && BLOCKING_STATUS_IDS.any { it.equals(effect.id, ignoreCase = true) }
        }

    private fun CombatState.consumeTargetLockIfPresent(targetId: String): CombatState {
        val target = combatants[targetId] ?: return this
        val statuses = target.statusEffects.toMutableList()
        val index = statuses.indexOfFirst { it.id.equals(TARGET_LOCK_STATUS_ID, ignoreCase = true) }
        if (index < 0) return this
        val existing = statuses[index]
        val remainingStacks = (existing.stacks - 1).coerceAtLeast(0)
        if (remainingStacks <= 0) {
            statuses.removeAt(index)
        } else {
            statuses[index] = existing.copy(stacks = remainingStacks)
        }
        return copy(
            combatants = combatants + (targetId to target.copy(statusEffects = statuses))
        )
    }

    private fun CombatState.consumeForceCritIfPresent(targetId: String): CombatState {
        val target = combatants[targetId] ?: return this
        val statuses = target.statusEffects.toMutableList()
        val index = statuses.indexOfFirst { status ->
            statusRegistry.definition(status.id)?.forceCrit == true
        }
        if (index < 0) return this
        val existing = statuses[index]
        val remainingStacks = (existing.stacks - 1).coerceAtLeast(0)
        if (remainingStacks <= 0) {
            statuses.removeAt(index)
        } else {
            statuses[index] = existing.copy(stacks = remainingStacks)
        }
        return copy(
            combatants = combatants + (targetId to target.copy(statusEffects = statuses))
        )
    }

    private fun applyTargetLock(
        state: CombatState,
        targetId: String,
        duration: Int,
        stacks: Int
    ): CombatState {
        val target = state.combatants[targetId] ?: return state
        val resolvedDuration = duration.coerceAtLeast(1)
        val resolvedStacks = stacks.coerceAtLeast(1)
        val updatedStatuses = target.statusEffects.toMutableList()
        val index = updatedStatuses.indexOfFirst { it.id.equals(TARGET_LOCK_STATUS_ID, ignoreCase = true) }
        val newStatus = StatusEffect(
            id = TARGET_LOCK_STATUS_ID,
            remainingTurns = resolvedDuration,
            stacks = resolvedStacks
        )
        if (index >= 0) {
            updatedStatuses[index] = newStatus
        } else {
            updatedStatuses.add(newStatus)
        }
        val updatedState = state.copy(
            combatants = state.combatants + (targetId to target.copy(statusEffects = updatedStatuses))
        )
        val logEntry = CombatLogEntry.StatusApplied(
            turn = state.round,
            targetId = targetId,
            statusId = TARGET_LOCK_STATUS_ID,
            stacks = resolvedStacks
        )
        return updatedState.copy(log = updatedState.log + logEntry)
    }

    private fun scaleDamage(baseDamage: Int, multiplier: Double): Int {
        if (baseDamage <= 0) return 0
        val clamped = multiplier.coerceAtLeast(0.0)
        if (clamped == 0.0) return 0
        return (baseDamage * clamped).roundToInt().coerceAtLeast(1)
    }

    private fun processSkillUse(
        state: CombatState,
        action: CombatAction.SkillUse
    ): CombatState {
        val attackerId = action.actorId
        val attackerState = state.combatants[attackerId] ?: return state
        
        val isJammed = attackerState.statusEffects.any { status ->
            statusRegistry.definition(status.id)?.blockSkills == true
        }
        if (isJammed) {
            return state.copy(
                log = state.log + CombatLogEntry.TurnSkipped(
                    turn = state.round,
                    actorId = attackerId,
                    reason = "is jammed"
                )
            )
        }

        val skill = requireNotNull(skillLookup(action.skillId))
        val payment = if (attackerState.combatant.side == CombatSide.PLAYER)
            SkillEconomy.resolve(skill, attackerState.momentum, CombatPlaytestBridge.isOpMode) else null
        val momentumSpent = payment?.spent ?: 0
        val momentumMultiplier = payment?.multiplier ?: 1.0
        val forceCrit = payment?.criticalOnHit == true
        val cooldown = payment?.cooldown ?: skill.cooldown
        // The end-of-turn tick immediately consumes the extra turn.
        val updatedAttacker = attackerState.copy(
            activeCooldowns = if (cooldown > 0) attackerState.activeCooldowns + (skill.id to cooldown + 1)
                else attackerState.activeCooldowns - skill.id,
            momentum = payment?.remaining ?: attackerState.momentum
        )
        val stateWithCooldown = state.copy(combatants = state.combatants + (attackerId to updatedAttacker))

        val freshAttackerState = stateWithCooldown.combatants[attackerId] ?: attackerState

        var working = stateWithCooldown
        val talentSupport = if (skill.id == SkillEconomy.CONSTRUCT || skill.id in explicitStatusSkillIds) {
            TalentEffects.supportSkill(state, working, action, engine)
        } else null
        if (talentSupport != null) {
            working = talentSupport
        } else {
            val weaponElement = freshAttackerState.combatant.weapon?.attack?.element
                .takeIf { freshAttackerState.combatant.side == CombatSide.PLAYER }
            val effectiveElement = CombatElements.forSkill(skill, weaponElement)
            val explicitTargets = action.targetIds
            val mode = when {
                CombatElements.isHealing(skill) -> SkillMode.Heal(
                    scaleDamage(resolveSkillHeal(freshAttackerState, skill), momentumMultiplier)
                )
                else -> SkillMode.Damage(
                    baseDamage = scaleDamage(
                        scaleDamage(
                            resolveSkillDamage(freshAttackerState, skill),
                            conditionalPayoffMultiplier(skill, working, explicitTargets)
                        ),
                        momentumMultiplier
                    ),
                    element = effectiveElement
                )
            }

            val struckTargets = mutableListOf<String>()
            // Weapon payloads require HP loss. Only an explicit evade prevents hard control.
            val missedTargets = mutableSetOf<String>()
            working = when (mode) {
                is SkillMode.Heal -> applyHealing(
                    state = working,
                    sourceId = attackerId,
                    explicitTargets = explicitTargets,
                    healMode = mode,
                    momentumSpent = momentumSpent
                )
                is SkillMode.Damage -> {
                    if (mode.baseDamage <= 0) {
                        working
                    } else {
                        val resolvedTargets = actionTargets(
                            state = working,
                            attacker = freshAttackerState,
                            explicitTargets = explicitTargets,
                            targeting = Targeting.ENEMY
                        )
                        val guardBreak = skill?.combatTags.orEmpty().any { tag ->
                            tag.equals("guard_break", ignoreCase = true)
                        }
                        val prepared = if (guardBreak) {
                            applyGuardBreak(working, resolvedTargets)
                        } else {
                            working
                        }
                        applyDamage(
                            state = prepared,
                            attackerId = attackerId,
                            explicitTargets = resolvedTargets,
                            damageMode = mode,
                            forceCrit = forceCrit,
                            momentumSpent = momentumSpent,
                            skillId = skill.id,
                            struckTargets = struckTargets,
                            missedTargets = missedTargets,
                            braced = action.braced
                        )
                    }
                }
            }

            val statusDescriptors = statusesForSkill(
                skill = skill,
                attackerId = attackerId,
                state = working,
                attackerState = freshAttackerState,
                explicitTargets = explicitTargets
            )
            statusDescriptors.forEach { descriptor ->
                working = applyStatusEffects(
                    working,
                    descriptor.sourceId,
                    descriptor.targets,
                    descriptor.definition,
                    skill.id,
                    missedTargets
                )
            }
            if (freshAttackerState.combatant.side == CombatSide.PLAYER) {
                working = applyWeaponPayload(
                    working, freshAttackerState, struckTargets, statusDescriptors.map { it.definition.id }.toSet()
                )
            }
        }

        return TalentEffects.afterSkill(state, working, action, engine)
    }

    private fun applyGuardBreak(
        state: CombatState,
        targetIds: List<String>
    ): CombatState {
        if (targetIds.isEmpty()) return state
        var working = state
        targetIds.forEach { targetId ->
            val target = working.combatants[targetId] ?: return@forEach
            if (!target.isAlive) return@forEach
            if (!target.hasBlockingStatus()) return@forEach
            working = working.removeStatus(targetId, "invulnerable")
            working = working.removeStatus(targetId, "guard")
            working = working.removeStatus(targetId, "defend")
            working = working.removeStatus(targetId, "shield")
        }
        return working
    }

    private fun CombatState.removeStatus(
        targetId: String,
        statusId: String
    ): CombatState {
        val target = combatants[targetId] ?: return this
        val statuses = target.statusEffects.toMutableList()
        val index = statuses.indexOfFirst { it.id.equals(statusId, ignoreCase = true) }
        if (index < 0) return this
        statuses.removeAt(index)
        return copy(
            combatants = combatants + (targetId to target.copy(statusEffects = statuses))
        )
    }

    private fun processItemUse(
        state: CombatState,
        action: CombatAction.ItemUse
    ): CombatState {
        val itemResult = consumeItem?.invoke(action.itemId) ?: return state
        return when (itemResult) {
            is ItemUseResult.None -> state
            is ItemUseResult.Restore -> applyItemRestore(state, action, itemResult)
            is ItemUseResult.Damage -> applyItemDamage(state, action, itemResult)
            is ItemUseResult.Buff -> applyItemBuff(state, action, itemResult)
            is ItemUseResult.LearnSchematic -> state // handled outside combat
        }
    }

    private fun processSnackUse(
        state: CombatState,
        action: CombatAction.SnackUse
    ): CombatState {
        val actor = state.combatants[action.actorId] ?: return state
        if (actor.snackCooldown > 0) return state

        val item = itemLookup?.invoke(action.snackItemId) ?: return state
        val effect = item.effect ?: return state
        val hasDamage = (effect.damage ?: 0) > 0
        val hasRestore = (effect.restoreHp ?: 0) > 0
        val hasBuff = effect.singleBuff != null || !effect.buffs.isNullOrEmpty()

        // Set snackCooldown + 1 because tickEndOfTurn will immediately decrement it by 1 at the end of the turn.
        val rawCooldown = effect.cooldown?.coerceAtLeast(0) ?: DEFAULT_SNACK_COOLDOWN
        val reducedCooldown = (rawCooldown - AccessoryPassives.snackCooldownReduction(actor)).coerceAtLeast(2)
        val baseCooldown = if (rawCooldown <= 2) rawCooldown else reducedCooldown
        val updatedActor = actor.copy(snackCooldown = baseCooldown + 1)
        val stateWithCooldown = state.copy(combatants = state.combatants + (action.actorId to updatedActor))

        val targetType = effect.target?.trim()?.lowercase()
        val resolvedTargetId = if (targetType == "ally" || targetType == "enemy" || (hasDamage && targetType != "self")) {
            action.targetId ?: action.actorId
        } else {
            action.actorId
        }

        val proxy = CombatAction.ItemUse(
            actorId = action.actorId,
            itemId = item.id,
            targetId = resolvedTargetId
        )
        val buffs = buildList {
            effect.singleBuff?.let { add(it) }
            effect.buffs?.let { addAll(it) }
        }
        val result = when {
            hasRestore -> ItemUseResult.Restore(
                item = item,
                hp = effect.restoreHp ?: 0,
                buffs = buffs
            )
            hasDamage -> ItemUseResult.Damage(
                item = item,
                amount = effect.damage ?: 0
            )
            hasBuff -> ItemUseResult.Buff(item = item, buffs = buffs)
            else -> ItemUseResult.None(item)
        }
        return when (result) {
            is ItemUseResult.None -> stateWithCooldown
            is ItemUseResult.Restore -> applyItemRestore(stateWithCooldown, proxy, result)
            is ItemUseResult.Damage -> applyItemDamage(stateWithCooldown, proxy, result)
            is ItemUseResult.Buff -> applyItemBuff(stateWithCooldown, proxy, result)
            is ItemUseResult.LearnSchematic -> stateWithCooldown
        }
    }

    private fun processDefend(
        state: CombatState,
        action: CombatAction.Defend
    ): CombatState {
        val buff = BuffEffect(stat = "defense", value = DEFEND_BONUS, duration = DEFEND_DURATION)
        val buffs = if (NovaWeaponUpgrades.hasSmokeGuard(state.combatants[action.actorId])) {
            listOf(buff, BuffEffect("evasion", NovaWeaponUpgrades.SMOKE_EVASION, NovaWeaponUpgrades.SMOKE_TURNS))
        } else listOf(buff)
        var working = engine.applyBuffs(state, action.actorId, buffs)
        working = engine.applyStatus(
            working,
            targetId = action.actorId,
            statusId = DEFEND_STATUS_ID,
            duration = DEFEND_DURATION,
            stacks = 1
        )
        return AccessoryPassives.onDefend(working, action.actorId)
    }

    private fun processFlee(state: CombatState): CombatState {
        val outcome = CombatOutcome.Retreat
        val logEntry = CombatLogEntry.Outcome(turn = state.round, result = outcome)
        return state.copy(
            outcome = outcome,
            log = state.log + logEntry
        )
    }

    private fun applyHealing(
        state: CombatState,
        sourceId: String,
        explicitTargets: List<String>,
        healMode: SkillMode.Heal,
        momentumSpent: Int = 0
    ): CombatState {
        if (healMode.amount <= 0) return state
        val source = state.combatants[sourceId]
        var working = state
        val targets = actionTargets(working, source, explicitTargets, Targeting.SELF)
        targets.forEach { targetId ->
            val target = working.combatants[targetId] ?: return@forEach
            // Healing skills cannot revive or restore the opposing side, even with stale explicit targets.
            if (!target.isAlive || target.combatant.side != source?.combatant?.side) return@forEach
            working = engine.applyHeal(
                state = working,
                sourceId = sourceId,
                targetId = targetId,
                amount = healMode.amount,
                momentumSpent = momentumSpent
            )
        }
        return working
    }

    private fun applyDirectHit(
        state: CombatState, attackerId: String, targetId: String, outgoing: Int, element: String?,
        critical: Boolean, brokenBonus: Boolean, momentumSpent: Int = 0,
        skillId: String? = null, minimum: Int = 0, itemDamage: Boolean = false, braced: Boolean = false
    ): CombatState {
        val attacker = state.combatants[attackerId] ?: return state
        val target = state.combatants[targetId] ?: return state
        val bypassShield = state.authored.wedgedShield == targetId && attacker.combatant.side == CombatSide.PLAYER
        fun resolved(base: Int, ignoreStatus: String? = null): Int {
            val raw = engine.calculateDamage(attacker, target, base, element)
            val critMult = CombatFormulas.CRIT_DAMAGE_MULT + AccessoryPassives.critDamageMultiplier(attacker)
            val crit = if (critical) (raw * critMult).roundToInt().coerceAtLeast(1) else raw
            return adjustIncomingDamage(target, applyBrokenDamageBonus(crit, brokenBonus), element, attacker, ignoreStatus, bypassShield)
                .coerceAtLeast(minimum)
        }
        val skill = skillId?.let(skillLookup)
        val area = if (skill == null) {
            val attack = attacker.combatant.weapon?.attack
            attack != null && attack !is WeaponAttack.SingleTarget
        } else {
            skill.targeting?.startsWith("all_", ignoreCase = true) == true ||
                skill.combatTags.orEmpty().any { it.lowercase() in setOf("aoe", "burst", "multi") }
        }
        val physical = element == CombatElements.PHYSICAL
        val rend = skillId == null && !itemDamage && NovaWeaponUpgrades.canRend(attacker, target, statusRegistry)
        val multiplier = TalentEffects.hpMultiplier(attacker, target, skillId,
            skillId != null && skill?.targeting?.contains("all") != true)
        val hpBase = (outgoing * multiplier * (if (rend) 1 + NovaWeaponUpgrades.REND_PERCENT / 100.0 else 1.0)).roundToInt()
        val unbracedDamage = resolved(hpBase)
        val hpDamage = if (braced) (unbracedDamage / 2).coerceAtLeast(minimum) else unbracedDamage
        // The powered shield grounds the pair's Shock during lock-on. HP weakness
        // still applies, while Stability takes a normal hit instead of a double hit.
        val grounded = (skillId == null || skillId == WardenLockOn.TETHER || skillId == WardenLockOn.SHATTER) &&
            element == "shock" && WardenLockOn.active(state, targetId)
        val stabilityBase = when {
            grounded -> resolved(outgoing) / 2
            targetId == "the_beast" && target.hasStatus("sector9_exposed") -> resolved(outgoing) * 2
            // The moving iris and the Guardian's aligned joints amplify the prism.
            skillId == "orion_prism_lance" && state.authored.preparations[targetId]?.skillId in
                setOf("sector9_orb_beam", "relic_strike") -> resolved(outgoing) * 2
            else -> resolved(outgoing)
        }
        val opposed = (target.combatant.side == CombatSide.ENEMY) != (attacker.combatant.side == CombatSide.ENEMY)
        val guardDamagePrevented = if (opposed && target.hasStatus(DEFEND_STATUS_ID)) {
            (resolved(hpBase, DEFEND_STATUS_ID) - unbracedDamage).coerceAtLeast(0)
        } else 0
        val bonus = if (hpDamage > 0 && physical && !area && opposed && !itemDamage) ModPassives.storedGuardDamage(attacker) else 0
        var result = engine.applyDamage(state, attackerId, targetId, hpDamage, element, critical, brokenBonus,
            momentumSpent, stabilityBase, TalentEffects.stabilityMultiplier(attacker, skillId, target, physical), bonus,
            braceDamagePrevented = unbracedDamage - hpDamage, guardDamagePrevented = guardDamagePrevented)
        if (rend && (result.combatants[targetId]?.hp ?: target.hp) < target.hp) {
            result = result.copy(log = result.log + CombatLogEntry.PassiveTriggered(
                state.round, attackerId, "Rend Round", "+${NovaWeaponUpgrades.REND_PERCENT}% HP damage to ${target.combatant.name}."))
        }
        if (bonus > 0) result = ModPassives.spendGuardDamage(result, attackerId, bonus)
        if (opposed && ModPassives.GRAVITON_MATRIX in target.combatant.modPassives &&
            target.hasStatus(DEFEND_STATUS_ID) && ModPassives.GRAVITON_MATRIX !in target.talentTriggers) {
            result = ModPassives.bankGuardDamage(result, target, resolved(hpBase, DEFEND_STATUS_ID) - unbracedDamage)
        }
        val shield = target.statusEffects.firstOrNull { it.id == "shield" && it.sourceId != null }
        if (opposed && shield != null && resolved(hpBase, "shield") > unbracedDamage) {
            result = ModPassives.shieldReducedHit(result, shield, targetId)
        }
        if (hpDamage > 0 && critical && opposed && !itemDamage) {
            result = ModPassives.triggerDamageTicks(result, attackerId, targetId, engine)
        }
        val energy = element != null && element != CombatElements.PHYSICAL
        val ranged = if (skill != null) skill.scaling.equals("focus", true)
            else attacker.combatant.weapon?.weaponType?.lowercase() in setOf("pistol", "rifle", "gun", "ranged")
        val reflect = target.statusEffects.maxOfOrNull { statusRegistry.definition(it.id)?.reflectSingleEnergy ?: 0.0 } ?: 0.0
        if (hpDamage > 0 && energy && ranged && !area && reflect > 0 && attacker.combatant.side != target.combatant.side) {
            val rebound = (hpDamage * reflect.coerceIn(0.0, 1.0)).roundToInt()
                .coerceIn(1, (attacker.combatant.stats.maxHp / 4).coerceAtLeast(1))
            result = engine.applyDamage(result, targetId, attackerId, rebound, element, isReflected = true)
        }
        return result
    }

    private fun applyDamage(
        state: CombatState,
        attackerId: String,
        explicitTargets: List<String>,
        damageMode: SkillMode.Damage,
        forceCrit: Boolean = false,
        momentumSpent: Int = 0,
        skillId: String? = null,
        struckTargets: MutableList<String>? = null,
        missedTargets: MutableSet<String>? = null,
        braced: Boolean = false
    ): CombatState {
        var working = state
        val attacker = working.combatants[attackerId]
        val targets = actionTargets(working, attacker, explicitTargets, Targeting.ENEMY)
        targets.forEach { targetId ->
            val currentAttacker = working.combatants[attackerId] ?: return@forEach
            val targetState = working.combatants[targetId] ?: return@forEach
            val outgoing = adjustOutgoingDamage(currentAttacker, damageMode.baseDamage)
            val hadTargetLock = skillId != null && targetState.hasStatus(TARGET_LOCK_STATUS_ID)
            var isCrit = forceCrit || targetState.statusEffects.any { status ->
                statusRegistry.definition(status.id)?.forceCrit == true
            }
            if (skillId != null) {
                val forcedHit = forcePhysicalHit(attackerId, targetId)
                val opFriendly = CombatPlaytestBridge.isOpMode &&
                    (currentAttacker.combatant.side == CombatSide.PLAYER || currentAttacker.combatant.side == CombatSide.ALLY)
                if (opFriendly) {
                    isCrit = true
                } else if (!forcedHit) {
                    val targetImmobilized = targetState.breakTurns > 0 ||
                        targetState.statusEffects.any { it.id.lowercase() in setOf("stun", "stagger", "freeze") }
                    val attackerImpaired = currentAttacker.totalBuffValue("accuracy") < 0 ||
                        currentAttacker.statusEffects.any { status ->
                            (statusRegistry.definition(status.id)?.accuracyMultiplier ?: 1.0) < 1.0
                        }
                    val targetEvasionBoosted = targetState.totalBuffValue("evasion") > 0 ||
                        targetState.combatant.stats.evasionBonus > 0.0
                    if (skillId == "gh0st_headshot" || attackerImpaired || (targetEvasionBoosted && !targetImmobilized)) {
                        val effectiveEvasion = if (targetImmobilized) 0.0 else targetState.evasionRating()
                        val hitChance = (currentAttacker.accuracyRating() - effectiveEvasion)
                            .coerceIn(MIN_HIT_CHANCE, MAX_HIT_CHANCE)
                        if (random.nextDouble(0.0, 100.0) > hitChance) {
                            missedTargets?.add(targetId)
                            working = working.logMiss(attackerId, targetId, momentumSpent)
                            return@forEach
                        }
                    }
                    val steadyAimBonus = when {
                        com.example.starborn.domain.leveling.CrewBuildPrototype.STEADY_AIM !in currentAttacker.combatant.talents -> 0.0
                        skillId == "gh0st_headshot" -> 10.0
                        else -> 5.0
                    }
                    val bonus = steadyAimBonus +
                        targetLockCritBonus(targetState) +
                        AccessoryPassives.critChanceBonus(currentAttacker, targetState)
                    isCrit = isCrit || random.nextDouble(0.0, 100.0) <= (currentAttacker.critChance() + bonus).coerceIn(0.0, 100.0)
                } else if (skillId == "gh0st_headshot" && skillId in explicitStatusSkillIds) {
                    val bonus = (if (com.example.starborn.domain.leveling.CrewBuildPrototype.STEADY_AIM in currentAttacker.combatant.talents) 10.0 else 0.0) +
                        AccessoryPassives.critChanceBonus(currentAttacker, targetState)
                    isCrit = isCrit || random.nextDouble(0.0, 100.0) <= (currentAttacker.critChance() + bonus).coerceIn(0.0, 100.0)
                }
            }
            val brokenBonus = qualifiesForBrokenDamageBonus(currentAttacker, targetState)
            val minimum = if (outgoing > 0 && !targetState.hasBlockingStatus()) 1 else 0
            val previousHp = targetState.hp
            val element = if (skillId != null && ModPassives.CRYO_BYPASS in currentAttacker.combatant.modPassives &&
                targetState.hasStatus("brittle")) {
                CombatElements.forSkill(skillLookup(skillId), weaponElement = damageMode.element, preservePhysical = true)
            } else damageMode.element
            working = applyDirectHit(working, attackerId, targetId, outgoing, element,
                isCrit, brokenBonus, momentumSpent, skillId, minimum, itemDamage = skillId == null,
                braced = braced && targetState.combatant.side != CombatSide.ENEMY)
            val finalDamage = previousHp - (working.combatants[targetId]?.hp ?: previousHp)
            if (finalDamage > 0) {
                struckTargets?.add(targetId)
                working = working.consumeForceCritIfPresent(targetId)
                if (hadTargetLock) {
                    working = working.consumeTargetLockIfPresent(targetId)
                }
            }
        }
        return working
    }

    private fun applyStatusEffects(
        state: CombatState,
        sourceId: String,
        explicitTargets: List<String>,
        descriptor: StatusDescriptor,
        skillId: String,
        missedTargets: Set<String>
    ): CombatState {
        var working = state
        val source = working.combatants[sourceId]
        val targets = actionTargets(working, source, explicitTargets, descriptor.targeting.toTargeting())
        targets.forEach { targetId ->
            val crew = com.example.starborn.domain.leveling.CrewBuildPrototype
            // Route Tether into the shield relay instead of canceling the lock on
            // the first hit. Other interrupts and unshielded Tethers still work.
            if (skillId == WardenLockOn.TETHER && descriptor.id == "short" &&
                WardenLockOn.active(working, targetId)) return@forEach
            val targetCombatant = working.combatants[targetId]
            val hostileStatus = source != null && targetCombatant != null &&
                (source.combatant.side == CombatSide.ENEMY) != (targetCombatant.combatant.side == CombatSide.ENEMY)
            if (hostileStatus && descriptor.id == "short" &&
                (targetCombatant?.combatant?.resistances?.shock ?: 0) >= 50) return@forEach
            val freshWeak = descriptor.id == "weak" && working.combatants[targetId]?.statusEffects?.none { it.id == "weak" } == true
            val baseDuration = if (skillId == crew.DISARM_SKILL && descriptor.id == "weak") 2 else descriptor.duration
            val duration = if (freshWeak && crew.STEADY_FIELD in source?.combatant?.talents.orEmpty()) (baseDuration + 1).coerceAtMost(3) else baseDuration
            working = engine.applyStatus(working, targetId, descriptor.id, duration, descriptor.stacks,
                sourceId = if (descriptor.id == "shield" || prototypeMode || skillId in explicitStatusSkillIds) sourceId else null,
                skillMissed = hostileStatus && targetId in missedTargets)
        }
        return working
    }

    private fun applyItemRestore(
        state: CombatState,
        action: CombatAction.ItemUse,
        result: ItemUseResult.Restore
    ): CombatState {
        var working = state
        val targets = resolveTargetsForItem(
            state = state,
            action = action,
            fallback = itemSupportTargeting(result.item.effect?.target)
        )
        val cleanses = result.item.effect?.cleanses.orEmpty()
        val enemyActor = state.combatants[action.actorId]?.combatant?.side == CombatSide.ENEMY
        targets.forEach { targetId ->
            val target = working.combatants[targetId] ?: return@forEach
            if (cleanses.isNotEmpty() && (!target.isAlive || (target.combatant.side == CombatSide.ENEMY) != enemyActor)) {
                return@forEach
            }
            if (result.hp > 0) {
                working = engine.applyHeal(
                    state = working,
                    sourceId = action.actorId,
                    targetId = targetId,
                    amount = result.hp
                )
            }
            if (result.buffs.isNotEmpty()) {
                working = engine.applyBuffs(working, targetId, result.buffs, sourceId = action.actorId)
            }
            if (cleanses.isEmpty()) return@forEach
            val (removed, retained) = target.statusEffects.partition { it.id in cleanses }
            if (removed.isNotEmpty()) {
                val healed = working.combatants.getValue(targetId)
                working = working.copy(
                    combatants = working.combatants + (targetId to healed.copy(statusEffects = retained)),
                    log = working.log + removed.distinctBy { it.id }.map {
                        CombatLogEntry.StatusExpired(working.round, targetId, it.id, cleansed = true)
                    }
                )
            }
        }
        return working
    }

    private fun applyItemDamage(
        state: CombatState,
        action: CombatAction.ItemUse,
        result: ItemUseResult.Damage
    ): CombatState {
        val resolvedElement = CombatElements.normalize(result.item.effect?.damageType) ?: CombatElements.PHYSICAL
        val damageMode = SkillMode.Damage(
            baseDamage = result.amount.coerceAtLeast(1),
            element = resolvedElement
        )
        val targets = resolveTargetsForItem(
            state = state,
            action = action,
            fallback = itemOffenseTargeting(result.item.effect?.target)
        )
        val prepared = if (result.item.id.equals("pulse_grenade", ignoreCase = true)) {
            applyGuardBreak(state, targets)
        } else {
            state
        }
        return applyDamage(
            state = prepared,
            attackerId = action.actorId,
            explicitTargets = targets,
            damageMode = damageMode
        )
    }

    private fun applyItemBuff(
        state: CombatState,
        action: CombatAction.ItemUse,
        result: ItemUseResult.Buff
    ): CombatState {
        val targets = resolveTargetsForItem(
            state = state,
            action = action,
            fallback = itemSupportTargeting(result.item.effect?.target)
        )
        var working = state
        targets.forEach { targetId ->
            working = engine.applyBuffs(
                state = working,
                targetId = targetId,
                buffs = result.buffs,
                sourceId = action.actorId
            )
        }
        return working
    }

    private fun resolveTargetsForItem(
        state: CombatState,
        action: CombatAction.ItemUse,
        fallback: Targeting
    ): List<String> {
        val actorState = state.combatants[action.actorId]
        // Party-wide support items keep their authored scope even when the UI
        // supplies the acting/selected character as a target.
        val explicit = if (fallback == Targeting.ALLY) emptyList() else listOfNotNull(action.targetId)
        return actionTargets(state, actorState, explicit, fallback)
    }

    private fun itemOffenseTargeting(target: String?): Targeting =
        when (target?.trim()?.lowercase()) {
            "enemy_group", "all_enemies" -> Targeting.ENEMY
            else -> Targeting.ENEMY
        }

    private fun itemSupportTargeting(target: String?): Targeting =
        when (target?.trim()?.lowercase()) {
            "party", "all_allies" -> Targeting.ALLY
            else -> Targeting.SELF
        }

    private fun actionTargets(
        state: CombatState,
        attacker: CombatantState?,
        explicitTargets: List<String>,
        targeting: Targeting
    ): List<String> {
        if (explicitTargets.isNotEmpty()) return explicitTargets
        attacker ?: return emptyList()
        return when (targeting) {
            Targeting.ENEMY -> state.turnOrder.asSequence()
                .mapNotNull { state.combatants[it.combatantId] }
                .filter { it.combatant.side == opposingSide(attacker.combatant.side) && it.isAlive }
                .map { it.combatant.id }
                .toList()
            Targeting.ALLY -> state.turnOrder.asSequence()
                .mapNotNull { state.combatants[it.combatantId] }
                .filter { it.combatant.side == attacker.combatant.side && it.isAlive }
                .map { it.combatant.id }
                .toList()
            Targeting.SELF -> listOf(attacker.combatant.id)
        }
    }

    private fun CombatState.logMiss(
        attackerId: String,
        targetId: String,
        momentumSpent: Int = 0
    ): CombatState = copy(
        log = log + CombatLogEntry.Damage(
            turn = round,
            sourceId = attackerId,
            targetId = targetId,
            amount = 0,
            element = "miss",
            momentumSpent = momentumSpent,
            critical = false
        )
    )

    private fun rollPhysicalHit(
        attacker: CombatantState,
        target: CombatantState,
        critBonus: Double = 0.0
    ): HitRoll {
        if (CombatPlaytestBridge.isOpMode && (attacker.combatant.side == CombatSide.PLAYER || attacker.combatant.side == CombatSide.ALLY)) {
            return HitRoll.Hit(9999, critical = true)
        }
        val hitChance = (attacker.accuracyRating() - target.evasionRating())
            .coerceIn(MIN_HIT_CHANCE, MAX_HIT_CHANCE)
        val roll = random.nextDouble(0.0, 100.0)
        if (roll > hitChance) return HitRoll.Miss
        val baseDamage = basePhysicalDamage(attacker, target)
        val critRoll = random.nextDouble(0.0, 100.0)
        val steadyAimBasicBonus = if (com.example.starborn.domain.leveling.CrewBuildPrototype.STEADY_AIM in attacker.combatant.talents) 5.0 else 0.0
        val critChance = (attacker.critChance() + critBonus + steadyAimBasicBonus + AccessoryPassives.critChanceBonus(attacker, target)).coerceIn(0.0, 100.0)
        
        val forceCrit = target.statusEffects.any { status ->
            statusRegistry.definition(status.id)?.forceCrit == true
        }
        val critical = forceCrit || (critRoll <= critChance)
        
        return HitRoll.Hit(baseDamage, critical)
    }

    private fun basePhysicalDamage(
        attacker: CombatantState,
        target: CombatantState
    ): Int {
        val attack = CombatFormulas.attackPower(attacker.effectiveStat("strength"))
        val defense = (CombatFormulas.defensePower(target.effectiveStat("vitality")) *
            defenseMultiplier(target)).roundToInt()
        val variance = random.nextInt(PHYSICAL_VARIANCE_MIN, PHYSICAL_VARIANCE_MAX + 1)
        val weaponDamage = rollWeaponDamage(attacker)
        val unarmedBonus = if (attacker.combatant.weapon == null && attacker.combatant.side != CombatSide.ENEMY) {
            kotlin.math.max(3, attacker.effectiveStat("strength"))
        } else {
            0
        }
        return (attack + weaponDamage + unarmedBonus + variance - (defense / 2)).coerceAtLeast(1)
    }

    private fun rollWeaponDamage(attacker: CombatantState): Int {
        val weapon = attacker.combatant.weapon ?: return 0
        val min = weapon.minDamage.coerceAtLeast(0)
        val max = weapon.maxDamage.coerceAtLeast(min)
        if (max <= 0) return 0
        return random.nextInt(min, max + 1)
    }

    private fun defenseMultiplier(target: CombatantState): Double = target.statusEffects.fold(1.0) { total, status ->
        total * (statusRegistry.definition(status.id)?.defenseMultiplier ?: 1.0).coerceAtLeast(0.0)
    }

    private fun CombatantState.accuracyRating(): Double {
        val multiplier = statusEffects.fold(1.0) { value, status ->
            value * (statusRegistry.definition(status.id)?.accuracyMultiplier ?: 1.0)
        }
        return CombatFormulas.accuracyRating(
            effectiveStat("focus"), combatant.stats.accuracyBonus + totalBuffValue("accuracy"), multiplier
        )
    }

    private fun CombatantState.evasionRating(): Double = CombatFormulas.evasionRating(
        effectiveStat("agility"), combatant.stats.evasionBonus + totalBuffValue("evasion")
    )

    private fun CombatantState.critChance(): Double {
        val buffs = totalBuffValue("crit_rate")
        val maxHp = combatant.stats.maxHp.toLong().coerceAtLeast(1L)
        val passiveCritBonus = (if (com.example.starborn.domain.leveling.CrewBuildPrototype.CORPORATE_INSIGHT in combatant.talents && hp.toLong() * 2 > maxHp) 10.0 else 0.0) +
            (if (com.example.starborn.domain.leveling.CrewBuildPrototype.NOVA_LEGACY in combatant.talents && hp.toLong() * 2 < maxHp) 15.0 else 0.0)
        return CombatFormulas.critRating(effectiveStat("focus"), effectiveStat("luck"),
            combatant.stats.critBonus + buffs + passiveCritBonus)
    }

    private fun opposingSide(side: CombatSide): CombatSide =
        when (side) {
            CombatSide.PLAYER, CombatSide.ALLY -> CombatSide.ENEMY
            CombatSide.ENEMY -> CombatSide.PLAYER
        }

    private fun resolveSkillDamage(
        attacker: CombatantState,
        skill: Skill
    ): Int {
        val statValue = when (skill.scaling?.lowercase()) {
            "atk", "attack", "str", "strength" -> attacker.effectiveStat("strength")
            "agi", "agility" -> attacker.effectiveStat("agility")
            "speed", "spd" -> attacker.effectiveStat("speed")
            "focus", "psi", "int" -> attacker.effectiveStat("focus")
            "vit", "vitality", "def" -> attacker.effectiveStat("vitality")
            "luck", "lck" -> attacker.effectiveStat("luck")
            else -> attacker.effectiveStat("strength")
        }
        val attackPower = CombatFormulas.attackPower(statValue).coerceAtLeast(statValue)
        val weaponDmg = rollWeaponDamage(attacker)
        val base = (attackPower + weaponDmg).coerceAtLeast(1)
        val multiplier = skill.basePower.coerceAtLeast(0) / 100.0
        val potency = CombatFormulas.skillPotencyMultiplier(attacker.effectiveStat("focus"))
        return (base * multiplier * potency).roundToInt().coerceAtLeast(if (skill.basePower > 0) 1 else 0)
    }

    private fun conditionalPayoffMultiplier(
        skill: Skill,
        state: CombatState,
        targetIds: List<String>
    ): Double {
        val targets = targetIds.mapNotNull(state.combatants::get)
        val targetStatuses = targets
            .flatMap { it.statusEffects }
            .map { it.id.lowercase() }
            .toSet()
        val anyBroken = targets.any { it.breakTurns > 0 }
        return when {
            "bonus_if_target_staggered" in skill.conditions.orEmpty() && (targetStatuses.any { it == "stun" || it == "stagger" } || anyBroken) -> 1.65
            "bonus_if_target_stunned" in skill.conditions.orEmpty() && targetStatuses.any { it == "stun" || it == "stagger" } -> 1.65
            else -> 1.0
        }
    }

    private fun resolveSkillHeal(attacker: CombatantState, skill: Skill): Int {
        val base = skill.basePower.coerceAtLeast(0)
        if (base <= 0) return 0
        val potency = CombatFormulas.skillPotencyMultiplier(attacker.effectiveStat("focus"))
        return (base * potency).roundToInt().coerceAtLeast(1)
    }

    private fun statusesForSkill(
        skill: Skill,
        attackerId: String,
        state: CombatState,
        attackerState: CombatantState,
        explicitTargets: List<String>
    ): List<StatusApplication> {
        val definitions = LinkedHashMap<String, StatusDefinition>()
        skill.statusApplications.orEmpty().forEach { id ->
            statusRegistry.definition(id)?.let { definitions.putIfAbsent(it.id, it) }
        }
        skill.combatTags.orEmpty()
            .filter { skill.id !in explicitStatusSkillIds && it.lowercase() !in ELEMENT_TAGS }
            .forEach { tag ->
                statusRegistry.definition(tag)?.let { definitions.putIfAbsent(it.id, it) }
            }
        if (definitions.isEmpty()) return emptyList()

        val enemyTargets = explicitTargets.ifEmpty {
            actionTargets(state, attackerState, emptyList(), Targeting.ENEMY)
        }
        val selfTarget = listOf(attackerId)
        val allyTargets = if (skill.targeting.equals("self", ignoreCase = true)) {
            selfTarget
        } else {
            actionTargets(state, attackerState, emptyList(), Targeting.ALLY)
        }

        return definitions.values.map { definition ->
            val targeting = definition.target.toStatusTargeting()
            val targets = when (targeting) {
                StatusTargeting.ENEMY -> enemyTargets.ifEmpty { enemyTargets }
                StatusTargeting.ALLY -> allyTargets.ifEmpty { selfTarget }
                StatusTargeting.SELF -> selfTarget
            }
            StatusApplication(
                sourceId = attackerId,
                targets = targets,
                definition = StatusDescriptor(
                    id = definition.id,
                    duration = definition.defaultDuration ?: DEFAULT_STATUS_DURATION,
                    stacks = 1,
                    targeting = targeting
                )
            )
        }
    }

    private data class StatusApplication(
        val sourceId: String,
        val targets: List<String>,
        val definition: StatusDescriptor
    )

    private fun String?.toStatusTargeting(): StatusTargeting = when (this?.lowercase()) {
        "ally", "allies" -> StatusTargeting.ALLY
        "self" -> StatusTargeting.SELF
        else -> StatusTargeting.ENEMY
    }

    private fun finalizeAction(
        processed: CombatState,
        rewardProvider: () -> CombatReward,
        actorId: String,
        beforeLogSize: Int,
        advance: Boolean = true
    ): CombatState {
        // Newly applied/refreshed self effects start counting on the next personal turn.
        val applied = processed.log.drop(beforeLogSize)
            .filterIsInstance<CombatLogEntry.StatusApplied>()
            .filter { it.targetId == actorId }.map { it.statusId }.toSet()
        val afterTick = engine.tickEndOfTurn(processed, actorId, applied)
        val withOutcome = engine.resolveOutcome(afterTick, rewardProvider)
        if (!advance || withOutcome.outcome != null) return withOutcome
        return engine.advance(withOutcome)
    }

    private fun appendWeaknessRewardIfNeeded(
        previous: CombatState,
        action: CombatAction,
        resolved: CombatState,
        beforeLogSize: Int
    ): CombatState {
        val actor = previous.combatants[action.actorId] ?: return resolved
        if (actor.combatant.side != CombatSide.PLAYER) return resolved
        val newEntries = resolved.log.drop(beforeLogSize)
        val triggered = newEntries.filterIsInstance<CombatLogEntry.Damage>()
            .any { it.sourceId == action.actorId && (it.isWeakness || it.isVantage) }
        if (!triggered) return resolved

        val actorInResolved = resolved.combatants[action.actorId] ?: return resolved
        val updatedCooldowns = actorInResolved.activeCooldowns.mapValues { (_, value) ->
            (value - 1).coerceAtLeast(0)
        }.filterValues { it > 0 }
        val updatedSnackCooldown = (actorInResolved.snackCooldown - 1).coerceAtLeast(0)
        val cooldownReductions = actorInResolved.activeCooldowns.mapNotNull { (skillId, fromTurns) ->
            val toTurns = (fromTurns - 1).coerceAtLeast(0)
            if (toTurns < fromTurns) {
                CooldownReduction(skillId = skillId, fromTurns = fromTurns, toTurns = toTurns)
            } else {
                null
            }
        }
        val snackCooldownReduced = updatedSnackCooldown < actorInResolved.snackCooldown
        val updatedActor = actorInResolved.copy(
            activeCooldowns = updatedCooldowns,
            snackCooldown = updatedSnackCooldown
        )

        return resolved.copy(
            combatants = resolved.combatants + (action.actorId to updatedActor),
            log = resolved.log + CombatLogEntry.WeaknessReward(
                turn = previous.round,
                actorId = action.actorId,
                cooldownReductions = cooldownReductions,
                snackCooldownFrom = actorInResolved.snackCooldown.takeIf { snackCooldownReduced },
                snackCooldownTo = updatedSnackCooldown.takeIf { snackCooldownReduced }
            )
        )
    }

    private fun skipReason(combatant: CombatantState): SkipInfo? {
        combatant.statusEffects.forEach { status ->
            val reason = statusRegistry.definition(status.id)?.skipReason
            if (!reason.isNullOrBlank()) {
                return SkipInfo(reason)
            }
        }
        return null
    }

    private fun adjustOutgoingDamage(attacker: CombatantState, baseDamage: Int): Int {
        if (attacker.statusEffects.isEmpty()) return baseDamage
        var multiplier = 1.0
        attacker.statusEffects.forEach { status ->
            statusRegistry.definition(status.id)?.outgoingMultiplier?.let { multiplier *= it }
        }
        val adjusted = (baseDamage * multiplier).roundToInt()
        return if (baseDamage <= 0) adjusted.coerceAtLeast(0) else adjusted.coerceAtLeast(1)
    }

    private fun adjustIncomingDamage(
        target: CombatantState,
        rawDamage: Int,
        element: String? = null,
        attacker: CombatantState? = null,
        ignoreStatus: String? = null,
        bypassShield: Boolean = false
    ): Int {
        if (rawDamage <= 0) return 0
        var result = rawDamage.toDouble()
        val pierce = AccessoryPassives.defensePierceFraction(attacker)
        var flatReduction = target.combatant.stats.flatDamageReduction + target.totalBuffValue("flat_defense")
        if (ignoreStatus == DEFEND_STATUS_ID) {
            val guardBuff = target.buffs.firstOrNull {
                it.effect.stat.equals("defense", true) && it.effect.value == DEFEND_BONUS && it.effect.duration == DEFEND_DURATION
            }
            flatReduction -= guardBuff?.effect?.value ?: 0
        }
        target.statusEffects.forEach { status ->
            if (status.id == ignoreStatus || (bypassShield && status.id == "shield")) return@forEach
            statusRegistry.definition(status.id)?.let { definition ->
                definition.incomingMultiplier?.let { mult ->
                    val effectiveMult = if (pierce > 0.0 && mult in 0.01..0.999) {
                        1.0 - (1.0 - mult) * (1.0 - pierce)
                    } else mult
                    result *= effectiveMult
                }
                if (element == CombatElements.PHYSICAL) {
                    definition.incomingMultiplierPhysical?.let { mult ->
                        val effectiveMult = if (pierce > 0.0 && mult in 0.01..0.999) {
                            1.0 - (1.0 - mult) * (1.0 - pierce)
                        } else mult
                        result *= effectiveMult
                    }
                }
                definition.flatDefenseBonus?.let { flatReduction += it }
            }
        }
        val effectiveReduction = if (pierce > 0.0 && flatReduction > 0) {
            (flatReduction * (1.0 - pierce)).roundToInt()
        } else {
            flatReduction
        }
        val adjusted = result.roundToInt() - effectiveReduction
        return adjusted.coerceAtLeast(0)
    }

    private fun CombatantState.totalBuffValue(stat: String): Int {
        val canonical = canonicalStatName(stat)
        return buffs.filter { matchesStat(it.effect.stat, canonical) }.sumOf { it.effect.value }
    }

    private fun CombatantState.effectiveStat(stat: String): Int {
        val canonical = canonicalStatName(stat)
        val base = when (canonical) {
            "strength" -> combatant.stats.strength
            "vitality" -> combatant.stats.vitality
            "agility" -> combatant.stats.agility
            "focus" -> combatant.stats.focus
            "luck" -> combatant.stats.luck
            "speed" -> combatant.stats.speed
            else -> 0
        }
        val bonus = totalBuffValue(canonical)
        return (base + bonus).coerceAtLeast(0)
    }

    private fun canonicalStatName(stat: String): String {
        val lower = stat.lowercase()
        STAT_ALIASES.entries.forEach { (canonical, aliases) ->
            if (lower == canonical || lower in aliases) return canonical
        }
        return lower
    }

    private fun matchesStat(candidate: String, canonical: String): Boolean {
        val normalized = canonicalStatName(candidate)
        return normalized == canonical
    }

    private fun applyBrokenDamageBonus(damage: Int, targetAlreadyBroken: Boolean): Int {
        if (!targetAlreadyBroken || damage <= 0) return damage
        return (damage * BROKEN_DAMAGE_MULTIPLIER).roundToInt().coerceAtLeast(1)
    }

    private fun qualifiesForBrokenDamageBonus(attacker: CombatantState, target: CombatantState): Boolean {
        val attackerIsFriendly = attacker.combatant.side == CombatSide.PLAYER ||
            attacker.combatant.side == CombatSide.ALLY
        return attackerIsFriendly && target.combatant.side == CombatSide.ENEMY && target.breakTurns > 0
    }

    private data class SkipInfo(val reason: String)

    private sealed interface SkillMode {
        data class Damage(val baseDamage: Int, val element: String) : SkillMode
        data class Heal(val amount: Int) : SkillMode
    }

    private enum class Targeting {
        ENEMY,
        ALLY,
        SELF
    }

    private data class StatusDescriptor(
        val id: String,
        val duration: Int,
        val stacks: Int = 1,
        val targeting: StatusTargeting = StatusTargeting.ENEMY
    )

    private enum class StatusTargeting {
        ENEMY,
        ALLY,
        SELF;

        fun toTargeting(): Targeting = when (this) {
            ENEMY -> Targeting.ENEMY
            ALLY -> Targeting.ALLY
            SELF -> Targeting.SELF
        }
    }

    private sealed interface HitRoll {
        val damage: Int
        val critical: Boolean

        data class Hit(
            override val damage: Int,
            override val critical: Boolean
        ) : HitRoll

        data object Miss : HitRoll {
            override val damage: Int = 0
            override val critical: Boolean = false
        }
    }

    private fun isSupportSkill(skill: Skill): Boolean {
        val tags = skill.combatTags.orEmpty()
        if (skill.type.equals("support", true) || skill.type.equals("heal", true)) return true
        if (tags.any { it.equals("support", true) || it.equals("heal", true) || it.equals("buff", true) }) return true
        if (skill.basePower <= 0 && skill.statusApplications.orEmpty().isNotEmpty()) return true
        return false
    }

    private fun checkSkillConditions(
        actorId: String,
        skill: Skill,
        state: CombatState,
        targetIds: List<String>? = null
    ): Boolean {
        val conditions = skill.conditions
        if (conditions.isNullOrEmpty()) return true

        val actorState = state.combatants[actorId] ?: return false

        return conditions.all { cond ->
            val trimmed = cond.trim().lowercase()
            when {
                trimmed.startsWith("hp_below_") -> {
                    val pct = trimmed.removePrefix("hp_below_").toIntOrNull() ?: 0
                    val maxHp = actorState.combatant.stats.maxHp
                    actorState.hp.toDouble() / maxHp * 100.0 < pct
                }
                trimmed.startsWith("hp_above_") -> {
                    val pct = trimmed.removePrefix("hp_above_").toIntOrNull() ?: 0
                    val maxHp = actorState.combatant.stats.maxHp
                    actorState.hp.toDouble() / maxHp * 100.0 > pct
                }
                trimmed.endsWith("_equipped") -> {
                    val weaponType = trimmed.removeSuffix("_equipped")
                    val equippedType = actorState.combatant.weapon?.weaponType?.lowercase()
                    equippedType == weaponType
                }
                trimmed == "target_stunned" -> {
                    val targets = if (targetIds != null && targetIds.isNotEmpty()) {
                        targetIds.mapNotNull { state.combatants[it] }
                    } else {
                        val actorSide = actorState.combatant.side
                        state.combatants.values.filter { it.isAlive &&
                            if (isSupportSkill(skill)) it.combatant.side == actorSide
                            else it.combatant.side != actorSide
                        }
                    }
                    targets.any { target ->
                        target.statusEffects.any { it.id.equals("stun", true) || it.id.equals("stagger", true) }
                    }
                }
                trimmed == "target_staggered" -> {
                    val targets = if (targetIds != null && targetIds.isNotEmpty()) {
                        targetIds.mapNotNull { state.combatants[it] }
                    } else {
                        val actorSide = actorState.combatant.side
                        state.combatants.values.filter { it.isAlive &&
                            if (isSupportSkill(skill)) it.combatant.side == actorSide
                            else it.combatant.side != actorSide
                        }
                    }
                    targets.any { target ->
                        target.breakTurns > 0 ||
                            target.statusEffects.any { it.id.equals("stun", true) || it.id.equals("stagger", true) }
                    }
                }
                trimmed.startsWith("self_not_") -> {
                    val statusId = trimmed.removePrefix("self_not_")
                    actorState.statusEffects.none { it.id.equals(statusId, ignoreCase = true) && it.stacks > 0 }
                }
                else -> true
            }
        }
    }

    companion object {
        const val MAX_MOMENTUM = SkillEconomy.CAP
        private const val BROKEN_DAMAGE_MULTIPLIER = 1.25
        private const val DEFEND_BONUS = 20
        private const val DEFEND_DURATION = 2
        private const val DEFEND_STATUS_ID = "guard"
        private const val SUPPORT_TURN_DURATION = 2
        private const val NOVA_CHEAP_SHOT_ACCURACY_PENALTY = -12
        private const val NOVA_CHEAP_SHOT_EVASION_BONUS = 5
        private const val ZEKE_SYNERGY_BARRIER = 6
        private const val ORION_WARD_BARRIER = 5
        private const val ORION_STASIS_HEAL_PERCENT = 0.08
        private const val TARGET_LOCK_STATUS_ID = "target_lock"
        private const val GHOST_TARGET_LOCK_HITS = 2
        private const val GHOST_TARGET_LOCK_DURATION = 4
        private const val GHOST_TARGET_LOCK_CRIT_BONUS = 25.0
        private const val GHOST_TARGET_LOCK_DR_BONUS = 4
        private const val DEFAULT_STATUS_DURATION = 2
        private const val WEAPON_EROSION_TICK_DAMAGE = 8
        private const val DEFAULT_SNACK_COOLDOWN = 5
        private const val MIN_HIT_CHANCE = 5.0
        private const val MAX_HIT_CHANCE = 99.0
        private const val PHYSICAL_VARIANCE_MIN = -2
        private const val PHYSICAL_VARIANCE_MAX = 2
        private val BLOCKING_STATUS_IDS = setOf("invulnerable", "shield", "guard", "defend")

        private val ELEMENT_TAGS = setOf(
            "burn",
            "freeze",
            "shock",
            "acid",
            "source",
            "physical"
        )

        private val STAT_ALIASES: Map<String, Set<String>> = mapOf(
            "strength" to setOf("str", "atk", "attack"),
            "vitality" to setOf("vit"),
            "agility" to setOf("agi"),
            "focus" to setOf("fcs", "foc", "int", "psi", "tech"),
            "luck" to setOf("lck"),
            "speed" to setOf("spd"),
            "accuracy" to setOf("acc"),
            "evasion" to setOf("eva"),
            "crit_rate" to setOf("crit", "crit_chance"),
            "flat_defense" to setOf("def", "defense", "armor", "damage_reduction", "dr")
        )
    }
}
