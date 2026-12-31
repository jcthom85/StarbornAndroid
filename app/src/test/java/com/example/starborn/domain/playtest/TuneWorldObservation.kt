package com.example.starborn.domain.playtest

import com.example.starborn.domain.combat.CombatAction
import com.example.starborn.domain.combat.CombatLogEntry
import com.example.starborn.domain.combat.CombatSide
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.feature.combat.viewmodel.CombatController
import java.io.File

/** Log only. The campaign owns all grants, room changes, saves and combat decisions. */
internal class TuneWorldObservation(directory: File, seed: Int) {
    private val log = File(directory.apply { mkdirs() }, "ending-$seed.txt").apply { writeText("") }
    private val id = "source_art_tune_world"

    fun record(line: String) = log.appendText("$line\n")

    fun checkpoint(label: String, state: GameSessionState, scene: String? = null) {
        val milestones = state.completedMilestones
        record("$label | room=${state.roomId} scene=$scene pending=${state.pendingEventCinematics} " +
            "key=${state.inventory["key_relic"] ?: 0} art=${id in state.unlockedSkills} " +
            "stage=${state.questStageById["w6_mq30"]} tasks=${state.questTasksCompleted["w6_mq30"]} " +
            "complete=${"ms_game_complete" in milestones} credits=${"ms_credits_seen" in milestones} " +
            "xp=${state.playerXp} ap=${state.playerAp} crew=${state.partyMembers}")
    }

    /** Build the bank with ordinary attacks, keeping allies on Guard for this access check. */
    fun command(vm: CombatController, actor: String): Boolean {
        if (actor != "nova") {
            vm.guard()
            return false
        }
        val state = requireNotNull(vm.combatState)
        val actorState = state.combatants.getValue(actor)
        val targets = state.combatants.filterValues { it.isAlive && it.combatant.side == CombatSide.ENEMY }
        val skills = vm.skillsForPlayer(actor)
        val skill = skills.single { it.id == id }
        val reason = vm.skillUnavailableReason(actor, skill)
        record("Nova | bank=${actorState.momentum} unavailable=$reason targeting=${vm.targetRequirementFor(skill)} " +
            "living=${targets.mapValues { it.value.hp }} commands=${skills.map { it.name }}")
        if (reason != null) {
            vm.playerAttack(targets.maxBy { it.value.hp }.key)
            return false
        }
        check(vm.useSkill(skill))
        val result = requireNotNull(vm.combatState)
        val after = result.combatants.getValue(actor)
        val entries = result.log.drop(state.log.size)
        val cast = entries.filterIsInstance<CombatLogEntry.ActionQueued>().first().action as CombatAction.SkillUse
        check(cast.skillId == id)
        record("Cast | targets=${cast.targetIds} bank=${after.momentum} cooldown=${after.activeCooldowns[id]} " +
            "banner=${vm.combatBanner.value?.primary} detail=${vm.combatBanner.value?.secondary}")
        entries.forEach { record(it.toString()) }
        return true
    }
}
