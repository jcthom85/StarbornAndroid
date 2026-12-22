package com.example.starborn.domain.playtest

import com.example.starborn.core.MoshiProvider
import com.example.starborn.domain.dialogue.*
import com.example.starborn.domain.event.*
import com.example.starborn.domain.model.*
import com.example.starborn.domain.session.*
import com.example.starborn.shared.puzzle.*
import com.squareup.moshi.Types
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.nio.file.Files

class World2RefinementTest {
    @Test fun orionStillOffersBothSideQuestsAfterTheHangarIsInspected() {
        val h = Harness(GameSessionState(activeQuests = setOf("w2_mq05"),
            completedQuests = setOf("w2_mq01", "w2_mq03", "w2_mq04"),
            completedMilestones = setOf("ms_w2_mq03_complete", "ms_w2_mq04_complete", "ms_w2_gate_bypassed"),
            questTasksCompleted = mapOf("w2_mq05" to setOf("bypass_source_gate", "inspect_astra"))))
        val tideglass = requireNotNull(h.dialogue.startDialogue("Orion"))
        assertEquals("orion_w2_sq03_intro_1", tideglass.current()?.id)
        tideglass.choose("orion_w2_sq03_accept")
        val echoes = requireNotNull(h.dialogue.startDialogue("Orion"))
        assertEquals("orion_w2_sq04_intro_1", echoes.current()?.id)
        echoes.choose("orion_w2_sq04_accept")
        assertTrue(h.state.activeQuests.containsAll(listOf("w2_mq05", "w2_sq03", "w2_sq04")))
    }

    @Test fun meganWaterFilterFavorRequiresBothMaterialsAndPaysOnceAfterReload() {
        for (materials in listOf(mapOf("chemical_catalyst" to 1), mapOf("nano_filament" to 1),
            mapOf("chemical_catalyst" to 1, "nano_filament" to 1))) {
            val h = Harness(GameSessionState(inventory = materials))
            val conversation = requireNotNull(h.dialogue.startDialogue("Megan"))
            conversation.choose("megan_opt_favor_offer"); conversation.advance()
            val complete = materials.size == 2
            assertEquals(complete, conversation.choices().any { it.id == "megan_opt_favor_turnin" })
            if (complete) {
                conversation.choose("megan_opt_favor_turnin"); conversation.advance()
                assertEquals(mapOf("megans_clinical_scanner" to 1), h.state.inventory)
                assertEquals(200, h.state.playerXp)
                assertEquals(250, h.state.playerCredits)
                val restored = Harness(roundTrip(h.state))
                val again = requireNotNull(restored.dialogue.startDialogue("Megan"))
                assertFalse(again.choices().any { it.id == "megan_opt_favor_turnin" })
                again.choose("megan_opt_leave")
                assertEquals(h.state, restored.state)
            } else {
                assertEquals(materials, h.state.inventory)
                assertEquals(0, h.state.playerXp)
                conversation.choose("megan_opt_leave")
            }
            assertTrue(conversation.isFinished() || complete)
        }
    }

    @Test fun kaelenFavorRequiresTheFullBundleAndPaysOnlyOnce() {
        val asked = setOf("ms_kaelen_favor_asked", "ms_kaelen_talked")
        val h = Harness(GameSessionState(completedMilestones = asked,
            inventory = mapOf("herb" to 1, "beast_meat" to 1)))
        h.action("w2_kaelen_favor_turnin")
        assertEquals(mapOf("herb" to 1, "beast_meat" to 1), h.state.inventory)
        assertEquals(0, h.state.playerXp)
        assertFalse("ms_kaelen_favor_completed" in h.state.completedMilestones)
        h.store.setInventory(mapOf("herb" to 2, "beast_meat" to 1))
        h.action("w2_kaelen_favor_turnin")
        assertEquals(mapOf("precision_sight" to 1), h.state.inventory)
        assertEquals(150, h.state.playerXp)
        assertEquals(200, h.state.playerCredits)
        val rewarded = h.state
        h.action("w2_kaelen_favor_turnin")
        assertEquals(rewarded, h.state)
    }

