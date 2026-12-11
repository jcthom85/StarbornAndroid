package com.example.starborn.domain.combat

/** Passive IDs used by equipped mods. Trigger marks live with the combatant for the battle. */
object ModPassives {
    const val CRYO_BYPASS = "cryo_bypass"
    const val GRAVITON_MATRIX = "graviton_matrix"
    const val ASTRAL_WEAVE = "astral_weave"
    const val CATALYTIC_TRIGGER = "catalytic_trigger"
    private const val GRAVITON_LIMIT = 50
    private const val SPENT = -1
    private const val RECHARGE_TURN_ENDS = -3
    private val rechargingPassives = listOf(ASTRAL_WEAVE, CATALYTIC_TRIGGER)

    internal fun tickCooldowns(triggers: Map<String, Int>): Map<String, Int> {
        var updated = triggers
        for (passive in rechargingPassives) {
            val remaining = triggers[passive] ?: continue
            updated = if (remaining >= -1) updated - passive else updated + (passive to remaining + 1)
        }
        return updated
    }

    fun bankGuardDamage(state: CombatState, target: CombatantState, prevented: Int): CombatState {
        if (prevented <= 0 || GRAVITON_MATRIX !in target.combatant.modPassives ||
            GRAVITON_MATRIX in target.talentTriggers) return state
        val current = state.combatants[target.combatant.id]?.takeIf { it.isAlive } ?: return state
        val bank = prevented.coerceAtMost(GRAVITON_LIMIT)
        return state.record(current, GRAVITON_MATRIX, bank, "Stored +$bank Stability damage")
    }

    fun storedGuardDamage(attacker: CombatantState): Int =
        (attacker.talentTriggers[GRAVITON_MATRIX] ?: 0).coerceAtLeast(0)

    fun spendGuardDamage(state: CombatState, attackerId: String, amount: Int): CombatState {
        val attacker = state.combatants[attackerId] ?: return state
        return state.record(attacker, GRAVITON_MATRIX, SPENT, "+$amount Stability damage")
    }

    fun shieldReducedHit(state: CombatState, shield: StatusEffect, targetId: String): CombatState {
        val sourceId = shield.sourceId ?: return state
        if (sourceId == targetId) return state
        val source = state.combatants[sourceId]?.takeIf { it.isAlive } ?: return state
        val target = state.combatants[targetId]?.takeIf { it.isAlive } ?: return state
        if (source.combatant.side != target.combatant.side || ASTRAL_WEAVE !in source.combatant.modPassives ||
            ASTRAL_WEAVE in source.talentTriggers || target.momentum >= CombatActionProcessor.MAX_MOMENTUM) return state
        val marked = state.record(source, ASTRAL_WEAVE, RECHARGE_TURN_ENDS, "+1 Momentum for ${target.combatant.name}")
        return marked.copy(combatants = marked.combatants + (targetId to target.copy(momentum = target.momentum + 1)))
    }

    fun triggerDamageTicks(state: CombatState, attackerId: String, targetId: String, engine: CombatEngine): CombatState {
        val attacker = state.combatants[attackerId]?.takeIf { it.isAlive } ?: return state
        if (CATALYTIC_TRIGGER !in attacker.combatant.modPassives || CATALYTIC_TRIGGER in attacker.talentTriggers) return state
        val marks = state.combatants[targetId]?.takeIf { it.isAlive }?.statusEffects ?: return state
        val ticks = marks.filter(engine::dealsDamageOnTick).distinctBy { it.id }
        if (ticks.isEmpty()) return state
        val marked = state.record(attacker, CATALYTIC_TRIGGER, RECHARGE_TURN_ENDS, "Triggered ${ticks.size} damage-over-time effect${if (ticks.size == 1) "" else "s"}")
        return engine.applyBonusDamageTicks(marked, targetId, ticks)
    }

    private fun CombatState.record(actor: CombatantState, passive: String, value: Int, detail: String): CombatState {
        val id = actor.combatant.id
        return copy(
            combatants = combatants + (id to actor.copy(talentTriggers = actor.talentTriggers + (passive to value))),
            log = log + CombatLogEntry.PassiveTriggered(round, id, actor.combatant.modPassives.getValue(passive), detail)
        )
    }
}
