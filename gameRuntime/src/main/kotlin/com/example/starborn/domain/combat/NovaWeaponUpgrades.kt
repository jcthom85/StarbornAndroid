package com.example.starborn.domain.combat

/** Permanent unlocks. Recharge and Lens marks belong to the current encounter. */
object NovaWeaponUpgrades {
    const val PLASMA = "nova_plasma_burst"
    const val REND = "nova_rend_round"
    const val SCAN = "source_art_scan"
    const val SMOKE = "nova_smoke_bomb"
    const val SMOKE_EVASION = 15
    const val SMOKE_TURNS = 2
    const val LINK = "nova_link"
    val ids = setOf(PLASMA, REND)
    val basicPassives = ids + SCAN
    val combatPassives = basicPassives + LINK + SMOKE
    private val elements = listOf("physical", "burn", "freeze", "shock", "acid", "source")
    const val REND_PERCENT = 15

    fun unlockName(id: String, name: String) = when (id) {
        SMOKE -> "$name · Guard upgrade"
        in ids -> "$name · Attack upgrade"
        else -> name
    }

    fun hasSmokeGuard(actor: CombatantState?) = actor?.owns(SMOKE) == true

    private fun CombatantState.owns(id: String) =
        combatant.side == CombatSide.PLAYER && combatant.id == "nova" && id in combatant.talents

    fun canRend(actor: CombatantState, target: CombatantState, registry: StatusRegistry): Boolean =
        actor.owns(REND) && target.combatant.side == CombatSide.ENEMY &&
            (target.breakTurns > 0 || target.statusEffects.any {
                (registry.definition(it.id)?.id ?: it.id.lowercase()) in setOf("stun", "stagger", "staggered")
            })

    /** A damaging Basic reveals each new target, even on a kill or resisted Discord.
     * Group spread hits into a single cue and banner. */
    internal fun scan(
        state: CombatState, action: CombatAction.BasicAttack,
        hits: List<CombatLogEntry.Damage>, engine: CombatEngine
    ): CombatState {
        if (!state.combatants.getValue(action.actorId).owns(SCAN)) return state
        var working = state
        val results = linkedMapOf<String, Set<String>>()
        var discordCount = 0
        for (hit in hits) {
            val id = hit.targetId
            val target = working.combatants[id] ?: continue
            // A critical hit can log minimum damage even against an immune affinity.
            if (target.scannedByLens || engine.resolveAffinityTier(target, hit.element) == AffinityTier.IMMUNE) continue
            results[id] = elements.filterTo(linkedSetOf()) { engine.resolveAffinityTier(target, it).code < 0 }
            working = working.copy(combatants = working.combatants + (id to target.copy(scannedByLens = true)))
            if (target.isAlive) {
                // Refresh existing Discord without adding stacks.
                val applied = engine.applyStatus(working, id, "weak", duration = 2, stacks = 0, sourceId = action.actorId)
                if (applied !== working) discordCount++
                working = applied
            }
        }
        if (results.isEmpty()) return state
        val discovery = when {
            results.size > 1 -> "${results.size} scanned · Inspect"
            results.values.single().isEmpty() -> "No weaknesses"
            else -> results.values.single().joinToString(", ", transform = CombatElements::label)
        }
        val detail = when (discordCount) {
            0 -> discovery
            1 -> "$discovery · Discord"
            else -> "$discovery · Discord ×$discordCount"
        }
        return working.copy(log = working.log + CombatLogEntry.PassiveTriggered(
            state.round, action.actorId, "Scan", detail, scanResults = results
        ))
    }

    /** Called after ordinary Opening payout, before accessory rewards. Use the pre-turn
     * recharge so the last turn of a recharge is still a full turn. */
    internal fun afterBasic(
        before: CombatState, after: CombatState, action: CombatAction.BasicAttack,
        hits: List<CombatLogEntry.Damage>, engine: CombatEngine
    ): CombatState {
        val actor = before.combatants.getValue(action.actorId)
        if (!actor.owns(PLASMA) || actor.plasmaRecharge > 0 || actor.momentum >= 2) return after
        val current = after.combatants.getValue(action.actorId)
        if (current.momentum < 2 || current.weaponCharge != null) return after

        // Prefer the selected target. Fall back in hit order, skipping kills and weapon burns.
        fun eligible(id: String): Boolean {
            val target = after.combatants[id] ?: return false
            return target.isAlive && target.statusEffects.none { it.id == "meltdown" }
        }
        val targetId = hits.firstOrNull { it.targetId == action.targetId && eligible(it.targetId) }?.targetId
            ?: hits.firstOrNull { eligible(it.targetId) }?.targetId ?: return after
        val applied = engine.applyStatus(after, targetId, "meltdown", duration = 0, sourceId = action.actorId)
        if (applied === after) return after
        return applied.copy(
            combatants = applied.combatants + (action.actorId to current.copy(plasmaRecharge = 2)),
            log = applied.log + CombatLogEntry.PassiveTriggered(after.round, action.actorId, "Plasma Burst",
                "Momentum reached 2. Meltdown on ${after.combatants.getValue(targetId).combatant.name}.")
        )
    }
}
