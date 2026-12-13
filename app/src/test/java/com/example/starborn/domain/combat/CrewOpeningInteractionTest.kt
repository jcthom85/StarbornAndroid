package com.example.starborn.domain.combat

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.data.assets.WorldAssetDataSource
import com.example.starborn.domain.leveling.CrewBuildPrototype as Crew
import com.example.starborn.domain.leveling.NovaBuildPrototype as Nova
import com.example.starborn.domain.session.GameSessionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * R01: Deterministic proof of Zeke's zeke_opening_v2 -> crew_opening -> ally payoff interaction
 * and all edge cases before surfacing it in combat UI (R02).
 */
class CrewOpeningInteractionTest {
    private val assets = WorldAssetDataSource(AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance))
    private val registry = StatusRegistry(assets.loadStatuses())
    private val session = GameSessionState(progressionPrototypeVersion = 1, partyMembers = listOf("nova", "zeke"))
    private val skills = assets.loadSkills(1).map { Crew.tune(it, session) }.associateBy { it.id }

    private fun newRandom() = object : CombatRandom {
        override fun nextDouble(from: Double, until: Double) = 7.5.coerceIn(from, until - 0.0001)
        override fun nextInt(from: Int, until: Int) = from
    }

    private fun newEngine() = CombatEngine(statusRegistry = registry, random = kotlin.random.Random(17))

    private fun newProcessor(engine: CombatEngine) = CombatActionProcessor(
        engine = engine,
        statusRegistry = registry,
        skillLookup = skills::get,
        forcePhysicalHit = { _, _ -> true },
        random = newRandom(),
        explicitStatusSkillIds = skills.values.filter { it.character != "enemy" }.map { it.id }.toSet(),
        prototypeMode = true
    )

    private fun twoTargetEncounter(
        engine: CombatEngine,
        zekeTalents: Set<String>,
        novaTalents: Set<String> = emptySet(),
        targetAHp: Int = 1000,
        targetAStatuses: List<StatusEffect> = emptyList()
    ): CombatState {
        val zeke = Combatant("zeke", "Zeke", CombatSide.PLAYER, StatBlock(500, 40, 10, 20, 10, 5, 12, stability = 100), talents = zekeTalents)
        val nova = Combatant("nova", "Nova", CombatSide.PLAYER, StatBlock(500, 40, 10, 20, 40, 5, 11, stability = 100), talents = novaTalents)
        val targetA = Combatant("target_a", "Borer A", CombatSide.ENEMY, StatBlock(targetAHp, 10, 5, 5, 5, 1, 5, stability = 5000))
        val targetB = Combatant("target_b", "Borer B", CombatSide.ENEMY, StatBlock(1000, 10, 5, 5, 5, 1, 5, stability = 5000))
        val state = engine.beginEncounter(CombatSetup(listOf(zeke, nova), listOf(targetA, targetB)))
        return if (targetAStatuses.isEmpty()) state else state.copy(
            combatants = state.combatants + ("target_a" to state.combatants.getValue("target_a").copy(statusEffects = targetAStatuses))
        )
    }

    private fun openingOn(state: CombatState, targetId: String): StatusEffect? =
        state.combatants.getValue(targetId).statusEffects.firstOrNull { it.id == Crew.OPENING_STATUS }

    private fun lastDamage(state: CombatState, actorId: String, targetId: String): Int =
        state.log.filterIsInstance<CombatLogEntry.Damage>().last { it.sourceId == actorId && it.targetId == targetId }.amount

    @Test
    fun shatterBlowWithTalentCreatesTwoTurnOpeningForAllyAndIncreasesDamageOverNoTalent() {
        // With zeke_opening_v2
        val engineWith = newEngine()
        val procWith = newProcessor(engineWith)
        val startWith = twoTargetEncounter(engineWith, zekeTalents = setOf(Crew.OPENING))
        val afterZekeWith = procWith.execute(startWith, CombatAction.SkillUse("zeke", "zeke_shatter_blow", listOf("target_a"))) { CombatReward() }
        val mark = openingOn(afterZekeWith, "target_a")
        assertNotNull("Shatter Blow applying weak should create crew_opening", mark)
        assertEquals("zeke", mark!!.sourceId)
        assertEquals(2, mark.remainingTurns)
        assertNull("Unrelated target must not receive opening", openingOn(afterZekeWith, "target_b"))

        val afterNovaWith = procWith.execute(afterZekeWith, CombatAction.BasicAttack("nova", "target_a")) { CombatReward() }
        val dmgWith = lastDamage(afterNovaWith, "nova", "target_a")
        assertNull("Ally damaging hit must consume crew_opening", openingOn(afterNovaWith, "target_a"))

        // Without zeke_opening_v2 (same seed)
        val engineWithout = newEngine()
        val procWithout = newProcessor(engineWithout)
        val startWithout = twoTargetEncounter(engineWithout, zekeTalents = emptySet())
        val afterZekeWithout = procWithout.execute(startWithout, CombatAction.SkillUse("zeke", "zeke_shatter_blow", listOf("target_a"))) { CombatReward() }
        assertNull(openingOn(afterZekeWithout, "target_a"))
        val afterNovaWithout = procWithout.execute(afterZekeWithout, CombatAction.BasicAttack("nova", "target_a")) { CombatReward() }
        val dmgWithout = lastDamage(afterNovaWithout, "nova", "target_a")

        assertTrue("Ally damage with crew_opening ($dmgWith) must exceed without ($dmgWithout)", dmgWith > dmgWithout)
    }

    @Test
    fun selfHitUnrelatedTargetDefendAndZeroDamageDoNotConsumeOpening() {
        val engine = newEngine()
        val proc = newProcessor(engine)
        val start = twoTargetEncounter(engine, zekeTalents = setOf(Crew.OPENING))
        val marked = proc.execute(start, CombatAction.SkillUse("zeke", "zeke_shatter_blow", listOf("target_a"))) { CombatReward() }
        assertNotNull(openingOn(marked, "target_a"))

        // 1. Self-hit by Zeke does not consume or gain bonus
        val afterSelf = proc.execute(marked, CombatAction.BasicAttack("zeke", "target_a")) { CombatReward() }
        assertNotNull("Zeke's own hit must not consume his opening", openingOn(afterSelf, "target_a"))

        // 2. Ally hitting unrelated target_b does not consume target_a's opening
        val afterUnrelated = proc.execute(afterSelf, CombatAction.BasicAttack("nova", "target_b")) { CombatReward() }
        assertNotNull("Hitting target_b must not consume target_a's opening", openingOn(afterUnrelated, "target_a"))

        // 3. Ally defending does not consume opening
        val afterDefend = proc.execute(afterUnrelated, CombatAction.Defend("nova")) { CombatReward() }
        assertNotNull("Defending must not consume opening", openingOn(afterDefend, "target_a"))

        // 4. Blocked / zero damage (invulnerable target) does not consume opening
        val invulnState = afterDefend.copy(
            combatants = afterDefend.combatants + (
                "target_a" to afterDefend.combatants.getValue("target_a").copy(
                    statusEffects = afterDefend.combatants.getValue("target_a").statusEffects + StatusEffect("invulnerable", 2)
                )
            )
        )
        val afterZeroDmg = proc.execute(invulnState, CombatAction.BasicAttack("nova", "target_a")) { CombatReward() }
        assertNotNull("Zero-damage blocked hit must not consume opening", openingOn(afterZeroDmg, "target_a"))
    }

    @Test
    fun secondApplicationRefreshesDurationAndTalentCapIsRespected() {
        val engine = newEngine()
        val proc = newProcessor(engine)
        // Nova already has Seam (+0.15) + Start (+0.15) = 0.30 -> capped at 0.25
        val start = twoTargetEncounter(
            engine,
            zekeTalents = setOf(Crew.OPENING),
            novaTalents = setOf(Nova.SEAM, Nova.START)
        )
        val marked = proc.execute(start, CombatAction.SkillUse("zeke", "zeke_shatter_blow", listOf("target_a"))) { CombatReward() }
        val mult = TalentEffects.hpMultiplier(
            marked.combatants.getValue("nova"),
            marked.combatants.getValue("target_a")
        )
        assertEquals("Talent multiplier must respect the 1.25 talent cap", 1.25, mult, 0.0001)

        // Second application refreshes duration to 2 without duplicating the status entry
        val reapplied = proc.execute(marked, CombatAction.SkillUse("zeke", "zeke_shatter_blow", listOf("target_a"))) { CombatReward() }
        val marks = reapplied.combatants.getValue("target_a").statusEffects.filter { it.id == Crew.OPENING_STATUS }
        assertEquals(1, marks.size)
        assertEquals(2, marks.single().remainingTurns)
    }

    @Test
    fun openingPresentationSurfacesLogInspectAndAllyOnlyTargetCue() {
        val engine = newEngine()
        val proc = newProcessor(engine)
        val start = twoTargetEncounter(engine, zekeTalents = setOf(Crew.OPENING))
        val marked = proc.execute(start, CombatAction.SkillUse("zeke", "zeke_shatter_blow", listOf("target_a"))) { CombatReward() }

        // Creation log entry present
        assertTrue(
            marked.log.filterIsInstance<CombatLogEntry.PassiveTriggered>()
                .any { it.label == "Opening" && it.detail.contains("Zeke made an opening") }
        )

        // Target cue visible only for eligible ally (Nova) on marked target (target_a)
        assertEquals(
            "Zeke’s opening",
            com.example.starborn.feature.combat.presentation.openingCueForTarget(marked, "nova", "target_a")
        )
        assertNull(
            "Creator (Zeke) must not see an ally-only opening cue",
            com.example.starborn.feature.combat.presentation.openingCueForTarget(marked, "zeke", "target_a")
        )
        assertNull(
            "Unmarked target_b must not show opening cue",
            com.example.starborn.feature.combat.presentation.openingCueForTarget(marked, "nova", "target_b")
        )

        // Inspect summary explains the opening without color or sound
        val inspect = com.example.starborn.feature.combat.presentation.inspectOpeningSummary(marked, "target_a")
        assertNotNull(inspect)
        assertTrue(inspect!!.contains("Zeke made an opening"))
        assertTrue(inspect.contains("Nova can follow up"))

        // Consuming emits plain-language confirmation and clears cues
        val consumed = proc.execute(marked, CombatAction.BasicAttack("nova", "target_a")) { CombatReward() }
        assertTrue(
            consumed.log.filterIsInstance<CombatLogEntry.PassiveTriggered>()
                .any { it.openingFollowUpTargetId == "target_a" && it.detail == "Nova used Zeke’s opening." }
        )
        assertNull(com.example.starborn.feature.combat.presentation.openingCueForTarget(consumed, "nova", "target_a"))
        assertNull(com.example.starborn.feature.combat.presentation.inspectOpeningSummary(consumed, "target_a"))
    }
}
