package com.example.starborn.domain.tutorial

import com.example.starborn.domain.model.Equipment
import com.example.starborn.domain.model.Item
import com.example.starborn.domain.session.GameBootstrap
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.domain.session.migrateOpeningNarrativeState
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

    @Test fun starterKitBatchPromptUsesStableIdAndStructuredPreview() {
        var wearCalls = 0
        var reviewCalls = 0
        var laterCalls = 0
        val preview = com.example.starborn.domain.prompt.StarterKitPreview(
            gearItems = listOf(
                com.example.starborn.domain.prompt.StarterKitGearItem("mining_pistol", "Mining Pistol", "weapon", "8–12 DMG"),
                com.example.starborn.domain.prompt.StarterKitGearItem("nova_flux_liner", "Flux Liner", "armor", "+4 DEF")
            ),
            materials = listOf(
                com.example.starborn.domain.prompt.StarterKitMaterialItem("cryo_inductor", "Cryo-Inductor", 1),
                com.example.starborn.domain.prompt.StarterKitMaterialItem("scrap_metal", "Scrap Metal", 2),
                com.example.starborn.domain.prompt.StarterKitMaterialItem("ration_pack", "Ration Pack", 1)
            ),
            onWearKit = { wearCalls++ },
            onReviewGear = { reviewCalls++ },
            onLater = { laterCalls++ }
        )
        val prompt = com.example.starborn.domain.prompt.ItemBatchGrantedPrompt(
            summary = "Mining Pistol, Flux Liner, Cryo-Inductor ×1, Scrap Metal ×2, Ration Pack",
            starterKit = preview
        )
        assertEquals("item_batch_starter_kit", prompt.id)
        assertEquals(2, prompt.starterKit?.gearItems?.size)
        assertEquals(3, prompt.starterKit?.materials?.size)
        prompt.starterKit?.onWearKit?.invoke()
        prompt.starterKit?.onReviewGear?.invoke()
        prompt.starterKit?.onLater?.invoke()
        assertEquals(1, wearCalls)
        assertEquals(1, reviewCalls)
        assertEquals(1, laterCalls)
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
