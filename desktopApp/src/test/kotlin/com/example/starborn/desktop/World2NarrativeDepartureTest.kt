package com.example.starborn.desktop

import androidx.compose.ui.test.junit4.createComposeRule
import com.example.starborn.debug.DebugSetpieceScenarios
import com.example.starborn.domain.audio.AudioCommand
import com.example.starborn.domain.audio.AudioCueType
import com.example.starborn.domain.model.GenericAction
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.feature.exploration.presentation.resolveRoomBackground
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.nio.file.Files

class World2NarrativeDepartureTest {
    @get:Rule val compose = createComposeRule()
    private fun runWith(block: (DesktopAppServices) -> Unit) {
        val dir = Files.createTempDirectory("world2-narrative").toFile()
        val s = DesktopAppServices(dir, RecordingAudioDriver())
        try {
            runBlocking { s.userSettingsStore.setTutorialsEnabled(false) }
            assertTrue(s.startDebugScenario("tut_npc_dialogue"))
            compose.waitUntil(10000) { !s.exploration.uiState.value.isLoading }
            block(s)
        } finally { s.close(); dir.deleteRecursively() }
    }
    private fun act(s: DesktopAppServices, id: String) = s.exploration.onActionSelected(GenericAction(id, "generic", actionEvent = id))
    private fun dismissNarration(s: DesktopAppServices) {
        while (s.exploration.uiState.value.narrationPrompt != null) {
            val old = s.exploration.uiState.value.narrationPrompt
            s.exploration.dismissNarration()
            compose.waitUntil(5000) { s.exploration.uiState.value.narrationPrompt != old }
        }
    }
    @Test fun orionIsUnknownUntilHeIntroducesHimselfAndEarlierSaveResetsIdentity() = runWith { s ->
        val earlier = s.sessionStore.state.value.copy(roomId = "sector9_stasis_chamber", activeQuests = setOf("w2_mq03"),
            completedMilestones = setOf("ms_w2_stasis_awake"), completedQuests = emptySet(),
            questTasksCompleted = mapOf("w2_mq03" to setOf("align_stasis_rings")))
        s.sessionStore.restore(earlier)
        compose.waitUntil(10000) { s.exploration.uiState.value.currentRoom?.id == earlier.roomId }
        assertEquals("???", s.exploration.uiState.value.npcPresenceNames["orion"])
        s.exploration.onNpcInteraction("orion")
        compose.waitUntil(5000) { s.exploration.uiState.value.activeDialogue != null }
        assertEquals("???", s.exploration.uiState.value.activeDialogue?.displaySpeaker)
        repeat(2) { s.exploration.advanceDialogue() }
        assertEquals("orion_w2_identity", s.exploration.uiState.value.activeDialogue?.line?.id)
        s.exploration.advanceDialogue()
        compose.waitUntil(5000) { s.exploration.uiState.value.npcPresenceNames["orion"] == "Orion" }
        assertNull(s.exploration.uiState.value.activeDialogue?.displaySpeaker)
        s.sessionStore.restore(earlier)
        compose.waitUntil(5000) { s.exploration.uiState.value.npcPresenceNames["orion"] == "???" }
    }

