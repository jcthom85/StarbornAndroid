package com.example.starborn.domain.combat

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.data.assets.WorldAssetDataSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Sprint1CombatBugFixesTest {
    private val assets by lazy {
        WorldAssetDataSource(AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance))
    }

    @Test
    fun affinityRules_activateNegativeSub25WeaknessesToMatchScan() {
        assertEquals(AffinityTier.WEAKNESS, ElementalAffinityRules.tierForValue(-100))
        assertEquals(AffinityTier.WEAKNESS, ElementalAffinityRules.tierForValue(-75))
        assertEquals(AffinityTier.VANTAGE, ElementalAffinityRules.tierForValue(-50))
        assertEquals(AffinityTier.VANTAGE, ElementalAffinityRules.tierForValue(-20))
        assertEquals(AffinityTier.VANTAGE, ElementalAffinityRules.tierForValue(-15))
        assertEquals(AffinityTier.VANTAGE, ElementalAffinityRules.tierForValue(-10))
        assertEquals(AffinityTier.NEUTRAL, ElementalAffinityRules.tierForValue(0))
        assertEquals(AffinityTier.NEUTRAL, ElementalAffinityRules.tierForValue(15))
        assertEquals(AffinityTier.RESIST, ElementalAffinityRules.tierForValue(25))
        assertEquals(AffinityTier.IMMUNE, ElementalAffinityRules.tierForValue(100))
    }

    @Test
    fun tuneWorldClimaxSkill_dealsAoeSourceDamageAndAppliesStun() {
        val registry = StatusRegistry(assets.loadStatuses())
        val engine = CombatEngine(statusRegistry = registry)
        val skills = assets.loadSkills().associateBy { it.id }
        val processor = CombatActionProcessor(
            engine = engine,
            statusRegistry = registry,
            skillLookup = skills::get,
            forcePhysicalHit = { _, _ -> true },
            random = SeededCombatRandom(7)
        )
        val nova = Combatant(
            id = "nova",
            name = "Nova",
            side = CombatSide.PLAYER,
            stats = StatBlock(maxHp = 400, strength = 22, vitality = 18, agility = 18, focus = 30, luck = 14, speed = 18),
            skills = listOf("source_art_tune_world")
        )
        val e1 = Combatant(
            id = "e1",
            name = "Wraith A",
            side = CombatSide.ENEMY,
            stats = StatBlock(maxHp = 1200, strength = 15, vitality = 10, agility = 10, focus = 10, luck = 5, speed = 12)
        )
        val e2 = Combatant(
            id = "e2",
            name = "Wraith B",
            side = CombatSide.ENEMY,
            stats = StatBlock(maxHp = 1200, strength = 15, vitality = 10, agility = 10, focus = 10, luck = 5, speed = 12)
        )
        val initial = engine.beginEncounter(CombatSetup(listOf(nova), listOf(e1, e2)))
        val after = processor.execute(
            initial.withPips("nova", 3),
            CombatAction.SkillUse("nova", "source_art_tune_world", listOf("e1", "e2"))
        ) { CombatReward() }

        assertTrue("Tune World must damage e1", after.combatants.getValue("e1").hp < 1200)
        assertTrue("Tune World must damage e2", after.combatants.getValue("e2").hp < 1200)
        assertTrue(after.combatants.getValue("e1").statusEffects.any { it.id == "stun" })
        assertTrue(after.combatants.getValue("e2").statusEffects.any { it.id == "stun" })
    }

    @Test
    fun bossCcRecoveryGrace_allowsFirstInterruptThenPreventsBackToBackPermastun() {
        val registry = StatusRegistry(assets.loadStatuses())
        val engine = CombatEngine(statusRegistry = registry)
        val skills = assets.loadSkills().associateBy { it.id }
        val processor = CombatActionProcessor(
            engine = engine,
            statusRegistry = registry,
            skillLookup = skills::get,
            forcePhysicalHit = { _, _ -> true },
            random = SeededCombatRandom(11)
        )
        val gh0st = Combatant(
            id = "gh0st",
            name = "Gh0st",
            side = CombatSide.PLAYER,
            stats = StatBlock(maxHp = 350, strength = 20, vitality = 14, agility = 24, focus = 24, luck = 16, speed = 22),
            skills = listOf("gh0st_system_crash")
        )
        val boss = Combatant(
            id = "boss",
            name = "Titan Core",
            side = CombatSide.ENEMY,
            stats = StatBlock(maxHp = 4000, strength = 25, vitality = 18, agility = 12, focus = 15, luck = 8, speed = 12),
            ccRecoveryGrace = true
        )

        // 1. First stun lands cleanly
        var state = engine.beginEncounter(CombatSetup(listOf(gh0st), listOf(boss)))
        state = engine.applyStatus(state, "boss", "stun", 1, sourceId = "gh0st")
        assertTrue(state.combatants.getValue("boss").statusEffects.any { it.id == "stun" })

        // 2. Boss skips its turn and enters 2-turn CC recovery grace
        state = processor.execute(state, CombatAction.Defend("boss")) { CombatReward() }
        assertFalse(state.combatants.getValue("boss").statusEffects.any { it.id == "stun" })
        assertEquals(2, state.combatants.getValue("boss").ccGraceTurns)

        // 3. Immediate follow-up stun or short is blocked by recovery grace
        val blockedStun = engine.applyStatus(state, "boss", "stun", 1, sourceId = "gh0st")
        assertFalse(blockedStun.combatants.getValue("boss").statusEffects.any { it.id == "stun" })
        val blockedShort = engine.applyStatus(state, "boss", "short", 1, sourceId = "gh0st")
        assertFalse(blockedShort.combatants.getValue("boss").statusEffects.any { it.id == "short" })

        // 4. After boss takes 2 real offensive turns, CC recovery grace expires and stun can land again
        state = processor.execute(state, CombatAction.BasicAttack("boss", "gh0st")) { CombatReward() }
        assertEquals(1, state.combatants.getValue("boss").ccGraceTurns)
        state = processor.execute(state, CombatAction.BasicAttack("boss", "gh0st")) { CombatReward() }
        assertEquals(0, state.combatants.getValue("boss").ccGraceTurns)

        val reapplied = engine.applyStatus(state, "boss", "stun", 1, sourceId = "gh0st")
        assertTrue(reapplied.combatants.getValue("boss").statusEffects.any { it.id == "stun" })
    }
}
