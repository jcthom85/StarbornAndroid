package com.example.starborn.domain.dialogue

import com.example.starborn.core.MoshiProvider
import com.example.starborn.domain.event.EventHooks
import com.example.starborn.domain.event.EventManager
import com.example.starborn.domain.event.EventPayload
import com.example.starborn.domain.model.DialogueLine
import com.example.starborn.domain.model.GameEvent
import com.example.starborn.domain.session.GameSessionPersistence
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.domain.session.GameSessionStore
import com.squareup.moshi.Types
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlinx.coroutines.runBlocking

class Hub1CriticalFlowTest {

    private fun openingState() = GameSessionState(
        worldId = "world_1",
        hubId = "hub_1_homestead",
        roomId = "pit_nova_bunk",
        playerId = "nova",
        activeQuests = setOf("w1_mq01"),
        trackedQuestId = "w1_mq01",
        questStageById = mapOf("w1_mq01" to "wake_in_the_pit")
    )

    @Test
    fun projectorAddsAnOldArgumentButEveryBreakfastGivesNovaAPlan() {
        for (seen in listOf(false, true)) {
            val h = Hub1Harness(initialState = openingState())
            h.events.handleTrigger("player_action", EventPayload.Action("w1_mq01_turn_on_bunk_light"))
            if (seen) h.events.handleTrigger("player_action", EventPayload.Action("w1_bunk_projector"))
            assertEquals(seen, "ms_w1_projector_seen" in h.store.state.value.completedMilestones)
            val session = requireNotNull(h.dialogue.startDialogueAt("jed_w1_mq01_intro_1"))
            val lines = mutableListOf<String>()
            while (session.choices().isEmpty() && lines.size < 10) {
                lines += requireNotNull(session.current()).text
                session.advance()
            }
            assertEquals(seen, "Seven’s a constellation." in lines)
            assertEquals(seen, "Seven’s a wiring problem." in lines)
            assertTrue(lines.any { "Mess Hall ceiling" in it && "shift" in it })
            assertEquals(
                listOf("jed_opt_split_ration", "jed_opt_invoice", "jed_opt_hum"),
                session.choices().filterNot(session::isExitOption).map { it.id }
            )
        }
    }

    @Test
    fun onlyRecruitedZekeRecognizesTheSecondReview() {
        for (recruited in listOf(false, true)) {
            val h = Hub1Harness()
            if (recruited) h.store.setMilestone("ms_w1_zeke_recruited")
            val session = requireNotNull(h.dialogue.startDialogueAt("bogs_w1_mq03_intro_4"))
            session.advance()
            if (recruited) {
                assertEquals("zeke_w1_second_review", session.current()?.id)
                session.advance()
            }
            assertEquals("bogs_w1_mq03_intro_5", session.current()?.id)
        }
    }

    @Test
    fun everyBreakfastCallbackCanReachTheCutterFarewell() {
        for ((choice, callback) in listOf("split_ration" to "ration", "invoice" to "invoice", "hum" to "hum", "" to "default")) {
            val h = Hub1Harness()
            if (choice.isNotEmpty()) h.store.setMilestone("ms_w1_jed_choice_$choice")
            val session = requireNotNull(h.dialogue.startDialogueAt("jed_w1_mq04_sacrifice_5"))
            session.advance()
            assertEquals("jed_w1_mq04_cb_$callback", session.current()?.id)
            session.advance()
            assertEquals("jed_w1_mq04_sacrifice_6", session.current()?.id)
            session.choose("jed_opt_farewell_fight")
            assertTrue(requireNotNull(session.current()).text.contains("fixing that cutter"))
            session.advance()
            assertEquals("Go, Nova. Let me get you this far.", session.current()?.text)
        }
    }