    @Test fun solvedGateStatesRestoreForExistingSavesWithoutRewards() {
        for ((room, milestone, key) in listOf(
            Triple("sector9_temple_gate", "ms_w2_mq02_complete", "temple_open"),
            Triple("sector9_source_gate", "ms_w2_gate_bypassed", "barrier_resolved"))) {
            val unsolved = Harness(GameSessionState(roomId = room))
            unsolved.events.handleTrigger("enter_room", EventPayload.EnterRoom(room))
            assertFalse(unsolved.state.roomStates[room]?.get(key) == true)
            val solved = Harness(GameSessionState(roomId = room, completedMilestones = setOf(milestone)))
            repeat(2) { solved.events.handleTrigger("enter_room", EventPayload.EnterRoom(room)) }
            assertEquals(true, solved.state.roomStates[room]?.get(key))
            assertEquals(0, solved.state.playerXp)
            assertTrue(solved.state.inventory.isEmpty())
        }
    }

    @Test fun localConversationLoopsHaveAnExitBeforeAndAfterTheirFavors() {
        for ((speaker, leave) in listOf("David" to "david_opt_leave", "Penny" to "penny_opt_leave",
            "Megan" to "megan_opt_leave")) {
            for (milestones in listOf(emptySet(), setOf("ms_penny_wrestle_completed",
                "ms_megan_wetland_favor_asked", "ms_megan_wetland_favor_completed"))) {
                val h = Harness(GameSessionState(completedMilestones = milestones))
                val session = requireNotNull(h.dialogue.startDialogue(speaker))
                assertTrue(session.choices().any { it.id == leave })
                val before = h.state
                session.choose(leave)
                assertTrue(session.isFinished())
                assertEquals(before, h.state)
            }
        }
        val h = Harness(GameSessionState())
        val penny = requireNotNull(h.dialogue.startDialogue("Penny"))
        penny.choose("penny_opt_wrestle"); penny.advance(); penny.choose("penny_opt_leave")
        repeat(2) {
            val again = requireNotNull(h.dialogue.startDialogue("Penny"))
            assertFalse(again.choices().any { it.id == "penny_opt_wrestle" })
            again.choose("penny_opt_play_again"); again.advance(); again.choose("penny_opt_leave")
            assertTrue(again.isFinished())
        }
        assertEquals(1, h.state.inventory["pennys_herder_bandana"])
        assertEquals(50, h.state.playerXp)
    }

    @Test fun kaelenHazardRemindersDoNotRepeatFirstMeetingSupplies() {
        val h = Harness(GameSessionState())
        val first = requireNotNull(h.dialogue.startDialogue("Scout Kaelen"))
        first.choose("kaelen_opt_advice"); first.advance(); first.advance()
        assertTrue(first.isFinished())
        repeat(3) {
            val reminder = requireNotNull(h.dialogue.startDialogue("Scout Kaelen"))
            reminder.choose("kaelen_opt_remind_advice"); reminder.advance()
            assertTrue(reminder.isFinished())
        }
        assertEquals(1, h.state.inventory["antidote_flask"])
        assertEquals(1, h.state.inventory["ration_pack"])
    }

    @Test fun beastCanRetryAfterDefeatRetreatAndAnOldConsumedEvent() {
        val h = Harness(GameSessionState(activeQuests = setOf("w2_mq04"),
            questTasksCompleted = mapOf("w2_mq04" to setOf("confront_stalker")),
            completedEvents = setOf("w2_mq04_beast_ambush")))
        h.action("w2_mq04_beast_ambush")
        assertEquals(1, h.spawns)
        assertFalse("ms_w2_beast_defeated" in h.state.completedMilestones)
        h.outcome(EventPayload.EncounterOutcome.Outcome.DEFEAT)
        h.action("w2_mq04_beast_ambush")
        h.outcome(EventPayload.EncounterOutcome.Outcome.RETREAT)
        h.action("w2_mq04_beast_ambush")
        assertEquals(3, h.spawns)
        h.events.handleTrigger("encounter_victory", EventPayload.EncounterOutcome(
            listOf("the_beast"), EventPayload.EncounterOutcome.Outcome.VICTORY, "unrelated_room"))
        assertFalse("ms_w2_beast_defeated" in h.state.completedMilestones)
        h.outcome(EventPayload.EncounterOutcome.Outcome.VICTORY)
        assertTrue("ms_w2_beast_defeated" in h.state.completedMilestones)
        h.action("w2_mq04_beast_ambush")
        assertEquals(3, h.spawns)
    }

