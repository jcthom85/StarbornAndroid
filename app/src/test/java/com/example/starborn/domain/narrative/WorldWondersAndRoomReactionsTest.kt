package com.example.starborn.domain.narrative

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.domain.model.GameEvent
import com.example.starborn.domain.model.Room
import com.example.starborn.domain.session.GameSessionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorldWondersAndRoomReactionsTest {

    private val reader = AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance)
    private val rooms = reader.readList<Room>("rooms.json").associateBy { it.id }
    private val events = reader.readList<GameEvent>("events.json").associateBy { it.id }

    @Test
    fun allFourWorldsTwoToFiveEnvironmentalWondersAreWiredAndRepeatable() {
        val specs = listOf(
            Triple("sector9_wilds_lookout", "w2_wonder_hunters_blind", "ms_w2_beast_tell_studied"),
            Triple("spire_signal_stairwell", "w3_wonder_mail_slots", "ms_w3_jed_mail_slip_found"),
            Triple("foundry_conditioning_observation", "w4_wonder_elara_ledger", "ms_w4_elara_ledger_seen"),
            Triple("orbital_surveillance_pit", "w5_wonder_jed_feed", "ms_w5_jed_feed_seen")
        )
        specs.forEach { (roomId, eventId, milestone) ->
            val room = rooms[roomId]
            assertNotNull("Expected room $roomId", room)
            assertTrue(
                "Room $roomId should expose an action triggering $eventId",
                room!!.actions.any { it["action_event"] == eventId }
            )
            val event = requireNotNull(events[eventId]) { "Expected event $eventId" }
            if (eventId == "w5_wonder_jed_feed") {
                val action = room.actions.single { it["action_event"] == eventId }
                assertEquals(true, action["inspect_after_completion"])
                assertEquals(milestone, action["inspection_completion_milestone"])
            } else {
                assertTrue("Event $eventId should be repeatable", event.repeatable)
            }
            assertTrue(
                "Event $eventId should set milestone $milestone",
                event.actions.any { it.type == "set_milestone" && it.milestone == milestone }
            )
            assertTrue(
                "Event $eventId should narrate its discovery",
                event.actions.any { it.type == "narrate" && !it.message.isNullOrBlank() }
            )
        }
    }

    @Test
    fun allRoomReactionsTargetRealRoomsAndHonorPartyMilestonesAndOneShotState() {
        RoomReactions.all().forEach { reaction ->
            assertTrue("Reaction ${reaction.id} targets missing room ${reaction.roomId}", reaction.roomId in rooms)
            assertTrue("Reaction ${reaction.id} line must not be blank", reaction.line.isNotBlank())
        }

        // Hunter's Blind Zeke reaction fires before Gh0st joins, not after
        val beforeGhost = GameSessionState(partyMembers = listOf("nova", "zeke"))
        val picked = RoomReactions.pickForEntry("sector9_wilds_lookout", beforeGhost)
        assertNotNull(picked)
        assertEquals("w2_hunters_blind_zeke", picked!!.id)

        val withGhost = beforeGhost.copy(partyMembers = listOf("nova", "zeke", "gh0st"))
        assertNull(RoomReactions.pickForEntry("sector9_wilds_lookout", withGhost))

        // One-shot roomState prevents repeat firing
        val alreadyShown = beforeGhost.copy(
            roomStates = mapOf("sector9_wilds_lookout" to mapOf(RoomReactions.stateKey(picked.id) to true))
        )
        assertNull(RoomReactions.pickForEntry("sector9_wilds_lookout", alreadyShown))

        // World 5 Executive Dock Rylos memory requires ms_w4_rylos_confronted
        val noRylos = GameSessionState(partyMembers = listOf("nova", "zeke", "orion", "gh0st"))
        assertNull(RoomReactions.pickForEntry("orbital_executive_dock", noRylos))
        val withRylos = noRylos.copy(completedMilestones = setOf("ms_w4_rylos_confronted"))
        val rylosLine = RoomReactions.pickForEntry("orbital_executive_dock", withRylos)
        assertNotNull(rylosLine)
        assertTrue(rylosLine!!.line.contains("Rylos"))
    }
}
