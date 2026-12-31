package com.example.starborn.feature.combat

import androidx.lifecycle.viewModelScope
import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.data.assets.WorldAssetDataSource
import com.example.starborn.data.repository.ThemeRepository
import com.example.starborn.domain.audio.AudioBindings
import com.example.starborn.domain.audio.AudioRouter
import com.example.starborn.domain.combat.*
import com.example.starborn.domain.inventory.InventoryService
import com.example.starborn.domain.inventory.ItemCatalog
import com.example.starborn.domain.leveling.ExplorationXpAwarder
import com.example.starborn.domain.leveling.LevelingManager
import com.example.starborn.domain.leveling.LevelUpSummary
import com.example.starborn.domain.model.Item
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.domain.session.GameSessionStore
import com.example.starborn.domain.theme.EnvironmentThemeManager
import com.example.starborn.feature.combat.viewmodel.CombatController as CombatViewModel
import com.example.starborn.feature.combat.viewmodel.CombatTutorialStep
import com.example.starborn.feature.combat.presentation.CombatTutorialCopy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.spy
import org.mockito.kotlin.whenever
import org.mockito.kotlin.doAnswer
import org.mockito.kotlin.anyOrNull
import com.example.starborn.feature.combat.viewmodel.helpers.CombatEnemyAI

