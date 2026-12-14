package com.example.starborn.feature.combat

import com.example.starborn.domain.combat.AuthoredEncounterState
import com.example.starborn.domain.combat.AffinityTier
import com.example.starborn.domain.combat.CombatSide
import com.example.starborn.domain.combat.CombatState
import com.example.starborn.domain.combat.Combatant
import com.example.starborn.domain.combat.CombatantState
import com.example.starborn.domain.combat.EnemyPreparation
import com.example.starborn.domain.combat.StatBlock
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.feature.combat.presentation.DEFEAT_TUTORIAL_MILESTONE
import com.example.starborn.feature.combat.presentation.combatDefeatPresentation
import com.example.starborn.feature.combat.presentation.resolveIncomingThreats
import com.example.starborn.feature.combat.presentation.knownAffinities
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CombatIntentPresentationTest {

    private fun actor(id: String, name: String, side: CombatSide, hp: Int = 100): Pair<String, CombatantState> {
        val c = Combatant(id, name, side, StatBlock(100, 10, 5, 5, 5, 5, 10, stability = 40))
        return id to CombatantState(c, hp = hp, stability = 40)
    }

    @Test
    fun formatsSingleAndMultipleActivePreparationsAndFiltersDefeatedSources() {
        val state = CombatState(
            combatants = mapOf(
                actor("gh0st", "Gh0st", CombatSide.PLAYER),
                actor("nova", "Nova", CombatSide.PLAYER),
                actor("titan_arm", "Cutting Arm", CombatSide.ENEMY),
                actor("titan_core", "Titan Core", CombatSide.ENEMY)
            ),
            turnOrder = emptyList(),
            activeTurnIndex = 0,
            authored = AuthoredEncounterState(
                preparations = linkedMapOf(
                    "titan_arm" to EnemyPreparation("titan_arm", "titan_arm", "cutting_strike", listOf("gh0st"), "Cutting Strike"),
                    "titan_core" to EnemyPreparation("titan_core", "titan_core", "beam", listOf("nova"), "Core Beam")
                )
            )
        )

        val threats = resolveIncomingThreats(state)
        assertEquals(listOf("titan_arm", "titan_core"), threats.map { it.sourceId })
        assertEquals(listOf("Cutting Arm → Gh0st", "Titan Core → Nova"), threats.map { it.targetLine })
        assertEquals(listOf("Cutting Strike", "Core Beam"), threats.map { it.actionLabel })

        // Defeating the preparing arm removes its warning immediately
        val armDefeated = state.copy(
            combatants = state.combatants + ("titan_arm" to state.combatants.getValue("titan_arm").copy(hp = 0))
        )
        val nextThreat = resolveIncomingThreats(armDefeated).single()
        assertEquals("titan_core", nextThreat.sourceId)
        assertEquals("Titan Core → Nova", nextThreat.targetLine)

        // No preparations -> null
        assertTrue(resolveIncomingThreats(state.copy(authored = AuthoredEncounterState())).isEmpty())
    }

    @Test
    fun duplicateSourceKeepsItsWarningNumberWhenTheOtherEnemyFalls() {
        val state = CombatState(
            combatants = linkedMapOf(
                actor("nova", "Nova", CombatSide.PLAYER),
                actor("hound#1", "Shard-hound", CombatSide.ENEMY, hp = 0),
                actor("hound#2", "Shard-hound", CombatSide.ENEMY)
            ),
            turnOrder = emptyList(),
            activeTurnIndex = 0,
            authored = AuthoredEncounterState(preparations = mapOf(
                "hound#2" to EnemyPreparation("hound#2", "hound#2", "pounce", listOf("nova"), "Pounce")
            ))
        )
        val threat = resolveIncomingThreats(state).single()
        assertEquals("Shard-hound #2 → Nova", threat.targetLine)
        assertEquals("hound#2", threat.sourceId)
    }

    @Test
    fun onlyDiscoveredElementsAreShownAndTheirCurrentTiersStayDistinct() {
        val tiers = mapOf("burn" to AffinityTier.WEAKNESS, "shock" to AffinityTier.VANTAGE, "acid" to AffinityTier.IMMUNE)
        val affinities = knownAffinities(setOf("burn", "shock", "lightning"), tiers::getValue)
        assertEquals(listOf("Burn Weakness", "Shock Vantage"), affinities.map { it.label })
    }

    @Test
    fun defeatOffersTheCheckpointOnlyWhenTheSilenceBattleCanActuallyRestoreIt() {
        val arrival = GameSessionState(roomId = "source_center")
        val enemies = listOf("ascended_god")
        val withoutCheckpoint = combatDefeatPresentation(arrival, enemies, demoMode = false)
        val withCheckpoint = combatDefeatPresentation(arrival.copy(battleCheckpoint = arrival), enemies, demoMode = false)
        assertEquals("Continue", withoutCheckpoint.continueLabel)
        assertEquals("Return to checkpoint", withCheckpoint.continueLabel)
        assertTrue(withCheckpoint.recovery.contains("Health and supplies"))
    }

    @Test
    fun firstDefeatTipIsReservedForTheFirstCampaignLossOutsideSimulation() {
        val state = GameSessionState(roomId = "pod_bay")
        val enemies = listOf("the_iron_warden")
        assertNotNull(combatDefeatPresentation(state, enemies, demoMode = false).tip)
        val reviewed = state.copy(completedMilestones = setOf(DEFEAT_TUTORIAL_MILESTONE))
        assertNull(combatDefeatPresentation(reviewed, enemies, demoMode = false).tip)
        assertNull(combatDefeatPresentation(state.copy(roomId = "astra_simulation_deck"), enemies, demoMode = false).tip)
        assertNull(combatDefeatPresentation(state, enemies, demoMode = true).tip)
    }
}
