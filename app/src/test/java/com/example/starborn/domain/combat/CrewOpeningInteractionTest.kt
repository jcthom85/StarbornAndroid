package com.example.starborn.domain.combat

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.data.assets.WorldAssetDataSource
import com.example.starborn.domain.leveling.CrewBuildPrototype as Crew
import com.example.starborn.domain.leveling.NovaBuildPrototype as Nova
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.feature.combat.presentation.WardenTiming
import com.example.starborn.feature.combat.presentation.inspectOpeningSummary
import com.example.starborn.feature.combat.presentation.resolveIncomingThreats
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

    private fun linkedStart(engine: CombatEngine, owner: String = "nova", unlocked: Boolean = true) =
        twoTargetEncounter(engine, emptySet(), if (unlocked) setOf(NovaWeaponUpgrades.LINK) else emptySet(),
            targetAStatuses = listOf(StatusEffect(Crew.OPENING_STATUS, 2, sourceId = owner)))

    private fun CombatState.updateUnit(id: String, change: (CombatantState) -> CombatantState) =
        copy(combatants = combatants + (id to change(combatants.getValue(id))))

    @Test fun linkRequiresALivingUnlockedNovaAndANonTerminalFollowUp() {
        val engine = newEngine()
        val processor = newProcessor(engine)
        val start = linkedStart(engine)
        val attack = CombatAction.BasicAttack("zeke", "target_a")
        for (state in listOf(linkedStart(engine, unlocked = false), linkedStart(engine, owner = "orion"),
            linkedStart(engine, owner = "zeke"), start.updateUnit("nova") { it.copy(hp = 0) },
            start.updateUnit("target_b") { it.copy(hp = 0) }.updateUnit("target_a") { it.copy(hp = 1) })) {
            val result = processor.execute(state, attack) { CombatReward() }
            assertTrue(result.combatants.values.none { it.linkProtected })
            assertTrue(result.log.filterIsInstance<CombatLogEntry.PassiveTriggered>().none { it.linkGranted })
        }
        val wounded = start.updateUnit("nova") { it.copy(hp = 100) }
        val after = processor.execute(wounded, attack) { CombatReward() }
        assertEquals(2, after.combatants.getValue("zeke").momentum)
        assertEquals(100, after.combatants.getValue("nova").hp)
        assertEquals(setOf("nova", "zeke"), after.combatants.filterValues { it.linkProtected }.keys)
        assertTrue(after.log.none { it is CombatLogEntry.Heal })
        val skill = processor.execute(start.withPips("zeke", 1),
            CombatAction.SkillUse("zeke", "zeke_shatter_blow", listOf("target_a"))) { CombatReward() }
        assertEquals("zeke", openingOn(skill, "target_a")?.sourceId)
        assertTrue(skill.combatants.getValue("nova").linkProtected)
        assertEquals(0, skill.combatants.getValue("zeke").momentum)
    }

    @Test fun spreadGrantsLinkOnceAndRefreshCannotStack() {
        val engine = newEngine()
        val start = linkedStart(engine).updateUnit("nova") { it.copy(linkProtected = true) }
            .updateUnit("target_b") { it.copy(statusEffects = listOf(StatusEffect(Crew.OPENING_STATUS, 2, sourceId = "nova"))) }
        val after = newProcessor(engine).execute(start.withPips("zeke", 2),
            CombatAction.SkillUse("zeke", "zeke_quake_slam", listOf("target_a", "target_b"))) { CombatReward() }
        val events = after.log.filterIsInstance<CombatLogEntry.PassiveTriggered>()
        assertEquals(2, events.count { it.openingFollowUpTargetId != null })
        assertEquals(1, events.count { it.linkGranted })
        assertEquals(0, after.combatants.getValue("zeke").momentum)
        val hit = engine.applyDamage(after, "target_a", "nova", 110, null)
        val twice = engine.applyDamage(hit, "target_a", "nova", 110, null)
        assertEquals(302, twice.combatants.getValue("nova").hp)
        assertTrue(twice.combatants.getValue("zeke").linkProtected)
    }

    @Test fun linkPreservesStabilityDamageAndIgnoresStatusMissAndReflection() {
        val engine = newEngine()
        var state = newProcessor(engine).execute(linkedStart(engine),
            CombatAction.BasicAttack("zeke", "target_a")) { CombatReward() }
        state = engine.applyDamage(state, "status_meltdown", "nova", 10, null)
        state = engine.applyDamage(state, "target_a", "nova", 0, "miss")
        state = engine.applyDamage(state, "target_a", "nova", 10, null, isReflected = true)
        for (id in listOf("nova", "zeke")) {
            val before = state.combatants.getValue(id)
            state = engine.applyDamage(state, "target_a", id, 33, null, guardDamagePrevented = 20)
            val hit = state.log.filterIsInstance<CombatLogEntry.Damage>().last()
            assertEquals(7, hit.linkDamagePrevented)
            assertEquals(20, hit.guardDamagePrevented)
            val after = state.combatants.getValue(id)
            assertEquals(before.hp - 26, after.hp)
            assertEquals(before.stability - 33, after.stability)
            assertTrue(!after.linkProtected)
        }
    }

    @Test fun linkEndsIndividuallyOnTurnSkipOrKnockout() {
        val engine = newEngine()
        val processor = newProcessor(engine)
        val state = processor.execute(linkedStart(engine), CombatAction.BasicAttack("zeke", "target_a")) { CombatReward() }
        val stunned = state.updateUnit("nova") { it.copy(statusEffects = listOf(StatusEffect("stun", 1))) }
        val skip = processor.execute(stunned, CombatAction.Defend("nova")) { CombatReward() }
        assertTrue(skip.log.any { it is CombatLogEntry.TurnSkipped })
        for (after in listOf(skip, processor.execute(state, CombatAction.Defend("nova")) { CombatReward() },
            engine.applyDamage(state, "status_meltdown", "nova", 600, null))) {
            assertTrue(!after.combatants.getValue("nova").linkProtected)
            assertTrue(after.combatants.getValue("zeke").linkProtected)
        }
    }

    @Test
    fun shatterBlowCreatesInnateOpeningWithMomentumPayoffAndTalentAddsBracedMastery() {
        // 1. Innate baseline (0 AP / emptySet talents): Shatter Blow creates 2-turn crew_opening
        val engineInnate = newEngine()
        val procInnate = newProcessor(engineInnate)
        val startInnate = twoTargetEncounter(engineInnate, zekeTalents = emptySet())
        val afterZekeInnate = procInnate.execute(startInnate, CombatAction.SkillUse("zeke", "zeke_shatter_blow", listOf("target_a"))) { CombatReward() }
        val mark = openingOn(afterZekeInnate, "target_a")
        assertNotNull("Innate Shatter Blow applying weak should create crew_opening without talent gate", mark)
        assertEquals("zeke", mark!!.sourceId)
        assertEquals(2, mark.remainingTurns)
        assertNull("Unrelated target must not receive opening", openingOn(afterZekeInnate, "target_b"))

        val novaMomentumBefore = afterZekeInnate.combatants.getValue("nova").momentum
        val afterNovaWith = procInnate.execute(afterZekeInnate, CombatAction.BasicAttack("nova", "target_a")) { CombatReward() }
        val dmgWith = lastDamage(afterNovaWith, "nova", "target_a")
        assertNull("Ally damaging hit must consume crew_opening", openingOn(afterNovaWith, "target_a"))
        assertTrue(
            "Consuming a Crew Opening in ordinary fights must grant +1 Momentum",
            afterNovaWith.combatants.getValue("nova").momentum > novaMomentumBefore
        )

        // Compare against unmarked target (same seed, opening stripped before Nova attacks)
        val engineUnmarked = newEngine()
        val procUnmarked = newProcessor(engineUnmarked)
        val startUnmarked = twoTargetEncounter(engineUnmarked, zekeTalents = emptySet())
        val afterZekeUnmarked = procUnmarked.execute(startUnmarked, CombatAction.SkillUse("zeke", "zeke_shatter_blow", listOf("target_a"))) { CombatReward() }
            .let { s ->
                val stripped = s.combatants.getValue("target_a").let { t ->
                    t.copy(statusEffects = t.statusEffects.filterNot { it.id == Crew.OPENING_STATUS })
                }
                s.copy(combatants = s.combatants + ("target_a" to stripped))
            }
        val afterNovaWithout = procUnmarked.execute(afterZekeUnmarked, CombatAction.BasicAttack("nova", "target_a")) { CombatReward() }
        val dmgWithout = lastDamage(afterNovaWithout, "nova", "target_a")
        assertTrue("Ally damage with crew_opening ($dmgWith) must exceed without ($dmgWithout)", dmgWith > dmgWithout)

        // 2. Purchasing Crew.OPENING upgrades Zeke with Braced poise & +15 Stability recovery on Opening creation
        val engineMastery = newEngine()
        val procMastery = newProcessor(engineMastery)
        val startMastery = twoTargetEncounter(engineMastery, zekeTalents = setOf(Crew.OPENING)).let { s ->
            s.copy(combatants = s.combatants + ("zeke" to s.combatants.getValue("zeke").copy(stability = 70)))
        }
        val afterMastery = procMastery.execute(startMastery, CombatAction.SkillUse("zeke", "zeke_shatter_blow", listOf("target_a"))) { CombatReward() }
        val zekeMastery = afterMastery.combatants.getValue("zeke")
        assertTrue("Crew.OPENING should grant Zeke Braced on creating an Opening", zekeMastery.statusEffects.any { it.id == "braced" })
        assertEquals(85, zekeMastery.stability)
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
    fun secondApplicationRefreshesDurationAndOpeningBonusStacksAboveSoloTalentCap() {
        val engine = newEngine()
        val proc = newProcessor(engine)
        // Nova already has Seam (+0.15) + Start (+0.15) = 0.30 -> solo talents capped at 0.25
        val start = twoTargetEncounter(
            engine,
            zekeTalents = setOf(Crew.OPENING),
            novaTalents = setOf(Nova.SEAM, Nova.START),
            targetAStatuses = listOf(StatusEffect("weak", 2))
        )
        assertEquals(
            "Solo HP talents without Crew Opening still respect the 1.25 cap",
            1.25,
            TalentEffects.hpMultiplier(start.combatants.getValue("nova"), start.combatants.getValue("target_a")),
            0.0001
        )
        val marked = proc.execute(start, CombatAction.SkillUse("zeke", "zeke_shatter_blow", listOf("target_a"))) { CombatReward() }
        val mult = TalentEffects.hpMultiplier(
            marked.combatants.getValue("nova"),
            marked.combatants.getValue("target_a")
        )
        assertEquals("Crew Opening +10% must stack above the 1.25 solo talent cap instead of being swallowed", 1.35, mult, 0.0001)

        // Even with Broken Punisher (+0.15 -> 0.35 solo+accessory cap) on a Broken target, Crew Opening adds +0.10 -> 1.45
        val brokenPunisherNova = marked.combatants.getValue("nova").let { n ->
            n.copy(combatant = n.combatant.copy(accessoryPassiveId = AccessoryPassives.BROKEN_PUNISHER))
        }
        val brokenTarget = marked.combatants.getValue("target_a").copy(breakTurns = 1)
        assertEquals(1.45, TalentEffects.hpMultiplier(brokenPunisherNova, brokenTarget), 0.0001)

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
        assertTrue(inspect.contains("+1 Momentum"))

        // Consuming emits plain-language confirmation (+1 Momentum) and clears cues
        val consumed = proc.execute(marked, CombatAction.BasicAttack("nova", "target_a")) { CombatReward() }
        assertTrue(
            consumed.log.filterIsInstance<CombatLogEntry.PassiveTriggered>()
                .any { it.openingFollowUpTargetId == "target_a" && it.detail == "Nova followed up on Zeke’s setup (+1 Momentum)." }
        )
        assertNull(com.example.starborn.feature.combat.presentation.openingCueForTarget(consumed, "nova", "target_a"))
        assertNull(com.example.starborn.feature.combat.presentation.inspectOpeningSummary(consumed, "target_a"))
    }

    @Test
    fun allFourHeroesCanCreateInnateCrewOpeningsWithoutTalentGate() {
        val engine = newEngine()
        val proc = newProcessor(engine)
        val nova = Combatant("nova", "Nova", CombatSide.PLAYER, StatBlock(500, 40, 10, 20, 40, 5, 14, stability = 100))
        val zeke = Combatant("zeke", "Zeke", CombatSide.PLAYER, StatBlock(500, 40, 10, 20, 10, 5, 13, stability = 100))
        val orion = Combatant("orion", "Orion", CombatSide.PLAYER, StatBlock(500, 35, 10, 35, 15, 5, 12, stability = 100))
        val gh0st = Combatant("gh0st", "Gh0st", CombatSide.PLAYER, StatBlock(500, 40, 10, 15, 45, 5, 11, stability = 100))
        val targetA = Combatant("target_a", "Construct A", CombatSide.ENEMY, StatBlock(2000, 10, 5, 5, 5, 1, 5, stability = 5000))
        val base = engine.beginEncounter(CombatSetup(listOf(nova, zeke, orion, gh0st), listOf(targetA)))

        // 1. Nova starter Arc Tether (Shock) and Cryo Vent (Brittle) both create innate Openings
        val afterArcTether = proc.execute(base.withPips("nova", 1), CombatAction.SkillUse("nova", "nova_arc_tether", listOf("target_a"))) { CombatReward() }
        assertEquals("nova", openingOn(afterArcTether, "target_a")?.sourceId)
        val afterNova = proc.execute(base.withPips("nova", 1), CombatAction.SkillUse("nova", "nova_cryo_vent", listOf("target_a"))) { CombatReward() }
        assertEquals("nova", openingOn(afterNova, "target_a")?.sourceId)
        assertEquals(1.15, TalentEffects.stabilityMultiplier(afterNova.combatants.getValue("zeke"), null, afterNova.combatants.getValue("target_a")), 0.0001)
        assertEquals(1.0, TalentEffects.stabilityMultiplier(afterNova.combatants.getValue("nova"), null, afterNova.combatants.getValue("target_a")), 0.0001)

        // 2. Zeke starter Shatter Blow creates an innate Opening
        val afterZeke = proc.execute(base, CombatAction.SkillUse("zeke", "zeke_shatter_blow", listOf("target_a"))) { CombatReward() }
        assertEquals("zeke", openingOn(afterZeke, "target_a")?.sourceId)

        // 3. Orion starter Prism Lance creates an innate Opening even without Safe Exposure
        val afterOrion = proc.execute(base, CombatAction.SkillUse("orion", "orion_prism_lance", listOf("target_a"))) { CombatReward() }
        assertEquals("orion", openingOn(afterOrion, "target_a")?.sourceId)
        assertEquals("Orion’s opening", com.example.starborn.feature.combat.presentation.openingCueForTarget(afterOrion, "gh0st", "target_a"))

        // 4. Gh0st starter Headshot creates an innate Opening against healthy (>=75% HP) targets
        val afterGh0st = proc.execute(base, CombatAction.SkillUse("gh0st", "gh0st_headshot", listOf("target_a"))) { CombatReward() }
        assertEquals("gh0st", openingOn(afterGh0st, "target_a")?.sourceId)
        assertEquals("Gh0st’s opening", com.example.starborn.feature.combat.presentation.openingCueForTarget(afterGh0st, "nova", "target_a"))
    }

    @Test
    fun eachHeroCanAnswerAnAllyAndLeaveTheirOwnOpening() {
        val moves = mapOf(
            "nova" to (Nova.VENT to "nova_cryo_vent"),
            "zeke" to (Crew.OPENING to "zeke_shatter_blow"),
            "orion" to (Crew.SAFE_EXPOSURE to "orion_prism_lance"),
            "gh0st" to (Crew.DISARM to Crew.DISARM_SKILL)
        )
        val stats = StatBlock(500, 40, 10, 20, 40, 5, 12, stability = 100)
        val party = moves.map { (id, move) ->
            Combatant(id, id, CombatSide.PLAYER, stats, talents = setOf(move.first))
        }
        val enemy = Combatant("target", "Target", CombatSide.ENEMY, stats.copy(maxHp = 5000))
        for ((actor, move) in moves) {
            val engine = newEngine()
            val processor = newProcessor(engine)
            val base = engine.beginEncounter(CombatSetup(party, listOf(enemy)))
            for (source in moves.keys - actor) {
                val mark = StatusEffect(Crew.OPENING_STATUS, 1, sourceId = source)
                val marked = base.copy(combatants = base.combatants + (enemy.id to
                    base.combatants.getValue(enemy.id).copy(statusEffects = listOf(mark))))
                val result = processor.execute(marked.withPips(actor, 1), CombatAction.SkillUse(actor, move.second, listOf(enemy.id))) { CombatReward() }
                val followUps = result.log.filterIsInstance<CombatLogEntry.PassiveTriggered>()
                    .filter { it.openingFollowUpTargetId == enemy.id }
                assertEquals("$source → $actor", listOf(actor), followUps.map { it.actorId })
                assertEquals("Skills consume marks without a pip", 0, result.combatants.getValue(actor).momentum)
                val nextMark = result.combatants.getValue(enemy.id).statusEffects.single { it.id == Crew.OPENING_STATUS }
                assertEquals(actor, nextMark.sourceId)
                assertEquals(2, nextMark.remainingTurns)
            }
        }
    }

    @Test
    fun openingMasteryAccessoriesAndSilenceFinalBossRewardCrewOpeningChains() {
        val engine = newEngine()
        val proc = newProcessor(engine)
        val zeke = Combatant(
            "zeke", "Zeke", CombatSide.PLAYER,
            StatBlock(500, 40, 10, 20, 10, 5, 13, stability = 100),
            talents = setOf(Crew.OPENING),
            accessoryPassiveId = AccessoryPassives.OPENING_TEMPO_RELAY,
            accessoryName = "Shadow Coil"
        )
        val nova = Combatant(
            "nova", "Nova", CombatSide.PLAYER,
            StatBlock(500, 40, 10, 20, 40, 5, 12, stability = 100),
            talents = setOf(Nova.VENT),
            accessoryPassiveId = AccessoryPassives.OPENING_MOMENTUM_SURGE,
            accessoryName = "Harmonic Resonator Codex"
        )
        val gh0st = Combatant(
            "gh0st", "Gh0st", CombatSide.PLAYER,
            StatBlock(500, 40, 10, 15, 45, 5, 11, stability = 100),
            accessoryPassiveId = AccessoryPassives.OPENING_CREW_HARMONY,
            accessoryName = "Neon Band"
        )
        val silence = Combatant(
            "ascended_god", "The Ascended: Silence", CombatSide.ENEMY,
            StatBlock(2440, 48, 20, 53, 18, 14, 18, stability = 540)
        )
        var state = engine.beginEncounter(CombatSetup(listOf(zeke, nova, gh0st), listOf(silence)))
        // Give Nova partial stability & Gh0st partial HP + cooldown to observe Opening accessory payoffs
        state = state.copy(
            combatants = state.combatants +
                ("nova" to state.combatants.getValue("nova").copy(stability = 60, momentum = 0)) +
                ("gh0st" to state.combatants.getValue("gh0st").copy(hp = 300, activeCooldowns = mapOf("gh0st_disarm" to 3)))
        )

        // Zeke creates an Opening -> Shadow Coil grants Shield (1t) and +4 Speed
        val afterZeke = proc.execute(state, CombatAction.SkillUse("zeke", "zeke_shatter_blow", listOf("ascended_god"))) { CombatReward() }
        val zekeAfter = afterZeke.combatants.getValue("zeke")
        assertTrue("Shadow Coil should grant Shield on creating Opening", zekeAfter.statusEffects.any { it.id == "shield" })
        assertTrue("Shadow Coil should grant +4 Speed buff", zekeAfter.buffs.any { it.effect.stat == "speed" && it.effect.value == 4 })

        // Cryo Vent receives only the Codex pip, plus Codex and Nova.VENT Stability even though it replaces Zeke's mark.
        val chained = proc.execute(afterZeke.withPips("nova", 1), CombatAction.SkillUse("nova", "nova_cryo_vent", listOf("ascended_god"))) { CombatReward() }
        assertEquals(1, chained.combatants.getValue("nova").momentum)
        assertEquals(85, chained.combatants.getValue("nova").stability)
        assertEquals("nova", openingOn(chained, "ascended_god")?.sourceId)
        val answered = proc.execute(chained, CombatAction.BasicAttack("gh0st", "ascended_god")) { CombatReward() }
        assertNull(openingOn(answered, "ascended_god"))
        assertEquals(listOf("nova", "gh0st"), answered.log.filterIsInstance<CombatLogEntry.PassiveTriggered>()
            .filter { it.openingFollowUpTargetId == "ascended_god" }.map { it.actorId })

        // Nova consumes Zeke's Opening against The Silence -> +1 Momentum (Silence boss) +1 Momentum (Codex) +15 Stability (Codex)
        val afterNova = proc.execute(afterZeke, CombatAction.BasicAttack("nova", "ascended_god")) { CombatReward() }
        val novaAfter = afterNova.combatants.getValue("nova")
        assertTrue("Nova should gain bonus momentum from Silence + Codex", novaAfter.momentum >= 2)
        assertTrue("Harmonic Resonator Codex should restore Stability", novaAfter.stability >= 75)
        assertTrue(
            "Silence encounter should emit thematic two-voices log",
            afterNova.log.filterIsInstance<CombatLogEntry.PassiveTriggered>().any { it.detail.contains("cut through the Silence") }
        )

        // Nova opens a fresh Crew Opening with Cryo Vent, then Gh0st (Neon Band) consumes it -> heals 8% HP and reduces active cooldown by 1
        val reopened = proc.execute(afterNova, CombatAction.SkillUse("nova", "nova_cryo_vent", listOf("ascended_god"))) { CombatReward() }
        assertNotNull("Nova Cryo Vent should create a fresh Crew Opening", openingOn(reopened, "ascended_god"))
        val afterGh0st = proc.execute(reopened, CombatAction.BasicAttack("gh0st", "ascended_god")) { CombatReward() }
        val gh0stAfter = afterGh0st.combatants.getValue("gh0st")
        assertTrue("Neon Band should heal Gh0st on Opening follow-up (hp=${gh0stAfter.hp})", gh0stAfter.hp > 300)
        assertTrue(
            "Neon Band should shave active cooldown (remaining=${gh0stAfter.activeCooldowns["gh0st_disarm"]})",
            (gh0stAfter.activeCooldowns["gh0st_disarm"] ?: 0) <= 1
        )
    }

    @Test
    fun guestPartnerJedCreatesCrewOpeningAndSteadyHandForNovaInFightOne() {
        val engine = newEngine()
        val jedSkills = GuestCombatants.skills.associateBy { it.id }
        val proc = CombatActionProcessor(
            prototypeMode = true,
            explicitStatusSkillIds = skills.keys + jedSkills.keys,
            random = newRandom(),
            forcePhysicalHit = { _, _ -> true },
            engine = engine,
            statusRegistry = registry,
            skillLookup = { id -> jedSkills[id] ?: skills[id] }
        )
        val jed = Combatant(
            GuestCombatants.JED_ID, "Jed", CombatSide.PLAYER,
            StatBlock(115, 10, 9, 7, 6, 6, 10, stability = 80)
        )
        val nova = Combatant(
            "nova", "Nova", CombatSide.PLAYER,
            StatBlock(120, 8, 6, 9, 6, 7, 11, stability = 80)
        )
        val loader = Combatant(
            "faulted_loader", "Faulted Loader", CombatSide.ENEMY,
            StatBlock(170, 9, 5, 4, 4, 4, 8, stability = 45)
        )
        var state = engine.beginEncounter(CombatSetup(listOf(nova, jed), listOf(loader)))
        state = state.copy(combatants = state.combatants + ("nova" to state.combatants.getValue("nova").copy(stability = 50, momentum = 0)))

        // Jed's Prybar Pin deals clean physical + stability pressure without stacking Discord or Crew Opening on Fight #1
        val afterPin = proc.execute(state, CombatAction.SkillUse(GuestCombatants.JED_ID, GuestCombatants.PRYBAR_PIN_SKILL, listOf("faulted_loader"))) { CombatReward() }
        assertNull(openingOn(afterPin, "faulted_loader"))
        assertTrue(afterPin.combatants.getValue("faulted_loader").statusEffects.none { it.id == "weak" })
        assertTrue(afterPin.combatants.getValue("faulted_loader").stability < loader.stats.stability)

        // Nova basic attack builds standard Momentum
        val afterNova = proc.execute(afterPin, CombatAction.BasicAttack("nova", "faulted_loader")) { CombatReward() }
        assertEquals(1, afterNova.combatants.getValue("nova").momentum)

        // Jed's Steady Hand shields Nova and restores +15 Stability
        val afterSteady = proc.execute(afterNova, CombatAction.SkillUse(GuestCombatants.JED_ID, GuestCombatants.STEADY_HAND_SKILL, listOf("nova"))) { CombatReward() }
        assertTrue(afterSteady.combatants.getValue("nova").statusEffects.any { it.id == "shield" })
        assertEquals(65, afterSteady.combatants.getValue("nova").stability)

        // Guest injection only activates in workshop_yard faulted_loader after Jed's bunk briefing when solo
        assertNotNull(GuestCombatants.guestForEncounter("workshop_yard", listOf("faulted_loader"), listOf("nova"), setOf("ms_w1_mq01_jed_talked")))
        assertNull(GuestCombatants.guestForEncounter("workshop_yard", listOf("faulted_loader"), listOf("nova"), emptySet()))
        assertNull(GuestCombatants.guestForEncounter("pit_nova_bunk", listOf("faulted_loader"), listOf("nova"), setOf("ms_w1_mq01_jed_talked")))
        assertNull(GuestCombatants.guestForEncounter("workshop_yard", listOf("faulted_loader"), listOf("nova", "zeke"), setOf("ms_w1_mq01_jed_talked")))
    }

    private val warden = "the_iron_warden"
    private val tether = CombatAction.SkillUse("nova", WardenLockOn.TETHER, listOf(warden))
    private val shatter = CombatAction.SkillUse("zeke", WardenLockOn.SHATTER, listOf(warden))

    private fun lockedWarden(): CombatState {
        val engine = newEngine()
        val players = twoTargetEncounter(engine, emptySet()).combatants.values
            .map { it.combatant }.filter { it.side == CombatSide.PLAYER }
        val boss = Combatant(warden, "The Iron Warden", CombatSide.ENEMY,
            StatBlock(5000, 10, 5, 5, 5, 1, 5, stability = 5000), ResistanceProfile(shock = -100))
        val state = engine.beginEncounter(CombatSetup(players, listOf(boss))).withPips("nova", 1)
        val lock = EnemyPreparation(warden, warden, "triple_burst", listOf("nova"), "Burst", shieldLock = true)
        return state.copy(
            combatants = state.combatants + (warden to state.combatants.getValue(warden)
                .copy(statusEffects = listOf(StatusEffect("shield", 3)))),
            authored = state.authored.copy(preparations = mapOf(warden to lock))
        )
    }

    private fun CombatState.act(action: CombatAction): CombatState {
        val next = newProcessor(newEngine()).execute(this, action) { CombatReward() }
        return AuthoredEncounterRules.reconcile(next, emptyMap(), registry, this)
    }

    private fun CombatState.withBoss(update: (CombatantState) -> CombatantState): CombatState =
        copy(combatants = combatants + (warden to update(combatants.getValue(warden))))

    @Test fun wardenWarningAndInspectionOnlyOfferTimelyResponses() {
        val start = lockedWarden()
        val ready = WardenTiming(novaReady = true, zekeReady = true, canBuild = false,
            timeForBoth = true, timeForStop = true, timeForSetup = true)
        fun hint(timing: WardenTiming, bank: Int = 1): String {
            val state = start.withPips("nova", bank)
            val threat = resolveIncomingThreats(state, canOfferCounter = { actor, _ ->
                actor != "nova" || bank > 0
            }, warden = timing).single()
            val line = requireNotNull(threat.shieldHint)
            assertEquals(line, threat.counterHint)
            assertEquals("The shield grounds Shock. $line.", inspectOpeningSummary(state, warden, line))
            return line
        }
        assertTrue("Tether first" in hint(ready))
        assertTrue("Tether first" !in hint(ready.copy(novaReady = false)))
        assertEquals("Shatter Blow → Arc Tether stops it", hint(ready.copy(timeForBoth = false)))
        assertEquals("Nova Attack → Shatter Blow → Arc Tether", hint(ready.copy(canBuild = true), 0))
        assertEquals("Guard or break Stability", hint(ready.copy(timeForStop = false, timeForBoth = false)))
        assertEquals("Guard or break Stability", hint(ready, 0))
    }

    @Test fun ventSpendsBothMarksAndInterruptsOnlyTheCurrentLock() {
        val start = lockedWarden()
        val unavailable = resolveIncomingThreats(start, canOfferCounter = { actor, _ -> actor != "zeke" })
        assertEquals("Guard or break Stability", unavailable.single().shieldHint)
        val broken = start.copy(combatants = start.combatants + ("nova" to start.combatants.getValue("nova").copy(breakTurns = 1)))
        assertEquals("Guard or break Stability", resolveIncomingThreats(broken).single().shieldHint)
        val seam = start.act(shatter)
        assertEquals("zeke", openingOn(seam, warden)?.sourceId)
        assertTrue(WardenLockOn.zekeHoldingSeam(seam, warden))
        val holdEntry = seam.log.filterIsInstance<CombatLogEntry.PassiveTriggered>()
            .single { it.label == WardenLockOn.HOLD }
        assertEquals("“Nova! I’ve got it!”", holdEntry.detail)
        assertEquals(TurnGaugeGain("nova", 1f), holdEntry.turnGaugeGain)
        assertTrue(resolveIncomingThreats(seam).single().shieldHint!!.contains("“Nova! I’ve got it!”"))
        assertTrue(resolveIncomingThreats(seam).single().shieldHint!!.contains("Arc Tether"))
        assertEquals(
            "Zeke holds the seam · Discharges vents & stops burst",
            com.example.starborn.feature.combat.presentation.skillTacticalHint(seam, "nova", WardenLockOn.TETHER, warden)
        )
        val vented = seam.act(tether)
        assertNull(openingOn(vented, warden))
        assertTrue(vented.authored.preparations.isEmpty())
        assertTrue(warden in vented.authored.recovery)
        assertTrue(WardenLockOn.ventsDischarging(vented, warden))
        assertTrue(vented.combatants.getValue(warden).statusEffects.any { it.id == "shield" })
        assertTrue(vented.combatants.getValue(warden).statusEffects.any { it.id == "exposed" })
        assertEquals(1, vented.log.filterIsInstance<CombatLogEntry.TurnSkipped>().count { it.actorId == warden })
        val blocked = seam.withBoss { it.copy(statusEffects = it.statusEffects + StatusEffect("invulnerable", 2)) }
            .act(tether)
        assertTrue(warden in blocked.authored.preparations)
        assertNull(blocked.authored.wedgedShield)
    }

    @Test fun wedgeKeepsBurstAndBypassesTheShieldForOneDamagingAction() {
        val relay = lockedWarden().act(tether)
        assertEquals("nova", openingOn(relay, warden)?.sourceId)
        assertTrue(relay.combatants.getValue(warden).statusEffects.none { it.id == "short" })
        assertTrue(resolveIncomingThreats(relay).single().shieldHint!!.contains("Shatter Blow"))
        val wedged = relay.act(shatter)
        assertTrue(warden in wedged.authored.preparations)
        assertEquals(warden, wedged.authored.wedgedShield)
        assertEquals("zeke", openingOn(wedged, warden)?.sourceId)
        assertTrue(wedged.combatants.getValue(warden).statusEffects.any { it.id == "weak" })
        assertEquals(warden, wedged.act(CombatAction.Defend("nova")).authored.wedgedShield)
        val attack = CombatAction.BasicAttack("nova", warden)
        val blocked = wedged.withBoss { it.copy(statusEffects = it.statusEffects + StatusEffect("invulnerable", 2)) }
        assertEquals(warden, blocked.act(attack).authored.wedgedShield)
        val normal = wedged.copy(authored = wedged.authored.copy(wedgedShield = null)).act(attack)
        val hit = wedged.act(attack)
        assertTrue(lastDamage(hit, "nova", warden) > lastDamage(normal, "nova", warden))
        assertNull(hit.authored.wedgedShield)
        assertNull(openingOn(hit, warden))
        assertTrue(hit.combatants.getValue(warden).statusEffects.any { it.id == "shield" })
        val stripped = wedged.withBoss { it.copy(statusEffects = emptyList()) }
        assertNull(AuthoredEncounterRules.reconcile(stripped, emptyMap(), registry).authored.wedgedShield)
    }

    @Test fun guardBreakAndOrdinaryTetherRemainAvailable() {
        val start = lockedWarden()
        val guarded = start.act(CombatAction.Defend("nova"))
        assertTrue(warden in guarded.authored.preparations)
        assertNull(guarded.authored.wedgedShield)
        val broken = start.withBoss { it.copy(stability = 1) }.act(CombatAction.BasicAttack("nova", warden))
        assertTrue(warden in broken.authored.recovery)
        val unshielded = start.withBoss { it.copy(statusEffects = emptyList()) }
        val solo = start.copy(combatants = start.combatants - "zeke")
        val overclock = start.copy(authored = start.authored.copy(phases = mapOf(warden to "Overclock")))
        listOf(unshielded, solo, overclock).forEach { state ->
            assertNull(resolveIncomingThreats(state).single().shieldHint)
            val shocked = state.act(tether)
            assertTrue(shocked.combatants.getValue(warden).statusEffects.any { it.id == "short" })
            assertTrue(warden in shocked.authored.recovery)
        }
        val down = start.copy(combatants = start.combatants + ("nova" to start.combatants.getValue("nova").copy(hp = 0)))
        assertTrue(resolveIncomingThreats(down).isEmpty())
        assertTrue(AuthoredEncounterRules.reconcile(down, emptyMap(), registry).authored.preparations.isEmpty())
    }
}
