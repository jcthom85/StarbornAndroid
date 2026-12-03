package com.example.starborn.desktop

import com.example.starborn.domain.combat.CombatOutcome
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.feature.combat.viewmodel.CombatController
import kotlinx.coroutines.test.TestScope
import java.nio.file.Files
import com.example.starborn.feature.exploration.presentation.*
import org.junit.Assert.*
import org.junit.Test

class AstraFacilitiesTest {
    @Test fun simulationsRespectDiscoveryAndNeverUnlockWardenBeforeItsQuest() {
        val fresh = AstraCatalog.availableSimulations(GameSessionState())
        assertEquals(setOf("sentinel_mki", "faulted_loader"), fresh.flatMap { it.enemyIds }.toSet())
        assertFalse(AstraCatalog.availableSimulations(GameSessionState(completedQuests = setOf("w1_mq04")))
            .any { "the_iron_warden" in it.enemyIds })
        assertTrue(AstraCatalog.availableSimulations(GameSessionState(completedMilestones = setOf("ms_w1_warden_defeated")))
            .any { "the_iron_warden" in it.enemyIds })
        val complete = GameSessionState(completedQuests = setOf("w1_mq05", "w2_mq05", "w3_mq15", "w4_mq20", "w5_mq25", "w6_mq30"))
        assertEquals(AstraCatalog.simulations, AstraCatalog.availableSimulations(complete))
    }

    @Test fun quartersOfferOnlyPresentCrewAndTrackEachChapterSeparately() {
        val state = GameSessionState(partyMembers = listOf("nova", "zeke"))
        val first = astraFacility("quarters", state, { null }).entries.single()
        assertEquals("astra_private_2_zeke", first.action)
        assertEquals("Available", first.body)
        val read = state.copy(roomStates = mapOf("astra_quarters" to mapOf(requireNotNull(first.action) to true)))
        assertEquals("Heard", astraFacility("quarters", read, { null }).entries.single().body)
        val afterSpire = read.copy(completedQuests = setOf("w3_mq15"))
        val later = astraFacility("quarters", afterSpire, { null }).entries.single()
        assertEquals("astra_private_3_zeke", later.action)
        assertEquals("Available", later.body)
    }
    @Test fun simulationsNeverGrantTheCampaignEncounterRewards() {
        val directory = Files.createTempDirectory("starborn-simulation-rewards").toFile()
        val services = DesktopAppServices(directory, RecordingAudioDriver())
        try {
            fun winIn(room: String) = with(services) {
                sessionStore.restore(GameSessionState(roomId = room, playerId = "nova", partyMembers = listOf("nova")))
                val combat = CombatController(worldDataSource, combatEngine, statusRegistry, sessionStore,
                    inventoryService, itemRepository, levelingManager, progressionData, audioRouter,
                    themeRepository, environmentThemeManager, encounterCoordinator, listOf("faulted_loader"),
                    tutorialsEnabled = false, parentScope = TestScope())
                try {
                    combat.instaWinBattle()
                    (combat.combatState?.outcome as CombatOutcome.Victory).rewards
                } finally {
                    combat.close()
                }
            }
            val training = winIn("astra_simulation_deck")
            assertEquals(0, training.xp)
            assertEquals(0, training.ap)
            assertEquals(0, training.credits)
            assertTrue(training.drops.isEmpty())
            assertTrue(winIn("workshop_yard").xp > 0)
        } finally {
            services.close()
            directory.deleteRecursively()
        }
    }

}
