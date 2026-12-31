package com.example.starborn.domain.playtest

import com.example.starborn.domain.combat.*
import org.junit.Assert.assertEquals
import org.junit.Test

class LinkProtectionPrototypeTest {
    private val trial = LinkProtectionPrototype()
    private val engine = trial.wrap(CombatEngine())
    private fun unit(id: String, side: CombatSide = CombatSide.PLAYER) =
        Combatant(id, id, side, StatBlock(100, 5, 5, 5, 5, 5, 5, stability = 200))
    private var state = engine.beginEncounter(CombatSetup(
        listOf(unit("nova"), unit("zeke"), unit("orion")), listOf(unit("foe", CombatSide.ENEMY))))

    private fun hit(target: String, damage: Int, source: String = "foe", reflected: Boolean = false) {
        state = engine.applyDamage(state, source, target, damage, null, isReflected = reflected)
    }

    @Test fun bothRecipientsCanSurviveTheSameAttackWithoutChangingBreakDamage() {
        trial.grant(state, "zeke", 0)
        hit("nova", 110)
        hit("zeke", 110)
        for (id in listOf("nova", "zeke")) {
            assertEquals(12, state.combatants.getValue(id).hp)
            assertEquals(90, state.combatants.getValue(id).stability)
        }
        hit("nova", 12)
        assertEquals(0, state.combatants.getValue("nova").hp)
        assertEquals(2, trial.results().size)
    }

    @Test fun overlappingGrantsDoNotStackAndCanReopenAfterUse() {
        trial.grant(state, "zeke", 0)
        trial.grant(state, "orion", 1)
        hit("nova", 20)
        hit("nova", 20)
        assertEquals(64, state.combatants.getValue("nova").hp)
        trial.grant(state, "orion", 2)
        hit("nova", 20)
        assertEquals(48, state.combatants.getValue("nova").hp)
        assertEquals(listOf(0, 2), trial.results().map { it["trigger"] })
    }

    @Test fun aPersonalTurnOrSkipExpiresOnlyThatRecipient() {
        trial.grant(state, "zeke", 0)
        state = engine.queueAction(state, CombatAction.Defend("nova"))
        hit("nova", 20)
        hit("zeke", 20)
        trial.grant(state, "orion", 1)
        state = state.copy(log = state.log + CombatLogEntry.TurnSkipped(1, "orion", "stun"))
        hit("orion", 20)
        hit("nova", 20)
        assertEquals(listOf("zeke", "nova"), trial.results().map { it["target"] })
    }

    @Test fun statusDamageMissReflectionAndUnlinkedHitsDoNotConsumeTheWindow() {
        trial.grant(state, "zeke", 0)
        hit("nova", 10, "status_meltdown")
        hit("nova", 0)
        hit("nova", 10, reflected = true)
        hit("orion", 10)
        hit("nova", 33)
        assertEquals(54, state.combatants.getValue("nova").hp)
        assertEquals(90, state.combatants.getValue("orion").hp)
        assertEquals(26, trial.results().single()["amount"])
    }
}
