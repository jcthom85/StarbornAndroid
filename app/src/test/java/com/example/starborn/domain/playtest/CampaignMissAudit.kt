package com.example.starborn.domain.playtest

import com.example.starborn.data.assets.WorldAssetDataSource
import com.example.starborn.domain.combat.*
import com.example.starborn.domain.leveling.CrewBuildPrototype
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.feature.combat.viewmodel.CombatController

/** Phase 4m. Record player availability and read completed battles. Retain skips and
 * expirations between commands, so a later effect cannot be credited to a miss. */
internal class CampaignMissAudit(assets: WorldAssetDataSource, val varyOpening: Boolean) {
    private val registry = StatusRegistry(assets.loadStatuses())
    private val skills = (assets.loadSkills(CrewBuildPrototype.VERSION) + GuestCombatants.skills).associateBy { it.id }
    private val blocked = mutableListOf<Map<String, Any>>()
    val fights = mutableListOf<Map<String, Any>>()

    private fun control(id: String): String? = registry.definition(id)?.takeIf {
        !it.skipReason.isNullOrBlank() || it.id == "silence"
    }?.id

    fun decision(vm: CombatController, state: CombatState, actor: String) {
        val unit = state.combatants.getValue(actor)
        if (unit.statusEffects.none { it.id == "silence" }) return
        val owned = vm.skillsForPlayer(actor)
        check(owned.all { vm.skillUnavailableReason(actor, it) == "Abilities blocked by status" })
        // Conservative lower bound. Exclude conditional, limited and cooling skills.
        // Do not remove Silence, simulate a different decision, or query future rolls.
        val affordable = owned.filter {
            it.conditions.isNullOrEmpty() && it.usesPerBattle == null &&
                unit.activeCooldowns.getOrDefault(it.id, 0) == 0 &&
                SkillEconomy.resolve(it, unit.momentum).missing == 0
        }
        blocked += mapOf("at" to state.log.size, "actor" to actor, "bank" to unit.momentum,
            "affordable" to affordable.map { it.id })
    }

    fun record(state: CombatState, save: GameSessionState, start: Map<String, Any>) {
        check(CrewBuildPrototype.isEnabled(save))
        val roster = state.combatants.mapValues { (_, unit) ->
            val actor = unit.combatant
            mapOf("side" to actor.side.name, "evasion" to actor.stats.evasionBonus,
                "resist" to actor.stats.statusResistance, "weapon" to actor.weapon?.itemId.orEmpty(),
                "payload" to actor.weapon?.statusOnHit.orEmpty(), "armor" to save.equippedArmors[actor.id].orEmpty(),
                "accessory" to actor.accessoryName.orEmpty())
        }
        val events = state.log.mapIndexedNotNull { index, entry ->
            val info: List<Any> = when (entry) {
                is CombatLogEntry.ActionQueued -> {
                    val action = entry.action
                    val skill = (action as? CombatAction.SkillUse)?.let { CrewBuildPrototype.tune(skills.getValue(it.skillId), save) }
                    val ids = when (action) {
                        is CombatAction.SkillUse -> action.targetIds
                        is CombatAction.BasicAttack -> listOf(action.targetId)
                        else -> emptyList()
                    }
                    listOf("action", entry.actorId, action.javaClass.simpleName, skill?.id.orEmpty(), ids,
                        skill?.statusApplications.orEmpty().mapNotNull(::control).distinct(), skill?.basePower ?: 0)
                }
                is CombatLogEntry.Damage -> listOf("damage", entry.sourceId, entry.targetId, entry.amount,
                    entry.element.orEmpty(), entry.isReflected, entry.targetDefeated, entry.momentumSpent)
                is CombatLogEntry.StatusApplied -> listOf("apply", entry.targetId, entry.statusId,
                    control(entry.statusId).orEmpty())
                is CombatLogEntry.StatusExpired -> listOf("expire", entry.targetId, entry.statusId, entry.cleansed)
                is CombatLogEntry.TurnSkipped -> listOf("skip", entry.actorId, entry.reason)
                is CombatLogEntry.PassiveTriggered -> listOf("passive", entry.actorId, entry.label)
                else -> return@mapIndexedNotNull null
            }
            listOf(index, entry.turn) + info
        }
        fights += start.filterKeys { it in setOf("world", "room", "enemy", "seed", "outcome") } +
            mapOf("units" to roster, "events" to events, "blocked" to blocked.toList(),
                "mealEvasion" to (save.activeMealBuff?.evasionBonus ?: 0))
        blocked.clear()
    }
}
