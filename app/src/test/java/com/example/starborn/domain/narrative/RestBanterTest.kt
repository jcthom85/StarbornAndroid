package com.example.starborn.domain.narrative

import com.example.starborn.datastore.GameSessionProto
import com.example.starborn.domain.event.EventHooks
import com.example.starborn.domain.event.EventManager
import com.example.starborn.domain.model.EventAction
import com.example.starborn.domain.session.GameSessionPersistence
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.domain.session.GameSessionStore
import com.example.starborn.domain.session.fingerprint
import java.nio.file.Files
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class RestBanterTest {
    private val crew = listOf("nova", "zeke", "orion", "gh0st")

    @Test fun locationCopyAndEveryEligibleCompanionGetATurnBeforeRepeating() {
        for (room in listOf("sector9_stream_falls", "spire_skypark_scale_02", "foundry_forge_control_alcove",
            "orbital_customs_lounge", "deep_anchor_chamber_scale_04", "source_campfire", "astra_common_room")) {
            val store = GameSessionStore().apply { restore(GameSessionState(playerId = "nova", partyMembers = crew)) }
            val eligible = RestBanter.eligible(store.state.value, room, "Local shelter.")
            val heard = List(eligible.size) { store.takeRestBanter(room, "Local shelter."); store.state.value.lastRestBanterId }
            assertEquals(room, eligible.map { it.id }.toSet(), heard.toSet())
            assertEquals("Companion banter gets the first turn; local copy closes the cycle", "place:$room", heard.last())
            assertNotEquals("First rest should surface crew banter when companions are present", "place:$room", heard.first())
            store.takeRestBanter(room, "Local shelter.")
            assertNotEquals("No back-to-back repeat at cycle boundary", heard.last(), store.state.value.lastRestBanterId)
        }
    }

    @Test fun recruitmentAndStoryGatesDoNotLeakAbsentSpeakersOrFutureRevelations() {
        val solo = GameSessionState(playerId = "nova", partyMembers = listOf("nova"))
        val source = RestBanter.eligible(solo, "source_campfire", "A quiet fire.")
        assertEquals(listOf("place:source_campfire"), source.map { it.id })
        val store = GameSessionStore().apply { restore(solo) }
        store.takeRestBanter("source_campfire", "A quiet fire.")
        store.addPartyMember("orion")
        assertTrue(store.takeRestBanter("source_campfire", "A quiet fire.").contains("Orion"))
        store.setPartyMembers(listOf("nova"))
        assertEquals("A quiet fire.", store.takeRestBanter("source_campfire", "A quiet fire."))

        val full = solo.copy(partyMembers = crew)
        fun ids(room: String, marks: Set<String>) = RestBanter.eligible(full.copy(completedMilestones = marks), room, null).map { it.id }
        assertFalse("w5:names" in ids("deep_anchor_chamber_scale_04", emptySet()))
        assertTrue("w5:names" in ids("deep_anchor_chamber_scale_04", setOf("ms_w5_thorne_found")))
        assertFalse("w5:carpet" in ids("orbital_customs_lounge", setOf("ms_w5_thorne_found")))
        assertFalse("w4:seat" in ids("foundry_forge_control_alcove", emptySet()))
        assertTrue("w4:seat" in ids("foundry_forge_control_alcove", setOf("ms_w4_mq17_complete")))
        assertFalse("w4:rail" in ids("foundry_forge_control_alcove", setOf("ms_w4_phantom_records_found")))
        assertFalse("w3:reflection" in ids("spire_safehouse", setOf("ms_w3_mq14_complete")))
        assertFalse("w2:boot_repair" in ids("sector9_stream_falls", emptySet()))
        assertTrue("w2:boot_repair" in ids("sector9_stream_falls", setOf("ms_w2_mq04_complete")))
    }

    @Test fun astraAndDeepRingDoNotFallBackToMineDialogueAndArcadesRequireTheirParticipants() {
        val base = GameSessionState(playerId = "nova", partyMembers = crew)
        assertTrue(RestBanter.eligible(base, "deep_anchor_chamber_scale_04", null).all { it.id.startsWith("w5:") })
        assertTrue(RestBanter.eligible(base, "astra_common_room", null).all { it.id.startsWith("astra:") })
        val missingGhost = base.copy(partyMembers = listOf("nova", "zeke"), completedMilestones = setOf("ms_all_arcade_cabinets_restored"))
        assertFalse(RestBanter.eligible(missingGhost, "astra_common_room", null).any { it.id == "astra:arcade_all" })
        assertTrue(RestBanter.eligible(missingGhost.copy(partyMembers = crew), "astra_common_room", null).any { it.id == "astra:arcade_all" })
    }

    @Test fun restEventLocationMessageDoesNotBypassTheRotationOrBecomeASecondPopup() {
        val store = GameSessionStore().apply { restore(GameSessionState(playerId = "nova", partyMembers = crew)) }
        val messages = mutableListOf<String>()
        var popups = 0
        val manager = EventManager(emptyList(), store, eventHooks = EventHooks(
            onRestParty = { messages += store.takeRestBanter("sector9_stream_falls", it) },
            onMessage = { popups++ }
        ))
        val actions = listOf(EventAction(type = "rest_party"), EventAction(type = "show_message", message = "Shelter behind the falls."))
        val total = RestBanter.eligible(store.state.value, "sector9_stream_falls", "Shelter behind the falls.").size
        repeat(total) { manager.performActions(actions) }
        assertNotEquals("Shelter behind the falls.", messages.first())
        assertEquals("Shelter behind the falls.", messages.last())
        assertEquals(total, messages.distinct().size)
        assertEquals(0, popups)
        assertTrue(store.state.value.completedMilestones.isEmpty())
        assertTrue(store.state.value.completedEvents.isEmpty())
    }

    @Test fun saveReloadContinuesTheCycleAndOldSavesStartWithAnEmptyHistory() = runBlocking {
        val directory = Files.createTempDirectory("rest-banter-test").toFile()
        try {
            val persistence = GameSessionPersistence(directory)
            // The old wire format has neither new field; defaults must remain safe.
            directory.resolve("game_session_slot1.pb").writeBytes(GameSessionProto.newBuilder()
                .setPlayerId("nova").addAllPartyMembers(crew).build().toByteArray())
            val old = requireNotNull(persistence.readSlot(1))
            assertTrue(old.heardRestBanter.isEmpty())
            assertEquals("", old.lastRestBanterId)
            val store = GameSessionStore().apply { restore(old) }
            val before = store.state.value.fingerprint()
            store.takeRestBanter("sector9_stream_falls", "Shelter.")
            assertNotEquals(before, store.state.value.fingerprint())
            persistence.writeSlot(2, store.state.value)
            val resumed = GameSessionStore().apply { restore(requireNotNull(persistence.readSlot(2))) }
            assertEquals(store.state.value, resumed.state.value)
            assertEquals(store.takeRestBanter("sector9_stream_falls", "Shelter."), resumed.takeRestBanter("sector9_stream_falls", "Shelter."))
            assertEquals(store.state.value.heardRestBanter, resumed.state.value.heardRestBanter)
        } finally { directory.deleteRecursively() }
    }

    @Test fun worldOneAuthoredRestAndNewlyUnlockedLinesRemainAvailable() {
        val state = GameSessionState(playerId = "nova", partyMembers = crew)
        val store = GameSessionStore().apply { restore(state) }
        repeat(3) { assertEquals("The shift alarm wakes Nova.", store.takeRestBanter("pit_nova_bunk", "The shift alarm wakes Nova.")) }
        val room = "deep_anchor_chamber_scale_04"
        repeat(RestBanter.eligible(store.state.value, room, null).size) { store.takeRestBanter(room, null) }
        store.restore(store.state.value.copy(completedMilestones = setOf("ms_w5_thorne_found")))
        store.takeRestBanter(room, null)
        assertEquals("w5:names", store.state.value.lastRestBanterId)
    }

    @Test fun zekeAndGhostSightlinePilotRequiresBothAboardRestoredCabinetAndLaterStoryWindow() {
        val base = GameSessionState(playerId = "nova", partyMembers = crew)
        // Missing cabinet or too early -> excluded
        assertFalse(RestBanter.eligible(base, "astra_common_room", null).any { it.id == "astra:zeke_ghost_sightline" })
        assertFalse(
            RestBanter.eligible(
                base.copy(completedMilestones = setOf("ms_arcade_cabinet_01_repaired")),
                "astra_common_room",
                null
            ).any { it.id == "astra:zeke_ghost_sightline" }
        )
        assertFalse(
            RestBanter.eligible(
                base.copy(completedMilestones = setOf("ms_w4_mq17_complete")),
                "astra_common_room",
                null
            ).any { it.id == "astra:zeke_ghost_sightline" }
        )
        // Absent companion -> excluded
        assertFalse(
            RestBanter.eligible(
                base.copy(
                    partyMembers = listOf("nova", "zeke"),
                    completedMilestones = setOf("ms_all_arcade_cabinets_restored", "ms_w4_mq17_complete")
                ),
                "astra_common_room",
                null
            ).any { it.id == "astra:zeke_ghost_sightline" }
        )
        // Both aboard + cabinet + later window -> eligible alongside "One game"
        val ready = base.copy(completedMilestones = setOf("ms_all_arcade_cabinets_restored", "ms_w4_mq17_complete"))
        val ids = RestBanter.eligible(ready, "astra_common_room", null).map { it.id }
        assertTrue("astra:arcade_all" in ids)
        assertTrue("astra:zeke_ghost_sightline" in ids)
    }

    @Test fun allSixCrewPairsAndLateCallbacksRespectCompanionsAndMilestones() {
        val base = GameSessionState(playerId = "nova", partyMembers = crew)
        // Astra & World pair setups
        assertTrue("astra:zeke_orion_chores" in RestBanter.eligible(base, "astra_common_room", null).map { it.id })
        assertTrue("astra:orion_ghost_silence" in RestBanter.eligible(base, "astra_common_room", null).map { it.id })
        assertTrue("w2:orion_not_fixing" in RestBanter.eligible(base, "sector9_stream_falls", null).map { it.id })
        assertTrue("w3:name_on_ticket" in RestBanter.eligible(base, "spire_safehouse", null).map { it.id })
        assertTrue("w3:repair_vs_replace" in RestBanter.eligible(base, "spire_safehouse", null).map { it.id })
        assertTrue("w4:orion_ghost_signal" in RestBanter.eligible(base, "foundry_forge_control_alcove", null).map { it.id })

        // Milestone-gated payoffs do not leak early
        assertFalse("astra:nova_waits_for_orion" in RestBanter.eligible(base, "astra_common_room", null).map { it.id })
        assertFalse("astra:zeke_asks_nova" in RestBanter.eligible(base, "astra_common_room", null).map { it.id })
        assertFalse("w5:ghost_trusts_repair" in RestBanter.eligible(base, "orbital_customs_lounge", null).map { it.id })
        assertFalse("w5:rylos_echo" in RestBanter.eligible(base, "orbital_customs_lounge", null).map { it.id })

        val late = base.copy(completedMilestones = setOf("ms_w4_mq17_complete", "ms_w4_mq20_complete", "ms_w4_rylos_confronted"))
        assertTrue("astra:nova_waits_for_orion" in RestBanter.eligible(late, "astra_common_room", null).map { it.id })
        assertTrue("astra:zeke_asks_nova" in RestBanter.eligible(late, "astra_common_room", null).map { it.id })
        assertTrue("w5:ghost_trusts_repair" in RestBanter.eligible(late, "orbital_customs_lounge", null).map { it.id })
        assertTrue("w5:rylos_echo" in RestBanter.eligible(late, "orbital_customs_lounge", null).map { it.id })
        assertTrue("w6:all_four_chairs" in RestBanter.eligible(late, "source_campfire", null).map { it.id })

        // Absent companion blocks pair line
        val noOrion = late.copy(partyMembers = listOf("nova", "zeke", "gh0st"))
        assertFalse("astra:orion_ghost_silence" in RestBanter.eligible(noOrion, "astra_common_room", null).map { it.id })
        assertFalse("w6:all_four_chairs" in RestBanter.eligible(noOrion, "source_campfire", null).map { it.id })
    }
}
