package com.example.starborn.domain.combat

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.data.assets.ItemAssetDataSource
import com.example.starborn.data.repository.ItemRepository
import com.example.starborn.domain.inventory.InventoryService
import org.junit.Assert.*
import org.junit.Test

class SnackAbilityContractTest {
    private val catalog = ItemRepository(ItemAssetDataSource(AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance))).apply { load() }
    private val registry = StatusRegistry(emptyList())
    private val player = Combatant("player", "Player", CombatSide.PLAYER, StatBlock(10000, 20, 10, 8, 10, 5, 12),
        weapon = CombatWeapon("blade", "Blade", "sword", WeaponAttack.SingleTarget()))
    private val enemy = Combatant("enemy", "Enemy", CombatSide.ENEMY, StatBlock(10000, 1, 8, 2, 2, 2, 10))

    @Test fun refreshedBuffLogReportsTheRetainedDurationAndNewAmount() {
        val engine = CombatEngine(statusRegistry = registry)
        var state = engine.beginEncounter(CombatSetup(listOf(player), listOf(enemy)))
        state = engine.applyBuffs(state, "player", listOf(com.example.starborn.domain.model.BuffEffect("accuracy", 8, 4)))
        state = engine.applyBuffs(state, "player", listOf(com.example.starborn.domain.model.BuffEffect("accuracy", -6, 1)))
        val entry = state.log.filterIsInstance<CombatLogEntry.StatusApplied>().last()
        assertEquals(4, entry.remainingTurns)
        assertEquals(-6, entry.stacks)
        assertEquals("Accuracy -6% (4 turns for this character)", CombatClarity.statusAppliedLabel(entry))
    }

    @Test fun snackBuffsSurviveActivationAndEnemyTurnsAndExpireAfterTheAdvertisedPersonalTurns() {
        for ((id, duration) in listOf("comet_gummies" to 4, "pulse_citrus" to 3, "mineral_trail_mix" to 2)) {
            val inventory = InventoryService(catalog).apply { loadItems(); addItem(id) }
            val engine = CombatEngine(statusRegistry = registry, random = kotlin.random.Random(1))
            val processor = CombatActionProcessor(engine, registry, { null }, inventory::useItem, catalog::findItem, random = SeededCombatRandom(1))
            var state = engine.beginEncounter(CombatSetup(listOf(player), listOf(enemy)))
            state = processor.execute(state, CombatAction.SnackUse("player", id)) { CombatReward() }
            val applied = state.log.filterIsInstance<CombatLogEntry.StatusApplied>()
            assertTrue(applied.isNotEmpty())
            assertTrue(applied.all { it.remainingTurns == duration })
            assertTrue(state.combatants.getValue("player").buffs.all { it.remainingTurns == duration })
            assertEquals(5, state.combatants.getValue("player").snackCooldown)
            assertEquals(state, processor.execute(state, CombatAction.SnackUse("player", id)) { CombatReward() })
            repeat(duration) { turn ->
                state = processor.execute(state, CombatAction.BasicAttack("enemy", "player")) { CombatReward() }
                assertEquals(duration - turn, state.combatants.getValue("player").buffs.first().remainingTurns)
                state = processor.execute(state, CombatAction.BasicAttack("player", "enemy")) { CombatReward() }
            }
            assertTrue(state.combatants.getValue("player").buffs.isEmpty())
            repeat(5 - duration) { state = processor.execute(state, CombatAction.BasicAttack("player", "enemy")) { CombatReward() } }
            assertEquals(0, state.combatants.getValue("player").snackCooldown)
            state = processor.execute(state, CombatAction.SnackUse("player", id)) { CombatReward() }
            assertTrue(state.combatants.getValue("player").buffs.isNotEmpty())
            assertEquals(1, inventory.snapshot()[id])
        }
    }

    @Test fun craftedStabilizerSnacksHealAndApplyBuffsInSingleAction() {
        for (id in listOf("mineral_trail_mix", "pulse_citrus", "comet_gummies", "rattle_pepper", "mindfruit_slice")) {
            val item = requireNotNull(catalog.findItem(id))
            assertTrue("$id must be unsellable", item.unsellable)
            val expectedHeal = requireNotNull(item.effect?.restoreHp)
            assertTrue("$id should restore self HP on activation", expectedHeal >= 35)
            val inventory = InventoryService(catalog).apply { loadItems(); addItem(id) }
            val engine = CombatEngine(statusRegistry = registry, random = kotlin.random.Random(1))
            val processor = CombatActionProcessor(engine, registry, { null }, inventory::useItem, catalog::findItem, random = SeededCombatRandom(1))
            val base = engine.beginEncounter(CombatSetup(listOf(player), listOf(enemy)))
            val wounded = base.copy(combatants = base.combatants + ("player" to base.combatants.getValue("player").copy(hp = 100)))
            val resolved = processor.execute(wounded, CombatAction.SnackUse("player", id)) { CombatReward() }
            val updated = resolved.combatants.getValue("player")
            assertEquals("$id should heal self on activation", 100 + expectedHeal, updated.hp)
            assertTrue("$id should also apply its combat buffs", updated.buffs.isNotEmpty())
        }
    }

    @Test fun cometCritBuffIncreasesNormalWeaponCritsAcrossMatchedSeeds() {
        val effects = requireNotNull(catalog.findItem("comet_gummies")?.effect?.buffs)
        fun crits(buffed: Boolean): Int = (0..199).count { seed ->
            val engine = CombatEngine(statusRegistry = registry, random = kotlin.random.Random(seed))
            val processor = CombatActionProcessor(engine, registry, { null }, random = SeededCombatRandom(seed))
            var state = engine.beginEncounter(CombatSetup(listOf(player), listOf(enemy)))
            if (buffed) state = engine.applyBuffs(state, "player", effects)
            val resolved = processor.execute(state, CombatAction.BasicAttack("player", "enemy")) { CombatReward() }
            resolved.log.filterIsInstance<CombatLogEntry.Damage>().any { it.sourceId == "player" && it.critical }
        }
        assertTrue("Comet's crit stat must affect eligible weapon attacks", crits(true) >= crits(false) + 30)
    }
}
