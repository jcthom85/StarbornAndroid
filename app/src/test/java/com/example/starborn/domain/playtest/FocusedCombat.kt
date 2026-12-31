package com.example.starborn.domain.playtest

import com.example.starborn.domain.combat.*
import com.example.starborn.domain.session.GameSessionState

/** Captured from a legal route. Replays run on new stores after the campaign has ended. */
internal data class EarnedFight(
    val route: String, val save: GameSessionState, val enemies: List<String>
)

/** Observe only the player decision, including the state before a hit can cause Break. */
internal object FocusedCombat {
    // Identical targeting in the sensitivity copy without Rend. Only visible vulnerability matters.
    fun vulnerable(target: CombatantState, registry: StatusRegistry) =
        target.breakTurns > 0 || target.statusEffects.any { registry.definition(it.id)?.id == "stun" }

    fun observe(before: CombatState, after: CombatState, actor: String, registry: StatusRegistry): Map<String, Any> {
        val crew = before.combatants.values.filter { it.combatant.side == CombatSide.PLAYER }
        val enemies = before.combatants.values.filter { it.isAlive && it.combatant.side == CombatSide.ENEMY }
        val nova = before.combatants.getValue("nova")
        val result = linkedMapOf<String, Any>(
            "livingCrew" to crew.count { it.isAlive },
            "low" to crew.any { it.isAlive && it.hp < it.combatant.stats.maxHp * .40 },
            "foes" to enemies.size
        )
        if (actor == "nova") {
            val events = after.log.drop(before.log.size).filterIsInstance<CombatLogEntry.PassiveTriggered>()
            if (NovaWeaponUpgrades.REND in nova.combatant.talents) {
                check(enemies.all { vulnerable(it, registry) == NovaWeaponUpgrades.canRend(nova, it, registry) })
            }
            result["rendTargets"] = enemies.filter { vulnerable(it, registry) }.map { it.combatant.id }
            result["broken"] = enemies.filter { it.breakTurns > 0 }.map { it.combatant.id }
            result["recharge"] = nova.plasmaRecharge
            result["rendHits"] = events.count { it.label == "Rend Round" }
            result["plasma"] = events.any { it.label == "Plasma Burst" }
        }
        return result
    }
}