    @Test fun drillFinishesOnlyAfterItsSceneAndResumesFromDiskOnce() {
        val h = Harness(GameSessionState(activeQuests = setOf("w2_mq04"),
            questTasksCompleted = mapOf("w2_mq04" to setOf("defeat_the_beast"))))
        h.action("w2_mq04_anchor_drill")
        assertFalse("ms_w2_mq04_complete" in h.state.completedMilestones)
        assertFalse("nova_link" in h.state.unlockedSkills)
        assertEquals(setOf("scene_anchor_drill"), h.state.pendingEventCinematics)
        val resumed = Harness(roundTrip(h.state).migrateOpeningNarrativeState())
        resumed.events.resumePendingCinematics()
        resumed.scenes.getValue("scene_anchor_drill").invoke()
        assertTrue("w2_mq04" in resumed.state.completedQuests)
        assertTrue("nova_link" in resumed.state.unlockedSkills)
        assertEquals(300, resumed.state.playerXp)
        resumed.scenes.getValue("scene_anchor_drill").invoke()
        resumed.action("w2_mq04_anchor_drill")
        assertEquals(300, resumed.state.playerXp)
        assertTrue(resumed.state.pendingEventCinematics.isEmpty())
    }

    @Test fun migrationRepairsPrematureFlagsWithoutErasingEarnedProgress() {
        val premature = GameSessionState(activeQuests = setOf("w2_mq04"),
            completedMilestones = setOf("ms_w2_beast_defeated", "ms_w2_mq04_complete"),
            pendingEventCinematics = setOf("scene_anchor_drill"))
        val migrated = premature.migrateOpeningNarrativeState()
        assertFalse("ms_w2_beast_defeated" in migrated.completedMilestones)
        assertFalse("ms_w2_mq04_complete" in migrated.completedMilestones)
        assertEquals(premature.pendingEventCinematics, migrated.pendingEventCinematics)
        assertEquals(migrated, migrated.migrateOpeningNarrativeState())
        val earned = premature.copy(completedQuests = setOf("w2_mq04"))
            .migrateOpeningNarrativeState()
        assertTrue("nova_link" in earned.unlockedSkills)
        assertTrue("ms_w2_mq04_complete" in earned.completedMilestones)
    }

    @Test fun stasisRequiresCluesDecisionsConversationAndSeparateBridgeRecovery() {
        val h = Harness(GameSessionState(activeQuests = setOf("w2_mq03")))
        h.action("w2_mq03_align_complete")
        assertNull(h.pending)
        for (id in listOf("inspect_murals", "inspect_pod", "read_mural_overview", "stabilize_coolant"))
            h.action("w2_mq03_$id")
        h.action("w2_mq03_align_complete")
        val s = requireNotNull(h.pending)
        s.advance()
        s.choose("wrong"); s.advance()
        assertFalse("align_stasis_rings" in h.state.questTasksCompleted["w2_mq03"].orEmpty())
        repeat(3) { s.choose("correct") }
        assertFalse("ms_w2_stasis_awake" in h.state.completedMilestones)
        assertEquals(setOf("scene_w2_orion_awakening"), h.state.pendingEventCinematics)
        assertFalse("orion" in h.state.partyMembers)
        assertFalse("w2_mq03" in h.state.completedQuests)
        h.action("w2_mq03_recover_bridge")
        assertFalse("bridge_relic" in h.state.inventory)
        val resumed = Harness(roundTrip(h.state).migrateOpeningNarrativeState())
        resumed.events.resumePendingCinematics()
        requireNotNull(resumed.scenes["scene_w2_orion_awakening"]).invoke()
        assertTrue("ms_w2_stasis_awake" in resumed.state.completedMilestones)
        assertTrue(resumed.state.pendingEventCinematics.isEmpty())
        val talk = requireNotNull(resumed.dialogue.startDialogue("Orion"))
        while (!talk.isFinished()) { talk.advance() }
        assertTrue("orion" in resumed.state.partyMembers)
        assertFalse("w2_mq03" in resumed.state.completedQuests)
        resumed.action("w2_mq03_recover_bridge")
        assertEquals(1, resumed.state.inventory["bridge_relic"])
        assertEquals(250, resumed.state.playerXp)
        assertTrue("w2_mq04" in resumed.state.activeQuests)
        resumed.action("w2_mq03_recover_bridge")
        assertEquals(250, resumed.state.playerXp)
    }

