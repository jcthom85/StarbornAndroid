package com.example.starborn.domain.playtest

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.domain.dialogue.DialogueConditionEvaluator
import com.example.starborn.domain.dialogue.DialogueService
import com.example.starborn.domain.dialogue.DialogueSession
import com.example.starborn.domain.dialogue.DialogueTriggerHandler
import com.example.starborn.domain.dialogue.DialogueTriggerParser
import com.example.starborn.domain.event.EventHooks
import com.example.starborn.domain.event.EventManager
import com.example.starborn.domain.event.EventPayload
import com.example.starborn.domain.model.DialogueLine
import com.example.starborn.domain.model.GameEvent
import com.example.starborn.domain.model.Quest
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.domain.session.GameSessionStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SprintP4ClueAndActionSequencesTest {
    private val reader = AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance)
    private val quests by lazy { reader.readList<Quest>("quests.json").associateBy { it.id } }
    private val events by lazy { reader.readList<GameEvent>("events.json") }
    private val dialogues by lazy { reader.readList<DialogueLine>("dialogue.json") }

    @Test
    fun spoilerHygieneRemovesDirectGiveawaysWhilePreservingClues() {
        val dlgById = dialogues.associateBy { it.id }
        val evById = events.associateBy { it.id }

        // W1: Zeke override prompt does not hand out "grid fault"
        val zekeChoice = dlgById.getValue("zeke_w1_mq02_override_choice").text
        assertFalse("Zeke prompt must not spoil 'grid fault'", zekeChoice.contains("grid fault", ignoreCase = true))

        // W1: Rebel terminal boot no longer duplicates output-ports answer verbatim
        val locateMsg = evById.getValue("w1_sq04_locate_terminal").actions.first { it.type == "show_message" }.message.orEmpty()
        assertFalse("Boot prompt should point to output ports rather than pasting socket answer",
            locateMsg.contains("removable board socket", ignoreCase = true))
        val portsMsg = evById.getValue("w1_sq04_read_ports").actions.first { it.type == "show_message" }.message.orEmpty()
        assertTrue(portsMsg.contains("removable board socket", ignoreCase = true))

        // W2: Entry lines frame sockets/controls without blurting out solutions
        assertFalse(dlgById.getValue("w2_stasis_entry").text.contains("outer pressure bypass", ignoreCase = true))
        assertFalse(dlgById.getValue("w2_gate_entry").text.contains("BLEED, then STARVE", ignoreCase = true))
        assertFalse(dlgById.getValue("w2_mural_entry").text.contains("west crystal carries", ignoreCase = true))
        assertTrue(evById.getValue("w2_sq04_crystal_west").actions.first { it.type == "show_message" }.message.orEmpty()
            .contains("bass tone", ignoreCase = true))
        assertTrue(evById.getValue("w2_sq04_crystal_east").actions.first { it.type == "show_message" }.message.orEmpty()
            .contains("paired", ignoreCase = true))
        assertTrue(evById.getValue("w2_sq04_crystal_north").actions.first { it.type == "show_message" }.message.orEmpty()
            .contains("high harmonic", ignoreCase = true))

        // W3: Murder quest task does not name Sorrell or spoil the 2-step sequence
        val exposeTask = quests.getValue("w3_sq16").stages.flatMap { it.tasks }.single { it.id == "expose_vance" }.text
        assertFalse("HUD task must not name Sorrell", exposeTask.contains("Sorrell", ignoreCase = true))
        assertFalse("HUD task must not spoil access log step", exposeTask.contains("access log", ignoreCase = true))

        // W5: Firewall maze map keeps bus topology without the 21-word answer recipe
        val mazeMsg = evById.getValue("w5_mq23_navigate_maze").actions.first { it.type == "show_message" }.message.orEmpty()
        assertTrue(mazeMsg.contains("Line 1 feeds Alpha and Elara's relay in parallel"))
        assertFalse(mazeMsg.contains("shunt Alpha onto Elara's cold rail first", ignoreCase = true))
    }

    @Test
    fun w3SalonAllFourSuspectsCanBeTestedAndCoverRecoveryAndBirdsongHaveRealDistractors() {
        val store = GameSessionStore().apply {
            restore(GameSessionState(
                activeQuests = setOf("w3_sq16"),
                completedMilestones = setOf(
                    "ms_w3_sq16_glass_inspected",
                    "ms_w3_sq16_terminal_inspected",
                    "ms_w3_sq16_rig_inspected"
                )
            ))
        }
        lateinit var service: DialogueService
        val manager = EventManager(events, store, EventHooks(
            onQuestTaskUpdated = { q, t -> if (q != null && t != null) store.setQuestTaskCompleted(q, t, true) }
        ))
        service = DialogueService(
            dialogues,
            DialogueConditionEvaluator { raw ->
                raw.isNullOrBlank() || raw.split(',').all { token ->
                    val t = token.trim()
                    when {
                        t.startsWith("milestone_set:") -> t.removePrefix("milestone_set:") in store.state.value.completedMilestones
                        t.startsWith("milestone:") -> t.removePrefix("milestone:") in store.state.value.completedMilestones
                        t.startsWith("milestone_not_set:") -> t.removePrefix("milestone_not_set:") !in store.state.value.completedMilestones
                        else -> true
                    }
                }
            },
            DialogueTriggerHandler { raw -> manager.performActions(DialogueTriggerParser.parse(raw)) }
        )

        // Dax, Dr. Lyra, and Selene all offer live confrontation options once evidence is gathered, and clear diegetically
        for ((speaker, choiceId, rebuttalId) in listOf(
            Triple("Dax", "dax_confront_evidence", "dax_accuse_rebuttal"),
            Triple("Dr. Lyra", "lyra_confront_evidence", "dr_lyra_accuse_rebuttal"),
            Triple("Selene", "selene_confront_evidence", "singer_selene_accuse_rebuttal")
        )) {
            val session = requireNotNull(service.startDialogue(speaker))
            assertTrue("$speaker should offer $choiceId", session.choices().any { it.id == choiceId })
            session.choose(choiceId)
            assertEquals(rebuttalId, session.current()?.id)
            session.advance()
            assertTrue(session.isFinished())
            assertFalse("Wrong suspect $speaker must not complete w3_sq16", "w3_sq16" in store.state.value.completedQuests)
        }

        // Cover recovery now has 3 plausible cover choices plus leave
        val cover = requireNotNull(service.startDialogueAt("w3_cover_recover"))
        assertEquals(4, cover.choices().size)
        cover.choose("recover_audit")
        assertEquals("w3_cover_audit_rebuttal", cover.current()?.id)
        cover.advance()
        assertEquals("w3_cover_recover", cover.current()?.id)
        cover.choose("correct")
        assertEquals("w3_cover_service_verified", cover.current()?.id)

        // Heliostat Catwalk birdsong prompt now has 2 mechanical distractors that loop cleanly before clean_capstan
        val birdsong = requireNotNull(service.startDialogueAt("w5_landmark_birdsong_prompt"))
        assertEquals(4, birdsong.choices().size)
        birdsong.choose("crank_tension")
        assertEquals("w5_landmark_birdsong_tension_retry", birdsong.current()?.id)
        birdsong.advance()
        assertEquals("w5_landmark_birdsong_prompt", birdsong.current()?.id)
        birdsong.choose("clean_capstan")
        assertTrue("ms_w5_landmark_birdsong_rig" in store.state.value.completedMilestones)
    }

    @Test
    fun w4ToW6PlayableActionSequencesRejectWrongChoicesAndCreditOnCorrectDeduction() {
        val store = GameSessionStore().apply {
            restore(GameSessionState(
                roomId = "source_memory_stair",
                activeQuests = setOf("w4_mq16", "w4_mq18", "w5_sq22", "w6_mq27", "w6_sq29"),
                questTasksCompleted = mapOf(
                    "w4_mq16" to setOf("land_shelf"),
                    "w6_mq27" to setOf("enter_mines")
                ),
                completedMilestones = setOf("ms_w5_false_sun_traced", "ms_w6_aethel_names_traced")
            ))
        }
        var activeDialogue: DialogueSession? = null
        lateinit var dialogueService: DialogueService
        val manager = EventManager(events, store, EventHooks(
            onStartDialogue = { raw -> activeDialogue = dialogueService.startDialogueAt(raw.removePrefix("line:")) },
            onQuestTaskUpdated = { q, t -> if (q != null && t != null) store.setQuestTaskCompleted(q, t, true) }
        ))
        dialogueService = DialogueService(
            dialogues,
            DialogueConditionEvaluator { true },
            DialogueTriggerHandler { raw -> manager.performActions(DialogueTriggerParser.parse(raw)) }
        )

        fun finishCurrent() {
            val s = requireNotNull(activeDialogue)
            while (!s.isFinished() && s.choices().isEmpty()) {
                s.advance()
            }
        }

        // 1. W4 Slag River (2 beats)
        manager.handleTrigger("player_action", EventPayload.Action("w4_mq16_cross_slag_river_scene"))
        requireNotNull(activeDialogue).choose("rush_lull")
        requireNotNull(activeDialogue).advance()
        assertEquals("w4_slag_step_1", activeDialogue?.current()?.id)
        assertFalse("ms_w4_slag_crossed" in store.state.value.completedMilestones)
        requireNotNull(activeDialogue).choose("correct")
        requireNotNull(activeDialogue).choose("correct")
        finishCurrent()
        assertTrue("ms_w4_slag_crossed" in store.state.value.completedMilestones)

        // 2. W4 Assembly Line (2 beats)
        manager.handleTrigger("player_action", EventPayload.Action("w4_mq18_navigate_conveyors_scene"))
        requireNotNull(activeDialogue).choose("step_amber")
        requireNotNull(activeDialogue).advance()
        assertEquals("w4_belt_step_1", activeDialogue?.current()?.id)
        requireNotNull(activeDialogue).choose("correct")
        requireNotNull(activeDialogue).choose("correct")
        finishCurrent()
        assertTrue("ms_w4_conveyors_timed" in store.state.value.completedMilestones)

        // 3. W5 Solarium 3-Mirror Redirect (3 beats)
        manager.handleTrigger("player_action", EventPayload.Action("w5_sq22_realign_mirrors_scene"))
        requireNotNull(activeDialogue).choose("correct")
        requireNotNull(activeDialogue).choose("diffuse_now") // Wrong: feeds void-moss!
        requireNotNull(activeDialogue).advance()
        assertEquals("w5_mirrors_step_2", activeDialogue?.current()?.id)
        assertFalse("ms_w5_mirrors_realigned" in store.state.value.completedMilestones)
        requireNotNull(activeDialogue).choose("correct")
        requireNotNull(activeDialogue).choose("correct")
        finishCurrent()
        assertTrue("ms_w5_mirrors_realigned" in store.state.value.completedMilestones)

        // 4. W6 Manager Patrol Route (2 beats)
        manager.handleTrigger("player_action", EventPayload.Action("w6_mq27_evade_manager_scene"))
        requireNotNull(activeDialogue).choose("spotless_bay")
        requireNotNull(activeDialogue).advance()
        assertEquals("w6_patrol_step_1", activeDialogue?.current()?.id)
        assertFalse("evade_manager" in store.state.value.questTasksCompleted["w6_mq27"].orEmpty())
        requireNotNull(activeDialogue).choose("correct")
        requireNotNull(activeDialogue).choose("correct")
        finishCurrent()
        assertTrue("evade_manager" in store.state.value.questTasksCompleted["w6_mq27"].orEmpty())

        // 5. W6 Aethel Grave Chorus Check (3 options)
        manager.handleTrigger("player_action", EventPayload.Action("w6_sq29_tune_grave_scene"))
        requireNotNull(activeDialogue).advance()
        requireNotNull(activeDialogue).advance()
        assertEquals("w6_sq29_tune_grave_choice", activeDialogue?.current()?.id)
        requireNotNull(activeDialogue).choose("w6_sq29_flatten_unison")
        requireNotNull(activeDialogue).advance()
        assertEquals("w6_sq29_tune_grave_choice", activeDialogue?.current()?.id)
        assertFalse("ms_w6_aethel_grave_tuned" in store.state.value.completedMilestones)
        requireNotNull(activeDialogue).choose("w6_sq29_tune_grave_confirm")
        finishCurrent()
        assertTrue("ms_w6_aethel_grave_tuned" in store.state.value.completedMilestones)
    }
}
