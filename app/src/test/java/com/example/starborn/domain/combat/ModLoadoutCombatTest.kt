package com.example.starborn.domain.combat

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.data.assets.CraftingAssetDataSource
import com.example.starborn.data.assets.WorldAssetDataSource
import com.example.starborn.domain.crafting.CraftingOutcome
import com.example.starborn.domain.crafting.CraftingService
import com.example.starborn.domain.inventory.InventoryService
import com.example.starborn.domain.inventory.ItemCatalog
import com.example.starborn.domain.inventory.ModEquipmentRules
import com.example.starborn.domain.model.Item
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.domain.session.GameSessionStore
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.roundToInt

class ModLoadoutCombatTest {
    private val reader = AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance)
    private val assets = WorldAssetDataSource(reader)
    private val items = reader.readList<Item>("items.json").associateBy { it.id }
    private val skills = assets.loadSkills().associateBy { it.id }
    private val players = assets.loadCharacters().associateBy { it.id }
    private val registry = StatusRegistry(assets.loadStatuses())
    private val engine = CombatEngine(statusRegistry = registry)
    private val store = GameSessionStore()
    private val inventory = InventoryService(object : ItemCatalog {
        override fun load() = Unit
        override fun findItem(idOrAlias: String) = items[idOrAlias]
    })
    private val crafting = CraftingService(
        CraftingAssetDataSource(reader), inventory, store, { players }, assets::loadSkillNodes, registry
    )
    private val nova = players.getValue("nova")
    private val armor = items.getValue("nova_flux_liner")
    private val loadout = GameSessionState(
        playerId = "nova",
        partyMembers = listOf("nova"),
        equippedWeapons = mapOf("nova" to "nova_laser_blaster"),
        equippedArmors = mapOf("nova" to armor.id),
        inventory = listOf(armor.id, "nova_laser_blaster", "nova_shift_breaker", "coil_synchronizer",
            "cyano_coolant_injector", "relic_mod_biolum_focus").associateWith { 1 },
        completedMilestones = setOf("ms_w1_mq01_complete", "ms_w1_mq03_complete", "ms_w2_mq03_complete", "ms_w3_mq12_complete")
    )

    @Test
    fun neutralWeaponCanDealShockAndProcCorrosionFromSeparateMods() {
        val state = loadout.copy(equippedItems = mapOf("nova:weapon_mod1" to "coil_synchronizer"))
        store.restore(state)
        val preview = crafting.equipmentComparison("mod_corrosive_rounds").single { it.target.slotId == "weapon_mod2" }
        assertEquals(listOf(
            "Weapon damage · Shock · Coil Synchronizer",
            "On hit · None → Erosion 25% · Corrosive Rounds"
        ), preview.effectLines)
        val eq = state.equippedItems + ("nova:weapon_mod2" to "mod_corrosive_rounds")
        val effects = effects(state.copy(equippedItems = eq))
        val hit = execute(encounter(WeaponAttack.SingleTarget(element = effects.element!!.id), effects.status!!.id, 25.0),
            CombatAction.BasicAttack("nova", "a"), 10.0, 90.0, 10.0)
        assertEquals("shock", hit.damageFor("a").element)
        assertTrue(hit.hasStatus("a", "erosion"))
        assertEquals(8, hit.combatants.getValue("a").statusEffects.first { it.id == "erosion" }.potency)
    }

    @Test
    fun signatureTakesPriorityAndASecondSlotCanWinStatusWithoutWinningElement() {
        val mods = mapOf("nova:weapon_mod1" to "cyano_coolant_injector", "nova:weapon_mod2" to "relic_mod_biolum_focus")
        val neutral = effects(loadout.copy(equippedItems = mods))
        assertEquals("freeze", neutral.element?.id)
        assertEquals("shock", neutral.status?.id)
        assertEquals("weapon_mod2", neutral.status?.source?.slot)
        val signature = loadout.copy(equippedWeapons = mapOf("nova" to "nova_shift_breaker"), equippedItems = mods)
        val signatureEffects = effects(signature)
        assertEquals("Shock · Shift-Breaker", signatureEffects.elementLabel())
        assertEquals(35.0, signatureEffects.status!!.chance, 0.0)
        assertNull(signatureEffects.status?.source?.slot)
        store.restore(signature)
        val preview = crafting.equipmentComparison("mod_corrosive_rounds").single { it.target.slotId == "weapon_mod2" }
        assertEquals("On hit · Short 35% · Shift-Breaker", preview.effectLines.last())
        assertTrue(preview.overrideNote.orEmpty().contains("takes priority"))
        assertEquals("On hit · Short 35% · Shift-Breaker → Short 25% · Bioluminescent Focus",
            crafting.weaponLoadoutEffects("nova", "nova_laser_blaster").last())
    }

    @Test
    fun movingAnExistingModBetweenSlotsShowsTheActualReplacementAndNewElement() {
        store.restore(loadout.copy(equippedItems = mapOf(
            "nova:weapon_mod1" to "cyano_coolant_injector", "nova:weapon_mod2" to "coil_synchronizer"
        )))
        val preview = crafting.equipmentComparison("coil_synchronizer").single { it.target.slotId == "weapon_mod1" }
        assertEquals("nova:weapon_mod2", preview.movingFrom?.key)
        assertEquals("Cyano-Coolant Injector", preview.equippedItemName)
        assertEquals(-4, preview.statDeltas["focus"])
        assertEquals(listOf(
            "Weapon damage · Freeze · Cyano-Coolant Injector → Shock · Coil Synchronizer",
            "On hit · Frozen 20% · Cyano-Coolant Injector → None"
        ), preview.effectLines)
        assertEquals("coil_synchronizer", store.state.value.equippedItems["nova:weapon_mod2"])
    }

    @Test
    fun cryoVentKeepsItsElementAndOnlyAPhysicalFollowUpUsesBrittle() {
        fun kick(weaponElement: String?, brittle: Boolean): CombatLogEntry.Damage {
            val start = encounter(WeaponAttack.SingleTarget(element = weaponElement))
            val ready = if (brittle) {
                val vent = execute(start.withPips("nova", 1), CombatAction.SkillUse("nova", "nova_cryo_vent", listOf("a")), 90.0)
                assertEquals("freeze", vent.damageFor("a").element)
                assertTrue(vent.hasStatus("a", "brittle"))
                vent
            } else start
            return execute(ready.withPips("nova", 1), CombatAction.SkillUse("nova", "nova_hydraulic_kick", listOf("a")), 90.0).damageFor("a")
        }
        val physical = kick(null, false)
        assertEquals("physical", physical.element)
        assertEquals((physical.amount * 1.5).roundToInt(), kick(null, true).amount)
        assertEquals("shock", kick("shock", true).element)
        assertEquals(kick("shock", false).amount, kick("shock", true).amount)
        val kick = skills.getValue("nova_hydraulic_kick")
        assertEquals("Physical damage", CombatElements.skillLabel(kick, null))
        assertEquals("Shock damage · Weapon element", CombatElements.skillLabel(kick, "shock"))

        val shatter = skills.getValue("zeke_shatter_blow")
        assertTrue(CombatElements.skillDescription(shatter, "shock").contains("deals Shock damage and applies Discord"))
        assertEquals(shatter.description, CombatElements.skillDescription(shatter, "physical"))
        val vent = skills.getValue("nova_cryo_vent")
        assertEquals(vent.description, CombatElements.skillDescription(vent, "shock"))
    }

    @Test
    fun freezeAndShortCheckEachSpreadOrChargedTarget() {
        for ((status, canonical) in listOf("freeze" to "freeze", "shock" to "short")) {
            val single = execute(encounter(WeaponAttack.SingleTarget(), status, 25.0),
                CombatAction.BasicAttack("nova", "a"), 10.0, 90.0, 10.0)
            assertTrue(single.hasStatus("a", canonical))
            assertFalse(single.hasStatus("b", canonical))

            val spread = execute(encounter(WeaponAttack.AllEnemies(), status, 25.0),
                CombatAction.BasicAttack("nova", "a"), 10.0, 90.0, 10.0, 10.0, 90.0, 80.0)
            assertTrue(spread.hasStatus("a", canonical))
            assertFalse(spread.hasStatus("b", canonical))
            val denied = execute(spread, CombatAction.BasicAttack("a", "nova"))
            assertTrue(denied.log.drop(spread.log.size).any {
                it is CombatLogEntry.TurnSkipped && it.actorId == "a"
            })

            val charged = encounter(WeaponAttack.ChargedSplash(chargeTurns = 1), status, 25.0)
            val action = CombatAction.BasicAttack("nova", "a")
            val primed = execute(charged, action)
            assertTrue(primed.log.none { it is CombatLogEntry.Damage })
            val fired = execute(primed, action, 10.0, 80.0)
            assertTrue(fired.hasStatus("a", canonical))
            assertFalse(fired.hasStatus("b", canonical))
            assertFalse(fired.damageFor("a").critical)
            assertTrue(fired.damageFor("a").amount > fired.damageFor("b").amount)
        }
    }

    @Test
    fun weaponStatusFromSkillsRequiresDamageAndRollsForEachTarget() {
        val action = CombatAction.SkillUse("nova", "nova_pulse_grenade", listOf("a", "b"))
        val ready = encounter(WeaponAttack.SingleTarget(), "shock", 25.0, evasiveEnemies = true)
        val resolved = execute(ready.withPips("nova", 1), action, 99.0, 10.0, 90.0, 10.0)
        assertEquals("miss", resolved.damageFor("a").element)
        assertFalse(resolved.hasStatus("a", "short"))
        assertTrue(resolved.hasStatus("b", "short"))

        // Both hits land, then only the first of two payload rolls succeeds.
        val bothHit = execute(encounter(WeaponAttack.SingleTarget(), "freeze", 20.0).withPips("nova", 1),
            action, 90.0, 90.0, 10.0, 90.0)
        assertTrue(bothHit.hasStatus("a", "freeze"))
        assertFalse(bothHit.hasStatus("b", "freeze"))
    }

    @Test
    fun invulnerabilityBlocksPayloadsAndCounterLensReflectsSingleTargetEnergy() {
        fun fight(attack: WeaponAttack, status: String): CombatState {
            val ready = encounter(attack, "shock", 100.0)
            val protected = ready.combatants.getValue("a").copy(statusEffects = listOf(StatusEffect(status, 2)))
            return execute(ready.copy(combatants = ready.combatants + ("a" to protected)),
                CombatAction.BasicAttack("nova", "a"), 10.0, 90.0)
        }
        val blocked = fight(WeaponAttack.SingleTarget(), "invulnerable")
        assertEquals(0, blocked.damageFor("a").amount)
        assertFalse(blocked.hasStatus("a", "short"))
        val physical = fight(WeaponAttack.SingleTarget(), "ring_guard")
        assertEquals(1000, physical.combatants.getValue("nova").hp)
        val shock = fight(WeaponAttack.SingleTarget(element = "shock"), "ring_guard")
        assertTrue(shock.combatants.getValue("nova").hp < 1000)
        val spread = fight(WeaponAttack.AllEnemies(element = "shock"), "ring_guard")
        assertEquals(1000, spread.combatants.getValue("nova").hp)
    }

    @Test
    fun armorProjectionMatchesHealthMitigationAndBreakInCombat() {
        store.restore(loadout)
        val orbitalId = "orbital_deflector_mod"
        val gravitonId = "relic_mod_graviton_matrix"
        val orbital = crafting.equipmentComparison(orbitalId).single { it.target.slotId == "armor_mod1" }
        val graviton = crafting.equipmentComparison(gravitonId).single { it.target.slotId == "armor_mod1" }
        assertEquals(mapOf("max_hp" to 60, "flat_defense" to 9, "vitality" to 6), orbital.statDeltas)
        assertEquals(mapOf("max_hp" to 115, "vitality" to 6, "stability" to 5), graviton.statDeltas)
        fun stats(id: String) = PartyCombatStats.resolve(nova,
            loadout.copy(equippedItems = mapOf("nova:armor_mod1" to id)), items::get, emptyMap())
        val deflector = stats(orbitalId)
        val matrix = stats(gravitonId)
        assertEquals(55, matrix.maxHp - deflector.maxHp)

        fun receive(stats: StatBlock, strength: Int, hits: Int): CombatState {
            val nova = Combatant("nova", "Nova", CombatSide.PLAYER, stats, brokenTurns = 1)
            val enemy = Combatant("a", "A", CombatSide.ENEMY, StatBlock(1000, strength, 0, 0, 0, 0, 10))
            var state = engine.beginEncounter(CombatSetup(listOf(nova), listOf(enemy)))
            repeat(hits) { state = execute(state, CombatAction.BasicAttack("a", "nova"), 10.0, 90.0) }
            return state
        }
        val chipA = receive(deflector, 12, 6)
        val chipB = receive(matrix, 12, 6)
        assertEquals(0, chipA.log.filterIsInstance<CombatLogEntry.Damage>().sumOf { it.amount })
        assertEquals(48, chipB.log.filterIsInstance<CombatLogEntry.Damage>().sumOf { it.amount })
        val heavyA = receive(deflector, 62, 1)
        val heavyB = receive(matrix, 62, 1)
        assertEquals(46, heavyB.combatants.getValue("nova").hp - heavyA.combatants.getValue("nova").hp)
        assertEquals(0, heavyA.combatants.getValue("nova").breakTurns)
        assertTrue(heavyB.combatants.getValue("nova").breakTurns > 0)
        assertEquals(5, matrix.stability - deflector.stability)
    }

    @Test
    fun gripAddsTwoCritPointsAndKeepsItsBaseDamagePhysicalAtTheAccuracyCap() {
        store.restore(loadout.copy(equippedArmors = emptyMap()))
        val early = crafting.equipmentComparison("ergonomic_grip").single { it.target.slotId == "weapon_mod1" }
        assertEquals("Accuracy 96.2% → 98.2%", early.rateDeltas.getValue("Accuracy").label("Accuracy"))
        assertEquals(2.0, early.rateDeltas.getValue("Crit").delta, 0.001)
        assertEquals(listOf("Weapon damage · Physical"), early.effectLines)
        store.setPartyMemberLevel("nova", 12)
        assertTrue(store.setEquippedWeapon("nova", "nova_shift_breaker"))
        val later = crafting.equipmentComparison("ergonomic_grip").single { it.target.slotId == "weapon_mod1" }
        assertTrue(later.accuracyCapped)
        assertEquals(2.0, later.rateDeltas.getValue("Crit").delta, 0.001)
    }

    @Test
    fun prototypeWeaponModsCraftAndPreviewTheirPassiveInTheCorrectSlot() {
        store.restore(loadout)
        for (id in listOf("cryo_bypass", "catalytic_trigger")) {
            val recipe = crafting.tinkeringRecipes.single { it.result == id }
            inventory.restore(store.state.value.inventory + crafting.ingredientsFor(recipe))
            assertTrue(crafting.craftTinkering(recipe.id) is CraftingOutcome.Success)
            assertTrue(inventory.hasItem(id))
            val previews = crafting.equipmentComparison(id)
            val passive = requireNotNull(items.getValue(id).equipment?.passiveText)
            assertTrue(previews.single { it.target.slotId == "weapon_mod1" }.effectLines.any { it.endsWith(passive) })
            assertNotNull(previews.single { it.target.slotId == "armor_mod1" }.blockedReason)
        }
    }

    private fun effects(state: GameSessionState) = ModEquipmentRules.weaponEffects(
        ModEquipmentRules.equippedWeapon("nova", state.equippedWeapons, items::get), "nova", state.equippedItems, items::get
    )

    private fun encounter(
        attack: WeaponAttack,
        status: String? = null,
        chance: Double = 0.0,
        evasiveEnemies: Boolean = false
    ): CombatState {
        val player = Combatant("nova", "Nova", CombatSide.PLAYER, StatBlock(1000, 20, 0, 20, 0, 0, 20),
            weapon = CombatWeapon("weapon", "Weapon", "pistol", attack, statusOnHit = status, statusChance = chance))
        val enemies = listOf("a", "b").map {
            Combatant(it, it, CombatSide.ENEMY, StatBlock(5000, 0, 0, 0, 0, 0, 10, stability = 5000,
                evasionBonus = if (evasiveEnemies) 20.0 else 0.0))
        }
        return engine.beginEncounter(CombatSetup(listOf(player), enemies))
    }

    private fun execute(state: CombatState, action: CombatAction, vararg rolls: Double): CombatState {
        val queued = ArrayDeque(rolls.toList())
        val random = object : CombatRandom {
            override fun nextDouble(from: Double, until: Double) = queued.removeFirstOrNull() ?: 90.0
            override fun nextInt(from: Int, until: Int) = from
        }
        return CombatActionProcessor(engine, registry, skills::get, random = random,
            explicitStatusSkillIds = setOf("nova_cryo_vent")).execute(state, action) { CombatReward() }
    }

    private fun CombatState.damageFor(id: String) = log.filterIsInstance<CombatLogEntry.Damage>().last { it.targetId == id }
    private fun CombatState.hasStatus(id: String, status: String) = combatants.getValue(id).statusEffects.any { it.id == status }
}