    @Test fun sourceGateSupportsWrongChoicesClosingAndReopeningWithoutOpeningEarly() {
        val h = Harness(GameSessionState(activeQuests = setOf("w2_mq05")))
        h.action("w2_mq05_bypass_gate")
        assertNull(h.pending)
        for (id in listOf("stabilize_horn", "ground_cup", "read_pressure_gauge", "overload_breakers"))
            h.action("w2_mq05_$id")
        h.action("w2_mq05_bypass_gate")
        val s = requireNotNull(h.pending); s.advance(); s.choose("wrong"); s.advance(); s.choose("leave")
        assertFalse("ms_w2_gate_bypassed" in h.state.completedMilestones)
        val resumed = Harness(roundTrip(h.state))
        resumed.solve("w2_mq05_bypass_gate", 2)
        assertEquals("sector9_hangar_bay", resumed.state.roomId)
        assertTrue("ms_w2_gate_bypassed" in resumed.state.completedMilestones)
        val before = resumed.state
        resumed.action("w2_mq05_resolve_gate")
        assertEquals(before, resumed.state)
    }

    @Test fun optionalMuralNeedsCrystalsAndCorrectSocketDecisions() {
        val h = Harness(GameSessionState(activeQuests = setOf("w2_sq04")))
        h.action("w2_sq04_complete"); assertNull(h.pending)
        for (id in listOf("west", "east", "north")) h.action("w2_sq04_crystal_$id")
        h.action("w2_sq04_complete")
        val s = requireNotNull(h.pending); s.advance(); s.choose("wrong"); s.advance()
        assertEquals(0, h.state.playerXp)
        repeat(2) { s.choose("correct") }
        assertTrue("w2_sq04" in h.state.completedQuests)
        assertEquals(150, h.state.playerXp)
        h.action("w2_sq04_restore_chorus")
        assertEquals(1, h.state.inventory["focus_conduit"])
        assertEquals(150, h.state.playerXp)
    }

    @Test fun ventPatternRequiresTheMaintenanceGapAndThenAllowsTheHatch() {
        val h = Harness(GameSessionState(activeQuests = setOf("w2_sq05")))
        h.action("w2_sq05_bypass_guards")
        assertFalse("ms_w2_guards_bypassed" in h.state.completedMilestones)
        h.action("w2_sq05_hack_grid")
        val s = requireNotNull(h.pending); s.advance(); s.choose("wrong"); s.advance()
        assertFalse("ms_w2_grid_hacked" in h.state.completedMilestones)
        s.choose("correct")
        h.action("w2_sq05_bypass_guards")
        assertTrue("ms_w2_guards_bypassed" in h.state.completedMilestones)
    }

    @Test fun departureCanBeCancelledAndPendingDepartureResumesWithoutDuplicateRewards() {
        val h = Harness(GameSessionState(roomId = "sector9_hangar_bay", activeQuests = setOf("w2_mq05"),
            questTasksCompleted = mapOf("w2_mq05" to setOf("reboot_bridge_relic"))))
        h.action("w2_mq05_launch")
        assertEquals("astra_cargo_bay", h.state.roomId)
        assertNull(h.pending)
        h.store.setRoom("astra_bridge")
        h.pending = h.dialogue.startDialogue("Astra Navigation")
        requireNotNull(h.pending).choose("stay")
        assertTrue(h.scenes.isEmpty())
        h.pending = h.dialogue.startDialogue("Astra Navigation"); requireNotNull(h.pending).choose("depart")
        assertFalse("w2_mq05" in h.state.completedQuests)
        assertEquals(0, h.state.playerXp)
        val resumed = Harness(roundTrip(h.state))
        resumed.events.resumePendingCinematics()
        val finishLiftoff = resumed.scenes.getValue("scene_w2_astra_departure")
        finishLiftoff(); finishLiftoff()
        assertEquals("astra_bridge", resumed.state.roomId)
        assertEquals(0, resumed.state.playerXp)
        resumed.action("w2_mq05_commit_descent")
        assertFalse("scene_w2_astra_descent" in resumed.scenes)
        resumed.action("w2_mq05_read_guidance")
        val inFlight = Harness(roundTrip(resumed.state))
        assertEquals("astra_bridge", inFlight.state.roomId)
        inFlight.action("w2_mq05_commit_descent")
        val afterCommit = Harness(roundTrip(inFlight.state))
        afterCommit.events.resumePendingCinematics()
        val finishLanding = afterCommit.scenes.getValue("scene_w2_astra_descent")
        finishLanding(); finishLanding()
        assertEquals("spire_sewers_landing", afterCommit.state.roomId)
        assertTrue("w3_mq11" in afterCommit.state.activeQuests)
        assertFalse("ms_w2_astra_departure_in_flight" in afterCommit.state.completedMilestones)
        assertEquals(350, afterCommit.state.playerXp)
        afterCommit.action("w2_mq05_commit_descent")
        assertEquals(350, afterCommit.state.playerXp)
    }

