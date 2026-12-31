package com.example.starborn.domain.combat

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.data.assets.WorldAssetDataSource
import org.junit.Assert.*
import org.junit.Test

/** Real skills and statuses. Durable targets isolate control from killing or breaking the target. */
class StasisInteractionTest {
    private val assets = WorldAssetDataSource(AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance))
    private val skills = assets.loadSkills(1).associateBy { it.id }
    private val registry = StatusRegistry(assets.loadStatuses())
    private val engine = CombatEngine(statusRegistry = registry, random = kotlin.random.Random(17))
    private val processor = CombatActionProcessor(engine, registry, skills::get,
        explicitStatusSkillIds = skills.keys, prototypeMode = true, random = object : CombatRandom {
            override fun nextDouble(from: Double, until: Double) = until - 0.0001
            override fun nextInt(from: Int, until: Int) = from
        })
    private val stats = StatBlock(5000, 30, 10, 20, 30, 5, 12, stability = 5000)
    private val cast = CombatAction.SkillUse("nova", "source_art_stasis", listOf("a"))
    private val wave = CombatAction.SkillUse("nova", "nova_blast_wave", listOf("a", "b"))
    private val reply = CombatAction.BasicAttack("a", "nova")
    private val pair = listOf("freeze", "stun")

    private fun start(boss: Boolean = true, resistance: Int = 0, freeze: Int = 0) =
        engine.beginEncounter(CombatSetup(
            listOf(Combatant("nova", "Nova", CombatSide.PLAYER, stats),
                Combatant("orion", "Orion", CombatSide.PLAYER, stats)),
            listOf(Combatant("a", "A", CombatSide.ENEMY, stats.copy(statusResistance = resistance),
                resistances = ResistanceProfile(freeze = freeze), ccRecoveryGrace = boss),
                Combatant("b", "B", CombatSide.ENEMY, stats))
        )).withPips("nova", 2)

    private fun CombatState.act(action: CombatAction = cast) = processor.execute(this, action) { CombatReward() }
    private fun CombatState.unit(id: String = "a") = combatants.getValue(id)
    private fun CombatState.control() = unit().statusEffects.map { it.id }.filter { it in pair }

    @Test fun costsTwoConsumesBankAndOnlyTargetsOneLivingEnemy() {
        val base = start()
        for (ids in listOf(emptyList(), listOf("nova"), listOf("a", "b"), listOf("a", "a"))) {
            assertSame(base, base.act(cast.copy(targetIds = ids)))
        }
        val dead = engine.applyDamage(base, "nova", "a", 6000, null)
        assertSame(dead, dead.act())
        assertEquals(4, skills.getValue(cast.skillId).cooldown)
        for (bank in 0..3) {
            val before = base.withPips("nova", bank)
            val after = before.act()
            if (bank < 2) {
                assertSame(before, after)
                continue
            }
            assertEquals(before.unit("b"), after.unit("b"))
            assertEquals(0, after.unit("nova").momentum)
            assertEquals(3, after.unit("nova").activeCooldowns[cast.skillId])
            val hit = after.log.filterIsInstance<CombatLogEntry.Damage>().single()
            assertEquals(bank, hit.momentumSpent)
            assertEquals(bank == 3, hit.critical)
            assertEquals("freeze", hit.element)
            val recharged = after.withPips("nova", 3)
            assertSame(recharged, recharged.act())
        }
    }

    @Test fun bothStatusesExpireOnOneOpportunityAndBossGraceBlocksBothForTwoMore() {
        for (boss in listOf(false, true)) {
            val frozen = start(boss).act()
            assertEquals(pair, frozen.control())
            assertTrue(frozen.unit().statusEffects.filter { it.id in pair }.all { it.remainingTurns == 1 })
            val skipped = frozen.act(reply)
            assertEquals(1, skipped.log.filterIsInstance<CombatLogEntry.TurnSkipped>().size)
            assertTrue(skipped.control().isEmpty())
            assertEquals(if (boss) 2 else 0, skipped.unit().ccGraceTurns)
            val next = skipped.act(reply)
            // An attempted Basic can miss. Its queued action still proves the target can act.
            assertTrue(next.log.drop(skipped.log.size).any { it is CombatLogEntry.ActionQueued && it.action == reply })
            val third = next.act(reply)
            assertEquals(0, third.unit().ccGraceTurns)
            // Fresh identical casts isolate grace from Nova's own cooldown.
            for (sample in listOf(skipped, next, third)) {
                val prepared = start().let { it.copy(combatants = it.combatants + ("a" to sample.unit())) }
                val after = prepared.act()
                assertEquals(if (sample.unit().ccGraceTurns > 0) emptyList() else pair, after.control())
                assertTrue(after.unit().hp < prepared.unit().hp)
            }
        }
    }

    @Test fun guardAndBracePreventStunButFreezeStillStopsTheTarget() {
        for (id in listOf("guard", "braced")) {
            val guarded = engine.applyStatus(start(), "a", id, 2, sourceId = "a")
            val result = guarded.act()
            assertEquals(listOf("freeze"), result.control())
            assertTrue(result.act(reply).log.any { it is CombatLogEntry.TurnSkipped })
            val blast = guarded.act(wave)
            assertEquals(if (id == "guard") listOf("stun") else emptyList(), blast.control())
            assertEquals(listOf("stun"), blast.unit("b").statusEffects.map { it.id }.filter { it in pair })
        }
    }

    @Test fun resistanceAndExistingFreezeAreSeparateFromDamage() {
        val resistant = start(resistance = 100).act()
        assertTrue(resistant.control().isEmpty())
        assertTrue(resistant.unit().hp < stats.maxHp)
        val field = start().withPips("orion", 2).act(
            CombatAction.SkillUse("orion", "orion_stasis_field", listOf("a", "b")))
        assertEquals(listOf("freeze"), field.control())
        val combo = field.act().act(reply)
        assertTrue(combo.control().isEmpty())
        assertEquals(1, combo.log.filterIsInstance<CombatLogEntry.TurnSkipped>().size)
        assertEquals(2, combo.unit().ccGraceTurns)
    }

    @Test fun stasisAndWaveBothDelayOneSelfRepairButAllowTheNext() {
        val repair = CombatAction.SkillUse("a", "nature_heal", listOf("a"))
        val wounded = engine.applyDamage(start(boss = false), "nova", "a", 1500, null)
        assertTrue(wounded.act(repair).unit().hp > wounded.unit().hp)
        for (skill in listOf(cast, wave)) {
            val controlled = wounded.act(skill)
            val denied = controlled.act(repair)
            assertTrue(denied.log.drop(controlled.log.size).any { it is CombatLogEntry.TurnSkipped && it.actorId == "a" })
            assertEquals(controlled.unit().hp, denied.unit().hp)
            assertTrue(denied.control().isEmpty())
            assertTrue(denied.act(repair).unit().hp > denied.unit().hp)
        }
    }

    @Test fun documentSyntheticAffinityAndMissCases() {
        // Record disputed behavior without making it a rule for future designs.
        val immune = start(freeze = 100)
        assertEquals(0, engine.calculateDamage(immune.unit("nova"), immune.unit(), 70, "freeze"))
        val blind = engine.applyStatus(start(), "nova", "blind", 1, sourceId = "a")
        for ((label, result) in listOf("ice immunity" to immune.act(), "blind" to blind.act(), "blind Wave" to blind.act(wave))) {
            val hit = result.log.filterIsInstance<CombatLogEntry.Damage>().single { it.targetId == "a" }
            if (label.startsWith("blind")) assertEquals("miss", hit.element)
            println("$label damage=${hit.amount} element=${hit.element} immune=${hit.isImmune} control=${result.control()}")
            assertEquals(0, result.unit("nova").momentum)
        }
    }
}
