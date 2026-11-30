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
import com.example.starborn.domain.model.Room
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.domain.session.GameSessionStore
import com.example.starborn.feature.exploration.presentation.resolveRoomDarkness
import com.example.starborn.feature.exploration.viewmodel.ExplorationUiState
import com.example.starborn.feature.exploration.viewmodel.narrativeActionVisible
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SprintP3StateAndRelicPuzzlesTest {
    private val reader = AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance)
    private val rooms by lazy { reader.readList<Room>("rooms.json").associateBy { it.id } }
    private val events by lazy { reader.readList<GameEvent>("events.json") }
    private val dialogues by lazy { reader.readList<DialogueLine>("dialogue.json") }

    @Test
    fun roomDarknessHonorsLocalLightSwitchEvenWhenStaticDarkFlagIsTrue() {
        val closet = rooms.getValue("pit_storage")
        val darkUi = ExplorationUiState(
            currentRoom = closet,
            darkCapableRooms = setOf("pit_storage"),
            roomState = mapOf("dark" to true, "light_on" to false)
        )
        assertTrue("Unflipped closet should be dark", resolveRoomDarkness(darkUi))

        val litUi = darkUi.copy(roomState = mapOf("dark" to true, "light_on" to true))
        assertFalse("Flipping light_on to true must illuminate room despite static dark=true", resolveRoomDarkness(litUi))
    }

    @Test
    fun w1WorkshopFrequencyAndW2ReliquaryAndW3DonorGatesAreConsistent() {
        // W1: 87 kHz bench calibration matches CounterTune target
        val govMsg = events.single { it.id == "w1_mq01_confirm_governor" }
            .actions.first { it.type == "show_message" }.message.orEmpty()
        assertTrue("Workshop governor bypass should align to 87 kHz", govMsg.contains("87 kHz"))

        // W1: server_cooling thermal case requires ms_w1_server_cooling_purged
        val thermalCase = rooms.getValue("server_cooling").actions.single { it["name"] == "thermal case" }
        assertEquals(listOf("ms_w1_server_cooling_purged"), thermalCase["requires_milestones"])

        // W2: Hidden Reliquary coffer is gated on ms_w2_sq04_complete and does not duplicate relic_mod_biolum_focus
        val stashCoffer = rooms.getValue("sector9_archive_secret_stash").actions
            .single { it["name"] == "relic coffer" && it["type"] == "container" }
        assertFalse(narrativeActionVisible(stashCoffer, emptyMap(), emptyMap(), emptySet()))
        assertTrue(narrativeActionVisible(stashCoffer, emptyMap(), emptyMap(), setOf("ms_w2_sq04_complete")))
        @Suppress("UNCHECKED_CAST")
        val stashItems = stashCoffer["items"] as List<String>
        assertFalse("relic_mod_biolum_focus must remain unique to Hidden Grotto prism puzzle", "relic_mod_biolum_focus" in stashItems)

        // W3: Donor Gallery ToggleAction opens on either ms_w3_mq14_complete (Lens) OR ms_w3_sq16_complete (Passkey)
        val laserToggle = rooms.getValue("spire_donor_gallery").actions
            .single { it["name"] == "laser grid console" && it["type"] == "toggle" }
        assertFalse(narrativeActionVisible(laserToggle, emptyMap(), emptyMap(), emptySet()))
        assertTrue(narrativeActionVisible(laserToggle, emptyMap(), emptyMap(), setOf("ms_w3_mq14_complete")))
        assertTrue(narrativeActionVisible(laserToggle, emptyMap(), emptyMap(), setOf("ms_w3_sq16_complete")))

        // W5: dead sysadmin only in deep_sysadmin_nest, not duplicated in orbital_server_farm
        assertFalse(rooms.getValue("orbital_server_farm").actions.any { it["name"] == "dead sysadmin" })
        assertTrue(rooms.getValue("deep_sysadmin_nest").actions.any { it["name"] == "dead sysadmin" })

        // W6: no duplicate set_milestone actions in w6_sq26/28/29/30 completion events
        for (id in listOf("w6_sq26_carry_legacy", "w6_sq28_preserve_song", "w6_sq29_carry_chorus", "w6_sq30_fit_hull")) {
            val msActions = events.single { it.id == id }.actions.filter { it.type == "set_milestone" }.mapNotNull { it.milestone }
            assertEquals("Duplicate set_milestone in $id", msActions.distinct(), msActions)
        }
    }

    @Test
    fun w4AnvilPrepMilestonesWorkInReverseOutOfOrderSequence() {
        val store = GameSessionStore().apply {
            restore(GameSessionState(
                activeQuests = setOf("w4_mq19"),
                questTasksCompleted = mapOf("w4_mq19" to setOf("reach_core_chamber"))
            ))
        }
        val manager = EventManager(events, store, EventHooks(
            onQuestTaskUpdated = { q, t -> if (q != null && t != null) store.setQuestTaskCompleted(q, t, true) }
        ))

        // Player visits Roller Underpass & Bellows Walk BEFORE Timing Tower!
        manager.handleTrigger("player_action", EventPayload.Action("w4_mq19_read_grease_marks"))
        assertTrue("ms_w4_grease_route_read" in store.state.value.completedMilestones)

        manager.handleTrigger("player_action", EventPayload.Action("w4_mq19_starve_breath_pistons"))
        assertTrue("ms_w4_pistons_starved" in store.state.value.completedMilestones)

        // Override paddle still waits for pulse_board too
        manager.handleTrigger("player_action", EventPayload.Action("w4_mq19_throw_override_paddle"))
        assertFalse("ms_w4_paddle_thrown" in store.state.value.completedMilestones)

        // Now read pulse board -> throw paddle -> open cradle without backtracking!
        manager.handleTrigger("player_action", EventPayload.Action("w4_mq19_read_pulse_board"))
        manager.handleTrigger("player_action", EventPayload.Action("w4_mq19_throw_override_paddle"))
        manager.handleTrigger("player_action", EventPayload.Action("w4_mq19_open_anvil_cradle"))
        assertTrue("ms_w4_conveyor_puzzle_solved" in store.state.value.completedMilestones)
    }

    @Test
    fun constructAndStasisRelicFieldPuzzlesResetOnWrongStepAndRewardCorrectPhysics() {
        val granted = mutableListOf<String>()
        val store = GameSessionStore().apply {
            restore(GameSessionState(
                completedMilestones = setOf("ms_w3_mq14_complete", "ms_w4_anvil_claimed", "ms_w5_anchor_taken")
            ))
        }
        var activeDialogue: DialogueSession? = null
        lateinit var dialogueService: DialogueService
        val manager = EventManager(events, store, EventHooks(
            onStartDialogue = { raw -> activeDialogue = dialogueService.startDialogueAt(raw.removePrefix("line:")) },
            onGiveItem = { id, _ -> granted += id }
        ))
        dialogueService = DialogueService(
            dialogues,
            DialogueConditionEvaluator { true },
            DialogueTriggerHandler { raw -> manager.performActions(DialogueTriggerParser.parse(raw)) }
        )

        fun choose(optionId: String) {
            requireNotNull(activeDialogue).choose(optionId)
        }
        fun advance() {
            requireNotNull(activeDialogue).advance()
        }

        // 1. W4 [Construct] Core Ribs: wrong Step 2 resets to Step 1, then correct path solves
        manager.handleTrigger("player_action", EventPayload.Action("w4_construct_core_ribs_inspect"))
        assertNotNull(activeDialogue)
        choose("basalt_pilings")
        choose("flat_plate") // Wrong -> resets to step 1 after failure explanation
        advance()
        assertEquals("w4_construct_core_step1", activeDialogue?.current()?.id)
        choose("basalt_pilings")
        choose("shear_truss")
        assertTrue("ms_w4_construct_ribs_forged" in store.state.value.completedMilestones)

        // 2. W5 [Construct] Zero-G Avionics Breach
        manager.handleTrigger("player_action", EventPayload.Action("w5_construct_avionics_inspect"))
        choose("keel_hook")
        choose("pressure_baffle")
        assertTrue("ms_w5_construct_avionics_sealed" in store.state.value.completedMilestones)

        // 3. W5 [Stasis] Plinth Shear Pocket
        manager.handleTrigger("player_action", EventPayload.Action("w5_stasis_plinth_inspect"))
        choose("apogee_pause")
        choose("harmonic_ease")
        assertTrue("ms_w5_stasis_pocket_claimed" in store.state.value.completedMilestones)

        // 4. W6 [Scan + Stasis + Construct] 3-Relic Synthesis in No Throne
        manager.handleTrigger("player_action", EventPayload.Action("w6_relic_synthesis_inspect"))
        choose("crew_threads")
        choose("freeze_seam")
        choose("monolith_pillar") // Wrong Step 3 -> shatters back to Step 1!
        advance()
        assertEquals("w6_relic_synthesis_step1", activeDialogue?.current()?.id)
        choose("crew_threads")
        choose("freeze_seam")
        choose("four_rail_circuit")
        assertTrue("ms_w6_relic_span_forged" in store.state.value.completedMilestones)
        assertTrue("source_astral_feast" in granted)
        assertTrue("astral_weave_mod" in granted)
    }
}
