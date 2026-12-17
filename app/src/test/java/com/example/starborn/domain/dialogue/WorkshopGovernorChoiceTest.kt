package com.example.starborn.domain.dialogue

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.domain.model.DialogueLine
import com.example.starborn.domain.model.GameEvent
import com.example.starborn.domain.model.Room
import com.example.starborn.feature.exploration.presentation.resolveRoomBackground
import com.example.starborn.feature.exploration.presentation.roomSetpiecePresentation
import com.example.starborn.feature.exploration.viewmodel.DialogueUi
import com.example.starborn.feature.exploration.viewmodel.ExplorationUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkshopGovernorChoiceTest {
    private val reader = AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance)
    private val lines = reader.readList<DialogueLine>("dialogue.json")
    private val events = reader.readList<GameEvent>("events.json")

    @Test
    fun factorySweepPreviewsTheRealLeverWithoutGivingControl() {
        val room = reader.readList<Room>("rooms.json").single { it.id == "workshop_floor" }
        fun dialogue(id: String) = DialogueUi(lines.single { it.id == id }, null, null)
        val initial = ExplorationUiState(
            currentRoom = room,
            activeDialogue = dialogue("w1_workshop_governor_choice")
        )
        val preview = initial.copy(
            activeDialogue = dialogue("w1_workshop_factory_sweep_jed"),
            completedMilestones = setOf("ms_w1_factory_sweep_seen")
        )
        assertEquals(room.backgroundImage, resolveRoomBackground(initial))
        assertEquals(null, roomSetpiecePresentation(initial))
        assertTrue(requireNotNull(resolveRoomBackground(preview)).contains("cutter_clean_pass"))
        assertTrue(requireNotNull(roomSetpiecePresentation(preview)).actions.isEmpty())
        assertEquals(room.backgroundImage, resolveRoomBackground(preview.copy(activeDialogue = null)))
        val live = preview.copy(completedMilestones = preview.completedMilestones + "ms_w1_mq01_cutter_under_load")
        assertTrue(requireNotNull(resolveRoomBackground(live)).contains("cutter_surge_arc"))
        val prompt = requireNotNull(roomSetpiecePresentation(live))
        assertEquals("Jed", prompt.speaker)
        assertEquals("Nova! The red lever!", prompt.caption)
    }

    @Test
    fun factorySweepPreviewShowsShortfallThenReturnsToCommitmentChoice() {
        val milestones = mutableSetOf<String>()
        val triggers = mutableListOf<String>()
        val service = DialogueService(
            dialogueLines = lines,
            conditionEvaluator = DialogueConditionEvaluator { cond ->
                if (cond.isNullOrBlank()) true
                else cond.split(',').all { token ->
                    val (kind, value) = token.trim().split(':', limit = 2)
                    when (kind) {
                        "milestone_not_set" -> value !in milestones
                        "milestone" -> value in milestones
                        else -> true
                    }
                }
            },
            triggerHandler = DialogueTriggerHandler { trigger ->
                triggers += trigger
                trigger.split(',').forEach { token ->
                    val (kind, value) = token.trim().split(':', limit = 2)
                    if (kind == "set_milestone") milestones += value
                }
            }
        )

        val session = service.startDialogueAt("w1_workshop_governor_choice")!!
        assertTrue(session.isPuzzleChoice())
        assertEquals("Cutter governor", session.choiceHeading())
        assertTrue(session.choices().any { it.id == "factory_sweep" })
        assertTrue(session.choices().any { it.id == "push_past_limit" })
        assertTrue(session.choices().any { it.id == "leave" })

        // Run factory sweep preview
        val readout = session.choose("factory_sweep")
        assertEquals("w1_workshop_factory_sweep_readout", readout?.id)
        val nova = session.advance()
        assertEquals("w1_workshop_factory_sweep_nova", nova?.id)
        assertTrue("ms_w1_factory_sweep_seen" in milestones)
        val jed = session.advance()
        assertEquals("w1_workshop_factory_sweep_jed", jed?.id)
        val backToChoice = session.advance()
        assertEquals("w1_workshop_governor_choice", backToChoice?.id)

        // Factory sweep should not repeat once seen; commitment fires confirm_governor once
        assertFalse(session.choices().any { it.id == "factory_sweep" })
        session.choose("push_past_limit")
        assertTrue(session.isFinished())
        val triggerTokens = triggers.flatMap { it.split(',') }.map { it.trim() }
        assertEquals(1, triggerTokens.count { it == "player_action:w1_mq01_confirm_governor" })
    }

    @Test
    fun stepBackExitsWithoutCommitmentOrFactorySweep() {
        val triggers = mutableListOf<String>()
        val service = DialogueService(
            dialogueLines = lines,
            conditionEvaluator = DialogueConditionEvaluator { true },
            triggerHandler = DialogueTriggerHandler { triggers += it }
        )
        val session = service.startDialogueAt("w1_workshop_governor_choice")!!
        session.choose("leave")
        assertTrue(session.isFinished())
        assertTrue(triggers.isEmpty())
    }

    @Test
    fun cutoffClearsUnderLoadMilestoneInsideCinematicOnCompleteForProcessDeathSafety() {
        val cutoff = events.single { it.id == "w1_mq01_cut_test_power" }
        assertFalse(
            "ms_w1_mq01_cutter_under_load must not be cleared before scene_cutter_surge completes",
            cutoff.actions.any { it.type == "clear_milestone" && it.milestone == "ms_w1_mq01_cutter_under_load" }
        )
        val playCinematic = cutoff.actions.single { it.type == "play_cinematic" && it.sceneId == "scene_cutter_surge" }
        assertTrue(
            "ms_w1_mq01_cutter_under_load must be cleared atomically inside on_complete",
            playCinematic.onComplete.orEmpty().any { it.type == "clear_milestone" && it.milestone == "ms_w1_mq01_cutter_under_load" }
        )
    }
}
