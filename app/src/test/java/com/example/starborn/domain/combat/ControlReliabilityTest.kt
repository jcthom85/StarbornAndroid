package com.example.starborn.domain.combat

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.data.assets.WorldAssetDataSource
import com.example.starborn.domain.playtest.ControlHitTrial
import org.junit.Assert.*
import org.junit.Test

/** Phase 4k diagnostics. Check fixture validity and record disputed results without requiring those
 * results in future versions. Catalogue coverage is separate from campaign ownership. */
class ControlReliabilityTest {
    private val assets = WorldAssetDataSource(AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance))
    private val registry = StatusRegistry(assets.loadStatuses())
    private val crew = setOf("nova", "zeke", "gh0st", "orion", GuestCombatants.JED_ID)
    private val stats = StatBlock(5000, 30, 10, 20, 30, 5, 12, stability = 5000)
    private fun hard(id: String) = registry.definition(id)?.let {
        it.id == "silence" || !it.skipReason.isNullOrBlank()
    } == true

    private inner class Catalogue(val version: Int) {
        val skills = assets.loadSkills(version).associateBy { it.id }
        fun probe(id: String, sample: String, seed: Int = 17,
                  arm: ControlHitTrial = ControlHitTrial.MATCH_ROLLS,
                  inspect: ((CombatState) -> Unit)? = null): List<String> {
            val engine = arm.wrap(CombatEngine(statusRegistry = registry, random = kotlin.random.Random(seed)), registry)
            val processor = CombatActionProcessor(engine, registry, skills::get,
                prototypeMode = version == 1,
                explicitStatusSkillIds = if (version == 1) skills.values.filter { it.character in crew }
                    .map { it.id }.toSet() else emptySet(),
                random = object : CombatRandom {
                    override fun nextDouble(from: Double, until: Double) = until - 0.0001
                    override fun nextInt(from: Int, until: Int) = from
                })
            val skill = skills.getValue(id)
            val outgoing = skill.character in crew
            val actor = Combatant(skill.character, "Caster", if (outgoing) CombatSide.PLAYER else CombatSide.ENEMY, stats)
            val target = Combatant("a", "Target", if (outgoing) CombatSide.ENEMY else CombatSide.PLAYER,
                stats.copy(statusResistance = when (sample) { "resist" -> 100; "partial" -> 50; else -> 0 }),
                resistances = ResistanceProfile(shock = if (sample == "shock") 50 else 0),
                ccRecoveryGrace = outgoing)
            val targets = when (sample) {
                "mixed" -> listOf(target, target.copy(id = "b", stats = stats.copy(evasionBonus = 90.0)))
                "rollOrder" -> listOf(
                    target.copy(stats = stats.copy(evasionBonus = 90.0, statusResistance = 50)),
                    target.copy(id = "b", stats = stats.copy(statusResistance = 50)))
                else -> listOf(target)
            }
            val setup = if (outgoing) CombatSetup(listOf(actor), targets) else CombatSetup(targets, listOf(actor))
            var state = engine.beginEncounter(setup).withPips(actor.id, if (id == "source_art_tune_world") 3 else 2)
            when (sample) {
                "grace" -> state = state.copy(combatants = state.combatants +
                    ("a" to state.combatants.getValue("a").copy(ccGraceTurns = 2)))
                "blind" -> state = engine.applyStatus(state, actor.id, "blind", 1, sourceId = "a")
                "braced" -> state = engine.applyStatus(state, "a", "braced", 2, sourceId = "a")
            }
            if (sample == "refresh" || sample == "guard") {
                state = engine.applyStatus(state, "a", if (sample == "guard") "guard" else "silence", 1)
                state = engine.applyStatus(state, actor.id, "blind", 1, sourceId = "a")
            }
            val action = CombatAction.SkillUse(actor.id, id, targets.map { it.id })
            val result = processor.execute(state, action) { CombatReward() }
            inspect?.invoke(result)
            val log = result.log.drop(state.log.size)
            assertTrue("$version $id $sample", log.any { it is CombatLogEntry.ActionQueued && it.action == action })
            return targets.map { victim ->
                val damage = log.filterIsInstance<CombatLogEntry.Damage>().firstOrNull { it.targetId == victim.id }
                val applied = result.combatants.getValue(victim.id).statusEffects.map { it.id }.filter(::hard)
                val hit = when { damage == null -> "none"; damage.element == "miss" -> "miss"; else -> "hit" }
                val control = applied.joinToString("+").ifEmpty { "-" }
                if (sample != "partial" && sample != "rollOrder" && arm == ControlHitTrial.MATCH_ROLLS && inspect == null) {
                    val side = if (outgoing) "crew" else "enemy"
                    println("CONTROL|$version|$side|$id|$sample|${victim.id}|$hit|$control")
                }
                "$hit/$control"
            }
        }
    }

    @Test fun inspectHostileControlsOnBothSides() {
        for (version in 0..1) {
            val catalogue = Catalogue(version)
            val controls = catalogue.skills.values.filter { it.statusApplications.orEmpty().any(::hard) }
            assertTrue(controls.any { it.id == "source_art_stasis" })
            for (skill in controls) {
                for (sample in listOf("plain", "blind", "braced", "resist", "shock")) {
                    catalogue.probe(skill.id, sample)
                }
                if (skill.character in crew) catalogue.probe(skill.id, "grace")
            }
        }
    }

    @Test fun sameWaveHasOneHitAndOneEvade() {
        for (version in 0..1) {
            val outcomes = Catalogue(version).probe("nova_blast_wave", "mixed")
            assertEquals(listOf("hit", "miss"), outcomes.map { it.substringBefore('/') })
        }
    }

    @Test fun sampleSeparateResistanceRollsOnDurableTargets() {
        val current = Catalogue(1)
        for (id in listOf("source_art_stasis", "nova_blast_wave")) {
            val results = (1..64).map { current.probe(id, "partial", it).single() }
            assertTrue(results.all { it.startsWith("hit/") })
            println("PARTIAL|$id|${results.groupingBy { it }.eachCount()}")
        }
    }

    @Test fun hitRequirementChangesOnlyMissedControlAcrossBothCatalogues() {
        for (version in 0..1) {
            val catalogue = Catalogue(version)
            val controls = catalogue.skills.values.filter { it.statusApplications.orEmpty().any(::hard) }
            assertEquals(10, controls.count { it.character in crew })
            assertEquals(22, controls.count { it.character !in crew })
            for (skill in controls) {
                for (sample in listOf("plain", "blind", "braced", "resist", "shock", "grace")) {
                    lateinit var original: CombatState
                    val baseline = catalogue.probe(skill.id, sample, arm = ControlHitTrial.CONTROL) { original = it }
                    val miss = sample == "blind" && skill.basePower > 0
                    if (miss) assertTrue(baseline.single().startsWith("miss/") && baseline.single() != "miss/-")
                    for (arm in listOf(ControlHitTrial.REQUIRE_HIT, ControlHitTrial.MATCH_ROLLS)) {
                        val observed = catalogue.probe(skill.id, sample, arm = arm) { result ->
                            if (miss) {
                                val actor = skill.character
                                assertEquals(original.combatants[actor], result.combatants[actor])
                                val prior = original.combatants.getValue("a").statusEffects
                                // Arc Tether derives its Opening from landed damage OR applied Short.
                                // A missed Tether with no Short no longer satisfies either trigger.
                                val tether = skill.id == "nova_arc_tether"
                                if (tether) assertTrue(prior.any { it.id == "crew_opening" })
                                assertEquals("$arm $version ${skill.id}", prior.filterNot {
                                    hard(it.id) || (tether && it.id == "crew_opening")
                                }, result.combatants.getValue("a").statusEffects)
                            } else assertEquals("$arm $version ${skill.id} $sample", original, result)
                        }
                        if (miss) assertEquals("miss/-", observed.single())
                    }
                }
            }
        }
    }

    @Test fun hitRequirementSeparatesTargetsAndPreservesEarlierControlAndGuardBreak() {
        val catalogue = Catalogue(1)
        for (arm in listOf(ControlHitTrial.REQUIRE_HIT, ControlHitTrial.MATCH_ROLLS)) {
            assertEquals(listOf("hit/stun", "miss/-"), catalogue.probe("nova_blast_wave", "mixed", arm = arm))
            assertEquals(listOf("hit/silence", "miss/-"), catalogue.probe("source_tide", "mixed", arm = arm))
            catalogue.probe("source_tide", "refresh", arm = arm) { after ->
                val active = after.combatants.getValue("a").statusEffects.single { it.id == "silence" }
                assertEquals(1, active.remainingTurns)
                assertEquals(1, active.stacks)
                assertEquals("miss", after.log.filterIsInstance<CombatLogEntry.Damage>().single().element)
            }
            assertEquals("miss/-", catalogue.probe("nova_blast_wave", "guard", arm = arm) { after ->
                assertFalse(after.combatants.getValue("a").statusEffects.any { it.id == "guard" })
            }.single())
        }
    }

    @Test fun skippedResistanceRollCanChangeTheNextTargetsResult() {
        val catalogue = Catalogue(1)
        var changed = 0
        for (seed in 1..64) {
            fun probe(arm: ControlHitTrial) = catalogue.probe("source_tide", "rollOrder", seed, arm)
            val original = probe(ControlHitTrial.CONTROL)
            val skipped = probe(ControlHitTrial.REQUIRE_HIT)
            val aligned = probe(ControlHitTrial.MATCH_ROLLS)
            assertTrue(original.first().startsWith("miss/") && original.last().startsWith("hit/"))
            assertEquals("miss/-", skipped.first())
            assertEquals(listOf("miss/-", original.last()), aligned)
            if (skipped.last() != original.last()) changed++
        }
        assertTrue(changed in 1..63)
        println("TIDE|changed second target when skipping first roll|$changed/64")
    }

    @Test fun missedTetherPreservesAnExistingOpeningAndAuthoredProtection() {
        val engine = CombatEngine(statusRegistry = registry)
        val skills = Catalogue(1).skills
        val processor = CombatActionProcessor(engine, registry, skills::get, prototypeMode = true,
            explicitStatusSkillIds = setOf("nova_arc_tether"), random = object : CombatRandom {
                override fun nextDouble(from: Double, until: Double) = until - 0.0001
                override fun nextInt(from: Int, until: Int) = from
            })
        val opening = StatusEffect("crew_opening", 2, sourceId = "zeke")
        for ((id, warning, label) in listOf(
            Triple("a", "", ""),
            Triple("the_beast", "beast_hunt_claw", "Committed"),
            Triple("titan_walker_boss", "foundry_titan_salvo", "Insulated chassis")
        )) {
            val start = engine.beginEncounter(CombatSetup(
                listOf(Combatant("nova", "Nova", CombatSide.PLAYER, stats),
                    Combatant("zeke", "Zeke", CombatSide.PLAYER, stats)),
                listOf(Combatant(id, id, CombatSide.ENEMY, stats.copy(evasionBonus = 90.0)))
            )).withPips("nova", 2)
            val target = start.combatants.getValue(id).copy(statusEffects = listOf(opening))
            val prep = if (warning.isEmpty()) emptyMap() else
                mapOf(id to EnemyPreparation(id, id, warning, listOf("nova"), "Preparing"))
            val ready = start.copy(combatants = start.combatants + (id to target),
                authored = start.authored.copy(preparations = prep))
            val result = processor.execute(ready,
                CombatAction.SkillUse("nova", "nova_arc_tether", listOf(id))) { CombatReward() }
            assertEquals("miss", result.log.filterIsInstance<CombatLogEntry.Damage>().single().element)
            assertEquals(listOf(opening), result.combatants.getValue(id).statusEffects)
            assertEquals(prep, result.authored.preparations)
            if (label.isNotEmpty()) assertTrue(result.log.filterIsInstance<CombatLogEntry.PassiveTriggered>()
                .any { it.actorId == id && it.label == label })
        }
    }

    @Test fun hitRequirementDoesNotTreatZeroDamageOrAnOldMissAsAnEvade() {
        val engine = CombatEngine(statusRegistry = registry)
        val base = engine.beginEncounter(CombatSetup(
            listOf(Combatant("nova", "Nova", CombatSide.PLAYER, stats)),
            listOf(Combatant("a", "A", CombatSide.ENEMY, stats))))
        val cast = CombatAction.SkillUse("nova", "source_art_stasis", listOf("a"))
        val queued = engine.queueAction(base, cast)
        val miss = queued.copy(log = queued.log + CombatLogEntry.Damage(1, "nova", "a", 0, "miss"))
        val zero = queued.copy(log = queued.log + CombatLogEntry.Damage(1, "nova", "a", 0, "freeze", isImmune = true))
        fun frozen(state: CombatState, missed: Boolean = false) =
            engine.applyStatus(state, "a", "freeze", 1, sourceId = "nova", skillMissed = missed)
            .combatants.getValue("a").statusEffects.any { it.id == "freeze" }
        assertFalse(frozen(miss, missed = true))
        assertTrue(frozen(zero))
        assertTrue(frozen(engine.queueAction(miss, cast)))
    }
}