/**
 * Attainable opening checkpoint: solo Nova, starting skills, no optional gear
 * equipped. This is not a campaign-earned reward snapshot or a balance audit.
 * Only presentation services are mocked; assets, mapping, ATB, commands and AI
 * are production code. Random outcomes are deliberately not win-rate assertions.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class OpeningCombatRuntimeTest {
    private val dispatcher = StandardTestDispatcher()
    private val reader = AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance)
    private val assets = WorldAssetDataSource(reader)

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun `background pause freezes ATB and foreground resumes it`() {
        val vm = createCombat()
        try {
            vm.setBackgroundPaused(true)
            dispatcher.scheduler.runCurrent()
            val meters = vm.atbMeters.value.toMap()
            val state = vm.combatState
            dispatcher.scheduler.advanceTimeBy(30_000)
            dispatcher.scheduler.runCurrent()
            assertEquals(meters, vm.atbMeters.value)
            assertEquals(state, vm.combatState)
            vm.setBackgroundPaused(false)
            dispatcher.scheduler.advanceTimeBy(500)
            dispatcher.scheduler.runCurrent()
            assertNotEquals(meters, vm.atbMeters.value)
        } finally { vm.viewModelScope.cancel() }
    }

    @Test fun `unavailable skill explanations match availability gates`() {
        val vm = createCombat()
        try {
            val skill = vm.skillsForPlayer("nova").single()
            assertEquals("Need 1 more Momentum", vm.skillUnavailableReason("nova", skill))
            assertFalse(vm.canUseSkill("nova", skill))
            assertEquals("Character unavailable", vm.skillUnavailableReason("missing", skill))
            val exhausted = skill.copy(usesPerBattle = 0)
            assertEquals("Battle use limit reached", vm.skillUnavailableReason("nova", exhausted))
            assertFalse(vm.canUseSkill("nova", exhausted))
            val conditional = skill.copy(conditions = listOf("hp_below_0"))
            assertEquals("Requirements not met - see details", vm.skillUnavailableReason("nova", conditional))
            assertFalse(vm.canUseSkill("nova", conditional))
        } finally {
            vm.viewModelScope.cancel()
        }
    }

    @Test fun `jammed and silence block skills with status explanation and recover when removed`() {
        val vm = createCombat()
        try {
            val initial = requireNotNull(vm.combatState)
            val nova = initial.combatants.getValue("nova")
            val skill = vm.skillsForPlayer("nova").single()
            val field = CombatViewModel::class.java.getDeclaredField("_state").apply { isAccessible = true }
            @Suppress("UNCHECKED_CAST")
            val flow = field.get(vm) as MutableStateFlow<CombatState?>
            for (statusId in listOf("jammed", "silence")) {
                flow.value = initial.copy(combatants = initial.combatants +
                    ("nova" to nova.copy(statusEffects = listOf(StatusEffect(statusId, remainingTurns = 2)),
                        activeCooldowns = mapOf(skill.id to 2))))
                assertEquals(statusId, "Abilities blocked by status", vm.skillUnavailableReason("nova", skill))
                assertFalse(statusId, vm.canUseSkill("nova", skill))
                flow.value = initial.copy(combatants = initial.combatants +
                    ("nova" to nova.copy(activeCooldowns = mapOf(skill.id to 2))))
                assertEquals("On cooldown", vm.skillUnavailableReason("nova", skill))
                assertFalse(vm.canUseSkill("nova", skill))
                flow.value = initial.copy(combatants = initial.combatants + ("nova" to nova.copy(momentum = 1)))
                assertNull(vm.skillUnavailableReason("nova", skill))
                assertTrue(vm.canUseSkill("nova", skill))
            }
        } finally {
            vm.viewModelScope.cancel()
        }
    }

    @Test fun loaderTutorialShowsTheBreakAndLeavesAnActionForThePlayer() {
        val target = "faulted_loader"
        for (scouted in listOf(false, true)) for (seed in 1..20) {
            val session = GameSessionStore().apply {
                restore(GameSessionState(worldId = "world_1", roomId = "workshop_yard",
                    playerId = "nova", partyMembers = listOf("nova"),
                    completedMilestones = setOf("ms_w1_mq01_jed_talked"),
                    progressionPrototypeVersion = com.example.starborn.domain.leveling.CrewBuildPrototype.VERSION,
                    unlockedSkills = setOf("nova_arc_tether")))
                if (scouted) setMilestone("ms_w1_mq01_loader_inspected")
            }
            val vm = createCombat(session, random = SeededCombatRandom(seed), tutorialsEnabled = true)
            try {
                fun enemy() = requireNotNull(vm.combatState).combatants.getValue(target)
                fun act(actor: String, skill: String) {
                    vm.selectReadyPlayer(actor)
                    assertTrue(vm.onCombatTutorialCommand("Abilities"))
                    assertTrue(vm.onCombatTutorialSkillSelected(skill))
                    vm.useSkill(vm.skillsForPlayer(actor).first { it.id == skill }, listOf(target))
                    dispatcher.scheduler.advanceTimeBy(2500)
                    dispatcher.scheduler.runCurrent()
                }
                vm.onCombatTutorialContinue()
                val start = enemy().stability
                act(GuestCombatants.JED_ID, GuestCombatants.PRYBAR_PIN_SKILL)
                val pin = enemy().stability
                if (!scouted) {
                    vm.selectReadyPlayer("nova")
                    assertTrue(vm.onCombatTutorialCommand("Attack"))
                    vm.playerAttack(target)
                    repeat(50) {
                        dispatcher.scheduler.advanceTimeBy(50)
                        dispatcher.scheduler.runCurrent()
                        if (vm.lungeActorId.value != null) vm.onLungeFinished(vm.lungeToken.value)
                        if (vm.missLungeActorId.value != null) vm.onMissLungeFinished(vm.missLungeToken.value)
                    }
                    vm.onCombatTutorialContinue()
                }
                assertTrue(vm.momentumFor("nova") >= 1)
                act("nova", "nova_arc_tether")
                assertEquals(0, vm.momentumFor("nova"))
                assertTrue(pin in 1 until start)
                assertEquals(scouted, enemy().breakTurns > 0)
                fun waitForReadyActor(): String {
                    repeat(200) {
                        dispatcher.scheduler.advanceTimeBy(100)
                        dispatcher.scheduler.runCurrent()
                        if (vm.lungeActorId.value != null) vm.onLungeFinished(vm.lungeToken.value)
                        if (vm.missLungeActorId.value != null) vm.onMissLungeFinished(vm.missLungeToken.value)
                        listOf("nova", GuestCombatants.JED_ID).firstOrNull {
                            (vm.atbMeters.value[it] ?: 0f) >= 0.999f
                        }?.let { return it }
                    }
                    error("No ready crew member for seed $seed, scouted=$scouted")
                }
                if (!scouted) {
                    assertNull(vm.combatTutorial.value)
                    assertTrue(enemy().stability in 1 until pin)
                    assertTrue(vm.combatBanner.value?.secondary.orEmpty().contains("${enemy().stability} Stability left"))
                    var attempts = 0
                    while (enemy().breakTurns == 0 && attempts++ < 6) {
                        vm.selectReadyPlayer(waitForReadyActor())
                        vm.playerAttack(target)
                        dispatcher.scheduler.advanceTimeBy(1500)
                        dispatcher.scheduler.runCurrent()
                    }
                }
                assertTrue(enemy().isAlive && enemy().breakTurns > 0)
                val lesson = requireNotNull(vm.combatTutorial.value)
                assertEquals(CombatTutorialStep.SUCCESS, lesson.step)
                assertTrue("25%" in CombatTutorialCopy.message(lesson))
                assertEquals("Take your shot", CombatTutorialCopy.continueLabel(lesson))
                vm.onCombatTutorialContinue()
                assertNull(vm.combatTutorial.value)
                val actor = waitForReadyActor()
                dispatcher.scheduler.advanceTimeBy(3000)
                assertTrue(enemy().breakTurns > 0)
                vm.selectReadyPlayer(actor)
                assertEquals(actor, vm.awaitingAction.value)
                assertTrue(vm.isCombatTutorialCommandEnabled("Guard"))
                assertTrue(vm.isCombatTutorialCommandEnabled("Abilities"))
                vm.playerAttack(target)
                dispatcher.scheduler.advanceTimeBy(1000)
                assertTrue("Seed $seed, scouted=$scouted", vm.combatState!!.log
                    .filterIsInstance<CombatLogEntry.Damage>().any { it.targetId == target && it.isBrokenBonus })
            } finally { vm.close() }
        }
    }

    @Test fun `opening fixture uses solo Nova and only her starting skill`() {
        val vm = createCombat()
        try {
            val state = requireNotNull(vm.combatState)
            val party = state.combatants.values.filter { it.combatant.side == CombatSide.PLAYER }
            assertEquals(listOf("nova"), party.map { it.combatant.id })
            assertEquals(setOf("nova_arc_tether"), vm.skillsForPlayer("nova").map { it.id }.toSet())
            val nova = assets.loadCharacters().single { it.id == "nova" }
            assertEquals(nova.strength, party.single().combatant.stats.strength)
            assertEquals(CombatFormulas.maxHp(nova.hp, nova.vitality), party.single().hp)
            assertTrue(vm.skillsForPlayer("zeke").isEmpty())
            assertEquals(listOf("faulted_loader"), vm.enemies.map { it.id })
        } finally { vm.viewModelScope.cancel() }
    }

    @Test fun `production ATB lets the loader act without player input`() {
        val vm = createCombat()
        try {
            val initial = requireNotNull(vm.combatState)
            val initialHp = initial.combatants.getValue("nova").hp
            // A finite virtual-time window prevents an idle ATB loop hanging CI.
            repeat(240) {
                dispatcher.scheduler.advanceTimeBy(250)
                dispatcher.scheduler.runCurrent()
                if (requireNotNull(vm.combatState).combatants.getValue("nova").hp < initialHp) return
            }
            fail("The loader never damaged Nova during 60 seconds of production ATB")
        } finally { vm.viewModelScope.cancel() }
    }

    @Test fun `finale enemy applies authored status and combat turns expire it`() = checkValeCommand(17, false)

    @Test fun `evading Vale command prevents Silence in live combat`() = checkValeCommand(19, true)

    private fun checkValeCommand(seed: Int, expectMiss: Boolean) {
        val session = world4Session()
        val vm = createCombat(session, listOf("ascended_vale"), SeededCombatRandom(seed))
        try {
            var applied: Pair<String, StatusEffect>? = null
            for (tick in 0 until 480) {
                dispatcher.scheduler.advanceTimeBy(250)
                dispatcher.scheduler.runCurrent()
                if (vm.lungeActorId.value != null) vm.onLungeFinished(vm.lungeToken.value)
                if (vm.missLungeActorId.value != null) vm.onMissLungeFinished(vm.missLungeToken.value)
                val state = requireNotNull(vm.combatState)
                if (expectMiss) {
                    val miss = state.log.filterIsInstance<CombatLogEntry.Damage>().firstOrNull {
                        it.sourceId == "ascended_vale" && it.element == "miss"
                    }
                    if (miss != null) {
                        val command = state.log.takeWhile { it !== miss }
                            .filterIsInstance<CombatLogEntry.ActionQueued>().last().action as CombatAction.SkillUse
                        assertEquals("source_vale_command", command.skillId)
                        assertEquals(listOf("nova"), command.targetIds)
                        assertEquals("nova", miss.targetId)
                        assertFalse(state.combatants.getValue("nova").statusEffects.any { it.id == "silence" })
                        assertFalse(state.log.dropWhile { it !== miss }.filterIsInstance<CombatLogEntry.StatusApplied>()
                            .any { it.targetId == "nova" && it.statusId == "silence" })
                        return
                    }
                }
                applied = state.combatants.values
                    .filter { it.combatant.side == CombatSide.PLAYER }
                    .firstNotNullOfOrNull { actor ->
                        actor.statusEffects.firstOrNull { it.id == "silence" }
                            ?.let { actor.combatant.id to it }
                    }
                if (applied != null) break
                session.state.value.partyMembers.forEach(vm::selectReadyPlayer)
                if (vm.awaitingAction.value != null && state.outcome == null) {
                    vm.playerAttack("ascended_vale")
                }
            }
            assertFalse("Seed 19 must exercise Nova evading Vale’s Command", expectMiss)
            val (targetId, status) = requireNotNull(applied) {
                "Ascended Vale never applied silence through production ATB/AI"
            }
            assertTrue(requireNotNull(vm.combatState).log.filterIsInstance<CombatLogEntry.Damage>().any {
                it.sourceId == "ascended_vale" && it.targetId == targetId && it.amount > 0
            })
            assertTrue("Applied status must have a finite duration", status.remainingTurns > 0)
            assertTrue(requireNotNull(vm.combatState).log.any {
                it is CombatLogEntry.StatusApplied && it.targetId == targetId && it.statusId == status.id
            })

            val engine = CombatEngine(statusRegistry = StatusRegistry(assets.loadStatuses()))
            var expired = requireNotNull(vm.combatState)
            repeat(status.remainingTurns) { expired = engine.tickEndOfTurn(expired, targetId) }
            assertTrue(expired.combatants.getValue(targetId).statusEffects.none { it.id == status.id })
            assertTrue(expired.log.any {
                it is CombatLogEntry.StatusExpired && it.targetId == targetId && it.statusId == status.id
            })
        } finally { vm.viewModelScope.cancel(); dispatcher.scheduler.runCurrent() }
    }

    @Test fun `starting Tether preserves the turn until Attack earns Momentum`() {
        val vm = createCombat()
        try {
            val skill = vm.skillsForPlayer("nova").single()
            repeat(80) {
                dispatcher.scheduler.advanceTimeBy(250)
                dispatcher.scheduler.runCurrent()
                if (vm.lungeActorId.value != null) vm.onLungeFinished(vm.lungeToken.value)
                if (vm.missLungeActorId.value != null) vm.onMissLungeFinished(vm.missLungeToken.value)
                vm.selectReadyPlayer("nova")
                if (vm.awaitingAction.value == "nova") {
                    val before = vm.combatState
                    if (vm.momentumFor("nova") == 0) {
                        assertFalse(vm.useSkill(skill, listOf("faulted_loader")))
                        assertEquals(before, vm.combatState)
                        assertEquals("nova", vm.awaitingAction.value)
                        vm.playerAttack("faulted_loader")
                        return@repeat
                    }
                    assertTrue(vm.canUseSkill("nova", skill))
                    assertTrue(vm.useSkill(skill, listOf("faulted_loader")))
                    dispatcher.scheduler.runCurrent()
                    assertNotEquals("A legal starting skill must change combat state", before, vm.combatState)
                    return
                }
            }
            fail("Nova never became selectable during 20 seconds of production ATB")
        } finally { vm.viewModelScope.cancel() }
    }

    @Test fun smokeGuardIsEarnedOnceByCombatOrExplorationWithoutAnApPurchase() {
        val leveling = LevelingManager(requireNotNull(assets.loadLevelingData()))
        val xp = leveling.levelBounds(4).first - 1
        val id = NovaWeaponUpgrades.SMOKE
        for (exploration in listOf(false, true)) {
            val session = GameSessionStore().apply {
                restore(GameSessionState(worldId = "world_1", roomId = "workshop_yard",
                    playerId = "nova", partyMembers = listOf("nova"), playerLevel = 3, playerXp = xp,
                    partyMemberLevels = mapOf("nova" to 3), partyMemberXp = mapOf("nova" to xp),
                    playerAp = 7, progressionPrototypeVersion = 1))
            }
            val vm = createCombat(session)
            try {
                assertFalse(NovaWeaponUpgrades.hasSmokeGuard(vm.combatState?.combatants?.get("nova")))
                if (exploration) {
                    ExplorationXpAwarder(session, leveling, requireNotNull(assets.loadProgressionData()))
                        .award(leveling.levelBounds(5).first - xp)
                } else {
                    val grant = CombatViewModel::class.java.getDeclaredMethod("applyVictoryRewards", CombatReward::class.java)
                        .apply { isAccessible = true }
                    fun earn() = (grant.invoke(vm, CombatReward(xp = 1)) as List<*>).filterIsInstance<LevelUpSummary>()
                    assertEquals("Smoke Bomb · Guard upgrade", earn().single().unlockedSkills.single().name)
                    assertTrue(earn().isEmpty())
                }
            } finally { vm.viewModelScope.cancel() }
            val save = session.state.value
            assertEquals(if (exploration) 5 else 4, save.playerLevel)
            assertTrue(id in save.unlockedSkills)
            assertEquals(7, save.playerAp)
            assertTrue(save.purchasedSkillNodes.isEmpty())
            val next = createCombat(GameSessionStore().apply { restore(save) })
            try {
                assertTrue(NovaWeaponUpgrades.hasSmokeGuard(next.combatState?.combatants?.get("nova")))
                assertFalse(next.canOfferCounter("nova", id))
                assertTrue(next.skillsForPlayer("nova").none { it.id == id })
            } finally { next.viewModelScope.cancel() }
        }
    }

    @Test fun `combat rewards preserve a level earned under the previous curve`() {
        val session = GameSessionStore().apply {
            restore(GameSessionState(worldId = "world_1", roomId = "workshop_yard",
                playerId = "nova", partyMembers = listOf("nova"), playerLevel = 12,
                partyMemberLevels = mapOf("nova" to 12), playerXp = 4900,
                partyMemberXp = mapOf("nova" to 4900)))
        }
        val vm = createCombat(session)
        try {
            val method = CombatViewModel::class.java.getDeclaredMethod("applyVictoryRewards", CombatReward::class.java)
            method.isAccessible = true
            method.invoke(vm, CombatReward(xp = 10))
            assertEquals(12, session.state.value.playerLevel)
            assertEquals(12, session.state.value.partyMemberLevels["nova"])
            assertEquals(4910, session.state.value.playerXp)
        } finally { vm.viewModelScope.cancel() }
    }

    // Estimated World 4 main-route checkpoint, not a campaign-earned equipment
    // snapshot. Keep optional gear absent and exclude unearned level-12 skills.
    private fun world4Session(): GameSessionStore {
        val party = listOf("nova", "zeke", "orion", "gh0st")
        return GameSessionStore().apply {
            restore(GameSessionState(worldId = "world_4", playerId = "nova",
                partyMembers = party, playerLevel = 9, playerXp = 11670,
                partyMemberLevels = party.associateWith { 9 },
                partyMemberXp = party.associateWith { 11670 },
                unlockedSkills = setOf("nova_smoke_bomb", "nova_plasma_burst",
                    "zeke_bulwark_stance", "zeke_overload_fists",
                    "orion_nano_repair", "orion_disruption_pulse",
                    "gh0st_venom_edge", "gh0st_system_crash")))
        }
    }

    @Test fun protectionUsesTheAffectedEnemiesAndOnlyExplicitControlEffects() {
        val session = world4Session()
        session.restore(session.state.value.copy(progressionPrototypeVersion = 1))
        val vm = createCombat(session, listOf("compliance_avatar", "hk_droid"), SeededCombatRandom(17))
        try {
            val skills = assets.loadSkills(1).associateBy { it.id }
            val base = requireNotNull(vm.combatState)
            val boss = base.combatants.getValue("compliance_avatar")
            val partner = base.combatants.getValue("hk_droid")
            val protected = base.copy(combatants = base.combatants +
                ("compliance_avatar" to boss.copy(ccGraceTurns = 2)))
            val cases = mapOf(
                "nova_arc_tether" to "Short", "zeke_overload_fists" to "Short",
                "orion_stasis_field" to "Freeze", "gh0st_system_crash" to "Stun",
                "nova_blast_wave" to "Stun", "zeke_signal_jammer" to "Silence",
                "nova_pulse_grenade" to "Stun", "slide_kick" to "Stun",
                "source_art_stasis" to "Freeze & Stun", "source_art_tune_world" to "Stun"
            )
            for ((id, effect) in cases) {
                val skill = skills.getValue(id)
                assertNull(vm.controlProtectionHint(skill, base))
                assertEquals("${boss.combatant.name} recovering · $effect blocked", vm.controlProtectionHint(skill, protected))
                assertEquals("Recovering · $effect blocked", vm.controlProtectionHint(skill, protected, boss.combatant.id))
                assertNull(vm.controlProtectionHint(skill, protected, partner.combatant.id))
                assertNull(vm.controlProtectionHint(skill, protected, "nova"))
            }
            for (skill in skills.values.filter { it.character in setOf("nova", "zeke", "orion", "gh0st") && it.id !in cases }) {
                assertNull(skill.id, vm.controlProtectionHint(skill, protected))
            }
            val wave = skills.getValue("nova_blast_wave")
            val dead = protected.copy(combatants = protected.combatants +
                ("compliance_avatar" to boss.copy(hp = 0, ccGraceTurns = 1)))
            assertNull(vm.controlProtectionHint(wave, dead))
            val all = protected.copy(combatants = protected.combatants.mapValues { (_, unit) ->
                if (unit.combatant.side == CombatSide.ENEMY) unit.copy(ccGraceTurns = 1) else unit
            })
            assertEquals("All enemies recovering · Stun blocked", vm.controlProtectionHint(wave, all))
        } finally { vm.viewModelScope.cancel() }
    }

    @Test fun stasisFromRestoredProfilesChecksOwnershipAndRecoveryFiltering() {
        val id = "source_art_stasis"
        val boss = "compliance_avatar"
        for (version in listOf(0, 1)) for (owned in listOf(false, true)) {
            val saved = world4Session().state.value.copy(worldId = "world_5", roomId = "deep_tear",
                progressionPrototypeVersion = version, unlockedSkills = if (owned) setOf(id) else emptySet())
            val session = GameSessionStore().apply { restore(saved) }
            val vm = createCombat(session, listOf(boss), SeededCombatRandom(17))
            try {
                val skill = vm.skillsForPlayer("nova").singleOrNull { it.id == id }
                assertEquals(owned, skill != null)
                if (skill == null) continue
                assertEquals("One enemy", vm.skillTargetScopeLabel(skill))
                val base = requireNotNull(vm.combatState).withPips("nova", 2)
                val target = base.combatants.getValue(boss)
                assertTrue(target.combatant.ccRecoveryGrace)
                val processor = CombatViewModel::class.java.getDeclaredField("actionProcessor")
                    .apply { isAccessible = true }.get(vm) as CombatActionProcessor
                for (grace in 0..2) {
                    val before = base.copy(combatants = base.combatants + (boss to target.copy(ccGraceTurns = grace)))
                    val warning = if (version == 1 && grace > 0) "Recovering · Freeze & Stun blocked" else null
                    // The Avatar deploys other enemies. Only the protected boss should be named.
                    assertEquals(warning?.let { "Compliance Avatar recovering · Freeze & Stun blocked" },
                        vm.controlProtectionHint(skill, before))
                    assertEquals(warning, vm.controlProtectionHint(skill, before, boss))
                    val result = processor.execute(before, CombatAction.SkillUse("nova", id, listOf(boss))) { CombatReward() }
                    val controls = result.combatants.getValue(boss).statusEffects.map { it.id }.filter { it in setOf("freeze", "stun") }
                    println("Stasis version=$version grace=$grace control=$controls")
                    assertEquals(0, result.combatants.getValue("nova").momentum)
                    if (grace == 0) assertEquals(listOf("freeze", "stun"), controls)
                    if (version == 1 && grace > 0) assertTrue(controls.isEmpty())
                }
            } finally { vm.viewModelScope.cancel() }
        }
    }

    @Test fun `restoring owned passives never requires AP or a specific level or branch`() {
        val original = world4Session().state.value
        for (version in listOf(0, 1)) for (ids in listOf(emptySet(), NovaWeaponUpgrades.combatPassives)) {
            val copy = original.copy(progressionPrototypeVersion = version, playerAp = 11,
                unlockedSkills = setOf("nova_arc_tether") + ids)
            repeat(2) {
                val session = GameSessionStore().apply { restore(copy) }
                val vm = createCombat(session, listOf("titan_walker_boss"))
                try {
                    val state = requireNotNull(vm.combatState)
                    val nova = state.combatants.getValue("nova")
                    assertEquals(ids, nova.combatant.talents.intersect(NovaWeaponUpgrades.combatPassives))
                    assertEquals(0, nova.plasmaRecharge)
                    assertTrue(vm.skillsForPlayer("nova").none { it.id in NovaWeaponUpgrades.combatPassives })
                    assertEquals(copy.playerAp, session.state.value.playerAp)
                    assertEquals(copy.purchasedSkillNodes, session.state.value.purchasedSkillNodes)
                    assertEquals(ids, session.state.value.unlockedSkills.intersect(NovaWeaponUpgrades.combatPassives))
                } finally { vm.viewModelScope.cancel() }
            }
        }
    }

    @Test fun `world four party exposes earned skill tiers against Titan Walker`() {
        val session = world4Session()
        val vm = createCombat(session, listOf("titan_walker_boss"))
        try {
            val party = requireNotNull(vm.combatState).combatants.values
                .filter { it.combatant.side == CombatSide.PLAYER }
            assertEquals(session.state.value.partyMembers.toSet(), party.map { it.combatant.id }.toSet())
            session.state.value.partyMembers.forEach { id ->
                val expected = session.state.value.unlockedSkills.filter { it.startsWith("${id}_") }.toSet() +
                    assets.loadCharacters().single { it.id == id }.skills
                assertEquals("Earned commands for $id", expected - NovaWeaponUpgrades.combatPassives, vm.skillsForPlayer(id).map { it.id }.toSet())
                val talents = party.single { it.combatant.id == id }.combatant.talents
                assertEquals(id == "nova", NovaWeaponUpgrades.PLASMA in talents)
                assertEquals(id == "nova", NovaWeaponUpgrades.SMOKE in talents)
            }
            assertEquals(listOf("titan_walker_boss"), vm.encounterEnemyIds)
            assertEquals(5, vm.enemies.size)
        } finally { vm.viewModelScope.cancel() }
    }

    @Test fun `world four Orion can execute his level nine command through production ATB`() {
        val vm = createCombat(world4Session(), listOf("titan_walker_boss"))
        try {
            val skill = vm.skillsForPlayer("orion").single { it.id == "orion_disruption_pulse" }
            repeat(80) {
                dispatcher.scheduler.advanceTimeBy(250)
                dispatcher.scheduler.runCurrent()
                vm.lungeActorId.value?.let { vm.onLungeFinished(vm.lungeToken.value) }
                vm.missLungeActorId.value?.let { vm.onMissLungeFinished(vm.missLungeToken.value) }
                vm.selectReadyPlayer("orion")
                if (vm.awaitingAction.value == "orion") {
                    if (vm.momentumFor("orion") == 0) {
                        assertEquals("Need 1 more Momentum", vm.skillUnavailableReason("orion", skill))
                        vm.playerAttack("titan_walker_boss")
                        return@repeat
                    }
                    assertTrue(vm.canUseSkill("orion", skill))
                    val before = vm.combatState
                    vm.useSkill(skill)
                    dispatcher.scheduler.runCurrent()
                    assertNotEquals(before, vm.combatState)
                    return
                }
            }
            fail("Orion never became selectable during 20 seconds of production ATB")
        } finally { vm.viewModelScope.cancel() }
    }

    @Test fun `wounded authored support enemy heals through production ATB and targeting`() {
        val vm = createCombat(enemyIds = listOf("stalker_vine"))
        try {
            dispatcher.scheduler.runCurrent()
            val initial = requireNotNull(vm.combatState)
            val enemy = initial.combatants.getValue("stalker_vine")
            // Seed only the injury, not AI choices, targeting or turn execution.
            // Reflection keeps a test-only mutation hook out of the public API.
            val field = CombatViewModel::class.java.getDeclaredField("_state").apply { isAccessible = true }
            @Suppress("UNCHECKED_CAST")
            val state = field.get(vm) as MutableStateFlow<CombatState?>
            state.value = initial.copy(combatants = initial.combatants +
                ("stalker_vine" to enemy.copy(hp = 10)))
            repeat(240) {
                dispatcher.scheduler.advanceTimeBy(250)
                dispatcher.scheduler.runCurrent()
                val healed = requireNotNull(vm.combatState).combatants.getValue("stalker_vine")
                if (healed.hp > 10) {
                    assertTrue("Healing must respect maximum HP", healed.hp <= healed.combatant.stats.maxHp)
                    assertTrue("Heal must enter cooldown", healed.activeCooldowns.getOrDefault("sector9_mend", 0) > 0)
                    return
                }
            }
            fail("Wounded Stalker-Vine did not heal during 60 seconds of production ATB")
        } finally { vm.viewModelScope.cancel() }
    }

    private data class SpendingResult(val outcome: String, val medkits: Int, val credits: Int,
                                      val elapsedMs: Long, val remainingHp: Map<String, Int>, val skillsUsed: Int = 0,
                                      val supportUsed: Int = 0, val otherHeals: Int = 0, val medkitsLooted: Int = 0,
                                      val extraSupplies: Map<String, Int> = emptyMap())

    /** Test-only bridge for the campaign's saved checkpoint; no fixture XP or gear grants. */
    fun measureFinalCheckpoint(checkpoint: GameSessionState): List<String> {
        val gear = mapOf("nova" to "nova_flux_liner", "orion" to "heat_liner")
        gear.values.forEach { assertTrue((checkpoint.inventory[it] ?: 0) > 0) }
        assertTrue((checkpoint.inventory["grav_boots"] ?: 0) > 0)
        val equipped = checkpoint.copy(equippedArmors = checkpoint.equippedArmors + gear,
            equippedItems = checkpoint.equippedItems + ("gh0st:accessory" to "grav_boots"))
        val preparedStore = GameSessionStore().apply { restore(equipped) }
        val nodes = listOf("nova_quiet_steps", "nova_night_cloak", "zeke_training_session",
            "zeke_motivational_speech", "zeke_budgeting")
        for (id in nodes) {
            val tree = assets.loadSkillTrees().single { it.branches.values.flatten().any { node -> node.id == id } }
            val node = tree.branches.values.flatten().single { it.id == id }
            val state = preparedStore.state.value
            assertTrue("Legal finale checkpoint purchase $id", com.example.starborn.feature.exploration.skilltree.evaluateNodeStatus(
                node, tree, state.unlockedSkills, state.completedMilestones, state.playerAp).canPurchase)
            assertTrue(preparedStore.spendAp(node.costAp))
            preparedStore.unlockSkill(id)
        }
        val shop = com.example.starborn.data.assets.ShopAssetDataSource(reader).loadShops().single { it.id == "weapon_shop" }
        val items = reader.readList<Item>("items.json").associateBy { it.id }
        val weapons = mapOf("nova" to "nova_laser_blaster", "zeke" to "zeke_shock_fists",
            "orion" to "orion_prism_focus", "gh0st" to "gh0st_whisperblade")
        val cost = weapons.values.sumOf { id ->
            assertTrue(id in shop.sells.items)
            val item = items.getValue(id)
            kotlin.math.round((item.buyPrice ?: item.value) * (shop.pricing?.sellMarkup ?: 1.0)).toInt()
        }
        assertTrue(preparedStore.spendCredits(cost))
        val purchased = preparedStore.state.value
        preparedStore.restore(purchased.copy(
            inventory = purchased.inventory + weapons.values.associateWith { (purchased.inventory[it] ?: 0) + 1 },
            equippedWeapons = purchased.equippedWeapons + weapons,
            unlockedWeapons = purchased.unlockedWeapons + weapons.values))
        val prepared = preparedStore.state.value
        assertEquals(checkpoint.playerAp - 5, prepared.playerAp)
        assertEquals(checkpoint.playerCredits - 1800, prepared.playerCredits)
        fun run(seed: Int, simulationTicks: Int = 960): List<SpendingResult> {
            val session = GameSessionStore().apply { restore(prepared) }
            val results = mutableListOf<SpendingResult>()
            for (enemy in listOf("ascended_vale", "ascended_god")) {
                val result = measureSpending(true, seed, session, enemy, skillAware = true,
                    defensive = true, expanded = true, ownedSupplies = true, avatarPolicy = true,
                    simulationTicks = simulationTicks)
                results += result
                if (result.outcome != "victory") break
            }
            return results
        }
        val tactic = System.getenv("FINALE_TACTIC")
        if (tactic != null) {
            require(tactic in setOf("direct", "control", "standard_no_venom", "direct_venom"))
            // Sensitivity report only: retain failures rather than aborting on the first seed.
            val diagnosticSeeds = System.getenv("FINALE_DIAGNOSTIC_SEEDS")?.split(',')?.map { it.trim().toInt() }
                ?: (1..35).toList()
            return diagnosticSeeds.map { seed ->
                val result = run(seed)
                assertEquals(result, run(seed))
                if (result.any { it.outcome == "timeout" } && System.getenv("FINALE_TRACE") == "1") {
                    val extended = run(seed, simulationTicks = 3840)
                    assertEquals(extended, run(seed, simulationTicks = 3840))
                    println("TACTIC_EXTENDED tactic=$tactic seed=$seed results=$extended")
                }
                "FINAL_TACTIC tactic=$tactic seed=$seed results=$result".also { println(it) }
            }
        }
        val seededResults = (1..5).map { seed ->
            val result = run(seed)
            assertTrue("Final encounter must resolve", result.none { it.outcome == "timeout" })
            assertEquals(result, run(seed))
            seed to result
        }
        assertTrue("Every seed must clear the Soloist phase",
            seededResults.all { (_, results) -> results.first().outcome == "victory" })
        seededResults.forEach { (seed, results) -> println("FINAL_TIMING_DIAGNOSTIC seed=$seed results=$results") }
        assertTrue("At least four of five seeds must clear both finale phases",
            seededResults.count { (_, results) -> results.size == 2 && results.last().outcome == "victory" } >= 4)
        // Optional held-out seeds report generalization without replacing the original gate.
        val holdouts = System.getenv("FINALE_HOLDOUT_SEEDS")?.split(',')?.map { it.trim().toInt() }?.map { seed ->
            val results = run(seed)
            assertEquals(results, run(seed))
            println("FINAL_HOLDOUT seed=$seed results=$results")
            if (results.any { it.outcome == "timeout" } && System.getenv("FINALE_TRACE") == "1") {
                val extended = run(seed, simulationTicks = 3840)
                assertEquals(extended, run(seed, simulationTicks = 3840))
                println("FINAL_EXTENDED_DIAGNOSTIC seed=$seed limitMs=960000 results=$extended")
            }
            results
        }
        assertTrue("Held-out finale fights must resolve", holdouts.orEmpty().flatten().none { it.outcome == "timeout" })
        return seededResults.map { (seed, results) -> "FINAL_CHECKPOINT_COMBAT seed=$seed results=$results" }
    }

    fun measureEarnedBossCheckpoint(checkpoint: GameSessionState, enemyId: String): List<String> {
        assertTrue((checkpoint.inventory["nova_flux_liner"] ?: 0) > 0)
        val equipped = checkpoint.copy(equippedArmors = checkpoint.equippedArmors + ("nova" to "nova_flux_liner"))
        fun run(seed: Int, earnedGear: Boolean, allocatedAp: Boolean = false, shopWeapons: Boolean = false): SpendingResult {
            val session = GameSessionStore().apply { restore(equipped) }
            if (earnedGear) {
                val items = reader.readList<Item>("items.json").associateBy { it.id }
                for ((id, slot) in listOf("heat_liner" to "armor", "grav_boots" to "accessory")) {
                    assertTrue("Checkpoint owns $id", (equipped.inventory[id] ?: 0) > 0)
                    assertEquals(slot, items.getValue(id).equipment?.slot)
                }
                session.restore(equipped.copy(
                    equippedArmors = equipped.equippedArmors + ("orion" to "heat_liner"),
                    equippedItems = equipped.equippedItems + ("gh0st:accessory" to "grav_boots")))
                val liner = items.getValue("heat_liner")
                assertTrue("Combat fixture must satisfy picker armor eligibility",
                    com.example.starborn.domain.inventory.GearRules.matchesSlot(liner.equipment, "armor", "orion", liner.type))
                assertEquals(checkpoint.inventory, session.state.value.inventory)
                assertEquals(checkpoint.playerCredits, session.state.value.playerCredits)
            }
            if (allocatedAp) {
                assertEquals(5, session.state.value.playerAp)
                val nodes = listOf("nova_quiet_steps", "nova_night_cloak", "zeke_training_session",
                    "zeke_motivational_speech", "zeke_budgeting")
                for (id in nodes) {
                    val tree = assets.loadSkillTrees().single { it.branches.values.flatten().any { node -> node.id == id } }
                    val node = tree.branches.values.flatten().single { it.id == id }
                    val state = session.state.value
                    assertTrue("Legal Avatar checkpoint purchase $id",
                        com.example.starborn.feature.exploration.skilltree.evaluateNodeStatus(
                            node, tree, state.unlockedSkills, state.completedMilestones, state.playerAp).canPurchase)
                    assertTrue(session.spendAp(node.costAp))
                    session.unlockSkill(id)
                }
                assertEquals(0, session.state.value.playerAp)
                assertEquals(checkpoint.playerCredits, session.state.value.playerCredits)
                assertEquals(checkpoint.inventory, session.state.value.inventory)
            }
            if (shopWeapons) {
                val shop = com.example.starborn.data.assets.ShopAssetDataSource(reader).loadShops().single { it.id == "weapon_shop" }
                val items = reader.readList<Item>("items.json").associateBy { it.id }
                val weapons = mapOf("nova" to "nova_laser_blaster", "zeke" to "zeke_shock_fists",
                    "orion" to "orion_prism_focus", "gh0st" to "gh0st_whisperblade")
                var cost = 0
                weapons.values.forEach { id ->
                    assertTrue(id in shop.sells.items)
                    assertTrue(session.state.value.completedMilestones.containsAll(shop.sells.gates[id]?.milestones.orEmpty()))
                    val item = items.getValue(id)
                    cost += kotlin.math.round((item.buyPrice ?: item.value) * (shop.pricing?.sellMarkup ?: 1.0)).toInt()
                }
                assertEquals(1800, cost)
                val state = session.state.value
                assertTrue(state.playerCredits >= cost)
                session.restore(state.copy(playerCredits = state.playerCredits - cost,
                    inventory = state.inventory + weapons.values.associateWith { (state.inventory[it] ?: 0) + 1 },
                    equippedWeapons = state.equippedWeapons + weapons,
                    unlockedWeapons = state.unlockedWeapons + weapons.values))
                assertEquals(state.playerCredits - cost, session.state.value.playerCredits)
            }
            val result = measureSpending(true, seed, session, enemyId, skillAware = true,
                defensive = true, expanded = true, ownedSupplies = true, avatarPolicy = shopWeapons)
            assertNotEquals("$enemyId must resolve", "timeout", result.outcome)
            assertTrue(result.skillsUsed > 0)
            return result
        }
        val allocated = (1..5).map { seed ->
            val result = run(seed, earnedGear = true, allocatedAp = true)
            assertEquals(result, run(seed, earnedGear = true, allocatedAp = true))
            "AVATAR_ALLOCATED_AP seed=$seed result=$result"
        }
        val avatarSeeds = System.getenv("AVATAR_BASELINE_SEEDS")?.split(',')
            ?.map { it.trim().toInt() }?.distinct() ?: (1..5).toList()
        require(avatarSeeds.isNotEmpty() && avatarSeeds.all { it > 0 })
        val purchased = avatarSeeds.map { seed ->
            val result = run(seed, earnedGear = true, allocatedAp = true, shopWeapons = true)
            assertEquals(result, run(seed, earnedGear = true, allocatedAp = true, shopWeapons = true))
            "AVATAR_CLOSEOUT_LOADOUT seed=$seed result=$result"
        }
        return purchased + allocated + (1..5).flatMap { seed -> listOf(false, true).map { gear ->
            val result = run(seed, gear)
            assertEquals(result, run(seed, gear))
            "EARNED_BOSS enemy=$enemyId level=${checkpoint.playerLevel} seed=$seed earnedGear=$gear result=$result"
        } }
    }

    fun measureEarnedTitanCheckpoint(checkpoint: GameSessionState): List<String> {
        assertEquals(8, checkpoint.playerLevel)
        assertTrue((checkpoint.inventory["nova_flux_liner"] ?: 0) > 0)
        val equipped = checkpoint.copy(equippedArmors = checkpoint.equippedArmors + ("nova" to "nova_flux_liner"))
        fun run(seed: Int): SpendingResult {
            val session = GameSessionStore().apply { restore(equipped) }
            val result = measureSpending(true, seed, session, "titan_walker_boss", skillAware = true, defensive = true, expanded = true)
            assertNotEquals("Earned checkpoint must resolve rather than stall", "timeout", result.outcome)
            assertTrue(result.skillsUsed > 0)
            return result
        }
        val bossOnly = (1..5).map { seed ->
            val result = run(seed)
            assertEquals("Earned checkpoint replay seed $seed", result, run(seed))
            "EARNED_LEVEL8_TITAN seed=$seed result=$result"
        }
        fun chain(seed: Int, camp: Boolean, ownedSupplies: Boolean = false, spendEarnedAp: Boolean = false): List<SpendingResult> {
            val session = GameSessionStore().apply { restore(equipped) }
            if (spendEarnedAp) {
                assertEquals(2, session.state.value.playerAp)
                for (nodeId in listOf("nova_quiet_steps", "zeke_training_session")) {
                    val tree = assets.loadSkillTrees().single { it.branches.values.flatten().any { node -> node.id == nodeId } }
                    val node = tree.branches.values.flatten().single { it.id == nodeId }
                    val state = session.state.value
                    val status = com.example.starborn.feature.exploration.skilltree.evaluateNodeStatus(
                        node, tree, state.unlockedSkills, state.completedMilestones, state.playerAp)
                    assertTrue("Earned checkpoint can purchase $nodeId", status.canPurchase)
                    assertTrue(session.spendAp(node.costAp))
                    session.unlockSkill(nodeId)
                }
                assertEquals(0, session.state.value.playerAp)
                assertEquals(equipped.inventory, session.state.value.inventory)
                assertEquals(equipped.playerCredits, session.state.value.playerCredits)
            }
            val results = mutableListOf<SpendingResult>()
            // Constructed stress sequence from the pre-boss snapshot, not a
            // claim that the scripted route navigated or fought this Golem.
            for (enemy in listOf("slag_golem", "titan_walker_boss")) {
                val before = session.state.value
                val result = measureSpending(true, seed, session, enemy, skillAware = true, defensive = true, expanded = true, ownedSupplies = ownedSupplies)
                assertNotEquals("Earned sequence must resolve", "timeout", result.outcome)
                results += result
                if (result.outcome != "victory") break
                assertEquals(before.playerCredits + result.credits, session.state.value.playerCredits)
                assertEquals((before.inventory["medkit"] ?: 0) - result.medkits + result.medkitsLooted,
                    session.state.value.inventory["medkit"] ?: 0)
                assertEquals(result.remainingHp.mapValues { it.value.coerceAtLeast(1) }, session.state.value.partyMemberHp)
                result.extraSupplies.forEach { (id, used) ->
                    assertEquals("Persist consumed $id", (before.inventory[id] ?: 0) - used, session.state.value.inventory[id] ?: 0)
                }
                if (camp && enemy == "slag_golem") {
                    val event = reader.readList<com.example.starborn.domain.model.GameEvent>("events.json")
                        .single { it.id == "w4_camp_forge_alcove" }
                    val catalog = reader.readList<Item>("items.json").associateBy { it.id }
                    val hooks = com.example.starborn.domain.event.EventHooks(
                        onRestParty = {
                            val state = session.state.value
                            session.updatePartyVitals(assets.loadCharacters().filter { it.id in state.partyMembers }
                                .associate { it.id to PartyHealth.maxHp(it, state, catalog::get, assets.loadSkillNodes()) })
                        },
                        onGiveItem = { id, qty -> session.setInventory(session.state.value.inventory +
                            (id to ((session.state.value.inventory[id] ?: 0) + qty))) })
                    val manager = com.example.starborn.domain.event.EventManager(listOf(event), session, hooks)
                    val payload = com.example.starborn.domain.event.EventPayload.Action(event.id)
                    manager.handleTrigger("player_action", payload)
                    val recovered = session.state.value
                    manager.handleTrigger("player_action", payload)
                    assertEquals("Camp must not repeat", recovered, session.state.value)
                }
            }
            return results
        }
        val apComparison = (1..5).flatMap { seed -> listOf(false, true).map { camp ->
            val results = chain(seed, camp, ownedSupplies = true, spendEarnedAp = true)
            assertEquals(results, chain(seed, camp, ownedSupplies = true, spendEarnedAp = true))
            "EARNED_AP_ALLOCATION seed=$seed camp=$camp results=$results"
        } }
        return bossOnly + apComparison + (1..5).flatMap { seed -> listOf(false, true).flatMap { camp -> listOf(false, true).map { owned ->
            val results = chain(seed, camp, owned)
            assertEquals(results, chain(seed, camp, owned))
            "EARNED_LEVEL8_CHAIN seed=$seed camp=$camp ownedSupplies=$owned results=$results"
        } } }
    }

    @Test fun `authored support respects self and party targeting without helping enemies or reviving allies`() {
        val selfSkills = listOf(
            Triple("zeke_bulwark_stance", "zeke", listOf("guard", "braced")),
            Triple("gh0st_intercept", "gh0st", listOf("guard")),
            Triple("gh0st_harden", "gh0st", listOf("guard", "shield", "braced"))
        )
        val partySkills = listOf(
            Triple("zeke_guardian_covenant", "zeke", listOf("shield", "braced")),
            Triple("orion_nano_repair", "orion", listOf("regen")),
            Triple("source_art_construct", "nova", listOf("guard"))
        )
        for ((skillId, caster, statusIds) in selfSkills + partySkills) {
            val selfOnly = selfSkills.any { it.first == skillId }
            val knockedOut = if (caster == "gh0st") "orion" else "gh0st"
            val recipients = if (selfOnly) setOf(caster) else setOf("nova", "zeke", "orion", "gh0st") - knockedOut
            // Isolated targeting scenario: these optional unlocks are supplied,
            // not claimed as earned by the level-nine checkpoint.
            val session = world4Session().apply { unlockSkill(skillId) }
            val vm = createCombat(session, random = SeededCombatRandom(9))
            try {
                val field = CombatViewModel::class.java.getDeclaredField("_state").apply { isAccessible = true }
                @Suppress("UNCHECKED_CAST")
                val flow = field.get(vm) as MutableStateFlow<CombatState?>
                val initial = requireNotNull(flow.value)
                flow.value = initial.copy(combatants = initial.combatants.mapValues { (id, actor) ->
                    when {
                        id == knockedOut -> actor.copy(hp = 0)
                        skillId == "source_art_construct" && id in recipients -> actor.copy(
                            hp = actor.combatant.stats.maxHp / 2, stability = actor.stability - 20,
                            momentum = if (id == caster) 2 else actor.momentum)
                        else -> actor.copy(hp = actor.combatant.stats.maxHp / 2)
                    }
                })
                val skill = vm.skillsForPlayer(caster).single { it.id == skillId }
                assertEquals(skillId, if (selfOnly) "Self" else "All allies", vm.skillTargetScopeLabel(skill))
                if (skillId == "orion_nano_repair") {
                    val resolver = CombatViewModel::class.java.getDeclaredMethod("determineSkillTargeting", skill.javaClass)
                        .apply { isAccessible = true }
                    assertEquals(com.example.starborn.feature.combat.viewmodel.SkillTargeting.ALL_ALLIES,
                        resolver.invoke(vm, skill.copy(targeting = null, combatTags = listOf("heal", "aoe"))))
                    val offensive = assets.loadSkills().single { it.id == "reality_break" }
                    assertEquals(com.example.starborn.feature.combat.viewmodel.SkillTargeting.ALL_ENEMIES,
                        resolver.invoke(vm, offensive))
                }
                var used = false
                for (tick in 0 until 240) {
                    dispatcher.scheduler.advanceTimeBy(250)
                    dispatcher.scheduler.runCurrent()
                    if (vm.lungeActorId.value != null) vm.onLungeFinished(vm.lungeToken.value)
                    if (vm.missLungeActorId.value != null) vm.onMissLungeFinished(vm.missLungeToken.value)
                    vm.selectReadyPlayer(caster)
                    if (vm.awaitingAction.value != caster) continue
                    val before = requireNotNull(vm.combatState)
                    assertTrue(vm.canUseSkill(caster, skill))
                    vm.useSkill(skill) // No explicit targets: exercise production resolution.
                    val after = requireNotNull(vm.combatState)
                    for (statusId in statusIds) {
                        val statusRecipients = after.log.drop(before.log.size)
                            .filterIsInstance<CombatLogEntry.StatusApplied>()
                            .filter { it.statusId == statusId }
                            .map { it.targetId }.toSet()
                        assertEquals("$skillId $statusId recipients", recipients, statusRecipients)
                    }
                    if (skillId == "source_art_construct") {
                        assertEquals(1, vm.momentumFor(caster))
                        assertEquals(3, after.combatants.getValue(caster).activeCooldowns[skillId])
                        for ((id, unit) in before.combatants) {
                            val delta = if (id in recipients) 15 else 0
                            assertEquals(unit.stability + delta, after.combatants.getValue(id).stability)
                            assertEquals(unit.hp, after.combatants.getValue(id).hp)
                        }
                    }
                    assertEquals(0, after.combatants.getValue(knockedOut).hp)
                    val enemy = after.combatants.getValue("faulted_loader")
                    assertEquals(before.combatants.getValue("faulted_loader").hp, enemy.hp)
                    val healRecipients = after.log.drop(before.log.size).filterIsInstance<CombatLogEntry.Heal>()
                        .map { it.targetId }.toSet()
                    assertEquals("$skillId heal recipients", emptySet<String>(), healRecipients)
                    assertTrue(after.combatants.getValue(caster).activeCooldowns.getOrDefault(skillId, 0) > 0)
                    used = true
                    break
                }
                assertTrue("$caster must receive an ATB action", used)
            } finally { vm.viewModelScope.cancel(); dispatcher.scheduler.runCurrent() }
        }
    }

    @Test fun `Scan records only the enemy hit by Attack and never applies Discord to Nova`() {
        val session = world4Session().apply {
            restore(state.value.copy(progressionPrototypeVersion = com.example.starborn.domain.leveling.CrewBuildPrototype.VERSION))
            unlockSkill("source_art_scan")
        }
        val vm = createCombat(session, listOf("slag_golem", "faulted_loader"), SeededCombatRandom(9))
        try {
            assertTrue(vm.skillsForPlayer("nova").none { it.id == NovaWeaponUpgrades.SCAN })
            for (tick in 0 until 240) {
                dispatcher.scheduler.advanceTimeBy(250)
                dispatcher.scheduler.runCurrent()
                if (vm.lungeActorId.value != null) vm.onLungeFinished(vm.lungeToken.value)
                if (vm.missLungeActorId.value != null) vm.onMissLungeFinished(vm.missLungeToken.value)
                vm.selectReadyPlayer("nova")
                if (vm.awaitingAction.value != "nova") continue
                vm.playerAttack("faulted_loader")
                vm.onLungeFinished(vm.lungeToken.value)
                val after = requireNotNull(vm.combatState)
                assertEquals(setOf("faulted_loader"), after.combatants.filterValues { actor ->
                    actor.statusEffects.any { it.id == "weak" }
                }.keys)
                assertTrue("shock" in vm.weaknessKnowledge.value.knownEnemyWeaknesses["faulted_loader"].orEmpty())
                return
            }
            fail("Nova must receive an ATB action")
        } finally { vm.viewModelScope.cancel(); dispatcher.scheduler.runCurrent() }
    }

    @Test fun `production ally skills offer ally selection and affect only the chosen living ally`() {
        val crew = com.example.starborn.domain.leveling.CrewBuildPrototype
        for ((caster, skillId) in listOf("zeke" to crew.COVER_SKILL,
            "orion" to crew.TREATMENT_SKILL, "orion" to crew.PATCH_SKILL)) {
            val session = world4Session().apply {
                restore(state.value.copy(progressionPrototypeVersion = crew.VERSION, playerAp = 3))
                if (caster == "zeke") assertTrue(purchasePrototypeNode(crew.COVER))
                if (skillId == crew.TREATMENT_SKILL) {
                    assertTrue(purchasePrototypeNode(crew.FIELD_RESILIENCE))
                    assertTrue(purchasePrototypeNode(crew.FIELD_TREATMENT))
                }
            }
            val vm = createCombat(session, random = SeededCombatRandom(9))
            try {
                val skill = vm.skillsForPlayer(caster).single { it.id == skillId }
                assertEquals(skillId, com.example.starborn.feature.combat.viewmodel.TargetRequirement.ALLY,
                    vm.targetRequirementFor(skill))
                assertEquals("One ally", vm.skillTargetScopeLabel(skill))
                val field = CombatViewModel::class.java.getDeclaredField("_state").apply { isAccessible = true }
                @Suppress("UNCHECKED_CAST")
                val flow = field.get(vm) as MutableStateFlow<CombatState?>
                val initial = requireNotNull(flow.value)
                flow.value = initial.copy(combatants = initial.combatants.mapValues { (_, actor) ->
                    if (actor.combatant.side == CombatSide.PLAYER) actor.copy(hp = actor.combatant.stats.maxHp / 2) else actor
                })
                var used = false
                for (tick in 0 until 240) {
                    dispatcher.scheduler.advanceTimeBy(250)
                    dispatcher.scheduler.runCurrent()
                    if (vm.lungeActorId.value != null) vm.onLungeFinished(vm.lungeToken.value)
                    if (vm.missLungeActorId.value != null) vm.onMissLungeFinished(vm.missLungeToken.value)
                    vm.selectReadyPlayer(caster)
                    if (vm.awaitingAction.value != caster) continue
                    val before = requireNotNull(vm.combatState)
                    assertTrue(vm.canUseSkill(caster, skill))
                    vm.useSkill(skill, listOf("nova"))
                    val after = requireNotNull(vm.combatState)
                    val nova = after.combatants.getValue("nova")
                    if (skillId != crew.TREATMENT_SKILL) assertTrue(nova.statusEffects.any { it.id == "shield" })
                    if (skillId != crew.COVER_SKILL) assertTrue(nova.hp > before.combatants.getValue("nova").hp)
                    for (id in listOf("zeke", "orion", "gh0st", "faulted_loader")) {
                        assertEquals("$skillId must not heal $id", before.combatants.getValue(id).hp, after.combatants.getValue(id).hp)
                        assertTrue("$skillId must not shield $id", after.combatants.getValue(id).statusEffects.none { it.id == "shield" })
                    }
                    assertTrue(after.combatants.getValue(caster).activeCooldowns.getOrDefault(skillId, 0) > 0)
                    used = true
                    break
                }
                assertTrue("$caster must receive an ATB action", used)
            } finally { vm.viewModelScope.cancel(); dispatcher.scheduler.runCurrent() }
        }
    }

    @Test fun `export production player choices for the current design review`() {
        val crew = com.example.starborn.domain.leveling.CrewBuildPrototype
        // Catalog inspection fixture, deliberately NOT an earned campaign loadout.
        val session = world4Session().apply {
            restore(state.value.copy(progressionPrototypeVersion = crew.VERSION,
                purchasedSkillNodes = crew.nodes.mapValues { it.value.costAp }))
        }
        val vm = createCombat(session, random = SeededCombatRandom(9))
        try {
            val skills = assets.loadSkills(crew.VERSION).filter { it.character in session.state.value.partyMembers }
                .map { crew.tune(it, session.state.value) }
            assertEquals(skills.size, skills.map { it.id }.distinct().size)
            val registry = StatusRegistry(assets.loadStatuses())
            val probeEngine = CombatEngine(statusRegistry = registry)
            val probeStats = StatBlock(maxHp = 1000, strength = 20, vitality = 10,
                agility = 20, focus = 20, luck = 10, speed = 10, stability = 100)
            val party = session.state.value.partyMembers.map { id ->
                Combatant(id, id, CombatSide.PLAYER, probeStats, talents = crew.ownedTalents(session.state.value, id))
            }
            val initial = probeEngine.beginEncounter(CombatSetup(party,
                listOf(Combatant("probe_enemy", "Probe", CombatSide.ENEMY, probeStats))))
            val probe = initial.copy(combatants = initial.combatants.mapValues { (_, actor) -> actor.copy(hp = 500) })
            val byId = skills.associateBy { it.id }
            val effects = skills.filter { it.type != "passive" }.map { skill ->
                val targets = when (vm.skillTargetScopeLabel(skill)) {
                    "All allies" -> party.map { it.id }
                    "One ally" -> listOf(party.first { it.id != skill.character }.id)
                    "Self" -> listOf(skill.character)
                    else -> listOf("probe_enemy")
                }
                val processor = CombatActionProcessor(probeEngine, registry, byId::get,
                    forcePhysicalHit = { _, _ -> true }, random = SeededCombatRandom(9),
                    explicitStatusSkillIds = byId.keys, prototypeMode = true)
                val result = processor.execute(probe, CombatAction.SkillUse(skill.character, skill.id, targets)) { CombatReward() }
                linkedMapOf("id" to skill.id, "requestedTargets" to targets,
                    "hpDelta" to result.combatants.mapValues { (id, actor) -> actor.hp - probe.combatants.getValue(id).hp },
                    "statuses" to result.combatants.mapValues { (_, actor) -> actor.statusEffects.map { it.id } })
            }
            val report = linkedMapOf<String, Any>(
                "scope" to "Production catalog and shared controller targeting; all purchases supplied for inspection, not earned-route evidence",
                "isolatedEffects" to effects,
                "skills" to skills.map { skill -> linkedMapOf(
                    "id" to skill.id, "name" to skill.name, "owner" to skill.character,
                    "type" to skill.type, "description" to skill.description,
                    "powerWithAllTalents" to skill.basePower, "cooldown" to skill.cooldown,
                    "scaling" to skill.scaling, "tags" to skill.combatTags,
                    "statuses" to skill.statusApplications, "declaredTargeting" to skill.targeting,
                    "displayedScope" to if (skill.type == "passive") null else vm.skillTargetScopeLabel(skill),
                    "targetRequirement" to if (skill.type == "passive") null else vm.targetRequirementFor(skill).name
                ) },
                "trees" to crew.trees.map { tree -> linkedMapOf(
                    "owner" to tree.character, "branches" to tree.branches.mapValues { (_, nodes) ->
                        nodes.map { node -> linkedMapOf("id" to node.id, "name" to node.name,
                            "cost" to node.costAp, "requirements" to node.requires,
                            "description" to node.description) }
                    }
                ) }
            )
            val output = java.io.File("build/reports/player-choices/current-runtime.json")
            output.parentFile.mkdirs()
            output.writeText(MoshiProvider.instance.adapter(Map::class.java).indent("  ").toJson(report))
        } finally { vm.viewModelScope.cancel(); dispatcher.scheduler.runCurrent() }
    }

    private fun earnWorkshopLoftReward(): GameSessionState {
        // Start inside the workshop after the loader gate, not before that battle.
        val rooms = reader.readList<com.example.starborn.domain.model.Room>("rooms.json").associateBy { it.id }
        val floor = rooms.getValue("workshop_floor")
        assertEquals("workshop_loft", floor.connections["west"])
        assertNull("This optional detour must be ungated from the workshop", floor.blockedDirections?.get("west"))
        val loft = rooms.getValue("workshop_loft")
        val action = loft.actions.single { it["action_event"] == "w1_loot_workshop_loft" }
        assertTrue("Loot action must be discoverable in room prose", loft.description.contains(action["name"].toString()))
        val event = reader.readList<com.example.starborn.domain.model.GameEvent>("events.json")
            .single { it.id == action["action_event"] }
        val session = GameSessionStore().apply {
            restore(GameSessionState(worldId = "world_1", roomId = loft.id, playerId = "nova", partyMembers = listOf("nova")))
        }
        fun manager() = com.example.starborn.domain.event.EventManager(listOf(event), session,
            com.example.starborn.domain.event.EventHooks(
                onMilestoneSet = { id -> if (!id.isNullOrBlank()) session.setMilestone(id) },
                onGiveItem = { id, qty -> session.setInventory(session.state.value.inventory +
                    (id to ((session.state.value.inventory[id] ?: 0) + qty))) }))
        val payload = com.example.starborn.domain.event.EventPayload.Action(event.id)
        manager().handleTrigger("player_action", payload)
        assertEquals(1, session.state.value.inventory["precision_sight"])
        assertTrue(session.state.value.completedMilestones.contains(action["requires_milestone_not_set"]))
        val earned = session.state.value
        session.restore(earned)
        manager().handleTrigger("player_action", payload)
        assertEquals("Reloading the event manager must not duplicate the reward", earned, session.state.value)
        return earned
    }

    @Test fun `workshop loft reward survives restore and applies only to its equipped owner`() {
        val earned = earnWorkshopLoftReward()
        // Carry only this earned inventory into a seeded later checkpoint.
        val later = world4Session()
        later.setInventory(earned.inventory)
        val baselineVm = createCombat(later)
        val baseline = try {
            requireNotNull(baselineVm.combatState).combatants.mapValues { it.value.combatant.stats }
        } finally { baselineVm.viewModelScope.cancel() }
        val item = reader.readList<Item>("items.json").single { it.id == "precision_sight" }
        assertEquals("accessory", item.equipment?.slot)
        later.restore(later.state.value.copy(equippedItems = mapOf("nova:accessory" to item.id)))
        val vm = createCombat(later)
        try {
            val actors = requireNotNull(vm.combatState).combatants
            val nova = actors.getValue("nova").combatant.stats
            assertEquals(baseline.getValue("nova").accuracyBonus + 8.0, nova.accuracyBonus, 0.0001)
            assertEquals(baseline.getValue("nova").critBonus + 4.0, nova.critBonus, 0.0001)
            assertEquals("Scoped gear must not improve another party member", baseline.getValue("zeke"), actors.getValue("zeke").combatant.stats)
        } finally { vm.viewModelScope.cancel() }
    }

    @Test fun `superseded lunges own only one pause and ignore stale completion`() {
        val vm = createCombat()
        try {
            val method = CombatViewModel::class.java.getDeclaredMethod("triggerAttackLunge", String::class.java,
                com.example.starborn.feature.combat.viewmodel.AttackLungeStyle::class.java, Long::class.javaPrimitiveType)
                .apply { isAccessible = true }
            val pauses = CombatViewModel::class.java.getDeclaredField("atbAnimationPauses").apply { isAccessible = true }
            val style = com.example.starborn.feature.combat.viewmodel.AttackLungeStyle.MELEE
            method.invoke(vm, "nova", style, 500L)
            val stale = vm.lungeToken.value
            method.invoke(vm, "faulted_loader", style, 0L)
            assertEquals(1, pauses.getInt(vm))
            vm.onLungeFinished(stale)
            assertEquals(1, pauses.getInt(vm))
            val current = vm.lungeToken.value
            vm.onLungeFinished(current)
            vm.onLungeFinished(current)
            assertEquals(0, pauses.getInt(vm))
            dispatcher.scheduler.advanceTimeBy(600)
            dispatcher.scheduler.runCurrent()
            assertNull(vm.lungeActorId.value)
            assertEquals(0, pauses.getInt(vm))
            val miss = CombatViewModel::class.java.getDeclaredMethod("triggerMissLunge", String::class.java)
                .apply { isAccessible = true }
            method.invoke(vm, "nova", style, 0L)
            miss.invoke(vm, "nova")
            val staleMiss = vm.missLungeToken.value
            miss.invoke(vm, "faulted_loader")
            assertEquals(2, pauses.getInt(vm))
            vm.onMissLungeFinished(staleMiss)
            assertEquals(2, pauses.getInt(vm))
            vm.onMissLungeFinished(vm.missLungeToken.value)
            vm.onMissLungeFinished(vm.missLungeToken.value)
            assertEquals("Duplicate miss completion must not release the attack pause", 1, pauses.getInt(vm))
            vm.onLungeFinished(vm.lungeToken.value)
            assertEquals(0, pauses.getInt(vm))
        } finally { vm.viewModelScope.cancel() }
    }

    @Test fun `budget equipped skill policy carries resources through a constructed encounter sequence`() {
        fun run(seed: Int, defensive: Boolean = false, camp: Boolean = false, expanded: Boolean = false, passives: Boolean = false, accessory: Boolean = false): List<SpendingResult> {
            val session = world4Session()
            val weapons = if (defensive) mapOf("zeke" to "zeke_shock_fists")
                else mapOf("nova" to "nova_laser_blaster", "zeke" to "zeke_shock_fists")
            val armor = if (defensive) mapOf("nova" to "nova_flux_liner") else emptyMap()
            // Retain Nova's starting Flux Liner armor in the defensive scenario.
            // Assert its authored bootstrap source rather than charging its shop replacement price.
            assertEquals("nova_flux_liner", com.example.starborn.domain.session.GameBootstrap.defaultArmors["nova"])
            // 1,070 is a scripted battle-credit baseline, assuming no prior spending.
            // Purchased weapons cost 456 (defensive) or 432 + 456 (offensive).
            // Three medkits cost 180. Unspent money is carried, not spent mid-run.
            // Reward retention is assumed; this is still not a campaign-earned save.
            val purchaseCost = (if (defensive) 456 else 432 + 456) + 3 * 60
            val remainingCredits = 1070 - purchaseCost
            assertEquals(if (defensive) 434 else 2, remainingCredits)
            session.restore(session.state.value.copy(playerCredits = remainingCredits,
                inventory = (weapons.values + armor.values).associateWith { 1 } + ("medkit" to 3),
                equippedWeapons = weapons, equippedArmors = armor, unlockedWeapons = weapons.values.toSet()))
            if (passives) {
                val baselineVm = createCombat(session)
                val baselineStats = try {
                    requireNotNull(baselineVm.combatState).combatants.mapValues { it.value.combatant.stats }
                } finally { baselineVm.viewModelScope.cancel() }
                // Explicit main-route boss rewards before World 4, not per-member AP.
                val bosses = listOf("the_iron_warden", "the_beast", "administrator_boss")
                val earnedAp = bosses.sumOf { id -> assets.loadEnemies().single { it.id == id }.apReward ?: 0 }
                assertEquals(2, earnedAp)
                session.addAp(earnedAp)
                for (nodeId in listOf("nova_quiet_steps", "zeke_training_session")) {
                    val tree = assets.loadSkillTrees().single { tree -> tree.branches.values.flatten().any { it.id == nodeId } }
                    val node = tree.branches.values.flatten().single { it.id == nodeId }
                    val snapshot = session.state.value
                    val status = com.example.starborn.feature.exploration.skilltree.evaluateNodeStatus(
                        node, tree, snapshot.unlockedSkills, emptySet(), snapshot.playerAp)
                    assertTrue("Legal earned-AP purchase: $nodeId", status.canPurchase)
                    assertTrue(session.spendAp(node.costAp))
                    session.unlockSkill(nodeId)
                }
                assertEquals("AP is shared across the party", 0, session.state.value.playerAp)
                val upgradedVm = createCombat(session)
                try {
                    val actors = requireNotNull(upgradedVm.combatState).combatants
                    assertEquals(baselineStats.getValue("nova").speed + 5, actors.getValue("nova").combatant.stats.speed)
                    assertEquals(baselineStats.getValue("zeke").strength + 5, actors.getValue("zeke").combatant.stats.strength)
                } finally { upgradedVm.viewModelScope.cancel() }
            }
            if (accessory) {
                val earned = earnWorkshopLoftReward()
                val before = session.state.value
                val inventory = before.inventory.toMutableMap()
                earned.inventory.forEach { (id, qty) -> inventory[id] = (inventory[id] ?: 0) + qty }
                session.restore(before.copy(inventory = inventory,
                    completedMilestones = before.completedMilestones + earned.completedMilestones,
                    equippedItems = before.equippedItems + ("nova:accessory" to "precision_sight")))
                assertEquals("Optional loot does not cost credits", before.playerCredits, session.state.value.playerCredits)
            }
            val results = mutableListOf<SpendingResult>()
            // Loader is a calibration fight, not an authored World 4 encounter.
            for (enemy in listOf("faulted_loader", "slag_golem", "titan_walker_boss")) {
                val before = session.state.value
                val result = measureSpending(true, seed, session, enemy, true, defensive, expanded)
                assertNotEquals("$enemy defensive=$defensive seed=$seed result=$result", "timeout", result.outcome)
                assertTrue("Policy must execute earned skills", result.skillsUsed > 0)
                results += result
                if (result.outcome != "victory") break
                assertEquals(result.remainingHp.mapValues { it.value.coerceAtLeast(1) }, session.state.value.partyMemberHp)
                assertEquals(before.playerCredits + result.credits, session.state.value.playerCredits)
                if (accessory) {
                    assertEquals(1, session.state.value.inventory["precision_sight"])
                    assertEquals("precision_sight", session.state.value.equippedItems["nova:accessory"])
                }
                assertEquals("Inventory after $enemy seed=$seed passives=$passives result=$result", (before.inventory["medkit"] ?: 0) - result.medkits + result.medkitsLooted,
                    session.state.value.inventory["medkit"] ?: 0)
                if (camp && enemy == "slag_golem") {
                    val event = reader.readList<com.example.starborn.domain.model.GameEvent>("events.json")
                        .single { it.id == "w4_camp_forge_alcove" }
                    val catalog = reader.readList<Item>("items.json").associateBy { it.id }
                    val hooks = com.example.starborn.domain.event.EventHooks(
                        onRestParty = {
                            val snapshot = session.state.value
                            session.updatePartyVitals(assets.loadCharacters().filter { it.id in snapshot.partyMembers }
                                .associate { it.id to PartyHealth.maxHp(it, snapshot, catalog::get, assets.loadSkillNodes()) })
                        },
                        onGiveItem = { id, qty -> session.setInventory(session.state.value.inventory +
                            (id to ((session.state.value.inventory[id] ?: 0) + qty))) })
                    val manager = com.example.starborn.domain.event.EventManager(listOf(event), session, hooks)
                    val payload = com.example.starborn.domain.event.EventPayload.Action(event.id)
                    val suppliesBefore = session.state.value.inventory["painkillers"] ?: 0
                    manager.handleTrigger("player_action", payload)
                    assertEquals("REST must not create stabilizers", suppliesBefore, session.state.value.inventory.getOrDefault("painkillers", 0))
                    val recovered = session.state.value
                    manager.handleTrigger("player_action", payload)
                    assertEquals("Camp reward must not repeat", recovered, session.state.value)
                }
            }
            return results
        }
        for (seed in 1..5) {
            val passiveResults = run(seed, defensive = true, camp = true, expanded = true, passives = true)
            assertTrue(passiveResults.size >= 2)
            assertEquals(passiveResults, run(seed, defensive = true, camp = true, expanded = true, passives = true))
            println("EARNED_AP_CHAIN seed=$seed results=$passiveResults")
            val accessoryResults = run(seed, defensive = true, camp = true, expanded = true, passives = true, accessory = true)
            assertTrue(accessoryResults.size >= 2)
            assertEquals(accessoryResults, run(seed, defensive = true, camp = true, expanded = true, passives = true, accessory = true))
            println("EARNED_ACCESSORY_CHAIN seed=$seed results=$accessoryResults")
          for (defensive in listOf(false, true)) {
           for (camp in if (defensive) listOf(false, true) else listOf(false)) {
            for (expanded in if (camp) listOf(false, true) else listOf(false)) {
            val results = run(seed, defensive, camp, expanded)
            assertTrue("Calibration victory must exercise the next encounter", results.size >= 2)
            assertEquals(results, run(seed, defensive, camp, expanded))
            if (defensive) assertTrue("Support policy must execute support skills", results.sumOf { it.supportUsed } > 0)
            println("EQUIPPED_CHAIN defensive=$defensive camp=$camp expanded=$expanded seed=$seed results=$results")
            }
           }
          }
        }
    }

    @Test fun `seeded basic attack spending scenarios replay exactly`() {
        for (laterGame in listOf(false, true)) {
            for (seed in 1..5) {
                val first = measureSpending(laterGame, seed)
                assertEquals("Same seed and policy must reproduce spending", first, measureSpending(laterGame, seed))
                assertTrue(first.medkits in 0..3)
                assertNotEquals("Scenario must reach an outcome, not merely replay a stall", "timeout", first.outcome)
                println("SPENDING fixture=${if (laterGame) "world4_ungeared" else "opening"} seed=$seed result=$first replacementCost=${first.medkits * 60}")
            }
        }
    }

    @Test fun `BurgQuest exact curated combat fixtures resolve across seeds`() {
        val fixture = com.example.starborn.feature.mainmenu.BurgQuestDemo
        val leveling = LevelingManager(requireNotNull(assets.loadLevelingData()))
        for (id in listOf("burgfest_combat", "burgfest_boss")) {
            for (skills in listOf(false, true)) {
                val results = (1..10).map { seed ->
                    val state = fixture.curate(GameSessionState(), id, leveling.levelBounds(fixture.level(id)).first)
                    val result = measureSpending(true, seed, GameSessionStore().apply { restore(state) },
                        enemy = fixture.enemies(id).first(), skillAware = skills, defensive = true,
                        expanded = true, ownedSupplies = true, encounter = fixture.enemies(id))
                    println("BURGQUEST id=$id skills=$skills seed=$seed result=$result")
                    assertNotEquals("Booth encounter should not stall", "timeout", result.outcome)
                    result
                }
                if (skills) assertTrue("Prepared booth crew should reliably win: $id",
                    results.count { it.outcome == "victory" } >= 9)
            }
        }
    }

    private fun measureSpending(laterGame: Boolean, seed: Int, suppliedSession: GameSessionStore? = null,
                                enemy: String? = null, skillAware: Boolean = false,
                                defensive: Boolean = false, expanded: Boolean = false, ownedSupplies: Boolean = false,
                                avatarPolicy: Boolean = false, simulationTicks: Int = 960,
                                encounter: List<String>? = null): SpendingResult {
        val session = suppliedSession ?: if (laterGame) world4Session() else GameSessionStore().apply {
            restore(GameSessionState(worldId = "world_1", roomId = "workshop_yard",
                playerId = "nova", partyMembers = listOf("nova"), unlockedSkills = setOf("nova_arc_tether")))
        }
        // Supplied stock is not claimed as an earned campaign inventory.
        if (suppliedSession == null) session.setInventory(mapOf("medkit" to 3))
        val recoveryExperiment = enemy == "compliance_avatar" && avatarPolicy && System.getenv("AVATAR_RECOVERY") in setOf("1", "barrage")
        val vm = createCombat(session, encounter ?: listOf(enemy ?: if (laterGame) "titan_walker_boss" else "faulted_loader"), SeededCombatRandom(seed), recoveryExperiment)
        if (enemy == "compliance_avatar" && avatarPolicy && System.getenv("AVATAR_NO_REPEAT") == "1") {
            require(!recoveryExperiment) { "Compare candidate mechanisms separately" }
            require(assets.loadEnemies().single { it.id == "compliance_avatar" }.recoveryAfter.isEmpty()) {
                "Target-only historical experiment requires the pre-recovery Avatar definition"
            }
            val field = CombatViewModel::class.java.getDeclaredField("enemyAI").apply { isAccessible = true }
            val candidate = spy(field.get(vm) as CombatEnemyAI)
            doAnswer { invocation ->
                val state = invocation.getArgument<CombatState>(0)
                // Use executed/logged actions: AI also selects actions on turns later skipped by freeze.
                val previousTarget = state.log.asReversed().filterIsInstance<CombatLogEntry.ActionQueued>()
                    .filter { it.actorId == "compliance_avatar" }.mapNotNull {
                        when (val action = it.action) {
                            is CombatAction.BasicAttack -> action.targetId
                            is CombatAction.SkillUse -> action.targetIds.singleOrNull()
                            else -> null
                        }?.takeIf { id -> state.combatants[id]?.combatant?.side == CombatSide.PLAYER }
                    }.firstOrNull()
                val chosen = invocation.callRealMethod() as CombatAction
                val target = when (chosen) {
                    is CombatAction.BasicAttack -> chosen.targetId
                    is CombatAction.SkillUse -> chosen.targetIds.singleOrNull()
                    else -> null
                }
                val opponents = state.combatants.values.filter { it.isAlive && it.combatant.side == CombatSide.PLAYER }
                val alternative = opponents.filter { it.combatant.id != target }.maxByOrNull { it.hp }?.combatant?.id
                val finalTarget = if (target == previousTarget && alternative != null) alternative else target
                val result = if (target != null && opponents.any { it.combatant.id == target } && finalTarget != target) {
                    when (chosen) {
                        is CombatAction.BasicAttack -> chosen.copy(targetId = requireNotNull(finalTarget))
                        is CombatAction.SkillUse -> chosen.copy(targetIds = listOf(requireNotNull(finalTarget)))
                        else -> chosen
                    }
                } else chosen
                if (target != null && opponents.any { it.combatant.id == target }) {
                    invocation.getArgument<(String?) -> Unit>(3)(finalTarget)
                }
                result
            }.whenever(candidate).selectEnemyAction(any(), any(), anyOrNull(), any())
            field.set(vm, candidate)
        }
        val start = dispatcher.scheduler.currentTime
        var consumed = 0
        var skillsUsed = 0
        var supportUsed = 0
        var otherHeals = 0
        val extraSupplies = mutableMapOf<String, Int>()
        val pacing = System.getenv("FINALE_PACING") == "1" && enemy in setOf("ascended_vale", "ascended_god")
        val pacingTicks = linkedMapOf<String, Int>()
        fun reportPacing(outcome: String) {
            if (!pacing) return
            val state = requireNotNull(vm.combatState)
            val actions = state.log.filterIsInstance<CombatLogEntry.ActionQueued>()
            println("FINALE_PACING enemy=$enemy seed=$seed tactic=${System.getenv("FINALE_TACTIC") ?: "standard"} outcome=$outcome " +
                "sampleMs=${pacingTicks.mapValues { it.value * 250 }} " +
                "actions=${actions.groupingBy { it.actorId }.eachCount()} " +
                "recoveryActions=${actions.count { (it.action as? CombatAction.SkillUse)?.skillId == "gathering_silence" }} " +
                "skips=${state.log.filterIsInstance<CombatLogEntry.TurnSkipped>().groupingBy { "${it.actorId}:${it.reason}" }.eachCount()}")
        }
        val traceAvatar = enemy == "compliance_avatar" && avatarPolicy && System.getenv("AVATAR_TRACE") == "1"
        var previousTraceState = requireNotNull(vm.combatState)
        var previousTraceMeters = vm.atbMeters.value.toMap()
        val offensiveTactic = if (enemy in setOf("ascended_vale", "ascended_god")) System.getenv("FINALE_TACTIC") else null
        val earlyTriage = enemy == "compliance_avatar" && System.getenv("AVATAR_EARLY_TRIAGE") == "1"
        val traceFinale = System.getenv("FINALE_TRACE") == "1" && enemy in setOf("ascended_god", "compliance_avatar")
        if (traceFinale) println("FINAL_TRACE_START enemy=$enemy seed=$seed limitTicks=$simulationTicks inventory=${vm.inventory.value.map { it.item.id to it.quantity }} state=${vm.combatState}")
        try {
            if (defensive) assertTrue("Nova's armor must affect runtime defense",
                requireNotNull(vm.combatState).combatants.getValue("nova").combatant.stats.flatDamageReduction > 0)
            session.state.value.equippedWeapons.forEach { (id, weapon) ->
                assertEquals(weapon, requireNotNull(vm.combatState).combatants.getValue(id).combatant.weapon?.itemId)
            }
            session.state.value.partyMemberHp.forEach { (id, hp) ->
                val actor = requireNotNull(vm.combatState).combatants.getValue(id)
                val minHp = if (enemy == "ascended_god") 0 else 1
                assertEquals(hp.coerceIn(minHp, actor.combatant.stats.maxHp), actor.hp)
            }
            repeat(simulationTicks) {
                if (pacing) {
                    val bucket = when {
                        vm.lungeActorId.value != null || vm.missLungeActorId.value != null -> "animationPending"
                        vm.awaitingAction.value != null -> "playerInputPending"
                        else -> "otherRuntime"
                    }
                    pacingTicks[bucket] = (pacingTicks[bucket] ?: 0) + 1
                }
                dispatcher.scheduler.advanceTimeBy(250)
                dispatcher.scheduler.runCurrent()
                // Supply the presentation callback after one 250ms tick. The
                // headless harness has no Compose lunge animation to finish it.
                if (vm.lungeActorId.value != null) vm.onLungeFinished(vm.lungeToken.value)
                if (vm.missLungeActorId.value != null) vm.onMissLungeFinished(vm.missLungeToken.value)
                val state = requireNotNull(vm.combatState)
                if (traceAvatar) {
                    val newEntries = state.log.drop(previousTraceState.log.size)
                    val deaths = state.combatants.values.filter {
                        it.combatant.side == CombatSide.PLAYER && !it.isAlive &&
                            previousTraceState.combatants[it.combatant.id]?.isAlive == true
                    }.map { it.combatant.id }
                    if (newEntries.isNotEmpty() || deaths.isNotEmpty()) {
                        println("AVATAR_TICK seed=$seed ms=${dispatcher.scheduler.currentTime - start} " +
                            "deaths=$deaths beforeHp=${previousTraceState.combatants.mapValues { it.value.hp }} " +
                            "afterHp=${state.combatants.mapValues { it.value.hp }} beforeMeters=$previousTraceMeters " +
                            "afterMeters=${vm.atbMeters.value} awaiting=${vm.awaitingAction.value} " +
                            "supplies=${vm.inventory.value.filter { it.item.id in setOf("medkit", "medkit_i", "ration_pack") }.map { it.item.id to it.quantity }} entries=$newEntries")
                    }
                    previousTraceState = state
                    previousTraceMeters = vm.atbMeters.value.toMap()
                }
                if (state.outcome != null) {
                    reportPacing(if (state.outcome is CombatOutcome.Victory) "victory" else "defeat")
                    if (traceFinale) println("FINAL_TRACE_END enemy=$enemy seed=$seed limitTicks=$simulationTicks inventory=${vm.inventory.value.map { it.item.id to it.quantity }} state=$state")
                    if (enemy in listOf("compliance_avatar", "ascended_god") && seed == 1) {
                        println("AVATAR_ACTION_TRACE " + state.log.joinToString("\n"))
                    }
                    val victory = state.outcome as? CombatOutcome.Victory
                    return SpendingResult(if (victory != null) "victory" else "defeat", consumed,
                        victory?.rewards?.credits ?: 0, dispatcher.scheduler.currentTime - start,
                        state.combatants.filterValues { it.combatant.side == CombatSide.PLAYER }.mapValues { it.value.hp }, skillsUsed, supportUsed, otherHeals,
                        victory?.rewards?.drops.orEmpty().filter { it.itemId == "medkit" }.sumOf { it.quantity }, extraSupplies.toMap())
                }
                session.state.value.partyMembers.forEach { vm.selectReadyPlayer(it) }
                if (vm.awaitingAction.value != null) {
                    val wounded = state.combatants.values.filter {
                        it.combatant.side == CombatSide.PLAYER && it.isAlive &&
                            it.hp * 100L < it.combatant.stats.maxHp * (if (earlyTriage) 65L else 40L)
                    }.minByOrNull { it.hp.toDouble() / it.combatant.stats.maxHp }
                    val medkit = vm.inventory.value.firstOrNull { it.item.id == "medkit" && it.quantity > 0 }
                        ?: if (ownedSupplies) vm.inventory.value.firstOrNull { it.item.id in setOf("medkit", "medkit_i") && it.quantity > 0 } else null
                    val activeId = requireNotNull(vm.awaitingAction.value)
                    val active = state.combatants.getValue(activeId)
                    val partyHeal = if (ownedSupplies && state.combatants.values.count {
                        it.combatant.side == CombatSide.PLAYER && it.isAlive && it.combatant.stats.maxHp - it.hp >= 35
                    } >= 2) vm.inventory.value.firstOrNull { it.item.id == "ration_pack" && it.quantity > 0 } else null
                    val selfHeal = if (expanded && active.hp * 100L < active.combatant.stats.maxHp * 70L)
                        vm.inventory.value.firstOrNull { it.quantity > 0 && it.item.id == "painkillers" } else null
                    val supportId = when (activeId) {
                        "zeke" -> "zeke_bulwark_stance"
                        "orion" -> "orion_nano_repair"
                        else -> null
                    }
                    val statusId = if (activeId == "zeke") "guard" else "regen"
                    val support = if (defensive && active.statusEffects.none { it.id == statusId } &&
                        (activeId == "zeke" || active.hp * 100L < active.combatant.stats.maxHp * 80L)) {
                        vm.skillsForPlayer(activeId).firstOrNull { it.id == supportId && vm.canUseSkill(activeId, it) }
                    } else null
                    if (earlyTriage && wounded != null && medkit != null) {
                        val before = medkit.quantity
                        vm.useItem(medkit, wounded.combatant.id)
                        val used = before - (vm.inventory.value.firstOrNull { it.item.id == medkit.item.id }?.quantity ?: 0)
                        if (medkit.item.id == "medkit") consumed += used
                        else extraSupplies[medkit.item.id] = (extraSupplies[medkit.item.id] ?: 0) + used
                    } else if (partyHeal != null) {
                        val before = partyHeal.quantity
                        vm.useItem(partyHeal, activeId)
                        val used = before - (vm.inventory.value.firstOrNull { it.item.id == "ration_pack" }?.quantity ?: 0)
                        extraSupplies["ration_pack"] = (extraSupplies["ration_pack"] ?: 0) + used
                    } else if (selfHeal != null && (wounded == null || medkit == null)) {
                        val before = selfHeal.quantity
                        vm.useItem(selfHeal, activeId)
                        otherHeals += before - (vm.inventory.value.firstOrNull { it.item.id == "painkillers" }?.quantity ?: 0)
                    } else if (support != null && (wounded == null || medkit == null)) {
                        if (vm.targetRequirementFor(support) == com.example.starborn.feature.combat.viewmodel.TargetRequirement.NONE) {
                            // Exercise production target resolution, never a test-only override.
                            vm.useSkill(support)
                        }
                        else vm.useSkill(support, listOf(activeId))
                        skillsUsed++
                        supportUsed++
                    } else if (wounded != null && medkit != null) {
                        val before = medkit.quantity
                        vm.useItem(medkit, wounded.combatant.id)
                        val after = vm.inventory.value.firstOrNull { it.item.id == medkit.item.id }?.quantity ?: 0
                        if (medkit.item.id == "medkit") consumed += before - after
                        else extraSupplies[medkit.item.id] = (extraSupplies[medkit.item.id] ?: 0) + before - after
                    } else {
                        val target = state.combatants.values.firstOrNull { it.combatant.side == CombatSide.ENEMY && it.isAlive }
                        if (target != null) {
                            val actor = requireNotNull(vm.awaitingAction.value)
                            // Source/shock beat physical here; avoid burn against Foundry
                            // resistance. Only currently unlocked and usable skills qualify.
                            val priorities = if (avatarPolicy && offensiveTactic == "standard_no_venom") listOf(
                                "nova_cryo_vent", "nova_hydraulic_kick", "zeke_overload_fists", "nova_arc_tether",
                                "zeke_shatter_blow", "gh0st_headshot", "orion_prism_lance")
                            else if (avatarPolicy && offensiveTactic == "direct_venom") listOf(
                                "gh0st_venom_edge", "nova_arc_tether", "zeke_shatter_blow", "gh0st_headshot", "orion_prism_lance")
                            else if (avatarPolicy && offensiveTactic == "direct") listOf(
                                "nova_arc_tether", "zeke_shatter_blow", "gh0st_headshot", "orion_prism_lance")
                            else if (avatarPolicy && offensiveTactic == "control") listOf(
                                "gh0st_system_crash", "nova_cryo_vent", "zeke_overload_fists", "orion_prism_lance",
                                "nova_arc_tether", "zeke_shatter_blow", "gh0st_headshot")
                            else if (avatarPolicy) listOf("nova_cryo_vent", "nova_hydraulic_kick",
                                "zeke_overload_fists", "gh0st_venom_edge", "nova_arc_tether", "zeke_shatter_blow",
                                "gh0st_headshot", "orion_prism_lance") else if (expanded) listOf("zeke_overload_fists", "gh0st_system_crash",
                                "nova_arc_tether", "gh0st_venom_edge", "orion_prism_lance", "zeke_shatter_blow", "gh0st_headshot")
                                else listOf("nova_arc_tether", "zeke_shatter_blow", "orion_prism_lance", "gh0st_headshot")
                            val skill = if (skillAware) vm.skillsForPlayer(actor).sortedBy { priorities.indexOf(it.id).let { rank -> if (rank < 0) Int.MAX_VALUE else rank } }.firstOrNull {
                                it.id in priorities &&
                                    vm.canUseSkill(actor, it)
                            } else null
                            if (skill != null) {
                                vm.useSkill(skill, if (vm.targetRequirementFor(skill) == com.example.starborn.feature.combat.viewmodel.TargetRequirement.ENEMY) listOf(target.combatant.id) else null)
                                skillsUsed++
                            } else vm.playerAttack(target.combatant.id)
                        }
                    }
                }
            }
            reportPacing("timeout")
            println("TIMEOUT_STATE seed=$seed inventory=${vm.inventory.value.map { it.item.id to it.quantity }} " + vm.combatState)
            println("TIMEOUT enemy=$enemy pauses=" + CombatViewModel::class.java.getDeclaredField("atbAnimationPauses").apply { isAccessible = true }.get(vm) +
                " lunge=${vm.lungeActorId.value} miss=${vm.missLungeActorId.value} awaiting=${vm.awaitingAction.value} round=${vm.combatState?.round}")
            return SpendingResult("timeout", consumed, 0, dispatcher.scheduler.currentTime - start,
                requireNotNull(vm.combatState).combatants.filterValues { it.combatant.side == CombatSide.PLAYER }.mapValues { it.value.hp },
                skillsUsed, supportUsed, otherHeals, extraSupplies = extraSupplies.toMap())
        } finally { vm.viewModelScope.cancel(); dispatcher.scheduler.runCurrent() }
    }

    @Test fun equippedGearModsReachTheCombatantFromARealLoadout() {
        val weapon = "nova_shift_breaker"
        val armor = "nova_flux_liner"
        val inventory = listOf(weapon, armor, "cryo_bypass", "relic_mod_graviton_matrix", "astral_weave_mod", "catalytic_trigger")
            .associateWith { 1 }
        val store = GameSessionStore().apply {
            restore(GameSessionState(
                worldId = "world_1", roomId = "workshop_yard", playerId = "nova", partyMembers = listOf("nova"),
                equippedWeapons = mapOf("nova" to weapon), equippedArmors = mapOf("nova" to armor),
                equippedItems = mapOf("nova:weapon_mod1" to "cryo_bypass", "nova:weapon_mod2" to "catalytic_trigger",
                    "nova:armor_mod1" to "relic_mod_graviton_matrix", "nova:armor_mod2" to "astral_weave_mod"),
                completedMilestones = setOf("ms_w1_mq01_complete", "ms_w1_mq03_complete", "ms_w2_mq03_complete", "ms_w3_mq12_complete"),
                inventory = inventory
            ))
        }
        val combat = createCombat(store)
        try {
            val nova = requireNotNull(combat.combatState).combatants.getValue("nova").combatant
            assertEquals("shock", nova.weapon?.attack?.element)
            assertEquals(setOf(ModPassives.CRYO_BYPASS, ModPassives.CATALYTIC_TRIGGER, ModPassives.GRAVITON_MATRIX, ModPassives.ASTRAL_WEAVE),
                nova.modPassives.keys)
        } finally { combat.viewModelScope.cancel() }
    }

    private fun createCombat(initialSession: GameSessionStore? = null,
                             enemyIds: List<String> = listOf("faulted_loader"),
                             random: CombatRandom = DefaultCombatRandom,
                             avatarRecovery: Boolean = false, tutorialsEnabled: Boolean = false): CombatViewModel {
        val finaleNoStagger = enemyIds == listOf("ascended_god") && System.getenv("FINALE_NO_STAGGER") == "1"
        val combatAssets = if (avatarRecovery || finaleNoStagger) spy(assets) else assets
        if (finaleNoStagger) {
            val skills = assets.loadSkills().map { skill ->
                if (skill.id == "reality_break") skill.copy(statusApplications = skill.statusApplications.orEmpty() - "stagger") else skill
            }
            doReturn(skills).whenever(combatAssets).loadSkills()
        }
        if (avatarRecovery) combatAssets.also { fixture ->
            val enemies = assets.loadEnemies().map { enemy ->
                if (enemy.id != "compliance_avatar") enemy else enemy.copy(
                    abilities = enemy.abilities + "gathering_silence",
                    recoveryAfter = (if (System.getenv("AVATAR_RECOVERY") == "barrage") listOf("missile_barrage")
                        else listOf("missile_barrage", "seismic_stomp", "roar_of_the_source"))
                        .associateWith { "gathering_silence" })
            }
            doReturn(enemies).whenever(fixture).loadEnemies()
        }
        val items = reader.readList<Item>("items.json").associateBy { it.id }
        check(items.isNotEmpty())
        val catalog = object : ItemCatalog {
            override fun load() = Unit
            override fun findItem(idOrAlias: String): Item? = items[idOrAlias]
        }
        val session = initialSession ?: GameSessionStore().apply {
            restore(GameSessionState(worldId = "world_1", roomId = "workshop_yard",
                playerId = "nova", partyMembers = listOf("nova"),
                unlockedSkills = setOf("nova_arc_tether")))
        }
        val registry = StatusRegistry(assets.loadStatuses())
        val themes = mock<ThemeRepository> {
            on { getTheme(any()) } doReturn null
            on { getStyle(any()) } doReturn null
        }
        return CombatViewModel(
            worldAssets = combatAssets, combatEngine = CombatEngine(statusRegistry = registry),
            statusRegistry = registry, sessionStore = session,
            inventoryService = InventoryService(catalog).apply { loadItems(); restore(session.state.value.inventory) }, itemCatalog = catalog,
            levelingManager = LevelingManager(requireNotNull(assets.loadLevelingData())),
            progressionData = requireNotNull(assets.loadProgressionData()),
            audioRouter = AudioRouter(AudioBindings()), themeRepository = themes,
            environmentThemeManager = EnvironmentThemeManager(themes),
            encounterCoordinator = EncounterCoordinator(), enemyIds = enemyIds,
            tutorialsEnabled = tutorialsEnabled, elapsedRealtime = { dispatcher.scheduler.currentTime }, random = random
        )
    }
}
