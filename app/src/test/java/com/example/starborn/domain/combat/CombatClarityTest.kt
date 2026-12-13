package com.example.starborn.domain.combat

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.data.assets.ItemAssetDataSource
import com.example.starborn.data.repository.ItemRepository
import com.example.starborn.domain.model.BuffEffect
import org.junit.Assert.*
import org.junit.Test

class CombatClarityTest {
    @Test fun combatLogDistinguishesBuffAmountsFromStatusStacks() {
        assertEquals("Accuracy +8% (4 turns for this character)", CombatClarity.statusAppliedLabel(
            CombatLogEntry.StatusApplied(1, "nova", "buff_accuracy", 8, 4)))
        assertEquals("Weapon crit chance +30% (1 turn for this character)", CombatClarity.statusAppliedLabel(
            CombatLogEntry.StatusApplied(1, "nova", "buff_crit_rate", 30, 1)))
        assertEquals("Defense -6", CombatClarity.statusAppliedLabel(
            CombatLogEntry.StatusApplied(1, "nova", "buff_defense", -6)))
        assertEquals("Poison (3 stacks)", CombatClarity.statusAppliedLabel(
            CombatLogEntry.StatusApplied(1, "nova", "poison", 3), "Poison"))
        assertEquals("Weapon crit chance", CombatClarity.statusName("buff_crit_rate"))
    }

