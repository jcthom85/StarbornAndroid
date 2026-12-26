package com.example.starborn.feature.exploration

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.domain.quest.visibleTasks
import com.example.starborn.feature.exploration.presentation.QuestJournalGrouping
import com.example.starborn.domain.model.Room
import com.example.starborn.domain.model.HubNode
import com.example.starborn.domain.model.Quest
import com.example.starborn.domain.model.DialogueLine
import com.example.starborn.domain.model.GameEvent
import com.example.starborn.domain.event.EventManager
import com.example.starborn.domain.event.EventPayload
import com.example.starborn.domain.event.EventHooks
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.domain.session.GameSessionStore
import com.example.starborn.domain.session.migrateOpeningNarrativeState
import com.example.starborn.feature.exploration.presentation.resolveRoomDescription
import com.example.starborn.feature.exploration.viewmodel.narrativeActionVisible
import org.junit.Assert.*
import org.junit.Test

class WorldOneDiscoverabilityStateTest {
    private val reader = AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance)

    @Test fun `room consequences respect progress and the optional roll adds no gate`() {
        val rooms = reader.readList<Room>("rooms.json").associateBy { it.id }
        fun prose(id: String, vararg flags: String) =
            requireNotNull(resolveRoomDescription(rooms.getValue(id), emptyMap(), flags.toSet(), false))
        assertTrue("Bulwark" in prose("admin_security"))
        assertTrue("open jaws" in prose("admin_security", "ms_w1_guardbreak_trained"))
        assertTrue("miners pass parcels" in prose("trade_scrapper", "ms_w1_sq01_complete"))
        assertTrue("Onions" in prose("pit_mess", "ms_w1_sq02_vent_patched"))
        assertTrue("ordnance rack" in prose("launch_checkpoint", "ms_w1_sq04_complete"))
        assertTrue("empty" in prose("launch_checkpoint", "ms_w1_sq04_complete", "ms_w1_sq04_checkpoint_spoofed"))
        val order = rooms.getValue("checkpoint_booth").actions.single { it["name"] == "printed order" }
        for (flags in listOf(emptySet(), setOf("ms_w1_mq02_zeke_override"))) {
            val visible = narrativeActionVisible(order, emptyMap(), emptyMap(), flags)
            assertEquals(flags.isNotEmpty(), visible)
            assertEquals(visible, "printed order" in prose("checkpoint_booth", *flags.toTypedArray()))
        }
        val cleared = arrayOf("ms_w1_warden_defeated", "ms_w1_mq04_complete")
        val roll = "ms_w1_roll_restored"
        assertFalse("4-C" in prose("launch_bay", *cleared))
        assertFalse("4-C" in prose("launch_bay", roll))
        assertTrue("4-C" in prose("launch_bay", *cleared, roll))
        for (extra in listOf(emptyArray<String>(), arrayOf(roll))) {
            assertTrue("[npc:Zeke]" in prose("launch_bay", *cleared, *extra))
            assertFalse("[npc:Zeke]" in prose("launch_bay", *cleared, *extra, "ms_w1_zeke_directed_to_pod"))
        }
    }

    @Test fun `pod descriptions place Zeke on the correct side of the hatch on either Warden route`() {
        val rooms = reader.readList<Room>("rooms.json").associateBy { it.id }
        val defeated = "ms_w1_warden_defeated"
        val crossed = "ms_w1_mq04_complete"
        val boarded = "ms_w1_zeke_directed_to_pod"
        val ready = "ms_w1_chime_spliced"
        for (milestones in listOf(emptySet(), setOf(defeated), setOf(crossed), setOf(crossed, defeated),
            setOf(crossed, defeated, boarded), setOf(crossed, defeated, boarded, ready))) {
            fun prose(room: String) = requireNotNull(resolveRoomDescription(rooms.getValue(room), emptyMap(), milestones, false))
            val bay = prose("launch_bay")
            val core = prose("launch_pod")
            assertEquals(defeated !in milestones, "[npc:The Warden]" in bay)
            assertEquals(crossed in milestones && boarded !in milestones, "[npc:Zeke]" in bay)
            assertEquals(boarded in milestones, "[npc:Zeke]" in core)
            assertEquals(ready in milestones, "green" in core)
        }
    }

    @Test fun `launch journal distinguishes Zeke handoff from console activation`() {
        val rooms = reader.readList<Room>("rooms.json").associateBy { it.id }
        val tasks = reader.readList<Quest>("quests.json").single { it.id == "w1_mq05" }
            .stages.flatMap { it.tasks }.associateBy { it.id }
        assertEquals("launch_pod", rooms.getValue("launch_bay").connections["north"])
        val splice = tasks.getValue("splice_chime").text
        assertTrue(splice.contains(rooms.getValue("launch_bay").title))
        assertTrue(splice.contains(rooms.getValue("launch_pod").title))
        assertTrue(splice.contains("talk again"))
        val launch = tasks.getValue("launch_from_colony").text
        assertTrue(launch.contains("navigation console"))
        assertTrue(launch.contains(rooms.getValue("launch_pod").title))
        assertEquals("use_nav_console", rooms.getValue("launch_pod").actions
            .single { it["name"] == "navigation console" }["action_event"])
        val lines = reader.readList<DialogueLine>("dialogue.json").associateBy { it.id }
        assertTrue(lines.getValue("zeke_w1_mq05_defeat_warden_3").trigger.orEmpty()
            .contains("set_milestone:ms_w1_zeke_directed_to_pod"))
        assertTrue(lines.getValue("zeke_w1_mq05_pod_core_1").condition.orEmpty()
            .contains("milestone:ms_w1_zeke_directed_to_pod"))
        assertTrue(lines.getValue("zeke_w1_mq05_pod_core_4").trigger.orEmpty()
            .contains("player_action:w1_mq05_splice_chime"))
    }

    @Test fun `mine instructions distinguish elevator route from bulwark detour`() {
        val rooms = reader.readList<Room>("rooms.json").associateBy { it.id }
        assertEquals("admin_elevator", rooms.getValue("admin_lobby").connections["west"])
        assertEquals("mine_landing", rooms.getValue("admin_elevator").connections["north"])
        assertEquals("mine_checkpoint", rooms.getValue("mine_junction").connections["north"])
        assertEquals("mine_conveyor", rooms.getValue("mine_junction").connections["east"])
        val tasks = reader.readList<Quest>("quests.json").single { it.id == "w1_mq03" }
            .stages.flatMap { it.tasks }.associateBy { it.id }
        assertTrue(tasks.getValue("talk_to_bogs").text.contains(rooms.getValue("admin_lobby").title))
        assertTrue(tasks.getValue("use_deep_elevator").text.contains(rooms.getValue("admin_elevator").title))
        assertTrue(tasks.getValue("break_riot_guard").text.contains(rooms.getValue("mine_checkpoint").title))
        val lobby = rooms.getValue("admin_lobby")
        fun prose(room: Room, vararg flags: String) =
            requireNotNull(resolveRoomDescription(room, emptyMap(), flags.toSet(), false))
        assertTrue(prose(lobby, "ms_w1_mq02_complete").contains("one"))
        assertTrue(prose(lobby, "ms_w1_mq02_complete", "ms_w1_sq03_started").contains("Security Post"))
        assertTrue(prose(lobby, "ms_w1_mq02_complete", "ms_w1_sq03_started", "ms_w1_mq03_bogs_talked")
            .contains("west to the Elevator Lobby"))
        val elevator = rooms.getValue("admin_elevator")
        assertFalse(prose(elevator).contains("DESCENT APPROVED"))
        assertTrue(prose(elevator, "ms_w1_mq03_bogs_talked").contains("DESCENT APPROVED"))
        listOf(emptySet(), setOf("ms_w1_mq03_bogs_talked")).forEach { milestones ->
            val prose = requireNotNull(resolveRoomDescription(elevator, emptyMap(), milestones, false))
            listOf("warning signs", "scanner", "cables").forEach { assertTrue(prose.contains(it, ignoreCase = true)) }
        }
    }

    @Test fun `clearance instructions follow the walkable yard and pre-badge booth route`() {
        val rooms = reader.readList<Room>("rooms.json").associateBy { it.id }
        val node = reader.readList<HubNode>("hub_nodes.json").single { it.id == "admin_gate" }
        assertEquals("workshop_yard", rooms.getValue("workshop_floor").connections["south"])
        assertEquals("workshop_loft", rooms.getValue("workshop_floor").connections["west"])
        assertEquals("transition", node.entryPolicy)
        assertEquals(node.entryRoom, rooms.getValue("workshop_yard").connections["west"])
        assertEquals("workshop_yard", rooms.getValue(node.entryRoom).connections["east"])
        assertEquals("checkpoint_queue", node.entryRoom)
        assertTrue(node.unlockConditions.any { it.type == "quest_completed" && it.questId == "w1_mq01" })
        assertEquals("checkpoint_bay", rooms.getValue(node.entryRoom).connections["north"])
        assertEquals("checkpoint_booth", rooms.getValue("checkpoint_bay").connections["east"])
        val tasks = reader.readList<Quest>("quests.json").single { it.id == "w1_mq02" }
            .stages.flatMap { it.tasks }.associateBy { it.id }
        val approach = tasks.getValue("approach_admin_gate").text
        assertTrue(approach.indexOf("south") in 0 until approach.indexOf("west"))
        assertTrue(approach.contains(rooms.getValue(node.entryRoom).title))
        assertTrue(approach.contains("west"))
        assertTrue(approach.contains("north"))
        assertTrue(approach.contains(rooms.getValue("checkpoint_bay").title))
        assertTrue(tasks.getValue("meet_zeke").text.contains(rooms.getValue("checkpoint_booth").title))
        val directions = reader.readList<DialogueLine>("dialogue.json").filter {
            it.id in setOf("jed_w1_mq02_handoff_3", "jed_w1_mq02_reminder")
        }
        assertEquals(2, directions.size)
        directions.forEach {
            assertTrue(it.text.contains("South"))
            assertTrue(it.text.contains("west"))
            assertTrue(it.text.contains("east"))
            assertTrue(it.text.contains(rooms.getValue("checkpoint_bay").title))
            assertTrue(it.text.contains(rooms.getValue("checkpoint_booth").title))
            assertFalse(it.text.contains("Admin window"))
        }
    }

    @Test fun `clearance direction follows Nova after detours without rewriting journal history`() {
        val quests = reader.readList<Quest>("quests.json").associateBy { it.id }
        val stage = quests.getValue("w1_mq02").stages.first()
        fun goal(room: String, done: Set<String> = emptySet()) =
            stage.visibleTasks("w1_mq02", done, emptySet(), false, room).first { it.id !in done }.text
        assertTrue(goal("workshop_floor").startsWith("South"))
        assertTrue(goal("workshop_loft").startsWith("East"))
        assertTrue(goal("workshop_yard").startsWith("West"))
        assertTrue(goal("trade_strip").startsWith("West"))
        val reached = setOf("approach_admin_gate")
        assertTrue(goal("checkpoint_queue", reached).contains("north"))
        assertTrue(goal("workshop_yard", reached).startsWith("West"))
        assertEquals("Show Hank your badge in the Search Bay.", goal("checkpoint_bay", reached))
        assertEquals(stage.tasks, stage.visibleTasks("w1_mq02", reached, emptySet(), true, "workshop_floor"))
        assertFalse(quests.getValue("w1_mq01").showCompletionPopup)
        assertTrue(QuestJournalGrouping.isMainQuest("w1_sq03"))
        assertFalse(QuestJournalGrouping.isMainQuest("w1_sq04"))
        assertEquals(2, quests.getValue("w1_sq03").stages.flatMap { it.tasks }.count { it.optional })
    }

    @Test fun `dark and partial states retain references for executable interactions`() {
        val rooms = reader.readList<Room>("rooms.json").associateBy { it.id }
        val events = reader.readList<GameEvent>("events.json")
        data class Case(val room: String, val label: String, val state: GameSessionState, val dark: Boolean = false)
        val fault = GameSessionState(activeQuests = setOf("w1_mq01"),
            completedMilestones = setOf("ms_w1_mq01_fault_visible"),
            roomStates = mapOf("pit_nova_bunk" to mapOf("light_on" to true)))
        // Unlit dark closets must hide their hidden stashes until light_on is switched on
        listOf(
            "pit_storage" to "loose floor panel",
            "workshop_basement" to "components chest",
            "medbay_storage" to "cryogenic locker",
            "server_backup" to "archive terminal",
            "server_backup" to "cases"
        ).forEach { (roomId, label) ->
            val darkAction = rooms.getValue(roomId).actions.single { it["name"] == label }
            assertFalse("$roomId:$label must be hidden in darkness",
                narrativeActionVisible(darkAction, mapOf("dark" to true, "light_on" to false), emptyMap(), emptySet()))
        }

        val cases = listOf(
            Case("pit_nova_bunk", "door control panel", fault),
            Case("pit_storage", "loose floor panel", GameSessionState(roomStates = mapOf("pit_storage" to mapOf("light_on" to true)))),
            Case("server_backup", "archive terminal", GameSessionState(roomStates = mapOf("server_backup" to mapOf("light_on" to true)))),
            Case("workshop_basement", "components chest", GameSessionState(roomStates = mapOf("workshop_basement" to mapOf("light_on" to true)))),
            Case("medbay_storage", "cryogenic locker", GameSessionState(roomStates = mapOf("medbay_storage" to mapOf("light_on" to true)))),
            Case("workshop_yard", "loader diagnostic strip", GameSessionState(
                activeQuests = setOf("w1_mq01"),
                completedMilestones = setOf("ms_w1_mq01_safety_fault_inspected"),
                roomStates = mapOf("workshop_yard" to mapOf("loader_cleared" to true)))),
            Case("medbay_vents", "toxic blockage", GameSessionState(
                activeQuests = setOf("w1_sq02"),
                questTasksCompleted = mapOf("w1_sq02" to setOf("reroute_airflow")),
                roomStates = mapOf("medbay_vents" to mapOf("toxic_blockage_cleared" to true)))),
            Case("server_hub", "terminal", GameSessionState(
                activeQuests = setOf("w1_sq04"),
                questTasksCompleted = mapOf("w1_sq04" to setOf("restore_protocol_spoof")),
                roomStates = mapOf("server_hub" to mapOf("override_applied" to true))))
        )
        cases.forEach { case ->
            val room = rooms.getValue(case.room)
            val state = case.state.migrateOpeningNarrativeState()
            val flags = state.roomStates[case.room].orEmpty()
            val action = room.actions.single { it["name"] == case.label }
            assertTrue(case.toString(), narrativeActionVisible(action, emptyMap(), flags, state.completedMilestones))
            val eventName = action["action_event"] as String
            val matching = events.filter { it.trigger.action == eventName }
            assertTrue(matching.isNotEmpty())
            val store = GameSessionStore().apply { restore(state) }
            var executed = false
            EventManager(matching, store, EventHooks(onEventCompleted = { executed = true }))
                .handleTrigger("player_action", EventPayload.Action(eventName))
            assertTrue("Event must execute for $case", executed)
            val prose = requireNotNull(resolveRoomDescription(room, flags, state.completedMilestones, case.dark))
            assertTrue("Missing reference for $case", prose.contains(case.label, true))
        }
    }
    @Test fun `shunt datapad is named whenever power and quest gates expose it`() {
        val room = AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance)
            .readList<Room>("rooms.json").single { it.id == "mine_shunt" }
        val action = room.actions.single { it["name"] == "crew datapad" }
        for (powered in listOf(false, true)) for (completed in listOf(false, true)) {
            val milestones = setOfNotNull(
                "ms_mine_power_on".takeIf { powered },
                "ms_w1_sq05_completed".takeIf { completed })
            val visible = narrativeActionVisible(action, emptyMap(), emptyMap(), milestones)
            assertEquals(powered && !completed, visible)
            // Generator power selects the lit description in production.
            val prose = requireNotNull(resolveRoomDescription(room, emptyMap(), milestones, !powered))
            if (visible) assertTrue(prose.contains("crew datapad", true))
        }
        assertFalse(room.description.contains("crew datapad", true))
    }

    @Test fun `post-surge workshop and upper lift landing retire lower or blown equipment actions`() {
        val rooms = reader.readList<Room>("rooms.json").associateBy { it.id }
        val workshop = rooms.getValue("workshop_floor")
        val postSurgeMilestones = setOf("ms_w1_mq01_cryo_repaired", "ms_w1_mq01_cutter_surge", "ms_w1_mq01_complete")
        val postSurgeState = mapOf("cryo_inductor_installed" to true, "cutter_surge_complete" to true)
        for (name in listOf("repair bench", "mining cutter", "Flux Liner", "live cutter test", "Cut bench power")) {
            val action = workshop.actions.single { it["name"] == name }
            assertFalse("workshop_floor:$name must retire after cutter surge",
                narrativeActionVisible(action, emptyMap(), postSurgeState, postSurgeMilestones))
        }

        val lift = rooms.getValue("launch_lift")
        for (name in listOf("override panel", "hydraulics")) {
            val action = lift.actions.single { it["name"] == name }
            assertTrue("launch_lift:$name should be inspectable before farewell",
                narrativeActionVisible(action, emptyMap(), emptyMap(), setOf("ms_w1_mq03_complete")))
            assertFalse("launch_lift:$name must retire at upper landing after farewell",
                narrativeActionVisible(action, emptyMap(), emptyMap(), setOf("ms_w1_mq03_complete", "ms_w1_mq04_complete")))
        }

        val mess = rooms.getValue("pit_mess")
        for (flags in listOf(emptySet(), setOf("ms_w1_mq01_cutter_surge"), setOf("ms_w1_sq02_vent_patched"))) {
            val prose = requireNotNull(resolveRoomDescription(mess, emptyMap(), flags, false))
            assertTrue("pit_mess should expose ceramic rooster across variants ($flags)",
                prose.contains("ceramic rooster", ignoreCase = true))
        }
    }
}