    @Test fun crossingTheTearResumesBeforeUnlockingTheSourceAndPaysOnce() {
        val initial = GameSessionState(roomId = "deep_tear", activeQuests = setOf("w5_mq25"),
            questTasksCompleted = mapOf("w5_mq25" to setOf("defeat_avatar")))
        val departing = Harness(initial)
        departing.action("w5_mq25_enter_tear")
        assertEquals("deep_tear", departing.state.roomId)
        assertEquals(initial.playerXp, departing.state.playerXp)
        assertFalse("ms_w6_access_unlocked" in departing.state.completedMilestones)
        val resumed = Harness(roundTrip(departing.state))
        resumed.events.resumePendingCinematics()
        val complete = resumed.scenes.getValue("scene_w5_cross_the_tear")
        complete()
        complete()
        assertEquals("source_campfire", resumed.state.roomId)
        assertEquals(initial.playerXp + 1600, resumed.state.playerXp)
        assertTrue("w6_mq26" in resumed.state.activeQuests)
        assertTrue("ms_w6_access_unlocked" in resumed.state.completedMilestones)
        resumed.action("w5_mq25_enter_tear")
        assertEquals(initial.playerXp + 1600, resumed.state.playerXp)
    }

    @Test fun salvageReturnRouteRequiresDiscoveryAndRecoveredConduits() {
        val h = Harness(GameSessionState(activeQuests = setOf("w2_mq05"), roomId = "sector9_hangar_bay"))
        h.action("w2_mq05_return_to_pod"); assertEquals("sector9_hangar_bay", h.state.roomId)
        h.store.setQuestTaskCompleted("w2_mq05", "bypass_source_gate", true)
        h.action("w2_mq05_inspect_astra"); h.action("w2_mq05_return_to_pod")
        assertEquals("sector9_landing_drop", h.state.roomId)
        h.action("w2_mq05_return_to_hangar"); assertEquals("sector9_landing_drop", h.state.roomId)
        h.action("w2_mq05_collect_conduits"); h.action("w2_mq05_return_to_hangar")
        assertEquals("sector9_hangar_bay", h.state.roomId)
    }

    @Test fun tideglassDiscoveryUsesTheActualTidePools() {
        val h = Harness(GameSessionState(activeQuests = setOf("w2_sq03")))
        h.events.handleTrigger("enter_room", EventPayload.EnterRoom("sector9_stream_pools"))
        assertFalse("visit_beach" in h.state.questTasksCompleted["w2_sq03"].orEmpty())
        h.events.handleTrigger("enter_room", EventPayload.EnterRoom("sector9_beach_pools"))
        assertTrue("visit_beach" in h.state.questTasksCompleted["w2_sq03"].orEmpty())
    }

