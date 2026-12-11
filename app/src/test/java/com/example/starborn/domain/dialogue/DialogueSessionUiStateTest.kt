package com.example.starborn.domain.dialogue

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.domain.model.DialogueLine
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DialogueSessionUiStateTest {
    private val reader = AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance)
    private val lines = reader.readList<DialogueLine>("dialogue.json")

    private fun newService() = DialogueService(
        dialogueLines = lines,
        conditionEvaluator = DialogueConditionEvaluator { true },
        triggerHandler = DialogueTriggerHandler { }
    )

    @Test
    fun pamTopicHubTracksVisitedRevisitedFavorAndExitOptions() {
        val service = newService()
        val session = service.startDialogueAt("pam_default_talk")
        assertNotNull(session)
        session!!

        assertTrue(session.isTopicHub())
        assertFalse(session.isCurrentLineRevisited())

        val choices = session.choices()
        val biscuits = choices.first { it.id == "pam_opt_biscuits" }
        val rooster = choices.first { it.id == "pam_opt_rooster" }
        val leave = choices.first { it.id == "pam_opt_leave" }

        assertTrue("Pam's biscuits option should highlight as favor/reward", session.hasFavorOrReward(biscuits))
        assertFalse("Banter topic should not highlight as favor", session.hasFavorOrReward(rooster))
        assertTrue("Leave option should be classified as exit", session.isExitOption(leave))

        // Ask about the rooster, advance back to pam_default_talk -> visited + revisit flag set
        val reply = session.choose(rooster.id)
        assertNotNull(reply)
        assertFalse(session.isCurrentLineRevisited())

        val backToHub = session.advance()
        assertNotNull(backToHub)
        assertTrue("Returning to hub greeting should skip typewriter replay", session.isCurrentLineRevisited())
        assertTrue("Asked topic should be marked visited", session.isOptionVisited(rooster.id))
        assertFalse("Unasked topic should not be marked visited", session.isOptionVisited(biscuits.id))
    }

    @Test
    fun storyQuizzesAndPetInteractionsAreNeverSpoiledWithFavorBadges() {
        val service = newService()

        val zeke = service.startDialogueAt("zeke_w1_mq02_override_choice")
        assertNotNull(zeke)
        zeke!!.choices().forEach { opt ->
            assertFalse("Quiz choice ${opt.id} must not be spoiled as favor/reward", zeke.hasFavorOrReward(opt))
        }

        val meeko = service.startDialogueAt("meeko_default_talk")
        assertNotNull(meeko)
        meeko!!.choices().forEach { opt ->
            assertFalse("Pet interaction ${opt.id} must not be spoiled as favor/reward", meeko.hasFavorOrReward(opt))
        }
    }

    @Test
    fun stasisPuzzleTracksChoicesByLineSuppressesChecksAndFiresAlignmentOnce() {
        val triggers = mutableListOf<String>()
        val service = DialogueService(
            dialogueLines = lines,
            conditionEvaluator = DialogueConditionEvaluator { true },
            triggerHandler = DialogueTriggerHandler { triggers += it }
        )
        val session = service.startDialogueAt("w2_stasis_1")!!

        assertTrue(session.isPuzzleChoice())
        assertFalse(session.isTopicHub())
        org.junit.Assert.assertEquals("Pressure ring", session.choiceHeading())

        // Wrong answer -> retry hint -> back to pressure ring, still unmarked
        val retry = session.choose("wrong")
        org.junit.Assert.assertEquals("w2_stasis_1_retry", retry?.id)
        val backToRing1 = session.advance()
        org.junit.Assert.assertEquals("w2_stasis_1", backToRing1?.id)
        session.choices().forEach { opt ->
            assertFalse("Puzzle option ${opt.id} must not show visited check after retry", session.isOptionVisited(opt.id))
        }

        // Diagram review still works after a wrong attempt
        val diagram = session.choose("review_diagram")
        org.junit.Assert.assertEquals("w2_stasis_1_diagram", diagram?.id)
        org.junit.Assert.assertEquals("w2_stasis_1", session.advance()?.id)

        // Advance to Memory ring: reused IDs ("correct", "wrong") must open unmarked
        val ring2 = session.choose("correct")
        org.junit.Assert.assertEquals("w2_stasis_2", ring2?.id)
        assertTrue(session.isPuzzleChoice())
        assertFalse(session.isTopicHub())
        org.junit.Assert.assertEquals("Memory ring", session.choiceHeading())
        session.choices().forEach { opt ->
            assertFalse("Memory ring option ${opt.id} must open unmarked", session.isOptionVisited(opt.id))
        }

        // Advance to Return ring and complete once
        val ring3 = session.choose("correct")
        org.junit.Assert.assertEquals("w2_stasis_3", ring3?.id)
        org.junit.Assert.assertEquals("Return ring", session.choiceHeading())
        session.choices().forEach { opt ->
            assertFalse("Return ring option ${opt.id} must open unmarked", session.isOptionVisited(opt.id))
        }

        val end = session.choose("correct")
        org.junit.Assert.assertNull(end)
        assertTrue(session.isFinished())
        org.junit.Assert.assertEquals(listOf("player_action:w2_mq03_apply_alignment"), triggers)

        // Step away route still exits cleanly without firing triggers
        val exitSession = service.startDialogueAt("w2_stasis_1")!!
        val exitOpt = exitSession.choices().first { it.id == "leave" }
        assertTrue(exitSession.isExitOption(exitOpt))
        exitSession.choose("leave")
        assertTrue(exitSession.isFinished())
        org.junit.Assert.assertEquals(1, triggers.size)
    }

    @Test
    fun topicHubsWithReusedOptionIdsTrackVisitsPerOriginatingLine() {
        val hub1 = DialogueLine(
            id = "hub_1",
            speaker = "Guide",
            text = "First hub",
            options = listOf(
                com.example.starborn.domain.model.DialogueOption("ask_status", "Status?", next = "hub_1_reply"),
                com.example.starborn.domain.model.DialogueOption("advance", "Next hub", next = "hub_2"),
                com.example.starborn.domain.model.DialogueOption("leave", "Leave", exit = true)
            )
        )
        val hub1Reply = DialogueLine(id = "hub_1_reply", speaker = "Guide", text = "All good.", next = "hub_1")
        val hub2 = DialogueLine(
            id = "hub_2",
            speaker = "Guide",
            text = "Second hub",
            options = listOf(
                com.example.starborn.domain.model.DialogueOption("ask_status", "Status here?", next = "hub_2_reply"),
                com.example.starborn.domain.model.DialogueOption("leave", "Leave", exit = true)
            )
        )
        val hub2Reply = DialogueLine(id = "hub_2_reply", speaker = "Guide", text = "Quiet.", next = "hub_2")

        val service = DialogueService(
            dialogueLines = listOf(hub1, hub1Reply, hub2, hub2Reply),
            conditionEvaluator = DialogueConditionEvaluator { true },
            triggerHandler = DialogueTriggerHandler { }
        )
        val session = service.startDialogueAt("hub_1")!!
        assertTrue(session.isTopicHub())
        assertFalse(session.isPuzzleChoice())

        session.choose("ask_status")
        session.advance()
        assertTrue("Visited topic stays marked on hub_1", session.isOptionVisited("ask_status"))

        session.choose("advance")
        org.junit.Assert.assertEquals("hub_2", session.current()?.id)
        assertTrue(session.isTopicHub())
        assertFalse("Reused option ID must not inherit visited mark on hub_2", session.isOptionVisited("ask_status"))
    }

    @Test
    fun genericRetryPuzzleIsNotClassifiedAsTopicHub() {
        val puzzle = DialogueLine(
            id = "relay_check",
            speaker = "Relay Terminal",
            text = "Pick the bypass frequency.",
            options = listOf(
                com.example.starborn.domain.model.DialogueOption("freq_a", "40 Hz", next = "relay_check_retry"),
                com.example.starborn.domain.model.DialogueOption("freq_b", "60 Hz")
            )
        )
        val retry = DialogueLine(id = "relay_check_retry", speaker = "Relay Terminal", text = "Try again.", next = "relay_check")
        val service = DialogueService(
            dialogueLines = listOf(puzzle, retry),
            conditionEvaluator = DialogueConditionEvaluator { true },
            triggerHandler = DialogueTriggerHandler { }
        )
        val session = service.startDialogueAt("relay_check")!!
        assertTrue(session.isPuzzleChoice())
        assertFalse(session.isTopicHub())
        org.junit.Assert.assertEquals("Choose a setting", session.choiceHeading())

        session.choose("freq_a")
        session.advance()
        assertFalse(session.isOptionVisited("freq_a"))
    }
}
