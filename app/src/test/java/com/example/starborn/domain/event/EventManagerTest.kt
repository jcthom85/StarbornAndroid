package com.example.starborn.domain.event

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.domain.model.EventAction
import com.example.starborn.domain.model.EventCondition
import com.example.starborn.domain.model.EventReward
import com.example.starborn.domain.model.EventTrigger
import com.example.starborn.domain.model.GameEvent
import com.example.starborn.domain.session.GameSessionStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EventManagerTest {

    @Test
    fun authoredStarterKitDeliversOneStructuredRewardEvenOnRepeatedDispatch() {
        val reader = AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance)
        val events = reader.readList<GameEvent>("events.json")
        val received = mutableListOf<EventReward>()
        val manager = EventManager(events, GameSessionStore(), EventHooks(onReward = { received.add(it) }))
        repeat(2) {
            manager.handleTrigger("player_action", EventPayload.Action("w1_mq01_receive_starter_kit"))
        }
        val kit = received.single()
        assertEquals(null, kit.presentation)
        assertEquals(3, kit.items.size)
        assertEquals(
            mapOf("cryo_inductor" to 1, "scrap_metal" to 2, "ration_pack" to 1),
            kit.items.associate { it.itemId to it.quantity }
        )
    }

    @Test
    fun repeatedRecruitmentDoesNotAnnounceOrModifyAnExistingPartyMember() {
        val store = GameSessionStore()
        val announcements = mutableListOf<String>()
        val manager = EventManager(events = emptyList(), sessionStore = store,
            eventHooks = EventHooks(onPartyMemberJoined = { announcements.add(it) }))
        val recruit = listOf(EventAction(type = "add_party_member", itemId = "zeke"))
        manager.performActions(recruit)
        val recruited = store.state.value
        repeat(3) { manager.performActions(recruit) }
        assertEquals(listOf("zeke"), announcements)
        assertEquals(recruited, store.state.value)
        // Loading an existing party must also remain quiet, regardless of event history.
        val reloaded = GameSessionStore().apply { restore(recruited) }
        EventManager(events = emptyList(), sessionStore = reloaded,
            eventHooks = EventHooks(onPartyMemberJoined = { announcements.add(it) }))
            .performActions(recruit)
        assertEquals(listOf("zeke"), announcements)
        assertEquals(1, reloaded.state.value.partyMembers.count { it == "zeke" })
    }

    @Test
    fun triggerEligibilityChecksGatesWithoutExecutingAndRejectsCompletedEvents() {
        val store = GameSessionStore()
        val manager = EventManager(
            events = listOf(GameEvent(
                id = "tuning_complete",
                trigger = EventTrigger(type = "player_action", action = "tune"),
                conditions = listOf(EventCondition(type = "quest_active", questId = "finale")),
                actions = listOf(EventAction(type = "set_milestone", milestone = "tuned"))
            )),
            sessionStore = store
        )
        val payload = EventPayload.Action("tune")
        assertEquals(false, manager.canHandleTrigger("player_action", payload))
        manager.performActions(listOf(EventAction(type = "start_quest", questId = "finale")))
        val before = store.state.value
        assertTrue(manager.canHandleTrigger("player_action", payload))
        assertEquals(before, store.state.value)
        assertEquals(false, manager.canHandleTrigger("player_action", EventPayload.Action("other")))
        manager.handleTrigger("player_action", payload)
        assertTrue("tuned" in store.state.value.completedMilestones)
        assertEquals(false, manager.canHandleTrigger("player_action", payload))
    }

    @Test
    fun nodeProgressActionsDelegateToHooks() {
        val sessionStore = GameSessionStore()
        val calls = mutableListOf<String>()
        val event = GameEvent(
            id = "evt_nodes",
            trigger = EventTrigger(type = "custom"),
            repeatable = true,
            actions = listOf(
                EventAction(type = "reveal_node", nodeId = "hidden_node"),
                EventAction(type = "unlock_node", nodeId = "locked_node"),
                EventAction(type = "complete_node", nodeId = "finished_node")
            )
        )
        val manager = EventManager(
            events = listOf(event),
            sessionStore = sessionStore,
            eventHooks = EventHooks(
                onRevealNode = { calls += "reveal:$it" },
                onUnlockNode = { calls += "unlock:$it" },
                onCompleteNode = { calls += "complete:$it" }
            )
        )

        manager.handleTrigger("custom")

        assertEquals(
            listOf("reveal:hidden_node", "unlock:locked_node", "complete:finished_node"),
            calls
        )
        val state = sessionStore.state.value
        assertTrue(state.revealedNodes.contains("hidden_node"))
        assertTrue(state.unlockedNodes.contains("locked_node"))
        assertTrue(state.completedNodes.contains("finished_node"))
    }

    @Test
    fun laterEventsInSameTriggerSeeStateChangedByEarlierEvents() {
        val sessionStore = GameSessionStore()
        var message: String? = null
        val manager = EventManager(
            events = listOf(
                GameEvent(
                    id = "evt_start_quest",
                    trigger = EventTrigger(type = "custom"),
                    actions = listOf(EventAction(type = "start_quest", questId = "handoff_quest"))
                ),
                GameEvent(
                    id = "evt_react_to_started_quest",
                    trigger = EventTrigger(type = "custom"),
                    conditions = listOf(EventCondition(type = "quest_active", questId = "handoff_quest")),
                    actions = listOf(EventAction(type = "show_message", message = "Quest is active"))
                )
            ),
            sessionStore = sessionStore,
            eventHooks = EventHooks(onMessage = { message = it })
        )

        manager.handleTrigger("custom")

        assertTrue(sessionStore.state.value.activeQuests.contains("handoff_quest"))
        assertEquals("Quest is active", message)
    }

    @Test
    fun playCinematicExecutesFollowUpActions() {
        val sessionStore = GameSessionStore()
        var cinematicTriggered: String? = null
        var milestoneTriggered: String? = null

        val onCompleteAction = EventAction(
            type = "set_milestone",
            milestone = "ms_test"
        )
        val cinematicAction = EventAction(
            type = "play_cinematic",
            sceneId = "scene_intro",
            onComplete = listOf(onCompleteAction)
        )
        val event = GameEvent(
            id = "evt_test",
            trigger = EventTrigger(type = "custom"),
            repeatable = true,
            actions = listOf(cinematicAction)
        )

        val manager = EventManager(
            events = listOf(event),
            sessionStore = sessionStore,
            eventHooks = EventHooks(
                onPlayCinematic = { sceneId, onComplete ->
                    cinematicTriggered = sceneId
                    onComplete()
                },
                onMilestoneSet = { milestoneTriggered = it }
            )
        )

        manager.handleTrigger("custom")

        assertEquals("scene_intro", cinematicTriggered)
        assertEquals("ms_test", milestoneTriggered)
        assertTrue(sessionStore.state.value.completedMilestones.contains("ms_test"))
    }

    @Test
    fun nonRepeatableEventRunsOnce() {
        val sessionStore = GameSessionStore()
        var messageCount = 0
        val event = GameEvent(
            id = "evt_once",
            trigger = EventTrigger(type = "custom"),
            repeatable = false,
            actions = listOf(
                EventAction(
                    type = "show_message",
                    message = "Hello"
                )
            )
        )
        val manager = EventManager(
            events = listOf(event),
            sessionStore = sessionStore,
            eventHooks = EventHooks(
                onMessage = { messageCount++ }
            )
        )

        manager.handleTrigger("custom")
        manager.handleTrigger("custom")

        assertEquals(1, messageCount)
        assertTrue(sessionStore.state.value.completedEvents.contains("evt_once"))
    }

    @Test
    fun legacyQuestCompleteShowMessageIsSuppressed() {
        val sessionStore = GameSessionStore()
        val messages = mutableListOf<String>()
        val completedQuests = mutableListOf<String?>()
        val event = GameEvent(
            id = "evt_complete",
            trigger = EventTrigger(type = "custom"),
            actions = listOf(
                EventAction(
                    type = "show_message",
                    message = "Quest Complete: Sleeping Giant\n\nLegacy plain popup."
                ),
                EventAction(type = "complete_quest", completeQuest = "w2_mq03")
            )
        )
        val manager = EventManager(
            events = listOf(event),
            sessionStore = sessionStore,
            eventHooks = EventHooks(
                onMessage = messages::add,
                onQuestCompleted = completedQuests::add
            )
        )

        manager.handleTrigger("custom")

        assertTrue(messages.isEmpty())
        assertEquals(listOf("w2_mq03"), completedQuests)
        assertTrue(sessionStore.state.value.completedQuests.contains("w2_mq03"))
    }

    @Test
    fun encounterVictoryCanBeScopedToRoom() {
        val sessionStore = GameSessionStore()
        var messageCount = 0
        val event = GameEvent(
            id = "evt_room_scoped_victory",
            trigger = EventTrigger(
                type = "encounter_victory",
                room = "mine_checkpoint",
                enemies = listOf("acoustic_bulwark")
            ),
            actions = listOf(
                EventAction(type = "show_message", message = "Correct bulwark defeated")
            )
        )
        val manager = EventManager(
            events = listOf(event),
            sessionStore = sessionStore,
            eventHooks = EventHooks(
                onMessage = { messageCount++ }
            )
        )

        manager.handleTrigger(
            "encounter_victory",
            EventPayload.EncounterOutcome(
                enemyIds = listOf("acoustic_bulwark"),
                outcome = EventPayload.EncounterOutcome.Outcome.VICTORY,
                roomId = "workshop_dock"
            )
        )
        manager.handleTrigger(
            "encounter_victory",
            EventPayload.EncounterOutcome(
                enemyIds = listOf("acoustic_bulwark"),
                outcome = EventPayload.EncounterOutcome.Outcome.VICTORY,
                roomId = "mine_checkpoint"
            )
        )

        assertEquals(1, messageCount)
        assertTrue(sessionStore.state.value.completedEvents.contains("evt_room_scoped_victory"))
    }

    @Test
    fun questStageConditionMatches() {
        val sessionStore = GameSessionStore()
        sessionStore.startQuest("quest_intro")
        sessionStore.setQuestStage("quest_intro", "stage_one")
        var triggered = false
        val event = GameEvent(
            id = "evt_stage_gate",
            trigger = EventTrigger(type = "custom"),
            repeatable = true,
            actions = listOf(
                EventAction(type = "show_message", message = "Stage reached")
            ),
            conditions = listOf(
                EventCondition(
                    type = "quest_stage",
                    questId = "quest_intro",
                    stageId = "stage_one"
                )
            )
        )
        val manager = EventManager(
            events = listOf(event),
            sessionStore = sessionStore,
            eventHooks = EventHooks(
                onMessage = { triggered = true }
            )
        )

        manager.handleTrigger("custom")

        assertTrue("Event should run when quest stage matches", triggered)
    }

    @Test
    fun startQuestActionTracksNewlyAssignedQuest() {
        val sessionStore = GameSessionStore()
        sessionStore.startQuest("old_quest", track = true)
        val event = GameEvent(
            id = "evt_start_quest",
            trigger = EventTrigger(type = "custom"),
            repeatable = true,
            actions = listOf(
                EventAction(
                    type = "start_quest",
                    questId = "new_quest"
                )
            )
        )
        val manager = EventManager(
            events = listOf(event),
            sessionStore = sessionStore
        )

        manager.handleTrigger("custom")

        assertTrue(sessionStore.state.value.activeQuests.contains("new_quest"))
        assertEquals("new_quest", sessionStore.state.value.trackedQuestId)
    }

    @Test
    fun takeItemDelegatesToHook() {
        val sessionStore = GameSessionStore()
        var removedItemId: String? = null
        var removedQuantity: Int? = null
        val event = GameEvent(
            id = "evt_take_item",
            trigger = EventTrigger(type = "custom"),
            repeatable = true,
            actions = listOf(
                EventAction(
                    type = "take_item",
                    itemId = "quest_item",
                    quantity = 2
                )
            )
        )
        val manager = EventManager(
            events = listOf(event),
            sessionStore = sessionStore,
            eventHooks = EventHooks(
                onTakeItem = { itemId, qty ->
                    removedItemId = itemId
                    removedQuantity = qty
                    true
                }
            )
        )

        manager.handleTrigger("custom")

        assertEquals("quest_item", removedItemId)
        assertEquals(2, removedQuantity)
    }

    @Test
    fun giveRewardDelegatesCreditsAndXpToHook() {
        val sessionStore = GameSessionStore()
        var receivedReward: EventReward? = null
        val event = GameEvent(
            id = "evt_reward",
            trigger = EventTrigger(type = "custom"),
            repeatable = true,
            actions = listOf(
                EventAction(
                    type = "give_reward",
                    xp = 40,
                    credits = 75
                )
            )
        )
        val manager = EventManager(
            events = listOf(event),
            sessionStore = sessionStore,
            eventHooks = EventHooks(
                onReward = { reward -> receivedReward = reward }
            )
        )

        manager.handleTrigger("custom")

        val reward = receivedReward ?: error("Expected reward hook to receive payload")
        assertEquals(40, reward.xp)
        assertEquals(75, reward.credits)
    }

    @Test
    fun playCinematicTriggersHook() {
        val sessionStore = GameSessionStore()
        var playedScene: String? = null
        var completed = false
        val event = GameEvent(
            id = "evt_cinematic_test",
            trigger = EventTrigger(type = "custom"),
            repeatable = true,
            actions = listOf(
                EventAction(
                    type = "play_cinematic",
                    sceneId = "scene_test",
                    onComplete = listOf(EventAction(type = "set_milestone", milestone = "ms_done"))
                )
            )
        )
        val manager = EventManager(
            events = listOf(event),
            sessionStore = sessionStore,
            eventHooks = EventHooks(
                onPlayCinematic = { sceneId, done ->
                    playedScene = sceneId
                    done()
                },
                onMilestoneSet = {
                    if (it == "ms_done") completed = true
                }
            )
        )

        manager.handleTrigger("custom")

        assertEquals("scene_test", playedScene)
        assertTrue(completed)
        assertTrue(sessionStore.state.value.completedMilestones.contains("ms_done"))
    }

    @Test
    fun audioLayerActionDelegatesToHook() {
        val sessionStore = GameSessionStore()
        var receivedSpec: AudioLayerCommandSpec? = null
        val event = GameEvent(
            id = "evt_audio_layer",
            trigger = EventTrigger(type = "custom"),
            repeatable = true,
            actions = listOf(
                EventAction(
                    type = "audio_layer",
                    audioLayer = "music",
                    audioCueId = "hero_theme",
                    audioGain = 0.5f,
                    audioFadeMs = 750L,
                    audioLoop = true
                )
            )
        )
        val manager = EventManager(
            events = listOf(event),
            sessionStore = sessionStore,
            eventHooks = EventHooks(
                onAudioLayerCommand = { receivedSpec = it }
            )
        )

        manager.handleTrigger("custom")

        val spec = receivedSpec ?: error("AudioLayerCommandSpec was not emitted")
        assertEquals("music", spec.layer)
        assertEquals("hero_theme", spec.cueId)
        assertEquals(0.5f, spec.gain)
        assertEquals(750L, spec.fadeMs)
        assertEquals(true, spec.loop)
        assertEquals(false, spec.stop)
    }

    @Test
    fun systemTutorialActionInvokesHookWithContext() {
        val sessionStore = GameSessionStore()
        var receivedScene: String? = null
        var receivedContext: String? = null
        var completionInvoked = false
        val event = GameEvent(
            id = "evt_system_tutorial",
            trigger = EventTrigger(type = "custom"),
            repeatable = true,
            actions = listOf(
                EventAction(
                    type = "system_tutorial",
                    sceneId = "scene_inventory_basics",
                    context = "inventory"
                )
            )
        )
        val manager = EventManager(
            events = listOf(event),
            sessionStore = sessionStore,
            eventHooks = EventHooks(
                onSystemTutorial = { sceneId, context, _, done ->
                    receivedScene = sceneId
                    receivedContext = context
                    done()
                    completionInvoked = true
                    true
                }
            )
        )

        manager.handleTrigger("custom")

        assertEquals("scene_inventory_basics", receivedScene)
        assertEquals("inventory", receivedContext)
        assertTrue("Completion callback should run", completionInvoked)
    }

    @Test
    fun itemAcquiredTriggerMatchesExplicitItemTypesForSnacksAndMods() {
        val sessionStore = GameSessionStore()
        val fired = mutableListOf<String>()
        val snackEvent = GameEvent(
            id = "w2_snacks_tutorial",
            trigger = EventTrigger(type = "item_acquired", itemType = "snack"),
            actions = listOf(EventAction(type = "system_tutorial", sceneId = "equipped_snacks", context = "Snacks"))
        )
        val modEvent = GameEvent(
            id = "w1_mod_acquired_tutorial",
            trigger = EventTrigger(type = "item_acquired", itemType = "mod"),
            actions = listOf(EventAction(type = "system_tutorial", sceneId = "mod_slots_basics", context = "Tinker"))
        )
        val manager = EventManager(
            events = listOf(snackEvent, modEvent),
            sessionStore = sessionStore,
            eventHooks = EventHooks(
                onSystemTutorial = { sceneId, _, _, done ->
                    if (sceneId != null) fired += sceneId
                    done()
                    true
                }
            )
        )

        manager.handleTrigger("item_acquired", EventPayload.ItemAcquired("medkit", "consumable"))
        assertTrue("Consumables should not trigger snack or mod tutorials", fired.isEmpty())

        manager.handleTrigger("item_acquired", EventPayload.ItemAcquired("starbar_crunch", "snack"))
        assertEquals(listOf("equipped_snacks"), fired)

        manager.handleTrigger("item_acquired", EventPayload.ItemAcquired("armor_plating_mk_i", "mod"))
        assertEquals(listOf("equipped_snacks", "mod_slots_basics"), fired)
    }

    @Test
    fun skippedSystemTutorialEventDoesNotMarkEventCompleted() {
        val sessionStore = GameSessionStore()
        var tutorialsEnabled = false
        var playedCount = 0
        val event = GameEvent(
            id = "tut_toggle_event",
            repeatable = false,
            trigger = EventTrigger(type = "enter_room", roomId = "mine_landing"),
            actions = listOf(EventAction(type = "system_tutorial", sceneId = "dark_rooms_basics", context = "Dark"))
        )
        val manager = EventManager(
            events = listOf(event),
            sessionStore = sessionStore,
            eventHooks = EventHooks(
                onSystemTutorial = { _, _, _, done ->
                    done()
                    if (tutorialsEnabled) {
                        playedCount++
                        true
                    } else {
                        false
                    }
                }
            )
        )

        manager.handleTrigger("enter_room", EventPayload.EnterRoom("mine_landing"))
        assertEquals(0, playedCount)
        assertFalse(
            "Event should stay uncompleted while tutorials are disabled",
            "tut_toggle_event" in sessionStore.state.value.completedEvents
        )

        tutorialsEnabled = true
        manager.handleTrigger("enter_room", EventPayload.EnterRoom("mine_landing"))
        assertEquals(1, playedCount)
        assertTrue(
            "Event should complete once tutorial actually plays",
            "tut_toggle_event" in sessionStore.state.value.completedEvents
        )
    }
}