    @Test fun prismVisualsAgreeWithAuthoredSubmissionTolerances() {
        val puzzle = readW2<TuningPuzzle>("tuning_puzzles.json").single { it.id == "w2_biolum_matrix_tune" }
        assertEquals("prism_optics", puzzle.presentation)
        fun optics(id: String? = null, offset: Float = 0f) = PrismOptics(puzzle.sliders.map {
            SignalDial(it.id, it.target + if (it.id == id) offset else 0f, it.min, it.max, it.target, it.tolerance)
        })
        assertTrue(optics().ready)
        for (dial in puzzle.sliders) {
            assertTrue(optics(dial.id, dial.tolerance).ready)
            assertFalse(optics(dial.id, dial.tolerance + 1f).ready)
        }
        assertTrue(optics("angle", -20f).aimOffset < 0f)
        assertTrue(optics("angle", 20f).aimOffset > 0f)
        assertTrue(optics("freq", 20f).fringe > 0f)
        assertTrue(optics("freq", -20f).signedFringe < 0f)
        assertTrue(optics("freq", 20f).signedFringe > 0f)
        assertEquals(0f, optics().signedFringe, 0.0001f)
        assertEquals(-1, optics("lux", -20f).glowState)
        assertEquals(0, optics().glowState)
        assertEquals(1, optics("lux", 20f).glowState)
        assertEquals("Wide", optics("freq", -20f).axisStatus("freq"))
        assertEquals("Crossed", optics("freq", 20f).axisStatus("freq"))
        assertTrue(optics("lux", 20f).feedback.contains("overloaded"))
        // Optical coupling: a wide/unfocused beam spills light outside the iris, dimming effective receiver glow.
        assertEquals(-1, optics("freq", -35f).glowState)
        assertTrue(optics("freq", -35f).effectiveGlow < optics().effectiveGlow)
    }

    private class Harness(initial: GameSessionState) {
        val store = GameSessionStore().apply { restore(initial) }
        val state get() = store.state.value
        var pending: DialogueSession? = null
        var spawns = 0
        val scenes = mutableMapOf<String, () -> Unit>()
        lateinit var dialogue: DialogueService
        val events = EventManager(readW2<GameEvent>("events.json"), store, EventHooks(
            onStartDialogue = { pending = dialogue.startDialogue(it) },
            onSpawnEncounter = { _, _ -> spawns++ },
            onPlayCinematic = { id, done -> scenes[id] = done },
            onGiveXp = { store.addXp(it) },
            onReward = { reward -> reward.credits?.let(store::addCredits) },
            onTakeItem = { id, qty ->
                val count = state.inventory.getOrDefault(id, 0)
                if (count < qty) false else {
                    store.setInventory(if (count == qty) state.inventory - id else state.inventory + (id to count - qty))
                    true
                }
            },
            onGiveItem = { id, qty -> store.setInventory(state.inventory + (id to (state.inventory.getOrDefault(id, 0) + qty))) },
            onQuestTaskUpdated = { q, t -> if (q != null && t != null) store.setQuestTaskCompleted(q, t, true) },
            onQuestStageAdvanced = { q, s -> if (q != null && s != null) store.setQuestStage(q, s) },
            onSetRoomState = { r, k, v -> if (r != null) store.setRoomState(r, k, v) }
        ))
        init {
            dialogue = DialogueService(readW2<DialogueLine>("dialogue.json"), DialogueConditionEvaluator { raw ->
                val inventory = com.example.starborn.domain.inventory.InventoryService(object : com.example.starborn.domain.inventory.ItemCatalog {
                    override fun load() = Unit
                    override fun findItem(idOrAlias: String): Item? = null
                }).apply { restore(this@Harness.state.inventory) }
                isDialogueConditionMet(raw, state, inventory)
            }, DialogueTriggerHandler { events.performActions(DialogueTriggerParser.parse(it)) })
        }
        fun action(id: String) = events.handleTrigger("player_action", EventPayload.Action(id))
        fun solve(id: String, count: Int) { action(id); val s = requireNotNull(pending); s.advance(); repeat(count) { s.choose("correct") } }
        fun outcome(outcome: EventPayload.EncounterOutcome.Outcome) = events.handleTrigger(
            "encounter_${outcome.name.lowercase()}", EventPayload.EncounterOutcome(listOf("the_beast"), outcome, "sector9_canopy_ridge"))
    }
}

private inline fun <reified T> readW2(name: String): List<T> {
    val root = if (File("src/main/assets").isDirectory) File("src/main/assets") else File("app/src/main/assets")
    return requireNotNull(MoshiProvider.instance.adapter<List<T>>(Types.newParameterizedType(List::class.java, T::class.java)).fromJson(File(root, name).readText()))
}

private fun roundTrip(state: GameSessionState): GameSessionState = runBlocking {
    val dir = Files.createTempDirectory("starborn-w2-refinement-").toFile()
    try { val save = GameSessionPersistence(dir); save.writeSlot(1, state); requireNotNull(save.readSlot(1)) }
    finally { dir.deleteRecursively() }
}
