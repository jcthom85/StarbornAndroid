package com.example.starborn

import com.example.starborn.domain.combat.CombatState
import com.example.starborn.domain.dialogue.DialogueService
import com.example.starborn.domain.model.DialogueLine
import com.example.starborn.feature.combat.viewmodel.CombatController
import com.example.starborn.feature.exploration.viewmodel.*
import kotlinx.coroutines.flow.MutableStateFlow

/** Hold the production controller at the same readiness boundary on each platform. */
object World2Frames {
    const val illustrated = "zeke_w1_reader_warning"
    val crew = listOf("nova", "zeke", "orion")
    val enemies = listOf("stalker_vine", "spore_spitter", "shard_hound", "razor_vine")

    @Suppress("UNCHECKED_CAST")
    fun stage(runtime: CombatController, deployEscort: Boolean = false, active: String = "orion") {
        fun field(name: String) = CombatController::class.java.getDeclaredField(name)
            .apply { isAccessible = true }.get(runtime)
        runtime.setBackgroundPaused(true)
        val flow = field("_state") as MutableStateFlow<CombatState?>
        val opening = requireNotNull(flow.value)
        val state = if (deployEscort) {
            val deploy = CombatController::class.java.getDeclaredMethod("deployReserve", CombatState::class.java,
                String::class.java).apply { isAccessible = true }
            deploy.invoke(runtime, opening, "administrator_boss") as CombatState
        } else opening
        flow.value = state.copy(combatants = state.combatants.mapValues { (id, actor) ->
            if (id in crew) actor.copy(hp = actor.combatant.stats.maxHp / 2) else actor
        })
        val ready = field("readyQueue") as MutableList<String>
        ready.clear()
        ready.addAll(listOf("nova", "orion").filter { it in state.combatants })
        val meters = field("_atbMeters") as MutableStateFlow<Map<String, Float>>
        meters.value = mapOf("nova" to 1f, "orion" to 1f, "zeke" to .65f, "gh0st" to .38f)
            .filterKeys { it in state.combatants } +
            runtime.enemyCombatantIds.mapIndexed { i, id -> id to (.25f + i * .17f).coerceAtMost(1f) }
        check(active in ready)
        runtime.selectReadyPlayer(active)
        if (active == "orion") check(runtime.activePlayerSkills().any { it.name == "Field Patch" })
    }

    @Suppress("UNCHECKED_CAST")
    fun phase(runtime: CombatController) {
        val field = CombatController::class.java.getDeclaredField("_state").apply { isAccessible = true }
        val flow = field.get(runtime) as MutableStateFlow<CombatState?>
        val state = requireNotNull(flow.value)
        val boss = runtime.enemies.first { it.tier == "boss" }
        val phase = requireNotNull(boss.authored?.phase)
        val actor = state.combatants.getValue(boss.id)
        flow.value = state.copy(
            combatants = state.combatants + (boss.id to actor.copy(hp = (actor.combatant.stats.maxHp * phase.hpBelow).toInt() - 1)),
            authored = state.authored.copy(phases = mapOf(boss.id to phase.name))
        )
    }

    // Exercise the real scene planner without firing quest triggers while previewing lines.
    fun scenes(controller: ExplorationController, lines: List<DialogueLine>): Map<String, List<DialogueUi>> {
        val service = DialogueService(lines, { true }, {})
        val type = ExplorationController::class.java
        val current = type.getDeclaredField("activeDialogueSession").apply { isAccessible = true }
        val build = type.getDeclaredMethod("buildDialogueUi", DialogueLine::class.java).apply { isAccessible = true }
        val prior = current.get(controller)
        try {
            // World 2 has no commissioned illustration yet. Use the badge reader
            // as a control for the shared full-art tier.
            val controls = listOf("zeke_w2_crash_repeat_1", illustrated).associateWith { id ->
                val session = requireNotNull(service.startDialogueAt(id))
                current.set(controller, session)
                val ui = build.invoke(controller, lines.single { it.id == id }) as DialogueUi
                check(ui.portrait != null)
                if (id != illustrated) check(ui.sceneMode == DialogueSceneMode.ROUTINE)
                listOf(ui.copy(skipTypewriter = true))
            }
            return controls + mapOf(
                "zeke_w2_crash_1" to 2,
                "orion_w2_post_stasis_idle" to 2,
                "ghost_w2_post_beast_idle" to 2,
                "orion_w2_awakening_1" to 3,
                "astra_table_2" to 4
            ).mapValues { (id, count) ->
                val session = requireNotNull(service.startDialogueAt(id))
                current.set(controller, session)
                check(session.reachableLines.distinctBy { it.speaker }.size == count)
                session.reachableLines.map { line ->
                    val ui = build.invoke(controller, line) as DialogueUi
                    check(ui.sceneMode == if (count == 2) DialogueSceneMode.INTIMATE_DUAL else DialogueSceneMode.STORY_SINGLE) { line.id }
                    check(ui.portrait != null && !ui.portrait.orEmpty().contains("communicator_portrait")) { "${line.id} ${ui.portrait}" }
                    check(ui.speakerOnRight == (line.speaker == "Nova"))
                    check((ui.counterpartPortrait != null) == (count == 2))
                    ui.copy(skipTypewriter = true)
                }
            }
        } finally {
            current.set(controller, prior)
        }
    }
}
