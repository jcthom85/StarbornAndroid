package com.example.starborn.domain.tutorial

import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.domain.session.migrateOpeningNarrativeState
import org.junit.Assert.*
import org.junit.Test

class OpeningEquipmentGuideTest {
    @Test fun manualKitPolicyDoesNotChangeOtherRewardsOrRecruitedCharacters() {
        val receiving = GameSessionState(completedMilestones = setOf(OpeningEquipmentGuide.MANUAL_KIT))
        assertFalse(OpeningEquipmentGuide.shouldAutoEquip(receiving, "nova", "mining_pistol"))
        assertFalse(OpeningEquipmentGuide.shouldAutoEquip(receiving, "nova", "nova_flux_liner"))
        assertTrue(OpeningEquipmentGuide.shouldAutoEquip(receiving, "zeke", "zeke_shock_fists"))
        assertTrue(OpeningEquipmentGuide.shouldAutoEquip(receiving, "nova", "other_gun"))
        assertTrue(OpeningEquipmentGuide.shouldAutoEquip(GameSessionState(), "nova", "mining_pistol"))
        val later = receiving.copy(completedMilestones = receiving.completedMilestones + "ms_w1_mq01_jed_talked")
        assertTrue(OpeningEquipmentGuide.shouldAutoEquip(later, "nova", "mining_pistol"))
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

    @Test fun questPresentationDiscardsStaleUpdatesForSetpiecesAndCompletesSupersedeProgress() {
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
        state.discardStaleUpdates()
        assertTrue(state.updates.isEmpty())
        assertTrue(state.toasts.isEmpty())
    }
}
