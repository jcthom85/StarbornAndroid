package com.example.starborn.feature.combat

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.data.assets.WorldAssetDataSource
import com.example.starborn.domain.combat.*
import com.example.starborn.feature.combat.viewmodel.SkillTargeting
import com.example.starborn.feature.combat.viewmodel.helpers.CombatEnemyAI
import com.example.starborn.feature.combat.viewmodel.helpers.CombatBehavior
import com.example.starborn.feature.combat.viewmodel.helpers.CombatRole
import com.example.starborn.feature.combat.viewmodel.helpers.EnemyBrain
import org.junit.Assert.*
import org.junit.Test

/** Isolated AI decision scenarios, not campaign checkpoints or balance fixtures. */
class EnemySupportDecisionTest {
    private val assets = WorldAssetDataSource(AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance))
    private val repair = assets.loadSkills().single { it.id == "driller_core_repair" }
    private val registry = StatusRegistry(assets.loadStatuses())
    private val stats = StatBlock(200, 8, 6, 5, 8, 4, 5)
    private val core = Combatant("driller_core", "Core", CombatSide.ENEMY, stats, skills = listOf(repair.id))
    private val nova = Combatant("nova", "Nova", CombatSide.PLAYER, stats)

    private fun scenario(cooldown: Int = 0, jammed: Boolean = false): CombatState = CombatState(
        turnOrder = listOf(TurnSlot(core.id, 10), TurnSlot(nova.id, 5)), activeTurnIndex = 0,
        combatants = mapOf(
            core.id to CombatantState(core, hp = 30, stability = 100,
                activeCooldowns = mapOf(repair.id to cooldown),
                statusEffects = if (jammed) listOf(StatusEffect("jammed", 2)) else emptyList()),
            nova.id to CombatantState(nova, hp = 200, stability = 100)
        )
    )

    private fun ai(): CombatEnemyAI = CombatEnemyAI(
        skillById = mapOf(repair.id to repair),
        enemyDefinitions = assets.loadEnemies().associateBy { it.id },
        statusRegistry = registry, aiWeights = CombatAiWeights(),
        isSupportSkill = { it.type == "heal" }, skillStatusDefinitions = { emptyList() },
        // Core Repair's production targeting rule is SELF. This fixture deliberately
        // covers only that skill, not the view model's general targeting resolver.
        determineSkillTargeting = { SkillTargeting.SELF },
        checkSkillConditions = { _, skill, _, _ ->
            check(skill.conditions.isNullOrEmpty()) { "Extend fixture for new repair conditions" }
            true
        },
        enemyBrains = mutableMapOf(core.id to EnemyBrain(CombatBehavior.DEFENSIVE, CombatRole.SUPPORT)),
        enemyActionHistory = mutableMapOf(), enemySkillUsageCounts = mutableMapOf(),
        getPlayerIdList = { listOf(nova.id) }
    )

    @Test fun `party ration ignores single selection heals living allies and consumes once`() {
        val reader = AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance)
        val ration = reader.readList<com.example.starborn.domain.model.Item>("items.json").single { it.id == "ration_pack" }
        val zeke = nova.copy(id = "zeke")
        val orion = nova.copy(id = "orion")
        val ghost = nova.copy(id = "gh0st")
        val actors = listOf(nova, zeke, orion, ghost, core)
        val state = CombatState(turnOrder = actors.map { TurnSlot(it.id, 5) }, activeTurnIndex = 0,
            combatants = actors.associate { it.id to CombatantState(it,
                hp = when (it.id) { "gh0st" -> 0; "orion" -> 190; else -> 100 }, stability = 100) })
        var consumed = 0
        val processor = CombatActionProcessor(CombatEngine(statusRegistry = registry), registry, { null },
            consumeItem = { id ->
                assertEquals(ration.id, id)
                consumed++
                com.example.starborn.domain.inventory.ItemUseResult.Restore(ration, requireNotNull(ration.effect?.restoreHp))
            })
        val after = processor.execute(state, CombatAction.ItemUse("nova", ration.id, "nova")) { CombatReward() }
        assertEquals(1, consumed)
        assertEquals(155, after.combatants.getValue("nova").hp)
        assertEquals(155, after.combatants.getValue("zeke").hp)
        assertEquals(200, after.combatants.getValue("orion").hp)
        assertEquals(0, after.combatants.getValue("gh0st").hp)
        assertEquals(100, after.combatants.getValue(core.id).hp)
    }

    @Test fun `wounded support AI repairs itself and processor heals the enemy`() {
        val state = scenario()
        val action = ai().selectEnemyAction(state, state.combatants.getValue(core.id), null) { }
        assertEquals(CombatAction.SkillUse(core.id, repair.id, listOf(core.id)), action)
        val engine = CombatEngine(statusRegistry = registry)
        val processor = CombatActionProcessor(engine, registry, { id -> repair.takeIf { it.id == id } },
            random = SeededCombatRandom(7))
        val after = processor.execute(state, action) { CombatReward() }
        assertTrue(after.combatants.getValue(core.id).hp > state.combatants.getValue(core.id).hp)
        assertEquals(state.combatants.getValue(nova.id).hp, after.combatants.getValue(nova.id).hp)
    }

    @Test fun `protected wounded enemy attacks instead of refreshing basic defense`() {
        for (status in listOf("defend", "guard", "shield", "invulnerable")) {
            val initial = scenario(cooldown = 2)
            val enemy = initial.combatants.getValue(core.id).copy(statusEffects = listOf(StatusEffect(status, 2)))
            val state = initial.copy(combatants = initial.combatants + (core.id to enemy))
            assertTrue("Existing $status must not trigger repeated Defend",
                ai().selectEnemyAction(state, enemy, null) {} is CombatAction.BasicAttack)
        }
    }

    @Test fun `healing rejects explicit enemy targets`() {
        val heal = assets.loadSkills().single { it.id == "orion_nano_repair" }.copy(
            id = "fixture_heal", character = nova.id, basePower = 145, combatTags = listOf("heal"))
        val state = scenario().let { it.copy(combatants = it.combatants +
            (nova.id to it.combatants.getValue(nova.id).copy(hp = 50))) }
        val processor = CombatActionProcessor(CombatEngine(statusRegistry = registry), registry, { heal })
        val after = processor.execute(state, CombatAction.SkillUse(nova.id, heal.id, listOf(core.id))) { CombatReward() }
        assertEquals(30, after.combatants.getValue(core.id).hp)
        assertTrue(after.log.filterIsInstance<CombatLogEntry.Heal>().none { it.targetId == core.id })
    }

    @Test fun `final boss opens and recovers with a non damaging setup action`() {
        val skills = assets.loadSkills().associateBy { it.id }
        val definition = assets.loadEnemies().single { it.id == "ascended_god" }
        val authored = requireNotNull(definition.authored) { "ascended_god must have an authored cycle" }
        assertTrue("Authored cycle must include non-damaging recovery", "source_recover" in authored.cycle)
        val boss = core.copy(id = definition.id, skills = definition.abilities)
        val state = CombatState(listOf(TurnSlot(boss.id, 10), TurnSlot(nova.id, 5)), 0,
            mapOf(boss.id to CombatantState(boss, 200, 100), nova.id to CombatantState(nova, 200, 100)))
        val recoveryAction = CombatAction.SkillUse(boss.id, "source_recover", listOf(boss.id))
        val after = CombatActionProcessor(CombatEngine(statusRegistry = registry), registry, skills::get)
            .execute(state, recoveryAction) { CombatReward() }
        assertTrue(after.log.none { it is CombatLogEntry.Damage || it is CombatLogEntry.StatusApplied })
        val history = mutableMapOf(boss.id to ArrayDeque(listOf("source_recover")))
        val ai = CombatEnemyAI(skills, mapOf(boss.id to definition), registry, CombatAiWeights(),
            isSupportSkill = { it.type == "support" }, skillStatusDefinitions = { emptyList() },
            determineSkillTargeting = { if (it.targeting == "self") SkillTargeting.SELF else SkillTargeting.ALL_ENEMIES },
            checkSkillConditions = { _, _, _, _ -> true }, enemyBrains = mutableMapOf(),
            enemyActionHistory = history, enemySkillUsageCounts = mutableMapOf(), getPlayerIdList = { listOf(nova.id) })
        assertNotEquals(recoveryAction, ai.selectEnemyAction(after, after.combatants.getValue(boss.id), null) {})
    }

    @Test fun `Avatar recalibrates only after barrage without damage or permanent recovery loop`() {
        val skills = assets.loadSkills().associateBy { it.id }
        val definition = assets.loadEnemies().single { it.id == "compliance_avatar" }
        val authored = requireNotNull(definition.authored) { "compliance_avatar must have an authored cycle" }
        assertTrue("Authored cycle must end with avatar_recalibration", authored.cycle.last() == "avatar_recalibration")
        assertTrue("Broken-link cycle must keep avatar_recalibration", authored.coordination?.cycle?.last() == "avatar_recalibration")
        val boss = core.copy(id = definition.id, skills = definition.abilities)
        val state = CombatState(listOf(TurnSlot(boss.id, 10), TurnSlot(nova.id, 5)), 0,
            mapOf(boss.id to CombatantState(boss, 200, 100), nova.id to CombatantState(nova, 200, 100)))
        val recalibrate = CombatAction.SkillUse(boss.id, "avatar_recalibration", listOf(boss.id))
        val after = CombatActionProcessor(CombatEngine(statusRegistry = registry), registry, skills::get)
            .execute(state, recalibrate) { CombatReward() }
        assertTrue(after.log.none { it is CombatLogEntry.Damage || it is CombatLogEntry.StatusApplied })
        val history = mutableMapOf(boss.id to ArrayDeque(listOf("avatar_recalibration")))
        val ai = CombatEnemyAI(skills, mapOf(boss.id to definition), registry, CombatAiWeights(),
            isSupportSkill = { it.type == "support" }, skillStatusDefinitions = { emptyList() },
            determineSkillTargeting = { if (it.targeting == "self") SkillTargeting.SELF else SkillTargeting.SINGLE_ENEMY },
            checkSkillConditions = { _, _, _, _ -> true }, enemyBrains = mutableMapOf(),
            enemyActionHistory = history, enemySkillUsageCounts = mutableMapOf(), getPlayerIdList = { listOf(nova.id) })
        assertNotEquals(recalibrate, ai.selectEnemyAction(after, after.combatants.getValue(boss.id), null) {})
    }

    @Test fun `repair on cooldown is excluded from enemy decisions`() {
        val state = scenario(cooldown = 2)
        val ai = ai()
        assertFalse(ai.canEnemyUseSkill(core.id, repair, state))
        assertFalse(ai.selectEnemyAction(state, state.combatants.getValue(core.id), null) { } is CombatAction.SkillUse)
    }

    @Test fun `duplicate golems recover independently and jammed recovery cannot bypass skill gates`() {
        val skills = assets.loadSkills().associateBy { it.id }
        val definition = assets.loadEnemies().single { it.id == "slag_golem" }
        val first = core.copy(id = "slag_golem", skills = definition.abilities)
        val second = first.copy(id = "slag_golem_2")
        val actors = listOf(first, second, nova)
        val state = CombatState(actors.map { TurnSlot(it.id, 5) }, 0,
            actors.associate { it.id to CombatantState(it, 200, 100) })
        val ai = CombatEnemyAI(skills, mapOf(first.id to definition, second.id to definition), registry, CombatAiWeights(),
            isSupportSkill = { false }, skillStatusDefinitions = { emptyList() },
            determineSkillTargeting = { if (it.targeting == "self") SkillTargeting.SELF else SkillTargeting.SINGLE_ENEMY },
            checkSkillConditions = { _, _, _, _ -> true }, enemyBrains = mutableMapOf(),
            enemyActionHistory = mutableMapOf(second.id to ArrayDeque(listOf("molten_slam"))),
            enemySkillUsageCounts = mutableMapOf(), getPlayerIdList = { listOf(nova.id) })
        val recovery = ai.selectEnemyAction(state, state.combatants.getValue(second.id), null) {}
        assertEquals(CombatAction.SkillUse(second.id, "slag_cooldown", listOf(second.id)), recovery)
        val after = CombatActionProcessor(CombatEngine(statusRegistry = registry), registry, skills::get)
            .execute(state.copy(activeTurnIndex = 1), recovery) { CombatReward() }
        assertTrue(after.combatants.getValue(second.id).statusEffects.any { it.id == "radiators_exposed" })
        assertTrue(after.combatants.getValue(first.id).statusEffects.isEmpty())
        val jammed = state.combatants.getValue(second.id).copy(statusEffects = listOf(StatusEffect("jammed", 2)))
        val blocked = state.copy(combatants = state.combatants + (second.id to jammed))
        assertFalse(ai.selectEnemyAction(blocked, jammed, null) {} is CombatAction.SkillUse)
    }

    @Test fun `welder repairs living squad members not opponents and respects finite supplies`() {
        val weld = assets.loadSkills().single { it.id == "field_weld" }
        val welder = core.copy(id = "welder_bot", skills = listOf(weld.id))
        val ally = core.copy(id = "slag_golem")
        val actors = listOf(welder, ally, nova)
        val state = CombatState(actors.map { TurnSlot(it.id, 5) }, 0,
            actors.associate { it.id to CombatantState(it, if (it.id == nova.id) 100 else 20, 100) })
        val usage = mutableMapOf<String, Int>()
        val ai = CombatEnemyAI(mapOf(weld.id to weld), assets.loadEnemies().associateBy { it.id }, registry, CombatAiWeights(),
            isSupportSkill = { it.type == "heal" }, skillStatusDefinitions = { emptyList() },
            determineSkillTargeting = { SkillTargeting.ALL_ALLIES }, checkSkillConditions = { _, _, _, _ -> true },
            enemyBrains = mutableMapOf(welder.id to EnemyBrain(CombatBehavior.DEFENSIVE, CombatRole.SUPPORT)),
            enemyActionHistory = mutableMapOf(), enemySkillUsageCounts = usage, getPlayerIdList = { listOf(nova.id) })
        val action = ai.selectEnemyAction(state, state.combatants.getValue(welder.id), null) {}
        assertEquals(CombatAction.SkillUse(welder.id, weld.id, listOf(welder.id, ally.id)), action)
        val after = CombatActionProcessor(CombatEngine(statusRegistry = registry), registry, { weld })
            .execute(state, action) { CombatReward() }
        assertTrue(after.combatants.getValue(welder.id).hp > 20)
        assertTrue(after.combatants.getValue(ally.id).hp > 20)
        assertEquals(100, after.combatants.getValue(nova.id).hp)
        usage["${welder.id}:${weld.id}"] = 2
        assertFalse(ai.canEnemyUseSkill(welder.id, weld, state))
        val onCooldown = state.copy(combatants = state.combatants + (welder.id to state.combatants.getValue(welder.id)
            .copy(activeCooldowns = mapOf(weld.id to 2))))
        usage.clear()
        assertFalse(ai.canEnemyUseSkill(welder.id, weld, onCooldown))
    }

    @Test fun `Titan's authored cycles vent after heavy attacks and expose only the chassis`() {
        val skills = assets.loadSkills().associateBy { it.id }
        val definition = assets.loadEnemies().single { it.id == "titan_walker_boss" }
        val pattern = requireNotNull(definition.authored)
        val heavy = setOf("foundry_titan_salvo", "foundry_titan_cut", "foundry_titan_stomp")
        val cooling = "foundry_titan_cooling"
        for (cycle in listOf(pattern.cycle, requireNotNull(pattern.phase).cycle, pattern.disarmedCycle)) {
            assertTrue(cycle.any { it in heavy })
            cycle.forEachIndexed { index, skill ->
                if (skill in heavy) assertEquals(cooling, cycle[(index + 1) % cycle.size])
            }
        }
        val titan = core.copy(id = definition.id, skills = definition.abilities)
        val state = CombatState(turnOrder = listOf(TurnSlot(titan.id, 10), TurnSlot(nova.id, 5)),
            activeTurnIndex = 0, combatants = mapOf(titan.id to CombatantState(titan, hp = 200, stability = 100),
                nova.id to CombatantState(nova, hp = 200, stability = 100)))
        val processor = CombatActionProcessor(CombatEngine(statusRegistry = registry), registry, skills::get,
            random = SeededCombatRandom(1))
        val after = processor.execute(state, CombatAction.SkillUse(titan.id, cooling, listOf(titan.id))) { CombatReward() }
        assertTrue(after.combatants.getValue(titan.id).statusEffects.any { it.id == "radiators_exposed" && it.remainingTurns > 0 })
        assertTrue(after.combatants.getValue(nova.id).statusEffects.isEmpty())
        assertEquals(200, after.combatants.getValue(nova.id).hp)
    }

    @Test fun `radiator exposure reduces physical defense with identical damage rolls`() {
        val attacker = CombatantState(nova, hp = 200, stability = 100)
        val target = CombatantState(core, hp = 200, stability = 100)
        fun damage(defender: CombatantState): Int {
            val processor = CombatActionProcessor(CombatEngine(statusRegistry = registry), registry, { null },
                random = SeededCombatRandom(31))
            val method = CombatActionProcessor::class.java.getDeclaredMethod("basePhysicalDamage",
                CombatantState::class.java, CombatantState::class.java).apply { isAccessible = true }
            return method.invoke(processor, attacker, defender) as Int
        }
        assertTrue(damage(target.copy(statusEffects = listOf(StatusEffect("radiators_exposed", 1)))) > damage(target))
    }

    @Test fun `support AI does not waste repair at full health`() {
        val wounded = scenario()
        val state = wounded.copy(combatants = wounded.combatants +
            (core.id to wounded.combatants.getValue(core.id).copy(hp = stats.maxHp)))
        assertFalse(ai().selectEnemyAction(state, state.combatants.getValue(core.id), null) { } is CombatAction.SkillUse)
    }

    @Test fun `authored jammed status blocks enemy support skills`() {
        assertEquals(true, registry.definition("jammed")?.blockSkills)
        val state = scenario(jammed = true)
        val ai = ai()
        assertFalse(ai.canEnemyUseSkill(core.id, repair, state))
        assertFalse(ai.selectEnemyAction(state, state.combatants.getValue(core.id), null) { } is CombatAction.SkillUse)
    }
}
