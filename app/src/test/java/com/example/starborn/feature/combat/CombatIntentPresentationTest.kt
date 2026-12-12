package com.example.starborn.feature.combat

import com.example.starborn.domain.combat.AuthoredEncounterState
import com.example.starborn.domain.combat.CombatSide
import com.example.starborn.domain.combat.CombatState
import com.example.starborn.domain.combat.Combatant
import com.example.starborn.domain.combat.CombatantState
import com.example.starborn.domain.combat.EnemyPreparation
import com.example.starborn.domain.combat.StatBlock
import com.example.starborn.feature.combat.presentation.resolveIncomingThreat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

        val threat = resolveIncomingThreat(state)!!
        assertEquals("titan_arm", threat.sourceId)
        assertEquals(1, threat.extraThreatCount)
        assertEquals("Cutting Arm → Gh0st (+1)", threat.compactLine())

        assertEquals("Cutting Arm · Cutting Strike (+1)", threat.copy(targetSummary = null).compactLine())
        val cannon = threat.copy(sourceName = "Anchor Cannon", actionLabel = "Anchor cannon locking on", extraThreatCount = 0)
        assertEquals("Anchor Cannon → Gh0st", cannon.compactLine())

        // Defeating the preparing arm removes its warning immediately
        val armDefeated = state.copy(
            combatants = state.combatants + ("titan_arm" to state.combatants.getValue("titan_arm").copy(hp = 0))
        )
        val nextThreat = resolveIncomingThreat(armDefeated)!!
        assertEquals("titan_core", nextThreat.sourceId)
        assertEquals(0, nextThreat.extraThreatCount)
        assertEquals("Titan Core → Nova", nextThreat.compactLine())

        // No preparations -> null
        assertNull(resolveIncomingThreat(state.copy(authored = AuthoredEncounterState())))
    }
}