    private val items = ItemRepository(ItemAssetDataSource(AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance))).apply { load() }

    @Test fun equippedAbilitiesExplainActualEffectsCostScopeAndRemainingCooldown() {
        val comet = CombatClarity.snackPreview(items.findItem("comet_gummies"), 3)
        assertTrue(comet.contains("Weapon crit chance +30%"))
        assertTrue(comet.contains("4 turns for this character"))
        assertTrue(comet.contains("Ready in 3 turns for this character"))
        assertTrue(comet.contains("Spends one action"))
        assertTrue(comet.contains("not consumed"))
        assertTrue(comet.contains("skills use their own crit rules"))
        val healing = CombatClarity.snackPreview(items.findItem("stellar_scone"), 0)
        assertTrue(healing.contains("Restores 85 HP"))
        assertTrue(healing.contains("Target: self"))
        assertFalse(healing.contains("Weapon crit"))
        val pulse = CombatClarity.snackPreview(items.findItem("pulse_citrus"), 0)
        assertTrue(pulse.contains("Speed +16"))
        assertTrue(pulse.contains("3 turns for this character"))
        assertTrue(CombatClarity.snackPreview(null, 0).contains("Equip a snack"))
    }

    @Test fun signedBuffAmountsPercentUnitsAndOwnerTurnsStayDistinct() {
        val buff = ActiveBuff(BuffEffect("accuracy", -12, 4), 2)
        assertTrue(CombatClarity.buffLabel(buff).contains("Accuracy -12%"))
        assertTrue(CombatClarity.buffLabel(buff).contains("2 turns for this character left"))
        assertTrue(CombatClarity.compactBuffLabel(buff).contains("(2t)"))
        val chip = com.example.starborn.feature.combat.ui.components.statusChipsFor(emptyList(), listOf(buff)).single()
        assertEquals(2, chip.turns)
        assertTrue(chip.percent)
        assertEquals(CombatClarity.buffLabel(buff), chip.description)
    }

    @Test fun inspectedEnemyEffectsUseTheirPlayerFacingNamesAndExplainTheEffect() {
        val chips = com.example.starborn.feature.combat.ui.components.statusChipsFor(
            listOf(StatusEffect("ring_guard", 1), StatusEffect("weak", 2)), emptyList()
        )
        assertTrue(chips[0].description.startsWith("Mirror Guard"))
        assertTrue(chips[0].description.contains("single-target energy attacks"))
        assertTrue(chips[1].description.startsWith("Discord"))
        assertTrue(chips[1].description.endsWith("Reduces outgoing damage"))
    }

    @Test fun damageRecoveryChargedAndEverydayStatsHaveAccurateInspectDetailsAndIcons() {
        val statuses = listOf(
            StatusEffect("erosion", 3),
            StatusEffect("corrosion", 2),
            StatusEffect("bleed", 3),
            StatusEffect("crew_aftercare", 2, potency = 8),
            StatusEffect("charged", 1)
        )
        val buffs = listOf(
            ActiveBuff(BuffEffect("strength", 4, 2), 2),
            ActiveBuff(BuffEffect("defense", -3, 2), 2),
            ActiveBuff(BuffEffect("speed", 5, 3), 3),
            ActiveBuff(BuffEffect("accuracy", 10, 2), 2)
        )
        val chips = com.example.starborn.feature.combat.ui.components.statusChipsFor(statuses, buffs)
        assertTrue(chips[0].description.startsWith("Erosion") && chips[0].description.contains("acid damage"))
        assertTrue(chips[1].description.startsWith("Corrosion") && chips[1].description.contains("acid damage"))
        assertTrue(chips[2].description.startsWith("Bleeding") && chips[2].description.contains("physical damage"))
        assertTrue(chips[3].description.startsWith("Aftercare") && chips[3].description.contains("Restores HP"))
        assertTrue(chips[4].description.startsWith("Charged") && chips[4].description.contains("Telegraphing"))
        assertEquals(
            com.example.starborn.feature.combat.ui.components.iconForStatus("regen"),
            com.example.starborn.feature.combat.ui.components.iconForStatus("crew_aftercare")
        )
        assertNotEquals(
            com.example.starborn.feature.combat.ui.components.iconForStatus("erosion"),
            com.example.starborn.feature.combat.ui.components.iconForStatus("bleed")
        )
        assertNotEquals(
            com.example.starborn.feature.combat.ui.components.iconForStat("defense"),
            com.example.starborn.feature.combat.ui.components.iconForStat("speed")
        )
        assertNotEquals(
            com.example.starborn.feature.combat.ui.components.iconForStat("speed"),
            com.example.starborn.feature.combat.ui.components.iconForStat("accuracy")
        )
        assertEquals(4, chips[5].value)
        assertEquals(-3, chips[6].value)
    }

    @Test fun reducedOutputMarkedOverdriveAndFrequencyShiftsHaveExactInspectEntries() {
        val statuses = listOf(
            StatusEffect("weak", 2),
            StatusEffect("ring_capture_drag", 1),
            StatusEffect("blind", 2),
            StatusEffect("dazzled", 1),
            StatusEffect("confuse", 2),
            StatusEffect("marked", 2),
            StatusEffect("ring_gravity_tether", 1),
            StatusEffect("overdrive", 2),
            StatusEffect("ring_alignment", 1),
            StatusEffect("ring_frequency_shock", 4),
            StatusEffect("ring_frequency_burn", 4)
        )
        val chips = com.example.starborn.feature.combat.ui.components.statusChipsFor(statuses, emptyList())
        assertTrue(chips[0].description.startsWith("Discord") && chips[0].description.contains("outgoing damage"))
        assertTrue(chips[1].description.startsWith("Capture Cable Drag") && chips[1].description.contains("outgoing damage"))
        assertTrue(chips[2].description.startsWith("Blind") && chips[2].description.contains("accuracy"))
        assertTrue(chips[3].description.startsWith("Optics Static") && chips[3].description.contains("accuracy"))
        assertTrue(chips[4].description.startsWith("Confused") && chips[4].description.contains("accuracy and outgoing"))
        assertTrue(chips[5].description.startsWith("Marked") && chips[5].description.contains("guaranteed critical"))
        assertTrue(chips[6].description.startsWith("Gravity Tether") && chips[6].description.contains("damage taken"))
        assertTrue(chips[7].description.startsWith("Overdrive") && chips[7].description.contains("outgoing damage"))
        assertTrue(chips[8].description.startsWith("Volley Alignment") && chips[8].description.contains("outgoing damage"))
        assertTrue(chips[9].description.contains("Weak to Burn") && chips[9].description.contains("resists Shock"))
        assertTrue(chips[10].description.contains("Weak to Shock") && chips[10].description.contains("resists Burn"))
    }
}
