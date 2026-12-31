package com.example.starborn.domain.playtest

import com.example.starborn.domain.combat.*
import com.example.starborn.domain.session.GameSessionState

/** A read-only ledger around the public campaign driver, with the production Bridge passive. */
internal class LinkCampaignTrace(val seed: Int, val avatarRetry: Int?) {
    val encounters = mutableListOf<Map<String, Any>>()
    val rests = mutableListOf<Map<String, Any>>()
    private var pending: Pair<CombatState, String>? = null
    private var trial: LinkRecoveryTrial? = null
    private var decisions = 0

    fun begin(save: GameSessionState, inventory: Map<String, Int>, enemy: String, seed: Int) {
        check(pending == null)
        val owned = "nova_link" in save.unlockedSkills
        trial = if (owned) LinkRecoveryTrial() else null
        decisions = 0
        encounters += linkedMapOf("world" to save.worldId.orEmpty(), "room" to save.roomId.orEmpty(),
            "enemy" to enemy, "seed" to seed, "owned" to owned, "inventory" to inventory.toMap(),
            "credits" to save.playerCredits, "hp" to save.partyMemberHp.toMap(), "crew" to save.partyMembers)
    }

    fun command(state: CombatState, actor: String) {
        if (trial != null) {
            check(pending == null)
            pending = state to actor
        }
    }

    // Player commands commit synchronously. Observe before the scheduler can advance another actor.
    fun resolve(state: CombatState) {
        val (before, actor) = pending ?: return
        pending = null
        val entries = state.log.drop(before.log.size)
        if (entries.none { it is CombatLogEntry.ActionQueued && it.actorId == actor }) {
            check(entries.any { it is CombatLogEntry.TurnSkipped && it.actorId == actor }) { "Rejected command by $actor" }
            return
        }
        trial!!.observe(before, state, actor, decisions++)
    }

    fun finish(state: CombatState, crew: List<String>, inventory: Map<String, Int>, ms: Long) {
        resolve(state)
        val commands = state.log.filterIsInstance<CombatLogEntry.ActionQueued>().filter { it.actorId in crew }
        if (trial != null) check(commands.size == decisions)
        val actions = commands.map { it.action }
        val skills = actions.filterIsInstance<CombatAction.SkillUse>().map { it.skillId }
        check("nova_link" !in skills)
        val hits = LinkRecoveryTrial.reductions(state)
        if (trial == null) check(hits.isEmpty())
        val details = mapOf(
            "outcome" to (state.outcome?.javaClass?.simpleName ?: "timeout"), "ms" to ms,
            "afterCombat" to inventory.toMap(),
            "endHp" to crew.associateWith { state.combatants.getValue(it).hp },
            "ko" to state.log.filterIsInstance<CombatLogEntry.Damage>()
                .filter { it.targetId in crew && it.targetDefeated }.map { it.targetId },
            "items" to actions.filterIsInstance<CombatAction.ItemUse>().groupingBy { it.itemId }.eachCount(),
            "skills" to skills.groupingBy { it }.eachCount(),
            "actions" to actions.map { it.toString() },
            "turns" to commands.groupingBy { it.actorId }.eachCount(),
            "hits" to hits, "recovery" to (trial?.results(state, crew) ?: emptyMap())
        )
        encounters[encounters.lastIndex] = encounters.last() + details
    }

    fun settled(save: GameSessionState, inventory: Map<String, Int>) {
        encounters[encounters.lastIndex] = encounters.last() + mapOf("carried" to inventory.toMap(),
            "carriedHp" to save.partyMemberHp, "carriedCredits" to save.playerCredits)
    }
}
