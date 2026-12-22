package com.example.starborn.domain.tutorial

import com.example.starborn.domain.model.Equipment
import com.example.starborn.domain.model.Item
import com.example.starborn.domain.session.GameBootstrap
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.domain.session.migrateOpeningNarrativeState
import com.example.starborn.ui.events.*
import org.junit.Assert.*
import org.junit.Test

class OpeningEquipmentGuideTest {
    @Test fun newGameAutoEquipsNovaStarterWeaponAndArmorAndDetectsAllFourGearTypes() {
        val pistol = Item("mining_pistol", "Mining Pistol", type = "weapon", equipment = Equipment(slot = "weapon", weaponType = "gun"))
        val liner = Item("nova_flux_liner", "Flux Liner", type = "armor_nova", equipment = Equipment(slot = "armor"))
        val sight = Item("precision_sight", "Precision Sight", type = "accessory", equipment = Equipment(slot = "accessory"))
        val mod = Item("power_lens_mk_i", "Power Lens Mk.I", type = "mod", equipment = Equipment(slot = "mod"))
        val gun = Item("pulse_carbine", "Pulse Carbine", type = "weapon", equipment = Equipment(slot = "weapon", weaponType = "gun"))
        val vest = Item("reinforced_liner", "Reinforced Liner", type = "armor_nova", equipment = Equipment(slot = "armor"))
        val scrap = Item("scrap_metal", "Scrap Metal", type = "component")
        val catalog = listOf(pistol, liner, sight, mod, gun, vest, scrap).associateBy { it.id }

        val fresh = GameBootstrap.newGame(emptyList(), catalog.values.toList())
        assertEquals("mining_pistol", fresh.equippedWeapons["nova"])
        assertEquals("nova_flux_liner", fresh.equippedArmors["nova"])
        assertTrue(OpeningEquipmentGuide.shouldAutoEquip(fresh, "nova", "mining_pistol"))
        assertNull("Starting gear alone should not trigger first-gear tutorial", OpeningEquipmentGuide.firstUnequippedGearId(fresh, catalog::get))

        // All four new gear types trigger detection; materials do not
        assertFalse(OpeningEquipmentGuide.isEquippableGear(pistol))
        assertFalse(OpeningEquipmentGuide.isEquippableGear(liner))
        assertFalse(OpeningEquipmentGuide.isEquippableGear(scrap))
        assertTrue(OpeningEquipmentGuide.isEquippableGear(gun))
        assertTrue(OpeningEquipmentGuide.isEquippableGear(vest))
        assertTrue(OpeningEquipmentGuide.isEquippableGear(sight))
        assertTrue(OpeningEquipmentGuide.isEquippableGear(mod))

        val withSight = fresh.copy(inventory = fresh.inventory + ("precision_sight" to 1))
        assertEquals("precision_sight", OpeningEquipmentGuide.firstUnequippedGearId(withSight, catalog::get))

        val msg = OpeningEquipmentGuide.firstGearMessage("Precision Sight", "Party → Equipment")
        assertTrue(msg.contains("Precision Sight"))
        assertTrue(msg.contains("Weapon"))
        assertTrue(msg.contains("Armor"))
        assertTrue(msg.contains("Accessory"))
        assertTrue(msg.contains("Mod"))
    }

    @Test fun legacyEquippedSaveKeepsItsLoadoutAndDoesNotNeedTheNewGuide() {
        val original = GameSessionState(
            completedMilestones = setOf("ms_w1_mq01_jed_talked"),
            unlockedWeapons = setOf("mining_pistol"), unlockedArmors = setOf("nova_flux_liner"),
            equippedWeapons = mapOf("nova" to "mining_pistol", "zeke" to "zeke_shock_fists"),
            equippedArmors = mapOf("nova" to "nova_flux_liner"))
        val restored = original.migrateOpeningNarrativeState()
        assertEquals(original.equippedWeapons, restored.equippedWeapons)
        assertEquals(original.equippedArmors, restored.equippedArmors)
        assertFalse(OpeningEquipmentGuide.needsGuidance(restored))
        assertFalse(OpeningEquipmentGuide.MANUAL_KIT in restored.completedMilestones)
    }

