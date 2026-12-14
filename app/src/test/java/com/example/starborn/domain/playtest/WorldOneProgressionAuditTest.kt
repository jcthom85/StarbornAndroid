package com.example.starborn.domain.playtest

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.domain.event.EventHooks
import com.example.starborn.domain.event.EventManager
import com.example.starborn.domain.event.EventPayload
import com.example.starborn.domain.model.GameEvent
import com.example.starborn.domain.model.Room
import com.example.starborn.domain.session.GameSessionStore
import com.example.starborn.domain.session.migrateOpeningNarrativeState
import org.junit.Assert.*
import org.junit.Test

/** Regression checks for authored World 1 progression. */
class WorldOneProgressionAuditTest {
    private val reader = AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance)
    private val events = reader.readList<GameEvent>("events.json")

    private fun launchState() = GameSessionStore().apply {
        startQuest("w1_mq05")
        setQuestStage("w1_mq05", "launch_pod")
        setRoom("launch_pod")
    }

    @Test fun `early console tap stays retryable after restore`() {
        val store = launchState()
        val event = events.single { it.id == "w1_mq05_use_nav_console" }
        val room = reader.readList<Room>("rooms.json").single { it.id == "launch_pod" }
        val action = room.actions.single { it["action_event"] == "use_nav_console" }
        assertNull(action["requires_milestone"])
        var launches = 0
        val hooks = EventHooks(onPlayCinematic = { _, _ -> launches++ })
        EventManager(listOf(event), store, hooks).handleTrigger("player_action", EventPayload.Action("use_nav_console"))
        assertFalse("Locked feedback must not consume the launch event",
            event.id in store.state.value.completedEvents)
        store.setMilestone("ms_w1_chime_spliced")
        val restored = GameSessionStore().apply { restore(store.state.value) }
        EventManager(listOf(event), restored, hooks).handleTrigger("player_action", EventPayload.Action("use_nav_console"))
        assertEquals(1, launches)
    }

    @Test fun `launch with chime first reaches world two and grants once`() {
        val store = launchState().apply { setMilestone("ms_w1_chime_spliced") }
        var xp = 0
        val manager = EventManager(events, store, EventHooks(
            onGiveXp = { xp += it },
            onQuestTaskUpdated = { quest, task ->
                if (quest != null && task != null) store.setQuestTaskCompleted(quest, task, true)
            }
        ))
        manager.handleTrigger("player_action", EventPayload.Action("use_nav_console"))
        assertTrue("w1_mq05" in store.state.value.completedQuests)
        assertTrue("w2_mq01" in store.state.value.activeQuests)
        assertEquals("sector9_crash_site", store.state.value.roomId)
        assertEquals(250, xp)
        manager.handleTrigger("player_action", EventPayload.Action("use_nav_console"))
        assertEquals(250, xp)
    }

    @Test fun `cutter test refuses missing parts without consuming event then permits retry`() {
        val store = GameSessionStore().apply {
            setRoom("workshop_floor")
            startQuest("w1_mq01")
            setMilestone("ms_w1_mq01_cryo_repaired")
            setMilestone("ms_w1_mq01_governor_confirmed")
            listOf("use_tinkering_table", "patch_flux_liner", "confirm_governor_bypass").forEach {
                setQuestTaskCompleted("w1_mq01", it, true)
            }
        }
        val cutterEvents = events.filter { it.id in setOf("w1_mq01_cutter_surge", "w1_mq01_cut_test_power") }
        val scenes = linkedMapOf<String, () -> Unit>()
        val manager = EventManager(cutterEvents, store, EventHooks(onPlayCinematic = { id, done ->
            scenes[requireNotNull(id)] = done
        }))
        manager.handleTrigger("player_action", EventPayload.Action("w1_mq01_cutter_surge"))
        assertFalse("w1_mq01_cutter_surge" in store.state.value.completedEvents)
        assertTrue(scenes.isEmpty())
        store.setInventory(mapOf("functional_cryo_inductor" to 1))
        manager.handleTrigger("player_action", EventPayload.Action("w1_mq01_cutter_surge"))
        assertEquals(setOf("scene_cutter_sweep"), scenes.keys)
        assertFalse("ms_w1_mq01_cutter_under_load" in store.state.value.completedMilestones)
        manager.handleTrigger("player_action", EventPayload.Action("w1_mq01_cut_test_power"))
        assertEquals(setOf("scene_cutter_sweep"), scenes.keys)
        scenes.getValue("scene_cutter_sweep").invoke()
        assertTrue("ms_w1_mq01_cutter_under_load" in store.state.value.completedMilestones)
        manager.handleTrigger("player_action", EventPayload.Action("w1_mq01_cut_test_power"))
        assertEquals(setOf("scene_cutter_sweep", "scene_cutter_surge"), scenes.keys)
    }

    @Test fun `relic cinematic resumes followup after restore`() {
        val store = GameSessionStore().apply {
            startQuest("w1_mq03")
            setRoom("echo_heart")
        }
        val event = events.single { it.id == "w1_mq03_touch_relic" }
        EventManager(listOf(event), store, EventHooks(onPlayCinematic = { _, _ -> }))
            .handleTrigger("player_action", EventPayload.Action("w1_mq03_touch_relic"))
        assertTrue("scene_relic_sync" in store.state.value.pendingEventCinematics)
        val restored = GameSessionStore().apply { restore(store.state.value) }
        var forks = 0
        val manager = EventManager(listOf(event), restored, EventHooks(onGiveItem = { id, qty ->
            if (id == "tuning_fork") forks += qty
        }))
        manager.resumePendingCinematics()
        manager.resumePendingCinematics()
        assertEquals(1, forks)
        assertTrue("w1_mq03" in restored.state.value.completedQuests)
        assertTrue(restored.state.value.pendingEventCinematics.isEmpty())
    }

    @Test fun `lift and optional cinematic rewards wait for the ending and recover once`() {
        data class Ending(val event: String, val quest: String, val scene: String, val reward: String)
        val endings = listOf(
            Ending("w1_mq04_complete", "w1_mq04", "scene_w1_lift_separation", "ghost_signal_cell"),
            Ending("w1_sq04_compile_spoof", "w1_sq04", "scene_sq04_hack", "circuit_board"),
            Ending("w1_sq05_read_datapad", "w1_sq05", "scene_sq05_datapad", "crew_datapad")
        )
        for ((eventId, questId, sceneId, rewardId) in endings) {
            val event = events.single { it.id == eventId }
            val store = GameSessionStore().apply {
                startQuest(questId)
                if (questId == "w1_sq04") setQuestTaskCompleted(questId, "restore_protocol_spoof", true)
            }
            var rewards = 0
            EventManager(listOf(event), store, EventHooks(
                onPlayCinematic = { requested, _ -> assertEquals(sceneId, requested) },
                onGiveItem = { id, count -> if (id == rewardId) rewards += count }
            )).handleTrigger("player_action", EventPayload.Action(requireNotNull(event.trigger.action)))
            assertEquals(setOf(sceneId), store.state.value.pendingEventCinematics)
            assertEquals(0, rewards)
            assertFalse(questId in store.state.value.completedQuests)

            val restored = GameSessionStore().apply { restore(store.state.value) }
            val manager = EventManager(listOf(event), restored, EventHooks(
                onGiveItem = { id, count -> if (id == rewardId) rewards += count },
                onReward = { reward ->
                    assertEquals("toast", reward.presentation)
                    assertEquals(mapOf("ghost_signal_cell" to 1, "medkit" to 1, "ration_pack" to 2),
                        reward.items.associate { it.itemId to it.quantity })
                    rewards += reward.items.filter { it.itemId == rewardId }.sumOf { it.quantity ?: 1 }
                }
            ))
            repeat(2) { manager.resumePendingCinematics() }
            assertTrue(restored.state.value.pendingEventCinematics.isEmpty())
            assertTrue(questId in restored.state.value.completedQuests)
            assertEquals(1, rewards)
            if (questId == "w1_mq04") assertEquals("w1_mq05", restored.state.value.trackedQuestId)
        }
    }

    @Test fun `missing chime and failed consumption cannot grant splice milestone`() {
        val dialogue = org.json.JSONArray(java.io.File(
            listOf(java.io.File("app/src/main/assets"), java.io.File("src/main/assets")).first { it.isDirectory },
            "dialogue.json"
        ).readText())
        val line = (0 until dialogue.length()).map { dialogue.getJSONObject(it) }
            .single { it.getString("id") == "zeke_w1_mq05_pod_core_4" }
        val actions = com.example.starborn.domain.dialogue.DialogueTriggerParser.parse(line.getString("trigger"))
        val store = launchState()
        var attemptedTake = false
        val manager = EventManager(events, store, EventHooks(onTakeItem = { _, _ -> attemptedTake = true; false }))
        manager.performActions(actions)
        assertFalse(attemptedTake)
        store.setInventory(mapOf("ghost_signal_cell" to 1))
        manager.performActions(actions)
        assertTrue(attemptedTake)
        assertFalse("Failed resource consumption must stop the splice reward",
            "ms_w1_chime_spliced" in store.state.value.completedMilestones)
    }

    @Test fun `migration reopens stuck launch but preserves pending and completed launches`() {
        val state = launchState().state.value.copy(completedEvents = setOf("w1_mq05_use_nav_console"))
        assertFalse("w1_mq05_use_nav_console" in state.migrateOpeningNarrativeState().completedEvents)
        assertTrue("w1_mq05_use_nav_console" in state.copy(pendingEventCinematics = setOf("scene_launch_crash"))
            .migrateOpeningNarrativeState().completedEvents)
        assertTrue("w1_mq05_use_nav_console" in state.copy(completedQuests = setOf("w1_mq05"))
            .migrateOpeningNarrativeState().completedEvents)
    }

    @Test fun `sold opening part is restored once and parts are unsellable`() {
        val store = GameSessionStore().apply {
            startQuest("w1_mq01")
            setQuestTaskCompleted("w1_mq01", "equip_starter_gear", true)
        }
        val migrated = store.state.value.migrateOpeningNarrativeState()
        assertEquals(1, migrated.inventory["cryo_inductor"])
        assertEquals(migrated, migrated.migrateOpeningNarrativeState())
        val items = reader.readList<com.example.starborn.domain.model.Item>("items.json")
        listOf("cryo_inductor", "functional_cryo_inductor").forEach { id ->
            assertTrue(items.single { it.id == id }.unsellable)
        }
    }

    @Test fun `completed fork migration consumes at most one spare coil across reloads`() {
        val state = com.example.starborn.domain.session.GameSessionState(
            completedQuests = setOf("w1_mq03"), inventory = mapOf("functional_cryo_inductor" to 3))
        val once = state.migrateOpeningNarrativeState()
        assertEquals(2, once.inventory["functional_cryo_inductor"])
        assertEquals(once, once.migrateOpeningNarrativeState())
    }
}
