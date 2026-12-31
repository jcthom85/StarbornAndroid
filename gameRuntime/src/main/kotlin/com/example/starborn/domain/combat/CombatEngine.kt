package com.example.starborn.domain.combat

import com.example.starborn.domain.model.BuffEffect
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

class CombatEngine(
    private val timelineCalculator: TurnOrderCalculator = DefaultTurnOrderCalculator(),
    private val statusRegistry: StatusRegistry = StatusRegistry(),
    private val random: Random = Random.Default
) {

    fun beginEncounter(setup: CombatSetup): CombatState {
        val turnOrder = timelineCalculator.calculate(setup)
        val combatants = setup.allCombatants.associate { combatant ->
            combatant.id to CombatantState(
                combatant = combatant,
                hp = combatant.stats.maxHp,
                stability = combatant.stats.stability
            )
        }
        val initial = CombatState(
            turnOrder = turnOrder,
            activeTurnIndex = 0,
            combatants = combatants
        )
        return AccessoryPassives.onBattleStart(initial)
    }

    internal fun expireLink(state: CombatState, actorId: String): CombatState {
        val actor = state.combatants[actorId]?.takeIf { it.linkProtected } ?: return state
        return state.copy(combatants = state.combatants + (actorId to actor.copy(linkProtected = false)))
    }

    fun queueAction(state: CombatState, action: CombatAction): CombatState {
        return expireLink(state, action.actorId).copy(
            log = state.log + CombatLogEntry.ActionQueued(
                turn = state.round,
                actorId = action.actorId,
                action = action
            )
        )
    }

    fun advance(state: CombatState): CombatState {
        val nextIndex = (state.activeTurnIndex + 1).let { if (it >= state.turnOrder.size) 0 else it }
        val nextRound = if (nextIndex == 0) state.round + 1 else state.round
        return state.copy(
            activeTurnIndex = nextIndex,
            round = nextRound
        )
    }

    fun calculateDamage(
        attackerState: CombatantState,
        targetState: CombatantState,
        baseDamage: Int,
        element: String?
    ): Int {
        if (baseDamage <= 0) return 0
        val tier = resolveAffinityTier(targetState, element)
        val pierce = AccessoryPassives.defensePierceFraction(attackerState)
        val mult = if (pierce > 0.0 && tier.multiplier in 0.01..0.999) {
            1.0 - (1.0 - tier.multiplier) * (1.0 - pierce)
        } else {
            tier.multiplier
        }
        val scaled = baseDamage * mult
        return when {
            scaled <= 0.0 -> 0
            else -> scaled.roundToInt().coerceAtLeast(1)
        }
    }

    fun applyDamage(
        state: CombatState,
        attackerId: String,
        targetId: String,
        amount: Int,
        element: String?,
        critical: Boolean = false,
        brokenBonus: Boolean = false,
        momentumSpent: Int = 0,
        stabilityBaseAmount: Int? = null,
        stabilityMultiplier: Double = 1.0,
        bonusStabilityDamage: Int = 0,
        isReflected: Boolean = false,
        braceDamagePrevented: Int = 0,
        guardDamagePrevented: Int = 0
    ): CombatState {
        val targetState = state.combatants[targetId] ?: return state
        val tier = resolveAffinityTier(targetState, element)
        val attackerState = state.combatants[attackerId]
        val isTargetFriendly = targetState.combatant.side == CombatSide.PLAYER || targetState.combatant.side == CombatSide.ALLY
        val isAttackerFriendly = attackerState?.combatant?.side == CombatSide.PLAYER || attackerState?.combatant?.side == CombatSide.ALLY
        val opMode = CombatPlaytestBridge.isOpMode

        val effectiveAmount = when {
            opMode && isTargetFriendly -> 0
            opMode && isAttackerFriendly -> 9999
            else -> amount
        }
        val effectiveCritical = if (opMode && isAttackerFriendly) true else critical

        // Link reduces only the remaining HP hit, after Guard, Shield and Brace.
        val incoming = effectiveAmount.coerceAtLeast(0)
        val useLink = targetState.linkProtected && targetState.isAlive && isTargetFriendly &&
            attackerState?.combatant?.side == CombatSide.ENEMY && !isReflected && incoming > 0
        val linkReduction = if (useLink) (incoming * 0.20).roundToInt() else 0
        val clamped = incoming - linkReduction
        val isWeakness = clamped > 0 && tier == AffinityTier.WEAKNESS
        val isVantage = clamped > 0 && tier == AffinityTier.VANTAGE
        val isResisted = !isReflected && element != "miss" && (tier == AffinityTier.RESIST || tier == AffinityTier.IMMUNE)
        val newHp = (targetState.hp - clamped).coerceAtLeast(0)

        val stabilityBase = (stabilityBaseAmount ?: incoming).coerceAtLeast(0)
        val alreadyBrokenEnemy = !isTargetFriendly && targetState.breakTurns > 0
        val stabilityProtected = (isTargetFriendly &&
            targetState.statusEffects.any { statusRegistry.definition(it.id)?.preventStagger == true }) ||
            alreadyBrokenEnemy
        // Anti-stunlock Break escalation scales with party size (3–4 hero parties in Worlds 2–6),
        // keeping World 1's 1–2 hero onboarding fights untouched while preventing 4-hero stunlock loops.
        val playerSideCount = state.combatants.values.count {
            it.combatant.side == CombatSide.PLAYER || it.combatant.side == CombatSide.ALLY
        }
        val breakEscalationFactor = when {
            isTargetFriendly || playerSideCount <= 2 -> 1.0
            playerSideCount == 3 -> when (targetState.breakCount) {
                0 -> 1.0
                1 -> 0.85
                2 -> 0.70
                else -> 0.58
            }
            else -> when (targetState.breakCount) {
                0 -> 1.0
                1 -> 0.68
                2 -> 0.50
                else -> 0.38
            }
        }
        val stabilityDamage = when {
            opMode && isTargetFriendly -> 0
            opMode && isAttackerFriendly -> 9999
            stabilityProtected -> 0
            isWeakness -> (stabilityBase * 2 * stabilityMultiplier * breakEscalationFactor).roundToInt()
            isVantage -> (stabilityBase * 1.5 * stabilityMultiplier * breakEscalationFactor).roundToInt()
            else -> (stabilityBase * stabilityMultiplier * breakEscalationFactor).roundToInt()
        }
        val bonus = if (stabilityProtected) 0 else (bonusStabilityDamage * breakEscalationFactor).roundToInt()
        var newStability = targetState.stability - stabilityDamage - bonus
        var breakTurns = targetState.breakTurns
        var breakCount = targetState.breakCount

        if (newStability <= 0) {
            newStability = targetState.combatant.stats.stability
            breakTurns = max(breakTurns, targetState.combatant.brokenTurns.coerceAtLeast(1))
            if (!isTargetFriendly && newHp > 0) {
                breakCount += 1
            }
        }

        val updated = if (newHp == 0) targetState.knockedOut().copy(stability = newStability)
            else targetState.copy(hp = newHp, stability = newStability, breakTurns = breakTurns,
                breakCount = breakCount, linkProtected = targetState.linkProtected && !useLink)
        val damageEntry = CombatLogEntry.Damage(
            turn = state.round,
            sourceId = attackerId,
            targetId = targetId,
            amount = clamped,
            element = element,
            critical = effectiveCritical,
            isWeakness = isWeakness,
            isBrokenBonus = brokenBonus,
            momentumSpent = momentumSpent,
            isVantage = isVantage,
            isResisted = isResisted,
            isReflected = isReflected,
            isImmune = isResisted && tier == AffinityTier.IMMUNE && clamped == 0,
            braceDamagePrevented = if (opMode) 0 else braceDamagePrevented,
            guardDamagePrevented = if (opMode) 0 else guardDamagePrevented,
            linkDamagePrevented = linkReduction,
            targetDefeated = targetState.isAlive && newHp == 0
        )
        var working = state.copy(
            combatants = state.combatants + (targetId to updated),
            log = state.log + damageEntry
        )

        return working
    }

    fun applyHeal(
        state: CombatState,
        sourceId: String,
        targetId: String,
        amount: Int,
        momentumSpent: Int = 0
    ): CombatState {
        if (amount <= 0) return state
        val targetState = state.combatants[targetId] ?: return state
        val maxHp = targetState.combatant.stats.maxHp
        val newHp = (targetState.hp + amount).coerceAtMost(maxHp)
        val healed = newHp - targetState.hp
        if (healed <= 0) return state
        val updated = targetState.copy(hp = newHp)
        val logEntry = CombatLogEntry.Heal(
            turn = state.round,
            sourceId = sourceId,
            targetId = targetId,
            amount = healed,
            momentumSpent = momentumSpent
        )
        return state.copy(
            combatants = state.combatants + (targetId to updated),
            log = state.log + logEntry
        )
    }

    fun applyBuffs(
        state: CombatState,
        targetId: String,
        buffs: List<BuffEffect>,
        sourceId: String? = null
    ): CombatState {
        if (buffs.isEmpty()) return state
        val targetState = state.combatants[targetId]?.takeIf { it.isAlive } ?: return state
        val updatedBuffs = targetState.buffs.toMutableList()
        buffs.forEach { effect ->
            val duration = max(effect.duration ?: DEFAULT_BUFF_DURATION, 1)
            val newBuff = ActiveBuff(effect = effect, remainingTurns = duration)
            val index = updatedBuffs.indexOfFirst { it.effect.stat.equals(effect.stat, ignoreCase = true) }
            if (index >= 0) {
                val existing = updatedBuffs[index]
                val merged = existing.copy(
                    effect = effect,
                    remainingTurns = max(existing.remainingTurns, duration)
                )
                updatedBuffs[index] = merged
            } else {
                updatedBuffs.add(newBuff)
            }
        }
        val updatedState = state.copy(
            combatants = state.combatants + (targetId to targetState.copy(buffs = updatedBuffs))
        )
        val logEntries = buffs.map { effect ->
            CombatLogEntry.StatusApplied(
                turn = state.round,
                targetId = targetId,
                statusId = "buff_${effect.stat}",
                stacks = effect.value,
                remainingTurns = updatedBuffs.first { it.effect.stat.equals(effect.stat, ignoreCase = true) }.remainingTurns
            )
        }
        return updatedState.copy(log = updatedState.log + logEntries)
    }

    fun applyStatus(
        state: CombatState,
        targetId: String,
        statusId: String,
        duration: Int,
        stacks: Int = 1,
        sourceId: String? = null,
        potency: Int? = null,
        skillMissed: Boolean = false
    ): CombatState {
        val definition = statusRegistry.definition(statusId)
        val canonicalId = definition?.id ?: statusId
        val resolvedDuration = when {
            duration > 0 -> duration
            else -> definition?.defaultDuration ?: DEFAULT_STATUS_DURATION
        }
        if (resolvedDuration <= 0) return state
        val targetState = state.combatants[targetId]?.takeIf { it.isAlive } ?: return state
        if (canonicalId == "short" && targetId.substringBefore('#') == "titan_walker_boss" &&
            state.authored.preparations[targetId]?.skillId == "foundry_titan_salvo") {
            // The armed battery is insulated from a Short applied to the chassis.
            return state.copy(log = state.log + CombatLogEntry.PassiveTriggered(
                state.round, targetId, "Insulated chassis", "Short the Missile Battery to stop the salvo."
            ))
        }
        val source = sourceId?.let { state.combatants[it] }
        val hostile = source != null &&
            (source.combatant.side == CombatSide.ENEMY) != (targetState.combatant.side == CombatSide.ENEMY)
        if (hostile && canonicalId in setOf("stagger", "stun") &&
            targetState.statusEffects.any { statusRegistry.definition(it.id)?.preventStagger == true }) {
            return state
        }
        if (hostile && canonicalId in setOf("silence", "jammed", "short") &&
            state.combatants.values.any {
                it.isAlive && it.combatant.side == targetState.combatant.side &&
                    com.example.starborn.domain.leveling.CrewBuildPrototype.DATA_SHIELD in it.combatant.talents
            }) {
            return state
        }
        val isHardControl = !definition?.skipReason.isNullOrBlank() || canonicalId == "silence"
        // A committed hunt can still be broken through Stability. Do not let an
        // incidental Short or Blast Wave stun erase both warnings on every cycle.
        if (hostile && isHardControl && targetId == "the_beast" &&
            targetId in state.authored.preparations && canonicalId in setOf("short", "stun")) {
            return state.copy(log = state.log + CombatLogEntry.PassiveTriggered(
                state.round, targetId, "Committed", "Break Stability to stop the lunge."))
        }
        if (hostile && isHardControl && targetState.ccGraceTurns > 0) {
            return state
        }
        val resistance = targetState.combatant.stats.statusResistance.coerceIn(0, 100)
        if (hostile && resistance > 0 && random.nextInt(100) < resistance) return state
        // Keep the usual resistance draw for this target so a miss cannot shift later rolls.
        if (skillMissed && isHardControl) return state
        val updatedStatuses = targetState.statusEffects.filterNot {
            (definition?.affinityOverrides?.isNotEmpty() == true && statusRegistry.definition(it.id)?.affinityOverrides?.isNotEmpty() == true) ||
                (canonicalId == "regen" && it.id == com.example.starborn.domain.leveling.CrewBuildPrototype.AFTERCARE_STATUS)
        }.toMutableList()
        val index = updatedStatuses.indexOfFirst { it.id.equals(canonicalId, ignoreCase = true) }
        val newStatus = if (index >= 0) {
            val existing = updatedStatuses[index]
            val mergedPotency = when {
                existing.potency == null || potency == null -> null
                else -> max(existing.potency, potency)
            }
            existing.copy(
                remainingTurns = max(existing.remainingTurns, resolvedDuration),
                stacks = existing.stacks + stacks,
                sourceId = if (canonicalId == "shield") sourceId else existing.sourceId,
                potency = mergedPotency
            )
        } else {
            StatusEffect(
                id = canonicalId,
                remainingTurns = resolvedDuration,
                stacks = stacks.coerceAtLeast(1),
                sourceId = sourceId.takeIf { canonicalId == "shield" },
                potency = potency
            )
        }
        if (index >= 0) {
            updatedStatuses[index] = newStatus
        } else {
            updatedStatuses.add(newStatus)
        }
        val updatedState = state.copy(
            combatants = state.combatants + (targetId to targetState.copy(statusEffects = updatedStatuses))
        )
        val logEntry = CombatLogEntry.StatusApplied(
            turn = state.round,
            targetId = targetId,
            statusId = canonicalId,
            stacks = newStatus.stacks
        )
        return updatedState.copy(log = updatedState.log + logEntry)
    }

    fun tickEndOfTurn(
        state: CombatState,
        actorId: String? = state.activeCombatant?.combatant?.id,
        appliedThisAction: Set<String> = emptySet()
    ): CombatState {
        var working = state
        val expiredLogs = mutableListOf<CombatLogEntry>()
        val combatantIds = listOfNotNull(actorId)
        for (combatantId in combatantIds) {
            val snapshot = working.combatants[combatantId]?.takeIf { it.isAlive } ?: continue
            snapshot.statusEffects.filterNot { it.id in appliedThisAction }.forEach { status ->
                working = applyStatusTick(working, combatantId, status)
            }

            val current = working.combatants[combatantId]?.takeIf { it.isAlive } ?: continue

            val updatedStatuses = mutableListOf<StatusEffect>()
            var hardControlExpired = false
            current.statusEffects.forEach { status ->
                if (status.id in appliedThisAction) {
                    updatedStatuses.add(status)
                    return@forEach
                }
                val remaining = status.remainingTurns - 1
                if (remaining > 0) {
                    updatedStatuses.add(status.copy(remainingTurns = remaining))
                } else {
                    val def = statusRegistry.definition(status.id)
                    if (!def?.skipReason.isNullOrBlank() || status.id.equals("silence", ignoreCase = true)) {
                        hardControlExpired = true
                    }
                    expiredLogs.add(
                        CombatLogEntry.StatusExpired(
                            turn = working.round,
                            targetId = combatantId,
                            statusId = status.id
                        )
                    )
                }
            }

            val updatedBuffs = mutableListOf<ActiveBuff>()
            current.buffs.forEach { buff ->
                if ("buff_${buff.effect.stat}" in appliedThisAction) {
                    updatedBuffs.add(buff)
                    return@forEach
                }
                val remaining = buff.remainingTurns - 1
                if (remaining > 0) {
                    updatedBuffs.add(buff.copy(remainingTurns = remaining))
                } else {
                    expiredLogs.add(
                        CombatLogEntry.StatusExpired(
                            turn = working.round,
                            targetId = combatantId,
                            statusId = "buff_${buff.effect.stat}"
                        )
                    )
                }
            }

            val isActorTurnEnd = combatantId == actorId
            val updatedActiveCooldowns = if (isActorTurnEnd) {
                current.activeCooldowns.mapValues { (_, value) -> (value - 1).coerceAtLeast(0) }
                    .filterValues { it > 0 }
            } else {
                current.activeCooldowns
            }
            val updatedSnackCooldown = if (isActorTurnEnd) {
                (current.snackCooldown - 1).coerceAtLeast(0)
            } else {
                current.snackCooldown
            }

            val updatedCcGraceTurns = when {
                hardControlExpired && current.combatant.ccRecoveryGrace -> 2
                isActorTurnEnd -> (current.ccGraceTurns - 1).coerceAtLeast(0)
                else -> current.ccGraceTurns
            }

            val replacement = current.copy(
                statusEffects = updatedStatuses,
                buffs = updatedBuffs,
                breakTurns = current.breakTurns,
                activeCooldowns = updatedActiveCooldowns,
                talentTriggers = ModPassives.tickCooldowns(current.talentTriggers),
                snackCooldown = updatedSnackCooldown,
                plasmaRecharge = (current.plasmaRecharge - 1).coerceAtLeast(0),
                ccGraceTurns = updatedCcGraceTurns
            )
            working = working.copy(
                combatants = working.combatants + (combatantId to replacement)
            )
            working = AccessoryPassives.onTurnEnd(working, combatantId, this)
        }

        return if (expiredLogs.isEmpty()) working else working.copy(log = working.log + expiredLogs)
    }

    internal fun dealsDamageOnTick(status: StatusEffect): Boolean =
        statusRegistry.definition(status.id)?.tick?.mode.equals("damage", ignoreCase = true)

    internal fun applyBonusDamageTicks(state: CombatState, targetId: String, statuses: List<StatusEffect>): CombatState =
        statuses.fold(state) { working, status ->
            if (working.combatants[targetId]?.isAlive == true) applyStatusTick(working, targetId, status, bonus = true)
            else working
        }

    private fun applyStatusTick(
        state: CombatState,
        combatantId: String,
        status: StatusEffect,
        bonus: Boolean = false
    ): CombatState {
        val current = state.combatants[combatantId]?.takeIf { it.isAlive } ?: return state
        if (status.id == com.example.starborn.domain.leveling.CrewBuildPrototype.AFTERCARE_STATUS) {
            return applyHeal(state, STATUS_SOURCE_PREFIX + status.id, combatantId, status.potency ?: 0)
        }
        val definition = statusRegistry.definition(status.id) ?: return state
        val tick = definition.tick ?: return state
        val maxHp = current.combatant.stats.maxHp.coerceAtLeast(1)
        val amount = when {
            status.potency != null -> status.potency
            tick.amount != null -> tick.amount
            tick.perMaxHpDivisor != null && tick.perMaxHpDivisor > 0 -> {
                val rawPercentTick = max(tick.min ?: 1, maxHp / tick.perMaxHpDivisor)
                if (tick.mode.equals("damage", ignoreCase = true)) {
                    rawPercentTick.coerceAtMost(MAX_PERCENT_HP_DOT_TICK)
                } else {
                    rawPercentTick
                }
            }
            else -> 0
        }
        if (amount <= 0) return state
        return when (tick.mode.lowercase()) {
            "damage" -> applyDamage(
                state = state,
                attackerId = STATUS_SOURCE_PREFIX + status.id,
                targetId = combatantId,
                amount = amount,
                element = tick.element,
                stabilityBaseAmount = if (bonus) 0 else null
            )
            "heal" -> applyHeal(
                state = state,
                sourceId = STATUS_SOURCE_PREFIX + status.id,
                targetId = combatantId,
                amount = amount
            )
            else -> state
        }
    }

    fun resolveOutcome(
        state: CombatState,
        rewardProvider: () -> CombatReward? = { null }
    ): CombatState {
        if (state.outcome != null) return state

        val playerAlive = state.combatants.values.any { it.combatant.side == CombatSide.PLAYER && it.isAlive }
        val alliesAlive = state.combatants.values.any { it.combatant.side == CombatSide.ALLY && it.isAlive }
        val hasFriendly = playerAlive || alliesAlive
        val enemiesAlive = state.combatants.values.any { it.combatant.side == CombatSide.ENEMY && it.isAlive }

        val outcome = when {
            !hasFriendly -> CombatOutcome.Defeat()
            !enemiesAlive -> CombatOutcome.Victory(rewardProvider() ?: CombatReward())
            else -> null
        } ?: return state

        return state.copy(
            outcome = outcome,
            log = state.log + CombatLogEntry.Outcome(turn = state.round, result = outcome)
        )
    }



    internal fun resolveAffinityTier(
        targetState: CombatantState,
        element: String?
    ): AffinityTier {
        val profile = targetState.combatant.resistances
        val canonicalKey = when (element?.trim()?.lowercase()) {
            "burn", "fire" -> "burn"
            "freeze", "ice", "cryo" -> "freeze"
            "shock", "lightning", "electric" -> "shock"
            "acid", "poison", "corrosion" -> "acid"
            "source", "harmonic", "psychic", "psionic" -> "source"
            "physical" -> "physical"
            else -> element?.trim()?.lowercase()
        }
        val override = targetState.statusEffects.asReversed().firstNotNullOfOrNull {
            val overrides = statusRegistry.definition(it.id)?.affinityOverrides
            overrides?.get(canonicalKey) ?: overrides?.get(element?.lowercase())
        }
        val base = override ?: when (canonicalKey) {
            "burn" -> profile.burn
            "freeze" -> profile.freeze
            "shock" -> profile.shock
            "acid" -> profile.acid
            "source" -> profile.source
            else -> profile.physical
        } ?: AffinityTier.NEUTRAL.code
        return ElementalAffinityRules.tierForValue(base)
    }

    companion object {
        private const val DEFAULT_BUFF_DURATION = 2
        private const val DEFAULT_STATUS_DURATION = 2
        private const val STATUS_SOURCE_PREFIX = "status_"
        private const val MAX_PERCENT_HP_DOT_TICK = 120
        private const val BURN_BURST_DIVISOR = 10
        private const val SHOCK_BURST_DIVISOR = 10
        private const val FREEZE_BURST_DURATION = 2
        private const val SHOCK_BURST_DURATION = 1
        private const val ACID_BURST_DURATION = 4
    }
}

data class CombatSetup(
    val playerParty: List<Combatant>,
    val enemyParty: List<Combatant>
) {
    val allCombatants: List<Combatant> = playerParty + enemyParty
}

fun interface TurnOrderCalculator {
    fun calculate(setup: CombatSetup): List<TurnSlot>
}

class DefaultTurnOrderCalculator : TurnOrderCalculator {
    override fun calculate(setup: CombatSetup): List<TurnSlot> {
        return setup.allCombatants
            .map { combatant ->
                val baseInitiative = combatant.stats.speed + combatant.initiativeModifier
                TurnSlot(combatant.id, baseInitiative)
            }
            .sortedByDescending { it.initiative }
    }
}