    @Test fun openingShowsOnlyTheNextHandoffAndKeepsCompletionAheadOfClearance() {
        val state = QuestPresentationState(showCompactCompletions = true)
        fun progress(done: String, next: String) = state.accept(UiEvent.ShowQuestBanner(
            QuestBannerType.PROGRESS, "w1_mq01", "Wake Up Call", listOf(
                QuestObjectiveStatus(done, done, true, QuestObjectiveRole.JUST_COMPLETED),
                QuestObjectiveStatus(next, next, false, QuestObjectiveRole.NEXT)
            ), remainingObjectiveCount = 3
        ))
        progress("turn_on_bunk_light", "inspect_safety_fault")
        assertTrue(state.updates.isEmpty())
        assertEquals(1, state.unreadQuestCount)
        progress("inspect_safety_fault", "leave_sleeping_level")
        assertEquals("leave_sleeping_level", state.updates.single().objectives.single().id)
        progress("leave_sleeping_level", "find_jed")
        assertTrue(state.updates.isEmpty())
        progress("equip_starter_gear", "reach_workshop")
        assertEquals("reach_workshop", state.updates.single().objectives.single().id)
        progress("clear_faulted_loader", "reach_workshop")
        progress("inspect_loader_relay", "reach_workshop")
        assertTrue(state.updates.isEmpty())
        progress("reach_workshop", "use_tinkering_table")
        progress("use_tinkering_table", "patch_flux_liner")
        progress("patch_flux_liner", "confirm_governor_bypass")
        assertEquals("confirm_governor_bypass", state.updates.single().objectives.single().id)
        assertEquals(0, state.updates.single().remainingObjectiveCount)
        state.accept(UiEvent.ShowQuestBanner(QuestBannerType.PROGRESS, "w1_mq02", "Shift Clearance"))
        state.accept(UiEvent.ShowQuestDetail(
            "w1_mq01", QuestBannerType.COMPLETED, "Wake Up Call", "", emptyList(), showPopup = false
        ))
        progress("confirm_governor_bypass", "test_cutter")
        assertEquals(listOf("w1_mq01", "w1_mq02"), state.updates.map { it.questId })
        assertEquals(QuestBannerType.COMPLETED, state.updates.first().type)
        assertTrue(state.important.isEmpty())
        assertEquals(2, state.unreadQuestCount)
    }

    @Test fun questPresentationRetainsProgressDuringSetpiecesUntilCompletionSupersedesIt() {
        val state = com.example.starborn.ui.events.QuestPresentationState()
        state.accept(
            com.example.starborn.ui.events.UiEvent.ShowQuestBanner(
                type = com.example.starborn.ui.events.QuestBannerType.PROGRESS,
                questId = "w1_mq01",
                questTitle = "Wake Up Call",
                objectives = listOf(
                    com.example.starborn.ui.events.QuestObjectiveStatus("test_cutter", "Run live cutter test", false)
                )
            ),
            now = 1000L
        )
        assertEquals(1, state.updates.size)
        assertEquals(1, state.unreadQuestCount)
        state.readQuest("w1_mq01")
        assertEquals(0, state.unreadQuestCount)
        assertEquals(1, state.updates.size)
        state.accept(com.example.starborn.ui.events.UiEvent.ShowToast("old", "Old toast"))
        state.discardStaleToasts()
        assertEquals(1, state.updates.size)
        assertTrue(state.toasts.isEmpty())
        state.accept(com.example.starborn.ui.events.UiEvent.ShowQuestDetail(
            "w1_mq01", com.example.starborn.ui.events.QuestBannerType.COMPLETED, "Wake Up Call", "", emptyList()
        ))
        assertTrue(state.updates.isEmpty())
        assertEquals(1, state.unreadQuestCount)
        state.readJournal()
        assertEquals(0, state.unreadQuestCount)
    }
}
