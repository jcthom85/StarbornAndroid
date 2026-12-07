package com.example.starborn.desktop

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.graphics.asAwtImage
import androidx.compose.ui.input.key.Key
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

    @OptIn(ExperimentalTestApi::class)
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
            val screenshots = File("build/reports/desktop/screenshots").apply { mkdirs() }
            fun awaitIntroStep(index: Int) {
                compose.waitUntil(60_000) {
                    compose.mainClock.advanceTimeBy(250)
                    services.exploration.uiState.value.cinematic?.let { it.sceneId == "intro_prologue" && it.stepIndex == index } == true
                }
                compose.mainClock.advanceTimeByFrame()
            }

            awaitIntroStep(1)
            compose.mainClock.advanceTimeBy(400)
            ImageIO.write(compose.onRoot().captureToImage().asAwtImage(), "png", File(screenshots, "intro-breach-fullscreen.png"))
            compose.onRoot().performMouseInput { click() }

            awaitIntroStep(2)
            compose.onAllNodesWithText("Launch signal").assertCountEquals(0)
            compose.onNodeWithContentDescription("SWIPE UP TO LAUNCH SIGNAL")
                .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)

            awaitIntroStep(4)
            compose.mainClock.advanceTimeBy(2_000)
            compose.onNodeWithText("Far away in the dark, something answers.").assertExists()
            compose.onRoot().performMouseInput { click() }

            awaitIntroStep(5)
            compose.onAllNodesWithText("Seal pod").assertCountEquals(0)
            compose.onNodeWithContentDescription("PULL DOWN TO SEAL STASIS")
                .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)

            awaitIntroStep(6)
            val lock = requireNotNull(services.exploration.uiState.value.cinematic).step
            assertEquals("images/cinematics/intro_v5_06_stasis_locked.webp", lock.imagePath)
            assertEquals("sfx_intro_stasis_lock", lock.audioCue)
            ImageIO.write(compose.onRoot().captureToImage().asAwtImage(), "png", File(screenshots, "intro-stasis-locked.png"))

            awaitIntroStep(7)
            compose.mainClock.advanceTimeBy(900)
            ImageIO.write(compose.onRoot().captureToImage().asAwtImage(), "png", File(screenshots, "intro-stasis-stillness.png"))
            compose.mainClock.advanceTimeBy(900)
            assertEquals(7, services.exploration.uiState.value.cinematic?.stepIndex)
            assertFalse(audio.commands.filterIsInstance<AudioCommand.Play>().any { it.cueId == "sfx_intro_beast_strike" })
            ImageIO.write(compose.onRoot().captureToImage().asAwtImage(), "png", File(screenshots, "intro-stasis-shadow.png"))
            val ambientDuck = AudioCommand.Duck(AudioCueType.AMBIENT, gain = 0.52f, fadeMs = 650L)
            val ambientRestore = AudioCommand.Restore(AudioCueType.AMBIENT, fadeMs = 180L)
            assertEquals(1, audio.commands.count { it == ambientDuck })
            assertFalse(audio.commands.contains(ambientRestore))

            awaitIntroStep(8)
            compose.waitUntil(5_000) {
                audio.commands.filterIsInstance<AudioCommand.Stop>().any {
                    it.type == AudioCueType.MUSIC && it.cueId == "music_intro_prologue_pressure" && it.fadeMs == 3_800L
                }
            }
            assertFalse(audio.commands.filterIsInstance<AudioCommand.Play>().any { it.cueId == "music_intro_nova_wordmark" })
            awaitIntroStep(10)
            assertEquals(1, audio.commands.count { it == ambientRestore })
            compose.mainClock.advanceTimeBy(6_400)
            ImageIO.write(compose.onRoot().captureToImage().asAwtImage(), "png", File(screenshots, "intro-starborn-title-card.png"))
            compose.mainClock.advanceTimeBy(13_400)
            ImageIO.write(compose.onRoot().captureToImage().asAwtImage(), "png", File(screenshots, "intro-starborn-title-climax.png"))
            compose.waitUntil(60_000) {
                compose.mainClock.advanceTimeBy(500)
                val ui = services.exploration.uiState.value
                ui.cinematic?.sceneId != "intro_prologue" && ui.currentRoom?.title == "Nova's Bunk"
            }

            val plays = audio.commands.filterIsInstance<AudioCommand.Play>()
            assertTrue(plays.any { it.cueId == "amb_intro_containment_pressure" && it.type == AudioCueType.AMBIENT && it.loop })
            listOf("sfx_intro_door_buckle", "sfx_intro_door_collapse", "sfx_intro_chime_launch", "sfx_intro_stasis_seal", "sfx_intro_stasis_lock", "sfx_intro_beast_strike").forEach { cue ->
                assertTrue("Missing authored sound: $cue", plays.any { it.cueId == cue && it.type == AudioCueType.UI })
            }
            assertTrue(
                plays.any {
                    (it.cueId == "music_intro_prologue_pressure" || it.cueId == "music_intro_sector9_loop") &&
                        it.type == AudioCueType.MUSIC && it.loop
                }
            )
            compose.waitForIdle()
            assertTrue(audio.commands.filterIsInstance<AudioCommand.Stop>().any { it.cueId == "amb_intro_containment_pressure" })
        } finally { services.close(); directory.deleteRecursively() }
    }

    @Test fun cargoLiftKeepsJedsThemeAcrossTheRadioWaitAndReply() {
        val directory = Files.createTempDirectory("starborn-cargo-lift-").toFile()
        val audio = RecordingAudio()
        val services = DesktopAppServices(directory, audio)
        try {
            assertTrue(services.startDebugScenario("setpiece_lift_separation"))
            val runtime = services.exploration
            compose.setContent { DesktopStarbornTheme { DesktopExplorationScreen(services, {}, {}, {}, {}, {}, {}) } }
            compose.waitUntil(10_000) { runtime.uiState.value.currentRoom?.id == "launch_lift" && !runtime.uiState.value.isLoading }
            compose.runOnIdle { runtime.onNpcInteraction("Jed") }
            assertEquals("jed_w1_mq04_sacrifice_1", runtime.uiState.value.activeDialogue?.line?.id)
            fun heard(cue: String) = audio.commands.filterIsInstance<AudioCommand.Play>().any { it.cueId == cue }
            compose.waitUntil(10_000) { heard("music_jed_theme") }
            repeat(7) { compose.runOnIdle { runtime.advanceDialogue() } }
            compose.waitUntil(8_000) { runtime.uiState.value.cinematic?.sceneId == "scene_w1_lift_separation" }
            compose.runOnIdle { runtime.advanceCinematic() }
            compose.mainClock.autoAdvance = false
            compose.waitUntil(8_000) {
                compose.mainClock.advanceTimeBy(100)
                compose.onAllNodesWithContentDescription("TAP TO CALL JED").fetchSemanticsNodes().isNotEmpty()
            }
            compose.mainClock.advanceTimeBy(12_000)
            assertEquals(1, runtime.uiState.value.cinematic?.stepIndex)
            assertFalse(heard("sfx_w1_radio_carrier"))
            compose.onNodeWithContentDescription("TAP TO CALL JED")
                .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
            fun awaitSound(cue: String) = compose.waitUntil(8_000) {
                compose.mainClock.advanceTimeBy(100)
                heard(cue)
            }
            awaitSound("sfx_w1_radio_carrier")
            assertEquals(2, runtime.uiState.value.cinematic?.stepIndex)
            compose.onNodeWithContentDescription("Dialogue Popup").assertExists()
            assertFalse(heard("sfx_cine_zeke_radio_squelch"))
            awaitSound("sfx_cine_zeke_radio_squelch")
            assertEquals(3, runtime.uiState.value.cinematic?.stepIndex)
            val fromGoodbye = audio.commands.dropWhile { it !is AudioCommand.Play || it.cueId != "music_jed_theme" }
            val music = fromGoodbye.filter { it.type == AudioCueType.MUSIC }
            assertTrue(music.filterIsInstance<AudioCommand.Play>().single().loop)
            assertFalse("Unexpected score stop during the farewell: $music", music.any { it is AudioCommand.Stop })
            assertTrue(music.filterIsInstance<AudioCommand.Duck>().all { it.gain > 0f })
            assertTrue("Jed's theme dips for the radio carrier", music.filterIsInstance<AudioCommand.Duck>().any { it.gain == 0.52f })
            assertEquals(0.88f, music.filterIsInstance<AudioCommand.Duck>().last().gain)
            compose.runOnIdle { runtime.advanceCinematic() }
            compose.mainClock.autoAdvance = true
            compose.waitUntil(5_000) { runtime.uiState.value.cinematic == null }
            assertTrue("w1_mq05" in services.sessionStore.state.value.activeQuests)
        } finally {
            services.close()
            directory.deleteRecursively()
        }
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
