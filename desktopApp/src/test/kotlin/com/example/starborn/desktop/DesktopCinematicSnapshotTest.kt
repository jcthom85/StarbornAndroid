package com.example.starborn.desktop

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.graphics.asAwtImage
import com.example.starborn.core.platform.AudioDriver
import com.example.starborn.desktop.ui.*
import com.example.starborn.domain.audio.*
import com.example.starborn.domain.cinematic.*
import com.example.starborn.feature.exploration.viewmodel.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.concurrent.CopyOnWriteArrayList
import javax.imageio.ImageIO

class DesktopCinematicSnapshotTest {
    @get:Rule val compose = createComposeRule()
    private class RecordingAudio : AudioDriver {
        val commands = CopyOnWriteArrayList<AudioCommand>()
        override fun execute(command: AudioCommand) { commands += command }
        override fun setUserGain(type: AudioCueType, gain: Float) {}
        override fun release() {}
    }

    @Test fun authoredIntroRunsThroughTactileLivingPanelsInLiveExplorationRoute() {
        val directory = Files.createTempDirectory("starborn-cinematic-").toFile()
        val audio = RecordingAudio()
        val services = DesktopAppServices(directory, audio)
        try {
            assertTrue(services.startNewGame())
            compose.mainClock.autoAdvance = false
            compose.setContent { DesktopStarbornTheme { DesktopExplorationScreen(services, {}, {}, {}, {}, {}, {}) } }
            compose.waitUntil(15_000) { compose.mainClock.advanceTimeBy(16); services.exploration.uiState.value.cinematic?.sceneId == "intro_prologue" }
            compose.onAllNodesWithText("Menu [Esc]").fetchSemanticsNodes().firstOrNull()?.let {
                compose.onNodeWithText("Menu [Esc]").performClick()
            } ?: compose.onRoot().performClick()
            assertFalse("Movie clicks must not open the underlying menu", services.exploration.uiState.value.isMenuOverlayVisible)
            // Step 0 (`SECTOR 9 // TWENTY YEARS EARLIER`) is AUTO and advances into player-paced Step 1 (`TAP`).
            compose.waitUntil(25_000) { compose.mainClock.advanceTimeBy(500); (services.exploration.uiState.value.cinematic?.stepIndex ?: 0) > 0 }
            val screenshots = File("build/reports/desktop/screenshots").apply { mkdirs() }
            ImageIO.write(compose.onRoot().captureToImage().asAwtImage(), "png", File(screenshots, "intro-breach-fullscreen.png"))

            // Drive TAP and HOLD tactile interactions across the remaining steps until intro_prologue completes.
            var guardIterations = 0
            while (services.exploration.uiState.value.cinematic?.sceneId == "intro_prologue" && guardIterations < 160) {
                guardIterations++
                val cine = services.exploration.uiState.value.cinematic ?: break
                compose.mainClock.advanceTimeBy(600)
                when (cine.step.resolvedAdvanceMode()) {
                    CinematicAdvanceMode.TAP -> {
                        compose.onNodeWithContentDescription("Tap to continue cinematic").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
                        compose.mainClock.advanceTimeBy(600)
                    }
                    CinematicAdvanceMode.INTERACT -> {
                        val prompt = cine.step.interaction?.prompt ?: break
                        compose.onNodeWithContentDescription(prompt).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
                        compose.mainClock.advanceTimeBy(600)
                    }
                    else -> {
                        compose.mainClock.advanceTimeBy(600)
                    }
                }
            }
            assertNotEquals("intro_prologue should have completed cleanly", "intro_prologue", services.exploration.uiState.value.cinematic?.sceneId)

            val plays = audio.commands.filterIsInstance<AudioCommand.Play>()
            assertTrue(plays.any { it.cueId == "amb_intro_containment_pressure" && it.type == AudioCueType.AMBIENT && it.loop })
            listOf("sfx_intro_door_buckle", "sfx_intro_door_collapse", "sfx_intro_chime_launch", "sfx_intro_stasis_seal", "sfx_intro_stasis_lock", "sfx_intro_beast_strike").forEach { cue ->
                assertTrue("Missing authored sound: $cue", plays.any { it.cueId == cue && it.type == AudioCueType.UI })
            }
            assertTrue(plays.any { it.cueId == "music_intro_sector9_loop" && it.type == AudioCueType.MUSIC && it.loop })
            compose.waitForIdle()
            assertTrue(audio.commands.filterIsInstance<AudioCommand.Stop>().any { it.cueId == "amb_intro_containment_pressure" })
        } finally { services.close(); directory.deleteRecursively() }
    }

    @Test fun illustratedVoiceAndRoomRevealAreHandled() {
        val directory = Files.createTempDirectory("starborn-cinematic-default-").toFile()
        val audio = RecordingAudio()
        val services = DesktopAppServices(directory, audio)
        var advances = 0
        try {
            val state = CinematicUiState("fixture", null, CinematicBackdrop.ROOM,
                presentation = CinematicPresentation.ILLUSTRATED, stepIndex = 0, stepCount = 1,
                step = CinematicStepUi(CinematicStepType.NARRATION, null, "", durationSeconds = .5,
                    voiceCue = "fixture_voice", captionStyle = CinematicCaptionStyle.NONE))
            compose.mainClock.autoAdvance = false
            compose.setContent { DesktopStarbornTheme { DesktopCinematicOverlay(state, services, { advances++ }, {}) } }
            compose.waitUntil(3_000) { compose.mainClock.advanceTimeBy(16); advances == 1 }
            compose.onNodeWithContentDescription("Room fading in").assertExists()
            assertTrue(audio.commands.filterIsInstance<AudioCommand.Play>().any { it.type == AudioCueType.VOICE && it.cueId == "fixture_voice" })
            assertEquals(1, advances)
        } finally { services.close(); directory.deleteRecursively() }
    }
}
