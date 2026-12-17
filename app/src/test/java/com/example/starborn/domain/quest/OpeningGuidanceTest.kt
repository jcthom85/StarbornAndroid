package com.example.starborn.domain.quest

import com.example.starborn.domain.model.QuestStage
import com.example.starborn.domain.model.QuestTask
import org.junit.Assert.*
import org.junit.Test

class OpeningGuidanceTest {
    private val opening = QuestStage(
        id = "report_to_jed", title = "Report to Jed",
        tasks = listOf(
            "talk_to_jed", "reach_workshop", "inspect_loader_relay", "clear_faulted_loader",
            "use_tinkering_table", "patch_flux_liner", "confirm_governor_bypass", "test_cutter"
        ).map { QuestTask(it, it) } + QuestTask("lead", "An optional lead", optional = true)
    )

    @Test fun simultaneousYardActionsAreVisibleAndHistoryIsPreserved() {
        val done = setOf("talk_to_jed")
        fun ids(room: String) = opening.visibleTasks("w1_mq01", done, emptySet(), false, room).map { it.id }
        assertEquals(listOf("talk_to_jed", "reach_workshop", "lead"), ids("pit_jed_bunk"))
        assertEquals(listOf("talk_to_jed", "reach_workshop", "inspect_loader_relay", "clear_faulted_loader", "lead"),
            ids("workshop_yard"))
        assertEquals(opening.tasks, opening.visibleTasks("w1_mq01", done, emptySet(), true, null))
        assertEquals(opening.tasks, opening.visibleTasks("other", done, emptySet(), false, null))
    }

    @Test fun confirmingTheGovernorAloneDoesNotRevealThePowerCut() {
        val done = opening.tasks.map { it.id }.toSet() - "test_cutter" - "lead"
        val ready = setOf("ms_w1_mq01_governor_confirmed", "ms_w1_factory_sweep_seen")
        val live = ready + "ms_w1_mq01_cutter_under_load"
        fun cue(flags: Set<String>) = opening.visibleTasks("w1_mq01", done, flags, false, "workshop_floor")
            .first { it.id == "test_cutter" }.text
        fun help(flags: Set<String>) = requireNotNull(openingHint("w1_mq01", "test_cutter", flags, "workshop_floor"))
        assertEquals("Test the cutter under load.", cue(ready))
        assertFalse("power" in help(ready).directions)
        assertEquals("Cut the power.", cue(live))
        assertTrue("Cut bench power" in help(live).directions)
        assertEquals("test_cutter", opening.tasks.first { it.id == "test_cutter" }.text)
    }
}
