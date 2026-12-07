package com.example.starborn.domain.combat

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.data.assets.WorldAssetDataSource
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.roundToInt

class CrewEncounterTempoTest {
    private val enemies = WorldAssetDataSource(AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance)).loadEnemies().associateBy { it.id }
    private val tuning = CrewEncounterTempo(lateEncounterPacingEnabled = false)

    @Test fun prototypeEncounterChangesOnlyBaseSpeedAndKeepsDistinctEnemyRoles() {
        val cases = listOf(Triple("orbital_fighter", "orbital_executive_dock", 34),
            Triple("source_shadow", "source_memory_fragments", 31),
            Triple("distorted_sentinel", "source_memory_fragments", 31),
            Triple("glitch_hound", "source_memory_fragments", 42))
        cases.forEach { (id, room, expected) ->
            val original = enemies.getValue(id)
            val changed = tuning.apply(original, room, 1)
            assertEquals(expected, CombatFormulas.speed(changed.speed, changed.agility).roundToInt())
            assertEquals(original, changed.copy(speed = original.speed))
        }
    }

    @Test fun ordinaryCampaignsOtherRoomsAndUnrelatedEnemiesKeepAuthoredStats() {
        enemies.values.forEach { enemy ->
            assertSame(enemy, tuning.apply(enemy, "orbital_executive_dock", 0))
            assertSame(enemy, tuning.apply(enemy, "source_memory_fragments", 0))
            assertSame(enemy, tuning.apply(enemy, "another_room", 1))
        }
        assertSame(enemies.getValue("compliance_officer"), tuning.apply(enemies.getValue("compliance_officer"), "orbital_executive_dock", 1))
        assertSame(enemies.getValue("source_shadow"), tuning.apply(enemies.getValue("source_shadow"), "deep_tear_scale_02", 1))
    }
    @Test fun lateEncounterPacingTargetsTheAuthoredRoomAndKeepsTheInterruptibleFollowUp() {
        val pacing = CrewEncounterTempo()
        val screener = enemies.getValue("customs_screener")
        val hound = enemies.getValue("glitch_hound")
        val pacedScreener = pacing.apply(screener, "orbital_grand_concourse", 1)
        val pacedHound = pacing.apply(hound, "source_memory_fragments", 1)
        assertEquals("ring_designate", pacedScreener.authored?.cycle?.first())
        assertFalse(pacedScreener.authored!!.windups.containsKey("ring_designate"))
        assertTrue("ring_detain" in requireNotNull(pacedScreener.authored).interruptOnDamage)
        assertEquals("source_glitch_snap", pacedHound.authored?.cycle?.first())
        assertTrue(pacedHound.authored!!.windups.containsKey("source_pounce"))
        assertEquals(screener, pacedScreener.copy(abilities = screener.abilities, authored = screener.authored))
        assertEquals(hound, pacedHound.copy(speed = hound.speed, abilities = hound.abilities, authored = hound.authored))
        assertSame(screener, pacing.apply(screener, "another_room", 1))
        assertSame(hound, pacing.apply(hound, "another_room", 1))
        assertEquals(0f, pacing.openingAtbFloor("another_room", hound.id))
        assertEquals(0f, pacing.preparationAtb("source_center", "ascended_god"))
    }

    @Test fun valeGetsAnImmediateAttackAtTheCenterAndKeepsBothWindups() {
        val pacing = CrewEncounterTempo()
        val vale = enemies.getValue("ascended_vale")
        val original = requireNotNull(vale.authored)
        val pacedVale = pacing.apply(vale, "source_center", 1)
        val pattern = requireNotNull(pacedVale.authored)
        assertEquals("source_accuse", pattern.cycle.first())
        assertTrue("source_accuse" in pacedVale.abilities)
        assertFalse("source_accuse" in pattern.windups)
        assertEquals(original.cycle, pattern.cycle.drop(1))
        assertEquals(original, pattern.copy(cycle = original.cycle))
        assertEquals(vale, pacedVale.copy(abilities = vale.abilities, authored = original))
        assertEquals(.96f, pacing.openingAtbFloor("source_center", vale.id))
        assertSame(vale, pacing.apply(vale, "another_room", 1))
        val silence = enemies.getValue("ascended_god")
        assertSame(silence, pacing.apply(silence, "source_center", 1))
    }

    @Test fun securityHubOnlyAcceleratesTheFollowUpToAnOfficerMark() {
        val officer = enemies.getValue("compliance_officer")
        val pacing = CrewEncounterTempo()
        val room = "orbital_security_hub"
        assertSame(officer, pacing.apply(officer, "another_room", 1))
        assertEquals(officer.authored, pacing.apply(officer, room, 1).authored)
        assertEquals(0.70f, pacing.followUpAtb(room, officer.id, "ring_designate"))
        assertEquals(0f, pacing.followUpAtb(room, officer.id, "ring_detain"))
        assertEquals(0f, pacing.followUpAtb("another_room", officer.id, "ring_designate"))
        assertEquals(0f, pacing.followUpAtb(room, "customs_screener", "ring_designate"))
    }
}