    @Test fun solvingTheStasisConsoleOpensThePodAndReturnsControlForRecruitment() = runWith { s ->
        val audio = s.audioDriver as RecordingAudioDriver
        val checkpoint = requireNotNull(DebugSetpieceScenarios.checkpoint(DebugSetpieceScenarios.ORION, s.worldDataSource))
        s.sessionStore.restore(checkpoint)
        val runtime = s.exploration
        compose.waitUntil(10_000) { runtime.uiState.value.currentRoom?.id == "sector9_stasis_ring_array" }
        assertNull(runtime.uiState.value.cinematic)
        val console = runtime.uiState.value.actions.filterIsInstance<GenericAction>().single {
            it.actionEvent == "w2_mq03_align_complete"
        }
        runtime.onActionSelected(console)
        compose.waitUntil(5_000) { runtime.uiState.value.activeDialogue?.line?.id == "w2_stasis_entry" }
        val cue = "music_intro_sector9_loop"
        assertFalse(audio.commands.any { it is AudioCommand.Play && it.cueId == cue })
        val scoreStart = audio.commands.size
        runtime.advanceDialogue()
        repeat(3) { runtime.onDialogueChoiceSelected("correct") }
        compose.waitUntil(5_000) { runtime.uiState.value.cinematic?.sceneId == "scene_w2_orion_awakening" }
        compose.waitUntil(5000) { audio.commands.drop(scoreStart).any {
            it is AudioCommand.Play && it.cueId == cue && it.loop && it.gain == .24f
        } }
        assertTrue("scene_w2_orion_awakening" in s.sessionStore.state.value.pendingEventCinematics)
        assertFalse("ms_w2_stasis_awake" in s.sessionStore.state.value.completedMilestones)
        runtime.advanceCinematic()
        compose.waitUntil(5_000) { runtime.uiState.value.cinematic?.stepIndex == 1 }
        runtime.advanceCinematic()
        compose.waitUntil(5_000) { runtime.uiState.value.cinematic?.stepIndex == 2 }
        compose.waitUntil(6500) { audio.commands.drop(scoreStart).any {
            it is AudioCommand.Play && it.cueId == "music_w2_stasis_sanctuary"
        } }
        val sequence = audio.commands.drop(scoreStart)
        val scoreStop = sequence.indexOfFirst { it is AudioCommand.Stop && it.cueId == cue }
        val latchStop = sequence.indexOfFirst { it is AudioCommand.Stop && it.cueId == "sfx_w2_stasis_release" }
        val breath = sequence.indexOfFirst { it is AudioCommand.Play && it.cueId == "sfx_w2_orion_first_breath" }
        assertTrue(scoreStop >= 0 && latchStop > scoreStop && breath > latchStop)
        assertEquals(listOf(cue, "sfx_w2_stasis_release", "sfx_w2_orion_first_breath",
            "music_w2_stasis_sanctuary"), sequence.filterIsInstance<AudioCommand.Play>().filter {
            it.type == AudioCueType.MUSIC || it.cueId.startsWith("sfx_w2_")
        }.map { it.cueId })
        runtime.skipCinematic()
        compose.waitUntil(5_000) { runtime.uiState.value.cinematic == null }
        assertTrue("ms_w2_stasis_awake" in s.sessionStore.state.value.completedMilestones)
        assertFalse("scene_w2_orion_awakening" in s.sessionStore.state.value.pendingEventCinematics)
        runtime.travel("west")
        compose.waitUntil(5_000) { runtime.uiState.value.currentRoom?.id == "sector9_stasis_chamber" }
        runtime.onNpcInteraction("orion")
        compose.waitUntil(5_000) { runtime.uiState.value.activeDialogue != null }
        repeat(12) { if (runtime.uiState.value.activeDialogue != null) runtime.advanceDialogue() }
        compose.waitUntil(5_000) { "orion" in s.sessionStore.state.value.partyMembers }
        assertEquals("sector9_stasis_chamber", runtime.uiState.value.currentRoom?.id)
        // Finish Orion’s last line before interacting with the separate cradle.
        if (runtime.uiState.value.activeDialogue?.line?.id == "orion_w2_awakening_depart") runtime.advanceDialogue()
        compose.waitUntil(5_000) { runtime.uiState.value.activeDialogue == null &&
            runtime.uiState.value.actions.filterIsInstance<GenericAction>().any { it.actionEvent == "w2_mq03_recover_bridge" } }
        runtime.onActionSelected(runtime.uiState.value.actions.filterIsInstance<GenericAction>().single {
            it.actionEvent == "w2_mq03_recover_bridge"
        })
        compose.waitUntil(5_000) { "w2_mq03" in s.sessionStore.state.value.completedQuests }
    }
    @Test fun fifthBotanistScanReviewsWithZekeAtItsActualLocationAndRewardsOnce() = runWith { s ->
        // Moss is last here, rather than assuming the player finishes at Stasis Chamber.
        s.sessionStore.restore(s.sessionStore.state.value.copy(roomId = "sector9_crash_site", activeQuests = setOf("w2_sq01"),
            completedQuests = emptySet(), completedEvents = emptySet(), completedMilestones = emptySet(),
            questTasksCompleted = mapOf("w2_sq01" to setOf("scan_flora_1", "scan_flora_2", "scan_flora_4", "scan_flora_5"))))
        compose.waitUntil(10000) { s.exploration.uiState.value.currentRoom?.id == "sector9_crash_site" }
        val before = s.inventoryService.snapshot()["painkillers"] ?: 0
        act(s, "w2_sq01_scan_moss")
        compose.waitUntil(5000) { s.exploration.uiState.value.narrationPrompt != null }
        assertNull(s.exploration.uiState.value.activeDialogue)
        dismissNarration(s)
        compose.waitUntil(5000) { s.exploration.uiState.value.activeDialogue?.line?.id == "zeke_w2_sq01_turnin_1" }
        assertEquals("sector9_crash_site", s.sessionStore.state.value.roomId)
        s.exploration.advanceDialogue()
        compose.waitUntil(5000) { "w2_sq01" in s.sessionStore.state.value.completedQuests }
        assertEquals(before + 2, s.inventoryService.snapshot()["painkillers"])
        act(s, "w2_sq01_scan_moss")
        assertEquals(before + 2, s.inventoryService.snapshot()["painkillers"])
    }
    @Test fun ghostRecruitmentFollowsHisChoiceAndDrillAndDoesNotRepeatOnResume() = runWith { s ->
        s.sessionStore.restore(s.sessionStore.state.value.copy(roomId = "sector9_canopy_ridge", activeQuests = setOf("w2_mq04"),
            completedQuests = emptySet(), completedEvents = emptySet(), completedMilestones = emptySet(),
            partyMembers = listOf("nova", "zeke", "orion"),
            questTasksCompleted = mapOf("w2_mq04" to setOf("reach_canopy_ridge", "confront_stalker"))))
        compose.waitUntil(10000) { s.exploration.uiState.value.currentRoom?.id == "sector9_canopy_ridge" }
        s.exploration.onCombatVictory(com.example.starborn.navigation.CombatResultPayload(
            com.example.starborn.navigation.CombatResultPayload.Outcome.VICTORY,
            enemyIds = listOf("the_beast"), roomId = "sector9_canopy_ridge"))
        compose.waitUntil(5000) { "defeat_the_beast" in s.sessionStore.state.value.questTasksCompleted["w2_mq04"].orEmpty() }
        assertFalse("gh0st" in s.sessionStore.state.value.partyMembers)
        dismissNarration(s)
        act(s, "w2_mq04_anchor_drill")
        compose.waitUntil(5000) { s.exploration.uiState.value.cinematic != null }
        assertFalse("gh0st" in s.sessionStore.state.value.partyMembers)
        assertTrue(s.saveManager.saveGame(9, s.sessionStore.state.value))
        assertTrue(s.loadSlot(9))
        compose.waitUntil(10000) { s.exploration.uiState.value.cinematic != null }
        s.exploration.skipCinematic()
        compose.waitUntil(5000) { "w2_mq04" in s.sessionStore.state.value.completedQuests }
        assertEquals(1, s.sessionStore.state.value.partyMembers.count { it == "gh0st" })
        assertTrue("nova_link" in s.sessionStore.state.value.unlockedSkills)
        val xp = s.sessionStore.state.value.playerXp
        act(s, "w2_mq04_anchor_drill")
        assertEquals(xp, s.sessionStore.state.value.playerXp)
        assertNull(s.exploration.uiState.value.cinematic)
    }