    @Test
    fun openingSafetyFaultPrecedesMovementAndDefersJournal() {
        val harness = Hub1Harness(initialState = openingState())

        harness.events.handleTrigger("player_action", EventPayload.Action("new_game_spawn_player_and_fade"))
        assertTrue(harness.tutorialRequests.none { it.first == "hotspot_actions" })
        assertTrue(harness.tutorialRequests.none { it.first == "movement" })

        harness.events.handleTrigger("player_action", EventPayload.Action("w1_mq01_check_bunk"))
        assertTrue(harness.tutorialRequests.none { it.first == "movement" })

        harness.events.handleTrigger("player_action", EventPayload.Action("w1_mq01_turn_on_bunk_light"))
        assertTrue(harness.tutorialRequests.none { it.first == "movement" })
        assertTrue(harness.store.state.value.completedMilestones.contains("ms_w1_mq01_fault_visible"))

        harness.events.handleTrigger("player_action", EventPayload.Action("w1_mq01_inspect_safety_fault"))
        assertTrue(harness.tutorialRequests.contains("movement" to "Nova's Bunk"))
        val state = harness.store.state.value
        assertTrue(state.questTasksCompleted["w1_mq01"].orEmpty().contains("turn_on_bunk_light"))
        assertTrue(state.questTasksCompleted["w1_mq01"].orEmpty().contains("inspect_safety_fault"))
        assertTrue(state.completedMilestones.contains("ms_w1_mq01_bunk_light_on"))
        assertTrue(state.completedMilestones.contains("ms_w1_mq01_safety_fault_inspected"))
        assertEquals(true, state.roomStates["pit_nova_bunk"].orEmpty()["light_on"])
        assertEquals(true, state.roomStates["pit_nova_bunk"].orEmpty()["conduit_isolated"])
        assertEquals(false, state.roomStates["pit_nova_bunk"].orEmpty()["dark"])
        val movementTutorialCount = harness.tutorialRequests.count { it == "movement" to "Nova's Bunk" }
        harness.store.setRoomState("pit_nova_bunk", "light_on", false)
        harness.store.setRoomState("pit_nova_bunk", "dark", true)
        harness.events.handleTrigger("player_action", EventPayload.Action("w1_mq01_turn_on_bunk_light"))
        val relitState = harness.store.state.value
        assertEquals(true, relitState.roomStates["pit_nova_bunk"].orEmpty()["light_on"])
        assertEquals(false, relitState.roomStates["pit_nova_bunk"].orEmpty()["dark"])
        assertEquals(movementTutorialCount, harness.tutorialRequests.count { it == "movement" to "Nova's Bunk" })
        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("pit_shaft"))
        assertTrue(harness.tutorialRequests.none { it.first == "scene_market_journal" })
    }

    @Test
    fun hotspotTutorialIsSkippedIfBunkLightTurnsOnBeforeFadeCompletes() {
        val harness = Hub1Harness(initialState = openingState(), autoCompleteCinematics = false)

        harness.events.handleTrigger("player_action", EventPayload.Action("new_game_spawn_player_and_fade"))
        assertTrue(harness.tutorialRequests.none { it.first == "hotspot_actions" })

        harness.events.handleTrigger("player_action", EventPayload.Action("w1_mq01_turn_on_bunk_light"))
        assertTrue(harness.store.state.value.completedMilestones.contains("ms_w1_mq01_bunk_light_on"))
        harness.events.handleTrigger("player_action", EventPayload.Action("w1_mq01_inspect_safety_fault"))

        harness.completePendingCinematics()
        assertTrue(harness.tutorialRequests.none { it.first == "hotspot_actions" })
        assertTrue(harness.tutorialRequests.contains("movement" to "Nova's Bunk"))
    }

    @Test
    fun wakeUpCallCompletesFromBunkToJedToCryoInductorRepair() {
        val harness = Hub1Harness(initialState = openingState())

        harness.events.handleTrigger("player_action", EventPayload.Action("w1_mq01_turn_on_bunk_light"))
        harness.events.handleTrigger("player_action", EventPayload.Action("w1_mq01_inspect_safety_fault"))
        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("pit_shaft"))
        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("pit_jed_bunk"))

        var state = harness.store.state.value
        assertTrue(state.questTasksCompleted["w1_mq01"].orEmpty().contains("find_jed"))
        assertTrue(!state.questTasksCompleted["w1_mq01"].orEmpty().contains("reach_workshop"))
        assertTrue(harness.tutorialRequests.none { it.first == "npc_talk" })

        val jed = harness.dialogue.startDialogue("Jed")
        assertEquals("jed_w1_mq01_intro_1", jed?.current()?.id)
        jed?.advanceUntilFinished()

        state = harness.store.state.value
        assertTrue(state.questTasksCompleted["w1_mq01"].orEmpty().contains("talk_to_jed"))
        assertTrue(state.questTasksCompleted["w1_mq01"].orEmpty().contains("equip_starter_gear"))
        assertFalse("Nova starts equipped; Jed no longer forces manual starter kit", com.example.starborn.domain.tutorial.OpeningEquipmentGuide.MANUAL_KIT in state.completedMilestones)
        assertTrue(state.inventory["cryo_inductor"].orZero() >= 1)
        assertTrue(state.inventory["ration_pack"].orZero() >= 1)
        assertTrue(state.inventory["scrap_metal"].orZero() >= 2)

        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("pit_shaft"))
        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("workshop_yard"))
        harness.events.handleTrigger("player_action", EventPayload.Action("w1_mq01_inspect_loader_relay"))
        assertTrue(harness.narrationMessages.any { it.contains("safety governor bypassed", ignoreCase = true) })
        assertTrue(harness.store.state.value.questTasksCompleted["w1_mq01"].orEmpty().contains("inspect_loader_relay"))
        harness.events.handleTrigger(
            "encounter_victory",
            EventPayload.EncounterOutcome(
                enemyIds = listOf("faulted_loader"),
                outcome = EventPayload.EncounterOutcome.Outcome.VICTORY,
                roomId = "workshop_yard"
            )
        )
        harness.store.setRoom("workshop_floor")
        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("workshop_floor"))
        assertTrue(harness.autoStartedDialogueIds.contains("jed_w1_mq01_workshop_brief_1"))
        harness.events.handleTrigger("player_action", EventPayload.Action("tinkering_screen_entered"))

        val afterBenchEntry = harness.store.state.value
        assertTrue(afterBenchEntry.activeQuests.contains("w1_mq01"))
        assertTrue(!afterBenchEntry.completedQuests.contains("w1_mq01"))
        assertTrue(afterBenchEntry.questTasksCompleted["w1_mq01"].orEmpty().contains("reach_workshop"))
        assertTrue(!afterBenchEntry.questTasksCompleted["w1_mq01"].orEmpty().contains("use_tinkering_table"))
        assertTrue(afterBenchEntry.completedMilestones.contains("ms_w1_mq01_workshop_briefed"))
        assertTrue(afterBenchEntry.completedMilestones.contains("ms_w1_mq01_loader_cleared"))
        assertTrue(afterBenchEntry.questTasksCompleted["w1_mq01"].orEmpty().contains("clear_faulted_loader"))
        assertTrue(harness.tutorialRequests.none { it.first == "menu_save" })

        harness.events.handleTrigger("player_action", EventPayload.Action("tinkering_craft", "functional_cryo_inductor"))

        state = harness.store.state.value
        assertTrue(state.activeQuests.contains("w1_mq01"))
        assertFalse(state.completedQuests.contains("w1_mq01"))
        assertTrue(state.completedMilestones.contains("ms_w1_mq01_cryo_repaired"))
        assertTrue(state.questTasksCompleted["w1_mq01"].orEmpty().contains("use_tinkering_table"))
        assertTrue(state.unlockedSkills.contains("nova_cryo_vent"))
        assertEquals(true, state.roomStates["workshop_floor"].orEmpty()["cryo_inductor_installed"])
        assertTrue(harness.autoStartedDialogueIds.contains("jed_w1_mq01_repair_done_1"))

        harness.store.setInventory(state.inventory + ("functional_cryo_inductor" to 1))
        val starterLiners = harness.store.state.value.inventory["nova_flux_liner"].orZero()
        harness.events.handleTrigger("player_action", EventPayload.Action("w1_mq01_cutter_surge"))
        assertFalse("The live test must wait for both preparations", harness.store.state.value.completedQuests.contains("w1_mq01"))
        harness.events.handleTrigger("player_action", EventPayload.Action("w1_mq01_patch_flux_liner"))
        assertEquals("Patching repairs Jed's existing armor rather than creating a second suit", starterLiners,
            harness.store.state.value.inventory["nova_flux_liner"].orZero())
        harness.events.handleTrigger("player_action", EventPayload.Action("w1_mq01_patch_flux_liner"))
        assertEquals(starterLiners, harness.store.state.value.inventory["nova_flux_liner"].orZero())
        harness.events.handleTrigger("player_action", EventPayload.Action("w1_mq01_cutter_surge"))
        assertFalse("Grounding alone must not bypass the governor confirmation", harness.store.state.value.completedQuests.contains("w1_mq01"))
        harness.events.handleTrigger("player_action", EventPayload.Action("w1_mq01_confirm_governor"))
        assertFalse(harness.store.state.value.completedQuests.contains("w1_mq01"))
        harness.events.handleTrigger("player_action", EventPayload.Action("w1_mq01_cutter_surge"))
        assertFalse("Starting the sweep leaves the workshop playable", "w1_mq01" in harness.store.state.value.completedQuests)
        harness.events.handleTrigger("player_action", EventPayload.Action("w1_mq01_cut_test_power"))

        state = harness.store.state.value
        assertTrue(state.completedQuests.contains("w1_mq01"))
        assertTrue(state.completedMilestones.contains("ms_w1_mq01_cutter_surge"))
        assertTrue(state.completedMilestones.contains("ms_w1_mq01_complete"))
        assertTrue(state.completedMilestones.contains("ms_w1_mq02_clearance_ordered"))
        assertTrue(state.activeQuests.contains("w1_mq02"))
        assertEquals("w1_mq02", state.trackedQuestId)
        assertEquals("reach_checkpoint", state.questStageById["w1_mq02"])
        assertTrue(state.inventory["ration_pack"].orZero() >= 1)
        assertTrue(harness.autoStartedDialogueIds.contains("jed_w1_mq02_handoff_1"))
        assertTrue(harness.narrationMessages.none { it.contains("Transit Checkpoint") })

        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("workshop_yard"))
        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("checkpoint_queue"))
        assertTrue(harness.tutorialRequests.none { it.first in setOf("menu_save", "mod_slots_basics") })
        val handoffReward = harness.rewards.single { it.credits == 80 }
        assertEquals(null, handoffReward.presentation)
        assertEquals(mapOf("ration_pack" to 2, "medkit" to 1),
            handoffReward.items.associate { it.itemId to it.quantity })
    }

    @Test
    fun puzzleRoomDepartureDoesNotSoftlockWakeUpCall() {
        val harness = Hub1Harness(initialState = openingState())
        harness.store.setQuestTaskCompleted("w1_mq01", "talk_to_jed", true)
        harness.store.setQuestTaskCompleted("w1_mq01", "equip_starter_gear", true)
        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("novus_bunk"))
        harness.events.handleTrigger("encounter_victory",
            EventPayload.EncounterOutcome(enemyIds = listOf("faulted_loader"),
                outcome = EventPayload.EncounterOutcome.Outcome.VICTORY, roomId = "workshop_yard"))
        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("workshop_floor"))
        harness.events.handleTrigger("player_action", EventPayload.Action("tinkering_craft", "functional_cryo_inductor"))
        harness.store.setInventory(harness.store.state.value.inventory + ("functional_cryo_inductor" to 1))

        // Leave to workshop_loft mid-puzzle
        harness.store.setRoom("workshop_loft")
        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("workshop_loft"))
        assertEquals("workshop_loft", harness.store.state.value.roomId)

        // Return to workshop_floor
        harness.store.setRoom("workshop_floor")
        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("workshop_floor"))
        harness.events.handleTrigger("player_action", EventPayload.Action("w1_mq01_patch_flux_liner"))

        // Leave to workshop_office mid-puzzle
        harness.store.setRoom("workshop_office")
        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("workshop_office"))
        assertEquals("workshop_office", harness.store.state.value.roomId)

        // Return to workshop_floor
        harness.store.setRoom("workshop_floor")
        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("workshop_floor"))
        harness.events.handleTrigger("player_action", EventPayload.Action("w1_mq01_confirm_governor"))

        // Returning to the bench lets Nova finish the test and cut power.
        harness.events.handleTrigger("player_action", EventPayload.Action("w1_mq01_cutter_surge"))
        harness.events.handleTrigger("player_action", EventPayload.Action("w1_mq01_cut_test_power"))
        val state = harness.store.state.value
        assertTrue("Wake Up Call must complete even after departures", state.completedQuests.contains("w1_mq01"))
        assertTrue(state.completedMilestones.contains("ms_w1_mq01_cutter_surge"))
        assertTrue(state.completedMilestones.contains("ms_w1_mq01_complete"))
    }

    @Test
    fun loaderVictoryResolvesTheDiagnosticObjectiveWithoutInventingAnInspection() {
        val harness = Hub1Harness(initialState = openingState())
        fun victory(enemy: String) = harness.events.handleTrigger("encounter_victory",
            EventPayload.EncounterOutcome(enemyIds = listOf(enemy),
                outcome = EventPayload.EncounterOutcome.Outcome.VICTORY, roomId = "workshop_yard"))
        victory("echo_borer")
        assertFalse(harness.store.state.value.questTasksCompleted["w1_mq01"].orEmpty().contains("inspect_loader_relay"))
        victory("faulted_loader")
        val state = harness.store.state.value
        assertTrue(state.questTasksCompleted["w1_mq01"].orEmpty().containsAll(listOf("inspect_loader_relay", "clear_faulted_loader")))
        assertTrue(state.completedMilestones.contains("ms_w1_mq01_loader_cleared"))
        assertFalse("A victory does not prove the player read the strip", state.completedMilestones.contains("ms_w1_mq01_loader_inspected"))
        harness.store.setMilestone("ms_w1_mq01_safety_fault_inspected")
        harness.events.handleTrigger("player_action", EventPayload.Action("w1_mq01_inspect_loader_relay"))
        assertTrue("The strip remains available for optional reading after victory",
            harness.store.state.value.completedMilestones.contains("ms_w1_mq01_loader_inspected"))
    }

    @Test
    fun heavyLiftingStartsAtDockAndCompletesOnRiotGuardVictory() {
        val harness = Hub1Harness()
        harness.store.completeQuest("w1_mq01")

        val boggs = harness.dialogue.startDialogue("Foreman Boggs")
        assertEquals("bogs_w1_sq03_intro_1", boggs?.current()?.id)
        boggs?.advanceUntilFinished()

        harness.events.handleTrigger("player_action", EventPayload.Action("w1_sq03_start_loader"))
        harness.events.handleTrigger("player_action", EventPayload.Action("w1_sq03_move_cargo"))
        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("workshop_dock"))
        harness.events.handleTrigger(
            "encounter_victory",
            EventPayload.EncounterOutcome(
                enemyIds = listOf("acoustic_bulwark"),
                outcome = EventPayload.EncounterOutcome.Outcome.VICTORY,
                roomId = "workshop_dock"
            )
        )

        val state = harness.store.state.value
        val completedTasks = state.questTasksCompleted["w1_sq03"].orEmpty()
        assertTrue(state.completedQuests.contains("w1_sq03"))
        assertTrue(state.completedMilestones.contains("ms_w1_guardbreak_trained"))
        assertTrue(completedTasks.contains("talk_to_bogs"))
        assertTrue(completedTasks.contains("start_loader"))
        assertTrue(completedTasks.contains("move_cargo"))
        assertTrue(completedTasks.contains("learn_hydraulic_kick"))
        assertTrue(completedTasks.contains("break_training_shield"))
        assertTrue(completedTasks.contains("rescue_trapped_workers"))
    }

    @Test
    fun bogsRedirectsToHeavyLiftingBeforeDeepMineIfGuardBreakIsUntrained() {
        val harness = Hub1Harness()
        harness.store.completeQuest("w1_mq01")
        harness.store.completeQuest("w1_mq02")
        harness.store.setInventory(mapOf("mine_access_badge" to 1, "functional_cryo_inductor" to 1, "nova_flux_liner" to 1))

        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("admin_lobby"))

        val boggs = harness.dialogue.startDialogue("Foreman Boggs")
        assertEquals("bogs_w1_mq03_review_1", boggs?.current()?.id)
        boggs?.advanceUntilFinished()

        val state = harness.store.state.value
        assertTrue(state.activeQuests.contains("w1_mq03"))
        assertTrue(state.activeQuests.contains("w1_sq03"))
        assertEquals("w1_sq03", state.trackedQuestId)
        assertTrue(state.completedMilestones.contains("ms_w1_sq03_started"))
        assertTrue(state.questTasksCompleted["w1_sq03"].orEmpty().contains("talk_to_bogs"))
        assertTrue(!state.completedMilestones.contains("ms_w1_mq03_bogs_talked"))
    }

    @Test
    fun mandatoryGuardBreakTrainingReturnsToBoggsForDeepMineAuthorization() {
        val harness = Hub1Harness()
        harness.store.completeQuest("w1_mq01")
        harness.store.completeQuest("w1_mq02")
        harness.store.setInventory(mapOf("mine_access_badge" to 1))

        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("admin_lobby"))
        val review = harness.dialogue.startDialogue("Foreman Boggs")
        assertEquals("bogs_w1_mq03_review_1", review?.current()?.id)
        review?.advanceUntilFinished()

        // The current mandatory route skips the legacy Workshop setup.
        assertEquals("guard_break_training", harness.store.state.value.questStageById["w1_sq03"])
        assertFalse(harness.store.state.value.questTasksCompleted["w1_sq03"].orEmpty().contains("start_loader"))
        assertFalse(harness.store.state.value.questTasksCompleted["w1_sq03"].orEmpty().contains("move_cargo"))
        harness.events.handleTrigger(
            "encounter_victory",
            EventPayload.EncounterOutcome(
                enemyIds = listOf("acoustic_bulwark"),
                outcome = EventPayload.EncounterOutcome.Outcome.VICTORY,
                roomId = "admin_security"
            )
        )

        var state = harness.store.state.value
        assertTrue(state.completedQuests.contains("w1_sq03"))
        assertTrue(state.completedMilestones.contains("ms_w1_guardbreak_trained"))
        assertEquals("w1_mq03", state.trackedQuestId)
        assertTrue("Clearing Security Post unlocks the Deep Mine lift without backtracking to Boggs", state.questTasksCompleted["w1_mq03"].orEmpty().contains("talk_to_bogs"))
        assertTrue(state.completedMilestones.contains("ms_w1_mq03_bogs_talked"))
        assertEquals(true, state.roomStates["admin_lobby"].orEmpty()["bogs_talked"])
        assertTrue("Zeke joins the party for the Security Post / Deep Mine descent", "zeke" in state.partyMembers)
    }

    @Test
    fun scavengersStashMakesTradeRowPlayable() {
        val harness = Hub1Harness()
        harness.store.completeQuest("w1_mq01")

        val scrapper = harness.dialogue.startDialogue("Scrapper")
        assertEquals("scrapper_w1_sq01_intro_1", scrapper?.current()?.id)
        scrapper?.advanceUntilFinished()

        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("trade_stash"))
        harness.events.handleTrigger("player_action", EventPayload.Action("w1_sq01_open_rebel_cache"))

        val turnIn = harness.dialogue.startDialogue("Scrapper")
        assertEquals("scrapper_w1_sq01_turnin_1", turnIn?.current()?.id)
        turnIn?.advanceUntilFinished()

        val state = harness.store.state.value
        val completedTasks = state.questTasksCompleted["w1_sq01"].orEmpty()
        assertTrue(state.completedQuests.contains("w1_sq01"))
        assertTrue(state.completedMilestones.contains("ms_w1_sq01_complete"))
        assertTrue(completedTasks.contains("find_hidden_stash"))
        assertTrue(completedTasks.contains("open_rebel_cache"))
        assertTrue(completedTasks.contains("return_cache_proof"))
        assertTrue(state.inventory["pulse_grenade"].orZero() >= 2)
    }

    @Test
    fun systemFlushMakesMedBayPlayable() {
        val harness = Hub1Harness()
        harness.store.completeQuest("w1_mq01")

        val doc = harness.dialogue.startDialogue("Doc")
        assertEquals("doc_w1_sq02_intro_1", doc?.current()?.id)
        doc?.advanceUntilFinished()

        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("medbay_vents"))
        harness.events.handleTrigger("player_action", EventPayload.Action("w1_sq02_reroute_airflow"))
        assertTrue(!harness.store.state.value.questTasksCompleted["w1_sq02"].orEmpty().contains("reroute_airflow"))
        harness.events.handleTrigger("player_action", EventPayload.Action("w1_sq02_clear_toxic_blockage"))
        assertTrue(!harness.store.state.value.questTasksCompleted["w1_sq02"].orEmpty().contains("clear_toxic_blockage"))
        harness.events.handleTrigger("player_action", EventPayload.Action("w1_sq02_patch_vent"))
        assertTrue(harness.store.state.value.questTasksCompleted["w1_sq02"].orEmpty().contains("inspect_cracked_vent"))
        assertEquals(true, harness.store.state.value.roomStates["medbay_vents"].orEmpty()["vent_inspected"])
        assertTrue(!harness.store.state.value.questTasksCompleted["w1_sq02"].orEmpty().contains("clear_toxic_blockage"))
        harness.events.handleTrigger("player_action", EventPayload.Action("w1_sq02_patch_vent"))
        assertTrue(!harness.store.state.value.questTasksCompleted["w1_sq02"].orEmpty().contains("reroute_airflow"))
        harness.events.handleTrigger("player_action", EventPayload.Action("w1_sq02_reroute_airflow"))
        assertTrue(harness.store.state.value.questTasksCompleted["w1_sq02"].orEmpty().contains("reroute_airflow"))
        assertEquals(true, harness.store.state.value.roomStates["medbay_vents"].orEmpty()["airflow_rerouted"])
        harness.events.handleTrigger("player_action", EventPayload.Action("w1_sq02_clear_toxic_blockage"))
        assertEquals(true, harness.store.state.value.roomStates["medbay_vents"].orEmpty()["toxic_blockage_cleared"])

        val turnIn = harness.dialogue.startDialogue("Doc")
        assertEquals("doc_w1_sq02_turnin_1", turnIn?.current()?.id)
        turnIn?.advanceUntilFinished()

        val state = harness.store.state.value
        val completedTasks = state.questTasksCompleted["w1_sq02"].orEmpty()
        assertTrue(state.completedQuests.contains("w1_sq02"))
        assertTrue(state.completedMilestones.contains("ms_w1_sq02_complete"))
        assertTrue(completedTasks.contains("enter_ventilation_hub"))
        assertTrue(completedTasks.contains("inspect_cracked_vent"))
        assertTrue(completedTasks.contains("reroute_airflow"))
        assertTrue(completedTasks.contains("clear_toxic_blockage"))
        assertTrue(completedTasks.contains("return_to_doc"))
        assertTrue(state.inventory["mod_corrosive_rounds"].orZero() >= 1)
    }

    @Test
    fun protocolOverrideTerminalCompletesServerRoomSideQuest() {
        val harness = Hub1Harness()
        harness.store.completeQuest("w1_mq01")
        harness.store.completeQuest("w1_mq02")
        harness.store.completeQuest("w1_mq03")
        harness.store.setInventory(mapOf("mine_access_badge" to 1))

        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("server_hub"))
        harness.events.handleTrigger("player_action", EventPayload.Action("w1_sq04_thaw_console"))
        var state = harness.store.state.value
        assertTrue(!state.activeQuests.contains("w1_sq04"))

        harness.events.handleTrigger("player_action", EventPayload.Action("start_hack_sq04"))
        state = harness.store.state.value
        var completedTasks = state.questTasksCompleted["w1_sq04"].orEmpty()
        assertTrue(state.activeQuests.contains("w1_sq04"))
        assertEquals(true, state.roomStates["server_hub"].orEmpty()["rebel_terminal_found"])
        assertTrue(completedTasks.contains("enter_server_room"))
        assertTrue(completedTasks.contains("locate_hacked_terminal"))
        assertTrue(!completedTasks.contains("restore_protocol_spoof"))

        harness.events.handleTrigger("player_action", EventPayload.Action("start_hack_sq04"))
        state = harness.store.state.value
        completedTasks = state.questTasksCompleted["w1_sq04"].orEmpty()
        assertTrue(state.activeQuests.contains("w1_sq04"))
        assertTrue(!completedTasks.contains("restore_protocol_spoof"))
        assertTrue(!completedTasks.contains("apply_access_override"))

        harness.events.handleTrigger("player_action", EventPayload.Action("w1_sq04_thaw_console"))
        state = harness.store.state.value
        completedTasks = state.questTasksCompleted["w1_sq04"].orEmpty()
        assertEquals(true, state.roomStates["server_hub"].orEmpty()["console_thawed"])
        assertTrue(completedTasks.contains("restore_protocol_spoof"))
        assertTrue(!completedTasks.contains("apply_access_override"))

        harness.events.handleTrigger("player_action", EventPayload.Action("start_hack_sq04"))
        val routing = requireNotNull(harness.dialogue.startDialogue("Rebel Terminal"))
        routing.advance()
        routing.choose("board")
        state = harness.store.state.value
        completedTasks = state.questTasksCompleted["w1_sq04"].orEmpty()
        assertTrue(state.completedQuests.contains("w1_sq04"))
        assertTrue(!state.activeQuests.contains("w1_sq04"))
        assertEquals(true, state.roomStates["server_hub"].orEmpty()["override_applied"])
        assertTrue(completedTasks.contains("apply_access_override"))
        assertTrue(state.inventory["circuit_board"].orZero() >= 1)
    }

    @Test
    fun lostShiftStartsAtMineShuntAndCompletesFromDatapad() {
        val harness = Hub1Harness()
        harness.store.completeQuest("w1_mq01")
        harness.store.completeQuest("w1_mq02")
        harness.store.startQuest("w1_mq03")
        harness.store.setInventory(mapOf("mine_access_badge" to 1))

        // Entering while dark/unpowered must NOT start the quest
        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("mine_shunt"))
        var state = harness.store.state.value
        assertTrue(!state.activeQuests.contains("w1_sq05"))

        // Power restored
        harness.store.setMilestone("ms_mine_power_on")

        // Entering after power is restored starts the quest
        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("mine_shunt"))

        state = harness.store.state.value
        assertTrue(state.activeQuests.contains("w1_sq05"))
        assertTrue("Quest presentation owns the acquisition notice; no extra generic popup",
            harness.messages.none { it.contains("Quest started: The Lost Shift", ignoreCase = true) })
        assertEquals("w1_sq05", state.trackedQuestId)
        assertTrue(state.questTasksCompleted["w1_sq05"].orEmpty().contains("find_collapsed_tunnel"))

        harness.events.handleTrigger("player_action", EventPayload.Action("read_datapad_sq05"))

        state = harness.store.state.value
        val completedTasks = state.questTasksCompleted["w1_sq05"].orEmpty()
        assertTrue(state.completedQuests.contains("w1_sq05"))
        assertTrue(!state.activeQuests.contains("w1_sq05"))
        assertTrue(completedTasks.contains("find_collapsed_tunnel"))
        assertTrue(completedTasks.contains("recover_datapad"))
        assertTrue(completedTasks.contains("read_final_letter"))
        assertTrue(state.inventory["recoil_dampener"].orZero() >= 1)
        assertTrue(state.inventory["crew_datapad"].orZero() >= 1)
        assertTrue(state.completedMilestones.contains("ms_w1_sq05_completed"))
    }

    @Test
    fun paperworkDenialZekeOverrideAndBadgeGateProgress() {
        val harness = Hub1Harness()
        harness.store.completeQuest("w1_mq01")

        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("checkpoint_queue"))
        val hank = harness.dialogue.startDialogue("Guard Hank")
        assertEquals("hank_w1_mq02_denial_1", hank?.current()?.id)
        hank?.advanceUntilFinished()

        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("checkpoint_booth"))
        harness.store.setRoom("checkpoint_booth")
        val zeke = harness.dialogue.startDialogue("Zeke")
        assertEquals("zeke_w1_mq02_override_1", zeke?.current()?.id)
        assertNotNull(zeke)
        var zekeSession = zeke!!
        while (zekeSession.current()?.id != "zeke_w1_mq02_override_choice") {
            zekeSession.advance()
        }
        zekeSession.choose("__response_leave")
        zekeSession = requireNotNull(harness.dialogue.startDialogue("Zeke"))
        assertEquals("zeke_w1_mq02_resume_form", zekeSession.current()?.id)
        zekeSession.advance()
        assertTrue(zekeSession.choices().any { it.id == "zeke_w1_mq02_choose_grid_instability" })
        assertTrue(zekeSession.choices().any { it.id == "zeke_w1_mq02_choose_conscience" })
        assertTrue(zekeSession.choices().any { it.id == "zeke_w1_mq02_choose_gallows" })
        zekeSession.choose("zeke_w1_mq02_choose_grid_instability")
        assertEquals("zeke_w1_mq02_reply_steady", zekeSession.current()?.id)
        assertTrue("ms_w1_zeke_choice_steady" in harness.store.state.value.completedMilestones)
        zekeSession.advance()
        assertEquals("zeke_w1_mq02_override_7", zekeSession.current()?.id)
        zekeSession.advanceUntilFinished()

        val state = harness.store.state.value
        val completedTasks = state.questTasksCompleted["w1_mq02"].orEmpty()
        assertTrue(state.completedQuests.contains("w1_mq02"))
        assertTrue(state.completedMilestones.contains("ms_w1_mq02_complete"))
        assertTrue(completedTasks.contains("approach_admin_gate"))
        assertTrue(completedTasks.contains("request_clearance"))
        assertTrue(completedTasks.contains("meet_zeke"))
        assertTrue(completedTasks.contains("spoof_liability_form"))
        assertTrue(completedTasks.contains("receive_mine_access_badge"))
        assertTrue(state.activeQuests.contains("w1_mq03"))
        assertEquals("w1_mq03", state.trackedQuestId)
        assertEquals("sector_four_assignment", state.questStageById["w1_mq03"])
        assertTrue(state.inventory["mine_access_badge"].orZero() >= 1)

        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("admin_lobby"))
        val afterLobby = harness.store.state.value
        assertTrue(afterLobby.questTasksCompleted["w1_mq03"].orEmpty().contains("enter_logistics_sector"))
        assertTrue(harness.messages.any {
            "DISPOSAL ORDER" in it && "Deferred by clerk override" in it && "Compliance" in it
        })
    }

    @Test
    fun world1CriticalPathReachesCrashSiteAfterLaunch() {
        val harness = Hub1Harness()
        harness.store.completeQuest("w1_mq01")
        harness.store.completeQuest("w1_mq02")
        harness.store.completeQuest("w1_sq03")
        harness.store.setMilestone("ms_w1_guardbreak_trained")
        harness.store.setInventory(mapOf("mine_access_badge" to 1, "functional_cryo_inductor" to 1, "nova_flux_liner" to 1))

        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("admin_lobby"))
        var state = harness.store.state.value
        assertTrue(state.activeQuests.contains("w1_mq03"))
        assertTrue(state.questTasksCompleted["w1_mq03"].orEmpty().contains("enter_logistics_sector"))

        val boggs = harness.dialogue.startDialogue("Foreman Boggs")
        assertEquals("bogs_w1_mq03_intro_1", boggs?.current()?.id)
        boggs?.advanceUntilFinished()

        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("mine_landing"))
        harness.events.handleTrigger(
            "encounter_victory",
            EventPayload.EncounterOutcome(
                enemyIds = listOf("echo_borer"),
                outcome = EventPayload.EncounterOutcome.Outcome.VICTORY
            )
        )
        harness.events.handleTrigger(
            "encounter_victory",
            EventPayload.EncounterOutcome(
                enemyIds = listOf("acoustic_bulwark"),
                outcome = EventPayload.EncounterOutcome.Outcome.VICTORY,
                roomId = "launch_lift"
            )
        )
        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("mine_threshold"))
        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("echo_gap"))
        harness.events.handleTrigger("player_action", EventPayload.Action("w1_mq03_touch_relic"))

        state = harness.store.state.value
        assertTrue(state.completedQuests.contains("w1_mq03"))
        assertTrue(state.completedMilestones.contains("ms_w1_mq03_complete"))
        assertTrue(state.activeQuests.contains("w1_mq04"))
        assertTrue(state.questTasksCompleted["w1_mq04"].orEmpty().contains("survive_lockdown_broadcast"))
        assertTrue(state.inventory["tuning_fork"].orZero() >= 1)
        assertEquals(0, state.inventory["functional_cryo_inductor"].orZero())
        assertTrue(state.unlockedSkills.contains("nova_blast_wave"))

        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("echo_exit"))
        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("launch_access"))
        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("launch_lift"))
        harness.events.handleTrigger(
            "encounter_victory",
            EventPayload.EncounterOutcome(
                enemyIds = listOf("acoustic_bulwark"),
                outcome = EventPayload.EncounterOutcome.Outcome.VICTORY,
                roomId = "launch_lift"
            )
        )

        val jed = harness.dialogue.startDialogue("Jed")
        assertEquals("jed_w1_mq04_sacrifice_1", jed?.current()?.id)
        jed?.advanceUntilFinished()

        state = harness.store.state.value
        assertTrue(state.completedQuests.contains("w1_mq04"))
        assertTrue(state.completedMilestones.contains("ms_w1_mq04_complete"))
        assertTrue(state.activeQuests.contains("w1_mq05"))
        assertTrue(state.inventory["ghost_signal_cell"].orZero() >= 1)

        harness.events.handleTrigger(
            "encounter_victory",
            EventPayload.EncounterOutcome(
                enemyIds = listOf("resonance_buoy"),
                outcome = EventPayload.EncounterOutcome.Outcome.VICTORY
            )
        )
        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("launch_bay"))

        val warden = harness.dialogue.startDialogue("The Warden")
        assertEquals("warden_boss_intro_1", warden?.current()?.id)
        warden?.advanceUntilFinished()
        harness.events.handleTrigger(
            "encounter_victory",
            EventPayload.EncounterOutcome(
                enemyIds = listOf("the_iron_warden"),
                outcome = EventPayload.EncounterOutcome.Outcome.VICTORY,
                roomId = "launch_bay"
            )
        )

        harness.store.setRoom("launch_bay")
        val zekeAtBay = harness.dialogue.startDialogue("Zeke")
        assertEquals("zeke_w1_mq05_defeat_warden_1", zekeAtBay?.current()?.id)
        zekeAtBay?.advanceUntilFinished()
        assertTrue(harness.store.state.value.completedMilestones.contains("ms_w1_zeke_directed_to_pod"))

        harness.store.setRoom("launch_pod")
        val zekeAtPod = harness.dialogue.startDialogue("Zeke")
        assertEquals("zeke_w1_mq05_pod_core_1", zekeAtPod?.current()?.id)
        zekeAtPod?.advanceUntilFinished()

        state = harness.store.state.value
        assertTrue(state.completedMilestones.contains("ms_w1_chime_spliced"))
        assertTrue(state.questTasksCompleted["w1_mq05"].orEmpty().contains("splice_chime"))
        assertTrue(state.inventory["ghost_signal_cell"].orZero() == 0)
        assertTrue(state.partyMembers.contains("zeke"))

        harness.events.handleTrigger("player_action", EventPayload.Action("use_nav_console"))

        state = harness.store.state.value
        assertTrue(state.completedQuests.contains("w1_mq05"))
        assertTrue(state.completedMilestones.contains("ms_w1_mq05_complete"))
        assertEquals("sector9_crash_site", state.roomId)
        assertTrue(state.activeQuests.contains("w2_mq01"))
    }

    @Test
    fun world1CriticalPathResumesAfterSaveAtLaunchLockdown() = runBlocking {
        var harness = Hub1Harness()
        harness.store.completeQuest("w1_mq01")
        harness.store.completeQuest("w1_mq02")
        harness.store.completeQuest("w1_sq03")
        harness.store.setMilestone("ms_w1_guardbreak_trained")
        harness.store.setInventory(mapOf("mine_access_badge" to 1, "functional_cryo_inductor" to 1, "nova_flux_liner" to 1))

        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("admin_lobby"))
        val boggs = harness.dialogue.startDialogue("Foreman Boggs")
        assertEquals("bogs_w1_mq03_intro_1", boggs?.current()?.id)
        boggs?.advanceUntilFinished()

        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("mine_landing"))
        harness.events.handleTrigger(
            "encounter_victory",
            EventPayload.EncounterOutcome(
                enemyIds = listOf("echo_borer"),
                outcome = EventPayload.EncounterOutcome.Outcome.VICTORY
            )
        )
        harness.events.handleTrigger(
            "encounter_victory",
            EventPayload.EncounterOutcome(
                enemyIds = listOf("acoustic_bulwark"),
                outcome = EventPayload.EncounterOutcome.Outcome.VICTORY,
                roomId = "launch_lift"
            )
        )
        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("mine_threshold"))
        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("echo_gap"))
        harness.events.handleTrigger("player_action", EventPayload.Action("w1_mq03_touch_relic"))

        val savedState = harness.store.state.value.copy(
            worldId = "world_1",
            hubId = "hub_2_logistics",
            roomId = "echo_heart"
        )
        assertTrue(savedState.completedQuests.contains("w1_mq03"))
        assertTrue(savedState.activeQuests.contains("w1_mq04"))
        assertTrue(savedState.completedMilestones.contains("ms_w1_mq03_complete"))

        val restoredState = roundTripCriticalPathState(savedState)
        harness = Hub1Harness(restoredState)
        assertTrue(harness.store.state.value.completedQuests.contains("w1_mq03"))
        assertTrue(harness.store.state.value.activeQuests.contains("w1_mq04"))

        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("echo_exit"))
        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("launch_lift"))
        harness.events.handleTrigger(
            "encounter_victory",
            EventPayload.EncounterOutcome(
                enemyIds = listOf("acoustic_bulwark"),
                outcome = EventPayload.EncounterOutcome.Outcome.VICTORY,
                roomId = "launch_lift"
            )
        )

        val jed = harness.dialogue.startDialogue("Jed")
        assertEquals("jed_w1_mq04_sacrifice_1", jed?.current()?.id)
        jed?.advanceUntilFinished()

        var state = harness.store.state.value
        assertTrue(state.completedQuests.contains("w1_mq04"))
        assertTrue(state.completedMilestones.contains("ms_w1_mq04_complete"))
        assertTrue(state.activeQuests.contains("w1_mq05"))

        harness.events.handleTrigger(
            "encounter_victory",
            EventPayload.EncounterOutcome(
                enemyIds = listOf("resonance_buoy"),
                outcome = EventPayload.EncounterOutcome.Outcome.VICTORY
            )
        )
        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("launch_bay"))

        val warden = harness.dialogue.startDialogue("The Warden")
        assertEquals("warden_boss_intro_1", warden?.current()?.id)
        warden?.advanceUntilFinished()
        harness.events.handleTrigger(
            "encounter_victory",
            EventPayload.EncounterOutcome(
                enemyIds = listOf("the_iron_warden"),
                outcome = EventPayload.EncounterOutcome.Outcome.VICTORY,
                roomId = "launch_bay"
            )
        )

        harness.store.setRoom("launch_bay")
        val zekeAtBay = harness.dialogue.startDialogue("Zeke")
        assertEquals("zeke_w1_mq05_defeat_warden_1", zekeAtBay?.current()?.id)
        zekeAtBay?.advanceUntilFinished()

        harness.store.setRoom("launch_pod")
        val zekeAtPod = harness.dialogue.startDialogue("Zeke")
        assertEquals("zeke_w1_mq05_pod_core_1", zekeAtPod?.current()?.id)
        zekeAtPod?.advanceUntilFinished()

        harness.events.handleTrigger("player_action", EventPayload.Action("use_nav_console"))

        state = harness.store.state.value
        assertTrue(state.completedQuests.contains("w1_mq05"))
        assertTrue(state.completedMilestones.contains("ms_w1_mq05_complete"))
        assertEquals("sector9_crash_site", state.roomId)
        assertTrue(state.activeQuests.contains("w2_mq01"))
    }

    @Test
    fun sector9CrashSiteAndStrangeCoastQuestFlow() {
        val harness = Hub1Harness()
        harness.store.startQuest("w2_mq01")

        // 1. Talk to Zeke at the crash site
        harness.store.setRoom("checkpoint_booth")
        val zeke = harness.dialogue.startDialogue("Zeke")
        assertEquals("zeke_w2_crash_1", zeke?.current()?.id)
        zeke?.advanceUntilFinished()

        val stateAfterZeke = harness.store.state.value
        assertTrue(stateAfterZeke.questTasksCompleted["w2_mq01"].orEmpty().contains("check_on_zeke"))
        assertTrue(stateAfterZeke.partyMembers.contains("zeke"))

        // 2. Examine the pod core
        harness.events.handleTrigger("player_action", EventPayload.Action("w2_mq01_examine_pod"))

        val stateAfterPod = harness.store.state.value
        assertTrue(stateAfterPod.questTasksCompleted["w2_mq01"].orEmpty().contains("examine_pod"))
        assertTrue(stateAfterPod.inventory["ghost_signal_cell"].orZero() >= 1)
        assertTrue(stateAfterPod.inventory["medkit"].orZero() >= 1)
        assertTrue(stateAfterPod.inventory["wooden_rod"].orZero() >= 1)
        assertTrue(stateAfterPod.inventory["basic_lure"].orZero() >= 1)

        // 3. The stream does not complete the quest until Zeke is stabilized.
        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("sector9_landing_stream"))
        assertTrue(harness.store.state.value.completedQuests.none { it == "w2_mq01" })

        harness.events.handleTrigger("player_action", EventPayload.Action("w2_mq01_stabilize_zeke"))
        val stateAfterStabilize = harness.store.state.value
        assertTrue(stateAfterStabilize.questTasksCompleted["w2_mq01"].orEmpty().contains("stabilize_zeke"))

        // 4. Move to the stream.
        harness.events.handleTrigger("enter_room", EventPayload.EnterRoom("sector9_landing_stream"))

        val finalState = harness.store.state.value
        assertTrue(finalState.completedQuests.contains("w2_mq01"))
        assertTrue(finalState.completedMilestones.contains("ms_w2_mq01_complete"))
        assertTrue(finalState.activeQuests.contains("w2_mq02"))
        assertEquals("w2_mq02", finalState.trackedQuestId)
        assertTrue(harness.tutorialRequests.contains("world2_debuffs" to "Stream Bank"))
    }

    @Test
    fun rebelCacheOpenedBeforeScrapperQuestAllowsSeamlessTurnIn() {
        val harness = Hub1Harness(
            initialState = GameSessionState(
                worldId = "world_1",
                hubId = "hub_1_homestead",
                roomId = "back_alley",
                playerId = "nova",
                completedQuests = setOf("w1_mq01")
            )
        )

        harness.events.handleTrigger("player_action", EventPayload.Action("w1_sq01_open_rebel_cache"))
        val afterEarlyOpen = harness.store.state.value
        assertTrue(
            "Opening the rebel cache early should record ms_w1_sq01_cache_opened",
            "ms_w1_sq01_cache_opened" in afterEarlyOpen.completedMilestones
        )
        assertFalse("w1_sq01" in afterEarlyOpen.activeQuests)
        assertFalse("w1_sq01" in afterEarlyOpen.completedQuests)

        val scrapper = harness.dialogue.startDialogue("Scrapper")
        assertEquals("scrapper_w1_sq01_early_turnin_1", scrapper?.current()?.id)
        scrapper?.advanceUntilFinished()

        val afterTurnIn = harness.store.state.value
        assertTrue("w1_sq01" in afterTurnIn.completedQuests)
        assertFalse("w1_sq01" in afterTurnIn.activeQuests)
        assertTrue("ms_w1_sq01_started" in afterTurnIn.completedMilestones)
        assertTrue("ms_w1_sq01_complete" in afterTurnIn.completedMilestones)
        assertEquals(2, afterTurnIn.inventory["pulse_grenade"].orZero())
        assertTrue(afterTurnIn.playerXp >= 80)

        val secondTalk = harness.dialogue.startDialogue("Scrapper")
        assertTrue(
            "Second Scrapper talk should not replay early turn-in or intro",
            secondTalk?.current()?.id !in setOf(
                "scrapper_w1_sq01_early_turnin_1",
                "scrapper_w1_sq01_intro_1"
            )
        )
        secondTalk?.advanceUntilFinished()
        assertEquals(2, harness.store.state.value.inventory["pulse_grenade"].orZero())
    }

    @Test
    fun rebelCacheQuestRecoversIfCacheAlreadyOpenedInExistingSave() {
        val harness = Hub1Harness(
            initialState = GameSessionState(
                worldId = "world_1",
                hubId = "hub_1_homestead",
                roomId = "back_alley",
                playerId = "nova",
                completedQuests = setOf("w1_mq01"),
                activeQuests = setOf("w1_sq01"),
                completedMilestones = setOf("ms_w1_sq01_started"),
                roomStates = mapOf("back_alley" to mapOf("rebel_cache_opened" to true))
            )
        )

        assertTrue(
            "Re-inspecting an already-opened rebel cache while w1_sq01 is active must still match its quest event",
            harness.events.canHandleTrigger("player_action", EventPayload.Action("w1_sq01_open_rebel_cache"))
        )
        harness.events.handleTrigger("player_action", EventPayload.Action("w1_sq01_open_rebel_cache"))

        val afterRecovery = harness.store.state.value
        assertTrue(afterRecovery.questTasksCompleted["w1_sq01"].orEmpty().contains("open_rebel_cache"))
        assertTrue("ms_w1_sq01_cache_opened" in afterRecovery.completedMilestones)

        val scrapper = harness.dialogue.startDialogue("Scrapper")
        assertEquals("scrapper_w1_sq01_turnin_1", scrapper?.current()?.id)
        scrapper?.advanceUntilFinished()
        assertTrue("w1_sq01" in harness.store.state.value.completedQuests)
    }

    private class Hub1Harness(
        initialState: GameSessionState? = null,
        private val autoCompleteCinematics: Boolean = true
    ) {
        val store = GameSessionStore()
        val events: EventManager
        lateinit var dialogue: DialogueService
        val messages = mutableListOf<String>()
        val narrationMessages = mutableListOf<String>()
        val tutorialRequests = mutableListOf<Pair<String?, String?>>()
        val rewards = mutableListOf<com.example.starborn.domain.model.EventReward>()
        val autoStartedDialogueIds = mutableListOf<String?>()
        private val pendingCinematics = mutableListOf<() -> Unit>()

        init {
            initialState?.let(store::restore)
            events = EventManager(
                events = loadEvents(),
                sessionStore = store,
                eventHooks = EventHooks(
                    onMessage = { messages += it },
                    onNarration = { message, _ -> narrationMessages += message },
                    onSystemTutorial = { sceneId, context, _, done ->
                        tutorialRequests += sceneId to context
                        done()
                        true
                    },
                    onPlayCinematic = { _, done ->
                        if (autoCompleteCinematics) {
                            done()
                        } else {
                            pendingCinematics += done
                        }
                    },
                    onStartDialogue = { npcName ->
                        val session = dialogue.startDialogue(npcName)
                        autoStartedDialogueIds += session?.current()?.id
                        while (session?.isFinished() == false && session.choices().isEmpty()) {
                            session.advance()
                        }
                    },
                    onQuestTaskUpdated = { questId, taskId ->
                        if (!questId.isNullOrBlank() && !taskId.isNullOrBlank()) {
                            store.setQuestTaskCompleted(questId, taskId, true)
                        }
                    },
                    onQuestStageAdvanced = { questId, stageId ->
                        if (!questId.isNullOrBlank() && !stageId.isNullOrBlank()) {
                            store.setQuestStage(questId, stageId)
                        }
                    },
                    onSetRoomState = { roomId, stateKey, value ->
                        if (!roomId.isNullOrBlank() && stateKey.isNotBlank()) {
                            store.setRoomState(roomId, stateKey, value)
                            if (stateKey.equals("light_on", ignoreCase = true)) {
                                store.setRoomState(roomId, "dark", !value)
                            }
                        }
                    },
                    onGiveItem = { itemId, quantity ->
                        val current = store.state.value.inventory
                        val next = current + (itemId to (current[itemId].orZero() + quantity.coerceAtLeast(1)))
                        store.setInventory(next)
                    },
                    onReward = { reward ->
                        rewards += reward
                        reward.xp?.let(store::addXp)
                        reward.credits?.let(store::addCredits)
                        reward.items.forEach { item ->
                            val current = store.state.value.inventory
                            val quantity = item.quantity?.coerceAtLeast(1) ?: 1
                            store.setInventory(
                                current + (item.itemId to (current[item.itemId].orZero() + quantity))
                            )
                        }
                    },
                    onTakeItem = { itemId, quantity ->
                        val current = store.state.value.inventory
                        val available = current[itemId].orZero()
                        val requested = quantity.coerceAtLeast(1)
                        if (available < requested) {
                            false
                        } else {
                            val remaining = available - requested
                            val next = if (remaining > 0) {
                                current + (itemId to remaining)
                            } else {
                                current - itemId
                            }
                            store.setInventory(next)
                            true
                        }
                    },
                    onGiveXp = { amount ->
                        store.addXp(amount)
                    },
                    onQuestCompleted = ::handleQuestCompleted
                )
            )
            dialogue = DialogueService(
                loadDialogue(),
                DialogueConditionEvaluator { condition -> conditionMet(condition, store.state.value) },
                DialogueTriggerHandler { trigger -> events.performActions(DialogueTriggerParser.parse(trigger)) }
            )
        }

        fun completePendingCinematics() {
            val callbacks = pendingCinematics.toList()
            pendingCinematics.clear()
            callbacks.forEach { it() }
        }

        private fun handleQuestCompleted(questId: String?) {
            if (!questId.isNullOrBlank()) {
                events.handleTrigger("quest_stage_complete", EventPayload.QuestStage(questId))
            }
        }
    }

    private fun DialogueSession.advanceUntilFinished() {
        var guard = 0
        while (!isFinished() && guard++ < 50) {
            val options = choices()
            if (options.isNotEmpty()) {
                choose(options.first().id)
            } else {
                advance()
            }
        }
    }

    private suspend fun roundTripCriticalPathState(state: GameSessionState): GameSessionState {
        val baseDir = File(
            System.getProperty("java.io.tmpdir"),
            "starborn-critical-flow-${System.nanoTime()}"
        ).apply { mkdirs() }
        return try {
            val persistence = GameSessionPersistence(baseDir)
            persistence.writeSlot(1, state)
            val restored = persistence.readSlot(1)
            assertNotNull("Expected World 1 checkpoint save to restore", restored)
            restored!!
        } finally {
            baseDir.deleteRecursively()
        }
    }

    private companion object {
        private val moshi = MoshiProvider.instance

        private fun conditionMet(raw: String?, state: GameSessionState): Boolean {
            if (raw.isNullOrBlank()) return true
            return raw.split(',')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .all { token ->
                    val parts = token.split(':', limit = 2)
                    val type = parts[0].trim().lowercase()
                    val value = parts.getOrNull(1)?.trim().orEmpty()
                    when (type) {
                        "room" -> value == state.roomId
                        "milestone" -> value in state.completedMilestones
                        "milestone_set" -> value in state.completedMilestones
                        "milestone_not_set" -> value !in state.completedMilestones
                        "quest", "quest_active" -> value in state.activeQuests
                        "quest_not_started" -> value !in state.activeQuests &&
                            value !in state.completedQuests &&
                            value !in state.failedQuests
                        "quest_completed" -> value in state.completedQuests
                        "quest_not_completed" -> value !in state.completedQuests
                        "quest_stage" -> {
                            val (questId, stageId) = parseQuestPair(value)
                            questId != null && stageId != null &&
                                state.questStageById[questId]?.equals(stageId, ignoreCase = true) == true
                        }
                        "quest_stage_not" -> {
                            val (questId, stageId) = parseQuestPair(value)
                            questId == null || stageId == null ||
                                state.questStageById[questId]?.equals(stageId, ignoreCase = true) != true
                        }
                        "quest_task_done" -> {
                            val (questId, taskId) = parseQuestPair(value)
                            questId != null && taskId != null &&
                                state.questTasksCompleted[questId].orEmpty().contains(taskId)
                        }
                        "quest_task_not_done" -> {
                            val (questId, taskId) = parseQuestPair(value)
                            questId == null || taskId == null ||
                                !state.questTasksCompleted[questId].orEmpty().contains(taskId)
                        }
                        "item" -> value in state.inventory && state.inventory[value].orZero() > 0
                        "item_not" -> value !in state.inventory || state.inventory[value].orZero() <= 0
                        else -> true
                    }
                }
        }

        private fun parseQuestPair(raw: String): Pair<String?, String?> {
            val parts = raw.split(':', limit = 2)
            val questId = parts.getOrNull(0)?.trim().takeUnless { it.isNullOrEmpty() }
            val value = parts.getOrNull(1)?.trim().takeUnless { it.isNullOrEmpty() }
            return questId to value
        }

        private fun Int?.orZero(): Int = this ?: 0

        private fun loadDialogue(): List<DialogueLine> {
            val type = Types.newParameterizedType(List::class.java, DialogueLine::class.java)
            val adapter = moshi.adapter<List<DialogueLine>>(type)
            return requireNotNull(adapter.fromJson(File("src/main/assets/dialogue.json").readText()))
        }

        private fun loadEvents(): List<GameEvent> {
            val type = Types.newParameterizedType(List::class.java, GameEvent::class.java)
            val adapter = moshi.adapter<List<GameEvent>>(type)
            return requireNotNull(adapter.fromJson(File("src/main/assets/events.json").readText()))
        }
    }
}
