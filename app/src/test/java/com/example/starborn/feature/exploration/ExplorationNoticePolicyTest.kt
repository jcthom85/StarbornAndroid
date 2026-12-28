package com.example.starborn.feature.exploration

import com.example.starborn.domain.cinematic.CinematicBackdrop
import com.example.starborn.domain.cinematic.CinematicStepType
import com.example.starborn.domain.model.DialogueLine
import com.example.starborn.domain.prompt.ItemGrantedPrompt
import com.example.starborn.feature.exploration.presentation.*
import com.example.starborn.feature.exploration.viewmodel.*
import org.junit.Assert.*
import org.junit.Test

class ExplorationNoticePolicyTest {
    private val ui = ExplorationUiState(isLoading = false, forceBlackScreen = false,
        narrationPrompt = NarrationPrompt("Inspection", true), prompt = ItemGrantedPrompt("Reward", 1))

    @Test fun onlyRelevantInstructionCanAppearOverFieldMenu() {
        val menu = ui.copy(isMenuOverlayVisible = true, narrationPrompt = null,
            prompt = com.example.starborn.domain.prompt.TutorialPrompt(com.example.starborn.domain.tutorial.TutorialEntry(
                key = "gear_equip_basics", context = "Equipment", message = "Choose equipment")))
        assertEquals(ExplorationNotice.PROMPT, explorationNotice(menu))
        assertEquals(ExplorationNotice.NONE, explorationNotice(menu, externalModal = true))
        assertEquals(ExplorationNotice.NONE, explorationNotice(menu.copy(roomActionsVisible = true)))
        assertEquals(ExplorationNotice.NONE, explorationNotice(menu.copy(prompt = ItemGrantedPrompt("Reward", 1))))
    }

    @Test fun inspectionPrecedesRewardAndModalScenesHideBoth() {
        assertEquals(ExplorationNotice.NARRATION, explorationNotice(ui))
        assertEquals(ExplorationNotice.PROMPT, explorationNotice(ui.copy(narrationPrompt = null)))
        assertEquals(ExplorationNotice.NONE, explorationNotice(ui, externalModal = true))
        listOf(ui.copy(roomActionsVisible = true), ui.copy(isMenuOverlayVisible = true),
            ui.copy(forceBlackScreen = true), ui.copy(isLoading = true), ui.copy(isTapeDeckVisible = true)).forEach {
            assertEquals(ExplorationNotice.NONE, explorationNotice(it))
            assertFalse(canPresentLevelUp(it))
        }
        assertTrue(canPresentLevelUp(ui))
    }

    @Test fun quietBeatsHoldRewardsAndTutorialsUntilControlReturns() {
        val scenes = listOf("scene_w2_orion_awakening", "scene_anchor_drill",
            "scene_w2_astra_departure", "scene_w2_astra_descent").map { id ->
            ui.copy(cinematic = CinematicUiState(id, null, CinematicBackdrop.ROOM, stepIndex = 0,
                stepCount = 1, step = CinematicStepUi(CinematicStepType.NARRATION, null, "")))
        } + ui.copy(activeDialogue = DialogueUi(DialogueLine("wake", "Orion", "Wait."), null, null))
        for (scene in scenes) {
            assertFalse(canPresentLevelUp(scene))
            assertEquals(ExplorationNotice.NONE, explorationNotice(scene))
            assertEquals(ExplorationNotice.NONE, explorationNotice(scene.copy(narrationPrompt = null)))
        }
        assertEquals(ExplorationNotice.PROMPT, explorationNotice(ui.copy(narrationPrompt = null)))
    }
}