    @Test fun firstDepartureRequiresBoardingAndBridgeConsoleAndCanStayDocked() = runWith { s ->
        val audio = s.audioDriver as RecordingAudioDriver
        val zekeTheme = "music_zeke_theme"
        s.sessionStore.restore(s.sessionStore.state.value.copy(roomId = "sector9_hangar_bay", worldId = "world_2", hubId = "hub_4_facility",
            activeQuests = setOf("w2_mq05"), completedQuests = emptySet(), completedEvents = emptySet(),
            questTasksCompleted = mapOf("w2_mq05" to setOf("reboot_bridge_relic"))))
        compose.waitUntil(10000) { s.exploration.uiState.value.currentRoom?.id == "sector9_hangar_bay" }
        act(s, "w2_mq05_confirm_departure")
        assertNull(s.exploration.uiState.value.cinematic)
        act(s, "w2_mq05_launch")
        compose.waitUntil(10000) { s.exploration.uiState.value.currentRoom?.id == "astra_cargo_bay" }
        assertEquals("sector9_hangar_bay", s.sessionStore.state.value.astraReturnRoomId)
        assertFalse("w3_mq11" in s.sessionStore.state.value.activeQuests)
        dismissNarration(s)
        s.exploration.travel("east")
        compose.waitUntil(5000) { s.exploration.uiState.value.currentRoom?.id == "astra_common_room" }
        s.exploration.travel("north")
        compose.waitUntil(5000) { s.exploration.uiState.value.currentRoom?.id == "astra_bridge" }
        act(s, "astra_nav_console")
        assertFalse(s.exploration.uiState.value.isAstraNavConsoleVisible)
        assertEquals("w2_departure_entry", s.exploration.uiState.value.activeDialogue?.line?.id)
        s.exploration.onDialogueChoiceSelected("stay")
        assertEquals("astra_bridge", s.sessionStore.state.value.roomId)
        assertFalse("w2_mq05" in s.sessionStore.state.value.completedQuests)
        assertTrue(s.saveManager.saveGame(9, s.sessionStore.state.value))
        assertTrue(s.loadSlot(9))
        compose.waitUntil(10000) { !s.exploration.uiState.value.isLoading && s.exploration.uiState.value.currentRoom?.id == "astra_bridge" }
        s.exploration.travel("south")
        compose.waitUntil(5000) { s.exploration.uiState.value.currentRoom?.id == "astra_common_room" }
        s.exploration.travel("west")
        compose.waitUntil(5000) { s.exploration.uiState.value.currentRoom?.id == "astra_cargo_bay" }
        act(s, "astra_disembark")
        compose.waitUntil(5000) { s.exploration.uiState.value.currentRoom?.id == "sector9_hangar_bay" }
        assertFalse("w2_mq05" in s.sessionStore.state.value.completedQuests)
        act(s, "w2_mq05_launch")
        compose.waitUntil(5000) { s.exploration.uiState.value.currentRoom?.id == "astra_cargo_bay" }
        dismissNarration(s)
        s.exploration.travel("east")
        compose.waitUntil(5000) { s.exploration.uiState.value.currentRoom?.id == "astra_common_room" }
        s.exploration.travel("north")
        compose.waitUntil(5000) { s.exploration.uiState.value.currentRoom?.id == "astra_bridge" }
        compose.runOnIdle { act(s, "astra_nav_console") }
        compose.waitUntil(5000) {
            s.exploration.uiState.value.activeDialogue?.line?.id == "w2_departure_entry" &&
                s.exploration.uiState.value.dialogueChoices.any { it.id == "depart" }
        }
        val scoreStart = audio.commands.size
        compose.runOnIdle { s.exploration.onDialogueChoiceSelected("depart") }
        compose.waitUntil(5000) { s.exploration.uiState.value.cinematic != null }
        compose.waitUntil(5000) {
            audio.commands.drop(scoreStart).any { it is AudioCommand.Play && it.cueId == zekeTheme && it.loop }
        }
        compose.runOnIdle {
            s.exploration.fadeMusicForCinematicExit(360)
            s.exploration.skipCinematic()
        }
        compose.waitUntil(10000) {
            s.exploration.uiState.value.cinematic == null &&
                "ms_w2_astra_departure_in_flight" in s.sessionStore.state.value.completedMilestones
        }
        assertEquals("astra_bridge", s.sessionStore.state.value.roomId)
        assertFalse("w2_mq05" in s.sessionStore.state.value.completedQuests)
        compose.waitUntil(5000) {
            val ui = s.exploration.uiState.value
            resolveRoomBackground(ui.currentRoom, ui.roomState, ui.completedMilestones) ==
                "images/cinematics/w2_astra_bridge_override_v1.webp"
        }
        compose.waitUntil(5000) {
            audio.commands.drop(scoreStart).any { it is AudioCommand.Play && it.cueId == "sfx_security_lockdown" }
        }
        act(s, "w2_mq05_ask_orion_route")
        compose.waitUntil(5000) { s.exploration.uiState.value.activeDialogue?.line?.id == "orion_w2_astra_low_route" }
        s.exploration.advanceDialogue()
        act(s, "w2_mq05_commit_descent")
        compose.waitUntil(5000) { s.exploration.uiState.value.cinematic?.sceneId == "scene_w2_astra_descent" }
        val touchdown = requireNotNull(s.exploration.uiState.value.cinematic).stepCount - 1
        val crew = mutableSetOf<String>()
        for (index in 1..touchdown) {
            compose.runOnIdle { s.exploration.advanceCinematic() }
            compose.waitUntil(5000) { s.exploration.uiState.value.cinematic?.stepIndex == index }
            s.exploration.uiState.value.cinematic?.step?.speaker?.let { crew.add(it) }
            assertEquals("astra_bridge", s.sessionStore.state.value.roomId)
            assertFalse("w2_mq05" in s.sessionStore.state.value.completedQuests)
        }
        assertEquals(setOf("Nova", "Zeke", "Orion", "Gh0st"), crew)
        compose.waitUntil(5000) {
            audio.commands.drop(scoreStart).any {
                it is AudioCommand.Duck && it.type == AudioCueType.MUSIC && it.gain == 0.42f
            }
        }
        assertEquals(1, audio.commands.drop(scoreStart).count { it is AudioCommand.Play && it.cueId == zekeTheme })
        assertFalse(audio.commands.drop(scoreStart).any { it is AudioCommand.Stop && it.cueId == zekeTheme })
        compose.runOnIdle { s.exploration.fadeMusicForCinematicExit(360) }
        compose.waitUntil(5000) {
            audio.commands.drop(scoreStart).any { it is AudioCommand.Stop && it.cueId == zekeTheme && it.fadeMs == 360L }
        }
        assertEquals("scene_w2_astra_descent", s.exploration.uiState.value.cinematic?.sceneId)
        val revealStart = audio.commands.size
        compose.runOnIdle { s.exploration.advanceCinematic() }
        compose.waitUntil(10000) {
            s.exploration.uiState.value.currentRoom?.id == "spire_sewers_landing" &&
                "w3_mq11" in s.sessionStore.state.value.activeQuests
        }
        assertFalse("ms_w2_astra_departure_in_flight" in s.sessionStore.state.value.completedMilestones)
        assertFalse("ms_w2_astra_departure_route_ready" in s.sessionStore.state.value.completedMilestones)
        assertTrue("w2_mq05" in s.sessionStore.state.value.completedQuests)
        assertTrue("w3_mq11" in s.sessionStore.state.value.activeQuests)
        compose.waitUntil(5000) { s.questPresentations.updates.any { it.questId == "w3_mq11" } }
        assertTrue(s.questPresentations.important.isEmpty())
        assertFalse(audio.commands.drop(revealStart).any { it is AudioCommand.Play && it.type == AudioCueType.MUSIC })
        compose.runOnIdle { s.exploration.revealMusicAfterCinematic(480) }
        compose.waitUntil(5000) {
            audio.commands.drop(revealStart).any { it is AudioCommand.Play &&
                it.cueId == "music_w3_spire_explore" && it.fadeMs == 1500L }
        }
        val landing = audio.commands.drop(revealStart).filterIsInstance<AudioCommand.Play>()
        val wetTunnel = landing.indexOfFirst { it.cueId == "amb_w3_sewers" }
        assertTrue(wetTunnel >= 0 && wetTunnel < landing.indexOfFirst { it.type == AudioCueType.MUSIC })
        assertFalse(audio.commands.drop(scoreStart).any { it is AudioCommand.Play && it.cueId == "sfx_crash_impact" })
        dismissNarration(s)
        s.exploration.travel("east")
        compose.waitUntil(5_000) { s.exploration.uiState.value.currentRoom?.id == "spire_runoff_lock" }
    }
}
